package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdict;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictJudgement.End;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictPast;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.DeedBans;
import net.lukario.circleofinevitability.combat.Deeds;
import net.lukario.circleofinevitability.combat.Executions;
import net.lukario.circleofinevitability.combat.FalseBody;
import net.lukario.circleofinevitability.combat.FateWeave;
import net.lukario.circleofinevitability.combat.NightSlept;
import net.lukario.circleofinevitability.combat.Performance;
import net.lukario.circleofinevitability.combat.SightLimit;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.KeyHold;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessKey;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquePower;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.SpindleSaves.Save;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.Turning.Lady;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityMenu;
import net.lukario.circleofinevitability.status.BentFate;
import net.lukario.circleofinevitability.status.FateThreads;
import net.lukario.circleofinevitability.status.MaxHealthDrain;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.SparingWither;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * The Fate Spindle's parts working together (part 10's broad tests): that everything is listed on the right side of the seal, who
 * pays what and what is free, the half of everything while it is only carried, what sealing ends and what it leaves, that nothing
 * goes on without it, the saves and The Last Edict, what a boss is spared, Fate collecting, torn hearts, a full round of the
 * Turning, a bearer of the Pathway, and that the numbers fit each other. Each part has its own tests; these check the seams.
 * Numbers are read from SpindleTuning. Run with -PonlyTests=fate_spindle_across.
 *
 * All tests share one world and the spindle reaches 24 blocks and more, so whatever looks round does it in here(...). A law keeps the
 * reach it was written with (law).
 */
