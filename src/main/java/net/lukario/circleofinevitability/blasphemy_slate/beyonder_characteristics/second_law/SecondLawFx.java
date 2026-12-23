package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Shot;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.Rot;
import net.lukario.circleofinevitability.status.WeaponCoat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Looks and sounds of the disease, the Rot and keys 1 to 3 of the Second Law Pathway (SecondLaw.java). The abilities only call
 * these. Sickly, never bloody: swelling, sores, dust. The symptoms' own cues are in SecondLawFxSymptoms; the models are drawn by
 * tools/model_gen/second_law (models.py says what each one is). /secondlawfx shows them all (SecondLawFxPreview).
 */
public final class SecondLawFx {

    /** Wheel icons: textures/gui/ability_menus/second_law. Small icons: textures/gui/second_law. */
    static final String WHEEL = "ability_menus/second_law/", SMALL = "second_law/";

    // =========================
    // Colors (0xAARRGGBB)
    // =========================
    static final int GREEN = 0xFFB7C23A, GREEN_LIGHT = 0xFFE4EA8E, GREEN_DARK = 0xFF6F7A22, BRUISE = 0xFF2A3144;
    static final int PAPER = 0xFFE9E0C8, RED_INK = 0xFFA8322C, RUST = 0xFFB4683A, DUST = 0xFFB5AB97, DUST_DARK = 0xFF6A6254;

    // =========================
    // Particles
    // =========================
    static final ParticleFx GERM = ParticleFx.of("fx/second_law/germ")
            .color(0xFFC6D048).endColor(0x006F7A22).size(0.07f).endSize(0.05f).sizeRandom(0.45f)
            .lifetime(34, 20).gravity(-0.008f).friction(0.9f).spin(3f).randomRotation();
    static final ParticleFx DROP = ParticleFx.of("fx/second_law/drop")
            .color(0xFFB7C23A).endColor(0x806F7A22).size(0.07f).endSize(0.05f).sizeRandom(0.4f)
            .lifetime(18, 10).gravity(0.7f).friction(0.96f).collide();
    static final ParticleFx FLAKE = ParticleFx.of("fx/second_law/flake")
            .color(DUST).endColor(0x006A6254).size(0.075f).endSize(0.045f).sizeRandom(0.45f)
            .lifetime(32, 16).gravity(0.09f).friction(0.9f).spin(9f).randomRotation();
    static final ParticleFx DUST_PUFF = ParticleFx.of("fx/second_law/dust")
            .color(0x90B5AB97).endColor(0x006A6254).size(0.2f).endSize(0.5f).sizeRandom(0.4f)
            .lifetime(28, 14).gravity(-0.01f).friction(0.86f).spin(2f).randomRotation();
    static final ParticleFx SCRAPS = ParticleFx.of("fx/second_law/scrap")
            .color(PAPER).endColor(0x00E9E0C8).size(0.09f).endSize(0.07f).sizeRandom(0.4f)
            .lifetime(34, 14).gravity(0.06f).friction(0.9f).spin(12f).randomRotation();
    static final ParticleFx INK_DROP = DROP.color(RED_INK).endColor(0x80742019);

    // =========================
    // Lines
    // =========================
    /** A line of an organisation chart, ruled in red ink. */
    static final SlashFx RULED = SlashFx.line("slash/smooth").color(0xF0A8322C).core(0).translucent()
            .width(0.075f).taper(SlashFx.Taper.UNIFORM).lifetime(7).sweep(1);
    /** A thin string of something sick between two bodies. */
    static final SlashFx STRING = SlashFx.line("slash/smooth").color(0xB0B7C23A).core(0x90F0F4B0).translucent()
            .width(0.06f).taper(SlashFx.Taper.COMET).lifetime(12).sweep(6);

    // =========================
    // Models (tools/model_gen/second_law/models.py)
    // =========================
    static final ModelFx SORES = solid("sores").frames(4).smooth().seeThrough(), SORES_BEAST = solid("sores_beast").frames(4).smooth().seeThrough();
    static final ModelFx SORE_BIG = solid("sore_big").frames(4).smooth().seeThrough();
    static final ModelFx SPORE_RING = solid("spore_ring").frames(4).smooth().seeThrough();
    static final ModelFx AURA = solid("aura").seeThrough();
    static final ModelFx CLOUD = middle("cloud").seeThrough(), CLOUD_DARK = middle("cloud_dark").seeThrough();
    static final ModelFx MOTE = middle("mote"), FLIES = middle("flies").frames(2).seeThrough();
    static final ModelFx SPLASH = solid("splash").frames(4).smooth(), VIAL = middle("vial").seeThrough();
    static final ModelFx GLOB = solid("glob").frames(2).smooth().seeThrough(), SPLAT = solid("splat").seeThrough();
    static final ModelFx COAT = middle("coat").frames(6).seeThrough(), TAINT = solid("taint").seeThrough(), BED = solid("bed");
    static final ModelFx TUMOUR = solid("tumour").frames(3).smooth().seeThrough();
    static final ModelFx APPLE = solid("apple").frames(4), CRUST = solid("crust").frames(4).seeThrough(), CRUST_BEAST = solid("crust_beast").frames(4).seeThrough();

    static final ModelFx STAMP = solid("stamp"), SEAL = solid("seal").seeThrough(), SEAL_STANDING = middle("seal_standing").seeThrough();
    static final ModelFx NAME_PLATE = solid("name_plate"), FILE = middle("file");
    static final ModelFx SHEET_FILED = middle("sheet_filed"), CLOCK_HAND = solid("clock_hand").pivot(8, 5.4f, 8);
    static final ModelFx SHEET_APPROVED = middle("sheet_approved"), SHEET_DENIED = middle("sheet_denied");
    static final ModelFx DENIED_LEFT = middle("denied_left"), DENIED_RIGHT = middle("denied_right");
    static final ModelFx CHART = solid("chart"), CHART_TOP = middle("chart_top"), CHART_CARD = middle("chart_card"), CHART_BAR = middle("chart_bar");
    static final ModelFx PAGE = solid("page").seeThrough(), SCRAP = middle("scrap").seeThrough(), TAPE = solid("tape").frames(3).smooth();
    static final ModelFx DOSSIER = middle("dossier"), RING_INK = middle("ring_ink").seeThrough(), POINTER = solid("pointer");

    static final ModelFx SCALES = solid("scales").frames(3).smooth(), HOLLOW_FACE = solid("hollow_face").frames(4).smooth();
    static final ModelFx PEEL = solid("peel").frames(5).smooth(), HUSK = solid("husk").frames(5).smooth().seeThrough(), DUST_HEAP = solid("dust_heap");
    static final ModelFx MASK_HOLLOW = middle("sign_mask_hollow").seeThrough(), MASK_DOUBLE = middle("sign_mask_double").seeThrough();
    static final ModelFx PANIC = solid("panic").unshaded().seeThrough(), EXCLAIM = middle("sign_exclaim");

    /** Seen at night too, but lit from above like anything solid. */
    static ModelFx solid(String name) {
        return ModelFx.of("second_law/" + name).glow();
    }

    /** One that turns round its middle. */
    static ModelFx middle(String name) {
        return solid(name).pivot(8, 8, 8);
    }

    private static final String ULCER_TAG = "sl_ulcer", CRISIS_TAG = "sl_crisis", COAT_TAG = "sl_coat", BED_TAG = "sl_bed", CRUST_TAG = "sl_crust";
    private static final String OFFICE_TAG = "sl_office", FILE_TAG = "sl_file", CHART_TAG = "sl_chart", LOOPHOLE_TAG = "sl_loophole", CORRUPT_TAG = "sl_corrupt";
    private static final String SUPERIOR_TAG = "sl_superior_", MARK_TAG = "sl_mark_", PANIC_TAG = "sl_panic";

    /** What the coat is called in WeaponCoat (SecondLawPatient.COAT). */
    private static final String COAT_NAME = "second_law_taint";

    /** Whose hand is coated and who is in Crisis now: a number that ends the older loop when it changes. */
    private static final Map<UUID, Integer> COATED = new HashMap<>(), CRISES = new HashMap<>();
    /** The Rot a creature was last drawn with and until when. */
    private static final Map<UUID, Crusted> CRUSTED = new HashMap<>();
    /** The sheets that hang over someone, the oldest first. */
    private static final Map<UUID, List<Sheet>> SHEETS = new HashMap<>();
    /** When a player last read a superior: the file opens only once. */
    private static final Map<UUID, Long> READ = new HashMap<>();
    private static int runs;

    private record Crusted(Rot.Stage stage, long until) {}
    private record Sheet(int place, long due) {}

    private static final int CRUST_TICKS = 600, MOST_SHEETS = 6, MOST_LINES = 8;

    private SecondLawFx() {}

    // =========================
    // Places on a body
    // =========================

    /** A player's model is drawn this much smaller than 16 pixels to the block. */
    private static final float BODY = 0.9375f;

    static Vec3 chest(Entity entity) {
        return entity.position().add(0, entity.getBbHeight() * 0.62, 0);
    }

    static Vec3 mouth(LivingEntity entity) {
        return entity.getEyePosition().add(0, -0.1 * tall(entity), 0).add(Spells.flatLook(entity).scale(entity.getBbWidth() * 0.55));
    }

    /** Over the head, and over the name too where one is written there. */
    static Vec3 over(Entity entity, double more) {
        return new Vec3(0, entity.getBbHeight() + more + (entity.hasCustomName() || entity instanceof Player ? 0.3 : 0), 0);
    }

    /** How much bigger than a player it is, within reason. */
    static float tall(Entity entity) {
        return Mth.clamp(entity.getBbHeight() / 1.8f, 0.4f, 4f);
    }

    static float wide(Entity entity) {
        return Mth.clamp(entity.getBbWidth() / 0.6f, 0.7f, 5f);
    }

    /** A sign over a head grows with the creature, but only a little. */
    static float signSize(Entity entity) {
        return Mth.clamp((float) Math.sqrt(tall(entity)), 0.75f, 1.8f);
    }

    /** It stands on two legs like a person: what is worn on a body is made for that. */
    static boolean upright(Entity entity) {
        return entity.getBbHeight() >= entity.getBbWidth() * 2f;
    }

