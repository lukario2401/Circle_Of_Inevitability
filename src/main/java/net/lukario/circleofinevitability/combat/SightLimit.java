package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.status.Concealment;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A player sees no further than so many blocks for a while: past that the world is lost in a colour, sky and all. With
 * outlines, whoever lives further off and would have been seen shows through it as an outline and nothing more. For a price paid in
 * sight, eyes taken, a night of one's own, a smoke nobody else sees.
 *
 *   SightLimit.set(player, "my_blindness", 3, 0x000000, 80);            // nothing past 3 blocks, black, for 4 s
 *   SightLimit.set(player, "my_blindness", 16, 0x0A0C14, 40, 48);       // past 16 only outlines, up to 48. Again each second to keep it
 *   SightLimit.lift(player, "my_blindness");                            // before its time
 *   SightLimit.isOn(player, "my_blindness")   SightLimit.of(player)     // how far they see now (Double.MAX_VALUE: no limit)
 *
 * Each has a name, so two of them never undo each other: the nearest is the one that holds, its outlines or none with it, and when it ends the
 * next one shows again. It is no potion effect: milk does not wash it off, and whoever nothing blinds (a Pathway's passive) is not
 * spared it. For blindness that can be cured, use status/Blind.
 *
 * An outline gives nothing away that open eyes would not have seen: not the invisible, not the concealed, not who stands behind a
 * wall. The fog is combat/FogVeil's under the same name: it rolls in and lifts softly, and is not seen under water. Only the viewer
 * sees any of it, and mobs and aiming know nothing of it. Not saved.
 *
 * Made for The Fate Spindle (Eyeless, Blind Musician). The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SightLimit {

    /** The world is clear up to this share of the limit, and gone at all of it. */
    private static final float CLEAR = .6f;
    /** From this share of the limit on, the living are outlined. */
    private static final double OUTLINED_FROM = .85;
    /** Ticks between two looks for them, and how long each look shows. */
    private static final int LOOKS_EVERY = 10, SHOWN = 15;

    /** until: game time. outlines: how far off the living still show (0: not at all). */
    private record Limit(double blocks, long until, double outlines) {}

    private static final PlayerMap<Map<String, Limit>> LIMITS = PlayerMap.untilLogout();

    private SightLimit() {}

    // =========================
    // API
    // =========================

    /** Nothing past 'blocks' for 'ticks', lost in 'rgb' (0xRRGGBB). Set again under this name it lasts from now, at the new distance. */
    public static void set(ServerPlayer viewer, String name, double blocks, int rgb, int ticks) {
        set(viewer, name, blocks, rgb, ticks, 0);
    }

    /** The same, and past 'blocks' the living still show as outlines, up to 'outlinesTo' blocks away. */
    public static void set(ServerPlayer viewer, String name, double blocks, int rgb, int ticks, double outlinesTo) {
        if (ticks <= 0) {
            lift(viewer, name);
            return;
        }
        LIMITS.computeIfAbsent(viewer.getUUID(), id -> new HashMap<>()).put(name, new Limit(blocks, viewer.level().getGameTime() + ticks, outlinesTo));
        FogVeil.show(viewer, name, rgb, (float) blocks * CLEAR, (float) blocks, ticks);
    }

    /** It ends now. Does nothing if there is none of this name. */
    public static void lift(ServerPlayer viewer, String name) {
        Map<String, Limit> all = LIMITS.get(viewer);
        if (all != null && all.remove(name) != null) FogVeil.lift(viewer, name);
    }

    /** True while the one of this name stands, whether or not a nearer one holds. */
    public static boolean isOn(Player viewer, String name) {
        Map<String, Limit> all = LIMITS.get(viewer);
        Limit limit = all == null ? null : all.get(name);
        return limit != null && limit.until > viewer.level().getGameTime();
    }

    /** How far they see now, in blocks: the nearest limit's distance, or Double.MAX_VALUE with none. */
    public static double of(Player viewer) {
        Limit nearest = nearest(viewer);
        return nearest == null ? Double.MAX_VALUE : nearest.blocks;
    }

    /** Whoever shows them as an outline and nothing more, now. Empty without a limit, or with one that has no outlines. */
    public static List<LivingEntity> outlined(ServerPlayer viewer) {
        Limit limit = nearest(viewer);
        if (limit == null || limit.outlines <= limit.blocks || !(viewer.level() instanceof ServerLevel sl)) return List.of();
        double from = limit.blocks * OUTLINED_FROM;
        List<LivingEntity> living = Spells.livingAround(viewer, sl, viewer.position(), limit.outlines);
        living.removeIf(one -> one.distanceToSqr(viewer) < from * from || one.isInvisible() || Concealment.isHidden(one) || !viewer.hasLineOfSight(one));
        return living;
    }

    // =========================
    // Internals
    // =========================

    private static @Nullable Limit nearest(Player viewer) {
        Map<String, Limit> all = LIMITS.get(viewer);
        if (all == null) return null;
        long now = viewer.level().getGameTime();
        Limit nearest = null;
        for (Limit one : all.values()) if (one.until > now && (nearest == null || one.blocks < nearest.blocks)) nearest = one;
        return nearest;
    }

    @SubscribeEvent
    public static void onSightLimitTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer viewer) || viewer.tickCount % LOOKS_EVERY != 0 || !LIMITS.has(viewer)) return;
        if (nearest(viewer) == null) LIMITS.remove(viewer);                                  // every one of them has run out
        else for (LivingEntity one : outlined(viewer)) EntitySight.show(viewer, one, SHOWN);
    }
}
