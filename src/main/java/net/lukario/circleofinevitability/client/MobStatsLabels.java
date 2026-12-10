package net.lukario.circleofinevitability.client;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The live stats panel of a Beyonder mob whose stats are shown (blasphemy_slate/beyonder_mobs/MobStats), drawn on the
 * HUD (right side) by HudLayerHook. The server sends each such mob's text every half second; the panel shows the one
 * you look at, and keeps it STICKY ticks after you look away (else the nearest one within NEAR blocks).
 */
@Mod.EventBusSubscriber(modid = "circle_of_inevitability", value = Dist.CLIENT)
public final class MobStatsLabels {
  private record Label(String[] lines, long until) {}

  private static final Map<Integer, Label> LABELS = new HashMap<>();
  private static final int STICKY = 60;
  private static final double NEAR = 12.0, LOOK_RANGE = 48.0;
  private static int shownId = -1;
  private static long shownUntil;

  /** Updates the text of that entity for 'ticks'; empty text takes it away. */
  public static void show(int targetId, String text, int ticks) {
    ClientLevel level = Minecraft.getInstance().level;
    if (level == null) return;
    if (text.isEmpty()) LABELS.remove(targetId);
    else LABELS.put(targetId, new Label(text.split("\n"), level.getGameTime() + ticks));
  }

  @SubscribeEvent
  public static void tick(TickEvent.ClientTickEvent.Post e) {
    Minecraft mc = Minecraft.getInstance();
    ClientLevel level = mc.level;
    if (level == null || mc.player == null) {
      LABELS.clear();
      shownId = -1;
      return;
    }
    long now = level.getGameTime();
    LABELS.entrySet().removeIf(entry -> entry.getValue().until <= now || level.getEntity(entry.getKey()) == null);
    if (LABELS.isEmpty()) {
      shownId = -1;
      return;
    }
    int looked = lookedAt(mc.player, level);
    if (looked >= 0) {
      shownId = looked;
      shownUntil = now + STICKY;
    } else if (!LABELS.containsKey(shownId) || now > shownUntil) {
      shownId = nearest(mc.player, level);
      shownUntil = now;
    }
  }

  /** The stats mob closest to the crosshair line within LOOK_RANGE (not through its own size), or -1. */
  private static int lookedAt(Player player, ClientLevel level) {
    Vec3 eye = player.getEyePosition();
    Vec3 look = player.getLookAngle();
    int best = -1;
    double bestDistance = Double.MAX_VALUE;
    for (int id : LABELS.keySet()) {
      Entity entity = level.getEntity(id);
      if (entity == null) continue;
      Vec3 to = entity.getBoundingBox().getCenter().subtract(eye);
      double along = to.dot(look);
      if (along <= 0 || along > LOOK_RANGE) continue;
      double off = to.subtract(look.scale(along)).length();
      if (off <= Math.max(entity.getBbWidth(), entity.getBbHeight()) * 0.6 + 0.3 && along < bestDistance) {
        bestDistance = along;
        best = id;
      }
    }
    return best;
  }

  private static int nearest(Player player, ClientLevel level) {
    int best = -1;
    double bestDistance = NEAR * NEAR;
    for (int id : LABELS.keySet()) {
      Entity entity = level.getEntity(id);
      if (entity == null) continue;
      double distance = entity.distanceToSqr(player);
      if (distance <= bestDistance) {
        bestDistance = distance;
        best = id;
      }
    }
    return best;
  }

  // Called every frame by HudLayerHook.
  public static void render(GuiGraphicsExtractor graphics) {
    Label label = LABELS.get(shownId);
    if (label == null) return;
    Font font = Minecraft.getInstance().font;
    int width = 0;
    for (String line : label.lines) width = Math.max(width, font.width(line));
    int lineHeight = font.lineHeight + 2;
    int height = label.lines.length * lineHeight + 6;
    int x = graphics.guiWidth() - width - 10;
    int y = Math.max(4, graphics.guiHeight() / 2 - height / 2 - 20);
    graphics.fill(x - 4, y - 4, x + width + 4, y + height - 4, 0xA0000000);
    for (String line : label.lines) {
      graphics.text(font, line, x, y, 0xFFFFFFFF, true);
      y += lineHeight;
    }
  }
}
