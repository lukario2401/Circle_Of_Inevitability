package net.lukario.circleofinevitability.structure;

import net.lukario.circleofinevitability.item.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

/**
 * A warden's candle. Right click lights it, sneak + right click puts it out. It burns only in a hand, one point of damage a second, and lights the
 * way (CandleDark moves the light along). In the Catacombs of Trier it has to burn: see CandleDark.
 */
public final class CandleItem extends Item {

    /** Seconds a candle burns. */
    public static final int BURNS = 480;

    public CandleItem(Properties properties) {
        super(properties.durability(BURNS));
    }

    public static boolean lit(ItemStack stack) {
        return stack.getItem() instanceof CandleItem && stack.getOrDefault(ModDataComponents.CANDLE_LIT.get(), false);
    }

    /** The burning candle in one of their hands, or null. */
    public static @Nullable ItemStack burning(Player player) {
        for (InteractionHand hand : InteractionHand.values()) if (lit(player.getItemInHand(hand))) return player.getItemInHand(hand);
        return null;
    }

    static void putOut(ServerPlayer player, ItemStack candle) {
        candle.remove(ModDataComponents.CANDLE_LIT.get());
        sound(player, SoundEvents.CANDLE_EXTINGUISH, 1);
    }

    private static void sound(ServerPlayer player, SoundEvent sound, float pitch) {
        player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), sound, SoundSource.PLAYERS, 1, pitch);
    }

    @Override
    public InteractionResult use(Level level, Player user, InteractionHand hand) {
        if (!(user instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
        ItemStack candle = player.getItemInHand(hand);
        if (lit(candle)) {
            if (!player.isSecondaryUseActive()) return InteractionResult.PASS;
            putOut(player, candle);
        } else {
            if (CandleDark.wet(player)) {
                player.sendOverlayMessage(Component.translatable("message.circle_of_inevitability.candle.wet"));
                return InteractionResult.FAIL;
            }
            candle.set(ModDataComponents.CANDLE_LIT.get(), true);
            sound(player, SoundEvents.FLINTANDSTEEL_USE, 1.2f);
        }
        player.getCooldowns().addCooldown(candle, 10);
        return InteractionResult.SUCCESS_SERVER;
    }

    @Override
    public void inventoryTick(ItemStack candle, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        if (!lit(candle) || !(owner instanceof ServerPlayer player)) return;
        if (slot != EquipmentSlot.MAINHAND && slot != EquipmentSlot.OFFHAND) {
            putOut(player, candle);                                                 // put away
        } else if (level.getGameTime() % 20 == 0 && !player.hasInfiniteMaterials()) {
            candle.hurtAndBreak(1, player, slot);
        }
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack now, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(before, now);
    }

    @Override
    public void appendHoverText(ItemStack candle, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        int left = BURNS - candle.getDamageValue();
        lines.accept(Component.translatable("tooltip.circle_of_inevitability.warden_candle.left", left / 60, String.format("%02d", left % 60)).withStyle(ChatFormatting.GOLD));
        lines.accept(Component.translatable("tooltip.circle_of_inevitability.warden_candle").withStyle(ChatFormatting.GRAY));
        lines.accept(Component.translatable("tooltip.circle_of_inevitability.warden_candle.use").withStyle(ChatFormatting.DARK_GRAY));
    }
}
