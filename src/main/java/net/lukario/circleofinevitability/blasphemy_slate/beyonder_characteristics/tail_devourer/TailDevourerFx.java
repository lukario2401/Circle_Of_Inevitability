package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Looks and sounds of the systems and keys 1 to 4 of the Tail Devourer Pathway. The abilities only call these. Wine red, bone white, copper,
 * near-black; what is in the Stomach has every colour at once, like oil on water. The motifs: teeth and the dark behind them, the old bronze
 * mask, a table that is laid. Unsettling, never gory: things vanish into the dark. The models are drawn by tools/model_gen/tail_devourer;
 * /taildevourerfx shows every display (TailDevourerFxPreview).
 *
 * Shared pieces for the other two Fx classes:
 *   snap(sl, at, way, size, shutAt, stays)        great jaws close on a place; snapOn: on a body, as wide as it is
 *   maw(sl, at, width, opens, stays)              a round mouth opens in the ground and shuts again; mawModel: the same to place yourself
 *   teeth(sl, at, radius, tall, ticks, delay, tag) a ring of great teeth out of the ground, any width; teethRing: painted, for the widest
 *   dark(sl, at, radius, ticks, delay)            only the dark behind the teeth, on the ground; leak: it seeps out in wisps
 *   sheen(sl, at, radius, ticks, delay)           a ring of oil on water, any width; oily: a line of it; SHEEN, SHEEN_DROP: a drop of it
 *   swallowed(sl, from, eater, rgb, count, ticks) what is eaten flies into the eater's mouth as streaks
 *   mask(sl, one, size, ticks, delay)             the taotie opens its eyes over a head
 *   inView, worn, showOn, facing                  only the player sees it, before their eyes; on a body; a sheet turned to whoever looks
 *   play                                          a sound of the Pathway by its name (silent until it exists)
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
final class TailDevourerFx {

    /** Wheel icons: textures/gui/ability_menus/tail_devourer. Small pictures: textures/gui/tail_devourer. */
    static final String WHEEL = "ability_menus/tail_devourer/", SMALL = "tail_devourer/";

    // =========================
    // Colors (0xAARRGGBB)
    // =========================
    /** Wine red (the Pathway's colour), bone white, copper, near-black. */
    static final int WINE = 0xFFA8324A, BONE = 0xFFF2EAD8, COPPER = 0xFFC77B43, VOID = 0xFF140B12;
    /** Warm steam, sand, street dust, what has gone off, steel, embers. */
    static final int STEAM = 0xFFF1EBE2, SAND = 0xFFDDBF80, DUST = 0xFF9C8C74, FOUL = 0xFF9DB04A, STEEL = 0xFFDDE4EC, EMBER = 0xFFFF9A3C;

    // =========================
    // Particles (tools/model_gen/tail_devourer/particles.py)
    // =========================
    /** The dark that seeps from behind the teeth. */
    static final ParticleFx WISP = fx("wisp_0", "wisp_1", "wisp_2").color(0xE0FFFFFF).endColor(0x00FFFFFF).size(0.22f).endSize(0.4f).sizeRandom(0.4f).lifetime(18, 12)
            .gravity(-0.02f).friction(0.88f).spin(3f).randomRotation();
    /** Steam, dust, stink: tint it. */
    static final ParticleFx PUFF = fx("puff_0", "puff_1", "puff_2").color(0xB0F1EBE2).endColor(0x00F1EBE2).size(0.2f).endSize(0.5f).sizeRandom(0.35f).lifetime(22, 14)
            .gravity(-0.035f).friction(0.9f).spin(2f).randomRotation();
    static final ParticleFx CHIP = fx("chip_0", "chip_1").size(0.09f).endSize(0.07f).sizeRandom(0.5f).lifetime(18, 12).gravity(0.7f).friction(0.94f).spin(24f).randomRotation().collide();
    static final ParticleFx CRUMBS = fx("crumb_0", "crumb_1", "crumb_2").size(0.06f).endSize(0.045f).sizeRandom(0.6f).lifetime(18, 12).gravity(0.6f).friction(0.94f).spin(18f).randomRotation().collide();
    /** Salt, pepper, sand, ice: tint it. */
    static final ParticleFx GRAIN = fx("grain_0", "grain_1").size(0.045f).endSize(0.035f).sizeRandom(0.5f).lifetime(16, 10).gravity(0.55f).friction(0.95f).spin(20f).randomRotation().collide();
    static final ParticleFx DROP = fx("drop").size(0.07f).endSize(0.05f).sizeRandom(0.5f).lifetime(16, 10).gravity(0.6f).friction(0.95f).collide();
    static final ParticleFx RAG = fx("rag_0", "rag_1").fadeOut().size(0.1f).endSize(0.08f).sizeRandom(0.4f).lifetime(26, 14).gravity(0.16f).friction(0.9f).spin(9f).randomRotation();
    static final ParticleFx HERB = fx("herb_0", "herb_1").fadeOut().size(0.08f).endSize(0.07f).sizeRandom(0.4f).lifetime(24, 14).gravity(0.12f).friction(0.9f).spin(9f).randomRotation();
    static final ParticleFx BUBBLE = fx("bubble").color(0xE0C8D880).endColor(0x00C8D880).size(0.09f).endSize(0.15f).sizeRandom(0.6f).lifetime(18, 14).gravity(-0.05f).friction(0.9f).glow();
    static final ParticleFx SPARK = fx("ember").fadeOut().size(0.07f).endSize(0.02f).sizeRandom(0.6f).lifetime(18, 14).gravity(-0.02f).friction(0.92f).glow();
    static final ParticleFx GLINT = fx("glint").fadeOut().size(0.2f).endSize(0.06f).sizeRandom(0.4f).lifetime(7, 4).friction(0.8f).glow();
    static final ParticleFx FLAME = fx("flame_0", "flame_1", "flame_2", "flame_3").fadeOut().size(0.32f).endSize(0.12f).sizeRandom(0.5f).lifetime(12, 9).gravity(-0.06f).friction(0.88f).glow();
    static final ParticleFx ZZZ = fx("zzz").color(0xFFD8CCF4).endColor(0x00B0A0E0).size(0.12f).endSize(0.24f).lifetime(28, 8).gravity(-0.03f).friction(0.92f).glow();
    static final ParticleFx NOTE = fx("note").color(0xFFFFE0A0).endColor(0x00FFC070).size(0.12f).endSize(0.1f).lifetime(24, 10).gravity(-0.03f).friction(0.9f).glow();

    private static ParticleFx fx(String... names) {
        String[] paths = new String[names.length];
        for (int i = 0; i < names.length; i++) paths[i] = "fx/tail_devourer/" + names[i];
        return ParticleFx.of(paths);
    }

    // =========================
    // Lines: the picture runs along them
    // =========================
    static final SlashFx CUT = SlashFx.arc("fx/tail_devourer/line_cut").core(0).color(STEEL).radius(1.5f).arc(150f).width(0.75f).taper(SlashFx.Taper.CRESCENT).lifetime(8).sweep(3);
    static final SlashFx STEAMY = line("line_steam").translucent().taper(SlashFx.Taper.CRESCENT), OILY = line("line_oil").translucent().taper(SlashFx.Taper.CRESCENT), WAVE = line("line_belch"), DRIP = line("line_drip").translucent();
    static final SlashFx ROUND_TEETH = round("line_teeth").translucent(), ROUND_OIL = round("line_oil").translucent(), ROUND_WAVE = round("line_belch"), ROUND_STEAM = round("line_steam").translucent();
    /** A thread of colour that winds in to its middle: something is swallowed. */
    static final SlashFx SWIRL = SlashFx.arc("slash/smooth").core(0).width(0.24f).taper(SlashFx.Taper.COMET).lifetime(13).sweep(8);

    private static SlashFx line(String name) {
        return SlashFx.line("fx/tail_devourer/" + name).core(0).width(0.4f).taper(SlashFx.Taper.UNIFORM).lifetime(10).sweep(3);
    }

    /** The same pictures bent into a circle that lies on the ground: what is below in the picture is outside. */
    private static SlashFx round(String name) {
        return SlashFx.arc("fx/tail_devourer/" + name).flat().core(0).width(0.4f).taper(SlashFx.Taper.UNIFORM).lifetime(12).sweep(3);
    }

    /** A ring wider than this is drawn with lines, never with a see-through sheet. */
    static final double WIDEST_SHEET = 7;

    // =========================
    // Models (tools/model_gen/tail_devourer: maw.py, street.py, kitchen.py say what each one is)
    // =========================
    static final ModelFx JAWS = solid("jaws").frames(5).smooth(), MAW = solid("maw_ring").frames(5).smooth(), TOOTH = solid("tooth"), TAOTIE = solid("taotie").pivot(8, 12, 8).frames(3).smooth();
    static final ModelFx HOLE = middle("maw_hole").unshaded(), FLOOR = solid("maw_floor").unshaded();
    static final ModelFx SHEEN = light("sheen_ball"), SHEEN_RING = lying("sheen_ring"), SHEEN_DROP = middle("sheen_drop").frames(3).smooth().unshaded(), STREAK = light("streak");
    static final ModelFx BURST = light("burst"), SPIRAL = light("spiral"), HELIX = lying("helix"), COMMA = lying("comma"), CURL = lying("curl");
    private static final ModelFx BOOT = solid("boot").pivot(8, 4, 8), EYES = light("hungry_eyes").pivot(8, 9, 8).frames(4).smooth(), CUTLERY = middle("cutlery");
    private static final ModelFx MENU = middle("menu").frames(4).smooth(), SPOON = solid("spoon").pivot(8, 8, 0), CLOCHE = solid("cloche"), PLATTER = solid("platter"), PLATE = solid("plate_clean");
    private static final ModelFx STOVE = solid("stove"), STOVE_FIRE = lying("stove_fire"), STOVE_LID = solid("stove_lid"), CLEAVER = solid("cleaver").pivot(8, 4, 8), PAN = middle("pan");
    private static final ModelFx FLAMES = light("flame_tongue").frames(4).smooth(), DISH = solid("dish"), SAUCE = solid("dish_sauce"), BAIT = solid("bait"), BAIT_EATEN = solid("bait_eaten");
    private static final ModelFx GLASS = middle("glass").seeThrough(), DRINK = middle("glass_drink").seeThrough(), SHARDS = middle("shards").frames(3).smooth().seeThrough(), SPLASH = lying("splash").frames(4).smooth();
    private static final ModelFx[] FOOD = {middle("food_bread"), middle("food_leg"), middle("food_apple"), middle("food_cheese")}, FINDS = {middle("fish_bone"), middle("apple_core"), middle("heel")};
    private static final ModelFx JAR = middle("jar").seeThrough();

    /** Seen at night too, but lit from above like anything solid. Pivot: its foot. */
    static ModelFx solid(String name) {
        return ModelFx.of("tail_devourer/" + name).glow();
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

    private static final String LOST_TAG = "td_lost", ADAPT_TAG = "td_adapt", MENU_TAG = "td_menu";

    /** What stands somewhere for minutes: it is sent again every REFRESH ticks, for whoever has come since. */
    private static final int REFRESH = 200;

    /** What stands in the world by its id: stoves and baits. */
    private static final Map<UUID, Standing> STANDING = new HashMap<>();

    private record Standing(ServerLevel sl, Vec3 at, float yaw, String tag) {}

    private TailDevourerFx() {}

    @SubscribeEvent
    public static void onTailDevourerFxServerStops(ServerStoppingEvent event) {
        STANDING.clear();
    }

    // =========================
    // Shared: sounds, places, who sees it
    // =========================

    /** One of the Pathway's sounds (tail_devourer.NAME) at a spot. Nothing is heard until that sound exists. */
    static void play(ServerLevel sl, Vec3 at, String name, float volume, float pitch) {
        BuiltInRegistries.SOUND_EVENT.getOptional(Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "tail_devourer." + name))
                .ifPresent(sound -> Spells.sound(sl, at, sound, volume, SpellFx.wobble(pitch)));
    }

    /** 0xRRGGBB with an alpha of 0 to 255. */
    static int tint(int alpha, int rgb) {
        return Mth.clamp(alpha, 0, 255) << 24 | rgb & 0xFFFFFF;
    }

    /** Puffs, grains, drops in a colour, fading into nothing. */
    static ParticleFx tinted(ParticleFx particle, int alpha, int rgb) {
        return particle.color(tint(alpha, rgb)).endColor(tint(0, rgb));
    }

    static Vec3 chest(Entity entity) {
        return entity.position().add(0, entity.getBbHeight() * 0.62, 0);
    }

    static Vec3 mouth(LivingEntity entity) {
        return entity.getEyePosition().add(0, -0.14 * tall(entity), 0).add(entity.getLookAngle().scale(entity.getBbWidth() * 0.55));
    }

    /** Where sparks burst from a head: from the middle of it, but over that of a player, who would have them in their own eyes. */
    static Vec3 brow(LivingEntity entity) {
        return entity.position().add(0, entity instanceof Player ? entity.getBbHeight() + 0.5 : entity.getBbHeight() * 0.92, 0);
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

    /** From one to the other, never nothing. */
    static Vec3 toward(LivingEntity from, Vec3 to) {
        Vec3 way = to.subtract(from.getEyePosition());
        return way.lengthSqr() < 0.04 ? from.getLookAngle() : way.normalize();
    }

    /** The way something at 'spot' must look to face this player (the camera behind them, if it is they themselves). */
    static float yawToward(ServerPlayer viewer, Vec3 spot) {
        Vec3 way = viewer.position().subtract(spot).multiply(1, 0, 1);
        return way.lengthSqr() < 0.04 ? viewer.getYRot() + 180 : Spells.yawOf(way);
    }

    /** A sheet in the air: each player sees its face, on their own screen. */
    static void facing(ServerLevel sl, ModelFx model, Vec3 spot) {
        for (ServerPlayer viewer : sl.players()) {
            Vec3 way = viewer.getEyePosition().subtract(spot);
            if (way.lengthSqr() < 96 * 96) ParticleShapes.modelFor(viewer, model, spot, yawToward(viewer, spot), (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())), 0);
        }
    }

