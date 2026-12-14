package com.avectus.environmentalclutter.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import com.avectus.environmentalclutter.block.ClutterBlock;

/**
 * Scatters a few clutter blocks around the origin. Each try finds the ground under any
 * leaves (so twigs end up under trees, not on top of them) and, if allowed, sinks
 * through still water to the river/lake bed and waterlogs the block.
 */
public class GroundClutterFeature extends Feature<GroundClutterFeature.Config> {

    public record Config(BlockStateProvider toPlace, int tries, int xzSpread, boolean allowUnderwater,
                         java.util.Optional<net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block>> landGround)
            implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockStateProvider.CODEC.fieldOf("to_place").forGetter(Config::toPlace),
                Codec.intRange(1, 256).fieldOf("tries").forGetter(Config::tries),
                Codec.intRange(0, 7).fieldOf("xz_spread").forGetter(Config::xzSpread),
                Codec.BOOL.optionalFieldOf("allow_underwater", false).forGetter(Config::allowUnderwater),
                net.minecraft.tags.TagKey.codec(net.minecraft.core.registries.Registries.BLOCK)
                        .optionalFieldOf("land_ground").forGetter(Config::landGround)
        ).apply(i, Config::new));
    }

    public GroundClutterFeature() {
        super(Config.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource rand = ctx.random();
        Config cfg = ctx.config();
        BlockPos origin = ctx.origin();
        int placed = 0;

        for (int i = 0; i < cfg.tries(); i++) {
            int s = cfg.xzSpread();
            int x = origin.getX() + (s == 0 ? 0 : rand.nextInt(s * 2 + 1) - s);
            int z = origin.getZ() + (s == 0 ? 0 : rand.nextInt(s * 2 + 1) - s);
            // Height above ground ignoring leaves; counts water surfaces.
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos pos = new BlockPos(x, y, z);

            boolean underwater = false;
            if (!level.getFluidState(pos.below()).isEmpty()) {
                if (!cfg.allowUnderwater()) continue;
                int steps = 0;
                while (steps++ < 16 && level.getFluidState(pos.below()).getType() == Fluids.WATER
                        && level.getBlockState(pos.below()).is(net.minecraft.world.level.block.Blocks.WATER)) {
                    pos = pos.below();
                }
                FluidState here = level.getFluidState(pos);
                if (here.getType() != Fluids.WATER || !here.isSource()) continue;
                if (!level.getBlockState(pos).is(net.minecraft.world.level.block.Blocks.WATER)) continue;
                underwater = true;
            } else if (!canReplace(level.getBlockState(pos))) {
                continue;
            }

            BlockState below = level.getBlockState(pos.below());
            if (below.is(BlockTags.LEAVES) || below.is(BlockTags.ICE)) continue;
            // On dry land, optionally only allow certain ground (e.g. beach pebbles only on sand/gravel).
            if (!underwater && cfg.landGround().isPresent() && !below.is(cfg.landGround().get())) continue;

            BlockState state = cfg.toPlace().getState(rand, pos);
            if (state.hasProperty(ClutterBlock.WATERLOGGED)) {
                state = state.setValue(ClutterBlock.WATERLOGGED, underwater);
            } else if (underwater) {
                continue;
            }
            if (!state.canSurvive(level, pos)) continue;
            // In snowy spots, use the snow-covered version (vanilla snow can't land on this block later).
            if (!underwater && state.hasProperty(ClutterBlock.SNOWY)
                    && level.getBiome(pos).value().coldEnoughToSnow(pos)) {
                state = state.setValue(ClutterBlock.SNOWY, true);
            }

            level.setBlock(pos, state, 2);
            placed++;
        }
        return placed > 0;
    }

    /** Air, or small replaceable plants like short grass and ferns (vanilla grass patches run before us). */
    private static boolean canReplace(BlockState s) {
        if (s.isAir()) return true;
        if (!s.canBeReplaced() || !s.getFluidState().isEmpty()) return false;
        if (s.getBlock() instanceof ClutterBlock) return false;
        // leave tall (two-block) plants alone, removing the bottom half would leave the top floating
        return !s.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.DOUBLE_BLOCK_HALF);
    }
}
