package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessLook.*;
import static net.lukario.circleofinevitability.particles.fx.FxPlaces.*;

/**
 * Key 2: Midnight Poems. How a poem is recited, what each of the seven does to whoever hears it, the Crimson Cry and A Single Line. Visual only.
 */
public final class PoemsFx {

    private PoemsFx() {}

    // =========================
    // A poem and its four lines
    // =========================

    /** What runs over the ground when a line works: its colours, its dust, its voice. The model line_&lt;id of the poem&gt; carries the words of the poem, line_calm and so on have none. */
    public enum Wave {
        CALM("line_calm", "verse"), HORROR("line_horror", "verse"), DEATH("line_death", "elegy"), DUSK("line_dusk", "evensong");

        final String model, sound;

        Wave(String model, String sound) {
            this.model = model;
            this.sound = sound;
        }

        ParticleFx dust() {
            return switch (this) {
                case CALM -> SILVER_DUST;
                case HORROR -> GLEAM;
                case DEATH -> SOUL;
                case DUSK -> DUSK_DUST;
            };
        }
    }

    /** The poems. The id is the last part of the model poem_&lt;id&gt; (its verses in silver letters) and the name of its icon. */
    public enum Poem {
        TRANQUILIZE("tranquilize", "Tranquilize", Wave.CALM, 1.0f), LULLABY("lullaby", "Lullaby", Wave.CALM, .92f), PACIFY("pacify", "Pacify", Wave.CALM, .84f),
        THREAT_OF_HORROR("the_threat_of_horror", "The Threat of Horror", Wave.HORROR, .76f), AGITATE("agitate", "Agitate", Wave.HORROR, 1.1f),
        ELEGY("elegy", "Elegy", Wave.DEATH, 1f), EVENSONG("evensong", "Evensong", Wave.DUSK, 1f);

        public static final int LINES = 4;

        public final String id, title;
        public final Wave wave;
        final float pitch;

        Poem(String id, String title, Wave wave, float pitch) {
            this.id = id;
            this.title = title;
            this.wave = wave;
            this.pitch = pitch;
        }
    }

    /** The verses stand round whoever recites: another line after every 'everyLine' ticks, as many ticks as the whole poem takes and a little longer. */
    public static void begins(Eyes eyes, LivingEntity who, Poem poem, int everyLine, String tag) {
        ModelFx verses = SHELF.of("poem_" + poem.id).lifetime(everyLine * Poem.LINES + 16).fade(4, 10).spin(1.1f).tag(tag);
        for (int line = 0; line < Poem.LINES; line++) verses = verses.during(line * everyLine, line * everyLine, pose().frame(line));
        eyes.worn(verses.scale(bodySize(who)), who, 0);
    }

    /** Line 0 to 3 is spoken: a wave runs 'radius' blocks over the ground. The last one is larger. */
    public static void line(Eyes eyes, LivingEntity who, Poem poem, int line, double radius) {
        wave(eyes, who.position(), "line_" + poem.id, poem.wave, radius, line == Poem.LINES - 1);
        eyes.at(SHELF.living("voice", 14, 3).scale(bodySize(who)), mouth(who), who.getYRot());
        if (poem.wave == Wave.DEATH || poem.wave == Wave.DUSK) {
            if (line == 0) DarknessSounds.play(eyes, mouth(who), poem.wave.sound, 2.4f, 1f);                     // one piece of music for the whole poem
            else DarknessSounds.play(eyes, mouth(who), "verse", .7f, .7f + .05f * line);
        } else {
            DarknessSounds.play(eyes, mouth(who), line == Poem.LINES - 1 ? "last_line" : "verse", 1.4f, poem.pitch + .04f * line);
        }
    }

    /** A wave has reached somebody 'far' blocks off after this many ticks. */
    public static int waveTicks(double radius, double far) {
        return (int) Math.ceil(WAVE * Math.clamp(far / Math.max(1, radius), 0, 1));
    }

