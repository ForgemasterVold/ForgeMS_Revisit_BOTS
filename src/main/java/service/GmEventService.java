package service;

import client.Character;
import net.server.Server;
import net.server.channel.Channel;
import server.events.gm.Event;
import server.maps.MapleMap;
import tools.PacketCreator;

/** Authoritative registration control shared by the GM commands and Admin Console. */
public final class GmEventService {
    public static final int DEFAULT_PLAYER_LIMIT = 50;
    public static final int MAX_PLAYER_LIMIT = 200;
    public static final int OX_START_MAP_ID = 109020001;
    public static final int OX_EXIT_MAP_ID = 109050001;

    private static final GmEventService INSTANCE = new GmEventService();

    private GmEventService() {
    }

    public static GmEventService getInstance() {
        return INSTANCE;
    }

    public EventResult startCurrentMap(Character actor, int playerLimit) {
        return start(actor, OX_START_MAP_ID, null, playerLimit);
    }

    public EventResult startHostedEvent(Character actor, HostedEvent hostedEvent, int playerLimit) {
        if (hostedEvent == null) {
            return EventResult.failure("Select an event.");
        }
        int actorMapId = actor == null ? 0 : actor.getMapId();
        return start(actor, eventMapId(hostedEvent, actorMapId), hostedEvent, playerLimit);
    }

    static int eventMapId(HostedEvent hostedEvent, int actorMapId) {
        return OX_START_MAP_ID;
    }

    /**
     * Removes a participant through the same saved-location flow used by @leaveevent.
     * OX participants use the dedicated exit map when that map exists in the active
     * server data. A missing OX exit never becomes a player trap: the saved pre-event
     * map is retained as the safe fallback.
     */
    public EventResult leaveParticipant(Character player) {
        if (player == null || !player.isLoggedinWorld()) {
            return EventResult.failure("An online event participant is required.");
        }

        int returnMapId = player.peekSavedLocation("EVENT");
        if (returnMapId == -1) {
            return EventResult.failure("You are not currently in an event.");
        }

        Channel channel = player.getClient().getChannelServer();
        Event active = channel.getEvent();
        boolean leavingOx = player.getMapId() == OX_START_MAP_ID
                || active != null && active.getMapId() == OX_START_MAP_ID;
        int destinationMapId = leavingOx ? OX_EXIT_MAP_ID : returnMapId;
        boolean usedSafeFallback = false;

        MapleMap destination;
        try {
            destination = channel.getMapFactory().getMap(destinationMapId);
        } catch (RuntimeException exception) {
            if (!leavingOx) {
                return EventResult.failure("The saved return map could not be loaded.");
            }
            destinationMapId = returnMapId;
            usedSafeFallback = true;
            try {
                destination = channel.getMapFactory().getMap(destinationMapId);
            } catch (RuntimeException fallbackFailure) {
                return EventResult.failure("Neither the OX exit nor the saved return map could be loaded.");
            }
        }

        if (destination == null) {
            return EventResult.failure("The event exit map is unavailable.");
        }

        if (player.getOla() != null) {
            player.getOla().resetTimes();
            player.setOla(null);
        }
        if (player.getFitness() != null) {
            player.getFitness().resetTimes();
            player.setFitness(null);
        }

        player.getSavedLocation("EVENT");
        player.changeMap(destination);
        if (active != null) {
            active.addLimit();
        }

        String message = usedSafeFallback
                ? "The OX exit map is unavailable; returned to your saved pre-event map."
                : "You left the event.";
        return EventResult.success(message, destinationMapId, channel.getId(),
                active == null ? "Event" : active.getName());
    }

