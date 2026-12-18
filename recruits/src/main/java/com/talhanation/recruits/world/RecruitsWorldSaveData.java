package com.talhanation.recruits.world;

import com.mojang.serialization.Codec;
import com.talhanation.recruits.util.LegacySavedDataMigration;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.UUID;

public class RecruitsWorldSaveData extends SavedData {
    // Use a lowercase 26.2 SavedData id, retaining the old flat filename for import.
    private static final String DATA_ID = "recruits_world_id";
    private static final String LEGACY_FILE_ID = "recruitsWorldId";
    private static final Codec<RecruitsWorldSaveData> CODEC = CompoundTag.CODEC.xmap(
            tag -> load(tag, null),
            data -> data.save(new CompoundTag(), null)
    );
    private static final SavedDataType<RecruitsWorldSaveData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath("recruits", DATA_ID),
            () -> new RecruitsWorldSaveData(null),
            CODEC,
            null
    );
    private UUID worldId;

    public RecruitsWorldSaveData() {
        this.worldId = UUID.randomUUID();
        this.setDirty();
    }

    private RecruitsWorldSaveData(UUID worldId) {
        this.worldId = worldId == null ? UUID.randomUUID() : worldId;
        if (worldId == null) this.setDirty();
    }

    public static RecruitsWorldSaveData get(ServerLevel level) {
        return LegacySavedDataMigration.getOrMigrateFromFlatFile(
                level,
                TYPE,
                LEGACY_FILE_ID,
                tag -> load(tag, level.registryAccess())
        );
    }

    public static RecruitsWorldSaveData load(CompoundTag nbt, HolderLookup.Provider provider) {
        UUID worldId = nbt.getIntArray("WorldId").isPresent()
                ? UUIDUtil.uuidFromIntArray(nbt.getIntArray("WorldId").orElse(new int[4]))
                : null;
        return new RecruitsWorldSaveData(worldId);
    }

    public CompoundTag save(CompoundTag nbt, HolderLookup.Provider provider) {
        nbt.putIntArray("WorldId", UUIDUtil.uuidToIntArray(worldId));
        return nbt;
    }

    public UUID getWorldId() {
        return worldId;
    }
}
