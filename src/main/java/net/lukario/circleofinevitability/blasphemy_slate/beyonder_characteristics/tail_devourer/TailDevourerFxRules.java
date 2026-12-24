package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerFxSky.Sign;
import net.lukario.circleofinevitability.combat.FogVeil;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerFx.*;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerFxForms.thrownUp;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerFxSky.*;

/**
 * Looks and sounds of Eat a Rule and Eat a Concept. Each of the sixteen is one thing that everybody knows: a sun, a flame, a falling apple, a stitched heart, a sword,
 * a breastplate, an arrow in its mark, a door; two masks, a portrait, a ghost, a head with an eye in it, sun and moon, two wings, a scale, a volcano. It stands in the sky,
 * jaws take a mouthful out of it, its colour runs into the eater, and what is left hangs dark over the place until the world has it back. Served, it is whole
 * again, and does once what it is there for (ACTS). The things are drawn by tools/model_gen/tail_devourer/things.py: frames 0 whole, 1 to 3 bitten.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
final class TailDevourerFxRules {
    private TailDevourerFxRules() {}

    // =========================
    // Numbers
    // =========================
    /** The sign over a place: how high, how large; and over one who alone has lost it. */
    private static final double HIGH = 13;
    private static final float LARGE = 10, SMALL = 1.5f;
    /** The teeth meet at these ticks (the sounds were made for them). */
    private static final int BITE = 10, BITE_ALONE = 5, BACK = 6, SERVED = 4;
    /** What is left of it, seen against the sky. */
    private static final int HUSK = 0xFF4A3038, HUSK_NEAR = 0xFF9A8088;
    /** The husk is sent again after so many seconds, for whoever has come since. */
    private static final int HUSK_SECONDS = 5;
    /** Wider than this it was taken from a place, and not from one alone. */
    private static final double A_PLACE = 6;
    /** Disaster comes down in blows, a second apart: whatever follows within so many ticks is one of them. */
    private static final int RUIN_LASTS = 130;
    private static final double AREA = 48, FIRE_AREA = 16;
    /** The fire that is served: how many flames, for how long. */
    private static final int FLAMES = 15, FIRE_TICKS = 110;

    static final ModelFx RAYS = light("highest/rays");
    private static final Map<String, ModelFx> THINGS = new HashMap<>();

    /** The thing itself, 2 blocks wide, upright, turned to where it is turned. .frame(0) whole, 1, 2, 3 what is left. Never smooth: a bite is there or not. */
    static ModelFx thing(String id) {
        return THINGS.computeIfAbsent(id, name -> {
            ModelFx model = solid("highest/" + name).pivot(8, 16, 8).frames(4);
            return name.equals("light") || name.equals("fire") ? model.unshaded() : model;
        });
    }

    private record Place(ResourceKey<Level> world, Vec3 at, String rule) {}

    /** Places something is gone from now: whatever comes back anywhere else comes back to one alone, or was only a door. */
    private static final Set<Place> GONE = new HashSet<>();
    /** The last time each rule was served, and whose disaster is still coming down: since when, how many blows. */
    private static final Map<String, Long> SERVED_AT = new HashMap<>();
    private static final Map<UUID, long[]> RUINS = new HashMap<>();

    @SubscribeEvent
    public static void onTailDevourerFxRulesServerStops(ServerStoppingEvent event) {
        GONE.clear();
        SERVED_AT.clear();
        RUINS.clear();
    }

    // =========================
    // Eaten, from a place
    // =========================

    static void eaten(LivingEntity caster, ServerLevel sl, Vec3 at, double radius, String rule, int rgb) {
        GONE.add(new Place(sl.dimension(), at, rule));
        play(sl, at, "rule_eaten", 1.4f, 1f);
        Later.run(sl, BITE, () -> play(sl, at, "rule_" + rule, 0.7f, 1f));
        List<Sign> signs = signs(sl, at, HIGH, LARGE);
        for (Sign sign : signs) {
            float k = sign.size() / 2;
            sign.show(RAYS.color(tint(190, rgb)).scale(k * 1.15f).lifetime(15).fade(3, 7).key(0, ModelFx.pose().scale(0.2f).roll(0)).key(6, ModelFx.pose().scale(1f), ModelFx.Ease.OUT).key(15, ModelFx.pose().scale(0.8f).roll(26)), sign.spot(0, 0, -0.16));
            sign.show(bitten(thing(rule), k, BITE).lifetime(34).fade(1, 16));
            sign.show(thing(rule).color(HUSK).scale(k * 0.985f).delay(BITE + 8).lifetime(26).fade(1, 12).key(0, ModelFx.pose().frame(1)));
            bites(sign, sign.size() * 0.62f, BITE, sign.at());
        }
        husk(sl, at, rule, 32, 120);
        Later.run(sl, BITE, () -> signs.forEach(sign -> breaks(sign, sign.size(), rgb)));
        Later.run(sl, BITE + 4, () -> {
            if (caster.level() == sl) signs.forEach(sign -> runsOut(sign, caster, rgb));
        });
        teethFront(sl, at, radius, 2, 3.6, 0, BITE + 6);
        front(sl, at, radius * 0.96, 1, tint(220, rgb), 2.4, 3, BITE + 6);
    }

    /** It pops up whole and shining, sways, and at this tick a mouthful of it is missing. */
    private static ModelFx bitten(ModelFx thing, float k, int bite) {
        int up = Math.min(5, bite - 1);
        return thing.scale(k).during(0, 0, ModelFx.pose().scale(0.1f).roll(-16)).during(0, up, ModelFx.pose().scale(1f).roll(0), ModelFx.Ease.OUT_BACK).during(bite, bite, ModelFx.pose().frame(1))
                .during(bite, bite + 2, ModelFx.pose().scale(0.88f).roll(11), ModelFx.Ease.OUT).during(bite + 2, bite + 11, ModelFx.pose().scale(1f).roll(0), ModelFx.Ease.OUT_BACK);
    }

    /** Jaws come out of nothing from its upper right, seen from the side. */
    private static void bites(Sign sign, float size, int bite, Vec3 middle) {
        Vec3 way = sign.right().scale(-1).add(sign.up().scale(-0.62)).normalize(), at = middle.add(way.scale(-0.42 * sign.size())).add(sign.front().scale(0.02 * sign.size()));
        sign.along(snapping(size, bite, 8), at, way);
        Later.run(sign.viewer().level(), Math.max(1, bite - 6), () -> farBurst(sign.viewer(), WISP.size(size * 0.09f).endSize(size * 0.16f), at.subtract(way.scale(size * 0.55)), 6, size * 0.4, 0.05));
    }

    /** Crumbs of it fall, and light bursts where the teeth met. */
    private static void breaks(Sign sign, float size, int rgb) {
        Vec3 at = sign.spot(0.24 * size / sign.size(), 0.22 * size / sign.size(), 0.1);
        sign.show(BURST.color(tint(235, blend(0.5f, BONE, rgb))).scale(size * 0.8f).lifetime(7).fade(0, 5).key(0, ModelFx.pose().scale(0.3f).roll(-20)).key(4, ModelFx.pose().scale(1f).roll(10), ModelFx.Ease.OUT), at);
        farBurst(sign.viewer(), CRUMBS.color(tint(255, rgb)).endColor(tint(255, blend(0.5f, rgb, VOID))).size(size * 0.028f).endSize(size * 0.02f).lifetime(26, 14).gravity(0.045f * size), at, 12, size * 0.12, 0.03 * size);
        farBurst(sign.viewer(), tinted(GLINT, 255, rgb).size(size * 0.07f).lifetime(10, 6), at, 4, size * 0.2, 0.02 * size);
    }

    /** Its colour runs into the eater, and leaves it grey. */
    private static void runsOut(Sign sign, LivingEntity caster, int rgb) {
        Vec3 into = caster instanceof Player ? caster.getEyePosition().add(caster.getLookAngle().scale(0.75)).add(0, -0.75, 0) : mouth(caster);
        RandomSource random = caster.level().getRandom();
        for (int i = 0; i < 6; i++) {
            Vec3 from = sign.spot((random.nextDouble() - 0.5) * 0.6, (random.nextDouble() - 0.5) * 0.6, 0.08);
            streakFor(sign.viewer(), from, into.subtract(from), i % 3 == 2 ? BONE : rgb, 0.2f * sign.size(), 12, i * 2, (random.nextFloat() - 0.5f) * sign.size(), (random.nextFloat() - 0.2f) * sign.size() * 0.5f);
        }
    }

    /** What is left of it hangs over the place itself, and turns a little with the wind. */
    private static void husk(ServerLevel sl, Vec3 at, String rule, int delay, int ticks) {
        double high = Math.max(LARGE * 0.45, roof(sl, at, HIGH + LARGE * 0.5) - LARGE * 0.5);
        for (ServerPlayer viewer : watching(sl, at, SEEN)) {
            Sign sign = sign(viewer, at.add(0, high, 0), LARGE);
            ModelFx left = thing(rule).color(HUSK).tag(huskTag(rule, at)).scale(LARGE / 2).delay(delay).lifetime(ticks).fade(12, 14).during(0, ticks, ModelFx.pose().frame(1)).during(0, 0, ModelFx.pose().frame(1));
            for (int t = 0; t < ticks; t += 40) left = left.during(t, t + 20, ModelFx.pose().roll(3), ModelFx.Ease.IN_OUT).during(t + 20, t + 40, ModelFx.pose().roll(-3), ModelFx.Ease.IN_OUT);
            sign.show(RAYS.color(tint(120, WINE)).tag(huskTag(rule, at)).scale(LARGE * 0.42f).delay(delay).lifetime(ticks).fade(14, 14).key(0, ModelFx.pose().roll(0)).key(ticks, ModelFx.pose().roll(ticks * 0.3f)), sign.spot(0, 0, -0.16));
            sign.show(left);
        }
    }

    private static String huskTag(String rule, Vec3 at) {
        return "td_husk_" + rule + "_" + Mth.floor(at.x) + "_" + Mth.floor(at.z);
    }

    // =========================
    // Eaten, from one alone
    // =========================

    static void taken(LivingEntity caster, LivingEntity target, ServerLevel sl, String rule, int rgb) {
        play(sl, chest(target), "rule_taken", 1f, 1f);
        Later.run(sl, BITE_ALONE, () -> play(sl, chest(target), "rule_" + rule, 0.4f, 1.1f));
        float size = SMALL * signSize(target);
        Vec3 off = over(target, size * 0.62);
        ModelFx whole = bitten(thing(rule), size / 2, BITE_ALONE).lifetime(26).fade(0, 14), left = thing(rule).color(HUSK).scale(size / 2 * 0.985f).delay(BITE_ALONE + 7).lifetime(31).fade(1, 14).key(0, ModelFx.pose().frame(1));
        showOn(sl, target, RAYS.color(tint(170, rgb)).scale(size * 0.6f).lifetime(9).fade(1, 5), off);
        showOn(sl, target, whole, off);
        showOn(sl, target, left, off);
        for (ServerPlayer viewer : watching(sl, target.position(), 96)) {
            if (viewer == target) continue;
            Sign sign = sign(viewer, target.position().add(off), size);
            bites(sign, size * 0.66f, BITE_ALONE, sign.at());
            Later.run(sl, BITE_ALONE, () -> breaks(sign, size, rgb));
        }
        inView(target, atEdge(bitten(thing(rule), 0.17f, BITE_ALONE)).lifetime(26).fade(0, 14));
        inView(target, atEdge(thing(rule).color(HUSK).scale(0.168f)).during(0, 0, ModelFx.pose().frame(1)).delay(BITE_ALONE + 7).lifetime(37).fade(1, 14));
        Later.run(sl, BITE_ALONE + 1, () -> swallowed(sl, target.position().add(off), caster, rgb, 4, 9));
    }

    /** Where a player reads a small sign without it standing in their way: up on the left. */
    private static ModelFx atEdge(ModelFx model) {
        return model.during(0, 0, ModelFx.pose().yaw(180).forward(1.1f).right(-0.62f).up(0.42f));
    }

    // =========================
    // Missing
    // =========================

    static void missing(ServerLevel sl, Vec3 at, double radius, String rule, int rgb) {
        play(sl, at, "rule_missing", radius < A_PLACE ? 0.3f : 0.7f, 1f);
        long second = sl.getGameTime() / 20;
        if (radius < A_PLACE) {
            if (second % 3 == 0) stillMissing(sl, at, rule, rgb);
            return;
        }
        if (second % HUSK_SECONDS == 0) husk(sl, at, rule, 0, HUSK_SECONDS * 20 + 14);
        for (ServerPlayer viewer : watching(sl, at, radius + 40)) {
            double off = viewer.position().subtract(at).horizontalDistance();
            if (off < radius) {
                for (int i = 0; i < 3; i++) motes(viewer, beforeThem(viewer, sl, at, radius, 3.5, 13), rule, rgb);
                if (second % 2 == 0) crumbles(viewer, beforeThem(viewer, sl, at, radius, 5, 12), rule, rgb);
            }
            if (Math.abs(off - radius) < 14 && second % 2 == 0) border(viewer, sl, at, radius);
        }
    }

    /** Teeth in the ground where it ends, only for whoever is about to cross them. */
    private static void border(ServerPlayer viewer, ServerLevel sl, Vec3 at, double radius) {
        float yaw = Spells.yawOf(viewer.position().subtract(at));
        Vec3 middle = new Vec3(at.x, Spells.groundAt(viewer, sl, viewer.position().add(0, 0.5, 0)).y + 0.12, at.z);
        farArc(viewer, ROUND_TEETH.color(0xE0FFFFFF).radius((float) radius).endRadius((float) radius).arc(26).width(1.5f).lifetime(46).sweep(8), middle, yaw, 0);
    }

    /** One of them who walks about without it: the husk shows over their head now and then. */
    private static void stillMissing(ServerLevel sl, Vec3 at, String rule, int rgb) {
        LivingEntity one = sl.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(1), it -> it.isAlive() && it.distanceToSqr(at) < 1).stream().findFirst().orElse(null);
        ModelFx left = thing(rule).color(HUSK).scale(0.42f).lifetime(34).fade(10, 12).key(0, ModelFx.pose().frame(1).up(-0.1f)).key(34, ModelFx.pose().up(0.1f));
        if (one == null) facing(sl, left, at.add(0, 2.7, 0));
        else showOn(sl, one, left, over(one, 0.5));
        ParticleShapes.burst(sl, tinted(PUFF, 120, blend(0.5f, rgb, VOID)).size(0.12f).endSize(0.3f), at.add(0, 1.2, 0), 2, 0.02, 0.05);
    }

    /** One bitten thing, grey and no larger than a hand, hangs in the air before them for a moment and goes to crumbs: here, too, it is missing. */
    private static void crumbles(ServerPlayer viewer, Vec3 ground, String rule, int rgb) {
        int ticks = 34;
        ModelFx left = thing(rule).color(HUSK_NEAR).scale(0.5f).lifetime(ticks).fade(7, 6).during(0, 0, ModelFx.pose().frame(1)).during(14, 14, ModelFx.pose().frame(2)).during(24, 24, ModelFx.pose().frame(3));
        left = switch (rule) {
            case "gravity", "passage" -> left.during(0, ticks, ModelFx.pose().up(1.5f).roll(50), ModelFx.Ease.IN);                    // nothing holds it
            case "shots" -> left.during(0, 0, ModelFx.pose().up(1.4f)).during(6, 16, ModelFx.pose().up(-1f).roll(-70), ModelFx.Ease.IN);     // it did not arrive
            case "edges" -> left.during(0, ticks, ModelFx.pose().roll(100));
            case "order" -> left.during(0, 8, ModelFx.pose().roll(20), ModelFx.Ease.IN_OUT).during(8, 20, ModelFx.pose().roll(-26), ModelFx.Ease.IN_OUT).during(20, ticks, ModelFx.pose().roll(34), ModelFx.Ease.IN_OUT);
            default -> left.during(0, ticks, ModelFx.pose().up(-0.35f), ModelFx.Ease.IN_OUT);
        };
        Vec3 at = ground.add(0, 1.5, 0);
        ParticleShapes.modelFor(viewer, left, at, yawToward(viewer, at), 0, 0);
        Later.run(viewer.level(), 14, () -> farBurst(viewer, CRUMBS.color(tint(255, blend(0.5f, rgb, VOID))).size(0.07f).lifetime(20, 8), at.add(0, rule.equals("shots") ? -1 : 0, 0), 4, 0.2, 0.04));
    }

    /** What it looks like that a rule is not there: light sinks, smoke without fire, dust that falls upward... A few specks at one place. */
    private static void motes(ServerPlayer viewer, Vec3 ground, String rule, int rgb) {
        RandomSource random = viewer.level().getRandom();
        Vec3 at = ground.add(0, 0.3 + random.nextDouble() * 1.6, 0);
        int grey = blend(0.45f, rgb, VOID);
        switch (rule) {
            case "light" -> {
                far(viewer, tinted(GLINT, 250, rgb).size(0.42f).endSize(0.02f).lifetime(20, 8), at.add(0, 1, 0), new Vec3(0, -0.04, 0));
                farBurst(viewer, WISP.size(0.5f).endSize(1.1f).lifetime(34, 12), at, 2, 0.4, 0.03);
            }
            case "fire" -> {
                far(viewer, SPARK.color(tint(255, 0xC08870)).endColor(tint(0, 0x3A3438)).size(0.16f).lifetime(22, 8).gravity(0.1f), at, new Vec3(0, 0.05, 0));
                farBurst(viewer, tinted(PUFF, 190, 0x7A767C).size(0.3f).endSize(0.9f).lifetime(36, 10), ground.add(0, 0.2, 0), 2, 0.2, 0.04);
            }
            case "gravity" -> {
                for (int i = 0; i < 4; i++) far(viewer, CHIP.color(i % 2 == 0 ? tint(255, rgb) : DUST).endColor(tint(0, rgb)).size(0.13f).endSize(0.1f).gravity(-0.09f).friction(0.97f).lifetime(44, 14).fadeOut(), ground.add(SpellFx.jitter(0.8)).add(0, 0.3, 0), new Vec3(0, 0.02, 0));
            }
            case "healing" -> farBurst(viewer, PETAL.color(tint(255, blend(0.3f, 0xE87A9A, rgb))).endColor(tint(0, 0x5A4636)), at.add(0, 1.2, 0), 2, 0.3, 0.03);
            case "edges" -> {
                far(viewer, GLINT.color(tint(255, rgb)).endColor(tint(0, grey)).size(0.4f).endSize(0.03f).lifetime(14, 6), at, Vec3.ZERO);
                farLine(viewer, THREAD.color(tint(150, rgb)).width(0.1f).lifetime(9).sweep(3), at, at.add(SpellFx.jitter(1.1)));
            }
            case "armour" -> farBurst(viewer, CHIP.color(tint(255, rgb)).endColor(tint(255, grey)).size(0.16f).endSize(0.13f), at.add(0, 0.8, 0), 4, 0.2, 0.05);
            case "shots" -> {
                Vec3 up = at.add(SpellFx.jitter(1.5)).add(0, 2.2, 0);
                farLine(viewer, THREAD.color(tint(220, rgb)).width(0.12f).lifetime(12).sweep(4), up, ground.add(SpellFx.jitter(0.3)));
            }
            case "passage" -> {
                for (int i = 0; i < 2; i++) farArc(viewer, SWIRL.color(tint(230, rgb)).radius(1f).endRadius(0.05f).arc(300f).lifetime(18), at.add(0, 0.8, 0), random.nextInt(360), -90);
            }
            case "emotions" -> farBurst(viewer, PETAL.color(tint(255, rgb)).endColor(tint(0, 0x8A8088)), at.add(0, 1.4, 0), 3, 0.5, 0.04);
            case "memories" -> farBurst(viewer, RAG.color(0xFFF2EAD8).endColor(tint(0, rgb)).size(0.26f).endSize(0.1f).gravity(-0.02f).lifetime(40, 12), at, 2, 0.4, 0.05);
            case "spirit" -> farBurst(viewer, tinted(PUFF, 200, rgb).size(0.4f).endSize(0.06f).gravity(0.03f).lifetime(34, 10), at.add(0, 1.2, 0), 2, 0.3, 0.02);
            case "consciousness" -> far(viewer, BUBBLE.color(tint(230, rgb)).endColor(tint(0, 0xFFFFFF)).size(0.2f).endSize(0.6f).lifetime(26, 8), at, new Vec3(0, 0.03, 0));
            case "day_night" -> {
                far(viewer, tinted(GLINT, 255, 0xF2D27A).size(0.4f).lifetime(18, 6), at.add(0, 1.4, 0), Vec3.ZERO);
                far(viewer, tinted(GLINT, 255, rgb).size(0.4f).lifetime(18, 6), at.add(SpellFx.jitter(0.6)).add(0, 1.4, 0), Vec3.ZERO);
            }
            case "good_evil" -> {
                farBurst(viewer, FEATHER.color(0xFFFFFFFF).endColor(0x00F4F0E8), at.add(0, 1.6, 0), 2, 0.4, 0.03);
                farBurst(viewer, FEATHER.color(0xFF2A1A20).endColor(0x002A1A20), at.add(0.5, 1.6, 0), 2, 0.4, 0.03);
            }
            case "order" -> {
                Vec3 to = at.add(SpellFx.jitter(1.6));
                farLine(viewer, THREAD.color(tint(230, rgb)).lifetime(12).sweep(3), at.add(0, 0.8, 0), to.add(0, 0.8, 0));
                farBurst(viewer, tinted(SPARK, 230, rgb).size(0.12f).gravity(0.2f), to.add(0, 0.8, 0), 2, 0.05, 0.05);
            }
            default -> farBurst(viewer, tinted(PUFF, 130, blend(0.4f, rgb, DUST)).size(0.4f).endSize(0.8f).gravity(0.02f).lifetime(34, 10), at.add(0, 0.8, 0), 2, 0.4, 0.01);
        }
    }

    // =========================
    // Back
    // =========================

    static void returns(ServerLevel sl, Vec3 at, String rule, int rgb) {
        boolean wide = GONE.remove(new Place(sl.dimension(), at, rule));
        if (!wide) {
            play(sl, at, "rule_returns", 0.6f, 1.1f);
            backToOne(sl, at, rule, rgb);
            return;
        }
        for (ServerPlayer viewer : watching(sl, at, SEEN)) far(viewer, ModelFx.clearingTag(huskTag(rule, at)), viewer.position(), Vec3.ZERO);
        long now = sl.getGameTime();
        Later.run(sl, 1, () -> {
            if (now != SERVED_AT.getOrDefault(rule, -1L)) comesBack(sl, at, rule, rgb);         // it is served in this very moment: that is the look then
        });
    }

    private static void comesBack(ServerLevel sl, Vec3 at, String rule, int rgb) {
        play(sl, at, "rule_returns", 1.4f, 1f);
        for (Sign sign : signs(sl, at, HIGH, LARGE)) {
            float k = sign.size() / 2;
            sign.show(thing(rule).color(HUSK).scale(k * 0.985f).lifetime(9).fade(1, 3).key(0, ModelFx.pose().frame(1)));
            sign.show(whole(thing(rule), k, BACK).lifetime(44).fade(6, 14).during(28, 44, ModelFx.pose().up(sign.size() * 0.3f), ModelFx.Ease.IN));
            sign.show(RAYS.color(tint(210, rgb)).scale(k * 1.2f).delay(BACK).lifetime(26).fade(1, 16).key(0, ModelFx.pose().scale(0.3f).roll(0)).key(6, ModelFx.pose().scale(1f), ModelFx.Ease.OUT).key(26, ModelFx.pose().roll(40)), sign.spot(0, 0, -0.16));
            Later.run(sl, BACK, () -> farBurst(sign.viewer(), tinted(GLINT, 255, rgb).size(sign.size() * 0.06f).lifetime(12, 6), sign.at(), 9, sign.size() * 0.5, 0.03 * sign.size()));
        }
        Later.run(sl, BACK, () -> waves(sl, at, AREA, tint(190, rgb), 20, 2, 1.8));
    }

    /** What was missing runs back into the bite, and it jumps for joy. */
    private static ModelFx whole(ModelFx thing, float k, int at) {
        return thing.scale(k).during(0, 0, ModelFx.pose().frame(1).scale(1f)).during(0, at, ModelFx.pose().scale(0.9f), ModelFx.Ease.IN_OUT).during(at, at, ModelFx.pose().frame(0)).during(at, at + 4, ModelFx.pose().scale(1.22f).roll(-6), ModelFx.Ease.OUT)
                .during(at + 4, at + 12, ModelFx.pose().scale(1f).roll(0), ModelFx.Ease.IN_OUT);
    }

    /** Over one alone, or where somebody has stepped through a door that was served to them. */
    private static void backToOne(ServerLevel sl, Vec3 at, String rule, int rgb) {
        Vec3 spot = at.add(0, 2.8, 0);
        facing(sl, whole(thing(rule), 0.75f, 4).lifetime(30).fade(2, 10), spot);
        facing(sl, RAYS.color(tint(180, rgb)).scale(0.8f).delay(4).lifetime(14).fade(1, 9).key(0, ModelFx.pose().scale(0.4f)).key(6, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), spot.add(0, 0, 0));
        swirl(sl, at.add(0, 0.9, 0), 1.3, rgb, 230);
        Later.run(sl, 4, () -> ParticleShapes.burst(sl, tinted(GLINT, 255, rgb), spot, 5, 0.06, 0.16));
    }

    // =========================
    // Served
    // =========================

    static void served(LivingEntity caster, ServerLevel sl, Vec3 at, String rule, int rgb) {
        long now = sl.getGameTime();
        SERVED_AT.put(rule, now);
        if (rule.equals("disaster") && fallsAgain(caster, sl, at, now)) return;
        play(sl, at, "rule_served", 1.4f, 1f);
        Later.run(sl, SERVED, () -> play(sl, at, "rule_" + rule, 1.2f, 1f));
        Vec3 from = caster instanceof Player ? caster.getEyePosition().add(caster.getLookAngle().scale(1.2)).add(0, -0.5, 0) : mouth(caster);
        int high = 4, hold = 30;
        for (ServerPlayer viewer : watching(sl, at, SEEN)) {                                         // out of their mouth, and it grows on its way
            Vec3 spot = at.add(0, Math.max(3, roof(sl, at, high + 3) - 2.4), 0);
            float size = (float) Math.max(5, 5 * viewer.position().distanceTo(spot) / 30);
            if (viewer.position().subtract(at).horizontalDistance() < 5) size = 3;
            Sign sign = sign(viewer, spot, size);
            Vec3 way = from.subtract(spot);
            ModelFx flies = thing(rule).scale(size / 2).delay(SERVED).lifetime(hold).fade(0, 9).during(0, 0, ModelFx.pose().scale(0.12f).up((float) way.dot(sign.up())).right((float) way.dot(sign.right())).forward((float) way.dot(sign.front())).roll(-200))
                    .during(0, 8, ModelFx.pose().up(0).right(0).forward(0), ModelFx.Ease.OUT).during(0, 9, ModelFx.pose().scale(1.12f).roll(0), ModelFx.Ease.OUT).during(9, 13, ModelFx.pose().scale(1f), ModelFx.Ease.IN_OUT);
            sign.show(leaves(flies, rule, spot.y - at.y, size, hold));
            sign.show(RAYS.color(tint(230, rgb)).scale(size * 0.62f).delay(SERVED + 7).lifetime(hold - 9).fade(2, 12).key(0, ModelFx.pose().scale(0.2f).roll(0)).key(6, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK).key(hold - 9, ModelFx.pose().roll(36)), sign.spot(0, 0, -0.16));
            streakFor(viewer, from, spot.subtract(from), rgb, 1.1f, 8, SERVED, 0, 1.2f);
        }
        Later.run(sl, SERVED, () -> { if (!(caster instanceof Player)) leak(sl, from, 0.3, 6); });
        Later.run(sl, SERVED + 8, () -> acts(caster, sl, at, rule, rgb));
    }

    /** How it goes when it has done its work: the apple falls, sun and moon turn over, the rest is simply used up. */
    private static ModelFx leaves(ModelFx thing, String rule, double high, float size, int hold) {
        return switch (rule) {
            case "gravity" -> thing.during(9, 13, ModelFx.pose().up(1.2f), ModelFx.Ease.OUT).during(13, 16, ModelFx.pose().up((float) (size * 0.3 - high)), ModelFx.Ease.IN);
            case "day_night" -> thing.during(12, hold, ModelFx.pose().roll(360), ModelFx.Ease.IN_OUT);
            case "shots", "edges" -> thing.during(12, 15, ModelFx.pose().scale(1.3f), ModelFx.Ease.OUT);
            default -> thing.during(hold - 10, hold, ModelFx.pose().scale(1.7f), ModelFx.Ease.IN);
        };
    }

    /** What each of them does when it is served. From here it is a matter of the whole field, so everything is sent to each player for themselves. */
    private static void acts(LivingEntity caster, ServerLevel sl, Vec3 at, String rule, int rgb) {
        RandomSource random = sl.getRandom();
        List<ServerPlayer> all = watching(sl, at, AREA + 48);
        Vec3 mine = caster.position();
        switch (rule) {
            case "light" -> {
                waves(sl, at, AREA, tint(230, rgb), 16, 3, 3);
                for (ServerPlayer viewer : all) {
                    if (viewer != caster) FogVeil.show(viewer, 0xFFF4CC, 3, 46, 14);
                    for (int i = 0; i < 9; i++) shaft(viewer, around(viewer, sl, at, AREA), 30, tint(150, rgb), 2.2f, i % 5 * 2, 34);
                }
            }
            case "fire" -> {
                waves(sl, at, FIRE_AREA, tint(255, rgb), 12, 3, 1.6);
                for (int i = 0; i < FLAMES; i++) {                                                   // it burns there as long as they burn
                    Vec3 spot = ground(sl, at.add(Vec3.directionFromRotation(0, i * 137.5f).scale(FIRE_AREA * Math.sqrt((i + 0.5) / FLAMES))), 5);
                    float size = 1.1f + random.nextFloat() * 1.1f;
                    ModelFx flame = thing("fire").pivot(8, 1.5f, 8).scale(size, size * 1.15f, size).delay(i / 3).lifetime(FIRE_TICKS - i % 7).fade(0, 14).during(0, 0, ModelFx.pose().scale(0.05f)).during(0, 7, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK);
                    for (int t = 7, f = i; t + 6 < FIRE_TICKS - 14; t += 6, f++) flame = flame.during(t, t + 6, ModelFx.pose().scale(f % 2 == 0 ? 1.16f : 0.9f).roll((f * 7 + i) % 5 * 5 - 10), ModelFx.Ease.IN_OUT);
                    facing(sl, flame.during(FIRE_TICKS - 24, FIRE_TICKS - 7, ModelFx.pose().scale(0.1f), ModelFx.Ease.IN), spot);
                    Later.times(sl, 6 + i, 20, 5, n -> ParticleShapes.burst(sl, tinted(SPARK, 255, rgb).size(0.12f), spot.add(0, 1, 0), 2, 0.05, 0.12));
                }
            }
            case "gravity" -> {
                Later.run(sl, 5, () -> {
                    waves(sl, at, AREA, tint(230, rgb), 12, 3, 3);
                    thrownUp(sl, at, 1.6f, TailDevourerFxHigher.groundColour(sl, at), 0, 26);
                });
                for (ServerPlayer viewer : all)
                    for (int i = 0; i < 12; i++) {
                        Vec3 foot = around(viewer, sl, at, AREA);
                        farLine(viewer, BEAM.color(tint(230, rgb)).width(0.5f).delay(i / 3).lifetime(7).sweep(3), foot.add(0, 9, 0), foot);
                        frontFor(viewer, foot, 0.2, 2.6, tint(220, rgb), 0.3, 3 + i / 3, 9);
                    }
            }
            case "healing" -> {
                waves(sl, mine, AREA, tint(210, rgb), 20, 3, 2);
                for (int i = 0; i < 3; i++) worn(sl, caster, HELIX.color(tint(230, rgb)).scale(1.4f * tall(caster)).delay(i * 6).lifetime(24).fade(2, 12).spin(14).key(0, ModelFx.pose().up(-0.4f).scale(0.7f)).key(24, ModelFx.pose().up(0.9f).scale(1f)), 0);
                for (ServerPlayer viewer : all) for (int i = 0; i < 14; i++) far(viewer, (i % 3 == 0 ? tinted(PETAL, 255, 0xF09AB0) : HERB).size(0.2f).gravity(-0.04f).lifetime(44, 16), beforeThem(viewer, sl, mine, AREA, 3, 16).add(0, 0.3, 0), new Vec3(0, 0.06, 0));
            }
            case "edges" -> {
                for (int i = 0; i < 10; i++) {
                    Vec3 way = Vec3.directionFromRotation(random.nextFloat() * 50 - 25, i * 36);
                    ParticleShapes.slash(sl, CUT.color(i % 3 == 0 ? BONE : tint(255, rgb)).radius(3.4f + 0.5f * (i % 3)).width(1.1f).arc(130).delay(i / 2).lifetime(10), chest(caster), Spells.yawOf(way), Spells.pitchOf(way), random.nextInt(180));
                }
                Later.run(sl, 5, () -> struck(sl, at.add(0, 1.4, 0), 4, rgb));
            }
            case "armour" -> round(sl, caster, "armour", rgb, 6, 60);
            case "shots" -> {
                for (int i = 0; i < 14; i++) {
                    Vec3 way = Vec3.directionFromRotation(-4 - random.nextFloat() * 14, i * 360f / 14), start = chest(caster).add(way.scale(1.4));
                    for (ServerPlayer viewer : all) streakFor(viewer, start, way.scale(30), i % 2 == 0 ? BONE : rgb, 2.2f, 7, i % 4, 0, 0);
                }
                waves(sl, mine, 26, tint(190, rgb), 12, 2, 1.2);
            }
            case "passage" -> round(sl, caster, "passage", rgb, 5, 50);
            case "emotions" -> {
                waves(sl, at, AREA, tint(230, rgb), 18, 3, 2.4);
                waves(sl, at, AREA * 0.8, tint(210, 0x6A8AF0), 24, 2, 1.8);
                for (ServerPlayer viewer : all) for (int i = 0; i < 26; i++) far(viewer, tinted(DROP, 255, 0x8AB8F8).size(0.22f).endSize(0.18f).lifetime(40, 10), beforeThem(viewer, sl, at, AREA, 4, 18).add(0, 5 + random.nextDouble() * 7, 0), Vec3.ZERO);
            }
            case "memories" -> round(sl, caster, "memories", rgb, 3, 46);
            case "spirit" -> {
                waves(sl, mine, AREA, tint(210, rgb), 20, 2, 1.8);
                for (int i = 0; i < 9; i++) {
                    Vec3 from = mine.add(Vec3.directionFromRotation(0, i * 40).scale(9 + i % 3 * 2)).add(0, 0.8 + i % 3, 0), way = chest(caster).add(0, -0.3, 0).subtract(from);
                    for (ServerPlayer viewer : all) streakFor(viewer, from, way, i % 3 == 0 ? 0xFFFFFF : rgb, 2.2f, 16, i * 2, i % 2 == 0 ? 3 : -3, 1.5f);
                }
            }
            case "consciousness" -> {
                waves(sl, mine, AREA, tint(200, 0xFFFFFF), 10, 1, 2.6);
                waves(sl, mine, AREA, tint(230, rgb), 22, 3, 1.6);
                for (ServerPlayer viewer : all) for (int i = 0; i < 9; i++) far(viewer, BUBBLE.color(tint(240, i % 2 == 0 ? 0xFFFFFF : rgb)).endColor(tint(0, 0xFFFFFF)).size(0.16f).endSize(0.5f).lifetime(34, 14).gravity(-0.03f), beforeThem(viewer, sl, mine, AREA, 4, 16).add(0, 0.5, 0), new Vec3(0, 0.05, 0));   // everybody wakes
                showOn(sl, caster, BURST.color(tint(240, 0xFFFFFF)).scale(5).lifetime(9).fade(0, 7).key(0, ModelFx.pose().scale(0.2f)).key(5, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), over(caster, 0.6));
            }
            case "day_night" -> {
                waves(sl, at, AREA, tint(230, 0xF2D27A), 18, 2, 2.4);
                Later.run(sl, 8, () -> waves(sl, at, AREA, tint(230, rgb), 18, 2, 2.4));
                for (ServerPlayer viewer : all) for (int i = 0; i < 8; i++) shaft(viewer, around(viewer, sl, at, AREA), 26, tint(140, i % 2 == 0 ? 0xF2D27A : 0x7A8AE0), 1.6f, i, 26);
            }
            case "good_evil" -> {
                Vec3 middle = at.add(0, 1, 0);
                for (int i = 0; i < 12; i++) {
                    Vec3 from = middle.add(Vec3.directionFromRotation(-20 - 12 * (i % 4), i * 30).scale(8));
                    for (ServerPlayer viewer : all) streakFor(viewer, from, middle.subtract(from), i % 4 == 0 ? 0xF4F0E8 : 0x5A1A6A, 2.4f, 9, i, (i % 3 - 1) * 2, 1);
                }
                Later.times(sl, 9, 4, 3, i -> {
                    struck(sl, middle, 3 + i, 0x7A2A8A);
                    leak(sl, middle, 0.8, 8);
                });
            }
            case "order" -> {
                for (ServerPlayer viewer : all) lattice(viewer, at.add(0, 0.2, 0), 24, 6, tint(230, rgb), 0, 34);
                for (ServerPlayer viewer : all) for (int i = 0; i < 3; i++) farRing(viewer, ROUND_LIGHT.color(tint(230, rgb)).width(1.4f).delay(i * 3).lifetime(14), at.add(0, 7 - 3 * i, 0), 20);
                waves(sl, at, AREA, tint(230, rgb), 14, 2, 2.4);
            }
            default -> {
                for (ServerPlayer viewer : all) for (int i = 0; i < 7; i++) farBurst(viewer, tinted(PUFF, 230, 0x3A3036).size(1.6f).endSize(3f).gravity(0).lifetime(60, 20), at.add(Vec3.directionFromRotation(0, i * 51).scale(3)).add(0, 9, 0), 2, 1.5, 0.05);
                RUINS.put(caster.getUUID(), new long[]{sl.getGameTime(), 0});
            }
        }
    }

    /** Several of them, small, circle round somebody, and go into them one after another. */
    private static void round(ServerLevel sl, LivingEntity one, String rule, int rgb, int count, int ticks) {
        float far = 1.9f * wide(one), size = 0.4f * signSize(one);
        for (int i = 0; i < count; i++) {
            ModelFx small = circles(thing(rule).scale(size).lifetime(ticks).fade(2, 4), 360f * i / count, far, ticks);
            ParticleShapes.modelOn(sl, small.unseenByWearer(), one, new Vec3(0, one.getBbHeight() * 0.7, 0), 0, 0, 0);
            if (one instanceof ServerPlayer player) ParticleShapes.modelOnFor(player, small.scale(0.32f).seenByWearer(), one, new Vec3(0, 0.75, 0), 0, 0, 0);
        }
        Later.run(sl, ticks - 2, () -> {
            struck(sl, chest(one).add(0, one instanceof Player ? 1.4 : 0, 0), 2.4f, rgb);
            ringUnder(sl, one, rgb);
        });
        waves(sl, one.position(), 14, tint(220, rgb), 14, 2, 0.8);
    }

    /** Once round and a little more, its face outward, coming out of the middle and going back into it. */
    private static ModelFx circles(ModelFx model, float from, float far, int ticks) {
        int step = 3;
        for (int t = 0; t <= ticks; t += step) {
            float turn = from + 420f * t / ticks, out = far * Mth.clamp(Math.min(t, ticks - t) / 8f, 0.06f, 1);
            Vec3 way = Vec3.directionFromRotation(0, turn);
            ModelFx.Pose at = ModelFx.pose().yaw(turn).forward((float) way.z * out).right((float) -way.x * out).scale(Math.max(0.15f, out / far));
            model = model.during(Math.max(0, t - step), t, at);
        }
        return model;
    }

    private static void ringUnder(ServerLevel sl, LivingEntity one, int rgb) {
        ring(sl, ROUND_WAVE.color(tint(230, rgb)).width(0.7f).lifetime(12), one.position(), 2.2 * wide(one));
    }

    /** A net of straight lines over the ground, as on a plan. */
    static void lattice(ServerPlayer viewer, Vec3 at, double half, int cells, int argb, int delay, int ticks) {
        SlashFx line = BEAM.color(argb).core(tint(160, 0xFFFFFF)).width(0.32f).lifetime(ticks).sweep(6);
        for (int i = 0; i <= cells; i++) {
            double off = half * (2.0 * i / cells - 1);
            farLine(viewer, line.delay(delay + i), at.add(off, 0, -half), at.add(off, 0, half));
            farLine(viewer, line.delay(delay + i), at.add(half, 0, off), at.add(-half, 0, off));
        }
    }

    // =========================
    // Disaster, blow by blow
    // =========================

    /** True: this is one of the blows of a disaster that was served a moment ago. Each second another one: lightning, a meteor, the ground, a gale, all at once. */
    private static boolean fallsAgain(LivingEntity caster, ServerLevel sl, Vec3 at, long now) {
        long[] ruin = RUINS.get(caster.getUUID());
        if (ruin == null || now - ruin[0] > RUIN_LASTS) {
            RUINS.remove(caster.getUUID());
            return false;
        }
        int blow = (int) (ruin[1]++ % 5);
        play(sl, at, "rule_disaster", 0.8f, 0.9f + 0.08f * blow);
        ruins(sl, at, blow);
        return true;
    }

    private static void ruins(ServerLevel sl, Vec3 at, int blow) {
        RandomSource random = sl.getRandom();
        List<ServerPlayer> all = watching(sl, at, 96);
        int ground = TailDevourerFxHigher.groundColour(sl, at);
        if (blow == 0 || blow == 4) for (ServerPlayer viewer : all) for (int i = 0; i < 3; i++) bolt(viewer, random, at.add((i - 1) * 3, 22, random.nextDouble() * 4 - 2), at.add((i - 1) * 0.5, 0, 0), i == 1 ? 0xFFE0E8FF : 0xD08AA0FF, i == 1 ? 1.1f : 0.6f, i * 2, 6);
        if (blow == 1 || blow == 4) {
            Vec3 from = at.add(9, 20, 6);
            ParticleShapes.modelFacing(sl, SpellFx.FIRE_BLAST.scale(1.9f).lifetime(6).spin(50).key(0, ModelFx.pose().scale(0.8f)).key(6, ModelFx.pose().scale(1.1f).forward((float) from.distanceTo(at))), from, at.subtract(from));
            for (int i = 0; i < 4; i++) streak(sl, from.add(SpellFx.jitter(1.2)), at.subtract(from), i % 2 == 0 ? 0xFFC060 : 0xFF6A20, 3.2f, 6 + i, 0, 0);
            Later.run(sl, 5, () -> {
                struck(sl, at.add(0, 1, 0), 6, 0xFFB050);
                ParticleShapes.burst(sl, FLAME.size(0.9f).endSize(0.3f), at.add(0, 0.6, 0), 14, 0.1, 0.34);
            });
        }
        if (blow == 2 || blow == 4) {
            thrownUp(sl, at, 1.5f, ground, 0, 24);
            teeth(sl, at, 2.2, 1.6f, 18, 0, "");
        }
        if (blow == 3 || blow == 4) {                                                             // a gale that stands on one place, and widens as it goes up
            for (ServerPlayer viewer : all) for (int i = 0; i < 11; i++) {
                float wide = 0.7f + 0.055f * i * i;
                SlashFx band = (i % 3 == 1 ? ROUND_WAVE.color(tint(200, DUST)) : ROUND_STEAM.color(tint(235, 0xDCE6EA))).radius(wide).endRadius(wide * 1.15f).arc(270).width(0.8f + 0.06f * i).spin(-34).delay(i / 2).lifetime(19).sweep(4);
                farArc(viewer, band, at.add(0.35 * Math.sin(i * 0.9), 0.3 + 0.85 * i, 0.35 * Math.cos(i * 0.9)), i * 97, i % 2 == 0 ? 5 : -5);
            }
            for (int i = 0; i < 2; i++) ParticleShapes.model(sl, HELIX.color(tint(200, i == 0 ? 0xDCE6EA : DUST)).scale(2.4f + 1.6f * i, 4.6f, 2.4f + 1.6f * i).delay(i * 3).lifetime(20).fade(2, 8).spin(-24), at, i * 180, 0, 0);
        }
        Later.run(sl, blow == 1 ? 5 : 1, () -> {
            waves(sl, at, 12, tint(230, 0xB85038), 10, 2, 1);
            TailDevourerFxHigher.grounds(sl, at, 3, 24, 0.3);
            ParticleShapes.burst(sl, tinted(PUFF, 220, blend(0.4f, ground, VOID)).size(0.7f).endSize(1.7f), at.add(0, 0.5, 0), 8, 0.08, 0.24);
        });
    }
}
