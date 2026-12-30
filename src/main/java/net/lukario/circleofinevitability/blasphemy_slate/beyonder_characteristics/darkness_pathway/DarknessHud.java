package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.HudRow;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.FxPlaces;
import net.lukario.circleofinevitability.screen.ScreenAnchor;
import net.lukario.circleofinevitability.screen.ScreenImages;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * What the Darkness Pathway puts on somebody's own screen: the sacred emblem over your hotbar (a moon that fills with crimson, five points of light), the black
 * water that rises on the screen of whoever sinks, sleep, dread, the crimson edge when something hunts you. The pictures are in textures/gui/darkness_pathway/,
 * the generator is tools/model_gen/darkness_pathway/icons.py.
 */
public final class DarknessHud {

    private static final String FOLDER = "darkness_pathway/", EMBLEM = "darkness_emblem", VERSES = "darkness_verses", TEETH = "darkness_teeth",
            WATER = "darkness_water_", UNDER = "darkness_under", SIGN = "darkness_tide_sign", VEIL = "darkness_veil_", DANGER = "darkness_danger";
    private static final int MOON = 16, POINT = 10, SMALL = 9;

    /** How far you have come with an authority. The id is the last part of the picture point_&lt;authority&gt;_. */
    public enum Point {
        /** Its key is still shut. */
        DARK,
        /** Its key is open. */
        PALE,
        /** You hold it in part. */
        HALF,
        /** You hold it in full. */
        FULL,
        /** Yours, but somebody stronger near you holds it down. */
        HELD;

        final String id = name().toLowerCase(java.util.Locale.ROOT);

        public static Point of(Authority authority, int sequence) {
            return authority.heldInFullAt(sequence) ? FULL : authority.heldAt(sequence) ? HALF : sequence <= authority.opensAt ? PALE : DARK;
        }
    }

    private DarknessHud() {}

    // =========================
    // The emblem
    // =========================

    /** The moon ('night' 0 to 10) and the five points, over your hearts. Call it when something changes, and after a login. */
    public static void emblem(ServerPlayer player, int night, Function<Authority, Point> points) {
        List<String> row = new ArrayList<>();
        row.add(moon(night) + "@" + MOON);
        for (Authority authority : Authority.values()) row.add(point(authority, points.apply(authority)));
        HudRow.show(player, EMBLEM, POINT, row);
    }

    /** The same by Sequence alone. */
    public static void emblem(ServerPlayer player, int night, int sequence) {
        emblem(player, night, authority -> Point.of(authority, sequence));
    }

    public static void hideEmblem(ServerPlayer player) {
        HudRow.hide(player, EMBLEM);
    }

    /** A picture for HudRow and ScreenImages, 16 x 16. */
    public static String moon(int night) {
        return FOLDER + "moon_" + Math.clamp(night, 0, 10);
    }

    /** 10 x 10. */
    public static String point(Authority authority, Point point) {
        return FOLDER + "point_" + authority.id + "_" + point.id;
    }

    /** 16 x 16: a glass that fills. */
    public static String tide(int tide) {
        return FOLDER + "tide_" + Math.clamp(tide, 0, 10);
    }

    /** While you recite: so many of the poem's lines are said, the others are still pale. 0 and less takes it away. */
    public static void verses(ServerPlayer player, int said, int lines) {
        row(player, VERSES, "verse_", "said", "unsaid", said, lines);
    }

    public static void hideVerses(ServerPlayer player) {
        HudRow.hide(player, VERSES);
    }

    /** Your teeth: so many have a spirit in them. Above 16 it only shows the first 16. */
    public static void teeth(ServerPlayer player, int full, int teeth) {
        row(player, TEETH, "tooth_", "full", "empty", full, Math.min(16, teeth));
    }

    public static void hideTeeth(ServerPlayer player) {
        HudRow.hide(player, TEETH);
    }

    private static void row(ServerPlayer player, String name, String picture, String yes, String no, int so, int many) {
        List<String> row = new ArrayList<>();
        for (int i = 0; i < many; i++) row.add(FOLDER + picture + (i < so ? yes : no));
        HudRow.show(player, name, SMALL, row);
    }

    // =========================
    // Whoever sinks
    // =========================

