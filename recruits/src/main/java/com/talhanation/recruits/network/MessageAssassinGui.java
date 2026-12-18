package com.talhanation.recruits.network;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import com.talhanation.recruits.entities.AssassinLeaderEntity;
import com.talhanation.recruits.FactionEvents;
import com.talhanation.recruits.world.RecruitsFaction;
import de.maxhenkel.corelib.net.Message;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.neoforged.api.distmarker.Dist;
import java.util.Objects;
import java.util.UUID;

public class MessageAssassinGui implements Message<MessageAssassinGui> {

    public static final CustomPacketPayload.Type<MessageAssassinGui> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruits", "messageassassingui"));
    private UUID uuid;
    private UUID recruit;


    public MessageAssassinGui() {
        this.uuid = new UUID(0, 0);
    }

    public MessageAssassinGui(Player player, UUID recruit) {
        this.uuid = player.getUUID();
        this.recruit = recruit;
    }

    @Override
    public PacketFlow getExecutingSide() {
        return PacketFlow.SERVERBOUND;
    }

    @Override
    public void executeServerSide(IPayloadContext context) {
        ServerPlayer player = Objects.requireNonNull(((ServerPlayer) context.player()));
        if (!player.getUUID().equals(uuid) || this.recruit == null || player.getTeam() == null
                || FactionEvents.recruitsFactionManager == null) {
            return;
        }
        RecruitsFaction faction = FactionEvents.recruitsFactionManager.getFactionByStringID(player.getTeam().getName());
        if (faction == null || !player.getUUID().equals(faction.getTeamLeaderUUID())) return;

        player.level().getEntitiesOfClass(
                AssassinLeaderEntity.class,
                player.getBoundingBox().inflate(16.0D),
                v -> v.getUUID().equals(this.recruit) && v.isAlive()
                        && v.getTeam() != null && player.getTeam().getName().equals(v.getTeam().getName())
        ).forEach(recruit -> recruit.openGUI(player));
    }

    @Override
    public MessageAssassinGui fromBytes(RegistryFriendlyByteBuf buf) {
        this.uuid = buf.readUUID();
        this.recruit = buf.readUUID();
        return this;
    }

    @Override
    public void toBytes(RegistryFriendlyByteBuf buf) {
        buf.writeUUID(uuid);
        buf.writeUUID(recruit);
    }

    @Override
    public CustomPacketPayload.Type<MessageAssassinGui> type() {
        return TYPE;
    }
}