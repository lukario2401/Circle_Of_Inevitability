package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.lukario.circleofinevitability.status.GiantForm;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLawFx.*;

/**
 * Looks and sounds of keys 4 and 5 and the Mythical Forms of the Second Law Pathway. The abilities only call these. What every
 * part of the Pathway shares (motes, clouds, how something is worn) is in SecondLawFx; the models are drawn by
 * tools/model_gen/second_law (models_higher.py, forms_higher.py). /secondlawfxhigher shows them all (SecondLawFxHigherPreview).
 *
 * A Mythical Form breathes and walks: its models have seven frames (0 and 1 breathing, 2 to 6 one round of its walk), and Worn
 * below plays them by what its wearer does, in long pieces that begin where the last one ended.
 */
final class SecondLawFxHigher {

    // =========================
    // Colors (0xAARRGGBB)
    // =========================
    static final int WATER = 0xFFBFD8DC, WATER_DARK = 0xFF7FA5B4, SURE = 0xFFB8901F, SURE_LIGHT = 0xFFF0D060, DEATH = 0xFF16301F, DEATH_LIGHT = 0xFF63B06E;

    // =========================
    // Particles
    // =========================
    private static final ParticleFx DARK_GERM = GERM.color(0xFF3D4763).endColor(0x002A3144);
    private static final ParticleFx WATER_DROP = DROP.color(0xE0D5EAEC).endColor(0x607FA5B4).size(0.1f).endSize(0.07f).gravity(0.12f).lifetime(46, 14).friction(0.93f);
    private static final ParticleFx OLD_DUST = DUST_PUFF.size(0.45f).endSize(1.1f).lifetime(44, 18);
    private static final ParticleFx SPARK_DEATH = GERM.color(DEATH_LIGHT).endColor(0x0016301F).glow().size(0.1f).gravity(0).lifetime(14, 8);
    private static final ParticleFx SPARK_SURE = GERM.color(0xFFFFE9A0).endColor(0x00B8901F).glow().size(0.1f).gravity(0).lifetime(14, 8);

    // =========================
    // Lines
    // =========================
    private static final SlashFx DARK_STRING = STRING.color(0xD02A3144).core(0xB07C89A8).width(0.08f);
    private static final SlashFx YEARS = STRING.color(0xA0B5AB97).core(0x80E9E0C8).width(0.3f).lifetime(16).sweep(8);

    // =========================
    // Models
    // =========================
    private static final ModelFx BANK = higher("bank").frames(4).smooth().seeThrough(), SINKING = higher("sinking").frames(3).smooth();
    private static final ModelFx CORONA = higher("corona").pivot(8, 8, 8).frames(3).smooth(), HELIX = higher("helix").frames(4).smooth();
    private static final ModelFx ZERO = higher("zero").pivot(8, 8, 8).frames(2).smooth().seeThrough(), AILMENT = higher("ailment").pivot(8, 8, 8);
    private static final ModelFx ROT_FILM = higher("rot_film").frames(5).seeThrough(), ROT_FILM_BEAST = higher("rot_film_beast").frames(5).seeThrough();
    private static final ModelFx ROT_GROWTH = higher("rot_growth").frames(4).smooth().seeThrough(), ROT_GROWTH_BEAST = higher("rot_growth_beast").frames(4).smooth().seeThrough();
    private static final ModelFx BLOAT = higher("bloat").frames(4).smooth().seeThrough();
    private static final ModelFx SWARM = higher("swarm").frames(5).smooth().seeThrough(), GROWING = higher("growing").frames(5).smooth();
    private static final ModelFx COCOON = higher("cocoon").frames(5).smooth().seeThrough(), HOLE = higher("hole").frames(2).smooth(), POD = higher("pod").pivot(8, 8, 8).frames(2).smooth().seeThrough();
    private static final ModelFx LANCE_DEATH = higher("lance_black").pivot(8, 8, 8).unshaded().seeThrough(), LANCE_SURE = higher("lance_yellow").pivot(8, 8, 8).unshaded().seeThrough();
    private static final ModelFx SIGN_BODY = higher("sign_body").pivot(8, 8, 8), SIGN_POD = higher("sign_pod").pivot(8, 8, 8).seeThrough();
    private static final ModelFx HOURGLASS = solid("hourglass").pivot(8, 8, 8).seeThrough();

    // The Mythical Forms. The bodies are lit by the world, so that at night only what glows is bright.
    private static final ModelFx SWOLLEN = form("swollen"), SWOLLEN_LEFT = form("swollen_left"), SWOLLEN_SORES = form("swollen_sores").glow().unshaded().seeThrough();
    private static final ModelFx GROWN_HAND = form("grown_hand"), GROWN_HAND_SKIN = form("grown_hand_skin").glow().seeThrough();
    private static final ModelFx TIME_GIANT = form("time_giant").glow().seeThrough(), TIME_WATER = form("time_giant_water").glow().unshaded().seeThrough();
    private static final ModelFx GOD = form("god_of_decay").seeThrough();
    private static final ModelFx TIME_FLOOR = higher("time_floor").unshaded().seeThrough(), GOD_FLOOR = higher("god_floor").seeThrough();

    private static ModelFx higher(String name) {
        return ModelFx.of("second_law/higher/" + name).glow();
    }

    private static ModelFx form(String name) {
        return ModelFx.of("second_law/higher/" + name).frames(FRAMES).smooth();
    }

    private static final String ZERO_TAG = "sl_zero", ROT_TAG = "sl_rot_away", SWARM_TAG = "sl_swarm", MARK_TAG = "sl_body_mark_", FORM_TAG = "sl_form", FORM_GROUND_TAG = "sl_form_ground";

    /** Who is Patient Zero, and who rots away: a number that ends the older loop when it changes. */
    private static final Map<UUID, Integer> ZEROS = new HashMap<>(), ROTTING_AWAY = new HashMap<>();
    /** When a sore, or the years, were last shown on someone, so that a storm of blows does not cover them. */
    private static final Map<UUID, Long> STRUCK = new HashMap<>();
    private static final Map<UUID, Worn> WORN = new HashMap<>();
    private static int runs;

    private SecondLawFxHigher() {}

    // =========================
    // Shared pieces
    // =========================

    private static boolean here(ServerLevel sl, LivingEntity one) {
        return one.isAlive() && !one.isRemoved() && one.level() == sl;
    }

    private static float anyYaw(ServerLevel sl) {
        return sl.getRandom().nextFloat() * 360;
    }

    /** A swarm in this one's shape and size, not yet moving. */
    private static ModelFx swarmOf(LivingEntity one) {
        return SWARM.scale(0.95f * tall(one));
    }

    /** A puff that this one does not see: it would hang before their eyes. */
    private static void puffBut(ServerLevel sl, @Nullable LivingEntity not, ModelFx cloud, Vec3 at, float size, float rise, int ticks) {
        ModelFx puff = cloud.scale(size).lifetime(ticks).fade(0, ticks * 2 / 3).spin(2f).key(0, ModelFx.pose().scale(0.35f)).key(ticks, ModelFx.pose().scale(1f).up(rise), ModelFx.Ease.OUT);
        for (ServerPlayer viewer : sl.players()) if (viewer != not) ParticleShapes.modelFor(viewer, puff, at, anyYaw(sl), 0, 0);
    }

    /** What stood at 'feet' comes apart into motes, which rise and are gone. */
    private static void scatters(ServerLevel sl, Vec3 feet, float yaw, float size, int ticks) {
        ParticleShapes.model(sl, SWARM.scale(size).lifetime(ticks).fade(0, ticks / 2).key(0, ModelFx.pose().frame(0))
                .key(ticks, ModelFx.pose().frame(2).up(0.6f), ModelFx.Ease.OUT), feet, yaw, 0, 0);
        ParticleShapes.burst(sl, GERM, feet.add(0, 0.9 * size, 0), 14, 0.03, 0.13);
        ParticleShapes.burst(sl, DARK_GERM, feet.add(0, 0.9 * size, 0), 10, 0.02, 0.1);
    }

    /** The other way round: out of the air into a body. */
    private static void gathers(ServerLevel sl, Vec3 feet, float yaw, float size, int ticks) {
        ParticleShapes.model(sl, SWARM.scale(size).lifetime(ticks + 5).fade(3, 5).key(0, ModelFx.pose().frame(2))
                .key(ticks, ModelFx.pose().frame(0), ModelFx.Ease.IN), feet, yaw, 0, 0);
        ParticleShapes.sphere(sl, GERM, feet.add(0, 0.9 * size, 0), 1.6 * size, 14);
    }

    /** A model goes from a place into someone in an arc and arrives after 'ticks', however they move. */
    private static void goesTo(ServerLevel sl, ModelFx model, Vec3 from, LivingEntity to, int delay, int ticks, float arc) {
        Vec3 end = chest(to), way = end.subtract(from);
        float length = (float) way.multiply(1, 0, 1).length(), climb = (float) way.y;
        ParticleShapes.modelOn(sl, model.delay(delay).lifetime(ticks + 2).fade(1, 2).spin(12f)
                .key(0, ModelFx.pose().forward(-length)).key(ticks, ModelFx.pose().forward(0), ModelFx.Ease.IN_OUT)
                .during(0, 0, ModelFx.pose().up(-climb)).during(0, ticks / 2, ModelFx.pose().up(-climb / 2 + arc), ModelFx.Ease.OUT)
                .during(ticks / 2, ticks, ModelFx.pose().up(0), ModelFx.Ease.IN), to, end.subtract(to.position()), Spells.yawOf(way), 0, 0);
    }

    /** The place of the open hand held up by a caster who gives a sign. */
    private static Vec3 raisedHand(LivingEntity caster) {
        Vec3 look = Spells.flatLook(caster), right = new Vec3(-look.z, 0, look.x);
        return caster.position().add(right.scale(0.42 * tall(caster))).add(look.scale(0.25)).add(0, caster.getBbHeight() * 1.12, 0);
    }

    // =========================
    // Key 4: Disease
    // =========================

    /** A front of pathogens is at most this many pieces, and rolls this far in one go. */
    private static final int MOST_BANKS = 36;
    private static final double MOST_BREATH = 40;

