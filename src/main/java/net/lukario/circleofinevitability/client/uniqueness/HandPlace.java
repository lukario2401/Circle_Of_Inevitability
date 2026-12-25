package net.lukario.circleofinevitability.client.uniqueness;

/**
 * Where a thing drawn through HandGear sits: its own space turned by 'turn', made 'scale' times as big, moved to (x, y, z)
 * and, for a left arm, mirrored left to right ('mirror'). Plain Java, no game classes, so a shape that uses it can be tested
 * and drawn without the game.
 *
 * What it is for: something HELD (a staff, a spindle, a lantern) rather than worn. HandGear hands a shape the pixels of the
 * arm, and that arm is raised in third person and wildly turned in first person; these two undo that, so that the thing
 * stands upright where you say, whichever arm holds it, and still swings along:
 *
 *   HandPlace place = firstPerson
 *           ? HandPlace.inView(rightArm, slim, .6f, -.4f, -1.05f, .8f, Turn.standing(-20, 6, 0))   // blocks from your eye
 *           : HandPlace.upright(rightArm, slim, .9f, 8.9f, -4.4f, .9f, 5, 0);                       // pixels of the arm
 *   place.at(point, into);                       // a point of the thing, in the arm's pixels (what QuadMesh wants)
 *   place.along(direction, into);                // a direction (a face's normal)
 *
 * The thing's own space is a model's: 16 pixels to a block, y down, its front toward -z.
 */
public record HandPlace(float[] turn, float x, float y, float z, float scale, boolean mirror) {

    /** An arm that holds something is raised this far forward by the game (degrees). */
    public static final float ARM_RAISE = 18;

    /** Standing at the origin at its own size (tests and previews). */
    public static HandPlace still() {
        return new HandPlace(Turn.none(), 0, 0, 0, 1, false);
    }

    /**
     * Third person: upright on an arm raised to hold it. 'out' is how far to the outer side of the arm's middle (pixels), 'down'
     * how far down the arm (the fist is at 8 to 10), 'front' its z (the arm's front is -2). 'lean' tips its top outward and
     * 'tip' tips it forward (degrees). A left arm's is the mirror of a right arm's.
     */
    public static HandPlace upright(boolean rightArm, boolean slim, float out, float down, float front, float scale, float lean, float tip) {
        float[] turn = Turn.mul(Turn.axisAngle(1, 0, 0, ARM_RAISE + tip), Turn.axisAngle(0, 0, 1, -lean));
        return new HandPlace(turn, (slim ? -.5f : -1) - out, down, front, scale, !rightArm);
    }

    /**
     * First person: at (right, up, toward you) in blocks from your eye, turned by 'stand' (Turn.standing: 0, 0, 0 stands upright with
     * its front to you). HandGear draws the arm with the game's own first-person turns (HandGear.armTransform); this undoes
     * them for an arm at rest, so a swing still carries the thing along.
     */
    public static HandPlace inView(boolean rightArm, boolean slim, float right, float up, float near, float scale, float[] stand) {
        // the arm's turn and place at rest, as armTransform and the arm part's own pose put them (right arm, in blocks)
        float[] turn = Turn.axisAngle(0, 1, 0, 45);
        float[] at = {.64f, -.6f, -.72f};
        move(at, turn, -1, 3.6f, 3.5f);
        turn = Turn.mul(turn, Turn.axisAngle(0, 0, 1, 120));
        turn = Turn.mul(turn, Turn.axisAngle(1, 0, 0, 200));
        turn = Turn.mul(turn, Turn.axisAngle(0, 1, 0, -135));
        move(at, turn, 5.6f, 0, 0);
        move(at, turn, -5 / 16f, (slim ? 2.5f : 2f) / 16f, 0);
        turn = Turn.mul(turn, Turn.axisAngle(0, 0, 1, (float) Math.toDegrees(.1)));
        float[] back = Turn.back(turn);
        float[] p = Turn.apply(back, (right - at[0]) * 16, (up - at[1]) * 16, (near - at[2]) * 16);
        return new HandPlace(Turn.mul(back, stand), p[0], p[1], p[2], scale, !rightArm);
    }

