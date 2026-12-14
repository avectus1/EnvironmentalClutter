package com.avectus.environmentalclutter.test;

import com.avectus.environmentalclutter.EnvironmentalClutter;
import com.avectus.environmentalclutter.block.ClutterBlock;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import org.slf4j.Logger;

/** Diagnostics only (run with the game-test server). */
@GameTestHolder(EnvironmentalClutter.MODID)
@PrefixGameTestTemplate(false)
public class ClutterGameTests {
    private static final Logger LOG = LogUtils.getLogger();

    @GameTest(template = "wc_test_arena", timeoutTicks = 100)
    public static void diagnose(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
        for (String id : new String[]{"minecraft:plains", "minecraft:forest", "minecraft:snowy_plains", "minecraft:beach",
                "minecraft:taiga", "regions_unexplored:redwoods", "regions_unexplored:prairie", "regions_unexplored:frozen_tundra"}) {
            var key = ResourceKey.create(Registries.BIOME, ResourceLocation.parse(id));
            var biome = biomes.getHolder(key);
            if (biome.isEmpty()) { LOG.info("[WC-TEST] {} : (biome not present)", id); continue; }
            var steps = biome.get().value().getGenerationSettings().features();
            StringBuilder sb = new StringBuilder();
            int step = GenerationStep.Decoration.VEGETAL_DECORATION.ordinal();
            if (steps.size() > step) {
                for (var pf : steps.get(step)) {
                    pf.unwrapKey().ifPresent(k -> { if (k.location().getNamespace().equals(EnvironmentalClutter.MODID)) sb.append(k.location().getPath()).append(' '); });
                }
            }
            LOG.info("[WC-TEST] {} : {}", id, sb.length() == 0 ? "NO environmentalclutter features" : sb.toString());
        }

        // Same check Minecraft does before generating chunks: throws "Feature order cycle found" on conflicts.
        try {
            var all = biomes.holders().map(h -> (net.minecraft.core.Holder<Biome>) h).toList();
            net.minecraft.world.level.biome.FeatureSorter.buildFeaturesPerStep(all, b -> b.value().getGenerationSettings().features(), true);
            LOG.info("[WC-TEST] feature order check: OK across {} biomes", all.size());
        } catch (Exception e) {
            LOG.error("[WC-TEST] feature order check FAILED: {}", e.getMessage());
        }

        // Placement test: grass floor with short grass on top, run the configured features directly.
        var configured = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        for (String f : new String[]{"pebbles_common", "twigs", "pebbles_snowy", "extra_short_grass"}) {
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                helper.setBlock(x, 0, z, Blocks.GRASS_BLOCK);
                helper.setBlock(x, 1, z, (x + z) % 3 == 0 ? Blocks.AIR : Blocks.SHORT_GRASS);
                for (int y = 2; y <= 8; y++) helper.setBlock(x, y, z, Blocks.AIR);  // clear the test frame's barrier ceiling
            }
            for (int x = -9; x <= 25; x++) for (int z = -9; z <= 25; z++) for (int y = 2; y <= 8; y++) {
                BlockPos a = helper.absolutePos(new BlockPos(x, y, z));
                if (level.getBlockState(a).is(Blocks.BARRIER)) level.setBlock(a, Blocks.AIR.defaultBlockState(), 2);
            }
            ConfiguredFeature<?, ?> cf = configured.get(ResourceLocation.fromNamespaceAndPath(EnvironmentalClutter.MODID, f));
            BlockPos origin = helper.absolutePos(new BlockPos(8, 1, 8));
            int ok = 0;
            for (int i = 0; i < 10; i++) if (cf != null && cf.place(level, level.getChunkSource().getGenerator(), level.random, origin)) ok++;
            int count = 0;
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++)
                if (helper.getBlockState(new BlockPos(x, 1, z)).getBlock() instanceof ClutterBlock) count++;
            BlockPos c = helper.absolutePos(new BlockPos(8, 0, 8));
            int h = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c.getX(), c.getZ());
            StringBuilder where = new StringBuilder();
            BlockPos.betweenClosed(origin.offset(-9, -3, -9), origin.offset(9, 6, 9)).forEach(p -> {
                if (level.getBlockState(p).getBlock() instanceof ClutterBlock && where.length() < 300)
                    where.append(p.getY() - c.getY()).append(level.getBlockState(p.below()).getBlock().getName().getString()).append(',');
            });
            LOG.info("[WC-TEST] feature {} : exists={} successfulRuns={}/10 clutterBlocksOnFloor={} floorAbsY={} heightmapAtCenter={} placed(relY+blockBelow)={}",
                    f, cf != null, ok, count, c.getY(), h, where);
            BlockPos.betweenClosed(origin.offset(-9, -3, -9), origin.offset(9, 6, 9)).forEach(p -> {
                if (level.getBlockState(p).getBlock() instanceof ClutterBlock) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            });
        }
        // fallen hollow log: placement, joints between pieces, cover
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            helper.setBlock(x, 0, z, Blocks.GRASS_BLOCK);
            for (int y = 1; y <= 8; y++) helper.setBlock(x, y, z, Blocks.AIR);
        }
        ConfiguredFeature<?, ?> logCf = configured.get(ResourceLocation.fromNamespaceAndPath(EnvironmentalClutter.MODID, "fallen_hollow_oak_log"));
        boolean placedLog = false;
        for (int i = 0; i < 20 && !placedLog; i++)
            placedLog = logCf.place(level, level.getChunkSource().getGenerator(), level.random, helper.absolutePos(new BlockPos(6, 1, 6)));
        StringBuilder logs = new StringBuilder();
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            var st = helper.getBlockState(new BlockPos(x, 1, z));
            if (st.getBlock() instanceof com.avectus.environmentalclutter.block.HollowLogBlock)
                logs.append(String.format("(%d,%d axis=%s cover=%s pos=%s neg=%s) ", x, z, st.getValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS),
                        st.getValue(com.avectus.environmentalclutter.block.HollowLogBlock.COVER),
                        st.getValue(com.avectus.environmentalclutter.block.HollowLogBlock.CONNECTED_POS),
                        st.getValue(com.avectus.environmentalclutter.block.HollowLogBlock.CONNECTED_NEG)));
        }
        LOG.info("[WC-TEST] fallen log placed={} pieces: {}", placedLog, logs);
        // snow layer on top of a lying log -> snow cover; removing it -> no cover
        BlockPos lp = new BlockPos(2, 3, 2);
        helper.setBlock(lp, com.avectus.environmentalclutter.EnvironmentalClutter.BLOCKS.getEntries().stream()
                .filter(h -> h.getId().getPath().equals("hollow_oak_log")).findFirst().get().get().defaultBlockState()
                .setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, net.minecraft.core.Direction.Axis.X));
        helper.setBlock(lp.above(), Blocks.SNOW);
        var withSnow = helper.getBlockState(lp).getValue(com.avectus.environmentalclutter.block.HollowLogBlock.COVER);
        helper.setBlock(lp.above(), Blocks.AIR);
        var noSnow = helper.getBlockState(lp).getValue(com.avectus.environmentalclutter.block.HollowLogBlock.COVER);
        LOG.info("[WC-TEST] snow layer on top -> cover={} ; snow removed -> cover={}", withSnow, noSnow);
        // cobwebs: a leaf canopy at y=5 over open air, run the feature with probability 1
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            helper.setBlock(x, 0, z, Blocks.GRASS_BLOCK);
            for (int y = 1; y <= 8; y++) helper.setBlock(x, y, z, y == 5 ? Blocks.OAK_LEAVES.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true) : Blocks.AIR.defaultBlockState());
        }
        var web = new ConfiguredFeature<>(EnvironmentalClutter.LEAF_COBWEB.get(),
                new net.minecraft.world.level.levelgen.feature.configurations.ProbabilityFeatureConfiguration(1.0F));
        int webs = 0;
        for (int i = 0; i < 10; i++) if (web.place(level, level.getChunkSource().getGenerator(), level.random, helper.absolutePos(new BlockPos(8, 1, 8)))) webs++;
        int found = 0; BlockPos one = null;
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++)
            if (helper.getBlockState(new BlockPos(x, 4, z)).is(EnvironmentalClutter.HANGING_COBWEB.get())) { found++; one = new BlockPos(x, 4, z); }
        String afterLeafRemoved = "n/a";
        if (one != null) {
            helper.setBlock(one.above(), Blocks.AIR);
            afterLeafRemoved = helper.getBlockState(one).getBlock().getName().getString();
        }
        LOG.info("[WC-TEST] cobweb runs placed={}/10 websUnderLeaves={} ; after removing the leaf above -> {}", webs, found, afterLeafRemoved);
        // leaf piles: oak canopy over x<8, birch canopy over x>=8 && z<8, open sky elsewhere; carpets stand in for the piles
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            helper.setBlock(x, 0, z, Blocks.GRASS_BLOCK);
            for (int y = 1; y <= 8; y++) helper.setBlock(x, y, z, Blocks.AIR);
            if (x < 8) helper.setBlock(x, 6, z, Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
            else if (z < 8) helper.setBlock(x, 6, z, Blocks.BIRCH_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
        }
        ConfiguredFeature<?, ?> piles = configured.get(ResourceLocation.fromNamespaceAndPath(EnvironmentalClutter.MODID, "leaf_piles"));
        for (int i = 0; i < 20; i++) piles.place(level, level.getChunkSource().getGenerator(), level.random, helper.absolutePos(new BlockPos(8, 1, 8)));
        var oakPile = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(EnvironmentalClutter.MODID, "oak_leaf_pile"));
        var birchPile = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(EnvironmentalClutter.MODID, "birch_leaf_pile"));
        int oakOk = 0, birchOk = 0, wrong = 0;
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            var st = helper.getBlockState(new BlockPos(x, 1, z));
            boolean oak = x < 8, birch = x >= 8 && z < 8;
            if (st.is(oakPile)) { if (oak) oakOk++; else wrong++; }
            else if (st.is(birchPile)) { if (birch) birchOk++; else wrong++; }
        }
        LOG.info("[WC-TEST] leaf piles: underOak={} underBirch={} wrongPlaceOrType={}", oakOk, birchOk, wrong);
        // a pile breaks when the block under it goes away
        BlockPos pp = new BlockPos(3, 1, 3);
        helper.setBlock(pp, oakPile);
        helper.setBlock(pp.below(), Blocks.AIR);
        LOG.info("[WC-TEST] pile after removing the ground -> {}", helper.getBlockState(pp).getBlock().getName().getString());
        var recipes = level.getRecipeManager();
        LOG.info("[WC-TEST] pile recipe loaded={} compost(oak pile)={}",
                recipes.byKey(ResourceLocation.fromNamespaceAndPath(EnvironmentalClutter.MODID, "oak_leaf_pile")).isPresent(),
                net.minecraft.world.level.block.ComposterBlock.COMPOSTABLES.getFloat(oakPile.asItem()) > 0
                        || oakPile.asItem().builtInRegistryHolder().getData(net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps.COMPOSTABLES) != null);
        // pond: flat dirt+grass ground 4 deep, forced bridge
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            for (int y = -4; y <= 0; y++) helper.setBlock(x, y, z, y == 0 ? Blocks.GRASS_BLOCK : Blocks.DIRT);
            for (int y = 1; y <= 8; y++) helper.setBlock(x, y, z, Blocks.AIR);
            if ((x * 7 + z * 3) % 4 == 0) helper.setBlock(x, 1, z, Blocks.SHORT_GRASS);
        }
        var pondCfg = new com.avectus.environmentalclutter.world.PondFeature.Config(
                java.util.Optional.of(ResourceLocation.parse("regions_unexplored:duckweed")), 1.0F,
                java.util.Optional.of(ResourceLocation.parse("environmentalclutter:cherry_leaf_pile")), 2, 3,
                1.0F, ResourceLocation.parse("minecraft:cherry_slab"), ResourceLocation.parse("minecraft:cherry_fence"), 3, 4);
        var pond = new ConfiguredFeature<>(EnvironmentalClutter.POND.get(), pondCfg);
        boolean pondOk = pond.place(level, level.getChunkSource().getGenerator(), level.random, helper.absolutePos(new BlockPos(8, 1, 8)));
        int water = 0, lily = 0, slabs = 0, fences = 0, banks = 0, waterOnTop = 0;
        StringBuilder map = new StringBuilder();
        for (int z = 0; z < 16; z++) {
            map.append("\n");
            for (int x = 0; x < 16; x++) {
                var g = helper.getBlockState(new BlockPos(x, 0, z));
                var a = helper.getBlockState(new BlockPos(x, 1, z));
                if (g.is(Blocks.WATER)) water++;
                if (a.is(Blocks.WATER)) waterOnTop++;
                if (a.is(Blocks.LILY_PAD)) lily++;
                if (a.is(Blocks.CHERRY_SLAB)) slabs++;
                if (a.is(Blocks.CHERRY_FENCE)) fences++;
                if (a.getBlock() instanceof com.avectus.environmentalclutter.block.LeafPileBlock && g.is(Blocks.WATER)
                        && a.getValue(com.avectus.environmentalclutter.block.LeafPileBlock.FLOATING)) banks++;
                map.append(a.is(Blocks.CHERRY_SLAB) ? '=' : a.is(Blocks.CHERRY_FENCE) ? '#' : a.is(Blocks.LILY_PAD) ? 'o'
                        : a.getBlock() instanceof com.avectus.environmentalclutter.block.LeafPileBlock ? '*' : g.is(Blocks.WATER) ? '~' : '.');
            }
        }
        LOG.info("[WC-TEST] pond placed={} waterCells={} lilyPads={} slabs={} fences={} floatingPiles={} waterAboveGround={} map:{}",
                pondOk, water, lily, slabs, fences, banks, waterOnTop, map);
        helper.succeed();
    }
}
