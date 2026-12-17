package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;

/**
 * Crawling Dark: in the dark (Tentacles.inDark) tentacles grip the walls for the wielder, so walking into a wall climbs
 * it (sneak to hold still on it), and sneaking under a ceiling clings to it. No fall damage while they hold on. The
 * climbing is done every tick, the same way as the Bestiary's Wall Crawl (BestiaryPowers.tick); the boon's second
 * only marks who may climb, for a little over a second, so taking the boots off stops it at once.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CrawlingDarkBoon implements UniquenessBoon {
    /** Who may crawl, until which game time. Forgotten on logout. */
    private static final Map<UUID, Long> CRAWLERS = PlayerMap.concurrent(PlayerMap.Clear.LOGOUT);
    private static final double CLIMB = 0.22, CLING = 0.1;

    @Override
    public Component describe() {
        return Component.literal("Crawling Dark: in the dark, tentacles let you climb walls (sneak to hold still) and cling to ceilings while sneaking. "
                + "No fall damage while they hold on.");
    }

    @Override
    public void second(Wielder w) {
        CRAWLERS.put(w.player().getUUID(), w.level().getGameTime() + 30);
    }

    @Override
    public void idle(Wielder w) {
        CRAWLERS.remove(w.player().getUUID());
    }

    @SubscribeEvent
    public static void onCrawlingDarkPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (CRAWLERS.isEmpty() || !(event.player() instanceof ServerPlayer player)) return;
        Long until = CRAWLERS.get(player.getUUID());
        if (until == null) return;
        if (until < player.level().getGameTime() || !player.isAlive()) {
            CRAWLERS.remove(player.getUUID());
            return;
        }
        if (player.isSpectator() || player.getAbilities().flying || !Tentacles.inDark(player)) return;
        Vec3 motion = player.getDeltaMovement();
        if (player.horizontalCollision) {
            player.setDeltaMovement(motion.x, player.isShiftKeyDown() ? 0 : CLIMB, motion.z);
        } else if (player.isShiftKeyDown() && !player.onGround() && ceilingAbove(player)) {
            player.setDeltaMovement(motion.x * .6, CLING, motion.z * .6);
        } else {
            return;
        }
        player.fallDistance = 0;
        player.hurtMarked = true;
    }

    /** A solid block right above the head. */
    private static boolean ceilingAbove(ServerPlayer player) {
        BlockPos above = BlockPos.containing(player.getX(), player.getBoundingBox().maxY + .2, player.getZ());
        return !player.level().getBlockState(above).getCollisionShape(player.level(), above).isEmpty();
    }
}
