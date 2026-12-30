package net.lukario.circleofinevitability.client.revolver;

/**
 * How a held revolver moves: the kick of a shot, the hammer and the trigger, the drum turning to the next chamber, the whole reload (the drum swings
 * out, the empty cases fall, a cartridge goes in for every round, the drum spins and snaps shut), a twirl when it is drawn, the bell of tier 3.
 * Plain Java, no game classes, so tools/model_gen/gear/film.py can draw it without the game.
 *
 * One of these belongs to one hand of one holder. RevolverClient tells it what the stack shows (see), what happened (fired, dry), and asks for the
 * Frame to draw. All times are ticks of one clock ('age': the holder's age, part ticks and all). Turns are degrees, places are model pixels unless they say blocks.
 */
public final class RevolverMotion {

    public static final int CHAMBERS = 6;
    public static final float STEP = 360f / CHAMBERS;

    /** What a tier feels like: how far a shot lifts the muzzle (degrees), pushes the gun back (blocks), and how long it takes to settle (ticks). */
    public record Feel(float kick, float push, float settle) {}

    private static final Feel[] FEELS = {new Feel(17, .055f, 3.0f), new Feel(20, .065f, 3.2f), new Feel(28, .10f, 4.0f)};

    /** The feel of a tier (1, 2, 3...); a tier past the list feels like the last one. */
    public static Feel feel(int tier) {
        return FEELS[Math.max(0, Math.min(FEELS.length, tier) - 1)];
    }

    /** The hammer when it is back, the trigger when it is pulled, the drum swung out. */
    private static final float COCKED = 40, PULLED = -24, OUT = 97;
    /** After a shot: when the hammer starts back and the drum starts to turn, and how long both take. */
    private static final float COCK_AFTER = 2.6f, COCK_TAKES = 3.4f;
    /** How long the gun stays raised in the arm after a shot, and how long it takes to come down. */
    private static final float RAISED = 34, LOWERS = 9;
    /** How long the twirl of a drawn gun takes, and the muzzle flash. */
    private static final float TWIRL = 9, FLASH = 1.9f;
    private static final float LONG_AGO = -1.0E6f;

    /** Where everything is this moment. */
    public static final class Frame {
        /** The whole gun in your own view: muzzle up, muzzle right, top to the right (degrees); right, up and toward you (blocks). */
        public float pitch, yaw, roll, right, up, back;
        /** The kick alone (degrees), for the arm that others see. */
        public float kick;
        public float drum, hammer, trigger, crane, ejector;
        /** Turned about the trigger guard as it is drawn. */
        public float twirl;
        /** Each chamber: its cartridge shows; its nose is on it (not fired yet); how far it sticks out behind the drum. */
        public final boolean[] cartridge = new boolean[CHAMBERS], nose = new boolean[CHAMBERS];
        public final float[] slide = new float[CHAMBERS];
        /** Which shot each chamber is: 0 the next one, 1 the one after it... (past the rounds in it: empty). */
        public final int[] turn = new int[CHAMBERS];
        /** The bell on its chain, swinging fore and aft and to the side. */
        public float swing, sideways;
        /** 0..1: the arm holds it out toward what its holder looks at; both hands are at the gun (reloading). */
        public float aim, busy;
        /** The muzzle flash: 1 fresh, 0 none; and which of its looks. */
        public float flash;
        public int flashLook;
    }

    private final Feel feel;
    private float firedAt = LONG_AGO, dryAt = LONG_AGO, drawnAt = LONG_AGO, seenAt = LONG_AGO;
    private int shots;

    private int rounds = -1, step, spent;
    private float turnFrom, turnTo, turnAt = LONG_AGO, turnTakes = 1;

    private boolean reloading;
    private float openAt = LONG_AGO, closeAt = LONG_AGO;
    private float opens = 10, each = 10, closes = 8;
    private int before, fallen;
    private float steadySprint, steadyAt = LONG_AGO;

    public RevolverMotion(Feel feel) {
        this.feel = feel;
    }

    /** It comes out of the pocket now: the next see(...) starts afresh, with a twirl. */
    public void drawn() {
        rounds = -1;
    }

    /** It went off. */
    public void fired(float age) {
        firedAt = age;
        shots++;
    }

    /** The trigger was pulled on an empty gun. */
    public void dry(float age) {
        dryAt = age;
    }

    public float firedAt() {
        return firedAt;
    }

