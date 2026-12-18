package com.talhanation.recruits.client.gui.worldmap.render.tile;

/**
 * Compatibility hook retained for the tile-cache lifecycle.
 *
 * Texture uploads are now handled by WorldMapTextureAtlas through DynamicTexture,
 * which delegates GPU work to Minecraft's active rendering backend.
 */
final class WorldMapTextureUploader implements AutoCloseable {
    void prepare() {
        // DynamicTexture manages its own GPU resources.
    }

    @Override
    public void close() {
        // No standalone GPU buffers are owned by this helper anymore.
    }
}
