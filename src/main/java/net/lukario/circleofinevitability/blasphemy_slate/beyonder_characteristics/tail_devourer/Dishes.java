package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Stomach;
import net.lukario.circleofinevitability.item.ModDataComponents;
import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.status.Traits;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * What is cooked: field dishes, Beyonder dishes and signature dishes, as one item (tail_devourer_dish) that remembers what it is.
 *
 *   Dishes.field("spider", List.of("sugar"))   Dishes.beyonder("Sun")   Dishes.signature(Signatures.byId("clear_broth"))
 *   Dishes.eat(eater, sl, stack)               // everything it does, for anyone; false (and it says why) when it would do nothing
 *   Dishes.of(stack).good()  .bad()  .ticks()  // the traits (status/Traits) and how long they stay
 *
 * What a dish does is always Traits, given from a source named after the dish: "dish/..." for good, "meal/..." for a while, and its
 * aftertaste from "aftertaste/..." or "mealafter/...". So what somebody has eaten for good is simply what Traits holds for them.
 * A new seasoning is one line in SPICES.
 */
final class Dishes {

    // =========================
    // Numbers
    // =========================

    /** How long a field dish works, and what the seasonings make of it. */
    static final int FIELD_TICKS = 6000;
    static final int SUGAR_TIMES = 3, CARROT_PORTIONS = 4;
    static final float BLAZE_STRENGTH = 1.5f;
    /** Refined Palate (Sequence 7): dishes last half again as long. */
    static final float PALATE = 1.5f;
    /** What a dish is worth as food, and how much of it stays with somebody of another Pathway. */
    static final int FOOD = 8;
    static final float SATURATION = 0.6f;
    /** So many dishes for good may anyone keep who is not of this Pathway. */
    static final int OTHERS_KEEP = 3;
    static final int SPICES_MOST = 2;
    /** Fire in the pan: how long your blows make them burn. Lightning: how far it jumps, and how much of the blow. */
    static final float FIRE_SECONDS = 4;
    static final double LEAP = 5;
    static final float LEAP_SHARE = 0.4f;

    private static final int LIGHTNING = 0xFFBFD8FF;

    static final String FIELD = "field", BEYONDER = "beyonder", SIGNATURE = "signature";
    private static final String GOOD = "dish/", BAD = "aftertaste/", MEAL = "meal/", MEAL_BAD = "mealafter/";

    /** Gives its hearts at once: there is nothing in it that could last for good. */
    private static final Set<String> AT_ONCE = Set.of("livestock");

    // =========================
    // Seasonings
    // =========================

    /** item: null for a morsel out of the Stomach. text: what it changes. */
    record Spice(String id, String name, @Nullable Item item, String icon, String text) {}

    static final List<Spice> SPICES = List.of(
            new Spice("sugar", "Sugar", Items.SUGAR, "minecraft:textures/item/sugar.png", "It lasts three times as long."),
            new Spice("blaze_powder", "Blaze Powder", Items.BLAZE_POWDER, "minecraft:textures/item/blaze_powder.png", "The good part is half again as strong."),
            new Spice("honey", "Honey", Items.HONEY_BOTTLE, "minecraft:textures/item/honey_bottle.png", "No aftertaste."),
            new Spice("golden_carrot", "Golden Carrot", Items.GOLDEN_CARROT, "minecraft:textures/item/golden_carrot.png", "Four portions instead of one."),
            new Spice("fermented_spider_eye", "Fermented Spider Eye", Items.FERMENTED_SPIDER_EYE, "minecraft:textures/item/fermented_spider_eye.png", "Only the aftertaste is left. Made for Cocktail."),
            new Spice("fire", "A morsel of fire", null, TailDevourerFx.SMALL + "morsel_energy", "Your blows also burn."),
            new Spice("lightning", "A morsel of lightning", null, TailDevourerFx.SMALL + "morsel_lightning", "Your blows also jump to a second enemy."),
            new Spice("corruption", "A morsel of corruption", null, TailDevourerFx.SMALL + "morsel_corruption", "The dish never wears off. Neither does its aftertaste."));

    static final Traits.Trait BURNING = Traits.trait("dish_burning_blows", "Your blows set enemies alight.").good()
            .strikes((one, event, strength) -> event.getEntity().igniteForSeconds(FIRE_SECONDS));
    static final Traits.Trait LEAPING = Traits.trait("dish_leaping_blows", "Your blows jump to a second enemy.").good()
            .strikes((one, event, strength) -> leap(one, event.getEntity(), event.getAmount()));

