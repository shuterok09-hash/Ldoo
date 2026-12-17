/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.client;

import com.diego.recruitsvillages.network.DefendWarMessage;
import com.diego.recruitsvillages.network.HireFromScreenMessage;
import com.diego.recruitsvillages.network.OpenVillageScreenMessage;
import com.diego.recruitsvillages.network.RVNetwork;
import com.diego.recruitsvillages.network.RequestVillageDataMessage;
import com.diego.recruitsvillages.network.RequestWarMessage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.registries.ForgeRegistries;

public class VillageScreen
extends Screen {
    private static final List<String> DEFAULT_GROUPS = List.of("Infantry", "Ranged", "Cavalry", "Ranged Cavalry");
    private static final List<Tab> PLAYER_TABS = List.of(Tab.OVERVIEW, Tab.ROSTER, Tab.DIPLOMACY, Tab.HIRING);
    private static final int W = 304;
    private static final int H = 222;
    private static final int PAD = 8;
    private static final int HEADER_H = 30;
    private static final int SIDEBAR_W = 78;
    private static final int TAB_H = 18;
    private static final int TAB_GAP = 2;
    private static final int DROP_W = 118;
    private static final int DROP_H = 14;
    private static final int DROP_ITEM_H = 12;
    private static final int REFRESH_TICKS = 20;
    private static final int GEAR_ICON = 16;
    private static final int LEVEL_W = 16;
    private static final int ROW_H = 18;
    private static final int ROLE_LEADER = 1;
    private static final int ROLE_GUARD = 2;
    private static final int SCROLL_STEP = 18;
    private static final int SCROLLBAR_GUTTER = 4;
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
    private static final int C_TAB_ON = -13421745;
    private static final int C_TAB_OFF = -14671814;
    private final String factionName;
    private List<OpenVillageScreenMessage.VillageInfo> villages;
    private boolean member;
    private List<OpenVillageScreenMessage.BattleInfo> battleLog;
    private List<OpenVillageScreenMessage.RelationInfo> relations;
    private int allyScore;
    private int enemyScore;
    private List<OpenVillageScreenMessage.WarTargetInfo> warTargets;
    private List<OpenVillageScreenMessage.HireOptionInfo> hireOptions;
    private List<String> groups;
    private List<OpenVillageScreenMessage.CommitGroupInfo> commitGroups;
    private List<OpenVillageScreenMessage.SupportVillageInfo> supportVillages;
    private String warStage;
    private int warCooldownSeconds;
    private int warCooldownTotal;
    private UUID selectedId;
    private final List<RowHit> villageRows = new ArrayList<RowHit>();
    private int leftPos;
    private int topPos;
    private Tab activeTab = Tab.OVERVIEW;
    private boolean dropdownOpen;
    private int refreshCooldown = 20;
    private int scrollRoster;
    private int scrollEmployment;
    private int scrollDiplo;
    private int scrollPopulation;
    private int scrollResources;
    private int maxScrollRoster;
    private int maxScrollEmployment;
    private int maxScrollDiplo;
    private int maxScrollPopulation;
    private int maxScrollResources;
    private boolean warDropdownOpen;
    private boolean groupDropdownOpen;
    private int selectedGroup;
    private boolean confirmOpen;
    private int confirmTarget = -1;
    private final Set<String> warGroupSel = new HashSet<String>();
    private final Set<UUID> warSupportSel = new HashSet<UUID>();
    private final List<int[]> warGroupToggles = new ArrayList<int[]>();
    private final List<int[]> warSupportToggles = new ArrayList<int[]>();
    private int[] warSetupPanelRect;
    private boolean defenseMode;
    private String defenseVillage = "";
    private int[] warButtonRect;
    private int[] groupButtonRect;
    private final List<int[]> hireRowButtons = new ArrayList<int[]>();
    private int[] confirmYesRect;
    private int[] confirmNoRect;
    private String currencyId = "minecraft:emerald";
    private boolean battleReportOpen;
    @Nullable
    private OpenVillageScreenMessage.BattleInfo battleReport;
    private final List<int[]> battleRowHits = new ArrayList<int[]>();
    private boolean relationReportOpen;
    @Nullable
    private OpenVillageScreenMessage.RelationInfo relationReport;
    private final List<int[]> relationRowHits = new ArrayList<int[]>();
    private final Map<String, ItemStack> bannerCache = new HashMap<String, ItemStack>();
    private static final String[] TIER_LABELS = new String[]{"Unemployed", "Novice", "Apprentice", "Journeyman", "Expert", "Master"};
    private static final int CARD_H = 47;
    private static final String[] PIECE_NAMES = new String[]{"Helmet", "Chestplate", "Leggings", "Boots"};

    public VillageScreen(OpenVillageScreenMessage m) {
        super((Component)Component.m_237113_((String)m.factionName));
        this.factionName = m.factionName;
        this.currencyId = m.currencyId;
        this.villages = m.villages;
        this.member = m.member;
        this.battleLog = m.battleLog;
        this.relations = m.relations;
        this.allyScore = m.allyScore;
        this.enemyScore = m.enemyScore;
        this.warTargets = m.warTargets;
        this.hireOptions = m.hireOptions;
        this.groups = m.groups;
        this.commitGroups = m.commitGroups;
        this.supportVillages = m.supportVillages;
        this.warStage = m.warStage;
        this.warCooldownSeconds = m.warCooldownSeconds;
        this.warCooldownTotal = m.warCooldownTotal;
        int openedIndex = m.openedIndex;
        OpenVillageScreenMessage.VillageInfo opened = openedIndex >= 0 && openedIndex < this.villages.size() ? this.villages.get(openedIndex) : (this.villages.isEmpty() ? null : this.villages.get(0));
        UUID uUID = this.selectedId = opened == null ? null : opened.id;
        if (this.villages.size() == 1) {
            this.activeTab = Tab.RESOURCES;
        }
        if (m.defendPrompt) {
            this.activeTab = Tab.DIPLOMACY;
            this.defenseMode = true;
            this.defenseVillage = m.defendVillage;
            this.confirmOpen = true;
            this.initWarSelection();
        }
    }

    public void updateData(OpenVillageScreenMessage m) {
        if (!m.villages.isEmpty()) {
            this.villages = m.villages;
        }
        this.currencyId = m.currencyId;
        this.member = m.member;
        this.battleLog = m.battleLog;
        this.warTargets = m.warTargets;
        this.hireOptions = m.hireOptions;
        this.groups = m.groups;
        this.commitGroups = m.commitGroups;
        this.supportVillages = m.supportVillages;
        this.warStage = m.warStage;
        this.warCooldownSeconds = m.warCooldownSeconds;
        this.warCooldownTotal = m.warCooldownTotal;
    }

    private void initWarSelection() {
        this.warGroupSel.clear();
        for (OpenVillageScreenMessage.CommitGroupInfo g : this.commitGroups) {
            this.warGroupSel.add(g.name);
        }
        this.warSupportSel.clear();
        for (OpenVillageScreenMessage.SupportVillageInfo s : this.supportVillages) {
            this.warSupportSel.add(s.id);
        }
    }

    private List<String> effectiveGroups() {
        return this.groups.isEmpty() ? DEFAULT_GROUPS : this.groups;
    }

    private List<Tab> visibleTabs() {
        OpenVillageScreenMessage.VillageInfo sel = this.selected();
        return sel != null && sel.playerFaction ? PLAYER_TABS : List.of(Tab.values());
    }

    protected void m_7856_() {
        this.leftPos = (this.f_96543_ - 304) / 2;
        this.topPos = (this.f_96544_ - 222) / 2;
    }

    public void m_86600_() {
        if (--this.refreshCooldown > 0) {
            return;
        }
        this.refreshCooldown = 20;
        OpenVillageScreenMessage.VillageInfo sel = this.selected();
        if (sel != null) {
            RVNetwork.CHANNEL.sendToServer((Object)new RequestVillageDataMessage(sel.id));
        }
    }

    @Nullable
    private OpenVillageScreenMessage.VillageInfo selected() {
        for (OpenVillageScreenMessage.VillageInfo v : this.villages) {
            if (!v.id.equals(this.selectedId)) continue;
            return v;
        }
        return this.villages.isEmpty() ? null : this.villages.get(0);
    }

    public void m_88315_(GuiGraphics g, int mouseX, int mouseY, float partial) {
        this.m_280273_(g);
        g.m_280509_(this.leftPos - 2, this.topPos - 2, this.leftPos + 304 + 2, this.topPos + 222 + 2, -16053484);
        g.m_280509_(this.leftPos, this.topPos, this.leftPos + 304, this.topPos + 222, -15000786);
        g.m_280509_(this.leftPos, this.topPos + 30 - 1, this.leftPos + 304, this.topPos + 30, -12961195);
        if (!this.visibleTabs().contains((Object)this.activeTab)) {
            this.activeTab = Tab.OVERVIEW;
        }
        this.renderHeader(g, mouseX, mouseY);
        this.renderTabs(g, mouseX, mouseY);
        int x = this.contentX();
        int y = this.contentY();
        switch (this.activeTab) {
            case OVERVIEW: {
                this.renderOverview(g, x, y, mouseX, mouseY);
                break;
            }
            case RESOURCES: {
                this.renderResources(g, x, y);
                break;
            }
            case TAXES: {
                this.renderTaxes(g, x, y);
                break;
            }
            case CONSTRUCTION: {
                this.renderConstruction(g, x, y);
                break;
            }
            case POPULATION: {
                this.renderPopulation(g, x, y);
                break;
            }
            case ROSTER: {
                this.renderRoster(g, x, y);
                break;
            }
            case EMPLOYMENT: {
                this.renderEmployment(g, x, y);
                break;
            }
            case DIPLOMACY: {
                this.renderDiplomacy(g, x, y, mouseX, mouseY);
                break;
            }
            case HIRING: {
                this.renderHiring(g, x, y, mouseX, mouseY);
            }
        }
        if (this.dropdownOpen || this.warDropdownOpen || this.groupDropdownOpen || this.confirmOpen || this.battleReportOpen || this.relationReportOpen) {
            g.m_280168_().m_85836_();
            g.m_280168_().m_252880_(0.0f, 0.0f, 400.0f);
            if (this.dropdownOpen) {
                this.renderDropdownList(g, mouseX, mouseY);
            }
            if (this.warDropdownOpen) {
                this.renderWarDropdown(g, mouseX, mouseY);
            }
            if (this.groupDropdownOpen) {
                this.renderGroupDropdown(g, mouseX, mouseY);
            }
            if (this.confirmOpen) {
                this.renderConfirm(g, mouseX, mouseY);
            }
            if (this.battleReportOpen) {
                this.renderBattleReport(g, mouseX, mouseY);
            }
            if (this.relationReportOpen) {
                this.renderRelationReport(g);
            }
            g.m_280168_().m_85849_();
        }
        super.m_88315_(g, mouseX, mouseY, partial);
    }

    private void renderHeader(GuiGraphics g, int mouseX, int mouseY) {
        int nameMax = this.DROP_X() - (this.leftPos + 10) - 6;
        g.m_280056_(this.f_96547_, this.trim(this.factionName, nameMax), this.leftPos + 10, this.topPos + 7, -11702, false);
        g.m_280056_(this.f_96547_, this.villages.size() + (this.villages.size() == 1 ? " village" : " villages"), this.leftPos + 10, this.topPos + 18, -8750446, false);
        this.renderDropdownButton(g, mouseX, mouseY);
    }

    private int DROP_X() {
        return this.leftPos + 304 - 8 - 118;
    }

    private int DROP_Y() {
        return this.topPos + 8;
    }

    private void renderDropdownButton(GuiGraphics g, int mouseX, int mouseY) {
        int y;
        int x;
        boolean hover = VillageScreen.inside(mouseX, mouseY, x = this.DROP_X(), y = this.DROP_Y(), 118, 14);
        this.outlined(g, x, y, 118, 14, hover || this.dropdownOpen ? -13421745 : -15395553, -12961195);
        OpenVillageScreenMessage.VillageInfo sel = this.selected();
        String label = sel == null ? "\u2014" : (sel.capital ? "\u2605 " : "") + sel.name;
        g.m_280056_(this.f_96547_, this.trim(label, 100), x + 4, y + 3, hover ? -1 : -5197632, false);
        g.m_280056_(this.f_96547_, this.dropdownOpen ? "\u25b2" : "\u25bc", x + 118 - 11, y + 3, -11702, false);
    }

    private void renderDropdownList(GuiGraphics g, int mouseX, int mouseY) {
        int x = this.DROP_X();
        int y = this.DROP_Y() + 14;
        int h = this.villages.size() * 12 + 2;
        g.m_280509_(x - 1, y - 1, x + 118 + 1, y + h + 1, -16053484);
        g.m_280509_(x, y, x + 118, y + h, -15395553);
        for (int i = 0; i < this.villages.size(); ++i) {
            OpenVillageScreenMessage.VillageInfo v = this.villages.get(i);
            int iy = y + 1 + i * 12;
            boolean hover = VillageScreen.inside(mouseX, mouseY, x, iy, 118, 12);
            if (hover) {
                g.m_280509_(x, iy, x + 118, iy + 12, -13421745);
            }
            boolean isSel = v.id.equals(this.selectedId);
            String label = (v.capital ? "\u2605 " : "  ") + v.name;
            g.m_280056_(this.f_96547_, this.trim(label, 84), x + 4, iy + 2, isSel ? -11702 : (hover ? -1 : -5197632), false);
            String pop = v.population() + "/" + v.capacity;
            g.m_280056_(this.f_96547_, pop, x + 118 - 4 - this.f_96547_.m_92895_(pop), iy + 2, -8750446, false);
        }
    }

    private void renderTabs(GuiGraphics g, int mouseX, int mouseY) {
        List<Tab> tabs = this.visibleTabs();
        for (int i = 0; i < tabs.size(); ++i) {
            boolean locked;
            Tab tab = tabs.get(i);
            int x = this.leftPos + 8;
            int y = this.tabY(i);
            boolean active = tab == this.activeTab;
            boolean hover = VillageScreen.inside(mouseX, mouseY, x, y, 78, 18);
            g.m_280509_(x, y, x + 78, y + 18, active ? -13421745 : (hover ? -14013883 : -14671814));
            if (active) {
                g.m_280509_(x, y, x + 2, y + 18, -11702);
            }
            boolean bl = locked = tab.memberOnly() && !this.member;
            int color = locked ? -8750446 : (active ? -1 : -5197632);
            g.m_280056_(this.f_96547_, tab.title, x + 8, y + 5, color, false);
            if (!locked) continue;
            this.padlock(g, x + 78 - 11, y + 5);
        }
    }

    private void padlock(GuiGraphics g, int x, int y) {
        g.m_280509_(x + 1, y, x + 5, y + 1, -8750446);
        g.m_280509_(x, y + 1, x + 1, y + 3, -8750446);
        g.m_280509_(x + 5, y + 1, x + 6, y + 3, -8750446);
        g.m_280509_(x, y + 3, x + 6, y + 7, -11702);
    }

    private int tabY(int index) {
        return this.topPos + 30 + 4 + index * 20;
    }

    private int contentX() {
        return this.leftPos + 8 + 78 + 6;
    }

    private int contentY() {
        return this.topPos + 30 + 4;
    }

    private int contentW() {
        return 204;
    }

    private void renderOverview(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        int pop = 0;
        int beds = 0;
        int rec = 0;
        int civ = 0;
        int em = 0;
        int tax = 0;
        for (OpenVillageScreenMessage.VillageInfo v : this.villages) {
            pop += v.population();
            beds += v.capacity;
            rec += v.recruits;
            civ += v.civilians;
            em += v.emeralds;
            tax += v.taxTotal();
        }
        y = this.section(g, "Faction totals", x, y);
        if (this.warStage != null && !this.warStage.isEmpty()) {
            boolean growing = this.warStage.equals("GROWING");
            y = this.labelled(g, "Status", growing ? "Growing" : "Expanding", x, y, growing ? -10497686 : -2075307);
        }
        y = this.labelled(g, "Population", pop + " / " + beds + " beds", x, y, -1);
        this.bar(g, x, y, this.contentW(), 4, beds == 0 ? 0.0f : (float)pop / (float)beds, -10497686);
        y += 9;
        y = this.labelled(g, "Recruits", String.valueOf(rec), x, y, -1);
        y = this.labelled(g, "Villagers", String.valueOf(civ), x, y, -1);
        y = this.labelled(g, "Emeralds", String.valueOf(em), x, y, -11702);
        y = this.labelled(g, "Tax / collection", "+" + tax, x, y, -10497686);
        y += 3;
        y = this.section(g, "Villages", x, y);
        g.m_280056_(this.f_96547_, "pop", x + 104, y, -8750446, false);
        g.m_280056_(this.f_96547_, "rec", x + 138, y, -8750446, false);
        g.m_280056_(this.f_96547_, "tax", x + 168, y, -8750446, false);
        y += 10;
        this.villageRows.clear();
        for (OpenVillageScreenMessage.VillageInfo v : this.villages) {
            if (y > this.topPos + 222 - 14) break;
            this.villageRows.add(new RowHit(x - 2, y - 2, this.contentW(), 11, v.id));
            boolean isSel = v.id.equals(this.selectedId);
            boolean hover = VillageScreen.inside(mouseX, mouseY, x - 2, y - 2, this.contentW(), 11);
            if (isSel) {
                g.m_280509_(x - 2, y - 2, x + this.contentW(), y + 9, -13421745);
            } else if (hover) {
                g.m_280509_(x - 2, y - 2, x + this.contentW(), y + 9, -14277056);
            }
            if (v.playerFaction) {
                g.m_280056_(this.f_96547_, this.trim("\u265f " + v.name + " (player)", 100), x, y, isSel ? -11702 : -9459457, false);
                g.m_280056_(this.f_96547_, "\u2014", x + 104, y, -8750446, false);
                g.m_280056_(this.f_96547_, String.valueOf(v.recruits), x + 138, y, -5197632, false);
                g.m_280056_(this.f_96547_, "\u2014", x + 168, y, -8750446, false);
            } else {
                g.m_280056_(this.f_96547_, this.trim((v.capital ? "\u2605 " : "  ") + v.name, 100), x, y, isSel ? -11702 : -1, false);
                g.m_280056_(this.f_96547_, v.population() + "/" + v.capacity, x + 104, y, -5197632, false);
                g.m_280056_(this.f_96547_, String.valueOf(v.recruits), x + 138, y, -5197632, false);
                g.m_280056_(this.f_96547_, "+" + v.taxTotal(), x + 168, y, -5197632, false);
            }
            y += 11;
        }
    }

    private void renderResources(GuiGraphics g, int x, int yTop) {
        ItemStack icon;
        int y;
        OpenVillageScreenMessage.VillageInfo v = this.selected();
        if (v == null) {
            return;
        }
        int viewTop = yTop;
        int viewBottom = this.topPos + 222 - 8;
        int cw = this.contentW() - 4;
        g.m_280588_(x - 2, viewTop, x + this.contentW(), viewBottom);
        int start = y = viewTop - this.scrollResources;
        y = this.section(g, "Treasury", x, y, cw);
        ItemStack coin = VillageScreen.stackOf(this.currencyId);
        y = this.itemRow(g, coin, coin.m_41786_().getString(), String.valueOf(v.emeralds), x, y, cw);
        for (OpenVillageScreenMessage.MaterialInfo m : v.stock) {
            ItemStack icon2 = VillageScreen.stackOf(m.itemId);
            y = this.itemRow(g, icon2, icon2.m_41786_().getString(), String.valueOf(m.count), x, y, cw);
        }
        y = v.maxTreasury > 0 && v.emeralds >= v.maxTreasury ? this.labelled(g, "Tax", "full \u2014 workers +" + v.workBonus + "%", x, y, -11702, cw) : this.labelled(g, "Tax income", "+" + v.taxTotal() + " / collection", x, y, -10497686, cw);
        y += 2;
        y = this.section(g, "Food production", x, y, cw);
        ArrayList<OpenVillageScreenMessage.WorkerInfo> foodWorkers = new ArrayList<OpenVillageScreenMessage.WorkerInfo>();
        for (OpenVillageScreenMessage.WorkerInfo w : v.workers) {
            if (!"farm".equals(w.job) && !"butcher".equals(w.job)) continue;
            foodWorkers.add(w);
        }
        if (foodWorkers.isEmpty()) {
            g.m_280056_(this.f_96547_, "No food worker yet", x, y, -8750446, false);
            y += 12;
        } else {
            for (OpenVillageScreenMessage.WorkerInfo w : foodWorkers) {
                icon = VillageScreen.stackOf(w.itemId);
                y = this.itemRow(g, icon, icon.m_41786_().getString(), "+" + w.count, x, y, cw);
            }
        }
        if (!v.materials.isEmpty()) {
            y += 2;
            y = this.section(g, "Material production", x, y, cw);
            for (OpenVillageScreenMessage.MaterialInfo m : v.materials) {
                icon = VillageScreen.stackOf(m.itemId);
                y = this.itemRow(g, icon, icon.m_41786_().getString(), "+" + m.count, x, y, cw);
            }
        }
        y += 4;
        y = this.harvestBar(g, v, x, y, cw);
        g.m_280618_();
        this.maxScrollResources = Math.max(0, y - start - (viewBottom - viewTop));
        this.scrollResources = Mth.m_14045_((int)this.scrollResources, (int)0, (int)this.maxScrollResources);
        this.scrollbar(g, x + this.contentW() - 2, viewTop, viewBottom - viewTop, this.scrollResources, this.maxScrollResources);
    }

    private void renderTaxes(GuiGraphics g, int x, int y) {
        OpenVillageScreenMessage.VillageInfo v = this.selected();
        if (v == null) {
            return;
        }
        int[] counts = v.villagersByTier();
        y = this.section(g, "Income by villager", x, y);
        String earns = "earns";
        g.m_280056_(this.f_96547_, "count", x + this.contentW() - 74, y, -8750446, false);
        g.m_280056_(this.f_96547_, earns, x + this.contentW() - this.f_96547_.m_92895_(earns), y, -8750446, false);
        y += 10;
        for (int tier = 0; tier <= 5; ++tier) {
            int count = counts[tier];
            int earned = count * v.taxRates[tier];
            int color = count > 0 ? -1 : -8750446;
            String label = TIER_LABELS[tier] + (String)(tier == 0 ? "" : " (T" + tier + ")");
            g.m_280056_(this.f_96547_, label, x, y, color, false);
            String each = "\u00d7" + v.taxRates[tier];
            g.m_280056_(this.f_96547_, String.valueOf(count), x + this.contentW() - 74, y, -5197632, false);
            g.m_280056_(this.f_96547_, each, x + this.contentW() - 40, y, -8750446, false);
            String total = "+" + earned;
            g.m_280056_(this.f_96547_, total, x + this.contentW() - this.f_96547_.m_92895_(total), y, earned > 0 ? -10497686 : -8750446, false);
            y += 11;
        }
        g.m_280509_(x, y += 3, x + this.contentW(), y + 1, -12961195);
        y += 5;
        y = this.labelled(g, "Next collection", "+" + v.taxTotal() + " " + VillageScreen.stackOf(this.currencyId).m_41786_().getString(), x, y, -11702);
        String eta = VillageScreen.time(v.taxEtaSeconds);
        g.m_280056_(this.f_96547_, "Collected in", x, y += 4, -5197632, false);
        g.m_280056_(this.f_96547_, eta, x + this.contentW() - this.f_96547_.m_92895_(eta), y, -11702, false);
        float frac = v.taxInterval <= 0 ? 0.0f : (float)v.taxProgress / (float)v.taxInterval;
        this.bar(g, x, y += 10, this.contentW(), 6, frac, -10497686);
    }

    private void renderConstruction(GuiGraphics g, int x, int y) {
        OpenVillageScreenMessage.VillageInfo v = this.selected();
        if (v == null) {
            return;
        }
        y = this.section(g, "Under construction", x, y);
        if (v.buildType.isEmpty()) {
            g.m_280056_(this.f_96547_, "Nothing queued", x, y, -8750446, false);
            g.m_280056_(this.f_96547_, "A house is queued when every bed", x, y += 10, -8750446, false);
            g.m_280056_(this.f_96547_, "is taken.", x, y += 9, -8750446, false);
            y += 12;
        } else {
            float frac;
            g.m_280480_(VillageScreen.structureIcon(v.buildType), x, y - 4);
            g.m_280056_(this.f_96547_, VillageScreen.prettyName(v.buildType), x + 20, y, -1, false);
            float f = frac = v.buildThreshold <= 0 ? 0.0f : (float)v.buildProgress / (float)v.buildThreshold;
            String status = v.buildNoSpace ? "no space" : (v.buildBlocked ? "not enough resources" : (frac >= 1.0f ? "ready" : (v.buildEtaSeconds < 0 ? "stalled" : VillageScreen.time(v.buildEtaSeconds))));
            int statusColour = v.buildBlocked || v.buildNoSpace ? -2070961 : -11702;
            g.m_280056_(this.f_96547_, status, x + this.contentW() - this.f_96547_.m_92895_(status), y, statusColour, false);
            this.bar(g, x, y += 14, this.contentW(), 6, frac, v.buildBlocked ? -8750446 : -9459457);
            g.m_280056_(this.f_96547_, Math.round(frac * 100.0f) + "% built", x, y += 9, -5197632, false);
            int total = v.buildCost + v.buildChunkCost;
            String cost = "costs " + total + "e";
            g.m_280056_(this.f_96547_, cost, x + this.contentW() - this.f_96547_.m_92895_(cost), y, -8750446, false);
            y += 12;
            if (v.buildChunkCost > 0) {
                g.m_280056_(this.f_96547_, "+" + v.buildChunkCost + "e to claim land", x, y, -8750446, false);
                y += 12;
            }
            if (v.buildNoSpace) {
                g.m_280056_(this.f_96547_, "Built, but there is nowhere to put it \u2014", x, y, -2070961, false);
                g.m_280056_(this.f_96547_, "no flat, dry, unclaimed ground in reach.", x, y += 11, -2070961, false);
                y += 12;
            } else if (v.buildBlocked) {
                g.m_280056_(this.f_96547_, "Short " + v.buildShortfall + "e \u2014 work starts once it is saved", x, y, -2070961, false);
                g.m_280056_(this.f_96547_, "Treasury " + v.emeralds + "e", x, y += 11, -8750446, false);
                y += 12;
            }
            y += 2;
        }
        if (v.houseLimit >= 0) {
            g.m_280056_(this.f_96547_, "This site is full: no room past " + v.houseLimit + " house" + (v.houseLimit == 1 ? "" : "s") + ".", x, y += 2, -11702, false);
            y += 12;
        }
        y += 2;
        y = this.section(g, "Standing buildings", x, y);
        for (String type : VillageScreen.distinct(v.builtTypes)) {
            if (y > this.topPos + 222 - 14) break;
            int n = VillageScreen.count(v.builtTypes, type);
            g.m_280480_(VillageScreen.structureIcon(type), x, y - 4);
            g.m_280056_(this.f_96547_, VillageScreen.prettyName(type), x + 20, y, -5197632, false);
            String c = "x" + n;
            g.m_280056_(this.f_96547_, c, x + this.contentW() - this.f_96547_.m_92895_(c), y, -1, false);
            y += 16;
        }
    }

    private void renderPopulation(GuiGraphics g, int x, int yTop) {
        int y;
        OpenVillageScreenMessage.VillageInfo v = this.selected();
        if (v == null) {
            return;
        }
        int viewTop = yTop;
        int viewBottom = this.topPos + 222 - 8;
        int cw = this.contentW() - 4;
        g.m_280588_(x - 2, viewTop, x + this.contentW(), viewBottom);
        int start = y = viewTop - this.scrollPopulation;
        y = this.section(g, "Housing", x, y, cw);
        y = this.labelled(g, "Beds used", v.population() + " / " + v.capacity, x, y, -1, cw);
        this.bar(g, x, y, cw, 5, v.capacity == 0 ? 0.0f : (float)v.population() / (float)v.capacity, -10497686);
        y += 11;
        y = this.section(g, "Growth", x, y, cw);
        y = this.labelled(g, "Next villagers", VillageScreen.time(v.popEtaSeconds), x, y, -11702, cw);
        this.bar(g, x, y, cw, 5, v.popInterval == 0 ? 0.0f : (float)v.popProgress / (float)v.popInterval, -10497686);
        y += 11;
        y = this.section(g, "Residents", x, y, cw);
        y = this.itemRow(g, new ItemStack((ItemLike)Items.f_42383_), "Recruits", String.valueOf(v.recruits), x, y, cw);
        y = this.itemRow(g, new ItemStack((ItemLike)Items.f_42601_), "Villagers, jobless", String.valueOf(v.jobless), x, y, cw);
        y = this.itemRow(g, new ItemStack((ItemLike)Items.f_42405_), "Villagers, employed", String.valueOf(v.employed()), x, y, cw);
        y += 2;
        y = this.section(g, "Workers by rank", x, y, cw);
        for (int level = 1; level <= 5; ++level) {
            int n = 0;
            for (OpenVillageScreenMessage.WorkerInfo w : v.workers) {
                if (w.level != level) continue;
                ++n;
            }
            g.m_280056_(this.f_96547_, VillageScreen.rankName(level), x + 4, y, n > 0 ? -1 : -8750446, false);
            String c = String.valueOf(n);
            g.m_280056_(this.f_96547_, c, x + cw - this.f_96547_.m_92895_(c), y, n > 0 ? -11702 : -8750446, false);
            y += 11;
        }
        g.m_280618_();
        this.maxScrollPopulation = Math.max(0, y - start - (viewBottom - viewTop));
        this.scrollPopulation = Mth.m_14045_((int)this.scrollPopulation, (int)0, (int)this.maxScrollPopulation);
        this.scrollbar(g, x + this.contentW() - 2, viewTop, viewBottom - viewTop, this.scrollPopulation, this.maxScrollPopulation);
    }

    private void renderEmployment(GuiGraphics g, int x, int y) {
        OpenVillageScreenMessage.VillageInfo v = this.selected();
        if (v == null) {
            return;
        }
        y = this.harvestBar(g, v, x, y);
        if (v.smith.present) {
            y += 2;
            y = this.forgeBar(g, v.smith, x, y);
        }
        y += 2;
        y = this.section(g, "Employed villagers", x, y);
        if (v.workers.isEmpty()) {
            g.m_280056_(this.f_96547_, "Nobody is employed here yet.", x, y, -8750446, false);
            g.m_280056_(this.f_96547_, "A farm or butcher hires one", x, y += 10, -8750446, false);
            g.m_280056_(this.f_96547_, "jobless villager when it is built.", x, y += 9, -8750446, false);
            this.maxScrollEmployment = 0;
            return;
        }
        int viewTop = y;
        int viewBottom = this.topPos + 222 - 8;
        this.maxScrollEmployment = Math.max(0, v.workers.size() * 47 - (viewBottom - viewTop));
        this.scrollEmployment = Mth.m_14045_((int)this.scrollEmployment, (int)0, (int)this.maxScrollEmployment);
        g.m_280588_(x - 2, viewTop, x + this.contentW(), viewBottom);
        int cy = viewTop - this.scrollEmployment;
        for (OpenVillageScreenMessage.WorkerInfo w : v.workers) {
            this.renderWorkerCard(g, w, x, cy);
            cy += 47;
        }
        g.m_280618_();
        this.scrollbar(g, x + this.contentW() - 2, viewTop, viewBottom - viewTop, this.scrollEmployment, this.maxScrollEmployment);
    }

    private int forgeBar(GuiGraphics g, OpenVillageScreenMessage.SmithInfo s, int x, int y) {
        int w = this.contentW();
        Object status = s.active ? "Forging " + PIECE_NAMES[Mth.m_14045_((int)s.piece, (int)0, (int)(PIECE_NAMES.length - 1))] : (s.allArmoured ? "Nothing to forge" : "Needs " + s.leatherPerSet + " leather");
        g.m_280056_(this.f_96547_, "Armour smith", x, y, -8750446, false);
        g.m_280056_(this.f_96547_, (String)status, x + w - this.f_96547_.m_92895_((String)status), y, s.active ? -11702 : -8750446, false);
        float frac = s.total <= 0 ? 0.0f : Mth.m_14036_((float)((float)s.ticks / (float)s.total), (float)0.0f, (float)1.0f);
        this.bar(g, x, y += 10, w, 6, s.active ? frac : 0.0f, -11702);
        for (int i = 1; i < 4; ++i) {
            int dx = x + w * i / 4;
            g.m_280509_(dx, y, dx + 1, y + 6, -12961195);
        }
        y += 9;
        if (s.active) {
            int left = Math.max(0, s.total - s.ticks);
            String remaining = VillageScreen.time(left / 20);
            g.m_280056_(this.f_96547_, "Set finishes in", x, y, -5197632, false);
            g.m_280056_(this.f_96547_, remaining, x + w - this.f_96547_.m_92895_(remaining), y, -11702, false);
        } else {
            String have = s.leather + " leather in store";
            g.m_280056_(this.f_96547_, have, x, y, -5197632, false);
        }
        return y + 12;
    }

    private void renderWorkerCard(GuiGraphics g, OpenVillageScreenMessage.WorkerInfo w, int x, int y) {
        int w0 = this.contentW();
        g.m_280509_(x - 2, y, x + w0, y + 47 - 3, -15395553);
        g.m_280509_(x - 2, y, x, y + 47 - 3, -11702);
        ItemStack produce = VillageScreen.stackOf(w.itemId);
        g.m_280056_(this.f_96547_, VillageScreen.rankName(w.level) + " " + VillageScreen.jobTitle(w.job), x + 4, y += 3, -11702, false);
        g.m_280480_(produce, x + w0 - 20, y - 4);
        if (w.count > 0) {
            String amount = "+" + w.count;
            g.m_280056_(this.f_96547_, amount, x + w0 - 22 - this.f_96547_.m_92895_(amount), y, -1, false);
        }
        y += 12;
        String makes = switch (w.job) {
            case "armoursmith" -> "Works hide and metal into armour";
            case "weaponsmith" -> "Grinds metal into swords and axes";
            case "mine" -> "Brings up ore for the smiths";
            default -> "Makes " + produce.m_41786_().getString();
        };
        g.m_280056_(this.f_96547_, this.trim(makes, w0 - 30), x + 4, y, -5197632, false);
        y += 11;
        if (w.xpForNext < 0) {
            this.bar(g, x + 4, y, w0 - 8, 4, 1.0f, -11702);
            g.m_280056_(this.f_96547_, "Fully trained \u00b7 " + w.xp + " xp", x + 4, y += 6, -11702, false);
        } else {
            int span = Math.max(1, w.xpForNext - w.xpFloor);
            float frac = Mth.m_14036_((float)((float)(w.xp - w.xpFloor) / (float)span), (float)0.0f, (float)1.0f);
            this.bar(g, x + 4, y, w0 - 8, 4, frac, -10497686);
            String xp = w.xp + " / " + w.xpForNext + " xp";
            g.m_280056_(this.f_96547_, "To " + VillageScreen.rankName(w.level + 1), x + 4, y += 6, -5197632, false);
            g.m_280056_(this.f_96547_, xp, x + w0 - 4 - this.f_96547_.m_92895_(xp), y, -5197632, false);
        }
    }

    private void renderRoster(GuiGraphics g, int x, int y) {
        OpenVillageScreenMessage.VillageInfo v = this.selected();
        if (v == null) {
            return;
        }
        y = this.labelled(g, "Army", v.roster.size() + (v.roster.size() == 1 ? " recruit" : " recruits"), x, y, -1);
        y += 2;
        y = this.section(g, "Roster", x, y);
        g.m_280056_(this.f_96547_, "kit", this.gearX(), y, -8750446, false);
        String lv = "lvl";
        g.m_280056_(this.f_96547_, lv, x + this.contentW() - 4 - this.f_96547_.m_92895_(lv), y, -8750446, false);
        y += 10;
        if (v.roster.isEmpty()) {
            g.m_280056_(this.f_96547_, "No recruits. The village is undefended.", x, y, -8750446, false);
            this.maxScrollRoster = 0;
            return;
        }
        int viewTop = y;
        int viewBottom = this.topPos + 222 - 8;
        this.maxScrollRoster = Math.max(0, v.roster.size() * 18 - (viewBottom - viewTop));
        this.scrollRoster = Mth.m_14045_((int)this.scrollRoster, (int)0, (int)this.maxScrollRoster);
        g.m_280588_(x - 2, viewTop, x + this.contentW(), viewBottom);
        int ry = viewTop - this.scrollRoster;
        for (OpenVillageScreenMessage.RecruitInfo r : v.roster) {
            this.renderRosterRow(g, r, x, ry);
            ry += 18;
        }
        g.m_280618_();
        this.scrollbar(g, x + this.contentW() - 2, viewTop, viewBottom - viewTop, this.scrollRoster, this.maxScrollRoster);
    }

    private void renderRosterRow(GuiGraphics g, OpenVillageScreenMessage.RecruitInfo r, int x, int y) {
        String title;
        int indent;
        boolean head;
        boolean bl = head = r.role == 1 || r.role == 2;
        if (head) {
            g.m_280509_(x - 2, y, x + this.contentW(), y + 18 - 1, -13882298);
        }
        int n = indent = head ? 0 : 6;
        String mark = r.role == 1 ? "\u2605 " : (r.role == 2 ? "\u2726 " : "");
        String string = title = r.title.isEmpty() ? VillageScreen.recruitName(r.typeId) : r.title;
        int colour = r.role == 1 ? -11702 : (r.role == 2 ? -9459457 : -1);
        g.m_280056_(this.f_96547_, this.trim(mark + title, this.gearX() - x - indent - 4), x + indent, y + 5, colour, false);
        this.gearIcons(g, this.gearX(), y, r.armourIds, r.weaponId);
        String lv = String.valueOf(r.level);
        g.m_280056_(this.f_96547_, lv, x + this.contentW() - 4 - this.f_96547_.m_92895_(lv), y + 5, -5197632, false);
    }

    private void gearIcons(GuiGraphics g, int x, int y, String[] armourIds, String weaponId) {
        for (int i = 0; i < armourIds.length; ++i) {
            this.gearIcon(g, VillageScreen.itemOf(armourIds[i]), x + i * 16, y);
        }
        this.gearIcon(g, VillageScreen.itemOf(weaponId), x + armourIds.length * 16, y);
    }

    @Nullable
    private static Item itemOf(String id) {
        return id.isEmpty() ? null : (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
    }

    private void gearIcon(GuiGraphics g, @Nullable Item item, int x, int y) {
        if (item == null) {
            g.m_280509_(x + 4, y + 4, x + 12, y + 12, -14013888);
            return;
        }
        g.m_280480_(new ItemStack((ItemLike)item), x, y);
    }

    private int gearX() {
        return this.contentX() + this.contentW() - 16 - 80;
    }

    private void scrollbar(GuiGraphics g, int x, int y, int viewH, int scroll, int maxScroll) {
        if (maxScroll <= 0) {
            return;
        }
        g.m_280509_(x, y, x + 2, y + viewH, -15395553);
        int thumbH = Math.max(8, viewH * viewH / (viewH + maxScroll));
        int thumbY = y + (viewH - thumbH) * scroll / maxScroll;
        g.m_280509_(x, thumbY, x + 2, thumbY + thumbH, -12961195);
    }

    private int harvestBar(GuiGraphics g, OpenVillageScreenMessage.VillageInfo v, int x, int y) {
        return this.harvestBar(g, v, x, y, this.contentW());
    }

    private int harvestBar(GuiGraphics g, OpenVillageScreenMessage.VillageInfo v, int x, int y, int w) {
        String eta = v.workers.isEmpty() ? "\u2014" : VillageScreen.time(v.harvestEtaSeconds);
        g.m_280056_(this.f_96547_, "Next harvest", x, y, -5197632, false);
        g.m_280056_(this.f_96547_, eta, x + w - this.f_96547_.m_92895_(eta), y, -11702, false);
        float frac = v.harvestInterval <= 0 ? 0.0f : (float)v.harvestProgress / (float)v.harvestInterval;
        this.bar(g, x, y += 10, w, 5, frac, -9459457);
        return y + 10;
    }

    private void renderDiplomacy(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        boolean rowHover;
        boolean visible;
        int i;
        this.warButtonRect = null;
        this.battleRowHits.clear();
        this.relationRowHits.clear();
        if (!this.member) {
            this.lockedNotice(g, x, y, "Join this faction to manage its diplomacy.");
            return;
        }
        boolean onCooldown = this.warCooldownSeconds > 0;
        boolean canWar = !this.warTargets.isEmpty() && !onCooldown;
        this.warButtonRect = new int[]{x, y, this.contentW(), 16};
        boolean hover = VillageScreen.inside(mouseX, mouseY, x, y, this.contentW(), 16);
        int fill = !canWar ? -12965334 : (hover || this.warDropdownOpen ? -4968402 : -7592669);
        this.outlined(g, x, y, this.contentW(), 16, fill, -12961195);
        String label = "Request War";
        g.m_280056_(this.f_96547_, label, x + this.contentW() / 2 - this.f_96547_.m_92895_(label) / 2, y + 4, canWar ? -1 : -8750446, false);
        y += 20;
        if (onCooldown) {
            g.m_280056_(this.f_96547_, "War timer", x, y, -5197632, false);
            String t = VillageScreen.time(this.warCooldownSeconds);
            g.m_280056_(this.f_96547_, t, x + this.contentW() - this.f_96547_.m_92895_(t), y, -11702, false);
            float frac = this.warCooldownTotal <= 0 ? 0.0f : (float)(this.warCooldownTotal - this.warCooldownSeconds) / (float)this.warCooldownTotal;
            this.bar(g, x, y += 11, this.contentW(), 5, frac, -11702);
            y += 11;
        } else if (this.warTargets.isEmpty()) {
            g.m_280056_(this.f_96547_, "No villages nearby to attack.", x, y, -8750446, false);
            y += 12;
        }
        int viewTop = y;
        int viewBottom = this.topPos + 222 - 8;
        int relRowH = 18;
        int rowH = 12;
        this.scrollDiplo = Mth.m_14045_((int)this.scrollDiplo, (int)0, (int)this.maxScrollDiplo);
        g.m_280588_(x - 2, viewTop, x + this.contentW(), viewBottom);
        int ry = viewTop - this.scrollDiplo;
        boolean hoverAny = VillageScreen.inside(mouseX, mouseY, x - 2, viewTop, this.contentW() + 2, viewBottom - viewTop);
        ry = this.scrolledSection(g, "Relations", x, ry, viewTop, viewBottom);
        if (this.relations.isEmpty()) {
            if (ry + 10 > viewTop && ry < viewBottom) {
                g.m_280056_(this.f_96547_, "No other factions known.", x, ry, -8750446, false);
            }
            ry += 12;
        } else {
            for (i = 0; i < this.relations.size(); ++i) {
                OpenVillageScreenMessage.RelationInfo r = this.relations.get(i);
                visible = ry + relRowH > viewTop && ry < viewBottom;
                boolean bl = rowHover = hoverAny && VillageScreen.inside(mouseX, mouseY, x - 2, ry, this.contentW() + 2, relRowH);
                if (visible) {
                    if (rowHover) {
                        g.m_280509_(x - 2, ry - 1, x + this.contentW() - 2, ry + relRowH - 2, -14671814);
                    }
                    g.m_280480_(this.bannerOf(r), x, ry);
                    g.m_280056_(this.f_96547_, this.trim(r.name, this.contentW() - 22 - 40), x + 21, ry, -1, false);
                    String state = VillageScreen.statusName(r.status);
                    g.m_280056_(this.f_96547_, state, x + this.contentW() - 4 - this.f_96547_.m_92895_(state), ry, VillageScreen.statusColour(r.status), false);
                    String pair = VillageScreen.signed(r.score) + " / " + VillageScreen.signed(r.theirScore);
                    g.m_280056_(this.f_96547_, pair, x + 21, ry + 9, VillageScreen.scoreColour(r.score + r.theirScore), false);
                    this.relationRowHits.add(new int[]{x - 2, ry, this.contentW() + 2, relRowH, i});
                }
                ry += relRowH;
            }
        }
        ry = this.scrolledSection(g, "Battle history", x, ry + 2, viewTop, viewBottom);
        if (this.battleLog.isEmpty()) {
            if (ry + 10 > viewTop && ry < viewBottom) {
                g.m_280056_(this.f_96547_, "No battles fought yet.", x, ry, -8750446, false);
            }
        } else {
            for (i = 0; i < this.battleLog.size(); ++i) {
                OpenVillageScreenMessage.BattleInfo b = this.battleLog.get(i);
                visible = ry + rowH > viewTop && ry < viewBottom;
                boolean bl = rowHover = hoverAny && VillageScreen.inside(mouseX, mouseY, x - 2, ry, this.contentW() + 2, rowH);
                if (visible) {
                    if (rowHover) {
                        g.m_280509_(x - 2, ry - 1, x + this.contentW() - 2, ry + rowH - 1, -14671814);
                    }
                    g.m_280056_(this.f_96547_, b.attacked ? "Attack" : "Defense", x, ry, b.attacked ? -11702 : -9459457, false);
                    g.m_280056_(this.f_96547_, this.trim("vs " + b.opponent, this.contentW() - 42 - 34), x + 42, ry, -5197632, false);
                    String out = b.won ? "Won" : "Lost";
                    g.m_280056_(this.f_96547_, out, x + this.contentW() - 4 - this.f_96547_.m_92895_(out), ry, b.won ? -10497686 : -2075307, false);
                    this.battleRowHits.add(new int[]{x - 2, ry, this.contentW() + 2, rowH, i});
                }
                ry += rowH;
            }
        }
        g.m_280618_();
        this.maxScrollDiplo = Math.max(0, ry + this.scrollDiplo - viewBottom);
        this.scrollDiplo = Mth.m_14045_((int)this.scrollDiplo, (int)0, (int)this.maxScrollDiplo);
        this.scrollbar(g, x + this.contentW() - 2, viewTop, viewBottom - viewTop, this.scrollDiplo, this.maxScrollDiplo);
    }

    private int scrolledSection(GuiGraphics g, String title, int x, int y, int viewTop, int viewBottom) {
        if (y + 10 > viewTop && y < viewBottom) {
            g.m_280056_(this.f_96547_, title, x, y, -11702, false);
            g.m_280509_(x, y + 9, x + this.contentW() - 4, y + 10, -12961195);
        }
        return y + 14;
    }

    private static String statusName(int status) {
        return status == 1 ? "Ally" : (status == 2 ? "Enemy" : "Neutral");
    }

    private static int statusColour(int status) {
        return status == 1 ? -10497686 : (status == 2 ? -2075307 : -5197632);
    }

    private ItemStack bannerOf(OpenVillageScreenMessage.RelationInfo r) {
        return this.bannerCache.computeIfAbsent(r.name, k -> r.banner == null ? new ItemStack((ItemLike)Items.f_42660_) : ItemStack.m_41712_((CompoundTag)r.banner));
    }

    private void renderRelationReport(GuiGraphics g) {
        OpenVillageScreenMessage.RelationInfo r = this.relationReport;
        if (r == null) {
            this.relationReportOpen = false;
            return;
        }
        int w = 232;
        int h = Math.min(206, 96 + r.modifiers.size() * 11);
        int x = this.leftPos + (304 - w) / 2;
        int y = this.topPos + (222 - h) / 2;
        g.m_280509_(x + 3, y + 3, x + w + 3, y + h + 3, -16053484);
        this.outlined(g, x, y, w, h, -15000786, -12961195);
        int cx = x + 10;
        int right = x + w - 10;
        int cy = y + 8;
        g.m_280480_(this.bannerOf(r), cx, cy - 2);
        g.m_280056_(this.f_96547_, this.trim(r.name, w - 70), cx + 21, cy - 1, -1, false);
        String state = VillageScreen.statusName(r.status);
        g.m_280056_(this.f_96547_, state, right - this.f_96547_.m_92895_(state), cy - 1, VillageScreen.statusColour(r.status), false);
        g.m_280056_(this.f_96547_, r.status == 1 ? "bound to each other's wars" : (r.status == 2 ? "may attack one another" : "no obligations either way"), cx + 21, cy + 9, -8750446, false);
        cy += 24;
        if (r.modifiers.isEmpty()) {
            g.m_280056_(this.f_96547_, "Nothing between you either way.", cx, cy, -8750446, false);
            cy += 11;
        } else {
            for (OpenVillageScreenMessage.ModifierInfo m : r.modifiers) {
                if (cy + 9 > y + h - 40) break;
                g.m_280056_(this.f_96547_, this.trim(m.label, w - 50), cx, cy, -5197632, false);
                String v = VillageScreen.signed(m.value);
                g.m_280056_(this.f_96547_, v, right - this.f_96547_.m_92895_(v), cy, VillageScreen.scoreColour(m.value), false);
                cy += 11;
            }
        }
        g.m_280509_(cx, cy, right, cy + 1, -12961195);
        g.m_280056_(this.f_96547_, "Your opinion of them", cx, cy += 4, -1, false);
        String mine = VillageScreen.signed(r.score);
        g.m_280056_(this.f_96547_, mine, right - this.f_96547_.m_92895_(mine), cy, VillageScreen.scoreColour(r.score), false);
        g.m_280056_(this.f_96547_, "Their opinion of you", cx, cy += 11, -5197632, false);
        String theirs = VillageScreen.signed(r.theirScore);
        g.m_280056_(this.f_96547_, theirs, right - this.f_96547_.m_92895_(theirs), cy, VillageScreen.scoreColour(r.theirScore), false);
        g.m_280056_(this.f_96547_, this.needed(r), cx, cy += 13, -8750446, false);
    }

    private String needed(OpenVillageScreenMessage.RelationInfo r) {
        if (r.status == 2) {
            return "Peace needs both back to 0.";
        }
        if (r.status == 1) {
            return "The alliance holds while both stay above 0.";
        }
        int lower = Math.min(r.score, r.theirScore);
        if (lower >= 0) {
            return "Allies at " + VillageScreen.signed(this.allyScore) + " each - " + (this.allyScore - lower) + " to go.";
        }
        return "Enemies at " + this.enemyScore + " on either side.";
    }

    private static String signed(int v) {
        return (v > 0 ? "+" : "") + v;
    }

    private static int scoreColour(int v) {
        return v > 0 ? -10497686 : (v < 0 ? -2075307 : -8750446);
    }

    private void renderBattleReport(GuiGraphics g, int mouseX, int mouseY) {
        OpenVillageScreenMessage.BattleInfo b = this.battleReport;
        if (b == null) {
            this.battleReportOpen = false;
            return;
        }
        int w = 232;
        int lines = 6 + b.attackerVillages.size() + b.defenderVillages.size();
        int h = Math.min(214, 34 + lines * 11 + 8);
        int x = this.leftPos + (304 - w) / 2;
        int y = this.topPos + (222 - h) / 2;
        g.m_280509_(this.leftPos, this.topPos, this.leftPos + 304, this.topPos + 222, -1728053248);
        g.m_280509_(x - 2, y - 2, x + w + 2, y + h + 2, -16053484);
        g.m_280509_(x, y, x + w, y + h, -15000786);
        g.m_280509_(x, y, x + w, y + 1, -12961195);
        String title = "Battle Report";
        g.m_280056_(this.f_96547_, title, x + w / 2 - this.f_96547_.m_92895_(title) / 2, y + 7, -11702, false);
        boolean attackerWon = b.attacked == b.won;
        String winner = attackerWon ? b.attackerFaction : b.defenderFaction;
        String sub = this.trim(winner + " won", w - 16);
        g.m_280056_(this.f_96547_, sub, x + w / 2 - this.f_96547_.m_92895_(sub) / 2, y + 19, attackerWon ? -11702 : -9459457, false);
        int cx = x + 8;
        int cy = y + 34;
        g.m_280056_(this.f_96547_, this.trim("Attackers: " + b.attackerFaction, w - 16), cx, cy, -11702, false);
        cy += 11;
        for (OpenVillageScreenMessage.BattleInfo.Side s : b.attackerVillages) {
            g.m_280056_(this.f_96547_, this.trim("  " + s.name + " (" + s.committed + ")", w - 16), cx, cy, -5197632, false);
            cy += 11;
        }
        g.m_280056_(this.f_96547_, this.trim("Defenders: " + b.defenderFaction, w - 16), cx, cy, -9459457, false);
        cy += 11;
        for (OpenVillageScreenMessage.BattleInfo.Side s : b.defenderVillages) {
            g.m_280056_(this.f_96547_, this.trim("  " + s.name + " (" + s.committed + ")", w - 16), cx, cy, -5197632, false);
            cy += 11;
        }
        g.m_280056_(this.f_96547_, "Losses:", cx, cy += 2, -8750446, false);
        g.m_280056_(this.f_96547_, "  Attackers lost " + b.attackerLost, cx, cy += 11, -2054822, false);
        g.m_280056_(this.f_96547_, "  Defenders lost " + b.defenderLost, cx, cy += 11, -2054822, false);
        cy += 13;
        String close = "Click anywhere to close";
        g.m_280056_(this.f_96547_, close, x + w / 2 - this.f_96547_.m_92895_(close) / 2, y + h - 12, -8750446, false);
    }

    private void renderHiring(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        this.groupButtonRect = null;
        this.hireRowButtons.clear();
        if (!this.member) {
            this.lockedNotice(g, x, y, "Join this faction to hire troops.");
            return;
        }
        g.m_280056_(this.f_96547_, "Assign hires to group", x, y, -5197632, false);
        this.groupButtonRect = new int[]{x, y += 11, this.contentW(), 14};
        boolean gh = VillageScreen.inside(mouseX, mouseY, x, y, this.contentW(), 14);
        this.outlined(g, x, y, this.contentW(), 14, gh || this.groupDropdownOpen ? -13421745 : -15395553, -12961195);
        List<String> gs = this.effectiveGroups();
        int gi = Mth.m_14045_((int)this.selectedGroup, (int)0, (int)(gs.size() - 1));
        g.m_280056_(this.f_96547_, this.trim(gs.get(gi), this.contentW() - 18), x + 4, y + 3, -1, false);
        g.m_280056_(this.f_96547_, this.groupDropdownOpen ? "\u25b2" : "\u25bc", x + this.contentW() - 11, y + 3, -11702, false);
        y += 20;
        if (this.hireOptions.isEmpty()) {
            g.m_280056_(this.f_96547_, "Nothing available to hire.", x, y, -8750446, false);
            return;
        }
        int i = 0;
        for (y = this.section(g, "Troops for hire", x, y); i < this.hireOptions.size() && y <= this.topPos + 222 - 18; y += 18) {
            OpenVillageScreenMessage.HireOptionInfo h = this.hireOptions.get(i);
            g.m_280480_(VillageScreen.hireIcon(h.type), x, y - 4);
            int bw = 40;
            int bh = 14;
            int bx = x + this.contentW() - bw;
            int by = y - 3;
            boolean bhover = VillageScreen.inside(mouseX, mouseY, bx, by, bw, bh);
            String price = h.cost + "e";
            g.m_280056_(this.f_96547_, this.trim(h.displayName, this.contentW() - 20 - bw - 8 - this.f_96547_.m_92895_(price) - 6), x + 20, y, -1, false);
            g.m_280056_(this.f_96547_, price, bx - 6 - this.f_96547_.m_92895_(price), y, -11702, false);
            this.outlined(g, bx, by, bw, bh, bhover ? -13734342 : -14394834, -12961195);
            String hl = "Hire";
            g.m_280056_(this.f_96547_, hl, bx + bw / 2 - this.f_96547_.m_92895_(hl) / 2, by + 3, -1, false);
            this.hireRowButtons.add(new int[]{bx, by, bw, bh, i++});
        }
    }

    private void lockedNotice(GuiGraphics g, int x, int y, String msg) {
        y = this.section(g, "Members only", x, y);
        this.padlock(g, x, y + 1);
        g.m_280056_(this.f_96547_, "Locked", x + 12, y, -8750446, false);
        y += 15;
        for (String line : this.wrap(msg, this.contentW())) {
            g.m_280056_(this.f_96547_, line, x, y, -5197632, false);
            y += 11;
        }
    }

    private void renderWarDropdown(GuiGraphics g, int mouseX, int mouseY) {
        if (this.warButtonRect == null || this.warTargets.isEmpty()) {
            return;
        }
        int x = this.warButtonRect[0];
        int w = this.warButtonRect[2];
        int y = this.warButtonRect[1] + this.warButtonRect[3];
        int h = this.warTargets.size() * 12 + 2;
        g.m_280509_(x - 1, y - 1, x + w + 1, y + h + 1, -16053484);
        g.m_280509_(x, y, x + w, y + h, -15395553);
        for (int i = 0; i < this.warTargets.size(); ++i) {
            OpenVillageScreenMessage.WarTargetInfo t = this.warTargets.get(i);
            int iy = y + 1 + i * 12;
            boolean hover = VillageScreen.inside(mouseX, mouseY, x, iy, w, 12);
            if (hover) {
                g.m_280509_(x, iy, x + w, iy + 12, -13421745);
            }
            g.m_280056_(this.f_96547_, this.trim(t.villageName + " (" + t.factionName + ")", w - 6), x + 4, iy + 2, hover ? -1 : -5197632, false);
        }
    }

    private void renderGroupDropdown(GuiGraphics g, int mouseX, int mouseY) {
        if (this.groupButtonRect == null) {
            return;
        }
        List<String> gs = this.effectiveGroups();
        int x = this.groupButtonRect[0];
        int w = this.groupButtonRect[2];
        int y = this.groupButtonRect[1] + this.groupButtonRect[3];
        int h = gs.size() * 12 + 2;
        g.m_280509_(x - 1, y - 1, x + w + 1, y + h + 1, -16053484);
        g.m_280509_(x, y, x + w, y + h, -15395553);
        for (int i = 0; i < gs.size(); ++i) {
            int iy = y + 1 + i * 12;
            boolean hover = VillageScreen.inside(mouseX, mouseY, x, iy, w, 12);
            if (hover) {
                g.m_280509_(x, iy, x + w, iy + 12, -13421745);
            }
            g.m_280056_(this.f_96547_, this.trim(gs.get(i), w - 6), x + 4, iy + 2, i == this.selectedGroup ? -11702 : (hover ? -1 : -5197632), false);
        }
    }

    private void renderConfirm(GuiGraphics g, int mouseX, int mouseY) {
        int i;
        String faction;
        String village;
        this.warGroupToggles.clear();
        this.warSupportToggles.clear();
        if (this.defenseMode) {
            village = this.defenseVillage;
            faction = null;
        } else {
            if (this.confirmTarget < 0 || this.confirmTarget >= this.warTargets.size()) {
                this.confirmOpen = false;
                return;
            }
            OpenVillageScreenMessage.WarTargetInfo t = this.warTargets.get(this.confirmTarget);
            village = t.villageName;
            faction = t.factionName;
        }
        int gShow = Math.min(this.commitGroups.size(), 5);
        int sShow = Math.min(this.supportVillages.size(), 5);
        int rowH = 12;
        int w = 224;
        int h = 49 + Math.max(1, gShow) * rowH + (this.defenseMode ? 0 : 17 + Math.max(1, sShow) * rowH) + 10 + 16 + 8;
        int x = this.leftPos + (304 - w) / 2;
        int y = this.topPos + (222 - h) / 2;
        this.warSetupPanelRect = new int[]{x, y, w, h};
        g.m_280509_(this.leftPos, this.topPos, this.leftPos + 304, this.topPos + 222, -1728053248);
        g.m_280509_(x - 2, y - 2, x + w + 2, y + h + 2, -16053484);
        g.m_280509_(x, y, x + w, y + h, -15000786);
        g.m_280509_(x, y, x + w, y + 1, -12961195);
        String title = this.trim((this.defenseMode ? "Defend " : "March on ") + village, w - 16);
        g.m_280056_(this.f_96547_, title, x + w / 2 - this.f_96547_.m_92895_(title) / 2, y + 7, this.defenseMode ? -9459457 : -11702, false);
        String sub = this.trim((String)(this.defenseMode ? "Repel the attackers" : "of " + faction), w - 16);
        g.m_280056_(this.f_96547_, sub, x + w / 2 - this.f_96547_.m_92895_(sub) / 2, y + 19, -5197632, false);
        int cx = x + 10;
        int cy = y + 34;
        g.m_280056_(this.f_96547_, "Commit troops", cx, cy, -8750446, false);
        cy += 11;
        if (this.commitGroups.isEmpty()) {
            g.m_280056_(this.f_96547_, "No troops of your own to send.", cx, cy, -8750446, false);
            cy += rowH;
        } else {
            i = 0;
            while (i < gShow) {
                OpenVillageScreenMessage.CommitGroupInfo cg = this.commitGroups.get(i);
                this.toggleRow(g, cx, cy, w - 20, this.warGroupSel.contains(cg.name), cg.name + " (" + cg.count + ")", mouseX, mouseY);
                this.warGroupToggles.add(new int[]{cx, cy, w - 20, rowH, i++});
                cy += rowH;
            }
        }
        if (!this.defenseMode) {
            g.m_280056_(this.f_96547_, "Support villages", cx, cy += 6, -8750446, false);
            cy += 11;
            if (this.supportVillages.isEmpty()) {
                g.m_280056_(this.f_96547_, "None eligible to help.", cx, cy, -8750446, false);
                cy += rowH;
            } else {
                i = 0;
                while (i < sShow) {
                    OpenVillageScreenMessage.SupportVillageInfo sv = this.supportVillages.get(i);
                    this.toggleRow(g, cx, cy, w - 20, this.warSupportSel.contains(sv.id), sv.name + " (" + sv.recruits + ")", mouseX, mouseY);
                    this.warSupportToggles.add(new int[]{cx, cy, w - 20, rowH, i++});
                    cy += rowH;
                }
            }
        }
        int bw = 82;
        int bh = 16;
        int gap = 12;
        int by = y + h - bh - 8;
        int yesX = x + w / 2 - bw - gap / 2;
        int noX = x + w / 2 + gap / 2;
        this.confirmYesRect = new int[]{yesX, by, bw, bh};
        this.confirmNoRect = new int[]{noX, by, bw, bh};
        boolean yh = VillageScreen.inside(mouseX, mouseY, yesX, by, bw, bh);
        boolean nh = VillageScreen.inside(mouseX, mouseY, noX, by, bw, bh);
        this.outlined(g, yesX, by, bw, bh, yh ? -4968402 : -7592669, -12961195);
        this.outlined(g, noX, by, bw, bh, nh ? -13421745 : -15395553, -12961195);
        String yesL = this.defenseMode ? "Join Defense" : "Declare";
        String noL = "Cancel";
        g.m_280056_(this.f_96547_, yesL, yesX + bw / 2 - this.f_96547_.m_92895_(yesL) / 2, by + 4, -1, false);
        g.m_280056_(this.f_96547_, noL, noX + bw / 2 - this.f_96547_.m_92895_(noL) / 2, by + 4, -5197632, false);
    }

    private void toggleRow(GuiGraphics g, int x, int y, int w, boolean on, String label, int mouseX, int mouseY) {
        if (VillageScreen.inside(mouseX, mouseY, x, y, w, 12)) {
            g.m_280509_(x - 1, y - 1, x + w, y + 11, -14671814);
        }
        this.outlined(g, x, y, 8, 8, on ? -10497686 : -15395553, -12961195);
        if (on) {
            g.m_280056_(this.f_96547_, "x", x + 2, y, -16053484, false);
        }
        g.m_280056_(this.f_96547_, this.trim(label, w - 14), x + 12, y, on ? -1 : -8750446, false);
    }

    private static ItemStack hireIcon(String type) {
        if (type.contains("crossbow")) {
            return new ItemStack((ItemLike)Items.f_42717_);
        }
        if (type.contains("bowman")) {
            return new ItemStack((ItemLike)Items.f_42411_);
        }
        if (type.contains("shield")) {
            return new ItemStack((ItemLike)Items.f_42740_);
        }
        if (type.contains("horseman")) {
            return new ItemStack((ItemLike)Items.f_42450_);
        }
        if (type.contains("nomad")) {
            return new ItemStack((ItemLike)Items.f_42412_);
        }
        return new ItemStack((ItemLike)Items.f_42383_);
    }

    private List<String> wrap(String msg, int maxWidth) {
        ArrayList<String> lines = new ArrayList<String>();
        StringBuilder line = new StringBuilder();
        for (String word : msg.split(" ")) {
            String candidate;
            String string = candidate = line.length() == 0 ? word : String.valueOf(line) + " " + word;
            if (this.f_96547_.m_92895_(candidate) > maxWidth && line.length() > 0) {
                lines.add(line.toString());
                line = new StringBuilder(word);
                continue;
            }
            line = new StringBuilder(candidate);
        }
        if (line.length() > 0) {
            lines.add(line.toString());
        }
        return lines;
    }

    public boolean m_6375_(double mx, double my, int button) {
        if (this.relationReportOpen) {
            this.relationReportOpen = false;
            this.relationReport = null;
            this.click();
            return true;
        }
        if (this.battleReportOpen) {
            this.battleReportOpen = false;
            this.battleReport = null;
            this.click();
            return true;
        }
        if (this.confirmOpen) {
            for (int[] tg : this.warGroupToggles) {
                if (!VillageScreen.inside(mx, my, tg[0], tg[1], tg[2], tg[3]) || tg[4] >= this.commitGroups.size()) continue;
                String name = this.commitGroups.get((int)tg[4]).name;
                if (!this.warGroupSel.remove(name)) {
                    this.warGroupSel.add(name);
                }
                this.click();
                return true;
            }
            for (int[] tg : this.warSupportToggles) {
                if (!VillageScreen.inside(mx, my, tg[0], tg[1], tg[2], tg[3]) || tg[4] >= this.supportVillages.size()) continue;
                UUID id = this.supportVillages.get((int)tg[4]).id;
                if (!this.warSupportSel.remove(id)) {
                    this.warSupportSel.add(id);
                }
                this.click();
                return true;
            }
            if (this.confirmYesRect != null && VillageScreen.inside(mx, my, this.confirmYesRect[0], this.confirmYesRect[1], this.confirmYesRect[2], this.confirmYesRect[3])) {
                if (this.defenseMode) {
                    RVNetwork.CHANNEL.sendToServer((Object)new DefendWarMessage(new ArrayList<String>(this.warGroupSel)));
                } else if (this.confirmTarget >= 0 && this.confirmTarget < this.warTargets.size()) {
                    RVNetwork.CHANNEL.sendToServer((Object)new RequestWarMessage(this.warTargets.get((int)this.confirmTarget).villageId, new ArrayList<String>(this.warGroupSel), new ArrayList<UUID>(this.warSupportSel)));
                }
                this.confirmOpen = false;
                this.confirmTarget = -1;
                this.defenseMode = false;
                this.click();
                return true;
            }
            if (this.confirmNoRect != null && VillageScreen.inside(mx, my, this.confirmNoRect[0], this.confirmNoRect[1], this.confirmNoRect[2], this.confirmNoRect[3])) {
                this.confirmOpen = false;
                this.confirmTarget = -1;
                this.defenseMode = false;
                this.click();
                return true;
            }
            if (this.warSetupPanelRect != null && VillageScreen.inside(mx, my, this.warSetupPanelRect[0], this.warSetupPanelRect[1], this.warSetupPanelRect[2], this.warSetupPanelRect[3])) {
                return true;
            }
            this.confirmOpen = false;
            this.confirmTarget = -1;
            this.defenseMode = false;
            return true;
        }
        if (this.warDropdownOpen) {
            if (this.warButtonRect != null) {
                int x = this.warButtonRect[0];
                int w = this.warButtonRect[2];
                int y = this.warButtonRect[1] + this.warButtonRect[3];
                for (int i = 0; i < this.warTargets.size(); ++i) {
                    if (!VillageScreen.inside(mx, my, x, y + 1 + i * 12, w, 12)) continue;
                    this.confirmTarget = i;
                    this.confirmOpen = true;
                    this.warDropdownOpen = false;
                    this.initWarSelection();
                    this.click();
                    return true;
                }
            }
            this.warDropdownOpen = false;
            return true;
        }
        if (this.groupDropdownOpen) {
            List<String> gs = this.effectiveGroups();
            if (this.groupButtonRect != null) {
                int x = this.groupButtonRect[0];
                int w = this.groupButtonRect[2];
                int y = this.groupButtonRect[1] + this.groupButtonRect[3];
                for (int i = 0; i < gs.size(); ++i) {
                    if (!VillageScreen.inside(mx, my, x, y + 1 + i * 12, w, 12)) continue;
                    this.selectedGroup = i;
                    this.groupDropdownOpen = false;
                    this.click();
                    return true;
                }
            }
            this.groupDropdownOpen = false;
            return true;
        }
        if (this.dropdownOpen) {
            int x = this.DROP_X();
            int y = this.DROP_Y() + 14;
            for (int i = 0; i < this.villages.size(); ++i) {
                if (!VillageScreen.inside(mx, my, x, y + 1 + i * 12, 118, 12)) continue;
                this.selectedId = this.villages.get((int)i).id;
                this.dropdownOpen = false;
                this.click();
                return true;
            }
            this.dropdownOpen = false;
            return true;
        }
        if (VillageScreen.inside(mx, my, this.DROP_X(), this.DROP_Y(), 118, 14)) {
            this.dropdownOpen = true;
            this.click();
            return true;
        }
        List<Tab> tabs = this.visibleTabs();
        for (int i = 0; i < tabs.size(); ++i) {
            if (!VillageScreen.inside(mx, my, this.leftPos + 8, this.tabY(i), 78, 18)) continue;
            this.activeTab = tabs.get(i);
            this.defenseMode = false;
            this.relationReportOpen = false;
            this.battleReportOpen = false;
            this.confirmOpen = false;
            this.groupDropdownOpen = false;
            this.warDropdownOpen = false;
            this.click();
            return true;
        }
        if (this.activeTab == Tab.OVERVIEW) {
            for (RowHit row : this.villageRows) {
                if (!VillageScreen.inside(mx, my, row.x(), row.y(), row.w(), row.h())) continue;
                this.selectedId = row.id();
                this.click();
                return true;
            }
        }
        if (this.activeTab == Tab.DIPLOMACY && this.member && this.warButtonRect != null && !this.warTargets.isEmpty() && this.warCooldownSeconds <= 0 && VillageScreen.inside(mx, my, this.warButtonRect[0], this.warButtonRect[1], this.warButtonRect[2], this.warButtonRect[3])) {
            this.warDropdownOpen = true;
            this.click();
            return true;
        }
        if (this.activeTab == Tab.DIPLOMACY && this.member) {
            for (int[] r : this.relationRowHits) {
                if (!VillageScreen.inside(mx, my, r[0], r[1], r[2], r[3]) || r[4] >= this.relations.size()) continue;
                this.relationReport = this.relations.get(r[4]);
                this.relationReportOpen = true;
                this.click();
                return true;
            }
            for (int[] r : this.battleRowHits) {
                if (!VillageScreen.inside(mx, my, r[0], r[1], r[2], r[3]) || r[4] >= this.battleLog.size()) continue;
                this.battleReport = this.battleLog.get(r[4]);
                this.battleReportOpen = true;
                this.click();
                return true;
            }
        }
        if (this.activeTab == Tab.HIRING && this.member) {
            if (this.groupButtonRect != null && VillageScreen.inside(mx, my, this.groupButtonRect[0], this.groupButtonRect[1], this.groupButtonRect[2], this.groupButtonRect[3])) {
                this.groupDropdownOpen = true;
                this.click();
                return true;
            }
            for (int[] b : this.hireRowButtons) {
                if (!VillageScreen.inside(mx, my, b[0], b[1], b[2], b[3])) continue;
                List<String> gs = this.effectiveGroups();
                String group = gs.get(Mth.m_14045_((int)this.selectedGroup, (int)0, (int)(gs.size() - 1)));
                RVNetwork.CHANNEL.sendToServer((Object)new HireFromScreenMessage(this.hireOptions.get((int)b[4]).type, group));
                this.click();
                return true;
            }
        }
        return super.m_6375_(mx, my, button);
    }

    public boolean m_6050_(double mx, double my, double delta) {
        if (this.dropdownOpen || !VillageScreen.inside(mx, my, this.contentX() - 2, this.contentY(), this.contentW(), 184)) {
            return super.m_6050_(mx, my, delta);
        }
        int step = (int)(-delta * 18.0);
        switch (this.activeTab) {
            case ROSTER: {
                this.scrollRoster = Mth.m_14045_((int)(this.scrollRoster + step), (int)0, (int)this.maxScrollRoster);
                break;
            }
            case EMPLOYMENT: {
                this.scrollEmployment = Mth.m_14045_((int)(this.scrollEmployment + step), (int)0, (int)this.maxScrollEmployment);
                break;
            }
            case DIPLOMACY: {
                this.scrollDiplo = Mth.m_14045_((int)(this.scrollDiplo + step), (int)0, (int)this.maxScrollDiplo);
                break;
            }
            case POPULATION: {
                this.scrollPopulation = Mth.m_14045_((int)(this.scrollPopulation + step), (int)0, (int)this.maxScrollPopulation);
                break;
            }
            case RESOURCES: {
                this.scrollResources = Mth.m_14045_((int)(this.scrollResources + step), (int)0, (int)this.maxScrollResources);
                break;
            }
            default: {
                return super.m_6050_(mx, my, delta);
            }
        }
        return true;
    }

    private void click() {
        Minecraft.m_91087_().m_91106_().m_120367_((SoundInstance)SimpleSoundInstance.m_263171_((Holder)SoundEvents.f_12490_, (float)1.0f));
    }

    private int section(GuiGraphics g, String title, int x, int y) {
        return this.section(g, title, x, y, this.contentW());
    }

    private int section(GuiGraphics g, String title, int x, int y, int w) {
        g.m_280056_(this.f_96547_, title.toUpperCase(Locale.ROOT), x, y, -11702, false);
        g.m_280509_(x, y + 9, x + w, y + 10, -12961195);
        return y + 14;
    }

    private int labelled(GuiGraphics g, String label, String value, int x, int y, int valueColor) {
        return this.labelled(g, label, value, x, y, valueColor, this.contentW());
    }

    private int labelled(GuiGraphics g, String label, String value, int x, int y, int valueColor, int w) {
        int valueW = this.f_96547_.m_92895_(value);
        g.m_280056_(this.f_96547_, this.trim(label, w - valueW - 6), x, y, -5197632, false);
        g.m_280056_(this.f_96547_, value, x + w - valueW, y, valueColor, false);
        return y + 11;
    }

    private int itemRow(GuiGraphics g, ItemStack icon, String label, String value, int x, int y) {
        return this.itemRow(g, icon, label, value, x, y, this.contentW());
    }

    private int itemRow(GuiGraphics g, ItemStack icon, String label, String value, int x, int y, int w) {
        int valueW = this.f_96547_.m_92895_(value);
        g.m_280480_(icon, x, y - 4);
        g.m_280056_(this.f_96547_, this.trim(label, w - 20 - valueW - 6), x + 20, y, -1, false);
        g.m_280056_(this.f_96547_, value, x + w - valueW, y, -11702, false);
        return y + 16;
    }

    private void bar(GuiGraphics g, int x, int y, int w, int h, float frac, int color) {
        g.m_280509_(x - 1, y - 1, x + w + 1, y + h + 1, -16053484);
        g.m_280509_(x, y, x + w, y + h, -15395553);
        int fill = (int)((float)w * Mth.m_14036_((float)frac, (float)0.0f, (float)1.0f));
        if (fill > 0) {
            g.m_280509_(x, y, x + fill, y + h, color);
            g.m_280509_(x, y, x + fill, y + 1, 0x33FFFFFF);
        }
    }

    private void outlined(GuiGraphics g, int x, int y, int w, int h, int fill, int border) {
        g.m_280509_(x - 1, y - 1, x + w + 1, y + h + 1, border);
        g.m_280509_(x, y, x + w, y + h, fill);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= (double)x && mx < (double)(x + w) && my >= (double)y && my < (double)(y + h);
    }

    private String trim(String s, int maxWidth) {
        if (maxWidth <= 0 || this.f_96547_.m_92895_(s) <= maxWidth) {
            return s;
        }
        return this.f_96547_.m_92834_(s, Math.max(0, maxWidth - this.f_96547_.m_92895_("..."))) + "...";
    }

    private static String rankName(int level) {
        return switch (level) {
            case 2 -> "Apprentice";
            case 3 -> "Journeyman";
            case 4 -> "Expert";
            case 5 -> "Master";
            default -> "Novice";
        };
    }

    private static String recruitName(String typeId) {
        EntityType type;
        ResourceLocation id = ResourceLocation.m_135820_((String)typeId);
        EntityType entityType = type = id == null ? null : (EntityType)ForgeRegistries.ENTITY_TYPES.getValue(id);
        if (type != null) {
            return type.m_20676_().getString();
        }
        return VillageScreen.prettyName(id == null ? typeId : id.m_135815_());
    }

    private static String jobTitle(String job) {
        return switch (job) {
            case "farm" -> "Farmer";
            case "butcher" -> "Butcher";
            case "armoursmith" -> "Armourer";
            case "weaponsmith" -> "Weaponsmith";
            case "mine" -> "Miner";
            default -> VillageScreen.prettyName(job);
        };
    }

    private static String prettyName(String type) {
        StringBuilder sb = new StringBuilder(type.length());
        boolean upper = true;
        for (char c : type.toCharArray()) {
            if (c == '_') {
                sb.append(' ');
                upper = true;
                continue;
            }
            sb.append(upper ? Character.toUpperCase(c) : c);
            upper = false;
        }
        return sb.toString();
    }

    private static String time(int seconds) {
        if (seconds < 0) {
            return "\u2014";
        }
        if (seconds < 60) {
            return seconds + "s";
        }
        int m = seconds / 60;
        int s = seconds % 60;
        return s == 0 ? m + "m" : m + "m " + s + "s";
    }

    private static ItemStack stackOf(String itemId) {
        Item item = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation(itemId));
        return item == null ? new ItemStack((ItemLike)Items.f_42406_) : new ItemStack((ItemLike)item);
    }

    private static ItemStack structureIcon(String type) {
        return new ItemStack((ItemLike)(switch (type) {
            case "town_hall" -> Items.f_42777_;
            case "house" -> Items.f_42647_;
            case "house upgrade" -> Items.f_42340_;
            case "farm" -> Items.f_42405_;
            case "butcher" -> Items.f_42485_;
            case "armoursmith" -> Items.f_42469_;
            case "weaponsmith" -> Items.f_42383_;
            case "mine" -> Items.f_42385_;
            case "barracks" -> Items.f_42740_;
            case "market" -> Items.f_42616_;
            default -> Items.f_41995_;
        }));
    }

    private static List<String> distinct(List<String> types) {
        ArrayList<String> out = new ArrayList<String>();
        for (String t : types) {
            if (out.contains(t)) continue;
            out.add(t);
        }
        return out;
    }

    private static int count(List<String> types, String type) {
        int n = 0;
        for (String t : types) {
            if (!t.equals(type)) continue;
            ++n;
        }
        return n;
    }

    public boolean m_7043_() {
        return false;
    }

    private static enum Tab {
        OVERVIEW("Overview"),
        RESOURCES("Resources"),
        TAXES("Taxes"),
        CONSTRUCTION("Construction"),
        POPULATION("Population"),
        ROSTER("Roster"),
        EMPLOYMENT("Employment"),
        DIPLOMACY("Diplomacy"),
        HIRING("Hiring");

        final String title;

        private Tab(String title) {
            this.title = title;
        }

        boolean memberOnly() {
            return this == DIPLOMACY || this == HIRING;
        }
    }

    private record RowHit(int x, int y, int w, int h, UUID id) {
    }
}

