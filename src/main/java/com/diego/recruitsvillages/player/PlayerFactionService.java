/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.player;

import com.diego.recruitsvillages.compat.MusketCompat;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.LivingVillagesSavedData;
import com.diego.recruitsvillages.faction.RecruitsFactionBridge;
import com.diego.recruitsvillages.materialize.RecruitMaterializer;
import com.diego.recruitsvillages.sim.Currency;
import com.diego.recruitsvillages.sim.Economy;
import com.talhanation.recruits.FactionEvents;
import com.talhanation.recruits.RecruitEvents;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import com.talhanation.recruits.world.RecruitsFaction;
import com.talhanation.recruits.world.RecruitsGroup;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Team;

public final class PlayerFactionService {
    public static List<String> hireableTypes() {
        return Economy.recruitShortNames();
    }

    public static boolean join(ServerPlayer player, ServerLevel level, FactionData faction) {
        RecruitsFaction rf = RecruitsFactionBridge.ensureFaction(level, faction);
        if (rf == null) {
            return false;
        }
        FactionEvents.addPlayerToTeam((ServerPlayer)player, (ServerLevel)level, (String)faction.getStringID(), (String)player.getScoreboardName());
        return true;
    }

    public static int hire(ServerPlayer player, ServerLevel level, FactionData faction, String type, int count, String groupName) {
        AbstractRecruitEntity recruit;
        int cost = Economy.recruitCost(type);
        if (cost < 0) {
            return 0;
        }
        PlayerTeam team = faction.getStringID().isEmpty() ? null : level.getScoreboard().getPlayerTeam(faction.getStringID());
        RecruitsGroup group = PlayerFactionService.resolveGroup(player, groupName);
        int hired = 0;
        for (int i = 0; i < count && Currency.has((Player)player, cost) && (recruit = RecruitMaterializer.createRecruit(level, type)) != null && Currency.take((Player)player, cost); ++i) {
            recruit.setPos(player.getX(), player.getY(), player.getZ());
            recruit.setYRot(player.getYRot());
            recruit.setXRot(0.0f);
            recruit.initSpawn();
            MusketCompat.arm(recruit, type);
            recruit.setXpLevel(1);
            recruit.setShouldRest(false);
            recruit.setOwnerUUID(Optional.of(player.getUUID()));
            recruit.setIsOwned(true);
            level.addFreshEntity((Entity)recruit);
            if (team != null) {
                FactionEvents.addRecruitToTeam((AbstractRecruitEntity)recruit, (Team)team, (ServerLevel)level);
            }
            if (group != null) {
                recruit.setGroupUUID(group.getUUID());
                RecruitEvents.recruitsGroupsManager.addMember(group.getUUID(), recruit.getUUID(), level);
            }
            ++hired;
        }
        return hired;
    }

    @Nullable
    private static RecruitsGroup resolveGroup(ServerPlayer player, String groupName) {
        if (RecruitEvents.recruitsGroupsManager == null) {
            return null;
        }
        RecruitsGroup group = RecruitEvents.recruitsGroupsManager.getPlayersGroupByName((Player)player, groupName);
        if (group != null) {
            return group;
        }
        List groups = RecruitEvents.recruitsGroupsManager.getPlayerGroups((Player)player);
        return groups.isEmpty() ? null : (RecruitsGroup)groups.get(0);
    }

    public static List<String> groupNames(ServerPlayer player) {
        ArrayList<String> names = new ArrayList<String>();
        if (RecruitEvents.recruitsGroupsManager == null) {
            return names;
        }
        for (RecruitsGroup g : RecruitEvents.recruitsGroupsManager.getPlayerGroups((Player)player)) {
            names.add(g.getName());
        }
        return names;
    }

    @Nullable
    public static FactionData factionOfPlayer(ServerLevel level, ServerPlayer player) {
        Team team = player.getTeam();
        if (team == null) {
            return null;
        }
        String teamName = team.getName();
        LivingVillagesSavedData data = LivingVillagesSavedData.get(level);
        for (FactionData f : data.getFactions()) {
            if (!teamName.equals(f.getStringID())) continue;
            return data.getCapital(f);
        }
        return null;
    }

    @Nullable
    public static FactionData nearestVillage(ServerLevel level, ServerPlayer player) {
        double range = (Double)RecruitsVillagesConfig.JOIN_RANGE.get();
        double rangeSqr = range * range;
        FactionData best = null;
        double bestSqr = Double.MAX_VALUE;
        for (FactionData f : LivingVillagesSavedData.get(level).getFactions()) {
            double d = player.distanceToSqr((double)f.getCenterPos().getX() + 0.5, (double)f.getCenterPos().getY(), (double)f.getCenterPos().getZ() + 0.5);
            if (!(d <= rangeSqr) || !(d < bestSqr)) continue;
            bestSqr = d;
            best = f;
        }
        return best;
    }

    private PlayerFactionService() {
    }
}

