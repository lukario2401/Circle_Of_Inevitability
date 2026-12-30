package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * OnceBitten: nobody falls for the same thing twice in a row. For a Pathway without cooldowns: whatever holds, blinds or fools somebody
 * does nothing to the same one for a while after it has ended. Works on players and mobs:
 *
 *   if (OnceBitten.safeFrom(target, "door/freezing")) return;            // it is still on its guard
 *   OnceBitten.bitten(target, "door/freezing", hold, 120);               // held for 'hold' ticks now, and safe for 6 seconds after that
 *   OnceBitten.ticksLeft(target, "door/freezing")                        // how long still, the hold itself included (0: not at all)
 *   OnceBitten.forget(target)                                            // milk
 *
 * The name says which trick it is: two tricks with two names never know of each other. While a hold is still running the same one does not
 * take either. Not saved.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class OnceBitten {

    private static final Map<UUID, Map<String, Long>> UNTIL = new HashMap<>();

    private OnceBitten() {}

    public static boolean safeFrom(LivingEntity who, String trick) { return ticksLeft(who, trick) > 0; }

    public static int ticksLeft(Entity who, String trick) {
        Map<String, Long> known = UNTIL.get(who.getUUID());
        return known == null ? 0 : (int) Math.max(0, known.getOrDefault(trick, 0L) - now(who));
    }

    /** They fall for it now, for 'ticks', and not again for 'after' ticks once it is over. */
    public static void bitten(LivingEntity who, String trick, int ticks, int after) {
        UNTIL.computeIfAbsent(who.getUUID(), id -> new HashMap<>()).merge(trick, now(who) + ticks + after, Math::max);
    }

    public static void forget(Entity who) { UNTIL.remove(who.getUUID()); }

    private static long now(Entity who) { return who.level().getServer() == null ? 0 : who.level().getServer().getTickCount(); }

    @SubscribeEvent
    public static void onOnceBittenTick(TickEvent.ServerTickEvent.Post event) {
        int now = event.server().getTickCount();
        if (now % 200 != 0) return;
        UNTIL.values().forEach(known -> known.values().removeIf(until -> until <= now));
        UNTIL.values().removeIf(Map::isEmpty);
    }

    @SubscribeEvent
    public static void onOnceBittenStop(net.minecraftforge.event.server.ServerStoppedEvent event) { UNTIL.clear(); }
}
