package net.lukario.circleofinevitability.client.hanged_man;

import net.lukario.circleofinevitability.client.uniqueness.QuadMesh;

/**
 * The Hanged Man's glove as faces fitted round a player's arm, in that arm's model pixels (16 to a block, y down; the
 * hand is the bottom end of the arm cube, front is -z). Plain Java, no game classes, so tools/tests/GloveShapeTest can
 * check it and tools/model_gen/hanged_man_glove/preview can draw it.
 *
 * What it is: pale leather over the hand and forearm (the forearm reaches up to the shoulder in first person, so no
 * bare skin shows there), a flared cuff edged with braided rope, a twist of hangman's rope round the wrist whose loose
 * end hangs from the outer side down past the knuckles to a small noose (it sways), bone plates over the knuckles and,
 * on the back of the hand, a soul eye. The eye and the veins under the leather are the glow (glow(...)): drawn full
 * bright in the colour of the souls the glove holds, the rest (glove(...)) is lit like the wearer.
 *
 * The texture is textures/item/hanged_man_model.png (64 x 64), painted by tools/model_gen/hanged_man_glove/glove.py;
 * each zone there is a 16 x 16 square and the rects below must match its ZONES.
 */
public final class GloveShape {

    public static final int TEXTURE_SIZE = 64;

    static final QuadMesh.Rect LEATHER = zone(0, 0), FINGERS = zone(16, 0), CUFF = zone(32, 0), ROPE = zone(48, 0);
    static final QuadMesh.Rect BONE = zone(0, 16), EYE = zone(16, 16), VEINS = zone(32, 16), INNER = zone(48, 16);
    static final QuadMesh.Rect PALM = zone(0, 32), VEINS_HAND = zone(16, 32), CORD = zone(32, 32), NOOSE = zone(48, 32);

    /** How far the leather stands off the skin (pixels), so it sits over the sleeve layer (.25). */
    public static final float SHELL = .55f;
    /** How long the hand part is, up from the bottom of the arm (pixels). */
    public static final float HAND = 4.5f;
    /** Where the cuff starts (pixels from the top of the arm cube): third person, and first person (higher up). */
    public static final float CUFF_TOP = 4.2f, CUFF_TOP_FIRST_PERSON = -.6f;
    /** How far the noose hangs below the bottom of the hand (pixels, to the bottom of its loop). */
    public static final float NOOSE_DROP = 5.2f;

    private GloveShape() {}

    private static QuadMesh.Rect zone(int x, int y) {
        return QuadMesh.rect(x, y, 16, 16);
    }

    /**
     * The arm cube the glove fits, in the arm part's pixels: a wide (Steve) right arm is x -3..1, a slim (Alex) one
     * -2..1, a left arm -1..3 or -1..2; all are y -2..10, z -2..2. 'right' says which arm (its outer side is -x).
     */
    public record Arm(float minX, float maxX, float minY, float maxY, float minZ, float maxZ, boolean right) {
        public static Arm of(boolean right, boolean slim) {
            float width = slim ? 3 : 4;
            return right ? new Arm(1 - width, 1, -2, 10, -2, 2, true) : new Arm(-1, -1 + width, -2, 10, -2, 2, false);
        }

        float centerX() {
            return (minX + maxX) / 2;
        }
    }

    /** Turns one corner (x, y, z) before it is added (the mirror for a left arm, the noose's sway). */
    @FunctionalInterface
    interface Bend {
        float[] apply(float x, float y, float z);
    }

