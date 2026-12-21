import net.lukario.circleofinevitability.client.chaos_mist.SphereShape;
import net.lukario.circleofinevitability.client.uniqueness.QuadMesh;

/**
 * Writes the Mist Sphere (SphereShape) as JSON for preview.py: {"lit": [[x,y,z,u,v]*4 ...], "glow": [...]}, centred
 * on the origin. Args: age gray swirl [radius].
 *
 *   javac -d /tmp/sphere-dump src/main/java/net/lukario/circleofinevitability/client/uniqueness/QuadMesh.java \
 *       src/main/java/net/lukario/circleofinevitability/client/chaos_mist/SphereShape.java tools/model_gen/chaos_mist/SphereDump.java
 *   java -cp /tmp/sphere-dump SphereDump 40 0.5 1 > /tmp/sphere.json
 */
public class SphereDump {
    public static void main(String[] args) {
        float age = Float.parseFloat(args[0]), gray = Float.parseFloat(args[1]), swirl = Float.parseFloat(args[2]);
        float radius = args.length > 3 ? Float.parseFloat(args[3]) : SphereShape.RADIUS;
        QuadMesh lit = new QuadMesh(64, 64), glow = new QuadMesh(64, 64);
        SphereShape.sphere(lit, glow, 0, 0, 0, radius, age, new SphereShape.Look(gray, swirl));
        System.out.println("{\"lit\": " + json(lit) + ", \"glow\": " + json(glow) + "}");
    }

    private static String json(QuadMesh mesh) {
        StringBuilder sb = new StringBuilder("[");
        int[] n = {0};
        mesh.emit((x, y, z, u, v, nx, ny, nz) -> {
            if (n[0] % 4 == 0) sb.append(n[0] == 0 ? "[" : ",[");
            sb.append(n[0] % 4 == 0 ? "" : ",").append(String.format("[%.4f,%.4f,%.4f,%.5f,%.5f,%.4f,%.4f,%.4f]",
                    x, y, z, u, v, nx, ny, nz));
            if (n[0] % 4 == 3) sb.append("]");
            n[0]++;
        });
        return sb.append("]").toString();
    }
}
