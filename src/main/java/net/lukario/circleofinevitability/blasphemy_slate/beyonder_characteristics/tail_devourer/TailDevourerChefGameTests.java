package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SequenceCommands;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Lure;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.BeyonderCharacteristicItem;
import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Traits;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Key 4, Chef: cuts, the kitchen, dishes for a while and for good, the knife, the glass and the plate.
 * Run: ./gradlew runGameTestServer -PonlyTests=tail_devourer_*
 */
public final class TailDevourerChefGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("tail_devourer_recipes", () -> TailDevourerChefGameTests::recipes);
        FUNCTIONS.register("tail_devourer_kitchen", () -> TailDevourerChefGameTests::kitchen);
        FUNCTIONS.register("tail_devourer_field_dish", () -> TailDevourerChefGameTests::fieldDish);
        FUNCTIONS.register("tail_devourer_dish_for_good", () -> TailDevourerChefGameTests::dishForGood);
        FUNCTIONS.register("tail_devourer_carve", () -> TailDevourerChefGameTests::carve);
        FUNCTIONS.register("tail_devourer_cocktail", () -> TailDevourerChefGameTests::cocktail);
        FUNCTIONS.register("tail_devourer_bait", () -> TailDevourerChefGameTests::bait);
    }

    private TailDevourerChefGameTests() {}

    // =========================
    // Who is in them
    // =========================

    private static ServerPlayer player(GameTestHelper h, String pathway, int sequence) {
        ServerPlayer p = TestKit.player(h).namePrefix("chef-").spawn();
        SoulCore.setPathway(p, pathway);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        p.getAbilities().instabuild = false;
        p.getInventory().clearContent();
        Traits.takeIf(p, held -> true);
        h.addCleanup(ok -> {
            Traits.takeIf(p, held -> true);
            TailDevourerHunger.addAppetite(p, -TailDevourerHunger.appetite(p));
            Kitchen.remove(p.getUUID());
            TailDevourer.clearState(p);
            SoulCore.setPathway(p, "none");
        });
        return p;
    }

    private static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, double x, double z, float health) {
        T mob = h.spawnWithNoFreeWill(type, new Vec3(x, 1, z));
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        TestKit.health(mob, health, health);
        mob.setNoGravity(true);
        h.addCleanup(ok -> mob.discard());
        return mob;
    }

    private static void carry(ServerPlayer p, Item... items) {
        for (Item item : items) p.getInventory().add(new ItemStack(item));
    }

    private static boolean carries(ServerPlayer p, Item item) {
        return p.getInventory().contains(stack -> stack.is(item));
    }

    private static int cutsNear(GameTestHelper h, LivingEntity one, String id) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, one.getBoundingBox().inflate(2), item -> Cuts.idOf(item.getItem()).equals(id)).stream().mapToInt(item -> item.getItem().getCount()).sum();
    }

    // =========================
    // The tests
    // =========================

    /** Every Pathway but this one has a dish, every dish is a dish, says what it does, and stands in the cookbook. */
    private static void recipes(GameTestHelper h) {
        Set<String> traits = new HashSet<>();
        for (String pathway : SequenceCommands.PATHWAYS) {
            if (pathway.equals(TailDevourer.PATHWAY)) continue;
            Dishes.Dish dish = Dishes.of(Dishes.beyonder(pathway));
            h.assertTrue(dish != null && dish.forGood() && dish.good().getFirst().isGood() && dish.bad() != null, "A dish for " + pathway);
            h.assertTrue(traits.add(dish.good().getFirst().id) && traits.add(dish.bad().id), "With traits of its own: " + pathway);
        }
        h.assertTrue(BeyonderDishes.all().size() == 34 && Signatures.all().size() == 10, "34 and 10");
        for (Signatures.Signature signature : Signatures.all()) {
            Dishes.Dish dish = Dishes.of(Dishes.signature(signature));
            h.assertTrue(dish != null && dish.forGood() && signature.gift != null && signature.aftertaste != null && !signature.needs.isEmpty(), "Complete: " + signature.id);
        }
        int cards = Signatures.all().size() + Tastes.all().size() + Dishes.SPICES.size() + BeyonderDishes.all().size();
        AbilityGuide book = Cookbook.guide();
        h.assertTrue(book.cards().size() == cards && book.cards().stream().map(AbilityGuide.Card::name).distinct().count() == cards, "All in the cookbook, each once");
        h.succeed();
    }

    /** Through the screens: a cut and a seasoning become a dish, a signature dish takes all it needs and leaves the bowl. */
    private static void kitchen(GameTestHelper h) {
        ServerPlayer p = player(h, TailDevourer.PATHWAY, TailDevourer.CHEF), stranger = player(h, "none", 9);
        Kitchen.Stove stove = Kitchen.put(p, h.getLevel(), p.position());
        h.assertTrue(stove.stands() && !Kitchen.mayCook(stranger, stove), "It stands, and not for everybody");
        p.getInventory().add(Cuts.ofId("spider", 2));
        carry(p, Items.HONEY_BOTTLE);
        Kitchen.open(p, stove);
        h.assertTrue(AbilityList.handleChoice(p, "tail_devourer_kitchen", List.of(0)), "The spider comes first");
        h.assertTrue(AbilityList.handleChoice(p, "tail_devourer_seasoning", List.of(2)), "With honey");
        Dishes.Dish dish = Dishes.of(Dishes.firstIn(p));
        h.assertTrue(dish != null && dish.id().equals("spider") && dish.bad() == null && dish.ticks() == Dishes.FIELD_TICKS, "No aftertaste");
        h.assertTrue(Cuts.count(p, "spider") == 1 && !carries(p, Items.HONEY_BOTTLE) && carries(p, Items.GLASS_BOTTLE), "Paid for, and the bottle is left");
        h.assertTrue(!Kitchen.cookField(p, stove, "spider", List.of("sugar")).isEmpty(), "No sugar, no dish");
        h.assertTrue(!Dishes.clash("spider", List.of("corruption", "honey")).isEmpty(), "What lasts for good keeps its bill");

        Signatures.Signature stew = Signatures.byId("twins_stew"), broth = Signatures.byId("clear_broth");
        carry(p, Items.RABBIT_STEW, Items.EGG);
        h.assertTrue(!Kitchen.cookSignature(p, stove, stew) && carries(p, Items.EGG), "Something is missing, nothing is taken");
        carry(p, Items.GOLDEN_CARROT, Items.AMETHYST_SHARD, Items.MUSHROOM_STEW);
        h.assertTrue(Kitchen.cookSignature(p, stove, stew) && !carries(p, Items.EGG) && carries(p, Items.BOWL), "Twins' Stew");
        p.getInventory().add(BeyonderCharacteristicItem.of("Sun", 5));
        h.assertTrue(!Kitchen.cookSignature(p, stove, broth), "Not with that characteristic");
        p.getInventory().add(BeyonderCharacteristicItem.of("Visionary", 9));
        h.assertTrue(Kitchen.cookSignature(p, stove, broth) && Kitchen.cookBeyonder(p, stove, "Sun") && !Kitchen.cookBeyonder(p, stove, "Sun"), "One characteristic, one dish");
        h.succeed();
    }

    /** The taste and its aftertaste for a while; a second dish takes the place of the first, until Sequence 5. */
    private static void fieldDish(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = player(h, TailDevourer.PATHWAY, TailDevourer.CHEF);
        Tastes.Taste skeleton = Tastes.byId("skeleton"), blaze = Tastes.byId("blaze"), witch = Tastes.byId("witch");
        h.assertTrue(Dishes.eat(p, sl, Dishes.field("skeleton", List.of())), "It is eaten");
        h.assertTrue(Traits.has(p, skeleton.gift()) && Traits.has(p, skeleton.aftertaste()), "With everything about it");
        h.assertTrue(Traits.of(p).getFirst().ticksLeft() > Dishes.FIELD_TICKS, "Longer for a Refined Palate");
        Dishes.eat(p, sl, Dishes.field("blaze", List.of("blaze_powder", "fire")));
        h.assertTrue(!Traits.has(p, skeleton.gift()) && Traits.strength(p, blaze.gift()) == Dishes.BLAZE_STRENGTH && Traits.has(p, Dishes.BURNING), "One at a time, half again as strong");
        SoulCore.setSequence(p, TailDevourer.DEPRIVER);
        Dishes.eat(p, sl, Dishes.field("witch", List.of("fermented_spider_eye")));
        h.assertTrue(Traits.has(p, blaze.gift()) && !Traits.has(p, witch.gift()) && Traits.has(p, witch.aftertaste()), "Two from Sequence 5, and only the bad is left of this one");
        h.assertTrue(Dishes.eatenForGood(p) == 0 && TailDevourerHunger.appetite(p) == 0, "Nothing of it stays");
        h.succeed();
    }

    /** For good, once each: 3 for other Pathways, no limit and 1 Appetite each for this one, no aftertaste from Sequence 1. */
    private static void dishForGood(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = player(h, TailDevourer.PATHWAY, TailDevourer.CHEF), other = player(h, "Sun", 5);
        List<ItemStack> dishes = List.of(Dishes.signature(Signatures.byId("heart_of_the_deep")), Dishes.beyonder("Fool"), Dishes.beyonder("Everlasting"), Dishes.field("spider", List.of("corruption")));
        float hearts = p.getMaxHealth();
        for (ItemStack dish : dishes) h.assertTrue(Dishes.eat(p, sl, dish), "Eaten: " + Dishes.of(dish).name());
        h.assertTrue(TestKit.near(p.getMaxHealth(), hearts + 8 - 2 + 2), "4 hearts more, one fewer, one more: " + p.getMaxHealth());
        h.assertTrue(!Dishes.eat(p, sl, dishes.getFirst()), "Once");
        h.assertTrue(Dishes.eatenForGood(p) == 4 && TailDevourerHunger.appetite(p) == 4, "4 Appetite: " + TailDevourerHunger.appetite(p));
        for (int i = 0; i < 3; i++) h.assertTrue(Dishes.eat(other, sl, dishes.get(i)), "Anyone can");
        h.assertTrue(!Dishes.eat(other, sl, dishes.get(3)) && Dishes.eatenForGood(other) == 3, "But no more than 3");
        Traits.Trait after = Tastes.byId("spider").aftertaste();
        h.assertTrue(Traits.has(p, after), "It has its bill");
        SoulCore.setSequence(p, TailDevourer.JUICES);
        new TailDevourerChef().second(p, sl);
        h.assertTrue(!Traits.has(p, after) && Traits.has(p, Tastes.byId("spider").gift()) && Dishes.eatenForGood(p) == 4, "The Cleanser of the Universe pays no bills");
        h.succeed();
    }

    /** Five cuts that go round half the armour, two cuts of meat, and from Sequence 5 a split arrow. */
    private static void carve(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = player(h, TailDevourer.PATHWAY, TailDevourer.CHEF);
        p.setPos(h.absoluteVec(new Vec3(0.5, 1, 0.5)));
        Mob spider = mob(h, EntityTypes.CAVE_SPIDER, 2, 2, 18);
        spider.getAttribute(Attributes.ARMOR).setBaseValue(20);
        float cut = TailDevourerChef.roundTheArmour(spider, 5);
        h.assertTrue(cut > 5 && cut < 25, "The knife finds the joints: " + cut);
        spider.getAttribute(Attributes.ARMOR).setBaseValue(0);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, spider.getBoundingBox().getCenter());
        h.assertTrue(TailDevourerChef.carve(p, sl) == AbilityWheel.Result.DONE && TailDevourerChef.carve(p, sl) == AbilityWheel.Result.REFUSED, "One at a time");
        h.runAfterDelay(TailDevourerChef.CUTS * TailDevourerChef.CUT_EVERY + 5, () -> {
            h.assertTrue(!spider.isAlive() && cutsNear(h, spider, "spider") == Cuts.CARVED, "Two cuts of it: " + cutsNear(h, spider, "spider"));
            SoulCore.setSequence(p, TailDevourer.DEPRIVER);
            Mob archer = mob(h, EntityTypes.SKELETON, 2, 2, 20);
            Arrow arrow = new Arrow(sl, archer, new ItemStack(Items.ARROW), null);
            arrow.setPos(p.getEyePosition().add(1, 0, 1));
            arrow.setDeltaMovement(-0.1, 0, -0.1);
            sl.addFreshEntity(arrow);
            TailDevourerChef.carve(p, null, sl);
            h.assertTrue(arrow.isRemoved(), "Split in the air");
            h.succeed();
        });
    }

    /** What is good for friends, three times the aftertaste for enemies. */
    private static void cocktail(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = player(h, TailDevourer.PATHWAY, TailDevourer.CHEF);
        Mob husk = mob(h, EntityTypes.HUSK, 2, 2, 40);
        Wolf wolf = mob(h, EntityTypes.WOLF, 1, 2, 20);
        wolf.tame(p);
        Tastes.Taste taste = Tastes.byId("skeleton");
        TailDevourerChef.breaks(p, sl, Dishes.of(Dishes.field("skeleton", List.of())), husk.position());
        h.assertTrue(Traits.has(wolf, taste.gift()) && !Traits.has(wolf, taste.aftertaste()), "The good part for a friend");
        h.assertTrue(Traits.strength(husk, taste.aftertaste()) == TailDevourerChef.COCKTAIL_STRENGTH && !Traits.has(husk, taste.gift()), "The rest for the enemy");
        h.succeed();
    }

    /** Mobs go for the plate; only the first is poisoned, and nobody can break it. */
    private static void bait(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = player(h, TailDevourer.PATHWAY, TailDevourer.CHEF);
        Mob first = mob(h, EntityTypes.VINDICATOR, 1, 2, 40), second = mob(h, EntityTypes.VINDICATOR, 2, 2, 40);
        Mob plate = TailDevourerChef.bait(p, sl, h.absoluteVec(new Vec3(1.5, 1, 1.5)));
        h.assertTrue(plate != null && Lure.drawn(plate).contains(first), "It smells like real steak");
        h.addCleanup(ok -> plate.discard());
        plate.hurt(first.damageSources().mobAttack(first), 100);
        plate.hurt(second.damageSources().mobAttack(second), 100);
        h.assertTrue(plate.isAlive() && first.hasEffect(MobEffects.POISON) != second.hasEffect(MobEffects.POISON), "Only the first to eat from it");
        h.succeed();
    }
}