    private static final int WAVE = 14;

    /** The same without words, for whatever else goes out from somebody. */
    public static void wave(Eyes eyes, Vec3 at, Wave wave, double radius, boolean last) {
        wave(eyes, at, wave.model, wave, radius, last);
    }

    private static void wave(Eyes eyes, Vec3 at, String model, Wave wave, double radius, boolean last) {
        eyes.at(widened(SHELF.run(model, WAVE + 6), (float) radius / 3), at.add(0, .05, 0), 0);
        eyes.ring(wave.dust(), at.add(0, .3, 0), 1.2, last ? 40 : 20, Math.min(1.2, radius / 20));
        if (last) eyes.at(widened(SHELF.run(model, WAVE + 10), (float) radius / 3).delay(5), at.add(0, .05, 0), 30);
    }

    /** You have heard enough: the letters lose hold of each other. */
    public static void stops(Eyes eyes, LivingEntity who, String tag) {
        eyes.clear(who, tag);
        eyes.worn(SHELF.run("letters_fall", 16).scale(bodySize(who)), who, 0);
    }

    /** You sing (from Sequence 6): bands of silver before your mouth, for as long as it sounds on. */
    public static void sings(Eyes eyes, LivingEntity who, int ticks, String tag) {
        eyes.onHead(SHELF.living("voice", ticks, 4).tag(tag).key(0, pose().forward(.6f)), who, -.35);
        eyes.cone(NOTE, mouth(who), who.getLookAngle(), 60, 3, .05, .14);
    }

    /** A spirit recites a second poem for you, beside your shoulder (from Sequence 5). */
    public static void singer(Eyes eyes, LivingEntity who, int ticks, String tag) {
        eyes.worn(SHELF.living("singer", ticks, 9).tag(tag).key(0, pose().right(-1.15f).forward(-.35f).up(.35f)), who, 0);
    }

    /** Somebody resists a line: the letters slide off them. */
    public static void resists(Eyes eyes, LivingEntity target) {
        eyes.worn(SHELF.run("line_slides", 13).scale(bodySize(target)), target, 0);
        DarknessSounds.play(eyes, chest(target), "resists", .7f, 1f);
    }

    // =========================
    // What the poems do
    // =========================

    /** Tranquilize: a small sun sinks behind the edge of the world over their head, and dew settles. */
    public static void sunSinks(Eyes eyes, LivingEntity target, LivingEntity reciter) {
        eyes.over(SHELF.run("sun_sinks", 24).scale(wideSize(target)), target, .55, reciter);
        eyes.about(SILVER_DUST, chest(target), 1.4 * wideSize(target), target.getBbHeight(), 6);
    }

    /** ...and whoever has lost control shows what they are. */
    public static void trueShape(Eyes eyes, LivingEntity target) {
        eyes.worn(SHELF.run("true_shape", 26).scale(bodySize(target)).fade(2, 8), target, 0);
        eyes.burst(SOUL, chest(target), 18, .04, .16);
        DarknessSounds.play(eyes, chest(target), "true_shape", 1f, 1f);
    }

    /** Lullaby: a silver moon rocks over whoever hears it. */
    public static void cradle(Eyes eyes, LivingEntity target, LivingEntity reciter, int ticks, String tag) {
        eyes.over(SHELF.turning("cradle_moon", ticks, 5).scale(wideSize(target)).tag(tag).fade(6, 8), target, .5, reciter);
    }

    /** Pacify: a pale flower over their heart withers a little more with every line, 0 to 3. */
    public static void withers(Eyes eyes, LivingEntity target, int line) {
        int from = 2 * line, to = Math.min(8, from + 2);
        eyes.worn(SHELF.of("withers").lifetime(26).fade(3, 6).scale(bodySize(target)).key(0, pose().frame(from)).key(18, pose().frame(to)), target, 0);
        eyes.about(PETAL, chest(target), 1.1 * bodySize(target), .6, 2 + 3 * line);
    }

