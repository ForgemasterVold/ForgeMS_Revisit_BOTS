package server.console.remote;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RemoteAdminSessionVerifierTest {
    @Test
    void acceptsEquivalentLoopbackAndIpv4Representations() {
        assertTrue(RemoteAdminSessionVerifier.sameAddress("127.0.0.1", "/127.0.0.1"));
        assertTrue(RemoteAdminSessionVerifier.sameAddress("[::1]", "::1"));
    }

    @Test
    void rejectsMissingOrDifferentAddresses() {
        assertFalse(RemoteAdminSessionVerifier.sameAddress("203.0.113.10", "203.0.113.11"));
        assertFalse(RemoteAdminSessionVerifier.sameAddress("", "203.0.113.10"));
        assertFalse(RemoteAdminSessionVerifier.sameAddress(null, "203.0.113.10"));
    }
}
