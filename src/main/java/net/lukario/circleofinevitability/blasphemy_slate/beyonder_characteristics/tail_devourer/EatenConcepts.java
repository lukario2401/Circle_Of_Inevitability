package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.Cases;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpirituality;
import net.lukario.circleofinevitability.combat.Abolish;
import net.lukario.circleofinevitability.combat.Absence;
import net.lukario.circleofinevitability.combat.BodyPose;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Companion;
import net.lukario.circleofinevitability.combat.Contagion;
import net.lukario.circleofinevitability.combat.Creed;
import net.lukario.circleofinevitability.combat.Enclosure;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Organisations;
import net.lukario.circleofinevitability.combat.PlainField;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.root.Freeze;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.Dispel;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.Legion;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.Nocturnality;
import net.lukario.circleofinevitability.status.Rage;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.SoulPact;
import net.lukario.circleofinevitability.status.SpellSeal;
import net.lukario.circleofinevitability.status.Statue;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.clock.ClockTimeMarker;
import net.minecraft.world.clock.ClockTimeMarkers;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The eight concepts on the same menu, from Sequence 1: emotions, memories, spirit, consciousness, day and night, good and evil, order,
 * disaster. Each is one block as in EatenRules: what is gone while it is eaten, and what happens when it is served back.
 */
final class EatenConcepts {

    // =========================
    // Numbers
    // =========================
    static final int WEEPS = 120;
    static final int FORGETS = 200, ABILITIES = 3, BETWEEN = 10;
    /** What a creature cast longer ago than this it has forgotten by itself. */
    private static final int REMEMBERED = 6000;
    static final int EMPTY = 80, FREE = 200;
    static final int KNEEL = 60;
    static final float RUIN = 150;
    static final int RUIN_SECONDS = 5;
    /** The servants of one who alone lost something are looked for this far round them. */
    private static final double COURT = 64;
    private static final int MOST_EVIL = 40;
    private static final String STANDS_EMPTY = "tail_devourer_empty";

    // =========================
    // The concepts
    // =========================

    static final EatenRule EMOTIONS = EatenRule.concept("emotions", "Emotions", 0xFFE87A9A)
            .texts("They feel nothing: no courage, no rage, no blessing holds, and mobs stop fighting until they are struck.",
                    "All of it comes back at once: they flee in tears for 6 seconds.", "You feel nothing. Not even that you should mind.")
            .while_(law -> law.weighs((gone, blow) -> {
                        if (blow.by() != null && gone.holds(blow.to())) struck(gone).add(blow.to().getUUID());
                        return 1;
                    })
                    .denies((gone, one, effect) -> gone.holds(one) && effect.getEffect().value().isBeneficial())
                    .forgets((gone, mob, target) -> gone.holds(mob) && !struck(gone).contains(mob.getUUID()))
                    .onEnter((gone, one) -> { if (one instanceof Mob mob) calm(mob); })
                    .onBeat((gone, one) -> {
                        Dispel.boons(one);
                        Rage.clear(one);
                    }))
            .served((owner, sl, gone, target, at, might) -> {
                for (LivingEntity one : EatenRules.foes(owner, sl, at, EatenRules.area)) Fear.apply(one, owner, Spells.holdLength(one, WEEPS));
                return true;
            });

    static final EatenRule MEMORIES = EatenRule.concept("memories", "Memories", 0xFF9AD0E0)
            .texts("They forget whom they are fighting, and the last 3 abilities they used.", "You remember for them, and cast those three.", "Something you knew a moment ago is gone.")
            .while_(law -> law.onEnter(EatenConcepts::forgetsAll).onBeat(EatenConcepts::staysForgotten).onLeave(EatenConcepts::remembers))
            .served((owner, sl, gone, target, at, might) -> {
                List<Casts.Cast> known = known(gone);
                if (known.isEmpty()) {
                    Spells.tell(owner, Component.literal("There was no ability in those memories."));
                    return false;
                }
                Later.each(sl, List.copyOf(known), 0, BETWEEN, cast -> castsIt(owner, sl, cast, target));
                return true;
            });

