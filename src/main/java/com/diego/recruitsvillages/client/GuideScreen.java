/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.client;


import net.minecraft.client.input.MouseButtonEvent;
import com.diego.recruitsvillages.client.GuideContent;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;

public class GuideScreen
extends Screen {
    private static final int W = 304;
    private static final int H = 240;
    private static final int PAD = 8;
    private static final int HEADER_H = 26;
    private static final int SIDEBAR_W = 84;
    private static final int TAB_GAP = 1;
    private static final int TAB_H_MIN = 10;
    private static final int TAB_H_MAX = 14;
    private static final int SCROLL_STEP = 12;
    private static final int SCROLLBAR_W = 2;
    private static final int SCROLLBAR_GUTTER = 5;
    private static final int C_SHADOW = -16053484;
    private static final int C_PANEL = -15000786;
    private static final int C_INSET = -15395553;
    private static final int C_BORDER = -12961195;
    private static final int C_TEXT = -1;
    private static final int C_DIM = -5197632;
    private static final int C_MUTED = -8750446;
    private static final int C_GOLD = -11702;
    private static final int C_BLUE = -9459457;
    private static final int C_TAB_ON = -13421745;
    private static final int C_TAB_OFF = -14671814;
    private final List<GuideContent.Section> sections;
    private int active;
    private int scroll;
    private int leftPos;
    private int topPos;

    public GuideScreen(boolean creative) {
        super((Component)Component.literal((String)"Guide"));
        this.sections = GuideContent.sections(creative);
    }

    protected void init() {
        this.leftPos = (this.width - 304) / 2;
        this.topPos = (this.height - 240) / 2;
    }

    public boolean isPauseScreen() {
        return false;
    }

    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        this.extractBackground(g, mouseX, mouseY, partialTick);
        g.fill(this.leftPos + 3, this.topPos + 3, this.leftPos + 304 + 3, this.topPos + 240 + 3, -16053484);
        g.fill(this.leftPos, this.topPos, this.leftPos + 304, this.topPos + 240, -15000786);
        g.fill(this.leftPos, this.topPos, this.leftPos + 304, this.topPos + 1, -12961195);
        g.fill(this.leftPos, this.topPos + 240 - 1, this.leftPos + 304, this.topPos + 240, -12961195);
        g.fill(this.leftPos, this.topPos, this.leftPos + 1, this.topPos + 240, -12961195);
        g.fill(this.leftPos + 304 - 1, this.topPos, this.leftPos + 304, this.topPos + 240, -12961195);
        g.text(this.font, "Recruits: Living Villages", this.leftPos + 8, this.topPos + 8, -11702, false);
        g.text(this.font, "a guide", this.leftPos + 8 + this.font.width("Recruits: Living Villages") + 6, this.topPos + 8, -8750446, false);
        g.fill(this.leftPos + 8, this.topPos + 26 - 6, this.leftPos + 304 - 8, this.topPos + 26 - 5, -12961195);
        this.renderTabs(g, mouseX, mouseY);
        this.renderContent(g);
        super.extractRenderState(g, mouseX, mouseY, partialTick);
    }

    private void renderTabs(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        int h = this.tabH();
        for (int i = 0; i < this.sections.size(); ++i) {
            boolean hover;
            int x = this.leftPos + 8;
            int y = this.tabY(i);
            boolean on = i == this.active;
            boolean bl = hover = mouseX >= x && mouseX < x + 84 && mouseY >= y && mouseY < y + h;
            g.fill(x, y, x + 84, y + h, on ? -13421745 : (hover ? -14013883 : -14671814));
            if (on) {
                g.fill(x, y, x + 2, y + h, -11702);
            }
            g.text(this.font, this.sections.get(i).title(), x + 7, y + (h - 8) / 2, on ? -1 : -5197632, false);
        }
    }

    private int tabH() {
        int available = this.topPos + 240 - 8 - (this.topPos + 26);
        int each = available / Math.max(1, this.sections.size()) - 1;
        return Math.max(10, Math.min(14, each));
    }

    private int tabY(int index) {
        return this.topPos + 26 + index * (this.tabH() + 1);
    }

    private int contentX() {
        return this.leftPos + 8 + 84 + 8;
    }

    private int contentW() {
        return 196;
    }

    private int contentTop() {
        return this.topPos + 26;
    }

    private int contentBottom() {
        return this.topPos + 240 - 8;
    }

    private void renderContent(GuiGraphicsExtractor g) {
        int x = this.contentX();
        int w = this.contentW() - 5;
        int top = this.contentTop();
        int bottom = this.contentBottom();
        g.enableScissor(x - 2, top, x + this.contentW(), bottom);
        int y = top - this.scroll;
        for (GuideContent.Line line : this.sections.get(this.active).lines()) {
            y = this.drawLine(g, line, x, y, w, top, bottom);
        }
        int contentHeight = y + this.scroll - top;
        g.disableScissor();
        int visible = bottom - top;
        if (contentHeight > visible) {
            int trackX = this.leftPos + 304 - 8 - 2;
            g.fill(trackX, top, trackX + 2, bottom, -15395553);
            int thumb = Math.max(12, visible * visible / contentHeight);
            int range = contentHeight - visible;
            int offset = range <= 0 ? 0 : (visible - thumb) * this.scroll / range;
            g.fill(trackX, top + offset, trackX + 2, top + offset + thumb, -12961195);
        }
    }

    private int drawLine(GuiGraphicsExtractor g, GuideContent.Line line, int x, int y, int w, int top, int bottom) {
        switch (line.kind()) {
            case SPACER: {
                return y + 5;
            }
            case TITLE: {
                if (y + 12 > top && y < bottom) {
                    g.text(this.font, (Component)line.text().copy().withStyle(ChatFormatting.BOLD), x, y, -11702, false);
                }
                return y + 14;
            }
            case HEADING: {
                if (y + 11 > top && y < bottom) {
                    g.text(this.font, (Component)line.text().copy().withStyle(ChatFormatting.BOLD), x, y, -9459457, false);
                }
                return y + 12;
            }
            case BULLET: {
                List rows = this.font.split((FormattedText)line.text(), w - 7);
                for (int i = 0; i < rows.size(); ++i) {
                    int ry = y + i * 10;
                    if (ry + 9 < top || ry > bottom) continue;
                    if (i == 0) {
                        g.fill(x + 1, ry + 3, x + 3, ry + 5, -11702);
                    }
                    g.text(this.font, (FormattedCharSequence)rows.get(i), x + 7, ry, -5197632, false);
                }
                return y + rows.size() * 10 + 1;
            }
            case NOTE: {
                List rows = this.font.split((FormattedText)line.text(), w - 6);
                for (int i = 0; i < rows.size(); ++i) {
                    int ry = y + i * 10;
                    if (ry + 9 < top || ry > bottom) continue;
                    g.fill(x, ry - 1, x + 1, ry + 9, -11702);
                    g.text(this.font, (FormattedCharSequence)rows.get(i), x + 6, ry, -8750446, false);
                }
                return y + rows.size() * 10 + 3;
            }
        }
        List rows = this.font.split((FormattedText)line.text(), w);
        for (int i = 0; i < rows.size(); ++i) {
            int ry = y + i * 10;
            if (ry + 9 < top || ry > bottom) continue;
            g.text(this.font, (FormattedCharSequence)rows.get(i), x, ry, -1, false);
        }
        return y + rows.size() * 10 + 3;
    }

    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();
        int h = this.tabH();
        for (int i = 0; i < this.sections.size(); ++i) {
            int x = this.leftPos + 8;
            int y = this.tabY(i);
            if (!(mouseX >= (double)x) || !(mouseX < (double)(x + 84)) || !(mouseY >= (double)y) || !(mouseY < (double)(y + h))) continue;
            if (i != this.active) {
                this.active = i;
                this.scroll = 0;
            }
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        double delta = scrollY;
        this.scroll = Math.max(0, Math.min(this.maxScroll(), this.scroll - (int)(delta * 12.0)));
        return true;
    }

    private int maxScroll() {
        int w = this.contentW() - 5;
        int height = 0;
        for (GuideContent.Line line : this.sections.get(this.active).lines()) {
            height = switch (line.kind()) {
                case GuideContent.Kind.SPACER -> height + 5;
                case GuideContent.Kind.TITLE -> height + 14;
                case GuideContent.Kind.HEADING -> height + 12;
                case GuideContent.Kind.BULLET -> height + this.font.split((FormattedText)line.text(), w - 7).size() * 10 + 1;
                case GuideContent.Kind.NOTE -> height + this.font.split((FormattedText)line.text(), w - 6).size() * 10 + 3;
                default -> height + this.font.split((FormattedText)line.text(), w).size() * 10 + 3;
            };
        }
        return Math.max(0, height - (this.contentBottom() - this.contentTop()));
    }
}

