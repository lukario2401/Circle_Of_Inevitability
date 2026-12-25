import net.lukario.circleofinevitability.client.fate_spindle.SpindleMotion;
import net.lukario.circleofinevitability.client.fate_spindle.SpindleShape;
import net.lukario.circleofinevitability.client.uniqueness.HandPlace;
import net.lukario.circleofinevitability.client.uniqueness.QuadMesh;

import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;

/**
 * Writes The Fate Spindle (SpindleShape) for preview.py, to standard output: for each picture asked for, the number of lit
 * faces, the number of glow faces, then four corners a face, eight floats a corner (x y z u v nx ny nz), all big-endian.
 * Each argument is one picture, its parts joined by commas:
 *
 *   where,state,age[,name=value]...
 *     where: still, or hand:right|left:wide|slim:third|first (in the arm's pixels, as HandGear asks for it)
 *     state: sealed, unsealed, gatherer, weaver, judge, sealing, playing (unsealed), playing_sealed
 *     name=value: open, loose, gather, weave, judge, play, spun, run, gazeX, gazeY (instead of what the state settles in),
 *                 far=1 (as it is drawn far off), steps=N (N ticks after it was unsealed, eased)
 *
 *   J=src/main/java/net/lukario/circleofinevitability/client
 *   javac -d /tmp/spindle $J/uniqueness/{QuadMesh,HandPlace}.java $J/fate_spindle/Spindle{Shape,Pen,Eye,Thread,Motion}.java \
 *       tools/model_gen/fate_spindle/SpindleDump.java
 *   java -cp /tmp/spindle SpindleDump still,sealed,40 > /tmp/spindle.bin
 */
public class SpindleDump {
    public static void main(String[] args) throws IOException {
        // (not System.out: that one keeps a failed write to itself)
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(FileDescriptor.out)))) {
            for (String picture : args) write(out, picture.split(","));
        }
    }

    private static SpindleMotion.Target target(String state) {
        return switch (state) {
            case "sealed" -> SpindleMotion.target(false, -1, false, false);
            case "unsealed" -> SpindleMotion.target(true, -1, false, false);
            case "gatherer" -> SpindleMotion.target(true, 0, false, false);
            case "weaver" -> SpindleMotion.target(true, 1, false, false);
            case "judge" -> SpindleMotion.target(true, 2, false, false);
            case "sealing" -> SpindleMotion.target(true, -1, true, false);
            case "playing" -> SpindleMotion.target(true, -1, false, true);
            case "playing_sealed" -> SpindleMotion.target(false, -1, false, true);
            default -> throw new IllegalArgumentException(state);
        };
    }

    private static void write(DataOutputStream out, String[] part) throws IOException {
        float age = Float.parseFloat(part[2]);
        SpindleShape.Look look = SpindleMotion.settled(target(part[1]), age);
        float[] v = {look.open(), look.loose(), look.gather(), look.weave(), look.judge(), look.play(), look.spun(), look.run(), look.gazeX(), look.gazeY()};
        String[] names = {"open", "loose", "gather", "weave", "judge", "play", "spun", "run", "gazeX", "gazeY"};
        boolean fine = true;
        for (int i = 3; i < part.length; i++) {
            String[] set = part[i].split("=");
            if (set[0].equals("far")) fine = false;
            if (set[0].equals("steps")) {
                SpindleMotion motion = new SpindleMotion();
                float ticks = Float.parseFloat(set[1]);
                motion.step(age - ticks, target("sealed"));
                for (float t = .5f; t < ticks; t += .5f) motion.step(age - ticks + t, target(part[1]));
                look = motion.step(age, target(part[1]));
                v = new float[]{look.open(), look.loose(), look.gather(), look.weave(), look.judge(), look.play(), look.spun(), look.run(), look.gazeX(), look.gazeY()};
            }
            for (int k = 0; k < names.length; k++) if (names[k].equals(set[0])) v[k] = Float.parseFloat(set[1]);
        }
        look = new SpindleShape.Look(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8], v[9]);
        String[] where = part[0].split(":");
        boolean first = where.length > 3 && where[3].equals("first");
        HandPlace place = where[0].equals("still") ? HandPlace.still()
                : SpindleShape.inHand(where[1].equals("right"), where[2].equals("slim"), first, age);
        QuadMesh lit = new QuadMesh(SpindleShape.TEXTURE_WIDTH, SpindleShape.TEXTURE_HEIGHT);
        QuadMesh glow = new QuadMesh(SpindleShape.TEXTURE_WIDTH, SpindleShape.TEXTURE_HEIGHT);
        SpindleShape.spindle(lit, glow, place, age, look, fine, first);
        out.writeInt(lit.size());
        out.writeInt(glow.size());
        for (QuadMesh mesh : new QuadMesh[]{lit, glow}) {
            IOException[] failed = {null};
            mesh.emit((x, y, z, u, w, nx, ny, nz) -> {
                try {
                    for (float f : new float[]{x, y, z, u, w, nx, ny, nz}) out.writeFloat(f);
                } catch (IOException e) {
                    failed[0] = e;
                }
            });
            if (failed[0] != null) throw failed[0];
        }
    }
}
