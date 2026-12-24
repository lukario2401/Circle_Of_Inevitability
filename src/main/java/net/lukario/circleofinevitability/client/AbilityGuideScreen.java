package net.lukario.circleofinevitability.client;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityGuide.Card;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

import org.joml.Vector2i;

import java.util.List;

public final class AbilityGuideScreen extends Screen {
    private static final int MINT = 0xFF91EEDC;
    private static final int GOLD = 0xFFFFCB85;
    private static final int WHITE = 0xFFF6F0FB;
    private static final int MUTED = 0xFFB9AEC6;
    private static final int CARD_HEIGHT = 59;
    private static final int SUMMARY_Y = 34;          // where a card's summary begins, under its name and key
    private static final int DIMMED = 0xFF4A4652;     // laid over the picture of what is still missing
    private final AbilityGuide guide;
    private final AbilityGuide.Notes notes;
    private final int sequence;
    private final List<String> sections;
    private int section;
    private int page;
    private int pageCount;
    private int left;
    private int span;
    private int top;                                 // where the cards begin, under the tabs

    private AbilityGuideScreen(AbilityGuide guide, int sequence, AbilityGuide.Notes notes) {
        super(Component.literal(guide.title()));
        this.guide = guide;
        this.sequence = sequence;
        this.notes = notes;
        this.sections = guide.cards().stream().map(Card::section).distinct().toList();
    }

