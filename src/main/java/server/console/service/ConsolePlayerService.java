package server.console.service;

import client.Character;
import client.command.commands.ForgeEconomyConstants;
import client.inventory.Equip;
import client.inventory.InventoryType;
import client.inventory.Item;
import constants.game.GameConstants;
import model.RankingEntry;
import model.RankingType;
import net.server.Server;
import net.server.channel.Channel;
import net.server.world.World;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import server.ItemInformationProvider;
import server.console.ConsoleActivityService;
import server.console.ConsoleAuditService;
import server.console.ConsolePermissions;
import server.console.model.ConsoleActionResult;
import server.console.model.ConsoleActor;
import server.console.model.ConsoleInventoryItem;
import server.console.model.ConsoleInventorySnapshot;
import server.console.model.ConsolePlayerDetails;
import server.console.model.ConsolePlayerSummary;
import server.maps.MapleMap;
import server.maps.FieldLimit;
import server.maps.MiniDungeonInfo;
import server.maps.Portal;
import service.RankingService;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Adapts current live ForgeMS player APIs for the Swing console. */
public final class ConsolePlayerService {
    private static final int MSI_STAT_VALUE = 32_767;
    private static final int[] BELT_IDS = {
            1132000, 1132001, 1132002, 1132003, 1132004,
            1132005, 1132006, 1132007, 1132008, 1132009
    };
    private static final String[] BELT_NAMES = {
            "Novice Belt", "Apprentice Belt", "Journeyman Belt", "Master Belt", "Smith's Belt",
            "Forge Belt", "Prestige Belt I", "Prestige Belt II", "Prestige Belt III", "Prestige Belt IV"
    };
    private static final Logger log = LoggerFactory.getLogger(ConsolePlayerService.class);
    private static final ConsoleAuditService auditService = ConsoleAuditService.getInstance();
    private static final ConsoleActivityService activityService = ConsoleActivityService.getInstance();

    public List<ConsolePlayerSummary> listOnlinePlayers() {
        List<ConsolePlayerSummary> players = new ArrayList<>();
        for (World world : Server.getInstance().getWorlds()) {
            for (Character character : world.getPlayerStorage().getAllCharacters()) {
                if (character.isLoggedinWorld()) {
                    players.add(summary(character));
                }
            }
        }
        players.sort(Comparator.comparing(ConsolePlayerSummary::name, String.CASE_INSENSITIVE_ORDER));
        return List.copyOf(players);
    }

    public Optional<ConsoleActor> resolveOnlineActor(int characterId) {
        Character actor = findOnline(characterId);
        if (actor == null || !ConsolePermissions.canViewConsole(actor)) {
            return Optional.empty();
        }
        return Optional.of(ConsoleActor.fromOnlineCharacter(actor));
    }

    public Optional<ConsolePlayerDetails> loadDetails(int actorId, int targetId) {
        Character actor = findOnline(actorId);
        if (actor == null) {
            return Optional.empty();
        }
        return loadDetails(ConsoleActor.fromOnlineCharacter(actor), targetId);
    }

    public Optional<ConsolePlayerDetails> loadDetails(ConsoleActor actor, int targetId) {
        Character target = findOnline(targetId);
        if (!ConsolePermissions.canViewPlayerInfo(actor) || target == null) {
            return Optional.empty();
        }

        return Optional.of(new ConsolePlayerDetails(
                target.getId(),
                target.getName(),
                target.getLevel(),
                target.getJob().getId(),
                GameConstants.getJobName(target.getJob().getId()),
                target.getClient().getChannel(),
                target.getMapId(),
                mapName(target),
                target.getMeso(),
                target.getReborns(),
                rank(target, RankingType.REBIRTHS),
                target.getItemQuantity(ForgeEconomyConstants.GOLDEN_MAPLE_LEAF_ID, false),
                target.getLifetimeGoldLeavesEarned(),
                rank(target, RankingType.LIFETIME_GOLD_LEAVES_EARNED),
                countMsiItems(target),
                beltProgressionStage(target),
                target.isAutoRebirth(),
                target.isAutoGoldLeaf()));
    }

