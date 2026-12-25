package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.DeedBans;
import net.lukario.circleofinevitability.combat.Deeds;
import net.lukario.circleofinevitability.combat.Friends;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.Breach.Side;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.Edict.Who;
import net.lukario.circleofinevitability.status.ArtifactLock;
import net.lukario.circleofinevitability.status.FateThreads;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.Silence;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Real-server checks for the Edicts of The Fate Spindle (part 5): the words, writing and refusing, whom a law binds and who has heard it,
 * every When and Then, the third time, the writer's own price, that laws never feed each other, and every way one ends. What counts as a
 * deed at all: DeedsGameTests. Run with -PonlyTests=fate_spindle_edict_*.
 *
 * All tests share one world, so every law here is written in small(...): it reaches 3 blocks for as long as it stands. A deed is mostly just
 * told (does), after a pause and with the end of the tick at once; three tests let the game itself tell and wait for real.
 */
public final class FateSpindleEdictsGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("fate_spindle_edict_sentences", () -> FateSpindleEdictsGameTests::sentences);
        FUNCTIONS.register("fate_spindle_edict_refusals", () -> FateSpindleEdictsGameTests::refusals);
        FUNCTIONS.register("fate_spindle_edict_written", () -> FateSpindleEdictsGameTests::written);
        FUNCTIONS.register("fate_spindle_edict_three_at_most", () -> FateSpindleEdictsGameTests::threeAtMost);
        FUNCTIONS.register("fate_spindle_edict_replaced", () -> FateSpindleEdictsGameTests::replaced);
        FUNCTIONS.register("fate_spindle_edict_whom", () -> FateSpindleEdictsGameTests::whom);
        FUNCTIONS.register("fate_spindle_edict_whens", () -> FateSpindleEdictsGameTests::whens);
        FUNCTIONS.register("fate_spindle_edict_thens", () -> FateSpindleEdictsGameTests::thens);
        FUNCTIONS.register("fate_spindle_edict_lightning", () -> FateSpindleEdictsGameTests::lightning);
        FUNCTIONS.register("fate_spindle_edict_own_side", () -> FateSpindleEdictsGameTests::ownSide);
        FUNCTIONS.register("fate_spindle_edict_strength", () -> FateSpindleEdictsGameTests::strength);
        FUNCTIONS.register("fate_spindle_edict_pause", () -> FateSpindleEdictsGameTests::pause);
        FUNCTIONS.register("fate_spindle_edict_heard", () -> FateSpindleEdictsGameTests::heardOnly);
        FUNCTIONS.register("fate_spindle_edict_heard_late", () -> FateSpindleEdictsGameTests::heardLate);
        FUNCTIONS.register("fate_spindle_edict_seen_in_turn", () -> FateSpindleEdictsGameTests::seenInTurn);
        FUNCTIONS.register("fate_spindle_edict_slips", () -> FateSpindleEdictsGameTests::slips);
        FUNCTIONS.register("fate_spindle_edict_begun_before", () -> FateSpindleEdictsGameTests::begunBefore);
        FUNCTIONS.register("fate_spindle_edict_told_by_hand", () -> FateSpindleEdictsGameTests::toldByHand);
        FUNCTIONS.register("fate_spindle_edict_third", () -> FateSpindleEdictsGameTests::third);
        FUNCTIONS.register("fate_spindle_edict_third_boss", () -> FateSpindleEdictsGameTests::thirdBoss);
        FUNCTIONS.register("fate_spindle_edict_binds_writer", () -> FateSpindleEdictsGameTests::bindsWriter);
        FUNCTIONS.register("fate_spindle_edict_spares_writer", () -> FateSpindleEdictsGameTests::sparesWriter);
        FUNCTIONS.register("fate_spindle_edict_no_circles", () -> FateSpindleEdictsGameTests::noCircles);
        FUNCTIONS.register("fate_spindle_edict_two_writers", () -> FateSpindleEdictsGameTests::twoWriters);
        FUNCTIONS.register("fate_spindle_edict_many", () -> FateSpindleEdictsGameTests::many);
        FUNCTIONS.register("fate_spindle_edict_ends", () -> FateSpindleEdictsGameTests::ends);
        FUNCTIONS.register("fate_spindle_edict_worn", () -> FateSpindleEdictsGameTests::worn);
        FUNCTIONS.register("fate_spindle_edict_dormant", () -> FateSpindleEdictsGameTests::dormant);
        FUNCTIONS.register("fate_spindle_edict_real_blow", () -> FateSpindleEdictsGameTests::realBlow);
        FUNCTIONS.register("fate_spindle_edict_real_stand", () -> FateSpindleEdictsGameTests::realStand);
    }
    private FateSpindleEdictsGameTests() {}

    private static final Uniqueness U = FateSpindle.UNIQUENESS;
    private static final double SMALL = 3;
    private static final String JUMPS = Deeds.JUMPS;

    // =========================
    // Set-up
    // =========================

    private static ServerPlayer bearer(GameTestHelper h) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, Hold.HAND, FateSpindle.UNSEALED, "edict-test");
        ends(h, p);
        return p;
    }

    private static void ends(GameTestHelper h, ServerPlayer p) {
        h.addCleanup(ok -> {
            Edicts.close(p);
            Turning.ended(p);
        });
    }

    /** No Beyonder, whatever the dice said, and without the hide that would soften a blow. */
    private static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, BlockPos at, float health) {
        T mob = TestKit.dummy(h, type, at);
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        var armour = mob.getAttribute(Attributes.ARMOR);
        if (armour != null) armour.setBaseValue(0);
        TestKit.health(mob, health, health);
        return mob;
    }

    private static Mob husk(GameTestHelper h) {
        return mob(h, EntityTypes.HUSK, new BlockPos(1, 1, 1), 100);
    }

    private static Wolf pet(GameTestHelper h, ServerPlayer p) {
        Wolf wolf = mob(h, EntityTypes.WOLF, new BlockPos(2, 1, 1), 100);
        wolf.tame(p);
        TestKit.health(wolf, 100, 100);
        return wolf;
    }

    /** One that has a mind of its own, or it would only be held in its place, but nothing on it. */
    private static Husk free(GameTestHelper h) {
        Husk husk = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(1.5, 1, 2.5));
        BeyonderMobs.roll(husk);
        BeyonderMobs.clear(husk);
        for (InteractionHand hand : InteractionHand.values()) husk.setItemInHand(hand, ItemStack.EMPTY);
        TestKit.health(husk, 100, 100);
        return husk;
    }

    /** With laws that reach no other test, nor a river that does (a thread given up is the Gatherer's work). */
    private static void small(Runnable action) {
        double range = SpindleTuning.EDICT_RANGE, river = SpindleTuning.RIVER_RADIUS;
        SpindleTuning.EDICT_RANGE = SpindleTuning.RIVER_RADIUS = SMALL;
        try {
            action.run();
        } finally {
            SpindleTuning.EDICT_RANGE = range;
            SpindleTuning.RIVER_RADIUS = river;
        }
    }

    /** Written, however shortly after the last one. Its id. */
    private static int law(GameTestHelper h, ServerPlayer p, Who who, String when, String then) {
        small(() -> {
            EdictRules.forgetWait(p);
            String why = Edicts.write(p, new Edict(who, when, then));
            h.assertTrue(why == null, "It is law: " + why);
        });
        return Edicts.standing(p).getLast().id();
    }

    /** Long after whatever was before it does this, and the tick is over. */
    private static void does(ServerPlayer p, LivingEntity who, String deed) {
        EdictRules.rest(p, SpindleTuning.EDICT_PAUSE_BOSS);
        now(p, who, deed);
    }

    /** It does this now, and the tick is over. */
    private static void now(ServerPlayer p, LivingEntity who, String deed) {
        Deeds.forget(who);                                                  // it did the same a moment ago, and reels
        Deeds.tell(who, deed, null);
        small(() -> EdictRules.settle(p));
    }

    private static void hit(LivingEntity attacker, LivingEntity victim, float amount) {
        victim.invulnerableTime = 0;
        victim.hurtServer((ServerLevel) victim.level(), attacker instanceof ServerPlayer one ? victim.damageSources().playerAttack(one)
                : victim.damageSources().mobAttack(attacker), amount);
    }

    private static boolean has(LivingEntity one, double health) {
        return TestKit.near(one.getHealth(), health, .05);
    }

    private static boolean isSlow(LivingEntity one) {
        return one.hasEffect(MobEffects.SLOWNESS);
    }

    /** What "hurt" does to a creature with 100 health, for a law of this strength. */
    private static double hurt(double strength) {
        return (SpindleTuning.EDICT_HURT + Math.min(SpindleTuning.EDICT_HURT_MOST, 100 * SpindleTuning.EDICT_HURT_SHARE)) * strength;
    }

    private static final Map<UUID, List<String>> HEARD = new HashMap<>();
    private static boolean listening;

    /** What the listeners say of this writer's laws, until the test ends: "written 0", "broken 1", "kept", "ended TIME". */
    private static List<String> news(GameTestHelper h, ServerPlayer p) {
        if (!listening) {
            listening = true;
            Edicts.onWritten((writer, law) -> note(writer, "written " + law.slot()));
            Edicts.onBroken((writer, edict, breaker, times) -> note(writer, "broken " + times));
            Edicts.onKept((writer, edict, blessed) -> note(writer, "kept"));
            Edicts.onEnded((writer, law, why) -> note(writer, "ended " + why));
        }
        List<String> news = new ArrayList<>();
        HEARD.put(p.getUUID(), news);
        h.addCleanup(ok -> HEARD.remove(p.getUUID()));
        return news;
    }

    private static void note(ServerPlayer writer, String news) {
        List<String> heard = HEARD.get(writer.getUUID());
        if (heard != null) heard.add(news);
    }

    // =========================
    // Words and writing
    // =========================

    /** Every sentence there can be reads as one, and its key brings it back. */
    private static void sentences(GameTestHelper h) {
        for (Who who : Who.values()) for (Edicts.When when : Edicts.whens()) for (Edicts.Then then : Edicts.thens()) {
            Edict edict = new Edict(who, when.id(), then.id());
            String words = Edicts.sentence(edict);
            boolean me = who == Who.ME;
            h.assertTrue(words.startsWith(me ? "When I " + when.i() + ", I shall " : "Whoever ") && words.contains(" shall "), edict.key() + ": " + words);
            h.assertTrue(me || words.contains(when.they()), edict.key() + " names the deed: " + words);
            h.assertTrue(words.endsWith(".") && !words.endsWith("..") && words.indexOf('{') < 0 && words.indexOf('}') < 0 && !words.contains("  ") && words.equals(words.trim()),
                    edict.key() + " is one clean sentence: " + words);
            h.assertTrue(!me || !words.contains("their"), edict.key() + " speaks of me: " + words);
            h.assertTrue((Edicts.whyNot(edict) == null) == (!me || then.forMe()), edict.key() + ": for me only what does no harm");
            h.assertTrue((!then.harm() || !then.forMe()) && edict.equals(Edict.of(edict.key())), edict.key() + " comes back from its key");
        }
        for (Edicts.When when : Edicts.whens()) h.assertTrue(!when.tip().isBlank() && !when.icon().isBlank() && when == Edicts.when(when.id()), when.id() + " has its page");
        for (Edicts.Then then : Edicts.thens()) h.assertTrue(!then.tip().isBlank() && !then.icon().isBlank() && then == Edicts.then(then.id()), then.id() + " has its page");
        for (Map.Entry<Edict, String> one : Map.of(
                new Edict(Who.ENEMIES, JUMPS, "lightning"), "Whoever of my enemies jumps shall be struck by lightning.",
                new Edict(Who.FRIENDS, Deeds.STRIKES, "healed"), "Whoever of my friends strikes shall be healed.",
                new Edict(Who.EVERYONE, Deeds.STILL, "not_again"), "Whoever stands still, myself included, shall not stand still again for ten seconds.",
                new Edict(Who.ENEMIES, Deeds.CONSUMES, "thread"), "Whoever of my enemies eats or drinks shall give up a thread of their fate.",
                new Edict(Who.ME, Deeds.BLOCKS, "good_luck"), "When I raise a shield, I shall meet with good luck.").entrySet())
            h.assertTrue(Edicts.sentence(one.getKey()).equals(one.getValue()), "Expected \"" + one.getValue() + "\", got \"" + Edicts.sentence(one.getKey()) + "\"");
        h.assertTrue(Edicts.whens().size() >= 9 && Edicts.thens().size() >= 10, "Nine Whens and ten Thens at least");
        h.succeed();
    }

    /** Why not, in words; and whoever was refused has spent nothing. */
    private static void refusals(GameTestHelper h) {
        Edict good = new Edict(Who.ENEMIES, JUMPS, "slowed");
        h.assertTrue(Edicts.whyNot(good) == null && Edicts.whyNot(null) != null, "One is a law, nothing is none");
        for (Edict bad : List.of(new Edict(Who.ENEMIES, "sings", "slowed"), new Edict(Who.ENEMIES, JUMPS, "sung"), new Edict(Who.ME, JUMPS, "hurt")))
            h.assertTrue(Edicts.whyNot(bad) != null && (Edicts.sentence(bad).isEmpty() || bad.who() == Who.ME), "No such law: " + bad.key());
        h.assertTrue(Edict.of("nobody/jumps/hurt") == null && Edict.of("me/jumps") == null && Edict.of("") == null, "Nor from a broken key");

        ServerPlayer none = TestKit.player(h, "edict-none"), p = bearer(h);
        refused(h, none, good, "Without a spindle");
        U.setMode(p.getMainHandItem(), FateSpindle.SEALED);
        refused(h, p, good, "With the eye closed");
        U.setMode(p.getMainHandItem(), FateSpindle.UNSEALED);
        refused(h, p, new Edict(Who.ME, JUMPS, "hurt"), "A harmful word on oneself");
        DeedBans.forbid(p, Deeds.ABILITY, 100);
        refused(h, p, good, "Kept from every power");
        DeedBans.lift(p, Deeds.ABILITY);
        Silence.apply(p, 100);
        refused(h, p, good, "Silenced");
        Silence.lift(p);
        ArtifactLock.apply(p, 100);
        refused(h, p, good, "With every artifact locked");
        ArtifactLock.clear(p);
        p.setGameMode(GameType.SPECTATOR);
        refused(h, p, good, "A spectator");
        p.setGameMode(GameType.SURVIVAL);
        h.assertTrue(Edicts.refusal(p, good) == null && Edicts.standing(p).isEmpty(), "Now they could: " + Edicts.refusal(p, good) + ", and asking writes nothing");
        h.succeed();
    }

    private static void refused(GameTestHelper h, ServerPlayer p, Edict edict, String when) {
        small(() -> {
            String asked = Edicts.refusal(p, edict), why = Edicts.write(p, edict);
            h.assertTrue(why != null && !why.isBlank() && why.equals(asked), when + " it is refused, and asked before it says the same: " + why);
        });
        h.assertTrue(Edicts.standing(p).isEmpty() && Edicts.cooldownLeft(p) == 0 && FateDebt.debt(p) == 0 && !Zone.isOpen(p, EdictRules.ZONE), when + ": and nothing is spent");
    }

    /** It stands, costs its debt, and the next one has to wait. */
    private static void written(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        List<String> news = news(h, p);
        Edict edict = new Edict(Who.ENEMIES, JUMPS, "slowed");
        int id = law(h, p, edict.who(), edict.when(), edict.then());
        Edicts.Standing law = Edicts.standing(p).getFirst();
        h.assertTrue(Edicts.standing(p).size() == 1 && law.id() == id && law.slot() == 0 && law.edict().equals(edict) && law.words().equals(Edicts.sentence(edict))
                && law.ticksLeft() == SpindleTuning.EDICT_LASTS && law.ticks() == SpindleTuning.EDICT_LASTS && law.breaches() == 0, "It stands: " + law);
        double debt = SpindleTuning.DEBT_LAW * SpindleTuning.DEBT_UNSEALED;
        h.assertTrue(TestKit.near(FateDebt.debt(p), debt, .01), "It costs " + debt + " of debt, got " + FateDebt.debt(p));
        h.assertTrue(news.equals(List.of("written 0")) && Zone.isOpen(p, EdictRules.ZONE), "Told once: " + news);
        Edict second = new Edict(Who.ENEMIES, JUMPS, "hurt");
        h.assertTrue(Edicts.cooldownLeft(p) == SpindleTuning.EDICT_WAIT && Edicts.write(p, second) != null && Edicts.cooldownLeft(p) == SpindleTuning.EDICT_WAIT,
                "The next has to wait: " + Edicts.cooldownLeft(p));
        EdictRules.rest(p, SpindleTuning.EDICT_WAIT - 1);
        h.assertTrue(Edicts.cooldownLeft(p) == 1 && Edicts.refusal(p, second) != null, "To the last tick");
        EdictRules.rest(p, 1);
        h.assertTrue(Edicts.cooldownLeft(p) == 0 && Edicts.refusal(p, second) == null, "Then they can: " + Edicts.refusal(p, second));
        h.assertTrue(Edicts.standing(p).getFirst().ticksLeft() == SpindleTuning.EDICT_LASTS - SpindleTuning.EDICT_WAIT, "And the first has so much less left");
        h.succeed();
    }

    /** Three places; a fourth law has to wait until one of them is free, and takes that one's. */
    private static void threeAtMost(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < SpindleTuning.EDICT_MOST; i++) ids.add(law(h, p, Who.ENEMIES, Edicts.whens().stream().toList().get(i).id(), "slowed"));
        List<Edicts.Standing> laws = Edicts.standing(p);
        h.assertTrue(laws.stream().map(Edicts.Standing::id).toList().equals(ids), "Oldest first");
        for (int i = 0; i < laws.size(); i++) h.assertTrue(laws.get(i).slot() == i, "Each in its place");
        EdictRules.forgetWait(p);
        Edict more = new Edict(Who.FRIENDS, JUMPS, "healed");
        h.assertTrue(Edicts.write(p, more) != null && Edicts.standing(p).size() == SpindleTuning.EDICT_MOST && Edicts.cooldownLeft(p) == 0, "No more than that, and no waiting for it");
        h.assertTrue(Edicts.refusal(p, laws.getFirst().edict()) == null, "But one of the same words could take its own place");
        h.assertTrue(Edicts.strikeOut(p, ids.get(1)) && !Edicts.strikeOut(p, ids.get(1)) && !Edicts.strikeOut(p, -1), "Struck out once");
        law(h, p, more.who(), more.when(), more.then());
        h.assertTrue(Edicts.standing(p).size() == SpindleTuning.EDICT_MOST && Edicts.standing(p).getLast().slot() == 1, "The new one takes the free place");
        h.succeed();
    }

    /** The same words again: the same place, a whole minute, and nothing remembered of the old one. */
    private static void replaced(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        Mob husk = husk(h);
        List<String> news = news(h, p);
        law(h, p, Who.ENEMIES, Deeds.HEALS, "slowed");
        int id = law(h, p, Who.ENEMIES, JUMPS, "slowed");
        does(p, husk, JUMPS);
        does(p, husk, JUMPS);
        h.assertTrue(Edicts.standing(p).getLast().breaches() == 2, "Broken twice");
        int again = law(h, p, Who.ENEMIES, JUMPS, "slowed");
        Edicts.Standing law = Edicts.standing(p).getLast();
        h.assertTrue(Edicts.standing(p).size() == 2 && again != id && law.slot() == 1 && law.breaches() == 0 && law.ticksLeft() == SpindleTuning.EDICT_LASTS, "In the old one's place: " + law);
        does(p, husk, JUMPS);
        h.assertTrue(news.equals(List.of("written 0", "written 1", "broken 1", "broken 2", "ended REPLACED", "written 1", "broken 1")), "The count begins again: " + news);
        h.assertTrue(has(husk, 100), "So the Judge did not come");
        h.succeed();
    }

    // =========================
    // Whom, When, Then
    // =========================

    /** Each Who binds whom it says and nobody else, and never what can't raise a hand. */
    private static void whom(GameTestHelper h) {
        ServerPlayer p = bearer(h), foe = TestKit.player(h, "edict-foe", new Vec3(.5, 1, .5)), friend = TestKit.player(h, "edict-friend", new Vec3(2.5, 1, .5));
        ServerPlayer creative = TestKit.player(h, "edict-creative", new Vec3(.5, 1, 1.5));
        creative.setGameMode(GameType.CREATIVE);
        Friends.add(p, friend.getUUID(), "edict-friend", true);
        Mob husk = husk(h);
        Mob golem = mob(h, EntityTypes.IRON_GOLEM, new BlockPos(1, 1, 2), 100), hunter = mob(h, EntityTypes.WOLF, new BlockPos(0, 1, 2), 100);
        hunter.setTarget(p);
        LivingEntity stand = h.spawn(EntityTypes.ARMOR_STAND, new BlockPos(2, 1, 2));
        h.addCleanup(ok -> stand.discard());
        Map<LivingEntity, Side> sides = new LinkedHashMap<>();
        sides.put(p, Side.ME);
        sides.put(husk, Side.FOE);
        sides.put(foe, Side.FOE);
        sides.put(hunter, Side.FOE);
        sides.put(friend, Side.FRIEND);
        sides.put(pet(h, p), Side.FRIEND);
        sides.put(golem, Side.OTHER);
        sides.put(mob(h, EntityTypes.WOLF, new BlockPos(0, 1, 1), 100), Side.OTHER);
        sides.put(creative, Side.NONE);
        sides.put(stand, Side.NONE);
        sides.put(mob(h, EntityTypes.COW, new BlockPos(1, 1, 1), 100), Side.NONE);
        sides.put(mob(h, EntityTypes.VILLAGER, new BlockPos(1, 1, 1), 100), Side.NONE);
        sides.forEach((one, side) -> h.assertTrue(EdictRules.sideOf(p, one) == side, one.getName().getString() + " is " + side + ", got " + EdictRules.sideOf(p, one)));
        Map<Who, Predicate<Side>> binds = Map.of(Who.ENEMIES, side -> side == Side.FOE, Who.FRIENDS, side -> side == Side.FRIEND,
                Who.EVERYONE, side -> side != Side.NONE, Who.ME, side -> side == Side.ME);
        List<String> news = news(h, p);
        for (Who who : Who.values()) {
            int id = law(h, p, who, JUMPS, "good_luck");
            EdictRules.rest(p, 1);                                          // (speaking it is no deed of the writer's)
            sides.forEach((one, side) -> {
                boolean bound = binds.get(who).test(side);
                h.assertTrue(EdictRules.hasHeard(p, id, one) == bound, who + ": " + one.getName().getString() + (bound ? " has heard it" : " has not"));
                FortuneBars.clear(one);
                news.clear();
                now(p, one, JUMPS);
                h.assertTrue(news.equals(bound ? List.of("kept") : List.of()), who + ": " + one.getName().getString() + (bound ? " is blessed" : " is left alone") + ": " + news);
            });
            Edicts.close(p);
        }
        h.succeed();
    }

    /** Each deed breaks the law about it, and no other law. */
    private static void whens(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        Mob husk = husk(h);
        for (Edicts.When when : Edicts.whens()) {
            law(h, p, Who.ENEMIES, when.id(), "slowed");
            for (Edicts.When other : Edicts.whens()) if (!other.deed().equals(when.deed())) does(p, husk, other.deed());
            h.assertTrue(!isSlow(husk), when.id() + " is not broken by the others");
            does(p, husk, when.deed());
            h.assertTrue(isSlow(husk) && Edicts.standing(p).getFirst().breaches() == 1, "Whoever " + when.they() + " breaks it");
            husk.removeAllEffects();
            Edicts.close(p);
        }
        h.succeed();
    }

    /** What each Then does to a foe. */
    private static void thens(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        double more = SpindleTuning.EDICT_EVERYONE;
        Map<String, Predicate<Mob>> done = Map.of(
                "hurt", one -> has(one, 50 - hurt(1)),
                "thrown", one -> one.getDeltaMovement().horizontalDistance() > .5 && Deeds.isThrown(one),
                "silenced", Silence::isSilenced,
                "slowed", one -> one.getEffect(MobEffects.SLOWNESS) instanceof MobEffectInstance slow && slow.getAmplifier() == SpindleTuning.EDICT_SLOW
                        && slow.getDuration() == SpindleTuning.EDICT_SLOW_TICKS,
                "healed", one -> has(one, 50 + SpindleTuning.EDICT_HEAL * more),
                "thread", one -> FateThreads.count(p, one) == SpindleTuning.EDICT_THREADS,
                "bad_luck", one -> Misfortune.level(one) == SpindleTuning.EDICT_MISFORTUNE && FortuneBars.get(one, FortuneBars.Bar.HEX) > 0,
                "good_luck", one -> FortuneBars.get(one, FortuneBars.Bar.FORTUNE) > 0 && FortuneBars.get(one, FortuneBars.Bar.LUCK) > 0,
                "lightning", one -> has(one, 50),                           // half a second later: its own test
                "not_again", one -> DeedBans.ticksLeft(one, JUMPS) == SpindleTuning.EDICT_BAN_TICKS && !DeedBans.forbids(one, Deeds.RUNS));
        for (Edicts.Then then : Edicts.thens()) {
            Mob husk = husk(h);
            husk.setHealth(50);
            husk.setDeltaMovement(Vec3.ZERO);
            FortuneBars.clear(husk);
            law(h, p, then.harm() ? Who.ENEMIES : Who.EVERYONE, JUMPS, then.id());
            does(p, husk, JUMPS);
            Predicate<Mob> check = done.get(then.id());
            h.assertTrue(check != null && check.test(husk), "It shall " + then.id() + ": health " + husk.getHealth() + ", " + husk.getActiveEffects() + " " + husk.getDeltaMovement());
            h.assertTrue(Edicts.standing(p).getFirst().breaches() == (then.harm() ? 1 : 0), "A blessing is no breach: " + then.id());
            Edicts.close(p);
            husk.discard();
        }
        h.succeed();
    }

    /** It comes later and wherever the breaker is then; not when the writer is gone; and a friend does not burn. */
    private static void lightning(GameTestHelper h) {
        ServerPlayer p = bearer(h), leaves = TestKit.player(h, "edict-leaves", new Vec3(.5, 1, .5));
        ends(h, leaves);
        UniquenessTestKit.give(leaves, U, Hold.HAND, FateSpindle.UNSEALED);
        Mob husk = husk(h), pet = pet(h, p), other = mob(h, EntityTypes.HUSK, new BlockPos(0, 1, 1), 100);
        law(h, p, Who.ENEMIES, JUMPS, "lightning");
        law(h, p, Who.FRIENDS, JUMPS, "lightning");
        law(h, leaves, Who.ENEMIES, Deeds.HEALS, "lightning");
        does(p, husk, JUMPS);
        does(p, pet, JUMPS);
        does(leaves, other, Deeds.HEALS);
        leaves.discard();
        h.assertTrue(has(husk, 100) && has(pet, 100), "Not at once");
        h.runAfterDelay(SpindleTuning.EDICT_BOLT_TICKS + 2, () -> {
            h.assertTrue(husk.getHealth() <= 100 - SpindleTuning.EDICT_BOLT + .05 && husk.isOnFire(), "It strikes and burns: " + husk.getHealth());
            h.assertTrue(has(pet, 100 - SpindleTuning.EDICT_BOLT * SpindleTuning.EDICT_OWN_SHARE) && !pet.isOnFire(), "A friend feels half and does not burn: " + pet.getHealth());
            h.assertTrue(has(other, 100), "And nobody is struck for a law whose writer is gone: " + other.getHealth());
            h.succeed();
        });
    }

    /** Friends and neutral creatures: half, never to death, twice as hard the third time, no Judge, and nobody turns on anybody. */
    private static void ownSide(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        Wolf pet = pet(h, p);
        Mob golem = mob(h, EntityTypes.IRON_GOLEM, new BlockPos(1, 1, 2), 100);
        List<String> news = news(h, p);
        law(h, p, Who.FRIENDS, JUMPS, "hurt");
        does(p, pet, JUMPS);
        double once = hurt(SpindleTuning.EDICT_OWN_SHARE), left = 100 - once;
        h.assertTrue(has(pet, left) && pet.invulnerableTime == 0, "Half of it, and it is no blow that makes them safe from the next: " + pet.getHealth());
        does(p, pet, JUMPS);
        does(p, pet, JUMPS);
        left -= once * (1 + SpindleTuning.EDICT_THIRD);
        h.assertTrue(has(pet, left) && news.equals(List.of("written 0", "broken 1", "broken 2", "broken 3")), "Twice as hard the third time, and no Judge: " + pet.getHealth() + " " + news);
        does(p, pet, JUMPS);
        h.assertTrue(has(pet, left - once) && news.getLast().equals("broken 1"), "Then from the start");
        pet.setHealth(2);
        for (int i = 0; i < 3; i++) does(p, pet, JUMPS);
        h.assertTrue(pet.isAlive() && pet.getHealth() >= .99f, "It never kills one of theirs: " + pet.getHealth());
        h.assertTrue(pet.getTarget() == null && pet.getLastHurtByMob() == null, "Who holds it against nobody");

        Edicts.close(p);
        law(h, p, Who.EVERYONE, JUMPS, "hurt");
        once = hurt(SpindleTuning.EDICT_EVERYONE);
        for (int i = 0; i < 3; i++) does(p, golem, JUMPS);
        h.assertTrue(has(golem, 100 - once * (2 + SpindleTuning.EDICT_THIRD)), "A golem in full, twice as hard at last, and no Judge: " + golem.getHealth());
        h.assertTrue(golem.getTarget() == null && golem.getLastHurtByMob() == null, "And it blames nobody either");
        h.succeed();
    }

    /** Everyone's law is a third stronger, a boss feels half, and the strong resist. */
    private static void strength(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        Mob husk = husk(h), boss = mob(h, EntityTypes.HUSK, new BlockPos(0, 1, 1), 1000), strong = husk(h);
        BeyonderMobs.make(strong, "Justiciar", 0);
        h.assertTrue(TestKit.near(breach(p, husk, Who.ENEMIES, 1).strength, 1) && TestKit.near(breach(p, husk, Who.EVERYONE, 1).strength, 4 / 3f), "A third more for everyone");
        h.assertTrue(TestKit.near(breach(p, strong, Who.ENEMIES, 1).strength, SpindleTuning.EDICT_GAP_LEAST), "Far above the writer: half");
        h.assertTrue(TestKit.near(breach(p, husk, Who.ENEMIES, 2).strength, 2), "And twice as hard is twice as hard");
        h.assertTrue(breach(p, husk, Who.ENEMIES, 1).length(200) == 200 && breach(p, boss, Who.ENEMIES, 1).length(200) == 100, "A boss is held half as long");
        h.assertTrue(breach(p, husk, Who.ENEMIES, 9).length(200) == 300 && breach(p, husk, Who.ENEMIES, 1).length(1) == 1, "Never more than half again");
        breach(p, boss, Who.ENEMIES, 1).harm(100);
        breach(p, husk, Who.ENEMIES, 1).harm(10);
        h.assertTrue(has(boss, 1000 - 100 * SpindleTuning.EDICT_BOSS) && has(husk, 90), "And hurt half as much: " + boss.getHealth());
        h.assertTrue(husk.invulnerableTime == 0, "No blow is lost on it afterwards");
        h.succeed();
    }

    private static Breach breach(ServerPlayer p, LivingEntity on, Who who, float harder) {
        return new Breach(p, on, null, p.level(), new Edict(who, JUMPS, "hurt"), Edicts.when(JUMPS), Edicts.then("hurt"), EdictRules.sideOf(p, on), 1, harder);
    }

    // =========================
    // What counts
    // =========================

    /** One creature breaks one law once in two seconds, a boss once in four. Each law counts for itself. */
    private static void pause(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        Mob husk = husk(h), other = husk(h), boss = mob(h, EntityTypes.HUSK, new BlockPos(0, 1, 1), 1000);
        List<String> news = news(h, p);
        law(h, p, Who.ENEMIES, JUMPS, "slowed");
        does(p, husk, JUMPS);
        now(p, husk, JUMPS);
        EdictRules.rest(p, SpindleTuning.EDICT_PAUSE - 1);
        now(p, husk, JUMPS);
        h.assertTrue(news.equals(List.of("written 0", "broken 1")), "Once: " + news);
        EdictRules.rest(p, 1);
        now(p, husk, JUMPS);
        now(p, other, JUMPS);
        h.assertTrue(news.equals(List.of("written 0", "broken 1", "broken 2", "broken 1")), "Then again, and another one's count is its own: " + news);
        does(p, boss, JUMPS);
        EdictRules.rest(p, SpindleTuning.EDICT_PAUSE_BOSS - 1);
        now(p, boss, JUMPS);
        h.assertTrue(news.size() == 5, "A boss waits longer: " + news);
        news.clear();
        law(h, p, Who.ENEMIES, JUMPS, "bad_luck");
        does(p, husk, JUMPS);
        h.assertTrue(news.equals(List.of("written 1", "broken 3", "broken 1")), "One deed can break two laws, each with its own count: " + news);
        h.succeed();
    }

    /** Behind a wall nobody hears it, unless they are near enough or hunting. Heard once it holds, wall or no wall. */
    private static void heardOnly(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        Mob behind = mob(h, EntityTypes.HUSK, new BlockPos(1, 1, 2), 100), hunter = mob(h, EntityTypes.HUSK, new BlockPos(1, 1, 2), 100);
        hunter.setTarget(p);
        for (int x = 0; x < 3; x++) for (int y = 1; y < 3; y++) TestKit.setBlock(h, new BlockPos(x, y, 1), Blocks.STONE.defaultBlockState());
        double near = SpindleTuning.EDICT_HEARD;
        int looks = SpindleTuning.EDICT_LOOKS;
        SpindleTuning.EDICT_HEARD = .5;
        SpindleTuning.EDICT_LOOKS = 1;
        try {
            int id = law(h, p, Who.ENEMIES, JUMPS, "slowed");
            h.assertTrue(!p.hasLineOfSight(behind) && !EdictRules.hasHeard(p, id, behind), "Who does not see them has not heard it");
            h.assertTrue(EdictRules.hasHeard(p, id, hunter), "But who hunts them has");
            does(p, behind, JUMPS);
            h.assertTrue(!isSlow(behind), "And is not bound");
            for (int x = 0; x < 3; x++) for (int y = 1; y < 3; y++) TestKit.setBlock(h, new BlockPos(x, y, 1), Blocks.AIR.defaultBlockState());
            Mob second = mob(h, EntityTypes.HUSK, new BlockPos(0, 1, 2), 100);
            small(() -> EdictRules.settle(p));
            h.assertTrue(EdictRules.hasHeard(p, id, behind) != EdictRules.hasHeard(p, id, second), "In plain sight now, but only one is looked for at a time");
            small(() -> EdictRules.settle(p));
            h.assertTrue(EdictRules.hasHeard(p, id, behind) && EdictRules.hasHeard(p, id, second), "And everybody has their turn");
            for (int x = 0; x < 3; x++) for (int y = 1; y < 3; y++) TestKit.setBlock(h, new BlockPos(x, y, 1), Blocks.STONE.defaultBlockState());
            does(p, behind, JUMPS);
            h.assertTrue(isSlow(behind), "What was heard stays heard");
            behind.removeAllEffects();
            Vec3 away = p.position().add(SMALL + 2, 0, 0);
            behind.setPos(away.x, away.y, away.z);
            does(p, behind, JUMPS);
            h.assertTrue(!isSlow(behind), "But out of its reach it is no law");
        } finally {
            SpindleTuning.EDICT_HEARD = near;
            SpindleTuning.EDICT_LOOKS = looks;
        }
        h.succeed();
    }

    /** One that is never seen does not keep the others from being looked for. */
    private static void seenInTurn(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        for (int x = 0; x < 3; x++) for (int y = 1; y < 3; y++) TestKit.setBlock(h, new BlockPos(x, y, 1), Blocks.STONE.defaultBlockState());
        List<Mob> all = new ArrayList<>();
        for (int i = 0; i < 3; i++) all.add(mob(h, EntityTypes.HUSK, new BlockPos(i, 1, 2), 100));
        Mob seen = mob(h, EntityTypes.HUSK, new BlockPos(0, 1, 0), 100);
        double near = SpindleTuning.EDICT_HEARD;
        int looks = SpindleTuning.EDICT_LOOKS;
        SpindleTuning.EDICT_HEARD = .5;
        SpindleTuning.EDICT_LOOKS = 1;
        try {
            int id = law(h, p, Who.ENEMIES, JUMPS, "slowed");
            for (int i = 0; i < 3; i++) small(() -> EdictRules.settle(p));
            h.assertTrue(EdictRules.hasHeard(p, id, seen) && all.stream().noneMatch(one -> EdictRules.hasHeard(p, id, one)), "Four looks, one at each of them");
        } finally {
            SpindleTuning.EDICT_HEARD = near;
            SpindleTuning.EDICT_LOOKS = looks;
        }
        h.succeed();
    }

    private static final Set<UUID> SHELTERED = new HashSet<>();
    /** "writer/one": how often it can slip what this writer does. */
    private static final Map<String, Integer> LOOPHOLES = new HashMap<>();
    private static boolean ruled;

    /** Whoever a shelter keeps out of fields hears nothing and breaks nothing; a loophole is asked last, and only when it is needed. */
    private static void slips(GameTestHelper h) {
        if (!ruled) {
            ruled = true;
            Zone.addShelter((owner, one) -> SHELTERED.contains(one.getUUID()));
            Zone.addEscape((owner, one) -> LOOPHOLES.computeIfPresent(owner.getUUID() + "/" + one.getUUID(), (key, left) -> left - 1) instanceof Integer left && left >= 0);
        }
        ServerPlayer p = bearer(h);
        Mob husk = husk(h);
        UUID it = husk.getUUID();
        String loophole = p.getUUID() + "/" + it;
        h.addCleanup(ok -> {
            SHELTERED.remove(it);
            LOOPHOLES.remove(loophole);
        });
        SHELTERED.add(it);
        int id = law(h, p, Who.ENEMIES, JUMPS, "slowed");
        h.assertTrue(!EdictRules.hasHeard(p, id, husk), "Sheltered it hears nothing");
        SHELTERED.remove(it);
        LOOPHOLES.put(loophole, 1);
        small(() -> EdictRules.settle(p));
        SHELTERED.add(it);
        does(p, husk, JUMPS);
        h.assertTrue(EdictRules.hasHeard(p, id, husk) && !isSlow(husk), "Sheltered later on it is not bound either");
        SHELTERED.remove(it);
        does(p, husk, Deeds.HEALS);
        h.assertTrue(LOOPHOLES.get(loophole) == 1, "None of this has used its loophole up");
        does(p, husk, JUMPS);
        h.assertTrue(!isSlow(husk) && LOOPHOLES.get(loophole) == 0 && Edicts.standing(p).getFirst().breaches() == 0, "It slips the law, once");
        does(p, husk, JUMPS);
        h.assertTrue(isSlow(husk), "And no more");
        h.succeed();
    }

    /** Who comes later hears it with the next look round. What they did before is not counted. */
    private static void heardLate(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        int id = law(h, p, Who.ENEMIES, JUMPS, "slowed");
        Mob late = husk(h);
        does(p, late, JUMPS);
        h.assertTrue(!isSlow(late) && EdictRules.hasHeard(p, id, late), "It jumped, and then it heard");
        now(p, late, JUMPS);
        h.assertTrue(isSlow(late), "From now on it holds");

        Edicts.close(p);
        late.removeAllEffects();
        law(h, p, Who.ENEMIES, Deeds.STILL, "slowed");
        now(p, late, Deeds.STILL);
        EdictRules.rest(p, Deeds.STILL_TICKS - 1);
        now(p, late, Deeds.STILL);
        h.assertTrue(!isSlow(late), "Three seconds that began before the word are no breach");
        EdictRules.rest(p, 1);
        now(p, late, Deeds.STILL);
        h.assertTrue(isSlow(late), "Three seconds after it are");
        h.succeed();
    }

    /** A shield that was up already is no breach, whatever it stops; one that goes up after the word is, once. */
    private static void begunBefore(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        Husk husk = free(h);
        List<String> news = news(h, p);
        husk.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        husk.startUsingItem(InteractionHand.MAIN_HAND);
        h.runAfterDelay(10, () -> {
            law(h, p, Who.ENEMIES, Deeds.BLOCKS, "slowed");
            h.assertTrue(Deeds.isDoing(husk, Deeds.BLOCKS), "Its shield is up");
            now(p, husk, Deeds.BLOCKS);
            h.assertTrue(!isSlow(husk), "And was before the word was spoken");
            husk.stopUsingItem();
            Deeds.forget(husk);
            husk.startUsingItem(InteractionHand.MAIN_HAND);
            small(() -> EdictRules.settle(p));
            h.assertTrue(isSlow(husk) && news.equals(List.of("written 0", "broken 1")), "Raised again it is a breach: " + news);
        });
        h.runAfterDelay(15 + SpindleTuning.EDICT_PAUSE, () -> {
            h.assertTrue(Deeds.isDoing(husk, Deeds.BLOCKS), "Up still");
            now(p, husk, Deeds.BLOCKS);
            h.assertTrue(news.equals(List.of("written 0", "broken 1")), "However many blows it stops, it went up once: " + news);
            h.succeed();
        });
    }

    /** Edicts.broken, for a When that no deed tells. */
    private static void toldByHand(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        Mob husk = husk(h), cow = mob(h, EntityTypes.COW, new BlockPos(0, 1, 1), 100);
        int id = law(h, p, Who.ENEMIES, JUMPS, "slowed");
        h.assertTrue(!Edicts.broken(p, id + 1000, husk, null) && !Edicts.broken(p, id, cow, null) && !Edicts.broken(p, id, p, null), "No such law, nobody it binds");
        Deeds.quietly(() -> h.assertTrue(!Edicts.broken(p, id, husk, null), "Not what is nobody's deed"));
        h.assertTrue(Edicts.broken(p, id, husk, null) && !Edicts.broken(p, id, husk, null), "It counts, once");
        h.assertTrue(!isSlow(husk) && EdictRules.waiting(p) == 1, "The answer comes at the end of the tick");
        small(() -> EdictRules.settle(p));
        h.assertTrue(isSlow(husk) && EdictRules.waiting(p) == 0, "There it is");
        h.succeed();
    }

    // =========================
    // The third time, and the writer
    // =========================

    /** Twice the law answers, the third time the Judge as well. Then the count begins again. */
    private static void third(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        Mob husk = husk(h), weak = husk(h);
        List<String> news = news(h, p);
        law(h, p, Who.ENEMIES, JUMPS, "slowed");
        does(p, husk, JUMPS);
        does(p, husk, JUMPS);
        h.assertTrue(has(husk, 100), "Twice it is only slowed");
        does(p, husk, JUMPS);
        h.assertTrue(has(husk, 100), "The third time her blade is raised: " + husk.getHealth());
        does(p, husk, JUMPS);
        h.assertTrue(news.equals(List.of("written 0", "broken 1", "broken 2", "broken 3", "broken 1")), "And it starts over: " + news);
        h.assertTrue(SpindleFoes.inFight(p), "It was a fight, blow or no blow");
        weak.setHealth(5);
        for (int i = 0; i < 3; i++) does(p, weak, JUMPS);
        h.runAfterDelay(FateSpindleFx.LAW_BLADE_LANDS + 1, () -> {
            h.assertTrue(has(husk, 100 - SpindleTuning.STROKE_DAMAGE), "It comes down once: " + husk.getHealth());
            h.assertTrue(!weak.isAlive(), "What is all but dead ends");
            does(p, weak, JUMPS);
            h.assertTrue(news.size() == 8, "And the dead break no law: " + news);
            h.succeed();
        });
    }

    /** For one boss she comes once in 20 seconds, however many laws it breaks: its count waits for her. */
    private static void thirdBoss(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        Mob boss = mob(h, EntityTypes.HUSK, new BlockPos(1, 1, 1), 1000);
        List<String> news = news(h, p);
        law(h, p, Who.ENEMIES, JUMPS, "slowed");
        for (int i = 0; i < 3; i++) does(p, boss, JUMPS);
        int lands = FateSpindleFx.LAW_BLADE_LANDS + 1;
        h.runAfterDelay(lands, () -> {
            float left = boss.getHealth();
            h.assertTrue(left < 1000 && left >= 1000 * (1 - SpindleTuning.STROKE_BOSS_SHARE) - 1, "One stroke, and no more than its share: " + left);
            for (int i = 0; i < 4; i++) does(p, boss, JUMPS);
            h.runAfterDelay(lands, () -> {
                h.assertTrue(boss.getHealth() == left, "Not again so soon: " + boss.getHealth());
                Timers.clear(boss, EdictRules.JUDGED);
                does(p, boss, JUMPS);
                h.assertTrue(news.equals(List.of("written 0", "broken 1", "broken 2", "broken 3", "broken 1", "broken 2", "broken 3", "broken 4", "broken 5")), "And then for all of it: " + news);
                does(p, boss, JUMPS);
                h.assertTrue(news.getLast().equals("broken 1"), "From the start again");
                h.runAfterDelay(lands, () -> {
                    h.assertTrue(boss.getHealth() < left && boss.isAlive(), "She came again: " + boss.getHealth());
                    h.succeed();
                });
            });
        });
    }

    /** What the writer breaks themself costs them the answer and their health besides, never the last of it, and the third time it is undone. */
    private static void bindsWriter(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        List<String> news = news(h, p);
        float price = p.getMaxHealth() * SpindleTuning.EDICT_OWN_PRICE;
        law(h, p, Who.EVERYONE, JUMPS, "slowed");
        now(p, p, JUMPS);
        h.assertTrue(!isSlow(p) && p.getHealth() == p.getMaxHealth(), "To speak it is no breach of it");
        does(p, p, JUMPS);
        h.assertTrue(isSlow(p) && has(p, 20 - price), "Slowed, and it costs them: " + p.getHealth());
        does(p, p, JUMPS);
        h.assertTrue(Edicts.standing(p).size() == 1, "Twice it stands");
        does(p, p, JUMPS);
        h.assertTrue(Edicts.standing(p).isEmpty() && has(p, 20 - 3 * price), "The third time it is undone: " + p.getHealth());
        h.assertTrue(news.equals(List.of("written 0", "broken 1", "broken 2", "broken 3", "ended UNMADE")), "Told in that order: " + news);

        p.setHealth(1);
        law(h, p, Who.EVERYONE, JUMPS, "hurt");
        does(p, p, JUMPS);
        h.assertTrue(p.isAlive() && p.getHealth() >= .5f, "Their own law never kills them: " + p.getHealth());
        Edicts.close(p);
        p.setHealth(10);
        law(h, p, Who.ME, JUMPS, "healed");
        does(p, p, JUMPS);
        h.assertTrue(has(p, 10 + SpindleTuning.EDICT_HEAL) && Edicts.standing(p).getFirst().breaches() == 0, "A blessing costs nothing: " + p.getHealth());
        h.succeed();
    }

    /** Whoever is spared the prices is not bound by their own harm, only blessed. */
    private static void sparesWriter(GameTestHelper h) {
        h.assertTrue(U.drawbacks().contains(Edicts.PRICE) && Edicts.PRICE.appliesAt(FateSpindle.UNSEALED) && !Edicts.PRICE.appliesAt(FateSpindle.SEALED)
                && !Edicts.PRICE.describe().getString().isBlank(), "The price is on the spindle, unsealed");
        ServerPlayer p = bearer(h);
        p.setGameMode(GameType.CREATIVE);
        List<String> news = news(h, p);
        law(h, p, Who.EVERYONE, JUMPS, "slowed");
        does(p, p, JUMPS);
        h.assertTrue(!isSlow(p) && p.getHealth() == p.getMaxHealth() && news.equals(List.of("written 0")), "Creative: not bound: " + news);
        Edicts.close(p);
        news.clear();
        law(h, p, Who.ME, JUMPS, "good_luck");
        does(p, p, JUMPS);
        h.assertTrue(news.equals(List.of("written 0", "kept")), "But blessed: " + news);
        h.succeed();
    }

    // =========================
    // Nothing goes round
    // =========================

    /** What a law does breaks no law, not itself and not another, at once or later. */
    private static void noCircles(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        Mob husk = husk(h);
        List<String> news = news(h, p);
        husk.setHealth(50);
        law(h, p, Who.EVERYONE, Deeds.HEALS, "healed");
        law(h, p, Who.EVERYONE, Deeds.STRIKES, "hurt");
        law(h, p, Who.EVERYONE, Deeds.STRIKES, "healed");
        EdictRules.rest(p, 1);
        news.clear();
        Deeds.forget(husk);
        husk.heal(1);
        h.assertTrue(EdictRules.waiting(p) == 1 && has(husk, 51), "Really healed, and told");
        small(() -> EdictRules.settle(p));
        double health = 51 + SpindleTuning.EDICT_HEAL * SpindleTuning.EDICT_EVERYONE;
        h.assertTrue(news.equals(List.of("kept")) && has(husk, health) && EdictRules.waiting(p) == 0, "The healing it gives heals nobody again: " + news + " " + husk.getHealth());

        news.clear();
        EdictRules.rest(p, SpindleTuning.EDICT_PAUSE_BOSS);
        Timers.clear(husk, EdictThens.MENDED);                              // (that much later it can be healed again)
        Deeds.forget(husk);
        hit(husk, p, 1);
        float before = p.getHealth();
        small(() -> EdictRules.settle(p));
        h.assertTrue(news.equals(List.of("broken 1", "kept")) && EdictRules.waiting(p) == 0, "It struck: hurt for it and healed for it, and that is all: " + news);
        h.assertTrue(p.getHealth() == before, "The law strikes in the writer's name, but it is no blow of theirs: " + p.getHealth());
        h.succeed();
    }

    /** Two writers whose laws would hurt each other for hurting each other. */
    private static void twoWriters(GameTestHelper h) {
        ServerPlayer p = bearer(h), q = TestKit.player(h, "edict-second", new Vec3(.5, 1, 1.5));
        ends(h, q);
        UniquenessTestKit.give(q, U, Hold.HAND, FateSpindle.UNSEALED);
        Mob husk = husk(h);
        List<String> ofP = news(h, p), ofQ = news(h, q);
        for (ServerPlayer one : List.of(p, q)) {
            law(h, one, Who.EVERYONE, Deeds.STRIKES, "hurt");
            law(h, one, Who.EVERYONE, Deeds.STRIKES, "lightning");
            EdictRules.rest(one, 1);
        }
        ofP.clear();
        ofQ.clear();
        hit(husk, p, 1);
        for (int i = 0; i < 3; i++) for (ServerPlayer one : List.of(p, q)) small(() -> EdictRules.settle(one));
        h.assertTrue(ofP.equals(List.of("broken 1", "broken 1")) && ofQ.equals(List.of("broken 1", "broken 1")), "One blow, one answer from each of the four laws: " + ofP + ", " + ofQ);
        h.assertTrue(has(husk, 100 - 2 * hurt(SpindleTuning.EDICT_EVERYONE)), "Hurt twice: " + husk.getHealth());
        h.runAfterDelay(SpindleTuning.EDICT_BOLT_TICKS + 3, () -> {
            h.assertTrue(husk.getHealth() < 100 - 2 * hurt(SpindleTuning.EDICT_EVERYONE) - SpindleTuning.EDICT_BOLT, "Struck by lightning, too: " + husk.getHealth());
            h.assertTrue(ofP.size() == 2 && ofQ.size() == 2 && EdictRules.waiting(p) == 0 && EdictRules.waiting(q) == 0, "And for that nobody pays either: " + ofP + ", " + ofQ);
            h.succeed();
        });
    }

    /** So many answers in one tick, the rest in the next ones, and none twice. */
    private static void many(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        List<Mob> herd = new ArrayList<>();
        for (int i = 0; i < 5; i++) herd.add(husk(h));
        List<String> news = news(h, p);
        law(h, p, Who.ENEMIES, JUMPS, "slowed");
        int answers = SpindleTuning.EDICT_ANSWERS, most = SpindleTuning.EDICT_WAITING;
        SpindleTuning.EDICT_ANSWERS = 2;
        SpindleTuning.EDICT_WAITING = 4;
        try {
            for (Mob one : herd) Deeds.tell(one, JUMPS, null);
            h.assertTrue(EdictRules.waiting(p) == 4, "What is too much is let go: " + EdictRules.waiting(p));
            herd.get(1).discard();
            for (int left : List.of(2, 0)) {
                small(() -> EdictRules.settle(p));
                h.assertTrue(EdictRules.waiting(p) == left, "Two in a tick: " + EdictRules.waiting(p));
            }
        } finally {
            SpindleTuning.EDICT_ANSWERS = answers;
            SpindleTuning.EDICT_WAITING = most;
        }
        h.assertTrue(news.equals(List.of("written 0", "broken 1", "broken 1", "broken 1")), "Each once, and none for the one that is gone: " + news);
        h.succeed();
    }

    // =========================
    // Endings
    // =========================

    /** Every way a law ends: told once, everything of it gone, and nothing answers any more. */
    private static void ends(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        Mob husk = husk(h);
        ItemStack spindle = p.getMainHandItem().copy();
        List<String> news = news(h, p);
        Map<Edicts.End, Runnable> ways = new LinkedHashMap<>();
        ways.put(Edicts.End.TIME, () -> EdictRules.rest(p, SpindleTuning.EDICT_LASTS));
        ways.put(Edicts.End.STRUCK_OUT, () -> Edicts.close(p));
        ways.put(Edicts.End.TORN, () -> h.assertTrue(Zone.closeNear(p.level(), p.position(), 1, owner -> owner == p) == 1, "One zone for all of them"));
        ways.put(Edicts.End.SEALED, () -> U.setMode(p.getMainHandItem(), FateSpindle.SEALED));
        ways.put(Edicts.End.PUT_AWAY, () -> p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
        ways.put(Edicts.End.DEATH, () -> FateSpindle.end(p, FateSpindle.End.DEATH));
        ways.put(Edicts.End.LOGOUT, () -> FateSpindle.end(p, FateSpindle.End.LOGOUT));
        ways.put(Edicts.End.DIMENSION, () -> FateSpindle.end(p, FateSpindle.End.DIMENSION));
        ways.forEach((why, happens) -> {
            law(h, p, Who.EVERYONE, JUMPS, "slowed");
            law(h, p, Who.ENEMIES, JUMPS, "bad_luck");
            news.clear();
            Deeds.forget(husk);
            Deeds.tell(husk, JUMPS, null);
            happens.run();
            small(() -> EdictRules.settle(p));
            h.assertTrue(news.equals(List.of("ended " + why, "ended " + why)), why + " is told once for each, and nothing else: " + news);
            h.assertTrue(Edicts.standing(p).isEmpty() && !Zone.isOpen(p, EdictRules.ZONE) && EdictRules.waiting(p) == 0, why + ": nothing is left of them");
            does(p, husk, JUMPS);
            h.assertTrue(!isSlow(husk) && news.size() == 2, why + ": and nobody answers for it");
            p.setItemInHand(InteractionHand.MAIN_HAND, spindle.copy());
        });
        for (FateSpindle.End why : FateSpindle.End.values()) h.assertTrue(Edicts.End.valueOf(why.name()) != null, "Each end of the spindle's is one of a law's: " + why);

        // out of a fight or not, a page that opened before is worth nothing now
        U.setMode(p.getMainHandItem(), FateSpindle.SEALED);
        h.assertTrue(Edicts.refusal(p, new Edict(Who.ENEMIES, JUMPS, "slowed")) != null, "Sealed there is no new one");
        h.succeed();
    }

    /** What makes the fields of others age ages the laws; the last word keeps the zone open for all. */
    private static void worn(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        List<String> news = news(h, p);
        law(h, p, Who.ENEMIES, JUMPS, "slowed");
        EdictRules.rest(p, 500);
        law(h, p, Who.ENEMIES, JUMPS, "hurt");
        Zone.ageNear(p.level(), p.position(), 1, owner -> owner == p, 200);
        small(() -> EdictRules.settle(p));
        List<Integer> left = Edicts.standing(p).stream().map(Edicts.Standing::ticksLeft).toList();
        h.assertTrue(left.equals(List.of(SpindleTuning.EDICT_LASTS - 700, SpindleTuning.EDICT_LASTS - 200)), "Both are older by as much: " + left);
        small(() -> EdictRules.settle(p));
        h.assertTrue(Edicts.standing(p).getLast().ticksLeft() == SpindleTuning.EDICT_LASTS - 200, "Counted once");
        EdictRules.rest(p, SpindleTuning.EDICT_LASTS - 700);
        small(() -> EdictRules.settle(p));
        h.assertTrue(Edicts.standing(p).size() == 1 && Zone.isOpen(p, EdictRules.ZONE), "The older one is over, the younger one stands");
        Zone.ageNear(p.level(), p.position(), 1, owner -> owner == p, 10000);
        h.assertTrue(Edicts.standing(p).isEmpty() && news.equals(List.of("written 0", "written 1", "ended TIME", "ended TORN")), "Worn through: " + news);

        // a zone that is half worn already lasts as long as a new law needs
        law(h, p, Who.ENEMIES, JUMPS, "slowed");
        Zone.ageNear(p.level(), p.position(), 1, owner -> owner == p, 600);
        small(() -> EdictRules.settle(p));
        law(h, p, Who.ENEMIES, JUMPS, "hurt");
        Zone.ageNear(p.level(), p.position(), 1, owner -> owner == p, 700);
        for (int i = 0; i < 2; i++) small(() -> EdictRules.settle(p));
        List<Edicts.Standing> stands = Edicts.standing(p);
        h.assertTrue(stands.size() == 1 && stands.getFirst().ticksLeft() == SpindleTuning.EDICT_LASTS - 700 && Zone.isOpen(p, EdictRules.ZONE), "The new law stands on: " + stands);

        // what was worn right before a word is spoken is not taken from that one
        Zone.ageNear(p.level(), p.position(), 1, owner -> owner == p, 100);
        law(h, p, Who.ENEMIES, JUMPS, "thrown");
        List<Integer> last = Edicts.standing(p).stream().map(Edicts.Standing::ticksLeft).toList();
        h.assertTrue(last.equals(List.of(SpindleTuning.EDICT_LASTS - 800, SpindleTuning.EDICT_LASTS)), "Only the older one is worn: " + last);
        h.succeed();
    }

    /** Put into the bag the laws go on, at half strength. */
    private static void dormant(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        Mob husk = husk(h);
        law(h, p, Who.ENEMIES, JUMPS, "hurt");
        does(p, husk, JUMPS);
        h.assertTrue(has(husk, 100 - hurt(1)), "In the hand: " + husk.getHealth());
        p.getInventory().setItem(20, p.getMainHandItem().copy());
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        does(p, husk, JUMPS);
        h.assertTrue(Edicts.standing(p).size() == 1 && has(husk, 100 - hurt(1 + SpindleTuning.CARRIED_POWER)), "In the bag it stands, at half: " + husk.getHealth());
        h.succeed();
    }

    // =========================
    // By itself
    // =========================

    /** A real blow is told by the game, and answered at the end of that tick, not inside the blow. */
    private static void realBlow(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        Mob husk = husk(h);
        List<String> news = news(h, p);
        law(h, p, Who.ENEMIES, Deeds.STRIKES, "slowed");
        float before = p.getHealth();
        hit(husk, p, 2);
        h.assertTrue(p.getHealth() < before && !isSlow(husk) && EdictRules.waiting(p) == 1, "The blow lands first");
        h.runAfterDelay(2, () -> {
            h.assertTrue(isSlow(husk) && news.equals(List.of("written 0", "broken 1")), "Then the law answers: " + news);
            h.assertTrue(Deeds.isExcused(husk), "And it reels");
            h.succeed();
        });
    }

    /** Standing still is looked for only because a law asks for it. */
    private static void realStand(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        Husk husk = free(h);
        List<String> news = news(h, p);
        h.runAfterDelay(5, () -> law(h, p, Who.ENEMIES, Deeds.STILL, "bad_luck"));
        h.runAfterDelay(5 + Deeds.STILL_TICKS / 2, () -> h.assertTrue(news.equals(List.of("written 0")), "Not for long enough yet: " + news));
        h.runAfterDelay(10 + Deeds.STILL_TICKS * 3 / 2, () -> {
            h.assertTrue(news.equals(List.of("written 0", "broken 1")) && Misfortune.level(husk) > 0, "Three seconds on one spot: " + news);
            h.succeed();
        });
    }
}
