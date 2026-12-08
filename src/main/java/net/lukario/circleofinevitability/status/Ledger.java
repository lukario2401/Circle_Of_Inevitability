package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Ledger: the harm each creature did lately, for anything that makes old sins come due.
 *
 *   Ledger.harm(entity)          // damage it dealt in the last KEEP_TICKS
 *   Ledger.kills(entity)         // animals and villagers it killed in that time
 *   Ledger.playerKills(entity)   // players it killed in that time
 *   Ledger.forget(entity)
 *
 * Every creature is followed, in memory only.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Ledger {

    public static int KEEP_TICKS = 6000;                     // five minutes

    private record Entry(long time, float harm, int kills, int playerKills) {}

    private static final Map<UUID, Deque<Entry>> SINS = new HashMap<>();

    private Ledger() {}

    public static float harm(LivingEntity entity) {
        float total = 0;
        for (Entry entry : fresh(entity)) total += entry.harm();
        return total;
    }

    public static int kills(LivingEntity entity) {
        int total = 0;
        for (Entry entry : fresh(entity)) total += entry.kills();
        return total;
    }

    public static int playerKills(LivingEntity entity) {
        int total = 0;
        for (Entry entry : fresh(entity)) total += entry.playerKills();
        return total;
    }

    public static void forget(LivingEntity entity) {
        SINS.remove(entity.getUUID());
    }

    /** Writes one down by hand. */
    public static void write(LivingEntity entity, float harm, int kills, int playerKills) {
        SINS.computeIfAbsent(entity.getUUID(), id -> new ArrayDeque<>())
                .addLast(new Entry(entity.level().getGameTime(), harm, kills, playerKills));
    }

    private static Deque<Entry> fresh(LivingEntity entity) {
        Deque<Entry> all = SINS.get(entity.getUUID());
        if (all == null) return new ArrayDeque<>();
        long now = entity.level().getGameTime();
        while (!all.isEmpty() && now - all.peekFirst().time() > KEEP_TICKS) all.removeFirst();
        return all;
    }

    @SubscribeEvent
    public static void onLedgerDamage(LivingDamageEvent event) {
        if (event.getEntity().level().isClientSide() || !(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
        if (attacker == event.getEntity()) return;
        write(attacker, event.getAmount(), 0, 0);
        fresh(attacker);
    }

    @SubscribeEvent
    public static void onLedgerDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide()) return;
        SINS.remove(dead.getUUID());
        if (!(event.getSource().getEntity() instanceof LivingEntity killer) || killer == dead) return;
        if (dead instanceof Player) write(killer, 0, 0, 1);
        else if (dead instanceof Animal || dead instanceof AbstractVillager) write(killer, 0, 1, 0);
    }
}
