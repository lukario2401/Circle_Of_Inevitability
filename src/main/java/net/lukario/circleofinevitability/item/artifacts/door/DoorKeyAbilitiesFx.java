package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.key_of_stars.KeyOfStarsFx;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.RegistryObject;

import java.util.concurrent.ThreadLocalRandom;

/**
 * How the unsealed key's three hand abilities look and sound (DoorAmbush, DoorSwap, DoorSharpenedMemory). Only shows
 * things; the abilities do the work. Same starlight and gold as Open a Door (DoorTeleportFx), but smaller, quicker and
 * meaner: these are a fighter's doors, not a traveller's.
 *
 *   ambushIn(sl, player, from, seen)         a thin door snaps open and shut where they stood
 *   ambushOut(sl, player, target, seen)      a door slit opens at the creature's back and they step out of it
 *   armed(sl, player, ticks)                 a small gold key turns over their head while the double blow waits
 *   disarmed(sl, player)                     takes that key away
 *   backstab(sl, player, victim)             the doubled blow lands: a gold crack across the victim and a door slam
 *   swap(sl, player, playerFrom, other, otherFrom, seen)   two doors face each other, a thread of starlight between them
 *   sharpened(sl, player, victim)            a seen ability's hit, sharpened: shards of starlight off the victim
 *   sharpenedCast(sl, player)                a sharpened cast leaves: a keen ring round the keyhole of the cast
 *   refused(player)                          the barred-door flicker only they see (DoorTeleportFx.refused)
 *
 * Every display takes 'seen' where the bearer may be in the spirit world (DoorHidden): unseen, only they get it.
 */
public final class DoorKeyAbilitiesFx {

    private DoorKeyAbilitiesFx() {}

    // Colours (ARGB), the Door's own
    static final int STARLIGHT = 0xFF9DB4FF;
    static final int STAR_WHITE = 0xFFE8EEFF;
    static final int GOLD = 0xFFFFD98A;
    static final int DOOR_GOLD = 0xFFFFE6B0;
    static final int KEEN = 0xFFCFE0FF;                      // Sharpened Memory: a colder, sharper white-blue

    /** The tag on the key that turns over an armed bearer's head, so it can be taken away when the blow lands. */
    static final String ARMED_TAG = "door_ambush_armed";

    private static final ParticleFx MOTE = ParticleFx.of("fx/glow")
            .color(0xFFE8EEFF).endColor(0x009DB4FF)
            .size(0.08f).endSize(0.02f).sizeRandom(0.4f)
            .lifetime(18, 8).gravity(-0.01f).friction(0.9f).glow();
    private static final ParticleFx GOLD_MOTE = ParticleFx.of("fx/glow")
            .color(0xFFFFE7A8).endColor(0x00C8962A)
            .size(0.08f).endSize(0.02f).sizeRandom(0.4f)
            .lifetime(18, 8).gravity(-0.015f).friction(0.9f).glow();
    private static final ParticleFx TWINKLE = ParticleFx.of("fx/star4")
            .color(0xFFFFFFFF).endColor(0x009DB4FF)
            .size(0.12f).endSize(0.02f).sizeRandom(0.5f)
            .lifetime(14, 8).gravity(0f).friction(0.88f).glow().spin(10f).randomRotation();
    private static final ParticleFx GOLD_TWINKLE = ParticleFx.of("fx/star4")
            .color(0xFFFFF0C8).endColor(0x00FFD98A)
            .size(0.12f).endSize(0.02f).sizeRandom(0.5f)
            .lifetime(14, 8).gravity(0f).friction(0.88f).glow().spin(-10f).randomRotation();
    private static final ParticleFx DOOR_SPARK = ParticleFx.of("fx/star_door")
            .color(0xFFFFE6B0).endColor(0x002A2A6E)
            .size(0.11f).endSize(0.06f).sizeRandom(0.3f)
            .lifetime(16, 6).gravity(-0.01f).friction(0.88f).glow().spin(6f).randomRotation();
    private static final ParticleFx SHARD = ParticleFx.of("fx/star4")
            .color(0xFFCFE0FF).endColor(0x006A8CFF)
            .size(0.15f).endSize(0.01f).sizeRandom(0.4f)
            .lifetime(10, 6).gravity(0.02f).friction(0.84f).glow().spin(24f).randomRotation();

    // =========================
    // Ambush Door
    // =========================

