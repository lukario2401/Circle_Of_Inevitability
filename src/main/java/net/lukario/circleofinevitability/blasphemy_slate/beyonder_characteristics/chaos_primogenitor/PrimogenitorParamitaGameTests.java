package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Scenery;
import net.lukario.circleofinevitability.combat.Seclusion;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.mount.Coach;
import net.lukario.circleofinevitability.status.Flight;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/** Paramita and the Carriage of the Chaos Primogenitor Pathway, combat/Scenery, combat/Seclusion and mount/Coach. */
public final class PrimogenitorParamitaGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("chaos_primogenitor_scenery", () -> PrimogenitorParamitaGameTests::scenery);
        FUNCTIONS.register("chaos_primogenitor_paramita", () -> PrimogenitorParamitaGameTests::paramita);
        FUNCTIONS.register("chaos_primogenitor_paramita_dead", () -> PrimogenitorParamitaGameTests::dead);
        FUNCTIONS.register("chaos_primogenitor_paramita_underworld", () -> PrimogenitorParamitaGameTests::underworld);
        FUNCTIONS.register("chaos_primogenitor_paramita_lake", () -> PrimogenitorParamitaGameTests::lake);
        FUNCTIONS.register("chaos_primogenitor_carriage", () -> PrimogenitorParamitaGameTests::carriage);
    }

    private PrimogenitorParamitaGameTests() {}

    private static ServerPlayer caster(GameTestHelper h, int sequence) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.getAbilities().instabuild = false;
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 1.5));
        p.setPos(at.x, at.y, at.z);
        SoulCore.setPathway(p, ChaosPrimogenitor.PATHWAY);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        p.setHealth(p.getMaxHealth());
        h.addCleanup(ok -> {
            for (PrimogenitorPart part : ChaosPrimogenitor.PARTS) part.leaves(p);
            ChaosPrimogenitor.clearState(p);
            SoulCore.setPathway(p, "none");
            p.discard();
        });
        return p;
    }

    private static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, double x, double z) {
        T mob = h.spawnWithNoFreeWill(type, new Vec3(x, 1, z));
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        mob.setNoGravity(true);
        mob.setHealth(mob.getMaxHealth());
        return mob;
    }

    /** So far up that a place of 32 blocks reaches no other test: each test here has a height of its own. */
    private static void up(int blocks, LivingEntity... all) {
        for (LivingEntity one : all) one.setPos(one.position().add(0, blocks, 0));
    }

    /** The picture changes, the world does not. Only what is the same to the touch is swapped. */
    private static void scenery(GameTestHelper h) {
        ServerPlayer p = caster(h, 4);
        ServerLevel sl = h.getLevel();
        BlockPos grass = new BlockPos(0, 1, 0), log = new BlockPos(0, 1, 1), slab = new BlockPos(0, 1, 2), water = new BlockPos(2, 1, 2);
        h.setBlock(grass, Blocks.GRASS_BLOCK);
        h.setBlock(log, Blocks.OAK_LOG);
        h.setBlock(slab, Blocks.OAK_SLAB);
        h.setBlock(water, Blocks.WATER);
        for (String kind : List.of("wilderness", "orchard", "underworld", "black_lake", "eyrie"))
            h.assertTrue(sl.registryAccess().lookupOrThrow(Registries.BIOME).get(ResourceKey.create(Registries.BIOME,
                    Identifier.fromNamespaceAndPath("circle_of_inevitability", "paramita_" + kind))).isPresent(), "Its sky is written: " + kind);
        Scenery.Look look = Scenery.look().ground(Blocks.CALCITE).wood(Blocks.BONE_BLOCK)
                .turns(state -> state.is(Blocks.OAK_SLAB), Blocks.STONE).turns(state -> state.is(Blocks.WATER), Blocks.AIR)
                .biome("circle_of_inevitability:paramita_wilderness").fog(0xFFFFFF, 10, 20);
        Scenery place = Scenery.at(look, p.position(), 6).lasts(200).open(p, sl, "test_scenery");
        h.addCleanup(ok -> place.end());
        h.runAfterDelay(12, () -> {
            h.assertTrue(place.isSeenBy(p), "Whoever stands in it sees it");
            sees(h, place, grass, Blocks.CALCITE);
            sees(h, place, log, Blocks.BONE_BLOCK);
            sees(h, place, slab, Blocks.OAK_SLAB);
            sees(h, place, water, Blocks.WATER);
            h.assertBlockPresent(Blocks.GRASS_BLOCK, grass);
            h.assertBlockPresent(Blocks.OAK_LOG, log);
            h.setBlock(slab, Blocks.DIRT);                                          // a real change is seen as the place would have it
            p.setPos(p.position().add(0, 40, 0));
        });
        h.runAfterDelay(24, () -> {
            sees(h, place, slab, Blocks.CALCITE);
            h.assertFalse(place.isSeenBy(p), "Whoever leaves it does not");
            Scenery.close(p, "test_scenery");
            h.assertFalse(Scenery.isOpen(p, "test_scenery"), "It is closed");
            sees(h, place, grass, Blocks.GRASS_BLOCK);
            h.succeed();
        });
    }

    private static void sees(GameTestHelper h, Scenery place, BlockPos pos, Block block) {
        h.assertTrue(place.seen(h.absolutePos(pos)).is(block), "Seen there: " + place.seen(h.absolutePos(pos)) + ", wanted " + block);
    }

    /** It pulls in who carries a seed, shuts the others out, is their ground, and everybody is back where they were. */
    private static void paramita(GameTestHelper h) {
        ServerPlayer p = caster(h, 4);
        ServerLevel sl = h.getLevel();
        Mob seeded = mob(h, EntityTypes.HUSK, 1.5, 1.5), other = mob(h, EntityTypes.HUSK, 1.5, 1.5);
        up(300, p);
        Vec3 far = p.position().add(0, 40, 0), beside = far.add(2, 0, 0);
        seeded.setPos(far);
        other.setPos(beside);
        h.assertTrue(PrimogenitorSeeds.plant(p, seeded) != null, "A husk carries a seed at Sequence 4");
        h.assertTrue(PrimogenitorParamita.paramita(p, sl) == AbilityWheel.Result.DONE, "It unfolds");
        PrimogenitorParamita.Land land = PrimogenitorParamita.of(p);
        h.assertTrue(land != null && land.radius == 32 && land.ticksLeft() == 800, "32 blocks, 40 seconds");
        h.assertTrue(land.covers(seeded.position()) && !land.covers(other.position()), "The one with the seed is pulled in, the other is not: " + seeded.position());
        h.assertTrue(PrimogenitorLands.strength(p) == 1.5f && Scenery.isOpen(p, PrimogenitorParamita.NAME), "Their own ground, and it looks different");
        h.assertTrue(Seclusion.isApart(p, other) && !Seclusion.isApart(p, seeded) && !Spells.isEnemy(p, other), "Nobody outside is within reach");
        h.assertFalse(seeded.hurtServer(sl, sl.damageSources().mobAttack(other), 5), "Nothing from outside reaches in");
        h.assertTrue(seeded.hurtServer(sl, sl.damageSources().playerAttack(p), 1), "What is inside does");
        h.assertTrue(PrimogenitorParamita.paramita(p, sl) == AbilityWheel.Result.FREE && !PrimogenitorParamita.isUnfolded(p), "Cast again it folds, for free");
        h.assertTrue(seeded.position().distanceTo(far) < 6, "It is back where it was: " + seeded.position().distanceTo(far));
        h.assertFalse(Seclusion.isApart(p, other) || PrimogenitorLands.onGround(p), "And the world is whole");
        SoulCore.setSequence(p, 1);
        PrimogenitorParamita.unfold(p, sl);
        h.assertTrue(PrimogenitorParamita.of(p).radius == 48 && PrimogenitorParamita.of(p).ticksLeft() == 1800, "The root holds: 48 blocks, a minute and a half");
        h.succeed();
    }

    /** Two of the dead every five seconds, on the owner's side, and gone with the place. */
    private static void dead(GameTestHelper h) {
        ServerPlayer p = caster(h, 4);
        up(90, p);
        PrimogenitorParamita.unfold(p, h.getLevel(), PrimogenitorParamita.WILDERNESS);
        h.runAfterDelay(104, () -> {
            PrimogenitorParamita.Land land = PrimogenitorParamita.of(p);
            h.assertTrue(land != null && land.standing() == 2, "Two got up: " + (land == null ? "gone" : land.standing()));
            List<Mob> up = List.copyOf(land.own);
            h.assertTrue(up.stream().allMatch(one -> Marionette.isMarionetteOf(one, p) && Spells.isFriend(p, one)), "They fight for whoever unfolded it");
            PrimogenitorParamita.fold(p);
            h.assertTrue(up.stream().allMatch(Mob::isRemoved), "And are gone with it");
            h.succeed();
        });
    }

    /** Enemies do not heal there, and whoever dies gets up on the other side. */
    private static void underworld(GameTestHelper h) {
        ServerPlayer p = caster(h, 4);
        Mob husk = mob(h, EntityTypes.HUSK, 0.5, 0.5), cow = mob(h, EntityTypes.COW, 2.5, 2.5);
        up(160, p, husk, cow);
        PrimogenitorParamita.unfold(p, h.getLevel(), PrimogenitorParamita.UNDERWORLD);
        husk.setHealth(5);
        husk.heal(5);
        h.assertTrue(husk.getHealth() == 5, "It cannot heal: " + husk.getHealth());
        p.setHealth(10);
        p.heal(2);
        h.assertTrue(p.getHealth() == 12, "Its owner can: " + p.getHealth());
        cow.kill(h.getLevel());
        h.runAfterDelay(PrimogenitorParamita.GETS_UP_AFTER + 5, () -> {
            List<Mob> up = PrimogenitorParamita.of(p).own;
            h.assertTrue(up.size() == 1 && up.getFirst().getType() == EntityTypes.COW && Marionette.isMarionetteOf(up.getFirst(), p), "It got up on their side: " + up);
            h.succeed();
        });
    }

    /** Enemies wade, and whoever stands still is dragged under. The Eyrie carries its owner. */
    private static void lake(GameTestHelper h) {
        ServerPlayer p = caster(h, 4);
        Mob husk = mob(h, EntityTypes.HUSK, 0.5, 0.5);
        double speed = husk.getAttributeValue(Attributes.MOVEMENT_SPEED);
        up(230, p, husk);
        PrimogenitorParamita.unfold(p, h.getLevel(), PrimogenitorParamita.BLACK_LAKE);
        h.runAfterDelay(15, () -> h.assertTrue(near(husk.getAttributeValue(Attributes.MOVEMENT_SPEED), speed * 0.6), "40% slower: " + husk.getAttributeValue(Attributes.MOVEMENT_SPEED)));
        h.runAfterDelay(70, () -> {
            h.assertTrue(husk.getHealth() < husk.getMaxHealth(), "It stood still and was dragged under");
            PrimogenitorParamita.unfold(p, h.getLevel(), PrimogenitorParamita.EYRIE);
            h.assertTrue(near(husk.getAttributeValue(Attributes.MOVEMENT_SPEED), speed), "It climbs out: " + husk.getAttributeValue(Attributes.MOVEMENT_SPEED));
        });
        h.runAfterDelay(80, () -> {
            h.assertTrue(Flight.has(p), "They fly");
            PrimogenitorParamita.fold(p);
            h.assertFalse(Flight.has(p), "Until it folds");
            h.succeed();
        });
    }

    private static boolean near(double a, double b) { return Math.abs(a - b) < 0.005; }

    /** Four seats, the caller drives, nobody uninvited gets in, and it runs over an enemy for 14. */
    private static void carriage(GameTestHelper h) {
        ServerPlayer p = caster(h, 4);
        ServerLevel sl = h.getLevel();
        p.setPos(p.position().add(0, 6, 0));                                        // over the walls, where there is room
        h.assertTrue(PrimogenitorCarriage.carriage(p, sl) == AbilityWheel.Result.DONE, "It comes");
        Coach coach = PrimogenitorCarriage.of(p);
        h.assertTrue(coach != null && p.getVehicle() == coach && coach.getControllingPassenger() == p, "They sit in it and drive");
        coach.setNoGravity(true);
        h.assertTrue(coach.getAttributeValue(Attributes.MOVEMENT_SPEED) > 0.34, "Faster than any horse");
        for (int i = 0; i < 4; i++) {
            Mob guest = mob(h, EntityTypes.VILLAGER, 1.5, 1.5);
            h.assertTrue(guest.startRiding(coach) == i < 3, "Four seats: " + i);
        }
        h.assertFalse(coach.hurtServer(sl, sl.damageSources().playerAttack(p), 5), "Its owner cannot harm it");
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 1.5);
        husk.setPos(coach.position().add(0, 0, 2));
        coach.tick();
        coach.setPos(coach.position().add(0, 0, 1));
        coach.tick();
        float lost = husk.getMaxHealth() - husk.getHealth();
        h.assertTrue(coach.speed() > 0.9 && lost > 10 && lost <= 14.1f, "It runs over for 14, less its armour: " + lost + " at " + coach.speed());
        h.assertTrue(PrimogenitorCarriage.carriage(p, sl) == AbilityWheel.Result.FREE && coach.isRemoved() && !p.isPassenger(), "Cast from inside it drives off");
        h.succeed();
    }
}