public final class FateSpindleAcrossGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("fate_spindle_across_tuning_sane", () -> FateSpindleAcrossGameTests::tuningSane);
        FUNCTIONS.register("fate_spindle_across_bosses_sane", () -> FateSpindleAcrossGameTests::bossesSane);
        FUNCTIONS.register("fate_spindle_across_listed", () -> FateSpindleAcrossGameTests::listed);
        FUNCTIONS.register("fate_spindle_across_paid_sealed", () -> FateSpindleAcrossGameTests::paidSealed);
        FUNCTIONS.register("fate_spindle_across_paid_unsealed", () -> FateSpindleAcrossGameTests::paidUnsealed);
        FUNCTIONS.register("fate_spindle_across_free", () -> FateSpindleAcrossGameTests::free);
        FUNCTIONS.register("fate_spindle_across_own_pathway", () -> FateSpindleAcrossGameTests::ownPathway);
        FUNCTIONS.register("fate_spindle_across_dormant", () -> FateSpindleAcrossGameTests::dormant);
        FUNCTIONS.register("fate_spindle_across_dormant_ties", () -> FateSpindleAcrossGameTests::dormantTies);
        FUNCTIONS.register("fate_spindle_across_sealing", () -> FateSpindleAcrossGameTests::sealing);
        FUNCTIONS.register("fate_spindle_across_nothing_left", () -> FateSpindleAcrossGameTests::nothingLeft);
        FUNCTIONS.register("fate_spindle_across_saves", () -> FateSpindleAcrossGameTests::saves);
        FUNCTIONS.register("fate_spindle_across_away", () -> FateSpindleAcrossGameTests::away);
        FUNCTIONS.register("fate_spindle_across_fork_and_prices", () -> FateSpindleAcrossGameTests::forkAndPrices);
        FUNCTIONS.register("fate_spindle_across_bosses_live", () -> FateSpindleAcrossGameTests::bossesLive);
        FUNCTIONS.register("fate_spindle_across_boss_shares", () -> FateSpindleAcrossGameTests::bossShares);
        FUNCTIONS.register("fate_spindle_across_fate_collects", () -> FateSpindleAcrossGameTests::fateCollects);
        FUNCTIONS.register("fate_spindle_across_torn_hearts", () -> FateSpindleAcrossGameTests::tornHearts);
        FUNCTIONS.register("fate_spindle_across_full_round", () -> FateSpindleAcrossGameTests::fullRound);
        FUNCTIONS.register("fate_spindle_across_laws_and_women", () -> FateSpindleAcrossGameTests::lawsAndWomen);
        FUNCTIONS.register("fate_spindle_across_laws_together", () -> FateSpindleAcrossGameTests::lawsTogether);
        FUNCTIONS.register("fate_spindle_across_one_purse", () -> FateSpindleAcrossGameTests::onePurse);
        FUNCTIONS.register("fate_spindle_across_silence", () -> FateSpindleAcrossGameTests::silence);
        FUNCTIONS.register("fate_spindle_across_fights", () -> FateSpindleAcrossGameTests::fights);
    }
    private FateSpindleAcrossGameTests() {}

    private static final Uniqueness U = FateSpindle.UNIQUENESS;
    private static final int SEALED = FateSpindle.SEALED, UNSEALED = FateSpindle.UNSEALED;
    private static final double FULL = FateDebt.FULL, EPS = .02;

    /** Everything on R: what answers sealed and unsealed, and what needs the open eye. */
    private static final Set<String> BOTH_R = Set.of("fate_prying", "fate_symphony", "words_of_fate", "fatebender", "fate_weaving", "web_of_fate",
            "false_death", "set_the_anchor", "blade_of_fate");
    private static final Set<String> OPEN_R = Set.of("write_an_edict", "tangle", "scar_the_past", "the_fork", "grand_symphony", "new_fate", "the_last_edict");

    // =========================
    // Set-up
    // =========================

    /**
     * With everything that looks round made as small as this test's own cage. The numbers are back before anyone else reads them,
     * so what comes later (runAfterDelay) needs it again.
     */
    private static void here(Runnable test) {
        double river = SpindleTuning.RIVER_RADIUS, grand = SpindleTuning.GRAND_RADIUS, web = SpindleTuning.WEB_RANGE, tangle = SpindleTuning.TANGLE_NEAR,
                death = SpindleTuning.NEXT_DEATH_RANGE, prying = SpindleTuning.PRYING_RANGE, near = SpindleTuning.HUNTER_NEAR, far = SpindleTuning.HUNTER_FAR,
                reach = SpindleTuning.HUNTER_BOSS_REACH, law = SpindleTuning.EDICT_RANGE;
        SpindleTuning.RIVER_RADIUS = 1;                         // nobody stands in it: its threads would come between
        SpindleTuning.GRAND_RADIUS = 2.6;
        SpindleTuning.WEB_RANGE = SpindleTuning.TANGLE_NEAR = SpindleTuning.NEXT_DEATH_RANGE = SpindleTuning.PRYING_RANGE = 3.5;
        SpindleTuning.HUNTER_NEAR = 1;
        SpindleTuning.HUNTER_FAR = 1.3;
        SpindleTuning.HUNTER_BOSS_REACH = 2.4;
        SpindleTuning.EDICT_RANGE = 3;
        try {
            test.run();
        } finally {
            SpindleTuning.RIVER_RADIUS = river;
            SpindleTuning.GRAND_RADIUS = grand;
            SpindleTuning.WEB_RANGE = web;
            SpindleTuning.TANGLE_NEAR = tangle;
            SpindleTuning.NEXT_DEATH_RANGE = death;
            SpindleTuning.PRYING_RANGE = prying;
            SpindleTuning.HUNTER_NEAR = near;
            SpindleTuning.HUNTER_FAR = far;
            SpindleTuning.HUNTER_BOSS_REACH = reach;
            SpindleTuning.EDICT_RANGE = law;
        }
    }

    /** On a floor of stone, at full health and known to the spindle, as after a second of carrying it. What the test leaves running ends with it. */
    private static ServerPlayer bearer(GameTestHelper h, Hold hold, int mode) {
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 0, 0), new BlockPos(2, 0, 2)))
            if (!h.getBlockState(pos).is(Blocks.STONE)) TestKit.setBlock(h, pos.immutable(), Blocks.STONE.defaultBlockState());
        ServerPlayer p = UniquenessTestKit.bearer(h, U, hold, mode, "spindle-across");
        p.setHealth(p.getMaxHealth());
        FateSpindle.watch(p);
        h.addCleanup(ok -> {
            FateSpindle.end(p, FateSpindle.End.LOGOUT);
            SpindleWords.forget(p);
            SpindleLastEdict.forgetWait(p);
            EdictRules.forgetWait(p);
            FalseBody.endAll(p);
            FateThreads.drop(p);
            BentFate.end(p);
            KeyHold.released(p);
        });
        return p;
    }

    private static ServerPlayer bearer(GameTestHelper h, int mode) {
        return bearer(h, Hold.HAND, mode);
    }

    /** A plain foe without armour that stays what it is: what it is struck with is what it loses. Above 150 health it is a boss. */
    private static Mob foe(GameTestHelper h, double x, double z, float max) {
        Mob foe = TestKit.dummy(h, EntityTypes.PILLAGER, new BlockPos(1, 1, 1));
        BeyonderMobs.roll(foe);
        BeyonderMobs.clear(foe);
        for (InteractionHand hand : InteractionHand.values()) foe.setItemInHand(hand, ItemStack.EMPTY);
        TestKit.health(foe, max, max);
        Vec3 at = h.absoluteVec(new Vec3(x, 1, z));
        foe.setPos(at.x, at.y, at.z);
        foe.setNoGravity(true);
        foe.setOnGround(true);                                  // or a weave would see it leave it
        return foe;
    }

    private static boolean has(LivingEntity one, double health) {
        return TestKit.near(one.getHealth(), health, EPS);
    }

    private static void aim(ServerPlayer p, LivingEntity foe) {
        Spells.faceNow(p, foe.getBoundingBox().getCenter());
    }

    private static void bag(ServerPlayer p) {
        p.getInventory().setItem(20, p.getMainHandItem().copy());
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    private static double torn(ServerPlayer p) {
        return MaxHealthDrain.lasting(p, Backlash.TORN_HEARTS);
    }

    /** They die of a blow: the whole chain of saves is asked. */
    private static void kill(ServerPlayer p) {
        DeathSaves.endGrace(p);
        DeathSaves.noteBlow(p, p.getHealth(), 1000);
        p.setHealth(0);
        p.die(p.level().damageSources().generic());
    }

    /** One of its own seconds. */
    private static void second(ServerPlayer p) {
        here(() -> UniquenessTestKit.seconds(p, U, 1));
    }

    /** The Fork: mark, or go back. The pause between two presses is only there for a key that is held. */
    private static boolean fork(ServerPlayer p) {
        int least = SpindleTuning.FORK_LEAST_TICKS;
        SpindleTuning.FORK_LEAST_TICKS = 0;
        try {
            return SpindlePowers.castNow(p, "the_fork");
        } finally {
            SpindleTuning.FORK_LEAST_TICKS = least;
        }
    }

    /** A weave of the spindle's comes true at once: one about its own kill, and it is told of one. */
    private static FateWeave.Weave comesTrue(ServerPlayer p, LivingEntity foe, FateWeave.Then then, float strength, boolean sewn) {
        FateWeave.Weave weave = SpindleWeaves.weave(p, foe, FateWeave.when("kills"), then, strength, 200, sewn);
        FateWeave.tell(foe, "kills", null);
        return weave;
    }

    /** This is law from now on, however shortly after the last one, and whoever is here has heard it. */
    private static void law(GameTestHelper h, ServerPlayer p, Edict.Who who, String when, String then) {
        here(() -> {
            EdictRules.forgetWait(p);
            String why = Edicts.write(p, new Edict(who, when, then));
            h.assertTrue(why == null, "It is law: " + why);
        });
    }

    /** Long after whatever was before it does this, and the tick is over: the laws have answered. */
    private static void does(ServerPlayer p, LivingEntity who, String deed) {
        EdictRules.rest(p, SpindleTuning.EDICT_PAUSE_BOSS);
        Deeds.forget(who);                                      // it did the same a moment ago, and reels
        Deeds.tell(who, deed, null);
        here(() -> EdictRules.settle(p));
    }

    /** The piece they play goes on by so many ticks, now. */
    private static void playOn(ServerPlayer p, int ticks) {
        Performance piece = Performance.of(p);
        for (int i = 0; i < ticks && piece != null && Performance.of(p) == piece; i++) piece.tick();
    }

    /** What saved them, in order, until the test ends. */
    private static List<Save> saved(GameTestHelper h, ServerPlayer p) {
        List<Save> told = new ArrayList<>();
        SpindleSaves.SavedListener listener = (player, how, from) -> {
            if (player == p) told.add(how);
        };
        SpindleSaves.onSaved(listener);
        h.addCleanup(ok -> SpindleSaves.forget(listener));
        return told;
    }

    /** A Fated Hunter after them, if one may come and finds a place (a matter of luck). */
    private static boolean hunted(ServerPlayer p) {
        if (FatedHunter.mayCome(p.level().getDifficulty()))
            for (int i = 0; i < 5 && FatedHunter.of(p) == null; i++)
                here(() -> FatedHunter.comes(UniquenessTestKit.wielder(p, U), p.level().getGameTime(), p.getRandom()));
        return FatedHunter.of(p) != null;
    }

    // =========================
    // The numbers and the lines
    // =========================

    private static void tuningSane(GameTestHelper h) {
        float whole = 20, debt = (float) FULL;
        h.assertTrue(SpindleTuning.CARRIED_POWER > 0 && SpindleTuning.CARRIED_POWER < SpindleTuning.AWAKE_POWER && SpindleTuning.OWN_POWER > 1,
                "Carried it is weaker and not nothing, in its own hands stronger");

        // the prices: always possible for a whole bearer, and for one torn to the least that is left
        float dearest = Math.max(SpindleTuning.BACKLASH_WEAVE * SpindleTuning.FATE_PRICE_WEB, SpindleTuning.BACKLASH_SWAP) * SpindleTuning.BACKLASH_BOSS * (1 + SpindleTuning.BACKLASH_FAR_MORE);
        h.assertTrue(dearest < whole - SpindleTuning.BACKLASH_LEAVES, "Ten hearts pay for anything: " + dearest);
        for (float price : new float[]{SpindleTuning.BACKLASH_WEAVE, SpindleTuning.BACKLASH_SWAP, SpindleTuning.BACKLASH_WEB, SpindleTuning.TANGLE_PRICE, SpindleTuning.SCAR_PRICE})
            h.assertTrue(price > 0 && price < SpindleTuning.TORN_LEAVES - SpindleTuning.BACKLASH_LEAVES, "Whoever is torn to the end can still pay: " + price);

        // the debt: several powers to a full one, no single thing brings it to its end, and only strong blood keeps up with it
        float swap = SpindleTuning.DEBT_SWAP * SpindleTuning.DEBT_UNSEALED;
        h.assertTrue(debt / swap >= 4 && swap * SpindleTuning.COLLECTS_HURRIED < SpindleTuning.COLLECTS_AFTER_SECONDS / 2f, "No press takes the bearer from nothing to Fate's door: " + swap);
        h.assertTrue(SpindleTuning.KILL_PAYS_LEAST <= SpindleTuning.KILL_PAYS && SpindleTuning.KILL_PAYS <= SpindleTuning.KILL_PAYS_MOST && SpindleTuning.KILL_PAYS_WEAKER < SpindleTuning.KILL_PAYS_EQUAL
                && SpindleTuning.KILL_PAYS_MOST < SpindleTuning.KILL_PAYS_EQUAL && SpindleTuning.KILL_PAYS_EQUAL < SpindleTuning.KILL_PAYS_BOSS, "The stronger, the more it pays");
        h.assertTrue(SpindleTuning.KILL_PAYS_PLAIN_MINUTE >= SpindleTuning.KILL_PAYS_MOST && SpindleTuning.KILL_PAYS_PLAIN_MINUTE < 60f / SpindleTuning.FATE_COOLDOWN * SpindleTuning.DEBT_WEAVE / 2,
                "Plain ones never pay for a minute of weaving");
        h.assertTrue(SpindleTuning.COLLECTED_DEBT_LEFT < SpindleTuning.COLLECTS_FORGOTTEN && SpindleTuning.DEATH_LEAVES_DEBT < SpindleTuning.COLLECTS_FORGOTTEN && SpindleTuning.COLLECTS_FORGOTTEN < 1,
                "After Fate, or a death, there is a new clock");
        h.assertTrue(SpindleTuning.COLLECTED_SHARE < 1 && SpindleTuning.COLLECTED_LEAVES >= 1 && SpindleTuning.BACKLASH_LEAVES >= 1, "And neither price kills");
        h.assertTrue(SpindleTuning.HUNTER_LEAVES_UNDER < SpindleTuning.HUNTER_FROM && SpindleTuning.HUNTER_FROM * debt - SpindleTuning.HUNTER_PAYS < SpindleTuning.HUNTER_LEAVES_UNDER * debt,
                "Who kills the first hunter is rid of them for a while");
        h.assertTrue(SpindleTuning.HUNTER_STAYS_SECONDS <= SpindleTuning.HUNTER_LEAST_SECONDS && SpindleTuning.HUNTER_LEAST_SECONDS < SpindleTuning.HUNTER_MOST_SECONDS, "One at a time");
        h.assertTrue(SpindleTuning.BLIND_SECONDS < SpindleTuning.BLIND_LEAST_SECONDS / 2 && SpindleTuning.EYELESS_SEES < SpindleTuning.EYELESS_OUTLINES, "They see more than not");

        // time: what is woven comes before it runs out, what the open eye began is over before it can close
        h.assertTrue(SpindleTuning.FATE_SOONEST > 0 && SpindleTuning.FATE_SOONEST < SpindleTuning.FATE_LATEST && SpindleTuning.FATE_LATEST < SpindleTuning.FATE_TICKS, "A fate has time to come");
        int calm = SpindleTuning.SEAL_CALM_SECONDS * 20;
        h.assertTrue(SpindleTuning.SEWN_TICKS <= calm && SpindleTuning.TANGLE_TICKS <= calm && SpindleTuning.NEXT_DEATH_TICKS <= calm, "Out of a fight that long, nothing sewn or tied is left");
        h.assertTrue(SpindleTuning.ROUNDS_KEPT_SECONDS >= SpindleTuning.SEAL_CALM_SECONDS, "Nor do the rounds end sooner");
        int[] phrases = SpindleTuning.SYMPHONY_PHRASES, movements = SpindleTuning.GRAND_MOVEMENTS;
        h.assertTrue(rises(phrases) && phrases[phrases.length - 1] < SpindleTuning.SYMPHONY_TICKS && rises(movements), "The music goes forward");
        for (int length : new int[]{SpindleTuning.GRAND_DAMAGE.length, SpindleTuning.GRAND_FATES.length, SpindleTuning.GRAND_THREADS.length, SpindleTuning.GRAND_HEALS.length, SpindleTuning.GRAND_WEAVES.length})
            h.assertTrue(length == movements.length, "Each movement has all of its numbers");
        h.assertTrue(movements[movements.length - 1] < SpindleTuning.GRAND_EVERY_SECONDS * 20 && SpindleTuning.WORDS_HOLD < SpindleTuning.WORDS_SILENCE, "And ends before the next; the silence outlasts the word");

        // threads and the three women
        h.assertTrue(SpindleTuning.LAST_EDICT_THREADS <= SpindleThreads.CAP_UNSEALED && SpindleTuning.LAST_EDICT_THREADS > SpindleThreads.capOf(1, false, false), "The Last Edict can be spoken, and takes work");
        h.assertTrue(SpindleTuning.SEW_CHANCE < SpindleTuning.SEW_CHANCE_MOST && SpindleTuning.SEW_CHANCE_MOST < 1, "No blow sews for sure");
        h.assertTrue(SpindleTuning.JUDGE_WORK * SpindleTuning.JUDGE_BOSS_SHARE < 1, "The Judge's work can be done on one boss");
        h.assertTrue(SpindleTuning.HAND_PAST_ARMOUR <= 1 && SpindleTuning.ENDS_BELOW * (1 + SpindleTuning.ROUND_STRONGER * SpindleTuning.ROUNDS_MOST) < .25f, "Even after five rounds she ends only the dying");
        h.assertTrue(SpindleTuning.RIVER_GATHER_LEAST > 0 && SpindleTuning.RIVER_GATHER_LEAST <= SpindleTuning.RIVER_GATHER_TICKS, "The river keeps its pace");

        // the Edicts
        h.assertTrue(SpindleTuning.EDICT_WAIT * (SpindleTuning.EDICT_MOST - 1) < SpindleTuning.EDICT_LASTS && SpindleTuning.EDICT_MOST <= SpindleAround.SLOTS, "All the laws can stand at once, and hang in the air");
        h.assertTrue(SpindleTuning.EDICT_HEARD <= SpindleTuning.EDICT_RANGE && SpindleTuning.EDICT_PAUSE <= SpindleTuning.EDICT_PAUSE_BOSS && SpindleTuning.EDICT_REELS < SpindleTuning.EDICT_PAUSE, "They reach whom they bind, and give them time to breathe");
        h.assertTrue(SpindleTuning.EDICT_EVERYONE > 1 && SpindleTuning.EDICT_OWN_SHARE < 1 && SpindleTuning.EDICT_OWN_PRICE * SpindleTuning.EDICT_BREACHES < .5f, "A law for everyone is stronger, and its writer lives to see it undone");
        h.assertTrue(SpindleTuning.EDICT_HEAL * SpindleTuning.OWN_POWER * 20 / SpindleTuning.EDICT_HEAL_EVERY <= 5, "No law heals more than a few hearts a second, in anybody's hands");

        // staying alive
        h.assertTrue(SpindleTuning.FORK_SECONDS * SpindleTuning.OWN_POWER < SpindleTuning.FORK_EVERY_SECONDS, "There is not always a fork to take");
        h.assertTrue(SpindleTuning.FORK_EVERY_SECONDS < SpindleTuning.FORK_DEATH_EVERY_SECONDS && SpindleTuning.PREPARED_DEATH_EVERY_SECONDS < SpindleTuning.ETERNAL_LIFE_EVERY_SECONDS, "The last save is the rarest");
        for (float health : new float[]{SpindleTuning.PREPARED_DEATH_HEALTH, SpindleTuning.ETERNAL_LIFE_HEALTH})
            h.assertTrue(health * SpindleTuning.CARRIED_POWER > 0 && health * SpindleTuning.OWN_POWER <= 1, "They stand up with some of their health: " + health);
        h.assertTrue(SpindleTuning.FALSE_DEATH_SECONDS * SpindleTuning.OWN_POWER < SpindleTuning.FALSE_DEATH_EVERY_SECONDS, "Nobody is dead all the time");
        h.succeed();
    }

    private static boolean rises(int[] ticks) {
        for (int i = 1; i < ticks.length; i++) if (ticks[i] <= ticks[i - 1]) return false;
        return ticks.length > 0 && ticks[0] > 0;
    }

    /** What of a boss all of it takes, one after another. */
    private static void bossesSane(GameTestHelper h) {
        float each = Math.max(SpindleTuning.BENDER_GREAT_SHARE, Math.max(SpindleTuning.BLADE_BOSS_SHARE, Math.max(SpindleTuning.STROKE_BOSS_SHARE, Math.max(SpindleTuning.SCAR_BOSS, SpindleTuning.NEXT_DEATH_BOSS))));
        h.assertTrue(each <= .15f && SpindleTuning.LAST_EDICT_BOSS_SHARE <= 1 / 3f, "Seven presses at least, or three Last Edicts of ten minutes: " + each);
        h.assertTrue(SpindleTuning.SEWN_BOSS_SHARE < SpindleTuning.FATE_BOSS_SHARE && SpindleTuning.FATE_BOSS_SHARE < SpindleTuning.BLADE_BOSS_SHARE, "What is free takes less than what is paid, and that less than the Blade");
        h.assertTrue(SpindleTuning.STROKE_BOSS_AGAIN < SpindleTuning.STROKE_BOSS_SHARE && SpindleTuning.ENDS_BOSS_BELOW < SpindleTuning.ENDS_BELOW, "A boss is judged more gently");
        float once = SpindleTuning.SYMPHONY_BOSS_SHARE + SpindleTuning.FATE_BOSS_SHARE + SpindleTuning.BLADE_BOSS_SHARE + SpindleTuning.SCAR_BOSS + SpindleTuning.BENDER_GREAT_SHARE
                + SpindleTuning.NEXT_DEATH_BOSS + SpindleTuning.STROKE_BOSS_SHARE;
        h.assertTrue(once < 1 - SpindleTuning.ENDS_BOSS_BELOW, "Everything there is, once, does not end one: " + once);
        // what comes again and again: a fate every 5 s, the Blade every 25, a Symphony every 15
        float minute = 60f / SpindleTuning.FATE_COOLDOWN * SpindleTuning.FATE_BOSS_SHARE + 60f / SpindleTuning.BLADE_EVERY_SECONDS * SpindleTuning.BLADE_BOSS_SHARE
                + 60f / SpindleTuning.SYMPHONY_EVERY_SECONDS * SpindleTuning.SYMPHONY_BOSS_SHARE;
        h.assertTrue(minute < 2, "Half a minute for a boss without end, at the least: " + minute + " of its health a minute");
        h.assertTrue(SpindleTuning.WEB_SHARE < SpindleTuning.WEB_SHARE_UNSEALED && SpindleTuning.WEB_SHARE_UNSEALED * SpindleTuning.WEAVE_GAP_MOST < 1, "The others in a web never suffer more than the struck one");
        h.assertTrue(SpindleTuning.EDICT_BAN_TICKS / 2 * SpindleTuning.OWN_POWER < SpindleTuning.EDICT_HOLDS_BOSS_EVERY * .7f, "No law holds a boss for good, in anybody's hands");
        h.assertTrue(SpindleTuning.EDICT_BOSS < 1 && SpindleTuning.WEB_BOSS < 1 && SpindleTuning.TANGLE_BOSS < 1 && SpindleTuning.RIVER_DRIFT_BOSS < SpindleTuning.RIVER_DRIFT, "And a boss suffers less");
        h.succeed();
    }

    /** Every power and price of the plan is on the spindle, each with a line of its own, on the right side of the seal. */
    private static void listed(GameTestHelper h) {
        Set<String> both = new HashSet<>(), open = new HashSet<>();
        for (UniquePower power : U.powers()) {
            String id = power.id().substring(FateSpindle.ID.length() + 1);
            (U.powerMode(power) < 0 ? both : open).add(id);
            h.assertTrue(U.powerMode(power) < 0 || U.powerMode(power) == UNSEALED, "Nothing works sealed alone: " + id);
            h.assertTrue(power.description().length() > 40, "It says what it does: " + id);
        }
        h.assertTrue(both.equals(BOTH_R), "On R, sealed and unsealed: " + both);
        h.assertTrue(open.equals(OPEN_R), "On R, unsealed: " + open);

        List<String> boons = U.boons().stream().<String>map(one -> one.describe().getString()).toList();
        List<String> prices = U.drawbacks().stream().<String>map(one -> one.describe().getString()).toList();
        List<Integer> boonsFrom = U.boons().stream().map(one -> one.minLevel()).toList(), pricesFrom = U.drawbacks().stream().map(one -> one.minLevel()).toList();
        for (String name : List.of("The Fate Spindle", "Fate Sensation", "Danger Premonition", "Eternal Life"))
            h.assertTrue(from(boons, boonsFrom, name) == SEALED, "Sealed: " + name);
        for (String name : List.of("Read Ahead", "Fated Meeting", "The Turning", "The Gatherer", "The Weaver", "The Judge", "Prepared Death"))
            h.assertTrue(from(boons, boonsFrom, name) == UNSEALED, "Unsealed only: " + name);
        for (String name : List.of("Fate Debt", "Fate's Backlash", "Dreamless", "Blind Musician", "Unsealed, the eye"))
            h.assertTrue(from(prices, pricesFrom, name) == SEALED, "A price, sealed too: " + name);
        for (String name : List.of("The law binds its writer", "Torn threads", "Eyeless", "Fate notices"))
            h.assertTrue(from(prices, pricesFrom, name) == UNSEALED, "A price of the open eye: " + name);
        List<String> all = new ArrayList<>(boons);
        all.addAll(prices);
        Set<String> names = new HashSet<>();
        for (String line : all) {
            h.assertTrue(line.length() > 40 && !line.toLowerCase().contains("stub"), "It says what it does: " + line);
            h.assertTrue(names.add(line), "Told once: " + line);
        }
        h.succeed();
    }

    /** From which mode on the one whose line begins so works; -1: there is not exactly one. */
    private static int from(List<String> lines, List<Integer> levels, String name) {
        List<Integer> at = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) if (lines.get(i).startsWith(name)) at.add(levels.get(i));
        return at.size() == 1 ? at.getFirst() : -1;
    }

    // =========================
    // Who pays, and how much (parts 3, 7 and 10)
    // =========================

    /** Whole again, owing nothing, and then: exactly this much health, debt and torn max health for it. */
    private static void costs(GameTestHelper h, ServerPlayer p, String what, double health, double debt, double torn, Runnable power) {
        MaxHealthDrain.clear(p, Backlash.TORN_HEARTS);
        p.removeAllEffects();
        p.setHealth(p.getMaxHealth());
        FateDebt.set(p, 0);
        float before = p.getHealth();
        here(power);
        h.assertTrue(TestKit.near(before - p.getHealth(), health, EPS), what + " costs " + health + " health, got " + (before - p.getHealth()));
        h.assertTrue(TestKit.near(FateDebt.debt(p), debt, EPS), what + " is owed " + debt + ", got " + FateDebt.debt(p));
        h.assertTrue(TestKit.near(torn(p), torn, EPS), what + " tears " + torn + ", got " + torn(p));
        h.assertTrue(p.hasEffect(MobEffects.WITHER) == health > 0 && SparingWither.isOn(p) == health > 0, what + ": it withers, if it cost anything");
    }

    /** Picks this row of the list that a power has opened. */
    private static void picks(GameTestHelper h, ServerPlayer p, String list, int row) {
        h.assertTrue(AbilityList.openFor(p) != null && AbilityList.openFor(p).id().equals(list), "Its list is open: " + list);
        AbilityList.handleChoice(p, list, List.of(row));
    }

    private static void paidSealed(GameTestHelper h) {
        ServerPlayer p = bearer(h, SEALED);
        ServerLevel sl = p.level();
        Mob foe = foe(h, 1.5, 2.5, 140), other = foe(h, .5, 2.5, 140);
        aim(p, foe);
        costs(h, p, "Fate Weaving", SpindleTuning.BACKLASH_WEAVE, SpindleTuning.DEBT_WEAVE, 0, () -> {
            FateWeaving.open(p, sl, () -> {});
            picks(h, p, FateWeaving.LIST, 0);
        });
        costs(h, p, "Web of Fate", SpindleTuning.BACKLASH_WEB, SpindleTuning.DEBT_WEB, 0, () -> h.assertTrue(SpindlePowers.castNow(p, "web_of_fate"), "Laid"));
        costs(h, p, "Fate Weaving, for one of the web", SpindleTuning.BACKLASH_WEAVE, SpindleTuning.DEBT_WEAVE, 0,
                () -> h.assertTrue(FateWeaving.weave(p, foe, FateWeaving.LIGHTNING, 100) && FateWeave.count(other) == 0, "Sealed, into that one alone"));
        foe.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 400, 0));         // whole as they both are, there is something to swap
        costs(h, p, "Fatebender", SpindleTuning.BACKLASH_SWAP, SpindleTuning.DEBT_SWAP, 0, () -> h.assertTrue(SpindlePowers.castNow(p, "fatebender"), "Swapped"));
        other.discard();
        WebOfFate.end(p);
        Mob boss = foe(h, .5, 2.5, 400);
        costs(h, p, "A boss's fate", SpindleTuning.BACKLASH_WEAVE * SpindleTuning.BACKLASH_BOSS, SpindleTuning.DEBT_WEAVE, 0,
                () -> h.assertTrue(FateWeaving.weave(p, boss, FateWeaving.SKY, 100), "Woven"));
        h.succeed();
    }

    /** Twice the debt, and a torn thread for each time the Backlash is paid. */
    private static void paidUnsealed(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        ServerLevel sl = p.level();
        float twice = SpindleTuning.DEBT_UNSEALED, tears = SpindleTuning.TORN_PER_PRICE;
        Mob foe = foe(h, 1.5, 2.5, 140), other = foe(h, .5, 2.5, 140);
        aim(p, foe);
        costs(h, p, "Fate Weaving", SpindleTuning.BACKLASH_WEAVE, SpindleTuning.DEBT_WEAVE * twice, tears, () -> {
            FateWeaving.open(p, sl, () -> {});
            picks(h, p, FateWeaving.LIST, 0);
        });
        costs(h, p, "Web of Fate", SpindleTuning.BACKLASH_WEB, SpindleTuning.DEBT_WEB * twice, tears, () -> h.assertTrue(SpindlePowers.castNow(p, "web_of_fate"), "Laid"));
        costs(h, p, "A fate for the whole web", SpindleTuning.BACKLASH_WEAVE * SpindleTuning.FATE_PRICE_WEB, SpindleTuning.DEBT_WEAVE * SpindleTuning.FATE_PRICE_WEB * twice, tears,
                () -> h.assertTrue(FateWeaving.weave(p, foe, FateWeaving.LIGHTNING, 100) && FateWeave.count(other) == 1, "Into both, paid once"));
        costs(h, p, "Tangle", SpindleTuning.TANGLE_PRICE, SpindleTuning.TANGLE_DEBT * twice, tears, () -> {
            Tangle.open(p, sl, () -> {});
            picks(h, p, Tangle.LIST, 0);
        });
        costs(h, p, "Scar the Past", SpindleTuning.SCAR_PRICE, SpindleTuning.SCAR_DEBT * twice, tears, () -> h.assertTrue(SpindlePowers.castNow(p, "scar_the_past"), "Scarred"));
        foe.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 400, 0));
        costs(h, p, "Fatebender", SpindleTuning.BACKLASH_SWAP, SpindleTuning.DEBT_SWAP * twice, tears, () -> h.assertTrue(SpindlePowers.castNow(p, "fatebender"), "Swapped"));
        costs(h, p, "An Edict", 0, SpindleTuning.DEBT_LAW * twice, 0, () -> law(h, p, Edict.Who.ENEMIES, Deeds.JUMPS, "slowed"));
        costs(h, p, "The Grand Symphony", 0, SpindleTuning.DEBT_SYMPHONY * twice, 0, () -> {
            h.assertTrue(GrandSymphony.play(p, sl, () -> {}), "It plays");
            playOn(p, SpindleTuning.GRAND_MOVEMENTS[1]);
        });
        GrandSymphony.stop(p);
        h.succeed();
    }

    /** What the plan calls free, and what the women give, costs nothing at all. */
    private static void free(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        ServerLevel sl = p.level();
        Mob foe = foe(h, 1.5, 2.5, 1000);
        aim(p, foe);
        costs(h, p, "Fate Prying", 0, 0, 0, () -> h.assertTrue(SpindlePowers.castNow(p, "fate_prying") && SpindleThreads.count(p, foe) == 1, "It sees"));
        costs(h, p, "Set the Anchor", 0, 0, 0, () -> h.assertTrue(SpindlePowers.castNow(p, "set_the_anchor"), "Set"));
        costs(h, p, "Fate Symphony", 0, 0, 0, () -> {
            h.assertTrue(FateSymphony.play(p, foe, sl, () -> {}), "It plays");
            playOn(p, SpindleTuning.SYMPHONY_TICKS);
        });
        costs(h, p, "Blade of Fate", 0, 0, 0, () -> {
            float before = foe.getHealth();
            h.assertTrue(SpindlePowers.castNow(p, "blade_of_fate"), "It is raised");
            SpindleBlade.cutThrough(p, foe);
            h.assertTrue(foe.getHealth() < before, "It cuts");
        });
        costs(h, p, "The Fork", 0, 0, 0, () -> h.assertTrue(fork(p) && fork(p), "There and back"));
        costs(h, p, "New Fate", 0, 0, 0, () -> h.assertTrue(SpindleFutures.take(p, "mountain", () -> {}), "Lived"));
        SpindleFutures.end(p);
        costs(h, p, "A stitch", 0, 0, 0, () -> h.assertTrue(WeaverStitches.sew(p, foe), "Sewn"));
        costs(h, p, "The Judge's stroke", 0, 0, 0, () -> h.assertTrue(SpindleBlade.judge(p, foe), "It fell"));
        costs(h, p, "The Last Edict", 0, 0, 0, () -> {
            FateThreads.gather(p, foe, SpindleTuning.LAST_EDICT_THREADS);
            namesTheEndOf(h, p, End.SLEEP);
        });
        SpindleLastEdict.VOICE.takeBack(p, null);
        costs(h, p, "False Death", 0, 0, 0, () -> h.assertTrue(SpindlePowers.castNow(p, "false_death"), "They drop dead"));
        costs(h, p, "Words of Fate", 0, 0, 0, () -> h.assertTrue(SpindlePowers.castNow(p, "words_of_fate"), "Spoken"));
        h.succeed();
    }

    /** The Last Edict through its two lists: the first one they hold enough threads of, and this end for it. */
    private static void namesTheEndOf(GameTestHelper h, ServerPlayer p, End end) {
        SpindleLastEdict.open(p, h.getLevel(), () -> {});
        AbilityList list = AbilityList.openFor(p);
        h.assertTrue(list != null && AbilityList.handleChoice(p, list.id(), List.of(0)), "Somebody is held");
        AbilityMenu.handleChoice(p, "fate_spindle_last_edict_end", end.ordinal());
        h.assertTrue(SpindleLastEdict.VOICE.isSpoken(p), "The end is named");
    }

    /** One of the Eternal Edict Pathway: half again as strong, and no price is any heavier. Nor do they hold more threads. */
    private static void ownPathway(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED), own = bearer(h, UNSEALED);
        SoulCore.setPathway(own, EternalEdict.PATHWAY);
        SoulCore.setSequence(own, 9);
        h.addCleanup(ok -> SoulCore.setPathway(own, "none"));
        float more = SpindleTuning.OWN_POWER;
        Mob foe = foe(h, 1.5, 2.5, 140), other = foe(h, .5, 2.5, 140);
        h.assertTrue(TestKit.near(FateSpindle.power(own), more) && FateSpindle.power(p) == 1, "The spindle's power: " + FateSpindle.power(own));
        FateWeave.Weave theirs = SpindleWeaves.lay(own, foe, "kills", "sky"), plain = SpindleWeaves.lay(p, foe, "kills", "sky");
        h.assertTrue(theirs != null && plain != null, "Both sew");
        h.assertTrue(TestKit.near(theirs.strength() / SpindleWeaves.gap(own, foe), more * plain.strength() / SpindleWeaves.gap(p, foe), EPS), "Half again as strong: " + theirs.strength() + ", " + plain.strength());
        h.assertTrue(TestKit.near(Turning.gift(own), more * Turning.gift(p)) && SpindleWords.holds(own, foe) > SpindleWords.holds(p, foe), "So are the women's gifts and the words");
        for (ServerPlayer one : List.of(p, own)) {
            costs(h, one, "A fate", SpindleTuning.BACKLASH_WEAVE, SpindleTuning.DEBT_WEAVE * SpindleTuning.DEBT_UNSEALED, SpindleTuning.TORN_PER_PRICE,
                    () -> h.assertTrue(FateWeaving.weave(one, foe, FateWeaving.SKY, 100), "Woven"));
            here(() -> FateThreads.gather(one, other, 100));
            h.assertTrue(FateThreads.count(one, other) == SpindleThreads.CAP_UNSEALED, "Nine threads, whoever holds them: " + FateThreads.count(one, other));
        }
        bag(own);
        h.assertTrue(TestKit.near(FateSpindle.power(own), more * SpindleTuning.CARRIED_POWER), "In the bag half of that");
        own.setHealth(own.getMaxHealth());
        h.assertTrue(TestKit.near(Backlash.take(own, 4, Backlash.Kind.HEALTH), 4 * SpindleTuning.CARRIED_POWER), "And half the plain price");
        h.succeed();
    }

    // =========================
    // Dormant (all parts)
    // =========================

    /** In the bag, unsealed: half of everything, and nothing on R. */
    private static void dormant(GameTestHelper h) {
        ServerPlayer held = bearer(h, UNSEALED), bag = bearer(h, Hold.INVENTORY, UNSEALED), shut = bearer(h, Hold.INVENTORY, SEALED);
        float half = SpindleTuning.CARRIED_POWER;
        Mob foe = foe(h, 1.5, 2.5, 140);
        h.assertTrue(!FateSpindle.awake(bag) && FateSpindle.unsealed(bag) && FateSpindle.power(bag) == half, "In the bag with its eye open");
        h.assertTrue(UniquenessKey.candidates(bag).isEmpty() && !UniquenessKey.candidates(held).isEmpty(), "R does not find it there");
        h.assertTrue(SpindleThreads.cap(held) == SpindleThreads.CAP_UNSEALED && SpindleThreads.cap(bag) == (SpindleThreads.CAP_UNSEALED + 1) / 2 && SpindleThreads.cap(shut) == (SpindleThreads.CAP_SEALED + 1) / 2,
                "Half the threads: " + SpindleThreads.cap(bag) + ", " + SpindleThreads.cap(shut));
        FateWeave.Weave whole = SpindleWeaves.lay(held, foe, "kills", "sky"), weak = SpindleWeaves.lay(bag, foe, "kills", "sky");
        h.assertTrue(whole != null && weak != null && TestKit.near(weak.strength(), whole.strength() * half), "A weave");
        h.assertTrue(TestKit.near(Turning.gift(bag), Turning.gift(held) * half) && GathererRiver.gathersEvery(bag) == Math.round(GathererRiver.gathersEvery(held) / half)
                && TestKit.near(WeaverStitches.chance(bag, foe), WeaverStitches.chance(held, foe) * half), "The three women");
        h.assertTrue(TestKit.near(SpindleMusic.strength(bag, foe), SpindleMusic.strength(held, foe) * half), "Music");
        here(() -> Turning.set(bag, Lady.JUDGE, 0));
        h.assertTrue(!SpindleBlade.inHand(bag), "No blade in a hand that does not hold it");
        FateDebt.add(bag, 10);
        h.assertTrue(TestKit.near(FateDebt.debt(bag), 10 * SpindleTuning.DEBT_UNSEALED * half), "Half the debt: " + FateDebt.debt(bag));
        h.assertTrue(TestKit.near(Backlash.take(bag, 4, Backlash.Kind.WEAVE), 4 * half) && TestKit.near(torn(bag), SpindleTuning.TORN_PER_PRICE * half), "Half the price");
        MaxHealthDrain.clear(bag, Backlash.TORN_HEARTS);
        List<Save> told = saved(h, bag);
        kill(bag);
        h.assertTrue(told.equals(List.of(Save.PREPARED_DEATH)) && has(bag, bag.getMaxHealth() * SpindleTuning.PREPARED_DEATH_HEALTH * half), "It saves them all the same, with half as much: " + told + ", " + bag.getHealth());
        h.succeed();
    }

    /** A web and a scar are laid in full, and do half as much from the moment the spindle leaves the hand. */
    private static void dormantTies(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        Mob one = foe(h, .5, 2.5, 100), two = foe(h, 1.5, 2.5, 100), scarred = foe(h, 2.5, 2.5, 100);
        WebOfFate.lay(p, p.level(), List.of(one, two));
        h.assertTrue(ScarThePast.scar(p, p.level(), scarred), "Scarred");
        Spells.faceNow(scarred, scarred.getEyePosition().add(scarred.position().subtract(p.position())));       // its back to them
        scarred.setHealth(70);
        Spells.strike(p, one, 10);
        Spells.strike(p, scarred, 10);
        float share = SpindleTuning.WEB_SHARE_UNSEALED * 10, behind = SpindleTuning.SCAR_BEHIND * 10;
        h.assertTrue(has(two, 100 - share) && has(scarred, 60 - behind), "In the hand, all of it: " + two.getHealth() + ", " + scarred.getHealth());
        bag(p);
        two.setHealth(100);
        scarred.setHealth(70);
        Spells.strike(p, one, 10);
        Spells.strike(p, scarred, 10);
        float half = SpindleTuning.CARRIED_POWER;
        h.assertTrue(has(two, 100 - share * half) && has(scarred, 60 - behind * half), "In the bag, half: " + two.getHealth() + ", " + scarred.getHealth());
        h.succeed();
    }

    // =========================
    // When it ends (all parts)
    // =========================

    /** One of everything that goes on by itself, with the Weaver in front. */
    private static void begins(GameTestHelper h, ServerPlayer p, Mob one, Mob two, Mob three) {
        ServerLevel sl = p.level();
        here(() -> {
            Turning.set(p, Lady.WEAVER, 2);
            FateThreads.gather(p, one, SpindleThreads.CAP_UNSEALED);
            WebOfFate.lay(p, sl, List.of(one, two, three));
            h.assertTrue(FateWeaving.weave(p, two, FateWeaving.SKY, 100), "Woven into all of the web");
            h.assertTrue(WeaverStitches.sew(p, one), "Sewn");
            h.assertTrue(SpindlePrying.cast(p, sl), "Prying");
            Tangle.tie(p, one, two);
            Tangle.tieToDeath(p, three);
            h.assertTrue(ScarThePast.scar(p, sl, three), "Scarred");
            law(h, p, Edict.Who.ENEMIES, Deeds.JUMPS, "slowed");
            h.assertTrue(SpindleFutures.take(p, "mountain", () -> {}), "Another future");
            h.assertTrue(fork(p), "Marked");
            h.assertTrue(SpindleLastEdict.VOICE.speak(p, two, End.SLEEP), "An end is named");
            h.assertTrue(GrandSymphony.play(p, sl, () -> {}), "Music");
            h.assertTrue(SpindlePowers.castNow(p, "false_death"), "And they lie dead");
        });
    }

    /** What of the open eye is at work for them now. */
    private static List<String> openEye(ServerPlayer p, Mob one, Mob three) {
        List<String> now = new ArrayList<>();
        if (Tangle.isTied(p)) now.add("a tangle");
        if (Tangle.tiedToDeath(p) != null) now.add("the next death");
        if (EternalEdictPast.isScarred(three)) now.add("a scar");
        if (!Edicts.standing(p).isEmpty()) now.add("a law");
        if (SpindleFutures.lives(p)) now.add("another future");
        if (TheFork.isMarked(p)) now.add("a mark");
        if (SpindleLastEdict.VOICE.isSpoken(p)) now.add("the Last Edict");
        if (GrandSymphony.isPlaying(p)) now.add("the Grand Symphony");
        if (!WeaverStitches.in(p, one).isEmpty()) now.add("a stitch");
        if (SightLimit.isOn(p, Eyeless.LIMIT)) now.add("Eyeless");
        return now;
    }

    /** What works sealed too. */
    private static List<String> closedEye(ServerPlayer p) {
        List<String> now = new ArrayList<>();
        if (!WebOfFate.members(p).isEmpty()) now.add("a web");
        if (!SpindleWeaves.of(p).isEmpty()) now.add("a weave");
        if (!SpindleThreads.held(p).isEmpty()) now.add("threads");
        if (SpindlePrying.isPrying(p)) now.add("Prying");
        if (!FalseBody.of(p).isEmpty()) now.add("a false body");
        return now;
    }

    /** Sealed in the middle of everything: the open eye's half is over, the other goes on, and what was paid stays paid. */
    private static void sealing(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        Mob one = foe(h, .5, 2.5, 100), two = foe(h, 1.5, 2.5, 100), three = foe(h, 2.5, 2.5, 100);
        begins(h, p, one, two, three);
        boolean hunted = hunted(p);
        double owed = FateDebt.debt(p), torn = torn(p);
        h.assertTrue(openEye(p, one, three).size() == 10 && closedEye(p).size() == 5, "All of it at work: " + openEye(p, one, three) + ", " + closedEye(p));
        h.assertTrue(Turning.round(p) == 2 && owed > 0 && torn > 0, "And paid for");

        U.setMode(p.getMainHandItem(), SEALED);
        FateSpindle.watch(p);
        h.assertTrue(openEye(p, one, three).isEmpty(), "Sealed, and this goes on: " + openEye(p, one, three));
        h.assertTrue(Turning.leads(p) == null && !GathererRiver.runs(p) && !SpindleBlade.inHand(p) && FatedHunter.of(p) == null, "The women are gone, and " + (hunted ? "the hunter" : "no hunter came"));
        h.assertTrue(closedEye(p).size() == 5 && WebOfFate.members(p).size() == 3 && SpindleWeaves.of(p).size() == 3, "The sealed half goes on: " + closedEye(p));
        h.assertTrue(FateThreads.count(p, one) == SpindleThreads.CAP_SEALED, "It holds fewer threads: " + FateThreads.count(p, one));
        h.assertTrue(FateDebt.debt(p) == owed && torn(p) == torn, "What is owed and torn stays");
        FateDebt.add(p, 1);
        h.assertTrue(TestKit.near(FateDebt.debt(p), owed + 1), "From now on at the plain price");

        U.setMode(p.getMainHandItem(), UNSEALED);
        FateSpindle.watch(p);
        h.assertTrue(openEye(p, one, three).isEmpty() && Turning.leads(p, Lady.GATHERER) && Turning.round(p) == 0, "Opened again nothing of it is back, and the Gatherer begins anew");
        h.succeed();
    }

    /** Dead, gone, or without it: nothing goes on. */
    private static void nothingLeft(GameTestHelper h) {
        for (FateSpindle.End why : List.of(FateSpindle.End.DEATH, FateSpindle.End.LOGOUT, FateSpindle.End.DIMENSION, FateSpindle.End.PUT_AWAY)) {
            ServerPlayer p = bearer(h, UNSEALED);
            Mob one = foe(h, .5, 2.5, 100), two = foe(h, 1.5, 2.5, 100), three = foe(h, 2.5, 2.5, 100);
            begins(h, p, one, two, three);
            hunted(p);
            h.assertTrue(openEye(p, one, three).size() + closedEye(p).size() == 15, "All of it at work: " + openEye(p, one, three) + ", " + closedEye(p));
            if (why == FateSpindle.End.DEATH) p.kill(h.getLevel());                                         // nothing saves them from that
            else if (why == FateSpindle.End.PUT_AWAY) {
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                FateSpindle.watch(p);
                long now = h.getLevel().getGameTime();                                                      // (the hunter takes a while to lose them)
                for (int s : new int[]{0, SpindleTuning.HUNTER_LOSES_SECONDS}) FatedHunter.second(UniquenessTestKit.wielder(p, U), now + s * 20L, p.getRandom());
            } else FateSpindle.end(p, why);
            h.assertTrue(p.isAlive() == (why != FateSpindle.End.DEATH), why + ": alive or not");
            h.assertTrue(openEye(p, one, three).isEmpty() && closedEye(p).isEmpty(), why + ", and this goes on: " + openEye(p, one, three) + ", " + closedEye(p));
            h.assertTrue(!GathererRiver.runs(p) && FatedHunter.of(p) == null && FateWeave.count(one) + FateWeave.count(two) + FateWeave.count(three) == 0, why + ": no river, no hunter, no weave in anyone");
            h.assertTrue(TestKit.near(three.getMaxHealth(), 100, EPS) && one.isAlive() && two.isAlive() && three.isAlive(), why + ": the scarred one is whole again");
            for (Mob foe : List.of(one, two, three)) foe.discard();
        }
        h.succeed();
    }

    // =========================
    // Death (parts 6, 8 and 10)
    // =========================

    /** One blow spends one save, in the order of the plan. The end they named outlives the first two, not the third, nor a real death. Being saved is free. */
    private static void saves(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED), dies = bearer(h, UNSEALED);
        Mob named = foe(h, 1.5, 2.5, 140), two = foe(h, .5, 2.5, 140);
        List<Save> told = saved(h, p);
        h.assertTrue(SpindleLastEdict.VOICE.speak(p, named, End.DEATH) && SpindleLastEdict.VOICE.speak(dies, two, End.DEATH), "Two ends are named");
        for (ServerPlayer one : List.of(p, dies)) law(h, one, Edict.Who.ENEMIES, Deeds.JUMPS, "slowed");
        double owed = FateDebt.debt(p);
        h.assertTrue(fork(p), "Marked");
        kill(p);
        h.assertTrue(p.isAlive() && told.equals(List.of(Save.THE_FORK)) && FalseDeaths.ready(p) && EternalLife.ready(p), "The Fork alone: " + told);
        h.assertTrue(SpindleLastEdict.VOICE.isSpoken(p), "Time forked: they never died, and their word stands");
        kill(p);
        h.assertTrue(p.isAlive() && told.equals(List.of(Save.THE_FORK, Save.PREPARED_DEATH)) && !FalseDeaths.ready(p) && EternalLife.ready(p), "Then Prepared Death alone: " + told);
        h.assertTrue(SpindleLastEdict.VOICE.isSpoken(p), "A false them died: their word stands");
        kill(p);
        h.assertTrue(p.isAlive() && EternalLife.isAway(p) && told.equals(List.of(Save.THE_FORK, Save.PREPARED_DEATH, Save.ETERNAL_LIFE)), "Then Eternal Life: " + told);
        h.assertTrue(!SpindleLastEdict.VOICE.isSpoken(p) && named.isAlive(), "They have died, though they come back: the end they named is undone");
        h.assertTrue(Edicts.standing(p).size() == 1, "Their law stands all the same: whatever saves them ends none");
        h.assertTrue(FateDebt.debt(p) == owed && torn(p) == 0, "No save is owed for");
        dies.kill(h.getLevel());
        h.assertTrue(!dies.isAlive() && !SpindleLastEdict.VOICE.isSpoken(dies) && two.isAlive() && Edicts.standing(dies).isEmpty(), "A death nobody saves them from ends both");
        h.succeed();
    }

    /** While the river carries them nothing hunts, counts or flows. Back again, all of it goes on where it was. */
    private static void away(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        Mob foe = foe(h, 1.5, 2.5, 140);
        List<Save> told = saved(h, p);
        law(h, p, Edict.Who.ENEMIES, Deeds.JUMPS, "slowed");
        SpindleSaves.timer(p).start("prepared_death_ready", 2000);
        h.assertTrue(!FalseDeaths.ready(p), "Prepared Death rests");
        FateDebt.set(p, FULL);
        second(p);
        int left = FateDebt.collectsIn(p);
        h.assertTrue(left > 0 && GathererRiver.runs(p), "Fate is on its way, and the river runs: " + left);
        hunted(p);
        kill(p);
        h.assertTrue(told.equals(List.of(Save.ETERNAL_LIFE)) && EternalLife.isAway(p), "They are out of the world: " + told);
        h.assertTrue(FatedHunter.of(p) == null, "The hunter has seen them die");
        U.state(p).putDouble(BlindMusician.LEFT, 50);
        U.state(p).putDouble(FatedHunter.LEFT, 50);
        for (int i = 0; i < SpindleTuning.ETERNAL_LIFE_AWAY_SECONDS; i++) second(p);
        h.assertTrue(!GathererRiver.runs(p) && FateDebt.collectsIn(p) == left, "The river lies still, and Fate waits: " + FateDebt.collectsIn(p));
        h.assertTrue(U.state(p).getDoubleOr(BlindMusician.LEFT, 0) == 50 && U.state(p).getDoubleOr(FatedHunter.LEFT, 0) == 50, "So do the dark and the next hunter");
        does(p, foe, Deeds.JUMPS);
        h.assertTrue(!foe.hasEffect(MobEffects.SLOWNESS) && Edicts.standing(p).size() == 1 && Edicts.refusal(p, new Edict(Edict.Who.ENEMIES, Deeds.STRIKES, "slowed")) != null,
                "Their law answers nothing, and they can speak none");
        p.getPersistentData().getCompoundOrEmpty(EternalLife.AWAY).putLong("Due", p.level().getGameTime());
        EternalLife.tick(p);
        h.assertTrue(!EternalLife.isAway(p), "Back");
        second(p);
        h.assertTrue(GathererRiver.runs(p) && FateDebt.collectsIn(p) == left - 1 && U.state(p).getDoubleOr(BlindMusician.LEFT, 0) == 49, "And all of it goes on: " + FateDebt.collectsIn(p));
        does(p, foe, Deeds.JUMPS);
        h.assertTrue(foe.hasEffect(MobEffects.SLOWNESS), "The law too");
        h.succeed();
    }

    /** Forking back gives back the health a price took, once a minute. What is owed and torn stays, and so does what was done. */
    private static void forkAndPrices(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        Mob foe = foe(h, 1.5, 2.5, 140);
        h.assertTrue(fork(p), "Marked");
        h.assertTrue(FateWeaving.weave(p, foe, FateWeaving.SKY, 100) && p.getHealth() < p.getMaxHealth() && SparingWither.isOn(p), "Woven and paid");
        double owed = FateDebt.debt(p), torn = torn(p);
        h.assertTrue(fork(p) && !TheFork.isMarked(p), "And back");
        h.assertTrue(has(p, p.getMaxHealth()) && !p.hasEffect(MobEffects.WITHER), "Their health is what it was: " + p.getHealth());
        h.assertTrue(owed > 0 && FateDebt.debt(p) == owed && torn > 0 && torn(p) == torn, "Fate forgets nothing");
        h.assertTrue(FateWeave.count(foe) == 1, "And the foe's fate is still woven");
        h.assertTrue(!fork(p), "Not again for a minute");
        h.succeed();
    }

    // =========================
    // Bosses (parts 3, 7 and 8, and the balance pass)
    // =========================

    /** Nearly dead, and whatever is meant to end others leaves a boss its last. The death of one it is tied to is no more than a share. */
    private static void bossesLive(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        float low = 400 * SpindleTuning.ENDS_BOSS_BELOW + 4;                       // no stroke may end it from here
        List<Mob> worn = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            Mob boss = foe(h, .3 + .7 * i, 2.5, 400);
            boss.setHealth(low);
            worn.add(boss);
        }
        h.assertTrue(SpindleBlade.judge(p, worn.get(0)), "Judged");
        SpindleBlade.cutThrough(p, worn.get(1));
        Tangle.takesAlong(p, worn.get(2), 5000);
        h.assertTrue(SpindleLastEdict.VOICE.speak(p, worn.get(3), End.DEATH) && SpindleLastEdict.VOICE.hasten(p), "Its end is named, and comes");
        for (Mob boss : worn) h.assertTrue(boss.isAlive() && has(boss, Executions.SLIVER), "It lives, just: " + boss.getHealth());

        Mob mate = foe(h, .5, 1.5, 140), boss = foe(h, 2.5, 1.5, 400);
        WebOfFate.lay(p, p.level(), List.of(mate, boss));
        Spells.execute(p, mate);
        float most = 140 * SpindleTuning.WEB_SHARE_UNSEALED * SpindleTuning.WEB_BOSS;
        h.assertTrue(!mate.isAlive() && boss.isAlive() && boss.getHealth() >= 400 - most - EPS, "An execution in its web is only a share of what the other had: " + boss.getHealth());
        h.succeed();
    }

    /** One fate takes 8% of a boss at most, a stitch 4%, however many threads are held. Others, and the Loom, know no such limit. */
    private static void bossShares(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        Mob boss = foe(h, 1.5, 2.5, 400);
        here(() -> FateThreads.gather(p, boss, SpindleThreads.CAP_UNSEALED));
        comesTrue(p, boss, FateWeaving.LIGHTNING, SpindleTuning.FATE_STRENGTH, false);
        h.assertTrue(has(boss, 400 * (1 - SpindleTuning.FATE_BOSS_SHARE)), "A fate: " + boss.getHealth());
        boss.setHealth(400);
        comesTrue(p, boss, FateWeaving.LIGHTNING, SpindleTuning.SEWN_STRENGTH, true);
        h.assertTrue(has(boss, 400 * (1 - SpindleTuning.SEWN_BOSS_SHARE)), "A stitch: " + boss.getHealth());
        boss.setHealth(400);
        comesTrue(p, boss, FateWeaving.FIRE, SpindleTuning.FATE_STRENGTH, false);
        h.assertTrue(has(boss, 400 * (1 - SpindleTuning.FATE_BOSS_SHARE / SpindleTuning.FATE_FIRE_SECONDS)), "The fire, all its seconds together: " + boss.getHealth() + " after one");
        boss.setHealth(400);
        FateWeave.on(boss).by(p).when("kills").then(FateWeaving.LIGHTNING).lay();
        FateWeave.tell(boss, "kills", null);
        h.assertTrue(has(boss, 400 - SpindleTuning.FATE_LIGHTNING), "What the Pathway weaves is as it was: " + boss.getHealth());
        boss.discard();

        Mob foe = foe(h, 1.5, 2.5, 149);
        comesTrue(p, foe, FateWeaving.LIGHTNING, SpindleTuning.FATE_STRENGTH, false);
        h.assertTrue(has(foe, 149 - SpindleTuning.FATE_LIGHTNING), "And no boss, no limit: " + foe.getHealth());
        h.succeed();
    }

    // =========================
    // Fate, the night, and the round (parts 4 and 10)
    // =========================

    /** Fate takes health and every thread. It is no blow: nothing that saves from one is spent, and what is woven, tied and named stays. */
    private static void fateCollects(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        List<Save> told = saved(h, p);
        Mob one = foe(h, .5, 2.5, 140), two = foe(h, 1.5, 2.5, 140);
        here(() -> {
            Turning.set(p, Lady.WEAVER, 1);
            FateThreads.gather(p, one, 6);
            FateThreads.gather(p, two, 3);
        });
        WebOfFate.lay(p, p.level(), List.of(one, two));
        SpindleWeaves.lay(p, one, "kills", "sky");
        Tangle.tie(p, one, two);
        h.assertTrue(fork(p) && SpindleLastEdict.VOICE.speak(p, two, End.SLEEP), "Marked and named");
        SpindleFoes.forget(p);
        for (float health : new float[]{p.getMaxHealth(), 3}) {
            p.setHealth(health);
            FateDebt.set(p, FULL);
            FateDebt.collect(UniquenessTestKit.wielder(p, U));
            h.assertTrue(p.isAlive() && has(p, Math.max(SpindleTuning.COLLECTED_LEAVES, health - p.getMaxHealth() * SpindleTuning.COLLECTED_SHARE)), "They live: " + p.getHealth());
        }
        h.assertTrue(SpindleThreads.held(p).isEmpty() && BentFate.isWrong(p) && SparingWither.isOn(p), "Every thread is cut, and nothing goes right");
        h.assertTrue(told.isEmpty() && TheFork.isMarked(p) && FalseDeaths.ready(p) && EternalLife.ready(p) && SpindleFoes.sinceFight(p) == Integer.MAX_VALUE, "No save was spent on it, and no fight begun: " + told);
        h.assertTrue(WebOfFate.members(p).size() == 2 && SpindleWeaves.of(p).size() == 1 && Tangle.isTied(p) && SpindleLastEdict.VOICE.isSpoken(p) && Turning.leads(p, Lady.WEAVER), "The rest goes on");
        h.assertTrue(TestKit.near(FateDebt.debt(p), FULL * SpindleTuning.COLLECTED_DEBT_LEFT) && FateDebt.collectsIn(p) == -1, "And half of it is still owed");
        h.succeed();
    }

    /** Torn hearts go with them through death, and come back only after a night far from the spindle. */
    private static void tornHearts(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED), again = TestKit.player(h, "spindle-again");
        Mob foe = foe(h, 1.5, 2.5, 140);
        float whole = p.getMaxHealth(), lost = 3 * SpindleTuning.TORN_PER_PRICE;
        for (int i = 0; i < 3; i++) h.assertTrue(FateWeaving.weave(p, foe, FateWeaving.SKY, 100), "Woven");
        double owed = FateDebt.debt(p);
        h.assertTrue(TestKit.near(p.getMaxHealth(), whole - lost) && TestKit.near(owed, 3 * SpindleTuning.DEBT_WEAVE * SpindleTuning.DEBT_UNSEALED), "Three prices: " + p.getMaxHealth() + ", " + owed);
        p.kill(h.getLevel());
        String kept = ServerPlayer.PERSISTED_NBT_TAG;                              // the new body, as the game makes it: this much goes over by itself
        again.getPersistentData().put(kept, p.getPersistentData().getCompoundOrEmpty(kept).copy());
        MaxHealthDrain.Events.onLastingDrainClone(new PlayerEvent.Clone(again, p, true));
        h.assertTrue(TestKit.near(again.getMaxHealth(), whole - lost) && TestKit.near(FateDebt.debt(again), owed * SpindleTuning.DEATH_LEAVES_DEBT, EPS),
                "Dead and back: as torn, and owing some of it: " + again.getMaxHealth() + ", " + FateDebt.debt(again));
        UniquenessTestKit.give(again, U, Hold.INVENTORY, SEALED);
        NightSlept.slept(again);
        h.assertTrue(TestKit.near(again.getMaxHealth(), whole - lost) && FateDebt.debt(again) > 0, "A night with the spindle, asleep and sealed as it is, mends nothing");
        again.getInventory().clearContent();
        MaxHealthDrain.settle(again);
        h.assertTrue(TestKit.near(again.getMaxHealth(), whole - lost), "Nor does losing it");
        NightSlept.slept(again);
        h.assertTrue(TestKit.near(again.getMaxHealth(), whole) && TestKit.near(FateDebt.debt(again), Math.max(0, owed * SpindleTuning.DEATH_LEAVES_DEBT - SpindleTuning.NIGHT_PAYS), EPS), "A night without it does: " + again.getMaxHealth());
        h.succeed();
    }

    /** Nine threads, five weaves, three judged, by what really does that work: once round, and every gift is stronger. */
    private static void fullRound(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        Mob foe = foe(h, 1.5, 2.5, 1000);
        float gift = Turning.gift(p);
        double chance = WeaverStitches.chance(p, foe);
        int river = GathererRiver.gathersEvery(p);
        here(() -> {
            second(p);
            h.assertTrue(Turning.leads(p, Lady.GATHERER) && GathererRiver.runs(p) && !SightLimit.isOn(p, Eyeless.LIMIT), "The Gatherer, and her river");
            SpindleThreads.gather(p, foe, SpindleTuning.GATHERER_WORK);
            h.assertTrue(Turning.leads(p, Lady.WEAVER) && !GathererRiver.runs(p) && SightLimit.isOn(p, Eyeless.LIMIT), "The Weaver, and her blindness");
            for (int i = 0; i < SpindleTuning.WEAVER_WORK; i++) {
                h.assertTrue(Turning.leads(p, Lady.WEAVER), "Not before all her weaves came true: " + i);
                FateWeave.Weave weave = comesTrue(p, foe, FateWeave.then("disarm"), 1, i % 2 == 0);
                h.assertTrue(weave != null && weave.isOver(), "It came true");
            }
            h.assertTrue(Turning.leads(p, Lady.JUDGE) && !SightLimit.isOn(p, Eyeless.LIMIT) && SpindleBlade.inHand(p) && Turning.round(p) == 0, "The Judge, and her blade");
            for (int i = 0; i < SpindleTuning.JUDGE_WORK; i++) {
                h.assertTrue(Turning.leads(p, Lady.JUDGE), "Not before all are judged: " + i);
                Mob weak = foe(h, .5, 2.5, 100);
                weak.setHealth(5);
                h.assertTrue(SpindleBlade.judge(p, weak) && !weak.isAlive(), "Judged");
            }
        });
        float stronger = 1 + SpindleTuning.ROUND_STRONGER;
        h.assertTrue(Turning.leads(p, Lady.GATHERER) && Turning.round(p) == 1 && !SpindleBlade.inHand(p), "Once round");
        h.assertTrue(TestKit.near(Turning.gift(p), gift * stronger) && TestKit.near(WeaverStitches.chance(p, foe), chance * stronger) && GathererRiver.gathersEvery(p) < river,
                "Their gifts are stronger: " + Turning.gift(p) + ", " + WeaverStitches.chance(p, foe) + ", " + GathererRiver.gathersEvery(p));
        h.assertTrue(FateDebt.debt(p) == 0 && torn(p) == 0, "And none of it was owed for");
        h.succeed();
    }

    /** What a law does is the women's work too: its threads are the Gatherer's, and whom the Judge ends for a third breach is hers. The dead pay for it. */
    private static void lawsAndWomen(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        Mob foe = foe(h, 1.5, 2.5, 100), weak = foe(h, .5, 2.5, 100);
        law(h, p, Edict.Who.ENEMIES, Deeds.JUMPS, "thread");
        does(p, foe, Deeds.JUMPS);
        h.assertTrue(SpindleThreads.count(p, foe) == SpindleTuning.EDICT_THREADS && TestKit.near(Turning.done(p), (double) SpindleTuning.EDICT_THREADS / SpindleTuning.GATHERER_WORK, EPS),
                "A thread for the law, and the Gatherer's work: " + SpindleThreads.count(p, foe) + ", " + Turning.done(p));
        here(() -> Turning.set(p, Lady.JUDGE, 0));
        FateDebt.set(p, FULL / 2);
        weak.setHealth(5);
        for (int i = 1; i < SpindleTuning.EDICT_BREACHES; i++) does(p, weak, Deeds.JUMPS);
        h.assertTrue(weak.isAlive() && Turning.done(p) == 0, "Not before the third time");
        does(p, weak, Deeds.JUMPS);
        h.runAfterDelay(FateSpindleFx.LAW_BLADE_LANDS + 1, () -> {      // as it is seen to land
            h.assertTrue(!weak.isAlive() && TestKit.near(Turning.done(p), 1.0 / SpindleTuning.JUDGE_WORK, EPS), "Then her blade comes, and one is judged: " + Turning.done(p));
            h.assertTrue(FateDebt.debt(p) < FULL / 2, "Its blood pays the debt back: " + FateDebt.debt(p));
            h.succeed();
        });
    }

    /** Laws do not add up without end: three that heal are one, and a boss that one has held is not held by the next. */
    private static void lawsTogether(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        p.setHealth(5);
        for (String deed : List.of(Deeds.JUMPS, Deeds.STRIKES, Deeds.STILL)) law(h, p, Edict.Who.ME, deed, "healed");
        does(p, p, Deeds.JUMPS);
        does(p, p, Deeds.STRIKES);
        h.assertTrue(has(p, 5 + SpindleTuning.EDICT_HEAL), "Healed by the first alone: " + p.getHealth());
        Timers.clear(p, EdictThens.MENDED);
        does(p, p, Deeds.STILL);
        h.assertTrue(has(p, 5 + 2 * SpindleTuning.EDICT_HEAL), "A while later by another: " + p.getHealth());
        Edicts.close(p);

        Mob foe = foe(h, 1.5, 2.5, 140), boss = foe(h, .5, 2.5, 1000);
        law(h, p, Edict.Who.ENEMIES, Deeds.STRIKES, "not_again");
        law(h, p, Edict.Who.ENEMIES, Deeds.JUMPS, "silenced");
        for (Mob one : List.of(foe, boss)) {
            does(p, one, Deeds.STRIKES);
            h.assertTrue(DeedBans.forbids(one, Deeds.STRIKES), "It shall not strike again");
            does(p, one, Deeds.JUMPS);
        }
        h.assertTrue(DeedBans.ticksLeft(foe, Deeds.STRIKES) == SpindleTuning.EDICT_BAN_TICKS && DeedBans.ticksLeft(boss, Deeds.STRIKES) == SpindleTuning.EDICT_BAN_TICKS / 2, "A boss for half as long");
        h.assertTrue(Silence.isSilenced(foe) && !Silence.isSilenced(boss), "The foe is silent besides, the boss is not");
        Timers.clear(boss, EdictThens.HELD);
        does(p, boss, Deeds.JUMPS);
        h.assertTrue(Silence.isSilenced(boss), "Until it has had its time");
        h.succeed();
    }

    // =========================
    // What they share (all parts)
    // =========================

    /** The threads are one hold for every part: some read them, some use them up. */
    private static void onePurse(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        ServerLevel sl = p.level();
        Mob foe = foe(h, 1.5, 2.5, 1000);
        int need = SpindleTuning.LAST_EDICT_THREADS;
        aim(p, foe);
        here(() -> SpindleThreads.gather(p, foe, need));
        float loud = SpindleMusic.strength(p, foe);
        h.assertTrue(TestKit.near(loud, 1 + SpindleTuning.MUSIC_PER_THREAD * need), "Music is louder for each: " + loud);
        h.assertTrue(SpindlePowers.castNow(p, "blade_of_fate") && SpindleThreads.count(p, foe) == need, "The Blade goes deeper by them, and uses none");
        float before = p.getHealth();
        p.invulnerableTime = 0;
        p.hurtServer(sl, sl.damageSources().mobAttack(foe), 2);
        h.assertTrue(p.getHealth() == before && SpindleThreads.count(p, foe) == need - SpindleTuning.READ_AHEAD_THREADS, "Read Ahead uses one: " + SpindleThreads.count(p, foe));
        SpindleLastEdict.open(p, sl, () -> {});
        AbilityList list = AbilityList.openFor(p);
        h.assertTrue(list != null && list.rows().getFirst().locked(), "And then there are too few for The Last Edict");
        here(() -> SpindleThreads.gather(p, foe, SpindleTuning.READ_AHEAD_THREADS));
        namesTheEndOf(h, p, End.SLEEP);
        h.assertTrue(SpindleThreads.count(p, foe) == 0 && TestKit.near(SpindleMusic.strength(p, foe), 1), "It uses them all, and the music is as soft as before");
        h.succeed();
    }

    /** After the Words nothing on R answers, whichever part it is of. Then it does again. */
    private static void silence(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        Mob one = foe(h, 1.5, 2.5, 1000), two = foe(h, .5, 2.5, 140);
        aim(p, one);
        here(() -> {
            h.assertTrue(SpindlePowers.castNow(p, "words_of_fate") && SpindleWords.silenced(p), "The words are spoken");
            for (UniquePower power : U.powersIn(UNSEALED)) {
                pressR(p, power);
                h.assertTrue(AbilityList.openFor(p) == null && Performance.of(p) == null && !TheFork.isMarked(p) && !SpindlePrying.isPrying(p) && WebOfFate.members(p).isEmpty()
                        && FateAnchor.of(p) == null && FalseBody.of(p).isEmpty() && !EternalEdictPast.isScarred(one) && one.getHealth() == 1000 && !EdictDesk.isOpen(p), "Silent, and this answers: " + power.name());
            }
            h.assertTrue(Edicts.write(p, new Edict(Edict.Who.ENEMIES, Deeds.JUMPS, "slowed")) != null, "Nor is there a law without a voice");
            h.assertTrue(FateDebt.debt(p) == 0 && p.getHealth() == p.getMaxHealth(), "And nothing was paid");
            SpindleWords.forget(p);
            pressR(p, U.power(SpindlePowers.key("web_of_fate")));
            h.assertTrue(WebOfFate.isIn(p, two) && FateDebt.debt(p) > 0, "Once they can speak it does");
        });
        h.succeed();
    }

    /** R as the packet brings it: picked, down, cast, and up again. */
    private static void pressR(ServerPlayer p, UniquePower power) {
        U.selectIn(p, UNSEALED, power);
        KeyHold.pressed(p);
        UniquenessItem.castFromKey(p.level(), p, false);
        KeyHold.released(p);
    }

    /** Whatever is done to a foe is a fight, a blow or not: the eye does not close on it. */
    private static void fights(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        ServerLevel sl = p.level();
        Mob one = foe(h, 1.5, 2.5, 1000), two = foe(h, .5, 2.5, 140);
        aim(p, one);
        isFight(h, p, "Fate Weaving", () -> FateWeaving.weave(p, one, FateWeaving.SKY, 100));
        isFight(h, p, "Web of Fate", () -> WebOfFate.cast(p, sl));
        isFight(h, p, "Tangle", () -> Tangle.tie(p, one, two));
        isFight(h, p, "The next death", () -> Tangle.tieToDeath(p, two));
        isFight(h, p, "Scar the Past", () -> ScarThePast.scar(p, sl, two));
        isFight(h, p, "The Last Edict", () -> SpindleLastEdict.VOICE.speak(p, two, End.EXILE));
        isFight(h, p, "A law that is broken", () -> {
            law(h, p, Edict.Who.ENEMIES, Deeds.JUMPS, "slowed");
            does(p, one, Deeds.JUMPS);
        });
        isFight(h, p, "Blade of Fate", () -> SpindleBlade.cutThrough(p, one));
        isFight(h, p, "Fatebender", () -> SpindlePowers.castNow(p, "fatebender"));
        isFight(h, p, "Words of Fate", () -> SpindlePowers.castNow(p, "words_of_fate"));
        SpindleFoes.forget(p);
        h.assertTrue(!refusesSeal(p), "Long after it the eye closes");
        h.succeed();
    }

    private static void isFight(GameTestHelper h, ServerPlayer p, String what, Runnable power) {
        SpindleFoes.forget(p);
        p.setHealth(p.getMaxHealth());
        h.assertTrue(SpindleModes.calmLeft(p) == 0, "Calm before " + what);
        here(power);
        h.assertTrue(SpindleModes.calmLeft(p) == SpindleTuning.SEAL_CALM_SECONDS && refusesSeal(p), what + " is a fight: " + SpindleModes.calmLeft(p));
    }

    private static boolean refusesSeal(ServerPlayer p) {
        return UniquenessTestKit.drawback(U, SpindleModes.SealHold.class).refusesModeSwitch(UniquenessTestKit.wielder(p, U), SEALED) != null;
    }
}
