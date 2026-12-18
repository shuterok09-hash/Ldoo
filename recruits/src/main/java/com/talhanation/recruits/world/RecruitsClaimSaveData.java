package com.talhanation.recruits.world;

import com.talhanation.recruits.util.LegacySavedDataMigration;

import com.mojang.serialization.Codec;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.List;

public class RecruitsClaimSaveData extends SavedData {
    private List<RecruitsClaim> claimList = new ArrayList<>();

    private static final Codec<RecruitsClaimSaveData> CODEC = CompoundTag.CODEC.xmap(
            tag -> load(tag, null),
            data -> data.save(new CompoundTag(), null)
    );
    private static final SavedDataType<RecruitsClaimSaveData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath("recruits", "claims"),
            RecruitsClaimSaveData::new,
            CODEC,
            null
    );

    public static RecruitsClaimSaveData get(ServerLevel level) {
        return LegacySavedDataMigration.getOrMigrateFromFlatFile(
                level,
                TYPE,
                "recruits",
                "claims",
                "recruitsClaims",
                tag -> load(tag, level.registryAccess())
        );
    }

    public static RecruitsClaimSaveData load(CompoundTag nbt, HolderLookup.Provider provider) {
        RecruitsClaimSaveData data = new RecruitsClaimSaveData();
        if (nbt.contains("claims")) {
            ListTag list = nbt.getListOrEmpty("claims");
            for (Tag tag : list) {
                if (tag instanceof CompoundTag compound) {
                    data.claimList.add(RecruitsClaim.fromNBT(compound));
                }
            }
        }
        return data;
    }

    public CompoundTag save(CompoundTag nbt, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (RecruitsClaim claim : this.claimList) {
            list.add(claim.toNBT());
        }
        nbt.put("claims", list);
        return nbt;
    }

    public List<RecruitsClaim> getAllClaims() {
        return this.claimList;
    }

    public void setAllClaims(List<RecruitsClaim> claims) {
        this.claimList = claims;
        this.setDirty();
    }
}
