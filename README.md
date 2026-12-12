# ForgeMS VS Tweaks

**A custom MapleStory v83 rebirth server built around growing stronger, farming with friends, and earning your next upgrade.**

ForgeMS combines a guided starter experience, Nordic class identities, repeatable rebirth progression, permanent FM training rooms, a Gold Leaf economy, modern cosmetics, and tools for hosted events. This branch brings together the server, bot integration, gameplay scripts, WZ XML data, and matching Kaentake client source.

**Current checkpoint:** December 12, 2026 · `ForgeMS_VS_Tweaks` · client release `2026.12.12-vs-tweaks`

[Release details](docs/releases/ForgeMS_VS_Tweaks/README.md) · [First-rebirth balance](docs/releases/ForgeMS_VS_Tweaks/FIRST_REBIRTH_BALANCE.md) · [Asset preparation and probes](tools/ForgeMS-VS-Tweaks/README.md) · [Native client source](client/Kaentake)

## The ForgeMS progression loop

1. Start in the custom hunting ground, finish Mai's snail hunt, and collect your Forgepass.
2. Meet Paul in the FM for your introduction, starter equipment, and supplies.
3. Advance through your class, farm the early FM rooms, and reach level 200.
4. Complete your first manual rebirth, then unlock AutoRB for later runs.
5. Build stats, earn Gold Leaves, upgrade equipment and belts, and progress into harder training rooms and bosses.
6. Join parties and GM events, collect cosmetics and damage skins, and keep building your character.

The first-rebirth balance target is **1–2 hours of good farming in FM 2–6**, with **1–2 Gold Leaves earned through efficient meso collection**. This is a tuning target, not a guaranteed completion time; class, route, kill speed, party sharing, buffs, and pickup efficiency matter.

## Rates and party EXP

| Reward | Base rate |
| --- | ---: |
| Monster EXP | 500× |
| Mesos | 250× |
| Normal monster drops | 3× |
| Boss drops | 5× |
| Quest EXP | Uses the player's EXP rate |

The **every-20-level bonuses remain enabled**. EXP, meso, and ordinary drop multipliers increase as the character levels, so the numbers above are the starting world rates. Boss drops use their separate rate. The configured 5× quest multiplier is disabled; quest EXP follows player EXP rates instead of receiving another 5× on top.

FM 2–6 has its own base EXP and meso tuning for Silver Slimes, Ghost Pirates, Dual Ghost Pirates, Skelegons, and Skelosaurus. These changes apply to those encounters in those rooms and preserve their ordinary rewards elsewhere. A Gold Leaf exchanges for **2,000,000,000 mesos**. See the [balance model and assumptions](docs/releases/ForgeMS_VS_Tweaks/FIRST_REBIRTH_BALANCE.md).

Party members on the same map can receive EXP **regardless of level or level difference**. A newly rebirthed level-1 player can gain EXP while farming with a level-160 friend. The existing weighted party split and alive checks still apply; this is not an equal-share system.

## Starter map, Mai, and Paul

New characters enter the ForgeMS starter hunting ground. Its snail population is increased to **34 green, 20 blue, and 20 red snails**. Starter-map monsters do not drop equipment or scrolls.

Mai has a quest bulb and asks for:

- **20 kills of each snail:** green, blue, and red.
- **15 of each matching shell** for the turn-in.

The return menu keeps the single **turn in and go to FM** option. Successful completion consumes the required shells and provides the Forgepass for the arrival flow.

Paul introduces progression, the training rooms, Gold Leaf conversion, AutoRB, AutoGL, and FM services. His one-time starter bundle includes:

| Reward | Amount or stats |
| --- | --- |
| Class-family equipment | Includes Maple weapon choices through the level-64 tier |
| Mark of the Beta | +15 STR, DEX, INT, and LUK |
| Male or female sauna robe | +10 STR, DEX, INT, and LUK |
| Gloves | Included with the equipment bundle |
| Power Elixirs | 25 |
| Onyx Apples | 5 |
| Matching 10% glove scrolls | 7 |

