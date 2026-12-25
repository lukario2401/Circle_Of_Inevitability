package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Likeness;
import net.lukario.circleofinevitability.combat.Offspring;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Implanted;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Chaos Primogenitor, Proliferate: everything of theirs is there twice for 30 seconds, and every seed leaps to one more enemy. A twin is as
 * strong as the one it comes from and has its wounds. It takes no place among the children or in the Cradle, eats nothing, gives no
 * Life when it falls, drops nothing, and has no twin of its own. How something becomes two is the list WAYS: a creature whose body is
 * special (a summon under a model) adds its own with addWay.
 */
final class PrimogenitorTwins {

    static final int LASTS = 600;
    /** A seed finds one more host this near to its own. */
    static final double SEED_LEAPS = 16;
    private static final double BESIDE = 1;

    /** Children by another name, so that none of the rules for children are theirs. */
    private static final Offspring.Kind TWIN = Offspring.kind("chaos_primogenitor_twin")
            .born(1, LASTS).takes(1, 1).weaker(0)
            .every(100, PrimogenitorTwins::shown)
            .onGrown((twin, sl) -> Offspring.letGo(twin))                           // 30 seconds old: its time is up
            .register();

    // =========================
    // How something becomes two
    // =========================

    @FunctionalInterface
    interface Divides {
        /** Another of it at that place, serving the same one for so long; null: it cannot. Its look is included. */
        @Nullable Mob twin(LivingEntity caster, Mob one, ServerLevel sl, Vec3 at, int ticks);
    }

    private record Way(Predicate<Mob> fits, Divides divides) {}

    /** The first that fits. */
    private static final List<Way> WAYS = new ArrayList<>(List.of(
            new Way(one -> one instanceof PrimogenitorBlood.Figure, PrimogenitorTwins::ofBlood),
            new Way(one -> !PrimogenitorSummons.kindOf(one).isEmpty(), (caster, one, sl, at, ticks) -> PrimogenitorSummons.twin(one, caster, ticks, sl)),
            new Way(one -> PrimogenitorReality.matterOf(one) != null, (caster, one, sl, at, ticks) -> PrimogenitorReality.twinOf(one, sl, at, ticks)),
            new Way(one -> thornling(one) != null, PrimogenitorTwins::ofThornling),
            new Way(one -> true, PrimogenitorTwins::ofCreature)));

    /** One more way, asked before the others: once, in setUp or a static block. */
    static void addWay(Predicate<Mob> fits, Divides divides) { WAYS.addFirst(new Way(fits, divides)); }

    /** Blood that stands: one more red double. (Whose wound the first one came from does not matter to it: it fights whoever its master fights.) */
    private static @Nullable Mob ofBlood(LivingEntity caster, Mob one, ServerLevel sl, Vec3 at, int ticks) {
        PrimogenitorBlood.Figure figure = new PrimogenitorBlood.Figure(sl, caster, null);
        figure.snapTo(at.x, at.y, at.z, one.getYRot(), 0);
        if (!sl.addFreshEntity(figure)) return null;
        if (!Marionette.summon(figure, caster, ticks)) {
            figure.discard();
            return null;
        }
        BeyonderMobs.clear(figure);
        figure.setHealth(one.getHealth());
        PrimogenitorFx.bloodFigure(figure, sl, ticks, true);
        return figure;
    }

    private static Offspring.@Nullable Child thornling(Mob one) {
        return Offspring.get(one) instanceof Offspring.Child child && PrimogenitorChildren.isThornling(child) ? child : null;
    }

    private static @Nullable Mob ofThornling(LivingEntity caster, Mob one, ServerLevel sl, Vec3 at, int ticks) {
        float damage = (float) one.getAttributeValue(Attributes.ATTACK_DAMAGE);
        Mob twin = Offspring.born(caster, EntityTypes.WOLF, one.getMaxHealth(), damage, PrimogenitorChildren.THORNLING, sl, at, TWIN);
        if (twin == null) return null;
        twin.setSilent(true);
        Physique.keep(twin, Attributes.MOVEMENT_SPEED, Physique.id("chaos_primogenitor_twin_quick"), PrimogenitorChildren.THORNLING_QUICK, Operation.ADD_MULTIPLIED_BASE, true);
        return asBig(twin, one);
    }

    /** Any creature: what it is, what it wears, its Pathway, its face. */
    private static @Nullable Mob ofCreature(LivingEntity caster, Mob one, ServerLevel sl, Vec3 at, int ticks) {
        Mob twin = Offspring.born(caster, one, sl, at, TWIN);
        if (twin == null) return null;
        asBig(twin, one);
        if (Likeness.faceOf(one) instanceof LivingEntity face && model(caster) instanceof ServerPlayer model) wearFace(twin, face, model);
        if (PrimogenitorBlood.spirits(caster).contains(one)) PrimogenitorFx.corpseRises(twin, sl, ticks);
        return twin;
    }

