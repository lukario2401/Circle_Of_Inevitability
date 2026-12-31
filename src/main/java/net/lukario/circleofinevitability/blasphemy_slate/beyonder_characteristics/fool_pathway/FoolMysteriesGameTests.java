package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.Config;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Friends;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Rewind;
import net.lukario.circleofinevitability.combat.Unbroken;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.Form;
import net.lukario.circleofinevitability.status.GiantForm;
import net.lukario.circleofinevitability.status.LentForm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolKeysGameTests.*;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolShapesGameTests.strikes;

/** Key 6, Miracles and Mysteries, and the Mythical Form of another Pathway. */
public final class FoolMysteriesGameTests {

    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);

    static {
        test("wrong", FoolMysteriesGameTests::wrong);
        test("wrong_person", FoolMysteriesGameTests::wrongPerson);
        test("haunted", FoolMysteriesGameTests::haunted);
        test("worms", FoolMysteriesGameTests::worms);
        test("worms_arms", FoolMysteriesGameTests::wormsArms);
        test("worms_puppet", FoolMysteriesGameTests::wormsPuppet);
        test("worms_stand", FoolMysteriesGameTests::wormsStand);
        test("unseen", FoolMysteriesGameTests::unseen);
        test("unseen_place", FoolMysteriesGameTests::unseenPlace);
        test("wishes_hold", FoolMysteriesGameTests::wishesHold);
        test("bread", FoolMysteriesGameTests::bread);
        test("on_the_spot", FoolMysteriesGameTests::onTheSpot);
        test("animal", FoolMysteriesGameTests::animal);
        test("come_back", FoolMysteriesGameTests::comeBack);
        test("every_want", FoolMysteriesGameTests::everyWant);
        test("last_wish", FoolMysteriesGameTests::lastWish);
        test("player_wishes", FoolMysteriesGameTests::playerWishes);
        test("puppet_grants", FoolMysteriesGameTests::puppetGrants);
        test("well", FoolMysteriesGameTests::well);
        test("unsaid", FoolMysteriesGameTests::unsaid);
        test("unbroken", FoolMysteriesGameTests::unbroken);
        test("smaller", FoolMysteriesGameTests::smaller);
        test("no_gods", FoolMysteriesGameTests::noGods);
        test("more", FoolMysteriesGameTests::more);
        test("city", FoolMysteriesGameTests::city);
        test("miracles", FoolMysteriesGameTests::miracles);
        test("miracle_picked", FoolMysteriesGameTests::miraclePicked);
        test("curtain", FoolMysteriesGameTests::curtain);
        test("kingdom", FoolMysteriesGameTests::kingdom);
        test("kingdom_doors", FoolMysteriesGameTests::kingdomDoors);
        test("mob", FoolMysteriesGameTests::mobCasts);
        test("lent_forms", FoolMysteriesGameTests::lentForms);
        test("form_for_wishes", FoolMysteriesGameTests::formForWishes);
    }

    private static void test(String name, Consumer<GameTestHelper> what) {
        FUNCTIONS.register("fool_pathway_mysteries_" + name, () -> h -> {
            SomethingIsWrong.reach = SomethingIsWrong.village = 12;
            TheCurtain.wide = 20;
            Kingdom.reach = MakeAWish.unbroken = MakeAWish.small = MakeAWish.noGods = 14;
            what.accept(h);
        });
    }

    private FoolMysteriesGameTests() {}

    // ---------- Something Is Wrong ----------

    private static void wrong(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        Mob mob = mob(h, 1.5, 6.5);
        h.setBlock(new BlockPos(5, 1, 5), Blocks.OAK_DOOR);
        h.setBlock(new BlockPos(5, 2, 5), Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        done(h, p, "something_is_wrong");
        h.addCleanup(ok -> SomethingIsWrong.endsAll(p));
        boolean[] open = {false};
        h.onEachTick(() -> open[0] |= h.getBlockState(new BlockPos(5, 1, 5)).getValue(DoorBlock.OPEN));
        h.runAfterDelay(90, () -> h.assertTrue(FiveEyes.of(mob) >= 1, "it closes an eye"));
        h.runAfterDelay(405 + 90, () -> {
            h.assertTrue(open[0], "the door was shut before");
            h.assertTrue(!SomethingIsWrong.has(p), "and then nothing is wrong any more");
            h.succeed();
        });
    }

    private static void wrongPerson(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob mob = mob(h, 1.5, 3.5), beside = mob(h, 3.5, 3.5);
        h.assertTrue(!SomethingIsWrong.wrongPerson(mob, p, 1), "nothing is wrong yet");
        done(h, p, "something_is_wrong");
        h.addCleanup(ok -> SomethingIsWrong.endsAll(p));
        int wrong = 0;
        for (int i = 0; i < 400; i++) {
            beside.invulnerableTime = 0;
            if (SomethingIsWrong.wrongPerson(mob, p, .1f)) wrong++;
        }
        h.assertTrue(wrong > 60 && wrong < 140, "one in four: " + wrong);
        h.assertTrue(lost(beside) > 1, "and somebody else gets it: " + lost(beside));
        h.succeed();
    }

    private static void haunted(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        done(h, p, "something_is_wrong");
        h.addCleanup(ok -> SomethingIsWrong.endsAll(p));
        SomethingIsWrong.forget(p);
        h.assertTrue(SomethingIsWrong.has(p), "a haunted house stays haunted");
        SomethingIsWrong.endsAll(p);
        h.assertTrue(!SomethingIsWrong.has(p), "until it is over");
        h.succeed();
    }

    // ---------- Let Them Out ----------

    private static void worms(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        p.setHealth(20);
        Mob front = mob(h, 1.5, 6.5), behind = mob(h, 1.5, -2.5);
        done(h, p, "let_them_out");
        h.runAfterDelay(30, () -> {
            near(h, lost(front), 36, "they bite");
            near(h, lost(behind), 0, "only in front of you");
            h.assertTrue(p.getHealth() >= 31.5, "a third of it heals you: " + p.getHealth());
            h.assertTrue(FiveEyes.of(front) == 1, "and it closes an eye");
            h.succeed();
        });
    }

    private static void wormsArms(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob front = mob(h, 1.5, 9.5), behind = mob(h, 1.5, -5.5);
        done(h, p, "let_them_out");
        boolean[] held = {false};
        h.onEachTick(() -> held[0] |= Root.isRooted(front));
        h.runAfterDelay(50, () -> {
            h.assertTrue(lost(front) > 60 && lost(behind) > 60, "on all sides: " + lost(front) + ", " + lost(behind));
            h.assertTrue(front.distanceTo(p) < 5.5, "dragged to you: " + front.distanceTo(p));
            h.assertTrue(held[0], "and held");
            h.succeed();
        });
    }

    private static void wormsPuppet(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob weak = mob(h, EntityTypes.HUSK, 1.5, 5.5, 30);
        done(h, p, "let_them_out");
        h.succeedWhen(() -> h.assertTrue(weak.isAlive() && Puppets.isOf(weak, p), "it gets up as your puppet"));
    }

    private static void wormsStand(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        done(h, p, "let_them_out");
        h.runAfterDelay(5, () -> {
            look(p, 0, 12);
            h.assertTrue(LetThemOut.standsUp(p), "you are in every one of them");
            h.assertTrue(cast(p, "let_them_out") == AbilityWheel.Result.FREE, "it costs nothing");
        });
        h.succeedWhen(() -> h.assertTrue(p.position().distanceTo(at(h, 1.5, 1.5)) > 4 && !LetThemOut.standsUp(p), "you stand up over there"));
    }

    // ---------- Go Unseen ----------

    private static void unseen(GameTestHelper h) {
        ServerPlayer p = player(h, 4), other = someone(h, 6.5, 6.5);
        Mob mob = mob(h, 1.5, 6.5);
        mob.setTarget(p);
        done(h, p, "go_unseen");
        h.assertTrue(GoUnseen.is(p) && mob.getTarget() == null, "it looks past you");
        h.assertTrue(Information.blocked(p), "nobody can tell your Sequence");
        h.assertTrue(!GoUnseen.whispers(p, net.minecraft.network.chat.Component.literal("hello")), "they still hear you");
        h.runAfterDelay(5, () -> {
            strikes(p, mob, 5);
            h.assertTrue(!GoUnseen.is(p), "your first blow ends it");
            net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore.setSequence(p, 1);
            done(h, p, "go_unseen");
            h.assertTrue(GoUnseen.whispers(p, net.minecraft.network.chat.Component.literal("hello")), "from Sequence 1 on nobody hears you either");
            for (int i = 0; i < 3; i++) {
                h.assertTrue(GoUnseen.is(p), "three blows");
                p.tickCount++;
                GoUnseen.struck(p);
            }
            h.assertTrue(!GoUnseen.is(p) && other.isAlive(), "and then it is over");
            h.succeed();
        });
    }

    private static void unseenPlace(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        look(p, 0, 80);
        done(h, p, "go_unseen");
        h.assertTrue(!GoUnseen.is(p) && net.lukario.circleofinevitability.combat.Seclusion.isOpen(p, GoUnseen.HIDDEN), "it is the place that is hidden");
        h.addCleanup(ok -> {
            net.lukario.circleofinevitability.combat.Dome.close(p, GoUnseen.HIDDEN);
            net.lukario.circleofinevitability.combat.Seclusion.close(p, GoUnseen.HIDDEN);
        });
        h.succeed();
    }

    // ---------- Grant a Wish ----------

    private static void wishesHold(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Wishes.earns(p, 50);
        h.assertTrue(Wishes.of(p) == 9, "nine: " + Wishes.of(p));
        h.assertTrue(Wishes.pays(p, 4) && Wishes.of(p) == 5 && !Wishes.pays(p, 6), "spent they are gone");
        ServerPlayer young = someone(h, 4.5, 4.5);
        Wishes.earns(young, 3);
        h.assertTrue(Wishes.of(young) == 0, "nobody else earns any");
        h.succeed();
    }

    private static Villager villager(GameTestHelper h) { return (Villager) mob(h, EntityTypes.VILLAGER, 1.5, 4.5, 20); }

    private static void bread(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Wishes.set(p, 0);
        Villager one = villager(h);
        h.assertTrue(GrantAWish.wishes(one, p.level(), "bread") != null, "it wants bread");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD, 2));
        h.assertTrue(!GrantAWish.gives(p, one, InteractionHand.MAIN_HAND), "you have not read it");
        h.assertTrue(cast(p, "grant_a_wish") == AbilityWheel.Result.FREE, "reading costs nothing");
        h.assertTrue(GrantAWish.gives(p, one, InteractionHand.MAIN_HAND) && p.getMainHandItem().getCount() == 1, "it takes the bread");
        h.assertTrue(Wishes.of(p) == 1, "that is a Wish: " + Wishes.of(p));
        h.assertTrue(GrantAWish.of(one) == null && GrantAWish.wishes(one, p.level(), "bread") == null, "the same wish only once in three days");
        h.succeed();
    }

    private static void onTheSpot(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Wishes.set(p, 0);
        Villager one = villager(h);
        GrantAWish.wishes(one, p.level(), "bed");
        cast(p, "grant_a_wish");
        h.assertTrue(cast(p, "grant_a_wish") == AbilityWheel.Result.REFUSED, "without a Wish of your own nothing happens");
        Wishes.set(p, 3);
        done(h, p, "grant_a_wish");
        h.assertTrue(Wishes.of(p) == 3, "one spent, one earned: " + Wishes.of(p));
        h.assertTrue(BlockPos.betweenClosedStream(one.blockPosition().offset(-5, -1, -5), one.blockPosition().offset(5, 2, 5)).anyMatch(pos -> p.level().getBlockState(pos).getBlock() instanceof net.minecraft.world.level.block.BedBlock), "and there is a bed");
        h.succeed();
    }

    private static void animal(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Wishes.set(p, 0);
        Animal cow = (Animal) mob(h, EntityTypes.COW, 1.5, 4.5, 10), other = (Animal) mob(h, EntityTypes.COW, 3.5, 4.5, 10);
        h.assertTrue(GrantAWish.wishes(cow, p.level(), "young") != null, "it wants young");
        cast(p, "grant_a_wish");
        cow.spawnChildFromBreeding(p.level(), other);
        h.succeedWhen(() -> h.assertTrue(Wishes.of(p) == 1, "it has some now, and you have a Wish"));
    }

    private static void comeBack(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Wishes.set(p, 1);
        Villager one = villager(h);
        mob(h, EntityTypes.ZOMBIE_VILLAGER, 6.5, 8.5, 20);
        h.assertTrue(GrantAWish.wishes(one, p.level(), "come_back") != null, "somebody is lost");
        cast(p, "grant_a_wish");
        done(h, p, "grant_a_wish");
        h.assertTrue(Wishes.of(p) == 2, "one spent, two earned: " + Wishes.of(p));
        var here = one.getBoundingBox().inflate(12);
        h.assertTrue(p.level().getEntitiesOfClass(ZombieVillager.class, here, LivingEntity::isAlive).isEmpty() && p.level().getEntitiesOfClass(Villager.class, here).size() == 2, "and they are back");
        for (Villager back : p.level().getEntitiesOfClass(Villager.class, here)) h.addCleanup(ok -> back.discard());
        h.succeed();
    }

    /** Whatever they wish for can come true by itself. */
    private static void everyWant(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        ServerLevel sl = p.level();
        Villager one = villager(h);
        Mob trader = mob(h, EntityTypes.WANDERING_TRADER, 4.5, 6.5, 20), sheep = mob(h, EntityTypes.SHEEP, -2.5, 6.5, 10);
        Mob wolf = mob(h, EntityTypes.WOLF, -4.5, 9.5, 10);
        sheep.setHealth(3);
        for (var pair : List.of(java.util.Map.entry("bread", (LivingEntity) one), java.util.Map.entry("emerald", (LivingEntity) one), java.util.Map.entry("lamp", (LivingEntity) one), java.util.Map.entry("wolf_gone", (LivingEntity) sheep), java.util.Map.entry("food", (LivingEntity) sheep), java.util.Map.entry("sell_last", (LivingEntity) trader))) {
            GrantAWish.Wisher wisher = GrantAWish.wishes(pair.getValue(), sl, pair.getKey());
            h.assertTrue(wisher != null, pair.getKey() + " arises");
            wisher.want.comes().true_(p, pair.getValue(), sl, wisher);
            GrantAWish.fulfilled(p, pair.getValue(), sl, wisher);
        }
        h.assertTrue(sheep.getHealth() == sheep.getMaxHealth() && trader.isRemoved(), "fed, and gone home");
        h.assertTrue(one.getInventory().hasAnyMatching(stack -> stack.is(Items.BREAD)), "bread");
        h.assertTrue(!net.lukario.circleofinevitability.combat.LightsOut.near(sl, one.position(), 6, 1).isEmpty(), "a lamp");
        h.assertTrue(wolf.isAlive(), "nobody was hurt");
        h.succeed();
    }

    private static void lastWish(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Wishes.set(p, 0);
        Villager one = villager(h);
        Mob killer = mob(h, 1.5, 8.5);
        strikes(killer, one, 17);
        h.assertTrue(GrantAWish.of(one) != null && GrantAWish.of(one).want.id().equals("last_quick"), "it wishes it were over");
        one.invulnerableTime = 0;
        strikes(killer, one, 100);
        h.assertTrue(!one.isAlive() && GrantAWish.of(killer) != null && GrantAWish.of(killer).want.id().equals("last_revenge"), "and then for revenge");
        cast(p, "grant_a_wish");
        killer.setHealth(1);
        strikes(p, killer, 50);
        h.assertTrue(!killer.isAlive() && Wishes.of(p) == 1, "you have taken it: " + Wishes.of(p));
        h.succeed();
    }

    private static void playerWishes(GameTestHelper h) {
        ServerPlayer p = player(h, 2), one = someone(h, 1.5, 5.5);
        Wishes.set(p, 1);
        one.setHealth(10);
        h.assertTrue(cast(p, "grant_a_wish") == AbilityWheel.Result.FREE, "asking costs nothing");
        h.assertTrue(GrantAWish.own(p, one, "well") != null, "they wish they were well");
        done(h, p, "grant_a_wish");
        h.assertTrue(one.getHealth() == one.getMaxHealth() && Wishes.of(p) == 1, "and they are: " + one.getHealth() + ", " + Wishes.of(p));
        h.assertTrue(GrantAWish.own(p, one, "eat") == null, "not again so soon");
        ServerPlayer god = someone(h, 6.5, 5.5);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore.setPathway(god, FoolPathway.PATHWAY);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore.setSequence(god, 0);
        ServerPlayer far = someone(h, -5.5, 5.5);
        GrantAWish.prays(far, "Fool, I wish I were well again");
        h.assertTrue(GrantAWish.of(far) != null && GrantAWish.of(far).words.equals(GrantAWish.OWN.get("well").words()), "a prayer is heard");
        h.succeed();
    }

    private static void puppetGrants(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Wishes.set(p, 0);
        Mob puppet = mob(h, EntityTypes.HUSK, 3.5, 6.5, 100);
        Puppets.takes(p, puppet);
        GrantAWish.wishes(villager(h), p.level(), "bread");
        h.succeedWhen(() -> h.assertTrue(Wishes.of(p) == 1, "it has fulfilled it for you"));
    }

    // ---------- Make a Wish ----------

    private static void well(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        p.setHealth(10);
        Wishes.set(p, 0);
        h.assertTrue(cast(p, "make_a_wish") == AbilityWheel.Result.REFUSED, "without a Wish it is only a sentence");
        Wishes.set(p, 9);
        int price = MakeAWish.price(p, MysteriesFx.Wish.WELL);
        done(h, p, "make_a_wish");
        h.succeedWhen(() -> h.assertTrue(p.getHealth() == p.getMaxHealth() && Wishes.of(p) == 9 - price, "you are well: " + p.getHealth() + ", " + Wishes.of(p)));
    }

    private static void unsaid(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob mob = mob(h, 1.5, 6.5);
        h.runAfterDelay(45, () -> {
            h.assertTrue(Rewind.moment(p, 1) != null, "you remember a second ago");
            Kept.choose(p, "make_a_wish", MysteriesFx.Wish.UNSAID.id);
            Wishes.set(p, 9);
            h.assertTrue(MakeAWish.said(mob, p.level()) < 0 && cast(p, "make_a_wish") == AbilityWheel.Result.REFUSED, "it has said nothing");
            net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs.make(mob, "Fool", 5);
            Casts.mobCast(mob, p.level(), net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs.castOf(mob, p.level(), p.getRandom()));
            p.setHealth(p.getMaxHealth() / 2);
            done(h, p, "make_a_wish");
            h.succeedWhen(() -> h.assertTrue(p.getHealth() > p.getMaxHealth() * .9f, "it had not been said: " + p.getHealth()));
        });
    }

    private static void unbroken(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        BlockPos blown = new BlockPos(4, 1, 6), yours = new BlockPos(5, 1, 6), knocked = new BlockPos(6, 1, 6);
        for (BlockPos pos : List.of(blown, yours, knocked)) h.setBlock(pos, Blocks.BRICKS);
        Unbroken.broke(p.level(), h.absolutePos(blown), h.getBlockState(blown), null);
        Unbroken.broke(p.level(), h.absolutePos(yours), h.getBlockState(yours), p);
        h.setBlock(blown, Blocks.AIR);
        h.setBlock(yours, Blocks.AIR);
        p.level().destroyBlock(h.absolutePos(knocked), false);
        MakeAWish.makes(p, p.level(), MysteriesFx.Wish.UNBROKEN, false, false);
        h.succeedWhen(() -> {
            h.assertTrue(h.getBlockState(blown).is(Blocks.BRICKS) && h.getBlockState(knocked).is(Blocks.BRICKS), "it stands again");
            h.assertTrue(h.getBlockState(yours).isAir(), "but not what you dug yourself");
        });
    }

    private static void smaller(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob big = mob(h, EntityTypes.RAVAGER, 1.5, 8.5, 200);
        h.assertTrue(MakeAWish.big(p, p.level()).contains(big), "it is big");
        float high = big.getBbHeight();
        MakeAWish.makes(p, p.level(), MysteriesFx.Wish.SMALLER, false, false);
        h.succeedWhen(() -> h.assertTrue(big.getBbHeight() < high * .3f && MakeAWish.strikes(big) == .25f, "a quarter as big: " + big.getBbHeight()));
    }

    private static void noGods(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        MakeAWish.makes(p, p.level(), MysteriesFx.Wish.NO_GODS, true, false);
        h.runAfterDelay(MysteriesFx.SAID + 5, () -> {
            h.assertTrue(MakeAWish.godless(p), "there are none");
            h.assertTrue(cast(p, "struck_by_a_miracle") == AbilityWheel.Result.REFUSED && cast(p, "something_is_wrong") == AbilityWheel.Result.REFUSED, "and that goes for you too");
            h.assertTrue(cast(p, "smile") != null, "small things work");
            h.succeed();
        });
    }

    private static void more(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        MakeAWish.makes(p, p.level(), MysteriesFx.Wish.MORE, false, false);
        h.addCleanup(ok -> MakeAWish.forget(p));
        h.runAfterDelay(MysteriesFx.SAID + 5, () -> {
            h.assertTrue(FoolPathway.sequenceOf(p) == 1 && MakeAWish.price(p, MysteriesFx.Wish.CITY) == MysteriesFx.Wish.CITY.price - 1, "you are more than you are");
            MakeAWish.forget(p);
            h.assertTrue(FoolPathway.sequenceOf(p) == 2, "and then you are not");
            h.succeed();
        });
    }

    private static void city(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        h.assertTrue(City.why(p, p.level(), p.position()) != null, "no room in a room");
        // open ground, high over everything else
        BlockPos middle = h.absolutePos(new BlockPos(1, 60, 1));
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-24, 0, -24), middle.offset(24, 0, 24))) p.level().setBlock(pos, Blocks.GRASS_BLOCK.defaultBlockState(), 2 | 16);
        BlockPos home = middle.offset(-13, 1, -13);
        p.level().setBlock(home, Blocks.CHEST.defaultBlockState(), 2);
        Vec3 at = Vec3.atBottomCenterOf(middle.above());
        p.setPos(at);
        p.setNoGravity(true);
        h.assertTrue(City.why(p, p.level(), at) == null, "here is room: " + City.why(p, p.level(), at));
        h.assertTrue(Config.foolCityStays, "it stays");
        City.rises(p, p.level(), at, false);
        h.runAfterDelay(MysteriesFx.CITY_STANDS + City.EACH * 9 + 20, () -> {
            int doors = 0, beds = 0, lamps = 0, clocks = 0;
            for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-24, 0, -24), middle.offset(24, 20, 24))) {
                var state = p.level().getBlockState(pos);
                if (state.is(Blocks.SPRUCE_DOOR)) doors++;
                if (state.getBlock() instanceof net.minecraft.world.level.block.BedBlock) beds++;
                if (state.is(Blocks.LANTERN)) lamps++;
                if (state.is(Blocks.POLISHED_BLACKSTONE)) clocks++;
            }
            h.assertTrue(p.level().getBlockState(home).is(Blocks.CHEST), "somebody's chest stands where it stood");
            boolean cleared = doors == 12 && beds == 12 && lamps >= 15 && clocks == 4;
            for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-24, 0, -24), middle.offset(24, 20, 24))) p.level().setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16 | 32);
            h.assertTrue(cleared, "six houses, a tower, lamps: " + doors + ", " + beds + ", " + lamps + ", " + clocks);
            h.succeed();
        });
    }

    // ---------- Struck by a Miracle ----------

    private static void miracles(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        MysteriesFx.Miracle[] all = MysteriesFx.Miracle.values();
        Mob[] mobs = new Mob[1];
        for (int i = 0; i < all.length; i++) {
            MysteriesFx.Miracle miracle = all[i];
            h.runAfterDelay(1 + i * 60, () -> {
                p.setPos(at(h, 1.5, 1.5));
                mobs[0] = mob(h, 1.5, 7.5);
                mobs[0].setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
                StruckByAMiracle.strikes(p, p.level(), mobs[0], miracle);
            });
            h.runAfterDelay(1 + i * 60 + 55, () -> {
                near(h, lost(mobs[0]), 90, miracle.title);
                if (miracle == MysteriesFx.Miracle.WEAPON) h.assertTrue(mobs[0].getMainHandItem().isEmpty(), "its weapon is gone");
                if (miracle == MysteriesFx.Miracle.PIANO) h.assertTrue(FiveEyes.of(mobs[0]) == 1, "it closes an eye");
                mobs[0].discard();
            });
        }
        h.runAfterDelay(all.length * 60 + 5, h::succeed);
    }

    private static void miraclePicked(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Wishes.set(p, 0);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 7.5, 900);
        villager(h).setPos(at(h, 5.5, 5.5));
        mob.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
        StruckByAMiracle.puts(p, MysteriesFx.Miracle.BELL, MysteriesFx.Miracle.WEAPON);
        StruckByAMiracle.second = true;
        done(h, p, "struck_by_a_miracle");
        StruckByAMiracle.second = false;
        h.succeedWhen(() -> {
            h.assertTrue(mob.getMainHandItem().isEmpty() && lost(mob) > 100, "holding the key takes the second one");
            h.assertTrue(Wishes.of(p) == 1, "and somebody will tell the story");
        });
    }

    // ---------- The Curtain ----------

    private static void curtain(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob mob = mob(h, 1.5, 6.5);
        done(h, p, "the_curtain");
        h.runAfterDelay(KingdomFx.CURTAIN_DOWN + 125, () -> {
            h.assertTrue(TheCurtain.stands(p) && TheCurtain.strikes(p, mob) == TheCurtain.MORE, "inside you do more");
            h.assertTrue(Information.blocked(p), "nobody divines anything");
            h.assertTrue(FiveEyes.of(mob) >= 1, "somebody stands behind the curtain");
            h.assertTrue(cast(p, "the_curtain") == AbilityWheel.Result.FREE, "the same key opens it");
            h.assertTrue(!TheCurtain.stands(p) && TheCurtain.strikes(p, mob) == 1, "and it is open");
            h.succeed();
        });
    }

    private static void kingdom(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob mob = mob(h, 1.5, 7.5);
        Vec3 was = mob.position(), yours = p.position();
        done(h, p, "the_curtain");
        h.addCleanup(ok -> Kingdom.forget(p));
        h.runAfterDelay(KingdomFx.KINGDOM + 20, () -> {
            Kingdom.Palace palace = Kingdom.of(p);
            h.assertTrue(palace != null && palace.has(mob) && palace.has(p) && palace.room(mob) != Kingdom.YOURS, "everybody is inside");
            h.assertTrue(mob.position().distanceTo(palace.middle(palace.room(mob))) < 7 && p.position().distanceTo(palace.middle(Kingdom.YOURS)) < 7, "each in their room: " + mob.position() + ", " + palace.middle(palace.room(mob)));
            h.assertTrue(cast(p, "the_curtain") == AbilityWheel.Result.FREE && Kingdom.of(p) == null, "the same key opens it");
            h.assertTrue(mob.position().distanceTo(was) < 3 && p.position().distanceTo(yours) < 3, "and everybody stands where they stood: " + mob.position() + ", " + was);
            h.runAfterDelay(20, () -> {
                h.assertTrue(p.level().getBlockState(BlockPos.containing(palace.middle(Kingdom.YOURS)).below()).isAir(), "nothing is left of it");
                h.succeed();
            });
        });
    }

    private static void kingdomDoors(GameTestHelper h) {
        ServerPlayer p = player(h, 0), one = someone(h, 1.5, 7.5);
        one.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
        one.setHealth(1000);
        ticks(h, one);
        done(h, p, "the_curtain");
        h.addCleanup(ok -> Kingdom.forget(p));
        h.runAfterDelay(KingdomFx.KINGDOM + 10, () -> {
            Kingdom.Palace palace = Kingdom.of(p);
            h.assertTrue(palace.has(one) && palace.room(one) != Kingdom.YOURS, "they are in a room");
            long right = java.util.Arrays.stream(palace.doors[palace.room(one)]).filter(door -> door == KingdomFx.Door.RIGHT).count();
            h.assertTrue(right == 1, "one door is right: " + right);
            float before = one.getHealth();
            BlockPos wall = BlockPos.containing(palace.door(palace.room(one), 1).add(0, 1, 1));
            h.assertTrue(Kingdom.forces(one, wall) && before - one.getHealth() > 60, "breaking a door hurts: " + (before - one.getHealth()));
            h.assertTrue(FiveEyes.of(one) >= 2, "two eyes");
            Kingdom.BEHIND.get(KingdomFx.Door.SILENT).behind().does(palace, one, 0);
            h.assertTrue(AbilityLock.isLocked(one), "the silent door");
            palace.doors[palace.room(one)][0] = KingdomFx.Door.RIGHT;
            h.runAfterDelay(KingdomFx.DOOR_OPEN + 8, () -> {
                palace.doors[palace.room(one)][2] = KingdomFx.Door.RIGHT;
                Kingdom.opens(palace, one, 2, false);
                h.succeedWhen(() -> h.assertTrue(palace.room(one) == Kingdom.YOURS && one.distanceTo(p) < 8, "the right door leads to you"));
            });
        });
    }

    // ---------- creatures ----------

    private static void mobCasts(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
        p.setHealth(1000);
        Mob mob = mob(h, 1.5, 5.5);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs.make(mob, FoolPathway.PATHWAY, 2);
        LetThemOut.out(mob, p.level());
        SomethingIsWrong.makes(mob, p.level(), mob.position());
        h.assertTrue(SomethingIsWrong.has(mob), "something is wrong here");
        StruckByAMiracle.strikes(mob, p.level(), p, MysteriesFx.Miracle.WHALE);
        TheCurtain.falls(mob, p.level());
        h.runAfterDelay(60, () -> {
            h.assertTrue(lost(p) > 70, "you should have moved: " + lost(p));
            h.assertTrue(TheCurtain.stands(mob), "and now nobody gets out");
            mob.discard();
            h.runAfterDelay(30, () -> {
                h.assertTrue(!TheCurtain.stands(mob), "it falls with whoever has drawn it");
                SomethingIsWrong.endsAll(mob);
                h.succeed();
            });
        });
    }

    // ---------- the Mythical Form of another Pathway ----------

    private static void lentForms(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        List<String> all = LentForm.pathways();
        for (int i = 0; i < all.size(); i++) {
            String pathway = all.get(i);
            h.runAfterDelay(1 + i * 110, () -> {
                p.setPos(at(h, 1.5, 1.5));
                p.setHealth(p.getMaxHealth());
                h.assertTrue(LentForm.lend(p, pathway, 100), pathway + " lends its form");
            });
            h.runAfterDelay(1 + i * 110 + 80, () -> h.assertTrue(LentForm.of(p).equals(pathway) && (GiantForm.isGiant(p) || Form.current(p) != null), pathway + ": you wear it, " + LentForm.of(p)));
            h.runAfterDelay(1 + i * 110 + 105, () -> h.assertTrue(!LentForm.is(p) && !GiantForm.isGiant(p) && Form.current(p) == null, pathway + ": and then you do not"));
        }
        h.runAfterDelay(all.size() * 110 + 5, h::succeed);
    }

    private static void formForWishes(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Wishes.set(p, 2);
        h.assertTrue(!TakeAFace.form(p, "Door") && Wishes.of(p) == 2, "two are not enough");
        Wishes.set(p, 5);
        h.assertTrue(TakeAFace.form(p, "Door") && Wishes.of(p) == 2, "three Wishes: " + Wishes.of(p));
        h.assertTrue(!TakeAFace.form(p, "Darkness"), "one at a time");
        LentForm.end(p);
        h.succeed();
    }
}
