package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

/**
 * The half of Decline (SecondLawDecline) that is about powers and fire, for whoever has a field of decay of their own: what
 * enemies conjure and call up wears away, and flames that have burned for three seconds go out. It gives no Rot and ages no
 * blocks.
 *
 *   Declining field = new Declining(caster, sl, (level, at) -> MyFx.crumbles(level, at));    // one for as long as it lasts
 *   field.second(24, 1);                                                                     // once a second, within 24 blocks
 *
 * It wears exactly as Decline does (a twentieth a second at strength 1, half in purifying light, a stronger Demoness's black
 * flame burns on). While the same caster has Decline itself open it does nothing, so nothing wears twice.
 */
public final class Declining {

    /** What it looks like. Decline has its own. */
    @FunctionalInterface
    public interface Look {
        /** A power, a summon or absorption hearts lost some of what they had. */
        void wears(ServerLevel sl, Vec3 at);

        /** Somebody stopped burning. */
        default void flameDies(ServerLevel sl, Vec3 at) { wears(sl, at); }

        /** A burning block went out. */
        default void fireDies(ServerLevel sl, Vec3 at) {}
    }

    private final SecondLawDecline.Field field;

    public Declining(LivingEntity caster, ServerLevel sl, Look look) {
        field = new SecondLawDecline.Field(caster, sl, 0, 0);
        field.look = look;
    }

    /** One second of it. 'strength' is the share of what Decline would take. */
    public void second(double radius, float strength) {
        LivingEntity caster = field.caster;
        ServerLevel sl = field.sl;
        if (strength <= 0f || SecondLawDecline.isOpen(caster) || !Spells.casterStillHere(caster, sl)) return;
        Set<LivingEntity> lights = SecondLawDecline.lightsNear(sl, caster.position(), radius + SecondLawDecline.LIGHT_REACH);
        for (LivingEntity one : Spells.enemiesAround(caster, sl, caster.position(), radius))
            if (one.isAlive()) SecondLawDecline.wear(field, one, SecondLawDecline.isLit(lights, one.position()) ? strength * SecondLawDecline.IN_LIGHT : strength);
        SecondLawDecline.wearFields(field, radius, lights, strength);
        SecondLawDecline.flamesGoOut(field, radius);
    }
}
