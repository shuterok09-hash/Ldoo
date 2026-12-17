/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.data;

import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;

public final class StructureSlot {
    private UUID id = UUID.randomUUID();
    private String type;
    private int buildProgress;
    private boolean built;
    private boolean constructionPaid;
    private int landCost;
    private boolean placed;
    private int pendingSteps;
    private int placedX;
    private int placedY = Integer.MIN_VALUE;
    private int placedZ;
    private boolean workerAssigned;
    @Nullable
    private UUID workerEntityId;
    private double workerXp;
    private int facing = -1;
    private int variant = -1;
    private int tier;
    private int upgradeProgress = -1;
    private boolean upgradePaid;
    private int smithTicks;
    private int smithStepTicks;
    private boolean smithActive;
    private String smithMaterial = "";
    private int smithTier;
    @Nullable
    private UUID smithRecipient;
    private String smithFor = "";

    public StructureSlot(String type, int buildProgress, boolean built) {
        this.type = type;
        this.buildProgress = buildProgress;
        this.built = built;
    }

    public static StructureSlot unbuilt(String type) {
        return new StructureSlot(type, 0, false);
    }

    public UUID getId() {
        return this.id;
    }

    public boolean isWorkerAssigned() {
        return this.workerAssigned;
    }

    public void setWorkerAssigned(boolean workerAssigned) {
        this.workerAssigned = workerAssigned;
        if (!workerAssigned) {
            this.workerEntityId = null;
        }
    }

    @Nullable
    public UUID getWorkerEntityId() {
        return this.workerEntityId;
    }

    public void setWorkerEntityId(@Nullable UUID workerEntityId) {
        this.workerEntityId = workerEntityId;
    }

    public int getWorkerXp() {
        return (int)Math.floor(this.workerXp);
    }

    public void setWorkerXp(double workerXp) {
        this.workerXp = Math.max(0.0, workerXp);
    }

    public void addWorkerXp(double amount) {
        this.setWorkerXp(this.workerXp + amount);
    }

