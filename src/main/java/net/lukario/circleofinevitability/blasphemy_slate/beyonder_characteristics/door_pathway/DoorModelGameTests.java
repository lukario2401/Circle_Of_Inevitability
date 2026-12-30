package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.netty.buffer.Unpooled;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.network.CHudRowPacket;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ShelfCheck;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.lukario.circleofinevitability.sounds.PathwaySounds;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

/** The models, icons, sounds and displays of the Door Pathway are all there. Run: ./gradlew runGameTestServer -PonlyTests=door_pathway_* */
public final class DoorModelGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);

    static {
        FUNCTIONS.register("door_pathway_models", () -> DoorModelGameTests::models);
        FUNCTIONS.register("door_pathway_pictures", () -> DoorModelGameTests::pictures);
        FUNCTIONS.register("door_pathway_sounds", () -> DoorModelGameTests::sounds);
        FUNCTIONS.register("door_pathway_displays", () -> DoorModelGameTests::displays);
        FUNCTIONS.register("door_pathway_command", () -> DoorModelGameTests::command);
        FUNCTIONS.register("door_pathway_model_loops", () -> DoorModelGameTests::loops);
        FUNCTIONS.register("door_pathway_star_row", () -> DoorModelGameTests::starRow);
    }

    private DoorModelGameTests() {}

    private static void nothing(GameTestHelper h, List<String> wrong) {
        if (!wrong.isEmpty()) h.fail(wrong.size() + ": " + String.join(", ", wrong.subList(0, Math.min(20, wrong.size()))));
    }

    /** Every frame of every model exists, can be read, and finds its textures. */
    private static void models(GameTestHelper h) {
        h.assertTrue(DoorModels.SHELF.all().size() > 340, "the catalogue lists only " + DoorModels.SHELF.all().size());
        nothing(h, ShelfCheck.models(DoorModels.SHELF));
        h.succeed();
    }

    /** Whatever can be chosen from a list has its icon, and its model where its name asks for one. */
    private static void pictures(GameTestHelper h) {
        Stream<String> icons = Stream.of(
                Stream.of("keyhole", "door_opening", "open_yourself", "peephole", "wooden_door", "open_everything", "close_everything", "slam_the_door", "crystal_ball", "interference",
                        "dimension_sight", "star_key", "exchange", "same_place", "lost", "where_it_was", "where_it_will_be", "where_its_mind_is", "record", "read_a_page", "copy_a_state",
                        "replicate_a_power", "replicate_a_person", "replicate_a_scene", "replicate_yourself", "replicate_an_authority", "blink", "travelers_door", "coordinate", "invisible_hand",
                        "exile", "space_tearing", "wander", "make_them_wander", "nine_planets", "collapse", "another_world", "everywhere", "conceal_a_place", "concealed_room", "keep_a_secret",
                        "strike_out_a_name", "transfiguration", "star_charm", "mythical_form", "turn_into_a_toy", "symbolization", "conceptualize", "spatial_cage", "starlight_seal", "labyrinth",
                        "starry_sky", "seal_away", "dark_sphere"),
                Arrays.stream(TricksFx.Act.values()).map(act -> "act_" + act.id),
                Arrays.stream(ReplicationFx.State.values()).map(state -> "state_" + state.id),
                Arrays.stream(SpaceFx.ExileDoor.values()).map(door -> "exile_" + door.id),
                Arrays.stream(SpaceFx.Way.values()).map(way -> "wander_" + way.id),
                Arrays.stream(SpaceFx.Rule.values()).map(rule -> "rule_" + rule.id),
                Arrays.stream(ConcealmentFx.Symbol.values()).map(symbol -> "symbol_" + symbol.id),
                Arrays.stream(SealsFx.BodySeal.values()).map(seal -> "seal_" + seal.id),
                Arrays.stream(SealsFx.Away.values()).map(away -> away.icon),
                Arrays.stream(Authority.values()).flatMap(authority -> Stream.of("authority_" + authority.id, "permission_" + authority.id))).flatMap(names -> names);
        List<String> wrong = new ArrayList<>(ShelfCheck.pictures("ability_menus/door_pathway/", icons));
        wrong.addAll(ShelfCheck.pictures("door_pathway/", Stream.concat(Stream.of("premonition"), Arrays.stream(ReplicationFx.Page.values()).map(page -> "page_" + page.id))));
        wrong.addAll(ShelfCheck.pictures("", Arrays.stream(Authority.values()).flatMap(authority -> Arrays.stream(DoorHud.Star.values()).map(star -> DoorHud.picture(authority, star)))));
        Stream<String> models = Stream.of(
                Arrays.stream(TricksFx.Act.values()).map(act -> "bill_" + act.id),
                Arrays.stream(ReplicationFx.State.values()).map(state -> "state_" + state.id),
                Arrays.stream(ReplicationFx.Page.values()).map(page -> "page_" + page.id),
                Arrays.stream(SpaceFx.ExileDoor.values()).map(door -> "exile_" + door.id),
                Arrays.stream(SpaceFx.Way.values()).map(way -> "wander_" + way.id),
                Arrays.stream(SpaceFx.Rule.values()).map(rule -> "rule_" + rule.id),
                Arrays.stream(ConcealmentFx.Symbol.values()).map(symbol -> "symbol_" + symbol.id),
                Arrays.stream(SealsFx.BodySeal.values()).map(seal -> "seal_" + seal.id),
                Arrays.stream(SealsFx.Away.values()).map(away -> "away_" + away.id),
                Stream.of(9, 8, 7, 6, 5, 4, 3, 2, 1, 0).flatMap(sequence -> Stream.of(0L, 1L, 2L).map(seed -> DoorsFx.standing(sequence, seed))),
                Arrays.stream(Authority.values()).flatMap(authority -> Stream.of("lock_", "opens_", "permission_", "sign_").map(kind -> kind + authority.id))).flatMap(names -> names);
        models.filter(model -> !DoorModels.SHELF.has(model)).forEach(model -> wrong.add("no model " + model));
        h.assertTrue(SpaceFx.PLANETS.size() == 9, "there are nine planets, not " + SpaceFx.PLANETS.size());
        nothing(h, wrong);
        h.succeed();
    }

    /** Every sound has its file, its subtitle and its reach, the displays play none that does not exist, and none is forgotten. */
    private static void sounds(GameTestHelper h) {
        List<String> wrong = new ArrayList<>(PathwaySounds.files("door_pathway", ModSounds.DOOR_PATHWAY));
        wrong.addAll(PathwaySounds.unheard(ModSounds.DOOR_PATHWAY.keySet(), DoorSounds.class, DoorFxPreview.class));
        var played = PathwaySounds.played(DoorSounds.class, DoorFxPreview.class).keySet();
        ModSounds.DOOR_PATHWAY.keySet().stream().filter(name -> played.stream().noneMatch(name::matches)).forEach(name -> wrong.add(name + " is never played"));
        nothing(h, wrong);
        h.succeed();
    }

    private static ServerPlayer viewer(GameTestHelper h, String prefix) {
        for (int x = 0; x < 9; x++) for (int z = 0; z < 9; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 7));
        return TestKit.player(h).namePrefix(prefix).at(1.5, 1, 1.5).spawn();
    }

    /** Every display of /doorpathwayfx plays from beginning to end (one that fails in a later tick stops the server). */
    private static void displays(GameTestHelper h) {
        ServerPlayer you = viewer(h, "dfx-");
        List<String> displays = DoorFxPreview.GALLERY.displays();
        h.assertTrue(displays.size() > 150, "only " + displays.size() + " displays");
        int tick = 1;
        for (String name : displays) {
            h.runAtTickTime(tick++, () -> {
                try {
                    h.assertTrue(DoorFxPreview.GALLERY.play(you, name), "nothing is called " + name);
                } catch (RuntimeException e) {
                    h.fail(name + ": " + e);
                }
            });
        }
        h.runAtTickTime(tick + 210, h::succeed);
    }

    /** The command knows what it suggests: one display, a group, a model, a set, a shelf; and nothing else. */
    private static void command(GameTestHelper h) {
        ServerPlayer you = viewer(h, "dcm-");
        CommandSourceStack source = you.createCommandSourceStack().withPermission(PermissionSet.ALL_PERMISSIONS).withSuppressedOutput();
        var commands = h.getLevel().getServer().getCommands().getDispatcher();
        try {
            for (String name : new String[]{"slam", "key7", "model star_key", "model locks_open", "model forms", "stop"}) {
                h.assertTrue(commands.execute("doorpathwayfx " + name, source) > 0, "nothing shown for " + name);
            }
            h.assertTrue(commands.execute("doorpathwayfx nonsense", source) == 0, "it shows what does not exist");
        } catch (CommandSyntaxException e) {
            h.fail("/doorpathwayfx: " + e.getMessage());
        }
        h.succeed();
    }

    /** .swings, .loops, .laps and .loopFrom show the right frame, and arrive at the client and out of a command as they were. */
    private static void loops(GameTestHelper h) {
        ModelFx model = ModelFx.of("door_pathway/forms/form_4").frames(4).smooth().lifetime(200);
        frames(h, "swings", model.swings(10), new float[][]{{0, 0}, {5, .5f}, {30, 3}, {40, 2}, {60, 0}, {75, 1.5f}});
        frames(h, "loops", model.loops(10), new float[][]{{0, 0}, {30, 3}, {35, 3.5f}, {40, 0}, {55, 1.5f}});
        frames(h, "laps", model.laps(10), new float[][]{{0, 0}, {25, 2.5f}, {30, 0}, {45, 1.5f}});
        frames(h, "opens, then stirs", model.key(8, ModelFx.pose().frame(2)).swings(6).loopFrom(8, 2, 3), new float[][]{{0, 0}, {4, 1}, {8, 2}, {14, 3}, {20, 2}, {26, 3}});
        h.assertTrue(model.loops(10).frameAfter(3, 35) == 0 && model.laps(10).frameAfter(3, 35) == 3 && model.loops(10).frameAfter(1, 15) == 2, "the frame after the last");
        for (ModelFx fx : List.of(model.swings(7), model.loops(7), model.laps(7), model.loops(5).loopFrom(9, 1, 3).glow(8))) {
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
            ModelFx.STREAM_CODEC.encode(buffer, fx);
            ModelFx sent = ModelFx.STREAM_CODEC.decode(buffer);
            var written = ModelFx.CODEC.codec().encodeStart(com.mojang.serialization.JsonOps.INSTANCE, fx).getOrThrow();
            ModelFx read = ModelFx.CODEC.codec().parse(com.mojang.serialization.JsonOps.INSTANCE, written).getOrThrow();
            h.assertTrue(sent.leastLight() == fx.leastLight() && read.leastLight() == fx.leastLight() && sent.glows() == fx.glows(), "its light got lost");
            for (int t = 0; t < 60; t += 3) {
                float wanted = fx.poseAt(t).frame();
                h.assertTrue(Math.abs(sent.poseAt(t).frame() - wanted) < .001f, "sent over the network it shows another frame at " + t);
                h.assertTrue(Math.abs(read.poseAt(t).frame() - wanted) < .001f, "out of a command it shows another frame at " + t);
            }
        }
        h.succeed();
    }

    private static void frames(GameTestHelper h, String what, ModelFx fx, float[][] wanted) {
        for (float[] at : wanted) {
            float frame = fx.poseAt(at[0]).frame();
            h.assertTrue(Math.abs(frame - at[1]) < .01f, what + ": frame " + frame + " at tick " + at[0] + ", not " + at[1]);
        }
    }

    /** The row of stars arrives as it was sent. */
    private static void starRow(GameTestHelper h) {
        CHudRowPacket packet = new CHudRowPacket("door_stars", 11, Arrays.stream(Authority.values()).map(authority -> DoorHud.picture(authority, DoorHud.Star.BRIGHT)).toList());
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer()), again = new FriendlyByteBuf(Unpooled.buffer());
        packet.encode(buffer);
        byte[] sent = new byte[buffer.readableBytes()];
        buffer.getBytes(0, sent);
        new CHudRowPacket(buffer).encode(again);
        byte[] arrived = new byte[again.readableBytes()];
        again.getBytes(0, arrived);
        h.assertTrue(buffer.readableBytes() == 0 && Arrays.equals(sent, arrived), "the row changed on its way");
        h.assertTrue(Authority.SPACE.heldAt(2) && !Authority.SPACE.heldAt(3) && !Authority.DOOR.heldAt(1) && Authority.DOOR.heldAt(0), "which Sequence holds what");
        h.succeed();
    }
}