    /** A breath of pathogens rolls out over the ground from here. */
    static void release(ServerLevel sl, LivingEntity caster, Vec3 at, double radius) {
        Vec3 ground = Spells.groundAt(caster, sl, at.add(0, 0.2, 0));
        int ticks = 14 + (int) Math.min(34, radius * 0.75);
        float size = (float) Mth.clamp(radius / 9, 0.8, 3.0);
        int count = Mth.clamp((int) (Math.TAU * radius / (1.7 * size)), 10, MOST_BANKS);
        Vec3 lips = mouth(caster), way = at.subtract(lips);
        boolean here = here(sl, caster), self = here && at.distanceToSqr(caster.position()) <= 9;
        if (self) ParticleShapes.sphere(sl, GERM, lips, 0.4, 12);
        else if (here && way.length() < MOST_BREATH && way.normalize().dot(caster.getLookAngle()) > 0.8) {      // breathed out, and it falls where they look (not when a Patient Zero bursts far away)
            ParticleShapes.cone(sl, GERM, lips, way, 22, 16, 0.2, 0.5);
            ParticleShapes.slashBetween(sl, STRING.width(0.5f).color(0x70B7C23A).core(0x50F0F4B0).lifetime(14).sweep(6), lips, ground.add(0, 0.4, 0));
        }
        LivingEntity inside = self ? caster : null;
        puffBut(sl, inside, CLOUD, ground.add(0, 0.7, 0), 2.2f * Math.min(2, size), 0.5f, 26);
        puffBut(sl, inside, CLOUD_DARK, ground.add(0, 0.5, 0), 1.5f * Math.min(2, size), 1.1f, 32);
        for (int i = 0; i < count; i++) {
            float yaw = i * 360f / count;
            Vec3 out = Vec3.directionFromRotation(0, yaw), end = Spells.groundNear(caster, sl, ground.add(out.scale(radius * 0.94)), 5);
            float down = end == null ? 0 : (float) (end.y - ground.y), k = size * (0.85f + 0.3f * sl.getRandom().nextFloat());
            ModelFx front = BANK.scale(k).lifetime(ticks + 9).fade(2, 13).key(0, ModelFx.pose().forward((float) radius * 0.08f).scale(0.35f).frame(0).up(0));
            for (int step = 1; step <= 4; step++) {                                              // it rolls over and over on its way
                float part = step / 4f, far = 1 - (1 - part) * (1 - part);
                front = front.key(ticks * step / 4, ModelFx.pose().forward((float) radius * (0.08f + 0.86f * far)).up(down * far).scale(0.35f + 0.65f * Math.min(1, part * 1.4f)).frame(step % 2 == 0 ? 0 : 3));
            }
            ParticleShapes.model(sl, front.key(ticks + 9, ModelFx.pose().scale(0.8f)), ground.add(0, 0.03, 0), yaw, 0, 0);
        }
        Later.times(sl, 3, Math.max(3, ticks / 4), 4, i -> ParticleShapes.ring(sl, i % 2 == 0 ? GERM : DARK_GERM, ground.add(0, 0.5 + 0.2 * i, 0), radius * (0.2 + 0.24 * i), 10 + (int) Math.min(26, radius * 1.4), 0.05));
        sound(sl, ground, "sneeze_spit", 1.4f, 0.55f);
        sound(sl, ground, "flies", (float) Math.min(3, 1 + radius / 16), 0.8f);
    }

    /** Every sick one goes quiet: motes sink into them and vanish. */
    static void letItSleep(ServerLevel sl, LivingEntity caster, List<LivingEntity> sick, int ticks) {
        SpellFx.closingRing(sl, caster.position(), 7, 0x90B7C23A, 24, 0);
        ParticleShapes.modelOn(sl, solid("eye").pivot(8, 8, 8).frames(2).smooth().scale(0.62f * signSize(caster)).lifetime(44).fade(5, 10)     // an eye over the caster falls shut
                .key(0, ModelFx.pose().frame(0)).key(10, ModelFx.pose().frame(0)).key(26, ModelFx.pose().frame(1), ModelFx.Ease.IN_OUT).key(44, ModelFx.pose().up(-0.25f), ModelFx.Ease.IN),
                caster, over(caster, 0.55), caster.getYRot(), 0, 0);
        for (LivingEntity one : sick) {
            if (!here(sl, one)) continue;
            ParticleShapes.modelOn(sl, SINKING.scale(0.9f * wide(one), 0.95f * tall(one), 0.9f * wide(one)).lifetime(34).fade(4, 3)
                    .key(0, ModelFx.pose().frame(0)).key(20, ModelFx.pose().frame(1), ModelFx.Ease.IN_OUT).key(34, ModelFx.pose().frame(2), ModelFx.Ease.IN), one, Vec3.ZERO, anyYaw(sl), 0, 0);
        }
        Later.run(sl, 20, () -> sound(sl, caster.position(), "sick", 0.5f, 0.6f));
        sound(sl, caster.position(), "flies", 0.5f, 0.65f);
    }

    /** The tick at which the hand closes and all of them break out. */
    private static final int OUTBREAK_STRIKES = 5;

    /** One gesture, and they all fall at once. */
    static void outbreak(ServerLevel sl, LivingEntity caster, List<LivingEntity> sick) {
        Vec3 hand = raisedHand(caster);
        ParticleShapes.model(sl, CORONA.scale(0.55f * tall(caster)).lifetime(16).fade(1, 4).spin(9f).key(0, ModelFx.pose().frame(0).scale(0.4f))        // held up, and crushed
                .key(OUTBREAK_STRIKES, ModelFx.pose().frame(1).scale(1f), ModelFx.Ease.OUT_BACK).key(OUTBREAK_STRIKES + 3, ModelFx.pose().scale(0.25f), ModelFx.Ease.IN)
                .key(16, ModelFx.pose().frame(2).scale(1.2f), ModelFx.Ease.OUT), hand, caster.getYRot(), 0, 0);
        SpellFx.shockRing(sl, caster.position(), 10, 0xA0B7C23A, 18, OUTBREAK_STRIKES);
        for (LivingEntity one : sick) {
            if (!here(sl, one)) continue;
            Vec3 at = chest(one);
            ParticleShapes.slashBetween(sl, STRING.width(0.05f).lifetime(OUTBREAK_STRIKES + 3).sweep(OUTBREAK_STRIKES), hand, at);
            float size = Math.max(0.95f * tall(one), 0.8f * wide(one));
            ParticleShapes.modelOn(sl, CORONA.scale(size).delay(OUTBREAK_STRIKES).lifetime(17).fade(0, 6).key(0, ModelFx.pose().frame(0).scale(0.7f))       // what is in it breaks out on every side
                    .key(4, ModelFx.pose().frame(1).scale(1f), ModelFx.Ease.OUT_BACK).key(10, ModelFx.pose().scale(0.94f)).key(17, ModelFx.pose().frame(2).scale(1.25f), ModelFx.Ease.IN),
                    one, at.subtract(one.position()), anyYaw(sl), 0, 0);
            Later.run(sl, OUTBREAK_STRIKES + 1, () -> {
                if (here(sl, one)) ParticleShapes.burst(sl, GERM, chest(one), 5, 0.05, 0.2);
            });
        }
        Later.run(sl, OUTBREAK_STRIKES, () -> {
            sound(sl, caster.position(), "ulcer_burst", 1.6f, 0.6f);
            sound(sl, caster.position(), "crisis", 2.4f, 0.85f);
            int heard = 0;
            for (LivingEntity one : sick) if (heard < 8 && here(sl, one) && one.distanceToSqr(caster) > 64 && heard++ >= 0) sound(sl, one.position(), "crisis", 1f, 1.1f);
        });
    }

    /** The disease changes shape in everyone at once. */
    static void mutate(ServerLevel sl, LivingEntity caster, List<LivingEntity> sick) {
        twists(sl, caster, 0.62f, 0.9f);
        for (LivingEntity one : sick) if (one != caster && here(sl, one)) twists(sl, one, 1f, 0f);
        ParticleShapes.sphere(sl, GERM, chest(caster), 0.9, 16);
        sound(sl, caster.position(), "divide", 1f, 1.5f);
        Later.run(sl, 14, () -> sound(sl, caster.position(), "sick", 1.2f, 1.35f));
    }

    /** Two strands round a body are pulled apart and wound again the other way, with new rungs. */
    private static void twists(ServerLevel sl, LivingEntity one, float size, float ahead) {
        float w = size * 0.95f * wide(one), h = size * one.getBbHeight() / 2f;
        Vec3 lift = ahead > 0 ? Spells.flatLook(one).scale(ahead).add(0, one.getBbHeight() * 0.35, 0) : Vec3.ZERO;
        ParticleShapes.modelOn(sl, HELIX.scale(w, h, w).lifetime(34).fade(3, 4).spin(5f).key(0, ModelFx.pose().frame(0)).key(6, ModelFx.pose().frame(0))
                .key(14, ModelFx.pose().frame(1), ModelFx.Ease.OUT_BACK).key(24, ModelFx.pose().frame(2), ModelFx.Ease.IN_OUT).key(28, ModelFx.pose().frame(2))
                .key(34, ModelFx.pose().frame(ahead > 0 ? 2 : 3), ModelFx.Ease.IN), one, lift, anyYaw(sl), 0, 0);
    }

    /** The worst case there is: seen by everyone for as long as it lasts. */
    static void patientZero(ServerLevel sl, LivingEntity caster, LivingEntity target, int ticks) {
        patientZero(sl, caster, target, ticks, () -> isZero(target));
    }

