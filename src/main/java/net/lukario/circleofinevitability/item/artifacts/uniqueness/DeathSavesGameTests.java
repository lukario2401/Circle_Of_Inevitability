package net.lukario.circleofinevitability.item.artifacts.uniqueness;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.BlackEmperor;
import net.lukario.circleofinevitability.item.artifacts.RedPriest;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * Real-server checks for the shared helpers DeathSaves (combat), Charges and SequenceGate. Named artifact_helpers_*,
 * so -PartifactTests runs them; each has a test_instance JSON named after it.
 */
public final class DeathSavesGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("artifact_helpers_death_saves_check", () -> DeathSavesGameTests::check);
        FUNCTIONS.register("artifact_helpers_death_saves_blow", () -> DeathSavesGameTests::blow);
        FUNCTIONS.register("artifact_helpers_death_saves_grace", () -> DeathSavesGameTests::grace);
        FUNCTIONS.register("artifact_helpers_charges", () -> DeathSavesGameTests::charges);
        FUNCTIONS.register("artifact_helpers_sequence_gate", () -> DeathSavesGameTests::sequenceGate);
    }
    private DeathSavesGameTests() {}

    /** /kill and a uniqueness's own price are never caught; an ordinary blow is; a spectator is not. */
    private static void check(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "saves-check");
        ServerLevel sl = h.getLevel();
        var sources = sl.damageSources();
        h.assertTrue(DeathSaves.check(p, sources.generic()).ok(), "An ordinary blow may be saved from");
        h.assertTrue(!DeathSaves.check(p, sources.genericKill()).ok(), "/kill is never saved from");
        h.assertTrue(!DeathSaves.check(p, sources.fellOutOfWorld()).ok(), "The void is not, without voidToo");
        h.assertTrue(DeathSaves.check(p, sources.fellOutOfWorld()).voidToo().ok(), "The void is, with voidToo");
        Uniqueness u = RedPriest.UNIQUENESS;
        h.assertTrue(!DeathSaves.check(p, u.damage(sl)).price(u).ok(), "A uniqueness's own price is never saved from");
        h.assertTrue(!DeathSaves.check(null, sources.generic()).ok(), "No one: nothing to save");
        h.assertTrue(DeathSaves.check(p, sources.generic()).claim(), "With no Decree, claim goes ahead");
        h.assertTrue(DeathSaves.allowed(p, sources.generic(), false) && DeathSaves.spend(p), "The short form agrees");
        h.succeed();
    }

    /** The blow is noted and undone: back to the health before it, or the fallback share without one. */
    private static void blow(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "saves-blow");
        DeathSaves.forget(p.getUUID());
        DeathSaves.noteBlow(p, 14f, 30f);
        h.assertTrue(TestKit.near(DeathSaves.healthBefore(p, 0f), 14f), "healthBefore reads the noted blow");
        h.assertTrue(TestKit.near(DeathSaves.lethalAmount(p), 30f), "lethalAmount reads the noted blow");
        p.setHealth(0.5f);
        h.assertTrue(TestKit.near(DeathSaves.undoBlow(p), 14f) && TestKit.near(p.getHealth(), 14f), "undoBlow puts it back");
        h.assertTrue(TestKit.near(DeathSaves.lethalAmount(p), 0f), "The blow is forgotten once undone");
        p.setHealth(0.5f);
        float fallback = p.getMaxHealth() * DeathSaves.FALLBACK_SHARE;
        h.assertTrue(TestKit.near(DeathSaves.undoBlow(p), fallback), "Without a blow it is the fallback share");

        p.setHealth(10f);
        p.invulnerableTime = 0;
        p.hurtServer(h.getLevel(), h.getLevel().damageSources().generic(), 4f);
        h.assertTrue(TestKit.near(DeathSaves.healthBefore(p, 0f), 10f), "A real hit is noted with the health before it");
        h.succeed();
    }

    /** No attack lands in the grace; /kill still does; endGrace ends it. */
    private static void grace(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "saves-grace");
        ServerLevel sl = h.getLevel();
        p.setHealth(10f);
        DeathSaves.grace(p, 40);
        h.assertTrue(DeathSaves.inGrace(p), "Grace holds");
        p.invulnerableTime = 0;
        p.hurtServer(sl, sl.damageSources().generic(), 4f);
        h.assertTrue(TestKit.near(p.getHealth(), 10f), "A blow in the grace does not land");
        DeathSaves.endGrace(p);
        p.invulnerableTime = 0;
        p.hurtServer(sl, sl.damageSources().generic(), 4f);
        h.assertTrue(p.getHealth() < 10f, "After endGrace it lands");
        h.succeed();
    }

    /** A pool of 3 recharging one per 10 ticks, and one that comes back all at once. */
    private static void charges(GameTestHelper h) {
        CompoundTag tag = new CompoundTag();
        h.assertTrue(Charges.of(tag, 0, "c", 3, 10).full(), "A new pool is full");
        h.assertTrue(Charges.of(tag, 0, "c", 3, 10).take() && Charges.of(tag, 0, "c", 3, 10).take()
                && Charges.of(tag, 0, "c", 3, 10).take(), "Three uses");
        h.assertTrue(!Charges.of(tag, 1, "c", 3, 10).take(), "Then none");
        h.assertTrue(Charges.of(tag, 5, "c", 3, 10).ticksToNext() == 5, "The next comes 10 ticks after the last use");
        h.assertTrue(Charges.of(tag, 10, "c", 3, 10).catchUp() == 1, "One comes back at 10");
        h.assertTrue(Charges.of(tag, 30, "c", 3, 10).left() == 3, "All back by 30");
        Charges.of(tag, 30, "c", 3, 10).give(5);
        h.assertTrue(Charges.of(tag, 30, "c", 3, 10).left() == 3, "give never goes past max");

        CompoundTag daily = new CompoundTag();
        Charges.of(daily, 0, "d", 4, 100).allAtOnce().empty();
        h.assertTrue(Charges.of(daily, 99, "d", 4, 100).allAtOnce().left() == 0, "allAtOnce: none before the wait ends");
        h.assertTrue(Charges.of(daily, 100, "d", 4, 100).allAtOnce().left() == 4, "allAtOnce: all at once after it");
        h.succeed();
    }

    /** A boon's Sequence reads its uniqueness's requiredLevel; a boon no uniqueness holds is open from the start. */
    private static void sequenceGate(GameTestHelper h) {
        Uniqueness u = BlackEmperor.UNIQUENESS;
        h.assertTrue(!u.boons().isEmpty(), "The Black Emperor has boons to test with");
        UniquenessBoon boon = u.boons().get(0);
        h.assertTrue(SequenceGate.owner(boon) == u, "owner finds the uniqueness that holds the boon");
        h.assertTrue(SequenceGate.level(boon, 4) == u.requiredLevel(4), "level reads requiredLevel");
        UniquenessBoon stray = () -> Component.literal("held by no uniqueness");
        h.assertTrue(SequenceGate.owner(stray) == null && SequenceGate.level(stray, 4) == 0, "A stray boon is open from the start");
        h.succeed();
    }
}