Selecting the mage bundle gives **Magic Attack glove scrolls**, including when the character has not yet advanced into a mage job. Actual mage jobs also receive the magic version. Physical bundles use Weapon Attack scrolls. Inventory checks and a saved claim marker prevent partial or repeated starter rewards.

## Jobs, rebirths, and movement

### Nordic Explorer identities

Explorer names appear in the server's display text, native stat labels, and skill-book titles. Numeric job IDs and their underlying skill trees remain compatible with v83.

| Path | First job | Second job | Third job | Fourth job |
| --- | --- | --- | --- | --- |
| Sword / axe | Viking | Raider | Huscarl | Einherjar |
| Shield | Viking | Shieldbearer | Thane | Oathsworn |
| Spear / polearm | Viking | Spearhand | Drakeguard | Berserker |
| Fire / poison | Seer | Ember Seer | Flameweaver | **Chaos Seiðmaðr** — 212 |
| Ice / lightning | Seer | Frost Seer | Stormweaver | **Storm Seiðmaðr** — 222 |
| Holy | Seer | Runekeeper | Gothi | High Gothi |
| Bow | Tracker | Huntsman | Wildwarden | Ullr's Chosen |
| Crossbow | Tracker | Bolt Scout | Eagle Eye | **Oathpiercer** — 322 |
| Claw | Shadowborn | Nightstalker | Ravenwalker | Ravenlord |
| Dagger | Shadowborn | Outrider | Reaver | Nightsworn |
| Knuckle | Seafarer | Wavefighter | Stormreaver | Stormfist |
| Gun | Seafarer | Harpooner | Sea Reaver | Sea Jarl |

The Explorer beginner is **Wanderer**. Aran and Knights of Cygnus remain included; removing KoC or adding a new custom KoC fourth job is not part of this release.

### Character progression

- `@job` / `@jobadv` handles advancement through the supported job paths. Explorer advancement gates are 10 / 30 / 70 / 120.
- Eligible skills from the character's actual job tree are automatically maximized on creation and job changes. Unrelated hidden, PQ, and GM skills are excluded for normal players.
- The current rebirth target is level **200**, returning the character to level **1** while retaining accumulated stats.
- `@rb` performs the standard rebirth; `@rba` and `@rbk` select the Aran or Cygnus starting family.
- Rebirth counts are persisted. Your **first rebirth must be manual** before `@autorb` can be enabled.
- `@getrb` / `@rebirths` shows rebirth progress.

### Universal Flash Jump

ForgeMS includes cross-job Flash Jump with matching client support for repeated airborne casts.

```text
@flashjump CTRL
@flashjump X
@flashjump C replace
```

`CTRL` binds normal Jump on the ground and repeated airborne Flash Jump through the patched client. Separate skill-key choices include X, C, V, and SPACE; existing bindings require an explicit `replace`.

## FM training rooms and bosses

Permanent floor populations use fixed mob assignments, positions, and footholds. Cleared floors respawn after a randomized **15–35 second** delay, with duplicate-timer protection and cleanup when maps are disposed.

| Area | Intended progression | Encounters / tuning |
| --- | --- | --- |
| FM 1 | Entry training | Snails, mushrooms/slimes, and Mano |
| FM 2–3 | First-rebirth farming | Silver Slimes |
| FM 4 | First-rebirth farming | Ghost Pirates and Dual Ghost Pirates |
| FM 5–6 | First-rebirth farming | Skelegons and Skelosaurus |
| Ludi FM 7–12 | Around 75+ rebirths | At least 100 million HP or native HP ×10; damage ×2 |
| Perion FM 13–17 | Around 150+ rebirths | At least 1 billion HP or native HP ×100; damage ×4 |
| Natalie's summons | Around 200+ rebirths | At least 10 billion HP or native HP ×25; damage ×6 |

These are recommended tiers, not rebirth entry gates. Perion's middle-floor mobs use the actual second floor instead of the entrance ledge.

**Natalie** provides the FM boss-summon menu, sorted from easier to harder using native HP, attack, level, and name. Existing boss selection IDs are preserved. Dedicated boss encounter controllers also manage configured arenas, monster deaths, cooldown/respawn state, and map cleanup.

