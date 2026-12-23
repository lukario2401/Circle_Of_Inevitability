package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.observer;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Painting;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Scrolls;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/**
 * The Gallery: folding and unfolding Paintings (ObserverGallery, status/Scrolls pouches).
 * Registered through ObserverGameTests.FUNCTIONS. Run: ./gradlew runGameTestServer -PobserverTests
 * Each test also needs its JSON in data/circle_of_inevitability/test_instance/ (copy observer_phase.json).
 */
final class ObserverGalleryGameTests {

    private ObserverGalleryGameTests() {}

    /** Called once from ObserverGameTests' static block. */
    static void register(DeferredRegister<Consumer<GameTestHelper>> functions) {
        functions.register("observer_gallery_fold", () -> ObserverGalleryGameTests::fold);
        functions.register("observer_gallery_unfold", () -> ObserverGalleryGameTests::unfold);
        functions.register("observer_gallery_full", () -> ObserverGalleryGameTests::full);
        functions.register("observer_gallery_others", () -> ObserverGalleryGameTests::others);
        functions.register("observer_gallery_pouches", () -> ObserverGalleryGameTests::pouches);
    }

    private static final String RIOT = ObserverGallery.FOLDED + ObserverCanvas.RIOT_KIND.key();
    private static final String ITCHING = ObserverGallery.FOLDED + ObserverCanvas.ITCHING_KIND.key();
    /** How far in front the test canvases hang: inside the 3x3x3 test space (the walls around it would block the aim). */
    private static final double AHEAD = 1.2;

    /** A Sublunary Eye facing +z, its Gallery emptied when the test ends. */
    private static ServerPlayer painter(GameTestHelper h, int sequence) {
        ServerPlayer p = ObserverGameTests.player(h, sequence);
        p.setYRot(0f);
        p.setXRot(0f);
        h.addCleanup(ok -> ObserverGallery.GALLERY.clear(p));
        return p;
    }

    /** Hangs one of 'kind' painted by 'owner' 'ahead' blocks in front of 'viewer', facing it, and aims 'viewer' at it. */
    private static Painting.Hung hangBefore(GameTestHelper h, ServerPlayer owner, ServerPlayer viewer, ObserverCanvas.Kind kind,
                                            double ahead) {
        Vec3 at = viewer.getEyePosition().add(0, 0, ahead);
        Painting.Hung hung = kind.hanger().hang(owner, h.getLevel(), new ObserverCanvas.Spot(at, new Vec3(0, 0, -1)), 1f, 0, 0);
        aim(viewer, at);
        return hung;
    }

    private static void aim(ServerPlayer p, Vec3 at) {
        p.lookAt(EntityAnchorArgument.Anchor.EYES, at);
    }

    private static AbilityWheel.Result cast(ServerPlayer p, String key) {
        return Observer.CANVAS.cast(p, Observer.CANVAS.entry(key), false);
    }

    /** Aimed at your own canvas, any Canvas entry folds it into the Gallery: free, whole, with its life noted. */
    private static void fold(GameTestHelper h) {
        ServerPlayer p = painter(h, 7);
        Painting.Hung riot = hangBefore(h, p, p, ObserverCanvas.RIOT_KIND, AHEAD);
        h.assertTrue(riot != null && ObserverGallery.foldTarget(p) == riot, "The canvas in the crosshair is the one to fold");
        h.assertTrue(ObserverGallery.freeCast(p, ObserverCanvas.ITCHING_KIND), "Folding is free");
        SoulCore.setSpiritualityQuietly(p, 0f);
        h.assertTrue(cast(p, "itching_house") == AbilityWheel.Result.FREE, "Any Canvas entry folds it, with no spirituality");
        h.assertTrue(riot.isOver() && riot.wasTakenDown(), "Taken down whole, not faded");
        h.assertTrue(Painting.of(p, ObserverCanvas.RIOT_KIND.hungKind()).isEmpty(), "Off the wall");
        h.assertTrue(ObserverCanvas.hanging(riot) == null, "Forgotten as a hung canvas");
        List<Scrolls.Entry> gallery = ObserverGallery.GALLERY.entries(p);
        h.assertTrue(gallery.size() == 1 && gallery.getFirst().key().equals(RIOT), "Into the Gallery: " + gallery);
        h.assertTrue(gallery.getFirst().note().equals("0/" + ObserverCanvas.HANG_TICKS), "Its life is noted: " + gallery.getFirst().note());
        h.assertTrue(SoulCore.getSpirituality(p) < 1f, "Nothing was paid");
        h.assertTrue(ObserverGallery.folded(p, ObserverCanvas.RIOT_KIND) == 1 && ObserverGallery.folded(p, ObserverCanvas.ITCHING_KIND) == 0,
                "Counted by kind");
        h.assertTrue(ObserverGallery.line(p, ObserverCanvas.RIOT_KIND).contains("holds 1"), "The wheel says how many are folded");
        h.succeed();
    }