    /** The same for as long as 'still' says it is one (the preview has no real illness to ask). */
    static void patientZero(ServerLevel sl, LivingEntity caster, LivingEntity target, int ticks, BooleanSupplier still) {
        int run = ++runs, step = 60;
        ZEROS.put(target.getUUID(), run);
        goesTo(sl, CORONA.key(0, ModelFx.pose().frame(1)).scale(0.6f), chest(caster), target, 0, 9, 0.8f);
        ParticleShapes.slashBetween(sl, DARK_STRING.lifetime(14).sweep(8), chest(caster), chest(target));
        Later.run(sl, 9, () -> {
            if (!here(sl, target)) return;
            wear(sl, target, onSkin(target, SORES, SORES_BEAST).lifetime(50).fade(0, 12).key(0, ModelFx.pose().frame(0)).key(9, ModelFx.pose().frame(2), ModelFx.Ease.OUT_BACK).key(40, ModelFx.pose().frame(1)));
            SpellFx.shockRing(sl, target.position(), 5, 0xC0B7C23A, 20, 0);
            ParticleShapes.burst(sl, DARK_GERM, chest(target), 24, 0.06, 0.25);
            puff(sl, CLOUD_DARK, chest(target), 2.2f * wide(target), 0.8f, 30);
            sound(sl, target.position(), "crisis", 2f, 0.6f);
            sound(sl, target.position(), "heartbeat", 1.2f, 0.8f);
        });
        Later.run(sl, 12, () -> Later.repeat(sl, 10, ticks - 12, t -> {
            boolean older = ZEROS.getOrDefault(target.getUUID(), 0) != run;
            boolean over = !here(sl, target) || t > 20 && !still.getAsBoolean();                       // purified: the number falls off it
            if (older || over) {
                if (!older) zeroFalls(sl, target);
                return false;
            }
            if (t % step == 0) wearsZero(sl, target, t == 0, step);
            Vec3 head = target.position().add(over(target, 0.9));
            ParticleShapes.model(sl, CLOUD_DARK.scale(0.75f * signSize(target)).lifetime(70).fade(6, 40).spin(1.5f)                                   // a plume that can be seen from afar
                    .key(0, ModelFx.pose().scale(0.3f)).key(70, ModelFx.pose().up(8.5f).forward(1.2f).scale(1.9f)), head, 30 + t % 40, 0, 0);
            if (t % 20 == 0) ParticleShapes.burst(sl, GERM, chest(target), 4, 0.03, 0.12);
            if (t % 60 == 0) flies(sl, target, 58);
            if (t % 40 == 0) sound(sl, target.position(), "heartbeat", 0.7f, 1.2f);
            return true;
        }, () -> ZEROS.remove(target.getUUID(), run)));
    }

    private static boolean isZero(LivingEntity target) {
        return Cases.of(target).stream().anyMatch(Case::isPatientZero);
    }

    /** The nought over its head, turned to each one who looks, throbbing. */
    private static void wearsZero(ServerLevel sl, LivingEntity target, boolean first, int ticks) {
        ParticleShapes.clearModels(sl, target, ZERO_TAG);
        ModelFx zero = ZERO.scale(0.62f * signSize(target)).lifetime(ticks + 6).fade(0, 0).tag(ZERO_TAG);
        for (int i = 0; i * 10 <= ticks; i++) zero = zero.key(i * 10, ModelFx.pose().frame(i % 2), ModelFx.Ease.IN_OUT);
        if (first) zero = zero.during(0, 0, ModelFx.pose().scale(0.1f)).during(0, 9, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK);
        showOver(sl, target, zero, 0.75);
    }

    private static void zeroFalls(ServerLevel sl, LivingEntity target) {
        ParticleShapes.clearModels(sl, target, ZERO_TAG);
        Vec3 at = target.position().add(over(target, 0.75));
        ParticleShapes.model(sl, ZERO.scale(0.62f * signSize(target)).lifetime(22).fade(0, 8).key(0, ModelFx.pose().frame(1))
                .key(22, ModelFx.pose().up(-1.6f).pitch(80).scale(0.6f), ModelFx.Ease.IN), at, target.yBodyRot, 0, 0);
        ParticleShapes.burst(sl, DARK_GERM, at, 12, 0.03, 0.12);
    }

    /** Threads of sickness are drawn out of the friend and into the caster. */
    static void callItBack(ServerLevel sl, LivingEntity caster, LivingEntity friend, int things) {
        boolean self = caster == friend;
        int count = Mth.clamp(things, 1, 6);
        for (int i = 0; i < count; i++) {
            int delay = i * 5;
            boolean dark = i % 2 == 0;
            float yaw = i * 137f;
            Vec3 out = Vec3.directionFromRotation(0, yaw).scale(1.1);
            if (self) {                                                                          // out of the chest, round, and back into the hand
                ParticleShapes.modelOn(sl, AILMENT.scale(0.6f).delay(delay).lifetime(28).fade(2, 3).spin(11f).key(0, ModelFx.pose().scale(0.2f).forward(0.1f).up(0))
                        .key(12, ModelFx.pose().scale(1f).forward(1.1f).up(0.5f), ModelFx.Ease.OUT).key(28, ModelFx.pose().scale(0.25f).forward(0.2f).up(0.1f), ModelFx.Ease.IN)
                        .during(0, 28, ModelFx.pose().yaw(200)), caster, new Vec3(0, caster.getBbHeight() * 0.6, 0), yaw, 0, 0);
                Later.run(sl, delay + 2, () -> ParticleShapes.slashBetween(sl, DARK_STRING, chest(caster), chest(caster).add(out).add(0, 0.5, 0)));
            } else {
                goesTo(sl, AILMENT.scale(0.7f), chest(friend), caster, delay, 16, 0.5f + 0.25f * (i % 3));
                Later.run(sl, delay, () -> {
                    if (here(sl, friend) && here(sl, caster)) ParticleShapes.slashBetween(sl, (dark ? DARK_STRING : STRING).lifetime(18).sweep(9), chest(friend).add(SpellFx.jitter(0.3)), chest(caster));
                });
            }
        }
        ParticleShapes.burst(sl, DARK_GERM, chest(friend), 6 + 3 * count, 0.02, 0.1);
        int done = (count - 1) * 5 + (self ? 26 : 17);
        Later.run(sl, done, () -> {
            if (!here(sl, caster)) return;
            wear(sl, caster, onSkin(caster, SORES, SORES_BEAST).lifetime(24).fade(2, 8).key(0, ModelFx.pose().frame(0)).key(8, ModelFx.pose().frame(1), ModelFx.Ease.OUT_BACK).key(24, ModelFx.pose().frame(0)));
            ParticleShapes.burst(sl, GERM, chest(caster), 10, 0.02, 0.1);
            sound(sl, caster.position(), "sick", 0.8f, 0.9f);
        });
        sound(sl, friend.position(), "cured", 0.9f, 0.8f);
        sound(sl, friend.position(), "sample", 0.9f, 0.7f);
    }

    // =========================
    // Key 5: Rot Away
    // =========================

    /** It rots alive, worse and worse, for so long. */
    static void rotAway(ServerLevel sl, LivingEntity caster, LivingEntity target, int ticks) {
        int run = ++runs;
        ROTTING_AWAY.put(target.getUUID(), run);
        ParticleShapes.slashBetween(sl, DARK_STRING.width(0.14f).lifetime(14).sweep(7), chest(caster), chest(target));
        goesTo(sl, CLOUD_DARK.scale(0.5f), chest(caster), target, 0, 8, 0.3f);
        ParticleShapes.clearModels(sl, target, ROT_TAG);
        ModelFx film = onSkin(target, ROT_FILM, ROT_FILM_BEAST).delay(7).lifetime(ticks + 4).fade(8, 4).tag(ROT_TAG);
        for (int i = 0; i < 5; i++) film = film.key(i == 0 ? 0 : ticks * i / 5, ModelFx.pose().frame(i)).key(Math.max(1, ticks * (i + 1) / 5 - 1), ModelFx.pose().frame(i));      // (the pictures of its frames do not glide)
        ModelFx growth = onSkin(target, ROT_GROWTH, ROT_GROWTH_BEAST).delay(10).lifetime(ticks + 1).fade(4, 4).tag(ROT_TAG)
                .key(0, ModelFx.pose().frame(0)).key(ticks * 9 / 10, ModelFx.pose().frame(3));
        wear(sl, target, film);
        wear(sl, target, growth);
        sound(sl, target.position(), "rot", 1.2f, 0.8f);
        Later.repeat(sl, 5, ticks, t -> {
            if (!here(sl, target) || ROTTING_AWAY.getOrDefault(target.getUUID(), 0) != run) return false;
            float worse = (float) t / ticks;
            Vec3 at = target.position().add((sl.getRandom().nextDouble() - 0.5) * target.getBbWidth(), target.getBbHeight() * (0.25 + sl.getRandom().nextDouble() * 0.6), (sl.getRandom().nextDouble() - 0.5) * target.getBbWidth());
            ParticleShapes.burst(sl, FLAKE.color(worse > 0.5f ? 0xFF3D4763 : DUST), at, 1 + (int) (worse * 3), 0.01, 0.06);
            if (t % 10 == 0) ParticleShapes.spawn(sl, DROP.color(0xFF3A431C).endColor(0x80222A12), at, SpellFx.jitter(0.03));
            if (t % 60 == 0) flies(sl, target, 58);
            if (t % 20 == 0) {
                puff(sl, worse > 0.4f ? CLOUD_DARK : CLOUD, chest(target), (0.7f + worse) * wide(target), 0.6f, 24);
                sound(sl, target.position(), "rot", 0.45f + 0.6f * worse, 1.15f - 0.45f * worse);
            }
            return true;
        });
    }

    /** Halfway: what it holds falls from its hand. */
    static void rotAwayDrop(ServerLevel sl, LivingEntity target) {
        Vec3 look = Spells.flatLook(target), hand = target.position().add(new Vec3(-look.z, 0, look.x).scale(target.getBbWidth() * 0.62)).add(look.scale(0.2)).add(0, target.getBbHeight() * 0.42, 0);
        ParticleShapes.model(sl, GLOB.scale(0.42f * tall(target)).lifetime(16).fade(0, 3).key(0, ModelFx.pose().pitch(180).scale(0.4f)).key(4, ModelFx.pose().scale(1f))
                .key(16, ModelFx.pose().up((float) (target.getY() - hand.y)).scale(0.7f), ModelFx.Ease.IN), hand, target.yBodyRot, 0, 0);                              // the flesh of the hand gives way
        ParticleShapes.burst(sl, FLAKE, hand, 10, 0.02, 0.1);
        ParticleShapes.burst(sl, DROP, hand, 6, 0.03, 0.12);
        sound(sl, hand, "sneeze_spit", 0.9f, 0.6f);
    }

