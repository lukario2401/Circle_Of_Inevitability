package net.lukario.circleofinevitability.item.artifacts.uniqueness;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.CastCheck;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.UnbrokenCircle;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.DeathForetoldBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.DestinedEndBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.FatedStepBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.ForeseenBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.HourStrikesBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.InModeBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.LedgerOfSufferingsBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.PentUpPowerBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.RepetitionBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.TwelveHoursBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.EchoOfPainDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.InModeDrawback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.registries.DeferredRegister;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import static net.lukario.circleofinevitability.item.artifacts.UnbrokenCircle.BEGINNING;
import static net.lukario.circleofinevitability.item.artifacts.UnbrokenCircle.END;
import static net.lukario.circleofinevitability.item.artifacts.UnbrokenCircle.PROCESS;

/**
 * Real-server checks for the cast helpers: combat/CastCheck (a cast's checks in one chain, its own refusal kept on
 * screen) and OnlyInMode (a boon or downside bound to one mode, .onlyInMode). Named artifact_helpers_*, so
 * -PartifactTests runs them.
 */
public final class CastHelpersGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("artifact_helpers_cast_check_order", () -> CastHelpersGameTests::checkOrder);
        FUNCTIONS.register("artifact_helpers_cast_check_rested", () -> CastHelpersGameTests::rested);
        FUNCTIONS.register("artifact_helpers_cast_check_quiet", () -> CastHelpersGameTests::quiet);
        FUNCTIONS.register("artifact_helpers_cast_check_refuse", () -> CastHelpersGameTests::refuse);
        FUNCTIONS.register("artifact_helpers_only_in_mode", () -> CastHelpersGameTests::onlyInMode);
        FUNCTIONS.register("artifact_helpers_only_in_mode_gates", () -> CastHelpersGameTests::gates);
        FUNCTIONS.register("artifact_helpers_only_in_mode_circle", () -> CastHelpersGameTests::circle);
    }
    private CastHelpersGameTests() {}

    private static final Uniqueness CIRCLE = UnbrokenCircle.UNIQUENESS;

    private static String text(Component c) {
        return c == null ? null : c.getString();
    }

    /** The first failing check is the refusal; later ones are not asked; it is said once; a full pass says nothing. */
    private static void checkOrder(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "cast-check-test");
        AtomicInteger fx = new AtomicInteger();
        AtomicInteger asked = new AtomicInteger();
        CastCheck.begin(p);
        CastCheck.Check refused = CastCheck.check(p).style(ChatFormatting.GRAY).fx(who -> fx.incrementAndGet())
                .form(true, "form")
                .notHidden(true, "hidden")
                .unless(true, "unless")
                .require(() -> asked.incrementAndGet() > 0, () -> Component.literal("lazy"));
        h.assertTrue("hidden".equals(text(refused.why())), "The first failure is the refusal (" + text(refused.why()) + ")");
        h.assertTrue(asked.get() == 0, "A lazy check after a failure is never asked");
        TextColor gray = TextColor.fromLegacyFormat(ChatFormatting.GRAY);
        h.assertTrue(refused.why().getStyle().getColor() != null && refused.why().getStyle().getColor().getValue() == gray.getValue(),
                "style() colours the refusal");
        h.assertTrue(fx.get() == 0 && !CastCheck.explained(p), "why() says nothing and runs no look");
        h.assertTrue(refused.refused() && !refused.ok(), "It is refused, and asking again gives the same answer");
        h.assertTrue(fx.get() == 1, "The look runs once, however often it is asked (" + fx.get() + ")");
        h.assertTrue(CastCheck.explained(p), "A said refusal marks the cast as explained");
        h.assertTrue(!CastCheck.explained(p), "...once: explained() forgets it");

        CastCheck.Check passing = CastCheck.check(p).fx(who -> fx.incrementAndGet())
                .form(true, "form").notHidden(false, "hidden").unless(false, "unless").require(true, "require")
                .require(() -> asked.incrementAndGet() > 0, () -> Component.literal("lazy"))
                .rested(0, "rests %s s").canMove("held");
        h.assertTrue(passing.ok() && passing.why() == null, "Every check passed: ok, no refusal (" + text(passing.why()) + ")");
        h.assertTrue(asked.get() == 1, "A lazy check is asked when the ones before it passed");
        h.assertTrue(fx.get() == 1 && !CastCheck.explained(p), "A pass says nothing and runs no look");

        CastCheck.Check form = CastCheck.check(p).form(false, Component.literal("needs the key")).notHidden(true, "hidden");
        h.assertTrue("needs the key".equals(text(form.why())), "A Component refusal is kept as it is");
        h.succeed();
    }

    /** rested: ticks left, rounded up to whole seconds in the line; the IntFunction form gets the ticks. */
    private static void rested(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "cast-rested-test");
        h.assertTrue("rests 3 s".equals(text(CastCheck.check(p).rested(41, "rests %s s").why())), "41 ticks are 3 s");
        h.assertTrue("rests 1 s".equals(text(CastCheck.check(p).rested(1, "rests %s s").why())), "1 tick is 1 s");
        h.assertTrue(CastCheck.check(p).rested(0, "rests %s s").ok(), "0 ticks left: rested");
        h.assertTrue(CastCheck.check(p).rested(-5, "rests %s s").ok(), "Less than 0: rested");
        h.assertTrue("ticks 30".equals(text(CastCheck.check(p).rested(30, left -> Component.literal("ticks " + left)).why())),
                "The IntFunction form gets the ticks left");
        h.assertTrue(CastCheck.seconds(0) == 0 && CastCheck.seconds(20) == 1 && CastCheck.seconds(21) == 2,
                "seconds() rounds up");
        CastCheck.explained(p);
        h.succeed();
    }

    /** quietly(false): refused without a word, still explained (no generic line after it). */
    private static void quiet(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "cast-quiet-test");
        AtomicInteger fx = new AtomicInteger();
        CastCheck.begin(p);
        CastCheck.Check quiet = CastCheck.check(p).fx(who -> fx.incrementAndGet()).quietly(false).unless(true, "never said");
        h.assertTrue(quiet.why() == null, "A quiet refusal has no line");
        h.assertTrue(quiet.refused() && fx.get() == 0, "It is refused with no look");
        h.assertTrue(CastCheck.explained(p), "...and counts as explained");
        h.assertTrue(CastCheck.check(p).quietly(true).ok(), "quietly(true) goes on");
        h.succeed();
    }

    /** refuse(...) is false and marks the cast explained; begin() clears a mark left from before. */
    private static void refuse(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "cast-refuse-test");
        ServerPlayer other = TestKit.player(h, "cast-refuse-other");
        CastCheck.begin(p);
        h.assertTrue(!CastCheck.explained(p), "A new cast starts unexplained");
        h.assertTrue(!CastCheck.refuse(p, "No."), "refuse() is false, so it can be returned");
        h.assertTrue(!CastCheck.explained(other), "Only the one refused is marked");
        h.assertTrue(CastCheck.explained(p), "The refused cast is explained");
        CastCheck.refuse(p, "No.", ChatFormatting.GOLD);
        CastCheck.begin(p);
        h.assertTrue(!CastCheck.explained(p), "begin() forgets a mark left from an earlier cast");
        h.assertTrue(!CastCheck.refuse(p, Component.literal("No.")) && CastCheck.explained(p), "The Component form marks it too");
        h.assertTrue(!CastCheck.refuseQuietly(p) && CastCheck.explained(p), "refuseQuietly marks it without a word");
        h.succeed();
    }

    /** OnlyInMode.at / in / of / unwrap, and the bound downside's appliesAt. */
    private static void onlyInMode(GameTestHelper h) {
        h.assertTrue(OnlyInMode.at(1, 1) && !OnlyInMode.at(0, 1) && OnlyInMode.at(2, OnlyInMode.EVERY), "at(): its mode, or EVERY");
        for (int mode = 0; mode < 3; mode++) {
            ServerPlayer p = UniquenessTestKit.bearer(h, CIRCLE, UniquenessTestKit.Hold.WORN, mode, "only-in-mode-" + mode);
            Wielder w = UniquenessTestKit.wielder(p, CIRCLE);
            h.assertTrue(w.corruptionLevel() == mode, "The bearer's Circle is in mode " + mode);
            for (int asked = 0; asked < 3; asked++)
                h.assertTrue(OnlyInMode.in(w, asked) == (asked == mode), "in(w, " + asked + ") in mode " + mode);
            h.assertTrue(OnlyInMode.in(w, OnlyInMode.EVERY), "in(w, EVERY) in mode " + mode);
        }

        UniquenessBoon plain = new UniquenessBoon() {
            @Override public Component describe() { return Component.literal("plain"); }
        };
        UniquenessBoon bound = plain.onlyInMode(PROCESS);
        h.assertTrue(bound instanceof InModeBoon, "onlyInMode wraps a boon");
        h.assertTrue(OnlyInMode.of(bound) == PROCESS && OnlyInMode.of(plain) == OnlyInMode.EVERY, "of(): the bound mode, else EVERY");
        h.assertTrue(OnlyInMode.unwrap(bound) == plain && OnlyInMode.unwrap(plain) == plain, "unwrap(): the boon inside");
        h.assertTrue(OnlyInMode.unwrap(plain.onlyInMode(END).onlyInMode(END)) == plain, "unwrap() goes through every layer");
        h.assertTrue("plain".equals(text(bound.describe())), "A bound boon describes itself as the one inside");
        h.assertTrue(OnlyInMode.of(new TwelveHoursBoon(BEGINNING, 12, 4, .5f, 1.1)) == BEGINNING,
                "A boon that keeps its mode says it through Bound");

        EchoOfPainDrawback echo = new EchoOfPainDrawback(OnlyInMode.EVERY, 40, .5f, 4);
        UniquenessDrawback echoBound = echo.onlyInMode(PROCESS);
        h.assertTrue(echoBound instanceof InModeDrawback, "onlyInMode wraps a downside");
        h.assertTrue(echo.appliesAt(BEGINNING) && echo.appliesAt(END), "EVERY: it applies in every mode");
        h.assertTrue(echoBound.appliesAt(PROCESS) && !echoBound.appliesAt(BEGINNING) && !echoBound.appliesAt(END),
                "Bound to the Process: it applies there alone");
        h.assertTrue(OnlyInMode.of(echoBound) == PROCESS && OnlyInMode.unwrap(echoBound) == echo, "of() and unwrap() for a downside");
        EchoOfPainDrawback inEnd = new EchoOfPainDrawback(END, 40, .5f, 4);
        h.assertTrue(inEnd.appliesAt(END) && !inEnd.appliesAt(PROCESS) && OnlyInMode.of(inEnd) == END,
                "One that keeps its mode applies there alone and says it through Bound");
        h.assertTrue(!inEnd.onlyInMode(PROCESS).appliesAt(PROCESS) && !inEnd.onlyInMode(PROCESS).appliesAt(END),
                "Both must agree: bound to another mode, it never applies");
        h.succeed();
    }

    /** A bound boon's hooks reach the boon inside only in its mode; out of it a second is an idle one. */
    private static void gates(GameTestHelper h) {
        AtomicInteger dealt = new AtomicInteger(), seconds = new AtomicInteger(), idle = new AtomicInteger(),
                turned = new AtomicInteger(), killed = new AtomicInteger();
        UniquenessBoon counting = new UniquenessBoon() {
            @Override public Component describe() { return Component.literal("counting"); }
            @Override public void second(Wielder w) { seconds.incrementAndGet(); }
            @Override public void idle(Wielder w) { idle.incrementAndGet(); }
            @Override public void turned(Wielder w, int from, int to) { turned.incrementAndGet(); }
            @Override public void killed(Wielder w, LivingEntity victim) { killed.incrementAndGet(); }
            @Override public float dealt(Wielder w, LivingEntity victim, DamageSource source, float amount) {
                dealt.incrementAndGet();
                return amount * 2;
            }
        };
        UniquenessBoon bound = counting.onlyInMode(PROCESS);
        Mob husk = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 1), 40, 40);
        DamageSource source = h.getLevel().damageSources().generic();

        Wielder outside = UniquenessTestKit.wielder(
                UniquenessTestKit.bearer(h, CIRCLE, UniquenessTestKit.Hold.WORN, BEGINNING, "gates-beginning"), CIRCLE);
        h.assertTrue(TestKit.near(bound.dealt(outside, husk, source, 5), 5) && dealt.get() == 0, "Out of its mode a blow is untouched");
        bound.second(outside);
        h.assertTrue(seconds.get() == 0 && idle.get() == 1, "Out of its mode a second is an idle one");
        bound.killed(outside, husk);
        h.assertTrue(killed.get() == 0, "Out of its mode a kill does not reach it");
        bound.turned(outside, BEGINNING, PROCESS);
        h.assertTrue(turned.get() == 1, "A turn always reaches it, so it can mark its mode beginning");

        Wielder inside = UniquenessTestKit.wielder(
                UniquenessTestKit.bearer(h, CIRCLE, UniquenessTestKit.Hold.WORN, PROCESS, "gates-process"), CIRCLE);
        h.assertTrue(TestKit.near(bound.dealt(inside, husk, source, 5), 10) && dealt.get() == 1, "In its mode the blow goes through it");
        bound.second(inside);
        bound.killed(inside, husk);
        h.assertTrue(seconds.get() == 1 && idle.get() == 1 && killed.get() == 1, "In its mode every hook reaches it");
        h.succeed();
    }

    /** The Circle's powers each belong to the phase they did before onlyInMode (the tooltip's [phase]), and none to all. */
    private static void circle(GameTestHelper h) {
        int[] perPhase = new int[3];
        for (UniquenessBoon boon : CIRCLE.boons()) {
            int phase = OnlyInMode.of(boon);
            h.assertTrue(phase >= 0 && phase < 3, OnlyInMode.unwrap(boon).getClass().getSimpleName() + " belongs to one phase");
            perPhase[phase]++;
        }
        h.assertTrue(perPhase[BEGINNING] == 6 && perPhase[PROCESS] == 7 && perPhase[END] == 8,
                "Beginning 6, Process 7, End 8 powers (" + perPhase[BEGINNING] + ", " + perPhase[PROCESS] + ", " + perPhase[END] + ")");
        expect(h, FatedStepBoon.class, PROCESS);
        expect(h, RepetitionBoon.class, PROCESS);
        expect(h, HourStrikesBoon.class, PROCESS);
        expect(h, DestinedEndBoon.class, END);
        expect(h, ForeseenBoon.class, END);
        expect(h, DeathForetoldBoon.class, END);
        expect(h, LedgerOfSufferingsBoon.class, END);
        expect(h, PentUpPowerBoon.class, BEGINNING);
        expect(h, TwelveHoursBoon.class, BEGINNING);
        for (UniquenessDrawback drawback : CIRCLE.drawbacks())
            for (int phase = 0; phase < 3; phase++)
                h.assertTrue(drawback.appliesAt(phase), OnlyInMode.unwrap(drawback).getClass().getSimpleName() + " is paid in every phase");
        h.succeed();
    }

    private static void expect(GameTestHelper h, Class<?> type, int phase) {
        UniquenessBoon found = CIRCLE.boons().stream().filter(b -> type.isInstance(OnlyInMode.unwrap(b))).findFirst().orElse(null);
        h.assertTrue(found != null, "The Circle has a " + type.getSimpleName());
        h.assertTrue(OnlyInMode.of(found) == phase, type.getSimpleName() + " belongs to phase " + phase + " (" + OnlyInMode.of(found) + ")");
    }
}
