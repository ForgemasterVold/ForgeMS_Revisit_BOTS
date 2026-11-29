# ForgeMS FM / SQL expansion audit

## Map work

- FM3 now uses the same permanent Silver Slime definition as FM2: 60 total,
  split 20/20/20 across the bottom, middle, and top groups.
- Hrothgar remains auto-installed only in FM18-FM22, but the spawn service now
  accepts any loaded map that already contains the client-backed NPC asset
  `1012103`. The spawn foothold, Y, and horizontal bounds are derived from that
  map's current foothold below the NPC. Existing one-boss-per-map detection is
  unchanged. Because v83 identifies this same asset as Natalie, the script
  preserves Natalie's original hair-salon flow on her canonical Henesys map
  (`100000104`) and dispatches to Hrothgar everywhere else the asset is
  deliberately placed.
- `MapFactory` reads WZ and `plife` NPC coordinates directly; there is no
  global Y conversion or foothold snap in the current parser. No authoritative
  clean-v83 map delta was available in the current tree, so no original-world
  NPC coordinates were guessed or mass-rewritten. Custom ForgeMS FM placements
  were left untouched. A canonical map/NPC donor can be compared in a later
  data-only pass if a specific displaced NPC list is supplied.

## Drop work

`153-forgems-drop-rework.sql` removes only the five custom global rows from
`151-global-drop-data.sql` (NX cards, Maple Leaf, Chaos Scroll, and White
Scroll). The generated v83 per-monster table remains intact, including quest,
ETC, equipment, weapon, consumable, and monster-specific drops. No Gold Leaf,
MSI, GM, or premium item was added to global drops.

The existing `ForgeMobDropPolicy` remains the runtime gate for effective mob
drops: quest-linked entries are preserved, equipment and equipment scrolls are
allowed, useful base potions/food are allowed, and skill/mastery books plus
configured crafting-material ranges are suppressed. This migration does not
rewrite the authoritative v83 per-monster rows.

## Shop IDs and generated counts

The repeatable `tools/generate-forgems-shops.ps1` reads the current WZ XML,
filters non-cash/localized equipment, classifies `reqJob`, and emits the
transactional `154-forgems-shop-expansion.sql` migration.

| Category | Shop ID | Items |
| --- | ---: | ---: |
| Scrolls (10%/60%, Chaos, White) | 9201400 | 219 |
| Common Equipment (`@common`) | 9201300 | 296 |
| Warrior armor/equipment | 9901001 | 595 |
| Thief armor/equipment | 9901002 | 610 |
| Bowman armor/equipment | 9901003 | 551 |
| Mage armor/equipment | 9901004 | 557 |
| Pirate armor/equipment | 9901005 | 340 |
| Aran armor/equipment | 9901006 | 268 |
| All Weapons | 9901007 | 996 |
| Accessories (eye/face/earring/pendant/cape) | 9901008 | 237 |

Class shops intentionally exclude weapons; the complete weapon catalog is
isolated in `9901007`. Belts (`113xxxx`) and medals (`114xxxx`) are excluded
from `9901008`. Equipment prices use current WZ prices with a 1,000-meso
minimum; zero-price entries use a required-level fallback. Scrolls use the
documented provisional prices in the generated-file header.

## Fredrick

`scripts/npc/9030000.js` preserves hired-merchant retrieval and otherwise
routes the menu beginning with “Choose your forge.” to the SQL shop IDs above.
There is no item catalog in the script. `@scrollshop`/`@scrolls` now resolve to
the populated `9201400` shop and `@common`/`@commonequips` resolve to
`9201300`.

## Verification

- Focused FM3/Hrothgar/WZ tests: PASS.
- `ForgeShopExpansionSqlTest`: PASS (transaction structure, positive prices,
  unique item/position rows, scroll coverage, belt/medal exclusion, and
  Fredrick routing).
- Full Maven test suite: 2,045 tests executed; 2,044 pass and 1 unrelated
  pre-existing failure remains in `server.life.MobSkillFactoryTest` (its
  non-existing-skill exception assertion currently does not throw).
- Maven compile: PASS.
- Physical FM3 gameplay and arbitrary-map Hrothgar interaction still require
  a live server/client test; no physical test is claimed here.
