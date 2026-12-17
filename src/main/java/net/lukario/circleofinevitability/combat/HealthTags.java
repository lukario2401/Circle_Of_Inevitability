package net.lukario.circleofinevitability.combat;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * A health readout above mobs that only one player sees: the mob's name tag, for that player alone, reads its health
 * ("❤ 12 / 20", after its own name if it has one). Nothing changes on the server or for anyone else; when the readout
 * ends the player is sent the mob's real name back. The same trick as EntitySight (owner-only outlines). docs/HELPERS.md.
 *
 *   HealthTags.keepOnly(player, nearbyMobs);   // once a second: these show their health, every other one goes back
 *   HealthTags.clear(player);                  // the power ended: every tag goes back
 *
 * Call it again to refresh the numbers (once a second is enough). A tag is lost by itself when the mob leaves and comes
 * back into the player's view (the server sends its real data then); the next call puts it back.
 */
public final class HealthTags {
    /** The vanilla entity data ids of the custom name and of "always show the name" (guessed stable, as EntitySight's 0). */
    static final int CUSTOM_NAME_ID = 2, CUSTOM_NAME_VISIBLE_ID = 3;

    /** The mobs each viewer sees a readout on, by entity id. Changing worlds or leaving drops it (the client forgets them too). */
    private static final PlayerMap<Map<Integer, LivingEntity>> SHOWN =
            PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DIMENSION);

    private HealthTags() {}

    /** The readout 'mob' shows: its name (if it has one), then its health and maximum, rounded up. */
    public static Component text(LivingEntity mob) {
        MutableComponent text = Component.empty();
        if (mob.getCustomName() != null) text.append(mob.getCustomName().copy()).append(" ");
        text.append(Component.literal(String.format(java.util.Locale.ROOT, "❤ %d / %d",
                (int) Math.ceil(Math.max(0, mob.getHealth())), (int) Math.ceil(mob.getMaxHealth()))).withStyle(ChatFormatting.RED));
        return text;
    }

    /** 'viewer' sees the health of 'mob' above it (sent again each call, so the number is fresh). */
    public static void show(ServerPlayer viewer, LivingEntity mob) {
        if (mob == viewer || mob.isRemoved()) return;
        SHOWN.computeIfAbsent(viewer.getUUID(), id -> new HashMap<>()).put(mob.getId(), mob);
        send(viewer, mob, Optional.of(text(mob)), true);
    }

    /** 'viewer' sees the real name of 'mob' again. */
    public static void hide(ServerPlayer viewer, LivingEntity mob) {
        Map<Integer, LivingEntity> shown = SHOWN.get(viewer.getUUID());
        if (shown == null || shown.remove(mob.getId()) == null) return;
        restore(viewer, mob);
        if (shown.isEmpty()) SHOWN.remove(viewer.getUUID());
    }

    /** 'viewer' sees the health of exactly these mobs: each shown (refreshed), every other one put back. */
    public static void keepOnly(ServerPlayer viewer, Collection<? extends LivingEntity> mobs) {
        Set<Integer> keep = new HashSet<>();
        for (LivingEntity mob : mobs) if (mob != viewer && !mob.isRemoved()) keep.add(mob.getId());
        Map<Integer, LivingEntity> shown = SHOWN.get(viewer.getUUID());
        if (shown != null)
            for (var entry : List.copyOf(shown.entrySet()))
                if (!keep.contains(entry.getKey())) {
                    shown.remove(entry.getKey());
                    restore(viewer, entry.getValue());
                }
        for (LivingEntity mob : mobs) show(viewer, mob);
        Map<Integer, LivingEntity> after = SHOWN.get(viewer.getUUID());
        if (after != null && after.isEmpty()) SHOWN.remove(viewer.getUUID());
    }

    /** Every readout 'viewer' sees goes back to the real name. */
    public static void clear(ServerPlayer viewer) {
        Map<Integer, LivingEntity> shown = SHOWN.remove(viewer.getUUID());
        if (shown != null) for (LivingEntity mob : shown.values()) restore(viewer, mob);
    }

    /** The ids of the mobs 'viewer' sees a readout on now. */
    public static Set<Integer> shownTo(ServerPlayer viewer) {
        Map<Integer, LivingEntity> shown = SHOWN.get(viewer.getUUID());
        return shown == null ? Set.of() : Set.copyOf(shown.keySet());
    }

    private static void restore(ServerPlayer viewer, LivingEntity mob) {
        if (mob.isRemoved() || mob.level() != viewer.level()) return;        // the client has forgotten it already
        send(viewer, mob, Optional.ofNullable(mob.getCustomName()), mob.isCustomNameVisible());
    }

    private static void send(ServerPlayer viewer, LivingEntity mob, Optional<Component> name, boolean visible) {
        viewer.connection.send(new ClientboundSetEntityDataPacket(mob.getId(), List.of(
                new SynchedEntityData.DataValue<>(CUSTOM_NAME_ID, EntityDataSerializers.OPTIONAL_COMPONENT, name),
                new SynchedEntityData.DataValue<>(CUSTOM_NAME_VISIBLE_ID, EntityDataSerializers.BOOLEAN, visible))));
    }
}