    /** A sign on a body, its face to everyone who looks. The one it is on does not see it before their eyes. */
    static void showOn(ServerLevel sl, Entity target, ModelFx model, Vec3 offset) {
        for (ServerPlayer viewer : sl.players()) {
            if (viewer.distanceToSqr(target) < 96 * 96) ParticleShapes.modelOnFor(viewer, model.unseenByWearer(), target, offset, yawToward(viewer, target.position()), 0, 0);
        }
    }

    /** On a body, turning with it, for everyone but the one who wears it: that one has inView. Its keys count from this height. */
    static void worn(ServerLevel sl, LivingEntity one, ModelFx model, double height) {
        ParticleShapes.modelOnTurning(sl, model.unseenByWearer(), one, new Vec3(0, height, 0), 0, 0, 0);
    }

    /** Only the player themselves sees it, and it stays where they look: its keys say how far ahead, to the right and up of their eyes. Nothing for creatures. */
    static void inView(LivingEntity one, ModelFx model) {
        if (!(one instanceof ServerPlayer player)) return;
        ParticleShapes.spawnFor(player, model.firstPersonOnly().following(player, new Vec3(0, player.getEyeHeight() - player.getBbHeight(), 0)).turningWithHead(), player.position(), Vec3.ZERO);
    }

    /** Pops up, stays and fades: how every sign comes and goes. */
    static ModelFx popping(ModelFx model, float size, int ticks) {
        return model.scale(size).lifetime(ticks).fade(1, Math.min(8, ticks / 3))
                .key(0, ModelFx.pose().scale(0.2f).up(-0.3f)).key(5, ModelFx.pose().scale(1f).up(0), ModelFx.Ease.OUT_BACK);
    }

    private static Vec3 around(RandomSource random, double radius, double height) {
        double a = random.nextDouble() * Math.TAU;
        return new Vec3(Math.cos(a) * radius, height, Math.sin(a) * radius);
    }

    // =========================
    // Shared: jaws, teeth, the dark
    // =========================

    /**
     * Great jaws close on a place, their front along 'way' (seen from behind them you look out of the mouth). They are about as wide as 'size'
     * and a quarter longer. shutAt: the tick the teeth meet (4 or more). stays: how long they hold on before they melt into the dark.
     */
    static void snap(ServerLevel sl, Vec3 at, Vec3 way, float size, int shutAt, int stays) {
        ParticleShapes.modelFacing(sl, snapping(size, shutAt, stays), at, way);
        Vec3 ahead = way.normalize(), side = ahead.cross(Spells.UP).scale(size * 0.62), hinge = at.subtract(ahead.scale(size * 0.42));
        Later.run(sl, Math.max(0, shutAt - 3), () -> {                                         // where they come out of nothing: at their corners, so whoever bites still sees
            leak(sl, hinge.add(side), size * 0.1, 2);
            leak(sl, hinge.subtract(side), size * 0.1, 2);
        });
        Later.run(sl, shutAt, () -> {
            ParticleShapes.burst(sl, CHIP, at, 5, 0.1, 0.28);
            facing(sl, BURST.color(tint(200, BONE)).scale(size * 0.75f).lifetime(5).fade(0, 4).key(0, ModelFx.pose().scale(0.3f)).key(4, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), at);
            leak(sl, at.add(0, -0.4 * size, 0), size * 0.3, 4);
        });
    }

    /** The jaws as a model with its keys: to stick them to a body, or to aim them yourself. */
    static ModelFx snapping(float size, int shutAt, int stays) {
        int gapes = Math.max(2, shutAt - 2);
        return JAWS.scale(size).lifetime(shutAt + stays).fade(1, Math.min(6, stays))
                .key(0, ModelFx.pose().scale(0.5f).forward(-0.6f * size).frame(1.5f)).key(gapes, ModelFx.pose().scale(1f).forward(0).frame(4), ModelFx.Ease.OUT)
                .key(shutAt, ModelFx.pose().scale(1.05f).frame(0), ModelFx.Ease.IN).key(shutAt + 1, ModelFx.pose().frame(0.45f), ModelFx.Ease.OUT)
                .key(shutAt + 3, ModelFx.pose().scale(1f).frame(0), ModelFx.Ease.IN).key(shutAt + stays, ModelFx.pose().scale(0.8f).forward(-0.35f * size).frame(0), ModelFx.Ease.IN);
    }

    /** Jaws as large as this body close on its middle, coming from 'way': the teeth meet behind it. */
    static void snapOn(ServerLevel sl, Entity target, Vec3 way, int shutAt, int stays) {
        float size = Mth.clamp(Math.max(target.getBbWidth() * 2.4f, target.getBbHeight() * 0.95f), 0.9f, 7f);
        snap(sl, target.position().add(0, target.getBbHeight() * 0.55, 0).subtract(way.scale(size * 0.3)), way, size, shutAt, stays);
    }

    /** A round mouth of this width in the ground: open after 'opens' ticks, shut again at the end of 'stays' more. */
    static void maw(ServerLevel sl, Vec3 ground, float width, int opens, int stays) {
        ParticleShapes.model(sl, mawModel(width, opens, stays), ground.add(0, 0.02, 0), sl.getRandom().nextFloat() * 360, 0, 0);
        ParticleShapes.burst(sl, tinted(PUFF, 150, DUST).size(0.16f).endSize(0.42f), ground.add(0, 0.15, 0), 8, 0.04, 0.12);
        leak(sl, ground.add(0, 0.2, 0), width * 0.3, 6);
    }

    static ModelFx mawModel(float width, int opens, int stays) {
        return MAW.scale(width / 1.9f).lifetime(opens + stays).fade(1, 3).key(0, ModelFx.pose().scale(0.25f).frame(0.6f)).key(opens, ModelFx.pose().scale(1f).frame(4), ModelFx.Ease.OUT_BACK)
                .key(opens + stays * 2 / 3, ModelFx.pose().scale(1f).frame(3.6f), ModelFx.Ease.IN_OUT).key(opens + stays, ModelFx.pose().scale(0.6f).frame(0), ModelFx.Ease.IN);
    }

    /** Great teeth break out of the ground in a circle, bent to its middle, and sink back at the end. tag: to clear them early, "" for none. */
    static void teeth(ServerLevel sl, Vec3 ground, double radius, float tall, int ticks, int delay, String tag) {
        RandomSource random = sl.getRandom();
        int count = Mth.clamp((int) Math.round(Math.TAU * radius / (tall * 0.62)), 6, 30);
        double start = random.nextDouble() * 360;
        for (int i = 0; i < count; i++) {
            float yaw = (float) (start + 360.0 * i / count), high = tall * (0.75f + 0.5f * random.nextFloat());
            Vec3 out = Vec3.directionFromRotation(0, yaw);
            int late = delay + random.nextInt(3);
            ParticleShapes.model(sl, TOOTH.tag(tag).scale(high).delay(late).lifetime(ticks).fade(0, 3).key(0, ModelFx.pose().up(-1.1f * high).pitch(-14)).key(4, ModelFx.pose().up(0).pitch(6), ModelFx.Ease.OUT_BACK)
                    .key(ticks - 6, ModelFx.pose().up(0).pitch(10)).key(ticks, ModelFx.pose().up(-1.1f * high).pitch(24), ModelFx.Ease.IN), ground.add(out.scale(radius)), yaw + 180, 0, 0);
        }
    }

    /** The same painted on the ground, for rings of any width: teeth of 'tall' blocks that point to the middle and turn slowly. */
    static void teethRing(ServerLevel sl, Vec3 ground, double radius, float tall, int ticks, int delay) {
        int parts = Mth.clamp((int) Math.round(Math.TAU * radius / (4 * tall)), 2, 16);                 // the picture is four times as long as it is high
        SlashFx arc = ROUND_TEETH.color(0xFFFFFFFF).radius((float) radius).endRadius((float) radius).arc(360f / parts * 1.04f).width(tall).lifetime(ticks).sweep(Math.min(5, ticks / 3)).delay(delay).spin(0.8f);
        for (int i = 0; i < parts; i++) ParticleShapes.slash(sl, arc, ground.add(0, 0.1, 0), i * 360f / parts, 0, 0);
    }

    /** Only the dark behind the teeth, lying on the ground: it opens, and closes at the end. */
    static void dark(ServerLevel sl, Vec3 ground, double radius, int ticks, int delay) {
        ParticleShapes.model(sl, FLOOR.scale(2 * (float) radius).delay(delay).lifetime(ticks).fade(2, 4).spin(-3f).key(0, ModelFx.pose().scale(0.1f)).key(Math.min(5, ticks / 3), ModelFx.pose().scale(1f), ModelFx.Ease.OUT)
                .key(ticks - Math.min(6, ticks / 3), ModelFx.pose().scale(1f)).key(ticks, ModelFx.pose().scale(0.1f), ModelFx.Ease.IN), ground.add(0, 0.04, 0), 0, 0, 0);
    }

    /** The dark seeps out of a place in wisps. */
    static void leak(ServerLevel sl, Vec3 at, double wide, int count) {
        for (int i = 0; i < count; i++) ParticleShapes.spawn(sl, WISP, at.add(SpellFx.jitter(wide)), SpellFx.jitter(0.05).add(0, 0.02, 0));
    }

    // =========================
    // Shared: every colour at once, and what is swallowed
    // =========================

    /** A ring in every colour at once, like oil on water, runs out over the ground until 'radius'. */
    static void sheen(ServerLevel sl, Vec3 ground, double radius, int ticks, int delay) {
        if (radius <= WIDEST_SHEET) {
            ParticleShapes.model(sl, SHEEN_RING.color(0xD8FFFFFF).scale(2 * (float) radius).delay(delay).lifetime(ticks).fade(1, Math.max(3, ticks / 2)).spin(2f)
                    .key(0, ModelFx.pose().scale(0.12f)).key(ticks, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), ground.add(0, 0.06, 0), sl.getRandom().nextFloat() * 360, 0, 0);
            return;
        }
        int fronts = Mth.clamp((int) (radius / 2.5), 3, 9);
        for (int i = 1; i <= fronts; i++) ring(sl, ROUND_OIL.width(0.7f + 0.05f * i).delay(delay + ticks * (i - 1) / fronts).lifetime(8 + ticks / fronts), ground, radius * i / fronts);
    }

    /** A line of oil on water between two places. */
    static void oily(ServerLevel sl, Vec3 from, Vec3 to, float width, int ticks) {
        ParticleShapes.slashBetween(sl, OILY.width(width).lifetime(ticks).sweep(Math.max(2, ticks / 3)), from, to);
    }

    /** A flat ring of any width on the ground: one steady line, made of two arcs so it closes. */
    static void ring(ServerLevel sl, SlashFx arc, Vec3 at, double radius) {
        SlashFx half = arc.radius((float) radius).endRadius((float) radius).arc(212f).sweep(1);
        for (int i = 0; i < 2; i++) ParticleShapes.slash(sl, half, at.add(0, 0.12, 0), i * 180f, 0, 0);
    }

    /** A ring in the air that looks along 'way'. */
    static void ringFacing(ServerLevel sl, SlashFx arc, Vec3 at, Vec3 way, double radius) {
        SlashFx half = arc.radius((float) radius).endRadius((float) radius).arc(212f).sweep(1);
        float yaw = Spells.yawOf(way), pitch = Spells.pitchOf(way) - 90;
        for (int i = 0; i < 2; i++) ParticleShapes.slash(sl, half, at, yaw, pitch + 180 * i, 0);
    }

    /**
     * What is eaten: streaks fly from a place into the eater's mouth, in curves, one after another, and it is dark for a moment where they went in.
     * A player takes them in under their own view, so nothing flies into their eyes. From right before the mouth there are only drops of it.
     */
    static void swallowed(ServerLevel sl, Vec3 from, LivingEntity eater, int rgb, int count, int ticks) {
        RandomSource random = sl.getRandom();
        Later.times(sl, 0, 1, Math.max(1, count), i -> {
            if (eater.level() != sl || !eater.isAlive()) return;
            Vec3 start = from.add(SpellFx.jitter(0.35)), way = gullet(eater).subtract(start);
            if (way.lengthSqr() < 1) ParticleShapes.spawn(sl, tinted(DROP, 255, rgb).gravity(0), from.add(SpellFx.jitter(0.15)), gullet(eater).subtract(from).scale(0.12).add(SpellFx.jitter(0.03)));
            else streak(sl, start, way, rgb, 0.5f + 0.3f * random.nextFloat(), ticks, (random.nextFloat() - 0.5f) * 1.5f, (random.nextFloat() - 0.2f) * 0.9f);
        });
        Later.run(sl, ticks + count, () -> { if (eater.level() == sl && !(eater instanceof Player)) leak(sl, mouth(eater), 0.12, 3); });
    }

    /** Where what is eaten goes in: the mouth, for a player a little before their chest. */
    private static Vec3 gullet(LivingEntity eater) {
        return eater instanceof Player ? eater.getEyePosition().add(eater.getLookAngle().scale(0.75)).add(0, -0.75, 0) : mouth(eater);
    }

    /** One of them: a comet of light from here along 'way', bent to its side by so much, thinner the nearer it comes. */
    static void streak(ServerLevel sl, Vec3 from, Vec3 way, int rgb, float size, int ticks, float side, float bow) {
        float far = (float) way.length();
        ParticleShapes.modelAlong(sl, STREAK.color(tint(235, rgb)).scale(size, size * 1.25f, size).lifetime(ticks + 1).fade(1, 1)
                .key(0, ModelFx.pose().up(0).right(0).forward(0).scale(0.5f)).key(Math.max(1, ticks / 2), ModelFx.pose().up(far * 0.42f).right(side * 0.5f).forward(bow * 0.5f).scale(1f), ModelFx.Ease.IN_OUT)
                .key(ticks, ModelFx.pose().up(far).right(0).forward(0).scale(0.22f), ModelFx.Ease.IN), from, way);
    }

