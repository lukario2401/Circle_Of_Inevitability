package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.prince_of_abolition.PrinceOfAbolitionMausoleums;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniquenesses;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.status.EffectDuration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Entropy around you: order decays near the wielder. Good effects put on them last goodEffects[level] as long; their
 * own mausoleums lose mausoleumWear[level] health a second; from decayFrom, decayBlocks[level] blocks within 'radius'
 * decay each second: crops wither back to seed, stone crumbles to cobblestone and cobblestone to gravel (only where
 * mobs may grief, and never under spawn protection).
 */
public final class EntropyDrawback implements UniquenessDrawback {
    private static final Map<Block, Block> CRUMBLES = Map.of(Blocks.STONE, Blocks.COBBLESTONE, Blocks.COBBLESTONE, Blocks.GRAVEL,
            Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE, Blocks.GRASS_BLOCK, Blocks.DIRT);
    private static final List<EntropyDrawback> ALL = new ArrayList<>();

    static {
        // One rule for every Entropy: good effects on someone it acts on last a share as long.
        EffectDuration.addRule((entity, effect) -> {
            if (!(entity instanceof ServerPlayer player) || effect.getEffect().value().getCategory() != MobEffectCategory.BENEFICIAL) return 1;
            double scale = 1;
            for (Wielder w : Uniquenesses.suffering(player))
                for (var drawback : w.uniqueness().drawbacks())
                    if (drawback instanceof EntropyDrawback entropy && UniquenessItem.active(entropy, w)) scale *= w.at(entropy.goodEffects);
            return scale;
        });
    }

    private final float[] goodEffects, mausoleumWear;
    private final int decayFrom, radius;
    private final int[] decayBlocks;
    private final String decayName;

    public EntropyDrawback(float[] goodEffects, float[] mausoleumWear, int decayFrom, String decayName, int[] decayBlocks, int radius) {
        this.goodEffects = goodEffects;
        this.mausoleumWear = mausoleumWear;
        this.decayFrom = decayFrom;
        this.decayName = decayName;
        this.decayBlocks = decayBlocks;
        this.radius = radius;
        ALL.add(this);
    }

    @Override
    public Component describe() {
        return Component.literal("Entropy: your good effects run out faster and your mausoleums wear away; at " + decayName
                + " crops wither and stone crumbles around you.");
    }

    @Override
    public void second(Wielder w) {
        if (!UniquenessItem.active(this, w)) return;
        float wear = w.at(mausoleumWear);
        if (wear > 0) PrinceOfAbolitionMausoleums.wearAll(w.player(), wear);
        if (w.corruptionLevel() >= decayFrom) decay(w, w.at(decayBlocks));
    }

    /** Tries 'tries' random blocks near the wielder. Returns how many decayed. */
    public int decay(Wielder w, int tries) {
        ServerLevel level = w.level();
        ServerPlayer player = w.player();
        if (!level.getGameRules().get(GameRules.MOB_GRIEFING)) return 0;
        int decayed = 0;
        for (int i = 0; i < tries * 4 && decayed < tries; i++) {
            BlockPos pos = player.blockPosition().offset(player.getRandom().nextInt(radius * 2 + 1) - radius,
                    player.getRandom().nextInt(5) - 3, player.getRandom().nextInt(radius * 2 + 1) - radius);
            if (level.getServer().isUnderSpawnProtection(level, pos, player)) continue;
            BlockState state = level.getBlockState(pos);
            BlockState next = null;
            if (state.getBlock() instanceof CropBlock crop && crop.getAge(state) > 0) next = crop.getStateForAge(0);
            else if (CRUMBLES.containsKey(state.getBlock())) next = CRUMBLES.get(state.getBlock()).defaultBlockState();
            if (next == null) continue;
            level.setBlockAndUpdate(pos, next);
            level.sendParticles(ParticleTypes.ASH, pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5, 6, .3, .2, .3, .01);
            decayed++;
        }
        return decayed;
    }

    /** For tests: every Entropy declared. */
    public static List<EntropyDrawback> all() { return List.copyOf(ALL); }
}