    /** What sits on the skin: 'person' where it stands like one, else 'beast' stretched over the body it has. */
    static ModelFx onSkin(Entity entity, ModelFx person, ModelFx beast) {
        if (upright(entity)) return person.scale(BODY * tall(entity));
        float w = entity.getBbWidth(), h = entity.getBbHeight(), across = Math.min(w, h * 0.9f);
        return beast.scale(across, h * 0.97f, Math.max(across, w * 1.25f));
    }

    // =========================
    // Shared pieces
    // =========================

    /** One of the Pathway's own sounds (ModSounds.SECOND_LAW), never twice at quite the same pitch. */
    static void sound(ServerLevel sl, Vec3 at, String name, float volume, float pitch) {
        Spells.sound(sl, at, ModSounds.secondLaw(name), volume, SpellFx.wobble(pitch));
    }

    /** Worn on a body, turning with it. Nobody sees it on themselves in first person: it would hang before their eyes. */
    static void wear(ServerLevel sl, LivingEntity who, ModelFx model) {
        ParticleShapes.modelOnTurning(sl, model.unseenByWearer(), who, Vec3.ZERO, 0, 0, 0);
    }

    /** A sign over a head, turned to face everyone who looks at it, each on their own screen. */
    static void showOver(ServerLevel sl, Entity target, ModelFx model, double above) {
        for (ServerPlayer viewer : sl.players()) {
            if (viewer.distanceToSqr(target) < 96 * 96) showOverFor(viewer, target, model, above);
        }
    }

    static void showOverFor(ServerPlayer viewer, Entity target, ModelFx model, double above) {
        ParticleShapes.modelOnFor(viewer, model.unseenByWearer(), target, over(target, above), yawToward(viewer, target.position()), 0, 0);
    }

    /** The way something at 'spot' must look to face this player (the camera behind them, if it is they themselves). */
    private static float yawToward(ServerPlayer viewer, Vec3 spot) {
        Vec3 way = viewer.position().subtract(spot).multiply(1, 0, 1);
        return way.lengthSqr() < 0.04 ? viewer.getYRot() + 180 : Spells.yawOf(way);
    }

    /** The floor below a place in the air, up to 5 blocks down (the place itself where there is none). */
    private static Vec3 floorUnder(ServerLevel sl, Vec3 at) {
        BlockPos pos = BlockPos.containing(at);
        for (int i = 0; i < 6; i++, pos = pos.below()) {
            VoxelShape shape = sl.getBlockState(pos).getCollisionShape(sl, pos);
            double top = shape.isEmpty() ? Double.NaN : pos.getY() + shape.max(Direction.Axis.Y);
            if (top <= at.y) return new Vec3(at.x, top, at.z);
        }
        return at;
    }

    static void clearFor(ServerPlayer viewer, Entity entity, String tag) {
        ParticleShapes.spawnFor(viewer, ModelFx.clearing(entity, tag), entity.position(), Vec3.ZERO);
    }

    /** Pops up, stays and fades: how every sign over a head comes and goes. */
    static ModelFx popping(ModelFx model, float size, int ticks) {
        return model.scale(size).lifetime(ticks).fade(1, Math.min(8, ticks / 3))
                .key(0, ModelFx.pose().scale(0.2f).up(-0.3f)).key(5, ModelFx.pose().scale(1f).up(0), ModelFx.Ease.OUT_BACK);
    }

    /** Flies round a middle for 'ticks', their wings going. */
    static ModelFx buzzing(float size, int ticks) {
        ModelFx flies = FLIES.scale(size).lifetime(ticks).fade(5, 8).spin(7f);
        int step = Math.max(1, ticks / 50 + 1);
        for (int i = 0; i * step <= ticks && i < 56; i++) flies = flies.key(i * step, ModelFx.pose().frame(i % 2));
        return flies;
    }

    static void flies(ServerLevel sl, LivingEntity on, int ticks) {
        ParticleShapes.modelOn(sl, buzzing(0.55f + 0.45f * wide(on), ticks), on, new Vec3(0, on.getBbHeight() * 0.85, 0), sl.getRandom().nextFloat() * 360, 0, 0);
    }

    /** One soft cloud that swells and thins out. */
    static void puff(ServerLevel sl, ModelFx cloud, Vec3 at, float size, float rise, int ticks) {
        ParticleShapes.model(sl, cloud.scale(size).lifetime(ticks).fade(0, ticks * 2 / 3).spin(2f)
                .key(0, ModelFx.pose().scale(0.35f)).key(ticks, ModelFx.pose().scale(1f).up(rise), ModelFx.Ease.OUT), at, sl.getRandom().nextFloat() * 360, 0, 0);
    }

    /** The low wave of spores rolls out from 'ground' until it is 'radius' wide. */
    static void wave(ServerLevel sl, Vec3 ground, double radius, int delay) {
        int ticks = 10 + (int) radius;
        float r = (float) radius;
        ParticleShapes.model(sl, SPORE_RING.scale(r, Math.min(2.2f, 0.7f + r * 0.28f), r).delay(delay).lifetime(ticks + 5).fade(0, 8)
                .key(0, ModelFx.pose().scale(0.14f).frame(0)).key(ticks, ModelFx.pose().scale(1f).frame(3), ModelFx.Ease.OUT)
                .key(ticks + 5, ModelFx.pose().scale(1.04f)), ground.add(0, 0.04, 0), sl.getRandom().nextFloat() * 360, 0, 0);
        Later.run(sl, delay + 2, () -> ParticleShapes.ring(sl, GERM, ground.add(0, 0.3, 0), radius * 0.3, 10 + (int) (radius * 4), 0.06 * radius));
    }

    /** The sick place itself: its rim is exactly 'radius' from the middle. */
    private static ModelFx aura(double radius, int color, int ticks) {
        float r = (float) radius;
        return AURA.scale(r, Math.min(2.6f, 1f + r * 0.35f), r).color(color).lifetime(ticks).fade(4, 12).spin(0.35f)
                .key(0, ModelFx.pose().scale(0.2f)).key(10, ModelFx.pose().scale(1f), ModelFx.Ease.OUT);
    }

    // =========================
    // The disease
    // =========================

    /** It took hold: nothing the victim would notice. Only the owner (a player) sees a mote settle. */
    static void caught(ServerLevel sl, @Nullable LivingEntity owner, LivingEntity victim) {
        if (!(owner instanceof ServerPlayer viewer) || viewer.level() != sl) return;
        ParticleShapes.modelOnFor(viewer, MOTE.scale(0.42f * signSize(victim)).lifetime(26).fade(3, 5).spin(8f)
                .key(0, ModelFx.pose().up(0.9f)).key(18, ModelFx.pose().up(0), ModelFx.Ease.IN_OUT).key(26, ModelFx.pose().scale(0.1f).up(-0.25f), ModelFx.Ease.IN),
                victim, over(victim, 0.1), 0, 0, 0);
        SpellFx.soundFor(viewer, victim.position(), ModSounds.secondLaw("sneeze_spit"), 0.25f, 1.7f);
    }

    /** The symptoms begin to show. */
    static void fallsIll(ServerLevel sl, LivingEntity victim) {
        wear(sl, victim, onSkin(victim, SORES, SORES_BEAST).lifetime(64).fade(2, 14)
                .key(0, ModelFx.pose().frame(3)).key(6, ModelFx.pose().frame(0)).key(24, ModelFx.pose().frame(1), ModelFx.Ease.OUT_BACK).key(64, ModelFx.pose().frame(0)));
        puff(sl, CLOUD, chest(victim), 0.9f * wide(victim), 0.5f, 22);
        ParticleShapes.burst(sl, GERM, chest(victim), 8, 0.02, 0.09);
        flies(sl, victim, 60);
        sound(sl, victim.position(), "sick", 0.8f, 1f);
        SecondLawFxSymptoms.watch(sl, victim);
    }

    /** Crisis begins: it swells with it, and a haze stands round it while it lasts. */
    static void crisis(ServerLevel sl, LivingEntity victim) {
        int run = ++runs, step = 260;
        CRISES.put(victim.getUUID(), run);
        puff(sl, CLOUD, chest(victim), 1.5f * wide(victim), 0.4f, 24);
        ParticleShapes.burst(sl, GERM, chest(victim), 14, 0.03, 0.14);
        sound(sl, victim.position(), "crisis", 1.1f, 1f);
        Later.repeat(sl, 5, 24000, t -> {                                                    // as long as the Crisis really lasts: a Patient Zero has a long one
            boolean over = !victim.isAlive() || victim.level() != sl || CRISES.getOrDefault(victim.getUUID(), 0) != run;
            if (over) {
                CRISES.remove(victim.getUUID(), run);
                return false;
            }
            if (t > 0 && Cases.of(victim).stream().noneMatch(c -> c.stage() == Case.Stage.CRISIS)) {
                CRISES.remove(victim.getUUID(), run);
                ParticleShapes.clearModels(sl, victim, CRISIS_TAG);
                return false;
            }
            if (t % step == 0) inCrisis(sl, victim, step, t == 0);
            if (t % 20 == 0) ParticleShapes.ring(sl, GERM, victim.position().add(0, 0.25, 0), Cases.CRISIS_REACH * 0.85, 4, 0.01);
            return true;
        });
    }

    /** What it looks like for 'ticks': put on again by crisis() as long as it lasts. */
    static void inCrisis(ServerLevel sl, LivingEntity victim, int ticks, boolean first) {
        ParticleShapes.clearModels(sl, victim, CRISIS_TAG);
        ModelFx sores = onSkin(victim, SORES, SORES_BEAST).lifetime(ticks + 6).fade(first ? 3 : 0, 6).tag(CRISIS_TAG).key(0, ModelFx.pose().frame(first ? 0 : 1));
        for (int i = 1; i * 11 <= ticks; i++) sores = sores.key(i * 11, ModelFx.pose().frame(i % 2 == 0 ? 1.15f : 1.9f), ModelFx.Ease.IN_OUT);     // they throb
        wear(sl, victim, sores);
        ModelFx haze = aura(Cases.CRISIS_REACH, 0xC0FFFFFF, ticks + 6).tag(CRISIS_TAG);
        if (!first) haze = haze.noKeys().fade(0, 6);
        ParticleShapes.modelOn(sl, haze, victim, new Vec3(0, 0.04, 0), 0, 0, 0);
        ParticleShapes.modelOn(sl, buzzing(0.55f + 0.45f * wide(victim), ticks).tag(CRISIS_TAG), victim, new Vec3(0, victim.getBbHeight() * 0.85, 0), 0, 0, 0);
    }

