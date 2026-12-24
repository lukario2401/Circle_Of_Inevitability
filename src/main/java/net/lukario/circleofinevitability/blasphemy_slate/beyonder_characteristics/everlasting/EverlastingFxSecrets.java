package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.lukario.circleofinevitability.status.Implanted;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingFx.*;

/**
 * The living Secrets of key 5: eight small creatures, one of each gate, that live on their host and grow (EverlastingFxHigher.secret...).
 * The models are drawn by tools/model_gen/everlasting/creatures.py. A creature is sent anew every STAYS ticks and goes on where the one
 * before it is by then, so what it does repeats in STAYS ticks. Its host does not see it before their own eyes, only when it stirs.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
final class EverlastingFxSecrets {

    private EverlastingFxSecrets() {}

    // =========================
    // The creatures (their frames: creatures.py)
    // =========================
    private static final ModelFx TOAD = solid("higher/toad").frames(3).smooth(), MOTH = middle("higher/moth").pivot(8, 6, 8).seeThrough().frames(3).smooth(),
            MOTH_AWAKE = solid("higher/moth_awake").pivot(8, 6, 8).seeThrough().frames(3).smooth(), OWL = solid("higher/owl").pivot(8, 3, 8).frames(3).smooth(),
            MAGPIE = solid("higher/magpie").pivot(8, 1, 8).seeThrough().frames(3).smooth(), BEETLE = solid("higher/beetle").pivot(8, 4, 8).frames(3).smooth(),
            FISH = solid("higher/fish").seeThrough().frames(5).smooth(), LARVA = solid("higher/larva").pivot(8, 6, 8).seeThrough().frames(3).smooth(),
            DOOR = solid("higher/door_small").pivot(8, 7, 8).frames(3).smooth();
    private static final ModelFx SCALES = solid("higher/scales_great").pivot(8, 26, 8).frames(3).smooth(), JAW = solid("higher/jaw_great"), BOOK = solid("higher/book_black").frames(5).smooth();

    /** How large the living one is (blocks a model block); a ripe one is this much larger. */
    private static final float LIVING = 0.66f, RIPE = 1.5f;
    /** A creature is sent anew after so many ticks; a little longer than the seconds in which it is asked for. */
    private static final int STAYS = 80, OVERLAP = 6;
    private static final String TAG = "ev_secret_";

    /** What is shown on a host now: until when, which of its two tags it has, and whether it is ripe. */
    private record Shown(long since, int turn, Implanted.Stage stage) {}

    private static final Map<UUID, Map<String, Shown>> SHOWN = new HashMap<>();

    @SubscribeEvent
    public static void onEverlastingFxSecretsServerStops(ServerStoppingEvent event) {
        SHOWN.clear();
    }

    private static ModelFx creature(Heaven heaven) {
        return switch (heaven.id) {
            case "lead" -> TOAD;
            case "tin" -> MOTH;
            case "bronze" -> OWL;
            case "iron" -> MAGPIE;
            case "mixed" -> BEETLE;
            case "silver" -> FISH;
            case "gold" -> LARVA;
            default -> DOOR;
        };
    }

    /** Frames one after another, 'step' ticks each, round and round for 'ticks'. */
    private static ModelFx loop(ModelFx model, int ticks, int step, float... frames) {
        model = model.key(0, ModelFx.pose().frame(frames[0]));
        for (int i = 1; i * step <= ticks; i++) model = model.key(i * step, ModelFx.pose().frame(frames[i % frames.length]), ModelFx.Ease.IN_OUT);
        return model;
    }

    /** Fish and birds go round: turned about a point beside them, a circle of this radius (blocks) wide, toward where their front looks. */
    private static ModelFx circling(ModelFx model, double radius, float size, float degrees) {
        return model.pivot(model.pivotX() + (float) radius * 16 / size, model.pivotY(), model.pivotZ()).spin(degrees);
    }

    /** What crawls or flutters round a body with its belly to it. */
    private static ModelFx clinging(ModelFx model, double radius, float size, float degrees) {
        return model.pivot(model.pivotX(), model.pivotY(), model.pivotZ() + (float) radius * 16 / size).spin(degrees);
    }

    /** The creature where it lives on this host, for 'ticks'. comes: it has just come into being; acts: it bites or tugs in this moment. */
    private static void lives(ServerLevel sl, LivingEntity host, Heaven heaven, boolean ripe, String tag, int ticks, boolean comes, boolean acts) {
        boolean stands = upright(host);
        float size = LIVING * (ripe ? RIPE : 1) * Mth.clamp(signSize(host), 0.8f, 2.2f);
        double h = host.getBbHeight(), half = host.getBbWidth() * 0.5, skin = stands ? half * 0.6 : half;             // a person is not as deep as they are broad
        ModelFx model = creature(heaven).tag(tag).unseenByWearer().lifetime(ticks).aura(tint(ripe ? 105 : 45, glowOf(heaven)), ripe ? 0.06f : 0.035f, 3);
        double up = h * 0.62, ahead = 0, right = 0;
        float yaw = 0, roll = 0, turns = 0;
        switch (heaven.id) {
            case "lead" -> {                                                                      // squats on the head like a hat that is too heavy, its throat goes
                model = loop(model.scale(size), ticks, 10, 0, 1, 0, 0);
                up = h;
            }
            case "tin" -> {                                                                       // flutters slowly round the breast
                model = clinging(loop(model.scale(size *= 0.72f), ticks, 5, 0, 1.7f), half + 0.16 + 0.1 * size, size, turns = ripe ? 4.5f : 3f);
                up = h * 0.74;
            }
            case "bronze" -> {                                                                    // hovers over the left shoulder and weighs
                model = loop(model.scale(size *= 0.85f), ticks, 20, 0, 1);
                up = h * (stands ? 0.88 : 1.05) + 0.26 * size;
                right = stands ? -half - 0.42 * size : 0;
                yaw = stands ? -14 : 0;
            }
            case "iron" -> {                                                                      // flies round the head
                model = circling(loop(model.scale(size *= 1.05f), ticks, 4, 0, 1, 2, 1), half + 0.42 * size + 0.12, size, turns = ripe ? 9f : 6.75f);
                up = h * (stands ? 0.98 : 1.15);
            }
            case "mixed" -> {                                                                     // crawls round the belly
                model = clinging(loop(model.scale(size *= 0.85f), ticks, 4, 0, 1, 2, 1), skin + 0.08, size, turns = ripe ? 4.5f : 2.25f);
                up = h * 0.5;
            }
            case "silver" -> {                                                                    // swims round the head, against the bird
                model = circling(strokes(model.scale(size), ticks, 20), half + 0.34 * size, size, turns = ripe ? 6.75f : 4.5f);
                up = h * (stands ? 0.86 : 1.05);
                yaw = 180;
            }
            case "gold" -> {                                                                      // climbs on the breast and glows
                model = loop(model.scale(size *= 0.8f), ticks, 10, 0, 1);
                ahead = stands ? skin + 0.05 : 0;
                right = stands ? half * 0.42 : half;
                yaw = stands ? 0 : 90;
                roll = stands ? -16 : 0;
                up = h * 0.56;
            }
            default -> {                                                                          // the door stands before the heart
                model = loop(model.scale(size *= 0.72f), ticks, 20, 0, 1);
                ahead = stands ? skin + 0.12 : 0;
                up = stands ? h * 0.66 : h + 0.45 * size;
            }
        }
        yaw += sl.getGameTime() % 7200 * turns;                                                    // it goes on where the one before it is by now
        ModelFx.Pose place = ModelFx.pose().forward((float) ahead).right((float) right).roll(roll);
        model = model.during(0, 0, place);
        if (heaven == Heaven.TIN || heaven == Heaven.BRONZE || heaven == Heaven.IRON || heaven == Heaven.FORMLESS) {                // they hang in the air
            for (int t = 0; t < ticks; t += 20) model = model.during(t, t + 20, ModelFx.pose().up(t / 20 % 2 == 0 ? 0.09f : 0), ModelFx.Ease.IN_OUT);
        }
        if (comes) model = model.during(0, 0, ModelFx.pose().scale(0.1f)).during(0, 9, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK);
        if (acts) model = model.during(0, 3, ModelFx.pose().scale(1.4f), ModelFx.Ease.OUT).during(3, 10, ModelFx.pose().scale(1f), ModelFx.Ease.IN_OUT);
        ParticleShapes.modelOnTurning(sl, model, host, new Vec3(0, up, 0), yaw, 0, 0);
    }

    /** The five frames of a stroke (4 = 0), again and again. */
    private static ModelFx strokes(ModelFx model, int ticks, int round) {
        for (int t = 0; t < ticks; t += round) model = model.during(t, t, ModelFx.pose().frame(0)).during(t, t + round, ModelFx.pose().frame(4));
        return model;
    }

    /** Shows it, or shows it anew, unless the one that is there still goes on. */
    private static void show(ServerLevel sl, LivingEntity host, Heaven heaven, Implanted.Stage stage, boolean acts) {
        if (stage == Implanted.Stage.SEED) return;
        long now = sl.getGameTime();
        if (SHOWN.size() > 200) SHOWN.values().removeIf(of -> of.values().stream().allMatch(old -> now - old.since > STAYS * 2));
        Map<String, Shown> on = SHOWN.computeIfAbsent(host.getUUID(), id -> new HashMap<>());
        Shown before = on.get(heaven.id);
        long age = before == null ? STAYS * 2 : now - before.since;
        boolean goesOn = before != null && before.stage == stage && age <= STAYS + OVERLAP;
        if (goesOn && (acts ? age < 10 : age < STAYS)) return;
        int turn = before == null ? 0 : 1 - before.turn;
        on.put(heaven.id, new Shown(now, turn, stage));
        lives(sl, host, heaven, stage == Implanted.Stage.RIPE, TAG + heaven.id + turn, STAYS + OVERLAP, !goesOn, acts);
        if (before != null) Later.run(sl, 1, () -> ParticleShapes.clearModels(sl, host, TAG + heaven.id + (1 - turn)));             // when the new one stands in its place
        if (before == null || !acts) play(sl, host.position(), "secret_lives", 0.45f, stage == Implanted.Stage.RIPE ? 0.85f : 1.1f);
    }

    private static void hide(ServerLevel sl, LivingEntity host, Heaven heaven) {
        Map<String, Shown> on = SHOWN.get(host.getUUID());
        if (on != null && on.remove(heaven.id) != null && on.isEmpty()) SHOWN.remove(host.getUUID());
        for (int turn = 0; turn < 2; turn++) ParticleShapes.clearModels(sl, host, TAG + heaven.id + turn);
    }

    static void lives(ServerLevel sl, LivingEntity host, Heaven heaven, Implanted.Stage stage) {
        show(sl, host, heaven, stage, false);
        if (stage == Implanted.Stage.SEED) {                                                          // something turns under the skin
            ParticleShapes.spawn(sl, GLYPHS.color(tint(200, glowOf(heaven))).size(0.07f), brow(host), new Vec3(0, 0.03, 0));
            return;
        }
        if (sl.getRandom().nextInt(stage == Implanted.Stage.RIPE ? 1 : 3) == 0) {
            ParticleShapes.spawn(sl, sparkOf(heaven), chest(host).add(SpellFx.jitter(0.35 * wide(host))), SpellFx.jitter(0.03));
        }
    }

    /** What the host sees of it: it comes up before them, looks, and is gone inside again. */
    private static void stirs(ServerLevel sl, LivingEntity host, Heaven heaven, float size, int ticks) {
        ModelFx seen = loop(creature(heaven).firstPersonOnly().scale(size).lifetime(ticks).fade(3, 5).aura(tint(70, glowOf(heaven)), 0.03f, 3), ticks, 4, 0, 1)
                .during(0, 0, ModelFx.pose().forward(0.9f).up(-0.75f).scale(0.4f).yaw(180)).during(0, 10, ModelFx.pose().forward(1.5f).up(-0.16f).scale(1f), ModelFx.Ease.OUT_BACK)
                .during(ticks - 9, ticks, ModelFx.pose().forward(0.7f).up(-0.8f).scale(0.3f), ModelFx.Ease.IN);
        ParticleShapes.modelOnTurning(sl, seen, host, new Vec3(0, host.getEyeHeight(), 0), 0, 0, 0);
    }

    static void planted(ServerLevel sl, LivingEntity owner, LivingEntity host, Heaven heaven) {
        int rgb = glowOf(heaven), flies = Mth.clamp((int) (owner.distanceTo(host) / 1.3), 6, 16);
        voiceRings(sl, owner, rgb, false);
        wordFlies(sl, owner, host, heaven.rgb, sl.getRandom().nextInt(3), 0.6f * signSize(host), flies);
        written(sl, LINE_WORDS, mouth(owner), chest(host), 0.26f, tint(200, rgb), Math.max(1.2, owner.distanceTo(host) / flies), 5);
        play(sl, owner.position(), "secret_planted", 1f, 1f);
        Later.run(sl, flies, () -> {
            if (host.level() != sl || !host.isAlive()) return;
            float size = 0.62f * signSize(host);
            double out = upright(host) ? 0.75 * wide(host) : 0.3;
            ModelFx curls = loop(creature(heaven).unseenByWearer().scale(size).lifetime(26).fade(1, 3).aura(tint(130, rgb), 0.05f, 3), 26, 3, 0, 1)
                    .during(0, 0, ModelFx.pose().forward((float) out).up(upright(host) ? 0 : 0.7f).scale(0.1f).yaw(-540)).during(0, 11, ModelFx.pose().scale(1f).yaw(0), ModelFx.Ease.OUT_BACK)
                    .during(15, 25, ModelFx.pose().forward(0.1f).up(0).scale(0.12f), ModelFx.Ease.IN);
            ParticleShapes.modelOnTurning(sl, curls, host, new Vec3(0, host.getBbHeight() * (upright(host) ? 0.64 : 0.95), 0), 0, 0, 0);
            stirs(sl, host, heaven, 0.3f, 24);
            ParticleShapes.burst(sl, sparkOf(heaven), chest(host), 5, 0.03, 0.12);
            Later.run(sl, 24, () -> {
                if (host.level() != sl) return;
                flatRing(sl, RING_THIN_FLAT.color(tint(220, rgb)), host.position(), 1.1 * wide(host), 12, 0);
                ParticleShapes.burst(sl, GLYPHS.color(tint(255, rgb)).size(0.07f), chest(host), 4, 0.02, 0.07);
            });
        });
    }

    static void stage(ServerLevel sl, LivingEntity host, Heaven heaven, Implanted.Stage stage) {
        if (stage == Implanted.Stage.SEED) return;
        boolean ripe = stage == Implanted.Stage.RIPE;
        int rgb = glowOf(heaven);
        show(sl, host, heaven, stage, false);
        stirs(sl, host, heaven, ripe ? 0.42f : 0.28f, ripe ? 34 : 26);
        showOn(sl, host, RING_SOUND.color(tint(ripe ? 235 : 170, rgb)).scale((ripe ? 1.9f : 1.2f) * signSize(host)).lifetime(14).fade(1, 8)
                .key(0, ModelFx.pose().scale(0.15f)).key(14, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), chest(host).subtract(host.position()));
        ParticleShapes.burst(sl, sparkOf(heaven), chest(host), ripe ? 12 : 6, 0.05, ripe ? 0.26 : 0.16);
        if (ripe) {
            flatRing(sl, RING_SCRIPT_FLAT.color(tint(230, rgb)), host.position(), 1.7 * wide(host), 22, 0);
            play(sl, host.position(), "secret_ripe", 0.9f, 1f);
        }
    }

    static void acts(ServerLevel sl, LivingEntity host, Heaven heaven) {
        Map<String, Shown> on = SHOWN.get(host.getUUID());
        Shown now = on == null ? null : on.get(heaven.id);
        if (now != null) show(sl, host, heaven, now.stage, true);
        int rgb = glowOf(heaven);
        ParticleShapes.spawn(sl, RIPPLE.color(tint(230, rgb)).endColor(tint(0, rgb)), chest(host).add(SpellFx.jitter(0.15)));
        ParticleShapes.burst(sl, sparkOf(heaven), chest(host), 4, 0.04, 0.17);
        play(sl, host.position(), "secret_acts", 0.6f, 1f);
    }

    static void leaps(ServerLevel sl, Vec3 from, LivingEntity to, Heaven heaven) {
        int rgb = glowOf(heaven), ticks = 12;
        Vec3 goal = chest(to), way = goal.subtract(from).multiply(1, 0, 1);
        float yaw = net.lukario.circleofinevitability.combat.Spells.yawOf(way.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : way), size = 0.8f;
        float far = (float) way.length(), rise = (float) (goal.y - from.y);
        ParticleShapes.model(sl, loop(creature(heaven).scale(size).lifetime(ticks + 4).fade(1, 4).aura(tint(120, rgb), 0.06f, 3), ticks, 3, 0, 1)
                .during(0, 0, ModelFx.pose().scale(0.4f)).during(0, 4, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK).during(0, ticks, ModelFx.pose().forward(far)).during(0, ticks / 2, ModelFx.pose().up(rise * 0.5f + 1.3f), ModelFx.Ease.OUT)
                .during(ticks / 2, ticks, ModelFx.pose().up(rise), ModelFx.Ease.IN).during(ticks, ticks + 4, ModelFx.pose().scale(0.15f), ModelFx.Ease.IN), from, yaw, 0, 0);
        written(sl, LINE_WORDS, from, goal, 0.24f, tint(190, rgb), Math.max(0.6, from.distanceTo(goal) / ticks), 7);
        ParticleShapes.burst(sl, sparkOf(heaven), from, 8, 0.04, 0.18);
        Later.run(sl, ticks, () -> {
            if (to.level() == sl) ParticleShapes.burst(sl, sparkOf(heaven), chest(to), 8, 0.04, 0.2);
        });
        play(sl, from, "secret_leaps", 1f, 1f);
    }

    static void gone(ServerLevel sl, LivingEntity host, Heaven heaven) {
        hide(sl, host, heaven);
        boolean stands = upright(host);
        ModelFx falls = creature(heaven).unseenByWearer().color(0xFF8C889A).scale(LIVING * signSize(host)).lifetime(26).fade(0, 12)                 // grey and light as a husk
                .key(0, ModelFx.pose().forward(stands ? 0.4f * wide(host) : 0).right(0.1f)).key(26, ModelFx.pose().forward(0.8f * wide(host)).up(-0.55f * host.getBbHeight()).roll(115).pitch(50).scale(0.55f), ModelFx.Ease.IN);
        ParticleShapes.modelOnTurning(sl, falls, host, new Vec3(0, host.getBbHeight() * (stands ? 0.62 : 1), 0), 0, 0, 0);
        ParticleShapes.burst(sl, GLYPHS.color(0xFF9A94AC).endColor(0x00504C5E).size(0.07f).gravity(0.06f), chest(host), 6, 0.02, 0.08);
        play(sl, host.position(), "secret_gone", 0.7f, 1f);
    }

    // =========================
    // Their worst
    // =========================

    static void wakes(ServerLevel sl, LivingEntity host, Heaven heaven, float strength) {
        hide(sl, host, heaven);
        float k = (strength >= 0.99f ? 1f : 0.72f) * Mth.clamp((float) Math.sqrt(tall(host)), 0.8f, 2.4f);                       // half woken: smaller
        int rgb = glowOf(heaven);
        ParticleShapes.modelOnTurning(sl, loop(creature(heaven).firstPersonOnly().scale(0.9f).lifetime(12).fade(1, 5).aura(tint(90, rgb), 0.05f, 3), 12, 4, 0, 1)      // the host sees it come at them
                .during(0, 0, ModelFx.pose().forward(3.4f).up(-0.5f).yaw(180).scale(0.4f)).during(0, 12, ModelFx.pose().forward(1.5f).up(-0.1f).scale(1.2f), ModelFx.Ease.IN), host, new Vec3(0, host.getEyeHeight(), 0), 0, 0, 0);
        switch (heaven.id) {
            case "lead" -> crushes(sl, host, k);
            case "tin" -> opensHerWings(sl, host, k);
            case "bronze" -> sentences(sl, host, k);
            case "iron" -> steals(sl, host, k);
            case "mixed" -> cutsUp(sl, host, k);
            case "silver" -> swallows(sl, host, k);
            case "gold" -> rises(sl, host, k);
            default -> opens(sl, host, k);
        }
        play(sl, host.position(), "wakes_" + heaven.id, 1.3f, strength >= 0.99f ? 1f : 1.2f);
    }

    /** The Weight: a toad as large as a cart comes down on it and stays sitting. */
    private static void crushes(ServerLevel sl, LivingEntity host, float k) {
        double h = host.getBbHeight();
        ModelFx toad = TOAD.scale(3.1f * k).lifetime(52).fade(1, 10).aura(tint(60, glowOf(Heaven.LEAD)), 0.08f, 3).unseenByWearer()
                .during(0, 0, ModelFx.pose().up(6f).pitch(-14).frame(0)).during(0, 7, ModelFx.pose().up(0).pitch(0), ModelFx.Ease.IN)
                .during(7, 9, ModelFx.pose().frame(2).scale(1.12f), ModelFx.Ease.OUT).during(9, 14, ModelFx.pose().scale(1f).up(-0.12f), ModelFx.Ease.IN_OUT).during(20, 26, ModelFx.pose().frame(0))
                .during(26, 34, ModelFx.pose().frame(1), ModelFx.Ease.IN_OUT).during(34, 42, ModelFx.pose().frame(0), ModelFx.Ease.IN_OUT).during(42, 52, ModelFx.pose().up(-1.1f).scale(0.8f), ModelFx.Ease.IN);
        ParticleShapes.modelOnTurning(sl, toad, host, new Vec3(0, h * 0.72, 0), 0, 0, 0);
        Later.run(sl, 7, () -> {
            Vec3 at = host.position();
            flatRing(sl, RING_SHOCK_FLAT.color(tint(240, 0xA9B8CC)), at, 4.2 * k, 14, 0);
            flatRing(sl, RING_THIN_FLAT.color(tint(220, 0x6C7686)), at, 5.6 * k, 20, 3);
            scriptRing(sl, at, 2.4 * k, 0.42f, tint(220, 0xB4C2D4), 34, 2);
            for (int i = 0; i < 10; i++) {
                double a = i * Math.TAU / 10;
                Vec3 way = new Vec3(Math.cos(a), 0, Math.sin(a));
                ParticleShapes.spawn(sl, sparkOf(Heaven.LEAD).size(0.14f), at.add(way.scale(1.2 * k)).add(0, 0.2, 0), way.scale(0.16).add(0, 0.28, 0));
            }
        });
    }

    /** The Beloved: the moth opens its wings behind it, as wide as a house door, and the face on them looks at everyone. */
    private static void opensHerWings(ServerLevel sl, LivingEntity host, float k) {
        ModelFx moth = MOTH_AWAKE.scale(3.2f * k).lifetime(66).fade(3, 14).aura(tint(70, 0xFFC6DA), 0.05f, 3)
                .key(0, ModelFx.pose().forward(-0.75f * wide(host)).frame(2).scale(0.3f).up(-0.6f)).key(10, ModelFx.pose().scale(0.9f).up(0), ModelFx.Ease.OUT).key(17, ModelFx.pose().frame(0).scale(1f), ModelFx.Ease.OUT_BACK)
                .key(28, ModelFx.pose().frame(0.7f), ModelFx.Ease.IN_OUT).key(38, ModelFx.pose().frame(0), ModelFx.Ease.IN_OUT).key(50, ModelFx.pose().frame(0.4f), ModelFx.Ease.IN_OUT).key(66, ModelFx.pose().frame(2).up(1.4f).scale(0.7f), ModelFx.Ease.IN);
        showOn(sl, host, moth, new Vec3(0, host.getBbHeight() * 0.86, 0));
        ParticleShapes.modelOn(sl, BLOSSOM.scale(1.7f * k).lifetime(60).fade(2, 16).spin(1.2f).key(0, ModelFx.pose().frame(0.4f).scale(0.2f)).key(18, ModelFx.pose().frame(3).scale(1f), ModelFx.Ease.OUT), host, new Vec3(0, 0.03, 0), 0, 0, 0);
        Later.times(sl, 12, 5, 6, i -> {
            Vec3 at = host.position().add(SpellFx.jitter(1.6 * k)).add(0, 2.4 * k, 0);
            for (int n = 0; n < 3; n++) ParticleShapes.spawn(sl, PETAL, at.add(SpellFx.jitter(0.8)), SpellFx.jitter(0.05).add(0, 0.02, 0));
        });
        Later.run(sl, 16, () -> flatRing(sl, RING_SOUND_FLAT.color(tint(230, 0xFFC6DA)), host.position(), 4 * k, 18, 0));
    }

    /** The Judge: great scales hang over it, the owl on their beam; they tip, and the sentence falls. */
    private static void sentences(ServerLevel sl, LivingEntity host, float k) {
        double h = host.getBbHeight();
        float over = (float) (h + 1.15 * k);
        ModelFx scales = SCALES.scale(1.35f * k).lifetime(58).fade(3, 12).aura(tint(60, 0xFFC27A), 0.05f, 3)
                .key(0, ModelFx.pose().up(1.6f).frame(0)).key(9, ModelFx.pose().up(0), ModelFx.Ease.OUT).key(14, ModelFx.pose().frame(2), ModelFx.Ease.IN_OUT).key(20, ModelFx.pose().frame(0)).key(24, ModelFx.pose().frame(1), ModelFx.Ease.IN)
                .key(28, ModelFx.pose().frame(0.7f)).key(32, ModelFx.pose().frame(1));
        ModelFx judge = OWL.scale(1.35f * k).lifetime(58).fade(3, 12).aura(tint(70, 0xFFC27A), 0.05f, 3)
                .key(0, ModelFx.pose().up(2.6f).frame(2)).key(9, ModelFx.pose().up(0.62f * k), ModelFx.Ease.OUT).key(13, ModelFx.pose().frame(0), ModelFx.Ease.OUT).key(19, ModelFx.pose().frame(1), ModelFx.Ease.IN_OUT)
                .key(24, ModelFx.pose().frame(2), ModelFx.Ease.OUT_BACK).key(46, ModelFx.pose()).key(58, ModelFx.pose().up(2.2f), ModelFx.Ease.IN);
        for (ModelFx model : new ModelFx[]{scales, judge}) showOn(sl, host, model, new Vec3(0, over, 0));
        Later.run(sl, 24, () -> {
            Vec3 at = host.position(), top = at.add(0, over + 1.2 * k, 0);
            for (int i = 0; i < 3; i++) {
                Vec3 side = SpellFx.jitter(0.5 * k).multiply(1, 0, 1);
                ParticleShapes.slashBetween(sl, LINE_THUNDER.color(i == 0 ? 0xFFFFF1D0 : 0xF0FFC27A).width(i == 0 ? 1.1f * k : 0.6f).delay(i * 2).lifetime(11).sweep(2), top.add(side.scale(1.5)), at.add(side));
            }
            flatRing(sl, RING_SHOCK_FLAT.color(tint(240, 0xFFC27A)), at, 3.6 * k, 14, 1);
            showOn(sl, host, VERDICT.color(tint(240, 0xFFC27A)).scale(1.5f * k).lifetime(26).fade(1, 12).key(0, ModelFx.pose().scale(2f).roll(30)).key(5, ModelFx.pose().scale(1f).roll(0), ModelFx.Ease.IN), new Vec3(0, h * 0.6, 0));
            ParticleShapes.burst(sl, sparkOf(Heaven.BRONZE).size(0.16f), at.add(0, h * 0.5, 0), 14, 0.1, 0.4);
        });
    }

    /** The Thief of Words: a magpie as wide as a cart flies through its head and out in front, and carries off what it wanted to say. */
    private static void steals(ServerLevel sl, LivingEntity host, float k) {
        Vec3 offset = new Vec3(0, host.getBbHeight() * 0.86, 0);
        for (int i = 0; i < 4; i++) {                                                         // the great one, and three that follow it
            float size = (i == 0 ? 2.5f : 0.75f) * k, side = i == 0 ? 0 : (i - 2) * 1.1f + 0.3f;
            int ticks = 26;
            ModelFx bird = loop(MAGPIE.scale(size).delay(i * 3).lifetime(ticks).fade(3, 6).aura(tint(70, 0xB8F0FF), 0.05f, 3), ticks, i == 0 ? 4 : 3, 0, 1, 2, 1)
                    .during(0, 0, ModelFx.pose().forward(-5.5f).up(2.2f).right(-side).pitch(22)).during(0, 9, ModelFx.pose().forward(-0.2f).up(0).right(side * 0.3f), ModelFx.Ease.IN)
                    .during(9, 12, ModelFx.pose().pitch(-24)).during(9, ticks, ModelFx.pose().forward(8f).up(5f).right(side * 2 + 1.4f).roll(-16), ModelFx.Ease.OUT);
            ParticleShapes.modelOnTurning(sl, i == 0 ? bird : bird.noAura(), host, offset, 0, 0, 0);
        }
        Vec3 way = Vec3.directionFromRotation(0, host.yBodyRot);
        Later.run(sl, 9, () -> {
            Vec3 at = host.position().add(offset);
            written(sl, LINE_QUICK, at, at.add(way.scale(5)).add(0, 3, 0), 0.6f, tint(240, 0xB8F0FF), 1.0, 9);
            for (int i = 0; i < 3; i++) written(sl, LINE_WORDS, at, at.add(way.scale(3.5 + i)).add(SpellFx.jitter(0.9)).add(0, 1.6 + i * 0.5, 0), 0.26f, tint(230, i == 0 ? VOICE : 0x9FD0E0), 0.6, 9);     // its words, drawn out of it
            ParticleShapes.cone(sl, GLYPHS.color(0xFFE3F7FD).size(0.13f), at, way.add(0, 0.5, 0), 34, 16, 0.15, 0.55);
            showOn(sl, host, RING_SOUND.color(tint(230, 0xB8F0FF)).scale(2.4f * k).lifetime(12).fade(0, 8).key(0, ModelFx.pose().scale(0.2f)).key(12, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), offset);
        });
    }

    /** The Butcher: jaws as tall as it is close from both sides, twice. */
    private static void cutsUp(ServerLevel sl, LivingEntity host, float k) {
        float size = Math.max(1f, host.getBbHeight() / 2f * 1.4f), w = Math.max(0.55f, host.getBbWidth() * 0.62f);
        for (int side = -1; side <= 1; side += 2) {
            ModelFx jaw = JAW.scale(size).lifetime(34).fade(2, 8).aura(tint(70, 0xFF7A5C), 0.05f, 3);
            jaw = jaw.key(0, ModelFx.pose().right(side * (w + 1.6f)).up(-0.9f).roll(side * 34)).key(7, ModelFx.pose().right(side * (w + 0.55f)).up(-0.1f).roll(side * 20), ModelFx.Ease.OUT)
                    .key(10, ModelFx.pose().right(side * w * 0.55f).roll(side * -6), ModelFx.Ease.IN).key(15, ModelFx.pose().right(side * (w + 0.4f)).roll(side * 24), ModelFx.Ease.OUT)
                    .key(18, ModelFx.pose().right(side * w * 0.5f).roll(side * -8), ModelFx.Ease.IN).key(24, ModelFx.pose()).key(34, ModelFx.pose().up(-1.4f).roll(side * 14), ModelFx.Ease.IN);
            showOn(sl, host, side > 0 ? jaw : jaw.mirrored(), Vec3.ZERO);
        }
        flatRing(sl, RING_VOID_FLAT.color(tint(230, 0xB4483C)), host.position(), 2.6 * k, 30, 0);
        for (int bite = 0; bite < 2; bite++) {
            int one = bite;
            Later.run(sl, bite == 0 ? 10 : 18, () -> {
                Vec3 at = chest(host), look = Vec3.directionFromRotation(0, sl.getRandom().nextFloat() * 360), side = look.scale(1.5 * wide(host));
                double rise = (one == 0 ? 0.7 : -0.7) * tall(host);
                ParticleShapes.slashBetween(sl, LINE_INK.color(0xF0E0483A).width(0.7f * k).lifetime(12).sweep(2), at.add(side).add(0, rise, 0), at.subtract(side).add(0, -rise, 0));
                ParticleShapes.slashBetween(sl, THREAD.color(0xF0FFE0C0).width(0.09f).lifetime(7), at.add(side).add(0, rise, 0), at.subtract(side).add(0, -rise, 0));
                ParticleShapes.burst(sl, sparkOf(Heaven.MIXED).size(0.13f), at, 12, 0.1, 0.4);
                ParticleShapes.burst(sl, INK_DROP, at, 8, 0.08, 0.24);
            });
        }
    }

    /** The Dreamer: a fish of silver, long as a boat, swims round it, rises and takes it head first; what is left is a shut moon. */
    private static void swallows(ServerLevel sl, LivingEntity host, float k) {
        double h = host.getBbHeight();
        float size = 2.5f * k, spin = 13f;
        int round = 30;
        ModelFx swims = circling(strokes(FISH.scale(size).lifetime(round).fade(3, 5).aura(tint(60, 0xC9DCFF), 0.06f, 3), round, 10), host.getBbWidth() * 0.5 + 1.25 * k, size, spin)
                .during(0, 0, ModelFx.pose().up((float) (-0.45 * h))).during(0, round, ModelFx.pose().up((float) (0.55 * h)), ModelFx.Ease.IN_OUT);
        ParticleShapes.modelOnTurning(sl, swims, host, new Vec3(0, h * 0.55, 0), 0, 0, 0);
        int dives = 18;
        ModelFx eats = strokes(FISH.scale(size * 1.25f).delay(round - 5).lifetime(dives).fade(4, 7).aura(tint(70, 0xC9DCFF), 0.06f, 3), dives, 6)
                .during(0, 0, ModelFx.pose().forward(1.9f * k).up(1.5f * k).pitch(-52).yaw(180)).during(0, 7, ModelFx.pose().forward(0.35f * k).up(2.1f * k).pitch(20), ModelFx.Ease.OUT)
                .during(7, dives, ModelFx.pose().forward(-0.1f).up(-0.2f).pitch(84), ModelFx.Ease.IN);
        ParticleShapes.modelOnTurning(sl, eats, host, new Vec3(0, h * 0.7, 0), 0, 0, 0);
        Later.times(sl, 0, 4, 8, i -> {
            double a = Math.toRadians(i * 4 * spin + host.yBodyRot);
            ParticleShapes.spawn(sl, sparkOf(Heaven.SILVER).size(0.12f), host.position().add(Math.cos(a) * 1.2 * k, 0.3 + i * 0.2, Math.sin(a) * 1.2 * k), new Vec3(0, 0.02, 0));
        });
        Later.run(sl, round + 11, () -> {
            showOn(sl, host, LID.color(0xFFDCE6F5).scale(1.7f * k).lifetime(44).fade(3, 16).key(0, ModelFx.pose().up(0.7f).scale(0.5f)).key(10, ModelFx.pose().up(0.1f).scale(1f), ModelFx.Ease.OUT_BACK).key(44, ModelFx.pose().up(-0.15f)), new Vec3(0, h + 0.55, 0));
            flatRing(sl, RING_SOUND_FLAT.color(tint(225, 0xC9DCFF)), host.position(), 3.4 * k, 26, 0);
            flatRing(sl, RING_THIN_FLAT.color(tint(200, 0xDCE6F5)), host.position(), 2.2 * k, 26, 6);
            ParticleShapes.burst(sl, sparkOf(Heaven.SILVER).size(0.12f), host.position().add(0, h, 0), 14, 0.02, 0.12);
        });
    }

    /** The Second Sun: the larva swells until it is only light, and a sun stands where the host stood. */
    private static void rises(ServerLevel sl, LivingEntity host, float k) {
        Vec3 offset = new Vec3(0, host.getBbHeight() * 0.62, 0);
        ParticleShapes.modelOnTurning(sl, loop(LARVA.scale(0.9f * k).lifetime(13).fade(0, 2).aura(0xB0FFE08A, 0.12f, 4), 13, 3, 0, 1)
                .during(0, 0, ModelFx.pose().forward(0.45f * wide(host)).scale(0.7f)).during(0, 12, ModelFx.pose().scale(2.6f).up(0.4f), ModelFx.Ease.IN), host, offset, 0, 0, 0);
        for (int i = 0; i < 8; i++) {
            Vec3 way = Vec3.directionFromRotation(-18 + i % 3 * 24, i * 45 + 12), at = host.position().add(offset);
            ParticleShapes.slashBetween(sl, THREAD.color(tint(235, 0xFFE08A)).width(0.12f * k).taper(SlashFx.Taper.COMET).delay(4 + i % 3 * 2).lifetime(12).sweep(4), at, at.add(way.scale(3.2 * k)));
        }
        Later.run(sl, 12, () -> {
            Vec3 at = host.position().add(offset);
            sun(sl, at, 2.3f * k, 26);
            flatRing(sl, RING_THIN_FLAT.color(0xF0FFE08A), host.position(), 5, 14, 0);
            flatRing(sl, RING_SHOCK_FLAT.color(0xF0FFC94A), host.position(), 5, 18, 3);
            scriptRing(sl, host.position(), 3.2, 0.5f, tint(230, 0xFFE9A0), 24, 3);
            ParticleShapes.burst(sl, sparkOf(Heaven.GOLD).size(0.16f), at, 26, 0.12, 0.5);
        });
    }

    /** The Door: it was never tiny. It stands behind the host, opens, something looks out, and what is loose in the host goes in. */
    private static void opens(ServerLevel sl, LivingEntity host, float k) {
        float size = 3.8f * k * (float) Math.max(1, host.getBbHeight() / 2.6);
        ModelFx door = DOOR.pivot(8, 0, 8).scale(size).lifetime(62).fade(2, 6).aura(tint(60, LILAC), 0.05f, 3)
                .key(0, ModelFx.pose().forward(-0.95f - 0.2f * k).frame(0).scale(0.12f)).key(12, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK).key(16, ModelFx.pose()).key(30, ModelFx.pose().frame(2), ModelFx.Ease.IN_OUT)
                .key(46, ModelFx.pose().frame(1.7f)).key(51, ModelFx.pose().frame(0), ModelFx.Ease.IN).key(62, ModelFx.pose().scale(0.5f).up(0.4f), ModelFx.Ease.IN);
        showOn(sl, host, door, new Vec3(0, 0.05, 0));
        flatRing(sl, RING_VOID_FLAT, host.position(), 3.6 * k, 34, 4);
        Later.times(sl, 18, 4, 7, i -> {
            Vec3 at = chest(host);
            for (int n = 0; n < 3; n++) {                                                     // light, and the sound of it, bends in
                Vec3 from = at.add(Vec3.directionFromRotation(sl.getRandom().nextFloat() * 70 - 50, sl.getRandom().nextFloat() * 360).scale(3.4 * k));
                ParticleShapes.slashBetween(sl, (n == 0 ? LINE_WORDS.width(0.3f) : THREAD.width(0.06f)).color(tint(220, n == 1 ? 0xFFFFFF : LILAC)).lifetime(9).sweep(5), from, at.add(from.subtract(at).scale(0.12)));
            }
        });
        Later.run(sl, 51, () -> {                                                             // it slams
            Vec3 at = host.position().add(0, host.getBbHeight() * 0.7, 0);
            showOn(sl, host, RING_VOID.scale(1f).lifetime(14).fade(0, 9).key(0, ModelFx.pose().scale(0.6f)).key(14, ModelFx.pose().scale(5.5f * k), ModelFx.Ease.OUT), at.subtract(host.position()));
            ParticleShapes.burst(sl, sparkOf(Heaven.FORMLESS).size(0.15f), at, 18, 0.1, 0.42);
            scriptRing(sl, host.position(), 3.4 * k, 0.55f, tint(225, 0xEDE6FF), 22, 0);
        });
    }

    // =========================
    // Sharing, and the rest of key 5
    // =========================

    static void share(ServerLevel sl, LivingEntity from, LivingEntity friend) {
        Vec3 one = from.getEyePosition().add(0, 0.12, 0), other = friend.getEyePosition().add(0, 0.12, 0);
        double speed = Math.max(0.8, one.distanceTo(other) / 9);
        for (int i = 0; i < 3; i++) {                                                         // there, back, and there again
            int turn = i;
            Later.run(sl, i * 9, () -> {
                Vec3 a = from.getEyePosition().add(0, 0.12, 0), b = friend.getEyePosition().add(0, 0.12, 0);
                written(sl, LINE_WORDS, turn == 1 ? b : a, turn == 1 ? a : b, 0.3f, tint(240, turn == 1 ? LILAC : VOICE), speed, 9);
                ParticleShapes.slashBetween(sl, THREAD.color(tint(150, PATHWAY)).width(0.05f).lifetime(16).sweep(3), a, b);
            });
        }
        for (LivingEntity who : new LivingEntity[]{from, friend}) {
            int wait = who == from ? 0 : 9;
            ParticleShapes.modelOn(sl, CROWN_LIGHT.unseenByWearer().scale(0.98f * tall(who)).delay(wait).lifetime(44).fade(3, 14).spin(who == from ? 5f : -5f).key(0, ModelFx.pose().scale(2.2f)).key(10, ModelFx.pose().scale(1f), ModelFx.Ease.OUT),
                    who, new Vec3(0, who.getBbHeight() * 0.95, 0), 0, 0, 0);
        }
        for (int i = 0; i < 7; i++) {                                                         // the seven gates, one little light each, round the friend
            Heaven heaven = Heaven.all().get(i);
            ParticleShapes.modelOn(sl, orbiting(emblem(heaven).unseenByWearer().scale(0.24f).aura(tint(80, glowOf(heaven)), 0.03f, 2).delay(12 + i).lifetime(38).fade(3, 6).spin(8f), 0.95 * wide(friend), i * 360.0 / 7, 300, 38, 0, 0)
                    .during(24, 38, ModelFx.pose().scale(0.2f), ModelFx.Ease.IN), friend, new Vec3(0, friend.getBbHeight() * 0.9, 0), 0, 0, 0);
        }
        play(sl, friend.position(), "share", 0.9f, 1f);
    }

    private static final ModelFx CROWN_LIGHT = lying("halo_4").color(tint(230, VOICE));

    static void blackBook(ServerLevel sl, LivingEntity reader) {
        ModelFx book = BOOK.lifetime(54).fade(3, 7).aura(tint(70, RED_SCRIPT), 0.03f, 3)
                .key(0, ModelFx.pose().frame(0).yaw(110).scale(0.3f)).key(9, ModelFx.pose().yaw(180).scale(1f), ModelFx.Ease.OUT_BACK).key(17, ModelFx.pose().frame(4), ModelFx.Ease.IN_OUT)
                .key(39, ModelFx.pose()).key(44, ModelFx.pose().frame(0), ModelFx.Ease.IN).key(54, ModelFx.pose().scale(0.4f).yaw(230), ModelFx.Ease.IN);
        Vec3 eye = new Vec3(0, reader.getEyeHeight() - 0.12, 0);
        float ahead = 0.62f * wide(reader) + 0.2f;
        ParticleShapes.modelOnTurning(sl, book.unseenByWearer().scale(0.62f * signSize(reader)).during(0, 0, ModelFx.pose().forward(ahead)).during(9, 45, ModelFx.pose().up(0.08f)), reader, eye, 0, 0, 0);
        ParticleShapes.modelOnTurning(sl, book.firstPersonOnly().scale(0.5f).during(0, 0, ModelFx.pose().forward(1.25f).up(-0.55f)).during(0, 9, ModelFx.pose().up(-0.3f), ModelFx.Ease.OUT), reader, eye, 0, 0, 0);
        Later.times(sl, 17, 3, 8, i -> {
            Vec3 at = reader.position().add(eye).add(Vec3.directionFromRotation(0, reader.getYRot()).scale(ahead + 0.25));
            for (int n = 0; n < 2; n++) ParticleShapes.spawn(sl, GLYPHS.color(n == 0 ? RED_SCRIPT : 0xFF2A2354).endColor(0x00200810).size(0.09f), at.add(SpellFx.jitter(0.2)), new Vec3(0, 0.05, 0).add(SpellFx.jitter(0.03)));
        });
        Later.run(sl, 44, () -> {
            flatRing(sl, RING_VOID_FLAT.color(tint(220, RED_SCRIPT)), reader.position(), 1.8 * wide(reader), 16, 0);
            ParticleShapes.burst(sl, GLYPHS.color(RED_SCRIPT), brow(reader), 6, 0.03, 0.12);
        });
        play(sl, reader.position(), "black_book", 1f, 1f);
    }

    static void saidAloud(ServerLevel sl, LivingEntity speaker, double radius) {
        voiceRings(sl, speaker, VOICE, true);
        Vec3 at = speaker.position();
        for (int i = 0; i < 6; i++) {                                                         // mouths open all round and say it too
            double a = i * Math.TAU / 6 + 0.4;
            Vec3 spot = at.add(Math.cos(a) * 2.1 * wide(speaker), 1.1 + (i % 3) * 0.75, Math.sin(a) * 2.1 * wide(speaker));
            for (var viewer : sl.players()) {
                if (viewer.distanceToSqr(spot) > 64 * 64 || viewer == speaker) continue;
                ParticleShapes.modelFor(viewer, talks(MOUTH.scale(0.85f).color(tint(235, i % 2 == 0 ? VOICE : LILAC)).delay(2 + i), sl.getRandom(), 40, true), spot, yawToward(viewer, spot), 0, 0);
            }
        }
        double near = Math.min(radius, 40);
        fronts(sl, at, near, tint(215, LILAC), 30, 9, 1.0f);
        for (int i = 1; i <= 4; i++) {                                                        // writing, wider and wider
            double r = near * i / 4.6;
            scriptRing(sl, at, r, (float) Mth.clamp(r * 0.075, 0.35, 1.3), tint(235 - i * 22, i % 2 == 0 ? LILAC : VOICE), 26, i * 7 - 5);
        }
        ParticleShapes.burst(sl, GLYPHS.color(VOICE).size(0.15f), brow(speaker), 18, 0.12, 0.5);
        play(sl, at, "open_secret", 1.6f, 1f);
    }
}
