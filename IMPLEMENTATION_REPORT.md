# ForgeMS Database-Driven Rankings — Implementation Report

## Repository and branch

- Repository: `ForgemasterVold/ForgeMSv-private`
- Base: private `main` at `fec53bc7714dc0f1ae3f50b2986cdf2727e0912a`
- Local feature branch: `feature/database-driven-rankings`
- No commit, push, pull request, or upstream Cosmic change was made.

## Implementation

The ranking backend returns structured `RankingEntry` records containing:

- `rank` (`int`)
- `characterId` (`int`)
- `characterName` (`String`)
- `value` (`long`)

Supported ranking types:

- Level: `characters.level` (`INT`)
- Rebirths: `characters.reborns` (`INT`)
- Mesos: `characters.meso` (`INT`)
- Fame: `characters.fame` (`INT`)
- Lifetime Gold Leaves earned: `characters.lifetimeGoldLeavesEarned` (`BIGINT`)

All values are read with JDBC `getLong`, returned as Java `long`, ordered descending, and assigned deterministic positions with character id as the tie breaker. Public results use Cosmic's existing `gm < 2` ranking convention and also reject invalid ids and null/blank character names. Null numeric values are treated as zero.

`RankingService` supports arbitrary nonnegative limits, including Top 5, Top 10, and Top 25. A zero limit or empty query returns an empty list. Negative limits are rejected.

## Lifetime Gold Leaf tracking

- Database location: `characters.lifetimeGoldLeavesEarned`
- SQL type: `BIGINT NOT NULL DEFAULT 0`
- Java field: `Character.lifetimeGoldLeavesEarned` (`long`)
- Migration: Liquibase extension `001-lifetime-gold-leaves-earned.xml`
- Existing-character migration: zero; no historical value is fabricated from current inventory.
- Persistence: `GoldLeafProgressDao.incrementLifetimeEarned` performs an atomic SQL increment in a transaction and returns the new lifetime total.
- Multi-leaf exchanges: the actual `leavesGenerated` amount is added, so a 20-leaf exchange adds 20.
- Failed/cancelled exchanges: zero and negative amounts are rejected and perform no update.

The clean private baseline contains no ForgeMS meso-to-Gold-Leaf exchange implementation or configured Gold Leaf item id. Therefore no exchange caller could be wired without inventing an exchange flow. The dedicated hook is:

```java
GoldLeafProgressService.getInstance()
        .recordSuccessfulExchange(character, leavesGenerated);
```

It is explicitly intended to be called only after the official exchange succeeds. No spending, trading, storage, inventory movement, item grant, drop/pickup, or transfer path calls this hook, so those actions cannot change lifetime earned.

## Calling the ranking service

Java command example:

```java
List<RankingEntry> topTen = RankingService.getInstance().getTopByLevel(10);

Optional<RankingEntry> playerRank = RankingService.getInstance()
        .getPlayerRank(characterId, RankingType.MESOS);
```

NPC script example:

```javascript
const RankingService = Java.type('service.RankingService');
const topGoldLeaves = RankingService.getInstance().getTop('gold leaves', 10);
```

Additional persistent numeric stats can be added by introducing a whitelisted `RankingType` enum value. Raw caller-supplied SQL identifiers are never accepted.

## Files modified

- `pom.xml`
- `src/main/java/client/Character.java`

## Files added

- `src/main/java/database/goldleaf/GoldLeafProgressDao.java`
- `src/main/java/database/ranking/RankingDao.java`
- `src/main/java/model/RankingEntry.java`
- `src/main/java/model/RankingType.java`
- `src/main/java/service/GoldLeafProgressService.java`
- `src/main/java/service/RankingService.java`
- `src/main/resources/db/extensions/001-lifetime-gold-leaves-earned.xml`
- `src/test/java/database/GoldLeafMigrationTest.java`
- `src/test/java/database/goldleaf/GoldLeafProgressDaoTest.java`
- `src/test/java/database/ranking/RankingDaoTest.java`
- `src/test/java/service/GoldLeafProgressServiceTest.java`
- `src/test/java/service/RankingServiceTest.java`

## Verification

- Focused database/service/migration tests: 17 passed.
- Complete clean Maven package: 1,903 tests passed; 0 failures, 0 errors, 0 skipped.
- Server artifact produced: `target/Cosmic.jar`.
- SQL tests verify descending order, deterministic ties, player-rank lookup, limits, empty sets, null values, missing characters, GM filtering, invalid-name filtering, resource closure, and values above `Integer.MAX_VALUE`.
- Migration test verifies existing characters receive zero and the new column is `BIGINT`.
- No live MySQL server was available; DAO behavior was executed against H2 in MySQL compatibility mode through Jdbi, and the migration was executed through Liquibase.