    /**
     * What the stack shows now, once a tick or oftener: whether it is being reloaded and how many rounds are in it. 'opens': ticks until the first round
     * is in, 'each': ticks for each one after it, 'closes': ticks to close it.
     */
    public void see(float age, boolean reloadingNow, int roundsNow, float opens, float each, float closes) {
        this.opens = Math.max(1, opens);
        this.each = Math.max(1, each);
        this.closes = Math.max(1, closes);
        roundsNow = Math.max(0, Math.min(CHAMBERS, roundsNow));
        if (age - seenAt > 3 || age < seenAt - 2 || rounds < 0) {   // just drawn (or another world): start from what it shows
            drawnAt = age;
            rounds = roundsNow;
            step = CHAMBERS - rounds;
            spent = 0;
            turnFrom = turnTo = step * STEP;
            turnAt = openAt = closeAt = firedAt = dryAt = LONG_AGO;
            reloading = false;
            steadySprint = 0;
        }
        seenAt = age;
        if (reloadingNow && !reloading) {
            reloading = true;
            openAt = age;
            closeAt = LONG_AGO;
            before = rounds;
            fallen = spent;
        }
        if (reloading) {
            if (roundsNow > rounds) turn(age, (step + roundsNow) * STEP, this.each * .45f);
            rounds = roundsNow;
            if (closeAt == LONG_AGO && (rounds >= CHAMBERS || !reloadingNow)) shut(age);
            if (!reloadingNow) {
                reloading = false;
                spent = 0;
            }
        } else if (roundsNow == rounds - 1) {
            rounds = roundsNow;
            step++;
            spent = Math.min(CHAMBERS, spent + 1);
            turn(Math.max(age, firedAt) + COCK_AFTER, step * STEP, COCK_TAKES);
        } else if (roundsNow != rounds) {
            rounds = roundsNow;
            spent = 0;
        }
    }

    /** The drum goes home with a spin, the next live chamber on top. */
    private void shut(float age) {
        closeAt = age;
        turn(age + closes * .3f, step * STEP + 720, closes * .7f + 12);
    }

    private void turn(float at, float to, float takes) {
        turnFrom = turned(at) % 360;
        turnTo = to;
        while (turnTo < turnFrom) turnTo += 360;
        while (turnTo - turnFrom > 1080) turnTo -= 360;
        turnAt = at;
        turnTakes = takes;
    }

    private float turned(float age) {
        float t = clamp((age - turnAt) / turnTakes);
        return turnFrom + (turnTo - turnFrom) * (turnTakes > 9 ? out(t) : inOut(t));
    }

    /** Where everything is at 'age'. 'sprint': 0..1, how much its holder is running. */
    public Frame at(float age, float sprint) {
        Frame f = new Frame();
        float since = age - firedAt;

        // the kick: up at once, down with a small dip below where it was
        float kick = since < 0 ? 0 : since < 1 ? out(since) : (float) (Math.exp(-(since - 1) / feel.settle()) * Math.cos((since - 1) * .42));
        f.kick = kick * feel.kick();
        f.pitch = f.kick + (float) Math.sin(age * .062) * .55f;
        f.roll = kick * feel.kick() * .22f * ((shots & 1) == 0 ? 1 : -.6f);
        f.yaw = kick * feel.kick() * .10f * (shots % 3 - 1);
        f.back = kick * feel.push();
        f.up = kick * feel.push() * .35f + (float) Math.sin(age * .051) * .0035f;

        // hammer and trigger: down with the shot, back again while the drum turns to a live round
        boolean ready = rounds > 0 && !reloading;
        f.hammer = ready ? COCKED * inOut(clamp((since - COCK_AFTER) / COCK_TAKES)) : 0;
        f.trigger = since >= 0 ? PULLED * (1 - inOut(clamp((since - 1.5f) / 2.5f))) : 0;
        float pulled = age - dryAt;
        if (pulled >= 0 && pulled < 6) {
            f.hammer = pulled < 1.6f ? 24 * out(pulled / 1.6f) : 0;
            f.trigger = PULLED * (pulled < 1.6f ? pulled / 1.6f : 1 - inOut(clamp((pulled - 2) / 3)));
            float jolt = pulled < 1.6f ? 0 : (float) Math.exp(-(pulled - 1.6f) / 1.1f);
            f.pitch -= jolt * 1.6f;
        }
        f.drum = turned(age);
        reload(f, age);

        // drawn: one twirl round the finger
        float drawn = clamp((age - drawnAt) / TWIRL);
        f.twirl = 360 * (1 - out(drawn));

        // running: the muzzle comes down and in, unless it has just been fired or is being reloaded
        float gap = Math.max(0, Math.min(4, age - steadyAt));
        steadySprint += (sprint - steadySprint) * (1 - (float) Math.exp(-gap / 3.5f));
        steadyAt = age;
        float run = steadySprint * (1 - f.busy) * inOut(clamp((since - 8) / 6));
        f.pitch -= run * 20;
        f.yaw -= run * 16;
        f.roll -= run * 8;
        f.up -= run * .05f;

        f.aim = since < 0 ? 0 : clamp(since / 1.2f) * (1 - inOut(clamp((since - RAISED) / LOWERS)));
        f.swing = (float) (Math.sin(age * .075) * 3 + (since < 0 ? 0 : Math.sin(since * .8) * Math.exp(-since / 13) * 46));
        f.sideways = (float) (Math.sin(age * .058 + 1) * 3 + (since < 0 ? 0 : Math.sin(since * .62) * Math.exp(-since / 11) * 16));
        f.flash = since < 0 || since >= FLASH ? 0 : 1 - since / FLASH;
        f.flashLook = shots;
        return f;
    }

