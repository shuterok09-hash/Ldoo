/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.command;


import net.neoforged.fml.common.EventBusSubscriber;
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
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid="recruitsvillages")
public final class RecruitsVillagesCommands {
    private static final SuggestionProvider<CommandSourceStack> TYPE_SUGGESTIONS = (ctx, builder) -> SharedSuggestionProvider.suggest(PlayerFactionService.hireableTypes(), (SuggestionsBuilder)builder);
    private static final SuggestionProvider<CommandSourceStack> GROUP_SUGGESTIONS = (ctx, builder) -> {
        ServerPlayer player = ((CommandSourceStack)ctx.getSource()).getPlayer();
        if (player != null) {
            return SharedSuggestionProvider.suggest(PlayerFactionService.groupNames(player), (SuggestionsBuilder)builder);
        }
        return builder.buildFuture();
    };

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"rvfaction").requires(cs -> cs.hasPermission(2))).then(Commands.literal((String)"found").then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.string()).executes(RecruitsVillagesCommands::found)))).then(Commands.literal((String)"create").then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.string()).executes(RecruitsVillagesCommands::found)))).then(Commands.literal((String)"list").executes(RecruitsVillagesCommands::list))).then(Commands.literal((String)"info").then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.string()).executes(RecruitsVillagesCommands::info)))).then(Commands.literal((String)"why").then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.string()).executes(RecruitsVillagesCommands::why)))).then(Commands.literal((String)"remove").then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.string()).executes(RecruitsVillagesCommands::remove)))).then(((LiteralArgumentBuilder)Commands.literal((String)"step").executes(ctx -> RecruitsVillagesCommands.step((CommandContext<CommandSourceStack>)ctx, 1))).then(Commands.argument((String)"count", (ArgumentType)IntegerArgumentType.integer((int)1, (int)500)).executes(ctx -> RecruitsVillagesCommands.step((CommandContext<CommandSourceStack>)ctx, IntegerArgumentType.getInteger((CommandContext)ctx, (String)"count")))))).then(Commands.literal((String)"materialize").then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.string()).executes(RecruitsVillagesCommands::materialize)))).then(Commands.literal((String)"dematerialize").then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.string()).executes(RecruitsVillagesCommands::dematerialize)))).then(Commands.literal((String)"war").then(Commands.argument((String)"attacker", (ArgumentType)StringArgumentType.string()).then(Commands.argument((String)"defender", (ArgumentType)StringArgumentType.string()).executes(RecruitsVillagesCommands::warAdmin))))).then(Commands.literal((String)"resolve").then(Commands.argument((String)"attacker", (ArgumentType)StringArgumentType.string()).then(Commands.argument((String)"defender", (ArgumentType)StringArgumentType.string()).executes(RecruitsVillagesCommands::resolveAbstract)))));
        event.getDispatcher().register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"rvwar").then(Commands.literal((String)"accept").executes(RecruitsVillagesCommands::warAccept))).then(Commands.literal((String)"decline").executes(RecruitsVillagesCommands::warDecline))).then(Commands.literal((String)"defend").executes(RecruitsVillagesCommands::warDefend))).then(Commands.argument((String)"target", (ArgumentType)StringArgumentType.string()).executes(RecruitsVillagesCommands::warRequest)));
        event.getDispatcher().register((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"rvfind").requires(cs -> cs.hasPermission(2))).executes(RecruitsVillagesCommands::find));
        event.getDispatcher().register((LiteralArgumentBuilder)Commands.literal((String)"rvrelations").executes(RecruitsVillagesCommands::relations));
        event.getDispatcher().register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"rvcleanup").requires(cs -> cs.hasPermission(2))).executes(ctx -> RecruitsVillagesCommands.cleanup((CommandContext<CommandSourceStack>)ctx, null))).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.string()).executes(ctx -> RecruitsVillagesCommands.cleanup((CommandContext<CommandSourceStack>)ctx, StringArgumentType.getStringOr((CommandContext, "")ctx, (String)"name")))));
        event.getDispatcher().register((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"rvvillage").executes(ctx -> RecruitsVillagesCommands.village((CommandContext<CommandSourceStack>)ctx, null))).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.string()).executes(ctx -> RecruitsVillagesCommands.village((CommandContext<CommandSourceStack>)ctx, StringArgumentType.getStringOr((CommandContext, "")ctx, (String)"name")))));
        event.getDispatcher().register((LiteralArgumentBuilder)Commands.literal((String)"rvjoin").executes(RecruitsVillagesCommands::join));
        event.getDispatcher().register((LiteralArgumentBuilder)Commands.literal((String)"rvguide").executes(RecruitsVillagesCommands::guide));
        event.getDispatcher().register((LiteralArgumentBuilder)Commands.literal((String)"rvgarrison").executes(RecruitsVillagesCommands::garrison));
        event.getDispatcher().register((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"rvtphome").then(Commands.literal((String)"yes").executes(ctx -> RecruitsVillagesCommands.teleportHome((CommandContext<CommandSourceStack>)ctx, true)))).then(Commands.literal((String)"no").executes(ctx -> RecruitsVillagesCommands.teleportHome((CommandContext<CommandSourceStack>)ctx, false))));
        event.getDispatcher().register((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"rvhire").executes(ctx -> RecruitsVillagesCommands.hire((CommandContext<CommandSourceStack>)ctx, null, 1, null))).then(((RequiredArgumentBuilder)Commands.argument((String)"type", (ArgumentType)StringArgumentType.word()).suggests(TYPE_SUGGESTIONS).executes(ctx -> RecruitsVillagesCommands.hire((CommandContext<CommandSourceStack>)ctx, StringArgumentType.getStringOr((CommandContext, "")ctx, (String)"type"), 1, null))).then(((RequiredArgumentBuilder)Commands.argument((String)"count", (ArgumentType)IntegerArgumentType.integer((int)1, (int)1000)).executes(ctx -> RecruitsVillagesCommands.hire((CommandContext<CommandSourceStack>)ctx, StringArgumentType.getStringOr((CommandContext, "")ctx, (String)"type"), IntegerArgumentType.getInteger((CommandContext)ctx, (String)"count"), null))).then(Commands.argument((String)"group", (ArgumentType)StringArgumentType.greedyString()).suggests(GROUP_SUGGESTIONS).executes(ctx -> RecruitsVillagesCommands.hire((CommandContext<CommandSourceStack>)ctx, StringArgumentType.getStringOr((CommandContext, "")ctx, (String)"type"), IntegerArgumentType.getInteger((CommandContext)ctx, (String)"count"), StringArgumentType.getStringOr((CommandContext, "")ctx, (String)"group")))))));
    }

    private static int found(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        String name = StringArgumentType.getStringOr(ctx, (String, "")"name");
        FactionData faction = VillageFounder.found(source.getServer().overworld(), name, BlockPos.containing((Position)source.getPosition()));
        MaterializationManager.materialize(source.getServer().overworld(), faction);
        source.sendSuccess(() -> Component.literal((String)("Founded '" + name + "' ")).withStyle(ChatFormatting.GREEN).append((Component)Component.literal((String)("(team " + faction.getStringID() + ", " + faction.getRecruitCount() + " recruits) at " + faction.getCenterPos().toShortString())).withStyle(ChatFormatting.GRAY)), true);
        return 1;
    }

    private static int list(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        LivingVillagesSavedData data = LivingVillagesSavedData.get(source.getServer());
        if (data.size() == 0) {
            source.sendSuccess(() -> Component.literal((String)"No factions in the model.").withStyle(ChatFormatting.YELLOW), false);
            return 0;
        }
        source.sendSuccess(() -> Component.literal((String)(data.size() + " faction(s):")).withStyle(ChatFormatting.GOLD), false);
        for (FactionData f : data.getFactions()) {
            source.sendSuccess(() -> Component.literal((String)(" \u2022 " + f.getName())).withStyle(ChatFormatting.WHITE).append((Component)Component.literal((String)(" [civ " + f.getCivilianCount() + ", recruits " + f.getRecruitCount() + ", em " + f.getEmeralds() + "]")).withStyle(ChatFormatting.GRAY)), false);
        }
        return data.size();
    }

    private static int why(CommandContext<CommandSourceStack> ctx) {
        boolean materialized;
        String name;
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        LivingVillagesSavedData data = LivingVillagesSavedData.get(source.getServer());
        FactionData f = RecruitsVillagesCommands.findByName(data, name = StringArgumentType.getStringOr(ctx, (String, "")"name"));
        if (f == null) {
            source.sendFailure((Component)Component.literal((String)("No faction named '" + name + "'.")));
            return 0;
        }
        source.sendSuccess(() -> Component.literal((String)("Why '" + f.getName() + "' is where it is")).withStyle(ChatFormatting.GOLD), false);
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
        ServerPlayer player = ((CommandSourceStack)ctx.getSource()).getPlayer();
        if (player == null) {
            ((CommandSourceStack)ctx.getSource()).sendFailure((Component)Component.literal((String)"Only a player can open the guide."));
            return 0;
        }
        TutorialBook.open(player);
        return 1;
    }

    private static int info(CommandContext<CommandSourceStack> ctx) {
        String name;
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        LivingVillagesSavedData data = LivingVillagesSavedData.get(source.getServer());
        FactionData f = RecruitsVillagesCommands.findByName(data, name = StringArgumentType.getStringOr(ctx, (String, "")"name"));
        if (f == null) {
            source.sendFailure((Component)Component.literal((String)("No faction named '" + name + "'.")));
            return 0;
        }
        source.sendSuccess(() -> Component.literal((String)("Faction '" + f.getName() + "'")).withStyle(ChatFormatting.GOLD), false);
        RecruitsVillagesCommands.send(source, "id", f.getId().toString());
        FactionData capital = data.getCapital(f);
        RecruitsVillagesCommands.send(source, "faction", (String)(f.isCapital() ? "capital of its own faction" : "village of '" + capital.getName() + "' (" + data.getFactionVillages(f).size() + " villages)"));
        RecruitsVillagesCommands.send(source, "center", f.getCenterPos().toShortString());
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
        LivingVillagesSavedData data = LivingVillagesSavedData.get(source.getServer());
        FactionData f = RecruitsVillagesCommands.findByName(data, name = StringArgumentType.getStringOr(ctx, (String, "")"name"));
        if (f == null) {
            source.sendFailure((Component)Component.literal((String)("No faction named '" + name + "'.")));
            return 0;
        }
        data.removeFaction(f.getId());
        source.sendSuccess(() -> Component.literal((String)("Removed faction '" + f.getName() + "'.")).withStyle(ChatFormatting.RED), true);
        return 1;
    }

    private static int step(CommandContext<CommandSourceStack> ctx, int count) {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        LivingVillagesSavedData data = LivingVillagesSavedData.get(source.getServer());
        if (data.size() == 0) {
            source.sendFailure((Component)Component.literal((String)"No factions to advance."));
            return 0;
        }
        ServerLevel overworld = source.getServer().overworld();
        for (int i = 0; i < count; ++i) {
            data.tickElapsed();
            for (FactionData f : data.getFactions()) {
                OfflineSimulation.advance(overworld, f, true);
            }
        }
        data.setDirty();
        source.sendSuccess(() -> Component.literal((String)("Advanced " + data.size() + " faction(s) by " + count + " step(s).")).withStyle(ChatFormatting.AQUA), true);
        return count;
    }

    private static int warAdmin(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        ServerLevel level = source.getServer().overworld();
        LivingVillagesSavedData data = LivingVillagesSavedData.get(level);
        FactionData attacker = RecruitsVillagesCommands.findByName(data, StringArgumentType.getStringOr(ctx, (String, "")"attacker"));
        FactionData defender = RecruitsVillagesCommands.findByName(data, StringArgumentType.getStringOr(ctx, (String, "")"defender"));
        if (attacker == null || defender == null) {
            source.sendFailure((Component)Component.literal((String)"Attacker or defender faction not found."));
            return 0;
        }
        if (!WarManager.canWageWar(attacker)) {
            source.sendFailure((Component)Component.literal((String)(attacker.getName() + " needs at least " + WarManager.minWarRecruits() + " recruits to go to war.")));
            return 0;
        }
        if (WarManager.declareWar(level, attacker, defender, null)) {
            source.sendSuccess(() -> Component.literal((String)(attacker.getName() + " \u2192 war \u2192 " + defender.getName())).withStyle(ChatFormatting.GOLD), true);
            return 1;
        }
        source.sendFailure((Component)Component.literal((String)"War could not start (same faction, or one is already at war)."));
        return 0;
    }

    private static int resolveAbstract(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        ServerLevel level = source.getServer().overworld();
        LivingVillagesSavedData data = LivingVillagesSavedData.get(level);
        FactionData attacker = RecruitsVillagesCommands.findByName(data, StringArgumentType.getStringOr(ctx, (String, "")"attacker"));
        FactionData defender = RecruitsVillagesCommands.findByName(data, StringArgumentType.getStringOr(ctx, (String, "")"defender"));
        if (attacker == null || defender == null || attacker == defender) {
            source.sendFailure((Component)Component.literal((String)"Need two distinct existing factions."));
            return 0;
        }
        WarManager.resolveAbstract(level, attacker, defender);
        source.sendSuccess(() -> Component.literal((String)("Resolved " + attacker.getName() + " vs " + defender.getName() + " abstractly.")).withStyle(ChatFormatting.AQUA), true);
        return 1;
    }

    private static int warRequest(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        FactionData attacker = PlayerFactionService.factionOfPlayer(level, player);
        if (attacker == null) {
            source.sendFailure((Component)Component.literal((String)"Join a village first \u2014 you declare war on its behalf."));
            return 0;
        }
        FactionData defender = RecruitsVillagesCommands.findByName(LivingVillagesSavedData.get(level), StringArgumentType.getStringOr(ctx, (String, "")"target"));
        if (defender == null) {
            source.sendFailure((Component)Component.literal((String)"Target village not found."));
            return 0;
        }
        if (!WarManager.canWageWar(attacker)) {
            source.sendFailure((Component)Component.literal((String)("Your village needs at least " + WarManager.minWarRecruits() + " recruits to go to war.")));
            return 0;
        }
        if (WarManager.declareWar(level, attacker, defender, player)) {
            source.sendSuccess(() -> Component.literal((String)("War declared on " + defender.getName() + "!")).withStyle(ChatFormatting.GOLD), false);
            return 1;
        }
        source.sendFailure((Component)Component.literal((String)"War could not start (target is you, or someone is already at war)."));
        return 0;
    }

    private static int warAccept(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        ServerPlayer player = source.getPlayerOrException();
        if (WarManager.accept(player.serverLevel(), player)) {
            return 1;
        }
        source.sendFailure((Component)Component.literal((String)"No pending war for your faction to join."));
        return 0;
    }

    private static int warDefend(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        LivingVillagesSavedData data = LivingVillagesSavedData.get(level);
        int code = WarManager.requestDefend(level, player);
        if (code == 0) {
            source.sendFailure((Component)Component.literal((String)"Your faction isn't defending against any war right now."));
            return 0;
        }
        if (code == 2) {
            FactionData own = PlayerFactionService.factionOfPlayer(level, player);
            FactionData def = WarManager.defendingVillage(level, player);
            if (own != null && def != null) {
                RVNetwork.sendTo(player, OpenVillageScreenMessage.asDefendPrompt(VillageScreenData.build(level, data, own, false, player), def.getName()));
            }
        }
        return 1;
    }

    private static int warDecline(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        ServerPlayer player = source.getPlayerOrException();
        if (WarManager.decline(player.serverLevel(), player)) {
            return 1;
        }
        source.sendFailure((Component)Component.literal((String)"No pending war for your faction to decline."));
        return 0;
    }

    private static int teleportHome(CommandContext<CommandSourceStack> ctx, boolean yes) throws CommandSyntaxException {
        ServerPlayer player = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
        if (!WarManager.teleportHome(player.serverLevel(), player, yes)) {
            ((CommandSourceStack)ctx.getSource()).sendFailure((Component)Component.literal((String)"Nothing to teleport home from right now."));
            return 0;
        }
        return 1;
    }

    private static int garrison(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        ServerPlayer player = source.getPlayerOrException();
        int moved = WarManager.acceptGarrison(player.serverLevel(), player);
        if (moved > 0) {
            source.sendSuccess(() -> Component.literal((String)("Left " + moved + " troop(s) to hold the village.")), false);
            return moved;
        }
        if (moved == -1) {
            source.sendFailure((Component)Component.literal((String)"No village to garrison right now."));
        } else if (moved == -2) {
            source.sendFailure((Component)Component.literal((String)"That offer has expired \u2014 declare a new war to conquer again."));
        } else {
            source.sendFailure((Component)Component.literal((String)"No eligible troops of yours nearby to leave behind."));
        }
        return 0;
    }

    private static int village(CommandContext<CommandSourceStack> ctx, @Nullable String name) throws CommandSyntaxException {
        FactionData faction;
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        LivingVillagesSavedData data = LivingVillagesSavedData.get(level);
        if (name == null) {
            faction = PlayerFactionService.factionOfPlayer(level, player);
            if (faction == null) {
                faction = PlayerFactionService.nearestVillage(level, player);
            }
            if (faction == null) {
                source.sendFailure((Component)Component.literal((String)"No village here. Stand in one, or join a faction."));
                return 0;
            }
        } else {
            if (!player.isCreative()) {
                source.sendFailure((Component)Component.literal((String)"Only in creative mode can you view other villages' screens."));
                return 0;
            }
            faction = RecruitsVillagesCommands.findByName(data, name);
            if (faction == null) {
                source.sendFailure((Component)Component.literal((String)("No faction named '" + name + "'.")));
                return 0;
            }
        }
        RVNetwork.sendTo(player, VillageScreenData.build(level, data, faction, false, player));
        return 1;
    }

    private static int join(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        FactionData faction = PlayerFactionService.nearestVillage(level, player);
        if (faction == null) {
            source.sendFailure((Component)Component.literal((String)"No village center within range. Stand in a town hall."));
            return 0;
        }
        if (PlayerFactionService.join(player, level, faction)) {
            source.sendSuccess(() -> Component.literal((String)("Joined " + faction.getName() + ".")).withStyle(ChatFormatting.GREEN), false);
            return 1;
        }
        source.sendFailure((Component)Component.literal((String)(faction.getName() + " cannot accept you right now.")));
        return 0;
    }

    private static int hire(CommandContext<CommandSourceStack> ctx, String typeArg, int count, String group) throws CommandSyntaxException {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        FactionData faction = PlayerFactionService.factionOfPlayer(level, player);
        if (faction == null) {
            source.sendFailure((Component)Component.literal((String)"Join a village first (say the join phrase in its town hall)."));
            return 0;
        }
        String requested = typeArg == null || typeArg.isEmpty() ? Economy.recruitTypes().stream().findFirst().orElse("") : typeArg;
        String resolvedType = Economy.resolveRecruit(requested);
        if (resolvedType == null) {
            source.sendFailure((Component)Component.literal((String)("'" + requested + "' isn't for hire. Available: " + String.join((CharSequence)", ", PlayerFactionService.hireableTypes()))));
            return 0;
        }
        String groupName = group == null || group.isBlank() ? "Infantry" : group.trim();
        int capped = Math.min(count, (Integer)RecruitsVillagesConfig.HIRE_MAX_PER_COMMAND.get());
        int hired = PlayerFactionService.hire(player, level, faction, resolvedType, capped, groupName);
        if (hired == 0) {
            source.sendFailure((Component)Component.literal((String)"Could not hire any troops (not enough emeralds?)."));
            return 0;
        }
        int h = hired;
        source.sendSuccess(() -> Component.literal((String)("Hired " + h + " " + resolvedType + " into " + groupName + " for " + faction.getName() + ".")).withStyle(ChatFormatting.AQUA), false);
        return hired;
    }

    private static int materialize(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        LivingVillagesSavedData data = LivingVillagesSavedData.get(source.getServer());
        FactionData f = RecruitsVillagesCommands.findByName(data, StringArgumentType.getStringOr(ctx, (String, "")"name"));
        if (f == null) {
            source.sendFailure((Component)Component.literal((String)("No faction named '" + StringArgumentType.getStringOr(ctx, (String, "")"name") + "'.")));
            return 0;
        }
        if (MaterializationManager.isManaged(f.getId())) {
            source.sendFailure((Component)Component.literal((String)("'" + f.getName() + "' is already materialized.")));
            return 0;
        }
        MaterializationManager.materialize(source.getServer().overworld(), f);
        source.sendSuccess(() -> Component.literal((String)("Materialized '" + f.getName() + "' at " + f.getCenterPos().toShortString())).withStyle(ChatFormatting.GREEN), true);
        return 1;
    }

    private static int relations(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure((Component)Component.literal((String)"Only a player can open the relations atlas."));
            return 0;
        }
        if (!player.isCreative()) {
            source.sendFailure((Component)Component.literal((String)"The relations atlas is a creative-mode tool."));
            return 0;
        }
        RVNetwork.sendTo(player, OpenRelationsMessage.build(source.getServer().overworld(), null, false));
        return 1;
    }

    private static int cleanup(CommandContext<CommandSourceStack> ctx, @Nullable String name) {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        LivingVillagesSavedData data = LivingVillagesSavedData.get(source.getServer());
        ServerLevel level = source.getServer().overworld();
        ArrayList<FactionData> targets = new ArrayList<FactionData>();
        if (name == null) {
            for (FactionData f : data.getFactions()) {
                if (f.isPlayerFaction()) continue;
                targets.add(f);
            }
        } else {
            FactionData f = RecruitsVillagesCommands.findByName(data, name);
            if (f == null) {
                source.sendFailure((Component)Component.literal((String)("No village named '" + name + "'.")));
                return 0;
            }
            targets.add(f);
        }
        if (targets.isEmpty()) {
            source.sendFailure((Component)Component.literal((String)"There are no villages to clean up."));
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
            source.sendSuccess(() -> Component.literal((String)("Nothing to clean up across " + n + " village(s) \u2014 everyone standing there is accounted for.")).withStyle(ChatFormatting.GREEN), true);
        } else {
            source.sendSuccess(() -> Component.literal((String)("Cleaned " + n + " village(s): removed " + v + " villager(s), " + s + " soldier(s), " + a + " animal(s)." + (String)(p > 0 ? " " + p + " could only be read in part \u2014 run it again from closer to finish them." : ""))).withStyle(ChatFormatting.GREEN), true);
        }
        return 1;
    }

    private static int dematerialize(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        LivingVillagesSavedData data = LivingVillagesSavedData.get(source.getServer());
        FactionData f = RecruitsVillagesCommands.findByName(data, StringArgumentType.getStringOr(ctx, (String, "")"name"));
        if (f == null) {
            source.sendFailure((Component)Component.literal((String)("No faction named '" + StringArgumentType.getStringOr(ctx, (String, "")"name") + "'.")));
            return 0;
        }
        if (!MaterializationManager.isManaged(f.getId())) {
            source.sendFailure((Component)Component.literal((String)("'" + f.getName() + "' is not materialized.")));
            return 0;
        }
        MaterializationManager.dematerialize(f);
        source.sendSuccess(() -> Component.literal((String)("Dematerialized '" + f.getName() + "' (recruits " + f.getRecruitCount() + " captured).")).withStyle(ChatFormatting.YELLOW), true);
        return 1;
    }

    private static int find(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        ServerPlayer player = source.getPlayerOrException();
        LivingVillagesSavedData data = LivingVillagesSavedData.get(source.getServer());
        if (data.size() == 0) {
            source.sendFailure((Component)Component.literal((String)"No villages exist yet. Explore to generate some, or /rvfaction found <name>."));
            return 0;
        }
        BlockPos from = player.blockPosition();
        FactionData nearest = null;
        double bestSqr = Double.MAX_VALUE;
        for (FactionData f : data.getFactions()) {
            double d = f.getCenterPos().distSqr((Vec3i)from);
            if (!(d < bestSqr)) continue;
            bestSqr = d;
            nearest = f;
        }
        FactionData n = nearest;
        BlockPos c = n.getCenterPos();
        int dist = (int)Math.round(Math.sqrt(bestSqr));
        boolean live = MaterializationManager.isMaterialized(n.getId());
        source.sendSuccess(() -> Component.literal((String)("Nearest village '" + n.getName() + "' ")).withStyle(ChatFormatting.GREEN).append((Component)Component.literal((String)("at [" + c.getX() + ", " + c.getY() + ", " + c.getZ() + "] \u2014 " + dist + " blocks away")).withStyle(ChatFormatting.WHITE)).append((Component)Component.literal((String)(" (materialized: " + (live ? "yes" : "no") + ", " + data.size() + " total)")).withStyle(ChatFormatting.GRAY)), false);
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
        source.sendSuccess(() -> Component.literal((String)("  " + key + ": ")).withStyle(ChatFormatting.GRAY).append((Component)Component.literal((String)value).withStyle(ChatFormatting.WHITE)), false);
    }

    private RecruitsVillagesCommands() {
    }
}

