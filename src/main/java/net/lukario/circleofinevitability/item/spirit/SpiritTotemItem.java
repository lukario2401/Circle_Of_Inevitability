package net.lukario.circleofinevitability.item.spirit;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/** Places a {@link SpiritTotemBlock}. */
public class SpiritTotemItem extends BlockItem {
    private final int tier;

    public SpiritTotemItem(SpiritTotemBlock block, Properties properties) {
        super(block, properties);
        this.tier = block.tier();
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.circle_of_inevitability.spirit_totem",
                Component.translatable("enchantment.level." + tier));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        builder.accept(Component.translatable("tooltip.circle_of_inevitability.spirit_totem",
                number(SpiritBoost.of(SpiritBoost.TOTEM_MULTIPLIERS, tier)), SpiritBoost.TOTEM_RADIUS)
                .withStyle(ChatFormatting.AQUA));
    }

    /** 2 -> "2", 1.5 -> "1.5". */
    static String number(float value) {
        return value == (int) value ? Integer.toString((int) value) : Float.toString(value);
    }
}
