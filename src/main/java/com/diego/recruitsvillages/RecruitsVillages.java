/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages;

import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.network.RVNetwork;
import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.IConfigSpec;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(value="recruitsvillages")
public class RecruitsVillages {
    public static final String MODID = "recruitsvillages";
    public static final Logger LOGGER = LogUtils.getLogger();

    public RecruitsVillages(FMLJavaModLoadingContext context) {
        context.registerConfig(ModConfig.Type.SERVER, (IConfigSpec)RecruitsVillagesConfig.SPEC);
        RVNetwork.register();
        LOGGER.info("Recruits: Living Villages loaded.");
    }
}

