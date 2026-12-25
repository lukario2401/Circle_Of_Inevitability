package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Organisations;
import net.lukario.circleofinevitability.combat.Organisations.Organisation;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.status.Feud;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.MarionetteGroup;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Hollow Leader (part 7, unsealed): now and then in a fight, the leader of an enemy pack near the holder is hollowed out
 * and fights for them for HOLLOW_LEADER_SECONDS (dormant: half): whoever they fight, then the nearest monster. Then it is itself again, unharmed.
 * One at a time; never a boss, never a player, and one of a stronger Sequence may resist.
 *
 *   HollowLeader.of(player)                  // the one that serves them now, or null
 *   HollowLeader.isHollow(entity)
 *   HollowLeader.hollow(player, mob)         // false: it cannot be (canBe)
 *   HollowLeader.release(mob)                // it is itself again
 *
 * Underneath it is a marionette in a group of its own, without strings: it counts as the holder's friend everywhere, so
 * no other part strikes it, and it lets go by itself when the holder dies, logs out or leaves the world. A marionette
 * drops dead when its time runs out, so its strings are given some slack and it is released before that (onHollowTick).
 * One that is loaded from a saved chunk is released on its first tick.
 *
 * This is not the Pathway's own hollowing (second_law/Hollow), which lasts, only stops its victim from harming the caster
 * and belongs to their Office.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HollowLeader implements UniquenessBoon {

    public static final HollowLeader BOON = new HollowLeader();

    static final MarionetteGroup GROUP = MarionetteGroup.of("last_hourglass_hollow", 1).withoutStrings();
    /** On the hollowed one: the game time it is itself again. */
    static final String UNTIL = "circle_of_inevitability_last_hourglass_hollow";
    /** Its strings last this much longer than it serves. */
    private static final int SLACK = 200;

    /** When the next one may be hollowed for this player (game time). */
    private static final PlayerMap<Long> NEXT = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);

    private HollowLeader() {}

    /** Once, from HourglassWiring. */
    static void connect() {
        LastHourglass.onEnd((player, why) -> {
            NEXT.remove(player);
            Mob mob = of(player);
            if (mob != null) release(mob);
        });
    }

    @Override
    public int minLevel() { return LastHourglass.UNSEALED; }

    @Override
    public Component describe() {
        return Component.literal("Hollow Leader: now and then the leader of an enemy pack is hollowed out and fights for you for "
                + HourglassTuning.HOLLOW_LEADER_SECONDS + " s. Never a boss or a player.");
    }

    // =========================
    // Now and then
    // =========================

    @Override
    public void second(Wielder w) {
        ServerPlayer player = w.player();
        if (!HourglassFoes.inFight(player)) {
            NEXT.remove(player);                                        // the next fight waits anew
            return;
        }
        if (player.isSpectator() || of(player) != null) return;
        long now = w.level().getGameTime();
        Long next = NEXT.get(player);
        if (next == null) {
            NEXT.put(player, now + nextWait(player));
            return;
        }
        if (now < next) return;
        NEXT.put(player, now + (hollowSomeone(player) ? nextWait(player) : HourglassTuning.HOLLOW_RETRY_SECONDS * 20));
    }

    private static int nextWait(ServerPlayer player) {
        int least = HourglassTuning.HOLLOW_EVERY_LEAST, most = Math.max(least, HourglassTuning.HOLLOW_EVERY_MOST);
        return 20 * (least + player.getRandom().nextInt(most - least + 1));
    }

    /** The leader of the nearest pack that has one to give. False if there is none. */
    static boolean hollowSomeone(ServerPlayer player) {
        Set<UUID> seen = new HashSet<>();
        for (LivingEntity foe : HourglassFoes.near(player, HourglassTuning.HOLLOW_REACH)) {
            if (!seen.add(foe.getUUID())) continue;
            Organisation its = Organisations.of(foe);
            if (its == null) continue;
            for (LivingEntity member : its.members()) seen.add(member.getUUID());
            if (!its.kind().equals(Organisations.PACK) && !its.kind().equals(Organisations.RAID)) continue;
            if (its.leader() != null && canBe(player, its.leader()) && HourglassPlague.takes(player, its.leader()) && hollow(player, its.leader()))
                return true;
        }
        return false;
    }

    // =========================
    // Hollowing
    // =========================

    /** An enemy mob in reach that is no boss and that nobody else holds or has turned. */
    static boolean canBe(ServerPlayer player, LivingEntity one) {
        return one instanceof Mob mob && HourglassFoes.isFoe(player, mob) && !HourglassFoes.isBoss(mob) && !SandHusks.isHusk(mob)
                && mob.distanceToSqr(player) <= HourglassTuning.HOLLOW_REACH * HourglassTuning.HOLLOW_REACH
                && !Marionette.isMarionette(mob) && !Taunt.isTaunted(mob) && Feud.of(mob) == null;
    }

    /** It fights for the player from now on, for as long as their power allows. */
    public static boolean hollow(ServerPlayer player, LivingEntity one) {
        int ticks = HourglassPlague.ticks(player, HourglassTuning.HOLLOW_LEADER_SECONDS);
        if (ticks <= 0 || !LastHourglass.unsealed(player) || !canBe(player, one) || !(one instanceof Mob mob)) return false;
        if (GROUP.full(player) || !GROUP.take(mob, player, ticks + SLACK)) return false;
        Timers.start(mob, UNTIL, ticks);
        HourglassFx.hollowed(player, mob, ticks);
        player.sendOverlayMessage(Component.literal(mob.getDisplayName().getString() + " is hollow. It fights for you.").withStyle(ChatFormatting.GRAY));
        return true;
    }

    /** The one that serves this player now, or null. */
    public static @Nullable Mob of(@Nullable ServerPlayer player) {
        return player == null ? null : GROUP.of(player).stream().findFirst().orElse(null);
    }

    public static boolean isHollow(@Nullable LivingEntity one) {
        return GROUP.isMember(one);
    }

    /** True for one that died hollow: a death handler can't ask isHollow, its strings are off by then. */
    static boolean diedHollow(LivingEntity dead) {
        return dead.getPersistentData().contains(UNTIL);
    }

    /** It is itself again, alive, and chooses its enemies anew. */
    public static void release(Mob mob) {
        Timers.clear(mob, UNTIL);
        if (GROUP.isMember(mob)) Marionette.release(mob);
        if (mob.isAlive()) HourglassFx.hollowEnds(mob);
    }

    // =========================
    // Events
    // =========================

    /** Its time is up, or its strings were cut from the other side (the holder died, left, or is in another world). */
    @SubscribeEvent
    public static void onHollowTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide() || !mob.getPersistentData().contains(UNTIL) || !mob.isAlive()) return;
        if (!Timers.active(mob, UNTIL) || !GROUP.isMember(mob)) release(mob);
    }

    /** Out of a saved chunk: whatever it was serving then is over. */
    @SubscribeEvent
    public static void onHollowLoads(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && !event.getLevel().isClientSide() && event.getEntity() instanceof Mob mob && mob.getPersistentData().contains(UNTIL))
            Timers.startUntil(mob, UNTIL, 1L);
    }

    @SubscribeEvent
    public static void onHollowServerStops(ServerStoppingEvent event) {
        NEXT.clear();
    }
}
