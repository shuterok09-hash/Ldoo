package com.talhanation.recruits.world;

import com.talhanation.recruits.util.LegacySavedDataMigration;

import com.mojang.serialization.Codec;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashMap;
import java.util.Map;

public class RecruitsTeamSaveData extends SavedData {
    private Map<String, RecruitsFaction> teams = new HashMap<>();

    private static final Codec<RecruitsTeamSaveData> CODEC = CompoundTag.CODEC.xmap(
            tag -> load(tag, null),
            data -> data.save(new CompoundTag(), null)
    );
    private static final SavedDataType<RecruitsTeamSaveData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath("recruits", "teams"),
            RecruitsTeamSaveData::new,
            CODEC,
            null
    );

    public static RecruitsTeamSaveData get(ServerLevel level) {
        return LegacySavedDataMigration.getOrMigrateFromFlatFile(
                level,
                TYPE,
                "recruits",
                "teams",
                "recruitsTeamSaveData",
                tag -> load(tag, level.registryAccess())
        );
    }

    public static RecruitsTeamSaveData load(CompoundTag nbt, HolderLookup.Provider provider) {
        RecruitsTeamSaveData data = new RecruitsTeamSaveData();
        data.teams = loadTeams(nbt.getListOrEmpty("Teams"));
        return data;
    }

    private static Map<String, RecruitsFaction> loadTeams(ListTag list) {
        Map<String, RecruitsFaction> loadedTeams = new HashMap<>();
        for (int i = 0; i < list.size(); ++i) {
            CompoundTag nbt = list.getCompoundOrEmpty(i);
            RecruitsFaction faction = new RecruitsFaction();
            faction.setStringID(nbt.getStringOr("TeamName", ""));
            faction.setTeamDisplayName(nbt.getStringOr("TeamDisplayName", ""));
            faction.setTeamLeaderID(UUIDUtil.uuidFromIntArray(nbt.getIntArray("TeamLeaderID").orElse(new int[4])));
            faction.setTeamLeaderName(nbt.getStringOr("TeamLeaderName", ""));
            faction.setBanner(nbt.getCompoundOrEmpty("TeamBanner"));
            faction.setPlayers(nbt.getIntOr("Players", 0));
            faction.setNPCs(nbt.getIntOr("NPCs", 0));
            faction.setMaxPlayers(nbt.getIntOr("MaxPlayers", 0));
            faction.setMaxNPCs(nbt.getIntOr("MaxNPCs", 0));
            ListTag requests = nbt.getListOrEmpty("JoinRequests");
            for (int j = 0; j < requests.size(); ++j) {
                faction.getJoinRequests().add(requests.getStringOr(j, ""));
            }
            faction.setUnitColor(nbt.getByte("Color").orElse((byte) 0));
            faction.setTeamColor(nbt.getIntOr("TeamColor", 0));
            faction.setMaxNPCsPerPlayer(nbt.getIntOr("maxNpcsPerPlayer", 0));
            loadedTeams.put(faction.getStringID(), faction);
        }
        return loadedTeams;
    }

    public CompoundTag save(CompoundTag nbt, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (RecruitsFaction faction : teams.values()) {
            CompoundTag tag = new CompoundTag();
            tag.putString("TeamName", faction.getStringID());
            tag.putString("TeamDisplayName", faction.getTeamDisplayName());
            tag.putIntArray("TeamLeaderID", UUIDUtil.uuidToIntArray(faction.getTeamLeaderUUID()));
            tag.putString("TeamLeaderName", faction.getTeamLeaderName());
            tag.put("TeamBanner", faction.getBanner());
            tag.putInt("Players", faction.getPlayers());
            tag.putInt("NPCs", faction.getNPCs());
            tag.putInt("MaxPlayers", faction.getMaxPlayers());
            tag.putInt("MaxNPCs", faction.getMaxNPCs());
            ListTag requests = new ListTag();
            for (String request : faction.getJoinRequests()) {
                requests.add(StringTag.valueOf(request));
            }
            tag.put("JoinRequests", requests);
            tag.putByte("Color", faction.getUnitColor());
            tag.putInt("TeamColor", faction.getTeamColor());
            tag.putInt("maxNpcsPerPlayer", faction.getMaxNPCsPerPlayer());
            list.add(tag);
        }
        nbt.put("Teams", list);
        return nbt;
    }

    public Map<String, RecruitsFaction> getTeams() {
        return teams;
    }

    public void setTeams(Map<String, RecruitsFaction> teams) {
        this.teams = teams;
        this.setDirty();
    }
}
