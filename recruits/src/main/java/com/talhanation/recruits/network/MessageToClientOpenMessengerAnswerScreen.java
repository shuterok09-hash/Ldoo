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

public class MessageToClientOpenMessengerAnswerScreen implements Message<MessageToClientOpenMessengerAnswerScreen> {

    public static final CustomPacketPayload.Type<MessageToClientOpenMessengerAnswerScreen> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruits", "messagetoclientopenmessengeranswerscreen"));
    public String message;
    public CompoundTag nbt;
    public UUID recruitUUID;

    public MessageToClientOpenMessengerAnswerScreen() {
    }

    public MessageToClientOpenMessengerAnswerScreen(MessengerEntity messenger, String message, RecruitsPlayerInfo playerInfo) {
        this.message = message;
        this.nbt = playerInfo.toNBT();
        this.recruitUUID = messenger.getUUID();
    }

    @Override
    public PacketFlow getExecutingSide() {
        return PacketFlow.CLIENTBOUND;
    }

    @Override
    public void executeClientSide(IPayloadContext context) {
        // Keep client GUI classes out of this common payload class. CoreLib inspects
        // payload constructors on a dedicated server, and loading a GUI here pulls
        // client-only Minecraft classes into the server class loader.
        if (!FMLEnvironment.getDist().isClient()) {
            return;
        }

        try {
            Class<?> handler = Class.forName(
                    "com.talhanation.recruits.client.network.MessengerAnswerScreenHandler");
            handler.getMethod("open", UUID.class, String.class, CompoundTag.class)
                    .invoke(null, recruitUUID, message, nbt);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Failed to open the messenger answer screen", exception);
        }
    }

    @Override
    public MessageToClientOpenMessengerAnswerScreen fromBytes(RegistryFriendlyByteBuf buf) {
        this.message = buf.readUtf();
        this.nbt = buf.readNbt();
        this.recruitUUID = buf.readUUID();
        return this;
    }

    @Override
    public void toBytes(RegistryFriendlyByteBuf buf) {
        buf.writeUtf(message);
        buf.writeNbt(nbt);
        buf.writeUUID(recruitUUID);
    }

    @Override
    public CustomPacketPayload.Type<MessageToClientOpenMessengerAnswerScreen> type() {
        return TYPE;
    }
}