    /**
     * The lit faces of the glove on 'arm'. 'firstPerson' carries the forearm and cuff up toward the shoulder (in first
     * person the top of the arm is all you would otherwise see bare). 'sway' (about -1..1) swings the noose to and fro.
     */
    public static void glove(QuadMesh mesh, Arm arm, boolean firstPerson, float sway) {
        Builder b = new Builder(mesh, arm);
        float s = SHELL;
        float x0 = arm.minX - s, x1 = arm.maxX + s, z0 = arm.minZ - s, z1 = arm.maxZ + s;
        float bottom = arm.maxY + s, wrist = arm.maxY - HAND;
        float cuffTop = arm.minY + (firstPerson ? CUFF_TOP_FIRST_PERSON : CUFF_TOP);

        // the hand: back of the hand on the outer side, palm on the inner side, finger ends at the bottom
        b.box(x0, wrist, z0, x1, bottom, z1, FINGERS, FINGERS, FINGERS, PALM, LEATHER, FINGERS, OPEN_TOP);
        // the forearm, up to the cuff
        b.box(x0, cuffTop + 2.4f, z0, x1, wrist, z1, LEATHER, LEATHER, LEATHER, LEATHER, LEATHER, LEATHER,
                OPEN_TOP | OPEN_BOTTOM);
        // the flared cuff (its inside shows when you look into it)
        float f = s + .65f;
        b.box(arm.minX - f, cuffTop, arm.minZ - f, arm.maxX + f, cuffTop + 2.6f, arm.maxZ + f,
                CUFF, CUFF, CUFF, CUFF, CUFF, CUFF, OPEN_TOP | OPEN_BOTTOM);
        b.inside(arm.minX - f, cuffTop, arm.minZ - f, arm.maxX + f, cuffTop + 2.6f, arm.maxZ + f, INNER);
        // the rope wound round the wrist
        float r = s + .35f, ropeTop = wrist - 1.1f;
        b.box(arm.minX - r, ropeTop, arm.minZ - r, arm.maxX + r, ropeTop + 1.1f, arm.maxZ + r,
                ROPE, ROPE, ROPE, ROPE, ROPE, ROPE, OPEN_NONE);
        // bone plates over the knuckles and round the soul eye, on the outer side
        float out = x0 - .45f;
        b.box(out, bottom - 1.6f, z0 + .3f, x0, bottom - .35f, z1 - .3f, BONE, BONE, BONE, BONE, BONE, BONE, OPEN_INNER);
        b.box(out + .1f, wrist + .55f, -1.9f, x0, wrist + 1.05f, 1.9f, BONE, BONE, BONE, BONE, BONE, BONE, OPEN_INNER);
        b.box(out + .1f, wrist + 1.05f, -1.9f, x0, wrist + 2.85f, -1.45f, BONE, BONE, BONE, BONE, BONE, BONE, OPEN_INNER);
        b.box(out + .1f, wrist + 1.05f, 1.45f, x0, wrist + 2.85f, 1.9f, BONE, BONE, BONE, BONE, BONE, BONE, OPEN_INNER);

        // the loose end: from the rope on the outer side, near the back, down past the knuckles to a small noose
        float top = ropeTop + 1.1f, cordX0 = arm.minX - r - .8f, cordX1 = arm.minX - r;
        float cz = arm.maxZ - .9f;
        Builder hang = b.bent(top, sway);
        hang.box(cordX0, top - .4f, cz - .4f, cordX1, bottom + 1.2f, cz + .4f, CORD, CORD, CORD, CORD, CORD, CORD, OPEN_NONE);
        float knot = bottom + 1.2f;
        hang.box(cordX0 - .15f, knot, cz - .6f, cordX1 + .15f, knot + 1.5f, cz + .6f, NOOSE, NOOSE, NOOSE, NOOSE, NOOSE, NOOSE, OPEN_NONE);
        float loopTop = knot + 1.5f, loopBottom = bottom + NOOSE_DROP;
        hang.box(cordX0, loopTop, cz - 1.1f, cordX1, loopBottom - .5f, cz - .6f, CORD, CORD, CORD, CORD, CORD, CORD, OPEN_NONE);
        hang.box(cordX0, loopTop, cz + .6f, cordX1, loopBottom - .5f, cz + 1.1f, CORD, CORD, CORD, CORD, CORD, CORD, OPEN_NONE);
        hang.box(cordX0, loopBottom - .5f, cz - 1.1f, cordX1, loopBottom, cz + 1.1f, CORD, CORD, CORD, CORD, CORD, CORD, OPEN_NONE);
    }

    /**
     * The glowing faces: the veins just over the leather (front, back and outer side of the forearm and hand) and the
     * soul eye on the back of the hand. Drawn full bright in the souls' colour; 'firstPerson' as in glove(...).
     */
    public static void glow(QuadMesh mesh, Arm arm, boolean firstPerson) {
        Builder b = new Builder(mesh, arm);
        float s = SHELL + .06f;
        float x0 = arm.minX - s, x1 = arm.maxX + s, z0 = arm.minZ - s, z1 = arm.maxZ + s;
        float bottom = arm.maxY + s - .3f, wrist = arm.maxY - HAND;
        float cuffTop = arm.minY + (firstPerson ? CUFF_TOP_FIRST_PERSON : CUFF_TOP);
        // veins: only the sides (no top, bottom or palm), forearm and hand
        int open = OPEN_TOP | OPEN_BOTTOM | OPEN_INNER;
        b.box(x0, cuffTop + 2.7f, z0, x1, wrist - 1.2f, z1, VEINS, VEINS, VEINS, VEINS, VEINS, VEINS, open);
        b.box(x0, wrist, z0, x1, bottom - 1.7f, z1, VEINS_HAND, VEINS_HAND, VEINS_HAND, VEINS_HAND, VEINS_HAND, VEINS_HAND, open);
        // the eye, set in its bone frame on the outer side
        float out = arm.minX - SHELL - .3f;
        b.side(out, wrist + 1.05f, -1.45f, wrist + 2.85f, 1.45f, EYE);
    }

