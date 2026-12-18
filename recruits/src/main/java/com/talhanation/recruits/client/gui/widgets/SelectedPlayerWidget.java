package com.talhanation.recruits.client.gui.widgets;

import com.talhanation.recruits.util.GameProfileUtils;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.neoforged.neoforge.client.gui.widget.ExtendedButton;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class SelectedPlayerWidget extends AbstractWidget {
    private final int x, y, width, height;
    private final Button actionButton;
    private final int PLAYER_NAME_COLOR = ARGB.color(255, 255, 255, 255);
    private final int BACKGROUND_COLOR = ARGB.color(255, 0, 0, 0);

    private final Font font;
    @Nullable
    private UUID playerUUID;
    @Nullable
    private String playerName;

    public SelectedPlayerWidget(Font font, int x, int y, int width, int height, Component buttonLabel, Runnable onPress) {
        super(x, y, width, height, Component.literal(""));
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.font = font;
        this.actionButton = new ExtendedButton(x + width - 20, y, 20, 20, buttonLabel, button ->{
            onPress.run();
        });
    }

    public void setButtonActive(boolean x){
        this.actionButton.active = x;
    }

    public void setButtonVisible(boolean x){
        this.actionButton.visible = x;
    }

    public void setPlayer(@Nullable UUID playerUUID, @Nullable String playerName) {
        this.playerUUID = playerUUID;
        this.playerName = playerName;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        if (playerUUID != null && playerName != null) {
            guiGraphics.fill(x, y, x + width, y + height, BACKGROUND_COLOR);
            var skin = GameProfileUtils.getSkin(playerUUID);
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, skin, x, y, 8, 8, 20, 20, 8, 8, 64, 64);
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, skin, x, y, 40, 8, 20, 20, 8, 8, 64, 64);
            guiGraphics.text(font, playerName, x + 25, y + 6, PLAYER_NAME_COLOR, false);
            if (actionButton.visible) {
                actionButton.extractRenderState(guiGraphics, mouseX, mouseY, partialTick);
            }
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (actionButton.visible && actionButton.active
                && actionButton.isMouseOver(event.x(), event.y())) {
            return actionButton.mouseClicked(event, doubleClick);
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput p_259858_) {

    }
}

