/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.materialize;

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
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="recruitsvillages")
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
        if (recruit.m_9236_().f_46443_) {
            return;
        }
        if (recruit.getIsOwned()) {
            return;
        }
        if (CORRECTING.contains(recruit.m_20148_())) {
            return;
        }
        UUID factionId = MaterializationManager.factionOf(recruit.m_20148_());
        if (factionId == null) {
            return;
        }
        Level level = recruit.m_9236_();
        if (!(level instanceof ServerLevel)) {
            return;
        }
        ServerLevel level2 = (ServerLevel)level;
        FactionData faction = LivingVillagesSavedData.get(level2).getFaction(factionId);
        if (faction == null) {
            return;
        }
        RecruitUnit unit = MaterializationManager.unitOf(faction, recruit.m_20148_());
        if (unit == null) {
            return;
        }
        CORRECTING.add(recruit.m_20148_());
        try {
            GearNormaliser.correct(recruit, unit, faction, event.getSlot());
        }
        catch (Exception e) {
            RecruitsVillages.LOGGER.warn("Could not correct kit for a soldier of '{}'", (Object)faction.getName(), (Object)e);
        }
        finally {
            CORRECTING.remove(recruit.m_20148_());
        }
    }

    private static void correct(AbstractRecruitEntity recruit, RecruitUnit unit, FactionData faction, EquipmentSlot slot) {
        if (slot == EquipmentSlot.OFFHAND) {
            ItemStack held = recruit.m_6844_(EquipmentSlot.OFFHAND);
            if (held.m_41720_() instanceof ShieldItem && ((Boolean)RecruitsVillagesConfig.SHIELD_REPAINT_ON_PICKUP.get()).booleanValue()) {
                Shields.paint(held, faction);
            }
            return;
        }
        if (slot == EquipmentSlot.MAINHAND) {
            MusketCompat.ensureArmed(recruit, unit.getType());
            return;
        }
        if (!slot.m_254934_()) {
            return;
        }
        if (!EpicKnightsCompat.installed() || !((Boolean)RecruitsVillagesConfig.EK_NORMALISE_LOOT.get()).booleanValue()) {
            Level level;
            ItemStack piece = recruit.m_6844_(slot);
            if (!piece.m_41619_() && (level = recruit.m_9236_()) instanceof ServerLevel) {
                ServerLevel server = (ServerLevel)level;
                ArmourTrim.apply(server, faction, piece);
                recruit.m_8061_(slot, piece);
            }
            return;
        }
        ItemStack worn = recruit.m_6844_(slot);
        ItemStack owed = RecruitGear.owedArmour(unit, slot);
        if (worn.m_41619_() && owed.m_41619_()) {
            return;
        }
        if (GearNormaliser.sameKit(worn, owed)) {
            return;
        }
        if (!worn.m_41619_()) {
            GearNormaliser.stow(recruit, worn.m_41777_());
        }
        recruit.m_8061_(slot, owed);
        if (!owed.m_41619_()) {
            recruit.m_21409_(slot, 0.0f);
        }
    }

    private static void stow(AbstractRecruitEntity recruit, ItemStack stack) {
        ItemStack leftover = recruit.getInventory().m_19173_(stack);
        if (!leftover.m_41619_()) {
            recruit.m_19983_(leftover);
        }
        recruit.onInventoryChanged();
    }

    private static boolean sameKit(ItemStack worn, ItemStack owed) {
        if (worn.m_41720_() != owed.m_41720_()) {
            return false;
        }
        boolean wornDecorated = worn.m_41737_(DECORATION_TAG) != null;
        boolean owedDecorated = owed.m_41737_(DECORATION_TAG) != null;
        return wornDecorated == owedDecorated;
    }

    private GearNormaliser() {
    }
}

