package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.item.artifacts.demands.Demand;
import net.lukario.circleofinevitability.item.artifacts.demands.Demands;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;

/**
 * Tasks and backlash for any uniqueness: every so often (between minSeconds and maxSeconds, by level or mode; twice as
 * long while it is only carried) a voice gives the wielder a Demand, an order or a ban. Break it and the Backlash
 * strikes, harder for each one broken in a row ('streak', reset by a kept one). Demands added with .from(level, ...)
 * join the pool from that level or mode on. Built on the generic Demands engine.
 *
 *   new DemandsDrawback("The Night's Demands", new int[]{45, 30}, new int[]{90, 60}, new ParalysisBacklash(...))
 *           .demand(Demand.order(Demand.Kind.JUMP, 3, 8, "Jump three times."))
 *           .demand(Demand.ban(Demand.Kind.ATTACK, 15, "Strike nothing."))
 *           .from(1, Demand.order(Demand.Kind.CROUCH, 5, 8, "Kneel five times."));
 */
public final class DemandsDrawback implements UniquenessDrawback {
    static final String NEXT = "demands_next", STREAK = "demands_streak";

    /** What breaking a demand costs. 'streak' is 1 for the first broken in a row, then 2, 3... */
    public interface Backlash {
        void strike(Wielder wielder, int streak);

        /** One tooltip phrase: "you freeze in sleep paralysis". */
        String describe();

        /** True swallows this input of the wielder (e.g. while frozen). */
        default boolean swallows(Wielder wielder) { return false; }
    }

    private record Entry(int fromLevel, Demand demand) {}

    private final String name;
    private final int[] minSeconds, maxSeconds;
    private final Backlash backlash;
    private final List<Entry> pool = new ArrayList<>();
    private String voice = "A voice in the dark:";

    public DemandsDrawback(String name, int[] minSeconds, int[] maxSeconds, Backlash backlash) {
        this.name = name;
        this.minSeconds = minSeconds;
        this.maxSeconds = maxSeconds;
        this.backlash = backlash;
    }

    /** A demand it can give from the start. */
    public DemandsDrawback demand(Demand demand) { pool.add(new Entry(0, demand)); return this; }

    /** Demands it gives only from this level (or mode) on. */
    public DemandsDrawback from(int level, Demand... demands) {
        for (Demand demand : demands) pool.add(new Entry(level, demand));
        return this;
    }

    /** What is heard before each demand. */
    public DemandsDrawback voice(String voice) { this.voice = voice; return this; }

    @Override
    public Component describe() {
        return Component.literal(name + ": every " + minSeconds[0] + "-" + maxSeconds[0] + " s a voice orders you to do something, "
                + "or forbids it (jump, crouch, strike, use your hand, stand still). Disobey and " + backlash.describe()
                + ", worse each time in a row.");
    }

    @Override
    public void second(Wielder w) {
        ServerPlayer player = w.player();
        backlash.swallows(w);                            // lets a backlash that outlived its time (a relog) end
        if (!w.suffering() || !player.isAlive()) {
            if (Demands.busy(player) && !w.carried()) Demands.cancel(player);
            return;
        }
        long now = w.level().getGameTime();
        long next = w.state().getLongOr(NEXT, 0L);
        if (next == 0L) {
            schedule(w, now);
            return;
        }
        if (now < next || Demands.busy(player)) return;
        schedule(w, now);
        List<Demand> open = pool.stream().filter(e -> w.corruptionLevel() >= e.fromLevel()).map(Entry::demand).toList();
        if (open.isEmpty()) return;
        Demand demand = open.get(player.getRandom().nextInt(open.size()));
        player.sendSystemMessage(Component.literal(voice).withStyle(net.minecraft.ChatFormatting.DARK_GRAY, net.minecraft.ChatFormatting.ITALIC));
        w.hear(SoundEvents.SCULK_SHRIEKER_SHRIEK, .35f, .5f);
        Demands.give(player, demand, (p, kept) -> {
            var state = w.uniqueness().state(p);
            if (kept) {
                state.putInt(STREAK, 0);
                return;
            }
            int streak = state.getIntOr(STREAK, 0) + 1;
            state.putInt(STREAK, streak);
            Wielder now2 = w.uniqueness().wielder(w.level(), p, w.stack());
            now2.reveal(this);
            backlash.strike(now2, streak);
        });
    }

    private void schedule(Wielder w, long now) {
        int min = w.at(minSeconds), max = Math.max(min, w.at(maxSeconds));
        int seconds = min + w.player().getRandom().nextInt(max - min + 1);
        if (!w.worn() && w.strength() < 1) seconds = (int) (seconds / Math.max(.1f, w.strength()));   // rarer from the inventory
        double remaining = net.lukario.circleofinevitability.item.artifacts.Suppression.remaining(w.player(), w.uniqueness().id());
        if (remaining < 1) seconds = (int) (seconds / Math.max(.15, remaining));                      // rarer when suppressed
        w.state().putLong(NEXT, now + seconds * 20L);
    }

    @Override
    public boolean swallows(Wielder w, net.minecraft.world.entity.Entity target) {
        return backlash.swallows(w);
    }

    @Override
    public void died(Wielder w) {
        Demands.cancel(w.player());
        w.state().putInt(STREAK, 0);
        w.state().putLong(NEXT, 0L);
    }
}
