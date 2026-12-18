package com.talhanation.recruits.network;

import com.talhanation.recruits.FactionEvents;
import com.talhanation.recruits.config.RecruitsServerConfig;
import com.talhanation.recruits.util.ItemStackNbtUtils;
import com.talhanation.recruits.world.RecruitsFaction;
import com.talhanation.recruits.world.RecruitsPlayerInfo;
import com.talhanation.recruits.world.RecruitsFactionManager;
import de.maxhenkel.corelib.net.Message;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Objects;
import java.util.UUID;

public class MessageSaveTeamSettings implements Message<MessageSaveTeamSettings> {
    public static final CustomPacketPayload.Type<MessageSaveTeamSettings> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruits", "messagesaveteamsettings"));
    private CompoundTag nbt;
    private String stringID;
    private int cost;

    public MessageSaveTeamSettings() {
    }

    public MessageSaveTeamSettings(RecruitsFaction team, int cost) {
        this.nbt = team.toNBT();
        this.stringID = team.getStringID();
        this.cost = cost;
    }

    @Override
    public PacketFlow getExecutingSide()  {
        return PacketFlow.SERVERBOUND;
    }

    @Override
    public void executeServerSide(IPayloadContext context) {
        ServerPlayer player = Objects.requireNonNull((ServerPlayer) context.player());
        if (this.nbt == null || this.stringID == null || this.stringID.isBlank()
                || !RecruitsServerConfig.ShouldFactionEditingBeAllowed.get()
                || player.getTeam() == null || !this.stringID.equals(player.getTeam().getName())
                || FactionEvents.recruitsFactionManager == null) return;

        RecruitsFaction currentFaction = FactionEvents.recruitsFactionManager.getFactionByStringID(this.stringID);
        RecruitsFaction editedTeam = RecruitsFaction.fromNBT(this.nbt);
        if (currentFaction == null || editedTeam == null
                || !player.getUUID().equals(currentFaction.getTeamLeaderUUID())
                || !this.stringID.equals(editedTeam.getStringID())
                || editedTeam.getTeamDisplayName() == null
                || editedTeam.getTeamDisplayName().strip().length() < 3
                || editedTeam.getTeamDisplayName().length() > 32
                || editedTeam.getTeamColor() < 0 || editedTeam.getTeamColor() >= 16
                || editedTeam.getUnitColor() < 0 || editedTeam.getUnitColor() >= 25
                || editedTeam.getMaxNPCsPerPlayer() < 0
                || editedTeam.getMaxNPCsPerPlayer() > RecruitsServerConfig.MaxNPCsInFaction.get()) return;

        UUID nextLeader = editedTeam.getTeamLeaderUUID();
        RecruitsPlayerInfo nextLeaderInfo = currentFaction.getMembers().stream()
                .filter(member -> member != null && nextLeader != null && nextLeader.equals(member.getUUID()))
                .findFirst().orElse(null);
        if (nextLeaderInfo == null && !Objects.equals(nextLeader, currentFaction.getTeamLeaderUUID())) return;
        if (nextLeaderInfo != null) {
            editedTeam.setTeamLeaderName(nextLeaderInfo.getName());
        } else {
            editedTeam.setTeamLeaderName(currentFaction.getTeamLeaderName());
        }

        CompoundTag oldBanner = currentFaction.getBanner();
        CompoundTag newBanner = editedTeam.getBanner();
        if (!Objects.equals(oldBanner, newBanner)) {
            if (newBanner == null || newBanner.isEmpty()) return;
            ItemStack banner = ItemStackNbtUtils.parseOptional(player.level().registryAccess(), newBanner);
            if (banner.isEmpty() || !(banner.getItem() instanceof BannerItem)
                    || RecruitsFactionManager.isBannerBlank(banner)) return;
            boolean bannerAlreadyUsed = FactionEvents.recruitsFactionManager.getFactions().stream()
                    .anyMatch(faction -> faction != null
                            && !this.stringID.equals(faction.getStringID())
                            && newBanner.equals(faction.getBanner()));
            if (bannerAlreadyUsed) return;
        }

        boolean displayNameInUse = FactionEvents.recruitsFactionManager.getFactions().stream()
                .anyMatch(faction -> faction != null
                        && !this.stringID.equals(faction.getStringID())
                        && (editedTeam.getTeamDisplayName().equalsIgnoreCase(faction.getTeamDisplayName())
                        || editedTeam.getTeamDisplayName().equalsIgnoreCase(faction.getStringID())));
        if (displayNameInUse) return;

        // Recalculate the price on the server; ignore the client-supplied amount.
        int changes = 0;
        if (currentFaction.getTeamColor() != editedTeam.getTeamColor()) changes++;
        if (currentFaction.getUnitColor() != editedTeam.getUnitColor()) changes++;
        if (!Objects.equals(currentFaction.getTeamLeaderUUID(), editedTeam.getTeamLeaderUUID())) changes++;
        if (!Objects.equals(currentFaction.getTeamDisplayName(), editedTeam.getTeamDisplayName())) changes++;
        if (currentFaction.getMaxNPCsPerPlayer() != editedTeam.getMaxNPCsPerPlayer()) changes++;
        if (!Objects.equals(oldBanner, newBanner)) changes++;

        int serverCost = changes * RecruitsServerConfig.FactionCreationCost.get();
        FactionEvents.modifyTeam((ServerLevel) player.level(), this.stringID, editedTeam, player, serverCost);
    }

    @Override
    public MessageSaveTeamSettings fromBytes(RegistryFriendlyByteBuf buf) {
        this.nbt = buf.readNbt();
        this.stringID = buf.readUtf(32);
        this.cost = buf.readInt();
        return this;
    }

    @Override
    public void toBytes(RegistryFriendlyByteBuf buf) {
        buf.writeNbt(this.nbt);
        buf.writeUtf(this.stringID);
        buf.writeInt(this.cost);
    }

    @Override
    public CustomPacketPayload.Type<MessageSaveTeamSettings> type() {
        return TYPE;
    }
}
