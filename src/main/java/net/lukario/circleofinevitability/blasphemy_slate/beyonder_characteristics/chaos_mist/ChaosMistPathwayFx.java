package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.lukario.circleofinevitability.status.Crimes;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Set;

/**
 * Every look and sound of the Chaos Mist Pathway (ChaosMistPathway.java). The abilities only call these. Its colours are the gray
 * between white and black; gold is only ever money, red only ever a verdict. The models are drawn by
 * tools/model_gen/truth (docs/pathways/chaos_mist/CHAOS_MIST.md says how to change one).
 */
public final class ChaosMistPathwayFx {

    // =========================
    // Colors (0xAARRGGBB)
    // =========================
    public static final int GRAY = 0xFFA6A6A6, PALE = 0xFFE4E4E8, DARK = 0xFF26262C;
    public static final int GOLD = 0xFFE0B04A, VERDICT = 0xFFC03030, GHOST = 0xFF9FC8D8;

    /** Wheel icons: textures/gui/ability_menus/truth. Small list icons: textures/gui/truth. */
    static final String WHEEL = "ability_menus/truth/", SMALL = "truth/";

    // =========================
    // Particles
    // =========================
    static final ParticleFx MIST = ParticleFx.of("fx/fog_bank")
            .color(0xC8BCBCC2).endColor(0x00808086).size(0.42f).endSize(1.05f).sizeRandom(0.3f)
            .lifetime(28, 12).gravity(-0.01f).friction(0.9f).spin(2f).randomRotation();
    static final ParticleFx SHADE = ParticleFx.of("fx/dark_mist_0")
            .color(0xD0141418).endColor(0x00080810).size(0.32f).endSize(0.75f).sizeRandom(0.3f)
            .lifetime(24, 10).gravity(-0.01f).friction(0.9f).spin(2f).randomRotation();
    static final ParticleFx COIN = ParticleFx.of("fx/coin")
            .color(0xFFFFFFFF).endColor(0xFFE0B04A).size(0.11f).endSize(0.09f).sizeRandom(0.2f)
            .lifetime(26, 8).gravity(0.05f).friction(0.97f).spin(14f).randomRotation().collide();
    static final ParticleFx GLINT = ParticleFx.of("fx/sparkle")
            .color(0xFFF2F2F6).endColor(0x00A6A6A6).size(0.13f).endSize(0.05f).sizeRandom(0.3f)
            .lifetime(30, 6).gravity(-0.01f).friction(0.9f).glow();
    static final ParticleFx INK = ParticleFx.of("fx/text_line")
            .color(0xE0303036).endColor(0x00101014).size(0.18f).endSize(0.12f).sizeRandom(0.3f)
            .lifetime(26, 8).gravity(-0.01f).friction(0.92f).randomRotation();
    static final ParticleFx PAPER = ParticleFx.of("fx/paper")
            .color(0xFFEFE8D4).endColor(0x00C8BFA0).size(0.14f).endSize(0.12f).sizeRandom(0.3f)
            .lifetime(34, 12).gravity(0.02f).friction(0.94f).spin(6f).randomRotation();
    static final ParticleFx GAVEL = ParticleFx.of("fx/gavel")
            .color(0xFFC89858).endColor(0x00805030).size(0.26f).endSize(0.2f)
            .lifetime(24, 6).gravity(0f).friction(0.9f);
    static final ParticleFx SHACKLE = ParticleFx.of("fx/shackle")
            .color(0xFFB8B8C0).endColor(0x00606068).size(0.18f).endSize(0.14f).sizeRandom(0.2f)
            .lifetime(26, 8).gravity(0.03f).friction(0.95f).spin(8f).randomRotation();
    static final ParticleFx WISP = ParticleFx.of("fx/wisp")
            .color(0xD09FC8D8).endColor(0x00406070).size(0.14f).endSize(0.05f).sizeRandom(0.3f)
            .lifetime(30, 10).gravity(-0.03f).friction(0.92f).glow();
    static final ParticleFx SPARK = ParticleFx.of("fx/spark")
            .color(0xFFFFFFFF).endColor(0x00C03030).size(0.08f).endSize(0.03f).sizeRandom(0.3f)
            .lifetime(16, 6).gravity(0.02f).friction(0.92f).glow();

    // =========================
    // Lines
    // =========================
    private static final SlashFx BOLT = SlashFx.line("slash/streaks")
            .color(0xE0E4E4F0).core(0xFFFFFFFF).width(0.3f).taper(SlashFx.Taper.UNIFORM).lifetime(7).sweep(1);
    private static final SlashFx DAWN = SlashFx.line("slash/smooth")
            .color(0xB0FFD070).core(0xC0FFF4D0).translucent().taper(SlashFx.Taper.UNIFORM).lifetime(16).sweep(3);