    /** Where they stood: a thin door snaps open under their feet and shuts on them in four ticks. */
    public static void ambushIn(ServerLevel sl, ServerPlayer player, Vec3 from, boolean seen) {
        float yaw = player.getYRot();
        if (seen) {
            door(sl, from, yaw, 1.2f, DOOR_GOLD, 2, 5, 12, 0);
            ParticleShapes.burst(sl, DOOR_SPARK, from.add(0, 1, 0), 8, 0.03, 0.1);
            ParticleShapes.burst(sl, MOTE, from.add(0, 1, 0), 10, 0.04, 0.12);
            sound(sl, from, ModSounds.STARS_KEY_TURN, 0.7f, wobble(1.35f));
            Later.run(sl, 2, () -> sound(sl, from, ModSounds.STARS_DOOR_STEP, 0.9f, wobble(1.25f)));
        } else {
            for (int i = 0; i < 6; i++) ParticleShapes.spawnFor(player, TWINKLE, from.add(0, 1, 0).add(jitter(0.4)), jitter(0.04));
            soundFor(player, from, ModSounds.STARS_DOOR_STEP, 0.5f, wobble(1.3f));
        }
    }

    /**
     * At the creature's back: a narrow door of gold-edged starlight opens facing the same way as the creature, they
     * come out of it, it slams behind them, and a hairline of gold crosses the creature's back where the blow will land.
     */
    public static void ambushOut(ServerLevel sl, ServerPlayer player, LivingEntity target, boolean seen) {
        Vec3 at = player.position();
        float yaw = player.getYRot();
        Vec3 behind = at.subtract(DoorTeleportFx.ahead(yaw).scale(0.55));
        if (seen) {
            door(sl, behind, yaw, 1.35f, DOOR_GOLD, 2, 8, 18, 0);
            door(sl, behind.subtract(DoorTeleportFx.ahead(yaw).scale(0.5)), yaw, 1.1f, 0x909DB4FF, 3, 7, 14, 1);
            ParticleShapes.burst(sl, GOLD_MOTE, at.add(0, 1, 0), 12, 0.05, 0.14);
            ParticleShapes.burst(sl, DOOR_SPARK, behind.add(0, 1.1, 0), 8, 0.04, 0.12);
            if (target != null && target.isAlive()) {
                Vec3 back = target.position().add(0, target.getBbHeight() * 0.6, 0);
                ModelFx crack = KeyOfStarsFx.SPACE_TEAR.color(0xE0FFE6B0).scale(0.45f).lifetime(14).fade(1, 8)
                        .key(0, ModelFx.pose().scale(0.1f).alpha(0f))
                        .key(3, ModelFx.pose().scale(1f).alpha(1f), Ease.OUT_BACK);
                ParticleShapes.model(sl, crack, back, yaw, 0f, 90f);
            }
            sound(sl, at, ModSounds.STARS_TRAVELERS_ARRIVE, 0.9f, wobble(1.4f));
            Later.run(sl, 7, () -> sound(sl, behind, SoundEvents.WOODEN_DOOR_CLOSE, 0.8f, wobble(0.7f)));
        } else {
            for (int i = 0; i < 8; i++) ParticleShapes.spawnFor(player, GOLD_TWINKLE, at.add(0, 1, 0).add(jitter(0.5)), jitter(0.05));
            soundFor(player, at, ModSounds.STARS_TRAVELERS_ARRIVE, 0.5f, wobble(1.4f));
        }
    }

    /** While the double blow waits: a small gold key turns slowly over their head (everyone sees it: it is a threat). */
    public static void armed(ServerLevel sl, ServerPlayer player, int ticks) {
        ModelFx key = KeyOfStarsFx.STAR_KEY.color(0xFFFFE7A8).scale(0.32f).lifetime(Math.max(10, ticks)).fade(4, 6)
                .spin(6f).tag(ARMED_TAG);
        ParticleShapes.modelOnHead(sl, key, player, 0.35, 0f, 0f, 0f);
        soundFor(player, player.position(), ModSounds.STARS_KEY_TURN, 0.4f, wobble(1.8f));
    }

    /** The double blow landed or ran out: the key over their head goes. */
    public static void disarmed(ServerLevel sl, ServerPlayer player) {
        ParticleShapes.clearModels(sl, player, ARMED_TAG);
    }