    private static int countMsiItems(Character character) {
        int count = 0;
        for (InventoryType type : List.of(InventoryType.EQUIPPED, InventoryType.EQUIP)) {
            for (Item item : new ArrayList<>(character.getInventory(type).list())) {
                if (item instanceof Equip equip
                        && equip.getStr() >= MSI_STAT_VALUE
                        && equip.getDex() >= MSI_STAT_VALUE
                        && equip.getInt() >= MSI_STAT_VALUE
                        && equip.getLuk() >= MSI_STAT_VALUE) {
                    count++;
                }
            }
        }
        return count;
    }

    private static String beltProgressionStage(Character character) {
        for (int index = BELT_IDS.length - 1; index >= 0; index--) {
            if (character.getItemQuantity(BELT_IDS[index], true) > 0) {
                return (index + 1) + "/" + BELT_IDS.length + " — " + BELT_NAMES[index];
            }
        }
        return "0/" + BELT_IDS.length + " — Not started";
    }

    public ConsoleInventorySnapshot loadInventory(int actorId, int targetId) {
        Character actor = findOnline(actorId);
        if (actor == null) {
            return ConsoleInventorySnapshot.unavailable(
                    "The selected acting staff member is no longer online.");
        }
        return loadInventory(ConsoleActor.fromOnlineCharacter(actor), targetId);
    }

    public ConsoleInventorySnapshot loadInventory(ConsoleActor actor, int targetId) {
        Character target = findOnline(targetId);
        if (!ConsolePermissions.canViewPlayerInfo(actor)) {
            return ConsoleInventorySnapshot.unavailable(
                    "The selected acting staff member lacks permission to view inventories.");
        }
        if (target == null) {
            return ConsoleInventorySnapshot.unavailable("The selected player is no longer online.");
        }

        ItemInformationProvider itemInformation = ItemInformationProvider.getInstance();
        List<ConsoleInventoryItem> items = new ArrayList<>();
        for (InventoryType type : List.of(
                InventoryType.EQUIPPED,
                InventoryType.EQUIP,
                InventoryType.USE,
                InventoryType.SETUP,
                InventoryType.ETC,
                InventoryType.CASH)) {
            for (Item item : new ArrayList<>(target.getInventory(type).list())) {
                String name = itemInformation.getName(item.getItemId());
                items.add(new ConsoleInventoryItem(
                        type,
                        item.getPosition(),
                        item.getItemId(),
                        name == null || name.isBlank() ? "Unknown item" : name,
                        item.getQuantity(),
                        item.getOwner() == null ? "" : item.getOwner(),
                        item.getExpiration()));
            }
        }
        items.sort(Comparator
                .comparing((ConsoleInventoryItem item) -> item.inventoryType().ordinal())
                .thenComparingInt(ConsoleInventoryItem::slot));
        audit(actor, "CONSOLE_VIEW_INVENTORY", target, "items=" + items.size());
        activityService.action(actor, "viewed " + target.getName() + "'s inventory.");
        return ConsoleInventorySnapshot.available(target.getName(), items);
    }

    public ConsoleActionResult sendMessage(int actorId, int targetId, String message) {
        Character actor = findOnline(actorId);
        if (actor == null) {
            return denied();
        }
        return sendMessage(ConsoleActor.fromOnlineCharacter(actor), targetId, message);
    }

    public ConsoleActionResult sendMessage(ConsoleActor actor, int targetId, String message) {
        Character target = findOnline(targetId);
        if (!ConsolePermissions.canViewPlayerInfo(actor)) {
            return denied();
        }
        if (target == null) {
            return offline();
        }
        String sanitized = sanitize(message);
        if (sanitized.isBlank() || sanitized.length() > 500) {
            return ConsoleActionResult.failure("Message must contain 1 to 500 characters.");
        }

        target.dropMessage(6, "[Staff " + actor.name() + "] " + sanitized);
        audit(actor, "CONSOLE_MESSAGE", target, sanitized);
        activityService.action(actor, "sent a staff message to " + target.getName() + ".");
        return ConsoleActionResult.success("Message sent to " + target.getName() + ".");
    }

