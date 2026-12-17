/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.materialize;

import com.diego.recruitsvillages.RecruitsVillages;
import com.diego.recruitsvillages.compat.EpicKnightsCompat;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.GearTiers;
import com.diego.recruitsvillages.data.RecruitUnit;
import com.diego.recruitsvillages.data.StructureSlot;
import com.diego.recruitsvillages.materialize.MaterializationManager;
import com.diego.recruitsvillages.materialize.RecruitGear;
import com.diego.recruitsvillages.materialize.StructurePlacer;
import com.diego.recruitsvillages.sim.Jobs;
import com.diego.recruitsvillages.sim.Parties;
import com.diego.recruitsvillages.sim.Stores;
import com.diego.recruitsvillages.sim.Workday;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;

public final class Smith {
    private static final int STAGES = 4;
    private static final int ARMOUR_PIECES = 4;
    private static final int WEAPON_PIECES = 1;
    private static final int HANDOVER_TICKS = 100;
    private static final int FLAGS = 34;
    private static final EquipmentSlot[] ORDER = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final Predicate<BlockState> FURNACE = s -> s.is(Blocks.BLAST_FURNACE);
    private static final Predicate<BlockState> GRINDSTONE = s -> s.is(Blocks.GRINDSTONE);
    private static final Predicate<BlockState> BARREL = s -> s.is(Blocks.BARREL);
    private static final Predicate<BlockState> ANVIL = s -> s.is(Blocks.ANVIL) || s.is(Blocks.CHIPPED_ANVIL) || s.is(Blocks.DAMAGED_ANVIL);
    private static final Predicate<BlockState> CAULDRON = s -> s.is(Blocks.WATER_CAULDRON) || s.is(Blocks.CAULDRON);
    private static final String DISPLAY_TAG = "RVSmithStand";
    private static final Map<String, Integer> ARMOUR_MATERIALS = new LinkedHashMap<String, Integer>();
    private static final Map<String, Integer> WEAPON_MATERIALS = new LinkedHashMap<String, Integer>();
    private static final Map<UUID, Stations> STATIONS;
    private static final int WALK_LOOKAHEAD = 60;

    public static void advance(ServerLevel level, FactionData faction, int delta, boolean visible) {
        Smith.advance(level, faction, delta, visible, false);
    }

    public static void advance(ServerLevel level, FactionData faction, int delta, boolean visible, boolean fastForward) {
        if (!Workday.isWorking(level, faction, fastForward)) {
            return;
        }
        for (StructureSlot slot : faction.getStructures()) {
            if (!Jobs.isSmith(slot.getType()) || !Smith.isWorking(slot)) continue;
            Smith.advanceOne(level, faction, slot, delta, visible);
        }
    }

    public static void settleStep(ServerLevel level, FactionData faction, StructureSlot slot, int delta) {
        if (!Jobs.isSmith(slot.getType()) || !Smith.isWorking(slot)) {
            return;
        }
        Smith.advanceOne(level, faction, slot, delta, false);
    }

    private static void advanceOne(ServerLevel level, FactionData faction, StructureSlot slot, int delta, boolean visible) {
        if (!slot.isSmithActive()) {
            if (visible && level.getGameTime() % 20L != 0L) {
                return;
            }
            if (!Smith.begin(level, faction, slot, visible)) {
                return;
            }
        }
        int step = Math.max(1, slot.getSmithStepTicks());
        int pieces = Smith.pieces(slot);
        int forging = pieces * 4 * step;
        int before = slot.getSmithTicks();
        int after = before + delta;
        slot.setSmithTicks(after);
        if (visible) {
            int firstStage = before / step + 1;
            int lastStage = Math.min(after / step, pieces * 4);
            for (int stage = firstStage; stage <= lastStage; ++stage) {
                Smith.beat(level, faction, slot, stage);
            }
            Smith.updateProps(level, faction, slot, after, step);
        }
        int piecesBefore = Math.min(pieces, before / (4 * step));
        int piecesAfter = Math.min(pieces, after / (4 * step));
        if (piecesAfter > piecesBefore) {
            slot.addWorkerXp((double)(piecesAfter - piecesBefore) * (double)((Integer)RecruitsVillagesConfig.ARMOUR_XP_PER_PIECE.get()).intValue());
        }
        if (after >= forging + 100) {
            Smith.deliver(level, faction, slot, visible);
        }
    }

