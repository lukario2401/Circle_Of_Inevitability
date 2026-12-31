package net.lukario.circleofinevitability.menu;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * A question that waits for a player's answer without taking over their screen: a line in their chat with [Answer] on it. A click, or /beyonder answer,
 * opens the list of everything that still waits. For a prayer, an offer, a decision about something that happens while they fight:
 *
 *   Asked.of("Dana", 1200)                                              // about whom or what; it waits a minute
 *           .option("icons/calm", "Calm", "free", you -> ...)           // icon, name, a second line, what happens
 *           .option("icons/yourself", "Yourself", "8000", you -> ...)
 *           .ask(player, Component.literal("Dana prays to you."));
 *
 *   Asked.drop(player, "Dana");       Asked.waiting(player)             // how many wait
 *
 * One answer settles a question. A newer question about the same replaces the old one. Not saved.
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class Asked {

    private record Option(String icon, String name, String detail, Consumer<ServerPlayer> does) {}

    private static final Map<UUID, List<Asked>> WAITING = new HashMap<>();

    private final String about;
    private final int ticks;
    private final List<Option> options = new ArrayList<>();
    private long until;

    private Asked(String about, int ticks) {
        this.about = about;
        this.ticks = ticks;
    }

    public static Asked of(String about, int ticks) { return new Asked(about, ticks); }

    public Asked option(String icon, String name, String detail, Consumer<ServerPlayer> does) {
        options.add(new Option(icon, name, detail, does));
        return this;
    }

    public void ask(ServerPlayer player, Component says) {
        until = player.level().getServer().getTickCount() + ticks;
        drop(player, about);
        WAITING.computeIfAbsent(player.getUUID(), id -> new ArrayList<>()).add(this);
        player.sendSystemMessage(says.copy().append(" ").append(Component.literal("[Answer]").withStyle(style -> style.withColor(ChatFormatting.GOLD).withClickEvent(new ClickEvent.RunCommand("/beyonder answer")))));
    }

    public static void drop(ServerPlayer player, String about) { if (WAITING.containsKey(player.getUUID())) WAITING.get(player.getUUID()).removeIf(one -> one.about.equals(about)); }

    private static List<Asked> open(ServerPlayer player) {
        List<Asked> all = WAITING.getOrDefault(player.getUUID(), new ArrayList<>());
        all.removeIf(one -> one.until < player.level().getServer().getTickCount());
        return all;
    }

    public static int waiting(ServerPlayer player) { return open(player).size(); }

    /** /beyonder answer. How many questions wait. */
    public static int show(ServerPlayer player) {
        List<Asked> all = List.copyOf(open(player));
        if (all.isEmpty()) {
            player.sendSystemMessage(Component.literal("Nothing waits for your answer."));
            return 0;
        }
        AbilityList list = AbilityList.create("asked").title(all.size() == 1 ? all.getFirst().about : "What waits for you").hint("One answer for each");
        List<Runnable> does = new ArrayList<>();
        for (Asked one : all) for (Option option : one.options) {
            list.row(option.icon, all.size() == 1 ? option.name : one.about + ": " + option.name, option.detail);
            does.add(() -> one.answers(player, option.name));
        }
        list.onPick((you, picks) -> { if (!picks.isEmpty()) does.get(picks.getFirst()).run(); }).open(player);
        return all.size();
    }

    private void answers(ServerPlayer player, String option) {
        if (!open(player).remove(this)) return;
        for (Option one : options) if (one.name.equals(option)) {
            one.does.accept(player);
            return;
        }
    }

    /** The same without the list: answers the question about 'about' with that option. False: it does not wait any more. */
    public static boolean answer(ServerPlayer player, String about, String option) {
        for (Asked one : List.copyOf(open(player))) if (one.about.equals(about)) {
            one.answers(player, option);
            return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onAskedLogout(PlayerEvent.PlayerLoggedOutEvent event) { WAITING.remove(event.getEntity().getUUID()); }

    @SubscribeEvent
    public static void onAskedStopped(ServerStoppedEvent event) { WAITING.clear(); }
}
