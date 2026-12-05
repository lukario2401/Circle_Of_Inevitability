package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BaseTorchBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * Evernight Spreads: every 'everySeconds' (by mode; 3x slower from the inventory) one light within 'radius' goes out:
 * anything lit (candles, campfires, furnaces, lamps) is put out, and a torch, lantern or end rod falls from its place.
 * Lights built into blocks (glowstone, sea lanterns) are left alone.
 */
public final class EvernightSpreadsDrawback implements UniquenessDrawback {
    static final String NEXT = "evernight_spreads_next";

    private final int[] everySeconds, radius;

    public EvernightSpreadsDrawback(int[] everySeconds, int[] radius) {
        this.everySeconds = everySeconds;
        this.radius = radius;
    }

    @Override
    public Component describe() {
        return Component.literal("Evernight Spreads: lights near you go out, one every " + everySeconds[0] + " s (Active "
                + everySeconds[everySeconds.length - 1] + " s): torches and lanterns fall, candles, fires and lamps die.");
    }

    @Override
    public void second(Wielder w) {
        if (!w.suffering()) return;
        ServerLevel level = w.level();
        long now = level.getGameTime();
        if (now < w.state().getLongOr(NEXT, 0L)) return;
        float slower = w.worn() ? 1 : 3;
        w.state().putLong(NEXT, now + (long) (w.at(everySeconds) * 20 * slower));
        int r = w.worn() ? w.at(radius) : Math.max(2, w.at(radius) / 2);
        BlockPos center = w.player().blockPosition();
        List<BlockPos> lights = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -r / 2, -r), center.offset(r, r / 2, r))) {
            BlockState state = level.getBlockState(pos);
            if (state.getLightEmission() > 0 && snuffable(state)) lights.add(pos.immutable());
        }
        if (lights.isEmpty()) return;
        BlockPos pos = lights.get(w.player().getRandom().nextInt(lights.size()));
        BlockState state = level.getBlockState(pos);
        if (state.hasProperty(BlockStateProperties.LIT)) level.setBlockAndUpdate(pos, state.setValue(BlockStateProperties.LIT, false));
        else level.destroyBlock(pos, true);
        level.sendParticles(ParticleTypes.SMOKE, pos.getX() + .5, pos.getY() + .6, pos.getZ() + .5, 8, .2, .2, .2, .01);
        level.sendParticles(ParticleTypes.SQUID_INK, pos.getX() + .5, pos.getY() + .6, pos.getZ() + .5, 4, .2, .2, .2, 0);
        w.reveal(this);
    }

    private static boolean snuffable(BlockState state) {
        if (state.hasProperty(BlockStateProperties.LIT)) return state.getValue(BlockStateProperties.LIT);
        Block block = state.getBlock();
        return block instanceof BaseTorchBlock || block instanceof LanternBlock || block instanceof EndRodBlock;
    }
}
