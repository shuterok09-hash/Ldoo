package com.talhanation.recruits.client.network;

import com.talhanation.recruits.client.ClientManager;
import com.talhanation.recruits.client.gui.MessengerTreatyAnswerScreen;
import com.talhanation.recruits.client.gui.NobleTradeScreen;
import com.talhanation.recruits.client.gui.worldmap.storage.WorldMapCacheManager;
import com.talhanation.recruits.client.gui.worldmap.storage.WorldMapStorageId;
import com.talhanation.recruits.entities.MessengerEntity;
import com.talhanation.recruits.entities.VillagerNobleEntity;
import com.talhanation.recruits.world.RecruitsPlayerInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

/**
 * Client-only handlers for UI and world-map payloads. Common payload classes
 * invoke this class reflectively to keep client Minecraft types off servers.
 */
public final class ClientboundUiPayloadHandler {
    private ClientboundUiPayloadHandler() {
    }

    public static void openNobleTrade(UUID nobleId) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || player.level() == null) {
            return;
        }

        player.level().getEntitiesOfClass(
                        VillagerNobleEntity.class,
                        player.getBoundingBox().inflate(16.0D),
                        noble -> noble.getUUID().equals(nobleId))
                .stream()
                .filter(Entity::isAlive)
                .findAny()
                .ifPresent(noble -> minecraft.gui.setScreen(new NobleTradeScreen(noble, player)));
    }

    public static void openTreatyAnswer(UUID messengerId, int durationHours, CompoundTag playerInfoTag) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || player.level() == null) {
            return;
        }

        player.level().getEntitiesOfClass(
                        MessengerEntity.class,
                        player.getBoundingBox().inflate(16.0D),
                        messenger -> messenger.getUUID().equals(messengerId))
                .stream()
                .filter(Entity::isAlive)
                .findAny()
                .ifPresent(messenger -> minecraft.gui.setScreen(
                        new MessengerTreatyAnswerScreen(
                                messenger,
                                player,
                                durationHours,
                                RecruitsPlayerInfo.getFromNBT(playerInfoTag))));
    }

    public static void setWorldIdentity(UUID worldId) {
        if (worldId == null) {
            return;
        }

        WorldMapStorageId.setServerWorldId(worldId);
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null) {
            WorldMapCacheManager.getInstance().initialize(minecraft.level);
        }
        ClientManager.loadRoutes();
        ClientManager.loadSpecialStates();
    }
}
