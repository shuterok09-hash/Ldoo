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

public class MessageRemoveFromTeam implements Message<MessageRemoveFromTeam> {

    public static final CustomPacketPayload.Type<MessageRemoveFromTeam> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruits", "messageremovefromteam"));
    private String player;

    public MessageRemoveFromTeam() {
    }

    public MessageRemoveFromTeam(String player) {
        this.player = player;
    }

    public PacketFlow getExecutingSide() {
        return PacketFlow.SERVERBOUND;
    }

    public void executeServerSide(IPayloadContext context) {
        ServerPlayer sender = Objects.requireNonNull((ServerPlayer) context.player());
        if (this.player == null || this.player.isBlank() || this.player.length() > 16
                || sender.getName().getString().equals(this.player)
                || sender.getTeam() == null || FactionEvents.recruitsFactionManager == null) return;

        RecruitsFaction faction = FactionEvents.recruitsFactionManager.getFactionByStringID(sender.getTeam().getName());
        if (faction == null || !sender.getUUID().equals(faction.getTeamLeaderUUID())) return;

        ServerLevel level = (ServerLevel) sender.level();
        ServerPlayer target = level.getServer().getPlayerList().getPlayerByName(this.player);
        if (target != null) {
            // Online targets must still belong to the sender's exact faction. Do not
            // fall through to the offline path when an online target fails this check.
            if (target.getUUID().equals(sender.getUUID()) || target.getTeam() == null
                    || !faction.getStringID().equals(target.getTeam().getName())) return;

            FactionEvents.tryToRemoveFromTeam(
                    target.getTeam(),
                    sender,
                    target,
                    (ServerLevel) target.level(),
                    target.getName().getString(),
                    true
            );
            return;
        }

        FactionEvents.removeOfflinePlayerFromTeam(sender, this.player, level);
    }

    public MessageRemoveFromTeam fromBytes(RegistryFriendlyByteBuf buf) {
        this.player = buf.readUtf(16);
        return this;
    }

    public void toBytes(RegistryFriendlyByteBuf buf) {
        buf.writeUtf(player);
    }

    @Override
    public CustomPacketPayload.Type<MessageRemoveFromTeam> type() {
        return TYPE;
    }
}
