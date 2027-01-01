package net.lukario.circleofinevitability.client.spirit_forge;

import net.lukario.circleofinevitability.item.spirit_forge.WeaponType;
import net.minecraft.world.phys.Vec3;

import java.util.EnumMap;
import java.util.Map;

/**
 * Where the blade of a forged weapon in a hand is, for particles on it. Plain maths: the game draws the weapon as an item, and this goes the same way
 * (the model's display, ItemInHandLayer, the arm raised 18 degrees; in your own view ItemInHandRenderer at rest), without a swing.
 *
 *   Vec3 tip = player.position().add(BladePlace.bladePoint(WeaponType.SWORD, 1, true, player.yBodyRot, player.isCrouching()));
 *
 * 'share' goes along the blade: 0 its root, 1 its tip, -1 the middle of the fist. 'aside' goes across it: -1 its cutting edge, 1 its back.
 * The numbers are those of the models. After a change of them (a new size in the hand, another blade):
 *
 *   python3 tools/model_gen/spirit_forge/auras_preview.py --check      measures the model files and says which number of ROWS is off
 */
public final class BladePlace {
    private BladePlace() {}

    /**
     * third: how large one unit of the model is, in pixels (16 a block), as others see it. x, y, z, first: in your own view, the place of the fist (pixels from
     * where the game puts a hand) and that size. wide: half the blade's width; line: its middle from the root to the tip, x and y of each point, both in units.
     */
    private record Row(double third, double x, double y, double z, double first, double wide, double[] line, double[] upTo) {}

    private static final Map<WeaponType, Row> ROWS = new EnumMap<>(WeaponType.class);
    static {
        //                       others see     your own view: x     y      z      size     half width     middle of the blade, x, y ...
        row(WeaponType.DAGGER,   .8925,                1.13, -.87,  -.35,  .714,    1.3,           0, 3,      -.15, 7.5,   .1, 12.2);
        row(WeaponType.SWORD,    .748,                 1.13, -.87,  -.35,  .5984,   1.2,           0, 4.5,    0, 21);
        row(WeaponType.RAPIER,   .7225,                1.13, -.87,  -.35,  .578,    .6,            0, 6.5,    0, 25);
        row(WeaponType.KATANA,   .85,                  .3,   -3.6,  -5.9,  .66,     1.1,           -.4, 3.5,  -.5, 8,       0, 14,      .8, 18,       1.7, 21.5,     3.6, 25.2);
        // the scythe's four numbers for your own view are those of Held('spirit_scythe', (x, y, z, size)) in polearms.py; the first is .85 * its hand_scale
        row(WeaponType.SCYTHE,   .748,                 1.6,  -7.8,  -6.2,  .95,     2.2,           -.4, 18,   -4.2, 20,     -8.6, 20.1,  -13.1, 17.8,  -16.9, 13,    -19.6, 5.1);
        row(WeaponType.SHURIKEN, .527,                 1.13, -.87,  -.35,  .4216,    4,             0, 1,      0, 8);
        row(WeaponType.SPEAR,    .85,                  .4,   -5.5,  -6,    .62,     1.7,           0, 15.4,   0, 31);
    }

    private static void row(WeaponType type, double third, double x, double y, double z, double first, double wide, double... line) {
        double[] upTo = new double[line.length / 2];                                    // how long it is up to each point, whole length 1
        for (int i = 1; i < upTo.length; i++) upTo[i] = upTo[i - 1] + Math.hypot(line[2 * i] - line[2 * i - 2], line[2 * i + 1] - line[2 * i - 1]);
        for (int i = 1; i < upTo.length; i++) upTo[i] /= upTo[upTo.length - 1];
        ROWS.put(type, new Row(third, x, y, z, first, wide, line, upTo));
    }

    private static Row row(WeaponType type) { return ROWS.getOrDefault(type, ROWS.get(WeaponType.SWORD)); }

