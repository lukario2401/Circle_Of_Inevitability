package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/** A power in a drop of glass: whoever uses it uses that power, once (Charms). */
public class StarCharmItem extends Item {

    public StarCharmItem(Properties properties) { super(properties); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer one)) return InteractionResult.SUCCESS;
        ItemStack stack = player.getItemInHand(hand);
        if (!Charms.burns(one, stack)) return InteractionResult.FAIL;
        stack.consume(1, player);
        player.getCooldowns().addCooldown(stack, 20);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, builder, flag);
        says(stack, builder, "tooltip.circle_of_inevitability.star_charm.use");
    }

    static void says(ItemStack stack, Consumer<Component> builder, String use) {
        for (var power : Charms.powers(stack)) builder.accept(Component.literal(title(power.getStringOr("what", ""))).withStyle(ChatFormatting.AQUA));
        builder.accept(Component.translatable(use).withStyle(ChatFormatting.GRAY));
    }

    /** Its id is known on every client: "Pathway/key/entry" or a Deed. */
    private static String title(String id) { return Book.what(id) instanceof Book.What what ? what.name() : id; }
}
