package net.lukario.circleofinevitability.item.spirit_forge;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Flank;
import net.lukario.circleofinevitability.combat.Parry;
import net.lukario.circleofinevitability.combat.PassedOn;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The hits of spirit weapons: spirit damage and its cost, each weapon's advantage and disadvantage, and the calls to the attack chains and tempers.
 *
 * How a hit is followed: the swing is noted at AttackEntityEvent, last of all (the charge is gone once the blow lands), the spirit damage is added at
 * LivingHurtEvent of that target in that tick, and when LivingDamageEvent shows that it got through it is paid for and the hooks run. A strike of a
 * move and those a sword or scythe sweeps along go the same way. Abilities (Spells.strike) and harm that is an echo (combat/PassedOn) never count.
 *
 * The way in for other code is SpiritWeapons.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SpiritWeaponHits {

    /** A swing charged this much is a full one: it advances the chain, it gets past the invulnerability after a hit. */
    public static final float CHAIN_CHARGE = .8f, FULL_CHARGE = .9f;
    /** Weapons with more hits a second than this would lose hits to the half second of invulnerability that vanilla gives. */
    public static final float VANILLA_HITS_PER_SECOND = 2f;

    public static final float BACKSTAB = 1.5f;
    public static final float SWORD_SWEEP = .5f, SWEEP_WIDTH = 1f;
    public static final float PARRY_KEEPS = .5f;
    public static final int PARRY_TICKS = 15, PARRY_COOLDOWN = 40;
    public static final float ARMOR_LEFT = .7f;
    public static final float DRAW_CUT = 1.75f, OFF_HAND_FULL = .7f;
    public static final int DRAW_TICKS = 40;

    private enum Kind { SWING, CHARGE, STRIKE, SWEPT }

    /** One blow on its way. 'strength' is the share of a full hit: the charge of a swing, the share of a strike. */
    private static final class Blow {
        final ServerPlayer player;
        final Entity target;
        final ItemStack stack;
        final Kind kind;
        final float strength;
        final long tick;
        /** Ticks they had not attacked for. */
        final long rested;
        ForgedWeapon weapon;
        /** Spirit damage goes with it. */
        boolean spirit;
        float cost;
        /** The hit itself, before what only concerns this target: what a sweep takes its share of. */
        float whole;
        float beforeArmor, goldenHearts;
        @Nullable DamageSource source;
        boolean done, landed;
        /** A move has paid for it (SpiritWeapons.strikeFree). */
        boolean free;

        Blow(ServerPlayer player, Entity target, ItemStack stack, Kind kind, float strength, long rested) {
            this.player = player; this.target = target; this.stack = stack; this.kind = kind; this.strength = strength; this.rested = rested;
            this.tick = player.level().getGameTime();
            this.weapon = SpiritWeapons.of(stack);
        }

        boolean at(LivingEntity victim) {
            return target == victim || !(target instanceof LivingEntity);       // (a part of a dragon: the dragon is hurt)
        }
    }

    /** When somebody swung. */
    private static final class Pace {
        long before = Long.MIN_VALUE, last = Long.MIN_VALUE;
        /** The last swing already belongs to a hit. */
        boolean spent;
        /** The tick of an attack whose swing has not been seen yet. */
        long attacked = Long.MIN_VALUE;

        void begins(long now) { before = last; last = now; spent = false; }
        static long between(long then, long now) { return then == Long.MIN_VALUE ? Long.MAX_VALUE : now - then; }
    }

    private static final Map<java.util.UUID, Blow> SWINGS = PlayerMap.untilLogout();
    private static final Map<java.util.UUID, Pace> PACES = PlayerMap.untilLogout();
    /** The tick in which they last paid for a hit. */
    private static final Map<java.util.UUID, Long> PAID = PlayerMap.untilLogout();
    private static final Map<java.util.UUID, Long> FROM_BEHIND = PlayerMap.untilLogout(), PARRYING = PlayerMap.untilLogout(), TOO_NEAR_TOLD = PlayerMap.untilLogout();

    /** The strike or swept hit that is landing right now. */
    private static @Nullable Blow landing;

    private SpiritWeaponHits() {}

    /** How much of a full hit a swing of this charge does: vanilla's rule. */
    public static float scaled(float charge) { return .2f + .8f * charge * charge; }

    // =========================
    // Swings
    // =========================

    /** Every tick: a swing of the main hand that has just begun and was no attack. */
    static void watchSwing(ServerPlayer player) {
        if (!player.swinging || player.swingTime != 0 || player.swingingArm == InteractionHand.OFF_HAND) return;
        ItemStack stack = SpiritWeapons.held(player);
        if (stack.isEmpty()) return;
        Pace pace = PACES.computeIfAbsent(player.getUUID(), id -> new Pace());
        long now = player.level().getGameTime();
        boolean known = Pace.between(pace.attacked, now) <= 2;
        pace.attacked = Long.MIN_VALUE;
        if (known) return;                                                // the swing of a hit: it was told when it hit
        pace.begins(now);
        if (!SpiritWeapons.chainsLead(player)) SpiritHooks.swing(player, stack, SpiritWeapons.of(stack));
    }

    /** An attack: its swing begins now, unless it began a little earlier (a chain lets the blow land later). Ticks since the swing before it. */
    private static long attacks(ServerPlayer player, ItemStack stack) {
        Pace pace = PACES.computeIfAbsent(player.getUUID(), id -> new Pace());
        long now = player.level().getGameTime();
        if (SpiritWeapons.chainsLead(player) && !pace.spent && Pace.between(pace.last, now) <= 15) {
            pace.spent = true;
            return Pace.between(pace.before, pace.last);
        }
        long rested = Pace.between(pace.last, now);
        pace.begins(now);
        pace.spent = true;
        pace.attacked = now;
        if (!SpiritWeapons.chainsLead(player)) SpiritHooks.swing(player, stack, SpiritWeapons.of(stack));
        return rested;
    }

    /** They attack now in a way that is no swing (a signature move): no draw cut until they have rested again. */
    static void attacked(ServerPlayer player) {
        Pace pace = PACES.computeIfAbsent(player.getUUID(), id -> new Pace());
        pace.begins(player.level().getGameTime());
        pace.spent = true;
    }

    private static boolean charges(ServerPlayer player) {
        ForgedWeapon weapon = player.isUsingItem() ? SpiritWeapons.of(player.getUseItem()) : null;
        return weapon != null && weapon.is(WeaponType.SPEAR);
    }

    /** A spear does nothing at point blank. HIGH: before anything that counts the attack as made. */
    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onSpiritWeaponTooNear(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getTarget() instanceof LivingEntity target)) return false;
        ForgedWeapon weapon = SpiritWeapons.of(player.getMainHandItem());
        if (weapon == null || weapon.type().minReach() <= 0 || charges(player)
                || Spells.distanceToBody(target, player.getEyePosition()) >= weapon.type().minReach()) return false;
        tellTooNear(player);
        return true;
    }

    /** Says so, once a second at most. */
    static void tellTooNear(ServerPlayer player) {
        long now = player.level().getGameTime();
        if (now - TOO_NEAR_TOLD.getOrDefault(player.getUUID(), -20L) < 20) return;
        TOO_NEAR_TOLD.put(player.getUUID(), now);
        player.sendOverlayMessage(Component.translatable("message.circle_of_inevitability.spirit_weapon.too_near").withStyle(ChatFormatting.GRAY));
    }

    /** LOWEST: whatever cancels the attack, and whatever else strikes at once (a pathway's combo), has had its turn. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onSpiritWeaponSwing(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (charges(player)) {
            SWINGS.put(player.getUUID(), new Blow(player, event.getTarget(), player.getUseItem(), Kind.CHARGE, 1, 0));
            return;
        }
        ItemStack stack = SpiritWeapons.held(player);
        if (stack.isEmpty()) {
            SWINGS.remove(player.getUUID());
            return;
        }
        float charge = player.getAttackStrengthScale(.5f);
        long rested = attacks(player, stack);
        Blow blow = new Blow(player, event.getTarget(), stack, Kind.SWING, charge, rested);
        SWINGS.put(player.getUUID(), blow);
        if (blow.weapon.type().hitsPerSecond() > VANILLA_HITS_PER_SECOND && charge >= FULL_CHARGE && event.getTarget() instanceof LivingEntity target)
            target.invulnerableTime = 0;
    }

    // =========================
    // The blow lands
    // =========================

    /** The blow of a spirit weapon this harm is, when it has just begun; null: it is none. */
    private static @Nullable Blow begins(LivingEntity victim, DamageSource source) {
        if (!(source.getEntity() instanceof ServerPlayer player) || source.getDirectEntity() != player || victim == player
                || !source.is(DamageTypes.PLAYER_ATTACK) || Spells.isSpellHit(victim) || PassedOn.now() || Tempers.isAnswering()) return null;
        if (landing != null) return landing.source == source && landing.target == victim ? landing : null;
        Blow swing = SWINGS.get(player.getUUID());
        if (swing != null && swing.tick == player.level().getGameTime() && swing.at(victim) && swing.source == null) return swing;
        if (!charges(player)) return null;
        Blow charge = new Blow(player, victim, player.getUseItem(), Kind.CHARGE, 1, 0);      // the spear's charge is no attack to the game
        SWINGS.put(player.getUUID(), charge);
        return charge;
    }

    /** The blow this harm was found to be. */
    private static @Nullable Blow goesOn(LivingEntity victim, DamageSource source) {
        Blow blow = landing;
        if (blow == null || blow.source != source) blow = source.getEntity() instanceof ServerPlayer player ? SWINGS.get(player.getUUID()) : null;
        return blow != null && blow.source == source && blow.at(victim) && !blow.done ? blow : null;
    }

    /** HIGH: what multiplies a hit later on (a curse, a resistance) counts for the spirit damage too. */
    @SubscribeEvent(priority = Priority.HIGH)
    public static void onSpiritWeaponHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || event.getAmount() <= 0) return;
        Blow blow = begins(victim, event.getSource());
        if (blow == null) return;
        blow.source = event.getSource();
        float amount = event.getAmount();
        if (blow.kind != Kind.SWEPT) {
            amount += spirit(blow);
            if (blow.kind == Kind.SWING) amount *= AttackChains.damageFactor(blow.player, victim, blow.weapon);
            blow.whole = amount;
            amount *= advantage(blow, victim, event.getSource());
        }
        if (blow.spirit) amount *= Tempers.damageFactor(blow.player, victim, blow.weapon);
        event.setAmount(Math.max(0, amount));
    }

    /** The spirit damage of this blow, if they can pay for it. If not, the weapon falls asleep. */
    private static float spirit(Blow blow) {
        if (!SpiritWeapons.awake(blow.stack)) return 0;
        float share = blow.kind == Kind.STRIKE ? blow.strength : scaled(blow.strength);
        boolean paid = blow.kind != Kind.SWING && PAID.getOrDefault(blow.player.getUUID(), -1L) == blow.tick;      // the same swing
        blow.cost = paid || blow.free || blow.player.isCreative() ? 0
                : SpiritWeapons.hitCost(blow.player, blow.weapon) * (blow.kind == Kind.SWING ? share : 1);
        if (SoulCore.getSpirituality(blow.player) < blow.cost) {
            blow.cost = 0;
            SpiritWeapons.sleep(blow.player, blow.stack, true);
            blow.weapon = SpiritWeapons.of(blow.stack);
            return 0;
        }
        blow.spirit = true;
        return SpiritWeapons.spiritDamage(blow.weapon) * share;
    }

    private static float advantage(Blow blow, LivingEntity victim, DamageSource source) {
        return switch (blow.weapon.type()) {
            case DAGGER -> {
                Long until = FROM_BEHIND.remove(blow.player.getUUID());
                yield until != null && until >= blow.tick || Flank.struckFromBehind(victim, source) ? BACKSTAB : 1;
            }
            case KATANA -> !blow.player.getOffhandItem().isEmpty() ? OFF_HAND_FULL
                    : blow.kind == Kind.SWING && blow.rested >= DRAW_TICKS ? DRAW_CUT : 1;
            default -> 1;
        };
    }

    /** What the blow comes to before armor, for the rapier. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onSpiritWeaponBeforeArmor(LivingHurtEvent event) {
        Blow blow = goesOn(event.getEntity(), event.getSource());
        if (blow == null) return;
        blow.beforeArmor = event.getAmount();
        blow.goldenHearts = event.getEntity().getAbsorptionAmount();
    }

    /** A rapier's point finds the gaps: the hit counts as if the target had 30% less armor. */
    @SubscribeEvent
    public static void onSpiritWeaponPierce(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        Blow blow = goesOn(victim, event.getSource());
        if (blow == null || !blow.weapon.is(WeaponType.RAPIER) || event.getSource().is(DamageTypeTags.BYPASSES_ARMOR)) return;
        event.setAmount(pierced(event.getAmount(), blow.beforeArmor, victim, event.getSource()));
    }

    /** What 'landed' would be, had its armor been 30% less. 'before': the hit before armor. */
    static float pierced(float landed, float before, LivingEntity victim, DamageSource source) {
        float armor = victim.getArmorValue(), toughness = (float) victim.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        if (landed <= 0 || before <= 0 || armor <= 0) return landed;
        float all = CombatRules.getDamageAfterAbsorb(victim, before, source, armor, toughness);
        return all <= 0 ? landed : landed * CombatRules.getDamageAfterAbsorb(victim, before, source, armor * ARMOR_LEFT, toughness) / all;
    }

    /** LOWEST: now it is certain that it got through. Paid once, then the chain, the temper and those around. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onSpiritWeaponLanded(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        Blow blow = goesOn(victim, event.getSource());
        if (blow == null) return;
        blow.done = true;
        if (event.getAmount() <= 0 && victim.getAbsorptionAmount() >= blow.goldenHearts) return;
        blow.landed = true;
        ServerPlayer player = blow.player;
        if (blow.spirit && blow.kind != Kind.SWEPT) {
            if (blow.cost > 0) SoulCore.setSpirituality(player, SoulCore.getSpirituality(player) - blow.cost);
            if (!blow.free) PAID.put(player.getUUID(), blow.tick);
        }
        if (blow.kind == Kind.SWING && blow.strength >= CHAIN_CHARGE) SpiritHooks.hit(player, victim, blow.stack, blow.weapon);
        if (blow.spirit) SpiritHooks.temperHit(player, victim, blow.stack, blow.weapon, event.getAmount());
        if (blow.kind == Kind.SWING && !SpiritWeapons.chainsLead(player)) sweep(blow, victim);
    }

    // =========================
    // Those around
    // =========================

    private static void sweep(Blow blow, LivingEntity aimed) {
        if (!(blow.player.level() instanceof ServerLevel sl)) return;
        ServerPlayer player = blow.player;
        List<LivingEntity> others;
        float share = 1;
        if (blow.weapon.is(WeaponType.SCYTHE)) {
            others = inHalfCircle(player, sl, player.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE));
        } else if (blow.weapon.is(WeaponType.SWORD) && blow.strength >= FULL_CHARGE) {
            others = beside(player, sl, aimed, player.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE));
            share = SWORD_SWEEP;
        } else return;
        others.remove(aimed);
        if (others.isEmpty()) return;
        Spells.sound(sl, player.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1f, blow.weapon.is(WeaponType.SCYTHE) ? .7f : 1f);
        for (LivingEntity other : others) {
            Blow swept = new Blow(player, other, blow.stack, Kind.SWEPT, share, 0);
            swept.spirit = blow.spirit;
            swept.weapon = blow.weapon;
            land(swept, other, blow.whole * share, player.damageSources().playerAttack(player));
        }
    }

    /** The enemies within 'reach' in the half circle before this player, whom they can see: who a scythe hits. */
    public static List<LivingEntity> inHalfCircle(ServerPlayer player, ServerLevel sl, double reach) {
        List<LivingEntity> found = new ArrayList<>();
        Vec3 look = Spells.flatLook(player);
        for (LivingEntity other : Spells.enemiesAround(player, sl, player.getEyePosition(), reach))
            if (other.position().subtract(player.position()).multiply(1, 0, 1).dot(look) >= 0 && player.hasLineOfSight(other)) found.add(other);
        return found;
    }

    /** The enemies within a block of 'aimed' and within 'reach': who a sword sweeps along (and 'aimed' itself). */
    public static List<LivingEntity> beside(ServerPlayer player, ServerLevel sl, LivingEntity aimed, double reach) {
        List<LivingEntity> found = new ArrayList<>();
        AABB near = aimed.getBoundingBox().inflate(SWEEP_WIDTH, .25, SWEEP_WIDTH);
        for (LivingEntity other : Spells.enemiesAround(player, sl, player.getEyePosition(), reach))
            if (near.intersects(other.getBoundingBox())) found.add(other);
        return found;
    }

    // =========================
    // Strikes of moves
    // =========================

    static boolean strike(ServerPlayer player, LivingEntity target, ItemStack stack, float share, boolean free) {
        ForgedWeapon weapon = SpiritWeapons.of(stack);
        if (weapon == null || share <= 0 || target == player || !target.isAlive() || landing != null || PassedOn.now()
                || !(player.level() instanceof ServerLevel sl)) return false;
        // in the hand its damage stands in the holder's own (with a potion of Strength); a thrown one goes by its metal
        float metal = player.getMainHandItem() == stack ? (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE) : SpiritWeapons.metalDamage(weapon);
        DamageSource source = player.damageSources().playerAttack(player);
        Blow blow = new Blow(player, target, stack, Kind.STRIKE, share, 0);
        blow.free = free;
        land(blow, target, EnchantmentHelper.modifyDamage(sl, stack, target, source, metal) * share, source);
        return blow.landed;
    }

    /** Hits 'target' with 'amount' as this blow, past the invulnerability another hit left behind. */
    private static void land(Blow blow, LivingEntity target, float amount, DamageSource source) {
        Blow before = landing;
        blow.source = source;
        landing = blow;
        try {
            target.invulnerableTime = 0;
            target.hurt(source, amount);
        } finally {
            landing = before;
        }
        blow.player.setLastHurtMob(target);
    }

    static void nextFromBehind(ServerPlayer player, int ticks) {
        FROM_BEHIND.put(player.getUUID(), player.level().getGameTime() + ticks);
    }

    // =========================
    // The sword's parry
    // =========================

    /** Raises the sword: for a moment the next hit does half. */
    static void parry(ServerPlayer player, ItemStack sword) {
        PARRYING.put(player.getUUID(), player.level().getGameTime() + PARRY_TICKS);
        player.getCooldowns().addCooldown(sword, PARRY_TICKS + PARRY_COOLDOWN);
        Spells.sound(player.level(), player.position(), SoundEvents.AMETHYST_BLOCK_CHIME, .5f, 1.6f);
    }

    /** Whether their sword is raised right now. Server only. */
    public static boolean isParrying(Player player) {
        ForgedWeapon weapon = SpiritWeapons.of(player.getMainHandItem());
        return weapon != null && weapon.is(WeaponType.SWORD) && PARRYING.getOrDefault(player.getUUID(), 0L) > player.level().getGameTime();
    }

    @SubscribeEvent
    public static void onSpiritWeaponParry(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getAmount() <= 0 || !isParrying(player)
                || !Parry.catchable(event.getSource()) || PassedOn.now()) return;
        PARRYING.remove(player.getUUID());
        event.setAmount(event.getAmount() * PARRY_KEEPS);
        player.getCooldowns().addCooldown(player.getMainHandItem(), PARRY_COOLDOWN);
        Spells.sound(player.level(), player.position(), SoundEvents.SHIELD_BLOCK.value(), 1f, 1.5f);
    }
}
