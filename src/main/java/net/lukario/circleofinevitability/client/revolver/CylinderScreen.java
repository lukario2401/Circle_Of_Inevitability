package net.lukario.circleofinevitability.client.revolver;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.revolver.CylinderMenu;
import net.lukario.circleofinevitability.item.revolver.RevolverItem;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.network.SOpenCylinderPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** A revolver's open cylinder, seen from behind: the chambers are numbered in the order they fire. Picture: tools/model_gen/gear/cylinder_gui.py. */
public final class CylinderScreen extends AbstractContainerScreen<CylinderMenu> {

    private static final Identifier PICTURE = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "textures/gui/revolver_cylinder.png");

    public CylinderScreen(CylinderMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, CylinderMenu.INVENTORY_Y + 82);
        inventoryLabelY = CylinderMenu.INVENTORY_Y - 11;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        graphics.blit(RenderPipelines.GUI_TEXTURED, PICTURE, leftPos, topPos, 0f, 0f, imageWidth, imageHeight, 256, 256);
        for (int i = 0; i < menu.chambers; i++) {
            Slot slot = menu.slots.get(i);
            graphics.blit(RenderPipelines.GUI_TEXTURED, PICTURE, leftPos + slot.x - 3, topPos + slot.y - 3, 176f, i == 0 ? 22f : 0f, 22, 22, 256, 256);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractLabels(graphics, mouseX, mouseY);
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
