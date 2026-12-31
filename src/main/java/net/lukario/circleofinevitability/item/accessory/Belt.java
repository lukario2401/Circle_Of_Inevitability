package net.lukario.circleofinevitability.item.accessory;

import net.lukario.circleofinevitability.camera.DetachedCamera;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** The belt key (default R): what hangs on the belt goes into the empty main hand, and back again. Anything in the tag accessory/belt. */
public final class Belt {

    private Belt() {}

    /** The main hand is empty and something hangs on the belt. */
    public static boolean canDraw(Player player) {
        return player.getMainHandItem().isEmpty() && !Accessories.worn(player, Accessories.BELT).isEmpty();
    }

    /** The belt is empty and what is in the main hand fits on it. */
    public static boolean canPutBack(Player player) {
        ItemStack held = player.getMainHandItem();
        return Accessories.worn(player, Accessories.BELT).isEmpty() && held.getCount() == 1 && Accessories.BELT.fits(held);
    }

    /** The key was pressed. True if something moved. */
    public static boolean use(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || DetachedCamera.active(player) || player.containerMenu != player.inventoryMenu) return false;
        boolean draw = canDraw(player);
        if (!draw && !canPutBack(player)) return false;
        ItemStack moved = draw ? Accessories.worn(player, Accessories.BELT) : player.getMainHandItem();
        Accessories.wear(player, Accessories.BELT, draw ? ItemStack.EMPTY : moved);
        player.setItemInHand(InteractionHand.MAIN_HAND, draw ? moved : ItemStack.EMPTY);
        player.level().playSound(null, player.getX(), player.getY() + 1, player.getZ(), (draw ? ModSounds.REVOLVER_SPIN : ModSounds.BACKPACK_EQUIP).get(),
                SoundSource.PLAYERS, 0.5f, draw ? 1.1f : 1.4f);
        return true;
    }
}
