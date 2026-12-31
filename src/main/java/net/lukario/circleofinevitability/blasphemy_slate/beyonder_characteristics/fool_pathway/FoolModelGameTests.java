package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.FxPlaces;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** The models, icons, sounds and displays of the new Fool Pathway are all there. Run: ./gradlew runGameTestServer -PonlyTests=fool_pathway_* */
public final class FoolModelGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);

    static {
        FUNCTIONS.register("fool_pathway_models", () -> FoolModelGameTests::models);
        FUNCTIONS.register("fool_pathway_pictures", () -> FoolModelGameTests::pictures);
        FUNCTIONS.register("fool_pathway_sounds", () -> FoolModelGameTests::sounds);
        FUNCTIONS.register("fool_pathway_displays", () -> FoolModelGameTests::displays);
        FUNCTIONS.register("fool_pathway_command", () -> FoolModelGameTests::command);
        FUNCTIONS.register("fool_pathway_tables", () -> FoolModelGameTests::tables);
    }

    private FoolModelGameTests() {}

    private static void nothing(GameTestHelper h, List<String> wrong) {
        if (!wrong.isEmpty()) h.fail(wrong.size() + ": " + String.join(", ", wrong.subList(0, Math.min(20, wrong.size()))));
    }

    /** Every frame of every model exists, can be read, and finds its textures. */
    private static void models(GameTestHelper h) {
        h.assertTrue(FoolModels.SHELF.all().size() > 450, "the catalogue lists only " + FoolModels.SHELF.all().size());
        nothing(h, ShelfCheck.models(FoolModels.SHELF));
        h.succeed();
    }

    /** Whatever can be chosen from a list has its icon, and its model where its name asks for one. */
    private static void pictures(GameTestHelper h) {
        Stream<String> icons = Stream.of(
                // the entries of the seven keys
                Stream.of("throw_a_card", "spirit_vision", "flip_a_coin", "dowsing_rod", "dream_divination", "jam_fate", "walk_in_the_spirit_world", "the_seven_lights", "speak_the_future",
                        "paper_daggers", "smile", "somersault", "paper_figurine", "illusion", "hide_a_thing", "reveal", "false_thought", "blind_stupidity", "fool_time", "fool_history", "fool_fate",
                        "air_bullet", "damage_transfer", "flaming_jump", "control_flames", "sleight_of_hand", "two_places", "no_way_out", "skip_the_middle", "another_target", "lend_a_concept", "no_distance",
                        "the_star", "take_a_face", "no_face", "wipe_the_face", "give_a_face", "small_as_a_bookmark", "body_and_spirit", "change_the_place",
                        "take_the_threads", "pull_a_thread", "give_an_order", "through_its_eyes", "worm_of_spirit", "change_places", "old_threads", "threads_of_a_concept",
                        "something_is_wrong", "let_them_out", "go_unseen", "grant_a_wish", "make_a_wish", "struck_by_a_miracle", "the_curtain", "your_kingdom",
                        "borrow_from_yesterday", "borrow_from_tomorrow", "call_it_up", "hide_in_the_fog", "fog_and_frost", "old_wounds", "a_scene_from_the_past", "mythical_form", "heaps"),
                // what a list inside an entry offers, or an entry becomes for a while
                Stream.of("deck_empty", "lies_talk", "star_breaks", "let_go", "shrink_an_enemy", "the_list", "one_word", "wish_limit", "leave_in_the_fog", "scene_record"),
                Stream.of("a_place", "the_other_side", "a_thing", "somebody", "yourself").map(what -> "dream_" + what),
                Stream.of("ring", "whip", "call", "out", "wait", "jump_friend").map(what -> "flames_" + what),
                Stream.of("take", "swap", "pull").map(what -> "sleight_" + what),
                Stream.of("furnace", "potion", "field", "animal", "bow", "fuse", "curse", "meal", "life").map(what -> "skip_" + what),
                Stream.of("enemy", "stone", "itself").map(what -> "target_" + what),
                Stream.of("bread", "emerald", "bed", "lamp", "raid_stops", "come_back", "food", "young", "wolf_gone", "sell_last", "last_wish", "written").map(what -> "asks_" + what),
                Stream.of("thing", "creature", "friend", "yourself", "stronger").map(what -> "call_" + what),
                Arrays.stream(CardsFx.Card.values()).map(card -> "card_" + card.id),
                Arrays.stream(FateFx.Jam.values()).map(jam -> "jam_" + jam.id),
                Arrays.stream(FateFx.Light.values()).map(light -> "light_" + light.id),
                Arrays.stream(FateFx.Sentence.values()).map(sentence -> "say_" + sentence.id),
                Arrays.stream(FoolingFx.Picture.values()).map(picture -> "paint_" + picture.id),
                Arrays.stream(FoolingFx.Thought.values()).map(thought -> "thought_" + thought.id),
                Arrays.stream(GraftFx.Idea.values()).map(idea -> "idea_" + idea.id),
                Arrays.stream(FacesFx.Wiped.values()).map(wiped -> "wipe_" + wiped.id),
                Arrays.stream(FacesFx.Place.values()).map(place -> "place_" + place.id),
                Arrays.stream(ThreadsFx.Pull.values()).map(pull -> "pull_" + pull.id),
                Arrays.stream(ThreadsFx.Order.values()).map(order -> "order_" + order.id),
                Arrays.stream(ThreadsFx.Old.values()).map(old -> "old_" + old.id),
                Arrays.stream(MysteriesFx.Wish.values()).map(wish -> "wish_" + wish.id),
                Arrays.stream(MysteriesFx.Miracle.values()).map(miracle -> "miracle_" + miracle.id),
                Arrays.stream(KingdomFx.Door.values()).map(door -> "door_" + door.id),
                Arrays.stream(HistoryFx.Depth.values()).map(depth -> "fog_" + depth.id),
                Arrays.stream(HistoryFx.Scene.values()).map(scene -> "scene_" + scene.id),
                Stream.of("feeling_for_danger", "a_good_memory", "a_spark", "acrobat", "a_face_that_says_nothing", "who_is_behind_the_door", "the_air_pipe", "soft_bones", "quick_hands", "you_know_everybody",
                        "half_a_god", "fifty_heads", "prayers", "getting_up_from_the_dead", "everything_grows_back", "a_weak_body", "careful_what_you_say"),
                Arrays.stream(Authority.values()).map(authority -> "permission_" + authority.id)).flatMap(names -> names);
        List<String> wrong = new ArrayList<>(ShelfCheck.pictures("ability_menus/fool_pathway/", icons));
        wrong.addAll(ShelfCheck.pictures("", Stream.of(
                Arrays.stream(Authority.values()).flatMap(authority -> Arrays.stream(FoolHud.Point.values()).map(point -> FoolHud.point(authority, point))),
                Arrays.stream(CardsFx.Card.values()).map(CardsFx.Card::icon),
                IntStream.rangeClosed(0, 10).mapToObj(n -> FoolHud.bill(n / 10.0))).flatMap(names -> names)));
        wrong.addAll(ShelfCheck.pictures("fool_pathway/", Stream.of(
                Arrays.stream(FoolHud.Sign.values()).map(sign -> sign.id),
                Arrays.stream(FoolHud.Veil.values()).map(veil -> veil.id),
                Stream.of("emblem", "eye_open", "eye_shut", "think", "figurine_full", "figurine_empty", "wish_full", "wish_empty", "worm_free", "worm_out", "life_left", "life_gone",
                        "danger_mark", "danger_left", "danger_right", "danger_all")).flatMap(names -> names)));
        wrong.addAll(ShelfCheck.pictures("pathway_icons/", Stream.of("fool_pathway")));
        Stream<String> models = Stream.of(
                Arrays.stream(CardsFx.Card.values()).flatMap(card -> Stream.of("card_" + card.id, "flies_" + card.id, "true_" + card.id)),
                Arrays.stream(FoolingFx.Picture.values()).map(picture -> picture.model),
                Arrays.stream(FoolingFx.Thought.values()).map(thought -> "thought_" + thought.id),
                Arrays.stream(GraftFx.Shot.values()).map(shot -> shot.model),
                Arrays.stream(GraftFx.Idea.values()).map(idea -> "idea_" + idea.id),
                Arrays.stream(KingdomFx.Door.values()).map(door -> "door_" + door.id),
                Arrays.stream(Authority.values()).map(authority -> "sign_" + authority.id)).flatMap(names -> names);
        models.filter(model -> !FoolModels.SHELF.has(model)).forEach(model -> wrong.add("no model " + model));
        nothing(h, wrong);
        h.succeed();
    }

    /** Every sound has its file, its subtitle and its reach, the displays play none that does not exist, and none is forgotten. */
    private static void sounds(GameTestHelper h) {
        List<String> wrong = new ArrayList<>(PathwaySounds.files("fool_pathway", ModSounds.FOOL_PATHWAY));
        wrong.addAll(PathwaySounds.unheard(ModSounds.FOOL_PATHWAY.keySet(), FoolSounds.class, FoolFxPreview.class));
        List<String> played = new ArrayList<>(PathwaySounds.played(FoolSounds.class, FoolFxPreview.class).keySet());
        Stream.of(Arrays.stream(GraftFx.Shot.values()).map(shot -> shot.sound), Arrays.stream(FacesFx.Place.values()).map(place -> place.sound), Arrays.stream(HistoryFx.Scene.values()).map(scene -> scene.sound),
                        Arrays.stream(CardsFx.Card.values()).map(card -> "card_" + card.id), Arrays.stream(FateFx.Light.values()).map(light -> "light_" + light.id),
                        Arrays.stream(KingdomFx.Door.values()).map(door -> "door_" + door.id))
                .flatMap(names -> names).distinct().forEach(name -> {                               // names that stand in a table, which the look into the classes does not see
                    if (!ModSounds.FOOL_PATHWAY.containsKey(name)) wrong.add(name + " stands in a table and is not registered");
                    played.add(name);
                });
        ModSounds.FOOL_PATHWAY.keySet().stream().filter(name -> played.stream().noneMatch(name::matches)).forEach(name -> wrong.add(name + " is never played"));
        nothing(h, wrong);
        h.succeed();
    }

    private static ServerPlayer viewer(GameTestHelper h, String prefix) {
        for (int x = 0; x < 9; x++) for (int z = 0; z < 9; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 7));
        return TestKit.player(h).namePrefix(prefix).at(1.5, 1, 1.5).spawn();
    }

    /** Every display of /foolpathwayfx plays from beginning to end (one that fails in a later tick stops the server). */
    private static void displays(GameTestHelper h) {
        ServerPlayer you = viewer(h, "ffx-");
        List<String> displays = FoolFxPreview.GALLERY.displays();
        h.assertTrue(displays.size() > 250, "only " + displays.size() + " displays");
        int tick = 1;
        for (String name : displays) {
            h.runAtTickTime(tick++, () -> {
                try {
                    h.assertTrue(FoolFxPreview.GALLERY.play(you, name), "nothing is called " + name);
                } catch (RuntimeException e) {
                    h.fail(name + ": " + e);
                }
            });
        }
        h.runAtTickTime(tick + 240, h::succeed);
    }

    /** The command knows what it suggests: one display, a group, a model, a shelf; and nothing else. */
    private static void command(GameTestHelper h) {
        ServerPlayer you = viewer(h, "fcm-");
        CommandSourceStack source = you.createCommandSourceStack().withPermission(PermissionSet.ALL_PERMISSIONS).withSuppressedOutput();
        var commands = h.getLevel().getServer().getCommands().getDispatcher();
        try {
            for (String name : new String[]{"smile", "key7", "model form_0", "model forms", "stop"}) {
                h.assertTrue(commands.execute("foolpathwayfx " + name, source) > 0, "nothing shown for " + name);
            }
            h.assertTrue(commands.execute("foolpathwayfx nonsense", source) == 0, "it shows what does not exist");
        } catch (CommandSyntaxException e) {
            h.fail("/foolpathwayfx: " + e.getMessage());
        }
        h.succeed();
    }

    /** The small tables that later abilities read. */
    private static void tables(GameTestHelper h) {
        h.assertTrue(CardsFx.Card.deck(9).size() == 4 && CardsFx.Card.deck(8).size() == 6 && CardsFx.Card.deck(1).size() == 20 && CardsFx.Card.deck(0).size() == 22, "how many cards are in the deck: "
                + IntStream.rangeClosed(0, 9).mapToObj(sequence -> sequence + "=" + CardsFx.Card.deck(sequence).size()).toList());
        h.assertTrue(FoolHud.Point.of(Authority.GRAFTING, 8) == FoolHud.Point.DARK && FoolHud.Point.of(Authority.GRAFTING, 7) == FoolHud.Point.PALE && FoolHud.Point.of(Authority.GRAFTING, 1) == FoolHud.Point.HALF
                && FoolHud.Point.of(Authority.HISTORY, 1) == FoolHud.Point.PALE && FoolHud.Point.of(Authority.MIRACLES, 2) == FoolHud.Point.HALF && FoolHud.Point.of(Authority.HISTORY, 0) == FoolHud.Point.FULL,
                "how the points of the emblem shine");
        h.assertTrue(Authority.ofKey(1).size() == 2 && Authority.ofKey(6).size() == 2 && Authority.ofKey(3).equals(List.of(Authority.GRAFTING)), "which authority is on which key");
        h.assertTrue(FacesFx.Wiped.of(6) == FacesFx.Wiped.EYES && FacesFx.Wiped.of(3) == FacesFx.Wiped.SHAPE && FacesFx.Wiped.of(0) == FacesFx.Wiped.ITSELF, "what is wiped away");
        h.assertTrue(ThreadsFx.Pull.of(5) == ThreadsFx.Pull.ARM && ThreadsFx.Pull.of(4) == ThreadsFx.Pull.KNOT && ThreadsFx.Pull.of(2) == ThreadsFx.Pull.THROW && ThreadsFx.Pull.of(0) == ThreadsFx.Pull.CUT, "what is pulled");
        h.assertTrue(GraftFx.Shot.of(7) == GraftFx.Shot.BULLET && GraftFx.Shot.of(4) == GraftFx.Shot.CANNON && GraftFx.Shot.of(0) == GraftFx.Shot.ARTILLERY && GraftFx.Shot.BULLET.ticks(.1) == 1, "what is shot");
        h.assertTrue(GraftFx.Idea.of(new ItemStack(Items.FEATHER)) == GraftFx.Idea.LIGHT && GraftFx.Idea.of(new ItemStack(Items.WHEAT_SEEDS)) == GraftFx.Idea.YOUNG
                && GraftFx.Idea.of(new ItemStack(Items.TINTED_GLASS)) == GraftFx.Idea.BRITTLE && GraftFx.Idea.of(new ItemStack(Items.DIAMOND)) == null, "which idea a thing lends");
        h.assertTrue(MysteriesFx.Wish.CITY.price == 9 && Arrays.stream(MysteriesFx.Wish.values()).mapToInt(wish -> wish.price).sum() == 30, "what a wish costs");
        Set<MysteriesFx.Miracle> seen = new HashSet<>();
        for (int i = 0; i < 400; i++) seen.add(MysteriesFx.Miracle.any(h.getLevel().getRandom()));
        h.assertTrue(seen.size() == MysteriesFx.Miracle.values().length, "only " + seen + " ever happen");
        LivingEntity zombie = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 1));
        h.assertTrue(FxPlaces.personSize(zombie) > .95f && FxPlaces.personSize(zombie) < 1.1f, "how large a face is: " + FxPlaces.personSize(zombie));
        Eyes.all(h.getLevel()).onFace(FoolModels.SHELF.living("no_face", 20, 5), zombie);
        h.succeed();
    }
}
