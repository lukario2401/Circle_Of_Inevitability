package net.lukario.circleofinevitability.item.spirit;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.effects.ModEffects;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Faster spirituality recovery: drinkable potions (a timed effect) and totems (placed blocks that bless the players
 * around them). A potion and a totem multiply each other; of two totems only the better one counts.
 *
 * <p>To add a tier: add its multiplier to the list below, run {@code python tools/item_art/spirit_items.py}
 * (models, textures, blockstates and loot, it reads these lists), and build. Names, tooltips, the creative tab and the effect
 * follow by themselves.
 */
public final class SpiritBoost {

    /** Recovery multiplier of potion tier 1, 2, ... */
    public static final float[] POTION_MULTIPLIERS = {1.5f, 2f, 3f, 4f, 5f};
    /** Recovery multiplier of totem tier 1, 2, ... */
    public static final float[] TOTEM_MULTIPLIERS = {1.5f, 2f, 3f};
    /** How far from a totem its blessing reaches, in blocks. */
    public static final int TOTEM_RADIUS = 8;
    /** How long a potion lasts. */
    public static final int POTION_SECONDS = 180;

    public static final List<RegistryObject<Item>> POTIONS = new ArrayList<>();
    public static final List<RegistryObject<Item>> TOTEMS = new ArrayList<>();
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, CircleOfInevitability.MOD_ID);

    /** Registers spirit_potion_N and spirit_totem_N; properties makes an Item.Properties with its id set. */
    public static void register(DeferredRegister<Item> items, Function<String, Item.Properties> properties) {
        for (int i = 0; i < POTION_MULTIPLIERS.length; i++) {
            int tier = i + 1;
            String name = "spirit_potion_" + tier;
            POTIONS.add(items.register(name, () -> new SpiritPotionItem(tier, properties.apply(name)
                    .stacksTo(16).rarity(rarity(tier, POTION_MULTIPLIERS.length))
                    .usingConvertsTo(Items.GLASS_BOTTLE)
                    .component(net.minecraft.core.component.DataComponents.CONSUMABLE,
                            Consumables.defaultDrink().animation(ItemUseAnimation.DRINK).build()))));
        }
        for (int i = 0; i < TOTEM_MULTIPLIERS.length; i++) {
            int tier = i + 1;
            String name = "spirit_totem_" + tier;
            RegistryObject<SpiritTotemBlock> block = BLOCKS.register(name, () -> new SpiritTotemBlock(tier,
                    BlockBehaviour.Properties.of()
                            .setId(ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, name)))
                            .strength(1.5F).sound(SoundType.WOOD).noOcclusion().pushReaction(PushReaction.DESTROY)));
            TOTEMS.add(items.register(name, () -> new SpiritTotemItem(block.get(), properties.apply(name)
                    .useBlockDescriptionPrefix().rarity(rarity(tier, TOTEM_MULTIPLIERS.length)))));
        }
    }

    private static Rarity rarity(int tier, int tiers) {
        return tier == tiers ? Rarity.EPIC : tier * 2 > tiers ? Rarity.RARE : Rarity.UNCOMMON;
    }

    /** What this player's spirituality recovery is multiplied by right now (1 = no boost). */
    public static float multiplier(Player player) {
        return boost(player, ModEffects.SPIRITUAL_SURGE, POTION_MULTIPLIERS)
                * boost(player, ModEffects.TOTEM_BLESSING, TOTEM_MULTIPLIERS);
    }

    private static float boost(Player player, RegistryObject<MobEffect> effect, float[] multipliers) {
        MobEffectInstance active = player.getEffect(effect.getHolder().orElseThrow());
        return active == null ? 1f : of(multipliers, active.getAmplifier() + 1);
    }

    /** A tier past the end of the list (a /effect with a high amplifier) counts as the strongest. */
    static float of(float[] multipliers, int tier) {
        return multipliers[Math.min(multipliers.length, Math.max(1, tier)) - 1];
    }

    private SpiritBoost() {}
}
