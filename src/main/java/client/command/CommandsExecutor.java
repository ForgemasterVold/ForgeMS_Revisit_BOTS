/*
    This file is part of the HeavenMS MapleStory Server, commands OdinMS-based
    Copyleft (L) 2016 - 2019 RonanLana

    This program is free software: you can redistribute it and/or modify
    it under the terms of the GNU Affero General Public License as
    published by the Free Software Foundation version 3 as published by
    the Free Software Foundation. You may not use, modify or distribute
    this program under any other version of the GNU Affero General Public
    License.

    This program is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
    GNU Affero General Public License for more details.

    You should have received a copy of the GNU Affero General Public License
    along with this program.  If not, see <http://www.gnu.org/licenses/>.
*/

/*
   @Author: Arthur L - Refactored command content into modules
*/
package client.command;

import client.Client;
import client.command.commands.gm0.*;
import client.command.commands.gm1.*;
import client.command.commands.gm2.*;
import client.command.commands.gm3.*;
import client.command.commands.gm4.*;
import client.command.commands.gm5.*;
import client.command.commands.gm6.*;
import constants.id.MapId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.Pair;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

public class CommandsExecutor {
    private static final Logger log = LoggerFactory.getLogger(CommandsExecutor.class);
    private static final CommandsExecutor instance = new CommandsExecutor();
    private static final char USER_HEADING = '@';
    private static final char GM_HEADING = '!';

    private final HashMap<String, Command> registeredCommands = new HashMap<>();
    private final HashMap<String, Command> playerPrefixCommands = new HashMap<>();
    private final List<Pair<List<String>, List<String>>> commandsNameDesc = new ArrayList<>();
    private Pair<List<String>, List<String>> levelCommandsCursor;

    public static CommandsExecutor getInstance() {
        return instance;
    }

    public static boolean isCommand(Client client, String content) {
        char heading = content.charAt(0);
        if (client.getPlayer().gmLevel() >= 2) {
            return heading == USER_HEADING || heading == GM_HEADING;
        }
        return heading == USER_HEADING;
    }

    static boolean acceptsHeadingForRank(char heading, int rank) {
        return rank >= 2 ? heading == GM_HEADING : heading == USER_HEADING;
    }

    private CommandsExecutor() {
        registerLv0Commands();
        registerLv1Commands();
        registerLv2Commands();
        registerLv3Commands();
        registerLv4Commands();
        registerLv5Commands();
        registerLv6Commands();
    }

    public List<Pair<List<String>, List<String>>> getGmCommands() {
        return commandsNameDesc;
    }

    public void handle(Client client, String message) {
        // A stuck command semaphore must not prevent a self-disconnect request.
        if ("@unstuck".equalsIgnoreCase(message.strip())) {
            playerPrefixCommands.get("unstuck").execute(client,new String[0]); return;
        }
        if (client.tryacquireClient()) {
            try {
                handleInternal(client, message);
            } finally {
                client.releaseClient();
            }
        } else {
            client.getPlayer().dropMessage(5, "Try again in a while... Latest commands are currently being processed.");
        }
    }

    private void handleInternal(Client client, String message) {
        if (client.getPlayer().getMapId() == MapId.JAIL) {
            client.getPlayer().yellowMessage("You do not have permission to use commands while in jail.");
            return;
        }
        final String splitRegex = "[ ]";
        String[] splitedMessage = message.substring(1).split(splitRegex, 2);
        if (splitedMessage.length < 2) {
            splitedMessage = new String[]{splitedMessage[0], ""};
        }

        client.getPlayer().setLastCommandMessage(splitedMessage[1]);    // thanks Tochi & Nulliphite for noticing string messages being marshalled lowercase
        final String commandName = splitedMessage[0].toLowerCase();
        final String[] lowercaseParams = splitedMessage[1].toLowerCase().split(splitRegex);

        final Command command = message.charAt(0) == USER_HEADING && playerPrefixCommands.containsKey(commandName)
                ? playerPrefixCommands.get(commandName) : registeredCommands.get(commandName);
        if (command == null) {
            client.getPlayer().yellowMessage("Command '" + commandName + "' is not available. See @commands for a list of available commands.");
            return;
        }
        char heading = message.charAt(0);
        boolean eventAtAlias = commandName.equals("startevent") && heading == USER_HEADING;
        if (command.getRank() >= 2 && !acceptsHeadingForRank(heading, command.getRank()) && !eventAtAlias) {
            client.getPlayer().yellowMessage("Staff commands must use the ! prefix.");
            return;
        }
        if (command.getRank() < 2 && !acceptsHeadingForRank(heading, command.getRank())) {
            client.getPlayer().yellowMessage("Player and Honored commands must use the @ prefix.");
            return;
        }
        if (client.getPlayer().gmLevel() < command.getRank()) {
            client.getPlayer().yellowMessage("You do not have permission to use this command.");
            return;
        }
        String[] params;
        if (lowercaseParams.length > 0 && !lowercaseParams[0].isEmpty()) {
            params = Arrays.copyOfRange(lowercaseParams, 0, lowercaseParams.length);
        } else {
            params = new String[]{};
        }

        String actorName = client.getPlayer().getName();
        command.execute(client, params);
        log.info("Chr {} used command {}", actorName, command.getClass().getSimpleName());
    }

