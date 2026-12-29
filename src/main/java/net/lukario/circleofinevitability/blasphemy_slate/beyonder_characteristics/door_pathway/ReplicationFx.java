package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorLook.*;

/**
 * Key 4: Replication. The book, its pages and the pen, the states, pale people, scenes and borrowed authorities. Visual only.
 */
public final class ReplicationFx {

    /** How large the book is before you: large enough to see it, small enough to see past it. */
    private static final float BOOK = .42f;

    private ReplicationFx() {}

    /** The pages of the book: what they hold decides their colour. The id is the last part of the model page_ and the picture page_ (textures/gui/door_pathway). */
    public enum Page {
        WHITE("white", "White", 0xFFF3EFE2), YELLOW("yellow", "Yellow", 0xFFE8C878), BROWN("brown", "Brown", 0xFFA8794A), BLACK("black", "Black", 0xFF3A3348);

        public final String id, title;
        public final int argb;

        Page(String id, String title, int argb) {
            this.id = id;
            this.title = title;
            this.argb = argb;
        }
    }

    private static Vec3 bookSpot(LivingEntity who) {
        return who.position().add(ahead(who.getYRot(), 1.25)).add(0, who.getBbHeight() * .55, 0);
    }

    /** Record: the book opens before you and the pen waits, for 'ticks'. */
    public static void records(Eyes eyes, LivingEntity who, int ticks, String tag) {
        Vec3 offset = bookSpot(who).subtract(who.position());
        eyes.on(SHELF.of("book").scale(BOOK).lifetime(ticks).fade(2, 6).tag(tag).key(0, pose().frame(0)).key(8, pose().frame(3), Ease.OUT).swings(10).loopFrom(8, 3, 4), who, offset, who.getYRot() + 180f);
        eyes.on(SHELF.living("pen", ticks, 3).scale(BOOK).delay(6).tag(tag), who, offset.add(0, .08, 0), who.getYRot() + 180f);
        DoorSounds.play(eyes, bookSpot(who), "book_opens", 1f, 1f);
    }

    /** The page has flown from the caster of a power to your book at this tick. */
    public static final int PAGE_ARRIVES = 12;

    /** "I came, I saw, I recorded": the page flies from 'from' to the book, and a stamp comes down on it. */
    public static void recorded(Eyes eyes, LivingEntity who, Vec3 from, Page page) {
        Vec3 to = bookSpot(who);
        eyes.facing(SHELF.living("page_flies", PAGE_ARRIVES + 2, 3).color(page == Page.WHITE ? 0xFFFFFFFF : page.argb).key(PAGE_ARRIVES, pose().forward((float) from.distanceTo(to)), Ease.IN_OUT), from, to.subtract(from));
        eyes.later(PAGE_ARRIVES, () -> {
            eyes.at(SHELF.run("recorded", 24).scale(BOOK), to.add(0, .1, 0), who.getYRot() + 180f);
            eyes.burst(PAGE, to, 5, .03, .08);
            eyes.burst(INK_DROP, to, 6, .04, .1);
            DoorSounds.play(eyes, to, "recorded", 1f, 1f);
        });
        DoorSounds.play(eyes, to, "pen", .9f, 1f);
    }

    /** The power was too strong to keep: the page tears. */
    public static void recordFails(Eyes eyes, LivingEntity who) {
        eyes.at(SHELF.run("record_fails", 24).scale(.5f), bookSpot(who).add(0, .6, 0), who.getYRot() + 180f);
        eyes.burst(INK_DROP, bookSpot(who).add(0, .6, 0), 12, .04, .12);
        DoorSounds.play(eyes, bookSpot(who), "record_fails", 1f, 1f);
    }

    /** The book shuts and is gone. */
    public static void bookShuts(Eyes eyes, LivingEntity who, String tag) {
        eyes.clear(who, tag);
        eyes.at(SHELF.back("book", 10).scale(BOOK), bookSpot(who), who.getYRot() + 180f);
        DoorSounds.play(eyes, bookSpot(who), "replication", .8f, .9f);
    }

    /** You choose a page: the book hangs wide open before you, three signs over it. */
    public static void bookFloats(Eyes eyes, LivingEntity who, int ticks, String tag) {
        eyes.on(SHELF.living("book_floats", ticks, 12).scale(BOOK).tag(tag), who, bookSpot(who).subtract(who.position()), who.getYRot() + 180f);
        DoorSounds.play(eyes, bookSpot(who), "book_opens", .8f, 1.1f);
    }

    /** The power is given back at this tick. */
    public static final int PAGE_READ = 7;

