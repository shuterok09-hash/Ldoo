package com.talhanation.recruits.client.gui.worldmap.render.tile;

import com.talhanation.recruits.Main;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.util.BitSet;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Keeps map tiles in one persistent dynamic texture.
 *
 * Minecraft 26.2 routes texture updates through its GPU abstraction. The CPU-backed
 * DynamicTexture is used here instead of binding a GL texture directly.
 */
final class WorldMapTextureAtlas implements AutoCloseable {
    static final int ATLAS_SIZE = 1024;
    private static final int SLOTS_PER_SIDE = ATLAS_SIZE / WorldMapRenderTileKey.PIXEL_SIZE;
    private static final int CAPACITY = SLOTS_PER_SIDE * SLOTS_PER_SIDE;
    private static final AtomicLong ATLAS_SEQUENCE = new AtomicLong();

    private final DynamicTexture texture =
            new DynamicTexture("Recruits world map atlas", ATLAS_SIZE, ATLAS_SIZE, true);
    private final Identifier textureId =
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "worldmap/atlas_" + ATLAS_SEQUENCE.incrementAndGet());
    private final BitSet usedSlots = new BitSet(CAPACITY);

    WorldMapTextureAtlas() {
        Minecraft.getInstance().getTextureManager().register(textureId, texture);
    }

    Slot allocate() {
        int index = usedSlots.nextClearBit(0);
        if (index >= CAPACITY) return null;

        usedSlots.set(index);
        return new Slot(this, index);
    }

    void release(Slot slot) {
        if (slot != null && slot.atlas == this) {
            usedSlots.clear(slot.index);
        }
    }

    void upload(Slot slot, int[] pixels, WorldMapTextureUploader ignoredUploader) {
        uploadRegion(
                slot,
                pixels,
                0,
                0,
                WorldMapRenderTileKey.PIXEL_SIZE,
                WorldMapRenderTileKey.PIXEL_SIZE,
                ignoredUploader);
    }

    void uploadRegion(
            Slot slot,
            int[] pixels,
            int x,
            int y,
            int width,
            int height,
            WorldMapTextureUploader ignoredUploader) {
        if (slot == null || slot.atlas != this || !usedSlots.get(slot.index)) {
            throw new IllegalStateException("Invalid world map atlas slot");
        }
        if (pixels == null || pixels.length != WorldMapRenderTileKey.PIXEL_SIZE * WorldMapRenderTileKey.PIXEL_SIZE) {
            throw new IllegalArgumentException("Invalid world map render tile pixel count");
        }
        if (x < 0 || y < 0 || width <= 0 || height <= 0
                || x + width > WorldMapRenderTileKey.PIXEL_SIZE
                || y + height > WorldMapRenderTileKey.PIXEL_SIZE) {
            throw new IllegalArgumentException("Invalid world map render tile upload area");
        }

        var image = texture.getPixels();
        int destX = slot.pixelX() + x;
        int destY = slot.pixelY() + y;
        for (int row = 0; row < height; row++) {
            int sourceRow = (y + row) * WorldMapRenderTileKey.PIXEL_SIZE + x;
            for (int column = 0; column < width; column++) {
                image.setPixel(destX + column, destY + row, pixels[sourceRow + column]);
            }
        }

        // DynamicTexture submits the updated CPU image using the active GPU backend.
        texture.upload();
    }

    Identifier textureId() {
        return textureId;
    }

    boolean isEmpty() {
        return usedSlots.isEmpty();
    }

    @Override
    public void close() {
        usedSlots.clear();
        try {
            Minecraft.getInstance().getTextureManager().release(textureId);
        } catch (Exception ignored) {
            texture.close();
        }
    }

    record Slot(WorldMapTextureAtlas atlas, int index) {
        private int pixelX() {
            return (index % SLOTS_PER_SIDE) * WorldMapRenderTileKey.PIXEL_SIZE;
        }

        private int pixelY() {
            return (index / SLOTS_PER_SIDE) * WorldMapRenderTileKey.PIXEL_SIZE;
        }

        float u1() {
            return (float) pixelX() / ATLAS_SIZE;
        }

        float v1() {
            return (float) pixelY() / ATLAS_SIZE;
        }

        float u2() {
            return (float) (pixelX() + WorldMapRenderTileKey.PIXEL_SIZE) / ATLAS_SIZE;
        }

        float v2() {
            return (float) (pixelY() + WorldMapRenderTileKey.PIXEL_SIZE) / ATLAS_SIZE;
        }
    }
}
