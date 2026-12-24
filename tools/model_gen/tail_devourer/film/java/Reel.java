package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;
import film.Film;
import java.io.File;
import java.util.*;

/**
 * Every display of /taildevourerfx (SHOWS of the Preview classes), each from where it is seen best. A new display needs a Shot only if no
 * prefix here fits it: the first that fits counts. PIG=1 in the environment: the target is a pig everywhere; SELF=1: it is you.
 */
public class Reel {
    /** shots: the ticks a picture is taken at. far: how far off the target stands. bodies: both, you, none. camera: eye x y z, target x y z, field of view. */
    record Shot(String prefix, double far, String bodies, String shots, double... camera) {}

    static final double[] FRONT = {1.9, 2.0, 3.7, 0, 1.15, .2, 50}, CLOSE = {-2.7, 1.9, .6, 0, 1.15, 3.2, 54}, SIDE = {-5.2, 2.6, .8, 0, 1.0, 2.6, 54}, WIDE = {7, 5, 9, 0, .8, 1, 56}, TABLE = {-2.6, 2.4, 1.2, 0, 1.1, 3.6, 52};
    static final List<Shot> SHOTS = List.of(
        new Shot("hunger_", 5, "you", "4,9,16,30", FRONT), new Shot("starving", 5, "you", "3,5,9", -1.9, 1.9, 2.6, 0, 1.25, 0, 46), new Shot("loses_itself_you", 5, "you", "4,12,30,60", FRONT), new Shot("loses", 3.4, "both", "4,8,14,40", -1.8, 1.9, .5, 0, 1.3, 3.4, 52), new Shot("taste", 5, "you", "3,6,10,16", FRONT),
        new Shot("dirty_blow", 2.4, "both", "2,4,8,16", -3.2, 2.0, .6, 0, 1.05, 2.0, 54), new Shot("hungry_look", 4.5, "both", "4,10,18,29", -3.0, 2.2, 8.4, 0, 1.5, 1.8, 50), new Shot("adapt_", 5, "you", "20,52,64,72", FRONT), new Shot("scrounge", 5, "you", "3,8,14,21", -2.4, 1.9, .5, 0, .8, 2.3, 50), new Shot("gnaw", 5, "you", "4,7,12,17", FRONT),
        new Shot("bite", 2.6, "both", "2,4,5,8,12", -3.4, 2.1, .6, 0, 1.05, 2.3, 54), new Shot("crunch_block", 5, "you", "2,4,6,9", -3.6, 2.4, .4, .5, 1.4, 3.4, 54), new Shot("crunch", 2.6, "both", "2,4,6,9", -3.0, 2.0, .6, 0, 1.1, 2.4, 50),
        new Shot("finish", 3.2, "both", "2,4,6,8,13,21,26,36", -4.2, 2.8, .2, 0, 1.0, 3.0, 56), new Shot("binge", 5, "you", "3,6,8,14,22", FRONT), new Shot("belch", 6, "both", "3,6,10,16", -7.5, 3.2, 2.2, 0, 1.2, 3.4, 56),
        new Shot("read", 5, "you", "5,12,30,60", FRONT), new Shot("memory_leads", 5, "you", "10,19,26,34", -7.5, 3.6, 2.4, 0, 1.0, 4.4, 58), new Shot("memory", 5, "you", "8,15,20,30", FRONT),
        new Shot("season_", 3.4, "both", "4,10,18,26,67", -3.0, 2.4, .6, 0, 1.75, 3.2, 58), new Shot("pairing_", 3.4, "both", "4,9,14,22", -2.8, 2.4, .8, 0, 1.2, 3.4, 54), new Shot("send", 4, "both", "4,8,14,20", -4.0, 2.4, 1.0, 0, 1.0, 2.8, 54),
        new Shot("stove", 5, "you", "5,16,60,88,100,112,166", -3.4, 2.6, -.4, 0, 1.2, 3.3, 54), new Shot("carve_shot", 5, "you", "1,3,5", TABLE), new Shot("carve", 2.8, "both", "4,10,16,22,28,31", -3.4, 2.4, .4, 0, 1.1, 2.2, 56),
        new Shot("flambe", 6, "both", "4,7,11,16", -7.0, 3.4, 1.6, 0, 1.2, 3.8, 56), new Shot("dish_eaten", 5, "you", "5,9,14,19,28,40", FRONT), new Shot("serve", 3.6, "both", "2,6,11,28", -2.4, 2.2, .9, 0, 1.1, 2.8, 56), new Shot("cocktail", 9, "you", "3,6,9,12,18", -8.5, 4.6, 3.0, 0, 1.0, 6.4, 60),
        new Shot("bait", 5, "you", "4,30,70,104", -2.6, 1.9, .8, 0, .5, 2.9, 50), new Shot("shared_teeth_ring", 5, "both", "4,20,46", 12, 9, 15, 0, 0, 0, 54), new Shot("shared_teeth", 5, "both", "3,6,30", -5, 3.6, 0, 0, .6, 5, 56), new Shot("shared_sheen_wide", 5, "you", "6,14,24", 14, 10, 18, 0, 0, 0, 54), new Shot("shared_sheen", 5, "you", "6,14,24", WIDE), new Shot("shared_mask", 4, "both", "8,14,30", -1.6, 2.2, .4, 0, 2.0, 4, 50));

    public static void main(String[] a) throws Exception {
        Film.begin();
        File f = new File(a[0]);
        f.mkdirs();
        for (TailDevourerFxPreview.Show show : TailDevourerFxPreview.SHOWS) {
            if (a.length > 1 && Arrays.stream(a, 1, a.length).noneMatch(show.name()::startsWith)) continue;
            Shot shot = SHOTS.stream().filter(s -> show.name().startsWith(s.prefix)).findFirst().orElseThrow(() -> new RuntimeException("no Shot for " + show.name()));
            Film.film(f, show.name(), show.ticks(), shot.bodies, System.getenv("PIG") != null, shot.far, "camera", shot.camera, shot.shots, (sl, you, t) -> {
                if (show.name().startsWith("finish")) net.lukario.circleofinevitability.combat.Later.run(sl, 5, () -> Film.hides(t, 200));      // as in the game: it is gone
                show.play().play(sl, you, System.getenv("SELF") != null ? you : t);
            });
        }
    }
}