    private static boolean leaping;

    /** Part of the blow lands on the enemy nearest to whoever was struck. */
    private static void leap(LivingEntity one, LivingEntity struck, float damage) {
        if (leaping || !(one.level() instanceof ServerLevel sl) || damage <= 0) return;
        List<LivingEntity> near = new ArrayList<>(Spells.enemiesAround(one, sl, struck.getBoundingBox().getCenter(), LEAP));
        near.remove(struck);
        LivingEntity second = Spells.nearest(near, struck);
        if (second == null) return;
        leaping = true;                                         // what jumped does not jump on
        try {
            TailDevourerFx.taste(second, sl, LIGHTNING);
            Spells.strike(one, second, damage * LEAP_SHARE);
        } finally {
            leaping = false;
        }
    }

    // =========================
    // What a dish is
    // =========================

    /** 'id': the taste, the Pathway or the signature dish. 'ticks': Traits.FOREVER for good. 'strength': of the good part. */
    record Dish(String kind, String id, String name, List<String> spices, List<Traits.Trait> good, Traits.@Nullable Trait bad, int ticks, float strength, int rgb) {

        boolean forGood() {
            return ticks == Traits.FOREVER;
        }

        String key() {
            return kind + "/" + id;
        }

        String spiceNames() {
            return spices.stream().map(id -> spice(id).name.toLowerCase(Locale.ROOT)).collect(Collectors.joining(", "));
        }
    }

    private Dishes() {}

    static @Nullable Spice spice(String id) {
        for (Spice spice : SPICES) if (spice.id.equals(id)) return spice;
        return null;
    }

    static boolean isDish(ItemStack stack) {
        return of(stack) != null;
    }

    /** What this dish is, null when it is none. */
    static @Nullable Dish of(ItemStack stack) {
        if (!stack.is(ModItems.TAIL_DEVOURER_DISH.get())) return null;
        String which = stack.getOrDefault(ModDataComponents.TAIL_DEVOURER_DISH.get(), "");
        List<String> made = stack.getOrDefault(ModDataComponents.TAIL_DEVOURER_DISH_MADE_OF.get(), List.of());
        return switch (which) {
            case "" -> null;
            case FIELD -> made.isEmpty() ? null : fieldDish(made.getFirst(), made.subList(1, made.size()));
            case BEYONDER -> made.isEmpty() ? null : beyonderDish(net.lukario.circleofinevitability.blasphemy_slate.beyonder.PathwayNames.current(made.getFirst()));
            default -> signatureDish(Signatures.byId(which));
        };
    }

    static @Nullable Dish fieldDish(String tasteId, List<String> made) {
        Tastes.Taste taste = Tastes.byId(tasteId);
        if (taste == null) return null;
        List<String> spices = made.stream().filter(id -> spice(id) != null).toList();
        boolean spoiled = spices.contains("fermented_spider_eye");
        List<Traits.Trait> good = new ArrayList<>();
        if (!spoiled && taste.gift() != null) good.add(taste.gift());
        if (spices.contains("fire")) good.add(BURNING);
        if (spices.contains("lightning")) good.add(LEAPING);
        int ticks = spices.contains("corruption") ? Traits.FOREVER : FIELD_TICKS * (spices.contains("sugar") ? SUGAR_TIMES : 1);
        return new Dish(FIELD, tasteId, "Dish of " + taste.name(), spices, good, spices.contains("honey") ? null : taste.aftertaste(), ticks,
                spices.contains("blaze_powder") ? BLAZE_STRENGTH : 1, taste.rgb() | 0xFF000000);
    }

    static @Nullable Dish beyonderDish(String pathway) {
        BeyonderDishes.Course course = BeyonderDishes.of(pathway);
        return course == null ? null : new Dish(BEYONDER, pathway, pathway + " Dish", List.of(), List.of(course.gift()), course.aftertaste(), Traits.FOREVER, 1, TailDevourerFx.COPPER);
    }

    static @Nullable Dish signatureDish(Signatures.@Nullable Signature signature) {
        return signature == null ? null : new Dish(SIGNATURE, signature.id, signature.name, List.of(), List.of(signature.gift), signature.aftertaste, Traits.FOREVER, 1, signature.rgb);
    }

    // =========================
    // Making one
    // =========================