    /** Cured by a cleanse, or burned out by fire. */
    static void cured(ServerLevel sl, LivingEntity victim, boolean burned) {
        CRISES.remove(victim.getUUID());
        ParticleShapes.clearModels(sl, victim, CRISIS_TAG);
        ModelFx sores = onSkin(victim, SORES, SORES_BEAST).lifetime(20).fade(0, 10)
                .key(0, ModelFx.pose().frame(1)).key(6, ModelFx.pose().frame(0), ModelFx.Ease.IN);
        wear(sl, victim, burned ? sores.color(0xFF4A3A34) : sores);
        if (burned) {
            puff(sl, CLOUD_DARK, chest(victim), 1.1f * wide(victim), 1.2f, 24);
            ParticleShapes.burst(sl, SpellFx.FIRE_EMBER, chest(victim), 10, 0.03, 0.12);
            Spells.sound(sl, victim.position(), SoundEvents.FIRE_EXTINGUISH, 0.7f, 1.2f);
            return;
        }
        float w = 1.5f * wide(victim);
        ParticleShapes.model(sl, SPLASH.scale(w, 0.9f * tall(victim) + 0.3f, w).lifetime(18).fade(0, 6).key(0, ModelFx.pose().frame(0))
                .key(4, ModelFx.pose().frame(1), ModelFx.Ease.OUT).key(10, ModelFx.pose().frame(2)).key(17, ModelFx.pose().frame(3), ModelFx.Ease.IN), victim.position(), 0, 0, 0);
        ParticleShapes.burst(sl, DROP.color(0xFFFFFFFF).endColor(0x80E6F0F4), chest(victim), 12, 0.08, 0.22);
        sound(sl, victim.position(), "cured", 1f, 1f);
    }

    /** Someone died while ill: motes leave the body. */
    static void sickDeath(ServerLevel sl, LivingEntity victim) {
        CRISES.remove(victim.getUUID());
        Vec3 at = chest(victim);
        RandomSource random = sl.getRandom();
        for (int i = 0; i < 5; i++) {                                                         // they climb out of it and look for someone else
            float out = 0.6f + random.nextFloat() * 0.7f, up = 0.9f + random.nextFloat() * 0.9f;
            ParticleShapes.model(sl, MOTE.scale(0.26f + 0.05f * i).delay(i * 2).lifetime(34).fade(2, 12).spin(9f)
                    .key(0, ModelFx.pose().scale(0.3f)).key(16, ModelFx.pose().up(up).forward(out * 0.4f).scale(1f), ModelFx.Ease.OUT)
                    .key(34, ModelFx.pose().up(up + 0.5f).forward(out * 2f), ModelFx.Ease.IN), at, i * 72 + random.nextFloat() * 40, 0, 0);
        }
        puff(sl, CLOUD, at, 1.3f * wide(victim), 0.6f, 26);
        ParticleShapes.model(sl, buzzing(1f, 70), victim.position().add(0, 0.7, 0), 0, 0, 0);
        ParticleShapes.burst(sl, GERM, at, 14, 0.03, 0.12);
        sound(sl, at, "flies", 0.9f, 1f);
    }

    /** One symptom does its work, seen and heard on the victim: Trait id ("cough", "fever", "weightlessness"...). */
    static void symptom(Case c, String id) {
        if (!(c.victim.level() instanceof ServerLevel sl)) return;
        if (id.equals("tumours")) SecondLawFxSymptoms.growth(sl, c.victim, Math.min(1f, c.number("growth") / Symptoms.TUMOUR_MOST), c.power() > 1);
        else SecondLawFxSymptoms.show(sl, c.victim, id, c.power() > 1);
    }

    /** Tumours burst ('radius' blocks). */
    static void burst(ServerLevel sl, Vec3 at, double radius) {
        ParticleShapes.model(sl, TUMOUR.scale(1.5f).lifetime(7).fade(0, 2).key(0, ModelFx.pose().frame(1).scale(0.8f))
                .key(4, ModelFx.pose().frame(2).scale(1.25f), ModelFx.Ease.IN).key(7, ModelFx.pose().scale(1.9f)), at, 0, 0, 0);
        Later.run(sl, 4, () -> {
            puff(sl, CLOUD, at.add(0, 0.5, 0), (float) radius * 0.8f, 0.3f, 22);
            puff(sl, CLOUD_DARK, at.add(0, 0.3, 0), (float) radius * 0.55f, 0.8f, 28);
            ParticleShapes.burst(sl, DROP, at.add(0, 0.5, 0), 26, 0.15, 0.5);
            ParticleShapes.burst(sl, GERM, at.add(0, 0.5, 0), 20, 0.08, 0.3);
        });
        wave(sl, floorUnder(sl, at), radius, 4);
        sound(sl, at, "ulcer_burst", 1.5f, 0.75f);
    }

    /** Something jumps from one body to another (Storm in the Lungs: spark = true; anything else: a trail of motes). */
    static void leap(ServerLevel sl, LivingEntity from, LivingEntity to, boolean spark) {
        Vec3 a = chest(from), b = chest(to), way = b.subtract(a);
        if (!spark) {
            travels(sl, MOTE.scale(0.3f).spin(12f), from, to, 10, 0.6f);
            ParticleShapes.slashBetween(sl, STRING, a, b);
            return;
        }
        Vec3 last = a;
        SlashFx bolt = SlashFx.line("slash/smooth").color(0xF0F2E25A).core(0xFFFFFFFF).width(0.13f).taper(SlashFx.Taper.UNIFORM).lifetime(7).sweep(1);
        for (int i = 1; i <= 4; i++) {
            Vec3 next = i == 4 ? b : a.add(way.scale(i / 4.0)).add(SpellFx.jitter(Math.min(0.7, way.length() * 0.2)));
            ParticleShapes.slashBetween(sl, bolt.delay(i / 2), last, next);
            last = next;
        }
        ParticleShapes.burst(sl, GERM.color(0xFFFFF7B0).endColor(0x00B7C23A).glow(), b, 6, 0.05, 0.18);
        Spells.sound(sl, b, SoundEvents.TRIDENT_RETURN, 0.5f, 1.8f);
    }

    /** A model goes from one body into another in an arc and arrives after 'ticks', however the other one moves. */
    static void travels(ServerLevel sl, ModelFx model, LivingEntity from, LivingEntity to, int ticks, float arc) {
        Vec3 a = chest(from), b = chest(to), way = b.subtract(a);
        float length = (float) way.multiply(1, 0, 1).length(), climb = (float) way.y;
        ParticleShapes.modelOn(sl, model.lifetime(ticks + 3).fade(1, 3)
                .key(0, ModelFx.pose().forward(-length)).key(ticks, ModelFx.pose().forward(0), ModelFx.Ease.IN_OUT)
                .during(0, 0, ModelFx.pose().up(-climb)).during(0, ticks / 2, ModelFx.pose().up(-climb / 2 + arc), ModelFx.Ease.OUT)
                .during(ticks / 2, ticks, ModelFx.pose().up(0), ModelFx.Ease.IN), to, b.subtract(to.position()), Spells.yawOf(way), 0, 0);
    }

    /** A sample was taken. */
    static void sample(ServerLevel sl, ServerPlayer player, LivingEntity from, String id) {
        Vec3 over = over(from, 0.7);
        ParticleShapes.modelOn(sl, VIAL.scale(1.3f).lifetime(30).fade(2, 4).tag("sl_sample").spin(5f)
                .key(0, ModelFx.pose().scale(0.2f).up(-0.6f)).key(10, ModelFx.pose().scale(1f).up(0), ModelFx.Ease.OUT_BACK).key(28, ModelFx.pose().up(0.15f)), from, over, 0, 0, 0);
        for (int i = 0; i < 4; i++) {                                                         // the germs go into it
            ParticleShapes.modelOn(sl, MOTE.scale(0.18f).delay(i * 3).lifetime(14).fade(1, 2).spin(14f).key(0, ModelFx.pose().forward(0.9f).up(-0.7f))
                    .key(13, ModelFx.pose().forward(0).up(0).scale(0.3f), ModelFx.Ease.IN), from, over, i * 90, 0, 0);
        }
        Later.run(sl, 26, () -> {
            if (!player.isAlive() || player.level() != sl) return;
            Vec3 at = from.position().add(over), way = player.position().add(0, 1.1, 0).subtract(at);
            float length = (float) way.multiply(1, 0, 1).length();
            ParticleShapes.modelOn(sl, VIAL.scale(0.9f).lifetime(18).fade(0, 3).spin(20f)
                    .key(0, ModelFx.pose().forward(-length).up((float) -way.y)).key(15, ModelFx.pose().forward(0).up(0).scale(0.4f), ModelFx.Ease.IN_OUT),
                    player, new Vec3(0, 1.1, 0), Spells.yawOf(way), 0, 0);
        });
        sound(sl, from.position(), "sample", 1f, 1f);
        SpellFx.soundFor(player, player.position(), ModSounds.secondLaw("sample"), 0.6f, 1.25f);
    }

    // =========================
    // Rot
    // =========================

    private static int flakeColor(LivingEntity target) {
        return BodyKind.of(target) == BodyKind.CONSTRUCT ? RUST : DUST;
    }

    static void rotStage(ServerLevel sl, LivingEntity target, Rot.Stage before, Rot.Stage now) {
        crusted(sl, target, now);
        if (now.ordinal() <= before.ordinal()) return;                                        // it got better: purified() has shown that
        int stage = now.ordinal();                                                            // 1 spoiled, 2 declining, 3 failing, 4 ended
        float size = 0.62f * signSize(target);
        ModelFx apple = APPLE.scale(size).lifetime(48).fade(1, 10)
                .key(0, ModelFx.pose().frame(Math.max(0, stage - 2)).scale(0.3f).up(-0.2f)).key(6, ModelFx.pose().scale(1f).up(0), ModelFx.Ease.OUT_BACK)
                .key(13, ModelFx.pose().scale(0.86f)).key(14, ModelFx.pose().frame(stage - 1).scale(1.18f)).key(19, ModelFx.pose().scale(1f), ModelFx.Ease.OUT)
                .key(48, ModelFx.pose().yaw(70));
        showOver(sl, target, apple, 0.25);
        ParticleFx flakes = FLAKE.color(flakeColor(target));
        Later.run(sl, 13, () -> {
            if (target.level() != sl) return;
            ParticleShapes.burst(sl, flakes, target.position().add(over(target, 0.5)), 5 + stage * 3, 0.03, 0.12);
            ParticleShapes.burst(sl, flakes, chest(target), 4 + stage * 3, 0.03, 0.13);
            ParticleShapes.burst(sl, DUST_PUFF, chest(target), 2 + stage, 0.01, 0.05);
        });
        if (now == Rot.Stage.ENDED) {
            SpellFx.shockRing(sl, target.position(), 1.6 * wide(target), 0xC0B5AB97, 14, 13);
            flies(sl, target, 90);
        }
        sound(sl, target.position(), "rot", 0.7f + 0.15f * stage, 1.25f - 0.15f * stage);
    }