    private static boolean begin(ServerLevel level, FactionData faction, StructureSlot slot, boolean visible) {
        Order order = Smith.nextOrder(faction, slot);
        if (order == null) {
            return false;
        }
        Smith.spend(faction, slot, order.material(), order.cost());
        if (order.extraCost() > 0) {
            Smith.spend(faction, slot, order.extra(), order.extraCost());
        }
        slot.setSmithMaterial(order.material());
        slot.setSmithTier(order.tier());
        slot.setSmithRecipient(order.recipient().getId());
        slot.setSmithFor(order.recipient().getType());
        slot.setSmithActive(true);
        slot.setSmithTicks(0);
        slot.setSmithStepTicks(Smith.stepTicks(faction, slot));
        if (visible) {
            BlockPos anvil = Smith.stations(level, faction, slot).anvil();
            if (anvil != null) {
                level.playSound(null, anvil, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.5f, 1.4f);
            }
            Smith.refillCauldron(level, faction, slot);
        }
        RecruitsVillages.LOGGER.info("Faction '{}': the {} takes {}x {} and begins work", new Object[]{faction.getName(), "armoursmith".equals(slot.getType()) ? "armourer" : "weaponsmith", order.cost(), order.material()});
        return true;
    }

    @Nullable
    private static Order nextOrder(FactionData faction, StructureSlot slot) {
        Map<String, Integer> ladder;
        boolean armour = "armoursmith".equals(slot.getType());
        Map<String, Integer> map = ladder = armour ? ARMOUR_MATERIALS : WEAPON_MATERIALS;
        if (armour && EpicKnightsCompat.installed()) {
            return Smith.nextKitOrder(faction);
        }
        for (Map.Entry<String, Integer> e : ladder.entrySet()) {
            String material = e.getKey();
            int tier = e.getValue();
            int held = armour ? faction.getArmourStock(material) : faction.getWeaponStock(material);
            if (held <= 0) continue;
            if (armour) {
                RecruitUnit recipient;
                int cost = (Integer)RecruitsVillagesConfig.LEATHER_PER_SET.get();
                if (held < cost || (recipient = Smith.nextArmourRecipient(faction, tier)) == null) continue;
                return new Order(material, tier, cost, recipient);
            }
            for (RecruitUnit unit : Parties.byMerit(faction)) {
                int cost;
                if (!Smith.eligibleForWeapon(unit, tier) || held < (cost = Smith.weaponCost(unit))) continue;
                return new Order(material, tier, cost, unit);
            }
        }
        return null;
    }

    @Nullable
    private static RecruitUnit intendedRecipient(FactionData faction, StructureSlot slot, int tier, boolean armour) {
        String sort;
        UUID owed = slot.getSmithRecipient();
        if (owed != null) {
            for (RecruitUnit u : faction.getRoster()) {
                if (!u.getId().equals(owed)) continue;
                if (!(armour ? u.getArmourTier() < tier : Smith.eligibleForWeapon(u, tier))) break;
                return u;
            }
        }
        if (!(sort = slot.getSmithFor()).isEmpty()) {
            for (RecruitUnit u : Parties.byMerit(faction)) {
                if (!u.getType().equals(sort) || !(armour ? u.getArmourTier() < tier : Smith.eligibleForWeapon(u, tier))) continue;
                return u;
            }
        }
        return armour ? Smith.nextArmourRecipient(faction, tier) : Smith.nextWeaponRecipient(faction, tier);
    }

    @Nullable
    private static Order nextKitOrder(FactionData faction) {
        String metal = (String)RecruitsVillagesConfig.EK_PRIORITY_MATERIAL.get();
        int held = faction.getArmourStock(metal);
        for (RecruitUnit unit : Parties.byMerit(faction)) {
            EpicKnightsCompat.Kit kit = EpicKnightsCompat.kitFor(unit);
            if (kit == null || unit.getArmourTier() >= kit.tier() || held < kit.cost()) continue;
            String extra = (String)RecruitsVillagesConfig.EK_ROYAL_EXTRA_MATERIAL.get();
            if (kit.goldCost() > 0 && faction.getArmourStock(extra) < kit.goldCost()) continue;
            return new Order(metal, kit.tier(), kit.cost(), unit, kit.goldCost() > 0 ? extra : "", kit.goldCost());
        }
        return null;
    }

