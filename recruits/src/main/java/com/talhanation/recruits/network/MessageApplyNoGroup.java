package com.talhanation.recruits.network;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import com.talhanation.recruits.entities.AbstractRecruitEntity;
import com.talhanation.recruits.RecruitEvents;
import com.talhanation.recruits.world.RecruitsGroup;
import de.maxhenkel.corelib.net.Message;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import java.util.*;

public class MessageApplyNoGroup implements Message<MessageApplyNoGroup> {

    public static final CustomPacketPayload.Type<MessageApplyNoGroup> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruits", "messageapplynogroup"));
    private UUID owner;
    private UUID groupID;

    public MessageApplyNoGroup(){
    }

    public MessageApplyNoGroup(UUID owner, UUID groupID) {
        this.owner = owner;
        this.groupID = groupID;
    }

    public PacketFlow getExecutingSide() {
        return PacketFlow.SERVERBOUND;
    }

    public void executeServerSide(IPayloadContext context) {
        ServerPlayer player = Objects.requireNonNull(((ServerPlayer) context.player()));
        if (this.owner == null || this.groupID == null || !player.getUUID().equals(this.owner)
                || RecruitEvents.recruitsGroupsManager == null) return;

        RecruitsGroup group = RecruitEvents.recruitsGroupsManager.getGroup(this.groupID);
        if (group == null || !player.getUUID().equals(group.getPlayerUUID())) return;

        ServerLevel serverLevel = (ServerLevel) player.level();
        for (UUID recruitId : new ArrayList<>(group.members)) {
            Entity entity = serverLevel.getEntity(recruitId);
            if (entity instanceof AbstractRecruitEntity recruit
                    && group.getUUID().equals(recruit.getGroup())) {
                recruit.setGroupUUID(null);
            }
        }

        group.members.clear();
        group.setSize(0);
        group.leaderUUID = null;
        RecruitEvents.recruitsGroupsManager.save(serverLevel);
        RecruitEvents.recruitsGroupsManager.broadCastGroupsToPlayer(player);
    }
    public MessageApplyNoGroup fromBytes(RegistryFriendlyByteBuf buf) {
        this.owner = buf.readUUID();
        this.groupID = buf.readUUID();
        return this;
    }

    public void toBytes(RegistryFriendlyByteBuf buf) {
        buf.writeUUID(this.owner);
        buf.writeUUID(this.groupID);
    }


    @Override
    public CustomPacketPayload.Type<MessageApplyNoGroup> type() {
        return TYPE;
    }
}