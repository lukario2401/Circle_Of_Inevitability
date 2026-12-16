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

    /** A per-uniqueness name for HUD counters, timers and screen images: "red_priest_storm". */
    public String key(String suffix) {
        return uniqueness.id() + "_" + suffix;
    }
}
