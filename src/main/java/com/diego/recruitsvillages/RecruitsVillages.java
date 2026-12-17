package com.diego.recruitsvillages;

import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.network.RVNetwork;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

@Mod(RecruitsVillages.MODID)
public final class RecruitsVillages {
    public static final String MODID = "recruitsvillages";
    public static final Logger LOGGER = LogUtils.getLogger();

    public RecruitsVillages(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.SERVER, RecruitsVillagesConfig.SPEC);
        modEventBus.addListener(RVNetwork::register);
        LOGGER.info("Living:Settlements by Sosiska loaded.");
    }
}
