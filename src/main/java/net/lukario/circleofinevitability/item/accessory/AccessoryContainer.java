package net.lukario.circleofinevitability.item.accessory;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** What one player wears in the accessory slots, in the order of Accessories.SLOTS. */
public final class AccessoryContainer extends SimpleContainer {

    /** What was worn the last time AccessoryEvents looked (server): copies, as other players see them. */
    final ItemStack[] seen = new ItemStack[Accessories.SLOTS.size()];

    private static final int OWN = 1, OF_OTHERS = 4;
    /** Which accessories this player does not want to see (OWN, OF_OTHERS), and what their client was told last (server; -1: tell it again). */
    private int hidden;
    int hiddenSeen;

    public AccessoryContainer() {
        super(Accessories.SLOTS.size());
        java.util.Arrays.fill(seen, ItemStack.EMPTY);
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    /** This player does not see accessories: their own, or those of others. Only their own view; ask client/accessory/AccessoryLooks. */
    public boolean isHidden(boolean ofOthers) {
        return (hidden & (ofOthers ? OF_OTHERS : OWN)) != 0;
    }

    public void hide(boolean ofOthers, boolean hide) {
        int bit = ofOthers ? OF_OTHERS : OWN;
        hidden = hide ? hidden | bit : hidden & ~bit;
    }

    /** Both choices as one number, for saving and sending. */
    public int hidden() {
        return hidden;
    }

    public void setHidden(int hidden) {
        this.hidden = hidden;
    }

    /** Saved by slot id, so slots can be added or reordered without mixing up what players wear. */
    public void save(ValueOutput output) {
        if (hidden != 0) output.putInt("coi_hidden", hidden);
        for (int i = 0; i < getContainerSize(); i++) {
            if (!getItem(i).isEmpty()) output.store(Accessories.SLOTS.get(i).id(), ItemStack.CODEC, getItem(i));
        }
    }

    public void load(ValueInput input) {
        hidden = input.getIntOr("coi_hidden", 0);
        for (int i = 0; i < getContainerSize(); i++) {
            setItem(i, input.read(Accessories.SLOTS.get(i).id(), ItemStack.CODEC).orElse(ItemStack.EMPTY));
        }
    }
}
