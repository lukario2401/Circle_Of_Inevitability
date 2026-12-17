package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.EdgeGuard;
import net.lukario.circleofinevitability.combat.HealthTags;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.item.artifacts.door.DoorUniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.StandardMeter;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.HashSet;
import java.util.List;
import java.util.function.Consumer;

/**
 * Real-server checks for the Fool's four always-on passives (Spirit Vision, Clown Body, Underwater Breathing, Faceless)
 * and the shared helpers they are built on (LoseTrack, HealthTags, EdgeGuard). Run with -PfoolPassivesTests.
 *
 * The boons are tried on a stand-in wielder (the Door key, which has no meter and so works at every Sequence), because
 * the Fool's own mask belongs to part 1; fool_passives_wired checks that part 1 registered them.
 */
public final class FoolPassivesGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("fool_passives_gating", () -> FoolPassivesGameTests::gating);
        FUNCTIONS.register("fool_passives_wired", () -> FoolPassivesGameTests::wired);
        FUNCTIONS.register("fool_passives_clown_speed", () -> FoolPassivesGameTests::clownSpeed);
        FUNCTIONS.register("fool_passives_edge_scenes", () -> FoolPassivesGameTests::edgeScenes);
        FUNCTIONS.register("fool_passives_footing", () -> FoolPassivesGameTests::footing);
        FUNCTIONS.register("fool_passives_breathing", () -> FoolPassivesGameTests::breathing);
        FUNCTIONS.register("fool_passives_breathing_keeps_potion", () -> FoolPassivesGameTests::breathingKeepsPotion);
        FUNCTIONS.register("fool_passives_spirit_vision", () -> FoolPassivesGameTests::spiritVision);
        FUNCTIONS.register("fool_passives_faceless_forgets", () -> FoolPassivesGameTests::facelessForgets);
        FUNCTIONS.register("fool_passives_faceless_in_sight", () -> FoolPassivesGameTests::facelessInSight);
        FUNCTIONS.register("fool_passives_faceless_idle", () -> FoolPassivesGameTests::facelessIdle);
        FUNCTIONS.register("fool_passives_lose_track_recognized", () -> FoolPassivesGameTests::loseTrackRecognized);
        FUNCTIONS.register("fool_passives_health_tags", () -> FoolPassivesGameTests::healthTags);
    }
    private FoolPassivesGameTests() {}

    static ServerPlayer player(GameTestHelper h) {
        return TestKit.player(h, "fool-passives-test");
    }

    /** A wielder holding the Door key (no meter: every Sequence is open to it), or holding nothing if !holding. */
    static Wielder wielder(GameTestHelper h, ServerPlayer p, boolean holding) {
        ItemStack key = holding ? new ItemStack(ModItems.DOOR.get()) : ItemStack.EMPTY;
        p.setItemInHand(InteractionHand.MAIN_HAND, key);
        return new Wielder(DoorUniqueness.UNIQUENESS, h.getLevel(), p, key, 0, 0, new CompoundTag());
    }

    // ---------- gating

    /** Each passive belongs to its Sequence, shows the standard gate, and works only while its uniqueness is on them. */
    private static void gating(GameTestHelper h) {
        h.assertTrue(FoolPassives.SPIRIT_VISION.sequence() == 9 && FoolPassives.CLOWN_BODY.sequence() == 8
                && FoolPassives.UNDERWATER_BREATHING.sequence() == 7 && FoolPassives.FACELESS.sequence() == 6,
                "Spirit Vision 9, Clown Body 8, Underwater Breathing 7, Faceless 6");
        List<UniquenessBoon> all = FoolPassives.all();
        h.assertTrue(all.size() == 4 && new HashSet<>(all).size() == 4, "Four different passives");
        ServerPlayer p = player(h);
        for (UniquenessBoon boon : all) {
            FoolPassive passive = (FoolPassive) boon;
            h.assertTrue(passive.minLevel() == StandardMeter.gate(passive.sequence()), "Its tooltip level is the standard gate");
            h.assertTrue(passive.describe() != null && !passive.describe().getString().isEmpty(), "It says what it does");
            h.assertTrue(passive.worksFor(wielder(h, p, true)), "It works while its uniqueness is held");
            h.assertTrue(!passive.worksFor(wielder(h, p, false)), "And not without it");
        }
        h.succeed();
    }

    /** Part 1 registered all four on one uniqueness (the Fool's mask). */
    private static void wired(GameTestHelper h) {
        boolean found = false;
        for (Uniqueness u : Uniqueness.all())
            if (u.boons().containsAll(FoolPassives.all())) found = true;
        h.assertTrue(found, "One uniqueness carries all four Fool passives");
        h.succeed();
    }

    // ---------- Clown Body

    /** The speed bonus comes on with the power and goes away without it; a fall never hurts. */
    private static void clownSpeed(GameTestHelper h) {
        ServerPlayer p = player(h);
        Wielder w = wielder(h, p, true);
        var speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        h.assertTrue(speed != null, "Players have a speed");
        double base = speed.getValue();
        FoolPassives.CLOWN_BODY.second(w);
        h.assertTrue(speed.hasModifier(FoolClownBody.SPEED_ID), "The bonus is on");
        h.assertTrue(speed.getValue() > base, "And they are faster");
        FoolPassives.CLOWN_BODY.second(w);
        h.assertTrue(speed.getValue() > base, "Renewing it does not stack or drop it");
        FoolPassives.CLOWN_BODY.idle(w);
        h.assertTrue(!speed.hasModifier(FoolClownBody.SPEED_ID) && Math.abs(speed.getValue() - base) < 1.0E-6, "Idle takes it away");
        h.assertTrue(FoolPassives.CLOWN_BODY.landed(w, 40), "A long fall is cancelled");
        h.succeed();
    }

    /** EdgeGuard: a drop ahead is falling off; a wall, a floor, or a one-block step down is not. */
    private static void edgeScenes(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        Vec3 feet = h.absoluteVec(new Vec3(1.5, 1, 1.5));
        Vec3 east = new Vec3(1, 0, 0);
        TestKit.setBlock(h, new BlockPos(1, 0, 1), Blocks.STONE.defaultBlockState());   // where they stand
        for (int x = 2; x <= 4; x++)
            for (int y = -3; y <= 2; y++)
                TestKit.setBlock(h, new BlockPos(x, y, 1), Blocks.AIR.defaultBlockState());
        h.assertTrue(EdgeGuard.wouldFallOff(sl, feet, east, 2, 2), "Air three deep ahead: they would fall off");
        h.assertTrue(!EdgeGuard.wouldFallOff(sl, feet, east, .3, 2), "A push that stays on the block is no fall");
        h.assertTrue(!EdgeGuard.wouldFallOff(sl, feet, new Vec3(0, 1, 0), 2, 2), "Straight up has no direction to fall in");

        TestKit.setBlock(h, new BlockPos(2, -1, 1), Blocks.STONE.defaultBlockState());
        TestKit.setBlock(h, new BlockPos(3, -1, 1), Blocks.STONE.defaultBlockState());
        h.assertTrue(!EdgeGuard.wouldFallOff(sl, feet, east, 2, 2), "One block down is a step, not a fall");
        h.assertTrue(EdgeGuard.wouldFallOff(sl, feet, east, 2, 0), "Unless no drop at all is allowed");

        TestKit.setBlock(h, new BlockPos(2, 0, 1), Blocks.STONE.defaultBlockState());
        TestKit.setBlock(h, new BlockPos(3, 0, 1), Blocks.STONE.defaultBlockState());
        h.assertTrue(!EdgeGuard.wouldFallOff(sl, feet, east, 2, 2), "Floor ahead: no fall");

        for (int x = 2; x <= 3; x++)
            for (int y = -1; y <= 0; y++)
                TestKit.setBlock(h, new BlockPos(x, y, 1), Blocks.AIR.defaultBlockState());
        TestKit.setBlock(h, new BlockPos(2, 1, 1), Blocks.STONE.defaultBlockState());
        h.assertTrue(!EdgeGuard.wouldFallOff(sl, feet, east, 2, 2), "A wall before the drop stops the push");
        h.succeed();
    }

    /** keepsFooting leaves a player in the air alone (they are already off the ground). */
    private static void footing(GameTestHelper h) {
        ServerPlayer p = player(h);
        h.assertTrue(!p.onGround(), "The test player floats");
        h.assertTrue(!FoolClownBody.keepsFooting(p, 1, 1, 0), "In the air: nothing to keep");
        h.assertTrue(!FoolClownBody.active(p), "Without the mask, Clown Body is not active");
        h.succeed();
    }

    // ---------- Underwater Breathing

    /** A quiet Water Breathing that is kept topped up, full air, and taken away when the power stops. */
    private static void breathing(GameTestHelper h) {
        ServerPlayer p = player(h);
        Wielder w = wielder(h, p, true);
        p.setAirSupply(10);
        FoolPassives.UNDERWATER_BREATHING.second(w);
        MobEffectInstance has = p.getEffect(MobEffects.WATER_BREATHING);
        h.assertTrue(has != null && FoolUnderwaterBreathing.ours(has), "Water Breathing, ambient and without particles");
        h.assertTrue(p.getAirSupply() == p.getMaxAirSupply(), "Air refilled");
        FoolPassives.UNDERWATER_BREATHING.idle(w);
        h.assertTrue(p.getEffect(MobEffects.WATER_BREATHING) == null, "Idle takes its own effect away");
        h.succeed();
    }

    /** A real potion is neither cut short by the top-up nor taken away when the power stops. */
    private static void breathingKeepsPotion(GameTestHelper h) {
        ServerPlayer p = player(h);
        Wielder w = wielder(h, p, true);
        p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 20 * 60, 0));
        h.assertTrue(!FoolUnderwaterBreathing.ours(p.getEffect(MobEffects.WATER_BREATHING)), "A potion is not ours");
        FoolPassives.UNDERWATER_BREATHING.second(w);
        MobEffectInstance has = p.getEffect(MobEffects.WATER_BREATHING);
        h.assertTrue(has != null && has.getDuration() > FoolUnderwaterBreathing.EFFECT_TICKS, "The potion keeps its length");
        FoolPassives.UNDERWATER_BREATHING.idle(w);
        h.assertTrue(p.getEffect(MobEffects.WATER_BREATHING) != null, "Idle leaves the potion alone");
        h.succeed();
    }

    // ---------- Spirit Vision

    /** Near mobs get a health tag, invisible ones an outline; far ones neither; idle clears both. */
    private static void spiritVision(GameTestHelper h) {
        ServerPlayer p = player(h);
        Wielder w = wielder(h, p, true);
        Husk near = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 2));
        Husk hidden = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(2, 1, 2));
        hidden.setInvisible(true);
        Husk far = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, (int) FoolSpiritVision.HEALTH_RADIUS + 6));
        FoolPassives.SPIRIT_VISION.second(w);
        h.assertTrue(HealthTags.shownTo(p).contains(near.getId()), "A near mob shows its health");
        h.assertTrue(!HealthTags.shownTo(p).contains(far.getId()), "A far one does not");
        h.assertTrue(FoolSpiritVision.outlined(p).contains(hidden.getUUID()), "An invisible mob is outlined");
        h.assertTrue(!FoolSpiritVision.outlined(p).contains(near.getUUID()), "A visible one needs no outline");
        FoolPassives.SPIRIT_VISION.idle(w);
        h.assertTrue(HealthTags.shownTo(p).isEmpty(), "Idle takes the health tags away");
        h.assertTrue(FoolSpiritVision.outlined(p).isEmpty(), "And forgets the outlines");
        h.succeed();
    }

    // ---------- Faceless

    /** A wall of stone between the player at z=0 and a husk at z=2. */
    static void wall(GameTestHelper h) {
        for (int x = 0; x <= 2; x++)
            for (int y = 1; y <= 4; y++)
                TestKit.setBlock(h, new BlockPos(x, y, 1), Blocks.STONE.defaultBlockState());
    }

    /** Out of sight for FORGET_SECONDS, a chasing mob forgets them, cannot pick them again, until they hit it. */
    private static void facelessForgets(GameTestHelper h) {
        ServerPlayer p = player(h);
        Wielder w = wielder(h, p, true);
        wall(h);
        Husk husk = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 2));
        husk.setTarget(p);
        h.assertTrue(LoseTrack.isTargeting(husk, p), "It chases them");
        h.assertTrue(!husk.hasLineOfSight(p), "The wall hides them");
        for (int i = 1; i < FoolFaceless.FORGET_SECONDS; i++) FoolPassives.FACELESS.second(w);
        h.assertTrue(husk.getTarget() == p, "Not yet: " + LoseTrack.unseenSeconds(p, husk) + " s unseen");
        FoolPassives.FACELESS.second(w);
        h.assertTrue(husk.getTarget() == null, "After " + FoolFaceless.FORGET_SECONDS + " s out of sight it gives up");
        h.assertTrue(LoseTrack.ignoring(husk, p), "And does not know them for a while");
        husk.setTarget(p);
        h.assertTrue(husk.getTarget() == null, "It cannot pick them again");
        ServerLevel sl = h.getLevel();
        husk.hurtServer(sl, sl.damageSources().playerAttack(p), 1f);
        h.assertTrue(!LoseTrack.ignoring(husk, p), "Hitting it reminds it who they are");
        husk.setTarget(p);
        h.assertTrue(husk.getTarget() == p, "Now it can chase them again");
        h.succeed();
    }

    /** A mob that can see them never forgets them. */
    private static void facelessInSight(GameTestHelper h) {
        ServerPlayer p = player(h);
        Wielder w = wielder(h, p, true);
        Husk husk = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 2));
        husk.setTarget(p);
        h.assertTrue(husk.hasLineOfSight(p), "Nothing in between");
        for (int i = 0; i < FoolFaceless.FORGET_SECONDS + 2; i++) FoolPassives.FACELESS.second(w);
        h.assertTrue(husk.getTarget() == p && !LoseTrack.ignoring(husk, p), "Still chasing");
        h.assertTrue(LoseTrack.unseenSeconds(p, husk) == 0, "No time unseen counted");
        h.succeed();
    }

    /** When the power stops, the time out of sight starts over. */
    private static void facelessIdle(GameTestHelper h) {
        ServerPlayer p = player(h);
        Wielder w = wielder(h, p, true);
        wall(h);
        Husk husk = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 2));
        husk.setTarget(p);
        FoolPassives.FACELESS.second(w);
        h.assertTrue(LoseTrack.unseenSeconds(p, husk) == 1, "One second unseen");
        FoolPassives.FACELESS.idle(w);
        h.assertTrue(LoseTrack.unseenSeconds(p, husk) == 0, "Idle starts it over");
        husk.setTarget(null);
        FoolPassives.FACELESS.second(w);
        h.assertTrue(LoseTrack.unseenSeconds(p, husk) == 0, "A mob that is not chasing is not counted");
        h.succeed();
    }

    /** In an ignore window, coming close in sight makes the mob recognize them (the window ends). */
    private static void loseTrackRecognized(GameTestHelper h) {
        ServerPlayer p = player(h);
        Husk husk = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 2));
        LoseTrack.ignore(husk, p, 200, 0);
        husk.setTarget(p);
        h.assertTrue(husk.getTarget() == null && LoseTrack.ignoring(husk, p), "With no recognizing distance it never knows them");
        LoseTrack.ignore(husk, p, 200, 3);
        husk.setTarget(p);
        h.assertTrue(husk.getTarget() == p && !LoseTrack.ignoring(husk, p), "Two blocks away and in sight: recognized");
        LoseTrack.forget(husk, p);
        h.assertTrue(husk.getTarget() == null && !LoseTrack.isTargeting(husk, p), "forget drops the target");
        LoseTrack.ignore(husk, p, 200, 3);
        LoseTrack.stopIgnoring(husk, p);
        h.assertTrue(!LoseTrack.ignoring(husk, p), "stopIgnoring ends the window");
        h.succeed();
    }

    // ---------- HealthTags

    /** show, keepOnly and clear keep track of what this viewer sees; the text carries the health. */
    private static void healthTags(GameTestHelper h) {
        ServerPlayer p = player(h);
        Husk a = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 2), 20, 7);
        Husk b = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(2, 1, 2));
        String text = HealthTags.text(a).getString();
        h.assertTrue(text.contains("7") && text.contains("20"), "The tag reads 7 / 20: " + text);
        HealthTags.show(p, a);
        HealthTags.show(p, b);
        h.assertTrue(HealthTags.shownTo(p).containsAll(List.of(a.getId(), b.getId())), "Both shown");
        HealthTags.keepOnly(p, List.of(b));
        h.assertTrue(!HealthTags.shownTo(p).contains(a.getId()) && HealthTags.shownTo(p).contains(b.getId()), "keepOnly drops the rest");
        HealthTags.hide(p, b);
        h.assertTrue(HealthTags.shownTo(p).isEmpty(), "hide drops one");
        HealthTags.show(p, a);
        HealthTags.clear(p);
        h.assertTrue(HealthTags.shownTo(p).isEmpty(), "clear drops all");
        h.assertTrue(a.getCustomName() == null, "The mob's real name was never touched");
        h.succeed();
    }
}
