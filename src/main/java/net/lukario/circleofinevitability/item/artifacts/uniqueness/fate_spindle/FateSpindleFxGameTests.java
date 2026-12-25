package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Showing;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.lukario.circleofinevitability.sounds.PathwaySounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

/**
 * Real-server checks for The Fate Spindle's looks and sounds in the world (part 9: FateSpindleFx, combat/Showing). No moment throws,
 * whatever it is handed; every sound it asks for is there; what goes on for a while ends when it is told to, when its creature is
 * gone, and with ended(); being sealed and being played are told to the spindle in the hand; the crescendo rings out though the piece
 * is over. Named fate_spindle_fx_* (run with -PonlyTests=fate_spindle_*); each has a test_instance JSON named after it.
 */
public final class FateSpindleFxGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("fate_spindle_fx_nulls", () -> FateSpindleFxGameTests::nulls);
        FUNCTIONS.register("fate_spindle_fx_never_throws", () -> FateSpindleFxGameTests::neverThrows);
        FUNCTIONS.register("fate_spindle_fx_sounds", () -> FateSpindleFxGameTests::sounds);
        FUNCTIONS.register("fate_spindle_fx_sealing", () -> FateSpindleFxGameTests::sealing);
        FUNCTIONS.register("fate_spindle_fx_music", () -> FateSpindleFxGameTests::music);
        FUNCTIONS.register("fate_spindle_fx_web", () -> FateSpindleFxGameTests::web);
        FUNCTIONS.register("fate_spindle_fx_tangle", () -> FateSpindleFxGameTests::tangle);
        FUNCTIONS.register("fate_spindle_fx_fork", () -> FateSpindleFxGameTests::fork);
        FUNCTIONS.register("fate_spindle_fx_debt", () -> FateSpindleFxGameTests::debt);
        FUNCTIONS.register("fate_spindle_fx_ended", () -> FateSpindleFxGameTests::ended);
        FUNCTIONS.register("fate_spindle_fx_showing", () -> FateSpindleFxGameTests::showing);
    }

    private FateSpindleFxGameTests() {}

    private static Zombie zombie(GameTestHelper h, int x) {
        return TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(x, 1, 2));
    }

    /** Every moment takes null for everything. */
    private static void nulls(GameTestHelper h) {
        every(null, null, null, null);
        FateSpindleFx.sound(null, null, null, 1, 1);
        FateSpindleFx.soundFor(null, null, null, 1, 1);
        h.assertTrue(!FateSpindleFx.isSealing(null) && !FateSpindleFx.isPlaying(null) && !FateSpindleFx.isGoing(null), "Nothing goes on for nobody");
        h.succeed();
    }

    /** ... and real creatures, and half of each, while the steps that come later run too. */
    private static void neverThrows(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "spindle-fx-safe");
        Zombie zombie = zombie(h, 1);
        every(p, null, null, null);
        every(null, zombie, zombie.position(), List.of(zombie));
        every(p, zombie, zombie.position(), Arrays.asList(zombie, null, p));
        every(p, p, p.position(), List.of());
        h.runAfterDelay(130, () -> {
            FateSpindleFx.ended(p);
            FateSpindleFx.webEnds(zombie);
            FateSpindleFx.tangleEnds(zombie);
            h.assertTrue(!FateSpindleFx.isGoing(p), "Nothing is left on the bearer");
            h.succeed();
        });
    }

    /** Every method of FateSpindleFx that is about someone, once (those with kinds, once for each). */
    private static void every(Player p, LivingEntity foe, Vec3 at, List<LivingEntity> foes) {
        ServerPlayer viewer = p instanceof ServerPlayer sp ? sp : null;
        FateSpindleFx.unsealed(p);
        FateSpindleFx.ladiesStand(p);
        FateSpindleFx.ladyLeads(p, FateSpindleFx.WEAVER, 2);
        FateSpindleFx.sealingBegins(p, 40);
        FateSpindleFx.sealingBroken(p);
        FateSpindleFx.sealingBegins(p, 0);
        FateSpindleFx.sealed(p);
        FateSpindleFx.picked(p);
        FateSpindleFx.fails(p);
        FateSpindleFx.threadGathered(p, foe, 1, 5);
        FateSpindleFx.threadGathered(p, foe, 0, 0);
        FateSpindleFx.threadsSpent(p, foe, 3);
        FateSpindleFx.threadsSpent(p, foe, 0);
        FateSpindleFx.pryingBegins(p, 32, 60);
        FateSpindleFx.pryingLine(viewer, foe, p, 20);
        FateSpindleFx.pryingLine(viewer, foe, foe, 20);
        FateSpindleFx.sensation(viewer, at, .5f);
        FateSpindleFx.sensation(viewer, null, 9);
        FateSpindleFx.premonition(viewer, foe, 20);
        FateSpindleFx.premonition(viewer, foe, 20);
        FateSpindleFx.readAhead(p, foe);
        FateSpindleFx.fatedMeeting(p, foe, at, at);
        FateSpindleFx.weavingBegins(p, foe);
        FateSpindleFx.weaveLaid(p, foe, true);
        FateSpindleFx.weaveCameTrue(p, foe, false);
        FateSpindleFx.skyFalls(p, at, 20);
        FateSpindleFx.skyFalls(p, at, 0);
        FateSpindleFx.catchesFire(p, foe);
        FateSpindleFx.lightning(p, foe);
        FateSpindleFx.web(p, foes, 40);
        FateSpindleFx.webShares(foe, foes);
        FateSpindleFx.webEnds(foe);
        FateSpindleFx.tangled(p, foe, p, 40);
        FateSpindleFx.tangleTells(foe, p);
        FateSpindleFx.tangleEnds(foe);
        FateSpindleFx.tangledToDeath(p, foe, 40);
        FateSpindleFx.tangledDeathComes(p, foe);
        FateSpindleFx.scarred(p, foe, 40);
        FateSpindleFx.scarStruck(p, foe);
        FateSpindleFx.scarFades(foe);
        for (int lady = -1; lady < 4; lady++) {
            FateSpindleFx.ladyLeads(p, lady, lady);
            FateSpindleFx.ladyWorks(p, lady, 1, 0);
        }
        FateSpindleFx.roundTurns(p, 1);
        FateSpindleFx.ladiesLeave(p);
        FateSpindleFx.river(p, 4);
        FateSpindleFx.riverFlow(p, at);
        FateSpindleFx.riverTakes(p, foe);
        FateSpindleFx.riverHeals(p, foe);
        FateSpindleFx.riverEnds(p);
        FateSpindleFx.blowSews(p, foe);
        FateSpindleFx.edictOpens(p);
        FateSpindleFx.edictSpoken(p, 0, "Nobody may jump", 16, 40, true);
        FateSpindleFx.edictSpoken(p, 9, null, -1, -1, false);
        FateSpindleFx.edictStruck(p, foe, "hurt", 1, 3);
        FateSpindleFx.edictStruck(p, foe, null, -4, 0);
        FateSpindleFx.edictPunishes(p, foe);
        FateSpindleFx.edictEnds(p, 0);
        FateSpindleFx.edictBindsWriter(p);
        FateSpindleFx.falseDeath(p, at);
        FateSpindleFx.falseDeathEnds(p);
        FateSpindleFx.preparedDeath(p, at, at);
        FateSpindleFx.forkMarked(p, 40);
        FateSpindleFx.forkTaken(p, at, at, false);
        FateSpindleFx.forkMarked(p, 40);
        FateSpindleFx.forkTaken(p, at, at, true);
        FateSpindleFx.forkFades(p);
        FateSpindleFx.anchorSet(p, at);
        FateSpindleFx.anchorBeat(viewer, at);
        FateSpindleFx.eternalLifeBegins(p, at, 40);
        FateSpindleFx.eternalLifeReturns(p, at);
        FateSpindleFx.symphonyBegins(p, 20);
        FateSpindleFx.symphonyPlays(p, foe);
        FateSpindleFx.symphonyBroken(p);
        FateSpindleFx.grandBegins(p, 8);
        for (int movement = 0; movement < 5; movement++) FateSpindleFx.grandMovement(p, movement, 8, movement - 1);
        FateSpindleFx.grandCrescendo(p, 8, FateSpindleFx.JUDGE);
        FateSpindleFx.grandEnds(p, false);
        FateSpindleFx.grandEnds(p, true);
        FateSpindleFx.wordOfFate(p, foe, 40);
        FateSpindleFx.silenced(p, 40);
        FateSpindleFx.silenceEnds(p);
        FateSpindleFx.fatesSwapped(p, foe);
        FateSpindleFx.threeFates(p);
        FateSpindleFx.newFate(p, "giant", 40);
        FateSpindleFx.newFateEnds(p);
        FateSpindleFx.bladeOfFate(p, foe);
        FateSpindleFx.blessingsCut(foe, 3);
        FateSpindleFx.noHealing(foe, 40);
        FateSpindleFx.bladeInHand(p);
        FateSpindleFx.bladeSwings(p, foe);
        FateSpindleFx.bladeAway(p);
        FateSpindleFx.judged(p, foe, false);
        FateSpindleFx.judged(p, foe, true);
        for (String end : new String[]{"dies", "sleeps", "leaves", "serves", "forgiven", "no such end", null}) {
            FateSpindleFx.lastEdictNamed(p, foe, end, 20);
            FateSpindleFx.lastEdictComes(p, foe, end);
        }
        FateSpindleFx.lastEdictUndone(foe);
        FateSpindleFx.debtGrows(p, .5f);
        FateSpindleFx.debtPaid(p, .25f);
        FateSpindleFx.debtCalls(p, 100);
        FateSpindleFx.debtTick(p, 4);
        FateSpindleFx.debtTick(p, -1);
        FateSpindleFx.debtCollected(p);
        FateSpindleFx.backlash(p, 4);
        FateSpindleFx.heartTorn(p);
        FateSpindleFx.heartsMended(p);
        FateSpindleFx.dreamless(p);
        FateSpindleFx.blind(p, 20);
        FateSpindleFx.eyeless(p, true);
        FateSpindleFx.eyeless(p, false);
        FateSpindleFx.hunterComes(p, foe);
        FateSpindleFx.hunterLeaves(foe);
    }

    /** Every sound of the spindle has its entry, its subtitle and its file, and a name that is not there plays nothing. */
    private static void sounds(GameTestHelper h) {
        h.assertTrue(ModSounds.FATE_SPINDLE.size() > 100, "The spindle has its sounds");
        List<String> wrong = PathwaySounds.files("fate_spindle", ModSounds.FATE_SPINDLE);
        h.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        for (String name : ModSounds.FATE_SPINDLE.keySet()) h.assertTrue(FateSpindleFx.soundEvent(name) != null, "Sound fate_spindle." + name + " is registered");
        for (String name : List.of("grand_movement_1", "grand_movement_2", "grand_movement_3", "gatherer_leads", "weaver_leads", "judge_leads", "hunter_leaves"))
            h.assertTrue(FateSpindleFx.soundEvent(name) != null, "The looks play fate_spindle." + name);
        h.assertTrue(FateSpindleFx.soundEvent("no_such_sound") == null && FateSpindleFx.soundEvent(null) == null, "An unknown name plays nothing");
        h.succeed();
    }

    /** The spindle in the hand is told that it is being sealed, until it is, or a fight breaks it off, or its time is up. */
    private static void sealing(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "spindle-fx-seal");
        FateSpindleFx.sealingBegins(p, 600);
        h.assertTrue(FateSpindleFx.isSealing(p), "The threads wind back on");
        FateSpindleFx.sealingBroken(p);
        h.assertTrue(!FateSpindleFx.isSealing(p), "A fight breaks it off");
        FateSpindleFx.sealingBegins(p, 600);
        FateSpindleFx.sealed(p);
        h.assertTrue(!FateSpindleFx.isSealing(p) && !FateSpindleFx.isGoing(p), "Sealed, nothing goes on");
        FateSpindleFx.sealingBegins(p, 20);
        h.runAfterDelay(35, () -> {
            h.assertTrue(!FateSpindleFx.isSealing(p), "It ends by itself too");
            h.succeed();
        });
    }

    /** Music comes off it while a piece is played; the crescendo rings out after the piece is over, but not after it was broken off. */
    private static void music(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "spindle-fx-music");
        Zombie zombie = zombie(h, 1);
        FateSpindleFx.symphonyBegins(p, 60);
        h.assertTrue(FateSpindleFx.isPlaying(p), "R is held, the music rises");
        FateSpindleFx.symphonyPlays(p, zombie);
        h.assertTrue(!FateSpindleFx.isPlaying(p), "It was played back");
        FateSpindleFx.symphonyBegins(p, 60);
        FateSpindleFx.symphonyBroken(p);
        h.assertTrue(!FateSpindleFx.isPlaying(p), "It was let go too early");
        FateSpindleFx.grandBegins(p, 8);
        FateSpindleFx.grandMovement(p, 1, 8, -1);
        FateSpindleFx.grandEnds(p, true);
        h.assertTrue(!FateSpindleFx.isPlaying(p), "Broken off, all is still");
        FateSpindleFx.grandBegins(p, 8);
        FateSpindleFx.grandCrescendo(p, 8, FateSpindleFx.GATHERER);
        FateSpindleFx.grandEnds(p, false);
        h.assertTrue(FateSpindleFx.isPlaying(p), "The last chord is still to come");
        h.runAfterDelay(115, () -> {
            h.assertTrue(!FateSpindleFx.isPlaying(p), "...and then it comes to rest");
            h.succeed();
        });
    }

    /** Whoever leaves a web leaves it alone; a new web takes them out of the old one; at its end nobody hangs in it. */
    private static void web(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "spindle-fx-web");
        Zombie one = zombie(h, 0), two = zombie(h, 1), three = zombie(h, 2);
        FateSpindleFx.web(p, List.of(one, two, three), 600);
        h.assertTrue(FateSpindleFx.isGoing(one) && FateSpindleFx.isGoing(two) && FateSpindleFx.isGoing(three), "All three hang in it");
        FateSpindleFx.webEnds(one);
        h.assertTrue(!FateSpindleFx.isGoing(one) && FateSpindleFx.isGoing(two), "One got out of it");
        FateSpindleFx.web(p, List.of(one, two), 20);
        FateSpindleFx.webEnds(three);
        h.runAfterDelay(35, () -> {
            h.assertTrue(!FateSpindleFx.isGoing(one) && !FateSpindleFx.isGoing(two) && !FateSpindleFx.isGoing(three) && !FateSpindleFx.isGoing(p), "Nothing is left of either web");
            h.succeed();
        });
    }

    /** A tangle ends for both, whichever is named, and by itself when one of them is gone. */
    private static void tangle(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "spindle-fx-tangle");
        Zombie one = zombie(h, 0), two = zombie(h, 1);
        FateSpindleFx.tangled(p, one, two, 600);
        h.assertTrue(FateSpindleFx.isGoing(one) && FateSpindleFx.isGoing(two), "Two are tied");
        FateSpindleFx.tangleEnds(two);
        h.assertTrue(!FateSpindleFx.isGoing(one) && !FateSpindleFx.isGoing(two), "...and neither is any more");
        FateSpindleFx.tangledToDeath(p, one, 600);
        FateSpindleFx.tangledDeathComes(two, one);
        h.assertTrue(!FateSpindleFx.isGoing(one), "The death it waited for has come");
        FateSpindleFx.tangled(p, one, two, 600);
        FateSpindleFx.tangledToDeath(p, one, 600);
        FateSpindleFx.tangleEnds(one);
        h.assertTrue(FateSpindleFx.isGoing(one) && !FateSpindleFx.isGoing(two), "The knot is gone, the death still awaited");
        FateSpindleFx.tangledToDeathEnds(one);
        h.assertTrue(!FateSpindleFx.isGoing(one), "...until that is let go too");
        FateSpindleFx.tangled(p, one, two, 600);
        two.discard();
        h.runAfterDelay(10, () -> {
            h.assertTrue(!FateSpindleFx.isGoing(one) && !FateSpindleFx.isGoing(two), "Nobody is tied to one who is gone");
            h.succeed();
        });
    }

    /** The marked moment stands until it is taken or fades. */
    private static void fork(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "spindle-fx-fork");
        FateSpindleFx.forkMarked(p, 600);
        h.assertTrue(FateSpindleFx.isGoing(p), "It is marked");
        FateSpindleFx.forkTaken(p, p.position(), p.position().add(1, 0, 0), true);
        h.assertTrue(!FateSpindleFx.isGoing(p), "Taken");
        FateSpindleFx.forkMarked(p, 600);
        FateSpindleFx.forkFades(p);
        h.assertTrue(!FateSpindleFx.isGoing(p), "Unused");
        h.succeed();
    }

    /** The hand of Fate hangs over them as long as somebody counts, and lets go when nobody does or they paid. */
    private static void debt(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "spindle-fx-debt");
        FateSpindleFx.debtCalls(p, 1200);
        h.assertTrue(FateSpindleFx.isGoing(p), "Fate has called");
        FateSpindleFx.debtPaid(p, .5f);
        h.assertTrue(!FateSpindleFx.isGoing(p), "They paid some of it: it lets go");
        FateSpindleFx.debtCalls(p, 1200);
        FateSpindleFx.debtTick(p, 58);
        FateSpindleFx.debtCollected(p);
        h.assertTrue(!FateSpindleFx.isGoing(p), "It has what it came for");
        FateSpindleFx.debtTick(p, 40);
        h.assertTrue(FateSpindleFx.isGoing(p), "It comes back with its clock");
        h.runAfterDelay(80, () -> {
            h.assertTrue(!FateSpindleFx.isGoing(p), "Nobody counted any more: it is gone");
            h.succeed();
        });
    }

    /** A spindle that is put away leaves nothing of itself on its bearer or on those it held. */
    private static void ended(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "spindle-fx-ends");
        Zombie one = zombie(h, 0), two = zombie(h, 1), three = zombie(h, 2);
        FateSpindleFx.unsealed(p);
        FateSpindleFx.ladiesStand(p);
        FateSpindleFx.river(p, 4);
        FateSpindleFx.eyeless(p, true);
        FateSpindleFx.forkMarked(p, 600);
        FateSpindleFx.debtCalls(p, 1200);
        FateSpindleFx.grandBegins(p, 8);
        FateSpindleFx.newFate(p, "giant", 600);
        FateSpindleFx.web(p, List.of(one, two), 600);
        FateSpindleFx.tangledToDeath(p, three, 600);
        h.assertTrue(FateSpindleFx.isGoing(p) && FateSpindleFx.isGoing(one) && FateSpindleFx.isGoing(three), "Much goes on");
        FateSpindleFx.ended(p);
        h.assertTrue(!FateSpindleFx.isGoing(p) && !FateSpindleFx.isPlaying(p) && !FateSpindleFx.isSealing(p), "Nothing of it on the bearer");
        h.assertTrue(!FateSpindleFx.isGoing(one) && !FateSpindleFx.isGoing(two) && !FateSpindleFx.isGoing(three), "...nor on those it held");
        h.runAfterDelay(50, () -> {
            h.assertTrue(!FateSpindleFx.isGoing(p), "Nor does anything come back");
            h.succeed();
        });
    }

    /** combat/Showing: how often, how many, for how long, and whose. */
    private static void showing(GameTestHelper h) {
        Showing shown = new Showing();
        Zombie one = zombie(h, 0), two = zombie(h, 1);
        h.assertTrue(shown.rarely(h.getLevel(), "hit" + one.getUUID(), 5) && !shown.rarely(h.getLevel(), "hit" + one.getUUID(), 5), "Once in five ticks");
        h.assertTrue(shown.rarely(h.getLevel(), "hit" + two.getUUID(), 5), "...for each of them");
        h.assertTrue(shown.few(h.getLevel(), "hits", 2) && shown.few(h.getLevel(), "hits", 2) && !shown.few(h.getLevel(), "hits", 2), "Two of a kind in one tick");
        int[] drawn = {0}, over = {0};
        shown.going(h.getLevel(), "ring" + one.getUUID(), one, 2, 7, t -> drawn[0]++, () -> over[0]++);
        shown.going(h.getLevel(), "ring" + two.getUUID(), two, 2, 600, t -> {}, () -> over[0] += 10);
        h.assertTrue(shown.isGoingOn(one) && shown.isGoing("ring" + two.getUUID()), "Both go on");
        shown.forget(two.getUUID());
        h.assertTrue(!shown.isGoingOn(two) && shown.rarely(h.getLevel(), "hit" + two.getUUID(), 5), "One of them is forgotten");
        h.runAfterDelay(15, () -> {
            h.assertTrue(drawn[0] == 4 && over[0] == 1 && !shown.isGoingOn(one), "Drawn at 0, 2, 4 and 6 and over by itself; whoever is forgotten has no end (" + drawn[0] + ", " + over[0] + ")");
            shown.going(h.getLevel(), "ring" + one.getUUID(), one, 2, 600, t -> {}, () -> over[0]++);
            one.discard();
            h.runAfterDelay(5, () -> {
                h.assertTrue(over[0] == 2 && !shown.isGoingOn(one), "It ends with its creature");
                h.succeed();
            });
        });
    }
}
