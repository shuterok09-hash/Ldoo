package com.talhanation.recruits.client.gui.worldmap.color;

import com.talhanation.recruits.client.gui.worldmap.pipeline.ChunkSamplingContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidTags;
import net.minecraft.world.level.material.MapColor;

public final class MapBlockColorResolver {
    private static final int WATER_BLUE = 0x1F5DA8;
    private MapBlockColorResolver() {}

    public static int resolveBaseRgb(ChunkSamplingContext context, BlockPos pos, BlockState state, MapTintSampler tintSampler) {
        return resolveBaseRgb(tintSampler, pos, state);
    }

    public static int resolveBaseRgb(BlockAndLightGetter level, BlockPos pos, BlockState state) {
        if (state.getFluidState().is(FluidTags.WATER)) return tuneTerrainRgb(WATER_BLUE);
        MapColor mapColor = state.getMapColor(level, pos);
        int rgb = mapColor == null ? 0 : mapColor.col;
        return (rgb & 0x00FFFFFF) == 0 ? 0 : tuneTerrainRgb(rgb);
    }

    public static void clearCaches() {}

    public static int resolveWaterNativeColor(MapSample sample, MapSample floor, int shoreNeighbors, int relief) {
        int waterRgb = blendRgb(sample.baseRgb(), WATER_BLUE, 0.32f);
        if ((waterRgb & 0x00FFFFFF) == 0) return 0x00000000;
        int depth = 4;
        int blendedRgb = waterRgb;
        if (floor != null && floor.isPresent()) {
            int floorRgb = floor.baseRgb();
            if ((floorRgb & 0x00FFFFFF) != 0) {
                depth = Math.max(1, sample.height() - floor.height());
                float waterAlpha = clamp(0.48f + Math.min(depth, 7) * 0.065f, 0.52f, 0.84f);
                blendedRgb = blendRgb(floorRgb, waterRgb, waterAlpha);
            }
        }
        return applyBrightnessToNativeColor(blendedRgb, MapReliefShading.computeWaterBrightness(shoreNeighbors, depth, relief));
    }

    public static int applyBrightnessToNativeColor(int rgb, float brightness) {
        return applyBrightnessToNativeColor(rgb, ColorMultiplier.uniform(brightness));
    }
    public static int applyBrightnessToNativeColor(int rgb, ColorMultiplier brightness) {
        int red = clampColor(Math.round(((rgb >> 16) & 0xFF) * brightness.red()));
        int green = clampColor(Math.round(((rgb >> 8) & 0xFF) * brightness.green()));
        int blue = clampColor(Math.round((rgb & 0xFF) * brightness.blue()));
        return 0xFF000000 | (red << 16) | (green << 8) | blue;
    }
    private static int tuneTerrainRgb(int rgb) {
        int red = (rgb >> 16) & 0xFF, green = (rgb >> 8) & 0xFF, blue = rgb & 0xFF;
        float gray = red * 0.30f + green * 0.59f + blue * 0.11f;
        red = tuneChannel(red, gray); green = tuneChannel(green, gray); blue = tuneChannel(blue, gray);
        return (red << 16) | (green << 8) | blue;
    }
    private static int tuneChannel(int value, float gray) {
        float saturated = gray + (value - gray) * 1.08f;
        float contrasted = 128.0f + (saturated - 128.0f) * 1.04f;
        return clampColor(Math.round(contrasted));
    }
    public static int blendRgb(int bottom, int top, float topAlpha) {
        float bottomAlpha = 1.0f - topAlpha;
        int red = clampColor(Math.round(((bottom >> 16) & 0xFF) * bottomAlpha + ((top >> 16) & 0xFF) * topAlpha));
        int green = clampColor(Math.round(((bottom >> 8) & 0xFF) * bottomAlpha + ((top >> 8) & 0xFF) * topAlpha));
        int blue = clampColor(Math.round((bottom & 0xFF) * bottomAlpha + (top & 0xFF) * topAlpha));
        return (red << 16) | (green << 8) | blue;
    }
    private static float clamp(float value, float min, float max) { return Math.max(min, Math.min(max, value)); }
    private static int clampColor(int value) { return Math.max(0, Math.min(255, value)); }
}