    static final EatenRule SPIRIT = EatenRule.concept("spirit", "Spirit", 0xFF8FE8D8)
            .texts("Their spirituality is gone. Ghosts, summons and marionettes fall apart.", "You and your friends are full of spirituality again.", "There is no spirit in you, and none that you could call.")
            .while_(law -> law.onTick((gone, one) -> {
                        if (Spells.spiritualityOf(one) <= 0) return;
                        if (one instanceof Player player) SoulCore.setSpiritualityQuietly(player, 0);
                        else MobSpirituality.set(one, 0);
                    }))
            .every(gone -> { for (Mob servant : servants(gone, true)) fallsApart(servant, gone.sl()); })
            .served((owner, sl, gone, target, at, might) -> {
                for (LivingEntity one : EatenRules.ours(owner, sl, EatenRules.area)) Spells.giveSpirituality(one, Spells.maxSpiritualityOf(one));
                return true;
            });

    static final EatenRule CONSCIOUSNESS = EatenRule.concept("consciousness", "Consciousness", 0xFFC0B0F0)
            .texts("They stand empty for 4 seconds, and every hold on them lasts twice as long.", "For 10 seconds nobody on your side can be stopped, silenced or put to sleep.", "For a moment nobody is there behind your eyes.")
            .while_(law -> law.onEnter((gone, one) -> {
                        if (gone.isFoe(one) && gone.<Set<UUID>>memo("emptied", HashSet::new).add(one.getUUID())) Statue.hold(one, STANDS_EMPTY, Spells.holdLength(one, EMPTY), 0);
                    })
                    .onTick(EatenConcepts::staysHeld))
            .served((owner, sl, gone, target, at, might) -> {
                for (LivingEntity one : EatenRules.ours(owner, sl, EatenRules.area)) wakes(one, sl);
                return true;
            });

    static final EatenRule DAY_NIGHT = EatenRule.concept("day_night", "Day and Night", 0xFF5A6AB0)
            .texts("There is neither. What feeds on the sun, the moon or the dark gets nothing.", "You choose which of the two it is now.", "It is no day here, and no night.")
            .while_(law -> law.onBeat(EatenRules::noSunburn))
            .served((owner, sl, gone, target, at, might) -> {
                if (owner instanceof ServerPlayer player) chooses(player, sl);
                else turns(sl, ClockTimeMarkers.NIGHT);
                return true;
            });

    static final EatenRule GOOD_EVIL = EatenRule.concept("good_evil", "Good and Evil", 0xFFD0D0D0)
            .texts("Every good effect on them is gone, and every bad one on your side.", "All the evil you ate lands on one enemy.", "Nothing here is good for you any more.")
            .while_(law -> law.denies((gone, one, effect) -> {
                        if (effect.getEffect().value().isBeneficial()) return gone.holds(one);
                        if (!isBad(effect) || !gone.isOurs(one)) return false;
                        eatsEvil(gone, new Evil(null, new MobEffectInstance(effect)));
                        return true;
                    })
                    .onBeat((gone, one) -> Dispel.boons(one))
                    .onOurs(EatenConcepts::drawsEvil))
            .every(gone -> { if (gone.only() != null) drawsEvil(gone, gone.owner()); })
            .served((owner, sl, gone, target, at, might) -> {
                List<Evil> evil = evil(gone);
                if (target == null) return false;
                if (evil.isEmpty()) {
                    Spells.tell(owner, Component.literal("You have not eaten any evil yet."));
                    return false;
                }
                for (Evil one : List.copyOf(evil)) if (target.isAlive()) one.landOn(target, owner, sl, might);
                return true;
            });

