# ForgeMS / SoloMaple bot merge patch

This patch is based on the uploaded ForgeMS/Cosmic and SoloMaple `src` archives.

It preserves ForgeMS code and restores only the bot integration pieces:

- `Client.getPlayer()` return type
- bot metadata initialization
- shared headless bot client startup
- optional bot environment startup flag
- bot GM commands
- bot template database migration

Copy each file to the matching path in the ForgeMS project. Do not replace the
entire `src` tree with SoloMaple.

Keep `SPAWN_BOTS_ON_STARTUP` false or absent for the first test. After the
server builds, initialize one bot manually with the restored GM commands before
enabling automatic environment population.