    /** ...until they lie limp for 'ticks'. */
    public static void limp(Eyes eyes, LivingEntity target, int ticks, String tag) {
        eyes.worn(SHELF.turning("limp", ticks, 6).scale(bodySize(target)).tag(tag).fade(4, 8), target, 0);
        DarknessSounds.play(eyes, chest(target), "goes_limp", 1f, 1f);
    }

    /** The Threat of Horror: a crimson flower bursts open before their face, shows the eye in it, and dies. */
    public static void bloomDies(Eyes eyes, LivingEntity target) {
        eyes.onHead(SHELF.run("bloom_dies", 28).scale(.75f * bodySize(target)).key(0, pose().forward(.7f * wideSize(target))), target, -.35);
        eyes.later(9, () -> eyes.burst(RED_PETAL, brow(target), 10, .03, .12));
    }

    /** Agitate: things fall apart over their heads for 'ticks'. */
    public static void agitated(Eyes eyes, LivingEntity target, int ticks, String tag) {
        eyes.over(SHELF.turning("agitated", ticks, 3).scale(wideSize(target)).tag(tag).fade(2, 4), target, .3, null);
        DarknessSounds.play(eyes, top(target), "quarrel", .9f, 1f);
    }

    /** ...and after the fourth line the crack in their soul shows for 'ticks'. 'lines' as many as were sung, 1 to 4. */
    public static void soulCrack(Eyes eyes, LivingEntity target, int lines, int ticks, String tag) {
        eyes.clear(target, tag);
        for (int side = 0; side < 2; side++) {                                                                     // it can be seen from before and from behind
            eyes.worn(SHELF.still("soul_crack", Math.clamp(lines, 1, 4) - 1, ticks).scale(bodySize(target)).tag(tag).rotation(180 * side, 0, 0), target, 0);
        }
        DarknessSounds.play(eyes, chest(target), "soul_cracks", 1f, 1f);
    }

    /** A blow hits the crack. */
    public static void soulCrackHit(Eyes eyes, LivingEntity target, LivingEntity attacker) {
        eyes.on(SHELF.still("soul_crack", 4, 8).scale(1.1f * bodySize(target)).fade(0, 6), target, Vec3.ZERO, Eyes.facingYaw(target, attacker));
        eyes.burst(CRACK, chest(target), 8, .06, .2);
        DarknessSounds.play(eyes, chest(target), "soul_cracks", .8f, 1.4f);
    }

    /** The dead have risen at this tick: put them there then. */
    public static final int DEAD_RISE = 24;

    /** Elegy: where somebody died a stone comes up, a pale hand out of the ground, then they stand. */
    public static void deadRises(Eyes eyes, Vec3 at, float yaw) {
        eyes.at(SHELF.comes("grave", 12, 60).fade(1, 20), at.add(ahead(yaw, -.9)), yaw);
        eyes.at(SHELF.run("dead_hand", DEAD_RISE).delay(6), at, yaw);
        eyes.later(DEAD_RISE - 4, () -> eyes.burst(ROCK, at.add(0, .1, 0), 14, .05, .2));
        DarknessSounds.play(eyes, at, "dead_rise", 1f, 1f);
    }

    /** One of them, only as a shade: for a body that is not shown, or for the moment it rises. */
    public static void deadShade(Eyes eyes, LivingEntity body, int ticks, String tag) {
        eyes.worn(SHELF.living("dead_shade", ticks, 8).scale(bodySize(body)).tag(tag).fade(8, 12), body, 0);
    }

    /** Over a friend whom the dead protect. */
    public static void wreath(Eyes eyes, LivingEntity friend, int ticks, String tag) {
        eyes.over(SHELF.living("dead_wreath", ticks, 10).scale(wideSize(friend)).tag(tag).spin(.8f).fade(6, 8), friend, .15, null);
    }

