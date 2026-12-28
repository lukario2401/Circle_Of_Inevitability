package net.lukario.circleofinevitability.item.spirit;

import com.mojang.serialization.MapCodec;
import net.lukario.circleofinevitability.effects.ModEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A placed spirituality totem. Once a second it blesses every player within {@link SpiritBoost#TOTEM_RADIUS} blocks
 * with its tier's Totem Blessing, which fades a moment after they leave. Of several totems the best tier counts.
 */
public class SpiritTotemBlock extends HorizontalDirectionalBlock {
    private static final int PULSE_TICKS = 20;
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 16, 13);

    private final int tier;

    public SpiritTotemBlock(int tier, Properties properties) {
        super(properties);
        this.tier = tier;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public int tier() {
        return tier;
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return simpleCodec(properties -> new SpiritTotemBlock(tier, properties));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** It looks at whoever put it down. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean movedByPiston) {
        if (!level.isClientSide()) level.scheduleTick(pos, this, 1);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Vec3 centre = Vec3.atCenterOf(pos);
        double radius = SpiritBoost.TOTEM_RADIUS;
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && player.position().distanceToSqr(centre) <= radius * radius) {
                player.addEffect(new MobEffectInstance(ModEffects.TOTEM_BLESSING.getHolder().orElseThrow(),
                        PULSE_TICKS * 3, tier - 1, true, false, true));
            }
        }
        level.scheduleTick(pos, this, PULSE_TICKS);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        for (int i = 0; i < tier; i++) {
            if (random.nextInt(3) != 0) continue;
            level.addParticle(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 1.8, pos.getZ() + 0.5,
                    random.nextDouble() * 2 - 1, -random.nextDouble(), random.nextDouble() * 2 - 1);
        }
    }
}
