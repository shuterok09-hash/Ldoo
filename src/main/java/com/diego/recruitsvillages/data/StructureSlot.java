/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.data;


import net.minecraft.core.UUIDUtil;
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
        tag.putIntArray("Id", UUIDUtil.uuidToIntArray(this.id));
        tag.putString("Type", this.type);
        tag.putInt("BuildProgress", this.buildProgress);
        tag.putBoolean("Built", this.built);
        tag.putBoolean("ConstructionPaid", this.constructionPaid);
        tag.putInt("LandCost", this.landCost);
        tag.putBoolean("Placed", this.placed);
        if (this.pendingSteps > 0) {
            tag.putInt("PendingSteps", this.pendingSteps);
        }
        if (this.hasPlacedPos()) {
            tag.putInt("PlacedX", this.placedX);
            tag.putInt("PlacedY", this.placedY);
            tag.putInt("PlacedZ", this.placedZ);
        }
        tag.putBoolean("WorkerAssigned", this.workerAssigned);
        if (this.workerEntityId != null) {
            tag.putIntArray("WorkerEntityId", UUIDUtil.uuidToIntArray(this.workerEntityId));
        }
        tag.putDouble("WorkerXp", this.workerXp);
        if (this.hasFacing()) {
            tag.putInt("Facing", this.facing);
        }
        if (this.hasVariant()) {
            tag.putInt("Variant", this.variant);
        }
        if (this.tier > 0) {
            tag.putInt("Tier", this.tier);
        }
        if (this.isUpgrading()) {
            tag.putInt("UpgradeProgress", this.upgradeProgress);
            tag.putBoolean("UpgradePaid", this.upgradePaid);
        }
        if (this.smithActive || this.smithTicks > 0) {
            tag.putInt("SmithTicks", this.smithTicks);
            tag.putInt("SmithStepTicks", this.smithStepTicks);
            tag.putBoolean("SmithActive", this.smithActive);
            tag.putString("SmithMaterial", this.smithMaterial);
            tag.putInt("SmithTier", this.smithTier);
            tag.putString("SmithFor", this.smithFor);
            if (this.smithRecipient != null) {
                tag.putIntArray("SmithRecipient", UUIDUtil.uuidToIntArray(this.smithRecipient));
            }
        }
        return tag;
    }

    public static StructureSlot fromNBT(CompoundTag tag) {
        StructureSlot slot = new StructureSlot(tag.getStringOr("Type", ""), tag.getIntOr("BuildProgress", 0), tag.getBooleanOr("Built", false));
        if (tag.getIntArray("Id").orElse(new int[0]).orElse(new int[0]).orElse(new int[0]).orElse(new int[0]).orElse(new int[0]).isPresent()) {
            slot.id = UUIDUtil.uuidFromIntArray(tag.getIntArray("Id").orElse(new int[4]));
        }
        slot.constructionPaid = tag.contains("ConstructionPaid") ? tag.getBooleanOr("ConstructionPaid", false) : slot.built;
        slot.landCost = tag.getIntOr("LandCost", 0);
        slot.placed = tag.getBooleanOr("Placed", false);
        slot.pendingSteps = tag.getIntOr("PendingSteps", 0);
        if (tag.contains("PlacedY")) {
            slot.placedX = tag.getIntOr("PlacedX", 0);
            slot.placedY = tag.getIntOr("PlacedY", 0);
            slot.placedZ = tag.getIntOr("PlacedZ", 0);
        }
        slot.workerAssigned = tag.getBooleanOr("WorkerAssigned", false);
        slot.workerEntityId = tag.getIntArray("WorkerEntityId").orElse(new int[0]).orElse(new int[0]).orElse(new int[0]).orElse(new int[0]).orElse(new int[0]).isPresent() ? UUIDUtil.uuidFromIntArray(tag.getIntArray("WorkerEntityId").orElse(new int[4])) : null;
        slot.workerXp = tag.getDoubleOr("WorkerXp", 0.0);
        slot.facing = tag.contains("Facing") ? tag.getIntOr("Facing", 0) : -1;
        slot.variant = tag.contains("Variant") ? tag.getIntOr("Variant", 0) : -1;
        slot.tier = tag.getIntOr("Tier", 0);
        slot.upgradeProgress = tag.contains("UpgradeProgress") ? tag.getIntOr("UpgradeProgress", 0) : -1;
        slot.upgradePaid = tag.getBooleanOr("UpgradePaid", false);
        slot.smithTicks = tag.getIntOr("SmithTicks", 0);
        slot.smithStepTicks = tag.getIntOr("SmithStepTicks", 0);
        slot.smithActive = tag.getBooleanOr("SmithActive", false);
        slot.smithMaterial = tag.contains("SmithMaterial") ? tag.getStringOr("SmithMaterial", "") : (slot.smithActive ? "minecraft:leather" : "");
        slot.smithTier = tag.getIntOr("SmithTier", 0);
        slot.smithFor = tag.getStringOr("SmithFor", "");
        slot.smithRecipient = tag.getIntArray("SmithRecipient").orElse(new int[0]).orElse(new int[0]).orElse(new int[0]).orElse(new int[0]).orElse(new int[0]).isPresent() ? UUIDUtil.uuidFromIntArray(tag.getIntArray("SmithRecipient").orElse(new int[4])) : null;
        return slot;
    }
}

