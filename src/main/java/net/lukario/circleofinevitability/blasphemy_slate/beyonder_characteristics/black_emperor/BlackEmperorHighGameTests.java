package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.combat.LateImage;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.combat.Works;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.GiantForm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor.BlackEmperorGameTests.*;

/**
 * Key 7, the mausoleums, the higher forms and the Beyonder mobs. What reaches over many blocks has an environment of its own
 * (test_environment), so that it does not reach into other tests. Run: ./gradlew runGameTestServer -PonlyTests=black_emperor_pathway_high_*
 */
public final class BlackEmperorHighGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("black_emperor_pathway_high_fall_apart", () -> BlackEmperorHighGameTests::fallApart);
        FUNCTIONS.register("black_emperor_pathway_high_works", () -> BlackEmperorHighGameTests::works);
        FUNCTIONS.register("black_emperor_pathway_high_twist_rule", () -> BlackEmperorHighGameTests::twistRule);
        FUNCTIONS.register("black_emperor_pathway_high_define", () -> BlackEmperorHighGameTests::define);
        FUNCTIONS.register("black_emperor_pathway_high_me", () -> BlackEmperorHighGameTests::thatOneIsMe);
        FUNCTIONS.register("black_emperor_pathway_high_bonds", () -> BlackEmperorHighGameTests::bonds);
        FUNCTIONS.register("black_emperor_pathway_high_life", () -> BlackEmperorHighGameTests::life);
        FUNCTIONS.register("black_emperor_pathway_high_world", () -> BlackEmperorHighGameTests::world);
        FUNCTIONS.register("black_emperor_pathway_high_one_rule", () -> BlackEmperorHighGameTests::oneRule);
        FUNCTIONS.register("black_emperor_pathway_high_all_order", () -> BlackEmperorHighGameTests::allOrder);
        FUNCTIONS.register("black_emperor_pathway_high_order_hell", () -> BlackEmperorHighGameTests::orderHell);
        FUNCTIONS.register("black_emperor_pathway_high_mausoleum", () -> BlackEmperorHighGameTests::mausoleum);
        FUNCTIONS.register("black_emperor_pathway_high_rises", () -> BlackEmperorHighGameTests::rises);
        FUNCTIONS.register("black_emperor_pathway_high_duke_form", () -> BlackEmperorHighGameTests::dukeForm);
        FUNCTIONS.register("black_emperor_pathway_high_shadow", () -> BlackEmperorHighGameTests::shadow);
        FUNCTIONS.register("black_emperor_pathway_high_passives", () -> BlackEmperorHighGameTests::passives);
        FUNCTIONS.register("black_emperor_pathway_high_guide", () -> BlackEmperorHighGameTests::guide);
        FUNCTIONS.register("black_emperor_pathway_high_crown", () -> BlackEmperorHighGameTests::crown);
        FUNCTIONS.register("black_emperor_pathway_high_mob_after_you", () -> BlackEmperorHighGameTests::mobAfterYou);
        FUNCTIONS.register("black_emperor_pathway_high_mob_trial", () -> BlackEmperorHighGameTests::mobTrial);
        FUNCTIONS.register("black_emperor_pathway_high_mob_gift", () -> BlackEmperorHighGameTests::mobGift);
        FUNCTIONS.register("black_emperor_pathway_high_mob_one_blow", () -> BlackEmperorHighGameTests::mobOneBlow);
        FUNCTIONS.register("black_emperor_pathway_high_mob_pig", () -> BlackEmperorHighGameTests::mobPig);
        FUNCTIONS.register("black_emperor_pathway_high_mob_emperor", () -> BlackEmperorHighGameTests::mobEmperor);
        FUNCTIONS.register("black_emperor_pathway_high_mob_all", () -> BlackEmperorHighGameTests::mobAll);
    }

    private BlackEmperorHighGameTests() {}

    private static float strikes(LivingEntity by, LivingEntity who, float amount) {
        if (by.getMainHandItem().isEmpty()) by.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        float before = who.getHealth();
        Misfires.hit(by, who, amount);
        return before - who.getHealth();
    }

    private static void open(GameTestHelper h) {
        for (int x = -1; x <= 3; x++) for (int y = 0; y <= 6; y++) for (int z = -1; z <= 3; z++)
            if (h.getBlockState(new BlockPos(x, y, z)).is(Blocks.BARRIER)) h.setBlock(new BlockPos(x, y, z), Blocks.AIR);
    }

    // ---------- Sequence 2 ----------

    private static void fallApart(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.4);
        looksAt(p, husk);
        h.assertTrue(Ruin.letItFallApart(p, h.getLevel()) == DONE, "somebody");
        h.runAfterDelay(65, () -> {
            h.assertTrue(DisorderMeter.of(husk) >= 3 && EntropyMeter.of(husk) >= 9, "every second: " + DisorderMeter.of(husk) + " and " + EntropyMeter.of(husk));
            h.assertTrue(Ruin.wear(husk) == 0 || EntropyMeter.of(husk) >= 25, "not yet");
            h.succeed();
        });
    }

    private static void works(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.4);
        husk.setPos(husk.getX(), husk.getY() + 40, husk.getZ());                     // out of sight, so that the field is looked at
        husk.setNoGravity(true);
        Zone.at(p.position(), 3).lasts(400).open(husk, h.getLevel(), "test_field");
        h.assertTrue(Works.all(h.getLevel(), owner -> owner == husk).size() == 1, "a work of its own");
        h.assertTrue(Ruin.letItFallApart(p, h.getLevel()) == DONE, "a field");
        h.runAfterDelay(Ruin.COMES_APART + 3, () -> {
            h.assertTrue(!Zone.isOpen(husk, "test_field"), "it is over");
            h.assertTrue(husk.getHealth() <= 100 - Ruin.WORK_FALLS + .1, "it falls on whoever made it: " + husk.getHealth());
            h.succeed();
        });
    }

    private static void twistRule(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.4);
        int[] hits = {0, 0};
        Zone.at(p.position(), 4).lasts(400).every(5).onInside((one, inside) -> hits[one == p ? 0 : one == husk ? 1 : 0]++).open(husk, h.getLevel(), "test_law");
        h.runAfterDelay(12, () -> {
            h.assertTrue(hits[0] > 0 && hits[1] == 0, "against you: " + hits[0] + " " + hits[1]);
            hits[0] = 0;
            Works.Work work = Works.all(h.getLevel(), owner -> owner == husk).getFirst();
            husk.setPos(husk.getX(), husk.getY() + 30, husk.getZ());
            husk.setNoGravity(true);
            h.assertTrue(Ruin.twistTheRule(p, h.getLevel()) == DONE, "twisted: " + work.kind());
            husk.setPos(p.getX(), p.getY(), p.getZ() + 1.5);
        });
        h.runAfterDelay(35, () -> {
            h.assertTrue(hits[0] == 0, "not against you any more: " + hits[0]);
            h.assertTrue(hits[1] > 0, "but against its maker");
            Zone.close(husk, "test_law");
            h.succeed();
        });
    }

    // ---------- Sequence 1 ----------

    private static void define(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.4), other = mob(h, EntityTypes.HUSK, .5, 1.5);
        h.assertTrue(Definitions.says(Definitions.ABOVE, p, null, null, sl, 200) && Standing.weight(p, husk) == 4, "above everybody");
        h.assertTrue(Definitions.says(Definitions.STANDINS, p, null, null, sl, 200), "stand-ins");
        Spells.strike(p, husk, 1);                                                      // they dare to strike back
        Spells.strike(p, other, 1);
        bold(h, husk, p);
        bold(h, other, p);
        p.setHealth(100);
        float both = husk.getHealth() + other.getHealth();
        for (int k = 0; k < 4 && p.getHealth() == 100; k++) strikes(husk, p, 10);
        h.runAfterDelay(3, () -> h.assertTrue(husk.getHealth() + other.getHealth() < both - 5, "it hurts somebody else: " + (both - husk.getHealth() - other.getHealth())));
        h.assertTrue(Definitions.says(Definitions.DEAD, p, null, null, sl, 200), "the third at once");
        h.assertTrue(Definitions.of(p, Definitions.ABOVE) != null, "three hold");
        Definitions.says(Definitions.LOOPHOLE, p, null, null, sl, 200);
        h.assertTrue(Definitions.of(p, Definitions.ABOVE) == null, "a fourth ends the first");
        h.runAfterDelay(4, () -> husk.setHealth(15));
        h.runAfterDelay(30, () -> {
            h.assertTrue(!husk.isAlive(), "dead is whoever can barely stand");
            h.assertTrue(Loopholes.count(other) > 0, "a loophole that is never used up");
            Definitions.endAll(p);
            h.succeed();
        });
    }

    private static void thatOneIsMe(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        ServerLevel sl = h.getLevel();
        Mob pig = mob(h, EntityTypes.PIG, 1.5, 2.4);
        looksAt(p, pig);
        Definitions.choose(p, Definitions.ME);
        h.assertTrue(Definitions.define(p, sl) == DONE, "said");
        p.hurtServer(sl, sl.damageSources().magic(), 5000);
        h.assertTrue(p.isAlive() && p.getHealth() > 0, "you are over there");
        h.assertTrue(pig.isAlive(), "and it lives");
        pig.kill(sl);
        h.runAfterDelay(3, () -> {
            h.assertTrue(Definitions.of(p, Definitions.ME) == null, "it was you");
            h.succeed();
        });
    }

    private static void bonds(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.4);
        husk.setHealth(50);
        Bonds.crosses(Bonds.HEALING, p, husk, sl);
        husk.heal(20);
        near(h, husk.getHealth(), 50, "nothing heals it");
        husk.getAttribute(Attributes.ARMOR).setBaseValue(20);
        husk.setHealth(100);
        float before = struck(p, husk);
        husk.setHealth(100);
        husk.invulnerableTime = 0;
        Loopholes.clear(husk);
        Bonds.crosses(Bonds.ARMOUR, p, husk, sl);
        float after = struck(p, husk);
        h.assertTrue(after > before + 2, "armour like a shirt: " + before + " and " + after);
        Bonds.crosses(Bonds.HUNTER, p, husk, sl);
        husk.setTarget(p);
        h.assertTrue(Bonds.cannotChoose(husk, p) && husk.getTarget() != p, "it cannot choose you");
        h.succeed();
    }

    private static void life(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.4), other = mob(h, EntityTypes.HUSK, .5, 1.5);
        husk.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        other.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        Bonds.crosses(Bonds.LIFE, p, husk, h.getLevel());
        husk.hurtServer(h.getLevel(), p.damageSources().playerAttack(p), 5000);
        other.hurtServer(h.getLevel(), p.damageSources().playerAttack(p), 5000);
        h.assertTrue(!husk.isAlive(), "no spare life");
        h.assertTrue(other.isAlive(), "the other one had one");
        h.succeed();
    }

    // ---------- Sequence 0 ----------

    private static void world(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.4);
        WorldTwists.choose(p, WorldTwists.FAITH);
        h.assertTrue(WorldTwists.distort(p, sl) == DONE && WorldTwists.over(husk, WorldTwists.FAITH) != null, "faith");
        husk.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 400, 1));
        h.assertTrue(!husk.hasEffect(MobEffects.STRENGTH) && p.hasEffect(MobEffects.STRENGTH), "blessings arrive at you");
        husk.setHealth(50);
        p.setHealth(50);
        husk.heal(10);
        h.assertTrue(husk.getHealth() == 50 && p.getHealth() > 50, "healing too: " + husk.getHealth() + " " + p.getHealth());
        WorldTwists.choose(p, WorldTwists.SIGHT);
        h.assertTrue(WorldTwists.distort(p, sl) == DONE && LateImage.isShown(p), "sight");
        h.runAfterDelay(50, () -> {
            WorldTwists.choose(p, WorldTwists.WAYS);
            h.assertTrue(WorldTwists.distort(p, sl) == DONE && !LateImage.isShown(p), "one at a time");
            WorldTwists.forget(p);
            h.succeed();
        });
    }

    private static void oneRule(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.4), other = mob(h, EntityTypes.HUSK, .5, 1.5), third = mob(h, EntityTypes.HUSK, 2.5, 1.5);
        looksAt(p, husk);
        h.assertTrue(Autocracy.oneRule(p, sl) == DONE && Autocracy.rules(p), "one rule");
        AbilityWheel.Entry entry = BlackEmperorPathway.MENTOR_KEY.entries().stream().filter(one -> one.key().equals("out_of_order")).findFirst().orElseThrow();
        h.assertTrue(BlackEmperorPathway.MENTOR_KEY.cast(p, entry) == DONE, "cast");
        for (Mob one : List.of(husk, other, third)) h.assertTrue(DisorderMeter.of(one) >= 4, "for everyone: " + DisorderMeter.of(one));
        Autocracy.forget(p);
        h.succeed();
    }

    private static void allOrder(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.4);
        Zone.at(p.position(), 3).lasts(400).open(husk, sl, "test_field");
        Zone.at(p.position(), 3).lasts(400).open(p, sl, "test_own");
        h.assertTrue(Autocracy.outOfAllOrder(p, sl) == DONE, "out of all order");
        h.assertTrue(DisorderMeter.of(husk) >= 15 && EntropyMeter.of(husk) >= 30, "the meters: " + DisorderMeter.of(husk) + " " + EntropyMeter.of(husk));
        h.runAfterDelay(5, () -> {
            h.assertTrue(!Zone.isOpen(husk, "test_field") && !Zone.isOpen(p, "test_own"), "every field ends, yours too");
            Autocracy.forget(p);
            h.succeed();
        });
    }

    private static void orderHell(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.4);
        p.setHealth(40);
        for (LawPairs.Pair pair : LawPairs.all()) h.assertTrue(BlackEmperorModels.entry("pair_" + pair.id()) != null, pair.id());
        LawPairs.opens(p, h.getLevel(), 5, 200);
        h.assertTrue(LawPairs.isOpen(p), "open");
        h.runAfterDelay(110, () -> {
            boolean spared = LawPairs.now(p).id().matches("strike|magic|look|alone|ground|wounded|stay|kneel|move") && husk.getHealth() == 100;
            h.assertTrue(!spared || LawPairs.now(p).id().equals("alone") || LawPairs.now(p).id().equals("magic"), "whatever it does it breaks one: " + LawPairs.now(p).id());
            h.assertTrue(spared || p.getHealth() > 40, "and you heal from it: " + p.getHealth());
        });
        h.runAfterDelay(210, () -> {
            h.assertTrue(!LawPairs.isOpen(p), "over");
            h.succeed();
        });
    }

    /** One that grows in the air, far over the other tests. */
    private static Mausoleums.Tomb tomb(GameTestHelper h, ServerPlayer p, int up) {
        BlockPos base = h.absolutePos(new BlockPos(1, up, 1));
        Mausoleums.Tomb tomb = Mausoleums.begins(p.getUUID(), h.getLevel(), base, false, OldLaws.FINDERS.id);
        h.addCleanup(ok -> { if (Mausoleums.find(h.getLevel().getServer(), tomb.id) != null) Mausoleums.takesDown(h.getLevel().getServer(), tomb); });
        return tomb;
    }

    private static void mausoleum(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        ServerLevel sl = h.getLevel();
        Mausoleums.Tomb tomb = tomb(h, p, 60);
        sl.setBlock(tomb.base.offset(2, 0, 2), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
        tomb.grown = Mausoleums.GROWS / 2;
        h.runAfterDelay(80, () -> {
            h.assertTrue(!tomb.stands && tomb.before.size() > tomb.plan().size() / 3, "half of it: " + tomb.before.size() + " of " + tomb.plan().size());
            tomb.grown = Mausoleums.GROWS;
        });
        h.runAfterDelay(200, () -> {
            h.assertTrue(tomb.stands && tomb.isReady(sl.getServer()), "it stands");
            h.assertTrue(sl.getBlockState(tomb.base.above()).is(Blocks.CHISELED_POLISHED_BLACKSTONE), "with a sarcophagus");
            h.assertTrue(Resurrection.ready(p).size() == 1, "and he would rise from it");
            Mausoleums.takesDown(sl.getServer(), tomb);
            h.assertTrue(sl.getBlockState(tomb.base.offset(2, 0, 2)).is(Blocks.GOLD_BLOCK), "the ground is as it was");
            int left = 0;
            for (BlockPos pos : BlockPos.betweenClosed(tomb.base.offset(-10, -2, -10), tomb.base.offset(10, 14, 20))) if (!sl.getBlockState(pos).isAir()) left++;
            h.assertTrue(left == 1, "nothing of it is left: " + left);
            sl.setBlock(tomb.base.offset(2, 0, 2), Blocks.AIR.defaultBlockState(), 2);
            h.succeed();
        });
    }

    private static void rises(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        ServerLevel sl = h.getLevel();
        Mausoleums.Tomb tomb = tomb(h, p, 60);
        tomb.grown = Mausoleums.GROWS;
        h.runAfterDelay(10, () -> Demigod.saves(p, p.damageSources().magic(), sl));           // Not Quite Fatal is spent
        h.runAfterDelay(100, () -> {
            h.assertTrue(tomb.stands, "it stands");
            p.setHealth(20);
            p.invulnerableTime = 0;
            p.hurtServer(sl, sl.damageSources().magic(), 5000);
            h.assertTrue(net.lukario.circleofinevitability.status.Lingering.isLingering(p), "he falls to shadow");
        });
        h.runAfterDelay(100 + Resurrection.GONE + 2, () -> net.lukario.circleofinevitability.status.Lingering.tick(p));   // test players do not tick
        h.runAfterDelay(100 + Resurrection.GONE + 30, () -> {
            h.assertTrue(p.isAlive() && !net.lukario.circleofinevitability.status.Lingering.isLingering(p), "he rises: " + p.isAlive() + " " + p.getHealth() + " " + net.lukario.circleofinevitability.status.Lingering.ticksLeft(p) + " " + p.tickCount);
            h.assertTrue(p.position().distanceTo(tomb.center()) < 8, "from his mausoleum: " + p.position().distanceTo(tomb.center()));
            h.assertTrue(p.getHealth() > p.getMaxHealth() * .4, "in good health: " + p.getHealth());
            h.assertTrue(!tomb.isReady(sl.getServer()) && Resurrection.ready(p).isEmpty(), "that one is spent");
            Mausoleums.dug(sl, tomb.base.above(), null);
            h.assertTrue(Mausoleums.find(sl.getServer(), tomb.id) == null, "a broken sarcophagus is the end of it");
            // take away what is left of the walls
            for (int k = tomb.before.size() - 1; k >= 0; k--) sl.setBlock(tomb.base.offset(tomb.plan().get(k).at()), tomb.before.get(k), 2);
            h.succeed();
        });
    }

    // ---------- the forms ----------

    private static void dukeForm(GameTestHelper h) {
        open(h);
        ServerPlayer p = player(h, 2);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.8), far = mob(h, EntityTypes.HUSK, 2.8, 2.8);
        p.setYRot(0);
        Forms.choose(p, Forms.Stance.TYRANT, false);
        h.assertTrue(Forms.mythicalForm(p, sl) == DONE && Forms.stanceOf(p) == Forms.Stance.TYRANT, "the baboon");
        near(h, p.getAttributeValue(Attributes.SCALE), 5, "9 blocks tall");
        h.assertTrue(Forms.mythicalForm(p, sl) != AbilityWheel.Result.REFUSED && Forms.stanceOf(p) == Forms.Stance.THRONE, "again: the next stance");
        Forms.choose(p, Forms.Stance.TYRANT, false);
        strikes(p, husk, 1);
        husk.setHealth(100);
        h.runAfterDelay(90, () -> {
            h.assertTrue(husk.getHealth() < 100 || far.getHealth() < 100, "the fists strike by themselves: " + husk.getHealth() + " " + far.getHealth());
            p.setShiftKeyDown(true);
            Forms.mythicalForm(p, sl);
            h.assertTrue(!Forms.wears(p) && !GiantForm.isGiant(p), "sneaking ends it");
            h.succeed();
        });
    }

    private static void shadow(GameTestHelper h) {
        open(h);
        ServerPlayer p = player(h, 0);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.4);
        Forms.choose(p, Forms.Stance.TYRANT, true);
        h.assertTrue(Forms.mythicalForm(p, sl) == DONE && Forms.isShadow(p), "the Shadow of Order");
        strikes(p, husk, 1);
        float before = p.getHealth();
        for (int k = 0; k < 4; k++) strikes(husk, p, 8);
        near(h, p.getHealth(), before, "no plain blow hurts it");
        p.setShiftKeyDown(true);
        Forms.mythicalForm(p, sl);
        h.assertTrue(!Forms.wears(p), "over");
        Forms.choose(p, Forms.Stance.TYRANT, false);
        h.succeed();
    }

    private static void passives(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.4);
        strikes(p, husk, 1);
        for (int second = 0; second < 6; second++) BlackEmperorPassives.entropy(p, h.getLevel());
        h.runAfterDelay(1, () -> {
            h.assertTrue(EntropyMeter.of(husk) >= 2 && DisorderMeter.of(husk) >= 1, "whoever fights you falls apart: " + EntropyMeter.of(husk) + " " + DisorderMeter.of(husk));
            h.succeed();
        });
    }

    // ---------- the guide, the crown ----------

    private static void guide(GameTestHelper h) {
        AbilityGuide guide = AbilityGuide.PATHWAYS.get(BlackEmperorPathway.PATHWAY).get();
        h.assertTrue(guide.cards().size() > 100, "cards: " + guide.cards().size());
        for (AbilityGuide.Card card : guide.cards()) {
            h.assertTrue(!card.summary().isBlank(), "no words: " + card.name());
            h.assertTrue(BlackEmperorGuide.class.getResource("/assets/circle_of_inevitability/textures/gui/" + card.icon() + ".png") != null, "no picture: " + card.icon());
        }
        h.succeed();
    }

    /** Somebody of no Pathway with the crown on: what the powers leave behind goes on working for them. */
    private static void crown(GameTestHelper h) {
        ServerPlayer p = someone(h, 1.5, .5);
        ServerLevel sl = h.getLevel();
        h.assertTrue(!Lent.to(p) && !Lent.rules(p, 0), "nobody");
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(net.lukario.circleofinevitability.item.ModItems.BLACK_EMPEROR.get()));
        h.assertTrue(Lent.to(p) && Lent.rules(p, 0) && Lent.sequenceOf(p) == 0, "with the crown");
        h.assertTrue(Lent.lasts(p, 100) == 200 && Definitions.most(p) == 3 && OldLaws.most(p) == 9, "as the Emperor");
        h.assertTrue(Lent.pays(p, 1000000), "and pays nothing");
        Mausoleums.Tomb tomb = tomb(h, p, 60);
        tomb.grown = Mausoleums.GROWS;
        h.runAfterDelay(100, () -> {
            h.assertTrue(tomb.stands && Lent.wouldRise(p), "a mausoleum answers for them");
            Mausoleums.takesDown(sl.getServer(), tomb);
            p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, ItemStack.EMPTY);
            net.lukario.circleofinevitability.item.artifacts.BlackEmperor.UNIQUENESS.reset(p);
            h.succeed();
        });
    }

    // ---------- the mobs ----------

    private static Mob beyonder(GameTestHelper h, int sequence, double x, double z) {
        Mob mob = mob(h, EntityTypes.HUSK, x, z);
        BeyonderMobs.make(mob, BlackEmperorPathway.PATHWAY, sequence);
        TestKit.health(mob, 400, 400);
        return mob;
    }

    private static boolean casts(Mob mob, String name, LivingEntity target) {
        MobAbility ability = MobAbilities.all().stream().filter(one -> one.pathway().equals(BlackEmperorPathway.PATHWAY) && one.name().equals(name)).findFirst().orElseThrow();
        return ability.cast().run(mob, target, (ServerLevel) mob.level());
    }

    private static void mobAfterYou(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob mob = beyonder(h, 9, 1.5, 2.4);
        h.assertTrue(casts(mob, "After You", p), "after you");
        h.runAfterDelay(12, () -> {
            h.assertTrue(BlackEmperorMobs.isWaiting(mob), "it waits");
            near(h, strikes(p, mob, 6), 0, "it objects");
            float next = strikes(p, mob, 6);
            h.assertTrue(next > 6.5, "right after that it is open: " + next);
        });
        h.runAfterDelay(25, () -> {
            h.assertTrue(p.getHealth() < 100, "and the blow comes back");
            h.succeed();
        });
    }

    private static void mobTrial(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob mob = beyonder(h, 8, 1.5, 2.4);
        h.assertTrue(casts(mob, "Trial by Combat", p), "a trial");
        h.runAfterDelay(15, () -> {
            h.assertTrue(Trial.of(mob) != null && Trial.of(p) == Trial.of(mob), "of the two");
            strikes(p, mob, 30);
        });
        float[] health = {0};
        h.runAfterDelay(20, () -> health[0] = mob.getHealth());
        h.runAfterDelay(15 + Trial.LASTS + 5, () -> {
            h.assertTrue(Trial.of(mob) == null && mob.getHealth() < health[0] - 5, "you were right: " + health[0] + " " + mob.getHealth());
            h.succeed();
        });
    }

    private static void mobGift(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob mob = beyonder(h, 7, 1.5, 2.4);
        h.assertTrue(casts(mob, "A Small Gift", p), "a gift");
        h.runAfterDelay(50, () -> {
            h.assertTrue(Bribes.has(p, mob, Bribes.WEAKEN) && DisorderMeter.of(p) > 0, "taken");
            ItemEntity better = new ItemEntity(h.getLevel(), mob.getX(), mob.getY(), mob.getZ(), new ItemStack(Items.DIAMOND_BLOCK));
            h.getLevel().addFreshEntity(better);
            Briber.tossed(p, better, h.getLevel());
        });
        h.runAfterDelay(70, () -> {
            h.assertTrue(!Bribes.has(p, mob, Bribes.WEAKEN), "outbid");
            h.succeed();
        });
    }

    private static void mobOneBlow(GameTestHelper h) {
        open(h);
        ServerPlayer p = player(h, 9);
        Mob mob = beyonder(h, 4, 1.5, 2.6);
        h.assertTrue(casts(mob, "Magnified Blow", p), "one blow");
        h.runAfterDelay(30, () -> near(h, p.getHealth(), 100, "a second and a half"));
        h.runAfterDelay(10 + BlackEmperorMobs.LIFTS + 6, () -> {
            h.assertTrue(p.getHealth() < 90, "and then: " + p.getHealth());
            h.assertTrue(!mob.isNoGravity(), "it comes down");
            h.succeed();
        });
    }

    private static void mobPig(GameTestHelper h) {
        for (int x = -14; x <= 16; x++) for (int z = -14; z <= 16; z++) if (h.getBlockState(new BlockPos(x, 0, z)).isAir()) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        ServerPlayer p = player(h, 9);
        Mob mob = beyonder(h, 1, 1.5, 2.4);
        h.assertTrue(casts(mob, "That One Is Me", p), "that one is me");
        h.runAfterDelay(15, () -> {
            float little = strikes(p, mob, 20);
            h.assertTrue(little < 6, "hardly anything: " + little);
            List<net.minecraft.world.entity.animal.pig.Pig> pigs = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.animal.pig.Pig.class, mob.getBoundingBox().inflate(20));
            h.assertTrue(pigs.size() == 1, "a pig: " + pigs.size());
            pigs.getFirst().hurtServer(h.getLevel(), p.damageSources().playerAttack(p), 1000);
        });
        h.runAfterDelay(22, () -> {
            h.assertTrue(mob.getHealth() < 400 * .75, "that one was him: " + mob.getHealth());
            h.succeed();
        });
    }

    private static void mobEmperor(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        ServerLevel sl = h.getLevel();
        Mob mob = beyonder(h, 0, 1.5, 2.4);
        h.assertTrue(casts(mob, "The Emperor Does Not Die", p), "a sarcophagus");
        h.runAfterDelay(20, () -> {
            h.assertTrue(BlackEmperorMobs.tomb(mob) != null, "it is there");
            mob.hurtServer(sl, sl.damageSources().generic(), 100000);
            h.assertTrue(mob.isAlive() && mob.getHealth() > 150, "he does not die: " + mob.getHealth() + " " + BlackEmperorMobs.tomb(mob) + " " + BlackEmperorPathway.isBlackEmperor(mob, 0));
            Mob stone = BlackEmperorMobs.tomb(mob);
            h.assertTrue(stone != null, "it still stands");
            stone.invulnerableTime = 0;
            stone.hurtServer(sl, sl.damageSources().generic(), 100000);
        });
        h.runAfterDelay(80, () -> {
            h.assertTrue(BlackEmperorMobs.tomb(mob) == null, "broken: " + (BlackEmperorMobs.tomb(mob) == null ? "" : BlackEmperorMobs.tomb(mob) + " " + BlackEmperorMobs.tomb(mob).getHealth() + " " + BlackEmperorMobs.tomb(mob).isAlive()));
            for (int k = 0; k < 3 && mob.isAlive(); k++) {                               // it may object to one
                mob.invulnerableTime = 0;
                mob.hurtServer(sl, sl.damageSources().generic(), 100000);
            }
            h.assertTrue(!mob.isAlive(), "now he does: " + mob.getHealth() + " " + BlackEmperorMobs.tomb(mob));
            h.succeed();
        });
    }

    /** Every one of them goes off without an error, one after the other. */
    private static void mobAll(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);
        Mob mob = beyonder(h, 0, 1.5, 2.4);
        List<MobAbility> all = MobAbilities.all().stream().filter(one -> one.pathway().equals(BlackEmperorPathway.PATHWAY)).toList();
        h.assertTrue(all.size() == 13, "abilities: " + all.size());
        for (int k = 0; k < all.size(); k++) {
            MobAbility ability = all.get(k);
            h.runAfterDelay(k * 12, () -> {
                p.setHealth(1024);
                mob.setHealth(400);
                ability.cast().run(mob, p, h.getLevel());
            });
        }
        h.runAfterDelay(all.size() * 12 + 120, () -> {
            h.assertTrue(mob.isAlive() && EntropyMeter.of(p) > 0, "still there");
            Construct.endAll(mob, "black_emperor_mob_tomb");
            Zone.close(mob, LawPairs.FIELD);
            GiantForm.end(mob);
            h.succeed();
        });
    }
}
