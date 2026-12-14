package com.avectus.environmentalclutter.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A thin heap of fallen leaves. Tinted and textured like the leaves it comes from (see ClientColors). */
public class LeafPileBlock extends Block {
    public static final MapCodec<LeafPileBlock> CODEC = simpleCodec(p -> new LeafPileBlock(p, null));
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 4, 16);
    private static final VoxelShape FLOATING_SHAPE = Block.box(0, 0, 0, 16, 1, 16);
    /** lying flat on still water instead of heaped up on the ground */
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty FLOATING =
            net.minecraft.world.level.block.state.properties.BooleanProperty.create("floating");

    /** the leaves block this pile copies its colour from (null = untinted) */
    private final ResourceLocation sourceLeaves;

    public LeafPileBlock(Properties properties, ResourceLocation sourceLeaves) {
        super(properties);
        this.sourceLeaves = sourceLeaves;
        registerDefaultState(stateDefinition.any().setValue(FLOATING, false));
    }

    @Override
    protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> b) {
        b.add(FLOATING);
    }

    private static boolean onWater(LevelReader level, BlockPos pos) {
        var fluid = level.getFluidState(pos.below());
        return fluid.is(net.minecraft.tags.FluidTags.WATER) && fluid.isSource() && level.getFluidState(pos).isEmpty();
    }

    /** the right state for this spot: floating on water, or heaped on the ground */
    public BlockState stateAt(LevelReader level, BlockPos pos) {
        return defaultBlockState().setValue(FLOATING, onWater(level, pos));
    }

    @Override
    public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext ctx) {
        return stateAt(ctx.getLevel(), ctx.getClickedPos());
    }

    public ResourceLocation sourceLeaves() {
        return sourceLeaves;
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(FLOATING) ? FLOATING_SHAPE : SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        BlockState b = level.getBlockState(below);
        return b.isFaceSturdy(level, below, Direction.UP) || b.is(Blocks.DIRT_PATH) || b.is(Blocks.FARMLAND) || onWater(level, pos);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        if (dir != Direction.DOWN) return super.updateShape(state, dir, neighbor, level, pos, neighborPos);
        return canSurvive(state, level, pos) ? state.setValue(FLOATING, onWater(level, pos)) : Blocks.AIR.defaultBlockState();
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }
}
