package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.key_of_stars.KeyOfStarsFx;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.RegistryObject;

/**
 * What the stillness price looks and sounds like (DoorStillness decides when). The doors are the Key of Stars
 * Pathway's own Door models (KeyOfStarsFx.DOOR_FRAME / DOOR_LEAF) and its sounds (ModSounds.STARS_...):
 *
 *   standing still   a door outline fades in on the floor under them (everyone nearby sees it); a key turns once a
 *                    second, higher and faster at the end; the screen timer (client/door/DoorStillnessHud)
 *   the drop         the floor door swings down like a trapdoor and they are gone in a puff of starlight
 *   below the world  one golden Door stands open in the dark; a thread of starlight leads to it, a pillar of motes
 *                    marks it and soft footsteps come from its direction every few seconds; the screen shows an arrow,
 *                    the distance and the time left
 *   the way back     the exit Door shuts behind them and they step out where they stood
 */
public final class DoorStillnessFx {

    /** The colors: the Pathway's pale starlight, the warning red, the exit's gold, the dark of the void. */
    static final int STARLIGHT = 0xFF9DB4FF, WARNING = 0xFFE05A6A, GOLD = 0xFFFFD98A, VOID = 0xFF0E0C2A;

    private static final ParticleFx STAR_MOTE = ParticleFx.of("fx/glow")
            .color(0xFFE8EEFF).endColor(0x009DB4FF)
            .size(0.08f).endSize(0.02f).sizeRandom(0.4f)
            .lifetime(22, 10).gravity(-0.01f).friction(0.92f).glow();
    private static final ParticleFx GOLD_MOTE = ParticleFx.of("fx/glow")
            .color(0xFFFFE7A8).endColor(0x00C8962A)
            .size(0.09f).endSize(0.03f).sizeRandom(0.4f)
            .lifetime(30, 10).gravity(-0.02f).friction(0.94f).glow();
    private static final ParticleFx THREAD = ParticleFx.of("fx/glow")
            .color(0xC0FFE7A8).endColor(0x00FFD98A)
            .size(0.05f).endSize(0.02f)
            .lifetime(16, 4).gravity(0f).friction(1f).glow();
    private static final ParticleFx DOOR_SPARK = ParticleFx.of("fx/star_door")
            .color(0xFFC8D4FF).endColor(0x002A2A6E)
            .size(0.12f).endSize(0.08f).sizeRandom(0.3f)
            .lifetime(20, 8).gravity(-0.01f).friction(0.9f).glow().spin(4f).randomRotation();
    private static final ParticleFx RED_SPARK = ParticleFx.of("fx/star_door")
            .color(0xFFFF8A8A).endColor(0x00701020)
            .size(0.12f).endSize(0.06f).sizeRandom(0.3f)
            .lifetime(18, 6).gravity(-0.03f).friction(0.9f).glow().spin(6f).randomRotation();
    private static final ParticleFx KEYHOLE = ParticleFx.of("fx/keyhole")
            .color(0xFFFFE7A8).endColor(0x00C8962A)
            .size(0.14f).endSize(0.1f)
            .lifetime(24, 4).gravity(-0.01f).friction(0.9f).glow();
    private static final ParticleFx CRACK = ParticleFx.of("fx/rift_crack")
            .color(0xFFE8EEFF).endColor(0x007A5AD8)
            .size(0.14f).endSize(0.08f).sizeRandom(0.4f)
            .lifetime(16, 6).gravity(0f).friction(0.85f).glow().randomRotation();

    private DoorStillnessFx() {}

    private static String floorTag(ServerPlayer p) { return "door_stillness_floor_" + p.getUUID(); }
    private static String exitTag(ServerPlayer p) { return "door_stillness_exit_" + p.getUUID(); }

    // =====================================================================================
    // The timer
    // =====================================================================================

    static void showTimer(ServerPlayer p, int secondsLeft) {
        DoorStillness.send(p, DoorStillnessPacket.countdown(secondsLeft * 20, DoorStillness.TIMER_SECONDS * 20));
    }

    static void hideTimer(ServerPlayer p) {
        DoorStillness.send(p, DoorStillnessPacket.hide());
        ParticleShapes.clearModels(p.level(), p.position(), floorTag(p));
    }

