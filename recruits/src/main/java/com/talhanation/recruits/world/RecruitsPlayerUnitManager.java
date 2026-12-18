package com.talhanation.recruits.world;
import com.talhanation.recruits.network.RecruitsPacketUtils;

import com.talhanation.recruits.FactionEvents;
import com.talhanation.recruits.Main;
import com.talhanation.recruits.config.RecruitsServerConfig;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import com.talhanation.recruits.network.MessageToClientUpdateUnitInfo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;

public class RecruitsPlayerUnitManager {
    private Map<UUID, Integer> recruitCountMap = new HashMap<>();
    public void load(ServerLevel level) {
        RecruitPlayerUnitSaveData data = RecruitPlayerUnitSaveData.get(level);

        recruitCountMap = data.getRecruitCountMap();
    }

    public void save(ServerLevel level) {
        RecruitPlayerUnitSaveData data = RecruitPlayerUnitSaveData.get(level);

        for (Map.Entry<UUID, Integer> entry : recruitCountMap.entrySet()) {
            data.setRecruitCount(entry.getKey(), entry.getValue());
        }

        data.setDirty();
    }

    public int getRecruitCount(UUID playerUUID) {
        return recruitCountMap.getOrDefault(playerUUID, 0);
    }

    public void setRecruitCount(Player player, int count) {
        recruitCountMap.put(player.getUUID(), count);


    }

    public void addRecruits(UUID playerUUID, int count) {
        recruitCountMap.put(playerUUID, getRecruitCount(playerUUID) + count);

    }

    public void removeRecruits(UUID playerUUID, int count) {
        recruitCountMap.put(playerUUID, Math.max(getRecruitCount(playerUUID) - count, 0));

    }

    public void recountRecruits(MinecraftServer server, UUID playerUUID) {
        if (server == null || playerUUID == null) return;

        int owned = 0;
        for (ServerLevel level : server.getAllLevels()) {
            for (AbstractRecruitEntity recruit : level.getEntities(EntityTypeTest.forClass(AbstractRecruitEntity.class), r -> true)) {
                if (recruit.isAlive() && recruit.isOwned() && playerUUID.equals(recruit.getOwnerUUID())) {
                    owned++;
                }
            }
        }

        recruitCountMap.put(playerUUID, owned);
    }

    public boolean canPlayerRecruit(String stringId, UUID playerUUID) {
        return getRemainingRecruitSlots(stringId, playerUUID) > 0;
    }

    public int getRemainingRecruitSlots(String stringId, UUID playerUUID) {
        RecruitsFaction recruitsFaction = FactionEvents.recruitsFactionManager.getFactionByStringID(stringId);
        int currentRecruitCount = getRecruitCount(playerUUID);
        int maxRecruitCount;

        if (recruitsFaction == null) {
            maxRecruitCount = RecruitsServerConfig.MaxRecruitsForPlayer.get();
        } else {
            // Zero means no faction-wide NPC cap.
            int factionLimit = recruitsFaction.maxNPCs == 0 ? Integer.MAX_VALUE : recruitsFaction.maxNPCs;
            if (recruitsFaction.npcs >= factionLimit) return 0;

            maxRecruitCount = playerUUID.equals(recruitsFaction.getTeamLeaderUUID())
                    ? factionLimit
                    : recruitsFaction.getMaxNPCsPerPlayer();
        }

        return Math.max(maxRecruitCount - currentRecruitCount, 0);
    }

    public void broadCastUnitInfoToPlayer(Player player) {
        if (player == null) return;

        String factionID = null;
        if(player.getTeam() != null){
            factionID = player.getTeam().getName();
        }

        RecruitsPacketUtils.sendTo((ServerPlayer) player, new MessageToClientUpdateUnitInfo(
                        RecruitsServerConfig.NobleVillagerNeedsVillagers.get(),
                        getRemainingRecruitSlots(factionID, player.getUUID())
                ));
    }

}