package com.talhanation.recruits.client.gui.group;

import com.talhanation.recruits.Main;
import com.talhanation.recruits.client.gui.CommandScreen;
import com.talhanation.recruits.client.gui.component.ActivateableButton;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class RecruitsFormationButton extends ActivateableButton {

    private final CommandScreen.Formation formation;

    public RecruitsFormationButton(CommandScreen.Formation formation, int xPos, int yPos, OnPress handler) {
        super(xPos - 10, yPos - 10, 21, 21, Component.empty(), handler);
        this.formation = formation;
    }

    @Override
    public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractContents(graphics, mouseX, mouseY, partialTick);
        Identifier texture = getTextureLocation();
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, getX(), getY(), 0, 0, 21, 21, 21, 21);
    }

    private Identifier getTextureLocation() {
        return switch (this.formation.getIndex()) {
            default -> Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/image/none.png");
            case 1 -> Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/image/line.png");
            case 2 -> Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/image/square.png");
            case 3 -> Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/image/triangle.png");
            case 4 -> Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/image/hcircle.png");
            case 5 -> Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/image/hsquare.png");
            case 6 -> Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/image/vform.png");
            case 7 -> Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/image/circle.png");
            case 8 -> Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/image/movement.png");
        };
    }
}
