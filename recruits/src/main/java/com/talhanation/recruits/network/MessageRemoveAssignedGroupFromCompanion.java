package com.talhanation.recruits.network;

import com.talhanation.recruits.network.RecruitsPacketUtils;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import com.talhanation.recruits.Main;
import com.talhanation.recruits.RecruitEvents;
import com.talhanation.recruits.entities.AbstractLeaderEntity;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import com.talhanation.recruits.entities.ICompanion;
import com.talhanation.recruits.util.RecruitCommanderUtil;
import com.talhanation.recruits.world.RecruitsGroup;
import de.maxhenkel.corelib.net.Message;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;

public class MessageRemoveAssignedGroupFromCompanion implements Message<MessageRemoveAssignedGroupFromCompanion> {

    public static final CustomPacketPayload.Type<MessageRemoveAssignedGroupFromCompanion> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruits", "messageremoveassignedgroupfromcompanion"));
    private UUID owner;
    private UUID companion;

    public MessageRemoveAssignedGroupFromCompanion() {
    }

    public MessageRemoveAssignedGroupFromCompanion(UUID owner, UUID companion) {
        this.owner = owner;
        this.companion = companion;
    }

    public PacketFlow getExecutingSide() {
        return PacketFlow.SERVERBOUND;
    }

    public void executeServerSide(IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer serverPlayer)
                || this.owner == null || this.companion == null
                || !serverPlayer.getUUID().equals(this.owner)
                || RecruitEvents.recruitsGroupsManager == null) return;
        ((ServerLevel) serverPlayer.level()).getEntitiesOfClass(
                AbstractLeaderEntity.class, serverPlayer.getBoundingBox().inflate(100.0D),
                leader -> leader.isAlive() && leader.getUUID().equals(this.companion)
                        && serverPlayer.getUUID().equals(leader.getOwnerUUID())
        ).forEach(companionEntity -> {
            RecruitsGroup group = RecruitEvents.recruitsGroupsManager.getGroup(companionEntity.getGroup());
            if (group == null || !serverPlayer.getUUID().equals(group.getPlayerUUID())) return;
            group.leaderUUID = null;
            companionEntity.setGroupUUID(group.getUUID());
            RecruitEvents.recruitsGroupsManager.save((ServerLevel) serverPlayer.level());
            if (companionEntity.getArmySize() > 0 && companionEntity.army != null) {
                RecruitCommanderUtil.setRecruitsListen(companionEntity.army.getAllRecruitUnits(), true);
                RecruitCommanderUtil.setRecruitsFollow(companionEntity.army.getAllRecruitUnits(), null);
                RecruitCommanderUtil.setRecruitsHoldPos(companionEntity.army.getAllRecruitUnits());
                RecruitCommanderUtil.setRecruitsMoveSpeed(companionEntity.army.getAllRecruitUnits(), 1F);
            }
            companionEntity.army = null;
            RecruitEvents.recruitsGroupsManager.broadCastGroupsToPlayer(serverPlayer);
            RecruitsPacketUtils.sendTo(serverPlayer, new MessageToClientUpdateLeaderScreen(
                    companionEntity.WAYPOINTS, companionEntity.WAYPOINT_ITEMS, companionEntity.getArmySize()));
        });
    }

    public MessageRemoveAssignedGroupFromCompanion fromBytes(RegistryFriendlyByteBuf buf) {
        this.owner = buf.readUUID();
        this.companion = buf.readUUID();
        return this;
    }

    public void toBytes(RegistryFriendlyByteBuf buf) {
        buf.writeUUID(this.owner);
        buf.writeUUID(this.companion);
    }

    @Override
    public CustomPacketPayload.Type<MessageRemoveAssignedGroupFromCompanion> type() {
        return TYPE;
    }
}