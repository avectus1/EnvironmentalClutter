package com.avectus.environmentalclutter.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/**
 * Lays a hollow log on its side (2-5 blocks long, along X or Z) on flat-enough ground,
 * then sprinkles moss carpet and mushrooms on top of it.
 */
public class FallenHollowLogFeature extends Feature<FallenHollowLogFeature.Config> {

    public record Config(BlockState log, int minLength, int maxLength, float decorationChance, float insideMossChance, float topMossChance,
                         java.util.Optional<net.minecraft.world.level.block.Block> nearBlock, int nearRadius)
            implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockState.CODEC.fieldOf("log").forGetter(Config::log),
                Codec.intRange(1, 8).fieldOf("min_length").forGetter(Config::minLength),
                Codec.intRange(1, 8).fieldOf("max_length").forGetter(Config::maxLength),
                Codec.floatRange(0, 1).fieldOf("decoration_chance").forGetter(Config::decorationChance),
                Codec.floatRange(0, 1).optionalFieldOf("inside_moss_chance", 0.4F).forGetter(Config::insideMossChance),
                Codec.floatRange(0, 1).optionalFieldOf("top_moss_chance", 0.4F).forGetter(Config::topMossChance),
                // optional: only place when this block (e.g. the tree's own log) is within near_radius blocks
                net.minecraft.core.registries.BuiltInRegistries.BLOCK.byNameCodec().optionalFieldOf("near_block")
                        .forGetter(Config::nearBlock),
                Codec.intRange(1, 12).optionalFieldOf("near_radius", 7).forGetter(Config::nearRadius)
        ).apply(i, Config::new));
    }

    public FallenHollowLogFeature() {
        super(Config.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource rand = ctx.random();
        Config cfg = ctx.config();
        BlockPos origin = ctx.origin();
        BlockPos start = new BlockPos(origin.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                origin.getX(), origin.getZ()), origin.getZ());

        if (cfg.nearBlock().isPresent() && !isNear(level, start, cfg.nearBlock().get(), cfg.nearRadius())) return false;

        Direction dir = rand.nextBoolean() ? Direction.EAST : Direction.SOUTH;
        int wanted = cfg.minLength() + rand.nextInt(Math.max(1, cfg.maxLength() - cfg.minLength() + 1));

        int length = 0;
        for (int i = 0; i < wanted; i++) {
            BlockPos p = start.relative(dir, i);
            if (!canReplace(level, p)) break;
            BlockPos below = p.below();
            BlockState ground = level.getBlockState(below);
            if (!ground.isFaceSturdy(level, below, Direction.UP) || ground.is(BlockTags.LEAVES)
                    || ground.is(BlockTags.LOGS)) break;
            length++;
        }
        if (length < cfg.minLength()) return false;

        // Moss and mushrooms only make sense in humid places (forests, jungles, swamps), not in savannas,
        // plains or deserts. Uses the biome's rainfall, so it works for vanilla and modded biomes alike.
        float downfall = level.getBiome(start).value().getModifiedClimateSettings().downfall();
        boolean humid = downfall > 0.45F;
        float decoChance = humid ? cfg.decorationChance() : 0F;
        float mossInsideChance = 0F; // no moss inside the tunnel any more
        float mossTopChance = humid ? cfg.topMossChance() : 0F;
        // snowy spots: the log gets a snow cover (vanilla also drops a snow layer on top afterwards)
        boolean cold = level.getBiome(start).value().coldEnoughToSnow(start);
        if (cold) { mossTopChance = 0F; }

        // thin tubes (RU bamboo / small oak): no moss or snow cover and nothing on top (it would float over them)
        boolean thin = cfg.log().getBlock() instanceof com.avectus.environmentalclutter.block.SmallHollowLogBlock;
        if (thin) { mossTopChance = 0F; humid = false; }

        // one cover for the whole log, so a log is never half mossy with a straight cut between pieces
        com.avectus.environmentalclutter.block.HollowLogBlock.Cover logCover = thin
                ? com.avectus.environmentalclutter.block.HollowLogBlock.Cover.NONE
                : cold
                ? com.avectus.environmentalclutter.block.HollowLogBlock.Cover.SNOW
                : rand.nextFloat() < mossTopChance ? com.avectus.environmentalclutter.block.HollowLogBlock.Cover.MOSS
                : com.avectus.environmentalclutter.block.HollowLogBlock.Cover.NONE;

        BlockState log = cfg.log();
        if (log.hasProperty(RotatedPillarBlock.AXIS)) {
            log = log.setValue(RotatedPillarBlock.AXIS, dir.getAxis());
        }
        for (int i = 0; i < length; i++) {
            BlockPos p = start.relative(dir, i);
            BlockState piece = log;
            if (piece.hasProperty(com.avectus.environmentalclutter.block.HollowLogBlock.MOSSY)) {
                piece = piece.setValue(com.avectus.environmentalclutter.block.HollowLogBlock.MOSSY,
                        rand.nextFloat() < mossInsideChance);
            }
            if (piece.hasProperty(com.avectus.environmentalclutter.block.HollowLogBlock.COVER)) {
                piece = piece.setValue(com.avectus.environmentalclutter.block.HollowLogBlock.COVER, logCover);
            }
            level.setBlock(p, piece, 2);
            BlockPos top = p.above();
            if (level.isEmptyBlock(top) && humid) {
                boolean mossy = piece.hasProperty(com.avectus.environmentalclutter.block.HollowLogBlock.COVER)
                        && piece.getValue(com.avectus.environmentalclutter.block.HollowLogBlock.COVER)
                           == com.avectus.environmentalclutter.block.HollowLogBlock.Cover.MOSS;
                float r = rand.nextFloat();
                BlockState deco = null;
                if (mossy && r < 0.45F) {                                         // like PVJ: a carpet OR a mushroom, never both
                    deco = Blocks.MOSS_CARPET.defaultBlockState();
                } else if (r < (mossy ? 0.9F : decoChance)) {                     // mushrooms, also on mossy logs
                    deco = rand.nextFloat() < 0.6F
                            ? com.avectus.environmentalclutter.EnvironmentalClutter.BROWN_LOG_MUSHROOM.get().defaultBlockState()
                            : com.avectus.environmentalclutter.EnvironmentalClutter.RED_LOG_MUSHROOM.get().defaultBlockState();
                }
                if (deco != null) level.setBlock(top, deco, 2);
            }
        }
        for (int i = 0; i < length; i++) {
            BlockPos p = start.relative(dir, i);
            BlockState placedState = level.getBlockState(p);
            if (placedState.getBlock() instanceof com.avectus.environmentalclutter.block.HollowLogBlock h
                    && placedState.hasProperty(com.avectus.environmentalclutter.block.HollowLogBlock.CONNECTED_POS)) {
                com.avectus.environmentalclutter.block.HollowLogBlock.Cover keep =
                        placedState.getValue(com.avectus.environmentalclutter.block.HollowLogBlock.COVER);
                BlockState linked = h.withSurroundings(placedState, level, p)
                        .setValue(com.avectus.environmentalclutter.block.HollowLogBlock.COVER, keep);
                level.setBlock(p, linked, 2);
            }
        }
        return true;
    }

    private static boolean canReplace(WorldGenLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        return (s.isAir() || s.canBeReplaced()) && s.getFluidState().isEmpty();
    }

    /** True if the given block (e.g. a tree trunk) is within radius blocks sideways and a few blocks up/down. */
    private static boolean isNear(WorldGenLevel level, BlockPos center, net.minecraft.world.level.block.Block block, int radius) {
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-radius, -2, -radius), center.offset(radius, 6, radius))) {
            if (level.getBlockState(p).is(block)) return true;
        }
        return false;
    }
}
