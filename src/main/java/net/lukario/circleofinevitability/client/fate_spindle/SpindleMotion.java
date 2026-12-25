package net.lukario.circleofinevitability.client.fate_spindle;

import net.lukario.circleofinevitability.client.fate_spindle.SpindleShape.Look;

import static net.lukario.circleofinevitability.client.fate_spindle.SpindleShape.chance;
import static net.lukario.circleofinevitability.client.fate_spindle.SpindleShape.mix;
import static net.lukario.circleofinevitability.client.fate_spindle.SpindleShape.smooth;

/**
 * How one holder's Fate Spindle gets from one look to the next. Plain Java, no game classes
 * (tools/tests/FateSpindleShapeTest).
 *
 * The stack only says whether it is unsealed, who of the three women leads, whether it is being sealed and whether a fate is
 * played on it (FateSpindleLook); target(...) turns that into a look, and step(...), called every frame, eases toward it:
 *   - The eye opens like something that was held shut: slowly against its stitches, then wide, a little too wide, then at
 *     ease. While it is being sealed it sinks half shut; once it is sealed it closes for good.
 *   - The threads come loose behind it, over a second and a half. Being sealed, they wind back on while the whorl spins the other
 *     way, fast.
 *   - Who leads fades from one to the next over a second (the eye blinks when half of that is done: SpindleEye).
 *   - The eye looks about: it rests on one thing, then moves to another. It leans toward whatever the gear says is worth
 *     looking at (who watches it; the way its holder turns).
 * The first step, and one after a long time unseen, takes the target at once.
 */
public final class SpindleMotion {

    /** How wide the eye stands open: nobody leads, the Gatherer, the Weaver (she has no eyes), the Judge. */
    private static final float[] OPEN = {1, .92f, .70f, .74f};
    /** While it is being sealed: how open the eye still is, and how much thread is still loose. */
    public static final float OPEN_SEALING = .34f, LOOSE_SEALING = .52f;
    /** How fast the whorl turns (degrees a tick): sealed, unsealed, winding the thread back on. */
    public static final float SPIN_SEALED = 0, SPIN_FREE = 1.1f, SPIN_SEALING = -11;
    /** How fast glints and drops run along the threads (pixels a tick): sealed, unsealed, under the Gatherer, played. */
    public static final float RUN_SEALED = .35f, RUN_FREE = .8f, RUN_GATHERER = 1.5f, RUN_PLAYED = 2.4f;
    /** How fast each part goes toward its target (share of the way a tick). */
    private static final float LOOSEN = .045f, WIND = .10f, LEAD_SPEED = .10f, PLAY_SPEED = .16f, SPIN_SPEED = .06f, RUN_SPEED = .1f, GAZE_SPEED = .22f,
            SEALING_SPEED = .06f;
    /** The spring the lids open on: its pull and its drag, a tick; and how much the stitches hold while they last (they tear at tick 9, with the sound). */
    private static final float SPRING = .040f, DRAG = .25f, HELD = .20f;
    private static final float TEAR = .17f;
    /** The eye rests on one thing for about so long (ticks), and takes so long to look at the next. */
    private static final float REST = 58, SHIFT = 9;
    /** After this much the counts start over, so they never grow too big to be exact (a whole number of turns). */
    private static final float FORGOTTEN = 1.08E5f;
    /** Not seen for this long (ticks): it starts from the target again. */
    private static final float FORGET = 40;

    /** What it is easing toward. 'lead': 0 nobody, 1 the Gatherer, 2 the Weaver, 3 the Judge. */
    public record Target(float open, float loose, int lead, float play, float spin, float run, boolean sealing) {}

    private float open, speed, loose, gather, weave, judge, play, spin, spun, runs, run, gazeX, gazeY;
    private float seen = Float.NaN;

    /** The look for these states; 'lead' as FateSpindleLook gives it: -1 nobody, 0 the Gatherer, 1 the Weaver, 2 the Judge. */
    public static Target target(boolean unsealed, int lead, boolean sealing, boolean playing) {
        int who = unsealed && !sealing && lead >= 0 && lead <= 2 ? lead + 1 : 0;
        boolean winding = unsealed && sealing;
        return new Target(!unsealed ? 0 : winding ? OPEN_SEALING : OPEN[who], !unsealed ? 0 : winding ? LOOSE_SEALING : 1, who, playing ? 1 : 0,
                !unsealed ? SPIN_SEALED : winding ? SPIN_SEALING : playing ? SPIN_FREE * .3f : SPIN_FREE,
                playing ? RUN_PLAYED : !unsealed ? RUN_SEALED : who == 1 ? RUN_GATHERER : RUN_FREE, winding);
    }