    // =========================
    // Models (tools/model_gen/truth/models.py says where each one's pivot is)
    // =========================
    static final ModelFx SCALES = ModelFx.of("truth/scales").pivot(8, 0, 8).frames(3).smooth();
    static final ModelFx COIN_MODEL = ModelFx.of("truth/coin").pivot(8, 8, 8);
    static final ModelFx PARCEL = ModelFx.of("truth/parcel").pivot(8, 0, 8);
    static final ModelFx COURIER = ModelFx.of("truth/courier").pivot(8, 0, 8).frames(2);
    static final ModelFx CONTRACT = ModelFx.of("truth/contract").pivot(8, 8, 8).frames(3).smooth();
    static final ModelFx STRANGER = ModelFx.of("truth/stranger").pivot(8, -16, 8).frames(2).smooth();
    static final ModelFx TABLE = ModelFx.of("truth/night_table").pivot(8, 0, 8);
    static final ModelFx GAVEL_MODEL = ModelFx.of("truth/gavel").pivot(8, 8, 24);
    static final ModelFx PILLORY = ModelFx.of("truth/pillory").pivot(8, -16, 8).frames(3).smooth();
    static final ModelFx GRAVE = ModelFx.of("truth/grave").pivot(8, 0, 8).frames(2).smooth();
    static final ModelFx MIRROR = ModelFx.of("truth/charge_mirror").pivot(8, 8, 8).seeThrough().glow();
    static final ModelFx VICTIM = ModelFx.of("truth/victim").pivot(8, 0, 8).frames(2).smooth().seeThrough().glow();
    static final ModelFx SHADOW_FIGURE = ModelFx.of("truth/shadow_figure").pivot(8, 0, 8).frames(2).smooth();
    static final ModelFx EXIT = ModelFx.of("truth/exit").pivot(8, -16, 8).frames(2).smooth();
    static final ModelFx FIGURINE = ModelFx.of("truth/figurine").pivot(8, 0, 8);
    static final ModelFx GUILTY = ModelFx.of("truth/guilty").pivot(8, 8, 8).glow().unshaded().seeThrough();
    static final ModelFx GUILTY_GROUND = ModelFx.of("truth/guilty_ground").pivot(8, 0, 8).glow().unshaded().seeThrough();
    static final ModelFx SHADOW_POOL = ModelFx.of("truth/shadow_pool").pivot(8, 0, 8).frames(3).smooth().seeThrough().unshaded();
    static final ModelFx WALL_SHADOW = ModelFx.of("truth/wall_shadow").pivot(8, 0, 8).seeThrough().unshaded();

    private static ModelFx mark(Crimes.Crime crime) {
        return ModelFx.of("truth/mark_" + crime.id()).pivot(8, 8, 8).glow().unshaded().seeThrough();
    }

    private ChaosMistPathwayFx() {}

    // =========================
    // Shared pieces
    // =========================

    static Vec3 chest(Entity entity) {
        return entity.position().add(0, entity.getBbHeight() * 0.6, 0);
    }

    static Vec3 above(Entity entity, double more) {
        return new Vec3(0, entity.getBbHeight() + more, 0);
    }

    /** Over the head, and over the name too where one is written there. */
    static Vec3 overhead(Entity entity, double more) {
        return above(entity, more + (entity.hasCustomName() || entity instanceof Player ? 0.35 : 0));
    }

    static void play(ServerLevel sl, Vec3 at, SoundEvent sound, float volume, float pitch) {
        Spells.sound(sl, at, sound, volume, pitch);
    }

    static void play(ServerLevel sl, Vec3 at, Holder<SoundEvent> sound, float volume, float pitch) {
        Spells.sound(sl, at, sound.value(), volume, pitch);
    }

    /** One of the Pathway's own sounds (ModSounds.TRUTH). */
    static void play(ServerLevel sl, Vec3 at, String sound, float volume, float pitch) {
        Spells.sound(sl, at, net.lukario.circleofinevitability.sounds.ModSounds.TRUTH.get(sound).get(), volume, pitch);
    }

    static void mist(ServerLevel sl, Vec3 at, int count, double speed) {
        ParticleShapes.burst(sl, MIST, at, count, 0.01, speed);
    }

    static void shade(ServerLevel sl, Vec3 at, int count, double speed) {
        ParticleShapes.burst(sl, SHADE, at, count, 0.01, speed);
    }

    /** A word spoken across the gap between two bodies. */
    static void words(ServerLevel sl, LivingEntity speaker, LivingEntity listener) {
        ParticleShapes.line(sl, INK, speaker.getEyePosition(), chest(listener), 1.6);
    }

    // =========================
    // Key 1: Brokering
    // =========================

    /** The scales over the creature, tipping to the side it stands on. Only the broker sees them. */
    static void sizeUp(ServerPlayer viewer, LivingEntity target, int shade) {
        float from = 1f, to = shade / 50f;                  // frame 0 black side down, 2 white side down
        ParticleShapes.modelOnFor(viewer, SCALES.scale(0.55f).lifetime(80).fade(6, 10)
                .key(0, ModelFx.pose().frame(from)).key(16, ModelFx.pose().frame(to), ModelFx.Ease.OUT_BACK),
                target, overhead(target, 0.25), viewer.getYRot() + 180, 0, 0);
        SpellFx.soundFor(viewer, target.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 0.8f);
        SpellFx.soundFor(viewer, target.position(), SoundEvents.CHAIN_PLACE, 0.3f, 1.6f);
    }

    static void picked(ServerPlayer viewer, LivingEntity target) {
        SpellFx.markFor(viewer, target, GRAY, 200);
        SpellFx.soundFor(viewer, target.position(), SoundEvents.UI_BUTTON_CLICK.value(), 0.4f, 1.4f);
    }

    static void introduced(ServerLevel sl, LivingEntity a, LivingEntity b, boolean peace) {
        ParticleShapes.line(sl, peace ? MIST : SPARK, chest(a), chest(b), 2.5);
        for (LivingEntity one : new LivingEntity[]{a, b}) {
            ParticleShapes.modelOn(sl, SCALES.scale(0.45f).lifetime(30).fade(4, 10).key(0, ModelFx.pose().frame(peace ? 1f : 0f)),
                    one, overhead(one, 0.3), one.getYRot(), 0, 0);
        }
        play(sl, a.position(), peace ? SoundEvents.VILLAGER_YES : SoundEvents.VILLAGER_NO, 0.7f, 0.7f);
    }

