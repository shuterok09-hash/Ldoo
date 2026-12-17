/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.player;


import net.neoforged.fml.common.EventBusSubscriber;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.network.OpenGuideMessage;
import com.diego.recruitsvillages.network.RVNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;

@EventBusSubscriber(modid="recruitsvillages")
public final class TutorialBook {
    private static final String GIVEN_FLAG = "recruitsvillages:tutorialGiven";
    private static final String GUIDE_TAG = "RVGuide";

    @SubscribeEvent
    public static void onFirstJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!((Boolean)RecruitsVillagesConfig.TUTORIAL_BOOK_ENABLED.get()).booleanValue()) {
            return;
        }
        Player player = event.getEntity();
        if (!(player instanceof ServerPlayer)) {
            return;
        }
        ServerPlayer player2 = (ServerPlayer)player;
        CompoundTag persisted = player2.getPersistentData().getCompoundOrEmpty("PlayerPersisted");
        if (persisted.getBooleanOr(GIVEN_FLAG, false)) {
            return;
        }
        persisted.putBoolean(GIVEN_FLAG, true);
        player2.getPersistentData().put("PlayerPersisted", (Tag)persisted);
        ItemStack guide = TutorialBook.guideItem();
        if (!player2.getInventory().add(guide)) {
            player2.drop(guide, false);
        }
        player2.sendSystemMessage((Component)Component.literal((String)"You have been given a guide to Living Villages \u2014 right-click it, or type /rvguide.").withStyle(ChatFormatting.GRAY));
    }

    public static ItemStack guideItem() {
        ItemStack stack = new ItemStack((ItemLike)Items.BOOK);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Guide to Living Villages").withStyle(ChatFormatting.GOLD).withStyle(s -> s.withItalic(false)));
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putBoolean(GUIDE_TAG, true));
        return stack;
    }

    public static boolean isGuide(ItemStack stack) {
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        return stack.is(Items.BOOK) && customData != null && customData.copyTag().getBooleanOr(GUIDE_TAG, false);
    }

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickItem event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (!TutorialBook.isGuide(event.getItemStack())) {
            return;
        }
        Player player = event.getEntity();
        if (!(player instanceof ServerPlayer)) {
            return;
        }
        ServerPlayer player2 = (ServerPlayer)player;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        TutorialBook.open(player2);
    }

    public static void open(ServerPlayer player) {
        boolean creative = player.gameMode.getGameModeForPlayer() == GameType.CREATIVE;
        RVNetwork.sendTo(player, new OpenGuideMessage(creative));
    }

    private TutorialBook() {
    }
}

