package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.util.Result;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.UUID;

/**
 * Loophole (round 2 part B, the Chaos aspect; the Mentor of Disorder reads every rule for its gap). A harmful effect
 * that reaches the holder from a foe's blow or shot (Wither from a wither skeleton, Poison from a cave spider, a tipped
 * arrow's curse, a Beyonder's hex that comes with its hit) may find a loophole: LOOPHOLE_CHANCE (35%) x the Sequence gap's
 * scale (to that foe) x power. Then the holder is spared it, and the foe that sent it gets it instead (the same effect,
 * time and strength). At most once every LOOPHOLE_COOLDOWN_SECONDS (5 s). Pays GRAY_PER_LOOPHOLE.
 *
 * Which foe sent it: the one whose blow or shot was the holder's last damage, at most LOOPHOLE_WINDOW_TICKS (0.5 s)
 * ago. Effects with no foe behind them (a downside's Wither after a breach, a potion they drank, a cloud) find no
 * loophole. A beneficial effect is never touched.
 *
 *   Loophole.sender(player)        // the foe a harmful effect landing now would go back to (null: none)
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class Loophole implements UniquenessBoon {

    /** Its tooltip line on the sphere. */
    public static final Loophole BOON = new Loophole();

    /** When each holder's loophole last opened (game time). */
    private static final Map<UUID, Long> LAST = PlayerMap.untilLogout();

    /** True while Loophole itself puts an effect on someone (so it is not turned again). */
    private static boolean giving;

    private Loophole() {}

    @Override
    public Component describe() {
        return Component.literal("Loophole: a harmful effect a foe's blow or shot puts on you may find a loophole ("
                + WhiteMistBoon.percent(ChaosMistTuning.LOOPHOLE_CHANCE) + ", once every " + WhiteMistBoon.seconds(ChaosMistTuning.LOOPHOLE_COOLDOWN_SECONDS)
                + "): you are spared it and the foe gets it instead. Higher Sequences find fewer.");
    }

    /** The foe behind the holder's last damage, if it came within the window; else null. */
    public static @Nullable LivingEntity sender(ServerPlayer player) {
        LivingEntity last = player.getLastHurtByMob();
        if (last == null || !last.isAlive() || last == player || last.level() != player.level()) return null;
        if (player.tickCount - player.getLastHurtByMobTimestamp() > Math.max(0, ChaosMistTuning.LOOPHOLE_WINDOW_TICKS)) return null;
        DamageSource src = player.getLastDamageSource();
        if (src == null || src.getEntity() != last) return null;          // the last damage was not this foe's
        return last;
    }

    public static boolean coolingDown(ServerPlayer player) {
        Long at = LAST.get(player.getUUID());
        long now = player.level().getGameTime();
        return at != null && now >= at && now - at < Math.max(0, ChaosMistTuning.LOOPHOLE_COOLDOWN_SECONDS) * 20L;
    }

    public static void resetCooldown(ServerPlayer player) {
        LAST.remove(player.getUUID());
    }

    /**
     * The decision for a harmful effect 'effect' landing on 'player' now. True when it found a loophole: the caller
     * keeps it off the player; the effect is already on its way to the sender (next tick).
     */
    public static boolean tryLoophole(ServerPlayer player, MobEffectInstance effect) {
        if (giving || effect == null || effect.getEffect().value().isBeneficial()) return false;
        if (!MistOdds.holds(player) || player.isCreative() || player.isSpectator() || coolingDown(player)) return false;
        LivingEntity sender = sender(player);
        if (sender == null || !(player.level() instanceof ServerLevel sl)) return false;
        if (!MistOdds.roll(MistOdds.chance(ChaosMistTuning.LOOPHOLE_CHANCE, player, sender))) return false;
        LAST.put(player.getUUID(), sl.getGameTime());
        MobEffectInstance copy = new MobEffectInstance(effect.getEffect(), effect.getDuration(), effect.getAmplifier(),
                effect.isAmbient(), effect.isVisible());
        UUID id = sender.getUUID();
        Later.run(sl, 1, () -> {
            if (!(sl.getEntity(id) instanceof LivingEntity onto) || !onto.isAlive()) return;
            giving = true;
            try {
                onto.addEffect(copy, player);
            } finally {
                giving = false;
            }
        });
        ChaosAspectFx.loophole(player, sender);
        player.sendOverlayMessage(Component.literal("Loophole: " + sender.getDisplayName().getString() + " gets its own "
                + effect.getEffect().value().getDisplayName().getString()));
        MistOdds.gray(player, ChaosMistTuning.GRAY_PER_LOOPHOLE);
        return true;
    }

    @SubscribeEvent
    public static void onChaosMistLoophole(MobEffectEvent.Applicable event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().isClientSide()) return;
        if (tryLoophole(player, event.getEffectInstance())) event.setResult(Result.DENY);
    }
}
