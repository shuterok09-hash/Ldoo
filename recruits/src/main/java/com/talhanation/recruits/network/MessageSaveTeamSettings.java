package com.talhanation.recruits.network;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraft.server.level.ServerPlayer;

import com.talhanation.recruits.FactionEvents;
import com.talhanation.recruits.world.RecruitsFaction;
import net.minecraft.world.scores.Team;
import java.util.Objects;
import com.talhanation.recruits.world.RecruitsFaction;
import de.maxhenkel.corelib.net.Message;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.neoforged.api.distmarker.Dist;
public class MessageSaveTeamSettings implements Message<MessageSaveTeamSettings> {
    public static final CustomPacketPayload.Type<MessageSaveTeamSettings> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruits", "messagesaveteamsettings"));
    private CompoundTag nbt;
    private String stringID;
    private int cost;

    public MessageSaveTeamSettings() {
    }

    public MessageSaveTeamSettings(RecruitsFaction team, int cost) {
        this.nbt = team.toNBT();
        this.stringID = team.getStringID();
        this.cost = cost;
    }

    @Override
    public PacketFlow getExecutingSide()  {
        return PacketFlow.SERVERBOUND;
    }

    @Override
    public void executeServerSide(IPayloadContext context) {
        ServerPlayer player = Objects.requireNonNull(((ServerPlayer) context.player()));
        if (this.nbt == null || this.stringID == null || this.stringID.isBlank() || this.cost < 0
                || player.getTeam() == null || !this.stringID.equals(player.getTeam().getName())
                || FactionEvents.recruitsFactionManager == null) return;

        RecruitsFaction currentFaction = FactionEvents.recruitsFactionManager.getFactionByStringID(this.stringID);
        RecruitsFaction editedTeam = RecruitsFaction.fromNBT(this.nbt);
        if (currentFaction == null || editedTeam == null
                || !player.getUUID().equals(currentFaction.getTeamLeaderUUID())
                || !this.stringID.equals(editedTeam.getStringID())) return;

        FactionEvents.modifyTeam((ServerLevel) player.level(), this.stringID, editedTeam, player, this.cost);
    }

    @Override
    public MessageSaveTeamSettings fromBytes(RegistryFriendlyByteBuf buf) {
        this.nbt = buf.readNbt();
        this.stringID = buf.readUtf();
        this.cost = buf.readInt();
        return this;
    }

    @Override
    public void toBytes(RegistryFriendlyByteBuf buf) {
        buf.writeNbt(this.nbt);
        buf.writeUtf(this.stringID);
        buf.writeInt(this.cost);
    }

    @Override
    public CustomPacketPayload.Type<MessageSaveTeamSettings> type() {
        return TYPE;
    }
}
