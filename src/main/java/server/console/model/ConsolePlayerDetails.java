package server.console.model;

public record ConsolePlayerDetails(
        int characterId,
        String name,
        int level,
        int jobId,
        String jobName,
        int channel,
        int mapId,
        String mapName,
        int mesos,
        long rebirths,
        String rebirthRank,
        int currentGoldLeaves,
        long lifetimeGoldLeaves,
        String goldLeafRank,
        int msiAmount,
        String beltProgressionStage,
        boolean autoRebirth,
        boolean autoGoldLeaf
) {
}
