package com.talhanation.recruits.network;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraft.server.level.ServerPlayer;

import com.talhanation.recruits.entities.ScoutEntity;
import de.maxhenkel.corelib.net.Message;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.neoforged.api.distmarker.Dist;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class MessageScoutTask implements Message<MessageScoutTask> {

    public static final CustomPacketPayload.Type<MessageScoutTask> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruits", "messagescouttask"));
    private UUID recruit;
    private int state;

    public MessageScoutTask() {
    }
    public MessageScoutTask(UUID recruit, int state) {
        this.recruit = recruit;
        this.state = state;
    }

    public PacketFlow getExecutingSide() {
        return PacketFlow.SERVERBOUND;
    }

    public void executeServerSide(IPayloadContext context){
        ServerPlayer player = Objects.requireNonNull(((ServerPlayer) context.player()));
        if (this.recruit == null || this.state < 0 || this.state >= ScoutEntity.State.values().length) return;
        List<ScoutEntity> nearby = player.level().getEntitiesOfClass(
                ScoutEntity.class, player.getBoundingBox().inflate(16D),
                scout -> scout.getUUID().equals(this.recruit) && scout.isAlive() && scout.isOwnedBy(player)
        );
        for (ScoutEntity scoutEntity : nearby) {
            scoutEntity.startTask(ScoutEntity.State.fromIndex(this.state));
        }
    }
    public MessageScoutTask fromBytes(RegistryFriendlyByteBuf buf) {
        this.recruit = buf.readUUID();
        this.state = buf.readInt();
        return this;
    }

    public void toBytes(RegistryFriendlyByteBuf buf) {
        buf.writeUUID(recruit);
        buf.writeInt(state);
    }

    @Override
    public CustomPacketPayload.Type<MessageScoutTask> type() {
        return TYPE;
    }
}
