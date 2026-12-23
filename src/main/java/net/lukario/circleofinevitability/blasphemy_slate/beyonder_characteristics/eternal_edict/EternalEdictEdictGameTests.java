package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict;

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
public final class EternalEdictEdictGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("blade_of_fate_the_blade", () -> EternalEdictEdictGameTests::theBlade);
        FUNCTIONS.register("blade_of_fate_sever", () -> EternalEdictEdictGameTests::sever);
        FUNCTIONS.register("blade_of_fate_final_judgement", () -> EternalEdictEdictGameTests::finalJudgement);
        FUNCTIONS.register("blade_of_fate_river", () -> EternalEdictEdictGameTests::river);
        FUNCTIONS.register("blade_of_fate_eternal_edict", () -> EternalEdictEdictGameTests::eternalEdict);
        FUNCTIONS.register("blade_of_fate_eternal_life", () -> EternalEdictEdictGameTests::eternalLife);
        FUNCTIONS.register("blade_of_fate_highest_passives", () -> EternalEdictEdictGameTests::passives);
    }

    private EternalEdictEdictGameTests() {}

    private static ServerPlayer player(GameTestHelper h, int sequence) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 0.5));
        p.setPos(at.x, at.y, at.z);
        SoulCore.setPathway(p, EternalEdict.PATHWAY);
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
        EternalEdict.clearState(p);
        Timers.kept(p).clear(EternalEdictJudgement.RETURNED);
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
        return EternalEdict.EDICT.cast(p, EternalEdict.EDICT.entry(key), true);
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
        h.assertTrue(cast(p, "the_blade") == AbilityWheel.Result.DONE && EternalEdictBlade.isDrawn(p), "In their hand");
        Husk husk = husk(h, 1.5, 2.5, 140), other = husk(h, 0.5, 2.5, 140);
        husk.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 400, 0));
        DeathWard.arm(husk, 400, 0.5f, null);
        float dealt = EternalEdictBlade.blow(p, husk, 5, 1, sl);
        h.assertTrue(Math.abs(dealt - 30) < 0.01f, "It bites: " + dealt);
        h.assertTrue(!DeathWard.isArmed(husk) && husk.hasEffect(MobEffects.STRENGTH) && FateThreads.count(p, husk) == 1, "One branch cut, one thread gathered");
        EternalEdictBlade.blow(p, husk, 5, 1, sl);
        h.assertTrue(!husk.hasEffect(MobEffects.STRENGTH) && FateThreads.count(p, husk) == 2, "Then the next");

        other.getAttribute(Attributes.ARMOR).setBaseValue(20);
        float soft = loses(other, () -> other.hurt(sl.damageSources().mobAttack(husk), 20));
        float past = loses(other, () -> {
            EternalEdictBlade.pastArmour(other, 0.5f);
            other.hurt(sl.damageSources().mobAttack(husk), 20);
        });
        h.assertTrue(soft < 19 && Math.abs(past - (soft + 20) / 2) < 0.05f, "Half of it goes past armour: " + soft + ", " + past);

        Husk tied = husk(h, 2.5, 2.5, 140);
        EternalEdictHigherMobs.tie(tied, p);
        float whole = p.getHealth();
        Spells.execute(p, tied);
        h.assertTrue(!tied.isAlive() && p.getHealth() == whole, "An execution does not come back along tied fates: " + p.getHealth());

        husk.setHealth(20);
        other.setHealth(10);
        EternalEdictBlade.blow(p, husk, 5, 1, sl);
        EternalEdictBlade.blow(p, other, 5, 1, sl);
        h.assertTrue(cast(p, "the_blade") == AbilityWheel.Result.FREE && !EternalEdictBlade.isDrawn(p), "Put away");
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
        EternalEdictBlade.sever(p, target, EternalEdictBlade.Cut.POWER, sl);
        h.assertTrue(SequenceGap.sequenceOf(target) == 7 && Enfeebled.cut(target) > 0.29f, "Two Sequences lower: " + SequenceGap.sequenceOf(target));
        h.assertTrue(FateThreads.count(p, target) == 0, "Every thread is used");

        target.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 400, 0));
        FortuneBars.set(target, FortuneBars.Bar.LUCK, 50);
        FateThreads.gather(p, target, 4);
        EternalEdictBlade.sever(p, target, EternalEdictBlade.Cut.FORTUNE, sl);
        h.assertTrue(!target.hasEffect(MobEffects.STRENGTH) && FortuneBars.get(target, FortuneBars.Bar.LUCK) == 0 && Misfortune.level(target) >= 2, "No blessing, no luck");
        Misfortune.clear(target);

        h.assertTrue(Marionette.control(servant, target, 400), "It has a servant");
        EternalEdictBlade.sever(p, target, EternalEdictBlade.Cut.BONDS, sl);
        h.assertTrue(!Marionette.isMarionette(servant) && EternalEdictBlade.isAlone(target) && Support.blocked(servant, target), "It stands alone");

        FateThreads.gather(p, target, 2);
        target.setTarget(servant);
        EternalEdictBlade.sever(p, target, EternalEdictBlade.Cut.FUTURE, sl);
        h.assertTrue(AbilityLock.isLocked(target) && target.getTarget() == null, "It has no plans any more");

        FateThreads.gather(p, target, 9);
        EternalEdictBlade.sever(p, target, EternalEdictBlade.Cut.LIFE, sl);
        h.assertTrue(!target.isAlive(), "And no life");
        h.succeed();
    }

    private static void finalJudgement(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        h.assertTrue(cast(p, "final_judgement") == AbilityWheel.Result.REFUSED, "Nobody to judge");
        Husk held = husk(h, 1.5, 2.5, 2000), free = husk(h, 0.5, 2.5, 100), weak = husk(h, 2.5, 2.5, 100);
        FateThreads.gather(p, held, 2);
        h.assertTrue(EternalEdictJudgement.judged(p, h.getLevel()).size() == 1, "Only whom they hold");
        weak.setHealth(30);
        EternalEdictJudgement.judge(p, new EternalEdictJudgement.Judged(weak, 9, true));
        h.assertTrue(!weak.isAlive(), "Held completely and nearly over: it ends");
        h.assertTrue(cast(p, "final_judgement") == AbilityWheel.Result.DONE && FateThreads.count(p, held) == 0, "Every thread is used");
        h.runAfterDelay(EternalEdictJudgement.JUDGEMENT_FIRST + EternalEdictJudgement.JUDGEMENT_FALL + 5, () -> {
            h.assertTrue(held.isAlive() && held.getMaxHealth() - held.getHealth() > 150 && held.getMaxHealth() - held.getHealth() < 300, "The blade falls: " + held.getHealth());
            h.assertTrue(free.getHealth() == 100, "On nobody else");
            h.succeed();
        });
    }

    private static void river(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        ServerLevel sl = h.getLevel();
        Husk enemy = husk(h, 1.5, 1.5, 100);
        h.assertTrue(!EternalEdictJudgement.riverRuns(p), "No river yet");
        EternalEdictJudgement.river(p, p.position(), 2, sl);
        h.assertTrue(EternalEdictJudgement.riverRuns(p) && FateThreads.count(p, enemy) == 1, "It gathers at once");
        enemy.setDeltaMovement(Vec3.ZERO);
        EternalEdictJudgement.push(enemy, new Vec3(1, 0, 0));
        h.assertTrue(Math.abs(enemy.getDeltaMovement().x - EternalEdictJudgement.CURRENT) < 1.0E-6, "And carries them along");
        p.invulnerableTime = 0;
        p.hurt(sl.damageSources().generic(), 1000);
        h.assertTrue(p.isAlive() && p.getHealth() == EternalEdictJudgement.HALF_A_HEART, "They do not die in it: " + p.getHealth());
        h.assertTrue(!EternalEdictJudgement.keptAlive(p, sl.damageSources().generic()), "Not twice in 3 seconds");
        h.assertTrue(!EternalEdictJudgement.keptAlive(enemy, sl.damageSources().generic()), "Enemies do");
        h.assertTrue(cast(p, "river_of_fate") == AbilityWheel.Result.FREE && !EternalEdictJudgement.riverRuns(p), "Ended by hand");
        h.succeed();
    }

    private static void eternalEdict(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        ServerLevel sl = h.getLevel();
        h.assertTrue(cast(p, "eternal_edict") == AbilityWheel.Result.REFUSED, "Nobody whose end could be named");
        Husk husk = husk(h, 1.5, 2.5, 100), other = husk(h, 0.5, 2.5, 100);
        EternalEdictJudgement.speak(p, husk, EternalEdictJudgement.End.DEATH);
        EternalEdictJudgement.tick(p, sl);
        h.assertTrue(husk.isAlive() && EternalEdictJudgement.takeBack(p, null) && !EternalEdictJudgement.takeBack(p, null), "Taken back, once");
        EternalEdictJudgement.speak(p, other, EternalEdictJudgement.End.DEATH);
        EternalEdictJudgement.comes(p, other, EternalEdictJudgement.End.DEATH);
        h.assertTrue(!other.isAlive() && !EternalEdictJudgement.takeBack(p, null), "It dies, and nothing more is on its way");

        EternalEdictJudgement.comes(p, husk, EternalEdictJudgement.End.SLEEP);
        h.assertTrue(Slumber.kind(husk) == Slumber.Kind.ETERNAL, "It sleeps");
        Slumber.wake(husk);
        EternalEdictJudgement.comes(p, husk, EternalEdictJudgement.End.EXILE);
        h.assertTrue(Exile.isExiled(husk), "It leaves");
        Exile.bringBack(husk);
        EternalEdictJudgement.comes(p, husk, EternalEdictJudgement.End.SERVICE);
        h.assertTrue(HelpingHand.isHelping(husk, p), "It serves");
        EternalEdictJudgement.comes(p, husk, EternalEdictJudgement.End.DEATH);
        h.assertTrue(husk.isAlive(), "No friend is struck");
        HelpingHand.end(husk);

        husk.setHealth(20);
        EternalEdictJudgement.comes(p, husk, EternalEdictJudgement.End.FORGIVEN);
        h.assertTrue(husk.getHealth() == 100 && EternalEdictJudgement.atPeace(p, husk) && Spells.isFriend(p, husk), "Forgiven");
        husk.hurt(sl.damageSources().playerAttack(p), 1);
        h.assertTrue(!EternalEdictJudgement.atPeace(p, husk), "Until they strike it");
        h.succeed();
    }

    private static void eternalLife(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        ServerLevel sl = h.getLevel();
        Husk alive = husk(h, 1.5, 2.5, 100);
        h.assertTrue(EternalEdictJudgement.isALife(p, alive) && !EternalEdictJudgement.isALife(p, p), "A life of someone else");
        p.setHealth(0.5f);
        h.assertTrue(!EternalEdictJudgement.diedNot(p, sl.damageSources().generic(), 3, sl), "Too few lives");
        h.assertTrue(!EternalEdictJudgement.diedNot(p, sl.damageSources().genericKill(), 99, sl), "Not /kill");
        h.assertTrue(EternalEdictJudgement.diedNot(p, sl.damageSources().generic(), 4, sl) && EternalEdictJudgement.isReturning(p), "The river takes them");
        h.assertTrue(Exile.isExiled(p) || Invulnerable.isGranted(p), "Nothing reaches them there");
        EternalEdictJudgement.comeBack(p, sl);
        h.assertTrue(p.isAlive() && !EternalEdictJudgement.isReturning(p) && !Exile.isExiled(p) && !Invulnerable.isGranted(p), "They step out of it");
        h.assertTrue(p.getHealth() >= p.getMaxHealth() / 2 - 0.01f, "With half their health: " + p.getHealth());
        h.assertTrue(EternalEdictJudgement.step(p) == 1 && !EternalEdictJudgement.diedNot(p, sl.damageSources().generic(), 7, sl), "The next time it needs more");
        h.succeed();
    }

    private static void passives(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        ServerLevel sl = h.getLevel();
        ServerPlayer worshipper = player(h, 9);
        h.assertTrue(EternalEdictPassives.answerPrayer(p, worshipper) && worshipper.hasEffect(MobEffects.REGENERATION), "A prayer is answered");

        SoulCore.setSequence(p, 2);
        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 200, 0));
        h.assertTrue(!p.hasEffect(MobEffects.BLINDNESS), "Nothing blinds the eyeless");
        Husk husk = husk(h, 1.5, 2.5, 140);
        husk.setInvisible(true);
        h.assertTrue(EternalEdictPassives.byThreads(p, sl).contains(husk), "They see by the threads");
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
