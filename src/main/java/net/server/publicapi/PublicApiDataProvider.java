package net.server.publicapi;

import model.publicapi.PublicCharacterProfile;
import model.publicapi.PublicCharacterSummary;
import model.publicapi.PublicClientDownload;
import model.publicapi.PublicItemDropSource;
import model.publicapi.PublicPatchManifest;
import model.publicapi.PublicRankingEntry;
import model.publicapi.PublicServerStatus;

import java.util.List;
import java.util.Optional;

/** Public, read-only contract designed for the launcher, Herald, and future website. */
public interface PublicApiDataProvider {
    PublicServerStatus status();

    List<PublicRankingEntry> rankings(String type, int limit);

    Optional<PublicCharacterProfile> findCharacter(String characterName);

    List<PublicCharacterSummary> browseCharacters(String group, int limit);

    List<PublicItemDropSource> itemDropSources(int itemId);

    PublicPatchManifest patchManifest();

    PublicClientDownload clientDownload();
}
