package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.blade_of_fate;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.HelpingHand;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Support;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.DeathWard;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.FateThreads;
import net.lukario.circleofinevitability.status.Invulnerable;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.Slumber;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/** The Blade of Fate, Sever, the powers of the Eternal Edict and the passives of Sequence 3 to 0. Run: ./gradlew runGameTestServer -PonlyTests=blade_of_fate_* */
public final class BladeOfFateEdictGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("blade_of_fate_the_blade", () -> BladeOfFateEdictGameTests::theBlade);
        FUNCTIONS.register("blade_of_fate_sever", () -> BladeOfFateEdictGameTests::sever);
        FUNCTIONS.register("blade_of_fate_final_judgement", () -> BladeOfFateEdictGameTests::finalJudgement);
        FUNCTIONS.register("blade_of_fate_river", () -> BladeOfFateEdictGameTests::river);
        FUNCTIONS.register("blade_of_fate_eternal_edict", () -> BladeOfFateEdictGameTests::eternalEdict);
        FUNCTIONS.register("blade_of_fate_eternal_life", () -> BladeOfFateEdictGameTests::eternalLife);
        FUNCTIONS.register("blade_of_fate_highest_passives", () -> BladeOfFateEdictGameTests::passives);
    }

    private BladeOfFateEdictGameTests() {}

    private static ServerPlayer player(GameTestHelper h, int sequence) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 0.5));
        p.setPos(at.x, at.y, at.z);
        SoulCore.setPathway(p, BladeOfFate.PATHWAY);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        clean(p);
        h.addCleanup(ok -> {
            clean(p);
            SoulCore.setPathway(p, "none");                     // saved with the test player: the next test starts clean
            p.discard();
        });
        return p;
    }

    private static void clean(ServerPlayer p) {
        BladeOfFate.clearState(p);
        Timers.kept(p).clear(BladeOfFateJudgement.RETURNED);
        if (Exile.isExiled(p)) Exile.bringBack(p);
        Invulnerable.end(p);
        FateThreads.drop(p);
        FortuneBars.clear(p);
        DeathWard.disarm(p);
        DeathSaves.endGrace(p);
        p.removeAllEffects();
        p.setHealth(p.getMaxHealth());
    }

    /** A husk with nothing on its mind and nothing in its hands. */
    private static Husk husk(GameTestHelper h, double x, double z, float health) {
        Husk husk = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(x, 1, z));
        BeyonderMobs.roll(husk);                                // now, not on its first tick: then it stays what it is
        BeyonderMobs.clear(husk);
        for (InteractionHand hand : InteractionHand.values()) husk.setItemInHand(hand, ItemStack.EMPTY);
        TestKit.health(husk, health, health);
        husk.setOnGround(true);
        return husk;
    }

    private static AbilityWheel.Result cast(ServerPlayer p, String key) {
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        return BladeOfFate.EDICT.cast(p, BladeOfFate.EDICT.entry(key), true);
    }

    private static float loses(LivingEntity one, Runnable blow) {
        one.invulnerableTime = 0;
        float before = one.getHealth();
        blow.run();
        return before - one.getHealth();
    }

    private static void theBlade(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        ServerLevel sl = h.getLevel();
        h.assertTrue(cast(p, "the_blade") == AbilityWheel.Result.DONE && BladeOfFateBlade.isDrawn(p), "In their hand");
        Husk husk = husk(h, 1.5, 2.5, 140), other = husk(h, 0.5, 2.5, 140);
        husk.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 400, 0));
        DeathWard.arm(husk, 400, 0.5f, null);
        float dealt = BladeOfFateBlade.blow(p, husk, 5, 1, sl);
        h.assertTrue(Math.abs(dealt - 30) < 0.01f, "It bites: " + dealt);
        h.assertTrue(!DeathWard.isArmed(husk) && husk.hasEffect(MobEffects.STRENGTH) && FateThreads.count(p, husk) == 1, "One branch cut, one thread gathered");
        BladeOfFateBlade.blow(p, husk, 5, 1, sl);
        h.assertTrue(!husk.hasEffect(MobEffects.STRENGTH) && FateThreads.count(p, husk) == 2, "Then the next");

        other.getAttribute(Attributes.ARMOR).setBaseValue(20);
        float soft = loses(other, () -> other.hurt(sl.damageSources().mobAttack(husk), 20));
        float past = loses(other, () -> {
            BladeOfFateBlade.pastArmour(other, 0.5f);
            other.hurt(sl.damageSources().mobAttack(husk), 20);
        });
        h.assertTrue(soft < 19 && Math.abs(past - (soft + 20) / 2) < 0.05f, "Half of it goes past armour: " + soft + ", " + past);

        Husk tied = husk(h, 2.5, 2.5, 140);
        BladeOfFateHigherMobs.tie(tied, p);
        float whole = p.getHealth();
        Spells.execute(p, tied);
        h.assertTrue(!tied.isAlive() && p.getHealth() == whole, "An execution does not come back along tied fates: " + p.getHealth());

        husk.setHealth(20);
        other.setHealth(10);
        BladeOfFateBlade.blow(p, husk, 5, 1, sl);
        BladeOfFateBlade.blow(p, other, 5, 1, sl);
        h.assertTrue(cast(p, "the_blade") == AbilityWheel.Result.FREE && !BladeOfFateBlade.isDrawn(p), "Put away");
        h.runAfterDelay(3, () -> {
            h.assertTrue(husk.isAlive() && !other.isAlive(), "What is below a tenth of its health ends");
            h.succeed();
        });
    }

    private static void sever(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        ServerLevel sl = h.getLevel();
        Husk target = husk(h, 1.5, 2.5, 140), servant = husk(h, 0.5, 2.5, 140);
        BeyonderMobs.make(target, "Chaos Mist", 5);
        TestKit.health(target, 140, 140);
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
        h.assertTrue(cast(p, "sever") == AbilityWheel.Result.REFUSED, "Nothing to cut with");

        FateThreads.gather(p, target, 6);
        BladeOfFateBlade.sever(p, target, BladeOfFateBlade.Cut.POWER, sl);
        h.assertTrue(SequenceGap.sequenceOf(target) == 7 && Enfeebled.cut(target) > 0.29f, "Two Sequences lower: " + SequenceGap.sequenceOf(target));
        h.assertTrue(FateThreads.count(p, target) == 0, "Every thread is used");

        target.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 400, 0));
        FortuneBars.set(target, FortuneBars.Bar.LUCK, 50);
        FateThreads.gather(p, target, 4);
        BladeOfFateBlade.sever(p, target, BladeOfFateBlade.Cut.FORTUNE, sl);
        h.assertTrue(!target.hasEffect(MobEffects.STRENGTH) && FortuneBars.get(target, FortuneBars.Bar.LUCK) == 0 && Misfortune.level(target) >= 2, "No blessing, no luck");
        Misfortune.clear(target);

        h.assertTrue(Marionette.control(servant, target, 400), "It has a servant");
        BladeOfFateBlade.sever(p, target, BladeOfFateBlade.Cut.BONDS, sl);
        h.assertTrue(!Marionette.isMarionette(servant) && BladeOfFateBlade.isAlone(target) && Support.blocked(servant, target), "It stands alone");

        FateThreads.gather(p, target, 2);
        target.setTarget(servant);
        BladeOfFateBlade.sever(p, target, BladeOfFateBlade.Cut.FUTURE, sl);
        h.assertTrue(AbilityLock.isLocked(target) && target.getTarget() == null, "It has no plans any more");

        FateThreads.gather(p, target, 9);
        BladeOfFateBlade.sever(p, target, BladeOfFateBlade.Cut.LIFE, sl);
        h.assertTrue(!target.isAlive(), "And no life");
        h.succeed();
    }

    private static void finalJudgement(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        h.assertTrue(cast(p, "final_judgement") == AbilityWheel.Result.REFUSED, "Nobody to judge");
        Husk held = husk(h, 1.5, 2.5, 2000), free = husk(h, 0.5, 2.5, 100), weak = husk(h, 2.5, 2.5, 100);
        FateThreads.gather(p, held, 2);
        h.assertTrue(BladeOfFateJudgement.judged(p, h.getLevel()).size() == 1, "Only whom they hold");
        weak.setHealth(30);
        BladeOfFateJudgement.judge(p, new BladeOfFateJudgement.Judged(weak, 9, true));
        h.assertTrue(!weak.isAlive(), "Held completely and nearly over: it ends");
        h.assertTrue(cast(p, "final_judgement") == AbilityWheel.Result.DONE && FateThreads.count(p, held) == 0, "Every thread is used");
        h.runAfterDelay(BladeOfFateJudgement.JUDGEMENT_FIRST + BladeOfFateJudgement.JUDGEMENT_FALL + 5, () -> {
            h.assertTrue(held.isAlive() && held.getMaxHealth() - held.getHealth() > 150 && held.getMaxHealth() - held.getHealth() < 300, "The blade falls: " + held.getHealth());
            h.assertTrue(free.getHealth() == 100, "On nobody else");
            h.succeed();
        });
    }

    private static void river(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        ServerLevel sl = h.getLevel();
        Husk enemy = husk(h, 1.5, 1.5, 100);
        h.assertTrue(!BladeOfFateJudgement.riverRuns(p), "No river yet");
        BladeOfFateJudgement.river(p, p.position(), 2, sl);
        h.assertTrue(BladeOfFateJudgement.riverRuns(p) && FateThreads.count(p, enemy) == 1, "It gathers at once");
        enemy.setDeltaMovement(Vec3.ZERO);
        BladeOfFateJudgement.push(enemy, new Vec3(1, 0, 0));
        h.assertTrue(Math.abs(enemy.getDeltaMovement().x - BladeOfFateJudgement.CURRENT) < 1.0E-6, "And carries them along");
        p.invulnerableTime = 0;
        p.hurt(sl.damageSources().generic(), 1000);
        h.assertTrue(p.isAlive() && p.getHealth() == BladeOfFateJudgement.HALF_A_HEART, "They do not die in it: " + p.getHealth());
        h.assertTrue(!BladeOfFateJudgement.keptAlive(p, sl.damageSources().generic()), "Not twice in 3 seconds");
        h.assertTrue(!BladeOfFateJudgement.keptAlive(enemy, sl.damageSources().generic()), "Enemies do");
        h.assertTrue(cast(p, "river_of_fate") == AbilityWheel.Result.FREE && !BladeOfFateJudgement.riverRuns(p), "Ended by hand");
        h.succeed();
    }

    private static void eternalEdict(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        ServerLevel sl = h.getLevel();
        h.assertTrue(cast(p, "eternal_edict") == AbilityWheel.Result.REFUSED, "Nobody whose end could be named");
        Husk husk = husk(h, 1.5, 2.5, 100), other = husk(h, 0.5, 2.5, 100);
        BladeOfFateJudgement.speak(p, husk, BladeOfFateJudgement.End.DEATH);
        BladeOfFateJudgement.tick(p, sl);
        h.assertTrue(husk.isAlive() && BladeOfFateJudgement.takeBack(p, null) && !BladeOfFateJudgement.takeBack(p, null), "Taken back, once");
        BladeOfFateJudgement.speak(p, other, BladeOfFateJudgement.End.DEATH);
        BladeOfFateJudgement.comes(p, other, BladeOfFateJudgement.End.DEATH);
        h.assertTrue(!other.isAlive() && !BladeOfFateJudgement.takeBack(p, null), "It dies, and nothing more is on its way");

        BladeOfFateJudgement.comes(p, husk, BladeOfFateJudgement.End.SLEEP);
        h.assertTrue(Slumber.kind(husk) == Slumber.Kind.ETERNAL, "It sleeps");
        Slumber.wake(husk);
        BladeOfFateJudgement.comes(p, husk, BladeOfFateJudgement.End.EXILE);
        h.assertTrue(Exile.isExiled(husk), "It leaves");
        Exile.bringBack(husk);
        BladeOfFateJudgement.comes(p, husk, BladeOfFateJudgement.End.SERVICE);
        h.assertTrue(HelpingHand.isHelping(husk, p), "It serves");
        BladeOfFateJudgement.comes(p, husk, BladeOfFateJudgement.End.DEATH);
        h.assertTrue(husk.isAlive(), "No friend is struck");
        HelpingHand.end(husk);

        husk.setHealth(20);
        BladeOfFateJudgement.comes(p, husk, BladeOfFateJudgement.End.FORGIVEN);
        h.assertTrue(husk.getHealth() == 100 && BladeOfFateJudgement.atPeace(p, husk) && Spells.isFriend(p, husk), "Forgiven");
        husk.hurt(sl.damageSources().playerAttack(p), 1);
        h.assertTrue(!BladeOfFateJudgement.atPeace(p, husk), "Until they strike it");
        h.succeed();
    }

    private static void eternalLife(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        ServerLevel sl = h.getLevel();
        Husk alive = husk(h, 1.5, 2.5, 100);
        h.assertTrue(BladeOfFateJudgement.isALife(p, alive) && !BladeOfFateJudgement.isALife(p, p), "A life of someone else");
        p.setHealth(0.5f);
        h.assertTrue(!BladeOfFateJudgement.diedNot(p, sl.damageSources().generic(), 3, sl), "Too few lives");
        h.assertTrue(!BladeOfFateJudgement.diedNot(p, sl.damageSources().genericKill(), 99, sl), "Not /kill");
        h.assertTrue(BladeOfFateJudgement.diedNot(p, sl.damageSources().generic(), 4, sl) && BladeOfFateJudgement.isReturning(p), "The river takes them");
        h.assertTrue(Exile.isExiled(p) || Invulnerable.isGranted(p), "Nothing reaches them there");
        BladeOfFateJudgement.comeBack(p, sl);
        h.assertTrue(p.isAlive() && !BladeOfFateJudgement.isReturning(p) && !Exile.isExiled(p) && !Invulnerable.isGranted(p), "They step out of it");
        h.assertTrue(p.getHealth() >= p.getMaxHealth() / 2 - 0.01f, "With half their health: " + p.getHealth());
        h.assertTrue(BladeOfFateJudgement.step(p) == 1 && !BladeOfFateJudgement.diedNot(p, sl.damageSources().generic(), 7, sl), "The next time it needs more");
        h.succeed();
    }

    private static void passives(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        ServerLevel sl = h.getLevel();
        ServerPlayer worshipper = player(h, 9);
        h.assertTrue(BladeOfFatePassives.answerPrayer(p, worshipper) && worshipper.hasEffect(MobEffects.REGENERATION), "A prayer is answered");

        SoulCore.setSequence(p, 2);
        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 200, 0));
        h.assertTrue(!p.hasEffect(MobEffects.BLINDNESS), "Nothing blinds the eyeless");
        Husk husk = husk(h, 1.5, 2.5, 140);
        husk.setInvisible(true);
        h.assertTrue(BladeOfFatePassives.byThreads(p, sl).contains(husk), "They see by the threads");
        husk.setInvisible(false);

        husk.getAttribute(Attributes.ARMOR).setBaseValue(20);
        float plain = loses(husk, () -> husk.hurt(sl.damageSources().playerAttack(p), 20));
        h.assertTrue(FateThreads.count(p, husk) == 0, "A plain blow");
        SoulCore.setSequence(p, 1);
        float severing = loses(husk, () -> husk.hurt(sl.damageSources().playerAttack(p), 20));
        h.assertTrue(severing > plain + 0.5f && FateThreads.count(p, husk) == 1, "A severing blow: " + plain + ", " + severing);
        loses(husk, () -> husk.hurt(sl.damageSources().playerAttack(p), 20));
        h.assertTrue(FateThreads.count(p, husk) == 1, "One thread a second");
        h.succeed();
    }
}
