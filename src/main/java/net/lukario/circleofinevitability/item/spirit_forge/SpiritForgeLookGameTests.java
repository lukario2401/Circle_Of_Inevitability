package net.lukario.circleofinevitability.item.spirit_forge;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.ModDataComponents;
import net.lukario.circleofinevitability.item.spirit_forge.swing.Ink;
import net.lukario.circleofinevitability.item.spirit_forge.swing.SwingLooks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/** Spirit Forge, part 2: models and looks. Run with -PonlyTests=spirit_forge_look_* (names start with that). */
public final class SpiritForgeLookGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("spirit_forge_look_paint", () -> SpiritForgeLookGameTests::paint);
        FUNCTIONS.register("spirit_forge_look_repaint", () -> SpiritForgeLookGameTests::repaint);
        FUNCTIONS.register("spirit_forge_look_colours", () -> SpiritForgeLookGameTests::colours);
        FUNCTIONS.register("spirit_forge_look_heat", () -> SpiritForgeLookGameTests::heat);
        FUNCTIONS.register("spirit_forge_look_weapon_files", () -> SpiritForgeLookGameTests::weaponFiles);
        FUNCTIONS.register("spirit_forge_look_station_files", () -> SpiritForgeLookGameTests::stationFiles);
        FUNCTIONS.register("spirit_forge_look_material_files", () -> SpiritForgeLookGameTests::materialFiles);
        FUNCTIONS.register("spirit_forge_look_swings", () -> SpiritForgeLookGameTests::swings);
    }

    private static final String ASSETS = "/assets/circle_of_inevitability/";
    /** The layers of every weapon: those of its 3D model, and those of its picture in a slot. */
    private static final List<String> LAYERS = List.of("body", "leather", "bone", "blaze", "asleep", "awake");
    private static final List<String> ICONS = List.of("leather_icon", "bone_icon", "blaze_icon", "asleep_icon", "awake_icon");
    /** The parts client/spirit_forge/station moves or colours. */
    private static final Map<String, List<String>> PARTS = Map.of(
            "spirit_crucible", List.of("bellows_top", "bellows_bag", "handle", "coals", "melt", "flames", "flames_top"),
            "spirit_anvil", List.of("hammer"),
            "spirit_basin", List.of("cradle", "chain", "winch", "sigils", "water"),
            "spirit_altar", List.of("cradle", "ring", "crystal_left", "crystal_right", "rune_0", "rune_1", "rune_2", "rune_3", "rune_4", "rune_5", "rune_6", "rune_7"));

    private SpiritForgeLookGameTests() {}

    /** The stack shows what its component says, for every kind, Sequence and hilt, asleep and awake. */
    private static void paint(GameTestHelper h) {
        for (WeaponType type : WeaponType.values()) for (int sequence = 0; sequence <= 9; sequence++) for (Hilt hilt : Hilt.values()) {
            ItemStack stack = SpiritWeapons.make(type, sequence, Quality.SOUND, null, hilt, "");
            SpiritForgeLook.paint(stack);
            shows(h, stack, type + " of Sequence " + sequence);
            stack.set(ModDataComponents.FORGED_WEAPON.get(), SpiritWeapons.of(stack).withAwake(true));
            SpiritForgeLook.paint(stack);
            shows(h, stack, type + " of Sequence " + sequence + ", awake");
        }
        h.succeed();
    }

    private static void shows(GameTestHelper h, ItemStack stack, String what) {
        ForgedWeapon weapon = SpiritWeapons.of(stack);
        CustomModelData data = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        h.assertTrue(data != null, what + " is painted");
        h.assertTrue(data.flags().equals(List.of(weapon.awake())), what + ": awake or not");
        h.assertTrue(data.strings().equals(List.of(weapon.hilt().id())), what + ": its hilt");
        h.assertTrue(data.colors().equals(SpiritForgeLook.colours(weapon.sequence())), what + ": its colours");
    }

    /** Painting again leaves the very same data, and other items are left alone. */
    private static void repaint(GameTestHelper h) {
        ItemStack stack = SpiritWeapons.make(WeaponType.SWORD, 5, Quality.FINE, null, Hilt.BONE, "");
        SpiritForgeLook.paint(stack);
        CustomModelData before = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        SpiritForgeLook.paint(stack);
        h.assertTrue(stack.get(DataComponents.CUSTOM_MODEL_DATA) == before, "Nothing is written when nothing changed");
        ItemStack stick = new ItemStack(Items.STICK);
        SpiritForgeLook.paint(stick);
        h.assertTrue(stick.get(DataComponents.CUSTOM_MODEL_DATA) == null, "A stick stays a stick");
        SpiritForgeLook.paint(ItemStack.EMPTY);
        h.succeed();
    }

    /** Every Sequence has a vein of its own, a brighter heart and the metal of its tier. */
    private static void colours(GameTestHelper h) {
        Set<Integer> veins = new HashSet<>();
        for (int sequence = 0; sequence <= 9; sequence++) {
            int vein = SpiritForgeLook.vein(sequence), heart = SpiritForgeLook.heart(sequence);
            h.assertTrue(veins.add(vein), "No two Sequences share a vein: " + sequence);
            h.assertTrue(ChainTrails.veinColour(sequence) == vein, "Trails and moves have the colour of the blade: " + sequence);
            h.assertTrue(bright(heart) > bright(vein), "The heart is brighter than the vein: " + sequence);
            h.assertTrue(SpiritForgeLook.metalOf(sequence) == IngotTier.of(sequence).metal(), "The metal of Sequence " + sequence);
            h.assertTrue(SpiritForgeLook.colours(sequence).size() == 3, "Three colours for Sequence " + sequence);
        }
        h.assertTrue(SpiritForgeLook.vein(-3) == SpiritForgeLook.vein(0) && SpiritForgeLook.vein(40) == SpiritForgeLook.vein(9), "A number outside is the nearest");
        h.succeed();
    }

    /** Hotter is brighter, all along, and every name has its place. */
    private static void heat(GameTestHelper h) {
        float before = -1;
        for (int i = 0; i <= 50; i++) {
            float now = bright(Heat.colour(i / 50f));
            h.assertTrue(now > before, "Brighter at " + i / 50f);
            before = now;
        }
        for (Heat one : Heat.values()) h.assertTrue(Heat.of(one.from()) == one, one + " begins at " + one.from());
        h.assertTrue(Heat.of(.24f) == Heat.DARK && Heat.of(.49f) == Heat.RED && Heat.of(.79f) == Heat.ORANGE && Heat.of(1) == Heat.WHITE, "What lies between");
        h.assertTrue(Heat.colour(-1) == Heat.colour(0) && Heat.colour(2) == Heat.colour(1) && Heat.colour(Float.NaN) == Heat.colour(0), "A number outside is the nearest");
        h.succeed();
    }

    /** Every step of every chain has a look that plays, asleep and awake, with every temper, and every temper has its colours. */
    private static void swings(GameTestHelper h) {
        for (String pathway : Tempers.pathways()) h.assertTrue(Ink.knows(pathway), "The swings of a weapon tempered by " + pathway + " have its colours");
        ServerPlayer p = TestKit.player(h, "forge-looks", new Vec3(1.5, 1, 1.5));
        Mob target = h.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(1, 1, 2));
        List<String> tempers = new ArrayList<>(Tempers.pathways());
        tempers.add("");
        for (WeaponType type : WeaponType.values()) {
            h.assertTrue(SwingLooks.of(type) != null, type + " has a look in SwingLooks");
            for (int step = 0; step < AttackChains.CHAINS.get(type).size(); step++) for (String pathway : tempers) for (boolean awake : new boolean[]{true, false}) {
                ForgedWeapon weapon = SpiritWeapons.of(SpiritWeapons.make(type, 5, Quality.SOUND, pathway.isEmpty() ? null : new ForgedWeapon.Temper(pathway, 5), Hilt.LEATHER, ""));
                ChainTrails.play(h.getLevel(), p, type, step, weapon, awake, 0);
                ChainTrails.impact(h.getLevel(), p, target, type, step, weapon, awake);
            }
        }
        h.succeed();
    }

    private static float bright(int rgb) { return .299f * (rgb >> 16 & 255) + .587f * (rgb >> 8 & 255) + .114f * (rgb & 255); }

    private static void weaponFiles(GameTestHelper h) {
        List<String> wrong = new ArrayList<>();
        for (WeaponType type : WeaponType.values()) {
            String id = type.itemId();
            need(wrong, "items/" + id + ".json");
            for (String layer : LAYERS) {
                need(wrong, "models/item/spirit_forge/" + id + "_" + layer + ".json");
                need(wrong, "textures/item/spirit_forge/" + id + "_" + layer + ".png");
                mesh(wrong, id + "_" + layer);
            }
            for (String icon : ICONS) {
                need(wrong, "models/item/spirit_forge/" + id + "_" + icon + ".json");
                need(wrong, "textures/item/spirit_forge/" + id + "_" + icon + ".png");
            }
        }
        none(h, wrong);
    }

    private static void stationFiles(GameTestHelper h) {
        List<String> wrong = new ArrayList<>();
        for (String id : PARTS.keySet()) {
            need(wrong, "blockstates/" + id + ".json");
            need(wrong, "models/block/spirit_forge/" + id + ".json");
            need(wrong, "textures/block/spirit_forge/" + id + ".png");
            need(wrong, "items/" + id + ".json");
            Set<String> parts = mesh(wrong, id);
            for (String part : PARTS.get(id)) if (!parts.contains(part)) wrong.add(id + " has no part " + part);
        }
        none(h, wrong);
    }

    private static void materialFiles(GameTestHelper h) {
        List<String> wrong = new ArrayList<>();
        for (int sequence = 0; sequence <= 9; sequence++) for (String kind : List.of("shard_", "ingot_")) {
            need(wrong, "items/spirit_" + kind + sequence + ".json");
            need(wrong, "textures/item/spirit_forge/" + kind + sequence + ".png");
        }
        none(h, wrong);
    }

    private static void none(GameTestHelper h, List<String> wrong) {
        h.assertTrue(wrong.isEmpty(), wrong.size() + " wrong: " + String.join(", ", wrong));
        h.succeed();
    }

    private static void need(List<String> wrong, String path) {
        if (SpiritForgeLookGameTests.class.getResource(ASSETS + path) == null) wrong.add("no " + path);
    }

    /** The parts of a mesh. Its texture has to be there too, and a tint for every face where it has tints. */
    private static Set<String> mesh(List<String> wrong, String id) {
        Set<String> parts = new HashSet<>();
        String path = "gear/spirit_forge/" + id + ".mesh.json";
        try (InputStream in = SpiritForgeLookGameTests.class.getResourceAsStream(ASSETS + path)) {
            if (in == null) {
                wrong.add("no " + path);
                return parts;
            }
            JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            need(wrong, json.get("texture").getAsString().replace("circle_of_inevitability:", ""));
            for (JsonElement one : json.getAsJsonArray("parts")) {
                JsonObject part = one.getAsJsonObject();
                parts.add(part.get("name").getAsString());
                for (String faces : List.of("lit", "glow"))
                    if (part.has(faces + "_tint") && part.getAsJsonArray(faces + "_tint").size() != part.getAsJsonArray(faces).size())
                        wrong.add(path + ": " + part.get("name").getAsString() + " has not one tint for each face");
            }
        } catch (Exception e) {
            wrong.add(path + ": " + e);
        }
        return parts;
    }
}
