package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/** A concoction (Herbs), one item that remembers which. Use it to drink it, sneak + use to throw it. Anyone can. */
public class PrimogenitorBottleItem extends Item {

    public PrimogenitorBottleItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        Herbs.Bottle bottle = Herbs.bottleIn(stack);
        if (bottle == null) return InteractionResult.PASS;
        if (!player.isShiftKeyDown()) return super.use(level, player, hand);
        if (level instanceof ServerLevel sl) Herbs.toss(player, bottle.id(), sl);
        stack.consume(1, player);
        return InteractionResult.SUCCESS;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity drinker) {
        Herbs.Bottle bottle = Herbs.bottleIn(stack);                       // asked before the last one is gone
        ItemStack left = super.finishUsingItem(stack, level, drinker);
        if (bottle != null && level instanceof ServerLevel sl) Herbs.drink(drinker, bottle.id(), sl);
        return left;
    }

    @Override
    public Component getName(ItemStack stack) {
        Herbs.Bottle bottle = Herbs.bottleIn(stack);
        return bottle == null ? super.getName(stack) : Component.literal(bottle.name());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, builder, flag);
        Herbs.Bottle bottle = Herbs.bottleIn(stack);
        if (bottle == null) return;
        builder.accept(Component.literal(bottle.text()).withStyle(bottle.isGood() ? ChatFormatting.GREEN : ChatFormatting.RED));
        builder.accept(Component.translatable("tooltip.circle_of_inevitability.primogenitor_bottle").withStyle(ChatFormatting.GRAY));
    }
}
