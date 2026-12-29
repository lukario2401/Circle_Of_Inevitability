package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.TestKit;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.registries.DeferredRegister;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/** The models of the new Black Emperor Pathway are all there. Run: ./gradlew runGameTestServer -PonlyTests=black_emperor_pathway_* */
public final class BlackEmperorModelGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);

    static {
        FUNCTIONS.register("black_emperor_pathway_models", () -> BlackEmperorModelGameTests::models);
        FUNCTIONS.register("black_emperor_pathway_preview", () -> BlackEmperorModelGameTests::preview);
    }

    private BlackEmperorModelGameTests() {}

    private static InputStream asset(String kind, String path) {
        return BlackEmperorModelGameTests.class.getResourceAsStream("/assets/" + CircleOfInevitability.MOD_ID + "/" + kind + "/" + path);
    }

    /** Every frame of every model of the catalogue exists, can be read, and finds its pictures. */
    private static void models(GameTestHelper h) {
        h.assertTrue(BlackEmperorModels.all().size() > 200, "the catalogue lists only " + BlackEmperorModels.all().size());
        Set<String> pictures = new HashSet<>();
        for (BlackEmperorModels.Entry entry : BlackEmperorModels.all()) {
            for (int frame = 0; frame < entry.frames(); frame++) {
                String path = "black_emperor/" + entry.shelf() + "/" + entry.name() + (entry.frames() > 1 ? "_" + frame : "");
                try (InputStream in = asset("models/model_fx", path + ".json")) {
                    h.assertTrue(in != null, "no model " + path);
                    JsonObject model = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                    h.assertTrue(!model.getAsJsonArray("elements").isEmpty(), path + " is empty");
                    JsonObject textures = model.getAsJsonObject("textures");
                    for (Map.Entry<String, JsonElement> texture : textures.entrySet()) pictures.add(texture.getValue().getAsString().split(":")[1]);
                    for (JsonElement element : model.getAsJsonArray("elements")) {
                        for (Map.Entry<String, JsonElement> face : element.getAsJsonObject().getAsJsonObject("faces").entrySet()) {
                            String wanted = face.getValue().getAsJsonObject().get("texture").getAsString().substring(1);
                            if (!textures.has(wanted)) h.fail(path + " has no texture " + wanted);
                        }
                    }
                } catch (IOException e) {
                    h.fail(path + ": " + e);
                }
            }
        }
        for (String picture : pictures) {
            try (InputStream in = asset("textures", picture + ".png")) {
                h.assertTrue(in != null, "no picture " + picture);
            } catch (IOException e) {
                h.fail(picture + ": " + e);
            }
        }
        for (BlackEmperorModels.Together set : BlackEmperorModels.sets()) {
            h.assertTrue(set.scale() > 0 && set.parts().size() > 1, set.name() + " is a set of one");
            for (BlackEmperorModels.Part part : set.parts()) {
                h.assertTrue(part.frame() < part.entry().frames(), set.name() + ": " + part.entry().name() + " has no frame " + part.frame());
            }
        }
        for (String who : new String[]{"duke", "prince", "emperor"}) {
            for (String stance : new String[]{"", "_tyrant", "_throne", "_jailer"}) {
                BlackEmperorModels.Together set = BlackEmperorModels.together(who + stance);
                h.assertTrue(set != null && set.parts().stream().filter(part -> part.entry().name().startsWith("duke_arm_")).count() == 9,
                        who + stance + " needs its nine arms");
            }
        }
        h.succeed();
    }

    /** /blackemperorfx knows every name it suggests, and shows one, a whole form and a shelf. */
    private static void preview(GameTestHelper h) {
        for (int x = 0; x < 3; x++) for (int z = 0; z < 3; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        for (String name : BlackEmperorFxPreview.names()) {
            h.assertTrue(name.equals("stop") || !BlackEmperorFxPreview.called(name).isEmpty(), "nothing is called " + name);
        }
        h.assertTrue(BlackEmperorFxPreview.called("shelf_emperor").size() > 30, "the shelf of the Emperor");
        h.assertTrue(BlackEmperorFxPreview.called("emperor").size() == 1, "the Emperor as a whole");
        ServerPlayer you = TestKit.player(h).namePrefix("bemp-").at(1.5, 1, 1.5).spawn();
        CommandSourceStack source = you.createCommandSourceStack().withPermission(PermissionSet.ALL_PERMISSIONS).withSuppressedOutput();
        try {
            for (String name : new String[]{"throne", "emperor_tyrant", "signs", "stop"}) {
                h.assertTrue(h.getLevel().getServer().getCommands().getDispatcher().execute("blackemperorfx " + name, source) > 0, "nothing shown for " + name);
            }
        } catch (CommandSyntaxException e) {
            h.fail("/blackemperorfx: " + e.getMessage());
        }
        h.succeed();
    }
}
