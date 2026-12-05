package net.lukario.circleofinevitability.item.tooltip;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraftforge.fml.loading.FMLEnvironment;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * An item tooltip that does not lay everything out at once: some lines are always shown, the rest wait in sections
 * that open only while a key is held ("Hold [Shift] for its powers"), and a line can be a secret: scrambled until
 * the item reveals it (reveal(stack, id), e.g. the first time a downside strikes). Reusable by any item:
 *
 *   static final HiddenTooltip TOOLTIP = HiddenTooltip.create()
 *           .line(Component.translatable("tooltip.my_mod.thing.lore"))
 *           .line(stack -> Component.literal("Mode: " + modeOf(stack)))          // worked out per stack (null: hidden)
 *           .section(HiddenTooltip.Key.SHIFT, "its powers", s -> s
 *                   .line(Component.literal("+ Something good")))
 *           .section(HiddenTooltip.Key.ALT, "its price", s -> s
 *                   .secret("burn", Component.literal("• It burns")));              // unreadable until revealed
 *
 *   // in the Item: appendHoverText(stack, ..., builder, ...) { TOOLTIP.append(stack, builder); }
 *   // when it first burns its wielder: HiddenTooltip.reveal(stack, "burn");
 *
 * Uniqueness.tooltip(...) wires one into a uniqueness's item.
 */
public final class HiddenTooltip {
    /** The keys a section can wait behind. */
    public enum Key {
        SHIFT("Shift"), ALT("Alt"), CTRL("Ctrl");

        private final String label;

        Key(String label) { this.label = label; }

        public String label() { return label; }
    }

    public static final String REVEALED = "tooltip_revealed";

    /** One line: fixed or worked out per stack, and a secret id (null: never hidden). */
    private record Line(Function<ItemStack, Component> text, String secret) {}

    /** The lines behind one key. */
    public static final class Section {
        private final Key key;
        private final String what;
        private final List<Line> lines = new ArrayList<>();

        private Section(Key key, String what) {
            this.key = key;
            this.what = what;
        }

        public Section line(Component text) { lines.add(new Line(stack -> text, null)); return this; }

        public Section line(Function<ItemStack, Component> text) { lines.add(new Line(text, null)); return this; }

        /** A line that shows scrambled until reveal(stack, id) is called on that stack. */
        public Section secret(String id, Component text) { lines.add(new Line(stack -> text, id)); return this; }

        /** A secret line worked out per stack (null: not shown for this stack). */
        public Section secret(String id, Function<ItemStack, Component> text) { lines.add(new Line(text, id)); return this; }
    }

    private final List<Line> always = new ArrayList<>();
    private final List<Object> order = new ArrayList<>();          // Lines and Sections, in declaration order

    private HiddenTooltip() {}

    public static HiddenTooltip create() {
        return new HiddenTooltip();
    }

    /** A line always shown. */
    public HiddenTooltip line(Component text) { return line(stack -> text); }

    /** A line always shown, worked out for the stack (its mode, a counter...). */
    public HiddenTooltip line(Function<ItemStack, Component> text) {
        Line line = new Line(text, null);
        always.add(line);
        order.add(line);
        return this;
    }

    /** Lines shown only while 'key' is held; otherwise one hint: "Hold [Shift] for <what>". */
    public HiddenTooltip section(Key key, String what, Consumer<Section> lines) {
        Section section = new Section(key, what);
        lines.accept(section);
        order.add(section);
        return this;
    }

    /** Writes the tooltip of this stack, reading the keys held right now (none on a server). */
    public void append(ItemStack stack, Consumer<Component> builder) {
        Set<String> revealed = revealed(stack);
        List<Section> hints = new ArrayList<>();
        for (Object entry : order) {
            if (entry instanceof Line line) emit(builder, render(line, stack, revealed));
            else if (entry instanceof Section section) {
                if (!held(section.key)) {
                    hints.add(section);
                    continue;
                }
                builder.accept(Component.literal("[" + section.key.label() + "] " + capital(section.what))
                        .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.UNDERLINE));
                for (Line line : section.lines) emit(builder, render(line, stack, revealed));
            }
        }
        for (Section section : hints)
            builder.accept(Component.literal("Hold ").withStyle(ChatFormatting.DARK_GRAY)
                    .append(Component.literal("[" + section.key.label() + "]").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(" for " + section.what + ".").withStyle(ChatFormatting.DARK_GRAY)));
    }

    private static void emit(Consumer<Component> builder, Component line) {
        if (line != null) builder.accept(line);
    }

    /** The line for this stack; null when a per-stack line chose not to show. */
    private static Component render(Line line, ItemStack stack, Set<String> revealed) {
        Component text = line.text.apply(stack);
        if (text == null || line.secret == null || revealed.contains(line.secret)) return text;
        // Scrambled: the same length, so the shape of what waits there shows, but not a word of it.
        MutableComponent scrambled = Component.literal(text.getString()).withStyle(ChatFormatting.OBFUSCATED);
        if (text.getStyle().getColor() != null) scrambled = scrambled.withStyle(s -> s.withColor(text.getStyle().getColor()));
        return scrambled;
    }

    private static String capital(String what) {
        return what.isEmpty() ? what : Character.toUpperCase(what.charAt(0)) + what.substring(1);
    }

    private static boolean held(Key key) {
        return FMLEnvironment.dist.isClient() && HiddenTooltipKeys.held(key);
    }

    // ---------- secrets

    /** The secret line ids this stack has revealed. */
    public static Set<String> revealed(ItemStack stack) {
        String list = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr(REVEALED, "");
        return list.isEmpty() ? new LinkedHashSet<>() : new LinkedHashSet<>(Arrays.asList(list.split(",")));
    }

    /** Reveals a secret line on this stack (kept on the item; does nothing if it is already revealed). */
    public static void reveal(ItemStack stack, String id) {
        Set<String> revealed = revealed(stack);
        if (!revealed.add(id)) return;
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(REVEALED, String.join(",", revealed)));
    }

    /** Hides every secret line of this stack again. */
    public static void forget(ItemStack stack) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.remove(REVEALED));
    }
}