    static final EatenRule ORDER = EatenRule.concept("order", "Order", 0xFFE0C060)
            .texts("No rule, Decree, contract or domain of theirs holds, and servants forget their masters.", "One word that everyone hostile obeys: they kneel for 3 seconds.", "Nobody here has to obey you any more.")
            .while_(law -> law.onBeat((gone, one) -> {
                        Abolish.closeAll(one);
                        PlainField.closeAll(one);
                        if (Creed.of(one) != null) Creed.of(one).end();
                    }))
            .every(gone -> {
                double radius = gone.only() == null ? gone.radius() : 256;
                Zone.closeNear(gone.sl(), gone.centre(), radius, whose -> makes(gone, whose));
                Enclosure.closeNear(gone.sl(), gone.centre(), radius, whose -> makes(gone, whose));
                for (Mob servant : servants(gone, false)) forgetsMaster(servant);
            })
            .served((owner, sl, gone, target, at, might) -> {
                for (LivingEntity one : EatenRules.foes(owner, sl, at, EatenRules.area)) kneels(one, sl);
                return true;
            });

    /** How the names of abilities that are a disaster begin. */
    private static final Set<String> DISASTERS = Set.of("storm", "lightning", "thunder", "tempest", "tornado", "hurricane", "typhoon", "tsunami", "flood", "meteor", "earthquake", "quake", "disaster",
            "calamit", "catastroph", "cataclysm", "plague", "disease", "explo", "blast", "bomb", "misfortune", "doom", "apocalyp", "eruption", "volcan", "avalanche", "blizzard");

    static final EatenRule DISASTER = EatenRule.concept("disaster", "Disaster", 0xFFB85038)
            .texts("No storm, plague, explosion or misfortune of theirs happens here.", "All of them happen to one enemy: 150 damage in 5 seconds.", "Nothing terrible can happen here. Not even yours.")
            .while_(law -> law.weighs((gone, blow) -> !gone.isOurs(blow.by()) && isDisaster(blow) ? 0 : 1)
                    .stopsBlast((gone, blast) -> blast.getIndirectSourceEntity() == null || !gone.isOurs(blast.getIndirectSourceEntity()))
                    .onOurs((gone, one) -> {
                        if (Misfortune.level(one) > 0) Misfortune.clear(one);
                        if (Cases.isIll(one)) Cases.cure(one);
                    }))
            .served((owner, sl, gone, target, at, might) -> {
                if (target == null) return false;
                Later.repeat(sl, 20, RUIN_SECONDS * 20, tick -> {
                    if (!owner.isAlive() || !target.isAlive() || target.level() != sl || tick >= RUIN_SECONDS * 20) return false;
                    TailDevourerFxHighest.ruleServed(owner, sl, target.position(), "disaster", 0xFFB85038);
                    Spells.strike(owner, target, RUIN / RUIN_SECONDS * might);
                    return true;
                });
                return true;
            });

    static final List<EatenRule> CONCEPTS = List.of(EMOTIONS, MEMORIES, SPIRIT, CONSCIOUSNESS, DAY_NIGHT, GOOD_EVIL, ORDER, DISASTER);

    private EatenConcepts() {}

    /** What the shared helpers must know. Once. */
    static void setUp() {
        Nocturnality.addSkyRule((level, spot, entity) -> EatenRules.missingAt(DAY_NIGHT, level, spot, entity) ? Nocturnality.Sky.NEITHER : null);
        Casts.addAnyCasterListener((caster, sl, cast) -> notes(cast));
        Root.addDurationScale((one, restriction) -> CONSCIOUSNESS.isMissing(one) ? 2 : 1);
        Fear.addDurationScale(one -> CONSCIOUSNESS.isMissing(one) ? 2 : 1);
        Root.addImmunity((one, restriction) -> isFree(one));
        Freeze.addImmunity(EatenConcepts::isFree);
        Slumber.addImmunity(EatenConcepts::isFree);
        AbilityLock.addImmunity(EatenConcepts::isFree);
        Zone.addEscape((owner, one) -> ORDER.isMissing(owner));
        SoulPact.addEscape(one -> isGoneAt(ORDER, one));
        Misfortune.addImmunity(one -> isGoneAt(DISASTER, one));
        Contagion.addImmunity(one -> isGoneAt(DISASTER, one));
        Cases.addSafe(one -> isGoneAt(DISASTER, one));
    }