    static ItemStack field(String taste, List<String> spices) {
        List<String> made = new ArrayList<>(List.of(taste));
        made.addAll(spices);
        return dish(FIELD, made, spices.contains("golden_carrot") ? CARROT_PORTIONS : 1);
    }

    static ItemStack beyonder(String pathway) {
        return dish(BEYONDER, List.of(pathway), 1);
    }

    static ItemStack signature(Signatures.Signature signature) {
        return dish(signature.id, List.of(), 1);
    }

    private static ItemStack dish(String which, List<String> made, int count) {
        ItemStack stack = new ItemStack(ModItems.TAIL_DEVOURER_DISH.get(), count);
        stack.set(ModDataComponents.TAIL_DEVOURER_DISH.get(), which);
        if (!made.isEmpty()) stack.set(ModDataComponents.TAIL_DEVOURER_DISH_MADE_OF.get(), List.copyOf(made));
        return stack;
    }

    /** Why these do not go into one pan, "" when they do. */
    static String clash(String tasteId, List<String> spices) {
        Tastes.Taste taste = Tastes.byId(tasteId);
        if (taste == null) return "Nobody knows how to cook that.";
        if (spices.size() > SPICES_MOST) return "Two seasonings at most.";
        boolean spoiled = spices.contains("fermented_spider_eye"), forGood = spices.contains("corruption");
        if (spoiled && taste.aftertaste() == null) return taste.name() + " has no aftertaste. Nothing would be left of it.";
        if (spoiled && spices.contains("honey")) return "Honey takes the aftertaste, the spider eye all the rest. Nothing would be left.";
        if (spoiled && forGood) return "Nobody would eat that for good.";
        if (forGood && AT_ONCE.contains(tasteId)) return taste.name() + " gives its hearts at once. There is nothing in it that could last.";
        if (forGood && spices.contains("honey")) return "Corruption eats the honey first. What lasts for good keeps its aftertaste.";
        if (forGood && spices.contains("sugar")) return "It lasts for good already. The sugar would be wasted.";
        return "";
    }

    /** A morsel (fire, lightning, corruption) as a seasoning in the kitchen: what it adds, "" for nothing. Its tag may say "element". */
    static String seasoningOf(Stomach.Morsel morsel) {
        if (morsel.kind.id.equals("corruption")) return "corruption";
        if (!morsel.kind.id.equals("energy")) return "";
        String what = (morsel.tag.getStringOr("element", "") + " " + morsel.name).toLowerCase(Locale.ROOT);
        if (containsAny(what, "lightning", "thunder", "bolt")) return "lightning";
        return containsAny(what, "fire", "flame", "lava", "magma", "blaze", "burn", "meteor") ? "fire" : "";
    }

    private static boolean containsAny(String text, String... words) {
        for (String word : words) if (text.contains(word)) return true;
        return false;
    }

    // =========================
    // Eating one
    // =========================

    /** What eating it does, for anyone. The stack is not touched. False when it would do nothing (says why). */
    static boolean eat(LivingEntity eater, ServerLevel sl, ItemStack stack) {
        Dish dish = of(stack);
        String why = dish == null ? "There is nothing on this plate." : refusal(eater, dish);
        if (!why.isEmpty()) {
            Spells.tell(eater, Component.literal(why));
            return false;
        }
        if (dish.forGood()) {
            give(eater, dish, true, GOOD, BAD, Traits.FOREVER);
            if (eater instanceof ServerPlayer player) TailDevourerHunger.addAppetite(player, 1);
        } else serve(eater, dish, true, lasts(eater, dish));
        fill(eater);
        TailDevourerFx.dishEaten(eater, sl, dish.rgb, dish.forGood());
        return true;
    }

    /** A dish that wears off, as a meal or (without its aftertaste) as a drink: it takes one of the eater's places for dishes. */
    static void serve(LivingEntity eater, Dish dish, boolean withAftertaste, int ticks) {
        makeRoom(eater, dish);
        give(eater, dish, withAftertaste, MEAL, MEAL_BAD, ticks);
    }

    private static void give(LivingEntity eater, Dish dish, boolean withAftertaste, String good, String bad, int ticks) {
        for (Traits.Trait trait : dish.good) Traits.give(eater, trait, good + dish.key(), ticks, dish.strength);
        if (withAftertaste && dish.bad != null && !isCleansed(eater)) Traits.give(eater, dish.bad, bad + dish.key(), ticks, 1);
    }

