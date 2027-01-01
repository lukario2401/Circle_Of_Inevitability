package net.lukario.circleofinevitability.client.animation;

import net.lukario.circleofinevitability.client.animation.SwingAnimation.Pose;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

/**
 * Standalone checks of the forged weapons' swings: there, as long as the server's table says, the blade in the middle of the view
 * (or the arm stretched out) when the blow lands, and no jumps. Run it from the project folder:
 *   python3 tools/swing_stage/swing_stage.py test
 * (it compiles this beside SwingAnimation with a stand-in for SwingTuning, which needs the game).
 */
public final class SpiritForgeSwingsTest {

    /** id without the number, how many steps, ticks of each (the last one's after the comma), impact of each, blade in pixels, 't' = thrusts. */
    private static final String[][] CHAINS = {
            {"spirit_dagger", "9 9 9 9 11", "2 2 2 2 2", "12", "tcctp"},
            {"spirit_sword", "15 15 15 18", "3 3 3 4", "21", "cccc"},
            {"spirit_rapier", "11 11 13", "2 2 2", "25", "ttt"},
            {"spirit_katana", "16 16 16 18", "2 3 3 3", "25", "cccc"},
            {"spirit_scythe", "24 24 28", "6 6 6", "22", "ccc"},
            {"spirit_spear", "19 19 19 23", "4 4 4 5", "30", "tttc"},
    };

    /** The signature moves: id, ticks, the ticks that matter, blade in pixels, 't' thrusts, 'c' a cut, 'p' only a pose, from and until when the weapon is in the hand. */
    private static final String[][] MOVES = {
            {"spirit_move_dagger", "12", "2", "12", "p", "0", "12"},
            {"spirit_move_sword", "20", "5", "21", "c", "0", "20"},
            {"spirit_move_rapier", "18", "3 5 7 9 12", "25", "t", "0", "18"},
            {"spirit_move_katana", "22", "5.5", "25", "c", "0", "22"},
            {"spirit_move_scythe", "30", "14", "22", "c", "0", "30"},
            {"spirit_move_spear", "14", "5", "30", "t", "0", "5"},
            {"spirit_move_spear_catch", "10", "2", "30", "p", "2", "10"},
    };

    private static void check(boolean right, String what) {
        if (!right) throw new AssertionError(what);
    }

    // ---------- where the blade is (as FirstPersonSwing and ThirdPersonSwing place it; tools/swing_stage/render.py draws the same)

    private static double[] turn(int axis, double degrees, double[] v) {
        double a = Math.toRadians(degrees), c = Math.cos(a), s = Math.sin(a);
        int i = (axis + 1) % 3, j = (axis + 2) % 3;
        double[] out = v.clone();
        out[i] = v[i] * c - v[j] * s;
        out[j] = v[i] * s + v[j] * c;
        return out;
    }

    /** First person: {fist, tip}, x right, y up, z towards the eye. */
    private static double[][] seen(Pose p, double pixels) {
        double w = p.weight, far = pixels * .68 / 16 * p.itemScale * (1 + (SwingAnimations.FIRST_PERSON_SCALE - 1) * w), lean = Math.toRadians(20);
        double[] hand = {.56 + SwingAnimations.FIRST_PERSON_OFFSET_X * w + p.itemX, -.52 + SwingAnimations.FIRST_PERSON_OFFSET_Y * w + p.itemY,
                -.72 + SwingAnimations.FIRST_PERSON_OFFSET_Z * w + p.itemZ};
        double[] way = turn(2, p.itemRoll, turn(1, p.itemYaw, turn(0, p.itemPitch, new double[]{0, Math.cos(lean), Math.sin(lean)})));
        return new double[][]{hand, {hand[0] + way[0] * far, hand[1] + way[1] * far, hand[2] + way[2] * far}};
    }

    /** Third person: the way the blade points, x right, y up, z ahead. */
    private static double[] held(Pose p) {
        double lean = Math.toRadians(-10);
        double[] v = turn(2, p.holdRoll, turn(1, p.holdYaw, turn(0, -p.holdPitch, new double[]{0, Math.cos(lean), Math.sin(lean)})));
        v = turn(0, -90, turn(1, 180, v));                                                          // vanilla's ItemInHandLayer
        v = turn(2, p.armRoll, turn(1, p.armYaw + p.bodyYaw, turn(0, p.armPitch, v)));
        return new double[]{-v[0], -v[1], -v[2]};                                                   // the model is drawn upside down and turned round
    }

