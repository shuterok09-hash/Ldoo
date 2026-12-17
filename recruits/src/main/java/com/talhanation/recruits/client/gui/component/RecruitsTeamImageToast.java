package com.talhanation.recruits.client.gui.component;

import com.mojang.blaze3d.systems.RenderSystem;
import com.talhanation.recruits.world.RecruitsFaction;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.client.renderer.GameRenderer;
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
    public Visibility render(GuiGraphicsExtractor guiGraphics, ToastComponent toastComponent, long deltaTime) {
        Visibility visibility = super.render(guiGraphics, toastComponent, deltaTime);

        int bannerX = 139;
        int bannerY = 3;
        if(image == null){
            bannerX = 3;
        }

        if (bannerRenderer != null) {
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            bannerRenderer.renderBanner(guiGraphics, bannerX, bannerY, width(), height(), 14);
        }

        return visibility;
    }
}
