package service;

import org.junit.jupiter.api.Test;
import server.events.gm.Event;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GmEventServiceTest {
    @Test
    void hostedEventChoicesMatchTheOfficialForgeEventList() {
        assertEquals(List.of(
                        "Hide & Seek",
                        "Scavenger Hunt",
                        "Trivia",
                        "X/O",
                        "Jump Quest Challenge",
                        "Levels (Musical Chairs)",
                        "Simon Says",
                        "Fashion Show",
                        "Community Loot Rush",
                        "Community Boss Hunt", "Split Decision"),
                java.util.Arrays.stream(GmEventService.HostedEvent.values())
                        .map(GmEventService.HostedEvent::displayName)
                        .toList());
    }

    @Test
    void playerLimitPolicyMatchesTheStaffCommand() {
        assertEquals(50, GmEventService.DEFAULT_PLAYER_LIMIT);
        assertEquals(200, GmEventService.MAX_PLAYER_LIMIT);
    }

    @Test
    void activeEventRetainsTheSelectedForgeEventName() {
        assertEquals("Hide & Seek", new Event(100000000, 50, "Hide & Seek").getName());
        assertEquals("Event", new Event(100000000, 50).getName());
    }

    @Test
    void oxUsesTheDedicatedQuestionRoomWhileOtherEventsUseTheActingMap() {
        assertEquals(109020001, GmEventService.OX_START_MAP_ID);
        assertEquals(109050001, GmEventService.OX_EXIT_MAP_ID);
        assertEquals(GmEventService.OX_START_MAP_ID,
                GmEventService.eventMapId(GmEventService.HostedEvent.X_O, 100000000));
        assertEquals(GmEventService.OX_START_MAP_ID,
                GmEventService.eventMapId(GmEventService.HostedEvent.TRIVIA, 100000000));
    }
}
