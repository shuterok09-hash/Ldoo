package com.talhanation.recruits.network;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import com.talhanation.recruits.Main;
import com.talhanation.recruits.RecruitEvents;
import com.talhanation.recruits.VillagerEvents;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import com.talhanation.recruits.entities.VillagerNobleEntity;
import com.talhanation.recruits.world.RecruitsGroup;
import com.talhanation.recruits.world.RecruitsHireTrade;
import de.maxhenkel.corelib.net.Message;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Objects;
import java.util.UUID;

public class MessageHireFromNobleVillager implements Message<MessageHireFromNobleVillager> {
    public static final CustomPacketPayload.Type<MessageHireFromNobleVillager> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruits", "messagehirefromnoblevillager"));
    private UUID nobleUUID;
    private UUID villagerUUID;
    private int cost;
    private boolean needsVillager;
    private boolean closing;
    private Identifier resource;
    private UUID groupUUID;
    public MessageHireFromNobleVillager() {
    }

    public MessageHireFromNobleVillager(UUID nobleUUID, UUID villagerUUID, RecruitsHireTrade trade, RecruitsGroup group, boolean needsVillager, boolean closing) {
        this.nobleUUID = nobleUUID;
        this.villagerUUID = villagerUUID;
        this.groupUUID = group.getUUID();
        if(trade != null){
            this.cost = trade.cost;
            this.resource = trade.resourceLocation;
        }
        else{
            this.cost = 0;
            this.resource = Identifier.fromNamespaceAndPath("","");
        }

        this.needsVillager = needsVillager;
        this.closing = closing;
    }

    public PacketFlow getExecutingSide() {
        return PacketFlow.SERVERBOUND;
    }

    public void executeServerSide(IPayloadContext context) {
        ServerPlayer player = Objects.requireNonNull((ServerPlayer) context.player());
        ServerLevel serverLevel = (ServerLevel) player.level();

        VillagerNobleEntity villagerNoble = serverLevel.getEntitiesOfClass(
                VillagerNobleEntity.class,
                player.getBoundingBox().inflate(32.0D),
                noble -> noble.getUUID().equals(this.nobleUUID) && noble.isAlive()
        ).stream().findFirst().orElse(null);
        if (villagerNoble == null) return;

        if (this.closing) {
            villagerNoble.isTrading(false);
            return;
        }
        if (!villagerNoble.isTrading || this.resource == null) return;

        RecruitsGroup group = RecruitEvents.recruitsGroupsManager.getGroup(this.groupUUID);
        if (group == null || !player.getUUID().equals(group.getPlayerUUID())) return;

        RecruitsHireTrade selectedTrade = null;
        for (RecruitsHireTrade trade : villagerNoble.getTrades()) {
            if (trade != null && this.resource.equals(trade.resourceLocation) && trade.uses > 0) {
                selectedTrade = trade;
                break;
            }
        }
        if (selectedTrade == null || selectedTrade.cost < 0) return;

        EntityType<?> recruitType = BuiltInRegistries.ENTITY_TYPE.getOptional(this.resource).orElse(null);
        if (recruitType == null) return;

        // The serialized client price is ignored; the active server trade is authoritative.
        boolean hired;
        if (this.needsVillager) {
            Villager villager = serverLevel.getEntitiesOfClass(
                    Villager.class,
                    player.getBoundingBox().inflate(32.0D),
                    candidate -> candidate.getUUID().equals(this.villagerUUID) && candidate.isAlive()
            ).stream().findFirst().orElse(null);
            if (villager == null) return;
            hired = VillagerEvents.createHiredRecruitFromVillager(
                    serverLevel, villager, recruitType, player, group, selectedTrade.cost
            );
        } else {
            hired = VillagerEvents.spawnHiredRecruit(
                    serverLevel, recruitType, player, group, selectedTrade.cost
            );
        }

        if (hired) villagerNoble.doTrade(this.resource);

        String factionId = player.getTeam() != null ? player.getTeam().getName() : "";
        boolean canHire = RecruitEvents.recruitsPlayerUnitManager.canPlayerRecruit(factionId, player.getUUID());
        RecruitsPacketUtils.sendTo(player, new MessageToClientUpdateHireState(canHire));
    }

    public boolean createRecruit(ServerLevel serverLevel, Villager villager, VillagerNobleEntity villagerNoble, Player player, RecruitsGroup group) {
        if (this.resource == null || group == null || !player.getUUID().equals(group.getPlayerUUID())) return false;
        EntityType<?> recruitType = BuiltInRegistries.ENTITY_TYPE.getOptional(this.resource).orElse(null);
        if (recruitType == null) return false;
        RecruitsHireTrade selectedTrade = null;
        for (RecruitsHireTrade trade : villagerNoble.getTrades()) {
            if (trade != null && this.resource.equals(trade.resourceLocation) && trade.uses > 0) {
                selectedTrade = trade;
                break;
            }
        }
        if (selectedTrade == null || selectedTrade.cost < 0) return false;
        boolean hired = VillagerEvents.createHiredRecruitFromVillager(
                serverLevel, villager, recruitType, player, group, selectedTrade.cost
        );
        if (hired) villagerNoble.doTrade(this.resource);
        return hired;
    }

    public MessageHireFromNobleVillager fromBytes(RegistryFriendlyByteBuf buf) {
        this.nobleUUID = buf.readUUID();
        this.villagerUUID = buf.readUUID();
        this.cost = buf.readInt();
        this.resource = buf.readIdentifier();
        this.needsVillager = buf.readBoolean();
        this.closing = buf.readBoolean();
        this.groupUUID = buf.readUUID();
        return this;
    }

    public void toBytes(RegistryFriendlyByteBuf buf) {
        buf.writeUUID(this.nobleUUID);
        buf.writeUUID(this.villagerUUID);
        buf.writeInt(this.cost);
        buf.writeIdentifier(resource);
        buf.writeBoolean(needsVillager);
        buf.writeBoolean(closing);
        buf.writeUUID(this.groupUUID);
    }

    @Override
    public CustomPacketPayload.Type<MessageHireFromNobleVillager> type() {
        return TYPE;
    }
}