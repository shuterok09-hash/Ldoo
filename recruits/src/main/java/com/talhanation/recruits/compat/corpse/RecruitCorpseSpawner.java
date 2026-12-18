package com.talhanation.recruits.compat.corpse;

import com.talhanation.recruits.Main;
import com.talhanation.recruits.entities.AbstractInventoryEntity;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import de.maxhenkel.corpse.corelib.death.Death;
import de.maxhenkel.corpse.entities.CorpseEntity;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.EnumMap;
import java.util.UUID;

public final class RecruitCorpseSpawner {

    private static final int HEAD_SLOT = 0;
    private static final int CHEST_SLOT = 1;
    private static final int LEGS_SLOT = 2;
    private static final int FEET_SLOT = 3;
    private static final int OFFHAND_SLOT = 4;
    private static final int MAINHAND_SLOT = 5;

    private static final int[] MAIN_INVENTORY_SLOTS = {MAINHAND_SLOT, 6, 7, 8, 9, 10, 11, 12, 13, 14};
    private static final int[] ARMOR_SLOTS = {FEET_SLOT, LEGS_SLOT, CHEST_SLOT, HEAD_SLOT};

    private RecruitCorpseSpawner() {
    }

    public static boolean spawnCorpse(AbstractInventoryEntity recruit) {
        if (!(recruit instanceof AbstractRecruitEntity recruitEntity)) {
            return false;
        }
        if (!(recruit.level() instanceof ServerLevel level)) {
            return false;
        }

        try {
            Death death = createDeath(recruitEntity);
            CorpseEntity corpse = new CorpseEntity(level);
            corpse.setDeath(death);
            corpse.setPlayerUuid(death.getPlayerUUID());
            corpse.setCorpseName(death.getPlayerName());
            corpse.setEquipment(death.getEquipment());
            corpse.setCorpseModel(death.getModel());
            corpse.setPos(death.getPosX(), Math.max(death.getPosY(), level.getMinY()), death.getPosZ());
            corpse.setYRot(recruitEntity.getYRot());

            level.addFreshEntity(corpse);
            return true;
        } catch (Exception e) {
            Main.LOGGER.warn("Was not able to spawn recruit corpse for {}", recruit.getName().getString(), e);
            return false;
        }
    }

    private static Death createDeath(AbstractRecruitEntity recruit) {
        NonNullList<ItemStack> mainInventory = NonNullList.withSize(36, ItemStack.EMPTY);
        for (int index = 0; index < MAIN_INVENTORY_SLOTS.length; index++) {
            mainInventory.set(index, recruit.getInventory().getItem(MAIN_INVENTORY_SLOTS[index]).copy());
        }

        NonNullList<ItemStack> armorInventory = NonNullList.withSize(4, ItemStack.EMPTY);
        for (int index = 0; index < ARMOR_SLOTS.length; index++) {
            armorInventory.set(index, recruit.getInventory().getItem(ARMOR_SLOTS[index]).copy());
        }

        NonNullList<ItemStack> offHandInventory = NonNullList.withSize(1, ItemStack.EMPTY);
        offHandInventory.set(0, recruit.getInventory().getItem(OFFHAND_SLOT).copy());

        EnumMap<EquipmentSlot, ItemStack> equipment = new EnumMap<>(EquipmentSlot.class);
        equipment.put(EquipmentSlot.MAINHAND, recruit.getInventory().getItem(MAINHAND_SLOT).copy());
        equipment.put(EquipmentSlot.OFFHAND, recruit.getInventory().getItem(OFFHAND_SLOT).copy());
        equipment.put(EquipmentSlot.FEET, recruit.getInventory().getItem(FEET_SLOT).copy());
        equipment.put(EquipmentSlot.LEGS, recruit.getInventory().getItem(LEGS_SLOT).copy());
        equipment.put(EquipmentSlot.CHEST, recruit.getInventory().getItem(CHEST_SLOT).copy());
        equipment.put(EquipmentSlot.HEAD, recruit.getInventory().getItem(HEAD_SLOT).copy());

        return new Death.Builder(RecruitCorpseAppearance.encode(recruit, selectPoseType(recruit)), UUID.randomUUID())
                .playerName(recruit.getName().getString())
                .mainInventory(mainInventory)
                .armorInventory(armorInventory)
                .offHandInventory(offHandInventory)
                .equipment(equipment)
                .timestamp(System.currentTimeMillis())
                .experience(6)
                .posX(recruit.getX())
                .posY(recruit.getY())
                .posZ(recruit.getZ())
                .dimension(recruit.level().dimension().identifier().toString())
                .model(RecruitCorpseAppearance.FULL_PLAYER_MODEL)
                .build();
    }

    private static byte selectPoseType(AbstractRecruitEntity recruit) {
        int roll = recruit.getRandom().nextInt(100);
        if (roll < 40) {
            return 0;
        }
        return (byte) (roll < 70 ? 1 : 2);
    }
}
