package com.talhanation.recruits.network;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import com.talhanation.recruits.FactionEvents;
import com.talhanation.recruits.world.RecruitsFaction;
import de.maxhenkel.corelib.net.Message;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import java.util.Objects;
import java.util.UUID;

public class MessageAddEmbargo implements Message<MessageAddEmbargo> {

    public static final CustomPacketPayload.Type<MessageAddEmbargo> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruits", "messageaddembargo"));
    private UUID embargoPlayer;

    public MessageAddEmbargo() {
    }

    public MessageAddEmbargo(UUID embargoPlayer) {
        this.embargoPlayer = embargoPlayer;
    }

    @Override
    public PacketFlow getExecutingSide() {
        return PacketFlow.SERVERBOUND;
    }

    @Override
    public void executeServerSide(IPayloadContext context) {
        ServerPlayer player = Objects.requireNonNull((ServerPlayer) context.player());
        if (this.embargoPlayer == null || this.embargoPlayer.equals(player.getUUID())
                || FactionEvents.recruitsFactionManager == null
                || FactionEvents.recruitsDiplomacyManager == null) return;
        ServerLevel level = (ServerLevel) player.level();
        RecruitsFaction ownFaction = player.getTeam() == null ? null
                : FactionEvents.recruitsFactionManager.getFactionByStringID(player.getTeam().getName());
        if (ownFaction == null || !player.getUUID().equals(ownFaction.getTeamLeaderUUID())) return;
        FactionEvents.recruitsDiplomacyManager.addEmbargo(
                this.embargoPlayer, ownFaction.getStringID(), level
        );
    }

    @Override
    public MessageAddEmbargo fromBytes(RegistryFriendlyByteBuf buf) {
        this.embargoPlayer = buf.readUUID();
        return this;
    }

    @Override
    public void toBytes(RegistryFriendlyByteBuf buf) {
        buf.writeUUID(embargoPlayer);
    }

    @Override
    public CustomPacketPayload.Type<MessageAddEmbargo> type() {
        return TYPE;
    }
}
