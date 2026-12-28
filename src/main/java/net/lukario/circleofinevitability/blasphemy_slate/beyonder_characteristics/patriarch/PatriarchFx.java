package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** How the keys show: the models of the Pathway, played once. */
final class PatriarchFx {

    private PatriarchFx() {}

    static void at(ServerLevel sl, String model, Vec3 spot, float yaw, int ticks) {
        PatriarchModels.Entry entry = PatriarchModels.entry(model);
        if (entry != null) ParticleShapes.model(sl, entry.fx().glow().lifetime(ticks).fade(3, 6), spot, yaw, 0f, 0f);
    }

    /** On a creature, 'up' of its height above its feet. */
    static void on(ServerLevel sl, String model, LivingEntity one, double up, int ticks) {
        PatriarchModels.Entry entry = PatriarchModels.entry(model);
        if (entry != null) ParticleShapes.modelOn(sl, entry.fx().glow().lifetime(ticks).fade(3, 6), one, new Vec3(0, one.getBbHeight() * up, 0), 0f, 0f, 0f);
    }
}
