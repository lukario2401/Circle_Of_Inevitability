package net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.DamageFx;
import net.lukario.circleofinevitability.combat.Leaning;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.fate.LuckOdds;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What Luck and Hex do in a fight (Wheel of Fortune part 4, luka approved 2026-12-19). The rules are in LuckOdds, the
 * numbers in WheelOfFortuneTuning ("Luck and Hex in a fight (part 4)" and "Filling from play (part 4)").
 *
 * Anyone with bars feels them: a die holder fully (in hand) or half (carried, dormant), anyone else at
 * WheelOfFortuneTuning.NON_HOLDER_POWER (an enemy you gave Hex, an ally you gave Luck). Luck and Hex are separate, so both can roll.
 *
 *  - Your blows: Luck lands lucky strikes (more damage), Hex makes them glance (less). Melee, arrows and ability
 *    damage credited to you (DamageFx.abilityDealerOf) all count.
 *  - Blows on you: Luck shrugs off part of a hit, Hex makes it land harder.
 *  - Arrows: Luck turns a shot a little toward a foe ahead, Hex throws it wide.
 *  - Kills: Luck grows an ordinary drop stack and raises experience, Hex shrinks a stack and lowers experience.
 *  - Luck 100 and up, free (no Luck spent): heal on a critical hit, a chance of bonus loot on a kill, and every
 *    10 seconds a chance of a tiny boon (regeneration, speed, absorption, a little experience).
 *  - Filling (die holders only, times WheelOfFortune.rate): kills and critical hits add Luck, big hits taken add Hex.
 *
 * Game tests: WheelOfFortuneLuckGameTests (wheel_of_fortune_luck_*).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class WheelOfFortuneLuck {
    private WheelOfFortuneLuck() {}

    /** Set on an arrow once its Luck or Hex has been rolled, so a reload never rolls it again. */
    public static final String SHOT_TAG = "wheel_of_fortune_luck_shot";

    /** Melee swings that met vanilla's critical-hit conditions this tick: player -> (target, game time). */
    private static final Map<UUID, Swing> CRITS = new HashMap<>();
    private record Swing(UUID target, long at) {}

    /** The experience multiplier fixed at a kill, used when the experience drops. */
    private static final Map<UUID, Kill> KILLS = new HashMap<>();
    private record Kill(double xp, long at) {}

    // =========================
    // Who has what, and how strongly
    // =========================

    public static double luck(LivingEntity e) {
        return FortuneBars.get(e, FortuneBars.Bar.LUCK);
    }

    public static double hex(LivingEntity e) {
        return FortuneBars.get(e, FortuneBars.Bar.HEX);
    }

    /** 1 with the die in hand, 0.5 while it is only carried, WheelOfFortuneTuning.NON_HOLDER_POWER for anyone else. */
    public static double strength(LivingEntity e) {
        if (e instanceof Player p && WheelOfFortune.onPlayer(p)) return WheelOfFortune.power(p);
        return WheelOfFortuneTuning.NON_HOLDER_POWER;
    }

    /** How fast this entity's own deeds fill its bars: the die's rate for a die holder (1 held, 0.25 carried), 0 for everyone else. */
    public static double fillRate(LivingEntity e) {
        return e instanceof Player p ? WheelOfFortune.rate(p) : 0;
    }

    /** True when the bars can do anything for this entity (saves the rolls for the many who have none). */
    private static boolean hasBars(LivingEntity e) {
        return luck(e) > 0 || hex(e) > 0;
    }

    private static boolean roll(RandomSource random, double chance) {
        return chance > 0 && random.nextDouble() < chance;
    }

    /** Whoever is behind this damage: the attacker, a projectile's owner, or the player an ability is credited to. */
    public static @Nullable LivingEntity dealer(LivingEntity victim, DamageSource source, ServerLevel sl) {
        if (source.getEntity() instanceof LivingEntity living) return living;
        return DamageFx.abilityDealerOf(victim, source, sl);
    }

    // =========================
    // Blows
    // =========================

    /** Notes a melee swing that will land as a vanilla critical hit (falling, not on ground, full charge...). */
    @SubscribeEvent
    public static void onWheelOfFortuneLuckSwing(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (!(player.level() instanceof ServerLevel sl)) return;
        if (net.lukario.circleofinevitability.combat.Crits.wouldCrit(player))          // the shared rule
            CRITS.put(player.getUUID(), new Swing(event.getTarget().getUUID(), sl.getGameTime()));
        else CRITS.remove(player.getUUID());
    }

    /** True when this hurt is the critical melee hit noted at the swing (same tick, same target). */
    private static boolean isCrit(LivingEntity victim, DamageSource source, ServerLevel sl) {
        if (!(source.getEntity() instanceof Player player) || source.getDirectEntity() != player) return false;
        Swing swing = CRITS.get(player.getUUID());
        return swing != null && swing.at() == sl.getGameTime() && swing.target().equals(victim.getUUID());
    }

    /** After the Wheel tiers (FateCombat, HIGH): the attacker's Luck and Hex, then the victim's. */
    @SubscribeEvent
    public static void onWheelOfFortuneLuckHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel sl) || event.getAmount() <= 0
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        float amount = event.getAmount();
        RandomSource random = victim.getRandom();

        LivingEntity dealer = dealer(victim, event.getSource(), sl);
        if (dealer != null && dealer != victim && hasBars(dealer)) {
            double luck = luck(dealer), hex = hex(dealer), s = strength(dealer);
            if (Leaning.comes(random, LuckOdds.luckyStrikeChance(luck, s), dealer, victim)) {
                amount *= (float) LuckOdds.luckyStrikeMultiplier();
                puff(sl, victim, ParticleTypes.WAX_ON, 8);
            }
            if (Leaning.comes(random, LuckOdds.glanceChance(hex, s), victim, dealer)) {
                amount *= (float) LuckOdds.glanceMultiplier();
                puff(sl, victim, ParticleTypes.SMOKE, 5);
            }
            if (dealer instanceof Player player && isCrit(victim, event.getSource(), sl)) {
                CRITS.remove(player.getUUID());
                double rate = fillRate(player);
                if (rate > 0) FortuneBars.add(player, FortuneBars.Bar.LUCK, WheelOfFortuneTuning.LUCK_PER_CRIT * rate);
                double heal = LuckOdds.critHeal(luck, s);
                if (heal > 0 && player.getHealth() < player.getMaxHealth()) {
                    player.heal((float) heal);
                    puff(sl, player, ParticleTypes.HAPPY_VILLAGER, 4);
                }
            }
        } else if (dealer instanceof Player player && isCrit(victim, event.getSource(), sl)) {
            // No bars yet: a die holder's crit still adds Luck.
            CRITS.remove(player.getUUID());
            double rate = fillRate(player);
            if (rate > 0) FortuneBars.add(player, FortuneBars.Bar.LUCK, WheelOfFortuneTuning.LUCK_PER_CRIT * rate);
        }

        if (hasBars(victim)) {
            double luck = luck(victim), hex = hex(victim), s = strength(victim);
            if (Leaning.comes(random, LuckOdds.shrugChance(luck, s), victim, dealer)) {
                amount *= (float) LuckOdds.shrugMultiplier();
                puff(sl, victim, ParticleTypes.ENCHANTED_HIT, 6);
            }
            if (Leaning.comes(random, LuckOdds.harderChance(hex, s), dealer, victim)) {
                amount *= (float) LuckOdds.harderMultiplier();
                puff(sl, victim, ParticleTypes.SMOKE, 6);
            }
        }
        if (amount != event.getAmount()) event.setAmount(amount);
    }

    /** A big hit taken (after armour and wards) adds Hex to a die holder. */
    @SubscribeEvent(priority = Priority.LOW)
    public static void onWheelOfFortuneLuckBigHit(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getAmount() <= 0) return;
        double rate = fillRate(player);
        if (rate <= 0) return;
        double hex = LuckOdds.bigHitHex(event.getAmount(), player.getMaxHealth());
        if (hex > 0) FortuneBars.add(player, FortuneBars.Bar.HEX, hex * rate);
    }

    // =========================
    // Kills
    // =========================

    /** A kill adds Luck to a die holder, and fixes the experience multiplier from the killer's bars. */
    @SubscribeEvent
    public static void onWheelOfFortuneLuckKill(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel sl)) return;
        LivingEntity killer = dealer(victim, event.getSource(), sl);
        if (killer == null || killer == victim) return;
        double rate = fillRate(killer);
        if (rate > 0) FortuneBars.add(killer, FortuneBars.Bar.LUCK, LuckOdds.killLuck(BeyonderMobs.isBeyonder(victim)) * rate);
        if (!(victim instanceof Player) && hasBars(killer)) {
            if (KILLS.size() > 64) KILLS.values().removeIf(k -> k.at() < sl.getGameTime() - 100);
            KILLS.put(victim.getUUID(), new Kill(LuckOdds.xpMultiplier(luck(killer), hex(killer), strength(killer)), sl.getGameTime()));
        }
    }

    /** Luck grows a drop stack (and from 100 up may add bonus loot), Hex shrinks one. Players' drops are left alone. */
    @SubscribeEvent
    public static void onWheelOfFortuneLuckDrops(LivingDropsEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel sl) || victim instanceof Player) return;
        LivingEntity killer = dealer(victim, event.getSource(), sl);
        if (killer == null || killer == victim || !hasBars(killer)) return;
        double luck = luck(killer), hex = hex(killer), s = strength(killer);
        RandomSource random = killer.getRandom();

        List<ItemEntity> ordinary = new ArrayList<>();
        for (ItemEntity drop : event.getDrops()) if (ordinary(drop.getItem())) ordinary.add(drop);

        if (!ordinary.isEmpty() && roll(random, LuckOdds.betterDropChance(luck, s))) {
            ItemStack stack = ordinary.get(random.nextInt(ordinary.size())).getItem();
            stack.grow(Math.min(LuckOdds.betterDropExtra(luck), stack.getMaxStackSize() - stack.getCount()));
        }
        if (roll(random, LuckOdds.bonusLootChance(luck, s))) {
            ItemStack bonus = ordinary.isEmpty() ? new ItemStack(Items.GOLD_NUGGET)
                    : ordinary.get(random.nextInt(ordinary.size())).getItem().copyWithCount(1);
            event.getDrops().add(new ItemEntity(sl, victim.getX(), victim.getY() + .5, victim.getZ(), bonus));
            puff(sl, victim, ParticleTypes.HAPPY_VILLAGER, 6);
        }
        if (!ordinary.isEmpty() && roll(random, LuckOdds.worseDropChance(hex, s))) {
            ItemEntity drop = ordinary.get(random.nextInt(ordinary.size()));
            drop.getItem().shrink(1);
            if (drop.getItem().isEmpty()) event.getDrops().remove(drop);
        }
    }

    /** An ordinary stack: stackable, not full, nothing special on it (never equipment, containers or unique items). */
    private static boolean ordinary(ItemStack stack) {
        return !stack.isEmpty() && stack.getMaxStackSize() > 1 && stack.getCount() < stack.getMaxStackSize()
                && stack.getComponentsPatch().isEmpty();
    }

    @SubscribeEvent
    public static void onWheelOfFortuneLuckExperience(LivingExperienceDropEvent event) {
        Kill kill = KILLS.remove(event.getEntity().getUUID());
        if (kill == null || kill.xp() == 1) return;
        event.setDroppedExperience((int) Math.round(event.getDroppedExperience() * kill.xp()));
    }

    // =========================
    // Arrows
    // =========================

    /** A fresh arrow from someone with bars: Luck may turn it a little toward a foe ahead, Hex may throw it wide. */
    @SubscribeEvent
    public static void onWheelOfFortuneLuckShot(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof AbstractArrow shot) || !(event.getLevel() instanceof ServerLevel sl)
                || shot.getPersistentData().getBooleanOr(SHOT_TAG, false)
                || !(shot.getOwner() instanceof LivingEntity shooter) || !hasBars(shooter)) return;
        shot.getPersistentData().putBoolean(SHOT_TAG, true);
        Vec3 motion = shot.getDeltaMovement();
        double speed = motion.length();
        if (speed < .3) return;                                               // dropped or stuck, not fired
        Vec3 dir = motion.scale(1 / speed);
        double luck = luck(shooter), hex = hex(shooter), s = strength(shooter);
        RandomSource random = shooter.getRandom();

        if (roll(random, LuckOdds.homingChance(luck, s))) {
            LivingEntity target = aimTarget(shooter, shot, dir, sl);
            if (target != null) dir = homed(dir, shot.position(), aimPoint(shot, target, speed), WheelOfFortuneTuning.ARROW_HOMING_PULL);
        }
        if (roll(random, LuckOdds.wideChance(hex, s)))
            dir = thrownWide(dir, LuckOdds.wideDegrees(hex) * (.75 + .25 * random.nextDouble()), random);

        Vec3 now = dir.scale(speed);
        if (now.distanceToSqr(motion) > 1.0E-8) {
            shot.setDeltaMovement(now);
            shot.hurtMarked = true;
        }
    }

    /** The foe the arrow looks for: inside the cone ahead and in range, the one nearest the line of flight. */
    private static @Nullable LivingEntity aimTarget(LivingEntity shooter, Projectile shot, Vec3 dir, ServerLevel sl) {
        double cos = Math.cos(Math.toRadians(WheelOfFortuneTuning.ARROW_HOMING_DEGREES));
        double range = WheelOfFortuneTuning.ARROW_HOMING_RANGE;
        if (shooter instanceof Player player) {
            LivingEntity best = null;
            double bestDot = cos;
            for (LivingEntity foe : Spells.foesAround(player, sl, shot.position(), range)) {
                double dot = toward(shot.position(), foe).dot(dir);
                if (dot >= bestDot) { bestDot = dot; best = foe; }
            }
            return best;
        }
        if (shooter instanceof Mob mob && mob.getTarget() != null && mob.getTarget().isAlive()) {
            LivingEntity target = mob.getTarget();
            return target.distanceToSqr(shot) <= range * range
                    && toward(shot.position(), target).dot(dir) >= cos ? target : null;
        }
        return null;
    }

    private static Vec3 toward(Vec3 from, Entity to) {
        return to.position().add(0, to.getBbHeight() * .6, 0).subtract(from).normalize();
    }

    /** Where to aim so an arrow that falls still meets the target's body (a little above it, further away). */
    private static Vec3 aimPoint(Projectile shot, LivingEntity target, double speed) {
        Vec3 at = target.position().add(0, target.getBbHeight() * .6, 0);
        if (shot.isNoGravity()) return at;
        double ticks = at.distanceTo(shot.position()) / Math.max(.5, speed);
        return at.add(0, .025 * ticks * ticks, 0);
    }

    /** 'dir' turned 'pull' of the way toward 'point', as a unit vector. */
    public static Vec3 homed(Vec3 dir, Vec3 from, Vec3 point, double pull) {
        Vec3 to = point.subtract(from);
        if (to.lengthSqr() < 1.0E-6) return dir;
        return dir.lerp(to.normalize(), Math.clamp(pull, 0, 1)).normalize();
    }

    /** 'dir' thrown off by 'degrees' in a random direction, as a unit vector. */
    public static Vec3 thrownWide(Vec3 dir, double degrees, RandomSource random) {
        Vec3 r = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian());
        Vec3 side = r.subtract(dir.scale(r.dot(dir)));
        if (side.lengthSqr() < 1.0E-6) side = Math.abs(dir.y) < .9 ? new Vec3(0, 1, 0).cross(dir) : new Vec3(1, 0, 0).cross(dir);
        return dir.add(side.normalize().scale(Math.tan(Math.toRadians(degrees)))).normalize();
    }

    // =========================
    // Small fortunes from Luck 100 up
    // =========================

    /** Every 10 seconds, from Luck 100 up: maybe a tiny boon. Free: Luck does not drop. */
    @SubscribeEvent
    public static void onWheelOfFortuneLuckTick(LivingEvent.LivingTickEvent event) {
        LivingEntity e = event.getEntity();
        if ((e.tickCount + e.getId()) % (Math.max(1, WheelOfFortuneTuning.SMALL_FORTUNE_TICK_SECONDS) * 20) != 0 || !(e.level() instanceof ServerLevel sl)
                || !e.isAlive()) return;
        double luck = luck(e);
        if (!roll(e.getRandom(), LuckOdds.fortuneTickChance(luck, strength(e)))) return;
        smallFortune(sl, e);
    }

    /** One tiny boon, picked at random. Public so other parts can hand one out. */
    public static void smallFortune(ServerLevel sl, LivingEntity e) {
        int pick = e.getRandom().nextInt(e instanceof ServerPlayer ? 4 : 3);
        switch (pick) {
            case 0 -> e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 0));
            case 1 -> e.addEffect(new MobEffectInstance(MobEffects.SPEED, 160, 0));
            case 2 -> e.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 0));
            default -> ((ServerPlayer) e).giveExperiencePoints(3 + e.getRandom().nextInt(4));
        }
        puff(sl, e, ParticleTypes.HAPPY_VILLAGER, 6);
        Spells.sound(sl, e.position(), SoundEvents.AMETHYST_BLOCK_CHIME, .5f, 1.6f);
    }

    private static void puff(ServerLevel sl, LivingEntity at, ParticleOptions particle, int count) {
        sl.sendParticles(particle, at.getX(), at.getY() + at.getBbHeight() * .6, at.getZ(), count, .3, .3, .3, .02);
    }
}
