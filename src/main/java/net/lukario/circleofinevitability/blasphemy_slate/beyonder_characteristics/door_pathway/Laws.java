package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.SealsFx.Away;
import net.lukario.circleofinevitability.combat.Absence;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.menu.GrowthList;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Nocturnality;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.EnumMap;
import java.util.Map;

/**
 * Seal Away, a law of the world: within 48 blocks it holds for nobody, whoever sealed it included. Each is one combat/Absence.Law. One more law:
 * a constant in SealsFx.Away whose id begins with law_, and one put(...) here.
 */
final class Laws {

    static final double RADIUS = 48, SINKS = 1.1, HANGS = 1.5;
    static final int LASTS = 600;
    private static final Identifier WEIGHTLESS = Identifier.fromNamespaceAndPath("circle_of_inevitability", "door_law_falling");
    private static final Map<Away, Absence.Law> LAWS = new EnumMap<>(Away.class);

    static {
        put(Away.FIRE, law(Away.FIRE)
                .weighs((gone, blow) -> blow.source().is(DamageTypeTags.IS_FIRE) ? 0 : 1)
                .onTick((gone, one) -> { if (one.isOnFire()) one.clearFire(); })
                .onBlock((gone, pos, state) -> {
                    if (state.getBlock() instanceof BaseFireBlock)
                        Later.run(gone.sl(), 1, () -> { if (gone.sl().getBlockState(pos).getBlock() instanceof BaseFireBlock) gone.sl().removeBlock(pos, false); });
                }));
        put(Away.FALLING, law(Away.FALLING)
                .weighs((gone, blow) -> blow.source().is(DamageTypeTags.IS_FALL) ? 0 : 1)
                .onTick((gone, one) -> hangs(one))
                .onLeave((gone, one) -> weight(one, true)));
        put(Away.HEALING, law(Away.HEALING).noHealing());
        put(Away.EXPLOSIONS, law(Away.EXPLOSIONS).stopsBlast((gone, blast) -> {
            Vec3 at = blast.center();
            gone.sl().sendParticles(ParticleTypes.POOF, at.x, at.y + .5, at.z, 12, .4, .4, .4, .02);
            gone.sl().playSound(null, at.x, at.y, at.z, SoundEvents.FIRE_EXTINGUISH, net.minecraft.sounds.SoundSource.PLAYERS, .8f, .7f);
            return true;
        }));
        put(Away.FLIGHT, law(Away.FLIGHT)
                .onShot((gone, shot) -> {
                    if (gone.covers(shot.level(), shot.position()) && shot.getDeltaMovement().y > -SINKS && shot.getDeltaMovement().lengthSqr() > .01) {
                        shot.setDeltaMovement(shot.getDeltaMovement().multiply(.3, 0, .3).add(0, -SINKS, 0));
                        shot.hurtMarked = true;
                    }
                })
                .denies((gone, one, effect) -> effect.is(MobEffects.LEVITATION) || effect.is(MobEffects.SLOW_FALLING))
                .onTick((gone, one) -> sinks(one)));
        put(Away.DAYLIGHT, law(Away.DAYLIGHT)
                .onBeat((gone, one) -> { if (one instanceof ServerPlayer player) Nocturnality.showNight(player); })
                .onLeave((gone, one) -> { if (one instanceof ServerPlayer player) Nocturnality.showTrueSky(player); }));
    }

    private Laws() {}

    private static void put(Away what, Absence.Law law) { LAWS.put(what, law.onEnd((gone, why) -> SealsFx.lawBack(Eyes.all(gone.sl()), gone.centre(), gone.radius(), tag(what, gone.owner())))); }

    private static Absence.Law law(Away what) { return Absence.law("door_" + what.id).forEverybody(); }

    private static String tag(Away what, LivingEntity owner) { return Space.tag(what.id, owner); }