    private void addCommandInfo(String name, Class<? extends Command> commandClass) {
        try {
            levelCommandsCursor.getRight().add(commandClass.getDeclaredConstructor().newInstance().getDescription());
            levelCommandsCursor.getLeft().add(name);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void addCommand(String[] syntaxs, Class<? extends Command> commandClass) {
        for (String syntax : syntaxs) {
            addCommand(syntax, 0, commandClass);
        }
    }

    private void addCommand(String syntax, Class<? extends Command> commandClass) {
        //for (String syntax : syntaxs){
        addCommand(syntax, 0, commandClass);
        //}
    }

    private void addCommand(String[] surtaxes, int rank, Class<? extends Command> commandClass) {
        for (String syntax : surtaxes) {
            addCommand(syntax, rank, commandClass);
        }
    }

    private void addCommand(String syntax, int rank, Class<? extends Command> commandClass) {
        if (registeredCommands.containsKey(syntax.toLowerCase())) {
            log.warn("Error on register command with name: {}. Already exists.", syntax);
            return;
        }

        String commandName = syntax.toLowerCase();
        addCommandInfo(commandName, commandClass);

        try {
            Command commandInstance = commandClass.getDeclaredConstructor().newInstance();     // thanks Halcyon for noticing commands getting reinstanced every call
            commandInstance.setRank(rank);

            registeredCommands.put(commandName, commandInstance);
        } catch (Exception e) {
            log.warn("Failed to create command instance", e);
        }
    }

    private void registerLv0Commands() {
        levelCommandsCursor = new Pair<>(new ArrayList<String>(), new ArrayList<String>());

        addCommand(new String[]{"help", "commands", "command"}, HelpCommand.class);
        addCommand(new String[]{"daily", "checkin"}, client.command.commands.gm0.CheckinCommand.class);
        addCommand("time", TimeCommand.class);
        addCommand("uptime", UptimeCommand.class);
        addCommand("dispose", DisposeCommand.class);
        Command selfUnstuck = new PlayerUnstuckCommand(); selfUnstuck.setRank(0);
        playerPrefixCommands.put("unstuck", selfUnstuck);
        addCommandInfo("unstuck", PlayerUnstuckCommand.class);
        addCommand("changel", ChangeLanguageCommand.class);
        addCommand("showrates", ShowRatesCommand.class);
        addCommand("online", OnlineCommand.class);
        addCommand("gm", GmCommand.class);
        addCommand("reportbug", ReportBugCommand.class);
        addCommand("points", ReadPointsCommand.class);
        addCommand("joinevent", JoinEventCommand.class);
        addCommand(new String[]{"leaveevent", "leave"}, LeaveEventCommand.class);
        addCommand("ranks", RanksCommand.class);
        addCommand("str", StatStrCommand.class);
        addCommand("dex", StatDexCommand.class);
        addCommand("int", StatIntCommand.class);
        addCommand("luk", StatLukCommand.class);
        addCommand("enableauth", EnableAuthCommand.class);
        addCommand("toggleexp", ToggleExpCommand.class);
        addCommand("bosshp", BossHpCommand.class);
        addCommand("mobhp", MobHpCommand.class);
        //ForgeMS Commands
        addCommand(new String[]{"go", "goto"}, GoCommand.class);
        addCommand("taxi", TaxiCommand.class);
        addCommand("job", JobCommand.class);
        addCommand("jobadv", JobCommand.class);
        addCommand("whodrops", WhoDropsCommand.class);
        addCommand("drops", WhoDropsCommand.class);
        addCommand("whatdropsfrom", WhatDropsFromCommand.class);
        addCommand("buff", BuffPlayerCommand.class);
        addCommand("buffp", BuffPartyCommand.class);
        addCommand("gl", GlCommand.class);
        addCommand("leaf", GlCommand.class);
        addCommand(new String[]{"nx", "claimnx", "nxclaim", "freenx", "cash"}, NxCommand.class);
        addCommand("autogl", AutoGlCommand.class);
        addCommand("agl", AutoGlCommand.class);
        addCommand("autoleaf", AutoGlCommand.class);
        addCommand("autogoldleaf", AutoGlCommand.class);
        addCommand("autogoldenleaf", AutoGlCommand.class);
        addCommand("storage", StorageCommand.class);
        addCommand("style", StyleCommand.class);
        addCommand("hair", StyleCommand.class);
        addCommand("face", StyleCommand.class);
        addCommand("eye", StyleCommand.class);
        addCommand("skin", StyleCommand.class);
        addCommand("belt", BeltCommand.class);
        addCommand("msi", MsiCommand.class);
        addCommand("chalk", ChalkCommand.class);
        addCommand("chalktalk", ChalkCommand.class);
        addCommand("afk", ChalkCommand.class);
        addCommand("rb", RebirthCommand.class);
        addCommand("rebirth", RebirthCommand.class);
        addCommand("reborn", RebirthCommand.class);
        addCommand("rebirtha", RebirthAranCommand.class);
        addCommand("rba", RebirthAranCommand.class);
        addCommand("rebirthk", RebirthCygnusCommand.class);
        addCommand("rbk", RebirthCygnusCommand.class);
        addCommand("flashjump", FlashJumpCommand.class);
        addCommand("autorb", AutoRbCommand.class);
        addCommand("autorebirth", AutoRbCommand.class);
        addCommand("autoreborn", AutoRbCommand.class);
        addCommand("getrb", GetRbCommand.class);
        addCommand("checkrb", GetRbCommand.class);
        addCommand("rebirths", GetRbCommand.class);
        addCommand("qshop", QShopCommand.class);
        addCommand("quickshop", QShopCommand.class);
        addCommand("common", CommonShopCommand.class);
        addCommand("commonequips", CommonShopCommand.class);
        addCommand("scrolls", ScrollShopCommand.class);
        addCommand("scroll", ScrollShopCommand.class);
        addCommand("scrollshop", ScrollShopCommand.class);
        addCommand(new String[]{"zak", "zakum"}, BossWarpCommands.Zakum.class);
        addCommand(new String[]{"ht", "horntail"}, BossWarpCommands.Horntail.class);
        addCommand(new String[]{"pap", "papulatus"}, BossWarpCommands.Papulatus.class);
        addCommand("pianus", BossWarpCommands.Pianus.class);
        addCommand("balrog", BossWarpCommands.Balrog.class);
        addCommand(new String[]{"crimsonbalrog", "crimson"}, BossWarpCommands.CrimsonBalrog.class);
        addCommand("wshop", WarriorShopCommand.class);
        addCommand("warrior", WarriorShopCommand.class);
        addCommand("tshop", ThiefShopCommand.class);
        addCommand("thief", ThiefShopCommand.class);
        addCommand("mshop", MageShopCommand.class);
        addCommand("mage", MageShopCommand.class);
        addCommand("bshop", BowmanShopCommand.class);
        addCommand("bow", BowmanShopCommand.class);
        addCommand("pshop", PirateShopCommand.class);
        addCommand("pirate", PirateShopCommand.class);
        addCommand("arshop", AranShopCommand.class);
        addCommand("aran", AranShopCommand.class);
        addCommand("ashop", AccessoryShopCommand.class);
        addCommand("accessory", AccessoryShopCommand.class);
        addCommand("weaponshop", WeaponShopCommand.class);
        addCommand("weapons", WeaponShopCommand.class);
        addCommand("aio", AioShopCommand.class);
        addCommand("aioshop", AioShopCommand.class);
        addCommand("shop", QShopCommand.class);
        addCommand("chair", ChairShopCommand.class);


        commandsNameDesc.add(levelCommandsCursor);
    }


    private void registerLv1Commands() {
        levelCommandsCursor = new Pair<>(new ArrayList<String>(), new ArrayList<String>());
        addCommand(new String[]{"changetext", "textcolor", "text"}, 1, ChatTextCommand.class);

        addCommand("honored", 1, HonoredCommand.class);
        addCommand("rename", 1, RenameCommand.class);

        commandsNameDesc.add(levelCommandsCursor);
    }


    private void registerLv2Commands() {
        levelCommandsCursor = new Pair<>(new ArrayList<String>(), new ArrayList<String>());

        addCommand("check", 2, CheckCommand.class);
        addCommand("cleardrops", 2, ClearDropsCommand.class);
        addCommand("follow", 2, FollowCommand.class);
        addCommand("forgecheck", 2, ForgeCheckCommand.class);
        addCommand("hide", 2, HideCommand.class);
        addCommand("id", 2, IdCommand.class);
        addCommand("startevent", 2, InternStartEventCommand.class);
        addCommand("iocshop",2,client.command.commands.gm2.IocShopCommand.class);
        addCommand("damageskin", 2, client.command.commands.gm2.DamageSkinGmCommand.class);
        Command skinSelection=new client.command.commands.gm0.DamageSkinCommand(); skinSelection.setRank(0);
        playerPrefixCommands.put("damageskin",skinSelection);
        addCommand(new String[]{"resetfm","fmreset","resettraining"}, 2, ResetFmCommand.class);
        for(var entry : service.ForgeEventRulesService.commands().entrySet()) {
            for(String name : entry.getValue()) {
                Command rule = new service.ForgeEventRulesService.RulesCommand(entry.getKey());
                if(registeredCommands.putIfAbsent(name,rule)!=null)throw new IllegalStateException("Event command collision: "+name);
                levelCommandsCursor.getLeft().add(name);levelCommandsCursor.getRight().add(rule.getDescription());
            }
        }
        addCommand(new String[]{"stopevent", "endevent"}, 2, InternStopEventCommand.class);
        addCommand(new String[]{"warpto", "reach"}, 2, ReachCommand.class);
        addCommand("reports", 2, ReportsCommand.class);
        addCommand("search", 2, SearchCommand.class);
        addCommand("unbug", 2, UnBugCommand.class);
        addCommand("unhide", 2, UnHideCommand.class);
        addCommand("warp", 2, WarpCommand.class);
        addCommand("where", 2, WhereCommand.class);
        addCommand("whereami", 2, WhereaMiCommand.class);
        addCommand("dq", 2, DqCommand.class);
        addCommand("history", 2, HistoryCommand.class);
        addCommand("whois", 2, WhoIsCommand.class);
        addCommand("watch", 2, WatchCommand.class);
        addCommand("note", 2, NoteCommand.class);
        addCommand("notes", 2, NotesCommand.class);
        addCommand("reportinfo", 2, ReportInfoCommand.class);
        addCommand("eventwarp", 2, EventWarpCommand.class);
        addCommand("staffhelp", 2, StaffHelpCommand.class);
        addCommand("unstuck", 2, UnstuckCommand.class);

        commandsNameDesc.add(levelCommandsCursor);
    }

    private void registerLv3Commands() {
        levelCommandsCursor = new Pair<>(new ArrayList<String>(), new ArrayList<String>());
        addCommand("scrollforge", 3, client.command.commands.gm3.ScrollForgeCommand.class);
        addCommand("gmforge", 3, client.command.commands.gm3.ScrollForgeCommand.class);

        addCommand("ap", 3, ApCommand.class);
        addCommand("sp", 3, SpCommand.class);
        addCommand("bomb", 3, BombCommand.class);
        addCommand("gmbuff", 3, BuffCommand.class);
        addCommand("buffmap", 3, BuffMapCommand.class);
        addCommand("clearslot", 3, ClearSlotCommand.class);
        addCommand("clearsavelocs", 3, ClearSavedLocationsCommand.class);
        addCommand("dc", 3, DcCommand.class);
        addCommand("empowerme", 3, EmpowerMeCommand.class);
        addCommand("givejob", 3, GiveJobCommand.class);
        addCommand("gmshop", 3, GmShopCommand.class);
        addCommand("heal", 3, HealCommand.class);
        addCommand("item", 3, ItemCommand.class);
        addCommand("drop", 3, ItemDropCommand.class);
        addCommand("jail", 3, JailCommand.class);
        addCommand("unjail", 3, UnJailCommand.class);
        addCommand("level", 3, LevelCommand.class);
        addCommand("levelpro", 3, LevelProCommand.class);
        addCommand("maxskill", 3, MaxSkillCommand.class);
        addCommand("maxstat", 3, MaxStatCommand.class);
        addCommand("mobskill", 3, MobSkillCommand.class);
        addCommand("resetskill", 3, ResetSkillCommand.class);
        addCommand("setslot", 3, SetSlotCommand.class);
        addCommand("setstat", 3, SetStatCommand.class);
        addCommand(new String[]{"warphere", "summon"}, 3, SummonCommand.class);
        addCommand("warn", 3, WarnCommand.class);
        addCommand("debuff", 3, DebuffCommand.class);
        addCommand("fly", 3, FlyCommand.class);
        addCommand("spawn", 3, SpawnCommand.class);
        addCommand("mutemap", 3, MuteMapCommand.class);
        addCommand("inmap", 3, InMapCommand.class);
        addCommand("hpmp", 3, HpMpCommand.class);
        addCommand("maxhpmp", 3, MaxHpMpCommand.class);
        addCommand("music", 3, MusicCommand.class);
        addCommand("monitor", 3, MonitorCommand.class);
        addCommand("monitors", 3, MonitorsCommand.class);
        addCommand("ignore", 3, IgnoreCommand.class);
        addCommand("ignored", 3, IgnoredCommand.class);
        addCommand("pos", 3, PosCommand.class);
        addCommand("togglewhitechat", 3, ChatCommand.class);
        addCommand("fame", 3, FameCommand.class);
        addCommand("givenx", 3, GiveNxCommand.class);
        addCommand("givevp", 3, GiveVpCommand.class);
        addCommand("givems", 3, GiveMesosCommand.class);
        addCommand("giverp", 3, GiveRpCommand.class);
        addCommand("expeds", 3, ExpedsCommand.class);
        addCommand("kill", 3, KillCommand.class);
        addCommand("seed", 3, SeedCommand.class);
        addCommand("maxenergy", 3, MaxEnergyCommand.class);
        addCommand("killall", 3, KillAllCommand.class);
        addCommand("notice", 3, NoticeCommand.class);
        addCommand("rip", 3, RipCommand.class);
        addCommand("openportal", 3, OpenPortalCommand.class);
        addCommand("closeportal", 3, ClosePortalCommand.class);
        addCommand("startmapevent", 3, StartMapEventCommand.class);
        addCommand("stopmapevent", 3, StopMapEventCommand.class);
        addCommand("online2", 3, OnlineTwoCommand.class);
        addCommand("ban", 3, BanCommand.class);
        addCommand("unban", 3, UnBanCommand.class);
        addCommand("healmap", 3, HealMapCommand.class);
        addCommand("healperson", 3, HealPersonCommand.class);
        addCommand("hurt", 3, HurtCommand.class);
        addCommand("killmap", 3, KillMapCommand.class);
        addCommand("night", 3, NightCommand.class);
        addCommand("setface", 3, FaceCommand.class);
        addCommand("sethair", 3, HairCommand.class);
        addCommand("startquest", 3, QuestStartCommand.class);
        addCommand("completequest", 3, QuestCompleteCommand.class);
        addCommand("resetquest", 3, QuestResetCommand.class);
        addCommand("timer", 3, TimerCommand.class);
        addCommand("timermap", 3, TimerMapCommand.class);
        addCommand("timerall", 3, TimerAllCommand.class);
        addCommand("warpmap", 3, WarpMapCommand.class);
        addCommand("warparea", 3, WarpAreaCommand.class);

        commandsNameDesc.add(levelCommandsCursor);
    }

    private void registerLv4Commands() {
        levelCommandsCursor = new Pair<>(new ArrayList<String>(), new ArrayList<String>());

        addCommand("servermessage", 4, ServerMessageCommand.class);
        addCommand("checkdmg", 4, CheckDmgCommand.class);
        addCommand("npc", 4, NpcCommand.class);
        addCommand("reloadevents", 4, ReloadEventsCommand.class);
        addCommand("reloaddrops", 4, ReloadDropsCommand.class);
        addCommand("reloadportals", 4, ReloadPortalsCommand.class);
        addCommand("reloadmap", 4, ReloadMapCommand.class);
        addCommand("reloadshops", 4, ReloadShopsCommand.class);
        addCommand("togglecoupon", 4, ToggleCouponCommand.class);
        addCommand("proitem", 4, ProItemCommand.class);
        addCommand("seteqstat", 4, SetEqStatCommand.class);
        addCommand("exprate", 4, ExpRateCommand.class);
        addCommand("mesorate", 4, MesoRateCommand.class);
        addCommand("droprate", 4, DropRateCommand.class);
        addCommand("bossdroprate", 4, BossDropRateCommand.class);
        addCommand("questrate", 4, QuestRateCommand.class);
        addCommand("travelrate", 4, TravelRateCommand.class);
        addCommand("fishrate", 4, FishingRateCommand.class);
        addCommand("itemvac", 4, ItemVacCommand.class);
        addCommand("forcevac", 4, ForceVacCommand.class);
        addCommand("playernpc", 4, PlayerNpcCommand.class);
        addCommand("playernpcremove", 4, PlayerNpcRemoveCommand.class);
        addCommand("pnpc", 4, PnpcCommand.class);
        addCommand("pnpcremove", 4, PnpcRemoveCommand.class);
        addCommand("pmob", 4, PmobCommand.class);
        addCommand("pmobremove", 4, PmobRemoveCommand.class);
        addCommand("bot", 4, ArtificialPlayerCommand.class);
        addCommand("move", 4, BotMoveCommand.class);
        addCommand("gcmove", 4, GCMoveCommand.class);

        addCommand("betafmshop", 4, ArtificialFreeMarketCommand.class);
        addCommand("fmbot", 4, FMBotCommand.class);
        addCommand("env", 4, EnvironmentCommand.class);

        commandsNameDesc.add(levelCommandsCursor);
    }

    private void registerLv5Commands() {
        levelCommandsCursor = new Pair<>(new ArrayList<String>(), new ArrayList<String>());

        addCommand("debug", 5, DebugCommand.class);
        addCommand("set", 5, SetCommand.class);
        addCommand("showpackets", 5, ShowPacketsCommand.class);
        addCommand("showmovelife", 5, ShowMoveLifeCommand.class);
        addCommand("showsessions", 5, ShowSessionsCommand.class);
        addCommand("iplist", 5, IpListCommand.class);
        addCommand("pe", 5, PeCommand.class);
        addCommand("warpworld", 5, WarpWorldCommand.class);
        addCommand("saveall", 5, SaveAllCommand.class);
        addCommand("dcall", 5, DCAllCommand.class);
        addCommand("mapplayers", 5, MapPlayersCommand.class);
        addCommand("shutdown", 5, ShutdownCommand.class);
        addCommand("clearquestcache", 5, ClearQuestCacheCommand.class);
        addCommand("clearquest", 5, ClearQuestCommand.class);
        addCommand("supplyratecoupon", 5, SupplyRateCouponCommand.class);
        addCommand("spawnallpnpcs", 5, SpawnAllPNpcsCommand.class);
        addCommand("eraseallpnpcs", 5, EraseAllPNpcsCommand.class);
        addCommand("addchannel", 5, ServerAddChannelCommand.class);
        addCommand("removechannel", 5, ServerRemoveChannelCommand.class);

        commandsNameDesc.add(levelCommandsCursor);
    }

    private void registerLv6Commands() {
        levelCommandsCursor = new Pair<>(new ArrayList<String>(), new ArrayList<String>());

        addCommand("setgmlevel", 6, SetGmLevelCommand.class);
        addCommand("getacc", 6, GetAccCommand.class);
        addCommand("addworld", 6, ServerAddWorldCommand.class);
        addCommand("removeworld", 6, ServerRemoveWorldCommand.class);
        addCommand("devtest", 6, DevtestCommand.class);

        commandsNameDesc.add(levelCommandsCursor);
    }

}
