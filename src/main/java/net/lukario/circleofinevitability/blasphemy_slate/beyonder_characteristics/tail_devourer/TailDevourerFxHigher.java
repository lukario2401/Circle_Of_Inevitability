package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerFx.*;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerFxForms.GULLET;

/**
 * Looks and sounds of keys 5 and 6 and the Mythical Forms of the Tail Devourer Pathway. The abilities only call these. The Mythical Forms
 * themselves are in TailDevourerFxForms, the heads on their necks in TailDevourerFxHeads; the models of the maelstrom, the fin and the
 * scraps are drawn by tools/model_gen/tail_devourer/deep.py. /taildevourerfxhigher shows every display (TailDevourerFxHigherPreview).
 *
 * For others: groundColour(sl, at) and grounds(sl, at, wide, count, speed), the colour and the crumbs of what is underfoot.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
final class TailDevourerFxHigher {
    private TailDevourerFxHigher() {}

    // =========================
    // The models (deep.py)
    // =========================
    private static final ModelFx FIN = solid("higher/fin").frames(5).smooth(), WAKE = solid("higher/wake").seeThrough(), FOAM = lying("higher/whirl_foam"), WHIRL_TEETH = solid("higher/whirl_teeth");
    private static final ModelFx[] WHIRL = new ModelFx[5], SCRAPS = new ModelFx[3];

    static {
        for (int i = 0; i < WHIRL.length; i++) WHIRL[i] = solid("higher/whirl_" + i).seeThrough();
        for (int i = 0; i < SCRAPS.length; i++) SCRAPS[i] = light("higher/scrap_" + i);
    }

    // =========================
    // Numbers
    // =========================
    /** The open maw before the caster: how wide (blocks), how far ahead, and how far out the ring of them stands when they look to all sides. */
    private static final float MAW_WIDE = 0.68f;
    private static final double MAW_AHEAD = 1.0, MAWS_OUT = 1.7;
    private static final int MAWS = 7;
    /** What the maelstrom's rings of ground turn (degrees a tick), from its rim to its middle. */
    private static final float[] WHIRLS = {3.0f, 4.4f, 6.4f, 9.2f, 13f};
    /** Half the width its models are made for. */
    private static final float WHIRL_RADIUS = 8;
    /** The fin: a new model every so many ticks, gone when nobody has asked for it for so long. */
    private static final int FIN_LIVES = 46, FIN_ROUND = 24, FIN_FORGOTTEN = 4;
    private static final int WATER = 0x3F76B4, SEA_SPRAY = 0xD6EAF2;

    private static final String MAW_TAG = "td_maw", SCRAP_TAG = "td_scraps", CHEW_TAG = "td_digests";

    /** A fin on its way: which of its two tags is shown, since when, and when it was last seen to. */
    private static final class Fin {
        long asked, drawn = Long.MIN_VALUE / 2, begun;
        int pieces;
        Vec3 at, way;
    }

    private static final Map<UUID, Fin> FINS = new HashMap<>();

    @SubscribeEvent
    public static void onTailDevourerFxHigherServerStops(ServerStoppingEvent event) {
        FINS.clear();
    }

    // =========================
    // Shared: the ground
    // =========================

    /** The colour of what one stands on here, as a map shows it; water is blue. */
    static int groundColour(ServerLevel sl, Vec3 at) {
        BlockPos pos = BlockPos.containing(at.x, at.y - 0.3, at.z);
        BlockState state = sl.getBlockState(pos);
        if (!state.getFluidState().isEmpty()) return WATER;
        int rgb = state.getMapColor(sl, pos).col;
        return rgb == 0 ? DUST & 0xFFFFFF : blend(0.18f, rgb, 0xFFFFFF);
    }

    /** Crumbs of the block one stands on here, thrown up. */
    static void grounds(ServerLevel sl, Vec3 at, double wide, int count, double speed) {
        BlockState state = sl.getBlockState(BlockPos.containing(at.x, at.y - 0.3, at.z));
        if (!state.isAir()) sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x, at.y + 0.15, at.z, count, wide * 0.5, 0.1, wide * 0.5, speed);
    }

    /** For everyone who watches, but not for the one it is about: they have their own view of it. */
    private static void forOthers(ServerLevel sl, LivingEntity one, ModelFx model, Vec3 at, float yaw, float pitch, float roll) {
        for (ServerPlayer viewer : sl.players()) if (viewer != one && viewer.distanceToSqr(at) < 128 * 128) ParticleShapes.modelFor(viewer, model, at, yaw, pitch, roll);
    }

    // =========================
    // Key 5: the mouth and the Stomach
    // =========================

    /** The mouth stands open: a hole full of turning teeth in the air before the caster, wider than a mouth should be, and the air runs into it. With all sides: a ring of them. */
    static void maw(LivingEntity caster, ServerLevel sl, int ticks, boolean allSides) {
        float k = MAW_WIDE * signSize(caster);
        double height = caster.getBbHeight() * 0.6;
        for (int i = 0; i < (allSides ? MAWS : 1); i++) {
            float yaw = i * 360f / MAWS, own = allSides ? k * 0.72f : k;
            double out = (allSides ? MAWS_OUT : MAW_AHEAD) * wide(caster);
            ModelFx mouth = GULLET.scale(own).tag(MAW_TAG).lifetime(ticks).fade(1, 3).during(0, ticks, ModelFx.pose().roll((i % 2 == 0 ? 2.6f : -2.6f) * ticks)).during(0, 0, ModelFx.pose().scale(0.08f).forward((float) out * 0.5f))
                    .during(0, 7, ModelFx.pose().scale(1.12f).forward((float) out), ModelFx.Ease.OUT_BACK).during(ticks - 5, ticks, ModelFx.pose().scale(0.1f), ModelFx.Ease.IN);
            for (int t = 7; t + 10 < ticks - 5; t += 10) mouth = mouth.during(t, t + 5, ModelFx.pose().scale(0.96f), ModelFx.Ease.IN_OUT).during(t + 5, t + 10, ModelFx.pose().scale(1.12f), ModelFx.Ease.IN_OUT);
            ParticleShapes.modelOnTurning(sl, mouth.unseenByWearer(), caster, new Vec3(0, height, 0), yaw, 0, 0);
        }
        inView(caster, mouthAround(ticks, 3.6f, 2.6f).tag(MAW_TAG));
        Later.repeat(sl, 2, ticks - 6, t -> drawsIn(caster, sl, t, allSides, height));
        play(sl, mouth(caster), "maw", 1.1f, 1f);
    }

    /** Air, dust and light run into the open mouth from before it. */
    private static boolean drawsIn(LivingEntity caster, ServerLevel sl, int t, boolean allSides, double height) {
        if (!caster.isAlive() || caster.level() != sl) return false;
        float yaw = caster.yBodyRot + (allSides ? t * 73 : 0) + (sl.getRandom().nextFloat() - 0.5f) * 90;
        Vec3 middle = caster.position().add(0, height, 0), out = Vec3.directionFromRotation((sl.getRandom().nextFloat() - 0.5f) * 60, yaw), from = middle.add(out.scale(3.4 + 2 * sl.getRandom().nextDouble())),
                to = middle.add(Vec3.directionFromRotation(0, allSides ? yaw : caster.yBodyRot).scale(MAW_AHEAD));
        streak(sl, from, to.subtract(from), t % 4 == 0 ? BONE : WINE, 0.32f, 7, sl.getRandom().nextFloat() * 2 - 1, sl.getRandom().nextFloat());
        if (t % 8 == 0 && !allSides) ringFacing(sl, ROUND_STEAM.color(tint(130, WINE)).width(0.35f).lifetime(8), to.add(Spells.flatLook(caster).scale(0.6)), Spells.flatLook(caster), 1.5);
        return true;
    }

    /** It claps shut on nothing, and there is only a face again. */
    static void mawShuts(LivingEntity caster, ServerLevel sl) {
        ParticleShapes.clearModels(sl, caster, MAW_TAG);
        float size = 1.7f * signSize(caster);
        worn(sl, caster, snapping(size, 3, 6).during(0, 0, ModelFx.pose().up(0)), caster.getBbHeight() * 0.62);
        leak(sl, chest(caster).add(Spells.flatLook(caster).scale(0.8)).add(0, -0.4, 0), 0.4, 6);
        ringFacing(sl, ROUND_WAVE.color(tint(160, WINE)).width(0.3f).lifetime(8).delay(3), chest(caster).add(Spells.flatLook(caster)), Spells.flatLook(caster), 0.9);
        play(sl, mouth(caster), "maw_shuts", 1f, 1f);
    }

    /** Something went down: its colour runs in from where it was, and for a moment there is oil on the air before the mouth. */
    static void swallowed(LivingEntity caster, ServerLevel sl, Vec3 from, int rgb) {
        TailDevourerFx.swallowed(sl, from, caster, rgb, 5, 7);
        struck(sl, from, 0.9f, rgb);
        Vec3 look = caster.getLookAngle(), at = mouth(caster).add(look.scale(0.9)).add(0, -0.3, 0);
        ringFacing(sl, ROUND_OIL.width(0.3f).lifetime(9).delay(5), at, look, 0.65 * signSize(caster));
        Later.run(sl, 6, () -> ParticleShapes.burst(sl, tinted(DROP, 240, rgb).gravity(0.2f), at, 5, 0.03, 0.1));
        play(sl, mouth(caster), "swallowed", 0.9f, 1f);
    }

    /** A clot of oil and colour leaves the mouth and bursts where it lands. */
    static void spit(LivingEntity caster, ServerLevel sl, Vec3 to, int rgb) {
        Vec3 from = mouth(caster).add(0, -0.12, 0), way = to.subtract(from);
        float far = (float) Math.max(0.6, way.length());
        int ticks = Mth.clamp((int) (far / 3), 2, 7);
        ParticleShapes.modelAlong(sl, SHEEN_DROP.scale(0.75f).lifetime(ticks + 1).fade(0, 0).key(0, ModelFx.pose().up(0.5f).scale(0.5f).frame(0)).key(ticks, ModelFx.pose().up(far).scale(1.2f).frame(2)), from, way);
        streak(sl, from, way, rgb, 0.95f, ticks, 0, 0);
        oily(sl, from, to, 0.55f, ticks + 9);
        ParticleShapes.cone(sl, tinted(DROP, 255, rgb), from.add(way.normalize().scale(0.5)), way, 40, 8, 0.15, 0.5);
        Later.run(sl, ticks, () -> {
            struck(sl, to, 2.2f, rgb);
            ParticleShapes.burst(sl, tinted(DROP, 255, rgb).size(0.11f), to, 14, 0.1, 0.36);
            ParticleShapes.burst(sl, tinted(PUFF, 200, rgb).size(0.3f).endSize(0.8f), to, 6, 0.04, 0.14);
            Vec3 ground = Spells.groundAt(caster, sl, to);
            if (to.y - ground.y < 2.5) sheen(sl, ground, 2.1, 16, 0);
        });
        play(sl, from, "spit", 1f, 1f);
    }

    /** A warm glow rises through the body, and what it was is a part of it now. */
    static void digested(LivingEntity caster, ServerLevel sl, int rgb) {
        float k = signSize(caster);
        for (int i = 0; i < 3; i++) ring(sl, ROUND_STEAM.color(tint(210 - 40 * i, i == 1 ? blend(0.5f, rgb, 0xFFFFFF) : rgb)).width(0.4f).lifetime(12).delay(i * 4), caster.position().add(0, 0.3 + 0.42 * i * k, 0), (0.95 - 0.16 * i) * k);
        for (int i = 0; i < 6; i++) ParticleShapes.spawn(sl, tinted(SPARK, 255, rgb).gravity(-0.03f), caster.position().add(Vec3.directionFromRotation(0, i * 60 + 15).scale(0.55 * k)).add(0, 0.3 + 0.2 * (i % 3), 0), new Vec3(0, 0.05, 0));
        ParticleShapes.spawn(sl, tinted(PUFF, 160, STEAM).size(0.16f), mouth(caster).add(caster.getLookAngle().scale(0.35)).add(0, -0.25, 0), caster.getLookAngle().scale(0.04));
        play(sl, chest(caster), "digested", 0.7f, 1f);
    }

    /** One morsel too many: the oldest goes off inside, and light and oil burst out of every seam. */
    static void overeats(LivingEntity caster, ServerLevel sl, int rgb) {
        float k = signSize(caster);
        Vec3 belly = caster.position().add(0, caster.getBbHeight() * 0.5, 0);
        worn(sl, caster, SHEEN.scale(1.3f * k).lifetime(12).fade(0, 6).key(0, ModelFx.pose().scale(0.3f)).key(3, ModelFx.pose().scale(0.75f), ModelFx.Ease.OUT_BACK).key(5, ModelFx.pose().scale(0.6f)).key(12, ModelFx.pose().scale(1.9f), ModelFx.Ease.OUT), caster.getBbHeight() * 0.5);
        Later.run(sl, 3, () -> {
            struck(sl, belly, 2.6f * k, rgb);
            for (int i = 0; i < 8; i++) {
                Vec3 way = Vec3.directionFromRotation(-10 - 20 * (i % 3), i * 45 + 10);
                streak(sl, belly.add(way.scale(0.4)), way.scale(2.6 + i % 3), rgb, 0.6f, 7, 0.4f, 0.6f);
            }
            ParticleShapes.burst(sl, tinted(DROP, 255, rgb).size(0.1f), belly, 16, 0.12, 0.4);
            ParticleShapes.burst(sl, tinted(PUFF, 210, blend(0.4f, rgb, 0x140B12)).size(0.3f).endSize(0.9f), belly, 9, 0.06, 0.2);
            sheen(sl, caster.position(), 3, 18, 0);
        });
        play(sl, belly, "overeats", 1.2f, 1f);
    }

    // =========================
    // Key 5: deprive, then bite
    // =========================

    /** Torn out of it as shining scraps that hang between the two. */
    static void deprive(LivingEntity caster, LivingEntity target, ServerLevel sl, int abilities) {
        Vec3 chest = chest(target), way = toward(caster, chest).scale(-1);
        ParticleShapes.modelFacing(sl, snapping(1.3f * signSize(target), 4, 5), chest.add(way.scale(0.5 * target.getBbWidth())), way.scale(-1));       // small jaws take hold of it
        for (int i = 0; i < 3; i++) ParticleShapes.slashBetween(sl, CUT.color(tint(230, i == 1 ? BONE : WINE)).width(0.3f).lifetime(8).delay(4 + i), chest.add(SpellFx.jitter(0.4)), mouth(caster).add(0, -0.35, 0));
        scraps(caster, target, sl, Math.max(1, abilities), true);
        Later.run(sl, 8, () -> {
            struck(sl, chest.add(way.scale(0.6)), 1.4f, WINE);
            ParticleShapes.cone(sl, GLINT.color(0xFFFFE8EC), chest, way, 70, 6, 0.08, 0.24);
        });
        play(sl, chest, "deprive", 1f, 1f);
    }

    /** Now and then while they still can be bitten: the scraps tug at it, as if they wanted back in. */
    static void deprived(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        scraps(caster, target, sl, 2, false);
        if (sl.getRandom().nextInt(3) == 0) play(sl, chest(target), "deprived", 0.5f, 1f);
    }

    /** They float before its chest, on the side its hunter is on. torn: they are only now pulled out. */
    private static void scraps(LivingEntity caster, LivingEntity target, ServerLevel sl, int abilities, boolean torn) {
        Vec3 way = toward(target, chest(caster)).multiply(1, 0, 1);
        way = way.lengthSqr() < 0.01 ? Spells.flatLook(target) : way.normalize();
        float k = signSize(target), out = target.getBbWidth() * 0.5f + 0.75f;
        int count = Mth.clamp(abilities + 1, 2, 4), colour = tint(235, 0xFFB4C4);
        long now = sl.getGameTime();
        for (int i = 0; i < count; i++) {
            float side = (i - (count - 1) / 2f) * 0.62f, bob = (float) Math.sin(now * 0.09 + i * 2) * 0.09f, later = (float) Math.sin((now + 24) * 0.09 + i * 2) * 0.09f;
            ModelFx scrap = SCRAPS[i % 3].color(colour).scale(0.5f * k).lifetime(torn ? 32 : 27).fade(torn ? 1 : 5, 6).tag(SCRAP_TAG);
            scrap = torn ? scrap.key(0, ModelFx.pose().forward(0).scale(0.2f).roll(80)).key(4, ModelFx.pose().forward(0.2f).right(side * 0.3f).scale(0.6f).roll(40)).key(12, ModelFx.pose().forward(out + 0.35f).right(side).up(0.25f * (i % 2)).scale(1f).roll(-10), ModelFx.Ease.OUT_BACK)
                    .key(32, ModelFx.pose().forward(out).right(side).up(0.25f * (i % 2) + later).roll(8), ModelFx.Ease.IN_OUT)
                    : scrap.key(0, ModelFx.pose().forward(out).right(side).up(0.25f * (i % 2) + bob).roll(8).yaw(-14)).key(13, ModelFx.pose().forward(out + 0.12f).roll(-6).yaw(14), ModelFx.Ease.IN_OUT).key(27, ModelFx.pose().forward(out).up(0.25f * (i % 2) + later).roll(8).yaw(-14), ModelFx.Ease.IN_OUT);
            ParticleShapes.modelOn(sl, scrap, target, new Vec3(0, target.getBbHeight() * 0.62, 0), Spells.yawOf(way), 0, 0);
        }
        Vec3 at = chest(target).add(way.scale(out));
        ParticleShapes.spawn(sl, GLINT.color(0xFFFFC8D4), at.add(SpellFx.jitter(0.4)));
        ParticleShapes.slashBetween(sl, WAVE.color(tint(130, WINE)).width(0.16f).lifetime(torn ? 14 : 10).delay(torn ? 10 : 0), chest(target), at);
    }

    /** Teeth close on the scraps. What it could do, they can do now. */
    static void abilityEaten(LivingEntity caster, LivingEntity target, ServerLevel sl, int rgb) {
        ParticleShapes.clearModels(sl, target, SCRAP_TAG);
        Vec3 way = toward(caster, chest(target)), at = chest(target).subtract(way.scale(0.5 * target.getBbWidth() + 0.5));
        ParticleShapes.modelFacing(sl, snapping(1.6f * signSize(target), 4, 8), at, way);
        Later.run(sl, 4, () -> {
            struck(sl, at, 1.7f, rgb);
            ParticleShapes.burst(sl, GLINT.color(0xFFFFE8EC), at, 8, 0.06, 0.24);
        });
        Later.run(sl, 6, () -> TailDevourerFx.swallowed(sl, at, caster, rgb, 8, 7));
        Later.run(sl, 14, () -> {
            if (!caster.isAlive() || caster.level() != sl) return;
            mask(sl, caster, 1.1f, 26, 0);
            digestedRing(caster, sl, rgb);
        });
        play(sl, at, "ability_eaten", 1f, 1f);
    }

    /** It is theirs: a crown of teeth and colour opens round their feet. */
    private static void digestedRing(LivingEntity one, ServerLevel sl, int rgb) {
        float k = signSize(one);
        ring(sl, ROUND_TEETH.color(0xFFFFFFFF).width(0.5f * k).lifetime(16), one.position(), 1.15 * k);
        ring(sl, ROUND_WAVE.color(tint(220, rgb)).width(0.5f * k).lifetime(14).delay(2), one.position(), 1.7 * k);
        for (int i = 0; i < 6; i++) ParticleShapes.spawn(sl, tinted(SPARK, 255, rgb).gravity(-0.03f), one.position().add(Vec3.directionFromRotation(0, i * 60).scale(0.9 * k)).add(0, 0.2, 0), new Vec3(0, 0.07, 0));
    }

    /** What was taken finds its way home: light runs together over the head and sinks in. */
    static void abilityReturns(LivingEntity owner, ServerLevel sl) {
        ParticleShapes.clearModels(sl, owner, SCRAP_TAG);
        Vec3 chest = chest(owner), above = owner.position().add(0, owner.getBbHeight() + 1.5, 0);
        for (int i = 0; i < 6; i++) {
            Vec3 from = above.add(Vec3.directionFromRotation(20 - i * 12, i * 60).scale(1.5));
            streak(sl, from, chest.subtract(from), 0xFFD8E0, 0.5f, 7 + i % 3, 0.9f, 0.3f);
        }
        ParticleShapes.model(sl, SCRAPS[0].color(tint(235, 0xFFD8E0)).scale(0.7f).lifetime(10).fade(1, 1).key(0, ModelFx.pose().up(0.4f).scale(1f)).key(9, ModelFx.pose().up(-1.6f).scale(0.2f).spin(300), ModelFx.Ease.IN), above, owner.getYRot(), 0, 0);
        Later.run(sl, 8, () -> {
            struck(sl, brow(owner), 1.3f, 0xFFD8E0);
            ring(sl, ROUND_STEAM.color(tint(200, 0xFFD8E0)).width(0.45f).lifetime(14), owner.position().add(0, 0.2, 0), 1.0 * signSize(owner));
        });
        play(sl, chest, "ability_returns", 0.9f, 1f);
    }

    /** Everything foul is drawn out of it like a long dark thread, and goes down in one gulp. */
    static void eatCorruption(LivingEntity caster, LivingEntity from, ServerLevel sl) {
        boolean own = caster == from;
        Later.times(sl, 0, 2, 8, i -> {
            if (from.level() != sl || caster.level() != sl) return;
            Vec3 out = from.position().add(SpellFx.jitter(0.7 * wide(from)).multiply(1, 0, 1)).add(0, from.getBbHeight() * (0.2 + 0.09 * i), 0);
            ParticleShapes.spawn(sl, tinted(PUFF, 220, i % 2 == 0 ? 0x4A3A22 : FOUL).size(0.2f).endSize(0.5f), out, new Vec3(0, 0.03, 0));
            ParticleShapes.spawn(sl, tinted(BUBBLE, 230, FOUL), out, SpellFx.jitter(0.04));
            Vec3 start = own ? from.position().add(Vec3.directionFromRotation(0, i * 77).scale(1.5)).add(0, 0.2 + 0.1 * i, 0) : out;
            TailDevourerFx.swallowed(sl, start, caster, i % 3 == 0 ? 0x2A2418 : FOUL, 2, 9);
        });
        ring(sl, ROUND_STEAM.color(tint(210, FOUL)).width(0.5f).lifetime(18), from.position(), 0.9 * signSize(from));
        if (!own) Later.times(sl, 2, 4, 3, i -> oily(sl, chest(from), mouth(caster).add(0, -0.4, 0), 0.22f, 9));
        Later.run(sl, 18, () -> {
            if (caster.level() != sl || !caster.isAlive()) return;
            worn(sl, caster, snapping(0.8f * signSize(caster), 4, 6).during(0, 0, ModelFx.pose().up(0)), caster.getBbHeight() * 0.72);
            ParticleShapes.burst(sl, GLINT.color(0xFFE8F0C0), chest(from).add(0, from == caster ? 1 : 0, 0), 6, 0.05, 0.16);
        });
        play(sl, chest(from), "eat_corruption", 0.9f, 1f);
    }

    // =========================
    // Key 6: the maelstrom
    // =========================

    private static String whirlTag(LivingEntity caster) {
        return "td_whirl_" + caster.getUUID();
    }

    /** Ground that turns like water: five rings of it, faster and darker to the middle, foam on it, and in the middle teeth. */
    static void maelstrom(LivingEntity caster, ServerLevel sl, Vec3 at, double radius, int ticks) {
        String tag = whirlTag(caster);
        ParticleShapes.clearModels(sl, at, tag);
        int earth = groundColour(sl, at), pale = blend(0.6f, earth, caster.isInWater() ? SEA_SPRAY : 0xFFF2DC);
        float k = (float) radius / WHIRL_RADIUS;
        Vec3 ground = at.add(0, 0.03, 0);
        for (int i = 0; i < WHIRL.length; i++) ParticleShapes.model(sl, whirls(WHIRL[i].color(tint(255, earth)), tag, k, ticks, i * 2).spin(WHIRLS[i]), ground, i * 61, 0, 0);
        ParticleShapes.model(sl, whirls(FOAM.color(tint(210, pale)), tag, k, ticks, 3).spin(4.2f), ground.add(0, 0.04, 0), 0, 0, 0);
        ParticleShapes.model(sl, whirls(WHIRL_TEETH, tag, 0.66f * k, ticks, 6).spin(5f), ground, 0, 0, 0);
        ParticleShapes.model(sl, whirls(WHIRL_TEETH, tag, 0.4f * k, ticks, 9).spin(-7f), ground, 0, 0, 0);
        ParticleShapes.model(sl, whirls(FLOOR, tag, 3.4f * k, ticks, 4).spin(-9f), ground.add(0, 0.15, 0), 0, 0, 0);
        TailDevourerFxForms.thrownUp(sl, at, 0.7f * k, earth, 0, 18);
        for (int i = 0; i < 3; i++) ring(sl, ROUND_WAVE.color(tint(200 - 40 * i, pale)).width(0.8f).lifetime(14).delay(i * 3), at, radius * (0.4 + 0.3 * i));
        Later.repeat(sl, 3, ticks - 8, t -> churns(caster, sl, at, radius, t, earth, pale));
        play(sl, at, "maelstrom", 2f, 1f);
    }

    /** Comes up at once, turns, and at the end runs away into its own middle. */
    private static ModelFx whirls(ModelFx model, String tag, float k, int ticks, int late) {
        return model.scale(k).tag(tag).delay(late).lifetime(ticks - late).fade(4, 8).during(0, 0, ModelFx.pose().scale(0.2f)).during(0, 12, ModelFx.pose().scale(1f), ModelFx.Ease.OUT).during(ticks - late - 10, ticks - late, ModelFx.pose().scale(0.35f), ModelFx.Ease.IN);
    }

    /** Crumbs and spray are carried round with it, and inward. */
    private static boolean churns(LivingEntity caster, ServerLevel sl, Vec3 at, double radius, int t, int earth, int pale) {
        if (!caster.isAlive() || caster.level() != sl) return false;
        for (int i = 0; i < 3; i++) {
            double far = radius * (0.35 + 0.6 * sl.getRandom().nextDouble());
            Vec3 out = Vec3.directionFromRotation(0, sl.getRandom().nextFloat() * 360), round = out.cross(Spells.UP).scale(-1), spot = at.add(out.scale(far)).add(0, 0.25, 0);
            ParticleShapes.spawn(sl, tinted(PUFF, 190, i == 0 ? pale : earth).size(0.28f).endSize(0.6f).lifetime(14, 6).gravity(0.02f).friction(0.96f), spot, round.scale(0.34).subtract(out.scale(0.16)).add(0, 0.05, 0));
            if (i == 0) grounds(sl, spot, 0.6, 3, 0.12);
        }
        if (t % 12 == 0) leak(sl, at.add(0, 0.4, 0), 0.9, 3);
        return true;
    }

    /** One of them reaches the middle and is under half its life: the ground shuts over it. */
    static void maelstromEats(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        Vec3 at = target.position();
        float size = Mth.clamp(Math.max(target.getBbWidth() * 2.4f, target.getBbHeight()), 1.4f, 6f);
        ModelFx jaws = JAWS.scale(size).lifetime(12).fade(0, 2).key(0, ModelFx.pose().forward(-size).frame(3.4f)).key(2, ModelFx.pose().forward(0.1f * size).frame(4), ModelFx.Ease.OUT).key(4, ModelFx.pose().forward(0.2f * size).frame(0), ModelFx.Ease.IN).key(12, ModelFx.pose().forward(-1.3f * size), ModelFx.Ease.IN);
        ParticleShapes.model(sl, jaws, at.add(0, 0.3 * size, 0), sl.getRandom().nextFloat() * 360, -90, 0);
        Later.run(sl, 3, () -> {
            struck(sl, at.add(0, target.getBbHeight() * 0.7, 0), size * 0.8f, BONE);
            leak(sl, at.add(0, 0.5, 0), size * 0.4, 8);
            TailDevourerFx.swallowed(sl, at.add(0, 0.6, 0), caster, WINE, 4, 8);
        });
        play(sl, at, "maelstrom_eats", 1f, 1f);
    }

    static void maelstromEnds(LivingEntity caster, ServerLevel sl) {
        Vec3 at = caster.position();
        Later.run(sl, 6, () -> ParticleShapes.clearModels(sl, at, whirlTag(caster)));              // when it ran out by itself its models are gone by then
        ring(sl, ROUND_STEAM.color(tint(170, groundColour(sl, at))).width(0.8f).lifetime(14), at, 3);
        play(sl, at, "maelstrom_ends", 1.1f, 1f);
    }

    // =========================
    // Key 6: swallowed whole
    // =========================

    /** Jaws far too large for its eater come from behind it, and it is gone. */
    static void swallowWhole(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        Vec3 at = target.position().add(0, target.getBbHeight() * 0.5, 0), way = toward(caster, at);
        float size = Mth.clamp(Math.max(target.getBbWidth() * 2.8f, target.getBbHeight() * 1.25f), 1.6f, 9f);
        Vec3 behind = at.add(way.scale(size * 0.55));
        // a hole opens behind it, the jaws close round it from both sides, and both go into the eater's mouth
        ParticleShapes.modelFacing(sl, GULLET.scale(size * 0.3f).lifetime(12).fade(1, 3).during(0, 12, ModelFx.pose().roll(200)).key(0, ModelFx.pose().scale(0.1f)).key(4, ModelFx.pose().scale(1.1f), ModelFx.Ease.OUT_BACK).key(12, ModelFx.pose().scale(0.05f), ModelFx.Ease.IN), behind, way.scale(-1));
        snap(sl, at.subtract(way.scale(size * 0.3)), way, size, 5, 7);
        Later.run(sl, 5, () -> {
            struck(sl, at, size, BONE);
            leak(sl, at, size * 0.35, 12);
        });
        Later.run(sl, 9, () -> {
            TailDevourerFx.swallowed(sl, at, caster, WINE, 10, 8);
            swirl(sl, at, size * 0.8, WINE, 230);
        });
        Later.run(sl, 26, () -> {
            if (!caster.isAlive() || caster.level() != sl) return;                              // it knocks from inside
            ringFacing(sl, ROUND_OIL.width(0.35f).lifetime(8), chest(caster).add(Spells.flatLook(caster).scale(0.6)).add(0, -0.3, 0), Spells.flatLook(caster), 0.5);
            digested(caster, sl, WINE);
        });
        play(sl, at, "swallow_whole", 1.2f, Mth.clamp(1.1f - 0.08f * wide(target), 0.75f, 1.05f));
    }

    /** The mouth opens the other way, and out it comes, dripping with every colour. */
    static void spatOut(LivingEntity caster, LivingEntity thrown, ServerLevel sl) {
        Vec3 from = mouth(caster).add(0, -0.3, 0), look = caster.getLookAngle(), at = chest(thrown);
        float size = 1.5f * signSize(thrown);
        ParticleShapes.modelFacing(sl, JAWS.scale(size).lifetime(12).fade(1, 4).key(0, ModelFx.pose().frame(0).scale(0.4f)).key(3, ModelFx.pose().frame(4).scale(1f), ModelFx.Ease.OUT_BACK).key(8, ModelFx.pose().frame(3)).key(12, ModelFx.pose().frame(0).scale(0.5f), ModelFx.Ease.IN), from.add(look.scale(0.9)), look);
        ParticleShapes.modelOn(sl, SHEEN.scale(1.2f * tall(thrown)).lifetime(14).fade(0, 9).key(0, ModelFx.pose().scale(0.8f)).key(14, ModelFx.pose().scale(1.25f), ModelFx.Ease.OUT).unseenByWearer(), thrown, new Vec3(0, thrown.getBbHeight() * 0.5, 0), 0, 0, 0);
        Later.run(sl, 2, () -> {
            for (int i = 0; i < 7; i++) {
                float yaw = Spells.yawOf(look) + (i - 3) * 22;
                ParticleShapes.model(sl, SHEEN_DROP.scale(0.24f + 0.08f * (i % 3)).lifetime(12).fade(0, 3).during(0, 12, ModelFx.pose().forward(1.6f + 0.3f * (i % 3))).during(0, 4, ModelFx.pose().up(0.5f), ModelFx.Ease.OUT).during(4, 12, ModelFx.pose().up(-1.1f), ModelFx.Ease.IN), at, yaw, 0, 0);
            }
            for (int i = 0; i < 3; i++) ParticleShapes.burst(sl, tinted(DROP, 240, new int[]{0x62D8D0, 0xE070C0, 0xF0D060}[i]).size(0.1f), at, 5, 0.1, 0.3);
        });
        Later.run(sl, 4, () -> { if (thrown.level() == sl) sheen(sl, Spells.groundAt(thrown, sl, thrown.position().add(0, 0.3, 0)), 1.8, 16, 0); });
        play(sl, from, "spat_out", 1.1f, 1f);
    }

    // =========================
    // Key 6: the Devouring Breach
    // =========================

    /** They fall into the ground as into water. */
    static void breachDives(LivingEntity caster, ServerLevel sl) {
        Vec3 ground = Spells.groundAt(caster, sl, caster.position().add(0, 0.5, 0));
        int earth = groundColour(sl, ground);
        dark(sl, ground, 1.3, 14, 0);
        TailDevourerFxForms.thrownUp(sl, ground, 0.5f, earth, 1, 15);
        for (int i = 0; i < 3; i++) ring(sl, ROUND_WAVE.color(tint(220 - 50 * i, blend(0.55f, earth, 0xFFFFFF))).width(0.45f).lifetime(12).delay(i * 3), ground, 1.2 + 0.8 * i);
        play(sl, ground, "breach_dives", 1.1f, 1f);
    }

    /** Every tick: only the fin shows, the ground parts before it like water and closes behind it. */
    static void breachSwims(LivingEntity caster, ServerLevel sl, Vec3 at, Vec3 way) {
        long now = sl.getGameTime();
        Vec3 flat = way.multiply(1, 0, 1).lengthSqr() < 1.0E-3 ? Spells.flatLook(caster) : way.multiply(1, 0, 1).normalize();
        Fin fin = FINS.get(caster.getUUID());
        if (fin == null || now - fin.asked > FIN_FORGOTTEN) {
            Fin fresh = fin = new Fin();
            fin.begun = fin.asked = now;
            fin.way = flat;
            fin.at = at;
            FINS.put(caster.getUUID(), fin);
            Later.repeat(sl, 1, Integer.MAX_VALUE, t -> stillSwims(caster, sl, fresh));
        }
        fin.way = fin.way.lerp(flat, 0.35).lengthSqr() < 1.0E-3 ? flat : fin.way.lerp(flat, 0.35).normalize();
        fin.at = at;
        fin.asked = now;
        int earth = groundColour(sl, at), pale = blend(0.5f, earth, 0xFFFFFF);
        String tag = finTag(caster, fin.pieces);
        if (now - fin.drawn >= FIN_LIVES - 6) {
            String old = tag, fresh = finTag(caster, ++fin.pieces);
            fin.drawn = now;
            boolean first = now - fin.begun < 3;
            ModelFx sail = FIN.scale(first ? 1.25f : 1.25f).tag(fresh).lifetime(FIN_LIVES).fade(0, 0), wake = WAKE.color(tint(250, earth)).scale(1.15f).tag(fresh).lifetime(FIN_LIVES).fade(first ? 5 : 0, 0);
            for (int t = 0; t <= FIN_LIVES; t++) if ((now + t) % (FIN_ROUND / 4) == 0 || t == 0) sail = swayed(sail, now, t);
            if (first) sail = sail.during(0, 0, ModelFx.pose().up(-1.9f)).during(0, 6, ModelFx.pose().up(0), ModelFx.Ease.OUT_BACK);
            ParticleShapes.modelFacing(sl, sail, at, fin.way);
            ParticleShapes.modelFacing(sl, wake, at, fin.way);
            ParticleShapes.moveModelFacing(sl, old, at, fin.way);
            Later.run(sl, 2, () -> ParticleShapes.clearModels(sl, at, old));
        } else ParticleShapes.moveModelFacing(sl, tag, at, fin.way);
        Vec3 side = fin.way.cross(Spells.UP), behind = at.subtract(fin.way.scale(1.2));
        for (int e = -1; e <= 1; e += 2) ParticleShapes.spawn(sl, tinted(PUFF, 200, earth).size(0.2f).endSize(0.55f).lifetime(16, 8).gravity(0.03f), behind.add(side.scale(0.7 * e)).add(0, 0.25, 0), side.scale(0.09 * e).add(0, 0.08, 0));
        if (now % 2 == 0) grounds(sl, behind, 1.1, 4, 0.12);
        if (now % 4 == 0) ring(sl, ROUND_WAVE.color(tint(110, pale)).width(0.35f).lifetime(12), behind, 1.0);
        if ((now - fin.begun) % 10 == 0) play(sl, at, "breach_swims", 1f, 1f);
    }

    private static ModelFx swayed(ModelFx sail, long now, int t) {
        long time = now + t;
        int quarter = FIN_ROUND / 4;
        if (t == 0) return sail.during(0, 0, ModelFx.pose().frame(time % FIN_ROUND / (float) quarter));
        boolean round = time % FIN_ROUND == 0;
        sail = sail.during((int) Math.max(0, t - (time % quarter == 0 ? quarter : time % quarter)), t, ModelFx.pose().frame(round ? 4 : time % FIN_ROUND / quarter));
        return round ? sail.during(t, t, ModelFx.pose().frame(0)) : sail;
    }

    private static String finTag(LivingEntity caster, int piece) {
        return "td_fin_" + caster.getUUID() + "_" + piece % 2;
    }

    /** Nobody swims any more: the fin sinks where it was last. */
    private static boolean stillSwims(LivingEntity caster, ServerLevel sl, Fin fin) {
        if (FINS.get(caster.getUUID()) != fin) return false;
        if (sl.getGameTime() - fin.asked <= FIN_FORGOTTEN) return true;
        FINS.remove(caster.getUUID());
        for (int i = 0; i < 2; i++) ParticleShapes.clearModels(sl, fin.at, finTag(caster, i));
        ParticleShapes.modelFacing(sl, FIN.scale(1.25f).lifetime(7).fade(0, 0).key(0, ModelFx.pose().up(0)).key(7, ModelFx.pose().up(-2.2f).forward(1.2f), ModelFx.Ease.IN), fin.at, fin.way);
        return false;
    }

    /** Mouth first: a head as wide as a house comes straight up out of the ground, shuts high in the air, and sinks back. */
    static void breachUp(LivingEntity caster, ServerLevel sl, Vec3 at, double radius) {
        int earth = groundColour(sl, at);
        float k = (float) radius / 5;
        ModelFx head = TailDevourerFxForms.seaHeadRises(k);
        for (ModelFx part : List.of(head, TailDevourerFxForms.seaEyesRise(k))) forOthers(sl, caster, part, at, caster.getYRot(), -90, 0);
        inView(caster, mouthAround(16, 3.8f, 0.2f));
        dark(sl, at, radius * 0.6, 26, 0);
        TailDevourerFxForms.thrownUp(sl, at, 1.25f * k, earth, 1, 24);
        for (int i = 0; i < 4; i++) ring(sl, ROUND_WAVE.color(tint(230 - 45 * i, blend(0.5f, earth, 0xFFFFFF))).width(0.9f).lifetime(14).delay(2 + i * 3), at, radius * (0.45 + 0.3 * i));
        teethRing(sl, at, radius * 0.8, 1.1f, 20, 1);
        Later.run(sl, 8, () -> {
            struck(sl, at.add(0, 4.2 * k, 0), 3.4f * k, BONE);
            grounds(sl, at.add(0, 0.2, 0), radius * 0.6, 40, 0.35);
        });
        Later.run(sl, 20, () -> {
            grounds(sl, at, radius * 0.5, 24, 0.2);
            ParticleShapes.burst(sl, tinted(PUFF, 200, earth).size(0.5f).endSize(1.4f), at.add(0, 0.3, 0), 12, 0.08, 0.24);
        });
        play(sl, at, "breach_up", 1.6f, 1f);
    }

    // =========================
    // Key 6: seals, characteristics
    // =========================

    /** Teeth stand up all round the seal and pull it in; what is left is a line of light that goes down like a noodle. */
    static void sealEaten(LivingEntity caster, ServerLevel sl, Vec3 at, double radius) {
        double r = Math.max(1.6, radius);
        float tall = (float) Mth.clamp(r * 0.4, 1.2, 3.4);
        if (r <= 9) teeth(sl, at, r * 0.95, tall, 20, 0, "");
        else teethRing(sl, at, r, 2.4f, 18, 0);
        for (int i = 0; i < 5; i++) {                                                            // the seal itself, bitten smaller and smaller
            double now = r * (1 - 0.19 * i);
            ring(sl, ROUND_OIL.width((float) (0.5 + 0.03 * r)).lifetime(7).delay(4 + i * 2), at.add(0, 0.1, 0), now);
            ring(sl, ROUND_TEETH.color(0xFFFFFFFF).width((float) (0.7 + 0.04 * r)).lifetime(6).delay(5 + i * 2), at.add(0, 0.05, 0), now * 0.92);
        }
        Later.run(sl, 6, () -> {
            for (int i = 0; i < 6; i++) struck(sl, at.add(Vec3.directionFromRotation(0, i * 60).scale(r * 0.9)).add(0, 0.8, 0), 1.6f, BONE);
        });
        Later.run(sl, 14, () -> {
            struck(sl, at.add(0, 0.8, 0), 3f, WINE);
            leak(sl, at.add(0, 0.4, 0), Math.min(3, r * 0.4), 14);
            TailDevourerFx.swallowed(sl, at.add(0, 0.8, 0), caster, 0xE8D8FF, 9, 9);
            oily(sl, at.add(0, 0.8, 0), mouth(caster).add(0, -0.3, 0), 0.5f, 14);
        });
        mask(sl, caster, 1.5f, 34, 0);
        play(sl, at, "seal_eaten", 1.4f, 1f);
    }

    /** It takes the crystal between its teeth: it cracks, it is swallowed, and its colour burns in the belly until it is digested. */
    static void eatsCharacteristic(LivingEntity caster, ServerLevel sl, int rgb, int ticks) {
        float k = signSize(caster);
        double height = caster.getEyeHeight() - 0.14 * tall(caster);
        ModelFx crystal = SCRAPS[1].color(tint(255, blend(0.35f, rgb, 0xFFFFFF))).lifetime(12).fade(1, 1).spin(14).key(0, ModelFx.pose().scale(1f)).key(4, ModelFx.pose().scale(1f)).key(5, ModelFx.pose().scale(0.7f)).key(12, ModelFx.pose().scale(0.15f), ModelFx.Ease.IN);
        worn(sl, caster, crystal.scale(0.5f * k).during(0, 0, ModelFx.pose().forward(0.95f)).during(5, 12, ModelFx.pose().forward(0.4f), ModelFx.Ease.IN), height);
        worn(sl, caster, snapping(0.95f * k, 4, 9).during(0, 0, ModelFx.pose().up(0)), height);
        inView(caster, snapping(0.5f, 4, 8).during(0, 0, ModelFx.pose().yaw(180).up(-0.5f).forward(1.2f)));
        Later.run(sl, 4, () -> ParticleShapes.burst(sl, tinted(SPARK, 255, rgb), caster.position().add(0, height, 0).add(Spells.flatLook(caster).scale(0.9)), 12, 0.06, 0.24));
        mask(sl, caster, 1.7f, Math.min(ticks, 60), 10);
        teethRing(sl, caster.position(), 1.7 * k, 0.6f, Math.min(ticks, 80), 12);
        Later.run(sl, 12, () -> swirl(sl, chest(caster).add(0, -0.2, 0), 1.6 * k, rgb, 240));
        Later.repeat(sl, 20, Math.max(1, ticks - 20), t -> burns(caster, sl, rgb, t, ticks, k));
        play(sl, mouth(caster), "eats_characteristic", 1.1f, 1f);
    }

    /** One more second of it: the colour beats in the belly, slower and slower. */
    private static boolean burns(LivingEntity caster, ServerLevel sl, int rgb, int t, int ticks, float k) {
        if (!caster.isAlive() || caster.level() != sl) return false;
        float left = 1 - (float) t / ticks;
        ParticleShapes.modelOn(sl, SHEEN.color(tint((int) (90 + 120 * left), blend(0.5f, rgb, 0xFFFFFF))).scale(1.1f * k).tag(CHEW_TAG).lifetime(18).fade(3, 10).key(0, ModelFx.pose().scale(0.5f)).key(5, ModelFx.pose().scale(0.95f), ModelFx.Ease.OUT_BACK).key(18, ModelFx.pose().scale(0.6f)).unseenByWearer(), caster,
                new Vec3(0, caster.getBbHeight() * 0.48, 0), 0, 0, 0);
        ring(sl, ROUND_WAVE.color(tint((int) (100 + 120 * left), rgb)).width(0.4f).lifetime(14), caster.position().add(0, 0.1, 0), 1.3 * k);
        for (int i = 0; i < 4; i++) ParticleShapes.spawn(sl, tinted(SPARK, 240, rgb).gravity(-0.02f), caster.position().add(Vec3.directionFromRotation(0, i * 90 + t).scale(0.7 * k)).add(0, 0.5, 0), new Vec3(0, 0.05, 0));
        return true;
    }

    // =========================
    // Key 6: the heads
    // =========================

    static void headGrows(LivingEntity caster, ServerLevel sl, int slot, int rgb) {
        TailDevourerFxHeads.grows(caster, sl, slot, rgb);
        play(sl, brow(caster), "head_grows", 1f, 1f);
    }

    /** It dies instead of its owner; two small ones come up. */
    static void headFalls(LivingEntity caster, ServerLevel sl, int slot) {
        TailDevourerFxHeads.falls(caster, sl, slot);
        play(sl, brow(caster), "head_falls", 1.2f, 1f);
    }

    /** Every second in a fight from Sequence 3: shadowy heads on their necks behind the shoulders, 0 = one that fell. A Mythical Form has its own. */
    static void heads(LivingEntity caster, ServerLevel sl, List<Integer> colours) {
        if (TailDevourerFxForms.shapeOf(caster) >= 0) return;
        TailDevourerFxHeads.shows(caster, sl, TailDevourerFxHeads.Row.SHADOWS, colours);
        if (sl.getGameTime() / 20 % 3 == 0) play(sl, brow(caster), "heads", 0.35f, 1f);
    }

    /** All of them rear up and roar. */
    static void nineStrikes(LivingEntity caster, ServerLevel sl) {
        if (TailDevourerFxForms.shapeOf(caster) < 0 && !TailDevourerFxHeads.has(caster, TailDevourerFxHeads.Row.SHADOWS)) {
            List<Integer> colours = TailDevourerHydra.heads(caster).stream().map(head -> head.fallenFor() > 0 ? 0 : head.rgb()).toList();
            TailDevourerFxHeads.shows(caster, sl, TailDevourerFxHeads.Row.SHADOWS, colours);
        }
        Vec3 feet = caster.position(), back = chest(caster).add(0, 0.8, 0);
        for (int i = 0; i < 3; i++) ring(sl, ROUND_WAVE.color(tint(225 - 45 * i, WINE)).width(0.7f).lifetime(12).delay(i * 2), feet, 2 + 1.6 * i);
        teethRing(sl, feet, 2.2, 0.8f, 24, 0);
        leak(sl, back, 0.8, 12);
        for (int i = 0; i < 9; i++) ParticleShapes.spawn(sl, tinted(PUFF, 190, 0x3A2430).size(0.3f).endSize(0.8f), back, Vec3.directionFromRotation(-35, i * 40).scale(0.16));
        play(sl, back, "nine_strikes", 1.6f, 1f);
    }

    /** Slot 8: its own, the human head that is all mouth. */
    static void headStrikes(LivingEntity caster, ServerLevel sl, int slot, LivingEntity target, int rgb) {
        TailDevourerFxHeads.strikes(caster, sl, slot, target, rgb);
        if (slot == TailDevourerFxHeads.OWN) play(sl, chest(target), "head_strikes_own", 1f, 1f);
        else play(sl, chest(target), "head_strikes", 0.9f, 1f);
    }

    // =========================
    // The Mythical Forms
    // =========================

    /** 4 Sea Monster, 3 Hydra, 2 Angel of Devouring, 1 Chaos Gastric Juices, 0 Tail Devourer. */
    static void formBegins(LivingEntity one, ServerLevel sl, int sequence) {
        TailDevourerFxForms.begins(one, sl, sequence);
        play(sl, one.position().add(0, 1.5, 0), "form_" + sequence, sequence <= 3 ? 2.5f : 2f, 1f);
    }

    /** Every tick it is worn. */
    static void formBeats(LivingEntity one, ServerLevel sl, int sequence, int ticks) {
        TailDevourerFxForms.beats(one, sl, sequence);
        if (ticks > 30 && ticks % 40 == 0) play(sl, one.position().add(0, 1.5, 0), "form_beats_" + sequence, 0.7f, 1f);
    }

    static void formEnds(LivingEntity one, ServerLevel sl, int sequence) {
        TailDevourerFxForms.ends(one, sl);
        play(sl, one.position().add(0, 1, 0), "form_ends", 1.2f, 1f);
    }

    /** Sequence 0: the great ring bites its own tail. */
    static void ringCloses(LivingEntity one, ServerLevel sl, double radius) {
        TailDevourerFxForms.closes(one, sl, radius);
        play(sl, one.position().add(0, 2, 0), "ring_closes", 2.5f, 1f);
    }

    // =========================
    // Small ones for tastes and dishes
    // =========================

    /** Moonlit Steak: a thread of night with a cold edge of moonlight, and where it lands it is dark for a moment. */
    static void darkBolt(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        Vec3 from = mouth(caster).add(0, -0.3, 0), to = chest(target), way = to.subtract(from);
        for (int i = 0; i < 2; i++) streak(sl, from, way, i == 0 ? 0x1A1030 : 0x9FB4FF, i == 0 ? 1.1f : 0.55f, 5, i == 0 ? 0 : 0.5f, i * 0.4f);
        ParticleShapes.slashBetween(sl, STEAMY.color(tint(235, 0x120A24)).width(0.6f).lifetime(12), from, to);
        ParticleShapes.slashBetween(sl, WAVE.color(tint(220, 0x9FB4FF)).width(0.18f).lifetime(9).delay(1), from, to);
        Later.run(sl, 5, () -> {
            Vec3 at = chest(target);
            facing(sl, HOLE.scale(1.5f * signSize(target)).lifetime(11).fade(0, 5).key(0, ModelFx.pose().scale(0.2f)).key(4, ModelFx.pose().scale(1f).roll(60), ModelFx.Ease.OUT_BACK).key(11, ModelFx.pose().scale(0.3f).roll(170), ModelFx.Ease.IN), at);
            struck(sl, at, 1.3f, 0x9FB4FF);
            ParticleShapes.burst(sl, tinted(PUFF, 220, 0x1A1030).size(0.25f).endSize(0.7f), at, 9, 0.04, 0.16);
        });
        play(sl, from, "dark_bolt", 0.9f, 1f);
    }

    /** The taste of a creeper: they go off, and are still there. */
    static void creeperBurst(LivingEntity one, ServerLevel sl) {
        Vec3 middle = one.position().add(0, one.getBbHeight() * 0.5, 0);
        struck(sl, middle, 3.4f, 0xB8FF9A);
        for (int i = 0; i < 3; i++) ring(sl, ROUND_WAVE.color(tint(225 - 50 * i, i == 1 ? 0xFFFFFF : 0x6EE05A)).width(0.6f).lifetime(11).delay(i * 2), one.position(), 1.4 + 1.1 * i);
        ParticleShapes.burst(sl, tinted(PUFF, 220, 0x7CC468).size(0.4f).endSize(1.2f).lifetime(18, 8), middle, 16, 0.1, 0.34);
        ParticleShapes.burst(sl, tinted(CHIP, 255, 0x3E8A34), middle, 12, 0.16, 0.42);
        ParticleShapes.burst(sl, tinted(SPARK, 255, 0xE8FFC0), middle, 14, 0.1, 0.36);
        grounds(sl, one.position(), 1.2, 18, 0.2);
        play(sl, middle, "creeper_burst", 1.3f, 1f);
    }

    /** The taste of an enderman: gone here, there again in the same moment, a violet thread between. */
    static void enderBlink(ServerLevel sl, Vec3 from, Vec3 to) {
        for (Vec3 at : List.of(from, to)) {
            boolean there = at == to;
            Vec3 middle = at.add(0, 1, 0);
            facing(sl, HOLE.color(0xFFC8A0FF).scale(0.95f, 1.9f, 0.95f).lifetime(10).fade(0, 4).key(0, ModelFx.pose().scale(there ? 0.1f : 1f)).key(there ? 4 : 10, ModelFx.pose().scale(there ? 1f : 0.05f).roll(there ? 40 : 160), there ? ModelFx.Ease.OUT : ModelFx.Ease.IN).key(there ? 10 : 11, ModelFx.pose().scale(0.05f).roll(160), ModelFx.Ease.IN), middle);
            ParticleShapes.burst(sl, tinted(PUFF, 210, 0x2A1040).size(0.2f).endSize(0.6f), middle, 8, 0.03, 0.12);
            for (int i = 0; i < 9; i++) ParticleShapes.spawn(sl, tinted(SPARK, 255, i % 2 == 0 ? 0xD070FF : 0x8A40E0).gravity(0), middle.add(SpellFx.jitter(0.6)).add(0, SpellFx.jitter(0.8).y, 0), SpellFx.jitter(0.07));
        }
        if (from.distanceToSqr(to) > 1) ParticleShapes.slashBetween(sl, WAVE.color(tint(200, 0xB060FF)).width(0.3f).lifetime(10), from.add(0, 1, 0), to.add(0, 1, 0));
        play(sl, to.add(0, 1, 0), "ender_blink", 0.9f, 1f);
    }
}
