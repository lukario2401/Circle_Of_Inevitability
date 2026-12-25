package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictBorrowed;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.EffectSwap;
import net.lukario.circleofinevitability.combat.LatentFates;
import net.lukario.circleofinevitability.combat.Performance;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.KeyHold;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.SparingWither;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Real-server checks for part 7: Fate Symphony, Grand Symphony, Words of Fate, Fatebender and New Fate, and what was made for
 * them (EffectSwap, EternalEdictBorrowed). KeyHold has its own (KeyHoldGameTests). Run with -PonlyTests=fate_spindle_music_*.
 *
 * A piece is played by hand here (Performance.tick), so most of these are over within one tick, and the Grand Symphony reaches only
 * as far as its own test.
 */
public final class FateSpindleMusicGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("fate_spindle_music_symphony_held", () -> FateSpindleMusicGameTests::symphonyHeld);
        FUNCTIONS.register("fate_spindle_music_symphony_let_go", () -> FateSpindleMusicGameTests::symphonyLetGo);
        FUNCTIONS.register("fate_spindle_music_symphony_wounds", () -> FateSpindleMusicGameTests::symphonyWounds);
        FUNCTIONS.register("fate_spindle_music_symphony_boss", () -> FateSpindleMusicGameTests::symphonyBoss);
        FUNCTIONS.register("fate_spindle_music_symphony_ailments", () -> FateSpindleMusicGameTests::symphonyAilments);
        FUNCTIONS.register("fate_spindle_music_symphony_neither", () -> FateSpindleMusicGameTests::symphonyNeither);
        FUNCTIONS.register("fate_spindle_music_symphony_resisted", () -> FateSpindleMusicGameTests::symphonyResisted);
        FUNCTIONS.register("fate_spindle_music_symphony_ends", () -> FateSpindleMusicGameTests::symphonyEnds);
        FUNCTIONS.register("fate_spindle_music_symphony_put_away", () -> FateSpindleMusicGameTests::symphonyPutAway);
        FUNCTIONS.register("fate_spindle_music_words", () -> FateSpindleMusicGameTests::words);
        FUNCTIONS.register("fate_spindle_music_words_silence", () -> FateSpindleMusicGameTests::wordsSilence);
        FUNCTIONS.register("fate_spindle_music_words_silence_stays", () -> FateSpindleMusicGameTests::wordsSilenceStays);
        FUNCTIONS.register("fate_spindle_music_bender_health", () -> FateSpindleMusicGameTests::benderHealth);
        FUNCTIONS.register("fate_spindle_music_bender_never_kills", () -> FateSpindleMusicGameTests::benderNeverKills);
        FUNCTIONS.register("fate_spindle_music_bender_boss", () -> FateSpindleMusicGameTests::benderBoss);
        FUNCTIONS.register("fate_spindle_music_bender_effects", () -> FateSpindleMusicGameTests::benderEffects);
        FUNCTIONS.register("fate_spindle_music_bender_effects_stay", () -> FateSpindleMusicGameTests::benderEffectsStay);
        FUNCTIONS.register("fate_spindle_music_bender_max_health", () -> FateSpindleMusicGameTests::benderMaxHealth);
        FUNCTIONS.register("fate_spindle_music_bender_resisted", () -> FateSpindleMusicGameTests::benderResisted);
        FUNCTIONS.register("fate_spindle_music_bender_price", () -> FateSpindleMusicGameTests::benderPrice);
        FUNCTIONS.register("fate_spindle_music_grand_plain", () -> FateSpindleMusicGameTests::grandPlain);
        FUNCTIONS.register("fate_spindle_music_grand_gatherer", () -> FateSpindleMusicGameTests::grandGatherer);
        FUNCTIONS.register("fate_spindle_music_grand_weaver", () -> FateSpindleMusicGameTests::grandWeaver);
        FUNCTIONS.register("fate_spindle_music_grand_judge", () -> FateSpindleMusicGameTests::grandJudge);
        FUNCTIONS.register("fate_spindle_music_grand_played", () -> FateSpindleMusicGameTests::grandPlayed);
        FUNCTIONS.register("fate_spindle_music_grand_last_chord", () -> FateSpindleMusicGameTests::grandLastChord);
        FUNCTIONS.register("fate_spindle_music_grand_ends", () -> FateSpindleMusicGameTests::grandEnds);
        FUNCTIONS.register("fate_spindle_music_new_fate_list", () -> FateSpindleMusicGameTests::newFateList);
        FUNCTIONS.register("fate_spindle_music_new_fate_ends", () -> FateSpindleMusicGameTests::newFateEnds);
        FUNCTIONS.register("fate_spindle_music_new_fate_not_ours", () -> FateSpindleMusicGameTests::newFateNotOurs);
        FUNCTIONS.register("fate_spindle_music_held_is_one_press", () -> FateSpindleMusicGameTests::heldIsOnePress);
        FUNCTIONS.register("fate_spindle_music_dormant", () -> FateSpindleMusicGameTests::dormant);
    }

    private FateSpindleMusicGameTests() {}

    private static final Uniqueness U = FateSpindle.UNIQUENESS;
    private static final int SEALED = FateSpindle.SEALED, UNSEALED = FateSpindle.UNSEALED;

    // =========================
    // Shorthands
    // =========================

    private static ServerPlayer bearer(GameTestHelper h, int mode) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, Hold.HAND, mode, "spindle-music");
        h.addCleanup(ok -> {
            FateSymphony.stop(p);
            GrandSymphony.stop(p);
            SpindleFutures.end(p);
            KeyHold.released(p);
        });
        return p;
    }

    /** A plain husk with nothing on it and no Pathway, two blocks before the player's eyes. Above 150 health it is a boss (Spells.BOSS_HEALTH). */
    private static Mob husk(GameTestHelper h, float max, float health) {
        return husk(h, new BlockPos(1, 1, 2), max, health);
    }

    private static Mob husk(GameTestHelper h, BlockPos at, float max, float health) {
        Mob husk = TestKit.dummy(h, EntityTypes.HUSK, at);
        BeyonderMobs.roll(husk);                                // now, not on its first tick: then it stays what it is
        BeyonderMobs.clear(husk);
        husk.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        plainHealth(husk, max, health);
        return husk;
    }

    /** A Sequence 5, far above a bearer without a Pathway, with a hundred health. */
    private static Mob strong(GameTestHelper h, BlockPos at) {
        Mob husk = husk(h, at, 100, 100);
        BeyonderMobs.make(husk, "Justiciar", 5);
        plainHealth(husk, 100, 100);
        return husk;
    }

    /** Exactly so much, whatever a leader's or a Sequence's bonus would add. */
    private static void plainHealth(Mob one, float max, float health) {
        one.getAttribute(Attributes.MAX_HEALTH).removeModifiers();
        TestKit.health(one, max, health);
    }

    private static void lookAt(ServerPlayer p, LivingEntity at) {
        p.lookAt(EntityAnchorArgument.Anchor.EYES, at.getEyePosition());
    }

    private static void pick(ServerPlayer p, String id) {
        U.selectIn(p, FateSpindle.unsealed(p) ? UNSEALED : SEALED, U.power(SpindlePowers.key(id)));
    }

    /** R as the packet brings it: down, and cast. */
    private static void pressR(ServerPlayer p) {
        KeyHold.pressed(p);
        UniquenessItem.castFromKey(p.level(), p, false);
    }

    private static void tapR(ServerPlayer p) {
        pressR(p);
        KeyHold.released(p);
    }

    /** One second of the spindle, its river (part 4) kept off the tests beside this one. */
    private static void second(ServerPlayer p) {
        double river = SpindleTuning.RIVER_RADIUS;
        SpindleTuning.RIVER_RADIUS = 1;
        try {
            UniquenessTestKit.seconds(p, U, 1);
        } finally {
            SpindleTuning.RIVER_RADIUS = river;
        }
    }

    /** The piece they play goes on by so many ticks, now. */
    private static void playOn(ServerPlayer p, int ticks) {
        Performance piece = Performance.of(p);
        for (int i = 0; i < ticks && piece != null && Performance.of(p) == piece; i++) piece.tick();
    }

    /** Ticks this ability still waits. */
    private static long waits(ServerPlayer p, String id) {
        return Math.max(0, U.state(p).getLongOr("ready_" + SpindlePowers.key(id), 0L) - p.level().getGameTime());
    }

    private static boolean near(float a, float b) {
        return TestKit.near(a, b, .01);
    }

    private static MobEffectInstance effect(net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> kind, int ticks, int level) {
        return new MobEffectInstance(kind, ticks, level);
    }

    /** With no latent fates of its own at the end, so that only what is asked is counted. */
    private static void alone(Runnable test) {
        int fates = SpindleTuning.SYMPHONY_FATES;
        SpindleTuning.SYMPHONY_FATES = 0;
        try {
            test.run();
        } finally {
            SpindleTuning.SYMPHONY_FATES = fates;
        }
    }

    /** The Grand Symphony within this test's walls, with no latent fates. */
    private static void within(Runnable test) {
        double radius = SpindleTuning.GRAND_RADIUS, river = SpindleTuning.RIVER_RADIUS;
        int[] fates = SpindleTuning.GRAND_FATES;
        SpindleTuning.GRAND_RADIUS = 2.6;
        SpindleTuning.RIVER_RADIUS = 1;                         // a thread can make it rise
        SpindleTuning.GRAND_FATES = new int[]{0, 0, 0, 0};
        try {
            test.run();
        } finally {
            SpindleTuning.GRAND_RADIUS = radius;
            SpindleTuning.RIVER_RADIUS = river;
            SpindleTuning.GRAND_FATES = fates;
        }
    }

    // =========================
    // Fate Symphony
    // =========================

    /** Held to the end: two phrases, the fate played back, a thread, and only then the wait. The key repeating itself changes nothing. */
    private static void symphonyHeld(GameTestHelper h) {
        ServerPlayer p = bearer(h, SEALED);
        Mob husk = husk(h, 150, 100);
        pick(p, "fate_symphony");
        p.setXRot(-90);
        pressR(p);
        h.assertTrue(!FateSymphony.isPlaying(p) && waits(p, "fate_symphony") == 0, "Nobody looked at, nothing played");
        KeyHold.released(p);
        lookAt(p, husk);
        pressR(p);
        h.assertTrue(FateSymphony.isPlaying(p) && waits(p, "fate_symphony") == 0, "It plays, and no wait has begun");
        playOn(p, SpindleTuning.SYMPHONY_PHRASES[1]);
        float after = husk.getHealth();
        int threads = SpindleThreads.count(p, husk);
        h.assertTrue(after < 100 && FateSymphony.isPlaying(p), "Two phrases cut it a little (" + after + ")");
        pressR(p);
        h.assertTrue(FateSymphony.isPlaying(p), "R that repeats itself changes nothing");
        playOn(p, SpindleTuning.SYMPHONY_TICKS);
        h.assertTrue(!FateSymphony.isPlaying(p) && husk.getHealth() < after - 20, "Its fate is played back at it (" + husk.getHealth() + ")");
        h.assertTrue(SpindleThreads.count(p, husk) == threads + SpindleTuning.SYMPHONY_GATHERS, "It gave up a thread");
        h.assertTrue(waits(p, "fate_symphony") == SpindleTuning.SYMPHONY_EVERY_SECONDS * 20L, "Now it waits (" + waits(p, "fate_symphony") + ")");
        KeyHold.released(p);
        tapR(p);
        h.assertTrue(!FateSymphony.isPlaying(p), "And does not play again before that");
        h.succeed();
    }

    /** Before the first phrase nothing happens; after it half of the end is heard, and it counts. */
    private static void symphonyLetGo(GameTestHelper h) {
        ServerPlayer p = bearer(h, SEALED);
        Mob husk = husk(h, 150, 75);
        pick(p, "fate_symphony");
        lookAt(p, husk);
        pressR(p);
        playOn(p, SpindleTuning.SYMPHONY_PHRASES[0] - 1);
        KeyHold.released(p);
        h.assertTrue(!FateSymphony.isPlaying(p) && near(husk.getHealth(), 75) && waits(p, "fate_symphony") == 0, "Too early: nothing at all");
        alone(() -> {
            pressR(p);
            playOn(p, SpindleTuning.SYMPHONY_PHRASES[0]);
            float phrase = husk.getHealth(), whole = FateSymphony.woundDamage(husk, 1);
            KeyHold.released(p);
            float lost = phrase - husk.getHealth();
            h.assertTrue(!FateSymphony.isPlaying(p) && lost > whole * .3f && lost < whole * .6f, "A last chord is half of it (" + lost + " of " + whole + ")");
        });
        h.assertTrue(waits(p, "fate_symphony") > 0, "That counts as played");
        h.succeed();
    }

    /** The more health it misses, the more it hurts. */
    private static void symphonyWounds(GameTestHelper h) {
        ServerPlayer p = bearer(h, SEALED);
        Mob husk = husk(h, 100, 100);
        h.assertTrue(!FateSymphony.isWounded(husk), "Whole");
        husk.setHealth(60);
        h.assertTrue(FateSymphony.isWounded(husk) && near(FateSymphony.woundDamage(husk, 1), SpindleTuning.SYMPHONY_DAMAGE + SpindleTuning.SYMPHONY_MISSING * 40), "It misses 40");
        float few = FateSymphony.woundDamage(husk, 1);
        husk.setHealth(50);
        h.assertTrue(FateSymphony.woundDamage(husk, 1) > few, "It misses more, it hurts more");
        alone(() -> {
            List<String> what = FateSymphony.playBack(p, husk, h.getLevel(), 1f);
            h.assertTrue(what.size() == 1 && husk.getHealth() < 50 - SpindleTuning.SYMPHONY_DAMAGE, "Its wounds hurt again and nothing else (" + what + ", " + husk.getHealth() + ")");
        });
        h.succeed();
    }

    /** A boss loses its share at most, however little is left of it; so does a player. */
    private static void symphonyBoss(GameTestHelper h) {
        ServerPlayer p = bearer(h, SEALED);
        Mob boss = husk(h, 1000, 500);
        alone(() -> FateSymphony.playBack(p, boss, h.getLevel(), 1f));
        float lost = 500 - boss.getHealth();
        h.assertTrue(lost > 0 && lost <= 1000 * SpindleTuning.SYMPHONY_BOSS_SHARE + .01f, "8% of its health and no more (" + lost + ")");
        boss.setHealth(500);
        alone(() -> FateSymphony.playBack(p, boss, h.getLevel(), SpindleTuning.LAST_CHORD));
        lost = 500 - boss.getHealth();
        h.assertTrue(lost > 0 && lost <= 1000 * SpindleTuning.SYMPHONY_BOSS_SHARE * SpindleTuning.LAST_CHORD + .01f, "A last chord takes half of that at most (" + lost + ")");
        Mob scarred = husk(h, new BlockPos(0, 1, 1), 180, 40);
        scarred.getAttribute(Attributes.MAX_HEALTH).addTransientModifier(new AttributeModifier(
                Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "test_scar"), -.25, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        h.assertTrue(near(scarred.getMaxHealth(), 135) && SpindleMusic.isGreat(scarred), "Its health was cut down, and it is a boss still");
        alone(() -> FateSymphony.playBack(p, scarred, h.getLevel(), 1f));
        h.assertTrue(40 - scarred.getHealth() <= 135 * SpindleTuning.SYMPHONY_BOSS_SHARE + .01f, "So its share holds (" + scarred.getHealth() + ")");
        ServerPlayer they = TestKit.player(h, "spindle-foe", new Vec3(.5, 1, 2.5));
        they.setHealth(they.getMaxHealth() * .6f);
        alone(() -> FateSymphony.playBack(p, they, h.getLevel(), 1f));
        float theirs = they.getMaxHealth() * .6f - they.getHealth();
        h.assertTrue(theirs > 0 && theirs <= they.getMaxHealth() * SpindleTuning.SYMPHONY_PLAYER_SHARE + .01f && they.isAlive(), "A player 35% at most (" + theirs + ")");
        h.succeed();
    }

    /** The bad things grow a level and last longer; the good, the endless and what is at the top already do not grow. */
    private static void symphonyAilments(GameTestHelper h) {
        ServerPlayer p = bearer(h, SEALED);
        Mob husk = husk(h, 100, 100);
        husk.addEffect(effect(MobEffects.SLOWNESS, 200, 0));
        husk.addEffect(effect(MobEffects.SPEED, 200, 0));
        husk.addEffect(effect(MobEffects.WEAKNESS, MobEffectInstance.INFINITE_DURATION, 0));
        husk.addEffect(effect(MobEffects.MINING_FATIGUE, 200, SpindleTuning.SYMPHONY_LEVEL_MOST - 1));
        alone(() -> FateSymphony.playBack(p, husk, h.getLevel(), 1f));
        MobEffectInstance slow = husk.getEffect(MobEffects.SLOWNESS), tired = husk.getEffect(MobEffects.MINING_FATIGUE);
        h.assertTrue(slow.getAmplifier() == 1 && slow.getDuration() == Math.round(200 * (1 + SpindleTuning.SYMPHONY_LONGER)), "Slowness II, half as long again (" + slow + ")");
        h.assertTrue(tired.getAmplifier() == SpindleTuning.SYMPHONY_LEVEL_MOST - 1 && tired.getDuration() > 200, "At the top it only lasts longer (" + tired + ")");
        h.assertTrue(husk.getEffect(MobEffects.SPEED).getAmplifier() == 0 && husk.getEffect(MobEffects.SPEED).getDuration() == 200, "A blessing is not made stronger");
        h.assertTrue(husk.getEffect(MobEffects.WEAKNESS).getAmplifier() == 0 && husk.getEffect(MobEffects.WEAKNESS).isInfiniteDuration(), "Nor what never ends");
        h.assertTrue(near(husk.getHealth(), 100), "It was not wounded: no harm");
        slow = husk.getEffect(MobEffects.SLOWNESS);
        int level = slow.getAmplifier(), ticks = slow.getDuration();
        FateSymphony.worsen(p, husk, .5f, false);
        slow = husk.getEffect(MobEffects.SLOWNESS);
        h.assertTrue(slow.getAmplifier() == level && slow.getDuration() > ticks, "A last chord only makes them longer");
        h.succeed();
    }

    /** Whole and with nothing on it: ill luck, or its mind slips and it turns on whoever is nearest. */
    private static void symphonyNeither(GameTestHelper h) {
        ServerPlayer p = bearer(h, SEALED);
        Mob husk = husk(h, 100, 100), other = husk(h, new BlockPos(1, 1, 1), 100, 100);
        List<String> what = FateSymphony.playBack(p, husk, h.getLevel(), 1f);
        h.assertTrue(what.size() == 1, "One thing befell it (" + what + ")");
        Mob lucky = husk(h, new BlockPos(0, 1, 2), 100, 100);
        h.assertTrue(FateSymphony.unlucky(p, lucky, 1f), "Ill luck");
        Taunt.remove(husk);
        h.assertTrue(FateSymphony.slips(p, husk, h.getLevel(), 1f), "Its mind slips");
        LivingEntity at = Taunt.targetOf(husk);
        h.assertTrue(at == other || at == lucky, "It turns on a neighbour, not on the bearer (" + at + ")");
        h.assertTrue(!LatentFates.happen("no such fate", p, husk, h.getLevel(), 1f), "A fate nobody knows does not happen");
        h.succeed();
    }

    /** A stronger Sequence hears less of it, and threads held of it make it louder. */
    private static void symphonyResisted(GameTestHelper h) {
        ServerPlayer p = bearer(h, SEALED);
        Mob plain = husk(h, 100, 100), strong = strong(h, new BlockPos(0, 1, 2));
        h.assertTrue(near(SpindleMusic.strength(p, plain), 1), "Nobody above, no thread: as it is");
        h.assertTrue(SpindleMusic.strength(p, strong) < .7f, "Above the bearer: weaker (" + SpindleMusic.strength(p, strong) + ")");
        SpindleThreads.gather(p, plain, 3);
        h.assertTrue(near(SpindleMusic.strength(p, plain), 1 + 3 * SpindleTuning.MUSIC_PER_THREAD), "Three threads make it louder");
        h.assertTrue(SpindleWords.holds(p, strong) < SpindleWords.holds(p, plain), "The Words hold it for less time too");
        h.succeed();
    }

    /** Broken off, or with nobody left to hear it: over, and nothing was spent. */
    private static void symphonyEnds(GameTestHelper h) {
        ServerPlayer p = bearer(h, SEALED);
        Mob husk = husk(h, 150, 75);
        AtomicInteger done = new AtomicInteger();
        h.assertTrue(FateSymphony.play(p, husk, h.getLevel(), done::incrementAndGet), "It plays");
        h.assertTrue(!FateSymphony.play(p, husk, h.getLevel(), done::incrementAndGet), "One piece at a time");
        playOn(p, 25);
        Performance.of(p).breakOff();
        h.assertTrue(!FateSymphony.isPlaying(p) && done.get() == 0, "Broken off: no end and no wait");
        h.assertTrue(FateSymphony.play(p, husk, h.getLevel(), done::incrementAndGet), "It plays again at once");
        husk.discard();
        h.runAfterDelay(8, () -> {
            h.assertTrue(!FateSymphony.isPlaying(p) && done.get() == 0, "Nobody left to hear it: over");
            h.succeed();
        });
    }

    /** Out of the hand it stops, though the spindle is still on them. */
    private static void symphonyPutAway(GameTestHelper h) {
        ServerPlayer p = bearer(h, SEALED);
        Mob husk = husk(h, 150, 75);
        AtomicInteger done = new AtomicInteger();
        FateSymphony.play(p, husk, h.getLevel(), done::incrementAndGet);
        p.getInventory().setItem(20, p.getMainHandItem().copy());
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        h.runAfterDelay(8, () -> {
            h.assertTrue(!FateSymphony.isPlaying(p) && done.get() == 0, "The spindle sleeps in the bag: no music");
            h.succeed();
        });
    }

    // =========================
    // Words of Fate
    // =========================

    /** Frozen and afraid, half as long for a boss. */
    private static void words(GameTestHelper h) {
        ServerPlayer p = bearer(h, SEALED);
        Mob husk = husk(h, 100, 100), boss = husk(h, new BlockPos(0, 1, 2), 1000, 1000);
        h.assertTrue(SpindleWords.holds(p, husk) == SpindleTuning.WORDS_HOLD && SpindleWords.holds(p, boss) == SpindleTuning.WORDS_HOLD / 2, "5 seconds, a boss half of it");
        pick(p, "words_of_fate");
        lookAt(p, husk);
        tapR(p);
        for (RootRestriction one : List.of(RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.ATTACK, RootRestriction.TELEPORT))
            h.assertTrue(Root.ticksLeft(husk, one) == SpindleTuning.WORDS_HOLD, "Held: " + one + " (" + Root.ticksLeft(husk, one) + ")");
        h.assertTrue(Fear.isAfraid(husk) && Fear.sourceOf(husk) == p, "Afraid of the bearer");
        h.assertTrue(!Root.isRooted(boss), "Only the one it was said to");
        h.succeed();
    }

    /** Then nothing answers the bearer: no key, not the spindle, and it says how long. */
    private static void wordsSilence(GameTestHelper h) {
        ServerPlayer p = bearer(h, SEALED);
        Mob husk = husk(h, 100, 50);
        h.assertTrue(SpindleWords.refusal(p) == null && U.whyLocked(p) == null, "Nothing to say before it");
        SpindleWords.speak(p, husk, h.getLevel());
        h.assertTrue(Silence.isSilenced(p) && Silence.blocksKey(p, 1), "Every ability key is stopped");
        h.assertTrue(SpindleWords.silenced(p) && SpindleWords.silenceLeft(p) == SpindleTuning.WORDS_SILENCE, "So is the spindle");
        h.assertTrue(U.whyLocked(p) != null && U.whyLocked(p).getString().contains(SpindleTuning.WORDS_SILENCE / 20 + " s"), "It says how long: " + U.whyLocked(p));
        pick(p, "fatebender");
        lookAt(p, husk);
        tapR(p);
        h.assertTrue(near(husk.getHealth(), 50) && waits(p, "fatebender") == 0, "R does nothing");
        SpindleWords.forget(p);
        tapR(p);
        h.assertTrue(waits(p, "fatebender") > 0, "When it is over R casts again");
        h.succeed();
    }

    /** Not to be got rid of: put away and taken back, or lifted by something else, the spindle still does not answer. */
    private static void wordsSilenceStays(GameTestHelper h) {
        ServerPlayer p = bearer(h, SEALED);
        Mob husk = husk(h, 100, 50);
        SpindleWords.speak(p, husk, h.getLevel());
        ItemStack spindle = p.getMainHandItem().copy();
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        second(p);
        second(p);
        p.setItemInHand(InteractionHand.MAIN_HAND, spindle);
        second(p);
        h.assertTrue(SpindleWords.silenced(p) && Silence.isSilenced(p), "Put away and back: still silent");
        Silence.lift(p);
        pick(p, "fatebender");
        lookAt(p, husk);
        tapR(p);
        h.assertTrue(!Silence.isSilenced(p) && waits(p, "fatebender") == 0 && near(husk.getHealth(), 50), "Lifted by something else: other keys work, the spindle does not");
        SpindleWords.silence(p, h.getLevel(), 20);
        h.assertTrue(SpindleWords.silenceLeft(p) > 20, "A shorter one never cuts it short");
        h.succeed();
    }

    // =========================
    // Fatebender
    // =========================

    /** The shares change places, both ways. */
    private static void benderHealth(GameTestHelper h) {
        ServerPlayer p = bearer(h, SEALED);
        Mob husk = husk(h, 100, 80);
        p.setHealth(p.getMaxHealth() * .25f);
        Fatebender.Swap swap = Fatebender.swap(p, husk);
        h.assertTrue(near(Fatebender.share(p), .8f) && near(Fatebender.share(husk), .25f), "80% for 25% (" + p.getHealth() + ", " + husk.getHealth() + ")");
        h.assertTrue(near(swap.mineBefore(), .25f) && near(swap.mineNow(), .8f) && near(swap.theirsNow(), .25f) && swap.effects().isEmpty(), "And it says so");
        Fatebender.swap(p, husk);
        h.assertTrue(near(Fatebender.share(p), .25f) && near(Fatebender.share(husk), .8f), "A bad bargain is the bearer's to make");
        h.succeed();
    }

    /** One health point for them, two hearts for the bearer; and what little there was is not made more of. */
    private static void benderNeverKills(GameTestHelper h) {
        ServerPlayer p = bearer(h, SEALED);
        Mob husk = husk(h, 100, 1);
        p.setHealth(p.getMaxHealth());
        Fatebender.swap(p, husk);
        h.assertTrue(near(p.getHealth(), SpindleTuning.BENDER_KEEPS) && near(husk.getHealth(), 100), "The bearer keeps two hearts (" + p.getHealth() + ")");
        Mob small = husk(h, new BlockPos(0, 1, 2), 10, 10);
        p.setHealth(1);
        Fatebender.swap(p, small);
        h.assertTrue(near(small.getHealth(), 1) && near(p.getHealth(), p.getMaxHealth()), "The other keeps one point (" + small.getHealth() + ")");
        Mob dying = husk(h, new BlockPos(2, 1, 2), 100, 1);
        p.setHealth(2);
        Fatebender.swap(p, dying);
        h.assertTrue(near(p.getHealth(), 2) && p.isAlive() && dying.isAlive(), "Two points stay two: the floor gives nothing (" + p.getHealth() + ")");
        h.succeed();
    }

    /** A boss moves by 15% at most, down and up, and the bearer by the same share. */
    private static void benderBoss(GameTestHelper h) {
        ServerPlayer p = bearer(h, SEALED);
        Mob boss = husk(h, 1000, 800);
        p.setHealth(p.getMaxHealth() * .3f);
        Fatebender.swap(p, boss);
        h.assertTrue(near(boss.getHealth(), 650) && near(Fatebender.share(p), .45f), "15% from it to the bearer (" + boss.getHealth() + ", " + Fatebender.share(p) + ")");
        p.setHealth(p.getMaxHealth());
        boss.setHealth(200);
        Fatebender.swap(p, boss);
        h.assertTrue(near(boss.getHealth(), 350) && near(Fatebender.share(p), .85f), "And 15% the other way (" + boss.getHealth() + ")");
        ServerPlayer they = TestKit.player(h, "spindle-foe", new Vec3(.5, 1, 2.5));
        p.setHealth(p.getMaxHealth() * .25f);
        Fatebender.swap(p, they);
        h.assertTrue(near(Fatebender.share(they), .85f) && near(Fatebender.share(p), .4f), "No more from a player (" + they.getHealth() + ")");
        h.succeed();
    }

    /** What is on each goes to the other, with its level and its time; the same kind on both changes places. */
    private static void benderEffects(GameTestHelper h) {
        ServerPlayer p = bearer(h, SEALED);
        Mob husk = husk(h, 100, 100);
        p.addEffect(effect(MobEffects.SLOWNESS, 300, 2));
        p.addEffect(effect(MobEffects.SPEED, 100, 0));
        husk.addEffect(effect(MobEffects.STRENGTH, 400, 1));
        husk.addEffect(effect(MobEffects.SPEED, 250, 3));
        Fatebender.Swap swap = Fatebender.swap(p, husk);
        h.assertTrue(is(husk, MobEffects.SLOWNESS, 300, 2) && !p.hasEffect(MobEffects.SLOWNESS), "The bearer's bad one is the other's now");
        h.assertTrue(is(p, MobEffects.STRENGTH, 400, 1) && !husk.hasEffect(MobEffects.STRENGTH), "The other's good one is the bearer's");
        h.assertTrue(is(p, MobEffects.SPEED, 250, 3) && is(husk, MobEffects.SPEED, 100, 0), "Speed for Speed");
        h.assertTrue(swap.effects().toFirst().size() == 2 && swap.effects().toSecond().size() == 2, "Two each way");
        h.assertTrue(Fatebender.told(p, husk, swap).contains("you take"), "And it says so: " + Fatebender.told(p, husk, swap));
        h.succeed();
    }

    private static boolean is(LivingEntity one, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> kind, int ticks, int level) {
        MobEffectInstance has = one.getEffect(kind);
        return has != null && has.getAmplifier() == level && Math.abs(has.getDuration() - ticks) <= 1;
    }

    /** What never ends, what an aura gives, and what cannot land on the other side stay where they are. Used-up golden hearts do not come back. */
    private static void benderEffectsStay(GameTestHelper h) {
        ServerPlayer p = bearer(h, SEALED);
        Mob husk = husk(h, 100, 100);
        p.addEffect(effect(MobEffects.NIGHT_VISION, MobEffectInstance.INFINITE_DURATION, 0));
        p.addEffect(new MobEffectInstance(MobEffects.HASTE, 200, 0, true, false));
        p.addEffect(effect(MobEffects.POISON, 300, 0));                                 // the undead take none
        husk.addEffect(effect(MobEffects.ABSORPTION, 300, 1));
        husk.setAbsorptionAmount(1);
        EffectSwap.Swapped swapped = EffectSwap.swap(p, husk, 1f);
        h.assertTrue(p.hasEffect(MobEffects.NIGHT_VISION) && p.hasEffect(MobEffects.HASTE) && !husk.hasEffect(MobEffects.HASTE), "The endless and the ambient stay");
        h.assertTrue(p.hasEffect(MobEffects.POISON) && !husk.hasEffect(MobEffects.POISON), "Poison stays with the living");
        h.assertTrue(p.hasEffect(MobEffects.ABSORPTION) && p.getAbsorptionAmount() <= 1, "Absorption comes with what was left of it (" + p.getAbsorptionAmount() + ")");
        h.assertTrue(swapped.toFirst().size() == 1 && swapped.toSecond().isEmpty(), "Only that one moved");
        Mob other = husk(h, new BlockPos(0, 1, 2), 100, 100);
        for (var kind : List.of(MobEffects.SPEED, MobEffects.STRENGTH, MobEffects.RESISTANCE, MobEffects.SLOWNESS)) husk.addEffect(effect(kind, 200, 0));
        EffectSwap.Swapped half = EffectSwap.swap(other, husk, .5f);
        h.assertTrue(half.toFirst().size() == 2 && husk.getActiveEffects().size() == 2, "Half of four is two");
        Mob bones = TestKit.dummy(h, EntityTypes.WITHER_SKELETON, new BlockPos(2, 1, 2));      // it can't wither
        h.assertTrue(SparingWither.apply(p, 200, 0), "A price paid a moment ago");
        EffectSwap.swap(p, bones, 1f);
        h.assertTrue(SparingWither.isOn(p) && !bones.hasEffect(MobEffects.WITHER), "Its Wither comes back as one that never kills");
        h.succeed();
    }

    /** Health Boost changes sides: the shares are those from before it, of the maximum each has after it. */
    private static void benderMaxHealth(GameTestHelper h) {
        ServerPlayer p = bearer(h, SEALED);
        Mob husk = husk(h, 100, 100);
        float plain = p.getMaxHealth();
        p.addEffect(effect(MobEffects.HEALTH_BOOST, 600, 4));
        h.assertTrue(p.getMaxHealth() > plain, "Boosted");
        p.setHealth(p.getMaxHealth() / 2);
        Fatebender.swap(p, husk);
        h.assertTrue(near(p.getMaxHealth(), plain) && near(p.getHealth(), plain), "The bearer is whole, and as large as ever (" + p.getHealth() + ")");
        h.assertTrue(husk.getMaxHealth() > 100 && near(Fatebender.share(husk), .5f), "The other is larger, and half full (" + husk.getHealth() + " of " + husk.getMaxHealth() + ")");
        h.succeed();
    }

    /** One of a stronger Sequence holds on to a part of its fate. */
    private static void benderResisted(GameTestHelper h) {
        ServerPlayer p = bearer(h, SEALED);
        Mob strong = strong(h, new BlockPos(1, 1, 2));
        float through = Fatebender.through(p, strong);
        h.assertTrue(through > 0 && through < .7f, "Only a part gets through (" + through + ")");
        p.setHealth(p.getMaxHealth() * .5f);
        Fatebender.swap(p, strong);
        h.assertTrue(near(Fatebender.share(strong), 1 - .5f * through) && near(Fatebender.share(p), .5f + .5f * through), "Each moves by that part (" + strong.getHealth() + ")");
        h.succeed();
    }

    /** The swap first, then its price: health, debt and a wait. It kills nobody, and what cannot be paid is owed. */
    private static void benderPrice(GameTestHelper h) {
        ServerPlayer p = bearer(h, SEALED);
        Mob husk = husk(h, 100, 100);
        pick(p, "fatebender");
        lookAt(p, husk);
        p.setHealth(p.getMaxHealth() * .5f);
        tapR(p);
        float cost = Backlash.costFor(p, husk, SpindleTuning.BACKLASH_SWAP);
        h.assertTrue(near(p.getHealth(), p.getMaxHealth() - cost) && near(husk.getHealth(), 50), "Swapped, then paid (" + p.getHealth() + ")");
        h.assertTrue(TestKit.near(FateDebt.debt(p), SpindleTuning.DEBT_SWAP, .01), "It is owed to Fate (" + FateDebt.debt(p) + ")");
        h.assertTrue(waits(p, "fatebender") == SpindleTuning.BENDER_EVERY_SECONDS * 20L, "And it waits");
        tapR(p);
        h.assertTrue(near(husk.getHealth(), 50), "No second one before that");
        p.setHealth(2);
        double owed = FateDebt.debt(p);
        Fatebender.pay(p, husk);
        h.assertTrue(p.isAlive() && p.getHealth() >= SpindleTuning.BACKLASH_LEAVES - .01f && p.getHealth() < 2, "It takes what there is and never the last (" + p.getHealth() + ")");
        h.assertTrue(TestKit.near(FateDebt.debt(p) - owed, SpindleTuning.DEBT_SWAP + SpindleTuning.BENDER_OWED, .01), "The rest is owed");
        h.succeed();
    }

    // =========================
    // Grand Symphony
    // =========================

    /** Only music: every movement hurts more than the one before, foes only. */
    private static void grandPlain(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        Mob husk = husk(h, 150, 150);
        Mob cow = TestKit.dummy(h, EntityTypes.COW, new BlockPos(1, 1, 1), 40, 40);
        within(() -> {
            float last = 0;
            for (int movement = 0; movement < SpindleTuning.GRAND_MOVEMENTS.length; movement++) {
                float before = husk.getHealth();
                h.assertTrue(GrandSymphony.perform(p, h.getLevel(), movement, 1f, null) >= 1, "It is heard");
                float lost = before - husk.getHealth();
                h.assertTrue(lost > last, "Movement " + (movement + 1) + " is louder (" + lost + " after " + last + ")");
                last = lost;
            }
        });
        h.assertTrue(near(cow.getHealth(), 40) && SpindleThreads.count(p, husk) == 0, "No cow is harmed, and it has no colour: no thread");
        h.succeed();
    }

    /** The Gatherer's: a thread from each, and the bearer heals. */
    private static void grandGatherer(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        Mob husk = husk(h, 1000, 1000);
        p.setHealth(10);
        within(() -> GrandSymphony.perform(p, h.getLevel(), 0, 1f, Turning.Lady.GATHERER));
        h.assertTrue(SpindleThreads.count(p, husk) == SpindleTuning.GRAND_THREADS[0], "A thread");
        h.assertTrue(p.getHealth() > 10, "And the bearer heals (" + p.getHealth() + ")");
        h.succeed();
    }

    /** The Weaver's: a random weave, never more than one foe can carry. */
    private static void grandWeaver(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        Mob husk = husk(h, 1000, 1000);
        within(() -> {
            GrandSymphony.perform(p, h.getLevel(), 0, 1f, Turning.Lady.WEAVER);
            h.assertTrue(SpindleWeaves.sewn(p, husk) == 1, "One weave (" + SpindleWeaves.sewn(p, husk) + ")");
            for (int i = 0; i < 6; i++) GrandSymphony.perform(p, h.getLevel(), 0, 1f, Turning.Lady.WEAVER);
        });
        h.assertTrue(SpindleWeaves.sewn(p, husk) <= 3, "Never more than the three one foe can carry");
        SpindleWeaves.clear(p);
        h.succeed();
    }

    /** The Judge's: a blessing cut, and what goes past armour takes only its share of a boss. */
    private static void grandJudge(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        Mob boss = husk(h, 1000, 1000);
        boss.addEffect(effect(MobEffects.STRENGTH, 400, 0));
        boss.addEffect(effect(MobEffects.SPEED, 200, 0));
        within(() -> GrandSymphony.perform(p, h.getLevel(), 3, 1f, Turning.Lady.JUDGE));
        h.assertTrue(boss.getActiveEffects().size() == 1, "One blessing is cut, the other stays (" + boss.getActiveEffects() + ")");
        float lost = 1000 - boss.getHealth(), most = SpindleTuning.GRAND_DAMAGE[3] + 1000 * SpindleTuning.GRAND_JUDGE_BOSS_SHARE;
        h.assertTrue(lost > 0 && lost <= most, "No boss dies of it (" + lost + ")");
        h.succeed();
    }

    /** From R to the end: four movements by itself, the debt with the first, the wait with the last. */
    private static void grandPlayed(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        Mob husk = husk(h, 1000, 1000);
        husk.addEffect(effect(MobEffects.STRENGTH, 1200, 0));
        pick(p, "grand_symphony");
        within(() -> {
            tapR(p);
            h.assertTrue(GrandSymphony.isPlaying(p) && near(husk.getHealth(), 1000) && FateDebt.debt(p) == 0, "It begins, and the key is not needed for it");
            playOn(p, SpindleTuning.GRAND_MOVEMENTS[0]);
            h.assertTrue(husk.getHealth() < 1000 && FateDebt.debt(p) > 0 && waits(p, "grand_symphony") == 0, "The first movement, and it is owed for");
            h.assertTrue(SpindleThreads.count(p, husk) == SpindleTuning.GRAND_THREADS[0] && husk.hasEffect(MobEffects.STRENGTH), "The Gatherer led it");
            double owed = FateDebt.debt(p);
            Turning.set(p, Turning.Lady.JUDGE, 0);
            playOn(p, SpindleTuning.GRAND_MOVEMENTS[1] - SpindleTuning.GRAND_MOVEMENTS[0]);
            h.assertTrue(SpindleThreads.count(p, husk) == SpindleTuning.GRAND_THREADS[0] && !husk.hasEffect(MobEffects.STRENGTH), "The Judge leads the second: a blessing is cut, no thread");
            playOn(p, SpindleTuning.GRAND_MOVEMENTS[3] - SpindleTuning.GRAND_MOVEMENTS[1]);
            h.assertTrue(!GrandSymphony.isPlaying(p) && TestKit.near(FateDebt.debt(p), owed, .01), "Played to the end, owed for once");
        });
        h.assertTrue(waits(p, "grand_symphony") == SpindleTuning.GRAND_EVERY_SECONDS * 20L, "Now it waits");
        h.succeed();
    }

    /** Pressed again it ends: silently before the first movement, on a last chord after it. */
    private static void grandLastChord(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        Mob husk = husk(h, 1000, 1000);
        pick(p, "grand_symphony");
        within(() -> {
            tapR(p);
            tapR(p);
            h.assertTrue(!GrandSymphony.isPlaying(p) && near(husk.getHealth(), 1000) && waits(p, "grand_symphony") == 0, "Nothing was heard: nothing is spent");
            tapR(p);
            playOn(p, SpindleTuning.GRAND_MOVEMENTS[0]);
            float before = husk.getHealth();
            tapR(p);
            float lost = before - husk.getHealth();
            h.assertTrue(!GrandSymphony.isPlaying(p) && lost > 0 && lost < SpindleTuning.GRAND_DAMAGE[3] * .7f, "A last chord (" + lost + ")");
        });
        h.assertTrue(waits(p, "grand_symphony") > 0, "That was a piece");
        h.succeed();
    }

    /** Sealed, or silenced: the music stops. */
    private static void grandEnds(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        AtomicInteger done = new AtomicInteger();
        second(p);                                              // the spindle has seen that it is open
        h.assertTrue(GrandSymphony.play(p, h.getLevel(), done::incrementAndGet), "It plays");
        U.setMode(p.getMainHandItem(), SEALED);
        second(p);
        h.assertTrue(!GrandSymphony.isPlaying(p) && done.get() == 0, "Sealed: over");
        U.setMode(p.getMainHandItem(), UNSEALED);
        h.assertTrue(GrandSymphony.play(p, h.getLevel(), done::incrementAndGet), "It plays again");
        SpindleWords.silence(p, h.getLevel(), 100);
        playOn(p, 1);
        h.assertTrue(!GrandSymphony.isPlaying(p), "Silenced: broken off");
        h.assertTrue(!GrandSymphony.play(p, h.getLevel(), done::incrementAndGet), "And none begins");
        SpindleWords.forget(p);
        h.assertTrue(GrandSymphony.play(p, h.getLevel(), done::incrementAndGet), "Until they can speak");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        h.runAfterDelay(8, () -> {
            h.assertTrue(!GrandSymphony.isPlaying(p) && done.get() == 0, "Out of the hand: over");
            h.succeed();
        });
    }

    // =========================
    // New Fate
    // =========================

    private static List<String> rows(ServerPlayer p) {
        AbilityList list = AbilityList.openFor(p);
        return list == null || !list.id().equals(SpindleFutures.LIST) ? List.of() : list.rows().stream().map(AbilityList.Row::name).toList();
    }

    /** Three futures, the same three until one is taken. Closing costs nothing; taking one does. */
    private static void newFateList(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        pick(p, "new_fate");
        tapR(p);
        List<String> three = rows(p);
        h.assertTrue(three.size() == 3 && three.stream().distinct().count() == 3, "Three different futures (" + three + ")");
        AbilityList.handleChoice(p, SpindleFutures.LIST, List.of());
        h.assertTrue(!SpindleFutures.lives(p) && waits(p, "new_fate") == 0, "Closed: nothing happened");
        tapR(p);
        h.assertTrue(rows(p).equals(three), "The same three (" + rows(p) + ")");
        h.assertTrue(AbilityList.handleChoice(p, SpindleFutures.LIST, List.of(1)), "One is taken");
        h.assertTrue(SpindleFutures.lives(p) && EternalEdictBorrowed.livesNow(p).name().equals(three.get(1)), "And lived");
        h.assertTrue(waits(p, "new_fate") == SpindleTuning.NEW_FATE_EVERY_SECONDS * 20L, "Now it waits");
        h.assertTrue(SpindleFutures.lasts(p) == SpindleTuning.NEW_FATE_TICKS, "For 2 minutes");
        List<EternalEdictBorrowed.Future> next = EternalEdictBorrowed.futures(p);
        h.assertTrue(next.size() == 3 && next.stream().noneMatch(one -> one.name().equals(three.get(1))), "The next three are others, never the one that is lived");
        h.succeed();
    }

    /** It ends with the open eye, with the spindle, and by itself; its body goes with it. */
    private static void newFateEnds(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        float plain = p.getMaxHealth();
        Runnable nothing = () -> {};
        second(p);
        h.assertTrue(SpindleFutures.take(p, "giant", nothing) && p.getMaxHealth() > plain, "The Giant");
        U.setMode(p.getMainHandItem(), SEALED);
        second(p);
        h.assertTrue(!SpindleFutures.lives(p) && EternalEdictBorrowed.livesNow(p) == null && near(p.getMaxHealth(), plain), "Sealed: their own fate again");
        h.assertTrue(!SpindleFutures.take(p, "giant", nothing), "None is taken through a closed eye");
        U.setMode(p.getMainHandItem(), UNSEALED);
        second(p);
        SpindleFutures.take(p, "mountain", nothing);
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        second(p);
        h.assertTrue(EternalEdictBorrowed.livesNow(p) == null, "Put away: over");
        AtomicInteger over = new AtomicInteger();
        h.assertTrue(EternalEdictBorrowed.live(p, "no such future", 40, over::incrementAndGet) == null, "None that nobody knows");
        EternalEdictBorrowed.Lived lived = EternalEdictBorrowed.live(p, "mountain", 30, over::incrementAndGet);
        h.assertTrue(lived.goesOn() && over.get() == 0, "For a second and a half");
        h.runAfterDelay(45, () -> {
            h.assertTrue(!lived.goesOn() && over.get() == 1 && EternalEdictBorrowed.livesNow(p) == null, "Over by itself, told once (" + over.get() + ")");
            h.succeed();
        });
    }

    /** A fate from elsewhere (the Pathway's own) is not the spindle's to end. */
    private static void newFateNotOurs(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        second(p);
        SpindleFutures.take(p, "giant", () -> {});
        EternalEdictBorrowed.Lived other = EternalEdictBorrowed.live(p, "moon", 3600, null);
        h.assertTrue(!SpindleFutures.lives(p) && other.goesOn(), "A later one takes its place");
        U.setMode(p.getMainHandItem(), SEALED);
        second(p);
        SpindleFutures.end(p);
        h.assertTrue(other.goesOn() && "moon".equals(EternalEdictBorrowed.livesNow(p).id()), "Sealing the spindle leaves it alone");
        EternalEdictBorrowed.end(other);
        h.assertTrue(EternalEdictBorrowed.livesNow(p) == null, "Whoever gave it ends it");
        h.succeed();
    }

    // =========================
    // R
    // =========================

    /** The keyboard repeats a held R: one press casts once, and crouching meanwhile opens nothing. */
    private static void heldIsOnePress(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        pick(p, "grand_symphony");
        pressR(p);
        h.assertTrue(GrandSymphony.isPlaying(p), "It begins");
        for (int i = 0; i < 5; i++) pressR(p);
        h.assertTrue(GrandSymphony.isPlaying(p), "Held on, it does not end itself again");
        KeyHold.pressed(p);
        UniquenessItem.castFromKey(p.level(), p, true);
        h.assertTrue(AbilityList.openFor(p) == null, "Crouching while it is held opens no list");
        KeyHold.released(p);
        tapR(p);
        h.assertTrue(!GrandSymphony.isPlaying(p), "A new press ends it");
        KeyHold.pressed(p);
        UniquenessItem.castFromKey(p.level(), p, true);
        h.assertTrue(AbilityList.openFor(p) != null, "And a new sneak + R opens the list");
        AbilityList.handleChoice(p, AbilityList.openFor(p).id(), List.of());
        h.succeed();
    }

    /** Asleep in the bag it answers no R. */
    private static void dormant(GameTestHelper h) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, Hold.INVENTORY, UNSEALED, "spindle-music");
        Mob husk = husk(h, 100, 50);
        lookAt(p, husk);
        for (String id : List.of("fate_symphony", "words_of_fate", "fatebender", "grand_symphony", "new_fate")) {
            pick(p, id);
            tapR(p);
        }
        h.assertTrue(Performance.of(p) == null && !SpindleWords.silenced(p) && near(husk.getHealth(), 50) && AbilityList.openFor(p) == null, "Nothing of it goes off");
        h.assertTrue(!SpindleFutures.take(p, "giant", () -> {}), "Not even a list that was open before");
        h.succeed();
    }
}
