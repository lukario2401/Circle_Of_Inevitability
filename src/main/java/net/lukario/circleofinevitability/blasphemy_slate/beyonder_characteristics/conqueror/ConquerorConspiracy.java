package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.conqueror;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Shot;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel.Result;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.status.Marks;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The Conspirer and the Reaper (Sequences 6 and 5), wheel 3 (Conspiracy):
 *
 *   Flame Parry             "parry with flames": for a moment the next blow or shot is caught on fire and the one who
 *                           struck is burned back.
 *   Weakness Investigation  a Conspirer is good at finding weaknesses: read the enemy, then everything you do hurts it
 *                           more and Cull kills it sooner. It grows with every Sequence (WEAK_* arrays: index = Sequence).
 *   Splitting Fireball      a fireball that bursts into shards, one for each enemy near; more shards as you climb.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ConquerorConspiracy {

    static final int CONSPIRER = 6, REAPER = 5;

    // Flame Parry
    static final int PARRY_COST = 900;
    static final int PARRY_TICKS = 30;                      // how long the guard is up
    static final double PARRY_REACH = 5;                    // an attacker this close is burned back
    static final float PARRY_COUNTER = 35f;
    static final String PARRY_UNTIL = "conqueror_parry_until";

    // Weakness Investigation
    static final int WEAK_COST = 800;
    static final double WEAK_RANGE = 32;
    static final String WEAK_MARK = "conqueror_weak_point";
    //                                      Seq:  0     1     2     3     4     5     6     7  8  9
    static final float[] WEAK_BONUS =           {.80f, .70f, .60f, .45f, .35f, .25f, .20f, 0, 0, 0};  // more damage from you
    static final int[] WEAK_SECONDS =           {  30,   30,   25,   20,   15,   12,   10, 0, 0, 0};
    static final int[] WEAK_TARGETS =           {  12,   12,   12,    3,    1,    1,    1, 0, 0, 0};  // 12 = all in sight
    static final float[] WEAK_EXECUTE =         {.60f, .55f, .50f, .45f, .40f, .35f, .35f, 0, 0, 0};  // Cull kills under this
    static final int WEAK_ALL_FROM = 2;                     // from Weather Warlock (2) every enemy in sight is read

    // Splitting Fireball
    static final int SPLIT_COST = 1500;
    static final double SPLIT_SPEED = 1.4, SPLIT_RANGE = 24, SPLIT_REACH = 16, SHARD_SPEED = 1.6;
    static final float SHARD_DAMAGE = 22f;
    //                                      Seq:  0   1   2   3   4   5
    static final int[] SPLIT_SHARDS =           {32, 32, 24, 16, 12,  8};

    private static final net.lukario.circleofinevitability.particles.fx.SlashFx PARRY_ARC =
            net.lukario.circleofinevitability.particles.fx.SlashFx.arc("slash/smooth").color(0xC0FF8A2A).core(0xF0FFF0D0)
                    .radius(0.9f).arc(150f).width(0.3f).lifetime(6);
    private static final Shot SPLITTING = Conqueror.FIREBALL.speed(SPLIT_SPEED).range(SPLIT_RANGE);
    private static final Shot SHARD = Shot.of(Conqueror.FIREBALL_MODEL.scale(0.35f)).speed(SHARD_SPEED).range(SPLIT_REACH + 4)
            .width(0.5).trail(Conqueror.FIREBALL_STREAK);

    private ConquerorConspiracy() {}

    static int seq(Player player) {
        return ConquerorHunt.seq(player);
    }

    // =========================
    // Flame Parry
    // =========================

    static boolean isParrying(LivingEntity who) {
        return who.getPersistentData().getLongOr(PARRY_UNTIL, 0L) > who.level().getGameTime();
    }

    static Result flameParry(ServerPlayer player, ServerLevel sl) {
        if (isParrying(player)) {
            player.sendOverlayMessage(Component.literal("Your guard is already up."));
            return Result.REFUSED;
        }
        player.getPersistentData().putLong(PARRY_UNTIL, sl.getGameTime() + PARRY_TICKS);
        guard(player, sl, PARRY_TICKS);
        ConquerorLooks.say(sl, player.position(), "parry_guard", 1f, 1f);
        return Result.DONE;
    }

    /** The guard: a crescent of fire in front of you while it is up. */
    private static void guard(ServerPlayer player, ServerLevel sl, int ticksLeft) {
        if (ticksLeft <= 0 || !isParrying(player) || !Spells.casterStillHere(player, sl)) return;
        Vec3 look = Spells.flatLook(player);
        Vec3 middle = player.position().add(0, 1.1, 0);
        for (int i = -3; i <= 3; i++) {
            Vec3 at = middle.add(Spells.turned(look, i * 20).scale(0.9)).add(0, Math.abs(i) * -0.12, 0);
            ParticleShapes.spawn(sl, ConquerorLooks.FLAME, at, new Vec3(0, 0.02, 0));
        }
        Later.run(sl, 2, () -> guard(player, sl, ticksLeft - 2));
    }

    /** The blow or shot is caught; a close attacker is burned back. True: the hit is cancelled. */
    private static boolean parry(LivingEntity defender, DamageSource source, ServerLevel sl) {
        Entity direct = source.getDirectEntity();
        Entity attacker = source.getEntity();
        if (attacker == null && !(direct instanceof Projectile)) return false;      // falls, fire, magic without a source
        defender.getPersistentData().remove(PARRY_UNTIL);
        Vec3 at = defender.position().add(0, 1.1, 0).add(Spells.flatLook(defender).scale(0.8));
        SpellFx.fireBurst(sl, at, 1.2);
        ParticleShapes.burst(sl, ConquerorLooks.STEEL_SPARK, at, 22, 0.15, 0.4);
        ParticleShapes.cone(sl, ConquerorLooks.FLAME, at, Spells.flatLook(defender), 70, 18, 0.1, 0.3);
        ParticleShapes.slash(sl, PARRY_ARC, at, defender.getYRot(), 0f, 70f);
        ConquerorLooks.say(sl, at, "parry", 1.2f, 0.9f + sl.getRandom().nextFloat() * 0.2f);
        if (direct instanceof Projectile shot) shot.discard();
        if (attacker instanceof LivingEntity foe && foe != defender && foe.distanceTo(defender) <= PARRY_REACH) {
            Later.run(sl, 1, () -> {
                if (!foe.isAlive() || !defender.isAlive()) return;
                Spells.strike(defender, foe, PARRY_COUNTER);
                foe.setRemainingFireTicks(Math.max(foe.getRemainingFireTicks(), Conqueror.BLAST_BURN_TICKS));
                Spells.push(foe, defender.position(), 0.9, 0.3);
                SpellFx.fireBurst(sl, foe.getBoundingBox().getCenter(), 1.0);
                ParticleShapes.burst(sl, ConquerorLooks.EMBER, foe.getBoundingBox().getCenter(), 12, 0.1, 0.25);
            });
        }
        if (defender instanceof ServerPlayer p) p.sendOverlayMessage(Component.literal("Parried."));
        return true;
    }

    // =========================
    // Weakness Investigation
    // =========================

    /** True while 'investigator' has found 'target's weak point. */
    public static boolean investigated(LivingEntity target, Entity investigator) {
        return investigator != null && Marks.count(target, investigator, WEAK_MARK) > 0;
    }

    /** The share of its health under which Cull kills 'target' outright when 'reaper' cuts it. */
    static float cullExecuteShare(LivingEntity reaper, LivingEntity target, float usual) {
        if (!(reaper instanceof Player p) || !investigated(target, reaper)) return usual;
        return Math.max(usual, WEAK_EXECUTE[Math.min(CONSPIRER, seq(p))]);
    }

    static Result weaknessInvestigation(ServerPlayer player, ServerLevel sl) {
        int s = Math.min(CONSPIRER, seq(player));
        List<LivingEntity> read = new ArrayList<>();
        LivingEntity aimed = Spells.aimEnemy(player, sl, WEAK_RANGE);
        if (aimed != null) read.add(aimed);
        if (WEAK_TARGETS[s] > 1) {
            List<LivingEntity> inSight = new ArrayList<>(Spells.enemiesInSight(player, sl, WEAK_RANGE, s <= WEAK_ALL_FROM ? 80.0 : 35.0));
            inSight.sort(Comparator.comparingDouble(e -> e.distanceToSqr(player)));
            for (LivingEntity e : inSight) {
                if (read.size() >= WEAK_TARGETS[s]) break;
                if (!read.contains(e)) read.add(e);
            }
        }
        if (read.isEmpty()) {
            player.sendOverlayMessage(Component.literal("There is no one in sight to read."));
            return Result.REFUSED;
        }
        int ticks = WEAK_SECONDS[s] * 20;
        for (LivingEntity target : read) {
            Marks.clear(target, player, WEAK_MARK);
            Marks.add(target, player, WEAK_MARK, 1, ticks);
            SpellFx.markFor(player, target, 0xFFE03030, ticks);
            Vec3 c = target.getBoundingBox().getCenter();
            sl.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 10, 0.3, 0.4, 0.3, 0.1);
            ParticleShapes.ring(sl, ConquerorLooks.RUNE, target.position().add(0, target.getBbHeight() + 0.4, 0), 0.6, 6, 0);
            ParticleShapes.line(sl, ConquerorLooks.RUNE.size(0.08f).endSize(0.04f).lifetime(10), player.getEyePosition(), c, 1.2);
            ConquerorLooks.say(sl, c, "weak_point", 0.8f, 1f);
        }
        LivingEntity first = read.get(0);
        String about = read.size() == 1
                ? first.getName().getString() + ": " + Math.round(first.getHealth()) + "/" + Math.round(first.getMaxHealth())
                  + " health, " + first.getArmorValue() + " armor"
                : read.size() + " enemies read";
        player.sendOverlayMessage(Component.literal("Weak point found. " + about + ". +" + Math.round(WEAK_BONUS[s] * 100)
                + "% from you for " + WEAK_SECONDS[s] + "s."));
        ConquerorLooks.say(sl, player.position(), "investigate", 1f, 1f);
        return Result.DONE;
    }

    static String weaknessDescription(ServerPlayer player) {
        String base = "Study the enemy you look at and find its weak point: everything you do to it hurts more, and Cull "
                + "kills it sooner. You also see its health and armor.";
        if (player == null) return base + " It grows with every Sequence: stronger, longer, and from War Bishop three "
                + "enemies at once, from Weather Warlock every enemy in sight.";
        int s = Math.min(CONSPIRER, seq(player));
        String who = WEAK_TARGETS[s] >= 12 ? "every enemy in sight" : WEAK_TARGETS[s] == 1 ? "one enemy" : WEAK_TARGETS[s] + " enemies";
        return base + " Now: +" + Math.round(WEAK_BONUS[s] * 100) + "% for " + WEAK_SECONDS[s] + "s, " + who + ".";
    }

    // =========================
    // Splitting Fireball
    // =========================

    static int shards(Player player) {
        return SPLIT_SHARDS[Math.min(REAPER, seq(player))];
    }

    static Result splittingFireball(ServerPlayer player, ServerLevel sl) {
        int shards = shards(player);
        Vec3 dir = player.getLookAngle().normalize();
        Vec3 from = Spells.clearStart(player, sl, player.getEyePosition().add(dir.scale(0.9)).add(0, -0.2, 0));
        SPLITTING.onEnd((at, hitBlock) -> split(player, sl, hitBlock ? at.subtract(dir.scale(0.6)) : at, shards))
                .fire(player, sl, from, dir);
        Spells.sound(sl, from, SoundEvents.BLAZE_SHOOT, 1f, 0.8f);
        ConquerorLooks.say(sl, from, "compress_throw", 0.8f, 1.1f);
        return Result.DONE;
    }

    /** The fireball bursts: a shard for each enemy near (nearest first), the rest scatter and burst on the ground. */
    private static void split(ServerPlayer player, ServerLevel sl, Vec3 at, int shards) {
        if (!Spells.casterStillHere(player, sl)) return;
        SpellFx.fireBurst(sl, at, 1.5);
        ConquerorLooks.say(sl, at, "split", 1.4f, 1f);
        ConquerorLooks.blast(sl, at, 2.0, ConquerorLooks.FLAME, ConquerorLooks.EMBER);
        List<LivingEntity> near = new ArrayList<>(Spells.enemiesAround(player, sl, at, SPLIT_REACH));
        near.sort(Comparator.comparingDouble(e -> e.distanceToSqr(at)));
        var random = player.getRandom();
        for (int i = 0; i < shards; i++) {
            Vec3 aim;
            if (i < near.size()) {
                aim = near.get(i).getBoundingBox().getCenter().subtract(at);
            } else {                                                // no one left: it scatters, mostly down and out
                double a = random.nextDouble() * Math.PI * 2;
                aim = new Vec3(Math.cos(a), -0.4 - random.nextDouble() * 0.8, Math.sin(a));
            }
            if (aim.lengthSqr() < 1.0E-4) aim = new Vec3(0, -1, 0);
            Vec3 shardDir = aim.normalize();
            int delay = i / 4;                                      // a few a tick, so a big split fans out
            Later.run(sl, delay, () -> SHARD
                    .onHit((target, hit) -> {
                        Spells.strike(player, target, SHARD_DAMAGE);
                        target.setRemainingFireTicks(Math.max(target.getRemainingFireTicks(), 60));
                    })
                    .onEnd((end, hitBlock) -> {
                        ParticleShapes.burst(sl, ConquerorLooks.FLAME, end, 6, 0.03, 0.1);
                        ParticleShapes.burst(sl, ConquerorLooks.EMBER, end, 4, 0.08, 0.16);
                        if (hitBlock) Conqueror.fireBlast(player, sl, end, 1.5, SHARD_DAMAGE * 0.5f);
                    })
                    .fire(player, sl, at.add(shardDir.scale(0.5)), shardDir));
        }
    }

    // =========================
    // Events
    // =========================

    /** Flame Parry catches the next blow. */
    @SubscribeEvent
    public static boolean onParryAttack(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel sl) || !isParrying(victim)) return false;
        return parry(victim, event.getSource(), sl);
    }

    /** A found weak point: the investigator's hits on it land harder. */
    @SubscribeEvent
    public static void onWeakPointHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || !(event.getSource().getEntity() instanceof Player attacker)) return;
        if (!investigated(victim, attacker)) return;
        int s = Math.min(CONSPIRER, seq(attacker));
        event.setAmount(event.getAmount() * (1f + WEAK_BONUS[s]));
    }
}
