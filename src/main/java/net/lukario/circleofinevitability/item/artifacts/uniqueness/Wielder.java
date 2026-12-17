package net.lukario.circleofinevitability.item.artifacts.uniqueness;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Who a uniqueness's downside works on, right now.
 * stack: the carried uniqueness (ItemStack.EMPTY when it is not on them). corruption: 0..100. level: the index of the
 * corruption level (0 = the first, e.g. Low). state: the uniqueness's saved per-player state, shared by its downsides
 * (prefix your keys).
 */
public record Wielder(Uniqueness uniqueness, ServerLevel level, ServerPlayer player, ItemStack stack,
                      double corruption, int corruptionLevel, CompoundTag state) {

    public boolean carried() {
        return !stack.isEmpty();
    }

    /** Bound: it reached the level of no return and cannot be put away any more. */
    public boolean bound() {
        return state.getBooleanOr(Uniqueness.BOUND, false);
    }

    /** Creative and spectator players (and the Conquered, and whoever wears the Unshadowed helmet) are spared the downsides (corruption still grows so the gates can be tried). */
    public boolean exempt() {
        return player.isCreative() || player.isSpectator() || net.lukario.circleofinevitability.item.artifacts.Conquered.isConquered(player)
                || net.lukario.circleofinevitability.item.artifacts.Suppression.complete(player);
    }

    /** True when the downsides act on them: carried (or bound to them) and not exempt. */
    public boolean suffering() {
        return (carried() || bound()) && !exempt();
    }

    /** Worn in its slot right now (for a uniqueness declared worn); a held or merely carried one is not. */
    public boolean worn() {
        return uniqueness.isWorn() && !stack.isEmpty() && player.getItemBySlot(uniqueness.wornSlot()) == stack;
    }

    /** Its powers work for them now: carried or bound, and worn if it works only when worn (Uniqueness.onlyWhenWorn). */
    public boolean empowered() {
        return (carried() || bound()) && (!uniqueness.onlyWhenWorn() || worn());
    }

    /**
     * How hard its downsides act now: 1 worn (or for a uniqueness that need not be worn), Uniqueness.inventoryShare
     * when it is merely carried, 0 when it is not on them at all.
     */
    public float strength() {
        if (!carried() && !bound()) return 0f;
        return (!uniqueness.onlyWhenWorn() || worn() ? 1f : uniqueness.inventoryShare()) * uniqueness.potency(player);
    }

    /** A value at the current strength: 'full' worn, 'full' x inventoryShare from the inventory. */
    public float scaled(float full) {
        return full * strength();
    }

    /** A chance per second at the current strength (worn: 'chance'; from the inventory: less). */
    public boolean roll(float chance) {
        return player.getRandom().nextFloat() < chance * strength();
    }

    /** The carried stack's tooltip shows this downside's hidden line from now on (HiddenTooltip.revealed). */
    public void reveal(String lineId) {
        if (!stack.isEmpty()) net.lukario.circleofinevitability.item.tooltip.HiddenTooltip.reveal(stack, lineId);
    }

    /** Reveals the tooltip line of this downside or boon (its id is its class's simple name). */
    public void reveal(Object power) {
        reveal(power.getClass().getSimpleName());
    }

    /** Sends a sound to the wielder alone (what only they hear). */
    public void hear(net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        player.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(
                net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), net.minecraft.sounds.SoundSource.PLAYERS,
                player.getX(), player.getEyeY(), player.getZ(), volume, pitch, player.getRandom().nextLong()));
    }

    /** The form its stack is in now (Uniqueness.form): 0 for one without forms, or when it is not on them. */
    public int form() {
        return uniqueness.form(stack);
    }

    public String levelName() {
        return uniqueness.level(corruptionLevel).name();
    }

    /** perLevel[corruption level], the last value for higher levels. */
    public int at(int[] perLevel) {
        return perLevel[Math.clamp(corruptionLevel, 0, perLevel.length - 1)];
    }

    public float at(float[] perLevel) {
        return perLevel[Math.clamp(corruptionLevel, 0, perLevel.length - 1)];
    }

    public double at(double[] perLevel) {
        return perLevel[Math.clamp(corruptionLevel, 0, perLevel.length - 1)];
    }

    // =========================
    // Shortcuts for boons and downsides (all state lives in state(): prefix your keys)
    // =========================

    /**
     * A clock for second() hooks: true once every 'seconds' calls, false the others. Counts in state() under 'key',
     * and starts over each time it answers true. 1 or less: true every call.
     *
     *   if (!w.every(CLOCK, w.at(everySeconds))) return;   // what used to be getIntOr + 1, compare, putInt
     */
    public boolean every(String key, int seconds) {
        int clock = state.getIntOr(key, 0) + 1;
        if (clock < seconds) {
            state.putInt(key, clock);
            return false;
        }
        state.putInt(key, 0);
        return true;
    }

    /** Starts an every(...) clock over from nothing (the next true is a full 'seconds' away). */
    public void resetEvery(String key) {
        state.putInt(key, 0);
    }

    /**
     * A cooldown kept in state(): true (and armed for 'ticks') when it was ready, false while it still waits.
     *
     *   if (!w.ready(READY, 20 * 30)) return;              // a once-every-30-seconds power
     */
    public boolean ready(String key, int ticks) {
        if (!isReady(key)) return false;
        cooldown(key, ticks);
        return true;
    }

    /** True when the cooldown under 'key' has run out (or never started), without starting it. */
    public boolean isReady(String key) {
        return level.getGameTime() >= state.getLongOr(key, 0L);
    }

    /** Starts the cooldown under 'key': isReady answers false for 'ticks' from now. */
    public void cooldown(String key, int ticks) {
        state.putLong(key, level.getGameTime() + ticks);
    }

    /** Ticks left on the cooldown under 'key' (0 when ready). */
    public int cooldownLeft(String key) {
        return (int) Math.max(0L, state.getLongOr(key, 0L) - level.getGameTime());
    }

    /**
     * A random moment for second() hooks: true once each time a random wait of 'minSeconds' to 'maxSeconds' runs out,
     * then a new wait is drawn. The first call only draws the first wait. The moment is kept in state() under 'key'.
     */
    public boolean randomly(String key, int minSeconds, int maxSeconds) {
        return randomly(key, minSeconds, maxSeconds, false);
    }

    /**
     * As randomly(key, min, max), and with 'rarerWhenWeaker' each wait is divided by strength() (at least 0.25), so it
     * comes rarer when merely carried.
     */
    public boolean randomly(String key, int minSeconds, int maxSeconds, boolean rarerWhenWeaker) {
        long now = level.getGameTime();
        long next = state.getLongOr(key, 0L);
        if (next != 0L && now < next) return false;
        int seconds = minSeconds + player.getRandom().nextInt(Math.max(1, maxSeconds - minSeconds + 1));
        if (rarerWhenWeaker) seconds = Math.round(seconds / Math.max(.25f, strength()));
        state.putLong(key, now + seconds * 20L);
        return next != 0L;
    }

    /** Forgets the random moment under 'key': the next randomly(...) call draws a new wait. */
    public void resetRandomly(String key) {
        state.remove(key);
    }

    /**
     * A slow exposure for second() hooks, 0..1, kept in state() under 'key': each call it grows by 1/fullAfterSeconds
     * while 'growing' holds, and fades by 1/goneAfterSeconds while it does not (0 or less: it drops to 0 at once).
     * Returns the new value. For prices that worsen the longer something lasts (the Fool's Losing Yourself).
     *
     *   float worn = w.buildUp(WORN, w.worn(), 30 * 60, 10 * 60);   // full after half an hour worn, gone after ten minutes off
     */
    public float buildUp(String key, boolean growing, int fullAfterSeconds, int goneAfterSeconds) {
        double now = state.getDoubleOr(key, 0);
        if (growing) now += 1.0 / Math.max(1, fullAfterSeconds);
        else now = goneAfterSeconds <= 0 ? 0 : now - 1.0 / goneAfterSeconds;
        now = Math.clamp(now, 0, 1);
        state.putDouble(key, now);
        return (float) now;
    }

    /** The exposure under 'key' (buildUp) without changing it. */
    public float builtUp(String key) {
        return (float) Math.clamp(state.getDoubleOr(key, 0), 0, 1);
    }

    /**
     * Hurts the wielder with the uniqueness's own damage (its death message), through the hurt cooldown so every price
     * lands. True if it hurt.
     */
    public boolean hurt(float amount) {
        player.invulnerableTime = 0;
        return player.hurtServer(level, uniqueness.damage(level), amount);
    }

    /** Kills the wielder with the uniqueness's own damage, even through a totem's worth of health. */
    public void killOutright() {
        player.invulnerableTime = 0;
        player.hurtServer(level, uniqueness.damage(level), Float.MAX_VALUE);
        if (player.isAlive()) player.kill(level);
    }

    /** A per-uniqueness name for HUD counters, timers and screen images: "red_priest_storm". */
    public String key(String suffix) {
        return uniqueness.id() + "_" + suffix;
    }
}
