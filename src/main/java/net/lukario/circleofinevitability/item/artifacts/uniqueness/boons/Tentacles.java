package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.servant_of_concealment.ServantOfConcealmentFx;
import net.lukario.circleofinevitability.combat.Darkness;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Shadow tentacles for uniquenesses (The Unlit Road): how they look (out of a back, out of the ground, wrapped round a
 * body), a lash that lands as its owner's blow, and listeners told of every lash a wielder's tentacles make (a price
 * that feeds on them: FedTentaclesDrawback). Every look is the Darkness Pathway's Nightmare Limb, tinted to night.
 *
 *   Tentacles.grow(sl, body, 4, 20 * 60, tag, .5f);   // four out of the back, writhing for a minute
 *   Tentacles.retract(sl, body, tag);
 *   Tentacles.lash(w, target, 6f, 0);                 // one lashes, as the wielder's blow
 *   Tentacles.fromGround(sl, feet, .8, 4, 40);        // four rise round a spot for 2 s
 *   Tentacles.wrap(sl, body, 16);                     // they coil round a body for a moment
 */
public final class Tentacles {
    /** The Nightmare Limb, darkened to the colour of night. */
    public static final ModelFx LIMB = ServantOfConcealmentFx.NIGHTMARE_LIMB.color(0xFF6A4AA0);
    /** The tick the limbs have grown out. */
    public static final int GROWN = 10;

    private static final List<BiConsumer<Wielder, LivingEntity>> LASHED = new ArrayList<>();

    private Tentacles() {}

    /** True while a tentacle's blow lands (so a boon that rewards the wielder's own first blow can leave it out). */
    private static boolean lashing;

    public static boolean lashing() {
        return lashing;
    }

    /** From now on, told of every lash a wielder's tentacles make (after it landed). */
    public static void onLash(BiConsumer<Wielder, LivingEntity> listener) {
        LASHED.add(listener);
    }

    /** Dark enough for the tentacles: light 6 or less where the eyes are (or a night carried along: Darkness overrides). */
    public static boolean inDark(LivingEntity entity) {
        return Darkness.of(entity) >= .75f;
    }

    /** The ground an entity stands on is dark enough for tentacles to rise from (light 6 or less at its feet). */
    public static boolean darkGround(ServerLevel level, LivingEntity entity) {
        return Darkness.darknessOf(Darkness.lightAt(level, entity.blockPosition())) >= .75f;
    }

    /**
     * One of the wielder's tentacles lashes 'target' ('index' 0..3 picks the shoulder it comes from). asBlow: it lands
     * as the wielder's own blow (their might counts, Drowse and the like stack); otherwise it is the uniqueness's own
     * damage, which nothing of theirs strengthens. The listeners hear of it either way.
     */
    public static void lash(Wielder w, LivingEntity target, float damage, int index, boolean asBlow) {
        ServerLevel level = w.level();
        if (!NightTendrilsBoon.showLash(w, target)) ServantOfConcealmentFx.limbLash(level, w.player(), target, index);
        if (asBlow) asLash(() -> {
            Spells.strike(w.player(), target, damage);
            return true;
        });
        else {
            target.invulnerableTime = 0;
            target.hurtServer(level, w.uniqueness().damage(level), damage);
        }
        landed(w, target);
    }

    /** Deals 'blow' marked as a tentacle's lash (so VeilBoon and the like don't take it for the wielder's own). */
    public static boolean asLash(java.util.function.BooleanSupplier blow) {
        boolean was = lashing;
        lashing = true;
        try {
            return blow.getAsBoolean();
        } finally {
            lashing = was;
        }
    }

    /** Tells the listeners that one of the wielder's tentacles lashed 'target' (lash does this itself). */
    public static void landed(Wielder w, LivingEntity target) {
        for (BiConsumer<Wielder, LivingEntity> listener : LASHED) listener.accept(w, target);
    }

    /** A tentacle of 'body' (a mob turned on its own) lashes 'target' as the body's blow. */
    public static void lash(ServerLevel level, LivingEntity body, LivingEntity target, float damage, int index) {
        ServantOfConcealmentFx.limbLash(level, body, target, index);
        Spells.strike(body, target, damage);
    }

