package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;
import film.Film;
import java.io.File;
import java.util.*;

/** Every display of /everlastingfx (EverlastingFxPreview.SHOWS), each from where it is seen best. A new display needs a Shot only if no prefix here fits it. */
public class Reel {
    static final double[] BEHIND = {3.4, 2.7, 6.6, -.5, 2, -1.5, 54}, SIDE = {7.2, 3.2, 2.6, 0, 1.1, 2.4, 52}, YOU = {0, 1.62, 0, 0, 1.55, 5, 70}, FRONT = {1.9, 2.3, 4.6, 0, 1.2, 0, 48}, BACK = {-2.4, 2.6, -4.6, 0, 1.3, .5, 50}, TARGET = {-2.6, 2.5, 1.2, 0, 1.45, 5, 48}, WIDE = {9, 6.5, 13, 0, 1.6, 0, 54}, LADDER = {-4.6, 2.9, -2.6, .3, 1.9, 1.2, 56}, GATE = {1.5, 1.9, -1.6, 0, 2, 6, 54}, FAR = {15, 10, 20, 0, 1.5, 0, 56};
    /** shots: the ticks a picture is taken at. bodies: both, you, none. */
    record Shot(String prefix, double[] camera, String who, String bodies, String shots, boolean pig) {}
    static final List<Shot> SHOTS = List.of(
        new Shot("voice_rings", SIDE, "camera", "you", "3,7,12", false), new Shot("ripple_wide", FAR, "camera", "you", "4,12,20", false), new Shot("ripple", WIDE, "camera", "you", "4,9,15", false), new Shot("reaches", SIDE, "camera", "both", "3,6,9", false),
        new Shot("resonance", TARGET, "you", "both", "22,72,122,154,172", false), new Shot("mouthpiece", TARGET, "camera", "both", "4,14,40,183", false), new Shot("ravings_burst_messenger", WIDE, "camera", "both", "14", false), new Shot("ravings_burst", WIDE, "camera", "you", "10,24,40,52", false), new Shot("ravings_loud", YOU, "you", "both", "1", false),
        new Shot("irresistible", TARGET, "camera", "both", "4,14,60", false), new Shot("worship", LADDER, "camera", "you", "10,24,45,70", false), new Shot("contemplation", FRONT, "camera", "you", "15,35,55", false), new Shot("insight", TARGET, "camera", "both", "6,14,22,30", false),
        new Shot("gate_opens", BEHIND, "camera", "you", "14,30,50", false), new Shot("gate_closes", BEHIND, "camera", "you", "4,14,22", false), new Shot("gate_", GATE, "camera", "none", "8,22,34,60", false),
        new Shot("word_lead", TARGET, "camera", "both", "3,6,9,40", false), new Shot("word_tin", TARGET, "camera", "both", "4,10,20", false), new Shot("word_bronze", SIDE, "camera", "you", "2,5,9", false), new Shot("word_iron", new double[]{8, 4, 11, 0, 1, 4.4, 56}, "camera", "you", "3,6,12", false), new Shot("word_mixed", SIDE, "camera", "both", "2,5,9", false),
        new Shot("word_silver", TARGET, "camera", "both", "3,8,40", false), new Shot("word_gold", WIDE, "camera", "you", "3,7,13", false), new Shot("word_formless", WIDE, "camera", "you", "8,14,22,30", false),
        new Shot("intention_", TARGET, "you", "both", "12,42", true), new Shot("remark_", SIDE, "camera", "both", "5,9,16", false), new Shot("praise", TARGET, "camera", "both", "8,20,40", false), new Shot("critique_helps", TARGET, "camera", "both", "3,6", false), new Shot("critique_", FRONT, "camera", "you", "8,16,30,50", false),
        new Shot("running", FRONT, "camera", "you", "10,30", false), new Shot("warned", YOU, "you", "both", "5,27,49,71", false), new Shot("review", TARGET, "camera", "both", "10,22,27,34", false), new Shot("address", FRONT, "camera", "you", "15,52,95", false), new Shot("lays", TARGET, "camera", "both", "8,20", false),
        new Shot("let_me", FRONT, "camera", "you", "4,14,60", false), new Shot("cut_off", SIDE, "camera", "both", "2,4,8", false), new Shot("eyes", new double[]{4, 4.5, -5, 0, 1.6, 5, 58}, "camera", "both", "8,14,24,40", false), new Shot("doubt", WIDE, "camera", "you", "15,45,75", false), new Shot("hesitates", TARGET, "camera", "both", "10", false),
        new Shot("persuade", TARGET, "camera", "both", "10,18,28,38", false), new Shot("song_", WIDE, "camera", "both", "12,52,92,132,166,176,190,200", false));
    public static void main(String[] a) throws Exception {
        Film.begin();
        File f = new File(a[0]); f.mkdirs();
        for (EverlastingFxPreview.Show show : EverlastingFxPreview.SHOWS) {
            if (a.length > 1 && Arrays.stream(a, 1, a.length).noneMatch(show.name()::startsWith)) continue;
            Shot shot = SHOTS.stream().filter(s -> show.name().startsWith(s.prefix)).findFirst().orElseThrow(() -> new RuntimeException(show.name()));
            Film.film(f, show.name(), show.ticks(), shot.bodies, shot.pig, 5, shot.who, shot.camera, shot.shots, (sl, you, t) -> show.play().play(sl, you, t));
        }
    }
}
