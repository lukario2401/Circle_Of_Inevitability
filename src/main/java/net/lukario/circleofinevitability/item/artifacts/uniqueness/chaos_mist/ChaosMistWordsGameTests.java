package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hanged_man.HangedManPathway;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Command;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.Decree;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.DoubleSupplier;

/**
 * Real-server checks for the Words of Order (Chaos Mist round 2, part C). Each Word is spoken through its own entry
 * point with WordsOfOrder.Hooks.roll fixed (0.99: everyone obeys; 0: everyone defies), and the roll is put back before
 * the test ends. Run with -PonlyTests=chaos_mist_words.
 */
public final class ChaosMistWordsGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("chaos_mist_words_joined", () -> ChaosMistWordsGameTests::joined);
        FUNCTIONS.register("chaos_mist_words_command_odds", () -> ChaosMistWordsGameTests::commandOdds);
        FUNCTIONS.register("chaos_mist_words_gap_resists", () -> ChaosMistWordsGameTests::gapResists);
        FUNCTIONS.register("chaos_mist_words_halt", () -> ChaosMistWordsGameTests::halt);
        FUNCTIONS.register("chaos_mist_words_halt_needs_three", () -> ChaosMistWordsGameTests::haltNeedsThree);
        FUNCTIONS.register("chaos_mist_words_halt_defied", () -> ChaosMistWordsGameTests::haltDefied);
        FUNCTIONS.register("chaos_mist_words_silence", () -> ChaosMistWordsGameTests::silence);
        FUNCTIONS.register("chaos_mist_words_silence_defied", () -> ChaosMistWordsGameTests::silenceDefied);
        FUNCTIONS.register("chaos_mist_words_exile", () -> ChaosMistWordsGameTests::exile);
        FUNCTIONS.register("chaos_mist_words_guilty", () -> ChaosMistWordsGameTests::guilty);
        FUNCTIONS.register("chaos_mist_words_guilty_trigger", () -> ChaosMistWordsGameTests::guiltyTrigger);
        FUNCTIONS.register("chaos_mist_words_edict", () -> ChaosMistWordsGameTests::edict);
        FUNCTIONS.register("chaos_mist_words_release", () -> ChaosMistWordsGameTests::release);
        FUNCTIONS.register("chaos_mist_words_release_alone", () -> ChaosMistWordsGameTests::releaseAlone);
        FUNCTIONS.register("chaos_mist_words_broken_word", () -> ChaosMistWordsGameTests::brokenWord);
        FUNCTIONS.register("chaos_mist_words_dormant", () -> ChaosMistWordsGameTests::dormant);
    }
    private ChaosMistWordsGameTests() {}

    private static final BlockPos AT = new BlockPos(1, 1, 1);
    private static final double OBEY = .99, DEFY = 0;

    private static Uniqueness u() {
        return ChaosMist.UNIQUENESS;
    }

    private static ServerPlayer bearer(GameTestHelper h, Hold hold) {
        ServerPlayer p = UniquenessTestKit.bearer(h, u(), hold, "chaos-mist-words-test");
        WordsOfOrder.refresh(p);
        BrokenWordDrawback.mend(p);
        WordExile.forget(p);
        return p;
    }

    /** Runs 'body' with every Word judged by this roll, then puts the roll back. */
    private static void rolled(double roll, Runnable body) {
        DoubleSupplier before = WordsOfOrder.Hooks.roll;
        WordsOfOrder.Hooks.roll = () -> roll;
        try {
            body.run();
        } finally {
            WordsOfOrder.Hooks.roll = before;
        }
    }

    /** A plain zombie next to the player, hunting them. */
    private static Mob hunter(GameTestHelper h, ServerPlayer p, double dx) {
        Mob mob = TestKit.dummy(h, EntityTypes.ZOMBIE, AT, 40, 40);
        mob.teleportTo(p.getX() + dx, p.getY(), p.getZ());
        mob.setTarget(p);
        return mob;
    }

    private static Mob beyonder(GameTestHelper h, ServerPlayer p, int sequence) {
        Mob mob = hunter(h, p, 2);
        BeyonderMobs.make(mob, HangedManPathway.PATHWAY, sequence);
        mob.setTarget(p);
        return mob;
    }

    /** The boon and the downside are on the sphere, and the listeners are in place. */
    private static void joined(GameTestHelper h) {
        h.assertTrue(u().boons().contains(WordsOfOrderBoon.BOON), "The Words of Order are one of the Sphere's boons");
        h.assertTrue(u().drawbacks().stream().anyMatch(d -> d instanceof BrokenWordDrawback), "The Broken Word is one of its downsides");
        h.succeed();
    }

    /** The Command odds: lower Sequences obey, higher ones defy, strain is as wide as the defiance. */
    private static void commandOdds(GameTestHelper h) {
        Command.Odds odds = Command.Odds.of(.25, .15, 0, .9);
        h.assertTrue(TestKit.near(odds.defy(0), .25), "25% defiance at an even gap");
        h.assertTrue(TestKit.near(odds.defy(2), 0), "Two Sequences ahead: nobody defies");
        h.assertTrue(TestKit.near(odds.defy(-3), .7), "Three Sequences behind: 70%");
        h.assertTrue(TestKit.near(odds.defy(-9), .9), "Never past the top");
        h.assertTrue(TestKit.near(odds.strain(0), .25) && TestKit.near(odds.obey(0), .5), "Even: a quarter strain, half obey");
        h.assertTrue(TestKit.near(odds.strain(-3), .3) && TestKit.near(odds.obey(-3), 0), "Far behind: nobody obeys in full");
        h.assertTrue(Command.give(0, 2, odds, .1).defied(), "A low roll defies");
        Command.Heard strained = Command.give(0, 2, odds, .3);
        h.assertTrue(strained.strained() && TestKit.near(strained.strength(), 2 * Command.STRAIN_SHARE), "A middle roll strains, at half strength");
        Command.Heard obeyed = Command.give(0, 2, odds, .9);
        h.assertTrue(obeyed.obeyed() && obeyed.ticks(60) == 120, "A high roll obeys at full strength: " + obeyed.ticks(60));
        h.assertTrue(Command.give(-1, 1, odds, .99).defied() == false && Command.give(5, 1, odds, 0).obeyed(), "Far ahead, even the lowest roll obeys");
        h.assertTrue(Command.give(0, 1, odds, .1).ticks(60) == 0, "A defied word lasts no time");
        h.succeed();
    }

    /** The same roll: a plain zombie (Sequence 10, like a player with no Pathway) obeys, a Sequence 5 Beyonder defies. */
    private static void gapResists(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND);
        Mob zombie = hunter(h, p, 1);
        Mob strong = beyonder(h, p, 5);
        h.assertTrue(WordsOfOrder.gap(p, strong) < WordsOfOrder.gap(p, zombie), "The Beyonder stands higher above the player");
        rolled(.5, () -> {
            h.assertTrue(WordsOfOrder.hear(p, zombie).obeyed(), "The zombie obeys at an even gap");
            h.assertTrue(WordsOfOrder.hear(p, strong).defied(), "The Sequence 5 Beyonder defies the same word");
        });
        h.succeed();
    }

    /** Three hunters close by: Halt! holds them all still, and the Word waits its cooldown. */
    private static void halt(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND);
        List<Mob> mobs = List.of(hunter(h, p, 1), hunter(h, p, -1), hunter(h, p, 1.5));
        rolled(OBEY, () -> h.assertTrue(WordHalt.tryNow(h.getLevel(), p), "Halt! is spoken"));
        for (Mob mob : mobs) h.assertTrue(Root.has(mob, RootRestriction.MOVE) && Root.has(mob, RootRestriction.ATTACK), "Each hunter is held");
        h.assertTrue(!WordsOfOrder.ready(p, WordsOfOrder.Word.HALT), "Halt! waits now");
        rolled(OBEY, () -> h.assertTrue(!WordHalt.tryNow(h.getLevel(), p), "Not again at once"));
        h.succeed();
    }

    /** Two hunters are not enough. */
    private static void haltNeedsThree(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND);
        hunter(h, p, 1);
        hunter(h, p, -1);
        rolled(OBEY, () -> h.assertTrue(!WordHalt.tryNow(h.getLevel(), p), "Two hunters: no Halt!"));
        h.assertTrue(WordsOfOrder.ready(p, WordsOfOrder.Word.HALT), "Nothing was spent");
        h.succeed();
    }

    /** Those who defy are not held; the Word is spent all the same. */
    private static void haltDefied(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND);
        List<Mob> mobs = List.of(hunter(h, p, 1), hunter(h, p, -1), hunter(h, p, 1.5));
        rolled(DEFY, () -> h.assertTrue(WordHalt.tryNow(h.getLevel(), p), "Halt! is spoken"));
        for (Mob mob : mobs) h.assertTrue(!Root.isRooted(mob), "A hunter that defies is not held");
        h.assertTrue(!WordsOfOrder.ready(p, WordsOfOrder.Word.HALT), "The Word was spent");
        h.succeed();
    }

    /** A Beyonder about to cast at the bearer: the cast is refused and its powers locked; then the Word waits. */
    private static void silence(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND);
        Mob mob = beyonder(h, p, 9);
        rolled(OBEY, () -> h.assertTrue(WordSilence.blocks(mob, null), "Silence! refuses the cast"));
        h.assertTrue(AbilityLock.isLocked(mob), "Its powers are locked");
        Mob other = beyonder(h, p, 9);
        rolled(OBEY, () -> h.assertTrue(!WordSilence.blocks(other, null), "The Word waits its cooldown"));
        h.succeed();
    }

    /** Defied: the cast goes on, nothing is locked, and the Word is spent. A mob aiming at someone else is left alone. */
    private static void silenceDefied(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND);
        Mob mob = beyonder(h, p, 9);
        rolled(DEFY, () -> h.assertTrue(!WordSilence.blocks(mob, null), "A defied Silence! does not stop the cast"));
        h.assertTrue(!AbilityLock.isLocked(mob), "Nothing locked");
        h.assertTrue(!WordsOfOrder.ready(p, WordsOfOrder.Word.SILENCE), "Spent all the same");
        WordsOfOrder.refresh(p);
        mob.setTarget(null);
        rolled(OBEY, () -> h.assertTrue(!WordSilence.blocks(mob, null), "A cast at no one is not the Broker's business"));
        h.assertTrue(WordsOfOrder.ready(p, WordsOfOrder.Word.SILENCE), "Nothing spent");
        h.succeed();
    }

    /** The third blow in a row from the same foe sets off Exile!; another foe's blow starts the count over. */
    private static void exile(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND);
        Mob a = hunter(h, p, 1), b = hunter(h, p, -1);
        List<Boolean> out = new ArrayList<>();
        rolled(OBEY, () -> {
            out.add(WordExile.struck(h.getLevel(), p, a));
            out.add(WordExile.struck(h.getLevel(), p, b));          // another one: the count starts over
            out.add(WordExile.struck(h.getLevel(), p, a));
            out.add(WordExile.struck(h.getLevel(), p, a));
            out.add(WordExile.struck(h.getLevel(), p, a));          // the third in a row from 'a'
        });
        h.assertTrue(out.equals(List.of(false, false, false, false, true)), "Only the third in a row speaks: " + out);
        h.assertTrue(!WordsOfOrder.ready(p, WordsOfOrder.Word.EXILE) && WordExile.hits(p, a) == 0, "Spent, the count gone");
        h.succeed();
    }

    /** The Verdict: damage, held, and every stack of guilt paid off for Gray. */
    private static void guilty(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND);
        Mob mob = hunter(h, p, 2);
        Guilt.mark(mob, p, Guilt.maxStacks());
        WordsOfOrder.refresh(p);
        GrayBar.set(p, 0);
        float before = mob.getHealth();
        rolled(OBEY, () -> h.assertTrue(WordGuilty.pronounce(h.getLevel(), p, mob).obeyed(), "It obeys the Verdict"));
        h.assertTrue(mob.getHealth() < before, "The Verdict hurt it: " + mob.getHealth());
        h.assertTrue(Root.has(mob, RootRestriction.MOVE), "It is held");
        h.assertTrue(Guilt.stacks(mob, p) == 0, "Its guilt is spent");
        h.assertTrue(GrayBar.get(p) > 0, "The bearer got Gray for it: " + GrayBar.get(p));
        h.succeed();
    }

    /** Reaching the most guilt it can carry starts the Verdict (its wait starts at once; it falls a moment later). */
    private static void guiltyTrigger(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND);
        Mob mob = hunter(h, p, 2);
        Guilt.mark(mob, p, Guilt.maxStacks() - 1);
        h.assertTrue(WordsOfOrder.ready(p, WordsOfOrder.Word.GUILTY), "Not yet at the top");
        Guilt.mark(mob, p, 1);
        h.assertTrue(!WordsOfOrder.ready(p, WordsOfOrder.Word.GUILTY), "At the top: the Verdict is on its way");
        h.succeed();
    }

    /** The Edict of Peace is written round the bearer; without the Gray it is not. */
    private static void edict(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND);
        hunter(h, p, 2);
        GrayBar.set(p, ChaosMistTuning.EDICT_GRAY - 1);
        h.assertTrue(!WordEdict.tryNow(h.getLevel(), p), "Not enough Gray: no Edict");
        GrayBar.set(p, ChaosMistTuning.EDICT_GRAY + 5);
        h.assertTrue(WordEdict.tryNow(h.getLevel(), p), "The Edict of Peace is proclaimed");
        h.assertTrue(Decree.isWritten(p, WordEdict.DECREE), "Its Decree stands");
        h.assertTrue(GrayBar.get(p) <= 5 + ChaosMistTuning.WORDS_GRAY_PER_HEEDED + 1e-6, "It cost the Gray: " + GrayBar.get(p));
        h.assertTrue(Decree.rules(p, WordEdict.DECREE).contains(Decree.Rule.DEFIANCE), "No Raised Hand is in force");
        Decree.close(p, WordEdict.DECREE);
        h.succeed();
    }

    /** Held with an enemy near: Release! frees the bearer. */
    private static void release(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND);
        hunter(h, p, 3);
        Root.apply(p, 200, RootRestriction.EVERYTHING);
        h.assertTrue(WordRelease.held(p), "Held");
        rolled(OBEY, () -> h.assertTrue(WordRelease.tryNow(h.getLevel(), p), "Release! is spoken"));
        h.assertTrue(!WordRelease.held(p), "Nothing holds the bearer now");
        h.succeed();
    }

    /** With no enemy near, a root is left alone (it may be the bearer's own). */
    private static void releaseAlone(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND);
        Root.apply(p, 200, RootRestriction.EVERYTHING);
        rolled(OBEY, () -> h.assertTrue(!WordRelease.tryNow(h.getLevel(), p), "No enemy: no Release!"));
        h.assertTrue(WordRelease.held(p), "Still held");
        Root.remove(p);
        h.succeed();
    }

    /** A broken deal silences every Word for a while. */
    private static void brokenWord(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND);
        List.of(hunter(h, p, 1), hunter(h, p, -1), hunter(h, p, 1.5));
        BrokenWordDrawback.breakWord(p);
        h.assertTrue(!WordsOfOrder.canSpeak(p), "The Words are silent");
        h.assertTrue(BrokenWordDrawback.ticksLeft(p) == ChaosMistTuning.BROKEN_WORD_SECONDS * 20, "For the whole minute");
        rolled(OBEY, () -> h.assertTrue(!WordHalt.tryNow(h.getLevel(), p), "Halt! cannot be spoken"));
        BrokenWordDrawback.mend(p);
        h.assertTrue(WordsOfOrder.canSpeak(p), "Mended");
        h.succeed();
    }

    /** Carried, not held: a Word lands half as long, and waits twice as long. */
    private static void dormant(GameTestHelper h) {
        ServerPlayer held = bearer(h, Hold.HAND);
        Mob zombie = hunter(h, held, 1);
        rolled(OBEY, () -> {
            int full = WordsOfOrder.hear(held, zombie).ticks(100);
            ServerPlayer carried = UniquenessTestKit.bearer(h, u(), Hold.INVENTORY, "chaos-mist-words-carried");
            WordsOfOrder.refresh(carried);
            int half = WordsOfOrder.hear(carried, zombie).ticks(100);
            h.assertTrue(Math.abs(half * 2 - full) <= 1, "Half as long carried: " + half + " of " + full);
            WordsOfOrder.cooldown(carried, WordsOfOrder.Word.HALT, 10);
            h.assertTrue(WordsOfOrder.cooldownLeft(carried, WordsOfOrder.Word.HALT) == 400, "Twice as long a wait carried");
        });
        h.succeed();
    }
}
