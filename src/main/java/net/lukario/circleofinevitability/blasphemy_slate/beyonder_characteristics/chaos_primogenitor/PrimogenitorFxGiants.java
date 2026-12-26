package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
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

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorFx.*;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorFxHigher.*;

/**
 * What walks about over a hidden mob on key 7: the giants of stone, earth, metal, ice and wood, and the small creatures an attack turns into. Only
 * PrimogenitorFxHighest calls these (it plays the sounds). A body is sent in pieces of a second, and each piece begins its step where the last one stopped.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
final class PrimogenitorFxGiants {

    /** A piece of so many ticks, and a little more, so that the next one is there before it goes. */
    private static final int PIECE = 20, LAP = 3;
    /** The giants are drawn 5 blocks high; the hidden body says how large this one is. */
    private static final float GIANT_HIGH = 5f;
    /** A whole round of a giant's step: so many blocks, and never faster than so many rounds a tick. */
    private static final float GIANT_STRIDE = 4.4f, GIANT_FASTEST = 1 / 16f;
    /** The same for the small ones. */
    private static final float SMALL_STRIDE = 1.5f, SMALL_FASTEST = 1 / 6f;
    /** Slower than this (blocks a tick) it stands. */
    private static final double STANDS = 0.02;
    private static final String TAG = "cpt_walks";

    /** Frames of a giant: a heap, it stands, its step (first and last look the same), arms high, coming down, the blow, up again. */
    private static final int HEAP = 0, STOOD = 1, STEP_FIRST = 2, STEP_LAST = 6, RAISED = 7, STRUCK = 9;
    private static final int GIANT_FRAMES = 11, SMALL_FRAMES = 5;

    /** What a giant is made of: its body, the light in it, what crumbles off it, the colour of its dust. */
    private record Matter(ModelFx body, ModelFx light, ParticleFx bits, int dust) {
        Matter(String name, ParticleFx bits, int dust) {
            this(solid("highest/giant_" + name).frames(GIANT_FRAMES).smooth(), solid("highest/giant_" + name + "_light").unshaded().frames(GIANT_FRAMES).smooth(), bits, dust);
        }
    }

    private static final Map<String, Matter> MATTERS = Map.of(
            "stone", new Matter("stone", CHIP, 0xA8A49A), "earth", new Matter("earth", SOIL, 0x7A5A3C), "metal", new Matter("metal", CHIP.color(0xFFB9C2C8).endColor(0xFFB9C2C8), 0x9A8C80),
            "ice", new Matter("ice", CLEAR.color(0xFFD4EEFA).endColor(0xFFD4EEFA), 0xE2F2FA), "wood", new Matter("wood", TWIG, 0x8A6E4A));

    /** A small creature: its body, the bits it loses while it runs, their colour. */
    private record Element(ModelFx body, ParticleFx bits, int rgb) {
        Element(String name, ParticleFx bits, int rgb) {
            this(solid("highest/beast_" + name).frames(SMALL_FRAMES).smooth(), bits, rgb);
        }
    }

    private static final Map<String, Element> ELEMENTS = Map.of(
            "fire", new Element("fire", FIRE, EMBERS), "lightning", new Element("lightning", tinted(STAR, 255, BOLT), BOLT), "frost", new Element("frost", FLAKE, FROST),
            "dark", new Element("dark", WISP, VIOLET), "light", new Element("light", tinted(MOTE, 255, NOON), NOON), "force", new Element("force", tinted(PUFF, 120, 0xD8D0EC).size(0.1f).endSize(0.24f), 0xD8D0EC));

    /** One body that walks: since when, where it was, how far its step is (0 to 1), whether its last piece stood, which piece counts. */
    private static final class Walker {
        final LivingEntity body;
        final String what;
        final long since, until;
        final float size;
        Vec3 at;
        long seen;
        float phase, yaw;
        boolean stood = true;
        int turn;
        Object run = this;

        Walker(LivingEntity body, String what, long since, int ticks, float size) {
            this.body = body;
            this.what = what;
            this.since = since;
            this.until = since + ticks;
            this.size = size;
            at = body.position();
            seen = since;
        }
    }

    private static final Map<UUID, Walker> WALKERS = new HashMap<>();

    private PrimogenitorFxGiants() {}

    @SubscribeEvent
    public static void onPrimogenitorFxGiantsServerStops(ServerStoppingEvent event) {
        WALKERS.clear();
    }

    // =========================
    // Giants
    // =========================

    /** The ground heaves, a heap of it draws together and stands up as a giant; then it walks as its body does. */
    static void rises(LivingEntity body, ServerLevel sl, String matter, int ticks) {
        Matter of = MATTERS.getOrDefault(matter, MATTERS.get("stone"));
        Walker walker = new Walker(body, matter, sl.getGameTime(), ticks, body.getBbHeight() / GIANT_HIGH);
        WALKERS.put(body.getUUID(), walker);
        int up = 22;
        send(sl, walker, up, model -> model.key(0, pose().frame(HEAP).scale(0.5f).up(-0.5f)).key(4, pose().frame(0.1f).scale(1f).up(0), Ease.OUT).key(7, pose().frame(0.25f).roll(3)).key(10, pose().frame(0.4f).roll(-3))
                .key(18, pose().frame(STOOD + 0.12f).roll(0), Ease.IN_OUT).key(up, pose().frame(STOOD), Ease.IN_OUT));
        next(sl, walker, up);
        float s = walker.size;
        dust(sl, body.position(), 3.4f * s, of.dust);
        Later.times(sl, 2, 3, 6, i -> {
            for (int n = 0; n < 4; n++) {                                           // stones roll in from all around and hop onto it
                Vec3 way = out(sl.getRandom().nextDouble());
                ParticleShapes.spawn(sl, of.bits.size(0.14f * s + 0.03f), body.position().add(way.scale(2.6 * s)).add(0, 0.2, 0), way.scale(-0.2 * s).add(0, 0.3 * s, 0));
            }
        });
        Later.run(sl, 19, () -> dust(sl, body.position(), 2.6f * s, of.dust));
    }

    /** Both arms go up and come down on somebody: the blow lands after 5 ticks. */
    static void strikes(LivingEntity body, LivingEntity target, ServerLevel sl, String matter) {
        Walker walker = WALKERS.get(body.getUUID());
        Matter of = MATTERS.getOrDefault(matter, MATTERS.get("stone"));
        float s = body.getBbHeight() / GIANT_HIGH;
        if (walker != null && sl.getGameTime() - walker.since > 12) {
            int all = PIECE + LAP;
            send(sl, walker, PIECE, model -> model.during(0, 0, pose().frame(STEP_LAST)).during(0, 3, pose().frame(RAISED).pitch(-7), Ease.OUT).during(3, 5, pose().frame(STRUCK).pitch(9), Ease.IN).during(5, 9, pose().frame(STRUCK).pitch(7))
                    .during(9, 17, pose().frame(GIANT_FRAMES - 1).pitch(0), Ease.IN_OUT).during(17, 17, pose().frame(STOOD)).during(17, all, pose().frame(STOOD)));
            walker.stood = true;
            walker.phase = 0;
            next(sl, walker, PIECE);
        }
        Later.run(sl, 5, () -> {
            Vec3 there = floor(sl, target.position());
            dust(sl, there, 2.2f * s + 0.4f, of.dust);
            ParticleShapes.burst(sl, of.bits, there.add(0, 0.3, 0), 10, 0.14, 0.4);
            ParticleShapes.model(sl, CRACKS.scale(2.4f * s).lifetime(24).fade(0, 12).key(0, pose().scale(0.4f)).key(3, pose().scale(1f), Ease.OUT), there.add(0, 0.04, 0), sl.getRandom().nextFloat() * 360, 0, 0);
        });
    }

    /** It comes apart where it stands: its limbs drop, it is a heap of what it was, and the heap sinks into the ground. */
    static void falls(ServerLevel sl, Vec3 at, String matter) {
        Matter of = MATTERS.getOrDefault(matter, MATTERS.get("stone"));
        Walker walker = WALKERS.values().stream().filter(one -> one.what.equals(matter) && one.body.level() == sl && one.body.position().distanceToSqr(at) < 4).findFirst().orElse(null);
        float s = walker == null ? 1 : walker.size, yaw = walker == null ? 0 : walker.body.yBodyRot;
        if (walker != null) {
            WALKERS.remove(walker.body.getUUID());
            clear(sl, walker);
        }
        for (ModelFx part : new ModelFx[]{of.body, of.light})
            ParticleShapes.model(sl, part.scale(s).lifetime(64).fade(0, part == of.light ? 40 : 4).key(0, pose().frame(STOOD)).key(4, pose().frame(0.92f).pitch(4), Ease.OUT).key(16, pose().frame(HEAP).pitch(0), Ease.IN).key(19, pose().up(0.12f * s), Ease.OUT)
                    .key(22, pose().up(0), Ease.IN).key(44, pose().up(0)).key(64, pose().up(-1.3f * s), Ease.IN), at, yaw, 0, 0);
        Later.run(sl, 14, () -> {
            dust(sl, at, 3.6f * s, of.dust);
            dust(sl, at, 2.2f * s, of.dust);
            for (int i = 0; i < 4; i++) ParticleShapes.burst(sl, of.bits.size(0.13f), at.add(out(i / 4.0).scale(0.8 * s)).add(0, 0.8 * s, 0), 6, 0.1, 0.34);
        });
    }

    // =========================
    // The small ones
    // =========================

    /** An attack that has opened its eye drops to its feet and runs. */
    static void creature(LivingEntity body, ServerLevel sl, String element, int ticks) {
        Element of = ELEMENTS.getOrDefault(element, ELEMENTS.get("force"));
        Walker walker = new Walker(body, element, sl.getGameTime(), ticks, Mth.clamp(body.getBbHeight() * 1.5f, 0.6f, 1.6f));
        WALKERS.put(body.getUUID(), walker);
        double middle = (element.equals("light") ? 0.95 : 0.35) * walker.size;      // the bird is in the air
        piece(sl, walker);
        shine(sl, body.position().add(0, middle, 0), of.rgb, 1.5f, 10, 0);
        ParticleShapes.burst(sl, of.bits, body.position().add(0, middle, 0), 8, 0.05, 0.16);
        Later.repeat(sl, 4, ticks, t -> {                                           // it loses a little of itself; and when it is put out, all of it
            boolean gone = !body.isAlive() || body.isRemoved() || t + 4 >= ticks;
            Vec3 at = body.position().add(0, middle, 0);
            if (gone) {
                ParticleShapes.burst(sl, of.bits, at, 12, 0.05, 0.2);
                shine(sl, at, of.rgb, 1.3f, 9, 0);
                WALKERS.remove(body.getUUID(), walker);
                return false;
            }
            if (walker.stood && t % 12 != 0) return true;
            ParticleShapes.spawn(sl, of.bits, at.add(sl.getRandom().nextGaussian() * 0.12, 0, sl.getRandom().nextGaussian() * 0.12), new Vec3(0, 0.015, 0));
            return true;
        });
    }

    // =========================
    // How they move
    // =========================

    /** Its next piece: it walks on, or stands and breathes. */
    private static void piece(ServerLevel sl, Walker walker) {
        long now = sl.getGameTime();
        boolean giant = MATTERS.containsKey(walker.what);
        int first = giant ? STEP_FIRST : 0, last = giant ? STEP_LAST : SMALL_FRAMES - 1, all = PIECE + LAP;
        double pace = Math.max(walker.body.getDeltaMovement().horizontalDistance(), now > walker.seen ? walker.body.position().subtract(walker.at).horizontalDistance() / (now - walker.seen) : 0);
        walker.at = walker.body.position();
        walker.seen = now;
        boolean begins = now == walker.since, walks = pace > STANDS;
        int left = (int) (walker.until - now);
        send(sl, walker, PIECE, model -> {
            ModelFx moving = !walks ? breathes(model, giant, walker, all) : steps(model, first, last, walker, giant ? Math.min(GIANT_FASTEST, (float) pace / (GIANT_STRIDE * walker.size)) : Math.min(SMALL_FASTEST, (float) pace / (SMALL_STRIDE * walker.size)), all);
            if (begins) moving = moving.during(0, 0, pose().scale(0.15f).up(0.3f)).during(0, 7, pose().scale(1f).up(0), Ease.OUT_BACK);
            return !giant && left <= all ? moving.during(Math.max(1, left - 5), left, pose().scale(0.2f), Ease.IN) : moving;
        });
        walker.stood = !walks;
        next(sl, walker, PIECE);
        if (giant && walks) footfalls(sl, walker);
    }

    /** Every step of a giant is felt: a little dust where it puts its foot. */
    private static void footfalls(ServerLevel sl, Walker walker) {
        Later.times(sl, 4, 9, 2, i -> {
            if (!walker.body.isAlive() || WALKERS.get(walker.body.getUUID()) != walker) return;
            Vec3 foot = floor(sl, walker.body.position().add(Spells.rightOf(walker.body).scale((i == 0 ? 0.7 : -0.7) * walker.size)));
            dust(sl, foot, 0.8f * walker.size, MATTERS.get(walker.what).dust);
        });
    }

    /** It stands: from wherever its step was, and then its weight goes up and down a little. */
    private static ModelFx breathes(ModelFx model, boolean giant, Walker walker, int all) {
        float stand = giant ? STOOD : 0, was = walker.stood ? stand : giant ? STEP_FIRST + walker.phase * (STEP_LAST - STEP_FIRST) : walker.phase * (SMALL_FRAMES - 1);
        walker.phase = 0;
        ModelFx moving = model.during(0, 0, pose().frame(was)).during(0, 6, pose().frame(stand), Ease.OUT);
        return giant ? moving.during(6, 13, pose().up(-0.05f * walker.size).pitch(1.2f), Ease.IN_OUT).during(13, 20, pose().up(0).pitch(0), Ease.IN_OUT)
                : moving.during(6, 13, pose().frame(0.25f), Ease.IN_OUT).during(13, 20, pose().frame(0), Ease.IN_OUT).during(20, all, pose().frame(0));
    }

    /** Round after round through the frames of its step, going on at its phase, 'per' rounds a tick. */
    private static ModelFx steps(ModelFx model, int first, int last, Walker walker, float per, int all) {
        float phase = walker.phase, frames = last - first;
        ModelFx moving = model;
        float at = 0;
        if (walker.stood) {                                                         // it leans into its first step
            moving = moving.during(0, 0, pose().frame(first == 0 ? 0 : STOOD)).during(0, 3, pose().frame(first), Ease.IN);
            at = 3;
            phase = 0;
        } else moving = moving.during(0, 0, pose().frame(first + phase * frames));
        walker.phase = (phase + per * (PIECE - at)) % 1;
        while (at < all) {
            float left = (1 - phase) / per;
            int from = Math.round(at), to = Math.max(from + 1, Math.round(at + left));
            if (to >= all) return moving.during(from, all, pose().frame(first + frames * Math.min(1, phase + (all - from) * per)));
            moving = moving.during(from, to, pose().frame(last)).during(to, to, pose().frame(first));
            at += left;
            phase = 0;
        }
        return moving;
    }

    /** Sends one piece of it (its light too) and takes the one before it away a tick later. */
    private static void send(ServerLevel sl, Walker walker, int ticks, java.util.function.UnaryOperator<ModelFx> moves) {
        boolean giant = MATTERS.containsKey(walker.what);
        String last = TAG + walker.turn, now = TAG + (walker.turn = (walker.turn + 1) % 3);
        ModelFx[] parts = giant ? new ModelFx[]{MATTERS.get(walker.what).body, MATTERS.get(walker.what).light} : new ModelFx[]{ELEMENTS.getOrDefault(walker.what, ELEMENTS.get("force")).body};
        for (ModelFx part : parts)
            ParticleShapes.modelOnTurning(sl, moves.apply(part.scale(walker.size)).tag(now).lifetime(ticks + LAP).shownWhileHidden(), walker.body, Vec3.ZERO, 0, 0, 0);
        Later.run(sl, 1, () -> ParticleShapes.clearModels(sl, walker.body, last));
    }

    /** After so many ticks its next piece, unless something else began (a blow) or it is over. */
    private static void next(ServerLevel sl, Walker walker, int ticks) {
        Object mine = new Object();
        walker.run = mine;
        Later.run(sl, ticks, () -> {
            if (walker.run != mine || WALKERS.get(walker.body.getUUID()) != walker) return;
            if (!walker.body.isAlive() || walker.body.isRemoved() || walker.body.level() != sl || sl.getGameTime() >= walker.until + 40) {
                WALKERS.remove(walker.body.getUUID(), walker);
                return;
            }
            piece(sl, walker);
        });
    }

    private static void clear(ServerLevel sl, Walker walker) {
        walker.run = new Object();
        for (int i = 0; i < 3; i++) ParticleShapes.clearModels(sl, walker.body, TAG + i);
    }

    // =========================
    // Shared with the other looks of key 7
    // =========================

    /** Out from a middle, 'turn' of a whole round (0 to 1). */
    static Vec3 out(double turn) {
        return new Vec3(Math.sin(turn * Math.TAU), 0, -Math.cos(turn * Math.TAU));
    }

    /** A ring of dust and a few puffs where something heavy lands. */
    static void dust(ServerLevel sl, Vec3 ground, float size, int rgb) {
        spreading(sl, ROUND_SMOKE.color(tint(190, rgb)).width(0.6f * Math.min(size, 3)).lifetime(12), ground, 0.3 * size, 1.5 * size);
        for (int i = 0; i < 6; i++) {
            Vec3 way = out(sl.getRandom().nextDouble());
            ParticleShapes.spawn(sl, tinted(PUFF, 170, rgb).size(0.17f * size).endSize(0.42f * size), ground.add(way.scale(0.4 * size)).add(0, 0.1, 0), way.scale(0.07 * size));
        }
    }

    /** The light of that colour behind something, its face to everyone. */
    static void shine(ServerLevel sl, Vec3 at, int rgb, float size, int ticks, int delay) {
        facing(sl, HALO.color(tint(210, rgb)).scale(size / 1.6f).delay(delay).lifetime(ticks).fade(3, ticks / 2).key(0, pose().scale(0.3f)).key(ticks / 3, pose().scale(1f), Ease.OUT), at);
    }

    /** Rays of that colour. */
    static void rays(ServerLevel sl, Vec3 at, int rgb, float size, int ticks, int delay) {
        facing(sl, RAYS.color(tint(220, rgb)).scale(size / 2.5f).delay(delay).lifetime(ticks).fade(2, ticks / 2).key(0, pose().scale(0.15f).roll(-16)).key(Math.min(8, ticks / 3), pose().scale(1f), Ease.OUT_BACK).key(ticks, pose().scale(0.85f).roll(20), Ease.IN_OUT), at);
    }
}
