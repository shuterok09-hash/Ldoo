/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.data;

import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

public final class RecruitUnit {
    public static final int ROLE_SOLDIER = 0;
    public static final int ROLE_LEADER = 1;
    public static final int ROLE_GUARD = 2;
    private final UUID id;
    private String type;
    private int level;
    private int armourTier;
    private int weaponTier;
    @Nullable
    private CompoundTag inventoryTag;
    private int role = 0;
    private int party = -1;
    private int xp;
    @Nullable
    private UUID bodyId;
    @Nullable
    private BlockPos bodyPos;

    public RecruitUnit(UUID id, String type, int level, int armourTier, int weaponTier) {
        this.id = id;
        this.type = type;
        this.level = level;
        this.armourTier = armourTier;
        this.weaponTier = weaponTier;
    }

    public static RecruitUnit create(String type, int level, int armourTier, int weaponTier) {
        return new RecruitUnit(UUID.randomUUID(), type, level, armourTier, weaponTier);
    }

    public UUID getId() {
        return this.id;
    }

    @Nullable
    public UUID getBodyId() {
        return this.bodyId;
    }

    @Nullable
    public BlockPos getBodyPos() {
        return this.bodyPos;
    }

    public void setBody(UUID bodyId, BlockPos at) {
        this.bodyId = bodyId;
        this.bodyPos = at;
    }

    public void noteBodyAt(BlockPos at) {
        if (this.bodyId != null) {
            this.bodyPos = at;
        }
    }

    public void clearBody() {
        this.bodyId = null;
        this.bodyPos = null;
    }

    public String getType() {
        return this.type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public int getLevel() {
        return this.level;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public int getXp() {
        return this.xp;
    }

    public void setXp(int xp) {
        this.xp = Math.max(0, xp);
    }

    public void addXp(int amount) {
        this.setXp(this.xp + amount);
    }

    public int getArmourTier() {
        return this.armourTier;
    }

    public void setArmourTier(int armourTier) {
        this.armourTier = Math.max(0, Math.min(4, armourTier));
    }

    public int getWeaponTier() {
        return this.weaponTier;
    }

    public void setWeaponTier(int weaponTier) {
        this.weaponTier = Math.max(1, Math.min(5, weaponTier));
    }

    @Nullable
    public CompoundTag getInventoryTag() {
        return this.inventoryTag;
    }

    public void setInventoryTag(@Nullable CompoundTag inventoryTag) {
        this.inventoryTag = inventoryTag;
    }

    public int getRole() {
        return this.role;
    }

    public void setRole(int role) {
        this.role = role;
    }

    public boolean isPartyHead() {
        return this.role == 1 || this.role == 2;
    }

    public int getParty() {
        return this.party;
    }

    public void setParty(int party) {
        this.party = party;
    }

    public boolean hasParty() {
        return this.party >= 0;
    }

    public CompoundTag toNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Id", this.id);
        tag.putString("Type", this.type);
        tag.putInt("Level", this.level);
        tag.putInt("ArmourTier", this.armourTier);
        tag.putInt("WeaponTier", this.weaponTier);
        if (this.inventoryTag != null) {
            tag.put("Inventory", (Tag)this.inventoryTag);
        }
        tag.putInt("Role", this.role);
        tag.putInt("Party", this.party);
        tag.putInt("Xp", this.xp);
        if (this.bodyId != null) {
            tag.putUUID("BodyId", this.bodyId);
            if (this.bodyPos != null) {
                tag.putInt("BodyX", this.bodyPos.getX());
                tag.putInt("BodyY", this.bodyPos.getY());
                tag.putInt("BodyZ", this.bodyPos.getZ());
            }
        }
        return tag;
    }

    public static RecruitUnit fromNBT(CompoundTag tag) {
        RecruitUnit unit;
        UUID id = tag.hasUUID("Id") ? tag.getUUID("Id") : UUID.randomUUID();
        String type = tag.getString("Type");
        int level = tag.getInt("Level");
        if (!tag.contains("ArmourTier")) {
            int old = tag.getInt("GearTier");
            unit = new RecruitUnit(id, type, level, Math.min(4, old), Math.max(1, Math.min(5, old)));
        } else {
            unit = new RecruitUnit(id, type, level, tag.getInt("ArmourTier"), tag.getInt("WeaponTier"));
        }
        if (tag.contains("Inventory")) {
            unit.inventoryTag = tag.getCompound("Inventory");
        }
        unit.role = tag.getInt("Role");
        unit.party = tag.contains("Party") ? tag.getInt("Party") : -1;
        unit.xp = tag.getInt("Xp");
        if (tag.hasUUID("BodyId")) {
            unit.bodyId = tag.getUUID("BodyId");
            if (tag.contains("BodyX")) {
                unit.bodyPos = new BlockPos(tag.getInt("BodyX"), tag.getInt("BodyY"), tag.getInt("BodyZ"));
            }
        }
        return unit;
    }
}

