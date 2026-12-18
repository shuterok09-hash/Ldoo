/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.war;



import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import com.diego.recruitsvillages.RecruitsVillages;
import com.diego.recruitsvillages.compat.CorpseCompat;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.LivingVillagesSavedData;
import com.diego.recruitsvillages.data.RecruitUnit;
import com.diego.recruitsvillages.data.StructureSlot;
import com.diego.recruitsvillages.faction.RecruitsFactionBridge;
import com.diego.recruitsvillages.materialize.ArmourTrim;
import com.diego.recruitsvillages.materialize.Chunks;
import com.diego.recruitsvillages.materialize.LeaderAI;
import com.diego.recruitsvillages.materialize.LiveEffects;
import com.diego.recruitsvillages.materialize.MaterializationManager;
import com.diego.recruitsvillages.materialize.Mounts;
import com.diego.recruitsvillages.materialize.RecruitMaterializer;
import com.diego.recruitsvillages.materialize.SafeSpawn;
import com.diego.recruitsvillages.materialize.Shields;
import com.diego.recruitsvillages.player.PlayerFactionService;
import com.diego.recruitsvillages.sim.Currency;
import com.diego.recruitsvillages.sim.Leveling;
import com.diego.recruitsvillages.sim.Population;
import com.diego.recruitsvillages.sim.Relations;
import com.diego.recruitsvillages.sim.Stores;
import com.diego.recruitsvillages.war.AbstractCombat;
import com.talhanation.recruits.ClaimEvents;
import com.talhanation.recruits.FactionEvents;
import com.talhanation.recruits.RecruitEvents;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import com.talhanation.recruits.world.RecruitsClaim;
import com.talhanation.recruits.world.RecruitsDiplomacyManager;
import com.talhanation.recruits.world.RecruitsFaction;
import com.talhanation.recruits.world.RecruitsGroup;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class WarManager {
    private static final List<War> WARS = new ArrayList<War>();
    private static final Map<UUID, War> ENTITY_WAR = new HashMap<UUID, War>();
    private static final Map<UUID, War> ENTITY_MUSTER = new HashMap<UUID, War>();
    private static int siegeSyncCounter;
    private static final List<AbstractSiege> ABSTRACT_SIEGES;
    private static final Map<UUID, Long> DECLARE_COOLDOWNS;
    private static final Map<UUID, TpHomeOffer> PENDING_TPHOME;
    private static final Map<UUID, BlockPos> LAST_SEEN;
    private static final List<CorpseCleanup> CORPSE_CLEANUPS;
    private static final Map<UUID, GarrisonOffer> PENDING_GARRISON;

    /**
     * Clears runtime-only war state before a new server instance starts in this JVM.
     * Live and abstract battles are intentionally not persisted; keeping these static
     * collections across integrated-server world switches would leak the previous
     * world's UUIDs and ServerLevel references into the next world.
     */
    public static void resetRuntimeState() {
        WARS.clear();
        ENTITY_WAR.clear();
        ENTITY_MUSTER.clear();
        ABSTRACT_SIEGES.clear();
        DECLARE_COOLDOWNS.clear();
        PENDING_TPHOME.clear();
        LAST_SEEN.clear();
        CORPSE_CLEANUPS.clear();
        PENDING_GARRISON.clear();
        siegeSyncCounter = 0;
    }

    public static int minWarRecruits() {
        return (Integer)RecruitsVillagesConfig.WAR_MIN_RECRUITS.get();
    }

    public static boolean canWageWar(FactionData village) {
        return village.getRecruitCount() >= WarManager.minWarRecruits();
    }

    public static boolean isBesieged(UUID villageId) {
        for (War w : WARS) {
            if (!w.active || !w.defender.equals(villageId)) continue;
            return true;
        }
        for (AbstractSiege s : ABSTRACT_SIEGES) {
            if (!s.defenderId.equals(villageId)) continue;
            return true;
        }
        return false;
    }

    public static boolean warBetween(UUID a, UUID b) {
        for (War war : WARS) {
            boolean aDefends;
            boolean aAttacks = war.attackerVillages.contains(a) || war.attacker.equals(a);
            boolean bDefends = war.defenderVillages.contains(b) || war.defender.equals(b);
            boolean bAttacks = war.attackerVillages.contains(b) || war.attacker.equals(b);
            boolean bl = aDefends = war.defenderVillages.contains(a) || war.defender.equals(a);
            if ((!aAttacks || !bDefends) && (!bAttacks || !aDefends)) continue;
            return true;
        }
        return false;
    }

    public static boolean isAtWar(UUID villageId) {
        for (War w : WARS) {
            if (!w.defender.equals(villageId) && !w.attackerVillages.contains(villageId) && !w.defenderVillages.contains(villageId)) continue;
            return true;
        }
        for (AbstractSiege s : ABSTRACT_SIEGES) {
            if (!s.attackerId.equals(villageId) && !s.defenderId.equals(villageId)) continue;
            return true;
        }
        return false;
    }

    @Nullable
    public static DeployBinding deployBinding(ServerLevel level, UUID villageId) {
        for (War w : WARS) {
            FactionData contested;
            if (!w.active || (contested = WarManager.data(level).getFaction(w.defender)) == null) continue;
            if (w.attackerVillages.contains(villageId)) {
                return new DeployBinding(contested.getCenterPos(), new HashSet<UUID>(w.committedByVillage.getOrDefault(villageId, Set.of())));
            }
            if (!w.defenderVillages.contains(villageId) || villageId.equals(w.defender)) continue;
            return new DeployBinding(contested.getCenterPos(), new HashSet<UUID>(w.reinforcementsByVillage.getOrDefault(villageId, Set.of())));
        }
        return null;
    }

    private static void musterAttackers(ServerLevel level, War war) {
        double frac = (Double)RecruitsVillagesConfig.COMMITTED_FRACTION.get();
        for (UUID villageId : war.attackerVillages) {
            FactionData village = WarManager.data(level).getFaction(villageId);
            if (village == null || !MaterializationManager.isMaterialized(villageId) || !WarManager.canWageWar(village) || war.restrictSupport && !war.supportVillages.contains(villageId)) continue;
            List<AbstractRecruitEntity> present = WarManager.factionRecruits(level, village);
            WarManager.floatLeaderFirst(village, present);
            int called = (int)Math.ceil((double)present.size() * frac);
            Set muster = war.musterByVillage.computeIfAbsent(villageId, k -> new HashSet());
            for (int i = 0; i < present.size() && i < called; ++i) {
                UUID id = present.get(i).getUUID();
                muster.add(id);
                ENTITY_MUSTER.put(id, war);
            }
        }
    }

    public static boolean isMustered(UUID entityId) {
        War w = ENTITY_MUSTER.get(entityId);
        return w != null && !w.active && WARS.contains(w);
    }

    private static void clearMuster(War war) {
        for (Set<UUID> muster : war.musterByVillage.values()) {
            muster.forEach(ENTITY_MUSTER::remove);
        }
        war.musterByVillage.clear();
    }

    public static void settleDematerializedSiege(ServerLevel level, UUID villageId) {
        War war = WarManager.activeWarInvolving(villageId);
        if (war == null) {
            return;
        }
        if (WarManager.anyPlayerNearWar(level, war)) {
            return;
        }
        FactionData attacker = WarManager.data(level).getFaction(war.attacker);
        FactionData defender = WarManager.data(level).getFaction(war.defender);
        HashSet<UUID> involved = new HashSet<UUID>();
        involved.add(war.defender);
        involved.addAll(war.attackerVillages);
        involved.addAll(war.defenderVillages);
        WarManager.endWar(level, war);
        for (UUID id : involved) {
            FactionData v = WarManager.data(level).getFaction(id);
            if (v == null || !MaterializationManager.isManaged(id)) continue;
            MaterializationManager.dematerialize(v);
        }
        if (attacker != null && defender != null) {
            RecruitsVillages.LOGGER.info("A siege left render distance \u2014 settling '{}' vs '{}' by math on the survivors", (Object)WarManager.data(level).getCapital(attacker).getName(), (Object)defender.getName());
            WarManager.resolveAbstract(level, attacker, defender);
        }
    }

    @Nullable
    private static War activeWarInvolving(UUID villageId) {
        for (War w : WARS) {
            if (!w.active || !w.defender.equals(villageId) && !w.attackerVillages.contains(villageId) && !w.defenderVillages.contains(villageId)) continue;
            return w;
        }
        return null;
    }

    private static boolean anyPlayerNearWar(ServerLevel level, War war) {
        HashSet<UUID> involved = new HashSet<UUID>();
        involved.add(war.defender);
        involved.addAll(war.attackerVillages);
        involved.addAll(war.defenderVillages);
        double r = (Double)RecruitsVillagesConfig.MATERIALIZE_RADIUS.get() + (Double)RecruitsVillagesConfig.DEMATERIALIZE_BUFFER.get();
        double rSq = r * r;
        for (UUID id : involved) {
            FactionData v = WarManager.data(level).getFaction(id);
            if (v == null) continue;
            BlockPos c = v.getCenterPos();
            for (ServerPlayer p : level.players()) {
                if (!(p.distanceToSqr((double)c.getX() + 0.5, (double)c.getY(), (double)c.getZ() + 0.5) <= rSq)) continue;
                return true;
            }
        }
        return false;
    }

    public static boolean declareWar(ServerLevel level, FactionData attacker, FactionData defender, @Nullable ServerPlayer initiator) {
        return WarManager.declareWar(level, attacker, defender, initiator, null, null);
    }

    public static boolean declareWar(ServerLevel level, FactionData attacker, FactionData defender, @Nullable ServerPlayer initiator, @Nullable Set<UUID> committedGroups, @Nullable Set<UUID> supportVillages) {
        boolean respectCooldown;
        if (attacker.getId().equals(defender.getId())) {
            return false;
        }
        FactionData attackerCapital = WarManager.data(level).getCapital(attacker);
        if (defender.getFactionId().equals(attackerCapital.getId())) {
            return false;
        }
        if (WarManager.isAtWar(attacker.getId()) || WarManager.isAtWar(defender.getId())) {
            return false;
        }
        if (!attacker.isPlayerFaction() && !WarManager.canWageWar(attacker)) {
            return false;
        }
        if (defender.isPlayerFaction()) {
            return false;
        }
        boolean bl = respectCooldown = initiator == null || (Boolean)RecruitsVillagesConfig.PLAYER_WAR_RESPECTS_COOLDOWN.get() != false;
        if (respectCooldown && WarManager.onDeclareCooldown(level, attacker)) {
            if (initiator != null) {
                initiator.sendSystemMessage((Component)Component.literal((String)"Your faction is still regrouping from its last war \u2014 you can't declare another yet.").withStyle(ChatFormatting.YELLOW));
            }
            return false;
        }
        if (FactionEvents.recruitsDiplomacyManager == null) {
            return false;
        }
        RecruitsFactionBridge.ensureFaction(level, attacker);
        RecruitsFactionBridge.ensureFaction(level, defender);
        FactionData defenderCapital = WarManager.data(level).getCapital(defender);
        if (Relations.status(attackerCapital, defenderCapital) == 1) {
            WarManager.data(level).recordBetrayal(defenderCapital.getId(), attackerCapital.getId(), level.getGameTime());
            WarManager.broadcast(level, (Component)Component.literal((String)(attackerCapital.getName() + " has broken its alliance with " + defenderCapital.getName() + "!")).withStyle(ChatFormatting.RED));
        }
        War war = new War(attacker.getId(), attackerCapital.getId(), defender.getId(), initiator == null ? null : initiator.getUUID());
        for (FactionData v : WarManager.data(level).getFactionVillages(attacker)) {
            war.attackerVillages.add(v.getId());
        }
        for (FactionData v : WarManager.data(level).getFactionVillages(defender)) {
            war.defenderVillages.add(v.getId());
        }
        WarManager.enlistAllies(level, war, attackerCapital, war.attackerVillages);
        WarManager.enlistAllies(level, war, WarManager.data(level).getCapital(defender), war.defenderVillages);
        if (committedGroups != null) {
            war.committedGroups.addAll(committedGroups);
            war.restrictGroups = true;
        }
        if (supportVillages != null) {
            war.supportVillages.addAll(supportVillages);
            war.restrictSupport = true;
        }
        war.battlePos = BlockPos.containing((Position)SafeSpawn.around(level, WarManager.anchorOf(defender), 0, 1));
        war.deadlineMillis = System.currentTimeMillis() + (long)((Integer)RecruitsVillagesConfig.ACCEPT_WINDOW_SECONDS.get()).intValue() * 1000L;
        if (initiator != null) {
            war.participants.add(initiator.getUUID());
        }
        WARS.add(war);
        WarManager.musterAttackers(level, war);
        WarManager.announce(level, attacker, defender);
        WarManager.promptMembers(level, attacker, defender);
        WarManager.promptDefenders(level, defender);
        LiveEffects.ringTownHallBell(level, defender.getCenterPos());
        return true;
    }

    private static void promptMembers(ServerLevel level, FactionData attacker, FactionData defender) {
        if (FactionEvents.recruitsFactionManager == null) {
            return;
        }
        int seconds = (Integer)RecruitsVillagesConfig.ACCEPT_WINDOW_SECONDS.get();
        MutableComponent yes = Component.literal((String)"[Yes]").withStyle(s -> s.withColor(ChatFormatting.GREEN).withClickEvent(new ClickEvent.RunCommand("/rvwar accept")).withHoverEvent(new HoverEvent.ShowText(Component.literal((String)"Deploy with your army when the timer ends"))));
        MutableComponent no = Component.literal((String)"[No]").withStyle(s -> s.withColor(ChatFormatting.RED).withClickEvent(new ClickEvent.RunCommand("/rvwar decline")).withHoverEvent(new HoverEvent.ShowText(Component.literal((String)"Sit this one out"))));
        MutableComponent prompt = Component.literal((String)("Your army goes to war with " + defender.getName() + " in " + seconds + "s. Join? ")).withStyle(ChatFormatting.GOLD).append((Component)yes).append((Component)Component.literal((String)" ")).append((Component)no);
        for (ServerPlayer member : FactionEvents.recruitsFactionManager.getPlayersInTeam(attacker.getStringID(), level)) {
            member.sendSystemMessage((Component)prompt);
        }
    }

    private static void promptDefenders(ServerLevel level, FactionData defenderVillage) {
        if (FactionEvents.recruitsFactionManager == null) {
            return;
        }
        MutableComponent help = Component.literal((String)"[Help defend]").withStyle(s -> s.withColor(ChatFormatting.AQUA).withClickEvent(new ClickEvent.RunCommand("/rvwar defend")).withHoverEvent(new HoverEvent.ShowText(Component.literal((String)("Teleport to " + defenderVillage.getName() + " and help defend it")))));
        MutableComponent prompt = Component.literal((String)(defenderVillage.getName() + " is under attack! ")).withStyle(ChatFormatting.RED).append((Component)help);
        for (ServerPlayer member : FactionEvents.recruitsFactionManager.getPlayersInTeam(defenderVillage.getStringID(), level)) {
            member.sendSystemMessage((Component)prompt);
        }
    }

    @Nullable
    private static War defendableWarFor(ServerLevel level, ServerPlayer player) {
        String team;
        String string = team = player.getTeam() == null ? null : player.getTeam().getName();
        if (team == null || team.isEmpty()) {
            return null;
        }
        for (War w : WARS) {
            FactionData defVillage = WarManager.data(level).getFaction(w.defender);
            if (defVillage == null || !team.equals(defVillage.getStringID())) continue;
            return w;
        }
        return null;
    }

    @Nullable
    public static FactionData defendingVillage(ServerLevel level, ServerPlayer player) {
        War war = WarManager.defendableWarFor(level, player);
        return war == null ? null : WarManager.data(level).getFaction(war.defender);
    }

    public static int requestDefend(ServerLevel level, ServerPlayer player) {
        War war = WarManager.defendableWarFor(level, player);
        if (war == null) {
            return 0;
        }
        FactionData faction = PlayerFactionService.factionOfPlayer(level, player);
        if (faction != null && faction.isPlayerFaction()) {
            return 2;
        }
        WarManager.joinDefense(level, player, war, null);
        return 1;
    }

    public static boolean joinDefenseWithGroups(ServerLevel level, ServerPlayer player, Set<UUID> groups) {
        War war = WarManager.defendableWarFor(level, player);
        if (war == null) {
            return false;
        }
        WarManager.joinDefense(level, player, war, groups);
        return true;
    }

    private static void joinDefense(ServerLevel level, ServerPlayer player, War war, @Nullable Set<UUID> groups) {
        FactionData defVillage = WarManager.data(level).getFaction(war.defender);
        if (defVillage == null) {
            return;
        }
        MaterializationManager.materialize(level, defVillage);
        BlockPos hall = WarManager.anchorOf(defVillage);
        List<AbstractRecruitEntity> troops = WarManager.personalRecruits(level, player);
        war.defenceParticipants.add(player.getUUID());
        Vec3 pp = SafeSpawn.around(level, hall, 0, 2);
        player.teleportTo(level, pp.x, pp.y, pp.z, java.util.Set.of(), player.getYRot(), player.getXRot(), false);
        int claimRadius = ((Integer)RecruitsVillagesConfig.CLAIM_RADIUS_CHUNKS.get() * 2 + 1) * 8;
        int slot = 1;
        int deployed = 0;
        for (AbstractRecruitEntity r : troops) {
            if (groups != null && !WarManager.inGroupSet(r, groups)) continue;
            Vec3 pos = SafeSpawn.around(level, hall, slot++, slot + 1);
            r.teleportTo(pos.x, pos.y, pos.z);
            Mounts.follow(level, r);
            war.defencePersonalForce.add(r.getUUID());
            war.defenderForce.add(r.getUUID());
            ENTITY_WAR.put(r.getUUID(), war);
            r.setHomeTo(hall, claimRadius);
            r.setMovePos(hall);
            r.setShouldMovePos(true);
            ++deployed;
        }
        player.sendSystemMessage((Component)Component.literal((String)("You joined the defence of " + defVillage.getName() + " with " + deployed + " troop(s)!")).withStyle(ChatFormatting.AQUA));
    }

    private static boolean inGroupSet(AbstractRecruitEntity recruit, Set<UUID> groups) {
        return recruit.getGroupUUID().map(groups::contains).orElse(false);
    }

    private static void promptRecall(ServerLevel level, War war) {
        FactionData attackerVillage = WarManager.data(level).getFaction(war.attacker);
        BlockPos attackerHome = attackerVillage != null ? WarManager.anchorOf(attackerVillage) : null;
        WarManager.promptRecallSide(level, war.participants, war.personalForce, attackerHome, attackerHome);
        FactionData defVillage = WarManager.data(level).getFaction(war.defender);
        BlockPos defenderFallback = defVillage != null ? WarManager.anchorOf(defVillage) : null;
        WarManager.promptRecallSide(level, war.defenceParticipants, war.defencePersonalForce, null, defenderFallback);
    }

    private static void promptRecallSide(ServerLevel level, Set<UUID> participants, Set<UUID> personalForce, @Nullable BlockPos sharedHome, @Nullable BlockPos fallbackHome) {
        HashSet<UUID> livingOwners = new HashSet<>();
        for (UUID playerId : participants) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(playerId);
            if (player == null) {
                continue;
            }
            BlockPos home = sharedHome != null ? sharedHome : WarManager.ownerHome(level, player);
            if (home == null) {
                continue;
            }
            livingOwners.add(playerId);
            List<UUID> ownedTroops = new ArrayList<>();
            for (UUID recruitId : personalForce) {
                Entity entity = level.getEntity(recruitId);
                if (entity instanceof AbstractRecruitEntity recruit
                        && recruit.isAlive()
                        && playerId.equals(recruit.getOwnerUUID())) {
                    ownedTroops.add(recruitId);
                }
            }
            PENDING_TPHOME.put(playerId, new TpHomeOffer(home, ownedTroops, System.currentTimeMillis() + 300000L));
            WarManager.promptTeleportHome(player);
        }
        if (fallbackHome != null) {
            level.getChunk(fallbackHome.getX() >> 4, fallbackHome.getZ() >> 4);
        }
        int slot = 0;
        for (UUID recruitId : personalForce) {
            Entity entity = level.getEntity(recruitId);
            if (!(entity instanceof AbstractRecruitEntity recruit) || !recruit.isAlive()) {
                continue;
            }
            UUID owner = recruit.getOwnerUUID();
            if ((owner != null && livingOwners.contains(owner)) || fallbackHome == null) {
                continue;
            }
            WarManager.teleportRecruitHome(level, recruit, fallbackHome, slot++);
        }
    }

    private static void promptTeleportHome(ServerPlayer p) {
        MutableComponent yes = Component.literal((String)"[Yes]").withStyle(s -> s.withColor(ChatFormatting.GREEN).withClickEvent(new ClickEvent.RunCommand("/rvtphome yes")).withHoverEvent(new HoverEvent.ShowText(Component.literal((String)"Teleport you and your troops home"))));
        MutableComponent no = Component.literal((String)"[No]").withStyle(s -> s.withColor(ChatFormatting.RED).withClickEvent(new ClickEvent.RunCommand("/rvtphome no")).withHoverEvent(new HoverEvent.ShowText(Component.literal((String)"Stay here with your troops"))));
        p.sendSystemMessage((Component)Component.literal((String)"Would you like to teleport back to your home faction? ").withStyle(ChatFormatting.GOLD).append((Component)yes).append((Component)Component.literal((String)" ")).append((Component)no));
    }

    @Nullable
    private static BlockPos ownerHome(ServerLevel level, ServerPlayer p) {
        FactionData fac = PlayerFactionService.factionOfPlayer(level, p);
        return fac == null ? null : WarManager.anchorOf(fac);
    }

    private static void teleportRecruitHome(ServerLevel level, AbstractRecruitEntity r, BlockPos home, int slot) {
        Vec3 pos = SafeSpawn.around(level, home, slot, slot + 1);
        r.teleportTo(pos.x, pos.y, pos.z);
        Mounts.follow(level, r);
        WarManager.clearWarState(r);
    }

    public static boolean teleportHome(ServerLevel level, ServerPlayer player, boolean yes) {
        TpHomeOffer offer = PENDING_TPHOME.remove(player.getUUID());
        if (offer == null) {
            return false;
        }
        if (!yes) {
            player.sendSystemMessage((Component)Component.literal((String)"You stay with your troops.").withStyle(ChatFormatting.GRAY));
            return true;
        }
        if (System.currentTimeMillis() > offer.expiryMillis()) {
            return true;
        }
        BlockPos home = offer.home();
        ArrayList<AbstractRecruitEntity> troops = new ArrayList<AbstractRecruitEntity>();
        for (UUID uUID : offer.recruitIds()) {
            AbstractRecruitEntity r;
            Entity entity = level.getEntity(uUID);
            if (!(entity instanceof AbstractRecruitEntity) || !(r = (AbstractRecruitEntity)entity).isAlive()) continue;
            troops.add(r);
        }
        level.getChunk(home.getX() >> 4, home.getZ() >> 4);
        int slot = 1;
        for (AbstractRecruitEntity r : troops) {
            WarManager.teleportRecruitHome(level, r, home, slot++);
        }
        Vec3 vec3 = SafeSpawn.around(level, home, 0, 2);
        player.teleportTo(level, vec3.x, vec3.y, vec3.z, java.util.Set.of(), player.getYRot(), player.getXRot(), false);
        player.sendSystemMessage((Component)Component.literal((String)"Teleported home with your troops.").withStyle(ChatFormatting.GREEN));
        return true;
    }

    public static boolean accept(ServerLevel level, ServerPlayer player) {
        War war = WarManager.pendingWarForMember(level, player);
        if (war == null) {
            return false;
        }
        war.participants.add(player.getUUID());
        player.sendSystemMessage((Component)Component.literal((String)"You'll deploy with the army when the timer ends.").withStyle(ChatFormatting.GREEN));
        return true;
    }

    public static boolean decline(ServerLevel level, ServerPlayer player) {
        War war = WarManager.pendingWarForMember(level, player);
        if (war == null) {
            return false;
        }
        war.participants.remove(player.getUUID());
        player.sendSystemMessage((Component)Component.literal((String)"You sit this war out.").withStyle(ChatFormatting.GRAY));
        return true;
    }

    @Nullable
    private static War pendingWarForMember(ServerLevel level, ServerPlayer player) {
        String teamName;
        String string = teamName = player.getTeam() == null ? null : player.getTeam().getName();
        if (teamName == null) {
            return null;
        }
        for (War war : WARS) {
            FactionData attacker;
            if (war.active || (attacker = WarManager.data(level).getFaction(war.attacker)) == null || !teamName.equals(attacker.getStringID())) continue;
            return war;
        }
        return null;
    }

    public static void tick(ServerLevel level) {
        WarManager.processCorpseCleanups();
        if (WARS.isEmpty()) {
            return;
        }
        if (++siegeSyncCounter >= 10) {
            siegeSyncCounter = 0;
            WarManager.syncSiegeBars(level);
        }
        long now = System.currentTimeMillis();
        long timeout = (long)((Integer)RecruitsVillagesConfig.WAR_TIMEOUT_SECONDS.get()).intValue() * 1000L;
        for (War war : new ArrayList<War>(WARS)) {
            FactionData defender;
            FactionData attacker;
            if (!war.active) {
                if (now < war.deadlineMillis) continue;
                WarManager.startBattle(level, war);
                continue;
            }
            war.attackerForce.removeIf(id -> WarManager.pruneIfGone(level, id));
            war.defenderForce.removeIf(id -> WarManager.pruneIfGone(level, id));
            war.participants.removeIf(pid -> level.getServer().getPlayerList().getPlayer(pid) == null);
            war.defenceParticipants.removeIf(pid -> level.getServer().getPlayerList().getPlayer(pid) == null);
            if (!WarManager.settled(war, now)) continue;
            int floor = (Integer)RecruitsVillagesConfig.WAR_RETREAT_RECRUITS.get();
            if (war.attackerForce.size() < floor) {
                RecruitsVillages.LOGGER.info("War on '{}': assault broken off \u2014 {} attacker(s) left, needs {}", new Object[]{WarManager.nameOf(level, war.defender), war.attackerForce.size(), floor});
                WarManager.recallForcesHome(level, war);
                WarManager.endWar(level, war);
                attacker = WarManager.data(level).getFaction(war.attacker);
                defender = WarManager.data(level).getFaction(war.defender);
                if (attacker == null || defender == null) continue;
                WarManager.repel(level, war, attacker, defender);
                continue;
            }
            WarManager.checkAttackerWipe(level, war);
            if (!WARS.contains(war)) continue;
            WarManager.checkDefenderWipe(level, war);
            if (!WARS.contains(war)) continue;
            if (war.undeclared && WarManager.stillUnderSiege(level, war.defender)) {
                war.activeSinceMillis = now;
            }
            if (now - war.activeSinceMillis <= timeout) continue;
            WarManager.recallForcesHome(level, war);
            WarManager.endWar(level, war);
            attacker = WarManager.data(level).getFaction(war.attacker);
            defender = WarManager.data(level).getFaction(war.defender);
            if (attacker == null || defender == null) continue;
            WarManager.repel(level, war, attacker, defender);
        }
    }

    private static boolean stillUnderSiege(ServerLevel level, UUID villageId) {
        if (ClaimEvents.recruitsClaimManager == null) {
            return false;
        }
        FactionData village = WarManager.data(level).getFaction(villageId);
        if (village == null) {
            return false;
        }
        RecruitsClaim claim = ClaimEvents.recruitsClaimManager.getClaim(ChunkPos.containing(village.getCenterPos()));
        return claim != null && claim.isUnderSiege;
    }

    private static void syncSiegeBars(ServerLevel level) {
        if (ClaimEvents.recruitsClaimManager == null) {
            return;
        }
        for (War war : WARS) {
            RecruitsClaim claim;
            FactionData defender;
            if (!war.active || (defender = WarManager.data(level).getFaction(war.defender)) == null || (claim = ClaimEvents.recruitsClaimManager.getClaim(ChunkPos.containing(defender.getCenterPos()))) == null) continue;
            ClaimEvents.recruitsClaimManager.broadcastClaimUpdateToAll(level, claim);
        }
    }

    private static boolean pruneIfGone(ServerLevel level, UUID id) {
        LivingEntity le;
        Entity entity = level.getEntity(id);
        if (entity instanceof LivingEntity && (le = (LivingEntity)entity).isAlive()) {
            LAST_SEEN.put(id, le.blockPosition());
            return false;
        }
        BlockPos last = LAST_SEEN.get(id);
        if (last != null && !level.getChunkSource().hasChunk(last.getX() >> 4, last.getZ() >> 4)) {
            return false;
        }
        if (entity != null) {
            return false;
        }
        ENTITY_WAR.remove(id);
        LAST_SEEN.remove(id);
        return true;
    }

    private static boolean settled(War war, long now) {
        return now - war.activeSinceMillis >= (long)((Integer)RecruitsVillagesConfig.SIEGE_GRACE_SECONDS.get()).intValue() * 1000L;
    }

    private static String nameOf(ServerLevel level, UUID villageId) {
        FactionData v = WarManager.data(level).getFaction(villageId);
        return v != null ? v.getName() : String.valueOf(villageId);
    }

    private static void startBattle(ServerLevel level, War war) {
        FactionData attacker = WarManager.data(level).getFaction(war.attacker);
        FactionData defender = WarManager.data(level).getFaction(war.defender);
        if (attacker == null || defender == null) {
            WarManager.clearMuster(war);
            WARS.remove(war);
            return;
        }
        if (!(!war.participants.isEmpty() || WarManager.playerNear(level, attacker) || WarManager.playerNear(level, defender) || MaterializationManager.isMaterialized(attacker.getId()) || MaterializationManager.isMaterialized(defender.getId()))) {
            WarManager.clearMuster(war);
            WARS.remove(war);
            WarManager.resolveAbstract(level, attacker, defender);
            return;
        }
        FactionEvents.recruitsDiplomacyManager.setRelation(attacker.getStringID(), defender.getStringID(), RecruitsDiplomacyManager.DiplomacyStatus.ENEMY, level);
        FactionEvents.recruitsDiplomacyManager.setRelation(defender.getStringID(), attacker.getStringID(), RecruitsDiplomacyManager.DiplomacyStatus.ENEMY, level);
        if (!attacker.isPlayerFaction()) {
            MaterializationManager.materialize(level, attacker);
        }
        MaterializationManager.materialize(level, defender);
        BlockPos target = WarManager.anchorOf(defender);
        war.battlePos = BlockPos.containing((Position)SafeSpawn.around(level, target, 0, 1));
        double edgeRadius = (Boolean)RecruitsVillagesConfig.SIEGE_SPAWN_AT_CLAIM_EDGE.get() != false ? WarManager.claimEdgeRadius(defender) + (double)((Integer)RecruitsVillagesConfig.SIEGE_SPAWN_OUTSET_BLOCKS.get()).intValue() : 0.0;
        int siegeMaxRise = (Integer)RecruitsVillagesConfig.SIEGE_SPAWN_MAX_RISE.get();
        double contingentSpread = 0.7;
        Set besiegedForce = war.defenderByVillage.computeIfAbsent(war.defender, k -> new HashSet());
        for (AbstractRecruitEntity d : WarManager.factionRecruits(level, defender)) {
            war.defenderForce.add(d.getUUID());
            besiegedForce.add(d.getUUID());
            ENTITY_WAR.put(d.getUUID(), war);
        }
        int slot = 0;
        int contingentIndex = 0;
        double frac = (Double)RecruitsVillagesConfig.COMMITTED_FRACTION.get();
        for (UUID villageId : war.attackerVillages) {
            FactionData village = WarManager.data(level).getFaction(villageId);
            if (village == null || !WarManager.canWageWar(village) || war.restrictSupport && !villageId.equals(war.attacker) && !war.supportVillages.contains(villageId)) continue;
            MaterializationManager.materialize(level, village);
            List<AbstractRecruitEntity> present = WarManager.factionRecruits(level, village);
            WarManager.floatLeaderFirst(village, present);
            Set called = war.musterByVillage.getOrDefault(villageId, Set.of());
            if (!called.isEmpty()) {
                present.sort(Comparator.comparingInt(r -> called.contains(r.getUUID()) ? 0 : 1));
            }
            BlockPos villageApproach = target;
            if (edgeRadius > 0.0) {
                BlockPos raw = WarManager.edgeApproachPoint(target, village.getCenterPos(), edgeRadius, (double)contingentIndex * contingentSpread);
                villageApproach = BlockPos.containing((Position)SafeSpawn.musterPoint(level, raw, target, siegeMaxRise));
            }
            if (present.isEmpty() && !MaterializationManager.isMaterialized(villageId)) {
                present = WarManager.raiseContingent(level, village, WarManager.notionalCommitment(village, frac), villageApproach);
            }
            int floor = Math.min(present.size(), (Integer)RecruitsVillagesConfig.WAR_RETREAT_RECRUITS.get() + 1);
            int committed = Math.max(floor, (int)Math.ceil((double)present.size() * frac));
            Set villageForce = war.committedByVillage.computeIfAbsent(villageId, k -> new HashSet());
            int localSlot = 0;
            for (int i = 0; i < present.size() && i < committed; ++i) {
                AbstractRecruitEntity recruit = present.get(i);
                WarManager.deployTo(level, recruit, target, villageApproach, localSlot++);
                war.attackerForce.add(recruit.getUUID());
                villageForce.add(recruit.getUUID());
                ENTITY_WAR.put(recruit.getUUID(), war);
            }
            ++contingentIndex;
            RecruitsVillages.LOGGER.info("startBattle: village '{}' fields {} recruit(s), committing {}", new Object[]{village.getName(), present.size(), committed});
        }
        WarManager.clearMuster(war);
        slot = WarManager.sendReinforcements(level, war, defender, target, 0.0, siegeMaxRise, slot);
        BlockPos playerApproach = target;
        if (edgeRadius > 0.0) {
            BlockPos raw = WarManager.edgeApproachPoint(target, attacker.getCenterPos(), edgeRadius, 0.0);
            playerApproach = BlockPos.containing((Position)SafeSpawn.musterPoint(level, raw, target, siegeMaxRise));
        }
        for (UUID playerId : war.participants) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(playerId);
            if (player == null) continue;
            for (AbstractRecruitEntity owned : WarManager.personalRecruits(level, player)) {
                if (war.restrictGroups && !WarManager.inCommittedGroup(owned, war)) continue;
                WarManager.deployTo(level, owned, target, playerApproach, slot++);
                war.attackerForce.add(owned.getUUID());
                war.personalForce.add(owned.getUUID());
                ENTITY_WAR.put(owned.getUUID(), war);
            }
            Vec3 pp = SafeSpawn.around(level, playerApproach, slot++, slot + 1);
            player.teleportTo(level, pp.x, pp.y, pp.z, java.util.Set.of(), player.getYRot(), player.getXRot(), false);
        }
        if (war.attackerForce.isEmpty() && war.participants.isEmpty()) {
            RecruitsVillages.LOGGER.warn("War on '{}': attacker '{}' put nobody in the field \u2014 settling on the model instead of scoring an empty assault as a repel", (Object)defender.getName(), (Object)attacker.getName());
            WarManager.clearMuster(war);
            WARS.remove(war);
            WarManager.resolveAbstract(level, attacker, defender);
            return;
        }
        war.active = true;
        war.activeSinceMillis = System.currentTimeMillis();
        RecruitsVillages.LOGGER.info("Battle begins: '{}' committed {} recruit(s) + {} member(s) vs '{}' ({} defenders)", new Object[]{attacker.getName(), war.attackerForce.size(), war.participants.size(), defender.getName(), war.defenderForce.size()});
        WarManager.broadcast(level, (Component)Component.literal((String)("The battle for " + defender.getName() + " has begun!")).withStyle(ChatFormatting.RED));
        LiveEffects.warHorn(level, war.battlePos != null ? war.battlePos : defender.getCenterPos());
        if (war.attackerForce.isEmpty() && war.participants.isEmpty()) {
            WarManager.endWar(level, war);
            WarManager.repel(level, war, attacker, defender);
        }
    }

    private static int sendReinforcements(ServerLevel level, War war, FactionData defender, BlockPos target, double edgeRadius, int siegeMaxRise, int slot) {
        double frac = (Double)RecruitsVillagesConfig.COMMITTED_FRACTION.get();
        double contingentSpread = 0.7;
        int contingentIndex = 0;
        for (UUID villageId : war.defenderVillages) {
            int sent;
            FactionData village;
            if (villageId.equals(war.defender) || (village = WarManager.data(level).getFaction(villageId)) == null || !WarManager.canWageWar(village)) continue;
            MaterializationManager.materialize(level, village);
            List<AbstractRecruitEntity> present = WarManager.factionRecruits(level, village);
            WarManager.floatLeaderFirst(village, present);
            BlockPos arrival = target;
            if (edgeRadius > 0.0) {
                BlockPos raw = WarManager.edgeApproachPoint(target, village.getCenterPos(), edgeRadius, (double)contingentIndex * contingentSpread);
                arrival = BlockPos.containing((Position)SafeSpawn.musterPoint(level, raw, target, siegeMaxRise));
            }
            if (present.isEmpty() && !MaterializationManager.isMaterialized(villageId)) {
                present = WarManager.raiseContingent(level, village, WarManager.notionalCommitment(village, frac), arrival);
            }
            if ((sent = (int)Math.ceil((double)present.size() * frac)) <= 0) continue;
            Set villageForce = war.reinforcementsByVillage.computeIfAbsent(villageId, k -> new HashSet());
            Set reportForce = war.defenderByVillage.computeIfAbsent(villageId, k -> new HashSet());
            int localSlot = 0;
            for (int i = 0; i < present.size() && i < sent; ++i) {
                AbstractRecruitEntity recruit = present.get(i);
                WarManager.deployTo(level, recruit, target, arrival, edgeRadius > 0.0 ? localSlot++ : slot++);
                war.defenderForce.add(recruit.getUUID());
                villageForce.add(recruit.getUUID());
                reportForce.add(recruit.getUUID());
                ENTITY_WAR.put(recruit.getUUID(), war);
            }
            ++contingentIndex;
            RecruitsVillages.LOGGER.info("Village '{}' sends {} reinforcement(s) to defend '{}'{}", new Object[]{village.getName(), Math.min(sent, present.size()), defender.getName(), edgeRadius > 0.0 ? " (arriving from the field)" : ""});
        }
        return slot;
    }

    private static void deployTo(ServerLevel level, AbstractRecruitEntity recruit, BlockPos moveTarget, BlockPos spawnCenter, int slot) {
        Vec3 pos = SafeSpawn.around(level, spawnCenter, slot, Math.max(1, slot + 1));
        pos = SafeSpawn.forType(level, pos, spawnCenter.getY(), WarManager.typeKeyOf(recruit));
        recruit.teleportTo(pos.x, pos.y, pos.z);
        Mounts.follow(level, recruit);
        int reach = Math.max(((Integer)RecruitsVillagesConfig.CLAIM_RADIUS_CHUNKS.get() * 2 + 1) * 8, (int)Math.ceil(WarManager.horizontalDistance(spawnCenter, moveTarget)) + 16);
        recruit.setHomeTo(moveTarget, reach);
        recruit.setShouldHoldPos(false);
        recruit.setMovePos(moveTarget);
        recruit.setShouldMovePos(true);
    }

    private static void enlistAllies(ServerLevel level, War war, FactionData capital, Set<UUID> side) {
        if (!((Boolean)RecruitsVillagesConfig.REL_ENABLED.get()).booleanValue()) {
            return;
        }
        LivingVillagesSavedData store = WarManager.data(level);
        for (FactionData other : new ArrayList<FactionData>(store.getFactions())) {
            if (!other.isCapital() || other.getId().equals(capital.getId()) || Relations.status(capital, other) != 1) continue;
            for (FactionData v : store.getFactionVillages(other)) {
                side.add(v.getId());
            }
            RecruitsVillages.LOGGER.info("War: '{}' answers its alliance with '{}'", (Object)other.getName(), (Object)capital.getName());
            WarManager.broadcast(level, (Component)Component.literal((String)(other.getName() + " marches to honour its alliance with " + capital.getName() + ".")).withStyle(ChatFormatting.GRAY));
        }
    }

    private static String typeKeyOf(AbstractRecruitEntity recruit) {
        Identifier key = BuiltInRegistries.ENTITY_TYPE.getKey(recruit.getType());
        return key == null ? "" : key.toString();
    }

    private static BlockPos edgeApproachPoint(BlockPos defenderHall, BlockPos attackerCenter, double edgeRadius, double angleOffset) {
        double dx = attackerCenter.getX() - defenderHall.getX();
        double dz = attackerCenter.getZ() - defenderHall.getZ();
        double base = dx == 0.0 && dz == 0.0 ? 0.0 : Math.atan2(dz, dx);
        double a = base + angleOffset;
        int x = defenderHall.getX() + (int)Math.round(Math.cos(a) * edgeRadius);
        int z = defenderHall.getZ() + (int)Math.round(Math.sin(a) * edgeRadius);
        return new BlockPos(x, defenderHall.getY(), z);
    }

    private static double horizontalDistance(BlockPos a, BlockPos b) {
        double dx = a.getX() - b.getX();
        double dz = a.getZ() - b.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    @Nullable
    public static BlockPos siegeTargetFor(ServerLevel level, UUID entityId) {
        War w = ENTITY_WAR.get(entityId);
        if (w == null || !w.active) {
            return null;
        }
        if (!w.attackerForce.contains(entityId) && !w.defenderForce.contains(entityId)) {
            return null;
        }
        FactionData defender = WarManager.data(level).getFaction(w.defender);
        return defender == null ? null : WarManager.anchorOf(defender);
    }

    private static int notionalCommitment(FactionData village, double frac) {
        int garrison = Math.min(village.getRecruitCount(), Population.recruitsLive(village));
        int floor = Math.min(garrison, (Integer)RecruitsVillagesConfig.WAR_RETREAT_RECRUITS.get() + 1);
        return Math.max(floor, (int)Math.ceil((double)garrison * frac));
    }

    private static List<AbstractRecruitEntity> raiseContingent(ServerLevel level, FactionData village, int count, BlockPos muster) {
        ArrayList<AbstractRecruitEntity> raised = new ArrayList<AbstractRecruitEntity>();
        if (count <= 0 || !Chunks.entitiesLoaded(level, muster)) {
            return raised;
        }
        int slot = 0;
        for (RecruitUnit unit : RecruitMaterializer.unitsToSpawn(village, village.getRoster().size())) {
            Vec3 pos;
            AbstractRecruitEntity recruit;
            if (raised.size() >= count) break;
            if (MaterializationManager.entityIdForUnit(village.getId(), unit.getId()) != null || (recruit = RecruitMaterializer.spawnUnitAt(level, village, unit, pos = SafeSpawn.around(level, muster, slot++, count))) == null) continue;
            if (!MaterializationManager.adoptStray(level, village, recruit)) {
                recruit.discard();
                continue;
            }
            raised.add(recruit);
        }
        if (!raised.isEmpty()) {
            RecruitsVillages.LOGGER.info("Village '{}' is too far out to hold bodies; raised {} of its men at the battle instead", (Object)village.getName(), (Object)raised.size());
        }
        return raised;
    }

    private static double claimEdgeRadius(FactionData defender) {
        RecruitsClaim claim;
        int chunks = (Integer)RecruitsVillagesConfig.CLAIM_RADIUS_CHUNKS.get();
        if (ClaimEvents.recruitsClaimManager != null && (claim = ClaimEvents.recruitsClaimManager.getClaim(ChunkPos.containing(defender.getCenterPos()))) != null && !claim.getClaimedChunks().isEmpty()) {
            ChunkPos c = ChunkPos.containing(defender.getCenterPos());
            int maxD = 0;
            for (ChunkPos cp : claim.getClaimedChunks()) {
                maxD = Math.max(maxD, Math.max(Math.abs(cp.x() - c.x()), Math.abs(cp.z() - c.z())));
            }
            chunks = Math.max(chunks, maxD);
        }
        return chunks * 16 + 8;
    }

    @Nullable
    public static BlockPos defendHomeCenter(ServerLevel level, UUID villageId) {
        for (War w : WARS) {
            if (!w.active || !w.defender.equals(villageId)) continue;
            FactionData d = WarManager.data(level).getFaction(villageId);
            return d == null ? null : WarManager.anchorOf(d);
        }
        return null;
    }

    private static void recallForcesHome(ServerLevel level, War war) {
        LivingVillagesSavedData store = WarManager.data(level);
        int claimRadius = ((Integer)RecruitsVillagesConfig.CLAIM_RADIUS_CHUNKS.get() * 2 + 1) * 8;
        int recalled = WarManager.teleportGroupHome(level, store, war.committedByVillage, claimRadius) + WarManager.teleportGroupHome(level, store, war.reinforcementsByVillage, claimRadius);
        for (UUID id : war.defenderForce) {
            AbstractRecruitEntity r;
            Entity entity = level.getEntity(id);
            if (!(entity instanceof AbstractRecruitEntity) || !(r = (AbstractRecruitEntity)entity).isAlive()) continue;
            WarManager.clearWarState(r);
        }
        WarManager.promptRecall(level, war);
        if (recalled > 0) {
            RecruitsVillages.LOGGER.info("War over: recalled {} survivor(s) home", (Object)recalled);
        }
    }

    private static int teleportGroupHome(ServerLevel level, LivingVillagesSavedData store, Map<UUID, Set<UUID>> byVillage, int claimRadius) {
        int recalled = 0;
        for (Map.Entry<UUID, Set<UUID>> e : byVillage.entrySet()) {
            FactionData village = store.getFaction(e.getKey());
            if (village == null) continue;
            BlockPos home = WarManager.anchorOf(village);
            int slot = 0;
            boolean homeCanHold = Chunks.entitiesLoaded(level, home);
            int stoodDown = 0;
            for (UUID id : e.getValue()) {
                AbstractRecruitEntity r;
                Entity entity = level.getEntity(id);
                if (!(entity instanceof AbstractRecruitEntity) || !(r = (AbstractRecruitEntity)entity).isAlive()) continue;
                if (!homeCanHold) {
                    if (!MaterializationManager.standDown(level, r)) continue;
                    ++stoodDown;
                    continue;
                }
                Vec3 pos = SafeSpawn.around(level, home, slot, slot + 1);
                r.teleportTo(pos.x, pos.y, pos.z);
                Mounts.follow(level, r);
                WarManager.clearWarState(r);
                r.setHomeTo(home, claimRadius);
                r.setMovePos(home);
                r.setShouldMovePos(true);
                ++slot;
                ++recalled;
            }
            if (stoodDown <= 0) continue;
            RecruitsVillages.LOGGER.info("War over: {} survivor(s) of '{}' stood down into the model \u2014 their village is too far out for the server to hold their bodies", (Object)stoodDown, (Object)village.getName());
        }
        return recalled;
    }

    private static boolean inCommittedGroup(AbstractRecruitEntity recruit, War war) {
        return recruit.getGroupUUID().map(war.committedGroups::contains).orElse(false);
    }

    private static List<AbstractRecruitEntity> personalRecruits(ServerLevel level, ServerPlayer player) {
        Predicate<AbstractRecruitEntity> owned = r -> r.getIsOwned() && r.getOwnerUUID() != null && r.getOwnerUUID().equals(player.getUUID());
        LinkedHashMap<UUID, AbstractRecruitEntity> found = new LinkedHashMap<UUID, AbstractRecruitEntity>();
        for (AbstractRecruitEntity r2 : level.getEntitiesOfClass(AbstractRecruitEntity.class, player.getBoundingBox().inflate(64.0), owned)) {
            found.put(r2.getUUID(), r2);
        }
        FactionData fac = PlayerFactionService.factionOfPlayer(level, player);
        if (fac != null && !fac.getCenterPos().equals((Object)BlockPos.ZERO)) {
            BlockPos c = fac.getCenterPos();
            int chr = (Integer)RecruitsVillagesConfig.CLAIM_RADIUS_CHUNKS.get();
            for (int dx = -chr; dx <= chr; ++dx) {
                for (int dz = -chr; dz <= chr; ++dz) {
                    level.getChunk((c.getX() >> 4) + dx, (c.getZ() >> 4) + dz);
                }
            }
            AABB box = new AABB(c).inflate((double)((chr * 2 + 1) * 8) + 16.0);
            for (AbstractRecruitEntity r3 : level.getEntitiesOfClass(AbstractRecruitEntity.class, box, owned)) {
                found.put(r3.getUUID(), r3);
            }
        }
        return new ArrayList<AbstractRecruitEntity>(found.values());
    }

    private static List<AbstractRecruitEntity> factionRecruits(ServerLevel level, FactionData faction) {
        if (faction.getStringID().isEmpty()) {
            return List.of();
        }
        String team = faction.getStringID();
        BlockPos c = faction.getCenterPos();
        double r = (Double)RecruitsVillagesConfig.MATERIALIZE_RADIUS.get() + 32.0;
        AABB box = new AABB((double)c.getX() - r, (double)c.getY() - r, (double)c.getZ() - r, (double)c.getX() + r, (double)c.getY() + r, (double)c.getZ() + r);
        List<AbstractRecruitEntity> found = level.getEntitiesOfClass(AbstractRecruitEntity.class, box, e -> !e.getIsOwned() && e.getTeam() != null && team.equals(e.getTeam().getName()));
        ArrayList<AbstractRecruitEntity> real = new ArrayList<AbstractRecruitEntity>();
        int adopted = 0;
        int ghosts = 0;
        for (AbstractRecruitEntity e2 : found) {
            if (MaterializationManager.factionOf(e2.getUUID()) != null) {
                real.add(e2);
                continue;
            }
            if (MaterializationManager.adoptStray(level, faction, e2)) {
                real.add(e2);
                ++adopted;
                continue;
            }
            Mounts.discard(level, e2);
            e2.discard();
            ++ghosts;
        }
        if (adopted > 0 || ghosts > 0) {
            RecruitsVillages.LOGGER.info("Muster at '{}': {} untracked soldier(s) taken back on the books, {} unaccounted-for ghost(s) removed", new Object[]{faction.getName(), adopted, ghosts});
        }
        return real;
    }

    public static void onRecruitDeath(ServerLevel level, UUID entityId) {
        War war = ENTITY_WAR.remove(entityId);
        if (war == null) {
            return;
        }
        war.attackerForce.remove(entityId);
        war.defenderForce.remove(entityId);
        WarManager.checkAttackerWipe(level, war);
    }

    public static void onPlayerDeath(ServerLevel level, UUID playerId) {
        for (War war : new ArrayList<War>(WARS)) {
            if (!war.active || !war.participants.remove(playerId)) continue;
            WarManager.checkAttackerWipe(level, war);
        }
    }

    private static void checkAttackerWipe(ServerLevel level, War war) {
        if (!(war.active && war.attackerForce.isEmpty() && war.participants.isEmpty())) {
            return;
        }
        if (!WarManager.settled(war, System.currentTimeMillis())) {
            return;
        }
        WarManager.recallForcesHome(level, war);
        WarManager.endWar(level, war);
        FactionData attacker = WarManager.data(level).getFaction(war.attacker);
        FactionData defender = WarManager.data(level).getFaction(war.defender);
        if (attacker != null && defender != null) {
            WarManager.repel(level, war, attacker, defender);
        }
    }

    private static void checkDefenderWipe(ServerLevel level, War war) {
        RecruitsClaim claim;
        if (!war.active || !WarManager.settled(war, System.currentTimeMillis())) {
            return;
        }
        if (!war.defenderForce.isEmpty()) {
            return;
        }
        FactionData defender = WarManager.data(level).getFaction(war.defender);
        if (defender == null || defender.getRecruitCount() > 0) {
            return;
        }
        RecruitsVillages.LOGGER.info("War over: '{}' has no defenders left \u2014 the village falls", (Object)defender.getName());
        WarManager.endWar(level, war);
        WarManager.occupy(level, war);
        if (ClaimEvents.recruitsClaimManager != null && (claim = ClaimEvents.recruitsClaimManager.getClaim(ChunkPos.containing(defender.getCenterPos()))) != null) {
            claim.setUnderSiege(false, level);
            claim.resetHealth();
            ClaimEvents.recruitsClaimManager.broadcastClaimUpdateToAll(level, claim);
        }
    }

    public static void onSiegeSuccess(ServerLevel level, RecruitsClaim claim) {
        String newOwner = claim.getOwnerFactionStringID();
        if (newOwner == null) {
            return;
        }
        for (War war : new ArrayList<War>(WARS)) {
            FactionData attackerCapital;
            if (!war.active || (attackerCapital = WarManager.data(level).getFaction(war.attackerCapital)) == null || !newOwner.equals(attackerCapital.getStringID())) continue;
            WarManager.endWar(level, war);
            WarManager.occupy(level, war);
            return;
        }
        FactionData conquered = WarManager.villageAtClaim(level, claim);
        FactionData capital = WarManager.factionByTeam(level, newOwner);
        if (conquered == null || capital == null) {
            return;
        }
        if (conquered.getFactionId().equals(capital.getId())) {
            return;
        }
        War adopted = new War(capital.getId(), capital.getId(), conquered.getId(), WarManager.attackingPlayer(level, conquered, newOwner));
        adopted.undeclared = true;
        adopted.active = true;
        adopted.activeSinceMillis = System.currentTimeMillis();
        RecruitsVillages.LOGGER.info("Undeclared conquest: '{}' took '{}' without a declared war \u2014 merging the model", (Object)capital.getName(), (Object)conquered.getName());
        WarManager.occupy(level, adopted);
    }

    public static void onSiegeStart(ServerLevel level, RecruitsClaim claim) {
        if (!((Boolean)RecruitsVillagesConfig.ADOPT_UNDECLARED_SIEGES.get()).booleanValue()) {
            return;
        }
        FactionData defender = WarManager.villageAtClaim(level, claim);
        if (defender == null || WarManager.isAtWar(defender.getId())) {
            return;
        }
        FactionData attackerCapital = WarManager.attackingFaction(level, claim);
        if (attackerCapital == null) {
            return;
        }
        LivingVillagesSavedData store = WarManager.data(level);
        FactionData defenderCapital = store.getCapital(defender);
        if (attackerCapital.getId().equals(defenderCapital.getId())) {
            return;
        }
        War war = new War(attackerCapital.getId(), attackerCapital.getId(), defender.getId(), WarManager.attackingPlayer(level, defender, attackerCapital.getStringID()));
        war.undeclared = true;
        war.active = true;
        war.activeSinceMillis = System.currentTimeMillis();
        for (FactionData v : store.getFactionVillages(attackerCapital)) {
            war.attackerVillages.add(v.getId());
        }
        for (FactionData v : store.getFactionVillages(defenderCapital)) {
            war.defenderVillages.add(v.getId());
        }
        BlockPos target = WarManager.anchorOf(defender);
        war.battlePos = BlockPos.containing((Position)SafeSpawn.around(level, target, 0, 1));
        WARS.add(war);
        Set besieged = war.defenderByVillage.computeIfAbsent(defender.getId(), k -> new HashSet());
        for (AbstractRecruitEntity d : WarManager.factionRecruits(level, defender)) {
            war.defenderForce.add(d.getUUID());
            besieged.add(d.getUUID());
            ENTITY_WAR.put(d.getUUID(), war);
        }
        for (AbstractRecruitEntity a : WarManager.teamRecruitsNear(level, defender, attackerCapital.getStringID())) {
            war.attackerForce.add(a.getUUID());
            ENTITY_WAR.put(a.getUUID(), war);
        }
        for (ServerPlayer p : WarManager.teamPlayersNear(level, defender, attackerCapital.getStringID())) {
            war.participants.add(p.getUUID());
        }
        int slot = WarManager.deployedCount(war);
        double edgeRadius = WarManager.claimEdgeRadius(defender) + (double)((Integer)RecruitsVillagesConfig.SIEGE_SPAWN_OUTSET_BLOCKS.get()).intValue();
        WarManager.sendReinforcements(level, war, defender, target, edgeRadius, (Integer)RecruitsVillagesConfig.SIEGE_SPAWN_MAX_RISE.get(), slot);
        RecruitsVillages.LOGGER.info("Adopted an undeclared siege: '{}' is attacking '{}'", (Object)attackerCapital.getName(), (Object)defender.getName());
        WarManager.broadcast(level, (Component)Component.literal((String)(defender.getName() + " is under attack by " + attackerCapital.getName() + "!")).withStyle(ChatFormatting.RED));
        LiveEffects.ringTownHallBell(level, defender.getCenterPos());
    }

    public static void onSiegeEnd(ServerLevel level, RecruitsClaim claim) {
        FactionData defender = WarManager.villageAtClaim(level, claim);
        if (defender == null) {
            return;
        }
        for (War war : new ArrayList<War>(WARS)) {
            if (!war.undeclared || !war.defender.equals(defender.getId())) continue;
            WarManager.recordLiveBattle(level, war, false);
            WarManager.recallForcesHome(level, war);
            WarManager.endWar(level, war);
            RecruitsVillages.LOGGER.info("The undeclared siege of '{}' is over", (Object)defender.getName());
            return;
        }
    }

    private static int deployedCount(War war) {
        return war.attackerForce.size() + war.defenderForce.size();
    }

    @Nullable
    private static FactionData villageAtClaim(ServerLevel level, RecruitsClaim claim) {
        ChunkPos centre = claim.getCenter();
        if (centre == null) {
            return null;
        }
        for (FactionData f : WarManager.data(level).getFactions()) {
            if (f.isPlayerFaction() || !ChunkPos.containing(f.getCenterPos()).equals((Object)centre)) continue;
            return f;
        }
        return null;
    }

    @Nullable
    private static FactionData factionByTeam(ServerLevel level, @Nullable String team) {
        if (team == null || team.isEmpty()) {
            return null;
        }
        for (FactionData f : WarManager.data(level).getFactions()) {
            if (!team.equals(f.getStringID())) continue;
            return WarManager.data(level).getCapital(f);
        }
        return null;
    }

    @Nullable
    private static FactionData attackingFaction(ServerLevel level, RecruitsClaim claim) {
        if (claim.attackingParties == null) {
            return null;
        }
        for (RecruitsFaction rf : claim.attackingParties) {
            FactionData f = WarManager.factionByTeam(level, rf == null ? null : rf.getStringID());
            if (f == null) continue;
            return f;
        }
        return null;
    }

    @Nullable
    private static UUID attackingPlayer(ServerLevel level, FactionData village, String team) {
        double r = (Double)RecruitsVillagesConfig.MATERIALIZE_RADIUS.get();
        BlockPos c = village.getCenterPos();
        for (ServerPlayer p : level.players()) {
            if (p.getTeam() == null || !team.equals(p.getTeam().getName()) || !(p.distanceToSqr((double)c.getX() + 0.5, (double)c.getY(), (double)c.getZ() + 0.5) <= r * r)) continue;
            return p.getUUID();
        }
        return null;
    }

    private static List<AbstractRecruitEntity> teamRecruitsNear(ServerLevel level, FactionData village, String team) {
        BlockPos c = village.getCenterPos();
        double r = (Double)RecruitsVillagesConfig.MATERIALIZE_RADIUS.get();
        AABB box = new AABB((double)c.getX() - r, (double)c.getY() - r, (double)c.getZ() - r, (double)c.getX() + r, (double)c.getY() + r, (double)c.getZ() + r);
        return level.getEntitiesOfClass(AbstractRecruitEntity.class, box, e -> e.getTeam() != null && team.equals(e.getTeam().getName()));
    }

    private static List<ServerPlayer> teamPlayersNear(ServerLevel level, FactionData village, String team) {
        ArrayList<ServerPlayer> out = new ArrayList<ServerPlayer>();
        double r = (Double)RecruitsVillagesConfig.MATERIALIZE_RADIUS.get();
        BlockPos c = village.getCenterPos();
        for (ServerPlayer p : level.players()) {
            if (p.getTeam() == null || !team.equals(p.getTeam().getName()) || !(p.distanceToSqr((double)c.getX() + 0.5, (double)c.getY(), (double)c.getZ() + 0.5) <= r * r)) continue;
            out.add(p);
        }
        return out;
    }

    private static void endWar(ServerLevel level, War war) {
        FactionData atk;
        WARS.remove(war);
        WarManager.clearMuster(war);
        war.attackerForce.forEach(ENTITY_WAR::remove);
        war.defenderForce.forEach(ENTITY_WAR::remove);
        war.attackerForce.forEach(LAST_SEEN::remove);
        war.defenderForce.forEach(LAST_SEEN::remove);
        WarManager.scheduleCorpseCleanup(level, war);
        FactionData factionData = atk = war.undeclared ? null : WarManager.data(level).getFaction(war.attacker);
        if (atk != null) {
            WarManager.restAfterWar(level, atk);
        }
    }

    private static void scheduleCorpseCleanup(ServerLevel level, War war) {
        if (!CorpseCompat.isAvailable()) {
            return;
        }
        int seconds = (Integer)RecruitsVillagesConfig.CORPSE_CLEANUP_SECONDS.get();
        if (seconds <= 0) {
            return;
        }
        LivingVillagesSavedData store = WarManager.data(level);
        HashSet<UUID> villages = new HashSet<UUID>();
        villages.add(war.defender);
        villages.addAll(war.attackerVillages);
        villages.addAll(war.defenderVillages);
        ArrayList<BlockPos> centers = new ArrayList<BlockPos>();
        for (UUID villageId : villages) {
            FactionData v = store.getFaction(villageId);
            if (v == null) continue;
            centers.add(v.getCenterPos());
        }
        if (!centers.isEmpty()) {
            CORPSE_CLEANUPS.add(new CorpseCleanup(level, centers, System.currentTimeMillis() + (long)seconds * 1000L));
        }
    }

    private static void processCorpseCleanups() {
        if (CORPSE_CLEANUPS.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        int half = ((Integer)RecruitsVillagesConfig.CLAIM_RADIUS_CHUNKS.get() * 2 + 1) * 8;
        CORPSE_CLEANUPS.removeIf(cleanup -> {
            if (now < cleanup.dueMs()) {
                return false;
            }
            int cleared = 0;
            for (BlockPos center : cleanup.centers()) {
                AABB box = new AABB(center).inflate((double)half, 48.0, (double)half);
                cleared += CorpseCompat.clearCorpsesIn(cleanup.level(), box);
            }
            if (cleared > 0) {
                RecruitsVillages.LOGGER.info("Cleared {} lingering corpse(s) from the battlefield after a war", (Object)cleared);
            }
            return true;
        });
    }

    private static void repel(ServerLevel level, War war, FactionData attacker, FactionData defender) {
        WarManager.recordLiveBattle(level, war, false);
        WarManager.bloodWar(level, war, false);
        if (FactionEvents.recruitsDiplomacyManager != null) {
            FactionEvents.recruitsDiplomacyManager.setRelation(attacker.getStringID(), defender.getStringID(), RecruitsDiplomacyManager.DiplomacyStatus.NEUTRAL, level);
            FactionEvents.recruitsDiplomacyManager.setRelation(defender.getStringID(), attacker.getStringID(), RecruitsDiplomacyManager.DiplomacyStatus.NEUTRAL, level);
        }
        String attackerName = WarManager.data(level).getCapital(attacker).getName();
        LiveEffects.repelHorn(level, WarManager.anchorOf(defender));
        RecruitsVillages.LOGGER.info("War over: '{}' repelled '{}'", (Object)defender.getName(), (Object)attackerName);
        WarManager.broadcast(level, (Component)Component.literal((String)(defender.getName() + " repelled the attack from " + attackerName + "!")).withStyle(ChatFormatting.YELLOW));
    }

    private static void occupy(ServerLevel level, War war) {
        LivingVillagesSavedData store = WarManager.data(level);
        FactionData conquered = store.getFaction(war.defender);
        FactionData capital = store.getFaction(war.attackerCapital);
        if (conquered == null || capital == null) {
            return;
        }
        WarManager.recordLiveBattle(level, war, true);
        WarManager.bloodWar(level, war, true);
        int spoils = conquered.getEmeralds();
        MaterializationManager.clearGarrison(conquered);
        WarManager.reassignCapitalIfNeeded(store, conquered);
        double stayFrac = (Double)RecruitsVillagesConfig.CONQUEST_GARRISON_FRACTION.get();
        int claimRadius = ((Integer)RecruitsVillagesConfig.CLAIM_RADIUS_CHUNKS.get() * 2 + 1) * 8;
        int garrisonCap = Population.recruitCap(conquered);
        int garrisoned = 0;
        for (Map.Entry<UUID, Set<UUID>> e : war.committedByVillage.entrySet()) {
            UUID villageId = e.getKey();
            FactionData village = store.getFaction(villageId);
            if (village == null) continue;
            ArrayList<AbstractRecruitEntity> survivors = new ArrayList<AbstractRecruitEntity>();
            for (UUID id : e.getValue()) {
                AbstractRecruitEntity r;
                Entity entity = level.getEntity(id);
                if (!(entity instanceof AbstractRecruitEntity) || !(r = (AbstractRecruitEntity)entity).isAlive() || r.getIsOwned()) continue;
                survivors.add(r);
            }
            if (survivors.isEmpty()) continue;
            UUID leaderEntityId = MaterializationManager.entityIdForUnit(villageId, village.getLeaderRef());
            int stayCount = (int)Math.floor((double)survivors.size() * stayFrac);
            BlockPos villageHome = WarManager.anchorOf(village);
            int assigned = 0;
            int returnSlot = 0;
            for (AbstractRecruitEntity r : survivors) {
                UUID movedUnit;
                boolean isLeader = r.getUUID().equals(leaderEntityId);
                WarManager.clearWarState(r);
                boolean canStay = !isLeader && assigned < stayCount && garrisoned < garrisonCap;
                UUID uUID = movedUnit = canStay ? MaterializationManager.transferEntity(r.getUUID(), villageId, conquered.getId()) : null;
                if (movedUnit != null) {
                    WarManager.moveUnit(village, conquered, movedUnit);
                    r.setGroupUUID(conquered.getId());
                    r.setHomeTo(conquered.getCenterPos(), claimRadius);
                    ++assigned;
                    ++garrisoned;
                    continue;
                }
                Vec3 hp = SafeSpawn.around(level, villageHome, returnSlot++, returnSlot + 1);
                r.teleportTo(hp.x, hp.y, hp.z);
                Mounts.follow(level, r);
                r.setHomeTo(villageHome, claimRadius);
                r.setMovePos(villageHome);
                r.setShouldMovePos(true);
            }
        }
        Shields.refresh(level, conquered);
        ArmourTrim.refresh(level, conquered);
        if (!conquered.getRoster().isEmpty()) {
            AbstractRecruitEntity e;
            Entity entity;
            conquered.setLeaderRef(conquered.getRoster().get(0).getId());
            UUID newLeaderEid = MaterializationManager.entityIdForUnit(conquered.getId(), conquered.getLeaderRef());
            AbstractRecruitEntity r = newLeaderEid != null && (entity = level.getEntity(newLeaderEid)) instanceof AbstractRecruitEntity ? (e = (AbstractRecruitEntity)entity) : null;
            LeaderAI.commission(conquered, conquered.getLeaderRef(), r);
            if (r != null) {
                LeaderAI.dressLeader(r, conquered);
            }
        } else {
            conquered.setLeaderRef(null);
        }
        WarManager.joinFaction(level, store, conquered, capital, false);
        WarManager.moveResources(conquered, capital, (Double)RecruitsVillagesConfig.CONQUEST_CAPITAL_RESOURCE_CUT.get());
        store.setDirty();
        MaterializationManager.reconcileGarrison(level, conquered);
        LiveEffects.queueTask(20, () -> MaterializationManager.reconcileGarrison(level, conquered));
        WarManager.payBonus(level, war.initiator, conquered, spoils);
        WarManager.offerGarrison(level, war, conquered);
        WarManager.promptRecall(level, war);
        LiveEffects.conquestHorn(level, WarManager.anchorOf(conquered));
        RecruitsVillages.LOGGER.info("Conquest: faction '{}' occupied '{}' ({} recruit(s) garrisoned)", new Object[]{capital.getName(), conquered.getName(), garrisoned});
        WarManager.broadcast(level, (Component)Component.literal((String)(capital.getName() + " has conquered " + conquered.getName() + "!")).withStyle(ChatFormatting.RED));
    }

    private static void occupyAbstract(ServerLevel level, FactionData attackerVillage, FactionData conquered) {
        LivingVillagesSavedData store = WarManager.data(level);
        FactionData capital = store.getCapital(attackerVillage);
        WarManager.reassignCapitalIfNeeded(store, conquered);
        double stayFrac = (Double)RecruitsVillagesConfig.CONQUEST_GARRISON_FRACTION.get();
        int stayCount = (int)Math.floor((double)AbstractCombat.committedCount(attackerVillage) * stayFrac);
        UUID attackerLeader = attackerVillage.getLeaderRef();
        conquered.getRoster().clear();
        int garrisonCap = Population.recruitCap(conquered);
        int moved = 0;
        for (int i = attackerVillage.getRoster().size() - 1; i >= 0 && moved < stayCount && conquered.getRecruitCount() < garrisonCap; --i) {
            RecruitUnit u = attackerVillage.getRoster().get(i);
            if (u.getId().equals(attackerLeader)) continue;
            attackerVillage.getRoster().remove(i);
            conquered.getRoster().add(u);
            ++moved;
        }
        if (conquered.getRoster().isEmpty()) {
            conquered.setLeaderRef(null);
        } else {
            conquered.setLeaderRef(conquered.getRoster().get(0).getId());
            LeaderAI.commission(conquered, conquered.getLeaderRef(), null);
        }
        WarManager.joinFaction(level, store, conquered, capital, true);
        WarManager.moveResources(conquered, capital, (Double)RecruitsVillagesConfig.CONQUEST_CAPITAL_RESOURCE_CUT.get());
        store.setDirty();
        RecruitsVillages.LOGGER.info("Abstract conquest: faction '{}' occupied '{}'", (Object)capital.getName(), (Object)conquered.getName());
        WarManager.broadcast(level, (Component)Component.literal((String)(capital.getName() + " has conquered " + conquered.getName() + "!")).withStyle(ChatFormatting.RED));
    }

    private static void joinFaction(ServerLevel level, LivingVillagesSavedData store, FactionData conquered, FactionData capital, boolean transferClaim) {
        String oldTeam = conquered.getStringID();
        conquered.setCapitalId(capital.getId());
        conquered.setStringID(capital.getStringID());
        conquered.setBannerData(capital.getBannerData());
        if (transferClaim && !RecruitsFactionBridge.transferClaimOwnership(level, conquered, capital.getStringID())) {
            RecruitsFactionBridge.ensureFaction(level, conquered);
        }
        if (!oldTeam.isEmpty() && !oldTeam.equals(capital.getStringID())) {
            boolean stillUsed = false;
            for (FactionData f : store.getFactions()) {
                if (!oldTeam.equals(f.getStringID())) continue;
                stillUsed = true;
                break;
            }
            if (!stillUsed) {
                FactionEvents.removeTeam((ServerLevel)level, (String)oldTeam);
            }
        }
    }

    private static void moveUnit(FactionData from, FactionData to, @Nullable UUID unitId) {
        if (unitId == null) {
            return;
        }
        Iterator<RecruitUnit> it = from.getRoster().iterator();
        while (it.hasNext()) {
            RecruitUnit u = it.next();
            if (!u.getId().equals(unitId)) continue;
            it.remove();
            to.getRoster().add(u);
            return;
        }
    }

    private static void clearWarState(AbstractRecruitEntity r) {
        r.setShouldHoldPos(false);
        r.clearHoldPos();
        r.setShouldMovePos(false);
    }

    private static void moveResources(FactionData from, FactionData to, double cut) {
        if (from == to) {
            return;
        }
        int em = (int)Math.round((double)from.getEmeralds() * cut);
        int fd = (int)Math.round((double)from.getFood() * cut);
        int banked = Stores.credit(to, em);
        from.setEmeralds(from.getEmeralds() - banked);
        from.setFood(from.getFood() - fd);
        to.setFood(to.getFood() + fd);
    }

    private static void reassignCapitalIfNeeded(LivingVillagesSavedData store, FactionData conquered) {
        if (!conquered.isCapital()) {
            return;
        }
        ArrayList<FactionData> orphans = new ArrayList<FactionData>();
        for (FactionData f : store.getFactions()) {
            if (f == conquered || !conquered.getId().equals(f.getCapitalId())) continue;
            orphans.add(f);
        }
        if (orphans.isEmpty()) {
            return;
        }
        FactionData newCapital = (FactionData)orphans.get(0);
        newCapital.setCapitalId(null);
        for (FactionData f : orphans) {
            if (f == newCapital) continue;
            f.setCapitalId(newCapital.getId());
        }
    }

    private static void floatLeaderFirst(FactionData village, List<AbstractRecruitEntity> present) {
        UUID leaderEntityId = MaterializationManager.entityIdForUnit(village.getId(), village.getLeaderRef());
        if (leaderEntityId == null) {
            return;
        }
        for (int i = 0; i < present.size(); ++i) {
            if (!present.get(i).getUUID().equals(leaderEntityId)) continue;
            present.add(0, present.remove(i));
            return;
        }
    }

    private static void payBonus(ServerLevel level, @Nullable UUID initiator, FactionData loser, int spoils) {
        if (initiator == null) {
            return;
        }
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(initiator);
        int bonus = (int)Math.round((double)spoils * (Double)RecruitsVillagesConfig.WAR_LOOT_FRACTION.get());
        if (player == null || bonus <= 0) {
            return;
        }
        Currency.give((Player)player, bonus);
        player.sendSystemMessage((Component)Component.literal((String)("+" + bonus + " " + new ItemStack(Currency.item()).getHoverName().getString() + " looted from the conquest of " + loser.getName() + "!")).withStyle(ChatFormatting.GREEN));
    }

    private static void offerGarrison(ServerLevel level, War war, FactionData conquered) {
        if (war.initiator == null) {
            return;
        }
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(war.initiator);
        if (player == null) {
            return;
        }
        List<AbstractRecruitEntity> survivors = WarManager.ownedRecruitsNear(level, player, conquered.getCenterPos());
        if (survivors.isEmpty()) {
            return;
        }
        int cap = Math.min(survivors.size() / 2, Math.max(0, Population.recruitCap(conquered) - conquered.getRecruitCount()));
        if (cap <= 0) {
            return;
        }
        ArrayList<UUID> ids = new ArrayList<UUID>();
        for (AbstractRecruitEntity r : survivors) {
            ids.add(r.getUUID());
        }
        PENDING_GARRISON.put(player.getUUID(), new GarrisonOffer(conquered.getId(), cap, System.currentTimeMillis() + 120000L, ids));
        MutableComponent leave = Component.literal((String)("[Leave " + cap + " to hold " + conquered.getName() + "]")).withStyle(s -> s.withColor(ChatFormatting.GREEN).withClickEvent(new ClickEvent.RunCommand("/rvgarrison")).withHoverEvent(new HoverEvent.ShowText(Component.literal((String)("Transfer up to " + cap + " of your own troops to garrison " + conquered.getName())))));
        player.sendSystemMessage((Component)Component.literal((String)("Hold " + conquered.getName() + "? ")).withStyle(ChatFormatting.GOLD).append((Component)leave));
    }

    public static int acceptGarrison(ServerLevel level, ServerPlayer player) {
        GarrisonOffer offer = PENDING_GARRISON.remove(player.getUUID());
        if (offer == null) {
            return -1;
        }
        if (System.currentTimeMillis() > offer.expiryMillis()) {
            return -2;
        }
        FactionData village = WarManager.data(level).getFaction(offer.villageId());
        if (village == null) {
            return 0;
        }
        int bedCap = Population.recruitCap(village);
        int moved = 0;
        for (UUID id : offer.recruitIds()) {
            AbstractRecruitEntity r;
            if (moved >= offer.cap() || village.getRecruitCount() >= bedCap) break;
            Entity entity = level.getEntity(id);
            if (!(entity instanceof AbstractRecruitEntity) || !(r = (AbstractRecruitEntity)entity).isAlive() || !r.getIsOwned() || r.getOwnerUUID() == null || !r.getOwnerUUID().equals(player.getUUID())) continue;
            village.getRoster().add(RecruitUnit.create(WarManager.entityTypeId(r), Math.max(1, r.getXpLevel()), 0, 1));
            WarManager.releaseFromGroups(level, player, r);
            Mounts.discard(level, r);
            r.discard();
            ++moved;
        }
        if (moved > 0) {
            WarManager.data(level).setDirty();
            if (MaterializationManager.isManaged(village.getId())) {
                MaterializationManager.liveSync(village);
            }
            RecruitsVillages.LOGGER.info("Player left {} troop(s) to garrison conquered village '{}'", (Object)moved, (Object)village.getName());
        }
        return moved;
    }

    private static void releaseFromGroups(ServerLevel level, ServerPlayer player, AbstractRecruitEntity r) {
        if (RecruitEvents.recruitsGroupsManager == null) {
            return;
        }
        UUID recruitId = r.getUUID();
        for (RecruitsGroup g : RecruitEvents.recruitsGroupsManager.getPlayerGroups((Player)player)) {
            if (g.members == null || !g.members.contains(recruitId)) continue;
            RecruitEvents.recruitsGroupsManager.removeMember(g.getUUID(), recruitId, level);
        }
        r.setGroupUUID(null);
    }

    private static List<AbstractRecruitEntity> ownedRecruitsNear(ServerLevel level, ServerPlayer player, BlockPos center) {
        double r = (Double)RecruitsVillagesConfig.MATERIALIZE_RADIUS.get() + 32.0;
        AABB box = new AABB(center).inflate(r);
        return level.getEntitiesOfClass(AbstractRecruitEntity.class, box, e -> e.getIsOwned() && e.getOwnerUUID() != null && e.getOwnerUUID().equals(player.getUUID()) && e.isAlive());
    }

    private static String entityTypeId(AbstractRecruitEntity r) {
        return EntityType.getKey((EntityType)r.getType()).toString();
    }

    public static void considerAiWars(ServerLevel level) {
        if (!((Boolean)RecruitsVillagesConfig.AI_WAR_ENABLED.get()).booleanValue()) {
            return;
        }
        double rangeSq = Math.pow((Double)RecruitsVillagesConfig.AI_WAR_RANGE.get(), 2.0);
        double ratio = (Double)RecruitsVillagesConfig.AI_WAR_STRENGTH_RATIO.get();
        int maxPerCheck = (Integer)RecruitsVillagesConfig.AI_WAR_MAX_PER_CHECK.get();
        ArrayList<FactionData> factions = new ArrayList<FactionData>(WarManager.data(level).getFactions());
        for (FactionData f : factions) {
            if (!f.isCapital() || f.isPlayerFaction()) continue;
            WarManager.updateWarStage(level, f);
        }
        HashSet<UUID> engaged = new HashSet<UUID>();
        int started = 0;
        for (FactionData attacker : factions) {
            boolean live;
            FactionData attackerCap;
            if (started >= maxPerCheck) break;
            if (engaged.contains(attacker.getId()) || WarManager.isAtWar(attacker.getId()) || !WarManager.canWageWar(attacker) || (attackerCap = WarManager.data(level).getCapital(attacker)).isPlayerFaction() || attackerCap.getWarStage() == FactionData.WarStage.GROWING || WarManager.onDeclareCooldown(level, attacker)) continue;
            FactionData best = null;
            double bestSq = Double.MAX_VALUE;
            for (FactionData defender : factions) {
                double d;
                if (attacker == defender || engaged.contains(defender.getId()) || defender.getFactionId().equals(attacker.getFactionId()) || WarManager.isAtWar(defender.getId()) || defender.isPlayerFaction() || ((Boolean)RecruitsVillagesConfig.AI_WAR_REQUIRES_ENEMY.get()).booleanValue() && Relations.status(attackerCap, WarManager.data(level).getCapital(defender)) != 2 || (d = attacker.getCenterPos().distSqr((Vec3i)defender.getCenterPos())) > rangeSq || d >= bestSq || ratio > 0.0 && AbstractCombat.effectivePower(attacker) < ratio * Math.max(1.0, AbstractCombat.effectivePower(defender))) continue;
                best = defender;
                bestSq = d;
            }
            if (best == null) continue;
            engaged.add(attacker.getId());
            engaged.add(best.getId());
            boolean bl = live = WarManager.playerNear(level, attacker) || WarManager.playerNear(level, best) || MaterializationManager.isMaterialized(attacker.getId()) || MaterializationManager.isMaterialized(best.getId());
            if (live) {
                WarManager.declareWar(level, attacker, best, null);
            } else {
                WarManager.startAbstractSiege(level, attacker, best);
            }
            ++started;
        }
    }

    public static void startAbstractSiege(ServerLevel level, FactionData attacker, FactionData defender) {
        if (attacker.getId().equals(defender.getId()) || defender.getFactionId().equals(WarManager.data(level).getCapital(attacker).getId())) {
            return;
        }
        ABSTRACT_SIEGES.add(new AbstractSiege(attacker.getId(), defender.getId(), AbstractCombat.committedCount(attacker), AbstractCombat.committedCount(defender)));
        String attackerName = WarManager.data(level).getCapital(attacker).getName();
        WarManager.broadcast(level, (Component)Component.literal((String)(attackerName + " is laying siege to " + defender.getName() + "!")).withStyle(ChatFormatting.GOLD));
    }

    public static void tickAbstractSieges(ServerLevel level) {
        if (ABSTRACT_SIEGES.isEmpty()) {
            return;
        }
        int perStep = (Integer)RecruitsVillagesConfig.ABSTRACT_SIEGE_CASUALTIES_PER_STEP.get();
        int retreatAt = (Integer)RecruitsVillagesConfig.WAR_RETREAT_RECRUITS.get();
        for (AbstractSiege s : new ArrayList<AbstractSiege>(ABSTRACT_SIEGES)) {
            int dLoss;
            FactionData atk = WarManager.data(level).getFaction(s.attackerId);
            FactionData def = WarManager.data(level).getFaction(s.defenderId);
            if (atk == null || def == null) {
                ABSTRACT_SIEGES.remove(s);
                continue;
            }
            if (WarManager.playerNear(level, atk) || WarManager.playerNear(level, def) || MaterializationManager.isMaterialized(atk.getId()) || MaterializationManager.isMaterialized(def.getId())) {
                ABSTRACT_SIEGES.remove(s);
                WarManager.declareWar(level, atk, def, null);
                continue;
            }
            double aScore = Math.max(0.01, AbstractCombat.effectivePower(atk));
            double dScore = Math.max(0.01, AbstractCombat.effectivePower(def) * (Double)RecruitsVillagesConfig.DEFENDER_BONUS.get());
            int aLoss = (int)Math.round((double)perStep * dScore / (aScore + dScore));
            if (aLoss + (dLoss = perStep - aLoss) <= 0) {
                dLoss = 1;
            }
            WarManager.removeWeakest(atk, aLoss);
            WarManager.removeWeakest(def, dLoss);
            WarManager.data(level).setDirty();
            if (def.getRecruitCount() <= 0) {
                ABSTRACT_SIEGES.remove(s);
                WarManager.recordAbstractBattle(level, atk, def, true, s.aStart, s.aStart - atk.getRecruitCount(), s.dStart, s.dStart);
                WarManager.restAfterWar(level, atk);
                WarManager.occupyAbstract(level, atk, def);
                continue;
            }
            if (atk.getRecruitCount() >= retreatAt) continue;
            ABSTRACT_SIEGES.remove(s);
            WarManager.recordAbstractBattle(level, atk, def, false, s.aStart, s.aStart - atk.getRecruitCount(), s.dStart, s.dStart - def.getRecruitCount());
            WarManager.restAfterWar(level, atk);
            String attackerName = WarManager.data(level).getCapital(atk).getName();
            RecruitsVillages.LOGGER.info("Abstract siege: '{}' broke off its attack on '{}'", (Object)attackerName, (Object)def.getName());
            WarManager.broadcast(level, (Component)Component.literal((String)(def.getName() + " held off " + attackerName + "!")).withStyle(ChatFormatting.YELLOW));
        }
    }

    private static void removeWeakest(FactionData f, int count) {
        if (count <= 0) {
            return;
        }
        List<RecruitUnit> roster = f.getRoster();
        roster.sort((a, b) -> Integer.compare(a.getLevel(), b.getLevel()));
        for (int k = 0; k < count && !roster.isEmpty(); ++k) {
            roster.remove(0);
        }
    }

    private static void bloodWar(ServerLevel level, War war, boolean attackerWon) {
        FactionData v;
        for (UUID villageId : war.attackerVillages) {
            v = WarManager.data(level).getFaction(villageId);
            if (v == null) continue;
            WarManager.blood(v, attackerWon);
        }
        for (UUID villageId : war.defenderVillages) {
            v = WarManager.data(level).getFaction(villageId);
            if (v == null) continue;
            WarManager.blood(v, !attackerWon);
        }
        FactionData defender = WarManager.data(level).getFaction(war.defender);
        if (defender != null && !war.defenderVillages.contains(war.defender)) {
            WarManager.blood(defender, !attackerWon);
        }
    }

    public static void blood(FactionData village, boolean won) {
        Leveling.awardAll(village, won ? (Integer)RecruitsVillagesConfig.XP_PER_SIEGE_WON.get() : (Integer)RecruitsVillagesConfig.XP_PER_SIEGE_LOST.get());
    }

    public static void resolveAbstract(ServerLevel level, FactionData attacker, FactionData defender) {
        if (attacker.getId().equals(defender.getId()) || defender.getFactionId().equals(WarManager.data(level).getCapital(attacker).getId())) {
            return;
        }
        if (MaterializationManager.isManaged(attacker.getId())) {
            MaterializationManager.dematerialize(attacker);
        }
        if (MaterializationManager.isManaged(defender.getId())) {
            MaterializationManager.dematerialize(defender);
        }
        WarManager.restAfterWar(level, attacker);
        double aScore = AbstractCombat.effectivePower(attacker) * WarManager.variance(level);
        double dScore = AbstractCombat.effectivePower(defender) * (Double)RecruitsVillagesConfig.DEFENDER_BONUS.get() * WarManager.variance(level);
        boolean attackerWon = aScore >= dScore;
        double winner = Math.max(aScore, dScore);
        double loser = Math.min(aScore, dScore);
        double closeness = winner <= 0.0 ? 1.0 : 1.0 - Math.abs(winner - loser) / winner;
        double winnerLoss = closeness * (Double)RecruitsVillagesConfig.MAX_WINNER_CASUALTY.get();
        double loserLoss = Math.min(1.0, (Double)RecruitsVillagesConfig.LOSER_CASUALTY.get() + closeness * (1.0 - (Double)RecruitsVillagesConfig.LOSER_CASUALTY.get()));
        int aCommitted = AbstractCombat.committedCount(attacker);
        int dCommitted = AbstractCombat.committedCount(defender);
        int aBefore = attacker.getRecruitCount();
        int dBefore = defender.getRecruitCount();
        WarManager.blood(attacker, attackerWon);
        WarManager.blood(defender, !attackerWon);
        if (attackerWon) {
            WarManager.applyCasualties(attacker, winnerLoss);
            WarManager.applyCasualties(defender, loserLoss);
            WarManager.recordAbstractBattle(level, attacker, defender, true, aCommitted, aBefore - attacker.getRecruitCount(), dCommitted, dBefore - defender.getRecruitCount());
            WarManager.occupyAbstract(level, attacker, defender);
        } else {
            WarManager.applyCasualties(attacker, loserLoss);
            WarManager.applyCasualties(defender, winnerLoss);
            WarManager.recordAbstractBattle(level, attacker, defender, false, aCommitted, aBefore - attacker.getRecruitCount(), dCommitted, dBefore - defender.getRecruitCount());
            WarManager.data(level).setDirty();
            String attackerName = WarManager.data(level).getCapital(attacker).getName();
            RecruitsVillages.LOGGER.info("Abstract war: '{}' repelled '{}'", (Object)defender.getName(), (Object)attackerName);
            WarManager.broadcast(level, (Component)Component.literal((String)(defender.getName() + " repelled " + attackerName + " (resolved abstractly).")).withStyle(ChatFormatting.YELLOW));
        }
    }

    private static void applyCasualties(FactionData f, double fraction) {
        int committed = AbstractCombat.committedCount(f);
        int losses = (int)Math.round(fraction * (double)committed);
        f.getRoster().sort((a, b) -> Integer.compare(a.getLevel(), b.getLevel()));
        for (int k = 0; k < losses && !f.getRoster().isEmpty(); ++k) {
            f.getRoster().remove(0);
        }
    }

    private static double variance(ServerLevel level) {
        double v = (Double)RecruitsVillagesConfig.COMBAT_VARIANCE.get();
        return 1.0 - v + level.getRandom().nextDouble() * (2.0 * v);
    }

    private static boolean playerNear(ServerLevel level, FactionData f) {
        double r = (Double)RecruitsVillagesConfig.MATERIALIZE_RADIUS.get();
        for (ServerPlayer p : level.players()) {
            if (!(p.distanceToSqr((double)f.getCenterPos().getX() + 0.5, (double)f.getCenterPos().getY(), (double)f.getCenterPos().getZ() + 0.5) <= r * r)) continue;
            return true;
        }
        return false;
    }

    private static LivingVillagesSavedData data(ServerLevel level) {
        return LivingVillagesSavedData.get(level);
    }

    private static void startDeclareCooldown(ServerLevel level, FactionData faction) {
        int secs = (Integer)RecruitsVillagesConfig.WAR_DECLARE_COOLDOWN_SECONDS.get();
        if (secs <= 0) {
            return;
        }
        DECLARE_COOLDOWNS.put(WarManager.data(level).getCapital(faction).getId(), System.currentTimeMillis() + (long)secs * 1000L);
    }

    public static int declareCooldownRemaining(ServerLevel level, FactionData faction) {
        UUID cap = WarManager.data(level).getCapital(faction).getId();
        Long exp = DECLARE_COOLDOWNS.get(cap);
        if (exp == null) {
            return 0;
        }
        long rem = exp - System.currentTimeMillis();
        return rem <= 0L ? 0 : (int)((rem + 999L) / 1000L);
    }

    private static boolean onDeclareCooldown(ServerLevel level, FactionData faction) {
        if ((Integer)RecruitsVillagesConfig.WAR_DECLARE_COOLDOWN_SECONDS.get() <= 0) {
            return false;
        }
        UUID cap = WarManager.data(level).getCapital(faction).getId();
        Long exp = DECLARE_COOLDOWNS.get(cap);
        if (exp == null) {
            return false;
        }
        if (System.currentTimeMillis() >= exp) {
            DECLARE_COOLDOWNS.remove(cap);
            return false;
        }
        return true;
    }

    private static void restAfterWar(ServerLevel level, FactionData faction) {
        FactionData cap = WarManager.data(level).getCapital(faction);
        WarManager.startDeclareCooldown(level, cap);
        if (!cap.isPlayerFaction()) {
            cap.setWarStage(FactionData.WarStage.GROWING);
        }
        WarManager.data(level).setDirty();
    }

    private static void updateWarStage(ServerLevel level, FactionData capital) {
        if (WarManager.majorityUnderStrength(level, capital)) {
            capital.setWarStage(FactionData.WarStage.GROWING);
        } else if (capital.getWarStage() == FactionData.WarStage.GROWING && !WarManager.onDeclareCooldown(level, capital)) {
            capital.setWarStage(FactionData.WarStage.EXPANDING);
        }
    }

    private static boolean majorityUnderStrength(ServerLevel level, FactionData faction) {
        List<FactionData> villages = WarManager.data(level).getFactionVillages(faction);
        if (villages.isEmpty()) {
            return false;
        }
        int under = 0;
        for (FactionData v : villages) {
            if (v.getRecruitCount() >= WarManager.minWarRecruits()) continue;
            ++under;
        }
        return under * 2 > villages.size();
    }

    private static void recordLiveBattle(ServerLevel level, War war, boolean attackerWon) {
        int committed;
        LivingVillagesSavedData store = WarManager.data(level);
        FactionData atkCap = store.getFaction(war.attackerCapital);
        FactionData defVillage = store.getFaction(war.defender);
        if (atkCap == null || defVillage == null) {
            return;
        }
        FactionData defCap = store.getCapital(defVillage);
        ArrayList<LivingVillagesSavedData.BattleRecord.Side> atkSides = new ArrayList<LivingVillagesSavedData.BattleRecord.Side>();
        int attackerLost = WarManager.sidesFor(level, store, war.committedByVillage, atkSides);
        ArrayList<LivingVillagesSavedData.BattleRecord.Side> defSides = new ArrayList<LivingVillagesSavedData.BattleRecord.Side>();
        int defenderLost = WarManager.sidesFor(level, store, war.defenderByVillage, defSides);
        if (!war.personalForce.isEmpty()) {
            committed = war.personalForce.size();
            atkSides.add(new LivingVillagesSavedData.BattleRecord.Side(atkCap.getName() + " troops", committed));
            attackerLost += committed - WarManager.aliveCount(level, war.personalForce);
        }
        if (!war.defencePersonalForce.isEmpty()) {
            committed = war.defencePersonalForce.size();
            defSides.add(new LivingVillagesSavedData.BattleRecord.Side(defCap.getName() + " defenders", committed));
            defenderLost += committed - WarManager.aliveCount(level, war.defencePersonalForce);
        }
        WarManager.logBattleRecord(level, atkCap, defCap, attackerWon, attackerLost, defenderLost, atkSides, defSides);
    }

    private static int sidesFor(ServerLevel level, LivingVillagesSavedData store, Map<UUID, Set<UUID>> byVillage, List<LivingVillagesSavedData.BattleRecord.Side> out) {
        int lost = 0;
        for (Map.Entry<UUID, Set<UUID>> e : byVillage.entrySet()) {
            if (e.getValue().isEmpty()) continue;
            FactionData v = store.getFaction(e.getKey());
            String name = v != null ? v.getName() : "?";
            int committed = e.getValue().size();
            int alive = WarManager.aliveCount(level, e.getValue());
            out.add(new LivingVillagesSavedData.BattleRecord.Side(name, committed));
            lost += committed - alive;
        }
        return lost;
    }

    private static int aliveCount(ServerLevel level, Set<UUID> ids) {
        int n = 0;
        for (UUID id : ids) {
            LivingEntity le;
            Entity entity = level.getEntity(id);
            if (!(entity instanceof LivingEntity) || !(le = (LivingEntity)entity).isAlive()) continue;
            ++n;
        }
        return n;
    }

    private static void recordAbstractBattle(ServerLevel level, FactionData attacker, FactionData defender, boolean attackerWon, int aCommitted, int aLost, int dCommitted, int dLost) {
        FactionData atkCap = WarManager.data(level).getCapital(attacker);
        FactionData defCap = WarManager.data(level).getCapital(defender);
        List<LivingVillagesSavedData.BattleRecord.Side> atkSides = List.of(new LivingVillagesSavedData.BattleRecord.Side(attacker.getName(), aCommitted));
        List<LivingVillagesSavedData.BattleRecord.Side> defSides = List.of(new LivingVillagesSavedData.BattleRecord.Side(defender.getName(), dCommitted));
        WarManager.logBattleRecord(level, atkCap, defCap, attackerWon, aLost, dLost, atkSides, defSides);
    }

    private static void logBattleRecord(ServerLevel level, FactionData attackerCap, FactionData defenderCap, boolean attackerWon, int attackerLost, int defenderLost, List<LivingVillagesSavedData.BattleRecord.Side> atkSides, List<LivingVillagesSavedData.BattleRecord.Side> defSides) {
        WarManager.data(level).logBattle(new LivingVillagesSavedData.BattleRecord(level.getGameTime(), attackerCap.getFactionId(), attackerCap.getName(), defenderCap.getFactionId(), defenderCap.getName(), attackerWon, attackerLost, defenderLost, atkSides, defSides));
    }

    private static BlockPos anchorOf(FactionData faction) {
        for (StructureSlot s : faction.getStructures()) {
            if (!s.getType().equals("town_hall") || !s.hasPlacedPos()) continue;
            return new BlockPos(s.getPlacedX(), s.getPlacedY(), s.getPlacedZ());
        }
        return faction.getCenterPos();
    }

    private static void announce(ServerLevel level, FactionData attacker, FactionData defender) {
        String attackerName = WarManager.data(level).getCapital(attacker).getName();
        WarManager.broadcast(level, (Component)Component.literal((String)(attackerName + " has declared war on " + defender.getName() + "!")).withStyle(ChatFormatting.GOLD));
    }

    private static void broadcast(ServerLevel level, Component message) {
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            p.sendSystemMessage(message);
        }
    }

    private WarManager() {
    }

    static {
        ABSTRACT_SIEGES = new ArrayList<AbstractSiege>();
        DECLARE_COOLDOWNS = new HashMap<UUID, Long>();
        PENDING_TPHOME = new HashMap<UUID, TpHomeOffer>();
        LAST_SEEN = new HashMap<UUID, BlockPos>();
        CORPSE_CLEANUPS = new ArrayList<CorpseCleanup>();
        PENDING_GARRISON = new HashMap<UUID, GarrisonOffer>();
    }

    private static final class War {
        final UUID attacker;
        final UUID attackerCapital;
        final Set<UUID> attackerVillages = new HashSet<UUID>();
        final UUID defender;
        final Set<UUID> defenderVillages = new HashSet<UUID>();
        final Set<UUID> attackerForce = new HashSet<UUID>();
        final Map<UUID, Set<UUID>> committedByVillage = new HashMap<UUID, Set<UUID>>();
        final Map<UUID, Set<UUID>> musterByVillage = new HashMap<UUID, Set<UUID>>();
        final Set<UUID> defenderForce = new HashSet<UUID>();
        final Map<UUID, Set<UUID>> reinforcementsByVillage = new HashMap<UUID, Set<UUID>>();
        final Map<UUID, Set<UUID>> defenderByVillage = new HashMap<UUID, Set<UUID>>();
        final Set<UUID> participants = new HashSet<UUID>();
        final Set<UUID> personalForce = new HashSet<UUID>();
        final Set<UUID> defenceParticipants = new HashSet<UUID>();
        final Set<UUID> defencePersonalForce = new HashSet<UUID>();
        final Set<UUID> committedGroups = new HashSet<UUID>();
        boolean restrictGroups;
        final Set<UUID> supportVillages = new HashSet<UUID>();
        boolean restrictSupport;
        @Nullable
        UUID initiator;
        @Nullable
        BlockPos battlePos;
        long deadlineMillis;
        boolean active;
        long activeSinceMillis;
        boolean undeclared;

        War(UUID attacker, UUID attackerCapital, UUID defender, @Nullable UUID initiator) {
            this.attacker = attacker;
            this.attackerCapital = attackerCapital;
            this.defender = defender;
            this.initiator = initiator;
        }
    }

    private static final class AbstractSiege {
        final UUID attackerId;
        final UUID defenderId;
        final int aStart;
        final int dStart;

        AbstractSiege(UUID attackerId, UUID defenderId, int aStart, int dStart) {
            this.attackerId = attackerId;
            this.defenderId = defenderId;
            this.aStart = aStart;
            this.dStart = dStart;
        }
    }

    public record DeployBinding(BlockPos holdCenter, Set<UUID> committed) {
    }

    private record TpHomeOffer(BlockPos home, List<UUID> recruitIds, long expiryMillis) {
    }

    private record CorpseCleanup(ServerLevel level, List<BlockPos> centers, long dueMs) {
    }

    private record GarrisonOffer(UUID villageId, int cap, long expiryMillis, List<UUID> recruitIds) {
    }
}

