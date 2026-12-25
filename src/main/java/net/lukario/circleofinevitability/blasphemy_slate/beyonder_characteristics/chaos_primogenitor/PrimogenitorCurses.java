package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor.BlackEmperorPathwayMarks;
import net.lukario.circleofinevitability.combat.Captives;
import net.lukario.circleofinevitability.combat.FateWeave;
import net.lukario.circleofinevitability.combat.HeldActions;
import net.lukario.circleofinevitability.combat.HungerDrain;
import net.lukario.circleofinevitability.combat.Intentions;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.OneWay;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Voice;
import net.lukario.circleofinevitability.item.artifacts.fool.FoolMarionettes;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.Guilt;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.Indictment;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Freeze;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Key 3 of the Chaos Primogenitor Pathway, the groups "Curses" and "New life": Evil Word, Black Flame, New Life Ritual, Command Evil.
 * Rules and numbers: docs/pathways/chaos_primogenitor/CHAOS_PRIMOGENITOR.md.
 *
 * A sixth word is one line in WORDS (and its look in PrimogenitorFx.word). Something else that New Life Ritual should take off is one line in
 * SHED, or addShed(...) from the class that lays it. Not covered, because nobody offers a way to take it off: max health eaten away
 * (MaxHealthDrain wants the name of who did it), slow time and slow hands (Tempo, AttackTempo: named, and short), Second Law's and the
 * Unborn's lowered Sequences (SequenceGap.lower), abilities that were stolen or eaten (StolenAbilities, Devoured: they are gone, not cursed),
 * Left Hand of Decay's marks that call themselves irreversible, and Condenser's charts.
 */
final class PrimogenitorCurses implements PrimogenitorPart {

    // Evil Word
    static final double WORD_RADIUS = 14;
    static final int WORD_TARGETS = 6, WORDS_EACH = 2;
    static final int RACES = 120, ACHES = 400, BLURRED = 60, NOSE_BLEEDS = 120, SPINS = 100;
    static final float RACING = 2;
    /** Moved this far in a second: it did not stand still. */
    private static final double MOVED = 0.5;
    /** How many casts or drawn bows a headache breaks, how far a bow is drawn by then, and how long a mob holds its head. */
    static final int BREAKS = 2;
    private static final int DRAWN = 8, HOLDS_HEAD = 40;
    /** How far a spinning head turns a player (degrees), drives a mob aside (blocks a tick), and how many blows go wide. */
    static final float TURNS = 4, WIDE = 0.35f;
    private static final double REELS = 0.12;
    private static final String SPINNING = "chaos_primogenitor_spinning";

    // Black Flame
    static final double FLAME_REACH = 20, LEAP = 8;
    static final int FLAME_TICKS = 120, FADES = 60, LEAPS_TO = 2;
    static final float FLAME = 1, EATS = 0.06f, EATS_MOST = 0.6f;
    static final double EATS_FOOD = 1;
    static final int FLAME_LIFE = 10;
    static final int LEAPS_FROM = ChaosPrimogenitor.BANSHEE;
    static final String FLAME_NAME = "chaos_primogenitor_black_flame";
    private static final Identifier FLAME_SLOW = Physique.id(FLAME_NAME);

    // New Life Ritual
    static final double RITUAL_REACH = 12, STATUE_AWAY = 1.4, OTHERS_NEAR = 64;
    static final int RITUAL_TICKS = 40;

    // Command Evil
    static final double COMMAND_REACH = 16;
    static final int COMMAND_TICKS = 1200, COMMANDED = 2, COMMANDED_MORE = 4;
    static final int MORE_FROM = ChaosPrimogenitor.BANSHEE, STRONG_FROM = ChaosPrimogenitor.MADAME;
    /** Before Sequence 4 anything with more health than this is a strong one. */
    static final float ORDINARY_HEALTH = 60;
    static final String COMMAND = "chaos_primogenitor_evil";
    /** What counts as a demon of the kinds the game has. */
    private static final Set<EntityType<?>> DEMONS = Set.of(EntityTypes.BLAZE, EntityTypes.GHAST, EntityTypes.WITHER_SKELETON, EntityTypes.MAGMA_CUBE, EntityTypes.VEX);

    // =========================
    // Evil Word
    // =========================

    @FunctionalInterface
    interface Does {
        void on(Spoken word, ServerLevel sl);
    }

