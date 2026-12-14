package com.avectus.environmentalclutter;

import com.avectus.environmentalclutter.block.LeafPileBlock;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.ArrayList;
import java.util.List;

/** One leaf pile per leaves type. Mod piles are only registered when that mod is installed (like the hollow logs). */
public final class LeafPiles {
    private LeafPiles() {}

    public static final List<String> VANILLA = List.of(
            "oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "azalea", "flowering_azalea");
    public static final List<String> REGIONS_UNEXPLORED = List.of(
            "alpha", "ashen", "bamboo", "baobab", "blackwood", "blue_magnolia", "brimwood", "cypress", "dead",
            "dead_pine", "eucalyptus", "golden_larch", "kapok", "larch", "lavender_wisteria", "magnolia", "maple",
            "orange_maple", "palm", "pine", "pink_magnolia", "red_maple", "redwood", "salmon_wisteria", "silver_birch",
            "sky_wisteria", "socotra", "white_magnolia", "willow");
    /** registered as ecologics_<name>_leaf_pile so they can't clash with RU's maples */
    public static final List<String> ECOLOGICS = List.of(
            "coconut", "green_maple", "orange_maple", "red_maple", "walnut", "yellow_maple");

    public static final List<DeferredBlock<LeafPileBlock>> ALL = new ArrayList<>();

    static void register() {
        VANILLA.forEach(w -> pile(w + "_leaf_pile", rl("minecraft", w + "_leaves"),
                w.equals("cherry") ? SoundType.CHERRY_LEAVES : w.contains("azalea") ? SoundType.AZALEA_LEAVES : SoundType.GRASS));
        if (ModList.get().isLoaded("regions_unexplored"))
            REGIONS_UNEXPLORED.forEach(w -> pile(w + "_leaf_pile", rl("regions_unexplored", w + "_leaves"), SoundType.GRASS));
        if (ModList.get().isLoaded("ecologics"))
            ECOLOGICS.forEach(w -> pile("ecologics_" + w + "_leaf_pile", rl("ecologics", w + "_leaves"), SoundType.GRASS));
    }

    private static ResourceLocation rl(String ns, String path) {
        return ResourceLocation.fromNamespaceAndPath(ns, path);
    }

    private static void pile(String name, ResourceLocation leaves, SoundType sound) {
        BlockBehaviour.Properties p = BlockBehaviour.Properties.of()
                .mapColor(MapColor.PLANT)
                .replaceable()
                .noCollission()
                .noOcclusion()
                .strength(0.1F)
                .sound(sound)
                .ignitedByLava()
                .pushReaction(PushReaction.DESTROY)
                .isViewBlocking((s, l, pos) -> false)
                .isSuffocating((s, l, pos) -> false);
        DeferredBlock<LeafPileBlock> block = EnvironmentalClutter.BLOCKS.register(name, () -> new LeafPileBlock(p, leaves));
        ALL.add(block);
        EnvironmentalClutter.TAB_ITEMS.add(EnvironmentalClutter.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties())));
    }

    /** leaf piles burn like carpets */
    static void flammability() {
        var fire = (net.minecraft.world.level.block.FireBlock) net.minecraft.world.level.block.Blocks.FIRE;
        for (DeferredBlock<LeafPileBlock> b : ALL) {
            if (!b.getId().getPath().equals("brimwood_leaf_pile")) fire.setFlammable(b.get(), 60, 100);
        }
    }

    public static Block sourceOf(LeafPileBlock pile) {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(pile.sourceLeaves());
    }
}
