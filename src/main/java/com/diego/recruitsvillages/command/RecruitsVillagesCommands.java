/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.command;

import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.LivingVillagesSavedData;
import com.diego.recruitsvillages.data.RecruitUnit;
import com.diego.recruitsvillages.data.StructureSlot;
import com.diego.recruitsvillages.faction.VillageFounder;
import com.diego.recruitsvillages.materialize.MaterializationManager;
import com.diego.recruitsvillages.network.OpenRelationsMessage;
import com.diego.recruitsvillages.network.OpenVillageScreenMessage;
import com.diego.recruitsvillages.network.RVNetwork;
import com.diego.recruitsvillages.network.VillageScreenData;
import com.diego.recruitsvillages.player.PlayerFactionService;
import com.diego.recruitsvillages.player.TutorialBook;
import com.diego.recruitsvillages.sim.Economy;
import com.diego.recruitsvillages.sim.OfflineSimulation;
import com.diego.recruitsvillages.sim.Population;
import com.diego.recruitsvillages.war.WarManager;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.ArrayList;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid="recruitsvillages")
public final class RecruitsVillagesCommands {
    private static final SuggestionProvider<CommandSourceStack> TYPE_SUGGESTIONS = (ctx, builder) -> SharedSuggestionProvider.m_82970_(PlayerFactionService.hireableTypes(), (SuggestionsBuilder)builder);
    private static final SuggestionProvider<CommandSourceStack> GROUP_SUGGESTIONS = (ctx, builder) -> {
        ServerPlayer player = ((CommandSourceStack)ctx.getSource()).m_230896_();
        if (player != null) {
            return SharedSuggestionProvider.m_82970_(PlayerFactionService.groupNames(player), (SuggestionsBuilder)builder);
        }
        return builder.buildFuture();
    };

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.m_82127_((String)"rvfaction").requires(cs -> cs.m_6761_(2))).then(Commands.m_82127_((String)"found").then(Commands.m_82129_((String)"name", (ArgumentType)StringArgumentType.string()).executes(RecruitsVillagesCommands::found)))).then(Commands.m_82127_((String)"create").then(Commands.m_82129_((String)"name", (ArgumentType)StringArgumentType.string()).executes(RecruitsVillagesCommands::found)))).then(Commands.m_82127_((String)"list").executes(RecruitsVillagesCommands::list))).then(Commands.m_82127_((String)"info").then(Commands.m_82129_((String)"name", (ArgumentType)StringArgumentType.string()).executes(RecruitsVillagesCommands::info)))).then(Commands.m_82127_((String)"why").then(Commands.m_82129_((String)"name", (ArgumentType)StringArgumentType.string()).executes(RecruitsVillagesCommands::why)))).then(Commands.m_82127_((String)"remove").then(Commands.m_82129_((String)"name", (ArgumentType)StringArgumentType.string()).executes(RecruitsVillagesCommands::remove)))).then(((LiteralArgumentBuilder)Commands.m_82127_((String)"step").executes(ctx -> RecruitsVillagesCommands.step((CommandContext<CommandSourceStack>)ctx, 1))).then(Commands.m_82129_((String)"count", (ArgumentType)IntegerArgumentType.integer((int)1, (int)500)).executes(ctx -> RecruitsVillagesCommands.step((CommandContext<CommandSourceStack>)ctx, IntegerArgumentType.getInteger((CommandContext)ctx, (String)"count")))))).then(Commands.m_82127_((String)"materialize").then(Commands.m_82129_((String)"name", (ArgumentType)StringArgumentType.string()).executes(RecruitsVillagesCommands::materialize)))).then(Commands.m_82127_((String)"dematerialize").then(Commands.m_82129_((String)"name", (ArgumentType)StringArgumentType.string()).executes(RecruitsVillagesCommands::dematerialize)))).then(Commands.m_82127_((String)"war").then(Commands.m_82129_((String)"attacker", (ArgumentType)StringArgumentType.string()).then(Commands.m_82129_((String)"defender", (ArgumentType)StringArgumentType.string()).executes(RecruitsVillagesCommands::warAdmin))))).then(Commands.m_82127_((String)"resolve").then(Commands.m_82129_((String)"attacker", (ArgumentType)StringArgumentType.string()).then(Commands.m_82129_((String)"defender", (ArgumentType)StringArgumentType.string()).executes(RecruitsVillagesCommands::resolveAbstract)))));
        event.getDispatcher().register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.m_82127_((String)"rvwar").then(Commands.m_82127_((String)"accept").executes(RecruitsVillagesCommands::warAccept))).then(Commands.m_82127_((String)"decline").executes(RecruitsVillagesCommands::warDecline))).then(Commands.m_82127_((String)"defend").executes(RecruitsVillagesCommands::warDefend))).then(Commands.m_82129_((String)"target", (ArgumentType)StringArgumentType.string()).executes(RecruitsVillagesCommands::warRequest)));
        event.getDispatcher().register((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.m_82127_((String)"rvfind").requires(cs -> cs.m_6761_(2))).executes(RecruitsVillagesCommands::find));
        event.getDispatcher().register((LiteralArgumentBuilder)Commands.m_82127_((String)"rvrelations").executes(RecruitsVillagesCommands::relations));
        event.getDispatcher().register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.m_82127_((String)"rvcleanup").requires(cs -> cs.m_6761_(2))).executes(ctx -> RecruitsVillagesCommands.cleanup((CommandContext<CommandSourceStack>)ctx, null))).then(Commands.m_82129_((String)"name", (ArgumentType)StringArgumentType.string()).executes(ctx -> RecruitsVillagesCommands.cleanup((CommandContext<CommandSourceStack>)ctx, StringArgumentType.getString((CommandContext)ctx, (String)"name")))));
        event.getDispatcher().register((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.m_82127_((String)"rvvillage").executes(ctx -> RecruitsVillagesCommands.village((CommandContext<CommandSourceStack>)ctx, null))).then(Commands.m_82129_((String)"name", (ArgumentType)StringArgumentType.string()).executes(ctx -> RecruitsVillagesCommands.village((CommandContext<CommandSourceStack>)ctx, StringArgumentType.getString((CommandContext)ctx, (String)"name")))));
        event.getDispatcher().register((LiteralArgumentBuilder)Commands.m_82127_((String)"rvjoin").executes(RecruitsVillagesCommands::join));
        event.getDispatcher().register((LiteralArgumentBuilder)Commands.m_82127_((String)"rvguide").executes(RecruitsVillagesCommands::guide));
        event.getDispatcher().register((LiteralArgumentBuilder)Commands.m_82127_((String)"rvgarrison").executes(RecruitsVillagesCommands::garrison));
        event.getDispatcher().register((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.m_82127_((String)"rvtphome").then(Commands.m_82127_((String)"yes").executes(ctx -> RecruitsVillagesCommands.teleportHome((CommandContext<CommandSourceStack>)ctx, true)))).then(Commands.m_82127_((String)"no").executes(ctx -> RecruitsVillagesCommands.teleportHome((CommandContext<CommandSourceStack>)ctx, false))));
        event.getDispatcher().register((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.m_82127_((String)"rvhire").executes(ctx -> RecruitsVillagesCommands.hire((CommandContext<CommandSourceStack>)ctx, null, 1, null))).then(((RequiredArgumentBuilder)Commands.m_82129_((String)"type", (ArgumentType)StringArgumentType.word()).suggests(TYPE_SUGGESTIONS).executes(ctx -> RecruitsVillagesCommands.hire((CommandContext<CommandSourceStack>)ctx, StringArgumentType.getString((CommandContext)ctx, (String)"type"), 1, null))).then(((RequiredArgumentBuilder)Commands.m_82129_((String)"count", (ArgumentType)IntegerArgumentType.integer((int)1, (int)1000)).executes(ctx -> RecruitsVillagesCommands.hire((CommandContext<CommandSourceStack>)ctx, StringArgumentType.getString((CommandContext)ctx, (String)"type"), IntegerArgumentType.getInteger((CommandContext)ctx, (String)"count"), null))).then(Commands.m_82129_((String)"group", (ArgumentType)StringArgumentType.greedyString()).suggests(GROUP_SUGGESTIONS).executes(ctx -> RecruitsVillagesCommands.hire((CommandContext<CommandSourceStack>)ctx, StringArgumentType.getString((CommandContext)ctx, (String)"type"), IntegerArgumentType.getInteger((CommandContext)ctx, (String)"count"), StringArgumentType.getString((CommandContext)ctx, (String)"group")))))));
    }

    private static int found(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        String name = StringArgumentType.getString(ctx, (String)"name");
        FactionData faction = VillageFounder.found(source.m_81377_().m_129783_(), name, BlockPos.m_274446_((Position)source.m_81371_()));
        MaterializationManager.materialize(source.m_81377_().m_129783_(), faction);
        source.m_288197_(() -> Component.m_237113_((String)("Founded '" + name + "' ")).m_130940_(ChatFormatting.GREEN).m_7220_((Component)Component.m_237113_((String)("(team " + faction.getStringID() + ", " + faction.getRecruitCount() + " recruits) at " + faction.getCenterPos().m_123344_())).m_130940_(ChatFormatting.GRAY)), true);
        return 1;
    }

    private static int list(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        LivingVillagesSavedData data = LivingVillagesSavedData.get(source.m_81377_());
        if (data.size() == 0) {
            source.m_288197_(() -> Component.m_237113_((String)"No factions in the model.").m_130940_(ChatFormatting.YELLOW), false);
            return 0;
        }
        source.m_288197_(() -> Component.m_237113_((String)(data.size() + " faction(s):")).m_130940_(ChatFormatting.GOLD), false);
        for (FactionData f : data.getFactions()) {
            source.m_288197_(() -> Component.m_237113_((String)(" \u2022 " + f.getName())).m_130940_(ChatFormatting.WHITE).m_7220_((Component)Component.m_237113_((String)(" [civ " + f.getCivilianCount() + ", recruits " + f.getRecruitCount() + ", em " + f.getEmeralds() + "]")).m_130940_(ChatFormatting.GRAY)), false);
        }
        return data.size();
    }

    private static int why(CommandContext<CommandSourceStack> ctx) {
        boolean materialized;
        String name;
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        LivingVillagesSavedData data = LivingVillagesSavedData.get(source.m_81377_());
        FactionData f = RecruitsVillagesCommands.findByName(data, name = StringArgumentType.getString(ctx, (String)"name"));
        if (f == null) {
            source.m_81352_((Component)Component.m_237113_((String)("No faction named '" + name + "'.")));
            return 0;
        }
        source.m_288197_(() -> Component.m_237113_((String)("Why '" + f.getName() + "' is where it is")).m_130940_(ChatFormatting.GOLD), false);
        int total = Population.total(f);
        int cap = Population.capacity(f);
        RecruitsVillagesCommands.send(source, "population", total + " of " + cap + " beds (" + Population.houses(f) + " built houses, " + Population.placedHouses(f) + " standing)");
        RecruitsVillagesCommands.send(source, "split", f.getCivilianCount() + " civilians (" + Population.jobless(f) + " spare, " + Population.workers(f) + " employed), " + f.getRecruitCount() + " soldiers");
        RecruitsVillagesCommands.send(source, "treasury", f.getEmeralds() + "e");
        RecruitsVillagesCommands.send(source, "sim step", String.valueOf(f.getSimStep()));
        StructureSlot pending = null;
        for (StructureSlot s : f.getStructures()) {
            if (s.isBuilt()) continue;
            pending = s;
            break;
        }
        if (pending != null) {
            int cost = Economy.structureCost(pending.getType());
            if (!pending.isConstructionPaid()) {
                int land = f.getConstructedBuildings() < (Integer)RecruitsVillagesConfig.FIRST_FREE_BUILDINGS.get() ? 0 : (Integer)RecruitsVillagesConfig.LAND_COST_ESTIMATE.get();
                int need = cost + land;
                RecruitsVillagesCommands.send(source, "building", pending.getType() + " \u2014 NOT STARTED, needs " + need + "e, has " + f.getEmeralds() + "e (short " + Math.max(0, need - f.getEmeralds()) + ")");
            } else {
                RecruitsVillagesCommands.send(source, "building", pending.getType() + " \u2014 " + pending.getBuildProgress() + "/" + String.valueOf(RecruitsVillagesConfig.STRUCTURE_THRESHOLD.get()) + " (paid, timer running)");
            }
        } else {
            RecruitsVillagesCommands.send(source, "building", "nothing queued");
        }
        if (f.getHouseLimit() >= 0) {
            RecruitsVillagesCommands.send(source, "HOUSING CAPPED", "the ground would not take more than " + f.getHouseLimit() + " house(s) here \u2014 this village will not grow past its current beds");
        }
        if (WarManager.isBesieged(f.getId())) {
            RecruitsVillagesCommands.send(source, "under siege", "all work is stopped until it is over");
        }
        RecruitsVillagesCommands.send(source, "loaded", (materialized = MaterializationManager.isMaterialized(f.getId())) ? "yes \u2014 entities are live" : "no \u2014 simulated only (this is normal)");
        return 1;
    }

    private static int guide(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ((CommandSourceStack)ctx.getSource()).m_230896_();
        if (player == null) {
            ((CommandSourceStack)ctx.getSource()).m_81352_((Component)Component.m_237113_((String)"Only a player can open the guide."));
            return 0;
        }
        TutorialBook.open(player);
        return 1;
    }

    private static int info(CommandContext<CommandSourceStack> ctx) {
        String name;
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        LivingVillagesSavedData data = LivingVillagesSavedData.get(source.m_81377_());
        FactionData f = RecruitsVillagesCommands.findByName(data, name = StringArgumentType.getString(ctx, (String)"name"));
        if (f == null) {
            source.m_81352_((Component)Component.m_237113_((String)("No faction named '" + name + "'.")));
            return 0;
        }
        source.m_288197_(() -> Component.m_237113_((String)("Faction '" + f.getName() + "'")).m_130940_(ChatFormatting.GOLD), false);
        RecruitsVillagesCommands.send(source, "id", f.getId().toString());
        FactionData capital = data.getCapital(f);
        RecruitsVillagesCommands.send(source, "faction", (String)(f.isCapital() ? "capital of its own faction" : "village of '" + capital.getName() + "' (" + data.getFactionVillages(f).size() + " villages)"));
        RecruitsVillagesCommands.send(source, "center", f.getCenterPos().m_123344_());
        RecruitsVillagesCommands.send(source, "civilians", String.valueOf(f.getCivilianCount()));
        RecruitsVillagesCommands.send(source, "recruits", String.valueOf(f.getRecruitCount()));
        RecruitUnit leaderUnit = f.getLeaderUnit();
        RecruitsVillagesCommands.send(source, "leader", (String)(leaderUnit == null ? "none" : leaderUnit.getType() + " lvl " + leaderUnit.getLevel()));
        RecruitsVillagesCommands.send(source, "resources", "emeralds " + f.getEmeralds() + ", food " + f.getFood());
        RecruitsVillagesCommands.send(source, "structures", String.valueOf(f.getStructures().size()));
        for (RecruitUnit u : f.getRoster()) {
            RecruitsVillagesCommands.send(source, "  roster", u.getType() + " lvl " + u.getLevel() + " armour " + u.getArmourTier() + " weapon " + u.getWeaponTier());
        }
        return 1;
    }

    private static int remove(CommandContext<CommandSourceStack> ctx) {
        String name;
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        LivingVillagesSavedData data = LivingVillagesSavedData.get(source.m_81377_());
        FactionData f = RecruitsVillagesCommands.findByName(data, name = StringArgumentType.getString(ctx, (String)"name"));
        if (f == null) {
            source.m_81352_((Component)Component.m_237113_((String)("No faction named '" + name + "'.")));
            return 0;
        }
        data.removeFaction(f.getId());
        source.m_288197_(() -> Component.m_237113_((String)("Removed faction '" + f.getName() + "'.")).m_130940_(ChatFormatting.RED), true);
        return 1;
    }

    private static int step(CommandContext<CommandSourceStack> ctx, int count) {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        LivingVillagesSavedData data = LivingVillagesSavedData.get(source.m_81377_());
        if (data.size() == 0) {
            source.m_81352_((Component)Component.m_237113_((String)"No factions to advance."));
            return 0;
        }
        ServerLevel overworld = source.m_81377_().m_129783_();
        for (int i = 0; i < count; ++i) {
            data.tickElapsed();
            for (FactionData f : data.getFactions()) {
                OfflineSimulation.advance(overworld, f, true);
            }
        }
        data.m_77762_();
        source.m_288197_(() -> Component.m_237113_((String)("Advanced " + data.size() + " faction(s) by " + count + " step(s).")).m_130940_(ChatFormatting.AQUA), true);
        return count;
    }

    private static int warAdmin(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        ServerLevel level = source.m_81377_().m_129783_();
        LivingVillagesSavedData data = LivingVillagesSavedData.get(level);
        FactionData attacker = RecruitsVillagesCommands.findByName(data, StringArgumentType.getString(ctx, (String)"attacker"));
        FactionData defender = RecruitsVillagesCommands.findByName(data, StringArgumentType.getString(ctx, (String)"defender"));
        if (attacker == null || defender == null) {
            source.m_81352_((Component)Component.m_237113_((String)"Attacker or defender faction not found."));
            return 0;
        }
        if (!WarManager.canWageWar(attacker)) {
            source.m_81352_((Component)Component.m_237113_((String)(attacker.getName() + " needs at least " + WarManager.minWarRecruits() + " recruits to go to war.")));
            return 0;
        }
        if (WarManager.declareWar(level, attacker, defender, null)) {
            source.m_288197_(() -> Component.m_237113_((String)(attacker.getName() + " \u2192 war \u2192 " + defender.getName())).m_130940_(ChatFormatting.GOLD), true);
            return 1;
        }
        source.m_81352_((Component)Component.m_237113_((String)"War could not start (same faction, or one is already at war)."));
        return 0;
    }

    private static int resolveAbstract(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        ServerLevel level = source.m_81377_().m_129783_();
        LivingVillagesSavedData data = LivingVillagesSavedData.get(level);
        FactionData attacker = RecruitsVillagesCommands.findByName(data, StringArgumentType.getString(ctx, (String)"attacker"));
        FactionData defender = RecruitsVillagesCommands.findByName(data, StringArgumentType.getString(ctx, (String)"defender"));
        if (attacker == null || defender == null || attacker == defender) {
            source.m_81352_((Component)Component.m_237113_((String)"Need two distinct existing factions."));
            return 0;
        }
        WarManager.resolveAbstract(level, attacker, defender);
        source.m_288197_(() -> Component.m_237113_((String)("Resolved " + attacker.getName() + " vs " + defender.getName() + " abstractly.")).m_130940_(ChatFormatting.AQUA), true);
        return 1;
    }

    private static int warRequest(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        ServerPlayer player = source.m_81375_();
        ServerLevel level = player.m_284548_();
        FactionData attacker = PlayerFactionService.factionOfPlayer(level, player);
        if (attacker == null) {
            source.m_81352_((Component)Component.m_237113_((String)"Join a village first \u2014 you declare war on its behalf."));
            return 0;
        }
        FactionData defender = RecruitsVillagesCommands.findByName(LivingVillagesSavedData.get(level), StringArgumentType.getString(ctx, (String)"target"));
        if (defender == null) {
            source.m_81352_((Component)Component.m_237113_((String)"Target village not found."));
            return 0;
        }
        if (!WarManager.canWageWar(attacker)) {
            source.m_81352_((Component)Component.m_237113_((String)("Your village needs at least " + WarManager.minWarRecruits() + " recruits to go to war.")));
            return 0;
        }
        if (WarManager.declareWar(level, attacker, defender, player)) {
            source.m_288197_(() -> Component.m_237113_((String)("War declared on " + defender.getName() + "!")).m_130940_(ChatFormatting.GOLD), false);
            return 1;
        }
        source.m_81352_((Component)Component.m_237113_((String)"War could not start (target is you, or someone is already at war)."));
        return 0;
    }

    private static int warAccept(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        ServerPlayer player = source.m_81375_();
        if (WarManager.accept(player.m_284548_(), player)) {
            return 1;
        }
        source.m_81352_((Component)Component.m_237113_((String)"No pending war for your faction to join."));
        return 0;
    }

    private static int warDefend(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        ServerPlayer player = source.m_81375_();
        ServerLevel level = player.m_284548_();
        LivingVillagesSavedData data = LivingVillagesSavedData.get(level);
        int code = WarManager.requestDefend(level, player);
        if (code == 0) {
            source.m_81352_((Component)Component.m_237113_((String)"Your faction isn't defending against any war right now."));
            return 0;
        }
        if (code == 2) {
            FactionData own = PlayerFactionService.factionOfPlayer(level, player);
            FactionData def = WarManager.defendingVillage(level, player);
            if (own != null && def != null) {
                RVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), (Object)OpenVillageScreenMessage.asDefendPrompt(VillageScreenData.build(level, data, own, false, player), def.getName()));
            }
        }
        return 1;
    }

    private static int warDecline(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        ServerPlayer player = source.m_81375_();
        if (WarManager.decline(player.m_284548_(), player)) {
            return 1;
        }
        source.m_81352_((Component)Component.m_237113_((String)"No pending war for your faction to decline."));
        return 0;
    }

    private static int teleportHome(CommandContext<CommandSourceStack> ctx, boolean yes) throws CommandSyntaxException {
        ServerPlayer player = ((CommandSourceStack)ctx.getSource()).m_81375_();
        if (!WarManager.teleportHome(player.m_284548_(), player, yes)) {
            ((CommandSourceStack)ctx.getSource()).m_81352_((Component)Component.m_237113_((String)"Nothing to teleport home from right now."));
            return 0;
        }
        return 1;
    }

    private static int garrison(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        ServerPlayer player = source.m_81375_();
        int moved = WarManager.acceptGarrison(player.m_284548_(), player);
        if (moved > 0) {
            source.m_288197_(() -> Component.m_237113_((String)("Left " + moved + " troop(s) to hold the village.")), false);
            return moved;
        }
        if (moved == -1) {
            source.m_81352_((Component)Component.m_237113_((String)"No village to garrison right now."));
        } else if (moved == -2) {
            source.m_81352_((Component)Component.m_237113_((String)"That offer has expired \u2014 declare a new war to conquer again."));
        } else {
            source.m_81352_((Component)Component.m_237113_((String)"No eligible troops of yours nearby to leave behind."));
        }
        return 0;
    }

    private static int village(CommandContext<CommandSourceStack> ctx, @Nullable String name) throws CommandSyntaxException {
        FactionData faction;
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        ServerPlayer player = source.m_81375_();
        ServerLevel level = player.m_284548_();
        LivingVillagesSavedData data = LivingVillagesSavedData.get(level);
        if (name == null) {
            faction = PlayerFactionService.factionOfPlayer(level, player);
            if (faction == null) {
                faction = PlayerFactionService.nearestVillage(level, player);
            }
            if (faction == null) {
                source.m_81352_((Component)Component.m_237113_((String)"No village here. Stand in one, or join a faction."));
                return 0;
            }
        } else {
            if (!player.m_7500_()) {
                source.m_81352_((Component)Component.m_237113_((String)"Only in creative mode can you view other villages' screens."));
                return 0;
            }
            faction = RecruitsVillagesCommands.findByName(data, name);
            if (faction == null) {
                source.m_81352_((Component)Component.m_237113_((String)("No faction named '" + name + "'.")));
                return 0;
            }
        }
        RVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), (Object)VillageScreenData.build(level, data, faction, false, player));
        return 1;
    }

    private static int join(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        ServerPlayer player = source.m_81375_();
        ServerLevel level = player.m_284548_();
        FactionData faction = PlayerFactionService.nearestVillage(level, player);
        if (faction == null) {
            source.m_81352_((Component)Component.m_237113_((String)"No village center within range. Stand in a town hall."));
            return 0;
        }
        if (PlayerFactionService.join(player, level, faction)) {
            source.m_288197_(() -> Component.m_237113_((String)("Joined " + faction.getName() + ".")).m_130940_(ChatFormatting.GREEN), false);
            return 1;
        }
        source.m_81352_((Component)Component.m_237113_((String)(faction.getName() + " cannot accept you right now.")));
        return 0;
    }

    private static int hire(CommandContext<CommandSourceStack> ctx, String typeArg, int count, String group) throws CommandSyntaxException {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        ServerPlayer player = source.m_81375_();
        ServerLevel level = player.m_284548_();
        FactionData faction = PlayerFactionService.factionOfPlayer(level, player);
        if (faction == null) {
            source.m_81352_((Component)Component.m_237113_((String)"Join a village first (say the join phrase in its town hall)."));
            return 0;
        }
        String requested = typeArg == null || typeArg.isEmpty() ? Economy.recruitTypes().stream().findFirst().orElse("") : typeArg;
        String resolvedType = Economy.resolveRecruit(requested);
        if (resolvedType == null) {
            source.m_81352_((Component)Component.m_237113_((String)("'" + requested + "' isn't for hire. Available: " + String.join((CharSequence)", ", PlayerFactionService.hireableTypes()))));
            return 0;
        }
        String groupName = group == null || group.isBlank() ? "Infantry" : group.trim();
        int capped = Math.min(count, (Integer)RecruitsVillagesConfig.HIRE_MAX_PER_COMMAND.get());
        int hired = PlayerFactionService.hire(player, level, faction, resolvedType, capped, groupName);
        if (hired == 0) {
            source.m_81352_((Component)Component.m_237113_((String)"Could not hire any troops (not enough emeralds?)."));
            return 0;
        }
        int h = hired;
        source.m_288197_(() -> Component.m_237113_((String)("Hired " + h + " " + resolvedType + " into " + groupName + " for " + faction.getName() + ".")).m_130940_(ChatFormatting.AQUA), false);
        return hired;
    }

    private static int materialize(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        LivingVillagesSavedData data = LivingVillagesSavedData.get(source.m_81377_());
        FactionData f = RecruitsVillagesCommands.findByName(data, StringArgumentType.getString(ctx, (String)"name"));
        if (f == null) {
            source.m_81352_((Component)Component.m_237113_((String)("No faction named '" + StringArgumentType.getString(ctx, (String)"name") + "'.")));
            return 0;
        }
        if (MaterializationManager.isManaged(f.getId())) {
            source.m_81352_((Component)Component.m_237113_((String)("'" + f.getName() + "' is already materialized.")));
            return 0;
        }
        MaterializationManager.materialize(source.m_81377_().m_129783_(), f);
        source.m_288197_(() -> Component.m_237113_((String)("Materialized '" + f.getName() + "' at " + f.getCenterPos().m_123344_())).m_130940_(ChatFormatting.GREEN), true);
        return 1;
    }

    private static int relations(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        ServerPlayer player = source.m_230896_();
        if (player == null) {
            source.m_81352_((Component)Component.m_237113_((String)"Only a player can open the relations atlas."));
            return 0;
        }
        if (!player.m_7500_()) {
            source.m_81352_((Component)Component.m_237113_((String)"The relations atlas is a creative-mode tool."));
            return 0;
        }
        RVNetwork.sendTo(player, OpenRelationsMessage.build(source.m_81377_().m_129783_(), null, false));
        return 1;
    }

    private static int cleanup(CommandContext<CommandSourceStack> ctx, @Nullable String name) {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        LivingVillagesSavedData data = LivingVillagesSavedData.get(source.m_81377_());
        ServerLevel level = source.m_81377_().m_129783_();
        ArrayList<FactionData> targets = new ArrayList<FactionData>();
        if (name == null) {
            for (FactionData f : data.getFactions()) {
                if (f.isPlayerFaction()) continue;
                targets.add(f);
            }
        } else {
            FactionData f = RecruitsVillagesCommands.findByName(data, name);
            if (f == null) {
                source.m_81352_((Component)Component.m_237113_((String)("No village named '" + name + "'.")));
                return 0;
            }
            targets.add(f);
        }
        if (targets.isEmpty()) {
            source.m_81352_((Component)Component.m_237113_((String)"There are no villages to clean up."));
            return 0;
        }
        int villagers = 0;
        int soldiers = 0;
        int livestock = 0;
        int partial = 0;
        for (FactionData f : targets) {
            MaterializationManager.Cleaned c = MaterializationManager.cleanup(level, f);
            villagers += c.villagers();
            soldiers += c.soldiers();
            livestock += c.livestock();
            if (c.loaded()) continue;
            ++partial;
        }
        int v = villagers;
        int s = soldiers;
        int a = livestock;
        int n = targets.size();
        int p = partial;
        if (v + s + a == 0) {
            source.m_288197_(() -> Component.m_237113_((String)("Nothing to clean up across " + n + " village(s) \u2014 everyone standing there is accounted for.")).m_130940_(ChatFormatting.GREEN), true);
        } else {
            source.m_288197_(() -> Component.m_237113_((String)("Cleaned " + n + " village(s): removed " + v + " villager(s), " + s + " soldier(s), " + a + " animal(s)." + (String)(p > 0 ? " " + p + " could only be read in part \u2014 run it again from closer to finish them." : ""))).m_130940_(ChatFormatting.GREEN), true);
        }
        return 1;
    }

    private static int dematerialize(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        LivingVillagesSavedData data = LivingVillagesSavedData.get(source.m_81377_());
        FactionData f = RecruitsVillagesCommands.findByName(data, StringArgumentType.getString(ctx, (String)"name"));
        if (f == null) {
            source.m_81352_((Component)Component.m_237113_((String)("No faction named '" + StringArgumentType.getString(ctx, (String)"name") + "'.")));
            return 0;
        }
        if (!MaterializationManager.isManaged(f.getId())) {
            source.m_81352_((Component)Component.m_237113_((String)("'" + f.getName() + "' is not materialized.")));
            return 0;
        }
        MaterializationManager.dematerialize(f);
        source.m_288197_(() -> Component.m_237113_((String)("Dematerialized '" + f.getName() + "' (recruits " + f.getRecruitCount() + " captured).")).m_130940_(ChatFormatting.YELLOW), true);
        return 1;
    }

    private static int find(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        ServerPlayer player = source.m_81375_();
        LivingVillagesSavedData data = LivingVillagesSavedData.get(source.m_81377_());
        if (data.size() == 0) {
            source.m_81352_((Component)Component.m_237113_((String)"No villages exist yet. Explore to generate some, or /rvfaction found <name>."));
            return 0;
        }
        BlockPos from = player.m_20183_();
        FactionData nearest = null;
        double bestSqr = Double.MAX_VALUE;
        for (FactionData f : data.getFactions()) {
            double d = f.getCenterPos().m_123331_((Vec3i)from);
            if (!(d < bestSqr)) continue;
            bestSqr = d;
            nearest = f;
        }
        FactionData n = nearest;
        BlockPos c = n.getCenterPos();
        int dist = (int)Math.round(Math.sqrt(bestSqr));
        boolean live = MaterializationManager.isMaterialized(n.getId());
        source.m_288197_(() -> Component.m_237113_((String)("Nearest village '" + n.getName() + "' ")).m_130940_(ChatFormatting.GREEN).m_7220_((Component)Component.m_237113_((String)("at [" + c.m_123341_() + ", " + c.m_123342_() + ", " + c.m_123343_() + "] \u2014 " + dist + " blocks away")).m_130940_(ChatFormatting.WHITE)).m_7220_((Component)Component.m_237113_((String)(" (materialized: " + (live ? "yes" : "no") + ", " + data.size() + " total)")).m_130940_(ChatFormatting.GRAY)), false);
        return dist;
    }

    @Nullable
    private static FactionData findByName(LivingVillagesSavedData data, String name) {
        for (FactionData f : data.getFactions()) {
            if (!f.getName().equalsIgnoreCase(name)) continue;
            return f;
        }
        return null;
    }

    private static void send(CommandSourceStack source, String key, String value) {
        source.m_288197_(() -> Component.m_237113_((String)("  " + key + ": ")).m_130940_(ChatFormatting.GRAY).m_7220_((Component)Component.m_237113_((String)value).m_130940_(ChatFormatting.WHITE)), false);
    }

    private RecruitsVillagesCommands() {
    }
}

