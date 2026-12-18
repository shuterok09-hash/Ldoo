package com.talhanation.recruits.network;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import com.talhanation.recruits.FactionEvents;
import com.talhanation.recruits.RecruitEvents;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import com.talhanation.recruits.world.RecruitsFaction;
import com.talhanation.recruits.world.RecruitsGroup;
import com.talhanation.recruits.world.RecruitsPlayerInfo;
import de.maxhenkel.corelib.net.Message;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public class MessageAssignGroupToPlayer implements Message<MessageAssignGroupToPlayer> {

    public static final CustomPacketPayload.Type<MessageAssignGroupToPlayer> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruits", "messageassigngrouptoplayer"));
    private UUID owner;
    private CompoundTag tag;
    private UUID groupUUID;
    private boolean keepTeam;

    public MessageAssignGroupToPlayer() {
    }

    public MessageAssignGroupToPlayer(UUID owner, RecruitsPlayerInfo newOwner, UUID groupUUID) {
        this.owner = owner;
        this.tag = newOwner.toNBT();
        this.groupUUID = groupUUID;
    }

    public PacketFlow getExecutingSide() {
        return PacketFlow.SERVERBOUND;
    }

    public void executeServerSide(IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)
                || this.owner == null || !player.getUUID().equals(this.owner)
                || this.groupUUID == null || this.tag == null
                || RecruitEvents.recruitsGroupsManager == null) return;
        RecruitsGroup group = RecruitEvents.recruitsGroupsManager.getGroup(this.groupUUID);
        if (group == null || !player.getUUID().equals(group.getPlayerUUID())) return;
        RecruitsPlayerInfo requestedOwner = RecruitsPlayerInfo.getFromNBT(this.tag);
        if (requestedOwner == null || requestedOwner.getUUID() == null
                || player.getUUID().equals(requestedOwner.getUUID())) return;
        ServerLevel serverLevel = (ServerLevel) player.level();
        ServerPlayer target = serverLevel.getServer().getPlayerList().getPlayer(requestedOwner.getUUID());
        if (target == null) return;
        RecruitsFaction targetFaction = null;
        if (target.getTeam() != null && FactionEvents.recruitsFactionManager != null) {
            targetFaction = FactionEvents.recruitsFactionManager.getFactionByStringID(target.getTeam().getName());
        }
        RecruitsPlayerInfo newOwner = new RecruitsPlayerInfo(target.getUUID(), target.getName().getString(), targetFaction);
        group.setPlayer(newOwner);
        List<AbstractRecruitEntity> nearby = serverLevel.getEntitiesOfClass(
                AbstractRecruitEntity.class, player.getBoundingBox().inflate(100.0D));
        for (AbstractRecruitEntity recruit : nearby) {
            if (group.getUUID().equals(recruit.getGroup())) {
                recruit.setOwnerUUID(Optional.of(newOwner.getUUID()));
                recruit.needsGroupUpdate = true;
            }
        }
        RecruitEvents.recruitsGroupsManager.save(serverLevel);
        RecruitEvents.recruitsGroupsManager.broadCastGroupsToPlayer(player);
        RecruitEvents.recruitsGroupsManager.broadCastGroupsToPlayer(serverLevel, newOwner.getUUID());
        FactionEvents.notifyPlayer(serverLevel, newOwner, 2, group.getName());
    }

    public MessageAssignGroupToPlayer fromBytes(RegistryFriendlyByteBuf buf) {
        this.owner = buf.readUUID();
        this.tag = buf.readNbt();
        this.groupUUID = buf.readUUID();
        return this;
    }

    public void toBytes(RegistryFriendlyByteBuf buf) {
        buf.writeUUID(owner);
        buf.writeNbt(tag);
        buf.writeUUID(groupUUID);
    }

    @Override
    public CustomPacketPayload.Type<MessageAssignGroupToPlayer> type() {
        return TYPE;
    }
}