    private static void spend(FactionData faction, StructureSlot slot, String material, int cost) {
        if ("armoursmith".equals(slot.getType())) {
            faction.setArmourStock(material, faction.getArmourStock(material) - cost);
        } else {
            faction.setWeaponStock(material, faction.getWeaponStock(material) - cost);
        }
    }

    @Nullable
    private static RecruitUnit nextArmourRecipient(FactionData faction, int tier) {
        for (RecruitUnit u : Parties.byMerit(faction)) {
            EpicKnightsCompat.Kit kit = EpicKnightsCompat.kitFor(u);
            if (EpicKnightsCompat.installed() && (kit == null || kit.tier() != tier) || u.getArmourTier() >= tier) continue;
            return u;
        }
        return null;
    }

    private static boolean eligibleForWeapon(RecruitUnit unit, int tier) {
        if (RecruitGear.usesRangedWeapon(unit.getType())) {
            return false;
        }
        return unit.getWeaponTier() < tier;
    }

    private static int weaponCost(RecruitUnit unit) {
        int medieval = EpicKnightsCompat.weaponCost(unit);
        if (medieval >= 0) {
            return medieval;
        }
        return GearTiers.prefersAxe(unit) ? (Integer)RecruitsVillagesConfig.WEAPON_AXE_COST.get() : (Integer)RecruitsVillagesConfig.WEAPON_SWORD_COST.get();
    }

    private static void beat(ServerLevel level, FactionData faction, StructureSlot slot, int stage) {
        int phase = stage % 4;
        switch (phase) {
            case 1: {
                break;
            }
            case 2: {
                BlockPos anvil = Smith.stations(level, faction, slot).anvil();
                if (anvil == null) break;
                level.playSound(null, anvil, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.8f, 1.0f);
                double ax = (double)anvil.getX() + 0.5;
                double ay = (double)anvil.getY() + 1.0;
                double az = (double)anvil.getZ() + 0.5;
                level.sendParticles((ParticleOptions)ParticleTypes.CRIT, ax, ay, az, 14, 0.25, 0.15, 0.25, 0.35);
                level.sendParticles((ParticleOptions)ParticleTypes.SMALL_FLAME, ax, ay, az, 4, 0.15, 0.1, 0.15, 0.02);
                level.sendParticles((ParticleOptions)ParticleTypes.SMOKE, ax, ay + 0.2, az, 3, 0.1, 0.05, 0.1, 0.01);
                break;
            }
            case 3: {
                BlockPos cauldron = Smith.stations(level, faction, slot).cauldron();
                if (cauldron == null) break;
                level.playSound(null, cauldron, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.7f, 1.0f);
                level.sendParticles((ParticleOptions)ParticleTypes.CLOUD, (double)cauldron.getX() + 0.5, (double)cauldron.getY() + 1.0, (double)cauldron.getZ() + 0.5, 12, 0.2, 0.1, 0.2, 0.01);
                if (stage / 4 == 2) break;
                Smith.lowerCauldron(level, cauldron);
                break;
            }
            default: {
                int piece = Math.min(Smith.pieces(slot), stage / 4) - 1;
                Smith.showPiece(level, faction, slot, piece);
                if (piece != Smith.pieces(slot) - 1) break;
                Smith.refillCauldron(level, faction, slot);
            }
        }
    }

