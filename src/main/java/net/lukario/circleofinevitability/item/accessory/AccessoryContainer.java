package net.lukario.circleofinevitability.item.accessory;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** What one player wears in the accessory slots, in the order of Accessories.SLOTS. */
public final class AccessoryContainer extends SimpleContainer {

    /** What was worn the last time AccessoryEvents looked (server): copies, as other players see them. */
    final ItemStack[] seen = new ItemStack[Accessories.SLOTS.size()];

    public AccessoryContainer() {
        super(Accessories.SLOTS.size());
        java.util.Arrays.fill(seen, ItemStack.EMPTY);
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    /** Saved by slot id, so slots can be added or reordered without mixing up what players wear. */
    public void save(ValueOutput output) {
        for (int i = 0; i < getContainerSize(); i++) {
            if (!getItem(i).isEmpty()) output.store(Accessories.SLOTS.get(i).id(), ItemStack.CODEC, getItem(i));
        }
    }

    public void load(ValueInput input) {
        for (int i = 0; i < getContainerSize(); i++) {
            setItem(i, input.read(Accessories.SLOTS.get(i).id(), ItemStack.CODEC).orElse(ItemStack.EMPTY));
        }
    }
}
