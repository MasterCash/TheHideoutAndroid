# Open Questions & Verification Tasks

Things the specs flag as needing first-hand verification before the rewrite locks in behavior. Most can only be resolved by running the existing app or asking the original author. Source-only inspection (the constraint we worked under) gets us ~95% there; the rest is in this file.

## Premium gating — exact thresholds

The current free-vs-premium boundaries are gated on `UserSettingsModel.isPremiumUser` checks scattered across screens. Concrete thresholds:

| Feature | Free limit? | Premium |
|---|---|---|
| Saved weapon loadouts | likely capped (3?) | unlimited |
| Price alerts | likely capped | unlimited |
| Team size | likely capped | unlimited |
| Custom map markers | possibly all premium | yes |
| Teams a user can join | possibly capped | unlimited |
| 7-day price chart | possibly premium-only | yes |

**Action:** grep for `isPremiumUser.value` and document each call site in the corresponding feature doc.

## Sign-in entry points

- Where exactly does `UserProfileActivity` get launched from? Multiple possible entry points; the drawer doesn't link it directly.
- Does signing in successfully open it or just dismiss?

**Action:** verify by tracing the `UserProfileActivity` Intent.

## Game-edition hideout pre-build

The `userGameEdition` setting should pre-build some hideout modules (Stash levels for higher editions). Need to confirm:
- Is this triggered on first launch only, or every time the setting changes?
- Exact list of pre-built modules per edition.

**Action:** search for `userGameEdition` in `features/hideout/` and game-edition logic.

## Tarkov-Tracker sync

Settings exist for tarkovtracker.io API key + sync toggles (`ttAPIKey`, `ttSync`, `ttSyncQuest`, `ttSyncHideout`), but no implementation code is visible. README marks it as **Planned**.

**Action:** decide whether to implement in v1 of rewrite or defer.

## RTDB vs Firestore writes

Several user-progress writes go to BOTH RTDB and Firestore. Unclear which is canonical:
- Quest completions write `users/{uid}/quests/{id}` (RTDB) AND `progress.quests.{id}` (Firestore via FSUser model).
- Hideout completions write `users/{uid}/hideoutModules/{id}` (RTDB) AND `progress.hideoutModules.{id}` (Firestore).

**Action:** consolidate. Recommend dropping RTDB writes and reading Firestore everywhere.

## Wipe-reset

EFT wipes seasonally; all quest/hideout/item progress should reset. The current app has no observable wipe-reset code — users must manually clear progress.

**Action:** add a "Wipe Reset" action in Settings tied to the wipe date in Remote Config.

## OCR scanner premium gating

The Item Scanner is labeled "Alpha". Unclear if it's intended to be free or premium.

**Action:** verify.

## Custom tile provider for interactive map

The Interactive Map screen uses Google Maps SDK with a custom tile provider, but the tile generation pipeline is **not in this repo**. Tiles are presumably hosted on a CDN.

**Action:** locate the tile CDN URL and document the tile generation pipeline before rewrite. If tiles aren't reproducible, the interactive map can't ship.

## Push notification backend

The FCM service `MessagingService` parses messages from a backend that's not in this repo. Backend decides:
- When to push restock alerts (per-trader cadence).
- When to push price alerts (threshold crossing detection).
- When to push server status changes.

**Action:** locate the backend repo OR design a replacement backend before launch. Without it, no push notifications.

## Dynamic Links replacement

Firebase Dynamic Links is sunsetting Aug 2025. Team invite links (`https://thehideout.io/invite/*`) need replacement.

**Action:** plan migration to App Links + asset links file hosted on `thehideout.io`.

## Realm Atlas app

`Application.onCreate` creates a Realm Atlas app (`App.create(AppConfiguration("android-quwic"))`) but never uses it. Two possibilities:
1. Groundwork for future sync — never finished.
2. Required by Realm Kotlin SDK init even for local-only Realms.

**Action:** verify which; if (1), decide whether to finish (cloud-synced Realm replacing Firestore) or remove.

## SyncWorker v2

The `data/sync/SyncWorker.kt` exists with full Realm sync logic but is **never invoked** from production code paths. Two possibilities:
1. Migration in progress — v2 is being prepped.
2. Dead code from an abandoned plan.

**Action:** decide on Realm vs Room, then either wire up SyncWorker or delete it.

## Hardcoded Maps API key

`AndroidManifest.xml` has Maps API key `AIzaSyAoGF3VmwlS_KJtYUq0fCuwuf2w1HCgElU`. The fork/rewrite needs its own.

**Action:** generate new restricted key in new GCP project.

## "Test" preference

`UserSettingsModel.test: Boolean = true` exists but nothing reads it. Either dev-only flag forgotten or repurposed.

**Action:** delete in rewrite.

## SinglePriceWidget update period

`single_price_widget_info.xml` declares the widget update period but isn't shown in this doc set.

**Action:** read the XML and document the exact interval.

## Hideout cost calculation source

The hideout "estimated build cost" uses item prices. Unclear if it includes:
- Trader cash offers (which would always be cheaper if you have the loyalty)?
- Best-of-all prices?
- Flea-only?

**Action:** verify by reading `HideoutMainScreen` build-cost code.

## Maestro flow gaps

Existing `.maestro/main.yaml` covers a tiny slice (search → item → bookmark → barters/crafts → favorites). Major flows uncovered:
- Quest completion
- Hideout build
- Weapon builder save
- Sign-in
- Premium purchase
- Price alert creation

**Action:** expand Maestro coverage during rewrite.

---

## How to use this list

Before locking in the rewrite spec:
1. Run the existing app and verify each item via direct observation.
2. Update the corresponding feature doc with the verified behavior.
3. Strike items from this file as they're resolved.

If you can't run the existing app (no keystore, no Firebase access), do best-effort interpretation from the source and note "best-effort" in the relevant feature doc.
