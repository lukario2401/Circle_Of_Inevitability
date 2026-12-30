package net.lukario.circleofinevitability.item.backpack;

import net.lukario.circleofinevitability.item.accessory.Accessories;
import net.lukario.circleofinevitability.item.accessory.Accessory;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * The backpacks: backpack_1, backpack_2, ... What is inside is saved on the item. Opens with a right click in the hand, or
 * worn on the back (item/accessory/Accessories.BACK) with the accessory key or a right click on its slot.
 *
 * <p>To add a tier: add its rows to ROWS, its name to lang, its item model and worn model, a recipe, and its id to the tag
 * data/circle_of_inevitability/tags/item/accessory/back.json. More than 6 rows does not fit on the screen.
 */
public final class BackpackItem extends Item implements Accessory {

    /** Rows of nine slots of tier 1, 2, ... */
    public static final int[] ROWS = {2, 4, 6};

    public static final List<RegistryObject<Item>> ITEMS = new ArrayList<>();

    public static void register(DeferredRegister<Item> items, Function<String, Item.Properties> properties) {
        for (int i = 0; i < ROWS.length; i++) {
            int tier = i + 1;
            String name = "backpack_" + tier;
            ITEMS.add(items.register(name, () -> new BackpackItem(tier, properties.apply(name).stacksTo(1)
                    .rarity(tier == ROWS.length ? Rarity.EPIC : tier == 1 ? Rarity.COMMON : Rarity.RARE)
                    .component(DataComponents.CONTAINER, ItemContainerContents.EMPTY))));
        }
    }

    public final int tier;

    public BackpackItem(int tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public int rows() {
        return ROWS[tier - 1];
    }

    // ---- opening it

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer user)) return InteractionResult.CONSUME;
        ItemStack stack = user.getItemInHand(hand);
        if (user.isSecondaryUseActive()) {
            ItemStack before = Accessories.worn(user, Accessories.BACK).copy(); // a pack already worn comes into the hand
            Accessories.wear(user, Accessories.BACK, stack.copy());
            user.setItemInHand(hand, before);
            return InteractionResult.CONSUME;
        }
        open(user, stack, () -> user.getItemInHand(hand), hand == InteractionHand.OFF_HAND ? Inventory.SLOT_OFFHAND : user.getInventory().getSelectedSlot());
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean hasUse() {
        return true;
    }

    @Override
    public void use(ServerPlayer player, ItemStack stack) {
        open(player, stack, () -> Accessories.worn(player, Accessories.BACK), BackpackMenu.NOT_IN_INVENTORY);
    }

    @Override
    public void onEquipped(ServerPlayer player, ItemStack stack) {
        if (player.tickCount > 20) sound(player, ModSounds.BACKPACK_EQUIP.get());      // not when they join wearing it
    }

    /** 'where' = the stack that is there now: once it is another one, the backpack shuts. 'slot' = its place in the inventory. */
    private void open(ServerPlayer player, ItemStack stack, Supplier<ItemStack> where, int slot) {
        player.doCloseContainer();      // what is on the cursor goes back into the inventory
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new BackpackMenu(id, inventory, tier, slot, stack, where), stack.getHoverName()));
        sound(player, ModSounds.BACKPACK_OPEN.get());
    }

    static void sound(ServerPlayer player, net.minecraft.sounds.SoundEvent sound) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 0.7f, 1f);
    }

    // ---- using what is in it from outside

    /**
     * Takes one item that 'wanted' likes out of the backpack this player wears, or returns ItemStack.EMPTY. Works while the
     * backpack is open too. For anything that should find its supplies on the player's back (the revolver's bullets).
     */
    public static ItemStack takeOneFromWorn(Player player, Predicate<ItemStack> wanted) {
        ItemStack pack = Accessories.worn(player, Accessories.BACK);
        if (!(pack.getItem() instanceof BackpackItem)) return ItemStack.EMPTY;
        if (player.containerMenu instanceof BackpackMenu menu && menu.pack() == pack) return menu.takeOne(wanted);
        List<ItemStack> inside = new ArrayList<>(contents(pack).allItemsCopyStream().toList());
        for (ItemStack stack : inside) {
            if (stack.isEmpty() || !wanted.test(stack)) continue;
            ItemStack one = stack.split(1);
            pack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(inside));
            return one;
        }
        return ItemStack.EMPTY;
    }

    /** True if the backpack this player wears holds something 'wanted' likes. */
    public static boolean wornHas(Player player, Predicate<ItemStack> wanted) {
        ItemStack pack = Accessories.worn(player, Accessories.BACK);
        return pack.getItem() instanceof BackpackItem && contents(pack).nonEmptyItemCopyStream().anyMatch(wanted);
    }

    /** Copies of what is in the backpack this player wears; empty without one. */
    public static List<ItemStack> wornContents(Player player) {
        ItemStack pack = Accessories.worn(player, Accessories.BACK);
        return pack.getItem() instanceof BackpackItem ? contents(pack).nonEmptyItemCopyStream().toList() : List.of();
    }

    static ItemContainerContents contents(ItemStack pack) {
        return pack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
    }

    // ---- the item

    /** No backpack in a backpack, a shulker box or a bundle. */
    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }

    /** Burned or blown up on the ground: what was inside falls out, as with a shulker box. */
    @Override
    public void onDestroyed(ItemEntity entity) {
        ItemContainerContents inside = entity.getItem().set(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        if (inside != null) ItemUtils.onContainerDestroyed(entity, inside.nonEmptyItemCopyStream());
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack now, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(before, now);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        builder.accept(Component.translatable("tooltip.circle_of_inevitability.backpack.slots", rows() * 9).withStyle(net.minecraft.ChatFormatting.GRAY));
        builder.accept(Component.translatable("tooltip.circle_of_inevitability.backpack.use",
                Component.keybind("key.circle_of_inevitability.accessory")).withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
    }
}
