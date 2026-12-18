package com.talhanation.recruits.network;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import de.maxhenkel.corelib.net.Message;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.neoforged.fml.loading.FMLEnvironment;
import java.util.UUID;
public class MessageToClientOpenTakeOverScreen implements Message<MessageToClientOpenTakeOverScreen> {

    public static final CustomPacketPayload.Type<MessageToClientOpenTakeOverScreen> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruits", "messagetoclientopentakeoverscreen"));
    private UUID recruit;

    public MessageToClientOpenTakeOverScreen() {

    }

    public MessageToClientOpenTakeOverScreen(UUID recruit) {
        this.recruit = recruit;
    }

    @Override
    public PacketFlow getExecutingSide() {
        return PacketFlow.CLIENTBOUND;
    }

    @Override
    public void executeClientSide(IPayloadContext context) {
        // Keep client GUI and entity lookup classes out of this common payload.
        if (!FMLEnvironment.getDist().isClient()) {
            return;
        }

        try {
            Class<?> handler = Class.forName(
                    "com.talhanation.recruits.client.network.TakeOverScreenHandler");
            handler.getMethod("open", UUID.class).invoke(null, recruit);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Failed to open the takeover screen", exception);
        }
    }

    @Override
    public MessageToClientOpenTakeOverScreen fromBytes(RegistryFriendlyByteBuf buf) {
        this.recruit = buf.readUUID();
        return this;
    }

    @Override
    public void toBytes(RegistryFriendlyByteBuf buf) {
        buf.writeUUID(recruit);
    }

    @Override
    public CustomPacketPayload.Type<MessageToClientOpenTakeOverScreen> type() {
        return TYPE;
    }
}