    /** The middle of the fist on a weapon held by others: up and forward in the hand (pixels), the same for all. How far the tip leans forward there and back in your own view. */
    private static final double FIST_UP = -1.327, FIST_FORWARD = 1.439, LEANS = Math.toRadians(10), LEANS_IN_VIEW = Math.toRadians(-20);
    /** A player is drawn this large (blocks a pixel). */
    private static final double PIXEL = .9375 / 16;
    /** An arm that holds something is raised by this, and comes down by that when its owner crouches (radians). */
    private static final double RAISED = -Math.PI / 10, CROUCHED = .4;

    /**
     * A place on the blade as others see it, from the feet of its holder (blocks), the arm at rest.
     *
     * @param rightArm the arm that holds it (the left is its mirror image)
     * @param bodyYaw  where the body faces (Player.yBodyRot), not the head
     */
    public static Vec3 bladePoint(WeaponType type, double share, boolean rightArm, float bodyYaw, boolean crouching) {
        return inHand(type, share, 0, rightArm, bodyYaw, crouching, 0);
    }

    /** The same beside the blade's middle, with the arm turned further back by armTurn (radians; walking swings it, sitting raises it). */
    static Vec3 inHand(WeaponType type, double share, double aside, boolean rightArm, float bodyYaw, boolean crouching, double armTurn) {
        Row row = row(type);
        double x = x(row, share, aside), y = y(row, share, aside), sin = Math.sin(LEANS), cos = Math.cos(LEANS);
        // in the hand, then from the shoulder: down the arm, and behind it
        double up = (x * sin + y * cos) * row.third + FIST_UP, forward = (x * cos - y * sin) * row.third + FIST_FORWARD;
        double down = 10 - forward, behind = -2 - up;
        double turn = RAISED + armTurn + (crouching ? CROUCHED : 0);
        double low = down * Math.cos(turn) - behind * Math.sin(turn) + (crouching ? 5.2 : 2), back = down * Math.sin(turn) + behind * Math.cos(turn);
        double side = (rightArm ? 6 : -6) * PIXEL, yaw = Math.toRadians(bodyYaw), ahead = -back * PIXEL;
        return new Vec3(-Math.cos(yaw) * side - Math.sin(yaw) * ahead, (24.016 - low) * PIXEL - (crouching ? .125 : 0), -Math.sin(yaw) * side + Math.cos(yaw) * ahead);
    }

    /** A place on the blade in your own view: x to the right, y up, z ahead of the eye (blocks), at rest. The game draws the hand in a view 70 degrees high, whatever the player's own is. */
    static Vec3 inView(WeaponType type, double share, double aside, boolean rightArm) {
        Row row = row(type);
        double x = x(row, share, aside), y = y(row, share, aside), sin = Math.sin(LEANS_IN_VIEW), cos = Math.cos(LEANS_IN_VIEW);
        double right = .56 + row.x / 16;
        return new Vec3(rightArm ? right : -right, -.52 + (row.y + (x * sin + y * cos) * row.first) / 16, .72 - (row.z + (x * cos - y * sin) * row.first) / 16);
    }

    // ---- along the blade, in the model's units

    private static int piece(Row row, double share) {
        int i = 1;
        while (i < row.upTo.length - 1 && share > row.upTo[i]) i++;
        return i;
    }

    private static double x(Row row, double share, double aside) { return along(row, share, 0) + aside * row.wide * across(row, share, 0); }
    private static double y(Row row, double share, double aside) { return along(row, share, 1) + aside * row.wide * across(row, share, 1); }

    private static double along(Row row, double share, int axis) {
        if (share < 0) return row.line[axis] * (1 + Math.max(share, -1));               // from the root back to the fist, (0, 0)
        int i = piece(row, share);
        double t = (Math.min(share, 1) - row.upTo[i - 1]) / (row.upTo[i] - row.upTo[i - 1]);
        return row.line[2 * i - 2 + axis] * (1 - t) + row.line[2 * i + axis] * t;
    }

    /** To the right of the way to the tip: on a straight blade (1, 0), its back. */
    private static double across(Row row, double share, int axis) {
        int i = piece(row, share);
        double dx = row.line[2 * i] - row.line[2 * i - 2], dy = row.line[2 * i + 1] - row.line[2 * i - 1];
        return (axis == 0 ? dy : -dx) / Math.hypot(dx, dy);
    }
}