    /** The old mask over a head: its eyes open, it looks, it is gone. */
    static void mask(ServerLevel sl, LivingEntity one, float size, int ticks, int delay) {
        showOn(sl, one, TAOTIE.scale(size * signSize(one)).delay(delay).lifetime(ticks).fade(4, 7).key(0, ModelFx.pose().frame(0).scale(0.85f)).key(ticks / 4, ModelFx.pose().frame(0).scale(1f), ModelFx.Ease.OUT)
                .key(ticks / 4 + 4, ModelFx.pose().frame(2), ModelFx.Ease.OUT).key(ticks, ModelFx.pose().scale(1.08f)), over(one, 0.85 * size));
    }

    // =========================
    // Hunger
    // =========================

    /** The food bar crossed into another state: a warm full belly, a growl, a mouth that opens round your own feet. */
    static void hungerState(ServerPlayer player, TailDevourerHunger.State state) {
        ServerLevel sl = player.level();
        Vec3 feet = player.position(), belly = feet.add(0, 1.05, 0);
        switch (state) {
            case SATED -> {
                ring(sl, ROUND_STEAM.color(tint(170, 0xFFD9A0)).width(0.5f).lifetime(20), feet, 0.9);
                Later.times(sl, 0, 3, 5, i -> ParticleShapes.spawn(sl, tinted(PUFF, 150, 0xFFE2B8), feet.add(around(sl.getRandom(), 0.75, 0.5)), new Vec3(0, 0.04, 0)));
                ParticleShapes.burst(sl, NOTE, feet.add(0, 2.4, 0), 2, 0.02, 0.05);
            }
            case HUNGRY -> {                                                                  // it growls: rings go out from the belly
                Vec3 look = Spells.flatLook(player);
                for (int i = 0; i < 3; i++) ringFacing(sl, ROUND_WAVE.color(tint(190 - 40 * i, 0xD8C8B0)).width(0.2f + 0.05f * i).delay(i * 4).lifetime(8), belly.add(look.scale(0.4 + 0.3 * i)), look, 0.3 + 0.24 * i);
                leak(sl, belly.add(look.scale(0.3)), 0.25, 5);
            }
            case RAVENOUS -> {
                maw(sl, feet, 2.4f, 7, 20);
                swirl(sl, belly, 1.3, WINE, 220);
                inView(player, mouthAround(46, 3.4f, 3.0f));
            }
            case STARVING -> {
                maw(sl, feet, 2.8f, 7, 34);
                teeth(sl, feet, 1.95, 0.42f, 34, 4, "");
                mask(sl, player, 0.7f, 44, 4);
                swirl(sl, belly, 1.6, WINE, 240);
                inView(player, mouthAround(50, 3.0f, 2.2f));
            }
        }
        play(sl, belly, "hunger_state_" + state.name().toLowerCase(java.util.Locale.ROOT), 0.9f, 1f);
    }

    /** Seen from inside: teeth at the upper and lower edge of the view that come nearer once, as if you looked out of a mouth. */
    static ModelFx mouthAround(int ticks, float wide, float shuts) {
        return JAWS.scale(1.15f).lifetime(ticks).fade(4, 8).key(0, ModelFx.pose().forward(-0.5f).up(0).frame(4).scale(1.25f)).key(8, ModelFx.pose().forward(-0.26f).frame(wide).scale(1f), ModelFx.Ease.OUT)
                .key(ticks / 2, ModelFx.pose().frame(shuts), ModelFx.Ease.IN_OUT).key(ticks * 3 / 4, ModelFx.pose().frame(wide), ModelFx.Ease.OUT_BACK).key(ticks, ModelFx.pose().forward(-0.6f).frame(4), ModelFx.Ease.IN);
    }

    /** A thread of colour winds in to a place. */
    static void swirl(ServerLevel sl, Vec3 at, double radius, int rgb, int alpha) {
        float yaw = sl.getRandom().nextFloat() * 360;
        for (int i = 0; i < 2; i++) ParticleShapes.slash(sl, SWIRL.color(tint(alpha, rgb)).radius((float) radius).endRadius(0.12f).arc(320f), at, yaw + i * 180, 0, 0);
    }

    /** A food point was bitten out of the player: small jaws at their own shoulder. */
    static void starvingBite(ServerPlayer player, ServerLevel sl) {
        Vec3 side = Spells.rightOf(player).scale(-1), at = player.position().add(side.scale(0.34)).add(0, player.getBbHeight() * 0.76, 0);
        ModelFx jaws = snapping(0.62f, 5, 8);
        ParticleShapes.modelOnTurning(sl, jaws.unseenByWearer(), player, new Vec3(0, player.getBbHeight() * 0.76, 0).add(side.scale(0.3)), -100, 14, 0);
        inView(player, JAWS.scale(0.42f).lifetime(13).fade(1, 5).key(0, ModelFx.pose().yaw(62).pitch(-8).forward(0.8f).right(-1.0f).up(-0.44f).frame(2)).key(3, ModelFx.pose().right(-0.62f).up(-0.4f).frame(4), ModelFx.Ease.OUT)
                .key(5, ModelFx.pose().frame(0), ModelFx.Ease.IN).key(13, ModelFx.pose().right(-0.95f).up(-0.6f).frame(0), ModelFx.Ease.IN));
        Later.run(sl, 5, () -> {
            ParticleShapes.burst(sl, RAG, at.add(side.scale(0.15)), 3, 0.04, 0.1);
            leak(sl, at.add(side.scale(0.2)), 0.12, 4);
        });
        play(sl, at, "starving_bite", 0.9f, 1f);
    }

    /** It lost itself: the old mask over its face, its eyes ablaze, the dark running out of it. */
    static void losesItself(LivingEntity one, ServerLevel sl, int ticks) {
        float size = 0.62f * signSize(one), front = one.getBbWidth() * 0.62f + 0.06f;
        ModelFx mask = TAOTIE.tag(LOST_TAG).unseenByWearer().scale(size).lifetime(ticks).fade(3, 8).key(0, ModelFx.pose().forward(front + 0.7f).frame(0).scale(1.7f)).key(6, ModelFx.pose().forward(front).scale(1f).frame(0), ModelFx.Ease.IN)
                .key(9, ModelFx.pose().frame(2), ModelFx.Ease.OUT);
        for (int t = 16; t < ticks - 8; t += 9) mask = mask.key(t, ModelFx.pose().roll(t % 2 == 0 ? 5 : -5).scale(t % 2 == 0 ? 1.05f : 1f), ModelFx.Ease.IN_OUT);
        ParticleShapes.modelOnHead(sl, mask, one, one.getEyeHeight() - one.getBbHeight(), 0, 0, 0);
        ModelFx out = JAWS.tag(LOST_TAG).scale(1.15f).lifetime(ticks).fade(4, 8).key(0, ModelFx.pose().forward(-0.6f).frame(4)).key(6, ModelFx.pose().forward(-0.26f).frame(3), ModelFx.Ease.OUT_BACK);
        for (int t = 14; t < ticks - 4; t += 12) out = out.key(t, ModelFx.pose().frame(2.3f), ModelFx.Ease.IN).key(t + 4, ModelFx.pose().frame(3.4f), ModelFx.Ease.OUT);
        inView(one, out);
        maw(sl, one.position(), 2.2f * wide(one), 6, 18);
        Later.repeat(sl, 5, ticks - 4, t -> {
            if (one.level() != sl || !one.isAlive()) return false;
            leak(sl, chest(one).subtract(Spells.flatLook(one).scale(one.getBbWidth() * 0.8)), 0.35 * wide(one), 3);               // down their back, not before their eyes
            return true;
        });
        play(sl, one.position(), "loses_itself", 1.2f, 1f);
    }

    /** A bite lent it a taste: its colour winds in through the mouth and glows in the belly. */
    static void taste(LivingEntity one, ServerLevel sl, int rgb) {
        float size = wide(one);
        Vec3 at = mouth(one), belly = one.position().add(0, one.getBbHeight() * 0.5, 0);
        if (!(one instanceof Player)) swirl(sl, at, 1.0 * size, rgb, 235);
        else swirl(sl, belly, 1.1, rgb, 235);
        for (int i = 0; i < 5; i++) {                                                          // it runs together from all sides
            Vec3 start = belly.add(around(sl.getRandom(), 1.25 * size, 0.5 * tall(one) - 0.25 * i)), end = one instanceof Player ? belly : at;
            streak(sl, start, end.subtract(start), rgb, 0.42f * size, 7 + i, 0.7f, 0.3f);
        }
        ParticleShapes.burst(sl, tinted(DROP, 255, rgb).gravity(0.25f), belly.add(one.getLookAngle().scale(one.getBbWidth() * 0.6)), 5, 0.03, 0.12);
        Later.run(sl, 7, () -> {
            if (one.level() != sl || !one.isAlive()) return;
            ring(sl, ROUND_STEAM.color(tint(200, rgb)).width(0.45f).lifetime(14), one.position(), 0.75 * size);
            for (int i = 0; i < 4; i++) ParticleShapes.spawn(sl, tinted(PUFF, 170, rgb).size(0.14f).endSize(0.34f), one.position().add(around(sl.getRandom(), 0.5 * size, one.getBbHeight() * (0.3 + 0.12 * i))), new Vec3(0, 0.03, 0));
        });
        play(sl, at, "taste", 0.7f, 1f);
    }

    // =========================
    // Key 1: Tramp
    // =========================

    /** 0 kick to the knee, 1 sand in the eyes, 2 headbutt. */
    static void dirtyBlow(LivingEntity caster, LivingEntity target, ServerLevel sl, int trick) {
        Vec3 way = toward(caster, chest(target)), flat = way.multiply(1, 0, 1).lengthSqr() < 0.01 ? Spells.flatLook(caster) : way.multiply(1, 0, 1).normalize();
        switch (trick) {
            case 0 -> kick(target, sl, flat);
            case 1 -> sand(caster, target, sl, way);
            default -> headbutt(target, sl, flat);
        }
        play(sl, target.position().add(0, trick == 0 ? 0.5 : target.getEyeHeight(), 0), "dirty_blow_" + Mth.clamp(trick, 0, 2), 1f, 1f);
    }

    private static void kick(LivingEntity target, ServerLevel sl, Vec3 flat) {
        Vec3 knee = target.position().add(0, target.getBbHeight() * 0.26, 0).subtract(flat.scale(target.getBbWidth() * 0.5));
        float size = 1.25f * signSize(target);
        ParticleShapes.modelFacing(sl, BOOT.scale(size).lifetime(12).fade(1, 4).key(0, ModelFx.pose().forward(-1.5f).up(-0.1f).pitch(-34)).key(3, ModelFx.pose().forward(-0.36f * size).up(0).pitch(16), ModelFx.Ease.IN)
                .key(6, ModelFx.pose().forward(-0.42f * size).pitch(10)).key(12, ModelFx.pose().forward(-1.1f).up(-0.1f).pitch(-20), ModelFx.Ease.IN), knee, flat);
        Later.run(sl, 3, () -> {
            struck(sl, knee, 0.95f * size, BONE);
            ParticleShapes.cone(sl, tinted(PUFF, 170, DUST), knee.add(0, -0.2, 0), flat.add(0, 0.25, 0), 80, 8, 0.05, 0.2);
            ParticleShapes.cone(sl, CHIP.color(0xFF8A6A48), knee, flat.scale(-1).add(0, 0.8, 0), 70, 4, 0.1, 0.24);
        });
    }

    private static void sand(LivingEntity caster, LivingEntity target, ServerLevel sl, Vec3 way) {
        Vec3 hand = caster.getEyePosition().add(way.scale(0.9)).add(0, -0.35, 0), eyes = target.getEyePosition(), fly = eyes.subtract(hand);
        double far = Math.max(0.5, fly.length());
        ParticleShapes.cone(sl, tinted(GRAIN, 255, SAND).size(0.055f).gravity(0.1f), hand, fly.add(0, 0.06 * far, 0), 24, 28, far * 0.18, far * 0.32);
        ParticleShapes.cone(sl, tinted(PUFF, 200, SAND).gravity(0.02f).size(0.13f), hand, fly, 16, 10, far * 0.1, far * 0.27);
        Later.run(sl, 3, () -> {
            float size = tall(target);
            Vec3 face = target.getEyePosition().subtract(way.scale(target.getBbWidth() * 0.55 + 0.12));
            for (int i = 0; i < 9; i++) ParticleShapes.spawn(sl, tinted(PUFF, 220, SAND).size(0.16f * size).endSize(0.44f * size).gravity(0.01f).lifetime(28, 16), face.add(SpellFx.jitter(0.26 * size)), SpellFx.jitter(0.02));
            ParticleShapes.cone(sl, tinted(GRAIN, 255, SAND), face, way.scale(-1).add(0, 0.4, 0), 120, 12, 0.06, 0.18);
        });
    }

    private static void headbutt(LivingEntity target, ServerLevel sl, Vec3 flat) {
        float size = signSize(target);
        Vec3 brow = target.position().add(0, target.getEyeHeight(), 0).subtract(flat.scale(target.getBbWidth() * 0.55));
        Later.run(sl, 2, () -> {
            struck(sl, brow, 1.5f * size, 0xFFF0C8);
            ringFacing(sl, ROUND_WAVE.color(tint(190, BONE)).width(0.4f).lifetime(7), brow, flat, 0.75 * size);
        });
        for (int i = 0; i < 3; i++) {                                                          // and then it sees stars
            ModelFx star = BURST.color(tint(240, 0xFFE08A)).scale(0.3f * size).delay(5).lifetime(34).fade(2, 8);
            showOn(sl, target, star.key(0, ModelFx.pose().roll(0)).key(34, ModelFx.pose().roll(476)), over(target, 0.05).add(Vec3.directionFromRotation(0, i * 120).scale(0.42 * wide(target))));
        }
    }

