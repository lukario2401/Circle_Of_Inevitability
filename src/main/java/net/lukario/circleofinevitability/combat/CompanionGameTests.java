package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Real-server checks for the companion kit (combat/Companion), the Spells additions (isFoe, foesAround, nearest,
 * isGreat, lethal, execute, pitchOf, face) and the shared safe-spot finders (combat/SafeSpots). Named
 * artifact_helpers_*, so -PartifactTests runs them.
 */
public final class CompanionGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("artifact_helpers_companion_owner", () -> CompanionGameTests::owner);
        FUNCTIONS.register("artifact_helpers_companion_rise", () -> CompanionGameTests::rise);
        FUNCTIONS.register("artifact_helpers_companion_loyal_target", () -> CompanionGameTests::loyalTarget);
        FUNCTIONS.register("artifact_helpers_companion_follow", () -> CompanionGameTests::follow);
        FUNCTIONS.register("artifact_helpers_companion_allies", () -> CompanionGameTests::allies);
        FUNCTIONS.register("artifact_helpers_spells_foes", () -> CompanionGameTests::foes);
        FUNCTIONS.register("artifact_helpers_spells_execute_face", () -> CompanionGameTests::executeAndFace);
        FUNCTIONS.register("artifact_helpers_safe_spots", () -> CompanionGameTests::safeSpots);
    }

    private CompanionGameTests() {}

    /** Husks that serve someone in the allies test: husk id -> owner id. */
    private static final Map<UUID, UUID> TEST_SERVANTS = new ConcurrentHashMap<>();
    private static boolean alliesRegistered;

    private static Husk husk(GameTestHelper h, double x, double z) {
        return TestKit.dummy(h, EntityTypes.HUSK, BlockPos.containing(x, 1, z));
    }

    /** The owner is saved and loaded back (none and a broken id give null), found online and here, and judged present. */
    private static void owner(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = TestKit.player(h, "comp-owner");
        ServerPlayer creative = TestKit.player(h).namePrefix("comp-c").mode(GameType.CREATIVE).spawn();
        Husk self = husk(h, 1, 1);

        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, sl.registryAccess());
        Companion.saveOwner(out, "Owner", p.getUUID());
        Companion.saveOwner(out, "Nobody", null);
        out.putString("Broken", "not-an-id");
        var in = TagValueInput.create(ProblemReporter.DISCARDING, sl.registryAccess(), out.buildResult());
        h.assertTrue(p.getUUID().equals(Companion.loadOwner(in, "Owner")), "The owner's id loads back");
        h.assertTrue(Companion.loadOwner(in, "Nobody") == null, "No owner loads as null");
        h.assertTrue(Companion.loadOwner(in, "Broken") == null, "A broken id loads as null");
        h.assertTrue(Companion.loadOwner(in, "Missing") == null, "A missing key loads as null");

        h.assertTrue(Companion.ownerOnline(self, p.getUUID()) == p, "ownerOnline finds the player");
        h.assertTrue(Companion.ownerHere(self, p.getUUID()) == p, "ownerHere finds the player in this world");
        h.assertTrue(Companion.ownerOnline(self, UUID.randomUUID()) == null && Companion.ownerOnline(self, null) == null,
                "An unknown or missing owner is not found");
        h.assertTrue(Companion.isOwner(p, p.getUUID()) && !Companion.isOwner(self, p.getUUID()) && !Companion.isOwner(p, null),
                "isOwner compares ids");

        h.assertTrue(Companion.present(self, p) && !Companion.present(self, null), "A live owner here is present");
        self.tickCount = 50;
        h.assertTrue(!Companion.shouldLeave(self, null, 100), "Within its grace it stays even without an owner");
        self.tickCount = 101;
        h.assertTrue(Companion.shouldLeave(self, null, 100), "After its grace it leaves without an owner");
        h.assertTrue(!Companion.shouldLeave(self, p, 100), "It stays while its owner is present");

        h.assertTrue(Companion.huntable(p) && !Companion.huntable(creative) && !Companion.huntable(null),
                "Survival players can be hunted, creative ones cannot");
        h.assertTrue(Companion.nearestHuntable(self, 2) == p, "The nearest huntable player is the survival one");
        h.succeed();
    }

    /** A companion stands turned toward its owner, enters the world, rises for RISE_TICKS and is held still meanwhile. */
    private static void rise(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 1.5));
        ServerPlayer p = TestKit.player(h, "comp-rise", new Vec3(1.5, 1, 4.5));      // straight south (+z) of 'at'
        h.assertTrue(TestKit.near(Companion.yawToward(at, p), 0, .01), "Facing +z is yaw 0");
        ServerPlayer east = TestKit.player(h, "comp-east", new Vec3(4.5, 1, 1.5));   // +x of 'at'
        h.assertTrue(TestKit.near(Companion.yawToward(at, east), -90, .01), "Facing +x is yaw -90");

        Husk risen = EntityTypes.HUSK.create(sl, EntitySpawnReason.MOB_SUMMONED);
        h.assertTrue(risen != null, "A husk can be made");
        risen.setNoAi(true);
        Companion.place(sl, risen, at, 45f);
        h.addCleanup(ok -> risen.discard());
        h.assertTrue(sl.getEntity(risen.getUUID()) == risen, "place adds it to the world");
        h.assertTrue(risen.position().distanceTo(at) < .01, "It stands where it was put");
        h.assertTrue(TestKit.near(risen.getYRot(), 45) && TestKit.near(risen.getYHeadRot(), 45) && TestKit.near(risen.yBodyRot, 45),
                "Its body, head and look all turn to the yaw");

        risen.tickCount = 0;
        h.assertTrue(Companion.rising(risen), "A new one is rising");
        risen.setDeltaMovement(1, .5, 1);
        Companion.holdWhileRising(risen);
        h.assertTrue(risen.getDeltaMovement().lengthSqr() < 1e-6, "Rising, it neither slides nor climbs");
        risen.setDeltaMovement(1, -.3, 1);
        Companion.holdWhileRising(risen);
        h.assertTrue(TestKit.near(risen.getDeltaMovement().x, 0) && TestKit.near(risen.getDeltaMovement().y, -.3),
                "Rising, it may still fall");
        risen.tickCount = Companion.RISE_TICKS;
        h.assertTrue(!Companion.rising(risen), "After RISE_TICKS it has risen");
        risen.setDeltaMovement(1, .5, 1);
        Companion.holdWhileRising(risen);
        h.assertTrue(TestKit.near(risen.getDeltaMovement().x, 1), "Risen, it moves freely");

        TestKit.setBlock(h, new BlockPos(1, 0, 1), Blocks.STONE.defaultBlockState());
        Companion.groundBreaks(sl, at);                                              // only particles: must not throw
        h.succeed();
    }

    /** Whoever the owner struck, then whoever hurt them, then the current target, then the nearest hostile mob. */
    private static void loyalTarget(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "comp-loyal");
        Husk self = husk(h, 1, 1);
        Husk struck = husk(h, 2, 1), attacker = husk(h, 0, 2), near = husk(h, 1, 3), far = husk(h, 6, 6);
        var worth = (java.util.function.Predicate<LivingEntity>) e -> e.isAlive() && e != self;

        p.setLastHurtMob(struck);
        p.setLastHurtByMob(attacker);
        h.assertTrue(Companion.loyalTarget(self, p).worth(worth).foughtWithin(32).pick() == struck,
                "Whoever the owner struck comes first");
        h.assertTrue(Companion.loyalTarget(self, p).worth(worth).foughtWithin(.5).pick() == attacker,
                "Struck out of reach: whoever hurt the owner");
        h.assertTrue(Companion.loyalTarget(self, p).worth(e -> worth.test(e) && e != struck && e != attacker).pick() == null,
                "Nobody worth it and no scan: nobody");

        self.setTarget(far);
        var noneFought = (java.util.function.Predicate<LivingEntity>) e -> worth.test(e) && e != struck && e != attacker;
        h.assertTrue(Companion.loyalTarget(self, p).worth(noneFought).keepCurrent()
                        .scan(self.getBoundingBox().inflate(8), self).pick() == far,
                "keepCurrent keeps the current target before the scan");
        h.assertTrue(Companion.loyalTarget(self, p).worth(noneFought)
                        .scan(self.getBoundingBox().inflate(8), self).pick() == near,
                "The scan picks the nearest hostile mob");
        h.assertTrue(Companion.loyalTarget(self, p).worth(noneFought).scanAlso(m -> m != near)
                        .scan(self.getBoundingBox().inflate(8), self).pick() == far,
                "scanAlso narrows the scan");
        self.setTarget(null);

        // the goal: every 10 ticks unless paused, switching to what it picks
        boolean[] paused = {true};
        var goal = new Companion.PickTarget(self, 10, () -> paused[0], () -> near);
        self.tickCount = 20;
        h.assertTrue(!goal.canUse(), "A paused goal picks nobody");
        paused[0] = false;
        self.tickCount = 21;
        h.assertTrue(!goal.canUse(), "It only picks once every 10 ticks");
        self.tickCount = 30;
        h.assertTrue(goal.canUse(), "On its tick it picks");
        goal.start();
        h.assertTrue(self.getTarget() == near, "start sets the target");
        self.tickCount = 40;
        h.assertTrue(!goal.canUse(), "It does not pick its current target again");
        h.succeed();
    }

    /** It follows its owner when told to and further than it keeps within, in the same world. */
    private static void follow(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "comp-follow", new Vec3(1.5, 1, 9.5));
        Husk self = husk(h, 1, 1);
        boolean[] when = {true};
        var goal = new Companion.FollowOwner(self, () -> p, () -> when[0], () -> 6, () -> 1.2).lookingAtOwner().repathEvery(10);
        h.assertTrue(goal.canUse(), "Eight blocks off with 6 to keep within: it follows");
        when[0] = false;
        h.assertTrue(!goal.canUse(), "Not when told not to");
        when[0] = true;
        var close = new Companion.FollowOwner(self, () -> p, () -> true, () -> 12, () -> 1.2);
        h.assertTrue(!close.canUse(), "Within its distance it stays");
        var none = new Companion.FollowOwner(self, () -> null, () -> true, () -> 0, () -> 1.2);
        h.assertTrue(!none.canUse(), "Without an owner it stays");
        h.succeed();
    }

    /** countAsAllies makes serving companions their owner's friends, and nobody else's. */
    private static void allies(GameTestHelper h) {
        synchronized (CompanionGameTests.class) {
            if (!alliesRegistered) {
                alliesRegistered = true;
                Companion.countAsAllies(Husk.class, husk -> TEST_SERVANTS.containsKey(husk.getUUID()),
                        husk -> TEST_SERVANTS.get(husk.getUUID()));
            }
        }
        ServerPlayer p = TestKit.player(h, "comp-ally"), other = TestKit.player(h, "comp-stranger");
        Husk servant = husk(h, 1, 1), wild = husk(h, 2, 2);
        TEST_SERVANTS.put(servant.getUUID(), p.getUUID());
        h.addCleanup(ok -> TEST_SERVANTS.remove(servant.getUUID()));
        h.assertTrue(Spells.isFriend(p, servant) && !Spells.isEnemy(p, servant), "A serving companion is its owner's ally");
        h.assertTrue(!Spells.isFriend(other, servant), "and nobody else's");
        h.assertTrue(!Spells.isFriend(p, wild), "A wild one is no ally");
        TEST_SERVANTS.remove(servant.getUUID());
        h.assertTrue(!Spells.isFriend(p, servant), "Once it no longer serves it is no ally");
        h.succeed();
    }

    /** Foes: monsters, mobs hunting the wielder, players off their team; within the radius; the nearest of them. */
    private static void foes(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = TestKit.player(h, "comp-foes");
        ServerPlayer creative = TestKit.player(h).namePrefix("comp-f").at(2.5, 1, 2.5).mode(GameType.CREATIVE).spawn();
        ServerPlayer rival = TestKit.player(h, "comp-rival", new Vec3(0.5, 1, 2.5));
        Husk close = husk(h, 2, 0), further = husk(h, 0, 3), outside = husk(h, 9, 9);
        Mob cow = TestKit.dummy(h, EntityTypes.COW, new BlockPos(1, 1, 2));
        Mob pig = TestKit.dummy(h, EntityTypes.PIG, new BlockPos(2, 1, 1));
        pig.setTarget(p);

        h.assertTrue(Spells.isFoe(p, close) && !Spells.isFoe(p, cow), "A monster is a foe, a cow is not");
        h.assertTrue(Spells.isFoe(p, pig), "A mob hunting the wielder is a foe");
        h.assertTrue(Spells.isFoe(p, rival) && !Spells.isFoe(p, creative), "A survival player is a foe, a creative one not");

        Vec3 center = p.position();
        List<LivingEntity> found = Spells.foesAround(p, sl, center, 5);
        h.assertTrue(found.contains(close) && found.contains(further) && found.contains(pig) && found.contains(rival),
                "foesAround finds the foes in range: " + found);
        h.assertTrue(!found.contains(outside) && !found.contains(cow) && !found.contains(creative) && !found.contains(p),
                "and not the far one, the cow, the creative player or the wielder");

        Husk nearest = Spells.nearest(List.of(further, close, outside), center);
        h.assertTrue(nearest == close, "nearest picks the closest to the point");
        h.assertTrue(Spells.nearest(List.of(further, outside), p) == further, "nearest to an entity too");
        h.assertTrue(Spells.nearest(List.<Husk>of(), center) == null, "nearest of none is null");
        h.succeed();
    }

    /** isGreat, lethal and execute; pitchOf, face and faceNow. */
    private static void executeAndFace(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "comp-exec");
        Husk plain = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(2, 1, 1), 40, 30);
        Husk boss = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(0, 1, 1), Spells.BOSS_HEALTH + 50, Spells.BOSS_HEALTH + 50);
        h.assertTrue(Spells.isGreat(p) && Spells.isGreat(boss) && !Spells.isGreat(plain), "Players and bosses are great");

        plain.getAttribute(Attributes.MAX_ABSORPTION).setBaseValue(4);   // a husk holds no absorption otherwise
        plain.setAbsorptionAmount(4);
        h.assertTrue(TestKit.near(Spells.lethal(plain), 30 + 4 + 1000, .01), "lethal: health, absorption and a thousand");
        Spells.execute(p, plain);
        h.assertTrue(!plain.isAlive(), "An execution kills");

        h.assertTrue(TestKit.near(Spells.pitchOf(new Vec3(0, 1, 0)), -90, .01), "Straight up is pitch -90");
        h.assertTrue(TestKit.near(Spells.pitchOf(new Vec3(1, 0, 0)), 0, .01), "Level is pitch 0");
        h.assertTrue(TestKit.near(Spells.pitchOf(new Vec3(0, -1, 1)), 45, .01), "Down and ahead is pitch 45");

        Husk looker = husk(h, 1, 2);
        Vec3 eye = looker.getEyePosition();
        Spells.face(looker, eye.add(5, 0, 0));
        h.assertTrue(TestKit.near(looker.getYRot(), -90, .01) && TestKit.near(looker.getXRot(), 0, .01),
                "Facing +x: yaw -90, pitch 0");
        h.assertTrue(TestKit.near(looker.getYHeadRot(), -90, .01) && TestKit.near(looker.yBodyRot, -90, .01),
                "Its head and body turn too");
        looker.yRotO = 0;
        Spells.faceNow(looker, eye.add(0, 0, 5));
        h.assertTrue(TestKit.near(looker.getYRot(), 0, .01) && TestKit.near(looker.yRotO, 0, .01)
                        && TestKit.near(looker.xRotO, looker.getXRot(), .01), "faceNow sets the last tick's look too");
        h.succeed();
    }

    /** The safe-spot finders on a small stone floor, and their block lists. */
    private static void safeSpots(GameTestHelper h) {
        TestKit.room(h);                                           // it reaches past the 3x3x3 cage
        ServerLevel sl = h.getLevel();
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                TestKit.setBlock(h, new BlockPos(x, 0, z), Blocks.STONE.defaultBlockState());
                TestKit.setBlock(h, new BlockPos(x, 1, z), Blocks.AIR.defaultBlockState());
                TestKit.setBlock(h, new BlockPos(x, 2, z), Blocks.AIR.defaultBlockState());
            }
        }
        Vec3 middle = h.absoluteVec(new Vec3(1.5, 1, 1.5));
        BlockPos feet = BlockPos.containing(middle);
        Husk who = husk(h, 5, 5);

        h.assertTrue(SafeSpots.harmful(Blocks.COBWEB.defaultBlockState()) && !SafeSpots.hurts(Blocks.COBWEB.defaultBlockState()),
                "A cobweb is harmful to come out into but does not hurt a landing");
        h.assertTrue(SafeSpots.harmful(Blocks.LAVA.defaultBlockState()) && SafeSpots.hurts(Blocks.MAGMA_BLOCK.defaultBlockState()),
                "Lava and magma are kept out of");
        h.assertTrue(!SafeSpots.harmful(Blocks.STONE.defaultBlockState()) && !SafeSpots.hurts(Blocks.STONE.defaultBlockState()),
                "Stone is fine");

        h.assertTrue(SafeSpots.grounded(sl, middle), "There is ground under the middle");
        h.assertTrue(SafeSpots.standSafe(who, sl, feet, middle, true), "The middle of the floor is safe to stand on");
        Vec3 spot = SafeSpots.nearest(who, sl, middle, 1, true);
        h.assertTrue(spot != null && spot.distanceTo(middle) < .01, "nearest gives the spot itself when it is safe: " + spot);
        Vec3 above = middle.add(0, 1.5, 0);
        Vec3 ground = SafeSpots.groundUnder(sl, above, 24);
        h.assertTrue(ground != null && TestKit.near(ground.y, middle.y, .01), "groundUnder finds the top of the floor");
        h.assertTrue(SafeSpots.landingSafe(sl, middle), "Landing on stone is safe");
        Vec3 land = SafeSpots.landing(who, sl, above, 2, true);
        h.assertTrue(land != null && SafeSpots.landingSafe(sl, land), "landing drops to a safe spot: " + land);

        Vec3 random = SafeSpots.randomStandSpot(sl, middle, 0, .3, sl.getRandom());
        h.assertTrue(random != null && random.distanceTo(middle) < .01, "randomStandSpot finds the floor's middle: " + random);

        TestKit.setBlock(h, new BlockPos(1, 0, 1), Blocks.MAGMA_BLOCK.defaultBlockState());
        h.assertTrue(!SafeSpots.landingSafe(sl, middle) && !SafeSpots.standSafe(who, sl, feet, middle, true),
                "Over magma it is no longer safe");
        Vec3 moved = SafeSpots.nearest(who, sl, middle, 1, true);
        h.assertTrue(moved != null && !BlockPos.containing(moved).equals(feet), "nearest steps off the magma: " + moved);
        h.succeed();
    }
}
