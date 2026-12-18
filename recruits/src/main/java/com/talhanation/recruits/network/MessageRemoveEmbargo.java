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

public class MessageRemoveEmbargo implements Message<MessageRemoveEmbargo> {

    public static final CustomPacketPayload.Type<MessageRemoveEmbargo> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruits", "messageremoveembargo"));
    private UUID embargoedPlayerUUID;

    public MessageRemoveEmbargo() {
    }

    public MessageRemoveEmbargo(UUID embargoedPlayerUUID) {
        this.embargoedPlayerUUID = embargoedPlayerUUID;
    }

    @Override
    public PacketFlow getExecutingSide() {
        return PacketFlow.SERVERBOUND;
    }

    @Override
    public void executeServerSide(IPayloadContext context) {
        ServerPlayer player = Objects.requireNonNull((ServerPlayer) context.player());
        if (this.embargoedPlayerUUID == null || FactionEvents.recruitsFactionManager == null
                || FactionEvents.recruitsDiplomacyManager == null) return;
        ServerLevel level = (ServerLevel) player.level();
        RecruitsFaction ownFaction = player.getTeam() == null ? null
                : FactionEvents.recruitsFactionManager.getFactionByStringID(player.getTeam().getName());
        if (ownFaction == null || !player.getUUID().equals(ownFaction.getTeamLeaderUUID())) return;
        FactionEvents.recruitsDiplomacyManager.removeEmbargo(
                this.embargoedPlayerUUID, ownFaction.getStringID(), level
        );
    }

    @Override
    public MessageRemoveEmbargo fromBytes(RegistryFriendlyByteBuf buf) {
        this.embargoedPlayerUUID = buf.readUUID();
        return this;
    }

    @Override
    public void toBytes(RegistryFriendlyByteBuf buf) {
        buf.writeUUID(embargoedPlayerUUID);
    }

    @Override
    public CustomPacketPayload.Type<MessageRemoveEmbargo> type() {
        return TYPE;
    }
}
