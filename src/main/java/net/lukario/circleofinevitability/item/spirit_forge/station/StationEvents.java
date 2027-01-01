package net.lukario.circleofinevitability.item.spirit_forge.station;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Clicks a block never hears of by itself: the left click that strikes the metal or a rune, and sneaking with an empty main hand. */
@EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = EventBusSubscriber.Bus.FORGE)
public final class StationEvents {

    private StationEvents() {}

    private static boolean holdsOff(Level level, BlockPos pos, Player player) {
        if (player.isSpectator()) return false;
        return level.getBlockEntity(pos) instanceof AnvilBlockEntity anvil ? anvil.holdsOff(player.isShiftKeyDown())
                : level.getBlockEntity(pos) instanceof AltarBlockEntity altar && altar.awakening();
    }

    /** Both sides: it is a strike, and breaks nothing (in creative one click would). */
    @SubscribeEvent
    public static boolean onStationStruck(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getAction() == PlayerInteractEvent.LeftClickBlock.Action.ABORT || !holdsOff(event.getLevel(), event.getPos(), event.getEntity())) return false;
        if (event.getEntity() instanceof ServerPlayer player && event.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START) {
            if (player.level().getBlockEntity(event.getPos()) instanceof AnvilBlockEntity anvil) anvil.leftClicked(player);
            else if (player.level().getBlockEntity(event.getPos()) instanceof AltarBlockEntity altar) altar.leftClicked(player);
        }
        return true;
    }

    /** Should a client have broken it all the same. */
    @SubscribeEvent
    public static boolean onStationBroken(BlockEvent.BreakEvent event) {
        return event.getPlayer() instanceof ServerPlayer player && holdsOff(player.level(), event.getPos(), player);
    }

    /** Sneaking with something in the other hand, the game would not ask the block at all. */
    @SubscribeEvent
    public static boolean onStationSneakUsed(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (event.getHand() != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || !player.getMainHandItem().isEmpty() || player.getOffhandItem().isEmpty()
                || player.isSpectator() || !(event.getLevel().getBlockEntity(event.getPos()) instanceof StationBlockEntity station)) return false;
        if (player instanceof ServerPlayer smith) station.use(smith);
        event.setCancellationResult(InteractionResult.SUCCESS);
        return true;
    }
}