    /** A folded Painting unfolds at once, free, with the age it had (its power fades no further than it had). */
    private static void unfold(GameTestHelper h) {
        ServerPlayer p = painter(h, 7);
        p.setXRot(-90f);                                                        // up at the sky: it hangs in the air, far off
        ObserverGallery.GALLERY.add(p, RIOT, "300/" + ObserverCanvas.HANG_TICKS, ObserverGallery.GALLERY_SIZE);
        SoulCore.setSpiritualityQuietly(p, 0f);
        h.assertTrue(ObserverGallery.freeCast(p, ObserverCanvas.RIOT_KIND), "Unfolding is free");
        h.assertTrue(!ObserverGallery.freeCast(p, ObserverCanvas.ITCHING_KIND), "Nothing of that kind to unfold");
        h.assertTrue(cast(p, "riot_of_colours") == AbilityWheel.Result.FREE, "Unfolded with no spirituality");
        List<Painting.Hung> hung = Painting.of(p, ObserverCanvas.RIOT_KIND.hungKind());
        h.assertTrue(hung.size() == 1, "It hangs at once, with no painting: " + hung.size());
        Painting.Hung riot = hung.getFirst();
        h.assertTrue(riot.age() == 300 && riot.ticksLeft() == ObserverCanvas.HANG_TICKS - 300, "The life it had left: " + riot.ticksLeft());
        h.assertTrue(riot.power() < 1f && riot.power() > 1f - Painting.FADE, "As faded as when it was folded: " + riot.power());
        h.assertTrue(ObserverCanvas.hanging(riot) != null, "Drawn on the wall");
        h.assertTrue(ObserverGallery.GALLERY.size(p) == 0, "Out of the Gallery");
        h.assertTrue(cast(p, "itching_house") == AbilityWheel.Result.REFUSED, "Painting a new one still costs");
        h.succeed();
    }

    /** A full Gallery folds nothing more of yours (the canvas stays); unfolding makes room. */
    private static void full(GameTestHelper h) {
        ServerPlayer p = painter(h, 7);
        for (int i = 0; i < ObserverGallery.GALLERY_SIZE; i++) {
            ObserverGallery.GALLERY.add(p, ITCHING, "0/" + ObserverCanvas.HANG_TICKS, ObserverGallery.GALLERY_SIZE);
        }
        Painting.Hung riot = hangBefore(h, p, p, ObserverCanvas.RIOT_KIND, AHEAD);
        h.assertTrue(cast(p, "riot_of_colours") == AbilityWheel.Result.REFUSED, "Full: refused");
        h.assertTrue(!riot.isOver() && ObserverGallery.GALLERY.size(p) == ObserverGallery.GALLERY_SIZE, "The canvas stays, the Gallery holds 3");
        p.setXRot(-90f);
        h.assertTrue(cast(p, "itching_house") == AbilityWheel.Result.FREE && ObserverGallery.GALLERY.size(p) == 2, "Unfolded one");
        aim(p, riot.spot());
        h.assertTrue(ObserverGallery.foldTarget(p) == riot, "Aimed at the Riot again");
        h.assertTrue(cast(p, "golden_sun") == AbilityWheel.Result.FREE && riot.isOver()
                && ObserverGallery.folded(p, ObserverCanvas.RIOT_KIND) == 1, "Room again: folded");
        h.succeed();
    }

