package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

/**
 * Looks that many abilities share, ready to call from any class (visual only, nothing here hurts anyone):
 *
 *   SpellFx.steadyRing(sl, ground, 16.0, 0xF09CFFD2, 20, 0);      // a ring growing at one speed (goes with Spells.wave)
 *   SpellFx.blast(sl, center, 4.5, 0xFFB8FFD8, SPARK);            // an explosion in a color of your own
 *   SpellFx.homing(sl, GHOST, from, target, 12);                  // a model that flies into an entity and cannot miss
 *   SpellFx.overHead(sl, target, FEATHER, 3, "my_marks");         // a ring of small models over a head, one per mark
 *   SpellFx.circleUnder(sl, target, 1.2, 0xC0F5C211, 200, "my_curse");   // a rune circle that stays under an entity
 *   SpellFx.risingRings(sl, ground, 2.0, 2.2, 4, 0xE09CFFD2);     // rings climbing from the ground: something rises
 *   SpellFx.warningCircle(sl, ground, 4.0, 0xE0FF4A1A, 20);       // a turning rune circle: "something lands here"
 *   SpellFx.shockRing(sl, ground, 5.0, 0xF0FFE0B0, 9, 0);         // a ring racing outward along the ground
 *   SpellFx.fireBurst(sl, center, 3.5);                           // an explosion of fire
 *   SpellFx.bolt(sl, target.position());                          // a bolt of lightning that only looks and sounds like one
 *   SpellFx.tether(sl, THREAD, player, target, 100);              // a line that keeps joining two entities for 5 seconds
 *   SpellFx.tether(sl, THREAD, () -> SpellFx.handOf(player, sl), () -> SpellFx.topOf(target, sl), 100);   // ...hand to head
 *   SpellFx.markFor(viewer, enemy, 0xFFB8B0FF, 60);               // an outline round an entity that only 'viewer' sees
 *   Spells.sound(sl, at, SoundEvents.WOODEN_DOOR_OPEN, 1f, SpellFx.wobble(0.8f));   // a pitch that is never quite the same
 *   at.add(SpellFx.jitter(0.4))                                   // a point a little way off in a random direction
 *   SpellFx.soundFor(player, at, ModSounds.STARS_KEY_TURN, 0.5f, 1.2f);   // a sound only one player hears
 *   SpellFx.soundFrom(player, singer, SONG, 1f, 1f);              // ...one that goes with whoever it comes from
 *   SpellFx.stopSoundFor(player, HELD_NOTE);                      // ...and one they hear no longer
 *
 * Colors are ARGB (0xAARRGGBB); the alpha is how strong it is.
 * The models are the shared ones from models/model_fx/ (see docs/MODEL_FX.md).
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
public final class SpellFx {

    // flat plates, one block wide and white: .scale(...) is their width in blocks, .color(...) tints them
    public static final ModelFx RUNE_CIRCLE = ModelFx.of("rune_circle").glow().unshaded().seeThrough();
    public static final ModelFx SHOCK_RING = ModelFx.of("shock_ring").glow().unshaded().seeThrough();
    /** The flash of an explosion, about 1 block wide. */
    public static final ModelFx FIRE_BLAST = ModelFx.of("fire_blast").pivot(8, 8, 8).glow().unshaded().seeThrough();
    /** Flames, 1 block wide and 2 tall, animated. Stretch them with .scale(width, height / 2, width). */
    public static final ModelFx FLAMES = ModelFx.of("flame_pillar").glow().unshaded().seeThrough();

    public static final ParticleFx FIRE_EMBER = ParticleFx.of("fx/glow")
            .color(0xFFFFB04A).endColor(0x00C01810)
            .size(0.11f).endSize(0.03f).sizeRandom(0.4f)
            .lifetime(14, 10).gravity(-0.03f).friction(0.9f)
            .glow();
    public static final ParticleFx FIRE_SMOKE = ParticleFx.of("fx/smoke")
            .color(0xA0241818).endColor(0x00100808)
            .size(0.35f).endSize(1.0f).sizeRandom(0.3f)
            .lifetime(28, 14).gravity(-0.03f).friction(0.9f)
            .spin(2f).randomRotation();

    /** How often a tether is drawn again, in ticks. */
    private static final int TETHER_STEP = 2;

    private SpellFx() {}

    /** A ring racing outward along the ground until it is 'radius' wide. */
    public static void shockRing(ServerLevel sl, Vec3 ground, double radius, int color, int ticks, int delay) {
        ModelFx ring = SHOCK_RING.color(color).delay(delay).lifetime(ticks)
                .key(0, ModelFx.pose().scale(0.6f))
                .key(ticks, ModelFx.pose().scale((float) (radius * 2.0)), ModelFx.Ease.OUT)
                .during(0, ticks, ModelFx.pose().alpha(0f), ModelFx.Ease.IN);        // stays bright, fades at the end
        ParticleShapes.model(sl, ring, ground.add(0, 0.07, 0), sl.getRandom().nextFloat() * 360f, 0f, 0f);
    }

    /**
     * Like shockRing, but it grows at the same speed all the way instead of slowing down. Use it when something
     * must keep pace with the ring: Spells.wave(...) with the same radius and ticks hurts each enemy exactly
     * when this ring touches it.
     */
    public static void steadyRing(ServerLevel sl, Vec3 ground, double radius, int color, int ticks, int delay) {
        ModelFx ring = SHOCK_RING.color(color).delay(delay).lifetime(ticks)
                .key(0, ModelFx.pose().scale(1f))
                .key(ticks, ModelFx.pose().scale((float) (radius * 2.0)))
                .during(0, ticks, ModelFx.pose().alpha(0f), ModelFx.Ease.IN);        // stays bright, fades at the end
        ParticleShapes.model(sl, ring, ground.add(0, 0.07, 0), sl.getRandom().nextFloat() * 360f, 0f, 0f);
    }

    /** A ring closing in on a point from 'radius' away (the opposite of shockRing): something is being drawn in. */
    public static void closingRing(ServerLevel sl, Vec3 ground, double radius, int color, int ticks, int delay) {
        ModelFx ring = SHOCK_RING.color(color).delay(delay).lifetime(ticks)
                .key(0, ModelFx.pose().scale((float) (radius * 2.0)).alpha(0f))
                .key(ticks, ModelFx.pose().scale(0.6f).alpha(1f), ModelFx.Ease.IN);
        ParticleShapes.model(sl, ring, ground.add(0, 0.07, 0), sl.getRandom().nextFloat() * 360f, 0f, 0f);
    }

    /** The turning rune circle that marks where something is about to land. */
    public static void warningCircle(ServerLevel sl, Vec3 ground, double radius, int color, int ticks) {
        runeCircle(sl, ground, radius, color, ticks, 5f);
    }

    /** A rune circle 'radius' wide lying on the ground for 'ticks' ticks, turning 'spin' degrees per tick. */
    public static void runeCircle(ServerLevel sl, Vec3 ground, double radius, int color, int ticks, float spin) {
        ModelFx circle = RUNE_CIRCLE.color(color).scale((float) (radius * 2.0)).lifetime(ticks).fade(0, Math.min(8, ticks / 2)).spin(spin)
                .key(0, ModelFx.pose().scale(0.3f).alpha(0f))
                .key(5, ModelFx.pose().scale(1f).alpha(1f), ModelFx.Ease.OUT_BACK);
        ParticleShapes.model(sl, circle, ground.add(0, 0.05, 0), sl.getRandom().nextFloat() * 360f, 0f, 0f);
    }

    /**
     * 'count' rings one above the other, from the ground up to 'height', each a little later and a little
     * narrower than the one below: something rises, is lifted, comes back. 'radius' is the lowest ring's.
     */
    public static void risingRings(ServerLevel sl, Vec3 ground, double radius, double height, int count, int color) {
        for (int i = 0; i < count; i++) {
            double part = count <= 1 ? 0.0 : (double) i / (count - 1);
            shockRing(sl, ground.add(0, height * part, 0), radius * (1.0 - 0.4 * part), color, 10, i * 3);
        }
    }

    /**
     * A blast in a color of your own: a ball of light swelling and fading, a ring and smoke, and 'spark'
     * particles thrown out of it (null = none). fireBurst below is the fire-colored one.
     */
    public static void blast(ServerLevel sl, Vec3 center, double radius, int color, ParticleFx spark) {
        ModelFx flash = FIRE_BLAST.color(color | 0xFF000000).spin(25f).lifetime(8)
                .key(0, ModelFx.pose().scale(0.8f))
                .key(8, ModelFx.pose().scale((float) (radius * 1.8)), ModelFx.Ease.OUT)   // ends about as wide as the blast
                .during(2, 8, ModelFx.pose().alpha(0f));
        ParticleShapes.model(sl, flash, center, sl.getRandom().nextFloat() * 360f, 0f, 0f);
        shockRing(sl, center.add(0, -0.3, 0), radius * 1.1, color, 8, 0);
        if (spark != null) ParticleShapes.burst(sl, spark, center, (int) (radius * 9), 0.1, 0.12 + radius * 0.08);
        ParticleShapes.burst(sl, FIRE_SMOKE, center, (int) (radius * 3), 0.03, 0.12);
    }

    /** A burst of fire: a ball of flame swelling and fading, a ring, embers and smoke. */
    public static void fireBurst(ServerLevel sl, Vec3 center, double radius) {
        ModelFx flash = FIRE_BLAST.spin(25f).lifetime(8)
                .key(0, ModelFx.pose().scale(0.8f))
                .key(8, ModelFx.pose().scale((float) (radius * 1.8)), ModelFx.Ease.OUT)   // ends about as wide as the burst
                .during(2, 8, ModelFx.pose().alpha(0f));
        ParticleShapes.model(sl, flash, center, sl.getRandom().nextFloat() * 360f, 0f, 0f);
        shockRing(sl, center.add(0, -0.3, 0), radius * 1.1, 0xE0FFB060, 8, 0);
        ParticleShapes.burst(sl, FIRE_EMBER, center, (int) (radius * 10), 0.1, 0.12 + radius * 0.08);
        ParticleShapes.burst(sl, FIRE_SMOKE, center, (int) (radius * 3), 0.03, 0.12);
    }

    // =========================
    // Models on an entity
    // =========================

    /**
     * A model that flies from 'from' INTO an entity and cannot miss: it is stuck to the target and only its keys
     * bring it in, so when the target runs, the model's whole way moves with it. It arrives after 'ticks' ticks,
     * slowly at first and then faster; do the hit with Later.run(sl, ticks, ...).
     *
     * Give it a model whose own keys do not move it (frames, turning and fading are fine) and a lifetime a
     * little longer than 'ticks'. Its front (north in Blockbench) faces the target, its pivot ends at the
     * target's feet. To let it go on through the target as it fades, add
     * .during(ticks, ticks + 6, ModelFx.pose().forward(1f)) to the model.
     *
     *   SpellFx.homing(sl, GHOST.lifetime(18).fade(3, 6), from, target, 12);
     *   Later.run(sl, 12, () -> { if (target.isAlive()) Spells.strike(player, target, 12f); });
     */
    public static void homing(ServerLevel sl, ModelFx model, Vec3 from, Entity target, int ticks) {
        Vec3 toTarget = target.position().subtract(from);
        float away = (float) Math.sqrt(toTarget.x * toTarget.x + toTarget.z * toTarget.z);
        // (one that starts right on its target has no direction: it faces the way the target does)
        float yaw = away < 0.1f ? target.getYRot() : Spells.yawOf(toTarget);

        ModelFx flying = model
                .during(0, 0, ModelFx.pose().forward(-away).up((float) -toTarget.y))     // where it starts, seen from the target
                .during(0, Math.max(1, ticks), ModelFx.pose().forward(0f).up(0f), ModelFx.Ease.IN);
        ParticleShapes.modelOn(sl, flying, target, Vec3.ZERO, yaw, 0f, 0f);
    }

    /**
     * A rune circle that stays under an entity and goes where it goes: the mark of someone cursed, warded or
     * chosen. 'radius' in blocks. 'tag' is its name: calling this again with the same tag replaces the circle
     * (another color or size as the mark grows), and ParticleShapes.clearModels(sl, entity, tag) takes it away.
     * It is gone by itself after 'ticks' ticks, or when the entity dies.
     *
     *   SpellFx.circleUnder(sl, enemy, 1.2, 0xC0F5C211, 200, "my_class_curse");
     */
    public static void circleUnder(ServerLevel sl, Entity entity, double radius, int color, int ticks, String tag) {
        ParticleShapes.clearModels(sl, entity, tag);
        ModelFx circle = RUNE_CIRCLE.color(color).scale((float) (radius * 2.0))
                .lifetime(ticks).fade(4, Math.min(8, ticks / 2)).spin(3f).tag(tag);
        ParticleShapes.modelOn(sl, circle, entity, new Vec3(0, 0.07, 0), sl.getRandom().nextFloat() * 360f, 0f, 0f);
    }

    /**
     * 'count' copies of a small model in a ring over an entity's head: one for each mark, stack or charge it
     * carries (see status/Marks). Calling it again with the same tag replaces the ring; count 0 removes it.
     * They vanish by themselves when the model's lifetime is over, so give the model the lifetime of the marks.
     *
     *   int hits = Marks.add(target, "my_class_hits", 10, 300);
     *   SpellFx.overHead(sl, target, FEATHER.lifetime(300), hits, "my_class_hits");
     */
    public static void overHead(ServerLevel sl, Entity entity, ModelFx model, int count, String tag) {
        ParticleShapes.clearModels(sl, entity, tag);
        ModelFx one = model.tag(tag);
        double radius = count <= 1 ? 0.0 : Math.max(0.3, entity.getBbWidth() * 0.5);
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2 * i / count;
            Vec3 offset = new Vec3(Math.cos(angle) * radius, entity.getBbHeight() + 0.45, Math.sin(angle) * radius);
            ParticleShapes.modelOn(sl, one, entity, offset, 0f, 0f, 0f);
        }
    }

    // =========================
    // Marks only one player sees
    // =========================

    private static final ParticleFx MARK_DOT = ParticleFx.of("fx/glow")
            .size(0.06f).endSize(0.05f).lifetime(7, 0).gravity(0f).friction(0f).glow();

    /**
     * An outline of small glowing points round an entity's box that only 'viewer' sees, redrawn every 5 ticks for
     * 'ticks' ticks (the "only you see it" of a sight ability: True Sight's outlines, a prayer heard, a hunter's
     * quarry). It stops early when the entity dies or leaves the viewer's world. Particles are drawn through walls,
     * so the outline shows behind blocks too.
     *
     *   SpellFx.markFor(viewer, enemy, 0xFFB8B0FF, 60);
     */
    public static void markFor(ServerPlayer viewer, Entity entity, int color, int ticks) {
        if (!(viewer.level() instanceof ServerLevel sl) || entity == null) return;
        ParticleFx dot = MARK_DOT.color(color).endColor(color & 0x00FFFFFF);
        Later.times(sl, 0, 5, (Math.max(1, ticks) + 4) / 5, i -> {      // every 5 ticks while 'ticks' lasts
            if (!entity.isAlive() || entity.level() != viewer.level() || viewer.hasDisconnected()) return;
            outline(viewer, dot, entity);
        });
    }

    /** One drawing of the outline: the four upright edges of its box and a ring round its top and its feet. */
    private static void outline(ServerPlayer viewer, ParticleFx dot, Entity entity) {
        net.minecraft.world.phys.AABB box = entity.getBoundingBox().inflate(0.08);
        double w = box.getXsize(), h = box.getYsize(), d = box.getZsize();
        int up = Math.max(2, (int) Math.ceil(h / 0.3));
        int across = Math.max(2, (int) Math.ceil(Math.max(w, d) / 0.3));
        for (double[] corner : new double[][]{{box.minX, box.minZ}, {box.maxX, box.minZ}, {box.minX, box.maxZ}, {box.maxX, box.maxZ}}) {
            for (int i = 0; i <= up; i++) {
                ParticleShapes.spawnFor(viewer, dot, new Vec3(corner[0], box.minY + h * i / up, corner[1]), Vec3.ZERO);
            }
        }
        for (double y : new double[]{box.minY, box.maxY}) {
            for (int i = 1; i < across; i++) {
                double f = (double) i / across;
                ParticleShapes.spawnFor(viewer, dot, new Vec3(box.minX + w * f, y, box.minZ), Vec3.ZERO);
                ParticleShapes.spawnFor(viewer, dot, new Vec3(box.minX + w * f, y, box.maxZ), Vec3.ZERO);
                ParticleShapes.spawnFor(viewer, dot, new Vec3(box.minX, y, box.minZ + d * f), Vec3.ZERO);
                ParticleShapes.spawnFor(viewer, dot, new Vec3(box.maxX, y, box.minZ + d * f), Vec3.ZERO);
            }
        }
    }

    // =========================
    // Tethers: a line that follows two moving things
    // =========================

    /**
     * Draws 'line' (a SlashFx.line) from one point to another again and again for 'ticks' ticks. The two ends are
     * asked for every time, so the line follows whatever they are attached to. When either returns null the line is
     * gone for good (the thread snapped).
     *
     *   SpellFx.tether(sl, THREAD, () -> player.isAlive() ? player.getEyePosition() : null, () -> anchor, 60);
     */
    public static void tether(ServerLevel sl, SlashFx line, Supplier<Vec3> from, Supplier<Vec3> to, int ticks) {
        Later.repeat(sl, TETHER_STEP, Math.max(1, ticks), tick -> {
            Vec3 a = from.get();
            Vec3 b = to.get();
            if (a == null || b == null) return false;
            // each copy lives a little longer than the gap to the next one, so the line never blinks
            ParticleShapes.slashBetween(sl, line.lifetime(TETHER_STEP * 3).sweep(1), a, b);
            return true;
        });
    }

    /** A tether between the middles of two entities. It ends when either dies, unloads or leaves this dimension. */
    public static void tether(ServerLevel sl, SlashFx line, Entity from, Entity to, int ticks) {
        tether(sl, line, () -> middleOf(from, sl), () -> middleOf(to, sl), ticks);
    }

    /** Lightning strikes here for the eye and the ear only: no fire, no harm, no charged creepers. The harm is yours to deal. */
    public static void bolt(ServerLevel sl, Vec3 at) {
        LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(sl, EntitySpawnReason.TRIGGERED);
        if (bolt == null) return;
        bolt.snapTo(at);
        bolt.setVisualOnly(true);
        sl.addFreshEntity(bolt);
    }

    // The three below give a tether its ends. Each returns null once the entity is dead, gone or in another
    // dimension, which is what ends the tether.

    /** The middle of an entity's body. */
    public static Vec3 middleOf(Entity entity, ServerLevel sl) {
        if (entity == null || !entity.isAlive() || entity.isRemoved() || entity.level() != sl) return null;
        return entity.getBoundingBox().getCenter();
    }

    /** The top of an entity's head. */
    public static Vec3 topOf(Entity entity, ServerLevel sl) {
        if (middleOf(entity, sl) == null) return null;
        return entity.position().add(0, entity.getBbHeight(), 0);
    }

    /** Where a player's right hand is. */
    public static Vec3 handOf(LivingEntity player, ServerLevel sl) {
        if (middleOf(player, sl) == null) return null;
        return player.getEyePosition().add(Spells.rightOf(player).scale(0.3)).add(0, -0.4, 0);
    }


    // =========================
    // Small random touches and private sounds
    // =========================

    /** 'pitch' changed by up to 5% either way, so a sound played again and again never sounds quite the same. */
    public static float wobble(float pitch) {
        return pitch * (0.95f + ThreadLocalRandom.current().nextFloat() * 0.1f);
    }

    /** 'pitch' changed by up to 'spread' either way (0.08f = up to 8% lower or higher). */
    public static float wobble(float pitch, float spread) {
        return pitch * (1f - spread + ThreadLocalRandom.current().nextFloat() * spread * 2f);
    }

    /** A random offset of up to 'size' blocks along each axis: add it to a point to scatter things round it. */
    public static Vec3 jitter(double size) {
        if (size <= 0) return Vec3.ZERO;                              // (and never -0.0, which is not Vec3.ZERO)
        ThreadLocalRandom r = ThreadLocalRandom.current();
        return new Vec3((r.nextDouble() - 0.5) * 2 * size, (r.nextDouble() - 0.5) * 2 * size, (r.nextDouble() - 0.5) * 2 * size);
    }

    /** A sound at 'at' that only 'player' hears (as a player sound). Nothing happens for a player with no connection. */
    public static void soundFor(ServerPlayer player, Vec3 at, SoundEvent sound, float volume, float pitch) {
        if (player.connection == null) return;
        player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound),
                SoundSource.PLAYERS, at.x, at.y, at.z, volume, pitch, player.getRandom().nextLong()));
    }

    /** The same, for a sound from ModSounds (or anything else that hands out a SoundEvent). */
    public static void soundFor(ServerPlayer player, Vec3 at, Supplier<? extends SoundEvent> sound, float volume, float pitch) {
        soundFor(player, at, sound.get(), volume, pitch);
    }

    /** A sound that goes with 'from' as long as it lasts, heard by 'player' alone: music someone plays while they walk, a loop round them. */
    public static void soundFrom(ServerPlayer player, Entity from, SoundEvent sound, float volume, float pitch) {
        if (player.connection == null || from.level() != player.level()) return;
        player.connection.send(new ClientboundSoundEntityPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), SoundSource.PLAYERS, from, volume, pitch,
                player.getRandom().nextLong()));
    }

    /** This player hears that sound no longer, whoever plays it and wherever: a held note or a loop that is broken off before its end. */
    public static void stopSoundFor(ServerPlayer player, SoundEvent sound) {
        Identifier name = BuiltInRegistries.SOUND_EVENT.getKey(sound);
        if (player.connection == null || name == null) return;                                     // (no name would silence everything)
        player.connection.send(new ClientboundStopSoundPacket(name, null));
    }
}
