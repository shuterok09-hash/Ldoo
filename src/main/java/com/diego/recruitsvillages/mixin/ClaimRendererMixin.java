/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.mixin;

import com.diego.recruitsvillages.client.MapMarkers;
import com.talhanation.recruits.client.gui.worldmap.claim.ClaimRenderer;
import com.talhanation.recruits.world.RecruitsClaim;
import net.minecraft.client.gui.GuiGraphicsExtractorExtractorExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={ClaimRenderer.class})
public class ClaimRendererMixin {
    @Inject(method={"renderClaimsOverlay"}, at={@At(value="TAIL")}, remap=false, require=0)
    private static void recruitsvillages$markersOnFilledOverlay(GuiGraphicsExtractor guiGraphics, RecruitsClaim selectedClaim, double offsetX, double offsetZ, double scale, CallbackInfo ci) {
        MapMarkers.render(guiGraphics, offsetX, offsetZ, scale);
    }

    @Inject(method={"renderClaimsOverlayTransparent"}, at={@At(value="TAIL")}, remap=false, require=0)
    private static void recruitsvillages$markersOnTransparentOverlay(GuiGraphicsExtractor guiGraphics, RecruitsClaim selectedClaim, double offsetX, double offsetZ, double scale, CallbackInfo ci) {
        MapMarkers.render(guiGraphics, offsetX, offsetZ, scale);
    }
}

