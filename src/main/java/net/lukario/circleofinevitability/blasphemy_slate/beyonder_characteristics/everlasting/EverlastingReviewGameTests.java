package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Implanted;
import net.lukario.circleofinevitability.status.Silence;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * What the review of the Pathway has put right: holds that never ended, a loop of bites, and a price that asked for too much.
 * Run: ./gradlew runGameTestServer -PonlyTests=everlasting_*
 */
public final class EverlastingReviewGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("everlasting_review_hushed", () -> EverlastingReviewGameTests::hushed);
        FUNCTIONS.register("everlasting_review_judge", () -> EverlastingReviewGameTests::judge);
        FUNCTIONS.register("everlasting_review_body", () -> EverlastingReviewGameTests::body);
        FUNCTIONS.register("everlasting_review_trade", () -> EverlastingReviewGameTests::trade);
    }

    private EverlastingReviewGameTests() {}

    private static ServerPlayer player(GameTestHelper h, int sequence) {
        ServerPlayer p = EverlastingOratoryGameTests.player(h, sequence);
        p.getAbilities().instabuild = false;
        return p;
    }

    /** What is great has time to answer between two Hushed Words, what is small has none. */
    private static void hushed(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.INITIATOR);
        ServerLevel sl = h.getLevel();
        Mob one = EverlastingOratoryGameTests.mob(h, EntityTypes.VINDICATOR, 1.5, 2.5, 100);
        EverlastingInitiationGameTests.lookAt(p, one);
        EverlastingWords.word(p, sl, Heaven.SILVER);
        Silence.lift(one);
        EverlastingWords.word(p, sl, Heaven.SILVER);
        h.assertTrue(Silence.isSilenced(one), "A small one is hushed again at once");
        Silence.lift(one);

        TestKit.health(one, 300, 300);
        EverlastingWords.word(p, sl, Heaven.SILVER);
        h.assertTrue(Silence.isSilenced(one) && Blind.isBlind(one), "A great one is hushed");
        Silence.lift(one);
        float before = one.getHealth();
        one.invulnerableTime = 0;
        EverlastingWords.word(p, sl, Heaven.SILVER);
        h.assertTrue(!Silence.isSilenced(one) && one.getHealth() < before, "And then it only hurts for a while");
        h.runAfterDelay(EverlastingWords.HUSHED_BLIND + EverlastingWords.HUSHED_BREATH + 2, () -> {
            EverlastingInitiationGameTests.lookAt(p, one);
            EverlastingWords.word(p, sl, Heaven.SILVER);
            h.assertTrue(Silence.isSilenced(one), "It has had its answer");
            h.succeed();
        });
    }

    /** A host that gives back every blow it takes: The Judge's bite is no blow of its owner's hand, and its answer no deed of the host's. */
    private static void judge(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.PHILOSOPHER);
        p.getAbilities().invulnerable = false;
        Mob host = EverlastingOratoryGameTests.mob(h, EntityTypes.VINDICATOR, 1.5, 2.5, 140);
        Implanted sentence = EverlastingSecrets.implant(p, host, Heaven.BRONZE);
        h.assertTrue(sentence != null && LivingSecrets.of(Heaven.BRONZE).strikes != null, "The Judge sits in it");
        sentence.ripen();
        int[] given = {0};
        Consumer<LivingDamageEvent> thorns = event -> {
            if (event.getEntity() != host || event.getSource().getEntity() != p || given[0] >= 20) return;
            given[0]++;
            strikes(host, p);
        };
        var listening = LivingDamageEvent.BUS.addListener(thorns);
        try {
            strikes(host, p);
        } finally {
            LivingDamageEvent.BUS.removeListener(listening);
        }
        h.assertTrue(given[0] == 1, "Bitten once for one blow: " + given[0]);
        h.succeed();
    }

    private static void strikes(LivingEntity from, ServerPlayer at) {
        at.setHealth(at.getMaxHealth());
        at.invulnerableTime = 0;
        at.hurt(from.damageSources().mobAttack(from), 4);
    }

    /** A player who has been lived in is free at once, and nobody's for a while. */
    private static void body(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.ATTENDANT), held = player(h, Everlasting.SECRET_TRANSMITTER);
        h.addCleanup(ok -> EverlastingBodies.leave(p));
        h.assertTrue(EverlastingBodies.whyNot(p, held).isEmpty(), "There is room: " + EverlastingBodies.whyNot(p, held));
        h.assertTrue(EverlastingBodies.enter(p, held, EverlastingBodies.JOURNEY) && Root.has(held, RootRestriction.ABILITIES), "Held");
        EverlastingBodies.leave(p);
        h.assertFalse(Root.has(held, RootRestriction.MOVE) || Root.has(held, RootRestriction.ABILITIES), "Free as soon as nobody is in there");
        h.assertFalse(EverlastingBodies.whyNot(p, held).isEmpty(), "Not again at once");
        h.succeed();
    }

    /** Trading places asks for its own price, not for that of a new body. */
    private static void trade(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.MESSENGER);
        Mob body = EverlastingPhilosophy.think(p, h.getLevel(), h.absoluteVec(new Vec3(1.5, 1, 2.5)));
        h.assertTrue(body != null, "It is there");
        SoulCore.setSpiritualityQuietly(p, EverlastingPhilosophy.TRADE_COST + 500);
        EverlastingInitiationGameTests.lookAt(p, body);
        h.assertTrue(Everlasting.PHILOSOPHY.cast(p, Everlasting.PHILOSOPHY.entry("i_think")) == AbilityWheel.Result.FREE, "Enough to trade places");
        h.assertTrue(TestKit.near(SoulCore.getSpirituality(p), 500, 1), "And that is what it takes: " + SoulCore.getSpirituality(p));
        h.succeed();
    }
}
