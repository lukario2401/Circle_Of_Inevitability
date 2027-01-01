package net.lukario.circleofinevitability.client.spirit_forge;

import net.lukario.circleofinevitability.item.spirit_forge.WeaponType;

/**
 * How the forged weapons look: the glow of the vein by Sequence, particles by temper, and the names of the models and of
 * the moving parts that chains may pose. Client only. Spirit Forge, part 2: STUB.
 */
public final class SpiritForgeLooks {
    private SpiritForgeLooks() {}

    /** 0xRRGGBB, by the Sequence of the ingot. */
    public static int veinColour(int sequence) { return 0x9FD8FF; }
    public static String model(WeaponType type) { return type.itemId(); }
}
