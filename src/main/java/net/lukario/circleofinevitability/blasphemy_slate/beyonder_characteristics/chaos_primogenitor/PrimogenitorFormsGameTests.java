package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.Friends;
import net.lukario.circleofinevitability.combat.Offspring;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.ritual.RitualDeity;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.Flight;
import net.lukario.circleofinevitability.status.GiantForm;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Seal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/**
 * The Mythical Forms and the passives of Sequence 4 to 0.
 * Run: ./gradlew runGameTestServer -PonlyTests=chaos_primogenitor_*
 */
public final class PrimogenitorFormsGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("chaos_primogenitor_form_shapes", () -> PrimogenitorFormsGameTests::shapes);
        FUNCTIONS.register("chaos_primogenitor_form_mother", () -> PrimogenitorFormsGameTests::mother);
        FUNCTIONS.register("chaos_primogenitor_form_supreme", () -> PrimogenitorFormsGameTests::supreme);
        FUNCTIONS.register("chaos_primogenitor_form_oak", () -> PrimogenitorFormsGameTests::oak);
        FUNCTIONS.register("chaos_primogenitor_form_sleeper", () -> PrimogenitorFormsGameTests::sleeper);
        FUNCTIONS.register("chaos_primogenitor_passive_shed", () -> PrimogenitorFormsGameTests::shed);
        FUNCTIONS.register("chaos_primogenitor_passive_carried_on", () -> PrimogenitorFormsGameTests::carriedOn);
        FUNCTIONS.register("chaos_primogenitor_passive_hard", () -> PrimogenitorFormsGameTests::hardToBeRidOf);
        FUNCTIONS.register("chaos_primogenitor_passive_seeds", () -> PrimogenitorFormsGameTests::seeds);
        FUNCTIONS.register("chaos_primogenitor_passive_prayer", () -> PrimogenitorFormsGameTests::prayer);
    }

    private PrimogenitorFormsGameTests() {}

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
        PrimogenitorPassives.keepBody(p);
        p.setHealth(p.getMaxHealth());
        h.addCleanup(ok -> {
            for (PrimogenitorPart part : ChaosPrimogenitor.PARTS) part.leaves(p);
            Offspring.leave(p);
            ChaosPrimogenitor.clearState(p);
            SoulCore.setPathway(p, "none");
            p.discard();
        });
        return p;
    }

    private static ServerPlayer caster(GameTestHelper h, int sequence) { return player(h, ChaosPrimogenitor.PATHWAY, sequence, 1.5, 0.5); }

    private static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, double x, double z, float health) {
        T mob = h.spawnWithNoFreeWill(type, new Vec3(x, 1, z));
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        TestKit.health(mob, health, health);
        h.addCleanup(ok -> mob.discard());
        return mob;
    }

    /** How much of one blow of a fist arrives. */
    private static float blow(LivingEntity by, LivingEntity victim, float amount) {
        float before = victim.getHealth();
        victim.invulnerableTime = 0;
        victim.hurtServer((ServerLevel) victim.level(), victim.damageSources().mobAttack(by), amount);
        return before - victim.getHealth();
    }

    // =========================
    // Forms
    // =========================

    /** Each Sequence has a form of its own, on a player and on a mob. Picking it again ends it for nothing, and nothing of it is left. */
    private static void shapes(GameTestHelper h) {
        TestKit.room(h);
        TestKit.setBlock(h, new BlockPos(1, 0, 0), Blocks.STONE.defaultBlockState());                 // the floor went with the cage, and an oak needs ground
        ServerLevel sl = h.getLevel();
        ServerPlayer p = caster(h, 4);
        for (int sequence = 4; sequence >= 0; sequence--) {
            SoulCore.setSequence(p, sequence);
            h.assertTrue(PrimogenitorForms.current(p) == -1 && PrimogenitorForms.mythicalForm(p, sl) == AbilityWheel.Result.DONE && PrimogenitorForms.current(p) == sequence, "Form of Sequence " + sequence);
            h.assertTrue(TestKit.near(p.getAttributeValue(Attributes.SCALE) * 1.8, PrimogenitorForms.SHAPES[sequence].height(), 0.1), "As tall as it says: " + p.getAttributeValue(Attributes.SCALE) * 1.8);
            h.assertTrue(HiddenBody.isHidden(p) && Flight.has(p) == (sequence != 1 && sequence != 2), "Only the form is seen, and an oak does not fly: " + sequence);
            h.assertTrue(p.getAttributeValue(Attributes.MOVEMENT_SPEED) == 0 == (sequence == 1), "Only an oak stands still: " + sequence);
            h.assertTrue(PrimogenitorForms.description(p).contains(PrimogenitorForms.SHAPES[sequence].name()), "It says so");
            h.assertTrue(PrimogenitorForms.mythicalForm(p, sl) == AbilityWheel.Result.FREE && PrimogenitorForms.current(p) == -1 && !GiantForm.isGiant(p) && !Flight.has(p), "And themselves again");
            h.assertTrue(p.getAttributeValue(Attributes.MOVEMENT_SPEED) > 0 && p.getAbilities().getWalkingSpeed() == 0.1f && p.getAbilities().getFlyingSpeed() == 0.05f, "On their own feet");
        }
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.5, 40);
        BeyonderMobs.make(husk, ChaosPrimogenitor.PATHWAY, 3);
        h.assertTrue(PrimogenitorForms.take(husk, sl) && PrimogenitorForms.current(husk) == 3 && GiantForm.ticksLeft(husk) == PrimogenitorForms.MOB_TICKS, "Mobs too, for a while");
        PrimogenitorForms.end(husk);
        h.assertFalse(PrimogenitorForms.isIn(husk), "And it ends");
        h.succeed();
    }

    /** Blows do 40% less, and seeds fall one after another, one in each. */
    private static void mother(GameTestHelper h) {
        ServerPlayer p = caster(h, 4);
        ServerLevel sl = h.getLevel();
        Mob near = mob(h, EntityTypes.PILLAGER, 1.5, 1.5, 100), far = mob(h, EntityTypes.PILLAGER, 1.5, 2.5, 100);
        float plain = blow(near, p, 20);
        h.assertTrue(PrimogenitorForms.take(p, sl), "Taken");
        h.assertTrue(TestKit.near(blow(near, p, 20), plain * 0.6, 0.05), "Six tenths of " + plain);
        h.assertTrue(PrimogenitorForms.dropSeed(p, sl) == near && PrimogenitorSeeds.hasSeed(near, p), "The nearest first");
        h.assertTrue(PrimogenitorForms.dropSeed(p, sl) == far, "Then the next one");
        h.succeed();
    }

    /** Friends take 40% less, one blow no more than a tenth, and a step breaks the ground under enemies only. */
    private static void supreme(GameTestHelper h) {
        ServerPlayer p = caster(h, 2), friend = player(h, "Sun", 5, 0.5, 1.5);
        ServerLevel sl = h.getLevel();
        Friends.add(p, friend.getUUID(), "friend", true);
        Mob pillager = mob(h, EntityTypes.PILLAGER, 1.5, 2.5, 100), cow = mob(h, EntityTypes.COW, 2.5, 1.5, 100);
        float plain = blow(pillager, friend, 10);
        h.assertTrue(PrimogenitorForms.take(p, sl), "Taken");
        PrimogenitorForms.cover(p, sl);
        h.assertTrue(TestKit.near(blow(pillager, friend, 10), plain * 0.6, 0.05), "Under the raised arms");
        h.assertTrue(TestKit.near(blow(pillager, p, 90), p.getMaxHealth() * 0.1, 0.05), "A tenth of the whole health at most");
        float whole = friend.getHealth();
        pillager.invulnerableTime = 0;
        PrimogenitorForms.step(p, sl);
        h.assertTrue(pillager.getHealth() < 100 && cow.getHealth() == 100 && friend.getHealth() == whole, "The ground breaks under the pillager alone");
        h.succeed();
    }

    /** Roots strike three of four, a friend in the shade heals, and fruit falls while there is room. */
    private static void oak(GameTestHelper h) {
        TestKit.room(h);
        TestKit.setBlock(h, new BlockPos(1, 0, 0), Blocks.STONE.defaultBlockState());
        ServerPlayer p = caster(h, 1), friend = player(h, "Sun", 5, 0.5, 0.5);
        ServerLevel sl = h.getLevel();
        Friends.add(p, friend.getUUID(), "friend", true);
        List<Mob> foes = List.of(mob(h, EntityTypes.PILLAGER, 0.5, 1.5, 100), mob(h, EntityTypes.PILLAGER, 2.5, 1.5, 100), mob(h, EntityTypes.PILLAGER, 1.5, 1.5, 100), mob(h, EntityTypes.PILLAGER, 1.5, 2.5, 100));
        h.assertTrue(PrimogenitorForms.take(p, sl) && Spells.cannotBeMoved(p), "It has taken root");
        PrimogenitorForms.rootsStrike(p, sl);
        h.assertTrue(foes.stream().filter(one -> one.getHealth() < 100).count() == PrimogenitorForms.ROOTS_AT_ONCE && foes.get(3).getHealth() == 100, "Three, and the farthest is spared");
        friend.setHealth(50);
        PrimogenitorForms.shade(p, sl);
        h.assertTrue(TestKit.near(friend.getHealth(), 50 + PrimogenitorForms.SHADE_HEALS, 0.05), "It is good to stand here: " + friend.getHealth());
        Mob child = PrimogenitorForms.fruitFalls(p, sl);
        h.assertTrue(child != null && PrimogenitorChildren.isChildOf(child, p) && PrimogenitorChildren.taken(p) == 1, "A fruit is a child, and one of them");
        h.succeed();
    }

    /** It turns over: a twentieth of everyone's health, a fiftieth of a boss's. */
    private static void sleeper(GameTestHelper h) {
        ServerPlayer p = caster(h, 0);
        ServerLevel sl = h.getLevel();
        Mob pillager = mob(h, EntityTypes.PILLAGER, 1.5, 1.5, 100), boss = mob(h, EntityTypes.PILLAGER, 1.5, 2.5, 500), cow = mob(h, EntityTypes.COW, 2.5, 1.5, 100);
        h.assertTrue(PrimogenitorForms.take(p, sl), "Taken");
        PrimogenitorForms.turnOver(p, sl);
        h.assertTrue(TestKit.near(pillager.getHealth(), 95, 0.1) && TestKit.near(boss.getHealth(), 490, 0.1) && cow.getHealth() == 100, "5%, 2%, and no sheep: " + pillager.getHealth() + ", " + boss.getHealth());
        h.succeed();
    }

    // =========================
    // Passives
    // =========================

    /** What is foul stays for 5 seconds and goes with the skin. */
    private static void shed(GameTestHelper h) {
        ServerPlayer p = caster(h, 4);
        ServerLevel sl = h.getLevel();
        h.assertFalse(PrimogenitorDivinity.shedSkin(p, sl), "Nothing to shed");
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 1200));
        for (int second = 0; second < PrimogenitorDivinity.SHEDS_AFTER; second++) h.assertFalse(PrimogenitorDivinity.shedSkin(p, sl), "Not yet: " + second);
        h.assertTrue(p.hasEffect(MobEffects.POISON) && PrimogenitorDivinity.shedSkin(p, sl) && !p.hasEffect(MobEffects.POISON), "Now it is");
        h.succeed();
    }

    /** The nearest child dies instead, they stand where it stood with half their health, and not twice in 30 seconds. */
    private static void carriedOn(GameTestHelper h) {
        TestKit.room(h);
        ServerPlayer p = caster(h, 4);
        ServerLevel sl = h.getLevel();
        Mob cow = mob(h, EntityTypes.COW, 0.5, 1.5, 100), killer = mob(h, EntityTypes.PILLAGER, 2.5, 0.5, 100);
        Mob near = PrimogenitorChildren.born(p, cow, sl, h.absoluteVec(new Vec3(1.5, 1, 1.5))), far = PrimogenitorChildren.born(p, cow, sl, h.absoluteVec(new Vec3(1.5, 1, 2.5)));
        h.assertTrue(near != null && far != null, "Two children");
        Vec3 there = near.position();
        blow(killer, p, 5000);
        h.assertTrue(p.isAlive() && TestKit.near(p.getHealth(), p.getMaxHealth() / 2, 0.1), "Alive with half: " + p.getHealth());
        h.assertTrue(!near.isAlive() && far.isAlive(), "The nearest one died");
        h.assertTrue(p.position().distanceTo(there) < 1.5, "They stand where it stood");
        DeathSaves.endGrace(p);
        blow(killer, p, 5000);
        h.assertTrue(!p.isAlive(), "Once in 30 seconds");
        h.succeed();
    }

    /** One blow, a quarter. Seals and exile let go after 2 seconds, not before. */
    private static void hardToBeRidOf(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h).namePrefix("hard-").at(1.5, 1, 0.5).spawn();               // the mock player counts as creative, and nobody exiles that
        SoulCore.setPathway(p, ChaosPrimogenitor.PATHWAY);
        SoulCore.setSequence(p, 2);
        h.addCleanup(ok -> {
            ChaosPrimogenitor.clearState(p);
            SoulCore.setPathway(p, "none");
        });
        Mob pillager = mob(h, EntityTypes.PILLAGER, 1.5, 2.5, 100);
        h.assertTrue(TestKit.near(blow(pillager, p, 5000), p.getMaxHealth() / 4, 0.05), "A quarter at most");
        Seal.apply(p, 400);
        Exile.banish(p, 400);
        for (int tick = 1; tick < PrimogenitorDivinity.HOLDS_END; tick++) PrimogenitorDivinity.slipOut(p);
        h.assertTrue(Seal.isSealed(p) && Exile.isExiled(p), "Held for now: " + Seal.isSealed(p) + ", " + Exile.isExiled(p));
        PrimogenitorDivinity.slipOut(p);
        h.assertTrue(!Seal.isSealed(p) && !Exile.isExiled(p), "And out of it");
        h.succeed();
    }

    /** Whoever strikes the Chaos Primogenitor carries a seed, and so does the next one when a child kills. */
    private static void seeds(GameTestHelper h) {
        TestKit.room(h);
        ServerPlayer p = caster(h, 0);
        ServerLevel sl = h.getLevel();
        Mob striker = mob(h, EntityTypes.PILLAGER, 1.5, 1.5, 100), next = mob(h, EntityTypes.PILLAGER, 1.5, 2.5, 100), cow = mob(h, EntityTypes.COW, 0.5, 2.5, 20);
        blow(striker, p, 1);
        h.assertTrue(PrimogenitorSeeds.hasSeed(striker, p) && !PrimogenitorSeeds.hasSeed(next, p), "Original Sin");
        Mob child = PrimogenitorChildren.born(p, cow, sl, h.absoluteVec(new Vec3(2.5, 1, 2.5)));
        h.assertTrue(child != null, "A child");
        blow(child, cow, 5000);
        h.assertTrue(!cow.isAlive() && PrimogenitorSeeds.hasSeed(next, p), "Endless");
        h.succeed();
    }

    /** The altar stands, and an answered prayer heals, cleans and leaves a second heart. */
    private static void prayer(GameTestHelper h) {
        ServerPlayer mother = caster(h, 3), worshipper = player(h, "Sun", 9, 1.5, 2.5);
        RitualDeity goddess = h.getLevel().registryAccess().lookupOrThrow(RitualDeity.REGISTRY)
                .getValueOrThrow(ResourceKey.create(RitualDeity.REGISTRY, Identifier.fromNamespaceAndPath("circle_of_inevitability", "the_mother_goddess_of_depravity")));
        h.assertTrue(goddess.rotation().size() == 4 && goddess.name().equals("The Mother Goddess of Depravity"), "She has her altar");
        worshipper.giveExperienceLevels(8);
        worshipper.setHealth(10);
        worshipper.addEffect(new MobEffectInstance(MobEffects.POISON, 600));
        h.assertTrue(PrimogenitorDivinity.answerPrayer(mother, worshipper), "Answered");
        h.assertTrue(worshipper.experienceLevel == 3 && mother.experienceLevel == 5, "Its price");
        h.assertTrue(worshipper.getHealth() == worshipper.getMaxHealth() && !worshipper.hasEffect(MobEffects.POISON) && PrimogenitorSeeds.heartOf(worshipper) != null, "Whole, clean, and not alone");
        h.succeed();
    }
}