Monster loot in FM rooms is restricted to **mesos and HP/MP potions**, keeping scrolls, equipment, books, and premium-item clutter out of the training loop. The starter map has its own equipment/scroll restriction. A configurable world drop policy separately filters crafting materials and skill/mastery books while retaining eligible ordinary loot, quest drops, and allowlisted progression items.

## Economy, equipment, and retention

### Gold Leaves and NX

- `@gl` exchanges **2 billion mesos for one Golden Maple Leaf**.
- `@autogl` attempts conversion when the meso wallet reaches its cap; ETC inventory space is still required.
- Lifetime Gold Leaves earned are tracked separately from the current wallet and feed progression rankings.
- `@nx` awards **1,337 NX Credit**, up to **five claims per rolling two-hour window**.
- Level milestones award **999 NX every 20 levels**, with a persisted ledger keyed to character, rebirth, and milestone to prevent duplicate claims.

### Equipment progression

**AIO and class shops:** Fredrick on the upper FM platform provides common equipment, class equipment, accessories, weapons, and scroll access through the shop router. `@aio` / `@aioshop` opens the AIO flow. Olaf's Quick Shop is a separate service through `@shop`, `@qshop`, or `@quickshop`.

**Scrolling:** the scroll shop includes the 93 original v83 scrolls with a 10% success value. The current server configuration makes eligible normal scrolling succeed at 100%; equipment compatibility and upgrade-slot rules still matter. The client also includes extended scroll-count display support. Staff have a separate item/scroll forge.

**Belts:** sequential rebirth milestones are **15, 50, 125, 250, 500, 1,000, 2,000, 3,000, 4,000, and 5,000 RB**. Later exchanges require the previous belt; unequip it before upgrading.

**MSI:** the current non-NX exchange requires **32,767 in each base stat**, transfers the stats into eligible selected equipment, and resets the character's base stats to 4. A later NX MSI progression stage is not implemented by this release.

### Daily check-in

The native client has a **28-day check-in window**, available from **level 10**, with a server-controlled **24-hour cooldown**, saved claim state, and login popup when a reward is available. Commands: `@daily` / `@checkin`.

The current reward table is deliberately a **1-meso test reward per day** with placeholder potion icons. Final daily economy rewards have not been set. Full-wallet feedback points players to `@gl` / `@autogl`; exactly one meso of free space is enough to claim. Failed persistence restores the claim and reward before AutoGL conversion can occur.

### Guilds and party quests

- Solo guild creation, free emblem/border changes, and paid capacity upgrades are supported. Current creation cost is 15,000 mesos; capacity can grow to 100 members.
- Opted-in PQ instances snapshot party damage to raise monster/boss HP for rebirth characters, never lowering it below the original HP. Damage, EXP, and rewards are not changed by that HP budget. Settings live in [`config/forge-pq-balance.properties`](config/forge-pq-balance.properties).

## Cosmetics, damage skins, and IOC rewards

### Vicious — IOC event test shop

**Vicious is in the main FM.** Staff rank 2+ can use his dialogue or `!iocshop` to open a paginated, categorized catalog. Every test item costs **1,000 mesos**.

| Category | Available items |
| --- | ---: |
| Pets | 680 |
| NX weapons | 472 |
| Base weapons | 991 |
| Hats | 2,647 |
| **Total** | **4,790** |

The GMS v200 donor catalog is filtered to assets the current v83 client can use. Unsupported weapon families, render layers, behaviors, and pet IDs are excluded; newer pet tag/balloon and vacuum-style behavior is normalized to supported forms. Pet purchases create proper pet records, and purchases validate staff access, catalog membership, funds, and inventory space.

This is a **staff test catalog**, not a finished public IOC-currency exchange. IOC event rewards are GM-managed. Damage skins can be granted directly to a winner; players do not need to redeem a coupon.

### Shanks — chairs, mounts, and saddles

