package com.talhanation.recruits.network;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

/** Small compatibility wrapper for sending Recruits payloads to one player. */
public final class RecruitsPacketUtils {
    private RecruitsPacketUtils() {
    }

    public static void sendTo(Player player, CustomPacketPayload payload) {
        if (player instanceof ServerPlayer serverPlayer) {
            PacketDistributor.sendToPlayer(serverPlayer, payload);
        }
    }
}
