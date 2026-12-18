package com.talhanation.recruits.client.gui.group;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.gui.widget.ExtendedButton;

@OnlyIn(Dist.CLIENT)
public class RecruitsCategoryButton extends ExtendedButton {

    private final ItemStack renderItem;
    private final int itemX;
    private final int itemY;

    public RecruitsCategoryButton(ItemStack renderItem, int xPos, int yPos, Component displayString, OnPress handler) {
        super(xPos - 10, yPos - 10, 20, 20, displayString, handler);
        this.renderItem = renderItem;
        this.itemX = xPos - 8;
        this.itemY = yPos - 8;
    }

    @Override
    public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractContents(graphics, mouseX, mouseY, partialTick);
        graphics.fakeItem(renderItem, itemX, itemY);
    }
}
