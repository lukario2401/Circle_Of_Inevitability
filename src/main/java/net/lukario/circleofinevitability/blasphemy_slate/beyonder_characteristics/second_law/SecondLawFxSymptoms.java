package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLawFx.*;

/**
 * How each symptom looks when it does its work: one small modelled thing per symptom, on the skin where the sickness sits there,
 * else as a sign over the head. Three signs fit side by side; a fourth waits until its symptom works again. SecondLawFx.symptom calls it.
 */
final class SecondLawFxSymptoms {

    private static final ModelFx HEAT = solid("heat").unshaded().seeThrough(), CHEEKS = solid("cheeks").seeThrough(), DRIPS = solid("drips").frames(3).smooth();
    private static final ModelFx DOTS = middle("dots").frames(3), FOLDS = solid("folds").frames(3).smooth(), GRAB = solid("grab").pivot(8, 8, 8).frames(3).smooth();
    private static final ModelFx VESSELS = solid("vessels").seeThrough(), HOURGLASS = middle("hourglass").seeThrough(), FLOWER = middle("flower").frames(4).smooth().seeThrough();
    private static final ModelFx EYE = middle("eye").frames(2).smooth(), PEBBLES = solid("pebbles"), AFTERIMAGE = solid("afterimage").frames(3).unshaded().seeThrough();
    private static final ModelFx LEAD = solid("lead_weights"), SUN = middle("sun").seeThrough(), BUBBLE = middle("bubble").unshaded().seeThrough();
    private static final ModelFx GRAVESTONE = solid("gravestone").seeThrough(), DICE = middle("dice"), STORM = middle("storm").seeThrough(), VIGOUR = solid("vigour").seeThrough();
    private static final ModelFx SPIRAL = middle("sign_spiral").seeThrough(), EAR = middle("sign_ear").seeThrough(), CROSS = middle("sign_cross_rotten").seeThrough();
    private static final ModelFx QUESTION = middle("sign_question").seeThrough(), TURNING_BACK = middle("sign_turning_back").seeThrough();
    private static final ModelFx STRINGS = ModelFx.of("marionette_cross").glow().seeThrough();

    private static final ParticleFx SLEEP = ParticleFx.of("fx/sleep_z").color(0xFFE4EA8E).endColor(0x00B7C23A).size(0.13f).endSize(0.17f).sizeRandom(0.2f)
            .lifetime(34, 8).gravity(-0.02f).friction(0.94f).glow();

    /** Symptoms that never do anything at one moment, so nobody calls for their look: they take turns. */
    private static final List<String> QUIET = List.of("fatigue", "short_course", "deafness", "sleeplessness", "obesity");
    private static final int TURN = 60;

    /** The three places over a head and until when each is taken; the loop that shows the quiet symptoms; when something rare was last shown. */
    private static final Map<UUID, long[]> PLACES = new HashMap<>();
    private static final Map<UUID, Integer> WATCHED = new HashMap<>();
    private static final Map<String, Long> LAST = new HashMap<>();
    private static int runs;

    private SecondLawFxSymptoms() {}

    static void forget() {
        PLACES.clear();
        WATCHED.clear();
        LAST.clear();
    }

    /** While its symptoms last, those that have no moment of their own show now and then. */
    static void watch(ServerLevel sl, LivingEntity victim) {
        int run = ++runs;
        WATCHED.put(victim.getUUID(), run);
        Later.repeat(sl, TURN, 24000, t -> {
            if (t == 0) return true;                                                          // its sores rise first
            if (WATCHED.getOrDefault(victim.getUUID(), 0) != run) return false;
            List<String> has = new ArrayList<>();
            boolean ill = false;
            if (victim.isAlive() && victim.level() == sl) {
                for (Case c : Cases.of(victim)) {
                    if (c.power() == 0 || c.silent) continue;
                    ill = true;
                    for (String id : QUIET) if (c.has(id) && !has.contains(id)) has.add(id);
                }
            }
            if (!ill) {
                WATCHED.remove(victim.getUUID(), run);
                return false;
            }
            if (has.remove("obesity")) show(sl, victim, "obesity", false);
            if (!has.isEmpty()) show(sl, victim, has.get(t / TURN % has.size()), false);
            return true;
        });
    }

