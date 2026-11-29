# ForgeMS Revisited — Bot Implementation

Commit: `ForgeMS_Revisited_Bot_Implementation`

This checkpoint combines the uploaded ForgeMS source with the map-controller
repair, town/field bot startup, and party-invite changes.

The commit was created locally. Its GitHub push failed due to missing Git
authentication.

## Implemented

### ForgeMS map integration

- Restored boss and permanent training-room controller installation.
- Controllers start when configured shared maps finish loading.
- Boss controllers receive monster-death notifications.
- Controller timers are disposed during map cleanup.
- Boss status returns Optional<ForgeBossStatus> instead of a null ScopedValue.
- Suppressed duplicate native spawns owned by the configured controllers.
- Preserved the existing SoloMapling map-entry event integration.
- Restored the missing 1,000-meso RPS entry-cost constant.

### Town and field population

- Bot startup is optional.
- Requests up to 66 bots across 22 town/regional hubs.
- One social bot and two training bots per hub.
- Population runs on World 0, Channel 1.
- Creation jobs run serially, with three seconds between jobs.
- Training bots discover nearby, level-appropriate mob maps.
- Expanded eligible regions beyond SoloMapling's original region restrictions.
- Dedicated ForgeMS boss arenas are excluded from autonomous grind selection.
- No automatic FM merchant, casino, or massive legacy startup waves.
- FM training rooms are not bot population targets.

Regional hubs include Lith Harbor, Henesys, Ellinia, Perion, Kerning City,
Sleepywood, Nautilus, Orbis, El Nath, Ludibrium, Omega Sector, Korean Folk Town,
Aquarium, Leafre, Mu Lung, Herb Town, Ariant, Magatia, Mushroom Shrine, Showa,
Singapore, and New Leaf City.

This is sparse regional coverage—not a bot on every mob map.

### Party invitations

- Removed random dialogue-based party declines.
- Removed decline cooldown and global follower-count denial from party asks.
- Direct invitations no longer require talking to the bot first.
- Added a delayed acceptance attempt for types that do not normally poll invites.
- Serialized acceptance attempts per bot.
- Normal party-size, eligibility, expiry, and existing-party checks still apply.

Acceptance is attempted, not guaranteed. Joining a party does not guarantee that
every special bot type switches to follower behavior.

## Configuration

Rebuild the patched source before enabling startup.

Under the existing `server:` section in local `config.yaml`, add:

```yaml
    SPAWN_BOTS_ON_STARTUP: true
```

Match neighboring indentation. Do not add a second `server:` section.

Restart and allow several minutes for population.

Run from the project root because bot assets currently use source-relative paths.
The merged generator requires template character ID 2 and compatible WZ data.

If database timeouts recur, set the flag to false and restart. Investigate the
first error rather than increasing the Hikari pool size blindly.

## Validation

- Server launch and active FM training rooms were confirmed by Casey after the
  controller repair.
- Boss commands remained available.
- Eleven isolated boss controller/encounter tests passed.
- Two field-region inclusion/exclusion tests passed.
- Full project compilation was not completed in the assistant environment.
- The party-invite patch has not been build/live-tested.
- Full boss death/cooldown/respawn behavior remains unconfirmed.

## Known Issues

- Original SoloMapling environment startup exhausted the database connection pool
  during artificial FM merchant creation.
- The replacement startup avoids that path; the underlying merchant database
  problem is not considered repaired.
- Custom ForgeMS FM NPC placements remain unresolved.
- Bots currently share a headless client and use synthetic character IDs.
- Generated equipment and simulated unobserved EXP require an economy audit.

## Pending — Not Implemented

- Independent bot clients and persistent bot identities.
- Restart-safe bot progression and inventory saves.
- ForgeMS rebirth and auto-rebirth integration.
- Gold Leaf exchange and automatic conversion integration.
- Paid shop purchasing.
- Belt progression.
- MSI exchanges.
- ForgeMS taxi and boss-warp behavior.
- Player-led boss participation.
- Limited FM training-room access.
- Earned-only progression and player-economy safeguards.

Before implementing progression, decide whether bot progress survives restarts.

Do not simply execute player commands or NPC scripts through the shared bot client.
Inventory operations may resolve the acting character through Client.getPlayer(),
while ForgeMS progression services write against database character IDs.

## Suggested Live Checks

1. Boot with bot startup disabled and verify existing ForgeMS functionality.
2. Enable startup and monitor database health during population.
3. Verify town presence and eventual field training in several regions.
4. Invite a bot directly without talking to it first.
5. Test full parties, expired invitations, and already-partied bots.
6. Verify social/training follower behavior.
7. Confirm boss kills produce exactly one cooldown and respawn.
8. Confirm clearing an FM training floor produces one replacement pack.

## Attribution

Preserve upstream license notices and attribution in all imported source files.