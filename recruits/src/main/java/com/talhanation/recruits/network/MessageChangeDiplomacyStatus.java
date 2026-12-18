package com.talhanation.recruits.network;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraft.server.level.ServerPlayer;

import com.talhanation.recruits.FactionEvents;
import com.talhanation.recruits.world.RecruitsFaction;
import com.talhanation.recruits.world.RecruitsDiplomacyManager;
import com.talhanation.recruits.world.RecruitsFaction;
import de.maxhenkel.corelib.net.Message;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.api.distmarker.Dist;
public class MessageChangeDiplomacyStatus implements Message<MessageChangeDiplomacyStatus> {
    public static final CustomPacketPayload.Type<MessageChangeDiplomacyStatus> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruits", "messagechangediplomacystatus"));
    private String ownTeam;
    private String otherTeam;
    private byte status;

    public MessageChangeDiplomacyStatus(){
    }

    public MessageChangeDiplomacyStatus(RecruitsFaction ownTeam, RecruitsFaction otherTeam, RecruitsDiplomacyManager.DiplomacyStatus status) {
        this.status = status.getByteValue();
        this.ownTeam = ownTeam.getStringID();
        this.otherTeam = otherTeam.getStringID();
    }

    public PacketFlow getExecutingSide() {
        return PacketFlow.SERVERBOUND;
    }

    public void executeServerSide(IPayloadContext context){
        ServerPlayer player = Objects.requireNonNull(((ServerPlayer) context.player()));
        if (this.ownTeam == null || this.otherTeam == null || this.ownTeam.equals(this.otherTeam)
                || this.status < 0 || this.status > 2
                || FactionEvents.recruitsFactionManager == null
                || FactionEvents.recruitsDiplomacyManager == null || player.getTeam() == null
                || !this.ownTeam.equals(player.getTeam().getName())) return;
        RecruitsFaction faction = FactionEvents.recruitsFactionManager.getFactionByStringID(this.ownTeam);
        if (faction == null || !player.getUUID().equals(faction.getTeamLeaderUUID())
                || FactionEvents.recruitsFactionManager.getFactionByStringID(this.otherTeam) == null) return;

        RecruitsDiplomacyManager.DiplomacyStatus status =
                RecruitsDiplomacyManager.DiplomacyStatus.fromByte(this.status);
        FactionEvents.recruitsDiplomacyManager.setRelation(
                this.ownTeam, this.otherTeam, status, (ServerLevel) player.level()
        );
    }
    public MessageChangeDiplomacyStatus fromBytes(RegistryFriendlyByteBuf buf) {
        this.ownTeam = buf.readUtf();
        this.otherTeam = buf.readUtf();
        this.status = buf.readByte();
        return this;
    }

    public void toBytes(RegistryFriendlyByteBuf buf) {
        buf.writeUtf(ownTeam);
        buf.writeUtf(otherTeam);
        buf.writeByte(status);
    }

    @Override
    public CustomPacketPayload.Type<MessageChangeDiplomacyStatus> type() {
        return TYPE;
    }
}
