package net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.FlyTo;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

/**
 * Souls taken on a kill. When a Beyonder mob (HangedManSouls.capturable) dies to a player holding The Hanged Man
 * (HangedMan.awake), or to one of that player's servants while the glove is anywhere on them, its soul goes into the
 * glove: a pale wisp flies from the body into the glove, then a soft chime and a line over the hotbar. At 33 the glove
 * takes no more and says so (once in a while, not on every kill).
 *
 * The soul is stored at once (so a quick second kill can't overfill it); the wisp is only the look.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HangedManCapture {
    /** How long the wisp takes to reach the glove, in ticks. */
    public static final int WISP_TICKS = 16;
    /** The "full" line shows at most this often per player. */
    public static final int FULL_MESSAGE_GAP = 20 * 10;

    private static final String FULL_SAID = "hanged_man_full_said";

    private HangedManCapture() {}

    // LOWEST: whatever cheats death (DeathWard, the Fool's figurines) has had its say first
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onHangedManKill(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel level) || !HangedManSouls.capturable(dead)) return;
        try {
            ServerPlayer taker = taker(level, event.getSource().getEntity());
            if (taker != null) take(level, taker, dead);
        } catch (RuntimeException e) {
            CircleOfInevitability.LOGGER.error("The Hanged Man could not take a soul from {}", dead.getType(), e);
        }
    }

    /** Who gets the soul for a kill by 'killer': the player themselves with the glove in hand, or a servant's owner. */
    static @Nullable ServerPlayer taker(ServerLevel level, @Nullable Entity killer) {
        if (killer instanceof ServerPlayer player) return HangedMan.awake(player) ? player : null;
        if (killer == null) return null;
        UUID owner = HangedManSouls.ownerOf(killer);
        if (owner == null) return null;
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(owner);
        return player != null && HangedMan.carries(player) ? player : null;
    }

    /**
     * Takes the soul of 'dead' into the player's glove, with the wisp, sound and message. Returns the soul, or null when
     * the glove is full or the mob gives none. Also what the tests call.
     */
    public static @Nullable HangedManSoul take(ServerLevel level, ServerPlayer player, LivingEntity dead) {
        if (HangedManSouls.full(player)) {
            full(level, player);
            return null;
        }
        HangedManSoul soul = HangedManSouls.capture(player, dead);
        if (soul == null) return null;
        Vec3 from = dead.position().add(0, dead.getBbHeight() * .6, 0);
        level.sendParticles(ParticleTypes.SOUL, from.x, from.y, from.z, 8, .2, .3, .2, .02);
        Spells.sound(level, from, SoundEvents.SOUL_ESCAPE.value(), 1f, .8f);
        int count = HangedManSouls.count(player);
        FlyTo.fly(level, from, player, HangedMan::glovePos, ParticleTypes.SOUL_FIRE_FLAME, ParticleTypes.SOUL,
                WISP_TICKS, .8, () -> {
                    Vec3 at = HangedMan.glovePos(player);
                    level.sendParticles(ParticleTypes.SOUL, at.x, at.y, at.z, 6, .1, .1, .1, .02);
                    Spells.sound(level, at, SoundEvents.AMETHYST_BLOCK_CHIME, .8f, 1.6f);
                });
        player.displayClientMessage(Component.literal("The Hanged Man takes " + soul.name() + "'s soul ("
                + count + "/" + HangedManSouls.MAX_SOULS + ").").withStyle(ChatFormatting.DARK_AQUA), true);
        return soul;
    }

    /** The glove is full: a line over the hotbar, at most once every FULL_MESSAGE_GAP ticks. */
    private static void full(ServerLevel level, ServerPlayer player) {
        long now = level.getGameTime();
        long said = player.getPersistentData().getLongOr(FULL_SAID, Long.MIN_VALUE / 2);
        if (now - said < FULL_MESSAGE_GAP && now >= said) return;
        player.getPersistentData().putLong(FULL_SAID, now);
        player.displayClientMessage(Component.literal("The Hanged Man holds " + HangedManSouls.MAX_SOULS
                + " souls: it can take no more.").withStyle(ChatFormatting.GRAY), true);
    }
}