    /** The look 'target' settles in, without easing (previews, tests, a holder nobody knows). */
    public static Look settled(Target target, float age) {
        return new Look(target.open(), target.loose(), target.lead() == 1 ? 1 : 0, target.lead() == 2 ? 1 : 0, target.lead() == 3 ? 1 : 0, target.play(),
                age * target.spin(), age * target.run(), wanderX(age, target.lead()), wanderY(age, target.lead()));
    }

    /** This frame's look, on the way to 'target'. 'age' is the holder's clock in ticks (partial ticks too). */
    public Look step(float age, Target target) {
        return step(age, target, 0, 0);
    }

    /** As above; the eye leans toward (lookX, lookY) (each -1 .. 1; 0, 0: nothing to look at). */
    public Look step(float age, Target target, float lookX, float lookY) {
        float passed = age - seen;
        if (passed < 0 && passed > -1) passed = 0;              // drawn twice in one frame (your inventory shows you too)
        else seen = age;
        float wantX = clamp(wanderX(age, target.lead()) * (1 - .6f * Math.min(1, Math.abs(lookX))) + lookX * .8f),
                wantY = clamp(wanderY(age, target.lead()) * (1 - .6f * Math.min(1, Math.abs(lookY))) + lookY * .8f);
        if (!(passed >= 0 && passed <= FORGET)) {                // never seen, long ago, or another life's clock
            open = target.open();
            speed = 0;
            loose = target.loose();
            gather = target.lead() == 1 ? 1 : 0;
            weave = target.lead() == 2 ? 1 : 0;
            judge = target.lead() == 3 ? 1 : 0;
            play = target.play();
            spin = target.spin();
            runs = target.run();
            gazeX = wantX;
            gazeY = wantY;
            passed = 0;
        }
        while (passed > 0) {                                    // small steps, so a slow frame moves it as far as many fast ones
            float dt = Math.min(.25f, passed);
            passed -= dt;
            boolean sewn = target.open() > open && open < TEAR;   // nothing comes loose before the stitches tear
            loose += (target.loose() - loose) * share(sewn ? LOOSEN * .12f : target.loose() > loose ? LOOSEN : target.sealing() ? SEALING_SPEED : WIND, dt);
            if (target.loose() == 0 && loose < .003f) loose = 0;
            gather = lead(gather, target.lead() == 1, dt);
            weave = lead(weave, target.lead() == 2, dt);
            judge = lead(judge, target.lead() == 3, dt);
            play += (target.play() - play) * share(PLAY_SPEED, dt);
            if (target.play() == 0 && play < .004f) play = 0;
            spin += (target.spin() - spin) * share(SPIN_SPEED, dt);
            spun += spin * dt;
            if (Math.abs(spun) > FORGOTTEN) spun -= Math.signum(spun) * FORGOTTEN;
            runs += (target.run() - runs) * share(RUN_SPEED, dt);
            run += runs * dt;
            if (run > FORGOTTEN) run -= FORGOTTEN;
            gazeX += (wantX - gazeX) * share(GAZE_SPEED, dt);
            gazeY += (wantY - gazeY) * share(GAZE_SPEED, dt);
            if (target.open() < open && (target.sealing() || target.open() == 0)) {
                open += (target.open() - open) * share(target.sealing() ? SEALING_SPEED : .22f, dt);
                speed = 0;
                if (target.open() == 0 && open < .004f) open = 0;
            } else {
                // the stitches hold it until they tear, at about a sixth of the way
                float held = open < TEAR ? HELD : 1;
                speed += ((target.open() - open) * SPRING * held - speed * DRAG) * dt;
                open += speed * dt;
            }
        }
        return new Look(open, loose, gather, weave, judge, play, spun, run, gazeX, gazeY);
    }

    private static float lead(float now, boolean leads, float dt) {
        now += ((leads ? 1 : 0) - now) * share(LEAD_SPEED, dt);
        return !leads && now < .004f ? 0 : leads && now > .996f ? 1 : now;
    }

    private static float share(float speed, float dt) {
        return 1 - (float) Math.pow(1 - speed, dt);
    }

    private static float clamp(float value) {
        return Math.max(-1, Math.min(1, value));
    }

    // ---- where the eye looks by itself

    private static float wanderX(float age, int lead) {
        return wander(age, 0) * (lead == 3 ? .25f : lead == 2 ? .5f : 1);     // the Judge's stare hardly moves
    }

    private static float wanderY(float age, int lead) {
        float y = wander(age, 40000) * .7f;
        return lead == 1 ? mix(y, .55f, .7f) : lead == 3 ? y * .2f : y;        // the Gatherer looks down at her water
    }

    /** Rests on one spot, then goes to the next (-1 .. 1). */
    private static float wander(float age, int seed) {
        int n = (int) Math.floor(age / REST);
        return mix(spot(n - 1 + seed), spot(n + seed), smooth(0, SHIFT, age - n * REST));
    }

    private static float spot(int n) {
        return chance(n + 9000) < .35f ? 0 : chance(n * 3 + 9100) * 1.7f - .85f;     // often straight ahead
    }
}
