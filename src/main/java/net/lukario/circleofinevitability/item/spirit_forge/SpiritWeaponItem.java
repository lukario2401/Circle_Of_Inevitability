package net.lukario.circleofinevitability.item.spirit_forge;

import net.minecraft.world.item.Item;

/** One of the six spirit weapons. STUB, part 1. */
public class SpiritWeaponItem extends Item {
    private final WeaponType type;
    public SpiritWeaponItem(WeaponType type, Properties properties) { super(properties); this.type = type; }
    public WeaponType type() { return type; }
}
