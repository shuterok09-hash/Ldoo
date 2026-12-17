/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.sim;

import com.diego.recruitsvillages.RecruitsVillages;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.LivingVillagesSavedData;
import com.diego.recruitsvillages.data.StructureSlot;
import com.diego.recruitsvillages.war.WarManager;
import com.talhanation.recruits.ClaimEvents;
import com.talhanation.recruits.FactionEvents;
import com.talhanation.recruits.world.RecruitsClaim;
import com.talhanation.recruits.world.RecruitsDiplomacyManager;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

public final class Relations {
    public static final int STATUS_NEUTRAL = 0;
    public static final int STATUS_ALLY = 1;
    public static final int STATUS_ENEMY = 2;
    private static int counter;
    private static final Random RNG;

    public static List<Modifier> modifiers(ServerLevel level, FactionData from, FactionData to) {
        int theirVillages;
        int peace;
        LivingVillagesSavedData store = LivingVillagesSavedData.get(level);
        FactionData a = store.getCapital(from);
        FactionData b = store.getCapital(to);
        ArrayList<Modifier> out = new ArrayList<Modifier>();
        if (a.getId().equals(b.getId()) || a.getFactionId().equals(b.getFactionId())) {
            return out;
        }
        double distance = Math.sqrt(a.getCenterPos().distSqr((Vec3i)b.getCenterPos()));
        if (distance <= (double)((Integer)RecruitsVillagesConfig.REL_CLOSE_BORDER_BLOCKS.get()).intValue()) {
            out.add(new Modifier("Close borders", -((Integer)RecruitsVillagesConfig.REL_CLOSE_BORDERS.get()).intValue()));
        } else {
            out.add(new Modifier("Far borders", (Integer)RecruitsVillagesConfig.REL_FAR_BORDERS.get()));
        }
        long now = level.getGameTime();
        long recent = (long)((Integer)RecruitsVillagesConfig.REL_RECENT_ATTACK_MINUTES.get()).intValue() * 60L * 20L;
        boolean attackedRecently = false;
        boolean tookOurLand = false;
        long lastBattle = -1L;
        for (LivingVillagesSavedData.BattleRecord r : store.battlesFor(a.getId())) {
            boolean between;
            boolean bl = between = r.attackerFactionId.equals(b.getId()) && r.defenderFactionId.equals(a.getId()) || r.attackerFactionId.equals(a.getId()) && r.defenderFactionId.equals(b.getId());
            if (!between) continue;
            lastBattle = Math.max(lastBattle, r.gameTime);
            if (!r.attackerFactionId.equals(b.getId())) continue;
            if (now - r.gameTime <= recent) {
                attackedRecently = true;
            }
            if (!r.attackerWon) continue;
            tookOurLand = true;
        }
        if (attackedRecently) {
            out.add(new Modifier("Recently attacked us", -((Integer)RecruitsVillagesConfig.REL_RECENTLY_ATTACKED.get()).intValue()));
        }
        if (tookOurLand) {
            out.add(new Modifier("Old wounds", -((Integer)RecruitsVillagesConfig.REL_OLD_WOUNDS.get()).intValue()));
        }
        long per = (long)((Integer)RecruitsVillagesConfig.REL_LONG_PEACE_MINUTES.get()).intValue() * 60L * 20L;
        long since = lastBattle >= 0L ? now - lastBattle : now;
        int n = peace = per <= 0L ? 0 : Math.min((Integer)RecruitsVillagesConfig.REL_LONG_PEACE_CAP.get(), (int)(since / per) * (Integer)RecruitsVillagesConfig.REL_LONG_PEACE.get());
        if (peace > 0) {
            out.add(new Modifier("Long peace", peace));
        }
        if (store.betrayedAt(a.getId(), b.getId()) >= 0L) {
            out.add(new Modifier("Broke their alliance with us", -((Integer)RecruitsVillagesConfig.REL_BROKEN_TRUCE.get()).intValue()));
        }
        if (Relations.claimsAdjacent(level, store, a, b)) {
            out.add(new Modifier("Bordering territory", -((Integer)RecruitsVillagesConfig.REL_BAD_NEIGHBOURS.get()).intValue()));
        }
        if (Relations.readyToExpand(store, b)) {
            out.add(new Modifier("Ready to expand", -((Integer)RecruitsVillagesConfig.REL_READY_TO_EXPAND.get()).intValue()));
        }
        if (Relations.claimMaxed(level, store, b)) {
            out.add(new Modifier("Maxed out claim", -((Integer)RecruitsVillagesConfig.REL_MAXED_CLAIM.get()).intValue()));
        }
        if ((theirVillages = store.getFactionVillages(b).size()) >= (Integer)RecruitsVillagesConfig.REL_OVERREACH_VILLAGES.get()) {
            out.add(new Modifier("Overreaching", -((Integer)RecruitsVillagesConfig.REL_OVERREACHING.get()).intValue()));
        }
        int ours = Relations.strength(store, a);
        int theirs = Relations.strength(store, b);
        if ((double)theirs <= (double)ours * (Double)RecruitsVillagesConfig.REL_WEAK_RATIO.get()) {
            out.add(new Modifier("Non-threatening", (Integer)RecruitsVillagesConfig.REL_NON_THREATENING.get()));
        } else if ((double)theirs >= (double)ours * (Double)RecruitsVillagesConfig.REL_STRONG_RATIO.get()) {
            out.add(new Modifier("A growing threat", -((Integer)RecruitsVillagesConfig.REL_GROWING_THREAT.get()).intValue()));
        }
        if (Relations.sharesAnEnemyWith(store, a, b)) {
            out.add(new Modifier("A common enemy", (Integer)RecruitsVillagesConfig.REL_COMMON_ENEMY.get()));
        }
        if (Relations.beatenByTheSame(store, a, b)) {
            out.add(new Modifier("Shared struggle", (Integer)RecruitsVillagesConfig.REL_SHARED_STRUGGLE.get()));
        }
        if (Relations.fearTheSamePower(store, a, b)) {
            out.add(new Modifier("A common greater threat", (Integer)RecruitsVillagesConfig.REL_COMMON_THREAT.get()));
        }
        if (Relations.needsAid(level, store, b, recent, now)) {
            out.add(new Modifier("Needing aid", (Integer)RecruitsVillagesConfig.REL_NEEDING_AID.get()));
        }
        return out;
    }

