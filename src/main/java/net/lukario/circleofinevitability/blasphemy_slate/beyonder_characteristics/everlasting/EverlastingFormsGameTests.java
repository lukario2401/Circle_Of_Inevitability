package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Flight;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.KeySeal;
import net.lukario.circleofinevitability.status.Lingering;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.status.Resonance;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Slumber;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.registries.DeferredRegister;

import java.util.Set;
import java.util.function.Consumer;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingInitiationGameTests.loses;

/**
 * The Mythical Forms, the passives, and status/Lingering. Mock players do not tick: beats are called by hand.
 * Run: ./gradlew runGameTestServer -PonlyTests=everlasting_*
 */
public final class EverlastingFormsGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("everlasting_form_thinker", () -> EverlastingFormsGameTests::thinker);
        FUNCTIONS.register("everlasting_form_attendant", () -> EverlastingFormsGameTests::attendant);
        FUNCTIONS.register("everlasting_form_voice", () -> EverlastingFormsGameTests::voice);
        FUNCTIONS.register("everlasting_perfect_pitch", () -> EverlastingFormsGameTests::perfectPitch);
        FUNCTIONS.register("everlasting_godhood", () -> EverlastingFormsGameTests::godhood);
        FUNCTIONS.register("everlasting_pure_mind", () -> EverlastingFormsGameTests::pureMind);
        FUNCTIONS.register("everlasting_prayer", () -> EverlastingFormsGameTests::prayer);
        FUNCTIONS.register("everlasting_remains", () -> EverlastingFormsGameTests::remains);
        FUNCTIONS.register("everlasting_lingering", () -> EverlastingFormsGameTests::lingering);
    }

    private static final Set<RootRestriction> ABILITIES = Set.of(RootRestriction.ABILITIES);

    private EverlastingFormsGameTests() {}

    private static ServerPlayer player(GameTestHelper h, int sequence) {
        ServerPlayer p = EverlastingOratoryGameTests.player(h, sequence);
        p.getAbilities().instabuild = false;
        return p;
    }

    private static Mob vindicator(GameTestHelper h, double x, double z) {
        return EverlastingOratoryGameTests.mob(h, EntityTypes.VINDICATOR, x, z, 100);
    }

    // =========================
    // The forms
    // =========================

    /** Sequence 4: a quarter less damage, a voice that leaks, a Raving a second, and corruption in the end. */
    private static void thinker(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.PHILOSOPHER);
        ServerLevel sl = h.getLevel();
        Mob near = vindicator(h, 1.5, 2.5);
        float bare = loses(p, () -> Spells.strike(near, p, 10));
        h.assertTrue(EverlastingForms.mythicalForm(p, sl) == AbilityWheel.Result.DONE && EverlastingForms.shapeOf(p) == Everlasting.PHILOSOPHER, "It thinks");
        float worn = loses(p, () -> Spells.strike(near, p, 10));
        h.assertTrue(TestKit.near(worn, bare * (1 - EverlastingForms.cut(Everlasting.PHILOSOPHER)), 0.2), "A quarter less: " + bare + " to " + worn);
        int before = EverlastingRavings.of(p);
        EverlastingForms.beat(p, sl, Everlasting.PHILOSOPHER, 20);
        h.assertTrue(EverlastingRavings.of(p) == before + EverlastingForms.RAVINGS_A_SECOND && Resonance.of(p, near) >= 4.9, "It leaks: " + Resonance.of(p, near));
        int corruption = SoulCore.getCorruption(p);
        h.assertTrue(EverlastingForms.mythicalForm(p, sl) == AbilityWheel.Result.FREE && !EverlastingForms.isIn(p), "Picked again: it ends, for nothing");
        h.assertTrue(SoulCore.getCorruption(p) == corruption + EverlastingForms.CORRUPTION, "It leaves its mark: " + SoulCore.getCorruption(p));
        h.succeed();
    }

    /** Sequence 2: it flies, and a tentacle takes the nearest enemy, but no sheep. */
    private static void attendant(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.ATTENDANT);
        ServerLevel sl = h.getLevel();
        Mob sheep = EverlastingOratoryGameTests.mob(h, EntityTypes.SHEEP, 1.5, 1.5, 100), far = vindicator(h, 1.5, 2.5);
        h.assertTrue(EverlastingForms.take(p, sl) && EverlastingForms.shapeOf(p) == Everlasting.ATTENDANT && Flight.has(p), "It flies");
        float lost = loses(far, () -> h.assertTrue(EverlastingForms.seize(p, sl) == far, "It takes the enemy, not the sheep"));
        h.assertTrue(lost >= EverlastingForms.TENTACLE_DAMAGE - 0.1 && Root.has(far, RootRestriction.MOVE), "And holds it: " + lost);
        h.assertTrue(sheep.getHealth() == 100, "The sheep did nothing");
        EverlastingForms.end(p);
        h.assertFalse(Flight.has(p) || EverlastingForms.isIn(p), "Back on its feet");
        h.succeed();
    }

    /** Sequence 1: nobody is there, until it is close or strikes. */
    private static void voice(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.VOICE);
        ServerLevel sl = h.getLevel();
        Mob mob = vindicator(h, 1.5, 2.5);
        h.assertTrue(EverlastingForms.take(p, sl) && HiddenBody.isHidden(p), "No form at all");
        h.assertTrue(EverlastingForms.notices(mob, p), "This close it hears them breathe");
        mob.setPos(mob.getX(), mob.getY() + 12, mob.getZ());
        h.assertFalse(EverlastingForms.notices(mob, p), "From there it notices nobody");
        Provoked.by(mob, p);
        h.assertTrue(EverlastingForms.notices(mob, p), "Unless it was struck");
        EverlastingForms.end(p);
        h.assertFalse(HiddenBody.isHidden(p), "And there they are");
        h.succeed();
    }

    // =========================
    // The passives
    // =========================

    /** Sequence 6: half a silence, but a whole stun. Sequence 1: no silence at all. */
    private static void perfectPitch(GameTestHelper h) {
        ServerPlayer singer = player(h, Everlasting.SINGER), stunned = player(h, Everlasting.SINGER), voice = player(h, Everlasting.VOICE);
        Silence.apply(voice, 40);
        h.assertFalse(Silence.isSilenced(voice), "Nothing silences the Voice");
        held(singer, 40, ABILITIES);
        held(stunned, 40, RootRestriction.EVERYTHING);
        h.assertTrue(Silence.isSilenced(singer) && Silence.isSilenced(stunned), "Silenced and stunned");
        h.runAfterDelay(10, () -> {
            held(singer, 30, ABILITIES);
            h.assertTrue(Silence.isSilenced(singer), "A quarter of it is not enough");
        });
        h.runAfterDelay(25, () -> {
            held(singer, 15, ABILITIES);
            held(stunned, 15, RootRestriction.EVERYTHING);
            h.assertFalse(Silence.isSilenced(singer), "Half of it is");
            h.assertTrue(Silence.isSilenced(stunned), "A stun is no silence");
            h.succeed();
        });
    }

    /** Held for this much longer, and one tick of the passive. Roots of a player who never ticks do not run down by themselves. */
    private static void held(ServerPlayer p, int left, Set<RootRestriction> what) {
        Root.remove(p);
        Root.apply(p, left, what);
        EverlastingPassives.perfectPitch(p);
    }

    /** Sequence 4: hearts, a shut mind, and no sleep or fear, unless someone above them is there. */
    private static void godhood(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.PHILOSOPHER);
        Mob mob = vindicator(h, 1.5, 2.5);
        SoulCore.setSequence(p, Everlasting.SECRET_TRANSMITTER);
        EverlastingPassives.keepHearts(p);
        float before = p.getMaxHealth();
        SoulCore.setSequence(p, Everlasting.PHILOSOPHER);
        EverlastingPassives.keepHearts(p);
        h.assertTrue(EverlastingPassives.godhoodHealth(Everlasting.PHILOSOPHER) == 8 && EverlastingPassives.godhoodHealth(Everlasting.EVERLASTING) == 24, "Hearts by Sequence");
        h.assertTrue(p.getMaxHealth() >= before + EverlastingPassives.GODHOOD_HEALTH, "Four hearts more: " + before + " to " + p.getMaxHealth());
        h.assertTrue(Information.blocked(mob, p) && !Information.blocked(p, mob), "Nobody reads them, they read others");
        h.assertFalse(Fear.apply(p, mob, 100) || Slumber.put(p, 100, Slumber.Kind.SLEEP), "No fear and no sleep");
        BeyonderMobs.make(mob, "Visionary", Everlasting.ATTENDANT);
        h.assertTrue(Fear.apply(p, mob, 100), "One of Sequence 2 still frightens them");
        Fear.end(p);
        h.succeed();
    }

    /** Sequence 2: falls, poison and hunger need a body; a plain blow finds little; a power finds all of it. */
    private static void pureMind(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.ATTENDANT), other = player(h, Everlasting.PHILOSOPHER);
        ServerLevel sl = h.getLevel();
        Mob mob = vindicator(h, 1.5, 2.5);
        h.assertTrue(loses(p, () -> p.hurt(sl.damageSources().fall(), 10)) == 0, "It does not fall, it arrives");
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
        h.assertFalse(p.hasEffect(MobEffects.POISON), "Nothing to poison");
        float body = loses(other, () -> other.hurt(sl.damageSources().mobAttack(mob), 10)), mind = loses(p, () -> p.hurt(sl.damageSources().mobAttack(mob), 10));
        h.assertTrue(TestKit.near(mind, body * EverlastingPassives.PLAIN_LEFT, 0.2), "A plain blow: " + body + " and " + mind);
        body = loses(other, () -> Spells.strike(mob, other, 10));
        mind = loses(p, () -> Spells.strike(mob, p, 10));
        h.assertTrue(TestKit.near(mind, body, 0.2), "A power: " + body + " and " + mind);
        h.succeed();
    }

    /** A prayer answered: an insight for the one, levels and a place in the other's heart for the other. */
    private static void prayer(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.MESSENGER), worshipper = player(h, Everlasting.MESSENGER);
        SoulCore.setPathway(worshipper, "none");
        Gates.open(p, Heaven.TIN);
        worshipper.giveExperienceLevels(8);
        boolean before = Gates.open(p).stream().anyMatch(heaven -> Gates.hasInsight(worshipper, heaven));
        h.assertTrue(EverlastingPassives.answerPrayer(p, worshipper), "Answered");
        h.assertTrue(!before && Gates.open(p).stream().anyMatch(heaven -> Gates.hasInsight(worshipper, heaven)), "They have an insight now");
        h.assertTrue(worshipper.experienceLevel == 8 - EverlastingPassives.PRAYER_LEVELS && p.experienceLevel >= EverlastingPassives.PRAYER_LEVELS, "And paid for it: " + worshipper.experienceLevel);
        h.assertTrue(Resonance.of(p, worshipper) >= EverlastingPassives.PRAYER_RESONANCE, "They remember it");
        Gates.forgetLent(worshipper);
        h.succeed();
    }

    /** Sequence 0: killed, a voice stays with keys 2 and 3 and comes back beside whoever remembers it. The next time takes twice as long. */
    private static void remains(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.EVERLASTING);
        ServerLevel sl = h.getLevel();
        Mob friend = vindicator(h, 1.5, 2.5);
        EverlastingPassives.GHOST.forgive(p);
        h.assertFalse(EverlastingPassives.isRemembered(p), "Nobody remembers them yet");
        Resonance.set(p, friend, 60);
        h.assertTrue(EverlastingPassives.isRemembered(p), "Somebody does");
        p.hurt(sl.damageSources().magic(), 1.0E6f);
        h.assertTrue(p.isAlive() && EverlastingPassives.GHOST.holds(p) && Concealment.isHidden(p), "A voice stays");
        h.assertTrue(Lingering.ticksLeft(p) == EverlastingPassives.REMAINS_TICKS && Flight.has(p), "For 12 seconds, in the air: " + Lingering.ticksLeft(p));
        h.assertTrue(KeySeal.isSealed(p, 1) && !KeySeal.isSealed(p, 2) && !KeySeal.isSealed(p, 3) && KeySeal.isSealed(p, 7), "With two keys");
        h.assertTrue(loses(p, () -> Spells.strike(friend, p, 10)) == 0, "Nothing touches it");
        p.setPos(p.getX(), p.getY() + 20, p.getZ());
        Lingering.comeBack(p);
        h.assertFalse(Lingering.isLingering(p) || Concealment.isHidden(p) || Flight.has(p) || KeySeal.isSealed(p, 1), "They stand again");
        h.assertTrue(TestKit.near(p.getHealth(), p.getMaxHealth() / 2, 1) && p.distanceTo(friend) < 8, "At half health beside it: " + p.getHealth() + ", " + p.distanceTo(friend));
        h.assertTrue(EverlastingPassives.GHOST.nextLasts(p) == 2 * EverlastingPassives.REMAINS_TICKS, "Next time longer: " + EverlastingPassives.GHOST.nextLasts(p));
        EverlastingPassives.GHOST.forgive(p);
        h.succeed();
    }

    // =========================
    // The helper
    // =========================

    private static int returned;
    private static final Lingering TESTED = Lingering.of("everlasting_test").lasts(20).longer(3, 1000, 50).returnsWith(0.25f).onReturn((back, beside) -> returned++).register();

    /** For a mob: nothing reaches it, its time runs out by itself, and it comes back where it fell. */
    private static void lingering(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        Mob cow = EverlastingOratoryGameTests.mob(h, EntityTypes.COW, 1.5, 1.5, 80), mob = vindicator(h, 1.5, 2.5);
        returned = 0;
        h.assertTrue(TESTED.begin(cow, sl.damageSources().generic()) && !TESTED.begin(cow, null), "Once");
        h.assertTrue(TESTED.holds(cow) && !EverlastingPassives.GHOST.holds(cow) && Root.has(cow, RootRestriction.ATTACK), "A spirit of its own kind");
        h.assertTrue(loses(cow, () -> cow.hurt(sl.damageSources().mobAttack(mob), 10)) == 0, "No blow reaches it");
        h.runAfterDelay(26, () -> {
            h.assertTrue(!Lingering.isLingering(cow) && returned == 1, "It is back by itself");
            h.assertTrue(TestKit.near(cow.getHealth(), 20, 0.5) && !Concealment.isHidden(cow), "With a quarter of its health: " + cow.getHealth());
            h.assertTrue(TESTED.nextLasts(cow) == 50, "Three times as long next time, 50 at most: " + TESTED.nextLasts(cow));
            h.assertFalse(TESTED.begin(cow, sl.damageSources().fellOutOfWorld()), "Not from the void");
            h.succeed();
        });
    }
}
