# ForgeMS public API deployment

The Player Hub API is a separate GET-only HTTP server. It does not reuse the Admin Console route table, token verifier, controller, or capabilities.

## Local defaults

```yaml
USE_PUBLIC_API: true
PUBLIC_API_BIND: "127.0.0.1"
PUBLIC_API_PORT: 8486
PUBLIC_API_SERVER_STATE: "AUTO"
PUBLIC_API_PATCH_MANIFEST: "config/public-patch-manifest.json"
PUBLIC_API_CLIENT_DOWNLOAD: "config/public-client-download.json"
PUBLIC_API_ALLOWED_ORIGIN: "*"
```

`AUTO` reports ONLINE only when the ForgeMS game server has completed startup and is online. Operators may explicitly use `MAINTENANCE`, `RESTARTING`, or `OFFLINE` for player-facing state. The launcher disables FORGE for maintenance and restarting.

## Production topology

Keep the Java API bound to localhost/private networking and place it behind an HTTPS reverse proxy:

```text
Launcher / Herald / Website
          ↓ HTTPS
ForgeMS reverse proxy
          ↓ private HTTP
ForgeMS PublicApiServer :8486
```

Set `PUBLIC_API_ALLOWED_ORIGIN` to the final website origin when the browser site launches. Desktop launcher requests do not rely on CORS.

Recommended reverse-proxy controls:

- TLS 1.2 or newer with a valid certificate
- GET and OPTIONS only
- request/connection timeouts
- response compression for JSON
- an additional edge rate limit
- no proxy route from this hostname to port 8485 (Admin API)

## Public fields

The API exposes only live status/rates, player count, ordered public rankings, public character progression/appearance IDs, patch metadata, and public full-client download metadata. It does not serialize account IDs, character IDs, emails, passwords/hashes, IPs, HWIDs, sessions, moderation data, Admin Log, or Chat Observation.

Gold Leaf ranking comes from lifetime Gold Leaves earned. Rebirth ranking comes from the persistent `reborns` value through the existing `RankingService`.

## Patch deployment

`PUBLIC_API_PATCH_MANIFEST` points to the operator-controlled manifest. The starter manifest is intentionally empty until a verified client build is staged. Generate a populated manifest with the launcher project’s `Deploy/New-PatchManifest.ps1`, upload files to the configured HTTPS base URL, then deploy the manifest.

Never publish a manifest before all referenced files are reachable and their remote bytes match the listed SHA-256 values. Always test against a disposable client copy first.

## Full-client download deployment

`GET /downloads/client` reads `PUBLIC_API_CLIENT_DOWNLOAD`. Populate `config/public-client-download.json` only after the full ZIP has been staged on a direct HTTPS host. Managed delivery requires an exact positive `sizeBytes`, a direct HTTPS `downloadUrl`, and a 64-character `sha256` together.

Until those values are published, leave the direct fields empty/zero and optionally configure `browserFallbackUrl`. The launcher will identify that mode honestly, open the browser fallback, and will not display managed progress. Never publish a placeholder hash or size.
