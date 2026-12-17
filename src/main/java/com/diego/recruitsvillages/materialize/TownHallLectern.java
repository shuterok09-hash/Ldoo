/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.materialize;

import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.LivingVillagesSavedData;
import com.diego.recruitsvillages.data.StructureSlot;
import com.diego.recruitsvillages.materialize.StructurePlacer;
import com.diego.recruitsvillages.network.RVNetwork;
import com.diego.recruitsvillages.network.VillageScreenData;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid="recruitsvillages")
public final class TownHallLectern {
    private static final String TOWN_HALL = "town_hall";

    public static void ensureBook(ServerLevel level, FactionData faction) {
        if (!((Boolean)RecruitsVillagesConfig.TOWNHALL_LECTERN_ENABLED.get()).booleanValue()) {
            return;
        }
        BlockPos lectern = TownHallLectern.findLectern(level, faction);
        if (lectern == null) {
            return;
        }
        level.m_8904_().m_27079_(lectern);
        BlockState state = level.m_8055_(lectern);
        if (((Boolean)state.m_61143_((Property)LecternBlock.f_54467_)).booleanValue()) {
            return;
        }
        LecternBlock.m_269125_(null, (Level)level, (BlockPos)lectern, (BlockState)state, (ItemStack)TownHallLectern.ledgerBook(faction));
    }

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        if (!((Boolean)RecruitsVillagesConfig.TOWNHALL_LECTERN_ENABLED.get()).booleanValue()) {
            return;
        }
        Level level = event.getLevel();
        if (!(level instanceof ServerLevel)) {
            return;
        }
        ServerLevel level2 = (ServerLevel)level;
        Player player = event.getEntity();
        if (!(player instanceof ServerPlayer)) {
            return;
        }
        ServerPlayer player2 = (ServerPlayer)player;
        FactionData faction = TownHallLectern.townHallLecternFaction(level2, event.getPos());
        if (faction == null) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        RVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player2), (Object)VillageScreenData.build(level2, LivingVillagesSavedData.get(level2), faction, false, player2));
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        ServerLevel level;
        if (!((Boolean)RecruitsVillagesConfig.TOWNHALL_LECTERN_ENABLED.get()).booleanValue()) {
            return;
        }
        LevelAccessor levelAccessor = event.getLevel();
        if (levelAccessor instanceof ServerLevel && TownHallLectern.townHallLecternFaction(level = (ServerLevel)levelAccessor, event.getPos()) != null) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (!((Boolean)RecruitsVillagesConfig.TOWNHALL_LECTERN_ENABLED.get()).booleanValue()) {
            return;
        }
        Level level = event.getLevel();
        if (!(level instanceof ServerLevel)) {
            return;
        }
        ServerLevel level2 = (ServerLevel)level;
        event.getAffectedBlocks().removeIf(pos -> TownHallLectern.townHallLecternFaction(level2, pos) != null);
    }

    @Nullable
    private static FactionData townHallLecternFaction(ServerLevel level, BlockPos pos) {
        if (!level.m_8055_(pos).m_60713_(Blocks.f_50624_)) {
            return null;
        }
        Vec3i size = StructurePlacer.footprintOf(level, TOWN_HALL);
        int hx = size.m_123341_() / 2 + 1;
        int hz = size.m_123343_() / 2 + 1;
        for (FactionData faction : LivingVillagesSavedData.get(level).getFactions()) {
            BlockPos c = faction.getCenterPos();
            int baseY = TownHallLectern.townHallY(faction);
            if (Math.abs(pos.m_123341_() - c.m_123341_()) > hx || Math.abs(pos.m_123343_() - c.m_123343_()) > hz || pos.m_123342_() < baseY - 2 || pos.m_123342_() > baseY + size.m_123342_() + 2) continue;
            return faction;
        }
        return null;
    }

    @Nullable
    private static BlockPos findLectern(ServerLevel level, FactionData faction) {
        BlockPos center = faction.getCenterPos();
        int baseY = TownHallLectern.townHallY(faction);
        Vec3i size = StructurePlacer.footprintOf(level, TOWN_HALL);
        int hx = size.m_123341_() / 2 + 1;
        int hz = size.m_123343_() / 2 + 1;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dy = -2; dy <= size.m_123342_() + 2; ++dy) {
            for (int dx = -hx; dx <= hx; ++dx) {
                for (int dz = -hz; dz <= hz; ++dz) {
                    m.m_122178_(center.m_123341_() + dx, baseY + dy, center.m_123343_() + dz);
                    if (!level.m_8055_((BlockPos)m).m_60713_(Blocks.f_50624_)) continue;
                    return m.m_7949_();
                }
            }
        }
        return null;
    }

    private static int townHallY(FactionData faction) {
        for (StructureSlot s : faction.getStructures()) {
            if (!s.getType().equals(TOWN_HALL) || !s.hasPlacedPos()) continue;
            return s.getPlacedY();
        }
        return faction.getCenterPos().m_123342_();
    }

    private static ItemStack ledgerBook(FactionData faction) {
        ItemStack book = new ItemStack((ItemLike)Items.f_42615_);
        CompoundTag tag = book.m_41784_();
        String title = faction.getName() + " Ledger";
        tag.m_128359_("title", (String)(title.length() > 32 ? title.substring(0, 32) : title));
        tag.m_128359_("author", "Village Steward");
        ListTag pages = new ListTag();
        pages.add((Object)StringTag.m_129297_((String)Component.Serializer.m_130703_((Component)Component.m_237113_((String)("The ledger of " + faction.getName() + ".\n\nThis lectern is the village terminal \u2014 right-click it to review the village.")))));
        tag.m_128365_("pages", (Tag)pages);
        tag.m_128379_("resolved", true);
        return book;
    }

    private TownHallLectern() {
    }
}

