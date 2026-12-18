package com.talhanation.recruits.network;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

import com.talhanation.recruits.ClaimEvents;
import com.talhanation.recruits.world.RecruitsClaim;
import de.maxhenkel.corelib.net.Message;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import java.util.UUID;


public class MessageDeleteClaim implements Message<MessageDeleteClaim> {

    public static final CustomPacketPayload.Type<MessageDeleteClaim> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruits", "messagedeleteclaim"));
    private UUID claimId;

    public MessageDeleteClaim(){

    }

    public MessageDeleteClaim(RecruitsClaim claim) {
        this.claimId = claim == null ? null : claim.getUUID();
    }

    public PacketFlow getExecutingSide() {
        return PacketFlow.SERVERBOUND;
    }

    public void executeServerSide(IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer sender) || this.claimId == null) return;
        if (sender.level().dimension() != Level.OVERWORLD) return;

        // Keep this legacy payload consistent with MessageUpdateClaim.validateDeleteClaim:
        // only a creative player with moderator permission may delete a whole claim.
        if (!sender.isCreative() || !sender.permissions().hasPermission(Permissions.COMMANDS_MODERATOR)) return;

        ClaimEvents.recruitsClaimManager.removeClaim((ServerLevel) sender.level(), this.claimId);
    }
    public MessageDeleteClaim fromBytes(RegistryFriendlyByteBuf buf) {
        this.claimId = buf.readBoolean() ? buf.readUUID() : null;
        return this;
    }

    public void toBytes(RegistryFriendlyByteBuf buf) {
        buf.writeBoolean(this.claimId != null);
        if (this.claimId != null) {
            buf.writeUUID(this.claimId);
        }
    }

    @Override
    public CustomPacketPayload.Type<MessageDeleteClaim> type() {
        return TYPE;
    }
}
