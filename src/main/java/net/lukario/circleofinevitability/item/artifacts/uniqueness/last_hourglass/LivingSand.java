package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** The hourglass's disease. STUB from part 1: part 2 replaces this file. */
public final class LivingSand {
    @FunctionalInterface
    public interface InfectedListener {
        void infected(ServerPlayer player, LivingEntity victim);
    }

    @FunctionalInterface
    public interface SickDeathListener {
        void died(ServerPlayer player, LivingEntity victim, DamageSource source);
    }

    static final List<InfectedListener> INFECTED = new CopyOnWriteArrayList<>();
    static final List<SickDeathListener> SICK_DEATH = new CopyOnWriteArrayList<>();

    private LivingSand() {}

    /** The victim catches this player's disease. False if it did not (already sick, immune, a friend, no hourglass). */
    public static boolean infect(ServerPlayer player, LivingEntity victim) { return false; }

    /** Sick with this player's disease now. */
    public static boolean isSick(@Nullable ServerPlayer player, @Nullable LivingEntity e) { return false; }

    /** Everyone sick with it within 'radius' of the player, nearest first. */
    public static List<LivingEntity> sick(ServerPlayer player, double radius) { return List.of(); }

    /** Jumps its case to Crisis. False if it is not sick or is there already. */
    public static boolean toCrisis(ServerPlayer player, LivingEntity e) { return false; }

    /** Told of each new infection. Add it once, in HourglassWiring. */
    public static void onInfected(InfectedListener listener) { INFECTED.add(listener); }

    /** Told when someone dies sick with it, of anything. Add it once, in HourglassWiring. */
    public static void onSickDeath(SickDeathListener listener) { SICK_DEATH.add(listener); }
}
