/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.materialize;

import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.LivingVillagesSavedData;
import com.diego.recruitsvillages.faction.RecruitsFactionBridge;
import com.diego.recruitsvillages.network.RVNetwork;
import com.diego.recruitsvillages.network.VillageScreenData;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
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
public final class FactionLedger {
    private static final String MARKER = "RVLedgerFaction";

    public static ItemStack ledgerItem(FactionData faction) {
        ItemStack stack = new ItemStack((ItemLike)Items.f_42774_);
        stack.m_41714_((Component)Component.m_237113_((String)(faction.getName() + " Ledger")).m_130940_(ChatFormatting.GOLD));
        stack.m_41784_().m_128362_(MARKER, faction.getId());
        return stack;
    }

    private static void placeLedgerBook(ServerLevel level, FactionData faction, BlockPos pos) {
        BlockState state = level.m_8055_(pos);
        if (!state.m_60713_(Blocks.f_50624_) || ((Boolean)state.m_61143_((Property)LecternBlock.f_54467_)).booleanValue()) {
            return;
        }
        ItemStack book = new ItemStack((ItemLike)Items.f_42615_);
        CompoundTag tag = book.m_41784_();
        String title = faction.getName() + " Ledger";
        tag.m_128359_("title", (String)(title.length() > 32 ? title.substring(0, 32) : title));
        tag.m_128359_("author", faction.getName());
        ListTag pages = new ListTag();
        pages.add((Object)StringTag.m_129297_((String)Component.Serializer.m_130703_((Component)Component.m_237113_((String)("The ledger of " + faction.getName() + ".\n\nRight-click this lectern to command your faction.")))));
        tag.m_128365_("pages", (Tag)pages);
        tag.m_128379_("resolved", true);
        LecternBlock.m_269125_(null, (Level)level, (BlockPos)pos, (BlockState)state, (ItemStack)book);
    }