    /** Over. If it died of it, the body bursts. */
    static void rotAwayEnd(ServerLevel sl, LivingEntity target, boolean died) {
        ROTTING_AWAY.remove(target.getUUID());
        ParticleShapes.clearModels(sl, target, ROT_TAG);
        Vec3 feet = target.position(), middle = chest(target);
        if (!died) {                                                                              // what grew on it dries up and falls off
            if (!here(sl, target)) return;
            wear(sl, target, onSkin(target, ROT_GROWTH, ROT_GROWTH_BEAST).lifetime(22).fade(0, 8).color(0xFFB5AB97).key(0, ModelFx.pose().frame(2)).key(22, ModelFx.pose().frame(0), ModelFx.Ease.IN));
            ParticleShapes.burst(sl, FLAKE, middle, 18, 0.03, 0.12);
            sound(sl, feet, "rot", 0.7f, 1.3f);
            return;
        }
        float w = 0.95f * wide(target), h = target.getBbHeight() / 1.8f;
        ParticleShapes.model(sl, BLOAT.scale(w, h, w).lifetime(64).fade(1, 24).key(0, ModelFx.pose().frame(0)).key(8, ModelFx.pose().frame(1), ModelFx.Ease.IN)
                .key(12, ModelFx.pose().frame(2), ModelFx.Ease.OUT).key(20, ModelFx.pose().frame(3), ModelFx.Ease.OUT_BOUNCE), feet, target.yBodyRot, 0, 0);
        Later.run(sl, 8, () -> {
            puff(sl, CLOUD, middle, 3.2f * w, 0.8f, 28);
            puff(sl, CLOUD_DARK, middle, 2.2f * w, 1.6f, 34);
            ParticleShapes.burst(sl, DROP, middle, 26, 0.15, 0.5);
            ParticleShapes.burst(sl, GERM, middle, 24, 0.08, 0.32);
            sound(sl, middle, "ulcer_burst", 1.7f, 0.6f);
        });
        wave(sl, feet, 5, 8);
        ParticleShapes.model(sl, buzzing(1.1f, 80).delay(10), feet.add(0, 0.8, 0), 0, 0, 0);
    }

    // =========================
    // Key 5: Dissolve
    // =========================

    /** The body comes apart into a drifting cloud (the body itself is hidden by this for so long). */
    static void dissolve(ServerLevel sl, LivingEntity caster, int ticks) {
        formAway(sl, caster, ticks);
        HiddenBody.hide(caster, ticks + 1);
        ParticleShapes.clearModels(sl, caster, SWARM_TAG);
        ModelFx cloud = swarmOf(caster).lifetime(ticks + 2).fade(1, 0).spin(0.8f).tag(SWARM_TAG).key(0, ModelFx.pose().frame(0)).key(4, ModelFx.pose().frame(0)).key(16, ModelFx.pose().frame(2).up(0), ModelFx.Ease.OUT);
        for (int i = 1; 16 + i * 14 <= ticks + 2 && i < 50; i++) cloud = cloud.key(16 + i * 14, ModelFx.pose().frame(new int[]{2, 3, 4, 3}[i % 4]).up(i % 2 == 0 ? -0.2f : 0.05f), ModelFx.Ease.IN_OUT);
        wear(sl, caster, cloud);
        ParticleShapes.burst(sl, GERM, chest(caster), 18, 0.03, 0.14);
        ParticleShapes.burst(sl, DARK_GERM, chest(caster), 18, 0.03, 0.14);
        sound(sl, caster.position(), "dissolve", 1.2f, 1f);
        flies(sl, caster, 60);
    }

    /** Every few ticks while it drifts. */
    static void dissolveDrifts(ServerLevel sl, LivingEntity caster) {
        Vec3 middle = caster.position().add(0, 0.8, 0);
        for (int i = 0; i < 3; i++) ParticleShapes.spawn(sl, i == 0 ? GERM : DARK_GERM, middle.add(SpellFx.jitter(1.1)), SpellFx.jitter(0.02));
        if (caster.tickCount % 3 == 0) {
            ModelFx behind = CLOUD_DARK.scale(0.8f).lifetime(18).fade(2, 14).spin(2f).key(0, ModelFx.pose().scale(0.5f)).key(18, ModelFx.pose().scale(1.1f).up(0.2f), ModelFx.Ease.OUT);
            Vec3 at = middle.subtract(caster.getLookAngle().scale(0.9)).add(SpellFx.jitter(0.4));
            for (ServerPlayer viewer : sl.players()) if (viewer != caster) ParticleShapes.modelFor(viewer, behind, at, anyYaw(sl), 0, 0);                           // never before their own eyes
        }
    }

    /** The cloud gathers into a person again. */
    static void dissolveEnd(ServerLevel sl, LivingEntity caster) {
        ParticleShapes.clearModels(sl, caster, SWARM_TAG);
        Worn worn = WORN.get(caster.getUUID());
        if (worn != null) worn.awayUntil = 0;
        if (caster.level() != sl || !caster.isAlive()) {
            HiddenBody.show(caster);
            return;
        }
        HiddenBody.show(caster);
        HiddenBody.hide(caster, worn == null ? 6 : 30);                                          // in a Mythical Form it is the form that gathers, not the body
        ModelFx back = SWARM.scale(0.95f * tall(caster) * (caster.getBbHeight() < 1 ? 1.8f / Math.max(0.6f, caster.getBbHeight()) : 1));
        wear(sl, caster, back.lifetime(13).fade(0, 5).key(0, ModelFx.pose().frame(2)).key(7, ModelFx.pose().frame(0), ModelFx.Ease.IN));
        ParticleShapes.sphere(sl, GERM, chest(caster), 1.3, 14);
        sound(sl, caster.position(), "dissolve", 1f, 1.4f);
    }

    // =========================
    // Key 5: more than one body
    // =========================

    /** A limb is torn off and grows here, for so many ticks, into a second one. */
    static void divide(ServerLevel sl, LivingEntity caster, Vec3 at, int growTicks) {
        Vec3 look = Spells.flatLook(caster), shoulder = caster.position().add(new Vec3(look.z, 0, -look.x).scale(caster.getBbWidth() * 0.6)).add(0, caster.getBbHeight() * 0.72, 0);
        ParticleShapes.burst(sl, FLAKE.color(0xFF3D4763), shoulder, 12, 0.04, 0.16);
        ParticleShapes.burst(sl, DUST_PUFF, shoulder, 4, 0.01, 0.05);
        int thrown = Math.min(6, growTicks / 4), rest = growTicks - thrown;
        Vec3 way = shoulder.subtract(at);
        float yaw = caster.getYRot(), k = 0.95f * tall(caster);
        Vec3 flat = Spells.flatLook(caster);
        float ahead = (float) way.dot(flat), side = (float) way.dot(new Vec3(-flat.z, 0, flat.x));
        ParticleShapes.model(sl, GROWING.scale(k).lifetime(growTicks + 4).fade(0, 4)
                .during(0, 0, ModelFx.pose().move(ahead, (float) way.y, side)).during(0, thrown, ModelFx.pose().move(0, 0, 0), ModelFx.Ease.IN)
                .key(0, ModelFx.pose().frame(0).pitch(-70)).key(thrown, ModelFx.pose().pitch(0).frame(0)).key(thrown + rest / 8, ModelFx.pose().frame(1)).key(thrown + rest / 4, ModelFx.pose().frame(0))
                .key(thrown + rest / 3, ModelFx.pose().frame(1)).key(thrown + rest * 11 / 20, ModelFx.pose().frame(2), ModelFx.Ease.OUT_BACK).key(thrown + rest * 3 / 4, ModelFx.pose().frame(3), ModelFx.Ease.IN_OUT)
                .key(growTicks - 1, ModelFx.pose().frame(4), ModelFx.Ease.OUT_BACK), at, yaw, 0, 0);
        ParticleShapes.model(sl, TAINT.scale(1.5f).delay(thrown).lifetime(rest + 24).fade(5, 16).key(0, ModelFx.pose().scale(0.3f)).key(rest, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), at.add(0, 0.02, 0), anyYaw(sl), 0, 0);
        Later.times(sl, thrown, 5, Math.max(1, rest / 5), i -> {
            ParticleShapes.ring(sl, DARK_GERM, at.add(0, 0.3, 0), 1.3, 5, -0.05);
            ParticleShapes.burst(sl, GERM, at.add(0, 0.5, 0), 2, 0.02, 0.07);
        });
        sound(sl, caster.position(), "divide", 1.2f, 1f);
        Later.run(sl, thrown + rest / 2, () -> sound(sl, at, "sick", 0.9f, 0.8f));
    }

    /** It stands: a whole new body. */
    static void avatarStands(ServerLevel sl, LivingEntity avatar) {
        wear(sl, avatar, GROWING.scale(0.97f * tall(avatar)).lifetime(9).fade(0, 8).key(0, ModelFx.pose().frame(4)).key(9, ModelFx.pose().scale(1.12f)));        // the last of it falls off
        ParticleShapes.burst(sl, FLAKE.color(0xFF55607C), chest(avatar), 18, 0.05, 0.18);
        ParticleShapes.burst(sl, GERM, chest(avatar), 8, 0.03, 0.12);
        SpellFx.shockRing(sl, avatar.position(), 2.2, 0xA0B7C23A, 14, 0);
        sound(sl, avatar.position(), "cough", 0.8f, 0.9f);
        sound(sl, avatar.position(), "ulcer_burst", 0.6f, 1.3f);
    }

    /** Only the owner sees which bodies are theirs. Called every second. */
    static void avatarMark(ServerPlayer viewer, LivingEntity avatar) {
        mark(viewer, avatar, SIGN_BODY, 0.42f);
    }

    /** Lives a little over a second, so that called once a second it never blinks. */
    private static void mark(ServerPlayer viewer, LivingEntity one, ModelFx sign, float size) {
        String tag = MARK_TAG + viewer.getId();
        clearFor(viewer, one, tag);
        showOverFor(viewer, one, sign.scale(size * signSize(one)).lifetime(26).fade(0, 4).tag(tag)
                .key(0, ModelFx.pose().up(0)).key(10, ModelFx.pose().up(0.06f), ModelFx.Ease.IN_OUT).key(20, ModelFx.pose().up(0), ModelFx.Ease.IN_OUT), 0.45);
    }

    /** Two bodies trade places. */
    static void tradePlaces(ServerLevel sl, Vec3 one, Vec3 other) {
        float yaw = Spells.yawOf(other.subtract(one).multiply(1, 0, 1).add(0, 0, 1.0e-4));
        for (Vec3 feet : List.of(one, other)) {
            ParticleShapes.model(sl, SWARM.scale(1f).lifetime(18).fade(0, 6).key(0, ModelFx.pose().frame(0)).key(5, ModelFx.pose().frame(1.7f), ModelFx.Ease.OUT)
                    .key(12, ModelFx.pose().frame(0), ModelFx.Ease.IN), feet, feet == one ? yaw : yaw + 180, 0, 0);
            ParticleShapes.burst(sl, GERM, feet.add(0, 1, 0), 10, 0.03, 0.14);
            SpellFx.shockRing(sl, feet, 1.8, 0x90B7C23A, 12, 2);
            sound(sl, feet, "dissolve", 0.9f, 1.6f);
        }
        if (one.distanceToSqr(other) > 64 * 64) return;
        ParticleShapes.slashBetween(sl, STRING.width(0.12f).lifetime(12).sweep(5), one.add(0, 0.9, 0), other.add(0, 0.9, 0));
        ParticleShapes.slashBetween(sl, DARK_STRING.width(0.12f).lifetime(12).sweep(5), other.add(0, 1.2, 0), one.add(0, 1.2, 0));
    }

