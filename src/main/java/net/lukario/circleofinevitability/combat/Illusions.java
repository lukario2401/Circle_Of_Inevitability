package net.lukario.circleofinevitability.combat;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.BaseTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * What only one player sees and hears: lights that flicker for them alone, steps behind them, a whisper at their ear.
 * Nothing in the world changes and no one else notices, so a madness downside can use them freely.
 *
 *   Illusions.flickerLights(player, 12, 6);          // up to six lights within 12 blocks go dark and come back
 *   Illusions.footsteps(player, 5);                   // five steps walk up behind them
 *   Illusions.whisper(player, Component.literal("...who are you?"));
 *
 * Sounds go through SpellFx.soundFor (one player hears them). A light goes dark by a fake block update sent to that
 * player alone (a lit block shown unlit, a torch or lantern shown gone) and the real block is sent again after.
 */
public final class Illusions {
    /** A flicker: dark, lit, dark, then the real block again (ticks from the first). */
    public static final int[] FLICKER_DARK_AT = {0, 6}, FLICKER_LIT_AT = {3, 6 + 5};
    /** Ticks between two footsteps. */
    public static final int STEP_TICKS = 6;
    /** How far behind them the first footstep falls, and how near the last (blocks). */
    public static final double STEPS_FROM = 9, STEPS_TO = 2;

    private Illusions() {}

    /**
     * Up to 'max' light sources within 'radius' blocks flicker for 'player' alone: off, on, off, on (about half a
     * second). Returns how many flickered (0: no light near, or nothing that can look dark).
     */
    public static int flickerLights(ServerPlayer player, int radius, int max) {
        if (!(player.level() instanceof ServerLevel level) || player.connection == null) return 0;
        List<BlockPos> lights = lightsNear(level, player.blockPosition(), radius);
        RandomSource random = player.getRandom();
        int flickered = 0;
        while (!lights.isEmpty() && flickered < max) {
            BlockPos pos = lights.remove(random.nextInt(lights.size()));
            BlockState dark = darkened(level.getBlockState(pos));
            if (dark == null) continue;
            for (int at : FLICKER_DARK_AT) Later.run(level, at, () -> send(player, new ClientboundBlockUpdatePacket(pos, dark)));
            for (int at : FLICKER_LIT_AT) Later.run(level, at, () -> send(player, new ClientboundBlockUpdatePacket(level, pos)));
            flickered++;
        }
        return flickered;
    }

    /** The positions of every block within 'radius' that gives light and can be shown dark (darkened(...) != null). */
    public static List<BlockPos> lightsNear(ServerLevel level, BlockPos centre, int radius) {
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-radius, -radius, -radius), centre.offset(radius, radius, radius))) {
            BlockState state = level.getBlockState(pos);
            if (state.getLightEmission() > 0 && darkened(state) != null) found.add(pos.immutable());
        }
        return found;
    }

    /**
     * How 'state' looks with its light out: the same block unlit when it has a 'lit' property (candles, furnaces,
     * campfires, redstone lamps, redstone torches), nothing at all for a torch or a lantern, null for anything else
     * (glowstone and other glowing blocks stay as they are: they cannot look dark).
     */
    public static BlockState darkened(BlockState state) {
        if (state.hasProperty(BlockStateProperties.LIT))
            return state.getValue(BlockStateProperties.LIT) ? state.setValue(BlockStateProperties.LIT, false) : null;
        if (state.getBlock() instanceof BaseTorchBlock || state.getBlock() instanceof LanternBlock) return Blocks.AIR.defaultBlockState();
        return null;
    }

    /**
     * 'steps' footsteps walk up behind 'player' (from STEPS_FROM blocks back to STEPS_TO), each sounding like the block
     * it lands on. Only they hear them.
     */
    public static void footsteps(ServerPlayer player, int steps) {
        if (!(player.level() instanceof ServerLevel level) || steps <= 0) return;
        Vec3 back = behind(player);
        double side = (player.getRandom().nextDouble() - .5) * 2;
        Later.times(level, 0, STEP_TICKS, steps, i -> {
            double along = steps == 1 ? STEPS_TO : STEPS_FROM - (STEPS_FROM - STEPS_TO) * i / (steps - 1.0);
            Vec3 at = player.position().add(back.scale(along)).add(back.z * side, 0, -back.x * side);
            BlockState under = level.getBlockState(BlockPos.containing(at.x, at.y - .5, at.z));
            SoundEvent step = under.isAir() ? SoundEvents.STONE_STEP : under.getSoundType().getStepSound();
            SpellFx.soundFor(player, at, step, .5f, SpellFx.wobble(1f, .08f));
        });
    }

    /** A whisper at their ear: the words in their chat, faint and grey, and a breath only they hear. */
    public static void whisper(ServerPlayer player, Component words) {
        player.sendSystemMessage(words.copy().withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        Vec3 ear = player.getEyePosition().add(behind(player).scale(.6));
        SpellFx.soundFor(player, ear, SoundEvents.SOUL_ESCAPE.value(), .4f, SpellFx.wobble(.6f, .1f));
    }

    /** A unit vector pointing behind where 'player' looks, flat on the ground. */
    public static Vec3 behind(ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(-look.x, 0, -look.z);
        return flat.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : flat.normalize();
    }

    private static void send(ServerPlayer player, ClientboundBlockUpdatePacket packet) {
        if (player.connection != null && !player.hasDisconnected()) player.connection.send(packet);
    }
}
