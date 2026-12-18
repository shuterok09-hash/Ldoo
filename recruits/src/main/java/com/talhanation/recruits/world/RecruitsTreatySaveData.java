package com.talhanation.recruits.world;

import com.talhanation.recruits.util.LegacySavedDataMigration;



import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.resources.Identifier;
import com.mojang.serialization.Codec;
import net.minecraft.core.HolderLookup;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;

public class RecruitsTreatySaveData extends SavedData {

    private static final String DATA_NAME = "treaties_data";
    private static final Codec<RecruitsTreatySaveData> CODEC = CompoundTag.CODEC.xmap(
            tag -> load(tag, null),
            data -> data.save(new CompoundTag(), null)
    );
    private static final SavedDataType<RecruitsTreatySaveData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath("recruits", DATA_NAME),
            RecruitsTreatySaveData::new,
            CODEC,
            null
    );
    private Map<String, Long> treaties = new HashMap<>();

    public RecruitsTreatySaveData() {
        this.setDirty();
    }

    public static RecruitsTreatySaveData get(ServerLevel level) {
        return LegacySavedDataMigration.getOrMigrateFromFlatFile(
                level,
                TYPE,
                "recruits",
                DATA_NAME,
                DATA_NAME,
                tag -> load(tag, level.registryAccess())
        );
    }

    public static RecruitsTreatySaveData load(CompoundTag nbt, HolderLookup.Provider provider) {
        RecruitsTreatySaveData data = new RecruitsTreatySaveData();
        data.treaties = RecruitsTreatyManager.mapFromNbt(nbt.getCompoundOrEmpty("treaties"));
        return data;
    }

    public CompoundTag save(CompoundTag nbt, HolderLookup.Provider provider) {
        nbt.put("treaties", RecruitsTreatyManager.mapToNbt(treaties));
        return nbt;
    }

    public Map<String, Long> getTreaties() {
        return treaties;
    }

    public void setTreaties(Map<String, Long> treaties) {
        this.treaties = new HashMap<>(treaties);
        this.setDirty();
    }
}