    public static int score(ServerLevel level, FactionData from, FactionData to) {
        int total = 0;
        for (Modifier m : Relations.modifiers(level, from, to)) {
            total += m.value();
        }
        return total;
    }

    public static int status(FactionData a, FactionData b) {
        if (FactionEvents.recruitsDiplomacyManager == null) {
            return 0;
        }
        String teamA = a.getStringID();
        String teamB = b.getStringID();
        if (teamA == null || teamB == null || teamA.isEmpty() || teamB.isEmpty()) {
            return 0;
        }
        RecruitsDiplomacyManager.DiplomacyStatus s = FactionEvents.recruitsDiplomacyManager.getRelation(teamA, teamB);
        if (s == RecruitsDiplomacyManager.DiplomacyStatus.ALLY) {
            return 1;
        }
        if (s == RecruitsDiplomacyManager.DiplomacyStatus.ENEMY) {
            return 2;
        }
        return 0;
    }

    public static void tick(ServerLevel level) {
        if (!((Boolean)RecruitsVillagesConfig.REL_ENABLED.get()).booleanValue()) {
            return;
        }
        if (++counter < (Integer)RecruitsVillagesConfig.REL_INTERVAL_STEPS.get()) {
            return;
        }
        counter = 0;
        if (FactionEvents.recruitsDiplomacyManager == null) {
            return;
        }
        LivingVillagesSavedData store = LivingVillagesSavedData.get(level);
        ArrayList<FactionData> capitals = new ArrayList<FactionData>();
        for (FactionData f : store.getFactions()) {
            if (!f.isCapital() || f.getStringID() == null || f.getStringID().isEmpty()) continue;
            capitals.add(f);
        }
        int ally = (Integer)RecruitsVillagesConfig.REL_ALLY_SCORE.get();
        int enemy = (Integer)RecruitsVillagesConfig.REL_ENEMY_SCORE.get();
        int band = (Integer)RecruitsVillagesConfig.REL_NEUTRAL_BAND.get();
        ArrayList<Runnable> pending = new ArrayList<Runnable>();
        for (int i = 0; i < capitals.size(); ++i) {
            for (int j = i + 1; j < capitals.size(); ++j) {
                FactionData b;
                FactionData a = (FactionData)capitals.get(i);
                if (Relations.atWarWith(store, a, b = (FactionData)capitals.get(j))) continue;
                int ab = Relations.score(level, a, b);
                int ba = Relations.score(level, b, a);
                int current = Relations.status(a, b);
                if (current != 1 && ab >= ally && ba >= ally) {
                    pending.add(() -> Relations.apply(level, a, b, RecruitsDiplomacyManager.DiplomacyStatus.ALLY, "have entered an alliance"));
                    continue;
                }
                if (current != 2 && (ab <= enemy || ba <= enemy)) {
                    pending.add(() -> Relations.apply(level, a, b, RecruitsDiplomacyManager.DiplomacyStatus.ENEMY, "have declared each other enemies"));
                    continue;
                }
                if (current == 1 && (ab < band || ba < band)) {
                    pending.add(() -> Relations.apply(level, a, b, RecruitsDiplomacyManager.DiplomacyStatus.NEUTRAL, "have let their alliance lapse"));
                    continue;
                }
                if (current != 2 || ab < -band || ba < -band) continue;
                pending.add(() -> Relations.apply(level, a, b, RecruitsDiplomacyManager.DiplomacyStatus.NEUTRAL, "have made peace"));
            }
        }
        Collections.shuffle(pending, RNG);
        int allowed = Math.min(pending.size(), (Integer)RecruitsVillagesConfig.REL_CHANGES_PER_CHECK.get());
        for (int i = 0; i < allowed; ++i) {
            ((Runnable)pending.get(i)).run();
        }
    }

