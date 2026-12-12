# First-rebirth target — deployed, December 12, 2026

Owner explicitly chose **keep USE_ADD_RATES_BY_LEVEL enabled and balance around it** after verifying this is a custom Cosmic feature rather than vanilla GMS v83. A previous pending script to disable this flag was rejected and never created or ran. Both live and staged config retain `true`.

Live world baseline was already applied without restart: 500x EXP, 250x mesos, 3x ordinary drop, 5x boss drop. This baseline continues to receive Cosmic's level bonuses. EXP is 44,500x at level 180 and 72,000x at level 200. The local arrays multiply mesos and item-drop probability as well.

## FM 2–6 reward policy

| Mob | Base EXP | Base meso range (exclusive upper) | Kills to 200 | Minutes at 1,200 kills/hour | GL at full pickup |
|---|---:|---:|---:|---:|---:|
| Silver Slime | 500 | 100–180 | 2,044 | 102.2 | 1.580 |
| Ghost Pirate | 550 | 110–200 | 1,859 | 93.0 | 1.591 |
| Dual Ghost Pirate | 600 | 120–220 | 1,705 | 85.3 | 1.601 |
| Skelegon | 700 | 140–250 | 1,461 | 73.1 | 1.574 |
| Skelosaurus | 750 | 150–270 | 1,364 | 68.2 | 1.583 |

Amounts are before world rates, level bonuses, and personal modifiers. Gold Leaf conversion costs 2 billion mesos. Earnings assume every bag is collected and no purchases. Time assumes solo farming, no EXP buffs, coupons, or events; each row models farming one species from level 1. Actual mixed-room routes, kill speed, class, party share, missed bags, and buffs change the result. This is a starting calibration and **not a fresh-character playtest**. At 900–1,500 kills/hour, the Silver Slime estimate spans about 136–82 minutes; room counters must establish actual kill speed before claiming the time target is met.

`ForgeFirstRebirthBalance` only affects the five listed species in map IDs 910000002–910000006. Per-instance EXP is applied through existing `ForgeRebirthAreaBalance.apply`, preserving each factory monster's original stats elsewhere. `MapleMap` substitutes only the base meso range for those encounters, retaining the ordinary bag chance, Meso Up, world/personal rates, pickup, and party behavior. Higher rebirth rooms, HP, damage, and global mob records are unchanged by this policy.

## Verification and activation

All staged Java sources compile against current Cosmic.jar. `FirstRebirthBalanceProbe` passes 42,382 checks using actual server EXP/rate tables, including native-stat isolation, maps outside the target area, expected earnings, and candidate kill counts. See `first-rebirth-probe.log` and `first-rebirth-model.json`.

The owner authorized deployment and a restart after the balance pass. This policy is now deployed with the matching IOC/UI update, backed-up server and client files, and refreshed launcher manifests. The restarted server passed its live audit across eight channels and 136 training maps. Rates remain 500/250/3/5 with level bonuses enabled; authenticated farming tests are still required to measure timing.