    /** One of the dead takes their place. */
    public static void deadTakesTheirPlace(Eyes eyes, LivingEntity friend, String tag) {
        eyes.clear(friend, tag);
        eyes.at(SHELF.living("dead_shade", 24, 8).scale(bodySize(friend)).fade(1, 16).key(24, pose().forward(1.2f)), friend.position(), friend.yBodyRot);
        eyes.burst(SOUL, chest(friend), 20, .05, .2);
        DarknessSounds.play(eyes, chest(friend), "spirit_fades", 1f, 1f);
    }

    /** Evensong: the low sun of the last evening stands behind you, and the Twilight Giant kneels in it, for 'ticks'. */
    public static void evening(Eyes eyes, LivingEntity who, int ticks, String tag) {
        Vec3 behind = who.position().add(ahead(who.yBodyRot, -4.5));
        eyes.at(SHELF.living("evening_sun", ticks, 12).fade(14, 20).tag(tag), behind.add(ahead(who.yBodyRot, -1.5)), who.yBodyRot);
        eyes.at(SHELF.living("giant_of_dusk", ticks, 14).fade(18, 20).tag(tag), behind.add(ahead(who.yBodyRot, 1.2)), who.yBodyRot);
    }

    /** The light stands round a friend as a shield, one plate for each line, 1 to 4. Call it again when a line adds one or a blow breaks one. */
    public static void duskShield(Eyes eyes, LivingEntity friend, int plates, int ticks, String tag) {
        eyes.clear(friend, tag);
        if (plates <= 0) return;
        eyes.worn(SHELF.still("dusk_shield", Math.min(4, plates) - 1, ticks).scale(bodySize(friend)).spin(2.4f).tag(tag).fade(3, 8), friend, 0);
        DarknessSounds.play(eyes, chest(friend), "dusk_shield", .7f, 1f + .06f * plates);
    }

    /** ...and enemies grow old in it: rust and holes over what they wear. */
    public static void growsOld(Eyes eyes, LivingEntity target, int ticks, String tag) {
        eyes.worn(SHELF.living("aged", ticks, 10).scale(bodySize(target)).tag(tag).fade(10, 12), target, 0);
        eyes.about(DUST_CLOUD, chest(target), 1.2 * bodySize(target), 1.4 * bodySize(target), 6);
        DarknessSounds.play(eyes, chest(target), "grows_old", .9f, 1f);
    }

    // =========================
    // Crimson Cry
    // =========================

    /** "Oh, the threat of horror, the hope of crimson cries!": the models word_... in the order they are spoken. */
    public static final List<String> WORDS = List.of("oh", "the", "threat", "of", "horror", "the", "hope", "of", "crimson", "cries");

    /** What somebody of a Sequence says: the last two words at 8, one more with every Sequence, the whole line at 0. */
    public static List<String> wordsAt(int sequence) {
        return WORDS.subList(Math.clamp(sequence, 0, 8), WORDS.size());
    }

    /** One word leaves your mouth every so many ticks. */
    public static final int WORD_EVERY = 3;

    /** Word number n of the cry strikes so long after the cry began; 'far' blocks away. */
    public static int wordHits(int n, double far) {
        return n * WORD_EVERY + wordFlies(far);
    }

    private static int wordFlies(double far) {
        return Math.clamp((long) Math.ceil(far / 1.8), 3, 14);
    }

    /** The breath before the first word. */
    public static void cryBegins(Eyes eyes, LivingEntity who) {
        eyes.at(SHELF.run("cry_begins", 10).scale(bodySize(who)), mouth(who), who.getYRot());
    }