    /** The patches on its skin: more and larger at every stage. */
    private static void crusted(ServerLevel sl, LivingEntity target, Rot.Stage stage) {
        ParticleShapes.clearModels(sl, target, CRUST_TAG);
        if (stage == Rot.Stage.NONE || !target.isAlive()) {
            CRUSTED.remove(target.getUUID());
            return;
        }
        CRUSTED.put(target.getUUID(), new Crusted(stage, sl.getGameTime() + CRUST_TICKS));
        ModelFx crust = onSkin(target, CRUST, CRUST_BEAST).lifetime(CRUST_TICKS + 45).fade(6, 6).tag(CRUST_TAG).key(0, ModelFx.pose().frame(stage.ordinal() - 1));
        wear(sl, target, BodyKind.of(target) == BodyKind.CONSTRUCT ? crust.color(0xFFE0905C) : crust);
    }

    /** Once a second for everything that has any. Keep it light. */
    static void rotting(ServerLevel sl, LivingEntity target, float rot) {
        Rot.Stage stage = Rot.stage(target);
        Crusted shown = CRUSTED.get(target.getUUID());
        if (stage != Rot.Stage.NONE && (shown == null || shown.stage != stage || sl.getGameTime() >= shown.until)) {
            if (CRUSTED.size() > 400) CRUSTED.values().removeIf(old -> old.until < sl.getGameTime());
            crusted(sl, target, stage);
        }
        int count = stage == Rot.Stage.NONE ? (sl.getRandom().nextInt(3) == 0 ? 1 : 0) : stage.ordinal() >= 3 ? 2 : 1;
        for (int i = 0; i < count; i++) {
            Vec3 at = target.position().add((sl.getRandom().nextDouble() - 0.5) * target.getBbWidth() * 1.1, target.getBbHeight() * (0.3 + sl.getRandom().nextDouble() * 0.65),
                    (sl.getRandom().nextDouble() - 0.5) * target.getBbWidth() * 1.1);
            ParticleShapes.spawn(sl, FLAKE.color(flakeColor(target)), at, SpellFx.jitter(0.02));
        }
    }

    static void purified(ServerLevel sl, LivingEntity target) {
        ParticleShapes.model(sl, SPLASH.color(0xFFFFF3C4).scale(1.4f * wide(target), 0.8f * tall(target) + 0.3f, 1.4f * wide(target)).unshaded().lifetime(20).fade(1, 8)
                .key(0, ModelFx.pose().frame(0).up(0)).key(6, ModelFx.pose().frame(1), ModelFx.Ease.OUT).key(20, ModelFx.pose().frame(2).up(target.getBbHeight() * 0.6f)), target.position(), 0, 0, 0);
        ParticleShapes.burst(sl, FLAKE.color(0xFFFFF6D8).endColor(0x00FFE9A0).glow().gravity(-0.03f), chest(target), 12, 0.03, 0.1);
        sound(sl, target.position(), "cured", 0.8f, 1.3f);
    }

    // =========================
    // Key 1: Patient
    // =========================

    /** The sore bursts out to 'radius', then an aura of 'aura' blocks stays round the caster for 'ticks'. */
    static void ulcer(ServerLevel sl, LivingEntity caster, double radius, double aura, int ticks) {
        ParticleShapes.clearModels(sl, caster, ULCER_TAG);
        float k = tall(caster);
        wear(sl, caster, onSkin(caster, SORES, SORES_BEAST).lifetime(ticks).fade(0, 14).tag(ULCER_TAG)
                .key(0, ModelFx.pose().frame(0)).key(4, ModelFx.pose().frame(2), ModelFx.Ease.OUT).key(6, ModelFx.pose().frame(3), ModelFx.Ease.IN)
                .key(24, ModelFx.pose().frame(3)).key(44, ModelFx.pose().frame(0.3f)));
        // the big one, on the breast bone: it stands out to the front
        ParticleShapes.modelOnTurning(sl, SORE_BIG.scale(0.62f * k).lifetime(ticks).fade(1, 14).tag(ULCER_TAG).unseenByWearer()
                .key(0, ModelFx.pose().forward(caster.getBbWidth() * 0.22f).pitch(90).frame(0).scale(0.6f)).key(4, ModelFx.pose().frame(2).scale(1.1f), ModelFx.Ease.OUT)
                .key(6, ModelFx.pose().frame(3).scale(1f), ModelFx.Ease.IN), caster, new Vec3(0, caster.getBbHeight() * 0.68, 0), 0, 0, 0);
        wave(sl, caster.position(), radius, 4);
        ParticleShapes.modelOn(sl, aura(aura, 0xFFFFFFFF, Math.max(1, ticks - 6)).delay(6).tag(ULCER_TAG), caster, new Vec3(0, 0.05, 0), 0, 0, 0);
        ParticleShapes.modelOn(sl, buzzing(1f, ticks).tag(ULCER_TAG), caster, new Vec3(0, caster.getBbHeight() * 0.7, 0), 0, 0, 0);
        Later.run(sl, 4, () -> {
            Vec3 at = chest(caster).add(Spells.flatLook(caster).scale(0.3));
            puff(sl, CLOUD, at, 1.5f * k, 0.3f, 20);
            ParticleShapes.burst(sl, DROP, at, 16, 0.12, 0.35);
            ParticleShapes.burst(sl, GERM, at, 16, 0.05, 0.2);
        });
        sound(sl, caster.position(), "ulcer_burst", 1.2f, 1f);
    }

    /** Fires the glob: 16 blocks, first enemy in the way. 'hit' gets whom it hit. */
    static void spit(LivingEntity caster, ServerLevel sl, double range, Consumer<LivingEntity> hit) {
        Vec3 from = mouth(caster), look = caster.getLookAngle();
        Shot.of(GLOB.scale(0.62f).spin(9f)).speed(1.5).range(range).width(0.35).tip(0.2)
                .onHit((target, at) -> {
                    float yaw = Spells.yawOf(look.scale(-1));
                    ParticleShapes.modelOn(sl, SPLAT.scale(0.75f * signSize(target)).lifetime(44).fade(0, 14)            // it sticks to whoever it hit, facing the way it came
                            .key(0, ModelFx.pose().pitch(90).scale(0.3f).forward(0.12f)).key(3, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK)
                            .key(44, ModelFx.pose().up(-0.22f), ModelFx.Ease.IN), target, at.subtract(target.position()), yaw, 0, 0);
                    hit.accept(target);
                })
                .onEnd((at, hitBlock) -> {
                    if (hitBlock) ParticleShapes.modelAlong(sl, SPLAT.scale(0.8f).lifetime(60).fade(0, 16).key(0, ModelFx.pose().scale(0.3f)).key(3, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK),
                            at.subtract(look.scale(0.06)), look.scale(-1));
                    ParticleShapes.burst(sl, DROP, at, 12, 0.08, 0.25);
                    ParticleShapes.burst(sl, GERM, at, 6, 0.02, 0.1);
                    Spells.sound(sl, at, SoundEvents.SLIME_BLOCK_BREAK, 0.8f, SpellFx.wobble(1.2f));
                })
                .fire(caster, sl, from, look);
        ParticleShapes.cone(sl, DROP, from, look, 24, 6, 0.15, 0.4);
        sound(sl, from, "sneeze_spit", 1f, 1f);
    }

    /** The hand is coated: 'hits' left (0: it is clean again). */
    static void coated(ServerLevel sl, LivingEntity caster, int hits) {
        boolean was = COATED.containsKey(caster.getUUID());
        ParticleShapes.clearModels(sl, caster, COAT_TAG);
        Vec3 fist = fist(caster);
        if (hits <= 0) {
            COATED.remove(caster.getUUID());
            if (was) ParticleShapes.burst(sl, DROP, fist, 8, 0.02, 0.08);
            return;
        }
        int run = ++runs, every = 400;
        COATED.put(caster.getUUID(), run);
        Later.repeat(sl, 20, 24000, t -> {
            if (!caster.isAlive() || caster.level() != sl || COATED.getOrDefault(caster.getUUID(), 0) != run) {
                COATED.remove(caster.getUUID(), run);
                return false;
            }
            if (t >= 200 && WeaponCoat.charges(caster, COAT_NAME) <= 0) {          // it dried up unused
                coated(sl, caster, 0);
                return false;
            }
            if (t % every != 0) return true;
            ParticleShapes.clearModels(sl, caster, COAT_TAG);                                  // put on again, for whoever came near since
            film(sl, caster, Math.min(hits, 5), every + 5, t == 0);
            return true;
        });
        if (was) return;
        ParticleShapes.burst(sl, DROP, fist, 10, 0.03, 0.12);
        ParticleShapes.burst(sl, GERM, fist, 6, 0.01, 0.06);
        sound(sl, fist, "sneeze_spit", 0.7f, 0.7f);
    }

    /** Where the fist hangs at rest. */
    private static Vec3 fist(LivingEntity caster) {
        double side = caster.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        return caster.position().add(0, caster.getBbHeight() * 0.42, 0).add(Spells.rightOf(caster).scale(0.36 * tall(caster) * side)).add(Spells.flatLook(caster).scale(0.12));
    }