    public ConsoleActionResult warpStaffToPlayer(int actorId, int targetId) {
        Character actor = findOnline(actorId);
        if (actor == null) {
            return denied();
        }
        return warpStaffToPlayer(ConsoleActor.fromOnlineCharacter(actor), targetId);
    }

    public ConsoleActionResult warpStaffToPlayer(ConsoleActor actor, int targetId) {
        Character actorCharacter = actor == null ? null : findOnline(actor.characterId());
        Character target = findOnline(targetId);
        if (!ConsolePermissions.canWarpPlayers(actor)) {
            return denied();
        }
        if (actorCharacter == null) {
            return ConsoleActionResult.failure(
                    "Your configured GM character must be online before it can be warped.");
        }
        if (target == null || target.getMap() == null) {
            return offline();
        }
        if (actorCharacter.getWorld() != target.getWorld()
                || actorCharacter.getClient().getChannel() != target.getClient().getChannel()) {
            return ConsoleActionResult.failure("The acting GM must be in the target's world and channel.");
        }

        MapleMap targetMap = target.getMap();
        Portal portal = targetMap.findClosestPortal(target.getPosition());
        if (portal == null) {
            portal = targetMap.getRandomPlayerSpawnpoint();
        }
        actorCharacter.saveLocationOnWarp();
        actorCharacter.forceChangeMap(targetMap, portal);
        audit(actor, "CONSOLE_WARP_TO_PLAYER", target, "map=" + target.getMapId());
        activityService.action(actor, "warped to " + target.getName() + ".");
        return ConsoleActionResult.success(actor.name() + " warped to " + target.getName() + ".");
    }

    public ConsoleActionResult warpPlayerToMap(int actorId, int targetId, int mapId) {
        Character actor = findOnline(actorId);
        if (actor == null) {
            return denied();
        }
        return warpPlayerToMap(ConsoleActor.fromOnlineCharacter(actor), targetId, mapId);
    }

    public ConsoleActionResult warpPlayerToMap(ConsoleActor actor, int targetId, int mapId) {
        Character target = findOnline(targetId);
        if (!ConsolePermissions.canWarpPlayers(actor)) {
            return denied();
        }
        if (target == null) {
            return offline();
        }

        MapleMap destination = target.getClient().getChannelServer().getMapFactory().getMap(mapId);
        if (destination == null) {
            return ConsoleActionResult.failure("Map ID " + mapId + " is invalid.");
        }
        target.saveLocationOnWarp();
        target.forceChangeMap(destination, destination.getRandomPlayerSpawnpoint());
        audit(actor, "CONSOLE_WARP_PLAYER", target, "map=" + mapId);
        activityService.action(actor, "warped " + target.getName() + " to map " + mapId + ".");
        return ConsoleActionResult.success(target.getName() + " warped to map " + mapId + ".");
    }

