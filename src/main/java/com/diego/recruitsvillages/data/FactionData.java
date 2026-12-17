/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.data;

import com.diego.recruitsvillages.data.RecruitUnit;
import com.diego.recruitsvillages.data.StructureSlot;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

public final class FactionData {
    private final UUID id;
    private String name;
    private String stringID = "";
    private String trimPattern = "";
    @Nullable
    private CompoundTag bannerData;
    @Nullable
    private UUID leaderRef;
    @Nullable
    private UUID capitalId;
    @Nullable
    private UUID ownerUuid;
    @Nullable
    private BlockPos ledgerPos;
    private BlockPos centerPos = BlockPos.f_121853_;
    private int civilianCount;
    private final Map<UUID, BlockPos> civilianBodies = new LinkedHashMap<UUID, BlockPos>();
    private final List<RecruitUnit> roster = new ArrayList<RecruitUnit>();
    private int emeralds;
    private int food;
    private final Map<String, Integer> armourStock = new LinkedHashMap<String, Integer>();
    private final Map<String, Integer> weaponStock = new LinkedHashMap<String, Integer>();
    private final Map<String, Integer> splitCycle = new LinkedHashMap<String, Integer>();
    private final Map<String, Integer> pendingFood = new LinkedHashMap<String, Integer>();
    private final List<StructureSlot> structures = new ArrayList<StructureSlot>();
    private int civilianProgress;
    private int recruitProgress;
    private int structureProgress;
    private int levelUpProgress;
    private boolean plotPrepared;
    private boolean terrainFit;
    private int foodStepProgress;
    private int taxStepProgress;
    private int mineStepProgress;
    private int simStep;
    private int populationStepProgress;
    private int houseLimit = -1;
    private int constructedBuildings;
    private WarStage warStage = WarStage.EXPANDING;
    public static final String LEATHER = "minecraft:leather";

    public FactionData(UUID id, String name) {
        this.id = id;
        this.name = name;
    }

    public static FactionData create(String name) {
        return new FactionData(UUID.randomUUID(), name);
    }

    public UUID getId() {
        return this.id;
    }

