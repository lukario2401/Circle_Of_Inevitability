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
        ICONS.put("Abyss", icon("filthy_monarch"));
        ICONS.put("Tyrant", icon("thunder_god"));
        ICONS.put("Visionary", icon("author"));
        ICONS.put("Sun", icon("white_angel"));
        ICONS.put("White Tower", icon("omniscient_eye"));
        ICONS.put("Miracle Invoker", icon("attendant_of_mysteries"));
        ICONS.put("Fool", icon("fool_pathway"));               // docs/pathways/fool_pathway/FOOL.md
        ICONS.put("Moon", icon("beauty_goddess"));            // shows once the Pathway exists (docs/pathways/MOON.md)
        ICONS.put("Left Hand Of Decay", icon("god_of_decay"));
        ICONS.put("Twilight Giant", icon("hand_of_god"));                  // shows once the Pathway exists (docs/pathways/TWILIGHT_GIANT.md)
        ICONS.put("Servant Of Concealment", icon("knight_of_misfortune")); // docs/pathways/SERVANT_OF_CONCEALMENT.md
        ICONS.put("Darkness", icon("darkness_pathway"));       // docs/pathways/darkness_pathway/DARKNESS.md
        ICONS.put("Chained", icon("abomination"));                  // shows once the Pathway exists (docs/pathways/CHAINED.md)
        ICONS.put("Duke Of Entropy", icon("prince_of_abolition"));  // docs/pathways/DUKE_OF_ENTROPY.md
        ICONS.put("Hermit", icon("knowledge_emperor"));      // shows once the Pathway exists (docs/pathways/HERMIT.md)
        ICONS.put("Paragon", icon("illuminator"));                  // shows once the Pathway exists (docs/pathways/PARAGON.md)
        ICONS.put("Condenser", icon("star_dragon"));                  // shows once the Pathway exists (docs/pathways/condenser/CONDENSER.md)
        ICONS.put("Justiciar", icon("hand_of_order"));              // docs/pathways/JUSTICIAR.md
        ICONS.put("Planeswalker", icon("key_of_stars"));        // docs/pathways/PLANESWALKER.md
        ICONS.put("Door", icon("door_pathway"));                // docs/pathways/door_pathway/DOOR.md
        ICONS.put("Sublunary Eye", icon("observer"));                        // shows once the Pathway exists (docs/pathways/sublunary_eye/SUBLUNARY_EYE.md)
        ICONS.put("Chaos Mist", icon("truth"));                              // docs/pathways/chaos_mist/CHAOS_MIST.md
        ICONS.put("Eternal Edict", icon("blade_of_fate"));              // docs/pathways/eternal_edict/ETERNAL_EDICT.md
        ICONS.put("Second Law", icon("second_law"));                    // docs/pathways/second_law/SECOND_LAW.md
        ICONS.put("Everlasting", icon("everlasting"));                  // docs/pathways/everlasting/EVERLASTING.md
        ICONS.put("Tail Devourer", icon("tail_devourer"));              // docs/pathways/tail_devourer/TAIL_DEVOURER.md
        ICONS.put("Chaos Primogenitor", icon("chaos_primogenitor"));    // docs/pathways/chaos_primogenitor/CHAOS_PRIMOGENITOR.md
        ICONS.put("Black Emperor", icon("black_emperor"));              // docs/pathways/black_emperor/BLACK_EMPEROR.md
        ICONS.put("Patriarch", icon("patriarch"));                      // docs/pathways/patriarch/PATRIARCH.md
        ICONS.put("Hanged Man", icon("dark_angel"));                    // docs/pathways/hanged_man/HANGED_MAN.md
        ICONS.put("Death", icon("pale_emperor"));                // the Death pathway (docs/pathways/death/DEATH.md)
        ICONS.put("Eternal Aeon", icon("eternal_aeon"));                // shows once the Pathway exists (docs/pathways/eternal_aeon/ETERNAL_AEON.md)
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
