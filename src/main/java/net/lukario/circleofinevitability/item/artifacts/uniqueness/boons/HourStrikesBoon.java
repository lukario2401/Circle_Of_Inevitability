package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemptionFx;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * The Hour Strikes: in mode 'mode' (the Present), every 'everyNth' blow the wielder strikes by hand strikes the hour. A crimson clock
 * face opens under the one struck and every foe within 'radius' of it (the one struck too) takes 'share' of that blow
 * again as the wielder's magic and is thrown back. The last blow before it ticks, so it can be timed.
 */
public final class HourStrikesBoon implements UniquenessBoon {
    static final String COUNT = "hour_strikes_count";
    private static boolean striking;

    private final int mode, everyNth;
    private final float share;
    private final double radius;

    public HourStrikesBoon(int mode, int everyNth, float share, double radius) {
        this.mode = mode;
        this.everyNth = Math.max(2, everyNth);
        this.share = share;
        this.radius = radius;
    }

    public int mode() { return mode; }

    @Override
    public Component describe() {
        return Component.literal("The Hour Strikes: every " + everyNth + "th blow you strike by hand strikes the hour: every foe "
                + "within " + (int) radius + " blocks of it takes " + Math.round(share * 100) + "% of that blow again and is thrown back.");
    }

    @Override
    public float dealt(Wielder w, LivingEntity victim, DamageSource source, float amount) {
        ServerPlayer player = w.player();
        if (striking || amount <= 0 || source.getDirectEntity() != player || w.corruptionLevel() != mode) return amount;
        int count = w.state().getIntOr(COUNT, 0) + 1;
        w.state().putInt(COUNT, count % everyNth);
        if (count == everyNth - 1) AngelOfRedemptionFx.soundFor(player, "present_state", .6f, 1.5f);   // one more
        if (count < everyNth) return amount;
        ServerLevel level = w.level();
        float again = amount * share;
        Later.run(level, 2, () -> strike(w, level, player, victim, again));
        return amount;
    }

    private void strike(Wielder w, ServerLevel level, ServerPlayer player, LivingEntity victim, float again) {
        if (!player.isAlive() || player.level() != level) return;
        Vec3 at = victim.isAlive() ? victim.position() : player.position();
        AngelOfRedemptionFx.floor(level, AngelOfRedemptionFx.CIRCLE_OF_PLACE, at, radius, AngelOfRedemptionFx.TULIP_CRIMSON, 18, 8f, null);
        ParticleShapes.spawn(level, AngelOfRedemptionFx.CLOCK, at.add(0, victim.getBbHeight() + .6, 0));
        AngelOfRedemptionFx.sound(level, at, "it_is_inevitable", 1f, 1.1f);
        striking = true;
        try {
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(radius),
                    e -> e != player && e.isAlive() && e.distanceToSqr(at) <= radius * radius
                            && (e == victim || PentUpPowerBoon.foe(player, e)))) {
                e.invulnerableTime = 0;
                e.hurtServer(level, level.damageSources().indirectMagic(player, player), again);
                Vec3 away = e.position().subtract(player.position()).multiply(1, 0, 1);
                if (away.lengthSqr() > 1e-4) {
                    away = away.normalize().scale(.9 * (1 - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)));
                    e.push(away.x, .35, away.z);
                    e.hurtMarked = true;
                }
                AngelOfRedemptionFx.shards(level, e.position().add(0, e.getBbHeight() * .5, 0), AngelOfRedemptionFx.TULIP_CRIMSON, 6, .25);
            }
        } finally {
            striking = false;
        }
        player.sendOverlayMessage(Component.literal("The hour strikes.").withStyle(ChatFormatting.RED, ChatFormatting.ITALIC));
        w.reveal(this);
    }
}
