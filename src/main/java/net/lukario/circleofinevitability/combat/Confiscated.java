package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Taken out of somebody's hands, or off their body: a hand that disarms, a war that strips, a crowd that lays down what it carries.
 *
 *   Confiscated.take(target, Confiscated.HANDS, 100, player.position());      // how many things. A player has them back after 5 seconds
 *   Confiscated.take(target, Confiscated.EVERYTHING, 200, feet);              // armour too
 *   Confiscated.giveBack(player)      Confiscated.isMissing(player)
 *
 * What a CREATURE loses lies at the place you name, for anybody to pick up. What a PLAYER loses is never out in the world: it is kept with them,
 * comes back into the same slot when the time is up (or into the pack, or at their feet when that is full), and at once when they die, leave
 * or the server comes back from a crash. Things of summoned likenesses are not real and are only gone.
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Confiscated {

    public static final Set<EquipmentSlot> HANDS = Set.of(EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND);
    public static final Set<EquipmentSlot> EVERYTHING = Set.of(EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    private static final String TAG = "coi_confiscated";
    /** Who misses something in this run of the server, and until when. */
    private static final Map<UUID, Long> UNTIL = new HashMap<>();

    private Confiscated() {}

    private static final java.util.List<java.util.function.Predicate<LivingEntity>> IMMUNE = new java.util.ArrayList<>();

    /** Once, in a static block: nobody takes anything out of the hands of these. */
    public static void addImmunity(java.util.function.Predicate<LivingEntity> rule) { IMMUNE.add(rule); }

    public static boolean isImmune(LivingEntity one) { return IMMUNE.stream().anyMatch(rule -> rule.test(one)); }

    public static int take(LivingEntity who, Set<EquipmentSlot> slots, int ticks, Vec3 lands) {
        if (!(who.level() instanceof ServerLevel sl) || !who.isAlive() || FalseBody.isFalse(who) || isImmune(who)) return 0;
        int taken = 0;
        for (EquipmentSlot slot : slots) {
            ItemStack stack = who.getItemBySlot(slot);
            if (stack.isEmpty()) continue;
            if (who instanceof Player player) {
                if (player.isCreative() || player.isSpectator()) return 0;
                keep(player, slot, stack.copy());
                UNTIL.merge(player.getUUID(), sl.getGameTime() + ticks, Math::max);
            } else if (!Projection.is(who)) {
                ItemEntity item = new ItemEntity(sl, lands.x, lands.y + .3, lands.z, stack.copy());
                item.setDefaultPickUpDelay();
                sl.addFreshEntity(item);
            }
            who.setItemSlot(slot, ItemStack.EMPTY);
            taken++;
        }
        return taken;
    }

    private static void keep(Player player, EquipmentSlot slot, ItemStack stack) {
        var ops = player.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        CompoundTag one = new CompoundTag();
        one.putString("slot", slot.getName());
        one.store("item", ItemStack.CODEC, ops, stack);
        ListTag list = player.getPersistentData().getListOrEmpty(TAG);
        list.add(one);
        player.getPersistentData().put(TAG, list);
    }

    public static boolean isMissing(Player player) { return !player.getPersistentData().getListOrEmpty(TAG).isEmpty(); }

    public static void giveBack(Player player) {
        ListTag list = player.getPersistentData().getListOrEmpty(TAG);
        player.getPersistentData().remove(TAG);
        UNTIL.remove(player.getUUID());
        var ops = player.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        for (var tag : list) if (tag instanceof CompoundTag one) {
            ItemStack stack = one.read("item", ItemStack.CODEC, ops).orElse(ItemStack.EMPTY);
            if (stack.isEmpty()) continue;
            EquipmentSlot slot = EquipmentSlot.byName(one.getStringOr("slot", "mainhand"));
            if (player.getItemBySlot(slot).isEmpty()) player.setItemSlot(slot, stack);
            else if (!player.getInventory().add(stack)) player.drop(stack, false);
        }
    }

    @SubscribeEvent
    public static void onConfiscatedTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player) || player.tickCount % 5 != 0 || !player.isAlive()) return;
        Long until = UNTIL.get(player.getUUID());
        if (until != null ? player.level().getGameTime() >= until : player.tickCount % 100 == 0 && isMissing(player)) giveBack(player);
    }

    /** Before anything drops. */
    @SubscribeEvent(priority = Priority.HIGHEST)
    public static void onConfiscatedDeath(LivingDeathEvent event) { if (event.getEntity() instanceof ServerPlayer player && isMissing(player)) giveBack(player); }

    @SubscribeEvent
    public static void onConfiscatedLogout(PlayerEvent.PlayerLoggedOutEvent event) { if (isMissing(event.getEntity())) giveBack(event.getEntity()); }

    @SubscribeEvent
    public static void onConfiscatedLogin(PlayerEvent.PlayerLoggedInEvent event) { if (isMissing(event.getEntity())) giveBack(event.getEntity()); }

    @SubscribeEvent
    public static void onConfiscatedStopped(ServerStoppedEvent event) { UNTIL.clear(); }
}