    static void silverWord(ServerLevel sl, LivingEntity speaker, LivingEntity target) {
        words(sl, speaker, target);
        ParticleShapes.ring(sl, GLINT, target.position().add(0, target.getBbHeight() + 0.2, 0), 0.4, 6, 0.01);
        play(sl, speaker.position(), SoundEvents.VILLAGER_TRADE, 0.8f, 0.6f);
        play(sl, target.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f, 1.3f);
    }

    static void ordered(ServerLevel sl, LivingEntity buyer) {
        ParticleShapes.model(sl, COIN_MODEL.scale(0.16f).lifetime(20).fade(0, 4).spin(24f)
                .during(0, 9, ModelFx.pose().up(0.6f), ModelFx.Ease.OUT).during(9, 18, ModelFx.pose().up(0), ModelFx.Ease.IN),
                chest(buyer).add(Spells.flatLook(buyer).scale(0.9)), buyer.getYRot(), 0, 0);
        play(sl, buyer.position(), SoundEvents.VILLAGER_TRADE, 0.8f, 1f);
        play(sl, buyer.position(), SoundEvents.CHAIN_BREAK, 0.4f, 1.8f);
    }

    /** The courier steps out of the mist, sets the parcel down and is gone. Returns the ticks until the parcel opens. */
    static int courier(ServerLevel sl, Vec3 feet, float yaw) {
        Vec3 behind = Vec3.directionFromRotation(0, yaw).scale(-2.5);
        mist(sl, feet.add(behind).add(0, 1, 0), 14, 0.1);
        ParticleShapes.model(sl, COURIER.lifetime(56).fade(6, 12)
                .during(0, 24, ModelFx.pose().forward(1.7f), ModelFx.Ease.IN_OUT)
                .key(24, ModelFx.pose().forward(1.7f).frame(0)).key(26, ModelFx.pose().forward(1.7f).frame(1))
                .during(34, 54, ModelFx.pose().forward(-0.5f).frame(1), ModelFx.Ease.IN), feet.add(behind), yaw, 0, 0);
        Later.run(sl, 26, () -> {
            ParticleShapes.model(sl, PARCEL.lifetime(30).fade(2, 6), feet, yaw, 0, 0);
            play(sl, feet, SoundEvents.WOOL_PLACE, 0.9f, 0.7f);
        });
        play(sl, feet, SoundEvents.ALLAY_AMBIENT_WITH_ITEM, 0.5f, 0.5f);
        return 50;
    }

    static void delivered(ServerLevel sl, Vec3 feet) {
        ParticleShapes.burst(sl, PAPER, feet.add(0, 0.4, 0), 12, 0.05, 0.18);
        play(sl, feet, SoundEvents.BUNDLE_DROP_CONTENTS, 1f, 0.9f);
    }

    static void favour(ServerLevel sl, LivingEntity debtor) {
        mist(sl, chest(debtor), 16, 0.12);
        ParticleShapes.burst(sl, COIN, chest(debtor), 6, 0.05, 0.2);
        play(sl, debtor.position(), SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.8f, 0.8f);
    }

    // =========================
    // Key 2: Shadows
    // =========================

    static final String POOL_TAG = "truth_shadow_form", WALL_TAG = "truth_wall_shadow", FIGURE_TAG = "truth_fake_shadow";

    static void shadowForm(ServerLevel sl, LivingEntity who, boolean in) {
        shade(sl, who.position().add(0, 0.6, 0), 20, 0.12);
        play(sl, who.position(), in ? SoundEvents.SCULK_BLOCK_SPREAD : SoundEvents.SCULK_CLICKING, 1f, 0.6f);
        if (!in) ParticleShapes.clearModels(sl, who, POOL_TAG);
    }

    /** The pool the body has become, for the next half second: on the ground, or on the wall it is walking into. */
    static void pool(ServerLevel sl, LivingEntity who, @Nullable Vec3 wall, int beat) {
        ParticleShapes.clearModels(sl, who, POOL_TAG);
        ModelFx pool = SHADOW_POOL.scale(1.1f).lifetime(16).fade(3, 5).tag(POOL_TAG).shownWhileHidden().seenByWearer()
                .key(0, ModelFx.pose().frame(beat % 3)).key(14, ModelFx.pose().frame((beat + 1) % 3));
        if (wall == null) ParticleShapes.modelOn(sl, pool, who, new Vec3(0, 0.03, 0), who.getYRot(), 0, 0);
        else ParticleShapes.modelOn(sl, pool, who, wall.scale(who.getBbWidth() / 2 - 0.03).add(0, 0.6, 0), Spells.yawOf(wall), -90, 0);
        ParticleShapes.burst(sl, SHADE, who.position().add(0, 0.15, 0), 2, 0.01, 0.04);
    }

    static void fakeShadow(ServerLevel sl, Entity body, int ticks) {
        ModelFx figure = SHADOW_FIGURE.lifetime(ticks).fade(4, 8).tag(FIGURE_TAG).shownWhileHidden();
        for (int step = 0; step * 10 <= ticks; step++) figure = figure.key(step * 10, ModelFx.pose().frame(step % 2));     // it walks all the way
        ParticleShapes.modelOnTurning(sl, figure, body, Vec3.ZERO, 0, 0, 0);
        shade(sl, body.position().add(0, 0.9, 0), 14, 0.08);
        play(sl, body.position(), SoundEvents.ILLUSIONER_CAST_SPELL, 0.7f, 0.6f);
    }