    /** One of the five. says: what a player who gets it is told. lands: once. beats: every so many ticks while it lasts (null: nothing). */
    record Word(String id, String says, int ticks, int every, @Nullable Does lands, @Nullable Does beats) {}

    /** To add a word: one line, and its look (PrimogenitorFx.word). */
    static final List<Word> WORDS = List.of(
            new Word("racing_heart", "Your heart races. Stand still.", RACES, 20, null, PrimogenitorCurses::race),
            new Word("headache", "Your head splits.", ACHES, 2, null, PrimogenitorCurses::breakDrawn),
            new Word("blurred_eyes", "Your eyes blur.", BLURRED, 20, (word, sl) -> Blind.apply(word.target, Spells.holdLength(word.target, BLURRED)), null),
            new Word("nosebleed", "Your nose bleeds.", NOSE_BLEEDS, 20, (word, sl) -> PrimogenitorBlood.open(word.caster, word.target, NOSE_BLEEDS), null),
            new Word("spinning_head", "Your head spins.", SPINS, 3, (word, sl) -> Falter.apply(word.target, SPINNING, WIDE, SPINS), PrimogenitorCurses::reel));

    /** A word that has taken hold of somebody. */
    static final class Spoken {
        final Word word;
        final LivingEntity caster, target;
        final long since;
        Vec3 stood;
        int breaks = BREAKS;
        long holdsHead;

        Spoken(Word word, LivingEntity caster, LivingEntity target) {
            this.word = word;
            this.caster = caster;
            this.target = target;
            this.since = target.level().getGameTime();
            this.stood = target.position();
        }

        boolean isOver() {
            return target.isRemoved() || !target.isAlive() || target.level().getGameTime() - since > word.ticks;
        }
    }

    /** Who carries which words, by their id. */
    private static final Map<UUID, Map<String, Spoken>> SPOKEN = new HashMap<>();

    static AbilityWheel.Result evilWord(ServerPlayer player, ServerLevel sl) {
        return speak(player, sl) ? AbilityWheel.Result.DONE : ChaosPrimogenitor.refuse(player, "No enemy near you hears the word.");
    }

    /** Evil Word, for anyone. False: no enemy hears it. */
    static boolean speak(LivingEntity caster, ServerLevel sl) {
        List<LivingEntity> hearing = Voice.enemiesHearing(caster, sl, WORD_RADIUS);
        if (hearing.isEmpty()) return false;
        PrimogenitorFx.evilWord(caster, sl, WORD_RADIUS);
        for (LivingEntity one : hearing.subList(0, Math.min(WORD_TARGETS, hearing.size()))) {
            List<Word> words = new ArrayList<>(WORDS);
            Collections.shuffle(words, new java.util.Random(sl.getRandom().nextLong()));
            for (Word word : words.subList(0, WORDS_EACH)) lay(caster, one, word, sl);
        }
        return true;
    }

    /** This word takes hold of that one. */
    static void lay(LivingEntity caster, LivingEntity target, Word word, ServerLevel sl) {
        Spoken spoken = new Spoken(word, caster, target);
        SPOKEN.computeIfAbsent(target.getUUID(), id -> new HashMap<>()).put(word.id, spoken);
        PrimogenitorFx.word(target, sl, word.id);
        if (target instanceof Player player) Spells.tell(player, Component.literal(word.says));
        if (word.lands != null) word.lands.on(spoken, sl);
    }

    static @Nullable Word word(String id) {
        for (Word word : WORDS) if (word.id.equals(id)) return word;
        return null;
    }

    static boolean hasWord(LivingEntity one, String id) { return find(one, id) != null; }

    /** A word or the black flame of this Pathway is on it (Heretic Sight). */
    static boolean isCursed(LivingEntity one) {
        if (FLAMES.containsKey(one.getUUID())) return true;
        Map<String, Spoken> its = SPOKEN.get(one.getUUID());
        return its != null && its.values().stream().anyMatch(spoken -> !spoken.isOver());
    }

    /** One thing of this Pathway that lies on somebody, and who laid it there. */
    record Laid(String what, LivingEntity by) {}

