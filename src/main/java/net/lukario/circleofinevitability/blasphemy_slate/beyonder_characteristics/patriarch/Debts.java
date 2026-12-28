package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

import java.util.*;

/**
 * "What was once yours". A mob that takes something carries it in its own saved data, and drops it when it dies, so nothing real is
 * ever lost. What a player takes is in their inventory. For 10 minutes after you lose something, That Is Mine knows where it is.
 */
public final class Debts {

    static final int REMEMBERED = 12000;
    private static final String TAG = "patriarch_debts";

    /** Something of 'owner's that 'holder' (a creature, or an item on the ground) has. */
    static final class Lost {
        final UUID holder;
        final ItemStack stack;
        long until;

        Lost(UUID holder, ItemStack stack, long until) {
            this.holder = holder;
            this.stack = stack;
            this.until = until;
        }
    }

    private static final Map<UUID, List<Lost>> LOST = new HashMap<>();

    private Debts() {}

    static List<Lost> of(UUID owner, ServerLevel sl) {
        List<Lost> list = LOST.computeIfAbsent(owner, id -> new ArrayList<>());
        list.removeIf(one -> one.until < sl.getGameTime());
        return list;
    }

    static void lost(UUID owner, UUID holder, ItemStack stack, ServerLevel sl) {
        List<Lost> list = of(owner, sl);
        list.add(new Lost(holder, stack.copy(), sl.getGameTime() + REMEMBERED));
        if (list.size() > 64) list.removeFirst();
    }

    /** A thing on the ground of anyone's was picked up: now it is in somebody's pocket. */
    static void pickedUp(UUID itemId, UUID picker) {
        for (List<Lost> list : LOST.values()) {
            for (int i = 0; i < list.size(); i++) {
                Lost one = list.get(i);
                if (one.holder.equals(itemId)) list.set(i, new Lost(picker, one.stack, one.until));
            }
        }
    }

    static void carriesOff(LivingEntity taker, UUID owner, ItemStack stack, ServerLevel sl) {
        lost(owner, taker.getUUID(), stack, sl);
        CompoundTag debt = new CompoundTag();
        debt.store("owner", UUIDUtil.CODEC, owner);
        if (!(taker instanceof ServerPlayer) && !stack.isEmpty()) {
            debt.store("item", ItemStack.CODEC, sl.registryAccess().createSerializationContext(NbtOps.INSTANCE), stack);
            if (taker instanceof Mob mob) mob.setPersistenceRequired();
        }
        ListTag list = taker.getPersistentData().getListOrEmpty(TAG);
        list.add(debt);
        taker.getPersistentData().put(TAG, list);
    }

    static boolean owes(LivingEntity holder, UUID owner) {
        ListTag list = holder.getPersistentData().getListOrEmpty(TAG);
        for (int i = 0; i < list.size(); i++)
            if (owner.equals(list.getCompoundOrEmpty(i).read("owner", UUIDUtil.CODEC).orElse(null))) return true;
        return false;
    }

    /** Takes every debt to 'owner' off 'holder' and returns the real things a mob carried. */
    static List<ItemStack> collect(LivingEntity holder, UUID owner, ServerLevel sl) {
        List<ItemStack> things = new ArrayList<>();
        ListTag list = holder.getPersistentData().getListOrEmpty(TAG);
        for (int i = list.size() - 1; i >= 0; i--) {
            CompoundTag debt = list.getCompoundOrEmpty(i);
            if (!owner.equals(debt.read("owner", UUIDUtil.CODEC).orElse(null))) continue;
            debt.read("item", ItemStack.CODEC, sl.registryAccess().createSerializationContext(NbtOps.INSTANCE)).ifPresent(things::add);
            list.remove(i);
        }
        return things;
    }

    /** It died: what it carried lies where it fell. */
    static void dies(LivingEntity dead, ServerLevel sl) {
        ListTag list = dead.getPersistentData().getListOrEmpty(TAG);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag debt = list.getCompoundOrEmpty(i);
            debt.read("item", ItemStack.CODEC, sl.registryAccess().createSerializationContext(NbtOps.INSTANCE)).ifPresent(stack -> {
                ItemEntity item = new ItemEntity(sl, dead.getX(), dead.getY() + 0.5, dead.getZ(), stack);
                sl.addFreshEntity(item);
                debt.read("owner", UUIDUtil.CODEC).ifPresent(owner -> lost(owner, item.getUUID(), stack, sl));
            });
        }
        dead.getPersistentData().remove(TAG);
    }

    static void stops() {
        LOST.clear();
    }
}
