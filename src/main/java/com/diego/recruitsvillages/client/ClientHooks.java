/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.client;

import com.diego.recruitsvillages.client.GuideScreen;
import com.diego.recruitsvillages.client.MapMarkers;
import com.diego.recruitsvillages.client.RelationsScreen;
import com.diego.recruitsvillages.client.VillageScreen;
import com.diego.recruitsvillages.network.OpenRelationsMessage;
import com.diego.recruitsvillages.network.OpenVillageScreenMessage;
import com.diego.recruitsvillages.network.VillageMarkersMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public final class ClientHooks {
    public static void openVillageScreen(OpenVillageScreenMessage m) {
        Minecraft.getInstance().gui.setScreen((Screen)new VillageScreen(m));
    }

    public static void updateVillageScreen(OpenVillageScreenMessage m) {
        Screen screen = Minecraft.getInstance().gui.getScreen();
        if (screen instanceof VillageScreen) {
            VillageScreen screen2 = (VillageScreen)screen;
            screen2.updateData(m);
        }
    }

    public static void acceptMarkers(VillageMarkersMessage m) {
        MapMarkers.accept(m.markers);
    }

    public static void openRelationsScreen(OpenRelationsMessage m) {
        Screen screen = Minecraft.getInstance().gui.getScreen();
        if (screen instanceof RelationsScreen) {
            RelationsScreen screen2 = (RelationsScreen)screen;
            screen2.accept(m);
        } else if (!m.refresh) {
            Minecraft.getInstance().gui.setScreen((Screen)new RelationsScreen(m));
        }
    }

    public static void openGuide(boolean creative) {
        Minecraft.getInstance().gui.setScreen((Screen)new GuideScreen(creative));
    }

    private ClientHooks() {
    }
}

