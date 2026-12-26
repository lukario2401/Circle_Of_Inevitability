package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Hatchery;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.lukario.circleofinevitability.status.Flight;
import net.lukario.circleofinevitability.status.Lingering;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/**
 * Key 5 of the Chaos Primogenitor Pathway, Evil Summoning and combat/Hatchery.
 * Run: ./gradlew runGameTestServer -PonlyTests=chaos_primogenitor_*
 */
public final class PrimogenitorBansheeGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("chaos_primogenitor_shriek", () -> PrimogenitorBansheeGameTests::shriek);
        FUNCTIONS.register("chaos_primogenitor_shriek_walls", () -> PrimogenitorBansheeGameTests::shriekWalls);
        FUNCTIONS.register("chaos_primogenitor_weakening", () -> PrimogenitorBansheeGameTests::weakening);
        FUNCTIONS.register("chaos_primogenitor_feathers", () -> PrimogenitorBansheeGameTests::feathers);
        FUNCTIONS.register("chaos_primogenitor_wings", () -> PrimogenitorBansheeGameTests::wings);
        FUNCTIONS.register("chaos_primogenitor_rebirth", () -> PrimogenitorBansheeGameTests::rebirth);
        FUNCTIONS.register("chaos_primogenitor_egg_broken", () -> PrimogenitorBansheeGameTests::eggBroken);
        FUNCTIONS.register("chaos_primogenitor_summons", () -> PrimogenitorBansheeGameTests::summons);
        FUNCTIONS.register("chaos_primogenitor_evil_spirit", () -> PrimogenitorBansheeGameTests::evilSpirit);
        FUNCTIONS.register("chaos_primogenitor_star_spawn", () -> PrimogenitorBansheeGameTests::starSpawn);
    }

    private PrimogenitorBansheeGameTests() {}

    // =========================
    // Who is in them
    // =========================

    private static ServerPlayer player(GameTestHelper h, int sequence) {
        ServerPlayer p = TestKit.player(h).namePrefix("banshee-").at(1.5, 1, 0.5).spawn();
        SoulCore.setPathway(p, ChaosPrimogenitor.PATHWAY);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        p.getAbilities().instabuild = false;
        h.addCleanup(ok -> {
            for (PrimogenitorPart part : ChaosPrimogenitor.PARTS) part.leaves(p);
            Hatchery.Egg egg = PrimogenitorBanshee.EGG.of(p);
            if (egg != null) PrimogenitorBanshee.EGG.remove(egg);
            ChaosPrimogenitor.clearState(p);
            SoulCore.setPathway(p, "none");
        });
        return p;
    }

    private static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, double x, double z, float max, float health) {
        T mob = h.spawnWithNoFreeWill(type, new Vec3(x, 1, z));
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        TestKit.health(mob, max, health);
        mob.setNoGravity(true);
        h.addCleanup(ok -> mob.discard());
        return mob;
    }

    private static boolean has(LivingEntity one, float health) {
        return TestKit.near(one.getHealth(), health, 0.05);
    }

    private static void curse(ServerPlayer p, LivingEntity one, int times) {
        for (int i = 0; i < times; i++) PrimogenitorBanshee.weaken(p, one, p.level());
    }

    private static void between(GameTestHelper h, Block block) {
        for (int x = 0; x < 3; x++) for (int y = 1; y < 4; y++) TestKit.setBlock(h, new BlockPos(x, y, 1), block.defaultBlockState());
    }

    // =========================
    // Death Shriek
    // =========================

    /** 16 that armour does not stop, half as much again for each curse; the worn down die of the third, a boss does not. */
    private static void shriek(GameTestHelper h) {
        var sl = h.getLevel();
        ServerPlayer p = player(h, 5);
        Mob spider = mob(h, EntityTypes.SPIDER, 1.5, 2.5, 100, 100);
        spider.getAttribute(Attributes.ARMOR).setBaseValue(20);
        Spells.faceNow(p, spider.getBoundingBox().getCenter());
        p.setYRot(p.getYRot() + 180);
        h.assertFalse(PrimogenitorBanshee.shriek(p, sl), "Nobody behind them hears it");
        Spells.faceNow(p, spider.getBoundingBox().getCenter());
        h.assertTrue(PrimogenitorBanshee.deathShriek(p, sl) == AbilityWheel.Result.DONE && has(spider, 84), "16, armour or not, has " + spider.getHealth());
        h.assertTrue(Root.has(spider, RootRestriction.MOVE), "And it stands dazed");
        curse(p, spider, 3);
        PrimogenitorBanshee.shriek(p, sl);
        h.assertTrue(has(spider, 44), "Three curses: 40, has " + spider.getHealth());
        PrimogenitorBanshee.lift(spider);
        spider.setHealth(20);
        PrimogenitorBanshee.shriek(p, sl);
        h.assertTrue(spider.isAlive() && has(spider, 4), "Without them it lives");
        spider.setHealth(60);
        curse(p, spider, 3);
        PrimogenitorBanshee.shriek(p, sl);
        h.assertFalse(spider.isAlive(), "Less than 30% is left: the soul is out");
        spider.discard();

        Mob boss = mob(h, EntityTypes.SPIDER, 1.5, 2.5, 400, 60);
        curse(p, boss, 3);
        PrimogenitorBanshee.shriek(p, sl);
        h.assertTrue(boss.isAlive() && has(boss, 20), "Never a boss");
        boss.discard();

        Mob behind = mob(h, EntityTypes.SPIDER, 1.5, 2.5, 100, 100);
        p.setYRot(p.getYRot() + 180);
        PrimogenitorLands.wake(p, sl);
        PrimogenitorBanshee.shriek(p, sl);
        h.assertTrue(has(behind, 76), "On their own ground in every direction, and 24: has " + behind.getHealth());
        h.succeed();
    }

    /** Get behind something: stone stops it, glass does not. A mob's breath comes first. */
    private static void shriekWalls(GameTestHelper h) {
        var sl = h.getLevel();
        ServerPlayer p = player(h, 5);
        Mob spider = mob(h, EntityTypes.SPIDER, 1.5, 2.4, 100, 100);                  // its eyes out of the wall behind it, or it suffocates
        Spells.faceNow(p, spider.getBoundingBox().getCenter());
        between(h, Blocks.STONE);
        h.assertFalse(PrimogenitorBanshee.shriek(p, sl) || !has(spider, 100), "Behind stone");
        between(h, Blocks.GLASS);
        h.assertTrue(PrimogenitorBanshee.shriek(p, sl) && has(spider, 84), "Not behind glass, has " + spider.getHealth());
        between(h, Blocks.AIR);
        h.assertTrue(PrimogenitorBanshee.drawBreath(p, sl) && !PrimogenitorBanshee.drawBreath(p, sl) && has(spider, 84), "One deep breath");
        h.runAfterDelay(PrimogenitorBanshee.BREATH + 2, () -> {
            h.assertTrue(has(spider, 68) && !PrimogenitorBanshee.isBreathingIn(p), "Then the shriek, has " + spider.getHealth());
            h.succeed();
        });
    }

    // =========================
    // Curse, feathers, wings
    // =========================

    /** 12% less damage and armour each, three at most, on whoever stands beside it too. A new life sheds them. */
    private static void weakening(GameTestHelper h) {
        var sl = h.getLevel();
        ServerPlayer p = player(h, 5);
        Mob one = mob(h, EntityTypes.SPIDER, 0.5, 2.5, 100, 100), beside = mob(h, EntityTypes.SPIDER, 2.5, 2.5, 100, 100);
        one.getAttribute(Attributes.ARMOR).setBaseValue(10);
        PrimogenitorBanshee.curse(p, one, sl);
        h.assertTrue(PrimogenitorBanshee.stacks(one) == 1 && PrimogenitorBanshee.stacks(beside) == 1 && PrimogenitorBanshee.stacks(p) == 0, "Both of them");
        h.assertTrue(TestKit.near(Enfeebled.cut(one), 0.12, 0.001) && TestKit.near(one.getArmorValue(), 8, 1), "A little weaker");
        for (int i = 0; i < 4; i++) PrimogenitorBanshee.curse(p, one, sl);
        h.assertTrue(PrimogenitorBanshee.stacks(one) == 3 && TestKit.near(Enfeebled.cut(one), 0.36, 0.001), "Three at most");
        h.assertTrue(TestKit.near(one.getAttributeValue(Attributes.ARMOR), 6.4, 0.01) && PrimogenitorBanshee.cursedBy(one) == p, "36% less armour");
        PrimogenitorCurses.shed(one, one, sl);
        h.assertTrue(PrimogenitorBanshee.stacks(one) == 0 && Enfeebled.cut(one) == 0 && TestKit.near(one.getAttributeValue(Attributes.ARMOR), 10, 0.01), "Shed");
        h.succeed();
    }

    /** Seven times 5. What comes between stops them, unless their target is cursed. */
    private static void feathers(GameTestHelper h) {
        var sl = h.getLevel();
        ServerPlayer p = player(h, 5);
        Mob plain = mob(h, EntityTypes.CAVE_SPIDER, 1.5, 2.5, 100, 100);
        PrimogenitorBanshee.throwFeathers(p, plain, sl);
        h.runAfterDelay(25, () -> {
            h.assertTrue(has(plain, 65), "All seven, has " + plain.getHealth());
            between(h, Blocks.STONE);
            PrimogenitorBanshee.throwFeathers(p, plain, sl);
        });
        h.runAfterDelay(50, () -> {
            h.assertTrue(has(plain, 65), "They end at the wall, has " + plain.getHealth());
            curse(p, plain, 1);
            PrimogenitorBanshee.throwFeathers(p, plain, sl);
        });
        h.runAfterDelay(75, () -> {
            h.assertTrue(has(plain, 30), "The cursed they find, has " + plain.getHealth());
            h.succeed();
        });
    }

    /** They open with a gust and carry, and fold for nothing. */
    private static void wings(GameTestHelper h) {
        var sl = h.getLevel();
        ServerPlayer p = player(h, 5);
        Mob close = mob(h, EntityTypes.SPIDER, 1.5, 2.2, 100, 100);
        h.assertTrue(PrimogenitorBanshee.wings(p, sl) == AbilityWheel.Result.DONE && Flight.has(p) && PrimogenitorBanshee.hasWings(p), "They fly");
        h.assertTrue(close.getDeltaMovement().z > 0.5, "And it is thrown back");
        h.runAfterDelay(45, () -> {
            h.assertTrue(PrimogenitorBanshee.hasWings(p) && Flight.has(p), "As long as they like");
            h.assertTrue(PrimogenitorBanshee.wings(p, sl) == AbilityWheel.Result.FREE && !Flight.has(p) && !PrimogenitorBanshee.hasWings(p), "Folded");
            h.succeed();
        });
    }

    // =========================
    // Rebirth
    // =========================

    /** Killed, they are nobody for 5 seconds and then stand beside the egg with half their health. */
    private static void rebirth(GameTestHelper h) {
        var sl = h.getLevel();
        ServerPlayer p = player(h, 5);
        h.assertTrue(PrimogenitorBanshee.layEgg(p, p, sl), "It lies there");
        Hatchery.Egg egg = PrimogenitorBanshee.EGG.of(p);
        Vec3 nest = egg.position();
        egg.body().hurtServer(sl, p.damageSources().playerAttack(p), 10);
        h.assertTrue(egg.health() == 40 && !Spells.isEnemy(p, egg.body()), "Its own side does it no harm");
        h.assertTrue(PrimogenitorCradle.lines(p).stream().anyMatch(line -> line.name().equals("Your egg")), "The Cradle knows it");
        p.setPos(h.absoluteVec(new Vec3(1.5, 1, 2.5)));
        p.invulnerableTime = 0;
        p.hurtServer(sl, p.damageSources().magic(), 1000);
        h.assertTrue(p.isAlive() && Lingering.isLingering(p) && egg.isStirring(), "Not dead: on the way");
        h.runAfterDelay(PrimogenitorBanshee.HATCHES_IN + 2, () -> {
            Lingering.tick(p);                                                          // mock players never tick. The cage is too narrow for two: they stand on its wall
            h.assertFalse(Lingering.isLingering(p), "Hatched");
            h.assertTrue(TestKit.near(p.getHealth(), p.getMaxHealth() / 2, 1) && p.position().distanceTo(nest) < 5, "Half their health, at the egg: " + p.getHealth() + "/" + p.getMaxHealth() + ", " + p.position() + " and " + nest);
            h.assertTrue(PrimogenitorBanshee.EGG.of(p) == null, "And only once");
            h.succeed();
        });
    }

    /** 40 health. Broken while they are on the way, it was for nothing. */
    private static void eggBroken(GameTestHelper h) {
        var sl = h.getLevel();
        ServerPlayer p = player(h, 5);
        Mob enemy = mob(h, EntityTypes.SPIDER, 2.5, 2.5, 100, 100);
        PrimogenitorBanshee.layEgg(p, p, sl);
        Hatchery.Egg egg = PrimogenitorBanshee.EGG.of(p);
        egg.body().hurtServer(sl, enemy.damageSources().mobAttack(enemy), 30);
        h.assertTrue(TestKit.near(egg.health(), 10, 0.1) && TestKit.near(egg.cracked(), 0.75, 0.01), "Cracked, has " + egg.health());
        p.invulnerableTime = 0;
        p.hurtServer(sl, p.damageSources().magic(), 1000);
        h.assertTrue(egg.isStirring(), "They are on the way");
        egg.body().invulnerableTime = 0;
        egg.body().hurtServer(sl, enemy.damageSources().mobAttack(enemy), 30);
        h.assertTrue(PrimogenitorBanshee.EGG.of(p) == null && !p.isAlive() && !Lingering.isLingering(p), "Broken, and they with it");
        h.succeed();
    }

    // =========================
    // Evil Summoning
    // =========================

    private static List<Mob> call(ServerPlayer p, String kind, LivingEntity target) {
        return PrimogenitorSummons.call(p, PrimogenitorSummons.kind(kind), target, p.level());
    }

    /** One at a time, two from Sequence 4, and a pair is one. A devil eats fire, a wraith feeds its master. */
    private static void summons(GameTestHelper h) {
        var sl = h.getLevel();
        ServerPlayer p = player(h, 5);
        Mob devil = call(p, "devil", null).getFirst();
        h.assertTrue(devil.getMaxHealth() == 80 && Spells.isFriend(p, devil), "80 health, and theirs");
        devil.setHealth(50);
        devil.hurtServer(sl, devil.damageSources().inFire(), 5);
        h.assertTrue(has(devil, 55), "Fire heals it");
        Mob spider = mob(h, EntityTypes.SPIDER, 2.5, 2.5, 100, 100);
        devil.doHurtTarget(sl, spider);
        h.assertTrue(has(spider, 90) && spider.isOnFire(), "10, and it burns, has " + spider.getHealth());
        Mob wraith = call(p, "wraith", null).getFirst();
        h.assertTrue(PrimogenitorSummons.of(p).equals(List.of(wraith)) && devil.isRemoved(), "One at a time");
        spider.clearFire();
        spider.getAttribute(Attributes.ARMOR).setBaseValue(20);
        spider.setHealth(100);
        p.setHealth(10);
        PrimogenitorSummons.kind("wraith").strikes().on((PrimogenitorSummons.Evil) wraith, spider, p, sl);
        h.assertTrue(has(spider, 93) && has(p, 13.5f), "7 past the armour, and half of it comes back: " + spider.getHealth() + ", " + p.getHealth());
        SoulCore.setSequence(p, 4);
        call(p, "demons", null);
        h.assertTrue(PrimogenitorSummons.of(p).size() == 3 && !wraith.isRemoved(), "A pair is one call");
        call(p, "devil", null);
        h.assertTrue(wraith.isRemoved() && PrimogenitorSummons.of(p).size() == 3, "The first one makes room");
        h.assertTrue(PrimogenitorSummons.twin(PrimogenitorSummons.of(p).getFirst(), p, 100, sl) != null && PrimogenitorSummons.of(p).size() == 4, "A twin is not counted");
        h.succeed();
    }

    /** It slips into an enemy, which is theirs for as long, and nobody drops dead when it leaves. */
    private static void evilSpirit(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        Mob spider = mob(h, EntityTypes.SPIDER, 2.5, 2.5, 100, 100);
        Mob spirit = call(p, "evil_spirit", spider).getFirst();
        h.runAfterDelay(40, () -> {
            h.assertTrue(Marionette.isMarionetteOf(spider, p) && PrimogenitorSummons.spiritIn(spider) == spirit, "It obeys");
            spirit.discard();
            h.assertTrue(spider.isAlive() && !Marionette.isMarionette(spider) && PrimogenitorSummons.spiritIn(spider) == null, "And is its own master again");
            Mob boss = mob(h, EntityTypes.SPIDER, 0.5, 2.5, 400, 400);
            spider.discard();
            call(p, "evil_spirit", boss);
            h.runAfterDelay(40, () -> {
                h.assertTrue(PrimogenitorSummons.spiritIn(boss) != null && !Marionette.isMarionette(boss), "A boss is not taken");
                Mob struck = mob(h, EntityTypes.PIG, 2.5, 0.5, 100, 100);
                for (int i = 0; i < 3; i++) {
                    struck.invulnerableTime = 0;
                    struck.hurtServer(h.getLevel(), boss.damageSources().mobAttack(boss), 2);
                }
                h.assertTrue(has(struck, 96), "Every third blow goes past, has " + struck.getHealth());
                h.succeed();
            });
        });
    }

    /** Up, and down again, for 10. A boss stays where it is and feels half. */
    private static void starSpawn(GameTestHelper h) {
        var sl = h.getLevel();
        ServerPlayer p = player(h, 5);
        Mob spider = mob(h, EntityTypes.SPIDER, 1.5, 1.5, 100, 100), boss = mob(h, EntityTypes.SPIDER, 2.5, 2.5, 400, 400);
        spider.setNoGravity(false);
        PrimogenitorSummons.Evil star = (PrimogenitorSummons.Evil) call(p, "star_spawn", null).getFirst();
        PrimogenitorSummons.lift(star, boss, p, sl);
        h.assertTrue(has(boss, 395), "Half on a boss, has " + boss.getHealth());
        PrimogenitorSummons.lift(star, spider, p, sl);
        star.discard();
        double ground = spider.getY();
        h.runAfterDelay(15, () -> h.assertTrue(spider.getY() > ground + 1 && has(spider, 100), "Up it goes"));
        h.runAfterDelay(70, () -> {
            h.assertTrue(has(spider, 90), "And falls for 10, has " + spider.getHealth());
            h.succeed();
        });
    }
}