    /** The first warning, only for them: the floor feels thin. */
    static void whisper(ServerPlayer p) {
        p.sendOverlayMessage(DoorStillness.line("The floor under you feels thin. Keep moving.", ChatFormatting.GRAY));
        hear(p, p.position(), ModSounds.STARS_KEY_TURN, 0.35f, 0.6f);
        for (int i = 0; i < 4; i++) {
            Vec3 at = p.position().add((p.getRandom().nextDouble() - .5) * 1.4, 0.05, (p.getRandom().nextDouble() - .5) * 1.4);
            ParticleShapes.spawnFor(p, DOOR_SPARK, at, new Vec3(0, 0.03, 0));
        }
    }

    /** The timer appears: a door outline grows on the floor under them, for everyone to see. */
    static void timerStarted(ServerPlayer p) {
        ServerLevel level = (ServerLevel) p.level();
        p.sendOverlayMessage(DoorStillness.line("A Door is opening under you. Move!", ChatFormatting.RED));
        hear(p, p.position(), ModSounds.STARS_TEARING_WARN, 0.8f, 1.1f);
        int ticks = DoorStillness.TIMER_SECONDS * 20;
        Vec3 floor = p.position().add(0, 0.03, 0);
        ModelFx frame = KeyOfStarsFx.DOOR_FRAME.color(0xFFE05A6A).scale(0.9f).lifetime(ticks + 10).fade(0, 6)
                .key(0, ModelFx.pose().alpha(0f))
                .key(ticks, ModelFx.pose().alpha(1f), Ease.IN)
                .tag(floorTag(p));
        // lying flat (pitch 90), its middle under them
        ParticleShapes.model(level, frame, floor, p.getYRot(), 90f, 0f);
        SpellFx.shockRing(level, floor, 1.2, 0x80E05A6A, 10, 0);
    }

    /** Once a second while the timer runs: a key turning, quicker and higher towards the end, sparks from the floor. */
    static void tick(ServerPlayer p, int secondsLeft) {
        float urgency = 1f - (float) secondsLeft / DoorStillness.TIMER_SECONDS;
        hear(p, p.position(), ModSounds.STARS_KEY_TURN, 0.55f + urgency * 0.4f, 0.8f + urgency * 0.8f);
        if (secondsLeft <= 3) {
            hear(p, p.position(), ModSounds.STARS_LAYER_TEAR, 0.35f, 0.7f + (3 - secondsLeft) * 0.15f);
            p.sendOverlayMessage(DoorStillness.line(secondsLeft + "...", ChatFormatting.DARK_RED));
        }
        ServerLevel level = (ServerLevel) p.level();
        ParticleShapes.ring(level, secondsLeft <= 3 ? RED_SPARK : DOOR_SPARK, p.position().add(0, 0.05, 0),
                0.9 - urgency * 0.4, 6 + (int) (urgency * 8), -0.02);
    }

    /** They moved in time: the floor door fades, the key turns back. */
    static void timerBroken(ServerPlayer p) {
        DoorStillness.send(p, DoorStillnessPacket.shut());
        ParticleShapes.clearModels(p.level(), p.position(), floorTag(p));
        hear(p, p.position(), ModSounds.STARS_KEY_TURN, 0.5f, 0.55f);
    }

    /** Something (the Unshadowed share) held the Door shut this time. */
    static void heldShut(ServerPlayer p) {
        DoorStillness.send(p, DoorStillnessPacket.shut());
        ParticleShapes.clearModels(p.level(), p.position(), floorTag(p));
        p.sendOverlayMessage(DoorStillness.line("Something holds the Door under you shut. This time.", ChatFormatting.GRAY));
        hear(p, p.position(), ModSounds.STARS_CONCEALMENT_SHUT, 0.6f, 1.2f);
    }

    // =====================================================================================
    // The drop
    // =====================================================================================

