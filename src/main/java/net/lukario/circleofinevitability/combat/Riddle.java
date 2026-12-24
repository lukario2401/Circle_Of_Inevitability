package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.menu.AbilityMenu;
import net.minecraft.network.protocol.game.ClientboundContainerClosePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntConsumer;

/**
 * A riddle: a question that fills a player's screen, with two to six answers to click (or keys 1 to 6). For a sphinx, a bargain that must be
 * struck now, a trial, a question from which nobody looks away. (combat/SidePrompt is the polite one: yes or no, at the side.)
 *
 *   Riddle.ask(player, "What are you waiting for?", List.of(
 *           new Riddle.Answer("icons/clock", "The end", "It has a patient sound."),        // picture, answer, hover text ("" for none)
 *           new Riddle.Answer("icons/door", "You", "")),
 *           160, chosen -> { if (chosen == 1) letIn(player); });      // 0, 1, 2... or Riddle.NONE. False: they are being asked already
 *   Riddle.isAsked(player)     Riddle.withdraw(player)                 // taken back: NONE, and the screen closes
 *
 * 'chosen' runs once, on the server thread. NONE: they let it pass, left, died, or it was withdrawn. Whoever only closes the screen is
 * asked again after AGAIN ticks. It can be answered while silenced or rooted. It does not hold them still: status/Statue does.
 * Pictures as in menu/AbilityMenu, which draws it. Keep the question under 65 letters and an answer under 25: the title is one line.
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Riddle {
    /** What 'chosen' is told when there was no answer. */
    public static final int NONE = -1;
    /** A screen that was closed comes back after this many ticks at most. */
    private static final int AGAIN = 40;
    private static final int ICON = 40, APART = 110;

    /** icon: a picture under textures/gui without ".png". hint: shown under the mouse. */
    public record Answer(String icon, String text, String hint) {}

    private record Asked(ServerPlayer player, AbilityMenu menu, long until, IntConsumer chosen) {}

    private static final Map<UUID, Asked> OPEN = new HashMap<>();

    private Riddle() {}

    /** Asks. False (and nothing is asked) while another one waits for them. */
    public static boolean ask(ServerPlayer player, String question, List<Answer> answers, int ticks, IntConsumer chosen) {
        if (isAsked(player) || answers.isEmpty()) return false;
        AbilityMenu menu = AbilityMenu.create("riddle").title(question).iconSize(ICON).castsWhileSilenced(one -> true);
        for (int i = 0; i < answers.size(); i++) {
            int number = i;
            Answer answer = answers.get(i);
            int x = Math.round((i - (answers.size() - 1) / 2f) * APART);
            menu.option(answer.icon, answer.text, x, 0, (who, level) -> {
                Asked asked = OPEN.get(who.getUUID());
                if (asked != null && asked.menu == menu) answer(who, number);      // not one from before
            }).description(who -> answer.hint);
        }
        OPEN.put(player.getUUID(), new Asked(player, menu, player.level().getGameTime() + ticks, chosen));
        menu.open(player);
        return true;
    }

    public static boolean isAsked(ServerPlayer player) { return OPEN.containsKey(player.getUUID()); }

    /** The question is taken back and the screen closes. */
    public static void withdraw(ServerPlayer player) { close(player, NONE); }

    /** Their answer (from the screen, or a test). Nothing happens when they were not asked anything. */
    public static void answer(ServerPlayer player, int number) { close(player, number); }

    private static void close(ServerPlayer player, int chosen) {
        Asked asked = OPEN.remove(player.getUUID());
        if (asked == null) return;
        if (chosen == NONE) shut(player);
        try {
            asked.chosen.accept(chosen);
        } catch (Exception e) {
            CircleOfInevitability.LOGGER.error("The answer to a riddle failed", e);
        }
    }

    /** The screen goes. A chest that was open behind it is closed on the server too, or they could go on using it unseen. */
    private static void shut(ServerPlayer player) {
        if (player.connection == null || player.isRemoved()) return;
        if (player.containerMenu != player.inventoryMenu) player.closeContainer();
        else player.connection.send(new ClientboundContainerClosePacket(player.containerMenu.containerId));
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onRiddleServerTick(TickEvent.ServerTickEvent.Post event) {
        for (Asked asked : List.copyOf(OPEN.values())) {
            long left = asked.until - asked.player.level().getGameTime();
            if (left <= 0) withdraw(asked.player);
            else if (left % AGAIN == 0) asked.menu.open(asked.player);
        }
    }

    @SubscribeEvent
    public static void onRiddleDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) withdraw(player);
    }

    @SubscribeEvent
    public static void onRiddleLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) withdraw(player);
    }

    @SubscribeEvent
    public static void onRiddleServerStops(ServerStoppingEvent event) {
        OPEN.clear();
    }
}
