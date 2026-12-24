package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.status.Traits;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/** A cooked dish (Dishes). Anyone can eat it, with everything that is good and bad about it. */
public class TailDevourerDishItem extends Item {

    public TailDevourerDishItem(Properties properties) {
        super(properties);
    }

    /** Eaten to the end. A dish that would do nothing for this one stays in the hand, and they are told why. */
    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
        if (!(level instanceof ServerLevel sl)) return stack;
        if (Dishes.eat(eater, sl, stack) && !(eater instanceof Player player && player.hasInfiniteMaterials())) stack.shrink(1);
        return stack;
    }

    @Override
    public Component getName(ItemStack stack) {
        Dishes.Dish dish = Dishes.of(stack);
        return dish == null ? super.getName(stack) : Component.literal(dish.name());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        Dishes.Dish dish = Dishes.of(stack);
        return super.isFoil(stack) || dish != null && dish.forGood();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, builder, flag);
        Dishes.Dish dish = Dishes.of(stack);
        if (dish == null) return;
        for (Traits.Trait good : dish.good()) TailDevourerCutItem.line(builder, good, ChatFormatting.GREEN);
        TailDevourerCutItem.line(builder, dish.bad(), ChatFormatting.RED);
        if (!dish.spices().isEmpty()) builder.accept(Component.translatable("tooltip.circle_of_inevitability.tail_devourer_dish.with", dish.spiceNames()).withStyle(ChatFormatting.GRAY));
        builder.accept((dish.forGood() ? Component.translatable("tooltip.circle_of_inevitability.tail_devourer_dish.for_good").withStyle(ChatFormatting.GOLD)
                : Component.translatable("tooltip.circle_of_inevitability.tail_devourer_dish.minutes", dish.ticks() / 1200).withStyle(ChatFormatting.GRAY)));
    }
}
