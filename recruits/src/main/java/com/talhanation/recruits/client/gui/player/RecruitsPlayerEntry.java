package com.talhanation.recruits.client.gui.player;

import com.talhanation.recruits.client.gui.component.BannerRenderer;
import com.talhanation.recruits.client.gui.widgets.ListScreenEntryBase;
import com.talhanation.recruits.client.gui.widgets.ListScreenListBase;
import com.talhanation.recruits.util.GameProfileUtils;
import com.talhanation.recruits.world.RecruitsPlayerInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.ARGB;
import org.jetbrains.annotations.NotNull;


public class RecruitsPlayerEntry extends ListScreenEntryBase<RecruitsPlayerEntry> {
    protected static final int SKIN_SIZE = 24;
    protected static final int PADDING = 4;
    protected static final int BG_FILL = ARGB.color(255, 60, 60, 60);
    protected static final int BG_FILL_HOVERED = ARGB.color(255, 100, 100, 100);
    protected static final int BG_FILL_SELECTED = ARGB.color(255, 10, 10, 10);
    protected static final int PLAYER_NAME_COLOR = ARGB.color(255, 255, 255, 255);
    protected static final int PLAYER_NAME_COLOR_OFFLINE = ARGB.color(255, 140, 140, 140);

    protected final Minecraft minecraft;
    protected final IPlayerSelection screen;
    protected final @NotNull RecruitsPlayerInfo player;
    protected final BannerRenderer bannerRenderer;

    public RecruitsPlayerEntry(IPlayerSelection screen, @NotNull RecruitsPlayerInfo player) {
        this.minecraft = Minecraft.getInstance();
        this.screen = screen;
        this.player = player;
        this.bannerRenderer = new BannerRenderer(player.getFaction());
    }

    @Override
    public void extractContent(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, boolean hovered, float delta) {
        int left = getContentX();
        int top = getContentY();
        int width = getContentWidth();
        int height = getContentHeight();
        int skinX = left + PADDING;
        int skinY = top + (height - SKIN_SIZE) / 2;
        int textX = skinX + SKIN_SIZE + PADDING;
        int textY = top + (height - minecraft.font.lineHeight) / 2;

        boolean selected = screen.getSelected() != null && player.getUUID().equals(screen.getSelected().getUUID());
        if (selected) {
            guiGraphics.fill(left, top, left + width, top + height, BG_FILL_SELECTED);
        } else if (hovered) {
            guiGraphics.fill(left, top, left + width, top + height, BG_FILL_HOVERED);
        } else {
            guiGraphics.fill(left, top, left + width, top + height, BG_FILL);
        }

        int nameColor = player.isOnline() ? PLAYER_NAME_COLOR : PLAYER_NAME_COLOR_OFFLINE;
        var skin = GameProfileUtils.getSkin(player.getUUID());
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, skin, skinX, skinY, 8, 8, SKIN_SIZE, SKIN_SIZE, 8, 8, 64, 64);
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, skin, skinX, skinY, 40, 8, SKIN_SIZE, SKIN_SIZE, 8, 8, 64, 64);
        if (!player.isOnline()) {
            guiGraphics.fill(skinX, skinY, skinX + SKIN_SIZE, skinY + SKIN_SIZE, ARGB.color(120, 0, 0, 0));
        }
        guiGraphics.text(minecraft.font, player.getName(), textX, textY, nameColor, false);

        if (bannerRenderer != null) {
            bannerRenderer.renderBanner(guiGraphics, left + 185, top, width, height, 15);
        }
    }

    @NotNull
    public RecruitsPlayerInfo getPlayerInfo() {
        return player;
    }

    @Override
    public ListScreenListBase<RecruitsPlayerEntry> getList() {
        return screen.getPlayerList();
    }
}
