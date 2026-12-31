package net.lukario.circleofinevitability.advancing;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.CharacteristicConsumption;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SequenceCommands;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobGameTests;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.BeyonderCharacteristic;
import net.lukario.circleofinevitability.item.BeyonderCharacteristicItem;
import net.lukario.circleofinevitability.item.ModDataComponents;
import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.ritual.RitualTableBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.clock.ClockTimeMarker;
import net.minecraft.world.clock.ClockTimeMarkers;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

/** Advancing between Sequences (docs/ADVANCING.md). Run: ./gradlew runGameTestServer -PadvancingTests */
public final class AdvancingGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("advancing_files", () -> AdvancingGameTests::files);
        FUNCTIONS.register("advancing_brewing", () -> AdvancingGameTests::brewing);
        FUNCTIONS.register("advancing_drinking", () -> AdvancingGameTests::drinking);
        FUNCTIONS.register("advancing_ritual", () -> AdvancingGameTests::ritual);
        FUNCTIONS.register("advancing_raw", () -> AdvancingGameTests::raw);
        FUNCTIONS.register("advancing_acting", () -> AdvancingGameTests::acting);
        FUNCTIONS.register("advancing_attraction", () -> BeyonderMobGameTests::attraction);
    }

    private static final BlockPos SPOT = new BlockPos(1, 1, 1);

    private static ServerPlayer player(GameTestHelper h, String pathway, int sequence, float digestion) {
        ServerPlayer p = TestKit.player(h, "advancing");
        SoulCore.setPathway(p, pathway);
        SoulCore.setSequence(p, sequence);
        SoulCore.setDigestion(p, digestion);
        return p;
    }

    /** Drinks it and answers what is in the hand afterwards. */
    private static ItemStack drink(ServerPlayer p, String pathway, int sequence) {
        ItemStack left = SequencePotionItem.of(pathway, sequence).finishUsingItem(p.level(), p);
        p.setItemInHand(InteractionHand.MAIN_HAND, left);
        return left;
    }

    private static void files(GameTestHelper h) {
        for (String pathway : SequenceCommands.PATHWAYS) {
            for (int sequence = 8; sequence >= 0; sequence--) {
                h.assertTrue(SequencePotion.find(h.getLevel(), pathway, sequence) != null, "A recipe for " + pathway + " " + sequence);
                h.assertTrue((AdvancementRitual.find(h.getLevel(), pathway, sequence) != null) == (sequence <= 5),
                        "A ritual from Sequence 5 on: " + pathway + " " + sequence);
            }
        }
        var shared = new SequencePotion("", 8, List.of());
        var own = new SequencePotion("Fool", 8, List.of());
        h.assertTrue(PathwayFiles.pick(Stream.of(own, shared), "Fool", 8) == own && PathwayFiles.pick(Stream.of(shared, own), "Fool", 8) == own,
                "A Pathway's own file replaces the shared one");
        h.assertTrue(PathwayFiles.pick(Stream.of(own, shared), "Door", 8) == shared && PathwayFiles.pick(Stream.of(own), "Door", 8) == null,
                "Another Pathway's file is not used");
        h.succeed();
    }

    private static void bottle(GameTestHelper h, ServerPlayer p) {
        BlockPos pos = h.absolutePos(SPOT);
        p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    private static ItemEntity drop(GameTestHelper h, ItemStack stack) {
        Vec3 at = Vec3.atCenterOf(h.absolutePos(SPOT));
        ItemEntity item = new ItemEntity(h.getLevel(), at.x, at.y, at.z, stack, 0, 0, 0);
        h.getLevel().addFreshEntity(item);
        return item;
    }

    /** With a Pathway that has no files of its own. */
    private static void brewing(GameTestHelper h) {
        ServerPlayer p = player(h, "Sun", 9, 0);
        h.setBlock(SPOT, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
        ItemEntity main = drop(h, BeyonderCharacteristicItem.of("Sun", 8));
        ItemEntity shards = drop(h, new ItemStack(Items.AMETHYST_SHARD, 5));
        ItemEntity eyes = drop(h, new ItemStack(Items.SPIDER_EYE, 1));
        bottle(h, p);
        h.setBlock(SPOT.below(), Blocks.CAMPFIRE);
        bottle(h, p);
        h.assertTrue(main.isAlive() && shards.getItem().getCount() == 5 && eyes.isAlive() && p.getMainHandItem().is(Items.GLASS_BOTTLE),
                "A cold cauldron or a missing ingredient takes nothing");
        ItemEntity more = drop(h, new ItemStack(Items.SPIDER_EYE, 1));
        bottle(h, p);
        h.assertTrue(new BeyonderCharacteristic("Sun", 8).equals(p.getMainHandItem().get(ModDataComponents.SEQUENCE_POTION.get())),
                "The potion is in the bottle: " + p.getMainHandItem());
        h.assertTrue(!main.isAlive() && !eyes.isAlive() && !more.isAlive() && shards.getItem().getCount() == 1, "Exactly the recipe is used up");
        h.assertTrue(h.getBlockState(SPOT).getValue(LayeredCauldronBlock.LEVEL) == 2, "One bottle of water is gone");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
        bottle(h, p);
        h.assertTrue(p.getMainHandItem().is(Items.POTION), "Without a characteristic it is an ordinary cauldron");
        h.succeed();
    }

    private static void drinking(GameTestHelper h) {
        ServerPlayer p = player(h, "Fool", 9, 99);
        h.assertTrue(drink(p, "Fool", 8).is(ModItems.SEQUENCE_POTION.get()) && SoulCore.getSequence(p) == 9, "Not digested: refused and kept");
        SoulCore.setDigestion(p, 100);
        h.assertTrue(drink(p, "Door", 8).is(ModItems.SEQUENCE_POTION.get()) && drink(p, "Fool", 7).is(ModItems.SEQUENCE_POTION.get())
                && SoulCore.getSequence(p) == 9, "Another Pathway's or a later potion: refused and kept");
        p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack(), "beyonder advance");
        h.assertTrue(SoulCore.getSequence(p) == 9 && SoulCore.getDigestion(p) == 100, "The command only shows the list");
        h.assertTrue(drink(p, "Fool", 8).is(Items.GLASS_BOTTLE), "Drunk, the bottle stays");
        h.assertTrue(SoulCore.getSequence(p) == 8 && SoulCore.getDigestion(p) == 0, "Advanced, digestion starts again");
        h.succeed();
    }

    private static void clock(GameTestHelper h, ResourceKey<ClockTimeMarker> hour) {
        h.getLevel().dimensionType().defaultClock().ifPresent(clock -> h.getLevel().clockManager().moveToTimeMarker(clock, hour));
    }

    private static void ritual(GameTestHelper h) {
        ServerPlayer p = player(h, "Sun", 6, 100);
        BlockPos table = h.absolutePos(SPOT);
        var rank = new RitualCondition.AltarRank(2);
        h.assertTrue(AdvancementRitual.table(p) == null, "No table yet");
        h.assertTrue(drink(p, "Sun", 5).is(ModItems.SEQUENCE_POTION.get()) && SoulCore.getSequence(p) == 6, "No ritual, no Sequence 5");
        h.setBlock(SPOT, RitualTableBlock.TABLE.get());
        h.assertTrue(table.equals(AdvancementRitual.table(p)) && !rank.isMet(p, table), "A bare table is rank 1");
        drink(p, "Sun", 5);
        h.assertTrue(SoulCore.getSequence(p) == 6, "The altar is too low");
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) h.setBlock(SPOT.offset(x, -1, z), Blocks.POLISHED_DEEPSLATE);
        h.assertTrue(rank.isMet(p, table), "Rank 2");

        var villagers = new RitualCondition.Present(List.of(EntityTypes.VILLAGER), 2, 3);
        h.spawnWithNoFreeWill(EntityTypes.VILLAGER, SPOT.above());
        h.assertFalse(villagers.isMet(p, table), "One is not enough");
        h.spawnWithNoFreeWill(EntityTypes.VILLAGER, SPOT.above());
        h.assertTrue(villagers.isMet(p, table), "Two are");

        var offering = new RitualCondition.Offering(Items.GOLD_INGOT.builtInRegistryHolder(), 3);
        p.getInventory().add(new ItemStack(Items.GOLD_INGOT, 2));
        h.assertFalse(offering.isMet(p, table), "Too little gold");
        p.getInventory().add(new ItemStack(Items.GOLD_INGOT, 2));
        h.assertTrue(offering.isMet(p, table), "Enough gold");
        offering.spend(p);
        h.assertTrue(p.getInventory().countItem(Items.GOLD_INGOT) == 1, "The offering is taken");

        // this test runs alone (its test environment), so it may move the clock
        clock(h, ClockTimeMarkers.DAY);
        h.runAfterDelay(3, () -> {
            h.assertTrue(drink(p, "Sun", 5).is(ModItems.SEQUENCE_POTION.get()) && SoulCore.getSequence(p) == 6, "Refused by day");
            clock(h, ClockTimeMarkers.NIGHT);
        });
        h.runAfterDelay(6, () -> {
            h.assertTrue(drink(p, "Sun", 5).is(Items.GLASS_BOTTLE) && SoulCore.getSequence(p) == 5, "The whole ritual at night: Sequence 5");
            clock(h, ClockTimeMarkers.DAY);
            h.succeed();
        });
    }

    private static void raw(GameTestHelper h) {
        ServerPlayer p = player(h, "Fool", 9, 100);
        ItemStack next = BeyonderCharacteristicItem.of("Fool", 8);
        h.assertFalse(CharacteristicConsumption.consume(p, h.getLevel(), next, new BeyonderCharacteristic("Fool", 8)), "It has to be brewed");
        h.assertTrue(next.getCount() == 1 && SoulCore.getSequence(p) == 9, "Refused and kept");
        SoulCore.setPathway(p, "none");
        ItemStack first = BeyonderCharacteristicItem.of("Door", 9);
        h.assertTrue(CharacteristicConsumption.consume(p, h.getLevel(), first, new BeyonderCharacteristic("Door", 9))
                && SoulCore.getPathway(p).equals("Door"), "The first one is still eaten");
        h.succeed();
    }

    private static void acting(GameTestHelper h) {
        h.assertTrue(Acting.rulesOf(h.getLevel(), "Miracle Invoker").size() == 2 && Acting.rulesOf(h.getLevel(), "Everlasting").isEmpty(), "Rules by Pathway");
        ServerPlayer p = player(h, "none", 9, 0);
        var stat = Stats.CUSTOM.get(Stats.FISH_CAUGHT);
        var rule = new Acting.Rule("fish", stat, 2, 10, 60, List.of());
        p.awardStat(stat, 5);
        h.assertFalse(Acting.check(p, rule), "What was done before does not count");
        p.awardStat(stat, 1);
        h.assertFalse(Acting.check(p, rule), "One of two");
        p.awardStat(stat, 1);
        float before = SoulCore.getDigestion(p);
        h.assertTrue(Acting.check(p, rule) && TestKit.near(SoulCore.getDigestion(p), before + 10, .01), "Two of two");
        p.awardStat(stat, 5);
        h.assertFalse(Acting.check(p, rule), "Resting");
        var never = new Acting.Rule("both", stat, 1, 10, 0, List.of(new RitualCondition.Time(RitualCondition.Time.When.NIGHT),
                new RitualCondition.Time(RitualCondition.Time.When.DAY)));
        Acting.check(p, never);
        p.awardStat(stat, 1);
        h.assertFalse(Acting.check(p, never), "Only while its conditions are met");
        h.succeed();
    }

    private AdvancingGameTests() {}
}
