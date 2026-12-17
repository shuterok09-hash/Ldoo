/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.player;

import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.player.PlayerFactionService;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="recruitsvillages")
public final class JoinChatEvents {
    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        String message = event.getRawText().trim().toLowerCase();
        if (!message.equals(((String)RecruitsVillagesConfig.JOIN_PHRASE.get()).trim().toLowerCase())) {
            return;
        }
        ServerPlayer player = event.getPlayer();
        Level level = player.m_9236_();
        if (!(level instanceof ServerLevel)) {
            return;
        }
        ServerLevel level2 = (ServerLevel)level;
        FactionData faction = PlayerFactionService.nearestVillage(level2, player);
        if (faction == null) {
            player.m_213846_((Component)Component.m_237113_((String)"There is no village here to join.").m_130940_(ChatFormatting.GRAY));
            return;
        }
        boolean joined = PlayerFactionService.join(player, level2, faction);
        if (joined) {
            player.m_213846_((Component)Component.m_237113_((String)("You have joined " + faction.getName() + "!")).m_130940_(ChatFormatting.GREEN));
        } else {
            player.m_213846_((Component)Component.m_237113_((String)(faction.getName() + " cannot accept you right now.")).m_130940_(ChatFormatting.RED));
        }
    }

    private JoinChatEvents() {
    }
}

