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
        forms(f, Arrays.copyOfRange(a, 1, a.length));
        higher(f, Arrays.copyOfRange(a, 1, a.length));
        highest(f, Arrays.copyOfRange(a, 1, a.length));
    }

    /** Key 7 (PrimogenitorFxHighestPreview): the first Shot whose prefix fits counts. */
    static final double[] HOUSE = {-17, 6, -14, 0, 11, 18, 74}, GIANT = {-7.5, 3.4, -1.5, 0, 2.4, 6, 58}, COSMOS = {9, 5.4, -11, 0, 4.4, 0, 60};
    static final List<Shot> HIGHEST_SHOTS = List.of(
        new Shot("pillar", 7, "you", "6,14,20,23,26,32,60,150,275,290,300,330", HOUSE), new Shot("only_real", 3.4, "both", "2,5,12,22", CLOSE), new Shot("spirit_wakes", 3.4, "both", "4,8,14,30", CLOSE), new Shot("arms_itself", 3.6, "both", "4,10,16,20,24,30,36,40,43,60,120,150", -3.4, 3.0, .4, 0, 1.2, 3.6, 54),
        new Shot("armour_closes", 3.4, "both", "3,8,22,60", CLOSE), new Shot("weapon_learns", 3.2, "both", "6,30,42,44,48,56", 3.4, 2.8, -2.2, 0, 1.2, 1.6, 56), new Shot("giant_", 6, "figure", "4,10,20,30,44,48,63,65,72,164,172,190", GIANT),
        new Shot("law_distance", 9, "both", "3,8,16,26", 9, 5, -1, 0, .6, 4.6, 58), new Shot("law_stone", 3.4, "both", "3,8,30,42", CLOSE), new Shot("law_edges", 3.4, "both", "4,10,24,50", -2.2, 2.4, .8, 0, 2.0, 3.4, 54), new Shot("law_", 3.4, "both", "4,10,24,50", CLOSE),
        new Shot("proliferates", 6, "both", "6,14,22,30,38,50", 20, 17, -22, 0, 0, 4, 64), new Shot("twin", 3.4, "none", "4,10,17,24,28", CLOSE), new Shot("overgrows", 3.4, "both", "6,30,80,190", CLOSE), new Shot("revokes", 4.2, "both", "4,8,14,20,25,40", BOTH), new Shot("revoked_partly", 4.2, "both", "6,14,20,26", BOTH),
        new Shot("truly_rises", 3.6, "both", "5,14,22,30,50,92", -3.6, 2.9, -.2, 0, 1.0, 3.6, 58), new Shot("another_self", 3.4, "both", "8,17,26,40,56", -1.9, 2.4, .8, 0, 1.7, 3.2, 48), new Shot("self_sleeps", 3.4, "both", "4,12,26,34", -1.9, 2.4, .8, 0, 1.6, 3.2, 48),
        new Shot("attacks_live", 6, "you", "4,14,28,44,49,54,62,64", -2.6, 2.5, 4.2, 0, 1.1, .6, 54), new Shot("sword_bites", 3.0, "both", "2,5,8,12,20,30", -2.2, 2.0, 1.0, 0, 1.0, 3, 46), new Shot("original_sin", 9, "both", "6,14,24,34,60,140", 14, 11, 17, 0, 1, 0, 64),
        new Shot("sins", 3.0, "both", "12,52,92,132,172,212,252", -1.2, 2.5, .4, 0, 2.2, 3, 46), new Shot("sin_takes_", 3.2, "both", "6,12,18,24,32", -2.4, 2.3, .6, 0, 1.4, 3.2, 54), new Shot("creature_", 2.6, "figure", "3,8,24,31", -1.3, 1.2, 1.0, 0, .3, 2.6, 46),
        new Shot("unborn_breaks", 3.4, "both", "30,70,90,94,100", CLOSE), new Shot("unborn", 3.4, "both", "10,43,60,90,130,170,215,232,260", CLOSE), new Shot("universe_born", 5, "you", "62,66,69,72,78,90,96,102,110,130,170,250", 10, 5, -13, 0, 4.2, 0, 66),
        new Shot("universe_hurt", 5, "you", "52,55", COSMOS), new Shot("universe", 5, "you", "5,40,100,160,220,262,284,292,300,312,330", COSMOS), new Shot("newborn", 3.4, "both", "6,14,60", -2.2, 2.4, .8, 0, 1.6, 3.4, 50));

    /** What everybody holds in this world: a sword (only that it is not nothing counts). */
    private static net.minecraft.world.item.ItemStack held;
    public static net.minecraft.world.item.ItemStack sword() {
        if (held == null) try {
            var f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
            f.setAccessible(true);
            var unsafe = (sun.misc.Unsafe) f.get(null);
            held = (net.minecraft.world.item.ItemStack) unsafe.allocateInstance(net.minecraft.world.item.ItemStack.class);
            for (var field : net.minecraft.world.item.ItemStack.class.getDeclaredFields()) {
                if (field.getName().equals("count")) unsafe.putInt(held, unsafe.objectFieldOffset(field), 1);
                if (field.getType() == net.minecraft.core.Holder.class) unsafe.putObject(held, unsafe.objectFieldOffset(field), net.minecraft.world.item.Items.STICK.builtInRegistryHolder());
            }
        } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
        return held;
    }

    /** So large is this body from now on. */
    private static void size(net.minecraft.world.entity.LivingEntity one, float wide, float high) {
        try {
            var size = net.minecraft.world.entity.Entity.class.getDeclaredField("dimensions");
            size.setAccessible(true);
            size.set(one, net.minecraft.world.entity.EntityDimensions.scalable(wide, high));
        } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
    }

    private static void highest(File f, String... names) throws Exception {
        for (PrimogenitorFxPreview.Show show : PrimogenitorFxHighestPreview.SHOWS) {
            if (names.length > 0 && Arrays.stream(names).noneMatch(show.name()::startsWith)) continue;
            Shot shot = HIGHEST_SHOTS.stream().filter(s -> show.name().startsWith(s.prefix)).findFirst().orElseThrow(() -> new RuntimeException("no Shot for " + show.name()));
            boolean figure = shot.bodies.equals("figure");
            Film.film(f, show.name(), show.ticks(), figure ? "both" : shot.bodies, System.getenv("PIG") != null, shot.far, "camera", camera(shot), shot.shots, (sl, you, t) -> {
                if (figure) HiddenBody.hide(t, show.ticks());
                if (show.group().equals("giants")) size(t, 2.6f, 5);
                if (show.group().equals("beasts")) size(t, 0.42f, 0.6f);
                show.play().play(sl, you, System.getenv("SELF") != null ? you : t);
            });
        }
    }

    /** Keys 5 and 6 (PrimogenitorFxHigherPreview): the first Shot whose prefix fits counts. */
    static final double[] SKY = {15, 5, -20, 0, 7, 2, 62}, LAND = {17, 15, -20, 0, 1, 3, 62};
    static final List<Shot> HIGHER_SHOTS = List.of(
        new Shot("shriek", 7, "both", "8,18,26,32,35,38,44,52", -9, 4.4, -1, 0, 1.6, 6, 62), new Shot("everywhere_shriek", 7, "both", "3,7,12,18", LAND), new Shot("deadly_shriek", 3.2, "both", "3,7,14,24", CLOSE), new Shot("cracks_of", 5, "you", "3,8,16", BOTH),
        new Shot("curse", 3.4, "both", "4,8,12,28,56,70,102,116", 2.6, 2.3, 6.6, 0, 1.2, 3.2, 48), new Shot("wings", 5, "you", "3,8,12,22,26,30,34,38,95,110,132,204,210", -2.2, 3.4, -5.4, 0, 1.5, 0, 58), new Shot("feathers", 7, "both", "2,5,9,14,20", -7, 3, -1, 0, 1.4, 3, 58),
        new Shot("summon_demons", 5, "figure", "10,18,26,40,60,84,126", -5.4, 2.8, -.6, 0, 1.6, 5.4, 58), new Shot("summon_star_spawn", 4.4, "figure", "8,14,20,28,46,84,130", -4.2, 3.0, -1.6, 0, 2.6, 4.4, 66), new Shot("summon_", 4.4, "figure", "8,14,22,34,60,84,130", -3.4, 2.5, .2, 0, 1.4, 4.4, 56),
        new Shot("possessed_you", 5, "you", "6,20", FRONT), new Shot("possessed", 3.4, "both", "4,12,30", CLOSE), new Shot("star_lifts", 3.8, "both", "5,12,22,30", -3.2, 2.6, .4, 0, 1.4, 3.8, 56),
        new Shot("egg_hatches", 5, "you", "8,20,58,63,104,150,200,226,246,262", -2.6, 2.1, .4, 0, .8, 2.8, 48), new Shot("egg_breaks", 5, "you", "30,42,46,60", -2.6, 2.1, .4, 0, .8, 2.8, 48),
        new Shot("paramita_", 5, "both", "8,14,20,26,32,44,110,200,246,254,266,276", LAND), new Shot("pulled_in", 3.6, "both", "4,8,14,20", CLOSE), new Shot("dead_rise", 5, "you", "6,16,30", -3, 2.6, .8, 0, 1.0, 4, 54), new Shot("death_knight", 4.4, "figure", "6,14,24,60", -3.2, 2.6, .2, 0, 1.5, 4.4, 56),
        new Shot("orchard_egg", 5, "you", "4,12,16,24", -4.4, 3.4, -.6, 0, 2.2, 4, 66), new Shot("underworld_takes", 3.6, "both", "6,14,26,38", CLOSE), new Shot("dragged", 3.6, "both", "5,10,20,30", CLOSE), new Shot("eyrie_feather", 4, "both", "1,2,4,10", -3.6, 3, .4, 0, 2.6, 4, 70),
        new Shot("carriage_runs", 3.4, "both", "3,8", CLOSE), new Shot("carriage", 5, "figure", "3,7,14,40,70,100,116,120", -7, 4.4, 9.6, 0, 1.9, 6, 60), new Shot("pomelo", 3.4, "both", "8,14,18,26,60,110", 5.4, 3.4, 6.4, 0, 1.5, 1.4, 60),
        new Shot("graves_open", 5, "you", "8,18,34,56,74", -3.4, 3.2, .8, 0, .7, 4, 54), new Shot("revenant", 3.2, "both", "6,30", CLOSE), new Shot("friend_rises", 3.6, "both", "8,18,26,44", CLOSE),
        new Shot("conceives", 7, "you", "6,14,30,47,54,84,150", 2.0, 2.3, 3.2, 0, 1.2, .3, 50), new Shot("goes_out", 7, "you", "36,44,54", 2.0, 2.3, 3.2, 0, 1.2, .3, 50), new Shot("god_", 3.6, "both", "8,24,46,56", 2.1, 2.1, 2.9, 0, 1.2, 1.0, 58),
        new Shot("cry_sun", 6, "both", "24,34,48,80", 17, 2.4, -18, 0, 9, 2, 76), new Shot("cry_", 6, "both", "24,34,48,62,90", SKY), new Shot("shed", 5, "you", "4,14,26,40", 3.0, 2.2, -2.6, 0, .9, -.2, 48), new Shot("carried_on", 5, "you", "8,20,32,46", -5, 3, .4, 0, .8, 2.4, 56));

    private static void higher(File f, String... names) throws Exception {
        for (PrimogenitorFxPreview.Show show : PrimogenitorFxHigherPreview.SHOWS) {
            if (names.length > 0 && Arrays.stream(names).noneMatch(show.name()::startsWith)) continue;
            Shot shot = HIGHER_SHOTS.stream().filter(s -> show.name().startsWith(s.prefix)).findFirst().orElseThrow(() -> new RuntimeException("no Shot for " + show.name()));
            boolean figure = shot.bodies.equals("figure");
            Film.film(f, show.name(), show.ticks(), figure ? "both" : shot.bodies, System.getenv("PIG") != null, shot.far, "camera", camera(shot), shot.shots, (sl, you, t) -> {
                if (figure) HiddenBody.hide(t, show.ticks());
                show.play().play(sl, you, System.getenv("SELF") != null ? you : t);
            });
        }
    }

    /** The Mythical Forms (PrimogenitorFxFormsPreview): how tall they are, and from where. */
    record FormShot(String name, float tall, String shots, double... camera) {}
    static final List<FormShot> FORM_SHOTS = List.of(
        new FormShot("form_4", 8, "8,20,32,44,110,150,206,214,224", 7, 5, 12, 0, 4.4, 0, 48), new FormShot("form_3", 8, "8,20,32,44,110,150,206,214,224", 7, 5, 12, 0, 4.4, 0, 48), new FormShot("form_2", 12, "6,20,32,46,58,110,206,216,226", 13, 7, 24, 0, 8, 0, 46),
        new FormShot("form_1", 9, "8,28,42,56,72,130,208,220,240", 30, 15, 50, 0, 18, 0, 52), new FormShot("form_0", 12, "6,18,28,46,110,216,228,238,256,308,318", 8, 7, 17, 0, 6, 0, 52), new FormShot("seed_falls", 8, "65,68,72,76,79,84", -11, 5, 5, 0, 4, 3, 52));

    /** NAME as it stands on the ground, NAME_flies in the air on the spot (from tick 90 on it goes forward), NAME_walks on the ground. */
    private static void forms(File f, String... names) throws Exception {
        for (PrimogenitorFxPreview.Show show : PrimogenitorFxFormsPreview.SHOWS) for (String how : List.of("", "_flies", "_walks")) {
            if (names.length > 0 ? Arrays.stream(names).noneMatch(n -> (show.name() + how).startsWith(n)) : !how.isEmpty()) continue;
            FormShot shot = FORM_SHOTS.stream().filter(s -> s.name.equals(show.name())).findFirst().orElseThrow(() -> new RuntimeException("no FormShot for " + show.name()));
            String other = System.getenv("CAM");
            Film.film(f, show.name() + how, show.ticks(), show.name().equals("seed_falls") ? "form" : "worn", true, 7, "camera", other == null ? shot.camera : Arrays.stream(other.split(",")).mapToDouble(Double::parseDouble).toArray(), shot.shots, (sl, you, t) -> {
                try {
                    var size = net.minecraft.world.entity.Entity.class.getDeclaredField("dimensions");
                    var eyes = net.minecraft.world.entity.Entity.class.getDeclaredField("eyeHeight");
                    size.setAccessible(true);
                    eyes.setAccessible(true);
                    size.set(you, net.minecraft.world.entity.EntityDimensions.scalable(shot.tall / 3, shot.tall));
                    eyes.setFloat(you, shot.tall * 0.9f);
                } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
                you.ground = !how.equals("_flies");
                if (!how.isEmpty()) net.lukario.circleofinevitability.combat.Later.times(sl, 90, 1, show.ticks() - 90, i -> you.goes(new net.minecraft.world.phys.Vec3(0, 0, i % 2 == 0 ? 0.2 : -0.2)));
                show.play().play(sl, you, t);
            });
        }
    }

    /** From another side: CAM="x,y,z,at x,at y,at z,fov" (the one who casts stands at 0,0,0 and looks along +z). */
    private static double[] camera(Shot shot) {
        String other = System.getenv("CAM");
        return other == null ? shot.camera : Arrays.stream(other.split(",")).mapToDouble(Double::parseDouble).toArray();
    }
}