    /** The doubled blow lands from behind: a door slams in the victim's back, gold cracks open and close across it. */
    public static void backstab(ServerLevel sl, ServerPlayer player, LivingEntity victim) {
        Vec3 middle = victim.position().add(0, victim.getBbHeight() * 0.55, 0);
        float yaw = player.getYRot();
        ModelFx slam = KeyOfStarsFx.CLOSED_DOOR.color(0xD0FFE6B0).scale(0.8f).lifetime(10).fade(0, 6)
                .key(0, ModelFx.pose().scale(1.4f).alpha(0f))
                .key(2, ModelFx.pose().scale(1f).alpha(1f), Ease.OUT)
                .key(10, ModelFx.pose().scale(0.8f).alpha(0f), Ease.IN);
        ParticleShapes.model(sl, slam, middle.subtract(DoorTeleportFx.ahead(yaw).scale(0.3)), yaw, 0f, 0f);
        ModelFx crack = KeyOfStarsFx.SPACE_TEAR.color(0xFFFFE6B0).scale(0.7f).lifetime(12).fade(0, 8)
                .key(0, ModelFx.pose().scale(0.3f).alpha(1f))
                .key(3, ModelFx.pose().scale(1.15f), Ease.OUT_BACK);
        ParticleShapes.model(sl, crack, middle, yaw, 0f, 45f);
        ParticleShapes.burst(sl, GOLD_TWINKLE, middle, 10, 0.08, 0.22);
        ParticleShapes.burst(sl, DOOR_SPARK, middle, 6, 0.05, 0.15);
        sound(sl, middle, SoundEvents.PLAYER_ATTACK_CRIT, 1.0f, wobble(0.8f));
        sound(sl, middle, SoundEvents.WOODEN_DOOR_CLOSE, 1.0f, wobble(0.55f));
        Later.run(sl, 2, () -> sound(sl, middle, ModSounds.STARS_KEY_TURN, 0.8f, wobble(0.7f)));
        disarmed(sl, player);
    }

    // =========================
    // Swap Places
    // =========================

    /**
     * They and the other trade places: a door opens where each stood, facing the other's, a thread of starlight runs
     * between the two doors and both shut. Played after both moved; 'playerFrom' and 'otherFrom' are where they stood.
     */
    public static void swap(ServerLevel sl, ServerPlayer player, Vec3 playerFrom, LivingEntity other, Vec3 otherFrom, boolean seen) {
        Vec3 a = playerFrom, b = otherFrom;
        Vec3 way = b.subtract(a);
        float yawAB = Spells.yawOf(way.lengthSqr() < 1.0E-4 ? Spells.flatLook(player) : way);
        if (seen) {
            door(sl, a, yawAB, 1.4f, DOOR_GOLD, 2, 8, 16, 0);
            door(sl, b, yawAB + 180f, Math.max(1.0f, Math.min(2.4f, other.getBbHeight() * 0.75f)), 0xE09DB4FF, 2, 8, 16, 0);
            Vec3 mid = a.add(0, 1, 0);
            Vec3 end = b.add(0, Math.max(0.6, other.getBbHeight() * 0.5), 0);
            ParticleShapes.line(sl, MOTE, mid, end, 2.0);
            ParticleShapes.line(sl, GOLD_MOTE, mid.add(0, 0.2, 0), end.add(0, 0.2, 0), 1.2);
            SpellFx.closingRing(sl, a, 1.6, 0xA0FFE6B0, 10, 0);
            SpellFx.closingRing(sl, b, 1.6, 0xA09DB4FF, 10, 0);
            ParticleShapes.burst(sl, TWINKLE, mid, 8, 0.04, 0.12);
            ParticleShapes.burst(sl, TWINKLE, end, 8, 0.04, 0.12);
            sound(sl, a, ModSounds.STARS_BLINK, 0.9f, wobble(1.1f));
            sound(sl, b, ModSounds.STARS_BLINK, 0.9f, wobble(0.9f));
            Later.run(sl, 6, () -> {
                sound(sl, a, SoundEvents.WOODEN_DOOR_CLOSE, 0.6f, wobble(0.8f));
                sound(sl, b, SoundEvents.WOODEN_DOOR_CLOSE, 0.6f, wobble(0.7f));
            });
        } else {
            for (int i = 0; i < 8; i++) ParticleShapes.spawnFor(player, TWINKLE, player.position().add(0, 1, 0).add(jitter(0.5)), jitter(0.04));
            soundFor(player, player.position(), ModSounds.STARS_BLINK, 0.5f, wobble(1.1f));
        }
    }

