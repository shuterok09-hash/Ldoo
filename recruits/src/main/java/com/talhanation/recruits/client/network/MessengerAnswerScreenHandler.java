package com.talhanation.recruits.client.network;

import com.talhanation.recruits.client.gui.MessengerAnswerScreen;
import com.talhanation.recruits.entities.MessengerEntity;
import com.talhanation.recruits.world.RecruitsPlayerInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

/**
 * Client-only screen handling for the messenger answer payload.
 *
 * This class is loaded reflectively from the common payload so the dedicated
 * server never resolves client GUI classes while CoreLib inspects payload types.
 */
public final class MessengerAnswerScreenHandler {
    private MessengerAnswerScreenHandler() {
    }

    public static void open(UUID recruitUUID, String message, CompoundTag playerInfoTag) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || player.level() == null) {
            return;
        }

        player.level().getEntitiesOfClass(
                        MessengerEntity.class,
                        player.getBoundingBox().inflate(16.0D),
                        messenger -> messenger.getUUID().equals(recruitUUID))
                .stream()
                .filter(Entity::isAlive)
                .findAny()
                .ifPresent(messenger -> minecraft.gui.setScreen(
                        new MessengerAnswerScreen(
                                messenger,
                                player,
                                message,
                                RecruitsPlayerInfo.getFromNBT(playerInfoTag))));
    }
}
