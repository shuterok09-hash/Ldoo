/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.materialize;






import java.util.List;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.server.network.Filterable;
import net.minecraft.core.component.DataComponents;
import net.neoforged.fml.common.EventBusSubscriber;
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
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid="recruitsvillages")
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
        level.getPoiManager().remove(lectern);
        BlockState state = level.getBlockState(lectern);
        if (((Boolean)state.getValue(LecternBlock.HAS_BOOK)).booleanValue()) {
            return;
        }
        LecternBlock.tryPlaceBook(null, (Level)level, (BlockPos)lectern, (BlockState)state, (ItemStack)TownHallLectern.ledgerBook(faction));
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
        RVNetwork.sendTo(player2, VillageScreenData.build(level2, LivingVillagesSavedData.get(level2), faction, false, player2));
    }

    @SubscribeEvent
    public static void onBreak(BreakBlockEvent event) {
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
        if (!level.getBlockState(pos).is(Blocks.LECTERN)) {
            return null;
        }
        Vec3i size = StructurePlacer.footprintOf(level, TOWN_HALL);
        int hx = size.getX() / 2 + 1;
        int hz = size.getZ() / 2 + 1;
        for (FactionData faction : LivingVillagesSavedData.get(level).getFactions()) {
            BlockPos c = faction.getCenterPos();
            int baseY = TownHallLectern.townHallY(faction);
            if (Math.abs(pos.getX() - c.getX()) > hx || Math.abs(pos.getZ() - c.getZ()) > hz || pos.getY() < baseY - 2 || pos.getY() > baseY + size.getY() + 2) continue;
            return faction;
        }
        return null;
    }

    @Nullable
    private static BlockPos findLectern(ServerLevel level, FactionData faction) {
        BlockPos center = faction.getCenterPos();
        int baseY = TownHallLectern.townHallY(faction);
        Vec3i size = StructurePlacer.footprintOf(level, TOWN_HALL);
        int hx = size.getX() / 2 + 1;
        int hz = size.getZ() / 2 + 1;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dy = -2; dy <= size.getY() + 2; ++dy) {
            for (int dx = -hx; dx <= hx; ++dx) {
                for (int dz = -hz; dz <= hz; ++dz) {
                    m.set(center.getX() + dx, baseY + dy, center.getZ() + dz);
                    if (!level.getBlockState((BlockPos)m).is(Blocks.LECTERN)) continue;
                    return m.immutable();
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
        return faction.getCenterPos().getY();
    }

    public static ItemStack ledgerBook(FactionData faction) {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        String title = faction.getName() + " Ledger";
        if (title.length() > 32) {
            title = title.substring(0, 32);
        }
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(
                Filterable.passThrough(title),
                "Village Steward",
                0,
                List.of(Filterable.passThrough(Component.literal(
                        "The ledger of " + faction.getName()
                        + ".\n\nThis lectern is the village terminal — right-click it to review the village."
                ))),
                true
        ));
        return book;
    }

    private TownHallLectern() {
    }
}

