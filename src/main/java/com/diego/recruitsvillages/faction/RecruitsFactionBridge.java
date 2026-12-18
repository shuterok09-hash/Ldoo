/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.faction;



import net.minecraft.world.item.component.CustomData;
import net.minecraft.core.component.DataComponents;
import com.diego.recruitsvillages.RecruitsVillages;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.LivingVillagesSavedData;
import com.talhanation.recruits.ClaimEvents;
import com.talhanation.recruits.FactionEvents;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import com.talhanation.recruits.world.RecruitsClaim;
import com.talhanation.recruits.world.RecruitsClaimManager;
import com.talhanation.recruits.world.RecruitsFaction;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerScoreboard;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.Team;
import net.minecraft.world.scores.TeamColor;

public final class RecruitsFactionBridge {
    private static final ChatFormatting[] DYE_TO_CHAT = new ChatFormatting[]{ChatFormatting.WHITE, ChatFormatting.GOLD, ChatFormatting.LIGHT_PURPLE, ChatFormatting.AQUA, ChatFormatting.YELLOW, ChatFormatting.GREEN, ChatFormatting.LIGHT_PURPLE, ChatFormatting.DARK_GRAY, ChatFormatting.GRAY, ChatFormatting.DARK_AQUA, ChatFormatting.DARK_PURPLE, ChatFormatting.BLUE, ChatFormatting.GOLD, ChatFormatting.DARK_GREEN, ChatFormatting.RED, ChatFormatting.BLACK};
    private static final String[] FIELD_PATTERNS = new String[]{"hh", "hhb", "vh", "vhr", "ms", "cs", "ss", "gra", "gru", "bt", "tt", "bts", "tts", "bri", "ld", "rd"};
    private static final String[] CHARGE_PATTERNS = new String[]{"mc", "mr", "cr", "sc", "cs", "ms", "bt", "tt", "bl", "br", "tl", "tr"};

    @Nullable
    public static RecruitsFaction ensureFaction(ServerLevel level, FactionData faction) {
        boolean valid;
        FactionData capital;
        if (FactionEvents.recruitsFactionManager == null) {
            return null;
        }
        if (!faction.isCapital() && (capital = LivingVillagesSavedData.get(level).getCapital(faction)) != faction) {
            RecruitsFaction rf = RecruitsFactionBridge.ensureFaction(level, capital);
            if (rf == null) {
                return null;
            }
            if (!capital.getStringID().equals(faction.getStringID())) {
                faction.setStringID(capital.getStringID());
                LivingVillagesSavedData.get(level).setDirty();
            }
            RecruitsFactionBridge.claimTerritory(level, faction, capital.getStringID());
            return rf;
        }
        ServerScoreboard scoreboard = level.getServer().getScoreboard();
        String teamName = faction.getStringID();
        boolean bl = valid = teamName != null && !teamName.isEmpty() && scoreboard.getPlayerTeam(teamName) != null && FactionEvents.recruitsFactionManager.getFactionByStringID(teamName) != null;
        if (!valid) {
            teamName = RecruitsFactionBridge.register(level, faction);
        }
        return teamName == null ? null : FactionEvents.recruitsFactionManager.getFactionByStringID(teamName);
    }

    private static String register(ServerLevel level, FactionData faction) {
        PlayerTeam team;
        MinecraftServer server = level.getServer();
        ServerScoreboard scoreboard = server.getScoreboard();
        String existing = faction.getStringID();
        String teamName = existing != null && !existing.isEmpty() ? existing : RecruitsFactionBridge.uniqueTeamName(faction.getName(), (Scoreboard)scoreboard);
        DyeColor dye = RecruitsFactionBridge.pickColor(faction);
        ChatFormatting chat = DYE_TO_CHAT[dye.getId()];
        CompoundTag banner = faction.getBannerData();
        if (banner == null || banner.isEmpty()) {
            banner = RecruitsFactionBridge.generateBanner(faction, dye);
            faction.setBannerData(banner);
        }
        if ((team = scoreboard.getPlayerTeam(teamName)) == null) {
            team = scoreboard.addPlayerTeam(teamName);
        }
        team.setDisplayName((Component)Component.literal((String)faction.getName()));
        team.setColor(java.util.Optional.of(TeamColor.valueOf(chat.name())));
        team.setAllowFriendlyFire(false);
        if (FactionEvents.recruitsFactionManager.getFactionByStringID(teamName) == null) {
            FactionEvents.recruitsFactionManager.addTeam(teamName, faction.getName(), new UUID(0L, 0L), "none", banner, (byte)dye.getId(), TeamColor.valueOf(chat.name()));
            FactionEvents.recruitsFactionManager.save(server.overworld());
        }
        faction.setStringID(teamName);
        RecruitsFactionBridge.claimTerritory(level, faction, teamName);
        LivingVillagesSavedData.get(level).setDirty();
        RecruitsVillages.LOGGER.info("Registered/repaired Recruits faction '{}' (team {})", (Object)faction.getName(), (Object)teamName);
        return teamName;
    }