    static void shadowEnds(ServerLevel sl, Vec3 feet) {
        shade(sl, feet.add(0, 0.9, 0), 18, 0.12);
        play(sl, feet, SoundEvents.FIRE_EXTINGUISH, 0.3f, 0.5f);
    }

    static void swapped(ServerLevel sl, Vec3 a, Vec3 b) {
        shade(sl, a.add(0, 0.9, 0), 16, 0.12);
        shade(sl, b.add(0, 0.9, 0), 16, 0.12);
        play(sl, a, SoundEvents.ENDERMAN_TELEPORT, 0.6f, 0.5f);
        play(sl, b, SoundEvents.ENDERMAN_TELEPORT, 0.6f, 0.6f);
    }

    static void concealed(ServerLevel sl, LivingEntity who, boolean in) {
        shade(sl, chest(who), in ? 14 : 8, 0.05);
        play(sl, who.position(), in ? SoundEvents.SCULK_BLOCK_CHARGE : SoundEvents.SCULK_CLICKING, 0.6f, 0.7f);
        if (!in) ParticleShapes.clearModels(sl, who, WALL_TAG);
    }

    /** Only the hidden one sees where they are. */
    static void concealedBeat(ServerPlayer who) {
        ParticleShapes.modelOnFor(who, WALL_SHADOW.scale(0.9f).lifetime(12).fade(3, 5).tag(WALL_TAG).shownWhileHidden().seenByWearer(),
                who, new Vec3(0, 0.02, 0), who.getYRot(), 0, 0);
    }

    static void contractOffered(ServerLevel sl, LivingEntity maker, LivingEntity signer) {
        Vec3 middle = chest(maker).add(chest(signer)).scale(0.5);
        ParticleShapes.model(sl, CONTRACT.scale(0.8f).lifetime(40).fade(4, 8)
                .key(0, ModelFx.pose().frame(0)).key(14, ModelFx.pose().frame(2), ModelFx.Ease.OUT).key(40, ModelFx.pose().frame(2)),
                middle, maker.getYRot() + 180, 0, 0);                   // the writing is on its front
        play(sl, middle, SoundEvents.BOOK_PAGE_TURN, 1f, 0.7f);
    }

    static void signed(ServerLevel sl, LivingEntity maker, LivingEntity signer) {
        ParticleShapes.line(sl, INK, chest(maker), chest(signer), 3);
        for (LivingEntity one : new LivingEntity[]{maker, signer}) ParticleShapes.ring(sl, SHACKLE, chest(one), 0.6, 6, -0.02);
        play(sl, signer.position(), "stamp", 1f, 1f);
        play(sl, signer.position(), SoundEvents.CHAIN_PLACE, 0.8f, 0.6f);
    }

    static void broken(ServerLevel sl, LivingEntity breaker) {
        ParticleShapes.burst(sl, PAPER, chest(breaker), 18, 0.08, 0.3);
        shade(sl, chest(breaker), 24, 0.18);
        play(sl, breaker.position(), SoundEvents.CHAIN_BREAK, 1f, 0.5f);
        play(sl, breaker.position(), SoundEvents.WITHER_HURT, 0.5f, 0.7f);
    }

    static final String STRANGER_TAG = "truth_stranger";

    static void stranger(ServerLevel sl, Vec3 feet, float yaw, int ticks) {
        Vec3 table = feet.add(Vec3.directionFromRotation(0, yaw).scale(1.1));
        ParticleShapes.model(sl, STRANGER.lifetime(ticks).fade(20, 14).tag(STRANGER_TAG)
                .key(0, ModelFx.pose().up(-1.6f).frame(0)).key(24, ModelFx.pose().up(0).frame(0), ModelFx.Ease.OUT)
                .key(60, ModelFx.pose().frame(1), ModelFx.Ease.IN_OUT).key(110, ModelFx.pose().frame(0), ModelFx.Ease.IN_OUT), feet, yaw, 0, 0);
        ParticleShapes.model(sl, TABLE.lifetime(ticks).fade(14, 10).tag(STRANGER_TAG), table, yaw, 0, 0);
        shade(sl, feet.add(0, 0.5, 0), 30, 0.12);
        play(sl, feet, "whispers", 1f, 0.8f);
        play(sl, feet, SoundEvents.SCULK_BLOCK_SPREAD, 0.9f, 0.5f);
    }

    static void strangerLeaves(ServerLevel sl, Vec3 feet, boolean offended) {
        ParticleShapes.clearModels(sl, feet, STRANGER_TAG);
        shade(sl, feet.add(0, 1, 0), offended ? 50 : 24, offended ? 0.3 : 0.12);
        play(sl, feet, offended ? SoundEvents.WARDEN_ANGRY : SoundEvents.SCULK_CLICKING, offended ? 0.9f : 0.7f, 0.6f);
    }

    static void traded(ServerLevel sl, LivingEntity buyer, Vec3 stranger) {
        ParticleShapes.line(sl, SHADE, stranger.add(0, 1.1, 0), chest(buyer), 3);
        play(sl, buyer.position(), "coins", 1f, 0.8f);
    }

    // =========================
    // Key 3: Prosecution
    // =========================

