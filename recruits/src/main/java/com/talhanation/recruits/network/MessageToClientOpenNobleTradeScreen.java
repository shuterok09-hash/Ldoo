package com.talhanation.recruits.network;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import com.talhanation.recruits.entities.VillagerNobleEntity;
import de.maxhenkel.corelib.net.Message;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.neoforged.fml.loading.FMLEnvironment;
import java.util.UUID;

public class MessageToClientOpenNobleTradeScreen implements Message<MessageToClientOpenNobleTradeScreen> {

    public static final CustomPacketPayload.Type<MessageToClientOpenNobleTradeScreen> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruits", "messagetoclientopennobletradescreen"));
    private UUID recruit_uuid;

    public MessageToClientOpenNobleTradeScreen() {

    }

    public MessageToClientOpenNobleTradeScreen(UUID recruit_uuid) {
        this.recruit_uuid = recruit_uuid;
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
            handler.getMethod("openNobleTrade", UUID.class).invoke(null, recruit_uuid);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Failed to handle clientbound UI payload", exception);
        }
    }

    @Override
    public MessageToClientOpenNobleTradeScreen fromBytes(RegistryFriendlyByteBuf buf) {
        this.recruit_uuid = buf.readUUID();
        return this;
    }

    @Override
    public void toBytes(RegistryFriendlyByteBuf buf) {
        buf.writeUUID(recruit_uuid);
    }

    @Override
    public CustomPacketPayload.Type<MessageToClientOpenNobleTradeScreen> type() {
        return TYPE;
    }
}