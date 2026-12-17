/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.client;

import com.diego.recruitsvillages.network.VillageMarkersMessage;
import com.mojang.blaze3d.systems.RenderSystem;
import org.joml.Matrix3x2fStack;
import com.talhanation.recruits.client.ClientManager;
import com.talhanation.recruits.world.RecruitsClaim;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractorExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ChunkPos;

public final class MapMarkers {
    private static final Identifier CROWN = Identifier.fromNamespaceAndPath("recruitsvillages", "textures/gui/map/crown.png");
    private static final Identifier VILLAGE = Identifier.fromNamespaceAndPath("recruitsvillages", "textures/gui/map/village.png");
    private static final Identifier SIEGE = Identifier.fromNamespaceAndPath("recruitsvillages", "textures/gui/map/siege.png");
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
            MARKERS.put(ChunkPos.asLong((int)m.chunkX(), (int)m.chunkZ()), m);
        }
    }

    public static void clear() {
        MARKERS.clear();
    }

    public static void render(GuiGraphicsExtractor g, double offsetX, double offsetZ, double scale) {
        if (ClientManager.recruitsClaims == null || ClientManager.recruitsClaims.isEmpty()) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        for (RecruitsClaim claim : ClientManager.recruitsClaims) {
            int ih;
            int iw;
            Identifier icon;
            if (claim == null || claim.getClaimedChunks() == null || claim.getClaimedChunks().isEmpty()) continue;
            ChunkPos centre = claim.getCenter();
            VillageMarkersMessage.Marker marker = centre == null ? null : MARKERS.get(ChunkPos.asLong((int)centre.x, (int)centre.z));
            boolean besieged = claim.isUnderSiege;
            if (marker == null && !besieged) continue;
            int minX = Integer.MAX_VALUE;
            int maxX = Integer.MIN_VALUE;
            int minZ = Integer.MAX_VALUE;
            int maxZ = Integer.MIN_VALUE;
            for (ChunkPos c : claim.getClaimedChunks()) {
                if (c == null) continue;
                minX = Math.min(minX, c.x);
                maxX = Math.max(maxX, c.x);
                minZ = Math.min(minZ, c.z);
                maxZ = Math.max(maxZ, c.z);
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
            Matrix3x2fStack pose = g.pose();
            pose.pushMatrix();
            float iconScale = (float)Math.min(1.5, Math.max(0.75, scale / 2.0)) / (float)scale;
            g.nextStratum();\n            pose.translate((float)px, (float)pz);
            pose.scale(iconScale * (float)scale, iconScale * (float)scale, 1.0f);
            RenderSystem.enableBlend();
            float numberTop = -25.400002f;
            int iconBottom = (int)numberTop - 2;
            g.blit(RenderPipelines.GUI_TEXTURED, icon, -iw / 2, iconBottom - ih, 0.0f, 0.0f, iw, ih, iw, ih);
            if (!power.isEmpty()) {
                pose.pushMatrix();
                pose.translate(0.0f, numberTop, 0.0f);
                pose.scale(1.6f, 1.6f, 1.0f);
                g.text(font, power, -font.width(power) / 2, 0, -1, true);
                pose.popMatrix();
            }
            RenderSystem.disableBlend();
            pose.popMatrix();
        }
    }

    private MapMarkers() {
    }
}

