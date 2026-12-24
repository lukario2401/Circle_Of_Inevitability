package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/** Looks and sounds of key 7 and Sequence 0 of the Tail Devourer Pathway. The abilities only call these. */
final class TailDevourerFxHighest {
    private TailDevourerFxHighest() {}

    /** Rule ids as in TailDevourerRules. */
    static void ruleEaten(LivingEntity caster, ServerLevel sl, Vec3 at, double radius, String rule, int rgb) {
    }

    /** Eaten from one alone. */
    static void ruleTaken(LivingEntity caster, LivingEntity target, ServerLevel sl, String rule, int rgb) {
    }

    /** Every second while it is gone. */
    static void ruleMissing(ServerLevel sl, Vec3 at, double radius, String rule, int rgb) {
    }

    static void ruleReturns(ServerLevel sl, Vec3 at, String rule, int rgb) {
    }

    /** Served back, once. */
    static void ruleServed(LivingEntity caster, ServerLevel sl, Vec3 at, String rule, int rgb) {
    }

    static void vortexOpens(LivingEntity caster, ServerLevel sl, int ticks) {
    }

    /** Every tick: a cone toward the mouth. */
    static void vortex(LivingEntity caster, ServerLevel sl, double reach) {
    }

    static void vortexShuts(LivingEntity caster, ServerLevel sl) {
    }

    /** Devour the Place: a ring of teeth, closing. */
    static void teethClose(ServerLevel sl, Vec3 at, double radius, int ticks) {
    }

    static void placeGone(ServerLevel sl, Vec3 at, double radius) {
    }

    static void juicesPour(LivingEntity caster, ServerLevel sl, Vec3 at, double radius, int ticks) {
    }

    /** Every half second. */
    static void juices(ServerLevel sl, Vec3 at, double radius) {
    }

    static void dissolved(LivingEntity one, ServerLevel sl) {
    }

    static void ownMind(LivingEntity caster, ServerLevel sl, int ticks) {
    }

    static void convergence(LivingEntity caster, ServerLevel sl, Vec3 at, double radius, int ticks) {
    }

    /** Now and then: a line from it to the middle. */
    static void drawn(LivingEntity one, ServerLevel sl, Vec3 at) {
    }

    static void hungerFalls(LivingEntity caster, ServerLevel sl, double radius, int ticks) {
    }

    /** It starves, and the caster is fed. */
    static void starves(LivingEntity one, LivingEntity caster, ServerLevel sl) {
    }

    /** A ring that turns and eats itself. */
    static void ownTail(LivingEntity caster, ServerLevel sl, int ticks) {
    }

    static void ownTailBursts(LivingEntity caster, ServerLevel sl, int piece) {
    }

    static void anew(LivingEntity caster, ServerLevel sl) {
    }

    /** The sky becomes a mouth. */
    static void layerOpens(LivingEntity caster, ServerLevel sl, Vec3 at, double radius, int ticks) {
    }

    /** 1 to 6: seen by all inside before it is eaten. */
    static void courseNext(ServerLevel sl, Vec3 at, double radius, int course) {
    }

    static void course(LivingEntity caster, ServerLevel sl, Vec3 at, double radius, int course) {
    }

    static void layerShuts(ServerLevel sl, Vec3 at) {
    }
}
