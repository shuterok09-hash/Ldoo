package com.talhanation.recruits.network;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import de.maxhenkel.corelib.net.Message;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.neoforged.fml.loading.FMLEnvironment;
import java.util.UUID;

public class MessageToClientWorldMapIdentity implements Message<MessageToClientWorldMapIdentity> {
    public static final CustomPacketPayload.Type<MessageToClientWorldMapIdentity> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruits", "messagetoclientworldmapidentity"));
    private UUID worldId;

    public MessageToClientWorldMapIdentity() {
    }

    public MessageToClientWorldMapIdentity(UUID worldId) {
        this.worldId = worldId;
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
            handler.getMethod("setWorldIdentity", undefined).invoke(null, undefined);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Failed to handle clientbound UI payload", exception);
        }
    }

    @Override
    public MessageToClientWorldMapIdentity fromBytes(RegistryFriendlyByteBuf buf) {
        this.worldId = buf.readUUID();
        return this;
    }

    @Override
    public void toBytes(RegistryFriendlyByteBuf buf) {
        buf.writeUUID(this.worldId);
    }

    @Override
    public CustomPacketPayload.Type<MessageToClientWorldMapIdentity> type() {
        return TYPE;
    }
}