    /** A drop hangs from it for each blow it is still good for: beside the body for the others, before their own eyes for the caster. */
    private static void film(ServerLevel sl, LivingEntity caster, int hits, int ticks, boolean first) {
        float k = tall(caster), side = caster.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        ModelFx film = COAT.lifetime(ticks).fade(first ? 4 : 0, 0).tag(COAT_TAG);
        ParticleShapes.modelOnTurning(sl, film.scale(0.62f * k).unseenByWearer().key(0, ModelFx.pose().frame(hits).right(0.35f * k * side).forward(0.12f * k).pitch(8)),
                caster, new Vec3(0, 0.76 * k, 0), 0, 0, 0);
        if (caster instanceof ServerPlayer player) {
            ParticleShapes.modelOnFor(player, film.scale(0.5f).turningWithHead().firstPersonOnly().key(0, ModelFx.pose().frame(hits).right(0.46f * side).forward(0.62f).up(-0.44f).pitch(-14).yaw(-8 * side)),
                    player, new Vec3(0, player.getEyeHeight() - player.getBbHeight(), 0), 0, 0, 0);
        }
    }

    static void coatedHit(ServerLevel sl, LivingEntity target) {
        ParticleShapes.modelOnTurning(sl, SPLAT.scale(0.6f * signSize(target)).lifetime(24).fade(0, 8)
                .key(0, ModelFx.pose().pitch(90).forward(target.getBbWidth() * 0.32f).scale(0.3f)).key(3, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK),
                target, new Vec3(0, target.getBbHeight() * 0.65, 0), 0, 0, 0);
        ParticleShapes.burst(sl, DROP, chest(target), 8, 0.06, 0.2);
        ParticleShapes.burst(sl, GERM, chest(target), 4, 0.02, 0.08);
        Spells.sound(sl, chest(target), SoundEvents.SLIME_BLOCK_HIT, 0.8f, SpellFx.wobble(0.9f));
    }

    /** A chest, water or an item was tainted. */
    static void tainted(ServerLevel sl, Vec3 at) {
        float yaw = sl.getRandom().nextFloat() * 360;
        Vec3 top = Math.abs(at.y - Math.floor(at.y) - 0.5) < 1.0e-3 ? at.add(0, 0.42, 0) : at;      // the middle of a block: on top of it
        ParticleShapes.model(sl, TAINT.scale(1.15f).lifetime(110).fade(2, 30)
                .key(0, ModelFx.pose().scale(0.15f)).key(16, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK), top.add(0, 0.03, 0), yaw, 0, 0);
        puff(sl, CLOUD, top.add(0, 0.3, 0), 0.8f, 0.5f, 22);
        ParticleShapes.model(sl, buzzing(0.8f, 80), top.add(0, 0.6, 0), 0, 0, 0);
        ParticleShapes.burst(sl, DROP, top.add(0, 0.2, 0), 10, 0.05, 0.16);
        ParticleShapes.burst(sl, GERM, top.add(0, 0.2, 0), 8, 0.02, 0.08);
        sound(sl, top, "sneeze_spit", 0.8f, 0.8f);
    }

    static void sickbed(ServerLevel sl, LivingEntity caster, int ticks) {
        ParticleShapes.clearModels(sl, caster, BED_TAG);
        bed(sl, caster, BED.lifetime(ticks + 10).tag(BED_TAG).fade(2, 4)
                .key(0, ModelFx.pose().up(0.5f).scale(0.75f)).key(7, ModelFx.pose().up(0).scale(1f), ModelFx.Ease.OUT_BOUNCE));
        ParticleShapes.burst(sl, DUST_PUFF, caster.position().add(0, 0.2, 0), 6, 0.02, 0.07);
        sound(sl, caster.position(), "bed_creak", 1f, 1f);
    }

    /** The bed under whoever lies there: a player lies on the belly with the head ahead, a mob on its back, as the game draws them. */
    private static void bed(ServerLevel sl, LivingEntity caster, ModelFx bed) {
        Vec3 head = Spells.flatLook(caster), offset = new Vec3(0, 0.02, 0);
        float k = tallStanding(caster);
        if (!(caster instanceof Player)) {                                                    // on its back (Pose.SLEEPING, SecondLawPatient.bedPose)
            double turn = Math.toRadians(caster.yBodyRot);
            head = new Vec3(-Math.cos(turn), 0, Math.sin(turn));
            offset = head.scale(0.85 * k);
        } else {                                                                               // on the belly (Pose.SWIMMING)
            offset = head.scale(-0.1).add(0, 0.19, 0);
        }
        ParticleShapes.modelOn(sl, bed.scale(k, Math.min(k, 1.3f), k), caster, offset, Spells.yawOf(head.scale(-1)), 0, 0);
    }

    /** How much bigger than a player it is when it stands: lying down it is low. */
    private static float tallStanding(LivingEntity one) {
        return one instanceof Player ? 1f : Mth.clamp(one.getType().getHeight() / 1.9f, 0.5f, 3f);
    }

    /** Each second in it. */
    static void sickbedBreath(ServerLevel sl, LivingEntity caster) {
        Vec3 at = caster.position().add(0, 0.55, 0);
        puff(sl, CLOUD, at.add(Spells.flatLook(caster).scale(0.6)), 0.5f, 0.7f, 22);
        ParticleShapes.modelOn(sl, MOTE.scale(0.24f).lifetime(20).fade(3, 5).spin(10f)                        // one more of them
                .key(0, ModelFx.pose().up(0.9f).forward(0.6f)).key(20, ModelFx.pose().up(0.05f).forward(0).scale(0.5f), ModelFx.Ease.IN_OUT), caster, new Vec3(0, 0.45, 0), sl.getRandom().nextFloat() * 360, 0, 0);
        ParticleShapes.burst(sl, GERM, at, 3, 0.01, 0.04);
        sound(sl, at, "bed_creak", 0.35f, 1.2f);
    }

    static void sickbedEnd(ServerLevel sl, LivingEntity caster) {
        ParticleShapes.clearModels(sl, caster, BED_TAG);
        ParticleShapes.model(sl, BED.lifetime(14).fade(0, 9).key(14, ModelFx.pose().up(-0.7f), ModelFx.Ease.IN),
                caster.position().add(0, 0.05, 0), Spells.yawOf(Spells.flatLook(caster).scale(-1)), 0, 0);
        ParticleShapes.burst(sl, DUST_PUFF, caster.position().add(0, 0.3, 0), 6, 0.02, 0.08);
        sound(sl, caster.position(), "bed_creak", 0.8f, 0.85f);
    }

    // =========================
    // Key 2: Office
    // =========================

    static void takeOffice(ServerLevel sl, LivingEntity caster, List<LivingEntity> staff) {
        ParticleShapes.clearModels(sl, caster, OFFICE_TAG);
        float k = signSize(caster);
        Vec3 feet = caster.position();
        ParticleShapes.modelOn(sl, STAMP.scale(1.5f * k).lifetime(26).fade(2, 6)                                // it comes down over the caster, and goes up again
                .key(0, ModelFx.pose().up(2.6f)).key(4, ModelFx.pose().up(2.9f), ModelFx.Ease.OUT).key(9, ModelFx.pose().up(0), ModelFx.Ease.IN)
                .key(13, ModelFx.pose().up(0)).key(26, ModelFx.pose().up(1.9f), ModelFx.Ease.IN_OUT), caster, over(caster, 0.12), caster.getYRot() + 180, 0, 0);
        ParticleShapes.model(sl, SEAL.scale(2.1f * wide(caster)).delay(9).lifetime(90).fade(0, 34)
                .key(0, ModelFx.pose().scale(1.12f)).key(3, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), feet.add(0, 0.04, 0), caster.getYRot() + 180, 0, 0);
        showOver(sl, caster, popping(NAME_PLATE, 0.72f * k, 110).delay(15).tag(OFFICE_TAG), 0.28);
        Later.run(sl, 9, () -> {
            sound(sl, feet, "stamp", 1.4f, 0.85f);
            SpellFx.shockRing(sl, feet, 3, 0xA0A8322C, 9, 0);
            ParticleShapes.burst(sl, SCRAPS, chest(caster), 12, 0.08, 0.25);
            ParticleShapes.ring(sl, INK_DROP, feet.add(0, 0.1, 0), 1.6, 14, 0.08);
        });
        Later.each(sl, staff.subList(0, Math.min(16, staff.size())), 16, 2, one -> {                              // everyone who works for them gets a card
            if (!one.isAlive() || one.level() != sl) return;
            showOver(sl, one, popping(CHART_CARD, 0.55f * signSize(one), 60), 0.45);
            showOver(sl, one, SEAL_STANDING.scale(0.34f * signSize(one)).delay(8).lifetime(52).fade(0, 8)
                    .key(0, ModelFx.pose().forward(0.06f).scale(2f)).key(3, ModelFx.pose().scale(1f), ModelFx.Ease.IN), 0.45);
            sound(sl, one.position(), "paper", 0.4f, 1.2f);
        });
        sound(sl, feet, "paper", 0.9f, 1f);
    }

    static void pendingApproval(ServerLevel sl, LivingEntity caster, LivingEntity enemy, int ticks) {
        ParticleShapes.clearModels(sl, enemy, FILE_TAG);
        travels(sl, SCRAP.scale(0.9f).spin(24f), caster, enemy, 7, 0.4f);
        Later.run(sl, 6, () -> {
            if (!enemy.isAlive() || enemy.level() != sl) return;
            int left = Math.max(10, ticks - 6);
            if (upright(enemy)) {                                                             // on its chest and on its back, so nobody misses it
                float k = tall(enemy);
                for (int side = 0; side < 2; side++) {
                    ParticleShapes.modelOnTurning(sl, FILE.scale(0.62f * k).lifetime(left).fade(0, 8).tag(FILE_TAG)
                            .key(0, ModelFx.pose().forward(1.1f)).key(3, ModelFx.pose().forward(0.19f * k), ModelFx.Ease.IN)
                            .key(5, ModelFx.pose().roll(7)).key(8, ModelFx.pose().roll(-5)).key(11, ModelFx.pose().roll(0)), enemy, new Vec3(0, enemy.getBbHeight() * 0.79, 0), side * 180, 0, 0);
                }
            } else {
                ParticleShapes.modelOn(sl, popping(FILE, 0.75f * signSize(enemy), left).spin(1.4f).tag(FILE_TAG), enemy, over(enemy, 0.95), 0, 0, 0);
            }
            sound(sl, enemy.position(), "stamp", 0.9f, 1.3f);
            ParticleShapes.burst(sl, SCRAPS, chest(enemy), 8, 0.05, 0.18);
        });
        sound(sl, caster.position(), "paper", 1f, 0.9f);
    }