    /**
     * Another Sublunary Eye Beyonder's canvas folds too: kept if you could paint it, otherwise only folded away. One painted from
     * Dimensional Shadow (2) or higher only its painter can fold.
     */
    private static void others(GameTestHelper h) {
        ServerPlayer p = painter(h, 7);
        ServerPlayer rival = painter(h, 7);
        Painting.Hung itching = hangBefore(h, rival, p, ObserverCanvas.ITCHING_KIND, AHEAD);
        h.assertTrue(ObserverGallery.foldTarget(p) == itching, "Anyone's canvas can be aimed at");
        h.assertTrue(cast(p, "riot_of_colours") == AbilityWheel.Result.FREE && itching.isOver(), "Folded away from its painter");
        h.assertTrue(ObserverGallery.folded(p, ObserverCanvas.ITCHING_KIND) == 1, "Kept: you paint it too");
        h.assertTrue(ObserverGallery.GALLERY.size(rival) == 0, "Not given back to its painter");

        ServerPlayer elder = painter(h, 6);
        Painting.Hung fist = hangBefore(h, elder, p, ObserverCanvas.FIST_KIND, AHEAD);
        h.assertTrue(fist != null && cast(p, "riot_of_colours") == AbilityWheel.Result.FREE && fist.isOver(), "Folded away");
        h.assertTrue(ObserverGallery.folded(p, ObserverCanvas.FIST_KIND) == 0 && ObserverGallery.GALLERY.size(p) == 1,
                "Beyond a Painter: not kept");

        ServerPlayer shadow = painter(h, 2);
        Painting.Hung sun = hangBefore(h, shadow, p, ObserverCanvas.SUN_KIND, AHEAD);
        h.assertTrue(sun != null && ObserverGallery.foldTarget(p) == sun, "Aimed at a Dimensional Shadow's canvas");
        h.assertTrue(cast(p, "riot_of_colours") == AbilityWheel.Result.REFUSED && !sun.isOver(), "Only its painter can fold it");
        aim(shadow, sun.spot());                                                // it stands where you stand
        h.assertTrue(ObserverGallery.foldTarget(shadow) == sun && ObserverGallery.fold(shadow, h.getLevel(), sun) == AbilityWheel.Result.FREE
                && sun.isOver() && ObserverGallery.folded(shadow, ObserverCanvas.SUN_KIND) == 1, "Its painter folds it");
        h.succeed();
    }

    /** Named pouches keep apart from the plain one, save with notes, skip unknown kinds and read as scrolls. */
    private static void pouches(GameTestHelper h) {
        ServerPlayer p = painter(h, 7);
        h.addCleanup(ok -> Scrolls.clear(p));
        h.assertTrue(Scrolls.pouch(ObserverGallery.POUCH) == ObserverGallery.GALLERY, "One pouch per name");
        Scrolls.register("observer_test_scroll", "Test Scroll", 0, (reader, sl, power) -> true);
        Scrolls.add(p, "observer_test_scroll", 3);
        ObserverGallery.GALLERY.add(p, RIOT, "120/900", ObserverGallery.GALLERY_SIZE);
        h.assertTrue(Scrolls.size(p) == 1 && ObserverGallery.GALLERY.size(p) == 1, "Kept apart");
        String saved = p.getPersistentData().getStringOr("circle_of_inevitability_scrolls_" + ObserverGallery.POUCH, "");
        h.assertTrue(saved.equals(RIOT + "|120/900"), "Saved with its note: " + saved);

        p.getPersistentData().putString("circle_of_inevitability_scrolls_" + ObserverGallery.POUCH,
                "no_such_scroll|1/2," + RIOT + "|120/900," + ITCHING);
        List<Scrolls.Entry> entries = ObserverGallery.GALLERY.entries(p);
        h.assertTrue(entries.size() == 2 && entries.get(1).note().isEmpty(), "Unknown kinds are left out: " + entries);

        Scrolls.Entry taken = ObserverGallery.GALLERY.take(p, ITCHING);
        h.assertTrue(taken != null && ObserverGallery.GALLERY.size(p) == 1, "Taken by kind");
        ObserverGallery.GALLERY.putBack(p, taken);
        h.assertTrue(ObserverGallery.GALLERY.keys(p).getFirst().equals(ITCHING), "Put back in front");
        Scrolls.Entry dropped = ObserverGallery.GALLERY.add(p, RIOT, "0/900", 2);
        h.assertTrue(dropped != null && dropped.key().equals(ITCHING) && ObserverGallery.GALLERY.size(p) == 2, "Full: the oldest drops");

        Scrolls.Kind kind = Scrolls.kind(RIOT);
        h.assertTrue(kind != null && kind.spell().cast(p, h.getLevel(), 1f)
                && Painting.of(p, ObserverCanvas.RIOT_KIND.hungKind()).size() == 1, "Read as a scroll, it hangs a fresh one");
        ObserverGallery.GALLERY.clear(p);
        h.assertTrue(ObserverGallery.GALLERY.size(p) == 0 && Scrolls.size(p) == 1, "Cleared alone");
        h.succeed();
    }
}
