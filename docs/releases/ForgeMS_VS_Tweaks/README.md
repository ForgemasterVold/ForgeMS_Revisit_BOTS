# ForgeMS VS Tweaks — December 12, 2026

This branch records the current ForgeMS server, bot integration, scripts and WZ XML, plus the Kaentake native client source in `client/Kaentake`. It preserves the destination repository's existing history. Local database credentials are omitted from `config.yaml`.

The update fixes mage starter scroll selection and adds +10 STR/DEX/INT/LUK sauna robes, simplifies Mai's return dialog, and updates Paul's currency/auto-rebirth/AIO guidance. The starter hunt remains 20 of each snail and 15 of each shell, with 25 Power Elixirs, 5 Onyx Apples and 7 matching 10% glove scrolls from Paul.

Vicious is in the main FM and opens the staff-only IOC test shop. `!iocshop` offers 4,790 v83-compatible items in Pets, NX Weapons, Base Weapons and Hats, for 1,000 mesos each. There are 680 pets, 472 NX weapons, 991 ordinary weapons and 2,647 hats. The importer rejects unsupported weapon families/layers and pet IDs outside v83's 5000xxx family. Ordinary NX and inactive pets can trade; equipped, locked, bound, quest and summoned-pet restrictions remain.

Jobs 212, 222 and 322 are Chaos Seiðmaðr, Storm Seiðmaðr and Oathpiercer. The native stat and skill assets include the existing Nordic Explorer names. The stats detail pane extends the original artwork to 360×275 and adds critical rate/damage and magic min/max rows. It preserves full uncapped damage values. Claw/bow passive critical values use the native resolver's correct attack-type flag.

Perion's middle-floor spawns use the actual second floor. Natalie's menu sorts by native HP, then attack, level and name without changing saved enum IDs. Party members on the same map can share EXP despite level gaps; the existing weighted split and alive checks remain.

Base rates are 500× EXP, 250× mesos, 3× ordinary drops and 5× boss drops. The owner chose to retain the every-20-level rate bonuses. FM 2–6 has local EXP/meso calibration targeting a 1–2 hour first rebirth and 1–2 Gold Leaves; see `FIRST_REBIRTH_BALANCE.md` for assumptions. Quest EXP uses player EXP rates; the separate 5× quest multiplier remains disabled.

Damage skins remain direct GM grants: `!damageskin test <id>` and `!damageskin grant <character> <id>`. The catalog contains 641 skins. Daily check-in now explains a full wallet and accepts a wallet with exactly one meso of space, with reversible reward persistence before AutoGL conversion.

Verification includes a full Java source compile, starter/map/script regressions, catalog/reward/trade/daily/party tests, the first-rebirth model, packed decoding of all 4,790 catalog icons, and an actual isolated native client smoke test covering skins, large stat values, five window lifecycles and daily popup behavior. These probes do not replace authenticated combat, item-use and retention playtests.

Packed client WZ files and DLLs are deployed locally with backups and matching launcher manifests. They are not stored as large binary blobs in this source branch. Asset preparation and test source are in `tools/ForgeMS-VS-Tweaks`; MapleLib is required to rebuild the packed assets.
