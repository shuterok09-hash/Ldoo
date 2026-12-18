package com.talhanation.recruits.world;

import com.mojang.serialization.Codec;
import com.talhanation.recruits.util.LegacySavedDataMigration;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class RecruitPlayerUnitSaveData extends SavedData {
    public static final Map<UUID, Integer> recruitCountMap = new HashMap<>();
    private static final String DATA_NAME = "recruit_player_unit_data";
    private static final Codec<RecruitPlayerUnitSaveData> CODEC = CompoundTag.CODEC.xmap(
            tag -> load(tag, null),
            data -> data.save(new CompoundTag(), null)
    );
    private static final SavedDataType<RecruitPlayerUnitSaveData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath("recruits", DATA_NAME),
            RecruitPlayerUnitSaveData::new,
            CODEC,
            null
    );

    public RecruitPlayerUnitSaveData() {
        recruitCountMap.clear();
        this.setDirty();
    }

    public static RecruitPlayerUnitSaveData load(CompoundTag nbt, HolderLookup.Provider provider) {
        RecruitPlayerUnitSaveData data = new RecruitPlayerUnitSaveData();
        CompoundTag recruitCounts = nbt.getCompoundOrEmpty("recruitCounts");

        for (String uuidKey : recruitCounts.keySet()) {
            UUID uuid = UUID.fromString(uuidKey);
            int count = recruitCounts.getIntOr(uuidKey, 0);
            recruitCountMap.put(uuid, count);
        }

        return data;
    }

    public CompoundTag save(CompoundTag nbt, HolderLookup.Provider provider) {
        CompoundTag recruitCounts = new CompoundTag();

        for (Map.Entry<UUID, Integer> entry : recruitCountMap.entrySet()) {
            recruitCounts.putInt(entry.getKey().toString(), entry.getValue());
        }

        nbt.put("recruitCounts", recruitCounts);
        return nbt;
    }

    public void setRecruitCount(UUID playerUUID, int count) {
        recruitCountMap.put(playerUUID, count);
        this.setDirty();
    }

    public Map<UUID, Integer> getRecruitCountMap() {
        return recruitCountMap;
    }

    public static RecruitPlayerUnitSaveData get(ServerLevel level) {
        return LegacySavedDataMigration.getOrMigrateFromFlatFile(
                level,
                TYPE,
                "recruits",
                DATA_NAME,
                DATA_NAME,
                tag -> load(tag, level.registryAccess())
        );
    }
}