    private static Mob asBig(Mob twin, Mob one) {
        double size = one.getAttributeValue(Attributes.SCALE) / Math.max(0.01, twin.getAttributeValue(Attributes.SCALE));
        Physique.keep(twin, Attributes.SCALE, Physique.id("chaos_primogenitor_twin_size"), size - 1, Operation.ADD_MULTIPLIED_TOTAL, Math.abs(size - 1) > 0.01);
        twin.setHealth(Math.min(twin.getMaxHealth(), one.getHealth()));
        return twin;
    }

    /** A likeness is made after somebody who is here. */
    private static @Nullable ServerPlayer model(LivingEntity caster) {
        return caster instanceof ServerPlayer player ? player : caster.level().getNearestPlayer(caster, 128) instanceof ServerPlayer near ? near : null;
    }

    private static void wearFace(Mob twin, LivingEntity face, ServerPlayer model) {
        LivingEntity its = Likeness.wear(twin, model);
        if (its == null) return;
        twin.setSilent(true);
        its.setComponent(DataComponents.PROFILE, face.get(DataComponents.PROFILE));
        its.setCustomName(face.getCustomName());
        for (EquipmentSlot slot : EquipmentSlot.values()) its.setItemSlot(slot, face.getItemBySlot(slot).copy());
        var size = its.getAttribute(Attributes.SCALE);
        if (size != null) size.setBaseValue(face.getAttributeValue(Attributes.SCALE));
    }

    private static void shown(Offspring.Child twin, ServerLevel sl) {
        Mob body = twin.body();
        if (body == null) return;
        if (!PrimogenitorChildren.isThornling(twin)) {
            PrimogenitorFx.sprig(body, sl);
            return;
        }
        HiddenBody.hide(body, 130);
        PrimogenitorFx.thornling(body, sl, 110);
    }

    // =========================
    // All of theirs at once
    // =========================

    /** The twin of each one that has one now. */
    private static final Map<UUID, Mob> TWINS = new HashMap<>();

    static boolean isTwin(@Nullable Mob one) { return one != null && TWINS.containsValue(one); }

    /** Everything of theirs within so many blocks that has no twin yet gets one. How many there are more. */
    static int divideAll(LivingEntity caster, ServerLevel sl, double radius) {
        TWINS.values().removeIf(twin -> twin.isRemoved() || !twin.isAlive());
        List<Mob> all = new ArrayList<>(PrimogenitorChildren.of(caster));
        all.addAll(PrimogenitorBlood.spirits(caster));
        all.addAll(PrimogenitorSummons.of(caster));
        all.addAll(PrimogenitorReality.giants(caster));
        int more = 0;
        for (Mob one : all) {
            if (isTwin(one) || TWINS.containsKey(one.getUUID()) || one.level() != sl || one.distanceTo(caster) > radius) continue;
            Mob twin = divide(caster, one, sl);
            if (twin == null) continue;
            TWINS.put(one.getUUID(), twin);
            PrimogenitorFxHighest.twin(one, twin, sl);
            more++;
        }
        return more;
    }

    private static @Nullable Mob divide(LivingEntity caster, Mob one, ServerLevel sl) {
        Vec3 beside = Spells.freeSpotNear(one, sl, one.position(), Spells.rightOf(one), one.getBbWidth() + BESIDE);
        for (Way way : WAYS) if (way.fits.test(one)) return way.divides.twin(caster, one, sl, beside == null ? one.position() : beside, LASTS);
        return null;
    }

    /** Every seed of theirs near them leaps to one more enemy, as old as it is. How many did. */
    static int seedsLeap(LivingEntity caster, ServerLevel sl, double radius) {
        int leapt = 0;
        for (Implanted seed : PrimogenitorSeeds.of(caster)) {
            LivingEntity host = seed.host();
            if (host.level() != sl || host.distanceTo(caster) > radius) continue;
            List<LivingEntity> near = new ArrayList<>(Spells.enemiesAround(caster, sl, host.position(), SEED_LEAPS));
            near.removeIf(next -> next == host || !PrimogenitorSeeds.lacks(caster, next).isEmpty());
            LivingEntity next = Spells.nearest(near, host.position());
            Implanted more = next == null ? null : PrimogenitorSeeds.plant(caster, next);
            if (more == null) continue;
            PrimogenitorSeeds.pass(more, age(caster, seed));
            PrimogenitorFx.seedLeaps(host.getBoundingBox().getCenter(), next, sl);
            leapt++;
        }
        return leapt;
    }

    /** How far a seed has grown: a ripe one ripens again, and is not born at once. */
    private static int age(LivingEntity caster, Implanted seed) {
        int full = PrimogenitorSeeds.SPROUT + PrimogenitorSeeds.RIPE;
        if (seed.isRipe()) return full;
        double pace = PrimogenitorLands.isGround(caster, seed.host().position()) ? PrimogenitorSeeds.GROUND_GROWS : 1;
        return (int) Math.clamp(full + PrimogenitorSeeds.BORN - PrimogenitorSeeds.secondsLeft(seed) * 20 * pace, 0, full);
    }

    /** They leave: the twins go with the ones they came from (Offspring and Marionette see to it). */
    static void stops() { TWINS.clear(); }

    private PrimogenitorTwins() {}
}
