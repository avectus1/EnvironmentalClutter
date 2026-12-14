package com.avectus.environmentalclutter.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Small decorative ground cover (twigs, pebbles, bones). No collision, breaks instantly,
 * needs a solid block below, can sit underwater, and is randomly nudged on X/Z so
 * neighbouring pieces don't line up on the grid. The look comes from the blockstate,
 * which picks a random model + rotation per position.
 */
public class ClutterBlock extends Block implements SimpleWaterloggedBlock {
    public static final MapCodec<ClutterBlock> CODEC = simpleCodec(ClutterBlock::new);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    /** Covered by a snow layer: the model draws the snow and lifts the clutter 2px on top of it. */
    public static final BooleanProperty SNOWY = BlockStateProperties.SNOWY;
    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 3, 14);
    private static final VoxelShape SHAPE_SNOWY = Block.box(0, 0, 0, 16, 5, 16);

    public ClutterBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(WATERLOGGED, false).setValue(SNOWY, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(SNOWY) ? SHAPE_SNOWY : SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        boolean water = ctx.getLevel().getFluidState(ctx.getClickedPos()).getType() == Fluids.WATER;
        // Placing on top of a thin snow layer keeps the snow.
        boolean snow = !water && ctx.getLevel().getBlockState(ctx.getClickedPos()).is(Blocks.SNOW);
        return defaultBlockState().setValue(WATERLOGGED, water).setValue(SNOWY, snow);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbor,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        if (dir == Direction.DOWN && !canSurvive(state, level, pos)) {
            return state.getValue(WATERLOGGED) ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, dir, neighbor, level, pos, neighborPos);
    }

    /** Breaking a snowy piece leaves the snow layer behind. */
    @Override
    public boolean onDestroyedByPlayer(BlockState state, net.minecraft.world.level.Level level, BlockPos pos,
                                       net.minecraft.world.entity.player.Player player, boolean willHarvest, FluidState fluid) {
        if (state.getValue(SNOWY)) {
            playerWillDestroy(level, pos, state, player);
            return level.setBlock(pos, Blocks.SNOW.defaultBlockState(), level.isClientSide ? 11 : 3);
        }
        return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WATERLOGGED, SNOWY);
    }
}
