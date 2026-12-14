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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * The Twelve Hours: in mode 'mode' (the Beginning) up to 'hours' glowing hours turn round the wielder's waist, a clock
 * face anyone can see. A blow from a creature (not a fall, fire or the Circle's own damage) spends one: it lands at
 * 'share' of its strength with a clock's chime, and the one who struck is thrown back. One hour comes back every
 * 'regainSeconds'. The hours are full again each time the mode begins.
 */
public final class TwelveHoursBoon implements UniquenessBoon {
    public static final String HOURS = "twelve_hours";
    static final String CLOCK = "twelve_hours_clock";

    private final int mode, hours, regainSeconds;
    private final float share;
    private final double knockback;

    public TwelveHoursBoon(int mode, int hours, int regainSeconds, float share, double knockback) {
        this.mode = mode;
        this.hours = hours;
        this.regainSeconds = regainSeconds;
        this.share = share;
        this.knockback = knockback;
    }

    public int mode() { return mode; }

    @Override
    public Component describe() {
        return Component.literal("The Twelve Hours: " + hours + " glowing hours circle your waist. Each blow a creature lands "
                + "on you spends one: it hits at " + Math.round(share * 100) + "% and the attacker is thrown back. One hour "
                + "returns every " + regainSeconds + " s.");
    }

    private int left(Wielder w) {
        return w.state().getIntOr(HOURS, hours);
    }

    @Override
    public void turned(Wielder w, int from, int to) {
        if (to == mode) {
            w.state().putInt(HOURS, hours);
            w.state().putInt(CLOCK, 0);
        }
    }

    @Override
    public void second(Wielder w) {
        if (w.corruptionLevel() != mode) return;
        int left = left(w);
        if (left < hours) {
            int clock = w.state().getIntOr(CLOCK, 0) + 1;
            if (clock >= regainSeconds) {
                clock = 0;
                left++;
                w.state().putInt(HOURS, left);
                AngelOfRedemptionFx.soundFor(w.player(), "bead", .5f, 1.6f);
            }
            w.state().putInt(CLOCK, clock);
        }
        // The clock face, drawn four times a second so it turns smoothly.
        ServerLevel level = w.level();
        ServerPlayer player = w.player();
        int shown = left;
        for (int t = 0; t < 20; t += 5) {
            int delay = t;
            if (delay == 0) face(level, player, shown);
            else Later.run(level, delay, () -> {
                if (player.isAlive() && player.level() == level) face(level, player, shown);
            });
        }
    }

    /** 'shown' of twelve hour marks round the waist, turning with the game clock; the spent ones are dark. */
    private void face(ServerLevel level, ServerPlayer player, int shown) {
        Vec3 waist = player.position().add(0, player.getBbHeight() * .5, 0);
        double turn = level.getGameTime() * .06;
        for (int i = 0; i < hours; i++) {
            double a = turn + Math.PI * 2 * i / hours;
            Vec3 at = waist.add(Math.cos(a) * 1.05, 0, Math.sin(a) * 1.05);
            if (i < shown) ParticleShapes.spawn(level, AngelOfRedemptionFx.BEAD.color(AngelOfRedemptionFx.HOLY_GOLD), at);
            else if (i == shown) ParticleShapes.spawn(level, AngelOfRedemptionFx.MOTE, at);
        }
    }

    @Override
    public float taken(Wielder w, DamageSource source, float amount) {
        if (w.corruptionLevel() != mode || amount <= 0 || source.is(w.uniqueness().damageType())) return amount;
        Entity attacker = source.getEntity();
        if (attacker == null || attacker == w.player()) return amount;
        int left = left(w);
        if (left <= 0) return amount;
        left--;
        w.state().putInt(HOURS, left);
        ServerPlayer player = w.player();
        ServerLevel level = w.level();
        Vec3 chest = player.position().add(0, player.getBbHeight() * .6, 0);
        AngelOfRedemptionFx.sound(level, chest, "endure", .9f, 1.3f);
        AngelOfRedemptionFx.ripples(level, chest, AngelOfRedemptionFx.HOLY_GOLD, 2);
        AngelOfRedemptionFx.cracks(level, chest, AngelOfRedemptionFx.HOLY_GOLD, 6, .5);
        ParticleShapes.spawn(level, AngelOfRedemptionFx.CLOCK, player.position().add(0, player.getBbHeight() + .5, 0));
        if (attacker instanceof LivingEntity living && living.distanceToSqr(player) < 64) {
            Vec3 away = living.position().subtract(player.position()).multiply(1, 0, 1);
            if (away.lengthSqr() > 1e-4) {
                away = away.normalize().scale(knockback * (1 - living.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)));
                living.push(away.x, .3, away.z);
                living.hurtMarked = true;
            }
        }
        player.sendOverlayMessage(Component.literal("An hour takes the blow. " + left + " left.")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
        w.reveal(this);
        return amount * share;
    }
}
