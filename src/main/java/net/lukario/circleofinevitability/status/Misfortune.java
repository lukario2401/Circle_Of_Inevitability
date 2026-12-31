package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.DamageFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.fate.DisasterBalance;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.fate.Fate;
import net.lukario.circleofinevitability.fate.WheelTier;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Misfortune: an entity's luck is taken. Since 2026-12-19 (luka) it is ONE number with the die's Misfortune bar: its level
 * IS fate/FortuneBars' MISFORTUNE bar (0 to TOP, 100), read whole. 10 is the old top curse, and stays exactly as bad;
 * past 10 mishaps come more often, hit harder and new ones join (fate/DisasterBalance). There is no timer any more:
 * every mishap uses some of it up (cost(mishap)), so it fades as it strikes. Powers still lay up to MAX_LEVEL (10)
 * with their own caps; the die can push it higher. Works from any class/ability, on players and mobs:
 *
 *   Misfortune.add(target, player, 3, 3, 400);          // 3 levels at once, 3 at most (the ticks are no longer used)
 *   Misfortune.add(target, player, 1, 5, 400);          // one more level, up to 5 (a field that worsens it each beat)
 *   Misfortune.add(target, player, 2, 5, 400, true);    // Catastrophe: its worst mishap is a disaster
 *   Misfortune.level(entity)    Misfortune.ticksLeft(entity)    Misfortune.clear(target)
 *   Misfortune.sourceId(entity)                         // who laid it (the last to add to it), or null
 *   Misfortune.addImmunity(entity -> ...)               // some cannot be cursed (a Pathway's own authority)
 *   Misfortune.addHalfLevels(entity -> ...)             // some carry only half the levels (bosses)
 *   Misfortune.addListener((victim, mishap, source) -> ...)   // the look and sound of each mishap
 *   Misfortune.addCertain(target, you, 5, 100)          // nothing its own Pathway has turns it away, and its mishaps strike it
 *   Misfortune.happensNow(target, 1)                    // its next mishap, now, one step worse (null: it has none)
 *   Misfortune.takeAll(target)                          // all of it is taken from it: how much it was
 *
 * The mishaps (each needs its level; one is picked at random from those the level allows):
 *   STUMBLE        1  Slowness IV for STUMBLE_TICKS and a little trip
 *   FUMBLE         2  its next blow is FUMBLE_CUT weaker; equipment is untouched
 *   BACKFIRE       3  the next projectile fizzles harmlessly instead of hitting a bystander
 *   FALLING_STONE  4  magic damage, STONE_SHARE of its maximum health, from nobody (DamageFx counts it as the source's)
 *   CALAMITY       5  a disaster: CALAMITY_SHARE of its maximum health (CATASTROPHE_SHARE, and it is thrown up, with
 *                     Catastrophe)
 *   GRAVITY_CRUSH 6, WITHERING 6, LIGHTNING 7, METEOR_STORM 8, SEISMIC_BURST 9, DOOM 10: the old disasters
 *   HEXFIRE 15, RUIN 25, STARFALL 40, ABYSS 60, CATACLYSM 80, ANNIHILATION 100: past the old top (2026-12-19)
 * Players roll only up to CALAMITY while at 10 or less, as before; past 10 everything up to their level can come.
 * The damage itself is here; how a mishap looks and sounds is up to a listener.
 *
 * Adding again never lowers the level. Saved with the entity (the bar). addSpared(...) keeps a creature's own Misfortune
 * from striking it (the Wheel of Fortune's holder): it still carries it, to give away or cash in.
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Misfortune {

    public enum Mishap {
        STUMBLE(1), FUMBLE(2), BACKFIRE(3), FALLING_STONE(4), CALAMITY(5),
        GRAVITY_CRUSH(6), WITHERING(6), LIGHTNING(7), METEOR_STORM(8), SEISMIC_BURST(9), DOOM(10),
        HEXFIRE(15), RUIN(25), STARFALL(40), ABYSS(60), CATACLYSM(80), ANNIHILATION(100);

        public final int fromLevel;

        Mishap(int fromLevel) {
            this.fromLevel = fromLevel;
        }
    }

    /** Runs for every mishap that befalls someone. 'source' = who cursed it (may be null: gone, or nobody). */
    @FunctionalInterface
    public interface Listener {
        void befell(LivingEntity victim, Mishap mishap, Player source);
    }

    /** The most a power lays (their own caps go up to this): the old top curse. */
    public static int MAX_LEVEL = 10;
    /** The highest Misfortune there is (the bar's top). */
    public static final int TOP = DisasterBalance.TOP;
    /** Ticks between two rolls. */
    public static int ROLL_EVERY = 20;
    /** Chance of a mishap at each roll, per level (0.05 = 5% at level 1, 50% at level 10). */
    public static float CHANCE_PER_LEVEL = 0.05f;
    public static int STUMBLE_TICKS = 20;
    public static float FUMBLE_CUT = 0.3f;
    public static float BACKFIRE_DEGREES = 30f;
    public static float STONE_SHARE = 0.05f;
    public static float CALAMITY_SHARE = 0.15f;
    public static float CATASTROPHE_SHARE = 0.30f;

    private static final String TAG = "circle_of_inevitability_misfortune";
    private static final String LEVEL = "level";
    private static final String UNTIL = "until";              // game time
    private static final String SOURCE = "source";
    private static final String CATASTROPHE = "catastrophe";
    private static final String CERTAIN = "certain";          // laid so that nothing of its own turns it away
    private static final String FUMBLED = "fumbled";          // the next blow is weaker
    private static final String BACKFIRES = "backfires";     // the next shot flies wide


    private static final List<Predicate<LivingEntity>> IMMUNE = new ArrayList<>();
    private static final List<Predicate<LivingEntity>> HALF = new ArrayList<>();
    private static final List<Predicate<LivingEntity>> SPARED = new ArrayList<>();
    private static final List<Listener> LISTENERS = new ArrayList<>();
    private static final List<java.util.function.UnaryOperator<LivingEntity>> REDIRECTS = new ArrayList<>();

    /**
     * Misfortune meant for one creature lands on another instead (the Eternal Aeon Pathway's Substitution): the rule gives the
     * stand-in, or the same target (or null) to leave it be.
     */
    public static void addRedirect(java.util.function.UnaryOperator<LivingEntity> redirect) {
        REDIRECTS.add(redirect);
    }

    private static final String RECOVERY = "next_mishap";
    private static LivingEntity mishapDamage;
    public static boolean isMishapDamage(LivingEntity victim) { return mishapDamage == victim; }
    private Misfortune() {}

    /** Early Snake casts feed the shared curse without replacing other Pathways' status hooks. */
    public static void add(Player source, LivingEntity target, int levels) {
        if (net.lukario.circleofinevitability.combat.Spells.isFriend(source, target)) return;
        levels = net.lukario.circleofinevitability.fate.Fate.tier(source).fortuneLevels(levels, source.getRandom().nextFloat());
        if (levels <= 0 || add(target, source, levels, 10, 600) <= 0) return;
        CompoundTag tag = target.getPersistentData().getCompoundOrEmpty(TAG);
        tag.putLong("snake_decay", target.level().getGameTime() + 100);
        target.getPersistentData().put(TAG, tag);
    }

    // =========================
    // API
    // =========================

    /** The same from anyone: a Beyonder mob's curse has no player to credit (its source is left empty). */
    public static int add(LivingEntity target, LivingEntity source, int levels, int max, int ticks, boolean catastrophe) {
        return add(target, source instanceof Player player ? player : null, levels, max, ticks, catastrophe);
    }

    public static int add(LivingEntity target, LivingEntity source, int levels, int max, int ticks) {
        return add(target, source instanceof Player player ? player : null, levels, max, ticks, false);
    }

    /** 'levels' more (up to 'max'), all of them lasting 'ticks' from now. Returns the level it has now (0 = immune). */
    public static int add(LivingEntity target, Player source, int levels, int max, int ticks) {
        return add(target, source, levels, max, ticks, false);
    }

    /** The same; catastrophe = its CALAMITY is a Catastrophe (stays on until the Misfortune ends). */
    public static int add(LivingEntity target, Player source, int levels, int max, int ticks, boolean catastrophe) {
        for (java.util.function.UnaryOperator<LivingEntity> redirect : REDIRECTS) {
            LivingEntity instead = redirect.apply(target);
            if (instead != null && instead != target && instead.isAlive()) { target = instead; break; }
        }
        if (target.level().isClientSide() || ticks <= 0 || levels <= 0 || !target.isAlive()) return 0;
        if (target instanceof Player player && (player.isCreative() || player.isSpectator())) return 0;
        if (isImmune(target)) return 0;
        int cap = Math.max(1, Math.min(TOP, max));
        if (halved(target)) {
            cap = Math.max(1, cap / 2);
            levels = Math.max(1, levels / 2);
        }
        CompoundTag tag = target.getPersistentData().getCompoundOrEmpty(TAG);
        double had = amount(target);
        double now = Math.max(had, Math.min(cap, had + levels));
        tag.remove("explicit_source");
        if (source != null) tag.store(SOURCE, UUIDUtil.CODEC, source.getUUID());
        if (catastrophe) tag.putBoolean(CATASTROPHE, true);
        target.getPersistentData().put(TAG, tag);
        // The level IS the MISFORTUNE fate bar (fate/FortuneBars): exact, so the bar's fill modifiers don't stack on a curse.
        if (now > had) FortuneBars.addExact(target, FortuneBars.Bar.MISFORTUNE, now - had);
        return level(target);
    }

    /**
     * The same, and nothing it has of its own turns it away: no stand-in, no immunity, no half share, and it strikes even whoever is spared by
     * their own Misfortune. Only bosses still carry half. For a curse that the fate Pathways themselves cannot refuse; ask who it is for first.
     */
    public static int addCertain(LivingEntity target, LivingEntity source, int levels, int max) {
        if (target.level().isClientSide() || levels <= 0 || !target.isAlive() || target instanceof Player player && (player.isCreative() || player.isSpectator())) return 0;
        int cap = Math.clamp(max, 1, TOP);
        if (Spells.isBoss(target)) {
            cap = Math.max(1, cap / 2);
            levels = Math.max(1, levels / 2);
        }
        CompoundTag tag = target.getPersistentData().getCompoundOrEmpty(TAG);
        double had = amount(target), now = Math.max(had, Math.min(cap, had + levels));
        tag.remove("explicit_source");
        if (source instanceof Player player) tag.store(SOURCE, UUIDUtil.CODEC, player.getUUID());
        tag.putBoolean(CERTAIN, true);
        target.getPersistentData().put(TAG, tag);
        if (now > had) FortuneBars.addExact(target, FortuneBars.Bar.MISFORTUNE, now - had);
        return level(target);
    }

    /** An explicitly chosen curse may affect an ally; ordinary automatic curse applications keep friendly protection. */
    public static int addDeliberate(LivingEntity target, Player source, int levels, int ticks) {
        int applied = add(target, source, levels, 10, ticks);
        if (applied > 0 && source != null) {
            CompoundTag tag = target.getPersistentData().getCompoundOrEmpty(TAG);
            tag.putString("explicit_source", source.getUUID().toString());
            target.getPersistentData().put(TAG, tag);
        }
        return applied;
    }

    /** Its level, whole (0 when it carries none): the MISFORTUNE bar, rounded down. */
    public static int level(Entity entity) {
        if (entity != null && entity == forcedVictim) return forcedLevel;
        return (int) Math.floor(amount(entity) + 1e-9);
    }

    /** Its Misfortune exactly (the MISFORTUNE bar, 0..TOP). Server. */
    public static double amount(Entity entity) {
        return entity instanceof LivingEntity living ? FortuneBars.get(living, FortuneBars.Bar.MISFORTUNE) : 0;
    }

    /** No timer any more: Misfortune lasts until its mishaps use it up. Kept for older callers: always 0. */
    public static int ticksLeft(Entity entity) {
        return 0;
    }

    /** How much of its Misfortune one mishap uses up (luka: one mishap, not all of it). */
    public static double cost(Mishap mishap) {
        return switch (mishap) {
            case STUMBLE, FUMBLE, BACKFIRE, FALLING_STONE -> 1;
            case CALAMITY, GRAVITY_CRUSH, WITHERING, LIGHTNING, METEOR_STORM, SEISMIC_BURST, DOOM -> 2;
            case HEXFIRE -> 3;
            case RUIN -> 5;
            case STARFALL -> 8;
            case ABYSS -> 12;
            case CATACLYSM -> 16;
            case ANNIHILATION -> 25;
        };
    }

    /** Takes one mishap's cost off its Misfortune. */
    private static void use(LivingEntity victim, Mishap mishap) {
        if (!victim.isAlive()) return;
        boolean before = using;
        using = true;
        try { FortuneBars.spend(victim, FortuneBars.Bar.MISFORTUNE, Math.min(cost(mishap), amount(victim))); }
        finally { using = before; }
    }

    private static boolean using;

    /** True while a mishap uses some of it up, or takeAll takes it: a FortuneBars rule that keeps Misfortune from falling lets that through. */
    public static boolean isBeingUsed() { return using; }

    /** All of it is taken from it, for something that is made of it. Returns how much it was. */
    public static double takeAll(LivingEntity target) {
        double had = amount(target);
        if (had <= 0 || target.level().isClientSide()) return 0;
        boolean before = using;
        using = true;
        try { clear(target); }
        finally { using = before; }
        return had - amount(target);
    }

    /**
     * Its next mishap happens now, 'worse' steps worse than the one it would have been (as far as its level allows such a thing to
     * a player). The pause after the last one does not matter, a new one begins. Returns what happened, or null: it has no Misfortune, or nothing befalls it.
     */
    public static @org.jetbrains.annotations.Nullable Mishap happensNow(LivingEntity victim, int worse) {
        if (!(victim.level() instanceof ServerLevel sl) || !victim.isAlive() || level(victim) <= 0 || isSafe(victim)
                || victim instanceof Player p && (p.isCreative() || p.isSpectator())) return null;
        int level = level(victim);
        Mishap chosen = roll(victim, level);
        for (int i = 0; i < worse && chosen.ordinal() + 1 < Mishap.values().length; i++) {
            Mishap next = Mishap.values()[chosen.ordinal() + 1];
            if (!playerMay(victim, next, level)) break;
            chosen = next;
        }
        CompoundTag tag = victim.getPersistentData().getCompoundOrEmpty(TAG);
        tag.putLong(RECOVERY, sl.getGameTime() + DisasterBalance.recovery(level, !(victim instanceof Player)));
        victim.getPersistentData().put(TAG, tag);
        befall(victim, chosen);
        use(victim, chosen);
        return chosen;
    }

    /** Its mishaps do not strike it: immune or spared, and not cursed with certainty (addCertain). */
    private static boolean isSafe(LivingEntity victim) {
        return (spared(victim) || isImmune(victim)) && !victim.getPersistentData().getCompoundOrEmpty(TAG).getBooleanOr(CERTAIN, false);
    }

    /** True when its own Misfortune must not strike it (it still carries it). */
    public static boolean spared(LivingEntity entity) {
        for (Predicate<LivingEntity> spared : SPARED) if (spared.test(entity)) return true;
        return false;
    }

    /** Those this says true for are not struck by their own Misfortune (the Wheel of Fortune's holder). */
    public static void addSpared(Predicate<LivingEntity> spared) {
        SPARED.add(spared);
    }

    /** Who laid the Misfortune it carries now (the last to add to it), or null: none, or laid by nobody. */
    public static UUID sourceId(Entity entity) {
        if (level(entity) <= 0) return null;
        return entity.getPersistentData().getCompoundOrEmpty(TAG).read(SOURCE, UUIDUtil.CODEC).orElse(null);
    }

    public static boolean isCatastrophe(Entity entity) {
        return level(entity) > 0 && entity.getPersistentData().getCompoundOrEmpty(TAG).getBooleanOr(CATASTROPHE, false);
    }

    /** All of its Misfortune gone (the bar too). */
    public static void clear(LivingEntity target) {
        if (!target.level().isClientSide()) FortuneBars.set(target, FortuneBars.Bar.MISFORTUNE, 0);
        if (target.isAlive() && level(target) > 0) return;         // something keeps it from falling (FortuneBars.addRule)
        target.getPersistentData().remove(TAG);
    }

    public static boolean isImmune(LivingEntity entity) {
        for (Predicate<LivingEntity> immune : IMMUNE) if (immune.test(entity)) return true;
        return false;
    }

    public static void addImmunity(Predicate<LivingEntity> immune) {
        IMMUNE.add(immune);
    }

    /** Those this says true for carry half the levels (at least one). */
    public static void addHalfLevels(Predicate<LivingEntity> half) {
        HALF.add(half);
    }

    public static void addListener(Listener listener) {
        LISTENERS.add(listener);
    }

    /** Forced spell attempt, still respecting immunity, player-safe effects and shared recovery. */
    public static boolean trigger(LivingEntity victim, boolean severe) {
        if (!(victim.level() instanceof ServerLevel sl) || !victim.isAlive() || level(victim) <= 0
                || isSafe(victim) || victim instanceof Player p && (p.isCreative() || p.isSpectator())) return false;
        CompoundTag tag = victim.getPersistentData().getCompoundOrEmpty(TAG);
        long now = sl.getGameTime();
        if (tag.getLongOr(RECOVERY, 0L) > now) return false;
        int level = level(victim);
        tag.putLong(RECOVERY, now + DisasterBalance.recovery(level, !(victim instanceof Player)));
        victim.getPersistentData().put(TAG, tag);
        Mishap chosen = roll(victim, level);
        if (severe) for (Mishap candidate : Mishap.values())
            if (candidate.fromLevel <= level && playerMay(victim, candidate, level)) chosen = candidate;
        befall(victim, chosen);
        use(victim, chosen);
        return true;
    }

    // A mishap at a set level and from a set source, on someone who may carry no Misfortune at all (the Wheel of
    // Fortune's disasters, FortuneDisasters). While it lands, level() and the source read these instead of the tag.
    private static LivingEntity forcedVictim;
    private static int forcedLevel;
    private static Player forcedSource;

    /**
     * Makes a mishap befall it now as if it carried Misfortune at 'level' laid by 'source' (null = nobody), whether or not
     * it carries any. Its own Misfortune, if it has one, is left as it was. Immunity is the caller's to check.
     */
    public static void befall(LivingEntity victim, Mishap mishap, int level, Player source) {
        LivingEntity hadVictim = forcedVictim;
        int hadLevel = forcedLevel;
        Player hadSource = forcedSource;
        forcedVictim = victim;
        forcedLevel = Math.clamp(level, 1, TOP);
        forcedSource = source;
        try { befall(victim, mishap); }
        finally { forcedVictim = hadVictim; forcedLevel = hadLevel; forcedSource = hadSource; }
    }

    /** Makes a mishap befall it now (whatever its level), as if it had rolled it. */
    public static void befall(LivingEntity victim, Mishap mishap) {
        if (!(victim.level() instanceof ServerLevel sl)) return;
        Player source = sourceOf(victim, sl);
        CompoundTag tag = victim.getPersistentData().getCompoundOrEmpty(TAG);
        if (source != null && net.lukario.circleofinevitability.combat.Spells.isFriend(source, victim)
                && !source.getUUID().toString().equals(tag.getStringOr("explicit_source", ""))) return;
        WheelTier tier = Fate.tier(source);
        switch (mishap) {
            case STUMBLE -> {
                victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, STUMBLE_TICKS, 3, false, false));
                double a = victim.getRandom().nextDouble() * Math.PI * 2;
                victim.setDeltaMovement(victim.getDeltaMovement().add(Math.cos(a) * 0.25, 0.1, Math.sin(a) * 0.25));
                victim.hurtMarked = true;
            }
            case FUMBLE -> {
                // A fumble spoils the next strike; equipment is never destroyed by a random roll.
                tag.putBoolean(FUMBLED, true);
            }
            case BACKFIRE -> tag.putBoolean(BACKFIRES, true);
            case FALLING_STONE -> hurt(sl, victim, source, Math.min(6f, victim.getMaxHealth() * STONE_SHARE));
            case CALAMITY -> {
                boolean catastrophe = tag.getBooleanOr(CATASTROPHE, false);
                hurt(sl, victim, source, DisasterBalance.damage(victim.getMaxHealth(), level(victim), catastrophe, !(victim instanceof Player)));
                if (!(victim instanceof Player) && level(victim) >= 7) impactFx(sl, victim, 2 + level(victim) * .4);
                if (catastrophe && victim.isAlive()) {                // the ground gives way under it: a fall it did not see coming
                    victim.setDeltaMovement(victim.getDeltaMovement().x, 1.1, victim.getDeltaMovement().z);
                    victim.hurtMarked = true;
                    FallGuard.remove(victim);
                }
            }
            case GRAVITY_CRUSH -> {
                Root.apply(victim, Math.round((victim.getMaxHealth() > 150 ? 15 : 30) * tier.duration), RootRestriction.MOVE, RootRestriction.JUMP);
                victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, Math.round(60 * tier.duration), 3));
                hurt(sl, victim, source, 8 + level(victim) * 2);
                impactFx(sl, victim, 3 * tier.aoe);
            }
            case WITHERING -> {
                if (source != null) DamageFx.credit(source, victim);
                victim.addEffect(new MobEffectInstance(MobEffects.WITHER, Math.round(100 * tier.duration), level(victim) >= 9 ? 2 : 1));
                victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, Math.round(100 * tier.duration), 1));
                sl.sendParticles(ParticleTypes.SMOKE, victim.getX(), victim.getY() + 1, victim.getZ(), 35, .7, .8, .7, .04);
            }
            case LIGHTNING -> {
                // Visual lightning: never lights fires, charges creepers or transforms villagers.
                for (int y = 0; y < 12; y++)
                    sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, victim.getX(), victim.getY() + y, victim.getZ(), 5, .2, .4, .2, .1);
                Spells.sound(sl, victim.position(), SoundEvents.LIGHTNING_BOLT_THUNDER, 1.2f, .8f);
                hurt(sl, victim, source, DisasterBalance.damage(victim.getMaxHealth(), level(victim), false, !(victim instanceof Player)));
                Root.apply(victim, Math.round(15 * tier.duration), RootRestriction.ATTACK);
            }
            case METEOR_STORM -> {
                Later.times(sl, 0, 12, 3, i -> {
                    if (!victim.isAlive() || victim.isRemoved() || victim.level() != sl || (source != null && Spells.isFriend(source, victim))) return;
                    impactFx(sl, victim, 3 * tier.aoe);
                    hurt(sl, victim, source, victim instanceof Player ? 4 : 12 + level(victim) * 2);
                });
            }
            case SEISMIC_BURST -> {
                impactFx(sl, victim, 6 * tier.aoe);
                hurt(sl, victim, source, DisasterBalance.damage(victim.getMaxHealth(), level(victim), false, !(victim instanceof Player)));
                if (source != null) for (LivingEntity enemy : Spells.enemiesAround(source, sl, victim.position(), 6 * tier.aoe)) {
                    if (enemy == victim || enemy instanceof Player) continue;
                    hurt(sl, enemy, source, 16 + level(victim));
                    enemy.setDeltaMovement(enemy.getDeltaMovement().add(0, .8, 0));
                    enemy.hurtMarked = true;
                }
            }
            case DOOM -> {
                impactFx(sl, victim, 7 * tier.aoe);
                hurt(sl, victim, source, DisasterBalance.damage(victim.getMaxHealth(), 10, true, !(victim instanceof Player)));
                victim.addEffect(new MobEffectInstance(MobEffects.WITHER, Math.round(120 * tier.duration), 2));
                Root.apply(victim, Math.round((victim.getMaxHealth() > 150 ? 10 : 30) * tier.duration), RootRestriction.ATTACK);
            }
            // ---- past the old top (luka 2026-12-19): more is even worse
            case HEXFIRE -> {                                      // cursed flames that will not go out at once
                victim.igniteForSeconds(5 + level(victim) / 10f);
                sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, victim.getX(), victim.getY() + 1, victim.getZ(), 30, .5, .7, .5, .03);
                Spells.sound(sl, victim.position(), SoundEvents.BLAZE_SHOOT, 1f, .6f);
                hurt(sl, victim, source, DisasterBalance.damage(victim.getMaxHealth(), level(victim), false, !(victim instanceof Player)));
            }
            case RUIN -> {                                         // thrown up and blinded: it does not see the ground coming
                victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
                victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, Math.round(160 * tier.duration), 2));
                hurt(sl, victim, source, DisasterBalance.damage(victim.getMaxHealth(), level(victim), true, !(victim instanceof Player)));
                if (victim.isAlive()) {
                    victim.setDeltaMovement(victim.getDeltaMovement().x, 1.3, victim.getDeltaMovement().z);
                    victim.hurtMarked = true;
                    FallGuard.remove(victim);
                }
                impactFx(sl, victim, 3 * tier.aoe);
            }
            case STARFALL -> {                                     // three stars, a beat apart
                Later.times(sl, 0, 10, 3, i -> {
                    if (!victim.isAlive() || victim.isRemoved() || victim.level() != sl) return;
                    for (int y = 0; y < 16; y++)
                        sl.sendParticles(ParticleTypes.END_ROD, victim.getX(), victim.getY() + 16 - y, victim.getZ(), 2, .15, .2, .15, .01);
                    impactFx(sl, victim, 3.5 * tier.aoe);
                    hurt(sl, victim, source, DisasterBalance.damage(victim.getMaxHealth(), level(victim), false, !(victim instanceof Player)) * .6f);
                });
            }
            case ABYSS -> {                                        // the ground opens: dark, held, withering
                victim.addEffect(new MobEffectInstance(MobEffects.DARKNESS, Math.round(160 * tier.duration), 0));
                victim.addEffect(new MobEffectInstance(MobEffects.WITHER, Math.round(140 * tier.duration), 2));
                Root.apply(victim, Math.round((victim.getMaxHealth() > 150 ? 20 : 50) * tier.duration), RootRestriction.MOVE, RootRestriction.JUMP);
                sl.sendParticles(ParticleTypes.SQUID_INK, victim.getX(), victim.getY() + .2, victim.getZ(), 60, 1.2, .2, 1.2, .02);
                Spells.sound(sl, victim.position(), SoundEvents.WARDEN_SONIC_BOOM, 1f, .5f);
                hurt(sl, victim, source, DisasterBalance.damage(victim.getMaxHealth(), level(victim), true, !(victim instanceof Player)));
            }
            case CATACLYSM -> {                                    // the earth heaves and the sky falls together
                befall(victim, Mishap.SEISMIC_BURST);
                befall(victim, Mishap.METEOR_STORM);
                hurt(sl, victim, source, DisasterBalance.damage(victim.getMaxHealth(), level(victim), true, !(victim instanceof Player)));
            }
            case ANNIHILATION -> {                                 // everything at once
                impactFx(sl, victim, 9 * tier.aoe);
                for (int y = 0; y < 24; y++)
                    sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, victim.getX(), victim.getY() + y, victim.getZ(), 6, .3, .4, .3, .1);
                Spells.sound(sl, victim.position(), SoundEvents.LIGHTNING_BOLT_THUNDER, 1.6f, .5f);
                hurt(sl, victim, source, 2 * DisasterBalance.damage(victim.getMaxHealth(), level(victim), true, !(victim instanceof Player)));
                victim.addEffect(new MobEffectInstance(MobEffects.WITHER, Math.round(200 * tier.duration), 3));
                victim.addEffect(new MobEffectInstance(MobEffects.DARKNESS, Math.round(200 * tier.duration), 0));
                Root.apply(victim, Math.round((victim.getMaxHealth() > 150 ? 20 : 60) * tier.duration), RootRestriction.MOVE, RootRestriction.ATTACK);
            }
        }
        if (!tag.isEmpty() && victim.isAlive()) victim.getPersistentData().put(TAG, tag);
        for (Listener listener : LISTENERS) {
            try {
                listener.befell(victim, mishap, source);
            } catch (Exception e) {
                CircleOfInevitability.LOGGER.error("A misfortune listener failed", e);
            }
        }
    }

    // =========================
    // Internals
    // =========================

    private static void impactFx(ServerLevel sl, LivingEntity victim, double radius) {
        Vec3 at = victim.position().add(0, .5, 0);
        sl.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 6, radius * .3, .8, radius * .3, .03);
        sl.sendParticles(ParticleTypes.SMOKE, at.x, at.y, at.z, 30, radius * .4, 1, radius * .4, .08);
        SpellFx.shockRing(sl, victim.position(), radius, 0xFFE75060, 12, 0);
        Spells.sound(sl, at, SoundEvents.GENERIC_EXPLODE.value(), 1.2f, .65f);
    }

    private static boolean halved(LivingEntity entity) {
        for (Predicate<LivingEntity> half : HALF) if (half.test(entity)) return true;
        return false;
    }

    private static Player sourceOf(LivingEntity victim, ServerLevel sl) {
        if (victim == forcedVictim) return forcedSource;
        UUID id = victim.getPersistentData().getCompoundOrEmpty(TAG).read(SOURCE, UUIDUtil.CODEC).orElse(null);
        return id == null ? null : sl.getPlayerByUUID(id);
    }

    private static void hurt(ServerLevel sl, LivingEntity victim, Player source, float damage) {
        if (damage <= 0f) return;
        if (source != null) DamageFx.credit(source, victim);
        LivingEntity before = mishapDamage;
        mishapDamage = victim;
        try { victim.hurt(sl.damageSources().magic(), damage); }
        finally { mishapDamage = before; }
    }

    /** Players get only the mild mishaps (up to CALAMITY) at the old levels; past the old top, everything their level allows. */
    private static boolean playerMay(LivingEntity victim, Mishap mishap, int level) {
        return !(victim instanceof Player) || level > MAX_LEVEL || mishap.ordinal() <= Mishap.CALAMITY.ordinal();
    }

    private static Mishap roll(LivingEntity victim, int level) {
        // At severe buildup, prefer disasters instead of mostly rolling mild stumbles (players too, past the old top).
        if ((!(victim instanceof Player) && level >= 7 || level > MAX_LEVEL) && victim.getRandom().nextInt(100) < 75) {
            List<Mishap> severe = new ArrayList<>();
            for (Mishap mishap : Mishap.values()) if (mishap.fromLevel >= 5 && mishap.fromLevel <= level) severe.add(mishap);
            return severe.get(victim.getRandom().nextInt(severe.size()));
        }
        List<Mishap> allowed = new ArrayList<>();
        for (Mishap mishap : Mishap.values()) if (mishap.fromLevel <= level && playerMay(victim, mishap, level)) allowed.add(mishap);
        Mishap first = allowed.get(victim.getRandom().nextInt(allowed.size()));
        // Its fate bars pick between two draws: Hex (up to 50% at 200) takes the worse one, Luck (up to 50%) the milder.
        double hex = net.lukario.circleofinevitability.fate.LuckUse.hex(victim), luck = net.lukario.circleofinevitability.fate.LuckUse.luck(victim);
        if (allowed.size() < 2 || victim.getRandom().nextDouble() >= (hex + luck) / 400) return first;
        Mishap second = allowed.get(victim.getRandom().nextInt(allowed.size()));
        boolean worse = victim.getRandom().nextDouble() * (hex + luck) < hex;
        return (second.ordinal() > first.ordinal()) == worse ? second : first;
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onMisfortuneLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide() || entity.tickCount % 5 != 0) return;
        int level = level(entity);
        if (level <= 0) {
            entity.getPersistentData().remove(TAG);               // the extras (source, fumble...) go; a sliver of bar may stay
            return;
        }
        if (isSafe(entity)) return;
        CompoundTag tag = entity.getPersistentData().getCompoundOrEmpty(TAG);
        long now = entity.level().getGameTime();
        long decay = tag.getLongOr("snake_decay", 0L);
        if (decay > 0 && now >= decay) {                          // an early Wheel Of Fortune curse fades a level every 3 seconds
            FortuneBars.spend(entity, FortuneBars.Bar.MISFORTUNE, 1);
            level = level(entity);
            if (level <= 0) { entity.getPersistentData().remove(TAG); return; }
            tag.putLong("snake_decay", now + 60);
            entity.getPersistentData().put(TAG, tag);
        }
        if (now < tag.getLongOr(RECOVERY, 0L)) return;
        tag.putLong(RECOVERY, now + Math.max(5, ROLL_EVERY));
        entity.getPersistentData().put(TAG, tag);
        // Its fate bars lean the roll: Hex makes a mishap likelier (x2 at 200), Luck rarer (x0.5 at 200).
        double chance = Math.min(.95, DisasterBalance.chance(level, !(entity instanceof Player))
                * net.lukario.circleofinevitability.fate.LuckUse.mishapOdds(entity));
        if (entity.getRandom().nextFloat() < chance) {
            tag.putLong(RECOVERY, now + DisasterBalance.recovery(level, !(entity instanceof Player)));
            entity.getPersistentData().put(TAG, tag);
            Mishap mishap = roll(entity, level);
            befall(entity, mishap);
            use(entity, mishap);                                  // one mishap uses some of it up, not all of it
        }
    }

    // FUMBLE: its next blow is weaker
    @SubscribeEvent
    public static void onMisfortuneHurt(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker.level().isClientSide()) return;
        if (!attacker.getPersistentData().contains(TAG)) return;
        CompoundTag tag = attacker.getPersistentData().getCompoundOrEmpty(TAG);
        if (level(attacker) <= 0 || !tag.getBooleanOr(FUMBLED, false)) return;
        tag.remove(FUMBLED);
        attacker.getPersistentData().put(TAG, tag);
        event.setAmount(event.getAmount() * (1f - FUMBLE_CUT));
    }

    // BACKFIRE: its next shot fizzles
    @SubscribeEvent
    public static void onMisfortuneShot(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof Projectile projectile) || event.getLevel().isClientSide()) return;
        if (!(projectile.getOwner() instanceof LivingEntity shooter) || !shooter.getPersistentData().contains(TAG)) return;
        CompoundTag tag = shooter.getPersistentData().getCompoundOrEmpty(TAG);
        if (level(shooter) <= 0 || !tag.getBooleanOr(BACKFIRES, false)) return;
        tag.remove(BACKFIRES);
        shooter.getPersistentData().put(TAG, tag);
        // A misfire must not redirect arrows into teammates or ignite terrain.
        projectile.discard();
    }

    @SubscribeEvent
    public static void onMisfortuneDeath(LivingDeathEvent event) {
        if (!event.getEntity().level().isClientSide()) clear(event.getEntity());
    }
}
