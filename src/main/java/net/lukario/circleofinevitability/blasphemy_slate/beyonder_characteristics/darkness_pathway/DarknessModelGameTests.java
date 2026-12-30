package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.Gait;
import net.lukario.circleofinevitability.particles.fx.ShelfCheck;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.lukario.circleofinevitability.sounds.PathwaySounds;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** The models, icons, sounds and displays of the new Darkness Pathway are all there. Run: ./gradlew runGameTestServer -PonlyTests=darkness_pathway_* */
public final class DarknessModelGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);

    static {
        FUNCTIONS.register("darkness_pathway_models", () -> DarknessModelGameTests::models);
        FUNCTIONS.register("darkness_pathway_pictures", () -> DarknessModelGameTests::pictures);
        FUNCTIONS.register("darkness_pathway_sounds", () -> DarknessModelGameTests::sounds);
        FUNCTIONS.register("darkness_pathway_displays", () -> DarknessModelGameTests::displays);
        FUNCTIONS.register("darkness_pathway_command", () -> DarknessModelGameTests::command);
        FUNCTIONS.register("darkness_pathway_gait", () -> DarknessModelGameTests::gait);
        FUNCTIONS.register("darkness_pathway_tables", () -> DarknessModelGameTests::tables);
    }

    private DarknessModelGameTests() {}

    private static void nothing(GameTestHelper h, List<String> wrong) {
        if (!wrong.isEmpty()) h.fail(wrong.size() + ": " + String.join(", ", wrong.subList(0, Math.min(20, wrong.size()))));
    }

    /** Every frame of every model exists, can be read, and finds its textures. */
    private static void models(GameTestHelper h) {
        h.assertTrue(DarknessModels.SHELF.all().size() > 300, "the catalogue lists only " + DarknessModels.SHELF.all().size());
        nothing(h, ShelfCheck.models(DarknessModels.SHELF));
        h.succeed();
    }

    /** Whatever can be chosen from a list has its icon, and its model where its name asks for one. */
    private static void pictures(GameTestHelper h) {
        Stream<String> icons = Stream.of(
                // the 60 entries of the seven keys
                Stream.of("black_crescent", "lights_out", "ask_the_night", "black_hair", "wolfs_jaws", "night_domain", "demonic_wolf", "sword_of_darkness", "nightfall", "eternal_rest", "reap",
                        "the_destination_of_all_things", "crimson_cry", "a_single_line", "undertow", "nightmare_limbs", "pull_into_a_dream", "shape_the_dream", "walk_in_dreams", "nightmare_world",
                        "it_was_only_a_dream", "requiem", "knell", "seal_a_spirit", "tap_a_tooth", "wild_hunt", "break_a_tooth", "bloodline", "commander_of_spirits", "call_the_spirit_out", "dark_mist",
                        "cut_the_ties", "cross_out", "erase", "erase_a_part", "unwritten", "reveal", "concealed_world", "symbols_of_concealment_and_terror", "tenebrous_heaven", "curse_of_misfortune",
                        "let_it_happen", "ill_fated_ground", "black_charge", "your_misfortune_is_me", "a_nations_misfortune", "catastrophe", "horror_aura", "the_look", "your_deepest_fear",
                        "something_in_the_dark", "dead_of_fright", "the_night_looks_back", "mythical_form", "erase_a_shot", "erase_the_ground", "hide_a_block", "shade"),
                Arrays.stream(PoemsFx.Poem.values()).map(poem -> poem.id),
                Arrays.stream(NightFx.Water.values()).map(water -> "domain_" + water.id),
                Arrays.stream(DreamsFx.Dream.values()).map(dream -> dream.id),
                Arrays.stream(SpiritsFx.Spirit.values()).map(spirit -> spirit.id),
                Arrays.stream(SpiritsFx.Blood.values()).map(blood -> "blood_" + blood.id),
                Arrays.stream(ConcealmentFx.Part.values()).map(part -> "erase_the_" + part.id),
                Arrays.stream(MisfortuneFx.Disaster.values()).map(disaster -> disaster.id),
                Arrays.stream(MisfortuneFx.Catastrophe.values()).map(one -> one.id),
                Arrays.stream(HorrorFx.Fear.values()).map(fear -> "fear_" + fear.id),
                Stream.of("sleepless", "eyes_of_the_night", "feeling_for_danger", "trained_by_night", "you_see_spirits", "two_things_at_once", "half_a_god", "prayers", "peace", "nobody_copies_you",
                        "body_of_a_knight", "servant_of_darkness", "the_tide", "calm", "horror").map(passive -> "passive_" + passive),
                Arrays.stream(Authority.values()).map(authority -> "permission_" + authority.id)).flatMap(names -> names);
        List<String> wrong = new ArrayList<>(ShelfCheck.pictures("ability_menus/darkness_pathway/", icons));
        wrong.addAll(ShelfCheck.pictures("", Stream.concat(IntStream.rangeClosed(0, 10).boxed().flatMap(n -> Stream.of(DarknessHud.moon(n), DarknessHud.tide(n))),
                Arrays.stream(Authority.values()).flatMap(authority -> Arrays.stream(DarknessHud.Point.values()).map(point -> DarknessHud.point(authority, point))))));
        wrong.addAll(ShelfCheck.pictures("darkness_pathway/", Stream.of(
                IntStream.rangeClosed(1, 10).mapToObj(n -> "water_" + n),
                Arrays.stream(DarknessHud.Sign.values()).map(sign -> sign.id),
                Stream.of("danger_left", "danger_right", "danger_all", "under_water", "under", "dream", "eyelids", "dread", "unseeing", "grey", "verse_said", "verse_unsaid", "tooth_empty", "tooth_full")).flatMap(names -> names)));
        wrong.addAll(ShelfCheck.pictures("pathway_icons/", Stream.of("darkness_pathway")));
        Stream<String> models = Stream.of(
                Arrays.stream(TideFx.Level.values()).map(level -> level.model),
                Arrays.stream(TideFx.Mood.values()).map(mood -> mood.model),
                Arrays.stream(NightFx.Water.values()).map(water -> "domain_" + water.id),
                Arrays.stream(NightFx.Meaning.values()).map(meaning -> meaning.model),
                Arrays.stream(PoemsFx.Poem.values()).flatMap(poem -> Stream.of("poem_" + poem.id, "line_" + poem.id)),
                Arrays.stream(PoemsFx.Wave.values()).map(wave -> wave.model),
                PoemsFx.WORDS.stream().map(word -> "word_" + word),
                Arrays.stream(DreamsFx.Limbs.values()).flatMap(limbs -> Stream.of("limbs_" + limbs.id, limbs.line())),
                Arrays.stream(DreamsFx.Dream.values()).map(dream -> "dream_" + dream.id),
                Arrays.stream(SpiritsFx.Spirit.values()).map(spirit -> "spirit_" + spirit.id),
                Arrays.stream(SpiritsFx.Blood.values()).map(blood -> "blood_" + blood.id),
                Arrays.stream(ConcealmentFx.Part.values()).map(part -> "erase_" + part.id),
                Arrays.stream(ConcealmentFx.Building.values()).map(building -> building.model),
                IntStream.range(0, ConcealmentFx.SIGNS).mapToObj(n -> "symbol_" + n),
                Arrays.stream(HorrorFx.Fear.values()).map(fear -> "fear_" + fear.id),
                Arrays.stream(Authority.values()).map(authority -> "sign_" + authority.id)).flatMap(names -> names);
        models.filter(model -> !DarknessModels.SHELF.has(model)).forEach(model -> wrong.add("no model " + model));
        nothing(h, wrong);
        h.succeed();
    }

    /** Every sound has its file, its subtitle and its reach, the displays play none that does not exist, and none is forgotten. */
    private static void sounds(GameTestHelper h) {
        List<String> wrong = new ArrayList<>(PathwaySounds.files("darkness_pathway", ModSounds.DARKNESS_PATHWAY));
        wrong.addAll(PathwaySounds.unheard(ModSounds.DARKNESS_PATHWAY.keySet(), DarknessSounds.class, DarknessFxPreview.class));
        List<String> played = new ArrayList<>(PathwaySounds.played(DarknessSounds.class, DarknessFxPreview.class).keySet());
        Stream.of(Arrays.stream(PoemsFx.Wave.values()).map(wave -> wave.sound), Arrays.stream(DreamsFx.Dream.values()).map(dream -> dream.sound), Arrays.stream(NightFx.Meaning.values()).map(meaning -> meaning.sound))
                .flatMap(names -> names).distinct().forEach(name -> {                               // names that stand in a table, which the look into the classes does not see
                    if (!ModSounds.DARKNESS_PATHWAY.containsKey(name)) wrong.add(name + " stands in a table and is not registered");
                    played.add(name);
                });
        ModSounds.DARKNESS_PATHWAY.keySet().stream().filter(name -> played.stream().noneMatch(name::matches)).forEach(name -> wrong.add(name + " is never played"));
        nothing(h, wrong);
        h.succeed();
    }

    private static ServerPlayer viewer(GameTestHelper h, String prefix) {
        for (int x = 0; x < 9; x++) for (int z = 0; z < 9; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 7));
        return TestKit.player(h).namePrefix(prefix).at(1.5, 1, 1.5).spawn();
    }

    /** Every display of /darknesspathwayfx plays from beginning to end (one that fails in a later tick stops the server). */
    private static void displays(GameTestHelper h) {
        ServerPlayer you = viewer(h, "nfx-");
        List<String> displays = DarknessFxPreview.GALLERY.displays();
        h.assertTrue(displays.size() > 150, "only " + displays.size() + " displays");
        int tick = 1;
        for (String name : displays) {
            h.runAtTickTime(tick++, () -> {
                try {
                    h.assertTrue(DarknessFxPreview.GALLERY.play(you, name), "nothing is called " + name);
                } catch (RuntimeException e) {
                    h.fail(name + ": " + e);
                }
            });
        }
        h.runAtTickTime(tick + 240, h::succeed);
    }

    /** The command knows what it suggests: one display, a group, a model, a shelf; and nothing else. */
    private static void command(GameTestHelper h) {
        ServerPlayer you = viewer(h, "ncm-");
        CommandSourceStack source = you.createCommandSourceStack().withPermission(PermissionSet.ALL_PERMISSIONS).withSuppressedOutput();
        var commands = h.getLevel().getServer().getCommands().getDispatcher();
        try {
            for (String name : new String[]{"undertow", "key7", "model black_star", "model forms", "stop"}) {
                h.assertTrue(commands.execute("darknesspathwayfx " + name, source) > 0, "nothing shown for " + name);
            }
            h.assertTrue(commands.execute("darknesspathwayfx nonsense", source) == 0, "it shows what does not exist");
        } catch (CommandSyntaxException e) {
            h.fail("/darknesspathwayfx: " + e.getMessage());
        }
        h.succeed();
    }

    /** A Gait knows whether its wearer stands or runs, does its steps, lets something else be shown for a while, and ends with its time. */
    private static void gait(GameTestHelper h) {
        for (int x = 0; x < 20; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        LivingEntity wolf = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 2));
        int[] steps = {0}, stood = {0}, ran = {0};
        Gait.of(left -> {
            stood[0]++;
            return DarknessModels.SHELF.living("form_4", left, 12);
        }).moves(left -> {
            ran[0]++;
            return DarknessModels.SHELF.turning("form_4_runs", left, 2);
        }).step(4, who -> steps[0]++).wear(Eyes.all(h.getLevel()), wolf, 70, "gait-test");
        for (int t = 12; t < 32; t++) h.runAtTickTime(t, () -> wolf.teleportTo(wolf.getX() + .3, wolf.getY(), wolf.getZ()));
        h.runAtTickTime(8, () -> h.assertTrue(stood[0] == 1 && ran[0] == 0 && steps[0] == 0, "it runs without moving"));
        h.runAtTickTime(28, () -> h.assertTrue(ran[0] == 1 && steps[0] >= 2, "it does not run: " + ran[0] + ", steps " + steps[0]));
        h.runAtTickTime(42, () -> {
            h.assertTrue(stood[0] == 2, "it does not stand still again: " + stood[0]);
            Gait.once(wolf, "gait-test", DarknessModels.SHELF.run("form_1_swings", 10), 10);
        });
        h.runAtTickTime(60, () -> h.assertTrue(stood[0] == 3 && Gait.wears(wolf, "gait-test"), "it does not go on after a blow: " + stood[0]));
        h.runAtTickTime(80, () -> {
            h.assertTrue(!Gait.wears(wolf, "gait-test"), "it never ends");
            h.succeed();
        });
    }

    /** The small tables that later abilities read. */
    private static void tables(GameTestHelper h) {
        h.assertTrue(TideFx.Level.of(1) == null && TideFx.Level.of(2) == TideFx.Level.FEET && TideFx.Level.of(9.5) == TideFx.Level.MOUTH && TideFx.Level.of(10) == TideFx.Level.EYES, "where the water stands");
        h.assertTrue(String.join(" ", PoemsFx.wordsAt(8)).equals("crimson cries") && PoemsFx.wordsAt(0).size() == 10 && PoemsFx.wordsAt(4).getFirst().equals("horror"), "what is cried at which Sequence");
        h.assertTrue(DreamsFx.Limbs.at(7) == DreamsFx.Limbs.FLESH && DreamsFx.Limbs.at(5) == DreamsFx.Limbs.FLESH && DreamsFx.Limbs.at(3) == DreamsFx.Limbs.WOLF && DreamsFx.Limbs.at(1) == DreamsFx.Limbs.ARM
                && DreamsFx.Limbs.at(0) == DreamsFx.Limbs.SCYTHE, "which limbs");
        h.assertTrue(MisfortuneFx.Catastrophe.of(0) == null && MisfortuneFx.Catastrophe.of(149) == MisfortuneFx.Catastrophe.THE_QUAKE && MisfortuneFx.Catastrophe.of(900) == MisfortuneFx.Catastrophe.THE_FALLING_MOON, "which catastrophe");
        h.assertTrue(DarknessHud.Point.of(Authority.HORROR, 4) == DarknessHud.Point.DARK && DarknessHud.Point.of(Authority.HORROR, 3) == DarknessHud.Point.HALF && DarknessHud.Point.of(Authority.SPIRIT, 1) == DarknessHud.Point.PALE
                && DarknessHud.Point.of(Authority.SPIRIT, 0) == DarknessHud.Point.FULL && DarknessHud.Point.of(Authority.DARKNESS, 9) == DarknessHud.Point.PALE, "how the points of the emblem shine");
        h.assertTrue(ConcealmentFx.Part.at(.9, 0) == ConcealmentFx.Part.HEAD && ConcealmentFx.Part.at(.6, .8) == ConcealmentFx.Part.ARMS && ConcealmentFx.Part.at(.2, 0) == ConcealmentFx.Part.LEGS, "which part is aimed at");
        h.succeed();
    }
}
