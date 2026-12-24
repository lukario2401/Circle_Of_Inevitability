package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.EatenBlocks;
import net.lukario.circleofinevitability.combat.Maw;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Stomach;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.DamageLink;
import net.lukario.circleofinevitability.status.KeySeal;
import net.lukario.circleofinevitability.status.Marks;
import net.lukario.circleofinevitability.status.SoulPact;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/** Key 7 of the Tail Devourer Pathway without its rules, Sequence 0, and combat/EatenBlocks. */
public final class TailDevourerZeroGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("tail_devourer_eaten_blocks", () -> TailDevourerZeroGameTests::eatenBlocks);
        FUNCTIONS.register("tail_devourer_eaten_blocks_saved", () -> TailDevourerZeroGameTests::eatenBlocksSaved);
        FUNCTIONS.register("tail_devourer_eaten_blocks_lift", () -> TailDevourerZeroGameTests::eatenBlocksLift);
        FUNCTIONS.register("tail_devourer_eaten_blocks_once", () -> TailDevourerZeroGameTests::eatenBlocksOnce);
        FUNCTIONS.register("tail_devourer_fifth_course", () -> TailDevourerZeroGameTests::fifthCourse);
        FUNCTIONS.register("tail_devourer_vortex_spares", () -> TailDevourerZeroGameTests::vortexSpares);
        FUNCTIONS.register("tail_devourer_place", () -> TailDevourerZeroGameTests::place);
        FUNCTIONS.register("tail_devourer_vortex", () -> TailDevourerZeroGameTests::vortex);
        FUNCTIONS.register("tail_devourer_juices", () -> TailDevourerZeroGameTests::juices);
        FUNCTIONS.register("tail_devourer_own_mind", () -> TailDevourerZeroGameTests::ownMind);
        FUNCTIONS.register("tail_devourer_one_body", () -> TailDevourerZeroGameTests::oneBody);
        FUNCTIONS.register("tail_devourer_everyone_hungers", () -> TailDevourerZeroGameTests::everyoneHungers);
        FUNCTIONS.register("tail_devourer_own_tail", () -> TailDevourerZeroGameTests::ownTail);
        FUNCTIONS.register("tail_devourer_tail_by_itself", () -> TailDevourerZeroGameTests::byItself);
    }

    private TailDevourerZeroGameTests() {}

    private static ServerPlayer player(GameTestHelper h, String pathway, int sequence, double x, double z) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.getAbilities().instabuild = false;
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(x, 1, z));
        p.setPos(at.x, at.y, at.z);
        SoulCore.setPathway(p, pathway);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        p.setHealth(100);
        p.getFoodData().setFoodLevel(10);
        h.addCleanup(ok -> {
            TailDevourer.clearState(p);
            Stomach.empty(p);
            SoulCore.setPathway(p, "none");
            p.discard();
        });
        return p;
    }

    private static ServerPlayer eater(GameTestHelper h, int sequence) {
        return player(h, TailDevourer.PATHWAY, sequence, 1.5, 0.5);
    }

    private static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, double x, double z, float health) {
        T mob = h.spawnWithNoFreeWill(type, new Vec3(x, 1, z));
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        mob.setHealth(health);
        return mob;
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < 0.05;
    }

    private static void hit(LivingEntity by, LivingEntity victim, float amount) {
        victim.invulnerableTime = 0;
        victim.hurtServer((ServerLevel) victim.level(), victim.damageSources().mobAttack(by), amount);
    }

    /** Gone, but for the chest; and back by themselves, whatever ran into the hole. */
    private static void eatenBlocks(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        BlockPos stone = new BlockPos(1, 2, 1), chest = new BlockPos(1, 2, 2), planks = new BlockPos(0, 2, 1);
        h.setBlock(stone, Blocks.STONE);
        h.setBlock(chest, Blocks.CHEST);
        h.setBlock(planks, Blocks.OAK_PLANKS);
        int gone = EatenBlocks.sphere(null, sl, Vec3.atCenterOf(h.absolutePos(stone)), 1.1, 60);
        h.assertTrue(gone == 2, "The stone and the planks: " + gone);
        h.runAfterDelay(20, () -> {
            h.assertBlockPresent(Blocks.AIR, stone);
            h.assertBlockPresent(Blocks.CHEST, chest);
            h.assertTrue(EatenBlocks.isEaten(sl, h.absolutePos(stone)) && EatenBlocks.original(sl, h.absolutePos(stone)).is(Blocks.STONE), "Remembered");
            h.setBlock(stone, Blocks.WATER);
        });
        h.runAfterDelay(120, () -> {
            h.assertBlockPresent(Blocks.STONE, stone);
            h.assertBlockPresent(Blocks.OAK_PLANKS, planks);
            h.assertFalse(EatenBlocks.isEaten(sl, h.absolutePos(stone)), "And it is over");
            h.succeed();
        });
    }

    /** What is written to the disk knows every block again. */
    private static void eatenBlocksSaved(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        BlockPos pos = new BlockPos(1, 2, 1), at = h.absolutePos(pos);
        h.setBlock(pos, Blocks.OAK_STAIRS);
        h.assertTrue(EatenBlocks.eat(null, sl, at, 6000) && EatenBlocks.isEaten(sl, at), "Eaten");
        EatenBlocks.reload(sl);
        h.assertTrue(EatenBlocks.isEaten(sl, at), "Still known after a restart");
        h.assertTrue(EatenBlocks.restore(sl, at), "Back");
        h.assertBlockPresent(Blocks.OAK_STAIRS, pos);
        h.succeed();
    }

    /** Whoever stands in the hole comes up with the ground instead of being walled in. */
    private static void eatenBlocksLift(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        BlockPos low = new BlockPos(1, 0, 1), high = low.above();
        h.setBlock(low, Blocks.STONE);
        h.setBlock(high, Blocks.STONE);
        h.assertTrue(EatenBlocks.eat(null, sl, h.absolutePos(low), 40) && EatenBlocks.eat(null, sl, h.absolutePos(high), 40), "Eaten");
        var pig = h.spawnWithNoFreeWill(EntityTypes.PIG, low);
        h.runAfterDelay(110, () -> {
            h.assertBlockPresent(Blocks.STONE, low);
            h.assertBlockPresent(Blocks.STONE, high);
            h.assertTrue(pig.isAlive() && pig.getY() >= h.absolutePos(high).getY() + 0.99, "On top of it: " + (pig.getY() - h.absolutePos(high).getY()));
            h.succeed();
        });
    }

    /** Mined after it came back, a restart does not bring it again. And a wall with a frame on it stays. */
    private static void eatenBlocksOnce(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        BlockPos ore = new BlockPos(1, 2, 1), wall = new BlockPos(0, 2, 1), at = h.absolutePos(ore);
        h.setBlock(ore, Blocks.DIAMOND_ORE);
        h.assertTrue(EatenBlocks.eat(null, sl, at, 6000) && EatenBlocks.restore(sl, at), "Gone and back");
        h.assertBlockPresent(Blocks.DIAMOND_ORE, ore);
        sl.destroyBlock(at, false);
        EatenBlocks.reload(sl);
        h.assertFalse(EatenBlocks.isEaten(sl, at) || EatenBlocks.restore(sl, at), "Mined: it is settled");
        h.assertBlockPresent(Blocks.AIR, ore);
        h.setBlock(wall, Blocks.STONE);
        ItemFrame frame = new ItemFrame(sl, at, Direction.EAST);
        sl.addFreshEntity(frame);
        h.assertFalse(EatenBlocks.eat(null, sl, h.absolutePos(wall), 6000), "Something hangs on it");
        frame.discard();
        h.assertTrue(EatenBlocks.eat(null, sl, h.absolutePos(wall), 6000) && EatenBlocks.restore(sl, h.absolutePos(wall)), "Nothing hangs there any more");
        h.succeed();
    }

    /** Pacts end, and the marks and seals that an enemy has put on the caster. */
    private static void fifthCourse(GameTestHelper h) {
        ServerPlayer p = eater(h, 0);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.5, 100), other = mob(h, EntityTypes.HUSK, 0.5, 2.5, 100);
        SoulPact.make(husk, other, SoulPact.Term.SHARE_DAMAGE, SoulPact.Twist.LONGER, null);
        Marks.add(p, husk, "test_mark", 5, 600);
        KeySeal.seal(p, 3, 600);
        h.assertTrue(SoulPact.between(husk, other) != null && Marks.count(p, husk, "test_mark") == 1 && KeySeal.isSealed(p, 3), "Bound, marked and sealed");
        TailDevourerThirdLayer.frees(p, sl, p.position(), one -> one != p, List.of(husk, other));
        TailDevourerThirdLayer.serveTo(p, husk, 5);
        h.assertTrue(SoulPact.between(husk, other) == null, "No pact");
        h.assertTrue(Marks.count(p, husk, "test_mark") == 0 && !KeySeal.isSealed(p, 3), "No mark and no seal");
        h.succeed();
    }

    /** A sheep in the way stays where it is, unless it is what they look at. */
    private static void vortexSpares(GameTestHelper h) {
        ServerPlayer p = eater(h, 2);
        ServerLevel sl = h.getLevel();
        Mob sheep = mob(h, EntityTypes.SHEEP, 1.5, 1.5, 8);
        p.setXRot(-90);
        TailDevourerDevouring.vortexTick(p, sl, 0, new HashSet<>());
        h.assertTrue(sheep.isAlive() && !Root.has(sheep, RootRestriction.MOVE), "Left alone");
        Spells.faceNow(p, sheep.getBoundingBox().getCenter());
        TailDevourerDevouring.vortexTick(p, sl, 0, new HashSet<>());
        h.assertFalse(sheep.isAlive(), "Looked at: eaten");
        h.succeed();
    }

    /** The weak are digested, the rest is hurt, and the place lies in the Stomach. */
    private static void place(GameTestHelper h) {
        ServerPlayer p = eater(h, 1);
        Mob weak = mob(h, EntityTypes.HUSK, 0.5, 2.5, 100), strong = mob(h, EntityTypes.HUSK, 2.5, 2.5, 150);
        weak.setHealth(39);
        TailDevourerDevouring.placeGone(p, h.getLevel(), h.absoluteVec(new Vec3(1.5, 2.6, 2.5)), 1.6);
        h.assertFalse(weak.isAlive(), "Under 40%: digested");
        h.assertTrue(strong.isAlive() && strong.getHealth() < 60, "The other one lost most of it: " + strong.getHealth());
        h.assertTrue(Stomach.newest(p) != null && Stomach.newest(p).kind == Morsels.PLACE, "A place in the Stomach");
        h.succeed();
    }

    /** Picked again it shuts; ordinary creatures are gone at the mouth. */
    private static void vortex(GameTestHelper h) {
        ServerPlayer p = eater(h, 2);
        p.setXRot(-90);
        double walks = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        h.assertTrue(TailDevourerDevouring.theVortex(p, h.getLevel()) == AbilityWheel.Result.DONE && Maw.isOpen(p), "Open");
        h.assertTrue(p.getAttributeValue(Attributes.MOVEMENT_SPEED) < walks, "Slow");
        h.assertTrue(TailDevourerDevouring.theVortex(p, h.getLevel()) == AbilityWheel.Result.FREE, "Shut again");
        Mob prey = mob(h, EntityTypes.CHICKEN, 1.5, 1.5, 4);
        TailDevourerDevouring.atTheMouth(p, prey);
        h.assertFalse(prey.isAlive(), "Gone");
        h.runAfterDelay(4, () -> {
            h.assertTrue(!Maw.isOpen(p) && near(p.getAttributeValue(Attributes.MOVEMENT_SPEED), walks), "Itself again");
            h.succeed();
        });
    }

    /** A blessing first, then armour, and a share of its life each time. */
    private static void juices(GameTestHelper h) {
        ServerPlayer p = eater(h, 1);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.5, 100);
        husk.getAttribute(Attributes.ARMOR).setBaseValue(20);
        husk.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 600));
        Map<UUID, Integer> eaten = new HashMap<>();
        TailDevourerDevouring.dissolves(p, husk, h.getLevel(), eaten);
        h.assertTrue(!husk.hasEffect(MobEffects.STRENGTH) && husk.getArmorValue() == 20 && husk.getHealth() < 98, "The blessing: " + husk.getHealth());
        TailDevourerDevouring.dissolves(p, husk, h.getLevel(), eaten);
        TailDevourerDevouring.dissolves(p, husk, h.getLevel(), eaten);
        h.assertTrue(husk.getArmorValue() <= 16 && husk.getArmorValue() >= 15 && husk.getHealth() < 95, "Then the armour: " + husk.getArmorValue() + ", " + husk.getHealth());
        h.succeed();
    }

    /** No keys, no hold, and teeth all by themselves. */
    private static void ownMind(GameTestHelper h) {
        ServerPlayer p = eater(h, 1);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.5, 140);
        Root.apply(p, 200, RootRestriction.MOVE);
        p.setHealth(50);
        TailDevourerDevouring.digestYourOwnMind(p, h.getLevel());
        h.assertTrue(Root.has(p, RootRestriction.ABILITIES) && !Root.has(p, RootRestriction.MOVE), "It walks and has no keys");
        Root.apply(p, 200, RootRestriction.EVERYTHING);
        h.assertFalse(Root.has(p, RootRestriction.MOVE), "Nothing holds it");
        h.assertTrue(husk.getHealth() < 100 && p.getHealth() > 50, "It bit: " + husk.getHealth());
        TailDevourerDevouring.digestYourOwnMind(p, h.getLevel());
        TailDevourer.clearState(p);
        h.assertFalse(Root.has(p, RootRestriction.ABILITIES), "And it is over");
        h.succeed();
    }

    /** 60% of what is done to one is done to the other. */
    private static void oneBody(GameTestHelper h) {
        ServerPlayer p = eater(h, 0);
        Mob one = mob(h, EntityTypes.HUSK, 0.5, 2.5, 100), other = mob(h, EntityTypes.HUSK, 2.5, 2.5, 100);
        for (Mob husk : List.of(one, other)) husk.getAttribute(Attributes.ARMOR).setBaseValue(0);
        List<LivingEntity> body = TailDevourerZero.becomeOne(p, h.getLevel(), p.position(), 3, 100);
        h.assertTrue(body.contains(one) && body.contains(other), "Both");
        hit(other, one, 20);
        float first = 100 - one.getHealth(), second = 100 - other.getHealth();
        h.assertTrue(first > 0 && near(second, first * TailDevourerZero.ONE_BODY), first + " and " + second);
        body.forEach(DamageLink::unshare);
        h.succeed();
    }

    /** The bar is empty after five seconds; then they starve, and it feeds. */
    private static void everyoneHungers(GameTestHelper h) {
        ServerPlayer p = eater(h, 0), other = player(h, "Sun", 5, 1.5, 2.5);
        other.getFoodData().setFoodLevel(20);
        Map<UUID, TailDevourerZero.Belly> bellies = new HashMap<>();
        for (int second = 0; second < 5; second++) TailDevourerZero.everyoneHungers(p, h.getLevel(), List.of(other), bellies);
        h.assertTrue(other.getFoodData().getFoodLevel() == 0 && near(other.getHealth(), 100), "Empty: " + other.getFoodData().getFoodLevel());
        TailDevourerZero.everyoneHungers(p, h.getLevel(), List.of(other), bellies);
        float starved = other.getHealth();
        h.assertTrue(starved < 99 && p.getFoodData().getFoodLevel() == 11, "It starves: " + other.getHealth());
        other.getFoodData().eat(5, 0.5f);
        TailDevourerZero.everyoneHungers(p, h.getLevel(), List.of(other), bellies);
        h.assertTrue(near(other.getHealth(), starved) && other.getFoodData().getFoodLevel() == 5, "Something eaten: left alone");
        h.succeed();
    }

    /** Nothing reaches the ring; everything in it bursts out; then they are whole, with a heart more, once a day. */
    private static void ownTail(GameTestHelper h) {
        TailDevourerZero.burstRadius = 3;
        ServerPlayer p = eater(h, 0);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.5, 140);
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 6000));
        Stomach.swallow(p, Morsels.place("A place", 0xFF808080, new Morsels.Life() {}));
        h.assertTrue(TailDevourerZero.swallowYourOwnTail(p, sl) == AbilityWheel.Result.DONE && TailDevourerZero.isRing(p), "A ring");
        h.assertTrue(TailDevourerZero.swallowYourOwnTail(p, sl) == AbilityWheel.Result.REFUSED, "Only once");
        float before = p.getHealth();
        hit(husk, p, 30);
        h.assertTrue(near(p.getHealth(), before), "Swallowed along");
        h.runAfterDelay(TailDevourerZero.RING_TICKS - 5, () -> h.assertTrue(husk.getHealth() < 140 && p.getHealth() < 20 && Stomach.of(p).isEmpty(), "All of it bursts out: " + husk.getHealth()));
        h.runAfterDelay(TailDevourerZero.RING_TICKS + 5, () -> {
            h.assertTrue(!TailDevourerZero.isRing(p) && near(p.getHealth(), p.getMaxHealth()) && !p.hasEffect(MobEffects.WEAKNESS), "New: " + p.getHealth());
            h.assertTrue(TailDevourerZero.hearts(p) == 1 && !TailDevourerZero.growsHeart(p), "One heart, once a day");
            h.succeed();
        });
    }

    /** The price of a course, or any blow, that would be the end: they eat themselves first, but not twice. */
    private static void byItself(GameTestHelper h) {
        TailDevourerZero.burstRadius = 3;
        ServerPlayer p = eater(h, 0);
        ServerLevel sl = h.getLevel();
        p.setHealth(3);
        TailDevourerThirdLayer.pays(p, sl);
        h.assertTrue(p.isAlive() && TailDevourerZero.isRing(p), "It starts by itself");
        TailDevourerThirdLayer.pays(p, sl);
        h.assertTrue(p.isAlive(), "The mouth cannot eat what eats itself");
        TailDevourerZero.standsUpNew(p, sl);
        TailDevourer.clearState(p);
        net.lukario.circleofinevitability.combat.DeathSaves.endGrace(p);
        p.setHealth(3);
        TailDevourerThirdLayer.pays(p, sl);
        h.assertFalse(p.isAlive(), "Once every ten minutes");
        h.succeed();
    }
}
