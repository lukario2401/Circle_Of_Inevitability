package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.combat.Executions;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Disorder: 0 to 20 on anybody, creature or player. The more there is, the more goes wrong for them (Misfires), and at 20
 * they are destroyed. A Black Emperor lives with their own and grows stronger by it (BlackEmperorPassives).
 *
 *   DisorderMeter.seed(player, target);         // 1 every 3 seconds for 15 seconds; a new seed only starts the time again
 *   DisorderMeter.add(player, target, 2);       // at once; 15% less for each Sequence the target stands above the giver
 *   DisorderMeter.of(target)                    // 0 .. 20
 *   DisorderMeter.take(target, 5);              // a cleanse does this
 *
 * It falls by 1 every 5 seconds once nobody has fed or struck them for 10, unless they have any Entropy (EntropyMeter, which
 * shares this record). A player's meter waits for them while they are logged out, and death ends it.
 */
public final class DisorderMeter {

    public static final int MAX = 20;
    /** What is left on somebody who outlives a full meter. */
    static final int AFTER_FULL = 10;
    static final int SEED_TICKS = 300, SEED_EVERY = 60, ALONE = 200, FADE_EVERY = 100;
    /** A full meter: the share of a player's health and of a boss's whole health that goes. */
    static final float PLAYER_LOSS = .5f, BOSS_LOSS = .25f;

    /** What is known of one who has a meter. */
    static final class State {
        LivingEntity who;
        @Nullable UUID by, entropyBy;
        double points, entropy;
        int seedLeft, sinceMisfire, armed;
        long fedAt;

        State(LivingEntity who) { this.who = who; }
    }

    static final Map<UUID, State> STATES = new HashMap<>();

    private DisorderMeter() {}

    static @Nullable State find(@Nullable LivingEntity who) {
        return who == null || STATES.isEmpty() ? null : STATES.get(who.getUUID());
    }

    static State state(LivingEntity who) {
        State state = STATES.computeIfAbsent(who.getUUID(), id -> new State(who));
        state.who = who;
        return state;
    }

    /** Whole points, 0 to 20. */
    public static int of(@Nullable LivingEntity who) {
        State state = find(who);
        return state == null ? 0 : (int) (state.points + 1e-6);
    }

    /** Plants a seed: 5 Disorder over 15 seconds. */
    public static void seed(LivingEntity by, LivingEntity who) {
        if (!(who.level() instanceof ServerLevel sl) || !canHave(who)) return;
        State state = state(who);
        // a new one starts the time again and does not hurry the next point
        state.seedLeft = SEED_TICKS + (state.seedLeft % SEED_EVERY == 0 ? 0 : state.seedLeft % SEED_EVERY - SEED_EVERY);
        state.by = by.getUUID();
        state.fedAt = sl.getGameTime();
        if (by instanceof net.minecraft.server.level.ServerPlayer player)
            BlackEmperorFx.onFor(player, BlackEmperorFx.run("disorder_seed", 24), who, .2);
    }

    /** Gives Disorder at once. 'by' null or the one who gets it: nobody else's doing, and nothing makes it less. */
    public static void add(@Nullable LivingEntity by, LivingEntity who, double points) {
        if (!(who.level() instanceof ServerLevel sl) || points <= 0 || !(by == null || by == who ? who.isAlive() && !who.isSpectator() : canHave(who))) return;
        State state = state(who);
        if (by != null && by != who) {
            points *= reaches(by, who);
            state.by = by.getUUID();
        }
        state.fedAt = sl.getGameTime();
        state.points = Math.min(MAX, state.points + points);
        if (state.points > MAX - 1e-6) full(state, sl);
    }

    /** What of it reaches somebody: 15% less for each Sequence they stand above you. */
    static double reaches(LivingEntity by, LivingEntity who) {
        return Math.clamp(1 + .15 * SequenceGap.of(by, who), .1, 1);
    }

    /** A creature that is alive, or a player who plays: neither spectators nor creative ones have a meter from others. */
    static boolean canHave(LivingEntity who) {
        return who.isAlive() && !(who instanceof Player player && (player.isSpectator() || player.getAbilities().invulnerable))
                && !(who instanceof net.minecraft.world.entity.decoration.ArmorStand);
    }

    public static void take(LivingEntity who, double points) {
        State state = find(who);
        if (state != null) state.points = Math.max(0, state.points - points);
    }

    /** Exactly this much (tests, commands). */
    public static void set(LivingEntity who, double points) {
        State state = state(who);
        state.points = Math.clamp(points, 0, MAX - 1);
        state.fedAt = who.level().getGameTime();
    }

    public static void clear(LivingEntity who) {
        State state = STATES.remove(who.getUUID());
        if (state != null) EntropyMeter.whole(who);
        Loopholes.clear(who);
    }

    /** Whoever gave them the last of it, if they are in the same world. */
    static @Nullable LivingEntity giver(@Nullable State state, ServerLevel sl) {
        return state != null && state.by != null && sl.getEntity(state.by) instanceof LivingEntity one && one.isAlive() ? one : null;
    }

    private static void full(State state, ServerLevel sl) {
        LivingEntity who = state.who;
        state.points = AFTER_FULL;
        BlackEmperorFx.on(sl, BlackEmperorFx.run("disorder_flips", 20), who, .5, giver(state, sl));
        Spells.sound(sl, who.position(), SoundEvents.TRIAL_SPAWNER_BREAK, 1.2f, .7f);
        destroy(giver(state, sl), who, sl);
    }

    /** The end of a meter: a creature is gone, a player loses half of the health they have, a boss a quarter of all it can have. */
    static void destroy(@Nullable LivingEntity by, LivingEntity who, ServerLevel sl) {
        if (who instanceof Player player) {
            if (player.getAbilities().invulnerable) return;
            who.setHealth(Math.max(1, who.getHealth() * (1 - PLAYER_LOSS)));
            who.invulnerableTime = 0;
        } else if (by != null && by != who && Executions.mayJudge(by, who)) Executions.end(by, who, BOSS_LOSS);
        else if (Spells.isBoss(who)) who.setHealth(Math.max(1, who.getHealth() - who.getMaxHealth() * BOSS_LOSS));
        else who.kill(sl);
    }

    static void struck(LivingEntity who) {
        State state = find(who);
        if (state != null) state.fedAt = who.level().getGameTime();
    }

    static void tick() {
        if (STATES.isEmpty()) return;
        for (State state : List.copyOf(STATES.values())) {
            LivingEntity who = state.who;
            if (who.isRemoved() || !who.isAlive() || !(who.level() instanceof ServerLevel sl)) {
                if (!(who instanceof Player) || !who.isAlive()) clear(who);       // a player who logged out keeps it
                continue;
            }
            if (state.seedLeft > 0 && --state.seedLeft % SEED_EVERY == 0) add(giver(state, sl), who, 1);
            if (!who.isAlive()) continue;
            long alone = sl.getGameTime() - state.fedAt;
            if (state.points > 0 && state.entropy <= 0 && state.seedLeft == 0 && alone >= ALONE && alone % FADE_EVERY == 0) state.points = Math.max(0, state.points - 1);
            Misfires.tick(state, sl);
            if (who.isAlive() && who.tickCount % 20 == 0) EntropyMeter.second(state, sl);
            if (state.points <= 0 && state.entropy <= 0 && state.seedLeft == 0) STATES.remove(who.getUUID(), state);
        }
    }
}
