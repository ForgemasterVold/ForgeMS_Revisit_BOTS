package server.console.remote;

import org.junit.jupiter.api.Test;
import server.console.ConsoleController;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RemoteAdminServerTest {
    private static final String TOKEN = "remote-console-integration-token-value-1234567890";

    @Test
    void sessionEndpointRequiresTokenAndReturnsAuthenticatedIdentity() throws Exception {
        RemoteAdminAuthenticator authenticator = RemoteAdminAuthenticator.fromDefinition(
                "Casey|6|42|" + RemoteAdminAuthenticator.sha256Hex(TOKEN));
        try (RemoteAdminServer server = RemoteAdminServer.createForTest(authenticator, new ConsoleController())) {
            server.startForTest();
            URI uri = URI.create("http://127.0.0.1:" + server.port() + "/api/v1/session");
            HttpClient client = HttpClient.newHttpClient();

            HttpResponse<String> unauthorized = client.send(
                    HttpRequest.newBuilder(uri).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(401, unauthorized.statusCode());
            assertEquals("no-store", unauthorized.headers().firstValue("Cache-Control").orElseThrow());

            HttpResponse<String> authenticated = client.send(
                    HttpRequest.newBuilder(uri)
                            .header("Authorization", "Bearer " + TOKEN)
                            .GET()
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, authenticated.statusCode());
            assertTrue(authenticated.body().contains("\"name\":\"Casey\""));
            assertTrue(authenticated.body().contains("\"gmLevel\":6"));
            assertTrue(authenticated.body().contains("\"characterId\":42"));
            assertTrue(authenticated.body().contains("\"gameSessionVerified\":true"));
            assertTrue(authenticated.body().contains("\"channel\":"));
            assertTrue(authenticated.body().contains("\"mapId\":"));

            HttpResponse<String> mapCatalog = client.send(
                    HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + server.port()
                                    + "/api/v1/map-catalog"))
                            .header("Authorization", "Bearer " + TOKEN)
                            .GET()
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, mapCatalog.statusCode());
            assertTrue(mapCatalog.body().contains("\"mapId\":100000000"));
            assertTrue(mapCatalog.body().contains("\"keyName\":"));
            assertTrue(mapCatalog.body().contains("\"displayName\":"));
        }
    }

    @Test
    void validTokenRemainsLockedWithoutMatchingLiveGmSession() throws Exception {
        RemoteAdminAuthenticator authenticator = RemoteAdminAuthenticator.fromDefinition(
                "Casey|6|42|" + RemoteAdminAuthenticator.sha256Hex(TOKEN));
        RemoteAdminSessionVerifier verifier = (actor, address) ->
                RemoteAdminSessionVerifier.Verification.denied("Assigned GM character is offline.");
        try (RemoteAdminServer server = RemoteAdminServer.createForTest(
                authenticator, new ConsoleController(), verifier)) {
            server.startForTest();
            HttpClient client = HttpClient.newHttpClient();
            URI sessionUri = URI.create("http://127.0.0.1:" + server.port() + "/api/v1/session");
            HttpRequest sessionRequest = HttpRequest.newBuilder(sessionUri)
                    .header("Authorization", "Bearer " + TOKEN)
                    .GET()
                    .build();

            HttpResponse<String> session = client.send(sessionRequest, HttpResponse.BodyHandlers.ofString());
            assertEquals(200, session.statusCode());
            assertTrue(session.body().contains("\"gameSessionVerified\":false"));
            assertTrue(session.body().contains("\"gmLevel\":0"));
            assertTrue(session.body().contains("Assigned GM character is offline."));

            URI dashboardUri = URI.create("http://127.0.0.1:" + server.port() + "/api/v1/dashboard");
            HttpResponse<String> dashboard = client.send(
                    HttpRequest.newBuilder(dashboardUri)
                            .header("Authorization", "Bearer " + TOKEN)
                            .GET()
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(403, dashboard.statusCode());
            assertTrue(dashboard.body().contains("Console locked"));
        }
    }

    @Test
    void repeatedAuthenticationFailuresAreRateLimited() throws Exception {
        RemoteAdminAuthenticator authenticator = RemoteAdminAuthenticator.fromDefinition(
                "Casey|6|42|" + RemoteAdminAuthenticator.sha256Hex(TOKEN));
        try (RemoteAdminServer server = RemoteAdminServer.createForTest(authenticator, new ConsoleController())) {
            server.startForTest();
            URI uri = URI.create("http://127.0.0.1:" + server.port() + "/api/v1/session");
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest badRequest = HttpRequest.newBuilder(uri)
                    .header("Authorization", "Bearer invalid-token-value-that-is-long-enough-123456")
                    .GET()
                    .build();

            for (int attempt = 0; attempt < 5; attempt++) {
                assertEquals(401, client.send(badRequest, HttpResponse.BodyHandlers.ofString()).statusCode());
            }
            assertEquals(429, client.send(badRequest, HttpResponse.BodyHandlers.ofString()).statusCode());
        }
    }

    @Test
    void exposesTargetedChatSnapshotAndNewCapabilitiesOnlyAfterVerification() throws Exception {
        RemoteAdminAuthenticator authenticator = RemoteAdminAuthenticator.fromDefinition(
                "Casey|6|42|" + RemoteAdminAuthenticator.sha256Hex(TOKEN));
        try (RemoteAdminServer server = RemoteAdminServer.createForTest(authenticator, new ConsoleController())) {
            server.startForTest();
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest sessionRequest = HttpRequest.newBuilder(URI.create(
                            "http://127.0.0.1:" + server.port() + "/api/v1/session"))
                    .header("Authorization", "Bearer " + TOKEN).GET().build();
            HttpResponse<String> session = client.send(sessionRequest, HttpResponse.BodyHandlers.ofString());
            assertTrue(session.body().contains("\"maps\":true"));
            assertTrue(session.body().contains("\"exchangeLogs\":true"));

            HttpRequest chatRequest = HttpRequest.newBuilder(URI.create(
                            "http://127.0.0.1:" + server.port() + "/api/v1/chat"))
                    .header("Authorization", "Bearer " + TOKEN).GET().build();
            HttpResponse<String> chat = client.send(chatRequest, HttpResponse.BodyHandlers.ofString());
            assertEquals(200, chat.statusCode());
            assertTrue(chat.body().contains("\"active\":false"));
            assertTrue(chat.body().contains("\"messages\":[]"));
        }
    }

    @Test
    void refusesPlainHttpOnNonLoopbackBinding() {
        RemoteAdminAuthenticator authenticator = RemoteAdminAuthenticator.fromDefinition(
                "Casey|6|42|" + RemoteAdminAuthenticator.sha256Hex(TOKEN));
        RemoteAdminServer.Configuration configuration = new RemoteAdminServer.Configuration(
                "0.0.0.0", 8485, false, "", new char[0]);

        assertThrows(IllegalArgumentException.class,
                () -> RemoteAdminServer.create(configuration, authenticator, new ConsoleController()));
    }
}
