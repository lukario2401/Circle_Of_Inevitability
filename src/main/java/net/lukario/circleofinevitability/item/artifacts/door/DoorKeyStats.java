package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The unsealed Door's KEY form: the key held as a weapon (door-unsealed/CONTRACT.md, part 2). While DoorUnsealed.form
 * is KEY and the key is in the bearer's main hand:
 *
 *   +20 attack damage        the key's bit cuts like the edge of a door slammed shut
 *   +3 attack speed          the hand turns the key before the eye can follow (4 swings a second becomes 7)
 *   +25% crit chance         a charged swing that is not already a critical rolls for one (x1.5, like a vanilla crit)
 *   half ignores armor       half of each blow goes round the armor, through a door only the key can see
 *
 * The first two are attribute modifiers (Physique.keep, transient, fixed ids), checked every tick, so they leave the
 * moment the key leaves the main hand or the form changes, and never outlive a relog. The last two are damage events:
 * they touch only the bearer's own swings (a melee player attack that is not an ability's Spells.strike) and Door
 * Thrust's second blow (DoorThrust.isThrusting).
 *
 * Nothing here works during the 1.5 s form swap (DoorUnsealed.swapping), in the Spirit World (DoorHidden blocks every
 * blow anyway) or for a player who has not unsealed the key. The sealed key keeps its neutral stats.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DoorKeyStats {

    private DoorKeyStats() {}

    // ---------- the numbers (Luka's, Dec 16)

    public static final double ATTACK_DAMAGE = 20.0;
    /** Added to the hand's attack speed (a player's base is 4 swings a second; the key has no weapon stats of its own). */
    public static final double ATTACK_SPEED = 3.0;
    /** The chance a charged swing that is not already a critical becomes one. */
    public static final float CRIT_CHANCE = 0.25f;
    /** What a critical does to the blow: the same as a vanilla critical. */
    public static final float CRIT_MULTIPLIER = 1.5f;
    /** A swing at least this charged can crit (vanilla's own threshold). */
    public static final float CRIT_CHARGE = 0.9f;
    /** The share of each blow that ignores armor. */
    public static final float ARMOR_PIERCE = 0.5f;

    public static final Identifier DAMAGE_ID = Physique.id("door_unsealed_key_damage");
    public static final Identifier SPEED_ID = Physique.id("door_unsealed_key_speed");

    // ---------- seams for the game tests: each player's own, for tests run side by side (the game uses DoorUnsealed)

    static final Map<UUID, DoorUnsealed.Form> TEST_FORM = new ConcurrentHashMap<>();
    static final Set<UUID> TEST_SWAPPING = ConcurrentHashMap.newKeySet();
    /** A number in [0, 1) for the crit roll. */
    static final Map<UUID, Double> TEST_ROLL = new ConcurrentHashMap<>();

    static void resetSeams(Player player) {
        TEST_FORM.remove(player.getUUID());
        TEST_SWAPPING.remove(player.getUUID());
        TEST_ROLL.remove(player.getUUID());
    }

    private static DoorUnsealed.Form form(Player player) {
        DoorUnsealed.Form test = TEST_FORM.get(player.getUUID());
        return test != null ? test : DoorUnsealed.form(player);
    }

    private static boolean swapping(Player player) {
        return TEST_SWAPPING.contains(player.getUUID()) || !TEST_FORM.containsKey(player.getUUID()) && DoorUnsealed.swapping(player);
    }

    // ---------- the contract

    /** True while this player is in KEY form, the key in the main hand, not mid-swap: the key's stats are on. */
    public static boolean active(Player player) {
        return player != null && player.isAlive() && !player.isSpectator()
                && form(player) == DoorUnsealed.Form.KEY
                && DoorUniqueness.isKey(player.getMainHandItem())
                && !swapping(player);
    }

    /** True while the key's stats are wanted on this player: as active(), but kept through a swap (no flicker). */
    static boolean wanted(Player player) {
        return player != null && player.isAlive() && !player.isSpectator()
                && form(player) == DoorUnsealed.Form.KEY
                && DoorUniqueness.isKey(player.getMainHandItem());
    }

    /** Puts the two attribute modifiers on or takes them off. Cheap when nothing changes: call it every tick. */
    public static void apply(Player player) {
        boolean on = wanted(player);
        Physique.keep(player, Attributes.ATTACK_DAMAGE, DAMAGE_ID, ATTACK_DAMAGE, AttributeModifier.Operation.ADD_VALUE, on);
        Physique.keep(player, Attributes.ATTACK_SPEED, SPEED_ID, ATTACK_SPEED, AttributeModifier.Operation.ADD_VALUE, on);
    }

    /** Takes both modifiers off, whatever the form. */
    public static void clear(Player player) {
        Physique.remove(player, Attributes.ATTACK_DAMAGE, DAMAGE_ID);
        Physique.remove(player, Attributes.ATTACK_SPEED, SPEED_ID);
    }

    /** True while both modifiers are on this player (tests and the tooltip). */
    public static boolean applied(Player player) {
        return Physique.has(player, Attributes.ATTACK_DAMAGE, DAMAGE_ID) && Physique.has(player, Attributes.ATTACK_SPEED, SPEED_ID);
    }

    /**
     * The bearer's own swing landing on 'victim': a melee player attack, struck by the player's hand (not an arrow,
     * not an ability's Spells.strike). Null if it is anything else.
     */
    static ServerPlayer swinger(DamageSource source, LivingEntity victim) {
        if (!(source.getEntity() instanceof ServerPlayer player) || source.getDirectEntity() != player) return null;
        if (!source.is(DamageTypes.PLAYER_ATTACK) || Spells.isSpellHit(victim) || player == victim) return null;
        return player;
    }

    // ---------- armor: the vanilla rule, so half of it can be undone

    /** What 'damage' comes to after this much armor and toughness (vanilla's CombatRules, without Breach). */
    public static float afterArmor(float damage, float armor, float toughness) {
        if (armor <= 0f || damage <= 0f) return damage;
        float give = 2f + toughness / 4f;
        float effective = Mth.clamp(armor - damage / give, armor * 0.2f, 20f);
        return damage * (1f - effective / 25f);
    }

    /**
     * The blow after armor, with ARMOR_PIERCE of it going round the armor: 'landed' is what the game made of it (armor,
     * Protection, Resistance), 'before' what it was before any of that. Only armor's own part is given back, scaled by
     * whatever else softened the blow, so Protection and Resistance still count in full.
     */
    public static float pierced(float landed, float before, float armor, float toughness) {
        if (landed <= 0f || before <= 0f || armor <= 0f) return landed;
        float armored = afterArmor(before, armor, toughness);
        if (armored <= 0f || armored >= before) return landed;
        float wanted = before * ARMOR_PIERCE + armored * (1f - ARMOR_PIERCE);              // half round the armor
        return landed * (wanted / armored);
    }

    // =========================
    // Events
    // =========================

    /** Every tick: the stats are on exactly while wanted. */
    @SubscribeEvent
    public static void onDoorKeyStatsTick(TickEvent.PlayerTickEvent.Post event) {
        if (event.player() instanceof ServerPlayer player) apply(player);
    }

    @SubscribeEvent
    public static void onDoorKeyStatsLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) clear(player);       // SWINGS forgets them by itself
    }

    @SubscribeEvent
    public static void onDoorKeyStatsClone(PlayerEvent.Clone event) {
        if (event.getEntity() instanceof ServerPlayer player) clear(player);     // the tick puts them back if wanted
    }

    /** How charged a swing was, read before vanilla resets the charge (it is ~0 by the time the blow lands). */
    private record Swing(long tick, float charge, boolean vanillaCrit) {}

    private static final Map<UUID, Swing> SWINGS = PlayerMap.untilLogout();

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onDoorKeyStatsSwing(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !active(player)) return;
        float charge = player.getAttackStrengthScale(0.5f);
        SWINGS.put(player.getUUID(), new Swing(player.level().getGameTime(), charge, vanillaCrit(player, charge)));
    }

    /** Vanilla's own rule for a falling critical, so the key never crits a crit. */
    static boolean vanillaCrit(Player player, float charge) {
        return charge > CRIT_CHARGE && player.fallDistance > 0 && !player.onGround() && !player.onClimbable()
                && !player.isInWater() && !player.hasEffect(MobEffects.BLINDNESS) && !player.isPassenger()
                && !player.isSprinting();
    }

    /** The swing this blow belongs to, if it was this tick (or last, for a blow that lands a tick late). */
    private static Swing swingOf(ServerPlayer player) {
        Swing swing = SWINGS.get(player.getUUID());
        if (swing == null) return null;
        return player.level().getGameTime() - swing.tick() <= 1 ? swing : null;
    }

    /** +25% crit chance: a charged key swing that is not already a critical may become one. */
    @SubscribeEvent
    public static void onDoorKeyStatsCrit(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || event.getAmount() <= 0f || DoorThrust.isThrusting(victim)) return;
        ServerPlayer player = swinger(event.getSource(), victim);
        if (player == null || !active(player)) return;
        Swing swing = swingOf(player);
        if (swing == null || swing.vanillaCrit() || swing.charge() < CRIT_CHARGE) return;
        SWINGS.remove(player.getUUID());                                                    // one roll per swing (sweeps share it)
        Double roll = TEST_ROLL.get(player.getUUID());
        if ((roll != null ? roll : ThreadLocalRandom.current().nextDouble()) >= CRIT_CHANCE) return;
        event.setAmount(event.getAmount() * CRIT_MULTIPLIER);
        critFx(player, victim);
    }

    /** The blow before armor, by the entity it lands on (only between its hurt and damage events). */
    private record Blow(long tick, float before) {}

    private static final Map<UUID, Blow> BLOWS = new HashMap<>();

    /** Last word before armor: remember what the blow comes to, for the armor half and for Door Thrust. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onDoorKeyStatsBeforeArmor(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || event.getAmount() <= 0f) return;
        if (!DoorThrust.isThrusting(victim)) {
            ServerPlayer player = swinger(event.getSource(), victim);
            if (player == null || !active(player)) return;
        }
        long now = victim.level().getGameTime();
        if (BLOWS.size() > 64) BLOWS.values().removeIf(b -> now - b.tick() > 1);           // a blow cancelled midway
        BLOWS.put(victim.getUUID(), new Blow(now, event.getAmount()));
    }

    /** Half of each blow ignores armor. Before Spells.strikeTrue's LOW override, which still has the last word. */
    @SubscribeEvent
    public static void onDoorKeyStatsPierce(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return;
        Blow blow = BLOWS.get(victim.getUUID());
        if (blow == null || victim.level().getGameTime() - blow.tick() > 1) return;
        if (event.getSource().is(DamageTypeTags.BYPASSES_ARMOR)) return;                    // nothing to go round
        float armor = victim.getArmorValue();
        float toughness = (float) victim.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        event.setAmount(pierced(event.getAmount(), blow.before(), armor, toughness));
    }

    /** Clean up after every blow, landed or not, and tell Door Thrust a key swing landed. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onDoorKeyStatsLanded(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return;
        Blow blow = BLOWS.remove(victim.getUUID());
        if (blow == null || victim.level().getGameTime() - blow.tick() > 1 || DoorThrust.isThrusting(victim)) return;
        ServerPlayer player = swinger(event.getSource(), victim);
        if (player != null && event.getAmount() > 0f) DoorThrust.landed(player, victim, blow.before());
    }

    /** The blow before armor that is landing on 'victim' right now, or -1 (Door Thrust reads it mid-hit). */
    public static float blowBeforeArmor(LivingEntity victim) {
        Blow blow = BLOWS.get(victim.getUUID());
        return blow == null ? -1f : blow.before();
    }

    // ---------- looks

    /** A key's critical: vanilla's crit stars and sound, with a glint of starlight through a keyhole. */
    private static void critFx(ServerPlayer player, LivingEntity victim) {
        if (!(victim.level() instanceof ServerLevel sl)) return;
        Vec3 at = victim.position().add(0, victim.getBbHeight() * 0.6, 0);
        sl.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 14, 0.3, 0.35, 0.3, 0.25);
        sl.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 4, 0.15, 0.2, 0.15, 0.03);
        Spells.sound(sl, at, SoundEvents.PLAYER_ATTACK_CRIT, 1f, 1.15f);
        Spells.sound(sl, at, SoundEvents.AMETHYST_BLOCK_CHIME, 0.5f, 1.8f);
    }

    // ---------- for the tooltip and the docs

    /** One line per stat, in the words the docs use. */
    public static String[] describe() {
        return new String[] {
                "+" + (int) ATTACK_DAMAGE + " attack damage",
                "much faster swings (+" + ATTACK_SPEED + " attack speed)",
                "+" + Math.round(CRIT_CHANCE * 100) + "% critical chance on a charged swing",
                Math.round(ARMOR_PIERCE * 100) + "% of each blow ignores armor"
        };
    }

    /** For a test: forget remembered swings and blows. */
    static void forgetAll() {
        SWINGS.clear();
        BLOWS.clear();
    }
}
