package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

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
 * What the Fool Pathway puts on somebody's own screen: the emblem over your hotbar (an eye without a pupil, nine lines round it), the next card in the corner,
 * what is in your sleeve, your Wishes, the bill that waits behind the Smile; and for whoever is fooled their own five eyes and all that happens before them.
 * The pictures are in textures/gui/fool_pathway/, the generator is tools/model_gen/fool_pathway/icons.py.
 */
public final class FoolHud {

    private static final String FOLDER = "fool_pathway/", EMBLEM = "fool_emblem", SLEEVE = "fool_sleeve", WISHES = "fool_wishes", WORMS = "fool_worms", LIVES = "fool_lives",
            EYES = "fool_eyes", CARD = "fool_card_", BILL = "fool_bill", VEIL = "fool_veil_", SIGN = "fool_sign_", MIRACLE = "fool_miracle_", DANGER = "fool_danger", THINK = "fool_think";
    private static final int EYE = 16, POINT = 10, SMALL = 9;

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
            return authority.heldInFullAt(sequence) ? FULL : authority.heldAt(sequence) ? HALF : authority.openAt(sequence) ? PALE : DARK;
        }
    }

    private FoolHud() {}

    // =========================
    // The emblem
    // =========================

    /** The eye and the nine lines, over your hearts. Call it when something changes, and after a login. */
    public static void emblem(ServerPlayer player, Function<Authority, Point> points) {
        List<String> row = new ArrayList<>();
        row.add(FOLDER + "emblem@" + EYE);
        for (Authority authority : Authority.values()) row.add(point(authority, points.apply(authority)));
        HudRow.show(player, EMBLEM, POINT, row);
    }

    /** The same by Sequence alone. */
    public static void emblem(ServerPlayer player, int sequence) {
        emblem(player, authority -> Point.of(authority, sequence));
    }

    public static void hideEmblem(ServerPlayer player) {
        HudRow.hide(player, EMBLEM);
    }

    /** 10 x 10. */
    public static String point(Authority authority, Point point) {
        return FOLDER + "point_" + authority.id + "_" + point.id;
    }

    // =========================
    // What you have on you
    // =========================

    /** The next card, face up in the corner of your screen, and from Sequence 7 on the one after it, smaller (null: none). */
    public static void nextCards(ServerPlayer player, CardsFx.Card first, CardsFx.Card second) {
        card(player, 1, first == null ? null : first.icon(), 32, 8);
        card(player, 2, second == null ? null : second.icon(), 22, 44);
    }

    /** Your deck is empty and shuffles itself. */
    public static void deckEmpty(ServerPlayer player) {
        card(player, 1, "ability_menus/fool_pathway/deck_empty", 32, 8);
        card(player, 2, null, 0, 0);
    }

    public static void hideCards(ServerPlayer player) {
        ScreenImages.hide(player, CARD + "*");
    }

    private static void card(ServerPlayer player, int number, String picture, int size, int fromTheEdge) {
        if (picture == null) ScreenImages.hide(player, CARD + number);
        else ScreenImages.show(player, CARD + number, picture, ScreenAnchor.BOTTOM_RIGHT, -fromTheEdge, -8, size, ScreenImages.FOREVER);
    }

    /** The two miracles you can choose from: a tap takes the first, holding the key the second. */
    public static void nextMiracles(ServerPlayer player, MysteriesFx.Miracle first, MysteriesFx.Miracle second) {
        ScreenImages.show(player, MIRACLE + 1, "ability_menus/fool_pathway/miracle_" + first.id, ScreenAnchor.BOTTOM_RIGHT, -8, -48, 32, ScreenImages.FOREVER);
        ScreenImages.show(player, MIRACLE + 2, "ability_menus/fool_pathway/miracle_" + second.id, ScreenAnchor.BOTTOM_RIGHT, -44, -48, 22, ScreenImages.FOREVER);
    }

    public static void hideMiracles(ServerPlayer player) { ScreenImages.hide(player, MIRACLE + "*"); }

    /** The Paper Figurines in your sleeve: 'full' of them are there, 'holds' fit in. */
    public static void sleeve(ServerPlayer player, int full, int holds) {
        row(player, SLEEVE, "figurine_full", "figurine_empty", full, Math.min(16, holds));
    }

    public static void hideSleeve(ServerPlayer player) {
        HudRow.hide(player, SLEEVE);
    }

    /** The Wishes you have earned, as small stars. 'holds' is 9, 18 or 36: above 18 each star stands for two. */
    public static void wishes(ServerPlayer player, int earned, int holds) {
        int worth = holds > 18 ? 2 : 1;
        row(player, WISHES, "wish_full", "wish_empty", (earned + worth - 1) / worth, holds / worth);
    }

    public static void hideWishes(ServerPlayer player) {
        HudRow.hide(player, WISHES);
    }

    /** Your Worms of Spirit: so many are still with you, 'all' you have to give. */
    public static void worms(ServerPlayer player, int free, int all) {
        row(player, WORMS, "worm_free", "worm_out", free, Math.min(20, all));
    }

    public static void hideWorms(ServerPlayer player) {
        HudRow.hide(player, WORMS);
    }

    /** How often you can still get up from the dead. */
    public static void lives(ServerPlayer player, int left, int all) {
        row(player, LIVES, "life_left", "life_gone", left, all);
    }

    public static void hideLives(ServerPlayer player) {
        HudRow.hide(player, LIVES);
    }

    private static void row(ServerPlayer player, String name, String yes, String no, int so, int many) {
        List<String> row = new ArrayList<>();
        for (int i = 0; i < many; i++) row.add(FOLDER + (i < so ? yes : no));
        HudRow.show(player, name, SMALL, row);
    }

    /** The bill that waits behind your Smile: 'part' of your full health (0 to 1) that you will have to pay. */
    public static void bill(ServerPlayer player, double part) {
        ScreenImages.show(player, BILL, bill(part), ScreenAnchor.CENTER, 0, 30, 24, ScreenImages.FOREVER);
    }

    /** 16 x 16: longer with every tenth, red when it could kill you. */
    public static String bill(double part) {
        return FOLDER + "bill_" + Math.clamp(Math.round(part * 10), 0, 10);
    }

    public static void hideBill(ServerPlayer player) {
        ScreenImages.hide(player, BILL);
    }

    // =========================
    // Whoever is fooled
    // =========================

    /** Their own five eyes, 'shut' of them closed: for whoever stands still and looks. */
    public static void ownEyes(ServerPlayer fooled, int shut) {
        List<String> row = new ArrayList<>();
        for (int i = 0; i < 5; i++) row.add(FOLDER + (i < shut ? "eye_shut" : "eye_open"));
        HudRow.show(fooled, EYES, 12, row);
    }

    public static void hideOwnEyes(ServerPlayer fooled) {
        HudRow.hide(fooled, EYES);
        ScreenImages.hide(fooled, THINK);
    }

    /** "Something is wrong. Stand still and think.": the sign beside that line. The words are a message in the chat or over the hotbar, not a picture. */
    public static void think(ServerPlayer fooled, int ticks) {
        ScreenImages.show(fooled, THINK, FOLDER + "think", ScreenAnchor.CENTER, 0, -34, 24, ticks);
        FoolSounds.playFor(Eyes.only(fooled), "thinks", .7f, 1f);
    }

    /** What lies over somebody's whole screen for a while. */
    public enum Veil {
        /** They dream, or slip into somebody else's eyes: two lids with stitches. */
        EYELIDS,
        /** Something is wrong here. */
        WRONG,
        /** Velvet at both sides: inside the Curtain, on the stage. */
        VELVET,
        /** One moment of white: before a miracle. */
        FLASH,
        /** They are a star, or look into one. */
        STAR,
        /** Their threads are in somebody else's hand. */
        STRINGS,
        /** They stand in the past. */
        PAST,
        /** Their face is gone, and their eyes with it. */
        BLANK,
        /** In the gray fog. */
        FOG,
        /** In fog and frost: they do not see farther than 3 blocks. */
        FOG_THICK;

        final String id = name().toLowerCase(java.util.Locale.ROOT);
    }

    public static void veil(ServerPlayer player, Veil veil, int ticks) {
        ScreenImages.showFullScreen(player, VEIL + veil.id, FOLDER + veil.id, ticks);
    }

    public static void noVeil(ServerPlayer player, Veil veil) {
        ScreenImages.hide(player, VEIL + veil.id);
    }

    /** All veils at once: they are cleansed, woken, dead. */
    public static void noVeils(ServerPlayer player) {
        ScreenImages.hide(player, VEIL + "*");
    }

    /** What is true of somebody right now, as a small sign under their crosshair for as long as it lasts. */
    public enum Sign {
        /** Nothing hurts you while you smile. */
        LAUGHING,
        /** Nobody pays attention to you. */
        UNSEEN,
        /** You are in a gap in history. */
        IN_THE_FOG,
        /** The you of yesterday stands behind you. */
        YESTERDAY_LEFT,
        /** You steer a puppet, or are one. */
        PUPPET,
        /** You are taking somebody's threads. */
        THREADS_HELD,
        /** Somebody believes one of your Lies. */
        BELIEVED;

        final String id = name().toLowerCase(java.util.Locale.ROOT);
    }

    public static void sign(ServerPlayer player, Sign sign, int ticks) {
        ScreenImages.show(player, SIGN + sign.id, FOLDER + sign.id, ScreenAnchor.CENTER, (sign.ordinal() - 3) * 18, 26, 16, ticks);
    }

    public static void noSign(ServerPlayer player, Sign sign) {
        ScreenImages.hide(player, SIGN + sign.id);
    }

    // =========================
    // Feeling for danger
    // =========================

    /** Something is about to hit you: the edge of your screen turns yellow on that side, and only you hear it. From ahead and behind on all sides. */
    public static void danger(ServerPlayer player, Vec3 from, int ticks) {
        float side = FxPlaces.side(player, from);
        String edge = Math.abs(side) < 20 || Math.abs(side) > 150 ? "all" : side > 0 ? "right" : "left";
        ScreenImages.showFullScreen(player, DANGER, FOLDER + "danger_" + edge, ticks);
        FoolSounds.playFor(Eyes.only(player), "danger", .8f, 1f);
    }

    /** For what has no side, a trap or a deep fall: a small sign in the middle. */
    public static void danger(ServerPlayer player, int ticks) {
        ScreenImages.show(player, DANGER + "_mark", FOLDER + "danger_mark", ScreenAnchor.CENTER, 0, -30, 16, ticks);
        FoolSounds.playFor(Eyes.only(player), "danger", .8f, 1.1f);
    }
}
