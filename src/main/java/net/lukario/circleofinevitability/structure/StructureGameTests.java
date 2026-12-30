package net.lukario.circleofinevitability.structure;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.ModDataComponents;
import net.lukario.circleofinevitability.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraftforge.registries.DeferredRegister;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/** ./gradlew runGameTestServer -PonlyTests='structure_*' */
public final class StructureGameTests {

    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);

    private static final List<String> PLACES = List.of("ritual_site", "gathering_house", "pirate_ship", "pirate_ship_beached", "catacombs_of_trier");

    static {
        test("maze", StructureGameTests::maze);
        test("files", StructureGameTests::files);
        test("placeable", StructureGameTests::placeable);
        test("loot", StructureGameTests::loot);
        test("trades", StructureGameTests::trades);
        test("rumors", StructureGameTests::rumors);
        test("spots", StructureGameTests::spots);
        test("candle", StructureGameTests::candle);
        test("zone", StructureGameTests::zone);
    }

    private StructureGameTests() {}

    private static void test(String name, Consumer<GameTestHelper> test) {
        FUNCTIONS.register("structure_" + name, () -> test);
    }

    private static void check(GameTestHelper h, boolean right, String what) {
        h.assertTrue(right, Component.literal(what));
    }

    /** Every cell of every maze can be reached. */
    private static void maze(GameTestHelper h) {
        for (int seed = 0; seed < 400; seed++) {
            int size = 3 + 2 * (seed % 4);
            MazeStructure.Maze maze = new MazeStructure.Maze(size, RandomSource.create(seed));
            check(h, Integer.bitCount(maze.open(maze.furthestX(), maze.furthestZ())) == 1 && !maze.isStart(maze.furthestX(), maze.furthestZ()), "Maze " + seed + " has no dead end for the stairs");
            int reached = maze.reachable();
            check(h, reached == size * size, "Maze " + seed + ": " + reached + " of " + size * size + " cells");
        }
        h.succeed();
    }

    /** All files load, and every role and loot table they name is there. */
    private static void files(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Set<String> roles = new HashSet<>();
        Spots.names().forEach(roles::add);
        int[] seen = {0};
        level.getStructureManager().listTemplates().filter(id -> id.getNamespace().equals(CircleOfInevitability.MOD_ID)
                && PLACES.stream().anyMatch(place -> id.getPath().startsWith(place + "/"))).forEach(id -> {
            StructureTemplate file = level.getStructureManager().get(id).orElseThrow();
            check(h, file.getSize().getX() > 1, id + " is empty");
            seen[0]++;
            String text = file.save(new net.minecraft.nbt.CompoundTag()).toString();
            var spot = java.util.regex.Pattern.compile("coi_spot\\.([a-z_]+)").matcher(text);
            while (spot.find()) check(h, roles.contains(spot.group(1)), id + ": no role " + spot.group(1));
            var loot = java.util.regex.Pattern.compile("LootTable:\"([a-z_:/]+)\"").matcher(text);
            while (loot.find()) check(h, table(level, loot.group(1).split(":")[1]) != LootTable.EMPTY, id + ": no loot table " + loot.group(1));
        });
        check(h, seen[0] >= 38, "Only " + seen[0] + " files found");
        h.succeed();
    }

    /** What /place structure does: each structure finds a place and pieces there. */
    private static void placeable(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        var generator = level.getChunkSource().getGenerator();
        for (String place : PLACES) {
            Structure structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValue(ModStructures.id(place));
            check(h, structure != null, "No structure " + place);
            if (place.equals("catacombs_of_trier")) continue;                       // too deep for the flat world of the tests: seen in the game
            var start = structure.generate(level.registryAccess().lookupOrThrow(Registries.STRUCTURE).wrapAsHolder(structure), level.dimension(), level.registryAccess(), generator,
                    generator.getBiomeSource(), level.getChunkSource().randomState(), level.getStructureManager(), level.getSeed(),
                    net.minecraft.world.level.ChunkPos.containing(h.absolutePos(BlockPos.ZERO)), 0, level, biome -> true);
            check(h, start.isValid() && !start.getPieces().isEmpty(), place + " cannot be placed");
        }
        h.succeed();
    }

    private static LootTable table(ServerLevel level, String name) {
        return level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, ModStructures.id(name)));
    }

    /** Characteristics only of the Sequences luka chose, and never a uniqueness. */
    private static void loot(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Map<String, List<Integer>> allowed = Map.of("spots/ritual_altar", List.of(9, 8), "chests/ritual_site", List.of(), "chests/gathering_house", List.of(), "chests/gathering_house_parlour", List.of(),
                "chests/pirate_ship", List.of(), "chests/pirate_captain", List.of(), "chests/pirate_treasure", List.of(), "chests/catacombs_upper", List.of(7), "chests/catacombs_lower", List.of(7, 6), "chests/catacombs_tomb", List.of(7, 6, 5));
        allowed.forEach((name, sequences) -> {
            LootTable table = table(level, name);
            int things = 0;
            for (int i = 0; i < 200; i++) {
                for (ItemStack stack : table.getRandomItems(new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, h.absoluteVec(net.minecraft.world.phys.Vec3.ZERO)).create(LootContextParamSets.CHEST))) {
                    things++;
                    check(h, !stack.getItem().toString().contains("uniqueness"), name + " gives a uniqueness: " + stack);
                    if (!stack.is(ModItems.BEYONDER_CHARACTERISTIC.get())) continue;
                    int sequence = stack.get(ModDataComponents.CHARACTERISTIC.get()).sequence();
                    check(h, sequences.contains(sequence), name + " gives Sequence " + sequence);
                }
            }
            check(h, things >= 200, name + " is nearly empty: " + things);
        });
        h.succeed();
    }

    /** Every guest has something to sell. */
    private static void trades(GameTestHelper h) {
        for (String trade : MaskedBeyonder.TRADES) {
            MaskedBeyonder guest = h.spawn(StructureEntities.MASKED.get(), new BlockPos(1, 1, 1));
            guest.setTrade(trade);
            check(h, guest.getOffers().size() >= 5, trade + " offers " + guest.getOffers().size());
            for (MerchantOffer offer : guest.getOffers()) check(h, !offer.getResult().isEmpty() && !offer.getCostA().isEmpty(), trade + " has an empty offer");
            guest.discard();
        }
        h.succeed();
    }

    /** Every rumor leads to structures that exist. */
    private static void rumors(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        var rumors = level.registryAccess().lookupOrThrow(Rumor.REGISTRY);
        check(h, rumors.size() >= 5, "Only " + rumors.size() + " rumors");
        var structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        for (Rumor rumor : rumors) for (String id : rumor.structures()) check(h, structures.containsKey(net.minecraft.resources.Identifier.parse(id)), "No structure " + id);
        h.succeed();
    }

    /** A placed file wakes up: the captain stands there armed and is a Beyonder. */
    private static void spots(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Spots.appear(level, "pirate_captain", new Spots.Spot(level, h.absolutePos(new BlockPos(1, 1, 1)).getX() + .5, h.absolutePos(new BlockPos(1, 1, 1)).getY(), h.absolutePos(new BlockPos(1, 1, 1)).getZ() + .5, 0));
        Pirate captain = h.getEntities(StructureEntities.PIRATE.get()).stream().filter(Pirate::captain).findFirst().orElse(null);
        check(h, captain != null, "No captain");
        check(h, captain.getMaxHealth() >= 60 && captain.getMainHandItem().getItem() instanceof net.lukario.circleofinevitability.item.revolver.RevolverItem, "He is not a captain");
        captain.discard();
        Marker marker = marker(h, "coi_spot.masked_arms");
        h.runAfterDelay(10, () -> {
            check(h, marker.isRemoved(), "The marker still waits");
            var guests = h.getEntities(StructureEntities.MASKED.get());
            check(h, guests.size() == 1 && guests.getFirst().trade().equals("arms"), "No gunsmith came");
            guests.forEach(net.minecraft.world.entity.Entity::discard);
            h.succeed();
        });
    }

    private static Marker marker(GameTestHelper h, String... tags) {
        Marker marker = new Marker(EntityTypes.MARKER, h.getLevel());
        BlockPos at = h.absolutePos(new BlockPos(1, 1, 1));
        marker.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5);
        for (String tag : tags) marker.addTag(tag);
        h.getLevel().addFreshEntity(marker);
        return marker;
    }

    /** No light: the shade comes. A light: it goes. It cannot be hurt. */
    private static void candle(GameTestHelper h) {
        Marker zone = marker(h, CandleDark.ZONE, CandleDark.SIZE + 6, CandleDark.HEIGHT + 4);
        ServerPlayer player = TestKit.player(h, "candle");
        h.onEachTick(() -> { if (player.isAlive() && !player.isRemoved()) player.doTick(); });           // nothing ticks a player without a connection
        ItemStack candle = new ItemStack(ModItems.WARDEN_CANDLE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, candle);
        CatacombShade[] shade = {null};
        h.runAfterDelay(CandleDark.GRACE + 25, () -> {
            shade[0] = CandleDark.shadeOf(player);
            check(h, shade[0] != null, "Nothing came");
            shade[0].hurtServer(h.getLevel(), player.damageSources().playerAttack(player), 1000);
            check(h, shade[0].isAlive(), "It was killed");
            candle.set(ModDataComponents.CANDLE_LIT.get(), true);
        });
        h.runAfterDelay(CandleDark.GRACE + 60, () -> {
            check(h, shade[0].isRemoved() && CandleDark.shadeOf(player) == null, "It stayed though the candle burns");
            check(h, h.getLevel().getBlockState(BlockPos.containing(player.getEyePosition())).is(Blocks.LIGHT), "The candle gives no light");
            check(h, candle.getDamageValue() >= 1, "The candle does not burn down");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        });
        h.runAfterDelay(CandleDark.GRACE + 64, () -> {
            check(h, !h.getLevel().getBlockState(BlockPos.containing(player.getEyePosition())).is(Blocks.LIGHT), "The light stayed behind");
            zone.discard();
            h.succeed();
        });
    }

    /** Where the rule holds. */
    private static void zone(GameTestHelper h) {
        Marker zone = marker(h, CandleDark.ZONE, CandleDark.SIZE + 3, CandleDark.HEIGHT + 2);
        h.runAfterDelay(2, () -> {
            check(h, CandleDark.ruled(h.getLevel(), zone.position().add(2.5, 0, -2.5)), "Not ruled inside");
            check(h, !CandleDark.ruled(h.getLevel(), zone.position().add(3.5, 0, 0)), "Ruled beside it");
            check(h, !CandleDark.ruled(h.getLevel(), zone.position().add(0, 2.5, 0)), "Ruled above it");
            zone.discard();
            h.succeed();
        });
    }
}