    /** Where it stands, whichever side it is on, or because it alone lost it. */
    static boolean isGoneAt(EatenRule rule, LivingEntity one) {
        return rule.isMissing(one) || Absence.isMissing(rule.law, one.level(), one.position());
    }

    // =========================
    // Emotions
    // =========================

    private static Set<UUID> struck(Absence gone) {
        return gone.memo("struck", HashSet::new);
    }

    /** It lets go of whoever it is fighting. */
    private static void calm(Mob mob) {
        LivingEntity target = mob.getTarget();
        if (target != null) LoseTrack.forget(mob, target);
        mob.setTarget(null);
        mob.setLastHurtByMob(null);
    }

    // =========================
    // Memories
    // =========================

    /** What each creature cast lately, the newest first, each ability once. */
    private static final Map<UUID, Deque<Casts.Cast>> LATELY = new HashMap<>();

    private static void notes(Casts.Cast cast) {
        Deque<Casts.Cast> its = LATELY.computeIfAbsent(cast.caster(), id -> new ArrayDeque<>());
        its.removeIf(old -> old.name().equals(cast.name()));
        its.addFirst(cast);
        while (its.size() > ABILITIES) its.removeLast();
    }

    private record Lost(LivingEntity one, Casts.Cast cast) {}

    private static List<Lost> lost(Absence gone) {
        return gone.memo("lost", ArrayList::new);
    }

    /** The newest three abilities among all that were forgotten. */
    private static List<Casts.Cast> known(Absence gone) {
        return gone.memo("known", ArrayList::new);
    }

    private static void forgetsAll(Absence gone, LivingEntity one) {
        if (!gone.isFoe(one)) return;
        if (one instanceof Mob mob && gone.<Set<UUID>>memo("met", HashSet::new).add(one.getUUID())) {
            if (mob.getTarget() != null) Forgotten.apply(mob, mob.getTarget(), FORGETS);
            calm(mob);
        }
        Deque<Casts.Cast> lately = LATELY.get(one.getUUID());
        if (lately == null) return;
        for (Casts.Cast cast : lately) {
            if (!SpellSeal.seal(one, cast, gone.ticksLeft())) continue;
            lost(gone).add(new Lost(one, cast));
            if (cast.copyable() && known(gone).stream().noneMatch(old -> old.name().equals(cast.name()))) known(gone).add(cast);
        }
        known(gone).sort(Comparator.comparingLong(cast -> -cast.time()));
        while (known(gone).size() > ABILITIES) known(gone).removeLast();
    }

    /** Digested, it stays away for longer than they were sealed for. */
    private static void staysForgotten(Absence gone, LivingEntity one) {
        for (Lost lost : lost(gone))
            if (lost.one.getUUID().equals(one.getUUID()) && gone.ticksLeft() > 40 && SpellSeal.ticksLeft(one, lost.cast) < 40) SpellSeal.seal(one, lost.cast, gone.ticksLeft());
    }

    private static void remembers(Absence gone, LivingEntity one) {
        lost(gone).removeIf(lost -> {
            if (!lost.one.getUUID().equals(one.getUUID())) return false;
            SpellSeal.unseal(one, lost.cast);
            return true;
        });
    }

    /** One of the three, for free and as its eater's own. */
    private static void castsIt(LivingEntity owner, ServerLevel sl, Casts.Cast cast, @Nullable LivingEntity target) {
        if (!owner.isAlive() || owner.level() != sl) return;
        if (owner instanceof ServerPlayer player) Beyonder.castAs(player, Math.min(TailDevourer.sequenceOf(player), cast.sequence()), () -> Casts.recast(player, cast));
        else if (owner instanceof Mob mob && target != null && target.isAlive()) {
            MobAbility its = MobAbilities.forCast(cast);
            if (its != null) its.cast().run(mob, target, sl);
        }
    }

