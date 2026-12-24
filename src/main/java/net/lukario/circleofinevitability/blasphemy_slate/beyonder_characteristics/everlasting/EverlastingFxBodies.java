package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingFx.*;

/**
 * Take a Body, and the spirit of Sequence 0 that remains (EverlastingFxHighest.body..., inThing, remains..., returns). The models are drawn by
 * tools/model_gen/everlasting/bodies.py.
 *
 * Taken: a small door opens in somebody who never had one, a thought goes in (a mouth of light with ribbons of writing), the door shuts, and
 * their eyes are two lilac fires for as long as somebody else looks out of them. A block gets the door too, and then only a breath of script
 * on its sides now and then. Remains: the robe falls down empty, the mouth stays in the air over it and goes on whispering. Returns: words come
 * from everywhere and are put together, line by line from the feet up, until somebody stands there.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
final class EverlastingFxBodies {

    private EverlastingFxBodies() {}

    private static final ModelFx THOUGHT = middle("highest/thought").seeThrough().frames(5).smooth(), DOOR = middle("highest/body_door").frames(3).smooth(), EYES = light("highest/eyes_held").frames(4).smooth(),
            BREATH = light("highest/thing_breath"), ROBE = solid("highest/robe_fallen").frames(5).smooth(), SPOKEN = lying("highest/spoken_body").frames(7).smooth(), POOL = lying("higher/void_pool");
    private static final String EYES_TAG = "ev_held", REMAINS_TAG = "ev_remains_";
    /** The eyes are sent anew every second they are asked for, and last a little longer. */
    private static final int LOOKS = 24;
    /** The mouth over the robe says so much in one go (ticks), then it is sent anew. */
    private static final int SAYS = 80;

    /** Whose voice stays where, and which of its two mouths is shown. */
    private static final Map<UUID, Integer> STAYS = new HashMap<>();
    private static int runs;

    @SubscribeEvent
    public static void onEverlastingFxBodiesServerStops(ServerStoppingEvent event) {
        STAYS.clear();
    }

    private static ModelFx.Pose pose() { return ModelFx.pose(); }

    /** Its ribbons wave, a wave every 12 ticks. */
    private static ModelFx waves(ModelFx thought, int ticks) {
        for (int t = 0; t < ticks; t += 12) thought = thought.during(t, t, pose().frame(0)).during(t, t + 12, pose().frame(4));
        return thought;
    }

    private static void toOthers(ServerLevel sl, @Nullable LivingEntity but, ModelFx model, Vec3 at, float yaw) {
        for (ServerPlayer viewer : sl.players()) if (viewer != but && viewer.distanceToSqr(at) < 96 * 96) ParticleShapes.modelFor(viewer, model, at, yaw, 0, 0);
    }

    // =========================
    // Take a Body
    // =========================

    static void taken(ServerLevel sl, LivingEntity caster, LivingEntity host) {
        play(sl, host.position(), "body_taken", 1.2f, 1f);
        if (host == caster) {
            intoTheThing(sl, caster);
            return;
        }
        float size = 0.9f * signSize(host);
        Vec3 goal = new Vec3(0, host.getBbHeight() * 0.62, 0), at = host.position().add(goal);
        Vec3 from = caster.position().add(0, caster.getBbHeight() * 0.8, 0);
        if (from.distanceToSqr(at) < 4) from = at.subtract(Spells.flatLook(caster).scale(4.5)).add(0, 0.8, 0);                       // they are in there already
        door(sl, host, goal, size, 2, 30);
        pours(sl, from, at, size, 5, 14);
        if (host instanceof ServerPlayer) ParticleShapes.modelOnTurning(sl, waves(THOUGHT.firstPersonOnly().scale(0.5f).lifetime(16).fade(3, 4), 16)
                .during(0, 0, pose().forward(5f).up(0.5f).yaw(180)).during(0, 16, pose().forward(1.3f).up(-0.25f), ModelFx.Ease.IN), host, new Vec3(0, host.getEyeHeight(), 0), 0, 0, 0);
        Later.run(sl, 20, () -> {
            if (!host.isAlive() || host.level() != sl) return;
            ParticleShapes.burst(sl, GLYPHS.color(LILAC).size(0.11f), brow(host), 8, 0.04, 0.15);
            flatRing(sl, RING_SCRIPT_FLAT.color(tint(230, LILAC)), host.position(), 1.7 * wide(host), 18, 0);
            eyes(sl, host, true);
        });
    }

    /** A door in somebody, always on the side one looks at. It opens and shuts again. */
    private static void door(ServerLevel sl, LivingEntity in, Vec3 where, float size, int opens, int ticks) {
        float ahead = Math.max(0.24f, in.getBbWidth() * (upright(in) ? 0.42f : 0.66f)) + 0.06f;
        showOn(sl, in, DOOR.scale(size).lifetime(ticks).fade(1, 4).aura(tint(90, LILAC), 0.05f, 3).during(0, 0, pose().forward(ahead).scale(0.15f)).during(0, opens + 4, pose().scale(1f), ModelFx.Ease.OUT_BACK)
                .during(opens + 1, opens + 8, pose().frame(2), ModelFx.Ease.OUT).during(ticks - 11, ticks - 6, pose().frame(0), ModelFx.Ease.IN).during(ticks - 6, ticks, pose().scale(0.2f).forward(ahead - 0.2f), ModelFx.Ease.IN), where);
    }

    /** The thought goes from one spot to another and is swallowed there, lines of writing with it. */
    private static void pours(ServerLevel sl, Vec3 from, Vec3 to, float size, int delay, int ticks) {
        Vec3 way = to.subtract(from);
        float far = (float) way.length();
        ParticleShapes.modelFacing(sl, waves(THOUGHT.scale(size).delay(delay).lifetime(ticks + 5).fade(2, 3).aura(tint(80, LILAC), 0.04f, 3), ticks + 5).during(0, 0, pose().scale(0.35f))
                .during(0, 5, pose().scale(1f), ModelFx.Ease.OUT_BACK).during(0, ticks, pose().forward(Math.max(0.5f, far - 0.35f)), ModelFx.Ease.IN_OUT).during(0, ticks + 5, pose().roll(150)).during(ticks - 2, ticks + 5, pose().scale(0.12f), ModelFx.Ease.IN), from, way);
        Vec3 side = way.cross(new Vec3(0, 1, 0)).normalize();
        for (int i = 0; i < 4; i++) {
            Vec3 off = side.scale((i - 1.5) * 0.42).add(0, i % 2 == 0 ? 0.3 : -0.22, 0);
            int line = i;
            Later.run(sl, delay + i * 3, () -> written(sl, LINE_WORDS, from.add(off), to, 0.24f, line % 2 == 0 ? VOICE : LILAC, Math.max(0.5, far / 9), 6));
        }
    }

    /** Two lilac fires over its eyes. */
    private static void eyes(ServerLevel sl, LivingEntity host, boolean first) {
        boolean stands = upright(host);
        float size = stands ? tall(host) : Mth.clamp(host.getBbHeight() / 1.2f, 0.5f, 3);
        ModelFx eyes = EYES.tag(EYES_TAG).scale(size).lifetime(LOOKS).fade(first ? 2 : 0, 4).color(0xFFF0E8FF).aura(tint(120, PATHWAY), 0.05f, 3);
        for (int t = 0; t < LOOKS; t += 6) eyes = eyes.during(t, t, pose().frame(0)).during(t, t + 6, pose().frame(3));
        if (first) eyes = eyes.during(0, 0, pose().scale(2.2f)).during(0, 7, pose().scale(1f), ModelFx.Ease.OUT);
        if (stands) ParticleShapes.modelOnHead(sl, eyes.during(0, 0, pose().forward(0.262f * size)), host, host.getEyeHeight() - host.getBbHeight() + 0.02, 0, 0, 0);
        else ParticleShapes.modelOnTurning(sl, eyes.unseenByWearer().during(0, 0, pose().forward(host.getBbWidth() * (host.getBbWidth() > 1.3f ? 0.62f : 1f))), host, new Vec3(0, host.getEyeHeight() - 0.1 * size, 0), 0, 0, 0);
    }

    static void held(ServerLevel sl, LivingEntity host) {
        eyes(sl, host, false);
        ParticleShapes.spawn(sl, GLYPHS.color(tint(220, LILAC)).size(0.08f), brow(host).add(SpellFx.jitter(0.25)), new Vec3(0, 0.03, 0));
        if (sl.getRandom().nextInt(4) == 0) flatRing(sl, RING_THIN_FLAT.color(tint(150, PATHWAY)), host.position(), 1.2 * wide(host), 16, 0);
    }

    static void left(ServerLevel sl, Vec3 at) {
        facing(sl, DOOR.scale(0.95f).lifetime(26).fade(1, 6).aura(tint(90, LILAC), 0.05f, 3).during(0, 0, pose().forward(0.55f).scale(0.15f)).during(0, 5, pose().scale(1f), ModelFx.Ease.OUT_BACK)
                .during(1, 6, pose().frame(2), ModelFx.Ease.OUT).during(14, 19, pose().frame(0), ModelFx.Ease.IN).during(19, 26, pose().scale(0.2f), ModelFx.Ease.IN), at);
        ParticleShapes.modelAlong(sl, waves(THOUGHT.rotated(0, 0, 0).scale(0.85f).delay(4).lifetime(24).fade(2, 10), 24).during(0, 0, pose().pitch(-90).scale(0.3f)).during(0, 6, pose().scale(1f), ModelFx.Ease.OUT)
                .during(0, 24, pose().up(3.4f), ModelFx.Ease.OUT).during(0, 24, pose().spin(170)), at, new Vec3(0, 1, 0));
        ParticleShapes.burst(sl, GLYPHS.color(LILAC).size(0.12f), at.add(0, 0.6, 0), 9, 0.05, 0.2);
        ParticleShapes.spawn(sl, RIPPLE.color(tint(230, LILAC)).endColor(tint(0, LILAC)).endSize(1.1f), at, Vec3.ZERO);
        play(sl, at, "body_left", 1f, 1f);
    }

    /** Into a block: a door in its side for whoever looks, and then it is a block again. */
    private static void intoTheThing(ServerLevel sl, LivingEntity who) {
        Vec3 middle = who.position().add(0, who.getEyeHeight(), 0);                                       // they stand in it with their eyes in its middle
        for (ServerPlayer viewer : sl.players()) {
            if (viewer == who || viewer.distanceToSqr(middle) > 96 * 96) continue;
            Vec3 way = viewer.position().subtract(middle).multiply(1, 0, 1);
            Vec3 face = Math.abs(way.x) > Math.abs(way.z) ? new Vec3(Math.signum(way.x), 0, 0) : new Vec3(0, 0, way.z < 0 ? -1 : 1);
            float yaw = Spells.yawOf(face);
            Vec3 at = middle.add(face.scale(0.56));
            ParticleShapes.modelFor(viewer, DOOR.scale(0.86f).lifetime(28).fade(1, 6).aura(tint(90, LILAC), 0.04f, 3).during(0, 0, pose().scale(0.15f)).during(0, 5, pose().scale(1f), ModelFx.Ease.OUT_BACK)
                    .during(2, 8, pose().frame(2), ModelFx.Ease.OUT).during(16, 21, pose().frame(0), ModelFx.Ease.IN).during(21, 28, pose().scale(0.2f).forward(-0.1f), ModelFx.Ease.IN), at, yaw, 0, 0);
            ParticleShapes.modelFor(viewer, waves(THOUGHT.scale(0.7f).delay(3).lifetime(14).fade(2, 3), 14).during(0, 0, pose().forward(3.6f).up(0.5f).yaw(180)).during(0, 12, pose().forward(0.3f).up(0), ModelFx.Ease.IN)
                    .during(9, 14, pose().scale(0.12f), ModelFx.Ease.IN), at, yaw, 0, 0);
        }
        Later.run(sl, 14, () -> breath(sl, middle, 230, 22));
    }

    private static void breath(ServerLevel sl, Vec3 middle, int strength, int ticks) {
        ParticleShapes.model(sl, BREATH.color(tint(strength, LILAC)).scale(1.004f).lifetime(ticks).fade(ticks * 2 / 5, ticks / 2), middle, 0, 0, 0);
    }

    static void inThing(ServerLevel sl, Vec3 middleOfBlock) {
        breath(sl, middleOfBlock, 62, 19);
        if (sl.getRandom().nextInt(5) == 0) ParticleShapes.spawn(sl, GLYPHS.color(tint(110, LILAC)).size(0.07f), middleOfBlock.add(SpellFx.jitter(0.3)).add(0, 0.7, 0), new Vec3(0, 0.02, 0));
    }

    // =========================
    // Remains
    // =========================

    static void remains(ServerLevel sl, LivingEntity dead, int ticks) {
        int run = ++runs;
        STAYS.put(dead.getUUID(), run);
        String tag = REMAINS_TAG + dead.getUUID();
        Vec3 feet = dead.position();
        float size = 1.02f * tall(dead), yaw = dead.yBodyRot;
        play(sl, feet, "remains", 1.4f, 1f);
        ModelFx robe = ROBE.tag(tag).scale(size).lifetime(ticks + 40).fade(3, 16).aura(tint(40, PATHWAY), 0.04f, 3).key(0, pose().frame(0)).key(8, pose().frame(0.35f), ModelFx.Ease.IN).key(20, pose().frame(3.2f), ModelFx.Ease.IN).key(27, pose().frame(4), ModelFx.Ease.OUT);
        toOthers(sl, dead, robe, feet, yaw);
        if (dead instanceof ServerPlayer self) ParticleShapes.modelFor(self, robe.noKeys().key(0, pose().frame(4)).delay(24), feet, yaw, 0, 0);      // they are in it when it falls: they only see it lie there
        toOthers(sl, null, POOL.tag(tag).scale(1.1f * size).delay(18).lifetime(ticks + 20).fade(14, 16).spin(0.4f), feet.add(0, 0.03, 0), yaw);
        for (int i = 0; i < 3; i++) flatRing(sl, RING_SOUND_FLAT.color(tint(220 - 40 * i, i == 0 ? VOICE : LILAC)), feet, 2.2 + 1.6 * i, 26, 14 + i * 8);
        for (int i = 0; i < 10; i++) ParticleShapes.spawn(sl, GLYPHS.color(i % 2 == 0 ? VOICE : LILAC).size(0.12f).lifetime(36, 14), feet.add(SpellFx.jitter(0.5)).add(0, 0.4 + 0.18 * i, 0), new Vec3(0, 0.05, 0));
        Later.repeat(sl, 20, ticks, t -> {
            if (STAYS.getOrDefault(dead.getUUID(), 0) != run) return false;
            if (t % SAYS == 0) speaks(sl, feet, tag, size, Math.min(SAYS, ticks - t) + 4, t == 0);
            if (t > 20 && t % 40 == 0) {
                flatRing(sl, RING_SOUND_FLAT.color(tint(150, LILAC)), feet, 3.2, 30, 0);
                ParticleShapes.spawn(sl, GLYPHS.color(tint(230, LILAC)), feet.add(SpellFx.jitter(0.8)).add(0, 1.2, 0), new Vec3(0, 0.03, 0));
            }
            if (t % 160 == 80) play(sl, feet, "whispers", 0.6f, 1f);
            return true;
        }, () -> {
            if (STAYS.remove(dead.getUUID(), run)) fades(sl, feet, tag);
        });
    }

    /** The mouth over the empty robe goes on talking. */
    private static void speaks(ServerLevel sl, Vec3 feet, String tag, float size, int ticks, boolean first) {
        ModelFx mouth = talks(MOUTH.color(tint(235, LILAC)).tag(tag).scale(0.95f * size), sl.getRandom(), ticks, first);
        mouth = mouth.during(0, ticks / 2, pose().up(0.12f), ModelFx.Ease.IN_OUT).during(ticks / 2, ticks, pose().up(0), ModelFx.Ease.IN_OUT);
        Vec3 at = feet.add(0, 1.45 * size, 0);
        for (ServerPlayer viewer : sl.players()) {
            if (viewer.distanceToSqr(at) > 96 * 96 || viewer.getEyePosition().distanceToSqr(at) < 3) continue;                                  // the spirit begins where the mouth is
            ParticleShapes.modelFor(viewer, first ? mouth.delay(16) : mouth, at, yawToward(viewer, at), 0, 0);
        }
        facing(sl, RING_SCRIPT.color(tint(120, PATHWAY)).tag(tag).scale(1.75f * size).lifetime(ticks).fade(first ? 14 : 0, 3).during(0, ticks, pose().roll(ticks * 0.9f)), at);
    }

    private static void fades(ServerLevel sl, Vec3 feet, String tag) {
        ParticleShapes.clearModels(sl, feet, tag);
        flatRing(sl, RING_SOUND_FLAT.color(tint(170, LILAC)), feet, 2.4, 18, 0);
        ParticleShapes.burst(sl, GLYPHS.color(LILAC), feet.add(0, 0.8, 0), 6, 0.03, 0.12);
    }

    static void near(ServerLevel sl, LivingEntity spirit) {
        Vec3 at = spirit.getEyePosition();
        for (ServerPlayer viewer : sl.players()) {
            if (viewer == spirit || viewer.distanceToSqr(at) > 48 * 48) continue;
            float yaw = yawToward(viewer, at);
            ParticleShapes.modelFor(viewer, MOUTH.color(tint(95, LILAC)).scale(0.55f).lifetime(18).fade(6, 8).key(0, pose().frame(0)).key(5, pose().frame(1.8f), ModelFx.Ease.IN_OUT).key(9, pose().frame(0.4f), ModelFx.Ease.IN_OUT).key(13, pose().frame(1.4f), ModelFx.Ease.IN_OUT).key(18, pose().frame(0)), at, yaw, 0, 0);
            ParticleShapes.spawnFor(viewer, GLYPHS.color(tint(170, LILAC)).size(0.08f), at.add(SpellFx.jitter(0.4)), new Vec3(0, 0.02, 0));
        }
        flatRing(sl, RING_THIN_FLAT.color(tint(90, LILAC)), spirit.position(), 1.4, 18, 0);
    }

    // =========================
    // Returns
    // =========================

    /** Words from everywhere; the last line in place (ticks); gone when the body stands in them. */
    private static final int WORDS = 6, STANDS = 34, GOES = 52;

    static void returns(ServerLevel sl, LivingEntity caster) {
        STAYS.remove(caster.getUUID());
        ParticleShapes.clearModels(sl, caster.position(), REMAINS_TAG + caster.getUUID());
        play(sl, caster.position(), "returns", 1.5f, 1f);
        if (!HiddenBody.isHidden(caster)) HiddenBody.hide(caster, STANDS);
        float size = 1.03f * tall(caster);
        ModelFx spoken = SPOKEN.scale(size).lifetime(GOES).fade(3, 12).aura(tint(70, VOICE), 0.03f, 3).key(0, pose().frame(0).scale(1.25f)).key(STANDS, pose().frame(6).scale(1f), ModelFx.Ease.IN_OUT)
                .key(STANDS + 3, pose().scale(1.07f), ModelFx.Ease.OUT).key(GOES, pose().scale(1.3f));
        ParticleShapes.modelOnTurning(sl, spoken.unseenByWearer(), caster, Vec3.ZERO, 0, 0, 0);
        for (int i = 0; i < WORDS; i++) {
            int one = i;
            Later.run(sl, 2 + i * 4, () -> {
                if (!caster.isAlive() || caster.level() != sl) return;
                double a = one * 2.4 + 0.5;
                Vec3 to = caster.position().add(0, caster.getBbHeight() * (0.1 + 0.15 * one), 0), from = to.add(Math.cos(a) * 5, 1.4 + one % 3 * 0.6, Math.sin(a) * 5);
                written(sl, LINE_WORDS, from, to, 0.34f, one % 2 == 0 ? VOICE : LILAC, 0.6, 6);
            });
        }
        for (int i = 0; i < 3; i++)                                                                   // ripples that run inward: it goes back in
            ParticleShapes.modelOn(sl, RING_SOUND_FLAT.color(tint(210, i == 1 ? VOICE : LILAC)).scale(6.4f).delay(i * 9).lifetime(16).fade(5, 2).key(0, pose()).key(16, pose().scale(0.12f), ModelFx.Ease.IN), caster, new Vec3(0, 0.05, 0), i * 50, 0, 0);
        if (caster instanceof ServerPlayer) ParticleShapes.modelOnTurning(sl, SPOKEN.firstPersonOnly().scale(1.7f).lifetime(30).fade(4, 8).key(0, pose().frame(0)).key(30, pose().frame(1.6f)), caster, new Vec3(0, -0.4, 0), 0, 0, 0);          // the lines are round them
        Later.run(sl, STANDS, () -> {
            if (!caster.isAlive() || caster.level() != sl) return;
            Vec3 feet = caster.position();
            flatRing(sl, RING_SOUND_FLAT.color(tint(245, VOICE)), feet, 5, 18, 0);
            flatRing(sl, RING_SCRIPT_FLAT.color(tint(230, LILAC)), feet, 3.2, 26, 3);
            ParticleShapes.burst(sl, GLYPHS.color(VOICE).size(0.13f), brow(caster), 12, 0.06, 0.24);
        });
    }
}
