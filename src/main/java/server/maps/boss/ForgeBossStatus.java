package server.maps.boss;

/** Immutable view of the permanent state owned by one channel/map pair. */
public record ForgeBossStatus(
        ForgeBossEncounter encounter,
        State state,
        long respawnAtMillis,
        long remainingMillis
) {
    public enum State {
        INITIALIZING,
        ALIVE,
        COOLDOWN,
        DISPOSED
    }
}
