package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** A herb out of a Garden Bed (Herbs), one item that remembers which. It says what it becomes. */
public class PrimogenitorHerbItem extends Item {

    public PrimogenitorHerbItem(Properties properties) {
        super(properties);
    }

    /** One of every herb and every bottle, for the creative tab. */
    public static List<ItemStack> samples() {
        List<ItemStack> all = new ArrayList<>();
        for (Herbs.Herb herb : Herbs.HERBS) all.add(Herbs.herbOf(herb.id(), 1));
        for (Herbs.Bottle bottle : Herbs.BOTTLES) all.add(Herbs.bottleOf(bottle.id(), 1));
        return all;
    }

    @Override
    public Component getName(ItemStack stack) {
        Herbs.Herb herb = Herbs.herb(Herbs.ingredientIn(stack));
        return herb == null ? super.getName(stack) : Component.literal(herb.name());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, builder, flag);
        for (Herbs.Bottle bottle : Herbs.BOTTLES)
            if (bottle.herb().equals(Herbs.ingredientIn(stack)))
                builder.accept(Component.translatable("tooltip.circle_of_inevitability.primogenitor_herb", bottle.needs(), bottle.name()).withStyle(ChatFormatting.GRAY));
    }
}
