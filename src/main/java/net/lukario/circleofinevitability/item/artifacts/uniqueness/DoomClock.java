package net.lukario.circleofinevitability.item.artifacts.uniqueness;

import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifacts;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.Predicate;

/**
 * The clock a full meter starts (Final Conquest, The Final Verdict, The Emperor's Mausoleum, Eternal Sleep): while its
 * downside is active and the meter is at 100, it counts one second a second on the HUD, says its warnings at 60, 30
 * and 10 seconds left, and when it runs out its end comes. Kills can buy time back (never past the start). Below 100,
 * or when the downside stops, it hides and starts over. Kept in the uniqueness's saved state under 'stateKey'.
 *
 *   private final DoomClock clock = DoomClock.of(CLOCK, "final_conquest", "Final conquest", 0xFF3020, seconds)
 *           .starts(w -> w.player().sendSystemMessage(Component.literal("Conquer, or be conquered.")))
 *           .warns(left -> Component.literal(left + " seconds left.").withStyle(ChatFormatting.RED))
 *           .ends(this::conquer);
 *
 *   public void second(Wielder w) { clock.second(this, w); }
 *   public void killed(Wielder w, LivingEntity victim) { clock.buy(w, killBuys); }
 *   public void died(Wielder w) { clock.stop(w); }
 *
 * And for the end itself: Wielder.killOutright() kills them by the uniqueness, takeAway(w) takes it off them (to give
 * to what rises), tellNearby(w, news) tells everyone within 128 blocks.
 */
public final class DoomClock {
    /** The seconds left at which it warns, unless warnAt says otherwise. */
    public static final int[] WARN_AT = {60, 30, 10};
    /** How far tellNearby reaches (blocks). */
    public static final double NEWS_RANGE = 128;

    private final String stateKey, timer, label;
    private final int colour, seconds;
    private int[] warnAt = WARN_AT;
    private Consumer<Wielder> starts, ends;
    private IntFunction<Component> warning;
    private Predicate<Wielder> paused;
    private boolean endsOnce, alwaysRuns;
    private java.util.function.ToIntFunction<Wielder> secondsFor;

    private DoomClock(String stateKey, String timer, String label, int colour, int seconds) {
        this.stateKey = stateKey;
        this.timer = timer;
        this.label = label;
        this.colour = colour;
        this.seconds = seconds;
    }

    /**
     * A clock of 'seconds', counted in the saved state under 'stateKey', shown on the HUD as 'label' in 'colour'
     * (the timer is named w.key(timer), so each uniqueness has its own).
     */
    public static DoomClock of(String stateKey, String timer, String label, int colour, int seconds) {
        return new DoomClock(stateKey, timer, label, colour, seconds);
    }

    /** Said or done on its first second (a message, revealing its tooltip line...). */
    public DoomClock starts(Consumer<Wielder> starts) { this.starts = starts; return this; }

    /** The message sent to the wielder when 'left' seconds are left, for each of warnAt. */
    public DoomClock warns(IntFunction<Component> warning) { this.warning = warning; return this; }

    /** Warn at these seconds left instead of 60, 30 and 10. */
    public DoomClock warnAt(int... secondsLeft) { this.warnAt = secondsLeft.clone(); return this; }

    /** What happens when it runs out: every second from then on, unless endsOnce (or the end kills them first). */
    public DoomClock ends(Consumer<Wielder> ends) { this.ends = ends; return this; }

    /** The end comes only on the second it runs out, not again on the seconds after (an end that takes a while). */
    public DoomClock endsOnce() { this.endsOnce = true; return this; }

    /** While this holds the clock stands still (and keeps its place): the end is already on its way. */
    public DoomClock pausedWhile(Predicate<Wielder> paused) { this.paused = paused; return this; }

    /**
     * It needs no full meter (The Fool's Mask, whose uniqueness has none): it runs whenever its downside is active,
     * from the first second. While the downside is not active (the uniqueness put away) it hides but keeps its place;
     * restart(w) sets it back to the start (a kill), stop(w) to nothing (a death).
     */
    public DoomClock alwaysRuns() { this.alwaysRuns = true; return this; }

