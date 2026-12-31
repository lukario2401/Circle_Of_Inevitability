package net.lukario.circleofinevitability.client.revolver;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.revolver.CylinderMenu;
import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.item.revolver.ReloadOrder;
import net.lukario.circleofinevitability.item.revolver.RevolverItem;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.network.SOpenCylinderPacket;
import net.lukario.circleofinevitability.network.SReloadOrderPacket;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A revolver's open cylinder, seen from behind: the chambers are numbered in the order they fire. Picture: tools/model_gen/gear/cylinder_gui.py. */
public final class CylinderScreen extends AbstractContainerScreen<CylinderMenu> {

    private static final Identifier PICTURE = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "textures/gui/revolver_cylinder.png");
    private static final Identifier PANEL = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "accessories/panel"), SLOT = Identifier.withDefaultNamespace("container/slot");

    public CylinderScreen(CylinderMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, CylinderMenu.INVENTORY_Y + 82);
        inventoryLabelY = CylinderMenu.INVENTORY_Y - 11;
    }

    // ---- the preferred order: which bullet each chamber should get at a reload (item/revolver/ReloadOrder)

    /** The list of bullets left of the screen: its columns, and the size of a place in it. */
    private static final int COLUMNS = 2, CELL = 18;

    /** What is being set, or null while the real bullets are shown. */
    private List<Item> order;
    /** The bullet a left click puts into a chamber. */
    private Item picked = ModItems.REVOLVER_BULLET.get();
    private List<Item> kinds = List.of();
    private Button copy, clear;
    private boolean ourPress;

    @Override
    protected void init() {
        super.init();
        kinds = new ArrayList<>();
        BuiltInRegistries.ITEM.getTagOrEmpty(RevolverItem.AMMO).forEach(kind -> kinds.add(kind.value()));
        addRenderableWidget(Button.builder(text(order == null ? "" : ".done"), button -> {
            order = order == null ? ReloadOrder.of(menu.gun()) : null;
            rebuildWidgets();
        }).bounds(leftPos + 132, topPos + 109, 37, 16).tooltip(Tooltip.create(text(".hint"))).build());
        copy = addRenderableWidget(Button.builder(text(".copy"), button -> {
            List<Item> now = new ArrayList<>();
            for (int i = 0; i < menu.chambers; i++) now.add(menu.slots.get(i).getItem().getItem());
            order(now);
        }).bounds(listX() + 5, listY() + listHeight() - 39, 36, 16).tooltip(Tooltip.create(text(".copy.hint"))).build());
        clear = addRenderableWidget(Button.builder(text(".clear"), button -> order(Collections.nCopies(menu.chambers, Items.AIR)))
                .bounds(listX() + 5, listY() + listHeight() - 21, 36, 16).tooltip(Tooltip.create(text(".clear.hint"))).build());
        copy.visible = clear.visible = order != null;
    }

    private static Component text(String what, Object... with) {
        return Component.translatable("gui.circle_of_inevitability.revolver.order" + what, with);
    }

    private void order(List<Item> now) {
        order = new ArrayList<>(now);
        ReloadOrder.set(menu.gun(), order);        // shown at once; the server saves it
        PacketHandler.sendToServer(new SReloadOrderPacket(menu.containerId, order));
    }

    private int listX() {
        return leftPos - 48;
    }

    private int listY() {
        return topPos + 14;
    }

    private int listHeight() {
        return (kinds.size() + COLUMNS - 1) / COLUMNS * CELL + 48;
    }

    private boolean overList(double x, double y) {
        return x >= listX() && x < leftPos && y >= listY() && y < listY() + listHeight();
    }

    /** The bullet in the list under the mouse, or null. */
    private Item listed(double x, double y) {
        int column = (int) Math.floor((x - listX() - 5) / CELL), row = (int) Math.floor((y - listY() - 5) / CELL), i = row * COLUMNS + column;
        return column >= 0 && column < COLUMNS && row >= 0 && i < kinds.size() ? kinds.get(i) : null;
    }

    private int chamber() {
        return hoveredSlot != null && hoveredSlot.index < menu.chambers ? hoveredSlot.index : -1;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        ourPress = order != null && press(event);
        return ourPress || super.mouseClicked(event, doubleClick);
    }

    private boolean press(MouseButtonEvent event) {
        Item kind = listed(event.x(), event.y());
        int chamber = chamber();
        if (kind != null) picked = kind;
        else if (chamber >= 0) {
            List<Item> now = new ArrayList<>(order);
            now.set(chamber, event.button() == 1 ? Items.AIR : picked);
            order(now);
        } else return overList(event.x(), event.y()) && !copy.isMouseOver(event.x(), event.y()) && !clear.isMouseOver(event.x(), event.y());
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1f));
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        boolean ours = ourPress;
        ourPress = false;
        return ours || super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        // number keys and Q would move the bullets that are hidden behind the order
        return order != null && chamber() >= 0 && !event.isEscape() && !minecraft.options.keyInventory.isActiveAndMatches(InputConstants.getKey(event)) || super.keyPressed(event);
    }

    private void extractList(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, PANEL, listX(), listY(), 52, listHeight());
        for (int i = 0; i < kinds.size(); i++) {
            int x = listX() + 5 + i % COLUMNS * CELL, y = listY() + 5 + i / COLUMNS * CELL;
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT, x, y, CELL, CELL);
            if (kinds.get(i) == picked) graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFFE3B341);
            graphics.fakeItem(new ItemStack(kinds.get(i)), x + 1, y + 1);
        }
        Item over = listed(mouseX, mouseY);
        if (over != null) graphics.setTooltipForNextFrame(font, new ItemStack(over).getHoverName(), mouseX, mouseY);
    }

    /** The bullets of the order: solid while it is being set, faint in an empty chamber otherwise. */
    @Override
    protected void extractSlot(GuiGraphicsExtractor graphics, Slot slot, int mouseX, int mouseY) {
        if (slot.index >= menu.chambers || order == null && slot.hasItem()) {
            super.extractSlot(graphics, slot, mouseX, mouseY);
            return;
        }
        List<Item> wanted = order == null ? ReloadOrder.of(menu.gun()) : order;
        Item kind = slot.index < wanted.size() ? wanted.get(slot.index) : Items.AIR;
        if (kind != Items.AIR) {
            graphics.fakeItem(new ItemStack(kind), slot.x, slot.y);
            if (order == null) graphics.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, 0xB0141418);
        }
        if (order == null) super.extractSlot(graphics, slot, mouseX, mouseY);       // a bullet being dragged over it
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (order != null && chamber() >= 0) graphics.setComponentTooltipForNextFrame(font, List.of(text(".chamber", new ItemStack(picked).getHoverName()), text(".chamber.any")), mouseX, mouseY);
        else super.extractTooltip(graphics, mouseX, mouseY);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        graphics.blit(RenderPipelines.GUI_TEXTURED, PICTURE, leftPos, topPos, 0f, 0f, imageWidth, imageHeight, 256, 256);
        if (order != null) extractList(graphics, mouseX, mouseY);
        for (int i = 0; i < menu.chambers; i++) {
            Slot slot = menu.slots.get(i);
            graphics.blit(RenderPipelines.GUI_TEXTURED, PICTURE, leftPos + slot.x - 3, topPos + slot.y - 3, 176f, i == 0 ? 22f : 0f, 22, 22, 256, 256);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(font, order == null ? title : text(".title"), titleLabelX, titleLabelY, 0xFF404040, false);
        graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFF404040, false);
        for (int i = 0; i < menu.chambers; i++) {
            String number = String.valueOf(i + 1);
            graphics.text(font, number, CylinderMenu.CENTRE_X + menu.along(i, 49, true) - font.width(number) / 2,
                    CylinderMenu.CENTRE_Y + menu.along(i, 49, false) - 4, i == 0 ? 0xFF9A6A00 : 0xFF404040, false);
        }
    }

    /** Right click with an empty cursor on a revolver in the player's inventory, on any inventory screen. */
    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class Opening {
        @SubscribeEvent
        public static boolean onRevolverSlotPress(ScreenEvent.MouseButtonPressed.Pre event) {
            var player = Minecraft.getInstance().player;
            if (event.getButton() != 1 || event.getInfo().hasShiftDown() || player == null || !(event.getScreen() instanceof AbstractContainerScreen<?> screen)) return false;
            Slot slot = screen.getSlotUnderMouse();
            if (slot == null || !(slot.getItem().getItem() instanceof RevolverItem) || !screen.getMenu().getCarried().isEmpty() || !slot.mayPickup(player)) return false;
            ItemStack gun = slot.getItem();
            for (int i = 0; i < player.getInventory().getContainerSize(); i++)      // by the stack: the creative screen numbers its slots its own way
                if (player.getInventory().getItem(i) == gun) {
                    PacketHandler.sendToServer(new SOpenCylinderPacket(i));
                    return true;
                }
            return false;
        }
    }
}
