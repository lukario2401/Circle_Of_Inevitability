package net.lukario.circleofinevitability.advancing;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Digestion;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SequenceCommands;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.item.BeyonderCharacteristic;
import net.lukario.circleofinevitability.item.ModDataComponents;
import net.lukario.circleofinevitability.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * A Sequence potion. One item is every Pathway and Sequence, like the Beyonder Characteristic; which one it is lives in
 * ModDataComponents.SEQUENCE_POTION. Drinking it is how a player advances (Digestion.advance). A refused potion is kept.
 */
public class SequencePotionItem extends Item {
    public SequencePotionItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(String pathway, int sequence) {
        ItemStack stack = new ItemStack(ModItems.SEQUENCE_POTION.get());
        stack.set(ModDataComponents.SEQUENCE_POTION.get(), new BeyonderCharacteristic(pathway, sequence));
        return stack;
    }

    /** One of every potion, for the creative tab. */
    public static List<ItemStack> samples() {
        List<ItemStack> all = new ArrayList<>();
        for (String pathway : SequenceCommands.PATHWAYS)
            for (int sequence = Beyonder.WEAKEST_SEQUENCE - 1; sequence >= Beyonder.STRONGEST_SEQUENCE; sequence--) all.add(of(pathway, sequence));
        return all;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity drinker) {
        if (!(drinker instanceof ServerPlayer player)) return stack;       // the server decides and sends what is left
        if (drink(player, stack.get(ModDataComponents.SEQUENCE_POTION.get()))) return super.finishUsingItem(stack, level, drinker);
        player.containerMenu.sendAllDataToRemote();
        return stack;
    }

    private static boolean drink(ServerPlayer player, BeyonderCharacteristic potion) {
        if (potion == null) return false;
        if (!SoulCore.getPathway(player).equals(potion.pathway()) || SoulCore.getSequence(player) - 1 != potion.sequence()) {
            player.sendSystemMessage(Component.translatable("message.circle_of_inevitability.sequence_potion.not_yours",
                    potion.pathway(), potion.sequence() + 1));
            return false;
        }
        return Digestion.advance(player) == Digestion.Result.ADVANCED;
    }

    @Override
    public Component getName(ItemStack stack) {
        BeyonderCharacteristic potion = stack.get(ModDataComponents.SEQUENCE_POTION.get());
        return potion == null ? super.getName(stack)
                : Component.translatable("item.circle_of_inevitability.sequence_potion.named", potion.pathway(), potion.sequence());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        BeyonderCharacteristic potion = stack.get(ModDataComponents.SEQUENCE_POTION.get());
        if (potion != null) builder.accept(Component.translatable("tooltip.circle_of_inevitability.sequence_potion",
                potion.sequence() + 1, potion.pathway()).withStyle(ChatFormatting.DARK_PURPLE));
    }
}
