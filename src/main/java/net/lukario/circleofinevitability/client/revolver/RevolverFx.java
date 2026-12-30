package net.lukario.circleofinevitability.client.revolver;

import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;

/**
 * What a revolver's shot looks like: fire, sparks and powder smoke at the muzzle, smoke that curls out of the barrel for a while, the line of the
 * shot, and what it does where it ends (a hole in a block, splinters, sparks; tier 3 lets ghosts out). Runs on every client that sees the shot.
 * Its colours are in RevolverLooks: a look for each tier, and one for each special bullet. The textures are painted by tools/model_gen/gear/fx.py.
 */
public final class RevolverFx {
    private RevolverFx() {}

    // ---- the pieces (white and grey, coloured by the look)

    private static final ParticleFx POWDER = ParticleFx.of("fx/gear/powder_0", "fx/gear/powder_1", "fx/gear/powder_2", "fx/gear/powder_3", "fx/gear/powder_4", "fx/gear/powder_5")
            .randomRotation().friction(.86f).gravity(-.012f).sizeRandom(.4f);
    private static final ParticleFx SPARK = ParticleFx.of("fx/spark").size(.045f).endSize(.008f).sizeRandom(.6f).lifetime(5, 7).gravity(.045f).friction(.90f).glow();
    private static final ParticleFx GLARE = ParticleFx.of("fx/glow").size(.55f).endSize(.12f).lifetime(3).glow();
    private static final ParticleFx CHIP = ParticleFx.of("fx/ash").size(.05f).endSize(.02f).sizeRandom(.6f).lifetime(12, 10).gravity(.07f).friction(.92f).randomRotation().collide();
    private static final ParticleFx GHOST = ParticleFx.of("fx/gear/soul_0", "fx/gear/soul_1", "fx/gear/soul_2", "fx/gear/soul_3", "fx/gear/soul_0", "fx/gear/soul_1", "fx/gear/soul_2", "fx/gear/soul_3")
            .size(.13f).endSize(.05f).sizeRandom(.5f).lifetime(18, 14).friction(.93f).gravity(-.012f).glow();
    private static final ParticleFx TOLL = ParticleFx.of("fx/gear/toll").size(.10f).endSize(1.0f).lifetime(9).spin(4).glow();

    /** How long smoke curls out of the barrel after a shot (ticks), and how long a hole stays in a block. */
    private static final int SMOKES = 26, HOLE_STAYS = 200, HOLES = 60;

    // ---- a shot

    /**
     * 'shooter' fired the gun in 'hand' at 'end' (where the bullet stopped). 'round': the bullet, which may have a look of its own.
     */
    public static void fired(LivingEntity shooter, InteractionHand hand, Vec3 end, int tier, boolean hitEntity, Item round) {
        Level level = shooter.level();
        boolean right = RevolverClient.rightArm(shooter, hand);
        if (shooter instanceof Player player) RevolverClient.fired(player, right, round);
        RevolverLooks.Look look = RevolverLooks.look(tier, round);
        boolean own = shooter == Minecraft.getInstance().player && Minecraft.getInstance().options.getCameraType().isFirstPerson();
        Vec3 muzzle = RevolverClient.muzzle(shooter, right, tier, 1, false), kicked = own ? RevolverClient.muzzle(shooter, right, tier, 1, true) : muzzle;
        Vec3 line = end.subtract(muzzle);
        double length = line.length();
        Vec3 ahead = length < .3 ? shooter.getLookAngle() : line.scale(1 / length);

        atMuzzle(level, muzzle, kicked, ahead, look, own);
        if (length > 1.2) line(level, muzzle, ahead, length, look);
        if (hitEntity) inBody(level, end, ahead, look);
        else inBlock(level, shooter, end, ahead, look);
        SMOKING.removeIf(s -> s.shooter == shooter && s.right == right);
        SMOKING.add(new Smoking(shooter, right, tier, look, SMOKES));
    }

