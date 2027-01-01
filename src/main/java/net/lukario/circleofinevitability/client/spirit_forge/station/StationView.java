package net.lukario.circleofinevitability.client.spirit_forge.station;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * What a StationPart may ask about the station it draws, this frame: everything glides, nothing jumps from tick to tick. Kept for
 * each station and written anew every frame, so do not keep it.
 */
public final class StationView {
    /** spirit_crucible, spirit_anvil, spirit_basin or spirit_altar. */
    public String station = "";
    public BlockPos at = BlockPos.ZERO;
    public Direction facing = Direction.NORTH;
    /** Ticks, counting up evenly (it begins again each hour). */
    public float time;
    /** The game's packed light at the station. */
    public int light;
    /** Of the ingot or piece in it, -1 when there is none, and the colour of its spirit. */
    public int sequence = -1, vein = 0x9FD8FF;
    /** Crucible: how hot the fire is. The others: how hot the piece in them is. 0..1. */
    public float heat;

    // ---- crucible
    public boolean burning;
    /** How far the bellows are pressed (0..1), and how far the metal has melted (0..1). */
    public float pump, melt;

    // ---- anvil
    /** 0 the hammer rests, 1 it is on the metal. */
    public float hammer;

    // ---- basin
    /** 0..3, in between while it rises or falls. */
    public float water;
    public boolean quenching;
    /** How far the blade is turned to the smith's right and toward them, in degrees. */
    public float leanX, leanY;

    // ---- altar
    /** The runes are there (0..1), the light that is in the blade (0..1), and how strongly a rune flares right now (0..1). */
    public float awake, done, flare;
}
