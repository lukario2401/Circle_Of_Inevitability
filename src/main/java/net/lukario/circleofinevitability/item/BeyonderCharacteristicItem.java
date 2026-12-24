package net.lukario.circleofinevitability.item;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.CharacteristicConsumption;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * A Beyonder Characteristic: right-click to consume it. Which Pathway and Sequence it is lives in its data
 * component (BeyonderCharacteristic); what consuming it does, and every chance, is in
 * blasphemy_slate/beyonder/CharacteristicConsumption.
 *
 * Make stacks with of(pathway, sequence): it sets the component, the name ("Wanderer Characteristic,
 * Sequence 5") and the description lines (Pathway, Sequence, "Right-click to consume").
 */
public class BeyonderCharacteristicItem extends Item {

    /** How many fit in one slot (only characteristics of the same Pathway and Sequence stack). */
    public static final int STACK_SIZE = 16;

    public BeyonderCharacteristicItem(Properties properties) {
        super(properties);
    }

    /** A stack of one characteristic of that Pathway and Sequence, named for it. */
    public static ItemStack of(String pathway, int sequence) {
        ItemStack stack = new ItemStack(ModItems.BEYONDER_CHARACTERISTIC.get());
        BeyonderCharacteristic characteristic = new BeyonderCharacteristic(pathway, sequence);
        stack.set(ModDataComponents.CHARACTERISTIC.get(), characteristic);
        applyLooks(stack, characteristic);
        return stack;
    }

    /**
     * Gives the stack the name and description of its characteristic, if it does not have them yet.
     * Returns true if anything changed. of() calls it; so does CharacteristicLooks for stacks made any other way
     * (/give, a changed component).
     */
    public static boolean applyLooks(ItemStack stack, BeyonderCharacteristic characteristic) {
        Component name = Component.translatable("item.circle_of_inevitability.beyonder_characteristic.named",
                characteristic.pathway(), characteristic.sequence());
        ItemLore lore = new ItemLore(List.of(
                Component.translatable("tooltip.circle_of_inevitability.beyonder_characteristic.pathway", characteristic.pathway())
                        .withStyle(ChatFormatting.GRAY),
                Component.translatable("tooltip.circle_of_inevitability.beyonder_characteristic.sequence", characteristic.sequence())
                        .withStyle(ChatFormatting.GRAY),
                Component.translatable("tooltip.circle_of_inevitability.beyonder_characteristic.use")
                        .withStyle(ChatFormatting.DARK_PURPLE)));

        boolean changed = false;
        if (!name.equals(stack.get(DataComponents.ITEM_NAME))) {
            stack.set(DataComponents.ITEM_NAME, name);
            changed = true;
        }
        if (!lore.equals(stack.get(DataComponents.LORE))) {
            stack.set(DataComponents.LORE, lore);
            changed = true;
        }
        return changed;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;                      // the client only swings; the server decides
        }
        ItemStack stack = player.getItemInHand(hand);
        BeyonderCharacteristic characteristic = stack.get(ModDataComponents.CHARACTERISTIC.get());
        if (characteristic == null) {
            player.sendSystemMessage(Component.translatable("message.circle_of_inevitability.characteristic.empty"));
            return InteractionResult.FAIL;
        }
        // a Tail Devourer eats what others gamble with
        if (net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.Eating.eats(serverPlayer, sl, stack, characteristic))
            return InteractionResult.SUCCESS;
        // the stack shrinks inside consume, before a failed consumption kills the player
        return CharacteristicConsumption.consume(serverPlayer, sl, stack, characteristic)
                ? InteractionResult.SUCCESS
                : InteractionResult.FAIL;
    }
}
