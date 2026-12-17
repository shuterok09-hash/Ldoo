package com.talhanation.recruits.client.gui.component;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import javax.annotation.Nullable;

@OnlyIn(Dist.CLIENT)
public class ImageToast implements Toast {
    @Nullable
    protected final Identifier image;
    private final Component title;
    private final Component description;
    private Visibility visibility = Visibility.SHOW;
    public final long SHOW_TIME = 20000L;

    public ImageToast(@Nullable Identifier image, Component title, Component description) {
        this.image = image;
        this.title = title;
        this.description = description;
    }

    @Override
    public Visibility getWantedVisibility() {
        return this.visibility;
    }

    @Override
    public void update(ToastManager manager, long fullyVisibleForMs) {
        this.visibility = fullyVisibleForMs >= SHOW_TIME ? Visibility.HIDE : Visibility.SHOW;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, Font font, long fullyVisibleForMs) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED,
                Identifier.withDefaultNamespace("toast/advancement"), 0, 0, this.width(), this.height());
        if (image != null) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, this.image, 5, 5, 0, 0, 21, 21, 21, 21);
        }
        graphics.text(font, this.title, 30, 7, 0xFFFFFF, false);
        if (this.description != null) {
            graphics.pose().pushMatrix();
            try {
                graphics.pose().translate(30, 18);
                graphics.pose().scale(0.5f, 0.5f);
                graphics.text(font, this.description, 0, 0, 0xCCCCCC, false);
            } finally {
                graphics.pose().popMatrix();
            }
        }
    }

    @Override public int width() { return 160; }
    @Override public int height() { return 32; }
}
