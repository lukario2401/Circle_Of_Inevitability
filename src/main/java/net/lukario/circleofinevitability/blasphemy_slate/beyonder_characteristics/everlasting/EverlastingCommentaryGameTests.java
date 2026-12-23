package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Friends;
import net.lukario.circleofinevitability.combat.Intentions;
import net.lukario.circleofinevitability.combat.Performance;
import net.lukario.circleofinevitability.combat.Remarks;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Bleeding;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Resonance;
import net.lukario.circleofinevitability.status.Slumber;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingInitiationGameTests.lookAt;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingInitiationGameTests.loses;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingInitiationGameTests.mob;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingInitiationGameTests.player;

/** Key 2, and the helpers behind it (Intentions, Remarks). Run: ./gradlew runGameTestServer -PonlyTests=everlasting_* */
public final class EverlastingCommentaryGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("everlasting_intentions", () -> EverlastingCommentaryGameTests::intentions);
        FUNCTIONS.register("everlasting_remarks", () -> EverlastingCommentaryGameTests::remarks);
        FUNCTIONS.register("everlasting_remark", () -> EverlastingCommentaryGameTests::remark);
        FUNCTIONS.register("everlasting_praise", () -> EverlastingCommentaryGameTests::praise);
        FUNCTIONS.register("everlasting_critique", () -> EverlastingCommentaryGameTests::critique);
        FUNCTIONS.register("everlasting_running_commentary", () -> EverlastingCommentaryGameTests::runningCommentary);
        FUNCTIONS.register("everlasting_review", () -> EverlastingCommentaryGameTests::review);
    }

    private EverlastingCommentaryGameTests() {}

    private static AbilityWheel.Result cast(ServerPlayer p, String key) {
        return EverlastingInitiationGameTests.cast(p, Everlasting.COMMENTARY, key);
    }

    // =========================
    // The helpers
    // =========================

    private static void intentions(GameTestHelper h) {
        ServerPlayer p = player(h, 8, 1.5, 0.5);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.5, 100);
        h.assertTrue(Intentions.of(husk, sl).kind() == Intentions.Kind.WANDER, "Nothing on its mind: " + Intentions.of(husk, sl));
        h.assertTrue(EverlastingCommentary.read(p, sl) == 0, "Nobody means them");

        husk.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOW));
        husk.startUsingItem(InteractionHand.MAIN_HAND);
        Intentions.Intent draws = Intentions.of(husk, sl);
        h.assertTrue(draws.kind() == Intentions.Kind.SHOOT && draws.underWay() && Intentions.preparing(husk, sl) == null, "It draws a bow: " + draws);
        Intentions.breakOff(husk, sl, 0);
        h.assertTrue(!husk.isUsingItem(), "Broken off");

        h.assertTrue(Performance.of(husk, "everlasting_test").finale(40).start(), "It performs");
        h.assertTrue(Intentions.preparing(husk, sl) != null && Intentions.advice(p, husk, sl).contains("Interrupt"), "It prepares something: " + Intentions.advice(p, husk, sl));
        Intentions.breakOff(husk, sl, 0);
        h.assertTrue(Performance.of(husk) == null && Intentions.preparing(husk, sl) == null, "And that comes to nothing");

        Fear.apply(husk, p, 100);
        h.assertTrue(Intentions.of(husk, sl).kind() == Intentions.Kind.FLEE && Intentions.of(husk, sl).means(p), "It wants to get away from them");
        Fear.end(husk);
        Slumber.put(husk, 100, Slumber.Kind.SLEEP);
        h.assertTrue(Intentions.of(husk, sl).what().equals("asleep"), "It sleeps");

        Creeper creeper = mob(h, EntityTypes.CREEPER, 0.7, 2.5, 100);
        creeper.setSwellDir(1);
        h.assertTrue(Intentions.of(creeper, sl).kind() == Intentions.Kind.BURST && Intentions.preparing(creeper, sl) != null, "A burning fuse");
        Intentions.breakOff(creeper, sl, 20);
        h.assertTrue(creeper.getSwellDir() < 0, "It goes out");
        h.succeed();
    }

    private static void remarks(GameTestHelper h) {
        ServerPlayer p = player(h, 8, 1.5, 0.5);
        ServerLevel sl = h.getLevel();
        Mob pig = mob(h, EntityTypes.PIG, 1.5, 2.5, 100);
        Remarks list = Remarks.create()
                .add("plain", (speaker, target, level) -> true, (speaker, target, level, strength) -> {}, "a")
                .add("light", 10, (speaker, target, level) -> true, (speaker, target, level, strength) -> {}, "b")
                .add("never", 500, (speaker, target, level) -> false, (speaker, target, level, strength) -> {}, "c")
                .addFirst("first", (speaker, target, level) -> target == pig, (speaker, target, level, strength) -> target.setHealth(50 * strength), "d");
        h.assertTrue(list.all().getFirst().id().equals("first") && list.all().getLast().id().equals("light"), "The weightiest first");
        h.assertTrue(list.make(p, pig, sl, 0.5f).id().equals("first") && pig.getHealth() == 25, "Said and done");
        h.assertTrue(list.make(p, pig, sl, 1).id().equals("plain") && list.make(p, pig, sl, 1).id().equals("light"), "Never one of the last two");
        h.assertTrue(list.make(p, pig, sl, 1).id().equals("first"), "Then again");
        h.assertTrue(Remarks.create().make(p, pig, sl, 1) == null, "Nothing to say");
        Remarks.note(pig, Remarks.Deed.MISSED);
        h.assertTrue(Remarks.lately(pig, Remarks.Deed.MISSED, 5) && !Remarks.lately(pig, Remarks.Deed.SHOT, 5), "What it did lately");
        h.succeed();
    }

    // =========================
    // Remark, Praise
    // =========================

    private static void remark(GameTestHelper h) {
        ServerPlayer p = player(h, 8, 1.5, 0.5);
        ServerLevel sl = h.getLevel();
        Mob pig = mob(h, EntityTypes.PIG, 1.5, 2.5, 100), husk = mob(h, EntityTypes.HUSK, 0.7, 2.5, 100);
        pig.setHealth(30);
        lookAt(p, pig);
        float lost = loses(pig, () -> h.assertTrue(cast(p, "remark") == AbilityWheel.Result.DONE, "Remark"));
        h.assertTrue(Bleeding.isBleeding(pig) && TestKit.near(lost, 6, 0.01) && TestKit.near(Resonance.of(p, pig), 15, 0.01), "It is bleeding out: " + lost + ", " + Resonance.of(p, pig));
        String next = EverlastingCommentary.remark(p, pig, sl).id();
        h.assertTrue(!next.equals("wounded"), "Not twice: " + next);

        husk.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        h.assertTrue(EverlastingCommentary.remark(p, husk, sl).id().equals("armed") && husk.getMainHandItem().isEmpty(), "It lets go of its sword");
        Creeper creeper = mob(h, EntityTypes.CREEPER, 2.3, 2.5, 100);
        creeper.setSwellDir(1);
        h.assertTrue(EverlastingCommentary.remark(p, creeper, sl).id().equals("casts") && creeper.getSwellDir() < 0, "Broken off");
        h.runAfterDelay(50, () -> {
            h.assertTrue(husk.getMainHandItem().is(Items.IRON_SWORD), "And takes it up again");
            h.succeed();
        });
    }

    private static void praise(GameTestHelper h) {
        ServerPlayer p = player(h, 8, 1.5, 0.5);
        ServerLevel sl = h.getLevel();
        p.setXRot(-90);
        p.setHealth(6);
        h.assertTrue(cast(p, "praise") == AbilityWheel.Result.DONE && p.hasEffect(MobEffects.REGENERATION) && p.getEffect(MobEffects.REGENERATION).getAmplifier() == 0, "Hurt: they heal");
        p.removeAllEffects();
        p.setHealth(p.getMaxHealth());
        Remarks.note(p, Remarks.Deed.STRUCK);
        SoulCore.setSequence(p, 5);
        h.assertTrue(EverlastingCommentary.praise(p, p, sl).id().equals("strikes") && p.getEffect(MobEffects.STRENGTH).getAmplifier() == 1, "Striking: stronger, twice as much from Sequence 5");
        Remarks.note(p, Remarks.Deed.SHOT);
        h.assertTrue(EverlastingCommentary.praise(p, p, sl).id().equals("shoots") && EverlastingCommentary.praise(p, p, sl).id().equals("shoots"), "Praise may be repeated");
        h.succeed();
    }

    // =========================
    // Critique, Running Commentary, Review
    // =========================

    private static void critique(GameTestHelper h) {
        ServerPlayer p = player(h, 8, 1.5, 0.5), friend = player(h, 10, 0.5, 0.5);
        ServerLevel sl = h.getLevel();
        Friends.add(p, friend.getUUID(), friend.getName().getString(), true);
        h.addCleanup(ok -> Friends.remove(p, friend.getUUID()));
        h.assertTrue(cast(p, "critique") == AbilityWheel.Result.REFUSED, "Nothing has hit them");
        float ownBefore = loses(p, () -> p.hurt(sl.damageSources().fall(), 5)), before = loses(friend, () -> friend.hurt(sl.damageSources().fall(), 5));
        h.assertTrue(EverlastingCommentary.lastTaken(p, sl) == EverlastingCommentary.Blow.FALL && cast(p, "critique") == AbilityWheel.Result.DONE, "The last blow a friend took");
        friend.setHealth(friend.getMaxHealth());
        p.setHealth(p.getMaxHealth());
        float now = loses(friend, () -> friend.hurt(sl.damageSources().fall(), 5)), own = loses(p, () -> p.hurt(sl.damageSources().fall(), 5));
        h.assertTrue(TestKit.near(now, before * 0.6, 0.05) && TestKit.near(own, ownBefore * 0.6, 0.05), "40% less for both: " + before + ", " + now + ", " + own);
        loses(p, () -> p.hurt(sl.damageSources().inFire(), 1));
        h.assertTrue(cast(p, "critique") == AbilityWheel.Result.DONE, "Now fire");
        p.setHealth(p.getMaxHealth());
        own = loses(p, () -> p.hurt(sl.damageSources().fall(), 5));
        h.assertTrue(TestKit.near(own, ownBefore, 0.05), "One kind at a time: " + own);
        SoulCore.setSequence(p, 4);
        h.assertTrue(EverlastingCommentary.critiques(p) == 3, "Three from Sequence 4");
        h.succeed();
    }

    private static void runningCommentary(GameTestHelper h) {
        ServerPlayer p = player(h, 8, 1.5, 0.5);
        ServerLevel sl = h.getLevel();
        Mob pig = mob(h, EntityTypes.PIG, 1.5, 2.5, 100);
        h.assertTrue(cast(p, "running_commentary") == AbilityWheel.Result.DONE && EverlastingCommentary.isCommenting(p), "They begin");
        float had = SoulCore.getSpirituality(p);
        h.assertTrue(EverlastingCommentary.talk(p, sl) && SoulCore.getSpirituality(p) < had && TestKit.near(Resonance.of(p, pig), 4, 0.01), "It sinks in and costs: " + Resonance.of(p, pig));
        h.assertTrue(EverlastingCommentary.warn(p, sl) == 0, "Nothing comes");
        Creeper creeper = mob(h, EntityTypes.CREEPER, 0.7, 2.5, 100);
        creeper.setSwellDir(1);
        h.assertTrue(EverlastingCommentary.warn(p, sl) == 1 && EverlastingCommentary.warn(p, sl) == 0, "Told once");
        h.assertTrue(EverlastingCommentary.wasTold(p, sl.damageSources().mobAttack(creeper)) && !EverlastingCommentary.wasTold(p, sl.damageSources().mobAttack(pig)), "Of this one, not of that one");
        SoulCore.setSpiritualityQuietly(p, 0);
        h.assertTrue(!EverlastingCommentary.talk(p, sl) && !EverlastingCommentary.isCommenting(p), "Out of breath");
        cast(p, "running_commentary");
        h.assertTrue(cast(p, "running_commentary") == AbilityWheel.Result.FREE && !EverlastingCommentary.isCommenting(p), "Ended by hand");
        h.succeed();
    }

    private static void review(GameTestHelper h) {
        ServerPlayer p = player(h, 8, 1.5, 0.5);
        Mob pig = mob(h, EntityTypes.PIG, 1.5, 2.5, 100), other = mob(h, EntityTypes.PIG, 0.7, 2.5, 100);
        h.assertTrue(EverlastingCommentary.stars(100) == 1 && EverlastingCommentary.stars(60) == 3 && EverlastingCommentary.stars(0) == 5, "The more it listened, the fewer stars");
        Resonance.set(p, pig, 100);
        lookAt(p, pig);
        float lost = loses(pig, () -> h.assertTrue(cast(p, "review") == AbilityWheel.Result.DONE, "Review"));
        h.assertTrue(TestKit.near(lost, (4 + 25) * 1.5, 0.05) && Resonance.of(p, pig) == 0, "All of it is used: " + lost);
        h.assertTrue(Resonance.of(p, other) == 0, "Nobody is impressed yet");
        pig.setHealth(2);
        cast(p, "review");
        h.assertTrue(!pig.isAlive() && TestKit.near(Resonance.of(p, other), 25, 0.01), "It dies of it: everyone listens: " + Resonance.of(p, other));
        h.succeed();
    }
}
