package com.avectus.environmentalclutter.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WebBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A cobweb hanging under tree leaves (like Project: Vibrant Journeys' natural cobwebs).
 * Looks and slows like a vanilla cobweb, breaks as fast as one with swords/shears,
 * and falls apart when the leaves above are removed.
 */
public class HangingCobwebBlock extends WebBlock {
    public static final MapCodec<HangingCobwebBlock> CODEC = simpleCodec(HangingCobwebBlock::new);

    public HangingCobwebBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<WebBlock> codec() {
        return (MapCodec<WebBlock>) (MapCodec<?>) CODEC;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.above()).is(BlockTags.LEAVES);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbor,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return dir == Direction.UP && !canSurvive(state, level, pos)
                ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, dir, neighbor, level, pos, neighborPos);
    }

    /** Same breaking speed as a vanilla cobweb (swords and shears are fast on it). */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return Blocks.COBWEB.defaultBlockState().getDestroyProgress(player, level, pos);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(Blocks.COBWEB);
    }
}
