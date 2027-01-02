package net.lukario.circleofinevitability.item.spirit_forge;

import io.netty.buffer.Unpooled;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SequenceCommands;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.BeyonderCharacteristicItem;
import net.lukario.circleofinevitability.item.ModDataComponents;
import net.lukario.circleofinevitability.item.spirit_forge.station.AltarBlockEntity;
import net.lukario.circleofinevitability.item.spirit_forge.station.AnvilBlockEntity;
import net.lukario.circleofinevitability.item.spirit_forge.station.BasinBlockEntity;
import net.lukario.circleofinevitability.item.spirit_forge.station.Billet;
import net.lukario.circleofinevitability.item.spirit_forge.station.CrucibleBlockEntity;
import net.lukario.circleofinevitability.item.spirit_forge.station.ForgeStations;
import net.lukario.circleofinevitability.item.spirit_forge.station.ForgeTuning;
import net.lukario.circleofinevitability.item.spirit_forge.station.Glow;
import net.lukario.circleofinevitability.item.spirit_forge.station.HammerGame;
import net.lukario.circleofinevitability.item.spirit_forge.station.Outline;
import net.lukario.circleofinevitability.item.spirit_forge.station.QuenchGame;
import net.lukario.circleofinevitability.item.spirit_forge.station.RuneGame;
import net.lukario.circleofinevitability.item.spirit_forge.station.SmeltGame;
import net.lukario.circleofinevitability.item.spirit_forge.station.StationBlock;
import net.lukario.circleofinevitability.item.spirit_forge.station.StationBlockEntity;
import net.lukario.circleofinevitability.ritual.RitualTableBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Spirit Forge, part 4: the stations and their minigames. Run with -PonlyTests=spirit_forge_station_* (names start with that).
 * Each test is over within one tick: it clicks the block entities itself and turns their clocks on (StationBlockEntity.ahead).
 */
