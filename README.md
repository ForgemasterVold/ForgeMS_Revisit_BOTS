# Cosmic
Cosmic is a server emulator for Global MapleStory (GMS) version 83.

## Introduction

Cosmic launched on March 2021. It is based on code from a long line of server emulators spanning over a decade - starting with OdinMS (2008) and ending with HeavenMS (2019).

This is mainly a Java based project, but there are also a bunch of scripts written in JavaScript.

Head developer and maintainer: __Ponk__.\
Contributors: a lot of people over the years, and hopefully more to come. Big thanks to everyone who has contributed so far!

# ForgeMS Clean Baseline + Rebuild Status

## Baseline / Stability
- [x] Clean Cosmic server/fork
- [x] Clean Cosmic SQL
- [x] No Mapleroot / old source wholesale during baseline
- [x] Hedi 4GB reproduced the ~2-minute disconnect on clean Cosmic
- [x] Kaentake did **not** reproduce the ~2-minute disconnect
- [x] Kaentake is the active playable client baseline
- [ ] Complete the 1-hour continuous-session stability gate before external testers

**Baseline conclusion**

```text
Clean Cosmic + Hedi 4GB  -> FAIL / timed reset
Clean Cosmic + Kaentake -> STABLE
```

## Rebuild Rule
> **Copy features, not old files wholesale.**

Reimplement ForgeMS functionality into clean Cosmic one isolated system at a time, compiling/testing after each change.

## Player Commands / QoL

### Job Advancement
- [x] `@job`
- [x] `@jobadv`
- [x] Explorer: choose 1st job
- [x] Explorer: choose 2nd-job branch
- [x] Explorer: auto 3rd/4th job along established branch
- [x] Level gates: 10 / 30 / 70 / 120
- [x] Uses normal `changeJob(...)`
- [ ] Confirm/finish Aran linear advancement
- [ ] Check Cygnus Knight behavior

### Rebirth
- [x] `@rb`
- [x] `@rebirth`
- [x] `@reborn`
- [x] `@autorb`
- [x] `@autorebirth`
- [x] `@autoreborn`
- [x] `@getrb`
- [x] `@checkrb`
- [x] `@rebirths`
- [x] First rebirth must be manual before Auto RB can be enabled
- [x] Auto RB toggle works at any level after first manual RB
- [x] Auto RB level-up trigger wired to configured level
- [x] Rebirth resets to Beginner
- [ ] Full DB persistence for `reborns` / `autorebirth`

### Auto-Max Skills
- [x] Added `SkillFactory.getAllSkills()`
- [x] Added ForgeMS current-job-tree skill helpers
- [x] Max skills on character creation
- [x] Max skills on every `changeJob(...)`
- [x] Beginner / Noblesse / Legend family support
- [x] Skills hold through job changes and rebirth
- [ ] Add/test `@maxskill` fallback if still desired

### Other Commands
- [x] `@go`
- [x] `@taxi`
- [x] `@buff`
- [x] `@buffp`
- [x] `@chalk`
- [ ] Refine `@whodrops` / `@drops` to show useful results + locations, or compare with Rire Monster Book who-drops

## Shops

### Quick Shop
- [x] Shop ID `9201060`
- [x] Olaf `1002101`
- [x] `@qshop`
- [x] `@quickshop`
- [x] Removed DC-causing entries `2083000` / `2084000`
- [x] Opens and works cleanly

### Common Equipment Shop
- [x] Shop ID `9201300`
- [x] Fredrick `9030000`
- [x] `@common`
- [x] `@commonequips`
- [x] Base common equipment imported
- [x] Level-0 weapon data pulled from actual v83 XML
- [x] Lord Pirate hat progression added
- [ ] Cleanup/reorder pass
  - Lord Pirate hats appear at top instead of intended bottom
  - some weapons were removed that should remain
  - some unwanted weapons remain

### Scroll Shop
- [x] Shop ID `9201400`
- [x] Fredrick `9030000`
- [x] `@scroll`
- [x] `@scrolls`
- [x] `@scrollshop`
- [x] All 93 actual v83 `success = 10` scrolls imported
- [x] `USE_100_PERCENT_SCROLL_SUCCESS` added
- [x] Success override implemented in `ItemInformationProvider.scrollEquipWithId(...)`
- [x] 10% scrolls now land 100% server-side
- [x] Vanilla upgrade-slot counts retained