    /** The words and the flame on this one, with who did it: Heretic Sight shows a player their own. */
    static List<Laid> laidOn(LivingEntity one) {
        List<Laid> laid = new ArrayList<>();
        for (Word word : WORDS) if (find(one, word.id) instanceof Spoken spoken) laid.add(new Laid(word.id, spoken.caster));
        Flame flame = FLAMES.get(one.getUUID());
        if (flame != null) laid.add(new Laid("black_flame", flame.caster));
        return laid;
    }

    private static @Nullable Spoken find(LivingEntity one, String id) {
        Map<String, Spoken> its = SPOKEN.isEmpty() ? null : SPOKEN.get(one.getUUID());
        Spoken spoken = its == null ? null : its.get(id);
        return spoken == null || spoken.isOver() ? null : spoken;
    }

    private static void tickWords() {
        for (Map<String, Spoken> its : List.copyOf(SPOKEN.values())) for (Spoken spoken : List.copyOf(its.values())) {
            if (its.get(spoken.word.id) != spoken) continue;                                  // spoken again, or washed off meanwhile
            long age = spoken.target.level().getGameTime() - spoken.since;
            if (!spoken.isOver() && spoken.word.beats != null && age > 0 && age % spoken.word.every == 0 && spoken.target.level() instanceof ServerLevel sl)
                spoken.word.beats.on(spoken, sl);
            if (spoken.isOver()) its.remove(spoken.word.id, spoken);
        }
        SPOKEN.values().removeIf(Map::isEmpty);
    }

    /** Racing heart: it hurts whoever does not stand still. */
    private static void race(Spoken word, ServerLevel sl) {
        Vec3 now = word.target.position();
        boolean moved = now.distanceTo(word.stood) > MOVED;
        word.stood = now;
        if (!moved) return;
        PrimogenitorFx.word(word.target, sl, word.word.id);
        ChaosPrimogenitor.strike(word.caster, word.target, RACING * ChaosPrimogenitor.spell(word.caster, ChaosPrimogenitor.SPELLMASTER));
    }

    /** Headache: a bow, a crossbow or a trident is let go before it is drawn; a fuse, a wound-up power too. */
    private static void breakDrawn(Spoken word, ServerLevel sl) {
        LivingEntity one = word.target;
        long now = sl.getGameTime();
        if (now < word.holdsHead) {
            if (isDrawing(one)) one.stopUsingItem();
            return;
        }
        boolean drawn = isDrawing(one) && one.getTicksUsingItem() >= DRAWN;
        if (!drawn && (one instanceof Player || Intentions.preparing(one, sl) == null)) return;
        Intentions.breakOff(one, sl, one instanceof Player ? 0 : HOLDS_HEAD);
        broken(word, sl);
    }

    private static boolean isDrawing(LivingEntity one) {
        if (!one.isUsingItem()) return false;
        ItemUseAnimation how = one.getUseItem().getUseAnimation();
        return how == ItemUseAnimation.BOW || how == ItemUseAnimation.CROSSBOW || how == ItemUseAnimation.TRIDENT;
    }

    private static void broken(Spoken word, ServerLevel sl) {
        word.holdsHead = sl.getGameTime() + (word.target instanceof Player ? 1 : HOLDS_HEAD);
        PrimogenitorFx.word(word.target, sl, word.word.id);
        if (--word.breaks > 0) return;
        Map<String, Spoken> its = SPOKEN.get(word.target.getUUID());
        if (its != null) its.remove(word.word.id, word);
    }

    /** Every ability asks this right before it is cast: a cast with a headache breaks off, and nothing is paid. */
    private static int breaksCast(LivingEntity one) {
        Spoken word = find(one, "headache");
        if (word == null || !(one.level() instanceof ServerLevel sl)) return 0;
        Later.run(sl, 1, () -> HeldActions.clear(one));                                       // broken off, not put off
        if (sl.getGameTime() >= word.holdsHead) {
            if (one instanceof Player player) Spells.tell(player, Component.literal("Your head splits, and it breaks off."));
            broken(word, sl);
        }
        return 20;
    }

    /** Spinning head: it does not go quite where it wants to. */
    private static void reel(Spoken word, ServerLevel sl) {
        LivingEntity one = word.target;
        long age = sl.getGameTime() - word.since;
        float side = sway(age);
        if (one instanceof ServerPlayer player) {
            if (!player.isPassenger()) player.forceSetRotation(side * TURNS, true, 0, true);
            return;
        }
        Vec3 way = one.getDeltaMovement();
        if (way.horizontalDistanceSqr() < 0.0004 || Spells.cannotBeMoved(one)) return;
        Vec3 aside = Spells.rightOf(one).scale(side * REELS * word.word.every / 2);
        one.setDeltaMovement(way.add(aside.x, 0, aside.z));
        one.hurtMarked = true;
    }