    private static double angle(double[] a, double[] b) {
        double dot = 0, x = 0, y = 0;
        for (int i = 0; i < 3; i++) { dot += a[i] * b[i]; x += a[i] * a[i]; y += b[i] * b[i]; }
        return Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, dot / Math.sqrt(x * y)))));
    }

    private static double[] minus(double[] a, double[] b) { return new double[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]}; }

    private static boolean onScreen(double[] p) { return p[2] < -.05 && Math.abs(p[0] / p[2]) < 1.245 && Math.abs(p[1] / p[2]) < .7; }

    private static void atRest(Pose p, String what) {
        for (float v : new float[]{p.itemX, p.itemY, p.itemZ, p.itemPitch, p.itemYaw, p.itemRoll, p.itemScale - 1, p.armPitch, p.armYaw, p.armRoll, p.bodyYaw,
                p.holdPitch, p.holdYaw, p.holdRoll, p.offPitch, p.offYaw, p.offRoll, p.weight}) check(Math.abs(v) < 1e-4, what + " is not at rest");
    }

    // ---------- the checks

    private static void step(String id, int ticks, double[] impacts, double pixels, char kind, double since, double until) {
        SwingAnimation swing = SwingAnimations.get(id);
        check(swing != null, id + " is missing");
        check(swing.ticks() == ticks, id + " lasts " + swing.ticks() + ", not " + ticks);
        atRest(swing.sample(0), id + " at its start");
        atRest(swing.sample(1), id + " at its end");

        // the impacts: a cut's blade passes the middle of the view, across the way it goes; a thrust is as deep as it gets
        float[] before = new float[impacts.length], after = new float[impacts.length];
        for (int i = 0; i < impacts.length; i++) {
            double impact = impacts[i];
            after[i] = 1;
            for (SwingAnimation.Keyframe key : swing.keyframes()) {
                float at = key.at() * ticks;
                if (at > 0 && at < impact - .05f) before[i] = key.at();
                if (at > impact + .05f && key.at() < after[i]) after[i] = key.at();
            }
            Pose there = swing.sample((float) impact / ticks);
            if (kind == 'c') {
                double[] from = seen(swing.sample(before[i]), pixels)[1], to = seen(swing.sample(after[i]), pixels)[1], now;
                double x = to[0] / -to[2] - from[0] / -from[2], y = to[1] / -to[2] - from[1] / -from[2], crossed = -1;
                for (float t = before[i] * ticks; t <= after[i] * ticks && crossed < 0; t += .01f) {
                    now = seen(swing.sample(t / ticks), pixels)[1];
                    if (now[0] / -now[2] * x + now[1] / -now[2] * y >= 0) crossed = t;
                }
                check(Math.abs(crossed - impact) <= .5, id + " passes the middle at tick " + crossed + ", the blow lands at " + impact);
            } else if (kind == 't') {
                boolean one = impacts.length == 1;                                                  // (of several each is the deepest of its own time)
                double deepest = 0, deep = -seen(there, pixels)[1][2], start = -seen(swing.sample(before[i]), pixels)[1][2];
                for (float t = one ? 0 : before[i] * ticks; t <= (one ? Math.min(ticks, until) : after[i] * ticks); t += .05f)
                    deepest = Math.max(deepest, -seen(swing.sample(t / ticks), pixels)[1][2]);
                check(deep >= deepest - .02 && deep > start + .15, id + " is not stretched out at tick " + impact + ": " + deep + " of " + deepest + ", from " + start);
            }
            double[] ahead = held(there);
            if (kind != 'p') check(ahead[2] > .75, id + " does not point ahead in third person at tick " + impact + ": " + ahead[2]);
            if (kind != 'p' || pixels < 20) check(onScreen(seen(there, pixels)[1]), id + ": the tip is out of sight at tick " + impact);
        }

        // no jumps: 60 frames a second, 3 to a tick
        Pose last = swing.sample(0);
        for (int i = 1; i <= ticks * 3; i++) {
            float at = i / (ticks * 3f);
            Pose pose = swing.sample(at);
            boolean cutting = false;
            for (int k = 0; k < impacts.length; k++) cutting |= at >= before[k] && at <= after[k] + .5f / ticks;
            double[][] a = seen(last, pixels), b = seen(pose, pixels);
            boolean away = (i - 1) / 3.0 < since - .01 || i / 3.0 > until + .01;                     // it is not in the hand
            boolean hidden = away || !onScreen(a[0]) && !onScreen(a[1]) || !onScreen(b[0]) && !onScreen(b[1]);
            String where = id + " jumps at tick " + i / 3f + ": ";
            if (!hidden) {
                double turned = angle(minus(a[1], a[0]), minus(b[1], b[0])), moved = Math.sqrt(Math.pow(a[0][0] - b[0][0], 2) + Math.pow(a[0][1] - b[0][1], 2) + Math.pow(a[0][2] - b[0][2], 2));
                check(turned < (cutting ? 95 : 75), where + "blade turned " + turned);
                check(moved < (cutting ? .8 : .45), where + "hand moved " + moved);
            }
            double whirl = Math.abs(Math.IEEEremainder(pose.bodyYaw - last.bodyYaw, 360));
            check(whirl < (cutting ? 65 : 40), where + "body turned " + whirl);
            if (!away) check(angle(held(last), held(pose)) < (cutting ? 110 : 80), where + "blade in third person turned " + angle(held(last), held(pose)));
            last = pose;
        }
    }

    public static void main(String[] args) throws Exception {
        SpiritForgeSwings.registerAll();
        Path table = Path.of("src/main/java/net/lukario/circleofinevitability/item/spirit_forge/AttackChains.java");
        String server = Files.exists(table) ? Files.readString(table) : null;
        int steps = 0;
        for (String[] chain : CHAINS) {
            String[] ticks = chain[1].split(" "), impacts = chain[2].split(" ");
            for (int i = 0; i < ticks.length; i++, steps++) {
                String id = chain[0] + "_" + (i + 1);
                step(id, Integer.parseInt(ticks[i]), new double[]{Integer.parseInt(impacts[i])}, Double.parseDouble(chain[3]), chain[4].charAt(i), 0, 99);
                if (server != null && server.contains("new Step(\""))
                    check(Pattern.compile("\"" + id + "\",\\s*" + ticks[i] + ",\\s*" + impacts[i] + ",").matcher(server).find(), id + ": AttackChains has other numbers");
            }
            check(SwingAnimations.get(chain[0] + "_" + (ticks.length + 1)) == null, chain[0] + " has more steps than this test knows");
        }
        for (String[] move : MOVES) {
            double[] impacts = java.util.Arrays.stream(move[2].split(" ")).mapToDouble(Double::parseDouble).toArray();
            step(move[0], Integer.parseInt(move[1]), impacts, Double.parseDouble(move[3]), move[4].charAt(0), Double.parseDouble(move[5]), Double.parseDouble(move[6]));
        }
        System.out.println("Spirit Forge swings: " + steps + " steps and " + MOVES.length + " moves, in time with their blows and without a jump.");
    }
}
