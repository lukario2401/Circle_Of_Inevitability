package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.door.DoorTeleportPlaces;
import net.lukario.circleofinevitability.status.Anchors;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * The anchor of their fate (R, "Set the Anchor", free): the place Eternal Life brings the bearer back to, in any dimension. One for
 * each player, whichever spindle set it; setting it again moves it. It takes firm, safe ground under their feet. A status/Anchors
 * anchor that never runs out: saved with the player, kept through death.
 *
 *   FateAnchor.of(player)          // where it is (null: never set)
 */
public final class FateAnchor {
    static final String NAME = "fate_spindle_anchor";
    /** A hundred years of play: it does not run out. (The end is a long, so nothing overflows.) */
    private static final int FOREVER = Integer.MAX_VALUE;

    private FateAnchor() {}

    public static Anchors.@Nullable Anchor of(Player player) {
        List<Anchors.Anchor> anchors = Anchors.list(player, NAME);
        return anchors.isEmpty() ? null : anchors.getLast();
    }

    static boolean set(ServerPlayer player, ServerLevel sl) {
        Vec3 ground = SafeSpots.groundUnder(sl, player.position(), 1);              // (at the top of a jump: where it began)
        Vec3 at = ground == null ? player.position() : ground;
        if (!holds(player, sl, at)) return refuse(player, "An anchor needs firm ground, with nothing harmful near it.");
        Anchors.Anchor old = of(player);
        if (old != null && old.isIn(sl) && old.at().distanceToSqr(at) < 1) return refuse(player, "Your fate is anchored here already.");
        Anchors.add(player, NAME, sl, at, FOREVER, 1);
        FateSpindleFx.anchorSet(player, at);
        Spells.tell(player, Component.literal("Your fate is anchored: " + placeName(sl, at) + ". If you die, the river brings you back here."));
        return true;
    }

    private static boolean refuse(ServerPlayer player, String why) {
        SpindlePowers.say(player, why);
        FateSpindleFx.fails(player);
        return false;
    }

    /** They fit there, on firm ground, with nothing harmful at, under or beside it. The chunk has to be loaded. */
    static boolean holds(ServerPlayer player, ServerLevel sl, Vec3 at) {
        BlockPos feet = BlockPos.containing(at);
        if (SafeSpots.standSafe(player, sl, feet, at, true)) return true;
        Vec3 ground = SafeSpots.groundUnder(sl, at, 1);                             // a floor of slabs, a carpet over nothing: firm enough
        return ground != null && at.y - ground.y < .01 && sl.getFluidState(feet).isEmpty() && SafeSpots.standSafe(player, sl, feet, at, false);
    }

    /** "Nether 12 64 -30". */
    private static String placeName(ServerLevel sl, Vec3 at) {
        BlockPos feet = BlockPos.containing(at);
        return DoorTeleportPlaces.dimensionName(Anchors.dimensionOf(sl)) + " " + feet.getX() + " " + feet.getY() + " " + feet.getZ();
    }

    /** Once a second for a bearer: near it, they see it. */
    static void beat(ServerPlayer player) {
        Anchors.Anchor anchor = of(player);
        if (anchor != null && anchor.isIn(player.level()) && anchor.at().distanceTo(player.position()) <= SpindleTuning.ANCHOR_SEEN_RANGE)
            FateSpindleFx.anchorBeat(player, anchor.at());
    }
}