Shanks's separate FM test shop contains **1,401 chairs, 524 mounts, and 21 saddles**, organized into categories/pages at 1,000 mesos each. Compatible imported assets, name strings, mount mappings, and saddle purchase support are included in the source/data work.

### Damage skins and NX trading

The damage-skin catalog contains **641 skins**, with normal and critical digit assets and persisted ownership/selection.

```text
!damageskin test <id>
!damageskin grant <character> <id>
@damageskin <owned-id>
```

Staff can test a skin or award it directly; players choose an owned skin or return to the default.

Ordinary **NX equipment and inactive pets are tradeable**. Equipped, locked, bound, quest, and summoned-pet restrictions remain. Pet names are constrained to the legacy client/record length.

## Matching ForgeMS client

The Windows v83 client includes:

- An **extension of the original stat-detail UI**, widened to **360×275**, with matching rows for critical rate, critical damage, magic minimum, and magic maximum.
- Full damage-range values that fit the wider window, with support beyond original 32-bit display limits and guarded wide-damage handling.
- Claw/bow passive critical values resolved with the correct native attack type, including the supported thief/archer family skills.
- Nordic class names in native stat artwork, skill-book titles, and display strings.
- The 28-day daily check-in window and damage-skin packet/render hooks.
- Universal Flash Jump, class-progression integration, and extended scroll-count display patches.

Use the **matching client DLL and WZ set together**. Server XML data alone does not update the game's artwork, item animations, or windows. Packed client WZ files and the deployed DLL are distributed through the client release/launcher workflow; this branch retains native source, WZ XML, generators, and catalog inputs rather than storing the large release binaries.

## Player commands and FM services

| Purpose | Commands / access |
| --- | --- |
| Help | `@help`, `@commands` |
| Jobs | `@job`, `@jobadv` |
| Rebirth | `@rb`, `@rba`, `@rbk`, `@autorb`, `@getrb` |
| Currency | `@gl`, `@autogl`, `@nx` |
| Daily / skins | `@daily`, `@checkin`, `@damageskin <id>` |
| AIO / Quick Shop | `@aio`, `@aioshop` / `@shop`, `@qshop` |
| Equipment | `@common`, `@scrolls`, `@warrior`, `@mage`, `@thief`, `@bow`, `@pirate`, `@aran`, `@accessory`, `@weapons` |
| Travel | `@go`, `@taxi`; dedicated boss-warps such as `@zak`, `@ht`, `@pap`, `@pianus` |
| Utilities | `@buff`, `@buffp`, `@storage`, `@style`, `@belt`, `@msi`, `@chalk`, `@unstuck` |
| Drop lookup | `@whodrops`, `@drops`, `@whatdropsfrom` |
| Hosted events | `@joinevent`, `@leaveevent` |

The main FM groups Paul, Taxi, Job Advancement, Belt/MSI exchanges, Fredrick, Olaf, Style Changer, Storage, Shanks, and Vicious. NPC and command entry points share the underlying services where applicable.

## Bots and population controls

The bot integration includes social and training roles, regional field selection, party recruitment, managed progression, equipment purchasing, Gold Leaf conversion, and belt progression through ForgeMS services.

The current population plan has **74 slots**: two FM social bots, one training bot for each of FM 1–6, and three bots across each of 22 town/regional hubs. Population is serialized in **World 0 / Channel 1**. Fill operations avoid duplicating existing slots; respawn operations recover managed bots in place and skip partied/busy bots.

Training-room policies limit bot crowding. Managed bots do not freely enter Natalie's arenas, and other managed boss-room entry requires the supported human-led party flow. Direct party invitations no longer rely on random dialogue declines, while normal eligibility and party-capacity checks remain.

Existing GM rank-4 bot commands include `!bot`, `!move`, and `!fmbot`. The newer `ForgeBotPopulationCommands` implementation contains status/fill/recovery controls, but its `!bots` aliases still need registration in the current command router before they can be advertised as available commands.

**Automatic bot startup is disabled in the checked-in configuration** (`SPAWN_BOTS_ON_STARTUP: false`). Enabling it invokes the managed population service after startup. Bot population/progression still needs its own gameplay and economy testing; session recovery is not a claim of fully persistent autonomous characters across restarts.