    /** One second of marks over a creature's head, for one pair of eyes. */
    static void crimes(ServerPlayer viewer, LivingEntity guilty, Set<Crimes.Crime> crimes) {
        int i = 0;
        Vec3 right = Spells.rightOf(viewer);
        for (Crimes.Crime crime : crimes) {
            double side = (i++ - (crimes.size() - 1) / 2.0) * 0.55;
            ParticleShapes.modelOnFor(viewer, mark(crime).scale(0.5f).lifetime(23).fade(2, 3), guilty,
                    overhead(guilty, 0.55).add(right.scale(side)), viewer.getYRot() + 180, 0, 0);
        }
    }

    static void discern(ServerLevel sl, LivingEntity caster, double radius) {
        SpellFx.shockRing(sl, caster.position(), radius, PALE, 16, 0);
        ParticleShapes.ring(sl, GLINT, caster.getEyePosition().add(0, 0.5, 0), 0.6, 8, 0.03);
        play(sl, caster.position(), SoundEvents.BELL_RESONATE, 0.7f, 1.4f);
    }

    /** Ticks until the gavel of guilty(...) lands. */
    static final int GAVEL_FALLS = 9;

    /** The gavel falls over it and the verdict is stamped on the ground. */
    static void guilty(ServerLevel sl, LivingEntity accuser, LivingEntity target, Crimes.Crime crime) {
        float scale = Math.max(1f, target.getBbWidth() * 1.4f);
        ParticleShapes.modelOn(sl, mark(crime).scale(0.9f * scale).lifetime(34).fade(3, 10)
                .during(0, 6, ModelFx.pose().scale(1.15f), ModelFx.Ease.OUT_BACK), target, overhead(target, 1.0), accuser.getYRot() + 180, 0, 0);
        ParticleShapes.modelOn(sl, GAVEL_MODEL.scale(1.2f * scale).lifetime(26).fade(2, 8)
                .key(0, ModelFx.pose().pitch(-80)).key(5, ModelFx.pose().pitch(-95)).key(9, ModelFx.pose().pitch(0), ModelFx.Ease.IN), target, above(target, scale).add(Spells.flatLook(accuser).scale(-1.7 * 1.2 * scale)), accuser.getYRot(), 0, 0);
        Later.run(sl, GAVEL_FALLS, () -> {
            ParticleShapes.model(sl, GUILTY_GROUND.scale(1.6f * scale).lifetime(40).fade(1, 16),
                    target.position().add(0, 0.05, 0), accuser.getYRot(), 0, 0);
            ParticleShapes.burst(sl, SPARK, target.position().add(0, 0.2, 0), 16, 0.08, 0.3);
            SpellFx.shockRing(sl, target.position(), 2.2 * scale, VERDICT, 8, 0);
            play(sl, target.position(), "gavel", 1.2f, 1f);
        });
        play(sl, accuser.position(), SoundEvents.BELL_BLOCK, 0.9f, 0.6f);
    }

    static void falseWitness(ServerLevel sl, LivingEntity accuser) {
        ParticleShapes.modelOn(sl, mark(Crimes.Crime.FRAUD).scale(0.8f).lifetime(30).fade(3, 8), accuser, overhead(accuser, 0.6), accuser.getYRot(), 0, 0);
        ParticleShapes.burst(sl, SPARK, chest(accuser), 14, 0.05, 0.25);
        play(sl, accuser.position(), SoundEvents.ANVIL_LAND, 0.6f, 0.4f);
        play(sl, accuser.position(), SoundEvents.VILLAGER_NO, 1f, 0.6f);
    }

    static void caught(ServerLevel sl, LivingEntity target, int ticks) {
        float scale = Math.max(0.9f, target.getBbHeight() / 1.9f);
        ParticleShapes.modelOn(sl, PILLORY.scale(scale).lifetime(ticks).fade(2, 6)
                .key(0, ModelFx.pose().frame(0)).key(4, ModelFx.pose().frame(2), ModelFx.Ease.IN).key(ticks, ModelFx.pose().frame(2)),
                target, Vec3.ZERO, target.getYRot(), 0, 0);
        ParticleShapes.modelOn(sl, GUILTY.scale(0.7f).lifetime(24).fade(2, 8), target, overhead(target, 0.7), target.getYRot(), 0, 0);
        ParticleShapes.ring(sl, SHACKLE, chest(target), 0.9, 8, -0.05);
        play(sl, target.position(), SoundEvents.IRON_DOOR_CLOSE, 1f, 0.6f);
        play(sl, target.position(), SoundEvents.CHAIN_PLACE, 1f, 0.7f);
    }

    static final String MIRROR_TAG = "truth_charge_mirror";

    static void turnTheCharge(ServerLevel sl, LivingEntity who, int ticks) {
        ParticleShapes.clearModels(sl, who, MIRROR_TAG);
        for (float yaw : new float[]{60, 180, 300}) {                      // none before the eyes: they turn with the body
            ParticleShapes.modelOnTurning(sl, MIRROR.lifetime(ticks).fade(4, 8).tag(MIRROR_TAG).key(0, ModelFx.pose().forward(1.3f)),
                    who, new Vec3(0, 1.0, 0), yaw, 0, 0);
        }
        play(sl, who.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1f, 0.7f);
        play(sl, who.position(), SoundEvents.GLASS_PLACE, 0.8f, 0.6f);
    }

    static void turned(ServerLevel sl, LivingEntity who, LivingEntity attacker) {
        ParticleShapes.line(sl, SPARK, chest(who), chest(attacker), 3);
        play(sl, who.position(), SoundEvents.GLASS_BREAK, 0.8f, 1.2f);
    }