    /** The floor door swings down like a trapdoor; a puff of starlight where they stood. Everyone nearby sees it. */
    static void floorOpens(ServerLevel level, ServerPlayer p, Vec3 at, float yaw) {
        ParticleShapes.clearModels(level, at, floorTag(p));
        Vec3 floor = at.add(0, 0.03, 0);
        ModelFx frame = KeyOfStarsFx.DOOR_FRAME.color(0xFF2A2A6E).scale(0.9f).lifetime(40).fade(0, 16);
        ModelFx leaf = KeyOfStarsFx.DOOR_LEAF.color(0xF0E05A6A).scale(0.9f).lifetime(30).fade(0, 10)
                .key(0, ModelFx.pose().yaw(0f))
                .key(6, ModelFx.pose().yaw(-110f), Ease.OUT_BACK);
        ParticleShapes.model(level, frame, floor, yaw, 90f, 0f);
        ParticleShapes.model(level, leaf, floor, yaw, 90f, 0f);
        ParticleShapes.burst(level, STAR_MOTE, at.add(0, 0.9, 0), 18, 0.04, 0.16);
        ParticleShapes.burst(level, CRACK, at.add(0, 0.3, 0), 6, 0.02, 0.08);
        SpellFx.shockRing(level, floor, 1.8, 0xC09DB4FF, 10, 0);
        Spells.sound(level, at, ModSounds.STARS_DOOR_OPEN.get(), 1.1f, 0.7f);
        Spells.sound(level, at, ModSounds.STARS_EXILE.get(), 0.9f, 0.8f);
    }

    /** Below the world: the exit Door stands open in the dark, gold. Sent again on login. */
    static void arrived(ServerLevel level, ServerPlayer p, Vec3 exit) {
        if (exit == null) return;
        ParticleShapes.clearModels(level, exit, exitTag(p));
        Vec3 toThem = p.position().subtract(exit);
        float yaw = (float) Math.toDegrees(Math.atan2(-toThem.x, toThem.z));   // faces them
        int ticks = DoorStillness.LOST_SECONDS * 20 + 40;
        ModelFx frame = KeyOfStarsFx.DOOR_FRAME.color(GOLD).scale(1.15f).lifetime(ticks).fade(10, 10)
                .key(0, ModelFx.pose().scale(0.2f).alpha(0f))
                .key(12, ModelFx.pose().scale(1f).alpha(1f), Ease.OUT_BACK)
                .tag(exitTag(p));
        ModelFx leaf = KeyOfStarsFx.DOOR_LEAF.color(0xF0FFF0C8).scale(1.15f).lifetime(ticks).fade(10, 10)
                .key(0, ModelFx.pose().scale(0.2f).alpha(0f))
                .key(12, ModelFx.pose().scale(1f).alpha(1f), Ease.OUT_BACK)
                .key(20, ModelFx.pose().yaw(-100f), Ease.OUT)
                .tag(exitTag(p));
        ParticleShapes.model(level, frame, exit, yaw, 0f, 0f);
        ParticleShapes.model(level, leaf, exit, yaw, 0f, 0f);
        p.sendOverlayMessage(DoorStillness.line("Lost between Doors. One of them leads back: find it.", ChatFormatting.GOLD));
        hear(p, p.position(), ModSounds.STARS_EXILE, 1.0f, 0.6f);
        hear(p, exit, ModSounds.STARS_DOOR_OPEN, 1.0f, 1.0f);
    }

    static void lostHud(ServerPlayer p, Vec3 exit, int ticksLeft) {
        if (exit == null) return;
        DoorStillness.send(p, DoorStillnessPacket.lost(ticksLeft, DoorStillness.LOST_SECONDS * 20, exit));
    }

