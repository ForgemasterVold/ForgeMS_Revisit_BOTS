package net.server.publicapi;

import model.publicapi.PublicCharacterProfile;
import model.publicapi.PublicCharacterSummary;
import model.publicapi.PublicClientDownload;
import model.publicapi.PublicItemDropSource;
import model.publicapi.PublicPatchManifest;
import model.publicapi.PublicRankingEntry;
import model.publicapi.PublicServerStatus;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PublicApiServerTest {
    @Test
    void acceptsVerifiedReleaseFingerprintWithBrowserOnlyFallback() {
        PublicClientDownload browserOnly = new PublicClientDownload(
                "ForgeMS Full Client", "0.1", 1_775_475_634L, "",
                "f9f6d4bd52cdb997565bed70c7c0caf016c4d3247050031e291e4d9528c8baa6",
                "2026-08-23", "Verified client", "1.4.0", "zip",
                "https://mega.nz/folder/example#key");
        assertDoesNotThrow(() -> ForgePublicDataProvider.validateClientDownload(browserOnly));

        PublicClientDownload partialFingerprint = new PublicClientDownload(
                "ForgeMS Full Client", "0.1", 1_775_475_634L, "", "",
                "2026-08-23", "Broken metadata", "1.4.0", "zip",
                "https://mega.nz/folder/example#key");
        assertThrows(IllegalStateException.class,
                () -> ForgePublicDataProvider.validateClientDownload(partialFingerprint));
    }

    @Test
    void exposesOnlyPlayerSafeGetContracts() throws Exception {
        try (PublicApiServer server = PublicApiServer.createForTest(new FakeDataProvider())) {
            server.startForTest();
            HttpClient client = HttpClient.newHttpClient();

            HttpResponse<String> status = get(client, server, "/status");
            assertEquals(200, status.statusCode());
            assertTrue(status.body().contains("\"state\":\"ONLINE\""));
            assertTrue(status.body().contains("\"playersOnline\":18"));

            HttpResponse<String> ranking = get(client, server, "/rankings/rebirths?limit=10");
            assertEquals(200, ranking.statusCode());
            assertTrue(ranking.body().contains("\"characterName\":\"PlayerA\""));
            assertFalse(ranking.body().contains("characterId"));

            HttpResponse<String> character = get(client, server, "/characters/search?name=Casey");
            assertEquals(200, character.statusCode());
            assertTrue(character.body().contains("\"jobName\":\"Hero\""));
            assertTrue(character.body().contains("\"rendered\":false"));
            assertFalse(character.body().contains("\"accountId\""));
            assertFalse(character.body().contains("\"email\""));
            assertFalse(character.body().contains("\"ip\""));

            HttpResponse<String> browse = get(client, server, "/characters/browse?group=C&limit=25");
            assertEquals(200, browse.statusCode());
            assertTrue(browse.body().contains("\"group\":\"C\""));
            assertTrue(browse.body().contains("\"characterName\":\"Casey\""));
            assertFalse(browse.body().contains("characterId"));

            HttpResponse<String> itemDrops = get(client, server, "/items/1302000/drops");
            assertEquals(200, itemDrops.statusCode());
            assertTrue(itemDrops.body().contains("\"monsterName\":\"Orange Mushroom\""));
            assertFalse(itemDrops.body().contains("accountId"));

            HttpResponse<String> manifest = get(client, server, "/patch/manifest");
            assertEquals(200, manifest.statusCode());
            assertTrue(manifest.body().contains("\"sha256\""));

            HttpResponse<String> download = get(client, server, "/downloads/client");
            assertEquals(200, download.statusCode());
            assertTrue(download.body().contains("\"name\":\"ForgeMS Full Client\""));
            assertTrue(download.body().contains("\"archiveFormat\":\"zip\""));
        }
    }

    @Test
    void handlesMissingAndInvalidCharacterSearchWithoutCrashing() throws Exception {
        try (PublicApiServer server = PublicApiServer.createForTest(new FakeDataProvider())) {
            server.startForTest();
            HttpClient client = HttpClient.newHttpClient();

            assertEquals(400, get(client, server, "/characters/search?name=").statusCode());
            assertEquals(404, get(client, server, "/characters/search?name=Missing").statusCode());
            assertEquals(400, get(client, server, "/rankings/rebirths?limit=500").statusCode());
            assertEquals(400, get(client, server, "/characters/browse?group=AA").statusCode());
            assertEquals(400, get(client, server, "/characters/browse?group=C&limit=500").statusCode());
            assertEquals(400, get(client, server, "/items/not-a-number/drops").statusCode());
            assertEquals(400, get(client, server, "/items/0/drops").statusCode());

            HttpRequest post = HttpRequest.newBuilder(uri(server, "/status"))
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();
            assertEquals(405, client.send(post, HttpResponse.BodyHandlers.ofString()).statusCode());
        }
    }

    @Test
    void preservesEmptySingleMultipleAndLargeDropSourceLists() throws Exception {
        try (PublicApiServer server = PublicApiServer.createForTest(new FakeDataProvider())) {
            server.startForTest();
            HttpClient client = HttpClient.newHttpClient();

            HttpResponse<String> empty = get(client, server, "/items/2000000/drops");
            assertEquals(200, empty.statusCode());
            assertTrue(empty.body().contains("\"sources\":[]"));

            HttpResponse<String> single = get(client, server, "/items/1302000/drops");
            assertEquals(1, occurrences(single.body(), "\"monsterId\":"));

            HttpResponse<String> multiple = get(client, server, "/items/2040000/drops");
            assertEquals(3, occurrences(multiple.body(), "\"monsterId\":"));

            HttpResponse<String> large = get(client, server, "/items/4000000/drops");
            assertEquals(250, occurrences(large.body(), "\"monsterId\":"));
        }
    }

    private static int occurrences(String value, String pattern) {
        return (value.length() - value.replace(pattern, "").length()) / pattern.length();
    }

    private static HttpResponse<String> get(HttpClient client, PublicApiServer server, String path)
            throws Exception {
        return client.send(HttpRequest.newBuilder(uri(server, path)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static URI uri(PublicApiServer server, String path) {
        return URI.create("http://127.0.0.1:" + server.port() + path);
    }

    private static final class FakeDataProvider implements PublicApiDataProvider {
        @Override
        public PublicServerStatus status() {
            return new PublicServerStatus("ONLINE", true, 18, 900, 8, 4, false,
                    "ForgeMS is accepting players.");
        }

        @Override
        public List<PublicRankingEntry> rankings(String type, int limit) {
            return List.of(new PublicRankingEntry(1, "PlayerA", 3482));
        }

        @Override
        public Optional<PublicCharacterProfile> findCharacter(String characterName) {
            if (!characterName.equalsIgnoreCase("Casey")) {
                return Optional.empty();
            }
            return Optional.of(new PublicCharacterProfile(
                    "Casey", 200, 112, "Hero", 247,
                    new PublicCharacterProfile.Appearance(0, 3, 20000, 30000,
                            List.of(1002140, 1302000), false)));
        }

        @Override
        public List<PublicCharacterSummary> browseCharacters(String group, int limit) {
            return List.of(new PublicCharacterSummary("Casey", 200, 112, "Hero", 247));
        }

        @Override
        public List<PublicItemDropSource> itemDropSources(int itemId) {
            return switch (itemId) {
                case 1302000 -> List.of(new PublicItemDropSource(
                        100100, "Orange Mushroom", false, 10_000, 1, 1, 0));
                case 2040000 -> List.of(
                        new PublicItemDropSource(100100, "Orange Mushroom", false, 10_000, 1, 1, 0),
                        new PublicItemDropSource(100101, "Blue Mushroom", false, 9_000, 1, 1, 0),
                        new PublicItemDropSource(100102, "Red Snail", false, 8_000, 1, 1, 0));
                case 4000000 -> IntStream.range(0, 250)
                        .mapToObj(index -> new PublicItemDropSource(
                                900000 + index, "Test Monster " + index, index % 10 == 0,
                                1_000 + index, 1, 2, 0))
                        .toList();
                default -> List.of();
            };
        }

        @Override
        public PublicPatchManifest patchManifest() {
            return new PublicPatchManifest("0.1.0", "https://patch.forgems.test/client/", List.of(
                    new PublicPatchManifest.FileEntry(
                            "Kaentake.exe", "Kaentake.exe", 31_744,
                            "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef", true)));
        }

        @Override
        public PublicClientDownload clientDownload() {
            return new PublicClientDownload(
                    "ForgeMS Full Client",
                    "0.1",
                    1_770_000_000L,
                    "https://downloads.forgems.test/ForgeMS_maplestory.zip",
                    "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
                    "2026-08-23",
                    "Verified test client.",
                    "1.3.0",
                    "zip",
                    "");
        }
    }
}
