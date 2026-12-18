package com.diego.recruitsvillages.network;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

@EventBusSubscriber(modid = "recruitsvillages", value = Dist.CLIENT)
public final class ClientPayloadHandlers {
    private ClientPayloadHandlers() {
    }

    @SubscribeEvent
    public static void register(RegisterClientPayloadHandlersEvent event) {
        event.register(OpenGuideMessage.TYPE, OpenGuideMessage::handle);
        event.register(OpenRelationsMessage.TYPE, OpenRelationsMessage::handle);
        event.register(OpenVillageScreenMessage.TYPE, OpenVillageScreenMessage::handle);
        event.register(VillageMarkersMessage.TYPE, VillageMarkersMessage::handle);
    }
}
