package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCasting;
import net.lukario.circleofinevitability.combat.BornAttack;
import net.lukario.circleofinevitability.combat.Deeds;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Organisations;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Taunt;
import net.lukario.circleofinevitability.status.Unborn;
import net.lukario.circleofinevitability.status.Vulnerable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Chaos Primogenitor, key 7, the group Original Sin.
 *
 *   The Attack Lives   for 15 seconds what strikes them is born instead (combat/BornAttack): it hunts whoever sent it, or fights for them
 *   Original Sin       for 30 seconds, within 64 blocks, each harm somebody hostile does is a sin of theirs: the list SINS says what the
 *                      first, second... seventh one does. Whoever does no harm is never touched. Nothing is searched for: what strikes is
 *                      told by combat/Deeds, once for each use of a weapon or an ability
 *   Unborn             PrimogenitorUnborn
 *
 * Every one of them takes any creature as the caster.
 */
final class PrimogenitorSin implements PrimogenitorPart {

    // The Attack Lives
    static final int LIVES_TICKS = 300, CREATURE_TICKS = 200, CREATURES = 12;
    private static final String LIVES_CLOCK = "chaos_primogenitor_attack_lives";

    // Original Sin
    static final int SIN_TICKS = 600;
    static final double SIN_RADIUS = 64;
    /** Each of the first two: this share of the max health, and so much more damage taken. */
    static final float BODY = 0.04f, BODY_BOSS = 0.005f, BODY_OPEN = 0.05f;
    /** From the third on: one blow in so many goes at the nearest of its own side within so many blocks. */
    static final int MIND_ONE_IN = 3;
    static final double OWN_SIDE = 8;
    /** From the fifth on: a player pays so many times the spirituality; a mob cannot cast for every second stretch of so many ticks. */
    static final float SPIRIT_COST = 2;
    static final int SPIRIT_STRETCH = 80;
    /** The seventh. */
    static final int TURNED_TICKS = 120;
    static final float ALL_BOSS = 0.05f;
    private static final double TURNED_REACH = 24;
    private static final int SHOWN_EVERY = 40;
    private static final String SIN_CLOCK = "chaos_primogenitor_original_sin";

    // =========================
    // The Attack Lives
    // =========================

    private static final BornAttack BORN = BornAttack.named("chaos_primogenitor_born").lives(CREATURE_TICKS).most(CREATURES).thrown(PrimogenitorFx.SEED)
            .strikes(ChaosPrimogenitor::strike)
            .onBorn((owner, by, sl, at, rgb) -> {
                PrimogenitorFxHighest.attackBorn(owner, sl, at, rgb);
                if (by != null) didHarm(by, sl);                                 // it did not land, but it was meant to
            })
            .onCreature(PrimogenitorFxHighest::attackCreature)
            .onBite(PrimogenitorFxHighest::swordBites);

