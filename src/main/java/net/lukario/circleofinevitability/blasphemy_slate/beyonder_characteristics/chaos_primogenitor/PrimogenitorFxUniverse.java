package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.FogVeil;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorFx.*;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorFxGiants.*;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorFxHigher.*;

/**
 * The next universe (key 7): it grows in a cracked shell over a head under a sky of its own, eats what dies, can be put out, and is born. Only
 * PrimogenitorFxHighest calls these (it plays the sounds). It is made of layers that turn at their own speeds: the shell, the night in it, two
 * galaxies, a cloud, a sun, the roots that hold it. All are drawn round one middle that hangs over the head, higher the larger it is.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
final class PrimogenitorFxUniverse {

    // =========================
    // Numbers
    // =========================
    /** It is sent every second; a piece stays so many ticks longer, so that nothing blinks. */
    private static final int PIECE = 20, LAP = 3;
    /** Its radius when it begins and when it is ready to be born, how much more a well fed one has, and what well fed is. */
    private static final float SMALLEST = 0.5f, LARGEST = 3.4f, FED_MORE = 0.35f, WELL_FED = 1000;
    /** The models are 6 blocks wide. The pieces of the shell and the ends of the roots hang so many radii under its middle, and so far over the head they stay: never before the eyes. */
    private static final float MODEL = 3f, HANGS = 1.72f, OVER_HEAD = 0.35f;
    /** The sky of it: how far away it is drawn, how often it is sent, who sees it. */
    private static final float SKY = 56;
    private static final int SKY_PIECE = 100;
    private static final double SEEN = 64;
    /** Its stars turn by so many degrees a tick, half of them the other way. */
    private static final float STARS_TURN = 0.02f;
    /** Its birth: silence, then white, then the new world; the white is as thick as that until it lifts, and what is new stays so long. */
    private static final int SILENCE = 8, LIFTS = 34, STAYS = 280;

    private static final int WHITE = 0xFFFFFF, GOLD = 0xFFE9B0, LILAC = 0xC9B0F2;
    private static final int[] SEEDS = {WHITE, GOLD, LILAC, LIGHT, 0xF2C6D6};
    private static final String TAG = "cpt_universe", SKY_TAG = "cpt_sky", CROWN_TAG = "cpt_newborn", FOG = "cp_universe";

    // =========================
    // Models
    // =========================
    private static ModelFx round(String name) {
        return solid("highest/" + name).pivot(8, 48, 8);
    }

    private static final ModelFx SHELL_OF_IT = round("cosmos_shell").frames(5).smooth(), HUSK_OF_IT = round("cosmos_husk").frames(3).smooth(), ROOTS_OF_IT = round("cosmos_roots").frames(2).smooth();
    private static final ModelFx NIGHT_IN_IT = round("cosmos_night").unshaded(), GREAT = round("cosmos_great").unshaded().seeThrough();
    private static final ModelFx DUSK = lying("highest/sky_dusk"), STARS_A = lying("highest/sky_stars_a"), STARS_B = lying("highest/sky_stars_b");
    private static final ModelFx COMET = light("highest/comet"), FIRST_LIGHT = middle("highest/first_light").unshaded(), GRASS = solid("highest/new_grass").frames(2).smooth(), TREE = solid("highest/new_tree").frames(4).smooth();
    private static final ModelFx CROWN = middle("highest/newborn_crown"), CROWN_STAR = light("highest/newborn_star");

    /** One layer of it: how it leans, how fast it turns (degrees a tick). */
    private record Layer(ModelFx model, float pitch, float roll, float turns) {}

    private static final Layer SHELL_LAYER = new Layer(SHELL_OF_IT, 7, -9, 0.35f), ROOTS_LAYER = new Layer(ROOTS_OF_IT, 0, 0, 0.12f);
    private static final List<Layer> INNER = List.of(new Layer(NIGHT_IN_IT, 0, 0, 0.1f), new Layer(GREAT, 18, 14, 1.7f), new Layer(round("cosmos_small").unshaded().seeThrough(), -30, 8, -1.2f),
            new Layer(round("cosmos_cloud").unshaded().seeThrough(), 10, -20, 0.5f), new Layer(round("cosmos_sun").unshaded().seeThrough(), 0, 0, 2.4f));

    // =========================
    // One that grows
    // =========================
    private static final class Growing {
        final long since;
        int turn, skies;
        long last, sky = -1;
        float radius = SMALLEST, grown;

        Growing(long since) {
            this.since = since;
            last = since;
        }
    }

    private static final Map<UUID, Growing> GROWING = new HashMap<>();
    /** Until when everything is white, by dimension. */
    private static final Map<ServerLevel, Long> WHITE_UNTIL = new HashMap<>();

    private PrimogenitorFxUniverse() {}

    @SubscribeEvent
    public static void onPrimogenitorFxUniverseServerStops(ServerStoppingEvent event) {
        GROWING.clear();
        WHITE_UNTIL.clear();
    }

    /** Its radius in blocks. "grown" 0 to 1, "fed" as for {@link #grows}. */
    static float radius(float grown, int fed) {
        return Mth.lerp(Mth.clamp(grown, 0, 1), SMALLEST, LARGEST) * (1 + FED_MORE * Math.min(1, fed / WELL_FED));
    }

    /** How high over the feet its middle hangs. */
    static float high(LivingEntity caster, float radius) {
        return caster.getBbHeight() + OVER_HEAD + radius * HANGS;
    }

    private static Vec3 heartOf(LivingEntity caster, Growing one) {
        return caster.position().add(0, high(caster, one.radius), 0);
    }

    /** How far its shell is open: whole at first, a crack, a gap, and at the end only pieces that hang round it. */
    private static float open(float grown) {
        return grown < 0.2f ? grown * 5 : grown < 0.6f ? 1 + (grown - 0.2f) * 2.5f : Math.min(3, 2 + (grown - 0.6f) * 2.5f);
    }

    /** It grows for one more second. */
    static void grows(LivingEntity caster, ServerLevel sl, float grown, float health, int fed) {
        long now = sl.getGameTime();
        Growing one = GROWING.get(caster.getUUID());
        if (one == null || now - one.last > 60 || now < one.last) {
            GROWING.put(caster.getUUID(), one = new Growing(now));
            begins(caster, sl);
        }
        one.last = now;
        float was = one.radius, will = Math.max(was, radius(grown + 0.025f, fed)), from = open(one.grown), to = open(grown + 0.025f);
        one.radius = will;
        one.grown = grown + 0.025f;
        int age = (int) (now - one.since), gray = Math.round(255 * Mth.lerp(Mth.clamp(health, 0, 1), 0.45f, 1));
        String last = TAG + one.turn, tag = TAG + (one.turn = (one.turn + 1) % 3);
        int color = 0xFF000000 | gray << 16 | gray << 8 | gray;
        layer(caster, sl, SHELL_LAYER, was, will, age, tag, color, from, to);
        layer(caster, sl, ROOTS_LAYER, was, will, age, tag, color, Math.min(1, age / 60f), Math.min(1, (age + PIECE) / 60f));
        for (Layer layer : INNER) layer(caster, sl, layer, was, will, age, tag, color, 0, 0);
        showOn(sl, caster, HALO.color(tint(Math.round(90 + 90 * grown), 0x8E78D8)).tag(tag).lifetime(PIECE + LAP).key(0, pose().up(high(caster, was)).forward(-was).scale(was * 2.6f)).key(PIECE + LAP, pose().up(high(caster, will)).forward(-will).scale(will * 2.6f)), Vec3.ZERO);
        Later.run(sl, 1, () -> ParticleShapes.clearModels(sl, caster, last));
        gathers(caster, sl, one);
        if (one.sky < 0 || now - one.sky >= SKY_PIECE) {
            boolean first = one.sky < 0;
            one.sky = now;
            sky(caster, sl, one, first);
        }
    }

    private static void layer(LivingEntity caster, ServerLevel sl, Layer layer, float was, float will, int age, String tag, int color, float from, float to) {
        int all = PIECE + LAP;
        float more = (float) all / PIECE, last = was + (will - was) * more, turned = age * layer.turns;
        ModelFx model = layer.model.color(color).tag(tag).lifetime(all).fade(age == 0 ? 4 : 0, 0)
                .key(0, pose().up(high(caster, was)).scale(was / MODEL).pitch(layer.pitch).roll(layer.roll).spin(turned).frame(from))
                .key(all, pose().up(high(caster, last)).scale(last / MODEL).pitch(layer.pitch).roll(layer.roll).spin(turned + layer.turns * all).frame(from + (to - from) * more));
        ParticleShapes.modelOn(sl, model, caster, Vec3.ZERO, 0, 0, 0);
    }

    /** The first moment: everything near gives a grain of light to a point over the head. */
    private static void begins(LivingEntity caster, ServerLevel sl) {
        Vec3 at = caster.position().add(0, high(caster, SMALLEST), 0);
        for (int i = 0; i < 10; i++) {
            Vec3 from = at.add(out(i / 10.0).scale(3.4)).add(0, sl.getRandom().nextDouble() * 3 - 1.4, 0);
            streak(sl, from, at.subtract(from), SEEDS[i % SEEDS.length], 0.12f, 11, 0.8);
        }
        rays(sl, at, LILAC, 4.4f, 26, 8);
        spreading(sl, ROUND_LIGHT.color(tint(200, LILAC)).width(0.5f).lifetime(18).delay(8), caster.position(), 0.6, 9);
    }

    /** Dust of stars goes round it and falls in: a little, all the time. */
    private static void gathers(LivingEntity caster, ServerLevel sl, Growing one) {
        RandomSource random = sl.getRandom();
        Later.times(sl, 0, 5, 4, i -> {
            Vec3 at = heartOf(caster, one), way = out(random.nextDouble());
            Vec3 from = at.add(way.scale(one.radius * 1.9)).add(0, (random.nextDouble() - 0.4) * one.radius, 0), round = way.cross(Spells.UP).scale(0.07 * one.radius);
            ParticleShapes.spawnFar(sl, tinted(STAR, 255, SEEDS[random.nextInt(SEEDS.length)]).size(0.09f + 0.03f * one.radius).gravity(0), from, at.subtract(from).scale(0.07).add(round));
        });
    }

    /** A dusk full of stars over everybody within 64 blocks, in the daytime too. It hangs round each of them, so nobody walks out from under it. */
    private static void sky(LivingEntity caster, ServerLevel sl, Growing one, boolean first) {
        String last = SKY_TAG + one.skies, tag = SKY_TAG + (one.skies = (one.skies + 1) % 2);
        float turned = one.last - one.since;
        for (ServerPlayer viewer : sl.players()) {
            if (viewer.distanceToSqr(caster) > SEEN * SEEN) continue;
            overhead(viewer, DUSK, tag, SKY_PIECE + 4, first ? 50 : 0, 0, 0, 0);
            overhead(viewer, STARS_A, tag, SKY_PIECE + 4, first ? 60 : 0, 0, turned * STARS_TURN, STARS_TURN);
            overhead(viewer, STARS_B, tag, SKY_PIECE + 4, first ? 80 : 0, 0, 40 - turned * STARS_TURN, -STARS_TURN);
        }
        Later.run(sl, 2, () -> { for (ServerPlayer viewer : sl.players()) ParticleShapes.clearModels(sl, viewer, last); });
    }

    /** Something of the sky, round one who looks: turned so far at first, and by so much a tick. */
    private static void overhead(ServerPlayer viewer, ModelFx what, String tag, int ticks, int comes, int goes, float from, float turns) {
        ParticleShapes.modelOnFor(viewer, what.scale(SKY).tag(tag).lifetime(ticks).fade(comes, goes).seenByWearer().key(0, pose().spin(from)).key(ticks, pose().spin(from + turns * ticks)), viewer, Vec3.ZERO, 0, 0, 0);
    }

    /** The sky of it goes out, for all who had it. */
    private static void skyGoes(ServerLevel sl, Vec3 at, int ticks) {
        for (ServerPlayer viewer : sl.players()) {
            for (int i = 0; i < 2; i++) ParticleShapes.clearModels(sl, viewer, SKY_TAG + i);
            if (viewer.distanceToSqr(at) > SEEN * SEEN * 2) continue;
            for (ModelFx part : new ModelFx[]{DUSK, STARS_A, STARS_B}) overhead(viewer, part, SKY_TAG + "goes", ticks, 0, ticks, 0, 0);
        }
    }

    // =========================
    // What happens to it
    // =========================

    /** Something that died goes into it as a comet, in a curve, and a star lights up where it goes in. */
    static void eats(LivingEntity caster, ServerLevel sl, Vec3 from) {
        Growing one = GROWING.getOrDefault(caster.getUUID(), new Growing(0));
        Vec3 way = heartOf(caster, one).subtract(from), across = way.cross(Spells.UP).lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : way.cross(Spells.UP).normalize();
        double side = (sl.getRandom().nextBoolean() ? 1 : -1) * Math.min(4, 0.6 + way.length() * 0.18);
        int rgb = SEEDS[sl.getRandom().nextInt(SEEDS.length)], flies = Mth.clamp((int) (way.length() * 0.9), 12, 34);
        String tag = "cpt_comet_" + UUID.randomUUID();
        ParticleShapes.burst(sl, tinted(MOTE, 255, rgb), from, 8, 0.05, 0.16);
        shine(sl, from, rgb, 1.6f, 10, 0);
        Later.repeat(sl, 1, flies + 1, t -> {                                       // a curve out to one side and in to wherever it is by then
            float k = (float) t / flies, ease = k * k * (3 - 2 * k);
            Vec3 goal = heartOf(caster, one).subtract(from), at = from.add(goal.scale(ease)).add(across.scale(side * Math.sin(Math.PI * ease)));
            Vec3 heading = goal.add(across.scale(side * Math.PI * Math.cos(Math.PI * ease)));
            if (t == 0) ParticleShapes.modelFacing(sl, COMET.color(tint(255, rgb)).scale(1.1f).tag(tag).lifetime(flies + 1).key(0, pose().scale(0.3f)).key(6, pose().scale(1f), Ease.OUT).key(flies, pose().scale(0.35f), Ease.IN), at, heading);
            else ParticleShapes.moveModelFacing(sl, tag, at, heading);
            if (t % 2 == 0) ParticleShapes.spawnFar(sl, tinted(MOTE, 255, rgb).gravity(0), at, heading.scale(0.004));
            if (t < flies) return true;
            rays(sl, at, rgb, 1.4f + one.radius * 0.8f, 14, 0);
            ParticleShapes.burst(sl, tinted(STAR, 255, rgb), at, 6, 0.04, 0.2);
            return false;
        });
    }

    /** A blow against it: cracks flash over its glass, and bits of the shell fly off. */
    static void hurt(LivingEntity caster, ServerLevel sl) {
        Growing one = GROWING.getOrDefault(caster.getUUID(), new Growing(0));
        float r = one.radius;
        showOn(sl, caster, AIR_CRACK.color(0xFFFFFFFF).scale(r * 1.5f).lifetime(12).fade(0, 8).key(0, pose().up(high(caster, r)).forward(r * 1.02f).roll(sl.getRandom().nextFloat() * 360).scale(0.5f)).key(3, pose().scale(1f), Ease.OUT), Vec3.ZERO);
        Vec3 at = heartOf(caster, one).add(out(sl.getRandom().nextDouble()).scale(r)).add(0, r * 0.3, 0);
        ParticleShapes.burst(sl, SHELL.size(0.14f), at, 9, 0.08, 0.26);
        ParticleShapes.burst(sl, tinted(STAR, 255, LILAC), at, 4, 0.05, 0.16);
    }

    /** Put out: every star in it dies, its shell goes gray, caves in and falls down round its caster. */
    static void dies(LivingEntity caster, ServerLevel sl) {
        Growing one = GROWING.remove(caster.getUUID());
        if (one == null) one = new Growing(0);
        for (int i = 0; i < 3; i++) ParticleShapes.clearModels(sl, caster, TAG + i);
        Vec3 at = heartOf(caster, one), ground = floor(sl, caster.position());
        float r = one.radius, falls = (float) (at.y - ground.y) - r;
        for (Layer layer : INNER) {                                                 // the light in it goes out first
            ParticleShapes.model(sl, layer.model.lifetime(14).fade(0, 6).key(0, pose().scale(r / MODEL).pitch(layer.pitch).roll(layer.roll).spin(0)).key(14, pose().scale(0.12f * r / MODEL).spin(layer.turns * 70), Ease.IN), at, 0, 0, 0);
        }
        ParticleShapes.model(sl, HUSK_OF_IT.scale(r / MODEL).lifetime(120).fade(2, 0).key(0, pose().frame(0)).key(8, pose().frame(0.12f).roll(3)).key(13, pose().frame(0.5f).roll(-3), Ease.IN).key(18, pose().frame(1).roll(0), Ease.IN)
                .key(32, pose().frame(2).up(-falls), Ease.IN).key(35, pose().up(-falls + 0.16f), Ease.OUT).key(38, pose().up(-falls), Ease.IN).key(90, pose().up(-falls)).key(120, pose().up(-falls - 0.9f), Ease.IN), at, caster.getYRot(), 0, 0);
        shine(sl, at, LILAC, r * 3.4f, 16, 6);
        Later.run(sl, 13, () -> {
            ParticleShapes.burst(sl, ASH.size(0.08f), at, 24, 0.05, 0.3);
            ParticleShapes.burst(sl, tinted(STAR, 200, LILAC).gravity(0.3f), at, 14, 0.05, 0.25);
        });
        Later.run(sl, 31, () -> {
            dust(sl, ground, 0.9f + r * 0.8f, 0xA8A49C);
            ParticleShapes.burst(sl, SHELL.color(0xFFB0AEA8).endColor(0xFFB0AEA8), ground.add(0, 0.6, 0), 14, 0.1, 0.36);
        });
        skyGoes(sl, at, 34);
    }

    // =========================
    // It is born
    // =========================

    /** Everything holds its breath, falls into one point, is white, and then it is new. */
    static void born(LivingEntity caster, ServerLevel sl, double reach) {
        Growing found = GROWING.remove(caster.getUUID()), one = found == null ? new Growing(0) : found;
        if (found == null) one.radius = LARGEST;
        for (int i = 0; i < 3; i++) ParticleShapes.clearModels(sl, caster, TAG + i);
        Vec3 at = heartOf(caster, one), feet = caster.position();
        WHITE_UNTIL.put(sl, sl.getGameTime() + LIFTS);
        fallsTogether(sl, at, one);
        Later.run(sl, SILENCE, () -> becomesWhite(sl, at, feet, reach));
        Later.run(sl, LIFTS - 4, () -> isNew(caster, sl, feet, one.radius));
    }

    /** It swells once more, and with all its stars goes into a single point; so does every light around. */
    private static void fallsTogether(ServerLevel sl, Vec3 at, Growing one) {
        float k = one.radius / MODEL;
        int ticks = SILENCE + 1;
        for (Layer layer : INNER)
            ParticleShapes.model(sl, layer.model.lifetime(ticks).key(0, pose().scale(k).pitch(layer.pitch).roll(layer.roll).spin(0)).key(3, pose().scale(k * 1.12f).spin(20 * Math.signum(layer.turns)), Ease.OUT).key(ticks, pose().scale(k * 0.03f).spin(300 * Math.signum(layer.turns)), Ease.IN), at, 0, 0, 0);
        ParticleShapes.model(sl, SHELL_OF_IT.lifetime(LIFTS).key(0, pose().scale(k).pitch(7).roll(-9).frame(3)).key(3, pose().scale(k * 1.1f), Ease.OUT).key(ticks, pose().scale(k * 0.8f).frame(2.6f), Ease.IN).key(ticks + 8, pose().scale(k * 3.4f).frame(4).spin(40), Ease.OUT), at, 0, 0, 0);
        for (int i = 0; i < 22; i++) {
            Vec3 way = out(i / 22.0 + sl.getRandom().nextDouble() * 0.03).scale(9 + sl.getRandom().nextDouble() * 7).add(0, sl.getRandom().nextDouble() * 15 - 6, 0);
            ParticleShapes.slashBetween(sl, RAY.color(tint(235, SEEDS[i % SEEDS.length])).width(0.34f).lifetime(7).sweep(4).delay(i % 3), at.add(way), at.add(way.scale(0.06)));
        }
    }

    /** The first light: a ball of it runs outward over everything, and whoever it reaches sees nothing but white. */
    private static void becomesWhite(ServerLevel sl, Vec3 at, Vec3 feet, double reach) {
        int runs = 12;
        rays(sl, at, WHITE, 26, 12, 0);
        ParticleShapes.model(sl, FIRST_LIGHT.scale((float) reach * 2).lifetime(LIFTS - SILENCE + 10).fade(0, 14).key(0, pose().scale(0.004f)).key(3, pose().scale(0.05f), Ease.IN).key(runs, pose().scale(1f), Ease.IN), at, 0, 0, 0);
        spreading(sl, ROUND_LIGHT.color(tint(255, WHITE)).width(1.6f).lifetime(10), feet, 1, 30);
        for (ServerPlayer viewer : sl.players()) {
            double far = viewer.position().distanceTo(at);
            if (far > reach) continue;
            int when = Math.max(2, (int) Math.round(runs * Math.cbrt(far / reach)));     // the ball runs with Ease.IN: it is there after so many ticks
            Later.run(sl, when, () -> FogVeil.show(viewer, FOG, WHITE, 0, 1.2f, LIFTS - SILENCE - when + 2));
            Later.run(sl, LIFTS - SILENCE, () -> FogVeil.show(viewer, FOG, WHITE, 3, 26, 16));
            Later.run(sl, LIFTS - SILENCE + 12, () -> FogVeil.show(viewer, FOG, 0xFFF8E4, 14, 90, 40));
        }
        Later.run(sl, runs, () -> {                                                 // nobody sees the old sky go
            for (ServerPlayer viewer : sl.players()) for (int i = 0; i < 2; i++) ParticleShapes.clearModels(sl, viewer, SKY_TAG + i);
        });
    }

    /** What stands there when the white lifts: grass, flowers, young trees in blossom, a galaxy over all of it, and a quiet rain of petals and shell. */
    private static void isNew(LivingEntity caster, ServerLevel sl, Vec3 feet, float radius) {
        RandomSource random = sl.getRandom();
        for (int i = 0; i < 90; i++) {
            Vec3 off = out(i * 0.381966).scale(1.4 + 2.7 * Math.sqrt(i));     // the way seeds lie in a sunflower: even, and never in rows
            Vec3 spot = floor(sl, feet.add(off));
            int comes = (int) (off.length() * 0.7);
            ParticleShapes.model(sl, GRASS.scale(1.1f + random.nextFloat() * 0.6f).delay(comes).lifetime(STAYS - comes).fade(0, 30).key(0, pose().frame(0).scale(0.4f)).key(16, pose().frame(1).scale(1f), Ease.OUT_BACK), spot, random.nextFloat() * 360, 0, 0);
        }
        for (int i = 0; i < 34; i++) {
            Vec3 off = out(i * 0.381966 + 0.2).scale(2.4 + 2.6 * Math.sqrt(i));
            blossom(sl, floor(sl, feet.add(off)), BLOOMS.get(i % BLOOMS.size()).model(), 1.0f + random.nextFloat() * 0.5f, STAYS - 30, 8 + (int) (off.length() * 0.9));
        }
        Vec3 look = Spells.flatLook(caster), right = Spells.rightOf(caster);
        double[][] trees = {{8, 4.6, 2.3}, {5.5, -6.5, 1.5}, {-6, 7, 1.8}, {-8, -4.5, 2.1}, {14, -3, 2.6}};
        for (int i = 0; i < trees.length; i++) {
            Vec3 spot = floor(sl, feet.add(look.scale(trees[i][0])).add(right.scale(trees[i][1])));
            ParticleShapes.model(sl, TREE.scale((float) trees[i][2]).delay(4 + 5 * i).lifetime(STAYS - 20 - 5 * i).fade(0, 30).key(0, pose().frame(0).scale(0.5f)).key(12, pose().frame(1).scale(0.9f), Ease.OUT).key(28, pose().frame(2).scale(0.96f), Ease.IN_OUT).key(46, pose().frame(3).scale(1f), Ease.OUT_BACK)
                    .key(110, pose().roll(1.4f), Ease.IN_OUT).key(180, pose().roll(-1.2f), Ease.IN_OUT).key(STAYS - 20 - 5 * i, pose().roll(0), Ease.IN_OUT), spot, i * 77, 0, 0);
        }
        spreading(sl, ROUND_LEAVES.color(tint(255, WHITE)).width(1.6f).lifetime(26).delay(6), feet, 1.5, 28);
        for (ServerPlayer viewer : sl.players()) if (viewer.distanceToSqr(feet) < SEEN * SEEN) newSky(viewer);
        ParticleShapes.model(sl, SHELL_OF_IT.scale(5).lifetime(200).fade(10, 50).key(0, pose().frame(4).up(17)).key(200, pose().frame(4).up(3).spin(50)), feet, 0, 0, 0);
        rains(sl, feet);
    }

    /** The new sky of one who looks: its stars, and the great galaxy as wide as a quarter of it, turning slowly. */
    private static void newSky(ServerPlayer viewer) {
        overhead(viewer, DUSK, SKY_TAG + "new", STAYS, 0, 80, 0, 0);
        overhead(viewer, STARS_A, SKY_TAG + "new", STAYS, 6, 90, 0, STARS_TURN);
        overhead(viewer, STARS_B, SKY_TAG + "new", STAYS, 6, 90, 40, -STARS_TURN);
        ParticleShapes.modelOnFor(viewer, GREAT.scale(7.4f).tag(SKY_TAG + "new").lifetime(STAYS).fade(10, 70).seenByWearer().key(0, pose().pitch(-34).roll(16).scale(0.7f).spin(0)).key(50, pose().scale(1f).spin(26), Ease.OUT).key(STAYS, pose().spin(70)),
                viewer, new Vec3(-9, 33, 24), 0, 0, 0);
    }

    /** Petals, seeds that fly, a feather, bits of shell: for as long as it is new, less and less. */
    private static void rains(ServerLevel sl, Vec3 feet) {
        RandomSource random = sl.getRandom();
        Later.repeat(sl, 3, STAYS - 60, t -> {
            for (int i = 0; i < (t < 120 ? 6 : 3); i++) {
                Vec3 at = feet.add(out(random.nextDouble()).scale(15 * Math.sqrt(random.nextDouble()))).add(0, 4 + random.nextDouble() * 6, 0);
                int kind = random.nextInt(9);
                ParticleShapes.spawn(sl, kind == 0 ? FEATHER : kind < 3 ? SHELL.gravity(0.05f).friction(0.9f).lifetime(60, 20) : kind < 5 ? FLUFF : PETAL.color(tint(255, i % 2 == 0 ? ROSE : EGGSHELL)).endColor(tint(0, ROSE)).lifetime(70, 30), at, new Vec3(0.02, -0.03, 0.015));
            }
            ParticleShapes.spawn(sl, tinted(MOTE, 255, t % 2 == 0 ? LIGHT : GOLD).lifetime(50, 20), feet.add(out(random.nextDouble()).scale(1 + 10 * random.nextDouble())).add(0, 0.3, 0), new Vec3(0, 0.03, 0));
            return true;
        });
    }

    // =========================
    // Newborn
    // =========================

    /** So many ticks until the white has lifted here: what is shown before is seen by nobody. */
    static int whiteFor(ServerLevel sl) {
        return (int) Mth.clamp(WHITE_UNTIL.getOrDefault(sl, 0L) - sl.getGameTime(), 0, LIFTS);
    }

    /** A crown of eggshell and shoots over the head, a small star that beats in it, and light that rises round the feet. */
    static void newborn(LivingEntity one, ServerLevel sl, int ticks) {
        float size = 0.9f * signSize(one);
        double high = over(one, 0.42 * size).y;
        keep(sl, one, CROWN_TAG, ticks, 60, high, (from, life) -> {
            ModelFx crown = CROWN.scale(size).key(0, pose().spin(from * 1.5f).up(from == 0 ? 0.8f : 0).scale(from == 0 ? 0.2f : 1));
            return from == 0 ? crown.key(10, pose().up(0).scale(1f), Ease.OUT_BACK).key(life, pose().spin((from + life) * 1.5f)) : crown.key(life + LAP, pose().spin((from + life + LAP) * 1.5f));
        });
        keep(sl, one, CROWN_TAG + "_star", ticks, 60, high, (from, life) -> {
            ModelFx star = CROWN_STAR.scale(size);
            for (int t = 0; t < life; t += 20) star = star.key(t, pose().scale(0.85f).spin((from + t) * -2f)).key(t + 5, pose().scale(1.2f), Ease.OUT);
            return star.key(life + LAP, pose().scale(0.85f).spin((from + life) * -2f), Ease.IN_OUT);
        });
        rays(sl, one.position().add(0, high, 0), GOLD, 2.6f * size, 26, 4);
        inView(one, CROWN_STAR.scale(0.2f).lifetime(60).fade(4, 20).key(0, pose().forward(0.95f).up(0.8f).scale(0.4f)).key(12, pose().up(0.44f).scale(1.2f), Ease.OUT_BACK).key(20, pose().scale(0.9f)).key(60, pose().spin(90)));
        spreading(sl, ROUND_LIGHT.color(tint(220, LIGHT)).width(0.4f).lifetime(16), one.position(), 0.3, 1.7 * wide(one));
        for (int i = 0; i < 8; i++) ParticleShapes.spawn(sl, i % 2 == 0 ? SHELL : PETAL.color(tint(255, ROSE)).endColor(tint(0, ROSE)), one.position().add(0, one.getBbHeight(), 0).add(SpellFx.jitter(0.3)), out(i / 8.0).scale(0.09).add(0, 0.08, 0));
        Later.times(sl, 12, 12, Math.max(1, ticks / 12 - 2), i -> {
            if (one.isAlive() && one.level() == sl) ParticleShapes.spawn(sl, tinted(MOTE, 230, i % 2 == 0 ? LIGHT : GOLD), one.position().add(out(i * 0.38).scale(0.55 * wide(one))).add(0, 0.1, 0), new Vec3(0, 0.05, 0));
        });
    }
}
