package model.publicapi;

import java.util.Objects;

/** Player-safe server state exposed by the ForgeMS public API. */
public record PublicServerStatus(
        String state,
        boolean gameAvailable,
        int playersOnline,
        long uptimeSeconds,
        int effectiveExpRate,
        int effectiveMesoRate,
        boolean x2EventActive,
        String detail
) {
    public PublicServerStatus {
        state = Objects.requireNonNull(state);
        detail = detail == null ? "" : detail;
        playersOnline = Math.max(0, playersOnline);
        uptimeSeconds = Math.max(0, uptimeSeconds);
    }
}
