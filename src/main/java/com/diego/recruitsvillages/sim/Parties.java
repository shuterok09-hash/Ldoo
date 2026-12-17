/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.sim;

import com.diego.recruitsvillages.RecruitsVillages;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.RecruitUnit;
import com.diego.recruitsvillages.materialize.RecruitGear;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;

public final class Parties {
    public static final int NONE = -1;
    public static final int LEADER_PARTY = 0;

    public static int leaderPartySize() {
        return (Integer)RecruitsVillagesConfig.LEADER_RETINUE.get();
    }

    public static int guardPartySize() {
        return (Integer)RecruitsVillagesConfig.GUARD_RETINUE.get();
    }

    public static void assign(FactionData f, boolean atWar) {
        List<RecruitUnit> roster = f.getRoster();
        if (roster.isEmpty()) {
            return;
        }
        RecruitUnit leader = Parties.electLeader(f, roster, atWar);
        List<RecruitUnit> heads = Parties.heads(roster, leader);
        if (!atWar) {
            Parties.promoteHeadlessParties(f, roster, heads);
        }
        HashMap<Integer, RecruitUnit> byParty = new HashMap<Integer, RecruitUnit>();
        for (RecruitUnit h : heads) {
            byParty.put(h.getParty(), h);
        }
        HashMap<Integer, Integer> filled = new HashMap<Integer, Integer>();
        ArrayList<RecruitUnit> unposted = new ArrayList<RecruitUnit>();
        for (RecruitUnit u : roster) {
            if (byParty.get(u.getParty()) == u) continue;
            u.setRole(0);
            int p = u.getParty();
            RecruitUnit head = (RecruitUnit)byParty.get(p);
            if (head != null && filled.getOrDefault(p, 0) < Parties.capacity(head, leader)) {
                filled.merge(p, 1, Integer::sum);
                continue;
            }
            u.setParty(-1);
            unposted.add(u);
        }
        if (unposted.isEmpty() || atWar) {
            return;
        }
        unposted.sort(Comparator.comparingInt(RecruitUnit::getLevel).reversed());
        for (RecruitUnit u : unposted) {
            Integer vacancy = Parties.oldestVacancy(byParty, filled, leader);
            if (vacancy != null) {
                u.setParty(vacancy);
                filled.merge(vacancy, 1, Integer::sum);
                continue;
            }
            Parties.commissionGuard(f, u, Parties.nextPartyNumber(byParty));
            byParty.put(u.getParty(), u);
        }
    }

    @Nullable
    public static RecruitUnit headOf(FactionData f, RecruitUnit unit) {
        if (!unit.hasParty()) {
            return null;
        }
        for (RecruitUnit u : f.getRoster()) {
            if (!u.isPartyHead() || u.getParty() != unit.getParty()) continue;
            return u;
        }
        return null;
    }

    public static List<RecruitUnit> partyHeads(FactionData f) {
        ArrayList<RecruitUnit> heads = new ArrayList<RecruitUnit>();
        for (RecruitUnit u : f.getRoster()) {
            if (!u.isPartyHead()) continue;
            heads.add(u);
        }
        heads.sort(Comparator.comparingInt(RecruitUnit::getParty));
        return heads;
    }

    public static List<RecruitUnit> byMerit(FactionData f) {
        ArrayList<RecruitUnit> out = new ArrayList<RecruitUnit>(f.getRoster());
        out.sort(Comparator.comparingInt((RecruitUnit u) -> u.getRole() == 1 ? 0 : (u.getRole() == 2 ? 1 : 2)).thenComparingInt(u -> u.isPartyHead() ? u.getParty() : 0).thenComparing(Comparator.comparingInt(RecruitUnit::getLevel).reversed()));
        return out;
    }

