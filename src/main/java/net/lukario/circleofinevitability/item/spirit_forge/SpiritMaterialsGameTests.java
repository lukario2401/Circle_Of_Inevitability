package net.lukario.circleofinevitability.item.spirit_forge;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Real-server checks for spirit shards and ingots (SpiritMaterials, SpiritShardDrops). Run with -PonlyTests=spirit_forge_material_*. */
public final class SpiritMaterialsGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);

    static {
        FUNCTIONS.register("spirit_forge_material_items", () -> SpiritMaterialsGameTests::items);
        FUNCTIONS.register("spirit_forge_material_recipes", () -> SpiritMaterialsGameTests::recipes);
        FUNCTIONS.register("spirit_forge_material_chances", () -> SpiritMaterialsGameTests::chances);
        FUNCTIONS.register("spirit_forge_material_measured", () -> SpiritMaterialsGameTests::measured);
        FUNCTIONS.register("spirit_forge_material_drop", () -> SpiritMaterialsGameTests::drop);
        FUNCTIONS.register("spirit_forge_material_kill_credit", () -> SpiritMaterialsGameTests::killCredit);
        FUNCTIONS.register("spirit_forge_material_no_player", () -> SpiritMaterialsGameTests::noPlayer);
        FUNCTIONS.register("spirit_forge_material_summoned", () -> SpiritMaterialsGameTests::summoned);
    }

    private SpiritMaterialsGameTests() {}

    private static final BlockPos SPOT = new BlockPos(1, 1, 2);

    private static void items(GameTestHelper h) {
        h.assertTrue(SpiritMaterials.SHARDS.size() == 10 && SpiritMaterials.INGOTS.size() == 10, "Ten of each");
        for (int sequence = 9; sequence >= 0; sequence--) {
            ItemStack shard = SpiritMaterials.shard(sequence), ingot = SpiritMaterials.ingot(sequence);
            h.assertTrue(SpiritMaterials.row(sequence).sequence() == sequence, "The line of Sequence " + sequence);
            h.assertTrue(SpiritMaterials.shardSequence(shard) == sequence && SpiritMaterials.ingotSequence(shard) == -1, "Shard " + sequence);
            h.assertTrue(SpiritMaterials.ingotSequence(ingot) == sequence && SpiritMaterials.shardSequence(ingot) == -1, "Ingot " + sequence);
        }
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        h.assertTrue(!SpiritMaterials.isShard(iron) && !SpiritMaterials.isIngot(iron) && !SpiritMaterials.isShard(ItemStack.EMPTY), "Nothing else is one");
        h.succeed();
    }

    /** What the shards, one of them swapped for 'odd' (if not null), and the metal make. Empty: nothing. */
    private static ItemStack craft(GameTestHelper h, Item shard, int count, Item odd, Item metal) {
        List<ItemStack> grid = new ArrayList<>();
        for (int i = 0; i < count; i++) grid.add(new ItemStack(i == 0 && odd != null ? odd : shard));
        grid.add(new ItemStack(metal));
        while (grid.size() < 9) grid.add(ItemStack.EMPTY);
        var input = CraftingInput.of(3, 3, grid);
        return h.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, h.getLevel())
                .map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
    }

    private static void recipes(GameTestHelper h) {
        for (SpiritMaterials.Row row : SpiritMaterials.ROWS) {
            int sequence = row.sequence();
            Item shard = SpiritMaterials.shard(sequence).getItem(), other = SpiritMaterials.shard(sequence == 0 ? 1 : sequence - 1).getItem();
            ItemStack made = craft(h, shard, row.shards(), null, row.metal());
            h.assertTrue(made.is(SpiritMaterials.ingot(sequence).getItem()) && made.getCount() == 1, "Sequence " + sequence + " makes its ingot: " + made);
            h.assertTrue(!made.is(craft(h, shard, row.shards(), other, row.metal()).getItem()), "Not with a shard of another Sequence: " + sequence);
            h.assertTrue(craft(h, shard, row.shards() + 1, null, row.metal()).isEmpty(), "Not with one shard more: " + sequence);
            if (row.shards() > 1) h.assertTrue(craft(h, shard, row.shards() - 1, null, row.metal()).isEmpty(), "Not with one shard less: " + sequence);
            h.assertTrue(craft(h, shard, row.shards(), null, Items.GOLD_INGOT).isEmpty(), "Not with another metal: " + sequence);
        }
        h.succeed();
    }

    private static void chances(GameTestHelper h) {
        h.assertTrue(TestKit.near(SpiritMaterials.dropChance(9), 1 / 5.0) && TestKit.near(SpiritMaterials.dropChance(0), 1 / 50.0), "From 1 in 5 to 1 in 50");
        for (int sequence = 8; sequence >= 0; sequence--)
            h.assertTrue(SpiritMaterials.dropChance(sequence) < SpiritMaterials.dropChance(sequence + 1), "Rarer at Sequence " + sequence);
        h.succeed();
    }

    private static void measured(GameTestHelper h) {
        RandomSource random = RandomSource.create(20270101L);
        int rolls = 100_000;
        for (int sequence = 9; sequence >= 0; sequence--) {
            int hits = 0;
            for (int i = 0; i < rolls; i++) if (SpiritShardDrops.roll(sequence, random)) hits++;
            double expected = rolls * SpiritMaterials.dropChance(sequence);
            h.assertTrue(Math.abs(hits - expected) < expected * .12, "Sequence " + sequence + ": " + hits + ", expected about " + expected);
        }
        h.succeed();
    }

    // ---- kills: all within one tick, so that the fixed roll never reaches another test

    /** A Beyonder mob about to die of any blow. */
    private static Husk beyonder(GameTestHelper h, int sequence) {
        Husk mob = TestKit.dummy(h, EntityTypes.HUSK, SPOT);
        h.assertTrue(BeyonderMobs.make(mob, "Justiciar", sequence), "A Beyonder of Sequence " + sequence);
        mob.setHealth(1);
        return mob;
    }

    /** Kills it with the roll fixed to 'hit': the shards that fell. Everything that fell is cleared away. */
    private static List<ItemStack> kill(GameTestHelper h, Husk mob, DamageSource source, boolean hit) {
        ServerLevel sl = h.getLevel();
        SpiritShardDrops.decides = (sequence, random) -> hit;
        try {
            mob.invulnerableTime = 0;
            mob.hurtServer(sl, source, 100_000);
        } finally {
            SpiritShardDrops.decides = SpiritShardDrops::roll;
        }
        h.assertTrue(mob.isDeadOrDying() && !BeyonderMobs.isBeyonder(mob), "It died and lost its characteristic");
        List<ItemStack> shards = new ArrayList<>();
        for (ItemEntity item : sl.getEntitiesOfClass(ItemEntity.class, new AABB(mob.position(), mob.position()).inflate(3), ItemEntity::isAlive)) {
            if (SpiritMaterials.isShard(item.getItem())) shards.add(item.getItem().copy());
            item.discard();
        }
        return shards;
    }

    private static void drop(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "shard-hunter");
        DamageSource blow = p.damageSources().playerAttack(p);
        for (int sequence = 9; sequence >= 0; sequence--) {
            List<ItemStack> fell = kill(h, beyonder(h, sequence), blow, true);
            h.assertTrue(fell.size() == 1 && fell.getFirst().getCount() == 1 && SpiritMaterials.shardSequence(fell.getFirst()) == sequence,
                    "One shard of Sequence " + sequence + ": " + fell);
            h.assertTrue(kill(h, beyonder(h, sequence), blow, false).isEmpty(), "None when the roll misses");
        }
        h.succeed();
    }

    /** Hit by a player, finished by something else: still the player's kill. */
    private static void killCredit(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "shard-credit");
        Husk mob = beyonder(h, 9);
        mob.setHealth(mob.getMaxHealth());
        mob.hurtServer(h.getLevel(), p.damageSources().playerAttack(p), 1);
        h.assertTrue(mob.isAlive() && mob.getKillCredit() == p, "Hit by the player");
        h.assertTrue(kill(h, mob, mob.damageSources().genericKill(), true).size() == 1, "A shard falls");
        h.succeed();
    }

    private static void noPlayer(GameTestHelper h) {
        Husk mob = beyonder(h, 9);
        h.assertTrue(kill(h, mob, mob.damageSources().genericKill(), true).isEmpty(), "No one's kill");
        Husk killer = TestKit.dummy(h, EntityTypes.HUSK, SPOT);
        h.assertTrue(kill(h, beyonder(h, 9), killer.damageSources().mobAttack(killer), true).isEmpty(), "A mob's kill");
        h.succeed();
    }

    private static void summoned(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "shard-summoned");
        Husk master = TestKit.dummy(h, EntityTypes.HUSK, SPOT);
        Husk mob = beyonder(h, 9);
        h.assertTrue(Marionette.summon(mob, master, 200), "Summoned");
        ServerLevel sl = h.getLevel();
        // (whether a summon leaves its characteristic is not this test's business, so it is not asked here)
        SpiritShardDrops.decides = (sequence, random) -> true;
        try {
            mob.hurtServer(sl, p.damageSources().playerAttack(p), 100_000);
        } finally {
            SpiritShardDrops.decides = SpiritShardDrops::roll;
        }
        h.assertTrue(mob.isDeadOrDying(), "It died");
        var items = sl.getEntitiesOfClass(ItemEntity.class, new AABB(mob.position(), mob.position()).inflate(3), ItemEntity::isAlive);
        boolean shard = items.stream().anyMatch(item -> SpiritMaterials.isShard(item.getItem()));
        items.forEach(ItemEntity::discard);
        h.assertFalse(shard, "A summon drops none");
        h.succeed();
    }
}
