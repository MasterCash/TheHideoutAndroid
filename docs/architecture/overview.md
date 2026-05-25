# Architecture Overview

The Hideout is a single-Activity-mostly Android app written in Kotlin, with one host activity (`NavActivity`) and a fleet of dedicated activities for screens that need their own back stack (detail screens, login, weapon builder, OCR scanner, etc.). State is split across three patterns that exist for historical reasons.

The new implementation should consolidate to **a single activity, Compose Navigation, and a single state-management approach** (recommendation: ViewModel + `StateFlow`). Mavericks does not need to be carried forward; it was introduced for one screen.

## 30-second mental model

```
┌────────────────────────────────────────────────────────────────────────┐
│                          Tarkov.dev GraphQL                            │
│                  (https://api.tarkov.dev/graphql)                      │
└────────────────────────────────────────────────────────────────────────┘
              │                                          │
              ▼                                          ▼
     ┌─────────────────┐                       ┌─────────────────┐
     │ PriceUpdate     │                       │ SyncWorker      │
     │ Worker          │  ──── periodic ───►   │ (v2, one-shot)  │
     └─────────────────┘                       └─────────────────┘
              │                                          │
              ▼                                          ▼
     ┌─────────────────┐                       ┌─────────────────┐
     │ Room database   │                       │ Realm database  │
     │ "hideout-       │                       │ (v2)            │
     │ database"       │                       │                 │
     └─────────────────┘                       └─────────────────┘
              │                                          │
              └───────────┐    ┌──────────────────────────┘
                          ▼    ▼
                     ┌──────────────────┐
                     │ Features (Compose│        ┌──────────────────────┐
                     │ screens + VMs)   │ ◄────► │ Firestore + RTDB     │
                     │                  │        │ (user progress,      │
                     │                  │        │  cart, teams,        │
                     │                  │        │  alerts)             │
                     └──────────────────┘        └──────────────────────┘
                              ▲                          ▲
                              │                          │
                  ┌──────────────────────┐    ┌────────────────────────┐
                  │ Bundled assets       │    │ FCM (Messaging-        │
                  │ (maps, hideout,      │    │ Service)               │
                  │ skills, presets,     │    │ → restock, price,      │
                  │ ballistics, ammo)    │    │   server status alerts │
                  └──────────────────────┘    └────────────────────────┘
```

## Major subsystems

### 1. Static reference data (bundled)
Everything the game knows but rarely changes is bundled as JSON in `app/src/main/res/raw/` and parsed once at startup into lazy singletons exposed via `Application` companion globals (`maps`, `traders`, `rigs`, `skills`, `presets`, `hideout`, `ballistics`, `stims`, `extras`). The new version should keep the bundled-asset pattern but inject these through DI instead of using globals. See [`data/static-assets.md`](../data/static-assets.md).

### 2. Mutable game data (synced)
Items, prices, quests, barters, crafts, traders, ammo, mods come from the Tarkov.dev GraphQL API and are cached locally:
- **Old path:** Room database (`hideout-database`), populated from a checked-in seed (`hideout_database_66.db` in `tarkovapi/src/main/assets/`) plus a JSON snapshot (`items_081023.json` in `res/raw/`), then refreshed periodically by `PriceUpdateWorker`. Most existing features read from here via `TarkovRepo`.
- **New path (v2):** Realm database with full Tarkov.dev models, fed by `SyncWorker`. Only a handful of screens have migrated.

The new app should pick one (recommendation: Realm or modern Room — not both) and use it everywhere. See [`data/room-database.md`](../data/room-database.md) and [`data/realm-database.md`](../data/realm-database.md).

### 3. User progress & social (Firebase)
- **Firestore** stores per-user authoritative state: `users/{uid}` (FSUser doc), `loadouts/{loadoutId}` (saved weapon builds). See [`data/firebase.md`](../data/firebase.md#firestore).
- **Realtime DB** stores collaborative / fast-update state: teams, price alerts, tracker progress at two hosts (`hideout-tracker.firebaseio.com`, `hideout-flea-market.firebaseio.com`). See [`data/firebase.md`](../data/firebase.md#realtime-database-hideout-tracker).
- **Anonymous auth** is created on first launch; the user can later upgrade to a real account (email / phone / Google / GitHub) via FirebaseUI without losing data. See [`infrastructure/auth.md`](../infrastructure/auth.md).

### 4. Push notifications (FCM)
A single `MessagingService` dispatches incoming pushes into three notification channels (`SERVER_STATUS`, `TRADER_RESTOCK`, `PRICE_ALERTS`) gated by user preferences. The server topology that originates these pushes is external to this repo (an unrelated backend). See [`infrastructure/notifications.md`](../infrastructure/notifications.md).

### 5. UI shell
`NavActivity` hosts a `Scaffold` with a custom `MaterialDrawerSliderView` (third-party `MikePenz/MaterialDrawer`) wrapped in `AndroidView`, plus a Compose `NavHost` for the main content. Each "page" in the drawer is either a Compose composable route or an `Intent` to a dedicated activity. See [`architecture/navigation.md`](navigation.md).

## Entry-point flow

1. **`Application.onCreate()`** — installs Firebase App Check (debug provider in debug builds, Play Integrity in release), initializes Realm Atlas app (`android-quwic`), initializes Mavericks, creates the three notification channels, forces dark mode (`MODE_NIGHT_YES`), sets up Qonversion, loads bundled-asset singletons, enables Firestore offline persistence, sets up anonymous sign-in if no user, schedules the price-update periodic worker per `UserSettingsModel.dataSyncFrequency`.
2. **`NavActivity.onCreate()`** — requests `POST_NOTIFICATIONS` on Android 13+, sets up Firebase Dynamic Links handler (for team invite deep links), wires up the drawer + `NavHost`, starts the game-clock ticker via `NavViewModel`, handles `fromNoti` extras to route into trader screens, processes `premium` extra to launch the paywall.
3. **First-launch behavior** — there is no onboarding. The opening screen is `UserSettingsModel.openingScreen` (default `FLEA`).

## Design constraints to preserve

- **Forced dark mode.** The app is dark-mode-only (`AppCompatDelegate.setDefaultNightMode(MODE_NIGHT_YES)`). All theming assumes a dark surface.
- **Offline-first reads.** Every feature can render from the local DB (Room or Realm) without network. Network failures must never blank the screen.
- **No ads, ever.** Hard requirement from the README. Don't import an ad SDK.
- **Premium gating is feature-by-feature**, not a wall around the app. See [`infrastructure/premium-qonversion.md`](../infrastructure/premium-qonversion.md) for the current gated features.
- **Deep link** `https://thehideout.io/invite/*` opens the team-join dialog (Firebase Dynamic Links).
- **Game-clock display.** The drawer shows two real-time-derived "Tarkov-time" clocks (left/right). The conversion is `Time.realTimeToTarkovTime()` and ticks every ~143 ms (`1000/7`). The two clocks differ by 12 in-game hours.
