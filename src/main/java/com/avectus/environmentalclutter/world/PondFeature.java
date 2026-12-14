package com.avectus.environmentalclutter.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * A small shallow pond dug into flat ground: duckweed floating on it, leaf piles on the banks and, sometimes,
 * a little wooden bridge across. Gives up (places nothing) on slopes, near caves or under trees, so it never leaks.
 * Blocks from mods that aren't installed are skipped.
 */
public class PondFeature extends Feature<PondFeature.Config> {

    public record Config(Optional<ResourceLocation> floating, float floatingChance,
                         Optional<ResourceLocation> bankPile, int bankPileMin, int bankPileMax,
                         float bridgeChance, ResourceLocation bridgeSlab, ResourceLocation bridgeFence,
                         int minRadius, int maxRadius) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.optionalFieldOf("floating").forGetter(Config::floating),
                Codec.floatRange(0, 1).optionalFieldOf("floating_chance", 0.3F).forGetter(Config::floatingChance),
                ResourceLocation.CODEC.optionalFieldOf("floating_pile").forGetter(Config::bankPile),
                Codec.intRange(0, 32).optionalFieldOf("floating_pile_min", 2).forGetter(Config::bankPileMin),
                Codec.intRange(0, 32).optionalFieldOf("floating_pile_max", 3).forGetter(Config::bankPileMax),
                Codec.floatRange(0, 1).optionalFieldOf("bridge_chance", 0.3F).forGetter(Config::bridgeChance),
                ResourceLocation.CODEC.fieldOf("bridge_slab").forGetter(Config::bridgeSlab),
                ResourceLocation.CODEC.fieldOf("bridge_fence").forGetter(Config::bridgeFence),
                Codec.intRange(2, 7).optionalFieldOf("min_radius", 3).forGetter(Config::minRadius),
                Codec.intRange(2, 7).optionalFieldOf("max_radius", 5).forGetter(Config::maxRadius)
        ).apply(i, Config::new));
    }

    public PondFeature() {
        super(Config.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        // hilly biomes rarely have a flat spot right at the origin: look around the chunk a bit
        for (int attempt = 0; attempt < 8; attempt++) {
            BlockPos o = attempt == 0 ? ctx.origin() : ctx.origin().offset(ctx.random().nextInt(9) - 4, 0, ctx.random().nextInt(9) - 4);
            if (tryPlace(ctx.level(), ctx.random(), ctx.config(), o)) return true;
        }
        return false;
    }

    private boolean tryPlace(WorldGenLevel level, RandomSource rand, Config cfg, BlockPos o) {
        int waterY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, o.getX(), o.getZ()) - 1;   // the ground block becomes water

        // shape: a few overlapping ellipses, deeper in the middle
        int r = cfg.minRadius() + rand.nextInt(Math.max(1, cfg.maxRadius() - cfg.minRadius() + 1));
        int blobs = 2 + rand.nextInt(2);
        double[][] b = new double[blobs][4];
        for (int i = 0; i < blobs; i++) {
            b[i][0] = i == 0 ? 0 : rand.nextInt(r + 1) - r / 2.0;
            b[i][1] = i == 0 ? 0 : rand.nextInt(r + 1) - r / 2.0;
            b[i][2] = r * (0.6 + rand.nextDouble() * 0.4);
            b[i][3] = r * (0.6 + rand.nextDouble() * 0.4);
        }
        Set<Long> pond = new HashSet<>();
        java.util.Map<Long, Integer> depth = new java.util.HashMap<>();
        for (int dx = -r - 3; dx <= r + 3; dx++) for (int dz = -r - 3; dz <= r + 3; dz++) {
            double best = 9;
            for (double[] e : b) {
                double nx = (dx - e[0]) / e[2], nz = (dz - e[1]) / e[3];
                best = Math.min(best, nx * nx + nz * nz);
            }
            if (best < 1.0) {
                long k = key(dx, dz);
                pond.add(k);
                depth.put(k, best < 0.25 ? 3 : best < 0.6 ? 2 : 1);
            }
        }
        if (pond.size() < 8) return false;

        // checks: flat ground, solid bottom, a solid rim at water level, nothing woody overhead
        for (long k : pond) {
            int dx = kx(k), dz = kz(k);
            BlockPos col = o.offset(dx, 0, dz);
            int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, col.getX(), col.getZ()) - 1;
            if (ground != waterY && ground != waterY + 1) return false;   // a one-block step gets dug down
            BlockPos top = new BlockPos(col.getX(), waterY, col.getZ());
            if (!level.getFluidState(top).isEmpty()) return false;
            for (int y = 1; y <= depth.get(k); y++) if (!level.getBlockState(top.below(y)).isSolid()) return false;
            for (int y = 1; y <= 4; y++) {
                BlockState above = level.getBlockState(top.above(y));
                if (above.is(BlockTags.LOGS) || above.is(BlockTags.LEAVES) && y <= 2) return false;
            }
        }
        for (long k : pond) for (Direction d : Direction.Plane.HORIZONTAL) {
            long n = key(kx(k) + d.getStepX(), kz(k) + d.getStepZ());
            if (pond.contains(n)) continue;
            BlockPos rim = o.offset(kx(n), 0, kz(n)).atY(waterY);
            if (!level.getBlockState(rim).isSolid() || !level.getFluidState(rim).isEmpty()) return false;
            int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, rim.getX(), rim.getZ()) - 1;
            if (ground > waterY + 1) return false;   // too steep a bank
        }

        // dig
        BlockState water = Blocks.WATER.defaultBlockState();
        for (long k : pond) {
            BlockPos top = o.offset(kx(k), 0, kz(k)).atY(waterY);
            for (int y = 1; y <= 3; y++) {   // clear grass and flowers above
                BlockState above = level.getBlockState(top.above(y));
                boolean step = y == 1 && (above.is(BlockTags.DIRT) || above.is(Blocks.GRASS_BLOCK));
                if (!above.isAir() && (step || above.canBeReplaced() || above.is(BlockTags.FLOWERS) || above.is(Blocks.PINK_PETALS)))
                    level.setBlock(top.above(y), Blocks.AIR.defaultBlockState(), 2);
            }
            int d = depth.get(k);
            for (int y = 0; y < d; y++) level.setBlock(top.below(y), water, 2);
            BlockPos bottom = top.below(d);
            float f = rand.nextFloat();
            level.setBlock(bottom, f < 0.2F ? Blocks.CLAY.defaultBlockState() : f < 0.35F ? Blocks.GRAVEL.defaultBlockState()
                    : Blocks.DIRT.defaultBlockState(), 2);
        }
        // banks: under water the grass would look odd, the rim stays as it is

        // a little bridge across the middle
        if (rand.nextFloat() < cfg.bridgeChance()) buildBridge(level, rand, o, waterY, pond, cfg);
        // a few fallen leaf piles floating on the water
        Block pile = resolve(cfg.bankPile());
        if (pile != null) {
            java.util.List<BlockPos> spots = new java.util.ArrayList<>();
            for (long k : pond) {
                BlockPos p = o.offset(kx(k), 0, kz(k)).atY(waterY + 1);
                if (level.isEmptyBlock(p) && pile.defaultBlockState().canSurvive(level, p)) spots.add(p);
            }
            net.minecraft.Util.shuffle(spots, rand);
            int want = cfg.bankPileMin() + rand.nextInt(Math.max(1, cfg.bankPileMax() - cfg.bankPileMin() + 1));
            for (int i = 0; i < Math.min(want, spots.size()); i++) {
                BlockPos p = spots.get(i);
                level.setBlock(p, pile instanceof com.avectus.environmentalclutter.block.LeafPileBlock lp ? lp.stateAt(level, p) : pile.defaultBlockState(), 2);
            }
        }
        // duckweed (or whatever floats) on the surface, around the bridge
        Block floating = resolve(cfg.floating());
        float floatChance = cfg.floatingChance();
        if (floating == null) { floating = Blocks.LILY_PAD; floatChance /= 4; }   // without RU: a few lily pads
        for (long k : pond) {
            if (rand.nextFloat() >= floatChance) continue;
            BlockPos p = o.offset(kx(k), 0, kz(k)).atY(waterY + 1);
            if (level.isEmptyBlock(p)) level.setBlock(p, floating.defaultBlockState(), 2);
        }


        return true;
    }

    /** a straight 2-wide slab deck with fence rails, across the pond's middle, landing on the banks at both ends */
    private boolean buildBridge(WorldGenLevel level, RandomSource rand, BlockPos o, int waterY, Set<Long> pond, Config cfg) {
        Block slab = resolve(Optional.of(cfg.bridgeSlab())), fence = resolve(Optional.of(cfg.bridgeFence()));
        if (!(slab instanceof SlabBlock) || fence == null) return false;
        boolean alongX = rand.nextBoolean();
        int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
        for (long k : pond) {
            int along = alongX ? kx(k) : kz(k), across = alongX ? kz(k) : kx(k);
            if (across == 0 || across == 1) { lo = Math.min(lo, along); hi = Math.max(hi, along); }
        }
        if (lo == Integer.MAX_VALUE || hi - lo < 2) return false;
        lo -= 1; hi += 1;   // land on the banks
        int y = waterY + 1;
        // the ends must be on solid, open ground
        for (int a : new int[]{lo, hi}) for (int c = -1; c <= 2; c++) {
            BlockPos p = alongX ? o.offset(a, 0, c).atY(y) : o.offset(c, 0, a).atY(y);
            if (!level.getBlockState(p.below()).isSolid()) return false;
        }
        BlockState deck = slab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        Set<BlockPos> fences = new HashSet<>();
        for (int a = lo; a <= hi; a++) for (int c = -1; c <= 2; c++) {
            BlockPos p = alongX ? o.offset(a, 0, c).atY(y) : o.offset(c, 0, a).atY(y);
            boolean rail = c == -1 || c == 2;
            if (rail && (a == lo || a == hi)) continue;          // open ends so you can walk on
            BlockState here = level.getBlockState(p);
            if (!here.isAir() && !(here.canBeReplaced() && here.getFluidState().isEmpty())) continue;
            level.setBlock(p, rail ? fence.defaultBlockState() : deck, 2);
            if (rail) fences.add(p);
        }
        for (BlockPos p : fences) level.setBlock(p, Block.updateFromNeighbourShapes(level.getBlockState(p), level, p), 2);
        return true;
    }

    private static Block resolve(Optional<ResourceLocation> id) {
        return id.flatMap(BuiltInRegistries.BLOCK::getOptional).filter(b -> b != Blocks.AIR).orElse(null);
    }

    private static long key(int x, int z) { return ((long) x << 32) | (z & 0xFFFFFFFFL); }
    private static int kx(long k) { return (int) (k >> 32); }
    private static int kz(long k) { return (int) k; }
}
