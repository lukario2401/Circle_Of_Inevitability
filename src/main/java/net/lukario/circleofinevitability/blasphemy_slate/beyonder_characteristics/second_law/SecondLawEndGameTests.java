package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.OneWay;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.DeathWard;
import net.lukario.circleofinevitability.status.Rot;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/**
 * The Arrow, Equilibrium, One Virus and Ragnarok. Everything is only a few blocks wide here: other tests run next door.
 * Run: ./gradlew runGameTestServer -PonlyTests=second_law_end_*
 */
public final class SecondLawEndGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    private static final double SMALL = 5;

    static {
        FUNCTIONS.register("second_law_end_arrow", () -> SecondLawEndGameTests::arrow);
        FUNCTIONS.register("second_law_end_equilibrium", () -> SecondLawEndGameTests::equilibrium);
        FUNCTIONS.register("second_law_end_one_virus", () -> SecondLawEndGameTests::oneVirus);
        FUNCTIONS.register("second_law_end_ragnarok", () -> SecondLawEndGameTests::ragnarok);
        FUNCTIONS.register("second_law_end_ragnarok_stops", () -> SecondLawEndGameTests::ragnarokStops);
    }

    private SecondLawEndGameTests() {}

    private static ServerPlayer player(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 1.5));
        p.setPos(at.x, at.y, at.z);
        SoulCore.setPathway(p, SecondLaw.PATHWAY);
        SoulCore.setSequence(p, SecondLaw.SECOND_LAW);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        SecondLaw.clearState(p);
        p.setHealth(p.getMaxHealth());
        h.addCleanup(ok -> {
            SecondLaw.clearState(p);
            SecondLawBodies.endAll(p);
            for (Case c : Cases.all(p)) Cases.end(c, Cases.End.GONE);
            SoulCore.setPathway(p, "none");                     // saved with the test player: the next test starts clean
            p.discard();
        });
        return p;
    }

    private static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, double x, double z, float max, float health) {
        T mob = h.spawnWithNoFreeWill(type, new Vec3(x, 1, z));
        BeyonderMobs.roll(mob);                                 // now, not on its first tick: then it stays what it is
        BeyonderMobs.clear(mob);
        TestKit.health(mob, max, health);
        h.addCleanup(ok -> mob.discard());
        return mob;
    }

    /** Nothing goes back: no heal, purification, cleansing, health put back by hand, totem or ward. Outside, or once it is over, all of it works. */
    private static void arrow(GameTestHelper h) {
        ServerPlayer p = player(h);
        Mob one = mob(h, EntityTypes.HUSK, 2.5, 2.5, 100, 50), totem = mob(h, EntityTypes.HUSK, 3.5, 1.5, 100, 100), ward = mob(h, EntityTypes.HUSK, 1.5, 3.5, 100, 100);
        Rot.addExactly(one, null, 30);
        one.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400));
        h.assertTrue(!SecondLawEnd.isForbidden(one), "Nothing is forbidden yet");
        h.assertTrue(SecondLawEnd.openArrow(p, h.getLevel(), SMALL, 200), "The Arrow opens");
        h.assertTrue(SecondLawEnd.isForbidden(one) && OneWay.holds(p), "It holds everyone in it, the caster too");
        OneWay.check(one);
        one.heal(20);
        h.assertTrue(TestKit.near(one.getHealth(), 50), "No healing: " + one.getHealth());
        Rot.purify(one, p);
        h.assertTrue(TestKit.near(Rot.of(one), 30), "No purifying: " + Rot.of(one));
        one.removeEffect(MobEffects.WEAKNESS);
        h.assertTrue(one.hasEffect(MobEffects.WEAKNESS), "No cleansing");
        one.setHealth(90);
        Rot.lower(one, 20);
        OneWay.check(one);
        h.assertTrue(TestKit.near(one.getHealth(), 50) && TestKit.near(Rot.of(one), 30), "What is put back does not stay: " + one.getHealth() + ", Rot " + Rot.of(one));
        totem.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        Spells.strike(p, totem, 100000);
        h.assertTrue(!totem.isAlive(), "No totem");
        DeathWard.arm(ward, 1200, 0.5f, null);
        Spells.strike(p, ward, 100000);
        h.runAfterDelay(3, () -> {
            h.assertTrue(!ward.isAlive(), "No ward");
            SecondLawEnd.closeArrow(p);
            one.heal(20);
            h.assertTrue(TestKit.near(one.getHealth(), 65, 0.5), "It heals again, a quarter less for its Rot: " + one.getHealth());
            h.succeed();
        });
    }

    /** All end at the same share of their health, nobody dies of it, and a boss gives a few percent at most. */
    private static void equilibrium(GameTestHelper h) {
        ServerPlayer p = player(h);
        Mob full = mob(h, EntityTypes.HUSK, 2.5, 2.5, 140, 140), low = mob(h, EntityTypes.HUSK, 3.5, 1.5, 100, 2);
        SecondLawEnd.equalise(p, h.getLevel(), SMALL);
        SecondLawEnd.finishEven(p);
        float high = full.getHealth() / 140, up = low.getHealth() / 100, mine = p.getHealth() / p.getMaxHealth();
        h.assertTrue(high < 0.9f && up > 0.3f, "Both have moved: " + high + ", " + up);
        h.assertTrue(TestKit.near(high, up, 0.05) && TestKit.near(mine, high, 0.05), "To the same share: " + high + ", " + up + ", " + mine);

        Mob boss = mob(h, EntityTypes.WITHER, 2.5, 3.5, 1000, 1000);
        h.assertTrue(SecondLawEnd.isBoss(boss), "A Wither is a boss");
        full.setHealth(1);
        low.setHealth(1);
        SecondLawEnd.equalise(p, h.getLevel(), SMALL);
        SecondLawEnd.finishEven(p);
        h.assertTrue(TestKit.near(boss.getHealth(), 1000 * (1 - SecondLawEnd.EVEN_BOSS), 1), "A boss gives 8%: " + boss.getHealth());
        h.assertTrue(full.isAlive() && low.isAlive() && p.isAlive(), "Nobody dies of it");
        h.succeed();
    }

    /** Out of whoever carries the Strain, for the price, and only while it does. */
    private static void oneVirus(GameTestHelper h) {
        ServerPlayer p = player(h);
        AbilityWheel wheel = SecondLaw.TIME_AND_THE_END;
        h.assertTrue(wheel.cast(p, wheel.entry("one_virus"), true) == AbilityWheel.Result.REFUSED, "Nobody carries it");
        Mob cow = mob(h, EntityTypes.COW, 4.5, 4.5, 20, 20);
        h.assertTrue(Cases.infect(cow, p, true), "The cow falls ill");
        List<Case> carriers = SecondLawEnd.carriers(p);
        h.assertTrue(carriers.size() == 1 && carriers.getFirst().victim == cow, "It is on the list");
        Vec3 there = cow.position();
        h.assertTrue(SecondLawEnd.stepOutOf(p, carriers.getFirst()), "They step out of it");
        h.assertTrue(!cow.isAlive() && p.position().distanceTo(there) < 4, "In its place: " + p.position().distanceTo(there));
        h.assertTrue(!SecondLawEnd.stepOutOf(p, carriers.getFirst()), "Not twice");
        h.succeed();
    }

    /** The whole minute: the rotten end, a boss does not, the others lose what they have rotted, and the caster keeps nothing. */
    private static void ragnarok(GameTestHelper h) {
        ServerPlayer p = player(h);
        ServerLevel sl = h.getLevel();
        // living ones (the undead rot twice as fast); over 150 health they would count as bosses
        Mob rotten = mob(h, EntityTypes.PILLAGER, 2.5, 2.5, 140, 140), fresh = mob(h, EntityTypes.PILLAGER, 3.5, 1.5, 140, 140), boss = mob(h, EntityTypes.WITHER, 2.5, 3.5, 1000, 20);
        Colonies.add(p, 40);
        h.assertTrue(TestKit.near(SecondLawRagnarok.rotIn(0), 0.5) && TestKit.near(SecondLawRagnarok.rotIn(SecondLawRagnarok.SECONDS - 1), 1.5), "Faster and faster");
        h.assertTrue(SecondLawRagnarok.begin(p, sl, SMALL) && !SecondLawRagnarok.begin(p, sl, SMALL), "It begins once");
        SecondLawRagnarok.pass(p, SecondLawRagnarok.SECONDS - 1);
        h.assertTrue(SecondLawRagnarok.isRunning(p) && Rot.of(fresh) > 20, "They have rotted: " + Rot.of(fresh));
        fresh.setHealth(140);
        Rot.addExactly(rotten, p, 80 - Rot.of(rotten));
        if (Rot.of(fresh) > 60) Rot.lower(fresh, Rot.of(fresh) - 60);
        SecondLawRagnarok.pass(p, 1);
        h.assertTrue(!SecondLawRagnarok.isRunning(p), "The last horn");
        h.assertTrue(!rotten.isAlive(), "From 75 Rot it is the end");
        h.assertTrue(fresh.isAlive() && fresh.getHealth() < 130, "Below, they lose it: " + fresh.getHealth());
        h.assertTrue(boss.isAlive() && boss.getHealth() >= 1, "Never a boss: " + boss.getHealth());
        h.assertTrue(Colonies.of(p) == 0 && SecondLawBodies.avatars(p).isEmpty(), "Nothing is kept in reserve");
        h.succeed();
    }

    /** They cannot walk out of it. Driven out by a blow, it is over and nothing ends. */
    private static void ragnarokStops(GameTestHelper h) {
        ServerPlayer p = player(h);
        Mob enemy = mob(h, EntityTypes.HUSK, 2.5, 2.5, 100, 100);
        Rot.addExactly(enemy, p, 80);
        Vec3 middle = p.position();
        h.assertTrue(SecondLawRagnarok.begin(p, h.getLevel(), SMALL), "It begins");
        p.setPos(middle.x + SMALL + 1, middle.y, middle.z);
        h.runAfterDelay(2, () -> {
            h.assertTrue(SecondLawRagnarok.isRunning(p) && p.position().distanceTo(middle) <= SMALL, "Back inside: " + p.position().distanceTo(middle));
            p.setLastHurtByMob(enemy);
            p.setPos(middle.x + SMALL + 1, middle.y, middle.z);
            h.runAfterDelay(2, () -> {
                h.assertTrue(!SecondLawRagnarok.isRunning(p) && enemy.isAlive(), "Driven out: it stops");
                h.succeed();
            });
        });
    }
}