    public String getType() {
        return this.type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public int getBuildProgress() {
        return this.buildProgress;
    }

    public void setBuildProgress(int buildProgress) {
        this.buildProgress = buildProgress;
    }

    public void addBuildProgress(int amount) {
        this.buildProgress += amount;
    }

    public boolean isBuilt() {
        return this.built;
    }

    public void setBuilt(boolean built) {
        this.built = built;
    }

    public boolean isConstructionPaid() {
        return this.constructionPaid;
    }

    public void setConstructionPaid(boolean constructionPaid) {
        this.constructionPaid = constructionPaid;
    }

    public int getLandCost() {
        return this.landCost;
    }

    public void setLandCost(int landCost) {
        this.landCost = Math.max(0, landCost);
    }

    public boolean isPlaced() {
        return this.placed;
    }

    public void setPlaced(boolean placed) {
        this.placed = placed;
    }

    public int getPendingSteps() {
        return this.pendingSteps;
    }

    public void addPendingStep(int cap) {
        if (this.pendingSteps < cap) {
            ++this.pendingSteps;
        }
    }

    public void clearPendingSteps() {
        this.pendingSteps = 0;
    }

    public boolean hasPlacedPos() {
        return this.placedY != Integer.MIN_VALUE;
    }

    public int getPlacedX() {
        return this.placedX;
    }

    public int getPlacedY() {
        return this.placedY;
    }

    public int getPlacedZ() {
        return this.placedZ;
    }

    public void setPlacedPos(int x, int y, int z) {
        this.placedX = x;
        this.placedY = y;
        this.placedZ = z;
    }

    public int getSmithTicks() {
        return this.smithTicks;
    }

    public void setSmithTicks(int smithTicks) {
        this.smithTicks = Math.max(0, smithTicks);
    }

    public int getSmithStepTicks() {
        return this.smithStepTicks;
    }

    public void setSmithStepTicks(int smithStepTicks) {
        this.smithStepTicks = Math.max(1, smithStepTicks);
    }

    public boolean isSmithActive() {
        return this.smithActive;
    }

    public void setSmithActive(boolean smithActive) {
        this.smithActive = smithActive;
    }

    public int getSmithTier() {
        return this.smithTier;
    }

    public void setSmithTier(int smithTier) {
        this.smithTier = smithTier;
    }

    @Nullable
    public UUID getSmithRecipient() {
        return this.smithRecipient;
    }

    public void setSmithRecipient(@Nullable UUID smithRecipient) {
        this.smithRecipient = smithRecipient;
    }

    public String getSmithFor() {
        return this.smithFor;
    }

    public void setSmithFor(String smithFor) {
        this.smithFor = smithFor == null ? "" : smithFor;
    }

    public String getSmithMaterial() {
        return this.smithMaterial;
    }

    public void setSmithMaterial(String smithMaterial) {
        this.smithMaterial = smithMaterial == null ? "" : smithMaterial;
    }

    public int getTier() {
        return this.tier;
    }

    public void setTier(int tier) {
        this.tier = Math.max(0, tier);
    }

    public boolean isUpgrading() {
        return this.upgradeProgress >= 0;
    }

    public int getUpgradeProgress() {
        return Math.max(0, this.upgradeProgress);
    }

    public void setUpgradeProgress(int progress) {
        this.upgradeProgress = progress;
    }

    public boolean isUpgradePaid() {
        return this.upgradePaid;
    }

    public void setUpgradePaid(boolean paid) {
        this.upgradePaid = paid;
    }

    public void scheduleUpgrade() {
        if (this.upgradeProgress < 0) {
            this.upgradeProgress = 0;
        }
    }

    public void completeUpgrade() {
        ++this.tier;
        this.upgradeProgress = -1;
        this.upgradePaid = false;
        this.placed = false;
    }

    public boolean hasVariant() {
        return this.variant >= 0;
    }

    public int getVariant() {
        return this.variant;
    }

    public void setVariant(int variant) {
        this.variant = variant;
    }

    public boolean hasFacing() {
        return this.facing >= 0;
    }

    public int getFacing() {
        return this.facing;
    }

    public void setFacing(int facing) {
        this.facing = facing;
    }

    public CompoundTag toNBT() {
        CompoundTag tag = new CompoundTag();
        tag.m_128362_("Id", this.id);
        tag.m_128359_("Type", this.type);
        tag.m_128405_("BuildProgress", this.buildProgress);
        tag.m_128379_("Built", this.built);
        tag.m_128379_("ConstructionPaid", this.constructionPaid);
        tag.m_128405_("LandCost", this.landCost);
        tag.m_128379_("Placed", this.placed);
        if (this.pendingSteps > 0) {
            tag.m_128405_("PendingSteps", this.pendingSteps);
        }
        if (this.hasPlacedPos()) {
            tag.m_128405_("PlacedX", this.placedX);
            tag.m_128405_("PlacedY", this.placedY);
            tag.m_128405_("PlacedZ", this.placedZ);
        }
        tag.m_128379_("WorkerAssigned", this.workerAssigned);
        if (this.workerEntityId != null) {
            tag.m_128362_("WorkerEntityId", this.workerEntityId);
        }
        tag.m_128347_("WorkerXp", this.workerXp);
        if (this.hasFacing()) {
            tag.m_128405_("Facing", this.facing);
        }
        if (this.hasVariant()) {
            tag.m_128405_("Variant", this.variant);
        }
        if (this.tier > 0) {
            tag.m_128405_("Tier", this.tier);
        }
        if (this.isUpgrading()) {
            tag.m_128405_("UpgradeProgress", this.upgradeProgress);
            tag.m_128379_("UpgradePaid", this.upgradePaid);
        }
        if (this.smithActive || this.smithTicks > 0) {
            tag.m_128405_("SmithTicks", this.smithTicks);
            tag.m_128405_("SmithStepTicks", this.smithStepTicks);
            tag.m_128379_("SmithActive", this.smithActive);
            tag.m_128359_("SmithMaterial", this.smithMaterial);
            tag.m_128405_("SmithTier", this.smithTier);
            tag.m_128359_("SmithFor", this.smithFor);
            if (this.smithRecipient != null) {
                tag.m_128362_("SmithRecipient", this.smithRecipient);
            }
        }
        return tag;
    }

    public static StructureSlot fromNBT(CompoundTag tag) {
        StructureSlot slot = new StructureSlot(tag.m_128461_("Type"), tag.m_128451_("BuildProgress"), tag.m_128471_("Built"));
        if (tag.m_128403_("Id")) {
            slot.id = tag.m_128342_("Id");
        }
        slot.constructionPaid = tag.m_128441_("ConstructionPaid") ? tag.m_128471_("ConstructionPaid") : slot.built;
        slot.landCost = tag.m_128451_("LandCost");
        slot.placed = tag.m_128471_("Placed");
        slot.pendingSteps = tag.m_128451_("PendingSteps");
        if (tag.m_128441_("PlacedY")) {
            slot.placedX = tag.m_128451_("PlacedX");
            slot.placedY = tag.m_128451_("PlacedY");
            slot.placedZ = tag.m_128451_("PlacedZ");
        }
        slot.workerAssigned = tag.m_128471_("WorkerAssigned");
        slot.workerEntityId = tag.m_128403_("WorkerEntityId") ? tag.m_128342_("WorkerEntityId") : null;
        slot.workerXp = tag.m_128459_("WorkerXp");
        slot.facing = tag.m_128441_("Facing") ? tag.m_128451_("Facing") : -1;
        slot.variant = tag.m_128441_("Variant") ? tag.m_128451_("Variant") : -1;
        slot.tier = tag.m_128451_("Tier");
        slot.upgradeProgress = tag.m_128441_("UpgradeProgress") ? tag.m_128451_("UpgradeProgress") : -1;
        slot.upgradePaid = tag.m_128471_("UpgradePaid");
        slot.smithTicks = tag.m_128451_("SmithTicks");
        slot.smithStepTicks = tag.m_128451_("SmithStepTicks");
        slot.smithActive = tag.m_128471_("SmithActive");
        slot.smithMaterial = tag.m_128441_("SmithMaterial") ? tag.m_128461_("SmithMaterial") : (slot.smithActive ? "minecraft:leather" : "");
        slot.smithTier = tag.m_128451_("SmithTier");
        slot.smithFor = tag.m_128461_("SmithFor");
        slot.smithRecipient = tag.m_128403_("SmithRecipient") ? tag.m_128342_("SmithRecipient") : null;
        return slot;
    }
}