    private static void updateProps(ServerLevel level, FactionData faction, StructureSlot slot, int ticks, int step) {
        block1: {
            Iterator<BlockPos> iterator;
            boolean atForge;
            block0: {
                int withinPiece = ticks % (4 * step);
                int phase = withinPiece / step;
                int intoPhase = withinPiece % step;
                boolean fetching = phase == 1;
                atForge = fetching && intoPhase >= step / 3;
                Smith.setBarrel(level, faction, slot, fetching && !atForge);
                if (!"armoursmith".equals(slot.getType())) break block0;
                Smith.setFurnaces(level, faction, slot, atForge);
                break block1;
            }
            if (!atForge || ticks % 10 != 0 || !(iterator = Smith.stations(level, faction, slot).heat().iterator()).hasNext()) break block1;
            BlockPos stone = iterator.next();
            level.playSound(null, stone, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.7f, 1.0f);
            level.sendParticles((ParticleOptions)ParticleTypes.CRIT, (double)stone.getX() + 0.5, (double)stone.getY() + 1.0, (double)stone.getZ() + 0.5, 8, 0.2, 0.15, 0.2, 0.25);
            level.sendParticles((ParticleOptions)ParticleTypes.SMOKE, (double)stone.getX() + 0.5, (double)stone.getY() + 1.1, (double)stone.getZ() + 0.5, 2, 0.1, 0.05, 0.1, 0.005);
        }
    }

    private static void deliver(ServerLevel level, FactionData faction, StructureSlot slot, boolean visible) {
        boolean armour = "armoursmith".equals(slot.getType());
        int tier = Smith.tierOf(slot);
        RecruitUnit recipient = Smith.intendedRecipient(faction, slot, tier, armour);
        if (recipient == null) {
            slot.setSmithTicks(Smith.setTicks(slot) + 100);
            return;
        }
        AbstractRecruitEntity entity = Smith.liveEntity(level, faction, recipient);
        if (armour) {
            RecruitGear.grantArmour(recipient, entity, tier);
        } else {
            RecruitGear.grantWeapon(recipient, entity, tier);
        }
        slot.setSmithActive(false);
        slot.setSmithTicks(0);
        slot.setSmithMaterial("");
        slot.setSmithTier(0);
        slot.setSmithRecipient(null);
        slot.setSmithFor("");
        if (visible) {
            Smith.clearDisplay(level, faction, slot);
            Smith.setFurnaces(level, faction, slot, false);
            Smith.setBarrel(level, faction, slot, false);
            Entity display = Smith.display(level, faction, slot);
            if (display != null) {
                level.sendParticles((ParticleOptions)ParticleTypes.END_ROD, display.getX(), display.getY() + 1.0, display.getZ(), 30, 0.3, 0.5, 0.3, 0.02);
                level.playSound(null, display.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON, SoundSource.BLOCKS, 1.0f, 0.8f);
            }
            if (entity != null) {
                level.sendParticles((ParticleOptions)ParticleTypes.END_ROD, entity.getX(), entity.getY() + 1.0, entity.getZ(), 20, 0.3, 0.5, 0.3, 0.02);
                level.playSound(null, entity.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.6f, 1.4f);
            }
        }
        RecruitsVillages.LOGGER.info("Faction '{}': {} {} is issued to a {}", new Object[]{faction.getName(), armour ? "a set of" : "a", Smith.nameOf(slot, tier), recipient.getRole() == 1 ? "leader" : (recipient.getRole() == 2 ? "royal guard" : "soldier")});
    }

    @Nullable
    private static RecruitUnit nextWeaponRecipient(FactionData faction, int tier) {
        for (RecruitUnit u : Parties.byMerit(faction)) {
            if (!Smith.eligibleForWeapon(u, tier)) continue;
            return u;
        }
        return null;
    }

    @Nullable
    public static StructureSlot armourSmithOf(FactionData faction) {
        return Smith.smithOf(faction, "armoursmith");
    }

    @Nullable
    public static StructureSlot weaponSmithOf(FactionData faction) {
        return Smith.smithOf(faction, "weaponsmith");
    }

    @Nullable
    private static StructureSlot smithOf(FactionData faction, String type) {
        for (StructureSlot slot : faction.getStructures()) {
            if (!type.equals(slot.getType()) || !Smith.isWorking(slot)) continue;
            return slot;
        }
        return null;
    }

    private static boolean isWorking(StructureSlot slot) {
        return slot.isBuilt() && slot.isPlaced() && slot.isWorkerAssigned();
    }

