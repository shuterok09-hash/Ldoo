/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.network;

import com.diego.recruitsvillages.client.ClientHooks;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkEvent;

public class OpenGuideMessage {
    public final boolean creative;

    public OpenGuideMessage(boolean creative) {
        this.creative = creative;
    }

    public static void encode(OpenGuideMessage msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.creative);
    }

    public static OpenGuideMessage decode(FriendlyByteBuf buf) {
        return new OpenGuideMessage(buf.readBoolean());
    }

    public static void handle(OpenGuideMessage msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            if (FMLEnvironment.dist == Dist.CLIENT) {
                ClientHooks.openGuide(msg.creative);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}

