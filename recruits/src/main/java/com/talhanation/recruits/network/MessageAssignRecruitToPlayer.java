package com.talhanation.recruits.network;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import com.talhanation.recruits.FactionEvents;
import com.talhanation.recruits.world.RecruitsFaction;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import com.talhanation.recruits.world.RecruitsPlayerInfo;
import de.maxhenkel.corelib.net.Message;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class MessageAssignRecruitToPlayer implements Message<MessageAssignRecruitToPlayer> {

    public static final CustomPacketPayload.Type<MessageAssignRecruitToPlayer> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruits", "messageassignrecruittoplayer"));
    private UUID recruit;
    private UUID newOwner;
    public MessageAssignRecruitToPlayer() {
    }

    public MessageAssignRecruitToPlayer(UUID recruit, UUID newOwner) {
        this.recruit = recruit;
        this.newOwner = newOwner;
    }

    public PacketFlow getExecutingSide() {
        return PacketFlow.SERVERBOUND;
    }

    public void executeServerSide(IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer serverPlayer)
                || this.recruit == null || this.newOwner == null
                || !serverPlayer.getUUID().equals(this.newOwner)
                || FactionEvents.recruitsFactionManager == null) return;
        ServerLevel serverLevel = (ServerLevel) serverPlayer.level();
        List<AbstractRecruitEntity> nearby = serverLevel.getEntitiesOfClass(
                AbstractRecruitEntity.class, serverPlayer.getBoundingBox().inflate(64.0D),
                entity -> entity.getUUID().equals(this.recruit)
        );
        for (AbstractRecruitEntity recruit : nearby) {
            if (!recruit.isAlive() || !recruit.isOwned() || recruit.getTeam() == null
                    || serverPlayer.getUUID().equals(recruit.getOwnerUUID())) continue;
            RecruitsFaction faction = FactionEvents.recruitsFactionManager
                    .getFactionByStringID(recruit.getTeam().getName());
            if (faction == null || !serverPlayer.getUUID().equals(faction.getTeamLeaderUUID())) return;
            recruit.assignToPlayer(serverPlayer.getUUID(), null);
            FactionEvents.notifyPlayer(serverLevel,
                    new RecruitsPlayerInfo(serverPlayer.getUUID(), serverPlayer.getName().getString(), faction),
                    0, serverPlayer.getName().getString());
            return;
        }
    }

    public MessageAssignRecruitToPlayer fromBytes(RegistryFriendlyByteBuf buf) {
        this.recruit = buf.readUUID();
        this.newOwner = buf.readUUID();
        return this;
    }

    public void toBytes(RegistryFriendlyByteBuf buf) {
        buf.writeUUID(this.recruit);
        buf.writeUUID(this.newOwner);
    }

    @Override
    public CustomPacketPayload.Type<MessageAssignRecruitToPlayer> type() {
        return TYPE;
    }
}