    private static void claimTerritory(ServerLevel level, FactionData faction, String teamName) {
        if (ClaimEvents.recruitsClaimManager == null) {
            return;
        }
        RecruitsFaction rf = FactionEvents.recruitsFactionManager.getFactionByStringID(teamName);
        if (rf == null) {
            return;
        }
        ChunkPos center = ChunkPos.containing(faction.getCenterPos());
        RecruitsClaim current = ClaimEvents.recruitsClaimManager.getClaim(center);
        if (current != null && teamName.equals(current.getOwnerFactionStringID())) {
            return;
        }
        RecruitsClaim claim = new RecruitsClaim(faction.getName(), rf);
        int r = (Integer)RecruitsVillagesConfig.CLAIM_RADIUS_CHUNKS.get();
        for (int dx = -r; dx <= r; ++dx) {
            for (int dz = -r; dz <= r; ++dz) {
                claim.addChunk(new ChunkPos(center.x() + dx, center.z() + dz));
            }
        }
        claim.setCenter(center);
        claim.resetHealth();
        ClaimEvents.recruitsClaimManager.addOrUpdateClaim(level, claim);
    }

    @Nullable
    private static RecruitsClaim claimOf(FactionData faction) {
        if (ClaimEvents.recruitsClaimManager == null) {
            return null;
        }
        return ClaimEvents.recruitsClaimManager.getClaim(ChunkPos.containing(faction.getCenterPos()));
    }

    public static List<ChunkPos> unclaimedChunks(FactionData faction, int cx, int cz, Vec3i footprint) {
        ArrayList<ChunkPos> out = new ArrayList<ChunkPos>();
        RecruitsClaim claim = RecruitsFactionBridge.claimOf(faction);
        if (claim == null) {
            return out;
        }
        int hx = footprint.getX() / 2;
        int hz = footprint.getZ() / 2;
        for (int chx = cx - hx >> 4; chx <= cx + hx >> 4; ++chx) {
            for (int chz = cz - hz >> 4; chz <= cz + hz >> 4; ++chz) {
                ChunkPos cp = new ChunkPos(chx, chz);
                if (claim.containsChunk(cp)) continue;
                out.add(cp);
            }
        }
        return out;
    }

    public static boolean canClaim(FactionData faction, List<ChunkPos> needed) {
        if (needed.isEmpty()) {
            return true;
        }
        RecruitsClaim ours = RecruitsFactionBridge.claimOf(faction);
        if (ours == null) {
            return false;
        }
        List all = ClaimEvents.recruitsClaimManager.getAllClaims();
        for (ChunkPos cp : needed) {
            RecruitsClaim at = RecruitsClaimManager.getClaimAt((ChunkPos)cp, (List)all);
            if (at == null || at.getUUID().equals(ours.getUUID())) continue;
            return false;
        }
        return ours.getClaimedChunks().size() + needed.size() <= (Integer)RecruitsVillagesConfig.MAX_CLAIM_CHUNKS.get();
    }

    public static boolean spotClaimable(FactionData faction, int cx, int cz, Vec3i footprint) {
        return RecruitsFactionBridge.canClaim(faction, RecruitsFactionBridge.unclaimedChunks(faction, cx, cz, footprint));
    }

    public static int expandClaim(ServerLevel level, FactionData faction, List<ChunkPos> needed) {
        if (needed.isEmpty()) {
            return 0;
        }
        RecruitsClaim ours = RecruitsFactionBridge.claimOf(faction);
        if (ours == null) {
            return 0;
        }
        int added = 0;
        for (ChunkPos cp : needed) {
            if (ours.containsChunk(cp)) continue;
            ours.addChunk(cp);
            ++added;
        }
        if (added > 0) {
            if (!ours.isUnderSiege) {
                ours.resetHealth();
            }
            ClaimEvents.recruitsClaimManager.addOrUpdateClaim(level, ours);
            ClaimEvents.recruitsClaimManager.broadcastClaimUpdateToAll(level, ours);
            RecruitsVillages.LOGGER.info("Faction '{}' expanded its claim by {} chunk(s) (now {})", new Object[]{faction.getName(), added, ours.getClaimedChunks().size()});
        }
        return added;
    }

