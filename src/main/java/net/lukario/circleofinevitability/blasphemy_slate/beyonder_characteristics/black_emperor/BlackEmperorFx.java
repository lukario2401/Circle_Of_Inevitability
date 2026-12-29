package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** How the Black Emperor's models are played: standing somewhere, on somebody, or only for one player's eyes. */
final class BlackEmperorFx {

    private BlackEmperorFx() {}

    /** Every frame of a model, one after another, over 'ticks'. */
    static ModelFx run(String model, int ticks) {
        BlackEmperorModels.Entry entry = BlackEmperorModels.entry(model);
        ModelFx fx = BlackEmperorModels.of(model).glow().lifetime(ticks).fade(2, 4);
        int last = entry.frames() - 1;
        for (int k = 0; last > 0 && k <= last; k++) fx = fx.key(k * Math.max(1, ticks - 4) / last, ModelFx.pose().frame(k));
        return fx;
    }

    /** One frame of a model. */
    static ModelFx still(String model, int frame, int ticks) {
        return BlackEmperorModels.of(model).glow().lifetime(ticks).fade(2, 3).key(0, ModelFx.pose().frame(frame));
    }

    static void at(ServerLevel sl, ModelFx fx, Vec3 spot, float yaw) {
        ParticleShapes.model(sl, fx, spot, yaw, 0f, 0f);
    }

    /** On somebody, 'above' blocks over their head (less than 0: in front of the body), its front towards 'towards'. */
    static void on(ServerLevel sl, ModelFx fx, LivingEntity one, double above, Entity towards) {
        ParticleShapes.modelOn(sl, fx, one, new Vec3(0, one.getBbHeight() + above, 0), facing(one, towards), 0f, 0f);
    }

    /** Around somebody's body, 'above' blocks over their feet: whoever it is around does not have it in their face in first person. */
    static void around(ServerLevel sl, ModelFx fx, LivingEntity one, double above) {
        ParticleShapes.modelOn(sl, fx.unseenByWearer(), one, new Vec3(0, above, 0), one.getYRot(), 0f, 0f);
    }

    /** On somebody, and nobody but this player sees it. */
    static void onFor(ServerPlayer viewer, ModelFx fx, LivingEntity one, double above) {
        ParticleShapes.modelOnFor(viewer, fx, one, new Vec3(0, one.getBbHeight() + above, 0), facing(one, viewer), 0f, 0f);
    }

    /** The yaw that turns a model on 'one' towards 'viewer'. */
    static float facing(Entity one, Entity viewer) {
        Vec3 way = viewer == null || viewer == one ? one.getLookAngle() : viewer.position().subtract(one.position());
        return way.horizontalDistanceSqr() < 1e-6 ? one.getYRot() : Spells.yawOf(way);
    }

    /** A page is turned: the sound and the sign of a rule read another way. */
    static void page(ServerLevel sl, LivingEntity one) {
        on(sl, run("page_turns", 14), one, .3, null);
        Spells.sound(sl, one.position(), SoundEvents.BOOK_PAGE_TURN, 1f, 1f);
    }
}