    private static void apply(ServerLevel level, FactionData a, FactionData b, RecruitsDiplomacyManager.DiplomacyStatus s, String what) {
        Relations.set(level, a, b, s);
        Relations.announce(level, a, b, what);
    }

    private static boolean atWarWith(LivingVillagesSavedData store, FactionData a, FactionData b) {
        for (FactionData v : store.getFactionVillages(a)) {
            for (FactionData w : store.getFactionVillages(b)) {
                if (!WarManager.warBetween(v.getId(), w.getId())) continue;
                return true;
            }
        }
        return false;
    }

    private static void set(ServerLevel level, FactionData a, FactionData b, RecruitsDiplomacyManager.DiplomacyStatus s) {
        FactionEvents.recruitsDiplomacyManager.setRelation(a.getStringID(), b.getStringID(), s, level);
        FactionEvents.recruitsDiplomacyManager.setRelation(b.getStringID(), a.getStringID(), s, level);
    }

    private static void announce(ServerLevel level, FactionData a, FactionData b, String what) {
        RecruitsVillages.LOGGER.info("Diplomacy: '{}' and '{}' {}", new Object[]{a.getName(), b.getName(), what});
        level.getServer().getPlayerList().broadcastSystemMessage((Component)Component.literal((String)(a.getName() + " and " + b.getName() + " " + what + ".")).withStyle(ChatFormatting.GRAY), false);
    }

    private static boolean readyToExpand(LivingVillagesSavedData store, FactionData capital) {
        int upgraded = 0;
        for (FactionData v : store.getFactionVillages(capital)) {
            for (StructureSlot s : v.getStructures()) {
                if (!s.isBuilt() || !s.getType().equals("house") || s.getTier() <= 0) continue;
                ++upgraded;
            }
        }
        return upgraded >= (Integer)RecruitsVillagesConfig.REL_EXPAND_HOUSES.get();
    }

    private static boolean claimMaxed(ServerLevel level, LivingVillagesSavedData store, FactionData capital) {
        if (ClaimEvents.recruitsClaimManager == null) {
            return false;
        }
        int max = (Integer)RecruitsVillagesConfig.MAX_CLAIM_CHUNKS.get();
        for (FactionData v : store.getFactionVillages(capital)) {
            RecruitsClaim claim = ClaimEvents.recruitsClaimManager.getClaim(ChunkPos.containing(v.getCenterPos()));
            if (claim == null || claim.getClaimedChunks() == null || claim.getClaimedChunks().size() < max) continue;
            return true;
        }
        return false;
    }

