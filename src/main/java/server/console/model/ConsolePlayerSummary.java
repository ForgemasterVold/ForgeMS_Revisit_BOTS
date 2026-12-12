package server.console.model;

public record ConsolePlayerSummary(
        int characterId,
        String name,
        int level,
        int jobId,
        String jobName,
        int world,
        int channel,
        int mapId,
        String mapName,
        int gmLevel
) {
    public boolean isStaff() {
        return gmLevel > 1;
    }

    @Override
    public String toString() {
        return isStaff() ? name + " (GM" + gmLevel + ")" : name;
    }
}