    /** strong: in Crisis, where everything counts double. */
    static void show(ServerLevel sl, LivingEntity victim, String id, boolean strong) {
        float k = tall(victim), size = signSize(victim) * (strong ? 1.2f : 1f), w = wide(victim);
        Vec3 chest = chest(victim), feet = victim.position();
        switch (id) {
            // ----- of its own -----
            case "fever" -> {                                                                 // every second: red cheeks, the air over it shakes
                String tag = tagOf(id);
                ParticleShapes.clearModels(sl, victim, tag);
                if (upright(victim)) ParticleShapes.modelOnHead(sl, CHEEKS.scale(0.9375f * k).lifetime(26).fade(0, 6).tag(tag), victim, 0, 0, 0, 0);
                ParticleShapes.modelOn(sl, HEAT.scale(0.7f * size, 0.55f * size, 0.7f * size).lifetime(26).fade(0, 6).tag(tag).spin(2.5f)
                        .key(0, ModelFx.pose().up(0)).key(13, ModelFx.pose().up(0.07f), ModelFx.Ease.IN_OUT).key(26, ModelFx.pose().up(0), ModelFx.Ease.IN_OUT).unseenByWearer(),
                        victim, new Vec3(0, victim.getBbHeight() + 0.02, 0), 0, 0, 0);
            }
            case "sores" -> {                                                                 // a blow opens them
                if (!rested(sl, victim, id, 6)) return;
                wear(sl, victim, onSkin(victim, SORES, SORES_BEAST).lifetime(18).fade(0, 8).key(0, ModelFx.pose().frame(1.4f)).key(3, ModelFx.pose().frame(2)).key(5, ModelFx.pose().frame(3), ModelFx.Ease.IN));
                wave(sl, feet, Symptoms.SORES_REACH, 0);
                ParticleShapes.burst(sl, DROP, chest, 7, 0.08, 0.25);
                sound(sl, chest, "ulcer_burst", 0.45f, 1.5f);
            }
            case "cough" -> {                                                                 // three clouds, each further off
                Vec3 look = Spells.flatLook(victim);
                for (int i = 0; i < 3; i++) {
                    ParticleShapes.model(sl, CLOUD.scale((0.32f + 0.2f * i) * size).delay(i * 2).lifetime(22).fade(0, 14).spin(3f)
                            .key(0, ModelFx.pose().scale(0.25f)).key(9, ModelFx.pose().scale(1f).forward(0.45f + 0.42f * i).up(-0.05f), ModelFx.Ease.OUT).key(22, ModelFx.pose().up(0.18f)),
                            mouth(victim), victim.getYRot(), 0, 0);
                }
                ParticleShapes.cone(sl, GERM, mouth(victim), look, 24, 9, 0.08, 0.26);
                sound(sl, mouth(victim), "cough", 1f, Math.clamp(1.35f - 0.3f * k, 0.6f, 1.4f));
            }
            case "fatigue" -> drip(sl, victim, 0xFFBFE4F0, 46);                               // sweat runs down
            case "delirium" -> sign(sl, victim, id, SPIRAL, 0.75f * size, 0.6, 60, ModelFx.pose().roll(-540));
            case "laziness" -> {
                ModelFx dots = DOTS;
                for (int i = 0; i < 6; i++) dots = dots.key(i * 9, ModelFx.pose().frame(i % 3));
                sign(sl, victim, id, dots, 0.65f * size, 0.4, 54, null);
                Spells.sound(sl, chest, SoundEvents.PLAYER_BREATH, 0.7f, SpellFx.wobble(0.6f));
            }
            case "obesity" -> {                                                               // it stands round it as long as it lasts
                String tag = tagOf(id);
                ParticleShapes.clearModels(sl, victim, tag);
                wear(sl, victim, onBody(victim, FOLDS).lifetime(TURN + 8).fade(0, 8).tag(tag).key(0, ModelFx.pose().frame(1)).key(TURN / 2, ModelFx.pose().frame(strong ? 2 : 1.4f), ModelFx.Ease.IN_OUT)
                        .key(TURN, ModelFx.pose().frame(1), ModelFx.Ease.IN_OUT));
            }
            case "degeneracy" -> {                                                            // a hand closes on a coin
                sign(sl, victim, id, GRAB.key(6, ModelFx.pose().frame(0)).key(16, ModelFx.pose().frame(2), ModelFx.Ease.OUT_BACK).key(26, ModelFx.pose().frame(2)).key(32, ModelFx.pose().frame(0.6f)).key(38, ModelFx.pose().frame(2), ModelFx.Ease.OUT),
                        0.85f * size, 0.5, 50, null);
            }
            case "necrosis" -> {                                                              // the healing goes bad
                if (!rested(sl, victim, id, 15)) return;
                sign(sl, victim, id, CROSS, 0.65f * size, 0.45, 26, ModelFx.pose().up(-0.45f).roll(24));
                ParticleShapes.burst(sl, FLAKE.color(BRUISE), chest, 5, 0.02, 0.08);
                sound(sl, chest, "sick", 0.4f, 0.8f);
            }
            case "tumours" -> growth(sl, victim, 0.5f, strong);
            case "brittle_blood" -> {
                wear(sl, victim, onBody(victim, VESSELS).lifetime(26).fade(0, 12).key(0, ModelFx.pose().scale(0.8f)).key(3, ModelFx.pose().scale(1.12f), ModelFx.Ease.OUT_BACK).key(8, ModelFx.pose().scale(1f)));
                ParticleShapes.burst(sl, FLAKE.color(0xFF6B4A78).endColor(0x002A3144), chest, 10, 0.05, 0.2);
                Spells.sound(sl, chest, SoundEvents.GLASS_BREAK, 0.6f, SpellFx.wobble(0.7f));
            }
            case "failing_mind" -> sign(sl, victim, id, QUESTION.key(12, ModelFx.pose().roll(0)).key(20, ModelFx.pose().roll(14), ModelFx.Ease.IN_OUT).key(32, ModelFx.pose().roll(-14), ModelFx.Ease.IN_OUT),
                    0.7f * size, 0.5, 56, ModelFx.pose().up(0.7f).scale(0.4f));
            case "short_course" -> sign(sl, victim, id, HOURGLASS.key(10, ModelFx.pose().roll(0)).key(18, ModelFx.pose().roll(180), ModelFx.Ease.IN_OUT).key(28, ModelFx.pose().roll(180)).key(36, ModelFx.pose().roll(360), ModelFx.Ease.IN_OUT),
                    0.62f * size, 0.5, 48, null);
            case "senescence" -> {                                                            // every second; the flower takes two and a half
                sign(sl, victim, id, FLOWER.key(8, ModelFx.pose().frame(0)).key(40, ModelFx.pose().frame(3), ModelFx.Ease.IN_OUT), 0.75f * size, 0.42, 52, null);
                ParticleShapes.burst(sl, FLAKE.color(0xFFD8D4CC), chest, 2, 0.01, 0.05);
            }

            // ----- found as samples -----
            case "deafness" -> sign(sl, victim, id, EAR, 0.65f * size, 0.45, 40, null);
            case "sleeplessness" -> sign(sl, victim, id, EYE.key(14, ModelFx.pose().frame(0)).key(24, ModelFx.pose().frame(1), ModelFx.Ease.IN_OUT).key(27, ModelFx.pose().frame(0), ModelFx.Ease.OUT)
                    .key(40, ModelFx.pose().frame(0.6f), ModelFx.Ease.IN_OUT).key(42, ModelFx.pose().frame(0)), 0.6f * size, 0.45, 54, null);
            case "weightlessness" -> {                                                        // bits of the ground come up with it
                ParticleShapes.model(sl, PEBBLES.scale(1.9f * w).lifetime(44).fade(1, 8).spin(3f).key(0, ModelFx.pose().up(-0.5f)).key(26, ModelFx.pose().up(1.9f), ModelFx.Ease.OUT)
                        .key(44, ModelFx.pose().up(-0.2f), ModelFx.Ease.IN), feet, 0, 0, 0);
                ParticleShapes.ring(sl, DUST_PUFF, feet.add(0, 0.15, 0), 0.5 * w, 6, 0.05);
                Spells.sound(sl, feet, SoundEvents.SHULKER_BULLET_HIT, 0.5f, SpellFx.wobble(0.7f));
            }
            case "displacement" -> {                                                          // it has just come out here, not quite whole
                ModelFx slips = AFTERIMAGE.scale(0.9375f * k * (upright(victim) ? 1f : 0.8f)).lifetime(16).fade(0, 10);
                for (int i = 0; i < 6; i++) slips = slips.key(i * 2, ModelFx.pose().frame(i == 5 ? 0 : 1 + i % 2));
                ParticleShapes.modelOnTurning(sl, slips.unseenByWearer(), victim, Vec3.ZERO, 0, 0, 0);
                ParticleShapes.burst(sl, FLAKE.color(0xFF9FB2C8), chest, 8, 0.05, 0.2);
                Spells.sound(sl, feet, SoundEvents.ENDERMAN_TELEPORT, 0.4f, SpellFx.wobble(1.7f));
            }
            case "black_blood" -> drip(sl, victim, 0xFF1C1F26, 24);
            case "lead_limbs" -> {
                String tag = tagOf(id);
                ParticleShapes.clearModels(sl, victim, tag);
                wear(sl, victim, LEAD.scale(0.9375f * Math.max(k, upright(victim) ? 0f : w * 0.7f)).lifetime(30).fade(0, 6).tag(tag));
                if (rested(sl, victim, id, 60)) Spells.sound(sl, feet, SoundEvents.CHAIN_PLACE, 0.7f, SpellFx.wobble(0.5f));
            }
            case "photophobia" -> {
                sign(sl, victim, id, SUN.spin(5f), 0.75f * size, 0.55, 46, null);
                ParticleShapes.burst(sl, SpellFx.FIRE_SMOKE.size(0.12f).endSize(0.25f), chest, 3, 0.01, 0.05);
                if (rested(sl, victim, id + "_hiss", 40)) Spells.sound(sl, chest, SoundEvents.FIRE_EXTINGUISH, 0.3f, SpellFx.wobble(1.6f));
            }
            case "sleeping_sickness" -> {                                                     // the bubble swells and shrinks with its breath, and pops
                double ahead = upright(victim) ? 0.42 * k : victim.getBbWidth() * 0.8;
                ParticleShapes.modelOnTurning(sl, BUBBLE.scale(0.38f * size).lifetime(41).fade(2, 0).unseenByWearer().key(0, ModelFx.pose().scale(0.3f).forward((float) ahead))
                        .key(10, ModelFx.pose().scale(1f), ModelFx.Ease.IN_OUT).key(20, ModelFx.pose().scale(0.5f), ModelFx.Ease.IN_OUT).key(34, ModelFx.pose().scale(1.25f), ModelFx.Ease.IN_OUT).key(41, ModelFx.pose().scale(1.7f).alpha(0f)),
                        victim, new Vec3(0, victim.getEyeHeight() - 0.12 * k, 0), 0, 0, 0);
                Later.times(sl, 6, 10, 3, i -> {
                    if (victim.isAlive() && victim.level() == sl) ParticleShapes.spawn(sl, SLEEP, victim.getEyePosition().add(0.1 * i, 0.35, 0), new Vec3(0.02, 0.05, 0));
                });
            }
            case "burning_blood" -> {
                wear(sl, victim, onBody(victim, VESSELS.color(0xFFFFA050)).unshaded().lifetime(24).fade(0, 10).key(0, ModelFx.pose().scale(0.85f)).key(3, ModelFx.pose().scale(1.1f), ModelFx.Ease.OUT_BACK));
                ParticleShapes.burst(sl, SpellFx.FIRE_EMBER, chest, 8, 0.03, 0.14);
                Spells.sound(sl, chest, SoundEvents.FIRECHARGE_USE, 0.4f, SpellFx.wobble(1.4f));
            }
            case "relapse" -> {
                sign(sl, victim, id, TURNING_BACK, 0.85f * size, 0.5, 50, ModelFx.pose().roll(-720));
                wear(sl, victim, onSkin(victim, SORES, SORES_BEAST).lifetime(50).fade(4, 12).key(0, ModelFx.pose().frame(0)).key(24, ModelFx.pose().frame(1.4f), ModelFx.Ease.OUT_BACK));
                puff(sl, CLOUD, chest, 1f * w, 0.4f, 22);
                sound(sl, chest, "sick", 1f, 0.75f);
            }
            case "grave_call" -> {                                                            // it rises before its own stone
                ParticleShapes.model(sl, GRAVESTONE.scale(1.1f * signSize(victim)).lifetime(80).fade(0, 14).key(0, ModelFx.pose().up(-1.3f)).key(12, ModelFx.pose().up(0), ModelFx.Ease.OUT_BACK)
                        .key(64, ModelFx.pose().up(0)).key(80, ModelFx.pose().up(-1.3f), ModelFx.Ease.IN), feet.add(Spells.flatLook(victim).scale(-0.5 * w)), victim.getYRot(), 0, 0);
                ParticleShapes.burst(sl, FLAKE.color(0xFF4A3524), feet.add(0, 0.2, 0), 16, 0.05, 0.2);
                sound(sl, feet, "grave_dirt", 1f, 0.9f);
            }
            case "stolen_vigour" -> {                                                         // SecondLawFx.leap shows where it goes
                for (int i = 0; i < 4; i++) ParticleShapes.modelOn(sl, VIGOUR.scale(0.42f * size).delay(i * 3).lifetime(18).fade(1, 6)
                        .key(0, ModelFx.pose().forward(0.3f * w)).key(18, ModelFx.pose().up(1.1f).scale(0.5f), ModelFx.Ease.OUT), victim, new Vec3(0, victim.getBbHeight() * 0.5, 0), i * 90, 0, 0);
                Spells.sound(sl, chest, SoundEvents.BEACON_DEACTIVATE, 0.4f, SpellFx.wobble(1.8f));
            }
            case "puppet_limbs" -> {
                ParticleShapes.modelOnTurning(sl, STRINGS.scale(0.62f * w, 0.68f * k, 0.62f * w).lifetime(34).fade(3, 8).unseenByWearer()
                        .key(6, ModelFx.pose().roll(0)).key(9, ModelFx.pose().roll(20), ModelFx.Ease.OUT_BACK).key(16, ModelFx.pose().roll(-8), ModelFx.Ease.IN_OUT).key(22, ModelFx.pose().roll(0)),
                        victim, new Vec3(0, victim.getBbHeight() * 0.62, 0), 0, 0, 0);
                Spells.sound(sl, chest, SoundEvents.WOODEN_BUTTON_CLICK_ON, 0.8f, SpellFx.wobble(0.7f));
            }
            case "ill_luck" -> sign(sl, victim, id, DICE.spin(0f), 0.7f * size, 0.45, 30, ModelFx.pose().pitch(360).yaw(180));
            case "storm_in_the_lungs" -> {
                sign(sl, victim, id, STORM.key(4, ModelFx.pose().scale(1f)).key(7, ModelFx.pose().scale(1.25f), ModelFx.Ease.OUT).key(10, ModelFx.pose().scale(1f)).key(13, ModelFx.pose().scale(1.15f)).key(16, ModelFx.pose().scale(1f)), 0.9f * size, 0.6, 40, null);
                puff(sl, CLOUD_DARK, mouth(victim), 0.5f * size, 0.3f, 18);
                Spells.sound(sl, chest, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.25f, SpellFx.wobble(1.9f));
            }
            default -> puff(sl, CLOUD, chest, 0.6f * w, 0.4f, 18);
        }
    }