    public static void open(String pathway, int sequence, AbilityGuide.Notes notes) {
        var factory = AbilityGuide.PATHWAYS.get(pathway);
        if (factory != null) Minecraft.getInstance().gui.setScreen(new AbilityGuideScreen(factory.get(), sequence, notes));
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    protected void init() {
        span = Math.min(width - 20, 800);
        left = (width - span) / 2;
        int tabWidth = Math.min(92, span / sections.size());
        boolean fits = sections.stream().allMatch(name -> font.width(name) <= tabWidth - 6);
        int tabX = left, tabY = 35;
        for (int i = 0; i < sections.size(); i++) {
            int index = i;
            // equal tabs in one row; when a name would be cut off, each as wide as its name, in as many rows as they need
            int wide = fits ? tabWidth : Math.min(span, font.width(sections.get(i)) + 14);
            if (tabX + wide > left + span + 2) {
                tabX = left;
                tabY += 20;
            }
            addRenderableWidget(new Tab(tabX, tabY, wide - 2, sections.get(i), section == i, () -> {
                section = index;
                page = 0;
                rebuildWidgets();
            }));
            tabX += wide;
        }
        top = tabY + (headline().isEmpty() ? 24 : 36);

        List<Card> cards = guide.cards().stream().filter(c -> c.section().equals(sections.get(section))).toList();
        int columns = Math.min(3, Math.max(1, span / 202));
        int rows = Math.max(1, (height - top - 23) / (CARD_HEIGHT + 3));
        int capacity = rows * columns;
        pageCount = (cards.size() + capacity - 1) / capacity;
        page = Math.clamp(page, 0, pageCount - 1);
        int cardWidth = (span + 4) / columns - 4;
        for (int i = 0; i < capacity && page * capacity + i < cards.size(); i++) {
            addRenderableWidget(new AbilityCard(left + i % columns * (cardWidth + 4),
                    top + i / columns * (CARD_HEIGHT + 3), cardWidth, cards.get(page * capacity + i)));
        }
        if (pageCount > 1) {
            var prev = addRenderableWidget(new Tab(left, height - 21, 24, "‹", false, () -> changePage(-1)));
            var next = addRenderableWidget(new Tab(left + 74, height - 21, 24, "›", false, () -> changePage(1)));
            prev.active = page > 0;
            next.active = page + 1 < pageCount;
        }
        addRenderableWidget(new Tab(left + span - 49, height - 21, 49, "Close", false, this::onClose));
    }

    /** What stands over the open section for this player ("4 of 15 found"), or "". */
    private String headline() {
        return notes.headlines().getOrDefault(sections.get(section), "");
    }

    private void changePage(int delta) {
        int next = Math.clamp(page + delta, 0, pageCount - 1);
        if (page != next) {
            page = next;
            rebuildWidgets();
        }
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (vertical == 0) return super.mouseScrolled(x, y, horizontal, vertical);
        changePage(vertical > 0 ? -1 : 1);
        return true;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float tick) {
        g.fillGradient(0, 0, width, height, 0xE7241A32, 0xEF0C111B);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float tick) {
        g.fill(left, 9, left + 3, 28, GOLD);
        g.pose().pushMatrix();
        g.pose().translate(left + 8, 10);
        g.pose().scale(1.8f, 1.8f);
        g.text(font, title, 0, 0, WHITE, false);
        g.pose().popMatrix();
        String rank = "Sequence " + sequence;
        g.text(font, rank, left + span - font.width(rank), 15, GOLD, false);
        if (pageCount > 1) g.centeredText(font, (page + 1) + " / " + pageCount, left + 49, height - 15, MUTED);
        if (!headline().isEmpty()) g.text(font, headline(), left + 2, top - 12, GOLD, false);
        g.centeredText(font, "Hover for details", width / 2, height - 15, MUTED);
        super.extractRenderState(g, mouseX, mouseY, tick);
    }

    private String key(int slot) {
        return Keybindings.INSTANCE.abilityKeys.get(slot - 1).getTranslatedKeyMessage().getString();
    }

    private String binding(Card c) {
        return switch (c.gesture()) {
            case PRESS -> key(c.first());
            case HOLD_RELEASE -> "Hold / release " + key(c.first());
            case ATTACK -> minecraft.options.keyAttack.getTranslatedKeyMessage().getString();
            case SNEAK, SNEAK_WHEEL -> minecraft.options.keyShift.getTranslatedKeyMessage().getString() + " + " + key(c.first())
                    + (c.gesture() == AbilityGuide.Gesture.SNEAK_WHEEL ? " wheel" : "");
            case WHEEL -> key(c.first()) + " wheel";
            case CHORD -> key(c.first()) + " + " + key(c.second());
            case HOLD_CHORD -> "Hold " + key(c.first()) + " + " + key(c.second());
            case ORDERED -> key(c.first()) + " then " + key(c.second());
            case PASSIVE -> "Passive";
        };
    }

    private final class AbilityCard extends AbstractWidget {
        private final Card card;
        private final String binding;
        private final Identifier icon;
        private final boolean locked;
        private final boolean missing;
        private final List<FormattedCharSequence> detailLines;
        private final List<FormattedCharSequence> summaryLines;

        AbilityCard(int x, int y, int w, Card card) {
            super(x, y, w, CARD_HEIGHT, Component.literal(card.name()));
            this.card = card;
            icon = card.icon().contains(":") ? Identifier.parse(card.icon())                    // "minecraft:textures/item/sugar.png": a whole path
                    : Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "textures/gui/" + card.icon() + ".png");
            AbilityGuide.Note note = notes.cards().get(card.name());
            missing = note != null && note.missing();
            binding = note == null ? binding(card) : card.gesture() == AbilityGuide.Gesture.PASSIVE ? note.text() : binding(card) + "  ·  " + note.text();
            locked = sequence > card.sequence();
            String rank = (locked ? "Unlocks at sequence " : "Sequence ") + card.sequence();
            String cost = card.baseCost() == Card.VARIABLE_COST ? "varies by pick" : Integer.toString((int) card.baseCost());
            String stats = card.gesture() == AbilityGuide.Gesture.PASSIVE ? "" : "\nBase spirituality  " + cost;
            if (card.cooldown() > 0) stats += "    Base cooldown  " + AbilityGuide.seconds(card.cooldown()) + "s";
            // a summary too long for its card ends in dots there, and stands whole in the details
            var summary = font.split(Component.literal(card.summary()), w - 16);
            int fit = (CARD_HEIGHT - SUMMARY_Y) / font.lineHeight;
            boolean cut = summary.size() > fit;
            if (cut) {
                String last = font.plainSubstrByWidth(plain(summary.get(fit - 1)), w - 16 - font.width("…")).stripTrailing() + "…";
                summary = new java.util.ArrayList<>(summary.subList(0, fit - 1));
                summary.add(Component.literal(last).getVisualOrderText());
            }
            summaryLines = summary;
            var text = Component.literal(card.name() + "  ·  " + binding).withStyle(ChatFormatting.AQUA)
                    .append(Component.literal("\n" + rank + stats).withStyle(ChatFormatting.GOLD))
                    .append(Component.literal((cut ? "\n\n" + card.summary() : "") + (cut && card.details().isEmpty() ? "" : "\n\n" + card.details())).withStyle(ChatFormatting.WHITE));
            setTooltip(Tooltip.create(text));
            detailLines = font.split(text, Math.min(255, AbilityGuideScreen.this.width - 24));
        }

        @Override
        protected void extractTooltipForNextRenderPass(GuiGraphicsExtractor g, int mouseX, int mouseY) {
            boolean focused = isFocused() && minecraft.getLastInputType().isKeyboard();
            if (!isHovered() && !focused) return;
            int x = focused ? getX() + 8 : mouseX;
            int y = focused ? getY() + 8 : mouseY;
            g.setTooltipForNextFrame(font, detailLines, (screenW, screenH, mx, my, w, h) -> {
                int left = mx + 12 + w <= screenW - 6 ? mx + 12 : mx - w - 8;
                return new Vector2i(Math.clamp(left, 6, Math.max(6, screenW - w - 6)),
                        Math.clamp(my + 10, 6, Math.max(6, screenH - h - 6)));
            }, x, y, focused);
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mx, int my, float tick) {
            int x = getX(), y = getY();
            g.fill(x, y, getRight(), getBottom(), isHoveredOrFocused() ? 0xFA373343 : 0xDC241F2F);
            g.fill(x, y, x + 2, getBottom(), isHoveredOrFocused() ? GOLD : locked || missing ? 0xFFA095AB : MINT);
            g.fill(x + 7, y + 7, x + 35, y + 35, 0xFF16131D);
            g.blit(RenderPipelines.GUI_TEXTURED, icon, x + 8, y + 8, 0, 0, 26, 26, 26, 26, missing ? DIMMED : 0xFFFFFFFF);
            int textX = x + 41;
            g.text(font, card.name(), textX, y + 7, locked || missing ? MUTED : MINT, false);
            String unlock = locked ? "  ·  Locked " + card.sequence() : "";
            g.text(font, font.plainSubstrByWidth(binding + unlock, width - 47), textX, y + 20, GOLD, false);
            int lineY = y + SUMMARY_Y;
            for (FormattedCharSequence line : summaryLines) {
                g.text(font, line, x + 8, lineY, WHITE, false);
                lineY += font.lineHeight;
            }
        }

        private static String plain(FormattedCharSequence line) {
            StringBuilder out = new StringBuilder();
            line.accept((index, style, codePoint) -> {
                out.appendCodePoint(codePoint);
                return true;
            });
            return out.toString();
        }

        @Override protected void updateWidgetNarration(NarrationElementOutput output) {
            output.add(NarratedElementType.TITLE, Component.literal(card.name() + ". " + binding + ". " + card.summary()));
        }
    }

    private final class Tab extends AbstractButton {
        private final boolean selected;
        private final Runnable action;

        Tab(int x, int y, int w, String text, boolean selected, Runnable action) {
            super(x, y, w, 18, Component.literal(text));
            this.selected = selected;
            this.action = action;
            // many sections make narrow tabs: trim the name to fit and show it whole on hover
            if (font.width(text) > w - 4) setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(text)));
        }

        @Override public void onPress(InputWithModifiers input) { action.run(); }
        @Override protected void updateWidgetNarration(NarrationElementOutput output) { defaultButtonNarrationText(output); }
        @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float tick) {
            g.fill(getX(), getY(), getRight(), getBottom(), selected ? 0xFF62425D : isHoveredOrFocused() ? 0xFF413447 : 0xFF282532);
            if (selected || isFocused()) g.fill(getX(), getBottom() - 2, getRight(), getBottom(), GOLD);
            String text = getMessage().getString();
            if (font.width(text) > width - 4) text = font.plainSubstrByWidth(text, width - 4 - font.width("…")) + "…";
            g.centeredText(font, Component.literal(text), getX() + width / 2, getY() + 5, active ? WHITE : MUTED);
        }
    }
}
