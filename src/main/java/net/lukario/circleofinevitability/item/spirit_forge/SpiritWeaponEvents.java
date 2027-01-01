package net.lukario.circleofinevitability.item.spirit_forge;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Carrying spirit weapons: every awake one drains its carrier each tick wherever it is in the inventory, all fall asleep when nothing is left,
 * and one that is tossed, put away in a chest or dropped at death falls asleep too. Keeps the temper of the awake weapon in the main hand going
 * (Tempers.onTick, and onEnd once when it stops). Nothing to call here: SpiritWeapons is the way in.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SpiritWeaponEvents {

    private static final Identifier TEMPER_REACH = Physique.id("spirit_weapon_temper_reach");

    /** The awake weapon whose temper is at work, by its holder. */
    private static final Map<UUID, ForgedWeapon> TEMPERED = new HashMap<>();

    private SpiritWeaponEvents() {}

    @SubscribeEvent
    public static void onSpiritWeaponTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player)) return;
        SpiritWeaponHits.watchSwing(player);
        if (player.isAlive()) drain(player);
        temper(player);
    }

    private static void drain(ServerPlayer player) {
        List<ItemStack> awake = SpiritWeapons.awakeOnes(player);
        if (awake.isEmpty() || player.isCreative()) return;
        float drain = 0;
        for (ItemStack stack : awake) drain += SpiritWeapons.of(stack).tier().drainPerSecond() / 20f;
        // quietly: standing about with an awake blade digests no potion, hitting with it does
        if (SoulCore.setSpiritualityQuietly(player, SoulCore.getSpirituality(player) - drain) > 0) return;
        for (ItemStack stack : awake) SpiritWeapons.sleep(player, stack, true);
    }

    /** The temper works while an awake weapon is in the main hand. Another weapon is another temper. */
    private static void temper(ServerPlayer player) {
        ItemStack stack = SpiritWeapons.held(player);
        ForgedWeapon weapon = SpiritWeapons.of(stack);
        boolean on = weapon != null && weapon.awake() && player.isAlive();
        ForgedWeapon before = TEMPERED.get(player.getUUID());
        if (before != null && (!on || !before.equals(weapon))) endTemper(player);
        if (on) {
            TEMPERED.put(player.getUUID(), weapon);
            SpiritHooks.temperTick(player, stack, weapon);
        }
        float reach = on ? Tempers.reachBonus(player, weapon) : 0;
        Physique.keep(player, Attributes.ENTITY_INTERACTION_RANGE, TEMPER_REACH, reach, AttributeModifier.Operation.ADD_VALUE, reach != 0);
    }

    private static void endTemper(ServerPlayer player) {
        if (TEMPERED.remove(player.getUUID()) == null) return;
        Physique.remove(player, Attributes.ENTITY_INTERACTION_RANGE, TEMPER_REACH);
        SpiritHooks.temperEnd(player);
    }

    // =========================
    // It leaves its holder
    // =========================

    @SubscribeEvent
    public static void onSpiritWeaponToss(ItemTossEvent event) {
        ItemStack stack = event.getEntity().getItem();
        if (!SpiritWeapons.awake(stack)) return;
        SpiritWeapons.setAwake(stack, false);
        if (event.getPlayer() instanceof ServerPlayer player) temper(player);
    }

    /** Put away in a chest (or left in any other slot that is not their own). */
    @SubscribeEvent
    public static void onSpiritWeaponPutAway(PlayerContainerEvent.Close event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        for (Slot slot : event.getContainer().slots) {
            if (slot.container == player.getInventory() || !SpiritWeapons.awake(slot.getItem())) continue;
            SpiritWeapons.setAwake(slot.getItem(), false);
            slot.setChanged();
        }
    }

    /** LOWEST: a death that something saved them from is none. Their things drop after this. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onSpiritWeaponDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        for (ItemStack stack : SpiritWeapons.awakeOnes(player)) SpiritWeapons.setAwake(stack, false);
        endTemper(player);
    }

    @SubscribeEvent
    public static void onSpiritWeaponLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) endTemper(player);
    }
}
