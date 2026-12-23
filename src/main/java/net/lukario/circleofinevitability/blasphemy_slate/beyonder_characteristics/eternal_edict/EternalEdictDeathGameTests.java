package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.FalseBody;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Support;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.DamageLink;
import net.lukario.circleofinevitability.status.DeathWard;
import net.lukario.circleofinevitability.status.DeclaredDead;
import net.lukario.circleofinevitability.status.FateThreads;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Marks;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.Taunt;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.lukario.circleofinevitability.status.Unreadable;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Key 5 and the passives of Sequence 5 and 4 of the Eternal Edict Pathway, FalseBody and DeclaredDead. Run: ./gradlew runGameTestServer -PonlyTests=blade_of_fate_* */
public final class EternalEdictDeathGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("blade_of_fate_false_body", () -> EternalEdictDeathGameTests::falseBody);
        FUNCTIONS.register("blade_of_fate_false_body_time", () -> EternalEdictDeathGameTests::falseBodyTime);
        FUNCTIONS.register("blade_of_fate_dead_to_the_world", () -> EternalEdictDeathGameTests::deadToTheWorld);
        FUNCTIONS.register("blade_of_fate_false_death", () -> EternalEdictDeathGameTests::falseDeath);
        FUNCTIONS.register("blade_of_fate_prepared_death", () -> EternalEdictDeathGameTests::preparedDeath);
        FUNCTIONS.register("blade_of_fate_rise_again", () -> EternalEdictDeathGameTests::riseAgain);
        FUNCTIONS.register("blade_of_fate_declared_dead", () -> EternalEdictDeathGameTests::declaredDead);
        FUNCTIONS.register("blade_of_fate_deceased", () -> EternalEdictDeathGameTests::deceased);
        FUNCTIONS.register("blade_of_fate_godhood", () -> EternalEdictDeathGameTests::godhood);
    }

    private EternalEdictDeathGameTests() {}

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
        FateThreads.drop(p);
        FortuneBars.clear(p);
        Misfortune.clear(p);
        DeathWard.disarm(p);
        DeathSaves.endGrace(p);
        Unnoticed.end(p);
        Unreadable.end(p);
        p.removeAllEffects();
        p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        p.setHealth(p.getMaxHealth());
    }

    /** A husk with nothing on its mind and nothing in its hands, strong enough to live through a test. */
    private static Husk husk(GameTestHelper h, double x, double z) {
        Husk husk = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(x, 1, z));
        BeyonderMobs.roll(husk);                                // now, not on its first tick: then it stays what it is
        BeyonderMobs.clear(husk);
        for (InteractionHand hand : InteractionHand.values()) husk.setItemInHand(hand, ItemStack.EMPTY);
        TestKit.health(husk, 100, 100);
        husk.setOnGround(true);
        return husk;
    }

    private static AbilityWheel.Result cast(ServerPlayer p, String key) {
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        return EternalEdict.FALSE_DEATH.cast(p, EternalEdict.FALSE_DEATH.entry(key), true);
    }

    private static void face(ServerPlayer p, LivingEntity at) {
        p.lookAt(EntityAnchorArgument.Anchor.EYES, at.getEyePosition());
    }

    private static void falseBody(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        ServerLevel sl = h.getLevel();
        Husk hunter = husk(h, 1.5, 2.5);
        Taunt.apply(hunter, p, 200);                            // the test world is peaceful: nothing hunts a player by itself
        ItemStack worn = new ItemStack(Items.DIAMOND_CHESTPLATE);
        p.setItemSlot(EquipmentSlot.CHEST, worn);
        List<Object> heard = new ArrayList<>();
        LivingEntity body = FalseBody.leave(p).health(10).draws(8).onDestroyed(heard::add).onEnd((one, why) -> heard.add(why)).at(sl, p.position());
        h.assertTrue(body != null && FalseBody.isFalse(body) && FalseBody.of(p).equals(List.of(body)), "It lies there");
        h.assertTrue(body.getPose() == Pose.SLEEPING && body.getMaxHealth() == 10, "On its back");
        ItemStack look = body.getItemBySlot(EquipmentSlot.CHEST);
        h.assertTrue(look.is(Items.DIAMOND_CHESTPLATE) && look != worn && FalseBody.isCopy(look) && !FalseBody.isCopy(worn), "In the look of their armour");
        h.assertTrue(!sl.addFreshEntity(new ItemEntity(sl, p.getX(), p.getY(), p.getZ(), look.copy())), "Which never becomes an item");
        h.assertTrue(Taunt.targetOf(hunter) == body && hunter.getTarget() == body && FalseBody.drawn(body).equals(List.of(hunter)), "Its hunter goes for it");

        h.assertTrue(!Spells.isEnemy(p, body) && Support.blocked(hunter, body), "Not their enemy, and nobody helps it");
        body.hurt(sl.damageSources().playerAttack(p), 5);
        body.hurt(sl.damageSources().wither(), 5);
        h.assertTrue(body.getHealth() == 10, "Neither its owner nor what clings to it wears it down");
        body.hurt(sl.damageSources().mobAttack(hunter), 6);
        body.heal(6);
        h.assertTrue(body.getHealth() <= 4.01f && body.isAlive(), "Its hunter does, and nothing heals it: " + body.getHealth());
        body.invulnerableTime = 0;
        body.hurt(sl.damageSources().mobAttack(hunter), 60);
        h.assertTrue(heard.equals(List.of(hunter, FalseBody.End.DESTROYED)) && body.isRemoved(), "Destroyed, told once: " + heard);
        h.assertTrue(FalseBody.of(p).isEmpty() && !Taunt.isTaunted(hunter), "And its hunter is let go");
        h.assertTrue(FalseBody.leave(hunter).at(sl, p.position()) == null, "A mob leaves none");

        heard.clear();
        Taunt.apply(hunter, p, 200);
        LivingEntity first = FalseBody.leave(p).draws(8).onEnd((one, why) -> heard.add(why)).at(sl, p.position());
        hunter.hurt(sl.damageSources().playerAttack(p), 1);
        h.assertTrue(Taunt.targetOf(hunter) != first, "Whom they strike knows better");
        LivingEntity second = FalseBody.leave(p).onEnd((one, why) -> heard.add(why)).at(sl, p.position());
        h.assertTrue(heard.equals(List.of(FalseBody.End.REPLACED)) && FalseBody.of(p).equals(List.of(second)), "One at a time: " + heard);
        FalseBody.endAll(p);
        h.assertTrue(heard.getLast() == FalseBody.End.ENDED && FalseBody.of(p).isEmpty(), "Gone when told");
        h.succeed();
    }

    private static void falseBodyTime(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        List<Object> heard = new ArrayList<>();
        FalseBody.leave(p).lasts(5).onEnd((one, why) -> heard.add(why)).at(h.getLevel(), p.position());
        h.runAfterDelay(10, () -> {
            h.assertTrue(heard.equals(List.of(FalseBody.End.TIME)) && FalseBody.of(p).isEmpty(), "Its time ran out: " + heard);
            h.succeed();
        });
    }

    private static void deadToTheWorld(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        ServerLevel sl = h.getLevel();
        Husk target = husk(h, 1.5, 2.5), servant = husk(h, 0.5, 2.5), wild = husk(h, 2.5, 2.5);
        h.assertTrue(Marionette.control(servant, target, 400), "It has a servant");
        target.setHealth(50);
        target.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 400, 0));
        wild.setTarget(target);
        List<Boolean> heard = new ArrayList<>();
        DeclaredDead.addListener((one, begins) -> {
            if (one == target) heard.add(begins);
        });

        h.assertTrue(DeclaredDead.apply(p, target, 300) && DeclaredDead.ticksLeft(target) == 300 && heard.equals(List.of(true)), "Declared");
        target.heal(20);
        target.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0));
        h.assertTrue(target.getHealth() == 50 && target.getActiveEffects().isEmpty(), "No healing, no blessings");
        h.assertTrue(Support.blocked(wild, target), "No help");
        h.assertTrue(wild.getTarget() == null, "Nobody hunts it");
        wild.setTarget(target);
        h.assertTrue(wild.getTarget() == null, "Nor begins to");
        h.assertTrue(DeclaredDead.standsDown(servant) && Marionette.isMarionetteOf(servant, target), "Its servant stands down, and is still its own");
        float before = wild.getHealth();
        wild.hurt(sl.damageSources().mobAttack(servant), 10);
        h.assertTrue(wild.getHealth() == before, "It fights for nobody");
        wild.hurt(sl.damageSources().mobAttack(target), 10);
        float weak = before - wild.getHealth();
        DeclaredDead.end(target);
        wild.setHealth(before);
        wild.invulnerableTime = 0;
        wild.hurt(sl.damageSources().mobAttack(target), 10);
        h.assertTrue(Math.abs(weak - (before - wild.getHealth()) * 0.7f) < 0.05f, "Weaker blows: " + weak);
        target.heal(20);
        h.assertTrue(target.getHealth() == 70 && !DeclaredDead.standsDown(servant) && heard.equals(List.of(true, false)), "Alive again");

        TestKit.health(target, 2000, 2000);
        DeclaredDead.apply(target, 300);
        h.assertTrue(DeclaredDead.ticksLeft(target) == 150, "Shorter on a boss: " + DeclaredDead.ticksLeft(target));
        DeclaredDead.end(target);
        h.succeed();
    }

    private static void falseDeath(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        ServerLevel sl = h.getLevel();
        Husk enemy = husk(h, 1.5, 2.5);
        Taunt.apply(enemy, p, 400);
        p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 200, 1));
        FortuneBars.set(p, FortuneBars.Bar.MISFORTUNE, 3);      // (a mock player counts as creative: no curse is laid on it)
        FortuneBars.set(p, FortuneBars.Bar.HEX, 40);
        Marks.add(p, enemy, "test_curse", 2, 5, 200);
        Marks.add(p, p, "test_own", 2, 5, 200);
        DamageLink.share(List.of(p, enemy), 0.5f, 200, null);
        FateThreads.gather(enemy, p, 1);
        h.assertTrue(cast(p, "false_death") == AbilityWheel.Result.DONE && FalseBody.of(p).size() == 1, "They drop dead");
        LivingEntity body = FalseBody.of(p).getFirst();
        h.assertTrue(!p.hasEffect(MobEffects.SLOWNESS) && body.hasEffect(MobEffects.SLOWNESS), "The harm falls onto the body");
        h.assertTrue(Misfortune.level(p) == 0 && Misfortune.level(body) > 0, "The ill luck too");
        h.assertTrue(FortuneBars.get(p, FortuneBars.Bar.HEX) == 0 && FortuneBars.get(body, FortuneBars.Bar.HEX) >= 40, "And the Hex");
        h.assertTrue(Marks.count(p, enemy, "test_curse") == 0 && Marks.count(body, enemy, "test_curse") == 2, "And the marks");
        h.assertTrue(Marks.count(p, p, "test_own") == 2, "But not their own");
        h.assertTrue(!DamageLink.isShared(p) && FateThreads.count(enemy, p) == 0, "Nothing is tied to them");
        h.assertTrue(Unnoticed.isUnnoticed(p) && p.hasEffect(MobEffects.SPEED) && enemy.getTarget() == body, "They walk away, and the body is hunted");

        body.hurt(sl.damageSources().mobAttack(enemy), 1000);
        h.assertTrue(FalseBody.of(p).isEmpty() && LoseTrack.ignoring(enemy, p), "Whoever destroys it believes them dead");
        enemy.hurt(sl.damageSources().playerAttack(p), 1);
        EternalEdictDeath.tick(p, sl);
        h.assertTrue(!Unnoticed.isUnnoticed(p) && !p.hasEffect(MobEffects.SPEED), "A blow shows them again");
        h.assertTrue(!LoseTrack.ignoring(enemy, p), "And proves them alive");
        Marks.clear(p, p, "test_own");
        h.succeed();
    }

    private static void preparedDeath(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        ServerLevel sl = h.getLevel();
        Husk held = husk(h, 1.5, 2.5);
        h.assertTrue(cast(p, "prepared_death") == AbilityWheel.Result.DONE && EternalEdictDeath.preparedTicks(p) == EternalEdictDeath.PREPARED_TICKS, "Arranged");
        h.assertTrue(cast(p, "prepared_death") == AbilityWheel.Result.REFUSED, "Once is enough");
        FateThreads.gather(p, held, 2);
        DeathWard.arm(p, 200, 0.5f, null);
        kill(p, sl);
        h.assertTrue(p.isAlive() && !DeathWard.isArmed(p) && EternalEdictDeath.preparedTicks(p) > 0, "Another ward goes first");
        p.getPersistentData().remove("circle_of_inevitability_death_ward_grace");
        kill(p, sl);
        h.assertTrue(p.isAlive() && Math.abs(p.getHealth() - p.getMaxHealth() / 3) < 0.6f, "Then a false them dies: " + p.getHealth());
        h.assertTrue(FalseBody.of(p).size() == 1 && EternalEdictDeath.preparedTicks(p) == 0, "The body lies there, and it is used up");
        h.assertTrue(Unnoticed.isUnnoticed(p) && FateThreads.count(p, held) == 2, "Unseen, every thread still in hand");
        h.assertTrue(DeathSaves.inGrace(p), "The rest of the volley does not land");

        cast(p, "prepared_death");
        EternalEdictDeath.clearState(p);
        h.assertTrue(EternalEdictDeath.preparedTicks(p) == 0 && FalseBody.of(p).isEmpty(), "Nothing is left over");
        h.succeed();
    }

    private static void kill(ServerPlayer p, ServerLevel sl) {
        p.invulnerableTime = 0;
        p.hurt(sl.damageSources().generic(), 1000);
    }

    private static void riseAgain(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        ServerLevel sl = h.getLevel();
        h.assertTrue(cast(p, "rise_again") == AbilityWheel.Result.REFUSED, "There is no body");
        Husk enemy = husk(h, 1.5, 2.5);
        Vec3 lies = p.position();
        cast(p, "false_death");
        p.setPos(lies.x + 1, lies.y, lies.z + 1);
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 0));
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0));
        h.assertTrue(cast(p, "rise_again") == AbilityWheel.Result.DONE && p.position().distanceTo(lies) < 1.5, "Back in the body: " + p.position().distanceTo(lies));
        h.assertTrue(FalseBody.of(p).isEmpty() && !p.hasEffect(MobEffects.WEAKNESS), "It is theirs again, and clean");
        h.assertTrue(enemy.getHealth() < 100 && Fear.isAfraid(enemy), "The dead rise: " + enemy.getHealth());
        h.succeed();
    }

    private static void declaredDead(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        p.setXRot(-90);
        h.assertTrue(cast(p, "declared_dead") == AbilityWheel.Result.REFUSED, "Nobody to declare");
        Husk husk = husk(h, 1.5, 2.5);
        face(p, husk);
        h.assertTrue(cast(p, "declared_dead") == AbilityWheel.Result.DONE && DeclaredDead.isDeclared(husk), "Dead to the world");
        DeclaredDead.end(husk);
        h.succeed();
    }

    private static void deceased(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        Husk undead = husk(h, 1.5, 2.5), kin = husk(h, 2.5, 2.5), one = husk(h, 0.5, 2.5);
        h.assertTrue(!EternalEdictPassives.leavesDeadAlone(undead, p), "Not yet");
        SoulCore.setSequence(p, 5);
        h.assertTrue(EternalEdictPassives.leavesDeadAlone(undead, p), "One of their kind");
        BeyonderMobs.make(one, EternalEdict.PATHWAY, 5);
        undead.setTarget(one);
        h.assertTrue(undead.getTarget() == null, "So is a mob of the Pathway");
        undead.hurt(h.getLevel().damageSources().playerAttack(p), 1);
        h.assertTrue(!EternalEdictPassives.leavesDeadAlone(undead, p) && !EternalEdictPassives.leavesDeadAlone(kin, p), "Until they strike, and its kin sees it");
        undead.setTarget(one);
        h.assertTrue(undead.getTarget() == null, "It holds that against nobody else");
        Provoked.by(undead, one);
        undead.setTarget(one);
        h.assertTrue(undead.getTarget() == one, "Provoked by that one, it fights");
        h.succeed();
    }

    private static void godhood(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        ServerLevel sl = h.getLevel();
        p.setAirSupply(10);
        EternalEdictPassives.deceased(p);
        h.assertTrue(p.getAirSupply() == p.getMaxAirSupply() && Unreadable.range(p) == EternalEdictPassives.SEARCHED_FROM, "No air needed, no far search");
        float health = p.getHealth();
        p.hurt(sl.damageSources().drown(), 4);
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
        h.assertTrue(p.getHealth() == health && !p.hasEffect(MobEffects.POISON), "Nothing that only kills the living");

        SoulCore.setSequence(p, 4);
        float before = p.getMaxHealth();
        EternalEdictPassives.partialGodhood(p);
        h.assertTrue(p.getMaxHealth() == before + EternalEdictPassives.GODHOOD_HEALTH, "More health: " + p.getMaxHealth());
        SoulCore.setSequence(p, 2);
        EternalEdictPassives.partialGodhood(p);
        h.assertTrue(p.getMaxHealth() == before + 16, "And more: " + p.getMaxHealth());
        SoulCore.setSequence(p, 4);
        h.assertTrue(EternalEdictPassives.isDemigod(p), "Half the Misfortune is laid on them");
        h.assertTrue(Root.scaledTicks(p, RootRestriction.MOVE, 100) == 50, "Half the hold");
        h.succeed();
    }
}
