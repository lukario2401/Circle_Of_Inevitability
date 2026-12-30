package net.lukario.circleofinevitability.client.creative;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.client.mixin.CreativeScreenAccess;
import net.lukario.circleofinevitability.item.ModCreativeTabs;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ContainerScreenEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Folded groups in the creative inventory, like Bedrock's: the group's header has a + on it, and a click lays its items
 * out behind it (another click folds them away). The groups are ModCreativeTabs.characteristicSections().
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class CreativeGroups {

    private static final int COLUMNS = 9, ROWS = 5;

    /** Which groups are open: stays so until the game is closed. */
    private static final Set<String> OPEN = new HashSet<>();
    /** The header stacks now in the list, and the stacks of the open groups: looked up by the very object in the slot. */
    private static final Map<ItemStack, ModCreativeTabs.Group> HEADERS = new IdentityHashMap<>();
    private static final Map<ItemStack, ModCreativeTabs.Group> CHILDREN = new IdentityHashMap<>();
    /** The first stack of the list as we laid it out; anything else there means the game has filled the list anew. */
    private static ItemStack first;
    private static boolean ourPress;

    private CreativeGroups() {}

    /** The creative screen, when the folded tab is the one open. */
    private static CreativeModeInventoryScreen folded(Object screen) {
        return screen instanceof CreativeModeInventoryScreen creative
                && CreativeScreenAccess.coi$selectedTab() == ModCreativeTabs.CHARACTERISTICS.get() ? creative : null;
    }

    private static void layOut(CreativeModeInventoryScreen screen, boolean keepScroll) {
        NonNullList<ItemStack> items = screen.getMenu().items;
        CreativeScreenAccess access = (CreativeScreenAccess) screen;
        int row = keepScroll ? Math.round(access.coi$scroll() * hiddenRows(items.size())) : 0;
        items.clear();
        HEADERS.clear();
        CHILDREN.clear();
        for (List<ModCreativeTabs.Group> section : ModCreativeTabs.characteristicSections()) {
            while (items.size() % COLUMNS != 0) items.add(ItemStack.EMPTY);         // each section starts a row
            for (ModCreativeTabs.Group group : section) {
                items.add(group.header());
                HEADERS.put(group.header(), group);
                if (!OPEN.contains(group.id())) continue;
                for (ItemStack stack : group.items()) {
                    items.add(stack);
                    CHILDREN.put(stack, group);
                }
            }
        }
        first = items.get(0);
        int hidden = hiddenRows(items.size());
        float scroll = hidden == 0 ? 0 : (float) Math.min(row, hidden) / hidden;
        access.coi$setScroll(scroll);
        screen.getMenu().scrollTo(scroll);
    }

    private static int hiddenRows(int stacks) {
        return Math.max(0, (stacks + COLUMNS - 1) / COLUMNS - ROWS);
    }

    /** Before the slots are drawn: fill the list if it is not ours yet, and shade the open groups. */
    @SubscribeEvent
    public static void draw(ContainerScreenEvent.Render.Background event) {
        CreativeModeInventoryScreen screen = folded(event.getContainerScreen());
        if (screen == null) return;
        NonNullList<ItemStack> items = screen.getMenu().items;
        if (items.isEmpty() || items.get(0) != first) layOut(screen, false);
        GuiGraphicsExtractor graphics = event.getGuiGraphics();
        for (Slot slot : screen.getMenu().slots) {
            boolean header = HEADERS.containsKey(slot.getItem());
            if (!header && !CHILDREN.containsKey(slot.getItem())) continue;
            boolean open = !header || OPEN.contains(HEADERS.get(slot.getItem()).id());
            if (!open) continue;
            int x = screen.getGuiLeft() + slot.x, y = screen.getGuiTop() + slot.y;
            graphics.fill(x - 1, y - 1, x + 17, y + 17, header ? 0xFF4A3A6E : 0xFF6E5F96);
        }
    }

    /** Over the slots: the + or - of each header. */
    @SubscribeEvent
    public static void marks(ContainerScreenEvent.Render.Foreground event) {
        CreativeModeInventoryScreen screen = folded(event.getContainerScreen());
        if (screen == null) return;
        GuiGraphicsExtractor graphics = event.getGuiGraphics();
        for (Slot slot : screen.getMenu().slots) {
            ModCreativeTabs.Group group = HEADERS.get(slot.getItem());
            if (group == null) continue;
            int x = slot.x + 10, y = slot.y + 10;
            graphics.nextStratum();
            graphics.fill(x, y, x + 7, y + 7, 0xFF000000);
            graphics.fill(x + 1, y + 3, x + 6, y + 4, 0xFFFFFFFF);
            if (!OPEN.contains(group.id())) graphics.fill(x + 3, y + 1, x + 4, y + 6, 0xFFFFFFFF);
        }
        if (screen.getSlotUnderMouse() != null && HEADERS.containsKey(screen.getSlotUnderMouse().getItem()))
            graphics.requestCursor(CursorTypes.POINTING_HAND);
    }

    @SubscribeEvent
    public static boolean press(ScreenEvent.MouseButtonPressed.Pre event) {
        ourPress = false;
        CreativeModeInventoryScreen screen = folded(event.getScreen());
        if (screen == null || event.getInfo().button() != 0 || !screen.getMenu().getCarried().isEmpty()) return false;
        Slot slot = screen.getSlotUnderMouse();
        ModCreativeTabs.Group group = slot == null ? null : HEADERS.get(slot.getItem());
        if (group == null) return false;
        if (!OPEN.remove(group.id())) OPEN.add(group.id());
        layOut(screen, true);
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1f));
        ourPress = true;
        return true;
    }

    @SubscribeEvent
    public static boolean release(ScreenEvent.MouseButtonReleased.Pre event) {
        boolean ours = ourPress;
        ourPress = false;
        return ours;
    }

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        ModCreativeTabs.Group group = HEADERS.get(event.getItemStack());
        if (group == null) return;
        String key = OPEN.contains(group.id()) ? "creativetab.circle_of_inevitability.collapse" : "creativetab.circle_of_inevitability.expand";
        event.getToolTip().add(Component.translatable(key).withStyle(ChatFormatting.YELLOW));
    }
}
