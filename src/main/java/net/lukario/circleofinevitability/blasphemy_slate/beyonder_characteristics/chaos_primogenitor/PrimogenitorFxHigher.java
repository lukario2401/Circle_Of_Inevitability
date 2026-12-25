package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.UnaryOperator;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorFx.*;

/**
 * Looks and sounds of keys 5 and 6 of the Chaos Primogenitor Pathway (Banshee, Madame, Divine Mother). The abilities only call these. The forms: PrimogenitorFxForms.
 *
 * Models: tools/model_gen/chaos_primogenitor, shelf 'higher' (banshee.py, summons.py, wilderness.py, mother.py say what each one is). Particles:
 * higher_particles.py. Sounds: circle_of_inevitability:chaos_primogenitor.NAME, silent until they exist. See one with /chaosprimogenitorfxhigher.
 * What a body wears for long goes through stays(...): sent in pieces under tags of its own, so that a step or a wing beat goes on where the last piece left it.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
final class PrimogenitorFxHigher {

    // =========================
    // Colours, particles, lines
    // =========================
    /** Torn air, the fire of noon, embers, the smoke of the spirit, the cloth of the wraith, the night, white ash, frost, dew, the light in a grave. */
    static final int PALE = 0xF4EFE2, NOON = 0xFFD25A, EMBERS = 0xFF8A3A, VIOLET = 0x6E6288, TEAL = 0x94ACA4, NIGHT = 0x5A56B4, ASHEN = 0xDAD8D0, FROST = 0xC8E8FA, DEW = 0xCFF5DC, GRAVE = 0x7CCB86, BOLT = 0xA8D0FF, TEARS = 0x9AD4FF;

    static final ParticleFx FEATHER = bit("feather_0", "feather_1").fadeOut().size(0.12f).endSize(0.1f).sizeRandom(0.4f).lifetime(34, 20).gravity(0.07f).friction(0.88f).spin(7f).randomRotation();
    static final ParticleFx INK_FEATHER = bit("feather_ink").fadeOut().size(0.12f).endSize(0.1f).sizeRandom(0.4f).lifetime(30, 18).gravity(0.07f).friction(0.88f).spin(7f).randomRotation();
    static final ParticleFx GRAY_FEATHER = bit("feather_gray").fadeOut().size(0.12f).endSize(0.1f).sizeRandom(0.4f).lifetime(44, 26).gravity(0.035f).friction(0.9f).spin(5f).randomRotation();
    static final ParticleFx EMBER = bit("ember_0", "ember_1").size(0.07f).endSize(0.015f).sizeRandom(0.6f).lifetime(20, 14).gravity(-0.05f).friction(0.9f).glow();
    static final ParticleFx FIRE = bit("fire_0", "fire_1", "fire_2", "fire_3").fadeOut().size(0.2f).endSize(0.08f).sizeRandom(0.5f).lifetime(13, 9).gravity(-0.07f).friction(0.88f).glow();
    static final ParticleFx FLAKE = bit("flake").fadeOut().size(0.08f).endSize(0.06f).sizeRandom(0.5f).lifetime(32, 20).gravity(0.04f).friction(0.9f).spin(5f).randomRotation().glow();
    static final ParticleFx STAR = bit("star").fadeOut().size(0.12f).endSize(0.03f).sizeRandom(0.6f).lifetime(18, 14).gravity(0.01f).friction(0.9f).glow();
    static final ParticleFx ASH = bit("ash_0", "ash_1").fadeOut().size(0.045f).endSize(0.04f).sizeRandom(0.6f).lifetime(60, 40).gravity(0.02f).friction(0.94f).spin(3f).randomRotation();
    static final ParticleFx RAG = bit("rag_0", "rag_1").fadeOut().size(0.24f).endSize(0.34f).sizeRandom(0.4f).lifetime(22, 14).gravity(-0.02f).friction(0.9f).spin(4f).randomRotation();

    static final SlashFx ROUND_TORN = SlashFx.arc("fx/chaos_primogenitor/line_torn").flat().core(0).width(1.2f).taper(SlashFx.Taper.UNIFORM).lifetime(12).sweep(2).translucent();
    /** What claws leave in the air. */
    static final SlashFx CLAWED = SlashFx.arc("fx/chaos_primogenitor/line_torn").core(0).radius(1.3f).arc(130f).width(0.4f).taper(SlashFx.Taper.CRESCENT).lifetime(8).sweep(3).translucent();

    private static ParticleFx bit(String... names) {
        String[] paths = new String[names.length];
        for (int i = 0; i < names.length; i++) paths[i] = "fx/chaos_primogenitor/" + names[i];
        return ParticleFx.of(paths);
    }

    // =========================
    // Models
    // =========================
    private static ModelFx big(String name) {
        return solid("higher/" + name);
    }

    private static ModelFx mid(String name) {
        return middle("higher/" + name);
    }

    private static ModelFx glowing(String name) {
        return light("higher/" + name);
    }

    static final ModelFx WINGS = big("wings").frames(8).smooth(), WING_TIP = big("wing_tip"), QUILL = mid("feather"), INK_QUILL = mid("feather_black"), GRAY_QUILL = mid("feather_gray");
    static final ModelFx TORN = glowing("torn_ring").frames(3).smooth(), TORN_DARK = glowing("torn_ring_dark"), DRILL = glowing("drill").pivot(8, 8, 23).frames(5).smooth(), AIR_CRACK = glowing("air_crack");
    private static final ModelFx[] CURSES = {mid("curse_1"), mid("curse_2"), mid("curse_3")}, EGG_CRACKS = {lying("higher/egg_crack_1"), lying("higher/egg_crack_2"), lying("higher/egg_crack_3")};
    static final ModelFx EGG = big("egg").frames(3).smooth(), EGG_OPEN = big("egg_open").frames(4).smooth(), EGG_SMALL = mid("egg_small"), EGG_BURST = big("egg_burst").frames(3).smooth();
    static final ModelFx DEVIL = big("devil").frames(5).smooth(), SPIRIT = big("evil_spirit").frames(5).smooth().seeThrough(), WRAITH = big("wraith").frames(5).smooth().seeThrough(), SPAWN = big("star_spawn").frames(5).smooth(), DEMON = big("demon").frames(5).smooth();
    private static final ModelFx DOOR_DEVIL = big("door_devil").frames(3).smooth(), DOOR_SMOKE = big("door_smoke").seeThrough(), DOOR_SHROUD = big("door_shroud").frames(4).smooth().seeThrough(), DOOR_SKY = glowing("door_sky").frames(3).smooth(), DOOR_GATE = big("door_gate").frames(3).smooth();
    static final ModelFx STAR_RING = glowing("star_ring"), STAR_ARM = big("star_arm").frames(3).smooth(), POSSESSION = big("possession").frames(5).smooth().seeThrough();
    static final ModelFx KNIGHT = big("death_knight").frames(5).smooth(), REVENANT = big("revenant"), OLD_FIELD = big("old_field").frames(3).smooth(), FOLDED = mid("folded_land");
    static final ModelFx RAVEN = mid("raven").frames(5).smooth(), HANGING_EGG = big("hanging_egg").pivot(8, 60, 8), SOUL_LAMP = mid("soul_lamp"), MIST = lying("higher/mist_sheet"), LILY = big("water_lily").frames(3).smooth(), WIND_NEST = mid("wind_nest");
    static final ModelFx WEED = big("weed_grasp").frames(3).smooth(), DARK_POOL = big("dark_pool").seeThrough(), OTHER_SIDE = big("other_side").frames(3).smooth();
    private static final ModelFx CARRIAGE = big("carriage").frames(3).smooth(), WHEEL_BACK = mid("carriage_wheel_back"), WHEEL_FRONT = mid("carriage_wheel_front"), LAMP_LIGHT = glowing("lamp_light"), TRACK = big("wheel_track").seeThrough();
    static final ModelFx BRANCH = mid("pomelo_branch"), DEW_DROPS = glowing("dew_drops"), DEW_SPLASH = lying("higher/dew_splash").frames(3).smooth(), GRAVESTONE = big("headstone"), OPEN_GRAVE = big("grave").frames(4).smooth();
    static final ModelFx LIGHT_ARMS = big("light_arms").frames(3).smooth(), HELD_LIGHT = glowing("held_light");
    static final ModelFx NOON_SUN = glowing("noon"), SUN_FLAMES = lying("higher/sun_flames"), STORM_RING = big("storm_ring").pivot(8, 8, 8).seeThrough(), SKY_BOLT = lying("higher/sky_bolt"), ICE_SPIKES = big("ice_spikes").frames(3).smooth().seeThrough(), ICE_SHUT = big("ice_shut").frames(3).smooth().seeThrough();
    static final ModelFx NIGHT_VEIL = big("night_veil").seeThrough(), WAR_SWORD = big("war_sword"), STAR_DOOR = big("star_door").frames(3).smooth(), FATE_RING = lying("higher/fate_ring"), FATE_THREAD = big("fate_thread"), MASK = mid("weeping_mask");
    static final ModelFx SHED_SKIN = big("shed_skin").frames(4).smooth().seeThrough(), TWIG_CHILD = big("twig_child").frames(3).smooth();

    /** One of the nine little gods: its body (made for the light in two arms), what moves about it by itself, its colour. */
    record God(ModelFx body, ModelFx about, int rgb) {}

    static final Map<String, God> GODS = Map.of(
            "sun", new God(mid("god_sun"), mid("god_sun_b"), NOON), "storm", new God(mid("god_storm"), glowing("god_storm_b"), BOLT), "winter", new God(mid("god_winter"), mid("god_winter_b"), FROST),
            "night", new God(mid("god_night"), mid("god_night_b").seeThrough(), 0xB8B4FF), "grave", new God(mid("god_grave"), mid("god_grave_b"), GRAVE), "war", new God(mid("god_war"), glowing("god_war_b"), 0xFF7A3A),
            "stars", new God(mid("god_stars"), glowing("god_stars_b"), 0xC8C4FF), "fate", new God(mid("god_fate"), mid("god_fate_b"), 0xE8B84A), "mind", new God(mid("god_mind"), mid("god_mind_b"), 0xC8A8FF));

    static God god(String nature) {
        return GODS.getOrDefault(nature, GODS.get("stars"));
    }

    // =========================
    // What is there for a while
    // =========================
    private static final String WINGS_TAG = "cph_wings", CURSE_TAG = "cph_curse", BODY_TAG = "cph_body", POSSESSED_TAG = "cph_possessed", REVENANT_TAG = "cph_revenant", ARMS_TAG = "cph_arms", HELD_TAG = "cph_held", ABOUT_TAG = "cph_about",
            COACH_TAG = "cph_coach", EGG_TAG = "cph_egg", STIRS_TAG = "cph_stirs", EDGE_TAG = "cph_edge";
    /** Whatever is sent again takes the next of so many tags; the piece before it goes one tick later, so that nothing blinks. */
    private static final int TAGS = 4;
    /** Sent again within so many ticks after its end, it counts as never gone. */
    private static final int LATE = 6;
    /** A body is drawn in pieces of so many ticks. */
    private static final int STEP = 20;

    /** What one body wears under one tag, or what stands at one place: since when, which tag is the newest, how far its step is (0 to 1), what state it is in. */
    private static final class Kept {
        private final long since;
        private long until, moved;
        private int turn, rgb = LIGHT;
        private float phase, mode, yaw;
        private Vec3 at = Vec3.ZERO;
        private Entity body;
        private Object run = this;

        private Kept(long now) {
            since = now;
        }
    }

    private static final Map<String, Kept> KEPT = new HashMap<>();

    private PrimogenitorFxHigher() {}

    @SubscribeEvent
    public static void onPrimogenitorFxHigherServerStops(ServerStoppingEvent event) {
        KEPT.clear();
    }

    /** What is kept under this name, begun now if there is nothing (or if it ended). It lasts at least so many ticks more. */
    private static Kept kept(ServerLevel sl, String name, int ticks) {
        long now = sl.getGameTime();
        Kept kept = KEPT.get(name);
        if (kept == null || now > kept.until + LATE || now < kept.since) KEPT.put(name, kept = new Kept(now));
        kept.until = now + ticks;
        Kept mine = kept;
        Later.run(sl, ticks + LATE + 1, () -> { if (sl.getGameTime() > mine.until + LATE) KEPT.remove(name, mine); });
        return kept;
    }

    /** The tag for its next piece. */
    private static String next(Kept kept, String tag) {
        kept.turn = (kept.turn + 1) % TAGS;
        return tag + kept.turn;
    }

    private static String before(Kept kept, String tag) {
        return tag + (kept.turn + TAGS - 1) % TAGS;
    }

    /** One piece of what a body wears: 'from' ticks after it began (0: it comes now), for 'life' ticks. */
    @FunctionalInterface
    private interface Piece {
        ModelFx look(Kept kept, int from, int life);
    }

    /**
     * What a body wears for so long, for everyone but its own eyes, 'height' over its feet. Sent again before it ends (by whoever calls), it goes on
     * without a blink: 'from' keeps counting, and the look can go on where its last piece stopped.
     */
    private static void stays(ServerLevel sl, LivingEntity one, String tag, int ticks, int piece, double height, Piece look) {
        stays(sl, one, tag, ticks, piece, height, 0, look);
    }

    /** "ownEyes": how large they see it themselves (0 not at all, 1 like everyone). Smaller than 1: once it has come, it draws in to that, out of their way. */
    private static void stays(ServerLevel sl, LivingEntity one, String tag, int ticks, int piece, double height, float ownEyes, Piece look) {
        String name = one.getUUID() + tag;
        Kept kept = kept(sl, name, ticks);
        Object mine = new Object();
        kept.run = mine;
        Later.repeat(sl, piece, ticks, t -> {
            if (KEPT.get(name) != kept || kept.run != mine) return false;
            if (!one.isAlive() || one.level() != sl) {
                KEPT.remove(name, kept);
                return false;
            }
            int from = (int) (sl.getGameTime() - kept.since), life = Math.min(piece, ticks - t) + 3;
            ModelFx model = look.look(kept, from, life).tag(next(kept, tag)).lifetime(life).fade(from == 0 ? 3 : 0, t + piece >= ticks ? 3 : 0);
            boolean small = ownEyes > 0 && ownEyes < 1 && from > 0;
            ParticleShapes.modelOnTurning(sl, ownEyes == 0 || small ? model.unseenByWearer() : model, one, new Vec3(0, height, 0), 0, 0, 0);
            if (small) ParticleShapes.modelOnTurning(sl, model.firstPersonOnly().during(0, from <= piece ? 14 : 0, pose().scale(ownEyes), Ease.IN_OUT), one, new Vec3(0, height, 0), 0, 0, 0);
            String last = before(kept, tag);
            Later.run(sl, 1, () -> ParticleShapes.clearModels(sl, one, last));
            return true;
        });
    }

    /** It takes that off now. */
    private static void takeOff(ServerLevel sl, Entity one, String tag) {
        KEPT.remove(one.getUUID() + tag);
        for (int i = 0; i < TAGS; i++) ParticleShapes.clearModels(sl, one, tag + i);
    }

    /** What stands at a place under an id: the model gets the next tag, what stood there goes a tick later. */
    private static void stands(ServerLevel sl, Kept kept, String tag, ModelFx model, Vec3 at, float yaw) {
        ParticleShapes.model(sl, model.tag(next(kept, tag)), at, yaw, 0, 0);
        String last = before(kept, tag);
        Later.run(sl, 1, () -> ParticleShapes.clearModels(sl, at, last));
    }

    private static void standsNoMore(ServerLevel sl, Vec3 at, String tag) {
        KEPT.remove(tag);
        for (int i = 0; i < TAGS; i++) ParticleShapes.clearModels(sl, at, tag + i);
    }

    // =========================
    // How bodies move
    // =========================

    /** Round after round through the frames 0 to 'last' (which looks like 0), going on at 'phase' (0 to 1), 'per' rounds a tick. */
    private static ModelFx going(ModelFx model, int last, float phase, float per, int life) {
        ModelFx moving = model.during(0, 0, pose().frame(phase * last));
        float at = 0, part = phase;
        while (at < life) {
            float left = (1 - part) / per;
            int from = Math.round(at), to = Math.max(from + 1, Math.round(at + left));
            if (to >= life) return moving.during(from, life, pose().frame(last * Math.min(1, part + (life - from) * per)));
            moving = moving.during(from, to, pose().frame(last)).during(to, to, pose().frame(0));
            at += left;
            part = 0;
        }
        return moving;
    }

    /** How fast it goes, in blocks a tick. */
    private static double pace(ServerLevel sl, Kept kept, Entity one) {
        long now = sl.getGameTime();
        double pushed = one.getDeltaMovement().horizontalDistance(), went = kept.moved > 0 && now > kept.moved ? one.position().subtract(kept.at).horizontalDistance() / (now - kept.moved) : 0;
        kept.at = one.position();
        kept.moved = now;
        return Math.min(0.7, Math.max(pushed, went));
    }

    /** It walks: a whole round of its step takes 'stride' blocks. Standing, it breathes. */
    private static ModelFx walking(ServerLevel sl, ModelFx model, Kept kept, Entity one, float stride, int life) {
        double pace = pace(sl, kept, one);
        if (pace < 0.025) {
            float phase = kept.phase;
            kept.phase = 0;
            return model.during(0, 0, pose().frame(phase * 4)).during(0, 5, pose().frame(phase > 0.5f ? 4 : 0)).during(5, 5, pose().frame(0)).during(5, 5 + (life - 5) / 2, pose().frame(0.22f), Ease.IN_OUT).during(5 + (life - 5) / 2, life, pose().frame(0), Ease.IN_OUT);
        }
        float per = (float) Math.min(1 / 7.0, pace / stride);
        ModelFx moving = going(model, 4, kept.phase, per, life);
        kept.phase = (kept.phase + per * STEP) % 1;
        return moving;
    }

    /** It never stands still: a round in so many ticks. */
    private static ModelFx drifting(ModelFx model, Kept kept, int round, int life, int piece) {
        ModelFx moving = going(model, 4, kept.phase, 1f / round, life);
        kept.phase = (kept.phase + (float) piece / round) % 1;
        return moving;
    }

    // =========================
    // Shared: places, who sees it, small things
    // =========================

    /** For everyone but the one it comes from: they see their own version of it (inView). */
    private static void forOthers(ServerLevel sl, Entity from, ModelFx model, Vec3 at, Vec3 look) {
        float yaw = Spells.yawOf(look), pitch = (float) -Math.toDegrees(Math.atan2(look.y, look.horizontalDistance()));
        for (ServerPlayer viewer : sl.players()) if (viewer != from && viewer.distanceToSqr(at) < 96 * 96) ParticleShapes.modelFor(viewer, model, at, yaw, pitch, 0);
    }

    /** The same with its top along the way: what flies into somebody, whose own eyes it would fill. */
    private static void forOthersAlong(ServerLevel sl, Entity to, ModelFx model, Vec3 at, Vec3 way) {
        float pitch = 90 - (float) Math.toDegrees(Math.asin(Mth.clamp(way.normalize().y, -1, 1)));
        for (ServerPlayer viewer : sl.players()) if (viewer != to && viewer.distanceToSqr(at) < 96 * 96) ParticleShapes.modelFor(viewer, model, at, Spells.yawOf(way), pitch, 0);
    }

    private static Vec3 flat(Vec3 way, Vec3 or) {
        Vec3 flat = way.multiply(1, 0, 1);
        return flat.lengthSqr() < 1.0E-4 ? or : flat.normalize();
    }

    /** Out from a middle, 'turn' of a whole round (0 to 1). */
    private static Vec3 out(double turn) {
        return new Vec3(Math.sin(turn * Math.TAU), 0, -Math.cos(turn * Math.TAU));
    }

    /** Somewhere on a disc. */
    private static Vec3 about(RandomSource random, double radius) {
        return out(random.nextDouble()).scale(radius * Math.sqrt(random.nextDouble()));
    }

    /** The middle of a body, a little up. */
    private static Vec3 belly(Entity one) {
        return one.position().add(0, one.getBbHeight() * 0.5, 0);
    }

    /** On the back of a body, or lying on top of what goes on four legs. Its height: backHigh. */
    private static ModelFx.Pose behind(LivingEntity one, float off) {
        return squat(one) ? pose().up(off).pitch(80) : pose().forward(-one.getBbWidth() * 0.27f - off);
    }

    private static double backHigh(LivingEntity one) {
        return one.getBbHeight() * (squat(one) ? 0.98 : 0.68);
    }

    /** A ring of dust and a few puffs where something heavy lands. */
    private static void dust(ServerLevel sl, Vec3 ground, float size, int rgb) {
        spreading(sl, ROUND_SMOKE.color(tint(190, rgb)).width(0.6f * size).lifetime(12), ground, 0.3 * size, 1.5 * size);
        for (int i = 0; i < 6; i++) {
            Vec3 way = out(sl.getRandom().nextDouble());
            ParticleShapes.spawn(sl, tinted(PUFF, 170, rgb).size(0.17f * size).endSize(0.42f * size), ground.add(way.scale(0.4 * size)).add(0, 0.1, 0), way.scale(0.07 * size));
        }
    }

    /** The light of that colour behind something, its face to everyone. */
    private static void shine(ServerLevel sl, Vec3 at, int rgb, float size, int ticks, int delay) {
        facing(sl, HALO.color(tint(210, rgb)).scale(size / 1.6f).delay(delay).lifetime(ticks).fade(3, ticks / 2).key(0, pose().scale(0.3f)).key(ticks / 3, pose().scale(1f), Ease.OUT), at);
    }

    /** Rays of that colour. */
    private static void rays(ServerLevel sl, Vec3 at, int rgb, float size, int ticks, int delay) {
        facing(sl, RAYS.color(tint(220, rgb)).scale(size / 2.5f).delay(delay).lifetime(ticks).fade(2, ticks / 2).key(0, pose().scale(0.15f).roll(-16)).key(Math.min(8, ticks / 3), pose().scale(1f), Ease.OUT_BACK).key(ticks, pose().scale(0.85f).roll(20), Ease.IN_OUT), at);
    }

    /** A picture of it at both lower corners of one's own view. */
    private static void inCorners(LivingEntity one, ModelFx model, float right, float up, int ticks) {
        for (int side = -1; side <= 1; side += 2)
            inView(one, (side < 0 ? model : model.mirrored()).lifetime(ticks).fade(3, ticks / 2).key(0, pose().forward(0.9f).right(right * side * 1.25f).up(up - 0.25f)).key(ticks / 3, pose().right(right * side).up(up), Ease.OUT));
    }

    // =========================
    // Key 5: Banshee
    // =========================

    /** How wide the shriek is, in blocks to a side for every block ahead. */
    private static final double SPREADS = 0.6;

    /** The deep breath before a shriek: the warning everybody can see and hear. The air closes, ring after ring, into their mouth. */
    static void breathesIn(LivingEntity caster, ServerLevel sl, int ticks) {
        float size = 2.2f * signSize(caster);
        Later.repeat(sl, 5, Math.max(1, ticks - 5), t -> {
            if (!caster.isAlive() || caster.level() != sl) return false;
            Vec3 look = caster.getLookAngle(), from = mouth(caster);
            float grown = 0.7f + 0.5f * t / ticks;
            forOthers(sl, caster, TORN.color(tint(150 + 90 * t / ticks, PALE)).scale(size * grown).lifetime(10).fade(3, 1).key(0, pose().forward(1.9f).frame(1.4f)).key(10, pose().forward(0.1f).scale(0.1f).frame(0.3f).roll(50), Ease.IN), from, look);
            inView(caster, TORN.color(tint(110, PALE)).scale(0.9f).lifetime(10).fade(4, 2).key(0, pose().forward(2.2f).up(-0.1f).frame(1.2f)).key(10, pose().scale(0.12f).up(-0.45f).frame(0.3f).roll(50), Ease.IN));
            for (int i = 0; i < 3; i++) {
                Vec3 start = from.add(look.scale(1.6 + 2 * sl.getRandom().nextDouble())).add(SpellFx.jitter(1.6));
                ParticleShapes.slashBetween(sl, WIND.color(tint(170, PALE)).width(0.35f).lifetime(8).sweep(5), start, from);
                ParticleShapes.spawn(sl, tinted(MOTE, 200, PALE).gravity(0), start, from.subtract(start).scale(0.12));
            }
            Vec3 ground = caster.position().add(about(sl.getRandom(), 3)).add(0, 0.2, 0);
            ParticleShapes.spawn(sl, sl.getRandom().nextBoolean() ? DEAD_LEAF : LEAF, ground, from.subtract(ground).scale(0.09));
            return true;
        });
        shine(sl, chest(caster).add(caster.getLookAngle().scale(0.2)), PALE, 1.4f * tall(caster), ticks, 4);
        play(sl, mouth(caster), "breathes_in", 1.2f, 1);
    }

    /** Death Shriek: a cone (or, on their ground, a wave in every direction) of so many blocks. One sees the voice: the air tears, ring after ring, and stands in cracks behind it. */
    static void shriek(LivingEntity caster, ServerLevel sl, double reach, boolean everywhere) {
        Vec3 from = mouth(caster);
        if (everywhere) shriekRound(caster, sl, from, reach);
        else shriekCone(caster, sl, from, reach);
        plumes(caster, sl, 6);
        play(sl, from, "shriek", 2, 1);
    }

    private static void shriekCone(LivingEntity caster, ServerLevel sl, Vec3 from, double reach) {
        Vec3 look = caster.getLookAngle(), start = from.add(look.scale(1.4));
        float wide = (float) (2 * SPREADS * reach), near = (float) (1.6 / reach);
        for (int i = 0; i < 6; i++) {
            ModelFx.Pose gone = pose().forward((float) reach - 1.4f).scale(1).frame(2);
            float roll = i * 47;
            ParticleShapes.modelFacing(sl, TORN.color(tint(235 - 22 * i, PALE)).scale(wide).delay(2 * i).lifetime(13).fade(0, 6).key(0, pose().scale(near).frame(0.4f).roll(roll)).key(13, gone.roll(roll + 24), Ease.OUT), start, look);
            if (i % 2 == 0) ParticleShapes.modelFacing(sl, TORN_DARK.color(tint(170, INK)).scale(wide * 0.97f).delay(2 * i).lifetime(12).fade(0, 7).key(0, pose().scale(near).roll(roll)).key(13, pose().forward((float) reach - 1.6f).scale(1).roll(roll + 24), Ease.OUT), start, look);
        }
        forOthers(sl, caster, rounds(DRILL.color(tint(235, PALE)).scale(1.7f * signSize(caster)).lifetime(16).fade(0, 7), 4, 5, 16).key(0, pose().scale(0.3f)).key(4, pose().scale(1), Ease.OUT_BACK).key(16, pose().scale(1.25f)), from, look);
        Vec3 right = flat(look.cross(Spells.UP), Spells.rightOf(caster)), up = right.cross(look);
        RandomSource random = sl.getRandom();
        for (int i = 0; i < 7; i++) {                                                                                 // cracks stand in the air where it went
            double far = reach * (0.25 + 0.1 * i), off = far * SPREADS * 0.75 * Math.sqrt(random.nextDouble()), a = random.nextDouble() * Math.TAU;
            Vec3 at = from.add(look.scale(far)).add(right.scale(Math.cos(a) * off)).add(up.scale(Math.sin(a) * off));
            facing(sl, AIR_CRACK.color(tint(235, PALE)).scale(1.2f + 0.16f * i).delay(2 + i).lifetime(20).fade(0, 13).key(0, pose().scale(0.3f).roll(i * 61)).key(3, pose().scale(1), Ease.OUT_BACK), at);
            Vec3 end = from.add(look.scale(reach * 0.8)).add(right.scale(Math.cos(a + 2) * reach * 0.4)).add(up.scale(Math.sin(a + 2) * reach * 0.4));
            ParticleShapes.slashBetween(sl, WIND.color(tint(190, PALE)).width(0.7f).delay(i / 2).lifetime(9).sweep(4), from.add(end.subtract(from).scale(0.12)), end);
        }
        Vec3 ground = flat(look, look);
        for (int i = 1; i <= 5; i++) {
            Vec3 at = floor(sl, caster.position().add(ground.scale(i * reach / 6)));
            Later.run(sl, i, () -> ParticleShapes.cone(sl, tinted(PUFF, 140, DUST).size(0.3f).endSize(0.8f), at.add(0, 0.2, 0), look, 100, 3, 0.1, 0.3));
        }
    }

    private static void shriekRound(LivingEntity caster, ServerLevel sl, Vec3 from, double reach) {
        float first = (float) Math.min(WIDEST_SHEET, reach);
        for (int i = 0; i < 3; i++) {
            Vec3 at = caster.position().add(0, caster.getBbHeight() * (0.15 + 0.3 * i), 0);
            ParticleShapes.model(sl, TORN.color(tint(230 - 30 * i, PALE)).scale(2 * first, 2 * first, 2 * first).delay(2 * i).lifetime(12).fade(0, 6).key(0, pose().pitch(90).scale(0.12f).frame(0.4f)).key(12, pose().scale(1).frame(2), Ease.OUT), at, i * 70, 0, 0);
            if (reach > first) spreading(sl, ROUND_TORN.color(tint(220 - 40 * i, PALE)).width(1.5f - 0.2f * i).delay(5 + 3 * i).lifetime(14), at.add(0, 0.3 * i, 0), first, reach);
        }
        RandomSource random = sl.getRandom();
        for (int i = 0; i < 10; i++) {
            Vec3 way = out((i + random.nextDouble() * 0.6) / 10), at = from.add(way.scale(reach * (0.3 + 0.5 * random.nextDouble()))).add(0, random.nextDouble() * 2 - 0.6, 0);
            facing(sl, AIR_CRACK.color(tint(235, PALE)).scale(1.3f + 0.8f * random.nextFloat()).delay(3 + i / 2).lifetime(20).fade(0, 13).key(0, pose().scale(0.3f).roll(i * 61)).key(3, pose().scale(1), Ease.OUT_BACK), at);
            ParticleShapes.slashBetween(sl, WIND.color(tint(180, PALE)).width(0.7f).lifetime(10).sweep(5), from.add(way), from.add(way.scale(reach * 0.8)));
        }
        dust(sl, caster.position(), 3, DUST);
    }

    /** It goes through one; "deadly": the soul is out. */
    static void shriekHits(LivingEntity target, ServerLevel sl, boolean deadly) {
        float size = signSize(target);
        Vec3 head = new Vec3(0, target.getEyeHeight(), 0);
        for (int i = 0; i < 2; i++)
            ParticleShapes.modelOnTurning(sl, TORN.unseenByWearer().color(tint(240, i == 0 ? PALE : EDGE)).scale(1.7f * size).delay(3 * i).lifetime(9).fade(0, 4).key(0, pose().forward(headAhead(target)).pitch(80).scale(1.3f).frame(2)).key(9, pose().scale(0.35f).frame(0).pitch(100), Ease.IN), target, head, 0, 0, 0);
        showOn(sl, target, AIR_CRACK.color(tint(245, PALE)).scale(1.15f * size).lifetime(16).fade(0, 9).key(0, pose().scale(0.3f).forward(target.getBbWidth() * 0.6f)).key(2, pose().scale(1), Ease.OUT_BACK), head);
        ParticleShapes.burst(sl, CLEAR, target.getEyePosition(), 6, 0.08, 0.22);
        inCorners(target, AIR_CRACK.color(tint(190, PALE)).scale(0.42f), 0.82f, 0.36f, 16);
        if (deadly) {
            soul(sl, target.position(), target.getYRot(), 40);
            facing(sl, AIR_CRACK.color(tint(250, INK)).scale(2.4f * size).delay(2).lifetime(26).fade(1, 16).key(0, pose().scale(0.4f).roll(20)).key(4, pose().scale(1), Ease.OUT_BACK), target.position().add(head));
            spreading(sl, ROUND_TORN.color(tint(220, EDGE)).width(0.7f).lifetime(14), target.position(), 0.3, 2.4);
            ParticleShapes.burst(sl, INK_FEATHER, chest(target), 8, 0.05, 0.16);
            ParticleShapes.burst(sl, tinted(GHOST, 200, SOUL), chest(target), 5, 0.03, 0.1);
        }
        play(sl, target.getEyePosition(), "shriek_hits", deadly ? 1.2f : 0.7f, deadly ? 0.8f : 1.1f);
    }

    /** Glass, a ward or a wall cracks there. */
    static void shriekCracks(ServerLevel sl, Vec3 at) {
        facing(sl, AIR_CRACK.color(tint(250, 0xFFFFFF)).scale(1.7f).lifetime(20).fade(0, 12).key(0, pose().scale(0.25f).roll(sl.getRandom().nextInt(180))).key(3, pose().scale(1), Ease.OUT_BACK), at);
        ParticleShapes.burst(sl, CLEAR.size(0.14f), at, 9, 0.08, 0.26);
        ParticleShapes.burst(sl, tinted(GLINT, 255, 0xFFFFFF), at, 2, 0.02, 0.08);
        play(sl, at, "shriek_cracks", 0.8f, 1);
    }

    /** Weakening Curse is laid on one, 1 to 3 times by now: black feathers fly round them and settle on their back, one more angle each time. */
    static void curseLaid(LivingEntity caster, LivingEntity target, ServerLevel sl, int stacks) {
        Vec3 from = hand(caster), back = target.position().add(0, backHigh(target), 0), way = back.subtract(from);
        float far = (float) Math.max(0.6, way.length());
        for (int i = 0; i < 3; i++) {
            float side = (i - 1) * Math.min(1.6f, 0.4f + far * 0.12f);
            ParticleShapes.modelAlong(sl, INK_QUILL.scale(0.42f).delay(i).lifetime(9).fade(1, 1).key(0, pose().scale(0.4f)).key(4, pose().up(far * 0.55f).right(side).forward(-Math.abs(side) * 0.5f).scale(1).spin(140), Ease.OUT).key(9, pose().up(far).right(0).forward(0).spin(320), Ease.IN), from, way);
        }
        streak(sl, from, way, EDGE, 0.16f, 9, 0.5);
        float size = curseSize(target);
        Later.run(sl, 9, () -> {
            worn(sl, target, CURSES[Mth.clamp(stacks, 1, 3) - 1].scale(size).lifetime(13).fade(0, 4).key(0, behind(target, 0.9f).scale(2.4f).alpha(0)).key(8, behind(target, 0.1f).scale(1).alpha(1), Ease.IN).key(10, pose().scale(1.12f), Ease.OUT).key(13, pose().scale(1)), backHigh(target));
            spreading(sl, ROUND_WORD.color(tint(230, stacks >= 3 ? EDGE : INK)).width(0.5f).lifetime(14), target.position(), 1.5 * size + 0.4 * stacks, 0.3);
            ParticleShapes.burst(sl, INK_FEATHER, back, 2 + 2 * stacks, 0.04, 0.12);
            ParticleShapes.burst(sl, WISP, back, 3, 0.02, 0.07);
        });
        inView(target, INK_QUILL.scale(0.13f).delay(8).lifetime(30).fade(3, 10).key(0, pose().forward(0.9f).right(0.75f).up(0.6f).roll(30)).key(15, pose().right(0.62f).up(-0.05f).roll(-30), Ease.IN_OUT).key(30, pose().right(0.78f).up(-0.6f).roll(35), Ease.IN_OUT));
        play(sl, back, "curse_laid", 0.8f, 1.1f - 0.12f * stacks);
    }

    private static float curseSize(LivingEntity target) {
        return Mth.clamp(target.getBbWidth() * 1.15f, 0.5f, 2.4f);
    }

    /** What the cursed carries: sent every second, more of it the more stacks. Small. */
    static void cursed(LivingEntity target, ServerLevel sl, int stacks) {
        ModelFx mark = CURSES[Mth.clamp(stacks, 1, 3) - 1].scale(curseSize(target));
        stays(sl, target, CURSE_TAG, 24, 24, backHigh(target), (kept, from, life) -> mark.key(0, behind(target, 0.1f)).key(10, pose().scale(1.06f).roll(2.5f), Ease.IN_OUT).key(20, pose().scale(1).roll(0), Ease.IN_OUT));
        Vec3 back = target.position().add(0, backHigh(target), 0).add(Spells.flatLook(target).scale(squat(target) ? 0 : -target.getBbWidth() * 0.5));
        if (sl.getRandom().nextInt(4) < stacks) ParticleShapes.spawn(sl, INK_FEATHER, back, new Vec3(0, 0.02, 0));
        if (stacks >= 3) ParticleShapes.spawn(sl, WISP, back, new Vec3(0, 0.03, 0));
    }

    // =========================
    // Wings
    // =========================
    /** One beat of the wings, and how long they need to open or to settle. */
    private static final int BEAT = 20, OPENS = 12, WINGS_LAST = 40;
    private static final float HALF = 1, HIGH = 3;

    /** Two chestnut wings unfold and throw a gust outward. */
    static void wingsOpen(LivingEntity caster, ServerLevel sl) {
        takeOff(sl, caster, WINGS_TAG);
        float size = signSize(caster);
        Vec3 back = caster.position().add(0, caster.getBbHeight() * 0.75, 0), right = Spells.rightOf(caster), ahead = Spells.flatLook(caster);
        Later.run(sl, 7, () -> {
            if (caster.level() != sl) return;
            spreading(sl, ROUND_LIGHT.color(tint(220, EGGSHELL)).width(0.8f).lifetime(14), caster.position(), 0.6, 5.5 * size);
            dust(sl, caster.position(), 1.7f * size, DUST);
            for (int side = -1; side <= 1; side += 2) for (int i = 0; i < 3; i++) {
                Vec3 start = back.add(right.scale(side * 0.9 * size)).add(0, 0.5 * i - 0.4, 0);
                ParticleShapes.slashBetween(sl, WIND.color(tint(190, EGGSHELL)).width(0.7f).delay(i).lifetime(10).sweep(4), start, start.add(right.scale(side * 3.4 * size)).add(ahead.scale(1.2 - i)).add(0, -0.7, 0));
            }
            plumes(caster, sl, 12);
        });
        for (int side = -1; side <= 1; side += 2)
            inView(caster, (side < 0 ? WING_TIP : WING_TIP.mirrored()).scale(0.34f).delay(4).lifetime(18).fade(3, 6).key(0, pose().forward(0.95f).right(0.5f * side).up(-1.35f).roll(16 * side)).key(8, pose().right(1.0f * side).up(-0.7f).roll(38 * side), Ease.OUT).key(18, pose().right(1.35f * side).up(-1.1f).roll(74 * side), Ease.IN));
        play(sl, back, "wings_open", 1.2f, 1);
    }

    /** The wings on their back, sent every 2 seconds while they are open; "beating" in the air, else half folded. */
    static void wings(LivingEntity caster, ServerLevel sl, boolean beating) {
        ModelFx pair = fitted(WINGS, caster, 1);
        stays(sl, caster, WINGS_TAG, WINGS_LAST + 4, WINGS_LAST + 4, 0, (kept, from, life) -> {
            ModelFx look = pair.during(0, 0, pose().frame(from == 0 ? 0 : kept.mode));
            int at = 0;
            if (from == 0) {
                look = look.during(0, OPENS - 4, pose().frame(2), Ease.IN).during(OPENS - 4, OPENS, pose().frame(HIGH), Ease.OUT);
                at = OPENS;
            } else if (beating != kept.mode > 2) {
                look = look.during(0, 8, pose().frame(beating ? HIGH : HALF), Ease.IN_OUT);
                at = 8;
            }
            if (beating) look = beats(look, at, life);
            else {
                if (from == 0) look = look.during(at, at + 10, pose().frame(HALF), Ease.IN_OUT);
                look = look.during(at + 10, at + 20, pose().frame(HALF + 0.22f), Ease.IN_OUT).during(at + 20, WINGS_LAST, pose().frame(HALF), Ease.IN_OUT);
            }
            kept.mode = beating ? HIGH : HALF;
            return look;
        });
        if (!beating) return;
        for (int beat = 0; beat < 2; beat++) {
            int at = beat * BEAT + 5;
            for (int side = -1; side <= 1; side += 2)
                inView(caster, (side < 0 ? WING_TIP : WING_TIP.mirrored()).scale(0.26f).delay(at).lifetime(11).fade(3, 4).key(0, pose().forward(0.95f).right(1.32f * side).up(-0.15f).roll(62 * side)).key(11, pose().right(1.2f * side).up(-0.95f).roll(100 * side), Ease.IN_OUT));
        }
        Later.times(sl, 6, BEAT, 2, i -> {
            if (!caster.isAlive() || caster.level() != sl || !KEPT.containsKey(caster.getUUID() + WINGS_TAG)) return;
            if (sl.getRandom().nextBoolean()) ParticleShapes.spawn(sl, FEATHER, chest(caster).add(Spells.rightOf(caster).scale(sl.getRandom().nextBoolean() ? 1.4 : -1.4)), new Vec3(0, -0.04, 0));
            play(sl, chest(caster), "wings_beat", 0.35f, 1);
        });
    }

    /** Down fast, up slowly, from 'at' on: every beat begins with the wings high. */
    private static ModelFx beats(ModelFx wings, int at, int life) {
        int first = at % BEAT == 0 ? at : at / BEAT * BEAT + BEAT;
        ModelFx look = wings;
        if (first > at) look = look.during(at, first - 4, pose().frame(HIGH + 0.25f), Ease.IN_OUT).during(first - 4, first, pose().frame(HIGH), Ease.IN_OUT);
        for (int beat = first; beat < life; beat += BEAT)
            look = look.during(beat, beat, pose().frame(HIGH)).during(beat, Math.min(life, beat + 8), pose().frame(5), Ease.IN_OUT).during(beat + 8, beat + 14, pose().frame(6)).during(beat + 14, beat + BEAT, pose().frame(7), Ease.OUT);
        return look;
    }

    /** They fold away. */
    static void wingsFold(LivingEntity caster, ServerLevel sl) {
        Kept kept = KEPT.get(caster.getUUID() + WINGS_TAG);
        float was = kept == null ? HALF : kept.mode;
        takeOff(sl, caster, WINGS_TAG);
        worn(sl, caster, fitted(WINGS, caster, 1).lifetime(18).fade(0, 5).key(0, pose().frame(was)).key(9, pose().frame(0), Ease.IN_OUT).key(18, pose().scale(0.5f).up(0.5f), Ease.IN), 0);
        plumes(caster, sl, 7);
        play(sl, chest(caster), "wings_fold", 0.8f, 1);
    }

    /** Some small feathers come loose at their back: behind them, so that none hangs before their eyes. */
    private static void plumes(LivingEntity caster, ServerLevel sl, int count) {
        Vec3 back = Spells.flatLook(caster).scale(-1);
        ParticleShapes.cone(sl, FEATHER, chest(caster).add(back.scale(0.5)), back.add(0, 0.35, 0), 130, count, 0.06, 0.24);
    }

    /** One of seven feathers (number 0 to 6) flies from a wing to the target and arrives after "flight" ticks. */
    static void feathers(LivingEntity caster, LivingEntity target, ServerLevel sl, int number, int flight) {
        int side = number % 2 == 0 ? 1 : -1;
        float size = signSize(caster), bow = side * (0.35f + 0.12f * (number % 3));
        Vec3 from = caster.getEyePosition().add(Spells.rightOf(caster).scale(side * (0.75 + 0.16 * (number / 2)) * size)).add(Spells.flatLook(caster).scale(-0.1)).add(0, (0.05 + 0.22 * (number % 3)) * size, 0), way = belly(target).subtract(from);
        float far = (float) Math.max(0.5, way.length());
        ParticleShapes.modelAlong(sl, QUILL.scale(1.05f).lifetime(flight + 1).fade(0, 1).key(0, pose().up(-0.35f).scale(0.4f)).key(Math.max(1, flight / 2), pose().up(far * 0.5f).right(bow).scale(1).spin(150 * side)).key(Math.max(2, flight), pose().up(far - 0.4f).right(0).spin(300 * side)), from, way);
        streak(sl, from, way, CHESTNUT, 0.3f, flight + 4, -bow * 0.7);
        ParticleShapes.spawn(sl, tinted(GLINT, 230, EGGSHELL), from, way.scale(0.02));
        if (number % 2 == 0) ParticleShapes.spawn(sl, FEATHER, from, new Vec3(0, 0.03, 0));
        play(sl, from, "feathers", 0.6f, 0.94f + 0.03f * number);
    }

    /** It hits: it stays in them for a moment, trembling. */
    static void featherHits(LivingEntity target, ServerLevel sl) {
        double turn = sl.getRandom().nextDouble();
        Vec3 out = out(turn), at = new Vec3(0, target.getBbHeight() * (0.4 + 0.35 * sl.getRandom().nextDouble()), 0).add(out.scale(target.getBbWidth() * 0.75 + 0.25));
        ParticleShapes.modelOn(sl, QUILL.unseenByWearer().scale(0.85f).lifetime(30).fade(0, 7).key(0, pose().pitch(108).forward(0)).key(2, pose().pitch(96)).key(4, pose().pitch(114)).key(7, pose().pitch(102)).key(11, pose().pitch(109), Ease.OUT).key(24, pose().pitch(108)).key(30, pose().pitch(135).up(-0.3f), Ease.IN), target, at, Spells.yawOf(out.scale(-1)), 0, 0);
        Vec3 there = target.position().add(at);
        ParticleShapes.cone(sl, FEATHER, there, out, 110, 3, 0.06, 0.16);
        ParticleShapes.spawn(sl, tinted(GLINT, 255, EGGSHELL), there);
        play(sl, there, "feather_hits", 0.6f, 1);
    }

    // =========================
    // What is called
    // =========================

    /** Something is called: devil, evil_spirit, wraith, star_spawn, demons. A different door for each: a pit of fire, a whirl of smoke, a shroud that gets up, a tear in the sky, an iron gate. */
    static void summoned(LivingEntity caster, ServerLevel sl, Vec3 at, String kind) {
        Vec3 ground = floor(sl, at);
        float yaw = caster.getYRot();
        switch (kind) {
            case "devil" -> {
                ParticleShapes.model(sl, DOOR_DEVIL.scale(1.15f).lifetime(46).fade(0, 6).key(0, pose().frame(0).up(-0.1f)).key(4, pose().frame(0.25f)).key(6, pose().frame(0.15f)).key(12, pose().frame(2), Ease.OUT_BACK).key(32, pose().frame(1.9f)).key(46, pose().frame(0).up(-0.25f), Ease.IN), ground, yaw, 0, 0);
                shine(sl, ground.add(0, 0.7, 0), EMBERS, 3.4f, 34, 6);
                spreading(sl, ROUND_SMOKE.color(tint(220, 0x2A1812)).width(0.8f).delay(6).lifetime(14), ground, 0.8, 3.4);
                Later.times(sl, 6, 3, 9, i -> {
                    ParticleShapes.burst(sl, EMBER, ground.add(about(sl.getRandom(), 0.8)).add(0, 0.2, 0), 4, 0.06, 0.2);
                    ParticleShapes.spawn(sl, FIRE.size(0.32f), ground.add(about(sl.getRandom(), 0.8)), new Vec3(0, 0.09, 0));
                });
            }
            case "evil_spirit" -> {
                ParticleShapes.model(sl, DOOR_SMOKE.lifetime(42).fade(5, 10).key(0, pose().scale(0.2f)).key(14, pose().scale(1.15f), Ease.OUT).key(28, pose().scale(1.05f)).key(42, pose().scale(0.3f).up(0.7f), Ease.IN).during(0, 42, pose().spin(-640), Ease.OUT), ground, yaw, 0, 0);
                spreading(sl, ROUND_SMOKE.color(tint(220, VIOLET)).width(0.8f).lifetime(18), ground, 3.2, 0.4);
                Later.times(sl, 0, 3, 10, i -> {
                    Vec3 start = ground.add(out(i * 0.29).scale(2.4)).add(0, 0.4 + 0.15 * i, 0);
                    ParticleShapes.spawn(sl, RAG.color(tint(210, VIOLET)).endColor(tint(0, 0x1E1826)), start, ground.add(0, 1.2, 0).subtract(start).scale(0.07));
                });
            }
            case "wraith" -> {
                ParticleShapes.model(sl, DOOR_SHROUD.lifetime(44).fade(6, 12).key(0, pose().frame(0)).key(9, pose().frame(0.15f)).key(15, pose().frame(1), Ease.OUT).key(19, pose().frame(0.8f)).key(30, pose().frame(3), Ease.IN_OUT).key(44, pose().up(0.5f)), ground, yaw, 0, 0);
                spreading(sl, ROUND_SMOKE.color(tint(170, TEAL)).width(1).lifetime(24), ground, 0.4, 3);
                Later.times(sl, 2, 4, 9, i -> ParticleShapes.spawn(sl, tinted(PUFF, 120, TEAL), ground.add(about(sl.getRandom(), 1.4)).add(0, 0.15, 0), new Vec3(0, 0.02, 0)));
            }
            case "star_spawn" -> starDoor(sl, ground, yaw);
            default -> {
                ParticleShapes.model(sl, DOOR_GATE.lifetime(48).fade(2, 5).key(0, pose().frame(0).up(-3.4f)).key(9, pose().up(0), Ease.OUT_BACK).key(12, pose().frame(0)).key(20, pose().frame(2), Ease.OUT).key(34, pose().frame(1.9f)).key(40, pose().frame(0), Ease.IN).key(48, pose().up(-3.4f), Ease.IN), ground.subtract(Spells.flatLook(caster).scale(0.7)), yaw, 0, 0);
                dust(sl, ground, 1.6f, 0x3A3430);
                Later.times(sl, 8, 3, 9, i -> {
                    ParticleShapes.spawn(sl, LICK.size(0.4f), ground.add(about(sl.getRandom(), 1.3)), new Vec3(0, 0.08, 0));
                    ParticleShapes.spawn(sl, tinted(PUFF, 170, INK), ground.add(about(sl.getRandom(), 1)).add(0, 0.3, 0), Spells.flatLook(caster).scale(0.08));
                });
            }
        }
        play(sl, ground.add(0, 1, 0), "summoned_" + kind, 1.2f, 1);
    }

    /** The sky is torn open over the spot, stars run out of it, and arms of night come up to meet what falls. */
    private static void starDoor(ServerLevel sl, Vec3 ground, float yaw) {
        Vec3 sky = ground.add(0, 5.6, 0);
        ParticleShapes.model(sl, DOOR_SKY.scale(1.25f).lifetime(46).fade(2, 8).key(0, pose().frame(0).scale(0.4f)).key(10, pose().frame(2).scale(1), Ease.OUT_BACK).key(32, pose().frame(1.85f)).key(46, pose().frame(0).scale(0.8f), Ease.IN), sky, yaw, 0, 0);
        ParticleShapes.model(sl, STAR_RING.color(tint(240, 0xFFFFFF)).scale(1.5f).delay(8).lifetime(30).fade(3, 10).key(0, pose().up(4.6f).scale(1.4f)).key(16, pose().up(0.4f).scale(0.8f), Ease.IN).key(30, pose().scale(1.7f), Ease.OUT).during(0, 30, pose().spin(420)), ground, yaw, 0, 0);
        for (int i = 0; i < 4; i++) {
            Vec3 way = out(i / 4.0 + 0.1);
            ParticleShapes.model(sl, STAR_ARM.scale(0.7f).delay(10 + 2 * i).lifetime(30).fade(0, 4).key(0, pose().frame(0).up(-0.4f)).key(9, pose().frame(2).up(0), Ease.OUT_BACK).key(20, pose().frame(1.8f)).key(30, pose().frame(0).up(-0.5f), Ease.IN), floor(sl, ground.add(way.scale(1.7))), Spells.yawOf(way.scale(-1)) + 90, 0, 0);
        }
        ParticleShapes.slashBetween(sl, RAY.color(tint(200, NIGHT)).width(1.3f).delay(12).lifetime(14).sweep(5), sky, ground);
        Later.times(sl, 5, 2, 12, i -> ParticleShapes.spawn(sl, STAR, sky.add(about(sl.getRandom(), 1.3)), new Vec3(0, -0.16 - 0.1 * sl.getRandom().nextDouble(), 0)));
    }

    /**
     * Its body, over a hidden mob, for that long (sent again before it ends, replaces the last): devil (horns, embers), evil_spirit (rags of smoke with a face),
     * wraith (a torn shroud), star_spawn (a dark thing from the cosmos), demons (one of the black pair that pulls the carriage). Each comes its own way the first time, and its step goes on from piece to piece.
     */
    static void summonBody(LivingEntity one, ServerLevel sl, String kind, int ticks) {
        float size = Mth.clamp(one.getBbHeight() / 1.95f, 0.5f, 3);
        stays(sl, one, BODY_TAG, ticks, STEP, 0, (kept, from, life) -> {
            ModelFx look = body(sl, one, kind, kept, size, life).shownWhileHidden();
            return from == 0 ? comes(look, kind, size) : look;
        });
        Later.repeat(sl, 10, ticks, t -> {
            if (!one.isAlive() || one.level() != sl) return false;
            sheds(sl, one, kind);
            return true;
        });
    }

    private static ModelFx body(ServerLevel sl, LivingEntity one, String kind, Kept kept, float size, int life) {
        return switch (kind) {
            case "devil" -> walking(sl, DEVIL.scale(size), kept, one, 2.7f * size, life);
            case "evil_spirit" -> floating(drifting(SPIRIT.scale(size), kept, 40, life, STEP), kept);
            case "wraith" -> floating(drifting(WRAITH.scale(size), kept, 46, life, STEP), kept);
            case "star_spawn" -> {
                double pace = pace(sl, kept, one);
                yield drifting(SPAWN.scale(size), kept, pace > 0.03 ? 22 : 44, life, STEP);
            }
            default -> walking(sl, DEMON.scale(0.92f * size), kept, one, 3.2f * size, life);
        };
    }

    /** Up and down in the air, each piece ends where the next begins. */
    private static ModelFx floating(ModelFx model, Kept kept) {
        boolean up = kept.mode == 0;
        kept.mode = up ? 1 : 0;
        return model.key(0, pose().up(up ? 0.05f : 0.24f)).key(STEP, pose().up(up ? 0.24f : 0.05f), Ease.IN_OUT);
    }

    /** The first moments of a body: how it gets out of its door. */
    private static ModelFx comes(ModelFx body, String kind, float size) {
        return switch (kind) {
            case "devil" -> body.during(0, 0, pose().up(-2.6f * size)).during(3, 15, pose().up(0), Ease.OUT_BACK);
            case "evil_spirit" -> body.during(0, 0, pose().scale(0.15f).alpha(0)).during(4, 18, pose().scale(1).alpha(1), Ease.OUT).during(0, 18, pose().spin(-360), Ease.OUT);
            case "wraith" -> body.during(0, 0, pose().scale(0.6f).alpha(0)).during(6, 20, pose().scale(1).alpha(1), Ease.IN_OUT);
            case "star_spawn" -> body.during(0, 0, pose().up(5.2f).scale(0.4f)).during(4, 15, pose().up(0).scale(1), Ease.IN);
            default -> body.during(0, 0, pose().forward(-2.4f).alpha(0)).during(6, 9, pose().alpha(1)).during(6, 18, pose().forward(0), Ease.OUT);
        };
    }

    /** What falls off it while it is there: one little thing twice a second. */
    private static void sheds(ServerLevel sl, LivingEntity one, String kind) {
        Vec3 at = one.position().add(SpellFx.jitter(one.getBbWidth() * 0.4)).add(0, one.getBbHeight() * (0.4 + 0.7 * sl.getRandom().nextDouble()), 0);
        switch (kind) {
            case "devil" -> ParticleShapes.spawn(sl, EMBER, at, new Vec3(0, 0.05, 0));
            case "evil_spirit" -> ParticleShapes.spawn(sl, RAG.color(tint(150, VIOLET)).endColor(tint(0, 0x1E1826)), at, new Vec3(0, 0.02, 0));
            case "wraith" -> ParticleShapes.spawn(sl, tinted(PUFF, 80, TEAL), one.position().add(0, 0.15, 0), Vec3.ZERO);
            case "star_spawn" -> ParticleShapes.spawn(sl, STAR, at, new Vec3(0, 0.02, 0));
            default -> ParticleShapes.spawn(sl, LICK.size(0.2f), at.add(Spells.flatLook(one).scale(0.6)), Spells.flatLook(one).scale(-0.06));
        }
    }

    /** It strikes. The devil with claws of fire, the wraith drinks, the star spawn's cold stars close in, the demons kick. */
    static void summonStrikes(LivingEntity one, LivingEntity target, ServerLevel sl, String kind) {
        Vec3 way = flat(target.position().subtract(one.position()), Spells.flatLook(one)), at = chest(target), from = chest(one).add(way.scale(0.4));
        switch (kind) {
            case "devil" -> {
                claw(sl, from, way, EMBERS, 3, 1);
                ParticleShapes.cone(sl, EMBER, at, way, 100, 8, 0.08, 0.26);
                ParticleShapes.spawn(sl, FIRE.size(0.36f), at, way.scale(0.05));
            }
            case "evil_spirit" -> {
                Later.times(sl, 0, 2, 4, i -> ParticleShapes.spawn(sl, RAG.color(tint(220, VIOLET)).endColor(tint(0, 0x1E1826)), from, target.getEyePosition().subtract(from).scale(0.16)));
                showOn(sl, target, AIR_CRACK.color(tint(200, VIOLET)).scale(0.8f * signSize(target)).delay(5).lifetime(12).fade(0, 7), new Vec3(0, target.getEyeHeight(), 0));
            }
            case "wraith" -> {
                claw(sl, from, way, TEAL, 2, 1.1f);
                drawn(sl, at, one, 0xBFE0D4, 4, 0.2f, 10);
                ParticleShapes.spawn(sl, tinted(GHOST, 180, TEAL), at, way.scale(-0.08));
            }
            case "star_spawn" -> {
                ParticleShapes.modelOn(sl, STAR_RING.unseenByWearer().color(tint(250, 0xC8C4FF)).scale(1.1f * signSize(target)).lifetime(12).fade(1, 3).key(0, pose().scale(1.7f)).key(8, pose().scale(0.45f).spin(200), Ease.IN).key(12, pose().scale(1.2f).spin(260), Ease.OUT), target, new Vec3(0, target.getBbHeight() * 0.5, 0), 0, 0, 0);
                Later.run(sl, 8, () -> ParticleShapes.burst(sl, STAR, chest(target), 8, 0.06, 0.2));
            }
            default -> {
                claw(sl, from, way, EDGE, 2, 1.25f);
                facing(sl, BLOW.color(tint(235, INK)).scale(1.4f).lifetime(8).fade(0, 4).key(0, pose().scale(0.4f)).key(4, pose().scale(1), Ease.OUT), at);
                ParticleShapes.cone(sl, LICK, at, way, 90, 5, 0.05, 0.16);
            }
        }
        play(sl, at, "summon_strikes_" + kind, 0.8f, 1);
    }

    /** So many tears side by side in the air, and the same again from the other side. */
    private static void claw(ServerLevel sl, Vec3 from, Vec3 way, int rgb, int fingers, float size) {
        for (int hand = 0; hand < 2; hand++) for (int i = 0; i < fingers; i++)
            ParticleShapes.slash(sl, CLAWED.color(tint(245, rgb)).radius((1.15f + 0.16f * i) * size).delay(3 * hand + (i + 1) / 2), from.add(0, 0.18 * (i - 1), 0), Spells.yawOf(way), 4, hand == 0 ? 36 + 7 * i : -146 - 7 * i);
    }

    /** The evil spirit has slipped into one: smoke stands out of their back, a mask lies over their face, hands of smoke hold their shoulders. */
    static void possessed(LivingEntity target, ServerLevel sl, int ticks) {
        stays(sl, target, POSSESSED_TAG, ticks, 40, squat(target) ? -0.35 * target.getBbHeight() : 0, (kept, from, life) -> {
            ModelFx look = drifting(fitted(POSSESSION, target, 1.04f), kept, 40, life, 40);
            return from == 0 ? look.during(0, 0, pose().scale(2.1f).alpha(0)).during(0, 9, pose().scale(1).alpha(1), Ease.IN) : look;
        });
        Vec3 at = chest(target);
        for (int i = 0; i < 8; i++) {
            Vec3 start = at.add(out(i / 8.0).scale(1.7)).add(0, 0.6, 0);
            ParticleShapes.spawn(sl, RAG.color(tint(220, VIOLET)).endColor(tint(0, 0x1E1826)), start, at.subtract(start).scale(0.12));
        }
        inCorners(target, HALO.color(tint(190, 0x2A2036)).scale(0.55f), 1.0f, 0.25f, Math.min(ticks, 200));
        inCorners(target, HALO.color(tint(170, VIOLET)).scale(0.5f), 0.95f, -0.62f, Math.min(ticks, 200));
        play(sl, at, "possessed", 1, 1);
    }

    /** The star spawn lifts one up and lets it fall: arms of night bend over it, a ring of small stars carries it. */
    static void starLifts(LivingEntity target, ServerLevel sl, int ticks) {
        Vec3 ground = floor(sl, target.position());
        float size = Mth.clamp(Math.max(target.getBbHeight() / 1.9f, target.getBbWidth()), 0.7f, 3);
        for (int i = 0; i < 4; i++) {
            Vec3 way = out(i / 4.0 + 0.05);
            ParticleShapes.model(sl, STAR_ARM.scale(1.15f * size).delay(i).lifetime(ticks + 6).fade(0, 4).key(0, pose().frame(0).up(-0.5f)).key(8, pose().frame(2).up(0), Ease.OUT_BACK).key(ticks - 2, pose().frame(1.8f).up(0.5f), Ease.IN_OUT).key(ticks + 6, pose().frame(0).up(-0.6f), Ease.IN), ground.add(way.scale(0.95 * size)), Spells.yawOf(way.scale(-1)) + 90, 0, 0);
        }
        ParticleShapes.modelOn(sl, STAR_RING.unseenByWearer().color(tint(250, 0xC8C4FF)).scale(size).lifetime(ticks).fade(3, 5).key(0, pose().scale(1.6f)).key(8, pose().scale(1), Ease.OUT).during(0, ticks, pose().spin(520)), target, new Vec3(0, target.getBbHeight() * 0.45, 0), 0, 0, 0);
        Later.times(sl, 2, 3, ticks / 3, i -> ParticleShapes.spawn(sl, STAR, ground.add(about(sl.getRandom(), size)), new Vec3(0, 0.14, 0)));
        Later.run(sl, ticks, () -> ParticleShapes.burst(sl, STAR, belly(target), 8, 0.05, 0.16));
        Later.run(sl, ticks + 9, () -> dust(sl, ground, 1.3f * size, NIGHT));
        play(sl, ground.add(0, 1, 0), "star_lifts", 1, 1);
    }

    /** It goes back where it came from. */
    static void summonLeaves(ServerLevel sl, Vec3 at, String kind) {
        Vec3 ground = floor(sl, at);
        float yaw = sl.getRandom().nextFloat() * 360;
        switch (kind) {
            case "devil" -> {
                ParticleShapes.model(sl, DOOR_DEVIL.scale(0.8f).lifetime(24).fade(0, 5).key(0, pose().frame(0)).key(6, pose().frame(1.7f), Ease.OUT_BACK).key(14, pose().frame(1.6f)).key(24, pose().frame(0).up(-0.2f), Ease.IN), ground, yaw, 0, 0);
                ParticleShapes.burst(sl, EMBER, ground.add(0, 0.8, 0), 14, 0.05, 0.2);
                ParticleShapes.burst(sl, tinted(PUFF, 190, 0x2A1812), ground.add(0, 0.8, 0), 5, 0.02, 0.07);
            }
            case "evil_spirit" -> {
                ParticleShapes.model(sl, DOOR_SMOKE.lifetime(22).fade(1, 8).key(0, pose().scale(0.8f)).key(22, pose().scale(0.12f).up(1.2f), Ease.IN).during(0, 22, pose().spin(500), Ease.IN), ground, yaw, 0, 0);
                ParticleShapes.burst(sl, RAG.color(tint(200, VIOLET)).endColor(tint(0, 0x1E1826)), ground.add(0, 1.1, 0), 7, 0.03, 0.1);
            }
            case "wraith" -> {
                ParticleShapes.model(sl, DOOR_SHROUD.lifetime(30).fade(0, 12).key(0, pose().frame(3)).key(10, pose().frame(1), Ease.IN).key(16, pose().frame(0), Ease.OUT), ground, yaw, 0, 0);
                ParticleShapes.spawn(sl, tinted(GHOST, 200, TEAL).size(0.3f), ground.add(0, 1.2, 0), new Vec3(0, 0.06, 0));
                ParticleShapes.burst(sl, tinted(PUFF, 120, TEAL), ground.add(0, 0.4, 0), 5, 0.03, 0.08);
            }
            case "star_spawn" -> {
                ParticleShapes.model(sl, STAR_RING.scale(1.2f).lifetime(20).fade(0, 8).key(0, pose().up(0.8f).scale(1.2f)).key(20, pose().up(4.4f).scale(0.2f).spin(500), Ease.IN), ground, yaw, 0, 0);
                ParticleShapes.model(sl, DOOR_SKY.scale(0.8f).delay(4).lifetime(22).fade(2, 6).key(0, pose().frame(0)).key(7, pose().frame(1.7f), Ease.OUT_BACK).key(14, pose().frame(1.7f)).key(22, pose().frame(0), Ease.IN), ground.add(0, 5, 0), yaw, 0, 0);
                for (int i = 0; i < 8; i++) ParticleShapes.spawn(sl, STAR, ground.add(about(sl.getRandom(), 0.8)).add(0, 0.8, 0), new Vec3(0, 0.22, 0));
            }
            default -> {
                for (int i = 0; i < 9; i++) ParticleShapes.spawn(sl, LICK.size(0.42f), ground.add(about(sl.getRandom(), 0.9)).add(0, 0.2 + 0.18 * i, 0), new Vec3(0, 0.05, 0));
                dust(sl, ground, 1.4f, INK);
            }
        }
        play(sl, ground.add(0, 1, 0), "summon_leaves_" + kind, 0.9f, 1);
    }

    // =========================
    // The egg
    // =========================
    /** An egg is sent for so long: every 5 seconds, and when it is struck. */
    private static final int EGG_LASTS = 106;

    private static float eggYaw(UUID id) {
        return Math.floorMod(id.hashCode(), 360);
    }

    private static int cracksOf(float cracked) {
        return cracked < 0.12f ? 0 : cracked < 0.45f ? 1 : cracked < 0.75f ? 2 : 3;
    }

    /** An egg is laid for the caster or a friend: roots come up, close round it, and a thread of light ties it to the one whose egg it is. */
    static void eggLaid(LivingEntity caster, ServerLevel sl, LivingEntity whose, Vec3 at) {
        clawRing(sl, at, 1.3, -0.8f, 7, 30, 0);
        spreading(sl, ROUND_LEAVES.color(0xFFFFFFFF).width(0.5f).delay(6).lifetime(20), at, 2.4, 0.9);
        ParticleShapes.burst(sl, SOIL, at.add(0, 0.2, 0), 9, 0.06, 0.18);
        birthLight(sl, at.add(0, 0.9, 0), 2.2f, 34, 8);
        if (whose.level() == sl && whose.distanceToSqr(at) < 48 * 48) {
            Vec3 heart = heart(whose), way = at.add(0, 0.9, 0).subtract(heart);
            Later.times(sl, 4, 5, 3, i -> streak(sl, heart, way, i == 1 ? BLOOD : LIGHT, 0.28f, 16, 0.5 - 0.5 * i));
            lightInView(whose, 26);
        }
        Later.run(sl, 14, () -> petals(sl, at.add(0, 1.2, 0), EGGSHELL, 8, 0.12));
        play(sl, at.add(0, 0.6, 0), "egg_laid", 1, 1);
    }

    /** It lies there, held by roots: sent every 5 seconds and whenever it was struck, under its id. "cracked" 0 to 1. */
    static void egg(ServerLevel sl, Vec3 at, float cracked, UUID id) {
        String tag = EGG_TAG + id;
        Kept kept = kept(sl, tag, EGG_LASTS);
        long now = sl.getGameTime();
        boolean isNew = kept.moved == 0, struck = !isNew && now - kept.moved < 90;
        kept.moved = now;
        ModelFx look = EGG.lifetime(EGG_LASTS + 3);
        if (isNew) look = look.during(0, 0, pose().frame(0).scale(0.8f)).during(2, 16, pose().frame(2).scale(1), Ease.OUT_BACK);
        else look = look.during(0, 0, pose().frame(2));
        look = struck ? look.during(0, 2, pose().roll(7)).during(2, 5, pose().roll(-6)).during(5, 8, pose().roll(4)).during(8, 12, pose().roll(0)) : look;
        look = look.during(24, 48, pose().scale(1.015f), Ease.IN_OUT).during(48, 72, pose().scale(1), Ease.IN_OUT);
        stands(sl, kept, tag, look, at, eggYaw(id));
        int cracks = cracksOf(cracked);
        if (cracks > 0) crackLight(sl, at, id, cracks, EGG_LASTS + 3);
        if (struck) {
            ParticleShapes.burst(sl, SHELL, at.add(0, 0.9, 0), 4 + 2 * cracks, 0.06, 0.18);
            play(sl, at.add(0, 0.8, 0), "egg_struck", 0.8f, 1.1f - 0.1f * cracks);
        }
    }

    private static void crackLight(ServerLevel sl, Vec3 at, UUID id, int cracks, int ticks) {
        String tag = STIRS_TAG + id;
        Kept kept = kept(sl, tag, ticks);
        ModelFx light = EGG_CRACKS[Mth.clamp(cracks, 1, 3) - 1].color(0xFFFFFFFF).lifetime(ticks);
        for (int t = 0; t < ticks - 20; t += 24) light = light.during(t, t + 6, pose().alpha(1), Ease.OUT).during(t + 6, t + 24, pose().alpha(0.55f), Ease.IN_OUT);
        stands(sl, kept, tag, light, at, eggYaw(id));
    }

    /** It is broken or gone. */
    static void eggBreaks(ServerLevel sl, Vec3 at, UUID id) {
        standsNoMore(sl, at, EGG_TAG + id);
        standsNoMore(sl, at, STIRS_TAG + id);
        ParticleShapes.model(sl, EGG_OPEN.color(0xFFC8B8A0).lifetime(34).fade(0, 10).key(0, pose().frame(0)).key(6, pose().frame(3), Ease.OUT).key(34, pose().up(-0.35f), Ease.IN), at, eggYaw(id), 0, 0);
        ParticleShapes.burst(sl, SHELL.size(0.14f), at.add(0, 0.9, 0), 18, 0.08, 0.26);
        ParticleShapes.burst(sl, DEAD_LEAF, at.add(0, 0.7, 0), 6, 0.05, 0.14);
        for (int i = 0; i < 3; i++) ParticleShapes.spawn(sl, tinted(GHOST, 170, LIGHT), at.add(SpellFx.jitter(0.3)).add(0, 0.9, 0), new Vec3(0, 0.05, 0));
        dust(sl, at, 1.2f, DUST);
        play(sl, at.add(0, 0.8, 0), "egg_breaks", 1.1f, 1);
    }

    /** Its owner has died: it moves, light in the crack, for so long. It rocks harder and harder, with a heartbeat that comes faster. */
    static void eggStirs(LivingEntity whose, ServerLevel sl, Vec3 at, int ticks, UUID id) {
        String tag = EGG_TAG + id;
        Kept kept = kept(sl, tag, ticks + 4);
        kept.moved = sl.getGameTime();
        ModelFx look = EGG.lifetime(ticks + 6).during(0, 0, pose().frame(2));
        int beat = 0;
        for (int t = 4; t < ticks - 6; t += Math.max(9, 26 - 3 * beat), beat++) {
            float hard = 2.5f + 1.6f * beat;
            int at_ = t, n = beat;
            look = look.during(t, t + 2, pose().roll(hard).scale(1.04f)).during(t + 2, t + 5, pose().roll(-hard).scale(1)).during(t + 5, t + 8, pose().roll(0));
            Later.run(sl, t, () -> {
                rays(sl, at.add(0, 0.9, 0), LIGHT, 1.6f + 0.3f * n, 16, 0);
                ParticleShapes.burst(sl, tinted(MOTE, 230, LIGHT), at.add(0, 0.9, 0), 2 + n / 2, 0.03, 0.09);
                if (n % 2 == 1) ParticleShapes.burst(sl, SHELL, at.add(0, 1.1, 0), 3, 0.05, 0.14);
                play(sl, at.add(0, 0.8, 0), "egg_stirs", 0.6f + 0.06f * n, 0.8f + 0.04f * n);
            });
        }
        stands(sl, kept, tag, look, at, eggYaw(id));
        Later.times(sl, 0, Math.max(1, ticks / 3), 3, i -> crackLight(sl, at, id, i + 1, ticks / 3 + 5));
    }

    /** And they step out of it. */
    static void hatches(LivingEntity whose, ServerLevel sl, Vec3 at, UUID id) {
        standsNoMore(sl, at, EGG_TAG + id);
        standsNoMore(sl, at, STIRS_TAG + id);
        ParticleShapes.model(sl, EGG_OPEN.scale(1.1f).lifetime(70).fade(0, 8).key(0, pose().frame(0).scale(1.05f)).key(3, pose().frame(0.4f).scale(1.12f), Ease.OUT).key(14, pose().frame(3).scale(1), Ease.OUT_BACK).key(52, pose().frame(2.9f)).key(70, pose().up(-0.7f).frame(2.4f), Ease.IN), at, eggYaw(id), 0, 0);
        birthLight(sl, at.add(0, 1.1, 0), 4.2f, 44, 2);
        shine(sl, at.add(0, 1, 0), LIGHT, 4.5f, 40, 2);
        spreading(sl, ROUND_LIGHT.color(tint(235, LIGHT)).width(0.8f).delay(3).lifetime(18), at, 0.5, 5);
        spreading(sl, ROUND_LEAVES.color(0xFFFFFFFF).width(0.6f).delay(5).lifetime(24), at, 0.5, 3.4);
        ParticleShapes.burst(sl, SHELL.size(0.15f), at.add(0, 1, 0), 16, 0.1, 0.3);
        ParticleShapes.burst(sl, FEATHER, at.add(0, 1.2, 0), 10, 0.06, 0.2);
        petals(sl, at.add(0, 1.4, 0), EGGSHELL, 10, 0.16);
        Later.times(sl, 6, 4, 7, i -> ParticleShapes.spawn(sl, tinted(MOTE, 230, LIGHT), at.add(about(sl.getRandom(), 1)).add(0, 0.3, 0), new Vec3(0, 0.06, 0)));
        worn(sl, whose, fitted(RIBBON.color(tint(220, LIGHT)), whose, 1.1f).lifetime(34).fade(4, 10).key(0, pose().up(-0.7f)).key(34, pose().up(0.5f).spin(320), Ease.OUT), 0);
        lightInView(whose, 36);
        play(sl, at.add(0, 1, 0), "hatches", 1.3f, 1);
    }

    // =========================
    // Key 6: Paramita
    // =========================
    /** The land unfolds in three rings of sheets: where each begins and how long its sheets are, for a land of 32 blocks. */
    private static final double[][] SHEETS = {{1.5, 6}, {7.5, 9}, {16.5, 15.5}};
    private static final double SHEETS_FOR = 32;
    /** A piece of its edge is so wide (blocks), and is sent again every so many ticks: a fifth of them each second. */
    private static final double EDGE_WIDE = 8.4;
    private static final int EDGE_LASTS = 100, SHARE = 5;
    /** So many things hang in its air at the same places all the time (eggs, lamps, nests, lilies), so many ravens are in the sky. */
    private static final int HANGING = 10, RAVENS = 3;

    private static final Map<String, Integer> LANDS = Map.of("wilderness", ASHEN, "orchard", 0x9DBB5A, "underworld", 0x5AA0B4, "black_lake", 0x3E5A66, "eyrie", 0xBFD8F0);

    private static int landColour(String kind) {
        return LANDS.getOrDefault(kind, ASHEN);
    }

    private static String place(Vec3 at) {
        return EDGE_TAG + (int) Math.floor(at.x) + "_" + (int) Math.floor(at.y) + "_" + (int) Math.floor(at.z) + "_";
    }

    /** Their wilderness unfolds from the caster outward: wilderness, orchard, underworld, black_lake, eyrie. A packet leaves their hand, falls open, and sheet after sheet of land turns over until it is there. */
    static void unfolds(LivingEntity caster, ServerLevel sl, Vec3 at, double radius, String kind) {
        Vec3 ground = floor(sl, at), from = hand(caster), way = ground.add(Spells.flatLook(caster).scale(1.2)).subtract(from);
        ParticleShapes.modelFacing(sl, FOLDED.scale(0.8f).lifetime(15).fade(1, 2).key(0, pose().scale(0.4f)).key(6, pose().up(0.75f).forward((float) way.horizontalDistance() * 0.5f).scale(1).pitch(-200), Ease.OUT).key(14, pose().up((float) way.y).forward((float) way.horizontalDistance()).pitch(-540).scale(1.5f), Ease.IN), from, flat(way, Spells.flatLook(caster)));
        Later.run(sl, 13, () -> {
            sheets(sl, ground, radius, kind, false);
            rays(sl, ground.add(0, 1, 0), landColour(kind), 4, 22, 0);
            play(sl, ground.add(0, 1, 0), "unfolds", 2, 1);
        });
        for (int i = 0; i < 3; i++) spreading(sl, (i == 0 ? ROUND_LIGHT : ROUND_SMOKE).color(tint(200 - 30 * i, landColour(kind))).width(1.6f).delay(14 + 7 * i).lifetime(26), ground, 2, radius * 0.95);
        Later.run(sl, 24, () -> { for (int i = 0; i < edges(radius); i++) edge(sl, at, radius, kind, i, i % 6); });
        play(sl, from, "unfolds_hand", 0.8f, 1);
    }

    /** The sheets themselves, unfolding outward or (back) turning over inward again, the last first. */
    private static void sheets(ServerLevel sl, Vec3 at, double radius, String kind, boolean back) {
        double grown = radius / SHEETS_FOR;
        for (int ring = 0; ring < SHEETS.length; ring++) {
            double begins = SHEETS[ring][0] * grown, length = SHEETS[ring][1] * grown;
            int count = (int) Math.round(Math.TAU * (begins + length) / length), delay = back ? 7 * (SHEETS.length - 1 - ring) : 8 * ring;
            float wide = (float) (2 * (begins + length) * Math.tan(Math.PI / count));
            for (int i = 0; i < count; i++) {
                Vec3 way = out((i + 0.5 * (ring % 2)) / count);
                ModelFx sheet = big("fold_" + kind + (i % 2 == 0 ? "_a" : "_b")).scale(wide, (float) length * 0.5f, (float) length).delay(delay + i % 3);
                sheet = back ? sheet.lifetime(13).fade(2, 2).key(0, pose().pitch(0)).key(12, pose().pitch(-176), Ease.IN)
                        : sheet.lifetime(44).fade(0, 14).key(0, pose().pitch(-178)).key(11, pose().pitch(0), Ease.IN_OUT);
                turnOver(sl, sheet, back, at.add(way.scale(begins)).add(0, 0.08 + 0.03 * (i % 2) + 0.02 * ring, 0), Spells.yawOf(way), at, begins + length);
            }
        }
    }

    /** One sheet turns over. Who stands inside its ring sees through it while it is upright before them. */
    private static void turnOver(ServerLevel sl, ModelFx sheet, boolean back, Vec3 at, float yaw, Vec3 middle, double inside) {
        ModelFx thin = sheet.seeThrough().during(0, 3, pose().alpha(0.3f));
        if (!back) thin = thin.during(8, 12, pose().alpha(1));
        for (ServerPlayer viewer : sl.players()) {
            double far = viewer.distanceToSqr(middle);
            if (far < 128 * 128) ParticleShapes.modelFor(viewer, far < inside * inside ? thin : sheet, at, yaw, 0, 0);
        }
    }

    private static int edges(double radius) {
        return Math.max(8, (int) Math.round(Math.TAU * radius / EDGE_WIDE));
    }

    /** One piece of the edge, its face to the middle: it rises out of the ground the first time. */
    private static void edge(ServerLevel sl, Vec3 at, double radius, String kind, int i, int delay) {
        int count = edges(radius);
        String tag = place(at) + i + "_";
        Kept kept = kept(sl, tag, EDGE_LASTS + 5);
        boolean isNew = kept.moved == 0;
        kept.moved = 1;
        Vec3 way = out((double) i / count);
        float size = (float) (Math.TAU * radius / count * 1.04 / 3);
        ModelFx look = big("edge_" + kind).seeThrough().scale(size).lifetime(EDGE_LASTS + 12);
        if (isNew) look = look.key(0, pose().up(-2.7f * size)).key(4 + delay, pose().up(-2.7f * size)).key(24 + delay, pose().up(-0.1f), Ease.OUT_BACK);
        else look = look.key(0, pose().up(-0.1f));
        stands(sl, kept, tag, look, floor(sl, at.add(way.scale(radius * 0.99))), Spells.yawOf(way.scale(-1)));
    }

    /** An enemy from outside is dragged in: the land folds round them and opens again. */
    static void pulledIn(LivingEntity target, ServerLevel sl) {
        Vec3 ground = target.position();
        float size = 1.3f * signSize(target);
        for (int i = 0; i < 5; i++) {
            Vec3 way = out(i / 5.0);
            ParticleShapes.model(sl, big("fold_wilderness_" + (i % 2 == 0 ? "a" : "b")).scale(size * 1.5f, size * 0.7f, size * 1.7f).delay(i % 2).lifetime(24).fade(0, 8).key(0, pose().pitch(-88)).key(4, pose().pitch(-96), Ease.OUT).key(15, pose().pitch(0), Ease.IN), ground.add(way.scale(0.55 * size)).add(0, 0.07 + 0.02 * i, 0), Spells.yawOf(way), 0, 0);
        }
        spreading(sl, ROUND_SMOKE.color(tint(200, ASHEN)).width(0.8f).lifetime(14), ground, 3.2, 0.5);
        ParticleShapes.burst(sl, ASH, chest(target), 12, 0.05, 0.18);
        for (int i = 0; i < 4; i++) ParticleShapes.slashBetween(sl, WIND.color(tint(190, ASHEN)).width(0.5f).lifetime(10).sweep(5), ground.add(out(i / 4.0 + 0.1).scale(3.5)).add(0, 2.2, 0), chest(target));
        play(sl, chest(target), "pulled_in", 1, 1);
    }

    /** Once a second while it stands: what hangs in its air and its edge. The ground itself is changed by the landscape helper. */
    static void paramita(ServerLevel sl, Vec3 at, double radius, String kind, int ticksLeft) {
        int second = ticksLeft / 20;
        for (int i = Math.floorMod(second, SHARE); i < edges(radius); i += SHARE) edge(sl, at, radius, kind, i, 0);
        if (ticksLeft < 30) return;
        RandomSource random = sl.getRandom();
        for (int i = Math.floorMod(second, SHARE); i < HANGING; i += SHARE) hangs(sl, at, radius, kind, i);
        for (int i = 0; i < 7; i++) {
            Vec3 spot = at.add(about(random, radius * 0.6)).add(0, 1 + 6 * random.nextDouble(), 0), drift = new Vec3(0.03, -0.01, 0.015);
            switch (kind) {
                case "orchard" -> ParticleShapes.spawn(sl, i % 3 == 0 ? FLUFF : i % 3 == 1 ? PETAL.color(tint(255, ROSE)).endColor(tint(0, ROSE)) : LEAF, spot, drift);
                case "underworld" -> ParticleShapes.spawn(sl, i % 3 == 0 ? tinted(GHOST, 150, SOUL) : tinted(MOTE, 200, 0x7AC8D8), spot, new Vec3(0, 0.02, 0));
                case "black_lake" -> ParticleShapes.spawn(sl, i % 2 == 0 ? tinted(PUFF, 60, 0x9AB0B4).size(0.6f).endSize(1.2f) : tinted(DROP, 200, 0x7E98A0), i % 2 == 0 ? spot.with(Direction.Axis.Y, at.y + 0.4) : spot, drift);
                case "eyrie" -> ParticleShapes.spawn(sl, i % 3 == 0 ? GRAY_FEATHER : FLAKE, spot.add(0, 2, 0), drift.scale(2));
                default -> ParticleShapes.spawn(sl, ASH, spot, drift);
            }
        }
        switch (kind) {
            case "wilderness" -> { if (second % SHARE < RAVENS) raven(sl, at, second % SHARE); }
            case "black_lake" -> { if (second % 2 == 0) mist(sl, at, radius, 0x9AB0B4, 0.3); }
            case "underworld" -> { if (second % 2 == 0) mist(sl, at, radius, 0x40606A, 0.2); }
            case "eyrie" -> {
                Vec3 start = at.add(about(random, radius * 0.6)).add(0, 3 + 6 * random.nextDouble(), 0);
                for (int i = 0; i < 2; i++) ParticleShapes.slashBetween(sl, WIND.color(tint(150, 0xFFFFFF)).width(1.2f).delay(5 * i).lifetime(16).sweep(8), start.add(0, 1.2 * i, 0), start.add(9, 0.6 + 1.2 * i, 4));
                if (second % 2 == 0) mist(sl, at, radius, 0xFFFFFF, 5 + 4 * random.nextDouble());
            }
            default -> {}
        }
        if (second % 4 == 0) play(sl, at.add(0, 3, 0), "paramita_" + kind, 1, 1);
    }

    private static void mist(ServerLevel sl, Vec3 at, double radius, int rgb, double height) {
        float turn = sl.getRandom().nextFloat() * 360;
        ParticleShapes.model(sl, MIST.color(tint(130, rgb)).scale(3.4f, 2, 3.4f).lifetime(90).fade(30, 36).key(0, pose().right(-2)).key(90, pose().right(3)), at.add(about(sl.getRandom(), radius * 0.7)).add(0, height, 0), turn, 0, 0);
    }

    /** One raven goes round once in 5 seconds. */
    private static void raven(ServerLevel sl, Vec3 at, int i) {
        float wide = 7 + 4 * i;
        int all = EDGE_LASTS, parts = 12, way = i % 2 == 0 ? 1 : -1;
        ModelFx look = rounds(RAVEN.scale(0.85f), 4, 13 + 2 * i, all).lifetime(all).fade(8, 8);
        for (int k = 0; k <= parts; k++) {
            double a = Math.TAU * k / parts;
            look = look.key(all * k / parts, pose().forward((float) Math.cos(a) * wide).right((float) Math.sin(a) * wide * way).up(0.8f * (float) Math.sin(2 * a)).yaw(way * (90 + 360f * k / parts)).roll(12 * way));
        }
        ParticleShapes.model(sl, look, at.add(0, 8 + 2.5 * i, 0), 120 * i, 0, 0);
        if (i == 0) play(sl, at.add(0, 8, 0), "raven", 0.8f, 1);
    }

    /** What hangs in the air (or lies on the water) at one of its places: the same place every time, so it is simply there. */
    private static void hangs(ServerLevel sl, Vec3 at, double radius, String kind, int i) {
        if (kind.equals("wilderness")) return;
        String tag = place(at) + "h" + i + "_";
        Kept kept = kept(sl, tag, EDGE_LASTS + 5);
        boolean isNew = kept.moved == 0;
        kept.moved = 1;
        double turn = 0.382 * i + 0.13 * Math.floorMod((int) at.x + (int) at.z, 7), far = radius * (0.16 + 0.68 * Math.sqrt((i + 0.5) / HANGING));
        Vec3 spot = floor(sl, at.add(out(turn).scale(far)));
        float yaw = 137 * i;
        ModelFx look;
        double high;
        switch (kind) {
            case "orchard" -> {
                look = sways(HANGING_EGG.scale(1.25f), 7, i);
                high = 6.6 + i % 3;
            }
            case "underworld" -> {
                look = bobs(SOUL_LAMP.scale(1.1f), 0.22f, i);
                high = 2.8 + 0.8 * (i % 4);
            }
            case "black_lake" -> {
                look = LILY.scale(1.1f).key(0, pose().frame(1.6f)).key(50, pose().frame(2).yaw(6), Ease.IN_OUT).key(100, pose().frame(1.6f).yaw(0), Ease.IN_OUT);
                high = 0.06;
            }
            default -> {
                look = bobs(WIND_NEST.scale(1.5f), 0.55f, i).during(0, 100, pose().spin(i % 2 == 0 ? 90 : -90));
                yaw += 90 * (sl.getGameTime() / EDGE_LASTS % 4) * (i % 2 == 0 ? 1 : -1);
                high = 4.5 + 1.3 * (i % 4);
            }
        }
        stands(sl, kept, tag, look.lifetime(EDGE_LASTS + 12).fade(isNew ? 20 : 0, 0), spot.add(0, high, 0), yaw);
        if (kind.equals("underworld")) shine(sl, spot.add(0, high - 0.1, 0), 0x7AC8D8, 1.5f, 90, 0);
        if (kind.equals("black_lake")) ParticleShapes.model(sl, RIPPLE.color(tint(110, 0xBFD8E0)).scale(2.6f).lifetime(40).fade(4, 26).key(0, pose().pitch(90).scale(0.3f)).key(40, pose().scale(1), Ease.OUT), spot.add(0, 0.09, 0), 0, 0, 0);
    }

    private static ModelFx sways(ModelFx model, float far, int i) {
        float a = i % 2 == 0 ? far : -far;
        return model.key(0, pose().roll(0)).key(25, pose().roll(a).pitch(a * 0.4f), Ease.OUT).key(50, pose().roll(0).pitch(0), Ease.IN).key(75, pose().roll(-a).pitch(-a * 0.4f), Ease.OUT).key(100, pose().roll(0).pitch(0), Ease.IN);
    }

    private static ModelFx bobs(ModelFx model, float far, int i) {
        float a = i % 2 == 0 ? far : -far;
        return model.key(0, pose().up(0)).key(25, pose().up(a).roll(4), Ease.OUT).key(50, pose().up(0).roll(0), Ease.IN).key(75, pose().up(-a).roll(-4), Ease.OUT).key(100, pose().up(0).roll(0), Ease.IN);
    }

    /** It folds up into the caster hand again: the edge sinks, sheet after sheet turns over inward, and a packet is left that flies up and is gone. */
    static void folds(ServerLevel sl, Vec3 at, double radius, String kind) {
        Vec3 ground = floor(sl, at);
        for (int i = 0; i < edges(radius); i++) {
            standsNoMore(sl, at, place(at) + i + "_");
            Vec3 way = out((double) i / edges(radius));
            float size = (float) (Math.TAU * radius / edges(radius) * 1.04 / 3);
            ParticleShapes.model(sl, big("edge_" + kind).seeThrough().scale(size).lifetime(15 + i % 4).fade(0, 6).key(0, pose().up(-0.1f)).key(15 + i % 4, pose().up(-2.8f * size).pitch(24), Ease.IN), floor(sl, at.add(way.scale(radius * 0.99))), Spells.yawOf(way.scale(-1)), 0, 0);
        }
        for (int i = 0; i < HANGING; i++) standsNoMore(sl, at, place(at) + "h" + i + "_");
        sheets(sl, ground, radius, kind, true);
        spreading(sl, ROUND_SMOKE.color(tint(190, landColour(kind))).width(1.5f).lifetime(28), ground, radius * 0.95, 1);
        ModelFx packet = FOLDED.delay(26).lifetime(22).fade(2, 5).key(0, pose().scale(2.2f).pitch(-180)).key(9, pose().scale(1).up(1.1f).pitch(0), Ease.OUT).key(22, pose().scale(0.25f).up(1.5f).spin(300), Ease.IN);
        for (ServerPlayer viewer : sl.players()) {                                                                // small, for whoever stands where it lies
            double far = viewer.distanceToSqr(ground);
            if (far < 128 * 128) ParticleShapes.modelFor(viewer, packet.scale(far < 3 * 3 ? 0.4f : 1.6f), ground.add(0, 0.2, 0), 0, 0, 0);
        }
        Later.run(sl, 34, () -> rays(sl, ground.add(0, 1.4, 0), landColour(kind), 2, 16, 0));
        play(sl, ground.add(0, 1, 0), "folds", 1.6f, 1);
    }

    /** Wilderness: one of the old battle gets up: what lay in the field with them comes up too. */
    static void deadRise(ServerLevel sl, Vec3 at) {
        Vec3 ground = floor(sl, at);
        ParticleShapes.model(sl, OLD_FIELD.lifetime(52).fade(0, 5).key(0, pose().frame(0).up(-0.4f)).key(12, pose().frame(2).up(0), Ease.OUT_BACK).key(36, pose().frame(1.9f).roll(2)).key(52, pose().frame(0).up(-0.8f).roll(8), Ease.IN), ground, sl.getRandom().nextFloat() * 360, 0, 0);
        clawRing(sl, ground, 0.8, 0.7f, 5, 26, 2);
        dust(sl, ground, 1.4f, ASHEN);
        ParticleShapes.burst(sl, ASH, ground.add(0, 0.6, 0), 10, 0.05, 0.16);
        ParticleShapes.burst(sl, CHIP, ground.add(0, 0.2, 0), 6, 0.08, 0.2);
        play(sl, ground.add(0, 0.6, 0), "dead_rise", 0.9f, 1);
    }

    /** The Death Knight, over a hidden mob, for that long: it drags its sword behind it. */
    static void deathKnight(LivingEntity knight, ServerLevel sl, int ticks) {
        float size = Mth.clamp(knight.getBbHeight() / 1.95f, 0.6f, 3);
        stays(sl, knight, BODY_TAG, ticks, STEP, 0, (kept, from, life) -> {
            ModelFx look = walking(sl, KNIGHT.scale(size), kept, knight, 2.6f * size, life).shownWhileHidden();
            return from == 0 ? look.during(0, 0, pose().up(-3 * size).pitch(12)).during(4, 19, pose().up(0).pitch(0), Ease.OUT) : look;
        });
        Vec3 ground = knight.position();
        spreading(sl, ROUND_TORN.color(tint(220, ASHEN)).width(0.8f).lifetime(18), ground, 0.5, 4);
        dust(sl, ground, 2.2f, ASHEN);
        Later.repeat(sl, 20, ticks, t -> {
            if (!knight.isAlive() || knight.level() != sl) return false;
            ParticleShapes.spawn(sl, ASH, chest(knight).add(SpellFx.jitter(0.5)), new Vec3(0, 0.02, 0));
            return true;
        });
        play(sl, chest(knight), "death_knight", 1.2f, 1);
    }

    /** Orchard: an egg falls out of a tree and a small beast stands there. */
    static void orchardEgg(ServerLevel sl, Vec3 from, Vec3 to, int ticks) {
        Vec3 way = to.subtract(from);
        int falls = Math.max(3, ticks);
        ParticleShapes.model(sl, EGG_SMALL.lifetime(falls + 1).key(0, pose().roll(0).scale(0.6f)).key(Math.max(1, falls / 4), pose().roll(12).scale(1), Ease.OUT).key(falls, pose().up((float) way.y + 0.5f).roll(200), Ease.IN), from, Spells.yawOf(flat(way, new Vec3(0, 0, 1))), 0, 0);
        leaves(sl, from, 6, 0.1);
        Later.run(sl, falls, () -> {
            ParticleShapes.model(sl, EGG_BURST.lifetime(40).fade(0, 10).key(0, pose().frame(0).scale(1.1f)).key(7, pose().frame(2).scale(1), Ease.OUT_BACK).key(40, pose().up(-0.2f), Ease.IN), to, sl.getRandom().nextFloat() * 360, 0, 0);
            birthLight(sl, to.add(0, 0.6, 0), 1.8f, 22, 0);
            ParticleShapes.burst(sl, SHELL, to.add(0, 0.4, 0), 8, 0.08, 0.2);
            leaves(sl, to.add(0, 0.4, 0), 4, 0.12);
            play(sl, to.add(0, 0.4, 0), "orchard_egg", 0.9f, 1);
        });
    }

    /** Underworld: whoever died there gets up on the other side: arms of pale root lift them. */
    static void underworldTakes(LivingEntity target, ServerLevel sl) {
        Vec3 ground = floor(sl, target.position());
        float size = Mth.clamp(Math.max(target.getBbHeight() / 1.8f, target.getBbWidth() / 0.8f), 0.6f, 3);
        ParticleShapes.model(sl, OTHER_SIDE.scale(size).lifetime(46).fade(0, 4).key(0, pose().frame(0)).key(14, pose().frame(2), Ease.OUT).key(26, pose().frame(1.85f).up(0.15f), Ease.IN_OUT).key(46, pose().frame(0).up(-0.6f), Ease.IN), ground, target.getYRot(), 0, 0);
        ParticleShapes.model(sl, DARK_POOL.scale(1.4f * size).lifetime(44).fade(4, 12).key(0, pose().scale(0.2f)).key(10, pose().scale(1), Ease.OUT).key(44, pose().scale(0.5f), Ease.IN), ground.add(0, 0.03, 0), 0, 0, 0);
        soul(sl, ground, target.getYRot(), 34);
        spreading(sl, ROUND_LIGHT.color(tint(220, 0x7AC8D8)).width(0.6f).delay(12).lifetime(18), ground, 0.4, 3 * size);
        ParticleShapes.burst(sl, tinted(GHOST, 180, SOUL), ground.add(0, 0.8, 0), 5, 0.03, 0.09);
        play(sl, ground.add(0, 1, 0), "underworld_takes", 1, 1);
    }

    /** Black Lake: something pulls one under. */
    static void dragged(LivingEntity target, ServerLevel sl) {
        Vec3 ground = floor(sl, target.position());
        float size = Mth.clamp(Math.max(target.getBbHeight() / 1.8f, target.getBbWidth() / 0.7f), 0.6f, 3);
        ParticleShapes.model(sl, DARK_POOL.scale(1.5f * size).lifetime(46).fade(2, 14).key(0, pose().scale(0.3f)).key(7, pose().scale(1), Ease.OUT_BACK), ground.add(0, 0.04, 0), 0, 0, 0);
        ParticleShapes.model(sl, WEED.scale(size).lifetime(40).fade(0, 5).key(0, pose().frame(0)).key(8, pose().frame(2), Ease.OUT).key(13, pose().frame(1.8f)).key(17, pose().frame(2).scale(0.92f)).key(40, pose().up(-1.7f * size), Ease.IN), ground, target.getYRot(), 0, 0);
        for (int i = 0; i < 3; i++)
            ParticleShapes.model(sl, RIPPLE.color(tint(170, 0xBFD8E0)).scale(3.4f * size).delay(5 * i).lifetime(26).fade(1, 18).key(0, pose().pitch(90).scale(0.2f)).key(26, pose().scale(1), Ease.OUT), ground.add(0, 0.08 + 0.02 * i, 0), 0, 0, 0);
        ParticleShapes.burst(sl, tinted(DROP, 230, 0x7E98A0), ground.add(0, 0.3, 0), 14, 0.1, 0.3);
        inCorners(target, HALO.color(tint(200, 0x0E1A20)).scale(0.7f), 0.75f, -0.5f, 34);
        play(sl, ground.add(0, 0.4, 0), "dragged", 1, 1);
    }

    /** Eyrie: a feather falls on an enemy. */
    static void eyrieFeather(ServerLevel sl, Vec3 from, LivingEntity target) {
        Vec3 to = target.position().add(0, target.getBbHeight() * 0.85, 0), way = to.subtract(from);
        float far = (float) Math.max(1, way.length());
        forOthersAlong(sl, target, GRAY_QUILL.scale(1.9f).lifetime(22).fade(1, 7).key(0, pose().up(0)).key(3, pose().up(far - 1.2f).spin(50), Ease.IN).key(5, pose().roll(9)).key(8, pose().roll(-6)).key(12, pose().roll(0)), from, way);
        ParticleShapes.slashBetween(sl, WIND.color(tint(220, 0xFFFFFF)).width(0.8f).lifetime(9).sweep(3), from, to);
        inView(target, GRAY_QUILL.scale(0.3f).delay(3).lifetime(18).fade(1, 7).key(0, pose().forward(1).right(0.95f).up(0.15f).roll(-150)).key(3, pose().roll(-138)).key(7, pose().roll(-146)));
        Later.run(sl, 3, () -> {
            ParticleShapes.burst(sl, GRAY_FEATHER, to.subtract(Spells.flatLook(target).scale(0.6)), 4, 0.03, 0.09);
            ParticleShapes.spawn(sl, tinted(GLINT, 255, 0xFFFFFF), to);
        });
        play(sl, to, "eyrie_feather", 0.6f, 1);
    }

    // =========================
    // Key 6: Madame
    // =========================
    /** The carriage stands so far before the middle of its body: with it, the benches are where the seats of Mounts.DEMON_CARRIAGE are. */
    private static final float COACH_AHEAD = 0.19f;
    /** Its wheels: how far to the side, how high their axle (it is their radius too), how far ahead. The demons: to the side and ahead. In blocks. */
    private static final float[][] AXLES = {{15.4f / 16, 9f / 16, 17f / 16}, {16.6f / 16, 13f / 16, -15f / 16}};
    private static final float DEMON_ASIDE = 11.4f / 16, DEMON_AHEAD = 44f / 16, TROT = 2.6f, LAMP_ASIDE = 17.4f / 16, LAMP_AHEAD = 25f / 16, LAMP_HIGH = 40.4f / 16;
    private static final int COACH_COMES = 10;

    /** One part of the carriage: what it is, and how high its pivot is. */
    private record Part(ModelFx look, double height) {}

    /** All parts of it, 'gone' blocks into its way, rolling on at 'speed' for 'life' ticks. */
    private static List<Part> coach(float gone, double speed, int life, UnaryOperator<ModelFx> moving) {
        List<Part> parts = new ArrayList<>();
        float shakes = speed > 0.08 ? 0.035f : 0;
        ModelFx body = going(CARRIAGE, 2, gone / 9 % 1, speed > 0.08 ? 1 / 16f : 1 / 50f, life);
        for (int t = 0; t < life; t += 6) body = body.during(t, t + 3, pose().up(shakes).roll(shakes * 14)).during(t + 3, t + 6, pose().up(0).roll(-shakes * 14));
        parts.add(new Part(body.during(0, 0, pose().forward(COACH_AHEAD)), 0));
        for (int axle = 0; axle < 2; axle++) for (int side = -1; side <= 1; side += 2) {
            float[] at = AXLES[axle];
            float turned = (float) Math.toDegrees(gone / at[1]) % 360, turns = (float) Math.toDegrees(speed * life / at[1]);
            parts.add(new Part((axle == 0 ? WHEEL_FRONT : WHEEL_BACK).during(0, 0, pose().forward(at[2] + COACH_AHEAD).right(at[0] * side).pitch(turned)).during(0, life, pose().pitch(turned + turns)), at[1]));
        }
        for (int side = -1; side <= 1; side += 2) {
            float phase = (gone / TROT + (side > 0 ? 0.5f : 0)) % 1;
            ModelFx demon = speed > 0.03 ? going(DEMON, 4, phase, (float) Math.min(1 / 6.0, speed / TROT), life) : DEMON.during(0, 0, pose().frame(0)).during(0, life / 2, pose().frame(0.2f).pitch(1), Ease.IN_OUT).during(life / 2, life, pose().frame(0).pitch(0), Ease.IN_OUT);
            parts.add(new Part(demon.during(0, 0, pose().forward(DEMON_AHEAD + COACH_AHEAD).right(DEMON_ASIDE * side)), 0));
        }
        for (int side = -1; side <= 1; side += 2)
            parts.add(new Part(LAMP_LIGHT.color(tint(190, 0xFFC070)).during(0, 0, pose().forward(LAMP_AHEAD + COACH_AHEAD).right(LAMP_ASIDE * side)).during(0, life / 2, pose().scale(1.12f), Ease.IN_OUT).during(life / 2, life, pose().scale(1), Ease.IN_OUT), LAMP_HIGH));
        parts.replaceAll(part -> new Part(moving.apply(part.look()), part.height()));
        return parts;
    }

    /**
     * The black carriage (lamps, curtains, room for four) drawn by two demons, over a hidden body, for that long. Its wheels turn by speed (blocks a tick), and go on where they stood when it is sent again.
     * Seats, from the middle of its feet (x to its left, z ahead): the driver's bench (0.5, 1.2, 0.45) and (-0.5, 1.2, 0.45), the bench behind (0.5, 1.2, -0.65) and (-0.5, 1.2, -0.65): what Mounts.DEMON_CARRIAGE has.
     * All four look ahead. The roof is 4.5 blocks up, the demons are 2.9 ahead, the hind wheels 1 block to each side.
     */
    static void carriage(Entity carriage, ServerLevel sl, int ticks, double speed) {
        long now = sl.getGameTime();
        Kept kept = kept(sl, carriage.getUUID() + COACH_TAG, ticks);
        boolean isNew = kept.moved == 0;
        if (!isNew) kept.phase = (kept.phase + kept.mode * (now - kept.moved)) % 5000;
        kept.moved = now;
        kept.mode = (float) speed;
        kept.at = carriage.position();
        kept.body = carriage;
        kept.yaw = carriage.getYRot();
        String tag = next(kept, COACH_TAG), last = before(kept, COACH_TAG);
        int life = ticks + 3;
        for (Part part : coach(kept.phase, speed, life, look -> isNew ? driveIn(look) : look))
            ParticleShapes.modelOnTurning(sl, part.look().shownWhileHidden().tag(tag).lifetime(life), carriage, new Vec3(0, part.height(), 0), 0, 0, 0);
        Later.run(sl, 1, () -> ParticleShapes.clearModels(sl, carriage, last));
        if (speed < 0.12) return;
        Vec3 ahead = Spells.flatLook(carriage), right = Spells.rightOf(carriage), back = carriage.position().add(ahead.scale(-0.8));
        for (int side = -1; side <= 1; side += 2) {
            Vec3 at = back.add(right.scale(side * 1.03));
            ParticleShapes.model(sl, TRACK.scale(1, 1, (float) Math.min(8, speed * ticks / 2 + 0.4)).lifetime(34).fade(2, 24), at.add(0, 0.05, 0).subtract(ahead.scale(speed * ticks / 2)), carriage.getYRot(), 0, 0);
            ParticleShapes.spawn(sl, LICK.size(0.22f), at, ahead.scale(-0.05));
        }
        if (now / 10 % 2 == 0) play(sl, carriage.position(), "carriage", 0.8f, (float) (0.85 + 0.4 * speed));
    }

    /** It drives out of nowhere: the first moments of every part. */
    private static ModelFx driveIn(ModelFx part) {
        float ahead = part.poseAt(0).forward();
        return part.during(0, 0, pose().forward(ahead - 7).alpha(0)).during(2, 5, pose().alpha(1)).during(0, COACH_COMES, pose().forward(ahead), Ease.OUT);
    }

    /** It drives out of nowhere: two burnt tracks come first, then black smoke, then the demons. */
    static void carriageComes(LivingEntity caster, ServerLevel sl, Vec3 at) {
        Vec3 ahead = Spells.flatLook(caster), right = Spells.rightOf(caster);
        for (int side = -1; side <= 1; side += 2) for (int i = 0; i < 3; i++)
            ParticleShapes.model(sl, TRACK.scale(1.2f, 1, 2.6f).delay(i).lifetime(52).fade(1, 30).key(0, pose().scale(0.3f)).key(4, pose().scale(1), Ease.OUT), at.add(right.scale(side * 1.03)).add(ahead.scale(-6.5 + 2.6 * i)).add(0, 0.05, 0), caster.getYRot(), 0, 0);
        for (int i = 0; i < 10; i++) {
            Vec3 there = at.add(ahead.scale(-6 + sl.getRandom().nextDouble() * 5)).add(right.scale(sl.getRandom().nextDouble() * 3 - 1.5)).add(0, 0.4 + 1.6 * sl.getRandom().nextDouble(), 0);
            ParticleShapes.spawn(sl, tinted(PUFF, 220, INK).size(0.6f).endSize(1.4f), there, ahead.scale(0.12));
            if (i % 2 == 0) ParticleShapes.spawn(sl, LICK.size(0.5f), there, ahead.scale(0.1));
        }
        Later.run(sl, COACH_COMES - 2, () -> {
            dust(sl, at, 2.6f, 0x3A3430);
            spreading(sl, ROUND_SMOKE.color(tint(200, INK)).width(1).lifetime(16), at, 1.5, 6);
        });
        play(sl, at.add(0, 1, 0), "carriage_comes", 1.5f, 1);
    }

    /** It runs over one. */
    static void carriageRunsOver(LivingEntity target, ServerLevel sl) {
        Vec3 at = chest(target);
        facing(sl, BLOW.color(tint(240, EGGSHELL)).scale(1.7f * signSize(target)).lifetime(9).fade(0, 5).key(0, pose().scale(0.35f)).key(4, pose().scale(1), Ease.OUT), at);
        dust(sl, target.position(), 1.6f, DUST);
        ParticleShapes.burst(sl, LICK, target.position().add(0, 0.3, 0), 5, 0.06, 0.18);
        ParticleShapes.burst(sl, SOIL, target.position().add(0, 0.2, 0), 8, 0.1, 0.24);
        play(sl, at, "carriage_runs_over", 1, 1);
    }

    /** And it is gone: it drives on into its own smoke. */
    static void carriageLeaves(ServerLevel sl, Vec3 at) {
        Kept was = KEPT.entrySet().stream().filter(e -> e.getKey().endsWith(COACH_TAG) && e.getValue().at.distanceToSqr(at) < 16).map(Map.Entry::getValue).findFirst().orElse(null);
        float yaw = was == null ? 0 : was.yaw;
        Vec3 ahead = Vec3.directionFromRotation(0, yaw);
        if (was != null) takeOff(sl, was.body, COACH_TAG);
        for (Part part : coach(was == null ? 0 : was.phase, 0.5, 14, look -> {
            float from = look.poseAt(0).forward();
            return look.during(0, 13, pose().forward(from + 7), Ease.IN).during(6, 13, pose().alpha(0));
        })) ParticleShapes.model(sl, part.look().lifetime(14).fade(0, 2), at.add(0, part.height(), 0), yaw, 0, 0);
        Later.times(sl, 2, 2, 6, i -> {
            for (int k = 0; k < 3; k++) ParticleShapes.spawn(sl, tinted(PUFF, 220, INK).size(0.6f).endSize(1.5f), at.add(ahead.scale(1.5 + i)).add(about(sl.getRandom(), 1.4)).add(0, 0.4 + 0.8 * k, 0), ahead.scale(0.1));
            ParticleShapes.spawn(sl, LICK.size(0.5f), at.add(ahead.scale(2 + i)).add(0, 0.5, 0), ahead.scale(0.1));
        });
        play(sl, at.add(0, 1, 0), "carriage_leaves", 1.2f, 1);
    }

    /** The oak branch wreathed in mistletoe is shaken: dew falls over so many blocks for so long. */
    static void pomelo(LivingEntity caster, ServerLevel sl, double radius, int ticks) {
        float size = signSize(caster);
        ModelFx shaken = BRANCH.lifetime(50).fade(0, 8);
        worn(sl, caster, shaken.scale(0.95f * size).key(0, pose().forward(0.3f).right(0.42f).up(-0.2f).scale(0.2f).pitch(20)).key(9, pose().up(0.35f).scale(1).pitch(-52).roll(-8), Ease.OUT_BACK).key(12, pose().pitch(-60)).key(16, pose().pitch(26).roll(10).up(0.15f), Ease.IN)
                .key(20, pose().pitch(-6).roll(-12), Ease.OUT).key(24, pose().pitch(14).roll(9)).key(28, pose().pitch(0).roll(-6)).key(33, pose().pitch(6).roll(0), Ease.OUT).key(42, pose().pitch(4)).key(50, pose().scale(0.3f).up(-0.3f), Ease.IN), caster.getBbHeight() * 0.7);
        inView(caster, shaken.scale(0.32f).key(0, pose().forward(1.05f).right(0.72f).up(-1.3f)).key(9, pose().up(-0.6f).pitch(-35), Ease.OUT_BACK).key(16, pose().pitch(18).roll(8), Ease.IN).key(20, pose().pitch(-4).roll(-8), Ease.OUT).key(24, pose().pitch(9).roll(5)).key(30, pose().pitch(0).roll(0), Ease.OUT).key(38, pose().up(-0.65f)).key(50, pose().up(-1.4f), Ease.IN));
        Vec3 at = caster.position();
        RandomSource random = sl.getRandom();
        Later.run(sl, 15, () -> {
            Vec3 tip = caster.position().add(0, caster.getBbHeight() * 1.1, 0).add(Spells.flatLook(caster).scale(1.4));
            leaves(sl, tip, 9, 0.16);
            ParticleShapes.burst(sl, tinted(BEAD, 255, 0xFFFFF4), tip, 7, 0.08, 0.2);
            ParticleShapes.burst(sl, tinted(DROP, 240, DEW), tip, 16, 0.14, 0.34);
            spreading(sl, ROUND_LEAVES.color(0xFFFFFFFF).width(0.9f).lifetime(28), at, 1, radius);
            spreading(sl, ROUND_LIGHT.color(tint(220, DEW)).width(0.8f).delay(3).lifetime(24), at, 0.6, radius);
            play(sl, tip, "pomelo", 1.2f, 1);
        });
        Later.times(sl, 18, 5, Math.max(1, (ticks - 18) / 5), i -> {
            for (int k = 0; k < 2; k++) {                                                                             // drops fall in showers and splash
                Vec3 ground = floor(sl, at.add(about(random, radius)));
                ParticleShapes.model(sl, DEW_DROPS.color(tint(235, DEW)).scale(1.15f).delay(2 * k).lifetime(14).fade(3, 1).key(0, pose().up(5.5f)).key(14, pose().up(0.5f), Ease.IN), ground, random.nextInt(360), 0, 0);
                ParticleShapes.model(sl, DEW_SPLASH.color(tint(225, DEW)).scale(0.42f + 0.2f * random.nextFloat()).delay(12 + 2 * k).lifetime(10).fade(0, 6).key(0, pose().frame(0)).key(10, pose().frame(2), Ease.OUT), ground.add(about(random, 0.8)).add(0, 0.05, 0), random.nextInt(360), 0, 0);
            }
            ParticleShapes.spawn(sl, tinted(MOTE, 210, DEW), at.add(about(random, radius)).add(0, 0.4 + 2 * random.nextDouble(), 0), new Vec3(0, 0.02, 0));
            if (i % 8 == 7) ring(sl, ROUND_LEAVES.color(tint(150, 0xFFFFFF)).width(0.6f).lifetime(40), at, radius);
            if (i % 4 == 0) play(sl, at.add(0, 1, 0), "pomelo_rain", 0.5f, 1);
        });
    }

    /** It falls on a friend, and what is foul runs off. */
    static void dew(LivingEntity one, ServerLevel sl) {
        Vec3 head = one.position().add(0, one.getBbHeight() + 0.15, 0);
        ParticleShapes.modelOn(sl, DEW_SPLASH.unseenByWearer().color(tint(235, DEW)).scale(0.55f * signSize(one)).lifetime(10).fade(0, 6).key(0, pose().frame(0)).key(10, pose().frame(2), Ease.OUT), one, new Vec3(0, one.getBbHeight() * 0.98, 0), 0, 0, 0);
        for (int i = 0; i < 4; i++) {
            Vec3 way = out(sl.getRandom().nextDouble()), skin = one.position().add(way.scale(one.getBbWidth() * 0.6));
            ParticleShapes.spawn(sl, tinted(DROP, 230, DEW), skin.add(0, one.getBbHeight() * (0.4 + 0.15 * i), 0), way.scale(0.03));
            if (i < 2) ParticleShapes.spawn(sl, tinted(SPORE, 220, INK).gravity(0.25f), skin.add(0, one.getBbHeight() * 0.35, 0), way.scale(0.08));
        }
        ParticleShapes.spawn(sl, tinted(MOTE, 220, DEW), one instanceof Player ? one.position().add(0, 0.6, 0) : head, new Vec3(0, 0.03, 0));
        play(sl, head, "dew", 0.4f, 1);
    }

    /** Resurrection: the ground gives one back. The slab tips, cold light stands in the hole, hands of root come over its edge. */
    static void gravesOpen(ServerLevel sl, Vec3 at) {
        Vec3 ground = floor(sl, at);
        float yaw = sl.getRandom().nextInt(8) * 45;
        ParticleShapes.model(sl, OPEN_GRAVE.lifetime(80).fade(0, 4).key(0, pose().frame(0).up(-1.5f)).key(9, pose().up(0), Ease.OUT_BACK).key(16, pose().frame(0.9f), Ease.OUT).key(20, pose().frame(0.75f)).key(32, pose().frame(3), Ease.IN_OUT).key(56, pose().frame(2.85f)).key(68, pose().frame(0), Ease.IN).key(80, pose().up(-1.6f), Ease.IN), ground, yaw, 0, 0);
        shine(sl, ground.add(0, 0.8, 0), GRAVE, 3.6f, 50, 16);
        spreading(sl, ROUND_SMOKE.color(tint(190, DUST)).width(0.8f).lifetime(14), ground, 0.8, 3.6);
        spreading(sl, ROUND_LIGHT.color(tint(220, GRAVE)).width(0.7f).delay(24).lifetime(20), ground, 0.6, 4.5);
        ParticleShapes.burst(sl, SOIL, ground.add(0, 0.2, 0), 12, 0.08, 0.24);
        Later.times(sl, 20, 5, 6, i -> ParticleShapes.spawn(sl, i % 2 == 0 ? tinted(GHOST, 180, SOUL) : tinted(MOTE, 230, GRAVE), ground.add(about(sl.getRandom(), 0.7)).add(0, 0.2, 0), new Vec3(0, 0.05, 0)));
        for (int i = 0; i < 4; i++) blossom(sl, floor(sl, ground.add(out(i / 4.0 + 0.12).scale(1.9))), BLOOMS.get(1).model(), 0.9f, 60, 14 + 3 * i);
        play(sl, ground.add(0, 0.5, 0), "graves_open", 1.2f, 1);
    }

    /** What one sees on a servant that is part corpse, part monster, for that long: roots and pale moss, one glowing eye. */
    static void revenant(LivingEntity one, ServerLevel sl, int ticks) {
        ModelFx grown = squat(one) ? REVENANT.scale(Math.max(0.35f, one.getBbHeight() * 0.56f)) : fitted(REVENANT, one, 1);
        stays(sl, one, REVENANT_TAG, ticks, Math.max(ticks, 1), 0, (kept, from, life) -> {
            ModelFx look = grown.during(0, 0, pose().forward(headAhead(one) * 1.32f));
            return from == 0 ? look.during(0, 0, pose().scale(0.5f)).during(0, 10, pose().scale(1), Ease.OUT_BACK) : look;
        });
        Later.times(sl, 10, 34, Math.max(1, ticks / 36), i -> { if (one.isAlive() && one.level() == sl) ParticleShapes.spawn(sl, tinted(SPORE, 220, GRAVE), chest(one).add(SpellFx.jitter(one.getBbWidth() * 0.5)), new Vec3(0, 0.02, 0)); });
    }

    /** A friend stands again where they fell. */
    static void friendRises(LivingEntity one, ServerLevel sl) {
        Vec3 ground = one.position();
        ParticleShapes.modelOnTurning(sl, GHOSTLY.unseenByWearer().color(tint(230, LIGHT)).scale(1.15f * tall(one)).lifetime(24).fade(4, 4).key(0, pose().up(2.4f).frame(0)).key(20, pose().up(0).frame(4), Ease.IN).key(24, pose().scale(1.2f), Ease.OUT), one, new Vec3(0, one.getBbHeight() * 0.5, 0), 0, 0, 0);
        Later.run(sl, 18, () -> {
            birthLight(sl, chest(one), 3.2f * tall(one), 34, 0);
            spreading(sl, ROUND_LIGHT.color(tint(235, LIGHT)).width(0.7f).lifetime(18), ground, 0.4, 4);
            petals(sl, ground.add(0, 0.4, 0), EGGSHELL, 12, 0.16);
            lightInView(one, 30);
        });
        worn(sl, one, fitted(RIBBON.color(tint(225, LIGHT)), one, 1.1f).delay(14).lifetime(34).fade(4, 10).key(0, pose().up(-0.7f)).key(34, pose().up(0.5f).spin(340), Ease.OUT), 0);
        for (int i = 0; i < 7; i++) blossom(sl, floor(sl, ground.add(out(i / 7.0).scale(1.5))), BLOOMS.get(i % 2 == 0 ? 1 : 0).model(), 0.85f, 64, 16 + i);
        play(sl, chest(one), "friend_rises", 1.1f, 1);
    }

    // =========================
    // Key 6: Divine Mother
    // =========================
    /** Where the hands of light are: ahead of the middle of a body of a player's size, and up from its feet. */
    private static final float HOLDS_AHEAD = 0.92f, HOLDS_UP = 0.95f;
    private static final int ARMS_PIECE = 60;
    /** A little god stays for minutes: before the caster's own eyes it is so much smaller, low in their view. */
    private static final float OWN_GOD = 0.48f;

    private static Vec3 held(LivingEntity caster) {
        return caster.position().add(Spells.flatLook(caster).scale(HOLDS_AHEAD * wide(caster))).add(0, HOLDS_UP * tall(caster), 0);
    }

    /** The arms: they grow out of the shoulders the first time, then they move like breath. "closed": round what they hold. */
    private static void arms(LivingEntity caster, ServerLevel sl, int ticks, boolean closed) {
        float rests = closed ? 2 : 1;
        stays(sl, caster, ARMS_TAG, ticks, ARMS_PIECE, 0, 1, (kept, from, life) -> {
            ModelFx look = fitted(LIGHT_ARMS, caster, 1).during(0, 0, pose().frame(from == 0 ? 0 : kept.mode));
            boolean moves = from == 0 || kept.mode != rests;
            kept.mode = rests;
            if (moves) look = look.during(0, from == 0 ? 16 : 10, pose().frame(rests), Ease.OUT_BACK);
            return look.during(20, 40, pose().frame(rests - 0.12f), Ease.IN_OUT).during(40, 60, pose().frame(rests), Ease.IN_OUT);
        });
    }

    /** The light in them: as big as it is full, in the colour of what it ate last. */
    private static void lightHeld(LivingEntity caster, ServerLevel sl, int ticks, float full, int rgb) {
        float size = (0.36f + 0.4f * full) * wide(caster);
        stays(sl, caster, HELD_TAG, ticks, 40, HOLDS_UP * tall(caster), 1, (kept, from, life) -> {
            ModelFx look = HELD_LIGHT.color(tint(235, rgb)).scale(size).during(0, 0, pose().forward(HOLDS_AHEAD * wide(caster)).spin(kept.phase * 360)).during(0, life, pose().spin(kept.phase * 360 + 4.5f * life));
            kept.phase = (kept.phase + 4.5f * 40 / 360) % 1;
            for (int t = 0; t < 40; t += 20) look = look.during(t, t + 6, pose().scale(1.14f), Ease.OUT).during(t + 6, t + 20, pose().scale(1), Ease.IN_OUT);
            return from == 0 ? look.during(0, 0, pose().alpha(0)).during(8, 18, pose().alpha(1)) : look;
        });
    }

    /** Two arms of light and branches before the caster, waiting, for that long. They see them themselves when they look down. */
    static void conceives(LivingEntity caster, ServerLevel sl, int ticks) {
        takeOff(sl, caster, ABOUT_TAG);
        arms(caster, sl, ticks, false);
        lightHeld(caster, sl, ticks, 0, LIGHT);
        birthLight(sl, held(caster), 2.4f, 34, 8);
        clawRing(sl, caster.position(), 1.4, 0.7f, 7, 34, 2);
        spreading(sl, ROUND_LEAVES.color(0xFFFFFFFF).width(0.5f).lifetime(24), caster.position(), 0.5, 3);
        leaves(sl, chest(caster), 8, 0.12);
        play(sl, chest(caster), "conceives", 1.1f, 1);
    }

    /** Something that should have struck goes into the light; "full" 0 to 1, in the colour of what it was. The light grows and beats. */
    static void eats(LivingEntity caster, ServerLevel sl, Vec3 from, float full, int rgb) {
        Vec3 to = held(caster), way = to.subtract(from);
        if (way.lengthSqr() > 0.5) for (int i = 0; i < 3; i++) streak(sl, from.add(SpellFx.jitter(0.25)), way, rgb, 0.4f - 0.08f * i, 9 + 2 * i, 0.45 * (i - 1) * Math.min(3, way.length() * 0.3));
        Kept arms = KEPT.get(caster.getUUID() + ARMS_TAG);
        if (arms != null) lightHeld(caster, sl, (int) Math.max(20, arms.until - sl.getGameTime()), Mth.clamp(full, 0, 1), rgb);
        Later.run(sl, 8, () -> {
            Vec3 at = held(caster);
            facing(sl, RIPPLE.color(tint(220, rgb)).scale(1.1f + full).lifetime(12).fade(0, 8).key(0, pose().scale(1.3f)).key(4, pose().scale(0.35f), Ease.IN).key(12, pose().scale(1), Ease.OUT), at);
            ParticleShapes.burst(sl, tinted(MOTE, 240, rgb), at, 5, 0.02, 0.08);
        });
        play(sl, to, "eats", 0.7f, 0.8f + 0.5f * full);
    }

    /** It has a nature (sun storm winter night grave war stars fate mind): the light in the arms looks like that god now, for that long. */
    static void littleGod(LivingEntity caster, ServerLevel sl, String nature, int ticks) {
        God god = god(nature);
        takeOff(sl, caster, HELD_TAG);
        arms(caster, sl, ticks, true);
        float size = 0.62f * wide(caster), up = (HOLDS_UP + 0.05f) * tall(caster), ahead = HOLDS_AHEAD * wide(caster);
        stays(sl, caster, HELD_TAG, ticks, ARMS_PIECE, up, OWN_GOD, (kept, from, life) -> {
            ModelFx look = god.body().scale(size).during(0, 0, pose().forward(ahead)).during(0, 15, pose().up(0.05f).roll(3), Ease.OUT).during(15, 30, pose().up(0).roll(0), Ease.IN).during(30, 45, pose().up(-0.04f).roll(-3), Ease.OUT).during(45, 60, pose().up(0).roll(0), Ease.IN);
            return from == 0 ? look.during(0, 0, pose().scale(0.1f)).during(2, 13, pose().scale(1), Ease.OUT_BACK) : look;
        });
        stays(sl, caster, ABOUT_TAG, ticks, ARMS_PIECE, up, OWN_GOD, (kept, from, life) -> {
            ModelFx look = aboutIt(god.about().scale(size).during(0, 0, pose().forward(ahead)), nature, life);
            return from == 0 ? look.during(0, 0, pose().alpha(0)).during(8, 16, pose().alpha(1)) : look;
        });
        Vec3 at = held(caster);
        rays(sl, at, god.rgb(), 3.4f, 34, 0);
        spreading(sl, ROUND_WORD.color(tint(235, god.rgb())).width(0.6f).lifetime(20), caster.position(), 0.4, 3.4);
        ParticleShapes.burst(sl, tinted(MOTE, 240, god.rgb()), at, 12, 0.04, 0.16);
        for (int i = 0; i < 5; i++) blossom(sl, floor(sl, caster.position().add(out(i / 5.0).scale(1.6))), BLOOMS.get(i % 4).model(), 0.8f, 60, 4 + 2 * i);
        play(sl, at, "little_god_" + nature, 1.1f, 1);
    }

    /** What moves about a little god: rays that turn, lightning that flickers, stars that circle. A piece of 60 ticks ends as it began. */
    private static ModelFx aboutIt(ModelFx about, String nature, int life) {
        return switch (nature) {
            case "sun" -> about.during(0, 60, pose().roll(45));
            case "winter" -> about.during(0, 60, pose().roll(-40));
            case "storm" -> {
                ModelFx look = about.during(0, 0, pose().alpha(0));
                for (int t : new int[]{4, 9, 26, 31, 34, 51}) look = look.during(t, t, pose().alpha(1).spin(47 * t)).during(t + 1, t + 4, pose().alpha(0));
                yield look;
            }
            case "night" -> about.during(0, 30, pose().spin(9), Ease.IN_OUT).during(30, 60, pose().spin(0), Ease.IN_OUT);
            case "grave" -> about.during(0, 60, pose().spin(90));
            case "stars" -> about.during(0, 60, pose().spin(-120));
            case "fate" -> about.during(0, 30, pose().roll(24), Ease.IN_OUT).during(30, 60, pose().roll(0), Ease.IN_OUT);
            case "mind" -> about.during(0, 30, pose().up(-0.06f), Ease.IN_OUT).during(30, 60, pose().up(0), Ease.IN_OUT);
            default -> about;
        };
    }

    /** Nothing fed it: the light shrinks to a spark, the arms let go. */
    static void goesOut(LivingEntity caster, ServerLevel sl) {
        letsGo(caster, sl);
        Vec3 at = held(caster);
        ParticleShapes.modelOnTurning(sl, HELD_LIGHT.color(tint(220, DUST)).scale(0.4f).lifetime(16).fade(0, 6).key(0, pose().forward(HOLDS_AHEAD)).key(16, pose().scale(0.1f).up(-0.6f), Ease.IN), caster, new Vec3(0, HOLDS_UP * tall(caster), 0), 0, 0, 0);
        ParticleShapes.burst(sl, tinted(PUFF, 150, DUST), at, 3, 0.01, 0.04);
        ParticleShapes.burst(sl, DEAD_LEAF, at, 7, 0.03, 0.1);
        play(sl, at, "goes_out", 0.8f, 1);
    }

    /** The arms open and are drawn back into the shoulders; what they held is gone. */
    private static void letsGo(LivingEntity caster, ServerLevel sl) {
        Kept arms = KEPT.get(caster.getUUID() + ARMS_TAG);
        float was = arms == null ? 1 : arms.mode;
        for (String tag : new String[]{ARMS_TAG, HELD_TAG, ABOUT_TAG}) takeOff(sl, caster, tag);
        if (arms != null) ParticleShapes.modelOnTurning(sl, fitted(LIGHT_ARMS, caster, 1).lifetime(20).fade(0, 6).key(0, pose().frame(was)).key(7, pose().frame(1), Ease.OUT).key(20, pose().frame(0), Ease.IN), caster, Vec3.ZERO, 0, 0, 0);
    }

    /** What the nature does by itself, to one: burns, blows a shot aside, freezes, heals, a step through stars, a blow that misses. */
    static void natureWorks(LivingEntity caster, LivingEntity target, ServerLevel sl, String nature) {
        Vec3 at = chest(target);
        switch (nature) {
            case "sun" -> {
                ParticleShapes.modelOn(sl, fitted(SUN_FLAMES, target, 0.86f).unseenByWearer().scale(0.8f * wide(target), 0.5f * tall(target), 0.8f * wide(target)).lifetime(17).fade(3, 8).key(0, pose().scale(0.6f)).key(5, pose().scale(1), Ease.OUT), target, Vec3.ZERO, 0, 0, 0);
                ParticleShapes.spawn(sl, FIRE, at.add(SpellFx.jitter(0.3)), new Vec3(0, 0.05, 0));
            }
            case "storm" -> {
                worn(sl, target, fitted(RIBBON.color(tint(190, BOLT)), target, 1.5f).lifetime(12).fade(1, 7).key(0, pose().spin(0)).key(12, pose().spin(330).scale(1.25f), Ease.OUT), 0);
                for (int i = 0; i < 3; i++) {
                    Vec3 way = out(i / 3.0 + sl.getRandom().nextDouble() * 0.3);
                    ParticleShapes.slashBetween(sl, WIND.color(tint(220, BOLT)).width(0.6f).delay(i).lifetime(8).sweep(3), target.position().add(way.scale(0.9)).add(0, 0.5 + 0.4 * i, 0), target.position().add(way.scale(2.4)).add(way.cross(Spells.UP).scale(1.6)).add(0, 0.9 + 0.4 * i, 0));
                }
            }
            case "winter" -> {
                ParticleShapes.model(sl, ICE_SPIKES.scale(0.55f * wide(target)).lifetime(26).fade(0, 6).key(0, pose().frame(0)).key(4, pose().frame(2), Ease.OUT_BACK).key(20, pose().frame(1.9f)).key(26, pose().up(-0.5f), Ease.IN), target.position(), sl.getRandom().nextInt(360), 0, 0);
                ParticleShapes.burst(sl, FLAKE, at, 7, 0.05, 0.14);
            }
            case "night" -> {
                ParticleShapes.burst(sl, tinted(PUFF, 190, 0x14123A), at, 5, 0.02, 0.06);
                ParticleShapes.burst(sl, STAR, at, 5, 0.03, 0.09);
            }
            case "grave" -> {
                drawn(sl, at, caster, GRAVE, 3, 0.22f, 12);
                ParticleShapes.spawn(sl, tinted(GHOST, 170, GRAVE), at, new Vec3(0, 0.03, 0));
            }
            case "war" -> {
                ParticleShapes.burst(sl, EMBER, at, 6, 0.08, 0.2);
                ParticleShapes.spawn(sl, tinted(GLINT, 255, 0xFFB46A), at);
            }
            case "stars" -> {                                                                                         // they step out of a door, and it shuts behind them
                Vec3 behind = target.position().subtract(Spells.flatLook(target).scale(0.9));
                ParticleShapes.model(sl, STAR_DOOR.scale(0.8f).lifetime(26).fade(1, 6).key(0, pose().frame(1.6f).scale(0.5f)).key(4, pose().frame(2).scale(1), Ease.OUT_BACK).key(12, pose().frame(1.9f)).key(19, pose().frame(0), Ease.IN).key(26, pose().scale(0.6f), Ease.IN), behind, target.getYRot(), 0, 0);
                ParticleShapes.burst(sl, STAR, at, 9, 0.05, 0.18);
            }
            case "fate" -> {                                                                                          // the wheel turns by one place, and the blow goes wide
                Vec3 between = chest(caster).add(toward(caster, chest(target)).scale(1.1));
                facing(sl, GODS.get("fate").body().scale(0.75f).lifetime(18).fade(1, 7).key(0, pose().scale(0.3f).roll(-60)).key(6, pose().scale(1).roll(45), Ease.OUT_BACK).key(18, pose().roll(52)), between);
                ParticleShapes.burst(sl, tinted(GLINT, 255, 0xFFDC7A), between, 3, 0.03, 0.1);
                thread(sl, at, between.add(Spells.rightOf(caster).scale(1.6)), BLOOD, 0.3f, 12);
            }
            default -> {
                showOn(sl, target, GODS.get("mind").body().scale(0.55f * signSize(target)).lifetime(24).fade(2, 8).key(0, pose().scale(0.2f)).key(6, pose().scale(1), Ease.OUT_BACK).key(24, pose().up(0.2f)), over(target, 0.45));
                facing(sl, RIPPLE.color(tint(180, 0xC8A8FF)).scale(1.6f).lifetime(14).fade(0, 9).key(0, pose().scale(0.2f)).key(14, pose().scale(1), Ease.OUT), target.position().add(over(target, 0.45)));
            }
        }
        play(sl, at, "nature_" + nature, 0.5f, 1);
    }

    // =========================
    // The cries
    // =========================
    /** Noon stands for so long; how high over them the sky of a cry is; how often the noon sun sends its rays down. */
    private static final int NOON_LASTS = 300, NOON_BEAT = 12;
    private static final double SKY = 15;

    /** The little god cries, once: it leaves the arms, rises and grows, and what it is fills the sky or the ground. */
    static void firstCry(LivingEntity caster, ServerLevel sl, String nature, double radius) {
        God god = god(nature);
        Vec3 ground = caster.position(), from = held(caster);
        letsGo(caster, sl);
        ParticleShapes.modelOn(sl, god.body().unseenByWearer().scale(1).lifetime(17).fade(0, 4).key(0, pose().scale(0.62f)).key(5, pose().scale(0.5f).up(-0.1f), Ease.OUT).key(17, pose().scale(1.7f).up(2.6f).roll(8), Ease.IN), caster, from.subtract(ground), caster.getYRot(), 0, 0);
        inView(caster, god.body().scale(0.2f).lifetime(14).fade(0, 4).key(0, pose().forward(1.1f).up(-0.6f).yaw(180)).key(14, pose().up(0.9f).scale(1.3f), Ease.IN));
        for (int i = 0; i < 3; i++) spreading(sl, ROUND_LIGHT.color(tint(240 - 40 * i, god.rgb())).width(1.4f).delay(10 + 5 * i).lifetime(26), ground, 1, radius);
        rays(sl, ground.add(0, 3.6, 0), god.rgb(), 6, 30, 10);
        Later.run(sl, 12, () -> {
            switch (nature) {
                case "sun" -> criesSun(sl, ground, radius);
                case "storm" -> criesStorm(sl, ground, radius);
                case "winter" -> criesWinter(sl, ground, radius);
                case "night" -> criesNight(sl, ground, radius);
                case "grave" -> criesGrave(sl, ground, radius);
                case "war" -> criesWar(sl, ground, radius);
                case "fate" -> criesFate(sl, ground, radius);
                case "mind" -> criesMind(sl, ground);
                default -> criesStars(sl, ground, caster.getYRot());
            }
        });
        play(sl, from, "first_cry_" + nature, 2.5f, 1);
    }

    /** Noon: a sun with a sleeping face stands over them for 15 seconds, its rays turn, light falls in strokes. */
    private static void criesSun(ServerLevel sl, Vec3 ground, double radius) {
        Vec3 sky = ground.add(0, SKY + 3, 0);
        ModelFx looksDown = NOON_SUN.color(0xF0FFFFFF).scale(3.4f).lifetime(NOON_LASTS).fade(4, 20).key(0, pose().pitch(90).scale(0.1f)).key(16, pose().scale(1), Ease.OUT_BACK).during(0, NOON_LASTS, pose().roll(100));
        ParticleShapes.model(sl, looksDown, sky.add(0, 0.6, 0), 0, 0, 0);
        ParticleShapes.model(sl, GODS.get("sun").body().scale(5.2f).lifetime(NOON_LASTS).fade(2, 20).key(0, pose().pitch(90).scale(0.1f)).key(12, pose().scale(1), Ease.OUT_BACK), sky, 0, 0, 0);
        ParticleShapes.model(sl, GODS.get("sun").about().scale(5.2f).lifetime(NOON_LASTS).fade(4, 20).key(0, pose().pitch(90).scale(0.1f)).key(18, pose().scale(1), Ease.OUT_BACK).during(0, NOON_LASTS, pose().roll(-220)), sky.add(0, 0.2, 0), 0, 0, 0);
        spreading(sl, ROUND_LIGHT.color(tint(240, NOON)).width(2.2f).lifetime(30), ground, 1, radius);
        Later.repeat(sl, NOON_BEAT, NOON_LASTS - 20, t -> {
            Vec3 end = floor(sl, ground.add(about(sl.getRandom(), Math.min(radius, 26))));
            ParticleShapes.slashBetween(sl, RAY.color(tint(150, NOON)).width(1.8f).lifetime(18).sweep(5), sky.add(about(sl.getRandom(), 2)), end);
            for (int i = 0; i < 4; i++) ParticleShapes.spawn(sl, tinted(MOTE, 220, NOON), end.add(about(sl.getRandom(), 1.4)).add(0, 0.2, 0), new Vec3(0, 0.05, 0));
            return true;
        });
    }

    /** A ring of thunder clouds closes over them and turns; lightning walks round in it. */
    private static void criesStorm(ServerLevel sl, Vec3 ground, double radius) {
        Vec3 sky = ground.add(0, SKY - 2, 0);
        ParticleShapes.model(sl, STORM_RING.scale(2.7f).lifetime(100).fade(6, 24).key(0, pose().scale(1.7f)).key(18, pose().scale(1), Ease.OUT).during(0, 100, pose().spin(150)), sky, 0, 0, 0);
        RandomSource random = sl.getRandom();
        Later.times(sl, 6, 7, 11, i -> {
            Vec3 end = floor(sl, ground.add(out(i * 0.29).scale(7 + 5 * random.nextDouble())));
            bolt(sl, end, 1.2f, null);
        });
        Later.times(sl, 0, 4, 18, i -> {
            Vec3 way = out(random.nextDouble()), side = way.cross(Spells.UP), start = ground.add(way.scale(3 + 14 * random.nextDouble())).add(0, 1 + 5 * random.nextDouble(), 0);
            ParticleShapes.slashBetween(sl, WIND.color(tint(190, BOLT)).width(1.3f).lifetime(12).sweep(6), start.subtract(side.scale(4)), start.add(side.scale(4)));
            for (int k = 0; k < 4; k++) ParticleShapes.spawn(sl, tinted(DROP, 200, 0xA8C4E0).lifetime(26, 6), ground.add(about(random, 18)).add(0, 9, 0), new Vec3(0.05, -0.5, 0.02));
        });
    }

    /** One stroke of lightning into the ground there. */
    private static void bolt(ServerLevel sl, Vec3 end, float size, LivingEntity struck) {
        ModelFx bolt = SKY_BOLT.color(0xFFFFFFFF).scale(size, 1.3f * size, size).lifetime(11).key(0, pose().alpha(1)).during(2, 2, pose().alpha(0.25f)).during(4, 4, pose().alpha(1).spin(35)).during(5, 11, pose().alpha(0));
        forOthers(sl, struck, bolt, end, out(sl.getRandom().nextDouble()));
        if (struck instanceof ServerPlayer own) ParticleShapes.modelFor(own, bolt, end.add(Spells.rightOf(own).scale(1.6)).add(Spells.flatLook(own).scale(1.8)), own.getYRot(), 0, 0);
        rays(sl, end.add(0, 0.4, 0), BOLT, 3 * size, 9, 0);
        ParticleShapes.burst(sl, tinted(GLINT, 255, BOLT), end.add(0, 0.3, 0), 4, 0.08, 0.25);
        spreading(sl, ROUND_LIGHT.color(tint(230, BOLT)).width(0.5f).lifetime(9), end, 0.3, 2.6 * size);
    }

    /** Ice breaks out of the ground in ring after ring, all the way out. */
    private static void criesWinter(ServerLevel sl, Vec3 ground, double radius) {
        RandomSource random = sl.getRandom();
        for (int ring = 0; ring < 4; ring++) {
            double far = 3.6 + ring * (Math.min(radius, 26) - 3.6) / 4;
            int count = 5 + 2 * ring;
            for (int i = 0; i < count; i++) {
                Vec3 way = out((i + 0.5 * (ring % 2) + 0.4 * random.nextDouble()) / count);
                ParticleShapes.model(sl, ICE_SPIKES.scale((0.95f + 0.34f * ring) * (0.8f + 0.4f * random.nextFloat())).delay(4 * ring + random.nextInt(3)).lifetime(80).fade(0, 10).key(0, pose().frame(0).pitch(-10)).key(5, pose().frame(2), Ease.OUT_BACK).key(66, pose().frame(1.95f)).key(80, pose().up(-1.4f), Ease.IN), floor(sl, ground.add(way.scale(far))), Spells.yawOf(way), 0, 0);
            }
        }
        spreading(sl, ROUND_TORN.color(tint(230, FROST)).width(1.6f).lifetime(20), ground, 1, radius);
        Later.times(sl, 2, 4, 18, i -> { for (int k = 0; k < 6; k++) ParticleShapes.spawn(sl, FLAKE, ground.add(about(random, 15)).add(0, 2 + 5 * random.nextDouble(), 0), new Vec3(0.03, -0.05, 0.02)); });
    }

    /** The night comes down like a curtain all round, and a moon with a sleeping face hangs in it. */
    private static void criesNight(ServerLevel sl, Vec3 ground, double radius) {
        float wide = (float) (radius * 0.9 / 3), high = 4.4f;
        ParticleShapes.model(sl, NIGHT_VEIL.scale(wide, high, wide).lifetime(120).fade(8, 26).key(0, pose().up(15)).key(26, pose().up(-0.6f), Ease.OUT).key(120, pose().up(-1)).during(0, 120, pose().spin(24)), ground, 0, 0, 0);
        Vec3 moon = ground.add(0, SKY - 3, 0);
        facing(sl, GODS.get("night").body().scale(3.6f).lifetime(112).fade(10, 24).key(0, pose().up(5).roll(-24)).key(34, pose().up(0).roll(0), Ease.OUT).key(112, pose().up(-0.6f).roll(6), Ease.IN_OUT), moon);
        shine(sl, moon.add(0, -0.3, 0), 0xB8B4FF, 9, 100, 6);
        Later.times(sl, 4, 4, 24, i -> { for (int k = 0; k < 3; k++) ParticleShapes.spawn(sl, STAR.size(0.2f).lifetime(34, 16), ground.add(about(sl.getRandom(), 20)).add(0, 3 + 7 * sl.getRandom().nextDouble(), 0), new Vec3(0, -0.02, 0)); });
    }

    /** Rings of gravestones come up, every one with its face to them, lilies at their feet. */
    private static void criesGrave(ServerLevel sl, Vec3 ground, double radius) {
        for (int ring = 0; ring < 3; ring++) {
            double far = 4.5 + ring * (Math.min(radius, 24) - 4.5) / 3;
            int count = 6 + 3 * ring;
            for (int i = 0; i < count; i++) {
                Vec3 way = out((i + 0.5 * (ring % 2)) / count);
                ParticleShapes.model(sl, GRAVESTONE.scale(1.15f + 0.35f * ring).delay(5 * ring + i % 3).lifetime(76).fade(0, 6).key(0, pose().up(-3)).key(9, pose().up(0).roll(i % 2 == 0 ? 4 : -5), Ease.OUT_BACK).key(62, pose().roll(0)).key(76, pose().up(-3.2f), Ease.IN), floor(sl, ground.add(way.scale(far))), Spells.yawOf(way.scale(-1)), 0, 0);
            }
        }
        spreading(sl, ROUND_SMOKE.color(tint(200, GRAVE)).width(1.8f).lifetime(30), ground, 1, radius);
        Later.times(sl, 8, 5, 11, i -> { for (int k = 0; k < 3; k++) ParticleShapes.spawn(sl, k == 0 ? tinted(GHOST, 190, SOUL).size(0.3f) : tinted(MOTE, 230, GRAVE), floor(sl, ground.add(about(sl.getRandom(), 14))).add(0, 0.3, 0), new Vec3(0, 0.05, 0)); });
    }

    /** Great swords fall out of the sky and stand in the ground, burning. */
    private static void criesWar(ServerLevel sl, Vec3 ground, double radius) {
        RandomSource random = sl.getRandom();
        for (int i = 0; i < 15; i++) {
            double far = 4 + (Math.min(radius, 24) - 4) * i / 15;
            Vec3 end = floor(sl, ground.add(out(0.382 * i).scale(far)));
            int delay = i + random.nextInt(3);
            ParticleShapes.model(sl, WAR_SWORD.scale(0.9f + 0.06f * i).delay(delay).lifetime(72).fade(2, 8).key(0, pose().up(15).pitch(random.nextInt(16) - 8).roll(random.nextInt(20) - 10)).key(8, pose().up(-0.7f), Ease.IN).key(10, pose().up(-0.55f)).key(60, pose().up(-0.7f)).key(72, pose().up(-3.4f), Ease.IN), end, random.nextInt(360), 0, 0);
            Later.run(sl, delay + 8, () -> {
                ParticleShapes.burst(sl, EMBER, end.add(0, 0.2, 0), 5, 0.1, 0.26);
                ParticleShapes.spawn(sl, FIRE.size(0.5f), end.add(0, 0.2, 0), new Vec3(0, 0.05, 0));
                spreading(sl, ROUND_SMOKE.color(tint(200, DUST)).width(0.6f).lifetime(10), end, 0.3, 2.2);
            });
        }
        spreading(sl, ROUND_TORN.color(tint(230, 0xFF7A3A)).width(1.4f).lifetime(18), ground, 1, radius);
    }

    /** A door as high as a house opens behind them, and smaller ones hang open in the sky. */
    private static void criesStars(ServerLevel sl, Vec3 ground, float yaw) {
        Vec3 ahead = Vec3.directionFromRotation(0, yaw);
        ParticleShapes.model(sl, STAR_DOOR.scale(2.6f).lifetime(96).fade(2, 12).key(0, pose().frame(0).up(-8)).key(16, pose().up(0), Ease.OUT_BACK).key(22, pose().frame(0)).key(36, pose().frame(2), Ease.OUT).key(76, pose().frame(1.95f)).key(96, pose().frame(0).up(-3), Ease.IN), ground.subtract(ahead.scale(4.5)), yaw, 0, 0);
        shine(sl, ground.subtract(ahead.scale(3.8)).add(0, 4, 0), NIGHT, 8, 70, 22);
        for (int i = 0; i < 6; i++) {
            Vec3 way = out(i / 6.0 + 0.05);
            ParticleShapes.model(sl, STAR_DOOR.scale(1.3f).delay(14 + 3 * i).lifetime(66).fade(4, 10).key(0, pose().pitch(90).frame(0).scale(0.3f)).key(9, pose().scale(1), Ease.OUT_BACK).key(18, pose().frame(2), Ease.OUT).key(54, pose().frame(1.9f)).key(66, pose().frame(0).scale(0.5f), Ease.IN), ground.add(way.scale(9 + 3 * (i % 2))).add(0, SKY - 3 + i % 3, 0), Spells.yawOf(way), 0, 0);
        }
        Later.times(sl, 20, 3, 22, i -> { for (int k = 0; k < 4; k++) ParticleShapes.spawn(sl, STAR.size(0.22f).lifetime(30, 14), ground.add(about(sl.getRandom(), 15)).add(0, 4 + 7 * sl.getRandom().nextDouble(), 0), new Vec3(0, -0.12, 0)); });
    }

    /** The wheel of fate stands over them and turns back; its marks run back over the ground, and everything flies inward. */
    private static void criesFate(ServerLevel sl, Vec3 ground, double radius) {
        float wide = (float) Math.min(radius, 24) / 3;
        ParticleShapes.model(sl, FATE_RING.color(tint(235, 0xFFDC7A)).scale(wide, 1, wide).lifetime(78).fade(6, 16).key(0, pose().scale(1)).key(78, pose().scale(0.16f), Ease.IN).during(0, 78, pose().spin(-560), Ease.IN_OUT), ground.add(0, 0.1, 0), 0, 0, 0);
        facing(sl, GODS.get("fate").body().scale(4.6f).lifetime(80).fade(4, 14).key(0, pose().scale(0.2f)).key(12, pose().scale(1), Ease.OUT_BACK).key(18, pose().roll(16), Ease.OUT).key(66, pose().roll(-700), Ease.IN_OUT).key(80, pose().roll(-716), Ease.OUT), ground.add(0, 8.5, 0));
        facing(sl, FATE_RING.pivot(8, 0, 8).color(tint(190, 0xFFDC7A)).scale(1.75f, 1, 1.75f).lifetime(78).fade(8, 14).key(0, pose().pitch(-90)).during(0, 78, pose().spin(420), Ease.IN_OUT), ground.add(0, 8.5, 0));
        Later.times(sl, 4, 3, 20, i -> {
            Vec3 start = ground.add(out(0.23 * i).scale(12 + 4 * sl.getRandom().nextDouble())).add(0, 0.5 + 3 * sl.getRandom().nextDouble(), 0), way = ground.add(0, 1, 0).subtract(start);
            ParticleShapes.slashBetween(sl, (i % 3 == 0 ? THREAD : WIND).color(tint(220, i % 3 == 0 ? BLOOD : 0xFFDC7A)).width(i % 3 == 0 ? 0.35f : 1.1f).lifetime(14).sweep(8), start, start.add(way.scale(0.6)).add(way.cross(Spells.UP).scale(0.3)));
            ParticleShapes.spawn(sl, tinted(MOTE, 230, 0xFFDC7A).gravity(0), start, way.scale(0.07));
        });
    }

    /** A great pale mask bends over them out of the dark and weeps; its tears fall as rain. */
    private static void criesMind(ServerLevel sl, Vec3 ground) {
        Vec3 sky = ground.add(0, 9, 0);
        facing(sl, HALO.color(tint(235, 0x1E1A3A)).scale(9).lifetime(104).fade(8, 24).key(0, pose().scale(0.4f)).key(16, pose().scale(1), Ease.OUT), sky.add(0, 0.5, 0));
        facing(sl, MASK.scale(4.4f).lifetime(104).fade(12, 20).key(0, pose().up(3.4f).pitch(-18).scale(0.8f)).key(26, pose().up(0).pitch(10).scale(1), Ease.OUT).key(60, pose().pitch(14).roll(3), Ease.IN_OUT).key(104, pose().pitch(8).roll(-2).up(0.8f), Ease.IN_OUT), sky);
        Later.times(sl, 18, 4, 18, i -> {
            Vec3 end = floor(sl, ground.add(about(sl.getRandom(), 11)));
            ParticleShapes.model(sl, DEW_DROPS.color(tint(235, TEARS)).scale(1.5f, 2.1f, 1.5f).lifetime(13).fade(2, 1).key(0, pose().up(7)).key(13, pose().up(0.5f), Ease.IN), end, sl.getRandom().nextInt(360), 0, 0);
            ParticleShapes.model(sl, RIPPLE.color(tint(190, TEARS)).scale(2.8f).delay(12).lifetime(18).fade(0, 12).key(0, pose().pitch(90).scale(0.15f)).key(18, pose().scale(1), Ease.OUT), end.add(0, 0.08, 0), 0, 0, 0);
        });
    }

    /** And the world does as it says, to one. */
    static void cryTakes(LivingEntity caster, LivingEntity target, ServerLevel sl, String nature) {
        Vec3 at = chest(target), ground = target.position();
        float w = wide(target), size = Math.max(tall(target), 0.8f * w);
        switch (nature) {
            case "sun" -> {
                ParticleShapes.modelOn(sl, SUN_FLAMES.unseenByWearer().scale(1.05f * w, 1.15f * tall(target), 1.05f * w).lifetime(22).fade(2, 9).key(0, pose().scale(0.4f)).key(5, pose().scale(1), Ease.OUT_BACK).key(22, pose().spin(30)), target, Vec3.ZERO, 0, 0, 0);
                ParticleShapes.slashBetween(sl, RAY.color(tint(220, NOON)).width(1.4f).lifetime(14).sweep(3), at.add(1.5, 11, 1), ground.add(0, target.getBbHeight() + 0.12, 0));
                ParticleShapes.burst(sl, FIRE, at, 4, 0.04, 0.12);
                inCorners(target, HALO.color(tint(170, NOON)).scale(0.6f), 0.85f, -0.5f, 18);
            }
            case "storm" -> {
                bolt(sl, ground, 1, target);
                ParticleShapes.burst(sl, tinted(CLEAR, 255, BOLT), at, 8, 0.1, 0.28);
            }
            case "winter" -> {
                float around = squat(target) ? 1.35f * w : w;
                ParticleShapes.modelOn(sl, ICE_SHUT.scale(around, 0.95f * tall(target), around).unseenByWearer().lifetime(82).key(0, pose().frame(0)).key(5, pose().frame(2), Ease.OUT_BACK).key(76, pose().frame(1.95f)).key(82, pose().frame(1.2f).up(-0.4f), Ease.IN), target, Vec3.ZERO, sl.getRandom().nextInt(360), 0, 0);
                ParticleShapes.burst(sl, FLAKE, at, 10, 0.05, 0.16);
                Later.run(sl, 78, () -> ParticleShapes.burst(sl, tinted(CLEAR, 255, FROST), chest(target), 14, 0.08, 0.24));
                inCorners(target, ICE_SPIKES.key(0, pose().frame(2)).scale(0.2f), 0.95f, -0.85f, 70);
            }
            case "night" -> {
                float sign = 0.42f * signSize(target);
                showOn(sl, target, GODS.get("night").body().scale(sign).lifetime(100).fade(6, 12).key(0, pose().up(0.8f).roll(-20)).key(14, pose().up(0).roll(0), Ease.OUT).key(40, pose().roll(9), Ease.IN_OUT).key(70, pose().roll(-6), Ease.IN_OUT).key(100, pose().roll(5), Ease.IN_OUT), over(target, 0.5));
                Later.times(sl, 6, 12, 8, i -> ParticleShapes.spawn(sl, STAR, target.position().add(0, target.getBbHeight() + 0.5, 0).add(SpellFx.jitter(0.4)), new Vec3(0, 0.03, 0)));
                ParticleShapes.burst(sl, tinted(PUFF, 200, 0x14123A), at, 5, 0.02, 0.06);
                inCorners(target, HALO.color(tint(210, 0x0C0A26)).scale(0.8f), 0.9f, 0.45f, 90);
            }
            case "grave" -> {
                Vec3 back = Spells.flatLook(target).scale(-(target.getBbWidth() * 0.5 + 0.55));
                ParticleShapes.model(sl, GRAVESTONE.scale(1.1f * size).lifetime(56).fade(0, 6).key(0, pose().up(-1.8f * size)).key(8, pose().up(0).roll(-4), Ease.OUT_BACK).key(44, pose().roll(-2)).key(56, pose().up(-1.9f * size), Ease.IN), floor(sl, ground.add(back)), target.getYRot(), 0, 0);
                clawRing(sl, ground, 0.6 * size, 0.6f * size, 5, 26, 2);
                shine(sl, at, GRAVE, 2.2f * size, 26, 2);
                if (!target.isAlive()) soul(sl, ground, target.getYRot(), 38);
                else drawn(sl, at, caster, GRAVE, 4, 0.26f, 14);
            }
            case "war" -> {                                                                                           // what was theirs turns in the air and comes down on them
                Vec3 front = Spells.flatLook(target).scale(0.3);
                ParticleShapes.modelOn(sl, WAR_SWORD.unseenByWearer().scale(0.5f * size).lifetime(22).fade(1, 7).key(0, pose().up(1.1f * size).pitch(180).forward(0.8f)).key(8, pose().up(2.3f * size).pitch(0).forward(0).spin(180), Ease.OUT_BACK).key(11, pose().up(2.5f * size)).key(14, pose().up(0.35f * size), Ease.IN).key(22, pose().up(0.4f * size)), target, front, target.getYRot(), 0, 0);
                Later.run(sl, 13, () -> {
                    facing(sl, BLOW.color(tint(235, 0xFF9A5A)).scale(1.5f * size).lifetime(8).fade(0, 4).key(0, pose().scale(0.4f)).key(4, pose().scale(1), Ease.OUT), chest(target));
                    ParticleShapes.burst(sl, EMBER, chest(target), 10, 0.1, 0.26);
                });
            }
            case "stars" -> {                                                                                         // a door under them, and one in the sky they fall out of
                float door = 1.05f * Math.max(1, w);
                ParticleShapes.model(sl, STAR_DOOR.scale(door).lifetime(26).fade(2, 6).key(0, pose().pitch(-90).forward(0).up(0).frame(0)).key(6, pose().frame(2), Ease.OUT).key(16, pose().frame(1.9f)).key(22, pose().frame(0), Ease.IN), ground.add(0, 0.12, 0).add(Spells.flatLook(target).scale(1.6 * door)), target.getYRot(), 0, 0);
                ParticleShapes.model(sl, STAR_DOOR.scale(door).delay(4).lifetime(40).fade(3, 8).key(0, pose().pitch(90).frame(0).scale(0.4f)).key(6, pose().scale(1).frame(1), Ease.OUT_BACK).key(12, pose().frame(2), Ease.OUT).key(32, pose().frame(0), Ease.IN), ground.add(0, 11, 0).subtract(Spells.flatLook(target).scale(1.6 * door)), target.getYRot(), 0, 0);
                ParticleShapes.burst(sl, STAR, at, 12, 0.06, 0.24);
                for (int i = 0; i < 5; i++) ParticleShapes.spawn(sl, STAR.size(0.2f).lifetime(26, 10), ground.add(about(sl.getRandom(), 1)).add(0, 10, 0), new Vec3(0, -0.34, 0));
            }
            case "fate" -> {
                worn(sl, target, fitted(FATE_THREAD, target, 1.05f).lifetime(32).fade(3, 9).key(0, pose().scale(1.25f)).key(32, pose().scale(0.85f), Ease.IN).during(0, 32, pose().spin(-660), Ease.IN_OUT), 0);
                ParticleShapes.model(sl, FATE_RING.color(tint(230, 0xFFDC7A)).scale(0.62f * w).lifetime(34).fade(3, 12).key(0, pose().scale(1.3f)).key(34, pose().scale(0.9f)).during(0, 34, pose().spin(-300), Ease.IN_OUT), ground.add(0, 0.08, 0), 0, 0, 0);
                for (int i = 0; i < 6; i++) {
                    Vec3 start = at.add(out(i / 6.0).scale(1.8));
                    ParticleShapes.spawn(sl, tinted(MOTE, 240, 0xFFDC7A).gravity(0), start, at.subtract(start).scale(0.1));
                }
                inCorners(target, GODS.get("fate").body().scale(0.24f).during(0, 26, pose().roll(-240), Ease.IN_OUT), 0.95f, -0.55f, 26);
            }
            default -> {
                float mask = 0.4f * signSize(target);
                worn(sl, target, MASK.scale(mask).lifetime(118).fade(6, 12).key(0, pose().forward(headAhead(target) + target.getBbWidth() * 0.5f + 0.7f).up(0.3f).alpha(0)).key(10, pose().forward(headAhead(target) + target.getBbWidth() * 0.5f + 0.12f).up(0).alpha(1), Ease.IN).key(50, pose().pitch(9), Ease.IN_OUT).key(118, pose().pitch(14), Ease.IN_OUT), target.getEyeHeight() + (squat(target) ? 0.14 : 0));
                Later.times(sl, 12, 9, 11, i -> { if (target.isAlive() && target.level() == sl) ParticleShapes.spawn(sl, tinted(DROP, 235, TEARS), target.getEyePosition().add(Spells.flatLook(target).scale(headAhead(target) + target.getBbWidth() * 0.5 + 0.2)).add(SpellFx.jitter(0.12)), Vec3.ZERO); });
                inCorners(target, DEW_DROPS.color(tint(200, TEARS)).scale(0.22f), 0.8f, 0.1f, 40);
                inCorners(target, HALO.color(tint(150, 0x5E72A8)).scale(0.6f), 0.95f, -0.5f, 100);
            }
        }
        play(sl, at, "cry_takes_" + nature, 0.9f, 1);
    }

    // =========================
    // Passives
    // =========================

    /** A curse is shed like a skin: it stands behind them for a moment, thin as paper, and sinks down. */
    static void shed(LivingEntity one, ServerLevel sl) {
        float w = 0.98f * wide(one), h = Math.max(0.96f * tall(one), 0.6f * w);
        ModelFx skin = SHED_SKIN.scale(w, h, w);
        forOthers(sl, one, skin.lifetime(70).fade(0, 22).key(0, pose().frame(0).scale(1.03f)).key(6, pose().frame(0.5f).scale(1.1f).forward(-0.1f), Ease.OUT).key(16, pose().frame(1.2f).forward(-0.45f * w)).key(30, pose().frame(3).forward(-0.6f * w), Ease.IN).key(70, pose().frame(2.95f)), one.position(), Spells.flatLook(one));
        if (one instanceof ServerPlayer own)                                                                      // they find it when they turn round
            ParticleShapes.modelFor(own, skin.delay(16).lifetime(54).fade(8, 22).key(0, pose().frame(1.2f).forward(-0.95f * w)).key(14, pose().frame(3).forward(-1.15f * w), Ease.IN).key(54, pose().frame(2.95f)), one.position(), one.getYRot(), 0, 0);
        worn(sl, one, fitted(RIBBON.color(tint(200, LIGHT)), one, 1).lifetime(24).fade(3, 9).key(0, pose().up(-0.6f)).key(24, pose().up(0.4f).spin(260), Ease.OUT), 0);
        ParticleShapes.burst(sl, ASH, chest(one), 8, 0.04, 0.12);
        petals(sl, one.position().add(0, 0.4, 0), EGGSHELL, 5, 0.1);
        lightInView(one, 20);
        play(sl, chest(one), "shed", 0.8f, 1);
    }

    /** A killing blow took the child instead: a figure of twigs falls apart where they fell, and they stand where the child stood. */
    static void carriedOn(LivingEntity one, ServerLevel sl, Vec3 fell, Vec3 child) {
        Vec3 there = floor(sl, fell), here = floor(sl, child);
        ParticleShapes.model(sl, TWIG_CHILD.scale(1.15f).lifetime(66).fade(1, 16).key(0, pose().frame(0).scale(0.7f)).key(5, pose().scale(1), Ease.OUT_BACK).key(16, pose().roll(-3)).key(26, pose().frame(1.7f).roll(4), Ease.IN).key(31, pose().frame(2), Ease.OUT), there, one.getYRot(), 0, 0);
        birthLight(sl, there.add(0, 0.8, 0), 1.6f, 20, 0);
        Later.run(sl, 20, () -> {
            leaves(sl, there.add(0, 0.6, 0), 9, 0.12);
            ParticleShapes.burst(sl, TWIG, there.add(0, 0.5, 0), 5, 0.06, 0.16);
        });
        if (there.distanceToSqr(here) < 64 * 64) {
            thread(sl, there.add(0, 1, 0), here.add(0, 1, 0), BLOOD, 0.4f, 24);
            streak(sl, there.add(0, 1, 0), here.subtract(there), LIGHT, 0.4f, 16, 1.2);
        }
        clawRing(sl, here, 1.1, 1, 8, 34, 0);
        birthLight(sl, here.add(0, 1, 0), 3, 34, 3);
        spreading(sl, ROUND_LEAVES.color(0xFFFFFFFF).width(0.6f).delay(2).lifetime(22), here, 0.4, 3.4);
        petals(sl, here.add(0, 1.2, 0), LIGHT, 10, 0.16);
        lightInView(one, 34);
        play(sl, there.add(0, 0.8, 0), "carried_on", 1, 0.9f);
        play(sl, here.add(0, 1, 0), "carried_on", 1.1f, 1.05f);
    }
}
