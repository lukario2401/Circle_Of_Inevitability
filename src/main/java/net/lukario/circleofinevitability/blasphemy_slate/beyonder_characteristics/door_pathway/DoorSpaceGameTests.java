package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorKeysGameTests.*;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.combat.AirSwings;
import net.lukario.circleofinevitability.combat.Confiscated;
import net.lukario.circleofinevitability.combat.EatenBlocks;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.FalseBody;
import net.lukario.circleofinevitability.combat.SightLimit;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Freeze;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.Flight;
import net.lukario.circleofinevitability.status.Invulnerable;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Tempo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/** Key 5 of the Door Pathway. Run: ./gradlew runGameTestServer -PonlyTests=door_pathway_space_* */
public final class DoorSpaceGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        test("blink", DoorSpaceGameTests::blink);
        test("blink_behind", DoorSpaceGameTests::blinkBehind);
        test("blink_images", DoorSpaceGameTests::blinkImages);
        test("travel", DoorSpaceGameTests::travel);
        test("travel_banned", DoorSpaceGameTests::travelBanned);
        test("travel_under", DoorSpaceGameTests::travelUnder);
        test("coordinate", DoorSpaceGameTests::coordinate);
        test("hand", DoorSpaceGameTests::hand);
        test("hand_things", DoorSpaceGameTests::handThings);
        test("hand_catches", DoorSpaceGameTests::handCatches);
        test("hand_takes", DoorSpaceGameTests::handTakes);
        test("hand_top", DoorSpaceGameTests::handTop);
        test("exile", DoorSpaceGameTests::exile);
        test("exile_doors", DoorSpaceGameTests::exileDoors);
        test("treasury", DoorSpaceGameTests::treasury);
        test("tearing", DoorSpaceGameTests::tearing);
        test("cut", DoorSpaceGameTests::cut);
        test("collapse", DoorSpaceGameTests::collapse);
        test("astral", DoorSpaceGameTests::astral);
        test("mirror", DoorSpaceGameTests::mirror);
        test("underworld", DoorSpaceGameTests::underworld);
        test("dreams", DoorSpaceGameTests::dreams);
        test("cosmos", DoorSpaceGameTests::cosmos);
        test("higher", DoorSpaceGameTests::higher);
        test("crowd", DoorSpaceGameTests::crowd);
        test("planets", DoorSpaceGameTests::planets);
        test("world_hands", DoorSpaceGameTests::worldHands);
        test("world_rules", DoorSpaceGameTests::worldRules);
        test("world_end", DoorSpaceGameTests::worldEnd);
        test("everywhere", DoorSpaceGameTests::everywhere);
        test("mob_blink", DoorSpaceGameTests::mobBlink);
        test("mob_exile", DoorSpaceGameTests::mobExile);
        test("mob_nine", DoorSpaceGameTests::mobNine);
    }

    private static void test(String name, Consumer<GameTestHelper> what) { FUNCTIONS.register("door_pathway_space_" + name, () -> what); }

    private DoorSpaceGameTests() {}

    private static Vec3 at(GameTestHelper h, double x, double y, double z) { return h.absoluteVec(new Vec3(x, y, z)); }

    private static void blink(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        Vec3 from = p.position();
        done(h, p, "blink");
        near(h, p.getZ() - from.z, 12, "12 blocks where you look");
        h.assertTrue(StandingDoors.of(p).size() == 1, "a Door stays where you were");
        h.assertTrue(FalseBody.of(p).size() == 1 && FalseBody.of(p).getFirst().position().distanceTo(from) < .1, "and an image of you");
        p.setPos(from);
        Root.apply(p, 100, RootRestriction.TELEPORT);
        done(h, p, "blink");
        near(h, p.getZ() - from.z, 6, "a ban only shortens it");
        h.succeed();
    }

    private static void blinkBehind(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 8.5);
        husk.setYRot(180);
        husk.setYHeadRot(180);
        husk.setYBodyRot(180);
        done(h, p, "blink");
        h.assertTrue(p.getZ() > husk.getZ() && p.distanceTo(husk) < 3, "behind it: " + p.position().subtract(husk.position()));
        near(h, lost(husk), 10, "space tears where you arrive");
        h.assertTrue(Blink.justBlinked(p), "a Blink that has just happened");
        float full = Spells.costFor(p, 100);
        h.assertTrue(full <= 75.1f, "what follows costs a quarter less: " + full);
        h.succeed();
    }

    private static void blinkImages(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 9.5);
        done(h, p, "keyhole");
        look(p, 90, 30);
        p.setPos(at(h, 9.5, 1, 1.5));
        done(h, p, "blink");
        husk.setHealth(1000);
        h.runAfterDelay(20, () -> {
            h.assertTrue(lost(husk) > 0, "the image repeats your last attack");
            for (int i = 0; i < 5; i++) {
                p.setPos(at(h, 9.5, 1, 1.5));
                done(h, p, "blink");
            }
            h.assertTrue(FalseBody.of(p).stream().filter(LivingEntity::isAlive).count() == 3, "three images at most: " + FalseBody.of(p).size());
            h.succeed();
        });
    }

    private static void travel(GameTestHelper h) {
        ServerPlayer p = player(h, 5), friend = someone(h, 3.5, 3.5);
        for (int x = -2; x <= 5; x++) for (int z = -2; z <= 5; z++) h.setBlock(new BlockPos(x, 20, z), Blocks.STONE);
        h.addCleanup(ok -> { for (int x = -2; x <= 5; x++) for (int z = -2; z <= 5; z++) h.setBlock(new BlockPos(x, 20, z), Blocks.AIR); });
        h.assertTrue(Travels.names(p, h.getLevel(), "down"), "a Coordinate is written");
        p.setPos(at(h, 1.5, 21, 1.5));
        Kept.choose(p, "travel", "place|down");
        done(h, p, "travelers_door");
        h.runAfterDelay(12, () -> p.setPos(at(h, 1.5, 21, 3.9)));
        h.runAfterDelay(18, () -> h.assertTrue(Concealment.isHidden(p), "on the way through the Spirit World"));
        h.runAfterDelay(50, () -> {
            h.assertTrue(p.position().distanceTo(at(h, 1.5, 1, 1.5)) < 2, "there: " + p.position());
            h.assertTrue(!Concealment.isHidden(p), "and seen again");
            h.succeed();
        });
    }

    private static void travelBanned(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        Travels.names(p, h.getLevel(), "here");
        Kept.choose(p, "travel", "place|here");
        Root.apply(p, 100, RootRestriction.TELEPORT);
        done(h, p, "travelers_door");
        h.assertTrue(Concealment.ticksLeft(p) > 100, "you fade into the Spirit World");
        h.succeed();
    }

    private static void travelUnder(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 12.5);
        Travels.names(p, h.getLevel(), "here");
        Kept.choose(p, "travel", "place|here");
        p.setPos(at(h, 1.5, 1, 6.5));
        done(h, p, "travelers_door");
        h.runAfterDelay(14, () -> {
            h.assertTrue(husk.position().distanceTo(at(h, 1.5, 1, 1.5)) < 3 && p.position().distanceTo(at(h, 1.5, 1, 6.5)) < .5, "it goes, and you stay: " + husk.position().subtract(at(h, 1.5, 1, 1.5)) + ", " + p.position().subtract(at(h, 1.5, 1, 6.5)));
            h.assertTrue(DoorLocks.isOpen(p, husk, Authority.SPACE), "its Space lock is open");
            h.succeed();
        });
    }

    private static void coordinate(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        for (int i = 0; i < 6; i++) if (Coordinates.all(p).size() < Coordinates.MOST.intAt(5)) Travels.names(p, h.getLevel(), "place " + i);
        h.assertTrue(Coordinates.all(p).size() == 4, "four at Sequence 5");
        h.assertTrue(cast(p, "coordinate") == AbilityWheel.Result.REFUSED, "and no more");
        SoulCore.setSequence(p, 4);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5);
        done(h, p, "coordinate");
        h.assertTrue(Travels.pins(p).size() == 1 && Travels.pins(p).getFirst().who().equals(husk.getUUID()), "from Sequence 4 on it is pinned on somebody");
        SoulCore.setSequence(p, 0);
        p.setHealth(80);
        Travels.names(p, h.getLevel(), "well");
        p.setHealth(5);
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
        h.assertTrue(Travels.returns(p, "well") && p.getHealth() == 80 && !p.hasEffect(MobEffects.POISON), "at 0 it remembers you as you were");
        h.succeed();
    }

    private static void hand(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 8.5);
        husk.setNoAi(false);
        done(h, p, "invisible_hand");
        h.runAfterDelay(16, () -> h.assertTrue(husk.getY() > at(h, 0, 1, 0).y + 1 && DoorLocks.isOpen(p, husk, Authority.SPACE), "it is lifted, and its Space lock is open"));
        h.runAfterDelay(100, () -> {
            h.assertTrue(lost(husk) >= 12, "it lands hard: " + lost(husk));
            h.succeed();
        });
    }

    private static void handThings(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        ItemEntity thing = new ItemEntity(h.getLevel(), at(h, 1.5, 1, 9.5).x, at(h, 1.5, 1, 9.5).y, at(h, 1.5, 1, 9.5).z, new ItemStack(Items.DIAMOND), 0, 0, 0);
        h.getLevel().addFreshEntity(thing);
        look(p, 0, 11);
        done(h, p, "invisible_hand");
        h.runAfterDelay(12, () -> {
            h.assertTrue(p.getInventory().contains(new ItemStack(Items.DIAMOND)) || thing.distanceTo(p) < 1.5, "it comes to you");
            h.succeed();
        });
    }

    private static void handCatches(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 12.5);
        Arrow arrow = new Arrow(h.getLevel(), husk, new ItemStack(Items.ARROW), null);
        arrow.setPos(at(h, 1.5, 2.4, 8.5));
        arrow.setDeltaMovement(0, 0, -.6);
        h.getLevel().addFreshEntity(arrow);
        done(h, p, "invisible_hand");
        h.assertTrue(arrow.getOwner() == p && arrow.getDeltaMovement().z > 0, "it is caught and thrown back");
        h.succeed();
    }

    private static void handTakes(GameTestHelper h) {
        ServerPlayer p = player(h, 2), them = someone(h, 1.5, 6.5);
        SoulCore.setPathway(them, "Sun");
        SoulCore.setSequence(them, 5);
        them.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
        done(h, p, "invisible_hand");
        h.onEachTick(() -> { if (them.isAlive()) them.doTick(); });
        h.runAfterDelay(12, () -> h.assertTrue(them.getMainHandItem().isEmpty() && Confiscated.isMissing(them), "its sword is gone"));
        h.runAfterDelay(130, () -> {
            h.assertTrue(them.getMainHandItem().is(Items.DIAMOND_SWORD) && !Confiscated.isMissing(them), "and back after 5 seconds");
            Confiscated.take(them, Confiscated.HANDS, 1000, p.position());
            Confiscated.giveBack(them);
            h.assertTrue(them.getMainHandItem().is(Items.DIAMOND_SWORD), "nothing is ever lost");
            h.succeed();
        });
    }

    private static void handTop(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob a = mob(h, EntityTypes.HUSK, 1.5, 8.5), b = mob(h, EntityTypes.HUSK, 3.5, 9.5), c = mob(h, EntityTypes.HUSK, -.5, 9.5);
        for (Mob one : List.of(a, b, c)) one.setNoAi(false);
        done(h, p, "invisible_hand");
        h.runAfterDelay(60, () -> {
            for (Mob one : List.of(a, b, c)) h.assertTrue(lost(one) >= 10, "it holds everybody and squeezes: " + lost(one));
            h.succeed();
        });
    }

    private static void exile(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5);
        BeyonderMobs.make(husk, "Sun", 5);
        TestKit.health(husk, 1000, 1000);
        h.assertTrue(cast(p, "exile") == AbilityWheel.Result.REFUSED, "it needs control");
        for (Authority one : List.of(Authority.DOOR, Authority.POSITION, Authority.SEALS)) DoorLocks.open(p, husk, one);
        Kept.choose(p, "exile", "darkness");
        done(h, p, "exile");
        h.runAfterDelay(SpaceFx.EXILED + 5, () -> {
            h.assertTrue(Exile.isExiled(husk) && Exile.ticksLeft(husk) > 220, "it is out of the world for 12 seconds, great as it is: " + Exile.ticksLeft(husk));
            Exile.bringBack(husk);
        });
        h.runAfterDelay(SpaceFx.EXILED + 12, () -> {
            h.assertTrue(lost(husk) >= 40, "it has taken 40: " + lost(husk));
            h.assertTrue(DoorLocks.count(p, husk) >= 6, "with every lock open: " + DoorLocks.count(p, husk));
            h.succeed();
        });
    }

    private static void exileDoors(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5);
        husk.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        ExileDoors.comes(p, h.getLevel(), husk, SpaceFx.ExileDoor.WAR);
        h.assertTrue(husk.getMainHandItem().isEmpty(), "the war keeps its weapon");
        near(h, lost(husk), 40, "40 damage");
        husk.setHealth(1000);
        DoorLocks.LOCKS.shut(husk);
        ExileDoors.comes(p, h.getLevel(), husk, SpaceFx.ExileDoor.STORM);
        near(h, lost(husk), 80, "the storm: 40 more");
        ExileDoors.comes(p, h.getLevel(), husk, SpaceFx.ExileDoor.FROZEN_SEA);
        h.assertTrue(Freeze.isFrozen(husk), "the sea: frozen");
        husk.setHealth(100);
        ExileDoors.comes(p, h.getLevel(), husk, SpaceFx.ExileDoor.MEADOW);
        h.assertTrue(husk.getHealth() > 240, "the meadow: healed by a fifth, " + husk.getHealth());
        h.succeed();
    }

    private static void treasury(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        Mob cow = mob(h, EntityTypes.COW, 1.5, 6.5);
        ExileDoors.comes(p, h.getLevel(), cow, SpaceFx.ExileDoor.TREASURY);
        cow.invulnerableTime = 0;
        cow.hurtServer(h.getLevel(), p.damageSources().playerAttack(p), 100000);
        h.runAfterDelay(5, () -> {
            h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(cow.position(), cow.position()).inflate(6)).size() >= 3, "it dies laden");
            h.succeed();
        });
    }

    private static void tearing(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 3.5);
        h.addCleanup(ok -> EatenBlocks.restoreAll(h.getLevel()));
        done(h, p, "space_tearing");
        h.runAfterDelay(SpaceFx.TEARS + 2, () -> {
            near(h, lost(husk), 70, "70 that nothing softens");
            h.assertTrue(DoorLocks.isOpen(p, husk, Authority.SPACE), "its Space lock is open");
        });
        h.runAfterDelay(SpaceFx.TEARS + 60, () -> {
            h.assertTrue(lost(husk) >= 70 + 16, "the rift goes on: " + lost(husk));
            h.succeed();
        });
    }

    private static void cut(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 16.5);
        h.addCleanup(ok -> EatenBlocks.restoreAll(h.getLevel()));
        done(h, p, "space_tearing");
        h.runAfterDelay(4, () -> {
            h.assertTrue(lost(husk) >= 70 * 1.45, "through everything: " + lost(husk));
            h.succeed();
        });
    }

    private static void collapse(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 12.5), weak = mob(h, EntityTypes.HUSK, 3.5, 12.5);
        TestKit.health(weak, 100, 100);
        TestKit.health(husk, 1000, 1000);
        h.addCleanup(ok -> EatenBlocks.restoreAll(h.getLevel()));
        done(h, p, "collapse");
        h.runAfterDelay(SpaceFx.COLLAPSES + 6, () -> {
            h.assertTrue(lost(husk) >= 250 && husk.isAlive(), "250: " + lost(husk));
            h.assertTrue(!weak.isAlive(), "and whatever has less than 30% left is gone");
            h.succeed();
        });
    }

    private static void astral(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5);
        Kept.choose(p, "wander", "astral");
        done(h, p, "wander");
        h.runAfterDelay(14, () -> {
            h.assertTrue(Wander.isAmongStars(p) && Flight.has(p) && Invulnerable.isGranted(p), "you fly among the stars");
            husk.invulnerableTime = 0;
            husk.hurtServer(h.getLevel(), p.damageSources().playerAttack(p), 5);
            h.assertTrue(!Wander.isAmongStars(p) && !Invulnerable.isGranted(p), "until you strike");
            near(h, p.getAbilities().getFlyingSpeed(), .05, "and fly as before");
            h.succeed();
        });
    }

    private static void mirror(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        h.setBlock(new BlockPos(1, 2, 3), Blocks.GLASS);
        for (int y = 1; y < 4; y++) for (int x = 0; x < 4; x++) h.setBlock(new BlockPos(x, y, 18), Blocks.GLASS);
        Kept.choose(p, "wander", "mirror");
        done(h, p, "wander");
        h.runAfterDelay(14, () -> {
            h.assertTrue(Concealment.isHidden(p) && Wander.isInMirror(p), "behind every pane");
            h.setBlock(new BlockPos(1, 2, 3), Blocks.AIR);
            done(h, p, "wander");
            h.assertTrue(p.getZ() > at(h, 0, 0, 14).z && !Concealment.isHidden(p), "out of the other one: " + p.position());
            h.succeed();
        });
    }

    private static void underworld(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5), cow = mob(h, EntityTypes.COW, 4.5, 6.5);
        TestKit.health(husk, 20, 20);
        Kept.choose(p, "wander", "underworld");
        done(h, p, "wander");
        h.runAfterDelay(20, () -> {
            h.assertTrue(!husk.isAlive() && cow.isAlive(), "the dead go home, the living stay");
            h.succeed();
        });
    }

    private static void dreams(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5);
        Kept.choose(p, "wander", "dream");
        done(h, p, "wander");
        h.assertTrue(Slumber.isAsleep(husk), "it sleeps");
        h.assertTrue(DoorLocks.isOpen(p, husk, Authority.POSITION) && DoorLocks.isOpen(p, husk, Authority.CONCEALMENT), "with two locks open");
        h.assertTrue(cast(p, "wander") == AbilityWheel.Result.REFUSED, "nobody falls for it twice in a row");
        h.succeed();
    }

    private static void cosmos(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5), beside = mob(h, EntityTypes.HUSK, 3.5, 6.5);
        husk.setNoAi(false);
        Kept.choose(p, "wander", "cosmos");
        done(h, p, "wander");
        h.runAfterDelay(16, () -> h.assertTrue(husk.getY() > at(h, 0, 20, 0).y, "40 blocks up: " + husk.getY() + " over " + at(h, 0, 1, 0).y));
        h.runAfterDelay(160, () -> {
            h.assertTrue(lost(husk) >= 60, "it lands: " + lost(husk));
            h.assertTrue(lost(beside) >= 60, "on whoever stood beside it: " + lost(beside));
            h.succeed();
        });
    }

    private static void higher(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        for (int x = -2; x < 6; x++) for (int y = 1; y < 5; y++) h.setBlock(new BlockPos(x, y, 6), Blocks.STONE);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 10.5);
        Kept.choose(p, "wander", "higher");
        done(h, p, "wander");
        h.runAfterDelay(15, () -> {
            h.assertTrue(EntitySight.left(p, husk) > 0, "you see through the wall");
            husk.setHealth(1000);
            AirSwings.swung(p);
            h.assertTrue(lost(husk) > 0, "and strike through it");
            h.succeed();
        });
    }

    private static void crowd(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob husk = mob(h, EntityTypes.HUSK, 4.5, 12.5);
        husk.setNoAi(false);
        husk.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        look(p, 0, 12);
        done(h, p, "make_them_wander");
        h.assertTrue(husk.getMainHandItem().isEmpty(), "it lays down what it carries");
        look(p, 0, 60);
        h.runAfterDelay(90, () -> {
            h.assertTrue(husk.distanceTo(p) < 4, "it walks to where you point: " + husk.distanceTo(p));
            h.succeed();
        });
    }

    private static void planets(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 9.5);
        done(h, p, "nine_planets");
        h.assertTrue(FalseBody.of(p).size() == 8, "nine of you: " + FalseBody.of(p).size());
        p.setHealth(100);
        p.hurtServer(h.getLevel(), p.damageSources().mobAttack(husk), 20);
        near(h, lost(p), 0, "a blow does not find you");
        h.assertTrue(FalseBody.of(p).stream().filter(LivingEntity::isAlive).count() == 7, "it destroys another");
        h.runAfterDelay(50, () -> {
            h.assertTrue(lost(husk) >= 50, "25 a second: " + lost(husk));
            h.assertTrue(Tempo.of(husk) <= .5, "half as fast");
            h.succeed();
        });
    }

    private static void worldHands(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 9.5);
        husk.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
        Kept.chooseAll(p, "rules", List.of("no_weapon", "no_distance", "no_hurry"));
        done(h, p, "another_world");
        h.runAfterDelay(SpaceFx.WORLD_STANDS + 30, () -> {
            h.assertTrue(AnotherWorld.stands(p) && AnotherWorld.bound(husk, SpaceFx.Rule.NO_HURRY), "the kingdom stands");
            h.assertTrue(Tempo.of(husk) <= .5, "no hurry");
            p.setHealth(100);
            p.invulnerableTime = 0;
            p.hurtServer(h.getLevel(), p.damageSources().mobAttack(husk), 40);
            h.assertTrue(lost(p) < 6, "no weapon: " + lost(p));
            look(p, 40, 0);
            husk.setHealth(1000);
            AirSwings.swung(p);
            h.assertTrue(lost(husk) > 0, "no distance");
            AnotherWorld.ends(p.getUUID());
            h.succeed();
        });
    }

    private static void worldRules(GameTestHelper h) {
        ServerPlayer p = player(h, 0), them = someone(h, 1.5, 9.5);
        SoulCore.setPathway(them, DoorPathway.PATHWAY);
        SoulCore.setSequence(them, 5);
        Mob husk = mob(h, EntityTypes.HUSK, 4.5, 9.5);
        husk.setHealth(100);
        Kept.chooseAll(p, "rules", List.of("no_second_time", "no_healing", "no_light"));
        done(h, p, "another_world");
        h.runAfterDelay(SpaceFx.WORLD_STANDS + 30, () -> {
            husk.heal(50);
            near(h, husk.getHealth(), 100, "no healing");
            h.assertTrue(SightLimit.isOn(them, "door_world") && Blind.isBlind(husk), "no light");
            look(them, 90, 0);
            done(h, them, "keyhole");
            h.assertTrue(cast(them, "keyhole") == AbilityWheel.Result.REFUSED, "no second time");
            done(h, p, "keyhole");
            done(h, p, "keyhole");
            AnotherWorld.ends(p.getUUID());
            h.succeed();
        });
    }

    private static void worldEnd(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 9.5);
        Kept.chooseAll(p, "rules", List.of("no_end", "no_names", "no_way_out"));
        done(h, p, "another_world");
        h.runAfterDelay(SpaceFx.WORLD_STANDS + 5, () -> {
            husk.setHealth(1000);
            done(h, p, "keyhole");
            float once = lost(husk);
            h.runAfterDelay(14, () -> {
                h.assertTrue(lost(husk) > once * 1.8, "what you do happens twice: " + once + ", " + lost(husk));
                AnotherWorld.ends(p.getUUID());
                h.succeed();
            });
        });
    }

    private static void everywhere(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob a = mob(h, EntityTypes.HUSK, 1.5, 9.5), b = mob(h, EntityTypes.COW, 8.5, -5.5);
        done(h, p, "everywhere");
        p.hurtServer(h.getLevel(), p.damageSources().mobAttack(a), 40);
        h.assertTrue(lost(p) <= 4.1, "a tenth: " + lost(p));
        done(h, p, "ignition");
        h.runAfterDelay(6, () -> {
            h.assertTrue(lost(a) > 0 || a.isOnFire(), "the one before you burns");
            h.assertTrue(lost(b) > 0 || b.isOnFire(), "and the one far behind you");
            h.succeed();
        });
    }

    // ---------- the creatures ----------

    private static void mobBlink(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 12.5);
        BeyonderMobs.make(husk, DoorPathway.PATHWAY, 2);
        husk.setTarget(p);
        for (var one : MobAbilities.of(DoorPathway.PATHWAY)) if (one.name().equals("Blink")) h.assertTrue(one.cast().run(husk, p, h.getLevel()), "it Blinks");
        h.assertTrue(husk.getZ() < p.getZ() && husk.distanceTo(p) < 3, "behind you: " + husk.position().subtract(p.position()));
        h.assertTrue(StandingDoors.of(husk).size() == 1, "and leaves its Door");
        h.assertTrue(DoorPermissions.lands(p, h.getLevel(), at(h, 1.5, 1, 9.5)) instanceof Vec3 lands && lands.distanceTo(husk.position()) < 4, "your pearl lands in front of it");
        h.succeed();
    }

    private static void mobExile(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5);
        BeyonderMobs.make(husk, DoorPathway.PATHWAY, 4);
        h.assertTrue(ExileDoors.falls(husk, h.getLevel(), p, SpaceFx.ExileDoor.DARKNESS, DoorMobs.EXILES), "you fall");
        h.runAfterDelay(SpaceFx.EXILED + 5, () -> h.assertTrue(Exile.isExiled(p), "out of the world"));
        h.runAfterDelay(SpaceFx.EXILED + DoorMobs.EXILES + 10, () -> {
            h.assertTrue(p.isAlive() && !Exile.isExiled(p), "and back after 4 seconds");
            h.succeed();
        });
    }

    private static void mobNine(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 9.5);
        BeyonderMobs.make(husk, DoorPathway.PATHWAY, 1);
        husk.setNoAi(true);                                                    // (or it Blinks away now and then)
        husk.setTarget(p);
        for (var one : MobAbilities.of(DoorPathway.PATHWAY)) if (one.name().equals("Nine Planets")) h.assertTrue(one.cast().run(husk, p, h.getLevel()), "nine of it");
        h.runAfterDelay(10, () -> {
            h.assertTrue(h.getLevel().getEntitiesOfClass(Husk.class, husk.getBoundingBox().inflate(8)).size() == 9, "nine of it stand there");
            h.assertTrue(lost(p) > 0, "and tear at you");
            h.succeed();
        });
    }
}
