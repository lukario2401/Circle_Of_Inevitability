package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.HealthTags;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Spirit Vision (Sequence 9): the wearer sees the spirit body. Invisible mobs nearby show as faint outlines (only the
 * wearer sees them: EntitySight, an outline with no body is vanilla's look for something invisible that glows), and
 * every mob near enough carries its health above it for the wearer alone (HealthTags). Refreshed once a second; both
 * go away within a second of the mask coming off.
 */
public final class FoolSpiritVision extends FoolPassive {
    public static final int SEQUENCE = 9;
    /** Blocks within which invisible mobs show as outlines. */
    public static final double OUTLINE_RADIUS = 32;
    /** How long one look's outline lasts (refreshed every second while it is in range). */
    public static final int OUTLINE_TICKS = 30;
    /** Blocks within which mobs show their health. */
    public static final double HEALTH_RADIUS = 20;
    /** At most this many health readouts at once, nearest first (keeps the packets few in a crowd). */
    public static final int MAX_HEALTH_TAGS = 32;

    /** The mobs outlined for each wearer at the last look (for the tests and for the idle clean-up). */
    private static final PlayerMap<Set<UUID>> OUTLINED =
            PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DIMENSION);

    FoolSpiritVision() {
        super(SEQUENCE);
    }

    @Override
    public Component describe() {
        return Component.literal("Spirit Vision: invisible mobs within " + (int) OUTLINE_RADIUS
                + " blocks show as faint outlines, and you see the health of every mob within " + (int) HEALTH_RADIUS + ".");
    }

    @Override
    public void second(Wielder w) {
        ServerPlayer player = w.player();
        EntitySight.tick(player);                                                    // outlines out of range run out
        Set<UUID> outlined = new HashSet<>();
        for (Mob mob : mobsAround(player, OUTLINE_RADIUS))
            if (mob.isInvisible()) {
                EntitySight.show(player, mob, OUTLINE_TICKS);
                outlined.add(mob.getUUID());
            }
        if (outlined.isEmpty()) OUTLINED.remove(player.getUUID());
        else OUTLINED.put(player.getUUID(), outlined);

        List<Mob> near = mobsAround(player, HEALTH_RADIUS);
        HealthTags.keepOnly(player, near.size() > MAX_HEALTH_TAGS ? near.subList(0, MAX_HEALTH_TAGS) : near);
    }

    @Override
    public void idle(Wielder w) {
        ServerPlayer player = w.player();
        OUTLINED.remove(player.getUUID());
        EntitySight.tick(player);                                                    // the last outlines run out (cheap when none)
        if (!HealthTags.shownTo(player).isEmpty()) HealthTags.clear(player);
    }

    /** The mobs a wearer outlined at their last look (by UUID). */
    public static Set<UUID> outlined(ServerPlayer player) {
        Set<UUID> outlined = OUTLINED.get(player.getUUID());
        return outlined == null ? Set.of() : Set.copyOf(outlined);
    }

    /** Living mobs within 'radius' of the player, nearest first. */
    static List<Mob> mobsAround(ServerPlayer player, double radius) {
        List<Mob> found = new ArrayList<>(player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(radius),
                mob -> mob.isAlive() && mob.distanceToSqr(player) <= radius * radius));
        found.sort(Comparator.comparingDouble(mob -> mob.distanceToSqr(player)));
        return found;
    }
}
