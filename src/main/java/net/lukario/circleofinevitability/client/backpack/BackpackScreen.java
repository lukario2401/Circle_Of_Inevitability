package net.lukario.circleofinevitability.client.backpack;

import net.lukario.circleofinevitability.client.accessory.AccessoryKeybindClient;
import net.lukario.circleofinevitability.item.backpack.BackpackMenu;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** An open backpack: a chest's screen with as many rows as the backpack has. The accessory key shuts it again. */
public final class BackpackScreen extends AbstractContainerScreen<BackpackMenu> {

    private static final Identifier BACKGROUND = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");

    public BackpackScreen(BackpackMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 114 + menu.rows() * 18);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        int top = menu.rows() * 18 + 17;
        graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, leftPos, topPos, 0f, 0f, imageWidth, top, 256, 256);
        graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, leftPos, topPos + top, 0f, 126f, imageWidth, 96, 256, 256);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (AccessoryKeybindClient.ACCESSORY_KEY.isActiveAndMatches(InputConstants.getKey(event))) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }
}