    /** A body falls apart into motes that go home (or just apart, when there is no home). */
    static void avatarReturns(ServerLevel sl, Vec3 from, @Nullable LivingEntity to) {
        scatters(sl, from, to == null ? anyYaw(sl) : Spells.yawOf(to.position().subtract(from).multiply(1, 0, 1).add(0, 0, 1.0e-4)), 0.95f, 24);
        ParticleShapes.model(sl, TAINT.scale(1.1f).lifetime(50).fade(4, 24), from.add(0, 0.02, 0), anyYaw(sl), 0, 0);
        sound(sl, from, "dissolve", 1f, 0.85f);
        if (to == null || !here(sl, to) || to.position().distanceToSqr(from) > 64 * 64) return;
        int ticks = Mth.clamp((int) (10 + Math.sqrt(to.position().distanceToSqr(from)) * 0.6), 12, 34);
        for (int i = 0; i < 6; i++) goesTo(sl, (i % 2 == 0 ? MOTE : CLOUD_DARK).scale(0.24f + 0.05f * (i % 3)), from.add(SpellFx.jitter(0.5)).add(0, 0.5 + 0.2 * i, 0), to, 4 + i * 2, ticks, 0.4f + 0.3f * (i % 3));
        Later.run(sl, ticks + 6, () -> {
            if (here(sl, to)) ParticleShapes.burst(sl, GERM, chest(to), 10, 0.02, 0.08);
        });
    }

    /** A part of the caster is hidden in this creature. */
    static void reservoir(ServerLevel sl, LivingEntity caster, LivingEntity host) {
        int flies = 14;
        goesTo(sl, POD.scale(0.6f).key(0, ModelFx.pose().frame(0)).key(flies, ModelFx.pose().frame(1)), chest(caster), host, 0, flies, 0.9f);
        ParticleShapes.slashBetween(sl, STRING.lifetime(16).sweep(flies), chest(caster), chest(host));
        ParticleShapes.burst(sl, DARK_GERM, chest(caster), 10, 0.02, 0.1);
        sound(sl, caster.position(), "divide", 0.8f, 1.3f);
        Later.run(sl, flies, () -> {
            if (!here(sl, host)) return;
            Vec3 heart = new Vec3(0, host.getBbHeight() * 0.62, 0);
            ModelFx beats = POD.scale(0.7f * wide(host)).lifetime(40).fade(1, 6).key(0, ModelFx.pose().scale(0.8f).frame(0));                   // it beats twice under the skin and is still
            for (int i = 0; i < 2; i++) beats = beats.key(6 + i * 12, ModelFx.pose().scale(1.15f).frame(1), ModelFx.Ease.OUT_BACK).key(12 + i * 12, ModelFx.pose().scale(0.9f).frame(0));
            ParticleShapes.modelOn(sl, beats.key(40, ModelFx.pose().scale(0.1f), ModelFx.Ease.IN).unseenByWearer(), host, heart, host.yBodyRot, 0, 0);
            wear(sl, host, onSkin(host, SORES, SORES_BEAST).lifetime(36).fade(3, 12).key(0, ModelFx.pose().frame(0)).key(16, ModelFx.pose().frame(1)).key(36, ModelFx.pose().frame(0)));
            sound(sl, host.position(), "heartbeat", 1f, 1.3f);
        });
    }

    /** Only the owner sees who holds it. Called every second. */
    static void reservoirMark(ServerPlayer viewer, LivingEntity host) {
        mark(viewer, host, SIGN_POD, 0.46f);
    }

    /** The caster grows out of it (also Virus Incarnation and One Virus). */
    static void growsOutOf(ServerLevel sl, LivingEntity caster, Vec3 at) {
        int opens = 16;
        float k = 1.05f * tall(caster);
        HiddenBody.hide(caster, opens - 2);                                                      // nobody stands there before it opens
        ParticleShapes.model(sl, COCOON.scale(k).lifetime(76).fade(1, 26).key(0, ModelFx.pose().frame(0)).key(9, ModelFx.pose().frame(2), ModelFx.Ease.OUT_BACK).key(opens - 2, ModelFx.pose().frame(1.8f))
                .key(opens + 5, ModelFx.pose().frame(3), ModelFx.Ease.OUT).key(opens + 16, ModelFx.pose().frame(4), ModelFx.Ease.OUT_BOUNCE), at, caster.getYRot(), 0, 0);
        ParticleShapes.model(sl, SWARM.scale(k * 0.85f).delay(4).lifetime(opens).fade(2, 5).key(0, ModelFx.pose().frame(1).scale(0.3f)).key(opens - 3, ModelFx.pose().frame(0).scale(1f), ModelFx.Ease.OUT), caster.position(), caster.getYRot(), 0, 0);
        ParticleShapes.model(sl, TAINT.scale(2f * tall(caster)).lifetime(80).fade(4, 30), at.add(0, 0.03, 0), anyYaw(sl), 0, 0);
        sound(sl, at, "divide", 1.4f, 0.75f);
        Later.run(sl, opens, () -> {
            Vec3 middle = at.add(0, 1, 0);
            puff(sl, CLOUD, middle, 2.4f, 0.5f, 26);
            puff(sl, CLOUD_DARK, middle, 1.7f, 1.2f, 32);
            ParticleShapes.burst(sl, DROP, middle, 24, 0.12, 0.42);
            ParticleShapes.burst(sl, GERM, middle, 20, 0.06, 0.24);
            SpellFx.shockRing(sl, at, 3.5, 0xB0B7C23A, 18, 0);
            sound(sl, at, "ulcer_burst", 1.6f, 0.75f);
            sound(sl, at, "cough", 1.2f, 0.8f);
        });
    }

    /** A killing blow finds only pathogens: a hole opens in the body and closes. */
    static void embodiment(ServerLevel sl, LivingEntity caster) {
        wear(sl, caster, HOLE.scale(BODY_SIZE * tall(caster)).lifetime(34).fade(1, 4).key(0, ModelFx.pose().frame(0)).key(4, ModelFx.pose().frame(1), ModelFx.Ease.OUT_BACK)
                .key(18, ModelFx.pose().frame(0.92f)).key(32, ModelFx.pose().frame(0), ModelFx.Ease.IN_OUT));
        Vec3 look = Vec3.directionFromRotation(0, caster.yBodyRot), at = caster.position().add(0, caster.getBbHeight() * 0.6, 0);
        ParticleShapes.cone(sl, GERM, at.subtract(look.scale(0.3)), look.scale(-1), 28, 18, 0.12, 0.4);                                    // what was hit flies out at the back
        ParticleShapes.cone(sl, DARK_GERM, at.subtract(look.scale(0.3)), look.scale(-1), 34, 16, 0.08, 0.34);
        ParticleShapes.sphere(sl, GERM, at, 1.1, 12);
        Later.run(sl, 16, () -> {                                                                 // and comes back
            if (!here(sl, caster)) return;
            for (int i = 0; i < 4; i++) goesTo(sl, MOTE.scale(0.2f), chest(caster).subtract(look.scale(2)).add(SpellFx.jitter(0.9)), caster, i * 2, 9, 0.2f);
        });
        sound(sl, caster.position(), "dissolve", 1.2f, 0.8f);
        sound(sl, caster.position(), "flies", 0.9f, 1.2f);
    }

    private static final float BODY_SIZE = 0.9375f;

    // =========================
    // Key 5: Burst
    // =========================

    private static final int BURST_LANCES = 18;

    private static ModelFx lance(boolean certainDeath) {
        return certainDeath ? LANCE_DEATH : LANCE_SURE;
    }

    /** The body comes apart as lances of light: greenish black for Certain Death, dark yellow for Sure Hit. */
    static void burst(ServerLevel sl, LivingEntity caster, boolean certainDeath, double radius) {
        formAway(sl, caster, 10);
        Vec3 middle = caster.getBoundingBox().getCenter();
        float k = Mth.clamp(tall(caster), 0.8f, 2.5f), far = (float) Math.min(radius, 12);
        int ticks = certainDeath ? 9 : 11;
        for (int i = 0; i < BURST_LANCES; i++) {                                                 // evenly to every side, a little upward
            double y = certainDeath ? -0.25 + 1.1 * i / BURST_LANCES : 0.1 + 0.85 * i / BURST_LANCES, a = i * 2.399963, flat = Math.sqrt(Math.max(0, 1 - y * y));
            Vec3 out = new Vec3(Math.cos(a) * flat, y, Math.sin(a) * flat);
            ParticleShapes.modelAlong(sl, lance(certainDeath).scale(2.2f * k, 0.95f * k, 2.2f * k).lifetime(ticks + 3).fade(0, 5).key(0, ModelFx.pose().up(0.2f).scale(0.5f))
                    .key(2, ModelFx.pose().up(0.9f * k).scale(1f), ModelFx.Ease.OUT).key(ticks, ModelFx.pose().up(far - 1), ModelFx.Ease.OUT), middle, out);
        }
        wear(sl, caster, SWARM.scale(0.95f * tall(caster)).color(certainDeath ? 0xFF4E7A58 : 0xFFFFD870).unshaded().lifetime(7).fade(0, 5).key(0, ModelFx.pose().frame(0)).key(7, ModelFx.pose().frame(1.4f)));
        SpellFx.blast(sl, middle, 1.6 * k, certainDeath ? DEATH_LIGHT : SURE_LIGHT, certainDeath ? SPARK_DEATH : SPARK_SURE);
        SpellFx.shockRing(sl, caster.position(), certainDeath ? radius : Math.min(radius, 12), certainDeath ? 0xD03E7A4C : 0xC0B8901F, 14, 0);
        ParticleShapes.burst(sl, certainDeath ? SPARK_DEATH : SPARK_SURE, middle, 30, 0.2, 0.7);
        sound(sl, middle, "light_burst", 2f, certainDeath ? 0.7f : 1.1f);
        if (certainDeath) sound(sl, middle, "certain_death", 1.1f, 1.3f);
    }

