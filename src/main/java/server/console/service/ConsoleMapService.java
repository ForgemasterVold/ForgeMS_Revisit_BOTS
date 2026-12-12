package server.console.service;

import client.Character;
import net.server.Server;
import net.server.channel.Channel;
import net.server.world.World;
import server.console.ConsoleActivityService;
import server.console.ConsoleAuditService;
import server.console.ConsolePermissions;
import server.console.model.ConsoleActionResult;
import server.console.model.ConsoleActor;
import server.life.Monster;
import server.maps.FieldLimit;
import server.maps.MapleMap;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Permission-controlled console adapter for current Cosmic map APIs. */
public final class ConsoleMapService {
    private static final ConsoleMapService INSTANCE = new ConsoleMapService();
    private ConsoleMapService() {}
    public static ConsoleMapService getInstance() { return INSTANCE; }

    public List<MapChoice> loadedMaps() {
        List<MapChoice> maps = new ArrayList<>();
        for (World world : Server.getInstance().getWorlds()) {
            for (Channel channel : world.getChannels()) {
                channel.getMapFactory().getMaps().values().forEach(map -> maps.add(new MapChoice(
                        world.getId(), channel.getId(), map.getId(), safeMapName(map),
                        map.getAllPlayers().size(), map.getAllMonsters().size())));
            }
        }
        maps.sort(Comparator.comparingInt(MapChoice::mapId).thenComparingInt(MapChoice::channel));
        return List.copyOf(maps);
    }

    public ConsoleActionResult execute(ConsoleActor actor, int worldId, int channelId, int mapId, MapAction action) {
        if (!ConsolePermissions.canManageMaps(actor)) {
            return ConsoleActionResult.failure("The acting staff member cannot manage maps.");
        }
        if (mapId < 0 || action == null) return ConsoleActionResult.failure("Select a valid map and action.");
        World world = Server.getInstance().getWorld(worldId);
        Channel channel = world == null ? null : world.getChannel(channelId);
        if (channel == null) return ConsoleActionResult.failure("The selected world/channel is unavailable.");
        MapleMap map;
        try {
            map = channel.getMapFactory().getMap(mapId);
        } catch (RuntimeException exception) {
            return ConsoleActionResult.failure("Map " + mapId + " could not be loaded.");
        }

        if (action == MapAction.WARP_STAFF) {
            return warpActingStaff(actor, worldId, channelId, mapId, map);
        }

        int affected;
        switch (action) {
            case CLEAR_MOBS -> {
                affected = map.getAllMonsters().size();
                map.killAllMonsters();
            }
            case CLEAR_DROPS -> {
                affected = map.getDroppedItemCount();
                map.clearDrops();
            }
            case KILL_MOBS -> {
                Character actingCharacter = findOnline(actor.characterId());
                if (actingCharacter == null) return ConsoleActionResult.failure("The acting GM is no longer online.");
                List<Monster> monsters = new ArrayList<>(map.getAllMonsters());
                affected = monsters.size();
                monsters.forEach(monster -> map.damageMonster(actingCharacter, monster, Integer.MAX_VALUE));
            }
            case RESET_MOBS -> {
                affected = map.getAllMonsters().size();
                map.killAllMonsters();
                map.respawn();
            }
            default -> throw new IllegalStateException("Unexpected map action " + action);
        }
        String details = "world=" + worldId + " channel=" + channelId + " map=" + mapId
                + " action=" + action + " affected=" + affected;
        ConsoleAuditService.getInstance().record(actor, "CONSOLE_MAP_" + action.name(), null, details);
        ConsoleActivityService.getInstance().action(actor,
                action.displayName + " in map " + mapId + " (channel " + channelId + ").");
        return ConsoleActionResult.success(action.displayName + " completed; affected " + affected + " object(s).");
    }

    private ConsoleActionResult warpActingStaff(
            ConsoleActor actor,
            int worldId,
            int channelId,
            int mapId,
            MapleMap selectedChannelMap
    ) {
        Character actingCharacter = findOnline(actor.characterId());
        if (actingCharacter == null) {
            return ConsoleActionResult.failure("The acting staff member is no longer online.");
        }
        if (actingCharacter.getWorld() != worldId) {
            return ConsoleActionResult.failure("Cross-world staff warps are not supported.");
        }

        int currentChannel = actingCharacter.getClient().getChannel();
        if (currentChannel != channelId
                && FieldLimit.CANNOTMIGRATE.check(selectedChannelMap.getFieldLimit())) {
            return ConsoleActionResult.failure(
                    "Map " + mapId + " blocks channel migration. Select the staff member's current channel first.");
        }

        MapleMap currentChannelMap;
        try {
            currentChannelMap = actingCharacter.getClient().getChannelServer().getMapFactory().getMap(mapId);
        } catch (RuntimeException exception) {
            return ConsoleActionResult.failure("Map " + mapId + " could not be loaded on the staff member's channel.");
        }
        if (currentChannelMap == null) {
            return ConsoleActionResult.failure("Map " + mapId + " is unavailable.");
        }

        actingCharacter.saveLocationOnWarp();
        actingCharacter.changeMap(currentChannelMap, currentChannelMap.getRandomPlayerSpawnpoint());
        if (currentChannel != channelId) {
            actingCharacter.dropMessage(5,
                    "ForgeMS Console is moving you to channel " + channelId + ". Please wait for reconnection.");
            actingCharacter.getClient().changeChannel(channelId);
        }

        String details = "world=" + worldId + " channel=" + channelId + " map=" + mapId
                + " previousChannel=" + currentChannel;
        ConsoleAuditService.getInstance().record(actor, "CONSOLE_MAP_WARP_STAFF", null, details);
        ConsoleActivityService.getInstance().action(actor,
                "warped to map " + mapId + " (channel " + channelId + ").");
        String suffix = currentChannel == channelId ? "." : "; channel reconnection requested.";
        return ConsoleActionResult.success(
                "Warped " + actingCharacter.getName() + " to map " + mapId + ", channel " + channelId + suffix);
    }

    private static Character findOnline(int characterId) {
        for (World world : Server.getInstance().getWorlds()) {
            Character character = world.getPlayerStorage().getCharacterById(characterId);
            if (character != null && character.isLoggedinWorld()) return character;
        }
        return null;
    }

    private static String safeMapName(MapleMap map) {
        String name = map.getMapName();
        return name == null || name.isBlank() ? "Unknown map" : name;
    }

    public enum MapAction {
        WARP_STAFF("Warp Acting Staff"),
        CLEAR_MOBS("Clear Mobs"), CLEAR_DROPS("Clear Drops"),
        KILL_MOBS("Kill Mobs"), RESET_MOBS("Reset Mobs");
        private final String displayName;
        MapAction(String displayName) { this.displayName = displayName; }
        @Override public String toString() { return displayName; }
    }

    public record MapChoice(int world, int channel, int mapId, String mapName,
                            int players, int monsters) {
        @Override public String toString() {
            return mapId + " — " + mapName + " (Ch " + channel + ")";
        }
    }
}
