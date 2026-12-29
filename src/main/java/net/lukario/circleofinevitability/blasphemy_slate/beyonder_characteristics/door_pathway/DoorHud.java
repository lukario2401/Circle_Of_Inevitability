package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.HudRow;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.screen.ScreenAnchor;
import net.lukario.circleofinevitability.screen.ScreenImages;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.function.Function;

/**
 * What the Door Pathway puts on a player's own screen: the seven stars over the hotbar and the glint of Premonition. The pictures of its lists and of the
 * book are in textures/gui/ability_menus/door_pathway/ and textures/gui/door_pathway/.
 */
public final class DoorHud {

    private static final String STARS = "door_stars", GLINT = "door_premonition";
    private static final int STAR = 11, GLINT_SIZE = 32;

    /** How far you have come with an authority. The id is the last part of the picture star_&lt;authority&gt;_. */
    public enum Star {
        /** Not begun. */
        DARK,
        /** You have an ability of it. */
        PALE,
        /** It is yours: you hold the authority. */
        BRIGHT;

        final String id = name().toLowerCase(java.util.Locale.ROOT);
    }

    private DoorHud() {}

    /** The seven stars. Call it when something changes, and after a login. */
    public static void stars(ServerPlayer player, Function<Authority, Star> star) {
        HudRow.show(player, STARS, STAR, Arrays.stream(Authority.values()).map(authority -> picture(authority, star.apply(authority))).toList());
    }

    /** The same by Sequence alone: bright from heldFrom on, pale before it. 'begun' says which authorities have an ability at all. */
    public static void stars(ServerPlayer player, int sequence, java.util.Set<Authority> begun) {
        stars(player, authority -> authority.heldAt(sequence) ? Star.BRIGHT : begun.contains(authority) ? Star.PALE : Star.DARK);
    }

    /** You see your own locks when another Door Beyonder works on you: bright is open, dark is shut. Instead of the stars, until stars(...) is called again. */
    public static void locks(ServerPlayer player, java.util.Set<Authority> open) {
        stars(player, authority -> open.contains(authority) ? Star.BRIGHT : Star.DARK);
    }

    public static void hideStars(ServerPlayer player) {
        HudRow.hide(player, STARS);
    }

    /** A picture for HudRow and ScreenImages, 11 x 11. */
    public static String picture(Authority authority, Star star) {
        return "door_pathway/star_" + authority.id + "_" + star.id;
    }

    /** Premonition: a star glints at the edge of the screen, on the side a blow will come from, with a high note only they hear. */
    public static void premonition(ServerPlayer player, Vec3 from, int ticks) {
        Vec3 way = from.subtract(player.getEyePosition());
        float side = Mth.wrapDegrees((float) Math.toDegrees(Mth.atan2(-way.x, way.z)) - player.getYRot());
        float up = (float) Math.toDegrees(Mth.atan2(way.y, way.horizontalDistance()));
        if (up > 55) glint(player, ScreenAnchor.TOP, 0, 14, ticks);
        else if (Math.abs(side) <= 45) glint(player, ScreenAnchor.TOP, (int) (side * 3), 14, ticks);
        else if (Math.abs(side) >= 135) glint(player, ScreenAnchor.BOTTOM, 0, -64, ticks);
        else glint(player, side > 0 ? ScreenAnchor.RIGHT : ScreenAnchor.LEFT, side > 0 ? -12 : 12, (int) ((Math.abs(side) - 90) * 1.2), ticks);
        DoorSounds.playFor(Eyes.only(player), "premonition", .7f, 1f);
    }

    private static void glint(ServerPlayer player, ScreenAnchor anchor, int x, int y, int ticks) {
        ScreenImages.show(player, GLINT, "door_pathway/premonition", anchor, x, y, GLINT_SIZE, ticks);
    }
}
