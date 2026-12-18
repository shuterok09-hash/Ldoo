package com.talhanation.recruits.client.gui;

import com.talhanation.recruits.Main;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import com.talhanation.recruits.network.MessageDebugGui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.gui.widget.ExtendedButton;

public class RenameRecruitScreen extends Screen {

    private static final int fontColor = 4210752;
    private EditBox editBox;
    private final Screen parent;
    private final AbstractRecruitEntity recruit;
    private int leftPos;
    private int topPos;
    private int imageWidth;
    private int imageHeight;
    private static final Identifier RESOURCE_LOCATION = Identifier.fromNamespaceAndPath(Main.MOD_ID,"textures/gui/gui_small.png");
    private static final MutableComponent TEXT_CANCEL = Component.translatable("gui.recruits.groups.cancel");
    private static final MutableComponent TEXT_SAVE = Component.translatable("gui.recruits.groups.save");
    private static final MutableComponent TEXT_RENAME_RECRUIT = Component.translatable("gui.recruits.inv.rename");
    public RenameRecruitScreen(Screen parent, AbstractRecruitEntity recruit) {
        super(Component.literal(""));
        this.recruit = recruit;
        this.parent = parent;
        this.imageWidth = 250;
        this.imageHeight = 83;
    }

    @Override
    protected void init() {
        super.init();

        this.leftPos = (this.width - this.imageWidth) / 2;
        this.topPos = (this.height - this.imageHeight) / 2;

        editBox = new EditBox(this.font, leftPos + 10, topPos + 20, 220, 20, Component.literal(""));
        if (recruit != null) {
            editBox.setValue(recruit.getName().getString());
        }
        this.addRenderableWidget(editBox);

        this.addRenderableWidget(new ExtendedButton(leftPos + 10, topPos + 55, 60, 20, TEXT_SAVE,
            button -> {
                String newName = editBox.getValue();
                if (!newName.isEmpty()) {
                    recruit.setCustomName(Component.literal(newName));

                    Main.SIMPLE_CHANNEL.sendToServer(new MessageDebugGui(99, recruit.getUUID(), newName));

                    this.minecraft.gui.setScreen(this.parent);
                }
        }));

        this.addRenderableWidget(new ExtendedButton(leftPos + 170, topPos + 55, 60, 20, TEXT_CANCEL, button -> {
            this.minecraft.gui.setScreen(this.parent);
        }));
    }

    @Override
    public void tick() {
        super.tick();
    }

    private void renderForeground(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float delta) {
        guiGraphics.text(font, TEXT_RENAME_RECRUIT, leftPos + 10  , topPos + 5, fontColor, false);
    }
    @Override
    public void extractBackground(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float delta) {
        this.extractTransparentBackground(guiGraphics);
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, RESOURCE_LOCATION, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float delta) {
        // The background texture is extracted by extractBackground before the widgets.
        super.extractRenderState(guiGraphics, mouseX, mouseY, delta);
        this.renderForeground(guiGraphics, mouseX, mouseY, delta);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