    // =========================
    // Spirit and Order: whoever serves
    // =========================

    /** What serves somebody who has lost it. made: ghosts too, which serve nobody, and nothing that is only somebody's pet. */
    private static List<Mob> servants(Absence gone, boolean made) {
        LivingEntity only = gone.only();
        if (only == null) return gone.held().stream().filter(one -> one instanceof Mob mob && (serves(mob) || made && isGhost(mob) && gone.isFoe(mob))).map(one -> (Mob) one).toList();
        return gone.sl().getEntitiesOfClass(Mob.class, new AABB(only.position(), only.position()).inflate(COURT),
                mob -> mob.isAlive() && (serves(mob) && (mob == only || Organisations.masterOf(mob) == only) || mob == only && made && isGhost(mob)));
    }

    static boolean serves(Mob mob) {
        return Marionette.isMarionette(mob) || Dispel.isConjured(mob) || Construct.isBuilt(mob) || Legion.isServant(mob) || Companion.ownerOf(mob) != null;
    }

    private static boolean isGhost(Mob mob) {
        return BodyKind.of(mob) == BodyKind.SPIRIT && !Spells.isBoss(mob) && !Beyonders.isBeyonder(mob);
    }

    private static void fallsApart(Mob servant, ServerLevel sl) {
        TailDevourerFxHighest.dissolved(servant, sl);
        if (Dispel.isConjured(servant)) Dispel.unmake(servant);
        else if (Construct.isBuilt(servant)) Construct.end(servant);
        else if (Marionette.isMarionette(servant)) Marionette.collapse(servant);
        if (servant.isAlive() && !servant.isRemoved()) servant.kill(sl);
    }

    /** It is nobody's any more, and has no reason to fight. What was only made for its master just stands there. */
    static void forgetsMaster(Mob servant) {
        if (Legion.isServant(servant)) Legion.letGo(servant);
        if (Marionette.isMarionette(servant)) Marionette.release(servant);
        calm(servant);
    }

    // =========================
    // Consciousness
    // =========================

    /** Holds that are no root have clocks of their own (a player's locked abilities are a root already): whenever one of them starts, it is made to last twice as long. */
    private static void staysHeld(Absence gone, LivingEntity one) {
        Map<String, Integer> last = gone.memo("holds", HashMap::new);
        String id = one.getUUID() + "/";
        int sleeps = Slumber.ticksLeft(one), locked = AbilityLock.ticksLeft(one), frozen = Freeze.ticksLeft(one);
        if (sleeps > last.getOrDefault(id + "sleep", 0) + 1) Slumber.put(one, sleeps * 2, Slumber.kind(one));
        if (!(one instanceof Player) && locked > last.getOrDefault(id + "lock", 0) + 1) AbilityLock.apply(one, locked * 2);
        if (frozen > last.getOrDefault(id + "ice", 0) + 1) Freeze.apply(one, frozen * 2);
        last.put(id + "sleep", Slumber.ticksLeft(one));
        last.put(id + "lock", AbilityLock.ticksLeft(one));
        last.put(id + "ice", Freeze.ticksLeft(one));
    }

    private static final Map<UUID, Long> FREED = new HashMap<>();

    static boolean isFree(LivingEntity one) {
        Long until = FREED.isEmpty() ? null : FREED.get(one.getUUID());
        return until != null && until > one.level().getServer().overworld().getGameTime();
    }

    private static void wakes(LivingEntity one, ServerLevel sl) {
        Root.remove(one);
        Statue.releaseAll(one);
        if (Freeze.isFrozen(one)) Freeze.thaw(one);
        if (Slumber.kind(one) != null) Slumber.wake(one);
        if (AbilityLock.isLocked(one)) AbilityLock.lift(one);
        FREED.put(one.getUUID(), sl.getServer().overworld().getGameTime() + FREE);
    }

    // =========================
    // Day and night
    // =========================

