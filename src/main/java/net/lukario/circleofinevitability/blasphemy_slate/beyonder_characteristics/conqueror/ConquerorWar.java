package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.conqueror;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pathway_fx.ConquerorFx;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel.Result;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The War Bishop (Sequence 3), wheel 5 (War):
 *
 *   Sacrifice to the Essence of War  a War Bishop offers a sacrifice to war itself and borrows its strength: for a
 *                                    minute you and your allies near fight harder, and the Weather wheel (Weather
 *                                    Warlock, Sequence 2) opens to you a Sequence early. It has a wait of its own, and
 *                                    the offering is experience (none in creative).
 */
public final class ConquerorWar {

    static final int BISHOP = 3;

    static final int SACRIFICE_COST = 15000;
    static final int SACRIFICE_LEVELS = 10;                 // experience levels offered
    static final int SACRIFICE_TICKS = 20 * 60;
    static final int SACRIFICE_WAIT = 20 * 60 * 5;          // from the offering until the next one is accepted
    static final double SACRIFICE_ALLY_RANGE = 16;
    static final String SACRIFICE_UNTIL = "conqueror_sacrifice_until", SACRIFICE_READY = "conqueror_sacrifice_ready";

    private ConquerorWar() {}

    /** True while the Essence of War lends its strength (and the Weather wheel is open). */
    public static boolean sacrificing(Player player) {
        return player.getPersistentData().getLongOr(SACRIFICE_UNTIL, 0L) > player.level().getGameTime();
    }

    /** The Sequence the Weather wheel counts this player as: Weather Warlock (2) while the sacrifice lasts. */
    static int weatherSequence(Player player) {
        return sacrificing(player) ? 2 : 10;
    }

    static Result sacrifice(ServerPlayer player, ServerLevel sl) {
        long now = sl.getGameTime();
        long ready = player.getPersistentData().getLongOr(SACRIFICE_READY, 0L);
        if (ready - now > SACRIFICE_WAIT + 20) ready = 0;          // a clock from another world
        if (ready > now) {
            player.sendOverlayMessage(Component.literal("War has not yet consumed your last offering: "
                    + (int) Math.ceil((ready - now) / 20.0) + "s."));
            return Result.REFUSED;
        }
        boolean free = player.getAbilities().instabuild;          // creative
        if (!free && player.experienceLevel < SACRIFICE_LEVELS) {
            player.sendOverlayMessage(Component.literal("War wants an offering of " + SACRIFICE_LEVELS + " levels of experience."));
            return Result.REFUSED;
        }
        if (!free) player.giveExperienceLevels(-SACRIFICE_LEVELS);
        player.getPersistentData().putLong(SACRIFICE_UNTIL, now + SACRIFICE_TICKS);
        player.getPersistentData().putLong(SACRIFICE_READY, now + SACRIFICE_WAIT);

        player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, SACRIFICE_TICKS, 1));
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, SACRIFICE_TICKS, 0));
        for (LivingEntity ally : Spells.alliesAround(player, sl, player.position(), SACRIFICE_ALLY_RANGE)) {
            if (ally == player) continue;
            ally.addEffect(new MobEffectInstance(MobEffects.STRENGTH, SACRIFICE_TICKS, 0));
            ally.addEffect(new MobEffectInstance(MobEffects.SPEED, SACRIFICE_TICKS, 0));
            SpellFx.risingRings(sl, ally.position(), 0.7, 1.8, 2, 0xC0C01A28);
        }
        SpellFx.risingRings(sl, player.position(), 1.2, 2.6, 4, 0xD0C01A28);
        SpellFx.shockRing(sl, player.position().add(0, 0.1, 0), SACRIFICE_ALLY_RANGE, 0xA0C01A28, 16, 0);
        ConquerorLooks.say(sl, player.position(), "sacrifice", 1.5f, 1f);
        ParticleShapes.model(sl, ConquerorFx.WAR_SIGIL.scale(7f).color(0xFFFF6060).lifetime(70).fade(0, 30).spin(1.5f)
                        .key(0, ModelFx.pose().scale(0.1f).alpha(0f)).key(14, ModelFx.pose().scale(1f).alpha(0.95f), ModelFx.Ease.OUT),
                player.position().add(0, 0.06, 0), player.getYRot(), 0f, 0f);
        ParticleShapes.burst(sl, ConquerorLooks.WAR_MOTE, player.position().add(0, 1, 0), 40, 0.05, 0.25);
        ConquerorLooks.pillar(sl, player.position(), 3.5, 1.2, ConquerorLooks.FLAME);
        player.sendOverlayMessage(Component.literal("The Essence of War accepts your offering. The Weather wheel is open for "
                + SACRIFICE_TICKS / 20 + "s."));
        emblem(player, sl, now + SACRIFICE_TICKS);
        return Result.DONE;
    }

    /** Crimson embers rise round you while war's strength is in you. */
    private static void emblem(ServerPlayer player, ServerLevel sl, long until) {
        if (!Spells.casterStillHere(player, sl) || player.getPersistentData().getLongOr(SACRIFICE_UNTIL, 0L) != until
                || sl.getGameTime() >= until) {
            return;
        }
        Vec3 c = player.position();
        for (int i = 0; i < 3; i++) {
            double a = (sl.getGameTime() * 0.3 + i * Math.PI * 2 / 3);
            ParticleShapes.spawn(sl, ConquerorLooks.WAR_MOTE, new Vec3(c.x + Math.cos(a) * 0.8, c.y + 0.3, c.z + Math.sin(a) * 0.8),
                    new Vec3(0, 0.04, 0));
        }
        sl.sendParticles(ParticleTypes.FLAME, c.x, c.y + 2.2, c.z, 1, 0.1, 0.05, 0.1, 0.005);
        Later.run(sl, 5, () -> emblem(player, sl, until));
    }

    static String sacrificeDescription(ServerPlayer player) {
        String base = "Offer " + SACRIFICE_LEVELS + " levels of experience to the Essence of War: for a minute you gain Strength "
                + "and Resistance, your allies near gain Strength and Speed, and the Weather wheel opens to you a Sequence early. "
                + "War takes one offering every five minutes.";
        if (player == null || !sacrificing(player)) return base;
        long left = player.getPersistentData().getLongOr(SACRIFICE_UNTIL, 0L) - player.level().getGameTime();
        return base + " Now: " + (int) Math.ceil(left / 20.0) + "s left.";
    }
}
