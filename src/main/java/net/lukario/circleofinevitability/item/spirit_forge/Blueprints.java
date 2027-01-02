package net.lukario.circleofinevitability.item.spirit_forge;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * The blueprints: spirit_blueprint_dagger, spirit_blueprint_sword, ... A right click on the Spirit Anvil with one chooses the weapon
 * the billet there becomes (station/AnvilBlockEntity). It is not used up.
 *
 * <p>Every WeaponType has one by itself; a new one needs its name in lang, its item model, and a chest to find it in (loot_table/chests).
 */
public final class Blueprints extends Item {

    /** The blueprint of each weapon, by its weapon. */
    public static final Map<WeaponType, RegistryObject<Item>> ITEMS = new EnumMap<>(WeaponType.class);

    private static final String KEY = "circle_of_inevitability_blueprints";

    public static void register(DeferredRegister<Item> items, Function<String, Item.Properties> properties) {
        for (WeaponType weapon : WeaponType.values()) {
            String name = "spirit_blueprint_" + weapon.id();
            ITEMS.put(weapon, items.register(name, () -> new Blueprints(weapon, properties.apply(name).stacksTo(1).rarity(Rarity.UNCOMMON))));
        }
    }

    /** The weapon it teaches. */
    public final WeaponType weapon;

    private Blueprints(WeaponType weapon, Properties properties) {
        super(properties);
        this.weapon = weapon;
    }

    // ---- the item

    private Component weaponName() {
        return Component.translatable("item.circle_of_inevitability." + weapon.itemId());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.translatable("tooltip.circle_of_inevitability.spirit_blueprint.teaches", weaponName()).withStyle(ChatFormatting.GRAY));
        lines.accept(Component.translatable("tooltip.circle_of_inevitability.spirit_blueprint.use").withStyle(ChatFormatting.DARK_GRAY));
    }
}