    /** Its length differs by wielder (The Fool's Mask: 5 minutes sealed, 2.5 unsealed); seconds() stays the default. */
    public DoomClock secondsFor(java.util.function.ToIntFunction<Wielder> secondsFor) { this.secondsFor = secondsFor; return this; }

    public int seconds() { return seconds; }

    /** Its length for this wielder now. */
    public int seconds(Wielder w) { return secondsFor == null ? seconds : Math.max(1, secondsFor.applyAsInt(w)); }

    /** Puts it at 'left' seconds before the end, while it runs (never past the start). */
    public void setLeft(Wielder w, int left) {
        if (!running(w)) return;
        w.state().putInt(stateKey, Math.max(1, seconds(w) - Math.max(1, left)));
    }

    public String stateKey() { return stateKey; }

    /** The HUD timer's name for this wielder. */
    public String timer(Wielder w) { return w.key(timer); }

    /** Seconds counted so far (0: not running). */
    public int elapsed(Wielder w) { return w.state().getIntOr(stateKey, 0); }

    /** True once it has started and until it is stopped or the meter falls. */
    public boolean running(Wielder w) { return elapsed(w) > 0; }

    /** Seconds left before the end (the whole clock when it is not running). */
    public int left(Wielder w) { return seconds(w) - elapsed(w); }

    /** Call from the downside's second(Wielder): counts, shows, warns and, at the end, ends. */
    public void second(UniquenessDrawback owner, Wielder w) {
        ServerPlayer player = w.player();
        if (alwaysRuns && !UniquenessItem.active(owner, w)) {
            if (running(w)) HudTimer.hide(player, timer(w));    // put away: it holds its place until it is back
            return;
        }
        if (!alwaysRuns && (!UniquenessItem.active(owner, w) || w.corruption() < Uniqueness.MAX)) {
            if (running(w)) HudTimer.hide(player, timer(w));
            w.state().putInt(stateKey, 0);
            return;
        }
        if (paused != null && paused.test(w)) return;
        int clock = elapsed(w) + 1;
        w.state().putInt(stateKey, clock);
        int left = seconds(w) - clock;
        if (clock == 1 && starts != null) starts.accept(w);
        HudTimer.show(player, timer(w), label, Math.max(0, left) * 20, colour);
        if (warning != null) for (int warn : warnAt) if (left == warn) player.sendSystemMessage(warning.apply(warn));
        if (ends != null && (endsOnce ? left == 0 : left <= 0)) ends.accept(w);
    }

    /** A kill (or anything else) buys 'seconds' back while it runs, never past its first second. */
    public void buy(Wielder w, int seconds) {
        int clock = elapsed(w);
        if (clock > 0) w.state().putInt(stateKey, Math.max(1, clock - seconds));
    }

    /** Back to the whole clock while it runs (a kill resets it), shown at once. */
    public void restart(Wielder w) {
        if (!running(w)) return;
        w.state().putInt(stateKey, 1);
        HudTimer.show(w.player(), timer(w), label, (seconds(w) - 1) * 20, colour);
    }

    /** Hides it and sets it back to the start (call from died). */
    public void stop(Wielder w) {
        HudTimer.hide(w.player(), timer(w));
        w.state().putInt(stateKey, 0);
    }

    /** Takes the uniqueness off the wielder: returns a copy to hand to whatever rises (EMPTY if they had none). */
    public static ItemStack takeAway(Wielder w) {
        ItemStack stack = SealedArtifacts.carried(w.player(), w.uniqueness().id());
        ItemStack taken = stack.copy();
        if (!stack.isEmpty()) stack.setCount(0);
        return taken;
    }

    /** Tells every player within 128 blocks of the wielder (the wielder too). */
    public static void tellNearby(Wielder w, Component news) {
        ServerPlayer player = w.player();
        for (ServerPlayer near : w.level().players())
            if (near.distanceToSqr(player) < NEWS_RANGE * NEWS_RANGE) near.sendSystemMessage(news);
    }
}
