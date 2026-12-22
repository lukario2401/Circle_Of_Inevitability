package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.network.CSidePromptPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A question to a player at the side of their screen, answered with two keys (Y yes, X no; both can be rebound). It
 * never blocks their view or their controls, so it can be asked in the middle of a fight. No answer in time is a no.
 *
 *   SidePrompt.ask(player, "Shadow Contract", List.of("Alex offers you a contract", "No harm between you"),
 *           stack, 160, answer -> { if (answer.yes()) sign(player); });      // false: they are already being asked something
 *   SidePrompt.isAsked(player)     SidePrompt.withdraw(player)              // taken back: answered NONE
 *
 * The answer runs once, on the server thread: YES, NO, TIME (they let it pass) or NONE (they left, died, or it was
 * withdrawn). Drawn by client/SidePromptOverlay, keys in client/SidePromptKeybindClient. Guide: docs/SPELL_KIT.md.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SidePrompt {

    public enum Answer {
        YES, NO, TIME, NONE;

        public boolean yes() {
            return this == YES;
        }
    }

    @FunctionalInterface
    public interface Answered {
        void answered(Answer answer);
    }

    private record Asked(ServerPlayer player, long until, Answered then) {}

    private static final Map<UUID, Asked> OPEN = new HashMap<>();

    private SidePrompt() {}

    /** Asks. False (and nothing is asked) while another question waits for them. */
    public static boolean ask(ServerPlayer player, String title, List<String> lines, @Nullable ItemStack item, int ticks, Answered then) {
        if (isAsked(player)) return false;
        OPEN.put(player.getUUID(), new Asked(player, player.level().getGameTime() + ticks, then));
        send(player, new CSidePromptPacket(title, lines, item == null ? ItemStack.EMPTY : item.copy(), ticks));
        return true;
    }

    public static boolean isAsked(ServerPlayer player) {
        return OPEN.containsKey(player.getUUID());
    }

    /** The question is taken back. */
    public static void withdraw(ServerPlayer player) {
        close(player, Answer.NONE);
    }

    /** Their answer (from the two keys, or a test). Nothing happens when they were not asked anything. */
    public static void answer(ServerPlayer player, boolean yes) {
        close(player, yes ? Answer.YES : Answer.NO);
    }

    private static void close(ServerPlayer player, Answer answer) {
        Asked asked = OPEN.remove(player.getUUID());
        if (asked == null) return;
        send(player, new CSidePromptPacket("", List.of(), ItemStack.EMPTY, 0));
        asked.then.answered(answer);
    }

    private static void send(ServerPlayer player, CSidePromptPacket packet) {
        PacketHandler.sendToPlayer(packet, player);
    }

    @SubscribeEvent
    public static void onSidePromptTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player)) return;
        Asked asked = OPEN.get(player.getUUID());
        if (asked != null && player.level().getGameTime() >= asked.until) close(player, Answer.TIME);
    }

    @SubscribeEvent
    public static void onSidePromptDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) close(player, Answer.NONE);
    }

    @SubscribeEvent
    public static void onSidePromptLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) close(player, Answer.NONE);
    }
}