    public ConsoleActionResult warpPlayerToStaff(ConsoleActor actor, int targetId) {
        Character actorCharacter = actor == null ? null : findOnline(actor.characterId());
        Character target = findOnline(targetId);
        if (!ConsolePermissions.canWarpPlayers(actor)) {
            return denied();
        }
        if (actorCharacter == null || actorCharacter.getMap() == null) {
            return warpPlayerToStaffFailure(actor, target, targetId,
                    "The acting staff member is no longer online or has no active map.");
        }
        if (target == null || target.getMap() == null) {
            return warpPlayerToStaffFailure(actor, null, targetId,
                    "The selected player is no longer online.");
        }
        if (actorCharacter.getId() == target.getId()) {
            return warpPlayerToStaffFailure(actor, target, targetId,
                    "Select another player to warp to the acting staff member.");
        }
        if (actorCharacter.getWorld() != target.getWorld()) {
            return warpPlayerToStaffFailure(actor, target, targetId,
                    "Cross-world player warps are not supported.");
        }

        int destinationMapId = actorCharacter.getMapId();
        int destinationChannel = actorCharacter.getClient().getChannel();
        int previousChannel = target.getClient().getChannel();
        if (previousChannel == destinationChannel) {
            MapleMap destination = actorCharacter.getMap();
            Portal portal = destination.findClosestPortal(actorCharacter.getPosition());
            if (portal == null) portal = destination.getRandomPlayerSpawnpoint();
            if (portal == null) {
                return warpPlayerToStaffFailure(actor, target, targetId,
                        "The acting GM's map has no usable player spawn portal.");
            }
            target.saveLocationOnWarp();
            target.forceChangeMap(destination, portal);
        } else {
            if (!target.isAlive()) {
                return warpPlayerToStaffFailure(actor, target, targetId,
                        "The selected player must be alive before changing channels.");
            }
            if (FieldLimit.CANNOTMIGRATE.check(target.getMap().getFieldLimit())) {
                return warpPlayerToStaffFailure(actor, target, targetId,
                        "The selected player's current map blocks channel migration.");
            }
            if (MiniDungeonInfo.isDungeonMap(target.getMapId())) {
                return warpPlayerToStaffFailure(actor, target, targetId,
                        "The selected player cannot change channels from a Mini-Dungeon.");
            }
            World world = Server.getInstance().getWorld(actorCharacter.getWorld());
            Channel destinationServer = world == null ? null : world.getChannel(destinationChannel);
            MapleMap destination;
            try {
                destination = destinationServer == null
                        ? null
                        : destinationServer.getMapFactory().getMap(destinationMapId);
            } catch (RuntimeException exception) {
                destination = null;
            }
            if (destination == null) {
                return warpPlayerToStaffFailure(actor, target, targetId,
                        "The acting GM's map is unavailable on the destination channel.");
            }
            target.saveLocationOnWarp();
            target.dropMessage(5, "ForgeMS staff is moving you to channel " + destinationChannel + ".");
            target.setMapId(destinationMapId);
            target.getClient().changeChannel(destinationChannel);
        }

        String details = "map=" + destinationMapId + " channel=" + destinationChannel
                + " previousChannel=" + previousChannel;
        audit(actor, "CONSOLE_WARP_PLAYER_TO_STAFF", target, details);
        activityService.action(actor, "warped " + target.getName() + " to the acting GM at map "
                + destinationMapId + ", channel " + destinationChannel + ".");
        return ConsoleActionResult.success(target.getName() + " was warped to " + actor.name()
                + " at map " + destinationMapId + ", channel " + destinationChannel + ".");
    }

    private ConsoleActionResult warpPlayerToStaffFailure(
            ConsoleActor actor,
            Character target,
            int targetId,
            String message
    ) {
        ConsoleAuditService.getInstance().record(actor, "CONSOLE_WARP_PLAYER_TO_STAFF_FAILED", target,
                "targetId=" + targetId + " result=failed reason=" + message);
        activityService.warn(actor.name() + " could not warp player ID " + targetId
                + " to the acting GM: " + message);
        return ConsoleActionResult.failure(message);
    }

    public ConsoleActionResult healPlayer(int actorId, int targetId) {
        Character actor = findOnline(actorId);
        if (actor == null) {
            return denied();
        }
        return healPlayer(ConsoleActor.fromOnlineCharacter(actor), targetId);
    }

    public ConsoleActionResult healPlayer(ConsoleActor actor, int targetId) {
        Character target = findOnline(targetId);
        if (!ConsolePermissions.canHealPlayers(actor)) {
            return denied();
        }
        if (target == null) {
            return offline();
        }

        target.healHpMp();
        audit(actor, "CONSOLE_HEAL", target, "");
        activityService.action(actor, "healed " + target.getName() + ".");
        return ConsoleActionResult.success(target.getName() + " was healed.");
    }

