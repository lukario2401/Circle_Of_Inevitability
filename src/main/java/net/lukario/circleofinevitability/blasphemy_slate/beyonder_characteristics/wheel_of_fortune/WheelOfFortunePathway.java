package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.wheel_of_fortune;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.LowSequenceCosts;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.*;
import net.lukario.circleofinevitability.fate.Fate;
import net.lukario.circleofinevitability.fate.WheelTier;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.Luck;
import net.lukario.circleofinevitability.status.Substitute;
import net.minecraft.server.level.ServerLevel;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Material Wheel display, signed luck readouts and both Premonition casts. */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class WheelOfFortunePathway {
    public static final String PATHWAY = "Wheel Of Fortune";
    private static final String VISION_RANGE = "snake_vision_range";
    private static final String VISION = "snake_of_mercury_vision", PREMONITION = "snake_of_mercury_premonition";
    static { Cooldowns.addFree(Cooldowns.keysStartingWith("snake_of_mercury_", "snake_of_mercury_spin")); }
    private static final ParticleFx SILVER = ParticleFx.of("fx/spark").color(0xFFC9D3E0).glow().size(.08f).lifetime(12, 0);
    private WheelOfFortunePathway() {}

    public static void premonition(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (!bypassClassCheck && !PATHWAY.equals(SoulCore.getPathway(player))) return;
        if (!Beyonder.hasSequence(player, 9)) return;
        // Like Error: no fixed cooldown; spirituality limits repeated activation.
        if (!player.isShiftKeyDown() && net.lukario.circleofinevitability.status.Decree.violate(player, net.lukario.circleofinevitability.status.Decree.Rule.STAND_INS)) return;
        if (!Spells.paySpirituality(player, LowSequenceCosts.SEQ9_NORMAL)) return;
        boolean own = PATHWAY.equals(SoulCore.getPathway(player)) && !Casts.isCopying(player);
        WheelTier omen = own ? Fate.peek(player) : WheelTier.GOLD;
        float power = omen.duration;
        if (player.isShiftKeyDown()) {
            int ticks = Math.round(300 * power);
            player.getPersistentData().putDouble(VISION_RANGE, (Beyonder.hasSequence(player, 2) ? 64 : 32) * omen.aoe);
            player.getPersistentData().putLong(VISION, sl.getGameTime() + ticks);
            HudTimer.show(player, VISION, "Spirit Vision", ticks, 0xC9D3E0);
        } else {
            int ticks = Math.round(160 * power);
            Substitute.arm(player, ticks, Beyonder.hasSequence(player, 3) ? 3 : 1, (saved, source, amount, world) -> {
                Vec3 look = Spells.flatLook(saved);
                Vec3 side = new Vec3(-look.z, 0, look.x);
                Vec3 destination = Root.has(saved, RootRestriction.TELEPORT) ? null
                        : Spells.freeSpotNear(saved, world, saved.position(), side, 2 * omen.range);
                if (destination != null) {
                    saved.teleportTo(destination.x, destination.y, destination.z);
                    saved.fallDistance = 0;
                }
                if (source.getEntity() instanceof LivingEntity attacker && !Spells.isFriend(saved, attacker)) {
                    Spells.keepEffect(attacker, MobEffects.SLOWNESS, 1, 20);
                    // A narrowly avoided attack leaves the enemy off balance; this makes early misfortune usable.
                    Misfortune.add(player, attacker, 1);
                }
                HudTimer.show(player, PREMONITION, "Premonition", Substitute.ticksLeft(saved), 0xC9D3E0);
            });
            HudTimer.show(player, PREMONITION, "Premonition", ticks, 0xC9D3E0);
        }
        if (own) Fate.consume(player);
    }

    @SubscribeEvent
    public static void tick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Player player) || !(player.level() instanceof ServerLevel sl)
                || player.tickCount % 5 != 0) return;
        boolean own = PATHWAY.equals(SoulCore.getPathway(player)) && Beyonder.hasSequence(player, 9);
        boolean vision = player.getPersistentData().getLongOr(VISION, 0L) > sl.getGameTime();
        if (own) {
            WheelTier omen = Fate.peek(player);
            HudCounter.show(player, "snake_wheel", "snake_of_mercury/omen_" + omen.name().toLowerCase(java.util.Locale.ROOT), omen.label + " · " + Math.round(omen.fortune * 100) + "%", (Fate.ticksLeft(player) + 19) / 20, 0, omen.color);
            // The Wheel's bias is Luck minus Hex; show both bars, the meter is the bias (full at 100, where it always leaves Gold).
            double luck = Luck.balance(player);
            HudCounter.show(player, "snake_luck", "", String.format(java.util.Locale.ROOT, "Luck %.0f · Hex %.0f · Bias %+.0f",
                            net.lukario.circleofinevitability.fate.LuckUse.luck(player), net.lukario.circleofinevitability.fate.LuckUse.hex(player), luck),
                    (int) Math.min(100, Math.round(Math.abs(luck))), 100, luck > 0 ? 0xF4CE62 : luck < 0 ? 0xE75060 : 0xC9D3E0);
        } else {
            HudCounter.hide(player, "snake_wheel");
            HudCounter.hide(player, "snake_luck");
        }
        if (vision) {
            double range = player.getPersistentData().getDoubleOr(VISION_RANGE, 32d);
            //
            // Same reveal mechanism as Eye of Demon Hunting; no teams or permanent visibility changes.
            for (LivingEntity seen : Spells.livingAround(player, sl, player.position(), range)) {
                if (seen != player) {
                    Spells.keepEffect(seen, MobEffects.GLOWING, 0, 10);
                    double luck = Luck.balance(seen);
                    int color = luck < 0 ? 0xFFE75060 : luck > 0 ? 0xFFF4CE62 : 0xFFC9D3E0;
                    ParticleShapes.burst(sl, SILVER.color(color), seen.position().add(0, seen.getBbHeight() + .2, 0), 2, .12, .02);
                }
            }
        }
        LivingEntity target = (own || vision) ? Spells.aimEnemy(player, sl, vision ? player.getPersistentData().getDoubleOr(VISION_RANGE, 32d) : 32 * Fate.tier(player).range) : null;
        if (target == null) HudCounter.hide(player, "snake_target");
        else {
            int count = Misfortune.level(target);
            HudCounter.show(player, "snake_target", "", target.getDisplayName().getString() + (vision ? String.format(java.util.Locale.ROOT, " · Luck %.0f · Hex %.0f", net.lukario.circleofinevitability.fate.LuckUse.luck(target), net.lukario.circleofinevitability.fate.LuckUse.hex(target)) : "") + " · Misfortune", count, 10,
                    count >= 6 ? 0xE75060 : 0xC9D3E0);
        }
        if (own && Substitute.isArmed(player)) {
            for (LivingEntity enemy : Spells.enemiesAround(player, sl, player.position(), 16 * Fate.tier(player).aoe)) {
                if (enemy instanceof Mob mob && mob.getTarget() == player && Spells.clearLine(player, sl, player.getEyePosition(), enemy.getEyePosition()))
                    ParticleShapes.burst(sl, SILVER.color(0xFFE75060), enemy.getEyePosition(), 3, .15, .02);
            }
        }
    }
}
