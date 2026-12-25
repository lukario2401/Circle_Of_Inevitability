package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;
import film.Film;
import net.lukario.circleofinevitability.status.HiddenBody;
import java.io.File;
import java.util.*;

/**
 * Every display of /chaosprimogenitorfx (SHOWS of the Preview classes), each from where it is seen best. A new display needs a Shot only if no
 * prefix here fits it: the first that fits counts. PIG=1 in the environment: the target is a pig everywhere; SELF=1: it is you.
 */
public class Reel {
    /** shots: the ticks a picture is taken at. far: how far off the target stands. bodies: both, you, none, worn (your body is gone, not what is on it), figure (the other one is hidden: only what stands in its place). camera: eye x y z, target x y z, field of view. */
    record Shot(String prefix, double far, String bodies, String shots, double... camera) {}

    /** You from the front; the other one from the front and near; both from the side; from above. */
    static final double[] FRONT = {1.9, 2.0, 3.7, 0, 1.15, .2, 50}, CLOSE = {-2.2, 2.0, .8, 0, 1.2, 3.4, 50}, BOTH = {-5.4, 2.6, .6, 0, 1.1, 2.4, 54}, WIDE = {8, 6, -7, 0, .6, 3.4, 56}, HIGH = {13, 10, -13, 0, 0, 1, 56};
    static final List<Shot> SHOTS = List.of(
        new Shot("life_drawn", 4, "both", "2,4,7,10", BOTH), new Shot("blood_pays", 4, "you", "3,6,10,16", FRONT), new Shot("open_wound", 3.4, "both", "4,12", CLOSE),
        new Shot("intimidate", 5, "both", "4,9,14,34", 3.4, 3.4, 7.8, 0, 1.4, .8, 58), new Shot("cowed_you", 5, "you", "5,12", FRONT), new Shot("cowed", 3.4, "both", "4,8,30", CLOSE),
        new Shot("merciless_hard", 2.8, "both", "2,4,6,10", -4.6, 2.8, .4, 0, 1.5, 1.8, 58), new Shot("merciless", 2.6, "both", "2,3,5,9", -3.6, 2.2, .4, 0, 1.2, 1.7, 54), new Shot("shield", 1.1, "both", "3,12,18,37,47", -3.2, 2.5, 3.4, 0, 1.2, .8, 56),
        new Shot("shakedown", 3.4, "both", "6,12,18,24", BOTH), new Shot("exit", 5, "you", "3,8,14,24", -7, 3, 2.4, 0, 1, 2.6, 54),
        new Shot("prune", 3.2, "both", "4,7,12,20", -3.8, 2.7, .6, 0, 1.1, 2.4, 54), new Shot("mow", 5, "you", "3,5,7,9,14", 5.6, 5.4, -5.6, 0, .4, .9, 58), new Shot("bed_scorpionwort", 5, "you", "8,32,95,112", -2.2, 2.3, 1.0, 0, .55, 3, 48), new Shot("bed_", 5, "you", "50,95", -2.2, 2.3, 1.0, 0, .55, 3, 48),
        new Shot("concoct", 5, "you", "6,12,20,28", 1.4, 1.9, 2.9, 0, 1.2, .3, 46), new Shot("drunk_", 5, "you", "7,20,28", FRONT), new Shot("breaks_", 5, "you", "4,12", -4.6, 3.4, .6, 0, .6, 5, 56),
        new Shot("breath_stops_you", 5, "you", "9,13", FRONT), new Shot("breath_stops", 3.4, "both", "5,9,13", CLOSE), new Shot("hedge", 5, "both", "4,9,14,60,98,112", -6.4, 4.2, -1.2, 0, 1.2, 6, 58),
        new Shot("circle", 4, "both", "8,24,80,190,206,242", -3.6, 3.9, .4, 0, .1, 4, 50), new Shot("lands", 5, "both", "6,16,40,90,150", HIGH), new Shot("soul_gone", 5, "worn", "3,8,14", FRONT), new Shot("soul_comes", 4, "both", "3,8,13", BOTH),
        new Shot("blood_rises", 5, "you", "5,10,15,22", -4.6, 2.8, .2, 0, .9, 2.6, 54), new Shot("blood_figure", 3.6, "figure", "6,24,30,42,84", -2.4, 2.1, .6, 0, 1.0, 3.4, 52), new Shot("blood_double", 3.6, "figure", "20,25,30", -2.4, 2.1, .6, 0, 1.0, 3.4, 48), new Shot("corpse", 3.4, "both", "3,10,40", CLOSE),
        new Shot("armour", 5, "you", "4,9,30,82,86", FRONT), new Shot("life_burning_you", 5, "you", "20", FRONT), new Shot("life_burning", 3.4, "both", "6,20,30", CLOSE), new Shot("burns_itself", 5, "you", "4,12,60", FRONT),
        new Shot("evil_word", 9, "both", "4,8,14,20", -6, 3.8, 6.4, 0, 1.0, 2.0, 60), new Shot("word_you", 5, "you", "12", FRONT), new Shot("word_", 3.0, "both", "9,24", -1.5, 2.3, .4, 0, 1.9, 3, 46),
        new Shot("black_flame_leaps", 5, "both", "3,6,9,30", -6, 3.2, -2, 0, 1, 2, 60), new Shot("black_flame", 6, "both", "2,4,8,40", -5.6, 2.7, 1.4, 0, 1.1, 3.6, 54), new Shot("new_life", 5, "you", "6,14,28,40,47,56,70", -4.6, 2.9, -.6, 0, 1.4, 1.7, 56), new Shot("command", 4, "both", "4,8,60", -3.4, 2.4, .8, 0, 1.5, 3.4, 52),
        new Shot("seed_flies", 5, "you", "3,6,11", -5.6, 3.2, 1.4, 0, 1.2, 4, 58), new Shot("carries_you", 5, "you", "12", FRONT), new Shot("carries_", 3, "both", "8,17", 2.3, 2.2, 5.0, 0, 1.2, 3, 46), new Shot("seed_dies", 3.4, "both", "4,12", CLOSE), new Shot("seed_leaps", 3.4, "both", "4,8,11", -3.6, 2.6, 2, 0, 1.2, 5, 60),
        new Shot("born", 3.6, "both", "5,11,18,30,50", -2.9, 2.4, .8, 0, .9, 3.6, 54), new Shot("sprig", 3, "both", "30,60", CLOSE), new Shot("grown_up", 3.4, "both", "24,32,60", CLOSE), new Shot("child_falls", 4, "both", "6,12,18", BOTH), new Shot("thornling", 3, "figure", "4,7,24,60", -1.6, 1.5, 1.4, 0, .4, 3, 44),
        new Shot("second_heart", 3.0, "both", "5,11", -1.3, 1.9, 1.0, 0, 1.2, 3, 46), new Shot("heart_takes_you", 5, "you", "5,16,26,30", FRONT), new Shot("heart_takes", 3.4, "both", "4,16,26,32", CLOSE), new Shot("tree_listens", 5, "none", "10,34,64", 1.7, 2.2, .7, -.4, 1.5, 2.6, 46),
        new Shot("nest", 5, "you", "20,70,110,150,170,186,200", -1.5, 1.7, 1.1, 0, .3, 2.5, 46), new Shot("harvest", 5, "you", "5,12,20,30", HIGH), new Shot("torn_out", 3.4, "both", "4,9,16,22", -2.8, 2.6, .2, 0, 1.7, 3.4, 54),
        new Shot("bestow_yourself", 5, "you", "8,20,40", FRONT), new Shot("bestow_burns", 3.4, "both", "4,12,20", CLOSE), new Shot("bestow", 3.8, "both", "5,14,26,44", -3.2, 2.6, .8, 0, 1.0, 3.2, 54), new Shot("blooms", 5, "you", "8,18,40", -7, 5, -.4, 0, .4, 5, 56),
        new Shot("surgery_foe", 2, "both", "14,30,39,48", -2.3, 2.2, .3, 0, 1.2, 1.6, 52), new Shot("surgery", 2, "both", "6,14,30,48", -2.3, 2.2, .3, 0, 1.2, 1.6, 52), new Shot("stands_on_you", 5, "you", "30", FRONT), new Shot("stands_on", 3.4, "both", "4,10,40", -2.4, 2.2, .6, 0, 1.5, 3.4, 56),
        new Shot("merge_shell", 5, "you", "8,14,60,99", 2.2, 2.0, -2.8, 0, 1.2, .8, 54), new Shot("merge", 5, "you", "3,8,14,22,43,85", 2.6, 2.3, -1.6, 0, 1.2, 1.8, 54), new Shot("teem", 5, "you", "8,30,70", -4.4, 3.6, .2, 0, .2, 4, 56),
        new Shot("shared_claws", 5, "both", "3,8,24", -5, 3.6, 0, 0, .6, 5, 56), new Shot("shared_fruit", 5, "you", "6,17,24,40", -3, 2.4, .8, 0, .9, 4, 52), new Shot("shared_blossoms", 5, "you", "8,30", 0, 1.8, .4, 0, .4, 3, 56), new Shot("shared_birth_light", 5, "you", "4,14", BOTH));

