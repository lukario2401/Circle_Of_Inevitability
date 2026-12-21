package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Cooldowns;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * White Mist form, system 8 of the Chaos Mist (/mnt/project-files/chaos-mist/CONTRACT.md): when a blow leaves a bearer
 * below WHITE_MIST_BELOW (30%) of their max health, they come apart into white mist for WHITE_MIST_SECONDS (3 s): nothing
 * touches them and they pass through mobs (MistForm), then they reform within WHITE_MIST_REFORM_RADIUS (12) blocks:
 * where they look, else the safest spot. Once every WHITE_MIST_COOLDOWN_SECONDS (90 s); carried rather than held, the
 * sphere takes twice as long to gather the mist again (dormant = half strength).
 *
 * A killing blow is caught too (default, WHITE_MIST_CATCHES_LETHAL): WhiteMistBoon.savesFromDeath runs the shared death
 * save rules (DeathSaves: never /kill, the void, a piercing strike or the sphere's own price), undoes the blow and turns
 * them to mist. That path needs the boon on ChaosMist.UNIQUENESS; the low-health path below works on its own.
 *
 *   WhiteMist.ready(player)      // the sphere is on them, the mist is gathered, they are not mist already
 *   WhiteMist.turn(player)       // turn to mist now and start the wait (true if it happened)
 *   WhiteMist.cooldownLeft(player)   // ticks until the mist is ready again (HUD, part 1 / part 9)
 *   WhiteMist.onTurn(listener)   // told every time someone turns (part 9's burst, part 10's hunger, a sound)
 *
 * Starving does not set it off (the mist eats your hunger, downside 4: that would feed itself), and neither does the
 * sphere's own damage (a Breach of contract, downside 1, is meant to hurt).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WhiteMist {

    /** The mist form's source name (MistForm.source) and the cooldown key. */
    public static final String SOURCE = "chaos_mist_white_mist";
    static final String COOLDOWN = "chaos_mist_white_mist";

    /** Hears every turn to white mist. lethal: it caught a killing blow. */
    @FunctionalInterface
    public interface TurnListener {
        void turned(ServerPlayer player, boolean lethal);
    }

    private static final List<TurnListener> LISTENERS = new CopyOnWriteArrayList<>();

    private WhiteMist() {}

    // =========================
    // API
    // =========================

    /** True when 'player' carries the sphere, the mist is gathered (no wait left) and no sheltering mist is on them (the Vortex's look-only mist does not count). */
    public static boolean ready(ServerPlayer player) {
        return player != null && player.isAlive() && gathered(player);
    }

    /** ready(...) without asking whether they are alive: a killing blow has already left them at 0 when it is caught. */
    static boolean gathered(ServerPlayer player) {
        return player != null && !player.isRemoved() && !player.isSpectator() && ChaosMist.power(player) > 0
                && !MistForm.untouchable(player) && Cooldowns.left(player, COOLDOWN) <= 0;
    }

    /** Ticks until the mist is ready again (0 = ready). */
    public static int cooldownLeft(ServerPlayer player) {
        return player == null ? 0 : Cooldowns.left(player, COOLDOWN);
    }

    /** The wait after a turn for this player: WHITE_MIST_COOLDOWN_SECONDS held, times the dormant scale when carried. */
    public static int cooldownTicks(ServerPlayer player) {
        double seconds = ChaosMistTuning.WHITE_MIST_COOLDOWN_SECONDS;
        if (!ChaosMist.awake(player)) seconds *= ChaosMistTuning.WHITE_MIST_DORMANT_COOLDOWN_SCALE;
        return (int) Math.round(seconds * 20);
    }

    /** Turns 'player' into white mist now (no checks but that they can be mist) and starts the wait. */
    public static boolean turn(ServerPlayer player) {
        return turn(player, false);
    }

    static boolean turn(ServerPlayer player, boolean lethal) {
        int ticks = (int) Math.round(ChaosMistTuning.WHITE_MIST_SECONDS * 20);
        MistForm.Options options = MistForm.Options.of(SOURCE).reformWithin(ChaosMistTuning.WHITE_MIST_REFORM_RADIUS);
        if (!MistForm.enter(player, ticks, options)) return false;
        Cooldowns.start(player, COOLDOWN, cooldownTicks(player));
        player.sendOverlayMessage(Component.literal(lethal
                ? "The blow finds only white mist."
                : "You come apart into white mist.").withStyle(ChatFormatting.GRAY));
        for (TurnListener l : LISTENERS) l.turned(player, lethal);
        return true;
    }

    /** Adds a listener for every turn (once). */
    public static void onTurn(TurnListener listener) {
        if (listener != null) LISTENERS.add(listener);
    }

    /** True for damage that may set the mist off: not /kill or the void, not starving, not the sphere's own price. */
    public static boolean triggers(DamageSource source) {
        if (source == null) return false;
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(DamageTypes.GENERIC_KILL)) return false;
        if (source.is(DamageTypes.STARVE)) return false;
        return !source.is(ChaosMist.UNIQUENESS.damageType());
    }

    /**
     * Would a blow that leaves 'player' with 'after' health (and absorption) set the mist off? Below the threshold and
     * still alive: yes (a killing blow is the boon's, through the death save rules).
     */
    public static boolean below(ServerPlayer player, float after) {
        return after > 0 && after < player.getMaxHealth() * ChaosMistTuning.WHITE_MIST_BELOW;
    }

    // =========================
    // Event: the blow that leaves them low
    // =========================

    /** After armour, at the lowest priority: what is left of the blow is what lands. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onWhiteMistDamage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel)) return;
        float amount = event.getAmount();
        if (amount <= 0 || !triggers(event.getSource()) || !ready(player)) return;
        float after = player.getHealth() + player.getAbsorptionAmount() - amount;
        if (below(player, after)) turn(player, false);
    }

    /**
     * The boon's side of a killing blow (WhiteMistBoon.savesFromDeath): the shared death save rules, then the blow undone
     * and the mist. False (nothing spent) when it may not.
     */
    static boolean catchKillingBlow(ServerPlayer player, DamageSource source) {
        if (!ChaosMistTuning.WHITE_MIST_CATCHES_LETHAL || !triggers(source) || !gathered(player)) return false;
        DeathSaves.Check save = DeathSaves.check(player, source).price(ChaosMist.UNIQUENESS);
        if (!save.ok() || !save.claim()) return false;
        DeathSaves.undoBlow(player);
        DeathSaves.grace(player, DeathSaves.GRACE);
        return turn(player, true);
    }
}
