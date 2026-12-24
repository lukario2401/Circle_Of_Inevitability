package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Intentions;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.lukario.circleofinevitability.screen.ScreenImages;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.lukario.circleofinevitability.status.Resonance;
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

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Looks and sounds of the gates, Resonance, Ravings and keys 1 to 4 of the Everlasting Pathway (Everlasting.java). The abilities only call
 * these. Midnight indigo, ink violet, pale lilac, a gold-white voice, and the metal of whatever gate it comes from (Heaven.rgb). The motifs:
 * rings of sound, unreadable script, doors and gates, mouths without faces. Strange and solemn, never gory. The models are drawn by
 * tools/model_gen/everlasting; /everlastingfx shows them all (EverlastingFxPreview). What each melody looks like: EverlastingFxSongs.
 *
 * Shared pieces for the other two Fx classes: gate and voidDoor (any gate, anywhere, any size), wordFlies, ripple, fronts, flatRing,
 * scriptRing, written (a line of writing), facing and showOn (a sheet turned to everyone who looks), orbiting, sun, weight, blossom,
 * over/mouth/chest (places on a body).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class EverlastingFx {

    /** Wheel icons: textures/gui/ability_menus/everlasting. Small pictures: textures/gui/everlasting. */
    static final String WHEEL = "ability_menus/everlasting/", SMALL = "everlasting/";

    // =========================
    // Colors (0xAARRGGBB)
    // =========================
    static final int INDIGO = 0xFF1A1636, VIOLET = 0xFF4B3B8F, LILAC = 0xFFCDBBFF, VOICE = 0xFFFFF1C9;
    static final int PATHWAY = 0xFFA78BFA, RED_SCRIPT = 0xFFC23A48, RED_INK = 0xFFB52A34;

    // =========================
    // Particles (tools/model_gen/everlasting/particles.py)
    // =========================
    static final ParticleFx MOTE = ParticleFx.of("fx/everlasting/mote")
            .color(VOICE).endColor(0x00CDBBFF).size(0.09f).endSize(0.03f).sizeRandom(0.5f).lifetime(24, 14).gravity(-0.012f).friction(0.9f).glow();
    static final ParticleFx GLYPHS = ParticleFx.of("fx/everlasting/glyph_0", "fx/everlasting/glyph_1", "fx/everlasting/glyph_2", "fx/everlasting/glyph_3",
                    "fx/everlasting/glyph_4", "fx/everlasting/glyph_5", "fx/everlasting/glyph_6", "fx/everlasting/glyph_7")
            .color(LILAC).endColor(0x004B3B8F).size(0.11f).endSize(0.08f).sizeRandom(0.35f).lifetime(28, 16).gravity(-0.01f).friction(0.9f).glow();
    static final ParticleFx RIPPLE = ParticleFx.of("fx/everlasting/ring")
            .color(0xC0CDBBFF).endColor(0x00CDBBFF).size(0.05f).endSize(0.42f).lifetime(14, 4).friction(0.9f).glow();
    static final ParticleFx PETAL = ParticleFx.of("fx/everlasting/petal")
            .color(0xFFFFC6DA).endColor(0x00E9A6BE).size(0.09f).endSize(0.07f).sizeRandom(0.4f).lifetime(44, 20).gravity(0.035f).friction(0.92f).spin(7f).randomRotation();
    static final ParticleFx NOTE = ParticleFx.of("fx/everlasting/note")
            .color(0xFFCDECF5).endColor(0x009FD0E0).size(0.11f).endSize(0.09f).sizeRandom(0.3f).lifetime(26, 12).gravity(-0.03f).friction(0.9f).glow();
    static final ParticleFx INK_DROP = ParticleFx.of("fx/everlasting/ink_dot")
            .color(RED_INK).endColor(0x80701420).size(0.05f).endSize(0.03f).sizeRandom(0.5f).lifetime(16, 10).gravity(0.6f).friction(0.95f).collide();
    /** What falls off each gate's metal: a drop, a petal, a bolt, beads, a shard, a star, a ray, a crack. */
    private static final Map<String, ParticleFx> SPARKS = Map.of(
            "lead", spark("lead").gravity(0.5f).lifetime(18, 10), "tin", spark("tin").gravity(0.035f).lifetime(40, 18).spin(6f).randomRotation(),
            "bronze", spark("bronze").lifetime(9, 6), "iron", spark("iron").lifetime(16, 8).gravity(0.12f),
            "mixed", spark("mixed").lifetime(16, 10).gravity(0.4f).spin(18f).randomRotation(), "silver", spark("silver").lifetime(30, 16).gravity(-0.008f),
            "gold", spark("gold").lifetime(22, 12).gravity(-0.02f), "formless", spark("formless").lifetime(18, 8));

    private static ParticleFx spark(String gate) {
        return ParticleFx.of("fx/everlasting/gate_" + gate).fadeOut().size(0.085f).endSize(0.04f).sizeRandom(0.45f).friction(0.88f).glow();
    }

    static ParticleFx sparkOf(Heaven heaven) {
        return SPARKS.getOrDefault(heaven.id, MOTE);
    }

    // =========================
    // Lines: the picture runs along them. scriptRing and written keep the letters in shape
    // =========================
    static final SlashFx LINE_WORDS = line("line_words"), LINE_THUNDER = line("line_thunder"), LINE_QUICK = line("line_quick");
    static final SlashFx LINE_INK = line("line_ink").translucent();
    /** The same pictures bent into a circle that lies on the ground (ring, fronts, scriptRing). */
    static final SlashFx ARC_SCRIPT = arc("line_script"), ARC_SOUND = arc("line_sound"), ARC_QUICK = arc("line_quick");
    static final SlashFx ARC_INK = arc("line_ink").translucent();
    static final SlashFx THREAD = SlashFx.line("slash/smooth").core(0).width(0.05f).taper(SlashFx.Taper.UNIFORM).lifetime(10).sweep(2);

    private static SlashFx line(String name) {
        return SlashFx.line("fx/everlasting/" + name).core(0).width(0.4f).taper(SlashFx.Taper.UNIFORM).lifetime(10).sweep(3);
    }

    private static SlashFx arc(String name) {
        return SlashFx.arc("fx/everlasting/" + name).flat().core(0).width(0.4f).taper(SlashFx.Taper.UNIFORM).lifetime(10).sweep(3);
    }

    /** How many times longer than broad the pictures of writing are. */
    private static final double LETTERS = 16;
    /** A ring wider than this is drawn with lines, never with a see-through sheet. */
    static final double WIDEST_SHEET = 7;

    // =========================
    // Models (tools/model_gen/everlasting/models.py and gates.py say what each one is)
    // =========================
    static final ModelFx RING_SOUND = light("ring_sound"), RING_SCRIPT = light("ring_script"), RING_THIN = light("ring_thin"), RING_SHOCK = light("ring_shock"),
            RING_VOID = light("ring_void");
    static final ModelFx RING_SOUND_FLAT = lying("ring_sound_flat"), RING_SCRIPT_FLAT = lying("ring_script_flat"), RING_THIN_FLAT = lying("ring_thin_flat"),
            RING_SHOCK_FLAT = lying("ring_shock_flat"), RING_VOID_FLAT = lying("ring_void_flat"), CIRCLE = lying("circle_worship");
    static final ModelFx LADDER = solid("ladder").seeThrough(), SOUL = solid("soul").frames(4).smooth().unshaded().seeThrough(), GATE_LIGHT = lying("gate_light");
    static final ModelFx MOUTH = light("mouth").frames(4).smooth(), EYE = light("eye").frames(4).smooth(), LID = light("lid_moon");
    static final ModelFx MOUTH_DOOR = middle("mouth_door"), POURING = light("pouring").frames(4).smooth(), CROWN = lying("crown_script"), WRITING = lying("writing");
    static final ModelFx WEIGHT = solid("lead_weight"), CHAINS = solid("lead_chains"), CHAIN = solid("lead_chain"), TEAR = middle("lead_tear");
    static final ModelFx BLOSSOM = solid("blossom").frames(4).smooth().unshaded().seeThrough(), BELL_TIN = solid("bell_tin").pivot(8, 12, 8), WINGED_RING = middle("winged_ring").seeThrough();
    static final ModelFx FINGER = middle("silver_finger"), SUN = light("sun").aura(0x70FFE9A0, 0.05f, 3), CORONA = light("corona"), QUILL = solid("quill").seeThrough();
    static final ModelFx SMOKE_QUESTION = light("question_smoke"), RED_STROKE = middle("red_stroke").frames(5).unshaded().seeThrough(), ARROW = middle("arrow_warn");
    static final ModelFx STAR_ON = middle("star_on").unshaded(), STAR_OFF = middle("star_off").unshaded(), STAMP = solid("verdict_stamp"), VERDICT = light("verdict_seal"), VERDICT_FLAT = lying("verdict_print");
    static final ModelFx LAUREL = solid("laurel").unshaded().seeThrough(), LECTERN = solid("lectern").seeThrough(), BANNER = solid("banner").frames(4).smooth().seeThrough(), HAND = lying("hand_light");
    private static final ModelFx[] HALOS = {lying("halo_1"), lying("halo_2"), lying("halo_3"), lying("halo_4")};
    private static final ModelFx[] WORDS = {middle("word_0").unshaded(), middle("word_1").unshaded(), middle("word_2").unshaded()};

    /** Seen at night too, but lit from above like anything solid. Pivot: its foot. */
    static ModelFx solid(String name) {
        return ModelFx.of("everlasting/" + name).glow();
    }

    /** Solid, and turned round its middle. */
    static ModelFx middle(String name) {
        return solid(name).pivot(8, 8, 8);
    }

    /** Light: the same brightness from every side, seen through. Pivot: its middle. */
    static ModelFx light(String name) {
        return middle(name).unshaded().seeThrough();
    }

    /** Light that lies or stands on the ground. */
    static ModelFx lying(String name) {
        return solid(name).unshaded().seeThrough();
    }

    static ModelFx emblem(Heaven heaven) {
        return middle("emblem_" + heaven.id);
    }

    static ModelFx sign(String name) {
        return middle("sign_" + name).unshaded();
    }

    /** The remarks' ids (Remarks.TAUNTS and PRAISE) and the small sign each of them shows. An id that is not here shows a mouth. */
    private static final Map<String, String> REMARK_SIGNS = Map.ofEntries(Map.entry("casts", "cast"), Map.entry("runs", "flee"), Map.entry("burns", "flame"),
            Map.entry("wounded", "drops"), Map.entry("airborne", "fall"), Map.entry("wades", "waves"), Map.entry("missed", "missed"), Map.entry("armed", "spoon"),
            Map.entry("great", "crown"), Map.entry("alone", "alone"), Map.entry("crowd", "crowd"), Map.entry("hunts", "eye"), Map.entry("still", "hourglass"),
            Map.entry("dull", "wander"), Map.entry("shoots", "shoot"), Map.entry("hurt", "heal"), Map.entry("strikes", "strike"), Map.entry("digs", "strike"),
            Map.entry("idles", "wander"));

    private static final String MOUTH_TAG = "ev_mouth", CROWN_TAG = "ev_crown", WORSHIP_TAG = "ev_worship_", WEIGHT_TAG = "ev_weight", FINGER_TAG = "ev_finger",
            SIGN_TAG = "ev_intention", CARD_TAG = "ev_card_", ADDRESS_TAG = "ev_address", HAND_TAG = "ev_hand";

    /** Mouthpieces whose mouth is open, and crowned heads: a number that ends the older loop when it changes. */
    private static final Map<UUID, Integer> MOUTHS = new HashMap<>(), CROWNED = new HashMap<>();
    /** The sign each viewer saw last over a creature: it pops up only when it changes. */
    private static final Map<UUID, Map<Integer, Shown>> SIGNS = new HashMap<>();
    /** The cards at someone's shoulder (their kind and until when), the oldest first. */
    private static final Map<UUID, LinkedHashMap<String, Long>> CARDS = new HashMap<>();
    private static int runs;

    private record Shown(Intentions.Kind kind, boolean meansYou, long at) {}

    private EverlastingFx() {}

    @SubscribeEvent
    public static void onEverlastingFxServerStops(ServerStoppingEvent event) {
        MOUTHS.clear();
        CROWNED.clear();
        SIGNS.clear();
        CARDS.clear();
    }

    // =========================
    // Shared
    // =========================

    /** One of the Pathway's sounds (ModSounds.EVERLASTING) at a spot. */
    static void play(ServerLevel sl, Vec3 at, String name, float volume, float pitch) {
        var sound = ModSounds.EVERLASTING.get(name);
        if (sound != null) Spells.sound(sl, at, sound.get(), volume, SpellFx.wobble(pitch));
    }

    /** The same, heard by one player only. */
    static void playFor(ServerPlayer player, String name, float volume, float pitch) {
        var sound = ModSounds.EVERLASTING.get(name);
        if (sound != null) SpellFx.soundFor(player, player.position(), sound.get(), volume, pitch);
    }

    /** 0xRRGGBB with an alpha of 0 to 255. */
    static int tint(int alpha, int rgb) {
        return Mth.clamp(alpha, 0, 255) << 24 | rgb & 0xFFFFFF;
    }

    // --- places on a body

    static Vec3 chest(Entity entity) {
        return entity.position().add(0, entity.getBbHeight() * 0.62, 0);
    }

    static Vec3 mouth(LivingEntity entity) {
        return entity.getEyePosition().add(0, -0.12 * tall(entity), 0).add(entity.getLookAngle().scale(entity.getBbWidth() * 0.55));
    }

    static Vec3 head(LivingEntity entity) {
        return entity.position().add(0, entity.getBbHeight() * 0.92, 0);
    }

    /** Where sparks burst from a head: from the middle of it, but over that of a player, who would have them in their own eyes. */
    static Vec3 brow(LivingEntity entity) {
        return entity instanceof Player ? entity.position().add(0, entity.getBbHeight() + 0.9, 0) : head(entity);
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

    /** A sign grows with the creature, but only a little. */
    static float signSize(Entity entity) {
        return Mth.clamp((float) Math.sqrt(tall(entity)), 0.75f, 1.8f);
    }

    static boolean upright(Entity entity) {
        return entity.getBbHeight() >= entity.getBbWidth() * 1.9f;
    }

    /** A place in a circle on the ground round here, between 'near' and 'far' blocks away. */
    static Vec3 somewhere(ServerLevel sl, LivingEntity around, double near, double far) {
        double a = sl.getRandom().nextDouble() * Math.TAU, r = near + (far - near) * Math.sqrt(sl.getRandom().nextDouble());
        return Spells.groundAt(around, sl, around.position().add(Math.cos(a) * r, 0.2, Math.sin(a) * r));
    }

    // --- models turned to whoever looks

    /** The way something at 'spot' must look to face this player (the camera behind them, if it is they themselves). */
    static float yawToward(ServerPlayer viewer, Vec3 spot) {
        Vec3 way = viewer.position().subtract(spot).multiply(1, 0, 1);
        return way.lengthSqr() < 0.04 ? viewer.getYRot() + 180 : Spells.yawOf(way);
    }

    private static float pitchToward(ServerPlayer viewer, Vec3 spot) {
        Vec3 way = viewer.getEyePosition().subtract(spot);
        return (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance()));
    }

    /** A sheet in the air (a sun's light, an eye): each player sees its face, on their own screen. */
    static void facing(ServerLevel sl, ModelFx model, Vec3 spot) {
        for (ServerPlayer viewer : sl.players()) {
            if (viewer.distanceToSqr(spot) < 96 * 96) ParticleShapes.modelFor(viewer, model, spot, yawToward(viewer, spot), pitchToward(viewer, spot), 0);
        }
    }

    /** A sign over a head (or anywhere on a body), its face to everyone who looks. The one it is on does not see it before their eyes. */
    static void showOn(ServerLevel sl, Entity target, ModelFx model, Vec3 offset) {
        for (ServerPlayer viewer : sl.players()) {
            if (viewer.distanceToSqr(target) < 96 * 96) showOnFor(viewer, target, model, offset);
        }
    }

    static void showOnFor(ServerPlayer viewer, Entity target, ModelFx model, Vec3 offset) {
        ParticleShapes.modelOnFor(viewer, model.unseenByWearer(), target, offset, yawToward(viewer, target.position()), 0, 0);
    }

    static void clearFor(ServerPlayer viewer, Entity entity, String tag) {
        ParticleShapes.spawnFor(viewer, ModelFx.clearing(entity, tag), entity.position(), Vec3.ZERO);
    }

    /** Pops up, stays and fades: how every sign comes and goes. */
    static ModelFx popping(ModelFx model, float size, int ticks) {
        return model.scale(size).lifetime(ticks).fade(1, Math.min(8, ticks / 3))
                .key(0, ModelFx.pose().scale(0.2f).up(-0.3f)).key(5, ModelFx.pose().scale(1f).up(0), ModelFx.Ease.OUT_BACK);
    }

    /** Goes round what it is stuck to, on a circle of this radius: from an angle (0 = ahead, + = to the right), so many degrees in 'ticks'. Heights in blocks. */
    static ModelFx orbiting(ModelFx model, double radius, double start, double degrees, int ticks, double low, double high) {
        int steps = Mth.clamp((int) Math.ceil(Math.abs(degrees) / 36), 1, 30);
        for (int i = 0; i <= steps; i++) {
            double a = Math.toRadians(start + degrees * i / steps);
            model = model.key(ticks * i / steps, ModelFx.pose().forward((float) (radius * Math.cos(a))).right((float) (radius * Math.sin(a))).up((float) Mth.lerp((double) i / steps, low, high)));
        }
        return model;
    }

    // --- rings and writing

    /** A flat ring of any width on the ground: one steady line, made of two arcs so it closes. */
    static void ring(ServerLevel sl, SlashFx arc, Vec3 at, double radius) {
        SlashFx half = arc.radius((float) radius).endRadius((float) radius).arc(212f).sweep(1);
        for (int i = 0; i < 2; i++) ParticleShapes.slash(sl, half, at.add(0, 0.12, 0), i * 180f, 0, 0);
    }

    /** Fronts of sound roll outward over the ground until 'radius', one after another. Two lines a front: modest at any width. */
    static void fronts(ServerLevel sl, Vec3 at, double radius, int argb, int ticks, int count, float width) {
        for (int i = 1; i <= count; i++) {
            int alpha = (int) ((argb >>> 24) * (1 - 0.55 * i / count));
            ring(sl, ARC_SOUND.color(tint(alpha, argb)).width(width * (0.6f + 0.4f * i / count)).delay(ticks * (i - 1) / count).lifetime(8 + ticks / count), at, radius * i / count);
        }
    }

    /** A ring of writing on the ground (or in the air). The letters keep their shape however wide it is. */
    static void scriptRing(ServerLevel sl, Vec3 at, double radius, float width, int argb, int ticks, int delay) {
        int parts = Mth.clamp((int) Math.round(Math.TAU * radius / (LETTERS * width)), 2, 14);
        SlashFx arc = ARC_SCRIPT.color(argb).radius((float) radius).endRadius((float) radius).arc(360f / parts * 1.08f)
                .width(width).lifetime(ticks).sweep(Math.min(6, ticks / 3)).delay(delay);
        float start = sl.getRandom().nextFloat() * 360;
        for (int i = 0; i < parts; i++) ParticleShapes.slash(sl, arc, at.add(0, 0.12, 0), start + i * 360f / parts, 0, 0);
    }

    /** A line of writing goes from one place to another, letter by letter, 'speed' blocks a tick. */
    static void written(ServerLevel sl, SlashFx words, Vec3 from, Vec3 to, float width, int argb, double speed, int stays) {
        double length = from.distanceTo(to);
        if (length < 0.3) return;
        int parts = Mth.clamp((int) Math.round(length / (LETTERS * width)), 1, 8);
        for (int i = 0; i < parts; i++) {
            int first = (int) (length * i / parts / speed), takes = Math.max(2, (int) (length / parts / speed));
            ParticleShapes.slashBetween(sl, words.color(argb).width(width).delay(first).sweep(takes).lifetime(takes + stays),
                    from.lerp(to, (double) i / parts), from.lerp(to, (i + 1.0) / parts));
        }
    }

    /** Rings of sound leave a mouth along its look: small for a word, great ones for a shout. */
    static void voiceRings(ServerLevel sl, LivingEntity mouth, int rgb, boolean loud) {
        Vec3 at = mouth(mouth), way = mouth.getLookAngle();
        float size = Mth.clamp(wide(mouth), 0.8f, 2f);
        int count = loud ? 4 : 3, ticks = loud ? 15 : 11;
        for (int i = 0; i < count; i++) {
            float wide = (loud ? 3.2f - 0.4f * i : 0.95f - 0.12f * i) * size, far = (loud ? 5f : 1.9f) * size;
            ParticleShapes.modelFacing(sl, (i == 1 ? RING_SCRIPT : RING_SOUND).color(tint(loud ? 235 : 210, i == 0 ? VOICE : rgb)).delay(i * 3).lifetime(ticks).fade(1, ticks - 4)
                    .key(0, ModelFx.pose().scale(0.22f * size).roll(i * 40)).key(ticks, ModelFx.pose().scale(wide).forward(far).roll(i * 40 + 30), ModelFx.Ease.OUT), at, way);
        }
        ParticleShapes.cone(sl, GLYPHS.color(tint(255, rgb)).size(0.08f), at.add(way.scale(0.9 * size)), way, loud ? 60 : 45, loud ? 8 : 3, 0.12, loud ? 0.5 : 0.25);      // a step ahead: not in their own eyes
    }

    /** One ring of sound spreads over the ground from here, passing through everything. */
    static void ripple(ServerLevel sl, Vec3 at, double radius, int rgb, int ticks) {
        if (radius > WIDEST_SHEET) {
            fronts(sl, at, radius, tint(215, rgb), ticks, Mth.clamp((int) (radius / 2.2), 5, 11), Mth.clamp((float) radius * 0.045f, 0.4f, 1.1f));
            return;
        }
        flatRing(sl, RING_SOUND_FLAT.color(tint(230, rgb)), at, radius, ticks, 0);
    }

    /** One flat sheet of a ring that grows to 'radius' (WIDEST_SHEET at most) and thins out. */
    static void flatRing(ServerLevel sl, ModelFx ring, Vec3 at, double radius, int ticks, int delay) {
        float wide = 2 * (float) Math.min(radius, WIDEST_SHEET);
        ParticleShapes.model(sl, ring.scale(wide).delay(delay).lifetime(ticks).fade(1, Math.max(3, ticks / 2))
                .key(0, ModelFx.pose().scale(0.12f)).key(ticks, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), at.add(0, 0.05, 0), sl.getRandom().nextFloat() * 360, 0, 0);
    }

    /** A word flies from a mouth into a head: a thin line of script that is swallowed at the ear. */
    static void reaches(ServerLevel sl, LivingEntity mouth, LivingEntity listener, int rgb) {
        Vec3 from = mouth(mouth), to = head(listener);
        double speed = Math.max(1.6, from.distanceTo(to) / 7);
        written(sl, LINE_WORDS, from, to, 0.3f, tint(235, rgb), speed, 5);
        Later.run(sl, (int) (from.distanceTo(to) / speed), () -> {
            if (listener.level() != sl || !listener.isAlive()) return;
            ParticleShapes.spawn(sl, RIPPLE.color(tint(220, rgb)).endColor(tint(0, rgb)), head(listener));
            ParticleShapes.burst(sl, GLYPHS.color(tint(255, rgb)).size(0.07f).lifetime(12, 6), brow(listener), 3, 0.02, 0.06);
        });
    }

    /** A word in the metal of a gate flies into someone and arrives after 'ticks', however they move; everyone can read it. which: 0 to 2, three spellings. */
    static void wordFlies(ServerLevel sl, LivingEntity mouth, LivingEntity target, int rgb, int which, float size, int ticks) {
        Vec3 from = mouth(mouth), to = chest(target), back = from.subtract(to);
        for (ServerPlayer viewer : sl.players()) {
            if (viewer.distanceToSqr(from) > 96 * 96) continue;
            float yaw = yawToward(viewer, from.lerp(to, 0.5));
            Vec3 front = Vec3.directionFromRotation(0, yaw), right = front.cross(new Vec3(0, 1, 0));                          // it faces them, so its way is counted from there
            ParticleShapes.modelOnFor(viewer, word(which, rgb).scale(size).lifetime(ticks + 3).fade(1, 3)
                    .key(0, ModelFx.pose().forward((float) back.dot(front)).right((float) back.dot(right)).up((float) back.y).scale(0.35f).roll(-12))
                    .key(ticks, ModelFx.pose().forward(0).right(0).up(0).scale(1f).roll(6), ModelFx.Ease.IN).key(ticks + 3, ModelFx.pose().scale(1.25f)), target, to.subtract(target.position()), yaw, 0, 0);
        }
    }

    static ModelFx word(int which, int rgb) {
        return WORDS[Math.floorMod(which, WORDS.length)].color(tint(255, rgb)).aura(tint(70, rgb), 0.05f, 2);
    }

    // =========================
    // Gates
    // =========================

    /** The opening of every gate is twice this wide, in blocks at size 1 (gates.py: HINGE). */
    private static float hinge(Heaven heaven) {
        return (heaven == Heaven.SILVER ? 20 : 17) / 16f;
    }

    static int glowOf(Heaven heaven) {                          // the light behind its leaves (emblems.py: glow)
        return switch (heaven.id) {
            case "lead" -> 0xA9B8CC;
            case "tin" -> 0xFFC6DA;
            case "bronze" -> 0xFFC27A;
            case "iron" -> 0xB8F0FF;
            case "mixed" -> 0xFF7A5C;
            case "silver" -> 0xC9DCFF;
            case "gold" -> 0xFFE9A0;
            default -> 0xEDE6FF;
        };
    }

    /**
     * A gate stands here for 'ticks', its front where 'yaw' looks: about 3.3 blocks wide and 4.5 high at size 1. It rises shut; opens: its leaves
     * swing toward the front and light falls out (from tick 14 on); else it stands open and falls shut. The Formless Door: a frame with nothing in
     * it. tag: to take it away early with ParticleShapes.clearModels(sl, at, tag); "" for none.
     */
    static void gate(ServerLevel sl, Vec3 at, float yaw, Heaven heaven, float size, int ticks, boolean opens, String tag) {
        ModelFx stands = ModelFx.of("everlasting/gate_" + heaven.id).glow().tag(tag).scale(size).lifetime(ticks).fade(5, 9);
        if (opens) stands = stands.key(0, ModelFx.pose().up(-0.9f * size)).key(10, ModelFx.pose().up(0), ModelFx.Ease.OUT);
        ParticleShapes.model(sl, stands, at, yaw, 0, 0);
        int moves = opens ? 14 : 3, moved = opens ? 36 : 17;
        if (heaven != Heaven.FORMLESS) {
            float wide = hinge(heaven) * size;
            ParticleShapes.model(sl, lying("gate_" + heaven.id + "_sky").pivot(8, 0, 8).tag(tag).scale(size).delay(opens ? 11 : 0).lifetime(ticks - (opens ? 11 : 0)).fade(3, 9)
                    .key(0, ModelFx.pose().forward(-3 / 16f * size)), at, yaw, 0, 0);
            for (int side = -1; side <= 1; side += 2) {
                ModelFx leaf = solid("gate_" + heaven.id + (side > 0 ? "_left" : "_right")).tag(tag).scale(size).lifetime(ticks).fade(5, 9)
                        .key(0, ModelFx.pose().right(side * wide).up(opens ? -0.9f * size : 0).yaw(opens ? 0 : side * 104));
                leaf = opens ? leaf.key(10, ModelFx.pose().up(0), ModelFx.Ease.OUT).key(moves, ModelFx.pose()).key(moved, ModelFx.pose().yaw(side * 108), ModelFx.Ease.IN_OUT)
                                .key(moved + 8, ModelFx.pose().yaw(side * 104), ModelFx.Ease.IN_OUT)
                        : leaf.key(moves, ModelFx.pose()).key(moved, ModelFx.pose().yaw(0), ModelFx.Ease.IN);
                ParticleShapes.model(sl, leaf, at, yaw, 0, 0);
            }
        }
        int glow = glowOf(heaven);
        if (opens) {
            int shines = ticks - moves - 2;
            ParticleShapes.model(sl, GATE_LIGHT.color(tint(heaven == Heaven.FORMLESS ? 90 : 235, glow)).tag(tag).scale(size).delay(moves + 2).lifetime(shines).fade(6, Math.min(14, shines / 2))
                    .key(0, ModelFx.pose().scale(0.25f)).key(18, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), at.add(0, 0.03, 0), yaw, 0, 0);
            Vec3 out = Vec3.directionFromRotation(0, yaw);
            Later.times(sl, moves + 4, 6, Math.max(1, Math.min(8, shines / 6)), i -> {
                Vec3 from = at.add(out.scale(0.3)).add(0, (0.5 + sl.getRandom().nextDouble() * 1.8) * size, 0).add(out.cross(new Vec3(0, 1, 0)).scale((sl.getRandom().nextDouble() - 0.5) * 1.6 * size));
                ParticleShapes.spawn(sl, sparkOf(heaven), from, out.scale(0.16).add(SpellFx.jitter(0.03)));
                ParticleShapes.spawn(sl, MOTE.color(tint(255, glow)).endColor(tint(0, glow)), from, out.scale(0.12).add(SpellFx.jitter(0.03)));
            });
        } else Later.run(sl, moved, () -> {
            flatRing(sl, RING_THIN_FLAT.color(tint(200, glow)), at, 1.8 * size, 12, 0);
            ParticleShapes.burst(sl, sparkOf(heaven), at.add(0, 1.2 * size, 0), 8, 0.05, 0.16);
        });
    }

    // =========================
    // Resonance, Mouthpieces, Ravings
    // =========================

    private static int colorOf(Resonance.Stage stage) {
        return switch (stage) {
            case SILENT, LISTENING -> 0x9C8CE0;
            case MOVED -> 0xCDBBFF;
            case CONVINCED -> 0xEBDCFF;
            case ENTHRALLED -> 0xFFF1C9;
        };
    }

    private static ModelFx halo(LivingEntity listener, Resonance.Stage stage) {
        float size = upright(listener) ? 0.98f * tall(listener) : Mth.clamp(listener.getBbWidth() * 1.05f, 0.7f, 4f);
        return HALOS[Mth.clamp(stage.ordinal() - 1, 0, 3)].color(tint(stage == Resonance.Stage.LISTENING ? 170 : 225, colorOf(stage))).scale(size);
    }

    private static Vec3 haloAt(LivingEntity listener) {
        return new Vec3(0, listener.getBbHeight() * (upright(listener) ? 0.88 : 1.02), 0);
    }

    /** Rings round its head that only the speaker sees, more and closer with every stage; ENTHRALLED: a still halo of script. Called every 10 ticks while shown. */
    static void resonance(ServerPlayer viewer, LivingEntity listener, Resonance.Stage stage) {
        if (stage == Resonance.Stage.SILENT) return;
        float turns = stage == Resonance.Stage.ENTHRALLED ? 0 : stage == Resonance.Stage.CONVINCED ? 2f : 3.2f;                    // where the one before it is by now: it goes on without a seam
        ParticleShapes.modelOnFor(viewer, halo(listener, stage).lifetime(14).fade(3, 4).spin(turns), listener, haloAt(listener), (float) (viewer.level().getGameTime() * turns % 360), 0, 0);
    }

    /** The moment it reaches a new stage. */
    static void resonanceStage(ServerLevel sl, LivingEntity speaker, LivingEntity listener, Resonance.Stage now) {
        if (now == Resonance.Stage.SILENT) return;
        int rgb = colorOf(now);
        ParticleShapes.modelOn(sl, halo(listener, now).unseenByWearer().lifetime(18).fade(1, 9).key(0, ModelFx.pose().scale(2.6f).spin(120))
                .key(9, ModelFx.pose().scale(1f).spin(0), ModelFx.Ease.OUT).key(18, ModelFx.pose().scale(1.12f)), listener, haloAt(listener), 0, 0, 0);
        if (now == Resonance.Stage.ENTHRALLED) {
            showOn(sl, listener, VERDICT.color(tint(235, rgb)).scale(1.1f * signSize(listener)).lifetime(26).fade(2, 12)
                    .key(0, ModelFx.pose().scale(1.7f).roll(-50)).key(9, ModelFx.pose().scale(1f).roll(0), ModelFx.Ease.OUT_BACK), over(listener, 0.7));
            flatRing(sl, RING_SCRIPT_FLAT.color(tint(230, rgb)), listener.position(), 1.6 * wide(listener), 20, 2);
        }
        ParticleShapes.burst(sl, GLYPHS.color(tint(255, rgb)), brow(listener), 2 + now.ordinal() * 2, 0.03, 0.09);
        play(sl, listener.position(), "resonance_stage", 0.5f + 0.12f * now.ordinal(), 1.3f - 0.1f * now.ordinal());
    }

    /** Before the face of what stands like a person, over the head of what does not. */
    private static ModelFx mouthOn(LivingEntity creature, ModelFx mouth) {
        float ahead = upright(creature) ? 0.29f * tall(creature) + 0.06f : creature.getBbWidth() * 0.35f;
        return mouth.scale((upright(creature) ? 0.52f : 0.62f) * signSize(creature)).key(0, ModelFx.pose().forward(ahead));
    }

    private static double mouthAbove(LivingEntity creature) {
        return upright(creature) ? -0.13 * tall(creature) : 0.32;
    }

    /** A mouth of light opens on its brow (or before its face) and stays, following its head. */
    static void mouthpiece(ServerLevel sl, LivingEntity speaker, LivingEntity creature, int ticks) {
        int run = ++runs, every = 80;
        MOUTHS.put(creature.getUUID(), run);
        reaches(sl, speaker, creature, VOICE);
        play(sl, creature.position(), "mouth_opens", 0.9f, 1f);
        ParticleShapes.burst(sl, GLYPHS.color(VOICE), brow(creature), 8, 0.03, 0.12);
        Later.repeat(sl, every, ticks, t -> {
            if (MOUTHS.getOrDefault(creature.getUUID(), 0) != run) return false;
            if (!creature.isAlive() || creature.level() != sl) {
                MOUTHS.remove(creature.getUUID(), run);
                return false;
            }
            ParticleShapes.clearModels(sl, creature, MOUTH_TAG);
            ParticleShapes.modelOnHead(sl, talks(mouthOn(creature, MOUTH.tag(MOUTH_TAG)), sl.getRandom(), Math.min(every, ticks - t) + 4, t == 0), creature, mouthAbove(creature), 0, 0, 0);
            return true;
        }, () -> {
            if (MOUTHS.remove(creature.getUUID(), run)) mouthShuts(sl, creature);
        });
    }

    /** It says something nobody hears, stops, and goes on. first: it opens out of nothing. */
    static ModelFx talks(ModelFx mouth, RandomSource random, int ticks, boolean first) {
        ModelFx says = mouth.lifetime(ticks).fade(first ? 3 : 0, 3);
        if (first) says = says.during(0, 0, ModelFx.pose().scale(0.1f)).during(0, 7, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK);
        for (int t = first ? 9 : 2; t < ticks - 8; ) {
            int syllables = 3 + random.nextInt(4);
            for (int i = 0; i < syllables && t < ticks - 8; i++, t += 3 + random.nextInt(3)) says = says.key(t, ModelFx.pose().frame(i % 2 == 0 ? 0.8f + random.nextFloat() * 1.7f : 0.15f), ModelFx.Ease.IN_OUT);
            says = says.key(t, ModelFx.pose().frame(0), ModelFx.Ease.OUT);
            t += 7 + random.nextInt(9);
        }
        return says;
    }

    private static void mouthShuts(ServerLevel sl, LivingEntity creature) {
        ParticleShapes.clearModels(sl, creature, MOUTH_TAG);
        if (!creature.isAlive() || creature.level() != sl) return;
        ParticleShapes.modelOnHead(sl, mouthOn(creature, MOUTH).lifetime(14).fade(0, 6).during(0, 0, ModelFx.pose().frame(1.6f)).key(5, ModelFx.pose().frame(0), ModelFx.Ease.IN)
                .key(14, ModelFx.pose().scale(0.4f), ModelFx.Ease.IN), creature, mouthAbove(creature), 0, 0, 0);
        play(sl, creature.position(), "mouth_shuts", 0.8f, 1f);
    }

    static void mouthpieceGone(ServerLevel sl, LivingEntity creature) {
        if (MOUTHS.remove(creature.getUUID()) != null) mouthShuts(sl, creature);
    }

    /** Every 2 s from 60: whispers only they hear; from 85 red script creeps in from the screen's edge. */
    static void ravingsLoud(ServerPlayer player, int ravings) {
        playFor(player, "whispers", Mth.clamp((ravings - 50) / 50f, 0.2f, 1f), 0.9f + 0.002f * ravings);
        if (ravings >= 85) ScreenImages.showFullScreen(player, "everlasting_ravings", SMALL + "ravings_edge_" + (ravings >= 96 ? 3 : ravings >= 91 ? 2 : 1), 52);
    }

    /** He speaks through them: their mouth is a black door, script pours out, a wave goes over the ground. */
    static void ravingsBurst(ServerLevel sl, LivingEntity who, double radius, boolean harmsFriends) {
        float ahead = 0.3f * tall(who) + 0.1f, size = signSize(who);
        ParticleShapes.modelOnHead(sl, MOUTH_DOOR.scale(0.62f * size).lifetime(56).fade(1, 8).key(0, ModelFx.pose().scale(0.15f).forward(ahead).up(0))
                .key(8, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK).key(46, ModelFx.pose().scale(1.12f)).key(56, ModelFx.pose().scale(0.1f), ModelFx.Ease.IN), who, -0.24 * tall(who), 0, 0, 0);
        for (int i = 0; i < 3; i++) {                                                         // it pours out three times, each time another way
            ParticleShapes.modelOnTurning(sl, POURING.unseenByWearer().scale(1.05f * size).delay(5 + i * 13).lifetime(22).fade(1, 9).key(0, ModelFx.pose().forward(ahead).frame(0))
                    .key(13, ModelFx.pose().frame(3), ModelFx.Ease.OUT).key(22, ModelFx.pose().frame(3).up(-0.35f)), who, new Vec3(0, who.getEyeHeight() - 0.1, 0), (i - 1) * 38, 0, 0);
        }
        Vec3 at = who.position();
        for (int i = 0; i < 3; i++) {
            Later.run(sl, 4 + i * 14, () -> {
                fronts(sl, at, radius, tint(225, harmsFriends ? RED_SCRIPT : VIOLET), 14, 6, 0.8f);
                ParticleShapes.cone(sl, GLYPHS.color(RED_SCRIPT).endColor(0x00200810).size(0.15f), mouth(who), who.getLookAngle(), 70, 9, 0.15, 0.5);
            });
        }
        scriptRing(sl, at, Math.min(radius * 0.45, 7), 0.75f, tint(240, RED_SCRIPT), 46, 4);
        scriptRing(sl, at, radius, 0.95f, tint(220, harmsFriends ? RED_SCRIPT : LILAC), 40, 16);
        flatRing(sl, RING_VOID_FLAT, at, 6, 22, 2);
        play(sl, at, "ravings_burst", 1.6f, 1f);
    }

    /** Sequence 2 and 1 at 100 Ravings: a crown of black script; gone with the next cast (EverlastingRavings.irresistible: true while and just after it). */
    static void irresistible(ServerLevel sl, LivingEntity who) {
        int run = ++runs, step = 200;
        CROWNED.put(who.getUUID(), run);
        boolean[] cast = {false};
        play(sl, who.position(), "ravings_burst", 0.7f, 1.35f);
        ParticleShapes.burst(sl, GLYPHS.color(RED_SCRIPT), brow(who), 12, 0.04, 0.14);
        Later.repeat(sl, 10, who instanceof Player ? 72000 : step, t -> {
            if (CROWNED.getOrDefault(who.getUUID(), 0) != run) return false;
            if (!who.isAlive() || who.level() != sl) return false;
            if (who instanceof Player) {                                                     // a mob's first question would begin its window, so nobody asks
                boolean now = EverlastingRavings.irresistible(who);
                if (cast[0] && !now) return false;
                cast[0] |= now;
            }
            if (t % step == 0) {
                ParticleShapes.clearModels(sl, who, CROWN_TAG);
                ModelFx crown = CROWN.tag(CROWN_TAG).scale(1.04f * (upright(who) ? tall(who) : wide(who))).lifetime(step + 6).fade(t == 0 ? 4 : 0, 6).spin(0.6f);
                if (t == 0) crown = crown.key(0, ModelFx.pose().up(1.1f).scale(1.8f)).key(12, ModelFx.pose().up(0.02f).scale(1f), ModelFx.Ease.OUT);
                ParticleShapes.modelOnHead(sl, crown, who, 0.02, t * 0.6f % 360, 0, 0);
            }
            if (t % 20 == 0) ParticleShapes.spawn(sl, GLYPHS.color(RED_SCRIPT).size(0.08f), head(who).add(SpellFx.jitter(0.5)).add(0, 0.3, 0), new Vec3(0, 0.04, 0));
            return true;
        }, () -> {
            if (CROWNED.getOrDefault(who.getUUID(), 0) == run) irresistibleGone(sl, who);
        });
    }

    /** The crown of script falls apart. By itself when it has been used; earlier if something takes it away. */
    static void irresistibleGone(ServerLevel sl, LivingEntity who) {
        if (CROWNED.remove(who.getUUID()) == null) return;
        ParticleShapes.clearModels(sl, who, CROWN_TAG);
        if (who.isAlive() && who.level() == sl) ParticleShapes.burst(sl, GLYPHS.color(RED_SCRIPT), brow(who).add(0, 0.3, 0), 10, 0.05, 0.2);
    }

    // =========================
    // Key 1: the ladder and the Words
    // =========================

    /** They kneel in a ring of script; a pale likeness of them rises out of the body up a ladder of light. */
    static void worship(ServerLevel sl, ServerPlayer player, int ticks) {
        String tag = WORSHIP_TAG + player.getUUID();
        ParticleShapes.clearModels(sl, player.position(), tag);
        ParticleShapes.clearModels(sl, player, tag);
        int stays = ticks + 30;
        Vec3 at = player.position(), ahead = Spells.flatLook(player);
        float yaw = player.getYRot();
        ParticleShapes.model(sl, CIRCLE.tag(tag).scale(1.15f).lifetime(stays).fade(6, 12).spin(0.7f)
                .key(0, ModelFx.pose().scale(0.3f)).key(14, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), at.add(0, 0.04, 0), yaw, 0, 0);
        Vec3 foot = at.add(ahead.scale(1.75));                                               // far enough not to stand before their eyes
        ParticleShapes.model(sl, LADDER.tag(tag).scale(1f).lifetime(stays - 6).delay(6).fade(8, 14)
                .key(0, ModelFx.pose().up(-2.4f)).key(22, ModelFx.pose().up(0), ModelFx.Ease.OUT), foot, yaw, 0, 0);
        // the way the ladder stands, not the way the body turns: it would climb beside it
        ModelFx soul = SOUL.tag(tag).lifetime(stays - 14).delay(14).fade(8, 16);
        ParticleShapes.modelOn(sl, climbs(soul.unseenByWearer(), stays - 14, 0, 1.38f), player, Vec3.ZERO, yaw, 0, 0);
        ParticleShapes.modelOn(sl, climbs(soul.firstPersonOnly(), stays - 14, 0.95f, 1.38f), player, Vec3.ZERO, yaw, 0, 0);    // they see it leave, from a step ahead
        scriptRing(sl, at, 2.3, 0.34f, tint(170, PATHWAY), ticks, 10);
        Later.times(sl, 10, 8, Math.max(1, ticks / 8), i -> {
            Heaven heaven = Heaven.all().get(i % 7);
            ParticleShapes.spawn(sl, MOTE.color(tint(255, heaven.rgb)).endColor(tint(0, heaven.rgb)), foot.add(SpellFx.jitter(0.7)).add(0, 0.3, 0), new Vec3(0, 0.09, 0));
            ParticleShapes.spawn(sl, GLYPHS, at.add(SpellFx.jitter(1.6)).multiply(1, 0, 1).add(0, at.y + 0.1, 0), new Vec3(0, 0.05, 0));
        });
        play(sl, at, "worship", 0.9f, 1f);
    }

    /** Out of the body, to the ladder and up it, hand over hand. */
    private static ModelFx climbs(ModelFx soul, int ticks, float from, float ladder) {
        ModelFx climbs = soul.scale(0.94f).key(0, ModelFx.pose().forward(from).up(-0.1f).scale(0.9f)).during(0, 16, ModelFx.pose().forward(ladder).up(0.25f).scale(1f), ModelFx.Ease.IN_OUT)
                .during(16, ticks, ModelFx.pose().up(0.25f + (ticks - 16) * 0.055f));
        for (int t = 0; t * 9 <= ticks; t++) climbs = climbs.during(t * 9, t * 9 + 9, ModelFx.pose().frame(t % 2 == 0 ? 3 : 0), ModelFx.Ease.IN_OUT);
        return climbs;
    }

    static void worshipEnds(ServerLevel sl, ServerPlayer player) {
        ParticleShapes.clearModels(sl, player.position(), WORSHIP_TAG + player.getUUID());
        ParticleShapes.clearModels(sl, player, WORSHIP_TAG + player.getUUID());
        flatRing(sl, RING_SCRIPT_FLAT.color(tint(200, LILAC)), player.position(), 1.7, 14, 0);
        ParticleShapes.burst(sl, GLYPHS, chest(player), 8, 0.03, 0.1);
    }

    /** Behind them a tall gate of its metal stands for 3 s, swings open, and light of its heaven falls out. The Formless Door: only a frame, and nothing in it. */
    static void gateOpens(ServerLevel sl, ServerPlayer player, Heaven heaven) {
        Vec3 look = Spells.flatLook(player);
        Vec3 at = Spells.groundAt(player, sl, player.position().add(look.scale(-2.4)));
        gate(sl, at, player.getYRot(), heaven, 1.05f, 72, true, "");
        flatRing(sl, RING_SCRIPT_FLAT.color(tint(220, glowOf(heaven))), at, 2.6, 24, 6);
        ParticleShapes.modelOnTurning(sl, emblem(heaven).unseenByWearer().aura(tint(80, glowOf(heaven)), 0.06f, 3).scale(0.8f).delay(30).lifetime(40).fade(3, 10).spin(4f)
                .key(0, ModelFx.pose().scale(0.2f)).key(8, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK), player, over(player, 0.6), 0, 0, 0);
        ParticleShapes.modelOnTurning(sl, emblem(heaven).firstPersonOnly().aura(tint(80, glowOf(heaven)), 0.03f, 3).scale(0.3f).delay(30).lifetime(38).fade(4, 5).spin(4f)      // they themselves see its sign come to them
                .key(0, ModelFx.pose().forward(2.6f).up(0.5f).scale(0.3f)).key(14, ModelFx.pose().forward(1.3f).up(0.18f).scale(1f), ModelFx.Ease.OUT).key(24, ModelFx.pose()).key(38, ModelFx.pose().forward(0.4f).up(-0.2f).scale(0.3f), ModelFx.Ease.IN),
                player, new Vec3(0, player.getEyeHeight(), 0), 0, 0, 0);
        Later.run(sl, 16, () -> ParticleShapes.cone(sl, sparkOf(heaven), at.add(0, 1.5, 0), look, 50, 12, 0.1, 0.35));      // past them, so they see it too
        play(sl, at, "gate_opens", 1.3f, 1f);
        play(sl, at, "word_" + heaven.id, 0.5f, 0.8f);
    }

    static void gateCloses(ServerLevel sl, ServerPlayer player, Heaven heaven) {
        Vec3 look = Spells.flatLook(player), side = look.cross(new Vec3(0, 1, 0));
        Vec3 at = Spells.groundAt(player, sl, player.position().add(look.scale(-2.2)).add(side.scale(-3.6)));                // left of where another may be opening
        gate(sl, at, player.getYRot() + 25, heaven, 0.9f, 34, false, "");
        play(sl, at, "gate_closes", 1.1f, 1f);
    }

    /** Seven small lights, one of each gate, go up round them. */
    static void contemplation(ServerLevel sl, ServerPlayer player) {
        ParticleShapes.modelOnTurning(sl, CIRCLE.scale(0.95f).lifetime(70).fade(8, 26).spin(1.2f).key(0, ModelFx.pose().scale(0.4f)).key(20, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), player, new Vec3(0, 0.05, 0), 0, 0, 0);
        for (int i = 0; i < 7; i++) {
            Heaven heaven = Heaven.all().get(i);
            ParticleShapes.modelOn(sl, orbiting(emblem(heaven).scale(0.26f).aura(tint(90, glowOf(heaven)), 0.04f, 2).delay(i * 3).lifetime(64).fade(5, 16).spin(6f), 1.35, i * 360.0 / 7, 260, 64, 0.2, 2.3),
                    player, Vec3.ZERO, 0, 0, 0);
        }
        play(sl, player.position(), "insight", 0.8f, 0.8f);
    }

    /** The emblem of a gate sinks into a friend's brow. */
    static void insightShared(ServerLevel sl, LivingEntity friend, Heaven heaven) {
        ModelFx sign = emblem(heaven).aura(tint(90, glowOf(heaven)), 0.05f, 3).lifetime(30).fade(3, 4)
                .key(0, ModelFx.pose().forward(1.3f).up(0.35f).scale(0.2f)).key(9, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK).key(14, ModelFx.pose())
                .key(28, ModelFx.pose().forward(0.18f).up(0).scale(0.15f), ModelFx.Ease.IN);
        ParticleShapes.modelOnTurning(sl, sign.scale(0.62f).unseenByWearer(), friend, new Vec3(0, friend.getEyeHeight(), 0), 0, 0, 0);
        ParticleShapes.modelOnTurning(sl, sign.scale(0.3f).firstPersonOnly(), friend, new Vec3(0, friend.getEyeHeight(), 0), 0, 0, 0);
        Later.run(sl, 27, () -> {
            if (friend.level() != sl) return;
            ParticleShapes.burst(sl, sparkOf(heaven), brow(friend), 8, 0.03, 0.1);
            flatRing(sl, RING_THIN_FLAT.color(tint(220, glowOf(heaven))), friend.position(), 1.3, 14, 0);
        });
        play(sl, friend.position(), "insight", 0.8f, 1.1f);
    }

    /** What every Word has: its rings, in the metal of its gate. */
    private static void speaks(ServerLevel sl, LivingEntity caster, Heaven heaven, boolean loud) {
        voiceRings(sl, caster, heaven.rgb, loud);
        play(sl, caster.position(), "word_" + heaven.id, 1f, 1f);
    }

    /** A lead weight on a chain drops onto its shoulders and stays while it is heavy. */
    static void leadenWord(ServerLevel sl, LivingEntity caster, LivingEntity target, int ticks) {
        speaks(sl, caster, Heaven.LEAD, false);
        written(sl, LINE_WORDS, mouth(caster), head(target), 0.3f, tint(230, 0xB4C2D4), 2.6, 4);
        weight(sl, target, ticks, 1f);
        Later.run(sl, 7, () -> {
            if (target.level() != sl) return;
            flatRing(sl, RING_THIN_FLAT.color(tint(230, 0x9BA6B6)), target.position(), 1.7 * wide(target), 13, 0);
            ParticleShapes.burst(sl, sparkOf(Heaven.LEAD), brow(target), 8, 0.05, 0.18);
        });
    }

    /** The weight itself: falls in 6 ticks, sits on the head and shoulders for 'ticks', its chain slack beside it. */
    static void weight(ServerLevel sl, LivingEntity target, int ticks, float size) {
        ParticleShapes.clearModels(sl, target, WEIGHT_TAG);
        float w = Mth.clamp(target.getBbWidth() / 0.6f, 0.6f, 3.6f) * size, h = target.getBbHeight();
        ParticleShapes.modelOnTurning(sl, WEIGHT.tag(WEIGHT_TAG).unseenByWearer().scale(0.76f * w).lifetime(ticks).fade(1, 8)
                .key(0, ModelFx.pose().up(4.2f).roll(9)).key(6, ModelFx.pose().up(0).roll(0), ModelFx.Ease.IN).key(8, ModelFx.pose().up(0.1f).roll(-3), ModelFx.Ease.OUT)
                .key(10, ModelFx.pose().up(0).roll(0), ModelFx.Ease.IN), target, new Vec3(0, h * 0.97, 0), 0, 0, 0);
        ParticleShapes.modelOnTurning(sl, CHAIN.tag(WEIGHT_TAG).unseenByWearer().scale(0.76f * w, 1.4f, 0.76f * w).lifetime(12).fade(1, 6)
                .key(0, ModelFx.pose().up(4.2f)).key(6, ModelFx.pose().up(0), ModelFx.Ease.IN).key(12, ModelFx.pose().up(-0.4f)), target, new Vec3(0, h * 0.97 + 1.15 * w, 0), 0, 0, 0);
        if (upright(target)) ParticleShapes.modelOnTurning(sl, CHAINS.tag(WEIGHT_TAG).unseenByWearer().scale(1.02f * w, h / 2f, 1.02f * w).delay(6).lifetime(Math.max(6, ticks - 6)).fade(2, 8), target, Vec3.ZERO, 0, 0, 0);
    }

    /** Petals and a soft bell: forgotten (enemy) or healed (friend). */
    static void sweetWord(ServerLevel sl, LivingEntity caster, LivingEntity target, boolean friend) {
        speaks(sl, caster, Heaven.TIN, false);
        if (caster != target) written(sl, LINE_WORDS, mouth(caster), head(target), 0.3f, tint(235, 0xFFC6DA), 2.2, 4);
        showOn(sl, target, BELL_TIN.scale(0.95f * signSize(target)).lifetime(34).fade(2, 9)
                .key(0, ModelFx.pose().scale(0.2f).roll(-30)).key(5, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK).key(9, ModelFx.pose().roll(28), ModelFx.Ease.IN_OUT)
                .key(15, ModelFx.pose().roll(-24), ModelFx.Ease.IN_OUT).key(21, ModelFx.pose().roll(18), ModelFx.Ease.IN_OUT).key(27, ModelFx.pose().roll(-10), ModelFx.Ease.IN_OUT)
                .key(34, ModelFx.pose().roll(0)), over(target, friend ? 1.15 : 1.0));
        Vec3 at = target.position();
        for (int i = 0; i < 12; i++) {
            double a = i * Math.TAU / 12;
            Vec3 way = new Vec3(Math.cos(a), 0, Math.sin(a));
            ParticleShapes.spawn(sl, PETAL, friend ? at.add(way.scale(0.7 * wide(target))).add(0, 0.2 + 0.12 * i, 0) : head(target).add(way.scale(0.3)).add(0, 0.5, 0),
                    way.cross(new Vec3(0, 1, 0)).scale(0.09).add(0, friend ? 0.07 : 0, 0));
        }
        if (friend) blossom(sl, target, 1.5f, 40);
        else showOn(sl, target, LID.color(0xFFFFC6DA).scale(0.42f * signSize(target)).delay(3).lifetime(24).fade(3, 10).key(0, ModelFx.pose().forward(0.45f * wide(target)).up(0.12f)).key(24, ModelFx.pose().up(-0.05f)),
                new Vec3(0, target.getEyeHeight(), 0));
    }

    /** A flower of Venus opens under someone's feet. */
    static void blossom(ServerLevel sl, LivingEntity under, float size, int ticks) {
        ParticleShapes.modelOn(sl, BLOSSOM.scale(size * wide(under)).lifetime(ticks).fade(2, ticks / 3).spin(1.2f)
                .key(0, ModelFx.pose().frame(0.6f).scale(0.25f)).key(12, ModelFx.pose().frame(3).scale(1f), ModelFx.Ease.OUT).key(ticks, ModelFx.pose().scale(1.12f)),
                under, new Vec3(0, 0.02, 0), sl.getRandom().nextFloat() * 72, 0, 0);
    }

    /** A cone of bronze shock rings and dust. */
    static void thunderousWord(ServerLevel sl, LivingEntity caster, Vec3 direction, double range) {
        voiceRings(sl, caster, Heaven.BRONZE.rgb, true);
        Vec3 from = mouth(caster), way = direction.normalize();
        float far = (float) range;
        for (int i = 0; i < 3; i++) {                                                         // thunder rolls away from the mouth, wider and wider
            ParticleShapes.modelFacing(sl, RING_SHOCK.color(i == 2 ? 0xFFFFF1D0 : 0xFFFFC27A).delay(i * 3).lifetime(12).fade(0, 7).key(0, ModelFx.pose().scale(0.5f).forward(0.5f).roll(i * 31))
                    .key(12, ModelFx.pose().scale(far * (0.95f - 0.17f * i)).forward(far).roll(i * 31 + 24), ModelFx.Ease.OUT), from, way);
        }
        Vec3 side = way.cross(new Vec3(0, 1, 0)).normalize(), up = side.cross(way);
        for (int i = 0; i < 5; i++) {                                                         // bolts inside it
            double a = i * Math.TAU / 5 + 0.5, wide = far * 0.3;
            Vec3 to = from.add(way.scale(far * (0.7 + 0.06 * i))).add(side.scale(Math.cos(a) * wide)).add(up.scale(Math.sin(a) * wide * 0.6));
            ParticleShapes.slashBetween(sl, LINE_THUNDER.color(0xF0FFC27A).core(0xF0FFF7E4).width(0.7f).delay(1 + i).lifetime(7).sweep(2), from.add(way.scale(0.8)), to);
        }
        ParticleShapes.cone(sl, sparkOf(Heaven.BRONZE), from, way, 60, 12, 0.25, 0.7);
        ParticleShapes.cone(sl, MOTE.color(0xFFE7BB78).endColor(0x00C08A4A), from, way, 55, 10, 0.2, 0.6);
        play(sl, caster.position(), "word_bronze", 1.4f, 1f);
    }

    /** A streak of quicksilver from here to there and winged ripples at both ends. */
    static void quicksilverWord(ServerLevel sl, LivingEntity caster, Vec3 from, Vec3 to) {
        Vec3 a = from.add(0, caster.getBbHeight() * 0.5, 0), b = to.add(0, caster.getBbHeight() * 0.5, 0), way = b.subtract(a);
        play(sl, from, "word_iron", 1f, 1f);
        for (int i = 0; i < 3; i++) {
            Vec3 off = i == 0 ? Vec3.ZERO : new Vec3(0, i == 1 ? 0.55 : -0.5, 0);
            ParticleShapes.slashBetween(sl, LINE_QUICK.color(0xF0CDECF5).core(0).width(i == 0 ? 1.1f : 0.5f).delay(i).lifetime(13).sweep(4), a.add(off), b.add(off));
        }
        if (way.lengthSqr() > 0.05) written(sl, LINE_WORDS, a.add(0, 0.9, 0), b.add(0, 0.9, 0), 0.3f, tint(220, 0xB8F0FF), 3.5, 9);
        Vec3 look = way.horizontalDistanceSqr() < 0.01 ? Spells.flatLook(caster) : way;
        for (int i = 0; i < 2; i++) {
            Vec3 end = i == 0 ? from : to;
            ParticleShapes.model(sl, WINGED_RING.scale(1f).delay(i * 3).lifetime(20).fade(1, 10).key(0, ModelFx.pose().scale(0.3f)).key(8, ModelFx.pose().scale(1.35f), ModelFx.Ease.OUT_BACK)
                    .key(20, ModelFx.pose().scale(1.7f).up(0.5f)), end.add(0, 0.95, 0), Spells.yawOf(look) + (i == 0 ? 180 : 0), 0, 0);
            flatRing(sl, RING_SOUND_FLAT.color(tint(230, Heaven.IRON.rgb)), end, 1.5, 14, i * 3);
        }
        ParticleShapes.line(sl, sparkOf(Heaven.IRON), a, b, 1.6);
    }

    /** A word written in red metal flies and cuts across it. */
    static void cuttingWord(ServerLevel sl, LivingEntity caster, LivingEntity target) {
        speaks(sl, caster, Heaven.MIXED, false);
        int ticks = Mth.clamp((int) (caster.distanceTo(target) / 2.2), 3, 8);
        wordFlies(sl, caster, target, 0xE0604A, sl.getRandom().nextInt(3), 0.75f * signSize(target), ticks);
        Later.run(sl, ticks, () -> {
            if (target.level() != sl) return;
            Vec3 at = chest(target), way = target.position().subtract(caster.position()).multiply(1, 0, 1);
            Vec3 side = (way.lengthSqr() < 0.01 ? Spells.flatLook(caster) : way.normalize()).cross(new Vec3(0, 1, 0)).scale(0.95 * wide(target));
            double h = 0.6 * tall(target);
            for (int i = 0; i < 2; i++) {                                                     // a cross, like a word struck out
                Vec3 a = at.add(side.scale(i == 0 ? 1 : -1)).add(0, h, 0), b = at.add(side.scale(i == 0 ? -1 : 1)).add(0, -h, 0);
                ParticleShapes.slashBetween(sl, LINE_INK.color(0xF0E0483A).width(0.42f).delay(i * 2).lifetime(12).sweep(2), a, b);
                ParticleShapes.slashBetween(sl, THREAD.color(0xF0FFC9A6).delay(i * 2).lifetime(7), a, b);
            }
            ParticleShapes.burst(sl, sparkOf(Heaven.MIXED), at, 12, 0.08, 0.3);
        });
    }

    /** A silver finger, or a seal, laid over its mouth while it is silent. */
    static void hushedWord(ServerLevel sl, LivingEntity caster, LivingEntity target, int ticks) {
        speaks(sl, caster, Heaven.SILVER, false);
        ParticleShapes.clearModels(sl, target, FINGER_TAG);
        int stays = Math.max(16, ticks);
        if (upright(target)) {
            float t = tall(target), ahead = 0.3f * t + 0.14f;
            ParticleShapes.modelOnHead(sl, FINGER.tag(FINGER_TAG).scale(0.7f * t).lifetime(stays).fade(2, 6).key(0, ModelFx.pose().forward(ahead + 0.7f).up(-0.5f))
                    .key(6, ModelFx.pose().forward(ahead).up(0), ModelFx.Ease.OUT), target, -0.33 * t, 0, 0, 0);
        } else {
            showOn(sl, target, popping(FINGER.tag(FINGER_TAG), 0.9f * signSize(target), stays), over(target, 0.75));
        }
        showOn(sl, target, RING_SCRIPT.color(tint(220, 0xDCE6F5)).scale(1.3f * signSize(target)).lifetime(Math.min(stays, 30)).fade(2, 10)
                .key(0, ModelFx.pose().scale(1.8f).forward(0.6f * wide(target))).key(7, ModelFx.pose().scale(1f), ModelFx.Ease.OUT).key(30, ModelFx.pose().roll(40).scale(0.92f)), new Vec3(0, target.getEyeHeight(), 0));
        ParticleShapes.burst(sl, sparkOf(Heaven.SILVER), brow(target), 7, 0.02, 0.07);
        if (target instanceof ServerPlayer player) playFor(player, "word_silver", 0.8f, 0.8f);
    }

    /** A small sun opens there and goes out. */
    static void radiantWord(ServerLevel sl, LivingEntity caster, Vec3 at, double radius) {
        speaks(sl, caster, Heaven.GOLD, false);
        sun(sl, at.add(0, 1.9, 0), (float) radius * 0.4f, 18);
        flatRing(sl, RING_THIN_FLAT.color(0xF0FFE08A), at, radius, 13, 2);
        ParticleShapes.burst(sl, sparkOf(Heaven.GOLD), at.add(0, 1.9, 0), 16, 0.12, 0.42);
    }

    /** A sun flares up in the air and goes out again: size 1 = 0.8 blocks, its light three times as wide. */
    static void sun(ServerLevel sl, Vec3 at, float size, int ticks) {
        ModelFx.Pose small = ModelFx.pose().scale(0.12f), full = ModelFx.pose().scale(1f), gone = ModelFx.pose().scale(0.3f);
        ParticleShapes.model(sl, SUN.scale(size).lifetime(ticks).fade(0, ticks / 3).spin(7f).key(0, small).key(5, full, ModelFx.Ease.OUT_BACK).key(ticks, gone, ModelFx.Ease.IN), at, 0, 0, 0);
        facing(sl, CORONA.scale(size * 1.1f).lifetime(ticks).fade(1, ticks / 2).key(0, small).key(5, full.roll(20), ModelFx.Ease.OUT_BACK).key(ticks, ModelFx.pose().scale(1.25f).roll(55)), at);
        facing(sl, CORONA.color(0x80FFE9A0).scale(size * 1.45f).lifetime(ticks - 3).fade(1, ticks / 2).key(0, small).key(7, full.roll(-30), ModelFx.Ease.OUT).key(ticks, ModelFx.pose().roll(-70)), at);
    }

    /** The Formless Door opens in the air: no sound at all for a moment, light bends in, then a black ripple. */
    static void unspokenWord(ServerLevel sl, LivingEntity caster, Vec3 at, double radius) {
        Vec3 way = at.subtract(caster.position()).multiply(1, 0, 1);
        float yaw = Spells.yawOf(way.lengthSqr() < 0.01 ? Spells.flatLook(caster) : way) + 180;                              // it opens toward them
        voidDoor(sl, at, yaw, 1f, 46);
        Vec3 middle = at.add(0, 1.9, 0);
        for (int i = 0; i < 9; i++) {                                                         // light is drawn in
            double a = i * Math.TAU / 9, up = Math.sin(i * 2.4) * 1.6;
            Vec3 from = middle.add(Math.cos(a) * radius * 0.9, up, Math.sin(a) * radius * 0.9);
            ParticleShapes.slashBetween(sl, THREAD.color(tint(210, i % 2 == 0 ? 0xFFFFFF : LILAC)).width(0.07f).taper(SlashFx.Taper.COMET).delay(3 + i % 4).lifetime(12).sweep(6), from, middle.add(from.subtract(middle).scale(0.12)));
        }
        SpellFx.closingRing(sl, at, Math.min(radius, WIDEST_SHEET), tint(200, LILAC), 14, 2);
        Later.run(sl, 16, () -> {
            for (int i = 0; i < 3; i++) flatRing(sl, RING_VOID_FLAT, at, radius, 18, i * 4);
            ParticleShapes.model(sl, RING_VOID.scale(1f).lifetime(16).fade(0, 10).key(0, ModelFx.pose().scale(0.6f)).key(16, ModelFx.pose().scale(5f), ModelFx.Ease.OUT), middle, yaw, 0, 0);
            ParticleShapes.burst(sl, sparkOf(Heaven.FORMLESS).size(0.14f), middle, 14, 0.1, 0.4);
            scriptRing(sl, at, radius * 0.8, 0.6f, tint(220, 0xEDE6FF), 24, 2);
        });
        play(sl, at, "word_formless", 1.3f, 1f);                                              // it begins with a second of nothing
    }

    /** The Formless Door with what is behind it: a frame and the night in it. */
    static void voidDoor(ServerLevel sl, Vec3 at, float yaw, float size, int ticks) {
        ModelFx frame = ModelFx.of("everlasting/gate_formless").glow().scale(size).lifetime(ticks).fade(3, 9);
        ParticleShapes.model(sl, frame.key(0, ModelFx.pose().scale(0.86f)).key(10, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), at, yaw, 0, 0);
        ParticleShapes.model(sl, lying("gate_formless_void").scale(1f).delay(5).lifetime(ticks - 7).fade(5, 7).key(0, ModelFx.pose().scale(0.8f * size)).key(9, ModelFx.pose().scale(size), ModelFx.Ease.OUT), at, yaw, 0, 0);
    }

    // =========================
    // Key 2
    // =========================

    /** A small sign over its head that only the viewer sees (sword, bow, spark, fuse, running foot, heart, closed eye, shield, wandering dots), red when it means you. Every 10 ticks. */
    static void intention(ServerPlayer viewer, LivingEntity creature, Intentions.Kind kind, boolean meansYou) {
        long now = viewer.level().getGameTime();
        Map<Integer, Shown> seen = SIGNS.computeIfAbsent(viewer.getUUID(), id -> new HashMap<>());
        if (seen.size() > 120) seen.values().removeIf(old -> now - old.at > 40);
        Shown before = seen.put(creature.getId(), new Shown(kind, meansYou, now));
        boolean same = before != null && before.kind == kind && before.meansYou == meansYou && now - before.at <= 14;
        String name = switch (kind) {
            case STRIKE -> "strike";
            case SHOOT -> "shoot";
            case CAST -> "cast";
            case BURST -> "burst";
            case FLEE -> "flee";
            case HEAL -> "heal";
            case HIDE -> "hide";
            case GUARD -> "guard";
            case WANDER -> "wander";
        };
        boolean calm = kind == Intentions.Kind.WANDER && !meansYou;
        ModelFx model = sign(name).tag(SIGN_TAG).color(meansYou ? 0xFFFF6A5E : calm ? 0xB0CDBBFF : VOICE).lifetime(13).fade(same ? 0 : 1, 2);
        if (meansYou) model = model.aura(0x60FF3A30, 0.05f, 2);
        float size = (calm ? 0.36f : 0.58f) * signSize(creature);
        model = same ? model.scale(size) : model.scale(size).key(0, ModelFx.pose().scale(0.3f)).key(4, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK);
        clearFor(viewer, creature, SIGN_TAG);
        showOnFor(viewer, creature, model, over(creature, 0.46));
    }

    /** The words strike: a quill stroke across it, and a small sign for each remark's id (Remarks.TAUNTS). */
    static void remark(ServerLevel sl, LivingEntity speaker, LivingEntity target, String id) {
        voiceRings(sl, speaker, LILAC, false);
        Vec3 at = chest(target), way = at.subtract(speaker.getEyePosition());
        Vec3 flat = way.horizontalDistanceSqr() < 0.01 ? Spells.flatLook(speaker) : way.multiply(1, 0, 1).normalize();
        Vec3 side = flat.cross(new Vec3(0, 1, 0)).scale(0.85 * wide(target)), before = at.subtract(flat.scale(0.35 * wide(target)));
        Vec3 a = before.subtract(side).add(0, 0.55 * tall(target), 0), b = before.add(side).add(0, -0.4 * tall(target), 0);
        ParticleShapes.slashBetween(sl, LINE_INK.color(0xF02A2060).width(0.5f).delay(3).lifetime(18).sweep(4), a, b);
        ParticleShapes.slashBetween(sl, LINE_WORDS.color(0xE0CDBBFF).width(0.26f).delay(5).lifetime(18).sweep(5), a.add(0, -0.35, 0), b.add(0, 0.02, 0));
        float yaw = Spells.yawOf(flat);
        Vec3 stroke = b.subtract(a);                                                          // the pen's point runs along it
        ParticleShapes.model(sl, QUILL.scale(0.62f * signSize(target)).lifetime(16).fade(2, 6).key(0, ModelFx.pose().right(-0.3f).up(0.4f).roll(28).pitch(-18))
                .key(3, ModelFx.pose().right(0).up(0), ModelFx.Ease.IN).key(8, ModelFx.pose().right((float) stroke.horizontalDistance()).up((float) stroke.y).roll(44), ModelFx.Ease.OUT)
                .key(16, ModelFx.pose().right((float) stroke.horizontalDistance() + 0.4f).up((float) stroke.y + 0.7f)), a, yaw, 0, 0);
        showOn(sl, target, popping(sign(REMARK_SIGNS.getOrDefault(id, "tell_me")).color(VOICE), 0.52f * signSize(target), 34).delay(6), over(target, 0.55));
        ParticleShapes.burst(sl, INK_DROP.color(0xFF2A2060).endColor(0x80141029), at, 5, 0.05, 0.16);
        play(sl, target.position(), "quill", 0.9f, 1f);
    }

    /** A laurel of light settles on the friend. */
    static void praise(ServerLevel sl, LivingEntity speaker, LivingEntity friend, String id) {
        if (speaker != friend) reaches(sl, speaker, friend, VOICE);
        voiceRings(sl, speaker, VOICE, false);
        float size = upright(friend) ? tall(friend) : wide(friend) * 0.9f;
        ParticleShapes.modelOnHead(sl, LAUREL.scale(size).lifetime(80).fade(4, 14).key(0, ModelFx.pose().up(1.2f).scale(1.7f).spin(-120)).key(16, ModelFx.pose().up(0).scale(1f).spin(0), ModelFx.Ease.OUT)
                .key(66, ModelFx.pose()).key(80, ModelFx.pose().up(0.3f).scale(1.2f)), friend, 0.02, 0, 0, 0);
        showOn(sl, friend, popping(sign(REMARK_SIGNS.getOrDefault(id, "crown")).color(0xFFFFE08A), 0.42f * signSize(friend), 36).delay(12), over(friend, 0.5));
        flatRing(sl, RING_SCRIPT_FLAT.color(tint(220, 0xFFE9A0)), friend.position(), 1.4 * wide(friend), 22, 8);
        for (int i = 0; i < 6; i++) ParticleShapes.spawn(sl, MOTE, friend.position().add(SpellFx.jitter(1.1)).add(0, 0.4, 0), new Vec3(0, 0.08 + 0.01 * i, 0));
        play(sl, friend.position(), "praise", 0.9f, 1f);
    }

    private static final List<String> KINDS = List.of("melee", "shot", "fire", "blast", "spell", "fall");

    private static String kindOr(String kind) {
        return KINDS.contains(kind) ? kind : "spell";
    }

    /** The blow is drawn in the air and struck through with red ink, then hangs as a small card by the shoulder. */
    static void critique(ServerLevel sl, LivingEntity speaker, String kind, int ticks) {
        String drawn = kindOr(kind);
        float t = tall(speaker);
        Vec3 before = new Vec3(0, speaker.getEyeHeight() + 0.12 * t, 0);
        ModelFx.Pose sinks = ModelFx.pose().forward(-0.1f).right(-0.55f * t).scale(0.3f);           // it faces the critic, so ahead of them is behind it
        ParticleShapes.modelOnTurning(sl, light("sketch_" + drawn).scale(1.25f * t).lifetime(34).fade(5, 5).key(0, ModelFx.pose().forward(-1.9f * t)).key(24, ModelFx.pose()).key(34, sinks, ModelFx.Ease.IN), speaker, before, 180, 0, 0);
        ParticleShapes.modelOnTurning(sl, RED_STROKE.scale(1.25f * t).delay(9).lifetime(25).fade(0, 5).key(0, ModelFx.pose().forward(-1.86f * t).frame(0)).key(6, ModelFx.pose().frame(4)).key(15, ModelFx.pose()).key(25, sinks, ModelFx.Ease.IN),
                speaker, before, 180, 0, 0);
        Later.run(sl, 13, () -> ParticleShapes.burst(sl, INK_DROP, speaker.getEyePosition().add(Spells.flatLook(speaker).scale(1.9)), 6, 0.04, 0.14));
        LinkedHashMap<String, Long> cards = CARDS.computeIfAbsent(speaker.getUUID(), id -> new LinkedHashMap<>());
        long now = sl.getGameTime();
        cards.values().removeIf(due -> due <= now);
        cards.remove(drawn);
        cards.put(drawn, now + ticks);
        int place = cards.size() - 1;
        while (cards.size() > 3) {                                                            // three cards are the most anyone keeps
            String oldest = cards.keySet().iterator().next();
            cards.remove(oldest);
            ParticleShapes.clearModels(sl, speaker, CARD_TAG + oldest);
            place = 2;
        }
        float out = 0.6f * t + 0.12f * place, high = 1.66f * t - 0.46f * t * place;
        ParticleShapes.clearModels(sl, speaker, CARD_TAG + drawn);
        ModelFx card = middle("card_" + drawn).tag(CARD_TAG + drawn).unseenByWearer().scale(0.95f * t).delay(32).lifetime(Math.max(20, ticks - 32)).fade(3, 10)
                .key(0, ModelFx.pose().right(out).forward(0.08f).scale(0.4f).yaw(16)).key(6, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK);
        for (int i = 1; i <= Math.min(20, ticks / 30); i++) card = card.key(6 + i * 30, ModelFx.pose().up(i % 2 == 0 ? 0 : 0.05f).yaw(i % 2 == 0 ? 16 : 24), ModelFx.Ease.IN_OUT);
        ParticleShapes.modelOnTurning(sl, card, speaker, new Vec3(0, high, 0), 0, 0, 0);
        play(sl, speaker.position(), "critique", 0.9f, 1f);
    }

    /** A blow of that kind loses its force on a struck-out sketch. */
    static void critiqueHelps(ServerLevel sl, LivingEntity who, String kind) {
        String drawn = kindOr(kind);
        Vec3 at = new Vec3(0, who.getBbHeight() * 0.62, 0);
        float size = 0.95f * signSize(who);
        ModelFx.Pose before = ModelFx.pose().forward(0.6f * wide(who)).scale(0.7f), after = ModelFx.pose().scale(1.15f);
        showOn(sl, who, light("sketch_" + drawn).scale(size).lifetime(14).fade(0, 8).key(0, before).key(4, after, ModelFx.Ease.OUT), at);
        showOn(sl, who, RED_STROKE.scale(size).lifetime(14).fade(0, 8).key(0, before.frame(1)).key(4, after.frame(4), ModelFx.Ease.OUT), at);
        ParticleShapes.burst(sl, INK_DROP, chest(who), 4, 0.05, 0.16);
        play(sl, who.position(), "critique", 0.35f, 1.5f);
    }

    /** Every second while they comment: lines of handwriting run round them. */
    static void runningCommentary(ServerLevel sl, LivingEntity speaker) {
        float w = wide(speaker), turn = sl.getGameTime() * 4f % 360;                          // it goes on where the one before it is
        ParticleShapes.modelOn(sl, WRITING.color(tint(225, LILAC)).unseenByWearer().scale(w, tall(speaker), w).lifetime(26).fade(6, 6).spin(4f), speaker, new Vec3(0, speaker.getBbHeight() * 0.6, 0), turn, 0, 0);
        if (speaker instanceof Player) ParticleShapes.modelOn(sl, WRITING.color(tint(150, LILAC)).firstPersonOnly().scale(1.7f, 0.5f, 1.7f).lifetime(26).fade(6, 6).spin(4f), speaker, new Vec3(0, 0.35, 0), turn, 0, 0);
        ParticleShapes.spawn(sl, GLYPHS, head(speaker).add(SpellFx.jitter(0.6)), new Vec3(0, 0.03, 0));
        play(sl, speaker.position(), "murmur", 0.35f, 1f);
    }

    /** A small arrow at the edge of the view and a tick of the tongue. */
    static void warned(ServerPlayer player, Vec3 from) {
        Vec3 way = from.subtract(player.getEyePosition());
        double turn = Math.toRadians(Mth.wrapDegrees(Spells.yawOf(way.horizontalDistanceSqr() < 0.01 ? player.getLookAngle() : way) - player.getYRot()));      // 0 = ahead, right = +
        float x = 0.62f * (float) Math.sin(turn), y = 0.42f * (float) Math.cos(turn), roll = (float) Math.toDegrees(turn);
        ModelFx arrow = ARROW.color(0xFFFF7A66).aura(0x70FF3A30, 0.02f, 2).scale(0.3f).firstPersonOnly().lifetime(18).fade(1, 6)
                .key(0, ModelFx.pose().forward(1.1f).right(x * 1.5f).up(y * 1.5f).roll(roll).scale(1.6f)).key(5, ModelFx.pose().right(x).up(y).scale(1f), ModelFx.Ease.OUT);
        ParticleShapes.spawnFor(player, arrow.following(player, new Vec3(0, player.getEyeHeight() - player.getBbHeight(), 0)).turningWithHead(), player.position(), Vec3.ZERO);
        playFor(player, "warned", 0.8f, 1f);
    }

    /** Five stars over it, this many lit (1 to 5), then the verdict falls on it like a stamp. */
    static void review(ServerLevel sl, LivingEntity speaker, LivingEntity target, int stars, boolean dies) {
        float size = 0.62f * signSize(target);
        for (int i = 0; i < 5; i++) {
            boolean lit = i < stars;
            float x = (i - 2) * 0.62f * size, y = -Math.abs(i - 2) * Math.abs(i - 2) * 0.05f * size;
            showOn(sl, target, STAR_OFF.scale(size).lifetime(50).fade(2, 10).key(0, ModelFx.pose().right(-x).up(y).scale(0.3f)).key(5, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK), over(target, 0.75));
            if (!lit) continue;
            int on = 5 + i * 3;                                                               // from the reader's left to their right
            showOn(sl, target, STAR_ON.aura(0x60FFD968, 0.05f, 2).scale(size).delay(on).lifetime(50 - on).fade(0, 10).key(0, ModelFx.pose().right(-x).up(y).forward(0.03f).scale(1.9f).roll(-60))
                    .key(5, ModelFx.pose().scale(1.12f).roll(0), ModelFx.Ease.OUT_BACK), over(target, 0.75));
        }
        int ink = dies ? RED_INK : stars >= 4 ? 0xFFF2C14A : PATHWAY;
        ParticleShapes.model(sl, STAMP.scale(0.95f * signSize(target)).delay(20).lifetime(22).fade(1, 7).key(0, ModelFx.pose().up(3.4f)).key(6, ModelFx.pose().up(0), ModelFx.Ease.IN)
                .key(11, ModelFx.pose()).key(22, ModelFx.pose().up(1.6f), ModelFx.Ease.OUT), target.position().add(0, target.getBbHeight() + 0.05, 0), speaker.getYRot(), 0, 0);
        Later.run(sl, 26, () -> {
            Vec3 at = target.position().add(0, target.getBbHeight() + 0.08, 0);
            ParticleShapes.model(sl, VERDICT_FLAT.color(ink).scale((dies ? 2.2f : 1.5f) * signSize(target)).lifetime(26).fade(0, 14).key(0, ModelFx.pose().scale(0.7f)).key(4, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), at, speaker.getYRot(), 0, 0);
            facing(sl, VERDICT.color(tint(230, ink)).scale((dies ? 1.9f : 1.2f) * signSize(target)).lifetime(24).fade(0, 14).key(0, ModelFx.pose().forward(0.55f * wide(target)).scale(1.5f).roll(-14)).key(5, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), chest(target));
            flatRing(sl, RING_SOUND_FLAT.color(ink), target.position(), dies ? 3 : 1.8, 16, 0);
            ParticleShapes.burst(sl, INK_DROP.color(ink).endColor(tint(80, ink)), at, dies ? 14 : 8, 0.08, 0.28);
            play(sl, at, "review_stamp", dies ? 1.3f : 1f, dies ? 0.8f : 1f);
        });
    }

    // =========================
    // Key 3
    // =========================

    /** Sentence 0, 1, 2: a lectern of light stands before them; banners of script unroll wider each time. */
    static void address(ServerLevel sl, LivingEntity speaker, int sentence, double radius) {
        float t = tall(speaker);
        if (sentence == 0) {
            ParticleShapes.clearModels(sl, speaker, ADDRESS_TAG);
            ParticleShapes.modelOnTurning(sl, LECTERN.tag(ADDRESS_TAG).scale(0.92f * t).lifetime(130).fade(5, 10).key(0, ModelFx.pose().forward(0.95f * t).up(-0.8f)).key(9, ModelFx.pose().up(0), ModelFx.Ease.OUT_BACK), speaker, Vec3.ZERO, 0, 0, 0);
        }
        for (int side = -1; side <= 1; side += 2) {                                           // two more hang down behind them
            float x = side * (1.15f + 1.05f * sentence) * t, back = -0.75f - 0.12f * sentence;
            ParticleShapes.modelOnTurning(sl, BANNER.tag(ADDRESS_TAG).unseenByWearer().scale((1f + 0.08f * sentence) * t).lifetime(130 - sentence * 40 + 6).fade(3, 10)
                    .key(0, ModelFx.pose().right(x).forward(back).frame(0).yaw(-side * 7 * (sentence + 1))).key(4, ModelFx.pose()).key(18, ModelFx.pose().frame(3), ModelFx.Ease.OUT_BACK)
                    .key(60, ModelFx.pose().frame(2.75f), ModelFx.Ease.IN_OUT).key(100, ModelFx.pose().frame(3), ModelFx.Ease.IN_OUT), speaker, new Vec3(0, 0.25, 0), 0, 0, 0);
        }
        voiceRings(sl, speaker, LILAC, sentence == 2);
        fronts(sl, speaker.position(), radius, tint(150 + 30 * sentence, sentence == 2 ? VOICE : LILAC), 16, 7, 0.7f + 0.15f * sentence);
        scriptRing(sl, speaker.position(), 3.2 + 2.4 * sentence, 0.42f + 0.08f * sentence, tint(200, sentence == 2 ? VOICE : LILAC), 36, 0);
        play(sl, speaker.position(), "address_" + (sentence + 1), 1.3f, 1f);
    }

    static void addressEnds(ServerLevel sl, LivingEntity speaker, boolean broken) {
        ParticleShapes.clearModels(sl, speaker, ADDRESS_TAG);
        Vec3 at = speaker.position().add(Spells.flatLook(speaker).scale(0.95 * tall(speaker)));
        if (broken) {                                                                         // it falls over and the pages scatter
            ParticleShapes.model(sl, LECTERN.scale(0.92f * tall(speaker)).lifetime(16).fade(0, 8).key(12, ModelFx.pose().pitch(78).roll(14), ModelFx.Ease.IN), at, speaker.getYRot(), 0, 0);
            ParticleShapes.burst(sl, GLYPHS.color(RED_SCRIPT), at.add(0, 1.1, 0), 12, 0.06, 0.22);
            play(sl, at, "song_breaks", 0.8f, 1.2f);
            return;
        }
        ParticleShapes.model(sl, LECTERN.scale(0.92f * tall(speaker)).lifetime(16).fade(0, 12).key(16, ModelFx.pose().up(0.7f), ModelFx.Ease.IN), at, speaker.getYRot(), 0, 0);
        for (int i = 0; i < 10; i++) ParticleShapes.spawn(sl, GLYPHS.color(VOICE), at.add(SpellFx.jitter(1)).add(0, 1, 0), new Vec3(0, 0.1, 0));
    }

    static void laysDownArms(ServerLevel sl, LivingEntity listener, int ticks) {
        showOn(sl, listener, sign("arms").color(LILAC).scale(0.6f * signSize(listener)).lifetime(Mth.clamp(ticks, 20, 60)).fade(2, 10)
                .key(0, ModelFx.pose().up(0.7f).scale(0.4f)).key(6, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK).key(18, ModelFx.pose().up(0), ModelFx.Ease.OUT_BOUNCE), over(listener, 0.35));
        flatRing(sl, RING_SOUND_FLAT.color(tint(190, LILAC)), listener.position(), 1.3 * wide(listener), 18, 8);
        ParticleShapes.burst(sl, MOTE.color(LILAC).gravity(0.05f), chest(listener), 5, 0.02, 0.06);
    }

    /** A raised hand of light before them for as long as it lasts. */
    static void letMeFinish(ServerLevel sl, LivingEntity speaker, int ticks) {
        float t = tall(speaker);
        ParticleShapes.clearModels(sl, speaker, HAND_TAG);
        ModelFx hand = HAND.tag(HAND_TAG).lifetime(ticks).fade(4, 12);
        for (int i = 1; i <= Math.min(20, ticks / 20); i++) hand = hand.key(8 + i * 20, ModelFx.pose().scale(i % 2 == 0 ? 1f : 1.045f), ModelFx.Ease.IN_OUT);
        ParticleShapes.modelOnTurning(sl, hand.unseenByWearer().scale(0.9f * t).during(0, 0, ModelFx.pose().forward(0.9f * t).up(-0.6f).pitch(28)).during(0, 8, ModelFx.pose().up(0.28f * t).pitch(0), ModelFx.Ease.OUT_BACK),
                speaker, Vec3.ZERO, 0, 0, 0);
        if (speaker instanceof Player) {                                                      // for them it is their own hand, low at the side
            ParticleShapes.modelOnTurning(sl, hand.firstPersonOnly().color(0x90FFFFFF).scale(0.34f).during(0, 0, ModelFx.pose().forward(1.15f).right(-0.72f).up(-0.7f)).during(0, 8, ModelFx.pose().up(-0.42f), ModelFx.Ease.OUT_BACK),
                    speaker, new Vec3(0, speaker.getEyeHeight(), 0), 0, 0, 0);
        }
        voiceRings(sl, speaker, VOICE, false);
        ripple(sl, speaker.position(), 6, LILAC, 18);
        play(sl, speaker.position(), "hand_raised", 1f, 1f);
    }

    /** The act snaps like a string: a hard ring and a dash of ink through it. */
    static void cutOff(ServerLevel sl, LivingEntity speaker, LivingEntity target) {
        Vec3 a = mouth(speaker), b = chest(target), way = b.subtract(a), side = way.cross(new Vec3(0, 1, 0)).normalize();
        ParticleShapes.slashBetween(sl, THREAD.color(tint(240, VOICE)).width(0.06f).lifetime(5).sweep(1), a, b);
        Vec3 cut = a.lerp(b, 0.62);
        for (int i = -1; i <= 1; i += 2) {                                                    // both ends whip back
            Vec3 end = i < 0 ? a : b;
            ParticleShapes.slashBetween(sl, THREAD.color(tint(220, LILAC)).delay(3).lifetime(8), cut.add(way.scale(0.02 * i)), cut.lerp(end, 0.4).add(side.scale(0.5 * i)).add(0, 0.6, 0));
        }
        Vec3 across = (side.lengthSqr() < 0.5 ? new Vec3(1, 0, 0) : side).scale(0.95 * wide(target));
        ParticleShapes.slashBetween(sl, LINE_INK.color(0xF8141029).width(0.46f).delay(2).lifetime(14).sweep(2), b.subtract(across).add(0, 0.2, 0), b.add(across).add(0, -0.1, 0));
        showOn(sl, target, RING_THIN.color(VOICE).scale(2f * signSize(target)).delay(2).lifetime(9).fade(0, 6).key(0, ModelFx.pose().scale(0.25f)).key(9, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), new Vec3(0, target.getBbHeight() * 0.62, 0));
        ParticleShapes.burst(sl, INK_DROP.color(0xFF2A2060).endColor(0x80141029), b, 6, 0.06, 0.2);
        play(sl, b, "cut_off", 1f, 1f);
    }

    /** Eyes of light open all round and turn to them. */
    static void eyesOnMe(ServerLevel sl, LivingEntity lookedAt, double radius) {
        int count = 9;
        double out = Math.min(radius * 0.4, 7);
        float start = sl.getRandom().nextFloat() * 40;
        for (int i = 0; i < count; i++) {
            float turn = start + i * 360f / count;
            Vec3 way = Vec3.directionFromRotation(0, turn);
            double far = out * (0.8 + 0.2 * (i % 3)), high = 1.9 + 0.75 * (i % 3) + 0.3 * Math.sin(i * 2);
            float size = 0.85f + 0.3f * (i % 2);
            Vec3 at = lookedAt.position().add(way.scale(far)).add(0, high, 0);
            ParticleShapes.model(sl, EYE.scale(size).delay(i).lifetime(46 + i % 4 * 3).fade(3, 7).key(0, ModelFx.pose().frame(0).yaw(i % 2 == 0 ? 70 : -70)).key(6, ModelFx.pose().frame(0)).key(12, ModelFx.pose().frame(3), ModelFx.Ease.OUT)
                    .key(18, ModelFx.pose().yaw(0), ModelFx.Ease.OUT_BACK).key(29, ModelFx.pose()).key(31, ModelFx.pose().frame(0.4f)).key(34, ModelFx.pose().frame(3)).key(42, ModelFx.pose())
                    .key(48, ModelFx.pose().frame(0), ModelFx.Ease.IN), at, turn + 180, (float) Math.toDegrees(Math.atan2(high - lookedAt.getEyeHeight(), far)), 0);
        }
        ripple(sl, lookedAt.position(), radius, VOICE, 20);
        ParticleShapes.modelOnTurning(sl, RING_SCRIPT_FLAT.color(tint(230, VOICE)).scale(2.6f * wide(lookedAt)).lifetime(50).fade(5, 14).spin(3f), lookedAt, new Vec3(0, 0.05, 0), 0, 0, 0);
        play(sl, lookedAt.position(), "eyes_open", 1.1f, 1f);
    }

    /** "away", "drop", "lie_down", "with_me", "tell_me". */
    static void persuade(ServerLevel sl, LivingEntity speaker, LivingEntity target, String choice, boolean obeyed) {
        String name = switch (choice) {
            case "away", "drop", "lie_down", "with_me" -> choice;
            default -> "tell_me";
        };
        ModelFx sign = sign(name).scale(0.78f * signSize(target)).lifetime(obeyed ? 36 : 28).delay(6).fade(1, 5).key(0, ModelFx.pose().scale(0.2f).up(0.5f).forward(0.3f)).key(6, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK).key(16, ModelFx.pose());
        if (obeyed) {                                                                         // it sinks into the head
            showOn(sl, target, sign.color(VOICE).aura(0x60FFE9A0, 0.05f, 2).key(32, ModelFx.pose().up(-0.55f).forward(0).scale(0.15f), ModelFx.Ease.IN), over(target, 0.3));
            Later.run(sl, 36, () -> {
                if (target.level() != sl) return;
                ParticleShapes.burst(sl, GLYPHS.color(VOICE), brow(target), 7, 0.03, 0.1);
                flatRing(sl, RING_SCRIPT_FLAT.color(tint(220, VOICE)), target.position(), 1.4 * wide(target), 18, 0);
            });
        } else {                                                                              // it is shaken off and falls red
            showOn(sl, target, sign.color(0xFFE05A50).key(19, ModelFx.pose().right(0.14f)).key(22, ModelFx.pose().right(-0.14f)).key(28, ModelFx.pose().right(0.3f).up(-0.6f).roll(70), ModelFx.Ease.IN), over(target, 0.3));
            Later.run(sl, 24, () -> ParticleShapes.burst(sl, INK_DROP, brow(target).add(0, 0.5, 0), 6, 0.05, 0.15));
        }
        play(sl, target.position(), "persuade", 0.9f, obeyed ? 1f : 0.75f);
    }

    /** Violet smoke creeps in; here and there a question mark comes up out of the ground while it lasts. */
    static void sowDoubt(ServerLevel sl, LivingEntity speaker, double radius, int ticks) {
        ripple(sl, speaker.position(), radius, PATHWAY, 24);
        voiceRings(sl, speaker, PATHWAY, false);
        Later.repeat(sl, 20, ticks, t -> {
            if (!speaker.isAlive() || speaker.level() != sl) return false;
            if (t % 40 == 0) scriptRing(sl, speaker.position(), radius * (0.35 + 0.3 * (t / 40 % 3)), 0.6f, tint(190, 0x7A63C8), 44, 0);
            for (int i = 0; i < 3; i++) {
                Vec3 at = somewhere(sl, speaker, 2.5, Math.min(radius, 12));
                float size = 0.7f + sl.getRandom().nextFloat() * 0.6f;
                facing(sl, SMOKE_QUESTION.color(0xD0FFFFFF).scale(size).delay(i * 7).lifetime(34).fade(8, 14).key(0, ModelFx.pose().up(0.2f).scale(0.5f).roll(-12)).key(34, ModelFx.pose().up(1.7f).scale(1.1f).roll(12), ModelFx.Ease.OUT), at);
            }
            return true;
        });
        play(sl, speaker.position(), "doubt", 1f, 1f);
    }

    /** A question mark of smoke; its weapon hand sinks. */
    static void hesitates(ServerLevel sl, LivingEntity target) {
        showOn(sl, target, SMOKE_QUESTION.scale(0.75f * signSize(target)).lifetime(26).fade(3, 12).key(0, ModelFx.pose().scale(0.3f).up(-0.2f)).key(8, ModelFx.pose().scale(1f).up(0), ModelFx.Ease.OUT_BACK).key(26, ModelFx.pose().up(0.35f).scale(1.15f)), over(target, 0.5));
        ParticleShapes.spawn(sl, GLYPHS.color(PATHWAY), chest(target).add(Spells.flatLook(target).scale(0.5 * wide(target))), new Vec3(0, -0.04, 0));
    }

    // =========================
    // Key 4: songs (EverlastingFxSongs)
    // =========================

    /** The emblem of the gate turns slowly above the singer until songEnds. */
    static void songStarts(ServerLevel sl, LivingEntity singer, Heaven heaven) {
        EverlastingFxSongs.starts(sl, singer, heaven);
    }

    /** Bar 0 to 3 from one mouth: plays "song_ID_1".."_4" (softer as the second voice) and the look of that melody over its circle. Each melody looks like its gate: bells and falling lead (Dirge), petals (Serenade), banners and columns (Anthem), quicksilver notes darting (Capriccio), drums and red rain (War Song), a moon and closing eyelids (Lullaby), a sun climbing higher each bar (Aria), and for The Unsung nothing but silence bending the air. */
    static void songBar(ServerLevel sl, LivingEntity mouth, Heaven heaven, int bar, int swell, double radius, boolean second) {
        EverlastingFxSongs.bar(sl, mouth, heaven, bar, swell, radius, second);
    }

    /** The fifth bar: plays "song_ID_5"; the great moment of that melody. */
    static void songClimax(ServerLevel sl, LivingEntity mouth, Heaven heaven, int swell, double radius, boolean second) {
        EverlastingFxSongs.climax(sl, mouth, heaven, swell, radius, second);
    }

    static void songEnds(ServerLevel sl, LivingEntity singer, Heaven heaven, boolean broken) {
        EverlastingFxSongs.ends(sl, singer, heaven, broken);
    }

    /** On an enemy it reaches. */
    static void songStrikes(ServerLevel sl, LivingEntity target, Heaven heaven, boolean climax) {
        EverlastingFxSongs.strikes(sl, target, heaven, climax);
    }

    /** On a friend it helps. */
    static void songHelps(ServerLevel sl, LivingEntity friend, Heaven heaven, boolean climax) {
        EverlastingFxSongs.helps(sl, friend, heaven, climax);
    }
}
