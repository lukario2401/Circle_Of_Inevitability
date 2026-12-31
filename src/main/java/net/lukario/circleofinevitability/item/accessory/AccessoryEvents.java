package net.lukario.circleofinevitability.item.accessory;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.network.CAccessoriesPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/** Ticks worn accessories, tells them when they are put on or taken off, and shows them to other players. */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AccessoryEvents {

    private AccessoryEvents() {}

    @SubscribeEvent
    public static void onAccessoryTick(TickEvent.PlayerTickEvent.Post event) {
        if (event.player() instanceof ServerPlayer player) tick(player);
    }

    static void tick(ServerPlayer player) {
        AccessoryContainer worn = Accessories.of(player);
        boolean changed = worn.hiddenSeen != worn.hidden();
        worn.hiddenSeen = worn.hidden();
        for (int i = 0; i < worn.getContainerSize(); i++) {
            ItemStack now = worn.getItem(i), before = worn.seen[i], look = asSeen(now);
            if (!ItemStack.matches(look, before)) {
                worn.seen[i] = look;
                changed = true;
                if (!ItemStack.isSameItem(now, before)) {
                    if (before.getItem() instanceof Accessory old) old.onUnequipped(player, before);
                    if (now.getItem() instanceof Accessory fresh) fresh.onEquipped(player, now);
                }
            }
            if (now.getItem() instanceof Accessory accessory && player.isAlive()) accessory.wornTick(player, now);
        }
        if (changed) PacketHandler.sendToTrackingAndSelf(packet(player), player);
    }

    /** A copy without what is inside it: nobody else needs to know, and it can be big. */
    private static ItemStack asSeen(ItemStack stack) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        ItemStack copy = stack.copy();
        copy.remove(DataComponents.CONTAINER);
        return copy;
    }

    private static CAccessoriesPacket packet(ServerPlayer player) {
        return new CAccessoriesPacket(player.getId(), new ArrayList<>(List.of(Accessories.of(player).seen)), Accessories.of(player).hidden());
    }

    @SubscribeEvent
    public static void onAccessoryTracked(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer seen && event.getEntity() instanceof ServerPlayer viewer)
            PacketHandler.sendToPlayer(packet(seen), viewer);
    }

    /** A new body (respawn, or back from the End) wears what the old one still had: at death it was dropped, unless it is kept. */
    @SubscribeEvent
    public static void onAccessoryClone(PlayerEvent.Clone event) {
        AccessoryContainer from = Accessories.of(event.getOriginal()), to = Accessories.of(event.getEntity());
        for (int i = 0; i < from.getContainerSize(); i++) to.setItem(i, from.removeItemNoUpdate(i));
        to.setHidden(from.hidden());
        to.hiddenSeen = -1;
    }

    /** The client makes itself a new body in another dimension, which knows nothing of what was hidden. */
    @SubscribeEvent
    public static void onAccessoryDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        Accessories.of(event.getEntity()).hiddenSeen = -1;
    }
}
