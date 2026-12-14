package com.avectus.environmentalclutter;

import com.avectus.environmentalclutter.block.ClutterBlock;
import com.avectus.environmentalclutter.world.GroundClutterFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;

@Mod(EnvironmentalClutter.MODID)
public class EnvironmentalClutter {
    public static final String MODID = "environmentalclutter";

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, MODID);

    static final List<DeferredItem<?>> TAB_ITEMS = new ArrayList<>();


    public static final DeferredBlock<ClutterBlock> TWIGS = clutter("twigs", SoundType.WOOD, MapColor.WOOD);
    public static final DeferredBlock<ClutterBlock> STONE_PEBBLES = clutter("stone_pebbles", SoundType.STONE, MapColor.STONE);
    public static final DeferredBlock<ClutterBlock> MOSSY_PEBBLES = clutter("mossy_pebbles", SoundType.STONE, MapColor.STONE);
    public static final DeferredBlock<ClutterBlock> BEACH_PEBBLES = clutter("beach_pebbles", SoundType.STONE, MapColor.SAND);
    public static final DeferredBlock<ClutterBlock> SNOWY_PEBBLES = clutter("snowy_pebbles", SoundType.STONE, MapColor.SNOW);
    public static final DeferredBlock<ClutterBlock> RED_SANDSTONE_PEBBLES = clutter("red_sandstone_pebbles", SoundType.STONE, MapColor.COLOR_ORANGE);

    /** Mushrooms that sit on fallen logs (no item: they drop the vanilla mushroom). */
    public static final DeferredBlock<com.avectus.environmentalclutter.block.LogMushroomBlock> BROWN_LOG_MUSHROOM =
            BLOCKS.register("brown_log_mushroom", () -> new com.avectus.environmentalclutter.block.LogMushroomBlock(
                    BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.BROWN_MUSHROOM), () -> net.minecraft.world.level.block.Blocks.BROWN_MUSHROOM));
    public static final DeferredBlock<com.avectus.environmentalclutter.block.LogMushroomBlock> RED_LOG_MUSHROOM =
            BLOCKS.register("red_log_mushroom", () -> new com.avectus.environmentalclutter.block.LogMushroomBlock(
                    BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.RED_MUSHROOM), () -> net.minecraft.world.level.block.Blocks.RED_MUSHROOM));

    public static final DeferredHolder<Feature<?>, com.avectus.environmentalclutter.world.WaterPlantFeature> WATER_PLANT =
            FEATURES.register("water_plant", com.avectus.environmentalclutter.world.WaterPlantFeature::new);
    /** Cobweb hanging under leaves (no item: drops/pick-block give the vanilla cobweb). */
    public static final DeferredBlock<com.avectus.environmentalclutter.block.HangingCobwebBlock> HANGING_COBWEB =
            BLOCKS.register("hanging_cobweb", () -> new com.avectus.environmentalclutter.block.HangingCobwebBlock(
                    BlockBehaviour.Properties.of().mapColor(net.minecraft.world.level.material.MapColor.WOOL)
                            .noCollission().strength(4.0F).pushReaction(PushReaction.DESTROY)
                            .sound(net.minecraft.world.level.block.SoundType.COBWEB)));
    public static final DeferredHolder<Feature<?>, com.avectus.environmentalclutter.world.LeafCobwebFeature> LEAF_COBWEB =
            FEATURES.register("leaf_cobweb", com.avectus.environmentalclutter.world.LeafCobwebFeature::new);

    public static final DeferredHolder<Feature<?>, com.avectus.environmentalclutter.world.PondFeature> POND =
            FEATURES.register("pond", com.avectus.environmentalclutter.world.PondFeature::new);
    public static final DeferredHolder<Feature<?>, com.avectus.environmentalclutter.world.LeafPileFeature> LEAF_PILE =
            FEATURES.register("leaf_pile", com.avectus.environmentalclutter.world.LeafPileFeature::new);
    public static final DeferredHolder<Feature<?>, GroundClutterFeature> GROUND_CLUTTER =
            FEATURES.register("ground_clutter", GroundClutterFeature::new);
    public static final DeferredHolder<Feature<?>, com.avectus.environmentalclutter.world.FallenHollowLogFeature> FALLEN_HOLLOW_LOG =
            FEATURES.register("fallen_hollow_log", com.avectus.environmentalclutter.world.FallenHollowLogFeature::new);

    private static DeferredBlock<ClutterBlock> clutter(String name, SoundType sound, MapColor color) {
        DeferredBlock<ClutterBlock> block = BLOCKS.registerBlock(name, ClutterBlock::new,
                BlockBehaviour.Properties.of()
                        .mapColor(color)
                        .noCollission()
                        .instabreak()
                        .sound(sound)
                        .pushReaction(PushReaction.DESTROY));
        TAB_ITEMS.add(ITEMS.registerSimpleBlockItem(block));
        return block;
    }

    public EnvironmentalClutter(IEventBus modBus) {
        HollowLogs.register();
        LeafPiles.register();
        // 1.12.0-1.12.3 had "moss carpet with mushroom" blocks; old worlds turn them into the plain log mushrooms
        BLOCKS.addAlias(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(MODID, "brown_mossy_mushroom"),
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(MODID, "brown_log_mushroom"));
        BLOCKS.addAlias(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(MODID, "red_mossy_mushroom"),
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(MODID, "red_log_mushroom"));
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        FEATURES.register(modBus);
        modBus.addListener(this::addToTabs);
        modBus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent e) -> e.enqueueWork(LeafPiles::flammability));
    }

    private void addToTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            TAB_ITEMS.forEach(event::accept);
        }
    }
}
