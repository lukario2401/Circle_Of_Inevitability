package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.GiantForm;
import net.lukario.circleofinevitability.status.Taunt;
import net.lukario.circleofinevitability.status.Tempo;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor.BlackEmperorGameTests.*;

/** Key 6, what one has from Sequence 4, and the loopholes in the world's law. Run: ./gradlew runGameTestServer -PonlyTests=black_emperor_pathway_earl_* */
public final class BlackEmperorEarlGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("black_emperor_pathway_earl_strata", () -> BlackEmperorEarlGameTests::strata);
        FUNCTIONS.register("black_emperor_pathway_earl_exploit", () -> BlackEmperorEarlGameTests::exploit);
        FUNCTIONS.register("black_emperor_pathway_earl_exploit_states", () -> BlackEmperorEarlGameTests::exploitStates);
        FUNCTIONS.register("black_emperor_pathway_earl_exploit_all", () -> BlackEmperorEarlGameTests::exploitAll);
        FUNCTIONS.register("black_emperor_pathway_earl_magnify", () -> BlackEmperorEarlGameTests::magnify);
        FUNCTIONS.register("black_emperor_pathway_earl_magnify_air", () -> BlackEmperorEarlGameTests::magnifyAir);
        FUNCTIONS.register("black_emperor_pathway_earl_bestow", () -> BlackEmperorEarlGameTests::bestow);
        FUNCTIONS.register("black_emperor_pathway_earl_money", () -> BlackEmperorEarlGameTests::money);
        FUNCTIONS.register("black_emperor_pathway_earl_laws", () -> BlackEmperorEarlGameTests::laws);
        FUNCTIONS.register("black_emperor_pathway_earl_toll", () -> BlackEmperorEarlGameTests::toll);
        FUNCTIONS.register("black_emperor_pathway_earl_all_laws", () -> BlackEmperorEarlGameTests::allLaws);
        FUNCTIONS.register("black_emperor_pathway_earl_form", () -> BlackEmperorEarlGameTests::form);
        FUNCTIONS.register("black_emperor_pathway_earl_mage_form", () -> BlackEmperorEarlGameTests::mageForm);
        FUNCTIONS.register("black_emperor_pathway_earl_seat", () -> BlackEmperorEarlGameTests::seat);
        FUNCTIONS.register("black_emperor_pathway_earl_stature", () -> BlackEmperorEarlGameTests::stature);
        FUNCTIONS.register("black_emperor_pathway_earl_not_quite", () -> BlackEmperorEarlGameTests::notQuite);
        FUNCTIONS.register("black_emperor_pathway_earl_pocket", () -> BlackEmperorEarlGameTests::pocket);
        FUNCTIONS.register("black_emperor_pathway_earl_prayer", () -> BlackEmperorEarlGameTests::prayer);
        FUNCTIONS.register("black_emperor_pathway_earl_anvil", () -> BlackEmperorEarlGameTests::anvil);
        FUNCTIONS.register("black_emperor_pathway_earl_world", () -> BlackEmperorEarlGameTests::world);
        FUNCTIONS.register("black_emperor_pathway_earl_trader", () -> BlackEmperorEarlGameTests::trader);
    }

    private BlackEmperorEarlGameTests() {}

    /** It has been struck, and its hesitation is over: now it strikes, whatever you weigh. */
    private static void bold(GameTestHelper h, LivingEntity who, ServerPlayer p) {
        BlackEmperorGameTests.bold(h, who, p);
        BlackEmperorPassives.struck(p, who);
    }

    /** The test stands in a box of barriers: this opens it. */
    private static void open(GameTestHelper h) {
        for (int x = -1; x <= 3; x++) for (int y = 0; y <= 6; y++) for (int z = -1; z <= 3; z++)
            if (h.getBlockState(new net.minecraft.core.BlockPos(x, y, z)).is(Blocks.BARRIER)) h.setBlock(new net.minecraft.core.BlockPos(x, y, z), Blocks.AIR);
    }

    private static ServerPlayer other(GameTestHelper h, int sequence) {
        ServerPlayer them = someone(h, .5, 1.5);
        SoulCore.setPathway(them, "Sun");
        SoulCore.setSequence(them, sequence);
        SoulCore.setSpirituality(them, 100000);
        return them;
    }

    // ---------- without doing anything ----------

    private static void strata(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        ServerPlayer them = other(h, 6);
        near(h, Strata.reaches(p, them), 0, "Sequence 5 and weaker does not reach you");
        SoulCore.setSequence(them, 4);
        near(h, Strata.reaches(p, them), 1, "an equal does");
        SoulCore.setSequence(p, 3);
        near(h, Strata.reaches(p, them), .6, "one Sequence weaker, 60%");
        DisorderMeter.set(p, 10);
        near(h, Strata.reaches(p, them), .48, "2% less for each point of yours");
        SoulCore.setSequence(p, 2);
        DisorderMeter.clear(p);
        near(h, Strata.reaches(p, them), .25, "two weaker, a quarter");
        h.succeed();
    }

    private static void notQuite(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        Mob zombie = mob(h, EntityTypes.HUSK, 1.5, 2.4);
        bold(h, zombie, p);
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        p.hurtServer(h.getLevel(), h.getLevel().damageSources().mobAttack(zombie), 5000);
        h.assertTrue(p.isAlive(), "not quite fatal");
        near(h, p.getHealth(), p.getMaxHealth() / 10, "a tenth is left");
        h.assertTrue(p.getOffhandItem().is(Items.TOTEM_OF_UNDYING), "before a Totem is spent");
        h.assertTrue(Demigod.wasNearlyFatal(p), "not twice in a minute");
        net.lukario.circleofinevitability.combat.DeathSaves.endGrace(p);
        h.runAfterDelay(2, () -> {
            p.invulnerableTime = 0;
            p.hurtServer(h.getLevel(), h.getLevel().damageSources().mobAttack(zombie), 5000);
            h.assertTrue(p.isAlive() && p.getOffhandItem().isEmpty(), "the second time it is the Totem");
            h.succeed();
        });
    }

    private static void pocket(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        Mob zombie = mob(h, EntityTypes.HUSK, 1.5, 2.4);
        bold(h, zombie, p);
        p.getInventory().setItem(20, new ItemStack(Items.TOTEM_OF_UNDYING));
        p.hurtServer(h.getLevel(), h.getLevel().damageSources().mobAttack(zombie), 5000);
        h.assertTrue(p.isAlive() && p.getInventory().getItem(20).is(Items.TOTEM_OF_UNDYING), "first the blow is not quite fatal");
        net.lukario.circleofinevitability.combat.DeathSaves.endGrace(p);
        h.runAfterDelay(2, () -> {
            p.invulnerableTime = 0;
            p.hurtServer(h.getLevel(), h.getLevel().damageSources().mobAttack(zombie), 5000);
            h.assertTrue(p.isAlive() && p.getInventory().getItem(20).isEmpty(), "then any pocket will do");
            h.succeed();
        });
    }

    private static void prayer(GameTestHelper h) {
        ServerPlayer p = player(h, 3), them = other(h, 7);
        them.setHealth(10);
        them.addEffect(new MobEffectInstance(MobEffects.POISON, 400));
        them.giveExperienceLevels(8);
        h.assertTrue(Demigod.answers(p, them), "answered");
        h.assertTrue(them.experienceLevel == 3 && p.experienceLevel == 5, "five levels");
        h.assertTrue(!them.hasEffect(MobEffects.POISON) && them.getHealth() == them.getMaxHealth(), "whole again");
        them.invulnerableTime = 0;
        them.hurtServer(h.getLevel(), h.getLevel().damageSources().magic(), 9000);
        h.assertTrue(them.isAlive(), "and one death is not quite fatal");
        h.succeed();
    }

    // ---------- Exploit ----------

    private static void exploit(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.4);
        looksAt(p, husk);
        h.assertTrue(Exploits.now(p, husk, "give_disorder", sl) && DisorderMeter.of(husk) == 5, "5 at once: " + DisorderMeter.of(husk));
        h.assertTrue(!Exploits.now(p, husk, "give_disorder", sl), "not twice in 20 seconds");
        h.assertTrue(Exploits.now(p, husk, "disorder", sl) && Exploits.counts(p) == 5, "its meter counts for you: " + Exploits.counts(p));
        Loopholes.open(husk, p);
        h.assertTrue(Exploits.now(p, husk, "loopholes", sl) && Loopholes.count(husk) == Loopholes.MOST, "all three open");
        struck(p, husk);
        h.assertTrue(Loopholes.count(husk) == Loopholes.MOST, "and none is used up");
        whole(husk);
        EntropyMeter.add(p, husk, 40);
        h.assertTrue(Exploits.now(p, husk, "entropy", sl), "it collapses");
        h.assertTrue(husk.getHealth() < 70 && EntropyMeter.of(husk) == 0, "1 damage for each point: " + husk.getHealth());
        h.assertTrue(Exploits.now(p, husk, "give_distortion", sl), "waiting");
        bold(h, husk, p);
        husk.setTarget(p);
        husk.doHurtTarget(sl, p);
        near(h, p.getHealth(), 100, "the next thing it does is distorted");
        h.assertTrue(Exploits.exploit(p, sl) == DONE, "the key alone finds something");
        h.succeed();
    }

    private static void whole(Mob one) { net.lukario.circleofinevitability.combat.TestKit.health(one, 100, 100); }

    private static void exploitStates(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.ZOMBIE, 1.5, 2.4);
        husk.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100));
        h.assertTrue(Exploits.now(p, husk, "sick", sl), "sick");
        h.assertTrue(husk.getEffect(MobEffects.WEAKNESS).getDuration() >= 290, "three times as long: " + husk.getEffect(MobEffects.WEAKNESS).getDuration());
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100));
        h.assertTrue(Exploits.now(p, p, "sick", sl) && !p.hasEffect(MobEffects.WEAKNESS), "over, on yourself");
        Root.apply(husk, 40, RootRestriction.MOVE);
        h.assertTrue(Exploits.now(p, husk, "held", sl), "held");
        Mob pig = mob(h, EntityTypes.HUSK, .5, 2.4);
        h.assertTrue(pig.startRiding(husk, true, false), "a rider");
        h.assertTrue(Exploits.now(p, pig, "riding", sl) && !pig.isPassenger() && Root.isRooted(pig), "thrown off");
        husk.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        h.assertTrue(Exploits.now(p, husk, "gear", sl) && husk.getMainHandItem().isEmpty(), "the weapon drops");
        h.runAfterDelay(60, () -> {
            h.assertTrue(Root.isRooted(husk), "still held after three times 40 ticks have not run out");
            h.succeed();
        });
    }

    /** Whatever is there at all: every exploit runs on you, a friend and an enemy, a creature and a player, without failing. */
    private static void exploitAll(GameTestHelper h) {
        ServerPlayer p = player(h, 3), them = other(h, 5);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.4);
        for (LivingEntity one : new LivingEntity[]{p, them, husk}) for (Exploits.Exploit what : Exploits.all()) for (Exploits.Side side : Exploits.Side.values()) what.force(one, p, sl, side);
        h.runAfterDelay(30, h::succeed);
    }

    // ---------- Magnify ----------

    private static void magnify(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.4), other = mob(h, EntityTypes.HUSK, .5, 2.4);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        h.assertTrue(Magnify.magnify(p, sl) == DONE && Magnify.isReady(p), "ready");
        strikes(p, husk);
        near(h, husk.getHealth(), 70, "three times the damage");
        h.assertTrue(!Magnify.isReady(p), "once");
        h.runAfterDelay(105, () -> {
            h.assertTrue(Magnify.magnify(p, sl) == DONE, "again");
            float before = other.getHealth();
            strikes(p, other);
            near(h, before - other.getHealth(), 10, "never the same deed twice in a row");
            h.assertTrue(Magnify.isReady(p), "it is still there for another deed");
            Magnify.jumps(p, sl);
            h.assertTrue(!Magnify.isReady(p), "such as a jump");
            h.succeed();
        });
    }

    private static void magnifyAir(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        ServerLevel sl = h.getLevel();
        open(h);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 8);
        husk.setNoGravity(true);
        var there = husk.chunkPosition();
        boolean forced = sl.setChunkForced(there.x(), there.z(), true);           // it may stand in a chunk that is asleep
        h.addCleanup(ok -> { if (forced) sl.setChunkForced(there.x(), there.z(), false); });
        h.runAfterDelay(20, () -> {
            looksAt(p, husk);
            h.assertTrue(Magnify.magnify(p, sl) == DONE, "ready");
            net.lukario.circleofinevitability.combat.AirSwings.swung(p);
            h.assertTrue(!Magnify.isReady(p), "a grab at the air");
        });
        h.runAfterDelay(40, () -> h.assertTrue(husk.distanceTo(p) < 4, "it flies into your hand: " + husk.distanceTo(p)));
        h.runAfterDelay(85, () -> {
            Magnify.forget(p);
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
            looksAt(p, husk);
            Magnify.magnify(p, sl);
            net.lukario.circleofinevitability.combat.AirSwings.swung(p);
        });
        h.runAfterDelay(98, () -> {
            h.assertTrue(husk.distanceTo(p) > 5, "and a hurricane throws it: " + husk.distanceTo(p));
            h.succeed();
        });
    }

    // ---------- Bestow ----------

    private static void bestow(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        ServerLevel sl = h.getLevel();
        Mob one = mob(h, EntityTypes.HUSK, 1.5, 1.9), two = mob(h, EntityTypes.HUSK, .5, 2.4), three = mob(h, EntityTypes.HUSK, 2.4, 2.4);
        bold(h, one, p);
        Moods.begin(p, one, Moods.IMPATIENCE, sl);
        one.doHurtTarget(sl, p);
        h.assertTrue(p.getHealth() < 100, "the first blow lands");
        float left = p.getHealth();
        p.invulnerableTime = 0;
        one.doHurtTarget(sl, p);
        near(h, p.getHealth(), left, "every second one misses");
        Moods.begin(p, two, Moods.DESPAIR, sl);
        h.assertTrue(Root.has(two, RootRestriction.ATTACK) && two.isPassenger(), "what for?");
        struck(p, two);
        h.assertTrue(Moods.is(two, Moods.DESPAIR), "10 is not more than 10");
        two.invulnerableTime = 0;
        Misfires.quietly(() -> net.lukario.circleofinevitability.combat.Spells.strike(p, two, 11));
        h.assertTrue(!Moods.is(two, Moods.DESPAIR) && !Root.has(two, RootRestriction.ATTACK) && !two.isPassenger(), "a hard blow wakes it");
        Moods.begin(p, three, Moods.SLOTH, sl);
        near(h, Tempo.of(three), .5, "half as fast");
        h.runAfterDelay(Moods.LASTS + 5, () -> {
            near(h, Tempo.of(three), 1, "for 10 seconds");
            h.succeed();
        });
    }

    private static void money(GameTestHelper h) {
        ServerPlayer p = player(h, 4), rich = other(h, 7);
        ServerLevel sl = h.getLevel();
        Mob one = mob(h, EntityTypes.HUSK, 1.5, 2.4);
        rich.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_BLOCK));
        Moods.begin(p, one, Moods.MONEY, sl);
        h.runAfterDelay(25, () -> {
            h.assertTrue(Taunt.isTaunted(one), "it goes for whoever carries more");
            Moods.forget(one);
            Taunt.remove(one);
            Mob two = mob(h, EntityTypes.HUSK, 1.5, 1.5);
            ItemEntity thing = new ItemEntity(sl, two.getX(), two.getY(), two.getZ(), new ItemStack(Items.EMERALD_BLOCK));
            sl.addFreshEntity(thing);
            Moods.begin(p, two, Moods.MONEY, sl);
            h.runAfterDelay(25, () -> {
                h.assertTrue(two.getMainHandItem().is(Items.EMERALD_BLOCK), "and takes what lies there");
                h.succeed();
            });
        });
    }

    // ---------- Demarcate ----------

    private static void laws(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        ServerLevel sl = h.getLevel();
        Mob one = mob(h, EntityTypes.HUSK, 1.5, 1.9), strongest = mob(h, EntityTypes.HUSK, .5, 2.4);
        net.lukario.circleofinevitability.combat.TestKit.health(strongest, 300, 300);
        h.assertTrue(OldLaws.most(p) == 3, "three laws from Sequence 3");
        OldLaws.choose(p, List.of(OldLaws.FIRST, OldLaws.STRONG, OldLaws.ELEMENTS));
        h.assertTrue(OldLaws.demarcate(p, sl) == DONE && Zone.isOpen(p, OldLaws.BORDER), "a border");
        near(h, struck(p, one), 10, "a blow nobody drew twice is not doubled while something else goes wrong");
        near(h, strikes(p, one), 20, "your first blow does double");
        near(h, strikes(p, one), 10, "once");
        bold(h, one, p);
        one.doHurtTarget(sl, p);
        near(h, p.getHealth(), 100, "their first one does nothing");
        p.hurtServer(sl, sl.damageSources().lava(), 4);
        near(h, p.getHealth(), 100, "fire does not burn you");
        p.invulnerableTime = 0;
        p.hurtServer(sl, sl.damageSources().mobAttack(one), 20);
        float took = 100 - p.getHealth();
        h.runAfterDelay(3, () -> {
            h.assertTrue(took > 0 && strongest.getHealth() < 300, "the strongest takes half: " + took + ", " + strongest.getHealth());
            h.succeed();
        });
    }

    /** What a plain blow of 10 takes, with a stick, because a bare fist is a cannonball. */
    private static float strikes(LivingEntity by, LivingEntity who) {
        if (by.getMainHandItem().isEmpty()) by.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        float before = who.getHealth();
        Misfires.hit(by, who, 10);
        return before - who.getHealth();
    }

    private static void toll(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        ServerLevel sl = h.getLevel();
        Mob one = mob(h, EntityTypes.HUSK, 1.5, 1.9);
        one.setNoGravity(true);
        OldLaws.choose(p, List.of(OldLaws.FREE));
        OldLaws.demarcate(p, sl);
        h.runAfterDelay(15, () -> one.teleportTo(one.getX(), one.getY(), one.getZ() + OldLaws.RADIUS + 6));
        h.runAfterDelay(30, () -> {
            near(h, one.getHealth(), 75, "a quarter of its health");
            one.teleportTo(p.getX(), p.getY(), p.getZ() + 1);
        });
        h.runAfterDelay(45, () -> Zone.close(p, OldLaws.BORDER));
        h.runAfterDelay(50, () -> {
            near(h, one.getHealth(), 75, "no toll when the border goes");
            h.succeed();
        });
    }

    private static void allLaws(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        ServerLevel sl = h.getLevel();
        Mob one = mob(h, EntityTypes.HUSK, 1.5, 2.2);
        Mob flies = mob(h, EntityTypes.VEX, 1.5, 2.2);
        flies.setPos(flies.getX(), flies.getY() + 5, flies.getZ());
        flies.setNoGravity(true);
        h.assertTrue(OldLaws.most(p) == 9, "all nine at 0");
        OldLaws.choose(p, List.of(OldLaws.DOWN, OldLaws.FIRST, OldLaws.AIM, OldLaws.SHIELD, OldLaws.STRONG, OldLaws.ELEMENTS, OldLaws.FINDERS, OldLaws.REST, OldLaws.FREE));
        h.assertTrue(OldLaws.demarcate(p, sl) == DONE, "all at once");
        ItemEntity thing = new ItemEntity(sl, p.getX(), p.getY(), p.getZ() + 2.5, new ItemStack(Items.DIAMOND));
        sl.addFreshEntity(thing);
        one.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        for (int k = 0; k < 5; k++) strikes(p, one);
        h.assertTrue(one.getMainHandItem().isEmpty(), "every fifth blow, and it drops its weapon");
        p.setHealth(50);
        float hurt = one.getHealth();
        h.runAfterDelay(40, () -> {
            h.assertTrue(p.getHealth() > 50, "rest heals: " + p.getHealth());
            h.assertTrue(thing.isRemoved() || thing.distanceTo(p) < 1.8, "finders keepers: " + thing.distanceTo(p));
            h.assertTrue(!flies.isAlive() || flies.getDeltaMovement().y < 0 || flies.getY() < p.getY() + 4, "nothing flies");
            h.assertTrue(one.getHealth() >= hurt, "nothing else hurt it");
            h.succeed();
        });
        h.runAfterDelay(206, () -> {});
    }

    // ---------- Mythical Form, Have a Seat, Stature ----------

    private static void form(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.4);
        h.assertTrue(Forms.mythicalForm(p, sl) == DONE && Forms.wears(p), "the form");
        near(h, p.getAttributeValue(Attributes.SCALE), 3 / 1.8, "3 blocks tall");
        h.assertTrue(p.getAttribute(Attributes.STEP_HEIGHT).hasModifier(Forms.FACE), "your face is still yours");
        float before = p.getHealth();
        Misfires.quietly(() -> p.hurtServer(sl, sl.damageSources().magic(), 10));
        near(h, before - p.getHealth(), 6, "40% less");
        strikes(p, husk);
        near(h, husk.getHealth(), 90, "one blow");
        h.runAfterDelay(6, () -> {
            near(h, husk.getHealth(), 80, "strikes twice");
            h.assertTrue(Rank.stature(p, sl) == AbilityWheel.Result.REFUSED, "tall enough");
            h.assertTrue(Forms.mythicalForm(p, sl) == AbilityWheel.Result.FREE && !Forms.wears(p) && !GiantForm.isGiant(p), "again ends it");
            h.assertTrue(!p.getAttribute(Attributes.STEP_HEIGHT).hasModifier(Forms.FACE), "all of it");
            h.succeed();
        });
    }

    private static void mageForm(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.4);
        p.setYRot(0);
        open(h);
        h.assertTrue(Forms.mythicalForm(p, sl) == DONE, "the form");
        near(h, p.getAttributeValue(Attributes.SCALE), 5 / 1.8, "5 blocks tall");
        strikes(p, husk);
        h.assertTrue(Forms.holder(husk) == p && Root.isRooted(husk), "held");
        h.runAfterDelay(10, () -> h.assertTrue(husk.getY() > p.getY() + .8, "in a lower hand: " + (husk.getY() - p.getY())));
        h.runAfterDelay(Forms.HOLDS + 5, () -> {
            h.assertTrue(Forms.holder(husk) == null && !Root.isRooted(husk), "for 4 seconds");
            h.succeed();
        });
    }

    private static void seat(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.4), pillager = mob(h, EntityTypes.PILLAGER, .5, 2.4);
        for (Mob one : List.of(husk, pillager)) net.lukario.circleofinevitability.combat.TestKit.health(one, 150, 150);
        int weight = Standing.weight(p, pillager);
        h.assertTrue(weight > 0, "you have weight: " + weight);
        h.assertTrue(Rank.haveASeat(p, sl) == DONE && Root.isRooted(pillager) && Root.isRooted(husk), "seated");
        h.assertTrue(pillager.isPassenger(), "on a chair");
        near(h, 150 - pillager.getHealth(), 15 * weight, "15 for each point");
        near(h, 150 - husk.getHealth(), 30 * weight, "the undead take double");
        h.runAfterDelay(Rank.SITS + 3, () -> {
            h.assertTrue(!Root.isRooted(pillager) && !pillager.isPassenger(), "for 3 seconds");
            h.succeed();
        });
    }

    private static void stature(GameTestHelper h) {
        ServerPlayer p = player(h, 3), them = other(h, 3);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.4);
        int weight = Standing.weight(p, them);
        h.assertTrue(Rank.stature(p, sl) == DONE && Standing.weight(p, them) == weight + 1, "your weight is 1 higher");
        near(h, p.getAttributeValue(Attributes.SCALE), 2.5, "your size");
        near(h, strikes(p, husk), 14, "40% harder");
        GiantForm.end(p);
        h.assertTrue(!Rank.isTall(p) && Standing.weight(p, them) == weight, "over");
        h.succeed();
    }

    // ---------- loopholes in the world's law ----------

    private static Holder<Enchantment> enchantment(GameTestHelper h, ResourceKey<Enchantment> key) { return h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key); }

    private static void anvil(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD), book = EnchantmentHelper.createBook(new EnchantmentInstance(enchantment(h, Enchantments.SMITE), 5));
        sword.enchant(enchantment(h, Enchantments.SHARPNESS), 5);
        sword.set(net.minecraft.core.component.DataComponents.REPAIR_COST, 200);
        AnvilMenu menu = new AnvilMenu(1, p.getInventory());
        menu.getSlot(0).set(sword);
        menu.getSlot(1).set(book);
        menu.createResult();
        ItemStack made = menu.getSlot(2).getItem();
        h.assertTrue(menu.getCost() == 30, "30 levels at most: " + menu.getCost());
        h.assertTrue(EnchantmentHelper.getItemEnchantmentLevel(enchantment(h, Enchantments.SMITE), made) == 5
                && EnchantmentHelper.getItemEnchantmentLevel(enchantment(h, Enchantments.SHARPNESS), made) == 5, "both on one sword");
        SoulCore.setPathway(p, "Sun");
        menu.createResult();
        h.assertTrue(menu.getSlot(2).getItem().isEmpty(), "for anybody else the law holds");
        h.succeed();
    }

    private static void world(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        h.assertTrue(p.hasCorrectToolForDrops(Blocks.IRON_ORE.defaultBlockState()) && !p.hasCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()), "a fist of iron");
        p.setOnGround(true);
        h.assertTrue(p.getDestroySpeed(Blocks.STONE.defaultBlockState()) >= 6, "and as fast");
        SoulCore.setSequence(p, 5);
        h.assertTrue(p.hasCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()), "of diamond from 5");
        WorldLaw.RIGHT_TOOL.on = false;
        h.assertTrue(!p.hasCorrectToolForDrops(Blocks.IRON_ORE.defaultBlockState()), "each has its switch");
        WorldLaw.RIGHT_TOOL.on = true;
        SoulCore.setSequence(p, 4);
        p.causeFallDamage(60, 1, h.getLevel().damageSources().fall());
        near(h, p.getHealth(), 100, "a fall ends one step early");
        SoulCore.setSequence(p, 2);
        h.assertTrue(WorldLoopholes.keeps(p) && WorldLoopholes.kept(p), "death takes nothing");
        SoulCore.setSequence(p, 1);
        p.hurtServer(h.getLevel(), h.getLevel().damageSources().onFire(), 5);
        p.hurtServer(h.getLevel(), h.getLevel().damageSources().starve(), 5);
        near(h, p.getHealth(), 100, "fire and hunger never meant you");
        h.succeed();
    }

    private static void trader(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        var trader = (net.minecraft.world.entity.npc.villager.Villager) h.spawnWithNoFreeWill(EntityTypes.VILLAGER, new Vec3(1.5, 1, 2.2));
        var offer = new net.minecraft.world.item.trading.MerchantOffer(new net.minecraft.world.item.trading.ItemCost(Items.EMERALD, 5), new ItemStack(Items.BREAD), 4, 1, .05f);
        trader.getOffers().clear();
        trader.getOffers().add(offer);
        offer.setToOutOfStock();
        h.assertTrue(WorldLoopholes.reopen(p, trader) && !offer.isOutOfStock(), "always one more");
        h.assertTrue(offer.getCostA().getCount() == 6, "for an emerald more: " + offer.getCostA().getCount());
        offer.increaseUses();
        h.assertTrue(WorldLoopholes.reopen(p, trader) && offer.getCostA().getCount() == 7, "and another: " + offer.getCostA().getCount());
        trader.discard();
        h.succeed();
    }
}