    /** A sheet's place over the head: the first in the middle, the next beside it, then a second row. */
    private static ModelFx.Pose placeOf(int place) {
        return ModelFx.pose().right(place % 3 == 0 ? 0 : place % 3 == 1 ? 0.78f : -0.78f).up(place / 3 * 1.02f);
    }

    /** A blow is filed over whoever it hit: a sheet with a clock, for 'ticks'. */
    static void filed(ServerLevel sl, LivingEntity victim, int ticks) {
        long now = sl.getGameTime();
        if (SHEETS.size() > 200) SHEETS.values().removeIf(old -> old.stream().allMatch(sheet -> sheet.due < now - 5));      // they died under them
        List<Sheet> sheets = SHEETS.computeIfAbsent(victim.getUUID(), id -> new ArrayList<>());
        sheets.removeIf(sheet -> sheet.due < now - 5);
        int place = 0;
        while (place < MOST_SHEETS && taken(sheets, place)) place++;
        sheets.add(new Sheet(place, now + ticks));
        if (place >= MOST_SHEETS) return;                                                     // the pile is high enough to see
        float size = 0.95f;
        String tag = "sl_sheet_" + place;
        ModelFx sheet = SHEET_FILED.scale(size).lifetime(ticks + 4).fade(1, 0).tag(tag).key(0, placeOf(place).forward(0.5f).scale(0.3f)).key(4, ModelFx.pose().scale(1f).forward(0), ModelFx.Ease.OUT_BACK);
        ModelFx hand = CLOCK_HAND.scale(size).lifetime(ticks + 4).fade(1, 0).tag(tag).key(0, placeOf(place).forward(0.5f).scale(0.3f)).key(4, ModelFx.pose().scale(1f).forward(0), ModelFx.Ease.OUT_BACK);
        for (int t = 5, step = Math.max(5, ticks / 50 + 1); t + step <= ticks; t += step) {                                             // it goes round once, tick by tick
            hand = hand.during(t, t + 1, ModelFx.pose().roll(-360f * t / ticks));
        }
        showOver(sl, victim, sheet, 0.62);
        showOver(sl, victim, hand, 0.62 - 2.6 / 16 * size);
        sound(sl, victim.position(), "paper", 0.7f, 1.15f);
    }

    private static boolean taken(List<Sheet> sheets, int place) {
        for (Sheet sheet : sheets) if (sheet.place == place) return true;
        return false;
    }

    /** Takes the oldest sheet down: where it hung. */
    private static int takeDown(ServerLevel sl, LivingEntity victim) {
        List<Sheet> sheets = SHEETS.get(victim.getUUID());
        if (sheets == null || sheets.isEmpty()) return 0;
        Sheet sheet = sheets.remove(0);
        if (sheets.isEmpty()) SHEETS.remove(victim.getUUID());
        if (sheet.place < MOST_SHEETS) ParticleShapes.clearModels(sl, victim, "sl_sheet_" + sheet.place);
        return Math.min(sheet.place, MOST_SHEETS - 1);
    }

    static void denied(ServerLevel sl, LivingEntity victim) {
        ModelFx.Pose at = placeOf(takeDown(sl, victim));
        float size = 0.95f;
        showOver(sl, victim, SHEET_DENIED.scale(size).lifetime(11).key(0, at.scale(1.6f)).key(3, ModelFx.pose().scale(1f), ModelFx.Ease.IN)
                .key(5, ModelFx.pose().roll(4)).key(7, ModelFx.pose().roll(-3)).key(10, ModelFx.pose().roll(0)), 0.62);
        for (int side = -1; side <= 1; side += 2) {                                           // torn in two, and each half falls its own way
            showOver(sl, victim, (side > 0 ? DENIED_LEFT : DENIED_RIGHT).scale(size).delay(11).lifetime(24).fade(0, 8).key(0, at)
                    .during(0, 6, ModelFx.pose().roll(18 * side), ModelFx.Ease.OUT).during(6, 24, ModelFx.pose().roll(95 * side))
                    .during(0, 24, ModelFx.pose().forward(0.25f * side), ModelFx.Ease.OUT)
                    .key(5, sideways(at, 0.16f * side)).key(24, sideways(at, 0.75f * side)).during(5, 24, sunk(at, -1.5f), ModelFx.Ease.IN), 0.62);
        }
        Vec3 where = victim.position().add(over(victim, 0.7));
        Later.run(sl, 3, () -> ParticleShapes.burst(sl, INK_DROP, where, 6, 0.04, 0.14));
        Later.run(sl, 11, () -> {
            ParticleShapes.burst(sl, SCRAPS, where, 10, 0.05, 0.18);
            sound(sl, where, "paper", 0.9f, 1.35f);
        });
        sound(sl, victim.position(), "denied", 1.1f, 1f);
    }

    private static ModelFx.Pose sideways(ModelFx.Pose from, float by) {
        return ModelFx.pose().right(from.right() + by);
    }

    private static ModelFx.Pose sunk(ModelFx.Pose from, float by) {
        return ModelFx.pose().up(from.up() + by);
    }

    static void approved(ServerLevel sl, LivingEntity victim) {
        ModelFx.Pose at = placeOf(takeDown(sl, victim));
        showOver(sl, victim, SHEET_APPROVED.scale(0.95f).lifetime(17).fade(0, 3).key(0, at.scale(1.5f)).key(3, ModelFx.pose().scale(1f), ModelFx.Ease.IN)
                .key(9, ModelFx.pose().up(0.25f).right(0)).key(16, ModelFx.pose().up(-1.3f).pitch(-70).scale(0.45f), ModelFx.Ease.IN), 0.62);
        Later.run(sl, 15, () -> {
            if (!victim.isAlive() || victim.level() != sl) return;
            ParticleShapes.burst(sl, SCRAPS, chest(victim), 8, 0.06, 0.2);
        });
        sound(sl, victim.position(), "stamp", 1f, 1.1f);
    }

    /** Over the head of whoever stands at the top of a chart, and of whoever hangs under them. */
    private static final double CARD_ABOVE = 0.55;

    static void passItDown(ServerLevel sl, LivingEntity caster, int ticks) {
        ParticleShapes.clearModels(sl, caster, CHART_TAG);
        ParticleShapes.modelOn(sl, popping(CHART_TOP, 0.7f * signSize(caster), ticks).tag(CHART_TAG).spin(1.6f), caster, over(caster, CARD_ABOVE + 0.35), caster.getYRot() + 180, 0, 0);
        showOver(sl, caster, CHART.scale(0.9f * signSize(caster)).lifetime(26).fade(1, 8).key(0, ModelFx.pose().scale(0.2f)).key(6, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK)
                .key(26, ModelFx.pose().up(0.2f).scale(1.7f), ModelFx.Ease.IN), 0.3);                  // the whole of it unfolds and goes out to the staff
        List<LivingEntity> under = new ArrayList<>();
        Later.repeat(sl, 5, Math.max(1, ticks), t -> {
            if (!caster.isAlive() || caster.level() != sl) return false;
            if (t % 40 == 0) {
                List<LivingEntity> staff = SecondLawOffice.staff(caster);
                for (LivingEntity one : staff.subList(0, Math.min(MOST_LINES, staff.size()))) {
                    if (under.contains(one)) continue;
                    if (under.size() >= MOST_LINES) break;
                    under.add(one);
                    ParticleShapes.clearModels(sl, one, CHART_TAG);
                    ParticleShapes.modelOn(sl, popping(CHART_CARD, 0.5f * signSize(one), Math.max(12, ticks - t)).tag(CHART_TAG).spin(1.6f), one, over(one, CARD_ABOVE), 0, 0, 0);
                }
            }
            for (LivingEntity one : under) if (one.isAlive() && one.level() == sl) ruled(sl, caster, one, RULED);
            return true;
        });
        sound(sl, caster.position(), "paper", 1f, 0.85f);
        sound(sl, caster.position(), "stamp", 0.7f, 1.4f);
    }

    /** From the box over one to the box over the other as a chart is ruled: down, across, down. */
    private static void ruled(ServerLevel sl, LivingEntity from, LivingEntity to, SlashFx line) {
        Vec3 a = from.position().add(over(from, CARD_ABOVE + 0.1)), b = to.position().add(over(to, CARD_ABOVE + 0.18));
        double level = Math.max(a.y, b.y) + 0.12;
        Vec3 high = new Vec3(a.x, level, a.z), there = new Vec3(b.x, level, b.z);
        if (level - a.y > 0.15) ParticleShapes.slashBetween(sl, line, a, high);
        ParticleShapes.slashBetween(sl, line, high, there);
        if (level - b.y > 0.15) ParticleShapes.slashBetween(sl, line, there, b);
    }

    static void passed(ServerLevel sl, LivingEntity from, LivingEntity to) {
        ruled(sl, from, to, RULED.width(0.17f).color(0xFFC9524A).core(0xC0FFE4D8).lifetime(12).sweep(4));
        travels(sl, SHEET_APPROVED.scale(0.45f).spin(18f), from, to, 8, 1.0f);                                    // the bill goes down the chart
        Later.run(sl, 8, () -> {
            if (!to.isAlive() || to.level() != sl) return;
            showOver(sl, to, SEAL_STANDING.scale(0.6f * signSize(to)).lifetime(22).fade(0, 9)
                    .key(0, ModelFx.pose().scale(1.8f)).key(3, ModelFx.pose().scale(1f), ModelFx.Ease.IN), -0.3);
            ParticleShapes.burst(sl, INK_DROP, chest(to), 6, 0.05, 0.16);
            sound(sl, to.position(), "stamp", 0.6f, 1.25f);
        });
        sound(sl, from.position(), "paper", 0.6f, 1.2f);
    }

    static void loophole(ServerLevel sl, LivingEntity caster, int ticks) {
        ParticleShapes.clearModels(sl, caster, LOOPHOLE_TAG);
        steppedThrough(sl, caster);
        // and a small copy of the page stays at their shoulder until it is needed
        float k = tall(caster);
        ParticleShapes.modelOnTurning(sl, PAGE.scale(0.2f * k).delay(16).lifetime(Math.max(12, ticks - 16)).fade(4, 8).tag(LOOPHOLE_TAG).unseenByWearer()
                .key(0, ModelFx.pose().right(0.62f * k).yaw(150).scale(0.2f)).key(8, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK), caster, new Vec3(0, 1.25 * k, 0), 0, 0, 0);
        sound(sl, caster.position(), "paper", 1.2f, 0.75f);
    }

