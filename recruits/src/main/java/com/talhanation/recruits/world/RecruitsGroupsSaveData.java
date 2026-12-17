package com.talhanation.recruits.world;

import net.minecraft.core.UUIDUtil;
import net.minecraft.core.HolderLookup;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

public class RecruitsGroupsSaveData extends SavedData {
    private static final String FILE_ID = "recruitsGroups";
    private List<RecruitsGroup> groups = new ArrayList<>();
    private Map<UUID, UUID> redirects = new HashMap<>();
    private Map<UUID, UUID> recruitRedirects = new HashMap<>();
    public static RecruitsGroupsSaveData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(RecruitsGroupsSaveData::new, RecruitsGroupsSaveData::load), FILE_ID);
    }

    public static RecruitsGroupsSaveData load(CompoundTag nbt, HolderLookup.Provider provider) {
        RecruitsGroupsSaveData data = new RecruitsGroupsSaveData();
        if (nbt.contains("groups", Tag.TAG_LIST)) {
            ListTag list = nbt.getList("groups", Tag.TAG_COMPOUND);
            for (Tag t : list) {
                data.groups.add(RecruitsGroup.fromNBT((CompoundTag) t));
            }
        }

        if (nbt.contains("redirects", Tag.TAG_LIST)) {
            ListTag redirectList = nbt.getList("redirects", Tag.TAG_COMPOUND);
            for (Tag t : redirectList) {
                CompoundTag tag = (CompoundTag) t;
                UUID oldId = UUIDUtil.uuidFromIntArray(tag.getIntArray("old").orElse(new int[4]));
                UUID newId = UUIDUtil.uuidFromIntArray(tag.getIntArray("new").orElse(new int[4]));
                data.redirects.put(oldId, newId);
            }
        }

        if (nbt.contains("recruitRedirects", Tag.TAG_LIST)) {
            ListTag recruitRedirectList = nbt.getList("recruitRedirects", Tag.TAG_COMPOUND);
            for (Tag t : recruitRedirectList) {
                CompoundTag tag = (CompoundTag) t;
                UUID oldId = UUIDUtil.uuidFromIntArray(tag.getIntArray("recruit").orElse(new int[4]));
                UUID newId = UUIDUtil.uuidFromIntArray(tag.getIntArray("group").orElse(new int[4]));
                data.recruitRedirects.put(oldId, newId);
            }
        }

        return data;
    }

    @Override
    public CompoundTag save(CompoundTag nbt, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (RecruitsGroup group : this.groups) {
            list.add(group.toNBT());
        }
        nbt.put("groups", list);

        ListTag redirectList = new ListTag();
        for (Map.Entry<UUID, UUID> e : redirects.entrySet()) {
            CompoundTag tag = new CompoundTag();
            tag.putIntArray("old", UUIDUtil.uuidToIntArray(e.getKey()));
            tag.putIntArray("new", UUIDUtil.uuidToIntArray(e.getValue()));
            redirectList.add(tag);
        }
        nbt.put("redirects", redirectList);

        ListTag recruitRedirectList = new ListTag();
        for (Map.Entry<UUID, UUID> e : recruitRedirects.entrySet()) {
            CompoundTag tag = new CompoundTag();
            tag.putIntArray("recruit", UUIDUtil.uuidToIntArray(e.getKey()));
            tag.putIntArray("group", UUIDUtil.uuidToIntArray(e.getValue()));
            recruitRedirectList.add(tag);
        }
        nbt.put("recruitRedirects", recruitRedirectList);

        return nbt;
    }

    public List<RecruitsGroup> getAllGroups() {
        return this.groups;
    }

    public void setAllGroups(List<RecruitsGroup> groups) {
        this.groups = groups;
    }

    public Map<UUID, UUID> getRedirects() {
        return redirects;
    }

    public Map<UUID, UUID> getRecruitRedirects() {
        return recruitRedirects;
    }

    public void setRedirects(Map<UUID, UUID> map){
        this.redirects = map;
    }

    public void setRecruitRedirects(Map<UUID, UUID> map){
        this.recruitRedirects = map;
    }
}


