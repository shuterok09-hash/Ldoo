package com.diego.recruitsvillages.mixin;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.item.trading.TradeSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Exposes vanilla's data-driven profession trade-set generator so Living:Settlements
 * can populate all previously earned profession tiers, matching the original behavior.
 */
@Mixin(AbstractVillager.class)
public interface AbstractVillagerTradeInvoker {
    @Invoker("addOffersFromTradeSet")
    void recruitsvillages$addOffersFromTradeSet(ServerLevel level, MerchantOffers offers,
                                                 ResourceKey<TradeSet> tradeSet);
}