    public static void main(String[] a) throws Exception {
        Film.begin();
        File f = new File(a[0]);
        f.mkdirs();
        for (PrimogenitorFxPreview.Show show : PrimogenitorFxPreview.SHOWS) {
            if (a.length > 1 && Arrays.stream(a, 1, a.length).noneMatch(show.name()::startsWith)) continue;
            Shot shot = SHOTS.stream().filter(s -> show.name().startsWith(s.prefix)).findFirst().orElseThrow(() -> new RuntimeException("no Shot for " + show.name()));
            boolean figure = shot.bodies.equals("figure");                    // their own body is hidden (HiddenBody), as in the game
            Film.film(f, show.name(), show.ticks(), figure ? "both" : shot.bodies, System.getenv("PIG") != null, shot.far, "camera", camera(shot), shot.shots.replace("", "").replace(":0", ""), (sl, you, t) -> {
                if (figure) HiddenBody.hide(t, show.ticks());
                show.play().play(sl, you, System.getenv("SELF") != null ? you : t);
            });
        }
    }

    /** From another side: CAM="x,y,z,at x,at y,at z,fov" (the one who casts stands at 0,0,0 and looks along +z). */
    private static double[] camera(Shot shot) {
        String other = System.getenv("CAM");
        return other == null ? shot.camera : Arrays.stream(other.split(",")).mapToDouble(Double::parseDouble).toArray();
    }
}
