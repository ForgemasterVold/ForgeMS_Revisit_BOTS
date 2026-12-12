package net.server.channel.handlers;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeneralChatHandlerTest {
    @Test
    void shouldAcceptNormalChatAtThe255CharacterLimit() {
        assertFalse(GeneralChatHandler.exceedsNormalChatLimit("a".repeat(255)));
    }

    @Test
    void shouldRejectNormalChatBeyondThe255CharacterLimit() {
        assertTrue(GeneralChatHandler.exceedsNormalChatLimit("a".repeat(256)));
    }
}
