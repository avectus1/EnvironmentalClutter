package com.avectus.environmentalclutter.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Thin hollow log (8x8 tube with a 4x4 hole) for RU's small logs (bamboo, small oak). */
public class SmallHollowLogBlock extends HollowLogBlock {
    private static final VoxelShape TUBE_Y = Shapes.or(
            Block.box(4, 0, 4, 12, 16, 6), Block.box(4, 0, 10, 12, 16, 12),
            Block.box(4, 0, 6, 6, 16, 10), Block.box(10, 0, 6, 12, 16, 10));
    // lying down the tube rests on the ground (y 0..8) instead of floating in the middle of the block
    private static final VoxelShape TUBE_Z = Shapes.or(
            Block.box(4, 0, 0, 12, 2, 16), Block.box(4, 6, 0, 12, 8, 16),
            Block.box(4, 2, 0, 6, 6, 16), Block.box(10, 2, 0, 12, 6, 16));
    private static final VoxelShape TUBE_X = Shapes.or(
            Block.box(0, 0, 4, 16, 2, 12), Block.box(0, 6, 4, 16, 8, 12),
            Block.box(0, 2, 4, 16, 6, 6), Block.box(0, 2, 10, 16, 6, 12));

    public SmallHollowLogBlock(Properties properties, boolean flammable, net.minecraft.resources.ResourceLocation baseLog) {
        super(properties, flammable, baseLog);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (state.getValue(AXIS)) {
            case X -> TUBE_X;
            case Y -> TUBE_Y;
            case Z -> TUBE_Z;
        };
    }
}
