package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.item.BeyonderCharacteristic;
import net.lukario.circleofinevitability.item.ModDataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * What somebody would like. Exactly that, given as a bribe, holds as long as something precious.
 *
 * One more creature, once, in a static block (a mod's creature is named with its namespace, "othermod:troll"):
 *
 *   Wishes.add("a goat", stack -> stack.is(Items.GOAT_HORN), "othermod:troll");
 */
public final class Wishes {

    /** A wish in words ("emeralds"), and what fulfils it. */
    public record Wish(String text, Predicate<ItemStack> what) {}

    private static final List<Function<LivingEntity, Wish>> RULES = new ArrayList<>();

    /** Asked before every rule added earlier. Null: it does not say. */
    public static void add(Function<LivingEntity, @Nullable Wish> rule) { RULES.addFirst(rule); }

    /** These kinds of creature, by their names, would like this. */
    public static void add(String text, Predicate<ItemStack> what, String... kinds) {
        Set<String> names = Set.of(kinds);
        Wish wish = new Wish(text, what);
        add(one -> {
            var id = BuiltInRegistries.ENTITY_TYPE.getKey(one.getType());
            return names.contains(id.getNamespace().equals("minecraft") ? id.getPath() : id.toString()) ? wish : null;
        });
    }

    private static Predicate<ItemStack> any(TagKey<Item> tag) { return stack -> stack.is(tag); }

    static {
        add("emeralds", stack -> stack.is(Items.EMERALD) || stack.is(Items.EMERALD_BLOCK),
                "villager", "wandering_trader", "pillager", "vindicator", "evoker", "illusioner", "ravager", "witch");
        add("gold", any(ItemTags.PIGLIN_LOVED), "piglin", "piglin_brute", "zombified_piglin");
        add("a poppy", stack -> stack.is(Items.POPPY), "iron_golem");
        add("bones or raw meat", stack -> stack.is(Items.BONE) || stack.is(ItemTags.MEAT), "wolf", "fox");
        add("fish", any(ItemTags.FISHES), "cat", "ocelot", "dolphin", "guardian", "elder_guardian", "drowned");
        add("meat", any(ItemTags.MEAT), "zombie", "husk", "zombie_villager", "zoglin");
        add("arrows", any(ItemTags.ARROWS), "skeleton", "stray", "bogged", "parched", "wither_skeleton");
        add("a music disc", stack -> stack.has(DataComponents.JUKEBOX_PLAYABLE), "creeper");
        add("a cobweb", stack -> stack.is(Items.COBWEB), "spider", "cave_spider", "silverfish", "endermite");
        add("coal", any(ItemTags.COALS), "blaze", "ghast", "magma_cube");
        add("a slime ball", stack -> stack.is(Items.SLIME_BALL), "slime", "sulfur_cube");
        add("chorus fruit", stack -> stack.is(Items.CHORUS_FRUIT), "shulker");
        add("a flower", any(ItemTags.BEE_FOOD), "bee");
        add("wool", any(ItemTags.WOOL), "warden");
        add(one -> one instanceof EnderMan ender ? ender.getCarriedBlock() == null ? new Wish("a grass block", stack -> stack.is(Items.GRASS_BLOCK))
                : new Wish("what it carries already", stack -> stack.is(ender.getCarriedBlock().getBlock().asItem())) : null);
        add(one -> !(one instanceof Player player) ? null : player.getFoodData().needsFood() ? new Wish("food", stack -> stack.has(DataComponents.FOOD))
                : !player.getInventory().hasAnyMatching(stack -> stack.is(ItemTags.ARROWS)) ? new Wish("arrows", any(ItemTags.ARROWS))
                : new Wish("a diamond", stack -> stack.is(Items.DIAMOND)));
        add(one -> {
            String pathway = one instanceof Player ? null : Beyonders.pathwayOf(one);
            return pathway == null || pathway.isEmpty() || pathway.equals("none") ? null : new Wish("a " + pathway + " characteristic", stack -> {
                BeyonderCharacteristic characteristic = stack.get(ModDataComponents.CHARACTERISTIC.get());
                return characteristic != null && characteristic.pathway().equals(pathway);
            });
        });
    }

    private Wishes() {}

    /** What this one would like most, or null. */
    public static @Nullable Wish of(LivingEntity one) {
        for (Function<LivingEntity, Wish> rule : RULES) {
            Wish wish = rule.apply(one);
            if (wish != null) return wish;
        }
        return null;
    }

    /** Exactly what it would like. A Beyonder creature is still glad of what its kind likes. */
    public static boolean isGrantedBy(LivingEntity one, ItemStack gift) {
        if (gift.isEmpty()) return false;
        for (Function<LivingEntity, Wish> rule : RULES) {
            Wish wish = rule.apply(one);
            if (wish != null && wish.what.test(gift)) return true;
        }
        return one instanceof Player player && Beyonders.pathwayOf(player) != null && gift.get(ModDataComponents.CHARACTERISTIC.get()) != null
                && gift.get(ModDataComponents.CHARACTERISTIC.get()).pathway().equals(Beyonders.pathwayOf(player));
    }
}