    /** One lance finds one body. */
    static void burstLance(ServerLevel sl, Vec3 from, LivingEntity target, boolean certainDeath) {
        Vec3 to = chest(target), way = to.subtract(from);
        float length = (float) way.length();
        if (length < 0.3f) return;
        int ticks = Mth.clamp((int) (length / 4), 2, 6);
        int glow = certainDeath ? 0xC0163A24 : 0xC0B8901F, core = certainDeath ? 0xFF050A07 : 0xFFFFF2B8;
        ParticleShapes.modelAlong(sl, lance(certainDeath).scale(2.6f, 1f, 2.6f).lifetime(ticks + 12).fade(0, 9)
                .key(0, ModelFx.pose().up(0.8f)).key(ticks, ModelFx.pose().up(Math.max(0, length - 0.6f)), ModelFx.Ease.IN), from, way);         // and stays in it a moment
        SlashFx trail = SlashFx.line("slash/smooth").color(glow).core(core).width(0.3f).taper(SlashFx.Taper.COMET).lifetime(ticks + 9).sweep(ticks);
        ParticleShapes.slashBetween(sl, certainDeath ? trail.translucent() : trail, from, to);
        Later.run(sl, ticks, () -> {
            ParticleShapes.burst(sl, certainDeath ? SPARK_DEATH : SPARK_SURE, to, 12, 0.1, 0.35);
            puff(sl, certainDeath ? CLOUD_DARK : CLOUD, to, 0.9f * wide(target), 0.3f, 16);
        });
    }

    /** The light gathers here into the body again. */
    static void burstGathers(ServerLevel sl, LivingEntity caster, Vec3 at, boolean certainDeath) {
        float k = Mth.clamp(tall(caster), 0.8f, 2.5f);
        Vec3 middle = at.add(0, caster.getBbHeight() * 0.55, 0);
        for (int i = 0; i < 10; i++) {
            double y = 0.75 - 1.1 * i / 10, a = i * 2.399963, flat = Math.sqrt(Math.max(0, 1 - y * y));
            Vec3 out = new Vec3(Math.cos(a) * flat, y, Math.sin(a) * flat);
            ParticleShapes.modelAlong(sl, lance(certainDeath).scale(1.9f * k, 0.8f * k, 1.9f * k).delay(i / 4).lifetime(8).fade(2, 2).key(0, ModelFx.pose().up(-5f * k)).key(8, ModelFx.pose().up(0).scale(0.4f), ModelFx.Ease.IN),
                    middle, out.scale(-1));
        }
        ParticleShapes.modelOnTurning(sl, SWARM.scale(0.95f * tall(caster)).color(certainDeath ? 0xFF4E7A58 : 0xFFFFD870).unshaded().unseenByWearer().lifetime(12).fade(3, 6).key(0, ModelFx.pose().frame(1.4f)).key(7, ModelFx.pose().frame(0), ModelFx.Ease.IN),
                caster, Vec3.ZERO, 0, 0, 0);
        Later.run(sl, 7, () -> {
            SpellFx.shockRing(sl, at, 2.6 * k, certainDeath ? 0xC03E7A4C : 0xC0B8901F, 12, 0);
            ParticleShapes.burst(sl, certainDeath ? SPARK_DEATH : SPARK_SURE, middle, 16, 0.06, 0.25);
        });
        sound(sl, at, "light_burst", 1f, certainDeath ? 1.1f : 1.6f);
    }

    // =========================
    // The Mythical Forms
    // =========================

    /** The models' frames: 0 stands, 1 has breathed in, 2 to 6 one round of its walk (2 the left foot is down in front, 4 the right one, 6 = 2). */
    private static final int FRAMES = 7;
    private static final float STANDS = 0, BREATHES = 1, LEFT_DOWN = 2, ROUND_OVER = 6;
    /** How long it grows (ticks), and how much of it is there at first. */
    private static final int GROWS = 24;
    private static final float GROWS_FROM = 0.42f;
    /** Slower than this it stands (blocks a tick). */
    private static final double WALKS = 0.035;

    /** How a shape moves: half a breath (ticks), blocks that one round of its walk covers, and the shortest and longest it takes. */
    private record Gait(int breath, double stride, int quickest, int slowest) {}

    private static final Gait SWOLLEN_GAIT = new Gait(20, 4.4, 12, 34), TIME_GAIT = new Gait(36, 8.5, 26, 60), GOD_GAIT = new Gait(38, 7.5, 28, 64);

    private static Gait gait(SecondLawForms.Shape shape) {
        return shape.isSwollen() ? SWOLLEN_GAIT : shape == SecondLawForms.Shape.TIME_GIANT ? TIME_GAIT : GOD_GAIT;
    }

    /** One who wears a shape now, and the piece of its movement that is being shown. */
    private static final class Worn {
        final LivingEntity who;
        final SecondLawForms.Shape shape;
        final ServerLevel sl;
        final long since, until;
        long drawn, awayUntil, floor;
        int times, length;
        boolean walks, first = true, handShown;
        @Nullable ModelFx shown;
        /** Where it was over the last ticks: its real speed, whoever or whatever moves it. */
        final Vec3[] was = new Vec3[6];
        int at;

        Worn(LivingEntity who, SecondLawForms.Shape shape, ServerLevel sl, long until) {
            this.who = who;
            this.shape = shape;
            this.sl = sl;
            this.since = sl.getGameTime();
            this.until = until;
        }

        double speed() {
            Vec3 now = who.position(), old = was[at];
            was[at] = now;
            at = (at + 1) % was.length;
            if (old == null) return 0;
            double far = now.subtract(old).multiply(1, 0, 1).length() / was.length;
            return far > 2 ? 0 : far;                                                             // a teleport is not a step
        }
    }

    /** The shape grows on and stays for so many ticks (-1: until formEnd). */
    static void form(ServerLevel sl, LivingEntity caster, SecondLawForms.Shape shape, int ticks) {
        if (WORN.remove(caster.getUUID()) != null) clearForm(sl, caster);
        Vec3 feet = caster.position();
        grows(sl, caster, shape, feet);
        begin(sl, caster, shape, ticks);
    }

    private static void begin(ServerLevel sl, LivingEntity caster, SecondLawForms.Shape shape, int ticks) {
        Worn worn = new Worn(caster, shape, sl, ticks < 0 ? Long.MAX_VALUE : sl.getGameTime() + ticks + 40);
        WORN.put(caster.getUUID(), worn);
        HiddenBody.hide(caster, 30);
        Later.repeat(sl, 1, Integer.MAX_VALUE, t -> moves(worn, t));
    }

    /** What is seen while it grows, and heard. */
    private static void grows(ServerLevel sl, LivingEntity caster, SecondLawForms.Shape shape, Vec3 feet) {
        switch (shape) {
            case SWOLLEN, HAND -> {
                for (int i = 0; i < 3; i++) puffBut(sl, caster, i == 1 ? CLOUD : CLOUD_DARK, feet.add(0, 0.8 + i * 0.9, 0), 2.6f, 0.5f, 26 + i * 4);
                ParticleShapes.burst(sl, DARK_GERM, feet.add(0, 1.5, 0), 30, 0.05, 0.3);
                ParticleShapes.burst(sl, GERM, feet.add(0, 1.5, 0), 24, 0.05, 0.3);
                wave(sl, feet, 4, GROWS - 8);
                sound(sl, feet, "divide", 1.8f, 0.55f);
                sound(sl, feet, "crisis", 1.8f, 0.6f);
                if (shape == SecondLawForms.Shape.HAND) sound(sl, feet, "heartbeat", 1.6f, 0.7f);
            }
            case TIME_GIANT -> {                                                                  // it is poured out from above, slowly
                SpellFx.risingRings(sl, feet, 4, 8, 5, 0xB0BFD8DC);
                Later.times(sl, 0, 3, 8, i -> {
                    for (int n = 0; n < 4; n++) ParticleShapes.spawnFar(sl, WATER_DROP, feet.add(SpellFx.jitter(1.6)).add(0, 7 - i * 0.4, 0), SpellFx.jitter(0.02));
                    ParticleShapes.ring(sl, WATER_DROP, feet.add(0, 0.2, 0), 1 + i * 0.4, 8, 0.05);
                });
                sound(sl, feet, "time_shift", 2.2f, 0.8f);
                sound(sl, feet, "water_drop", 1.6f, 0.6f);
            }
            case GOD_OF_DECAY -> {                                                                // it was always there; the dust settles
                for (int i = 0; i < 8; i++) {
                    Vec3 out = Vec3.directionFromRotation(0, i * 45);
                    puff(sl, CLOUD.color(0xC0C9C0AC), feet.add(out.scale(2.2)).add(0, 1 + (i % 3) * 2.4, 0), 3.4f, 1.2f, 44 + i * 2);
                }
                ParticleShapes.ring(sl, OLD_DUST, feet.add(0, 0.5, 0), 3, 30, 0.2);
                SpellFx.shockRing(sl, feet, 14, 0xA0B5AB97, 36, 4);
                sound(sl, feet, "old_age", 2.4f, 0.8f);
                sound(sl, feet, "wither", 1.8f, 0.6f);
            }
        }
    }

    /** Every tick: stands or walks as its wearer does. False ends it. */
    private static boolean moves(Worn worn, int t) {
        LivingEntity who = worn.who;
        ServerLevel sl = worn.sl;
        long now = sl.getGameTime();
        if (WORN.get(who.getUUID()) != worn) return false;
        if (!here(sl, who) || now > worn.until) {
            WORN.remove(who.getUUID());
            clearForm(sl, who);
            if (who.isAlive() && now >= worn.awayUntil) HiddenBody.show(who);                    // (a cloud stays one: dissolveEnd shows it)
            return false;
        }
        if (t % 8 == 0) HiddenBody.hide(who, 30);
        double speed = worn.speed();
        if (now < worn.awayUntil) return true;
        boolean walks = speed > WALKS && who.onGround(), hand = handHangs(worn);
        if (worn.shown == null) {
            draw(worn, now, false, speed);
            return true;
        }
        long age = now - worn.drawn;
        if (worn.first && age < GROWS) return true;
        boolean ends = age >= worn.length, changes = walks != worn.walks;
        if (changes && !walks && !ends && frameNow(worn, age) > 4.4f) changes = false;            // it still sets that foot down
        if (ends || changes || hand != worn.handShown) draw(worn, now, walks, speed);
        return true;
    }

    /** The grown hand is not at its side while it is raised (SecondLawFxHighest shows it then). */
    private static boolean handHangs(Worn worn) {
        return worn.shape == SecondLawForms.Shape.HAND && !SecondLawHand.isRaised(worn.who);
    }

