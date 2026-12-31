package net.lukario.circleofinevitability.client.accessory;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.client.mixin.RecipeBookAccess;
import net.lukario.circleofinevitability.item.accessory.Accessories;
import net.lukario.circleofinevitability.item.accessory.Accessory;
import net.lukario.circleofinevitability.item.accessory.AccessorySlot;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.network.SHideAccessoriesPacket;
import net.lukario.circleofinevitability.network.SUseAccessoryPacket;
import net.lukario.circleofinevitability.sounds.ModSounds;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ContainerScreenEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * The gold ring over the off hand slot of the inventory (survival and creative): a click shows the accessory slots in a panel
 * left of the chestplate slot, another click hides them. The slots themselves are real ones (item/accessory/AccessorySlot);
 * the panel is drawn as big as their number asks for. It is where the recipe book opens, so opening one shuts the other.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class AccessoryPanel {

    /** Where the chestplate slot is on the creative inventory. */
    public static final int CREATIVE_CHEST_Y = 33;
    private static final int SURVIVAL_CHEST_Y = 26;
    private static final int RING = 16, LOOK_HEIGHT = 11;

    private static final Identifier RING_SPRITE = sprite("ring"), RING_HOVER = sprite("ring_hover"), RING_OPEN = sprite("ring_open"), RING_OPEN_HOVER = sprite("ring_open_hover"),
            PANEL = sprite("panel"), SLOT = Identifier.withDefaultNamespace("container/slot");

    /** The player wants it open: stays so from one opening of the inventory to the next. */
    private static boolean open;
    /** This mouse press was ours, so its release is too (the inventory would drop the carried stack at it). */
    private static boolean ourPress;

    private AccessoryPanel() {}

    private static Identifier sprite(String name) {
        return Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "accessories/" + name);
    }

    /** A screen that has the ring, or null. */
    private static AbstractContainerScreen<?> inventory(Screen screen) {
        if (screen instanceof InventoryScreen inventory) return inventory;
        return screen instanceof CreativeModeInventoryScreen creative && creative.isInventoryOpen() ? creative : null;
    }

    private static boolean recipeBookOpen(Screen screen) {
        return screen instanceof RecipeBookAccess access && access.coi$recipeBook().isVisible();
    }

    // ---- where things are, on the screen

    private static int ringX(AbstractContainerScreen<?> screen) {
        return screen.getGuiLeft() + (screen instanceof InventoryScreen ? 77 : 35);
    }

    private static int ringY(AbstractContainerScreen<?> screen) {
        return screen.getGuiTop() + (screen instanceof InventoryScreen ? 44 : 3);
    }

    private static boolean overRing(AbstractContainerScreen<?> screen, double x, double y) {
        return inside(x, y, ringX(screen), ringY(screen), RING, RING);
    }

    private static boolean inside(double x, double y, int left, int top, int width, int height) {
        return x >= left && y >= top && x < left + width && y < top + height;
    }

    /** x, y, width and height of the panel. Its open right side lies 4 pixels over the edge of the inventory. */
    private static int[] panel(AbstractContainerScreen<?> screen) {
        int chestY = screen instanceof InventoryScreen ? SURVIVAL_CHEST_Y : CREATIVE_CHEST_Y, left = 0, bottom = 0;
        for (int i = 0; i < Accessories.SLOTS.size(); i++) {
            left = Math.min(left, AccessorySlot.x(i));
            bottom = Math.max(bottom, AccessorySlot.y(i, chestY));
        }
        return new int[]{screen.getGuiLeft() + left - 7, screen.getGuiTop() + chestY - 8, 11 - left, bottom - chestY + 34 + 2 * LOOK_HEIGHT};
    }

    /** The two buttons under the slots: you see your own accessories, and those of others. x and y of the first; the second is right under it. */
    private static int[] looks(AbstractContainerScreen<?> screen) {
        int[] panel = panel(screen);
        return new int[]{screen.getGuiLeft() + AccessorySlot.x(0) - 1, panel[1] + panel[3] - 8 - 2 * LOOK_HEIGHT};
    }

    /** Which of them is under the mouse: 0 yourself, 1 others, -1 none. */
    private static int look(AbstractContainerScreen<?> screen, double x, double y) {
        int[] at = looks(screen);
        for (int i = 0; i < 2; i++) if (inside(x, y, at[0], at[1] + i * LOOK_HEIGHT, 18, LOOK_HEIGHT)) return i;
        return -1;
    }

    // ---- drawing

    @SubscribeEvent
    public static void onAccessoryPanelDraw(ContainerScreenEvent.Render.Background event) {
        AbstractContainerScreen<?> screen = inventory(event.getContainerScreen());
        if (screen == null) return;
        AccessorySlot.shown = open && !recipeBookOpen(screen);
        GuiGraphicsExtractor graphics = event.getGuiGraphics();
        int mouseX = event.getMouseX(), mouseY = event.getMouseY();
        boolean hovered = overRing(screen, mouseX, mouseY);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, AccessorySlot.shown ? hovered ? RING_OPEN_HOVER : RING_OPEN : hovered ? RING_HOVER : RING_SPRITE,
                ringX(screen), ringY(screen), RING, RING);
        if (hovered) {
            graphics.requestCursor(CursorTypes.POINTING_HAND);
            tooltip(graphics, Component.translatable("accessory.circle_of_inevitability"), mouseX, mouseY);
        }
        if (!AccessorySlot.shown) return;
        int[] panel = panel(screen);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, PANEL, panel[0], panel[1], panel[2], panel[3]);
        drawLooks(screen, graphics, mouseX, mouseY);
        int chestY = screen instanceof InventoryScreen ? SURVIVAL_CHEST_Y : CREATIVE_CHEST_Y;
        for (int i = 0; i < Accessories.SLOTS.size(); i++) {
            int x = screen.getGuiLeft() + AccessorySlot.x(i), y = screen.getGuiTop() + AccessorySlot.y(i, chestY);
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT, x - 1, y - 1, 18, 18);
            if (inside(mouseX, mouseY, x - 1, y - 1, 18, 18) && Accessories.of(Minecraft.getInstance().player).getItem(i).isEmpty()
                    && screen.getMenu().getCarried().isEmpty())
                tooltip(graphics, Accessories.SLOTS.get(i).displayName(), mouseX, mouseY);
        }
    }

    private static void drawLooks(AbstractContainerScreen<?> screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int[] at = looks(screen);
        int over = look(screen, mouseX, mouseY);
        for (int i = 0; i < 2; i++) {
            boolean hidden = Accessories.of(Minecraft.getInstance().player).isHidden(i == 1);
            String name = (i == 0 ? "look_self" : "look_others") + (hidden ? "_off" : "");
            int y = at[1] + i * LOOK_HEIGHT;
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite(name), at[0], y, 18, LOOK_HEIGHT);
            if (over != i) continue;
            graphics.outline(at[0], y, 18, LOOK_HEIGHT, 0xFFFFFFFF);
            graphics.requestCursor(CursorTypes.POINTING_HAND);
            tooltip(graphics, Component.translatable("accessory.circle_of_inevitability." + name), mouseX, mouseY);
        }
    }

    private static void tooltip(GuiGraphicsExtractor graphics, Component text, int x, int y) {
        graphics.setTooltipForNextFrame(Minecraft.getInstance().font, text, x, y);
    }

    // ---- clicking

    @SubscribeEvent
    public static boolean onAccessoryPanelPress(ScreenEvent.MouseButtonPressed.Pre event) {
        ourPress = pressed(event.getScreen(), event.getMouseX(), event.getMouseY(), event.getInfo());
        return ourPress;
    }

    private static boolean pressed(Screen any, double x, double y, MouseButtonEvent info) {
        AbstractContainerScreen<?> screen = inventory(any);
        if (screen == null) return false;
        if (overRing(screen, x, y)) {
            if (info.button() == 0) toggle(screen, info);
            return true;
        }
        if (!AccessorySlot.shown) return false;
        if (screen.getSlotUnderMouse() != null) {
            int slot = accessorySlot(screen, x, y);
            if (slot < 0 || info.button() != 1 || !screen.getMenu().getCarried().isEmpty()
                    || !(Accessories.of(Minecraft.getInstance().player).getItem(slot).getItem() instanceof Accessory accessory) || !accessory.hasUse()) return false;
            PacketHandler.sendToServer(new SUseAccessoryPacket(slot));       // right click: open the backpack where it hangs
            return true;
        }
        int look = look(screen, x, y);
        if (look >= 0) {
            boolean hide = !Accessories.of(Minecraft.getInstance().player).isHidden(look == 1);
            Accessories.of(Minecraft.getInstance().player).hide(look == 1, hide);
            PacketHandler.sendToServer(new SHideAccessoriesPacket(look == 1, hide));
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1f));
            return true;
        }
        int[] panel = panel(screen);
        return inside(x, y, panel[0], panel[1], panel[2], panel[3]);        // the panel's edge is not "outside", where stacks are thrown
    }

    /** Which accessory slot is under the mouse, or -1. */
    private static int accessorySlot(AbstractContainerScreen<?> screen, double x, double y) {
        int chestY = screen instanceof InventoryScreen ? SURVIVAL_CHEST_Y : CREATIVE_CHEST_Y;
        for (int i = 0; i < Accessories.SLOTS.size(); i++)
            if (inside(x, y, screen.getGuiLeft() + AccessorySlot.x(i) - 1, screen.getGuiTop() + AccessorySlot.y(i, chestY) - 1, 18, 18)) return i;
        return -1;
    }

    @SubscribeEvent
    public static boolean onAccessoryPanelRelease(ScreenEvent.MouseButtonReleased.Pre event) {
        boolean ours = ourPress;
        ourPress = false;
        return ours;
    }

    private static void toggle(AbstractContainerScreen<?> screen, MouseButtonEvent info) {
        open = !AccessorySlot.shown;
        if (open && recipeBookOpen(screen)) {
            // the only picture button of this screen is the recipe book's own: it shuts it and moves everything back
            for (var child : List.copyOf(screen.children())) if (child instanceof ImageButton button) button.onPress(info);
        }
        AccessorySlot.shown = open && !recipeBookOpen(screen);
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(
                (open ? ModSounds.ACCESSORIES_OPEN : ModSounds.ACCESSORIES_CLOSE).get(), 1f));
    }

    // ---- from the server (network/CAccessoriesPacket)

    /** What a player in view wears now, and which accessories they do not want to see (matters for yourself only). What is in your own slots comes with your inventory. */
    public static void playerWears(int id, List<ItemStack> worn, int hidden) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !(minecraft.level.getEntity(id) instanceof Player player)) return;
        Accessories.of(player).setHidden(hidden);
        if (player == minecraft.player) return;
        for (int i = 0; i < Math.min(worn.size(), Accessories.SLOTS.size()); i++) Accessories.of(player).setItem(i, worn.get(i));
    }
}