    public static boolean transferClaimOwnership(ServerLevel level, FactionData village, String newTeamName) {
        if (ClaimEvents.recruitsClaimManager == null) {
            return false;
        }
        RecruitsFaction rf = FactionEvents.recruitsFactionManager.getFactionByStringID(newTeamName);
        if (rf == null) {
            return false;
        }
        RecruitsClaim claim = ClaimEvents.recruitsClaimManager.getClaim(ChunkPos.containing(village.getCenterPos()));
        if (claim == null) {
            return false;
        }
        claim.setOwnerFaction(rf);
        if (!claim.isUnderSiege) {
            claim.resetHealth();
        }
        ClaimEvents.recruitsClaimManager.addOrUpdateClaim(level, claim);
        ClaimEvents.recruitsClaimManager.broadcastClaimUpdateToAll(level, claim);
        return true;
    }

    public static void growClaimForDevelopment(ServerLevel level, FactionData faction, int devBuildingCount) {
        if (ClaimEvents.recruitsClaimManager == null) {
            return;
        }
        int perRing = (Integer)RecruitsVillagesConfig.BUILDINGS_PER_CLAIM_RING.get();
        if (perRing <= 0) {
            return;
        }
        RecruitsClaim claim = RecruitsFactionBridge.claimOf(faction);
        if (claim == null) {
            return;
        }
        int baseR = (Integer)RecruitsVillagesConfig.CLAIM_RADIUS_CHUNKS.get();
        int maxChunks = (Integer)RecruitsVillagesConfig.MAX_CLAIM_CHUNKS.get();
        int maxRByCap = (int)((Math.sqrt(maxChunks) - 1.0) / 2.0);
        int maxR = Math.min(Math.max(baseR, (Integer)RecruitsVillagesConfig.VILLAGE_BUILD_RADIUS.get() / 16), maxRByCap);
        int baseChunks = (2 * baseR + 1) * (2 * baseR + 1);
        int target = Math.min(maxChunks, baseChunks + RecruitsFactionBridge.targetExtraChunks(devBuildingCount, baseR, perRing));
        int budget = target - claim.getClaimedChunks().size();
        if (budget <= 0) {
            return;
        }
        ChunkPos center = ChunkPos.containing(faction.getCenterPos());
        List all = ClaimEvents.recruitsClaimManager.getAllClaims();
        Random rng = new Random(faction.getId().getMostSignificantBits() ^ 0x9E3779B97F4A7C15L);
        ArrayList<ChunkPos> toAdd = new ArrayList<ChunkPos>();
        block0: for (int dist = baseR + 1; dist <= maxR && toAdd.size() < budget; ++dist) {
            List<ChunkPos> ring = RecruitsFactionBridge.chunksAtChebyshev(center, dist);
            Collections.shuffle(ring, rng);
            for (ChunkPos cp : ring) {
                RecruitsClaim at;
                if (toAdd.size() >= budget) continue block0;
                if (claim.containsChunk(cp) || (at = RecruitsClaimManager.getClaimAt((ChunkPos)cp, (List)all)) != null && !at.getUUID().equals(claim.getUUID())) continue;
                toAdd.add(cp);
            }
        }
        if (!toAdd.isEmpty()) {
            RecruitsFactionBridge.expandClaim(level, faction, toAdd);
        }
    }

    private static int targetExtraChunks(int dev, int baseR, int perRing) {
        int fullRings = dev / perRing;
        int total = 0;
        for (int k = 1; k <= fullRings; ++k) {
            total += 8 * (baseR + k);
        }
        int rem = dev % perRing;
        if (rem > 0) {
            int ring = 8 * (baseR + fullRings + 1);
            int base = ring / perRing;
            int extra = ring % perRing;
            total += base * rem + Math.max(0, rem - (perRing - extra));
        }
        return total;
    }

