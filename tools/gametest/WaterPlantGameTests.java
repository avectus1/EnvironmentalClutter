package com.avectus.environmentalclutter.test;

import com.avectus.environmentalclutter.EnvironmentalClutter;
import com.avectus.environmentalclutter.world.WaterPlantFeature;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;

@GameTestHolder(EnvironmentalClutter.MODID)
@PrefixGameTestTemplate(false)
public class WaterPlantGameTests {
    private static final Logger LOG = LogUtils.getLogger();

    private static void arena(GameTestHelper h, ServerLevel level) {
        for (int x = -9; x <= 25; x++) for (int z = -9; z <= 25; z++) for (int y = 2; y <= 8; y++) {
            BlockPos a = h.absolutePos(new BlockPos(x, y, z));
            if (level.getBlockState(a).is(Blocks.BARRIER)) level.setBlock(a, Blocks.AIR.defaultBlockState(), 2);
        }
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            h.setBlock(x, 0, z, Blocks.DIRT);
            h.setBlock(x, 1, z, x < 8 ? Blocks.WATER : Blocks.GRASS_BLOCK);   // pond (1 deep) | land at water level
            for (int y = 2; y <= 6; y++) h.setBlock(x, y, z, Blocks.AIR);
        }
    }

    private static void run(GameTestHelper h, Block plant, String mode) {
        ServerLevel level = h.getLevel();
        arena(h, level);
        var cf = new ConfiguredFeature<>(EnvironmentalClutter.WATER_PLANT.get(), new WaterPlantFeature.Config(plant, mode, 96, 7));
        cf.place(level, level.getChunkSource().getGenerator(), level.random, h.absolutePos(new BlockPos(8, 2, 8)));
        int inWater = 0, onLand = 0, landFar = 0, onSurface = 0;
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            if (h.getBlockState(new BlockPos(x, 1, z)).is(plant) && x < 8) inWater++;
            if (h.getBlockState(new BlockPos(x, 2, z)).is(plant) && x >= 8) { onLand++; if (x > 8) landFar++; }
            if (h.getBlockState(new BlockPos(x, 2, z)).is(plant) && x < 8 && mode.equals("surface")) onSurface++;
        }
        LOG.info("[WC-TEST] {} {} : lowerHalfInWater={} onLandAtShore(x=8)={} onLandAwayFromWater={} onWaterSurface={}",
                plant.getName().getString(), mode, inWater, onLand - landFar, landFar, onSurface);
    }

    @GameTest(template = "wc_test_arena", timeoutTicks = 100)
    public static void shore(GameTestHelper h) { run(h, Blocks.TALL_GRASS, "shore"); h.succeed(); }

    @GameTest(template = "wc_test_arena", timeoutTicks = 100)
    public static void surface(GameTestHelper h) { run(h, Blocks.LILY_PAD, "surface"); h.succeed(); }
}
