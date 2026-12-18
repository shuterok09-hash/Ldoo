package com.talhanation.recruits.network;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import com.talhanation.recruits.entities.AbstractLeaderEntity;
import de.maxhenkel.corelib.net.Message;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Client → Server: assigns a route to the leader AND delivers the full waypoint
 * data (positions + per-waypoint wait seconds). Routes are stored client-side,
 * so the positions must be included in the packet — the server cannot read the
 * client's filesystem.
 */
public class MessagePatrolLeaderSetRoute implements Message<MessagePatrolLeaderSetRoute> {
    private static final int MAX_WAYPOINTS = 512;

    public static final CustomPacketPayload.Type<MessagePatrolLeaderSetRoute> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruits", "messagepatrolleadersetroute"));
    private UUID recruit;
    @Nullable private UUID routeId;       // null = clear route
    private List<BlockPos> waypoints;     // ordered waypoint positions
    private List<Integer>  waitSeconds;   // parallel: wait time per waypoint (0 = none)

    public MessagePatrolLeaderSetRoute() {}

    /** Assign a route with its waypoint data. */
    public MessagePatrolLeaderSetRoute(UUID recruit,
                                       @Nullable UUID routeId,
                                       List<BlockPos> waypoints,
                                       List<Integer> waitSeconds) {
        this.recruit     = recruit;
        this.routeId     = routeId;
        this.waypoints   = waypoints;
        this.waitSeconds = waitSeconds;
    }

    /** Clear the route. */
    public MessagePatrolLeaderSetRoute(UUID recruit) {
        this(recruit, null, List.of(), List.of());
    }

    @Override
    public PacketFlow getExecutingSide() {
        return PacketFlow.SERVERBOUND;
    }

    @Override
    public void executeServerSide(IPayloadContext context) {
        ServerPlayer player = Objects.requireNonNull(((ServerPlayer) context.player()));
        if (this.recruit == null || this.waypoints == null || this.waitSeconds == null) return;
        player.level().getEntitiesOfClass(
                AbstractLeaderEntity.class,
                player.getBoundingBox().inflate(64.0D),
                leader -> leader.getUUID().equals(this.recruit) && leader.isAlive() && leader.isOwnedBy(player)
        ).forEach(leader -> {
            if (routeId != null) {
                leader.setRouteID(routeId);
            } else {
                leader.clearRouteID();
            }
            leader.loadRouteWaypointsFromData(waypoints, waitSeconds);
        });
    }

    @Override
    public MessagePatrolLeaderSetRoute fromBytes(RegistryFriendlyByteBuf buf) {
        this.recruit     = buf.readUUID();
        boolean hasRoute = buf.readBoolean();
        this.routeId     = hasRoute ? buf.readUUID() : null;
        int waypointCount = buf.readVarInt();
        if (waypointCount < 0 || waypointCount > MAX_WAYPOINTS) {
            throw new IllegalArgumentException("Invalid patrol waypoint count: " + waypointCount);
        }
        List<BlockPos> decodedWaypoints = new ArrayList<>(waypointCount);
        for (int i = 0; i < waypointCount; i++) {
            decodedWaypoints.add(buf.readBlockPos());
        }
        this.waypoints = decodedWaypoints;

        int waitCount = buf.readVarInt();
        if (waitCount < 0 || waitCount > MAX_WAYPOINTS) {
            throw new IllegalArgumentException("Invalid patrol waypoint wait count: " + waitCount);
        }
        List<Integer> decodedWaits = new ArrayList<>(waitCount);
        for (int i = 0; i < waitCount; i++) {
            int waitSeconds = buf.readVarInt();
            if (waitSeconds < 0 || waitSeconds > 86400) {
                throw new IllegalArgumentException("Invalid patrol waypoint wait time: " + waitSeconds);
            }
            decodedWaits.add(waitSeconds);
        }
        this.waitSeconds = decodedWaits;
        return this;
    }

    @Override
    public void toBytes(RegistryFriendlyByteBuf buf) {
        buf.writeUUID(this.recruit);
        buf.writeBoolean(this.routeId != null);
        if (this.routeId != null) buf.writeUUID(this.routeId);
        buf.writeCollection(this.waypoints, (b, pos) -> buf.writeBlockPos(pos));
        buf.writeCollection(this.waitSeconds, (b, v) -> buf.writeVarInt(v));
    }

    @Override
    public CustomPacketPayload.Type<MessagePatrolLeaderSetRoute> type() {
        return TYPE;
    }
}
