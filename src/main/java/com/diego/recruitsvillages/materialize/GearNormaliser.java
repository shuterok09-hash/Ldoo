/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.materialize;




import net.minecraft.world.item.component.CustomData;
import net.minecraft.core.component.DataComponents;
import net.neoforged.fml.common.EventBusSubscriber;
import com.diego.recruitsvillages.RecruitsVillages;
import com.diego.recruitsvillages.compat.EpicKnightsCompat;
import com.diego.recruitsvillages.compat.MusketCompat;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.LivingVillagesSavedData;
import com.diego.recruitsvillages.data.RecruitUnit;
import com.diego.recruitsvillages.materialize.ArmourTrim;
import com.diego.recruitsvillages.materialize.MaterializationManager;
import com.diego.recruitsvillages.materialize.RecruitGear;
import com.diego.recruitsvillages.materialize.Shields;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;

@EventBusSubscriber(modid="recruitsvillages")
public final class GearNormaliser {
    private static final Set<UUID> CORRECTING = new HashSet<UUID>();
    private static final String DECORATION_TAG = "ArmorDecoration";

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        LivingEntity livingEntity = event.getEntity();
        if (!(livingEntity instanceof AbstractRecruitEntity)) {
            return;
        }
        AbstractRecruitEntity recruit = (AbstractRecruitEntity)livingEntity;
        if (recruit.level().isClientSide()) {
            return;
        }
        if (recruit.getIsOwned()) {
            return;
        }
        if (CORRECTING.contains(recruit.getUUID())) {
            return;
        }
        UUID factionId = MaterializationManager.factionOf(recruit.getUUID());
        if (factionId == null) {
            return;
        }
        Level level = recruit.level();
        if (!(level instanceof ServerLevel)) {
            return;
        }
        ServerLevel level2 = (ServerLevel)level;
        FactionData faction = LivingVillagesSavedData.get(level2).getFaction(factionId);
        if (faction == null) {
            return;
        }
        RecruitUnit unit = MaterializationManager.unitOf(faction, recruit.getUUID());
        if (unit == null) {
            return;
        }
        CORRECTING.add(recruit.getUUID());
        try {
            GearNormaliser.correct(recruit, unit, faction, event.getSlot());
        }
        catch (Exception e) {
            RecruitsVillages.LOGGER.warn("Could not correct kit for a soldier of '{}'", (Object)faction.getName(), (Object)e);
        }
        finally {
            CORRECTING.remove(recruit.getUUID());
        }
    }

    private static void correct(AbstractRecruitEntity recruit, RecruitUnit unit, FactionData faction, EquipmentSlot slot) {
        if (slot == EquipmentSlot.OFFHAND) {
            ItemStack held = recruit.getItemBySlot(EquipmentSlot.OFFHAND);
            if (held.getItem() instanceof ShieldItem && ((Boolean)RecruitsVillagesConfig.SHIELD_REPAINT_ON_PICKUP.get()).booleanValue()) {
                Shields.paint(held, faction);
            }
            return;
        }
        if (slot == EquipmentSlot.MAINHAND) {
            MusketCompat.ensureArmed(recruit, unit.getType());
            return;
        }
        if (!slot.isArmor()) {
            return;
        }
        if (!EpicKnightsCompat.installed() || !((Boolean)RecruitsVillagesConfig.EK_NORMALISE_LOOT.get()).booleanValue()) {
            Level level;
            ItemStack piece = recruit.getItemBySlot(slot);
            if (!piece.isEmpty() && (level = recruit.level()) instanceof ServerLevel) {
                ServerLevel server = (ServerLevel)level;
                ArmourTrim.apply(server, faction, piece);
                recruit.setItemSlot(slot, piece);
            }
            return;
        }
        ItemStack worn = recruit.getItemBySlot(slot);
        ItemStack owed = RecruitGear.owedArmour(unit, slot);
        if (worn.isEmpty() && owed.isEmpty()) {
            return;
        }
        if (GearNormaliser.sameKit(worn, owed)) {
            return;
        }
        if (!worn.isEmpty()) {
            GearNormaliser.stow(recruit, worn.copy());
        }
        recruit.setItemSlot(slot, owed);
        if (!owed.isEmpty()) {
            recruit.setDropChance(slot, 0.0f);
        }
    }

    private static void stow(AbstractRecruitEntity recruit, ItemStack stack) {
        ItemStack leftover = recruit.getInventory().addItem(stack);
        if (!leftover.isEmpty()) {
            recruit.spawnAtLocation((ServerLevel)recruit.level(), leftover);
        }
        recruit.onInventoryChanged();
    }

    private static boolean sameKit(ItemStack worn, ItemStack owed) {
        if (worn.getItem() != owed.getItem()) {
            return false;
        }
        boolean wornDecorated = worn.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().contains(DECORATION_TAG);
        boolean owedDecorated = owed.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().contains(DECORATION_TAG);
        return wornDecorated == owedDecorated;
    }

    private GearNormaliser() {
    }
}

