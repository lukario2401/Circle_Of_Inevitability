package net.lukario.circleofinevitability.client;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.contextualbar.ContextualBar;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.GameType;

import java.util.HashMap;
import java.util.Map;

/**
 * Small icon near the hunger bar showing the player's current pathway.
 * Drawn every frame by HudLayerHook; disappears when the pathway has no icon (or is "none").
 *
 * To give another pathway an icon: add a PNG to assets/circle_of_inevitability/textures/gui/pathway_icons/
 * and one line in the static block below, using the exact name from /soul setPathway.
 */
public class PathwayHudIcon {

    private static final int ICON_SIZE = 16; // on-screen size in GUI pixels (any square PNG works)

    private static final Map<String, Identifier> ICONS = new HashMap<>();

    static {
        ICONS.put("Filthy Monarch", icon("filthy_monarch"));
        ICONS.put("Thunder God", icon("thunder_god"));
        ICONS.put("Author", icon("author"));
        ICONS.put("White Angel", icon("white_angel"));
        ICONS.put("Omniscient Eye", icon("omniscient_eye"));
        ICONS.put("Attendant Of Mysteries", icon("attendant_of_mysteries"));
        ICONS.put("Beauty Goddess", icon("beauty_goddess"));            // shows once the Pathway exists (docs/pathways/BEAUTY_GODDESS.md)
        ICONS.put("God Of Decay", icon("god_of_decay"));
        ICONS.put("Hand Of God", icon("hand_of_god"));                  // shows once the Pathway exists (docs/pathways/HAND_OF_GOD.md)
        ICONS.put("Knight Of Misfortune", icon("knight_of_misfortune")); // docs/pathways/KNIGHT_OF_MISFORTUNE.md
        ICONS.put("Abomination", icon("abomination"));                  // shows once the Pathway exists (docs/pathways/ABOMINATION.md)
        ICONS.put("Prince Of Abolition", icon("prince_of_abolition"));  // docs/pathways/PRINCE_OF_ABOLITION.md
        ICONS.put("Knowledge Emperor", icon("knowledge_emperor"));      // shows once the Pathway exists (docs/pathways/KNOWLEDGE_EMPEROR.md)
        ICONS.put("Illuminator", icon("illuminator"));                  // shows once the Pathway exists (docs/pathways/ILLUMINATOR.md)
        ICONS.put("Star Dragon", icon("star_dragon"));                  // shows once the Pathway exists (docs/pathways/star_dragon/STAR_DRAGON.md)
        ICONS.put("Hand Of Order", icon("hand_of_order"));              // docs/pathways/HAND_OF_ORDER.md
        ICONS.put("Key Of Stars", icon("key_of_stars"));                // shows once the Pathway exists (docs/pathways/KEY_OF_STARS.md)
        ICONS.put("Observer", icon("observer"));                        // shows once the Pathway exists (docs/pathways/observer/OBSERVER.md)
        ICONS.put("Truth", icon("truth"));                              // docs/pathways/truth/TRUTH.md
        ICONS.put("Blade Of Fate", icon("blade_of_fate"));              // docs/pathways/blade_of_fate/BLADE_OF_FATE.md
        ICONS.put("Dark Angel", icon("dark_angel"));                    // docs/pathways/dark_angel/DARK_ANGEL.md
        ICONS.put("Pale Emperor", icon("pale_emperor"));                // the Death pathway (docs/pathways/pale_emperor/PALE_EMPEROR.md)
        ICONS.put("Angel Of Redemption", icon("eternal_aeon"));                // shows once the Pathway exists (docs/pathways/angel_of_redemption/ANGEL_OF_REDEMPTION.md)
    }

    private static Identifier icon(String fileName) {
        return Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "textures/gui/pathway_icons/" + fileName + ".png");
    }

    public static void render(GuiGraphicsExtractor guiGraphics) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null) return;
        if (minecraft.gameMode != null && minecraft.gameMode.getPlayerMode() == GameType.SPECTATOR) return;

        Identifier texture = ICONS.get(ClientPathwayData.getPathway());
        if (texture == null) return;

        int right = guiGraphics.guiWidth() / 2 + ContextualBar.WIDTH / 2;
        int x = SpiritualityHud.isVisible(minecraft) ? right + 3 : right - ICON_SIZE;
        int y = guiGraphics.guiHeight() - SpiritualityHud.rightStatusTopOffset(minecraft) - ICON_SIZE - 1;

        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0f, 0f, ICON_SIZE, ICON_SIZE,
                ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE);
    }
}
