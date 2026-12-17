package com.talhanation.recruits.client.gui.component;

import com.talhanation.recruits.world.RecruitsFaction;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class RecruitsTeamImageToast extends ImageToast {
    private final BannerRenderer bannerRenderer;

    public RecruitsTeamImageToast(Identifier image, Component title, Component description, RecruitsFaction recruitsFaction) {
        super(image, title, description);
        this.bannerRenderer = new BannerRenderer(recruitsFaction);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, Font font, long fullyVisibleForMs) {
        super.extractRenderState(graphics, font, fullyVisibleForMs);
        int bannerX = image == null ? 3 : 139;
        if (bannerRenderer != null) {
            bannerRenderer.renderBanner(graphics, bannerX, 3, width(), height(), 14);
        }
    }
}
