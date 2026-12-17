package com.talhanation.recruits.client.gui.component;


import com.talhanation.recruits.util.ItemStackNbtUtils;
import com.talhanation.recruits.world.RecruitsFaction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** GUI representation of faction banners using the 26.2 extracted GUI pipeline. */
public class BannerRenderer {
    private ItemStack bannerItem = ItemStack.EMPTY;

    public BannerRenderer(@Nullable RecruitsFaction team) {
        setRecruitsFaction(team);
    }

    public void renderBanner(GuiGraphicsExtractor guiGraphics, int left, int top, int width, int height, int scale0) {
        if (!bannerItem.isEmpty()) {
            guiGraphics.item(bannerItem, left + 10, top + 14);
        }
    }

    public void setBannerItem(ItemStack bannerItem) {
        if (bannerItem.getItem() instanceof BannerItem) {
            this.bannerItem = bannerItem.copy();
        }
    }

    public void setRecruitsFaction(RecruitsFaction faction) {
        if (faction == null || faction.getBanner() == null || Minecraft.getInstance().level == null) {
            this.bannerItem = ItemStack.EMPTY;
            return;
        }

        ItemStack itemStack = ItemStackNbtUtils.parseOptional(
                Minecraft.getInstance().level.registryAccess(), faction.getBanner()
        );
        this.bannerItem = itemStack.getItem() instanceof BannerItem ? itemStack : ItemStack.EMPTY;
    }
}
