package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Fallen;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.DeathWard;
import net.lukario.circleofinevitability.status.InVain;
import net.lukario.circleofinevitability.status.Rot;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.SpellSeal;
import net.lukario.circleofinevitability.status.Substitute;
import net.lukario.circleofinevitability.status.Tempo;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/** Time in key 7 of the Second Law Pathway. Run: ./gradlew runGameTestServer -PonlyTests=second_law_time_* */
public final class SecondLawTimeGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    /** Fields are this small here: the next test stands close by. */
    private static final double SMALL = 3.5;
    private static final String PACE = "second_law_pace", OTHER = "second_law_test_field";

    static {
        FUNCTIONS.register("second_law_time_paces", () -> SecondLawTimeGameTests::paces);
        FUNCTIONS.register("second_law_time_faster", () -> SecondLawTimeGameTests::faster);
        FUNCTIONS.register("second_law_time_no_beginning", () -> SecondLawTimeGameTests::noBeginning);
        FUNCTIONS.register("second_law_time_no_process", () -> SecondLawTimeGameTests::noProcess);
        FUNCTIONS.register("second_law_time_no_outcome", () -> SecondLawTimeGameTests::noOutcome);
        FUNCTIONS.register("second_law_time_old_age", () -> SecondLawTimeGameTests::oldAge);
        FUNCTIONS.register("second_law_time_years", () -> SecondLawTimeGameTests::years);
        FUNCTIONS.register("second_law_time_obsolete", () -> SecondLawTimeGameTests::obsolete);
    }

    private SecondLawTimeGameTests() {}

    private static ServerPlayer player(GameTestHelper h, String pathway, int sequence, double x, double z) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(x, 1, z));
        p.setPos(at.x, at.y, at.z);
        SoulCore.setPathway(p, pathway);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        p.setHealth(p.getMaxHealth());
        SecondLaw.clearState(p);
        h.addCleanup(ok -> {
            SecondLaw.clearState(p);
            for (Case c : Cases.all(p)) Cases.end(c, Cases.End.GONE);
            SpellSeal.unsealAll(p);
            DeathWard.disarm(p);
            SoulCore.setPathway(p, "none");                     // saved with the test player: the next test starts clean
            p.discard();
        });
        return p;
    }

    private static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, double x, double z, float health) {
        T mob = h.spawnWithNoFreeWill(type, new Vec3(x, 1, z));
        BeyonderMobs.roll(mob);                                 // now, not on its first tick: then it stays what it is
        BeyonderMobs.clear(mob);
        TestKit.health(mob, health, health);
        h.addCleanup(ok -> mob.discard());
        return mob;
    }

    private static AbilityWheel.Result cast(ServerPlayer p, String key) {
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        return SecondLaw.TIME_AND_THE_END.cast(p, SecondLaw.TIME_AND_THE_END.entry(key), true);
    }

    private static void lookAt(ServerPlayer p, LivingEntity target) {
        p.lookAt(EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
    }

    /** A third of its speed, then another speed each second, and its own again when the field ends. */
    private static void paces(GameTestHelper h) {
        ServerPlayer p = player(h, SecondLaw.PATHWAY, 2, 1.5, 0.5);
        ServerLevel sl = h.getLevel();
        Mob pig = mob(h, EntityTypes.PIG, 1.5, 2.5, 40);
        double own = pig.getAttributeValue(Attributes.MOVEMENT_SPEED);
        SecondLawTime.flow(p, sl, SecondLawTime.Pace.SLOWER, SMALL);
        h.runAfterDelay(8, () -> {
            double now = pig.getAttributeValue(Attributes.MOVEMENT_SPEED);
            h.assertTrue(TestKit.near(now, own * SecondLawTime.SLOW, own * 0.02), "A third: " + now + " of " + own);
            h.assertTrue(Tempo.of(p) == 1, "The caster does not notice");
            SecondLawTime.flow(p, sl, SecondLawTime.Pace.BROKEN, SMALL);
            h.assertTrue(SecondLawTime.paceOf(p) == SecondLawTime.Pace.BROKEN, "One pace at a time");
        });
        h.runAfterDelay(18, () -> {
            double tempo = Tempo.of(pig);
            h.assertTrue(SecondLawTime.isIn(pig, SecondLawTime.Pace.BROKEN) && tempo >= SecondLawTime.BROKEN_LEAST - 0.01 && tempo <= SecondLawTime.BROKEN_MOST + 0.01, "Somewhere between: " + tempo);
            Zone.close(p, PACE);
            h.assertTrue(SecondLawTime.paceOf(p) == null && Tempo.of(pig) == 1, "Over");
            h.assertTrue(TestKit.near(pig.getAttributeValue(Attributes.MOVEMENT_SPEED), own, own * 0.01), "Its own speed again");
            h.succeed();
        });
    }

    /** Buffs and fields run out three times as fast, the body does not run. */
    private static void faster(GameTestHelper h) {
        ServerPlayer p = player(h, SecondLaw.PATHWAY, 2, 1.5, 0.5);
        ServerLevel sl = h.getLevel();
        Mob pig = mob(h, EntityTypes.PIG, 1.5, 2.5, 40);
        pig.addEffect(new MobEffectInstance(MobEffects.SPEED, 800));
        Zone.at(pig.position(), 2).lasts(800).affects(one -> false).open(pig, sl, OTHER);
        SecondLawTime.flow(p, sl, SecondLawTime.Pace.FASTER, SMALL);
        h.runAfterDelay(50, () -> {                              // two seconds have been hurried by then
            MobEffectInstance speed = pig.getEffect(MobEffects.SPEED);
            int most = 800 - 50 - 2 * 20 * (SecondLawTime.PACE_TIMES - 1) + 6;
            h.assertTrue(speed != null && speed.getDuration() <= most && speed.getDuration() > 500, "The buff: " + (speed == null ? "gone" : speed.getDuration()));
            int left = Zone.ticksLeft(pig, OTHER);
            h.assertTrue(left > 500 && left <= most, "The field: " + left);
            h.assertTrue(Tempo.of(pig) == 1, "Its body runs as ever");
            h.succeed();
        });
    }

    /** Three casts, each counted once, and no silence takes after one. */
    private static void noBeginning(GameTestHelper h) {
        ServerPlayer p = player(h, SecondLaw.PATHWAY, 1, 1.5, 0.5);
        Mob pig = mob(h, EntityTypes.PIG, 1.5, 2.5, 40);
        lookAt(p, pig);
        SecondLawTime.noBeginning(p, h.getLevel());
        h.assertTrue(SecondLawTime.beginningsLeft(p) == SecondLawTime.CUT_THINGS, "Three");
        h.assertTrue(SecondLawTime.skipsBeginning(p) && SecondLawTime.beginningsLeft(p) == 2, "One asked for");
        Silence.apply(p, 100);
        h.assertFalse(Silence.isSilenced(p), "Nothing breaks it off");
        h.runAfterDelay(2, () -> {
            h.assertTrue(cast(p, "old_age") == AbilityWheel.Result.DONE, "Cast");
            h.assertTrue(SecondLawTime.beginningsLeft(p) == 1, "A cast that has no wind-up counts too: " + SecondLawTime.beginningsLeft(p));
            h.assertTrue(SecondLawTime.skipsBeginning(p) && !SecondLawTime.skipsBeginning(p), "And no more than three");
            h.succeed();
        });
    }

    /** Fire, poison and a Strain are over at once, and all their harm is done. With nothing under way nothing is paid. */
    private static void noProcess(GameTestHelper h) {
        ServerPlayer p = player(h, SecondLaw.PATHWAY, 2, 1.5, 0.5);
        ServerLevel sl = h.getLevel();
        Mob pig = mob(h, EntityTypes.PIG, 1.5, 2.5, 100);
        lookAt(p, pig);
        h.assertTrue(cast(p, "cut_the_moment") == AbilityWheel.Result.FREE, "The menu costs nothing");
        float before = SoulCore.getSpirituality(p);
        h.assertFalse(SecondLawTime.choose(p, sl, SecondLawTime.Cut.NO_PROCESS), "Nothing is under way");
        h.assertTrue(SoulCore.getSpirituality(p) == before, "And nothing is paid");
        pig.setRemainingFireTicks(200);
        pig.addEffect(new MobEffectInstance(MobEffects.POISON, 250));
        cast(p, "cut_the_moment");
        h.assertTrue(SecondLawTime.choose(p, sl, SecondLawTime.Cut.NO_PROCESS), "Cut");
        h.assertTrue(pig.getHealth() < 95 && !pig.isOnFire() && !pig.hasEffect(MobEffects.POISON), "All of it at once: " + pig.getHealth());
        h.assertTrue(SoulCore.getSpirituality(p) < before, "That is paid for");
        h.assertTrue(Cases.infect(pig, p, true), "Ill");
        h.assertTrue(SecondLawTime.noProcess(p, pig, sl), "The whole illness");
        h.assertTrue(!pig.isAlive() || Cases.of(pig, p) == null, "It has run its course");
        h.succeed();
    }

    /** Three blows that do not land, and the fourth does. */
    private static void noOutcome(GameTestHelper h) {
        ServerPlayer p = player(h, SecondLaw.PATHWAY, 2, 1.5, 0.5);
        Mob husk = mob(h, EntityTypes.HUSK, 0.5, 2.5, 40), pig = mob(h, EntityTypes.PIG, 1.5, 2.5, 40);
        SecondLawTime.noOutcome(p, husk, h.getLevel());
        for (int i = 0; i < SecondLawTime.CUT_THINGS; i++) {
            int left = SecondLawTime.CUT_THINGS - 1 - i;
            h.runAfterDelay(1 + 2 * i, () -> {
                pig.hurt(pig.damageSources().mobAttack(husk), 5);
                h.assertTrue(pig.getHealth() == 40 && InVain.left(husk) == left, "Nothing comes of it, left: " + InVain.left(husk));
            });
        }
        h.runAfterDelay(2 + 2 * SecondLawTime.CUT_THINGS, () -> {
            pig.hurt(pig.damageSources().mobAttack(husk), 5);
            h.assertTrue(pig.getHealth() < 40, "The fourth lands");
            h.succeed();
        });
    }

    /** What it loses comes back; no save helps at 100; a Reincarnation does. */
    private static void oldAge(GameTestHelper h) {
        ServerPlayer p = player(h, SecondLaw.PATHWAY, 1, 1.5, 0.5);
        ServerLevel sl = h.getLevel();
        Mob lives = mob(h, EntityTypes.PIG, 0.5, 2.5, 100), dies = mob(h, EntityTypes.PIG, 1.5, 2.5, 100);
        double speed = lives.getAttributeValue(Attributes.MOVEMENT_SPEED);
        h.assertTrue(SecondLawAges.oldAge(p, lives, sl) && !SecondLawAges.oldAge(p, lives, sl), "Once");
        for (int i = 0; i < 5; i++) SecondLawAges.older(lives);
        h.assertTrue(TestKit.near(lives.getMaxHealth(), 100 * (1 - 5 * SecondLawAges.OLD_AGE_LOSS), 0.1), "Five seconds: " + lives.getMaxHealth());
        h.assertTrue(TestKit.near(lives.getAttributeValue(Attributes.MOVEMENT_SPEED), speed * (1 - 5 * SecondLawAges.OLD_AGE_LOSS), 0.001), "And slower");
        h.assertTrue(TestKit.near(Rot.of(lives), 5 * SecondLawAges.OLD_AGE_ROT, 0.01), "Rot: " + Rot.of(lives));
        for (int i = 5; i < SecondLawAges.OLD_AGE_SECONDS; i++) SecondLawAges.older(lives);
        h.assertTrue(lives.isAlive() && !SecondLawAges.isAging(lives), "It lives to see the end");
        Rot.clear(lives);                                       // that slows it too, and stays
        h.assertTrue(lives.getMaxHealth() == 100 && TestKit.near(lives.getAttributeValue(Attributes.MOVEMENT_SPEED), speed, 0.001), "All of it is back: " + lives.getMaxHealth());

        DeathWard.arm(dies, 200, 1f, null);
        Substitute.arm(dies, 200, 3, (who, source, amount, level) -> {});
        SecondLawAges.oldAge(p, dies, sl);
        Rot.addExactly(dies, p, 98);
        SecondLawAges.older(dies);
        h.assertFalse(dies.isAlive() || SecondLawAges.isAging(dies), "Neither the ward nor the stand-in helps");

        ServerPlayer death = player(h, "Death", 4, 2.5, 2.5);
        DeathWard.arm(death, 200, 1f, null);
        h.assertTrue(SecondLawAges.oldAge(p, death, sl), "Death grows old too");
        Rot.addExactly(death, p, 98);
        SecondLawAges.older(death);
        h.assertTrue(death.isAlive() && Rot.of(death) == 0 && !SecondLawAges.isAging(death), "A new life, young and clean: " + Rot.of(death));
        h.succeed();
    }

    /** Young ones grow up, wheat ripens, the undead crumble, and nobody can raise what dies there. */
    private static void years(GameTestHelper h) {
        TestKit.room(h);                                                         // the search for fields looks down from the sky
        for (BlockPos pos : BlockPos.betweenClosed(-1, 0, -1, 3, 0, 3)) TestKit.setBlock(h, pos.immutable(), Blocks.STONE.defaultBlockState());
        ServerPlayer p = player(h, SecondLaw.PATHWAY, 1, 1.5, 0.5);
        ServerLevel sl = h.getLevel();
        BlockPos wheat = h.absolutePos(new BlockPos(0, 2, 0));
        TestKit.setBlock(h, new BlockPos(0, 1, 0), Blocks.FARMLAND.defaultBlockState());
        TestKit.setBlock(h, new BlockPos(0, 2, 0), Blocks.WHEAT.defaultBlockState());
        Mob calf = mob(h, EntityTypes.COW, 0.5, 2.5, 40), husk = mob(h, EntityTypes.HUSK, 1.5, 2.5, 40), pig = mob(h, EntityTypes.PIG, 2.5, 2.5, 40);
        calf.setBaby(true);
        SecondLawAges.yearsFall(p, sl, SMALL);
        h.runAfterDelay(32, () -> {
            h.assertTrue(calf.isBaby(), "One year is not enough");
            h.assertTrue(husk.getHealth() <= 40 * (1 - SecondLawAges.UNDEAD_CRUMBLE) + 0.1, "It crumbles: " + husk.getHealth());
            h.assertTrue(Rot.of(pig) >= SecondLawAges.YEARS_ROT - 0.01, "Rot: " + Rot.of(pig));
            pig.kill(sl);
        });
        h.runAfterDelay(35, () -> h.assertTrue(Fallen.near(sl, pig.position(), 3, 40).stream().noneMatch(body -> body.id().equals(pig.getUUID())), "Only dust is left"));
        h.runAfterDelay(72, () -> {                                              // fields are found by chance: three years, not one
            BlockState state = sl.getBlockState(wheat);
            h.assertTrue(state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state), "The wheat is ripe: " + state);
        });
        h.runAfterDelay(20 * SecondLawAges.GROWN_AFTER + 12, () -> {
            h.assertFalse(calf.isBaby(), "Grown up");
            h.succeed();
        });
    }

    /** The list holds what is really there, and what is picked stops working. */
    private static void obsolete(GameTestHelper h) {
        ServerPlayer p = player(h, SecondLaw.PATHWAY, 1, 1.5, 0.5), enemy = player(h, SecondLaw.PATHWAY, 4, 0.5, 2.5);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 2.5, 2.5, 40);
        lookAt(p, husk);
        Zone.at(husk.position(), 2).lasts(400).affects(one -> false).open(husk, sl, OTHER);
        DeathWard.arm(husk, 400, 1f, null);
        Casts.wheelCast(enemy, SecondLaw.DOOM, SecondLaw.DOOM.entry("sure_hit"));
        Casts.Cast last = Casts.last(enemy);
        h.assertTrue(last != null, "It cast something");

        pick(h, p, sl, thing -> thing.name().startsWith("The field of") && thing.at().distanceTo(husk.position()) < 0.1);
        h.assertFalse(Zone.isOpen(husk, OTHER), "The field has ended");
        pick(h, p, sl, thing -> thing.name().startsWith("What would save") && thing.at().distanceTo(husk.getBoundingBox().getCenter()) < 0.1);
        h.assertFalse(DeathWard.isArmed(husk), "The ward has run out");
        pick(h, p, sl, thing -> thing.name().equals(last.name()) && thing.at().distanceTo(enemy.getBoundingBox().getCenter()) < 0.1);
        h.assertTrue(SpellSeal.ticksLeft(enemy, last) > SecondLawAges.ABILITY_GONE - 5, "Sealed for a minute");
        enemy.lookAt(EntityAnchorArgument.Anchor.EYES, husk.getBoundingBox().getCenter());
        float health = husk.getHealth();
        h.assertTrue(SecondLaw.DOOM.cast(enemy, SecondLaw.DOOM.entry("sure_hit"), true) == AbilityWheel.Result.REFUSED && husk.getHealth() == health, "It does not work any more");
        h.succeed();
    }

    /** Opens the list, picks the one thing that fits, and sees that it was paid for. */
    private static void pick(GameTestHelper h, ServerPlayer p, ServerLevel sl, java.util.function.Predicate<SecondLawAges.Thing> which) {
        List<SecondLawAges.Thing> things = SecondLawAges.thingsAround(p, sl);
        int index = -1;
        for (int i = 0; i < things.size() && index < 0; i++) if (which.test(things.get(i))) index = i;
        h.assertTrue(index >= 0, "It is on the list: " + things.stream().map(SecondLawAges.Thing::name).toList());
        h.assertTrue(cast(p, "it_is_obsolete") == AbilityWheel.Result.FREE, "The list costs nothing");
        float before = SoulCore.getSpirituality(p);
        h.assertTrue(AbilityList.handleChoice(p, "second_law_obsolete", List.of(index)), "Picked");
        h.assertTrue(SoulCore.getSpirituality(p) < before, "And paid for");
    }
}
