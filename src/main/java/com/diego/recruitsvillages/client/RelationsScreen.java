/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.client;





import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import com.diego.recruitsvillages.network.OpenRelationsMessage;
import com.diego.recruitsvillages.network.OpenVillageScreenMessage;
import com.diego.recruitsvillages.network.RVNetwork;
import com.diego.recruitsvillages.network.RequestRelationsMessage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.registries.NeoForgeRegistries;


public class RelationsScreen
extends Screen {
    private static final int W = 304;
    private static final int H = 222;
    private static final int PAD = 8;
    private static final int HEADER_H = 26;
    private static final int LIST_W = 104;
    private static final int ROW_H = 18;
    private static final int LINE_H = 11;
    private static final int SCROLL_STEP = 13;
    private static final int SCROLLBAR_GUTTER = 4;
    private static final int TAB_H = 14;
    private static final int C_SHADOW = -16053484;
    private static final int C_PANEL = -15000786;
    private static final int C_INSET = -15395553;
    private static final int C_BORDER = -12961195;
    private static final int C_TEXT = -1;
    private static final int C_DIM = -5197632;
    private static final int C_MUTED = -8750446;
    private static final int C_GOLD = -11702;
    private static final int C_GREEN = -10497686;
    private static final int C_BAD = -2070961;
    private static final int C_BLUE = -9459457;
    private static final int C_ROW_ON = -13421745;
    private static final int C_ROW_OFF = -14671814;
    private static final int REFRESH_TICKS = 40;
    private List<OpenRelationsMessage.FactionRow> factions;
    private List<OpenVillageScreenMessage.RecruitInfo> roster;
    private List<OpenVillageScreenMessage.RelationInfo> relations;
    private int allyScore;
    private int enemyScore;
    @Nullable
    private UUID selected;
    private Tab tab = Tab.RELATIONS;
    private int listScroll;
    private int contentScroll;
    private int maxListScroll;
    private int maxContentScroll;
    private int ticks;
    private int openReport = -1;
    private final List<Hit> factionHits = new ArrayList<Hit>();
    private final List<Hit> relationHits = new ArrayList<Hit>();
    private final List<Hit> tabHits = new ArrayList<Hit>();
    private final Map<String, ItemStack> bannerCache = new HashMap<String, ItemStack>();
    private int leftPos;
    private int topPos;

    public RelationsScreen(OpenRelationsMessage m) {
        super((Component)Component.literal((String)"Relations"));
        this.accept(m);
    }

    public void accept(OpenRelationsMessage m) {
        this.factions = m.factions;
        this.allyScore = m.allyScore;
        this.enemyScore = m.enemyScore;
        if (m.detailId != null) {
            this.selected = m.detailId;
            this.roster = m.roster;
            this.relations = m.relations;
        } else if (this.roster == null) {
            this.roster = List.of();
            this.relations = List.of();
        }
        if (this.selected == null && !this.factions.isEmpty()) {
            this.request(this.factions.get((int)0).id);
        }
    }

    protected void init() {
        this.leftPos = (this.width - 304) / 2;
        this.topPos = (this.height - 222) / 2;
    }

    public void tick() {
        if (++this.ticks >= 40) {
            this.ticks = 0;
            this.request(this.selected);
        }
    }

    private void request(@Nullable UUID id) {
        ClientPacketDistributor.sendToServer(new RequestRelationsMessage(id));
    }

    public boolean isPauseScreen() {
        return false;
    }

    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
        this.extractBackground(g, mouseX, mouseY, partial);
        this.factionHits.clear();
        this.relationHits.clear();
        this.tabHits.clear();
        g.fill(this.leftPos + 3, this.topPos + 3, this.leftPos + 304 + 3, this.topPos + 222 + 3, -16053484);
        g.fill(this.leftPos, this.topPos, this.leftPos + 304, this.topPos + 222, -15000786);
        RelationsScreen.outline(g, this.leftPos, this.topPos, 304, 222, -12961195);
        g.text(this.font, (Component)Component.literal((String)"Relations").withStyle(ChatFormatting.BOLD), this.leftPos + 8, this.topPos + 9, -11702, false);
        String count = this.factions.size() + (this.factions.size() == 1 ? " faction" : " factions");
        g.text(this.font, count, this.leftPos + 304 - 8 - this.font.width(count), this.topPos + 9, -8750446, false);
        g.fill(this.leftPos + 8, this.topPos + 26 - 4, this.leftPos + 304 - 8, this.topPos + 26 - 3, -12961195);
        this.renderFactionList(g, mouseX, mouseY);
        this.renderDetail(g, mouseX, mouseY);
        if (this.openReport >= 0 && this.openReport < this.relations.size()) {
            this.renderReport(g, this.relations.get(this.openReport));
        }
        super.extractRenderState(g, mouseX, mouseY, partial);
    }

    private void renderFactionList(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        int x = this.leftPos + 8;
        int y = this.topPos + 26;
        int h = 188;
        g.fill(x, y, x + 104, y + h, -15395553);
        RelationsScreen.outline(g, x, y, 104, h, -12961195);
        g.enableScissor(x, y, x + 104, y + h);
        int cursor = y + 3 - this.listScroll;
        for (int i = 0; i < this.factions.size(); ++i) {
            OpenRelationsMessage.FactionRow row = this.factions.get(i);
            boolean active = row.id.equals(this.selected);
            boolean hover = RelationsScreen.inside(mouseX, mouseY, x + 2, cursor, 100, 18);
            if (cursor + 18 > y && cursor < y + h) {
                g.fill(x + 2, cursor, x + 104 - 2, cursor + 18, active ? -13421745 : (hover ? -14013883 : -14671814));
                this.banner(g, row.banner, x + 4, cursor + 1);
                String name = this.trim(row.name, 74);
                g.text(this.font, name, x + 22, cursor + 1, active ? -1 : -5197632, false);
                String sub = row.playerFaction ? "player" : row.recruits + " troops";
                g.text(this.font, sub, x + 22, cursor + 10, -8750446, false);
            }
            this.factionHits.add(new Hit(x + 2, cursor, 100, 18, i));
            cursor += 19;
        }
        g.disableScissor();
        int total = this.factions.size() * 19 + 6;
        this.maxListScroll = Math.max(0, total - h);
        this.scrollbar(g, x + 104 - 3, y, h, this.listScroll, this.maxListScroll);
    }

    private void renderDetail(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        int x = this.leftPos + 8 + 104 + 6;
        int y = this.topPos + 26;
        int w = 178;
        int h = 188;
        OpenRelationsMessage.FactionRow head = this.selectedRow();
        if (head == null) {
            g.text(this.font, "No factions yet.", x, y + 4, -8750446, false);
            return;
        }
        g.text(this.font, (Component)Component.literal((String)this.trim(head.name, w - 4)).withStyle(ChatFormatting.BOLD), x, y, -1, false);
        String sub = head.villages + (head.villages == 1 ? " village" : " villages") + "  \u00b7  " + head.recruits + " troops";
        g.text(this.font, sub, x, y + 11, -8750446, false);
        int tabY = y + 23;
        int tabW = (w - 4) / Tab.values().length;
        for (int i = 0; i < Tab.values().length; ++i) {
            Tab t = Tab.values()[i];
            int tx = x + i * (tabW + 4);
            boolean active = t == this.tab;
            boolean hover = RelationsScreen.inside(mouseX, mouseY, tx, tabY, tabW, 14);
            g.fill(tx, tabY, tx + tabW, tabY + 14, active ? -13421745 : (hover ? -14013883 : -14671814));
            g.centeredText(this.font, t.label, tx + tabW / 2, tabY + 3, active ? -11702 : -5197632);
            this.tabHits.add(new Hit(tx, tabY, tabW, 14, i));
        }
        int cy = tabY + 14 + 4;
        int ch = y + h - cy;
        g.fill(x, cy, x + w, cy + ch, -15395553);
        RelationsScreen.outline(g, x, cy, w, ch, -12961195);
        g.enableScissor(x, cy, x + w, cy + ch);
        int drawn = this.tab == Tab.ARMY ? this.renderArmy(g, x + 4, cy + 3 - this.contentScroll, w - 8 - 4) : this.renderRelations(g, x + 4, cy + 3 - this.contentScroll, w - 8 - 4, mouseX, mouseY, cy, ch);
        g.disableScissor();
        this.maxContentScroll = Math.max(0, drawn + 6 - ch);
        this.scrollbar(g, x + w - 3, cy, ch, this.contentScroll, this.maxContentScroll);
    }

    private int renderArmy(GuiGraphicsExtractor g, int x, int y, int w) {
        int start = y;
        if (this.roster.isEmpty()) {
            g.text(this.font, "No standing army.", x, y, -8750446, false);
            return 11;
        }
        for (OpenVillageScreenMessage.RecruitInfo r : this.roster) {
            String name;
            String string = name = r.title != null && !r.title.isEmpty() ? r.title : this.typeName(r.typeId);
            int colour = r.role == 1 ? -11702 : (r.role == 2 ? -9459457 : -5197632);
            g.text(this.font, this.trim(name, w - 24), x, y + 1, colour, false);
            String lvl = "lv " + r.level;
            g.text(this.font, lvl, x + w - this.font.width(lvl), y + 1, -8750446, false);
            y += 11;
        }
        return y - start;
    }

    private int renderRelations(GuiGraphicsExtractor g, int x, int y, int w, int mouseX, int mouseY, int clipY, int clipH) {
        int start = y;
        if (this.relations.isEmpty()) {
            g.text(this.font, "They know nobody else yet.", x, y, -8750446, false);
            return 11;
        }
        for (int i = 0; i < this.relations.size(); ++i) {
            boolean hover;
            OpenVillageScreenMessage.RelationInfo rel = this.relations.get(i);
            boolean bl = hover = RelationsScreen.inside(mouseX, mouseY, x, y, w, 18) && mouseY >= clipY && mouseY < clipY + clipH;
            if (y + 18 > clipY && y < clipY + clipH) {
                if (hover) {
                    g.fill(x, y, x + w, y + 18, -14013883);
                }
                this.banner(g, rel.banner, x + 1, y + 1);
                g.text(this.font, this.trim(rel.name, w - 74), x + 19, y + 1, -1, false);
                String standing = RelationsScreen.statusName(rel.status);
                g.text(this.font, standing, x + 19, y + 10, RelationsScreen.statusColour(rel.status), false);
                String scores = RelationsScreen.signed(rel.score) + " / " + RelationsScreen.signed(rel.theirScore);
                g.text(this.font, scores, x + w - this.font.width(scores), y + 5, RelationsScreen.scoreColour(rel.score));
            }
            this.relationHits.add(new Hit(x, y, w, 18, i));
            y += 19;
        }
        return y - start;
    }

    private void renderReport(GuiGraphicsExtractor g, OpenVillageScreenMessage.RelationInfo rel) {
        int rw = 190;
        int rows = rel.modifiers.size();
        int rh = 46 + rows * 11 + 20;
        int rx = this.leftPos + (304 - rw) / 2;
        int ry = this.topPos + (222 - rh) / 2;
        g.pose().pushMatrix();
        g.nextStratum();
            g.pose().translate(0.0f, 0.0f);
        g.fill(rx + 3, ry + 3, rx + rw + 3, ry + rh + 3, -16053484);
        g.fill(rx, ry, rx + rw, ry + rh, -15000786);
        RelationsScreen.outline(g, rx, ry, rw, rh, -12961195);
        int y = ry + 8;
        g.centeredText(this.font, (Component)Component.literal((String)this.trim(rel.name, rw - 16)).withStyle(ChatFormatting.BOLD), rx + rw / 2, y, -11702);
        g.centeredText(this.font, RelationsScreen.statusName(rel.status), rx + rw / 2, y += 12, RelationsScreen.statusColour(rel.status));
        y += 14;
        for (OpenVillageScreenMessage.ModifierInfo m : rel.modifiers) {
            g.text(this.font, this.trim(m.label, rw - 46), rx + 8, y, -5197632, false);
            String v = RelationsScreen.signed(m.value);
            g.text(this.font, v, rx + rw - 8 - this.font.width(v), y, m.value >= 0 ? -10497686 : -2070961, false);
            y += 11;
        }
        g.fill(rx + 8, y + 2, rx + rw - 8, y + 3, -12961195);
        this.line(g, rx + 8, rx + rw - 8, y += 7, "Their opinion of them", RelationsScreen.signed(rel.score), RelationsScreen.scoreColour(rel.score));
        this.line(g, rx + 8, rx + rw - 8, y += 11, "Their opinion back", RelationsScreen.signed(rel.theirScore), RelationsScreen.scoreColour(rel.theirScore));
        g.centeredText(this.font, "click anywhere to close", rx + rw / 2, y += 13, -8750446);
        g.pose().popMatrix();
    }

    private void line(GuiGraphicsExtractor g, int x0, int x1, int y, String label, String value, int colour) {
        g.text(this.font, label, x0, y, -8750446, false);
        g.text(this.font, value, x1 - this.font.width(value), y, colour, false);
    }

    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        int button = event.button();
        if (this.openReport >= 0) {
            this.openReport = -1;
            return true;
        }
        for (Hit h : this.tabHits) {
            if (!RelationsScreen.inside((int)mx, (int)my, h.x(), h.y(), h.w(), h.h())) continue;
            this.tab = Tab.values()[h.index()];
            this.contentScroll = 0;
            return true;
        }
        for (Hit h : this.factionHits) {
            if (!RelationsScreen.inside((int)mx, (int)my, h.x(), h.y(), h.w(), h.h())) continue;
            UUID id = this.factions.get((int)h.index()).id;
            if (!id.equals(this.selected)) {
                this.selected = id;
                this.contentScroll = 0;
                this.request(id);
            }
            return true;
        }
        if (this.tab == Tab.RELATIONS) {
            for (Hit h : this.relationHits) {
                if (!RelationsScreen.inside((int)mx, (int)my, h.x(), h.y(), h.w(), h.h())) continue;
                this.openReport = h.index();
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        double delta = scrollY;
        int step = (int)(-delta * 13.0);
        if (mx < (double)(this.leftPos + 8 + 104)) {
            this.listScroll = RelationsScreen.clamp(this.listScroll + step, 0, this.maxListScroll);
        } else {
            this.contentScroll = RelationsScreen.clamp(this.contentScroll + step, 0, this.maxContentScroll);
        }
        return true;
    }

    @Nullable
    private OpenRelationsMessage.FactionRow selectedRow() {
        for (OpenRelationsMessage.FactionRow r : this.factions) {
            if (!r.id.equals(this.selected)) continue;
            return r;
        }
        return this.factions.isEmpty() ? null : this.factions.get(0);
    }

    private void banner(GuiGraphicsExtractor g, @Nullable CompoundTag tag, int x, int y) {
        if (tag == null) {
            g.fill(x, y, x + 16, y + 16, -14671814);
            return;
        }
        ItemStack stack = this.bannerCache.computeIfAbsent(tag.toString(), k -> BannerStackUtil.fromTag(tag));
        if (stack.isEmpty()) {
            stack = BannerStackUtil.whiteBanner();
        }
        g.item(stack, x, y);
    }

    private static String statusName(int status) {
        return status == 1 ? "Ally" : (status == 2 ? "Enemy" : "Neutral");
    }

    private static int statusColour(int status) {
        return status == 1 ? -10497686 : (status == 2 ? -2070961 : -8750446);
    }

    private static int scoreColour(int score) {
        if (score > 0) {
            return -10497686;
        }
        if (score < 0) {
            return -2070961;
        }
        return -8750446;
    }

    private static String signed(int v) {
        return v > 0 ? "+" + v : String.valueOf(v);
    }

    private String typeName(String id) {
        Identifier rl = Identifier.tryParse((String)id);
        EntityType type = rl == null ? null : BuiltInRegistries.ENTITY_TYPE.get(rl).map(reference -> reference.value()).orElse(null);
        return type == null ? id : type.getDescription().getString();
    }

    private String trim(String s, int width) {
        if (this.font.width(s) <= width) {
            return s;
        }
        return this.font.plainSubstrByWidth(s, Math.max(0, width - this.font.width("\u2026"))) + "\u2026";
    }

    private static void outline(GuiGraphicsExtractor g, int x, int y, int w, int h, int colour) {
        g.fill(x, y, x + w, y + 1, colour);
        g.fill(x, y + h - 1, x + w, y + h, colour);
        g.fill(x, y, x + 1, y + h, colour);
        g.fill(x + w - 1, y, x + w, y + h, colour);
    }

    private void scrollbar(GuiGraphicsExtractor g, int x, int y, int h, int scroll, int max) {
        if (max <= 0) {
            return;
        }
        int thumb = Math.max(12, h * h / (h + max));
        int offset = (h - thumb) * scroll / max;
        g.fill(x, y, x + 2, y + h, -14671814);
        g.fill(x, y + offset, x + 2, y + offset + thumb, -12961195);
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static enum Tab {
        ARMY("Army"),
        RELATIONS("Relations");

        final String label;

        private Tab(String label) {
            this.label = label;
        }
    }

    private record Hit(int x, int y, int w, int h, int index) {
    }
}

