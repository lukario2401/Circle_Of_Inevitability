import net.lukario.circleofinevitability.client.hanged_man.GloveShape;
import net.lukario.circleofinevitability.client.uniqueness.QuadMesh;

/**
 * Writes the worn glove's faces (GloveShape) as JSON for preview.py: {"glove": [[x,y,z,u,v]*4 ...], "glow": [...]}
 * for a wide right arm. Args: third|first, sway.
 *
 *   javac -d /tmp/glove-dump src/main/java/net/lukario/circleofinevitability/client/uniqueness/QuadMesh.java \
 *       src/main/java/net/lukario/circleofinevitability/client/hanged_man/GloveShape.java tools/model_gen/hanged_man_glove/GloveDump.java
 *   java -cp /tmp/glove-dump GloveDump third 0.4 > /tmp/glove.json
 */
public class GloveDump {
    public static void main(String[] args) {
        boolean first = args.length > 0 && args[0].equals("first");
        float sway = args.length > 1 ? Float.parseFloat(args[1]) : 0;
        boolean left = args.length > 2 && args[2].equals("left");
        GloveShape.Arm arm = GloveShape.Arm.of(!left, false);
        QuadMesh glove = new QuadMesh(64, 64), glow = new QuadMesh(64, 64);
        GloveShape.glove(glove, arm, first, sway);
        GloveShape.glow(glow, arm, first);
        System.out.println("{\"glove\": " + json(glove) + ", \"glow\": " + json(glow) + "}");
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