    private static float frameNow(Worn worn, long age) {
        return worn.shown == null ? STANDS : worn.shown.poseAt(age).frame();
    }

    /** The next piece of its movement, from the frame it is in now. */
    private static void draw(Worn worn, long now, boolean walks, double speed) {
        Gait gait = gait(worn.shape);
        float from = frameNow(worn, now - worn.drawn);
        if (from >= ROUND_OVER - 0.05f) from = LEFT_DOWN;
        boolean first = worn.shown == null;
        ModelFx steps = ModelFx.of("second_law/higher/swollen").key(0, ModelFx.pose().frame(from));   // only its keys are used
        int at = 0, round = 0;
        if (walks) {
            round = Mth.clamp((int) Math.round(gait.stride / Math.max(0.02, speed)), gait.quickest, gait.slowest) / 4 * 4;
            if (from < LEFT_DOWN) steps = steps.key(at += Math.max(3, round / 5), ModelFx.pose().frame(LEFT_DOWN), ModelFx.Ease.IN_OUT);
            for (float next = (float) Math.floor(from < LEFT_DOWN ? LEFT_DOWN : from) + 1, last = Math.max(LEFT_DOWN, from); next <= ROUND_OVER; last = next, next++) {
                at += Math.max(1, Math.round((next - last) * round / 4));
                steps = steps.key(at, ModelFx.pose().frame(next));
            }
        } else {
            if (from > 0.02f) steps = steps.key(at += Math.max(3, Math.round(from * (from > BREATHES ? gait.quickest / 5f : gait.breath * 0.5f))), ModelFx.pose().frame(STANDS), ModelFx.Ease.OUT);
            for (int i = 0; i < 2; i++) {
                steps = steps.key(at += gait.breath, ModelFx.pose().frame(BREATHES), ModelFx.Ease.IN_OUT);
                steps = steps.key(at += gait.breath, ModelFx.pose().frame(STANDS), ModelFx.Ease.IN_OUT);
            }
        }
        if (first) steps = steps.during(0, 0, ModelFx.pose().scale(GROWS_FROM)).during(0, GROWS, ModelFx.pose().scale(1f), worn.shape.isSwollen() ? ModelFx.Ease.OUT_BACK : ModelFx.Ease.OUT);
        worn.times++;
        worn.drawn = now;
        worn.length = at;
        worn.walks = walks;
        worn.first = first;
        worn.shown = steps;
        worn.handShown = handHangs(worn);
        String tag = FORM_TAG + worn.times % 2, old = FORM_TAG + (worn.times + 1) % 2;
        bodies(worn, tag, first);
        if (walks) steps(worn, round, at);
        if (first) return;
        int times = worn.times;
        Later.run(worn.sl, worn.shape == SecondLawForms.Shape.TIME_GIANT ? 4 : 2, () -> {        // the old piece goes when the new one stands in its place
            if (WORN.get(worn.who.getUUID()) == worn && worn.times == times) ParticleShapes.clearModels(worn.sl, worn.who, old);
        });
    }

    /**
     * How much the models are enlarged: twice its own size, or as tall as a giant is. A worn model does not grow with its wearer's
     * scale, so this counts from the size it has without the form.
     */
    private static float formSize(LivingEntity who, SecondLawForms.Shape shape) {
        return switch (shape) {
            case SWOLLEN, HAND -> (float) (1.82 * who.getType().getHeight() / 1.8 * who.getAttributeValue(Attributes.SCALE) / GiantForm.scale(who));
            case TIME_GIANT -> 4f;
            case GOD_OF_DECAY -> 12f * 16 / 36;
        };
    }

    private static void bodies(Worn worn, String tag, boolean first) {
        switch (worn.shape) {
            case SWOLLEN, HAND -> {
                part(worn, SWOLLEN.unseenByWearer(), tag, first, 4);
                part(worn, SWOLLEN_SORES.unseenByWearer(), tag, first, 4);
                if (worn.shape == SecondLawForms.Shape.SWOLLEN) part(worn, SWOLLEN_LEFT.unseenByWearer(), tag, first, 4);
                else if (worn.handShown) {                                                        // it hangs at their side: they see it themselves when they look down there
                    part(worn, GROWN_HAND, tag, first, 4);
                    part(worn, GROWN_HAND_SKIN, tag, first, 4);
                }
            }
            case TIME_GIANT -> {
                part(worn, TIME_GIANT.unseenByWearer(), tag, first, 14);
                part(worn, TIME_WATER.unseenByWearer(), tag, first, 20);
            }
            case GOD_OF_DECAY -> part(worn, GOD.unseenByWearer(), tag, first, 10);
        }
        if (first || worn.sl.getGameTime() - worn.floor >= FLOOR_TICKS) floor(worn, first);
    }

    private static void part(Worn worn, ModelFx model, String tag, boolean first, int fadeIn) {
        boolean water = worn.shape == SecondLawForms.Shape.TIME_GIANT;                           // half clear: one piece fades over into the next
        ModelFx shown = model.scale(formSize(worn.who, worn.shape)).tag(tag).shownWhileHidden().lifetime(worn.length + (water ? 5 : 14)).fade(first ? fadeIn : water ? 4 : 0, water ? 4 : 0);
        for (ModelFx.Key key : worn.shown.keys()) shown = key.isSequenced() ? shown.key(key.tick(), key.pose(), key.ease()) : shown.during(key.from(), key.tick(), key.pose(), key.ease());
        ParticleShapes.modelOnTurning(worn.sl, shown, worn.who, Vec3.ZERO, 0, 0, 0);
    }

    private static final int FLOOR_TICKS = 100;

    /** What lies round its feet: water dried in rings, or withered ground. */
    private static void floor(Worn worn, boolean first) {
        worn.floor = worn.sl.getGameTime();
        boolean time = worn.shape == SecondLawForms.Shape.TIME_GIANT;
        if (!time && worn.shape != SecondLawForms.Shape.GOD_OF_DECAY) return;
        ModelFx floor = (time ? TIME_FLOOR.scale(7f).spin(0.25f) : GOD_FLOOR.scale(11f)).tag(FORM_GROUND_TAG).lifetime(FLOOR_TICKS + 60).fade(first ? 24 : 12, 12).shownWhileHidden();
        if (first) floor = floor.key(0, ModelFx.pose().scale(0.2f)).key(GROWS + 10, ModelFx.pose().scale(1f), ModelFx.Ease.OUT);
        else ParticleShapes.clearModels(worn.sl, worn.who, FORM_GROUND_TAG);
        ParticleShapes.modelOn(worn.sl, floor, worn.who, new Vec3(0, 0.05 + 0.01 * (worn.times % 2), 0), 0, 0, 0);
    }

    /** Each foot as it comes down. */
    private static void steps(Worn worn, int round, int length) {
        int times = worn.times;
        for (int tick : new int[]{length - round / 2, length}) {
            if (tick <= 0) continue;
            boolean left = tick == length;
            Later.run(worn.sl, tick, () -> {
                if (WORN.get(worn.who.getUUID()) != worn || worn.times > times + 1 || !worn.walks || !here(worn.sl, worn.who)) return;
                Vec3 look = Vec3.directionFromRotation(0, worn.who.yBodyRot), right = new Vec3(-look.z, 0, look.x);
                float side = left ? -1 : 1, k = formSize(worn.who, worn.shape);
                Vec3 foot = worn.who.position().add(right.scale(side * 0.26 * k)).add(look.scale(0.35 * k)).add(0, 0.1, 0);
                switch (worn.shape) {
                    case SWOLLEN, HAND -> {
                        ParticleShapes.burst(worn.sl, DROP, foot, 4, 0.04, 0.14);
                        sound(worn.sl, foot, "giant_step", 0.35f, 1.7f);
                    }
                    case TIME_GIANT -> {
                        SpellFx.shockRing(worn.sl, foot, 2.6, 0xA0BFD8DC, 24, 0);
                        ParticleShapes.ring(worn.sl, WATER_DROP, foot, 0.5, 6, 0.06);
                        sound(worn.sl, foot, "water_drop", 1.3f, 0.6f);
                        sound(worn.sl, foot, "giant_step", 0.6f, 1.2f);
                    }
                    case GOD_OF_DECAY -> {
                        ParticleShapes.ring(worn.sl, OLD_DUST, foot, 1.2, 8, 0.07);
                        sound(worn.sl, foot, "giant_step", 1.2f, 0.8f);
                    }
                }
            });
        }
    }

    /** Its body is somewhere else for so long (Dissolve, Burst): the shape is not drawn. */
    private static void formAway(ServerLevel sl, LivingEntity who, int ticks) {
        Worn worn = WORN.get(who.getUUID());
        if (worn == null) return;
        worn.awayUntil = sl.getGameTime() + ticks;
        worn.shown = null;
        clearForm(sl, who);
    }

    private static void clearForm(ServerLevel sl, LivingEntity who) {
        for (String tag : List.of(FORM_TAG + 0, FORM_TAG + 1, FORM_GROUND_TAG)) ParticleShapes.clearModels(sl, who, tag);
    }

    /** A place on the shape: units of its model, ahead, up and to its right. */
    private static Vec3 onForm(LivingEntity who, SecondLawForms.Shape shape, double ahead, double up, double right) {
        double k = formSize(who, shape) / 16;
        Vec3 look = Vec3.directionFromRotation(0, who.yBodyRot);
        return who.position().add(look.scale(ahead * k)).add(new Vec3(-look.z, 0, look.x).scale(right * k)).add(0, up * k, 0);
    }

