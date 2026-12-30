package net.lukario.circleofinevitability.item.revolver;

import net.lukario.circleofinevitability.item.ModDataComponents;
import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.item.backpack.BackpackItem;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * The preferred order of a revolver: for each chamber the bullet its owner wants there, or Items.AIR for any. It is set on the
 * cylinder's screen, saved on the gun, and a reload builds it as well as the bullets at hand allow:
 * <ol>
 * <li>a chamber gets the kind it asks for, out of what is still in the gun, else out of what is carried;
 * <li>rounds still in the gun that no chamber asks for stay, in the chambers left over;
 * <li>a chamber whose kind has run out gets a plain bullet, else the first other kind there is;
 * <li>a chamber that takes any gets the first kind carried: off hand, inventory, backpack.
 * </ol>
 */
public final class ReloadOrder {

    private ReloadOrder() {}

    /** One for each chamber; Items.AIR = any. */
    public static List<Item> of(ItemStack gun) {
        List<Item> saved = gun.getOrDefault(ModDataComponents.REVOLVER_ORDER.get(), List.of()), all = new ArrayList<>();
        int chambers = gun.getItem() instanceof RevolverItem item ? item.stats().chambers() : 0;
        for (int i = 0; i < chambers; i++) all.add(i < saved.size() ? saved.get(i) : Items.AIR);
        return all;
    }

    public static boolean isSet(ItemStack gun) {
        return of(gun).stream().anyMatch(kind -> kind != Items.AIR);
    }

    /** Anything that is not a bullet counts as "any". */
    public static void set(ItemStack gun, List<Item> order) {
        List<Item> clean = new ArrayList<>();
        for (int i = 0; i < of(gun).size(); i++) clean.add(i < order.size() && RevolverItem.isAmmo(new ItemStack(order.get(i))) ? order.get(i) : Items.AIR);
        if (clean.stream().allMatch(kind -> kind == Items.AIR)) gun.remove(ModDataComponents.REVOLVER_ORDER.get());
        else gun.set(ModDataComponents.REVOLVER_ORDER.get(), List.copyOf(clean));
    }

    /** The bullets this player carries, copied, in the order they are taken: off hand, inventory, worn backpack. */
    static List<ItemStack> carried(Player player) {
        Inventory inventory = player.getInventory();
        List<ItemStack> all = new ArrayList<>();
        all.add(inventory.getItem(Inventory.SLOT_OFFHAND).copy());
        for (int i = 0; i < inventory.getContainerSize(); i++) if (i != Inventory.SLOT_OFFHAND) all.add(inventory.getItem(i).copy());
        all.addAll(BackpackItem.wornContents(player));
        all.removeIf(stack -> !RevolverItem.isAmmo(stack));
        return all;
    }

    /** The full cylinder a reload is heading for. 'fresh' = still to be put in; a chamber nothing is left for is null. */
    record Round(Item kind, boolean fresh) {}

    /**
     * @param carried what may be used, in the order to use it; its counts go down
     * @param endless creative: every kind is there, and plain ones when nothing is carried
     */
    static Round[] plan(List<Item> order, List<Item> loaded, List<ItemStack> carried, boolean endless) {
        Round[] plan = new Round[order.size()];
        List<Item> inGun = new ArrayList<>(loaded);
        for (int i = 0; i < plan.length; i++)
            if (order.get(i) != Items.AIR && inGun.remove(order.get(i))) plan[i] = new Round(order.get(i), false);
        int room = plan.length - loaded.size();                      // what is in the gun stays in it
        for (int i = 0; i < plan.length && room > 0; i++)
            if (plan[i] == null && order.get(i) != Items.AIR && (endless || take(carried, order.get(i)))) {
                plan[i] = new Round(order.get(i), true);
                room--;
            }
        for (int i = 0; i < plan.length && !inGun.isEmpty(); i++) if (plan[i] == null) plan[i] = new Round(inGun.removeFirst(), false);
        for (int i = 0; i < plan.length; i++) {
            if (plan[i] != null) continue;
            Item plain = ModItems.REVOLVER_BULLET.get(), kind = null;
            if (order.get(i) != Items.AIR && take(carried, plain)) kind = plain;
            else for (ItemStack stack : carried) if (!stack.isEmpty()) {
                kind = stack.getItem();
                if (!endless) stack.shrink(1);
                break;
            }
            if (kind == null && endless) kind = plain;
            if (kind != null) plan[i] = new Round(kind, true);
        }
        return plan;
    }

    private static boolean take(List<ItemStack> carried, Item kind) {
        for (ItemStack stack : carried) if (stack.is(kind)) {
            stack.shrink(1);
            return true;
        }
        return false;
    }
}