    /** The trigger was pulled on an empty gun. */
    public static void dry(LivingEntity shooter, InteractionHand hand) {
        if (!(shooter instanceof Player player)) return;
        RevolverMotion motion = RevolverClient.motion(player, RevolverClient.rightArm(player, hand), player.tickCount);
        if (motion != null) motion.dry(player.tickCount);
    }

    /** 'kicked': where the muzzle is a moment later, thrown up by the shot (your own view shows that at once). */
    private static void atMuzzle(Level level, Vec3 muzzle, Vec3 kicked, Vec3 ahead, RevolverLooks.Look look, boolean own) {
        RandomSource random = level.getRandom();
        float size = look.size();
        // in your own view the cloud is thinner and thrown further, so that you still see what you shot at
        ParticleShapes.spawn(level, GLARE.color(look.fire()).endColor(look.fire() & 0xFFFFFF).size((own ? .20f : .55f) * size).endSize((own ? .06f : .12f) * size).lifetime(own ? 2 : 3), kicked);
        ParticleFx puff = POWDER.color(alpha(look.smoke(), own ? .5f : .8f)).endColor(alpha(look.smoke(), .25f)).size(.10f * size).endSize(.30f * size).lifetime(16, 14);
        for (int i = 0, n = own ? 5 : 8; i < n; i++) {
            Vec3 way = ParticleShapes.randomDirectionInCone(random, ahead, own ? 34 : 46).scale((own ? .16 : .06) + random.nextDouble() * .20);
            ParticleShapes.spawn(level, puff, muzzle.add(ahead.scale(.1 + (own ? .25 : 0))), way);
        }
        // the gap between the drum and the barrel spits to both sides
        Vec3 aside = ahead.cross(new Vec3(0, 1, 0)).normalize();
        for (int side = -1; side <= 1 && !own; side += 2)
            ParticleShapes.spawn(level, puff.size(.05f * size).endSize(.13f * size).lifetime(8, 6), muzzle.subtract(ahead.scale(.5)), aside.scale(side * .09).add(0, .015, 0));
        ParticleShapes.cone(level, SPARK.color(look.spark()).endColor(look.ember()), muzzle, ahead, own ? 26 : 40, Math.round(9 * size), .15, .75);
        if (look.ghosts() > 0) {
            ParticleShapes.spawn(level, TOLL.color(alpha(look.fire(), .8f)).endColor(look.fire() & 0xFFFFFF).endSize(own ? .42f : .6f), muzzle.add(ahead.scale(.35)));
            for (int i = 0; i < 2; i++)
                ParticleShapes.spawn(level, ghost(look), muzzle.add(ahead.scale(.4)), ParticleShapes.randomDirectionInCone(random, ahead, 60).scale(.10 + random.nextDouble() * .08));
        }
    }

    private static void line(Level level, Vec3 muzzle, Vec3 ahead, double length, RevolverLooks.Look look) {
        float wide = .075f * look.size();
        ModelFx strip = ModelFx.of("gear/tracer_" + look.tracer()).pivot(8, 0, 8).color(look.tint()).glow().unshaded().seeThrough();
        // the bullet: a short bright streak that runs down the line
        float streak = (float) Math.min(length * .55, 6);
        ParticleShapes.modelAlong(level, strip.scale(wide * 1.5f, streak, wide * 1.5f).lifetime(4).fade(0, 1)
                .key(2, ModelFx.pose().up((float) length - streak)).key(4, ModelFx.pose().up((float) length - streak).scale(.6f)), muzzle, ahead);
        // and the air it cut, which hangs there a moment
        ParticleShapes.modelAlong(level, strip.scale(wide * .6f, (float) length, wide * .6f).color(alpha(look.tint(), .65f)).lifetime(look.lingers()).fade(0, look.lingers() - 1), muzzle, ahead);
        RandomSource random = level.getRandom();
        for (int i = 0; i < Math.min(look.ghosts(), length / 3); i++)
            ParticleShapes.spawn(level, ghost(look), muzzle.add(ahead.scale(1.5 + random.nextDouble() * Math.max(0, length - 2))), ahead.scale(.05).add(spread(random, .02)));
        for (int i = 0, n = (int) Math.min(5, length / 2.5); i < n; i++)
            ParticleShapes.spawn(level, POWDER.color(alpha(look.smoke(), .28f)).endColor(look.smoke() & 0xFFFFFF).size(.05f).endSize(.13f).lifetime(14, 10),
                    muzzle.add(ahead.scale(1 + random.nextDouble() * Math.min(6, length - 1))), ahead.scale(.02).add(spread(random, .008)));
    }

