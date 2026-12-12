package model.publicapi;

import java.util.List;

/** SHA-256 patch contract shared by the launcher and future ForgeMS tools. */
public record PublicPatchManifest(
        String version,
        String baseUrl,
        List<FileEntry> files
) {
    public PublicPatchManifest {
        version = version == null ? "" : version;
        baseUrl = baseUrl == null ? "" : baseUrl;
        files = List.copyOf(files == null ? List.of() : files);
    }

    public record FileEntry(
            String path,
            String url,
            long size,
            String sha256,
            boolean required
    ) {
        public FileEntry {
            path = path == null ? "" : path;
            url = url == null ? "" : url;
            sha256 = sha256 == null ? "" : sha256;
        }
    }
}
