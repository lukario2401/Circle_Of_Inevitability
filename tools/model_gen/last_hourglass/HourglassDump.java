import net.lukario.circleofinevitability.client.last_hourglass.HourglassMotion;
import net.lukario.circleofinevitability.client.last_hourglass.HourglassShape;
import net.lukario.circleofinevitability.client.uniqueness.QuadMesh;

import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Writes The Last Hourglass (HourglassShape) for preview.py, to standard output: for each picture asked for, the
 * number of lit faces, the number of glow faces, then four corners a face, eight floats a corner (x y z u v nx ny nz),
 * all big-endian. Each argument is one picture, its parts joined by commas:
 *
 *   where,hour,state,age[,burst]
 *     where: still, or hand:right|left:wide|slim:third|first (in the arm's pixels, as HandGear asks for it)
 *     state: sealed, unsealed, sealing or running (the end, with the glass broken); burst overrides how far it is open
 *
 *   J=src/main/java/net/lukario/circleofinevitability/client
 *   javac -d /tmp/hourglass $J/uniqueness/QuadMesh.java $J/last_hourglass/Hourglass{Shape,Glass,Sand,Motion}.java \
 *       tools/model_gen/last_hourglass/HourglassDump.java
 *   java -cp /tmp/hourglass HourglassDump still,0,sealed,40 > /tmp/hourglass.bin
 */
public class HourglassDump {
    public static void main(String[] args) throws IOException {
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(System.out))) {
            for (String picture : args) write(out, picture.split(","));
        }
    }

    private static void write(DataOutputStream out, String[] part) throws IOException {
        float age = Float.parseFloat(part[3]);
        boolean running = part[2].equals("running"), sealing = part[2].equals("sealing"), unsealed = !part[2].equals("sealed");
        HourglassShape.Look look = HourglassMotion.settled(HourglassMotion.target(Integer.parseInt(part[1]), unsealed, running, sealing), age);
        if (part.length > 4)
            look = new HourglassShape.Look(look.level(), Float.parseFloat(part[4]), look.ember(), look.flow(), look.ash(), look.fallen());
        String[] where = part[0].split(":");
        HourglassShape.Place place = where[0].equals("still") ? HourglassShape.Place.still()
                : HourglassShape.inHand(where[1].equals("right"), where[2].equals("slim"), where[3].equals("first"), age);
        QuadMesh lit = new QuadMesh(HourglassShape.TEXTURE_WIDTH, HourglassShape.TEXTURE_HEIGHT);
        QuadMesh glow = new QuadMesh(HourglassShape.TEXTURE_WIDTH, HourglassShape.TEXTURE_HEIGHT);
        HourglassShape.hourglass(lit, glow, place, age, look);
        out.writeInt(lit.size());
        out.writeInt(glow.size());
        for (QuadMesh mesh : new QuadMesh[]{lit, glow}) {
            IOException[] failed = {null};
            mesh.emit((x, y, z, u, v, nx, ny, nz) -> {
                try {
                    for (float f : new float[]{x, y, z, u, v, nx, ny, nz}) out.writeFloat(f);
                } catch (IOException e) {
                    failed[0] = e;
                }
            });
            if (failed[0] != null) throw failed[0];
        }
    }
}