    private static void chooses(ServerPlayer player, ServerLevel sl) {
        AbilityList.create("tail_devourer_day_night").title("Which of the two is it now?")
                .row(DAY_NIGHT.icon(), "Day", "The sun stands in the morning sky")
                .row(DAY_NIGHT.icon(), "Night", "The sun is gone")
                .onPick((picker, picks) -> turns(sl, picks.getFirst() == 0 ? ClockTimeMarkers.DAY : ClockTimeMarkers.NIGHT)).open(player);
    }

    static void turns(ServerLevel sl, ResourceKey<ClockTimeMarker> hour) {
        sl.dimensionType().defaultClock().ifPresent(clock -> sl.clockManager().moveToTimeMarker(clock, hour));
    }

    // =========================
    // Good and evil
    // =========================

    /** Something foul that was drawn out of a friend, or an effect that never took. */
    private record Evil(@Nullable Foulness foul, @Nullable MobEffectInstance effect) {
        void landOn(LivingEntity target, LivingEntity by, ServerLevel sl, float strength) {
            if (foul != null) foul.landOn(target, by, sl, strength);
            if (effect != null) target.addEffect(new MobEffectInstance(effect.getEffect(), effect.isInfiniteDuration() ? effect.getDuration() : Math.max(20, Math.round(effect.getDuration() * strength)), effect.getAmplifier()), by);
        }
    }

    private static List<Evil> evil(Absence gone) {
        return gone.memo("evil", ArrayList::new);
    }

    private static boolean isBad(MobEffectInstance effect) {
        return effect.getEffect().value().getCategory() == net.minecraft.world.effect.MobEffectCategory.HARMFUL;
    }

    private static void eatsEvil(Absence gone, Evil one) {
        List<Evil> all = evil(gone);
        if (one.effect != null) all.removeIf(old -> old.effect != null && old.effect.getEffect().equals(one.effect.getEffect()) && old.effect.getAmplifier() <= one.effect.getAmplifier());
        if (all.size() < MOST_EVIL) all.add(one);
    }

    private static void drawsEvil(Absence gone, LivingEntity one) {
        Foulness foul = Foulness.drawnFrom(one);
        if (foul != null) eatsEvil(gone, new Evil(foul, null));
    }

    // =========================
    // Order
    // =========================

    /** This field was laid by somebody who has lost Order; in a place, also by an enemy who stands outside it. */
    private static boolean makes(Absence gone, LivingEntity whose) {
        return gone.only() == null ? !gone.isOurs(whose) : gone.holds(whose);
    }

    private static void kneels(LivingEntity one, ServerLevel sl) {
        int ticks = Spells.holdLength(one, KNEEL);
        if (Root.isImmune(one, RootRestriction.MOVE)) return;
        Root.apply(one, ticks, RootRestriction.EVERYTHING);
        BodyPose.hold(one, Pose.CROUCHING);
        Later.run(sl, ticks, () -> BodyPose.release(one));
        Spells.tell(one, Component.literal("Kneel."));
    }

    // =========================
    // Disaster
    // =========================

    private static boolean isDisaster(Absence.Blow blow) {
        if (blow.source().is(DamageTypeTags.IS_EXPLOSION) || blow.source().is(DamageTypeTags.IS_LIGHTNING) || Cases.isStrainDamage(blow.source()) || Misfortune.isMishapDamage(blow.to())) return true;
        Casts.Cast cast = EatenRules.castOf(blow);
        return cast != null && EatenRules.begins(cast.name(), DISASTERS);
    }

    // =========================
    // Time
    // =========================

    static void serverTick(long time) {
        if (time % 200 != 0) return;
        LATELY.values().removeIf(its -> its.isEmpty() || time - its.getFirst().time() > REMEMBERED);
        FREED.values().removeIf(until -> until <= time);
    }

    static void forget(LivingEntity one) {
        FREED.remove(one.getUUID());
    }

    static void stops() {
        LATELY.clear();
        FREED.clear();
    }
}
