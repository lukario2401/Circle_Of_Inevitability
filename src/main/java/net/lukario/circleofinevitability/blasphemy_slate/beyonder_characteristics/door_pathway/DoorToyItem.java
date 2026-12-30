package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

/** A creature that is a toy (Toys). Used on a block it stands there. */
public class DoorToyItem extends Item {

    public DoorToyItem(Properties properties) { super(properties); }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        ItemStack toy = context.getItemInHand();
        if (context.getPlayer() == null || Toys.typeIn(toy) == null) return InteractionResult.PASS;
        if (!(context.getLevel() instanceof ServerLevel sl) || !(context.getPlayer() instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
        if (!Toys.stands(player, sl, toy, Vec3.atBottomCenterOf(context.getClickedPos().relative(context.getClickedFace())))) {
            player.sendOverlayMessage(Component.literal("It has no room there."));
            return InteractionResult.FAIL;
        }
        toy.shrink(1);
        return InteractionResult.SUCCESS;
    }

    @Override
    public Component getName(ItemStack stack) {
        EntityType<?> type = Toys.typeIn(stack);
        return type == null ? super.getName(stack) : Component.translatable("item.circle_of_inevitability.door_toy.of", type.getDescription());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, builder, flag);
        builder.accept(Component.translatable("tooltip.circle_of_inevitability.door_toy.use").withStyle(ChatFormatting.GRAY));
    }
}
