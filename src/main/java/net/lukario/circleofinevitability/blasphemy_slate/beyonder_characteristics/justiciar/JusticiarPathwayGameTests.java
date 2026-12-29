package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.justiciar;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Decree;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/** The Justiciar's Order wheel (JusticiarPathwayOrder). Run: ./gradlew runGameTestServer -PjusticiarPathwayTests */
public final class JusticiarPathwayGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("hand_of_order_costs", () -> JusticiarPathwayGameTests::costs);
        FUNCTIONS.register("hand_of_order_court_adjourns", () -> JusticiarPathwayGameTests::courtAdjourns);
    }

    private JusticiarPathwayGameTests() {}

    /** The costs from Sequence 2 up against the bars (docs/pathways/JUSTICIAR.md, "How it is laid out"). */
    private static void costs(GameTestHelper h) {
        AbilityWheel wheel = AbilityWheel.find("hand_of_order_order");
        for (AbilityWheel.Entry entry : wheel.entries()) {
            h.assertTrue(entry.cost() <= Beyonder.maxSpirituality(entry.sequence()), entry.key() + " fits the bar it unlocks at");
        }
        float recast = JusticiarPathway.QUICK_CAST_COST;
        float one = Beyonder.maxSpirituality(JusticiarPathwayOrder.QUELL_SEQUENCE);
        float zero = Beyonder.maxSpirituality(JusticiarPathwayOrder.COURT_SEQUENCE);
        h.assertTrue(JusticiarPathwayOrder.QUELL_COST * recast <= one, "Quell Disorder can be recast on a full bar at 1");
        h.assertTrue(JusticiarPathwayOrder.PROXY_COST * recast * JusticiarPathway.JURISDICTION_DISCOUNT > zero,
                "Order Proxy can never be recast past its cooldown, even at 0 in a Jurisdiction");
        h.succeed();
    }

    /** The Court is paid for once; picked again, or recast, it adjourns for free, whatever its cooldown and the bar. */
    private static void courtAdjourns(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "court-test");
        SoulCore.setPathway(p, JusticiarPathway.PATHWAY);
        SoulCore.setSequence(p, JusticiarPathwayOrder.COURT_SEQUENCE);
        h.addCleanup(ok -> Decree.close(p, JusticiarPathwayOrder.COURT));
        AbilityWheel wheel = AbilityWheel.find("hand_of_order_order");
        AbilityWheel.Entry court = wheel.entry("court_of_judgment");
        float full = Beyonder.maxSpirituality(p);
        SoulCore.setSpiritualityQuietly(p, full);
        h.assertTrue(wheel.cast(p, court) == AbilityWheel.Result.DONE && Decree.isWritten(p, JusticiarPathwayOrder.COURT), "The Court sits");
        float paid = full - SoulCore.getSpirituality(p);
        h.assertTrue(TestKit.near(paid, Spells.costFor(p, JusticiarPathwayOrder.COURT_COST), 1), "Paid: " + paid);
        SoulCore.setSpiritualityQuietly(p, 100f);
        h.assertTrue(wheel.cast(p, court, true, JusticiarPathway.QUICK_CAST_COST) == AbilityWheel.Result.FREE
                && !Decree.isWritten(p, JusticiarPathwayOrder.COURT), "It adjourns");
        h.assertTrue(TestKit.near(SoulCore.getSpirituality(p), 100f, 1), "...for free");
        SoulCore.setSpiritualityQuietly(p, full);
        h.assertTrue(wheel.cast(p, court) == AbilityWheel.Result.REFUSED, "A new Court waits for the cooldown");
        h.succeed();
    }
}
