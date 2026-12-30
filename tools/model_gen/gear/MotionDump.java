import net.lukario.circleofinevitability.client.revolver.RevolverMotion;

/**
 * Plays a script of events on a RevolverMotion and prints every frame, for film.py. Arguments: tier, last tick, step, then events "tick:what":
 * fire (a shot, one round less), dry, reload (starts one: the rounds follow by themselves), rounds=N (what is in it at the start), run, walk.
 */
public final class MotionDump {
    static final float OPEN = Float.parseFloat(System.getProperty("open", "12")), EACH = Float.parseFloat(System.getProperty("each", "9")), CLOSE = Float.parseFloat(System.getProperty("close", "10"));

    public static void main(String[] a) {
        int tier = Integer.parseInt(a[0]);
        float last = Float.parseFloat(a[1]), step = Float.parseFloat(a[2]);
        int rounds = 6;
        for (String e : a) if (e.contains("rounds=")) rounds = Integer.parseInt(e.substring(e.indexOf('=') + 1));
        RevolverMotion m = new RevolverMotion(RevolverMotion.feel(tier));
        float reload = -1, sprint = 0;
        int before = 0;
        for (float t = 0; t <= last + .001f; t += step) {
            float age = 100 + t;
            for (int i = 3; i < a.length; i++) {
                String[] e = a[i].split(":");
                if (e.length < 2) continue;
                float at = Float.parseFloat(e[0]);
                if (at > t || at <= t - step) continue;
                switch (e[1]) {
                    case "fire" -> { m.fired(age); rounds--; }
                    case "dry" -> m.dry(age);
                    case "reload" -> { reload = t; before = rounds; }
                    case "run" -> sprint = 1;
                    case "walk" -> sprint = 0;
                    default -> {}
                }
            }
            boolean reloading = false;
            if (reload >= 0) {
                float since = t - reload;
                int full = 6 - before;
                rounds = Math.min(6, before + Math.max(0, (int) Math.floor((since - OPEN) / EACH)));
                reloading = since < OPEN + full * EACH + CLOSE;
                if (!reloading) reload = -1;
            }
            m.see(age, reloading, rounds, OPEN, EACH, CLOSE);
            RevolverMotion.Frame f = m.at(age, sprint);
            StringBuilder b = new StringBuilder();
            b.append(String.format(java.util.Locale.ROOT, "%.2f %.3f %.3f %.3f %.4f %.4f %.4f %.2f %.2f %.2f %.2f %.3f %.2f %.2f %.2f %.3f %d %.3f %.3f %.3f",
                    t, f.pitch, f.yaw, f.roll, f.right, f.up, f.back, f.drum, f.hammer, f.trigger, f.crane, f.ejector, f.twirl, f.swing, f.sideways, f.flash, f.flashLook, f.aim, f.busy, f.kick));
            for (int i = 0; i < 6; i++) b.append(' ').append(f.cartridge[i] ? 1 : 0).append(' ').append(f.nose[i] ? 1 : 0).append(' ').append(String.format(java.util.Locale.ROOT, "%.3f", f.slide[i]));
            System.out.println(b);
        }
    }
}
