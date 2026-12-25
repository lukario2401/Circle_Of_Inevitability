package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Everything The Last Hourglass looks and sounds like in the world (part 9): one method for each moment, called on the
 * server by the part whose moment it is. All of it is looks: nothing here hurts, moves or changes anyone, and a call
 * with null or on the client does nothing.
 *
 * THE NAMES AND PARAMETERS ARE FIXED; the bodies are being filled in.
 */
public final class HourglassFx {

    private HourglassFx() {}

    // =========================
    // The glass itself (parts 1 and 3)
    // =========================

    /** The glass cracks open: call once, the moment it is unsealed. */
    public static void unsealed(Player player) {}

    /** The holder starts sealing it again; the pieces drift back together over 'ticks'. */
    public static void sealingBegins(Player player, int ticks) {}

    /** Sealing was broken off by a fight. */
    public static void sealingBroken(Player player) {}

    /** The glass is whole again. */
    public static void sealed(Player player) {}

    /** A new Hour begins (Hours.Hour.ordinal(): 0 Morning, 1 Noon, 2 Dusk, 3 Midnight): toll, sky, a wave of sand. */
    public static void hourTurns(Player player, int hour) {}

    /** The fight is over, the count begins anew: the sky clears. */
    public static void hoursEnd(Player player) {}

    // =========================
    // The disease (parts 2 and 7)
    // =========================

    /** Living Sand takes hold of someone new. */
    public static void infected(Player player, LivingEntity victim) {}

    /** Changing Sand: the wind carries the disease from one to the other. */
    public static void windCarries(LivingEntity from, LivingEntity to) {}

    /** Changing Sand grows a new symptom (a new Hour). */
    public static void sandChanges(Player player, LivingEntity victim) {}

    /** Outbreak: all of them jump to Crisis. */
    public static void outbreak(Player player, List<? extends LivingEntity> sick) {}

    /** Collapse: the leader fell and the pack turns on itself. */
    public static void collapse(Player player, Vec3 leaderFell, List<? extends LivingEntity> pack) {}

    /** Hollow Leader: it is hollowed out and fights for you for 'ticks'. */
    public static void hollowed(Player player, LivingEntity leader, int ticks) {}

    /** ... and it comes back to itself. */
    public static void hollowEnds(LivingEntity leader) {}

    /** A Sand Husk gets up out of the ash. Call once it is in the world; it is dressed in sand from then on. */
    public static void huskRises(Player player, LivingEntity husk) {}

    /** A Sand Husk falls to ash (call just before it is removed). */
    public static void huskCrumbles(LivingEntity husk) {}

    // =========================
    // Long fights and time (part 3)
    // =========================

    /** Long Fight, 20 s. */
    public static void longFightSlows(Player player, LivingEntity foe) {}

    /** Long Fight, 40 s: its gear rusts. */
    public static void longFightRusts(Player player, LivingEntity foe) {}

    /** Long Fight, 60 s: Old Age starts, for 'ticks'. */
    public static void longFightOldAge(Player player, LivingEntity foe, int ticks) {}

    /** No Outcome: an ability aimed at you comes to nothing. 'from' (its caster or its projectile) may be null. */
    public static void noOutcome(Player player, Entity from) {}

    /** River's Pace: time jumps and the foe stumbles. */
    public static void riverJumps(Player player, LivingEntity foe) {}

    /** River's Pace: a shot slows in the air. Once per shot. */
    public static void shotSinks(Entity shot) {}

    /** Obsolete: what the foe used for the third time stops working. */
    public static void obsolete(Player player, LivingEntity foe) {}

    /** ... and it is tried again, in vain. */
    public static void obsoleteHit(Player player, Entity foe) {}

    // =========================
    // Entropy, One Way, Ash Desert (part 4)
    // =========================

    /** A foe's blow or ability costs it Rot. Often: tiny. */
    public static void entropy(LivingEntity foe) {}

    /** One Way: a heal, a cleanse or a return from death is refused. */
    public static void oneWay(LivingEntity foe) {}

    /** Ash Desert: ground here just turned to ash. Many times a second: tiny. */
    public static void ashSpreads(ServerLevel sl, Vec3 at) {}

    /** Fire goes out in the ash. */
    public static void ashFireDies(ServerLevel sl, Vec3 at) {}

    /** A conjured wall or a summon crumbles in it. */
    public static void ashCrumbles(ServerLevel sl, Vec3 at) {}

    // =========================
    // Filed hits and balance (part 5)
    // =========================

    /** Pending Approval: a big hit is filed and comes due in 'ticks'. */
    public static void filed(Player player, int ticks) {}

    /** ... it lands after all. */
    public static void filedLands(Player player) {}

    /** ... it never comes: you had moved on. */
    public static void filedDropped(Player player) {}

    /** Passed Down: half of it lands on someone else. */
    public static void passedDown(Player player, LivingEntity to) {}

    /** Equilibrium evens health out (great: good effects too). */
    public static void equilibrium(Player player, List<? extends LivingEntity> foes, boolean great) {}

    // =========================
    // Saves (part 6)
    // =========================

    /** One Virus: you fell at 'from' and stand up out of 'host' (call before the host is removed). */
    public static void oneVirus(Player player, Vec3 from, LivingEntity host) {}

    /** A Sand Self takes shape. Call once it is in the world; it is dressed in sand from then on. */
    public static void selfRises(Player player, LivingEntity self) {}

    /** A Sand Self dies in your place. */
    public static void selfTakesBlow(Player player, LivingEntity self) {}

    /** A Sand Self falls to sand without having saved anyone. */
    public static void selfCrumbles(LivingEntity self) {}

    /** Lost for good: a heart of max health is gone until you sleep. */
    public static void heartLost(Player player) {}

    // =========================
    // The end (part 8)
    // =========================

    /** Small or Great Ragnarok begins: horn, sky, falling ash for 'ticks'. */
    public static void ragnarokBegins(Player player, double radius, int ticks, boolean great) {}

    /** The Great Ragnarok's horn: 0 beginning, 1 middle, 2 end. ragnarokBegins blows the first and ragnarokEnds the last by themselves. */
    public static void ragnarokHorn(Player player, int which) {}

    /** It ends as it should: the reckoning. */
    public static void ragnarokEnds(Player player, double radius, boolean great) {}

    /** ... and this one falls to it (a boss only loses health). */
    public static void ragnarokTakes(LivingEntity victim, boolean boss) {}

    /** It ended for nothing. */
    public static void ragnarokStops(Player player, double radius) {}

    /** Certain Death is ready: your next blow can't miss. Only the holder sees it. */
    public static void certainDeathReady(Player player) {}

    /** ... it lands and Dying starts. */
    public static void certainDeath(Player player, LivingEntity target) {}

    // =========================
    // Prices (part 10)
    // =========================

    /** A fight begins and your blows are still weak. Only the holder. */
    public static void slowStart(Player player) {}

    /** ... they are no longer. */
    public static void slowStartOver(Player player) {}

    /** The hourglass ages its holder (downside 3, and each Hour). Only the holder. */
    public static void ages(Player player) {}

    /** A heal of yours is refused. Only the holder. */
    public static void noHealing(Player player) {}

    /** Food in your bags rots. Only the holder. */
    public static void spoils(Player player) {}

    /** A full night's sleep: the aging is gone, the hearts are back. */
    public static void rested(Player player) {}
}
