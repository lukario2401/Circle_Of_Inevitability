package net.lukario.circleofinevitability.combat;

import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.illager.AbstractIllager;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Wants: the one item a creature wants most right now. Every creature has one, always the same until it gets it, then it
 * wants something else. For deals, taming, bait, a creature that can be talked to.
 *
 *   Item item = Wants.of(creature);
 *   boolean yes = Wants.is(creature, stack);
 *   Wants.given(creature);                      // it got it: next time it wants another thing
 *   Wants.add(EntityTypes.ZOMBIE, Items.IRON_HELMET, Items.PORKCHOP);      // what a kind can want (your own mobs too)
 */
public final class Wants {

    private static final String GIVEN = "circle_of_inevitability_wants_given";
    private static final Map<EntityType<?>, List<Item>> BY_TYPE = new HashMap<>();

    private static final List<Item> UNDEAD = List.of(Items.IRON_HELMET, Items.LEATHER_CHESTPLATE, Items.ROTTEN_FLESH, Items.CLOCK, Items.CANDLE);
    private static final List<Item> ANIMAL = List.of(Items.WHEAT, Items.CARROT, Items.APPLE, Items.SUGAR);
    private static final List<Item> VILLAGER = List.of(Items.EMERALD, Items.BREAD, Items.BOOK, Items.CAKE);
    private static final List<Item> ILLAGER = List.of(Items.EMERALD, Items.IRON_AXE, Items.CROSSBOW, Items.GOLD_INGOT);
    private static final List<Item> PIGLIN = List.of(Items.GOLD_INGOT, Items.GOLDEN_SWORD, Items.GOLDEN_CARROT);
    private static final List<Item> PLAYER = List.of(Items.DIAMOND, Items.GOLDEN_APPLE, Items.ENDER_PEARL, Items.NETHERITE_SCRAP);
    private static final List<Item> OTHER = List.of(Items.AMETHYST_SHARD, Items.GOLD_NUGGET, Items.BEEF, Items.GLOWSTONE_DUST, Items.HONEY_BOTTLE);

    static {
        add(EntityTypes.ENDERMAN, Items.GRASS_BLOCK, Items.MYCELIUM, Items.PUMPKIN, Items.TNT, Items.MELON);
        add(EntityTypes.SKELETON, Items.ARROW, Items.BOW, Items.BONE_BLOCK, Items.LEATHER_HELMET);
        add(EntityTypes.CREEPER, Items.GUNPOWDER, Items.MUSIC_DISC_CAT, Items.FIREWORK_ROCKET);
        add(EntityTypes.SPIDER, Items.CHICKEN, Items.SPIDER_EYE, Items.STRING);
        add(EntityTypes.WITCH, Items.NETHER_WART, Items.GLASS_BOTTLE, Items.GLISTERING_MELON_SLICE);
        add(EntityTypes.BLAZE, Items.COAL, Items.MAGMA_CREAM, Items.LAVA_BUCKET);
        add(EntityTypes.PHANTOM, Items.CLOCK, Items.COD, Items.FEATHER);
        add(EntityTypes.WOLF, Items.BONE, Items.BEEF, Items.MUTTON);
        add(EntityTypes.CAT, Items.COD, Items.SALMON);
        add(EntityTypes.FOX, Items.SWEET_BERRIES, Items.GLOW_BERRIES, Items.EGG);
        add(EntityTypes.IRON_GOLEM, Items.POPPY, Items.IRON_INGOT);
        add(EntityTypes.SHULKER, Items.CHORUS_FRUIT, Items.ENDER_PEARL);
    }

    private Wants() {}

    /** What creatures of this type can want (replaces what was there). */
    public static void add(EntityType<?> type, Item... items) {
        BY_TYPE.put(type, List.of(items));
    }

    public static Item of(LivingEntity creature) {
        List<Item> list = list(creature);
        int given = creature.getPersistentData().getIntOr(GIVEN, 0);
        return list.get(Math.floorMod(creature.getUUID().hashCode() + given, list.size()));
    }

    public static boolean is(LivingEntity creature, ItemStack stack) {
        return !stack.isEmpty() && stack.is(of(creature));
    }

    /** It got what it wanted. */
    public static void given(LivingEntity creature) {
        creature.getPersistentData().putInt(GIVEN, creature.getPersistentData().getIntOr(GIVEN, 0) + 1);
    }

    private static List<Item> list(LivingEntity creature) {
        List<Item> own = BY_TYPE.get(creature.getType());
        if (own != null) return own;
        if (creature instanceof Player) return PLAYER;
        if (creature instanceof AbstractPiglin) return PIGLIN;
        if (creature instanceof AbstractVillager) return VILLAGER;
        if (creature instanceof AbstractIllager) return ILLAGER;
        if (creature.getType().builtInRegistryHolder().is(EntityTypeTags.UNDEAD)) return UNDEAD;
        return creature instanceof Animal ? ANIMAL : OTHER;
    }
}
