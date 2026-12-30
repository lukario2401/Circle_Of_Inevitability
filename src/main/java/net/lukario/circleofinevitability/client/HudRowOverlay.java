package net.lukario.circleofinevitability.client;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.screen.ScreenImages;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Client-side renderer for the rows of small pictures over the hearts and the armour. The server shows and hides them with
 * combat/HudRow. Drawn every frame by HudLayerHook.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class HudRowOverlay {

    /** The hearts begin this far left of the middle, and this far over the bottom. */
    private static final int LEFT = 91, HEARTS = 39;
    private static final int GAP = 1;

    /** A picture (null: a gap) and how large it is drawn. */
    private record Sign(Identifier image, int size) {
        /** "moon_7" is as large as its row, "moon_7@16" has a size of its own. */
        static Sign read(String text, int size) {
            int at = text.lastIndexOf('@');
            if (at > 0) try {
                size = Mth.clamp(Integer.parseInt(text.substring(at + 1)), 1, 64);
                text = text.substring(0, at);
            } catch (NumberFormatException ignored) {}                                          // an @ that belongs to the name
            return new Sign(text.isEmpty() ? null : ScreenImages.texture(text), size);
        }
    }

    private record Row(int height, List<Sign> signs) {}

    /** In the order they were shown: the oldest is the lowest. */
    private static final Map<String, Row> ROWS = new LinkedHashMap<>();

    public static void show(String name, int size, List<String> images) {
        if (images.isEmpty() || size <= 0) ROWS.remove(name);
        else {
            List<Sign> signs = images.stream().map(image -> Sign.read(image, size)).toList();
            ROWS.put(name, new Row(signs.stream().mapToInt(Sign::size).max().orElse(size), signs));
        }
    }

    public static void clear() {
        ROWS.clear();
    }

    @SubscribeEvent
    public static void onHudRowClientTick(TickEvent.ClientTickEvent.Post event) {
        if (!ROWS.isEmpty() && Minecraft.getInstance().player == null) clear();                // left the world
    }

    /** How far over the bottom of the screen the hearts and the armour end. */
    private static int statusTop(Minecraft minecraft, Player player) {
        if (minecraft.gameMode == null || !minecraft.gameMode.canHurtPlayer()) return HEARTS - 10;   // no hearts there
        int rows = Math.max(1, Mth.ceil((player.getMaxHealth() + player.getAbsorptionAmount()) / 2f / 10f));
        int top = HEARTS + (rows - 1) * Math.max(10 - (rows - 2), 3);                            // as the game packs them
        return player.getArmorValue() > 0 ? top + 10 : top;
    }

    // Called every frame by HudLayerHook.
    public static void render(GuiGraphicsExtractor guiGraphics) {
        if (ROWS.isEmpty()) return;
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || player.isSpectator()) return;
        int y = guiGraphics.guiHeight() - statusTop(minecraft, player) - 2;
        for (Row row : ROWS.values()) {
            int x = guiGraphics.guiWidth() / 2 - LEFT;
            y -= row.height();
            for (Sign sign : row.signs()) {
                int size = sign.size();
                if (sign.image() != null) {
                    guiGraphics.blit(RenderPipelines.GUI_TEXTURED, sign.image(), x, y + (row.height() - size) / 2, 0f, 0f, size, size, size, size, size, size, 0xFFFFFFFF);
                }
                x += size + GAP;
            }
            y -= 2;
        }
    }
}
