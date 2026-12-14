package com.avectus.environmentalclutter.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * PVJ-style fallen leaves using another mod's leaf piles (Promenade): a small patch of piles on the ground,
 * only under a tree canopy, and the pile matches the leaves overhead (birch piles under birches, etc.).
 * Unknown ids (mods not installed) are simply skipped.
 */
public class LeafPileFeature extends Feature<LeafPileFeature.Config> {

    public record Mapping(ResourceLocation leaves, ResourceLocation pile) {
        public static final Codec<Mapping> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("leaves").forGetter(Mapping::leaves),
                ResourceLocation.CODEC.fieldOf("pile").forGetter(Mapping::pile)
        ).apply(i, Mapping::new));
    }

    public record Config(List<Mapping> mappings, int tries, int xzSpread, int canopySearch) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                Mapping.CODEC.listOf().fieldOf("mappings").forGetter(Config::mappings),
                Codec.intRange(1, 64).fieldOf("tries").forGetter(Config::tries),
                Codec.intRange(0, 7).fieldOf("xz_spread").forGetter(Config::xzSpread),
                Codec.intRange(1, 48).optionalFieldOf("canopy_search", 24).forGetter(Config::canopySearch)
        ).apply(i, Config::new));

        private Map<Block, Block> resolved() {
            return CACHE.computeIfAbsent(this, c -> {
                Map<Block, Block> m = new HashMap<>();
                for (Mapping map : mappings) {
                    var leaves = BuiltInRegistries.BLOCK.getOptional(map.leaves());
                    var pile = BuiltInRegistries.BLOCK.getOptional(map.pile());
                    if (leaves.isPresent() && pile.isPresent()) m.put(leaves.get(), pile.get());
                }
                return m;
            });
        }
    }
    private static final Map<Config, Map<Block, Block>> CACHE = java.util.Collections.synchronizedMap(new java.util.IdentityHashMap<>());

    public LeafPileFeature() {
        super(Config.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource rand = ctx.random();
        Config cfg = ctx.config();
        Map<Block, Block> piles = cfg.resolved();
        if (piles.isEmpty()) return false;
        BlockPos origin = ctx.origin();
        int placed = 0;
        for (int t = 0; t < cfg.tries(); t++) {
            int x = origin.getX() + rand.nextInt(cfg.xzSpread() * 2 + 1) - cfg.xzSpread();
            int z = origin.getZ() + rand.nextInt(cfg.xzSpread() * 2 + 1) - cfg.xzSpread();
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos pos = new BlockPos(x, y, z);
            if (!canReplace(level.getBlockState(pos)) || !level.getFluidState(pos).isEmpty()) continue;
            BlockState below = level.getBlockState(pos.below());
            if (below.is(BlockTags.SNOW) || below.is(BlockTags.ICE) || below.is(BlockTags.LEAVES)) continue;
            if (level.getBiome(pos).value().coldEnoughToSnow(pos)) continue;
            Block pile = canopyPile(level, pos, cfg.canopySearch(), piles);
            if (pile == null) continue;
            BlockState state = pile instanceof com.avectus.environmentalclutter.block.LeafPileBlock lp ? lp.stateAt(level, pos) : pile.defaultBlockState();
            if (!state.canSurvive(level, pos)) continue;
            level.setBlock(pos, state, 2);
            placed++;
        }
        return placed > 0;
    }

    /** the first solid thing above decides: leaves we know -> their pile; anything else (or open sky) -> nothing */
    private static Block canopyPile(WorldGenLevel level, BlockPos pos, int search, Map<Block, Block> piles) {
        BlockPos.MutableBlockPos m = pos.mutable();
        for (int i = 1; i <= search; i++) {
            m.move(0, 1, 0);
            BlockState s = level.getBlockState(m);
            if (s.isAir() || !s.blocksMotion() && !s.is(BlockTags.LEAVES)) continue;
            return s.is(BlockTags.LEAVES) ? piles.get(s.getBlock()) : null;
        }
        return null;
    }

    private static boolean canReplace(BlockState state) {
        if (state.isAir()) return true;
        return state.canBeReplaced() && !(state.getBlock() instanceof DoublePlantBlock)
                && !(state.getBlock() instanceof com.avectus.environmentalclutter.block.ClutterBlock)
                && !state.is(Blocks.SNOW) && state.getFluidState().isEmpty();
    }
}