    private EventResult start(
            Character actor,
            int mapId,
            HostedEvent hostedEvent,
            int playerLimit
    ) {
        EventResult authorization = authorizeStart(actor, playerLimit);
        if (!authorization.success()) {
            return authorization;
        }

        Channel channel = actor.getClient().getChannelServer();
        MapleMap eventMap;
        try {
            eventMap = channel.getMapFactory().getMap(mapId);
        } catch (RuntimeException exception) {
            return EventResult.failure("Event map " + mapId + " could not be loaded.");
        }
        if (eventMap == null) {
            return EventResult.failure("Event map " + mapId + " is unavailable.");
        }

        String eventName = hostedEvent == null ? safeMapName(eventMap) : hostedEvent.displayName();
        synchronized (channel) {
            if (channel.getEvent() != null) {
                return EventResult.failure("An event is already active on channel " + channel.getId() + ".");
            }
            try {
                if(actor.getMapId()!=mapId) { actor.saveLocationOnWarp(); actor.changeMap(eventMap); }
            } catch(RuntimeException failure) { return EventResult.failure("The host could not enter the X/O event room; registration was not opened."); }
            channel.setEvent(new Event(mapId, playerLimit, eventName));
        }

        String announcement = "[Event] " + eventName + " registration has started on channel "
                + channel.getId() + " and will allow " + playerLimit
                + " players to join. Type @joinevent to participate.";
        broadcast(actor.getWorld(), announcement);
        return EventResult.success(
                eventName + " registration started on channel " + channel.getId() + ".",
                mapId,
                channel.getId(),
                eventName);
    }

    public EventResult stop(Character actor) {
        if (!isOnlineStaff(actor)) {
            return EventResult.failure("An online staff character is required.");
        }

        Channel channel = actor.getClient().getChannelServer();
        Event active;
        synchronized (channel) {
            active = channel.getEvent();
            if (active == null) {
                return EventResult.failure("There is no active event on channel " + channel.getId() + ".");
            }
            channel.setEvent(null);
        }

        String eventName = active.getName();
        if (eventName == null || eventName.isBlank() || "Event".equals(eventName)) {
            eventName = eventName(active.getMapId(), channel);
        }
        broadcast(actor.getWorld(), "[Event] " + eventName + " registration on channel "
                + channel.getId() + " is now closed.");
        return EventResult.success(
                eventName + " registration stopped on channel " + channel.getId() + ".",
                active.getMapId(),
                channel.getId(),
                eventName);
    }

    private static EventResult authorizeStart(Character actor, int playerLimit) {
        if (!isOnlineStaff(actor)) {
            return EventResult.failure("An online staff character is required.");
        }
        if (playerLimit < 1 || playerLimit > MAX_PLAYER_LIMIT) {
            return EventResult.failure("The player limit must be between 1 and " + MAX_PLAYER_LIMIT + ".");
        }
        return EventResult.success("Authorized.", 0, 0, "");
    }

    private static boolean isOnlineStaff(Character actor) {
        return actor != null && actor.isLoggedinWorld() && actor.gmLevel() >= 2;
    }

    private static void broadcast(int worldId, String message) {
        Server.getInstance().broadcastMessage(worldId, PacketCreator.earnTitleMessage(message));
        Server.getInstance().broadcastMessage(worldId, PacketCreator.serverNotice(6, message));
    }

    private static String eventName(int mapId, Channel channel) {
        try {
            return safeMapName(channel.getMapFactory().getMap(mapId));
        } catch (RuntimeException exception) {
            return "Event";
        }
    }

    private static String safeMapName(MapleMap map) {
        if (map == null || map.getMapName() == null || map.getMapName().isBlank()) {
            return "Event";
        }
        return map.getMapName();
    }

    public enum HostedEvent {
        HIDE_AND_SEEK("Hide & Seek"),
        SCAVENGER_HUNT("Scavenger Hunt"),
        TRIVIA("Trivia"),
        X_O("X/O"),
        JUMP_QUEST_CHALLENGE("Jump Quest Challenge"),
        LEVELS_MUSICAL_CHAIRS("Levels (Musical Chairs)"),
        SIMON_SAYS("Simon Says"),
        FASHION_SHOW("Fashion Show"),
        COMMUNITY_LOOT_RUSH("Community Loot Rush"),
        COMMUNITY_BOSS_HUNT("Community Boss Hunt"),
        SPLIT_DECISION("Split Decision");

        private final String displayName;

        HostedEvent(String displayName) {
            this.displayName = displayName;
        }

        public String displayName() {
            return displayName;
        }

        @Override
        public String toString() {
            return displayName;
        }
    }

    public record EventResult(
            boolean success,
            String message,
            int mapId,
            int channelId,
            String eventName
    ) {
        public static EventResult success(String message, int mapId, int channelId, String eventName) {
            return new EventResult(true, message, mapId, channelId, eventName);
        }

        public static EventResult failure(String message) {
            return new EventResult(false, message, 0, 0, "");
        }
    }
}