    /**
     * 'count' (1..4) tentacles tear out of the back of 'body' and writhe behind the shoulders for 'ticks'. Give them a
     * tag of their own so retract can take exactly these away.
     */
    public static void grow(ServerLevel sl, LivingEntity body, int count, int ticks, String tag, float scale) {
        float[][] limbs = {{-30f, -0.25f}, {30f, 0.25f}, {-60f, -0.2f}, {60f, 0.2f}};     // roll outward, side offset
        int n = Math.clamp(count, 1, limbs.length);
        double height = body.getBbHeight() * .72;
        for (int i = 0; i < n; i++) {
            float roll = limbs[i][0];
            float side = limbs[i][1] * body.getBbWidth() / .6f;
            int phase = i * 7;
            ModelFx limb = LIMB.scale(scale).lifetime(ticks).fade(2, 8).tag(tag)
                    .key(0, ModelFx.pose().scale(0.05f).frame(3f).roll(roll).pitch(30f))
                    .key(GROWN, ModelFx.pose().scale(1f).frame(1f).roll(roll).pitch(30f), Ease.OUT_BACK);
            for (int t = GROWN + 10 + phase; t < ticks - 10; t += 30) {                       // slow writhing
                limb = limb.key(t, ModelFx.pose().frame(2f).roll(roll * 1.15f), Ease.IN_OUT)
                        .key(t + 15, ModelFx.pose().frame(1f).roll(roll * 0.9f), Ease.IN_OUT);
            }
            ParticleShapes.modelOnTurning(sl, limb, body, new Vec3(side, height, -0.2), 0f, 0f, 0f);
        }
        sl.sendParticles(ParticleTypes.SQUID_INK, body.getX(), body.getY() + height, body.getZ(), 8 * n, .25, .2, .25, .02);
        Spells.sound(sl, body.position(), SoundEvents.SCULK_CLICKING, .7f, .6f);
    }

    /** The tentacles with this tag sink back into 'body'. */
    public static void retract(ServerLevel sl, LivingEntity body, String tag) {
        if (tag == null || tag.isEmpty()) return;
        ParticleShapes.clearModels(sl, body, tag);
        sl.sendParticles(ParticleTypes.SQUID_INK, body.getX(), body.getY() + body.getBbHeight() * .7, body.getZ(), 10, .2, .2, .2, .01);
    }

    /** 'count' tentacles burst out of the ground in a ring of 'radius' round 'feet', lean in and stay for 'ticks'. */
    public static void fromGround(ServerLevel sl, Vec3 feet, double radius, int count, int ticks) {
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2 * i / count + sl.getRandom().nextDouble() * .4;
            Vec3 at = feet.add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
            float yaw = Spells.yawOf(feet.subtract(at));
            int phase = i * 5;
            ModelFx limb = LIMB.scale(.7f).lifetime(ticks).fade(1, 8)
                    .key(0, ModelFx.pose().scale(0.05f).frame(3f).pitch(0f))
                    .key(GROWN - 2, ModelFx.pose().scale(1f).frame(1f).pitch(25f), Ease.OUT_BACK);
            for (int t = GROWN + phase; t < ticks - 8; t += 16) {                             // they squeeze
                limb = limb.key(t, ModelFx.pose().frame(2f).pitch(35f), Ease.IN_OUT)
                        .key(t + 8, ModelFx.pose().frame(1f).pitch(25f), Ease.IN_OUT);
            }
            ParticleShapes.model(sl, limb, at, yaw, 0f, 0f);
        }
        sl.sendParticles(ParticleTypes.SQUID_INK, feet.x, feet.y + .1, feet.z, 20, radius * .6, .05, radius * .6, .03);
        Spells.sound(sl, feet, SoundEvents.SCULK_SHRIEKER_SHRIEK, .5f, .5f);
    }

    /** Tentacles coil round 'body' for a moment (a blow they took for it). */
    public static void wrap(ServerLevel sl, LivingEntity body, int ticks) {
        for (int i = 0; i < 4; i++) {
            ModelFx limb = LIMB.scale(.45f).lifetime(ticks).fade(0, 6)
                    .key(0, ModelFx.pose().scale(0.3f).frame(3f).pitch(-60f).roll(i % 2 == 0 ? 40f : -40f))
                    .key(4, ModelFx.pose().scale(1f).frame(2f).pitch(-20f).roll(i % 2 == 0 ? 15f : -15f), Ease.OUT_BACK);
            ParticleShapes.modelOnTurning(sl, limb, body, new Vec3(0, body.getBbHeight() * .15, 0), i * 90f, 0f, 0f);
        }
        sl.sendParticles(ParticleTypes.SQUID_INK, body.getX(), body.getY() + body.getBbHeight() * .5, body.getZ(), 12, .3, .4, .3, .02);
        Spells.sound(sl, body.position(), SoundEvents.SLIME_ATTACK, .8f, .5f);
    }
}