    /** Read a Page: a broad leaf swings over before you. 'burns': it was the last reading, and it burns away in the air. */
    public static void readPage(Eyes eyes, LivingEntity who, Page page, boolean burns) {
        Vec3 at = bookSpot(who);
        eyes.at(SHELF.run("page_turns", PAGE_READ + 5).scale(.55f), at, who.getYRot() + 180f);
        eyes.burst(PAGE.color(page.argb), at, 4, .02, .06);
        DoorSounds.play(eyes, at, "replication", 1f, 1f);
        if (burns) eyes.later(PAGE_READ, () -> pageBurns(eyes, at.add(0, .5, 0), who.getYRot() + 180f, page));
    }

    /** A page is spent. */
    public static void pageBurns(Eyes eyes, Vec3 at, float yaw, Page page) {
        eyes.at(SHELF.run("page_burns", 22).color(page == Page.WHITE ? 0xFFFFFFFF : page.argb).key(20, pose().up(.35f)), at, yaw);
        eyes.burst(EMBER, at, 8, .02, .06);
        DoorSounds.play(eyes, at, "page_burns", .8f, 1f);
    }

    /** A loose page lies or drifts at a spot (a page left by the Slam, a book struck out of a hand). */
    public static void loosePage(Eyes eyes, Vec3 at, float yaw, Page page, int ticks, String tag) {
        eyes.at(SHELF.living("page_" + page.id, ticks, 7).tag(tag), at, yaw);
    }

    // =========================
    // States
    // =========================

    /** What is worth copying. The id is the last part of the model and of the icon state_. */
    public enum State {
        BLAZE("blaze", "Blaze", 5), ENDERMAN("enderman", "Enderman", 3), IRON_GOLEM("golem", "Iron Golem", 0), SHULKER("shulker", "Shulker", 0), WARDEN("warden", "Warden", 10),
        SPIDER("spider", "Spider", 8), PHANTOM("phantom", "Phantom", 6), GUARDIAN("guardian", "Guardian", 12), MYTHICAL("mythical", "Mythical Form", 12);

        public final String id, title;
        /** Ticks for each step of its stirring; 0: it stands still (the Shulker opens and shuts when you move: shulkerShell). */
        final int beat;

        State(String id, String title, int beat) {
            this.id = id;
            this.title = title;
            this.beat = beat;
        }
    }

    /** Copy a State: a pale cast is drawn off over the body, line by line. It takes 'ticks'. */
    public static void copiesState(Eyes eyes, LivingEntity from, int ticks) {
        eyes.on(SHELF.run("state_copied", ticks).scale(bodySize(from)), from, Vec3.ZERO, from.getYRot());
        DoorSounds.play(eyes, chest(from), "pen", 1f, 1f);
    }

    /** You are that now, for 'ticks'. */
    public static void state(Eyes eyes, LivingEntity who, State state, int ticks, String tag) {
        var fx = SHELF.still("state_" + state.id, 0, ticks).scale(bodySize(who)).tag(tag);
        if (state.beat > 0) fx = state == State.ENDERMAN ? fx.loops(state.beat) : fx.swings(state.beat);
        if (state == State.BLAZE) fx = fx.spin(4);
        eyes.worn(fx, who, 0);
        eyes.about(dust(Authority.REPLICATION), chest(who), 1, 1.8, 12);
        DoorSounds.play(eyes, chest(who), "state", 1f, 1f);
    }

    /** The Shulker's shell shuts round you while you stand, and opens when you walk. 'left' is how long the state still lasts. */
    public static void shulkerShell(Eyes eyes, LivingEntity who, boolean shut, int left, String tag) {
        eyes.clear(who, tag);
        eyes.worn(SHELF.of("state_shulker").scale(bodySize(who)).lifetime(Math.max(10, left)).fade(0, 5).tag(tag).key(0, pose().frame(shut ? 0 : 2)).key(6, pose().frame(shut ? 2 : 0), Ease.IN_OUT), who, 0);
    }

    public static void stateEnds(Eyes eyes, LivingEntity who, String tag) {
        eyes.clear(who, tag);
        eyes.about(PAGE, chest(who), .8, 1.6, 6);
        DoorSounds.play(eyes, chest(who), "replication", .8f, .8f);
    }

    // =========================
    // People, scenes, yourself, authorities
    // =========================

    /** Whoever is replicated stands there at this tick: then show the body itself (combat/Likeness). */
    public static final int PERSON_STANDS = 20;

    /** Replicate a Person: pages run up its legs until a pale likeness stands. 'size' 1 is a person. */
    public static void person(Eyes eyes, Vec3 at, float yaw, float size) {
        eyes.at(SHELF.run("pale_person", PERSON_STANDS + 6).scale(size), at, yaw);
        eyes.about(PAGE, at.add(0, size, 0), size, 1.6 * size, 10);
        DoorSounds.play(eyes, at.add(0, 1, 0), "person", 1f, 1f);
    }

