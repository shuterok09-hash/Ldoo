/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.player;

import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.network.OpenGuideMessage;
import com.diego.recruitsvillages.network.RVNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="recruitsvillages")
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
        CompoundTag persisted = player2.getPersistentData().m_128469_("PlayerPersisted");
        if (persisted.m_128471_(GIVEN_FLAG)) {
            return;
        }
        persisted.m_128379_(GIVEN_FLAG, true);
        player2.getPersistentData().m_128365_("PlayerPersisted", (Tag)persisted);
        ItemStack guide = TutorialBook.guideItem();
        if (!player2.m_150109_().m_36054_(guide)) {
            player2.m_36176_(guide, false);
        }
        player2.m_213846_((Component)Component.m_237113_((String)"You have been given a guide to Living Villages \u2014 right-click it, or type /rvguide.").m_130940_(ChatFormatting.GRAY));
    }

    public static ItemStack guideItem() {
        ItemStack stack = new ItemStack((ItemLike)Items.f_42517_);
        stack.m_41714_((Component)Component.m_237113_((String)"Guide to Living Villages").m_130940_(ChatFormatting.GOLD).m_130938_(s -> s.m_131155_(Boolean.valueOf(false))));
        stack.m_41784_().m_128379_(GUIDE_TAG, true);
        TutorialBook.addLore(stack, "Right-click to open.");
        return stack;
    }

    private static void addLore(ItemStack stack, String ... lines) {
        CompoundTag display = stack.m_41698_("display");
        ListTag lore = display.m_128437_("Lore", 8);
        for (String line : lines) {
            lore.add((Object)StringTag.m_129297_((String)Component.Serializer.m_130703_((Component)Component.m_237113_((String)line).m_130940_(ChatFormatting.GRAY).m_130938_(s -> s.m_131155_(Boolean.valueOf(false))))));
        }
        display.m_128365_("Lore", (Tag)lore);
    }

    public static boolean isGuide(ItemStack stack) {
        return stack.m_150930_(Items.f_42517_) && stack.m_41782_() && stack.m_41783_().m_128471_(GUIDE_TAG);
    }

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickItem event) {
        if (event.getLevel().f_46443_) {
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
        boolean creative = player.f_8941_.m_9290_() == GameType.CREATIVE;
        RVNetwork.sendTo(player, new OpenGuideMessage(creative));
    }

    private TutorialBook() {
    }
}

