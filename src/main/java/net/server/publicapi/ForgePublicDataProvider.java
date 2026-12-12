package net.server.publicapi;

import client.Job;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import config.YamlConfig;
import database.publicapi.PublicCharacterDao;
import model.RankingEntry;
import model.publicapi.PublicCharacterProfile;
import model.publicapi.PublicCharacterSummary;
import model.publicapi.PublicClientDownload;
import model.publicapi.PublicItemDropSource;
import model.publicapi.PublicPatchManifest;
import model.publicapi.PublicRankingEntry;
import model.publicapi.PublicServerStatus;
import service.ForgeHealthService;
import service.RankingService;
import server.life.MonsterInformationProvider;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/** Adapter over authoritative ForgeMS services and player-safe database reads. */
public final class ForgePublicDataProvider implements PublicApiDataProvider {
    private static final Pattern SHA_256 = Pattern.compile("[0-9a-fA-F]{64}");

    private final ForgeHealthService healthService;
    private final RankingService rankingService;
    private final PublicCharacterDao characterDao;
    private final Gson gson;
    private volatile CachedManifest cachedManifest;
    private volatile CachedClientDownload cachedClientDownload;

    public ForgePublicDataProvider() {
        this(ForgeHealthService.getInstance(), RankingService.getInstance(), new PublicCharacterDao(), new Gson());
    }

    ForgePublicDataProvider(
            ForgeHealthService healthService,
            RankingService rankingService,
            PublicCharacterDao characterDao,
            Gson gson
    ) {
        this.healthService = healthService;
        this.rankingService = rankingService;
        this.characterDao = characterDao;
        this.gson = gson;
    }

    @Override
    public PublicServerStatus status() {
        ForgeHealthService.ForgeHealthSnapshot health = healthService.snapshot();
        String configuredState = Optional.ofNullable(YamlConfig.config.server.PUBLIC_API_SERVER_STATE)
                .orElse("AUTO")
                .trim()
                .toUpperCase(Locale.ROOT);
        String state = switch (configuredState) {
            case "ONLINE", "OFFLINE", "RESTARTING", "MAINTENANCE" -> configuredState;
            default -> health.serverOnline() ? "ONLINE" : "OFFLINE";
        };
        boolean gameAvailable = state.equals("ONLINE") && health.serverOnline();
        String detail = switch (state) {
            case "MAINTENANCE" -> "ForgeMS is currently being updated.";
            case "RESTARTING" -> "ForgeMS is restarting.";
            case "OFFLINE" -> "ForgeMS is currently offline.";
            default -> "ForgeMS is accepting players.";
        };
        return new PublicServerStatus(
                state,
                gameAvailable,
                health.playersOnline(),
                health.uptimeMillis() / 1_000,
                health.effectiveExpRate(),
                health.effectiveMesoRate(),
                "ENABLED".equalsIgnoreCase(health.x2Event().detail()),
                detail);
    }

    @Override
    public List<PublicRankingEntry> rankings(String type, int limit) {
        List<RankingEntry> entries = switch (type.toLowerCase(Locale.ROOT)) {
            case "rebirths" -> rankingService.getTopByRebirths(limit);
            case "goldleaves", "gold-leaves", "lifetime-gold-leaves" ->
                    rankingService.getTopByLifetimeGoldLeavesEarned(limit);
            case "level" -> rankingService.getTopByLevel(limit);
            case "fame" -> rankingService.getTopByFame(limit);
            default -> throw new IllegalArgumentException("Unsupported ranking type");
        };
        return entries.stream()
                .map(entry -> new PublicRankingEntry(entry.rank(), entry.characterName(), entry.value()))
                .toList();
    }

    @Override
    public Optional<PublicCharacterProfile> findCharacter(String characterName) {
        return characterDao.findPublicByName(characterName)
                .map(character -> new PublicCharacterProfile(
                        character.characterName(),
                        character.level(),
                        character.jobId(),
                        jobName(character.jobId()),
                        character.rebirths(),
                        new PublicCharacterProfile.Appearance(
                                character.gender(),
                                character.skin(),
                                character.face(),
                                character.hair(),
                                character.equippedItemIds(),
                                false)));
    }

    @Override
    public List<PublicCharacterSummary> browseCharacters(String group, int limit) {
        return characterDao.browsePublicByInitial(group, limit).stream()
                .map(character -> new PublicCharacterSummary(
                        character.characterName(),
                        character.level(),
                        character.jobId(),
                        jobName(character.jobId()),
                        character.rebirths()))
                .toList();
    }

    @Override
    public List<PublicItemDropSource> itemDropSources(int itemId) {
        return MonsterInformationProvider.getInstance().retrieveDropSources(itemId).stream()
                .map(source -> new PublicItemDropSource(
                        source.monsterId(),
                        source.monsterName(),
                        source.boss(),
                        source.chance(),
                        source.minimumQuantity(),
                        source.maximumQuantity(),
                        source.questId()))
                .toList();
    }