    /** Something hard met something soft: a star of light turned to whoever looks. */
    static void struck(ServerLevel sl, Vec3 at, float size, int rgb) {
        facing(sl, BURST.color(tint(245, rgb)).scale(size).lifetime(7).fade(0, 4).key(0, ModelFx.pose().scale(0.35f).roll(-20)).key(3, ModelFx.pose().scale(1f).roll(8), ModelFx.Ease.OUT).key(7, ModelFx.pose().scale(1.15f)), at);
        ParticleShapes.burst(sl, GLINT.color(tint(255, rgb)), at, 3, 0.05, 0.14);
    }

    /** Two eyes and a grin in a gloom behind the caster; the target knows it is on the menu. */
    static void hungryLook(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        Vec3 way = toward(caster, target.getEyePosition());
        float size = 1.5f * tall(caster);
        ModelFx eyes = EYES.lifetime(38).fade(4, 10).key(0, ModelFx.pose().frame(0).scale(0.7f)).key(6, ModelFx.pose().frame(3).scale(1f), ModelFx.Ease.OUT_BACK).key(24, ModelFx.pose().frame(2.4f), ModelFx.Ease.IN_OUT)
                .key(27, ModelFx.pose().frame(0.4f), ModelFx.Ease.IN).key(30, ModelFx.pose().frame(3), ModelFx.Ease.OUT).key(38, ModelFx.pose().scale(1.12f));
        ParticleShapes.modelFacing(sl, eyes.scale(size), caster.position().add(0, caster.getBbHeight() + 0.62 * tall(caster), 0).subtract(way.multiply(1, 0, 1).scale(0.55)), way);
        inView(target, eyes.scale(0.9f).during(0, 0, ModelFx.pose().forward(3.2f).up(0.35f).yaw(180)).during(0, 20, ModelFx.pose().forward(2.3f), ModelFx.Ease.OUT));
        showOn(sl, target, popping(CUTLERY, 0.8f * signSize(target), 40).delay(6).key(10, ModelFx.pose().roll(-8)).key(18, ModelFx.pose().roll(8), ModelFx.Ease.IN_OUT).key(26, ModelFx.pose().roll(0), ModelFx.Ease.IN_OUT), over(target, 0.5));
        leak(sl, caster.position().add(0, caster.getBbHeight() + 0.5, 0).subtract(way.scale(0.6)), 0.6, 8);
        Later.times(sl, 6, 6, 3, i -> ParticleShapes.spawn(sl, DROP.color(0xC0E8F0F4), caster.position().add(0, caster.getBbHeight() + 0.4, 0).subtract(way.scale(0.5)).add(SpellFx.jitter(0.3)), Vec3.ZERO));
        play(sl, caster.getEyePosition(), "hungry_look", 1f, 1f);
    }

    /** What a place looks like on the skin: its patch, its colour, what flies there. */
    private record Place(ModelFx patch, int rgb, ParticleFx bits) {}

    private static Place place(String to) {
        return switch (to) {
            case "water" -> new Place(middle("patch_water"), 0x4FA0D8, tinted(DROP, 255, 0x8CC8F0).gravity(0.1f));
            case "cold" -> new Place(middle("patch_cold"), 0xBFE4F6, tinted(GRAIN, 255, 0xE8F8FF).gravity(0.05f));
            case "heat" -> new Place(middle("patch_heat"), 0xFF8A3C, SPARK);
            case "dark" -> new Place(middle("patch_dark"), 0x7A5CB0, WISP.size(0.14f).endSize(0.24f));
            default -> new Place(middle("patch_heights"), 0xD8E4C0, tinted(PUFF, 190, 0xF0F6FA).size(0.12f).endSize(0.24f));
        };
    }

    /** To: water, cold, heat, dark, heights; while it gets used to it: what is there gathers on them, and a patch is sewn of it. */
    static void adapt(LivingEntity caster, ServerLevel sl, String to, int ticks) {
        Place place = place(to);
        worn(sl, caster, sways(place.patch, ticks, 0).scale(0.62f).during(0, 0, ModelFx.pose().forward(1.0f).scale(0.15f)).during(0, ticks - 4, ModelFx.pose().forward(0.8f).scale(1f), ModelFx.Ease.OUT), caster.getBbHeight() * 0.66);
        inView(caster, sways(place.patch, ticks, 180).scale(0.3f).during(0, 0, ModelFx.pose().forward(1.2f).right(0.62f).scale(0.15f)).during(0, ticks - 4, ModelFx.pose().forward(1.1f).scale(1f), ModelFx.Ease.OUT));
        Later.repeat(sl, 4, ticks - 8, t -> {
            if (caster.level() != sl || !caster.isAlive()) return false;
            for (int i = 0; i < 2; i++) {
                Vec3 out = around(sl.getRandom(), 1.5, 0.2 + sl.getRandom().nextDouble() * 1.6);
                ParticleShapes.spawn(sl, place.bits, caster.position().add(out), chest(caster).subtract(caster.position()).subtract(out).scale(0.1));
            }
            if (t % 16 == 0) SpellFx.closingRing(sl, caster.position(), 1.4, tint(150, place.rgb), 14, 0);
            return true;
        });
        play(sl, chest(caster), "adapt", 0.7f, 1f);
    }

    /** A patch that hangs in the air and turns a little to and fro, its face where 'yaw' says (180: to whoever holds it). */
    private static ModelFx sways(ModelFx patch, int ticks, float yaw) {
        float low = yaw == 0 ? 0 : -0.42f;
        patch = patch.tag(ADAPT_TAG).lifetime(ticks).fade(6, 2);
        for (int t = 0; t <= ticks; t += 10) {
            int side = t / 10 % 2 == 0 ? 1 : -1;
            patch = patch.key(t, ModelFx.pose().up(low + 0.045f * side).roll(10 * side).yaw(yaw + 14 * side), ModelFx.Ease.IN_OUT);
        }
        return patch;
    }

    /** The patch is slapped on and holds. */
    static void adapted(LivingEntity caster, ServerLevel sl, String to) {
        Place place = place(to);
        ParticleShapes.clearModels(sl, caster, ADAPT_TAG);
        worn(sl, caster, place.patch.scale(0.62f).lifetime(30).fade(0, 8).key(0, ModelFx.pose().forward(0.8f).scale(1f)).key(4, ModelFx.pose().forward(0.19f).scale(1.15f), ModelFx.Ease.IN).key(8, ModelFx.pose().scale(0.95f), ModelFx.Ease.OUT_BACK), caster.getBbHeight() * 0.66);
        inView(caster, place.patch.scale(0.3f).lifetime(16).fade(0, 4).key(0, ModelFx.pose().yaw(180).forward(1.1f).right(0.62f).up(-0.42f)).key(5, ModelFx.pose().forward(0.8f).right(0.2f).up(-0.62f), ModelFx.Ease.IN));
        Later.run(sl, 4, () -> {
            Vec3 at = chest(caster);
            ParticleShapes.burst(sl, place.bits, at.add(caster.getLookAngle().multiply(1, 0, 1).scale(0.45)), 12, 0.06, 0.2);
            ring(sl, ROUND_WAVE.color(tint(220, place.rgb)).width(0.6f).lifetime(12), caster.position(), 1.3);
            swirl(sl, at, 1.0, place.rgb, 200);
        });
        play(sl, chest(caster), "adapted", 0.9f, 1f);
    }

    /** Dirt and leaves fly, and something edible comes to light. An ingredient: a corked jar that glints. */
    static void scrounge(LivingEntity caster, ServerLevel sl, Vec3 at, boolean ingredient) {
        Vec3 back = caster.position().subtract(at).multiply(1, 0, 1), up = (back.lengthSqr() < 0.01 ? Spells.flatLook(caster).scale(-1) : back.normalize()).scale(0.5).add(0, 1, 0);
        ParticleShapes.cone(sl, tinted(PUFF, 200, DUST), at, up, 80, 9, 0.05, 0.16);
        ParticleShapes.cone(sl, CRUMBS.color(0xFF8A7458), at, up, 70, 12, 0.12, 0.32);
        ParticleShapes.cone(sl, HERB, at, up, 80, 5, 0.1, 0.24);
        ParticleShapes.cone(sl, RAG, at, up, 70, 2, 0.1, 0.2);
        RandomSource random = sl.getRandom();
        ModelFx find = (ingredient ? JAR : FINDS[random.nextInt(FINDS.length)]).scale(0.85f).lifetime(26).fade(1, 6)
                .key(0, ModelFx.pose().scale(0.3f).up(-0.2f).roll(-60)).key(7, ModelFx.pose().scale(1f).up(0.95f).forward(-0.3f).roll(20), ModelFx.Ease.OUT)
                .key(17, ModelFx.pose().up(ingredient ? 0.9f : 0.75f).roll(ingredient ? -8 : 60), ModelFx.Ease.IN_OUT).key(26, ModelFx.pose().up(ingredient ? 1.0f : 0.1f).forward(-0.7f).roll(ingredient ? 8 : 200), ModelFx.Ease.IN);
        facing(sl, find, at.add(0, 0.15, 0));
        if (ingredient) Later.times(sl, 7, 4, 4, i -> {
            ParticleShapes.spawn(sl, GLINT.size(0.34f).color(0xFFFFE8A8), at.add(0, 1.1, 0).add(SpellFx.jitter(0.25)));
            if (i == 0) sheen(sl, at, 1.1, 16, 0);
        });
        play(sl, at, ingredient ? "scrounge_ingredient" : "scrounge", 0.9f, 1f);
    }

    /** Three quick bites into something that is not food. */
    static void gnaw(LivingEntity caster, ServerLevel sl) {
        ModelFx jaws = JAWS.lifetime(20).fade(2, 4).key(0, ModelFx.pose().frame(2).scale(0.6f));
        for (int i = 0; i < 3; i++) jaws = jaws.key(3 + i * 5, ModelFx.pose().frame(3.6f).scale(1f).pitch(i % 2 == 0 ? 8 : -8), ModelFx.Ease.OUT).key(6 + i * 5, ModelFx.pose().frame(0).scale(1.05f), ModelFx.Ease.IN);
        worn(sl, caster, jaws.scale(0.5f).during(0, 0, ModelFx.pose().forward(0.62f)), caster.getBbHeight() * 0.68);
        inView(caster, jaws.scale(0.3f).during(0, 0, ModelFx.pose().forward(0.95f).right(0.34f).up(-0.46f).yaw(200)));
        ModelFx boot = BOOT.lifetime(18).fade(1, 1).key(0, ModelFx.pose().scale(1f)).key(5, ModelFx.pose().scale(1f)).key(6, ModelFx.pose().scale(0.8f)).key(10, ModelFx.pose().scale(0.8f)).key(11, ModelFx.pose().scale(0.55f)).key(15, ModelFx.pose().scale(0.5f)).key(18, ModelFx.pose().scale(0.1f));
        worn(sl, caster, boot.scale(0.42f).during(0, 0, ModelFx.pose().forward(1.02f).up(-0.02f).yaw(150).pitch(20)), caster.getBbHeight() * 0.68);
        inView(caster, boot.scale(0.26f).during(0, 0, ModelFx.pose().forward(0.95f).right(0.1f).up(-0.44f).yaw(-60).pitch(20)));
        Later.times(sl, 6, 5, 3, i -> {
            if (caster.level() != sl) return;
            Vec3 at = caster.getEyePosition().add(caster.getLookAngle().scale(0.75)).add(0, -0.4, 0);
            ParticleShapes.burst(sl, RAG, at, 2, 0.03, 0.09);
            ParticleShapes.burst(sl, CRUMBS, at, 4, 0.05, 0.13);
            play(sl, at, "gnaw", 0.7f, 0.92f + 0.08f * i);
        });
    }

    // =========================
    // Key 2: Glutton
    // =========================

    /** Great jaws of light and dark close on it, and what they took flies into the caster's mouth. Every bite of the Pathway uses this. */
    static void bite(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        Vec3 way = toward(caster, chest(target)), at = target.position().add(0, target.getBbHeight() * 0.55, 0);
        snapOn(sl, target, way, 5, 9);
        Later.run(sl, 5, () -> swallowed(sl, at, caster, WINE, 3, 7));
        play(sl, at, "bite", 1f, Mth.clamp(1.15f - 0.12f * wide(target), 0.7f, 1.1f));
    }

    /** What it holds is bitten through: jaws at the hand, sparks and splinters of steel. */
    static void crunch(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        Vec3 way = toward(caster, chest(target)), at = chest(target).add(Spells.rightOf(target).scale(target.getBbWidth() * 0.6)).add(Spells.flatLook(target).scale(target.getBbWidth() * 0.7));
        ParticleShapes.modelFacing(sl, snapping(1.05f * signSize(target), 4, 10), at, way);
        Later.run(sl, 4, () -> {
            struck(sl, at, 1.1f, STEEL);
            ParticleShapes.burst(sl, CHIP.color(0xFF98A4B4), at, 9, 0.12, 0.34);
            ParticleShapes.burst(sl, SPARK, at, 7, 0.08, 0.26);
            ringFacing(sl, ROUND_WAVE.color(tint(170, STEEL)).width(0.3f).lifetime(6), at, way, 0.6);
        });
        play(sl, at, "crunch", 1f, 1f);
    }