    /** Until when attacks against them live. */
    private static final PlayerMap<Long> LIVING = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);

    static AbilityWheel.Result theAttackLives(ServerPlayer player, ServerLevel sl) {
        attacksComeAlive(player, sl);
        return AbilityWheel.Result.DONE;
    }

    /** For 15 seconds every attack against this one is born instead of landing. */
    static void attacksComeAlive(LivingEntity caster, ServerLevel sl) {
        LIVING.put(caster, sl.getGameTime() + LIVES_TICKS);
        PrimogenitorFxHighest.attacksLive(caster, sl, LIVES_TICKS);
        if (caster instanceof Player player) HudTimer.show(player, LIVES_CLOCK, "The Attack Lives", LIVES_TICKS, 0xD9EE7A);
    }

    /** The attack is born instead of landing: a shot hunts its sender, an element becomes a creature, a weapon bites the hand. False: nothing can be born of it, and it lands. The Attack Lives and the form of Sequence 0 use it. */
    static boolean bear(LivingEntity victim, LivingAttackEvent event, ServerLevel sl) {
        return BORN.bear(victim, event.getSource(), event.getAmount());
    }

    /** Do attacks against them live now (the ability, not the form)? */
    static boolean attacksLive(LivingEntity one) {
        Long until = LIVING.isEmpty() ? null : LIVING.get(one);
        return until != null && one.level().getGameTime() < until;
    }

    // =========================
    // Original Sin: what a sin does
    // =========================

    @FunctionalInterface
    interface Corrupts {
        void on(Field field, Sinner sinner, ServerLevel sl);
    }

    /** One harm more, and what it does to whoever did it. The first in the list is the first sin; after the last one it begins again at none. */
    record Sin(String corrupted, Corrupts corrupts) {}

    static final List<Sin> SINS = List.of(
            new Sin("Your body", PrimogenitorSin::body),
            new Sin("Your body", PrimogenitorSin::body),
            new Sin("Your mind", (field, sinner, sl) -> {}),                     // from here on some blows go astray: strays(...)
            new Sin("Your mind", (field, sinner, sl) -> {}),
            new Sin("Your spirit", (field, sinner, sl) -> {}),                   // from here on casting is dear, or rare: setUp
            new Sin("Your spirit", (field, sinner, sl) -> {}),
            new Sin("All of you", PrimogenitorSin::all));

    /** From which sin on the mind and the spirit are corrupted. */
    static final int MIND_FROM = 3, SPIRIT_FROM = 5;

    /** One who has done harm in a field, and until when they are turned on their own side. */
    static final class Sinner {
        final LivingEntity one;
        int sins;
        long turnedUntil;

        Sinner(LivingEntity one) { this.one = one; }

        boolean isTurned() { return one.level().getGameTime() < turnedUntil; }
    }

    /** One Original Sin that is awake, around its caster. */
    static final class Field {
        final LivingEntity caster;
        final ServerLevel level;
        final long until;
        final Map<UUID, Sinner> sinners = new HashMap<>();

        Field(LivingEntity caster, ServerLevel level, long until) {
            this.caster = caster;
            this.level = level;
            this.until = until;
        }

        boolean covers(LivingEntity one) {
            return one.level() == level && one.distanceToSqr(caster) <= SIN_RADIUS * SIN_RADIUS;
        }
    }

    private static final Map<UUID, Field> FIELDS = new HashMap<>();

    static AbilityWheel.Result originalSin(ServerPlayer player, ServerLevel sl) {
        wakeSin(player, sl);
        return AbilityWheel.Result.DONE;
    }

    /** For 30 seconds every harm that somebody hostile does near this one counts. Waking it again begins it anew, but forgets no sin. */
    static void wakeSin(LivingEntity caster, ServerLevel sl) {
        Field field = new Field(caster, sl, sl.getGameTime() + SIN_TICKS), before = FIELDS.put(caster.getUUID(), field);
        if (before != null && before.level == sl) field.sinners.putAll(before.sinners);
        PrimogenitorFxHighest.originalSin(caster, sl, SIN_RADIUS, SIN_TICKS);
        if (caster instanceof Player player) HudTimer.show(player, SIN_CLOCK, "Original Sin", SIN_TICKS, 0x8E1B2B);
    }

    /** How many sins this one has in the field of that caster. */
    static int sinsOf(LivingEntity caster, LivingEntity one) {
        Field field = FIELDS.get(caster.getUUID());
        Sinner sinner = field == null ? null : field.sinners.get(one.getUUID());
        return sinner == null ? 0 : sinner.sins;
    }

    /** Somebody did harm. Told once for each blow, shot or cast. */
    private static void didHarm(LivingEntity who, ServerLevel sl) {
        if (FIELDS.isEmpty() || Deeds.isQuiet() || !who.isAlive()) return;
        for (Field field : List.copyOf(FIELDS.values()))
            if (who != field.caster && field.covers(who) && !Spells.isFriend(field.caster, who)) sins(field, who, sl);
    }

    private static void sins(Field field, LivingEntity who, ServerLevel sl) {
        Sinner sinner = field.sinners.get(who.getUUID());
        if (sinner == null || sinner.one != who) field.sinners.put(who.getUUID(), sinner = new Sinner(who));
        if (sinner.isTurned()) return;                                           // what it does now is not its own doing
        Sin sin = SINS.get(sinner.sins++);
        int count = sinner.sins;
        PrimogenitorFxHighest.sinTakes(who, sl, count);
        PrimogenitorFxHighest.sins(who, sl, count);
        if (count == 1 || count == MIND_FROM || count == SPIRIT_FROM || count == SINS.size())
            Spells.tell(who, Component.literal(sin.corrupted + " is corrupted by the harm you do. It does not touch whoever does none."));
        if (count == SINS.size()) sinner.sins = 0;
        sin.corrupts.on(field, sinner, sl);
    }

    private static void body(Field field, Sinner sinner, ServerLevel sl) {
        LivingEntity one = sinner.one;
        PrimogenitorUnborn.takes(field.caster, one, one.getMaxHealth() * (Spells.isBoss(one) ? BODY_BOSS : BODY));
        if (one.isAlive()) Vulnerable.add(one, BODY_OPEN, BODY_OPEN * sinner.sins, left(field));
    }

    /** An ordinary creature is their child from now on. A boss loses a part, anybody else fights their own side for a while. */
    private static void all(Field field, Sinner sinner, ServerLevel sl) {
        LivingEntity one = sinner.one;
        if (Spells.isBoss(one)) {
            PrimogenitorUnborn.takes(field.caster, one, one.getMaxHealth() * ALL_BOSS);
            return;
        }
        if (one instanceof Mob mob && !Beyonders.isBeyonder(one) && PrimogenitorChildren.adopt(field.caster, mob, sl)) {
            mob.setTarget(null);
            PrimogenitorFx.born(mob, sl, mob.position());
            return;
        }
        sinner.turnedUntil = sl.getGameTime() + TURNED_TICKS;
        if (!(one instanceof Mob mob)) return;
        if (Marionette.isMarionette(mob)) Marionette.turnOn(mob, TURNED_TICKS);
        LivingEntity own = ownSide(field, one, one, TURNED_REACH);
        mob.setTarget(null);
        if (own != null) Taunt.apply(mob, own, TURNED_TICKS);
    }

    private static int left(Field field) {
        return (int) Math.max(1, field.until - field.level.getGameTime());
    }

    // =========================
    // Original Sin: the mind
    // =========================

    /** A blow or a shot of a sinner. True: it goes at one of its own side, or at nobody. */
    private static boolean strays(LivingAttackEvent event, ServerLevel sl) {
        DamageSource source = event.getSource();
        if (FIELDS.isEmpty() || Deeds.isQuiet() || !(source.getEntity() instanceof LivingEntity by) || by == event.getEntity() || source.getDirectEntity() == null
                || Spells.isSpellHit(event.getEntity())) return false;
        for (Field field : FIELDS.values()) {
            Sinner sinner = field.sinners.get(by.getUUID());
            if (sinner == null || !field.covers(by)) continue;
            boolean turned = sinner.isTurned();
            if (!turned && (sinner.sins < MIND_FROM || by.getRandom().nextInt(MIND_ONE_IN) != 0)) continue;
            if (turned && isOwnSide(field, by, event.getEntity())) return false;
            LivingEntity own = ownSide(field, by, event.getEntity(), OWN_SIDE);
            if (own == null) return turned;
            if (!turned) didHarm(by, sl);                                         // it was meant to
            float amount = event.getAmount();
            Deeds.quietly(() -> own.hurtServer(sl, source, amount));
            return true;
        }
        return false;
    }

    private static @Nullable LivingEntity ownSide(Field field, LivingEntity one, LivingEntity but, double radius) {
        LivingEntity nearest = null;
        for (LivingEntity other : field.level.getEntitiesOfClass(LivingEntity.class, one.getBoundingBox().inflate(radius), LivingEntity::isAlive)) {
            if (other == one || other == but || !isOwnSide(field, one, other)) continue;
            if (nearest == null || other.distanceToSqr(one) < nearest.distanceToSqr(one)) nearest = other;
        }
        return nearest;
    }

    /** Its kind, its friends, its group, and monsters among each other; never anybody of the caster's. */
    private static boolean isOwnSide(Field field, LivingEntity one, LivingEntity other) {
        if (Spells.isFriend(field.caster, other)) return false;
        return one.getType() == other.getType() || one instanceof Enemy && other instanceof Enemy || Spells.isFriend(one, other) || Organisations.together(one, other);
    }

    // =========================
    // Original Sin: the spirit
    // =========================

    private static boolean isSpiritCorrupted(LivingEntity one) {
        if (FIELDS.isEmpty()) return false;
        for (Field field : FIELDS.values()) {
            Sinner sinner = field.sinners.get(one.getUUID());
            if (sinner != null && sinner.sins >= SPIRIT_FROM && field.covers(one)) return true;
        }
        return false;
    }

    // =========================
    // Unborn
    // =========================

    static AbilityWheel.Result unborn(ServerPlayer player, ServerLevel sl) {
        return PrimogenitorUnborn.cast(player, sl);
    }

    // =========================
    // Events
    // =========================

    @Override public void setUp() {
        Deeds.addListener(() -> !FIELDS.isEmpty(), (who, deed, other, sl) -> {
            if (deed.equals(Deeds.STRIKES)) didHarm(who, sl);
        });
        Spells.addCostScale(player -> isSpiritCorrupted(player) ? SPIRIT_COST : 1);
        MobCasting.addBlocker((mob, ability) -> isSpiritCorrupted(mob) && (mob.level().getGameTime() / SPIRIT_STRETCH + mob.getId()) % 2 == 0);
        BORN.whenever(one -> attacksLive(one) || PrimogenitorForms.current(one) == ChaosPrimogenitor.PRIMOGENITOR);
        PrimogenitorCurses.addShed((one, by, sl) -> Unborn.end(one));
        PrimogenitorCurses.addShed((one, by, sl) -> FIELDS.values().forEach(field -> field.sinners.remove(one.getUUID())));
    }

    @Override public boolean attacked(LivingAttackEvent event) {
        if (FIELDS.isEmpty() && LIVING.isEmpty() || !(event.getEntity().level() instanceof ServerLevel sl)) return false;
        return strays(event, sl) || attacksLive(event.getEntity()) && bear(event.getEntity(), event, sl);
    }

    @Override public void damaged(LivingDamageEvent event) {
        PrimogenitorUnborn.hurt(event.getEntity(), event.getAmount());
    }

    @Override public void serverTick(long time) {
        if (time % 20 == 0) PrimogenitorUnborn.second();
        if (!FIELDS.isEmpty()) FIELDS.values().removeIf(field -> !isAwake(field));
        if (time % SHOWN_EVERY != 0) return;
        for (Field field : FIELDS.values()) {
            field.sinners.values().removeIf(sinner -> !sinner.one.isAlive() || sinner.one.isRemoved() || PrimogenitorChildren.isChildOf(sinner.one, field.caster));
            for (Sinner sinner : field.sinners.values()) if (sinner.sins > 0) PrimogenitorFxHighest.sins(sinner.one, field.level, sinner.sins);
        }
    }

    private static boolean isAwake(Field field) {
        return field.caster.isAlive() && !field.caster.isRemoved() && field.caster.level() == field.level && field.level.getGameTime() < field.until;
    }

    @Override public void clearState(Player player) {
        LIVING.remove(player);
        FIELDS.remove(player.getUUID());
        HudTimer.hide(player, LIVES_CLOCK);
        HudTimer.hide(player, SIN_CLOCK);
    }

    @Override public void leaves(ServerPlayer player) {
        FIELDS.remove(player.getUUID());
    }

    @Override public void stops() {
        LIVING.clear();
        FIELDS.clear();
        PrimogenitorUnborn.stops();
    }
}
