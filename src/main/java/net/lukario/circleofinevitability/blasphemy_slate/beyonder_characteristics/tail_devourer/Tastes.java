package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Traits;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.AgeableWaterCreature;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.fish.WaterAnimal;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What every creature tastes of: a good trait and an aftertaste (status/Traits). A bite lends the good part, a dish both. One line here
 * adds a creature to the bite, the dishes, the cocktail and the cookbook together:
 *
 *   taste("spider", "Spider", 0x5A4A42, TasteTraits.CLIMBS, TasteTraits.SUN_SHY, EntityTypes.SPIDER, EntityTypes.CAVE_SPIDER);
 *
 * What the traits do is in TasteTraits. Its picture is textures/gui/tail_devourer/taste_ID.png.
 */
final class Tastes {

    /** id: also the name of the picture of its cut. aftertaste: null for none. */
    record Taste(String id, String name, int rgb, List<EntityType<?>> creatures, Traits.Trait gift, Traits.Trait aftertaste) {}

    static final int CREEPER_RGB = 0x5FBF4A, ENDERMAN_RGB = 0x8A3FBF;

    /** The source of what a bite lends (Traits.give). */
    static final String BITE = "tail_devourer_bite";

    private static final List<Taste> ALL = new ArrayList<>();
    private static final Map<EntityType<?>, Taste> BY_CREATURE = new HashMap<>();

    static {
        taste("spider", "Spider", 0x5A4A42, TasteTraits.CLIMBS, TasteTraits.SUN_SHY, EntityTypes.SPIDER, EntityTypes.CAVE_SPIDER);
        taste("skeleton", "Skeleton", 0xD8D2C4, TasteTraits.SHARPSHOOTER, TasteTraits.BRITTLE, EntityTypes.SKELETON, EntityTypes.STRAY, EntityTypes.BOGGED, EntityTypes.PARCHED);
        taste("zombie", "Zombie", 0x4F7F45, TasteTraits.STEADY, TasteTraits.SUN_BURNT, EntityTypes.ZOMBIE, EntityTypes.HUSK, EntityTypes.DROWNED, EntityTypes.ZOMBIE_VILLAGER, EntityTypes.ZOMBIFIED_PIGLIN);
        taste("creeper", "Creeper", CREEPER_RGB, TasteTraits.VOLATILE, TasteTraits.FLAMMABLE, EntityTypes.CREEPER);
        taste("slime", "Slime", 0x7FCF6A, TasteTraits.BOUNCY, TasteTraits.LIGHT_FOOTED, EntityTypes.SLIME, EntityTypes.MAGMA_CUBE, EntityTypes.SULFUR_CUBE);
        taste("enderman", "Enderman", ENDERMAN_RGB, TasteTraits.BLINKS, TasteTraits.WATER_BURNS, EntityTypes.ENDERMAN);
        taste("blaze", "Blaze", 0xF2A21E, TasteTraits.FIREPROOF, TasteTraits.HOLLOW, EntityTypes.BLAZE);
        taste("witch", "Witch", 0x7A4A9F, TasteTraits.STRONG_STOMACH, TasteTraits.THIN_BLOODED, EntityTypes.WITCH);
        taste("guardian", "Guardian", 0x5FA79A, TasteTraits.SPINY, TasteTraits.DRY_HANDED, EntityTypes.GUARDIAN, EntityTypes.ELDER_GUARDIAN);
        taste("shulker", "Shulker", 0x9A6FA0, TasteTraits.LIFTS, TasteTraits.SINKS_LIKE_STONE, EntityTypes.SHULKER);
        taste("phantom", "Phantom", 0x4F6FB5, TasteTraits.GLIDES, TasteTraits.NOTICEABLE, EntityTypes.PHANTOM);
        taste("breeze", "Breeze", 0x9FC7F0, TasteTraits.AIR_JUMPS, TasteTraits.WEAK_WRISTS, EntityTypes.BREEZE);
        taste("wither_skeleton", "Wither Skeleton", 0x3A3A3A, TasteTraits.WITHERS, TasteTraits.UNMENDING, EntityTypes.WITHER_SKELETON);
        taste("warden", "Warden", 0x1F8F92, TasteTraits.SENSES_ALL, TasteTraits.LOUD, EntityTypes.WARDEN);
        taste("livestock", "Livestock", 0xC98A6B, TasteTraits.MEAL, null, EntityTypes.COW, EntityTypes.PIG, EntityTypes.SHEEP, EntityTypes.CHICKEN);
    }

    private Tastes() {}

    private static void taste(String id, String name, int rgb, Traits.Trait gift, Traits.Trait aftertaste, EntityType<?>... creatures) {
        Taste taste = new Taste(id, name, rgb, List.copyOf(Arrays.asList(creatures)), gift, aftertaste);
        ALL.add(taste);
        for (EntityType<?> creature : creatures) BY_CREATURE.put(creature, taste);
    }

    static List<Taste> all() {
        return List.copyOf(ALL);
    }

    /** null: it tastes of nothing special. Every animal without a line of its own is livestock. */
    static Taste of(LivingEntity creature) {
        Taste taste = BY_CREATURE.get(creature.getType());
        if (taste != null) return taste;
        return creature instanceof Animal || creature instanceof WaterAnimal || creature instanceof AgeableWaterCreature ? byId("livestock") : null;
    }

    static Taste byId(String id) {
        for (Taste taste : ALL) if (taste.id.equals(id)) return taste;
        return null;
    }

    /** What a bite lends: the good part for 'ticks'. False when it has no taste. */
    static boolean lend(LivingEntity eater, LivingEntity bitten, int ticks) {
        Taste taste = of(bitten);
        if (taste == null || !(eater.level() instanceof ServerLevel sl)) return false;
        boolean had = Traits.has(eater, taste.gift);
        Traits.give(eater, taste.gift, BITE, ticks, 1);
        TailDevourerFx.taste(eater, sl, taste.rgb);
        if (!(eater instanceof Player player)) return true;
        if (!had) Spells.tell(player, Component.literal(taste.name + ": " + taste.gift.text));
        if (taste.gift != TasteTraits.MEAL) HudTimer.show(player, "tail_devourer_taste_" + taste.id, taste.name, ticks, taste.rgb);
        return true;
    }
}
