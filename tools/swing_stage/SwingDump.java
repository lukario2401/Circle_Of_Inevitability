package stage;

import net.lukario.circleofinevitability.client.animation.SwingAnimation;
import net.lukario.circleofinevitability.client.animation.SwingAnimation.Pose;
import net.lukario.circleofinevitability.client.animation.SwingAnimations;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.Locale;
import java.util.StringJoiner;

/**
 * Says where everything is during a swing: for swing_stage.py, which compiles this with the mod's own SwingAnimation classes.
 * In: one line per swing, "id;time,time,...;previous id;time the previous one was interrupted at" (times in ticks, the last two may be missing).
 * Out: one line of JSON per swing.
 */
public final class SwingDump {
    private SwingDump() {}

    static float[] values(Pose p) {
        return new float[]{p.itemX, p.itemY, p.itemZ, p.itemPitch, p.itemYaw, p.itemRoll, p.itemScale, p.armPitch, p.armYaw, p.armRoll, p.bodyYaw,
                p.holdPitch, p.holdYaw, p.holdRoll, p.offPitch, p.offYaw, p.offRoll, p.weight};
    }

    static String row(float[] values) {
        StringJoiner row = new StringJoiner(",", "[", "]");
        for (float v : values) row.add(String.format(Locale.ROOT, "%.5f", v));
        return row.toString();
    }

    public static void main(String[] args) throws Exception {
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
        for (String line; (line = in.readLine()) != null; ) {
            String[] part = line.split(";");
            if (part[0].equals("ids")) {
                System.out.println("{\"ids\":[\"" + String.join("\",\"", SwingAnimations.ids()) + "\"]}");
                continue;
            }
            SwingAnimation swing = SwingAnimations.get(part[0]);
            if (swing == null) {
                System.out.println("{\"error\":\"no swing " + part[0] + "\"}");
                continue;
            }
            Pose from = null;
            if (part.length > 3) {
                SwingAnimation before = SwingAnimations.get(part[2]);
                from = before.sample(Float.parseFloat(part[3]) / before.ticks());
            }
            StringJoiner poses = new StringJoiner(",", "[", "]"), keys = new StringJoiner(",", "[", "]");
            for (String t : part[1].split(",")) poses.add(row(values(swing.sample(Float.parseFloat(t) / swing.ticks(), from))));
            for (SwingAnimation.Keyframe key : swing.keyframes()) keys.add(String.format(Locale.ROOT, "%.3f", key.at() * swing.ticks()));
            System.out.println("{\"id\":\"" + swing.id() + "\",\"ticks\":" + swing.ticks() + ",\"keys\":" + keys + ",\"poses\":" + poses + "}");
        }
    }
}