## Staff, events, and player-facing services

The integrated Admin Console provides dashboard, player actions, chat observation, item forge, events, bosses, maps, moderation, and administrative/winner/exchange logs. GM commands include event registration controls, participant travel/exit, staff assistance, FM reset/recovery, and direct cosmetic grants.

Hosted-event rules are stored in [`config/event-rules.json`](config/event-rules.json), including GM-run formats such as scavenger hunts, trivia, and X/O. Reward choices and placements follow those configured rules and the hosting GM; listing a format is not a claim that every event is fully automated.

The GET-only public API supplies status, base/event rates, player counts, public rankings/appearance data, patch metadata, and client-download metadata for the Player Hub and related applications. Local status is normally available at `http://127.0.0.1:8486/status`. The remote Admin API is separate and **disabled by default**. See the [public API deployment guide](docs/forgems-public-api.md).

## Build and run

### Server

Requirements: **Java 21**, **MySQL 8-compatible database**, and the included Maven wrapper. Run from the repository root so scripts, configuration, bot assets, and WZ XML resolve correctly.

1. Prepare a database using the project's database/schema resources and the migrations under [`src/main/resources/db`](src/main/resources/db).
2. Configure local `DB_URL`, `DB_USER`, and `DB_PASS` in `config.yaml`. The branch deliberately omits the local password.
3. Build the server:

   ```powershell
   .\mvnw.cmd -DskipTests package
   ```

4. Launch the packaged server from the project root:

   ```powershell
   java -Xmx2g "-Dwz-path=wz" -cp "target/*" net.server.Server
   ```

The default development login endpoint is `127.0.0.1:8484`. Configure database/network settings for the environment before connecting the matching client. Existing deployments should preserve database and release backups before applying migrations or replacing client files.

### Native client

Requirements: **Windows**, **MSVC C++ build tools**, **CMake**, **Python 3**, and the compatible v83 client files. Build the injector for **Win32/x86**:

```powershell
cmake -S client/Kaentake -B build/client -G "Visual Studio 17 2022" -A Win32
cmake --build build/client --config Release --target injector
```

The resulting `Kaentake.dll` must be paired with the release's matching WZ files. The asset generators additionally require **.NET 10 Windows** and **MapleLib**; their development paths and inputs are documented in [`tools/ForgeMS-VS-Tweaks`](tools/ForgeMS-VS-Tweaks/README.md).

### Repository layout

| Path | Contents |
| --- | --- |
| `src/main/java` | Server, services, progression, administration, and bots |
| `src/main/resources/db` | Schema and migration resources |
| `scripts` | NPC, event, portal, and quest scripts |
| `wz` | Server-side XML game data |
| `config` | Event rules, PQ balance, patch/download metadata |
| `client/Kaentake` | Matching native client source and dependencies |
| `tools/ForgeMS-VS-Tweaks` | Asset generators, inputs, and regression probes |
| `docs/releases/ForgeMS_VS_Tweaks` | Release notes, balance assumptions, and verification evidence |

## Validation and remaining playtests

The current checkpoint passed:

- Full Java source compilation and regression probes for starter rewards, training rooms, NPC routes, IOC purchases, NX trade guards, daily-claim boundaries, and party EXP across large level gaps.
- Packed-image checks and icon decoding for all **4,790 IOC catalog entries**.
- An isolated native client test loading **641 damage skins**, decoding representative normal/critical digits, rendering large stat values, reopening the stats window five times, and opening/closing daily check-in.
- A live audit across **eight channels, 136 training-map instances, and 7,576 training mobs**, including Vicious and the active rate settings.

Authenticated combat, complete fresh-character routes, actual farming time/GL earnings, item animations and pet behavior across the catalog, bot behavior, and longer-session retention remain gameplay tests. Final daily rewards and the public IOC exchange economy remain balancing work. The current release is ready for those tests; the measured results should drive the next tuning pass.

## Licensing

See [LICENSE](LICENSE). Existing source copyright headers and third-party dependency notices remain in their respective files.