    /**
     * Black water stands on somebody's own screen as high as their Tide, 0 to 10; 0 takes it away. Call it when it changes: one level fades into the next, so it
     * rises. 'fullScreen' false: only a small glass that fills, beside the crosshair, for a server that wants the view free.
     */
    public static void water(ServerPlayer player, int tide, boolean fullScreen) {
        ScreenImages.hide(player, WATER + "*");
        if (tide <= 0 || fullScreen) ScreenImages.hide(player, SIGN);
        if (tide <= 0) return;
        if (fullScreen) ScreenImages.showFullScreen(player, WATER + Math.min(10, tide), FOLDER + "water_" + Math.min(10, tide), ScreenImages.FOREVER);
        else ScreenImages.show(player, SIGN, tide(tide), ScreenAnchor.CENTER, 22, 0, 16, ScreenImages.FOREVER);
    }

    /** The screen is never black for longer than this. */
    public static final int BLACK_AT_MOST = 40;

    /** They are under, for 'ticks': the screen is black for two seconds at most, then only dark at its edges. 'blackScreen' false: a small sign shows it instead. */
    public static void under(ServerPlayer player, int ticks, boolean blackScreen) {
        if (blackScreen) {
            ScreenImages.showFullScreen(player, UNDER, FOLDER + "under_water", Math.min(ticks, BLACK_AT_MOST));
            if (ticks > BLACK_AT_MOST) dreams(player, ticks);
        } else {
            ScreenImages.show(player, UNDER, FOLDER + "under", ScreenAnchor.CENTER, 0, 34, 32, ticks);
        }
        DarknessSounds.playFor(Eyes.only(player), "a_darkness", 1f, 1f);
    }

    /** They come up. */
    public static void surfaces(ServerPlayer player) {
        ScreenImages.hide(player, UNDER);
        ScreenImages.hide(player, VEIL + "dream");
    }

    // =========================
    // Veils over the whole screen
    // =========================

    /** Somebody's eyes fall shut for a moment: they are pulled into a dream. */
    public static void eyesFallShut(ServerPlayer player, int ticks) {
        veil(player, "eyelids", ticks);
    }

    /** They dream: the edges of what they see are dim. Also for you while you walk in dreams. */
    public static void dreams(ServerPlayer player, int ticks) {
        veil(player, "dream", ticks);
    }

    /** They are in Horror: eyes look out of the dark at the edge of the screen. */
    public static void dread(ServerPlayer player, int ticks) {
        veil(player, "dread", ticks);
    }

    /** They have been erased, or their head has: black fog, through which they can roughly guess where they are. */
    public static void unseeing(ServerPlayer player, int ticks) {
        veil(player, "unseeing", ticks);
    }

    /** The light is wrong: inside the Nightmare World, under a Nation's Misfortune. */
    public static void grey(ServerPlayer player, int ticks) {
        veil(player, "grey", ticks);
    }

    private static void veil(ServerPlayer player, String picture, int ticks) {
        ScreenImages.showFullScreen(player, VEIL + picture, FOLDER + picture, ticks);
    }

    /** All veils at once: they are cleansed, woken, dead. */
    public static void noVeils(ServerPlayer player) {
        ScreenImages.hide(player, VEIL + "*");
    }

    // =========================
    // Small signs
    // =========================

    /** What has happened to somebody, as a small sign under their crosshair for a moment. */
    public enum Sign {
        CALM, HORROR, MISFORTUNE, ERASED, SEEN_THROUGH;

        final String id = name().toLowerCase(java.util.Locale.ROOT);
    }

    public static void sign(ServerPlayer player, Sign sign, int ticks) {
        ScreenImages.show(player, "darkness_sign_" + sign.id, FOLDER + sign.id, ScreenAnchor.CENTER, (sign.ordinal() - 2) * 18, 26, 16, ticks);
    }

    // =========================
    // Feeling for danger
    // =========================

    /** Something hunts you: the edge of your screen turns crimson on that side, with two dull beats only you hear. From above and behind on all sides. */
    public static void danger(ServerPlayer player, Vec3 hunter, int ticks) {
        float side = FxPlaces.side(player, hunter);
        String edge = Math.abs(side) < 20 || Math.abs(side) > 150 ? "all" : side > 0 ? "right" : "left";
        ScreenImages.showFullScreen(player, DANGER, FOLDER + "danger_" + edge, ticks);
        DarknessSounds.playFor(Eyes.only(player), "danger", .8f, 1f);
    }
}
