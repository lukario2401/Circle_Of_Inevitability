package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.combat.Song;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.combat.Voice;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.lukario.circleofinevitability.status.Falter;
import net.lukario.circleofinevitability.status.Implanted;
import net.lukario.circleofinevitability.status.Resonance;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Taunt;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.lukario.circleofinevitability.status.Weight;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * Key 4, Song: what the melodies do, the second voice, The Unsung, and a mob that sings. The songs are ticked by hand.
 * Run: ./gradlew runGameTestServer -PonlyTests=everlasting_*
 */
public final class EverlastingSongGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    /** So many ticks and the climax of the first round has just been sung. */
    private static final int A_ROUND = EverlastingSongs.CLIMAX * EverlastingMelodies.BAR + 1;

    static {
        FUNCTIONS.register("everlasting_songs_harm", () -> EverlastingSongGameTests::harm);
        FUNCTIONS.register("everlasting_songs_help", () -> EverlastingSongGameTests::help);
        FUNCTIONS.register("everlasting_songs_turn", () -> EverlastingSongGameTests::turn);
        FUNCTIONS.register("everlasting_songs_second_voice", () -> EverlastingSongGameTests::secondVoice);
        FUNCTIONS.register("everlasting_songs_unsung", () -> EverlastingSongGameTests::unsung);
        FUNCTIONS.register("everlasting_mob_sings", () -> EverlastingSongGameTests::mobSings);
        FUNCTIONS.register("everlasting_mob_warns", () -> EverlastingSongGameTests::mobWarns);
    }

    private EverlastingSongGameTests() {}

    private static ServerPlayer player(GameTestHelper h, int sequence) { return EverlastingOratoryGameTests.player(h, sequence); }

    private static Mob vindicator(GameTestHelper h, double x, float health) { return EverlastingOratoryGameTests.mob(h, EntityTypes.VINDICATOR, x, 2.5, health); }

    private static void sing(GameTestHelper h, ServerPlayer p, Heaven heaven) {
        EverlastingSongs.stop(p);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        h.assertTrue(EverlastingSongs.sing(p, h.getLevel(), heaven) == AbilityWheel.Result.DONE && EverlastingSongs.isSinging(p), heaven.melody() + " begins");
    }

    /** Ticks go by for the first voice only. */
    private static void go(LivingEntity singer, int ticks) {
        for (int i = 0; i < ticks && Song.of(singer) != null; i++) Song.of(singer).tick();
    }

    // =========================
    // The melodies
    // =========================

    /** The Dirge and the Aria. */
    private static void harm(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.SINGER);
        Mob one = vindicator(h, 1.5, 100);
        sing(h, p, Heaven.LEAD);
        go(p, 1);
        h.assertTrue(TestKit.near(one.getHealth(), 98, 0.3) && Weight.isHeavy(one), "The first bar: " + one.getHealth());
        go(p, EverlastingMelodies.BAR - 1);
        h.assertTrue(one.getHealth() > 97, "One bar, one blow: " + one.getHealth());
        go(p, A_ROUND - EverlastingMelodies.BAR);
        h.assertTrue(one.getHealth() < 82 && one.getHealth() > 76, "Four bars and the climax: " + one.getHealth());
        h.assertTrue(Root.has(one, RootRestriction.MOVE) && Resonance.of(p, one) > 25, "It is pressed to the ground, and it listens: " + Resonance.of(p, one));
        h.assertTrue(EverlastingSongs.sing(p, h.getLevel(), Heaven.LEAD) == AbilityWheel.Result.FREE && Song.of(p) == null, "Picked again: it ends, for nothing");

        Mob undead = EverlastingOratoryGameTests.mob(h, EntityTypes.HUSK, 2.5, 2.5, 100);
        sing(h, p, Heaven.GOLD);
        go(p, A_ROUND);
        h.assertTrue(Blind.isBlind(one) && one.getRemainingFireTicks() <= 0, "Noon blinds the living");
        h.assertTrue(undead.getRemainingFireTicks() > 0 && undead.getHealth() < 85, "And burns the dead: " + undead.getHealth());
        h.succeed();
    }

    /** The Serenade, the Anthem and the Capriccio. */
    private static void help(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.SINGER);
        Wolf friend = EverlastingOratoryGameTests.wolf(h, p, 0.5, 1.5);
        Mob one = vindicator(h, 1.5, 100);
        friend.setHealth(10);
        sing(h, p, Heaven.TIN);
        go(p, 1);
        h.assertTrue(friend.getHealth() > 11 && one.getHealth() == 100, "The first bar heals: " + friend.getHealth());
        h.assertTrue(TestKit.near(Enfeebled.cut(one), EverlastingMelodies.SERENADE_WEAK, 0.02), "And takes the strength of the others: " + Enfeebled.cut(one));
        Resonance.set(p, one, 60);
        go(p, A_ROUND - 1);
        h.assertTrue(friend.getHealth() > 20 && Slumber.isLimp(one), "The climax heals most, and whoever is Moved lays down its arms: " + friend.getHealth());
        Slumber.wake(one);

        sing(h, p, Heaven.BRONZE);
        go(p, A_ROUND);
        h.assertTrue(friend.hasEffect(MobEffects.STRENGTH) && p.hasEffect(MobEffects.RESISTANCE), "The Anthem");
        h.assertTrue(friend.getAbsorptionAmount() >= 5 && one.getHealth() < 90, "Hearts for one side, a blow for the other: " + friend.getAbsorptionAmount() + ", " + one.getHealth());

        sing(h, p, Heaven.IRON);
        go(p, 1);
        h.assertTrue(friend.hasEffect(MobEffects.SPEED) && TestKit.near(Falter.chance(one), EverlastingMelodies.CAPRICCIO_MISS, 0.02), "The Capriccio: a quarter misses, " + Falter.chance(one));
        h.succeed();
    }

    /** The War Song and the Lullaby. */
    private static void turn(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.SINGER);
        Mob one = vindicator(h, 1.5, 100), two = vindicator(h, 2.5, 100);
        sing(h, p, Heaven.MIXED);
        go(p, 1);
        h.assertTrue(TestKit.near(EverlastingMelodies.roused(p), EverlastingMelodies.WAR_MIGHT, 0.01), "In their own blood: " + EverlastingMelodies.roused(p));
        go(p, A_ROUND - 1);
        h.assertTrue(Taunt.targetOf(one) == two && Taunt.targetOf(two) == one, "They turn on each other");
        h.assertTrue(one.getHealth() < 100 && two.getHealth() < 100, "At once: " + one.getHealth() + ", " + two.getHealth());

        Taunt.remove(one);
        Taunt.remove(two);
        TestKit.health(one, 100, 100);
        TestKit.health(two, 100, 100);
        Mob cow = EverlastingOratoryGameTests.mob(h, EntityTypes.COW, 0.5, 2.5, 100);
        two.setTarget(cow);
        Resonance.set(p, one, 60);
        Resonance.set(p, two, 0);
        sing(h, p, Heaven.SILVER);
        go(p, A_ROUND);
        h.assertTrue(Slumber.isAsleep(one) && one.getHealth() == 100, "The Lullaby puts the Moved to sleep and hurts nobody");
        h.assertTrue(!Slumber.isAsleep(two) && two.getTarget() == null, "The other forgets whom it was after: " + Resonance.of(p, two));
        h.succeed();
    }

    /** From Sequence 4 the old melody goes on in a Mouthpiece, at half strength, for as long as there is one. */
    private static void secondVoice(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.PHILOSOPHER);
        Wolf mouth = EverlastingOratoryGameTests.wolf(h, p, 0.5, 1.5);
        Mob one = vindicator(h, 1.5, 140);
        sing(h, p, Heaven.LEAD);
        go(p, 1);
        EverlastingSongs.sing(p, h.getLevel(), Heaven.SILVER);
        h.assertTrue(Song.secondOf(p) == null, "Nobody to sing it");
        sing(h, p, Heaven.LEAD);
        go(p, 1);
        EverlastingOratory.lend(p, mouth);
        h.assertTrue(EverlastingSongs.sing(p, h.getLevel(), Heaven.SILVER) == AbilityWheel.Result.DONE, "Another melody");
        Song second = Song.secondOf(p);
        h.assertTrue(second != null && second.name().equals(EverlastingSongs.nameOf(Heaven.LEAD)) && Song.isSinging(p, EverlastingSongs.nameOf(Heaven.SILVER)), "The Dirge goes on beneath the Lullaby");
        h.assertTrue(second.strength() < 0.8f, "Not as loud: " + second.strength());
        float before = one.getHealth();
        for (int i = 0; i < EverlastingMelodies.BAR; i++) second.tick();
        h.assertTrue(one.getHealth() < before && one.getHealth() > before - 3, "But it is heard: " + before + " to " + one.getHealth());
        Voice.silence(mouth);
        for (int i = 0; i < EverlastingMelodies.BAR; i++) second.tick();
        h.assertTrue(Song.secondOf(p) == null && EverlastingSongs.isSinging(p), "Without a mouth it falls silent, and the first goes on");
        h.succeed();
    }

    private static float woken;
    private static final Implanted.Kind TESTED = Implanted.kind(EverlastingSongs.SECRET + "test").grows(1, 1).lasts(6000).onWake((one, sl, strength) -> woken = strength);

    /** Nobody notices who sings it, armour is nothing to it, and it wakes every living Secret, whatever its gate. */
    private static void unsung(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.MESSENGER);
        Mob one = vindicator(h, 1.5, 140);
        one.getAttribute(Attributes.ARMOR).setBaseValue(20);
        woken = 0;
        Implanted secret = Implanted.plant(p, one, TESTED);
        h.assertTrue(secret != null, "Planted");
        secret.ripen();
        sing(h, p, Heaven.LEAD);
        go(p, A_ROUND);
        h.assertTrue(woken == 0 && !secret.isOver(), "The Dirge wakes only its own");

        TestKit.health(one, 140, 140);
        Resonance.forgetAll(p);
        EverlastingSongs.stop(p);
        float before = SoulCore.getSpirituality(p);
        sing(h, p, Heaven.FORMLESS);
        go(p, 1);
        h.assertTrue(Unnoticed.isUnnoticed(p), "Nobody sees who sings, not even after it has hurt");
        h.assertTrue(one.getHealth() <= 130, "Past all armour: " + one.getHealth());
        go(p, A_ROUND - 2);
        TestKit.health(one, 140, 140);
        go(p, 1);
        h.assertTrue(woken > 0 && secret.isOver(), "The climax wakes it: " + woken);
        h.assertTrue(SoulCore.getSpirituality(p) < before - 15000, "It is dear");
        EverlastingSongs.stop(p);
        h.assertFalse(Unnoticed.isUnnoticed(p), "And they are seen again");
        h.succeed();
    }

    // =========================
    // Mobs
    // =========================

    /** It sings as many rounds as it is asked to, only for its own, and a heavy blow stops it. */
    private static void mobSings(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        Mob target = EverlastingOratoryGameTests.mob(h, EntityTypes.COW, 2.5, 2.5, 100), bystander = EverlastingOratoryGameTests.mob(h, EntityTypes.SHEEP, 0.5, 2.5, 20);
        Mob mob = EverlastingOratoryGameTests.beyonder(h, Everlasting.SINGER, target);
        bystander.setHealth(5);
        h.assertTrue(EverlastingSongs.sing(mob, sl, Heaven.TIN, 1), "It sings");
        go(mob, 1);
        h.assertTrue(bystander.getHealth() == 5 && Enfeebled.cut(target) > 0, "Not for the sheep: " + bystander.getHealth());
        go(mob, A_ROUND);
        h.assertTrue(Song.of(mob) == null, "One round, and it is over");
        h.assertTrue(EverlastingSongs.sing(mob, sl, Heaven.LEAD, EverlastingMobs.ROUNDS), "Another");
        Spells.strike(target, mob, 10);
        h.assertTrue(EverlastingSongs.isSinging(mob), "It sings through a scratch");
        mob.setHealth(mob.getMaxHealth());
        Spells.strike(target, mob, mob.getMaxHealth());         // half of it gets through
        h.assertTrue(Song.of(mob) == null, "Not through that: " + mob.getHealth());
        h.succeed();
    }

    /** Its verdict comes a moment after the warning, and not for whoever is out of earshot by then. */
    private static void mobWarns(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        Mob target = EverlastingOratoryGameTests.mob(h, EntityTypes.COW, 2.5, 2.5, 100);
        Mob mob = EverlastingOratoryGameTests.beyonder(h, Everlasting.COMMENTATOR, target);
        MobAbility review = MobAbilities.of(Everlasting.PATHWAY).stream().filter(one -> one.entry().equals("review")).findFirst().orElseThrow();
        h.assertFalse(review.when().test(mob, target, sl), "Nothing to review yet");
        Resonance.set(mob, target, 80);
        h.assertTrue(review.when().test(mob, target, sl) && review.cast().run(mob, target, sl), "It takes a breath");
        h.runAfterDelay(EverlastingMobs.WARNING - 5, () -> h.assertTrue(target.getHealth() == 100, "Nothing yet: " + target.getHealth()));
        h.runAfterDelay(EverlastingMobs.WARNING + 5, () -> {
            h.assertTrue(target.getHealth() < 90 && Resonance.of(mob, target) == 0, "There it is: " + target.getHealth());
            target.setHealth(100);
            Resonance.set(mob, target, 80);
            EverlastingMobs.warn(mob, target, sl, EverlastingMobs.BREATH, "...", "", () -> Spells.strike(mob, target, 10));
            review.cast().run(mob, target, sl);
            target.setPos(target.getX(), target.getY() + 40, target.getZ());
        });
        h.runAfterDelay(EverlastingMobs.WARNING * 2 + 15, () -> {
            h.assertTrue(TestKit.near(target.getHealth(), 90, 0.5), "The verdict did not reach it up there: " + target.getHealth());
            h.succeed();
        });
    }
}