    public String getName() {
        return this.name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getStringID() {
        return this.stringID;
    }

    public String getTrimPattern() {
        return this.trimPattern;
    }

    public void setTrimPattern(String trimPattern) {
        this.trimPattern = trimPattern;
    }

    public void setStringID(String stringID) {
        this.stringID = stringID == null ? "" : stringID;
    }

    @Nullable
    public CompoundTag getBannerData() {
        return this.bannerData;
    }

    public void setBannerData(@Nullable CompoundTag bannerData) {
        this.bannerData = bannerData;
    }

    @Nullable
    public UUID getLeaderRef() {
        return this.leaderRef;
    }

    public void setLeaderRef(@Nullable UUID leaderRef) {
        this.leaderRef = leaderRef;
    }

    @Nullable
    public UUID getCapitalId() {
        return this.capitalId;
    }

    public void setCapitalId(@Nullable UUID capitalId) {
        this.capitalId = capitalId;
    }

    public boolean isCapital() {
        return this.capitalId == null;
    }

    public UUID getFactionId() {
        return this.capitalId != null ? this.capitalId : this.id;
    }

    public BlockPos getCenterPos() {
        return this.centerPos;
    }

    public void setCenterPos(BlockPos centerPos) {
        this.centerPos = centerPos;
    }

    @Nullable
    public UUID getOwnerUuid() {
        return this.ownerUuid;
    }

    public void setOwnerUuid(@Nullable UUID ownerUuid) {
        this.ownerUuid = ownerUuid;
    }

    public boolean isPlayerFaction() {
        return this.ownerUuid != null;
    }

    @Nullable
    public BlockPos getLedgerPos() {
        return this.ledgerPos;
    }

    public void setLedgerPos(@Nullable BlockPos ledgerPos) {
        this.ledgerPos = ledgerPos;
    }

    public Map<UUID, BlockPos> getCivilianBodies() {
        return this.civilianBodies;
    }

    public void recordCivilianBody(UUID entityId, BlockPos at) {
        this.civilianBodies.put(entityId, at);
    }

    public void forgetCivilianBody(UUID entityId) {
        this.civilianBodies.remove(entityId);
    }

    public int getCivilianCount() {
        return this.civilianCount;
    }

    public void setCivilianCount(int civilianCount) {
        this.civilianCount = Math.max(0, civilianCount);
    }

    public void addCivilians(int amount) {
        this.setCivilianCount(this.civilianCount + amount);
    }

    public List<RecruitUnit> getRoster() {
        return this.roster;
    }

    public int getRecruitCount() {
        return this.roster.size();
    }

    @Nullable
    public RecruitUnit getLeaderUnit() {
        if (this.leaderRef == null) {
            return null;
        }
        for (RecruitUnit u : this.roster) {
            if (!u.getId().equals(this.leaderRef)) continue;
            return u;
        }
        return null;
    }

    public int getEmeralds() {
        return this.emeralds;
    }

    public void setEmeralds(int emeralds) {
        this.emeralds = emeralds;
    }

    public int getFood() {
        return this.food;
    }

    public void setFood(int food) {
        this.food = Math.max(0, food);
    }

    public int getLeather() {
        return this.getArmourStock(LEATHER);
    }

    public void setLeather(int amount) {
        this.setArmourStock(LEATHER, amount);
    }

    public void addLeather(int amount) {
        this.setArmourStock(LEATHER, this.getLeather() + amount);
    }

    public int getArmourStock(String material) {
        return this.armourStock.getOrDefault(material, 0);
    }

    public int getWeaponStock(String material) {
        return this.weaponStock.getOrDefault(material, 0);
    }

    public int getMaterial(String material) {
        return this.getArmourStock(material) + this.getWeaponStock(material);
    }

    public void setArmourStock(String material, int amount) {
        FactionData.put(this.armourStock, material, amount);
    }

    public void setWeaponStock(String material, int amount) {
        FactionData.put(this.weaponStock, material, amount);
    }

    public Set<String> materialsHeld() {
        LinkedHashSet<String> all = new LinkedHashSet<String>(this.armourStock.keySet());
        all.addAll(this.weaponStock.keySet());
        return all;
    }

    public int getSplitCycle(String material) {
        return this.splitCycle.getOrDefault(material, 0);
    }

    public void setSplitCycle(String material, int value) {
        FactionData.put(this.splitCycle, material, value);
    }

    private static void put(Map<String, Integer> map, String key, int value) {
        if (value <= 0) {
            map.remove(key);
        } else {
            map.put(key, value);
        }
    }

    private static ListTag writeStock(Map<String, Integer> stock) {
        ListTag list = new ListTag();
        for (Map.Entry<String, Integer> e : stock.entrySet()) {
            CompoundTag entry = new CompoundTag();
            entry.m_128359_("Item", e.getKey());
            entry.m_128405_("Count", e.getValue().intValue());
            list.add((Object)entry);
        }
        return list;
    }

    private static void readStock(CompoundTag tag, String key, Map<String, Integer> into) {
        ListTag list = tag.m_128437_(key, 10);
        for (int i = 0; i < list.size(); ++i) {
            CompoundTag entry = list.m_128728_(i);
            int count = entry.m_128451_("Count");
            if (count <= 0) continue;
            into.put(entry.m_128461_("Item"), count);
        }
    }

    public Map<String, Integer> getPendingFood() {
        return this.pendingFood;
    }

    public void addPendingFood(String itemId, int count) {
        if (count > 0) {
            this.pendingFood.merge(itemId, count, Integer::sum);
        }
    }

    public List<StructureSlot> getStructures() {
        return this.structures;
    }

    public int getCivilianProgress() {
        return this.civilianProgress;
    }

    public void setCivilianProgress(int v) {
        this.civilianProgress = v;
    }

    public int getRecruitProgress() {
        return this.recruitProgress;
    }

    public void setRecruitProgress(int v) {
        this.recruitProgress = v;
    }

    public int getStructureProgress() {
        return this.structureProgress;
    }

    public void setStructureProgress(int v) {
        this.structureProgress = v;
    }

    public int getLevelUpProgress() {
        return this.levelUpProgress;
    }

    public void setLevelUpProgress(int v) {
        this.levelUpProgress = v;
    }

    public boolean isPlotPrepared() {
        return this.plotPrepared;
    }

    public void setPlotPrepared(boolean plotPrepared) {
        this.plotPrepared = plotPrepared;
    }

    public boolean isTerrainFit() {
        return this.terrainFit;
    }

    public void setTerrainFit(boolean terrainFit) {
        this.terrainFit = terrainFit;
    }

    public int getFoodStepProgress() {
        return this.foodStepProgress;
    }

    public void setFoodStepProgress(int foodStepProgress) {
        this.foodStepProgress = Math.max(0, foodStepProgress);
    }

    public int getTaxStepProgress() {
        return this.taxStepProgress;
    }

    public void setTaxStepProgress(int taxStepProgress) {
        this.taxStepProgress = Math.max(0, taxStepProgress);
    }

    public int getMineStepProgress() {
        return this.mineStepProgress;
    }

    public void setMineStepProgress(int mineStepProgress) {
        this.mineStepProgress = Math.max(0, mineStepProgress);
    }

    public int getSimStep() {
        return this.simStep;
    }

    public void advanceSimStep() {
        this.simStep = (this.simStep + 1) % 1000000;
    }

    public int getPopulationStepProgress() {
        return this.populationStepProgress;
    }

    public void setPopulationStepProgress(int v) {
        this.populationStepProgress = Math.max(0, v);
    }

    public int getHouseLimit() {
        return this.houseLimit;
    }

    public void setHouseLimit(int houseLimit) {
        this.houseLimit = houseLimit;
    }

    public int getConstructedBuildings() {
        return this.constructedBuildings;
    }

    public void setConstructedBuildings(int constructedBuildings) {
        this.constructedBuildings = Math.max(0, constructedBuildings);
    }

    public void addConstructedBuilding() {
        ++this.constructedBuildings;
    }

    public WarStage getWarStage() {
        return this.warStage;
    }

    public void setWarStage(WarStage warStage) {
        this.warStage = warStage == null ? WarStage.EXPANDING : warStage;
    }

    public CompoundTag toNBT() {
        CompoundTag tag = new CompoundTag();
        tag.m_128362_("Id", this.id);
        tag.m_128359_("Name", this.name);
        tag.m_128359_("StringID", this.stringID);
        tag.m_128359_("TrimPattern", this.trimPattern);
        if (this.bannerData != null) {
            tag.m_128365_("Banner", (Tag)this.bannerData);
        }
        if (this.leaderRef != null) {
            tag.m_128362_("LeaderRef", this.leaderRef);
        }
        if (this.capitalId != null) {
            tag.m_128362_("CapitalId", this.capitalId);
        }
        if (this.ownerUuid != null) {
            tag.m_128362_("OwnerUuid", this.ownerUuid);
        }
        if (this.ledgerPos != null) {
            tag.m_128405_("LedgerX", this.ledgerPos.m_123341_());
            tag.m_128405_("LedgerY", this.ledgerPos.m_123342_());
            tag.m_128405_("LedgerZ", this.ledgerPos.m_123343_());
        }
        tag.m_128405_("CenterX", this.centerPos.m_123341_());
        tag.m_128405_("CenterY", this.centerPos.m_123342_());
        tag.m_128405_("CenterZ", this.centerPos.m_123343_());
        tag.m_128405_("Civilians", this.civilianCount);
        ListTag bodies = new ListTag();
        for (Map.Entry<UUID, BlockPos> entry : this.civilianBodies.entrySet()) {
            CompoundTag compoundTag = new CompoundTag();
            compoundTag.m_128362_("Id", entry.getKey());
            compoundTag.m_128405_("X", entry.getValue().m_123341_());
            compoundTag.m_128405_("Y", entry.getValue().m_123342_());
            compoundTag.m_128405_("Z", entry.getValue().m_123343_());
            bodies.add((Object)compoundTag);
        }
        tag.m_128365_("CivilianBodies", (Tag)bodies);
        ListTag rosterTag = new ListTag();
        for (RecruitUnit recruitUnit : this.roster) {
            rosterTag.add((Object)recruitUnit.toNBT());
        }
        tag.m_128365_("Roster", (Tag)rosterTag);
        tag.m_128405_("Emeralds", this.emeralds);
        tag.m_128405_("Food", this.food);
        tag.m_128365_("ArmourStock", (Tag)FactionData.writeStock(this.armourStock));
        tag.m_128365_("WeaponStock", (Tag)FactionData.writeStock(this.weaponStock));
        tag.m_128365_("SplitCycle", (Tag)FactionData.writeStock(this.splitCycle));
        ListTag listTag = new ListTag();
        for (Map.Entry<String, Integer> entry : this.pendingFood.entrySet()) {
            CompoundTag entry2 = new CompoundTag();
            entry2.m_128359_("Item", entry.getKey());
            entry2.m_128405_("Count", entry.getValue().intValue());
            listTag.add((Object)entry2);
        }
        tag.m_128365_("PendingFood", (Tag)listTag);
        ListTag listTag2 = new ListTag();
        for (StructureSlot s : this.structures) {
            listTag2.add((Object)s.toNBT());
        }
        tag.m_128365_("Structures", (Tag)listTag2);
        tag.m_128405_("CivilianProgress", this.civilianProgress);
        tag.m_128405_("RecruitProgress", this.recruitProgress);
        tag.m_128405_("StructureProgress", this.structureProgress);
        tag.m_128405_("LevelUpProgress", this.levelUpProgress);
        tag.m_128379_("PlotPrepared", this.plotPrepared);
        tag.m_128379_("TerrainFit", this.terrainFit);
        tag.m_128405_("FoodStepProgress", this.foodStepProgress);
        tag.m_128405_("TaxStepProgress", this.taxStepProgress);
        tag.m_128405_("MineStepProgress", this.mineStepProgress);
        tag.m_128405_("SimStep", this.simStep);
        tag.m_128405_("PopulationStepProgress", this.populationStepProgress);
        tag.m_128405_("HouseLimit", this.houseLimit);
        tag.m_128405_("ConstructedBuildings", this.constructedBuildings);
        tag.m_128359_("WarStage", this.warStage.name());
        return tag;
    }

    public static FactionData fromNBT(CompoundTag tag) {
        FactionData f = new FactionData(tag.m_128342_("Id"), tag.m_128461_("Name"));
        f.stringID = tag.m_128461_("StringID");
        f.trimPattern = tag.m_128461_("TrimPattern");
        if (tag.m_128441_("Banner")) {
            f.bannerData = tag.m_128469_("Banner");
        }
        if (tag.m_128403_("LeaderRef")) {
            f.leaderRef = tag.m_128342_("LeaderRef");
        }
        if (tag.m_128403_("CapitalId")) {
            f.capitalId = tag.m_128342_("CapitalId");
        }
        if (tag.m_128403_("OwnerUuid")) {
            f.ownerUuid = tag.m_128342_("OwnerUuid");
        }
        if (tag.m_128441_("LedgerX")) {
            f.ledgerPos = new BlockPos(tag.m_128451_("LedgerX"), tag.m_128451_("LedgerY"), tag.m_128451_("LedgerZ"));
        }
        f.centerPos = new BlockPos(tag.m_128451_("CenterX"), tag.m_128451_("CenterY"), tag.m_128451_("CenterZ"));
        f.civilianCount = tag.m_128451_("Civilians");
        ListTag savedBodies = tag.m_128437_("CivilianBodies", 10);
        for (int i = 0; i < savedBodies.size(); ++i) {
            CompoundTag b = savedBodies.m_128728_(i);
            if (!b.m_128403_("Id")) continue;
            f.civilianBodies.put(b.m_128342_("Id"), new BlockPos(b.m_128451_("X"), b.m_128451_("Y"), b.m_128451_("Z")));
        }
        f.foodStepProgress = tag.m_128451_("FoodStepProgress");
        f.taxStepProgress = tag.m_128451_("TaxStepProgress");
        f.mineStepProgress = tag.m_128451_("MineStepProgress");
        f.simStep = tag.m_128451_("SimStep");
        f.populationStepProgress = tag.m_128451_("PopulationStepProgress");
        ListTag rosterTag = tag.m_128437_("Roster", 10);
        for (int i = 0; i < rosterTag.size(); ++i) {
            f.roster.add(RecruitUnit.fromNBT(rosterTag.m_128728_(i)));
        }
        f.emeralds = tag.m_128451_("Emeralds");
        f.food = tag.m_128451_("Food");
        FactionData.readStock(tag, "ArmourStock", f.armourStock);
        FactionData.readStock(tag, "WeaponStock", f.weaponStock);
        FactionData.readStock(tag, "SplitCycle", f.splitCycle);
        if (tag.m_128441_("Leather")) {
            f.addLeather(tag.m_128451_("Leather"));
        }
        ListTag pendingTag = tag.m_128437_("PendingFood", 10);
        for (int i = 0; i < pendingTag.size(); ++i) {
            CompoundTag entry = pendingTag.m_128728_(i);
            f.addPendingFood(entry.m_128461_("Item"), entry.m_128451_("Count"));
        }
        ListTag structTag = tag.m_128437_("Structures", 10);
        for (int i = 0; i < structTag.size(); ++i) {
            f.structures.add(StructureSlot.fromNBT(structTag.m_128728_(i)));
        }
        f.houseLimit = tag.m_128441_("HouseLimit") ? tag.m_128451_("HouseLimit") : -1;
        f.constructedBuildings = tag.m_128451_("ConstructedBuildings");
        if (tag.m_128441_("WarStage")) {
            try {
                f.warStage = WarStage.valueOf(tag.m_128461_("WarStage"));
            }
            catch (IllegalArgumentException illegalArgumentException) {
                // empty catch block
            }
        }
        f.civilianProgress = tag.m_128451_("CivilianProgress");
        f.recruitProgress = tag.m_128451_("RecruitProgress");
        f.structureProgress = tag.m_128451_("StructureProgress");
        f.levelUpProgress = tag.m_128451_("LevelUpProgress");
        f.plotPrepared = tag.m_128471_("PlotPrepared");
        f.terrainFit = tag.m_128471_("TerrainFit");
        return f;
    }

    public static enum WarStage {
        GROWING,
        EXPANDING;

    }
}