    /** Cleanser of the Universe (Sequence 1): nothing leaves an aftertaste any more. */
    static boolean isCleansed(LivingEntity eater) {
        return TailDevourer.isTailDevourer(eater, TailDevourer.JUICES);
    }

    /** Why this one cannot eat it now, "" when they can. */
    static String refusal(LivingEntity eater, Dish dish) {
        if (!dish.forGood()) return "";
        if (hasEaten(eater, dish.key())) return "You have eaten this before. It has nothing more to give you.";
        if (!TailDevourer.isTailDevourer(eater, TailDevourer.TRAMP) && eaten(eater).size() >= OTHERS_KEEP)
            return "Your body cannot keep more than " + OTHERS_KEEP + " dishes for good.";
        return "";
    }

    static int lasts(LivingEntity eater, Dish dish) {
        return dish.forGood() ? Traits.FOREVER : Math.round(dish.ticks * (TailDevourer.isTailDevourer(eater, TailDevourer.GOURMET) ? PALATE : 1));
    }

    /** How many field dishes work in this one at the same time. */
    static int atOnce(LivingEntity eater) {
        return TailDevourer.isTailDevourer(eater, TailDevourer.HYDRA) ? 3 : TailDevourer.isTailDevourer(eater, TailDevourer.DEPRIVER) ? 2 : 1;
    }

    /** The dish nearest to its end gives way to a new one. */
    private static void makeRoom(LivingEntity eater, Dish next) {
        List<String> working = new ArrayList<>(Traits.of(eater).stream().filter(held -> isMeal(held.source())).sorted(Comparator.comparingInt(Traits.Held::ticksLeft))
                .map(held -> plate(held.source())).distinct().toList());
        if (working.contains(next.key())) {                     // more of the same: it starts anew, as it is cooked now
            clear(eater, next.key());
            return;
        }
        for (int over = working.size() - atOnce(eater) + 1; over > 0; over--) clear(eater, working.removeFirst());
    }

    private static boolean isMeal(String source) {
        return source.startsWith(MEAL) || source.startsWith(MEAL_BAD);
    }

    private static String plate(String source) {
        return source.substring(source.indexOf('/') + 1);
    }

    private static void clear(LivingEntity eater, String key) {
        Traits.takeAll(eater, MEAL + key);
        Traits.takeAll(eater, MEAL_BAD + key);
    }

    private static void fill(LivingEntity eater) {
        if (TailDevourer.isTailDevourer(eater, TailDevourer.TRAMP)) TailDevourerHunger.feed(eater, FOOD);
        else if (eater instanceof Player player) player.getFoodData().eat(FOOD, SATURATION);
        else eater.heal(FOOD);
    }

    static int rgb(ItemStack stack) {
        Dish dish = of(stack);
        return dish == null ? TailDevourerFx.COPPER : dish.rgb;
    }

    // =========================
    // What was eaten for good
    // =========================

    /** The keys ("signature/clear_broth", "beyonder/Sun", "field/blaze") of all dishes this one keeps for good. */
    static Set<String> eaten(LivingEntity one) {
        Set<String> eaten = new HashSet<>();
        for (Traits.Held held : Traits.of(one)) if (held.source().startsWith(GOOD)) eaten.add(plate(held.source()));
        return eaten;
    }

    static boolean hasEaten(LivingEntity one, String key) {
        for (Traits.Held held : Traits.of(one)) if (held.source().equals(GOOD + key)) return true;
        return false;
    }

    /** How many dishes this one has eaten for good. */
    static int eatenForGood(ServerPlayer player) {
        return eaten(player).size();
    }

    /** Cleanser of the Universe: every aftertaste is gone, what was good stays. */
    static void forgetAftertastes(LivingEntity one) {
        Traits.takeIf(one, held -> held.source().startsWith(BAD) || held.source().startsWith(MEAL_BAD));
    }

    // =========================
    // The bag
    // =========================

    /** The first dish in the bag that wears off, EMPTY for none. What changes you for good is only ever eaten by hand. */
    static ItemStack firstIn(Player player) {
        Inventory bag = player.getInventory();
        for (int slot = 0; slot < bag.getContainerSize(); slot++) {
            Dish dish = of(bag.getItem(slot));
            if (dish != null && !dish.forGood()) return bag.getItem(slot);
        }
        return ItemStack.EMPTY;
    }
}