    private static void move(float[] at, float[] turn, float x, float y, float z) {
        float[] by = Turn.apply(turn, x, y, z);
        for (int i = 0; i < 3; i++) at[i] += by[i];
    }

    /** A point of the thing's own space, in the arm's pixels, written into 'into' (3 numbers; may be 'p' itself). */
    public float[] at(float[] p, float[] into) {
        float px = p[0], py = p[1], pz = p[2];
        float qx = (turn[0] * px + turn[1] * py + turn[2] * pz) * scale + x;
        into[1] = (turn[3] * px + turn[4] * py + turn[5] * pz) * scale + y;
        into[2] = (turn[6] * px + turn[7] * py + turn[8] * pz) * scale + z;
        into[0] = mirror ? -qx : qx;
        return into;
    }

    /** A direction of the thing's own space, turned (and mirrored) with it, written into 'into'. */
    public float[] along(float dx, float dy, float dz, float[] into) {
        float qx = turn[0] * dx + turn[1] * dy + turn[2] * dz;
        into[1] = turn[3] * dx + turn[4] * dy + turn[5] * dz;
        into[2] = turn[6] * dx + turn[7] * dy + turn[8] * dz;
        into[0] = mirror ? -qx : qx;
        return into;
    }

    /** Small 3 x 3 turn helpers: row major, a point p goes to M p. */
    public static final class Turn {
        private Turn() {}

        public static float[] none() {
            return new float[]{1, 0, 0, 0, 1, 0, 0, 0, 1};
        }

        /** A turn of 'degrees' about the axis (ax, ay, az) (need not be unit length), right-handed. */
        public static float[] axisAngle(float ax, float ay, float az, float degrees) {
            float length = (float) Math.sqrt(ax * ax + ay * ay + az * az);
            if (!(length > 1.0E-6f)) return none();
            ax /= length;
            ay /= length;
            az /= length;
            double a = Math.toRadians(degrees);
            float c = (float) Math.cos(a), s = (float) Math.sin(a), t = 1 - c;
            return new float[]{
                    t * ax * ax + c, t * ax * ay - s * az, t * ax * az + s * ay,
                    t * ax * ay + s * az, t * ay * ay + c, t * ay * az - s * ax,
                    t * ax * az - s * ay, t * ay * az + s * ax, t * az * az + c};
        }

        /** The turn 'b' first, then 'a' (the matrix a * b). */
        public static float[] mul(float[] a, float[] b) {
            float[] m = new float[9];
            for (int r = 0; r < 3; r++)
                for (int c = 0; c < 3; c++)
                    m[r * 3 + c] = a[r * 3] * b[c] + a[r * 3 + 1] * b[3 + c] + a[r * 3 + 2] * b[6 + c];
            return m;
        }

        /** The turn that undoes 'm' (a turn's inverse is its transpose). */
        public static float[] back(float[] m) {
            return new float[]{m[0], m[3], m[6], m[1], m[4], m[7], m[2], m[5], m[8]};
        }

        public static float[] apply(float[] m, float x, float y, float z) {
            return new float[]{m[0] * x + m[1] * y + m[2] * z, m[3] * x + m[4] * y + m[5] * z, m[6] * x + m[7] * y + m[8] * z};
        }

        /**
         * How a thing stands in your own view: upright, its front to you, then turned about the vertical by 'yaw' (negative: toward the
         * middle of the screen, for the right hand), its top tipped toward you by 'tip' and to the right by 'roll' (degrees).
         */
        public static float[] standing(float yaw, float tip, float roll) {
            // 180 about x first: a model's y down becomes the view's y up
            return mul(axisAngle(0, 0, 1, -roll), mul(axisAngle(1, 0, 0, tip), mul(axisAngle(0, 1, 0, yaw), axisAngle(1, 0, 0, 180))));
        }
    }
}