### Planned AIO / Class Shops
- [ ] `@aioshop` master router
- [ ] Accessories: earrings / eye / face / capes
- [ ] Maple / Anniversary weapons
- [ ] Warrior + `@warrior`
- [ ] Mage + `@mage`
- [ ] Thief + `@thief`
- [ ] Bowman + `@bowman`
- [ ] Pirate + `@pirate`
- [ ] Aran + `@aran`

**Shop architecture**
```text
Separate shop IDs
Shared visual NPC where useful
Direct commands open category/class shops
@aioshop routes to the same shop IDs
```

## NPC / Progression Systems Still To Restore
- [ ] Boss Warper — fix textbox
- [ ] Boss Spawner — fix spawn position
- [ ] Stylist — test/fix hairs
- [ ] Belt
- [ ] MSI
- [ ] KPQ
- [ ] LPQ
- [ ] Free-entry/spawn QoL for Zakum, Pianus, Papulatus, Balrog, Crimson Balrog, Horntail
- [ ] Zakum/Papulatus still require their summon items

## Weekend X Tasks

### Persistent FM Training Grounds
- FM Rooms 1–3 first
- fixed mob IDs / counts / positions
- bosses supported
- respawn only when hostile monster count reaches 0
- random 15–35 second delay
- re-check before spawn
- duplicate timer protection
- YAML enable + min/max delay
- minimal `MapleMap.java` hook

Current target:
- FM1: Snails / Slimes + Mano / Slime King
- FM2: Octos / Boars + Faust
- FM3: Silver Slimes

### Notification Cleanup
Trace and make configurable:
- AP guidance popup
- level-based PQ unlock popups
- standard Maple light-bulb quest notifier

Suggested config:
```yaml
USE_AP_GUIDANCE_POPUP: false
USE_PQ_UNLOCK_POPUPS: false
USE_STANDARD_LIGHTBULB_QUESTS: false
```

Do not remove the underlying AP/PQ/quest systems.

### Light Bulb Status Investigation
Investigate repurposing the bulb into ForgeMS player/party status:
- name / level / job
- rebirth count
- Auto RB state
- STR / DEX / INT / LUK
- HP / MP
- map/channel
- party member name / level / job / RB count

### Character DB Persistence
Cleanly migrate ForgeMS character fields into Cosmic load/save behavior:
- reborns
- autorebirth
- future ForgeMS character fields

## Later MDev Implementations
- [ ] client-side crit reads to other player clients
- [ ] color prism
- [ ] Wisteria effects/UI
- [ ] item ID in equipment details
- [ ] Lynx dynamic keyboard
- [ ] expanded chat history
- [ ] secondary stat uncapped

## Deferred Aran Reskin
```text
Ward
Wanderer
Runeborn
Storm Touched
Rune Speaker
```

## Immediate Next
1. Verify Auto RB across repeated rebirth cycles.
2. Clean/reorder Common shop.
3. Build Accessories + Maple/Anniversary + class shops.
4. Restore Boss Warper / Boss Spawner / Stylist.
5. Restore KPQ / LPQ + boss-entry QoL.
6. X: FM persistent training rooms.
7. X: notification cleanup + light-bulb investigation.
8. X: rebirth/autorb DB persistence.
9. Continue toward 1-hour Kaentake stability gate.

## Current Playable Baseline
```text
Clean Cosmic                  ✅
Clean SQL                     ✅
Kaentake client               ✅
~2-minute disconnect          ✅ Not reproduced on Kaentake
Job advancement               ✅
Manual rebirth                ✅
Auto RB toggle                ✅
Auto RB Lv200 trigger         ✅
Rebirth count commands        ✅
Auto-max skills               ✅
Quick Shop                    ✅
Common Shop                   ✅ Working; cleanup needed
Scroll Shop                   ✅
10% scrolls                   ✅ 100% success
FM permanent training rooms   ⏳ X task
Notification cleanup          ⏳ X task
Full character DB migration   ⏳ X task
1-hour stability gate         ⏳ Pending
```