    public static int pieces(StructureSlot slot) {
        return "armoursmith".equals(slot.getType()) ? 4 : 1;
    }

    public static int stepTicks(FactionData faction, StructureSlot slot) {
        double ticks = (double)(Smith.seconds(slot) * 20) / Stores.workSpeed(faction);
        return Math.max(20, (int)Math.round(ticks));
    }

    public static int stepTicks(StructureSlot slot) {
        return Smith.seconds(slot) * 20;
    }

    private static int seconds(StructureSlot slot) {
        int base = (Integer)RecruitsVillagesConfig.SMITH_STEP_SECONDS.get();
        int perRank = "armoursmith".equals(slot.getType()) ? (Integer)RecruitsVillagesConfig.ARMOUR_SECONDS_PER_RANK.get() : (Integer)RecruitsVillagesConfig.WEAPON_SECONDS_PER_RANK.get();
        return Math.max(1, base - (Jobs.levelOf(slot) - 1) * perRank);
    }

    public static int setTicks(StructureSlot slot) {
        int step = slot.getSmithStepTicks() > 0 ? slot.getSmithStepTicks() : Smith.stepTicks(slot);
        return Smith.pieces(slot) * 4 * Math.max(1, step);
    }

    public static int currentPiece(StructureSlot slot) {
        if (!slot.isSmithActive()) {
            return 0;
        }
        int step = Math.max(1, slot.getSmithStepTicks());
        return Math.min(Smith.pieces(slot), slot.getSmithTicks() / (4 * step));
    }

    public static int tierOf(StructureSlot slot) {
        if (slot.getSmithTier() > 0) {
            return slot.getSmithTier();
        }
        Map<String, Integer> ladder = "armoursmith".equals(slot.getType()) ? ARMOUR_MATERIALS : WEAPON_MATERIALS;
        Integer tier = ladder.get(slot.getSmithMaterial());
        return tier != null ? tier : ("armoursmith".equals(slot.getType()) ? 1 : 2);
    }

    public static Item pieceItem(StructureSlot slot) {
        int tier = Smith.tierOf(slot);
        if ("armoursmith".equals(slot.getType())) {
            int piece = Math.max(0, Math.min(ORDER.length - 1, Smith.currentPiece(slot)));
            Item item = GearTiers.armour(tier, ORDER[piece]);
            return item == null ? Items.LEATHER : item;
        }
        Item item = GearTiers.weapon(tier, false);
        return item == null ? Items.IRON_SWORD : item;
    }

    public static int stockFor(FactionData faction, StructureSlot slot) {
        String material = slot.getSmithMaterial();
        if (material == null || material.isEmpty()) {
            material = Smith.bestAvailable(faction, slot);
        }
        if (material == null) {
            return 0;
        }
        return "armoursmith".equals(slot.getType()) ? faction.getArmourStock(material) : faction.getWeaponStock(material);
    }

    @Nullable
    public static String bestAvailable(FactionData faction, StructureSlot slot) {
        boolean armour = "armoursmith".equals(slot.getType());
        for (String material : (armour ? ARMOUR_MATERIALS : WEAPON_MATERIALS).keySet()) {
            int held = armour ? faction.getArmourStock(material) : faction.getWeaponStock(material);
            if (held <= 0) continue;
            return material;
        }
        return null;
    }

    public static int orderCost(FactionData faction, StructureSlot slot) {
        if ("armoursmith".equals(slot.getType())) {
            return (Integer)RecruitsVillagesConfig.LEATHER_PER_SET.get();
        }
        return (Integer)RecruitsVillagesConfig.WEAPON_SWORD_COST.get();
    }

    public static boolean everyoneEquipped(FactionData faction, StructureSlot slot) {
        boolean armour = "armoursmith".equals(slot.getType());
        for (Map.Entry<String, Integer> e : (armour ? ARMOUR_MATERIALS : WEAPON_MATERIALS).entrySet()) {
            int held = armour ? faction.getArmourStock(e.getKey()) : faction.getWeaponStock(e.getKey());
            if (held <= 0 || !(armour ? Smith.nextArmourRecipient(faction, e.getValue()) != null : Smith.nextWeaponRecipient(faction, e.getValue()) != null)) continue;
            return false;
        }
        return true;
    }

