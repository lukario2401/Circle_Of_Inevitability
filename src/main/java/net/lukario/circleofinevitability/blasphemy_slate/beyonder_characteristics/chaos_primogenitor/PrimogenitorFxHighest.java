package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.FogVeil;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LooseItem;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorFx.*;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorFxGiants.*;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorFxHigher.*;

/**
 * Looks and sounds of key 7 of the Chaos Primogenitor Pathway (Reality, Life, Original Sin). The abilities only call these.
 *
 * Models: tools/model_gen/chaos_primogenitor, shelf 'highest' (reality.py, endless.py, sins.py, universe.py say what each one is). What walks over a
 * hidden mob: PrimogenitorFxGiants. The Next Universe: PrimogenitorFxUniverse. Every sound is played here. See one with /chaosprimogenitorfxhighest.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
final class PrimogenitorFxHighest {

    // =========================
    // Colours and models
    // =========================
    /** Hard light, the dust of the pillar, the light of seeds, the lilac of the old sin. */
    private static final int REAL = 0xF4F8FF, STONE_DUST = 0xB4AEA2, SEED_LIGHT = 0xE8F2B0, SIN = 0xB79AE6;

    private static ModelFx big(String name) {
        return solid("highest/" + name);
    }

    private static ModelFx mid(String name) {
        return middle("highest/" + name);
    }

    private static ModelFx glowing(String name) {
        return light("highest/" + name);
    }

    private static ModelFx hard(String name) {
        return big(name).unshaded();
    }

    private static final ModelFx PILLAR = big("pillar").frames(2).smooth(), PILLAR_NIGHT = hard("pillar_night").frames(2).smooth(), GROUND_CRACKS = big("ground_cracks").seeThrough(), SLABS = big("slab_up").frames(2).smooth(), RIM = hard("real_rim");
    private static final ModelFx WAKING = mid("waking_eyes").frames(4).smooth(), WAKE_RING = mid("wake_ring").seeThrough(), CAGE = hard("real_cage").pivot(8, 8, 8).frames(3).smooth(), BANDS = big("iron_bands").frames(3).smooth();
    private static final ModelFx HEAVY = big("heavy"), GRIPS = big("ground_grips").frames(3).smooth(), FAR_RULE = lying("highest/far_rule"), FAR_END = hard("far_end"), JAR = big("bell_jar").seeThrough(), JAR_KNOB = big("bell_knob");
    private static final ModelFx DULL_BLADE = big("dull_blade").pivot(8, 17, 8).frames(3).smooth(), STONE_SPIKES = big("stone_spikes").frames(3).smooth();
    private static final ModelFx CELL = mid("cell").frames(5).smooth().seeThrough(), CELL_HEART = glowing("cell_heart").frames(5).smooth(), TWIN_SEEDS = big("twin_seeds"), OVERGROWN = big("overgrown").frames(6).smooth();
    private static final ModelFx HUSK_TALL = big("husk_tall").frames(3).smooth(), HUSK_LOW = big("husk_low").frames(3).smooth(), LIFE_LIGHT = glowing("life_light"), DAWN = big("dawn").frames(6).smooth(), OTHER_SELF = mid("self_mask").frames(4).smooth();
    private static final ModelFx EGGS_AROUND = big("attack_eggs").frames(2).smooth(), EYE = mid("born_eye").frames(3).smooth(), LIMP = mid("limp_blade").frames(6).smooth();
    private static final ModelFx[] SINS = new ModelFx[7];
    private static final ModelFx SIN_CROWN = mid("sin_crown").frames(3).smooth(), SIN_ROOT = big("sin_root").pivot(8, 0, 72).frames(3).smooth(), VEINS_OF_INK = big("ink_veins").frames(3).smooth().seeThrough(), YEAR = lying("highest/year");
    private static final ModelFx UNBORN = big("unborn_shell").frames(7).smooth(), UNBORN_EGG = big("unborn_egg"), UNBORN_STAR = lying("highest/unborn_star");
    private static final ModelFx SIDE_TWIGS = solid("forms/edge_twigs").frames(2).smooth();

    static {
        for (int i = 0; i < SINS.length; i++) SINS[i] = big("sin_" + (i + 1)).pivot(8, 9, 8);
    }

    // =========================
    // What is there for a while
    // =========================
    private static final String CAGE_TAG = "cpt_cage", BANDS_TAG = "cpt_bands", GROWN_TAG = "cpt_grown", EGGS_TAG = "cpt_eggs", CROWN_TAG = "cpt_sin", ROOTS_TAG = "cpt_sin_roots_", MARK_TAG = "cpt_mark", MARK_SEEN_TAG = "cpt_mark_seen", YEARS_TAG = "cpt_years", SHELL_TAG = "cpt_unborn", PILLAR_TAG = "cpt_pillar_";
    /** What is sent again on a body takes the next of so many tags. */
    private static final int TAGS = 3;
    /** Sent pieces overlap by so many ticks. */
    private static final int LAP = 3;

    /** Which tag something has now, by body and kind; when somebody was last shown the cage; how many sins their mark shows; the pillars that stand. */
    private static final Map<String, Integer> TURNS = new HashMap<>();
    private static final Map<UUID, Long> CAGED = new HashMap<>();
    private static final Map<UUID, Integer> MARKED = new HashMap<>();
    private static final Map<UUID, Long> PILLARS = new HashMap<>();
    /** The weapons that fight for whoever holds them. */
    private static final Map<UUID, Learnt> LEARNT = new HashMap<>();

    private PrimogenitorFxHighest() {}

    @SubscribeEvent
    public static void onPrimogenitorFxHighestServerStops(ServerStoppingEvent event) {
        TURNS.clear();
        CAGED.clear();
        MARKED.clear();
        PILLARS.clear();
        LEARNT.clear();
    }

    /** The next tag for something that is sent again on this body; what it had before goes a tick later, so nothing blinks. */
    private static String again(ServerLevel sl, Entity one, String tag) {
        String key = one.getUUID() + tag;
        int last = TURNS.getOrDefault(key, 0), now = (last + 1) % TAGS;
        TURNS.put(key, now);
        Later.run(sl, 1, () -> ParticleShapes.clearModels(sl, one, tag + last));
        Later.run(sl, 200, () -> TURNS.remove(key, now));
        return tag + now;
    }

    private static void takeOff(ServerLevel sl, Entity one, String tag) {
        TURNS.remove(one.getUUID() + tag);
        for (int i = 0; i < TAGS; i++) ParticleShapes.clearModels(sl, one, tag + i);
    }

    /** How far a thing that always turns has turned by now: so it goes on turning over all its pieces. */
    private static float turned(ServerLevel sl, float each) {
        return (float) (sl.getGameTime() % 36000L * (double) each % 360);
    }

    /** At a place, for everyone but whoever stands in the middle of it: it would be before their very eyes. */
    private static void placed(ServerLevel sl, ModelFx model, Vec3 at, float yaw, double near) {
        for (ServerPlayer viewer : sl.players()) {
            double away = viewer.getEyePosition().distanceToSqr(at);
            if (away > near * near && away < 160 * 160) ParticleShapes.modelFor(viewer, model, at, yaw, 0, 0);
        }
    }

    /** The same colour, half way to white: a dark thing's eye is still seen. */
    private static int pale(int rgb) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        return (r + 255) / 2 << 16 | (g + 255) / 2 << 8 | (b + 255) / 2;
    }

    /** Small things that come out of a body: out of a player's they come lower down, not before their eyes. */
    private static Vec3 clearOfEyes(LivingEntity one, Vec3 at) {
        return one instanceof ServerPlayer ? new Vec3(at.x, Math.min(at.y, one.getY() + 0.35 * one.getBbHeight()), at.z) : at;
    }

    /** At both lower corners of one's own view. */
    private static void inCorners(LivingEntity one, ModelFx model, float right, float up, int ticks) {
        for (int side = -1; side <= 1; side += 2)
            inView(one, (side < 0 ? model : model.mirrored()).lifetime(ticks).fade(3, ticks / 3).key(0, pose().forward(0.9f).right(right * side * 1.3f).up(up - 0.25f)).key(Math.min(12, ticks / 3), pose().right(right * side).up(up), Ease.OUT));
    }

    // =========================
    // Reality
    // =========================
    /** The pillar is 30 blocks high and comes from so high up. It is sent again so often. */
    private static final float PILLAR_FROM = 100;
    private static final double CLOUDS = 50;
    private static final int PILLAR_PIECE = 100;
    /** The rim is made of pieces of 6 blocks. */
    private static final double RIM_PIECE = 6;

    /** The same pillar looks the same way while it falls, stands and crumbles. */
    private static float pillarYaw(Vec3 at) {
        return (float) Math.floorMod(Math.round(at.x * 37 + at.z * 91), 360);
    }

    private static void pillar(ServerLevel sl, Vec3 at, UnaryModel moves) {
        ParticleShapes.model(sl, moves.of(PILLAR), at, pillarYaw(at), 0, 0);
        ParticleShapes.model(sl, moves.of(PILLAR_NIGHT), at, pillarYaw(at), 0, 0);
    }

    /** How high its foot is after this share (0 to 1) of its fall: fast from the beginning, and always faster. */
    private static float pillarUp(float k) {
        return PILLAR_FROM * (1 - 0.8f * k - 0.2f * k * k);
    }

    /** The same keys for every model something is made of. */
    @FunctionalInterface
    private interface UnaryModel {
        ModelFx of(ModelFx model);
    }

    /** A broken pillar, as wide as a house, falls out of the sky and strikes the ground there after so many ticks. */
    static void pillarFalls(LivingEntity caster, ServerLevel sl, Vec3 at, int ticks) {
        pillar(sl, at, model -> model.lifetime(ticks + 2).key(0, pose().frame(1).up(PILLAR_FROM).roll(5).pitch(-3)).key(ticks / 3, pose().up(pillarUp(1 / 3f))).key(ticks * 2 / 3, pose().up(pillarUp(2 / 3f)))
                .key(ticks, pose().up(0).roll(0).pitch(0)).key(ticks + 2, pose()));
        Vec3 sky = at.add(0, CLOUDS, 0);
        for (int i = 0; i < 40; i++) {                                              // clouds gather over the place, and part round it when it comes through
            Vec3 way = out(i / 20.0 + 0.02 * (i / 20));
            boolean part = i >= 20;
            Later.run(sl, part ? ticks * 2 / 5 : 0, () -> ParticleShapes.spawnFar(sl, tinted(PUFF, 225, part ? 0xF4F2F6 : 0xB9B7C4).size(4.8f).endSize(9f).lifetime(30, 12).gravity(0), sky.add(way.scale(part ? 5 : 3)).add(0, part ? -2 : 1, 0), way.scale(part ? 0.85 : 0.1)));
        }
        // its shadow lies on the ground first, and gets small and black
        ParticleShapes.model(sl, HALO.pivot(8, 8, 8).color(tint(235, INK)).scale(9).lifetime(ticks).fade(5, 0).key(0, pose().pitch(90).scale(2.4f)).key(ticks, pose().pitch(90).scale(1f), Ease.IN), at.add(0, 0.12, 0), 0, 0, 0);
        spreading(sl, ROUND_LIGHT.color(tint(220, REAL)).width(0.5f).lifetime(ticks), at, 11, 4.4);
        Later.times(sl, 4, 2, Math.max(1, (ticks - 6) / 2), i -> {                  // the air it pushes before it, and what breaks off it
            float k = (float) (4 + 2 * i) / ticks;
            double high = pillarUp(k);
            for (int n = 0; n < 3; n++) {
                Vec3 side = out(sl.getRandom().nextDouble()).scale(3.4 + sl.getRandom().nextDouble());
                if (high < 34) ParticleShapes.slashBetween(sl, WIND.color(tint(210, 0xF0F0F4)).width(0.7f).lifetime(8).sweep(3), at.add(side).add(0, high + 18, 0), at.add(side).add(0, high + 2, 0));
                ParticleShapes.spawnFar(sl, CHIP.size(0.35f).lifetime(30, 8).gravity(1.5f), at.add(side).add(0, high + 6, 0), new Vec3(side.x * 0.03, -1.4, side.z * 0.03));
            }
            if (k > 0.5) for (int n = 0; n < 4; n++) {
                Vec3 way = out(sl.getRandom().nextDouble());
                ParticleShapes.spawn(sl, tinted(PUFF, 150, DUST), at.add(way.scale(3)).add(0, 0.15, 0), way.scale(0.25 * k));
            }
        });
        Later.run(sl, ticks, () -> strikesTheGround(sl, at));
        play(sl, at, "pillar_falls", 4, 1);
    }

    /** It is in the ground: slabs stand up round it, cracks run out, a wall of dust goes over everything. */
    private static void strikesTheGround(ServerLevel sl, Vec3 at) {
        ParticleShapes.model(sl, GROUND_CRACKS.scale(9.5f, 1, 9.5f).lifetime(420).fade(0, 60).key(0, pose().scale(0.4f)).key(4, pose().scale(1f), Ease.OUT), at.add(0, 0.05, 0), pillarYaw(at), 0, 0);
        for (int i = 0; i < 2; i++)
            ParticleShapes.model(sl, SLABS.scale(4.4f + 1.9f * i, 3.0f - 0.8f * i, 4.4f + 1.9f * i).delay(i * 2).lifetime(400 - 2 * i).key(0, pose().frame(0)).key(4, pose().frame(1), Ease.OUT_BACK).key(340, pose().frame(1).up(0)).key(398 - 2 * i, pose().frame(0.2f).up(-0.8f), Ease.IN), at, 40 * i, 0, 0);
        spreading(sl, ROUND_SMOKE.color(tint(235, STONE_DUST)).width(3.2f).lifetime(18), at, 3, 26);
        spreading(sl, ROUND_LIGHT.color(tint(255, REAL)).width(1.1f).lifetime(12), at, 2, 24);
        Later.times(sl, 0, 2, 3, wave -> {                                          // three waves of dust, the first low and fast, the last high and slow
            for (int i = 0; i < 22; i++) {
                Vec3 way = out((i + wave * 0.5) / 22.0);
                ParticleShapes.spawnFar(sl, tinted(PUFF, 225, STONE_DUST).size(1.7f + 0.8f * wave).endSize(4.6f + wave).lifetime(30 + 5 * wave, 14).gravity(-0.02f), at.add(way.scale(5)).add(0, 0.8 + 1.3 * wave, 0), way.scale(1.15 - 0.3 * wave + 0.2 * sl.getRandom().nextDouble()).add(0, 0.05 + 0.1 * wave, 0));
                if (wave < 2) ParticleShapes.spawnFar(sl, (i % 2 == 0 ? CHIP : SOIL).size(0.3f).lifetime(36, 12), at.add(way.scale(4.6)).add(0, 0.4, 0), way.scale(0.3 + 0.3 * sl.getRandom().nextDouble()).add(0, 0.7 + 0.6 * sl.getRandom().nextDouble(), 0));
            }
        });
        shine(sl, at.add(0, 3, 0), REAL, 15, 10, 0);
    }

    /** It stands there for that long, broken off high above, and the ground around it is real: a rim of hard light. */
    static void pillarStands(ServerLevel sl, Vec3 at, double radius, int ticks, UUID id) {
        PILLARS.put(id, sl.getGameTime());
        int pieces = (int) Math.ceil(Math.TAU * radius / RIM_PIECE);
        float long1 = (float) (Math.TAU * radius / pieces / RIM_PIECE) * 1.01f;
        Later.repeat(sl, PILLAR_PIECE, ticks, t -> {
            if (!PILLARS.containsKey(id)) return false;
            boolean first = t == 0, last = t + PILLAR_PIECE >= ticks;
            int life = (last ? ticks - t : PILLAR_PIECE) + LAP, turn = t / PILLAR_PIECE % 2;
            String tag = PILLAR_TAG + id + turn, old = PILLAR_TAG + id + (1 - turn);
            pillar(sl, at, model -> first ? model.tag(tag).lifetime(life).key(0, pose().frame(1).up(-0.4f)).key(3, pose().up(0.1f), Ease.OUT).key(6, pose().up(0), Ease.IN_OUT) : model.tag(tag).lifetime(life).key(0, pose().frame(1)));
            for (int i = 0; i < pieces; i++) {
                Vec3 way = out((i + 0.5) / pieces), spot = floor(sl, at.add(way.scale(radius)));
                ModelFx rim = RIM.scale(long1, 1, long1).tag(tag).lifetime(life);
                ParticleShapes.model(sl, first ? rim.delay(8 + i % 5 * 2).key(0, pose().up(-2.4f)).key(9, pose().up(0.02f), Ease.OUT_BACK) : rim.key(0, pose().up(0.02f)), spot, Spells.yawOf(way), 0, 0);
            }
            Later.run(sl, 1, () -> ParticleShapes.clearModels(sl, at, old));
            return !last;
        });
        Later.times(sl, 6, 14, Math.max(1, ticks / 14 - 1), i -> {                  // grit rains off it, and light climbs out of the rim
            if (!PILLARS.containsKey(id)) return;
            RandomSource random = sl.getRandom();
            for (int n = 0; n < (i < 4 ? 7 : 2); n++) {
                Vec3 side = out(random.nextDouble()).scale(4.1);
                ParticleShapes.spawnFar(sl, n % 3 == 0 ? tinted(PUFF, 150, STONE_DUST).size(0.4f).gravity(0.4f) : CHIP.size(0.14f).lifetime(40, 14), at.add(side).add(0, 8 + 18 * random.nextDouble(), 0), side.scale(0.012));
            }
            for (int n = 0; n < 4; n++) ParticleShapes.spawnFar(sl, tinted(MOTE, 255, REAL).lifetime(34, 14), at.add(out(random.nextDouble()).scale(radius)).add(0, 0.2, 0), new Vec3(0, 0.05, 0));
        });
        play(sl, at, "pillar_stands", 2, 1);
    }

    /** Something that is not real is refused near it: a step through space, a hiding place, an illusion. */
    static void onlyReal(LivingEntity target, ServerLevel sl) {
        long now = sl.getGameTime(), last = CAGED.getOrDefault(target.getUUID(), -100L);
        if (now >= last && now - last < 30) return;                                 // it is called again and again while somebody is held
        CAGED.put(target.getUUID(), now);
        Later.run(sl, 31, () -> CAGED.remove(target.getUUID(), now));
        float w = target.getBbWidth() * 1.4f + 0.1f, h = target.getBbHeight() * 1.12f;
        ModelFx shuts = CAGE.lifetime(26).fade(2, 7).key(0, pose().frame(0).scale(1.25f)).key(5, pose().frame(1).scale(1), Ease.IN).key(7, pose().scale(0.95f), Ease.OUT).key(10, pose().scale(1), Ease.IN_OUT).key(17, pose().frame(1)).key(26, pose().frame(2), Ease.OUT);
        ParticleShapes.modelOn(sl, shuts.scale(w, h, w).unseenByWearer(), target, new Vec3(0, target.getBbHeight() * 0.5, 0), 0, 0, 0);
        inView(target, shuts.scale(2.3f, 1.35f, 0.1f).key(0, pose().forward(1f)));
        Later.run(sl, 5, () -> ParticleShapes.burst(sl, tinted(GLINT, 255, REAL), chest(target), 3, 0.02, 0.1));
        play(sl, chest(target), "only_real", 0.9f, 1);
    }

    /** It crumbles. */
    static void pillarEnds(ServerLevel sl, Vec3 at, UUID id) {
        PILLARS.remove(id);
        for (int i = 0; i < 2; i++) ParticleShapes.clearModels(sl, at, PILLAR_TAG + id + i);
        pillar(sl, at, model -> model.lifetime(150).fade(0, model == PILLAR ? 6 : 60).key(0, pose().frame(1)).key(5, pose().frame(0.97f).roll(0.8f)).key(9, pose().frame(0.93f).roll(-0.6f)).key(34, pose().frame(0).roll(0), Ease.IN)
                .key(37, pose().up(0.25f), Ease.OUT).key(40, pose().up(0), Ease.IN).key(100, pose().up(0)).key(150, pose().up(-6.5f), Ease.IN));
        spreading(sl, ROUND_LIGHT.color(tint(230, REAL)).width(0.8f).lifetime(20), at, 24, 5);
        Later.times(sl, 6, 4, 8, i -> {
            for (int n = 0; n < 5; n++) {
                Vec3 way = out(sl.getRandom().nextDouble());
                ParticleShapes.spawnFar(sl, tinted(PUFF, 215, STONE_DUST).size(1.0f).endSize(2.8f).lifetime(34, 14), at.add(way.scale(3.6)).add(0, 16 - 2.1 * i + sl.getRandom().nextDouble() * 3, 0), way.scale(0.16));
                ParticleShapes.spawnFar(sl, CHIP.size(0.2f).lifetime(30, 12), at.add(way.scale(4)).add(0, 18 - 2 * i, 0), way.scale(0.2).add(0, 0.1, 0));
            }
        });
        Later.run(sl, 32, () -> {
            spreading(sl, ROUND_SMOKE.color(tint(225, STONE_DUST)).width(2.8f).lifetime(18), at, 4, 20);
            dust(sl, at, 6, STONE_DUST);
        });
        play(sl, at, "pillar_ends", 3, 1);
    }

    /** Whatever was looked at opens its eyes. */
    static void spiritWakes(LivingEntity caster, ServerLevel sl, Vec3 at) {
        Vec3 spot = at.add(0, 0.5, 0);
        int ticks = 46;
        facing(sl, WAKING.scale(1.25f).lifetime(ticks).fade(3, 6).during(0, 0, pose().frame(0).forward(0.9f).scale(0.7f)).during(0, 5, pose().scale(0.86f), Ease.OUT).during(5, 9, pose().frame(1.1f)).during(9, 15, pose().frame(2).scale(1f), Ease.OUT_BACK)
                .during(26, 28, pose().frame(1)).during(28, 30, pose().frame(2)).during(38, 44, pose().frame(3), Ease.IN).during(40, 46, pose().scale(0.8f), Ease.IN), spot);
        facing(sl, WAKE_RING.scale(1.15f).lifetime(34).fade(1, 16).key(0, pose().forward(0.55f).scale(0.2f)).key(9, pose().scale(0.8f).roll(4), Ease.OUT).key(34, pose().scale(1.12f).roll(12), Ease.OUT), spot);
        rays(sl, spot, LIGHT, 3.2f, 26, 9);
        thread(sl, hand(caster), spot, LIGHT, 0.1f, 14);
        ParticleShapes.burst(sl, CHIP, spot, 7, 0.05, 0.18);
        Later.run(sl, 9, () -> ParticleShapes.burst(sl, tinted(MOTE, 255, LIGHT), spot, 10, 0.05, 0.16));
        play(sl, at, "spirit_wakes", 1.2f, 1);
    }

    /** A giant over a hidden mob, about 5 blocks tall, for that long: stone, earth, metal, ice, wood (a tree that walks). */
    static void giant(LivingEntity giant, ServerLevel sl, String matter, int ticks) {
        rises(giant, sl, matter, ticks);
        play(sl, giant.position(), "giant_" + matter, 1.6f, 1);
    }

    /** It strikes. */
    static void giantStrikes(LivingEntity giant, LivingEntity target, ServerLevel sl, String matter) {
        strikes(giant, target, sl, matter);
        play(sl, target.position(), "giant_strikes_" + matter, 1.4f, 1);
    }

    /** It falls apart. */
    static void giantFalls(ServerLevel sl, Vec3 at, String matter) {
        falls(sl, at, matter);
        play(sl, at, "giant_falls_" + matter, 1.6f, 1);
    }

    // ----- weapons with a will -----

    /** A blow of a weapon that fights by itself: one a second. Its ticks: on its way out, round to the next side, drawn back, in. */
    private static final int ROUND_OF_BLOWS = 20, GOES_OUT = 5, DRAWS_BACK = 13;
    /** How far from the chest it circles. */
    private static final double CIRCLES = 1.9;
    /** From one blow to the next it goes so far round (degrees). */
    private static final double NEXT_SIDE = 137;

    private static ItemStack held(LivingEntity one) {
        return one.getMainHandItem().isEmpty() ? one.getOffhandItem() : one.getMainHandItem();
    }

    /** The weapon leaves the hand and fights its owner for that long. */
    static void armsItself(LivingEntity caster, LivingEntity target, ServerLevel sl, int ticks) {
        float size = 0.85f + 0.3f * signSize(target);
        Vec3 hand = hand(target);
        LooseItem weapon = LooseItem.show(sl, held(target), hand, target.getLookAngle(), size, ticks + 4);
        double start = Math.toRadians(target.getYRot()) + 0.6;
        double far = CIRCLES + target.getBbWidth() * 0.5;
        Later.repeat(sl, 2, ticks + 1, t -> {
            if (!target.isAlive() || target.level() != sl) {
                weapon.end();
                return false;
            }
            Vec3 heart = chest(target);
            if (t < ROUND_OF_BLOWS - 6) wrestsFree(target, weapon, hand(target), t);
            else if (t > ticks - 8) weapon.to(weapon.at().lerp(hand(target), 0.45), target.getLookAngle());
            else strikesRound(sl, weapon, heart, start, far, t, target);
            return true;
        }, weapon::end);
        Later.repeat(sl, 40, ticks - 10, t -> {                                     // it has an eye now
            if (!weapon.isThere()) return false;
            showOn(sl, weapon.body(), EYE.color(0xFFFFE6B8).scale(0.34f).lifetime(40 + LAP).fade(t == 0 ? 2 : 0, 0).during(0, 0, pose().forward(0.13f).up(-0.1f).frame(t == 0 ? 0 : 1)).during(t == 0 ? 6 : 0, t == 0 ? 11 : 0, pose().frame(1), Ease.OUT_BACK)
                    .during(20, 22, pose().frame(0)).during(22, 24, pose().frame(1)).during(30, 33, pose().frame(2)).during(36, 38, pose().frame(1)), Vec3.ZERO);
            return true;
        });
        ParticleShapes.burst(sl, tinted(GLINT, 255, STEEL), hand, 3, 0.03, 0.1);
        thread(sl, hand(caster), hand, LIGHT, 0.08f, 12);
        play(sl, hand, "arms_itself", 1, 1);
    }

    /** It twists in the grip, once to each side, and is out over the shoulder. */
    private static void wrestsFree(LivingEntity owner, LooseItem weapon, Vec3 hand, int t) {
        Vec3 right = Spells.rightOf(owner), look = Spells.flatLook(owner);
        double k = Mth.clamp((t - 4) / 8.0, 0, 1), ease = k * k * (3 - 2 * k);
        Vec3 shoulder = owner.position().add(right.scale(owner.getBbWidth() * 0.5 + 0.8)).add(look.scale(0.5)).add(0, owner.getBbHeight() * 1.05, 0);
        Vec3 way = t < 6 ? look.add(right.scale(t % 4 == 0 ? 0.7 : -0.7)).add(0, 0.5, 0) : Spells.UP.scale(1.2 - ease).add(look.scale(0.3)).add(right.scale(-ease));
        weapon.to(hand.lerp(shoulder, ease), way);
    }

    /** One second of its fight: through and out of the last blow, round to another side, back a little, and in. */
    private static void strikesRound(ServerLevel sl, LooseItem weapon, Vec3 heart, double start, double far, int t, LivingEntity target) {
        int blow = Math.floorDiv(t, ROUND_OF_BLOWS), part = Math.floorMod(t, ROUND_OF_BLOWS);
        double last = start + Math.toRadians(NEXT_SIDE) * blow, next = start + Math.toRadians(NEXT_SIDE) * (blow + 1);
        Vec3 came = side(last), comes = side(next).add(0, 0.28 * Math.sin(blow * 2.4), 0);
        if (part == 0) {
            weapon.to(heart, came.scale(-1));
            Vec3 cut = came.scale(0.9);
            ParticleShapes.slashBetween(sl, RAY.color(tint(240, STEEL)).width(0.3f).lifetime(6).sweep(2), heart.add(cut), heart.subtract(cut));
            ParticleShapes.burst(sl, STRAND.color(tint(255, BLOOD)).endColor(tint(0, BLOOD)), heart, 3, 0.04, 0.12);
            ParticleShapes.spawn(sl, tinted(GLINT, 255, STEEL), heart.add(came.scale(target.getBbWidth() * 0.5 + 0.1)));
        } else if (part <= GOES_OUT) weapon.to(heart.subtract(came.scale((far - 0.2) * part / GOES_OUT)), came.scale(-1));
        else if (part <= DRAWS_BACK) {                                              // round, from the side it came out on to the one it will come from
            double k = (double) (part - GOES_OUT) / (DRAWS_BACK - GOES_OUT), ease = k * k * (3 - 2 * k), from = last + Math.PI, turn = Math.IEEEremainder(next - from, Math.TAU), at = from + turn * ease;
            Vec3 there = side(at), along = side(at + Math.signum(turn) * 1.2);
            weapon.to(heart.add(there.scale(far)).add(0, 0.35 * Math.sin(Math.PI * k) + comes.y * k * far, 0), along.scale(1 - ease).add(comes.scale(-ease)));
        } else {
            double k = (double) (part - DRAWS_BACK) / (ROUND_OF_BLOWS - DRAWS_BACK), away = k < 0.45 ? 1 + 0.35 * k : 1.16 * (1 - Math.pow((k - 0.45) / 0.55, 2));
            weapon.to(heart.add(comes.scale(far * away)), comes.scale(-1));
        }
    }

    private static Vec3 side(double angle) {
        return new Vec3(-Math.sin(angle), 0, Math.cos(angle));
    }

    /** The armour closes around its wearer. */
    static void armourCloses(LivingEntity target, ServerLevel sl, int ticks) {
        float more = squat(target) ? 1.05f : 1.12f;
        int whole = Math.min(ticks, 280);
        ModelFx bands = squat(target) ? BANDS.scale(target.getBbWidth() * 1.35f, target.getBbHeight() * 0.56f, target.getBbWidth() * 1.35f) : fitted(BANDS, target, more);
        ModelFx shuts = bands.tag(BANDS_TAG).lifetime(whole).fade(2, 8).during(0, 0, pose().frame(0).scale(1.3f)).during(0, 8, pose().frame(1).scale(1), Ease.IN);
        for (int t = 20; t < whole - 4; t += 20) shuts = shuts.during(t, t + 2, pose().frame(2).spin(t * 0.3f), Ease.IN).during(t + 6, t + 14, pose().frame(1.25f), Ease.IN_OUT);
        worn(sl, target, shuts, 0);
        ModelFx seen = BANDS.scale(0.62f, 0.5f, 0.62f).lifetime(whole).fade(3, 8).during(0, 0, pose().frame(0).forward(0.42f).up(-1.66f).scale(1.7f)).during(0, 8, pose().frame(1).scale(1.4f), Ease.IN);
        for (int t = 20; t < whole - 4; t += 20) seen = seen.during(t, t + 2, pose().scale(1.28f), Ease.IN).during(t + 6, t + 14, pose().scale(1.4f), Ease.IN_OUT);
        inView(target, seen);
        Later.times(sl, 8, 20, Math.max(1, (whole - 8) / 20 + 1), i -> {
            if (!target.isAlive() || target.level() != sl) return;
            Vec3 at = chest(target).add(out(sl.getRandom().nextDouble()).scale(target.getBbWidth() * 0.55));
            ParticleShapes.spawn(sl, tinted(GLINT, 255, STEEL), at);
            ParticleShapes.burst(sl, CHIP.color(0xFF9AA0A6).endColor(0xFF9AA0A6).size(0.05f), at, 3, 0.05, 0.14);
        });
        play(sl, chest(target), "armour_closes", 1, 1);
    }

    /** A weapon that learnt to fight: its picture beside the shoulder, and the blow it is just dealing. */
    private static final class Learnt {
        final LivingEntity one;
        final long until;
        LooseItem weapon;
        Item shown;
        LivingEntity foe;
        long struck = Long.MIN_VALUE / 2;

        Learnt(LivingEntity one, long until) {
            this.one = one;
            this.until = until;
        }
    }

    /** Its blow: there after 3 ticks, through it until the 6th, back at the shoulder after the 14th. */
    private static final int HITS = 3, THROUGH = 6, HOME = 14;

    /** A friend's weapon hangs beside them and strikes by itself for that long. */
    static void weaponLearns(LivingEntity caster, ServerLevel sl, int ticks) {
        Learnt learnt = new Learnt(caster, sl.getGameTime() + ticks);
        Learnt before = LEARNT.put(caster.getUUID(), learnt);
        if (before != null && before.weapon != null) before.weapon.end();
        Later.repeat(sl, 1, ticks, t -> {
            if (LEARNT.get(caster.getUUID()) != learnt || !caster.isAlive() || caster.isRemoved() || caster.level() != sl) return false;
            hangs(sl, learnt, t);
            return true;
        }, () -> {
            if (learnt.weapon != null) learnt.weapon.end();
            LEARNT.remove(caster.getUUID(), learnt);
        });
        Vec3 at = beside(caster, 0);
        rays(sl, at, LIGHT, 1.8f, 20, 2);
        ParticleShapes.burst(sl, tinted(MOTE, 255, LIGHT), at, 8, 0.04, 0.12);
        drawn(sl, chest(caster).add(0, 0.6, 0), caster, LIGHT, 2, 0.12f, 9);
        play(sl, at, "weapon_learns", 1, 1);
    }

    /** At the right shoulder, a little behind it, up and down with its breath. */
    private static Vec3 beside(LivingEntity one, int t) {
        return one.position().add(Spells.rightOf(one).scale(one.getBbWidth() * 0.5 + 0.62)).add(Spells.flatLook(one).scale(-0.35)).add(0, one.getBbHeight() * 0.78 + 0.09 * Math.sin(t * 0.14), 0);
    }

    private static void hangs(ServerLevel sl, Learnt learnt, int t) {
        LivingEntity one = learnt.one;
        ItemStack stack = one.getMainHandItem();
        if (stack.isEmpty()) {                                                      // put away, it waits with them
            if (learnt.weapon != null) learnt.weapon.end();
            learnt.weapon = null;
            return;
        }
        if (learnt.weapon == null || !learnt.weapon.isThere() || stack.getItem() != learnt.shown) {
            if (learnt.weapon != null) learnt.weapon.end();
            learnt.shown = stack.getItem();
            learnt.weapon = LooseItem.show(sl, stack, beside(one, t), Spells.UP, 1f, (int) (learnt.until - sl.getGameTime()) + 2);
        }
        int since = (int) Math.min(1000, sl.getGameTime() - learnt.struck);
        Vec3 rest = beside(one, t), lean = Spells.UP.add(Spells.flatLook(one).scale(0.35 + 0.08 * Math.sin(t * 0.09)));
        if (since > HOME || learnt.foe == null) {
            if (t % 2 == 0) learnt.weapon.to(rest, lean);
            return;
        }
        Vec3 goal = chest(learnt.foe), way = goal.subtract(rest), flat = way.lengthSqr() < 0.01 ? Spells.flatLook(one) : way.normalize();
        Vec3 past = goal.add(flat.scale(learnt.foe.getBbWidth() * 0.5 + 0.7)).add(0, 0.5, 0);
        if (since <= HITS) learnt.weapon.to(rest.lerp(goal, (double) since / HITS), flat);
        else if (since <= THROUGH) learnt.weapon.to(goal.lerp(past, (double) (since - HITS) / (THROUGH - HITS)), flat.add(0, 0.6, 0));
        else {
            double k = (double) (since - THROUGH) / (HOME - THROUGH), ease = k * k * (3 - 2 * k);
            learnt.weapon.to(past.lerp(rest, ease).add(0, 1.1 * Math.sin(Math.PI * k), 0), flat.scale(1 - 1.6 * ease).add(lean.scale(ease)));
        }
    }

    /** It strikes. */
    static void weaponStrikes(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        Learnt learnt = LEARNT.get(caster.getUUID());
        if (learnt != null) {
            learnt.foe = target;
            learnt.struck = sl.getGameTime();
        }
        Vec3 at = chest(target), way = at.subtract(beside(caster, 0));
        Later.run(sl, HITS, () -> {
            Vec3 along = way.lengthSqr() < 0.01 ? Spells.flatLook(caster) : way.normalize();
            ParticleShapes.slashBetween(sl, RAY.color(tint(240, STEEL)).width(0.34f).lifetime(6).sweep(2), at.subtract(along.scale(1.1)).add(0, -0.4, 0), at.add(along.scale(0.8)).add(0, 0.5, 0));
            ParticleShapes.burst(sl, STRAND.color(tint(255, BLOOD)).endColor(tint(0, BLOOD)), at, 3, 0.05, 0.14);
            ParticleShapes.spawn(sl, tinted(GLINT, 255, LIGHT), at);
        });
        play(sl, at, "weapon_strikes", 0.7f, 1);
    }

    /** The world takes the caster's side: weight ground distance air edges stone. */
    static void worldStrikesBack(LivingEntity caster, LivingEntity attacker, ServerLevel sl, String law) {
        spreading(sl, ROUND_LIGHT.color(tint(220, SEED_LIGHT)).width(0.3f).lifetime(9), caster.position(), 0.4, 1.7 * wide(caster));
        switch (law) {
            case "weight" -> weighsMore(attacker, sl);
            case "ground" -> isHeld(attacker, sl);
            case "distance" -> isFar(caster, attacker, sl);
            case "air" -> hasNoAir(attacker, sl);
            case "edges" -> isBlunt(attacker, sl);
            default -> isSpiked(attacker, sl);
        }
        play(sl, attacker.position(), "world_strikes_back_" + law, 1, 1);
    }

    /** An anvil on a chain comes down on its head and stays there. */
    private static void weighsMore(LivingEntity one, ServerLevel sl) {
        float size = 0.85f * signSize(one);
        worn(sl, one, HEAVY.scale(size).lifetime(80).fade(1, 8).key(0, pose().forward(headAhead(one)).up(3.2f)).key(5, pose().up(0), Ease.IN).key(7, pose().up(0.14f), Ease.OUT).key(9, pose().up(0), Ease.IN).key(40, pose().roll(2.5f), Ease.IN_OUT).key(80, pose().roll(-1.5f), Ease.IN_OUT), one.getBbHeight() * 0.97);
        inView(one, HEAVY.scale(0.3f).lifetime(30).fade(1, 10).key(0, pose().forward(0.95f).up(0.9f)).key(6, pose().up(0.28f), Ease.IN).key(8, pose().up(0.33f), Ease.OUT));
        Later.run(sl, 5, () -> dust(sl, floor(sl, one.position()), 0.9f * wide(one), DUST));
    }

    /** The ground closes round its feet. */
    private static void isHeld(LivingEntity one, ServerLevel sl) {
        Vec3 ground = floor(sl, one.position());
        float w = Math.max(0.7f, one.getBbWidth() * 1.7f / 1.5f);
        ParticleShapes.model(sl, GRIPS.scale(w, Math.min(1.6f, 0.7f + 0.4f * one.getBbHeight()), w).lifetime(36).key(0, pose().frame(0)).key(3, pose().frame(1), Ease.OUT).key(6, pose().frame(2), Ease.IN).key(8, pose().scale(1.05f), Ease.OUT).key(10, pose().scale(1f), Ease.IN).key(28, pose().frame(2)).key(36, pose().frame(0).up(-0.3f), Ease.IN), ground, one.getYRot(), 0, 0);
        ParticleShapes.burst(sl, SOIL, ground.add(0, 0.2, 0), 10, 0.08, 0.24);
        dust(sl, ground, 0.9f * wide(one), DUST);
    }

    /** Between it and them there is suddenly a long way: a rod of light draws itself out, and its end shoves it off. */
    private static void isFar(LivingEntity caster, LivingEntity one, ServerLevel sl) {
        Vec3 from = caster.position().add(0, 0.35, 0), way = one.position().add(0, 0.35, 0).subtract(from);
        float far = (float) Math.max(1.5, way.length());
        ParticleShapes.modelFacing(sl, FAR_RULE.color(0xFFFFFFFF).scale(1, 1, far / 8).lifetime(30).fade(0, 12).key(0, pose().scale(0.15f).forward(-0.42f * far)).key(7, pose().scale(1f).forward(0), Ease.OUT), from.add(way.scale(0.5)), way);
        ParticleShapes.modelFacing(sl, FAR_END.scale(0.95f).lifetime(30).fade(0, 10).key(0, pose().forward(-far + 1).up(-0.35f)).key(7, pose().forward(-0.9f), Ease.OUT).key(10, pose().forward(-1.1f), Ease.IN_OUT), from.add(way), way);
        for (int i = -1; i <= 1; i += 2) {
            Vec3 off = way.cross(Spells.UP).normalize().scale(0.45 * i).add(0, 0.9, 0);
            ParticleShapes.slashBetween(sl, WIND.color(tint(210, REAL)).width(0.4f).lifetime(10).sweep(5), from.add(off), from.add(way).add(off));
        }
    }

    /** A bell of glass comes down over its head: there is no air in it. */
    private static void hasNoAir(LivingEntity one, ServerLevel sl) {
        float size = Math.max(0.75f, one.getBbWidth() * (squat(one) ? 1.3f : 1.35f));
        double high = one.getBbHeight() - (squat(one) ? 0.66 : 0.62) * size;
        for (ModelFx part : new ModelFx[]{JAR, JAR_KNOB})
            worn(sl, one, part.scale(size).lifetime(60).fade(3, 7).key(0, pose().forward(headAhead(one)).up(1.3f)).key(8, pose().up(0), Ease.IN).key(10, pose().up(0.05f), Ease.OUT).key(12, pose().up(0), Ease.IN).key(50, pose().up(0)).key(60, pose().up(0.7f), Ease.IN), high);
        inView(one, JAR_KNOB.scale(0.95f).lifetime(50).fade(3, 10).key(0, pose().forward(0.85f).up(0.5f)).key(8, pose().up(-0.33f), Ease.IN).key(10, pose().up(-0.3f), Ease.OUT).key(12, pose().up(-0.33f), Ease.IN));
        Later.times(sl, 12, 9, 5, i -> {
            if (!one.isAlive()) return;
            Vec3 look = Spells.flatLook(one), mouth = one.getEyePosition().add(look.scale(headAhead(one) + 0.25));
            Vec3 beside = mouth.add(look.scale(0.35)).add(look.cross(Spells.UP).scale(i % 2 == 0 ? 0.42 : -0.42)).add(0, -0.4, 0);       // they themselves see them go past their eyes, not before them
            for (ServerPlayer viewer : sl.players())
                if (viewer.distanceToSqr(one) < 32 * 32) ParticleShapes.spawnFor(viewer, tinted(SPORE, 220, 0xE8F4F8).size(0.05f), viewer == one ? beside : mouth, new Vec3(0, 0.012, 0));
        });
    }

    /** Over its head a sword bends like wax, and moss grows on it. */
    private static void isBlunt(LivingEntity one, ServerLevel sl) {
        float size = 0.46f * signSize(one);
        showOn(sl, one, popping(DULL_BLADE.scale(size), 1, 80).scale(size).key(7, pose().frame(0).roll(24)).key(14, pose().frame(1).roll(28), Ease.IN_OUT).key(26, pose().frame(2).roll(20), Ease.OUT_BACK).key(80, pose().roll(26), Ease.IN_OUT), over(one, 1.05f * size + 0.1));
        inView(one, DULL_BLADE.scale(0.2f).lifetime(50).fade(3, 10).key(0, pose().forward(0.9f).right(0.62f).up(-0.34f).frame(0).roll(24)).key(8, pose().frame(0)).key(24, pose().frame(2), Ease.OUT_BACK));
        Later.run(sl, 20, () -> ParticleShapes.burst(sl, IVY, one.position().add(over(one, 0.4)), 4, 0.02, 0.07));
    }

    /** Rock comes up under it. */
    private static void isSpiked(LivingEntity one, ServerLevel sl) {
        Vec3 feet = one.position();
        for (int i = 0; i < 4; i++) {                                               // all round it, leaning in, never through it
            Vec3 way = out(i / 4.0 + 0.09), ground = floor(sl, feet.add(way.scale(0.42 + 0.62 * one.getBbWidth())));
            float size = (i % 2 == 0 ? 0.56f : 0.42f) * Mth.clamp(signSize(one), 0.8f, 1.5f);
            ParticleShapes.model(sl, STONE_SPIKES.scale(size).delay(i).lifetime(46).key(0, pose().frame(0)).key(3, pose().frame(1).pitch(12), Ease.OUT).key(8, pose().frame(2), Ease.IN_OUT).key(34, pose().frame(2)).key(46, pose().frame(0), Ease.IN), ground, Spells.yawOf(way.scale(-1)), 0, 0);
        }
        dust(sl, floor(sl, feet), 1.3f * wide(one), STONE_DUST);
        ParticleShapes.burst(sl, CHIP, feet.add(0, 0.4, 0), 12, 0.12, 0.34);
    }

    // =========================
    // Life
    // =========================

    /** Everything of theirs is there twice. */
    static void proliferates(LivingEntity caster, ServerLevel sl, double radius) {
        Vec3 feet = caster.position();
        rays(sl, chest(caster), LIGHT, 3, 22, 0);
        // one, two, four, eight ...: every line divides where it ends, until they are at the edge
        double[] rings = {0.5, radius * 0.07, radius * 0.17, radius * 0.36, radius * 0.66, radius};
        for (int n = 0; n + 1 < rings.length; n++) {
            int ring = n, many = 4 << n;
            Later.run(sl, 2 + n * 6, () -> {
                double beat = ring % 2 == 0 ? 1 : 0.92;
                spreading(sl, ROUND_LEAVES.color(tint(210, 0xFFFFFF)).width(0.5f + 0.22f * ring).lifetime(9), feet, rings[ring] + 0.2, rings[ring + 1] * beat);
                for (int i = 0; i < many; i++) {
                    double mother = (i / 2 + 0.5) / (many / 2.0), own = (i + 0.5) / many;
                    Vec3 from = floor(sl, feet.add(out(mother).scale(rings[ring]))).add(0, 0.12, 0), to = floor(sl, feet.add(out(own).scale(rings[ring + 1]))).add(0, 0.12, 0);
                    ParticleShapes.slashBetween(sl, (i % 2 == 0 ? ROOTS : GARLAND).width(0.42f + 0.1f * ring).lifetime(26).sweep(6), from, to);
                    if (ring < 4 && (ring < 3 || i % 2 == 0)) ParticleShapes.model(sl, TWIN_SEEDS.scale(0.55f + 0.16f * ring).delay(4).lifetime(34).fade(0, 4).key(0, pose().scale(0.2f).spin(-50)).key(7, pose().scale(1f).spin(0), Ease.OUT_BACK).key(28, pose().spin(8)).key(34, pose().scale(0.3f), Ease.IN), to, (float) (own * 360), 0, 0);
                    if (i % 2 == 0) ParticleShapes.spawnFar(sl, tinted(MOTE, 255, LIGHT).size(0.1f), to, new Vec3(0, 0.07, 0));
                }
            });
        }
        Later.times(sl, 2, 5, 3, i -> leaves(sl, chest(caster), 5, 0.2));
        play(sl, chest(caster), "proliferates", 2, 1);
    }

    /** One of them divides. */
    static void twin(LivingEntity one, LivingEntity twin, ServerLevel sl) {
        Vec3 a = one.position().add(0, one.getBbHeight() * 0.5, 0), b = twin.position().add(0, twin.getBbHeight() * 0.5, 0), way = b.subtract(a), middle = a.add(b).scale(0.5);
        float size = Mth.clamp((float) Math.max(one.getBbHeight() * 0.62, way.horizontalDistance() * 0.62), 0.6f, 4), yaw = way.horizontalDistanceSqr() < 0.01 ? one.getYRot() : Spells.yawOf(way) + 90;
        for (ModelFx part : new ModelFx[]{CELL, CELL_HEART})
            placed(sl, part.scale(size).lifetime(30).fade(2, 7).key(0, pose().frame(0).scale(0.3f)).key(5, pose().scale(1f), Ease.OUT_BACK).key(9, pose().frame(0.3f)).key(16, pose().frame(2.4f), Ease.IN_OUT).key(20, pose().frame(2.2f)).key(26, pose().frame(4), Ease.OUT_BACK).key(30, pose().scale(1.12f), Ease.OUT), middle, yaw, 1.1);
        Later.run(sl, 22, () -> {
            for (Vec3 at : new Vec3[]{a, b}) {
                ParticleShapes.burst(sl, SHELL, at, 5, 0.06, 0.16);
                leaves(sl, at, 5, 0.16);
                ParticleShapes.burst(sl, tinted(MOTE, 240, LIGHT), at, 5, 0.04, 0.12);
            }
            thread(sl, a, b, LIGHT, 0.12f, 9);
        });
        play(sl, middle, "twin", 0.9f, 1);
    }

    /** An enemy grows where it should not for that long: bark, buds and roots all over it, more and more. */
    static void overgrows(LivingEntity target, ServerLevel sl, int ticks) {
        ModelFx skin = squat(target) ? OVERGROWN.scale(target.getBbWidth() * 1.3f, target.getBbHeight() * 0.72f, target.getBbWidth() * 1.6f) : fitted(OVERGROWN, target, 1.08f);
        keep(sl, target, GROWN_TAG, ticks, 40, 0, (from, life) -> {
            ModelFx grows = skin.key(0, pose().frame(grownBy(from, ticks)).scale(from == 0 ? 0.9f : 1)).key(from == 0 ? 6 : 1, pose().scale(1f), Ease.OUT_BACK);
            for (int t = 10; t <= life; t += 10) grows = grows.key(t, pose().frame(grownBy(from + t, ticks)), Ease.OUT_BACK);
            return grows;
        });
        Vec3 ground = floor(sl, target.position());
        clawRing(sl, ground, 0.35 + target.getBbWidth() * 0.6, 0.55f * signSize(target), 6, 34, 0);
        ParticleShapes.burst(sl, SOIL, ground.add(0, 0.2, 0), 8, 0.06, 0.2);
        inCorners(target, SIDE_TWIGS.scale(0.42f).key(0, pose().roll(-30)), 0.9f, -0.72f, Math.min(ticks, 200));
        Later.times(sl, 10, 10, Math.max(1, ticks / 10 - 1), i -> {
            if (!target.isAlive() || target.level() != sl) return;
            Vec3 at = clearOfEyes(target, chest(target).add(out(sl.getRandom().nextDouble()).scale(target.getBbWidth() * 0.55)).add(0, (sl.getRandom().nextDouble() - 0.5) * target.getBbHeight() * 0.7, 0));
            ParticleShapes.spawn(sl, i % 3 == 0 ? PETAL.color(tint(255, ROSE)).endColor(tint(0, ROSE)) : i % 3 == 1 ? IVY : LEAF, at, new Vec3(0, 0.03, 0));
            if (i % 2 == 0) ParticleShapes.spawn(sl, TWIG, at, new Vec3(0, 0.12, 0));
        });
        play(sl, chest(target), "overgrows", 1, 1);
    }

    /** How much of it is covered (frame 0 to 5) so many ticks after it began: fast at first. */
    private static float grownBy(int t, int ticks) {
        return 5 * (float) Math.pow(Mth.clamp(t / (ticks * 0.75f), 0, 1), 0.65);
    }

    /** The light of a life leaves a body and goes to whoever gave it. 'k': how much of it (its size, and how far it comes). */
    private static void lightLeaves(ServerLevel sl, LivingEntity from, LivingEntity to, float size, double comes, int rises, int flies) {
        Vec3 start = chest(from);
        String tag = "cpt_life_" + UUID.randomUUID();
        ParticleShapes.modelFacing(sl, LIFE_LIGHT.scale(size).tag(tag).lifetime(rises + flies + 1).fade(2, 0).key(0, pose().scale(0.2f)).key(rises, pose().scale(1f), Ease.OUT).key(rises + flies, pose().scale(0.6f), Ease.IN), start, heart(to).subtract(start));
        Later.repeat(sl, 1, rises + flies + 1, t -> {
            Vec3 up = start.add(0, 0.7 * Math.min(1, (double) t / rises), 0);
            double k = Mth.clamp((double) (t - rises) / flies, 0, 1), ease = k * k * comes;
            Vec3 goal = heart(to).subtract(up), at = up.add(goal.scale(ease)).add(0, 1.1 * Math.sin(Math.PI * k) * size, 0);
            ParticleShapes.moveModelFacing(sl, tag, at, goal);
            if (t % 2 == 0) ParticleShapes.spawn(sl, tinted(MOTE, 250, SEED_LIGHT).gravity(0), at, SpellFx.jitter(0.02));
            return true;
        });
    }

    /** What was given is taken back: the light goes out of one, and it withers to a husk of leaves. */
    static void revokes(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        Vec3 at = target.position();
        float yaw = target.getYRot();
        lightLeaves(sl, target, caster, 0.85f * signSize(target), 1, 6, 14);
        ModelFx husk = squat(target) ? HUSK_LOW.scale(target.getBbWidth() * 1.1f, target.getBbHeight(), target.getBbWidth() * 1.3f) : fitted(HUSK_TALL, target, 1.04f);
        placed(sl, husk.lifetime(110).fade(5, 26).during(0, 0, pose().frame(1).scale(0.96f)).during(0, 5, pose().scale(1f)).during(10, 16, pose().frame(1.35f).pitch(3), Ease.IN_OUT).during(16, 24, pose().frame(2).pitch(8), Ease.IN)
                .during(26, 26, pose().frame(0).pitch(0)).during(26, 30, pose().up(0.1f), Ease.OUT).during(30, 34, pose().up(0), Ease.IN), at, yaw, 0.9);
        shine(sl, chest(target), SEED_LIGHT, 2.2f * signSize(target), 14, 0);
        Later.times(sl, 4, 4, 5, i -> ParticleShapes.spawn(sl, DEAD_LEAF, at.add(out(i * 0.37).scale(target.getBbWidth() * 0.5)).add(0, target.getBbHeight() * (0.9 - 0.12 * i), 0), out(i * 0.37).scale(0.04)));
        Later.run(sl, 24, () -> {
            ParticleShapes.burst(sl, DEAD_LEAF, at.add(0, target.getBbHeight() * 0.35, 0), 18, 0.05, 0.2);
            dust(sl, floor(sl, at), 0.8f * wide(target), 0x9A7C50);
        });
        play(sl, chest(target), "revokes", 1.1f, 1);
    }

    /** It was too strong for that: only a part goes. */
    static void revokedPartly(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        Vec3 from = chest(target);
        lightLeaves(sl, target, caster, 0.6f * signSize(target), 0.6, 6, 12);
        Vec3 goal = heart(caster).subtract(from), torn = from.add(goal.scale(0.6)).add(0, 0.3, 0);
        thread(sl, from, from.add(goal.scale(0.55)), LIGHT, 0.22f * signSize(target), 18);
        shine(sl, from, SEED_LIGHT, 1.8f * signSize(target), 12, 0);
        Later.run(sl, 18, () -> {                                                   // it snaps: one half goes on, the other falls back in
            rays(sl, torn, SEED_LIGHT, 1.6f, 10, 0);
            ParticleShapes.burst(sl, tinted(STRAND, 255, LIGHT), torn, 6, 0.05, 0.16);
            drawn(sl, torn, caster, LIGHT, 2, 0.16f, 8);
            drawn(sl, torn, target, LIGHT, 1, 0.12f, 8);
        });
        Later.times(sl, 6, 4, 5, i -> ParticleShapes.spawn(sl, DEAD_LEAF, from.add(out(i * 0.37).scale(target.getBbWidth() * 0.5)), out(i * 0.37).scale(0.05)));
        play(sl, from, "revoked_partly", 1, 1);
    }

    /** Someone is back, whole and as they were. */
    static void trulyRises(LivingEntity one, ServerLevel sl) {
        Vec3 ground = floor(sl, one.position());
        float size = Mth.clamp(Math.max(one.getBbHeight() / 1.9f, one.getBbWidth() * 1.4f), 0.6f, 4);
        ModelFx dawn = DAWN.scale(size).lifetime(96).fade(0, 10).key(0, pose().frame(0).scale(0.6f)).key(7, pose().frame(1).scale(1.05f), Ease.OUT).key(11, pose().frame(1.2f).scale(0.98f)).key(15, pose().frame(1.7f).scale(1.04f)).key(28, pose().frame(4).scale(1f), Ease.OUT_BACK)
                .key(60, pose().frame(3.9f)).key(84, pose().frame(5), Ease.IN_OUT).key(96, pose().scale(0.7f).up(-0.3f * size), Ease.IN);
        ModelFx opening = DAWN.scale(size).delay(17).lifetime(79).fade(4, 10).key(0, pose().frame(2.4f)).key(11, pose().frame(4), Ease.OUT_BACK).key(67, pose().frame(5), Ease.IN_OUT).key(79, pose().scale(0.7f).up(-0.3f * size), Ease.IN);
        for (ServerPlayer viewer : sl.players()) ParticleShapes.modelFor(viewer, viewer == one ? opening : dawn, ground, one.getYRot(), 0, 0);     // from within they only see it open
        for (int i = 0; i < 6; i++) {                                               // light comes down in threads, out of nowhere
            Vec3 way = out(i / 6.0);
            ParticleShapes.slashBetween(sl, RAY.color(tint(220, i % 2 == 0 ? 0xFFF2C4 : SEED_LIGHT)).width(0.36f * size).lifetime(14).sweep(6).delay(4 + i), ground.add(way.scale(1.9 * size)).add(0, 6 * size, 0), ground.add(way.scale(0.35)).add(0, 0.9 * size, 0));
        }
        birthLight(sl, ground.add(0, 1.1 * size, 0), 4.2f * size, 40, 12);
        Later.run(sl, 20, () -> {
            petals(sl, ground.add(0, size, 0), 0xF6D9CE, 16, 0.24);
            for (int i = 0; i < 7; i++) ParticleShapes.burst(sl, tinted(MOTE, 255, SEED_LIGHT), ground.add(out(i / 7.0).scale(1.2 * size)).add(0, 0.7 * size, 0), 2, 0.03, 0.12);      // out of the petals, not out of their face
            spreading(sl, ROUND_LEAVES.color(0xFFFFFFFF).width(0.5f).lifetime(16), ground, 0.6, 3.6 * size);
            lightInView(one, 34);
        });
        Later.times(sl, 26, 4, 12, i -> ParticleShapes.spawn(sl, i % 3 == 0 ? FLUFF : PETAL.color(tint(255, EGGSHELL)).endColor(tint(0, EGGSHELL)), ground.add(out(i * 0.381).scale(1.1 * size)).add(0, 2.4 * size, 0), new Vec3(0, -0.02, 0)));
        play(sl, one.position(), "truly_rises", 1.6f, 1);
    }

    /** The mask of a self: how large it is, and how it lies on a face. */
    private static float maskSize(LivingEntity one) {
        return Mth.clamp(one.getBbWidth() * (squat(one) ? 1.0f : 1.35f), 0.5f, 3f);
    }

    /** A new person wakes up in one. */
    static void anotherSelf(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        float size = maskSize(target);
        double eyes = target.getEyeHeight();
        float face = headAhead(target) + target.getBbWidth() * 0.5f;
        // it comes up out of the back of the head, asleep, looks round, opens one eye, then the other, and goes back in
        worn(sl, target, OTHER_SELF.scale(size).lifetime(64).fade(4, 7).key(0, pose().frame(0).forward(face - 0.5f).up(0.1f).scale(0.6f)).key(10, pose().forward(face + 0.5f).up(0.62f * size + 0.3f).scale(1.25f).pitch(8), Ease.OUT).key(16, pose().frame(1).roll(-5), Ease.IN).key(24, pose().frame(2).roll(5), Ease.OUT_BACK)
                .key(34, pose().frame(3).roll(0).pitch(0), Ease.OUT_BACK).key(46, pose().up(0.66f * size + 0.3f)).key(56, pose().forward(face + 0.05f).up(0).scale(1f), Ease.IN_OUT).key(64, pose().forward(face - 0.3f).scale(0.9f), Ease.IN), eyes);
        inView(target, OTHER_SELF.scale(0.3f).lifetime(60).fade(5, 10).key(0, pose().yaw(180).frame(0).forward(0.95f).right(-0.66f).up(0.7f)).key(12, pose().up(0.34f), Ease.OUT).key(16, pose().frame(1)).key(24, pose().frame(2), Ease.OUT_BACK).key(34, pose().frame(3), Ease.OUT_BACK).key(60, pose().up(0.3f).scale(0.8f), Ease.IN));
        thread(sl, hand(caster), target.getEyePosition().add(0, 0.2, 0), LIGHT, 0.09f, 14);
        Vec3 head = target.getEyePosition().add(0, 0.5, 0);
        Later.run(sl, 16, () -> ParticleShapes.burst(sl, SHELL, head, 7, 0.05, 0.16));
        rays(sl, head, SEED_LIGHT, 2.4f * signSize(target), 26, 24);
        Later.run(sl, 34, () -> {
            ParticleShapes.burst(sl, tinted(MOTE, 255, LIGHT), head, 8, 0.04, 0.12);
            leaves(sl, head, 4, 0.12);
        });
        play(sl, head, "another_self", 1, 1);
    }

    /** It goes back to sleep. */
    static void selfSleeps(LivingEntity target, ServerLevel sl) {
        float size = maskSize(target), face = headAhead(target) + target.getBbWidth() * 0.5f;
        worn(sl, target, OTHER_SELF.scale(size).lifetime(40).fade(5, 12).key(0, pose().frame(3).forward(face)).key(8, pose().forward(face + 0.35f).up(0.35f).scale(1.05f), Ease.OUT).key(14, pose().frame(2.6f)).key(24, pose().frame(0).roll(6), Ease.IN_OUT).key(40, pose().up(-0.25f).roll(16).scale(0.8f), Ease.IN), target.getEyeHeight());
        inView(target, OTHER_SELF.scale(0.24f).lifetime(40).fade(5, 12).key(0, pose().yaw(180).frame(3).forward(0.95f).right(-0.66f).up(0.3f)).key(10, pose().frame(2.4f)).key(24, pose().frame(0).roll(8), Ease.IN_OUT).key(40, pose().up(0.12f).roll(20).scale(0.7f), Ease.IN));
        Later.times(sl, 18, 5, 4, i -> ParticleShapes.spawn(sl, DEAD_LEAF, clearOfEyes(target, target.getEyePosition().add(Spells.flatLook(target).scale(face)).add(SpellFx.jitter(0.2))), new Vec3(0, -0.01, 0)));
        play(sl, target.getEyePosition(), "self_sleeps", 0.8f, 1);
    }

    // =========================
    // Original Sin
    // =========================

    /** For that long every attack against them is born instead of landing. */
    static void attacksLive(LivingEntity caster, ServerLevel sl, int ticks) {
        float size = 0.66f + 0.5f * wide(caster);
        int piece = 60;
        Later.repeat(sl, piece, ticks, t -> {                                       // seven sleeping eggs go round them, low, and now and then one looks
            if (!caster.isAlive() || caster.level() != sl) return false;
            boolean first = t == 0, last = t + piece >= ticks;
            int life = (last ? ticks - t : piece) + (last ? 0 : LAP);
            float begins = turned(sl, 1.8f);
            ModelFx eggs = EGGS_AROUND.scale(size).tag(again(sl, caster, EGGS_TAG)).lifetime(life).fade(0, last ? 6 : 0).during(0, 0, pose().spin(begins).frame(0).scale(first ? 0.2f : 1)).during(0, life, pose().spin(begins + life * 1.8f))
                    .during(0, first ? 9 : 0, pose().scale(1f), Ease.OUT_BACK).during(24, 27, pose().frame(1)).during(27, 31, pose().frame(0)).during(50, 52, pose().frame(1)).during(52, 55, pose().frame(0));
            for (int up = 0; up < life; up += 15) eggs = eggs.during(up, up + 15, pose().up(up % 30 == 0 ? 0.09f : 0), Ease.IN_OUT);
            if (last) eggs = eggs.during(life - 6, life, pose().scale(0.3f), Ease.IN);
            ParticleShapes.modelOn(sl, eggs.unseenByWearer(), caster, new Vec3(0, 0.42 * caster.getBbHeight(), 0), 0, 0, 0);
            ParticleShapes.modelOn(sl, eggs.firstPersonOnly(), caster, new Vec3(0, 0.12, 0), 0, 0, 0);     // they see it when they look down
            return true;
        });
        Vec3 at = chest(caster);
        for (int i = 0; i < 7; i++) {
            Vec3 way = out(i / 7.0);
            ParticleShapes.spawn(sl, tinted(GLINT, 255, SEED_LIGHT), at.add(way.scale(1.5 * size)));
        }
        spreading(sl, ROUND_THREAD.color(tint(230, SIN)).width(0.4f).lifetime(16), caster.position(), 0.5, 3);
        play(sl, at, "attacks_live", 1, 1);
    }

    /** One is born: it stops in the air and opens an eye. */
    static void attackBorn(LivingEntity caster, ServerLevel sl, Vec3 at, int rgb) {
        facing(sl, EYE.color(tint(255, pale(rgb))).scale(0.95f).lifetime(26).fade(0, 4).during(0, 0, pose().frame(0).scale(0.2f)).during(0, 4, pose().scale(1.15f), Ease.OUT_BACK).during(4, 8, pose().frame(1).scale(1f), Ease.OUT_BACK)
                .during(10, 12, pose().yaw(-24), Ease.IN_OUT).during(14, 16, pose().yaw(20), Ease.IN_OUT).during(18, 21, pose().frame(2).yaw(0)).during(21, 26, pose().scale(0.15f).up(-0.35f), Ease.IN), at);
        rays(sl, at, rgb, 1.9f, 16, 1);
        facing(sl, RIPPLE.color(tint(220, rgb)).lifetime(12).fade(0, 9).key(0, pose().scale(0.3f).forward(-0.2f)).key(12, pose().scale(1.5f), Ease.OUT), at);
        ParticleShapes.burst(sl, tinted(MOTE, 255, rgb), at, 8, 0.04, 0.16);
        ParticleShapes.burst(sl, SHELL.size(0.05f), at, 4, 0.04, 0.12);
        play(sl, at, "attack_born", 1, 1);
    }

    /** The small creature an attack became, over a hidden mob, for that long: fire lightning frost dark light force. */
    static void attackCreature(LivingEntity one, ServerLevel sl, String element, int ticks) {
        creature(one, sl, element, ticks);
        play(sl, one.position(), "attack_creature_" + element, 0.8f, 1);
    }

    /** A sword goes limp in the hand and bites it. */
    static void swordBites(LivingEntity attacker, ServerLevel sl) {
        float size = 0.8f * tall(attacker), right = attacker.getBbWidth() * 0.5f + 0.06f;
        ModelFx limp = LIMP.lifetime(32).fade(1, 5).during(0, 0, pose().frame(0)).during(0, 4, pose().frame(1), Ease.IN).during(4, 7, pose().frame(2), Ease.OUT).during(7, 9, pose().frame(3), Ease.IN).during(9, 13, pose().roll(9)).during(13, 16, pose().roll(-7)).during(16, 22, pose().frame(4).roll(0), Ease.IN_OUT).during(24, 30, pose().frame(5), Ease.OUT_BACK);
        worn(sl, attacker, limp.scale(size).during(0, 0, pose().right(right).forward(0.24f * size)), attacker.getBbHeight() * 0.42);
        inView(attacker, limp.scale(0.36f).during(0, 0, pose().forward(0.9f).right(0.52f).up(-0.52f).yaw(-14)));
        Later.run(sl, 9, () -> {
            Vec3 hand = attacker.position().add(Spells.rightOf(attacker).scale(right)).add(Spells.flatLook(attacker).scale(0.2)).add(0, attacker.getBbHeight() * 0.42, 0);
            ParticleShapes.burst(sl, STRAND.color(tint(255, BLOOD)).endColor(tint(0, BLOOD)), hand, 5, 0.05, 0.15);
            ParticleShapes.burst(sl, tinted(GLINT, 255, STEEL).size(0.12f), hand, 2, 0.02, 0.06);
        });
        play(sl, chest(attacker), "sword_bites", 0.9f, 1);
    }

    /** Original Sin wakes over everything around for that long. */
    static void originalSin(LivingEntity caster, ServerLevel sl, double radius, int ticks) {
        Vec3 feet = caster.position();
        String roots = ROOTS_TAG + UUID.randomUUID();
        sinWakes(sl, feet, radius, ticks, roots);
        float size = 0.85f * signSize(caster);
        int piece = 100;
        Later.repeat(sl, piece, ticks, t -> {                                       // the first apple hangs cut over their head, and its thorns breathe
            if (!caster.isAlive() || caster.level() != sl) return false;
            boolean first = t == 0, last = t + piece >= ticks;
            int life = (last ? ticks - t : piece) + (last ? 0 : LAP);
            float begins = turned(sl, 0.8f);
            ModelFx crown = SIN_CROWN.scale(size).tag(again(sl, caster, CROWN_TAG)).lifetime(life).fade(0, last ? 10 : 0).during(0, 0, pose().spin(begins).frame(first ? 0 : 1).scale(first ? 0.1f : 1).up(first ? -0.6f : 0)).during(0, life, pose().spin(begins + life * 0.8f));
            if (first) crown = crown.during(0, 12, pose().scale(1f).up(0), Ease.OUT_BACK).during(16, 26, pose().frame(1), Ease.OUT_BACK);
            for (int at = first ? 30 : 0; at + 35 <= life; at += 35) crown = crown.during(at, at + 17, pose().frame(1.8f).up(0.1f), Ease.IN_OUT).during(at + 17, at + 35, pose().frame(1).up(0), Ease.IN_OUT);
            ParticleShapes.modelOn(sl, crown.unseenByWearer(), caster, over(caster, 1.25 * size), 0, 0, 0);
            if (first) inView(caster, SIN_CROWN.scale(0.17f).lifetime(60).fade(5, 14).key(0, pose().yaw(180).frame(0).forward(0.95f).up(0.75f)).key(12, pose().up(0.42f), Ease.OUT_BACK).key(24, pose().frame(1), Ease.OUT_BACK).key(60, pose().frame(1.4f).up(0.48f)));
            return true;
        }, () -> { if (!caster.isAlive() || caster.level() != sl) ParticleShapes.clearModels(sl, feet, roots); });
        for (ServerPlayer viewer : sl.players()) if (viewer.position().distanceTo(feet) <= radius) FogVeil.show(viewer, "cp_original_sin", 0x3A2C4A, 26, 120, ticks);
        rays(sl, feet.add(over(caster, 1.25 * size)), SIN, 7, 40, 14);
        play(sl, feet, "original_sin", 4, 1);
    }

    /** Black roots run out over the land to its edge, one for each sin, thin where they begin (whoever called them stands there), and lie there with their seeds of light as long as it lasts; everything leans to them for a breath. */
    private static void sinWakes(ServerLevel sl, Vec3 feet, double radius, int ticks, String tag) {
        RandomSource random = sl.getRandom();
        spreading(sl, ROUND_SMOKE.color(tint(225, 0x3C2A4C)).width(2.6f).lifetime(26), feet, 1, radius * 0.6);
        spreading(sl, ROUND_WORD.color(tint(235, SIN)).width(1.0f).lifetime(20).delay(10), feet, 9, 1.4);
        double[] rings = {0.017, 0.075, 0.17, 0.29, 0.44, 0.61, 0.8, 1};
        double begins = random.nextDouble() / SINS.length;
        for (int i = 0; i < SINS.length; i++) {
            Vec3[] last = {feet.add(out(begins + (double) i / SINS.length).scale(rings[0] * radius))};
            double turn = begins + (double) i / SINS.length;
            for (int n = 1; n < rings.length; n++) {
                double far = rings[n] * radius, bend = turn + (n % 2 == 0 ? 1.1 : -1.1) / (far * Math.TAU);
                int part = n, comes = 1 + 4 * (n - 1);
                Later.run(sl, comes, () -> {
                    Vec3 from = last[0], to = floor(sl, feet.add(out(bend).scale(far))), way = to.subtract(from);
                    last[0] = to;
                    float thick = part < 3 ? 0.36f + 0.24f * part : Math.max(0.62f, 1.25f - 0.1f * part), long1 = (float) way.length() / 8 * 1.03f;
                    int life = Math.max(60, ticks - comes);
                    ParticleShapes.modelFacing(sl, SIN_ROOT.scale(part % 2 == 0 ? thick : -thick, thick, long1).tag(tag).lifetime(life).key(0, pose().frame(0)).key(7, pose().frame(2), Ease.OUT).key(life - 24, pose().frame(2).up(0)).key(life, pose().frame(1).up(-0.7f), Ease.IN), from, way);
                    ParticleShapes.slashBetween(sl, RAY.color(tint(200, SIN)).width(thick * 0.6f).lifetime(12).sweep(5), from.add(0, 0.3, 0), to.add(0, 0.3, 0));
                    ParticleShapes.spawnFar(sl, WISP.size(0.6f).endSize(1.1f), to, new Vec3(0, 0.05, 0));
                    ParticleShapes.burst(sl, SOIL, from.add(0, 0.2, 0), 4, 0.08, 0.22);
                });
            }
        }
        Later.times(sl, 4, 5, 6, i -> {
            Vec3 way = out(random.nextDouble());
            for (int n = 0; n < 4; n++) ParticleShapes.spawn(sl, DEAD_LEAF.gravity(0.02f), feet.add(out(random.nextDouble()).scale(4 + 6 * random.nextDouble())).add(0, 0.5 + 2 * random.nextDouble(), 0), way.scale(0.1));
        });
    }

    /** The mark over a sinner, 1 to 7: sent whenever it changes and every 2 seconds. */
    static void sins(LivingEntity target, ServerLevel sl, int sins) {
        int count = Mth.clamp(sins, 1, SINS.length), last = MARKED.getOrDefault(target.getUUID(), 0), life = 40 + LAP;
        boolean more = last != count;
        MARKED.put(target.getUUID(), count);
        Later.run(sl, 100, () -> { if (!TURNS.containsKey(target.getUUID() + MARK_TAG)) MARKED.remove(target.getUUID()); });
        float size = (0.3f + 0.05f * count) * signSize(target);
        ModelFx mark = SINS[count - 1].scale(size).tag(again(sl, target, MARK_TAG)).lifetime(life).fade(last == 0 ? 4 : 0, 6)
                .during(0, 10, pose().yaw(26), Ease.OUT).during(10, 30, pose().yaw(-26), Ease.IN_OUT).during(30, 40, pose().yaw(0), Ease.IN);
        if (more) mark = mark.during(0, 0, pose().scale(last == 0 ? 0.2f : 0.85f)).during(0, 5, pose().scale(1.45f), Ease.OUT).during(5, 11, pose().scale(1f), Ease.IN_OUT);
        else mark = mark.during(0, 20, pose().up(0.05f), Ease.IN_OUT).during(20, 40, pose().up(0), Ease.IN_OUT);
        showOn(sl, target, mark, over(target, 0.25 + 0.75 * size));                 // its cut side to everyone who looks
        if (more) {                                                                 // they see their own for a moment, small, over everything else
            inView(target, SINS[count - 1].scale(0.13f).lifetime(40).fade(3, 10).key(0, pose().yaw(180).forward(0.95f).up(0.62f).scale(0.4f)).key(8, pose().up(0.46f).scale(1.2f), Ease.OUT_BACK).key(14, pose().scale(1f)).key(40, pose().spin(50)));
            Vec3 at = target.position().add(over(target, 0.25 + 0.75 * size));
            ParticleShapes.burst(sl, tinted(MOTE, 255, count < 3 ? 0xE0573F : count < 5 ? 0xB8602F : SIN), at, 5, 0.03, 0.1);
            shine(sl, at, SIN, 1.2f + 0.16f * count, 12, 0);
        }
        play(sl, target.position().add(over(target, 0.3)), "sins", 0.3f, 0.9f + 0.05f * count);
    }

    /** It has done harm again, and something in it is corrupted: body (1, 2), mind (3, 4), spirit (5, 6), all of it (7). */
    static void sinTakes(LivingEntity target, ServerLevel sl, int sins) {
        boolean all = sins >= 7;
        String part = all ? "all" : sins >= 5 ? "spirit" : sins >= 3 ? "mind" : "body";
        if (all || part.equals("body")) takesBody(target, sl);
        if (all || part.equals("mind")) takesMind(target, sl);
        if (all || part.equals("spirit")) takesSpirit(target, sl);
        if (all) {                                                                  // the whole apple falls through it
            float size = 1.5f * signSize(target);
            showOn(sl, target, SINS[6].scale(size).lifetime(26).fade(2, 5).key(0, pose().scale(0.3f).up(1.4f)).key(8, pose().scale(1f).up(1.1f), Ease.OUT_BACK).key(13, pose().up(1.35f), Ease.OUT).key(20, pose().up(-target.getBbHeight() * 0.8f).scale(0.8f), Ease.IN).key(26, pose().scale(0.3f)), over(target, 0.2));
            rays(sl, chest(target), SIN, 6 * signSize(target), 26, 18);
            Later.run(sl, 19, () -> {
                spreading(sl, ROUND_SMOKE.color(tint(230, 0x3C2A4C)).width(0.9f).lifetime(16), target.position(), 0.4, 5);
                ParticleShapes.burst(sl, WISP, chest(target), 10, 0.08, 0.26);
            });
        }
        play(sl, chest(target), "sin_takes_" + part, 1, 1);
    }

    /** Veins of ink climb over it, and red threads come off. */
    private static void takesBody(LivingEntity one, ServerLevel sl) {
        ModelFx veins = squat(one) ? VEINS_OF_INK.scale(one.getBbWidth() * 1.2f, one.getBbHeight() * 0.54f, one.getBbWidth() * 1.4f) : fitted(VEINS_OF_INK, one, 1.06f);
        worn(sl, one, veins.lifetime(48).fade(1, 14).key(0, pose().frame(0)).key(14, pose().frame(2), Ease.OUT).key(20, pose().scale(1.05f), Ease.OUT).key(48, pose().scale(1f), Ease.IN_OUT), 0);
        ParticleShapes.burst(sl, STRAND.color(tint(255, BLOOD)).endColor(tint(0, BLOOD)), chest(one), 6, 0.04, 0.13);
        Later.run(sl, 6, () -> ParticleShapes.burst(sl, WISP, chest(one), 4, 0.03, 0.1));
        inCorners(one, VEINS_OF_INK.scale(0.5f, 0.4f, 0.5f).key(0, pose().frame(2)), 0.98f, -0.75f, 40);
    }

    /** Words wind themselves tight round its head. */
    private static void takesMind(LivingEntity one, ServerLevel sl) {
        Vec3 head = one.getEyePosition().add(Spells.flatLook(one).scale(headAhead(one)));
        float size = signSize(one);
        for (int i = 0; i < 3; i++)
            ParticleShapes.modelOn(sl, lying("ring_word").color(tint(240, SIN)).unseenByWearer().scale(1.5f * size).delay(i * 5).lifetime(24).fade(4, 6).key(0, pose().up(0.3f * i - 0.3f).pitch(14 - 14 * i).spin(0).scale(1f)).key(24, pose().up(0).spin(260 * (i % 2 == 0 ? 1 : -1)).scale(0.25f), Ease.IN), one, head.subtract(one.position()), 0, 0, 0);
        Later.times(sl, 2, 3, 6, i -> {
            Vec3 way = out(i * 0.29);
            ParticleShapes.spawn(sl, i % 2 == 0 ? LETTER.color(tint(255, SIN)).endColor(tint(0, SIN)) : WISP.size(0.12f), head.add(way.scale(0.9 * size)), way.cross(Spells.UP).scale(0.05).subtract(way.scale(0.05)));
        });
        if (one instanceof ServerPlayer player) FogVeil.show(player, "cp_sin_mind", 0x241A30, 4, 30, 36);
    }

    /** Its spirit is drawn half out of it, pale, and what goes back in is darker. */
    private static void takesSpirit(LivingEntity one, ServerLevel sl) {
        ModelFx soul = fitted(GHOSTLY, one, 1.02f);
        double high = one.getBbHeight() * 0.5;
        worn(sl, one, soul.color(tint(225, 0xE6DCFA)).lifetime(22).fade(3, 3).key(0, pose().frame(0).forward(-0.1f)).key(16, pose().forward(-0.85f * tall(one)).up(0.5f * tall(one)).roll(8).frame(3), Ease.OUT).key(22, pose().frame(4)), high);
        worn(sl, one, soul.color(tint(235, 0x4A3462)).delay(20).lifetime(18).fade(3, 5).key(0, pose().frame(4).forward(-0.85f * tall(one)).up(0.5f * tall(one)).roll(8)).key(16, pose().forward(0).up(0).roll(0).frame(0), Ease.IN), high);
        Later.times(sl, 4, 4, 4, i -> ParticleShapes.spawn(sl, tinted(GHOST, 220, 0xE6DCFA), chest(one).subtract(Spells.flatLook(one).scale(0.55 * wide(one))).add(SpellFx.jitter(0.2)), new Vec3(0, 0.04, 0)));
    }

    /** One begins to grow younger, for that long. */
    static void unborn(LivingEntity caster, LivingEntity target, ServerLevel sl, int ticks) {
        keep(sl, target, YEARS_TAG, ticks, 40, 0.08, (from, life) -> {              // its years lie round it like those of a tree, and there are fewer and fewer
            float size = 1.5f * wide(target);
            return YEAR.color(tint(215, 0xF2D9A6)).scale(size, 1, size).key(0, pose().scale(1.25f - 0.95f * from / ticks).spin(from * -4f)).key(life + LAP, pose().scale(1.25f - 0.95f * Math.min(1, (float) (from + life + LAP) / ticks)).spin((from + life + LAP) * -4f));
        });
        drawn(sl, chest(target), caster, 0xF2D9A6, 5, 0.16f, 14);
        shine(sl, chest(target), 0xF2D9A6, 2.6f * signSize(target), 20, 0);
        Later.times(sl, 0, 4, 5, i -> ParticleShapes.spawn(sl, LETTER.color(tint(255, 0xF2D9A6)).endColor(tint(0, 0xF2D9A6)), chest(target).add(out(i * 0.38).scale(0.7)), new Vec3(0, 0.05, 0)));
        play(sl, chest(target), "unborn", 1, 1);
    }

    /** The shell that closes round it is made to its measure as it is now: like the bands, wide enough for four legs. */
    private static ModelFx unbornShell(LivingEntity one) {
        return squat(one) ? UNBORN.scale(one.getBbWidth() * 1.4f, one.getBbHeight() * 0.56f, one.getBbWidth() * 1.4f) : fitted(UNBORN, one, 1.12f);
    }

    /** A step younger, 1 to 5. */
    static void younger(LivingEntity target, ServerLevel sl, int step) {
        int now = Mth.clamp(step, 1, 5), life = 40 + LAP;
        worn(sl, target, unbornShell(target).tag(again(sl, target, SHELL_TAG)).lifetime(life).key(0, pose().frame(now - 1).scale(now == 1 ? 1 : 1.12f)).key(9, pose().frame(now).scale(1f), Ease.OUT_BACK), 0);
        float w = 1.7f * wide(target);
        for (int i = 0; i < 2; i++)                                                 // a year leaves the wood: the ring runs in and is gone
            ParticleShapes.modelOn(sl, YEAR.unseenByWearer().color(tint(245, i == 0 ? 0xFFE7B8 : LIGHT)).scale(w, 1, w).delay(i * 3).lifetime(14).fade(1, 4).key(0, pose().scale(1.5f).spin(0).pitch(i == 0 ? 8 : -10)).key(14, pose().scale(0.12f).spin(-220), Ease.IN), target, new Vec3(0, target.getBbHeight() * (0.35 + 0.35 * i), 0), 0, 0, 0);
        Later.run(sl, 12, () -> {
            ParticleShapes.burst(sl, tinted(MOTE, 255, 0xFFE7B8), chest(target), 6, 0.03, 0.1);
            ParticleShapes.burst(sl, SHELL.size(0.05f), chest(target), 3, 0.03, 0.09);
        });
        inView(target, YEAR.scale(0.75f).color(tint(190, 0xFFE7B8)).lifetime(16).fade(2, 6).key(0, pose().forward(0.9f).pitch(90).scale(1.8f)).key(16, pose().scale(0.7f).spin(-120), Ease.IN));
        inView(target, UNBORN.scale(0.72f, 0.4f, 0.72f).lifetime(life - LAP).fade(3, 3).key(0, pose().forward(0.3f).up(-1.14f + 0.04f * now).frame(Math.min(now, 3) - 1)).key(9, pose().frame(Math.min(now, 3)), Ease.OUT_BACK));     // it comes up round them
        if (now > 2 && target instanceof ServerPlayer player) FogVeil.show(player, "cp_unborn", EGGSHELL, 3, 60 - 9 * now, life);
        play(sl, chest(target), "younger", 0.9f, 0.86f + 0.1f * now);
    }

    /** And is an egg for that long. */
    static void unbornEgg(ServerLevel sl, Vec3 at, int ticks) {
        Vec3 ground = floor(sl, at);
        int life = ticks + 6;
        for (ModelFx part : new ModelFx[]{UNBORN_EGG, UNBORN_STAR}) {
            ModelFx egg = part.scale(0.85f).lifetime(life).fade(0, 6).key(0, pose().scale(0.6f)).key(5, pose().scale(1.06f), Ease.OUT_BACK).key(8, pose().scale(1f).roll(0));
            for (int t = 14, side = 1; t + 6 < ticks; t += 9, side = -side) egg = egg.key(t, pose().roll(6 * side), Ease.IN_OUT);     // it rocks, very softly
            placed(sl, egg.key(Math.max(10, ticks - 1), pose().roll(0), Ease.IN_OUT), ground, 0, 0.5);
        }
        rays(sl, ground.add(0, 0.5, 0), LIGHT, 2.4f, 24, 2);
        ParticleShapes.burst(sl, SHELL.size(0.05f), ground.add(0, 0.5, 0), 6, 0.03, 0.12);
        Later.times(sl, 4, 5, Math.max(1, ticks / 5), i -> ParticleShapes.spawn(sl, tinted(MOTE, 240, LIGHT), ground.add(out(i * 0.38).scale(0.5)).add(0, 0.2, 0), new Vec3(0, 0.035, 0)));
        play(sl, ground, "unborn_egg", 1, 1);
    }

    /** It is interrupted: the years come back. */
    static void unbornBreaks(LivingEntity target, ServerLevel sl) {
        takeOff(sl, target, SHELL_TAG);
        if (target instanceof ServerPlayer player) FogVeil.lift(player, "cp_unborn");
        letGo(sl, target, YEARS_TAG);
        worn(sl, target, unbornShell(target).lifetime(16).fade(0, 6).key(0, pose().frame(4)).key(2, pose().scale(1.08f)).key(10, pose().frame(6).scale(1.2f), Ease.OUT).key(16, pose().up(-0.4f), Ease.IN), 0);
        float w = 1.7f * wide(target);
        for (int i = 0; i < 4; i++)
            ParticleShapes.modelOn(sl, YEAR.unseenByWearer().color(tint(245, i % 2 == 0 ? 0xFFE7B8 : LIGHT)).scale(w, 1, w).delay(i * 2).lifetime(16).fade(0, 9).key(0, pose().scale(0.15f).pitch(12 - 8 * i)).key(16, pose().scale(1.9f).spin(200), Ease.OUT), target, new Vec3(0, target.getBbHeight() * (0.2 + 0.2 * i), 0), 0, 0, 0);
        ParticleShapes.burst(sl, SHELL, chest(target), 16, 0.1, 0.32);
        ParticleShapes.burst(sl, tinted(MOTE, 255, 0xFFE7B8), chest(target), 10, 0.06, 0.2);
        rays(sl, chest(target), 0xFFE7B8, 3 * signSize(target), 14, 0);
        play(sl, chest(target), "unborn_breaks", 1.2f, 1);
    }

    // ----- the Next Universe (PrimogenitorFxUniverse) -----

    /** The next universe over their head: sent every second, "grown" 0 to 1, "health" 0 to 1, bigger and brighter the more it was fed. Everybody within 64 blocks sees it, and stars in the daytime. */
    static void universe(LivingEntity caster, ServerLevel sl, float grown, float health, int fed) {
        PrimogenitorFxUniverse.grows(caster, sl, grown, health, fed);
        play(sl, caster.position().add(over(caster, 2)), "universe", 1.2f + 1.6f * grown, 0.94f + 0.14f * grown);
    }

    /** Something that died goes into it. */
    static void universeEats(LivingEntity caster, ServerLevel sl, Vec3 from) {
        PrimogenitorFxUniverse.eats(caster, sl, from);
        play(sl, caster.position().add(over(caster, 2)), "universe_eats", 1.2f, 1);
    }

    /** It was struck. */
    static void universeHurt(LivingEntity caster, ServerLevel sl) {
        PrimogenitorFxUniverse.hurt(caster, sl);
        play(sl, caster.position().add(over(caster, 2)), "universe_hurt", 1.6f, 1);
    }

    /** It is put out. */
    static void universeDies(LivingEntity caster, ServerLevel sl) {
        PrimogenitorFxUniverse.dies(caster, sl);
        play(sl, caster.position().add(over(caster, 2)), "universe_dies", 3, 1);
    }

    /** It is born: everything is white, and then new. */
    static void universeBorn(LivingEntity caster, ServerLevel sl, double radius) {
        PrimogenitorFxUniverse.born(caster, sl, radius);
        play(sl, caster.position().add(over(caster, 2)), "universe_born", 4, 1);
    }

    /** A friend is newborn, and nothing of theirs can die for that long. */
    static void newborn(LivingEntity one, ServerLevel sl, int ticks) {
        int white = PrimogenitorFxUniverse.whiteFor(sl);                            // nobody sees it before the white has lifted
        Later.run(sl, white, () -> {
            if (!one.isAlive() || one.level() != sl) return;
            PrimogenitorFxUniverse.newborn(one, sl, Math.max(20, ticks - white));
            play(sl, chest(one), "newborn", 0.7f, 1);
        });
    }
}