    /** Each second: the growth on its back, as large as what it has eaten ('part': 0 to 1). */
    static void growth(ServerLevel sl, LivingEntity victim, float part, boolean strong) {
        String tag = tagOf("tumours");
        ParticleShapes.clearModels(sl, victim, tag);
        float size = (0.35f + 0.65f * part) * signSize(victim) * 0.85f, frame = part * 1.6f;
        boolean person = upright(victim);
        ModelFx.Pose at = person ? ModelFx.pose().forward(-0.12f * tall(victim)).pitch(-80) : ModelFx.pose();
        ParticleShapes.modelOnTurning(sl, TUMOUR.scale(size).lifetime(28).fade(0, 6).tag(tag).unseenByWearer().key(0, at.frame(frame)).key(4, ModelFx.pose().frame(frame + (strong ? 0.6f : 0.35f)), ModelFx.Ease.OUT)
                .key(9, ModelFx.pose().frame(frame), ModelFx.Ease.IN_OUT).key(13, ModelFx.pose().frame(frame + 0.2f), ModelFx.Ease.OUT).key(20, ModelFx.pose().frame(frame), ModelFx.Ease.IN_OUT),
                victim, new Vec3(0, victim.getBbHeight() * (person ? 0.64 : 0.94), 0), 0, 0, 0);
        if (rested(sl, victim, "beat", 40)) sound(sl, chest(victim), "heartbeat", 0.25f + 0.4f * part, 1.2f);
    }

