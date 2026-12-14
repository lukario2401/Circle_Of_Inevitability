package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemptionFx;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;

/**
 * Death Foretold: in mode 'mode' (the End, the future) every creature the wielder kills passes its end on. A line of
 * fate leaps from it to the nearest other foe within 'radius' blocks, which takes 'share' of its maximum health as the
 * wielder's magic (players and bosses at most 'cap'). If that kills it too, the line leaps on, up to 'hops' times.
 */
public final class DeathForetoldBoon implements UniquenessBoon {
    private final int mode, hops;
    private final float share, cap;
    private final double radius;

    public DeathForetoldBoon(int mode, double radius, float share, float cap, int hops) {
        this.mode = mode;
        this.radius = radius;
        this.share = share;
        this.cap = cap;
        this.hops = Math.max(1, hops);
    }

    public int mode() { return mode; }

    @Override
    public Component describe() {
        return Component.literal("Death Foretold: each creature you kill passes its end on: a line of fate leaps to the nearest foe within "
                + (int) radius + " blocks and takes " + Math.round(share * 100) + "% of its health (players and bosses "
                + NightTendrilsBoon.hearts(cap) + " hearts). A kill leaps on, up to " + hops + " times.");
    }

    @Override
    public void killed(Wielder w, LivingEntity victim) {
        if (w.corruptionLevel() != mode) return;
        leap(w, w.level(), w.player(), victim, hops);
    }

    private void leap(Wielder w, ServerLevel level, ServerPlayer player, LivingEntity from, int left) {
        if (left <= 0 || !player.isAlive()) return;
        Vec3 at = from.position().add(0, from.getBbHeight() * .5, 0);
        LivingEntity next = level.getEntitiesOfClass(LivingEntity.class, from.getBoundingBox().inflate(radius),
                        e -> e != player && e != from && e.isAlive() && e.distanceToSqr(from) <= radius * radius && PentUpPowerBoon.foe(player, e))
                .stream().min(Comparator.<LivingEntity>comparingDouble(e -> e.distanceToSqr(from)).thenComparingInt(Entity::getId)).orElse(null);
        if (next == null) return;
        Vec3 to = next.position().add(0, next.getBbHeight() * .5, 0);
        AngelOfRedemptionFx.fateLine(level, at, to, .18f, AngelOfRedemptionFx.TULIP_CRIMSON, 14);
        AngelOfRedemptionFx.sound(level, to, "the_end", .8f, 1.1f);
        Later.run(level, 4, () -> {
            if (!next.isAlive() || !player.isAlive()) return;
            float damage = next.getMaxHealth() * share;
            if (next instanceof Player || next instanceof WitherBoss || next instanceof EnderDragon) damage = Math.min(damage, cap);
            next.invulnerableTime = 0;
            next.hurtServer(level, level.damageSources().indirectMagic(player, player), damage);
            AngelOfRedemptionFx.cracks(level, to, AngelOfRedemptionFx.TULIP_CRIMSON, 8, .4);
            w.reveal(this);
            if (!next.isAlive()) leap(w, level, player, next, left - 1);
        });
    }
}
