package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/**
 * One part of the Chaos Primogenitor Pathway (a key, a system, the passives) and the moments it cares about. ChaosPrimogenitor calls every
 * part it lists in PARTS, in that order, on the server only; every method is optional. A mob's or victim's events come
 * here too: check who it is about first, and cheaply.
 */
interface PrimogenitorPart {
    /** Once, as the mod starts: rules and listeners of the shared helpers. */
    default void setUp() {}
    /** Every tick, for each player of this Pathway. */
    default void tick(ServerPlayer player, ServerLevel sl) {}
    /** Every second, for each player of this Pathway. */
    default void second(ServerPlayer player, ServerLevel sl) {}
    /** Every tick, once for the server ('time' = game time of the overworld). */
    default void serverTick(long time) {}
    /** A blow is about to land on anyone. True: it does not. */
    default boolean attacked(LivingAttackEvent event) { return false; }
    /** A blow lands on anyone, before armour. */
    default void hurt(LivingHurtEvent event) {}
    /** What it comes to after armour. */
    default void damaged(LivingDamageEvent event) {}
    /** Anyone is healed. True: they are not. */
    default boolean healed(LivingHealEvent event) { return false; }
    /** Anyone is about to die. True: they do not. */
    default boolean dying(LivingDeathEvent event) { return false; }
    /** Anyone has died, and nothing stopped it. */
    default void died(LivingDeathEvent event) {}
    /** Joined, respawned, or left the Pathway: nothing timed is left over. */
    default void clearState(Player player) {}
    /** Leaves the game: what they left on others comes off. */
    default void leaves(ServerPlayer player) {}
    /** The server stops. */
    default void stops() {}
}