    static final String VICTIM_TAG = "truth_victims";

    /** The dead stand round the one who killed them. */
    static void victims(ServerLevel sl, LivingEntity target, int count, int ticks) {
        ParticleShapes.clearModels(sl, target, VICTIM_TAG);
        double radius = 1.6 + target.getBbWidth() * 0.6;
        for (int i = 0; i < count; i++) {
            float yaw = 360f * i / count;
            Vec3 out = Vec3.directionFromRotation(0, yaw).scale(radius);
            int beat = 20 + i * 3;
            ModelFx ghost = VICTIM.scale(0.9f).lifetime(ticks).fade(12, 14).tag(VICTIM_TAG)
                    .key(0, ModelFx.pose().up(-1.4f).frame(0)).key(beat, ModelFx.pose().up(0).frame(0), ModelFx.Ease.OUT)
                    .key(beat + 10, ModelFx.pose().forward(0.5f).frame(1), ModelFx.Ease.IN)
                    .key(beat + 24, ModelFx.pose().forward(0).frame(0), ModelFx.Ease.OUT);
            ParticleShapes.modelOn(sl, ghost, target, out, yaw + 180, 0, 0);
        }
        play(sl, target.position(), SoundEvents.SOUL_ESCAPE, 1f, 0.6f);
        play(sl, target.position(), SoundEvents.VEX_AMBIENT, 1f, 0.5f);
    }

    static void victimStrikes(ServerLevel sl, LivingEntity target, int index, int count) {
        double angle = Math.PI * 2 * index / Math.max(1, count);
        Vec3 from = chest(target).add(-Math.sin(angle) * 1.6, 0.3, Math.cos(angle) * 1.6);
        ParticleShapes.line(sl, WISP, from, chest(target), 2.5);
        play(sl, target.position(), SoundEvents.VEX_CHARGE, 0.5f, 0.7f);
    }

    // =========================
    // The punishments
    // =========================