    private static boolean claimsAdjacent(ServerLevel level, LivingVillagesSavedData store, FactionData a, FactionData b) {
        if (ClaimEvents.recruitsClaimManager == null) {
            return false;
        }
        Set<Long> theirs = Relations.claimChunks(store, b);
        if (theirs.isEmpty()) {
            return false;
        }
        int reach = (Integer)RecruitsVillagesConfig.REL_BORDER_GAP_CHUNKS.get();
        for (long key : Relations.claimChunks(store, a)) {
            int cx = ChunkPos.getX((long)key);
            int cz = ChunkPos.getZ((long)key);
            for (int dx = -reach; dx <= reach; ++dx) {
                for (int dz = -reach; dz <= reach; ++dz) {
                    if (!theirs.contains(ChunkPos.pack((int)(cx + dx), (int)(cz + dz)))) continue;
                    return true;
                }
            }
        }
        return false;
    }

    private static Set<Long> claimChunks(LivingVillagesSavedData store, FactionData capital) {
        HashSet<Long> out = new HashSet<Long>();
        for (FactionData v : store.getFactionVillages(capital)) {
            RecruitsClaim claim = ClaimEvents.recruitsClaimManager.getClaim(ChunkPos.containing(v.getCenterPos()));
            if (claim == null || claim.getClaimedChunks() == null) continue;
            for (ChunkPos c : claim.getClaimedChunks()) {
                if (c == null) continue;
                out.add(ChunkPos.pack((int)c.x, (int)c.z));
            }
        }
        return out;
    }

    private static int strength(LivingVillagesSavedData store, FactionData capital) {
        int total = 0;
        for (FactionData v : store.getFactionVillages(capital)) {
            total += v.getRecruitCount();
        }
        return Math.max(1, total);
    }

    private static boolean needsAid(ServerLevel level, LivingVillagesSavedData store, FactionData f, long recent, long now) {
        for (LivingVillagesSavedData.BattleRecord r : store.battlesFor(f.getId())) {
            if (now - r.gameTime > recent) continue;
            boolean bl = r.attackerFactionId.equals(f.getId()) ? !r.attackerWon : r.attackerWon;
            boolean lost = bl;
            if (!lost) continue;
            return true;
        }
        for (FactionData village : store.getFactionVillages(f)) {
            if (!WarManager.isAtWar(village.getId())) continue;
            return true;
        }
        return false;
    }

    private static boolean sharesAnEnemyWith(LivingVillagesSavedData store, FactionData a, FactionData b) {
        for (FactionData c : store.getFactions()) {
            if (!c.isCapital() || c.getId().equals(a.getId()) || c.getId().equals(b.getId()) || Relations.status(a, c) != 2 || Relations.status(b, c) != 2) continue;
            return true;
        }
        return false;
    }

    private static boolean fearTheSamePower(LivingVillagesSavedData store, FactionData a, FactionData b) {
        double ratio = (Double)RecruitsVillagesConfig.REL_STRONG_RATIO.get();
        int ours = Relations.strength(store, a);
        int theirs = Relations.strength(store, b);
        for (FactionData c : store.getFactions()) {
            int power;
            if (!c.isCapital() || c.getId().equals(a.getId()) || c.getId().equals(b.getId()) || c.isPlayerFaction() || !((double)(power = Relations.strength(store, c)) >= (double)ours * ratio) || !((double)power >= (double)theirs * ratio)) continue;
            return true;
        }
        return false;
    }

    private static boolean beatenByTheSame(LivingVillagesSavedData store, FactionData a, FactionData b) {
        List<UUID> beatUs = Relations.victorsOver(store, a);
        if (beatUs.isEmpty()) {
            return false;
        }
        for (UUID victor : Relations.victorsOver(store, b)) {
            if (!beatUs.contains(victor) || victor.equals(a.getId()) || victor.equals(b.getId())) continue;
            return true;
        }
        return false;
    }

    private static List<UUID> victorsOver(LivingVillagesSavedData store, FactionData f) {
        ArrayList<UUID> out = new ArrayList<UUID>();
        for (LivingVillagesSavedData.BattleRecord r : store.battlesFor(f.getId())) {
            if (!r.attackerWon || !r.defenderFactionId.equals(f.getId())) continue;
            out.add(r.attackerFactionId);
        }
        return out;
    }

    private Relations() {
    }

    static {
        RNG = new Random();
    }

    public record Modifier(String label, int value) {
    }
}

