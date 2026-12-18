package com.talhanation.recruits.client.gui.group;

import com.talhanation.recruits.client.gui.widgets.ListScreenEntryBase;
import com.talhanation.recruits.client.gui.widgets.ListScreenListBase;
import com.talhanation.recruits.world.RecruitsGroup;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.NotNull;

@OnlyIn(Dist.CLIENT)
public class RecruitsGroupEntry extends ListScreenEntryBase<RecruitsGroupEntry> {
    protected static final int SKIN_SIZE = 24;
    protected static final int PADDING = 4;
    protected static final int BG_FILL = ARGB.color(255, 80, 80, 80);
    protected static final int BG_FILL_HOVERED = ARGB.color(255, 100, 100, 100);
    protected static final int BG_FILL_SELECTED = ARGB.color(255, 10, 10, 10);
    protected static final int PLAYER_NAME_COLOR = ARGB.color(255, 255, 255, 255);

    protected final Minecraft minecraft;
    protected final IGroupSelection screen;
    protected final @NotNull RecruitsGroup group;
    protected Identifier image;

    public RecruitsGroupEntry(IGroupSelection screen, @NotNull RecruitsGroup group) {
        this.minecraft = Minecraft.getInstance();
        this.screen = screen;
        this.group = group;
        this.image = RecruitsGroup.IMAGES.get(group.getImage());
    }

    @Override
    public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float delta) {
        int left = getX();
        int top = getY();
        int width = getWidth();
        int height = getHeight();
        boolean selected = screen.getSelected() != null && group.getUUID().equals(screen.getSelected().getUUID());

        int background = selected ? BG_FILL_SELECTED : hovered ? BG_FILL_HOVERED : BG_FILL;
        graphics.fill(left, top, left + width, top + height, background);

        int skinX = left + PADDING;
        int skinY = top + (height - SKIN_SIZE) / 2;
        int textX = skinX + SKIN_SIZE + PADDING;
        int textY = top + (height - minecraft.font.lineHeight) / 2;

        if (image != null) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, image, skinX, skinY, 0, 0, SKIN_SIZE, SKIN_SIZE, SKIN_SIZE, SKIN_SIZE);
        }
        graphics.text(minecraft.font, group.getName(), textX, textY, PLAYER_NAME_COLOR, false);
        graphics.text(minecraft.font, "[" + group.getCount() + "/" + group.getSize() + "]", textX + 130, textY, PLAYER_NAME_COLOR, false);
    }

    public RecruitsGroup getGroup() {
        return group;
    }

    @Override
    public ListScreenListBase<RecruitsGroupEntry> getList() {
        return screen.getGroupList();
    }
}
