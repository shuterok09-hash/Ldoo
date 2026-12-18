/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.materialize;








import java.util.List;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.server.network.Filterable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.UUIDUtil;
import net.neoforged.fml.common.EventBusSubscriber;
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
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid="recruitsvillages")
public final class FactionLedger {
    private static final String MARKER = "RVLedgerFaction";

    public static ItemStack ledgerItem(FactionData faction) {
        ItemStack stack = new ItemStack((ItemLike)Items.LECTERN);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(faction.getName() + " Ledger").withStyle(ChatFormatting.GOLD));
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putIntArray(MARKER, UUIDUtil.uuidToIntArray(faction.getId())));
        return stack;
    }

    private static void placeLedgerBook(ServerLevel level, FactionData faction, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(Blocks.LECTERN) || state.getValue(LecternBlock.HAS_BOOK)) {
            return;
        }
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        String title = faction.getName() + " Ledger";
        if (title.length() > 32) {
            title = title.substring(0, 32);
        }
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(
                Filterable.passThrough(title),
                faction.getName(),
                0,
                List.of(Filterable.passThrough(Component.literal(
                        "The ledger of " + faction.getName()
                        + ".\n\nRight-click this lectern to command your faction."
                ))),
                true
        ));
        LecternBlock.tryPlaceBook(null, level, pos, state, book);
    }

    @Nullable
    private static UUID ledgerFactionId(ItemStack stack) {
        if (stack.isEmpty() || !stack.is(Items.LECTERN)) {
            return null;
        }
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return tag != null && tag.getIntArray(MARKER).isPresent() ? UUIDUtil.uuidFromIntArray(tag.getIntArray(MARKER).orElse(new int[4])) : null;
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!((Boolean)RecruitsVillagesConfig.FACTION_LEDGER_ENABLED.get()).booleanValue()) {
            return;
        }
        if (!event.getPlacedBlock().is(Blocks.LECTERN)) {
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
        if (!placer.getUUID().equals(faction.getOwnerUuid())) {
            FactionLedger.refuse(event, placer, "Only " + faction.getName() + "'s owner can place its Ledger.");
            return;
        }
        if (!RecruitsFactionBridge.ownsChunkAt(faction, new ChunkPos(pos.getX() >> 4, pos.getZ() >> 4))) {
            FactionLedger.refuse(event, placer, "The " + faction.getName() + " Ledger can only be placed inside your faction's claim. Claim a chunk here first.");
            return;
        }
        faction.setLedgerPos(pos);
        faction.setCenterPos(pos);
        LivingVillagesSavedData.get(level).setDirty();
        FactionLedger.placeLedgerBook(level, faction, pos);
        placer.sendSystemMessage((Component)Component.literal((String)("Ledger placed \u2014 right-click it to open " + faction.getName() + "'s screen.")).withStyle(ChatFormatting.GREEN));
    }

    @Nullable
    private static UUID heldLedgerFactionId(Player placer) {
        UUID main = FactionLedger.ledgerFactionId(placer.getItemInHand(InteractionHand.MAIN_HAND));
        return main != null ? main : FactionLedger.ledgerFactionId(placer.getItemInHand(InteractionHand.OFF_HAND));
    }

    private static void refuse(BlockEvent.EntityPlaceEvent event, Player placer, String reason) {
        event.setCanceled(true);
        placer.sendSystemMessage((Component)Component.literal((String)reason).withStyle(ChatFormatting.RED));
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
        RVNetwork.sendTo(player2, VillageScreenData.build(level2, LivingVillagesSavedData.get(level2), faction, false, player2));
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
        if (breaker == null || !breaker.getUUID().equals(faction.getOwnerUuid())) {
            return;
        }
        BlockPos pos = event.getPos();
        BlockState st = level2.getBlockState(pos);
        if (st.is(Blocks.LECTERN) && ((Boolean)st.getValue(LecternBlock.HAS_BOOK)).booleanValue()) {
            level2.setBlock(pos, (BlockState)st.setValue((Property)LecternBlock.HAS_BOOK, (Comparable)Boolean.valueOf(false)), 35);
        }
        level2.destroyBlock(pos, false);
        ItemStack item = FactionLedger.ledgerItem(faction);
        if (!breaker.getInventory().add(item)) {
            breaker.drop(item, false);
        }
        faction.setLedgerPos(null);
        LivingVillagesSavedData.get(level2).setDirty();
        breaker.sendSystemMessage((Component)Component.literal((String)("You collected the " + faction.getName() + " Ledger.")).withStyle(ChatFormatting.GRAY));
    }

    @SubscribeEvent
    public static void onBreak(BreakBlockEvent event) {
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
        if (!level.getBlockState(pos).is(Blocks.LECTERN)) {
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

