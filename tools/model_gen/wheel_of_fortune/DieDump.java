import net.lukario.circleofinevitability.client.uniqueness.QuadMesh;
import net.lukario.circleofinevitability.client.wheel_of_fortune.DieMotion;
import net.lukario.circleofinevitability.client.wheel_of_fortune.DieShape;

/**
 * Writes the die in a wide right hand (DieShape posed by DieMotion, placed as WheelOfFortuneDie.inHand places it) as
 * JSON for preview.py: {"lit": [[x,y,z,u,v]*4 ...], "glow": [...], "flash": f}. Args: face age rollStart seed [size].
 *
 *   javac -d /tmp/die-dump src/main/java/net/lukario/circleofinevitability/client/uniqueness/QuadMesh.java \
 *       src/main/java/net/lukario/circleofinevitability/client/wheel_of_fortune/DieShape.java \
 *       src/main/java/net/lukario/circleofinevitability/client/wheel_of_fortune/DieMotion.java tools/model_gen/wheel_of_fortune/DieDump.java
 *   java -cp /tmp/die-dump DieDump 6 112 100 3 > /tmp/die.json
 */
public class DieDump {
    public static void main(String[] args) {
        int face = Integer.parseInt(args[0]);
        float age = Float.parseFloat(args[1]), start = Float.parseFloat(args[2]);
        int seed = Integer.parseInt(args[3]);
        float size = args.length > 4 ? Float.parseFloat(args[4]) : 4f;   // WheelOfFortuneDie.SIZE
        DieMotion.Pose pose = DieMotion.pose(age, face, start, seed);
        // WheelOfFortuneDie.inHand(right, wide, size, lift, forward): GRIP .2, FORWARD 1.6
        float x = -1, y = 10 + size * (.5f - .2f) - pose.lift(), z = -1.6f - pose.forward();
        QuadMesh lit = new QuadMesh(64, 64), glow = new QuadMesh(64, 64);
        DieShape.die(lit, glow, x, y, z, size, pose.turn());
        System.out.println("{\"lit\": " + json(lit) + ", \"glow\": " + json(glow) + ", \"flash\": " + pose.flash() + "}");
    }

    private static String json(QuadMesh mesh) {
        StringBuilder sb = new StringBuilder("[");
        int[] n = {0};
        mesh.emit((x, y, z, u, v, nx, ny, nz) -> {
            if (n[0] % 4 == 0) sb.append(n[0] == 0 ? "[" : ",[");
            sb.append(n[0] % 4 == 0 ? "" : ",").append(String.format("[%.4f,%.4f,%.4f,%.5f,%.5f]", x, y, z, u, v));
            if (n[0] % 4 == 3) sb.append("]");
            n[0]++;
        });
        return sb.append("]").toString();
    }
}