    /** It has done its one thing and falls apart into pages. */
    public static void personGone(Eyes eyes, Vec3 at, float size) {
        eyes.at(SHELF.back("pale_person", 14).scale(size), at, 0);
        eyes.about(PAGE, at.add(0, size, 0), size, 1.6 * size, 14);
        DoorSounds.play(eyes, at.add(0, 1, 0), "replication", 1f, .8f);
    }

    /** What is a copy wears this ring on the ground, so that everybody can tell. */
    public static void copyRing(Eyes eyes, LivingEntity copy, int ticks, String tag) {
        eyes.on(SHELF.of("replica_ring").scale(wideSize(copy)).lifetime(ticks).fade(4, 6).spin(1.5f).tag(tag), copy, new Vec3(0, .03, 0), 0);
    }

    /** You are there at this tick, with everybody near you. */
    public static final int SCENE_ENTERED = 14;

    /** Replicate a Scene, going there: a gilt frame stands open on a remembered place. */
    public static void sceneGo(Eyes eyes, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.opens("scene_door", SCENE_ENTERED - 2, ticks).tag(tag), at, yaw);
        eyes.about(PAGE, at.add(0, 1.4, 0), 2.4, 2, 10);
        DoorSounds.play(eyes, at.add(0, 1, 0), "scene", 1f, 1.1f);
    }

    /** The leaves of the book lie over the ground, and the place is another at this tick. */
    public static final int SCENE_LIES = 24;

    /** ...and bringing it here: leaves lie down out from the middle, a picture frame stands round the place for 'ticks'. */
    public static void sceneBring(Eyes eyes, Vec3 centre, double radius, int ticks, String tag) {
        eyes.at(SHELF.run("scene_opens", SCENE_LIES + 8).scale((float) radius / 3, Math.min(2, (float) radius / 3), (float) radius / 3), centre, 0);
        eyes.later(SCENE_LIES / 2, () -> eyes.ringOf(SHELF.living("scene_edge", ticks, 4).fade(10, 12).scale(1, (float) Math.clamp(radius / 10, 1, 2.4), 1).tag(tag), centre, radius, 3));
        eyes.ring(PAGE.size(.2f), centre.add(0, .5, 0), 1, 30, radius * .03);
        DoorSounds.play(eyes, centre.add(0, 1, 0), "scene", 1.6f, 1f);
    }

    /** Everything is as it was. */
    public static void sceneEnds(Eyes eyes, Vec3 centre, double radius, String tag) {
        eyes.clear(centre, tag);
        eyes.at(SHELF.back("scene_opens", 20).scale((float) radius / 3, Math.min(2, (float) radius / 3), (float) radius / 3), centre, 0);
        DoorSounds.play(eyes, centre.add(0, 1, 0), "replication", 1.6f, .7f);
    }

    /** The others stand at their places at this tick. */
    public static final int TWINS_STAND = 12;

    /** Replicate Yourself: light falls apart into more of you, one steps out of the other to each of 'spots'. */
    public static void yourself(Eyes eyes, LivingEntity who, List<Vec3> spots) {
        for (Vec3 spot : spots) {
            Vec3 way = spot.subtract(who.position());
            eyes.at(SHELF.run("twin", TWINS_STAND + 6).key(TWINS_STAND, pose().forward((float) way.horizontalDistance()), Ease.OUT), who.position(), yaw(who.position(), spot));
            eyes.later(TWINS_STAND, () -> eyes.about(stars(Authority.REPLICATION), spot.add(0, 1, 0), .8, 1.8, 6));
        }
        DoorSounds.play(eyes, chest(who), "twin", 1.2f, 1f);
    }

    /** Replicate an Authority: a crown of seven signs hangs over your head for 'ticks'. */
    public static void authority(Eyes eyes, LivingEntity who, int ticks, String tag) {
        eyes.onHead(SHELF.living("crown", ticks, 8).spin(.8f).tag(tag), who, .45);
        eyes.ring(stars(Authority.REPLICATION), top(who).add(0, .5, 0), .6, 14, .06);
        DoorSounds.play(eyes, top(who), "crown", 1.2f, 1f);
    }

    public static void authorityEnds(Eyes eyes, LivingEntity who, String tag) {
        eyes.clear(who, tag);
        eyes.burst(stars(Authority.REPLICATION), top(who).add(0, .5, 0), 10, .03, .1);
        DoorSounds.play(eyes, top(who), "replication", .9f, .8f);
    }
}
