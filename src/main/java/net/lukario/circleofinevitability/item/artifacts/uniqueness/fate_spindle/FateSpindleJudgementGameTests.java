package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdict;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictBlade;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictJudgement;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictJudgement.End;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictVoice;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Executions;
import net.lukario.circleofinevitability.combat.FiledDamage;
import net.lukario.circleofinevitability.combat.HelpingHand;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityMenu;
import net.lukario.circleofinevitability.status.ConjuredWeapon;
import net.lukario.circleofinevitability.status.DeathWard;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.FateThreads;
import net.lukario.circleofinevitability.status.MaxHealthDrain;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.Slumber;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/**
 * Judgement with The Fate Spindle (part 8): the Judge's stroke, her free blade, Blade of Fate, The Last Edict, and the rules they
 * share (combat/Executions) for bosses, players and the strong. Run with -PonlyTests=fate_spindle_judgement
 */
public final class FateSpindleJudgementGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("fate_spindle_judgement_stroke", () -> FateSpindleJudgementGameTests::stroke);
        FUNCTIONS.register("fate_spindle_judgement_boss", () -> FateSpindleJudgementGameTests::boss);
        FUNCTIONS.register("fate_spindle_judgement_boss_held_back", () -> FateSpindleJudgementGameTests::bossHeldBack);
        FUNCTIONS.register("fate_spindle_judgement_player", () -> FateSpindleJudgementGameTests::player);
        FUNCTIONS.register("fate_spindle_judgement_strong", () -> FateSpindleJudgementGameTests::strong);
        FUNCTIONS.register("fate_spindle_judgement_blade_of_fate", () -> FateSpindleJudgementGameTests::bladeOfFate);
        FUNCTIONS.register("fate_spindle_judgement_blade_raised", () -> FateSpindleJudgementGameTests::bladeRaised);
        FUNCTIONS.register("fate_spindle_judgement_blade_player", () -> FateSpindleJudgementGameTests::bladeOnPlayer);
        FUNCTIONS.register("fate_spindle_judgement_free_blade", () -> FateSpindleJudgementGameTests::freeBlade);
        FUNCTIONS.register("fate_spindle_judgement_free_blade_ends", () -> FateSpindleJudgementGameTests::freeBladeEnds);
        FUNCTIONS.register("fate_spindle_judgement_free_blade_player", () -> FateSpindleJudgementGameTests::freeBladeOnPlayer);
        FUNCTIONS.register("fate_spindle_judgement_held_back", () -> FateSpindleJudgementGameTests::heldBack);
        FUNCTIONS.register("fate_spindle_judgement_work", () -> FateSpindleJudgementGameTests::work);
        FUNCTIONS.register("fate_spindle_judgement_edict_dies", () -> FateSpindleJudgementGameTests::edictDies);
        FUNCTIONS.register("fate_spindle_judgement_edict_sleeps", () -> FateSpindleJudgementGameTests::edictSleeps);
        FUNCTIONS.register("fate_spindle_judgement_edict_leaves", () -> FateSpindleJudgementGameTests::edictLeaves);
        FUNCTIONS.register("fate_spindle_judgement_edict_serves", () -> FateSpindleJudgementGameTests::edictServes);
        FUNCTIONS.register("fate_spindle_judgement_edict_forgiven", () -> FateSpindleJudgementGameTests::edictForgiven);
        FUNCTIONS.register("fate_spindle_judgement_edict_waits", () -> FateSpindleJudgementGameTests::edictWaits);
        FUNCTIONS.register("fate_spindle_judgement_edict_threads", () -> FateSpindleJudgementGameTests::edictThreads);
        FUNCTIONS.register("fate_spindle_judgement_edict_undone", () -> FateSpindleJudgementGameTests::edictUndone);
        FUNCTIONS.register("fate_spindle_judgement_edict_clash", () -> FateSpindleJudgementGameTests::edictClash);
    }

    private FateSpindleJudgementGameTests() {}

    private static final Uniqueness U = FateSpindle.UNIQUENESS;
    private static final EternalEdictVoice EDICT = SpindleLastEdict.VOICE;

    // =========================
    // Set-up
    // =========================

    private static ServerPlayer bearer(GameTestHelper h, int mode) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, Hold.HAND, mode, "spindle-judge");
        cleansUp(h, p);
        return p;
    }

    private static void cleansUp(GameTestHelper h, ServerPlayer p) {
        h.addCleanup(ok -> {
            EDICT.takeBack(p, null);
            EternalEdictJudgement.OWN.takeBack(p, null);
            Turning.ended(p);
            SpindleBlade.show(p);
            FateThreads.drop(p);
            SpindleLastEdict.forgetWait(p);
        });
    }

    /** The open spindle in hand, and the Judge leads. */
    private static ServerPlayer judging(GameTestHelper h, int round) {
        ServerPlayer p = bearer(h, FateSpindle.UNSEALED);
        Turning.set(p, Turning.Lady.JUDGE, round);
        SpindleBlade.show(p);
        return p;
    }

    /** A husk that is no Beyonder: a foe. Over 150 health it counts as a boss. */
    private static Mob husk(GameTestHelper h, int x, int z, float max, float health) {
        Mob husk = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(x, 1, z));
        BeyonderMobs.roll(husk);                                // now, not on its first tick: then it stays what it is
        BeyonderMobs.clear(husk);
        TestKit.health(husk, max, health);
        return husk;
    }

    /** Another player, of no Pathway, in a corner of their own. */
    private static ServerPlayer other(GameTestHelper h, double x, double z) {
        return TestKit.player(h).name("spindle-judged").at(new Vec3(x, 1, z)).spawn();
    }

    private static void totem(ServerPlayer one) {
        one.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
    }

    /** A blow by hand. */
    private static void blow(ServerPlayer p, LivingEntity on, float amount) {
        on.invulnerableTime = 0;
        on.hurt(p.damageSources().playerAttack(p), amount);
    }

    private static void strength(LivingEntity one) {
        one.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 400, 0));
    }

    private static boolean near(LivingEntity one, double health) {
        return TestKit.near(one.getHealth(), health, .1);
    }

    // =========================
    // A stroke of its own
    // =========================

    /** Past armour, one blessing goes, whoever is or gets below a tenth ends; nobody without the spindle, and no friend, is judged. */
    private static void stroke(GameTestHelper h) {
        ServerPlayer p = bearer(h, FateSpindle.SEALED);
        Mob tough = husk(h, 0, 2, 140, 140), low = husk(h, 1, 2, 140, SpindleTuning.STROKE_DAMAGE + 10), weak = husk(h, 2, 2, 140, 13), friend = husk(h, 2, 1, 140, 5);
        tough.getAttribute(Attributes.ARMOR).setBaseValue(20);
        strength(tough);
        h.assertTrue(SpindleBlade.judge(p, tough) && near(tough, 140 - SpindleTuning.STROKE_DAMAGE), "No armour softens it: " + tough.getHealth());
        h.assertTrue(!tough.hasEffect(MobEffects.STRENGTH), "And one blessing is cut");
        h.assertTrue(SpindleBlade.judge(p, low) && !low.isAlive(), "What it leaves below a tenth ends: " + low.getHealth());
        h.assertTrue(SpindleBlade.judge(p, weak, .01f) && !weak.isAlive(), "What was below it ends, however light the stroke");
        h.assertTrue(HelpingHand.send(friend, p, null, 400, 0), "It is on their side");
        h.assertTrue(!SpindleBlade.judge(p, friend) && near(friend, 5), "No friend is judged");
        ServerPlayer god = TestKit.player(h).name("spindle-god").at(new Vec3(.5, 1, .5)).mode(GameType.CREATIVE).spawn();
        h.assertTrue(!SpindleBlade.judge(p, god), "Nor one who cannot be hurt");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        h.assertTrue(!SpindleBlade.judge(p, tough) && near(tough, 140 - SpindleTuning.STROKE_DAMAGE), "Without the spindle nothing falls");
        h.succeed();
    }

    /** 12% at most and never its last point; much less when it was judged just now; only one worn down before the stroke may end. */
    private static void boss(GameTestHelper h) {
        ServerPlayer p = bearer(h, FateSpindle.SEALED);
        Mob boss = husk(h, 0, 2, 200, 200), low = husk(h, 1, 2, 200, 10), worn = husk(h, 2, 2, 200, 7);
        SpindleBlade.judge(p, boss);
        h.assertTrue(near(boss, 200 - 200 * SpindleTuning.STROKE_BOSS_SHARE), "Its share and no more: " + boss.getHealth());
        SpindleBlade.judge(p, boss);
        h.assertTrue(near(boss, 200 - 200 * (SpindleTuning.STROKE_BOSS_SHARE + SpindleTuning.STROKE_BOSS_AGAIN)), "Again at once: hardly anything, " + boss.getHealth());
        SpindleBlade.judge(p, low);
        h.assertTrue(low.isAlive() && near(low, Executions.SLIVER), "It is left on a sliver: " + low.getHealth());
        SpindleBlade.judge(p, worn);
        h.assertTrue(!worn.isAlive(), "One already below 4% ends");
        SpindleBlade.judge(p, low);
        h.assertTrue(!low.isAlive(), "So does the one on its sliver, at the next judgement");
        Mob scarred = husk(h, 0, 1, 160, 160);
        MaxHealthDrain.drain(scarred, Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "spindle_judgement_test"), 40);
        h.assertTrue(scarred.getMaxHealth() == 120 && Executions.isBoss(scarred), "A boss whose full health was cut down is a boss still");
        h.assertTrue(Executions.end(p, scarred, .3f) == Executions.Outcome.STRUCK && scarred.isAlive(), "And no end kills it: " + scarred.getHealth());
        h.succeed();
    }

    /** Held back (a Pending Approval on the bearer) it lands when nothing caps it any more: it brings a boss its share, and no more. */
    private static void bossHeldBack(GameTestHelper h) {
        ServerPlayer p = bearer(h, FateSpindle.SEALED);
        Mob boss = husk(h, 1, 2, 200, 50);
        FiledDamage filing = FiledDamage.on(p).lasts(60).due(5).start();
        h.addCleanup(ok -> filing.drop());
        SpindleBlade.judge(p, boss);
        h.assertTrue(near(boss, 50) && FiledDamage.waiting(boss).size() == 1, "It waits");
        h.runAfterDelay(8, () -> {
            h.assertTrue(boss.isAlive() && near(boss, 50 - 200 * SpindleTuning.STROKE_BOSS_SHARE), "Its share and no more: " + boss.getHealth());
            h.succeed();
        });
    }

    /** A player dies of it as of any killing blow: a totem or a ward answers, once, and is not made worthless by a second blow. */
    private static void player(GameTestHelper h) {
        ServerPlayer p = bearer(h, FateSpindle.SEALED);
        ServerPlayer dies = other(h, .5, 1.5), warded = other(h, 1.5, 1.5), held = other(h, 2.5, 1.5), weak = other(h, 1.5, 2.5);
        DeathWard.arm(warded, 400, .5f, null);
        totem(held);
        totem(weak);
        weak.setHealth(1);
        for (ServerPlayer one : List.of(dies, warded, held, weak)) h.assertTrue(SpindleBlade.judge(p, one), "It falls on each of them");
        h.assertTrue(!dies.isAlive(), "Nothing saves the first");
        h.assertTrue(warded.isAlive() && !DeathWard.isArmed(warded), "The ward does: " + warded.getHealth());
        h.assertTrue(held.isAlive() && held.getOffhandItem().isEmpty(), "And a totem, though it leaves half a heart");
        h.assertTrue(weak.isAlive() && weak.getOffhandItem().isEmpty(), "Also when they were nearly dead before");
        h.assertTrue(Executions.justSaved(held) && Executions.finish(p, held, 1, 1) == Executions.Outcome.SPARED && held.isAlive(), "And nobody ends them in the same moment");
        h.succeed();
    }

    /** For each Sequence it stands above the judge it takes less, is ended later, and loses health where others die. */
    private static void strong(GameTestHelper h) {
        ServerPlayer p = bearer(h, FateSpindle.SEALED);
        Mob plain = husk(h, 0, 2, 140, 140), strong = husk(h, 1, 2, 40, 40);
        BeyonderMobs.make(strong, EternalEdict.PATHWAY, 8);
        float full = strong.getMaxHealth();
        h.assertTrue(!Executions.isBoss(strong), "Strong, and no boss: " + full);
        h.assertTrue(Executions.resisted(p, plain) == 1 && TestKit.near(Executions.resisted(p, strong), .7, .001), "Two Sequences above: 70%, " + Executions.resisted(p, strong));
        strong.setHealth(full * .08f);
        h.assertTrue(Executions.finish(p, strong, .1f, 0) == Executions.Outcome.SPARED, "8% is not low enough for it");
        strong.setHealth(full * .06f);
        h.assertTrue(Executions.isBelow(p, strong, .1f, 0), "6% is");
        strong.setHealth(full);
        h.assertTrue(Executions.end(p, strong, 0) == Executions.Outcome.STRUCK && strong.getHealth() < full && strong.getHealth() >= full * .3f - .1f,
                "Its end costs it 70% at most: " + strong.getHealth() + " of " + full);
        h.assertTrue(Executions.end(p, plain, 0) == Executions.Outcome.ENDED && !plain.isAlive(), "And any other its life");
        h.succeed();
    }

    // =========================
    // Blade of Fate
    // =========================

    /** Harder for each thread, every buff and ward gone, no healing for 10 s, a boss loses 12% at most; nothing without a target. */
    private static void bladeOfFate(GameTestHelper h) {
        ServerPlayer p = bearer(h, FateSpindle.SEALED);
        Mob one = husk(h, 1, 2, 149, 149), boss = husk(h, 0, 2, 200, 200);
        one.getAttribute(Attributes.ARMOR).setBaseValue(20);
        strength(one);
        one.addEffect(new MobEffectInstance(MobEffects.SPEED, 400, 0));
        DeathWard.arm(one, 400, .5f, null);
        FateThreads.gather(p, one, 3);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, p.getEyePosition().add(0, 5, 0));
        h.assertTrue(!SpindlePowers.castNow(p, "blade_of_fate"), "Nobody there: nothing is cast");
        p.lookAt(EntityAnchorArgument.Anchor.EYES, one.getEyePosition());
        h.assertTrue(SpindlePowers.castNow(p, "blade_of_fate"), "It is cast");
        h.assertTrue(one.getHealth() == 149, "The blade is only raised yet");
        h.runAfterDelay(FateSpindleFx.GREAT_BLADE_LANDS + 1, () -> {
            h.assertTrue(near(one, 149 - SpindleTuning.BLADE_DAMAGE * (1 + 3 * SpindleTuning.BLADE_PER_THREAD)), "Past armour, more for three threads: " + one.getHealth());
            h.assertTrue(one.getActiveEffects().isEmpty() && !DeathWard.isArmed(one), "Every buff and ward is gone");
            int left = NoHeal.ticksLeft(one);
            h.assertTrue(left > SpindleTuning.BLADE_NO_HEAL_SECONDS * 20 - 5 && left <= SpindleTuning.BLADE_NO_HEAL_SECONDS * 20, "It cannot heal: " + left);
            float now = one.getHealth();
            one.heal(10);
            h.assertTrue(one.getHealth() == now, "Not at all");
            h.assertTrue(FateThreads.count(p, one) == 3, "The threads are kept");
            SpindleBlade.cutThrough(p, boss);
            h.assertTrue(near(boss, 200 - 200 * SpindleTuning.BLADE_BOSS_SHARE) && NoHeal.isApplied(boss), "A boss: 12% at most, " + boss.getHealth());
            h.succeed();
        });
    }

    /** Once raised it comes down in full, whatever the hand holds by then; without the spindle it never does. */
    private static void bladeRaised(GameTestHelper h) {
        ServerPlayer p = bearer(h, FateSpindle.SEALED);
        Mob one = husk(h, 0, 2, 149, 149), two = husk(h, 2, 2, 149, 149);
        ItemStack spindle = p.getMainHandItem();
        strength(two);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, one.getEyePosition());
        h.assertTrue(SpindlePowers.castNow(p, "blade_of_fate"), "Raised");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.getInventory().setItem(20, spindle);
        h.runAfterDelay(FateSpindleFx.GREAT_BLADE_LANDS + 1, () -> {
            h.assertTrue(near(one, 149 - SpindleTuning.BLADE_DAMAGE), "In full, though the spindle is in the bag: " + one.getHealth());
            p.getInventory().setItem(20, ItemStack.EMPTY);
            p.setItemInHand(InteractionHand.MAIN_HAND, spindle);
            p.lookAt(EntityAnchorArgument.Anchor.EYES, two.getEyePosition());
            h.assertTrue(SpindlePowers.castNow(p, "blade_of_fate"), "Raised again");
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        });
        h.runAfterDelay(FateSpindleFx.GREAT_BLADE_LANDS * 2 + 3, () -> {
            h.assertTrue(near(two, 149) && two.hasEffect(MobEffects.STRENGTH) && !NoHeal.isApplied(two), "Without it nothing comes down: " + two.getHealth());
            h.succeed();
        });
    }

    /** A ward they wear answers the cut before it is stripped. */
    private static void bladeOnPlayer(GameTestHelper h) {
        ServerPlayer p = bearer(h, FateSpindle.SEALED), warded = other(h, 1.5, 2.5), held = other(h, .5, 2.5);
        DeathWard.arm(warded, 400, .5f, null);
        totem(held);
        SpindleBlade.cutThrough(p, warded);
        SpindleBlade.cutThrough(p, held);
        h.assertTrue(warded.isAlive() && near(warded, 10) && NoHeal.isApplied(warded), "The ward saved them, and nothing heals them: " + warded.getHealth());
        h.assertTrue(held.isAlive() && held.getOffhandItem().isEmpty() && !held.hasEffect(MobEffects.REGENERATION), "The totem too, without what it gives");
        h.succeed();
    }

    // =========================
    // The free blade
    // =========================

    /** Half past armour, one blessing for each blow, the nearly dead end, and a boss only below its own line. */
    private static void freeBlade(GameTestHelper h) {
        ServerPlayer p = judging(h, 0);
        Mob foe = husk(h, 0, 2, 140, 140), plain = husk(h, 1, 2, 140, 140), weak = husk(h, 2, 2, 140, 20), boss = husk(h, 0, 1, 200, 12), low = husk(h, 2, 1, 200, 25);
        for (Mob one : List.of(foe, plain)) one.getAttribute(Attributes.ARMOR).setBaseValue(20);
        h.assertTrue(SpindleBlade.inHand(p), "It is in their hand");
        plain.hurt(h.getLevel().damageSources().mobAttack(foe), 20);
        float soft = 140 - plain.getHealth();
        strength(foe);
        foe.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 0));
        blow(p, foe, 20);
        h.assertTrue(soft < 19 && TestKit.near(140 - foe.getHealth(), soft + (20 - soft) * SpindleTuning.HAND_PAST_ARMOUR, .1), "Half of it goes past armour: " + soft + ", " + (140 - foe.getHealth()));
        blow(p, weak, 10);
        blow(p, boss, 6);
        blow(p, low, 6);
        h.runAfterDelay(3, () -> {
            h.assertTrue(!foe.hasEffect(MobEffects.STRENGTH) && foe.hasEffect(MobEffects.SPEED), "One blow, one blessing, the longest first");
            h.assertTrue(!weak.isAlive(), "What is left below a tenth ends: " + weak.getHealth());
            h.assertTrue(!boss.isAlive(), "A boss worn down below 4% too: " + boss.getHealth());
            h.assertTrue(low.isAlive(), "But not one at a tenth: " + low.getHealth());
            Turning.set(p, Turning.Lady.GATHERER, 0);
            blow(p, foe, 1);
            h.assertTrue(!SpindleBlade.inHand(p), "Another leads: it is gone");
        });
        h.runAfterDelay(7, () -> {
            h.assertTrue(foe.hasEffect(MobEffects.SPEED), "And cuts nothing any more");
            h.succeed();
        });
    }

    /** It goes with the seal, the hand, the bag, her leading and their life, and stands aside for the Pathway's own. */
    private static void freeBladeEnds(GameTestHelper h) {
        ServerPlayer p = judging(h, 0);
        Mob foe = husk(h, 1, 2, 140, 140);
        ItemStack spindle = p.getMainHandItem();
        h.assertTrue(SpindleBlade.inHand(p), "In their hand");
        ConjuredWeapon.of("blade_of_fate_blade").lasts(100).draw(p);
        h.assertTrue(EternalEdictBlade.isDrawn(p) && !SpindleBlade.inHand(p), "The Pathway's own is drawn: this one is put by");
        h.assertTrue(!SpindleBlade.blow(p, foe, p.damageSources().playerAttack(p)), "Never both in one blow");
        ConjuredWeapon.putAway(p, "blade_of_fate_blade");
        h.assertTrue(SpindleBlade.inHand(p), "And back again");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        h.assertTrue(!SpindleBlade.inHand(p), "Not without the spindle");
        p.getInventory().setItem(20, spindle);
        h.assertTrue(!SpindleBlade.inHand(p), "Nor while it is only carried");
        p.getInventory().setItem(20, ItemStack.EMPTY);
        p.setItemInHand(InteractionHand.OFF_HAND, spindle);
        h.assertTrue(SpindleBlade.inHand(p), "In the other hand it is");
        U.setMode(spindle, FateSpindle.SEALED);
        h.assertTrue(!SpindleBlade.inHand(p), "Not sealed");
        U.setMode(spindle, FateSpindle.UNSEALED);
        p.setHealth(0);
        h.assertTrue(!SpindleBlade.inHand(p), "Nor dead");
        h.succeed();
    }

    /** A killing blow with it that a totem answers is not followed by a second one. */
    private static void freeBladeOnPlayer(GameTestHelper h) {
        ServerPlayer p = judging(h, 0), saved = other(h, .5, 2.5), weak = other(h, 2.5, 2.5);
        totem(saved);
        weak.setHealth(3);
        blow(p, saved, 50);
        blow(p, weak, 2);
        h.runAfterDelay(4, () -> {
            h.assertTrue(saved.isAlive() && saved.getOffhandItem().isEmpty(), "The totem was worth something: " + saved.getHealth());
            h.assertTrue(!weak.isAlive(), "Who is left below a tenth ends: " + weak.getHealth());
            h.succeed();
        });
    }

    /** A blow that is held back is judged when it strikes, and not again when it lands. */
    private static void heldBack(GameTestHelper h) {
        ServerPlayer p = judging(h, 0);
        Mob foe = husk(h, 1, 2, 140, 140);
        FiledDamage filing = FiledDamage.over(foe).lasts(60).due(20).start();
        h.addCleanup(ok -> filing.drop());
        strength(foe);
        blow(p, foe, 10);
        h.assertTrue(near(foe, 140) && FiledDamage.waiting(foe).size() == 1, "It waits");
        h.runAfterDelay(4, () -> {
            h.assertTrue(!foe.hasEffect(MobEffects.STRENGTH) && near(foe, 140), "But the blade has already cut");
            foe.addEffect(new MobEffectInstance(MobEffects.SPEED, 400, 0));
        });
        h.runAfterDelay(26, () -> {
            h.assertTrue(foe.getHealth() < 140, "Then it lands: " + foe.getHealth());
            h.assertTrue(foe.hasEffect(MobEffects.SPEED), "And cuts nothing more");
            h.succeed();
        });
    }

    /** Three judged and the next one leads: each that dies, and each 15% of a boss; a capped stroke counts for what it took. */
    private static void work(GameTestHelper h) {
        ServerPlayer p = judging(h, 0);
        Mob weak = husk(h, 0, 2, 100, 5), boss = husk(h, 1, 2, 200, 200), last = husk(h, 2, 2, 100, 5);
        SpindleBlade.judge(p, weak);
        h.assertTrue(!weak.isAlive() && TestKit.near(Turning.done(p), 1f / SpindleTuning.JUDGE_WORK, .01), "One judged: " + Turning.done(p));
        SpindleBlade.judge(p, boss);
        h.assertTrue(TestKit.near(Turning.done(p), 1f / SpindleTuning.JUDGE_WORK, .01), "12% of a boss is not enough: " + Turning.done(p));
        Spells.strikeTrue(p, boss, 10);
        h.assertTrue(TestKit.near(Turning.done(p), 2f / SpindleTuning.JUDGE_WORK, .01), "17% is: " + Turning.done(p));
        SpindleBlade.judge(p, last);
        h.assertTrue(Turning.leads(p) == Turning.Lady.GATHERER && Turning.round(p) == 1, "Her work is done, and the round is full");
        h.assertTrue(!SpindleBlade.inHand(p), "Her blade goes with her");
        h.succeed();
    }

    // =========================
    // The Last Edict
    // =========================

    private static void named(GameTestHelper h, ServerPlayer p, LivingEntity one, End end) {
        h.assertTrue(EDICT.speak(p, one, end) && EDICT.isSpoken(p) && one.getUUID().equals(EDICT.spokenFor(p)), "Its end is named: " + end);
        h.assertTrue(EDICT.hasten(p) && !EDICT.isSpoken(p), "It comes, and nothing more is on its way");
    }

    /** It dies; a boss loses 30% and never its last point; a player is saved by what saves from death. */
    private static void edictDies(GameTestHelper h) {
        ServerPlayer p = bearer(h, FateSpindle.UNSEALED), warded = other(h, 2.5, 1.5);
        Mob one = husk(h, 0, 2, 140, 140), boss = husk(h, 1, 2, 200, 200), low = husk(h, 2, 2, 200, 20);
        named(h, p, one, End.DEATH);
        h.assertTrue(!one.isAlive(), "It dies: " + one.getHealth());
        named(h, p, boss, End.DEATH);
        h.assertTrue(near(boss, 200 - 200 * SpindleTuning.LAST_EDICT_BOSS_SHARE), "A boss loses 30%: " + boss.getHealth());
        named(h, p, low, End.DEATH);
        h.assertTrue(low.isAlive() && near(low, Executions.SLIVER), "And never dies of it: " + low.getHealth());
        DeathWard.arm(warded, 400, .5f, null);
        named(h, p, warded, End.DEATH);
        h.assertTrue(warded.isAlive() && !DeathWard.isArmed(warded), "A player can still be saved: " + warded.getHealth());
        named(h, p, warded, End.DEATH);
        h.assertTrue(warded.isAlive(), "(The moment after a ward nothing hurts them)");
        h.succeed();
    }

    /** It sleeps for a minute; half again as long at the word of one of the Pathway. */
    private static void edictSleeps(GameTestHelper h) {
        ServerPlayer p = bearer(h, FateSpindle.UNSEALED);
        Mob one = husk(h, 0, 2, 140, 140), longer = husk(h, 1, 2, 140, 140);
        named(h, p, one, End.SLEEP);
        h.assertTrue(Slumber.kind(one) == Slumber.Kind.ETERNAL && TestKit.near(Slumber.ticksLeft(one), 1200, 5), "A minute: " + Slumber.ticksLeft(one));
        SoulCore.setPathway(p, EternalEdict.PATHWAY);
        h.addCleanup(ok -> SoulCore.setPathway(p, "none"));
        named(h, p, longer, End.SLEEP);
        h.assertTrue(TestKit.near(Slumber.ticksLeft(longer), 1200 * SpindleTuning.OWN_POWER, 5), "A minute and a half: " + Slumber.ticksLeft(longer));
        h.succeed();
    }

    /** It is out of the world for a minute. */
    private static void edictLeaves(GameTestHelper h) {
        ServerPlayer p = bearer(h, FateSpindle.UNSEALED);
        Mob one = husk(h, 1, 2, 140, 140);
        named(h, p, one, End.EXILE);
        h.assertTrue(Exile.isExiled(one) && TestKit.near(Exile.ticksLeft(one), 1200, 5), "Gone for a minute: " + Exile.ticksLeft(one));
        Exile.bringBack(one);
        h.succeed();
    }

    /** It fights at their side for 3 minutes, and nothing they do then strikes it. */
    private static void edictServes(GameTestHelper h) {
        ServerPlayer p = bearer(h, FateSpindle.UNSEALED);
        Mob one = husk(h, 1, 2, 140, 140);
        named(h, p, one, End.SERVICE);
        h.assertTrue(HelpingHand.isHelping(one, p) && TestKit.near(HelpingHand.ticksLeft(one), 3600, 5), "Three minutes: " + HelpingHand.ticksLeft(one));
        h.assertTrue(!SpindleBlade.judge(p, one) && near(one, 140), "A servant is not judged");
        HelpingHand.end(one);
        h.succeed();
    }

    /** It is healed, and there is peace. */
    private static void edictForgiven(GameTestHelper h) {
        ServerPlayer p = bearer(h, FateSpindle.UNSEALED);
        Mob one = husk(h, 1, 2, 140, 20);
        named(h, p, one, End.FORGIVEN);
        h.assertTrue(near(one, 140) && Spells.isFriend(p, one), "Forgiven: " + one.getHealth());
        h.assertTrue(!SpindleBlade.judge(p, one), "And not judged");
        h.succeed();
    }

    /** Named, it comes by itself after 30 seconds, and not before. */
    private static void edictWaits(GameTestHelper h) {
        ServerPlayer p = bearer(h, FateSpindle.UNSEALED);
        Mob one = husk(h, 1, 2, 140, 140);
        h.assertTrue(EDICT.speak(p, one, End.DEATH), "Named");
        h.runAfterDelay(580, () -> {
            p.doTick();                                         // (nothing ticks a player without a connection)
            h.assertTrue(one.isAlive() && EDICT.isSpoken(p), "Not yet");
        });
        h.runAfterDelay(610, () -> {
            p.doTick();
            h.assertTrue(!one.isAlive() && !EDICT.isSpoken(p), "Now it has come");
            h.succeed();
        });
    }

    /** Four threads are not enough; five are used up; then it waits ten minutes, and only the word can be taken back. */
    private static void edictThreads(GameTestHelper h) {
        ServerPlayer p = bearer(h, FateSpindle.UNSEALED);
        Mob one = husk(h, 1, 2, 140, 140);
        int need = SpindleTuning.LAST_EDICT_THREADS;
        int[] done = {0};
        SpindleLastEdict.open(p, h.getLevel(), () -> done[0]++);
        h.assertTrue(AbilityList.openFor(p) == null, "Nobody is held");
        h.assertTrue(FateThreads.gather(p, one, need - 1) == need - 1, "Four threads (the spindle holds " + FateThreads.cap(p) + ")");
        SpindleLastEdict.open(p, h.getLevel(), () -> done[0]++);
        AbilityList list = AbilityList.openFor(p);
        h.assertTrue(list != null && list.rows().size() == 1 && list.rows().getFirst().locked(), "Four are not enough");
        h.assertTrue(!AbilityList.handleChoice(p, list.id(), List.of(0)) && !EDICT.isSpoken(p), "It cannot be picked");
        FateThreads.gather(p, one, 1);
        SpindleLastEdict.open(p, h.getLevel(), () -> done[0]++);
        list = AbilityList.openFor(p);
        h.assertTrue(!list.rows().getFirst().locked() && AbilityList.handleChoice(p, list.id(), List.of(0)), "Five are");
        AbilityMenu.handleChoice(p, "fate_spindle_last_edict_end", End.EXILE.ordinal());
        h.assertTrue(EDICT.isSpoken(p) && done[0] == 1, "Named, and cast once");
        h.assertTrue(FateThreads.count(p, one) == 0, "The threads are used up");
        h.assertTrue(SpindleLastEdict.waitLeft(p) > SpindleTuning.LAST_EDICT_EVERY_SECONDS * 20 - 5, "It rests for ten minutes");
        SpindleLastEdict.open(p, h.getLevel(), () -> done[0]++);
        list = AbilityList.openFor(p);
        h.assertTrue(list != null && AbilityList.handleChoice(p, list.id(), List.of(0)) && !EDICT.isSpoken(p), "Their word taken back");
        FateThreads.gather(p, one, need);
        SpindleLastEdict.open(p, h.getLevel(), () -> done[0]++);
        h.assertTrue(AbilityList.openFor(p) == null && done[0] == 1 && FateThreads.count(p, one) == need, "It still rests, and takes nothing");
        h.succeed();
    }

    /** Their death undoes it, and so do the seal and the loss of the spindle; whoever dies before it came is not looked for. */
    private static void edictUndone(GameTestHelper h) {
        ServerPlayer dies = bearer(h, FateSpindle.UNSEALED), seals = bearer(h, FateSpindle.UNSEALED), loses = bearer(h, FateSpindle.UNSEALED), late = bearer(h, FateSpindle.UNSEALED);
        Mob[] all = {husk(h, 0, 2, 140, 140), husk(h, 1, 2, 140, 140), husk(h, 2, 2, 140, 140), husk(h, 0, 1, 140, 140)};
        List<ServerPlayer> bearers = List.of(dies, seals, loses, late);
        for (int i = 0; i < all.length; i++) {
            UniquenessTestKit.seconds(bearers.get(i), U, 1);            // the spindle knows it is on them
            h.assertTrue(EDICT.speak(bearers.get(i), all[i], End.DEATH), "Named");
        }
        dies.kill(h.getLevel());                                // nothing of the spindle's own saves from this
        h.assertTrue(!dies.isAlive() && !EDICT.isSpoken(dies), "Their death undoes it");
        U.setMode(seals.getMainHandItem(), FateSpindle.SEALED);
        UniquenessTestKit.seconds(seals, U, 1);
        h.assertTrue(!EDICT.isSpoken(seals), "The seal does");
        loses.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        UniquenessTestKit.seconds(loses, U, 1);
        h.assertTrue(!EDICT.isSpoken(loses), "So does putting it away");
        all[3].kill(h.getLevel());
        h.assertTrue(!EDICT.isSpoken(late), "It has met another end");
        for (int i = 0; i < 3; i++) h.assertTrue(all[i].isAlive() && near(all[i], 140), "And nothing has come to the others");
        h.succeed();
    }

    /** Nobody is held by the spindle's word and the Pathway's, whichever came first, nor by two spindles'. */
    private static void edictClash(GameTestHelper h) {
        ServerPlayer p = bearer(h, FateSpindle.UNSEALED), second = bearer(h, FateSpindle.UNSEALED), goddess = other(h, .5, .5), sister = other(h, 2.5, .5);
        cleansUp(h, goddess);
        cleansUp(h, sister);
        Mob one = husk(h, 1, 2, 140, 140), two = husk(h, 0, 2, 140, 140);
        EternalEdictVoice own = EternalEdictJudgement.OWN;
        h.assertTrue(EDICT.speak(p, one, End.SLEEP), "The spindle's word first");
        h.assertTrue(!own.speak(goddess, one, End.DEATH) && !own.isSpoken(goddess), "Then the Pathway's finds it taken");
        h.assertTrue(!EDICT.speak(second, one, End.DEATH) && !EDICT.isSpoken(second), "And another spindle's");
        h.assertTrue(own.speak(goddess, two, End.DEATH) && own.isSpoken(goddess), "Somebody else it may name");
        h.assertTrue(!EDICT.speak(second, two, End.SLEEP), "Who is then taken for the spindles");
        h.assertTrue(own.speak(sister, two, End.SLEEP), "Though not for another Goddess: that is as it was");
        h.assertTrue(EDICT.takeBack(p, null) && own.takeBack(goddess, null) && own.speak(goddess, one, End.DEATH), "Undone, it is free for the Pathway");
        h.assertTrue(!EDICT.speak(p, one, End.DEATH), "And no longer for the spindle");
        h.succeed();
    }
}
