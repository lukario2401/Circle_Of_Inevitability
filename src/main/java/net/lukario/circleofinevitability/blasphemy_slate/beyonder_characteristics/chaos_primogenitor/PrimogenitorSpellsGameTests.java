package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Captives;
import net.lukario.circleofinevitability.combat.HeldActions;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Bleeding;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Corrosion;
import net.lukario.circleofinevitability.status.Decay;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Marks;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.Seal;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/** Key 3 of the Chaos Primogenitor Pathway and combat/Captives. */
public final class PrimogenitorSpellsGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("chaos_primogenitor_circle", () -> PrimogenitorSpellsGameTests::circle);
        FUNCTIONS.register("chaos_primogenitor_lands", () -> PrimogenitorSpellsGameTests::lands);
        FUNCTIONS.register("chaos_primogenitor_small_lands", () -> PrimogenitorSpellsGameTests::smallLands);
        FUNCTIONS.register("chaos_primogenitor_traversal", () -> PrimogenitorSpellsGameTests::traversal);
        FUNCTIONS.register("chaos_primogenitor_blood_spirit", () -> PrimogenitorSpellsGameTests::bloodSpirit);
        FUNCTIONS.register("chaos_primogenitor_blood_armour", () -> PrimogenitorSpellsGameTests::bloodArmour);
        FUNCTIONS.register("chaos_primogenitor_life_burning", () -> PrimogenitorSpellsGameTests::lifeBurning);
        FUNCTIONS.register("chaos_primogenitor_evil_word", () -> PrimogenitorSpellsGameTests::evilWord);
        FUNCTIONS.register("chaos_primogenitor_black_flame", () -> PrimogenitorSpellsGameTests::blackFlame);
        FUNCTIONS.register("chaos_primogenitor_new_life", () -> PrimogenitorSpellsGameTests::newLife);
        FUNCTIONS.register("chaos_primogenitor_command_evil", () -> PrimogenitorSpellsGameTests::commandEvil);
    }

    private PrimogenitorSpellsGameTests() {}

    private static ServerPlayer caster(GameTestHelper h, int sequence) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.getAbilities().instabuild = false;
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 0.5));
        p.setPos(at.x, at.y, at.z);
        SoulCore.setPathway(p, ChaosPrimogenitor.PATHWAY);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        p.setHealth(p.getMaxHealth());
        h.addCleanup(ok -> {
            for (PrimogenitorPart part : ChaosPrimogenitor.PARTS) part.leaves(p);
            ChaosPrimogenitor.clearState(p);
            SoulCore.setPathway(p, "none");
            p.discard();
        });
        return p;
    }

    private static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, double x, double z) {
        T mob = h.spawnWithNoFreeWill(type, new Vec3(x, 1, z));
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        mob.setHealth(mob.getMaxHealth());
        return mob;
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < 0.02;
    }

    private static Vec3 middle(GameTestHelper h) {
        return h.absoluteVec(new Vec3(1.5, 1, 1.5));
    }

    /** What steps in stays in, a player never does; three at most, and one drawn over another is refused. */
    private static void circle(GameTestHelper h) {
        ServerPlayer p = caster(h, 7);
        ServerLevel sl = h.getLevel();
        Mob cow = mob(h, EntityTypes.COW, 1.5, 1.5);
        Vec3 at = middle(h);
        h.assertTrue(PrimogenitorLands.drawCircle(p, at, sl), "It is drawn");
        h.assertTrue(Captives.isCaptive(cow) && !Captives.isCaptive(p) && PrimogenitorLands.captives(p) == 1, "The cow is a captive, the player is not");
        h.assertTrue(Root.has(cow, RootRestriction.TELEPORT), "It does not teleport out either");
        h.assertFalse(PrimogenitorLands.drawCircle(p, at.add(1, 0, 0), sl), "Not over another one");
        h.assertTrue(PrimogenitorLands.drawCircle(p, at.add(0, 60, 0), sl) && PrimogenitorLands.drawCircle(p, at.add(0, 80, 0), sl), "Three of them");
        h.assertFalse(PrimogenitorLands.drawCircle(p, at.add(0, 100, 0), sl), "And no fourth");
        h.assertTrue(PrimogenitorLands.circles(p).size() == 3 && PrimogenitorLands.circles(p).getFirst().captives() == 1, "All of them are listed");
        cow.setPos(at.add(4, 0, 0));
        h.runAfterDelay(4, () -> {
            h.assertTrue(cow.position().subtract(at).horizontalDistance() <= PrimogenitorLands.CIRCLE_RADIUS, "It is put back: " + cow.position().distanceTo(at));
            Captives.of(p, PrimogenitorLands.CIRCLE).getFirst().close();
            h.assertFalse(Captives.isCaptive(cow) || PrimogenitorLands.captives(p) != 0, "Free again");
            h.succeed();
        });
    }

    /** Awake, the ground is theirs, half again as strong, and drinks the captives. A villager's village knows. */
    private static void lands(GameTestHelper h) {
        ServerPlayer p = caster(h, 7);
        ServerLevel sl = h.getLevel();
        Villager villager = mob(h, EntityTypes.VILLAGER, 1.5, 2);
        PrimogenitorLands.drawCircle(p, middle(h), sl);
        h.assertTrue(villager.getPlayerReputation(p) < 0, "The village does not forgive it");
        h.assertTrue(near(PrimogenitorLands.strength(p), 0.7), "Weaker away from it");
        float health = p.getHealth();
        h.assertTrue(PrimogenitorLands.wake(p, sl) && near(p.getHealth(), health), "Awake, for no blood");
        h.assertTrue(PrimogenitorLands.onGround(p) && near(PrimogenitorLands.strength(p), 1.5), "Their ground");
        h.assertTrue(PrimogenitorLands.isGround(p, middle(h).add(19, 0, 0)) && !PrimogenitorLands.isGround(p, middle(h).add(21, 0, 0)), "20 blocks of it");
        h.runAfterDelay(45, () -> {
            h.assertTrue(villager.getHealth() <= 18 && villager.getHealth() >= 17, "A twentieth of its life a second: " + villager.getHealth());
            h.succeed();
        });
    }

    /** With no circle it costs 4 hearts, never the last two. From Sequence 4 nobody is weaker away from it. */
    private static void smallLands(GameTestHelper h) {
        ServerPlayer p = caster(h, 7);
        ServerLevel sl = h.getLevel();
        p.setHealth(11);
        h.assertFalse(PrimogenitorLands.wake(p, sl), "Not with so little blood");
        p.setHealth(12);
        h.assertTrue(PrimogenitorLands.wake(p, sl) && near(p.getHealth(), 4), "4 hearts: " + p.getHealth());
        h.assertTrue(PrimogenitorLands.isGround(p, p.position().add(9, 0, 0)) && !PrimogenitorLands.isGround(p, p.position().add(11, 0, 0)), "10 blocks of it");
        ChaosPrimogenitor.clearState(p);
        SoulCore.setSequence(p, 4);
        h.assertTrue(!PrimogenitorLands.onGround(p) && near(PrimogenitorLands.strength(p), 1), "Sequence 4 carries it along");
        h.succeed();
    }

    /** The two change places, and whatever held the caster holds nothing. */
    private static void traversal(GameTestHelper h) {
        ServerPlayer p = caster(h, 7);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.5);
        PrimogenitorLands.wake(p, sl);
        Root.apply(p, 200, RootRestriction.EVERYTHING);
        Vec3 from = p.position(), to = husk.position();
        h.assertTrue(PrimogenitorLands.traverse(p, husk, sl) && !Root.has(p, RootRestriction.MOVE), "Gone, and free");
        h.runAfterDelay(PrimogenitorLands.AMONG_SOULS + 3, () -> {
            h.assertTrue(p.position().subtract(to).horizontalDistance() < 1 && husk.position().subtract(from).horizontalDistance() < 1, "Each stands where the other stood: " + p.position().subtract(from) + " " + husk.position().subtract(from) + " " + to.subtract(from));
            h.succeed();
        });
    }

    /** Blood gets up only out of a wound, strikes its own body, and the caster's own costs 2 hearts. */
    private static void bloodSpirit(GameTestHelper h) {
        ServerPlayer p = caster(h, 7);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.5);
        h.assertFalse(PrimogenitorBlood.raiseBlood(p, husk, sl), "It does not bleed");
        Bleeding.apply(husk, p, 20, 0.1f);
        h.assertTrue(PrimogenitorBlood.isOpen(husk), "Whoever bleeds has an open wound");
        Bleeding.remove(husk);
        PrimogenitorBlood.open(p, husk, 100);
        h.assertTrue(PrimogenitorBlood.raiseBlood(p, husk, sl) && PrimogenitorBlood.raiseBlood(p, husk, sl), "Its blood gets up");
        h.assertTrue(PrimogenitorBlood.spirits(p).size() == 1, "One for each body: " + PrimogenitorBlood.spirits(p).size());
        h.assertTrue(Spells.isFriend(p, PrimogenitorBlood.spirits(p).getFirst()), "On the caster's side");
        float before = p.getHealth();
        h.assertTrue(PrimogenitorBlood.raiseOwn(p, husk, sl) != null && near(p.getHealth(), before - 4), "2 hearts for their own");
        p.setHealth(7);
        h.assertTrue(PrimogenitorBlood.raiseOwn(p, husk, sl) == null, "Never the last two");
        husk.setHealth(husk.getMaxHealth());
        h.runAfterDelay(20, () -> {
            h.assertTrue(husk.getHealth() < husk.getMaxHealth(), "They strike it");
            h.succeed();
        });
    }

    /** 5 extra hearts, a quarter less damage, and it bursts when they are gone. */
    private static void bloodArmour(GameTestHelper h) {
        ServerPlayer p = caster(h, 7);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.5);
        PrimogenitorBlood.wearArmour(p, h.getLevel());
        h.assertTrue(near(p.getAbsorptionAmount(), 10), "5 hearts more");
        p.hurtServer(h.getLevel(), p.damageSources().magic(), 8);
        h.assertTrue(near(p.getAbsorptionAmount(), 4), "A quarter less: " + p.getAbsorptionAmount());
        h.assertTrue(near(husk.getHealth(), husk.getMaxHealth()), "It holds");
        p.setAbsorptionAmount(0);
        h.runAfterDelay(3, () -> {
            h.assertTrue(husk.getHealth() < husk.getMaxHealth(), "It has burst");
            h.succeed();
        });
    }

    /** Fire in an open wound only; on oneself 40% more for half a heart a second. */
    private static void lifeBurning(GameTestHelper h) {
        ServerPlayer p = caster(h, 7);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.5);
        h.assertFalse(PrimogenitorBlood.light(p, husk, sl), "No wound, no fire");
        PrimogenitorBlood.open(p, husk, 100);
        h.assertTrue(PrimogenitorBlood.light(p, husk, sl), "It burns");
        float health = p.getHealth(), plain = ChaosPrimogenitor.spell(p, 7);
        h.assertTrue(PrimogenitorBlood.burnOwn(p, sl) && near(p.getHealth(), health - 1), "Half a heart at once");
        h.assertTrue(near(ChaosPrimogenitor.spell(p, 7), plain * 1.4), "40% more");
        h.runAfterDelay(25, () -> {
            h.assertTrue(near(p.getHealth(), health - 2), "And another: " + p.getHealth());
            p.setHealth(4.5f);
            h.runAfterDelay(25, () -> {
                h.assertTrue(PrimogenitorBlood.burning(p) == 1 && near(p.getHealth(), 4.5), "It goes out before the last two hearts");
                h.succeed();
            });
        });
    }

    /** What each word does, and that everyone gets two. */
    private static void evilWord(GameTestHelper h) {
        ServerPlayer p = caster(h, 7), other = caster(h, 7);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.5);
        h.assertTrue(PrimogenitorCurses.WORDS.size() == 5, "Five words");
        h.assertTrue(PrimogenitorCurses.speak(p, sl), "It is heard");
        h.assertTrue(PrimogenitorCurses.laidOn(husk).size() == 2 && PrimogenitorCurses.isCursed(husk), "Two of five");
        PrimogenitorCurses.lay(p, husk, PrimogenitorCurses.word("nosebleed"), sl);
        PrimogenitorCurses.lay(p, husk, PrimogenitorCurses.word("blurred_eyes"), sl);
        h.assertTrue(PrimogenitorBlood.isOpen(husk) && Blind.isBlind(husk), "It bleeds and sees nothing");
        PrimogenitorCurses.lay(p, other, PrimogenitorCurses.word("headache"), sl);
        boolean[] cast = {false};
        h.assertTrue(HeldActions.defer(other, () -> cast[0] = true), "The first cast breaks off");
        h.runAfterDelay(3, () -> {
            h.assertTrue(HeldActions.defer(other, () -> cast[0] = true), "The second too");
            h.runAfterDelay(3, () -> {
                h.assertFalse(HeldActions.defer(other, () -> cast[0] = true), "The third does not");
                h.runAfterDelay(25, () -> {
                    h.assertFalse(cast[0], "Broken off, not put off");
                    h.succeed();
                });
            });
        });
    }

    /** 6% less each second; from Sequence 5 it leaps when somebody dies in it. */
    private static void blackFlame(GameTestHelper h) {
        ServerPlayer p = caster(h, 5);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.5), next = mob(h, EntityTypes.HUSK, 0.5, 2.5);
        double speed = husk.getAttributeValue(Attributes.MOVEMENT_SPEED);
        h.assertTrue(PrimogenitorCurses.throwFlame(p, husk, sl), "It catches");
        h.runAfterDelay(45, () -> {
            h.assertTrue(near(Enfeebled.cut(husk), 0.12) && near(husk.getAttributeValue(Attributes.MOVEMENT_SPEED), speed * 0.88), "Two seconds of it: " + Enfeebled.cut(husk));
            Spells.execute(p, husk);
            h.assertTrue(PrimogenitorCurses.isCursed(next), "It leaps");
            h.succeed();
        });
    }

    /** Nothing that anyone had on them is left. */
    private static void newLife(GameTestHelper h) {
        ServerPlayer p = caster(h, 7), foe = caster(h, 7);
        ServerLevel sl = h.getLevel();
        Seal.apply(p, 600);
        Root.apply(p, 600, RootRestriction.EVERYTHING);
        Corrosion.apply(p, foe, 0.1f, 0);
        Decay.apply(p, 600, 0.2f);
        Misfortune.add(p, foe, 3, 3, 600);
        Marks.add(p, foe, "chaos_primogenitor_test", 3, 600);
        PrimogenitorBlood.open(foe, p, 600);
        PrimogenitorCurses.lay(foe, p, PrimogenitorCurses.word("racing_heart"), sl);
        PrimogenitorCurses.throwFlame(foe, p, sl);
        PrimogenitorCurses.beginAnew(p, p, sl);
        h.runAfterDelay(PrimogenitorCurses.RITUAL_TICKS + 3, () -> {
            h.assertFalse(Seal.isSealed(p) || Root.isRooted(p), "No seal, no hold");
            h.assertFalse(Corrosion.isCorroding(p) || Decay.isDecaying(p) || PrimogenitorBlood.isOpen(p), "No disease, no wound");
            h.assertFalse(Misfortune.level(p) > 0 || PrimogenitorCurses.isCursed(p), "No curse");
            h.assertTrue(Marks.count(p, foe, "chaos_primogenitor_test") == 0, "No mark");
            h.succeed();
        });
    }

    /** Two of the undead or evil, never a cow, a boss, or before Sequence 4 a strong one. */
    private static void commandEvil(GameTestHelper h) {
        ServerPlayer p = caster(h, 7);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.5), second = mob(h, EntityTypes.HUSK, 0.5, 2.5), third = mob(h, EntityTypes.HUSK, 2.5, 2.5), cow = mob(h, EntityTypes.COW, 0.5, 1.5);
        h.assertFalse(PrimogenitorCurses.command(p, cow, sl), "A cow is neither");
        third.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        h.assertFalse(PrimogenitorCurses.command(p, third, sl), "Too strong");
        SoulCore.setSequence(p, 4);
        h.assertTrue(PrimogenitorCurses.whyNot(p, third).isEmpty(), "Not from Sequence 4 on");
        third.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
        h.assertFalse(PrimogenitorCurses.command(p, third, sl), "Never a boss");
        third.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20);
        SoulCore.setSequence(p, 7);
        h.assertTrue(PrimogenitorCurses.command(p, husk, sl) && PrimogenitorCurses.command(p, second, sl) && PrimogenitorCurses.command(p, third, sl), "They obey");
        h.assertTrue(Marionette.of(p).size() == 2 && !Marionette.isMarionette(husk), "Two at once, the first goes free");
        LivingEntity free = husk;
        h.assertTrue(free.isAlive(), "And lives");
        h.succeed();
    }
}
