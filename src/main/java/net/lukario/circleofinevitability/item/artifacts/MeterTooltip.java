package net.lukario.circleofinevitability.item.artifacts;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquePower;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.tooltip.HiddenTooltip;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * The tooltip of a uniqueness that lends a Pathway and has a meter (The Black Emperor, The Red Priest), in the style of
 * The Unlit Road and The Unbroken Circle: lore, tier and how to use it always; its powers behind Shift, its price behind
 * Alt (each line scrambled until paid), the details behind Ctrl. Everything is read from the Uniqueness, so a new
 * power or price shows up by itself.
 *
 *   UNIQUENESS.tooltip(MeterTooltip.of(UNIQUENESS, "the Conqueror Pathway"));
 */
public final class MeterTooltip {
    private MeterTooltip() {}

    public static HiddenTooltip of(Uniqueness u, String pathwayName) {
        String id = u.id();
        List<Uniqueness.Level> levels = u.levels();
        return HiddenTooltip.create()
                .line(Component.translatable("tooltip.circle_of_inevitability." + id + ".power").withStyle(ChatFormatting.GRAY))
                .line(Component.literal("Tier VI · Uniqueness · " + pathwayName).withStyle(ChatFormatting.GOLD))
                .line(Component.literal(u.isWorn()
                        ? "Wear it. Uniqueness key (R): cast the selected ability; sneak + key: choose one."
                        : "Right-click: cast the selected ability. Sneak + right-click: choose one.").withStyle(ChatFormatting.GRAY))
                .line(stack -> u.carryArmorWhere() == null ? null
                        : Component.literal("+" + whole(u.carryArmor()) + " Armor, +" + whole(u.carryToughness()) + " Armor Toughness while "
                        + u.carryArmorWhere().words()).withStyle(ChatFormatting.BLUE))
                .section(HiddenTooltip.Key.SHIFT, "its powers", s -> {
                    s.line(Component.literal("+ Every " + String.join(" and ", u.pathways()) + " ability, cast every "
                            + seconds(u.cooldown()) + " for no spirituality" + ownPowers(u) + ".").withStyle(ChatFormatting.GOLD));
                    if (!u.scalesText().isEmpty())
                        s.line(Component.literal("+ " + u.scalesText()).withStyle(ChatFormatting.GOLD));
                    else s.line(Component.literal("+ " + stats(u)).withStyle(ChatFormatting.GOLD));
                    for (UniquenessBoon boon : u.boons())
                        s.line(Component.literal("+ " + (boon.minLevel() > 0 ? "[" + levels.get(boon.minLevel()).name() + "] " : "")
                                + UnlitRoad.brief(boon.describe())).withStyle(boon.minLevel() > 0 ? ChatFormatting.YELLOW : ChatFormatting.GOLD));
                })
                .section(HiddenTooltip.Key.ALT, "its price", s -> {
                    s.line(Component.literal("Unknown lines show themselves once you have paid them.").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
                    for (UniquenessDrawback drawback : u.drawbacks()) {
                        int from = Math.min(drawback.minLevel(), levels.size() - 1);
                        s.secret(drawback.getClass().getSimpleName(), Component.literal("• " + (from > 0 ? "[" + levels.get(from).name() + "] " : "")
                                + UnlitRoad.brief(drawback.describe())).withStyle(from > 0 ? ChatFormatting.RED : ChatFormatting.DARK_RED));
                    }
                    if (u.noReturnFrom() < levels.size())
                        s.line(Component.literal("From " + levels.get(u.noReturnFrom()).name() + " it takes root: it can never be put away.")
                                .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
                })
                .section(HiddenTooltip.Key.CTRL, "the details", s -> {
                    s.line(Component.literal(meter(u)).withStyle(ChatFormatting.GRAY));
                    s.line(Component.literal("It grows 1 point every " + Math.round(1 / u.gainPerSecond()) + " s carried, and a little with each cast; "
                            + "put away before it takes root, it fades " + u.recoverPerSecond() + " a second.").withStyle(ChatFormatting.GRAY));
                    if (!u.gatesText().isEmpty())
                        s.line(Component.literal("Stronger abilities wait: " + u.gatesText() + ".").withStyle(ChatFormatting.GRAY));
                    if (!u.scalesText().isEmpty()) s.line(Component.literal("Always: " + stats(u)).withStyle(ChatFormatting.GRAY));
                    s.line(Component.literal("The counter by the hotbar shows the " + u.meter().toLowerCase(java.util.Locale.ROOT)
                            + " and its level. Command: /uniqueness meter <0-100>.").withStyle(ChatFormatting.DARK_GRAY));
                    s.line(Component.literal("The tooltip shows each power and price in short; docs/SEALED_ARTIFACTS.md has them whole.").withStyle(ChatFormatting.DARK_GRAY));
                })
                .line(Component.translatable("tooltip.circle_of_inevitability." + id + ".containment").withStyle(ChatFormatting.DARK_GRAY));
    }

    /** ", and its own: A, B and C" (or nothing). */
    private static String ownPowers(Uniqueness u) {
        List<String> names = u.ownPowers().stream().map(UniquePower::name).toList();
        if (names.isEmpty()) return "";
        return ", and " + names.size() + " of its own: " + (names.size() < 2 ? names.getFirst()
                : String.join(", ", names.subList(0, names.size() - 1)) + " and " + names.getLast());
    }

    /** "Its meter, Corruption: Low 0, Medium 25, High 50, Extreme 75." */
    private static String meter(Uniqueness u) {
        StringBuilder text = new StringBuilder("Its meter, " + u.meter() + ": ");
        List<Uniqueness.Level> levels = u.levels();
        for (int i = 0; i < levels.size(); i++)
            text.append(i == 0 ? "" : ", ").append(levels.get(i).name()).append(' ').append(Math.round(levels.get(i).from()));
        return text.append(" (of 100). Each level adds prices.").toString();
    }

    /** What it does to every blow, every hit and every kill, in words. */
    private static String stats(Uniqueness u) {
        String taken = u.damageTaken() < 1 ? Math.round((1 - u.damageTaken()) * 100) + "% less damage taken, " : "";
        String dealt = u.damageDealt() != 1 ? "x" + whole(u.damageDealt()) + " damage dealt, " : "";
        String heal = u.killHeal() >= 1 ? "each kill heals you its maximum health"
                : u.killHeal() > 0 ? "each kill heals you " + Math.round(u.killHeal() * 100) + "% of its maximum health" : "";
        String text = taken + dealt + heal;
        if (text.endsWith(", ")) text = text.substring(0, text.length() - 2);
        return text.isEmpty() ? "" : Character.toUpperCase(text.charAt(0)) + text.substring(1) + ".";
    }

    private static String whole(float value) {
        return value == Math.round(value) ? String.valueOf(Math.round(value)) : String.valueOf(value);
    }

    private static String seconds(int ticks) {
        return ticks % 20 == 0 ? ticks / 20 + " s" : String.format(java.util.Locale.ROOT, "%.1f s", ticks / 20f);
    }
}
