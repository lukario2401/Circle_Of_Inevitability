package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The small River of Fate round the bearer, as a look: it wells up at their heel, winds round them once and runs off over the ground to where they look
 * (client/fate_spindle/River*). Server side.
 *
 *   SpindleRiver.begin(player, 24)           // it follows them until end
 *   SpindleRiver.flow(player, direction)     // cheap, every tick if you like: only a flow that is NOT where they look is sent
 *   SpindleRiver.takes(player, foe)          // a thread is pulled out of a foe and goes down the river into the bearer's hand
 *   SpindleRiver.heals(player, friend)       // the water climbs round a friend and goes into them
 *   SpindleRiver.end(player)                 // it runs dry, from its far end
 */
final class SpindleRiver {

    private SpindleRiver() {}

    static void begin(Player player, double radius) { SpindleAround.river(player, radius); }

    static void flow(Player player, Vec3 direction) { SpindleAround.flow(player, direction); }

    static void takes(Player player, LivingEntity foe) { SpindleAround.riverDoes(player, foe, false); }

    static void heals(Player player, LivingEntity friend) { SpindleAround.riverDoes(player, friend, true); }

    static void end(Player player) { SpindleAround.riverEnds(player); }
}