    /** Every second while a shape is worn (the ambience, and putting it back on for new watchers if needed). */
    static void formBreathes(ServerLevel sl, LivingEntity caster, SecondLawForms.Shape shape) {
        Worn worn = WORN.get(caster.getUUID());
        if (worn == null || worn.shape != shape || worn.sl != sl) {                               // (never seen here: another world, or a restart)
            if (worn != null) clearForm(worn.sl, caster);
            begin(sl, caster, shape, -1);
            return;
        }
        if (sl.getGameTime() < worn.awayUntil) return;
        HiddenBody.hide(caster, 30);
        RandomSource random = sl.getRandom();
        switch (shape) {
            case SWOLLEN, HAND -> {
                Vec3 middle = onForm(caster, shape, 0, 16, 0);
                for (int i = 0; i < 4; i++) ParticleShapes.spawn(sl, i % 2 == 0 ? GERM : DARK_GERM, middle.add(SpellFx.jitter(1.6)), SpellFx.jitter(0.03));
                Vec3 sore = sorePlace(caster, shape, random);
                ParticleShapes.spawn(sl, DROP, sore, Vec3.ZERO);
                if (caster.tickCount % 60 < 20) ParticleShapes.modelOn(sl, buzzing(2.1f, 58).unseenByWearer().tag(FORM_GROUND_TAG).shownWhileHidden(), caster, new Vec3(0, 2.6 * formSize(caster, shape) / 1.82, 0), anyYaw(sl), 0, 0);
                if (caster.tickCount % 40 < 20) sound(sl, caster.position(), random.nextInt(3) == 0 ? "cough" : "sick", 0.5f, 0.6f);
                if (shape == SecondLawForms.Shape.HAND && caster.tickCount % 80 < 20) sound(sl, caster.position(), "heartbeat", 0.5f, 0.75f);
            }
            case TIME_GIANT -> {
                for (int i = 0; i < 6; i++) {                                                    // drops hang in the air round it and sink
                    Vec3 out = Vec3.directionFromRotation(0, random.nextFloat() * 360).scale(1.6 + random.nextDouble() * 3.5);
                    ParticleShapes.spawnFar(sl, WATER_DROP, caster.position().add(out).add(0, 1 + random.nextDouble() * 7, 0), Vec3.ZERO);
                }
                Vec3 fingers = onForm(caster, shape, 2, 9, random.nextBoolean() ? 9.5 : -9.5);
                SpellFx.shockRing(sl, new Vec3(fingers.x, caster.getY(), fingers.z), 1.1, 0xB0BFD8DC, 22, 4);
                sound(sl, caster.position(), "water_drop", 0.7f, 0.75f);                          // it keeps time
            }
            case GOD_OF_DECAY -> {
                for (int i = 0; i < 6; i++) {
                    Vec3 out = Vec3.directionFromRotation(0, random.nextFloat() * 360).scale(1.5 + random.nextDouble() * 3);
                    ParticleShapes.spawnFar(sl, i < 2 ? OLD_DUST : FLAKE.size(0.13f), caster.position().add(out).add(0, 2 + random.nextDouble() * 9, 0), SpellFx.jitter(0.02));
                }
                if (caster.tickCount % 100 < 20) sound(sl, caster.position(), "old_age", 0.45f, 0.6f);
            }
        }
    }

    /** Where some of the large sores sit: ahead, up, right (forms_higher.py: SORES). */
    private static final double[][] SORE_PLACES = {{5.8, 23.6, 3.7}, {7.4, 20.4, -2.5}, {10.8, 15, -1}, {-7.6, 22.8, 3.1}, {-6.6, 18.8, -3.3}, {-6.9, 14.8, 2}, {-0.5, 13.4, 8.8}, {-0.9, 14.6, -8.9}};

    private static Vec3 sorePlace(LivingEntity who, SecondLawForms.Shape shape, RandomSource random) {
        double[] place = SORE_PLACES[random.nextInt(SORE_PLACES.length)];
        return onForm(who, shape, place[0], place[1], place[2]);
    }

    /** True once in 'ticks' for this one. */
    private static boolean notJustNow(ServerLevel sl, UUID id, int ticks) {
        long now = sl.getGameTime();
        Long last = STRUCK.get(id);
        if (last != null && now >= last && now - last < ticks) return false;
        if (STRUCK.size() > 200) STRUCK.values().removeIf(old -> now - old > 200);
        STRUCK.put(id, now);
        return true;
    }

    /** A blow landed on the swollen body: a sore bursts. */
    static void formSore(ServerLevel sl, LivingEntity caster) {
        if (!notJustNow(sl, caster.getUUID(), 4)) return;
        SecondLawForms.Shape shape = WORN.containsKey(caster.getUUID()) ? WORN.get(caster.getUUID()).shape : SecondLawForms.Shape.SWOLLEN;
        Vec3 at = sorePlace(caster, shape, sl.getRandom()), middle = onForm(caster, shape, 0, at.y - caster.getY(), 0), out = new Vec3(at.x - middle.x, 0.25, at.z - middle.z).normalize();
        float yaw = Spells.yawOf(out);
        for (ServerPlayer viewer : sl.players()) {
            if (viewer == caster) continue;                                                       // it is right before their eyes
            ParticleShapes.modelFor(viewer, SORE_BIG.scale(0.85f).lifetime(12).fade(0, 4).key(0, ModelFx.pose().frame(1).pitch(80)).key(3, ModelFx.pose().frame(2).scale(1.25f), ModelFx.Ease.IN)
                    .key(6, ModelFx.pose().frame(3).scale(1.6f), ModelFx.Ease.OUT), at, yaw, 0, 0);
        }
        ParticleShapes.cone(sl, DROP, at, out, 55, 16, 0.2, 0.55);
        ParticleShapes.cone(sl, GERM, at, out, 60, 14, 0.1, 0.4);
        puffBut(sl, caster, CLOUD, at.add(out.scale(0.9)), 1.7f, 0.3f, 22);
        wave(sl, caster.position(), SecondLawForms.SORE_RADIUS, 3);
        sound(sl, at, "ulcer_burst", 1.2f, 0.95f);
    }

    /** A blow landed on the God of Decay: the years go to whoever struck. */
    static void formAges(ServerLevel sl, LivingEntity caster, LivingEntity striker) {
        if (!notJustNow(sl, striker.getUUID(), 8)) return;
        Vec3 from = caster.position().add(0, Math.min(6, caster.getBbHeight() * 0.5), 0), to = chest(striker);
        for (int i = 0; i < 3; i++) ParticleShapes.slashBetween(sl, YEARS.delay(i * 2).width(0.3f - 0.07f * i), from.add(SpellFx.jitter(1)), to.add(SpellFx.jitter(0.3)));
        Later.run(sl, 8, () -> {
            if (!here(sl, striker)) return;
            float size = 0.62f * signSize(striker);
            showOver(sl, striker, HOURGLASS.scale(size).lifetime(34).fade(2, 8).key(0, ModelFx.pose().scale(0.3f)).key(5, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK)     // it runs through in a moment
                    .key(8, ModelFx.pose().roll(0)).key(18, ModelFx.pose().roll(540), ModelFx.Ease.IN_OUT), 0.6);
            ParticleShapes.burst(sl, OLD_DUST.size(0.25f).endSize(0.6f), chest(striker), 6, 0.01, 0.06);
            ParticleShapes.burst(sl, FLAKE, chest(striker), 14, 0.03, 0.12);
        });
        sound(sl, striker.position(), "old_age", 0.9f, 1.3f);
        sound(sl, striker.position(), "wither", 0.7f, 1.2f);
    }

    /** The shape comes off. */
    static void formEnd(ServerLevel sl, LivingEntity caster, SecondLawForms.Shape shape) {
        Worn worn = WORN.remove(caster.getUUID());
        clearForm(sl, caster);
        HiddenBody.show(caster);
        if (worn == null) return;
        long away = worn.awayUntil - sl.getGameTime();
        if (away > 0) {                                                                          // it is a cloud, or light, just now: there is no body to show until that is over
            HiddenBody.hide(caster, (int) away + 1);
            return;
        }
        Vec3 feet = caster.position();
        float size = formSize(caster, shape), yaw = caster.yBodyRot;
        int ticks = 26;
        List<ModelFx> parts = switch (shape) {
            case SWOLLEN -> List.of(SWOLLEN.seeThrough(), SWOLLEN_LEFT.seeThrough());
            case HAND -> List.of(SWOLLEN.seeThrough(), GROWN_HAND.seeThrough(), GROWN_HAND_SKIN);
            case TIME_GIANT -> List.of(TIME_GIANT, TIME_WATER);
            case GOD_OF_DECAY -> List.of(GOD);
        };
        for (ModelFx part : parts) {                                                              // it stays where it stood, and goes
            ModelFx gone = part.scale(size).lifetime(ticks).fade(0, ticks - 6).key(0, ModelFx.pose().frame(STANDS));
            gone = switch (shape) {
                case SWOLLEN, HAND -> gone.key(ticks, ModelFx.pose().scale(0.5f), ModelFx.Ease.IN);
                case TIME_GIANT -> gone.key(ticks, ModelFx.pose().up(-5f), ModelFx.Ease.IN);        // runs away into the ground
                case GOD_OF_DECAY -> gone.key(ticks, ModelFx.pose().up(0.5f).scale(1.03f));
            };
            for (ServerPlayer viewer : sl.players()) if (viewer != caster) ParticleShapes.modelFor(viewer, gone, feet, yaw, 0, 0);
        }
        switch (shape) {
            case SWOLLEN, HAND -> {
                for (int i = 0; i < 3; i++) puffBut(sl, caster, i == 1 ? CLOUD : CLOUD_DARK, feet.add(0, 0.7 + i, 0), 2.3f, 0.7f, 28);
                ParticleShapes.burst(sl, DROP, feet.add(0, 1.8, 0), 26, 0.1, 0.35);
                ParticleShapes.burst(sl, GERM, feet.add(0, 1.8, 0), 20, 0.05, 0.25);
                sound(sl, feet, "dissolve", 1.5f, 0.6f);
            }
            case TIME_GIANT -> {
                for (int i = 0; i < 40; i++) ParticleShapes.spawnFar(sl, WATER_DROP.gravity(0.35f), feet.add(SpellFx.jitter(1.8)).add(0, sl.getRandom().nextDouble() * 8, 0), SpellFx.jitter(0.03));
                SpellFx.shockRing(sl, feet, 7, 0xC0BFD8DC, 34, 12);
                sound(sl, feet, "time_shift", 1.6f, 1.2f);
                sound(sl, feet, "water_drop", 1.6f, 0.5f);
            }
            case GOD_OF_DECAY -> {
                for (int i = 0; i < 40; i++) ParticleShapes.spawnFar(sl, i % 4 == 0 ? OLD_DUST : FLAKE.size(0.14f), feet.add(SpellFx.jitter(2.4)).add(0, sl.getRandom().nextDouble() * 11, 0), SpellFx.jitter(0.04));
                ParticleShapes.model(sl, DUST_HEAP.scale(3.4f).lifetime(80).fade(10, 34), feet, yaw, 0, 0);
                sound(sl, feet, "wither", 1.8f, 0.7f);
            }
        }
    }

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class Events {
        private Events() {}

        @SubscribeEvent
        public static void onSecondLawFxHigherServerStops(ServerStoppingEvent event) {
            for (Map<UUID, ?> all : List.of(ZEROS, ROTTING_AWAY, STRUCK, WORN)) all.clear();
        }
    }
}