    // ---- building, with the outer side mirrored for a left arm

    static final int OPEN_NONE = 0, OPEN_TOP = 1, OPEN_BOTTOM = 2, OPEN_FRONT = 4, OPEN_BACK = 8, OPEN_OUTER = 16, OPEN_INNER = 32;

    /** Adds boxes built as for a right arm (outer side -x), mirrored for a left one. */
    static final class Builder {
        private final QuadMesh mesh;
        private final Arm arm;
        private final Bend bend;

        Builder(QuadMesh mesh, Arm arm) {
            this(mesh, arm, null);
        }

        private Builder(QuadMesh mesh, Arm arm, Bend bend) {
            this.mesh = mesh;
            this.arm = arm;
            this.bend = bend;
        }

        /** The same builder, swinging everything below y = 'top' toward the back by 'sway' (a rope hanging from top). */
        Builder bent(float top, float sway) {
            return new Builder(mesh, arm, (x, y, z) -> new float[]{x, y, z + sway * Math.max(0, y - top) * .14f});
        }

        private float[] p(float x, float y, float z) {
            float[] at = bend == null ? new float[]{x, y, z} : bend.apply(x, y, z);
            if (!arm.right) at[0] = 2 * arm.centerX() - at[0];
            return at;
        }

        private void quad(float[] a, float[] b, float[] c, float[] d, QuadMesh.Rect rect, float fx, float fy, float fz) {
            mesh.quad(a, b, c, d, rect, arm.right ? fx : -fx, fy, fz);
        }

        /** A box, each face its own rect: front (-z), back (+z), outer (-x), inner (+x), top (-y), bottom (+y). */
        void box(float x0, float y0, float z0, float x1, float y1, float z1,
                 QuadMesh.Rect front, QuadMesh.Rect back, QuadMesh.Rect outer, QuadMesh.Rect inner,
                 QuadMesh.Rect top, QuadMesh.Rect bottom, int open) {
            float[] p000 = p(x0, y0, z0), p100 = p(x1, y0, z0), p110 = p(x1, y1, z0), p010 = p(x0, y1, z0);
            float[] p001 = p(x0, y0, z1), p101 = p(x1, y0, z1), p111 = p(x1, y1, z1), p011 = p(x0, y1, z1);
            if ((open & OPEN_FRONT) == 0) quad(p100, p000, p010, p110, front, 0, 0, -1);
            if ((open & OPEN_BACK) == 0) quad(p001, p101, p111, p011, back, 0, 0, 1);
            if ((open & OPEN_OUTER) == 0) quad(p000, p001, p011, p010, outer, -1, 0, 0);
            if ((open & OPEN_INNER) == 0) quad(p101, p100, p110, p111, inner, 1, 0, 0);
            if ((open & OPEN_TOP) == 0) quad(p001, p101, p100, p000, top, 0, -1, 0);
            if ((open & OPEN_BOTTOM) == 0) quad(p010, p110, p111, p011, bottom, 0, 1, 0);
        }

        /** The four side walls of a box seen from inside (a cuff you can look into). */
        void inside(float x0, float y0, float z0, float x1, float y1, float z1, QuadMesh.Rect rect) {
            float[] p000 = p(x0, y0, z0), p100 = p(x1, y0, z0), p110 = p(x1, y1, z0), p010 = p(x0, y1, z0);
            float[] p001 = p(x0, y0, z1), p101 = p(x1, y0, z1), p111 = p(x1, y1, z1), p011 = p(x0, y1, z1);
            quad(p000, p100, p110, p010, rect, 0, 0, 1);
            quad(p101, p001, p011, p111, rect, 0, 0, -1);
            quad(p001, p000, p010, p011, rect, 1, 0, 0);
            quad(p100, p101, p111, p110, rect, -1, 0, 0);
        }

        /** One face on the outer side at x, facing out, from (y0, z0) to (y1, z1). */
        void side(float x, float y0, float z0, float y1, float z1, QuadMesh.Rect rect) {
            quad(p(x, y0, z0), p(x, y0, z1), p(x, y1, z1), p(x, y1, z0), rect, -1, 0, 0);
        }
    }
}
