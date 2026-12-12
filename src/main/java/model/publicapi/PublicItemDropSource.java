package model.publicapi;

/** Player-safe reverse drop lookup returned by the read-only ForgeMS API. */
public record PublicItemDropSource(
        int monsterId,
        String monsterName,
        boolean boss,
        int chance,
        int minimumQuantity,
        int maximumQuantity,
        int questId
) {
}