    private static String nameOf(StructureSlot slot, int tier) {
        return "armoursmith".equals(slot.getType()) ? GearTiers.armourName(tier) + " armour" : GearTiers.weaponName(tier) + " weapon";
    }

    public static void restore(ServerLevel level, FactionData faction) {
        for (StructureSlot slot : faction.getStructures()) {
            if (!Jobs.isSmith(slot.getType()) || !slot.isPlaced()) continue;
            STATIONS.remove(slot.getId());
            Smith.clearDisplay(level, faction, slot);
            int done = slot.isSmithActive() ? Smith.currentPiece(slot) : 0;
            for (int i = 0; i < done; ++i) {
                Smith.showPiece(level, faction, slot, i);
            }
            Smith.setFurnaces(level, faction, slot, false);
            Smith.setBarrel(level, faction, slot, false);
        }
    }

    public static void claimDisplay(ServerLevel level, FactionData faction) {
        for (StructureSlot slot : faction.getStructures()) {
            if (!Jobs.isSmith(slot.getType()) || !slot.isPlaced()) continue;
            Stations cached = STATIONS.get(slot.getId());
            if (cached != null && cached.display() == null) {
                STATIONS.remove(slot.getId());
            }
            Smith.stations(level, faction, slot);
        }
    }

    public static boolean isSmithDisplay(Entity entity) {
        return (entity instanceof ArmorStand || entity instanceof ItemFrame) && entity.getPersistentData().hasUUID(DISPLAY_TAG);
    }

    private static void showPiece(ServerLevel level, FactionData faction, StructureSlot slot, int piece) {
        Entity display = Smith.display(level, faction, slot);
        if (display == null || piece < 0) {
            return;
        }
        int tier = Smith.tierOf(slot);
        if (display instanceof ArmorStand) {
            ArmorStand stand = (ArmorStand)display;
            if (piece >= ORDER.length) {
                return;
            }
            Item item = GearTiers.armour(tier, ORDER[piece]);
            if (item != null) {
                stand.setItemSlot(ORDER[piece], new ItemStack((ItemLike)item));
                level.playSound(null, stand.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON, SoundSource.BLOCKS, 1.0f, 1.0f);
            }
        } else if (display instanceof ItemFrame) {
            ItemFrame frame = (ItemFrame)display;
            Item item = GearTiers.weapon(tier, false);
            if (item != null) {
                frame.setItem(new ItemStack((ItemLike)item));
                level.playSound(null, frame.blockPosition(), SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0f, 1.0f);
            }
        }
    }

    private static void clearDisplay(ServerLevel level, FactionData faction, StructureSlot slot) {
        Entity display = Smith.display(level, faction, slot);
        if (display instanceof ArmorStand) {
            ArmorStand stand = (ArmorStand)display;
            for (EquipmentSlot s : ORDER) {
                stand.setItemSlot(s, ItemStack.EMPTY);
            }
        } else if (display instanceof ItemFrame) {
            ItemFrame frame = (ItemFrame)display;
            frame.setItem(ItemStack.EMPTY);
        }
    }

    private static void setFurnaces(ServerLevel level, FactionData faction, StructureSlot slot, boolean lit) {
        if (!"armoursmith".equals(slot.getType())) {
            return;
        }
        boolean caught = false;
        for (BlockPos pos : Smith.stations(level, faction, slot).heat()) {
            BlockState state = level.getBlockState(pos);
            if (!state.hasProperty((Property)BlockStateProperties.LIT) || (Boolean)state.getValue((Property)BlockStateProperties.LIT) == lit) continue;
            level.setBlock(pos, (BlockState)state.setValue((Property)BlockStateProperties.LIT, (Comparable)Boolean.valueOf(lit)), 34);
            if (!lit || caught) continue;
            level.playSound(null, pos, SoundEvents.BLASTFURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.9f, 1.0f);
            caught = true;
        }
    }