    // =========================
    // Sharpened Memory
    // =========================

    /** A sharpened hit: a few cold shards break off the victim (at most once every few ticks each, see DoorSharpenedMemory). */
    public static void sharpened(ServerLevel sl, ServerPlayer player, LivingEntity victim) {
        Vec3 middle = victim.position().add(0, victim.getBbHeight() * 0.6, 0);
        ParticleShapes.burst(sl, SHARD, middle, 7, 0.1, 0.25);
        ParticleShapes.burst(sl, TWINKLE, middle, 3, 0.04, 0.1);
        sound(sl, middle, SoundEvents.AMETHYST_BLOCK_HIT, 0.8f, wobble(1.7f));
    }

    /** A cast through the key in its key form: a keen ring of starlight closes on the keyhole the cast comes out of. */
    public static void sharpenedCast(ServerLevel sl, ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        Vec3 at = player.getEyePosition().add(look.scale(0.9)).subtract(0, 0.15, 0);
        ModelFx ring = KeyOfStarsFx.SEAL_RING.color(0xC0CFE0FF).scale(0.9f).lifetime(10).fade(0, 6).spin(18f)
                .key(0, ModelFx.pose().scale(1.6f).alpha(0f))
                .key(4, ModelFx.pose().scale(0.7f).alpha(1f), Ease.OUT);
        ParticleShapes.modelFacing(sl, ring, at, look);
        ParticleShapes.burst(sl, SHARD, at, 6, 0.06, 0.16);
        sound(sl, at, SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, wobble(1.95f));
    }

    // =========================
    // Refused
    // =========================

    /** The barred-door flicker (only they see and hear it). */
    public static void refused(ServerPlayer player) {
        DoorTeleportFx.refused(player);
    }

    // =========================
    // Shared pieces
    // =========================

    /** A door: frame and leaf grow in, the leaf swings open at 'opens', shuts at 'shuts', gone by 'ticks'. */
    private static void door(ServerLevel sl, Vec3 at, float yaw, float size, int color, int opens, int shuts, int ticks, int delay) {
        ModelFx frame = KeyOfStarsFx.DOOR_FRAME.color(color).scale(size).delay(delay).lifetime(ticks).fade(1, 6)
                .key(0, ModelFx.pose().scale(0.3f).alpha(0f))
                .key(opens, ModelFx.pose().scale(1f).alpha(1f), Ease.OUT_BACK);
        ModelFx leaf = KeyOfStarsFx.DOOR_LEAF.color(0xF0FFFFFF).scale(size).delay(delay).lifetime(ticks).fade(1, 6)
                .key(0, ModelFx.pose().scale(0.3f).alpha(0f))
                .key(opens, ModelFx.pose().scale(1f).alpha(1f).yaw(0f), Ease.OUT_BACK)
                .key(opens + 2, ModelFx.pose().yaw(-105f), Ease.OUT);
        if (shuts > opens + 2) leaf = leaf.key(shuts, ModelFx.pose().yaw(-105f)).key(shuts + 2, ModelFx.pose().yaw(0f), Ease.IN);
        ParticleShapes.model(sl, frame, at, yaw, 0f, 0f);
        ParticleShapes.model(sl, leaf, at, yaw, 0f, 0f);
    }

    private static void sound(ServerLevel sl, Vec3 at, RegistryObject<SoundEvent> sound, float volume, float pitch) {
        Spells.sound(sl, at, sound.get(), volume, pitch);
    }

    private static void sound(ServerLevel sl, Vec3 at, SoundEvent sound, float volume, float pitch) {
        Spells.sound(sl, at, sound, volume, pitch);
    }

    private static void soundFor(ServerPlayer player, Vec3 at, RegistryObject<SoundEvent> sound, float volume, float pitch) {
        player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound.get()),
                SoundSource.PLAYERS, at.x, at.y, at.z, volume, pitch, player.getRandom().nextLong()));
    }

    private static float wobble(float pitch) {
        return pitch * (0.95f + ThreadLocalRandom.current().nextFloat() * 0.1f);
    }

    private static Vec3 jitter(double size) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        return new Vec3((r.nextDouble() - 0.5) * 2 * size, (r.nextDouble() - 0.5) * 2 * size, (r.nextDouble() - 0.5) * 2 * size);
    }
}
