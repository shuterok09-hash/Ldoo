/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.player;


import net.neoforged.fml.common.EventBusSubscriber;
import com.diego.recruitsvillages.RecruitsVillages;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.LivingVillagesSavedData;
import com.diego.recruitsvillages.materialize.FactionLedger;
import com.talhanation.recruits.FactionEvent;
import com.talhanation.recruits.world.RecruitsFaction;
import java.util.ArrayList;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;

@EventBusSubscriber(modid="recruitsvillages")
public final class PlayerFactionEvents {
    private static final UUID AI_OWNER = new UUID(0L, 0L);

    @SubscribeEvent
    public static void onFactionCreated(FactionEvent.Created event) {
        if (!((Boolean)RecruitsVillagesConfig.FACTION_LEDGER_ENABLED.get()).booleanValue()) {
            return;
        }
        ServerPlayer creator = event.getCreator();
        RecruitsFaction rf = event.getFaction();
        ServerLevel level = event.getLevel();
        if (creator == null || rf == null || level == null) {
            return;
        }
        UUID owner = rf.getTeamLeaderUUID();
        if (owner == null || owner.equals(AI_OWNER)) {
            return;
        }
        LivingVillagesSavedData data = LivingVillagesSavedData.get(level);
        if (PlayerFactionEvents.findByStringID(data, rf.getStringID()) != null) {
            return;
        }
        FactionData faction = FactionData.create(rf.getTeamDisplayName() != null ? rf.getTeamDisplayName() : rf.getStringID());
        faction.setStringID(rf.getStringID());
        faction.setOwnerUuid(owner);
        faction.setBannerData(rf.getBanner());
        data.putFaction(faction);
        ItemStack ledger = FactionLedger.ledgerItem(faction);
        if (!creator.getInventory().add(ledger)) {
            creator.drop(ledger, false);
        }
        creator.sendSystemMessage((Component)Component.literal((String)("You founded " + faction.getName() + ". Place its Ledger inside your claim to command your faction.")).withStyle(ChatFormatting.GOLD));
        RecruitsVillages.LOGGER.info("Mirrored player faction '{}' (team {}, owner {})", new Object[]{faction.getName(), faction.getStringID(), owner});
    }

    @SubscribeEvent
    public static void onFactionDisbanded(FactionEvent.Disbanded event) {
        RecruitsFaction rf = event.getFaction();
        ServerLevel level = event.getLevel();
        if (rf == null || level == null) {
            return;
        }
        LivingVillagesSavedData data = LivingVillagesSavedData.get(level);
        FactionData faction = PlayerFactionEvents.findByStringID(data, rf.getStringID());
        if (faction == null || !faction.isPlayerFaction()) {
            return;
        }
        for (FactionData v : new ArrayList<FactionData>(data.getFactions())) {
            if (v == faction || !faction.getId().equals(v.getCapitalId())) continue;
            v.setCapitalId(null);
            v.setStringID("");
        }
        data.removeFaction(faction.getId());
        RecruitsVillages.LOGGER.info("Player faction '{}' disbanded; freed its villages", (Object)faction.getName());
    }

    @Nullable
    private static FactionData findByStringID(LivingVillagesSavedData data, @Nullable String stringID) {
        if (stringID == null || stringID.isEmpty()) {
            return null;
        }
        for (FactionData f : data.getFactions()) {
            if (!stringID.equals(f.getStringID())) continue;
            return f;
        }
        return null;
    }

    private PlayerFactionEvents() {
    }
}