    static String says(Away law) {
        return switch (law) {
            case FIRE -> "Nothing burns, and lava only glows.";
            case FALLING -> "Nobody falls: whoever steps off an edge hangs there.";
            case HEALING -> "Nobody gets health back.";
            case EXPLOSIONS -> "Creepers, TNT and every blast only puff.";
            case FLIGHT -> "Arrows, wings and everything else in the air comes down.";
            case DAYLIGHT -> "A star can be sealed as well: it is night.";
            default -> "";
        };
    }

    /** It is gone here once the padlock has shut. */
    static void seals(LivingEntity you, ServerLevel sl, Away law, Vec3 at) {
        int ticks = DoorPathway.grownTime(you, 1, LASTS);
        SealsFx.lawGone(Eyes.all(sl), at, RADIUS, law, ticks + SealsFx.LOCKED, tag(law, you));
        SealsFx.sealAway(Eyes.all(sl), you.getEyePosition().add(you.getLookAngle().scale(3.5)), you.getEyePosition(), law, 1f);
        Later.run(sl, SealsFx.LOCKED, () -> {
            if (!you.isAlive()) return;
            Absence.at(LAWS.get(law), you, sl, at, RADIUS, ticks);
            if (law == Away.DAYLIGHT) Nocturnality.forceNight(sl, at, RADIUS, ticks);
        });
    }

    static GrowthList.Numbers atOnce() { return GrowthList.from(1, 1, 2); }

    static boolean isGone(Away law, LivingEntity one) { return Absence.isMissing(LAWS.get(law), one); }

    /** Nothing under their feet, and no weight: they hang. Near the ground everything is as always, or a jump would never end. */
    private static void hangs(LivingEntity one) {
        one.fallDistance = 0;
        boolean hangs = !one.onGround() && !one.isInWater() && !one.isPassenger() && one.getDeltaMovement().y <= 0 && !grounded(one);
        weight(one, !hangs);
        if (!hangs || one.getDeltaMovement().y == 0) return;
        one.setDeltaMovement(one.getDeltaMovement().multiply(1, 0, 1));
        one.hurtMarked = true;
    }

    private static boolean grounded(LivingEntity one) {
        Vec3 feet = one.position();
        return one.level().clip(new ClipContext(feet, feet.add(0, -HANGS, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, one)).getType() != HitResult.Type.MISS;
    }

    private static void weight(LivingEntity one, boolean has) {
        var gravity = one.getAttribute(Attributes.GRAVITY);
        if (gravity == null || has != gravity.hasModifier(WEIGHTLESS)) return;
        if (has) gravity.removeModifier(WEIGHTLESS);
        else gravity.addTransientModifier(new AttributeModifier(WEIGHTLESS, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    /** Whatever holds it up in the air no longer does. */
    private static void sinks(LivingEntity one) {
        if (one.onGround()) return;
        boolean flies = one.isFallFlying() || one.isNoGravity() || one.hasEffect(MobEffects.LEVITATION) || one.hasEffect(MobEffects.SLOW_FALLING)
                || one instanceof Mob mob && (mob.getNavigation() instanceof FlyingPathNavigation || FLIERS.contains(mob.getType()));
        if (one instanceof ServerPlayer player) {
            if (player.isFallFlying()) player.stopFallFlying();
            if (player.getAbilities().flying) {
                flies = true;
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
            }
        }
        if (!flies) return;
        one.removeEffect(MobEffects.LEVITATION);
        one.removeEffect(MobEffects.SLOW_FALLING);
        one.setDeltaMovement(one.getDeltaMovement().x * .4, -.7, one.getDeltaMovement().z * .4);
        one.hurtMarked = true;
    }

    private static final java.util.Set<net.minecraft.world.entity.EntityType<?>> FLIERS = java.util.Set.of(net.minecraft.world.entity.EntityTypes.GHAST, net.minecraft.world.entity.EntityTypes.PHANTOM,
            net.minecraft.world.entity.EntityTypes.BLAZE, net.minecraft.world.entity.EntityTypes.BAT, net.minecraft.world.entity.EntityTypes.VEX, net.minecraft.world.entity.EntityTypes.WITHER);
}