    @Nullable
    private static UUID ledgerFactionId(ItemStack stack) {
        if (stack.m_41619_() || !stack.m_150930_(Items.f_42774_)) {
            return null;
        }
        CompoundTag tag = stack.m_41783_();
        return tag != null && tag.m_128403_(MARKER) ? tag.m_128342_(MARKER) : null;
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!((Boolean)RecruitsVillagesConfig.FACTION_LEDGER_ENABLED.get()).booleanValue()) {
            return;
        }
        if (!event.getPlacedBlock().m_60713_(Blocks.f_50624_)) {
            return;
        }
        LevelAccessor levelAccessor = event.getLevel();
        if (!(levelAccessor instanceof ServerLevel)) {
            return;
        }
        ServerLevel level = (ServerLevel)levelAccessor;
        Entity entity = event.getEntity();
        if (!(entity instanceof Player)) {
            return;
        }
        Player placer = (Player)entity;
        UUID factionId = FactionLedger.heldLedgerFactionId(placer);
        if (factionId == null) {
            return;
        }
        BlockPos pos = event.getPos();
        FactionData faction = LivingVillagesSavedData.get(level).getFaction(factionId);
        if (faction == null || !faction.isPlayerFaction()) {
            FactionLedger.refuse(event, placer, "This Ledger's faction no longer exists.");
            return;
        }
        if (!placer.m_20148_().equals(faction.getOwnerUuid())) {
            FactionLedger.refuse(event, placer, "Only " + faction.getName() + "'s owner can place its Ledger.");
            return;
        }
        if (!RecruitsFactionBridge.ownsChunkAt(faction, new ChunkPos(pos))) {
            FactionLedger.refuse(event, placer, "The " + faction.getName() + " Ledger can only be placed inside your faction's claim. Claim a chunk here first.");
            return;
        }
        faction.setLedgerPos(pos);
        faction.setCenterPos(pos);
        LivingVillagesSavedData.get(level).m_77762_();
        FactionLedger.placeLedgerBook(level, faction, pos);
        placer.m_213846_((Component)Component.m_237113_((String)("Ledger placed \u2014 right-click it to open " + faction.getName() + "'s screen.")).m_130940_(ChatFormatting.GREEN));
    }

    @Nullable
    private static UUID heldLedgerFactionId(Player placer) {
        UUID main = FactionLedger.ledgerFactionId(placer.m_21120_(InteractionHand.MAIN_HAND));
        return main != null ? main : FactionLedger.ledgerFactionId(placer.m_21120_(InteractionHand.OFF_HAND));
    }

    private static void refuse(BlockEvent.EntityPlaceEvent event, Player placer, String reason) {
        event.setCanceled(true);
        placer.m_213846_((Component)Component.m_237113_((String)reason).m_130940_(ChatFormatting.RED));
    }

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        if (!((Boolean)RecruitsVillagesConfig.FACTION_LEDGER_ENABLED.get()).booleanValue()) {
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
        FactionData faction = FactionLedger.ledgerFactionAt(level2, event.getPos());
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
    public static void onLeftClick(PlayerInteractEvent.LeftClickBlock event) {
        if (!((Boolean)RecruitsVillagesConfig.FACTION_LEDGER_ENABLED.get()).booleanValue()) {
            return;
        }
        Level level = event.getLevel();
        if (!(level instanceof ServerLevel)) {
            return;
        }
        ServerLevel level2 = (ServerLevel)level;
        FactionData faction = FactionLedger.ledgerFactionAt(level2, event.getPos());
        if (faction == null) {
            return;
        }
        event.setCanceled(true);
        Player breaker = event.getEntity();
        if (breaker == null || !breaker.m_20148_().equals(faction.getOwnerUuid())) {
            return;
        }
        BlockPos pos = event.getPos();
        BlockState st = level2.m_8055_(pos);
        if (st.m_60713_(Blocks.f_50624_) && ((Boolean)st.m_61143_((Property)LecternBlock.f_54467_)).booleanValue()) {
            level2.m_7731_(pos, (BlockState)st.m_61124_((Property)LecternBlock.f_54467_, (Comparable)Boolean.valueOf(false)), 35);
        }
        level2.m_46961_(pos, false);
        ItemStack item = FactionLedger.ledgerItem(faction);
        if (!breaker.m_150109_().m_36054_(item)) {
            breaker.m_36176_(item, false);
        }
        faction.setLedgerPos(null);
        LivingVillagesSavedData.get(level2).m_77762_();
        breaker.m_213846_((Component)Component.m_237113_((String)("You collected the " + faction.getName() + " Ledger.")).m_130940_(ChatFormatting.GRAY));
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        ServerLevel level;
        if (!((Boolean)RecruitsVillagesConfig.FACTION_LEDGER_ENABLED.get()).booleanValue()) {
            return;
        }
        LevelAccessor levelAccessor = event.getLevel();
        if (levelAccessor instanceof ServerLevel && FactionLedger.ledgerFactionAt(level = (ServerLevel)levelAccessor, event.getPos()) != null) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (!((Boolean)RecruitsVillagesConfig.FACTION_LEDGER_ENABLED.get()).booleanValue()) {
            return;
        }
        Level level = event.getLevel();
        if (!(level instanceof ServerLevel)) {
            return;
        }
        ServerLevel level2 = (ServerLevel)level;
        event.getAffectedBlocks().removeIf(pos -> FactionLedger.ledgerFactionAt(level2, pos) != null);
    }

    @Nullable
    private static FactionData ledgerFactionAt(ServerLevel level, BlockPos pos) {
        if (!level.m_8055_(pos).m_60713_(Blocks.f_50624_)) {
            return null;
        }
        for (FactionData f : LivingVillagesSavedData.get(level).getFactions()) {
            if (!f.isPlayerFaction() || !pos.equals((Object)f.getLedgerPos())) continue;
            return f;
        }
        return null;
    }

    private FactionLedger() {
    }
}