public final class SpiritForgeStationGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);

    static {
        test("outlines", SpiritForgeStationGameTests::outlines);
        test("metal_stays", SpiritForgeStationGameTests::metalStays);
        test("recipes", SpiritForgeStationGameTests::recipes);
        test("codec", SpiritForgeStationGameTests::codec);
        test("extra_mistakes", SpiritForgeStationGameTests::extraMistakes);
        test("heat", SpiritForgeStationGameTests::heat);
        test("facing", SpiritForgeStationGameTests::facing);

        test("smelt", SpiritForgeStationGameTests::smelt);
        test("smelt_burns", SpiritForgeStationGameTests::smeltBurns);
        test("smelt_left", SpiritForgeStationGameTests::smeltLeft);
        test("smelt_wrong_metal", SpiritForgeStationGameTests::smeltWrongMetal);
        test("fuel", SpiritForgeStationGameTests::fuel);
        test("reheat", SpiritForgeStationGameTests::reheat);

        test("blueprint", SpiritForgeStationGameTests::blueprint);
        test("strike_aim", SpiritForgeStationGameTests::strikeAim);
        test("strike_cold", SpiritForgeStationGameTests::strikeCold);
        test("strikes_out", SpiritForgeStationGameTests::strikesOut);
        test("good_enough", SpiritForgeStationGameTests::goodEnough);
        test("hammer", SpiritForgeStationGameTests::hammer);
        test("taken_off", SpiritForgeStationGameTests::takenOff);

        test("basin_needs", SpiritForgeStationGameTests::basinNeeds);
        test("quench", SpiritForgeStationGameTests::quench);
        test("quench_temper", SpiritForgeStationGameTests::quenchTemper);
        test("quench_cracks", SpiritForgeStationGameTests::quenchCracks);
        test("no_temper", SpiritForgeStationGameTests::noTemper);
        test("tossed", SpiritForgeStationGameTests::tossed);
        test("quench_given_up", SpiritForgeStationGameTests::quenchGivenUp);

        test("awaken", SpiritForgeStationGameTests::awaken);
        test("wrong_runes", SpiritForgeStationGameTests::wrongRunes);
        test("wrong_runes_stay", SpiritForgeStationGameTests::wrongRunesStay);
        test("ritual_table", SpiritForgeStationGameTests::ritualTable);
        test("spirituality", SpiritForgeStationGameTests::spirituality);
        test("no_beyonder", SpiritForgeStationGameTests::noBeyonder);

        test("full_hand", SpiritForgeStationGameTests::fullHand);
        test("one_smith", SpiritForgeStationGameTests::oneSmith);
        test("broken", SpiritForgeStationGameTests::broken);
        test("smith_breaks_smelt", SpiritForgeStationGameTests::smithBreaksSmelt);
        test("smith_breaks_quench", SpiritForgeStationGameTests::smithBreaksQuench);
        test("other_breaks", SpiritForgeStationGameTests::otherBreaks);
        test("removed_mid_smelt", SpiritForgeStationGameTests::removedMidSmelt);
        test("removed_clean", SpiritForgeStationGameTests::removedClean);
        test("broken_before_work", SpiritForgeStationGameTests::brokenBeforeWork);
        test("saved", SpiritForgeStationGameTests::saved);

        test("fewer_runes", SpiritForgeStationGameTests::fewerRunes);
        test("paragon_help", SpiritForgeStationGameTests::paragonHelp);
        test("paragon_burns", SpiritForgeStationGameTests::paragonBurns);
        test("paragon_cold", SpiritForgeStationGameTests::paragonCold);
        test("paragon_cracks", SpiritForgeStationGameTests::paragonCracks);
        test("paragon_wrong_runes", SpiritForgeStationGameTests::paragonWrongRunes);
        test("paragon_breaks", SpiritForgeStationGameTests::paragonBreaks);
        test("stronger_ingot_lost", SpiritForgeStationGameTests::strongerIngotLost);
        test("temper_rules", SpiritForgeStationGameTests::temperRules);
        test("help_follows", SpiritForgeStationGameTests::helpFollows);
    }

    private SpiritForgeStationGameTests() {}

    private static void test(String name, Consumer<GameTestHelper> test) { FUNCTIONS.register("spirit_forge_station_" + name, () -> test); }

    private static void check(GameTestHelper h, boolean right, String what) { h.assertTrue(right, Component.literal(what)); }

    // ---- a station and its smith

    private static final BlockPos SPOT = new BlockPos(1, 1, 1);

    private static <T extends StationBlockEntity> T place(GameTestHelper h, RegistryObject<? extends Block> block, Class<T> kind, Direction facing) {
        TestKit.setBlock(h, SPOT, block.get().defaultBlockState().setValue(StationBlock.FACING, facing));
        return kind.cast(h.getLevel().getBlockEntity(h.absolutePos(SPOT)));
    }
    private static CrucibleBlockEntity crucible(GameTestHelper h) { return place(h, ForgeStations.CRUCIBLE, CrucibleBlockEntity.class, Direction.NORTH); }
    private static AnvilBlockEntity anvil(GameTestHelper h) { return place(h, ForgeStations.ANVIL, AnvilBlockEntity.class, Direction.NORTH); }
    private static BasinBlockEntity basin(GameTestHelper h) { return place(h, ForgeStations.BASIN, BasinBlockEntity.class, Direction.NORTH); }
    private static AltarBlockEntity altar(GameTestHelper h) { return place(h, ForgeStations.ALTAR, AltarBlockEntity.class, Direction.NORTH); }

    /** A player in front of it. */
    private static ServerPlayer smith(GameTestHelper h, String name, StationBlockEntity station) {
        ServerPlayer p = TestKit.player(h, name);
        stand(p, station);
        return p;
    }
    /** As smith, a Beyonder of Sequence 9 with a full bar. */
    private static ServerPlayer beyonder(GameTestHelper h, String name, StationBlockEntity station) {
        ServerPlayer p = smith(h, name, station);
        SoulCore.setPathway(p, "Red Priest");
        SoulCore.setSequence(p, 9);
        fill(p);
        return p;
    }
    /** As smith, a Paragon of that Sequence with a full bar. */
    private static ServerPlayer paragon(GameTestHelper h, String name, StationBlockEntity station, int sequence) {
        ServerPlayer p = smith(h, name, station);
        SoulCore.setPathway(p, Craftsman.PATHWAY);
        SoulCore.setSequence(p, sequence);
        fill(p);
        return p;
    }
    private static void fill(ServerPlayer p) { SoulCore.setSpiritualityQuietly(p, Beyonder.maxSpirituality(p)); }

    private static void stand(ServerPlayer p, StationBlockEntity station) {
        BlockPos at = station.getBlockPos();
        p.setPos(at.getX() + .5 + station.facing().getStepX() * 1.1, at.getY(), at.getZ() + .5 + station.facing().getStepZ() * 1.1);
    }
    private static void leaves(ServerPlayer p) { p.setPos(p.getX(), p.getY() + 20, p.getZ()); }

    private static void look(ServerPlayer p, Vec3 at) {
        Vec3 way = at.subtract(p.getEyePosition());
        float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
        p.setYRot(yaw);
        p.setYHeadRot(yaw);
        p.setXRot((float) -Math.toDegrees(Math.atan2(way.y, Math.hypot(way.x, way.z))));
    }

    private static void ticks(StationBlockEntity station, int ticks) {
        for (int i = 0; i < ticks; i++) {
            station.ahead++;
            station.serverTick();
        }
    }

    /** A right click with that in the main hand: what is in the hand afterwards. */
    private static ItemStack click(StationBlockEntity station, ServerPlayer p, ItemStack held) {
        station.ahead += ForgeTuning.HANDS_REST;
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        station.use(p);
        return p.getMainHandItem();
    }
    private static ItemStack click(StationBlockEntity station, ServerPlayer p) { return click(station, p, ItemStack.EMPTY); }
    private static ItemStack sneakClick(StationBlockEntity station, ServerPlayer p) {
        p.setShiftKeyDown(true);
        ItemStack got = click(station, p);
        p.setShiftKeyDown(false);
        return got;
    }

    // ---- counting

    /** What lies about near the station; it is cleared away. */
    private static List<ItemStack> fallen(GameTestHelper h, StationBlockEntity station) {
        List<ItemStack> all = new ArrayList<>();
        for (ItemEntity one : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(station.getBlockPos()).inflate(1.5), ItemEntity::isAlive)) {
            all.add(one.getItem().copy());
            one.discard();
        }
        return all;
    }
    /** Breaks it (the block itself drops nothing this way): what fell out. */
    private static List<ItemStack> breaks(GameTestHelper h, StationBlockEntity station) {
        fallen(h, station);
        h.getLevel().setBlockAndUpdate(station.getBlockPos(), Blocks.AIR.defaultBlockState());
        return fallen(h, station);
    }
    private static int count(List<ItemStack> all, Predicate<ItemStack> which) { return all.stream().filter(which).mapToInt(ItemStack::getCount).sum(); }
    private static int count(List<ItemStack> all) { return count(all, one -> true); }
    private static boolean isBillet(ItemStack stack) { return Billet.of(stack) != null; }

    // ---- things

    private static long now(GameTestHelper h) { return h.getLevel().getGameTime(); }
    private static Billet raw(GameTestHelper h, int sequence) { return Billet.smelted(sequence, .9f, now(h)); }
    /** White hot, already in the shape of a sword. */
    private static Billet blade(GameTestHelper h, int sequence) { return raw(h, sequence).become("spirit_sword").hammered(.9f); }
    private static Billet quenched(GameTestHelper h, int sequence, String type, float score) {
        return Billet.smelted(sequence, score, now(h)).become(type).hammered(score).quenched(score, "Red Priest", 6, now(h));
    }
    private static Billet cold(GameTestHelper h, Billet billet) { return billet.heated(0, now(h), billet.halfLife()); }

    /** The first Characteristic that gives a temper, or that gives none. */
    private static ItemStack characteristic(GameTestHelper h, boolean tempers, int sequence) {
        // every Pathway tempers, so one without a temper is one of no Pathway
        for (String pathway : tempers ? SequenceCommands.PATHWAYS : List.of("none")) {
            ItemStack stack = BeyonderCharacteristicItem.of(pathway, sequence);
            if (Tempers.of(stack) != null == tempers) return stack;
        }
        check(h, false, "No Characteristic " + (tempers ? "gives a temper" : "without a temper"));
        return ItemStack.EMPTY;
    }

    // ---- the plain games

    private static void outlines(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        for (WeaponType type : WeaponType.values()) {
            List<Integer> levels = new ArrayList<>();
            for (Outline outline : sl.registryAccess().lookupOrThrow(Outline.REGISTRY))
                if (outline.weapon().equals(type.itemId())) for (Outline.Detail one : outline.levels()) levels.add(one.fromSequence());
            check(h, levels.size() == 3 && levels.containsAll(List.of(9, 6, 3)), type + " has the levels " + levels);
            for (int sequence = 9; sequence >= 0; sequence--) {
                Outline.Detail one = Outline.of(sl, type.itemId(), sequence);
                String which = type + " at Sequence " + sequence;
                check(h, one != null && one.fromSequence() == (sequence > 6 ? 9 : sequence > 3 ? 6 : 3), which + " has the wrong drawing");
                int par = Outline.par(one), allowed = HammerGame.allowed(par, sequence, 0);
                check(h, par >= 5 && par <= 120 && allowed >= par, which + ": par " + par + ", allowed " + allowed);
                int[] wanted = one.wanted(), cells = HammerGame.start(wanted, one.columns());
                check(h, HammerGame.total(cells) == HammerGame.total(wanted) && HammerGame.score(cells, wanted, one.columns()) == 0, which + " starts with other metal");
                for (int i = 0; i < par; i++)
                    HammerGame.strike(cells, wanted, one.columns(), HammerGame.best(cells, wanted, one.columns(), ForgeTuning.WHITE_MOVES, ForgeTuning.WHITE_RUNS),
                            ForgeTuning.WHITE_MOVES, ForgeTuning.WHITE_RUNS);
                check(h, HammerGame.error(cells, wanted) == 0 && HammerGame.score(cells, wanted, one.columns()) == 1, which + " cannot be matched within its par");
            }
        }
        check(h, Outline.of(sl, "spirit_spoon", 9) == null, "A spoon is no weapon");
        h.succeed();
    }

    private static void metalStays(GameTestHelper h) {
        RandomSource random = RandomSource.create(4L);
        for (WeaponType type : WeaponType.values()) {
            Outline.Detail one = Outline.of(h.getLevel(), type.itemId(), 0);
            int[] wanted = one.wanted(), cells = HammerGame.start(wanted, one.columns());
            int metal = HammerGame.total(cells);
            for (int i = 0; i < 400; i++) {
                Glow glow = random.nextBoolean() ? Glow.WHITE : Glow.RED;
                int moved = HammerGame.strike(cells, wanted, one.columns(), random.nextInt(cells.length), HammerGame.moves(glow), HammerGame.runs(glow));
                check(h, moved <= HammerGame.moves(glow), "Moved " + moved);
                for (int cell : cells) check(h, cell >= 0, "Less than no metal");
                check(h, HammerGame.total(cells) == metal, type + ": " + HammerGame.total(cells) + " instead of " + metal);
            }
            int[] before = cells.clone();
            check(h, HammerGame.strike(cells, wanted, one.columns(), -1, 2, 3) == 0 && HammerGame.strike(cells, wanted, one.columns(), cells.length, 2, 3) == 0
                    && HammerGame.error(cells, before) == 0, "A strike beside the grid did something");
        }
        h.succeed();
    }

    private static ItemStack craft(GameTestHelper h, String pattern, Map<Character, Item> key) {
        List<ItemStack> grid = new ArrayList<>();
        for (char one : pattern.toCharArray()) grid.add(one == ' ' ? ItemStack.EMPTY : new ItemStack(key.get(one)));
        var input = CraftingInput.of(3, 3, grid);
        return h.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, h.getLevel()).map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
    }

    private static void recipes(GameTestHelper h) {
        List<ItemStack> made = List.of(
                craft(h, "BCBBFBBBB", Map.of('B', Items.BRICKS, 'C', Items.CAULDRON, 'F', Items.BLAST_FURNACE)),
                craft(h, "AAA N I I", Map.of('A', Items.AMETHYST_SHARD, 'N', Items.ANVIL, 'I', Items.IRON_BLOCK)),
                craft(h, "C CCACCKC", Map.of('C', Items.COPPER_INGOT, 'A', Items.AMETHYST_SHARD, 'K', Items.CAULDRON)),
                craft(h, "GAGDBDDDD", Map.of('G', Items.GOLD_INGOT, 'A', Items.AMETHYST_BLOCK, 'B', Items.BOOK, 'D', Items.CHISELED_DEEPSLATE)));
        for (int i = 0; i < 4; i++)
            check(h, made.get(i).is(ForgeStations.all().get(i).get().asItem()) && made.get(i).getCount() == 1, ForgeStations.all().get(i).getId() + " is not crafted: " + made.get(i));
        h.succeed();
    }

    private static void codec(GameTestHelper h) {
        Billet full = new Billet(3, "spirit_scythe", Billet.Stage.HAMMERED, .625f, 123_456_789_012L, 440, List.of(0, 1, 2, 9), 17, 2, .5f, .75f, .25f, .25f, 1, "Moon", 4);
        for (Billet one : List.of(full, Billet.smelted(9, .5f, 20))) {
            var tag = Billet.CODEC.encodeStart(NbtOps.INSTANCE, one).getOrThrow();
            check(h, Billet.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow().equals(one), "Saved, it is another one: " + tag);
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            Billet.STREAM_CODEC.encode(buf, one);
            check(h, Billet.STREAM_CODEC.decode(buf).equals(one) && !buf.isReadable(), "Sent, it is another one");
            check(h, one.equals(Billet.of(one.stack())), "On a stack, it is another one");
        }
        h.succeed();
    }

    /** What a Paragon's extra mistake does, of which they have one at a moderate help: once it is saved, then it is ruined like anybody's. */
    private static void extraMistakes(GameTestHelper h) {
        SmeltGame smelt = new SmeltGame();
        smelt.start(0);
        List<SmeltGame.Event> fire = new ArrayList<>();
        for (int i = 0; i < 2000 && !fire.contains(SmeltGame.Event.BURNED); i++) {
            smelt.air = 1;
            SmeltGame.Event event = smelt.tick(0, true, true, .5f);
            if (event != SmeltGame.Event.NONE) fire.add(event);
        }
        check(h, fire.equals(List.of(SmeltGame.Event.SPARED, SmeltGame.Event.BURNED)), "The fire: " + fire);
        QuenchGame quench = new QuenchGame();
        quench.start(77);
        List<QuenchGame.Event> water = new ArrayList<>();
        for (int i = 0; i < 2000 && !water.contains(QuenchGame.Event.CRACKED) && quench.age < 2000; i++) {
            QuenchGame.Event event = quench.tick(0, 20, 0, .5f);
            if (event != QuenchGame.Event.NONE) water.add(event);
        }
        check(h, water.equals(List.of(QuenchGame.Event.SPARED, QuenchGame.Event.CRACKED)), "The water: " + water);
        check(h, QuenchGame.turned(359) == -1 && QuenchGame.turned(-350) == 10 && QuenchGame.turned(90) == 0, "Turns of the head");
        h.succeed();
    }

    private static void heat(GameTestHelper h) {
        long now = now(h);
        int half = (int) ForgeTuning.HALF_LIFE_CARRIED;
        Billet billet = raw(h, 9);
        check(h, billet.heatNow(now) == 1 && TestKit.near(billet.heatNow(now + half), .5) && TestKit.near(billet.heatNow(now + half * 2L), .25), "It does not halve");
        check(h, billet.glow(now) == Glow.WHITE && billet.glow(now + half / 2) == Glow.ORANGE && billet.glow(now + half) == Glow.RED && billet.glow(now + half * 2L) == Glow.DARK, "Its colours");
        AnvilBlockEntity anvil = anvil(h);
        ServerPlayer p = smith(h, "forge-heat", anvil);
        click(anvil, p, billet.stack());
        float laid = anvil.heat();
        anvil.ahead += (long) ForgeTuning.HALF_LIFE_ANVIL;
        check(h, laid > .95f && TestKit.near(anvil.heat(), laid / 2, .001), "On the anvil it cools from " + laid + " to " + anvil.heat());
        Billet got = Billet.of(sneakClick(anvil, p));
        check(h, got != null && got.halfLife() == half && TestKit.near(got.heatNow(anvil.time() + half), got.heatNow(anvil.time()) / 2, .001)
                && got.heatNow(anvil.time()) < laid / 2, "Carried, it cools at another pace: " + got);
        h.succeed();
    }

    /** What the block entity takes for the front is the side the block's front is on, all four ways round, and the two turns undo each other. */
    private static void facing(GameTestHelper h) {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            AltarBlockEntity altar = place(h, ForgeStations.ALTAR, AltarBlockEntity.class, facing);
            BlockPos at = altar.getBlockPos();
            Vec3 front = altar.toWorld(new Vec3(.5, .5, 0));
            check(h, front.distanceTo(Vec3.atCenterOf(at).add(facing.getStepX() * .5, 0, facing.getStepZ() * .5)) < 1e-6, facing + ": the front is at " + front);
            // north's left (x 0) is west: turned with the block it is clockwise of the front less a quarter
            Direction left = facing.getCounterClockWise();
            check(h, altar.toWorld(new Vec3(0, .5, .5)).distanceTo(Vec3.atCenterOf(at).add(left.getStepX() * .5, 0, left.getStepZ() * .5)) < 1e-6, facing + ": mirrored");
            Vec3 spot = new Vec3(.1, .2, .7);
            check(h, altar.toLocal(altar.toWorld(spot)).distanceTo(spot) < 1e-6, facing + ": there and back is elsewhere");
            ServerPlayer p = smith(h, "forge-" + facing.getName(), altar);
            for (int rune = 0; rune < AltarBlockEntity.RUNES; rune++) {
                look(p, altar.toWorld(AltarBlockEntity.runeAt(rune)));
                check(h, altar.aimed(p.getEyePosition(), p.getLookAngle()) == rune, facing + ": looked at rune " + rune);
            }
            breaks(h, altar);
        }
        h.succeed();
    }

    // ---- 1 crucible

    private static ItemStack metal(int sequence, int count) { return new ItemStack(SpiritMaterials.row(sequence).metal(), count); }

    /** Metal, ingot and a block of coal. */
    private static void load(CrucibleBlockEntity crucible, ServerPlayer p, int sequence) {
        click(crucible, p, metal(sequence, sequence > 6 ? 3 : sequence > 3 ? 2 : 1));
        click(crucible, p, SpiritMaterials.ingot(sequence));
        click(crucible, p, new ItemStack(Items.COAL_BLOCK));
    }

    /** Pumps so that the heat stays at the middle of the band, until 'done' or so many ticks have gone. */
    private static void pumps(CrucibleBlockEntity crucible, ServerPlayer p, int most, BooleanSupplier done) {
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        crucible.ahead += ForgeTuning.HANDS_REST;
        float air = 0;
        for (int i = 0; i < most && !done.getAsBoolean(); i++) {
            float middle = crucible.bandCentre(), goal = ForgeTuning.FIRE_BASE + ForgeTuning.FIRE_AIR * air;
            if (crucible.time() - crucible.pumpedAt() >= ForgeTuning.PUMP_REST && goal < middle - 8 + middle - crucible.temperature()) {
                crucible.use(p);
                air = Math.min(1, air + ForgeTuning.PUMP_AIR);
            }
            ticks(crucible, 1);
            air = Math.max(0, air - ForgeTuning.AIR_FADES);
        }
    }

    private static void smelt(GameTestHelper h) {
        for (int sequence : new int[]{9, 5, 1}) {
            CrucibleBlockEntity crucible = crucible(h);
            ServerPlayer p = smith(h, "forge-smelter-" + sequence, crucible);
            load(crucible, p, sequence);
            check(h, p.getMainHandItem().isEmpty() && crucible.hasMetal() && crucible.hasIngot() && crucible.fuelTicks() == ForgeTuning.FUEL_COAL_BLOCK && !crucible.smelting(), "Loaded");
            pumps(crucible, p, 2000, () -> !crucible.hasMetal());
            Billet made = crucible.work();
            check(h, made != null && !crucible.hasMetal() && !crucible.hasIngot() && !crucible.smelting(), "Sequence " + sequence + " was not smelted");
            check(h, made.sequence() == sequence && made.stage() == Billet.Stage.SMELTED && made.smelt() > .8f && made.type().isEmpty(), "It made " + made);
            ItemStack got = click(crucible, p);
            check(h, made.sequence() == Billet.of(got).sequence() && got.getCount() == 1 && crucible.work() == null, "The billet was not handed over");
            check(h, Billet.of(got).glow(crucible.time()) == Glow.WHITE, "It is not white hot");
            check(h, click(crucible, p).isEmpty() && breaks(h, crucible).isEmpty(), "There is more where that came from");
        }
        h.succeed();
    }

    private static void smeltBurns(GameTestHelper h) {
        CrucibleBlockEntity crucible = crucible(h);
        ServerPlayer p = smith(h, "forge-burner", crucible);
        load(crucible, p, 9);
        crucible.ahead += ForgeTuning.HANDS_REST;
        for (int i = 0; i < 400 && crucible.hasMetal(); i++) {
            crucible.use(p);
            ticks(crucible, 1);
        }
        check(h, !crucible.hasMetal() && !crucible.hasIngot() && crucible.work() == null && !crucible.smelting(), "It did not burn");
        check(h, crucible.smith() == null && crucible.fuelTicks() > 0 && p.getInventory().isEmpty(), "What is left");
        check(h, breaks(h, crucible).isEmpty(), "Burned metal fell out");
        h.succeed();
    }

    private static void smeltLeft(GameTestHelper h) {
        CrucibleBlockEntity crucible = crucible(h);
        ServerPlayer p = smith(h, "forge-walker", crucible);
        load(crucible, p, 9);
        pumps(crucible, p, 200, () -> false);
        float progress = crucible.progress(), burn = crucible.burn(), heat = crucible.temperature();
        check(h, crucible.smelting() && progress > .1f && progress < 1, "It smelts: " + progress);
        check(h, sneakClick(crucible, p).isEmpty() && crucible.hasIngot(), "The ingot was taken out of the melt");
        leaves(p);
        ticks(crucible, ForgeTuning.SMITH_LEAVES - 1);
        check(h, p.getUUID().equals(crucible.smith()), "Free too soon");
        ticks(crucible, 1);
        check(h, crucible.smith() == null, "Not free");
        check(h, crucible.smelting() && crucible.hasMetal() && crucible.hasIngot() && crucible.progress() == progress && crucible.burn() == burn && crucible.temperature() < heat,
                "It did not stand still: " + crucible.progress() + " after " + progress);
        stand(p, crucible);
        pumps(crucible, p, 2000, () -> !crucible.hasMetal());
        check(h, crucible.work() != null && p.getUUID().equals(crucible.smith()), "It cannot be finished");
        List<ItemStack> fell = breaks(h, crucible);
        check(h, count(fell) == 1 && count(fell, SpiritForgeStationGameTests::isBillet) == 1, "Out fell " + fell);
        h.succeed();
    }

    private static void smeltWrongMetal(GameTestHelper h) {
        CrucibleBlockEntity crucible = crucible(h);
        ServerPlayer p = smith(h, "forge-metals", crucible);
        check(h, click(crucible, p, SpiritMaterials.ingot(9)).isEmpty() && crucible.hasIngot(), "The ingot");
        check(h, click(crucible, p, new ItemStack(Items.DIAMOND, 2)).getCount() == 2 && !crucible.hasMetal(), "Diamonds were taken for Sequence 9");
        check(h, click(crucible, p, new ItemStack(Items.IRON_INGOT, 2)).getCount() == 2 && !crucible.hasMetal(), "Two iron ingots were enough");
        check(h, click(crucible, p).isEmpty() && !crucible.smelting(), "It smelts without metal");
        check(h, click(crucible, p, new ItemStack(Items.IRON_INGOT, 5)).getCount() == 2 && crucible.metalId().equals("iron"), "Three of five are taken");
        check(h, click(crucible, p, new ItemStack(Items.IRON_INGOT, 5)).getCount() == 5, "Taken twice");
        check(h, click(crucible, p, SpiritMaterials.ingot(8)).getCount() == 1 && crucible.sequence() == 9, "A second ingot was taken");
        check(h, click(crucible, p, raw(h, 9).stack()).getCount() == 1 && crucible.work() == null, "A billet was taken too");
        check(h, sneakClick(crucible, p).is(SpiritMaterials.ingot(9).getItem()) && !crucible.hasIngot(), "The ingot back");
        ItemStack iron = sneakClick(crucible, p);
        check(h, iron.is(Items.IRON_INGOT) && iron.getCount() == 3 && !crucible.hasMetal() && crucible.smith() == null, "The iron back");
        click(crucible, p, iron);
        check(h, click(crucible, p, SpiritMaterials.ingot(5)).getCount() == 1 && !crucible.hasIngot(), "An ingot of Sequence 5 was taken with iron");
        List<ItemStack> fell = breaks(h, crucible);
        check(h, count(fell) == 3 && count(fell, one -> one.is(Items.IRON_INGOT)) == 3, "Out fell " + fell);
        h.succeed();
    }

    private static void fuel(GameTestHelper h) {
        CrucibleBlockEntity crucible = crucible(h);
        ServerPlayer p = smith(h, "forge-stoker", crucible);
        check(h, click(crucible, p, new ItemStack(Items.COAL, 2)).getCount() == 1 && crucible.fuelTicks() == ForgeTuning.FUEL_COAL, "One coal");
        check(h, click(crucible, p, new ItemStack(Items.COAL_BLOCK)).isEmpty() && crucible.fuelTicks() == ForgeTuning.FUEL_COAL + ForgeTuning.FUEL_COAL_BLOCK, "A block of coal");
        check(h, click(crucible, p, new ItemStack(Items.BLAZE_ROD)).getCount() == 1 && crucible.fuelTicks() == ForgeTuning.FUEL_MOST, "More than fits in");
        ticks(crucible, 100);
        check(h, crucible.fuelTicks() == ForgeTuning.FUEL_MOST && !crucible.burning(), "It burns before anybody pumped");
        h.succeed();
    }

    private static void reheat(GameTestHelper h) {
        CrucibleBlockEntity crucible = crucible(h);
        ServerPlayer p = smith(h, "forge-reheater", crucible);
        Billet worked = raw(h, 9).become("spirit_sword").struck(List.of(1, 2, 3)).struckCold();
        for (Billet one : List.of(worked, blade(h, 9))) {
            check(h, click(crucible, p, cold(h, one).stack()).isEmpty() && crucible.work() != null, "A cold billet was not taken");
            check(h, click(crucible, p, SpiritMaterials.ingot(9)).getCount() == 1, "An ingot beside the billet");
            if (crucible.fuelTicks() == 0) click(crucible, p, new ItemStack(Items.COAL_BLOCK));
            // the button held down: it pumps, and takes the billet out once that is hot enough
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            crucible.ahead += ForgeTuning.HANDS_REST;
            for (int i = 0; i < 1000 && p.getMainHandItem().isEmpty(); i++) {
                crucible.use(p);
                ticks(crucible, 1);
            }
            Billet hot = Billet.of(p.getMainHandItem());
            check(h, hot != null && crucible.work() == null && hot.glow(crucible.time()) == Glow.WHITE, "It was not given: " + hot);
            check(h, hot.stage() == one.stage() && hot.cells().equals(one.cells()) && hot.strikes() == one.strikes() && hot.coldStrikes() == one.coldStrikes()
                    && hot.hammer() == one.hammer() && hot.smelt() == one.smelt(), "The fire changed it: " + hot);
        }
        check(h, click(crucible, p, quenched(h, 9, "spirit_sword", .9f).stack()).getCount() == 1 && crucible.work() == null, "A quenched blade was taken");
        check(h, breaks(h, crucible).isEmpty(), "Something was left in it");
        h.succeed();
    }

    // ---- 2 anvil

    /** Right clicks the anvil with this weapon's blueprint and says what is left in the hand. */
    private static ItemStack shows(AnvilBlockEntity anvil, ServerPlayer p, WeaponType weapon) {
        return click(anvil, p, new ItemStack(Blueprints.ITEMS.get(weapon).get()));
    }

    /** A smith, the billet on the anvil before them and this weapon chosen. */
    private static ServerPlayer lays(GameTestHelper h, String name, AnvilBlockEntity anvil, WeaponType weapon, Billet billet) {
        ServerPlayer p = smith(h, name, anvil);
        check(h, click(anvil, p, billet.stack()).isEmpty() && shows(anvil, p, weapon).getCount() == 1 && weapon.itemId().equals(anvil.weapon()) && anvil.hasOutline(), "A billet for " + weapon + " on the anvil");
        return p;
    }

    private static void strike(AnvilBlockEntity anvil, ServerPlayer p, int cell) {
        anvil.ahead += ForgeTuning.STRIKE_REST;
        if (anvil.hasOutline()) aim(anvil, p, cell);
        anvil.leftClicked(p);
    }
    private static float spotX(AnvilBlockEntity anvil, int cell) {
        return (float) (AnvilBlockEntity.LEFT + (AnvilBlockEntity.RIGHT - AnvilBlockEntity.LEFT) * (cell % anvil.columns() + .5) / anvil.columns());
    }
    private static float spotZ(AnvilBlockEntity anvil, int cell) {
        return (float) (AnvilBlockEntity.BACK + (AnvilBlockEntity.FRONT - AnvilBlockEntity.BACK) * (cell / anvil.columns() + .5) / anvil.rows());
    }
    private static void aim(AnvilBlockEntity anvil, ServerPlayer p, int cell) {
        look(p, anvil.toWorld(new Vec3(AnvilBlockEntity.LEFT + (AnvilBlockEntity.RIGHT - AnvilBlockEntity.LEFT) * (cell % anvil.columns() + .5) / anvil.columns(),
                AnvilBlockEntity.TOP, AnvilBlockEntity.BACK + (AnvilBlockEntity.FRONT - AnvilBlockEntity.BACK) * (cell / anvil.columns() + .5) / anvil.rows())));
    }
    private static int[] cells(AnvilBlockEntity anvil, boolean wanted) {
        int[] all = new int[anvil.columns() * anvil.rows()];
        for (int i = 0; i < all.length; i++) all[i] = wanted ? anvil.wanted(i) : anvil.cell(i);
        return all;
    }
    /** Strikes where it helps most, so many times or until it is done. */
    private static void hammers(AnvilBlockEntity anvil, ServerPlayer p, int most) {
        for (int i = 0; i < most && anvil.hasOutline(); i++) {
            Glow glow = Glow.of(anvil.heat());
            strike(anvil, p, Math.max(0, HammerGame.best(cells(anvil, false), cells(anvil, true), anvil.columns(), HammerGame.moves(glow), HammerGame.runs(glow))));
        }
    }

    private static void blueprint(GameTestHelper h) {
        AnvilBlockEntity anvil = anvil(h);
        ServerPlayer p = smith(h, "forge-drawn", anvil);
        check(h, shows(anvil, p, WeaponType.SWORD).getCount() == 1 && anvil.work() == null, "A blueprint on a bare anvil");
        check(h, click(anvil, p, raw(h, 9).stack()).isEmpty(), "The billet was not laid on");
        check(h, anvil.weapon().isEmpty() && !anvil.hasOutline() && anvil.columns() == 0, "A weapon without a blueprint");
        click(anvil, p);
        check(h, anvil.weapon().isEmpty(), "An empty hand chose one");
        look(p, anvil.toWorld(new Vec3(.5, AnvilBlockEntity.TOP, .5)));
        strike(anvil, p, 0);
        check(h, anvil.work() != null && !anvil.started() && anvil.coldStrikes() == 0, "It was struck without a blueprint");
        ItemStack kept = shows(anvil, p, WeaponType.SWORD);
        check(h, kept.getCount() == 1 && anvil.weapon().equals("spirit_sword") && anvil.hasOutline(), "The sword was not drawn: " + anvil.weapon());
        shows(anvil, p, WeaponType.DAGGER);
        check(h, anvil.weapon().equals("spirit_dagger"), "Nor the dagger: " + anvil.weapon());
        check(h, isBillet(sneakClick(anvil, p)) && anvil.work() == null && breaks(h, anvil).isEmpty(), "The billet back");
        h.succeed();
    }

    private static void strikeAim(GameTestHelper h) {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            AnvilBlockEntity anvil = place(h, ForgeStations.ANVIL, AnvilBlockEntity.class, facing);
            ServerPlayer p = lays(h, "forge-aims-" + facing.getName(), anvil, WeaponType.SCYTHE, raw(h, 0));
            for (int cell = 0; cell < anvil.columns() * anvil.rows(); cell++) {
                aim(anvil, p, cell);
                int found = anvil.aimed(p.getEyePosition(), p.getLookAngle());
                check(h, found == cell, facing + ": looked at cell " + cell + ", found " + found);
            }
            int[] before = cells(anvil, false), wanted = cells(anvil, true);
            int cell = HammerGame.best(before, wanted, anvil.columns(), ForgeTuning.WHITE_MOVES, ForgeTuning.WHITE_RUNS);
            strike(anvil, p, cell);
            HammerGame.strike(before, wanted, anvil.columns(), cell, ForgeTuning.WHITE_MOVES, ForgeTuning.WHITE_RUNS);
            check(h, anvil.struckCell() == cell && HammerGame.error(cells(anvil, false), before) == 0 && anvil.work().strikes() == 1, facing + ": struck " + anvil.struckCell());
            anvil.leftClicked(p);
            check(h, anvil.work().strikes() == 1, "Struck twice in one tick");
            anvil.ahead += ForgeTuning.STRIKE_REST;
            p.setXRot(-60);
            anvil.leftClicked(p);
            check(h, anvil.work().strikes() == 1, "Struck with a look at the sky");
            // the client's word: believed when the look is nearly there, not when it is elsewhere
            int other = cell % anvil.columns() > 0 ? cell - 1 : cell + 1;
            anvil.pressed(p, spotX(anvil, other), spotZ(anvil, other));
            anvil.pressed(p, Float.NaN, Float.NaN);
            check(h, anvil.work().strikes() == 1, "A strike was believed of somebody who looks at the sky");
            aim(anvil, p, cell);
            anvil.pressed(p, spotX(anvil, other), spotZ(anvil, other));
            check(h, anvil.work().strikes() == 2 && anvil.struckCell() == other, "The client said cell " + other + ", struck was " + anvil.struckCell());
            breaks(h, anvil);
        }
        h.succeed();
    }

    private static void strikeCold(GameTestHelper h) {
        AnvilBlockEntity anvil = anvil(h);
        ServerPlayer p = lays(h, "forge-cold", anvil, WeaponType.SWORD, cold(h, raw(h, 9)));
        int middle = anvil.rows() / 2 * anvil.columns() + anvil.columns() / 2;
        int[] before = cells(anvil, false);
        strike(anvil, p, middle);
        strike(anvil, p, middle);
        check(h, anvil.coldStrikes() == 2 && anvil.work().strikes() == 0 && HammerGame.error(cells(anvil, false), before) == 0, "Two cold strikes: " + anvil.work());
        ItemStack off = sneakClick(anvil, p);
        check(h, Billet.of(off).coldStrikes() == 2 && click(anvil, p, off).isEmpty() && anvil.coldStrikes() == 2, "They are forgotten off the anvil");
        strike(anvil, p, middle);
        check(h, anvil.work() == null && anvil.smith() == null && p.getInventory().isEmpty(), "The third one did not crack it");
        check(h, anvil.holdsOff(false), "The held button breaks the anvil next");
        anvil.ahead += ForgeTuning.NO_BREAK;
        check(h, !anvil.holdsOff(false) && breaks(h, anvil).isEmpty(), "An empty anvil");
        h.succeed();
    }

    private static void strikesOut(GameTestHelper h) {
        AnvilBlockEntity anvil = anvil(h);
        ServerPlayer p = lays(h, "forge-clumsy", anvil, WeaponType.SWORD, raw(h, 9));
        int all = anvil.strikesLeft();
        check(h, all == HammerGame.allowed(Outline.par(Outline.of(h.getLevel(), "spirit_sword", 9)), 9, 0) && anvil.cell(0) == 0, "Strikes: " + all);
        for (int i = 1; i < all; i++) {
            strike(anvil, p, 0);
            check(h, anvil.strikesLeft() == all - i && anvil.hasOutline(), "After " + i + " strikes " + anvil.strikesLeft() + " of " + all + " are left");
        }
        strike(anvil, p, 0);
        Billet done = anvil.work();
        check(h, done != null && done.stage() == Billet.Stage.HAMMERED && done.hammer() == 0 && done.cells().isEmpty() && done.strikes() == all, "It ended as " + done);
        strike(anvil, p, 0);
        check(h, done.equals(anvil.work()), "It was struck after its end");
        check(h, Billet.of(click(anvil, p)).stage() == Billet.Stage.HAMMERED && breaks(h, anvil).isEmpty(), "It was not given");
        check(h, done.sequence() == 9 && done.type().equals("spirit_sword"), "What it became");
        h.succeed();
    }

    private static void goodEnough(GameTestHelper h) {
        AnvilBlockEntity anvil = anvil(h);
        ServerPlayer p = lays(h, "forge-lazy", anvil, WeaponType.SWORD, raw(h, 9));
        check(h, anvil.holdsOff(false) && !anvil.holdsOff(true), "Sneaking breaks an anvil nobody has struck on");
        hammers(anvil, p, 8);
        check(h, anvil.started() && anvil.hasOutline() && anvil.holdsOff(true), "Eight strikes");
        float score = HammerGame.score(cells(anvil, false), cells(anvil, true), anvil.columns());
        p.setShiftKeyDown(true);
        anvil.ahead += ForgeTuning.STRIKE_REST;
        anvil.leftClicked(p);
        p.setShiftKeyDown(false);
        check(h, anvil.work().stage() == Billet.Stage.HAMMERED && anvil.work().hammer() == score && score > 0 && score < 1, "It ended as " + anvil.work());
        h.succeed();
    }

    private static void hammer(GameTestHelper h) {
        AnvilBlockEntity anvil = anvil(h);
        for (WeaponType weapon : WeaponType.values()) {
            ServerPlayer p = lays(h, "forge-" + weapon.id(), anvil, weapon, raw(h, 9));
            // the clock of the anvil has run on: as hot as at first
            sneakClick(anvil, p);
            click(anvil, p, raw(h, 9).become(weapon.itemId()).heated(1, anvil.time(), ForgeTuning.HALF_LIFE_ANVIL).stack());
            hammers(anvil, p, 100);
            Billet done = anvil.work();
            check(h, done != null && done.stage() == Billet.Stage.HAMMERED && done.hammer() == 1 && done.type().equals(weapon.itemId()), weapon + " ended as " + done);
            check(h, isBillet(click(anvil, p)) && anvil.smith() == null, "It was not given");
        }
        h.succeed();
    }

    private static void takenOff(GameTestHelper h) {
        AnvilBlockEntity anvil = anvil(h);
        ServerPlayer p = lays(h, "forge-carrier", anvil, WeaponType.KATANA, raw(h, 4));
        hammers(anvil, p, 5);
        int[] shape = cells(anvil, false);
        int left = anvil.strikesLeft();
        check(h, shows(anvil, p, WeaponType.SWORD).getCount() == 1 && anvil.weapon().equals("spirit_katana") && anvil.started(), "Another weapon after the first strike");
        ItemStack off = sneakClick(anvil, p);
        check(h, off.getCount() == 1 && Billet.of(off).strikes() == 5 && anvil.work() == null && !anvil.hasOutline(), "Off the anvil");
        check(h, click(anvil, p).isEmpty() && anvil.work() == null, "Given twice");
        check(h, click(anvil, p, off).isEmpty() && HammerGame.error(cells(anvil, false), shape) == 0 && anvil.strikesLeft() == left && anvil.weapon().equals("spirit_katana"), "It lost its shape");
        check(h, click(anvil, p, raw(h, 9).stack()).getCount() == 1 && anvil.sequence() == 4, "A second billet was laid on");
        List<ItemStack> fell = breaks(h, anvil);
        check(h, count(fell) == 1 && Billet.of(fell.getFirst()).strikes() == 5, "Out fell " + fell);
        h.succeed();
    }

    // ---- 3 basin

    private static void water(BasinBlockEntity basin, ServerPlayer p) { click(basin, p, new ItemStack(Items.WATER_BUCKET)); }

    /** Quenches to the end, the blade held straight or turned until it falls. */
    private static void holds(BasinBlockEntity basin, ServerPlayer p, boolean straight) {
        for (int i = 0; i < 1000 && basin.quenching(); i++) {
            ticks(basin, 1);
            if (!straight) {
                p.setYRot(p.getYRot() + 20);
                continue;
            }
            p.setYRot(p.getYRot() - basin.leanX(1) * .5f / ForgeTuning.TURN);
            p.setXRot(p.getXRot() - basin.leanY(1) * .5f / ForgeTuning.TURN);
        }
    }

    private static void basinNeeds(GameTestHelper h) {
        BasinBlockEntity basin = basin(h);
        ServerPlayer p = smith(h, "forge-dry", basin);
        check(h, click(basin, p, blade(h, 9).stack()).getCount() == 1 && !basin.quenching(), "Quenched without water");
        check(h, click(basin, p, new ItemStack(Items.WATER_BUCKET)).is(Items.BUCKET) && basin.water() == ForgeTuning.WATER_MOST, "A bucket of water");
        check(h, click(basin, p, new ItemStack(Items.WATER_BUCKET)).is(Items.WATER_BUCKET), "A full basin took more");
        check(h, click(basin, p, cold(h, blade(h, 9)).stack()).getCount() == 1 && !basin.quenching(), "Quenched cold");
        check(h, click(basin, p, blade(h, 9).heated(ForgeTuning.ORANGE - .01f, basin.time(), 600).stack()).getCount() == 1 && !basin.quenching(), "Quenched when red");
        check(h, click(basin, p, raw(h, 9).stack()).getCount() == 1 && !basin.quenching(), "Quenched without a shape");
        check(h, click(basin, p, quenched(h, 9, "spirit_sword", 1).stack()).getCount() == 1 && !basin.quenching(), "Quenched twice");
        check(h, basin.water() == ForgeTuning.WATER_MOST && basin.work() == null, "It cost water");
        check(h, click(basin, p, blade(h, 9).stack()).isEmpty() && basin.quenching() && basin.water() == ForgeTuning.WATER_MOST - 1, "A hot blade was not taken");
        h.succeed();
    }

    private static void quench(GameTestHelper h) {
        for (int sequence : new int[]{9, 4, 0}) {
            BasinBlockEntity basin = basin(h);
            ServerPlayer p = smith(h, "forge-steady-" + sequence, basin);
            water(basin, p);
            click(basin, p, blade(h, sequence).stack());
            check(h, basin.quenching() && click(basin, p).isEmpty() && basin.work() != null, "Taken out in the middle");
            holds(basin, p, true);
            Billet done = basin.work();
            check(h, done != null && done.stage() == Billet.Stage.QUENCHED && done.quench() > .8f && done.heat() == 0 && done.temperPathway().isEmpty(), "Sequence " + sequence + " ended as " + done);
            check(h, done.hammer() == .9f && done.smelt() == .9f && done.quenchFlaw() == 0, "The other scores");
            ItemStack got = click(basin, p);
            check(h, done.stage() == Billet.of(got).stage() && basin.work() == null && breaks(h, basin).isEmpty(), "It was not given once");
        }
        h.succeed();
    }

    private static void quenchTemper(GameTestHelper h) {
        BasinBlockEntity basin = basin(h);
        ServerPlayer p = paragon(h, "forge-temper", basin, 7);
        water(basin, p);
        ItemStack stack = characteristic(h, true, 7);
        ForgedWeapon.Temper temper = Tempers.of(stack);
        stack.setCount(3);
        check(h, click(basin, p, stack).getCount() == 2 && basin.characteristic().getCount() == 1, "One of three goes in");
        check(h, click(basin, p, stack).getCount() == 2, "And no second one");
        click(basin, p, blade(h, 7).stack());
        holds(basin, p, true);
        Billet done = basin.work();
        check(h, done != null && done.temperPathway().equals(temper.pathway()) && done.temperSequence() == temper.sequence(), "The temper: " + done);
        check(h, basin.characteristic().isEmpty(), "The Characteristic was not used up");
        List<ItemStack> fell = breaks(h, basin);
        check(h, count(fell) == 1 && isBillet(fell.getFirst()), "Out fell " + fell);
        h.succeed();
    }

    private static void quenchCracks(GameTestHelper h) {
        BasinBlockEntity basin = basin(h);
        ServerPlayer p = paragon(h, "forge-limp", basin, 9);                         // too weak for it to be kept
        water(basin, p);
        click(basin, p, characteristic(h, true, 8));
        click(basin, p, blade(h, 8).stack());
        check(h, basin.quenching() && !basin.characteristic().isEmpty(), "No quench with a Characteristic");
        holds(basin, p, false);
        check(h, basin.work() == null && !basin.quenching() && basin.characteristic().isEmpty() && basin.smith() == null, "A blade that fell: " + basin.work());
        check(h, basin.water() == ForgeTuning.WATER_MOST - 1 && p.getInventory().isEmpty() && breaks(h, basin).isEmpty(), "Something was left of it");
        h.succeed();
    }

    private static void noTemper(GameTestHelper h) {
        BasinBlockEntity basin = basin(h);
        ServerPlayer p = smith(h, "forge-untemper", basin);
        water(basin, p);
        ItemStack stack = characteristic(h, false, 7);
        check(h, click(basin, p, stack).getCount() == 1 && basin.characteristic().isEmpty(), "It was taken from the hand");
        ItemEntity tossed = toss(h, basin, p, stack.copy());
        ticks(basin, 10);
        check(h, tossed.isAlive() && tossed.getItem().getCount() == 1 && basin.characteristic().isEmpty(), "It was taken from the water");
        fallen(h, basin);
        h.succeed();
    }

    private static ItemEntity toss(GameTestHelper h, BasinBlockEntity basin, ServerPlayer p, ItemStack stack) {
        Vec3 at = basin.toWorld(new Vec3(.5, .4, .5));
        ItemEntity thing = new ItemEntity(h.getLevel(), at.x, at.y, at.z, stack, 0, 0, 0);
        thing.setThrower(p);
        h.getLevel().addFreshEntity(thing);
        return thing;
    }

    private static void tossed(GameTestHelper h) {
        BasinBlockEntity basin = basin(h);
        ServerPlayer p = paragon(h, "forge-tosser", basin, 9), other = smith(h, "forge-thief", basin);
        ItemStack stack = characteristic(h, true, 7);
        ItemEntity three = toss(h, basin, p, stack.copyWithCount(3));
        ticks(basin, 30);
        check(h, basin.characteristic().getCount() == 1 && three.isAlive() && three.getItem().getCount() == 2, "One of three: " + basin.characteristic() + " and " + three.getItem());
        check(h, p.getUUID().equals(basin.smith()) && sneakClick(basin, other).isEmpty() && !basin.characteristic().isEmpty(), "Somebody else took it out");
        three.discard();
        check(h, sneakClick(basin, p).getCount() == 1 && basin.characteristic().isEmpty() && basin.smith() == null, "It was not given back");
        ItemEntity last = toss(h, basin, p, stack.copyWithCount(1));
        ticks(basin, 10);
        check(h, !last.isAlive() && basin.characteristic().getCount() == 1, "The last one of a stack");
        check(h, count(breaks(h, basin)) == 1, "It did not fall out once");
        h.succeed();
    }

    private static void quenchGivenUp(GameTestHelper h) {
        BasinBlockEntity basin = basin(h);
        ServerPlayer p = paragon(h, "forge-quitter", basin, 7);
        water(basin, p);
        click(basin, p, characteristic(h, true, 7));
        click(basin, p, blade(h, 7).stack());
        ticks(basin, 10);
        leaves(p);
        ticks(basin, 1);
        Billet blade = basin.work();
        check(h, !basin.quenching() && blade != null && blade.stage() == Billet.Stage.HAMMERED && blade.quenchFlaw() == ForgeTuning.FLAW && blade.heat() == 0, "Left, it is " + blade);
        check(h, !basin.characteristic().isEmpty(), "The Characteristic was eaten");
        ticks(basin, 50);
        check(h, blade.equals(basin.work()), "It went on without a smith");
        stand(p, basin);
        // once more, as hot as before: the flaw stays in the score
        click(basin, p);
        Billet hot = blade.heated(1, basin.time(), ForgeTuning.HALF_LIFE_CARRIED);
        check(h, basin.work() == null && click(basin, p, hot.stack()).isEmpty() && basin.quenching(), "Not again");
        holds(basin, p, true);
        Billet done = basin.work();
        check(h, done != null && done.quench() > .5f && done.quench() <= 1 - ForgeTuning.FLAW, "With a flaw: " + done);
        check(h, count(breaks(h, basin)) == 1, "One blade fell out");
        h.succeed();
    }

    // ---- 4 altar

    /** Waits for its turn and presses the right rune or a wrong one. False: there was no turn. */
    private static boolean press(AltarBlockEntity altar, ServerPlayer p, boolean right) {
        for (int i = 0; i < 300 && altar.awakening() && altar.answer() < 0; i++) ticks(altar, 1);
        int answer = altar.answer();
        if (answer < 0) return false;
        int rune = right ? answer : (answer + 1) % AltarBlockEntity.RUNES;
        look(p, altar.toWorld(AltarBlockEntity.runeAt(rune)));
        altar.clickedRune(p, rune);
        return true;
    }
    private static void plays(AltarBlockEntity altar, ServerPlayer p) {
        for (int i = 0; i < 200 && altar.awakening(); i++) if (!press(altar, p, true)) return;
    }

    private static void awaken(GameTestHelper h) {
        AltarBlockEntity altar = altar(h);
        ServerPlayer p = beyonder(h, "forge-waker", altar);
        Item[] wraps = {Items.LEATHER, Items.BONE, Items.BLAZE_ROD};
        WeaponType[] types = {WeaponType.DAGGER, WeaponType.KATANA, WeaponType.SPEAR};
        float[] scores = {.1f, .6f, .97f};
        Quality[] qualities = {Quality.CRUDE, Quality.SOUND, Quality.MASTERWORK};
        for (int i = 0; i < 3; i++) {
            fill(p);
            int sequence = 9 - i * 2;
            check(h, click(altar, p, blade(h, 9).stack()).getCount() == 1 && altar.work() == null, "A blade that was never quenched");
            check(h, click(altar, p, new ItemStack(wraps[i], 2)).getCount() == 2, "A hilt without a blade");
            check(h, click(altar, p, quenched(h, sequence, types[i].itemId(), scores[i]).stack()).isEmpty() && !altar.awakening(), "The blade");
            check(h, click(altar, p, new ItemStack(wraps[i], 2)).getCount() == 1 && altar.awakening() && altar.showing(), "The hilt: one of two");
            plays(altar, p);
            check(h, !altar.awakening() && altar.work() == null && altar.hilt().isEmpty() && !altar.finished().isEmpty(), "It was not awakened");
            ItemStack weapon = click(altar, p);
            ForgedWeapon made = SpiritWeapons.of(weapon);
            check(h, made != null && altar.finished().isEmpty() && click(altar, p).isEmpty(), "It was not given once: " + weapon);
            check(h, made.type() == types[i] && weapon.is(SpiritWeapons.ITEMS.get(types[i]).get()) && made.sequence() == sequence && made.hilt() == Hilt.values()[i], "It is " + made);
            check(h, made.maker().equals("forge-waker") && made.quality() == qualities[i] && !made.awake() && made.name().isEmpty() == (i < 2), "It is " + made);
            check(h, made.temper().isPresent() && made.temper().get().pathway().equals("Red Priest") && made.temper().get().sequence() == 6, "Its temper: " + made.temper());
        }
        check(h, breaks(h, altar).isEmpty(), "Something was left");
        h.succeed();
    }

    /** Blade and a bone on the altar. */
    private static void begins(GameTestHelper h, AltarBlockEntity altar, ServerPlayer p, int sequence) {
        click(altar, p, quenched(h, sequence, "spirit_sword", .9f).stack());
        click(altar, p, new ItemStack(Items.BONE));
    }

    /** Above the ingot fewer runes answer, whatever the pathway, and a shorter awakening still costs a quarter of a bar. */
    private static void fewerRunes(GameTestHelper h) {
        check(h, RuneGame.lastLength(9, 9) == 5 && RuneGame.lastLength(9, 8) == 4 && RuneGame.lastLength(9, 7) == 3 && RuneGame.lastLength(9, 5) == 1
                && RuneGame.lastLength(5, 4) == 4 && RuneGame.lastLength(5, 6) == 7, "Rows by the gap");
        for (int ingot = 1; ingot <= 9; ingot++) check(h, RuneGame.lastLength(ingot, 0) == 1, "Sequence 0 on " + ingot);
        check(h, RuneGame.lastLength(0, 0) == 9 && RuneGame.runesInAll(1) == 1 && RuneGame.runesInAll(2) == 2 && RuneGame.runesInAll(4) == 7, "Runes in all");

        AltarBlockEntity altar = altar(h);
        ServerPlayer p = beyonder(h, "forge-lofty", altar);
        for (int smith : new int[]{0, 7}) {
            SoulCore.setSequence(p, smith);
            fill(p);
            float bar = Beyonder.maxSpirituality(9), before = SoulCore.getSpirituality(p);
            begins(h, altar, p, 9);
            check(h, altar.awakening() && altar.longestRow() == (smith == 0 ? 1 : 3) && altar.rowLength() == altar.longestRow(), "Sequence " + smith + " is shown " + altar.rowLength());
            if (smith == 0) check(h, press(altar, p, true) && !altar.awakening(), "One rune was not enough");
            else plays(altar, p);
            float spent = before - SoulCore.getSpirituality(p);
            check(h, !altar.finished().isEmpty() && TestKit.near(spent, bar * ForgeTuning.SPIRITUALITY_SHARE, bar * .01), "It cost " + spent + " of " + bar);
            click(altar, p);
            p.getInventory().clearContent();
        }
        h.succeed();
    }

    private static void wrongRunes(GameTestHelper h) {
        AltarBlockEntity altar = altar(h);
        for (float health : new float[]{20, 3, 1}) {
            ServerPlayer p = beyonder(h, "forge-wrong-" + (int) health, altar);
            p.setHealth(health);
            begins(h, altar, p, 9);
            for (int i = 1; i <= 2; i++) check(h, press(altar, p, false) && altar.wrong() == i && altar.awakening() && altar.runesDone() == 0, "Wrong rune " + i);
            check(h, press(altar, p, false) && altar.work() == null && altar.hilt().isEmpty() && altar.finished().isEmpty() && !altar.awakening(), "The third one");
            check(h, p.isAlive() && p.getHealth() >= 1 && (health < 20 || p.getHealth() < 20), "Health " + health + " is now " + p.getHealth());
            check(h, p.getInventory().isEmpty() && altar.smith() == null && click(altar, p).isEmpty(), "Something was left");
        }
        check(h, breaks(h, altar).isEmpty(), "Something fell out");
        h.succeed();
    }

    private static void wrongRunesStay(GameTestHelper h) {
        AltarBlockEntity altar = altar(h);
        ServerPlayer p = beyonder(h, "forge-fled", altar);
        begins(h, altar, p, 9);
        press(altar, p, false);
        leaves(p);
        ticks(altar, 1);
        check(h, !altar.awakening() && altar.wrong() == 1 && !altar.hilt().isEmpty(), "Left: " + altar.work());
        stand(p, altar);
        check(h, sneakClick(altar, p).is(Items.BONE) && Billet.of(sneakClick(altar, p)).wrongRunes() == 1, "On the blade");
        click(altar, p, p.getMainHandItem());
        click(altar, p, new ItemStack(Items.BONE));
        check(h, press(altar, p, false) && altar.wrong() == 2 && altar.awakening(), "The second one");
        check(h, sneakClick(altar, p).isEmpty() && !altar.awakening() && altar.wrong() == 2, "Stopped by hand");
        click(altar, p);
        plays(altar, p);
        check(h, SpiritWeapons.of(altar.finished()) != null && SpiritWeapons.of(altar.finished()).quality() == Quality.FINE, "Two wrong runes of three still make one");
        h.succeed();
    }

    private static void ritualTable(GameTestHelper h) {
        AltarBlockEntity altar = altar(h);
        ServerPlayer p = beyonder(h, "forge-tableless", altar);
        begins(h, altar, p, ForgeTuning.TABLE_FROM);
        check(h, !altar.awakening() && altar.work() != null && !altar.hilt().isEmpty(), "Awakened without a table");
        TestKit.setBlock(h, new BlockPos(2, 1, 2), RitualTableBlock.TABLE.get().defaultBlockState());
        click(altar, p);
        check(h, altar.awakening(), "Not with a table either");
        plays(altar, p);
        check(h, SpiritWeapons.of(altar.finished()) != null && SpiritWeapons.of(altar.finished()).sequence() == ForgeTuning.TABLE_FROM, "It was not finished");
        h.succeed();
    }

    private static void spirituality(GameTestHelper h) {
        AltarBlockEntity altar = altar(h);
        ServerPlayer p = beyonder(h, "forge-poor", altar);
        float bar = Beyonder.maxSpirituality(p);
        SoulCore.setSpiritualityQuietly(p, 0);
        begins(h, altar, p, 9);
        check(h, press(altar, p, true) && altar.runesDone() == 0 && altar.wrong() == 0 && altar.awakening(), "A rune without spirituality");
        fill(p);
        for (int i = 0; i < 4; i++) press(altar, p, true);                      // the first round and one rune of the second
        float before = SoulCore.getSpirituality(p);
        check(h, before < bar && altar.runesDone() == 1, "Nothing was poured in");
        check(h, press(altar, p, false) && SoulCore.getSpirituality(p) == before, "A wrong rune costs");
        press(altar, p, true);
        check(h, altar.runesDone() == 1 && SoulCore.getSpirituality(p) == before, "The same rune costs twice");
        plays(altar, p);
        float spent = bar - SoulCore.getSpirituality(p);
        check(h, !altar.finished().isEmpty() && TestKit.near(spent, bar * ForgeTuning.SPIRITUALITY_SHARE, bar * .01), "In all it cost " + spent + " of " + bar);
        h.succeed();
    }

    private static void noBeyonder(GameTestHelper h) {
        AltarBlockEntity altar = altar(h);
        ServerPlayer p = smith(h, "forge-mortal", altar);
        begins(h, altar, p, 9);
        check(h, !altar.awakening() && altar.work() != null && !altar.hilt().isEmpty(), "It awakens for anybody");
        click(altar, p);
        check(h, !altar.awakening() && p.getMainHandItem().isEmpty(), "Or when asked again");
        check(h, sneakClick(altar, p).is(Items.BONE) && isBillet(sneakClick(altar, p)) && breaks(h, altar).isEmpty(), "Both come back");
        h.succeed();
    }

    // ---- all four

    private static void fullHand(GameTestHelper h) {
        AltarBlockEntity altar = altar(h);
        ServerPlayer p = beyonder(h, "forge-full", altar);
        begins(h, altar, p, 9);
        plays(altar, p);
        check(h, click(altar, p, new ItemStack(Items.DIRT, 5)).getCount() == 5 && p.getMainHandItem().is(Items.DIRT), "The dirt");
        check(h, !altar.finished().isEmpty() && p.getInventory().countItem(altar.finished().getItem()) == 0, "The weapon left the altar");
        check(h, SpiritWeapons.isForged(click(altar, p)) && breaks(h, altar).isEmpty(), "Once, and only once");
        AnvilBlockEntity anvil = anvil(h);
        stand(p, anvil);
        click(anvil, p, raw(h, 9).stack());
        p.setShiftKeyDown(true);
        check(h, click(anvil, p, new ItemStack(Items.DIRT, 5)).getCount() == 5 && anvil.work() != null, "The billet left the anvil");
        p.setShiftKeyDown(false);
        check(h, count(breaks(h, anvil)) == 1, "The billet is lost");
        h.succeed();
    }

    private static void oneSmith(GameTestHelper h) {
        AnvilBlockEntity anvil = anvil(h);
        ServerPlayer p = lays(h, "forge-first", anvil, WeaponType.SWORD, raw(h, 9)), other = smith(h, "forge-second", anvil);
        Billet before = anvil.work();
        check(h, sneakClick(anvil, other).isEmpty() && click(anvil, other, raw(h, 8).stack()).getCount() == 1, "The second took or gave something");
        strike(anvil, other, 20);
        check(h, before.equals(anvil.work()) && p.getUUID().equals(anvil.smith()), "The second changed something");
        leaves(p);
        ticks(anvil, ForgeTuning.SMITH_LEAVES - 1);
        check(h, sneakClick(anvil, other).isEmpty(), "Free too soon");
        ticks(anvil, 1);
        check(h, anvil.smith() == null && isBillet(sneakClick(anvil, other)) && anvil.work() == null && anvil.smith() == null, "Not free");
        CrucibleBlockEntity crucible = replace(h, anvil, ForgeStations.CRUCIBLE, CrucibleBlockEntity.class);
        stand(p, crucible);
        click(crucible, p, SpiritMaterials.ingot(9));
        check(h, sneakClick(crucible, other).isEmpty() && click(crucible, other, new ItemStack(Items.IRON_INGOT, 3)).getCount() == 3 && count(breaks(h, crucible)) == 1, "At the crucible");
        h.succeed();
    }

    private static <T extends StationBlockEntity> T replace(GameTestHelper h, StationBlockEntity old, RegistryObject<? extends Block> block, Class<T> kind) {
        breaks(h, old);
        return place(h, block, kind, Direction.NORTH);
    }

    private static void broken(GameTestHelper h) {
        CrucibleBlockEntity crucible = crucible(h);
        ServerPlayer p = paragon(h, "forge-breaker", crucible, 9);
        load(crucible, p, 5);
        pumps(crucible, p, 60, () -> false);
        List<ItemStack> fell = breaks(h, crucible);
        check(h, count(fell) == 3 && count(fell, one -> one.is(Items.DIAMOND)) == 2 && count(fell, one -> SpiritMaterials.ingotSequence(one) == 5) == 1, "Crucible: " + fell);

        AnvilBlockEntity anvil = anvil(h);
        click(anvil, p, raw(h, 9).stack());
        fell = breaks(h, anvil);
        check(h, count(fell) == 1 && count(fell, SpiritForgeStationGameTests::isBillet) == 1, "Anvil: " + fell);

        BasinBlockEntity basin = basin(h);
        water(basin, p);
        click(basin, p, characteristic(h, true, 9));
        click(basin, p, blade(h, 9).stack());
        ticks(basin, 10);
        fell = breaks(h, basin);
        check(h, count(fell) == 2 && count(fell, one -> isBillet(one) && Billet.of(one).quenchFlaw() == ForgeTuning.FLAW) == 1, "Basin, in the middle of a quench: " + fell);

        AltarBlockEntity altar = altar(h);
        begins(h, altar, p, 9);
        press(altar, p, false);
        fell = breaks(h, altar);
        check(h, count(fell) == 2 && count(fell, one -> one.is(Items.BONE)) == 1 && count(fell, one -> isBillet(one) && Billet.of(one).wrongRunes() == 1) == 1, "Altar: " + fell);
        altar = altar(h);
        begins(h, altar, p, 9);
        plays(altar, p);
        fell = breaks(h, altar);
        check(h, count(fell) == 1 && count(fell, SpiritWeapons::isForged) == 1, "Altar, with a weapon: " + fell);
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        check(h, p.getInventory().isEmpty(), "Something came into the hand");
        h.succeed();
    }

    /** This player breaks it by hand: what fell out besides the block itself. */
    private static List<ItemStack> digs(GameTestHelper h, StationBlockEntity station, ServerPlayer p) {
        fallen(h, station);
        Item block = station.getBlockState().getBlock().asItem();
        p.gameMode.destroyBlock(station.getBlockPos());
        List<ItemStack> fell = fallen(h, station);
        fell.removeIf(one -> one.is(block));
        return fell;
    }
    private static boolean gone(GameTestHelper h, StationBlockEntity station) { return h.getLevel().getBlockState(station.getBlockPos()).isAir(); }
    private static int spoiled(ItemStack stack) { return stack.getOrDefault(ModDataComponents.SPIRIT_SMELT_SPOILED.get(), 0); }
    private static ItemStack ingotOf(GameTestHelper h, List<ItemStack> fell, int sequence) {
        check(h, count(fell) == 4 && count(fell, one -> one.is(Items.IRON_INGOT)) == 3 && count(fell, one -> SpiritMaterials.ingotSequence(one) == sequence) == 1, "Out fell " + fell);
        return fell.stream().filter(SpiritMaterials::isIngot).findFirst().orElse(ItemStack.EMPTY);
    }
    /** A smelt that has gone well for a while and is then left to cool, out of its band. */
    private static void smeltsBadly(GameTestHelper h, CrucibleBlockEntity crucible, ServerPlayer p) {
        pumps(crucible, p, 200, () -> false);
        ticks(crucible, 100);
        check(h, crucible.smelting() && crucible.progress() > 0 && crucible.hasMetal() && p.getUUID().equals(crucible.smith()), "No smelt to break off");
    }

    private static void smithBreaksSmelt(GameTestHelper h) {
        CrucibleBlockEntity crucible = crucible(h);
        ServerPlayer p = smith(h, "forge-cheat", crucible);
        load(crucible, p, 9);
        smeltsBadly(h, crucible, p);
        List<ItemStack> fell = digs(h, crucible, p);
        check(h, gone(h, crucible) && fell.isEmpty(), "Broken by its smith, out fell " + fell);
        check(h, !crucible.hasMetal() && !crucible.hasIngot() && !crucible.smelting() && p.getInventory().isEmpty(), "Something is left");
        h.succeed();
    }

    /** In creative, where one click breaks it. */
    private static void smithBreaksQuench(GameTestHelper h) {
        BasinBlockEntity basin = basin(h);
        ServerPlayer p = paragon(h, "forge-splasher", basin, 9);
        water(basin, p);
        click(basin, p, characteristic(h, true, 8));
        click(basin, p, blade(h, 8).stack());
        ticks(basin, 10);
        check(h, basin.quenching(), "No quench to break off");
        p.setGameMode(GameType.CREATIVE);
        List<ItemStack> fell = digs(h, basin, p);
        check(h, gone(h, basin) && fell.isEmpty() && basin.work() == null && basin.characteristic().isEmpty(), "Broken by its smith, out fell " + fell);
        h.succeed();
    }

    private static void otherBreaks(GameTestHelper h) {
        CrucibleBlockEntity crucible = crucible(h);
        ServerPlayer p = smith(h, "forge-owner", crucible), other = smith(h, "forge-vandal", crucible);
        load(crucible, p, 9);
        smeltsBadly(h, crucible, p);
        for (GameType mode : List.of(GameType.CREATIVE, GameType.SURVIVAL)) {
            other.setGameMode(mode);
            check(h, digs(h, crucible, other).isEmpty() && !gone(h, crucible) && crucible.smelting() && crucible.hasMetal() && crucible.hasIngot(), "Broken by another, " + mode);
        }
        leaves(p);
        ticks(crucible, ForgeTuning.SMITH_LEAVES - 1);
        check(h, digs(h, crucible, other).isEmpty() && !gone(h, crucible), "Broken too soon");
        ticks(crucible, 1);
        ItemStack ingot = ingotOf(h, digs(h, crucible, other), 9);
        check(h, gone(h, crucible) && spoiled(ingot) > 0, "Once the smith is gone: " + ingot);

        // the basin gives up as soon as its smith leaves: then there is no work to guard
        BasinBlockEntity basin = basin(h);
        stand(p, basin);
        water(basin, p);
        click(basin, p, blade(h, 9).stack());
        ticks(basin, 10);
        check(h, digs(h, basin, other).isEmpty() && !gone(h, basin) && basin.quenching(), "A quench broken by another");
        leaves(p);
        ticks(basin, 1);
        List<ItemStack> fell = digs(h, basin, other);
        check(h, gone(h, basin) && count(fell) == 1 && Billet.of(fell.get(0)).quenchFlaw() == ForgeTuning.FLAW, "The basin: " + fell);
        h.succeed();
    }

    /** As by an explosion or a command. All comes back, but what went wrong stays with the ingot. */
    private static void removedMidSmelt(GameTestHelper h) {
        CrucibleBlockEntity crucible = crucible(h);
        ServerPlayer p = smith(h, "forge-blown-up", crucible);
        load(crucible, p, 9);
        smeltsBadly(h, crucible, p);
        fallen(h, crucible);
        h.getLevel().removeBlock(crucible.getBlockPos(), false);
        ItemStack ingot = ingotOf(h, fallen(h, crucible), 9);
        int faults = spoiled(ingot);
        check(h, faults > 20 && ingot.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines().size() == 1, "No mark: " + faults);

        // a second time, as soon as the smelt has begun: neither forgotten nor written down twice
        crucible = crucible(h);
        click(crucible, p, metal(9, 3));
        click(crucible, p, ingot);
        click(crucible, p, new ItemStack(Items.COAL_BLOCK));
        click(crucible, p);
        check(h, crucible.smelting(), "It does not smelt again");
        ingot = ingotOf(h, breaks(h, crucible), 9);
        check(h, spoiled(ingot) == faults && ingot.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines().size() == 1, "The second time: " + spoiled(ingot) + " after " + faults);

        crucible = crucible(h);
        click(crucible, p, metal(9, 3));
        click(crucible, p, ingot);
        click(crucible, p, new ItemStack(Items.COAL_BLOCK));
        CrucibleBlockEntity now = crucible;
        pumps(crucible, p, 2000, () -> !now.hasMetal());
        Billet made = crucible.work();
        float needed = SmeltGame.needed(9, 0), best = needed / (needed + faults);
        check(h, made != null && made.smelt() > .3f && made.smelt() <= best + .005f, "With " + faults + " faults it became " + made);
        check(h, count(breaks(h, crucible)) == 1, "One billet");
        h.succeed();
    }

    private static void removedClean(GameTestHelper h) {
        CrucibleBlockEntity crucible = crucible(h);
        ServerPlayer p = smith(h, "forge-clean", crucible);
        load(crucible, p, 9);
        pumps(crucible, p, 400, () -> crucible.progress() > 0);
        check(h, crucible.smelting() && crucible.progress() > 0, "It never came into the band");
        ItemStack ingot = ingotOf(h, breaks(h, crucible), 9);
        check(h, ItemStack.matches(ingot, SpiritMaterials.ingot(9)), "A clean ingot came back as " + ingot + ", " + spoiled(ingot));
        h.succeed();
    }

    /** No work runs: the smith's own hands cost nothing, before a smelt and after it. */
    private static void brokenBeforeWork(GameTestHelper h) {
        CrucibleBlockEntity crucible = crucible(h);
        ServerPlayer p = smith(h, "forge-early", crucible);
        load(crucible, p, 9);
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        ItemStack ingot = ingotOf(h, digs(h, crucible, p), 9);
        check(h, gone(h, crucible) && ItemStack.matches(ingot, SpiritMaterials.ingot(9)), "Before the smelt: " + ingot);
        for (boolean done : new boolean[]{true, false}) {
            CrucibleBlockEntity next = crucible(h);
            if (done) {
                load(next, p, 9);
                pumps(next, p, 2000, () -> !next.hasMetal());
            } else {
                click(next, p, new ItemStack(Items.COAL_BLOCK));
                click(next, p, cold(h, raw(h, 9)).stack());
                click(next, p);
                ticks(next, 20);
            }
            check(h, next.work() != null && next.burning(), "No billet in the fire");
            List<ItemStack> fell = digs(h, next, p);
            check(h, gone(h, next) && count(fell) == 1 && count(fell, SpiritForgeStationGameTests::isBillet) == 1, (done ? "A finished billet: " : "A reheating billet: ") + fell);
        }
        h.succeed();
    }

    /** As the chunk would read it again. */
    private static <T extends StationBlockEntity> T again(GameTestHelper h, T station, BiFunction<BlockPos, BlockState, T> make) {
        var registries = h.getLevel().registryAccess();
        CompoundTag saved = station.saveWithoutMetadata(registries);
        T read = make.apply(station.getBlockPos(), station.getBlockState());
        read.setLevel(h.getLevel());
        read.ahead = station.ahead;
        read.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, saved));
        CompoundTag twice = read.saveWithoutMetadata(registries);
        check(h, saved.equals(twice), "Saved " + saved + ", read " + twice);
        check(h, java.util.Objects.equals(read.work(), station.work()) && java.util.Objects.equals(read.smith(), station.smith()) && read.heat() == station.heat() && read.help() == station.help(), "Another piece or smith");
        return read;
    }

    private static void saved(GameTestHelper h) {
        CrucibleBlockEntity crucible = crucible(h);
        ServerPlayer p = paragon(h, "forge-saver", crucible, 9);
        load(crucible, p, 9);
        pumps(crucible, p, 150, () -> false);
        CrucibleBlockEntity fire = again(h, crucible, CrucibleBlockEntity::new);
        check(h, fire.smelting() && fire.burning() && fire.progress() == crucible.progress() && fire.bandCentre() == crucible.bandCentre() && fire.fuelTicks() == crucible.fuelTicks()
                && fire.metalId().equals("iron") && fire.hasIngot(), "The crucible");
        ticks(fire, 1);
        check(h, fire.smelting(), "The smelt does not go on");
        breaks(h, crucible);

        AnvilBlockEntity anvil = anvil(h);
        click(anvil, p, raw(h, 9).stack());
        shows(anvil, p, WeaponType.RAPIER);
        hammers(anvil, p, 4);
        AnvilBlockEntity iron = again(h, anvil, AnvilBlockEntity::new);
        check(h, iron.strikesLeft() == anvil.strikesLeft() && iron.struckCell() == anvil.struckCell() && iron.struckAt() == anvil.struckAt()
                && HammerGame.error(cells(iron, false), cells(anvil, false)) == 0 && iron.weapon().equals("spirit_rapier"), "The anvil");
        breaks(h, anvil);

        BasinBlockEntity basin = basin(h);
        water(basin, p);
        click(basin, p, characteristic(h, true, 9));
        click(basin, p, blade(h, 9).stack());
        ticks(basin, 12);
        BasinBlockEntity water = again(h, basin, BasinBlockEntity::new);
        check(h, water.water() == basin.water() && water.quenching() && water.leanX(1) == basin.leanX(1) && ItemStack.matches(water.characteristic(), basin.characteristic()), "The basin");
        ticks(water, 3);
        check(h, !water.quenching() && water.work().quenchFlaw() == ForgeTuning.FLAW && !water.characteristic().isEmpty(), "A quench the server stopped in goes on: " + water.work());
        breaks(h, basin);

        AltarBlockEntity altar = altar(h);
        begins(h, altar, p, 9);
        press(altar, p, false);
        AltarBlockEntity rite = again(h, altar, AltarBlockEntity::new);
        check(h, rite.awakening() && rite.wrong() == 1 && rite.hilt().is(Items.BONE) && rite.rowLength() == altar.rowLength(), "The altar");
        ticks(rite, 1);
        check(h, !rite.awakening() && rite.wrong() == 1 && rite.work() != null, "An awakening the server stopped in goes on");
        plays(altar, p);
        check(h, ItemStack.matches(again(h, altar, AltarBlockEntity::new).finished(), altar.finished()) && !altar.finished().isEmpty(), "The finished weapon");
        breaks(h, altar);
        h.succeed();
    }

    // ---- the Paragon

    private static float help(int smith, int ingot) { return SmithHelp.help(SequenceGap.weighted(smith, ingot)); }

    /** The table of help, and that it makes every number easier. */
    private static void paragonHelp(GameTestHelper h) {
        double[] heights = {13, 10, 9, 8, 7, 4, 3, 2, 1, 0};
        for (int sequence = 0; sequence <= 9; sequence++) check(h, SequenceGap.height(sequence) == heights[sequence], "Sequence " + sequence + " stands at " + SequenceGap.height(sequence));
        for (int smith = 0; smith <= 9; smith++) for (int ingot = 0; ingot <= 9; ingot++) {
            String who = "Sequence " + smith + " on " + ingot + ": " + help(smith, ingot);
            check(h, SequenceGap.weighted(smith, ingot) == -SequenceGap.weighted(ingot, smith), who + ", not the same both ways");
            check(h, help(smith, ingot) >= SmithHelp.LEAST && help(smith, ingot) <= SmithHelp.MOST, who);
            if (ingot > 0) check(h, help(smith, ingot) >= help(smith, ingot - 1), who + ", more on a stronger ingot");
            if (smith > 0) check(h, help(smith, ingot) <= help(smith - 1, ingot), who + ", less for a stronger smith");
            check(h, smith != ingot || SmithHelp.level(help(smith, ingot)).equals("moderate"), who);
        }
        check(h, help(7, 7) == .5f && help(7, 8) == 1 && help(7, 9) == 1.5f && help(0, 9) == 4 && help(0, 4) == 3.5f && SmithHelp.level(help(7, 8)).equals("lot") && SmithHelp.level(help(7, 5)).equals("little") && SmithHelp.level(help(9, 0)).equals("barely") && SmithHelp.level(0).isEmpty(), "Its words");
        check(h, help(4, 5) > help(5, 6) && help(5, 4) < help(6, 5) && help(0, 1) > help(1, 2) && help(1, 0) < help(2, 1), "The great gaps weigh no more");

        SmeltGame smelt = new SmeltGame();
        smelt.start(0);
        smelt.age = 70;
        float[] all = {0, .05f, .33f, .5f, 1, 2, 4};
        for (int i = 1; i < all.length; i++) for (int sequence = 0; sequence <= 9; sequence++) {
            float less = all[i - 1], more = all[i];
            String what = " at Sequence " + sequence + ", help " + more;
            check(h, SmeltGame.bandHalf(sequence, more) > SmeltGame.bandHalf(sequence, less) && SmeltGame.needed(sequence, more) < SmeltGame.needed(sequence, less)
                    && Math.abs(smelt.bandCentre(sequence, more) - ForgeTuning.BAND_CENTRE) < Math.abs(smelt.bandCentre(sequence, less) - ForgeTuning.BAND_CENTRE), "The fire" + what);
            check(h, HammerGame.allowed(40, sequence, more) > HammerGame.allowed(40, sequence, less) && SmithHelp.cooling(more) < SmithHelp.cooling(less) && SmithHelp.cooling(more) > 0, "The anvil" + what);
            check(h, SmithHelp.pull(more) < SmithHelp.pull(less) && SmithHelp.tips(more) < SmithHelp.tips(less), "The water" + what);
            check(h, RuneGame.beat(sequence, more) >= RuneGame.beat(sequence, less) && RuneGame.score(2, more) > RuneGame.score(2, less) && SmithHelp.spirituality(more) < SmithHelp.spirituality(less), "The runes" + what);
            check(h, SmithHelp.extraMistakes(more) >= SmithHelp.extraMistakes(less), "Mistakes" + what);
        }
        check(h, SmeltGame.bandHalf(9, 0) == ForgeTuning.BAND_WEAK && SmeltGame.needed(9, 0) == ForgeTuning.SMELT_WEAK && RuneGame.score(1, 0) == 1 - ForgeTuning.WRONG_COSTS
                && SmithHelp.cooling(0) == 1 && SmithHelp.extraMistakes(0) == 0, "Without help something is changed");
        check(h, SmithHelp.extraMistakes(help(7, 7)) == 1 && SmithHelp.extraMistakes(help(7, 8)) == 3 && SmithHelp.extraMistakes(help(0, 9)) == 12 && SmithHelp.extraMistakes(help(7, 6)) == 0, "Extra mistakes");
        h.succeed();
    }

    /** Pumps without a pause until the smelt is over. */
    private static void overheats(GameTestHelper h, CrucibleBlockEntity crucible, ServerPlayer p) {
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        crucible.ahead += ForgeTuning.HANDS_REST;
        crucible.use(p);
        check(h, crucible.smelting(), "It does not smelt");
        for (int i = 0; i < 2000 && crucible.smelting(); i++) {
            crucible.use(p);
            ticks(crucible, 1);
        }
        check(h, !crucible.smelting() && crucible.work() == null, "It did not burn");
    }

    private static void paragonBurns(GameTestHelper h) {
        CrucibleBlockEntity crucible = crucible(h);
        ServerPlayer p = paragon(h, "paragon-burns", crucible, 9);
        load(crucible, p, 9);
        overheats(h, crucible, p);
        check(h, crucible.hasMetal() && crucible.hasIngot() && p.getUUID().equals(crucible.smith()) && crucible.burn() == 0, "Something was lost");
        int least = Math.round(ForgeTuning.FAIL_FAULTS * SmeltGame.needed(9, 0));
        ItemStack ingot = sneakClick(crucible, p);
        int faults = spoiled(ingot);
        check(h, SpiritMaterials.ingotSequence(ingot) == 9 && faults >= least, "The ingot came back with faults of " + faults);
        click(crucible, p, ingot);
        overheats(h, crucible, p);
        ingot = sneakClick(crucible, p);
        check(h, spoiled(ingot) >= faults + least && ingot.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines().size() == 1, "The second time: " + spoiled(ingot) + " after " + faults);
        faults = spoiled(ingot);
        click(crucible, p, ingot);
        pumps(crucible, p, 2000, () -> !crucible.hasMetal());
        float needed = SmeltGame.needed(9, help(9, 9));
        Billet made = crucible.work();
        check(h, made != null && made.smelt() > 0 && made.smelt() <= needed / (needed + faults) + .005f, "With " + faults + " faults it became " + made);
        check(h, count(breaks(h, crucible)) == 1, "One billet");
        h.succeed();
    }

    private static void paragonCold(GameTestHelper h) {
        AnvilBlockEntity anvil = anvil(h);
        ServerPlayer p = paragon(h, "paragon-cold", anvil, 9);
        click(anvil, p, cold(h, raw(h, 9)).stack());
        shows(anvil, p, WeaponType.SWORD);
        int middle = anvil.rows() / 2 * anvil.columns() + anvil.columns() / 2;
        int[] before = cells(anvil, false);
        for (int i = 1; i <= 6; i++) {
            strike(anvil, p, middle);
            check(h, anvil.work() != null && anvil.coldStrikes() == i && anvil.work().strikes() == 0 && HammerGame.error(cells(anvil, false), before) == 0, "Cold strike " + i + ": " + anvil.work());
        }
        Billet off = Billet.of(sneakClick(anvil, p));
        click(anvil, p, off.heated(1, anvil.time(), ForgeTuning.HALF_LIFE_ANVIL).stack());
        hammers(anvil, p, 100);
        Billet done = anvil.work();
        check(h, done != null && done.stage() == Billet.Stage.HAMMERED && TestKit.near(done.hammer(), 1 - 4 * ForgeTuning.COLD_COSTS, .001), "Four strikes too many: " + done);
        check(h, count(breaks(h, anvil)) == 1, "One billet");
        h.succeed();
    }

    private static void paragonCracks(GameTestHelper h) {
        BasinBlockEntity basin = basin(h);
        ServerPlayer p = paragon(h, "paragon-cracks", basin, 9);
        water(basin, p);
        ItemStack stack = characteristic(h, true, 9);
        click(basin, p, stack.copy());
        click(basin, p, blade(h, 9).stack());
        holds(basin, p, false);
        Billet fell = basin.work();
        check(h, !basin.quenching() && fell != null && fell.stage() == Billet.Stage.HAMMERED && fell.quenchFlaw() == ForgeTuning.FLAW && fell.heat() == 0, "It fell and is " + fell);
        check(h, ItemStack.matches(basin.characteristic(), stack) && p.getUUID().equals(basin.smith()), "The Characteristic was lost");
        click(basin, p);
        click(basin, p, fell.heated(1, basin.time(), ForgeTuning.HALF_LIFE_CARRIED).stack());
        check(h, basin.quenching(), "Not again");
        holds(basin, p, true);
        Billet done = basin.work();
        check(h, done != null && done.stage() == Billet.Stage.QUENCHED && done.quench() <= 1 - ForgeTuning.FLAW && done.temperSequence() == 9 && !done.temperPathway().isEmpty(), "With a flaw: " + done);
        check(h, count(breaks(h, basin)) == 1, "One blade");
        h.succeed();
    }

    private static void paragonWrongRunes(GameTestHelper h) {
        AltarBlockEntity altar = altar(h);
        ServerPlayer p = paragon(h, "paragon-runes", altar, 9);
        begins(h, altar, p, 9);
        int most = RuneGame.mostWrong(help(9, 9));
        float health = p.getHealth();
        check(h, most == ForgeTuning.WRONG_RUNES + 1, "Wrong runes: " + most);
        for (int i = 1; i < most; i++) check(h, press(altar, p, false) && altar.wrong() == i && altar.awakening() && p.getHealth() == health, "Wrong rune " + i);
        check(h, press(altar, p, false) && !altar.awakening() && altar.wrong() == most && altar.hilt().is(Items.BONE) && altar.work() != null, "The last one: " + altar.work());
        check(h, p.isAlive() && p.getHealth() < health && p.getUUID().equals(altar.smith()), "It did not strike back");
        click(altar, p);
        check(h, altar.awakening() && press(altar, p, false) && !altar.awakening() && altar.wrong() == most + 1 && !altar.hilt().isEmpty(), "One more, and it strikes back again");
        fill(p);
        click(altar, p);
        plays(altar, p);
        ForgedWeapon made = SpiritWeapons.of(altar.finished());
        check(h, made != null && made.quality() == Quality.SOUND, "Of a blade that was fine but for that: " + made);
        check(h, count(breaks(h, altar)) == 1, "One weapon");
        h.succeed();
    }

    /** By their own hands, which ruins it for everybody else: all comes back, but never as if nothing had been. */
    private static void paragonBreaks(GameTestHelper h) {
        CrucibleBlockEntity crucible = crucible(h);
        ServerPlayer p = paragon(h, "paragon-breaks", crucible, 9);
        load(crucible, p, 9);
        pumps(crucible, p, 120, () -> false);
        check(h, crucible.smelting(), "No smelt to break off");
        ItemStack ingot = ingotOf(h, digs(h, crucible, p), 9);
        check(h, gone(h, crucible) && spoiled(ingot) >= Math.round(ForgeTuning.FAIL_FAULTS * SmeltGame.needed(9, 0)), "The ingot is as it was: " + spoiled(ingot));

        BasinBlockEntity basin = basin(h);
        water(basin, p);
        click(basin, p, characteristic(h, true, 9));
        click(basin, p, blade(h, 9).stack());
        ticks(basin, 10);
        check(h, basin.quenching(), "No quench to break off");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        List<ItemStack> fell = digs(h, basin, p);
        check(h, gone(h, basin) && count(fell) == 2 && count(fell, one -> isBillet(one) && Billet.of(one).quenchFlaw() == ForgeTuning.FLAW) == 1, "The basin: " + fell);
        h.succeed();
    }

    /** A Paragon weaker than the ingot is helped, but what goes wrong is gone. */
    private static void strongerIngotLost(GameTestHelper h) {
        CrucibleBlockEntity crucible = crucible(h);
        ServerPlayer p = paragon(h, "paragon-weak", crucible, 9);
        load(crucible, p, 8);
        check(h, crucible.help() == help(9, 8) && !Craftsman.protects(p, 8), "Help: " + crucible.help());
        overheats(h, crucible, p);
        check(h, !crucible.hasMetal() && !crucible.hasIngot() && crucible.smith() == null && crucible.help() == 0 && breaks(h, crucible).isEmpty(), "The metal");

        AnvilBlockEntity anvil = anvil(h);
        click(anvil, p, cold(h, raw(h, 8)).stack());
        shows(anvil, p, WeaponType.SWORD);
        for (int i = 0; i < ForgeTuning.COLD_STRIKES; i++) strike(anvil, p, 0);
        check(h, anvil.work() == null && breaks(h, anvil).isEmpty(), "The billet: " + anvil.work());

        AltarBlockEntity altar = altar(h);
        fill(p);
        begins(h, altar, p, 8);
        for (int i = 0; i < ForgeTuning.WRONG_RUNES; i++) press(altar, p, false);
        check(h, altar.work() == null && altar.hilt().isEmpty() && breaks(h, altar).isEmpty(), "The blade: " + altar.work());
        check(h, p.getInventory().isEmpty(), "Something came into the hand");
        h.succeed();
    }

    /** White hot by this basin's clock, however far that has run on. */
    private static ItemStack hotBlade(GameTestHelper h, BasinBlockEntity basin, int sequence) {
        return blade(h, sequence).heated(1, basin.time(), ForgeTuning.HALF_LIFE_CARRIED).stack();
    }

    /** Only a Paragon tempers, and only a blade of the Characteristic's own Sequence. Whatever is refused stays where it was. */
    private static void temperRules(GameTestHelper h) {
        BasinBlockEntity basin = basin(h);
        ServerPlayer p = paragon(h, "temper-paragon", basin, 7), other = beyonder(h, "temper-priest", basin);
        ItemStack stack = characteristic(h, true, 7);
        water(basin, other);
        check(h, click(basin, other, stack.copy()).getCount() == 1 && basin.characteristic().isEmpty(), "Taken from the hand of a Red Priest");
        ItemEntity tossed = toss(h, basin, other, stack.copy());
        ticks(basin, 10);
        check(h, tossed.isAlive() && tossed.getItem().getCount() == 1 && basin.characteristic().isEmpty(), "Taken from the water");
        tossed.discard();
        other.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

        click(basin, p, stack.copy());
        int water = basin.water();
        for (int sequence : new int[]{6, 8})
            check(h, click(basin, p, hotBlade(h, basin, sequence)).getCount() == 1 && !basin.quenching() && basin.work() == null && basin.water() == water && !basin.characteristic().isEmpty(),
                    "A blade of Sequence " + sequence);
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

        // another smith finds it in the basin
        leaves(p);
        ticks(basin, ForgeTuning.SMITH_LEAVES);
        check(h, click(basin, other, hotBlade(h, basin, 7)).getCount() == 1 && !basin.quenching() && basin.water() == water && !basin.characteristic().isEmpty(), "Another one used it");
        check(h, ItemStack.matches(sneakClick(basin, other), stack) && basin.characteristic().isEmpty(), "It cannot be taken out");
        check(h, click(basin, other, hotBlade(h, basin, 7)).isEmpty() && basin.quenching(), "Without one anybody may quench");
        holds(basin, other, true);
        check(h, isBillet(click(basin, other)), "And it is done");

        // no Paragon any more when it is done
        stand(p, basin);
        click(basin, p, stack.copy());
        click(basin, p, hotBlade(h, basin, 7));
        ticks(basin, 10);
        check(h, basin.quenching(), "The right blade was refused");
        SoulCore.setPathway(p, "Red Priest");
        holds(basin, p, true);
        Billet done = basin.work();
        check(h, done != null && done.stage() == Billet.Stage.QUENCHED && done.temperPathway().isEmpty() && ItemStack.matches(basin.characteristic(), stack), "On another Pathway it became " + done);
        h.succeed();
    }

    /** The help is that of whoever works there, as they are at that moment. */
    private static void helpFollows(GameTestHelper h) {
        CrucibleBlockEntity crucible = crucible(h);
        ServerPlayer p = paragon(h, "paragon-grows", crucible, 7), other = smith(h, "paragon-not", crucible);
        click(crucible, p, metal(7, 3));
        check(h, crucible.help() == 0, "Help with nothing");
        load(crucible, p, 7);
        check(h, crucible.help() == help(7, 7), "As soon as the ingot lies there: " + crucible.help());
        pumps(crucible, p, 40, () -> false);
        for (int sequence : new int[]{5, 9, 6}) {
            SoulCore.setSequence(p, sequence);
            ticks(crucible, 1);
            check(h, crucible.help() == help(sequence, 7) && crucible.bandHalf() == SmeltGame.bandHalf(7, help(sequence, 7)), "At Sequence " + sequence + ": " + crucible.help());
        }
        check(h, again(h, crucible, CrucibleBlockEntity::new).help() == help(6, 7), "Read again");
        leaves(p);
        ticks(crucible, ForgeTuning.SMITH_LEAVES - 1);
        check(h, crucible.smith() != null && crucible.help() == help(6, 7), "Only away: " + crucible.help());
        ticks(crucible, 1);
        check(h, crucible.smith() == null && crucible.help() == 0, "Nobody works here: " + crucible.help());
        click(crucible, other);
        check(h, other.getUUID().equals(crucible.smith()) && crucible.help() == 0, "Another smith");
        h.succeed();
    }
}