    /** A page as tall as a door comes at them, and they go through the hole in it. */
    private static void steppedThrough(ServerLevel sl, LivingEntity caster) {
        float k = tall(caster);
        ParticleShapes.model(sl, PAGE.scale(k).lifetime(26).fade(3, 8).key(0, ModelFx.pose().forward(-1.8f * k)).key(16, ModelFx.pose().forward(1.1f * k), ModelFx.Ease.IN_OUT)
                .key(26, ModelFx.pose().forward(1.5f * k).pitch(-14).scale(0.92f), ModelFx.Ease.OUT), caster.position().add(0, -0.35 * k, 0), caster.getYRot() + 180, 0, 0);
        for (int i = 0; i < 4; i++) {                                                          // what was in the hole flies off
            ParticleShapes.model(sl, SCRAP.scale(0.7f * k).lifetime(26).fade(1, 10).delay(i).spin(i % 2 == 0 ? 14f : -11f)
                    .key(26, ModelFx.pose().forward(1.2f + 0.2f * i).up(0.9f - 0.45f * i).pitch(120 + 50 * i), ModelFx.Ease.OUT),
                    caster.position().add(0, 1.1 * k, 0).add(Spells.flatLook(caster).scale(1.5)), caster.getYRot() + 60 + 80 * i, 0, 0);
        }
        Later.run(sl, 9, () -> ParticleShapes.burst(sl, SCRAPS, chest(caster), 14, 0.06, 0.2));
    }

    static void loopholeUsed(ServerLevel sl, LivingEntity caster, int ticks) {
        ParticleShapes.clearModels(sl, caster, LOOPHOLE_TAG);
        wear(sl, caster, TAPE.scale(wide(caster) * BODY, tall(caster) * BODY, wide(caster) * BODY).lifetime(24).fade(1, 9)       // what would bind them comes apart
                .key(0, ModelFx.pose().frame(0).scale(1.5f)).key(4, ModelFx.pose().scale(1f), ModelFx.Ease.IN).key(8, ModelFx.pose().frame(0.7f)).key(24, ModelFx.pose().frame(2), ModelFx.Ease.OUT));
        Later.run(sl, 8, () -> ParticleShapes.burst(sl, SCRAPS.color(RED_INK).endColor(0x00A8322C), chest(caster), 12, 0.08, 0.26));
        steppedThrough(sl, caster);
        float k = tall(caster), w = 0.75f * wide(caster);
        for (int i = 0; i < 3; i++) {                                                          // scraps of the page go round them as long as they are through
            ParticleShapes.modelOn(sl, SCRAP.scale(0.5f * k).delay(12 + i * 3).lifetime(Math.max(12, ticks - 14 - i * 3)).fade(5, 10).tag(LOOPHOLE_TAG)
                    .key(0, ModelFx.pose().forward(w).yaw(0)).during(0, ticks, ModelFx.pose().yaw(ticks * 5f)), caster, new Vec3(0, (0.6 + 0.4 * i) * k, 0), i * 120, 0, 0);
        }
        sound(sl, caster.position(), "paper", 1.3f, 1.1f);
        sound(sl, caster.position(), "denied", 0.7f, 1.3f);
    }

    /** For the viewer alone: over the superior, and lines to whom it commands and strikes next. Called every 10 ticks while they read. */
    static void readSuperior(ServerPlayer viewer, ServerLevel sl, LivingEntity superior, List<LivingEntity> commands, @Nullable LivingEntity next) {
        long now = sl.getGameTime(), last = READ.getOrDefault(viewer.getUUID(), 0L);
        boolean opens = now - last > 30 || now < last;
        READ.put(viewer.getUUID(), now);
        String tag = SUPERIOR_TAG + viewer.getId();
        float size = 0.85f * signSize(superior);
        ModelFx file = DOSSIER.scale(size).lifetime(14).tag(tag);
        if (opens) {
            file = file.fade(1, 0).key(0, ModelFx.pose().scale(0.2f)).key(7, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK);
            SpellFx.soundFor(viewer, viewer.position(), ModSounds.secondLaw("paper"), 0.9f, 0.9f);
        }
        markFor(viewer, superior, file, 0.75, tag);
        for (LivingEntity one : commands.subList(0, Math.min(MOST_LINES, commands.size()))) {
            markFor(viewer, one, CHART_CARD.scale(0.45f * signSize(one)).lifetime(14).tag(tag), 0.4, tag);
        }
        if (next != null && next != viewer) {
            markFor(viewer, next, POINTER.scale(0.5f).lifetime(14).tag(tag).key(0, ModelFx.pose().up(0.35f)).key(5, ModelFx.pose().up(0.05f), ModelFx.Ease.IN).key(10, ModelFx.pose().up(0.35f), ModelFx.Ease.OUT), 0.15, tag);
            ParticleShapes.modelOnFor(viewer, RING_INK.scale(1.1f * wide(next)).lifetime(14).tag(tag), next, new Vec3(0, next.getBbHeight() * 0.55, 0), yawToward(viewer, next.position()), 0, 0);
        }
        Later.repeat(sl, 3, 10, t -> {
            if (viewer.hasDisconnected() || viewer.level() != sl || !superior.isAlive() || superior.level() != sl) return false;
            Vec3 from = superior.position().add(over(superior, 0.3));
            for (LivingEntity one : commands.subList(0, Math.min(MOST_LINES, commands.size()))) {
                if (one.isAlive() && one.level() == sl) lineFor(viewer, RULED.color(0xD02A3144).width(0.05f).lifetime(5), from, one.position().add(over(one, 0.3)));
            }
            if (next != null && next.isAlive() && next.level() == sl) lineFor(viewer, RULED.width(0.1f).taper(SlashFx.Taper.COMET).lifetime(5), chest(superior), next == viewer ? viewer.position().add(0, 0.9, 0) : chest(next));
            return true;
        });
    }

    private static void markFor(ServerPlayer viewer, LivingEntity one, ModelFx model, double above, String tag) {
        clearFor(viewer, one, tag);
        showOverFor(viewer, one, model, above);
    }

