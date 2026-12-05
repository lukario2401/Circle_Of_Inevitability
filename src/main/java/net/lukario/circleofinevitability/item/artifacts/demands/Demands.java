package net.lukario.circleofinevitability.item.artifacts.demands;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * Tasks and backlash: give a player a Demand, and hear back whether they kept it. Nothing here knows who gives the
 * demand or what failing costs: the giver (DemandsDrawback for a uniqueness, or anything else) passes what happens
 * as 'result'. One demand at a time per player; giving another replaces it (the old one counts as neither).
 *
 *   Demands.give(player, Demand.order(Demand.Kind.JUMP, 3, 8, "Jump three times."), (p, kept) -> {
 *       if (!kept) p.hurt(...);                                            // the backlash
 *   });
 *
 * While it runs, the action bar shows the demand, the progress and the seconds left. Empty-handed clicks at the air
 * reach the server through SDemandClickPacket (the client sees them only).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Demands {
    /** Ticks without moving that count as standing still (and that a ban on standing still allows). */
    public static final int STILL_GRACE = 30;

    private static final Map<UUID, Running> RUNNING = new HashMap<>();

    private static final class Running {
        final Demand demand;
        final BiConsumer<ServerPlayer, Boolean> result;
        int ticksLeft, done, stillTicks;
        Vec3 last;
        boolean sneaking;

        Running(Demand demand, BiConsumer<ServerPlayer, Boolean> result, ServerPlayer player) {
            this.demand = demand;
            this.result = result;
            this.ticksLeft = demand.seconds() * 20;
            this.last = player.position();
            this.sneaking = player.isShiftKeyDown();
        }
    }

    private Demands() {}

    /** Gives 'player' this demand; 'result' hears (player, kept) once, when it is kept, broken or runs out. */
    public static void give(ServerPlayer player, Demand demand, BiConsumer<ServerPlayer, Boolean> result) {
        RUNNING.put(player.getUUID(), new Running(demand, result, player));
        player.sendSystemMessage(Component.literal(demand.text()).withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
        show(player, RUNNING.get(player.getUUID()));
    }

    /** True while this player has a demand running. */
    public static boolean busy(Player player) {
        return RUNNING.containsKey(player.getUUID());
    }

    /** Drops the running demand without a result (it was put away, they died...). */
    public static void cancel(Player player) {
        if (RUNNING.remove(player.getUUID()) != null && player instanceof ServerPlayer sp)
            sp.sendOverlayMessage(Component.empty());
    }

    /** The player did 'kind' once (also called by SDemandClickPacket). */
    public static void did(Player player, Demand.Kind kind) {
        if (!(player instanceof ServerPlayer sp)) return;
        Running running = RUNNING.get(player.getUUID());
        if (running == null || running.demand.kind() != kind || kind == Demand.Kind.STILL) return;
        if (running.demand.ban()) {
            finish(sp, running, false);
            return;
        }
        running.done++;
        if (running.done >= running.demand.count()) finish(sp, running, true);
        else show(sp, running);
    }

    private static void finish(ServerPlayer player, Running running, boolean kept) {
        if (RUNNING.get(player.getUUID()) != running) return;
        RUNNING.remove(player.getUUID());
        player.sendOverlayMessage(Component.literal(kept ? "Kept." : "Broken.")
                .withStyle(kept ? ChatFormatting.GRAY : ChatFormatting.DARK_RED));
        try {
            running.result.accept(player, kept);
        } catch (RuntimeException e) {
            CircleOfInevitability.LOGGER.error("A demand's result failed", e);
        }
    }

    private static void show(ServerPlayer player, Running running) {
        Demand demand = running.demand;
        int seconds = (running.ticksLeft + 19) / 20;
        String progress = demand.ban() ? "" : demand.kind() == Demand.Kind.STILL
                ? " " + running.stillTicks / 20 + "/" + demand.count() + " s"
                : " " + running.done + "/" + demand.count();
        player.sendOverlayMessage(Component.literal(demand.text() + progress + "  ").withStyle(ChatFormatting.LIGHT_PURPLE)
                .append(Component.literal(seconds + " s").withStyle(seconds <= 3 ? ChatFormatting.RED : ChatFormatting.GRAY)));
    }

    // ---------- listening

    @SubscribeEvent
    public static void onDemandTick(TickEvent.PlayerTickEvent.Post event) {
        if (RUNNING.isEmpty() || !(event.player() instanceof ServerPlayer player)) return;
        Running running = RUNNING.get(player.getUUID());
        if (running == null) return;
        if (!player.isAlive()) {
            RUNNING.remove(player.getUUID());
            return;
        }
        Demand demand = running.demand;
        boolean sneaking = player.isShiftKeyDown();
        if (sneaking && !running.sneaking) did(player, Demand.Kind.CROUCH);
        running.sneaking = sneaking;
        if (RUNNING.get(player.getUUID()) != running) return;
        Vec3 now = player.position();
        boolean still = now.distanceToSqr(running.last) < 1.0E-4;
        running.last = now;
        running.stillTicks = still ? running.stillTicks + 1 : 0;
        if (demand.kind() == Demand.Kind.STILL) {
            if (demand.ban() && running.stillTicks > STILL_GRACE) {
                finish(player, running, false);
                return;
            }
            if (!demand.ban() && running.stillTicks >= demand.count() * 20) {
                finish(player, running, true);
                return;
            }
        }
        if (--running.ticksLeft <= 0) {
            finish(player, running, demand.ban());
            return;
        }
        if (running.ticksLeft % 10 == 0) show(player, running);
    }

    @SubscribeEvent
    public static void onDemandJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) did(player, Demand.Kind.JUMP);
    }

    @SubscribeEvent
    public static void onDemandAttack(AttackEntityEvent event) {
        did(event.getEntity(), Demand.Kind.ATTACK);
    }

    @SubscribeEvent
    public static void onDemandHitBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START) did(event.getEntity(), Demand.Kind.ATTACK);
    }

    @SubscribeEvent
    public static void onDemandUseItem(PlayerInteractEvent.RightClickItem event) {
        did(event.getEntity(), Demand.Kind.USE);
    }

    @SubscribeEvent
    public static void onDemandUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND) did(event.getEntity(), Demand.Kind.USE);
    }

    @SubscribeEvent
    public static void onDemandUseEntity(PlayerInteractEvent.EntityInteractSpecific event) {
        if (event.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND) did(event.getEntity(), Demand.Kind.USE);
    }

    @SubscribeEvent
    public static void onDemandLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        RUNNING.remove(event.getEntity().getUUID());
    }
}
