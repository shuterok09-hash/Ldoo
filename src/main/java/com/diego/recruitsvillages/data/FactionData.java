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
    private BlockPos centerPos = BlockPos.ZERO;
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
            entry.putString("Item", e.getKey());
            entry.putInt("Count", e.getValue().intValue());
            list.add((Object)entry);
        }
        return list;
    }

    private static void readStock(CompoundTag tag, String key, Map<String, Integer> into) {
        ListTag list = tag.getList(key, 10);
        for (int i = 0; i < list.size(); ++i) {
            CompoundTag entry = list.getCompound(i);
            int count = entry.getInt("Count");
            if (count <= 0) continue;
            into.put(entry.getString("Item"), count);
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
        tag.putUUID("Id", this.id);
        tag.putString("Name", this.name);
        tag.putString("StringID", this.stringID);
        tag.putString("TrimPattern", this.trimPattern);
        if (this.bannerData != null) {
            tag.put("Banner", (Tag)this.bannerData);
        }
        if (this.leaderRef != null) {
            tag.putUUID("LeaderRef", this.leaderRef);
        }
        if (this.capitalId != null) {
            tag.putUUID("CapitalId", this.capitalId);
        }
        if (this.ownerUuid != null) {
            tag.putUUID("OwnerUuid", this.ownerUuid);
        }
        if (this.ledgerPos != null) {
            tag.putInt("LedgerX", this.ledgerPos.getX());
            tag.putInt("LedgerY", this.ledgerPos.getY());
            tag.putInt("LedgerZ", this.ledgerPos.getZ());
        }
        tag.putInt("CenterX", this.centerPos.getX());
        tag.putInt("CenterY", this.centerPos.getY());
        tag.putInt("CenterZ", this.centerPos.getZ());
        tag.putInt("Civilians", this.civilianCount);
        ListTag bodies = new ListTag();
        for (Map.Entry<UUID, BlockPos> entry : this.civilianBodies.entrySet()) {
            CompoundTag compoundTag = new CompoundTag();
            compoundTag.putUUID("Id", entry.getKey());
            compoundTag.putInt("X", entry.getValue().getX());
            compoundTag.putInt("Y", entry.getValue().getY());
            compoundTag.putInt("Z", entry.getValue().getZ());
            bodies.add((Object)compoundTag);
        }
        tag.put("CivilianBodies", (Tag)bodies);
        ListTag rosterTag = new ListTag();
        for (RecruitUnit recruitUnit : this.roster) {
            rosterTag.add((Object)recruitUnit.toNBT());
        }
        tag.put("Roster", (Tag)rosterTag);
        tag.putInt("Emeralds", this.emeralds);
        tag.putInt("Food", this.food);
        tag.put("ArmourStock", (Tag)FactionData.writeStock(this.armourStock));
        tag.put("WeaponStock", (Tag)FactionData.writeStock(this.weaponStock));
        tag.put("SplitCycle", (Tag)FactionData.writeStock(this.splitCycle));
        ListTag listTag = new ListTag();
        for (Map.Entry<String, Integer> entry : this.pendingFood.entrySet()) {
            CompoundTag entry2 = new CompoundTag();
            entry2.putString("Item", entry.getKey());
            entry2.putInt("Count", entry.getValue().intValue());
            listTag.add((Object)entry2);
        }
        tag.put("PendingFood", (Tag)listTag);
        ListTag listTag2 = new ListTag();
        for (StructureSlot s : this.structures) {
            listTag2.add((Object)s.toNBT());
        }
        tag.put("Structures", (Tag)listTag2);
        tag.putInt("CivilianProgress", this.civilianProgress);
        tag.putInt("RecruitProgress", this.recruitProgress);
        tag.putInt("StructureProgress", this.structureProgress);
        tag.putInt("LevelUpProgress", this.levelUpProgress);
        tag.putBoolean("PlotPrepared", this.plotPrepared);
        tag.putBoolean("TerrainFit", this.terrainFit);
        tag.putInt("FoodStepProgress", this.foodStepProgress);
        tag.putInt("TaxStepProgress", this.taxStepProgress);
        tag.putInt("MineStepProgress", this.mineStepProgress);
        tag.putInt("SimStep", this.simStep);
        tag.putInt("PopulationStepProgress", this.populationStepProgress);
        tag.putInt("HouseLimit", this.houseLimit);
        tag.putInt("ConstructedBuildings", this.constructedBuildings);
        tag.putString("WarStage", this.warStage.name());
        return tag;
    }

    public static FactionData fromNBT(CompoundTag tag) {
        FactionData f = new FactionData(tag.getUUID("Id"), tag.getString("Name"));
        f.stringID = tag.getString("StringID");
        f.trimPattern = tag.getString("TrimPattern");
        if (tag.contains("Banner")) {
            f.bannerData = tag.getCompound("Banner");
        }
        if (tag.hasUUID("LeaderRef")) {
            f.leaderRef = tag.getUUID("LeaderRef");
        }
        if (tag.hasUUID("CapitalId")) {
            f.capitalId = tag.getUUID("CapitalId");
        }
        if (tag.hasUUID("OwnerUuid")) {
            f.ownerUuid = tag.getUUID("OwnerUuid");
        }
        if (tag.contains("LedgerX")) {
            f.ledgerPos = new BlockPos(tag.getInt("LedgerX"), tag.getInt("LedgerY"), tag.getInt("LedgerZ"));
        }
        f.centerPos = new BlockPos(tag.getInt("CenterX"), tag.getInt("CenterY"), tag.getInt("CenterZ"));
        f.civilianCount = tag.getInt("Civilians");
        ListTag savedBodies = tag.getList("CivilianBodies", 10);
        for (int i = 0; i < savedBodies.size(); ++i) {
            CompoundTag b = savedBodies.getCompound(i);
            if (!b.hasUUID("Id")) continue;
            f.civilianBodies.put(b.getUUID("Id"), new BlockPos(b.getInt("X"), b.getInt("Y"), b.getInt("Z")));
        }
        f.foodStepProgress = tag.getInt("FoodStepProgress");
        f.taxStepProgress = tag.getInt("TaxStepProgress");
        f.mineStepProgress = tag.getInt("MineStepProgress");
        f.simStep = tag.getInt("SimStep");
        f.populationStepProgress = tag.getInt("PopulationStepProgress");
        ListTag rosterTag = tag.getList("Roster", 10);
        for (int i = 0; i < rosterTag.size(); ++i) {
            f.roster.add(RecruitUnit.fromNBT(rosterTag.getCompound(i)));
        }
        f.emeralds = tag.getInt("Emeralds");
        f.food = tag.getInt("Food");
        FactionData.readStock(tag, "ArmourStock", f.armourStock);
        FactionData.readStock(tag, "WeaponStock", f.weaponStock);
        FactionData.readStock(tag, "SplitCycle", f.splitCycle);
        if (tag.contains("Leather")) {
            f.addLeather(tag.getInt("Leather"));
        }
        ListTag pendingTag = tag.getList("PendingFood", 10);
        for (int i = 0; i < pendingTag.size(); ++i) {
            CompoundTag entry = pendingTag.getCompound(i);
            f.addPendingFood(entry.getString("Item"), entry.getInt("Count"));
        }
        ListTag structTag = tag.getList("Structures", 10);
        for (int i = 0; i < structTag.size(); ++i) {
            f.structures.add(StructureSlot.fromNBT(structTag.getCompound(i)));
        }
        f.houseLimit = tag.contains("HouseLimit") ? tag.getInt("HouseLimit") : -1;
        f.constructedBuildings = tag.getInt("ConstructedBuildings");
        if (tag.contains("WarStage")) {
            try {
                f.warStage = WarStage.valueOf(tag.getString("WarStage"));
            }
            catch (IllegalArgumentException illegalArgumentException) {
                // empty catch block
            }
        }
        f.civilianProgress = tag.getInt("CivilianProgress");
        f.recruitProgress = tag.getInt("RecruitProgress");
        f.structureProgress = tag.getInt("StructureProgress");
        f.levelUpProgress = tag.getInt("LevelUpProgress");
        f.plotPrepared = tag.getBoolean("PlotPrepared");
        f.terrainFit = tag.getBoolean("TerrainFit");
        return f;
    }

    public static enum WarStage {
        GROWING,
        EXPANDING;

    }
}

