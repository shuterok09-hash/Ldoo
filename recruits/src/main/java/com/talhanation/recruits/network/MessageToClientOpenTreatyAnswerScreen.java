package com.talhanation.recruits.network;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import com.talhanation.recruits.entities.MessengerEntity;
import com.talhanation.recruits.world.RecruitsPlayerInfo;
import de.maxhenkel.corelib.net.Message;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.neoforged.fml.loading.FMLEnvironment;
import java.util.UUID;

public class MessageToClientOpenTreatyAnswerScreen implements Message<MessageToClientOpenTreatyAnswerScreen> {

    public static final CustomPacketPayload.Type<MessageToClientOpenTreatyAnswerScreen> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruits", "messagetoclientopentreatyanswerscreen"));
    public int durationHours;
    public CompoundTag nbt;
    public UUID recruitUUID;

    public MessageToClientOpenTreatyAnswerScreen() {
    }

    public MessageToClientOpenTreatyAnswerScreen(MessengerEntity messenger, int durationHours, RecruitsPlayerInfo playerInfo) {
        this.durationHours = durationHours;
        this.nbt = playerInfo.toNBT();
        this.recruitUUID = messenger.getUUID();
    }

    @Override
    public PacketFlow getExecutingSide() {
        return PacketFlow.CLIENTBOUND;
    }

    @Override
    public void executeClientSide(IPayloadContext context) {
        if (!FMLEnvironment.getDist().isClient()) {
            return;
        }
        try {
            Class<?> handler = Class.forName(
                    "com.talhanation.recruits.client.network.ClientboundUiPayloadHandler");
            handler.getMethod("openTreatyAnswer", UUID.class, int.class, CompoundTag.class).invoke(null, recruitUUID, durationHours, nbt);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Failed to handle clientbound UI payload", exception);
        }
    }

    @Override
    public MessageToClientOpenTreatyAnswerScreen fromBytes(RegistryFriendlyByteBuf buf) {
        this.durationHours = buf.readInt();
        this.nbt = buf.readNbt();
        this.recruitUUID = buf.readUUID();
        return this;
    }

    @Override
    public void toBytes(RegistryFriendlyByteBuf buf) {
        buf.writeInt(durationHours);
        buf.writeNbt(nbt);
        buf.writeUUID(recruitUUID);
    }

    @Override
    public CustomPacketPayload.Type<MessageToClientOpenTreatyAnswerScreen> type() {
        return TYPE;
    }
}