    private static String tagOf(String id) {
        return "sl_s_" + id;
    }

    /** What is made for a person's body, stretched round a beast. */
    private static ModelFx onBody(LivingEntity victim, ModelFx model) {
        if (upright(victim)) return model.scale(0.9375f * tall(victim));
        float w = victim.getBbWidth();
        return model.scale(w * 1.4f, victim.getBbHeight() * 0.6f, w * 2.6f);
    }

    private static void drip(ServerLevel sl, LivingEntity victim, int color, int ticks) {
        wear(sl, victim, onBody(victim, DRIPS.color(color)).lifetime(ticks).fade(1, 6)
                .key(0, ModelFx.pose().frame(0)).key(ticks, ModelFx.pose().frame(2), ModelFx.Ease.IN));
        float w = victim.getBbWidth() * 0.5f;
        for (int i = 0; i < 3; i++) {
            Vec3 off = SpellFx.jitter(1).multiply(w, 0.15, w);
            ParticleShapes.spawn(sl, DROP.color(color).endColor(color & 0x80FFFFFF), victim.position().add(off).add(0, victim.getBbHeight() * 0.45, 0), Vec3.ZERO);
        }
    }

    /**
     * A sign pops up over the head, turned to everyone who looks, in the first free place of three. 'goes' (or null): how it moves until its end.
     * While the same symptom's sign still hangs there, nothing new comes.
     */
    private static void sign(ServerLevel sl, LivingEntity victim, String id, ModelFx model, float size, double above, int ticks, ModelFx.@Nullable Pose goes) {
        if (!rested(sl, victim, id, ticks - 4)) return;
        long now = sl.getGameTime();
        if (PLACES.size() > 400) PLACES.values().removeIf(all -> Math.max(all[0], Math.max(all[1], all[2])) < now);
        long[] places = PLACES.computeIfAbsent(victim.getUUID(), key -> new long[3]);
        int place = 0;
        while (place < 3 && places[place] > now && places[place] < now + 200) place++;
        if (place == 3) return;
        places[place] = now + ticks;
        float side = (place == 0 ? 0 : place == 1 ? 0.62f : -0.62f) * signSize(victim);
        ModelFx sign = popping(model, size, ticks).during(0, 0, ModelFx.pose().right(side));
        if (goes != null) sign = sign.during(5, ticks, goes, ModelFx.Ease.IN_OUT);
        showOver(sl, victim, sign, above);
    }

    /** False if this was shown on it less than 'ticks' ago; true counts as showing it. */
    private static boolean rested(ServerLevel sl, LivingEntity victim, String id, int ticks) {
        long now = sl.getGameTime();
        if (LAST.size() > 800) LAST.values().removeIf(when -> now - when > 200 || when > now);
        String key = victim.getUUID() + id;
        Long last = LAST.get(key);
        if (last != null && now >= last && now - last < ticks) return false;
        LAST.put(key, now);
        return true;
    }
}
