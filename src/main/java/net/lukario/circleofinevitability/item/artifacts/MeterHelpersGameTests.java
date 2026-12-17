package net.lukario.circleofinevitability.item.artifacts;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.artifacts.death.DeathLantern;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.DoomClock;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.StandardMeter;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Real-server checks for the shared meter helpers: DoomClock (the countdown at a full meter), the standard meter
 * preset (Uniqueness.standardMeter) and Uniqueness.is / wornBy.
 */
public final class MeterHelpersGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("doom_clock_counts", () -> MeterHelpersGameTests::doomClockCounts);
        FUNCTIONS.register("doom_clock_resets", () -> MeterHelpersGameTests::doomClockResets);
        FUNCTIONS.register("doom_clock_ends_once", () -> MeterHelpersGameTests::doomClockEndsOnce);
        FUNCTIONS.register("doom_clock_on_the_four", () -> MeterHelpersGameTests::doomClockOnTheFour);
        FUNCTIONS.register("standard_meter_preset", () -> MeterHelpersGameTests::standardMeterPreset);
        FUNCTIONS.register("standard_meter_worn_by", () -> MeterHelpersGameTests::wornBy);
    }
    private MeterHelpersGameTests() {}

    /** The Red Priest carries the test clocks: any uniqueness with a downside active from the first level would do. */
    private static final Uniqueness U = RedPriest.UNIQUENESS;

    private static ServerPlayer player(GameTestHelper h) {
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "meter-helpers-test"), false);
        ServerPlayer p = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), cookie.gameProfile(), cookie.clientInformation()) {
            @Override public boolean isClientAuthoritative() { return false; }
        };
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        h.getLevel().getServer().getPlayerList().placeNewPlayer(connection, p, cookie);
        p.setGameMode(GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, .5));
        p.setPos(at.x, at.y, at.z);
        p.setNoGravity(true);
        h.addCleanup(ok -> p.discard());
        return p;
    }

    /** A Red Priest wielder at a full meter (read fresh: a Wielder holds the meter as it was when made). */
    private static Wielder full(ServerPlayer p) {
        U.setCorruption(p, Uniqueness.MAX);
        return U.wielder(p.level(), p, SealedArtifacts.carried(p, U.id()));
    }

    /** What a test clock did. */
    private static final class Seen {
        int starts, ends;
        final List<Integer> warnings = new ArrayList<>();
    }

    private static DoomClock clock(Seen seen, int seconds) {
        return DoomClock.of("test_doom_clock", "test_doom_clock", "Test clock", 0xFFFFFF, seconds)
                .starts(w -> seen.starts++)
                .warnAt(3)
                .warns(left -> { seen.warnings.add(left); return Component.literal(left + " seconds left."); })
                .ends(w -> seen.ends++);
    }

    private static void doomClockCounts(GameTestHelper h) {
        ServerPlayer p = player(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(U.item()));
        Seen seen = new Seen();
        DoomClock clock = clock(seen, 5);
        clock.second(RedPriest.FINAL_CONQUEST, full(p));
        h.assertTrue(clock.elapsed(full(p)) == 1 && clock.running(full(p)) && seen.starts == 1, "A full meter starts it");
        h.assertTrue(clock.left(full(p)) == 4, "Four seconds of five are left");
        clock.second(RedPriest.FINAL_CONQUEST, full(p));
        h.assertTrue(seen.warnings.equals(List.of(3)), "It warns at 3 seconds left");
        clock.buy(full(p), 10);
        h.assertTrue(clock.elapsed(full(p)) == 1, "A kill buys time, never past the start");
        for (int i = 0; i < 3; i++) clock.second(RedPriest.FINAL_CONQUEST, full(p));
        h.assertTrue(seen.ends == 0 && seen.starts == 1 && seen.warnings.size() == 2, "Not over yet; no second start");
        clock.second(RedPriest.FINAL_CONQUEST, full(p));
        h.assertTrue(seen.ends == 1 && clock.left(full(p)) == 0, "At zero its end comes");
        clock.second(RedPriest.FINAL_CONQUEST, full(p));
        h.assertTrue(seen.ends == 2, "And again each second after, unless it ends once");
        clock.stop(full(p));
        h.assertTrue(!clock.running(full(p)), "Stopped, it starts over");
        U.reset(p);
        h.succeed();
    }

    private static void doomClockResets(GameTestHelper h) {
        ServerPlayer p = player(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(U.item()));
        Seen seen = new Seen();
        boolean[] pause = {false};
        DoomClock clock = clock(seen, 60).pausedWhile(w -> pause[0]);
        clock.second(RedPriest.FINAL_CONQUEST, full(p));
        clock.second(RedPriest.FINAL_CONQUEST, full(p));
        pause[0] = true;
        clock.second(RedPriest.FINAL_CONQUEST, full(p));
        h.assertTrue(clock.elapsed(full(p)) == 2, "Paused, it stands still");
        pause[0] = false;
        U.setCorruption(p, 99);
        clock.second(RedPriest.FINAL_CONQUEST, U.wielder(p.level(), p, SealedArtifacts.carried(p, U.id())));
        h.assertTrue(clock.elapsed(full(p)) == 0, "Below a full meter it starts over");
        clock.second(RedPriest.FINAL_CONQUEST, full(p));
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        U.setCorruption(p, Uniqueness.MAX);
        clock.second(RedPriest.FINAL_CONQUEST, U.wielder(p.level(), p, ItemStack.EMPTY));
        h.assertTrue(clock.elapsed(full(p)) == 0, "Put away (and not bound), it starts over");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(U.item()));
        p.setGameMode(GameType.CREATIVE);
        clock.second(RedPriest.FINAL_CONQUEST, full(p));
        h.assertTrue(clock.elapsed(full(p)) == 0 && seen.starts == 2, "Creative players are spared it");
        U.reset(p);
        h.succeed();
    }

    private static void doomClockEndsOnce(GameTestHelper h) {
        ServerPlayer p = player(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(U.item()));
        Seen seen = new Seen();
        DoomClock clock = clock(seen, 2).endsOnce();
        for (int i = 0; i < 5; i++) clock.second(RedPriest.FINAL_CONQUEST, full(p));
        h.assertTrue(seen.ends == 1, "An end that takes a while comes once");
        h.assertTrue(seen.warnings.isEmpty(), "Shorter than its first warning, it never warns");
        U.reset(p);
        h.succeed();
    }

    /** The four full-meter downsides keep their saved clocks where they were and still count by them. */
    private static void doomClockOnTheFour(GameTestHelper h) {
        ServerPlayer p = player(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(U.item()));
        Wielder w = full(p);
        RedPriest.FINAL_CONQUEST.second(w);
        h.assertTrue(U.state(p).getIntOr(net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.FinalConquestDrawback.CLOCK, 0) == 1,
                "Final Conquest counts in its own saved key");
        RedPriest.FINAL_CONQUEST.killed(full(p), null);
        h.assertTrue(U.state(p).getIntOr(net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.FinalConquestDrawback.CLOCK, 0) == 1,
                "A kill never buys past the start");
        RedPriest.FINAL_CONQUEST.died(full(p));
        h.assertTrue(U.state(p).getIntOr(net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.FinalConquestDrawback.CLOCK, 0) == 0,
                "Dying stops it");
        U.reset(p);
        h.assertTrue(RedPriest.FINAL_CONQUEST.seconds() == 180 && Justiciar.FINAL_VERDICT.seconds() == 180
                && BlackEmperor.MAUSOLEUM.seconds() == 180, "Three minutes each");
        h.succeed();
    }

    private static void standardMeterPreset(GameTestHelper h) {
        Uniqueness[] four = {RedPriest.UNIQUENESS, Justiciar.UNIQUENESS, BlackEmperor.UNIQUENESS, DeathLantern.UNIQUENESS};
        String[] meters = {"Corruption", "Law", "Disorder", "Flame"};
        for (int i = 0; i < four.length; i++) {
            Uniqueness u = four[i];
            String name = u.name() + ": ";
            h.assertTrue(u.meter().equals(meters[i]), name + "its meter keeps its name");
            h.assertTrue(u.levels().size() == 4, name + "four levels");
            for (int level = 0; level < 4; level++)
                h.assertTrue(u.level(level).from() == StandardMeter.from(level), name + "levels at 0, 25, 50, 75");
            h.assertTrue(u.requiredLevel(0) == 3 && u.requiredLevel(1) == 2 && u.requiredLevel(2) == 2
                    && u.requiredLevel(3) == 0 && u.requiredLevel(9) == 0, name + "Sequence 0 needs the last, 1-2 the third");
            h.assertTrue(u.noReturnFrom() == 3, name + "no return from the last level");
            h.assertTrue(u.gainPerSecond() == 1 / 8.0 && u.recoverPerSecond() == .5, name + "grows 1/8 a second, fades .5");
            h.assertTrue(u.perCast(0) == .5 && u.perCast(1) == .25 && u.perCast(2) == .25 && u.perCast(3) == .1
                    && u.perCast(4) == .1 && u.perCast(5) == .05 && u.perCast(9) == .05, name + "the per-cast price by Sequence");
            h.assertTrue(u.cooldown() == 4, name + "casts every 0.2 s");
        }
        h.assertTrue(RedPriest.UNIQUENESS.level(RedPriest.EXTREME).name().equals("Extreme")
                && Justiciar.UNIQUENESS.level(Justiciar.ABSOLUTE).name().equals("Absolute")
                && BlackEmperor.UNIQUENESS.level(BlackEmperor.ANARCHY).name().equals("Anarchy")
                && DeathLantern.UNIQUENESS.level(DeathLantern.ETERNAL_SLEEP).name().equals("Eternal Sleep"), "Each keeps its level names");
        h.assertTrue(RedPriest.UNIQUENESS.level(RedPriest.LOW).rgb() == 0xD8B060
                && Justiciar.UNIQUENESS.level(Justiciar.ABSOLUTE).rgb() == 0xFFF3D0, "And its colours");
        h.assertTrue(DeathLantern.UNIQUENESS.meterHidden(), "The Death Lantern still hides its meter");
        h.succeed();
    }

    private static void wornBy(GameTestHelper h) {
        ServerPlayer p = player(h);
        Uniqueness crown = BlackEmperor.UNIQUENESS;
        ItemStack stack = new ItemStack(crown.item());
        h.assertTrue(crown.is(stack) && !crown.is(ItemStack.EMPTY) && !RedPriest.UNIQUENESS.is(stack), "is(): this one, not another");
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        h.assertTrue(!crown.wornBy(p) && crown.wornStack(p).isEmpty(), "Held is not worn");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.setItemSlot(EquipmentSlot.HEAD, stack);
        h.assertTrue(crown.wornBy(p) && crown.wornStack(p) == stack, "On the head the crown is worn");
        h.assertTrue(!UnbrokenCircle.UNIQUENESS.wornBy(p), "The Circle is not");
        p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(UnbrokenCircle.UNIQUENESS.item()));
        h.assertTrue(UnbrokenCircle.UNIQUENESS.wornBy(p) && !crown.wornBy(p), "The Circle is worn on the chest");
        h.assertTrue(!crown.wornBy(null), "Nobody wears nothing");
        h.succeed();
    }
}