    private void reload(Frame f, float age) {
        int live = rounds;
        for (int i = 0; i < CHAMBERS; i++) {
            int ahead = Math.floorMod(i - step, CHAMBERS);          // 0: the one on top, then the ones that come after it
            f.turn[i] = ahead;
            f.nose[i] = ahead < live;
            f.cartridge[i] = f.nose[i] || ahead >= CHAMBERS - spent;
        }
        if (openAt == LONG_AGO) return;
        float open = (age - openAt) / Math.max(1, opens - takes()), shut = closeAt == LONG_AGO ? 0 : (age - closeAt) / closes;
        if (shut >= 1.6f) return;

        f.busy = inOut(clamp(open / .45f)) * (1 - inOut(clamp((shut - .45f) / .8f)));
        f.pitch += f.busy * 35;                                 // held up and tipped over, so that its holder looks into the open drum
        f.yaw += f.busy * 3;
        f.roll += f.busy * 20;
        f.right -= f.busy * .19f;
        f.up += f.busy * .12f;
        f.hammer *= 1 - f.busy;

        f.crane = OUT * back(clamp((open - .22f) / .33f)) * (1 - in(clamp((shut - .05f) / .30f)));
        float snap = shut > .35f ? (float) Math.exp(-(shut - .35f) * closes / 1.6f) : 0;       // the wrist flicks it shut
        f.roll += snap * 13;
        f.pitch += snap * 5;

        // the rod is struck: everything jumps out, the empty cases fall
        float struck = clamp((open - .66f) / .10f) * (1 - inOut(clamp((open - .80f) / .18f)));
        f.ejector = struck * 1.7f;
        f.pitch += struck * 7;
        for (int i = 0; i < CHAMBERS; i++) {
            int ahead = Math.floorMod(i - step, CHAMBERS);
            boolean empty = ahead >= CHAMBERS - fallen && ahead >= before;
            if (ahead < before) f.slide[i] = struck * 1.7f;
            else if (empty) {
                float fell = (age - openAt - .68f * Math.max(1, opens - takes())) / 7;
                f.cartridge[i] = fell < 1 && ahead >= live;
                f.nose[i] = false;
                if (fell > 0) f.slide[i] = 1.7f * clamp(fell * 6) + fell * fell * (15 + 3 * (i % 3));
                if (ahead < live) {
                    f.cartridge[i] = f.nose[i] = true;
                    f.slide[i] = 0;
                }
            }
        }

        // the round going in now: it comes from behind, meets its chamber and is pushed home the moment it is counted
        if (reloading && closeAt == LONG_AGO && live < CHAMBERS && live >= before) {
            int i = Math.floorMod(step + live, CHAMBERS);
            float takes = takes(), t = clamp(1 - (openAt + opens + (live - before) * each - age) / takes);
            f.cartridge[i] = f.nose[i] = t > .04f;
            f.slide[i] = t < .6f ? 11 - 6.4f * out(t / .6f) : 4.6f * (1 - in(clamp((t - .6f) / .36f)));
        }
    }

    /** How long a round's way in is (ticks): it is quick even when there is time. */
    private float takes() {
        return Math.min(each, 4.5f);
    }

    // ---- easing

    static float clamp(float t) {
        return t < 0 ? 0 : t > 1 ? 1 : t;
    }

    static float in(float t) {
        return t * t;
    }

    static float out(float t) {
        t = 1 - clamp(t);
        return 1 - t * t * t;
    }

    static float inOut(float t) {
        t = clamp(t);
        return t * t * (3 - 2 * t);
    }

    /** Goes a little too far and settles. */
    static float back(float t) {
        t = clamp(t) - 1;
        return 1 + 2.4f * t * t * t + 1.4f * t * t;
    }
}
