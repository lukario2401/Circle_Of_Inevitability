package net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.item.artifacts.Conquered;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifacts;
import net.lukario.circleofinevitability.item.artifacts.Suppression;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Downside 4 of the Wheel of Fortune, death flips it (approved by luka, 2026-12-19): when you die with the die on you,
 * WheelOfFortuneTuning.DEATH_FLIP_SHARE (half) of your Luck turns into Hex. Hex can't go past its 200, so what would
 * spill over is lost.
 *
 * It applies in full whether the die was held or only carried (the die is on you either way when you die), and only to
 * players who suffer its downsides (not creative or spectator). It runs at the lowest priority of the death event, so a
 * death that a ward, totem or boon cancels flips nothing.
 *
 * FortuneBars copies the bars to the new body on respawn (PlayerEvent.Clone), so the flipped Hex follows you back.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DeathFlipsItDrawback implements UniquenessDrawback {

    @Override
    public Component describe() {
        return Component.literal("Death Flips It: when you die with the die on you, half your Luck turns into Hex.");
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onWheelOfFortuneDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) died(player);
    }

    /** What a death does to 'player': flips their Luck if they carry the die and suffer its downsides. Returns the Luck moved. */
    public static double died(ServerPlayer player) {
        if (player.level().isClientSide() || !suffers(player)) return 0;
        double moved = flip(player);
        if (moved > 0 && player.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.WITCH, player.getX(), player.getY(.6), player.getZ(), 20, .4, .5, .4, .05);
            level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 1f, .5f);
        }
        return moved;
    }

    /** True if 'player' carries the die (anywhere on them) and is not spared its downsides (as Wielder.exempt). */
    public static boolean suffers(ServerPlayer player) {
        if (player.isCreative() || player.isSpectator() || Conquered.isConquered(player) || Suppression.complete(player)) return false;
        return !SealedArtifacts.carried(player, WheelOfFortune.ID).isEmpty();
    }

    /** The flip alone, for anyone (no die check): DEATH_FLIP_SHARE of Luck leaves Luck and goes to Hex. Returns the Luck moved. */
    public static double flip(LivingEntity entity) {
        double moved = WheelOfFortuneTuning.deathFlip(FortuneBars.get(entity, FortuneBars.Bar.LUCK));
        if (moved <= 0) return 0;
        FortuneBars.addExact(entity, FortuneBars.Bar.LUCK, -moved);    // exact: a move, so no fill modifier scales it
        FortuneBars.addExact(entity, FortuneBars.Bar.HEX, moved);
        return moved;
    }
}
