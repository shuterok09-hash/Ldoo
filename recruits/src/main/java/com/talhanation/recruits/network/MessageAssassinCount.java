package com.talhanation.recruits.network;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import com.talhanation.recruits.entities.AssassinLeaderEntity;
import com.talhanation.recruits.FactionEvents;
import com.talhanation.recruits.world.RecruitsFaction;
import de.maxhenkel.corelib.net.Message;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class MessageAssassinCount implements Message<MessageAssassinCount> {

    public static final CustomPacketPayload.Type<MessageAssassinCount> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruits", "messageassassincount"));
    private int count;
    private UUID uuid;

    public MessageAssassinCount(){
    }

    public MessageAssassinCount(int count, UUID uuid) {
        this.count = count;
        this.uuid = uuid;
    }

    public PacketFlow getExecutingSide() {
        return PacketFlow.SERVERBOUND;
    }

    public void executeServerSide(IPayloadContext context){
        ServerPlayer player = Objects.requireNonNull(((ServerPlayer) context.player()));
        if (this.uuid == null || this.count < 0 || player.getTeam() == null
                || FactionEvents.recruitsFactionManager == null) return;
        RecruitsFaction faction = FactionEvents.recruitsFactionManager.getFactionByStringID(player.getTeam().getName());
        if (faction == null || !player.getUUID().equals(faction.getTeamLeaderUUID())) return;
        player.level().getEntitiesOfClass(
                AssassinLeaderEntity.class,
                player.getBoundingBox().inflate(16.0D),
                leader -> leader.getUUID().equals(this.uuid) && leader.isAlive()
                        && leader.getTeam() != null && player.getTeam().getName().equals(leader.getTeam().getName())
        ).forEach(leader -> {
            if (this.count <= leader.getMaxAssassinCount()) {
                leader.setCount(this.count);
            }
        });
    }
    public MessageAssassinCount fromBytes(RegistryFriendlyByteBuf buf) {
        this.count = buf.readInt();
        this.uuid = buf.readUUID();
        return this;
    }

    public void toBytes(RegistryFriendlyByteBuf buf) {
        buf.writeInt(count);
        buf.writeUUID(uuid);
    }


    @Override
    public CustomPacketPayload.Type<MessageAssassinCount> type() {
        return TYPE;
    }
}