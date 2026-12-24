package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.BentFate;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Disarm;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.lukario.circleofinevitability.status.Implanted;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Resonance;
import net.lukario.circleofinevitability.status.Rot;
import net.lukario.circleofinevitability.status.WallWalk;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/**
 * Key 7, first half: how a Sealed Letter is sent and flies, what the ten write, and what their borrowed thoughts do.
 * Run: ./gradlew runGameTestServer -PonlyTests=everlasting_*
 */
public final class EverlastingLetterGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("everlasting_letter_flies", () -> EverlastingLetterGameTests::flies);
        FUNCTIONS.register("everlasting_letter_chosen", () -> EverlastingLetterGameTests::chosen);
        FUNCTIONS.register("everlasting_letters_repeat", () -> EverlastingLetterGameTests::repeat);
        FUNCTIONS.register("everlasting_letters_take", () -> EverlastingLetterGameTests::take);
        FUNCTIONS.register("everlasting_letters_bend", () -> EverlastingLetterGameTests::bend);
        FUNCTIONS.register("everlasting_letters_end", () -> EverlastingLetterGameTests::end);
        FUNCTIONS.register("everlasting_thoughts", () -> EverlastingLetterGameTests::thoughts);
        FUNCTIONS.register("everlasting_thought_borrowed", () -> EverlastingLetterGameTests::borrowed);
    }

    private EverlastingLetterGameTests() {}

    private static ServerPlayer player(GameTestHelper h, int sequence) { return EverlastingOratoryGameTests.player(h, sequence); }

    private static Mob vindicator(GameTestHelper h, double x, float health) { return EverlastingOratoryGameTests.mob(h, EntityTypes.VINDICATOR, x, 2.5, health); }

    private static float hit(LivingEntity from, LivingEntity at, float damage) {
        float before = at.getHealth();
        at.invulnerableTime = 0;
        at.hurt(from.damageSources().mobAttack(from), damage);
        return before - at.getHealth();
    }

    private static void open(GameTestHelper h, LivingEntity from, LivingEntity at, String sender) {
        EverlastingLetters.opened(from, h.getLevel(), at, GreatOldOnes.byId(sender));
    }

    // =========================
    // The way of a letter
    // =========================

    /** A creature becomes a letter: untouchable on the way, and it arrives behind the other. */
    private static void flies(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        Mob target = vindicator(h, 1.5, 140);
        Mob mob = EverlastingOratoryGameTests.beyonder(h, Everlasting.MESSENGER, target);
        mob.setPos(mob.getX(), mob.getY() + 20, mob.getZ());
        h.assertTrue(EverlastingLetters.send(mob, sl, target, GreatOldOnes.byId("decay")), "It folds up");
        h.assertTrue(EverlastingLetters.isMail(mob) && Concealment.isHidden(mob) && Root.has(mob, RootRestriction.ABILITIES), "Nobody sees it, and it does nothing else");
        h.assertTrue(!EverlastingLetters.send(mob, sl, target, GreatOldOnes.byId("mist")), "One letter at a time");
        h.assertTrue(hit(target, mob, 20) == 0 && target.getHealth() == 140, "Nothing touches a letter");
        h.runAfterDelay(30, () -> {
            h.assertTrue(!EverlastingLetters.isMail(mob) && !Concealment.isHidden(mob) && mob.distanceTo(target) < 5, "It stands beside it: " + mob.distanceTo(target));
            h.assertTrue(target.getHealth() < 101 && Resonance.of(mob, target) > 5 && Rot.of(target) > 10, "Delivered: " + target.getHealth() + ", " + Resonance.of(mob, target) + ", " + Rot.of(target));
            h.succeed();
        });
    }

    /** First who writes, then to whom, and only then it is paid. */
    private static void chosen(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = player(h, Everlasting.MESSENGER);
        p.getAbilities().instabuild = false;
        p.setXRot(-90);
        Mob one = vindicator(h, 1.5, 140);
        h.assertTrue(EverlastingLetters.sealedLetter(p, sl) == AbilityWheel.Result.REFUSED, "Nobody to write to");
        Resonance.set(p, one, 40);
        float before = SoulCore.getSpirituality(p);
        h.assertTrue(EverlastingLetters.sealedLetter(p, sl) == AbilityWheel.Result.FREE, "Who writes?");
        AbilityList who = AbilityList.openFor(p);
        h.assertTrue(who != null && who.rows().size() == GreatOldOnes.all().size() && GreatOldOnes.all().size() >= 10, "The ten");
        h.assertTrue(AbilityList.handleChoice(p, who.id(), List.of(GreatOldOnes.all().indexOf(GreatOldOnes.byId("fate")))), "Fate does");
        AbilityList whom = AbilityList.openFor(p);
        h.assertTrue(whom != null && whom.rows().size() == 1 && SoulCore.getSpirituality(p) == before, "To whom? Nothing is paid yet");
        h.assertTrue(AbilityList.handleChoice(p, whom.id(), List.of(0)) && EverlastingLetters.isMail(p) && WallWalk.isOn(p), "Off it goes");
        h.assertTrue(TestKit.near(before - SoulCore.getSpirituality(p), EverlastingLetters.LETTER_COST, 700), "Paid: " + (before - SoulCore.getSpirituality(p)));
        h.runAfterDelay(35, () -> {
            h.assertTrue(!EverlastingLetters.isMail(p) && !WallWalk.isOn(p) && !p.getAbilities().flying, "They are themselves again");
            h.assertTrue(BentFate.isWrong(one) && one.getHealth() < 101 && Resonance.of(p, one) > 50, "And it was read: " + one.getHealth());
            h.succeed();
        });
    }

    // =========================
    // The letters
    // =========================

    /** Circle of Inevitability: one blow, three times. */
    private static void repeat(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.MESSENGER);
        Mob one = vindicator(h, 1.5, 140), other = vindicator(h, 2.5, 100);
        open(h, p, one, "circle");
        h.assertTrue(TestKit.near(140 - one.getHealth(), EverlastingLetters.LETTER, 1), "The letter itself: " + one.getHealth());
        float after = one.getHealth(), blow = hit(other, one, 10);
        h.assertTrue(blow > 9, "A blow: " + blow);
        h.runAfterDelay(GreatOldOnes.AGAIN_AFTER - 5, () -> h.assertTrue(TestKit.near(one.getHealth(), after - blow, 0.1), "Not yet: " + one.getHealth()));
        h.runAfterDelay(GreatOldOnes.AGAIN_AFTER + 5, () -> {
            h.assertTrue(TestKit.near(one.getHealth(), after - 2 * blow, 0.3), "Again: " + one.getHealth());
            hit(other, one, 10);
        });
        h.runAfterDelay(GreatOldOnes.AGAIN_AFTER * 2 + 15, () -> {
            h.assertTrue(TestKit.near(one.getHealth(), after - 4 * blow, 0.5), "And once more. What came later is not in it: " + one.getHealth());
            h.succeed();
        });
    }

    /** The Mother Goddess, the Hunger, Decay and the Overseer. */
    private static void take(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.MESSENGER);
        Mob one = vindicator(h, 1.5, 140);
        open(h, p, one, "depravity");
        h.assertTrue(TestKit.near(one.getHealth(), 140 - EverlastingLetters.LETTER - 28, 1.5), "A fifth of it: " + one.getHealth());
        List<Mob> grown = Marionette.of(p);
        h.assertTrue(grown.size() == GreatOldOnes.GROWN && TestKit.near(grown.getFirst().getHealth(), 14, 0.1), "Two of them, with its health: " + grown);
        grown.forEach(Mob::discard);

        TestKit.health(one, 140, 140);
        Resonance.forgetAll(p);
        p.setHealth(4);
        open(h, p, one, "hunger");
        h.assertTrue(TestKit.near(one.getHealth(), 140 - EverlastingLetters.LETTER - 16.8, 1.5) && p.getHealth() > 14, "Eaten: " + one.getHealth() + ", " + p.getHealth());
        Mob boss = vindicator(h, 2.5, 1000);
        open(h, p, boss, "hunger");
        h.assertTrue(TestKit.near(1000 - boss.getHealth(), EverlastingLetters.LETTER + 40, 2), "A smaller bite of a boss: " + boss.getHealth());

        TestKit.health(one, 140, 140);
        open(h, p, one, "overseer");
        h.assertTrue(Root.has(one, RootRestriction.MOVE) && Root.has(one, RootRestriction.ATTACK), "Folded flat");
        h.assertTrue(Root.ticksLeft(one, RootRestriction.MOVE) <= GreatOldOnes.FLAT, "For 4 seconds");
        h.succeed();
    }

    /** The Mother Tree and the Mist: what it does goes somewhere else. */
    private static void bend(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.MESSENGER);
        Mob one = vindicator(h, 1.5, 140), other = vindicator(h, 2.5, 140), victim = EverlastingOratoryGameTests.mob(h, EntityTypes.COW, 0.5, 2.5, 140);
        open(h, p, one, "mist");
        for (int i = 0; i < 60; i++) hit(one, victim, 1);
        float at = 140 - victim.getHealth(), astray = 140 - other.getHealth();
        h.assertTrue(at > 12 && astray > 12 && TestKit.near(at + astray, 60, 2), "Half of it goes astray: " + at + " and " + astray);
        GreatOldOnes.forget(one);

        TestKit.health(one, 140, 140);
        TestKit.health(other, 140, 140);
        one.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
        open(h, p, one, "desire");
        h.assertTrue(one.getMainHandItem().isEmpty() && Disarm.isDisarmed(one), "It drops what it holds");
        float before = p.getHealth();
        hit(one, p, 5);
        h.assertTrue(p.getHealth() == before, "It does not strike whom it longs for");
        victim.discard();
        h.runAfterDelay(30, () -> {
            h.assertTrue(other.getHealth() < 140, "But whoever is in its way: " + other.getHealth());
            h.succeed();
        });
    }

    /** The Supernova and the Ravings. */
    private static void end(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.ATTENDANT);
        Mob one = vindicator(h, 1.5, 140), near = vindicator(h, 2.5, 140);
        open(h, p, one, "ravings");
        List<Implanted> secrets = EverlastingSecrets.in(one, p);
        h.assertTrue(Resonance.of(p, one) == Resonance.MAX && secrets.size() == GreatOldOnes.RAVES && secrets.stream().allMatch(Implanted::isRipe), "Enthralled, with three Secrets: " + secrets.size());
        secrets.forEach(Implanted::remove);
        TestKit.health(one, 140, 140);
        Resonance.forgetAll(p);
        open(h, p, one, "supernova");
        h.runAfterDelay(GreatOldOnes.STAR_AFTER - 5, () -> h.assertTrue(near.getHealth() == 140, "It gathers"));
        h.runAfterDelay(GreatOldOnes.STAR_AFTER + 5, () -> {
            h.assertTrue(near.getHealth() < 70 && near.getRemainingFireTicks() > 0 && one.getHealth() < 30, "And goes off: " + near.getHealth() + ", " + one.getHealth());
            h.succeed();
        });
    }

    // =========================
    // The thoughts
    // =========================

    /** Circle, Mist, Hunger, Decay in one head after another. */
    private static void thoughts(GameTestHelper h) {
        Mob who = vindicator(h, 1.5, 100), other = vindicator(h, 2.5, 140);
        who.setTarget(other);
        EverlastingLetters.think(who, GreatOldOnes.byId("circle"), 200);
        Root.apply(who, 100, RootRestriction.EVERYTHING);
        h.assertTrue(!Root.has(who, RootRestriction.ABILITIES) && !Root.has(who, RootRestriction.ATTACK), "Nothing interrupts it");
        Root.remove(who);
        hit(other, who, 50);
        h.assertTrue(TestKit.near(who.getHealth(), 50, 0.5), "A blow: " + who.getHealth());
        hit(other, who, 30);
        h.assertTrue(TestKit.near(who.getHealth(), 100, 0.5), "That did not happen: " + who.getHealth());
        hit(other, who, 80);
        h.assertTrue(TestKit.near(who.getHealth(), 20, 0.5), "Only once: " + who.getHealth());

        TestKit.health(who, 100, 100);
        EverlastingLetters.think(who, GreatOldOnes.byId("mist"), 200);
        for (int i = 0; i < 80; i++) hit(other, who, 1);
        h.assertTrue(who.getHealth() > 25 && who.getHealth() < 75, "40% of it did not: " + who.getHealth());

        TestKit.health(who, 100, 50);
        EverlastingLetters.think(who, GreatOldOnes.byId("hunger"), 200);
        Spells.strike(who, other, 20);
        h.assertTrue(TestKit.near(who.getHealth(), 55, 0.5), "It feeds on it: " + who.getHealth());
        EverlastingLetters.think(who, GreatOldOnes.byId("decay"), 200);
        Mob spider = EverlastingOratoryGameTests.mob(h, EntityTypes.SPIDER, 0.5, 2.5, 100);        // two vindicators are friends
        hit(spider, who, 1);
        h.assertTrue(Rot.of(spider) > 5 && Rot.of(other) == 0, "Whoever strikes it rots: " + Rot.of(spider));
        EverlastingLetters.wakes(who);
        h.assertTrue(EverlastingLetters.thoughtOf(who) == null, "Its own mind again");
        h.succeed();
    }

    /** Paid, not the same twice, the longing of the others, and every Word twice. */
    private static void borrowed(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = player(h, Everlasting.ATTENDANT);
        p.getAbilities().instabuild = false;
        Gates.open(p, Heaven.MIXED);
        Mob one = vindicator(h, 1.5, 140);
        float before = SoulCore.getSpirituality(p);
        h.assertTrue(EverlastingLetters.borrow(p, GreatOldOnes.byId("desire")), "Borrowed");
        h.assertTrue(TestKit.near(before - SoulCore.getSpirituality(p), EverlastingLetters.THOUGHT_COST, 100), "Paid");
        h.assertTrue(!EverlastingLetters.borrow(p, GreatOldOnes.byId("desire")), "Not the same one again");
        h.runAfterDelay(4, () -> {
            h.assertTrue(TestKit.near(Enfeebled.cut(one), GreatOldOnes.DESIRED_WEAK, 0.01), "It longs for them: " + Enfeebled.cut(one));
            SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
            h.assertTrue(EverlastingLetters.borrow(p, GreatOldOnes.byId("ravings")), "Another one");
            p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, one.getEyePosition());
            h.assertTrue(EverlastingWords.word(p, sl, Heaven.MIXED) == AbilityWheel.Result.DONE, "A Word");
            float once = one.getHealth(), deep = Resonance.of(p, one);
            h.assertTrue(once < 140 && deep > 12, "It is heard: " + once + ", " + deep);
            Casts.wheelCast(p, Everlasting.INITIATION, Everlasting.INITIATION.entry("word_mixed"));
            h.runAfterDelay(GreatOldOnes.REPEATS_AFTER + 3, () -> {
                h.assertTrue(one.getHealth() < once - 8, "And heard again: " + one.getHealth());
                h.assertTrue(Resonance.of(p, one) <= deep + 0.5f, "That was counted already: " + deep + ", " + Resonance.of(p, one));
                EverlastingLetters.wakes(p);
                h.succeed();
            });
        });
    }
}
