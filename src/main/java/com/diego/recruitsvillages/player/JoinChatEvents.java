/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.player;


import net.neoforged.fml.common.EventBusSubscriber;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.player.PlayerFactionService;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;

@EventBusSubscriber(modid="recruitsvillages")
public final class JoinChatEvents {
    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        String message = event.getRawText().trim().toLowerCase();
        if (!message.equals(((String)RecruitsVillagesConfig.JOIN_PHRASE.get()).trim().toLowerCase())) {
            return;
        }
        ServerPlayer player = event.getPlayer();
        Level level = player.level();
        if (!(level instanceof ServerLevel)) {
            return;
        }
        ServerLevel level2 = (ServerLevel)level;
        FactionData faction = PlayerFactionService.nearestVillage(level2, player);
        if (faction == null) {
            player.sendSystemMessage((Component)Component.literal((String)"There is no village here to join.").withStyle(ChatFormatting.GRAY));
            return;
        }
        boolean joined = PlayerFactionService.join(player, level2, faction);
        if (joined) {
            player.sendSystemMessage((Component)Component.literal((String)("You have joined " + faction.getName() + "!")).withStyle(ChatFormatting.GREEN));
        } else {
            player.sendSystemMessage((Component)Component.literal((String)(faction.getName() + " cannot accept you right now.")).withStyle(ChatFormatting.RED));
        }
    }

    private JoinChatEvents() {
    }
}

