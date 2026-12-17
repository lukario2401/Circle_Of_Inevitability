package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * Real-server checks for the Fool's downsides (FoolDownsides). Run with -PfoolTests. They fail with a clear message
 * until Fool.UNIQUENESS declares the four downsides (part 10's slot in Fool.java).
 */
public final class FoolDownsideGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("fool_downside_frailty", () -> FoolDownsideGameTests::frailty);
        FUNCTIONS.register("fool_downside_worms", () -> FoolDownsideGameTests::worms);
        FUNCTIONS.register("fool_downside_losing_yourself", () -> FoolDownsideGameTests::losingYourself);
        FUNCTIONS.register("fool_downside_losing_control", () -> FoolDownsideGameTests::losingControl);
    }
    private FoolDownsideGameTests() {}

    /** The Fool's uniqueness, or a failed test that says why there is none yet. */
    private static Uniqueness fool(GameTestHelper h) {
        Uniqueness u = Fool.UNIQUENESS;
        if (u.drawbacks().stream().noneMatch(d -> d instanceof FoolDownsides.LosingControl))
            h.fail("Fool.UNIQUENESS has no FoolDownsides yet: add the four .drawback(...) lines in part 10's slot");
        return u;
    }

    private static ServerPlayer wearer(GameTestHelper h, Uniqueness u, String name) {
        ServerPlayer p = UniquenessTestKit.bearer(h, u, UniquenessTestKit.Hold.WORN, name);
        u.reset(p);
        return p;
    }

    /** A fresh Wielder (one made earlier keeps the state it was made with). */
    private static Wielder w(ServerPlayer p, Uniqueness u) {
        return UniquenessTestKit.wielder(p, u);
    }

    /** Hand-to-hand blows hurt more, by FRAILTY; magic does not. */
    private static void frailty(GameTestHelper h) {
        Uniqueness u = fool(h);
        ServerPlayer p = wearer(h, u, "frailty-test");
        Mob husk = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 1));
        FoolDownsides.SeersFrailty frailty = UniquenessTestKit.drawback(u, FoolDownsides.SeersFrailty.class);
        Wielder w = w(p, u);
        float melee = frailty.taken(w, p.damageSources().mobAttack(husk), 10);
        h.assertTrue(TestKit.near(melee, 10 * (1 + FoolDownsides.FRAILTY * w.strength())),
                "A husk's blow hurts 15% more, got " + melee);
        h.assertTrue(TestKit.near(frailty.taken(w, p.damageSources().magic(), 10), 10), "Magic hurts as usual");
        h.succeed();
    }

    /** Each haunting runs; a flicker only fakes the lights, and with none near it falls back to a whisper. */
    private static void worms(GameTestHelper h) {
        Uniqueness u = fool(h);
        ServerPlayer p = wearer(h, u, "worms-test");
        FoolDownsides.WormsOfSpirit worms = UniquenessTestKit.drawback(u, FoolDownsides.WormsOfSpirit.class);
        worms.haunt(w(p, u), FoolDownsides.FLICKER);    // no light near yet: a whisper instead
        BlockPos torch = new BlockPos(1, 1, 1);
        TestKit.setBlock(h, torch, Blocks.TORCH.defaultBlockState());
        worms.haunt(w(p, u), FoolDownsides.FLICKER);
        worms.haunt(w(p, u), FoolDownsides.WHISPER);
        worms.haunt(w(p, u), FoolDownsides.FOOTSTEPS);
        for (int i = 0; i < 200; i++) worms.second(w(p, u));
        h.runAfterDelay(20, () -> {
            h.assertTrue(h.getLevel().getBlockState(h.absolutePos(torch)).is(Blocks.TORCH), "The real torch never went out");
            h.succeed();
        });
    }

    /** Exposure follows the worn streak; carried, it is nothing. A lapse swims their view. */
    private static void losingYourself(GameTestHelper h) {
        Uniqueness u = fool(h);
        ServerPlayer p = wearer(h, u, "losing-yourself-test");
        FoolDownsides.LosingYourself losing = UniquenessTestKit.drawback(u, FoolDownsides.LosingYourself.class);
        FoolState.resetWorn(p);
        h.assertTrue(FoolDownsides.LosingYourself.exposure(w(p, u)) == 0f, "It starts at nothing");
        for (int i = 0; i < 240; i++) FoolState.countWornSecond(p);
        for (int i = 0; i < 5; i++) losing.second(w(p, u));
        float worn = FoolDownsides.LosingYourself.exposure(w(p, u));
        h.assertTrue(TestKit.near(worn, 240.0 / FoolDownsides.LOSING_FULL_AFTER, 1e-3), "Four minutes worn is a tenth, got " + worn);
        for (int i = 0; i < FoolDownsides.LOSING_FULL_AFTER; i++) FoolState.countWornSecond(p);
        h.assertTrue(FoolDownsides.LosingYourself.exposure(w(p, u)) == 1f, "Never past the worst");
        ItemStack mask = p.getItemBySlot(u.wornSlot());
        p.setItemSlot(u.wornSlot(), ItemStack.EMPTY);
        p.getInventory().add(mask);
        h.assertTrue(FoolDownsides.LosingYourself.exposure(w(p, u)) == 0f, "Not worn: no lapses");
        losing.lapse(w(p, u));
        h.assertTrue(p.hasEffect(MobEffects.NAUSEA), "A lapse swims their view");
        losing.died(w(p, u));
        h.succeed();
    }

    /** The countdown runs from the start, any kill sets it back, put away it holds its place, at 0 they lose control. */
    private static void losingControl(GameTestHelper h) {
        Uniqueness u = fool(h);
        ServerPlayer p = wearer(h, u, "losing-control-test");
        FoolDownsides.LosingControl control = UniquenessTestKit.drawback(u, FoolDownsides.LosingControl.class);
        h.assertTrue(control.clock().seconds() == 5 * 60, "Five minutes");
        for (int i = 0; i < 30; i++) control.second(w(p, u));
        h.assertTrue(control.clock().elapsed(w(p, u)) == 30, "Thirty seconds counted with no meter at all");
        h.assertTrue(!FoolDownsides.LosingControl.losing(w(p, u)), "Not lost yet");
        Mob weak = TestKit.dummy(h, EntityTypes.CHICKEN, new BlockPos(1, 1, 1), 4, 4);
        control.killed(w(p, u), weak);
        h.assertTrue(control.clock().elapsed(w(p, u)) == 1, "Any kill sets it back to the start");
        for (int i = 0; i < 10; i++) control.second(w(p, u));
        FoolDownsides.LosingControl.marionetteKilled(p);
        h.assertTrue(control.clock().elapsed(w(p, u)) == 1, "A marionette's kill counts too");

        for (int i = 0; i < 9; i++) control.second(w(p, u));
        ItemStack mask = p.getItemBySlot(u.wornSlot());
        p.setItemSlot(u.wornSlot(), ItemStack.EMPTY);
        p.getInventory().add(mask);
        for (int i = 0; i < 5; i++) control.second(w(p, u));
        h.assertTrue(control.clock().elapsed(w(p, u)) == 15, "Carried it still counts, got " + control.clock().elapsed(w(p, u)));
        p.getInventory().clearContent();
        for (int i = 0; i < 5; i++) control.second(w(p, u));
        h.assertTrue(control.clock().elapsed(w(p, u)) == 15, "Put away it holds its place");
        control.died(w(p, u));
        h.assertTrue(!control.clock().running(w(p, u)), "A death stops it");
        h.succeed();
    }
}
