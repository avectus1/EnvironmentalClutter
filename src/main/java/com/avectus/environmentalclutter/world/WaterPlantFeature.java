package com.avectus.environmentalclutter.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.material.Fluids;

/**
 * Places water-side plants from other mods (e.g. Regions Unexplored cattails and duckweed).
 * mode "shore": in 1-block-deep water at the edge, or on land touching water (two-block plants supported).
 * mode "surface": floating on still water (duckweed, lily-pad style).
 * The plant's own survival rules (canSurvive) are always respected.
 */
public class WaterPlantFeature extends Feature<WaterPlantFeature.Config> {

    public record Config(Block block, String mode, int tries, int xzSpread) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                BuiltInRegistries.BLOCK.byNameCodec().fieldOf("block").forGetter(Config::block),
                Codec.STRING.fieldOf("mode").forGetter(Config::mode),
                Codec.intRange(1, 256).fieldOf("tries").forGetter(Config::tries),
                Codec.intRange(0, 7).fieldOf("xz_spread").forGetter(Config::xzSpread)
        ).apply(i, Config::new));
    }

    public WaterPlantFeature() {
        super(Config.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource rand = ctx.random();
        Config cfg = ctx.config();
        BlockPos origin = ctx.origin();
        boolean surface = "surface".equals(cfg.mode());
        int placed = 0;
        for (int i = 0; i < cfg.tries(); i++) {
            int s = cfg.xzSpread();
            int x = origin.getX() + (s == 0 ? 0 : rand.nextInt(s * 2 + 1) - s);
            int z = origin.getZ() + (s == 0 ? 0 : rand.nextInt(s * 2 + 1) - s);
            BlockPos top = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), z); // first air above water/ground
            if (surface ? placeOnSurface(level, top, cfg.block()) : placeAtShore(level, top, cfg.block())) placed++;
        }
        return placed > 0;
    }

    private static boolean isStillWater(WorldGenLevel level, BlockPos p) {
        return level.getBlockState(p).is(Blocks.WATER) && level.getFluidState(p).isSource();
    }

    private static boolean placeOnSurface(WorldGenLevel level, BlockPos top, Block block) {
        if (!level.isEmptyBlock(top) || !isStillWater(level, top.below())) return false;
        BlockState st = block.defaultBlockState();
        if (!st.canSurvive(level, top)) return false;
        level.setBlock(top, st, 2);
        return true;
    }

    private static boolean placeAtShore(WorldGenLevel level, BlockPos top, Block block) {
        BlockPos p;
        BlockPos below = top.below();
        if (isStillWater(level, below)) {
            // shallow edge water only: exactly one block deep, solid ground under it
            if (!(level.getBlockState(below.below()).getFluidState().isEmpty()
                    && level.getBlockState(below.below()).isFaceSturdy(level, below.below(), Direction.UP))) return false;
            // ...and only at the water's edge, right next to land (not out in the middle of a shallow swamp)
            boolean edge = false;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                if (level.getFluidState(below.relative(d)).isEmpty()) { edge = true; break; }
            }
            if (!edge) return false;
            p = below;
        } else {
            // dry land right next to water
            BlockState here = level.getBlockState(top);
            if (!(here.isAir() || (here.canBeReplaced() && here.getFluidState().isEmpty()
                    && !here.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)))) return false;
            BlockState ground = level.getBlockState(below);
            if (ground.is(BlockTags.ICE) || ground.is(Blocks.SNOW_BLOCK)) return false;
            boolean touchesWater = false;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                if (level.getFluidState(below.relative(d)).is(Fluids.WATER) || level.getFluidState(top.relative(d)).is(Fluids.WATER)) {
                    touchesWater = true; break;
                }
            }
            if (!touchesWater) return false;
            p = top;
        }
        BlockState st = block.defaultBlockState();
        boolean tall = st.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF);
        if (tall && !level.isEmptyBlock(p.above())) return false;
        if (!st.canSurvive(level, p)) return false;
        if (tall) {
            DoublePlantBlock.placeAt(level, st, p, 2);   // sets both halves and waterlogs them as needed
        } else {
            if (st.hasProperty(BlockStateProperties.WATERLOGGED))
                st = st.setValue(BlockStateProperties.WATERLOGGED, level.getFluidState(p).is(Fluids.WATER));
            level.setBlock(p, st, 2);
        }
        return true;
    }
}
