/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.network;


import net.neoforged.fml.common.EventBusSubscriber;
import com.diego.recruitsvillages.network.RVNetwork;
import com.diego.recruitsvillages.network.VillageMarkersMessage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;

@EventBusSubscriber(modid="recruitsvillages")
public final class MarkerEvents {
    @SubscribeEvent
    public static void onJoin(PlayerEvent.PlayerLoggedInEvent event) {
        Player player = event.getEntity();
        if (!(player instanceof ServerPlayer)) {
            return;
        }
        ServerPlayer player2 = (ServerPlayer)player;
        if (player2.level().getServer() == null) {
            return;
        }
        RVNetwork.sendTo(player2, VillageMarkersMessage.of(player2.level().getServer().overworld()));
    }

    private MarkerEvents() {
    }
}