    private static List<ChunkPos> chunksAtChebyshev(ChunkPos c, int dist) {
        ArrayList<ChunkPos> out = new ArrayList<ChunkPos>();
        for (int dx = -dist; dx <= dist; ++dx) {
            for (int dz = -dist; dz <= dist; ++dz) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != dist) continue;
                out.add(new ChunkPos(c.x() + dx, c.z() + dz));
            }
        }
        return out;
    }

    public static boolean ownsChunkAt(FactionData faction, ChunkPos cp) {
        if (ClaimEvents.recruitsClaimManager == null) {
            return false;
        }
        String team = faction.getStringID();
        if (team == null || team.isEmpty()) {
            return false;
        }
        RecruitsClaim at = ClaimEvents.recruitsClaimManager.getClaim(cp);
        return at != null && team.equals(at.getOwnerFactionStringID());
    }

    public static void assignRecruit(ServerLevel level, FactionData faction, AbstractRecruitEntity recruit) {
        String teamName = faction.getStringID();
        if (teamName == null || teamName.isEmpty()) {
            return;
        }
        PlayerTeam team = level.getScoreboard().getPlayerTeam(teamName);
        if (team != null) {
            FactionEvents.addRecruitToTeam((AbstractRecruitEntity)recruit, (Team)team, (ServerLevel)level);
        }
    }

    private static String uniqueTeamName(String name, Scoreboard scoreboard) {
        String base = name.toLowerCase().replaceAll("[^a-z0-9_]", "_");
        if (base.isEmpty()) {
            base = "village";
        }
        if (base.length() > 13) {
            base = base.substring(0, 13);
        }
        String candidate = base;
        int i = 1;
        while (scoreboard.getPlayerTeam(candidate) != null || FactionEvents.recruitsFactionManager.isNameInUse(candidate)) {
            String suffix = String.valueOf(i++);
            candidate = base.substring(0, Math.min(base.length(), 13 - suffix.length())) + suffix;
        }
        return candidate;
    }

    private static DyeColor pickColor(FactionData faction) {
        int idx = Math.floorMod(faction.getId().hashCode(), 16);
        return DyeColor.byId((int)idx);
    }

    private static CompoundTag generateBanner(FactionData faction, DyeColor base) {
        Random rng = new Random(faction.getId().getMostSignificantBits() ^ faction.getId().getLeastSignificantBits());
        Item bannerItem = BuiltInRegistries.ITEM.get(Identifier.fromNamespaceAndPath("minecraft", base.getName() + "_banner")).map(reference -> reference.value()).orElseGet(() -> BuiltInRegistries.ITEM.get(Identifier.parse("minecraft:white_banner")).map(reference -> reference.value()).orElseThrow());
        ItemStack stack = new ItemStack(bannerItem);
        ListTag patterns = new ListTag();
        DyeColor prev = base;
        prev = RecruitsFactionBridge.addPattern(patterns, FIELD_PATTERNS[rng.nextInt(FIELD_PATTERNS.length)], RecruitsFactionBridge.differentColor(rng, prev));
        prev = RecruitsFactionBridge.addPattern(patterns, CHARGE_PATTERNS[rng.nextInt(CHARGE_PATTERNS.length)], RecruitsFactionBridge.differentColor(rng, prev));
        if (rng.nextInt(10) < 4) {
            RecruitsFactionBridge.addPattern(patterns, rng.nextBoolean() ? "bo" : "cbo", RecruitsFactionBridge.differentColor(rng, prev));
        }
        CompoundTag blockEntityTag = new CompoundTag();
        blockEntityTag.put("Patterns", (Tag)patterns);
        CompoundTag tag = new CompoundTag();
        tag.put("BlockEntityTag", blockEntityTag);
        CompoundTag serialized = new CompoundTag();
        serialized.putString("id", BuiltInRegistries.ITEM.getKey(bannerItem).toString());
        serialized.putByte("Count", (byte)1);
        serialized.put("tag", tag);
        return serialized;
    }

    private static DyeColor addPattern(ListTag patterns, String hashname, DyeColor color) {
        CompoundTag layer = new CompoundTag();
        layer.putInt("Color", color.getId());
        layer.putString("Pattern", hashname);
        patterns.add(layer);
        return color;
    }

    private static DyeColor differentColor(Random rng, DyeColor avoid) {
        DyeColor c;
        while ((c = DyeColor.byId((int)rng.nextInt(16))) == avoid) {
        }
        return c;
    }

    private RecruitsFactionBridge() {
    }
}

