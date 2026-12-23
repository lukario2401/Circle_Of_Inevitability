package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Likeness;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.DamageLink;
import net.lukario.circleofinevitability.status.Misfortune;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/** Divide, Reservoir and the ways not to die of the Second Law Pathway. Run: ./gradlew runGameTestServer -PonlyTests=second_law_bodies_* */
public final class SecondLawBodiesGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    private static final int GROWN = SecondLawBodies.GROW_TICKS + 3;

    static {
        FUNCTIONS.register("second_law_bodies_copy", () -> SecondLawBodiesGameTests::copy);
        FUNCTIONS.register("second_law_bodies_avatar", () -> SecondLawBodiesGameTests::avatar);
        FUNCTIONS.register("second_law_bodies_shared", () -> SecondLawBodiesGameTests::shared);
        FUNCTIONS.register("second_law_bodies_reservoir", () -> SecondLawBodiesGameTests::reservoir);
        FUNCTIONS.register("second_law_bodies_death_order", () -> SecondLawBodiesGameTests::deathOrder);
    }

    private SecondLawBodiesGameTests() {}

    private static ServerPlayer player(GameTestHelper h, int sequence, int colonies) {
        ServerPlayer p = TestKit.player(h).namePrefix("bodies-").leaveOnCleanup().spawn();
        SoulCore.setPathway(p, SecondLaw.PATHWAY);
        SoulCore.setSequence(p, sequence);
        SecondLaw.clearState(p);
        Colonies.spendAll(p);
        Colonies.add(p, colonies);
        p.setHealth(p.getMaxHealth());
        h.addCleanup(ok -> {
            for (Case c : Cases.all(p)) Cases.end(c, Cases.End.GONE);
            SecondLawBodies.endAll(p);
            SecondLaw.clearState(p);
        });
        return p;
    }

    private static Husk husk(GameTestHelper h, double x, double z) {
        Husk husk = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(x, 1, z));
        BeyonderMobs.roll(husk);
        BeyonderMobs.clear(husk);
        TestKit.health(husk, 100, 100);
        return husk;
    }

    private static AbilityWheel.Result cast(ServerPlayer p, String key) {
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        return SecondLaw.PUTRID_BODY.cast(p, SecondLaw.PUTRID_BODY.entry(key), true);
    }

    private static LivingEntity only(GameTestHelper h, ServerPlayer p) {
        List<LivingEntity> all = SecondLawBodies.avatars(p);
        h.assertTrue(all.size() == 1, "One other body stands: " + all.size());
        ((Mob) all.getFirst()).setNoAi(true);
        return all.getFirst();
    }

    /** Sequence 5: a weak one for a minute, its Colonies locked, a fifth of the caster missing. Killed, both are lost for now. */
    private static void copy(GameTestHelper h) {
        ServerPlayer p = player(h, 5, 9);
        float full = p.getMaxHealth();
        h.assertTrue(cast(p, "divide") == AbilityWheel.Result.REFUSED, "Too few Colonies");
        Colonies.add(p, 11);
        h.assertTrue(cast(p, "divide") == AbilityWheel.Result.DONE, "Cast");
        h.assertTrue(Colonies.of(p) == 10 && Colonies.room(p) == 30, "Ten are locked in it: " + Colonies.of(p) + "/" + Colonies.room(p));
        h.assertTrue(TestKit.near(p.getMaxHealth(), full * 0.8f), "A fifth is missing: " + p.getMaxHealth());
        h.assertTrue(cast(p, "divide") == AbilityWheel.Result.REFUSED, "One at a time");
        h.runAfterDelay(GROWN, () -> {
            LivingEntity body = only(h, p);
            h.assertTrue(TestKit.near(body.getMaxHealth(), full * SecondLawBodies.COPY_HEALTH), "40% of their health: " + body.getMaxHealth());
            h.assertTrue(SecondLawBodies.isAvatarOf(body, p) && Spells.isFriend(p, body) && Likeness.faceOf(body) != null, "It is them, to everyone");
            Husk husk = husk(h, 1.5, 2.5);
            h.assertTrue(Cases.infect(husk, body, true) && Cases.of(husk, p) != null, "What it infects has their Strain");
            int before = Colonies.of(p);
            Spells.strike(husk, body, 1000);
            h.assertTrue(SecondLawBodies.avatars(p).isEmpty() && body.isRemoved(), "Dead");
            h.assertTrue(Colonies.of(p) == before && Colonies.room(p) == 40, "What it was made of is lost, the room is not: " + Colonies.of(p));
            h.assertTrue(cast(p, "divide") == AbilityWheel.Result.REFUSED, "Not before that part has grown back");
            h.succeed();
        });
    }

    /** Sequence 4: all of them, no time limit. They trade places, and it can come home with its Colonies. */
    private static void avatar(GameTestHelper h) {
        ServerPlayer p = player(h, 4, 30);
        h.assertTrue(cast(p, "divide") == AbilityWheel.Result.DONE, "Cast");
        h.runAfterDelay(GROWN, () -> {
            LivingEntity body = only(h, p);
            h.assertTrue(TestKit.near(body.getMaxHealth(), p.getMaxHealth()), "Their full health: " + body.getMaxHealth());
            h.assertTrue(SecondLaw.isSecondLaw(body, 4), "And their Sequence");
            Vec3 mine = p.position(), its = body.position();
            p.lookAt(EntityAnchorArgument.Anchor.EYES, body.getEyePosition());
            h.assertTrue(cast(p, "divide") == AbilityWheel.Result.DONE, "Trade places");
            h.assertTrue(p.position().distanceTo(its) < 0.1 && body.position().distanceTo(mine) < 0.1, "Each where the other was");
            h.assertTrue(Colonies.of(p) == 20, "That costs no Colonies");
            SecondLawBodies.allComeBack(p);
            h.assertTrue(SecondLawBodies.avatars(p).isEmpty() && Colonies.of(p) == 30, "Home again: " + Colonies.of(p));
            h.succeed();
        });
    }

    /** A blow finds one body. A damage link or a curse finds all of them. */
    private static void shared(GameTestHelper h) {
        ServerPlayer p = player(h, 4, 30);
        ServerLevel sl = h.getLevel();
        cast(p, "divide");
        h.runAfterDelay(GROWN, () -> {
            LivingEntity body = only(h, p);
            Husk husk = husk(h, 1.5, 2.5);
            float health = p.getHealth();
            body.hurt(sl.damageSources().magic(), 4);
            h.assertTrue(p.getHealth() == health, "A blow on one does nothing to the other");
            DamageLink.share(List.of(body, husk), 1, 100, null);
            body.invulnerableTime = 0;
            body.hurt(sl.damageSources().magic(), 4);
            h.assertTrue(p.getHealth() < health, "A shared pain finds every body: " + p.getHealth());
            DamageLink.unshare(body);
            SecondLawBodies.spreadCurses(p);
            Misfortune.add(body, (Player) null, 3, 3, 200);
            SecondLawBodies.spreadCurses(p);
            int level = Misfortune.level(p);
            Misfortune.clear(p);
            SecondLawBodies.spreadCurses(p);
            int after = Misfortune.level(p);
            h.assertTrue(level > 0, "So does a curse: " + level);
            h.assertTrue(after == 0, "One that is cured stays cured: " + after);
            h.succeed();
        });
    }

    /** Only in someone ill, and a cure washes it out. */
    private static void reservoir(GameTestHelper h) {
        ServerPlayer p = player(h, 5, 20);
        Husk husk = husk(h, 1.5, 2.5);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, husk.getEyePosition());
        h.assertTrue(cast(p, "reservoir") == AbilityWheel.Result.REFUSED, "It is not ill");
        Cases.infect(husk, p, true);
        h.assertTrue(cast(p, "reservoir") == AbilityWheel.Result.DONE && SecondLawBodies.reservoirOf(p) == husk, "Hidden in it");
        Cases.end(Cases.of(husk, p), Cases.End.OVER);
        h.assertTrue(SecondLawBodies.reservoirOf(p) == husk, "It outlasts the disease");
        Spells.cleanse(husk);
        h.assertTrue(SecondLawBodies.reservoirOf(p) == null, "But no cleansing");
        h.succeed();
    }

    /** Embodiment, an Avatar, a Reservoir, any carrier: one for each killing blow, in this order. Never against /kill. */
    private static void deathOrder(GameTestHelper h) {
        ServerPlayer p = player(h, 0, 90);
        ServerLevel sl = h.getLevel();
        cast(p, "divide");
        h.runAfterDelay(GROWN, () -> {
            LivingEntity body = only(h, p);
            Husk host = husk(h, 0.5, 2.5), carrier = husk(h, 2.5, 2.5);
            Cases.infect(host, p, true);
            Cases.infect(carrier, p, true);
            SecondLawBodies.hide(p, host, sl);
            DamageSource blow = sl.damageSources().generic();
            h.assertFalse(SecondLawBodies.cheatsDeath(p, sl.damageSources().genericKill()), "Nobody killed them: nothing saves them");
            int before = Colonies.of(p);
            h.assertTrue(SecondLawBodies.cheatsDeath(p, blow) && Colonies.of(p) == before - SecondLawBodies.EMBODIMENT_COLONIES, "1 Embodiment");
            h.assertTrue(body.isAlive(), "And nothing else");
            Vec3 its = body.position();
            h.assertTrue(SecondLawBodies.cheatsDeath(p, blow) && SecondLawBodies.avatars(p).isEmpty() && p.position().distanceTo(its) < 0.5, "2 the Avatar");
            h.assertTrue(host.isAlive(), "And nothing else");
            p.setHealth(1);
            h.assertTrue(SecondLawBodies.cheatsDeath(p, blow) && !host.isAlive() && carrier.isAlive(), "3 the Reservoir");
            h.assertTrue(TestKit.near(p.getHealth(), p.getMaxHealth() / 2), "At half health: " + p.getHealth());
            h.assertTrue(Colonies.of(p) >= SecondLawBodies.VIRUS_COLONIES, "Enough left: " + Colonies.of(p));
            h.assertTrue(SecondLawBodies.cheatsDeath(p, blow) && !carrier.isAlive(), "4 whoever carries the Strain");
            h.assertTrue(Colonies.of(p) < SecondLawBodies.EMBODIMENT_COLONIES, "It took them all: " + Colonies.of(p));
            h.assertFalse(SecondLawBodies.cheatsDeath(p, blow), "Now they die like anyone else");
            h.succeed();
        });
    }
}
