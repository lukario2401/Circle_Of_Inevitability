package net.lukario.circleofinevitability.client.spirit_forge.station;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;

/**
 * The moving parts of a station (bellows, hammer, cradle, crystals), on top of its block model. Register one with StationParts.set.
 * The minigame itself (gauge, billet, ghost, blade, runes) is drawn by client/spirit_forge/station; where a look draws a part of that
 * too, it says so and the minigame leaves its own out.
 */
public interface StationPart {
    /** Draws it. The pose is the block's: 0..1 blocks, y up, turned so that the station's front is north (-z). Leave it as it was. */
    void submit(StationView view, PoseStack pose, SubmitNodeCollector collector);

    /** Crucible: it draws the metal that melts in the pot. */
    default boolean drawsMelt() { return false; }

    /** Basin: it draws the water. */
    default boolean drawsWater() { return false; }
}