    /** The block goes between the teeth. */
    static void crunchBlock(LivingEntity caster, ServerLevel sl, BlockPos pos) {
        Vec3 at = Vec3.atCenterOf(pos), way = toward(caster, at);
        BlockState state = sl.getBlockState(pos);
        ParticleShapes.modelFacing(sl, snapping(1.75f, 4, 9), at.add(0, -0.1, 0), way);
        Later.run(sl, 4, () -> {
            if (!state.isAir()) sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x, at.y, at.z, 28, 0.3, 0.3, 0.3, 0.12);
            ParticleShapes.burst(sl, CHIP, at, 4, 0.1, 0.24);
            ParticleShapes.burst(sl, tinted(PUFF, 150, DUST), at, 6, 0.04, 0.12);
        });
        Later.run(sl, 5, () -> swallowed(sl, at, caster, DUST, 2, 6));
        play(sl, at, "crunch_block", 1f, 0.9f);
    }

    /** Eaten whole: a mouth opens under it, the jaws come up round it like a shark's and go down with it. A licked plate is left. */
    static void finishThePlate(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        float high = target.getBbHeight(), size = Mth.clamp(Math.max(target.getBbWidth() * 2.7f, high * 1.12f), 1.7f, 9f);
        Vec3 at = target.position(), ground = Spells.groundAt(caster, sl, at.add(0, 0.2, 0)), side = Spells.rightOf(caster);
        maw(sl, ground, size * 1.5f, 3, 15);
        // up through the ground, wide open, shut over its head, and down again: the front of the jaws looks up
        ModelFx jaws = JAWS.scale(size).lifetime(17).fade(0, 2).key(0, ModelFx.pose().forward(-1.0f * size).frame(3)).key(3, ModelFx.pose().forward(0.12f * high).frame(4), ModelFx.Ease.OUT).key(6, ModelFx.pose().forward(0.34f * high).frame(0), ModelFx.Ease.IN)
                .key(7, ModelFx.pose().frame(0.4f)).key(9, ModelFx.pose().forward(0.3f * high).frame(0)).key(17, ModelFx.pose().forward(-1.3f * size).frame(0), ModelFx.Ease.IN);
        ParticleShapes.model(sl, jaws, ground.add(0, 0.3 * high, 0), Spells.yawOf(side), -90, 0);
        Later.run(sl, 6, () -> {
            struck(sl, ground.add(0, high * 0.9, 0), size * 0.8f, BONE);
            ParticleShapes.burst(sl, CHIP, ground.add(0, high, 0), 6, 0.1, 0.3);
            leak(sl, ground.add(0, high * 0.6, 0), size * 0.4, 9);
            swallowed(sl, ground.add(0, high * 0.8, 0), caster, WINE, 5, 9);
        });
        Later.run(sl, 13, () -> {
            leak(sl, ground.add(0, 0.2, 0), size * 0.4, 6);
            ParticleShapes.burst(sl, tinted(PUFF, 170, DUST), ground.add(0, 0.2, 0), 8, 0.05, 0.14);
        });
        float turn = Spells.yawOf(caster.position().subtract(ground).multiply(1, 0, 1).add(0, 0, 1.0E-4)) + 180;
        ParticleShapes.model(sl, PLATE.scale(0.8f).delay(19).lifetime(46).fade(1, 12).key(0, ModelFx.pose().up(1.1f).yaw(-60)).key(5, ModelFx.pose().up(0.02f).yaw(0), ModelFx.Ease.IN).key(7, ModelFx.pose().up(0.09f).roll(5), ModelFx.Ease.OUT)
                .key(9, ModelFx.pose().up(0.02f).roll(0), ModelFx.Ease.IN), ground, turn, 0, 0);
        Later.run(sl, 24, () -> {
            ParticleShapes.spawn(sl, GLINT.size(0.4f), ground.add(0, 0.25, 0));
            play(sl, ground, "clean_plate", 0.8f, 1f);
        });
        play(sl, at, "finish_the_plate", 1.3f, Mth.clamp(1.1f - 0.1f * wide(target), 0.7f, 1.05f));
    }

    /** Everything goes in at once: bread, meat, fruit fly into the mouth, crumbs everywhere. */
    static void binge(LivingEntity caster, ServerLevel sl, int ticks) {
        int gap = 3, count = Math.max(1, (ticks - 8) / gap);
        double mouth = caster.getEyeHeight() - 0.14 * tall(caster);
        Later.times(sl, 0, gap, count, i -> {
            if (caster.level() != sl || !caster.isAlive()) return;
            float side = i % 2 == 0 ? 1 : -1, size = 0.66f * tall(caster), front = caster.getBbWidth() * 0.55f;
            ModelFx food = FOOD[i % FOOD.length].lifetime(10).fade(1, 1);
            worn(sl, caster, food.scale(size).key(0, ModelFx.pose().forward(front + 0.35f).right(side * 1.1f).up(-0.95f).scale(0.6f).roll(side * -140))
                    .key(5, ModelFx.pose().forward(front + 0.55f).right(side * 0.55f).up(0.2f).scale(1f).roll(side * -40), ModelFx.Ease.OUT).key(9, ModelFx.pose().forward(front).right(0).up(0).scale(0.4f).roll(0), ModelFx.Ease.IN), mouth);
            if (i % 2 == 0) inView(caster, food.scale(0.26f).key(0, ModelFx.pose().forward(1.0f).right((i % 4 - 1) * 0.85f).up(-0.75f).roll(-120)).key(5, ModelFx.pose().forward(0.95f).right((i % 4 - 1) * 0.42f).up(-0.32f).roll(-40), ModelFx.Ease.OUT)
                    .key(9, ModelFx.pose().forward(0.5f).right(0).up(-0.5f).roll(0), ModelFx.Ease.IN));
            Later.run(sl, 9, () -> {
                Vec3 at = mouth(caster).add(caster.getLookAngle().scale(0.15)).add(0, caster instanceof Player ? -0.2 : 0, 0);
                ParticleShapes.cone(sl, CRUMBS, at, caster.getLookAngle().add(0, 0.2, 0), 110, 5, 0.06, 0.18);
                if (i % 3 == 0) play(sl, at, "binge", 0.8f, 0.9f + 0.02f * i);
            });
        });
    }

    /** Cone of 6 blocks, foul 0 to 5: fronts of stink roll out of the mouth. The more that was foul, the greener, with bubbles and bones in it. */
    static void belch(LivingEntity caster, ServerLevel sl, int foul) {
        Vec3 way = caster.getLookAngle(), from = mouth(caster).add(way.scale(0.35));
        float k = Mth.clamp(foul / 5f, 0, 1);
        int pale = blend(k * 0.8f, 0xD8CBA8, FOUL), deep = blend(k, 0xB09A70, 0x6A7A2C);
        for (int i = 0; i < 5; i++) {
            double far = 1.1 + 1.15 * i;
            ringFacing(sl, ROUND_WAVE.color(tint(210 - 26 * i, pale)).width(0.35f + 0.13f * i).delay(i * 2).lifetime(8), from.add(way.scale(far)), way, 0.3 + 0.46 * far);
        }
        Later.times(sl, 0, 1, 7, t -> {
            if (caster.level() != sl) return;
            ParticleShapes.cone(sl, tinted(PUFF, 210, t % 2 == 0 ? pale : deep).size(0.2f).endSize(0.75f).lifetime(20, 12).gravity(-0.01f).friction(0.9f), from.add(way.scale(0.4)), way, 52, 7 + foul, 0.2, 0.66);
            if (foul > 0) ParticleShapes.cone(sl, BUBBLE.color(tint(230, blend(0.5f, pale, 0xF0FFB0))), from.add(way.scale(0.4)), way, 50, 1 + foul / 2, 0.18, 0.55);
            if (foul == 0) ParticleShapes.cone(sl, CRUMBS, from.add(way.scale(0.3)), way, 50, 2, 0.2, 0.5);
        });
        for (int i = 0; i < foul - 1; i++) {                                                   // what did not agree with them comes along
            Vec3 aside = way.add(SpellFx.jitter(0.42)).normalize();
            ParticleShapes.modelFacing(sl, FINDS[i % 2].scale(0.55f).delay(i).lifetime(18).fade(1, 6).key(0, ModelFx.pose().forward(0.4f).scale(0.4f)).key(12, ModelFx.pose().forward(4.4f).scale(1f).pitch(300).roll(140), ModelFx.Ease.OUT)
                    .key(18, ModelFx.pose().forward(5.0f).up(-0.6f).pitch(400), ModelFx.Ease.IN), from, aside);
        }
        play(sl, from, foul >= 3 ? "belch_foul" : "belch", 1.1f + 0.1f * k, 1f - 0.2f * k);
    }

    /** Between two colours: 0 the first, 1 the second. */
    static int blend(float t, int a, int b) {
        int mixed = 0;
        for (int s = 0; s <= 16; s += 8) mixed |= Math.round(Mth.lerp(t, a >> s & 255, b >> s & 255)) << s;
        return mixed;
    }

    // =========================
    // Key 3: Gourmet
    // =========================

    /** They open the menu; everyone who can be bitten is on it. It is held low, and put away again. */
    static void readTheMenu(LivingEntity caster, ServerLevel sl, int ticks) {
        ParticleShapes.clearModels(sl, caster, MENU_TAG);
        int held = Math.min(ticks, 64);
        ModelFx menu = MENU.tag(MENU_TAG).lifetime(held).fade(2, 6).key(0, ModelFx.pose().frame(0)).key(7, ModelFx.pose().frame(0.2f)).key(14, ModelFx.pose().frame(3), ModelFx.Ease.OUT_BACK).key(held - 9, ModelFx.pose().frame(3)).key(held - 2, ModelFx.pose().frame(0), ModelFx.Ease.IN);
        worn(sl, caster, menu.scale(0.78f).during(0, 0, ModelFx.pose().forward(0.5f).up(-0.5f).yaw(180).pitch(-30)).during(0, 7, ModelFx.pose().forward(0.62f).up(0).pitch(-14), ModelFx.Ease.OUT_BACK), caster.getBbHeight() * 0.7);
        inView(caster, menu.scale(0.42f).during(0, 0, ModelFx.pose().yaw(170).forward(1.0f).right(-0.46f).up(-1.0f).pitch(30)).during(0, 7, ModelFx.pose().up(-0.44f).pitch(18), ModelFx.Ease.OUT)
                .during(held - 9, held, ModelFx.pose().up(-1.1f), ModelFx.Ease.IN));
        Later.run(sl, 12, () -> {
            if (caster.level() != sl) return;
            ring(sl, ROUND_STEAM.color(tint(190, COPPER)).width(0.6f).lifetime(16), caster.position(), 1.4);
            ParticleShapes.burst(sl, GLINT.color(0xFFFFD9A0), chest(caster).add(Spells.flatLook(caster).scale(0.9)), 4, 0.04, 0.12);
        });
        play(sl, chest(caster), "read_the_menu", 0.8f, 1f);
    }

    /** A memory is tasted; where: the place it leads to, or the eater itself. A spoon with every colour in it, and a line of oil that drifts that way. */
    static void memory(LivingEntity caster, ServerLevel sl, Vec3 where) {
        double mouth = caster.getEyeHeight() - 0.14 * tall(caster);
        ModelFx spoon = SPOON.lifetime(24).fade(2, 4);
        worn(sl, caster, spoon.scale(0.6f).key(0, ModelFx.pose().forward(1.25f).up(-0.62f).pitch(8).yaw(180)).key(14, ModelFx.pose().forward(0.62f).up(0).pitch(-6), ModelFx.Ease.IN_OUT).key(18, ModelFx.pose().pitch(-30)).key(24, ModelFx.pose().forward(1.0f).up(-0.3f), ModelFx.Ease.IN), mouth);
        inView(caster, spoon.scale(0.42f).key(0, ModelFx.pose().yaw(168).forward(1.15f).right(0.34f).up(-0.66f)).key(14, ModelFx.pose().forward(0.72f).right(0.12f).up(-0.32f), ModelFx.Ease.IN_OUT).key(19, ModelFx.pose().forward(0.5f).up(-0.42f), ModelFx.Ease.IN)
                .key(24, ModelFx.pose().up(-0.9f)));
        Vec3 from = caster.getEyePosition(), way = where.subtract(from).multiply(1, 0, 1);
        boolean leads = way.lengthSqr() > 9;
        Later.run(sl, 16, () -> {
            if (caster.level() != sl || !caster.isAlive()) return;
            Vec3 at = caster.position();
            sheen(sl, at, 1.8, 22, 0);
            swirl(sl, chest(caster), 1.0, 0x8FD0C8, 220);
            for (int i = 0; i < 3; i++) ParticleShapes.model(sl, CURL.color(tint(150, i == 0 ? 0xD8F0E8 : i == 1 ? 0xE8C8E0 : 0xF0E0B8)).scale(1.1f).delay(i * 4).lifetime(34).fade(8, 14).key(0, ModelFx.pose().scale(0.6f)).key(34, ModelFx.pose().scale(1.1f).up(0.5f)),
                    at.add(Vec3.directionFromRotation(0, caster.getYRot() + 60 + i * 110).scale(0.7)).add(0, 0.5, 0), i * 70, 0, 0);
            if (!leads) return;
            Vec3 go = way.normalize(), start = from.add(go.scale(0.8)).add(0, -0.55, 0);
            for (int i = 0; i < 4; i++) {                                                     // five drops of it swim that way, a film of oil behind them
                Vec3 off = Spells.rightOf(caster).scale((i - 1.5) * 0.28);
                ParticleShapes.modelFacing(sl, SHEEN.scale(0.42f - 0.05f * i).delay(i * 3).lifetime(26).fade(2, 8).spin(6f).key(0, ModelFx.pose().forward(0).up(0).scale(0.4f)).key(8, ModelFx.pose().forward(2.6f).up(0.25f).scale(1f), ModelFx.Ease.OUT)
                        .key(26, ModelFx.pose().forward(10f).up(-0.1f).scale(0.7f), ModelFx.Ease.IN), start.add(off), go);
            }
            Later.times(sl, 4, 3, 4, i -> oily(sl, start.add(go.scale(i * 2.0)), start.add(go.scale(i * 2.0 + 2.6)).add(0, i % 2 == 0 ? 0.15 : -0.1, 0), 0.34f, 16));
        });
        play(sl, from, "memory", 0.8f, 1f);
    }

    /** What a spice looks like: its shaker, the colour of its grains and of its cloud. */
    private record Spice(ModelFx shaker, int grain, int cloud) {}

    private static Spice spice(String name) {
        return switch (name) {
            case "salt" -> new Spice(middle("spice_salt").seeThrough(), 0xFFFFFF, 0xF4F4F0);
            case "pepper" -> new Spice(middle("spice_pepper"), 0x4A4038, 0x8C8074);
            case "ice" -> new Spice(middle("spice_ice").seeThrough(), 0xC8ECFF, 0xCFEAF8);
            case "chili" -> new Spice(middle("spice_chili"), 0xE03A20, 0xE86A40);
            default -> new Spice(middle("spice_vinegar").seeThrough(), 0xD8A83C, 0xE0C878);
        };
    }

    private static ParticleFx grains(String name) {
        ParticleFx grain = tinted(name.equals("vinegar") ? DROP : GRAIN, 255, spice(name).grain);
        return grain.endColor(tint(120, spice(name).grain));
    }

    /** Salt, pepper, ice, chili, vinegar: a pinch is thrown at it, and the shaker empties itself over its head. */
    static void season(LivingEntity caster, LivingEntity target, ServerLevel sl, String spice) {
        Spice it = spice(spice);
        ParticleFx grains = grains(spice);
        Vec3 hand = caster.getEyePosition().add(toward(caster, chest(target)).scale(0.8)).add(0, -0.35, 0), fly = chest(target).subtract(hand);
        double far = Math.max(0.5, fly.length());
        ParticleShapes.cone(sl, grains.gravity(0.1f), hand, fly.add(0, 0.12 * far, 0), 14, 14, far * 0.12, far * 0.19);
        ParticleShapes.cone(sl, tinted(PUFF, 130, it.cloud).size(0.1f).endSize(0.24f), hand, fly, 12, 4, far * 0.08, far * 0.14);
        float size = 0.85f * signSize(target);
        Vec3 up = over(target, 0.72 * size);
        ModelFx shaker = it.shaker.scale(size).lifetime(32).fade(2, 6).key(0, ModelFx.pose().scale(0.3f).roll(0)).key(4, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK).key(8, ModelFx.pose().roll(150), ModelFx.Ease.IN_OUT);
        for (int i = 0; i < 3; i++) shaker = shaker.key(10 + i * 5, ModelFx.pose().up(-0.16f * size).roll(158)).key(13 + i * 5, ModelFx.pose().up(0.05f).roll(146), ModelFx.Ease.OUT);
        showOn(sl, target, shaker, up);
        Later.times(sl, 9, 2, 8, i -> {
            if (target.level() != sl) return;
            Vec3 at = target.position().add(up).add(0, -0.42 * size, 0);
            for (int k = 0; k < 3; k++) ParticleShapes.spawn(sl, grains.gravity(0.5f), at.add(SpellFx.jitter(0.22 * wide(target))), new Vec3(0, -0.08, 0));
        });
        Later.run(sl, 12, () -> {
            if (target.level() != sl) return;
            for (int i = 0; i < 7; i++) ParticleShapes.spawn(sl, tinted(PUFF, 170, it.cloud), chest(target).add(SpellFx.jitter(0.4 * wide(target))), SpellFx.jitter(0.03));
            ring(sl, ROUND_STEAM.color(tint(200, it.cloud)).width(0.5f).lifetime(13), target.position(), 0.85 * wide(target));
        });
        play(sl, chest(target), "season_" + spice, 0.9f, 1f);
    }

    /** Now and then while it lasts: grains fall off it, cold or heat comes off it; pepper: it sneezes. */
    static void seasoned(LivingEntity target, ServerLevel sl, String spice) {
        Spice it = spice(spice);
        float size = wide(target);
        if (spice.equals("pepper")) {
            Vec3 nose = mouth(target).add(target.getLookAngle().scale(0.2));
            ParticleShapes.cone(sl, tinted(PUFF, 210, it.cloud).size(0.12f).endSize(0.4f), nose, target.getLookAngle(), 40, 9, 0.12, 0.4);
            ParticleShapes.cone(sl, grains(spice), nose, target.getLookAngle(), 50, 10, 0.12, 0.4);
            play(sl, nose, "seasoned_pepper", 0.9f, 1f);
            return;
        }
        for (int i = 0; i < 5; i++) {
            Vec3 at = target.position().add(around(sl.getRandom(), 0.45 * size, target.getBbHeight() * (0.35 + 0.13 * i)));
            ParticleShapes.spawn(sl, grains(spice), at, SpellFx.jitter(0.04));
            if (i % 2 == 0) ParticleShapes.spawn(sl, spice.equals("chili") ? SPARK : tinted(PUFF, 140, it.cloud).size(0.12f).endSize(0.3f).gravity(spice.equals("ice") ? 0.02f : -0.02f), at, new Vec3(0, spice.equals("ice") ? -0.02 : 0.03, 0));
        }
    }

    /** Two harms on one body make a third thing: two ribbons wind round it and run together, and then there it is. Steam, fumes, bleed, sleep, turn, plain, friend. */
    static void pairing(LivingEntity caster, LivingEntity target, ServerLevel sl, String what) {
        int[] colors = switch (what) {
            case "steam" -> new int[]{0xFF8A3C, 0x7CC4F0};
            case "fumes" -> new int[]{0xFF8A3C, 0x86C04A};
            case "bleed" -> new int[]{0x86C04A, 0xB02A42};
            case "sleep" -> new int[]{0x8A8CD8, 0xD8CCF4};
            case "turn" -> new int[]{0x5C4A80, 0xF0E8C8};
            case "friend" -> new int[]{0xFFD070, 0xF6A0B0};
            default -> new int[]{COPPER, BONE};
        };
        float size = wide(target), high = tall(target);
        for (int i = 0; i < 2; i++) {
            ParticleShapes.modelOn(sl, HELIX.color(tint(225, colors[i])).unseenByWearer().scale(0.82f * size, 0.86f * high, 0.82f * size).lifetime(17).fade(2, 4).spin(16f).key(0, ModelFx.pose().scale(1.5f).up(-0.3f)).key(12, ModelFx.pose().scale(0.72f).up(0), ModelFx.Ease.IN), target, Vec3.ZERO, i * 180, 0, 0);
            ParticleShapes.modelOn(sl, COMMA.color(tint(235, colors[i])).scale(2.5f * size).lifetime(24).fade(2, 9).spin(16f).key(0, ModelFx.pose().scale(1.35f).forward(0.8f * size)).key(12, ModelFx.pose().scale(1f).forward(0), ModelFx.Ease.OUT_BACK), target, new Vec3(0, 0.07 + 0.01 * i, 0), i * 180, 0, 0);
        }
        Later.run(sl, 12, () -> { if (target.level() == sl) comesOf(target, sl, what, colors, size, high); });
        play(sl, chest(target), "pairing_" + what, 1f, 1f);
    }

    /** What becomes of the pairing. */
    private static void comesOf(LivingEntity target, ServerLevel sl, String what, int[] colors, float size, float high) {
        Vec3 middle = chest(target), feet = target.position();
        ring(sl, ROUND_WAVE.color(tint(220, colors[1])).width(0.6f).lifetime(9), feet, 1.5 * size);
        switch (what) {
            case "steam" -> {
                ParticleShapes.burst(sl, tinted(PUFF, 225, STEAM).size(0.3f * size).endSize(0.95f * size), middle, 22, 0.08, 0.3);
                for (int i = 0; i < 4; i++) ParticleShapes.model(sl, CURL.color(tint(210, STEAM)).scale(1.3f * high).delay(i * 2).lifetime(26).fade(4, 12), feet.add(around(sl.getRandom(), 0.5 * size, 0.6 * high)), i * 60, 0, 0);
            }
            case "fumes" -> {
                ParticleShapes.burst(sl, tinted(PUFF, 220, 0x9CC04A).size(0.26f * size).endSize(0.8f * size), middle, 16, 0.05, 0.2);
                ParticleShapes.burst(sl, tinted(PUFF, 200, 0x5C3A70).size(0.24f * size).endSize(0.7f * size), middle, 8, 0.05, 0.2);
                ParticleShapes.burst(sl, BUBBLE, middle, 10, 0.04, 0.16);
            }
            case "bleed" -> {                                                                 // like wine out of a glass
                for (int i = 0; i < 3; i++) facing(sl, BURST.color(tint(150, WINE)).scale(0.7f * size).delay(i * 2).lifetime(6).fade(0, 4), middle.add(SpellFx.jitter(0.3 * size)));
                ParticleShapes.burst(sl, tinted(DROP, 255, WINE).endColor(tint(200, 0x6A1A2C)), middle, 18, 0.08, 0.24);
                swirl(sl, middle, 1.1 * size, WINE, 240);
            }
            case "sleep" -> {
                Later.times(sl, 0, 5, 4, i -> { if (target.level() == sl) ParticleShapes.spawn(sl, ZZZ, target.position().add(over(target, 0.15)).add(SpellFx.jitter(0.2)), new Vec3(0.03, 0.05, 0)); });
                ParticleShapes.burst(sl, tinted(PUFF, 170, 0xB8A8E8), brow(target), 9, 0.02, 0.08);
            }
            case "turn" -> {
                showOn(sl, target, popping(SPIRAL.color(tint(240, 0xE8DCFF)), 0.9f * signSize(target), 44).during(0, 44, ModelFx.pose().roll(-484)), over(target, 0.6));
                ParticleShapes.burst(sl, WISP, brow(target), 8, 0.03, 0.09);
            }
            case "friend" -> {
                ParticleShapes.burst(sl, HERB, middle, 8, 0.06, 0.2);
                ParticleShapes.burst(sl, NOTE, brow(target), 4, 0.03, 0.09);
                for (int i = 0; i < 3; i++) ParticleShapes.model(sl, CURL.color(tint(170, 0xFFE2A8)).scale(1.1f * high).delay(i * 2).lifetime(28).fade(5, 12), feet.add(around(sl.getRandom(), 0.6 * size, 0.3)), i * 60, 0, 0);
            }
            default -> {
                struck(sl, middle, 1.1f * size, 0xFFE0B0);
                ParticleShapes.burst(sl, HERB, middle, 5, 0.06, 0.18);
            }
        }
    }

    /** What ails the caster goes to someone else, properly served: a covered dish flies over, the cloche lifts, and out it comes. */
    static void sendItBack(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        float size = 0.8f * signSize(target);
        int flight = Mth.clamp((int) (caster.distanceTo(target) * 0.8), 5, 12);
        Vec3 from = caster.getEyePosition().add(toward(caster, chest(target)).scale(1.0)).add(0, -0.5, 0), to = target.position().add(0, target.getBbHeight() * 0.42, 0).add(toward(target, caster.getEyePosition()).multiply(1, 0, 1).normalize().scale(target.getBbWidth() * 0.5 + 0.55));
        Vec3 way = to.subtract(from);
        float far = (float) way.horizontalDistance(), yaw = Spells.yawOf(way);
        for (ModelFx part : new ModelFx[]{PLATTER, CLOCHE}) {
            ModelFx flies = part.scale(size).lifetime(flight + 24).fade(1, 7).key(0, ModelFx.pose().forward(-far).up((float) -way.y).scale(0.5f)).key(flight / 2, ModelFx.pose().forward(-far * 0.46f).up((float) (-way.y * 0.5) + 0.45f).scale(1f).pitch(-8))
                    .key(flight, ModelFx.pose().forward(0).up(0).pitch(0), ModelFx.Ease.OUT).key(flight + 3, ModelFx.pose().up(0));
            if (part == CLOCHE) flies = flies.key(flight + 8, ModelFx.pose().up(0.75f).forward(-0.3f).pitch(-38), ModelFx.Ease.OUT_BACK).key(flight + 24, ModelFx.pose().up(1.0f).pitch(-52));
            ParticleShapes.model(sl, flies, to, yaw, 0, 0);
        }
        Later.run(sl, flight + 4, () -> {
            Vec3 into = target.level() == sl ? chest(target).subtract(to) : way;
            ParticleShapes.cone(sl, tinted(PUFF, 220, FOUL).size(0.22f).endSize(0.6f), to.add(0, 0.2, 0), into.add(0, 0.25, 0), 80, 14, 0.06, 0.22);
            ParticleShapes.cone(sl, tinted(PUFF, 200, 0x6A4A80), to.add(0, 0.2, 0), into, 70, 6, 0.05, 0.18);
            ParticleShapes.cone(sl, BUBBLE, to.add(0, 0.2, 0), into, 90, 9, 0.05, 0.2);
            leak(sl, to.add(0, 0.2, 0), 0.25, 5);
            for (int i = 0; i < 2; i++) ParticleShapes.model(sl, CURL.color(tint(200, i == 0 ? FOUL : 0x8A6AA0)).scale(1.3f * size).delay(i * 3).lifetime(24).fade(3, 10), to.add(0, 0.1, 0), i * 80, 0, 0);
            play(sl, to, "send_it_back_opens", 1f, 1f);
        });
        play(sl, from, "send_it_back", 0.9f, 1f);
    }

    // =========================
    // Key 4: Chef
    // =========================

    private static String standingTag(String what, UUID id) {
        return "td_" + what + "_" + id.toString().substring(0, 8);
    }

    /** The one place whose tag begins so and that stands there, or null. */
    private static Standing standingAt(ServerLevel sl, Vec3 at) {
        for (Standing one : STANDING.values()) if (one.sl == sl && one.at.distanceToSqr(at) < 0.25) return one;
        return null;
    }

    /** Its front to whoever is nearest: usually the one who set it down. */
    private static float frontToward(ServerLevel sl, Vec3 at) {
        ServerPlayer near = null;
        for (ServerPlayer player : sl.players()) if (player.distanceToSqr(at) < 16 * 16 && (near == null || player.distanceToSqr(at) < near.distanceToSqr(at))) near = player;
        return near == null || near.position().subtract(at).horizontalDistanceSqr() < 0.04 ? 0 : Math.round(Spells.yawOf(near.position().subtract(at)) / 45) * 45;
    }

    /** The field kitchen stands there so long: a stove whose front is the old mask, a great pot, a crooked chimney. It comes up out of the ground on its claws. */
    static void stoveBegins(ServerLevel sl, Vec3 at, int ticks, UUID id) {
        Standing stands = new Standing(sl, at, frontToward(sl, at), standingTag("stove", id));
        STANDING.put(id, stands);
        ModelFx rises = STOVE.tag(stands.tag).key(0, ModelFx.pose().up(-2.6f).scale(0.8f).roll(4)).key(10, ModelFx.pose().up(0.18f).scale(1f).roll(-3), ModelFx.Ease.OUT).key(14, ModelFx.pose().up(0).roll(0), ModelFx.Ease.IN);
        stoveStands(sl, stands, rises, Math.min(ticks, REFRESH));
        Later.repeat(sl, REFRESH, ticks, t -> {
            if (STANDING.get(id) != stands) return false;
            if (t == 0 || !sl.isLoaded(BlockPos.containing(at))) return true;
            ParticleShapes.clearModels(sl, at, stands.tag);
            stoveStands(sl, stands, STOVE.tag(stands.tag), Math.min(ticks - t, REFRESH));
            return true;
        });
        ParticleShapes.burst(sl, tinted(PUFF, 210, DUST).size(0.3f).endSize(0.8f), at.add(0, 0.2, 0), 18, 0.08, 0.24);
        Later.run(sl, 14, () -> {
            ring(sl, ROUND_STEAM.color(tint(200, 0xFFC890)).width(0.7f).lifetime(16), at, 1.9);
            ParticleShapes.burst(sl, SPARK, at.add(0, 0.8, 0), 12, 0.05, 0.2);
        });
        play(sl, at, "stove_begins", 1.1f, 1f);
    }

    private static void stoveStands(ServerLevel sl, Standing stands, ModelFx stove, int ticks) {
        int lives = ticks + 12;                                                               // a little into the next one, so it never blinks
        ParticleShapes.model(sl, stove.lifetime(lives), stands.at, stands.yaw, 0, 0);
        ParticleShapes.model(sl, STOVE_FIRE.tag(stands.tag).delay(stove.keys().isEmpty() ? 0 : 12).lifetime(lives - (stove.keys().isEmpty() ? 0 : 12)).fade(stove.keys().isEmpty() ? 0 : 8, 0), stands.at, stands.yaw, 0, 0);
    }

    /** Where something is on the stove: blocks to its right (seen from the front: left), up, and to its front. */
    private static Vec3 onStove(Vec3 at, float yaw, double right, double up, double front) {
        Vec3 out = Vec3.directionFromRotation(0, yaw);
        return at.add(out.scale(front)).add(out.cross(Spells.UP).scale(right)).add(0, up, 0);
    }

    /** Now and then: the pot boils and its lid jumps, smoke from the chimney, sparks behind the teeth. */
    static void stoveWorks(ServerLevel sl, Vec3 at) {
        Standing stands = standingAt(sl, at);
        float yaw = stands == null ? 0 : stands.yaw;
        Vec3 pot = onStove(at, yaw, -POT_SIDE, 1.62, -0.09), chimney = onStove(at, yaw, 0.7, 2.95, -0.33), fire = onStove(at, yaw, 0, 0.5, 0.6);
        ParticleShapes.model(sl, CURL.color(tint(150, STEAM)).scale(0.95f).lifetime(38).fade(9, 15), pot.add(0, -0.05, 0), sl.getRandom().nextFloat() * 360, 0, 0);
        Later.times(sl, 0, 8, 4, i -> {
            ParticleShapes.spawn(sl, tinted(PUFF, 130, STEAM), pot.add(SpellFx.jitter(0.2)), new Vec3(0, 0.045, 0));
            ParticleShapes.spawn(sl, tinted(PUFF, 150, 0x6A6460).size(0.17f).endSize(0.5f).lifetime(34, 14), chimney.add(SpellFx.jitter(0.05)), new Vec3(0.012, 0.06, 0));
            if (i % 2 == 0) ParticleShapes.spawn(sl, SPARK, fire.add(SpellFx.jitter(0.3)), new Vec3(0, 0.03, 0));
            ParticleShapes.spawn(sl, tinted(DROP, 255, 0xC88040), pot.add(SpellFx.jitter(0.18)), new Vec3(0, 0.09, 0).add(SpellFx.jitter(0.03)));
        });
        play(sl, at, "stove_works", 0.45f, 1f);
    }

    /** How far the pot stands from the middle of the stove. */
    private static final double POT_SIDE = 0.35;

    static void stoveEnds(ServerLevel sl, Vec3 at, UUID id) {
        Standing stands = STANDING.remove(id);
        if (stands == null) return;
        ParticleShapes.clearModels(sl, at, stands.tag);
        ParticleShapes.model(sl, STOVE.lifetime(12).fade(0, 3).key(0, ModelFx.pose()).key(3, ModelFx.pose().up(0.12f).roll(3), ModelFx.Ease.OUT).key(12, ModelFx.pose().up(-2.8f).roll(-5).scale(0.85f), ModelFx.Ease.IN), at, stands.yaw, 0, 0);
        dark(sl, at, 1.25, 16, 0);
        ParticleShapes.burst(sl, tinted(PUFF, 210, DUST).size(0.3f).endSize(0.8f), at.add(0, 0.3, 0), 16, 0.06, 0.2);
        ParticleShapes.burst(sl, SPARK, at.add(0, 0.8, 0), 10, 0.05, 0.18);
        play(sl, at, "stove_ends", 1f, 1f);
    }

    /** A dish is ready: it stands in front of the stove under its cloche, the cloche lifts. For good: it shines in every colour. */
    static void cooked(ServerLevel sl, Vec3 at, int rgb, boolean forGood) {
        Standing stands = standingAt(sl, at);
        float yaw = stands == null ? frontToward(sl, at) : stands.yaw;
        Vec3 spot = onStove(at, yaw, 0, 1.2, 1.05);
        float size = 0.85f;
        for (ModelFx part : new ModelFx[]{PLATTER, CLOCHE}) {
            ModelFx rises = part.scale(size).lifetime(46).fade(2, 9).key(0, ModelFx.pose().up(-0.35f).scale(0.6f)).key(6, ModelFx.pose().up(0).scale(1f), ModelFx.Ease.OUT_BACK).key(12, ModelFx.pose().up(0));
            if (part == CLOCHE) rises = rises.lifetime(34).key(19, ModelFx.pose().up(0.72f).right(0.35f).roll(24), ModelFx.Ease.OUT_BACK).key(34, ModelFx.pose().up(1.0f).right(0.6f).roll(38));
            ParticleShapes.model(sl, rises, spot, yaw, 0, 0);
        }
        dishModel(sl, rgb, m -> ParticleShapes.model(sl, m.scale(size * 0.86f).delay(11).lifetime(35).fade(2, 9), spot.add(0, 0.06, 0), yaw, 0, 0));
        Later.run(sl, 13, () -> {
            ParticleShapes.burst(sl, tinted(PUFF, 200, STEAM), spot.add(0, 0.25, 0), 12, 0.04, 0.12);
            ParticleShapes.model(sl, CURL.color(tint(200, blend(0.35f, STEAM, rgb))).scale(0.9f).lifetime(32).fade(4, 14), spot.add(0, 0.2, 0), yaw, 0, 0);
            ParticleShapes.burst(sl, GLINT.color(tint(255, rgb)), spot.add(0, 0.35, 0), 5, 0.05, 0.14);
            swirl(sl, spot.add(0, 0.2, 0), 0.9, rgb, 230);
            if (!forGood) return;
            sheen(sl, at, 3.2, 26, 0);
            facing(sl, SHEEN_RING.color(0xB4FFFFFF).scale(1.5f).lifetime(30).fade(4, 12).spin(3f).pivot(8, 0, 8).key(0, ModelFx.pose().pitch(90).scale(0.3f)).key(10, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK), spot.add(0, 0.3, 0));
        });
        play(sl, spot, forGood ? "cooked_for_good" : "cooked", 1f, 1f);
    }

    /** A dish and its sauce in the colour of what it gives, each placed by 'put'. */
    private static void dishModel(ServerLevel sl, int rgb, java.util.function.Consumer<ModelFx> put) {
        put.accept(DISH);
        put.accept(SAUCE.color(tint(255, rgb)));
    }

    /** How each of the five cuts leans: falling, rising, across, falling the other way, and the last straight down. */
    private static final float[] CUTS = {38, -42, 88, -20, 0};

    /** Cut 0 to 4, one every 6 ticks: a cleaver as long as an arm. The last goes straight through. */
    static void carve(LivingEntity caster, LivingEntity target, ServerLevel sl, int cut) {
        boolean last = cut >= CUTS.length - 1;
        float lean = CUTS[Mth.clamp(cut, 0, CUTS.length - 1)], size = Mth.clamp(signSize(target), 0.9f, 1.7f) * (last ? 1.4f : 1.1f);
        Vec3 at = chest(target), way = toward(caster, at), flat = way.multiply(1, 0, 1).lengthSqr() < 0.01 ? Spells.flatLook(caster) : way.multiply(1, 0, 1).normalize();
        Vec3 grip = at.subtract(flat.scale(1.05 * size + target.getBbWidth() * 0.35)).add(flat.cross(Spells.UP).scale(lean < 0 ? -0.42 : 0.42)).add(0, last ? -0.1 : -0.3, 0);      // beside the line of sight: whoever carves sees what they cut
        float yaw = Spells.yawOf(at.subtract(grip).multiply(1, 0, 1));
        ParticleShapes.model(sl, CLEAVER.scale(size).lifetime(last ? 10 : 8).fade(1, 4).key(0, ModelFx.pose().pitch(last ? -22 : -44)).key(last ? 3 : 2, ModelFx.pose().pitch(last ? -30 : -52), ModelFx.Ease.OUT).key(last ? 5 : 4, ModelFx.pose().pitch(56), ModelFx.Ease.IN).key(last ? 10 : 8, ModelFx.pose().pitch(last ? 62 : 74), ModelFx.Ease.OUT), grip, yaw, 0, lean);
        ParticleShapes.slash(sl, CUT.radius(1.28f * size).width(0.8f * size).arc(150).delay(2).lifetime(last ? 10 : 7).sweep(2), grip, yaw, 0, 90 - lean);
        Later.run(sl, 4, () -> {
            struck(sl, at, (last ? 1.5f : 0.8f) * size, last ? 0xFFE6C0 : STEEL);
            ParticleShapes.burst(sl, GLINT, at, last ? 5 : 2, 0.06, 0.16);
            if (!last) return;
            ring(sl, ROUND_WAVE.color(tint(220, STEEL)).width(0.7f).lifetime(10), target.position(), 1.8 * size);
            ParticleShapes.burst(sl, tinted(PUFF, 180, DUST), target.position().add(0, 0.15, 0), 9, 0.06, 0.18);
            ParticleShapes.burst(sl, CHIP, at, 7, 0.1, 0.3);
        });
        play(sl, at, last ? "carve_last" : "carve", last ? 1.2f : 0.9f, 0.94f + 0.04f * cut);
    }

    /** A shot split in the air: a cross of steel, and its two halves fall. */
    static void carveShot(LivingEntity caster, ServerLevel sl, Vec3 at) {
        Vec3 way = toward(caster, at);
        float yaw = Spells.yawOf(way), pitch = Spells.pitchOf(way);
        for (int i = -1; i <= 1; i += 2) ParticleShapes.slash(sl, CUT.radius(1.0f).width(0.42f).arc(110).lifetime(7).sweep(2).delay(i > 0 ? 1 : 0), at.subtract(way.scale(1.0)), yaw, pitch, 45 * i);
        struck(sl, at, 0.7f, STEEL);
        ParticleShapes.burst(sl, CHIP.color(0xFFB0B8C4), at, 5, 0.06, 0.18);
        play(sl, at, "carve_shot", 0.8f, 1.1f);
    }

    /** Cone of 8 blocks: the pan is tossed, and what was in it leaps out as fire. */
    static void flambe(LivingEntity caster, ServerLevel sl) {
        Vec3 way = caster.getLookAngle(), from = caster.getEyePosition().add(way.scale(0.9)).add(0, -0.42 * tall(caster), 0);
        ModelFx pan = PAN.lifetime(20).fade(1, 5).key(0, ModelFx.pose().pitch(24)).key(4, ModelFx.pose().pitch(-26), ModelFx.Ease.OUT).key(9, ModelFx.pose().pitch(-14)).key(20, ModelFx.pose().pitch(4), ModelFx.Ease.IN_OUT);
        worn(sl, caster, pan.scale(0.8f).during(0, 0, ModelFx.pose().forward(1.15f * wide(caster)).right(0.1f)), caster.getBbHeight() * 0.6);
        inView(caster, pan.scale(0.48f).during(0, 0, ModelFx.pose().forward(1.0f).right(0.42f).up(-0.62f)));
        Vec3 aim = way.scale(8).add(0, 0.42 * tall(caster), 0).normalize();                        // it starts below the eyes and ends where they look
        for (int i = 0; i < 2; i++) {
            ParticleShapes.modelFacing(sl, FLAMES.scale(2.75f - 0.7f * i, 2.1f - 0.3f * i, 2.75f - 0.7f * i).delay(3 + i * 4).lifetime(13).fade(1, 6).key(0, ModelFx.pose().frame(0).scale(0.55f)).key(5, ModelFx.pose().frame(2).scale(1f), ModelFx.Ease.OUT)
                    .key(13, ModelFx.pose().frame(3).forward(0.8f), ModelFx.Ease.IN), from.add(aim.scale(0.4)), aim);
        }
        Later.times(sl, 3, 1, 8, t -> {
            if (caster.level() != sl) return;
            ParticleShapes.cone(sl, FLAME, from.add(aim.scale(0.6)), aim, 44, 6, 0.35, 1.0);
            ParticleShapes.cone(sl, SPARK, from.add(aim.scale(0.6)), aim, 50, 4, 0.3, 1.1);
            if (t > 3) ParticleShapes.cone(sl, tinted(PUFF, 120, 0x5A4C46).size(0.25f).endSize(0.7f), from.add(aim.scale(1.5)), aim, 44, 2, 0.4, 0.8);
        });
        play(sl, from, "flambe", 1.2f, 1f);
    }

    /** How far before its middle a plate of this size hangs: at the chest, or at the head of what goes on four legs. */
    private static float before(LivingEntity eater, float size) {
        return eater.getBbWidth() * (eater.getBbHeight() >= eater.getBbWidth() * 1.9f ? 0.5f : 1.0f) + 0.75f * size + 0.16f;
    }

    /** Three quick bites and the plate is empty; what it gives runs through them in its colour. For good: the old mask looks on. */
    static void dishEaten(LivingEntity eater, ServerLevel sl, int rgb, boolean forGood) {
        float size = 0.52f * tall(eater), held = before(eater, size);
        dishModel(sl, rgb, m -> {
            ModelFx eaten = m.lifetime(23).fade(2, 2).key(0, ModelFx.pose().scale(0.5f)).key(4, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK).key(11, ModelFx.pose().scale(0.94f)).key(16, ModelFx.pose().scale(0.8f)).key(23, ModelFx.pose().scale(0.3f), ModelFx.Ease.IN);
            worn(sl, eater, eaten.scale(size).during(0, 0, ModelFx.pose().forward(held).up(0)).during(16, 23, ModelFx.pose().up(0.3f), ModelFx.Ease.IN), eater.getBbHeight() * 0.58);
            inView(eater, eaten.scale(0.34f).during(0, 0, ModelFx.pose().forward(0.95f).up(-0.52f).pitch(10)).during(16, 23, ModelFx.pose().forward(0.6f).up(-0.46f), ModelFx.Ease.IN));
        });
        ModelFx jaws = JAWS.delay(5).lifetime(19).fade(1, 4).key(0, ModelFx.pose().frame(3).scale(0.6f));          // first the plate is seen, then the teeth
        for (int i = 0; i < 3; i++) jaws = jaws.key(1 + i * 5, ModelFx.pose().frame(4).scale(1f), ModelFx.Ease.OUT).key(4 + i * 5, ModelFx.pose().frame(0), ModelFx.Ease.IN);
        worn(sl, eater, jaws.scale(size * 1.05f).during(0, 0, ModelFx.pose().forward(held - 0.25f).up(0.14f)).during(0, 2, ModelFx.pose().forward(held + 0.02f), ModelFx.Ease.OUT), eater.getBbHeight() * 0.58);
        Later.times(sl, 9, 5, 3, i -> {
            if (eater.level() != sl || !eater.isAlive()) return;
            Vec3 at = eater.position().add(0, eater.getBbHeight() * 0.58, 0).add(Spells.flatLook(eater).scale(held));
            ParticleShapes.burst(sl, CRUMBS, at, 5, 0.05, 0.14);
            swallowed(sl, at.add(0, 0.1, 0), eater, rgb, 2, 4);
        });
        Later.run(sl, 24, () -> {
            if (eater.level() != sl || !eater.isAlive()) return;
            Vec3 feet = eater.position();
            swirl(sl, chest(eater), 1.15 * wide(eater), rgb, 240);
            ring(sl, ROUND_STEAM.color(tint(220, rgb)).width(0.7f).lifetime(18), feet, 1.2 * wide(eater));
            for (int i = 0; i < 3; i++) ParticleShapes.model(sl, CURL.color(tint(190, rgb)).scale(1.15f * tall(eater)).delay(i * 3).lifetime(28).fade(5, 12), feet.add(Vec3.directionFromRotation(0, eater.getYRot() + 60 + 120 * i).scale(0.7 * wide(eater))), i * 50, 0, 0);
            if (!forGood) return;
            sheen(sl, feet, 3.5, 30, 0);
            mask(sl, eater, 0.62f, 46, 2);
            play(sl, feet, "dish_eaten_for_good", 1f, 1f);
        });
        play(sl, chest(eater), "dish_eaten", 0.9f, 1f);
    }

    /** The cook serves it: a covered dish is there before the eater, the cloche comes off with a flourish. What follows is dishEaten. */
    static void serve(LivingEntity caster, LivingEntity eater, ServerLevel sl, int rgb) {
        float size = 0.62f * tall(eater), held = before(eater, 0.52f * tall(eater));
        ModelFx lid = CLOCHE.lifetime(15).fade(0, 6).key(0, ModelFx.pose().up(0).roll(0)).key(3, ModelFx.pose().up(0.05f)).key(9, ModelFx.pose().up(0.85f).roll(34), ModelFx.Ease.OUT_BACK).key(15, ModelFx.pose().up(1.1f).roll(60));
        worn(sl, eater, lid.scale(size).during(0, 0, ModelFx.pose().forward(held)), eater.getBbHeight() * 0.58);
        inView(eater, CLOCHE.scale(0.4f).lifetime(10).fade(0, 4).key(0, ModelFx.pose().forward(0.95f).up(-0.52f).pitch(10)).key(3, ModelFx.pose().up(-0.48f)).key(10, ModelFx.pose().up(-0.2f).right(0.8f).roll(-50), ModelFx.Ease.IN));
        Vec3 at = eater.position().add(0, eater.getBbHeight() * 0.6, 0).add(Spells.flatLook(eater).scale(held));
        ParticleShapes.burst(sl, tinted(PUFF, 170, STEAM).size(0.13f).endSize(0.34f), at, 7, 0.03, 0.1);
        if (caster != eater) {
            Vec3 hand = caster.getEyePosition().add(toward(caster, at).scale(0.7)).add(0, -0.4, 0);
            ParticleShapes.slashBetween(sl, STEAMY.color(tint(210, blend(0.4f, STEAM, rgb))).width(0.4f).sweep(4).lifetime(14), hand, at);
            streak(sl, hand, at.subtract(hand), rgb, 0.7f, 5, 0, 0.6f);
        }
        play(sl, at, "serve", 0.9f, 1f);
    }

    /** A glass turns through the air in a high curve, spilling a little. */
    static void cocktailFlies(LivingEntity caster, ServerLevel sl, Vec3 to, int ticks, int rgb) {
        Vec3 from = caster.getEyePosition().add(caster.getLookAngle().scale(0.8)).add(0, -0.3, 0), way = to.subtract(from);
        float far = (float) way.horizontalDistance(), yaw = far < 0.1f ? caster.getYRot() : Spells.yawOf(way);
        double high = Mth.clamp(far * 0.16, 0.4, 2.6);
        int steps = Mth.clamp(ticks / 2, 3, 12);
        for (ModelFx part : new ModelFx[]{GLASS, DRINK.color(tint(230, rgb))}) {
            ModelFx flies = part.lifetime(ticks).fade(0, 0);
            for (int i = 0; i <= steps; i++) {
                double t = (double) i / steps;
                flies = flies.key((int) Math.round(ticks * t), ModelFx.pose().forward((float) (far * t)).up((float) (way.y * t + high * 4 * t * (1 - t))).pitch((float) (720 * t)).scale(Math.min(1f, 0.6f + 0.8f * (float) t)));
            }
            ParticleShapes.model(sl, flies, from, yaw, 0, 0);
        }
        Vec3 flat = way.multiply(1, 0, 1);
        Later.repeat(sl, 1, ticks, i -> {
            double t = (double) i / ticks;
            Vec3 at = from.add(flat.scale(t)).add(0, way.y * t + high * 4 * t * (1 - t), 0);
            if (i > 0) ParticleShapes.spawn(sl, tinted(DROP, 255, rgb).gravity(0.4f), at, SpellFx.jitter(0.05));
            if (i % 3 == 1) ParticleShapes.spawn(sl, GLINT, at);
            return true;
        });
        play(sl, from, "cocktail_flies", 0.8f, 1f);
    }

    /** The glass breaks: a crown of drink stands up, and a ring of it runs out as far as it reaches. */
    static void cocktailBreaks(ServerLevel sl, Vec3 at, double radius, int rgb) {
        Vec3 low = at.add(0, 0.06, 0);
        ParticleShapes.model(sl, SHARDS.scale(1.2f).lifetime(12).fade(0, 5).key(0, ModelFx.pose().frame(0)).key(12, ModelFx.pose().frame(2).up(-0.25f), ModelFx.Ease.OUT), at.add(0, 0.4, 0), sl.getRandom().nextFloat() * 360, 0, 0);
        ParticleShapes.model(sl, SPLASH.color(tint(225, rgb)).scale((float) radius * 0.62f, (float) Math.min(2.4, radius * 0.4), (float) radius * 0.62f).lifetime(13).fade(0, 5).key(0, ModelFx.pose().frame(0).scale(0.5f)).key(13, ModelFx.pose().frame(3).scale(1f), ModelFx.Ease.OUT), low, sl.getRandom().nextFloat() * 360, 0, 0);
        for (int i = 1; i <= 4; i++) ring(sl, (i == 4 ? ROUND_WAVE : ROUND_STEAM).color(tint(i == 4 ? 235 : 150, rgb)).width(0.5f + 0.1f * i).delay(i * 2).lifetime(i == 4 ? 20 : 8), low, radius * i / 4);
        ParticleShapes.burst(sl, tinted(DROP, 255, rgb), at.add(0, 0.3, 0), 26, 0.14, 0.44);
        ParticleShapes.burst(sl, GLINT, at.add(0, 0.4, 0), 6, 0.08, 0.2);
        for (int i = 0; i < 12; i++) ParticleShapes.spawn(sl, tinted(PUFF, 150, rgb).size(0.3f).endSize(0.9f).lifetime(26, 14), low.add(around(sl.getRandom(), radius * (0.25 + 0.6 * sl.getRandom().nextDouble()), 0.25)), new Vec3(0, 0.025, 0));
        play(sl, at, "cocktail_breaks", 1.1f, 1f);
    }

    /** A plate that smells like real steak: the smell winds out over the ground, further than one would like. */
    static void bait(ServerLevel sl, Vec3 at, int ticks, UUID id) {
        Standing stands = new Standing(sl, at, frontToward(sl, at), standingTag("bait", id));
        STANDING.put(id, stands);
        ParticleShapes.model(sl, BAIT.tag(stands.tag).scale(0.95f).lifetime(ticks + 10).fade(1, 4).key(0, ModelFx.pose().up(1.2f).yaw(-70)).key(6, ModelFx.pose().up(0.01f).yaw(0), ModelFx.Ease.IN).key(8, ModelFx.pose().up(0.1f), ModelFx.Ease.OUT).key(10, ModelFx.pose().up(0.01f), ModelFx.Ease.IN), at, stands.yaw, 0, 0);
        Later.repeat(sl, 10, ticks, t -> {
            if (STANDING.get(id) != stands) return false;
            float turn = sl.getRandom().nextFloat() * 360;
            if (t % 20 == 0) ParticleShapes.model(sl, CURL.tag(stands.tag).color(tint(200, 0xF0D8B0)).scale(0.95f).lifetime(34).fade(8, 14), at.add(0, 0.25, 0), turn, 0, 0);
            Vec3 out = Vec3.directionFromRotation(0, turn), start = at.add(0, 0.5, 0).add(out.scale(0.5));
            ParticleShapes.slashBetween(sl, STEAMY.color(tint(150, 0xE8B890)).width(0.42f).sweep(14).lifetime(26), start, start.add(out.scale(3.2)).add(0, 0.5, 0));
            ParticleShapes.spawn(sl, tinted(PUFF, 120, 0xF0D8B0).size(0.12f).endSize(0.35f), at.add(SpellFx.jitter(0.25)).add(0, 0.3, 0), new Vec3(0, 0.04, 0));
            return true;
        });
        Later.run(sl, 6, () -> ParticleShapes.burst(sl, tinted(PUFF, 150, DUST).size(0.12f).endSize(0.3f), at.add(0, 0.1, 0), 8, 0.05, 0.12));
        play(sl, at, "bait", 0.9f, 1f);
    }

    /** Somebody was faster: a bone with tooth marks is left, and then not even the plate. */
    static void baitGone(ServerLevel sl, Vec3 at, UUID id) {
        Standing stands = STANDING.remove(id);
        if (stands != null) ParticleShapes.clearModels(sl, at, stands.tag);
        ParticleShapes.model(sl, BAIT_EATEN.scale(0.95f).lifetime(44).fade(0, 12).key(0, ModelFx.pose().up(0.01f)).key(3, ModelFx.pose().up(0.16f).yaw(14).roll(6), ModelFx.Ease.OUT).key(6, ModelFx.pose().up(0.01f).roll(0), ModelFx.Ease.IN), at, stands == null ? 0 : stands.yaw, 0, 0);
        ParticleShapes.burst(sl, CRUMBS.color(0xFFB08058), at.add(0, 0.3, 0), 12, 0.08, 0.22);
        ParticleShapes.burst(sl, CHIP, at.add(0, 0.3, 0), 3, 0.08, 0.2);
        play(sl, at, "bait_gone", 0.8f, 1f);
    }
}
