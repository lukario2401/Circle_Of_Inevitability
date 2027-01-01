package net.lukario.circleofinevitability.item.spirit_forge;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SequenceCommands;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.HungerDrain;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.BeyonderCharacteristicItem;
import net.lukario.circleofinevitability.status.Concealment;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraftforge.registries.DeferredRegister;

import java.util.HashSet;
import java.util.function.Consumer;

/**
 * Spirit Forge, part 5: tempers and the craftsman (ingots: SpiritMaterialsGameTests, blueprints and books:
 * ForgingKnowledgeGameTests). Run with -PonlyTests=spirit_forge_material_* (names start with that). Each test calls the
 * hooks of Tempers itself and is over within one tick, so what it says about rain, light and dice reaches no other test.
 */
public final class SpiritForgeMaterialGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);

    static {
        test("temper_table", SpiritForgeMaterialGameTests::table);
        test("temper_strength", SpiritForgeMaterialGameTests::strength);
        test("temper_resonance", SpiritForgeMaterialGameTests::resonance);
        test("temper_none", SpiritForgeMaterialGameTests::none);
        test("temper_red_priest", SpiritForgeMaterialGameTests::redPriest);
        test("temper_sun", SpiritForgeMaterialGameTests::sun);
        test("temper_darkness", SpiritForgeMaterialGameTests::darkness);
        test("temper_tyrant", SpiritForgeMaterialGameTests::tyrant);
        test("temper_tyrant_rain", SpiritForgeMaterialGameTests::tyrantRain);
        test("temper_twilight_giant", SpiritForgeMaterialGameTests::twilightGiant);
        test("temper_moon", SpiritForgeMaterialGameTests::moon);
        test("craftsman", SpiritForgeMaterialGameTests::craftsman);
    }

    private SpiritForgeMaterialGameTests() {}

    private static final BlockPos SPOT = new BlockPos(1, 1, 2);

    private static void test(String name, Consumer<GameTestHelper> test) {
        FUNCTIONS.register("spirit_forge_material_" + name, () -> test);
    }

    private static void check(GameTestHelper h, boolean right, String what) {
        h.assertTrue(right, Component.literal(what));
    }

    private static void near(GameTestHelper h, double is, double should, String what) {
        check(h, TestKit.near(is, should, .01), what + ": " + is + ", should be " + should);
    }

    /** An awake sword of that temper (null: none), ingot and Characteristic of these Sequences. */
    private static ItemStack sword(String pathway, int ingot, int characteristic) {
        ItemStack stack = SpiritWeapons.make(WeaponType.SWORD, ingot, Quality.SOUND,
                pathway == null ? null : new ForgedWeapon.Temper(pathway, characteristic), Hilt.LEATHER, "");
        SpiritWeapons.setAwake(stack, true);
        return stack;
    }

    /** At full strength. */
    private static ItemStack sword(String pathway) { return sword(pathway, 0, 0); }

    /** A player of no Pathway, or of the temper's own. */
    private static ServerPlayer player(GameTestHelper h, String name, String pathway) {
        ServerPlayer player = TestKit.player(h, name);
        SoulCore.setPathway(player, pathway);
        return player;
    }

    private static void hit(ServerPlayer player, LivingEntity target, ItemStack stack, float dealt) {
        Tempers.onHit(player, target, stack, SpiritWeapons.of(stack), dealt);
    }

    /** One call of onTick, as if the player were that many ticks old. */
    private static void tick(ServerPlayer player, ItemStack stack, int age) {
        player.tickCount = age;
        Tempers.onTick(player, stack, SpiritWeapons.of(stack));
    }

    private static float factor(ServerPlayer player, LivingEntity target, ItemStack stack) {
        return Tempers.damageFactor(player, target, SpiritWeapons.of(stack));
    }

    private static void table(GameTestHelper h) {
        check(h, new HashSet<>(Tempers.pathways()).size() == Tempers.pathways().size() && !Tempers.pathways().isEmpty(), "A Pathway twice in the table");
        for (String pathway : Tempers.pathways()) {
            check(h, SequenceCommands.PATHWAYS.contains(pathway), "No Pathway " + pathway);
            check(h, Tempers.exists(pathway), pathway + " does not exist");
            ForgedWeapon.Temper temper = Tempers.of(BeyonderCharacteristicItem.of(pathway, 5));
            check(h, temper != null && temper.pathway().equals(pathway) && temper.sequence() == 5, pathway + " gives " + temper);
            check(h, Tempers.describe(SpiritWeapons.of(sword(pathway)), null).size() == 3, pathway + " is described in three lines");
        }
        check(h, new HashSet<>(Tempers.pathways()).equals(new HashSet<>(SequenceCommands.PATHWAYS)), "Every Pathway has a temper");
        for (String pathway : SequenceCommands.PATHWAYS) check(h, TemperColours.of(pathway) != null, pathway + " has no colour");
        check(h, !Tempers.exists("none") && Tempers.of(BeyonderCharacteristicItem.of("none", 5)) == null, "No Pathway, no temper");
        check(h, Tempers.of(new ItemStack(Items.DIAMOND)) == null && Tempers.of(ItemStack.EMPTY) == null, "Nor does anything else");
        h.succeed();
    }

    private static void strength(GameTestHelper h) {
        near(h, Tempers.strength(SpiritWeapons.of(sword("Sun", 9, 9))), .4, "At Sequence 9");
        near(h, Tempers.strength(SpiritWeapons.of(sword("Sun", 0, 0))), 1, "At Sequence 0");
        float step = Tempers.strength(SpiritWeapons.of(sword("Sun", 8, 8))) - Tempers.strength(SpiritWeapons.of(sword("Sun", 9, 9)));
        for (int sequence = 9; sequence >= 0; sequence--) {
            float both = Tempers.strength(SpiritWeapons.of(sword("Sun", sequence, sequence)));
            near(h, Tempers.strength(SpiritWeapons.of(sword("Sun", sequence, 0))), both, "A weak ingot, " + sequence);
            near(h, Tempers.strength(SpiritWeapons.of(sword("Sun", 0, sequence))), both, "A weak Characteristic, " + sequence);
            if (sequence < 9) near(h, both - Tempers.strength(SpiritWeapons.of(sword("Sun", sequence + 1, sequence + 1))), step, "An even step to " + sequence);
        }
        check(h, step > 0, "It grows");
        check(h, Tempers.strength(SpiritWeapons.of(sword(null))) == 0, "No temper, no strength");
        h.succeed();
    }

    private static void resonance(GameTestHelper h) {
        ServerPlayer own = player(h, "temper-own", "Red Priest"), other = player(h, "temper-other", "Moon");
        ItemStack stack = sword("Red Priest");
        ForgedWeapon weapon = SpiritWeapons.of(stack);
        near(h, Tempers.costFactor(own, weapon), .75, "The cost of your own");
        near(h, Tempers.costFactor(other, weapon), 1, "The cost of another's");
        check(h, Tempers.describe(weapon, own).size() == 4 && Tempers.describe(weapon, other).size() == 3, "Only your own says so");

        Mob target = TestKit.dummy(h, EntityTypes.HUSK, SPOT, 200, 200);
        hit(other, target, stack, 5);
        int plain = target.getRemainingFireTicks();
        target.clearFire();
        hit(own, target, stack, 5);
        near(h, target.getRemainingFireTicks(), plain * 1.25, "The trait");

        SoulCore.setSpirituality(own, 0);
        SoulCore.setSpirituality(other, 0);
        own.setHealth(10);
        other.setHealth(10);
        tick(own, stack, 40);
        tick(other, stack, 40);
        near(h, 10 - own.getHealth(), (10 - other.getHealth()) / 2, "The drawback");
        h.succeed();
    }

    /** No temper, or one that nobody knows: no hook does anything. */
    private static void none(GameTestHelper h) {
        ServerPlayer player = player(h, "temper-none", "none");
        Mob target = TestKit.dummy(h, EntityTypes.HUSK, SPOT, 200, 200);
        player.setHealth(10);
        for (ItemStack stack : new ItemStack[]{sword(null), sword("none")}) {
            ForgedWeapon weapon = SpiritWeapons.of(stack);
            for (int i = 0; i < 6; i++) hit(player, target, stack, 5);
            tick(player, stack, 80);
            near(h, factor(player, target, stack), 1, "Damage");
            near(h, Tempers.reachBonus(player, weapon), 0, "Reach");
            near(h, Tempers.costFactor(player, weapon), 1, "Cost");
            check(h, Tempers.describe(weapon, player).isEmpty(), "No text");
            Tempers.onEnd(player);
        }
        check(h, target.getHealth() == 200 && target.getRemainingFireTicks() <= 0 && player.getHealth() == 10 && player.getActiveEffects().isEmpty(), "Something happened");
        h.succeed();
    }

    private static void redPriest(GameTestHelper h) {
        ServerPlayer player = player(h, "temper-fire", "none");
        Mob target = TestKit.dummy(h, EntityTypes.HUSK, SPOT, 200, 200);
        ItemStack stack = sword("Red Priest");
        hit(player, target, sword("Red Priest", 9, 9), 5);
        near(h, target.getRemainingFireTicks(), 64, "Weakest fire");
        hit(player, target, stack, 5);
        near(h, target.getRemainingFireTicks(), 160, "Strongest fire");
        target.setRemainingFireTicks(400);
        hit(player, target, stack, 5);
        check(h, target.getRemainingFireTicks() == 400, "A longer fire goes on");

        float full = Beyonder.maxSpirituality(player);
        player.setHealth(10);
        SoulCore.setSpirituality(player, full * .3f);
        tick(player, stack, 40);
        near(h, player.getHealth(), 10, "With enough spirituality");
        SoulCore.setSpirituality(player, full * .2f);
        tick(player, stack, 41);
        near(h, player.getHealth(), 10, "Not every tick");
        tick(player, stack, 80);
        near(h, player.getHealth(), 9, "With too little");
        player.setHealth(1.5f);
        for (int i = 3; i < 8; i++) tick(player, stack, i * 40);
        check(h, player.isAlive() && player.getHealth() >= 1, "It never kills: " + player.getHealth());

        ServerPlayer creative = TestKit.player(h).name("temper-creative").mode(GameType.CREATIVE).spawn();
        creative.setHealth(10);
        SoulCore.setSpirituality(creative, 0);
        tick(creative, stack, 40);
        near(h, creative.getHealth(), 10, "Creative");
        h.succeed();
    }

    private static void sun(GameTestHelper h) {
        ServerPlayer player = player(h, "temper-sun", "none"), own = player(h, "temper-sun-own", "Sun");
        ItemStack stack = sword("Sun");
        near(h, factor(player, TestKit.dummy(h, EntityTypes.HUSK, SPOT), stack), 1.5, "Undead");
        near(h, factor(player, TestKit.dummy(h, EntityTypes.PIG, SPOT), stack), 1, "A pig");

        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 400));
        tick(player, stack, 1);
        check(h, player.hasEffect(MobEffects.GLOWING) && !player.hasEffect(MobEffects.INVISIBILITY), "Glows, seen by everyone");
        Concealment.hide(player, 100);
        tick(player, stack, 2);
        check(h, !Concealment.isHidden(player), "Cannot step out of the world");
        Tempers.onEnd(player);
        check(h, !player.hasEffect(MobEffects.GLOWING), "The glow goes with the weapon");

        player.addEffect(new MobEffectInstance(MobEffects.GLOWING, 400));
        tick(player, stack, 3);
        Tempers.onEnd(player);
        check(h, player.hasEffect(MobEffects.GLOWING), "Somebody else's glow stays");

        tick(own, stack, 200);
        check(h, own.hasEffect(MobEffects.GLOWING), "With resonance: five seconds on");
        tick(own, stack, 300);
        check(h, !own.hasEffect(MobEffects.GLOWING), "Five seconds off");
        h.succeed();
    }

    private static void darkness(GameTestHelper h) {
        ServerPlayer player = player(h, "temper-dark", "none"), own = player(h, "temper-dark-own", "Darkness");
        Mob target = TestKit.dummy(h, EntityTypes.HUSK, SPOT);
        ItemStack stack = sword("Darkness");
        var darkness = Tempers.darkness;
        var sunlight = Tempers.sunlight;
        try {
            Tempers.sunlight = one -> false;
            Tempers.darkness = one -> one == player || one == own ? 1 : 0;        // judged where the holder stands
            near(h, factor(player, target, stack), 1.4, "Pitch black");
            near(h, factor(own, target, stack), 1.5, "Pitch black, resonance");
            Tempers.darkness = one -> .5;
            near(h, factor(player, target, stack), 1.2, "Half dark");
            Tempers.darkness = one -> 0;
            near(h, factor(player, target, stack), 1, "Lamplight");
            Tempers.sunlight = one -> true;
            near(h, factor(player, target, stack), .8, "Sunlight");
            near(h, factor(own, target, stack), .9, "Sunlight, resonance");
        } finally {
            Tempers.darkness = darkness;
            Tempers.sunlight = sunlight;
        }
        h.succeed();
    }

    private static void tyrant(GameTestHelper h) {
        ServerPlayer player = player(h, "temper-storm", "none"), other = player(h, "temper-storm-2", "none");
        Mob target = TestKit.dummy(h, EntityTypes.HUSK, SPOT, 200, 200);
        ItemStack stack = sword("Tyrant");
        for (int i = 1; i <= 10; i++) {
            float before = target.getHealth();
            target.invulnerableTime = 20;                                       // as right after the hit
            hit(player, target, stack, 5);
            hit(other, target, sword(null), 5);
            float lost = before - target.getHealth();
            check(h, i % 5 == 0 ? lost > 4 : lost == 0, "Hit " + i + " took " + lost);
            check(h, !Tempers.isAnswering(), "It is over");
        }
        for (int i = 1; i <= 4; i++) hit(player, target, stack, 5);
        float before = target.getHealth();
        hit(other, target, stack, 5);
        check(h, target.getHealth() == before, "Everybody counts their own");
        Mob dead = TestKit.dummy(h, EntityTypes.HUSK, SPOT);
        dead.setHealth(0);
        hit(player, dead, stack, 5);
        hit(player, target, stack, 5);
        check(h, target.getHealth() < before, "A killing blow leaves the lightning for the next one");
        h.succeed();
    }

    private static void tyrantRain(GameTestHelper h) {
        ServerPlayer player = player(h, "temper-rain", "none"), own = player(h, "temper-rain-own", "Tyrant");
        ItemStack stack = sword("Tyrant");
        float[] chance = {0};
        var rain = Tempers.rain;
        var roll = Tempers.roll;
        try {
            Tempers.roll = (random, asked) -> { chance[0] = asked; return true; };
            Tempers.rain = one -> false;
            player.setHealth(20);
            tick(player, stack, 20);
            check(h, player.getHealth() == 20 && chance[0] == 0, "Dry");
            Tempers.rain = one -> true;
            tick(player, stack, 21);
            check(h, player.getHealth() == 20 && chance[0] == 0, "Once a second");
            player.invulnerableTime = 0;
            tick(player, stack, 40);
            check(h, player.getHealth() < 20 && player.isAlive(), "Struck: " + player.getHealth());
            near(h, chance[0] * 100, 3, "Percent");
            Tempers.roll = (random, asked) -> { chance[0] = asked; return false; };
            float before = own.getHealth();
            tick(own, stack, 40);
            near(h, chance[0] * 100, 1.5, "Percent with resonance");
            check(h, own.getHealth() == before, "Lucky");
        } finally {
            Tempers.rain = rain;
            Tempers.roll = roll;
        }
        h.succeed();
    }

    private static void twilightGiant(GameTestHelper h) {
        ServerPlayer player = player(h, "temper-giant", "none"), own = player(h, "temper-giant-own", "Twilight Giant");
        Mob target = TestKit.dummy(h, EntityTypes.HUSK, SPOT);
        ItemStack stack = sword("Twilight Giant"), weak = sword("Twilight Giant", 9, 9);
        near(h, factor(player, target, stack), 1.25, "Damage");
        near(h, factor(player, target, weak), 1.1, "Weakest damage");
        near(h, Tempers.reachBonus(player, SpiritWeapons.of(stack)), .5, "Reach");
        near(h, Tempers.reachBonus(player, SpiritWeapons.of(weak)), .5, "Reach at any strength");
        near(h, Tempers.reachBonus(own, SpiritWeapons.of(stack)), .625, "Reach with resonance");

        double before = player.getAttributeValue(Attributes.MOVEMENT_SPEED), ownBefore = own.getAttributeValue(Attributes.MOVEMENT_SPEED);
        for (int i = 0; i < 5; i++) tick(player, stack, i);
        near(h, player.getAttributeValue(Attributes.MOVEMENT_SPEED) / before, .9, "Slower, once");
        tick(own, stack, 1);
        near(h, own.getAttributeValue(Attributes.MOVEMENT_SPEED) / ownBefore, .95, "Slower with resonance");
        Tempers.onEnd(player);
        near(h, player.getAttributeValue(Attributes.MOVEMENT_SPEED) / before, 1, "As fast as before");
        tick(own, sword("Moon"), 2);
        near(h, own.getAttributeValue(Attributes.MOVEMENT_SPEED) / ownBefore, 1, "Another weapon in the hand");
        h.succeed();
    }

    private static void moon(GameTestHelper h) {
        ServerPlayer player = player(h, "temper-moon", "none");
        Mob target = TestKit.dummy(h, EntityTypes.HUSK, SPOT, 200, 200);
        ItemStack stack = sword("Moon");
        player.getFoodData().setFoodLevel(10);
        player.getFoodData().setSaturation(5);
        player.setHealth(10);
        hit(player, target, stack, 10);
        near(h, player.getHealth(), 12, "Healed");
        near(h, HungerDrain.reserve(player), 14.7, "Hungrier by a hit");
        hit(player, target, stack, .5f);
        near(h, player.getHealth(), 12.5, "Never more than it dealt");
        hit(player, target, sword("Moon", 9, 9), 10);
        near(h, player.getHealth(), 13.3, "Healed by the weakest");

        double left = HungerDrain.reserve(player);
        tick(player, stack, 81);
        near(h, HungerDrain.reserve(player), left, "Not every tick");
        tick(player, stack, 160);
        near(h, HungerDrain.reserve(player), left - .2, "Hungrier by time");
        SoulCore.setPathway(player, "Moon");
        tick(player, stack, 240);
        near(h, HungerDrain.reserve(player), left - .3, "Half of it with resonance");
        h.succeed();
    }

    /** Who counts as one and for what. How much it helps: spirit_forge_station_paragon_help. */
    private static void craftsman(GameTestHelper h) {
        ServerPlayer player = player(h, "forge-craftsman", "Paragon");
        for (int own = 9; own >= 0; own--) {
            SoulCore.setSequence(player, own);
            check(h, Craftsman.isParagon(player) && Craftsman.help(player, own) == SmithHelp.EVEN && Craftsman.help(player, -1) == 0, "Paragon " + own);
            for (int ingot = 9; ingot >= 0; ingot--) {
                check(h, Craftsman.protects(player, ingot) == (own <= ingot) && Craftsman.help(player, ingot) > 0, "Paragon " + own + " on " + ingot);
                check(h, Craftsman.mayTemper(player, ingot, ingot) && !Craftsman.mayTemper(player, ingot, ingot + 1), "The Characteristic must be the ingot's equal");
            }
        }
        SoulCore.setSequence(player, 6);
        near(h, Craftsman.help(player, 7), 1, "On a weaker ingot");
        near(h, Craftsman.help(player, 5), .325, "On a stronger one");
        for (int ingot : new int[]{9, 6, 5}) check(h, Craftsman.atLeast(player, ingot, Quality.CRUDE) == Quality.SOUND, "Never Crude on " + ingot);
        check(h, Craftsman.atLeast(player, 4, Quality.CRUDE) == Quality.CRUDE, "Too strong an ingot");
        SoulCore.setSequence(player, 5);
        check(h, Craftsman.atLeast(player, 4, Quality.CRUDE) == Quality.CRUDE, "One step, but a great one");
        for (Quality quality : new Quality[]{Quality.SOUND, Quality.FINE, Quality.MASTERWORK})
            check(h, Craftsman.atLeast(player, 9, quality) == quality, quality + " stays");

        SoulCore.setPathway(player, "Hermit");
        noCraftsman(h, player, "Hermit");
        SoulCore.setPathway(player, "none");
        noCraftsman(h, player, "Nobody");
        noCraftsman(h, null, "No player");
        h.succeed();
    }

    private static void noCraftsman(GameTestHelper h, ServerPlayer player, String who) {
        check(h, !Craftsman.isParagon(player) && Craftsman.help(player, 9) == 0 && !Craftsman.protects(player, 9) && !Craftsman.mayTemper(player, 9, 9)
                && Craftsman.atLeast(player, 9, Quality.CRUDE) == Quality.CRUDE, who + " is no craftsman");
    }
}
