/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.compat;

import com.diego.recruitsvillages.RecruitsVillages;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.fml.ModList;

public final class CorpseCompat {
    private static final String CORPSE_MODID = "corpse";
    private static final String CORPSE_ENTITY = "de.maxhenkel.corpse.entities.CorpseEntity";
    private static final String DEATH = "de.maxhenkel.corpse.corelib.death.Death";
    private static final boolean AVAILABLE;
    private static Class<?> corpseClass;
    private static Method mGetDeath;
    private static Method mMainInv;
    private static Method mArmorInv;
    private static Method mOffhandInv;
    private static Method mAdditional;

    public static boolean isAvailable() {
        return AVAILABLE;
    }

    public static boolean isCorpse(Entity e) {
        return AVAILABLE && corpseClass.isInstance(e);
    }

    public static List<Entity> corpsesIn(ServerLevel level, AABB box) {
        if (!AVAILABLE) {
            return List.of();
        }
        return level.getEntitiesOfClass(Entity.class, box, CorpseCompat::isCorpse);
    }

    public static int clearCorpsesIn(ServerLevel level, AABB box) {
        int n = 0;
        for (Entity corpse : CorpseCompat.corpsesIn(level, box)) {
            corpse.discard();
            ++n;
        }
        return n;
    }

    @Nullable
    public static List<List<ItemStack>> lootLists(Entity corpse) {
        if (!AVAILABLE || !corpseClass.isInstance(corpse)) {
            return null;
        }
        try {
            Object death = mGetDeath.invoke((Object)corpse, new Object[0]);
            if (death == null) {
                return null;
            }
            ArrayList<List<ItemStack>> lists = new ArrayList<List<ItemStack>>(4);
            lists.add((List)mMainInv.invoke(death, new Object[0]));
            lists.add((List)mArmorInv.invoke(death, new Object[0]));
            lists.add((List)mOffhandInv.invoke(death, new Object[0]));
            lists.add((List)mAdditional.invoke(death, new Object[0]));
            return lists;
        }
        catch (Throwable t) {
            RecruitsVillages.LOGGER.debug("Failed to read a corpse's inventory", t);
            return null;
        }
    }

    private CorpseCompat() {
    }

    static {
        boolean ok = false;
        try {
            if (ModList.get().isLoaded(CORPSE_MODID)) {
                corpseClass = Class.forName(CORPSE_ENTITY);
                Class<?> deathClass = Class.forName(DEATH);
                mGetDeath = corpseClass.getMethod("getDeath", new Class[0]);
                mMainInv = deathClass.getMethod("getMainInventory", new Class[0]);
                mArmorInv = deathClass.getMethod("getArmorInventory", new Class[0]);
                mOffhandInv = deathClass.getMethod("getOffHandInventory", new Class[0]);
                mAdditional = deathClass.getMethod("getAdditionalItems", new Class[0]);
                ok = true;
                RecruitsVillages.LOGGER.info("Corpse mod detected \u2014 recruits will scavenge corpses.");
            }
        }
        catch (Throwable t) {
            RecruitsVillages.LOGGER.warn("Corpse mod is present but its API didn't match; integration disabled.", t);
            ok = false;
        }
        AVAILABLE = ok;
    }
}

