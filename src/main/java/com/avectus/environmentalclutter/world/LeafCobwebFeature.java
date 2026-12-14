package com.avectus.environmentalclutter.world;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.ProbabilityFeatureConfiguration;
import com.avectus.environmentalclutter.EnvironmentalClutter;

/**
 * Same approach as Project: Vibrant Journeys' natural cobwebs: walk up from y=64 to 50 blocks above the
 * surface, at a slightly jittered x/z each step; under the first leaves with air below, hang a cobweb
 * with the configured probability (at most one per run).
 */
public class LeafCobwebFeature extends Feature<ProbabilityFeatureConfiguration> {
    public LeafCobwebFeature() {
        super(ProbabilityFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<ProbabilityFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        BlockPos origin = ctx.origin();
        RandomSource rand = ctx.random();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int startY = Math.min(64, origin.getY() - 4);   // like PVJ, but also works where the ground is below y=64
        for (int y = startY; y < origin.getY() + 50; y++) {
            p.set(origin).move(rand.nextInt(4) - rand.nextInt(4), 0, rand.nextInt(4) - rand.nextInt(4)).setY(y);
            if (level.getBlockState(p).getBlock() instanceof LeavesBlock && level.isEmptyBlock(p.below())
                    && rand.nextFloat() < ctx.config().probability) {
                return level.setBlock(p.below(), EnvironmentalClutter.HANGING_COBWEB.get().defaultBlockState(), 2);
            }
        }
        return false;
    }
}
