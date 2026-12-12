package model.publicapi;

/** Player-safe metadata for the ForgeMS full-client download. */
public record PublicClientDownload(
        String name,
        String version,
        long sizeBytes,
        String downloadUrl,
        String sha256,
        String releaseDate,
        String notes,
        String minimumLauncherVersion,
        String archiveFormat,
        String browserFallbackUrl
) {
    public PublicClientDownload {
        name = clean(name);
        version = clean(version);
        downloadUrl = clean(downloadUrl);
        sha256 = clean(sha256);
        releaseDate = clean(releaseDate);
        notes = clean(notes);
        minimumLauncherVersion = clean(minimumLauncherVersion);
        archiveFormat = clean(archiveFormat);
        browserFallbackUrl = clean(browserFallbackUrl);
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }
}