    /** -1 to 1 and back, once in two seconds. */
    private static float sway(long age) {
        return (float) Math.sin(age * Math.PI / 20);
    }

    // =========================
    // Black Flame
    // =========================

    private static final class Flame {
        final LivingEntity caster, target;
        final ServerLevel level;
        /** Ticks since it caught (again), and how often it has eaten. */
        int age, bites;

        Flame(LivingEntity caster, LivingEntity target, ServerLevel level) {
            this.caster = caster;
            this.target = target;
            this.level = level;
        }

        boolean burns() { return age <= FLAME_TICKS; }

        float eaten() { return Math.min(EATS_MOST, bites * EATS); }
    }

    private static final Map<UUID, Flame> FLAMES = new HashMap<>();

    static AbilityWheel.Result blackFlame(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, FLAME_REACH);
        if (target == null) return ChaosPrimogenitor.refuse(player, "There is nobody there to burn.");
        throwFlame(player, target, sl);
        return AbilityWheel.Result.DONE;
    }

    /** Black Flame on that target, for anyone. Thrown again it burns longer and goes on eating where it was. */
    static boolean throwFlame(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        if (!target.isAlive() || target.level() != sl) return false;
        catchFlame(caster, target, sl);
        PrimogenitorFx.blackFlame(caster, target, sl, FLAME_TICKS);
        return true;
    }

    private static void catchFlame(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        Flame before = FLAMES.get(target.getUUID()), flame = new Flame(caster, target, sl);
        if (before != null && before.target == target) flame.bites = before.bites;
        FLAMES.put(target.getUUID(), flame);
    }

    private static void tickFlames() {
        for (Flame flame : List.copyOf(FLAMES.values())) {
            LivingEntity target = flame.target;
            if (FLAMES.get(target.getUUID()) != flame) continue;
            if (!target.isAlive() || target.isRemoved() || target.level() != flame.level || ++flame.age > FLAME_TICKS + FADES) putOut(target);
            else if (flame.burns() && flame.age % 20 == 0) bite(flame);
        }
    }

    /** A second of it: a scratch, and another part of its strength is gone. */
    private static void bite(Flame flame) {
        LivingEntity target = flame.target;
        flame.bites++;
        Enfeebled.apply(target, FLAME_NAME, flame.eaten(), 20 + FADES);
        Physique.keep(target, Attributes.MOVEMENT_SPEED, FLAME_SLOW, -flame.eaten(), Operation.ADD_MULTIPLIED_TOTAL, true);
        if (target instanceof Player player) HungerDrain.take(player, EATS_FOOD);
        if (flame.caster.isAlive()) ChaosPrimogenitor.strike(flame.caster, target, FLAME * ChaosPrimogenitor.spell(flame.caster, ChaosPrimogenitor.SPELLMASTER));
    }

    private static void putOut(LivingEntity one) {
        if (FLAMES.remove(one.getUUID()) == null) return;
        Enfeebled.remove(one, FLAME_NAME);
        Physique.remove(one, Attributes.MOVEMENT_SPEED, FLAME_SLOW);
    }

    /** Whoever dies in it feeds it (from Sequence 5): two others catch it, and their Life comes to the caster. */
    private static void leap(Flame flame) {
        LivingEntity caster = flame.caster, dead = flame.target;
        if (ChaosPrimogenitor.sequenceOf(caster) > LEAPS_FROM || !Spells.casterStillHere(caster, flame.level)) return;
        PrimogenitorLife.give(caster, FLAME_LIFE);
        Vec3 from = dead.getBoundingBox().getCenter();
        List<LivingEntity> near = Spells.enemiesAround(caster, flame.level, from, LEAP);
        near.removeIf(one -> one == dead || FLAMES.containsKey(one.getUUID()));
        near.sort(java.util.Comparator.comparingDouble(one -> one.distanceToSqr(from)));
        for (LivingEntity next : near.subList(0, Math.min(LEAPS_TO, near.size()))) {
            catchFlame(caster, next, flame.level);
            PrimogenitorFx.blackFlameLeaps(from, next, flame.level, FLAME_TICKS);
        }
    }

    // =========================
    // New Life Ritual
    // =========================

    /** Takes one kind of thing off somebody. 'by' is who holds the ritual: what they or their friends gave stays. */
    @FunctionalInterface
    interface Takes {
        void off(LivingEntity one, LivingEntity by, ServerLevel sl);
    }

    /** What comes off, in this order. To add something: a line here, or addShed(...) once, in setUp. */
    private static final List<Takes> SHED = new ArrayList<>(List.of(
            // whoever sits in it, and whoever holds its strings
            (one, by, sl) -> { if (Parasite.parasiteIn(one) != null) Parasite.leave(Parasite.parasiteIn(one), Parasite.End.LEFT); },
            (one, by, sl) -> { if (one instanceof Mob mob && isAnothers(mob, by, sl)) Marionette.release(mob); },
            (one, by, sl) -> FoolMarionettes.THREAD_HOLD.letGo(one),
            // seeds, living secrets and whatever else was planted by somebody hostile
            (one, by, sl) -> { for (Implanted seed : List.copyOf(Implanted.in(one))) if (isHostile(seed.owner(), one, by)) seed.remove(); },
            // seals and locks
            (one, by, sl) -> Seal.lift(one),
            (one, by, sl) -> AbilityLock.lift(one),
            (one, by, sl) -> Silence.lift(one),
            (one, by, sl) -> SpellSeal.unsealAll(one),
            (one, by, sl) -> { if (one instanceof Player player) KeySeal.unsealAll(player); },
            (one, by, sl) -> ArtifactLock.clear(one),
            (one, by, sl) -> Disarm.lift(one),
            // what holds or changes the body
            (one, by, sl) -> { if (Exile.isExiled(one)) Exile.bringBack(one); },
            (one, by, sl) -> Captives.letGo(one),
            (one, by, sl) -> Freeze.thaw(one),
            (one, by, sl) -> Statue.releaseAll(one),
            (one, by, sl) -> Burial.release(one),
            (one, by, sl) -> Weight.end(one),
            (one, by, sl) -> { if (Gravity.factor(one) > 1) Gravity.clearAll(one); },
            (one, by, sl) -> Toy.release(one),
            (one, by, sl) -> { if (Transformed.isTransformed(one)) Transformed.end(one); },
            // every root, harmful effect, fire, whatever has a breaker (status/Unbound) and whatever listens to a cleansing (status/Cleansing):
            // Corrosion, Second Law's strains, mutations, disbelief, the marks of Tyrant, Condenser, Visionary, Left Hand of Decay...
            (one, by, sl) -> Unbound.free(one, 0, true),
            // wounds and diseases
            (one, by, sl) -> PrimogenitorBlood.close(one),
            (one, by, sl) -> Decay.cure(one),
            (one, by, sl) -> Rot.clear(one),
            (one, by, sl) -> NoHeal.remove(one),
            // the senses and the mind
            (one, by, sl) -> Blind.remove(one),
            (one, by, sl) -> Deafened.remove(one),
            (one, by, sl) -> { if (Slumber.isAsleep(one)) Slumber.wake(one); },
            (one, by, sl) -> Fear.end(one),
            (one, by, sl) -> Taunt.remove(one),
            (one, by, sl) -> Disordered.clear(one),
            (one, by, sl) -> Madness.clear(one),
            (one, by, sl) -> { for (LivingEntity other : others(one, by, sl)) Resonance.forget(other, one); },
            // curses
            (one, by, sl) -> Vulnerable.remove(one),
            (one, by, sl) -> Enfeebled.clear(one),
            (one, by, sl) -> Falter.clear(one),
            (one, by, sl) -> Exposed.end(one),
            (one, by, sl) -> Pallor.end(one),
            (one, by, sl) -> DeclaredDead.end(one),
            (one, by, sl) -> InVain.end(one),
            (one, by, sl) -> Misfortune.clear(one),
            (one, by, sl) -> { if (BentFate.isWrong(one)) BentFate.end(one); },
            (one, by, sl) -> { SPOKEN.remove(one.getUUID()); putOut(one); },
            // marks
            (one, by, sl) -> { for (LivingEntity other : others(one, by, sl)) Marks.clearFrom(one, other); },
            (one, by, sl) -> { for (Player other : Starlit.markers(one)) if (isHostile(other, one, by)) Starlit.consume(one, other); },
            (one, by, sl) -> { for (var kind : BlackEmperorPathwayMarks.Kind.values()) if (BlackEmperorPathwayMarks.has(one, kind)) BlackEmperorPathwayMarks.end(one, kind); },
            (one, by, sl) -> Guilt.clear(one),
            (one, by, sl) -> Indictment.clear(one),
            // threads and bonds
            (one, by, sl) -> FateThreads.cut(one),
            (one, by, sl) -> { for (FateWeave.Weave weave : List.copyOf(FateWeave.of(one))) if (isHostile(weave.weaver(), one, by)) FateWeave.unpick(weave); },
            (one, by, sl) -> { DamageWeb.Web web = DamageWeb.of(one); if (web != null) web.remove(one); },
            (one, by, sl) -> { if (DamageLink.isShared(one)) DamageLink.unshare(one); },
            (one, by, sl) -> { for (LivingEntity other : others(one, by, sl)) if (other instanceof Player player) Connection.clear(player, one); },
            (one, by, sl) -> { for (SoulPact.Pact pact : List.copyOf(SoulPact.of(one))) if (!pact.maker().equals(one.getUUID())) SoulPact.end(sl, pact); }));

    /** Something else that a new life leaves behind (a curse of this Pathway's later keys): once, in setUp. */
    static void addShed(Takes takes) { SHED.add(takes); }

    /** Who is in the statue now. */
    private static final Set<UUID> INSIDE = new HashSet<>();

    static AbilityWheel.Result newLifeRitual(ServerPlayer player, ServerLevel sl) {
        LivingEntity friend = Spells.aimAlly(player, sl, RITUAL_REACH), one = friend == null ? player : friend;
        if (INSIDE.contains(one.getUUID())) return ChaosPrimogenitor.refuse(player, "The stone woman has closed her cloak already.");
        if (OneWay.holds(one)) return ChaosPrimogenitor.refuse(player, "Nothing can be undone here. She does not come.");
        beginAnew(player, one, sl);
        return AbilityWheel.Result.DONE;
    }

    /** The stone woman takes this one in, and two seconds later nothing that anyone had on it is left. For anyone. */
    static void beginAnew(LivingEntity caster, LivingEntity one, ServerLevel sl) {
        Vec3 at = Spells.groundAt(caster, sl, one.position().add(Spells.flatLook(one).scale(STATUE_AWAY)));
        INSIDE.add(one.getUUID());
        PrimogenitorFx.statue(one, sl, at, Spells.yawOf(one.position().subtract(at)), RITUAL_TICKS);
        Root.apply(one, RITUAL_TICKS, RootRestriction.MOVE, RootRestriction.JUMP);
        Later.run(sl, RITUAL_TICKS, () -> {
            INSIDE.remove(one.getUUID());
            if (!one.isAlive() || one.isRemoved() || one.level() != sl || OneWay.stops(one, caster)) return;
            shed(one, caster, sl);
            PrimogenitorFx.reborn(one, sl, at);
            Spells.tell(one, Component.literal("You are born anew. Nothing that was on you came along."));
        });
    }

    /** No curse, seal, mark, disease or thread that anyone had on them is left. */
    static void shed(LivingEntity one, LivingEntity by, ServerLevel sl) {
        for (Takes takes : List.copyOf(SHED)) {
            try {
                takes.off(one, by, sl);
            } catch (Exception e) {
                CircleOfInevitability.LOGGER.error("New Life Ritual could not take something off {}", one, e);
            }
        }
    }

    /** What somebody gone, or somebody who is no friend of theirs, has laid on this one comes off. */
    private static boolean isHostile(@Nullable LivingEntity owner, LivingEntity one, LivingEntity by) {
        return owner == null || !Spells.isFriend(one, owner) && !Spells.isFriend(by, owner);
    }

    private static boolean isAnothers(Mob mob, LivingEntity by, ServerLevel sl) {
        UUID master = Marionette.masterId(mob);
        if (master == null || master.equals(by.getUUID())) return false;
        return isHostile(sl.getEntity(master) instanceof LivingEntity holder ? holder : null, mob, by);
    }

    /** Everybody who could have something on this one and is no friend: every player of the server, and what is near. */
    private static Set<LivingEntity> others(LivingEntity one, LivingEntity by, ServerLevel sl) {
        Set<LivingEntity> others = new LinkedHashSet<>(sl.getServer().getPlayerList().getPlayers());
        others.addAll(Spells.livingAround(one, sl, one.position(), OTHERS_NEAR));
        others.removeIf(other -> other == one || other == by || !isHostile(other, one, by));
        return others;
    }

    // =========================
    // Command Evil
    // =========================

    /** Those that obey now, and are let go alive when their minute is over. */
    private static final Map<UUID, Mob> OBEYS = new HashMap<>();

    static AbilityWheel.Result commandEvil(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, COMMAND_REACH);
        String why = target == null ? "Look at something undead or evil." : whyNot(player, target);
        if (!why.isEmpty()) return ChaosPrimogenitor.refuse(player, why);
        if (!command(player, (Mob) target, sl)) return ChaosPrimogenitor.refuse(player, "Somebody else holds it already.");
        return AbilityWheel.Result.DONE;
    }

    /** Why it does not obey, or "". */
    static String whyNot(LivingEntity caster, LivingEntity target) {
        if (!(target instanceof Mob) || !Spells.isEvil(target) && BodyKind.of(target) != BodyKind.UNDEAD) return "Only the undead and the evil obey.";
        if (Spells.isBoss(target)) return "It obeys nobody.";
        if (SequenceGap.stronger(target, caster)) return "It stands above you.";
        if (ChaosPrimogenitor.sequenceOf(caster) <= STRONG_FROM) return "";
        if (DEMONS.contains(target.getType())) return "Demons obey from Sequence " + STRONG_FROM + " on.";
        return target.getMaxHealth() > ORDINARY_HEALTH ? "It is too strong for you. From Sequence " + STRONG_FROM + " on it obeys." : "";
    }

    /** It obeys for a minute. One too many, and the first one goes free. False: it cannot be taken. For anyone. */
    static boolean command(LivingEntity caster, Mob target, ServerLevel sl) {
        if (!whyNot(caster, target).isEmpty()) return false;
        int most = ChaosPrimogenitor.sequenceOf(caster) <= MORE_FROM ? COMMANDED_MORE : COMMANDED;
        if (!Marionette.controlInGroup(target, caster, COMMAND_TICKS, COMMAND, most)) return false;
        OBEYS.put(target.getUUID(), target);
        PrimogenitorFx.command(caster, target, sl, COMMAND_TICKS);
        return true;
    }

    /** A marionette falls dead when its time is up. These only wake up. */
    private static void letGo() {
        for (Mob one : List.copyOf(OBEYS.values())) {
            boolean obeys = one.isAlive() && !one.isRemoved() && COMMAND.equals(Marionette.groupOf(one));
            if (obeys && Marionette.ticksLeft(one) > 2) continue;
            if (obeys) Marionette.release(one);
            OBEYS.remove(one.getUUID());
        }
    }

    // =========================
    // Events
    // =========================

    @Override public void setUp() {
        HeldActions.addRule(one -> SPOKEN.isEmpty() ? 0 : breaksCast(one));
    }

    @Override public void serverTick(long time) {
        if (!SPOKEN.isEmpty()) tickWords();
        if (!FLAMES.isEmpty()) tickFlames();
        if (!OBEYS.isEmpty()) letGo();
    }

    @Override public void died(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        SPOKEN.remove(dead.getUUID());
        Flame flame = FLAMES.get(dead.getUUID());
        if (flame == null) return;
        putOut(dead);
        if (flame.burns()) leap(flame);
    }

    /** What they carry and what they laid on others goes with them. */
    @Override public void leaves(ServerPlayer player) {
        SPOKEN.remove(player.getUUID());
        putOut(player);
        INSIDE.remove(player.getUUID());
        for (Flame flame : List.copyOf(FLAMES.values())) if (flame.caster == player) putOut(flame.target);
        for (Map<String, Spoken> its : SPOKEN.values()) its.values().removeIf(spoken -> spoken.caster == player);
    }

    @Override public void stops() {
        SPOKEN.clear();
        FLAMES.clear();
        INSIDE.clear();
        OBEYS.clear();
    }
}
