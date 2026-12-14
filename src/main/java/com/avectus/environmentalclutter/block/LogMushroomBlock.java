package com.avectus.environmentalclutter.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.Supplier;

/**
 * Looks exactly like a vanilla mushroom, but only needs solid ground below - no light requirement.
 * Vanilla mushrooms get removed right after worldgen when they sit in daylight (e.g. on top of a fallen log).
 * Drops (and pick-blocks to) the vanilla mushroom.
 */
public class LogMushroomBlock extends Block {
    public static final MapCodec<LogMushroomBlock> CODEC = simpleCodec(p -> new LogMushroomBlock(p, () -> Blocks.BROWN_MUSHROOM));
    private static final VoxelShape SHAPE = Block.box(5, 0, 5, 11, 6, 11);
    private final Supplier<Block> vanilla;

    public LogMushroomBlock(Properties properties, Supplier<Block> vanilla) {
        super(properties);
        this.vanilla = vanilla;
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbor,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return dir == Direction.DOWN && !canSurvive(state, level, pos)
                ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, dir, neighbor, level, pos, neighborPos);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(vanilla.get());
    }
}
