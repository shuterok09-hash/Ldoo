package com.talhanation.recruits.client.gui.component;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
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
    private long lastChanged;
    private boolean hasStarted;
    public final long SHOW_TIME = 20000L;

    public ImageToast(@Nullable Identifier image, Component title, Component description) {
        this.image = image;
        this.title = title;
        this.description = description;
    }

    @Override
    public Visibility render(GuiGraphicsExtractor guiGraphics, ToastComponent toastComponent, long deltaTime) {
        guiGraphics.blitSprite(Identifier.withDefaultNamespace("toast/advancement"), 0, 0, this.width(), this.height());

        if (image != null) {
            guiGraphics.blit(this.image, 5, 5, 0, 0, 21, 21, 21, 21);
        }

        if (this.title != null) {
            guiGraphics.text(toastComponent.getMinecraft().font, this.title, 30, 7, 0xFFFFFF, false);
        }

        if (this.description != null) {
            guiGraphics.pose().pushMatrix();
            try {
                guiGraphics.pose().translate(30, 18);
                guiGraphics.pose().scale(0.5f, 0.5f);
                guiGraphics.text(toastComponent.getMinecraft().font, this.description, 0, 0, 0xCCCCCC, false);
            } finally {
                guiGraphics.pose().popMatrix();
            }
        }

        if (!this.hasStarted) {
            this.lastChanged = deltaTime;
            this.hasStarted = true;
        }
        return deltaTime - this.lastChanged >= SHOW_TIME ? Visibility.HIDE : Visibility.SHOW;
    }

    @Override
    public int width() {
        return 160;
    }

    @Override
    public int height() {
        return 32;
    }
}
