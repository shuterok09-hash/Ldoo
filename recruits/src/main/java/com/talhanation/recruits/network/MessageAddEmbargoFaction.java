package com.talhanation.recruits.network;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import com.talhanation.recruits.FactionEvents;
import com.talhanation.recruits.world.RecruitsFaction;
import com.talhanation.recruits.world.RecruitsPlayerInfo;
import de.maxhenkel.corelib.net.Message;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import java.util.Objects;

public class MessageAddEmbargoFaction implements Message<MessageAddEmbargoFaction> {

    public static final CustomPacketPayload.Type<MessageAddEmbargoFaction> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruits", "messageaddembargofaction"));
    private String faction;

    public MessageAddEmbargoFaction() {
    }

    public MessageAddEmbargoFaction(String faction) {
        this.faction = faction;
    }

    @Override
    public PacketFlow getExecutingSide() {
        return PacketFlow.SERVERBOUND;
    }

    @Override
    public void executeServerSide(IPayloadContext context) {
        ServerPlayer player = Objects.requireNonNull((ServerPlayer) context.player());
        if (this.faction == null || this.faction.isBlank()
                || FactionEvents.recruitsFactionManager == null
                || FactionEvents.recruitsDiplomacyManager == null) return;
        ServerLevel level = (ServerLevel) player.level();
        RecruitsFaction ownFaction = player.getTeam() == null ? null
                : FactionEvents.recruitsFactionManager.getFactionByStringID(player.getTeam().getName());
        RecruitsFaction embargoFaction = FactionEvents.recruitsFactionManager.getFactionByStringID(this.faction);
        if (ownFaction == null || embargoFaction == null
                || ownFaction.getStringID().equals(embargoFaction.getStringID())
                || !player.getUUID().equals(ownFaction.getTeamLeaderUUID())) return;
        for (RecruitsPlayerInfo info : embargoFaction.getMembers()) {
            if (info != null && info.getUUID() != null && !info.getUUID().equals(player.getUUID())) {
                FactionEvents.recruitsDiplomacyManager.addEmbargo(info.getUUID(), ownFaction.getStringID(), level);
            }
        }


    }

    @Override
    public MessageAddEmbargoFaction fromBytes(RegistryFriendlyByteBuf buf) {
        this.faction = buf.readUtf(32);
        return this;
    }

    @Override
    public void toBytes(RegistryFriendlyByteBuf buf) {
        buf.writeUtf(faction);
    }

    @Override
    public CustomPacketPayload.Type<MessageAddEmbargoFaction> type() {
        return TYPE;
    }
}
