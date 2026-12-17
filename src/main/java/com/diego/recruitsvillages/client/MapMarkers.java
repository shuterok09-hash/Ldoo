/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.client;

import com.diego.recruitsvillages.network.VillageMarkersMessage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.talhanation.recruits.client.ClientManager;
import com.talhanation.recruits.world.RecruitsClaim;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;

public final class MapMarkers {
    private static final ResourceLocation CROWN = new ResourceLocation("recruitsvillages", "textures/gui/map/crown.png");
    private static final ResourceLocation VILLAGE = new ResourceLocation("recruitsvillages", "textures/gui/map/village.png");
    private static final ResourceLocation SIEGE = new ResourceLocation("recruitsvillages", "textures/gui/map/siege.png");
    private static final int CROWN_W = 23;
    private static final int CROWN_H = 17;
    private static final int VILLAGE_W = 17;
    private static final int VILLAGE_H = 17;
    private static final int SIEGE_W = 23;
    private static final int SIEGE_H = 16;
    private static final float POWER_SCALE = 1.6f;
    private static final float NAME_CLEARANCE = 11.0f;
    private static final Map<Long, VillageMarkersMessage.Marker> MARKERS = new HashMap<Long, VillageMarkersMessage.Marker>();

    public static void accept(List<VillageMarkersMessage.Marker> markers) {
        MARKERS.clear();
        for (VillageMarkersMessage.Marker m : markers) {
            MARKERS.put(ChunkPos.m_45589_((int)m.chunkX(), (int)m.chunkZ()), m);
        }
    }

    public static void clear() {
        MARKERS.clear();
    }

    public static void render(GuiGraphics g, double offsetX, double offsetZ, double scale) {
        if (ClientManager.recruitsClaims == null || ClientManager.recruitsClaims.isEmpty()) {
            return;
        }
        Font font = Minecraft.m_91087_().f_91062_;
        for (RecruitsClaim claim : ClientManager.recruitsClaims) {
            int ih;
            int iw;
            ResourceLocation icon;
            if (claim == null || claim.getClaimedChunks() == null || claim.getClaimedChunks().isEmpty()) continue;
            ChunkPos centre = claim.getCenter();
            VillageMarkersMessage.Marker marker = centre == null ? null : MARKERS.get(ChunkPos.m_45589_((int)centre.f_45578_, (int)centre.f_45579_));
            boolean besieged = claim.isUnderSiege;
            if (marker == null && !besieged) continue;
            int minX = Integer.MAX_VALUE;
            int maxX = Integer.MIN_VALUE;
            int minZ = Integer.MAX_VALUE;
            int maxZ = Integer.MIN_VALUE;
            for (ChunkPos c : claim.getClaimedChunks()) {
                if (c == null) continue;
                minX = Math.min(minX, c.f_45578_);
                maxX = Math.max(maxX, c.f_45578_);
                minZ = Math.min(minZ, c.f_45579_);
                maxZ = Math.max(maxZ, c.f_45579_);
            }
            if (minX == Integer.MAX_VALUE) continue;
            double worldX = (double)(minX + maxX + 1) * 16.0 / 2.0;
            double worldZ = (double)(minZ + maxZ + 1) * 16.0 / 2.0;
            double px = offsetX + worldX * scale;
            double pz = offsetZ + worldZ * scale;
            if (besieged) {
                icon = SIEGE;
                iw = 23;
                ih = 16;
            } else if (marker.kind() == 0) {
                icon = CROWN;
                iw = 23;
                ih = 17;
            } else {
                icon = VILLAGE;
                iw = 17;
                ih = 17;
            }
            String power = marker == null ? "" : String.valueOf(marker.power());
            PoseStack pose = g.m_280168_();
            pose.m_85836_();
            float iconScale = (float)Math.min(1.5, Math.max(0.75, scale / 2.0)) / (float)scale;
            pose.m_85837_(px, pz, 400.0);
            pose.m_85841_(iconScale * (float)scale, iconScale * (float)scale, 1.0f);
            RenderSystem.enableBlend();
            float numberTop = -25.400002f;
            int iconBottom = (int)numberTop - 2;
            g.m_280163_(icon, -iw / 2, iconBottom - ih, 0.0f, 0.0f, iw, ih, iw, ih);
            if (!power.isEmpty()) {
                pose.m_85836_();
                pose.m_252880_(0.0f, numberTop, 0.0f);
                pose.m_85841_(1.6f, 1.6f, 1.0f);
                g.m_280056_(font, power, -font.m_92895_(power) / 2, 0, -1, true);
                pose.m_85849_();
            }
            RenderSystem.disableBlend();
            pose.m_85849_();
        }
    }

    private MapMarkers() {
    }
}

