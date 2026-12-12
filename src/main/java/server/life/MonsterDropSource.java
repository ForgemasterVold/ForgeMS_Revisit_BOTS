package server.life;

/** A mob-specific source for an item in the authoritative ForgeMS drop table. */
public record MonsterDropSource(
        int monsterId,
        String monsterName,
        boolean boss,
        int chance,
        int minimumQuantity,
        int maximumQuantity,
        short questId
) {
}
