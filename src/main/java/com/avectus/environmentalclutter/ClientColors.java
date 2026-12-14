package com.avectus.environmentalclutter;

import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.world.level.FoliageColor;
import net.minecraft.world.level.GrassColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/** Tints the moss layer of mossy pebbles with the biome's grass colour (works with any biome mod, e.g. RU). */
@EventBusSubscriber(modid = EnvironmentalClutter.MODID, value = Dist.CLIENT)
public final class ClientColors {
    private ClientColors() {}

    @SubscribeEvent
    public static void blockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> {
            if (tintIndex != 0) return -1;
            return level != null && pos != null
                    ? BiomeColors.getAverageGrassColor(level, pos)
                    : GrassColor.getDefaultColor();
        }, EnvironmentalClutter.MOSSY_PEBBLES.get());
        // Leaf tufts on twigs follow the biome's foliage colour.
        event.register((state, level, pos, tintIndex) -> {
            if (tintIndex != 0) return -1;
            return level != null && pos != null
                    ? BiomeColors.getAverageFoliageColor(level, pos)
                    : FoliageColor.getDefaultColor();
        }, EnvironmentalClutter.TWIGS.get());
        // Hollow RU eucalyptus: same rainbow bark tint RU uses (hue from x+y+z, defaults of RU's client config).
        eucalyptus().ifPresent(b -> event.register((state, level, pos, tintIndex) ->
                tintIndex == 0 && pos != null ? rainbow(pos.getX() + pos.getY() + pos.getZ()) : -1, b));
        // Leaf piles take whatever colour the leaves they come from have (vanilla, RU and Ecologics colour handlers alike).
        for (var pile : LeafPiles.ALL) {
            event.register((state, level, pos, tintIndex) -> {
                if (tintIndex != 0 || !(state.getBlock() instanceof com.avectus.environmentalclutter.block.LeafPileBlock lp)) return -1;
                var leaves = LeafPiles.sourceOf(lp).defaultBlockState();
                return net.minecraft.client.Minecraft.getInstance().getBlockColors().getColor(leaves, level, pos, 0);
            }, pile.get());
        }
    }

    private static java.util.Optional<net.minecraft.world.level.block.Block> eucalyptus() {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(EnvironmentalClutter.MODID, "hollow_eucalyptus_log"));
    }

    /** HSB colour with hue = sum / 25, saturation 0.5, brightness 0.8 (matches Regions Unexplored defaults). */
    private static int rainbow(int sum) {
        float hue = sum / 25.0F;
        hue -= (float) Math.floor(hue);
        return net.minecraft.util.Mth.hsvToRgb(hue, 0.5F, 0.8F);
    }

    @SubscribeEvent
    public static void itemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> tintIndex == 1 ? GrassColor.get(0.5D, 1.0D) : -1,
                EnvironmentalClutter.MOSSY_PEBBLES.get());
        event.register((stack, tintIndex) -> tintIndex == 1 ? FoliageColor.getDefaultColor() : -1,
                EnvironmentalClutter.TWIGS.get());
        eucalyptus().ifPresent(b -> event.register((stack, tintIndex) -> tintIndex == 0 ? rainbow(8) : -1, b));
        for (var pile : LeafPiles.ALL) {
            event.register((stack, tintIndex) -> {
                if (tintIndex != 0 || !(pile.get() instanceof com.avectus.environmentalclutter.block.LeafPileBlock lp)) return -1;
                var leaves = LeafPiles.sourceOf(lp);
                var leavesItem = leaves.asItem();
                int c = leavesItem == net.minecraft.world.item.Items.AIR ? -1
                        : net.minecraft.client.Minecraft.getInstance().getItemColors().getColor(new net.minecraft.world.item.ItemStack(leavesItem), 0);
                if (c != -1) return c;
                // some mods (e.g. RU's silver birch) only tint the block, not the item: use the block's colour instead
                try {
                    return net.minecraft.client.Minecraft.getInstance().getBlockColors()
                            .getColor(leaves.defaultBlockState(), null, net.minecraft.core.BlockPos.ZERO, 0);
                } catch (RuntimeException e) {
                    return -1;
                }
            }, pile.get());
        }
    }
}