    /** Every tick below the world: the way to the exit, and the time. */
    static void lostTick(ServerLevel level, ServerPlayer p, Vec3 exit, int ticksLeft) {
        if (exit == null) return;
        if (ticksLeft % 20 == 0) {
            lostHud(p, exit, ticksLeft);                            // keeps the screen in step
            // a thread of starlight from them towards the Door (only they see it)
            Vec3 chest = p.position().add(0, 1.0, 0);
            Vec3 toward = exit.add(0, 1.0, 0).subtract(chest);
            double length = toward.length();
            if (length > 0.5) {
                Vec3 step = toward.normalize();
                for (double d = 1.0; d < Math.min(length, 7.0); d += 0.5) {
                    ParticleShapes.spawnFor(p, THREAD, chest.add(step.scale(d)), step.scale(0.04));
                }
            }
            int secondsLeft = ticksLeft / 20;
            if (secondsLeft == 10) p.sendOverlayMessage(DoorStillness.line("The way back is closing!", ChatFormatting.RED));
            if (secondsLeft <= 10) hear(p, p.position(), ModSounds.STARS_KEY_TURN, 0.6f, 1.6f - secondsLeft * 0.06f);
        }
        if (ticksLeft % 10 == 0) {
            // a pillar of golden motes over the Door, and a keyhole in its middle
            for (int i = 0; i < 5; i++) {
                ParticleShapes.spawn(level, GOLD_MOTE, exit.add((p.getRandom().nextDouble() - .5) * .8, i * 0.6,
                        (p.getRandom().nextDouble() - .5) * .8), new Vec3(0, 0.04, 0));
            }
            ParticleShapes.spawn(level, KEYHOLE, exit.add(0, 1.1, 0));
        }
        if (ticksLeft % 60 == 0) hear(p, exit, ModSounds.STARS_DOOR_STEP, 0.9f, 0.9f);   // footsteps from the Door's side
        if (ticksLeft % 4 == 0) {
            // the dark around them: a few faint stars drifting past
            Vec3 at = p.position().add((p.getRandom().nextDouble() - .5) * 10, p.getRandom().nextDouble() * 3 - 1,
                    (p.getRandom().nextDouble() - .5) * 10);
            ParticleShapes.spawnFor(p, STAR_MOTE, at, new Vec3(0, -0.01, 0));
        }
    }

    /** Through the exit: the Door shuts behind them. */
    static void throughExit(ServerLevel level, ServerPlayer p, Vec3 exit) {
        ParticleShapes.clearModels(level, exit, exitTag(p));
        ParticleShapes.burst(level, GOLD_MOTE, exit.add(0, 1, 0), 16, 0.04, 0.14);
        Spells.sound(level, exit, ModSounds.STARS_CONCEALMENT_SHUT.get(), 1.0f, 1.1f);
    }

    /** Out where they stood, a little shaken. */
    static void backHome(ServerLevel level, ServerPlayer p) {
        DoorStillness.send(p, DoorStillnessPacket.hide());
        KeyOfStarsFx.doorStep(level, p, p.position());
        p.sendOverlayMessage(DoorStillness.line("You found your way back. Don't stand still.", ChatFormatting.GOLD));
        hear(p, p.position(), ModSounds.STARS_TRAVELERS_ARRIVE, 1.0f, 1.0f);
    }

    /** The time ran out: the exit Door slams and the hold breaks. */
    static void holdBroken(ServerLevel level, ServerPlayer p, Vec3 exit) {
        if (exit != null) {
            ParticleShapes.burst(level, RED_SPARK, exit.add(0, 1, 0), 14, 0.03, 0.12);
            hear(p, exit, ModSounds.STARS_CONCEALMENT_SHUT, 1.2f, 0.6f);
        }
        p.sendOverlayMessage(DoorStillness.line("The way back is shut. You fall. Open a Door, if you can.", ChatFormatting.DARK_RED));
        hear(p, p.position(), ModSounds.STARS_FRAGMENTATION_COLLAPSE, 0.8f, 0.6f);
    }

    /** They got out by another way. */
    static void freedOtherwise(ServerPlayer p) {
        p.sendOverlayMessage(DoorStillness.line("You slipped out of the void.", ChatFormatting.GRAY));
    }

    /** Takes everything of the void off their screen and out of the world (exit Door, HUD). */
    static void clearLost(ServerPlayer p) {
        DoorStillness.send(p, DoorStillnessPacket.hide());
        ParticleShapes.clearModels(p.level(), p.position(), exitTag(p));
    }

    /** A sound only this player hears, coming from 'at'. */
    private static void hear(ServerPlayer p, Vec3 at, RegistryObject<SoundEvent> sound, float volume, float pitch) {
        if (p.connection == null) return;
        p.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound.get()),
                SoundSource.PLAYERS, at.x, at.y, at.z, volume, pitch, p.getRandom().nextLong()));
    }
}
