package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * The dormant rules every part of the Mist Sphere must agree on (part 10): held in either hand it acts in full; carried
 * anywhere else it works at half strength (ChaosMist.power) and its Gray bar fills at a quarter (ChaosMist.rate); not on
 * you, nothing. Checked through each part's own code as it joins: the core, the downsides' strength, the Vortex (part 6),
 * Guilt's damage bonus (part 4) and the Hungry Mist (downside 4). Run with -PonlyTests=chaos_mist*.
 */
public final class ChaosMistDormantGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("chaos_mist_dormant_numbers", () -> ChaosMistDormantGameTests::numbers);
        FUNCTIONS.register("chaos_mist_dormant_every_hold", () -> ChaosMistDormantGameTests::everyHold);
        FUNCTIONS.register("chaos_mist_dormant_downside_strength", () -> ChaosMistDormantGameTests::downsideStrength);
        FUNCTIONS.register("chaos_mist_dormant_gray_quarter", () -> ChaosMistDormantGameTests::grayQuarter);
        FUNCTIONS.register("chaos_mist_dormant_gray_none", () -> ChaosMistDormantGameTests::grayNone);
        FUNCTIONS.register("chaos_mist_dormant_vortex_full", () -> ChaosMistDormantGameTests::vortexFull);
        FUNCTIONS.register("chaos_mist_dormant_vortex_half", () -> ChaosMistDormantGameTests::vortexHalf);
        FUNCTIONS.register("chaos_mist_dormant_vortex_hunger", () -> ChaosMistDormantGameTests::vortexHunger);
        FUNCTIONS.register("chaos_mist_dormant_vortex_look_not_white", () -> ChaosMistDormantGameTests::vortexLookNotWhite);
        FUNCTIONS.register("chaos_mist_dormant_white_mist_wait", () -> ChaosMistDormantGameTests::whiteMistWait);
    }
    private ChaosMistDormantGameTests() {}

    private static final Uniqueness U = ChaosMist.UNIQUENESS;

    private static ServerPlayer bearer(GameTestHelper h, Hold hold, String name) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, hold, name);
        GrayBar.set(p, 0);
        return p;
    }

    /** The plan's numbers: half strength and a quarter of the fill when carried, like the Hanged Man and the die. */
    private static void numbers(GameTestHelper h) {
        h.assertTrue(ChaosMistTuning.AWAKE_POWER == 1 && ChaosMistTuning.CARRIED_POWER == .5, "Power 1 held, 0.5 carried");
        h.assertTrue(ChaosMistTuning.AWAKE_RATE == 1 && ChaosMistTuning.CARRIED_RATE == .25, "Rate 1 held, 0.25 carried");
        h.assertTrue(ChaosMistTuning.power(true) == 1 && ChaosMistTuning.power(false) == .5, "ChaosMistTuning.power");
        h.assertTrue(ChaosMistTuning.rate(true) == 1 && ChaosMistTuning.rate(false) == .25, "ChaosMistTuning.rate");
        h.succeed();
    }

    /** Main hand and off hand wake it, the inventory and the armour slots leave it dormant, nothing means nothing. */
    private static void everyHold(GameTestHelper h) {
        for (Hold hold : new Hold[]{Hold.HAND, Hold.OFF_HAND, Hold.INVENTORY, Hold.NONE}) {   // not WORN: it has no worn slot
            ServerPlayer p = bearer(h, hold, "cmd-" + hold.name().toLowerCase().replace("_", ""));
            boolean held = hold == Hold.HAND || hold == Hold.OFF_HAND;
            boolean on = hold != Hold.NONE;
            float power = held ? 1f : on ? .5f : 0f, rate = held ? 1f : on ? .25f : 0f;
            h.assertTrue(ChaosMist.awake(p) == held, hold + ": awake " + held);
            h.assertTrue(ChaosMist.onPlayer(p) == on && ChaosMist.carries(p) == on, hold + ": on the player " + on);
            h.assertTrue(ChaosMist.power(p) == power, hold + ": power " + power + ", got " + ChaosMist.power(p));
            h.assertTrue(ChaosMist.rate(p) == rate, hold + ": rate " + rate + ", got " + ChaosMist.rate(p));
        }
        h.succeed();
    }

    /** The downsides act at the sphere's power: in full held, half carried (Wielder.strength reads the potency). */
    private static void downsideStrength(GameTestHelper h) {
        ServerPlayer held = bearer(h, Hold.HAND, "cm-dorm-str-h");
        ServerPlayer carried = bearer(h, Hold.INVENTORY, "cm-dorm-str-c");
        Wielder wh = UniquenessTestKit.wielder(held, U), wc = UniquenessTestKit.wielder(carried, U);
        h.assertTrue(TestKit.near(wh.strength(), 1), "Held: downsides in full, got " + wh.strength());
        h.assertTrue(TestKit.near(wc.strength(), ChaosMistTuning.CARRIED_POWER), "Carried: downsides at half, got " + wc.strength());
        h.assertTrue(wh.suffering() && wc.suffering(), "Both suffer the downsides (survival, carried)");
        h.succeed();
    }

    /** Every Gray gain is scaled the same way: a quarter carried. */
    private static void grayQuarter(GameTestHelper h) {
        ServerPlayer held = bearer(h, Hold.OFF_HAND, "cm-dorm-gray-h");
        ServerPlayer carried = bearer(h, Hold.INVENTORY, "cm-dorm-gray-c");
        double deal = ChaosMistTuning.GRAY_PER_DEAL;
        GrayBar.add(held, deal);
        GrayBar.add(carried, deal);
        h.assertTrue(TestKit.near(GrayBar.get(held), deal), "Held (off hand): a deal's full " + deal + " Gray, got " + GrayBar.get(held));
        h.assertTrue(TestKit.near(GrayBar.get(carried), deal * ChaosMistTuning.CARRIED_RATE), "Carried: a quarter, got " + GrayBar.get(carried));
        // forty deals carried still only fill what ten held would
        for (int i = 0; i < 39; i++) GrayBar.add(carried, deal);
        h.assertTrue(TestKit.near(GrayBar.get(carried), Math.min(GrayBar.max(), 40 * deal * ChaosMistTuning.CARRIED_RATE)),
                "Forty deals carried = ten held, got " + GrayBar.get(carried));
        h.succeed();
    }

    /** Without the sphere on them no gain lands at all; exact changes (costs, tests) still do. */
    private static void grayNone(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.NONE, "cm-dorm-gray-n");
        h.assertTrue(GrayBar.add(p, 50) == 0 && GrayBar.get(p) == 0, "No sphere: no Gray");
        GrayBar.addExact(p, 10);
        h.assertTrue(TestKit.near(GrayBar.get(p), 10), "addExact ignores the rate");
        h.succeed();
    }

    /** Weaves a Vortex for one player holding the sphere as 'hold', with a still zombie in reach. Ended at cleanup. */
    private static ServerPlayer woven(GameTestHelper h, Hold hold, String name) {
        ServerPlayer p = bearer(h, hold, name);
        Zombie z = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 2), 40, 40);
        z.setNoAi(true);
        h.addCleanup(ok -> ChaosMistVortex.end(p));
        p.getFoodData().setFoodLevel(20);
        p.getFoodData().setSaturation(0);
        GrayBar.set(p, GrayBar.max());
        h.assertTrue(ChaosMistVortex.weave(p), hold + ", a full bar and a zombie near: woven");
        VortexWeb.Woven w = VortexWeb.of(p);
        h.assertTrue(w != null, "The web stands");
        h.assertTrue(GrayBar.get(p) == 0, "It spent the whole bar");
        return p;
    }

    /** Woven held: the full time and power. */
    private static void vortexFull(GameTestHelper h) {
        VortexWeb.Woven w = VortexWeb.of(woven(h, Hold.HAND, "cm-dorm-vtx-h"));
        int full = ChaosMistTuning.VORTEX_SECONDS * 20;
        h.assertTrue(TestKit.near(w.power(), 1), "Woven at power 1, got " + w.power());
        h.assertTrue(Math.abs(w.ticksLeft() - full) <= 1, "Held: " + full + " ticks, got " + w.ticksLeft());
        h.succeed();
    }

    /** Woven carried: half as long (part 6 reads ChaosMist.power), and its bonus at half. */
    private static void vortexHalf(GameTestHelper h) {
        VortexWeb.Woven w = VortexWeb.of(woven(h, Hold.INVENTORY, "cm-dorm-vtx-c"));
        int half = (int) Math.round(ChaosMistTuning.VORTEX_SECONDS * 20 * ChaosMistTuning.CARRIED_POWER);
        h.assertTrue(TestKit.near(w.power(), ChaosMistTuning.CARRIED_POWER), "Woven at power 0.5, got " + w.power());
        h.assertTrue(Math.abs(w.ticksLeft() - half) <= 1, "Carried: " + half + " ticks, got " + w.ticksLeft());
        h.succeed();
    }

    /** A real web feeds the Hungry Mist: its entry and a second's worth (held), half of it carried; nothing once it ends. */
    private static void vortexHunger(GameTestHelper h) {
        for (Hold hold : new Hold[]{Hold.HAND, Hold.INVENTORY}) {
            ServerPlayer p = (woven(h, hold, hold == Hold.HAND ? "cm-dorm-hun-h" : "cm-dorm-hun-c"));
            h.assertTrue(ChaosMistHunger.Drain.VORTEX.on(p), hold + ": the Hungry Mist sees the web");
            double first = (ChaosMistTuning.VORTEX_ENTRY_FOOD + ChaosMistTuning.VORTEX_FOOD_PER_SECOND) * ChaosMist.power(p);
            double asked = ChaosMistHunger.second(UniquenessTestKit.wielder(p, U));
            h.assertTrue(TestKit.near(asked, first), hold + ": " + first + " points, got " + asked);
            ChaosMistVortex.end(p);
            h.assertTrue(!ChaosMistHunger.Drain.VORTEX.on(p), hold + ": ended, the drain stops");
            h.assertTrue(ChaosMistHunger.second(UniquenessTestKit.wielder(p, U)) == 0, hold + ": nothing asked after the web ends");
        }
        h.succeed();
    }

    /** The Vortex's mist look (part 5's look-only layer) is not White Mist: inside the web only the Vortex's price is paid. */
    private static void vortexLookNotWhite(GameTestHelper h) {
        ServerPlayer p = woven(h, Hold.HAND, "cm-dorm-look");
        h.assertTrue(ChaosMistHunger.Drain.VORTEX.on(p), "The web stands");
        h.assertTrue(!ChaosMistHunger.Drain.MIST_FORM.on(p), "Its mist look does not count as White Mist form");
        h.succeed();
    }

    /** Carried, the White Mist's wait is WHITE_MIST_DORMANT_COOLDOWN_SCALE times longer (part 5's dormant rule). */
    private static void whiteMistWait(GameTestHelper h) {
        ServerPlayer held = bearer(h, Hold.OFF_HAND, "cm-dorm-wm-h");
        ServerPlayer carried = bearer(h, Hold.INVENTORY, "cm-dorm-wm-c");
        int full = (int) Math.round(ChaosMistTuning.WHITE_MIST_COOLDOWN_SECONDS * 20);
        h.assertTrue(WhiteMist.cooldownTicks(held) == full, "Held: " + full + " ticks, got " + WhiteMist.cooldownTicks(held));
        int longer = (int) Math.round(ChaosMistTuning.WHITE_MIST_COOLDOWN_SECONDS * ChaosMistTuning.WHITE_MIST_DORMANT_COOLDOWN_SCALE * 20);
        h.assertTrue(WhiteMist.cooldownTicks(carried) == longer, "Carried: " + longer + " ticks, got " + WhiteMist.cooldownTicks(carried));
        h.assertTrue(WhiteMist.ready(held) && WhiteMist.ready(carried), "Both ready before any turn");
        h.succeed();
    }
}