    /**
     * The words fly out of your mouth like thrown knives, word n into targets.get(n % size), and cannot miss. 'silentFor' (from Sequence 2 only the one who is
     * hit hears them): the words are heard by 'heard', seen by 'eyes'.
     */
    public static void cry(Eyes eyes, Eyes heard, LivingEntity who, List<? extends LivingEntity> targets, List<String> words) {
        cryBegins(eyes, who);
        if (targets.isEmpty()) return;
        for (int n = 0; n < words.size(); n++) {
            LivingEntity target = targets.get(n % targets.size());
            String word = words.get(n);
            float pitch = .9f + .025f * n;
            eyes.later(n * WORD_EVERY, () -> {
                if (!who.isAlive()) return;
                word(eyes, word, mouth(who), target);
                DarknessSounds.play(heard, mouth(who), "word", 1.3f, pitch);
            });
        }
    }

    /** One word flies from a spot into somebody; it is there after wordHits(0, distance). In your Night Domain they come from every side. */
    public static void word(Eyes eyes, String word, Vec3 from, LivingEntity target) {
        int ticks = wordFlies(from.distanceTo(chest(target)));
        float size = .62f;
        eyes.homing(SHELF.turning("word_" + word, ticks + 2, 2).scale(size).fade(1, 2), from, target, target.getBbHeight() * .6, ticks);
        eyes.later(ticks, () -> {
            eyes.at(SHELF.run("word_hits", 9).scale(bodySize(target)), chest(target), yaw(from, target.position()), 0, eyes.level().getRandom().nextInt(80) - 40);
            eyes.burst(GLEAM, chest(target), 7, .05, .2);
            DarknessSounds.play(eyes, chest(target), "word_hit", .8f, 1f);
        });
    }

    /** Sequence 0: the last word strikes everybody within 'radius' at once; those at the edge after CRY_FOR_ALL ticks. */
    public static void cryForAll(Eyes eyes, Vec3 at, double radius) {
        eyes.at(SHELF.living("cry_for_all", CRY_FOR_ALL + 4, 2).scale(1, .4f, 1).fade(1, 5).key(0, pose().scale(.3f)).key(CRY_FOR_ALL, pose().scale((float) radius / 3), Ease.OUT), at.add(0, .3, 0), 0);
        eyes.ring(GLEAM.size(.18f), at.add(0, 1, 0), 2, 60, 1.3);
        DarknessSounds.play(eyes, at.add(0, 1, 0), "cry_for_all", 3f, 1f);
    }

    public static final int CRY_FOR_ALL = 14;

    // =========================
    // A Single Line
    // =========================

    /** It snaps shut round them at this tick. */
    public static final int LINE_SHUTS = 7;

    /** A strip of silver words shoots out and closes round somebody. What they were doing breaks off, if 'breaks' says that there was something. */
    public static void singleLine(Eyes eyes, LivingEntity who, LivingEntity target, boolean breaks) {
        float size = bodySize(target);
        eyes.at(SHELF.living("voice", 8, 2).scale(.8f * bodySize(who)), mouth(who), who.getYRot());
        eyes.on(SHELF.of("single_line").lifetime(32).fade(1, 5).scale(size).key(0, pose().frame(0)).key(LINE_SHUTS - 1, pose().frame(3)).key(LINE_SHUTS, pose().frame(4)).key(24, pose().frame(5)).key(32, pose().frame(7)),
                target, Vec3.ZERO, Eyes.facingYaw(target, who));
        eyes.later(LINE_SHUTS, () -> {
            if (breaks) breaksOff(eyes, target);
        });
        DarknessSounds.play(eyes, mouth(who), "single_line", 1.1f, 1f);
    }

    /** What somebody was casting, eating, drawing, charging breaks off: a ring of light before them falls to pieces. */
    public static void breaksOff(Eyes eyes, LivingEntity target) {
        eyes.at(SHELF.run("broken_cast", 15).scale(.7f * bodySize(target)), chest(target).add(ahead(target.yBodyRot, .8 * wideSize(target))), target.yBodyRot);
        eyes.burst(SILVER_DUST, chest(target), 8, .04, .16);
        DarknessSounds.play(eyes, chest(target), "breaks_off", 1f, 1f);
    }
}
