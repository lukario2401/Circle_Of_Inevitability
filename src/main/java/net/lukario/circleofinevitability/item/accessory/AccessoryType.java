package net.lukario.circleofinevitability.item.accessory;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * One accessory slot. Everything about it follows from its id: which items fit (the item tag accessory/&lt;id&gt;), the faint
 * picture in the empty slot (textures/gui/sprites/accessories/slot_&lt;id&gt;.png), its name (the lang key accessory...&lt;id&gt;) and
 * where it is saved on the player.
 */
public record AccessoryType(String id, TagKey<Item> items, Identifier emptyIcon) {

    static AccessoryType of(String id) {
        return new AccessoryType(id,
                TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "accessory/" + id)),
                Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "accessories/slot_" + id));
    }

    public boolean fits(ItemStack stack) {
        return stack.is(items);
    }

    public Component displayName() {
        return Component.translatable("accessory." + CircleOfInevitability.MOD_ID + "." + id);
    }
}
