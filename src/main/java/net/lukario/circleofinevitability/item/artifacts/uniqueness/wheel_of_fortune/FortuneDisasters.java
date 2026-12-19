package net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.DamageLimit;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Weighted;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.Misfortune.Mishap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * Wheel of Fortune, part 6: what happens when the MISFORTUNE bar fills.
 *
 *   FortuneDisasters.trigger(target, strength, source)   // a disaster on 'target' now; strength 0..1, 1 = a full bar
 *   FortuneDisasters.strike(entity)                      // the full-bar disaster on 'entity' and the bar back to 0
 *   FortuneDisasters.hexFill(hex, luck)                  // Misfortune gained per second from Hex over 100 (pure)
 *   FortuneDisasters.levelFor(strength)                  // the Misfortune level its mishaps strike at (pure)
 *   FortuneDisasters.addListener((victim, disaster, strength, source) -> ...)
 *
 * Rules, for every living thing with bars, not only whoever holds the die (numbers: WheelOfFortuneTuning, part 6):
 *  - MISFORTUNE at DISASTER_AT (100): a disaster strikes it, then the bar drops to 0. Its strength is 1, halved for a
 *    player who carries the die in the inventory (dormant).
 *  - HEX above 100 slowly fills MISFORTUNE: (Hex - 100) / 100 * MISFORTUNE_PER_SECOND_AT_FULL_HEX each second (0.5 at Hex 200).
 *    A dormant die holder fills at a quarter of that, like every other bar.
 *  - Downside 2, Luck draws envy: at ENVY_LUCK (150) Luck or more, MISFORTUNE fills ENVY_MULTIPLIER (2) times as fast. A
 *    FortuneBars fill modifier, so it covers every gain through FortuneBars.add (Hex, a Misfortune curse, the die).
 *    Transfers (Give away) and addExact are not fills and are left alone.
 *  - hookIntoBars() joins these to the bars; WheelOfFortuneWiring calls it (part 6).
 *
 * A disaster is one of the curse's own mishaps (status/Misfortune), struck at a set level (levelFor(strength): DISASTER_MIN_LEVEL 4 at the
 * weakest, 10 at full) by whoever laid it (nobody for a full bar), whether or not the target carries a curse:
 *   Rockfall (falling stones, 1 to 3), Calamity, Crushing weight (gravity crush), Withering, Thunderstruck (lightning),
 *   Meteor storm, Chain of mishaps (two or three in a row), Doom, and Turn of the wheel (part of its Luck turns to Hex and
 *   its Fortune is lost). Bigger ones need a higher level (strength), like the curse's own.
 * A player is never killed by a disaster: each hit is held to DISASTER_PLAYER_HIT_SHARE of its maximum health times the strength
 * (at least 2) and leaves it at 1 heart or more, its wither is cut to Wither I for 3 seconds, and its meteor storm is
 * three capped falling stones. Mobs take the curse's full numbers.
 *
 * Cash in (part 9) drops the holder's Misfortune onto an aimed target: trigger(target, misfortune / 100, holder). It does
 * nothing to the holder's own bar; the caller empties that. The guide: docs/SPELL_KIT.md, "Misfortune disasters".
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FortuneDisasters {

    /** Runs after each disaster. 'source' = who dropped it on the victim (null for a full bar). */
    @FunctionalInterface
    public interface Listener {
        void struck(LivingEntity victim, Disaster disaster, double strength, LivingEntity source);
    }

    public enum Disaster {
        ROCKFALL("Rockfall", Mishap.FALLING_STONE, 4),
        HEXFIRE("Hexfire", Mishap.HEXFIRE, 2),
        RUIN("Ruin", Mishap.RUIN, 2),
        STARFALL("Starfall", Mishap.STARFALL, 1),
        ABYSS("The abyss", Mishap.ABYSS, 1),
        CATACLYSM("Cataclysm", Mishap.CATACLYSM, 1),
        ANNIHILATION("Annihilation", Mishap.ANNIHILATION, 1),
        CALAMITY("Calamity", Mishap.CALAMITY, 4),
        CRUSHING_WEIGHT("Crushing weight", Mishap.GRAVITY_CRUSH, 2),
        WITHERING("Withering", Mishap.WITHERING, 2),
        THUNDERSTRUCK("Thunderstruck", Mishap.LIGHTNING, 2),
        METEOR_STORM("Meteor storm", Mishap.METEOR_STORM, 1),
        CHAIN_OF_MISHAPS("Chain of mishaps", Mishap.CALAMITY, 2),
        DOOM("Doom", Mishap.DOOM, 1),
        TURN_OF_THE_WHEEL("Turn of the wheel", Mishap.STUMBLE, 2);

        public final String title;
        /** The curse's mishap it is built on; it needs that mishap's level to come up. */
        public final Mishap mishap;
        public final int weight;

        Disaster(String title, Mishap mishap, int weight) {
            this.title = title;
            this.mishap = mishap;
            this.weight = weight;
        }

        public boolean allowedAt(int level) {
            return mishap.fromLevel <= level;
        }
    }

    // Every number is in WheelOfFortuneTuning (the "Misfortune (part 6)" section), read where it is used.
    /** Ticks between looks at an entity's bars. */
    public static int CHECK_EVERY = 20;

    private static final List<Listener> LISTENERS = new ArrayList<>();

    private FortuneDisasters() {}

    public static void addListener(Listener listener) {
        LISTENERS.add(listener);
    }

    // =========================
    // Pure numbers
    // =========================

    /**
     * The curse level a disaster of this strength strikes at: DISASTER_MIN_LEVEL at 0, 10 at 1, and past 1 ten levels
     * a point (strength 10 = Misfortune 100).
     */
    public static int levelFor(double strength) {
        double s = clampStrength(strength);
        int min = WheelOfFortuneTuning.DISASTER_MIN_LEVEL;
        if (s > 1) return Math.clamp(Math.round(10 * s), Misfortune.MAX_LEVEL, Misfortune.TOP);
        return (int) Math.clamp(Math.round(min + (Misfortune.MAX_LEVEL - min) * s), 1, Misfortune.MAX_LEVEL);
    }

    /** A disaster's strength: 0 to 10 (1 = the old full bar, 10 = Misfortune 100). */
    private static double clampStrength(double v) {
        return Double.isFinite(v) ? Math.max(0, Math.min(10, v)) : 0;
    }

    /** Misfortune gained per second from Hex over 100, before rate and envy. 0 at Hex 100 or less. */
    public static double hexFill(double hex) {
        return Double.isFinite(hex) ? WheelOfFortuneTuning.misfortunePerSecond(hex, 0) : 0;
    }

    /** Downside 2: how many times as fast Misfortune fills at this Luck. */
    public static double envy(double luck) {
        return WheelOfFortuneTuning.misfortuneFillMultiplier(luck);
    }

    /** The disasters a strike at this level can be. */
    public static List<Disaster> allowed(int level) {
        List<Disaster> list = new ArrayList<>();
        for (Disaster d : Disaster.values()) if (d.allowedAt(level)) list.add(d);
        return list;
    }

    // =========================
    // Striking
    // =========================

    /** The full-bar disaster: empties its MISFORTUNE bar and strikes 'entity' (strength 1, halved for a dormant die). */
    public static Disaster strike(LivingEntity entity) {
        FortuneBars.set(entity, FortuneBars.Bar.MISFORTUNE, 0);
        double strength = entity instanceof Player p && dormant(p) ? WheelOfFortune.DORMANT_POWER : 1;
        return trigger(entity, strength, null);
    }

    /** A disaster on 'target' now, at 'strength' (0..1; 1 = a full bar). Null if none came (immune, dead, client, 0). */
    public static Disaster trigger(LivingEntity target, double strength, LivingEntity source) {
        if (target == null || !(target.level() instanceof ServerLevel sl) || !target.isAlive()) return null;
        if (!(strength > 0)) return null;
        if (target instanceof Player p && (p.isCreative() || p.isSpectator())) return null;
        if (Misfortune.isImmune(target)) return null;
        double s = clampStrength(strength);
        int level = levelFor(s);
        List<Disaster> pool = allowed(level);
        Disaster disaster = Weighted.pick(pool, d -> d.weight, target.getRandom()::nextInt);
        if (disaster == null) return null;
        trigger(target, disaster, s, source);
        return disaster;
    }

    /** That disaster on 'target' now (for tests and for a power that picks its own). */
    public static void trigger(LivingEntity target, Disaster disaster, double strength, LivingEntity source) {
        if (target == null || !(target.level() instanceof ServerLevel sl) || !target.isAlive()) return;
        double s = clampStrength(strength);
        int level = levelFor(s);
        Player by = source instanceof Player p && source != target ? p : null;
        announce(sl, target, disaster);
        switch (disaster) {
            case ROCKFALL -> {
                int stones = 1 + (int) Math.round(2 * Math.min(1, s));
                Later.times(sl, 0, 10, stones, i -> mishap(target, Mishap.FALLING_STONE, level, by, s));
            }
            case CHAIN_OF_MISHAPS -> {
                int links = s >= 0.75 ? 3 : 2;
                Mishap[] chain = {Mishap.STUMBLE, Mishap.FALLING_STONE, Mishap.CALAMITY};
                Later.times(sl, 0, 15, links, i -> mishap(target, chain[3 - links + i], level, by, s));
            }
            case TURN_OF_THE_WHEEL -> {
                double luck = FortuneBars.get(target, FortuneBars.Bar.LUCK);
                double turned = luck * WheelOfFortuneTuning.DISASTER_TURN_SHARE * Math.min(1, s);
                if (turned > 0) FortuneBars.addExact(target, FortuneBars.Bar.HEX, FortuneBars.spend(target, FortuneBars.Bar.LUCK, turned));
                FortuneBars.spend(target, FortuneBars.Bar.FORTUNE, WheelOfFortuneTuning.DISASTER_AT * s);   // its good fortune turns too
                mishap(target, Mishap.STUMBLE, level, by, s);
            }
            case METEOR_STORM -> {
                if (target instanceof Player) {
                    // The curse's own storm hits players later, out of reach of the cap: stones that are capped instead.
                    Later.times(sl, 0, 12, 3, i -> {
                        meteorFx(sl, target);
                        mishap(target, Mishap.FALLING_STONE, level, by, s);
                    });
                } else mishap(target, Mishap.METEOR_STORM, level, by, s);
            }
            default -> mishap(target, disaster.mishap, level, by, s);
        }
        for (Listener listener : LISTENERS) {
            try {
                listener.struck(target, disaster, s, source);
            } catch (Exception e) {
                CircleOfInevitability.LOGGER.error("A Wheel of Fortune disaster listener failed", e);
            }
        }
    }

    /** The most one disaster hit may take from this player now (at least the floor stays). Mobs: no limit. */
    public static float playerCap(LivingEntity victim, double strength) {
        if (!(victim instanceof Player)) return Float.MAX_VALUE;
        float share = Math.max(2f, victim.getMaxHealth() * WheelOfFortuneTuning.DISASTER_PLAYER_HIT_SHARE * (float) clamp01(strength));
        return Math.max(0f, Math.min(share, victim.getHealth() - WheelOfFortuneTuning.DISASTER_PLAYER_FLOOR));
    }

    private static void mishap(LivingEntity victim, Mishap mishap, int level, Player source, double strength) {
        if (!victim.isAlive() || victim.isRemoved()) return;
        DamageLimit.run(victim, playerCap(victim, strength), () -> Misfortune.befall(victim, mishap, level, source));
        soften(victim);
    }

    /** A player's lasting wither from a disaster is cut to Wither I for a few seconds, so the floor holds. */
    private static void soften(LivingEntity victim) {
        if (!(victim instanceof Player) || !victim.hasEffect(MobEffects.WITHER)) return;
        MobEffectInstance wither = victim.getEffect(MobEffects.WITHER);
        if (wither == null || wither.getAmplifier() <= 0 && wither.getDuration() <= WheelOfFortuneTuning.DISASTER_SOFT_WITHER_TICKS) return;
        victim.removeEffect(MobEffects.WITHER);
        victim.addEffect(new MobEffectInstance(MobEffects.WITHER, WheelOfFortuneTuning.DISASTER_SOFT_WITHER_TICKS, 0));
    }

    private static void meteorFx(ServerLevel sl, LivingEntity victim) {
        for (int y = 0; y < 10; y++)
            sl.sendParticles(ParticleTypes.FLAME, victim.getX(), victim.getY() + 10 - y, victim.getZ(), 3, .15, .2, .15, .01);
        sl.sendParticles(ParticleTypes.EXPLOSION, victim.getX(), victim.getY() + .5, victim.getZ(), 2, .4, .2, .4, 0);
        Spells.sound(sl, victim.position(), SoundEvents.GENERIC_EXPLODE.value(), .8f, .8f);
    }

    private static void announce(ServerLevel sl, LivingEntity victim, Disaster disaster) {
        SpellFx.shockRing(sl, victim.position(), 2.5, 0xFF5A2A7A, 14, 0);
        sl.sendParticles(ParticleTypes.SQUID_INK, victim.getX(), victim.getY() + 1.2, victim.getZ(), 25, .5, .6, .5, .02);
        Spells.sound(sl, victim.position(), SoundEvents.WITHER_AMBIENT, .7f, .6f);
        if (victim instanceof ServerPlayer player)
            player.sendOverlayMessage(Component.literal("Misfortune strikes: " + disaster.title));
    }

    // =========================
    // Filling and the full bar
    // =========================

    private static boolean hooked;

    /**
     * Joins the bars (from WheelOfFortuneWiring, part 6): Luck 150+ doubles every Misfortune gain (downside 2), and the
     * MISFORTUNE bar reaching 100 strikes a disaster one tick later. Safe to call more than once.
     */
    public static synchronized void hookIntoBars() {
        if (hooked) return;
        hooked = true;
        FortuneBars.addFillModifier((entity, bar, amount) -> bar == FortuneBars.Bar.MISFORTUNE && amount > 0
                ? envy(FortuneBars.get(entity, FortuneBars.Bar.LUCK)) : 1);
        // Since 2026-12-19 (luka) the bar IS the Misfortune curse (status/Misfortune strikes mishaps from it every second);
        // a full bar no longer strikes one disaster.
    }

    /** Strikes only if the bar is still full (the tick and the listener can both ask; the first empties it). */
    public static Disaster strikeIfFull(LivingEntity entity) {
        if (true) return null;                                    // retired 2026-12-19: status/Misfortune strikes from the level
        if (entity == null || !entity.isAlive() || entity.isRemoved() || entity.level().isClientSide()) return null;
        if (FortuneBars.get(entity, FortuneBars.Bar.MISFORTUNE) < WheelOfFortuneTuning.DISASTER_AT) return null;
        return strike(entity);
    }

    @SubscribeEvent
    public static void onFortuneDisastersTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide() || CHECK_EVERY <= 0 || entity.tickCount % CHECK_EVERY != 0 || !entity.isAlive()) return;
        tick(entity, CHECK_EVERY / 20.0);
    }

    /**
     * One look at an entity's bars, 'seconds' after the last: Hex over 100 fills Misfortune (times envy and the dormant
     * rate), and a full bar strikes. Public for tests.
     */
    public static void tick(LivingEntity entity, double seconds) {
        double fill = hexFill(FortuneBars.get(entity, FortuneBars.Bar.HEX)) * seconds
                * envy(FortuneBars.get(entity, FortuneBars.Bar.LUCK)) * rate(entity);
        // Exact: envy and the dormant rate are counted here already, so other fill modifiers do not count them again.
        if (fill > 0) FortuneBars.addExact(entity, FortuneBars.Bar.MISFORTUNE, fill);
        strikeIfFull(entity);
    }

    /** How fast this entity's bars fill: a quarter for a player who carries the die without holding it. */
    public static double rate(LivingEntity entity) {
        return entity instanceof Player p && dormant(p) ? WheelOfFortune.DORMANT_RATE : 1;
    }

    /** Carries the die in the inventory but holds it in neither hand. */
    public static boolean dormant(Player player) {
        return player instanceof ServerPlayer sp && WheelOfFortune.carries(sp) && !WheelOfFortune.awake(player);
    }

    private static double clamp01(double v) {
        return Double.isFinite(v) ? Math.max(0, Math.min(1, v)) : 0;
    }
}