    public ConsoleActionResult savePlayer(int actorId, int targetId) {
        Character actor = findOnline(actorId);
        if (actor == null) {
            return denied();
        }
        return savePlayer(ConsoleActor.fromOnlineCharacter(actor), targetId);
    }

    public ConsoleActionResult savePlayer(ConsoleActor actor, int targetId) {
        Character target = findOnline(targetId);
        if (!ConsolePermissions.canSavePlayers(actor)) {
            return denied();
        }
        if (target == null) {
            return offline();
        }

        target.saveCharToDB();
        audit(actor, "CONSOLE_SAVE", target, "");
        activityService.action(actor, "saved " + target.getName() + ".");
        return ConsoleActionResult.success(target.getName() + " was queued for saving.");
    }

    public ConsoleActionResult disconnectPlayer(int actorId, int targetId) {
        Character actor = findOnline(actorId);
        if (actor == null) return denied();
        return disconnectPlayer(ConsoleActor.fromOnlineCharacter(actor), targetId);
    }

    public ConsoleActionResult disconnectPlayer(ConsoleActor actor, int targetId) {
        Character target = findOnline(targetId);
        if (!ConsolePermissions.canWarpPlayers(actor)) return denied();
        if (target == null) return offline();
        if (target.getId() == actor.characterId()) {
            return ConsoleActionResult.failure("You cannot disconnect the acting staff character.");
        }
        if (target.gmLevel() > 1 && target.gmLevel() >= actor.gmLevel()) {
            return ConsoleActionResult.failure("You cannot disconnect staff of equal or higher rank.");
        }
        String targetName = target.getName();
        target.saveCharToDB();
        audit(actor, "CONSOLE_DISCONNECT_PLAYER", target, "reason=stuck_character");
        activityService.action(actor, "disconnected " + targetName + " (stuck-character recovery).");
        target.getClient().disconnect(false, false);
        return ConsoleActionResult.success(targetName + " was saved and disconnected.");
    }

    private static ConsolePlayerSummary summary(Character character) {
        return new ConsolePlayerSummary(
                character.getId(),
                character.getName(),
                character.getLevel(),
                character.getJob().getId(),
                GameConstants.getJobName(character.getJob().getId()),
                character.getWorld(),
                character.getClient().getChannel(),
                character.getMapId(),
                mapName(character),
                character.gmLevel());
    }

    private static Character findOnline(int characterId) {
        for (World world : Server.getInstance().getWorlds()) {
            Character character = world.getPlayerStorage().getCharacterById(characterId);
            if (character != null && character.isLoggedinWorld()) {
                return character;
            }
        }
        return null;
    }

    private static String mapName(Character character) {
        if (character.getMap() == null || character.getMap().getMapName() == null) {
            return "Unknown map";
        }
        return character.getMap().getMapName();
    }

    private static String rank(Character target, RankingType type) {
        try {
            Optional<RankingEntry> ranking = RankingService.getInstance().getPlayerRank(target.getId(), type);
            return ranking.map(entry -> "#" + entry.rank()).orElse("N/A");
        } catch (RuntimeException exception) {
            log.error("Could not load {} rank for console player {}", type, target.getId(), exception);
            return "ERROR";
        }
    }

    private static ConsoleActionResult denied() {
        return ConsoleActionResult.failure("The selected acting staff member lacks permission for this action.");
    }

    private static ConsoleActionResult offline() {
        return ConsoleActionResult.failure("The selected player is no longer online.");
    }

    private static void audit(ConsoleActor actor, String action, Character target, String details) {
        auditService.record(actor, action, target, details);
    }

    private static String sanitize(String value) {
        return value == null ? "" : value.replace('\r', ' ').replace('\n', ' ').trim();
    }
}
