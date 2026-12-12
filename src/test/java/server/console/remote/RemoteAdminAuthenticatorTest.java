package server.console.remote;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RemoteAdminAuthenticatorTest {
    private static final String TOKEN = "correct-horse-battery-staple-forgems-token-123456789";

    @Test
    void authenticatesHashedPerStaffToken() {
        String definition = "Casey|6|42|" + RemoteAdminAuthenticator.sha256Hex(TOKEN);
        RemoteAdminAuthenticator authenticator = RemoteAdminAuthenticator.fromDefinition(definition);

        var actor = authenticator.authenticate(TOKEN).orElseThrow();
        assertEquals("Casey", actor.name());
        assertEquals(6, actor.gmLevel());
        assertEquals(42, actor.characterId());
        assertTrue(authenticator.authenticate("wrong-token-value-that-is-long-enough-123456").isEmpty());
    }

    @Test
    void supportsMultipleDistinctStaffIdentities() {
        String secondToken = "second-staff-token-value-that-is-long-enough-123456";
        String definition = "Casey|6|42|" + RemoteAdminAuthenticator.sha256Hex(TOKEN)
                + ";GM02|2|84|" + RemoteAdminAuthenticator.sha256Hex(secondToken);

        RemoteAdminAuthenticator authenticator = RemoteAdminAuthenticator.fromDefinition(definition);
        assertEquals(2, authenticator.configuredUserCount());
        assertEquals("GM02", authenticator.authenticate(secondToken).orElseThrow().name());
    }

    @Test
    void rejectsMissingMalformedAndDuplicateDefinitions() {
        assertThrows(IllegalArgumentException.class,
                () -> RemoteAdminAuthenticator.fromDefinition(""));
        assertThrows(IllegalArgumentException.class,
                () -> RemoteAdminAuthenticator.fromDefinition("Casey|6|42|not-a-hash"));
        String hash = RemoteAdminAuthenticator.sha256Hex(TOKEN);
        assertThrows(IllegalArgumentException.class,
                () -> RemoteAdminAuthenticator.fromDefinition(
                        "Casey|6|42|" + hash + ";casey|2|84|" + hash));
    }
}
