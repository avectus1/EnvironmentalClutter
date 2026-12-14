package com.avectus.environmentalclutter;

import com.avectus.environmentalclutter.block.HollowLogBlock;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.List;
import java.util.Set;

/** Registers one hollow log per wood type. Mod woods are only registered when that mod is installed. */
public final class HollowLogs {
    private HollowLogs() {}

    public static final List<String> VANILLA = List.of(
            "oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry");

    /** Every Regions Unexplored log/stem (block ids). */
    public static final List<String> REGIONS_UNEXPLORED = List.of(
            "hollow_baobab_log", "hollow_blackwood_log", "hollow_cypress_log", "hollow_dead_log",
            "hollow_eucalyptus_log", "hollow_kapok_log", "hollow_larch_log", "hollow_magnolia_log",
            "hollow_maple_log", "hollow_palm_log", "hollow_pine_log", "hollow_redwood_log",
            "hollow_willow_log", "hollow_silver_birch_log", "hollow_alpha_log", "hollow_ashen_log",
            "hollow_joshua_log", "hollow_socotra_log", "hollow_wisteria_log", "hollow_bamboo_log",
            "hollow_small_oak_log", "hollow_brimwood_log", "hollow_cobalt_log",
            "hollow_blue_bioshroom_stem", "hollow_green_bioshroom_stem",
            "hollow_pink_bioshroom_stem", "hollow_yellow_bioshroom_stem");

    /** Ecologics woods. Its maple is registered as "ecologics_maple" so it can't clash with RU's maple. */
    public static final List<String> ECOLOGICS = List.of("walnut", "coconut", "azalea", "ecologics_maple");

    /** Nether woods don't burn, like vanilla crimson/warped stems. */
    /** RU's thin "small logs" get the thin, climbable hollow version. */
    private static final Set<String> SMALL = Set.of("hollow_bamboo_log", "hollow_small_oak_log");

    private static final Set<String> FIREPROOF = Set.of(
            "hollow_brimwood_log", "hollow_cobalt_log", "hollow_yellow_bioshroom_stem");

    static void register() {
        VANILLA.forEach(w -> log("hollow_" + w + "_log", w.equals("cherry") ? SoundType.CHERRY_WOOD : SoundType.WOOD,
                rl("minecraft", w + "_log")));
        if (ModList.get().isLoaded("regions_unexplored")) {
            // hollow_<wood>_log -> regions_unexplored:<wood>_log, hollow_<x>_stem -> regions_unexplored:<x>_stem
            REGIONS_UNEXPLORED.forEach(id -> log(id, id.endsWith("_stem") ? SoundType.STEM : SoundType.WOOD,
                    rl("regions_unexplored", id.substring("hollow_".length()))));
        }
        if (ModList.get().isLoaded("ecologics")) {
            ECOLOGICS.forEach(w -> log("hollow_" + w + "_log", SoundType.WOOD,
                    rl("ecologics", (w.equals("ecologics_maple") ? "maple" : w) + "_log")));
        }
    }

    private static net.minecraft.resources.ResourceLocation rl(String ns, String path) {
        return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(ns, path);
    }

    private static void log(String name, SoundType sound, net.minecraft.resources.ResourceLocation baseLog) {
        boolean flammable = !FIREPROOF.contains(name);
        BlockBehaviour.Properties props = BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD)
                .instrument(NoteBlockInstrument.BASS)
                .strength(2.0F)
                .sound(sound)
                .noOcclusion();
        if (flammable) props = props.ignitedByLava();
        final BlockBehaviour.Properties p = props;
        DeferredBlock<HollowLogBlock> block = EnvironmentalClutter.BLOCKS.register(name, () -> SMALL.contains(name)
                ? new com.avectus.environmentalclutter.block.SmallHollowLogBlock(p, flammable, baseLog)
                : new HollowLogBlock(p, flammable, baseLog));
        EnvironmentalClutter.TAB_ITEMS.add(EnvironmentalClutter.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties())));
    }
}
