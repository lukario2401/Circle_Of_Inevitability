package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.EdgeGuard;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniquenesses;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Clown Body (Sequence 8): a clown's balance. The wearer is faster (a transient speed modifier, gone the second the
 * power stops), takes no fall damage, and is never knocked off an edge: a knockback that would carry them over a drop
 * deeper than EDGE_DROP blocks does not move them at all (EdgeGuard). Only knockback from blows counts (the vanilla
 * knockback call); a blast that throws them is not stopped.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FoolClownBody extends FoolPassive {
    public static final int SEQUENCE = 8;
    /** Extra movement speed, a share of the base speed. */
    public static final double SPEED = .2;
    /** A drop deeper than this many blocks is an edge. */
    public static final int EDGE_DROP = 2;
    /** How far a knockback of strength 1 carries someone, in blocks (a plain hit is about 0.4). */
    public static final double REACH_PER_STRENGTH = 3;
    /** The shortest and longest stretch checked for an edge. */
    public static final double MIN_REACH = 1, MAX_REACH = 6;

    static final Identifier SPEED_ID = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "fool_clown_body_speed");

    FoolClownBody() {
        super(SEQUENCE);
    }

    @Override
    public Component describe() {
        return Component.literal("Clown Body: " + Math.round(SPEED * 100) + "% faster, no fall damage, and no blow can knock you off an edge.");
    }

    @Override
    public void second(Wielder w) {
        var speed = w.player().getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null)
            speed.addOrUpdateTransientModifier(new AttributeModifier(SPEED_ID, SPEED, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }

    @Override
    public void idle(Wielder w) {
        var speed = w.player().getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(SPEED_ID);
    }

    @Override
    public boolean landed(Wielder w, double distance) {
        w.reveal(this);
        return true;                                                                  // a clown always lands on their feet
    }

    /** True while Clown Body works for this player (worn, and at its level). */
    public static boolean active(ServerPlayer player) {
        for (var boon : Uniquenesses.boons(player)) if (boon.getValue() instanceof FoolClownBody) return true;
        return false;
    }

    /**
     * True when a knockback of 'strength' (the vanilla knockback's ratios: it pushes away from (ratioX, ratioZ)) would
     * carry 'player', standing on the ground, off an edge. A player already in the air or in water is left alone.
     */
    public static boolean keepsFooting(ServerPlayer player, double strength, double ratioX, double ratioZ) {
        if (!player.onGround() || player.isInWater() || strength <= 0) return false;
        double reach = Math.clamp(strength * REACH_PER_STRENGTH, MIN_REACH, MAX_REACH);
        return EdgeGuard.wouldFallOff(player, new Vec3(-ratioX, 0, -ratioZ), reach, EDGE_DROP);
    }

    @SubscribeEvent
    public static boolean onFoolClownKnockback(LivingKnockBackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)) return false;
        if (!active(player) || !keepsFooting(player, event.getStrength(), event.getRatioX(), event.getRatioZ())) return false;
        level.sendParticles(ParticleTypes.POOF, player.getX(), player.getY() + .1, player.getZ(), 4, .25, .05, .25, .01);
        return true;                                                                  // they sway and stay
    }
}