    private static void inBody(Level level, Vec3 at, Vec3 ahead, RevolverLooks.Look look) {
        Vec3 back = ahead.scale(-1);
        ParticleShapes.spawn(level, GLARE.color(look.fire()).endColor(look.fire() & 0xFFFFFF).size(.32f * look.size()), at);
        ParticleShapes.cone(level, SPARK.color(look.spark()).endColor(look.ember()), at, back, 110, Math.round(7 * look.size()), .08, .34);
        ParticleShapes.cone(level, SPARK.color(look.spark()).endColor(look.ember()), at, ahead, 50, Math.round(6 * look.size()), .15, .50);
        ParticleShapes.cone(level, POWDER.color(alpha(look.smoke(), .55f)).endColor(look.smoke() & 0xFFFFFF).size(.07f).endSize(.22f).lifetime(10, 8), at, back, 120, 4, .02, .08);
        ghosts(level, at, look);
    }

    private static void inBlock(Level level, LivingEntity shooter, Vec3 end, Vec3 ahead, RevolverLooks.Look look) {
        BlockHitResult hit = level.clip(new ClipContext(end.subtract(ahead.scale(.6)), end.add(ahead.scale(.4)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter));
        if (hit.getType() != HitResult.Type.BLOCK) return;                        // it flew out of reach
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        Vec3 out = Vec3.atLowerCornerOf(hit.getDirection().getUnitVec3i()), at = hit.getLocation().add(out.scale(.015));
        RandomSource random = level.getRandom();
        BlockParticleOption crumbs = new BlockParticleOption(ParticleTypes.BLOCK, state);
        for (int i = 0; i < 10; i++) {
            Vec3 way = out.scale(.10 + random.nextDouble() * .16).add(spread(random, .09));
            level.addParticle(crumbs, at.x, at.y, at.z, way.x * 8, way.y * 8, way.z * 8);
        }
        // it glances off: sparks fly the way a ball would bounce
        Vec3 bounce = ahead.subtract(out.scale(2 * ahead.dot(out)));
        ParticleShapes.cone(level, SPARK.color(look.spark()).endColor(look.ember()), at, bounce, 80, Math.round(8 * look.size()), .08, .38);
        ParticleShapes.cone(level, CHIP.color(0xFF8A847C).endColor(0x80605B55), at, out, 90, 4, .06, .18);
        ParticleShapes.cone(level, POWDER.color(alpha(0xFFB9B2A6, .7f)).endColor(0x00B9B2A6).size(.09f).endSize(.28f).lifetime(14, 10), at, out, 80, 5, .03, .12);
        ParticleShapes.spawn(level, GLARE.color(look.fire()).endColor(look.fire() & 0xFFFFFF).size(.28f * look.size()), at);
        hole(level, pos, state, at, out, look);
        ghosts(level, at, look);
    }

    private static void ghosts(Level level, Vec3 at, RevolverLooks.Look look) {
        if (look.ghosts() <= 0) return;
        ParticleShapes.spawn(level, TOLL.color(alpha(look.fire(), .9f)).endColor(look.fire() & 0xFFFFFF).endSize(.8f), at);
        RandomSource random = level.getRandom();
        for (int i = 0; i < look.ghosts(); i++) ParticleShapes.spawn(level, ghost(look), at.add(spread(random, .15)), new Vec3(0, .06 + random.nextDouble() * .06, 0).add(spread(random, .06)));
    }

    private static ParticleFx ghost(RevolverLooks.Look look) {
        return GHOST.color(alpha(look.fire(), .85f)).endColor(look.fire() & 0xFFFFFF);
    }

    // ---- holes: they go when their block does

    private record Hole(Level level, BlockPos pos, BlockState state, Vec3 at, String tag, long until) {}

    private static final Deque<Hole> HOLED = new ArrayDeque<>();
    private static int count;

    private static void hole(Level level, BlockPos pos, BlockState state, Vec3 at, Vec3 out, RevolverLooks.Look look) {
        if (!state.isSolidRender()) return;                                       // no hole hangs in a fence's gap or on glass
        String tag = "revolver_hole_" + count++;
        ModelFx plate = ModelFx.of("gear/hole_" + look.hole()).pivot(8, 8, 8).seeThrough().unshaded().scale(.34f * look.size()).rotation(0, 0, level.getRandom().nextInt(4) * 90)
                .lifetime(HOLE_STAYS).fade(0, 40).tag(tag);
        ParticleShapes.modelFacing(level, plate, at, out);
        HOLED.add(new Hole(level, pos, state, at, tag, level.getGameTime() + HOLE_STAYS));
        while (HOLED.size() > HOLES) fill(HOLED.removeFirst());
    }

    private static void fill(Hole hole) {
        ParticleShapes.clearModels(hole.level, hole.at, hole.tag);
    }

    // ---- every tick: smoke out of the barrel

    private static final class Smoking {
        final LivingEntity shooter;
        final boolean right;
        final int tier;
        final RevolverLooks.Look look;
        int left;

        Smoking(LivingEntity shooter, boolean right, int tier, RevolverLooks.Look look, int left) {
            this.shooter = shooter;
            this.right = right;
            this.tier = tier;
            this.look = look;
            this.left = left;
        }
    }

    private static final List<Smoking> SMOKING = new ArrayList<>();

    /** The drum was opened: what is left of the smoke comes out. */
    static void opened(Player holder, boolean right, int tier) {
        Vec3 at = RevolverClient.muzzle(holder, right, tier, 1, false).subtract(holder.getLookAngle().scale(.45));
        ParticleShapes.burst(holder.level(), POWDER.color(0x60C9C4BC).endColor(0x00C9C4BC).size(.05f).endSize(.16f).lifetime(14, 8), at, 3, .01, .04);
    }

    static void tick(Level level) {
        for (Iterator<Smoking> all = SMOKING.iterator(); all.hasNext(); ) {
            Smoking s = all.next();
            if (s.left-- <= 0 || s.shooter.isRemoved() || s.shooter.level() != level || !(s.shooter instanceof Player holder)
                    || RevolverLooks.tier(net.lukario.circleofinevitability.client.uniqueness.HandGear.inArm(holder, s.right)) != s.tier) {
                all.remove();
                continue;
            }
            if (s.left > SMOKES - 4 || s.left % 2 == 0) continue;
            float thick = s.left / (float) SMOKES;
            Vec3 at = RevolverClient.muzzle(holder, s.right, s.tier, 1, true), drift = holder.getDeltaMovement().scale(.6);
            ParticleShapes.spawn(level, POWDER.color(alpha(s.look.smoke(), .45f * thick)).endColor(s.look.smoke() & 0xFFFFFF).size(.018f).endSize(.075f).lifetime(12, 10).gravity(-.02f),
                    at, drift.add(0, .02, 0).add(spread(level.getRandom(), .005)));
        }
        long now = level.getGameTime();
        for (Iterator<Hole> all = HOLED.iterator(); all.hasNext(); ) {
            Hole hole = all.next();
            if (hole.level != level || now > hole.until) all.remove();
            else if (level.getBlockState(hole.pos) != hole.state) {
                fill(hole);
                all.remove();
            }
        }
    }

    private static Vec3 spread(RandomSource random, double much) {
        return new Vec3((random.nextDouble() - .5) * 2 * much, (random.nextDouble() - .5) * 2 * much, (random.nextDouble() - .5) * 2 * much);
    }

    private static int alpha(int argb, float strength) {
        return Math.round(Math.max(0, Math.min(1, strength)) * 255) << 24 | argb & 0xFFFFFF;
    }
}
