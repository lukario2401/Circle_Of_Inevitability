package net.lukario.circleofinevitability.menu;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * How the abilities of a Pathway grow, written down once: one line for each step. The hover text of a wheel entry, the field guide and the
 * chat message on advancing all read it from here, and the numbers that change with the Sequence stand beside the words.
 *
 *   static final GrowthList GROWTH = GrowthList.of("Door");                       // the Pathway's exact name
 *   static { GROWTH.grow("blink", "Blink").at(4, "Your next cast costs a quarter less.").at(2, "You stay and fight in both places."); }
 *
 *   .description(player -> GROWTH.describe("blink", "You are somewhere else.", sequence))     // adds what it has and the next step
 *   GROWTH.hasForm("blink", sequence)           // has it taken at least one step
 *   GROWTH.stepsAt(4)                           // everything that changes at Sequence 4
 *
 * On advancing the player reads the list of what has just changed by itself: a list made with of(...) needs nothing else.
 * A number for each Sequence:
 *   static final GrowthList.Numbers DAMAGE = GrowthList.from(9, 4, 6, 8, 11, 15);   // at 9, 8, 7, 6 and 5; stronger ones keep the last
 *   DAMAGE.at(sequence)
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GrowthList {

    /** One step: which ability, from which Sequence, and what the player reads. */
    public record Step(String key, String name, int sequence, String text) {}

    private static final Map<String, GrowthList> LISTS = new HashMap<>();
    private static final String SEEN = "coi_growth_seen_";

    private final String pathway;
    private final Map<String, Line> lines = new LinkedHashMap<>();

    private GrowthList(String pathway) { this.pathway = pathway; }

    /** The list of this Pathway: made the first time it is asked for. */
    public static GrowthList of(String pathway) { return LISTS.computeIfAbsent(pathway, GrowthList::new); }

    public static final class Line {
        final String key, name;
        final List<Step> steps = new ArrayList<>();

        Line(String key, String name) {
            this.key = key;
            this.name = name;
        }

        /** From this Sequence on, this is new. */
        public Line at(int sequence, String text) {
            steps.add(new Step(key, name, sequence, text));
            steps.sort(Comparator.comparingInt(Step::sequence).reversed());
            return this;
        }
    }

    /** The steps of one ability. 'key' is its wheel entry's key. */
    public Line grow(String key, String name) { return lines.computeIfAbsent(key, k -> new Line(k, name)); }

    public List<Step> steps(String key) {
        Line line = lines.get(key);
        return line == null ? List.of() : List.copyOf(line.steps);
    }

    public List<Step> stepsAt(int sequence) {
        List<Step> out = new ArrayList<>();
        for (Line line : lines.values()) for (Step step : line.steps) if (step.sequence == sequence) out.add(step);
        return out;
    }

    /** The next step still ahead at this Sequence, or null. */
    public @Nullable Step next(String key, int sequence) {
        for (Step step : steps(key)) if (step.sequence < sequence) return step;
        return null;
    }

    /** It has taken a step already. */
    public boolean hasForm(String key, int sequence) {
        for (Step step : steps(key)) if (step.sequence >= sequence) return true;
        return false;
    }

    /** What it does, what it has learnt so far, and the next step with its Sequence. */
    public String describe(String key, String does, int sequence) {
        StringBuilder text = new StringBuilder(does);
        for (Step step : steps(key)) if (step.sequence >= sequence) text.append(' ').append(step.text);
        Step next = next(key, sequence);
        if (next != null) text.append(" Next, at Sequence ").append(next.sequence).append(": ").append(next.text);
        return text.toString();
    }

    /** All steps in one line, for a guide. */
    public String all(String key) {
        StringBuilder text = new StringBuilder();
        for (Step step : steps(key)) text.append(text.isEmpty() ? "" : " ").append("From ").append(step.sequence).append(": ").append(step.text);
        return text.toString();
    }

    // ---------- on advancing ----------

    /** Lists in the chat what has changed between two Sequences (from 6 to 5: what 5 brings). */
    public void tell(ServerPlayer player, int from, int to) {
        List<Step> steps = new ArrayList<>();
        for (int sequence = from - 1; sequence >= to; sequence--) steps.addAll(stepsAt(sequence));
        if (steps.isEmpty()) return;
        MutableComponent text = Component.literal("What you already have has grown:").withStyle(ChatFormatting.GOLD);
        for (Step step : steps) text.append(Component.literal("\n" + step.name + ": ").withStyle(ChatFormatting.AQUA)).append(Component.literal(step.text).withStyle(ChatFormatting.GRAY));
        player.sendSystemMessage(text);
    }

    @SubscribeEvent
    public static void onGrowthListTick(TickEvent.PlayerTickEvent.Post event) {
        if (event.player() instanceof ServerPlayer player && player.tickCount % 20 == 7) watch(player);
    }

    static void watch(ServerPlayer player) {
        GrowthList list = LISTS.get(SoulCore.getPathway(player));
        if (list == null) return;
        int now = SoulCore.getSequence(player), before = player.getPersistentData().getIntOr(SEEN + list.pathway, -1);
        if (now == before) return;
        player.getPersistentData().putInt(SEEN + list.pathway, now);
        if (before > now && now >= 0) list.tell(player, before, now);
    }

    // ---------- numbers ----------

    /** One number for each Sequence, from the one it opens at on. */
    public record Numbers(int opens, double... each) {
        public double at(int sequence) { return each[Math.clamp(opens - sequence, 0, each.length - 1)]; }
        public int intAt(int sequence) { return (int) Math.round(at(sequence)); }
        public float floatAt(int sequence) { return (float) at(sequence); }
    }

    public static Numbers from(int opens, double... each) { return new Numbers(opens, each); }
}
