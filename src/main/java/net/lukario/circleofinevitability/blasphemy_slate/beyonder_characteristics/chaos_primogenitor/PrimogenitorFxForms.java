package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * The Mythical Forms of the Chaos Primogenitor Pathway: the Unfinished Mother (4), the Divine Mother (3), the Supreme (2), the Valley God (1), the Chaos Primogenitor (0). PrimogenitorForms only calls these.
 */
final class PrimogenitorFxForms {

    // =========================
    // All forms
    // =========================

    /** They become it. */
    static void becomes(LivingEntity caster, ServerLevel sl, int sequence) {}

    /** What they are now: every tick while it lasts. Their own body is hidden. It moves, breathes, walks or flies as they do. */
    static void form(LivingEntity caster, ServerLevel sl, int sequence, int age) {}

    /** It lets them go. */
    static void formEnds(LivingEntity caster, ServerLevel sl, int sequence) {}

    /** Unfinished and Divine Mother: a seed falls from the nests on an enemy. */
    static void seedFalls(LivingEntity caster, LivingEntity target, ServerLevel sl) {}

    private PrimogenitorFxForms() {}
}
