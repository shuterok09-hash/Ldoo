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

public class MessageAddPlayerToTeam implements Message<MessageAddPlayerToTeam> {

    public static final CustomPacketPayload.Type<MessageAddPlayerToTeam> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruits", "messageaddplayertoteam"));
    private String teamName;
    private String namePlayerToAdd;

    public MessageAddPlayerToTeam(){
    }

    public MessageAddPlayerToTeam(String teamName, String namePlayerToAdd) {
        this.teamName = teamName;
        this.namePlayerToAdd = namePlayerToAdd;
    }

    public PacketFlow getExecutingSide() {
        return PacketFlow.SERVERBOUND;
    }

    public void executeServerSide(IPayloadContext context) {
        ServerPlayer player = Objects.requireNonNull(((ServerPlayer) context.player()));
        if (this.teamName == null || this.teamName.isBlank() || this.teamName.length() > 32
                || this.namePlayerToAdd == null || this.namePlayerToAdd.isBlank()
                || this.namePlayerToAdd.length() > 16 || FactionEvents.recruitsFactionManager == null) return;
        RecruitsFaction faction = FactionEvents.recruitsFactionManager.getFactionByStringID(this.teamName);
        if (faction == null || player.getTeam() == null
                || !this.teamName.equals(player.getTeam().getName())
                || !player.getUUID().equals(faction.getTeamLeaderUUID())) return;

        ServerLevel world = (ServerLevel) player.level();
        ServerPlayer playerToAdd = world.getServer().getPlayerList().getPlayerByName(this.namePlayerToAdd);
        if (playerToAdd == null || playerToAdd.getTeam() != null
                || !faction.getJoinRequests().contains(playerToAdd.getName().getString())) return;

        FactionEvents.addPlayerToTeam(player, world, this.teamName, playerToAdd.getName().getString());
    }

    public MessageAddPlayerToTeam fromBytes(RegistryFriendlyByteBuf buf) {
        this.teamName = buf.readUtf(32);
        this.namePlayerToAdd = buf.readUtf(16);
        return this;
    }

    public void toBytes(RegistryFriendlyByteBuf buf) {
        buf.writeUtf(this.teamName);
        buf.writeUtf(this.namePlayerToAdd);
    }

    @Override
    public CustomPacketPayload.Type<MessageAddPlayerToTeam> type() {
        return TYPE;
    }
}
