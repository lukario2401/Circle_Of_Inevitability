package net.lukario.circleofinevitability.item.accessory;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** What one player wears in the accessory slots, in the order of Accessories.SLOTS. */
public final class AccessoryContainer extends SimpleContainer {

    /** What was worn the last time AccessoryEvents looked (server): copies, as other players see them. */
    final ItemStack[] seen = new ItemStack[Accessories.SLOTS.size()];

    private static final int FROM_SELF = 1, FROM_OTHERS = 2;
    /** Whom these are hidden from (FROM_...), and what the clients were told last (server; -1: tell them again). */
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

    /** They are worn but not drawn: in the wearer's own view, or for everyone else. */
    public boolean isHidden(boolean fromOthers) {
        return (hidden & (fromOthers ? FROM_OTHERS : FROM_SELF)) != 0;
    }

    public void hide(boolean fromOthers, boolean hide) {
        int bit = fromOthers ? FROM_OTHERS : FROM_SELF;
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
