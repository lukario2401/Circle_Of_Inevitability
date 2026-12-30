package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Elsewhere;
import net.lukario.circleofinevitability.combat.FalseBody;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Passages;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.combat.Wall;
import net.lukario.circleofinevitability.combat.Whereabouts;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Freeze;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.OnceBitten;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/** Keys 1 to 3 of the Door Pathway. Run: ./gradlew runGameTestServer -PonlyTests=door_pathway_keys_* */
public final class DoorKeysGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        for (int sequence = 0; sequence <= 9; sequence++) {
            int now = sequence;
            test("everything_at_" + now, h -> everything(h, now));
        }
        test("keyhole", DoorKeysGameTests::keyhole);
        test("keyhole_gaps", DoorKeysGameTests::keyholeGaps);
        test("keyhole_top", DoorKeysGameTests::keyholeTop);
        test("locks", DoorKeysGameTests::locks);
        test("locks_wide_open", DoorKeysGameTests::wideOpen);
        test("price", DoorKeysGameTests::price);
        test("wall", DoorKeysGameTests::wall);
        test("standing_doors", DoorKeysGameTests::standingDoors);
        test("shut", DoorKeysGameTests::shut);
        test("chest", DoorKeysGameTests::chest);
        test("open_yourself", DoorKeysGameTests::openYourself);
        test("peephole", DoorKeysGameTests::peephole);
        test("wooden_door", DoorKeysGameTests::woodenDoor);
        test("open_everything", DoorKeysGameTests::openEverything);
        test("close_everything", DoorKeysGameTests::closeEverything);
        test("flash", DoorKeysGameTests::flash);
        test("screen", DoorKeysGameTests::screen);
        test("fog", DoorKeysGameTests::fog);
        test("escape", DoorKeysGameTests::escape);
        test("freezing", DoorKeysGameTests::freezing);
        test("tumble", DoorKeysGameTests::tumble);
        test("shock", DoorKeysGameTests::shock);
        test("act", DoorKeysGameTests::act);
        test("acts_all", DoorKeysGameTests::allActs);
        test("audience", DoorKeysGameTests::audience);
        test("slam", DoorKeysGameTests::slam);
        test("slam_misses", DoorKeysGameTests::slamMisses);
        test("slam_player", DoorKeysGameTests::slamPlayer);
        test("whereabouts", DoorKeysGameTests::whereabouts);
        test("interference", DoorKeysGameTests::interference);
        test("dimension_sight", DoorKeysGameTests::dimensionSight);
        test("star_key", DoorKeysGameTests::starKey);
        test("exchange", DoorKeysGameTests::exchange);
        test("same_place", DoorKeysGameTests::samePlace);
        test("lost", DoorKeysGameTests::lost);
        test("where_it_was", DoorKeysGameTests::whereItWas);
        test("where_it_will_be", DoorKeysGameTests::whereItWillBe);
        test("mind", DoorKeysGameTests::mind);
        test("hard_to_keep", DoorKeysGameTests::hardToKeep);
        test("growth", DoorKeysGameTests::growth);
        test("guide", DoorKeysGameTests::guide);
        test("mobs", DoorKeysGameTests::mobs);
    }

    static {
        // the tests stand side by side: what reaches far must not reach into the next one
        Spells.addSeparationCheck((caster, other) -> caster instanceof ServerPlayer && caster.getName().getString().startsWith("door-") && caster.level() == other.level() && caster.position().subtract(other.position()).horizontalDistance() > 28);
    }

    private static void test(String name, Consumer<GameTestHelper> what) { FUNCTIONS.register("door_pathway_keys_" + name, () -> what); }

    private DoorKeysGameTests() {}

    // ---------- what the tests need ----------

    /** In the middle, looking south (+z), on a floor that is wide enough. */
    static ServerPlayer player(GameTestHelper h, int sequence) {
        TestKit.room(h);
        for (int x = -8; x <= 11; x++) for (int z = -8; z <= 20; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        ServerPlayer p = someone(h, 1.5, 1.5);
        SoulCore.setPathway(p, DoorPathway.PATHWAY);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpirituality(p, 1000000);
        look(p, 0, 0);
        TestKit.ticking(h, 24);
        p.setChunkTrackingView(net.minecraft.server.level.ChunkTrackingView.of(p.chunkPosition(), 5));       // (what the cameras ask for)
        h.onEachTick(() -> { if (p.isAlive() && !p.isRemoved()) p.doTick(); });                                // nothing ticks a player without a connection
        return p;
    }

    static ServerPlayer someone(GameTestHelper h, double x, double z) {
        ServerPlayer p = TestKit.player(h).namePrefix("door-").at(x, 1, z).spawn();
        p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        p.setHealth(100);
        h.addCleanup(ok -> SoulCore.setPathway(p, "none"));
        return p;
    }

    static void look(ServerPlayer p, float yaw, float pitch) {
        p.setYRot(yaw);
        p.setYHeadRot(yaw);
        p.setXRot(pitch);
    }

    static Mob mob(GameTestHelper h, EntityType<? extends Mob> type, double x, double z) {
        Mob mob = h.spawnWithNoFreeWill(type, new Vec3(x, 1, z));
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        for (InteractionHand hand : InteractionHand.values()) mob.setItemInHand(hand, ItemStack.EMPTY);
        if (mob.getAttribute(Attributes.ARMOR) != null) mob.getAttribute(Attributes.ARMOR).setBaseValue(0);
        TestKit.health(mob, 1000, 1000);
        h.addCleanup(ok -> mob.discard());
        return mob;
    }

    static AbilityWheel.Result cast(ServerPlayer p, String id) {
        DoorPathway.forget(p.getUUID());                                                                       // no pause between two casts
        SoulCore.setSpirituality(p, 1000000);
        for (AbilityWheel wheel : DoorPathway.keys())
            if (wheel.entry(id) != null) return wheel.cast(p, wheel.entry(id));
        throw new IllegalArgumentException(id);
    }

    static void done(GameTestHelper h, ServerPlayer p, String id) { h.assertTrue(cast(p, id) == AbilityWheel.Result.DONE, id + " goes off"); }

    static float lost(LivingEntity one) { return one.getMaxHealth() - one.getHealth(); }

    static void near(GameTestHelper h, double is, double wanted, String what) { h.assertTrue(Math.abs(is - wanted) < .11, what + ": " + is + ", not " + wanted); }

    // ---------- all of it, at every Sequence ----------

    /** What would end the test or tear up the one beside it: these have tests of their own. */
    private static final java.util.Set<String> NOT_HERE = java.util.Set.of("open_everything", "exile", "space_tearing", "collapse");

    private static void everything(GameTestHelper h, int sequence) {
        ServerPlayer p = player(h, sequence);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5), other = mob(h, EntityTypes.HUSK, 3.5, 7.5);
        int[] at = {0};
        java.util.List<AbilityWheel.Entry> all = new java.util.ArrayList<>();
        for (AbilityWheel wheel : DoorPathway.keys()) for (AbilityWheel.Entry one : wheel.entries()) {
            h.assertTrue(!one.description(p).isBlank(), one.key() + " says what it does");
            h.assertTrue(one.costFor(p, 1) > 0, one.key() + " costs something");
            if (sequence <= one.sequence() && !NOT_HERE.contains(one.key())) all.add(one);
        }
        for (AbilityWheel.Entry one : all) h.runAfterDelay(2 + 9 * at[0]++, () -> {
            p.setPos(h.absoluteVec(new Vec3(1.5, 1, 1.5)));
            p.setHealth(100);
            look(p, 0, 0);
            husk.setPos(h.absoluteVec(new Vec3(1.5, 1, 6.5)));
            husk.setHealth(1000);
            cast(p, one.key());
        });
        h.runAfterDelay(9 * at[0] + 60, () -> {
            if (Elsewhere.isAway(p)) Elsewhere.back(p);
            h.assertTrue(p.isAlive() && husk.isAlive() && other.isAlive(), "nobody died of it");
            h.succeed();
        });
    }

    // ---------- the locks and the Keyhole ----------

    private static void keyhole(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 8.5);
        done(h, p, "keyhole");
        near(h, lost(husk), 4, "a ray at Sequence 9");
        h.assertTrue(DoorLocks.isOpen(p, husk, Authority.DOOR), "the Door lock is open");
        husk.setHealth(1000);
        done(h, p, "keyhole");
        near(h, lost(husk), 4 * 1.06, "6% more with a lock open");
        SoulCore.setSequence(p, 5);
        husk.setHealth(1000);
        done(h, p, "keyhole");
        near(h, lost(husk), 15 * 1.06, "at Sequence 5");
        h.succeed();
    }

    private static void keyholeGaps(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 8.5);
        for (int y = 1; y <= 3; y++) for (int x = 0; x <= 3; x++) h.setBlock(new BlockPos(x, y, 5), Blocks.GLASS);
        done(h, p, "keyhole");
        near(h, lost(husk), 4, "it fits through glass");
        for (int y = 1; y <= 3; y++) for (int x = 0; x <= 3; x++) h.setBlock(new BlockPos(x, y, 5), Blocks.STONE);
        husk.setHealth(1000);
        cast(p, "keyhole");
        near(h, lost(husk), 0, "not through stone");
        SoulCore.setSequence(p, 3);
        done(h, p, "keyhole");
        h.assertTrue(lost(husk) > 25, "through one wall from Sequence 3");
        h.succeed();
    }

    private static void keyholeTop(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob a = mob(h, EntityTypes.HUSK, 1.5, 8.5), b = mob(h, EntityTypes.HUSK, 3.5, 8.5);
        done(h, p, "keyhole");
        h.assertTrue(lost(a) >= 50 && lost(b) >= 50, "three at once");
        h.assertTrue(DoorLocks.count(p, a) == 2, "each ray opens another lock");
        h.succeed();
    }

    private static void locks(GameTestHelper h) {
        ServerPlayer p = player(h, 9), them = someone(h, 1.5, 6.5);
        SoulCore.setPathway(them, "Sun");
        SoulCore.setSequence(them, 5);
        them.setHealth(50);
        DoorLocks.open(p, them, Authority.CONCEALMENT);
        them.heal(10);
        near(h, them.getHealth(), 50, "nobody heals them");
        them.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 100));
        h.assertTrue(!them.hasEffect(MobEffects.STRENGTH), "nor strengthens them");
        DoorLocks.open(p, them, Authority.SPACE);
        h.assertTrue(!Teleport.of(them).go(h.getLevel(), them.position().add(3, 0, 0)), "they cannot teleport");
        h.assertTrue(!DoorLocks.control(p, them), "two are not control");
        DoorLocks.open(p, them, Authority.SEALS);
        h.assertTrue(DoorLocks.control(p, them), "three are");
        h.runAfterDelay(3, () -> {
            h.assertTrue(them.getAttribute(Attributes.MOVEMENT_SPEED).getModifiers().stream().anyMatch(one -> one.id().getPath().equals("door_seals_lock")), "slower");
            DoorLocks.clean(them);
            h.assertTrue(DoorLocks.count(p, them) == 0, "milk shuts them");
            h.succeed();
        });
    }

    private static void wideOpen(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5);
        DoorLocks.openAll(p, husk);
        h.assertTrue(DoorLocks.count(p, husk) == 7 && Root.has(husk, RootRestriction.ATTACK), "wide open: helpless");
        h.succeed();
    }

    private static void price(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        near(h, DoorPathway.entry("keyhole").costFor(p, 1), 30, "Keyhole at 9");
        near(h, DoorPathway.entry("door_opening").costFor(p, 1), 45, "Door Opening at 9");
        SoulCore.setSequence(p, 4);
        near(h, DoorPathway.entry("keyhole").costFor(p, 1), 1500, "Keyhole at 4");
        float full = Spells.maxSpiritualityOf(p);
        near(h, DoorPathway.entry("door_opening").costFor(p, 1), Math.round(full / 20), "a twentieth once it has changed form");
        near(h, DoorPathway.entry("tumble").costFor(p, 1), Math.round(full / 50), "a fiftieth before");
        h.succeed();
    }

    // ---------- key 1 ----------

    private static void stone(GameTestHelper h, int from, int to) { for (int z = from; z <= to; z++) for (int x = -3; x <= 6; x++) for (int y = 1; y <= 5; y++) h.setBlock(new BlockPos(x, y, z), Blocks.STONE); }

    private static void wall(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        stone(h, 3, 5);
        done(h, p, "door_opening");
        h.runAfterDelay(12, () -> {
            double z = p.position().z - h.absoluteVec(Vec3.ZERO).z;
            h.assertTrue(z > 5.9 && z < 8, "on the far side: " + z);
            h.assertTrue(StandingDoors.of(p).size() == 2, "a Door on each side");
            p.setPos(h.absoluteVec(new Vec3(1.5, 1, -1)));
            done(h, p, "door_opening");
            stone(h, 3, 7);
            p.setPos(h.absoluteVec(new Vec3(1.5, 1, 1.5)));
            h.assertTrue(cast(p, "door_opening") == AbilityWheel.Result.REFUSED, "five blocks are too many at Sequence 9");
            h.succeed();
        });
    }

    private static void standingDoors(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        ServerLevel sl = h.getLevel();
        StandingDoors.leave(p, sl, h.absoluteVec(new Vec3(1.5, 1, 4.5)), 180);
        StandingDoors.leave(p, sl, h.absoluteVec(new Vec3(8.5, 1, 14.5)), 0);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5);
        p.setPos(h.absoluteVec(new Vec3(1.5, 1, 4.5)));
        h.runAfterDelay(3, () -> {
            h.assertTrue(p.position().distanceTo(h.absoluteVec(new Vec3(8.5, 1, 14.5))) < 2.5, "out of the other Door: " + h.relativeVec(p.position()));
            husk.setPos(h.absoluteVec(new Vec3(1.5, 1, 4.5)));
            h.runAfterDelay(3, () -> {
                h.assertTrue(husk.position().distanceTo(h.absoluteVec(new Vec3(1.5, 1, 4.5))) > 3 || DoorLocks.isOpen(p, husk, Authority.SPACE), "an enemy comes out as well");
                h.assertTrue(DoorLocks.isOpen(p, husk, Authority.SPACE), "with its Space lock open");
                StandingDoors.leave(p, sl, h.absoluteVec(new Vec3(-4.5, 1, 4.5)), 180);
                h.assertTrue(StandingDoors.of(p).size() == 2, "two at Sequence 9, the oldest goes");
                h.succeed();
            });
        });
    }

    private static void door(GameTestHelper h, int x, int z) {
        var door = Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH);
        h.setBlock(new BlockPos(x, 1, z), door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        h.setBlock(new BlockPos(x, 2, z), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    private static void shut(GameTestHelper h) {
        ServerPlayer p = player(h, 9), them = someone(h, 3.5, 1.5);
        door(h, 1, 4);
        BlockPos pos = h.absolutePos(new BlockPos(1, 1, 4));
        ServerLevel sl = h.getLevel();
        done(h, p, "door_opening");
        h.assertTrue(sl.getBlockState(pos).getValue(BlockStateProperties.OPEN), "an iron door opens without redstone");
        look(p, 0, 10);
        done(h, p, "door_opening");
        h.assertTrue(!sl.getBlockState(pos).getValue(BlockStateProperties.OPEN), "and shuts again");
        h.assertTrue(Openables.holds(sl, pos, them) && Openables.holds(sl, pos.above(), them), "for everybody else");
        h.assertTrue(!Openables.holds(sl, pos, p), "but not for you");
        h.succeed();
    }

    private static void chest(GameTestHelper h) {
        ServerPlayer p = player(h, 9), them = someone(h, 3.5, 1.5);
        h.setBlock(new BlockPos(1, 2, 4), Blocks.CHEST);
        h.setBlock(new BlockPos(1, 3, 4), Blocks.STONE);
        BlockPos pos = h.absolutePos(new BlockPos(1, 2, 4));
        done(h, p, "door_opening");
        h.assertTrue(p.containerMenu != p.inventoryMenu, "a chest with a stone on it opens");
        p.closeContainer();
        done(h, p, "door_opening");
        h.assertTrue(Openables.holds(h.getLevel(), pos, them), "again: it is locked");
        done(h, p, "door_opening");
        h.assertTrue(!Openables.holds(h.getLevel(), pos, them) && p.containerMenu != p.inventoryMenu, "and once more: open");
        p.closeContainer();
        h.succeed();
    }

    private static void openYourself(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 3);
        Root.apply(p, 200, RootRestriction.MOVE);
        done(h, p, "open_yourself");
        near(h, lost(p), 5, "it wounds you for 5");
        h.assertTrue(!Root.has(p, RootRestriction.MOVE), "nothing holds you");
        p.hurtServer(h.getLevel(), h.getLevel().damageSources().mobAttack(husk), 10);
        near(h, lost(p), 5, "blows go through you");
        Spells.strike(p, husk, 10);
        near(h, lost(husk), 0, "you cannot strike meanwhile");
        h.runAfterDelay(24, () -> {
            p.invulnerableTime = 0;
            p.hurtServer(h.getLevel(), h.getLevel().damageSources().mobAttack(husk), 10);
            h.assertTrue(lost(p) > 10, "a second later you are there again");
            h.succeed();
        });
    }

    private static void peephole(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        stone(h, 4, 6);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 10.5);
        done(h, p, "peephole");
        h.assertTrue(Peephole.looks(p), "your eye is on the other side");
        h.runAfterDelay(2, () -> {
            Eye eye = Eye.of(p);
            h.assertTrue(eye.away() && eye.at().z > h.absoluteVec(new Vec3(0, 0, 6.5)).z, "the cast begins there: " + h.relativeVec(eye.at()));
            cast(p, "keyhole");
            h.assertTrue(lost(husk) >= 8, "a Keyhole comes out of the hole");
            p.setPos(p.position().add(2, 0, 0));
            h.runAfterDelay(3, () -> {
                h.assertTrue(!Peephole.looks(p), "moving ends it");
                h.succeed();
            });
        });
    }

    private static void woodenDoor(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        ServerLevel sl = h.getLevel();
        Vec3 there = h.absoluteVec(new Vec3(8.5, 1, 15.5));
        h.assertTrue(cast(p, "wooden_door") == AbilityWheel.Result.REFUSED, "it needs a Coordinate");
        Coordinates.write(p, "There", sl, there, 0);
        BlockPos pos = h.absolutePos(new BlockPos(1, 1, 4));
        h.assertTrue(WoodenDoors.makes(p, sl, pos, Coordinates.all(p).getFirst(), null, null), "a door");
        near(h, lost(p), 6, "it costs 6 health");
        Openables.swing(sl, pos, true);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 4.5);
        h.runAfterDelay(8, () -> {
            h.assertTrue(husk.position().distanceTo(there) < 3, "whoever walks in is there: " + h.relativeVec(husk.position()));
            h.assertTrue(WoodenDoors.breaks(sl, pos, husk) && WoodenDoors.at(sl, pos) == null, "it can be broken");
            h.succeed();
        });
    }

    private static void openEverything(GameTestHelper h) {
        ServerPlayer p = player(h, 0), them = someone(h, 4.5, 5.5);
        SoulCore.setPathway(them, "Sun");
        SoulCore.setSequence(them, 2);
        door(h, 1, 4);
        Zone.at(them.position(), 4).lasts(400).open(them, h.getLevel(), "door_test_zone");
        Everything.begins(p, h.getLevel(), true);
        h.assertTrue(h.getLevel().getBlockState(h.absolutePos(new BlockPos(1, 1, 4))).getValue(BlockStateProperties.OPEN), "doors stand open");
        h.assertTrue(!Zone.isOpen(them, "door_test_zone"), "the works of others fall");
        h.assertTrue(DoorLocks.count(p, them) == 7, "every lock of every enemy springs open");
        Everything.stops();
        h.succeed();
    }

    private static void closeEverything(GameTestHelper h) {
        ServerPlayer p = player(h, 0), them = someone(h, 4.5, 5.5);
        Everything.begins(p, h.getLevel(), false);
        h.assertTrue(!Teleport.of(them).go(h.getLevel(), them.position().add(2, 0, 0)), "nobody teleports");
        h.assertTrue(Teleport.of(p).go(h.getLevel(), p.position().add(1, 0, 0)), "but you do");
        Everything.stops();
        h.succeed();
    }

    // ---------- key 2 ----------

    private static void flash(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        Mob looks = mob(h, EntityTypes.HUSK, 1.5, 6.5), away = mob(h, EntityTypes.HUSK, 3.5, 6.5);
        looks.setYRot(180);
        looks.setYHeadRot(180);
        away.setYRot(0);
        away.setYHeadRot(0);
        done(h, p, "flash");
        h.assertTrue(Blind.isBlind(looks) && !Blind.isBlind(away), "only whoever looks your way");
        h.assertTrue(DoorLocks.isOpen(p, looks, Authority.POSITION), "the Position lock");
        h.assertTrue(OnceBitten.safeFrom(looks, "door/flash"), "not twice in a row");
        h.succeed();
    }

    private static void screen(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 14.5);
        done(h, p, "black_screen");
        h.runAfterDelay(12, () -> {
            h.assertTrue(Wall.crossedBy(h.getLevel(), husk.getEyePosition(), p.getEyePosition()).size() == 1, "a curtain between you");
            h.assertTrue(DoorLocks.isOpen(p, husk, Authority.CONCEALMENT), "the Concealment lock");
            h.succeed();
        });
    }

    private static void fog(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 8.5);
        done(h, p, "fog");
        h.assertTrue(DoorLocks.isOpen(p, husk, Authority.CONCEALMENT), "the Concealment lock");
        h.assertTrue(!Spells.canBeChosen(husk, p) && Spells.canBeChosen(p, husk), "nobody in it can be aimed at, but by you");
        h.succeed();
    }

    private static void escape(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 16.5);
        h.assertTrue(cast(p, "escape_trick") == AbilityWheel.Result.REFUSED, "it needs another trick first");
        done(h, p, "fog");
        Vec3 from = p.position();
        done(h, p, "escape_trick");
        near(h, Math.min(4, p.position().distanceTo(from)), 4, "away");
        h.assertTrue(FalseBody.of(p).size() == 1, "an image stays");
        Spells.strike(husk, FalseBody.of(p).getFirst(), 5);
        h.assertTrue(DoorLocks.isOpen(p, husk, Authority.SPACE), "whoever strikes it");
        h.succeed();
    }

    private static void freezing(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5);
        done(h, p, "freezing");
        near(h, lost(husk), 6, "6 damage");
        h.assertTrue(husk.hasEffect(MobEffects.SLOWNESS) && DoorLocks.isOpen(p, husk, Authority.SEALS), "slow, the lock of Seals");
        SoulCore.setSequence(p, 3);
        OnceBitten.forget(husk);
        done(h, p, "freezing");
        h.assertTrue(Freeze.isFrozen(husk), "frozen solid from Sequence 3");
        Freeze.thaw(husk);
        h.succeed();
    }

    private static void tumble(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5);
        done(h, p, "tumble");
        h.assertTrue(Root.has(husk, RootRestriction.MOVE), "it lies");
        look(p, 90, 40);
        done(h, p, "tumble");
        h.assertTrue(Zone.isOpen(p, "door_grease"), "aimed at the ground it greases it");
        h.succeed();
    }

    private static void shock(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 10.5), other = mob(h, EntityTypes.HUSK, 3.5, 11.5);
        h.assertTrue(cast(p, "electric_shock") == AbilityWheel.Result.REFUSED, "too far, and nothing conducts");
        h.setBlock(new BlockPos(1, 0, 10), Blocks.IRON_BLOCK);
        done(h, p, "electric_shock");
        near(h, lost(husk), 8, "along iron");
        SoulCore.setSequence(p, 0);
        DoorLocks.openAll(p, husk);
        husk.setHealth(1000);
        done(h, p, "electric_shock");
        h.assertTrue(lost(husk) > 70 && lost(other) > 10, "through every open lock, and on to the next: " + lost(husk));
        h.succeed();
    }

    private static void act(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5);
        int cost = DoorPathway.entry("loud_noise").costFor(p, 1);
        done(h, p, "freezing");
        h.assertTrue(DoorPathway.entry("loud_noise").costFor(p, 1) <= cost / 2 + 1, "the second trick of an Act costs half");
        float before = lost(husk);
        done(h, p, "loud_noise");
        near(h, lost(husk) - before, 12 * 1.06, "Shatter");
        SoulCore.setSequence(p, 6);
        husk.setHealth(1000);
        h.runAfterDelay(85, () -> {
            done(h, p, "freezing");
            husk.setHealth(1000);
            done(h, p, "loud_noise");
            float once = lost(husk);
            h.runAfterDelay(25, () -> {
                h.assertTrue(lost(husk) > once * 1.4, "an Encore: " + lost(husk) + " after " + once);
                h.succeed();
            });
        });
    }

    private static void allActs(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5);
        int[] at = {0};
        for (Acts.Pair pair : Acts.PAIRS) {
            h.runAfterDelay(1 + 100 * at[0], () -> {
                p.setPos(h.absoluteVec(new Vec3(1.5, 1, 1.5)));
                husk.setPos(h.absoluteVec(new Vec3(1.5, 1, 4.5)));
                h.setBlock(new BlockPos(1, 0, 4), Blocks.IRON_BLOCK);
                look(p, 0, 0);
                h.assertTrue(cast(p, pair.first()) != AbilityWheel.Result.REFUSED, pair.first());
            });
            h.runAfterDelay(30 + 100 * at[0]++, () -> {
                p.setPos(h.absoluteVec(new Vec3(1.5, 1, 1.5)));
                husk.setPos(h.absoluteVec(new Vec3(1.5, 1, 4.5)));
                husk.setHealth(1000);
                h.assertTrue(Acts.follows(p, pair.then()) == pair, pair.act().title + " is next");
                h.assertTrue(cast(p, pair.then()) != AbilityWheel.Result.REFUSED, pair.then());
            });
        }
        h.runAfterDelay(100 * at[0] + 20, h::succeed);
    }

    private static void audience(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        float alone = DoorPathway.entry("fog").costFor(p, 1);
        for (int i = 0; i < 4; i++) mob(h, EntityTypes.HUSK, i, 8.5).lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, p.getEyePosition());
        h.assertTrue(Tricks.audience(p) == 4, "four look at you: " + Tricks.audience(p));
        near(h, DoorPathway.entry("fog").costFor(p, 1), Math.round(alone * .8f), "5% cheaper each");
        h.succeed();
    }

    // ---------- key 3 ----------

    private static void slam(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 10.5);
        husk.getAttribute(Attributes.ARMOR).setBaseValue(20);
        DoorLocks.open(p, husk, Authority.DOOR);
        DoorLocks.open(p, husk, Authority.SEALS);
        done(h, p, "slam_the_door");
        near(h, lost(husk), 0, "it takes 0.8 seconds");
        h.runAfterDelay(18, () -> {
            near(h, lost(husk), 14, "8 and 3 for each open lock, past all armour");
            h.assertTrue(DoorLocks.count(p, husk) == 0, "they bang shut");
            h.succeed();
        });
    }

    private static void slamMisses(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        Mob aside = mob(h, EntityTypes.HUSK, 1.5, 10.5);
        done(h, p, "slam_the_door");
        h.runAfterDelay(5, () -> aside.setPos(aside.position().add(2.5, 0, 0)));
        h.runAfterDelay(18, () -> {
            near(h, lost(aside), 0, "two blocks aside and it misses");
            aside.setPos(h.absoluteVec(new Vec3(1.5, 1, 10.5)));
            DoorLocks.open(p, aside, Authority.POSITION);
            done(h, p, "slam_the_door");
            h.runAfterDelay(5, () -> aside.setPos(aside.position().add(2.5, 0, 0)));
            h.runAfterDelay(18, () -> {
                near(h, lost(aside), 11, "with the Position lock open the Door goes along");
                h.succeed();
            });
        });
    }

    private static void slamPlayer(GameTestHelper h) {
        ServerPlayer p = player(h, 3), them = someone(h, 1.5, 8.5);
        DoorLocks.openAll(p, them);
        done(h, p, "slam_the_door");
        h.runAfterDelay(18, () -> {
            near(h, lost(them), 50, "never more than half of a player's health in one blow");
            h.succeed();
        });
    }

    private static void whereabouts(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        h.setBlock(new BlockPos(6, 1, 12), Blocks.DIAMOND_ORE);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 12.5);
        husk.setCustomName(net.minecraft.network.chat.Component.literal("Old Amon"));
        Whereabouts.Found[] found = new Whereabouts.Found[2];
        Whereabouts.find(p, "Diamond Ore", 2000, false, Whereabouts.PLACES, one -> found[0] = one);
        Whereabouts.find(p, "old amon", 2000, true, Whereabouts.SOMEBODY, one -> found[1] = one);
        h.assertTrue(found[0] != null && BlockPos.containing(found[0].at()).equals(h.absolutePos(new BlockPos(6, 1, 12))), "the ore");
        h.assertTrue(found[1] != null && found[1].entity() == husk, "the creature with that name");
        p.getPersistentData().putString("door_ask", "where_are_they");
        p.getPersistentData().putString("door_ask_where_are_they", "old amon");
        done(h, p, "crystal_ball");
        h.runAfterDelay(43, () -> {
            h.assertTrue(DoorLocks.isOpen(p, husk, Authority.POSITION) && CrystalBall.found(p) == husk, "the Crystal Ball finds it and opens the lock");
            h.succeed();
        });
    }

    private static void interference(GameTestHelper h) {
        ServerPlayer p = player(h, 1), them = someone(h, 1.5, 8.5);
        done(h, p, "interference");
        h.assertTrue(Information.blocked(them, p), "whoever asks gets a wrong answer");
        h.assertTrue(!Information.blocked(p, them), "you still read them");
        h.assertTrue(DoorLocks.isOpen(p, them, Authority.POSITION), "from Sequence 1 on whoever looks for you is found");
        Interference.stops();
        net.lukario.circleofinevitability.status.Unreadable.end(p);
        h.succeed();
    }

    private static void dimensionSight(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        ServerLevel sl = h.getLevel();
        Vec3 home = p.position(), there = h.absoluteVec(new Vec3(1.5, 1, 14.5));
        Coordinates.write(p, "There", sl, there, 0);
        p.getPersistentData().putString("door_veil", "There");
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 17.5);
        done(h, p, "dimension_sight");
        h.runAfterDelay(16, () -> {
            h.assertTrue(Elsewhere.isAway(p) && p.position().distanceTo(there) < 3, "you see from there");
            look(p, 0, 0);
            cast(p, "keyhole");
            h.assertTrue(lost(husk) > 0, "and cast from there");
            h.assertTrue(Veils.pulls(p, husk) && husk.position().distanceTo(home) < 6, "and pull it out of the picture: " + h.relativeVec(husk.position()));
            Elsewhere.back(p);
            h.assertTrue(p.position().distanceTo(home) < 1, "home again");
            Passages.closeAll(p, Veils.KIND);
            h.succeed();
        });
    }

    private static void starKey(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 16.5);
        husk.setCustomName(net.minecraft.network.chat.Component.literal("Lost Dog"));
        StarKey.finds(p, "lost dog");
        cast(p, "star_key");
        var doors = Passages.of(p, StandingDoors.FAR);
        h.assertTrue(doors.size() == 1, "press again, and a Door stands there");
        p.setPos(doors.getFirst().at);
        h.runAfterDelay(3, () -> {
            h.assertTrue(p.position().distanceTo(husk.position()) < 8, "it leads to it: " + h.relativeVec(p.position()));
            h.succeed();
        });
    }

    private static void exchange(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 12.5);
        Vec3 mine = p.position(), its = husk.position();
        h.assertTrue(cast(p, "exchange") == AbilityWheel.Result.FREE, "the first");
        look(p, 180, -20);
        done(h, p, "exchange");
        h.runAfterDelay(8, () -> {
            h.assertTrue(p.position().distanceTo(its) < 1.2 && husk.position().distanceTo(mine) < 1.2, "they have changed places");
            h.succeed();
        });
    }

    private static void samePlace(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob a = mob(h, EntityTypes.HUSK, 1.5, 9.5), b = mob(h, EntityTypes.HUSK, 7.5, 7.5);
        a.getAttribute(Attributes.ARMOR).setBaseValue(20);
        h.assertTrue(cast(p, "same_place") == AbilityWheel.Result.FREE, "the first");
        look(p, -45, 0);
        done(h, p, "same_place");
        h.runAfterDelay(10, () -> {
            near(h, lost(a), 90 * 1.06, "90, past all armour (and one open lock)");
            h.assertTrue(lost(b) > 89 && a.position().distanceTo(b.position()) < 1.5, "both, in one place");
            h.succeed();
        });
    }

    private static void lost(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 8.5);
        done(h, p, "lost");
        h.assertTrue(Places.isLost(husk) && Places.ends(husk) != null, "it has lost its place");
        h.succeed();
    }

    private static void whereItWas(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5);
        husk.setHealth(300);
        Vec3 then = husk.position();
        h.runAfterDelay(100, () -> {
            husk.setPos(husk.position().add(0, 0, 4));
            husk.setHealth(900);
            done(h, p, "where_it_was");
            h.runAfterDelay(18, () -> {
                h.assertTrue(husk.position().distanceTo(then) < 1, "it is back");
                near(h, husk.getHealth(), 300, "without its healing");
                h.succeed();
            });
        });
    }

    private static void whereItWillBe(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5);
        h.assertTrue(cast(p, "where_it_will_be") == AbilityWheel.Result.FREE, "whom");
        look(p, 90, 25);
        done(h, p, "where_it_will_be");
        Vec3 from = husk.position();
        h.runAfterDelay(123, () -> {
            h.assertTrue(husk.position().distanceTo(from) > 3 && husk.position().distanceTo(p.position()) < 6, "it is there: " + h.relativeVec(husk.position()));
            h.assertTrue(DoorLocks.count(p, husk) == 7, "with all seven locks open");
            h.succeed();
        });
    }

    private static void mind(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5);
        done(h, p, "where_its_mind_is");
        h.runAfterDelay(16, () -> {
            h.assertTrue(Root.has(husk, RootRestriction.MOVE) && Root.has(husk, RootRestriction.ATTACK), "an empty body");
            look(p, 180, 0);
            done(h, p, "where_its_mind_is");
            h.assertTrue(Times.isSafe(p), "your own body is safe");
            p.hurtServer(h.getLevel(), h.getLevel().damageSources().mobAttack(husk), 10);
            near(h, lost(p), 0, "nothing reaches it");
            h.assertTrue(cast(p, "where_its_mind_is") == AbilityWheel.Result.FREE && !Times.isSafe(p), "back again");
            h.succeed();
        });
    }

    // ---------- by itself ----------

    private static void hardToKeep(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Root.apply(p, 100, RootRestriction.MOVE);
        near(h, Root.ticksLeft(p, RootRestriction.MOVE), 75, "a quarter sooner");
        SoulCore.setSequence(p, 5);
        Root.remove(p);
        Root.apply(p, 100, RootRestriction.MOVE);
        near(h, Root.ticksLeft(p, RootRestriction.MOVE), 50, "half");
        SoulCore.setSequence(p, 3);
        Root.remove(p);
        Root.apply(p, 400, RootRestriction.MOVE);
        h.runAfterDelay(44, () -> {
            h.assertTrue(!Root.has(p, RootRestriction.MOVE), "never longer than two seconds");
            h.succeed();
        });
    }

    private static void growth(GameTestHelper h) {
        h.assertTrue(DoorGrowth.GROWTH.describe("flash", "It blinds.", 8).contains("Next, at Sequence 7"), "the next step is named");
        h.assertTrue(DoorGrowth.GROWTH.stepsAt(4).size() >= 8, "becoming half a god changes much");
        near(h, DoorGrowth.SLAM.at(0) + 7 * DoorGrowth.SLAM_LOCK.at(0), 204, "the Slam at 0, before it does half as much again");
        ServerPlayer p = player(h, 6);
        near(h, DoorPathway.grown(p, 8, 10), 13, "15% for each Sequence");
        h.succeed();
    }

    private static void guide(GameTestHelper h) {
        var guide = DoorGuide.guide();
        h.assertTrue(guide.cards().size() > 50, "the guide has all of it: " + guide.cards().size());
        for (var card : guide.cards()) {
            h.assertTrue(!card.summary().isBlank(), card.name() + " says what it does");
            h.assertTrue(DoorKeysGameTests.class.getResource("/assets/circle_of_inevitability/textures/gui/" + card.icon() + ".png") != null, "the icon " + card.icon());
        }
        h.succeed();
    }

    private static void mobs(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5);
        BeyonderMobs.make(husk, DoorPathway.PATHWAY, 7);
        husk.setTarget(p);
        for (var one : net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities.of(DoorPathway.PATHWAY)) one.cast().run(husk, p, h.getLevel());
        h.assertTrue(DoorLocks.count(husk, p) >= 1, "a creature opens your locks: " + DoorLocks.count(husk, p));
        h.runAfterDelay(20, () -> {
            h.assertTrue(lost(p) > 0, "and hurts");
            h.succeed();
        });
    }
}