    /** A straight line only one player sees (ParticleShapes.slashBetween for one pair of eyes). */
    static void lineFor(ServerPlayer viewer, SlashFx line, Vec3 from, Vec3 to) {
        Vec3 delta = to.subtract(from);
        double length = delta.length();
        if (length < 1.0e-3) return;
        Vec3 dir = delta.scale(1 / length), forward = dir.cross(Math.abs(dir.y) < 0.99 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0)).normalize();
        float pitch = (float) Math.toDegrees(-Math.asin(Mth.clamp(forward.y, -1, 1))), yaw = Spells.yawOf(forward);
        Vec3 right = new Vec3(-Math.cos(Math.toRadians(yaw)), 0, -Math.sin(Math.toRadians(yaw)));
        Vec3 up = right.cross(Vec3.directionFromRotation(pitch, yaw)).normalize();
        float roll = (float) Math.toDegrees(Math.atan2(dir.dot(up), dir.dot(right)));
        ParticleShapes.spawnFor(viewer, line.rotation(yaw, pitch, roll).radius((float) (length / 2)), from.add(to).scale(0.5), Vec3.ZERO);
    }

    // =========================
    // Key 3: Corruption
    // =========================

    static void corrupt(ServerLevel sl, LivingEntity caster, LivingEntity target, int ticks) {
        ParticleShapes.clearModels(sl, target, CORRUPT_TAG);
        Vec3 from = mouth(caster), ear = target.position().add(0, target.getBbHeight() * 0.9, 0);
        ParticleShapes.slashBetween(sl, STRING.color(0xC02A3144).core(0x80B7C23A).width(0.1f).lifetime(18).sweep(10), from, ear);           // a whisper
        for (int i = 0; i < 3; i++) {
            int wait = i * 3;
            Later.run(sl, wait, () -> {
                if (caster.isAlive() && target.isAlive() && target.level() == sl) travels(sl, CLOUD_DARK.scale(0.2f).spin(6f), caster, target, 11, 0.5f);
            });
        }
        showOver(sl, target, SCALES.scale(0.85f * signSize(target)).delay(8).lifetime(56).fade(2, 10).tag(CORRUPT_TAG)
                .key(0, ModelFx.pose().scale(0.2f).frame(0)).key(6, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK).key(14, ModelFx.pose().frame(0.4f)).key(18, ModelFx.pose().frame(0.1f))
                .key(27, ModelFx.pose().frame(2), ModelFx.Ease.OUT_BOUNCE).key(42, ModelFx.pose().roll(0)).key(56, ModelFx.pose().roll(-75).up(-0.3f), ModelFx.Ease.IN), 0.1);
        Later.repeat(sl, 20, Math.max(1, ticks), t -> {                                          // something dark keeps coming out of its head
            if (!target.isAlive() || target.level() != sl) return false;
            if (t >= 40) ParticleShapes.modelOn(sl, CLOUD_DARK.scale(0.3f * signSize(target)).lifetime(22).fade(3, 12).spin(3f)
                    .key(0, ModelFx.pose().scale(0.4f)).key(22, ModelFx.pose().scale(1f).up(0.55f), ModelFx.Ease.OUT), target, new Vec3(0, target.getBbHeight() + 0.05, 0), t * 47, 0, 0);
            return true;
        });
        sound(sl, target.position(), "hollow", 1f, 1.15f);
    }

    /** What is worn on the face: its size follows the head. */
    private static ModelFx onFace(LivingEntity target, ModelFx model) {
        return model.scale(BODY * (upright(target) ? tall(target) : Mth.clamp(target.getBbWidth() / 0.9f, 0.5f, 3f)));
    }

    /** Its face opens, there is nobody in, and it closes again. */
    static void hollowed(ServerLevel sl, LivingEntity target) {
        ParticleShapes.modelOnHead(sl, onFace(target, HOLLOW_FACE).lifetime(58).fade(4, 6).key(0, ModelFx.pose().frame(0)).key(8, ModelFx.pose().frame(0))
                .key(18, ModelFx.pose().frame(3), ModelFx.Ease.OUT_BACK).key(40, ModelFx.pose().frame(3)).key(50, ModelFx.pose().frame(0), ModelFx.Ease.IN), target, 0, 0, 0, 0);
        Later.run(sl, 14, () -> {
            if (!target.isAlive() || target.level() != sl) return;
            Vec3 face = mouth(target).add(0, 0.15, 0);
            ParticleShapes.cone(sl, DUST_PUFF, face, Spells.flatLook(target), 50, 5, 0.03, 0.1);
            ParticleShapes.cone(sl, FLAKE, face, Spells.flatLook(target), 60, 8, 0.03, 0.12);
        });
        sound(sl, target.position(), "hollow", 1f, 1f);
    }

    /** Once a second, for the one it serves alone: it looks the same to everybody else. */
    static void hollowMark(ServerPlayer viewer, LivingEntity target) {
        mark(viewer, target, MASK_HOLLOW, 0.4f);
    }

    /** Lives a little over a second, so that called once a second it never blinks. */
    private static void mark(ServerPlayer viewer, LivingEntity target, ModelFx mask, float size) {
        String tag = MARK_TAG + viewer.getId();
        clearFor(viewer, target, tag);
        showOverFor(viewer, target, mask.scale(size * signSize(target)).lifetime(26).fade(0, 4).tag(tag)
                .key(0, ModelFx.pose().up(0)).key(10, ModelFx.pose().up(0.05f), ModelFx.Ease.IN_OUT).key(20, ModelFx.pose().up(0), ModelFx.Ease.IN_OUT), 0.4);
    }

    /** Its face peels off from the brow down, the other one looks out, and pulls it up again. */
    static void counterpart(ServerLevel sl, LivingEntity caster, LivingEntity target) {
        ParticleShapes.slashBetween(sl, STRING.width(0.09f).lifetime(16).sweep(8), chest(caster), target.getEyePosition());
        travels(sl, MOTE.scale(0.45f).spin(14f), caster, target, 10, 0.7f);
        Later.run(sl, 10, () -> {
            if (!target.isAlive() || target.level() != sl) return;
            ParticleShapes.modelOnHead(sl, onFace(target, PEEL).lifetime(76).fade(3, 6).key(0, ModelFx.pose().frame(0)).key(5, ModelFx.pose().frame(0.4f)).key(9, ModelFx.pose().frame(0.25f))
                    .key(28, ModelFx.pose().frame(4), ModelFx.Ease.IN_OUT).key(48, ModelFx.pose().frame(4)).key(66, ModelFx.pose().frame(0), ModelFx.Ease.IN), target, 0, 0, 0, 0);
            sound(sl, target.position(), "paper", 0.8f, 0.6f);
            sound(sl, target.position(), "hollow", 1.1f, 0.75f);
            ParticleShapes.burst(sl, FLAKE, target.getEyePosition(), 10, 0.03, 0.1);
        });
    }

    static void counterpartMark(ServerPlayer viewer, LivingEntity target) {
        mark(viewer, target, MASK_DOUBLE, 0.55f);
    }

    /** Motes run along a thin string from the hollow one to whoever lives off it. */
    static void feeds(ServerLevel sl, LivingEntity member, LivingEntity caster) {
        double far = member.distanceTo(caster);
        int ticks = Mth.clamp((int) (8 + far * 0.4), 9, 24);
        ParticleShapes.slashBetween(sl, STRING.color(0x90B7C23A).width(0.045f).lifetime(ticks + 4).sweep(ticks), chest(member), chest(caster));
        for (int i = 0; i < 2; i++) travels(sl, MOTE.scale(0.2f - 0.05f * i).delay(i * 4).spin(12f), member, caster, ticks, 0.5f + 0.5f * i);
        ParticleShapes.burst(sl, FLAKE, chest(member), 2, 0.01, 0.05);
    }

    /** One box or line of the great chart: hangs, then falls down and breaks away. x, y in blocks from the middle of its foot. */
    private record Piece(ModelFx model, float x, float y, float roll) {}

    static void collapse(ServerLevel sl, LivingEntity caster, Vec3 middle, List<LivingEntity> members) {
        float size = members.size() > 12 ? 1.9f : 1.5f, holds = 22, high = 2.2f;
        float[] rows = {high + 3.3f * size, high + 1.7f * size, high + 0.2f * size};
        List<Piece> pieces = new ArrayList<>();
        pieces.add(new Piece(CHART_TOP.scale(1.5f * size), 0, rows[0], 0));
        ModelFx red = CHART_BAR, tall = red.scale(size, 0.62f * size, size);
        pieces.add(new Piece(tall, 0, rows[0] - 0.75f * size, 0));
        pieces.add(new Piece(red.scale(size, 3.6f * size, size), 0, rows[1] + 0.58f * size, 90));
        for (int i = -1; i <= 1; i++) {
            float x = i * 1.8f * size;
            pieces.add(new Piece(CHART_CARD.scale(1.35f * size), x, rows[1], 0));
            pieces.add(new Piece(tall.scale(size, 0.4f * size, size), x, rows[1] - 0.55f * size, 0));
            pieces.add(new Piece(red.scale(size, 1.0f * size, size), x, rows[2] + 0.72f * size, 90));
            for (int side = -1; side <= 1; side += 2) pieces.add(new Piece(CHART_CARD.scale(0.95f * size), x + side * 0.46f * size, rows[2] + 0.28f * size, 0));
        }
        float yaw = Spells.yawOf(caster.position().subtract(middle).multiply(1, 0, 1).add(0, 0, 1.0e-4));
        RandomSource random = sl.getRandom();
        for (Piece piece : pieces) {
            int breaks = (int) holds + (int) ((rows[0] - piece.y) / size * -2) + 6 + random.nextInt(5), falls = 9 + (int) (piece.y * 1.1f);     // the lowest give way first
            float spin = (random.nextFloat() - 0.5f) * 160, side = random.nextFloat() - 0.5f;
            ParticleShapes.model(sl, piece.model.lifetime(breaks + falls + 22).fade(2, 14)
                    .key(0, ModelFx.pose().right(piece.x).up(piece.y + 0.6f).roll(piece.roll).scale(0.3f)).key(8, ModelFx.pose().up(piece.y).scale(1f), ModelFx.Ease.OUT_BACK)
                    .key(breaks - 5, ModelFx.pose().roll(piece.roll)).key(breaks - 3, ModelFx.pose().roll(piece.roll + 5)).key(breaks, ModelFx.pose().roll(piece.roll - 4))
                    .key(breaks + falls, ModelFx.pose().up(0.12f).right(piece.x * 1.25f + side).forward(side * 2f).pitch(90).roll(piece.roll + spin * 0.4f), ModelFx.Ease.OUT_BOUNCE), middle, yaw, 0, 0);
        }
        Later.run(sl, (int) holds, () -> {
            SpellFx.shockRing(sl, middle, 9, 0xB0B5AB97, 20, 4);
            ParticleShapes.burst(sl, SCRAPS, middle.add(0, high + 2, 0), 40, 0.1, 0.4);
            ParticleShapes.ring(sl, DUST_PUFF, middle.add(0, 0.4, 0), 1.5, 26, 0.16);
            sound(sl, middle, "collapse", 2.2f, 1f);
        });
        for (LivingEntity one : members.subList(0, Math.min(30, members.size()))) {                             // and every one of them feels it
            if (one.isAlive() && one.level() == sl) ParticleShapes.slashBetween(sl, RULED.color(0xA0A8322C).lifetime(24).sweep(8), middle.add(0, rows[2], 0), one.position().add(over(one, 0)));
        }
        sound(sl, middle, "hollow", 1.4f, 0.6f);
    }

    /** A hollow one falls in on itself. */
    static void hollowDeath(ServerLevel sl, LivingEntity target) {
        Vec3 feet = target.position();
        float w = target.getBbWidth(), h = target.getBbHeight();
        ModelFx husk = upright(target) ? HUSK.scale(BODY * tall(target)) : HUSK.scale(w * 1.15f, h * 0.55f, w * 1.6f);
        ParticleShapes.model(sl, husk.lifetime(80).fade(1, 26).key(0, ModelFx.pose().frame(0).scale(1.04f)).key(4, ModelFx.pose().frame(0.3f)).key(19, ModelFx.pose().frame(4), ModelFx.Ease.IN)
                .key(80, ModelFx.pose().up(-0.12f)), feet, target.yBodyRot, 0, 0);
        ParticleShapes.model(sl, DUST_HEAP.scale(1.1f * wide(target)).delay(12).lifetime(74).fade(6, 26).key(0, ModelFx.pose().scale(0.3f)).key(10, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), feet, 0, 0, 0);
        ParticleShapes.burst(sl, FLAKE, chest(target), 10, 0.03, 0.12);
        Later.run(sl, 16, () -> {
            ParticleShapes.ring(sl, DUST_PUFF, feet.add(0, 0.15, 0), 0.3, 8, 0.07);
            ParticleShapes.burst(sl, FLAKE, feet.add(0, 0.4, 0), 8, 0.04, 0.12);
        });
        sound(sl, feet, "rot", 0.7f, 0.8f);
    }

    static void panics(ServerLevel sl, LivingEntity target, int ticks) {
        ParticleShapes.clearModels(sl, target, PANIC_TAG);
        ModelFx strokes = PANIC.scale(0.8f * signSize(target)).lifetime(ticks).fade(1, 8).tag(PANIC_TAG);
        for (int i = 0, step = Math.max(3, ticks / 50 + 1); i * step <= ticks && i < 56; i++) strokes = strokes.key(i * step, ModelFx.pose().scale(i % 2 == 0 ? 0.85f : 1.15f).yaw(i % 2 == 0 ? 0 : 14));
        ParticleShapes.modelOn(sl, strokes, target, over(target, 0.02), 0, 0, 0);
        showOver(sl, target, popping(EXCLAIM, 0.55f * signSize(target), 30), 0.65);
        Later.repeat(sl, 12, Math.max(1, ticks), t -> {
            if (!target.isAlive() || target.level() != sl) return false;
            ParticleShapes.burst(sl, DROP.color(0xFFBFD8DC).endColor(0x80BFD8DC), target.getEyePosition(), 3, 0.08, 0.2);
            return true;
        });
    }

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class Events {
        private Events() {}

        @SubscribeEvent
        public static void onSecondLawFxServerStops(ServerStoppingEvent event) {
            for (Map<UUID, ?> all : List.of(COATED, CRISES, CRUSTED, SHEETS, READ)) all.clear();
            SecondLawFxSymptoms.forget();
        }
    }
}