    private static void setBarrel(ServerLevel level, FactionData faction, StructureSlot slot, boolean open) {
        BlockPos pos = Smith.stations(level, faction, slot).barrel();
        if (pos == null) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (!state.hasProperty((Property)BarrelBlock.OPEN) || (Boolean)state.getValue((Property)BarrelBlock.OPEN) == open) {
            return;
        }
        level.setBlock(pos, (BlockState)state.setValue((Property)BarrelBlock.OPEN, (Comparable)Boolean.valueOf(open)), 34);
        level.playSound(null, pos, open ? SoundEvents.BARREL_OPEN : SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, 0.8f, 1.0f);
    }

    private static void lowerCauldron(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(Blocks.WATER_CAULDRON)) {
            return;
        }
        int layer = (Integer)state.getValue((Property)LayeredCauldronBlock.LEVEL);
        level.setBlock(pos, layer <= 1 ? Blocks.CAULDRON.defaultBlockState() : (BlockState)state.setValue((Property)LayeredCauldronBlock.LEVEL, (Comparable)Integer.valueOf(layer - 1)), 34);
    }

    private static void refillCauldron(ServerLevel level, FactionData faction, StructureSlot slot) {
        BlockPos pos = Smith.stations(level, faction, slot).cauldron();
        if (pos == null) {
            return;
        }
        level.setBlock(pos, (BlockState)Blocks.WATER_CAULDRON.defaultBlockState().setValue((Property)LayeredCauldronBlock.LEVEL, (Comparable)Integer.valueOf(3)), 34);
        level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.6f, 1.0f);
    }

    private static Stations stations(ServerLevel level, FactionData faction, StructureSlot slot) {
        Stations cached = STATIONS.get(slot.getId());
        if (cached != null) {
            return cached;
        }
        boolean armour = "armoursmith".equals(slot.getType());
        AABB box = Smith.footprintBox(level, faction, slot);
        Entity display = null;
        if (box != null) {
            List found;
            List list = found = armour ? level.getEntitiesOfClass(ArmorStand.class, box) : level.getEntitiesOfClass(ItemFrame.class, box);
            if (!found.isEmpty()) {
                display = (Entity)found.get(0);
            }
        }
        if (display != null) {
            Smith.claimDisplay(display, faction);
        }
        Stations stations = new Stations(Smith.find(level, faction, slot, BARREL), Smith.find(level, faction, slot, ANVIL), Smith.find(level, faction, slot, CAULDRON), Smith.findAll(level, faction, slot, armour ? FURNACE : GRINDSTONE), display == null ? null : display.getUUID());
        STATIONS.put(slot.getId(), stations);
        return stations;
    }

    private static void claimDisplay(Entity display, FactionData faction) {
        display.getPersistentData().putUUID(DISPLAY_TAG, faction.getId());
        display.setInvulnerable(true);
        if (display instanceof ArmorStand) {
            ArmorStand stand = (ArmorStand)display;
            stand.setNoGravity(true);
        }
    }

    @Nullable
    private static Entity display(ServerLevel level, FactionData faction, StructureSlot slot) {
        UUID id = Smith.stations(level, faction, slot).display();
        return id == null ? null : level.getEntity(id);
    }

    @Nullable
    public static BlockPos stationFor(ServerLevel level, FactionData faction, StructureSlot slot) {
        if (!slot.isSmithActive()) {
            return null;
        }
        int step = Math.max(1, slot.getSmithStepTicks());
        int look = slot.getSmithTicks() + 60;
        int withinPiece = look % (4 * step);
        int phase = withinPiece / step;
        int intoPhase = withinPiece % step;
        Stations s = Smith.stations(level, faction, slot);
        BlockPos tool = switch (phase) {
            case 1 -> {
                if (intoPhase < step / 3) {
                    yield s.barrel();
                }
                yield Smith.firstHeat(s);
            }
            case 2 -> s.anvil();
            case 3 -> s.cauldron();
            default -> {
                Entity display = Smith.display(level, faction, slot);
                if (display != null) {
                    yield display.blockPosition();
                }
                yield s.anvil();
            }
        };
        return tool == null ? null : Smith.besideTool(level, tool);
    }

    private static BlockPos besideTool(ServerLevel level, BlockPos tool) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos side = tool.relative(d);
            if (!Smith.standable(level, side)) continue;
            return side;
        }
        return tool;
    }

    private static boolean standable(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos.below()).isSolidRender((BlockGetter)level, pos.below()) && !level.getBlockState(pos).isSolidRender((BlockGetter)level, pos) && !level.getBlockState(pos.above()).isSolidRender((BlockGetter)level, pos.above());
    }

    @Nullable
    private static BlockPos firstHeat(Stations s) {
        return s.heat().isEmpty() ? null : s.heat().get(0);
    }

    @Nullable
    private static AbstractRecruitEntity liveEntity(ServerLevel level, FactionData faction, RecruitUnit unit) {
        AbstractRecruitEntity r;
        Entity entity;
        UUID entityId = MaterializationManager.entityIdForUnit(faction.getId(), unit.getId());
        if (entityId != null && (entity = level.getEntity(entityId)) instanceof AbstractRecruitEntity && (r = (AbstractRecruitEntity)entity).isAlive()) {
            return r;
        }
        return null;
    }

    @Nullable
    private static BlockPos find(ServerLevel level, FactionData faction, StructureSlot slot, Predicate<BlockState> match) {
        List<BlockPos> found = Smith.scan(level, faction, slot, match, true);
        return found.isEmpty() ? null : found.get(0);
    }

    private static List<BlockPos> findAll(ServerLevel level, FactionData faction, StructureSlot slot, Predicate<BlockState> match) {
        return Smith.scan(level, faction, slot, match, false);
    }

    private static List<BlockPos> scan(ServerLevel level, FactionData faction, StructureSlot slot, Predicate<BlockState> match, boolean firstOnly) {
        ArrayList<BlockPos> found = new ArrayList<BlockPos>();
        BlockPos cell = StructurePlacer.positionOf(faction, slot);
        if (cell == null) {
            return found;
        }
        Vec3i size = StructurePlacer.footprintOf(level, slot.getType());
        int half = Math.max(size.getX(), size.getZ()) / 2 + 1;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dy = -1; dy <= size.getY() + 1; ++dy) {
            for (int dx = -half; dx <= half; ++dx) {
                for (int dz = -half; dz <= half; ++dz) {
                    m.set(cell.getX() + dx, cell.getY() + dy, cell.getZ() + dz);
                    if (!match.test(level.getBlockState((BlockPos)m))) continue;
                    found.add(m.immutable());
                    if (!firstOnly) continue;
                    return found;
                }
            }
        }
        return found;
    }

    @Nullable
    private static AABB footprintBox(ServerLevel level, FactionData faction, StructureSlot slot) {
        BlockPos cell = StructurePlacer.positionOf(faction, slot);
        if (cell == null) {
            return null;
        }
        Vec3i size = StructurePlacer.footprintOf(level, slot.getType());
        int half = Math.max(size.getX(), size.getZ()) / 2 + 1;
        return new AABB((double)(cell.getX() - half), (double)(cell.getY() - 1), (double)(cell.getZ() - half), (double)(cell.getX() + half), (double)(cell.getY() + size.getY() + 1), (double)(cell.getZ() + half));
    }

    private Smith() {
    }

    static {
        ARMOUR_MATERIALS.put("minecraft:diamond", 4);
        ARMOUR_MATERIALS.put("minecraft:iron_ingot", 3);
        ARMOUR_MATERIALS.put("minecraft:gold_ingot", 2);
        ARMOUR_MATERIALS.put("minecraft:leather", 1);
        WEAPON_MATERIALS.put("minecraft:diamond", 5);
        WEAPON_MATERIALS.put("minecraft:iron_ingot", 4);
        WEAPON_MATERIALS.put("minecraft:gold_ingot", 2);
        STATIONS = new HashMap<UUID, Stations>();
    }

    private record Order(String material, int tier, int cost, RecruitUnit recipient, String extra, int extraCost) {
        Order(String material, int tier, int cost, RecruitUnit recipient) {
            this(material, tier, cost, recipient, "", 0);
        }
    }

    private record Stations(@Nullable BlockPos barrel, @Nullable BlockPos anvil, @Nullable BlockPos cauldron, List<BlockPos> heat, @Nullable UUID display) {
    }
}

