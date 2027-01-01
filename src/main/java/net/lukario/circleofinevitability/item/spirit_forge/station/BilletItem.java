package net.lukario.circleofinevitability.item.spirit_forge.station;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;
import java.util.function.LongSupplier;

/** A spirit weapon in the making (Billet). It cools wherever it is. */
public class BilletItem extends Item {

    /** The game time for the tooltip's glow. The client puts its own in here; a negative time says nothing. */
    public static LongSupplier clock = () -> -1;

    public BilletItem(Properties properties) { super(properties); }

    /** Its picture follows the glow: written anew only when it passes from one colour to the next. */
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        super.inventoryTick(stack, level, owner, slot);
        if (level.getGameTime() % 10 == 0 && Billet.of(stack) instanceof Billet billet) Billet.paint(stack, billet.glow(level.getGameTime()));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, lines, flag);
        Billet billet = Billet.of(stack);
        if (billet == null) return;
        String key = "tooltip.circle_of_inevitability.spirit_billet.";
        lines.accept(Component.translatable(key + billet.stage().id(), billet.sequence()).withStyle(ChatFormatting.GRAY));
        if (!billet.type().isEmpty()) lines.accept(Component.translatable("item.circle_of_inevitability." + billet.type()).withStyle(ChatFormatting.GOLD));
        long time = clock.getAsLong();
        if (time >= 0 && billet.stage() != Billet.Stage.QUENCHED) {
            Glow glow = billet.glow(time);
            lines.accept(Component.translatable(key + "glow." + glow.id()).withStyle(switch (glow) {
                case WHITE -> ChatFormatting.WHITE;
                case ORANGE -> ChatFormatting.GOLD;
                case RED -> ChatFormatting.RED;
                case DARK -> ChatFormatting.DARK_GRAY;
            }));
        }
        score(lines, key + "smelt", billet.smelt());
        if (billet.stage() != Billet.Stage.SMELTED) score(lines, key + "hammer", billet.hammer());
        if (billet.stage() == Billet.Stage.QUENCHED) score(lines, key + "quench", billet.quench());
        if (billet.coldStrikes() > 0 && billet.stage() == Billet.Stage.SMELTED) lines.accept(Component.translatable(key + "cold_strikes", billet.coldStrikes()).withStyle(ChatFormatting.RED));
        if (billet.quenchFlaw() > 0) lines.accept(Component.translatable(key + "flaw").withStyle(ChatFormatting.RED));
        if (billet.wrongRunes() > 0) lines.accept(Component.translatable(key + "wrong_runes", billet.wrongRunes()).withStyle(ChatFormatting.RED));
        if (!billet.temperPathway().isEmpty()) lines.accept(Component.translatable(key + "temper", billet.temperPathway(), billet.temperSequence()).withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    private static void score(Consumer<Component> lines, String key, float score) {
        lines.accept(Component.translatable(key, Math.round(score * 100)).withStyle(ChatFormatting.DARK_AQUA));
    }
}