    static void bolt(ServerLevel sl, LivingEntity target) {
        Vec3 last = target.position().add(0, 14, 0);
        for (int i = 6; i >= 0; i--) {                             // jagged, from the sky into the body
            Vec3 next = i == 0 ? chest(target) : target.position().add(sl.getRandom().nextGaussian() * 0.45, i * 2, sl.getRandom().nextGaussian() * 0.45);
            ParticleShapes.slashBetween(sl, BOLT, last, next);
            last = next;
        }
        SpellFx.shockRing(sl, target.position(), 1.8, PALE, 7, 0);
        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + 1, target.getZ(), 24, 0.4, 0.8, 0.4, 0.2);
        play(sl, target.position(), SoundEvents.LIGHTNING_BOLT_IMPACT, 0.9f, 1.1f);
    }

    static void dawn(ServerLevel sl, LivingEntity target) {
        ParticleShapes.slashBetween(sl, DAWN.width(Math.max(1f, target.getBbWidth() * 1.6f)), target.position().add(0, 14, 0), target.position());
        ParticleShapes.burst(sl, SPARK.color(0xFFFFF0B0).endColor(0x00FFD060), chest(target), 20, 0.05, 0.2);
        SpellFx.shockRing(sl, target.position(), 2.4, 0xFFFFE8A0, 10, 0);
        play(sl, target.position(), SoundEvents.BEACON_ACTIVATE, 0.9f, 1.4f);
    }

    static void grave(ServerLevel sl, LivingEntity target, int ticks) {
        ParticleShapes.model(sl, GRAVE.scale(Math.max(1f, target.getBbWidth() * 1.3f)).lifetime(ticks).fade(2, 10)
                .key(0, ModelFx.pose().up(-0.8f).frame(0)).key(8, ModelFx.pose().up(0).frame(1), ModelFx.Ease.OUT), target.position(), target.getYRot(), 0, 0);
        play(sl, target.position(), SoundEvents.ROOTED_DIRT_BREAK, 1f, 0.5f);
    }

    static void shackled(ServerLevel sl, LivingEntity target) {
        ParticleShapes.ring(sl, SHACKLE, chest(target), 0.8, 8, -0.05);
        play(sl, target.position(), SoundEvents.CHAIN_PLACE, 1f, 0.6f);
    }

    static void spill(ServerLevel sl, LivingEntity target) {
        ParticleShapes.burst(sl, COIN, chest(target), 12, 0.08, 0.25);
        play(sl, target.position(), "coins", 1f, 1f);
    }

    static void torn(ServerLevel sl, LivingEntity target) {
        ParticleShapes.burst(sl, PAPER, chest(target), 16, 0.08, 0.28);
        play(sl, target.position(), SoundEvents.BOOK_PAGE_TURN, 1f, 0.5f);
    }

    static void burning(ServerLevel sl, LivingEntity target) {
        sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, target.getX(), target.getY() + target.getBbHeight() / 2, target.getZ(), 12, 0.3, 0.5, 0.3, 0.02);
        play(sl, target.position(), SoundEvents.FIRECHARGE_USE, 0.6f, 0.7f);
    }

    static void pain(ServerLevel sl, LivingEntity target) {
        ParticleShapes.burst(sl, WISP, chest(target), 16, 0.05, 0.2);
        play(sl, target.position(), SoundEvents.SOUL_ESCAPE, 1f, 0.8f);
    }

    static void corrupted(ServerLevel sl, LivingEntity target) {
        shade(sl, chest(target), 24, 0.16);
        play(sl, target.position(), SoundEvents.SCULK_SHRIEKER_SHRIEK, 0.7f, 0.7f);
    }

    static void sealed(ServerLevel sl, LivingEntity target) {
        ParticleShapes.burst(sl, INK, chest(target), 14, 0.03, 0.12);
        play(sl, target.position(), SoundEvents.VAULT_CLOSE_SHUTTER, 1f, 0.7f);
    }

    static void executed(ServerLevel sl, LivingEntity target) {
        Vec3 over = target.position().add(overhead(target, 1.1));
        Later.run(sl, 12, () -> ParticleShapes.model(sl, GUILTY.scale(1.6f).lifetime(30).fade(3, 14), over, target.getYRot(), 0, 0));       // once the gavel has faded
        ParticleShapes.burst(sl, GAVEL, chest(target), 5, 0.05, 0.15);
        play(sl, target.position(), "gavel", 1.4f, 0.7f);
        play(sl, target.position(), SoundEvents.BELL_BLOCK, 1f, 0.4f);
    }

    // =========================
    // Goods
    // =========================

    // ---- the bullets (ChaosMistPathwayBullets), in the colours of their models: tools/model_gen/gear/bullets.py

    private static final int STARLIGHT = 0xFF8FA8FF, WANING = 0xFF1F8A4E, VENOM = 0xFFB7DF34, SLIME = 0xFF8FA526;

    private static final ParticleFx STAR = ParticleFx.of("fx/star4")
            .color(0xFFFFFFFF).endColor(0x00607CFF).size(0.16f).endSize(0.04f).sizeRandom(0.5f)
            .lifetime(16, 6).gravity(0f).friction(0.96f).spin(4f).glow();
    private static final ParticleFx DARK_FLAME = ParticleFx.of("fx/wisp")
            .color(0xF043B878).endColor(0x000C3A23).size(0.2f).endSize(0.05f).sizeRandom(0.4f)
            .lifetime(18, 8).gravity(-0.05f).friction(0.92f).glow();
    private static final ParticleFx DROP = ParticleFx.of("fx/droplet")
            .color(0xFFDCF76A).endColor(0xC0608716).size(0.1f).endSize(0.06f).sizeRandom(0.4f)
            .lifetime(22, 8).gravity(0.05f).friction(0.95f).glow();
    private static final ParticleFx REEK = ParticleFx.of("fx/smoke")
            .color(0xB08E8237).endColor(0x00302C10).size(0.26f).endSize(0.6f).sizeRandom(0.4f)
            .lifetime(30, 10).gravity(-0.015f).friction(0.92f).spin(2f).randomRotation();
    private static final ParticleFx FLAKE = ParticleFx.of("fx/flake")
            .color(0xFFB9B9C0).endColor(0x0046454A).size(0.12f).endSize(0.05f).sizeRandom(0.5f)
            .lifetime(28, 10).gravity(-0.01f).friction(0.9f).spin(9f).randomRotation();
    private static final ParticleFx CRUMB = ParticleFx.of("fx/rock")
            .color(0xFF77583A).endColor(0xFF2B1B10).size(0.08f).endSize(0.05f).sizeRandom(0.5f)
            .lifetime(24, 8).gravity(0.07f).friction(0.96f).spin(10f).randomRotation().collide();
    private static final ParticleFx SHOOT = ParticleFx.of("fx/leaf")
            .color(0xFF8CC86A).endColor(0x00406A2A).size(0.11f).endSize(0.07f).sizeRandom(0.4f)
            .lifetime(30, 10).gravity(0.02f).friction(0.92f).spin(5f).randomRotation();

    /** A look that stays on somebody while an effect of so many ticks does: every half second, until they are dead. */
    private static void lingers(ServerLevel sl, LivingEntity on, int ticks, Runnable look) {
        Later.repeat(sl, 10, ticks, beat -> {
            if (!on.isAlive() || on.level() != sl) return false;
            look.run();
            return true;
        });
    }

    /** Somewhere on the body. */
    private static Vec3 spotOn(LivingEntity one) {
        var random = one.getRandom();
        return new Vec3(one.getRandomX(0.55), one.getY() + one.getBbHeight() * (0.15 + 0.75 * random.nextDouble()), one.getRandomZ(0.55));
    }

    private static void over(ServerLevel sl, ParticleFx particle, LivingEntity one, int count, double up) {
        for (int i = 0; i < count; i++) ParticleShapes.spawn(sl, particle, spotOn(one), new Vec3(0, up, 0));
    }

    static void drained(ServerLevel sl, LivingEntity from, LivingEntity to) {
        ParticleShapes.line(sl, SPARK.color(0xFFE04050).endColor(0x00801020), chest(from), chest(to), 3);
        play(sl, from.position(), SoundEvents.WARDEN_HEARTBEAT, 1f, 1.4f);
    }

    /** Starlight falls into one point, and goes out all at once. */
    static void implosion(ServerLevel sl, Vec3 at, double radius, int ticks) {
        SpellFx.closingRing(sl, at, radius, STARLIGHT, ticks, 0);
        for (int i = 0; i < 40; i++) {                            // stars and the dark between them are sucked in
            Vec3 out = new Vec3(sl.getRandom().nextGaussian(), sl.getRandom().nextGaussian() * 0.6, sl.getRandom().nextGaussian()).normalize().scale(radius * 0.6);
            ParticleShapes.spawn(sl, i % 3 == 0 ? SHADE : STAR, at.add(out), out.scale(-0.12));
        }
        play(sl, at, SoundEvents.RESPAWN_ANCHOR_DEPLETE, 0.8f, 0.8f);
        Later.run(sl, ticks, () -> {
            SpellFx.blast(sl, at, radius * 0.7, STARLIGHT, STAR);
            Spells.sound(sl, at, SoundEvents.GENERIC_EXPLODE.value(), 0.9f, 1.2f);
        });
    }

    static void weakened(ServerLevel sl, LivingEntity target, int ticks) {
        ParticleShapes.burst(sl, DARK_FLAME, chest(target), 22, 0.03, 0.12);
        SpellFx.closingRing(sl, target.position().add(0, 0.05, 0), target.getBbWidth() + 1, WANING, 12, 0);
        lingers(sl, target, ticks, () -> over(sl, DARK_FLAME, target, 3, 0.02));
        play(sl, target.position(), SoundEvents.SOUL_ESCAPE, 1f, 0.6f);
        play(sl, target.position(), SoundEvents.FIRECHARGE_USE, 0.5f, 0.7f);
    }

    static void poisoned(ServerLevel sl, LivingEntity target, int ticks) {
        ParticleShapes.burst(sl, DROP, chest(target), 26, 0.04, 0.16);
        ParticleShapes.burst(sl, SPARK.color(VENOM).endColor(0x00608716), chest(target), 12, 0.025, 0.1);
        lingers(sl, target, ticks, () -> {
            if (target.hasEffect(net.minecraft.world.effect.MobEffects.POISON)) over(sl, DROP, target, 2, 0);
        });
        play(sl, target.position(), SoundEvents.BREWING_STAND_BREW, 1f, 1.3f);
        play(sl, target.position(), SoundEvents.GLASS_BREAK, 0.6f, 1.5f);
    }

    static void putrid(ServerLevel sl, LivingEntity target, int ticks) {
        ParticleShapes.burst(sl, REEK, chest(target), 14, 0.02, 0.08);
        ParticleShapes.burst(sl, DROP.color(SLIME).endColor(0xC03A3413), chest(target), 22, 0.035, 0.14);
        lingers(sl, target, ticks, () -> {
            over(sl, REEK, target, 1, 0.01);
            over(sl, DROP.color(SLIME).endColor(0xC03A3413), target, 2, 0);
        });
        play(sl, target.position(), SoundEvents.SLIME_SQUISH, 1f, 0.6f);
        play(sl, target.position(), SoundEvents.FIRE_EXTINGUISH, 0.6f, 0.7f);
    }

    /** What was theirs flakes off them and is dull before it is gone. took: it had something to lose. */
    static void deprived(ServerLevel sl, LivingEntity target, boolean took) {
        ParticleShapes.burst(sl, FLAKE, chest(target), took ? 30 : 8, 0.03, took ? 0.12 : 0.06);
        if (!took) return;
        SpellFx.closingRing(sl, target.position().add(0, 0.05, 0), target.getBbWidth() + 1.2, GRAY, 16, 0);
        play(sl, target.position(), SoundEvents.BEACON_DEACTIVATE, 0.9f, 1.4f);
        play(sl, target.position(), SoundEvents.GRINDSTONE_USE, 0.5f, 0.6f);
    }

    /** Crumbs of soil and small leaves. */
    static void earth(ServerLevel sl, Entity at, int count) {
        ParticleShapes.burst(sl, CRUMB, chest(at), count, 0.03, 0.12);
        ParticleShapes.burst(sl, SHOOT, chest(at), count / 2, 0.02, 0.08);
        play(sl, at.position(), SoundEvents.ROOTED_DIRT_BREAK, 0.8f, 0.8f);
    }

    static void quickens(ServerLevel sl, LivingEntity host) {
        play(sl, host.position(), SoundEvents.WARDEN_HEARTBEAT, 0.7f, 1.8f);
    }

    static void carries(ServerLevel sl, LivingEntity host) {
        over(sl, SHOOT, host, 2, 0.01);
        over(sl, CRUMB, host, 2, 0);
        play(sl, host.position(), SoundEvents.WARDEN_HEARTBEAT, 0.5f, 1.8f);
    }

    static void born(ServerLevel sl, Vec3 at) {
        ParticleShapes.burst(sl, CRUMB, at.add(0, 0.4, 0), 24, 0.04, 0.16);
        ParticleShapes.burst(sl, SHOOT, at.add(0, 0.5, 0), 18, 0.03, 0.12);
        play(sl, at, SoundEvents.AZALEA_LEAVES_BREAK, 1f, 0.7f);
        play(sl, at, SoundEvents.ROOTED_DIRT_BREAK, 1f, 0.6f);
    }

    static void door(ServerLevel sl, Vec3 feet, float yaw, int ticks) {
        ParticleShapes.model(sl, EXIT.lifetime(ticks).fade(6, 10).key(0, ModelFx.pose().frame(0))
                .key(12, ModelFx.pose().frame(1), ModelFx.Ease.OUT), feet, yaw, 0, 0);
        mist(sl, feet.add(0, 1, 0), 16, 0.08);
        play(sl, feet, SoundEvents.WOODEN_DOOR_OPEN, 0.9f, 0.6f);
    }

    static void figurine(ServerLevel sl, Vec3 feet) {
        ParticleShapes.model(sl, FIGURINE.lifetime(14).fade(0, 6).during(0, 12, ModelFx.pose().scale(3.2f), ModelFx.Ease.IN), feet, 0, 0, 0);
        mist(sl, feet.add(0, 1, 0), 20, 0.1);
        play(sl, feet, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1f, 0.7f);
    }
}
