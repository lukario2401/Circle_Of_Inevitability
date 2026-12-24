package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.network.CProjectionPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Disbelief: a creature doubts that it exists. It is seen through, hits weaker, and its health drains away without a blow; whoever of its own side
 * stands by and believes in it slows that down; and when little is left of it, it was never there. For idealists, forgotten gods, an
 * illusion that finds out, a name struck from the book. For players and mobs, from any class:
 *
 *   Disbelief.of(target, player)                     // who, and whose doing it is
 *           .lasts(200)                              // ticks (default 200)
 *           .weaker(0.6f)                            // it does 60% less meanwhile (default 0.5)
 *           .drain(0.03f)                            // this share of its max health every second (default 0.03)
 *           .vanishes(0.15f)                         // under this share of its health it is gone (default 0.15; 0: never)
 *           .believers(8, 0.5f)                      // each friend of it within 8 blocks halves the drain (this is the default)
 *           .onBeat(believers -> ...)                // every second, with those who believe in it now
 *           .onVanish(() -> MyFx.rubbedOut(...))     // right before it is gone
 *           .onEnd(() -> ...)                        // once, however it ended
 *           .start();                                // false: dead, or it doubts already
 *
 *   Disbelief.isDoubting(entity)    Disbelief.ticksLeft(entity)    Disbelief.end(entity)    Disbelief.believersIn(entity, 8)
 *
 * Who believes in it: whoever is on its side (Spells.isFriend; for a monster that is every monster that does not fight it), is awake, can think (status/BodyKind:
 * no construct) and is not in doubt itself. Company saves it. A cleanse or milk (Cleansing) ends it as well.
 *
 * The drain is no blow: no armour and no knockback, it wakes nobody, and it never kills by itself. What is hidden or out of reach (Concealment, Invulnerable) does
 * not lose any. It is seen through (as a combat/Projection is), so its armour still shows. Choose the numbers for bosses yourself:
 * 'vanishes' is a death like any other, with drops. Not saved.
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Disbelief {
    private static final int BEAT = 20, SEE_THROUGH = 30;
    private static final String WEAK = "disbelief";

    private static final Map<UUID, Disbelief> DOUBTS = new HashMap<>();

    private final LivingEntity target, source;
    private int lasts = 200;
    private float weaker = 0.5f, drain = 0.03f, vanishes = 0.15f, belief = 0.5f;
    private double near = 8;
    private @Nullable Consumer<List<LivingEntity>> onBeat;
    private @Nullable Runnable onVanish, onEnd;
    private long began;

    static {
        Cleansing.addListener(Disbelief::end);
    }

    private Disbelief(LivingEntity target, LivingEntity source) {
        this.target = target;
        this.source = source;
    }

    // =========================
    // Beginning
    // =========================

    public static Disbelief of(LivingEntity target, LivingEntity source) { return new Disbelief(target, source); }

    public Disbelief lasts(int ticks) { this.lasts = Math.max(1, ticks); return this; }
    /** All it does is this much weaker, 0 to 1 (status/Enfeebled). */
    public Disbelief weaker(float cut) { this.weaker = Math.clamp(cut, 0f, 1f); return this; }
    public Disbelief drain(float shareASecond) { this.drain = Math.max(0, shareASecond); return this; }
    public Disbelief vanishes(float under) { this.vanishes = Math.clamp(under, 0f, 1f); return this; }
    /** How near a friend must be, and what each leaves of the drain (0.5: half of it, two of them a quarter). */
    public Disbelief believers(double blocks, float leaves) { this.near = Math.max(0, blocks); this.belief = Math.clamp(leaves, 0f, 1f); return this; }
    public Disbelief onBeat(Consumer<List<LivingEntity>> action) { this.onBeat = action; return this; }
    public Disbelief onVanish(Runnable action) { this.onVanish = action; return this; }
    public Disbelief onEnd(Runnable action) { this.onEnd = action; return this; }

    public boolean start() {
        if (!(target.level() instanceof ServerLevel sl) || !target.isAlive() || isDoubting(target)) return false;
        began = sl.getGameTime();
        DOUBTS.put(target.getUUID(), this);
        fade();
        return true;
    }

    // =========================
    // Asking
    // =========================

    public static boolean isDoubting(Entity entity) { return DOUBTS.containsKey(entity.getUUID()); }

    public static int ticksLeft(Entity entity) {
        Disbelief doubt = DOUBTS.get(entity.getUUID());
        return doubt == null ? 0 : (int) Math.max(0, doubt.began + doubt.lasts - entity.level().getGameTime());
    }

    /** It is sure of itself again. */
    public static void end(LivingEntity entity) {
        Disbelief doubt = DOUBTS.remove(entity.getUUID());
        if (doubt == null) return;
        Enfeebled.remove(entity, WEAK);
        if (!entity.isRemoved()) PacketHandler.sendToTrackingAndSelf(new CProjectionPacket(entity.getId(), 0), entity);
        if (doubt.onEnd != null) doubt.onEnd.run();
    }

    /** Whoever near it would swear that it is there. */
    public static List<LivingEntity> believersIn(LivingEntity one, double blocks) {
        if (!(one.level() instanceof ServerLevel sl) || blocks <= 0) return List.of();
        return Spells.livingAround(one, sl, one.getBoundingBox().getCenter(), blocks).stream().filter(other -> Spells.isFriend(one, other)
                && !isDoubting(other) && !Slumber.isAsleep(other) && !other.isSleeping() && BodyKind.of(other) != BodyKind.CONSTRUCT).toList();
    }

    // =========================
    // Every second
    // =========================

    private void fade() {
        Enfeebled.apply(target, WEAK, weaker, SEE_THROUGH);
        PacketHandler.sendToTrackingAndSelf(new CProjectionPacket(target.getId(), SEE_THROUGH), target);
    }

    private void beat() {
        List<LivingEntity> believers = believersIn(target, near);
        fade();
        if (onBeat != null) onBeat.accept(believers);
        if (Concealment.isHidden(target) || Invulnerable.isGranted(target)) return;
        float left = target.getHealth() - target.getMaxHealth() * drain * (float) Math.pow(belief, believers.size());
        if (vanishes > 0 && left <= target.getMaxHealth() * vanishes) vanish();
        else if (left < target.getHealth()) target.setHealth(Math.max(1, left));
    }

    private void vanish() {
        if (onVanish != null) onVanish.run();
        end(target);
        Spells.execute(source, target);
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onDisbeliefServerTick(TickEvent.ServerTickEvent.Post event) {
        for (Disbelief doubt : List.copyOf(DOUBTS.values())) {
            LivingEntity target = doubt.target;
            try {
                long gone = target.level().getGameTime() - doubt.began;
                if (!target.isAlive() || target.isRemoved() || gone > doubt.lasts) end(target);
                else if (gone > 0 && gone % BEAT == 0) doubt.beat();
            } catch (Exception e) {
                CircleOfInevitability.LOGGER.error("A disbelief failed", e);
                DOUBTS.remove(target.getUUID(), doubt);
            }
        }
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onDisbeliefDeath(LivingDeathEvent event) {
        if (!event.getEntity().level().isClientSide()) end(event.getEntity());
    }

    @SubscribeEvent
    public static void onDisbeliefLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        end(event.getEntity());
    }

    @SubscribeEvent
    public static void onDisbeliefServerStops(ServerStoppingEvent event) {
        DOUBTS.clear();
    }
}
