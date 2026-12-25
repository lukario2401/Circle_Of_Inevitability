package stage;

import net.lukario.circleofinevitability.combat.Later;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * Plays the shows of a preview class (/spindlefx ...) one after the other, each in a new empty world with a player and three zombies before them,
 * and says what each sent. Arguments: where to write, then name@tick,tick... for a picture of these moments; without names all of them are played.
 */
public class Run {
    static ServerLevel sl;

    static void foe(double x, double z, float yaw) {
        LivingEntity one = new LivingEntity();
        one.lvl = sl; one.pos = new Vec3(x, 0, z); one.yRot = one.yBodyRot = yaw; one.h = 1.95f;
        Stage.foes.add(one);
        Stage.bodies.put(one.id, one);
    }

    static void world() {
        sl = new ServerLevel();
        sl.time = 1000;
        Stage.foes.clear();
        Stage.bodies.clear();
        Stage.you = new ServerPlayer();
        Stage.you.lvl = sl;
        sl.players.add(Stage.you);
        Stage.bodies.put(Stage.you.id, Stage.you);
        foe(0.6, 5, 180);
        foe(-3, 6, 200);
        foe(3.5, 7, 150);
    }

    static void tick() {
        sl.time++;
        Stage.step(sl.time);
        TickEvent.LevelTickEvent.Post post = new TickEvent.LevelTickEvent.Post();
        post.level = sl;
        Later.onLaterLevelTick(post);
    }

    /** "1012:name" -> "12:name". */
    static String since(List<String> all, long from) {
        StringBuilder b = new StringBuilder();
        for (String one : all) {
            int i = one.indexOf(':');
            b.append(Long.parseLong(one.substring(0, i)) - from).append(one.substring(i)).append("  ");
        }
        return b.toString();
    }

    public static void main(String[] args) throws Exception {
        Map<String, TreeSet<Integer>> wanted = new LinkedHashMap<>();
        for (int i = 1; i < args.length; i++) {
            String[] part = args[i].split("@");
            TreeSet<Integer> ticks = wanted.computeIfAbsent(part[0], k -> new TreeSet<>());
            if (part.length > 1) for (String t : part[1].split(",")) ticks.add(Integer.parseInt(t));
        }
        for (Shows.Show show : Shows.SHOWS) {
            if (!wanted.isEmpty() && !wanted.containsKey(show.name())) continue;
            world();
            Stage.clear();
            Stage.step(sl.time);
            long from = sl.time;
            int errors = Stage.errors;
            TreeSet<Integer> pictures = wanted.getOrDefault(show.name(), new TreeSet<>());
            show.play().play(sl, Stage.you, Stage.foes.get(0));
            for (int t = 0; t <= show.ticks() + 10; t++) {
                if (t > 0) tick();
                Stage.beforeTheirEyes(from);
                if (pictures.contains(t)) Files.writeString(Path.of(args[0], show.name() + "_" + t + ".json"), Stage.snapshot(sl.time));
            }
            List<String> left = new ArrayList<>();
            for (Stage.Model m : Stage.models) left.add(m.fx.model().getPath().replace("model_fx/", ""));
            System.out.printf("%-20s models %3d (most in a tick %2d), lines %3d, particles %3d (both in a tick %3d), keys %2d%s%s%s%n", show.name(), Stage.allModels, Stage.mostModels, Stage.allSlashes, Stage.allBits, Stage.mostParticles,
                    Stage.mostKeys, Stage.errors > errors ? "  ERRORS" : "", left.isEmpty() ? "" : "  still there: " + left, Stage.inEyes.isEmpty() ? "" : "  large before their eyes: " + Stage.inEyes);
            if (!Stage.sounds.isEmpty()) System.out.println("    sounds  " + since(Stage.sounds, from));
            if (!Stage.calls.isEmpty()) System.out.println("    calls   " + since(Stage.calls, from));
            Shows.over(Stage.you);
            for (int i = 0; i < 800; i++) tick();
        }
        System.out.println(Stage.errors + " errors");
    }
}