    @Override
    public PublicPatchManifest patchManifest() {
        Path path = Path.of(YamlConfig.config.server.PUBLIC_API_PATCH_MANIFEST).toAbsolutePath().normalize();
        try {
            long lastModified = Files.getLastModifiedTime(path).toMillis();
            CachedManifest current = cachedManifest;
            if (current != null && current.path().equals(path) && current.lastModifiedMillis() == lastModified) {
                return current.manifest();
            }
            String json = Files.readString(path, StandardCharsets.UTF_8);
            PublicPatchManifest manifest = gson.fromJson(json, PublicPatchManifest.class);
            validateManifest(manifest);
            cachedManifest = new CachedManifest(path, lastModified, manifest);
            return manifest;
        } catch (IOException | JsonParseException exception) {
            throw new IllegalStateException("Patch manifest is unavailable", exception);
        }
    }

    @Override
    public PublicClientDownload clientDownload() {
        Path path = Path.of(YamlConfig.config.server.PUBLIC_API_CLIENT_DOWNLOAD).toAbsolutePath().normalize();
        try {
            long lastModified = Files.getLastModifiedTime(path).toMillis();
            CachedClientDownload current = cachedClientDownload;
            if (current != null && current.path().equals(path) && current.lastModifiedMillis() == lastModified) {
                return current.download();
            }
            String json = Files.readString(path, StandardCharsets.UTF_8);
            PublicClientDownload download = gson.fromJson(json, PublicClientDownload.class);
            validateClientDownload(download);
            cachedClientDownload = new CachedClientDownload(path, lastModified, download);
            return download;
        } catch (IOException | JsonParseException exception) {
            throw new IllegalStateException("Client download metadata is unavailable", exception);
        }
    }

    private static void validateManifest(PublicPatchManifest manifest) {
        if (manifest == null || manifest.version().isBlank()) {
            throw new IllegalStateException("Patch manifest version is required");
        }
        for (PublicPatchManifest.FileEntry file : manifest.files()) {
            if (file.path().isBlank() || file.size() < 0 || !SHA_256.matcher(file.sha256()).matches()) {
                throw new IllegalStateException("Patch manifest contains an invalid file entry");
            }
        }
    }

    static void validateClientDownload(PublicClientDownload download) {
        if (download == null || download.name().isBlank() || download.version().isBlank()) {
            throw new IllegalStateException("Client download name and version are required");
        }
        if (!download.archiveFormat().equalsIgnoreCase("zip")) {
            throw new IllegalStateException("Client download archive format must be zip");
        }

        boolean hasReleaseFingerprint = download.sizeBytes() > 0 || !download.sha256().isBlank();
        if (hasReleaseFingerprint
                && (download.sizeBytes() <= 0 || !SHA_256.matcher(download.sha256()).matches())) {
            throw new IllegalStateException(
                    "Client release fingerprint requires a positive size and SHA-256");
        }
        if (!download.downloadUrl().isBlank()) {
            if (download.sizeBytes() <= 0
                    || !SHA_256.matcher(download.sha256()).matches()
                    || !isSecureDownloadUri(download.downloadUrl())) {
                throw new IllegalStateException(
                        "Direct client download requires HTTPS, a positive size, and SHA-256");
            }
        }
        if (!download.browserFallbackUrl().isBlank() && !isPublicHttpUri(download.browserFallbackUrl())) {
            throw new IllegalStateException("Client browser fallback must be HTTP(S)");
        }
    }

    private static boolean isSecureDownloadUri(String value) {
        try {
            URI uri = URI.create(value);
            return uri.isAbsolute() && uri.getScheme().equalsIgnoreCase("https");
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private static boolean isPublicHttpUri(String value) {
        try {
            URI uri = URI.create(value);
            return uri.isAbsolute()
                    && (uri.getScheme().equalsIgnoreCase("https") || uri.getScheme().equalsIgnoreCase("http"));
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private static String jobName(int jobId) {
        String northernRole = constants.game.ForgeExplorerRoles.nameOf(jobId);
        if (northernRole != null) return northernRole;
        Job job = Job.getById(jobId);
        if (job == null) {
            return "Unknown (" + jobId + ")";
        }
        String[] words = job.name().toLowerCase(Locale.ROOT).split("_");
        StringBuilder display = new StringBuilder();
        for (String word : words) {
            if (!display.isEmpty()) {
                display.append(' ');
            }
            display.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return display.toString();
    }

    private record CachedManifest(Path path, long lastModifiedMillis, PublicPatchManifest manifest) {
    }

    private record CachedClientDownload(
            Path path,
            long lastModifiedMillis,
            PublicClientDownload download
    ) {
    }
}
