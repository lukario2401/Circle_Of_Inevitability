package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.fate.FortuneBars.Bar;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Freeze;
import net.lukario.circleofinevitability.status.Burial;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.Phase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessKeysGameTests.*;

/** Key 6 of the Darkness Pathway. Run: ./gradlew runGameTestServer -PonlyTests=darkness_pathway_misfortune_* */
public final class DarknessMisfortuneGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        test("curse", DarknessMisfortuneGameTests::curse);
        test("curse_is_catching", DarknessMisfortuneGameTests::catching);
        test("curse_and_fate", DarknessMisfortuneGameTests::fate);
        test("curse_for_all", DarknessMisfortuneGameTests::forAll);
        test("one_worse", DarknessMisfortuneGameTests::oneWorse);
        test("happens", DarknessMisfortuneGameTests::happens);
        test("happens_unknown", DarknessMisfortuneGameTests::unknown);
        test("ground", DarknessMisfortuneGameTests::ground);
        test("ground_food", DarknessMisfortuneGameTests::food);
        test("ground_follows", DarknessMisfortuneGameTests::follows);
        test("charge", DarknessMisfortuneGameTests::charge);
        test("charge_three_times", DarknessMisfortuneGameTests::threeCharges);
        test("is_me", DarknessMisfortuneGameTests::isMe);
        test("nation", DarknessMisfortuneGameTests::nation);
        test("flood", DarknessMisfortuneGameTests::flood);
        test("quake", DarknessMisfortuneGameTests::quake);
        test("drought", DarknessMisfortuneGameTests::drought);
        test("winter", DarknessMisfortuneGameTests::winter);
        test("storm", DarknessMisfortuneGameTests::storm);
        test("adds_up", DarknessMisfortuneGameTests::addsUp);
        test("great_storm", DarknessMisfortuneGameTests::greatStorm);
        test("great_flood", DarknessMisfortuneGameTests::greatFlood);
        test("moon", DarknessMisfortuneGameTests::moon);
        test("mobs", DarknessMisfortuneGameTests::mobs);
    }

    private static void test(String name, Consumer<GameTestHelper> what) { FUNCTIONS.register("darkness_pathway_misfortune_" + name, () -> what); }

    private DarknessMisfortuneGameTests() {}

    private static void has(LivingEntity one, double misfortune) { FortuneBars.set(one, Bar.MISFORTUNE, misfortune); }

    private static ServerPlayer ends(GameTestHelper h, ServerPlayer p) {
        h.addCleanup(ok -> {
            Nation.ends(p);
            IllFated.ends(p);
            Curse.forget(p);
            Phase.leave(p);
        });
        return p;
    }

    // ---------- Curse of Misfortune, Let It Happen ----------

    private static void curse(GameTestHelper h) {
        ServerPlayer p = ends(h, player(h, 4));
        Mob mob = mob(h, 1.5, 7.5), other = mob(h, 6.5, 7.5);
        done(h, p, "curse_of_misfortune");
        near(h, Misfortune.amount(mob), 5, "5 Misfortune");
        h.assertTrue(cast(p, "curse_of_misfortune") == AbilityWheel.Result.REFUSED, "one star is enough");
        Misfortune.clear(mob);
        near(h, Misfortune.amount(mob), 5, "nothing takes it away");
        near(h, FortuneBars.transfer(mob, other, Bar.MISFORTUNE, 5) + Misfortune.amount(other), 0, "nor can it be handed on");
        FortuneBars.add(mob, Bar.LUCK, 50);
        near(h, FortuneBars.get(mob, Bar.LUCK), 0, "and no luck comes");
        h.assertTrue(Misfortune.happensNow(mob, 0) != null && Misfortune.amount(mob) < 5, "only its own mishaps use it up");
        Curse.ends(mob);
        Misfortune.clear(mob);
        near(h, Misfortune.amount(mob), 0, "without the star it can be cleansed");
        h.succeed();
    }

    private static void catching(GameTestHelper h) {
        ServerPlayer p = ends(h, player(h, 3));
        Mob mob = mob(h, 1.5, 7.5), beside = mob(h, 3.5, 7.5), far = mob(h, 9.5, 7.5);
        done(h, p, "curse_of_misfortune");
        boolean[] caught = {false};
        h.onEachTick(() -> caught[0] |= Misfortune.amount(beside) > .9);
        h.runAfterDelay(20, () -> {
            h.assertTrue(caught[0], "whoever stands beside it catches it");
            near(h, Misfortune.amount(far), 0, "not whoever is far away");
            h.assertTrue(Misfortune.amount(beside) <= 2, "once: " + Misfortune.amount(beside));
            h.succeed();
        });
    }

    private static void fate(GameTestHelper h) {
        ServerPlayer p = ends(h, player(h, 2)), edict = someone(h, 1.5, 7.5);
        SoulCore.setPathway(edict, "Eternal Edict");
        SoulCore.setSequence(edict, 2);
        Curse.gives(p, edict, 10, 100);
        double refused = Misfortune.amount(edict);
        h.assertTrue(refused < 10, "half of it slides off: " + refused);
        Misfortune.clear(edict);
        SoulCore.setSequence(p, 1);
        Curse.gives(p, edict, 10, 100);
        near(h, Misfortune.amount(edict), 10, "from Sequence 1 on nothing does");
        h.succeed();
    }

    private static void forAll(GameTestHelper h) {
        ServerPlayer p = ends(h, player(h, 0));
        Mob one = mob(h, 0.5, 8.5), two = mob(h, 4.5, 8.5), behind = mob(h, 1.5, -5.5);
        done(h, p, "curse_of_misfortune");
        near(h, Misfortune.amount(one), 40, "everybody you see");
        near(h, Misfortune.amount(two), 40, "all of them");
        near(h, Misfortune.amount(behind), 0, "but nobody behind you");
        h.succeed();
    }

    private static void oneWorse(GameTestHelper h) {
        Mob mob = mob(h, 1.5, 1.5);
        h.assertTrue(Misfortune.happensNow(mob, 1) == null, "without Misfortune nothing happens");
        has(mob, 1);
        h.assertTrue(Misfortune.happensNow(mob, 1) == Misfortune.Mishap.FUMBLE, "at level 1 it could only stumble");
        near(h, Misfortune.amount(mob), 0, "that used it up");
        has(mob, 30);
        near(h, Misfortune.takeAll(mob), 30, "all of it can be taken");
        near(h, Misfortune.amount(mob), 0, "and is gone");
        h.succeed();
    }

    private static void happens(GameTestHelper h) {
        ServerPlayer p = ends(h, player(h, 4));
        Mob mob = mob(h, 1.5, 7.5);
        h.assertTrue(cast(p, "let_it_happen") == AbilityWheel.Result.REFUSED, "it has no Misfortune");
        has(mob, 1);
        done(h, p, "let_it_happen");
        h.runAfterDelay(MisfortuneFx.STAR_STRIKES + 3, () -> {
            h.assertTrue(lost(mob) >= 22 * Night.times(p) - 1, "the star falls on its head: " + lost(mob));
            near(h, Misfortune.amount(mob), 0, "and what had to happen has happened");
            h.succeed();
        });
    }

    private static void unknown(GameTestHelper h) {
        ServerPlayer p = ends(h, player(h, 2));
        Mob mob = mob(h, 1.5, 7.5), beside = mob(h, 4.5, 7.5);
        look(p, 0, 0);
        has(mob, 1);
        done(h, p, "let_it_happen");
        h.runAfterDelay(MisfortuneFx.STAR_STRIKES + 3, () -> {
            h.assertTrue(lost(mob) >= 39, "it is struck: " + lost(mob));
            h.assertTrue(!Provoked.within(mob, p, 200) && mob.getTarget() != p && mob.getLastHurtByMob() != p, "and does not know by whom");
            h.assertTrue(Moods.isInHorror(beside), "everybody near it is in Horror");
            h.succeed();
        });
    }

    // ---------- Ill-Fated Ground ----------

    private static void ground(GameTestHelper h) {
        ServerPlayer p = ends(h, player(h, 2)), foe = someone(h, 4.5, 8.5);
        Mob mob = mob(h, 1.5, 7.5);
        BlockPos rung = new BlockPos(7, 1, 8);
        h.setBlock(rung.east(), Blocks.STONE);
        h.setBlock(rung, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST));
        Mob climbs = mob(h, 7.5, 8.5);
        look(p, 0, 20);
        done(h, p, "ill_fated_ground");
        h.assertTrue(IllFated.isOn(mob) && IllFated.isOn(foe) && !IllFated.isOn(p), "it means your enemies ill, not you");
        boolean[] came = {false};
        h.onEachTick(() -> came[0] |= Misfortune.amount(mob) > .9);
        Arrow arrow = new Arrow(EntityTypes.ARROW, h.getLevel());
        arrow.setOwner(foe);
        arrow.setPos(foe.getEyePosition());
        arrow.setDeltaMovement(0, 0, -1);
        h.getLevel().addFreshEntity(arrow);
        h.assertTrue(Math.abs(arrow.getDeltaMovement().normalize().x) > .2, "an arrow flies wide: " + arrow.getDeltaMovement());
        foe.setItemInHand(InteractionHand.MAIN_HAND, PotionContents.createItemStack(Items.POTION, Potions.SWIFTNESS));
        foe.startUsingItem(InteractionHand.MAIN_HAND);
        foe.addEffect(new MobEffectInstance(MobEffects.SPEED, 400));
        h.runAfterDelay(8, () -> {
            h.assertTrue(foe.hasEffect(MobEffects.SPEED) && foe.getEffect(MobEffects.SPEED).getDuration() <= 200, "a potion lasts half as long");
            h.assertTrue(h.getBlockState(rung).isAir(), "the ladder gives way");
        });
        h.runAfterDelay(45, () -> {
            h.assertTrue(came[0], "and everybody gets Misfortune");
            IllFated.ends(p);
            h.assertTrue(!IllFated.isOn(mob), "until it ends");
        });
        h.runAfterDelay(290, () -> {
            h.assertTrue(h.getBlockState(rung).is(Blocks.LADDER), "the ladder is back");
            h.succeed();
        });
    }

    private static void food(GameTestHelper h) {
        ServerPlayer p = ends(h, player(h, 2)), foe = someone(h, 1.5, 7.5);
        ticks(h, foe);
        IllFated.opens(p, h.getLevel(), at(h, 1.5, 7.5), 6, 600);
        foe.getFoodData().setFoodLevel(10);
        foe.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD, 1));
        foe.startUsingItem(InteractionHand.MAIN_HAND);
        h.runAfterDelay(50, () -> {
            h.assertTrue(foe.getMainHandItem().isEmpty(), "it has been eaten");
            h.assertTrue(foe.getFoodData().getFoodLevel() <= 10, "and did not fill: " + foe.getFoodData().getFoodLevel());
            h.succeed();
        });
    }

    private static void follows(GameTestHelper h) {
        ServerPlayer p = ends(h, player(h, 1));
        Mob mob = mob(h, EntityTypes.VINDICATOR, 9.5, 15.5, 1000);
        has(mob, 10);
        IllFated.opens(p, h.getLevel(), at(h, 1.5, 4.5), 24, 600);
        h.runAfterDelay(50, () -> {
            h.assertTrue(IllFated.where(p) != null && IllFated.where(p).distanceTo(mob.position()) < 5, "it lies where the most Misfortune is: " + h.relativeVec(IllFated.where(p)));
            h.succeed();
        });
    }

    // ---------- Black Charge ----------

    private static void charge(GameTestHelper h) {
        ServerPlayer p = ends(h, player(h, 1));
        Mob mob = mob(h, 1.5, 8.5), beside = mob(h, 7.5, 8.5);
        has(mob, 1);
        done(h, p, "black_charge");
        h.runAfterDelay(MisfortuneFx.CHARGES + MisfortuneFx.chargeTicks(BlackCharge.FAR) + 5, () -> {
            h.assertTrue(lost(mob) >= 74, "it is ridden down: " + lost(mob));
            near(h, Misfortune.amount(mob), 0, "and its mishap came at once");
            near(h, lost(beside), 0, "not whoever stands beside the lane");
            h.assertTrue(!mob.isAlive() || Math.abs(mob.position().x - at(h, 1.5, 0).x) > .5, "thrown aside");
            h.assertTrue(p.position().distanceTo(at(h, 1.5, 1.5)) > 22, "through the wall and out on the other side: " + h.relativeVec(p.position()));
            h.assertTrue(!BlackCharge.isRiding(p) && lost(p) == 0, "and nothing hurt you");
            h.succeed();
        });
    }

    private static void threeCharges(GameTestHelper h) {
        ServerPlayer p = ends(h, player(h, 0));
        done(h, p, "black_charge");
        h.assertTrue(cast(p, "black_charge") == AbilityWheel.Result.REFUSED, "one after the other");
        for (int i = 1; i <= 3; i++) {
            int now = i;
            h.runAfterDelay(30 * i, () -> {
                look(p, 180 * now, 0);
                h.assertTrue(cast(p, "black_charge") == (now < 3 ? AbilityWheel.Result.FREE : AbilityWheel.Result.DONE), "charge " + (now + 1));
            });
        }
        h.runAfterDelay(120, () -> {
            h.assertTrue(p.isAlive() && !BlackCharge.isRiding(p), "all three ended");
            h.succeed();
        });
    }

    // ---------- Your Misfortune Is Me ----------

    private static void isMe(GameTestHelper h) {
        ServerPlayer p = ends(h, player(h, 1));
        Mob mob = mob(h, 1.5, 7.5);
        done(h, p, "your_misfortune_is_me");
        h.runAfterDelay(MisfortuneFx.ARE_GONE + 3, () -> {
            h.assertTrue(MisfortuneIsMe.is(p) && Phase.isPhased(p), "you are gone");
            Misfortune.befall(mob, Misfortune.Mishap.STUMBLE);
            Misfortune.befall(mob, Misfortune.Mishap.STUMBLE);
            h.runAfterDelay(MisfortuneFx.STEPS_OUT_HITS + 3, () -> {
                near(h, lost(mob), 60 * Night.times(p), "you step out beside it, once");
                h.assertTrue(Phase.isPhased(p), "and are gone again");
                h.assertTrue(cast(p, "your_misfortune_is_me") == AbilityWheel.Result.FREE && !Phase.isPhased(p) && !MisfortuneIsMe.is(p), "the key brings you back");
                h.succeed();
            });
        });
    }

    // ---------- A Nation's Misfortune ----------

    private static void comes(GameTestHelper h, ServerPlayer p, MisfortuneFx.Disaster... what) { Nation.begins(p, h.getLevel(), at(h, 1.5, 7.5), 16, 1200, List.of(what)); }

    private static void nation(GameTestHelper h) {
        ServerPlayer p = ends(h, player(h, 1)), foe = someone(h, 6.5, 7.5);
        Mob golem = mob(h, EntityTypes.IRON_GOLEM, 1.5, 7.5, 100), trader = mob(h, EntityTypes.WANDERING_TRADER, 4.5, 4.5, 20), villager = mob(h, EntityTypes.VILLAGER, -2.5, 4.5, 20);
        h.assertTrue(Nation.of(h.getLevel(), p.blockPosition(), 2).size() == 2 && Nation.of(h.getLevel(), p.blockPosition(), 1).size() == 1, "every place has its disaster");
        comes(h, p);
        h.runAfterDelay(3, () -> {
            h.assertTrue(golem.getHealth() <= 50, "golems rust: " + golem.getHealth());
            h.assertTrue(Misfortune.amount(golem) >= 5, "everybody has Misfortune: " + Misfortune.amount(golem));
            h.assertTrue(Misfortune.amount(villager) <= 2, "villagers only live here: " + Misfortune.amount(villager));                // (1 comes from the rest that your presence lays on it)
            h.assertTrue(Nation.refusesTrade(foe, villager) && !Nation.refusesTrade(p, villager), "nobody trades except with you");
        });
        h.runAfterDelay(30, () -> {
            h.assertTrue(trader.isRemoved(), "the trader has left");
            Nation.ends(p);
            h.assertTrue(!Nation.refusesTrade(foe, villager), "then it is over");
            h.succeed();
        });
    }

    private static void flood(GameTestHelper h) {
        ServerPlayer p = ends(h, player(h, 1));
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 7.5, 1000), high = mob(h, EntityTypes.VINDICATOR, 6.5, 7.5, 1000);
        for (int y = 1; y <= 4; y++) h.setBlock(new BlockPos(6, y, 7), Blocks.STONE);
        high.setPos(h.absoluteVec(new Vec3(6.5, 5, 7.5)));
        high.setNoGravity(true);
        comes(h, p, MisfortuneFx.Disaster.FLOOD);
        double[] most = {0};
        h.onEachTick(() -> most[0] = Math.max(most[0], Tide.points(mob)));
        h.runAfterDelay(Nation.WAITS + 65, () -> {
            h.assertTrue(most[0] > 1.5, "the water comes in: " + most[0]);
            near(h, Tide.points(high), 0, "whoever is higher up is safe");
            h.succeed();
        });
    }

    private static void quake(GameTestHelper h) {
        ServerPlayer p = ends(h, player(h, 1));
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 7.5, 1000);
        BlockPos floor = new BlockPos(1, 0, 7);
        comes(h, p, MisfortuneFx.Disaster.QUAKE);
        double[] low = {9};
        boolean[] held = {false};                                                                                         // (a mishap that crushes it holds it where it is)
        h.onEachTick(() -> {
            low[0] = Math.min(low[0], mob.getY() - at(h, 0, 0).y);
            held[0] |= net.lukario.circleofinevitability.root.Root.has(mob, net.lukario.circleofinevitability.root.RootRestriction.MOVE);
        });
        h.runAfterDelay(Nation.WAITS + MisfortuneFx.QUAKE_OPEN + 8, () -> {
            h.assertTrue(lost(mob) >= 20, "it is struck: " + lost(mob));
            h.assertTrue(h.getBlockState(floor).isAir(), "the ground is open: " + h.getBlockState(floor));
            Nation.ends(p);
        });
        h.runAfterDelay(Nation.WAITS + Nation.QUAKE_STAYS + 90, () -> {
            h.assertTrue(low[0] < -.5 || held[0], "it fell in: " + low[0]);
            h.assertTrue(h.getBlockState(floor).is(Blocks.STONE), "then it closes: " + h.getBlockState(floor));
            h.succeed();
        });
    }

    private static void drought(GameTestHelper h) {
        ServerPlayer p = ends(h, player(h, 1)), foe = someone(h, 6.5, 7.5);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 7.5, 1000), beside = mob(h, EntityTypes.VINDICATOR, 3.5, 7.5, 1000);
        comes(h, p, MisfortuneFx.Disaster.DROUGHT);
        ItemStack potion = PotionContents.createItemStack(Items.POTION, Potions.SWIFTNESS);
        h.assertTrue(!Nation.isDry(foe, potion), "not at once");
        h.runAfterDelay(Nation.WAITS - 5, () -> mob.igniteForSeconds(2));
        h.runAfterDelay(Nation.WAITS + 25, () -> {
            h.assertTrue(NoHeal.isApplied(mob) && !NoHeal.isApplied(p), "nothing heals");
            h.assertTrue(Nation.isDry(foe, potion) && !Nation.isDry(foe, new ItemStack(Items.BREAD)) && !Nation.isDry(p, potion), "nothing can be drunk");
            h.assertTrue(beside.isOnFire(), "and fire spreads");
            h.succeed();
        });
    }

    private static void winter(GameTestHelper h) {
        ServerPlayer p = ends(h, player(h, 1));
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 7.5, 1000), walks = mob(h, EntityTypes.VINDICATOR, 6.5, 7.5, 1000);
        comes(h, p, MisfortuneFx.Disaster.LONG_WINTER);
        boolean[] froze = {false, false};
        h.onEachTick(() -> {
            froze[0] |= Freeze.isFrozen(mob);
            froze[1] |= Freeze.isFrozen(walks);
            if (h.getTick() % 10 == 0) walks.setPos(at(h, 6.5, h.getTick() % 40 / 10 + 5.5));
        });
        h.runAfterDelay(Nation.WAITS + 300, () -> {
            h.assertTrue(froze[0], "whoever stands still freezes");
            h.assertTrue(!froze[1], "whoever walks does not");
            h.succeed();
        });
    }

    private static void storm(GameTestHelper h) {
        ServerPlayer p = ends(h, player(h, 1));
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 7.5, 1000);
        comes(h, p, MisfortuneFx.Disaster.STORM);
        float[] before = {0};
        h.runAfterDelay(Nation.WAITS - 2, () -> {
            has(mob, 60);
            before[0] = lost(mob);
        });
        h.runAfterDelay(Nation.WAITS + 4, () -> {
            h.assertTrue(lost(mob) - before[0] >= 30, "lightning finds whoever has the most: " + (lost(mob) - before[0]));
            h.succeed();
        });
    }

    // ---------- Catastrophe ----------

    private static void addsUp(GameTestHelper h) {
        ServerPlayer p = ends(h, player(h, 0));
        Mob one = mob(h, 1.5, 7.5), two = mob(h, 5.5, 7.5);
        h.assertTrue(cast(p, "catastrophe") == AbilityWheel.Result.REFUSED, "nobody has any");
        has(one, 50);
        has(two, 40);
        h.assertTrue(AddedUp.adds(p, h.getLevel(), 20) == MisfortuneFx.Catastrophe.THE_QUAKE, "90 is enough for the Quake");
        near(h, Misfortune.amount(one) + Misfortune.amount(two), 0, "it is taken from them");
        h.runAfterDelay(MisfortuneFx.ADDED_UP + MisfortuneFx.MAW_SHUTS + 5, () -> {
            near(h, lost(one), 80, "the ground swallows them");
            near(h, lost(two), 80, "all of them");
            h.assertTrue(Burial.isBuried(one) && Burial.isBuried(two), "up to the neck");
        });
        h.runAfterDelay(MisfortuneFx.ADDED_UP + MisfortuneFx.MAW_SHUTS + AddedUp.BURIED + 15, () -> {
            h.assertTrue(!Burial.isBuried(one), "for 4 seconds");
            h.succeed();
        });
    }

    private static void greatStorm(GameTestHelper h) {
        ServerPlayer p = ends(h, player(h, 0));
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 7.5, 1000), lucky = mob(h, EntityTypes.VINDICATOR, 5.5, 7.5, 1000);
        has(mob, 5);
        h.assertTrue(AddedUp.adds(p, h.getLevel(), 20) == MisfortuneFx.Catastrophe.THE_STORM, "5 is enough for the Storm");
        h.runAfterDelay(MisfortuneFx.ADDED_UP + 205, () -> {
            near(h, lost(mob), 125, "five times 25");
            near(h, lost(lucky), 0, "only those it was taken from");
            h.succeed();
        });
    }

    private static void greatFlood(GameTestHelper h) {
        ServerPlayer p = ends(h, player(h, 0));
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 7.5, 1000);
        AddedUp.ALL.get(MisfortuneFx.Catastrophe.THE_FLOOD).comes(p, h.getLevel(), List.of());
        double[] most = {0};
        h.onEachTick(() -> most[0] = Math.max(most[0], Tide.points(mob)));
        h.runAfterDelay(40, () -> near(h, lost(mob), 0, "it takes its time"));
        h.runAfterDelay(90, () -> {
            near(h, lost(mob), 120, "then the water is there");
            h.assertTrue(most[0] >= 2.9, "and it stands in it: " + most[0]);
            h.succeed();
        });
    }

    private static void moon(GameTestHelper h) {
        ServerPlayer p = ends(h, player(h, 0));
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 7.5, 1000);
        BlockPos floor = new BlockPos(3, 0, 7);
        look(p, 0, 15);
        AddedUp.ALL.get(MisfortuneFx.Catastrophe.THE_FALLING_MOON).comes(p, h.getLevel(), List.of());
        h.runAfterDelay(MisfortuneFx.MOON_STRIKES + 8, () -> {
            near(h, lost(mob), 250, "the moon comes down");
            h.assertTrue(h.getBlockState(floor).isAir(), "and leaves a crater");
        });
        h.runAfterDelay(MisfortuneFx.MOON_STRIKES + AddedUp.MOON_STAYS + 60, () -> {
            h.assertTrue(h.getBlockState(floor).is(Blocks.STONE), "for half a minute");
            h.succeed();
        });
    }

    // ---------- creatures ----------

    private static void mobs(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        SoulCore.setPathway(p, "none");
        p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        p.setHealth(1000);
        Mob mob = mob(h, EntityTypes.HUSK, 1.5, 7.5, 1000);
        mob.setNoAi(true);
        BeyonderMobs.make(mob, DarknessPathway.PATHWAY, 1);
        mob.setTarget(p);
        h.addCleanup(ok -> {
            IllFated.ends(mob);
            Curse.forget(mob);
        });
        int cast = 0;
        for (var one : MobAbilities.of(DarknessPathway.PATHWAY)) if (one.key() == 6) {
            cast++;
            h.assertTrue(one.cast().run(mob, p, h.getLevel()), one.name() + " goes off");
        }
        h.assertTrue(cast == 4, "it has " + cast);
        h.assertTrue(Curse.hasStar(p) && Misfortune.amount(p) > 0 && IllFated.isOn(p), "a star over you, and the wrong ground");
        h.runAfterDelay(30, () -> {
            h.assertTrue(lost(p) > 70, "the star fell, and it rode over you: " + lost(p));
            h.succeed();
        });
    }
}