    @Nullable
    private static RecruitUnit electLeader(FactionData f, List<RecruitUnit> roster, boolean atWar) {
        RecruitUnit leader = f.getLeaderUnit();
        if (leader == null) {
            if (atWar) {
                return null;
            }
            leader = Parties.strongest(roster);
            if (leader == null) {
                return null;
            }
            f.setLeaderRef(leader.getId());
            leader.setRole(1);
            RecruitGear.commissionLeader(leader);
            RecruitsVillages.LOGGER.info("Faction '{}': a new leader takes command", (Object)f.getName());
        }
        leader.setRole(1);
        leader.setParty(0);
        return leader;
    }

    private static List<RecruitUnit> heads(List<RecruitUnit> roster, @Nullable RecruitUnit leader) {
        ArrayList<RecruitUnit> heads = new ArrayList<RecruitUnit>();
        if (leader != null) {
            heads.add(leader);
        }
        ArrayList<RecruitUnit> guards = new ArrayList<RecruitUnit>();
        for (RecruitUnit u : roster) {
            if (u == leader || u.getRole() != 2 || !u.hasParty()) continue;
            guards.add(u);
        }
        guards.sort(Comparator.comparingInt(RecruitUnit::getParty));
        heads.addAll(guards);
        return heads;
    }

    private static void promoteHeadlessParties(FactionData f, List<RecruitUnit> roster, List<RecruitUnit> heads) {
        HashSet<Integer> headed = new HashSet<Integer>();
        for (RecruitUnit h : heads) {
            headed.add(h.getParty());
        }
        HashMap<Integer, RecruitUnit> orphans = new HashMap<Integer, RecruitUnit>();
        for (RecruitUnit recruitUnit : roster) {
            RecruitUnit best;
            if (!recruitUnit.hasParty() || headed.contains(recruitUnit.getParty()) || recruitUnit.isPartyHead() || (best = (RecruitUnit)orphans.get(recruitUnit.getParty())) != null && recruitUnit.getLevel() <= best.getLevel()) continue;
            orphans.put(recruitUnit.getParty(), recruitUnit);
        }
        for (Map.Entry entry : orphans.entrySet()) {
            Parties.commissionGuard(f, (RecruitUnit)entry.getValue(), (Integer)entry.getKey());
            heads.add((RecruitUnit)entry.getValue());
        }
        heads.sort(Comparator.comparingInt(RecruitUnit::getParty));
    }

    private static void commissionGuard(FactionData f, RecruitUnit unit, int party) {
        unit.setRole(2);
        unit.setParty(party);
        int minLevel = (Integer)RecruitsVillagesConfig.GUARD_START_LEVEL.get();
        if (unit.getLevel() < minLevel) {
            unit.setLevel(minLevel);
        }
        RecruitsVillages.LOGGER.info("Faction '{}': a soldier is commissioned Royal Guard of party {}", (Object)f.getName(), (Object)party);
    }

    @Nullable
    private static Integer oldestVacancy(Map<Integer, RecruitUnit> byParty, Map<Integer, Integer> filled, @Nullable RecruitUnit leader) {
        ArrayList<Integer> parties = new ArrayList<Integer>(byParty.keySet());
        parties.sort(Comparator.naturalOrder());
        Iterator iterator = parties.iterator();
        while (iterator.hasNext()) {
            int p = (Integer)iterator.next();
            if (filled.getOrDefault(p, 0) >= Parties.capacity(byParty.get(p), leader)) continue;
            return p;
        }
        return null;
    }

    private static int capacity(RecruitUnit head, @Nullable RecruitUnit leader) {
        return head == leader ? Parties.leaderPartySize() : Parties.guardPartySize();
    }

    private static int nextPartyNumber(Map<Integer, RecruitUnit> byParty) {
        int next = 1;
        for (int p : byParty.keySet()) {
            next = Math.max(next, p + 1);
        }
        return next;
    }

    @Nullable
    private static RecruitUnit strongest(List<RecruitUnit> roster) {
        RecruitUnit best = null;
        for (RecruitUnit u : roster) {
            if (best != null && u.getLevel() <= best.getLevel()) continue;
            best = u;
        }
        return best;
    }

    private Parties() {
    }
}

