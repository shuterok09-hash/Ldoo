package com.talhanation.recruits.network;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import com.talhanation.recruits.FactionEvents;
import com.talhanation.recruits.config.RecruitsServerConfig;
import de.maxhenkel.corelib.net.Message;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
public class MessageCreateTeam implements Message<MessageCreateTeam> {

    public static final CustomPacketPayload.Type<MessageCreateTeam> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("recruits", "messagecreateteam"));
    private String teamName;
    private String displayName;
    private ChatFormatting color;
    private ItemStack banner;
    private int index;

    public MessageCreateTeam(){
    }

    public MessageCreateTeam(String name, String displayName, ItemStack banner, ChatFormatting color, int index) {
        this.teamName = name;
        this.displayName = displayName;
        this.banner = banner == null ? ItemStack.EMPTY : banner.copy(); // NeoForge encodes the payload later, the screen closes and gives the banner back before that
        this.color = color;
        this.index = index;
    }

    public PacketFlow getExecutingSide() {
        return PacketFlow.SERVERBOUND;
    }

    public void executeServerSide(IPayloadContext context) {
        ServerPlayer player = (ServerPlayer) context.player();
        if (!RecruitsServerConfig.ShouldFactionManagingBeAllowed.get()
                || player.getTeam() != null
                || this.teamName == null || this.teamName.isBlank() || this.teamName.length() > 32
                || this.displayName == null || this.displayName.strip().length() < 3 || this.displayName.length() > 32
                || this.index < 0 || this.index >= 25 || this.color == null
                || this.banner == null || this.banner.isEmpty()) return;
        ServerLevel world = (ServerLevel) player.level();
        FactionEvents.createTeam(true, player, world, this.teamName, this.displayName,
                player.getName().getString(), this.banner, this.color, (byte) this.index);
    }

    public MessageCreateTeam fromBytes(RegistryFriendlyByteBuf buf) {
        this.teamName = buf.readUtf(32);
        this.displayName = buf.readUtf(32);
        this.banner = net.minecraft.world.item.ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
        this.color = ChatFormatting.values()[Math.floorMod(buf.readInt(), ChatFormatting.values().length)];
        this.index = buf.readInt();
        return this;
    }

    public void toBytes(RegistryFriendlyByteBuf buf) {
        buf.writeUtf(this.teamName);
        buf.writeUtf(this.displayName);
        net.minecraft.world.item.ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, this.banner);
        buf.writeInt(this.color.ordinal());
        buf.writeInt(this.index);
    }

    @Override
    public CustomPacketPayload.Type<MessageCreateTeam> type() {
        return TYPE;
    }
}
