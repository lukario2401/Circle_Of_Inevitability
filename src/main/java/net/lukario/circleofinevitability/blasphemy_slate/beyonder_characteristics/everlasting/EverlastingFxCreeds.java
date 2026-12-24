package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingFx.*;

/**
 * The six creeds of Sequence 0 (EverlastingFxHighest.creed, creedPulse, believes, creedEnds). Six tablets are set down in a ring, each with
 * the creed's relief in the creed's own stone; its words run round the horizon, and wherever somebody stands who can see them something small
 * falls: petals, ash, rain. The models: tools/model_gen/everlasting/creeds.py.
 *
 * A creed lasts a minute and reaches 96 blocks, so nothing fills the field: the banner and what falls are sent to each player for where they
 * stand, every 2 seconds. The tablets are sent anew every 10, for whoever came later.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
final class EverlastingFxCreeds {

    private EverlastingFxCreeds() {}

    /** The colour of its words and of its light. */
    private enum Look {
        PEACE(0xE8F0FF, 0xAFC2F0), EACH(0xFF8E8E, 0xB98CFF), DEVOTION(0xFFD98A, 0xFF9CA8), ASCETICISM(0xE2CFA6, 0xA8906A), DESPAIR(0x9CC4E8, 0x5E73A8), MARTYRDOM(0xFFE2A0, 0xFFA03C);

        final int words, light;

        Look(int words, int light) {
            this.words = words;
            this.light = light;
        }

        static Look of(String id) {
            for (Look look : values()) if (look.name().equalsIgnoreCase(id)) return look;
            return PEACE;
        }
    }

    private static final ParticleFx ASH = ParticleFx.of("fx/everlasting/ash").color(0xFFD8C8A8).endColor(0x00A8906A).size(0.11f).endSize(0.07f).sizeRandom(0.5f).lifetime(60, 24).gravity(0.02f).friction(0.96f).spin(4f).randomRotation();
    private static final ParticleFx CHIP = ParticleFx.of("fx/everlasting/chip").size(0.15f).endSize(0.1f).sizeRandom(0.5f).lifetime(24, 14).gravity(0.7f).friction(0.95f).spin(16f).randomRotation().collide();

    /** Six, on a ring this wide; their size; when each touches the ground (as the sound has it). */
    private static final int TABLETS = 6;
    private static final double RING = 8;
    private static final float SIZE = 1.45f;
    private static final int[] LANDS = {2, 6, 11, 17, 20, 22};
    /** The sound's choir comes in now, and with it the banner. */
    private static final int PROCLAIMED = 22;
    /** Every so many ticks EverlastingCreeds asks for a pulse; so many of them later the tablets are sent anew. */
    private static final int PULSE = 40, ANEW = 5;

    /** The banner round each player: how far away, how high over their eyes, how tall its letters are (blocks), and how fast it goes (degrees a tick). */
    private static final double BANNER_AWAY = 46, BANNER_UP = 9.5;
    private static final int BANNER_PARTS = 5;
    private static final float BANNER_SPIN = 0.09f;

    /** A creed that stands. */
    private static final class Stands {
        final Vec3[] spots = new Vec3[TABLETS];
        int pulses, turn;
    }

    private static final Map<String, Stands> STANDS = new HashMap<>();

    @SubscribeEvent
    public static void onEverlastingFxCreedsServerStops(ServerStoppingEvent event) {
        STANDS.clear();
    }

    private static String nameOf(Vec3 centre, String id) {
        return "ev_creed_" + id + BlockPos.containing(centre).asLong();
    }

    private static ModelFx tablet(String id) { return solid("highest/tablet_" + id); }

    private static ModelFx signOf(String id) { return middle("highest/sign_creed_" + id).unshaded(); }

    // =========================
    // It is proclaimed
    // =========================

    static void creed(ServerLevel sl, LivingEntity caster, String id, double radius, int ticks) {
        Vec3 centre = caster.position();
        Look look = Look.of(id);
        String name = nameOf(centre, id);
        Stands stands = new Stands();
        STANDS.put(name, stands);
        play(sl, centre, "creed", 1.3f, 1f);
        for (int i = 0; i < TABLETS; i++) {
            Vec3 spot = centre.add(Vec3.directionFromRotation(0, looks(i)).scale(RING));
            Vec3 at = stands.spots[i] = Spells.groundAt(caster, sl, spot.add(0, 1, 0));
            int lands = LANDS[i], falls = Math.min(lands, 6);
            ParticleShapes.model(sl, stone(id, look, name + "0").delay(lands - falls).lifetime(ANEW * PULSE + 20 - lands + falls).fade(1, 0).key(0, ModelFx.pose().up(10 * falls / 6f)).key(falls, ModelFx.pose().up(-0.18f), ModelFx.Ease.IN)
                    .key(falls + 3, ModelFx.pose().up(0), ModelFx.Ease.OUT), at, looks(i) + 180, 0, 0);
            Later.run(sl, lands, () -> {
                flatRing(sl, RING_SHOCK_FLAT.color(tint(220, look.light)), at, 2.6, 12, 0);
                for (int n = 0; n < 7; n++) {
                    Vec3 way = Vec3.directionFromRotation(0, n * 51.4f);
                    ParticleShapes.spawn(sl, CHIP.color(tint(255, look.light)).endColor(tint(255, look.light)), at.add(way.scale(1.3)).add(0, 0.2, 0), way.scale(0.12).add(0, 0.24, 0));
                }
            });
        }
        Later.run(sl, PROCLAIMED, () -> {
            if (STANDS.get(name) != stands) return;
            facing(sl, signOf(id).scale(2.6f).lifetime(46).fade(2, 10).aura(tint(90, look.light), 0.08f, 3).key(0, ModelFx.pose().up(-3f).scale(0.2f)).key(9, ModelFx.pose().up(0).scale(1f), ModelFx.Ease.OUT_BACK).key(32, ModelFx.pose().up(0.5f))
                    .key(46, ModelFx.pose().up(5f).scale(1.5f), ModelFx.Ease.IN), centre.add(0, 6.4, 0));
            for (ServerPlayer viewer : sl.players()) {
                if (viewer.distanceToSqr(centre) > (radius + 40) * (radius + 40)) continue;
                EverlastingFxSky.farFronts(viewer, centre, radius, tint(230, look.light), 34, 12, 1.7f);
                EverlastingFxSky.farStanding(viewer, centre, 16, 1.5f, tint(230, look.words), 40, 2);
                EverlastingFxSky.farStanding(viewer, centre, 32, 2f, tint(200, look.light), 44, 9);
                banner(sl, viewer, id, look, true);
            }
        });
    }

    private static float looks(int tablet) { return 30 + tablet * 360f / TABLETS; }

    private static ModelFx stone(String id, Look look, String tag) {
        return tablet(id).tag(tag).scale(SIZE).aura(tint(46, look.light), 0.05f, 3);
    }

    // =========================
    // It holds
    // =========================

    static void creedPulse(ServerLevel sl, Vec3 centre, String id, double radius) {
        Look look = Look.of(id);
        String name = nameOf(centre, id);
        Stands stands = STANDS.get(name);
        if (stands != null && ++stands.pulses % ANEW == 0) {
            int old = stands.turn, now = stands.turn = 1 - old;
            for (int i = 0; i < TABLETS; i++) ParticleShapes.model(sl, stone(id, look, name + now).lifetime(ANEW * PULSE + 20), stands.spots[i], looks(i) + 180, 0, 0);
            Later.run(sl, 2, () -> ParticleShapes.clearModels(sl, centre, name + old));
        }
        fronts(sl, centre, 13, tint(170, look.light), 14, 4, 0.7f);
        scriptRing(sl, centre, RING - 2.2, 0.7f, tint(200, look.words), 44, 0);
        for (ServerPlayer viewer : sl.players()) {
            if (viewer.distanceToSqr(centre) > radius * radius) continue;
            banner(sl, viewer, id, look, false);
            Later.times(sl, 0, 8, PULSE / 8, i -> {
                if (viewer.level() == sl) falls(sl, viewer, look, centre);
            });
        }
    }

    /** Its words, round the whole horizon of one player, and its sign over them in three places. first: they are written there now. */
    private static void banner(ServerLevel sl, ServerPlayer viewer, String id, Look look, boolean first) {
        Vec3 at = viewer.getEyePosition().add(0, BANNER_UP, 0);
        float turned = sl.getGameTime() % 4000 * BANNER_SPIN;                                                                  // once round: each banner is written over the one before it
        SlashFx words = EverlastingFxSky.STANDING.color(tint(first ? 235 : 200, look.words)).radius((float) BANNER_AWAY).endRadius((float) BANNER_AWAY).arc(360f / BANNER_PARTS)
                .width((float) (Math.TAU * BANNER_AWAY / (16 * BANNER_PARTS))).spin(BANNER_SPIN).sweep(first ? 18 : 1).lifetime(first ? 76 : 62);
        for (int i = 0; i < BANNER_PARTS; i++) EverlastingFxSky.farArc(viewer, words, at, turned + i * 360f / BANNER_PARTS, 0);
        for (int i = 0; i < 3; i++) {
            float yaw = 60 + i * 120 + BlockPos.containing(viewer.position()).getX() / 32 * 30;                              // over other hills for others, but it does not jump when they take a step
            Vec3 way = Vec3.directionFromRotation(0, yaw);
            ModelFx sign = signOf(id).scale(5f).lifetime(PULSE + (first ? 0 : 2)).fade(first ? 14 : 1, 1);
            ParticleShapes.modelFor(viewer, first ? sign.key(0, ModelFx.pose().up(-8)).key(18, ModelFx.pose().up(0), ModelFx.Ease.OUT_BACK) : sign.key(0, ModelFx.pose().scale(1.07f)).key(12, ModelFx.pose().scale(1f), ModelFx.Ease.OUT),
                    at.add(way.scale(BANNER_AWAY + 2)).add(0, 7.5, 0), yaw + 180, 0, 0);
        }
    }

    /** What falls (or rises) round whoever believes it, or has to. */
    private static void falls(ServerLevel sl, ServerPlayer viewer, Look look, Vec3 centre) {
        RandomSource random = sl.getRandom();
        for (int i = 0; i < (look == Look.DESPAIR ? 5 : 2); i++) {
            double a = random.nextDouble() * Math.TAU, r = 2.5 + 9 * Math.sqrt(random.nextDouble());
            Vec3 at = viewer.position().add(Math.cos(a) * r, 0, Math.sin(a) * r);
            switch (look) {
                case PEACE -> ParticleShapes.spawnFor(viewer, PETAL.color(0xFFFFFFFF).endColor(0x00C8D4F0).lifetime(70, 20), at.add(0, 4 + random.nextDouble() * 2, 0), SpellFx.jitter(0.05));
                case EACH -> ParticleShapes.spawnFor(viewer, sparkOf(Heaven.MIXED).color(tint(255, i == 0 ? 0xFF8E8E : 0xB98CFF)).size(0.1f).gravity(0), at.add(0, 0.6 + random.nextDouble() * 1.6, 0), Vec3.directionFromRotation(0, viewer.getYRot() + (i == 0 ? 90 : -90)).scale(0.16));
                case DEVOTION -> ParticleShapes.spawnFor(viewer, MOTE.color(tint(255, i == 0 ? 0xFFD98A : 0xFF9CA8)).size(0.13f).lifetime(34, 12), at.add(0, 0.4 + random.nextDouble(), 0), centre.subtract(at).multiply(1, 0, 1).normalize().scale(0.16).add(0, 0.05, 0));
                case ASCETICISM -> ParticleShapes.spawnFor(viewer, ASH, at.add(0, 1 + random.nextDouble() * 3, 0), SpellFx.jitter(0.06));
                case DESPAIR -> ParticleShapes.spawnFor(viewer, sparkOf(Heaven.LEAD).color(0xE09CC4E8).size(0.075f).endSize(0.06f).lifetime(26, 6).gravity(0.4f).friction(1f), at.add(0, 6 + random.nextDouble() * 2, 0), new Vec3(0, -0.2, 0));
                default -> ParticleShapes.spawnFor(viewer, sparkOf(Heaven.GOLD).color(tint(255, i == 0 ? 0xFFE2A0 : 0xFFA03C)).size(0.11f).gravity(-0.06f).lifetime(34, 14), at.add(0, 0.2, 0), new Vec3(0, 0.05, 0));
            }
        }
    }

    // =========================
    // On somebody
    // =========================

    static void believes(ServerLevel sl, LivingEntity who, String id) {
        Look look = Look.of(id);
        float size = 0.62f * signSize(who);
        showOn(sl, who, popping(signOf(id), size, 34).aura(tint(80, look.light), 0.04f, 2), over(who, 0.18 + 0.62 * size));
        showOn(sl, who, RING_THIN.color(tint(210, look.light)).scale(2f * size).lifetime(15).fade(0, 10).key(0, ModelFx.pose().scale(0.3f)).key(15, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), over(who, 0.18 + 0.62 * size));
        flatRing(sl, RING_SCRIPT_FLAT.color(tint(215, look.words)), who.position(), 1.2 * wide(who), 22, 0);
        if (who instanceof ServerPlayer) ParticleShapes.modelOnTurning(sl, signOf(id).firstPersonOnly().scale(0.16f).lifetime(26).fade(2, 8).key(0, ModelFx.pose().forward(1.5f).up(1.3f).yaw(180)).key(6, ModelFx.pose().up(0.72f), ModelFx.Ease.OUT_BACK).key(26, ModelFx.pose().up(0.78f)),
                who, new Vec3(0, who.getEyeHeight(), 0), 0, 0, 0);                                                         // small, at the upper edge of what they see
    }

    // =========================
    // Nobody believes it any more
    // =========================

    static void creedEnds(ServerLevel sl, Vec3 centre, String id) {
        Look look = Look.of(id);
        String name = nameOf(centre, id);
        Stands stands = STANDS.remove(name);
        play(sl, centre, "creed_ends", 1.2f, 1f);
        if (stands == null) return;
        for (int turn = 0; turn < 2; turn++) ParticleShapes.clearModels(sl, centre, name + turn);
        int[] cracks = {0, 4, 8, 11, 6, 2};                                                                                // as the sound has it, and two that nobody hears
        for (int i = 0; i < TABLETS; i++) {
            Vec3 at = stands.spots[i];
            int cracked = cracks[i], side = i % 2 == 0 ? 1 : -1;
            ParticleShapes.model(sl, tablet(id).color(0xFFD0CCDC).scale(SIZE).lifetime(cracked + 30).fade(0, 6).key(cracked, ModelFx.pose().roll(0).pitch(0)).key(cracked + 2, ModelFx.pose().roll(side * 5f).up(-0.1f)).key(cracked + 14, ModelFx.pose().pitch(side * 86f).roll(side * 9f).up(0.3f), ModelFx.Ease.IN)
                    .key(cracked + 17, ModelFx.pose().pitch(side * 82f)).key(cracked + 30, ModelFx.pose().up(-1.2f), ModelFx.Ease.IN), at, looks(i) + 180, 0, 0);
            Later.run(sl, cracked, () -> ParticleShapes.burst(sl, CHIP.color(tint(255, look.light)).endColor(tint(255, look.light)), at.add(0, 2.4, 0), 9, 0.06, 0.26));
            Later.run(sl, cracked + 14, () -> {
                flatRing(sl, RING_THIN_FLAT.color(tint(200, look.light)), at, 2.4, 12, 0);
                ParticleShapes.burst(sl, GLYPHS.color(tint(255, look.words)), at.add(0, 0.6, 0), 7, 0.03, 0.12);
            });
        }
        for (ServerPlayer viewer : sl.players()) {
            if (viewer.distanceToSqr(centre) > 140 * 140) continue;
            RandomSource random = sl.getRandom();
            for (int i = 0; i < 26; i++) {                                                                                 // the banner comes down, letter by letter
                double a = i * Math.TAU / 26 + random.nextDouble() * 0.2;
                EverlastingFxSky.far(viewer, GLYPHS.color(tint(255, i % 2 == 0 ? look.words : look.light)).endColor(tint(0, look.light)).size(1.2f).endSize(0.8f).lifetime(36, 26).gravity(0.12f).friction(0.99f),
                        viewer.getEyePosition().add(Math.cos(a) * BANNER_AWAY, BANNER_UP + random.nextDouble() * 2, Math.sin(a) * BANNER_AWAY), new Vec3(0, 0.05 + random.nextDouble() * 0.15, 0));
            }
        }
    }
}
