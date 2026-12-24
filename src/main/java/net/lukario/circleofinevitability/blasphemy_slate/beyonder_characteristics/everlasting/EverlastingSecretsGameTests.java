package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Bleeding;
import net.lukario.circleofinevitability.status.Cleansing;
import net.lukario.circleofinevitability.status.Falter;
import net.lukario.circleofinevitability.status.Implanted;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.Resonance;
import net.lukario.circleofinevitability.status.Slumber;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * Key 5, Secrets: how they are planted and woken, what each does living, ripe and at its worst, and the three other entries.
 * Run: ./gradlew runGameTestServer -PonlyTests=everlasting_*
 */
public final class EverlastingSecretsGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("everlasting_secret_planted", () -> EverlastingSecretsGameTests::planted);
        FUNCTIONS.register("everlasting_secret_leaps", () -> EverlastingSecretsGameTests::leaps);
        FUNCTIONS.register("everlasting_secrets_wear_down", () -> EverlastingSecretsGameTests::wearDown);
        FUNCTIONS.register("everlasting_secrets_judge", () -> EverlastingSecretsGameTests::judge);
        FUNCTIONS.register("everlasting_secret_thief", () -> EverlastingSecretsGameTests::thief);
        FUNCTIONS.register("everlasting_secret_door", () -> EverlastingSecretsGameTests::door);
        FUNCTIONS.register("everlasting_open_secret", () -> EverlastingSecretsGameTests::openSecret);
        FUNCTIONS.register("everlasting_dangerous_knowledge", () -> EverlastingSecretsGameTests::dangerousKnowledge);
        FUNCTIONS.register("everlasting_share_knowledge", () -> EverlastingSecretsGameTests::shareKnowledge);
    }

    private EverlastingSecretsGameTests() {}

    private static ServerPlayer player(GameTestHelper h, int sequence) { return EverlastingOratoryGameTests.player(h, sequence); }

    private static Mob vindicator(GameTestHelper h, double x, float health) { return EverlastingOratoryGameTests.mob(h, EntityTypes.VINDICATOR, x, 2.5, health); }

    /** A Secret in it, living or ripe. */
    private static Implanted secret(GameTestHelper h, LivingEntity owner, LivingEntity host, Heaven heaven, boolean ripe) {
        Implanted one = EverlastingSecrets.implant(owner, host, heaven);
        h.assertTrue(one != null, heaven.secret() + " takes root");
        if (ripe) one.ripen();
        return one;
    }

    private static void acts(GameTestHelper h, Implanted one) { LivingSecrets.of(one).acts.run(one, h.getLevel()); }

    private static float loses(LivingEntity one, Runnable what) {
        float before = one.getHealth();
        one.invulnerableTime = 0;
        what.run();
        return before - one.getHealth();
    }

    private static float hit(LivingEntity from, LivingEntity at, float damage) {
        return loses(at, () -> at.hurt(from.damageSources().mobAttack(from), damage));
    }

    // =========================
    // Planting
    // =========================

    /** Only in whoever has listened, one of a kind, two in a heart, and the Word of its gate wakes it. */
    private static void planted(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = player(h, Everlasting.SECRET_TRANSMITTER);
        Mob one = vindicator(h, 1.5, 140), golem = EverlastingOratoryGameTests.mob(h, EntityTypes.SNOW_GOLEM, 2.5, 2.5, 40);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, one.getEyePosition());
        h.assertTrue(EverlastingSecrets.plant(p, sl, Heaven.LEAD) == AbilityWheel.Result.REFUSED, "It has not listened yet");
        Resonance.set(p, one, 30);
        Resonance.set(p, golem, 100);
        h.assertTrue(EverlastingSecrets.plant(p, sl, Heaven.LEAD) == AbilityWheel.Result.DONE, "Told");
        Implanted weight = Implanted.find(one, p, LivingSecrets.of(Heaven.LEAD).kind());
        h.assertTrue(weight != null && !weight.isLiving() && Resonance.of(p, one) > 45, "A seed, and it listens closer: " + Resonance.of(p, one));
        h.assertTrue(TestKit.near(EverlastingRavings.of(p), EverlastingSecrets.PLANT_RAVINGS, 0.5), "It has its price: " + EverlastingRavings.of(p));
        h.assertTrue(EverlastingSecrets.plant(p, sl, Heaven.LEAD) == AbilityWheel.Result.REFUSED, "The same one only once");
        h.assertTrue(EverlastingSecrets.plant(p, sl, Heaven.MIXED) == AbilityWheel.Result.DONE && EverlastingSecrets.plant(p, sl, Heaven.GOLD) == AbilityWheel.Result.REFUSED, "Two in a heart at Sequence 5");
        h.assertTrue(EverlastingSecrets.implant(p, golem, Heaven.LEAD) == null, "Nothing to keep a Secret in");

        EverlastingWords.word(p, sl, Heaven.LEAD);
        h.assertTrue(!weight.isOver(), "A seed does not hear its Word");
        weight.ripen();
        float lost = loses(one, () -> EverlastingWords.word(p, sl, Heaven.LEAD));
        h.assertTrue(weight.isOver() && lost > 12 && lost < 32, "The Leaden Word wakes it at half strength: " + lost);
        h.assertTrue(EverlastingSecrets.in(one, p).size() == 1, "The other lies where it lay");
        h.succeed();
    }

    /** When the host dies it finds somebody else, and a cleanse takes out the youngest one. */
    private static void leaps(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.PHILOSOPHER);
        Mob one = vindicator(h, 1.5, 40), next = vindicator(h, 2.5, 100);
        Implanted sleeper = secret(h, p, one, Heaven.SILVER, true), older = secret(h, p, next, Heaven.LEAD, false);
        one.hurt(one.damageSources().genericKill(), 1000);
        h.runAfterDelay(3, () -> {
            h.assertTrue(!sleeper.isOver() && sleeper.host() == next && sleeper.isLiving(), "It has leapt, and it lives");
            h.assertTrue(EverlastingSecrets.in(next, p).size() == 2, "Both are in there");
            Cleansing.cleanseStatuses(next);
            h.assertTrue(EverlastingSecrets.in(next, p).size() == 1, "A bucket of milk takes one of them");
            older.remove();
            h.succeed();
        });
    }

    // =========================
    // What they do
    // =========================

    /** The Weight, The Butcher and The Second Sun. */
    private static void wearDown(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.SECRET_TRANSMITTER);
        Mob one = vindicator(h, 1.5, 140), near = vindicator(h, 2.5, 140);
        Implanted weight = secret(h, p, one, Heaven.LEAD, false);
        acts(h, weight);
        h.assertTrue(loses(one, () -> acts(h, weight)) == 0, "Whoever stands still carries nothing");
        one.setPos(one.getX() - 1, one.getY(), one.getZ());
        float step = loses(one, () -> acts(h, weight));
        h.assertTrue(TestKit.near(step, LivingSecrets.WEIGHT, 0.05), "A block: " + step);
        weight.ripen();
        one.setPos(one.getX() + 1, one.getY(), one.getZ());
        step = loses(one, () -> acts(h, weight));
        h.assertTrue(TestKit.near(step, LivingSecrets.WEIGHT_RIPE, 0.1), "Twice as heavy: " + step);
        float crushed = loses(one, () -> weight.wake(1));
        h.assertTrue(TestKit.near(crushed, LivingSecrets.WEIGHT_WAKES, 1) && Root.has(one, RootRestriction.MOVE), "Crushed: " + crushed);

        Implanted butcher = secret(h, p, one, Heaven.MIXED, true);
        h.assertTrue(TestKit.near(loses(one, () -> acts(h, butcher)), LivingSecrets.BUTCHER_RIPE, 0.2) && NoHeal.isApplied(one), "Cut from inside, and nothing heals it");
        h.assertTrue(TestKit.near(loses(one, () -> butcher.wake(1)), LivingSecrets.BUTCHER_WAKES, 1) && Bleeding.isBleeding(one), "And then all of it");
        Bleeding.remove(one);

        Implanted sun = secret(h, p, one, Heaven.GOLD, false);
        float beside = loses(near, () -> acts(h, sun));
        sun.ripen();
        h.assertTrue(beside == 0 && loses(near, () -> acts(h, sun)) > 2, "Ripe it burns whoever stands beside it as well");
        h.assertTrue(TestKit.near(loses(near, () -> sun.wake(1)), LivingSecrets.SUN_WAKES, 1), "It bursts");
        h.succeed();
    }

    /** The Judge and The Beloved: what comes of its own blows. */
    private static void judge(GameTestHelper h) {
        Mob owner = EverlastingOratoryGameTests.mob(h, EntityTypes.COW, 0.5, 2.5, 140), host = vindicator(h, 1.5, 140), victim = EverlastingOratoryGameTests.mob(h, EntityTypes.COW, 2.5, 2.5, 140);
        Implanted court = secret(h, owner, host, Heaven.BRONZE, true);
        float cost = loses(host, () -> h.assertTrue(TestKit.near(hit(host, victim, 10), 10, 0.1), "Its blow lands"));
        h.assertTrue(TestKit.near(cost, 8, 0.2), "And costs it 80% of that: " + cost);
        float sentence = loses(host, () -> court.wake(1));
        h.assertTrue(TestKit.near(sentence, LivingSecrets.JUDGE_WAKES + 10 * LivingSecrets.JUDGE_SHARE, 0.3), "Sentenced: " + sentence);

        Implanted beloved = secret(h, owner, host, Heaven.TIN, false);
        beloved.ripen();
        h.assertTrue(hit(host, owner, 10) == 0 && hit(host, victim, 10) > 9, "It cannot bring itself to strike that one");
        beloved.wake(1);
        h.assertTrue(LivingSecrets.guards(host, owner), "It stands before it");
        float taken = loses(host, () -> hit(victim, owner, 20));
        h.assertTrue(taken > 8, "And takes half of what is meant for it: " + taken);
        h.succeed();
    }

    /** The Thief of Words: shots come to nothing and feed its owner, and in the end the hands are empty. */
    private static void thief(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = player(h, Everlasting.SECRET_TRANSMITTER);
        Mob host = vindicator(h, 1.5, 140);
        host.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
        Implanted thief = secret(h, p, host, Heaven.IRON, true);
        SoulCore.setSpiritualityQuietly(p, 0);
        int lost = 0;
        for (int i = 0; i < 60; i++) {
            Arrow arrow = new Arrow(sl, host, new ItemStack(Items.ARROW), null);
            arrow.setPos(host.getX(), host.getY() + 8, host.getZ());
            if (!sl.addFreshEntity(arrow)) lost++;
            arrow.discard();
        }
        h.assertTrue(lost > 18 && lost < 54, "About 60 of 100 are lost: " + lost + " of 60");
        h.assertTrue(SoulCore.getSpirituality(p) > 0, "And they feed whoever stole them");
        thief.wake(1);
        h.assertTrue(host.getMainHandItem().isEmpty(), "It knows no word worth stealing: it lets go of its axe");
        h.runAfterDelay(LivingSecrets.THIEF_DROPS + 5, () -> {
            h.assertTrue(host.getMainHandItem().is(Items.IRON_AXE), "And takes it up again");
            h.succeed();
        });
    }

    /** The Door: every deed costs it, and at the end the weak walk out. */
    private static void door(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.MESSENGER);
        Mob strong = vindicator(h, 1.5, 140), weak = vindicator(h, 2.5, 140);
        Implanted one = secret(h, p, strong, Heaven.FORMLESS, true);
        float crack = loses(strong, () -> hit(strong, weak, 1));
        h.assertTrue(TestKit.near(crack, LivingSecrets.DOOR_RIPE, 0.2), "It opens a crack: " + crack);
        h.assertTrue(loses(strong, () -> hit(strong, weak, 1)) == 0, "Not wider for a second blow at once");
        TestKit.health(strong, 140, 140);
        TestKit.health(weak, 140, 50);
        Implanted other = secret(h, p, weak, Heaven.FORMLESS, true);
        one.wake(1);
        other.wake(1);
        h.assertTrue(TestKit.near(140 - strong.getHealth(), LivingSecrets.DOOR_WAKES, 1), "The strong one is torn: " + strong.getHealth());
        h.assertTrue(!weak.isAlive(), "The weak one walks out");
        h.succeed();
    }

    // =========================
    // Knowledge
    // =========================

    /** All that live wake at once. A seed does not. */
    private static void openSecret(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = player(h, Everlasting.SECRET_TRANSMITTER);
        Mob one = vindicator(h, 1.5, 140), two = vindicator(h, 2.5, 140);
        h.assertTrue(EverlastingSecrets.openSecret(p, sl) == AbilityWheel.Result.REFUSED, "There is nothing to tell");
        Implanted dreamer = secret(h, p, one, Heaven.SILVER, false), weight = secret(h, p, one, Heaven.LEAD, false), seed = secret(h, p, two, Heaven.LEAD, false);
        h.assertTrue(EverlastingSecrets.openSecret(p, sl) == AbilityWheel.Result.REFUSED, "Seeds have nothing to say");
        dreamer.ripen();
        weight.ripen();
        acts(h, dreamer);
        h.assertTrue(TestKit.near(Falter.chance(one), LivingSecrets.DREAMER, 0.02), "It strikes at what is not there: " + Falter.chance(one));
        h.assertTrue(EverlastingSecrets.openSecret(p, sl) == AbilityWheel.Result.DONE, "Said aloud");
        h.assertTrue(dreamer.isOver() && weight.isOver() && !seed.isOver(), "What lived is woken");
        h.assertTrue(one.getHealth() < 125 && Slumber.isAsleep(one), "Crushed first, asleep after: " + one.getHealth());
        h.succeed();
    }

    /** A fifth of the spirituality back for 25 Ravings, and the next Secret is ripe at once. */
    private static void dangerousKnowledge(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = player(h, Everlasting.SECRET_TRANSMITTER);
        Mob one = vindicator(h, 1.5, 140);
        SoulCore.setSpiritualityQuietly(p, 0);
        h.assertTrue(EverlastingSecrets.dangerousKnowledge(p, sl) == AbilityWheel.Result.DONE, "Read");
        float share = SoulCore.getSpirituality(p) / Spells.maxSpiritualityOf(p);
        h.assertTrue(TestKit.near(share, EverlastingSecrets.READ_BACK, 0.02) && TestKit.near(EverlastingRavings.of(p), EverlastingSecrets.READ_RAVINGS, 0.5), "A fifth, for 25 Ravings: " + share + ", " + EverlastingRavings.of(p));
        Resonance.set(p, one, 40);
        h.assertTrue(EverlastingSecrets.plant(p, sl, one, Heaven.LEAD) && EverlastingSecrets.in(one, p).getFirst().isRipe(), "Ripe at once");
        h.assertTrue(EverlastingSecrets.plant(p, sl, one, Heaven.MIXED) && !EverlastingSecrets.in(one, p).getLast().isLiving(), "Only the first");
        h.succeed();
    }

    /** A friend has the insights, and knows where to strike. */
    private static void shareKnowledge(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = player(h, Everlasting.SECRET_TRANSMITTER);
        h.assertTrue(EverlastingSecrets.shareKnowledge(p, sl) == AbilityWheel.Result.REFUSED, "Nobody to tell");
        Wolf friend = EverlastingOratoryGameTests.wolf(h, p, 0.5, 1.5);
        Mob one = vindicator(h, 1.5, 140);
        float before = loses(one, () -> Spells.strike(friend, one, 10));
        Gates.open(p, Heaven.LEAD);
        h.assertTrue(EverlastingSecrets.shareKnowledge(p, sl) == AbilityWheel.Result.DONE && EverlastingSecrets.isTold(friend, p), "Told");
        h.assertTrue(Gates.hasInsight(friend, Heaven.LEAD), "It has the insight");
        h.assertTrue(TestKit.near(loses(one, () -> Spells.strike(friend, one, 10)), before, 0.1), "Without a Secret in it: as before");
        secret(h, p, one, Heaven.LEAD, false);
        float now = loses(one, () -> Spells.strike(friend, one, 10));
        h.assertTrue(TestKit.near(now, before * EverlastingSecrets.SHARE_MIGHT, 0.15), "It knows where: " + before + " to " + now);
        h.succeed();
    }
}
