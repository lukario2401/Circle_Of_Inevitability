package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;
import film.Film;
import java.io.File;
import java.util.*;

/** Every display of /everlastingfx and /everlastingfxhigher (SHOWS of their Preview classes), each from where it is seen best. A new display needs a Shot only if no prefix here fits it. PIG=1 in the environment: the target is a pig everywhere; SELF=1: it is you. */
public class Reel {
    static final double[] BEHIND = {3.4, 2.7, 6.6, -.5, 2, -1.5, 54}, SIDE = {7.2, 3.2, 2.6, 0, 1.1, 2.4, 52}, YOU = {0, 1.62, 0, 0, 1.55, 5, 70}, FRONT = {1.9, 2.3, 4.6, 0, 1.2, 0, 48}, BACK = {-2.4, 2.6, -4.6, 0, 1.3, .5, 50}, TARGET = {-2.6, 2.5, 1.2, 0, 1.45, 5, 48}, WIDE = {9, 6.5, 13, 0, 1.6, 0, 54}, LADDER = {-4.6, 2.9, -2.6, .3, 1.9, 1.2, 56}, GATE = {1.5, 1.9, -1.6, 0, 2, 6, 54}, FAR = {15, 10, 20, 0, 1.5, 0, 56};
    /** shots: the ticks a picture is taken at. bodies: both, you, none. */
    record Shot(String prefix, double[] camera, String who, String bodies, String shots, boolean pig) {}
    static final double[] CLOSE = {-2.0, 1.9, 2.3, 0, 1.15, 5, 46}, WAKES = {-5.2, 3.0, -1.6, 0, 1.5, 5, 50}, DOWN = {7, 6.5, -4, 0, 1.0, 5, 52};
    static final double[] FORM = {2.3, 2.1, 4.3, 0, 1.05, .3, 48}, FLIES = {4.4, 1.9, 2.4, 0, 1.05, 0, 46}, WORLD = {-6.6, 3.6, -1.4, 0, 2.2, 5, 56}, RINGS = {8, 6.5, 9, 0, .6, .6, 56};
    static final double[] SKY = {5, 2.2, -13, 0, 15.5, 14, 84}, DOWN_IT = {4.6, 3.4, .6, 0, 1.4, 5, 56};
    static final double[] OPENED = {-4.6, 3.0, -1.0, 0, 1.45, 5, 50}, THINKS = {-4.7, 2.6, 5.4, 0, 1.2, 2.1, 56}, CROSS = {-5.5, 5.4, -5.0, 1.5, 1.3, 2.4, 62}, HOST = {-3.2, 2.5, .8, 0, 1.2, 4.4, 50};
    static final List<Shot> SHOTS = List.of(
        new Shot("letter_flies", CROSS, "camera", "both", "5,10,16,21", false), new Shot("letter_again", OPENED, "camera", "both", "4,9,24,30", false), new Shot("letter_circle", OPENED, "camera", "both", "3,12,24,70", false), new Shot("letter_depravity", OPENED, "camera", "both", "5,16,26,42", false),
        new Shot("letter_desire", OPENED, "camera", "both", "5,14,34,72", false), new Shot("letter_mist", OPENED, "camera", "both", "8,26,50,90", false), new Shot("letter_hunger", OPENED, "camera", "both", "5,11,20,36", false), new Shot("letter_supernova", new double[]{-7.4, 4.6, -4.2, 0, 1.5, 5, 56}, "camera", "both", "10,22,34,40", false),
        new Shot("letter_decay", OPENED, "camera", "both", "6,12,20,34", false), new Shot("letter_overseer", OPENED, "camera", "both", "5,10,34,60", false), new Shot("letter_fate", OPENED, "camera", "both", "10,27,38,90", false), new Shot("letter_ravings", OPENED, "camera", "both", "10,24,36,46", false),
        new Shot("aspect_", THINKS, "camera", "both", "12,45,88,156", false), new Shot("body_block", new double[]{-1.8, 2.2, 3.4, 0, 1.55, 0, 46}, "camera", "none", "7,14,24,60", false), new Shot("body_taken", HOST, "camera", "both", "8,15,40,100", false),
        new Shot("remains", new double[]{2.6, 2.6, 5.0, 0, .95, .2, 50}, "camera", "you", "6,15,40,130,210,222,236,246", false),
        new Shot("name_echo", CLOSE, "camera", "both", "4,6,8,14", false), new Shot("name_", new double[]{5.4, 2.6, 1.0, 0, 1.45, 3.2, 62}, "camera", "both", "8,20,29,34,38,44,49,56", false), new Shot("listens", new double[]{3.6, 1.7, 7.4, 0, 3.0, 0, 58}, "camera", "you", "10,24,60,128", false),
        new Shot("heart_voice", new double[]{4.6, 2.6, 7.2, 0, 1.5, 1.6, 60}, "camera", "both", "4,9,24,50", false), new Shot("heart_steps", new double[]{4.2, 2.4, -1.2, 0, 1.2, 3.0, 56}, "camera", "both", "5,13,18,30", false), new Shot("heart_inside", CLOSE, "camera", "both", "2,4,8,12", false),
        new Shot("creed_", new double[]{8, 4.2, -14.5, 0, 4.6, 2, 66}, "camera", "both", "10,34,70,186", false),
        new Shot("ravings", SKY, "camera", "both", "6,18,34,62,96,232,374,420,440", false), new Shot("raving_breaks", SKY, "camera", "both", "48,60,74,90", false), new Shot("raving_", DOWN_IT, "camera", "both", "4,8,12,20,28", false),
        new Shot("form_0_", new double[]{6.2, 2.6, 3.4, 0, 1.2, 0, 50}, "camera", "worn", "48,62,76", false), new Shot("form_4_", FLIES, "camera", "worn", "50,54,58,62", false), new Shot("form_3_", new double[]{5.2, 2.4, 3.0, 0, 1.1, 0, 50}, "camera", "worn", "46,50,54,58", false), new Shot("form_2_", FLIES, "camera", "worn", "46,62,78", false),
        new Shot("form_0", new double[]{3.6, 2.7, 7, 0, 1.3, .3, 50}, "camera", "worn", "4,12,24,38,120,302,316", false), new Shot("form_1", FORM, "camera", "none", "6,14,24,60,100", false), new Shot("form_3", new double[]{3, 2.5, 5.6, 0, 1.2, .3, 48}, "camera", "worn", "6,14,22,30,110,306", false),
        new Shot("form_2", new double[]{-4.4, 2.6, 1.0, 0, .9, 2.6, 58}, "camera", "form", "5,11,18,64,72,78,310", false), new Shot("form_", FORM, "camera", "worn", "4,9,14,40,90,306", false),
        new Shot("question_stone", CLOSE, "camera", "both", "8,24,45,100,122", false), new Shot("question_mad", new double[]{-3.4, 3.2, 1.4, .2, .9, 5.6, 52}, "camera", "both", "10,40,75", false), new Shot("question_lost", WAKES, "camera", "both", "4,12,18,26,36", false), new Shot("question_dies", WAKES, "camera", "both", "8,16,22,32", false), new Shot("question", WORLD, "camera", "both", "8,20,50,73,130,158", false),
        new Shot("there_trades", new double[]{8, 3.4, 3, 0, 1, 3, 52}, "camera", "none", "3,9,16", false), new Shot("there_gone", CLOSE, "camera", "none", "3,12,22", false), new Shot("there_", CLOSE, "camera", "both", "6,14,24,60", false),
        new Shot("only_", CLOSE, "camera", "both", "6,20,66,125", false), new Shot("never_", CLOSE, "camera", "none", "4,12,24,44", false), new Shot("materialism", new double[]{9, 9, 16, 0, .8, 0, 60}, "camera", "you", "6,16,55,140", false), new Shot("expelled", new double[]{9, 4.4, 5, 0, 1, 5, 58}, "camera", "none", "3,9,16", false),
        new Shot("zeno", RINGS, "camera", "both", "6,20,64,120", false), new Shot("stoicism", CLOSE, "camera", "both", "6,56,120,170,182,200", false), new Shot("nihilism", new double[]{10, 9, 15, 0, .8, 1, 60}, "camera", "both", "4,10,20,50", false),
        new Shot("secret_planted", SIDE, "camera", "both", "4,10,18,30", false), new Shot("secret_leaps", SIDE, "camera", "both", "3,7,11", false), new Shot("secret_gone", CLOSE, "camera", "both", "4,16", false), new Shot("secret_all", CLOSE, "camera", "both", "12,36", false),
        new Shot("secret_iron", CLOSE, "camera", "both", "12,140", false), new Shot("secret_silver", CLOSE, "camera", "both", "24,150", false), new Shot("secret_tin", CLOSE, "camera", "both", "34,140", false), new Shot("secret_mixed", CLOSE, "camera", "both", "20,160", false), new Shot("secret_", CLOSE, "camera", "both", "34,160", false),
        new Shot("wakes_iron", WAKES, "camera", "both", "4,9,12,16", false), new Shot("wakes_mixed", WAKES, "camera", "both", "6,10,15,18", false), new Shot("wakes_silver", WAKES, "camera", "both", "5,15,36,48", false), new Shot("wakes_gold", WAKES, "camera", "both", "10,14,18,28", false), new Shot("wakes_lead", WAKES, "camera", "both", "6,9,16,30", false), new Shot("wakes_", WAKES, "camera", "both", "8,18,26,36", false),
        new Shot("share", SIDE, "camera", "both", "6,14,30", false), new Shot("dangerous", FRONT, "camera", "you", "6,14,28,47", false), new Shot("open_secret", WIDE, "camera", "you", "6,14,24,36", false),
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
    /** The form stands, and from tick 36 on it is on its way: on foot (4), or through the air. */
    static void goes(net.minecraft.server.level.ServerLevel sl, Film.Who you, int shape) {
        EverlastingFxHigher.formTaken(sl, you, shape);
        net.lukario.circleofinevitability.combat.Later.times(sl, 10, 10, 10, i -> EverlastingFxHigher.formLives(sl, you, shape));
        net.lukario.circleofinevitability.combat.Later.repeat(sl, 1, 110, t -> {
            you.ground = shape == 4 || t < 34;
            if (t >= 36) you.goes(new net.minecraft.world.phys.Vec3(0, 0, shape == 4 ? .13 : .4));
            return true;
        });
    }
    public static void main(String[] a) throws Exception {
        Film.begin();
        File f = new File(a[0]); f.mkdirs();
        List<EverlastingFxPreview.Show> all = new ArrayList<>(EverlastingFxPreview.SHOWS);
        all.addAll(EverlastingFxHigherPreview.SHOWS);
        all.addAll(EverlastingFxHighestPreview.SHOWS);
        for (int shape : new int[]{4, 3, 2, 0}) all.add(new EverlastingFxPreview.Show("form_" + shape + (shape == 4 ? "_walks" : "_flies"), 110, (sl, you, t) -> goes(sl, (Film.Who) you, shape)));
        for (EverlastingFxPreview.Show show : all) {
            if (a.length > 1 && Arrays.stream(a, 1, a.length).noneMatch(show.name()::startsWith)) continue;
            Shot shot = SHOTS.stream().filter(s -> show.name().startsWith(s.prefix)).findFirst().orElseThrow(() -> new RuntimeException(show.name()));
            Film.film(f, show.name(), show.ticks(), shot.bodies, shot.pig || System.getenv("PIG") != null, 5, shot.who, shot.camera, shot.shots, (sl, you, t) -> show.play().play(sl, you, System.getenv("SELF") != null ? you : t));
        }
    }
}
