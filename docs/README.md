# The Hideout — Design Documentation

This is the design & specification documentation for **The Hideout**, an unofficial Android companion app for *Escape from Tarkov* (EFT). The docs in this folder are intended to be sufficient to **reimplement the app from scratch with feature parity** on Android (Kotlin / Jetpack Compose, Material 3).

Each document is written as a spec rather than a tutorial. Where the existing code is the source of truth for a behavior, the relevant file is cited with `path:line` so the implementer can cross-check.

## How to read these docs

1. Start with **`architecture/overview.md`** — single page that frames the app's shape (modules, navigation entry point, data flow).
2. Read the **`data/`** docs before any feature spec. Every feature reads from the same shared data layer (Tarkov.dev GraphQL → Room → Realm → Firestore/RTDB), so understanding it once unlocks every feature.
3. Pick a feature from **`features/`** to implement. Each feature doc is self-contained but cross-links to data sources and shared UI.
4. **`infrastructure/`** covers cross-cutting concerns: build flavors, CI, signing, telemetry, notifications, premium gating.

## Index

### Architecture
- [`architecture/overview.md`](architecture/overview.md) — high-level app shape
- [`architecture/modules.md`](architecture/modules.md) — `:app` and `:tarkovapi` responsibilities
- [`architecture/state-management.md`](architecture/state-management.md) — the three coexisting patterns (Mavericks, AndroidX ViewModel, Firebase listeners)
- [`architecture/navigation.md`](architecture/navigation.md) — `NavActivity`, the drawer, Compose nav graph, legacy activity launches, deep links
- [`architecture/dependency-injection.md`](architecture/dependency-injection.md) — Hilt module map
- [`architecture/theming.md`](architecture/theming.md) — Material 2 / Material 3 coexistence, accent color, typography, dark-mode-only

### Data layer
- [`data/graphql-tarkov-dev.md`](data/graphql-tarkov-dev.md) — every Apollo operation, endpoint, normalized-cache config
- [`data/room-database.md`](data/room-database.md) — entities, DAOs, version history, migrations
- [`data/realm-database.md`](data/realm-database.md) — v2 cache, MongoDB Atlas app id, models
- [`data/firebase.md`](data/firebase.md) — Firestore collections, Realtime DB paths, FCM topics, FSUser schema
- [`data/workmanager-sync.md`](data/workmanager-sync.md) — `PriceUpdateWorker`, `SyncWorker`, sync cadence
- [`data/user-settings.md`](data/user-settings.md) — `UserSettingsModel` keys, defaults, observers
- [`data/static-assets.md`](data/static-assets.md) — bundled JSON in `res/raw/` and the prebuilt Room DBs
- [`data/external-apis.md`](data/external-apis.md) — Tarkov-Changes news API, tarkov-tools server status, IP geolocation

### Infrastructure
- [`infrastructure/build-and-flavors.md`](infrastructure/build-and-flavors.md) — Gradle, flavors, SDK levels, version policy
- [`infrastructure/ci-cd.md`](infrastructure/ci-cd.md) — every GitHub Actions workflow
- [`infrastructure/signing-and-secrets.md`](infrastructure/signing-and-secrets.md) — keystore, env vars, Google services file
- [`infrastructure/telemetry.md`](infrastructure/telemetry.md) — Crashlytics + Sentry + Performance + Analytics
- [`infrastructure/auth.md`](infrastructure/auth.md) — anonymous auth, FirebaseUI providers, account linking
- [`infrastructure/notifications.md`](infrastructure/notifications.md) — channels, FCM `MessagingService`, topics
- [`infrastructure/premium-qonversion.md`](infrastructure/premium-qonversion.md) — entitlement check, feature gates

### Features
- [`features/index.md`](features/index.md) — feature catalog with one-line summaries
- [`open-questions.md`](open-questions.md) — items needing verification before rewrite locks behavior
- [`features/ammunition.md`](features/ammunition.md)
- [`features/barters.md`](features/barters.md)
- [`features/bitcoin.md`](features/bitcoin.md)
- [`features/bosses.md`](features/bosses.md)
- [`features/calculator.md`](features/calculator.md) — damage simulator
- [`features/crafts.md`](features/crafts.md)
- [`features/currency.md`](features/currency.md) — RUB ⇄ USD ⇄ EUR
- [`features/flea-market.md`](features/flea-market.md) — list + grid + detail + watchlist + cart
- [`features/gear.md`](features/gear.md) — armor / rigs / helmets / backpacks
- [`features/hideout.md`](features/hideout.md) — station tracker
- [`features/keys.md`](features/keys.md)
- [`features/login.md`](features/login.md)
- [`features/map.md`](features/map.md) — static maps, interactive map, custom markers
- [`features/medical.md`](features/medical.md)
- [`features/news.md`](features/news.md)
- [`features/ocr.md`](features/ocr.md) — flea-screen item scanner
- [`features/pickers.md`](features/pickers.md) — item picker activity
- [`features/premium.md`](features/premium.md) — paywall, thanks screen
- [`features/profile.md`](features/profile.md) — user profile + account linking
- [`features/provisions.md`](features/provisions.md) — food / drink
- [`features/quests.md`](features/quests.md) — quest tracker, in-raid mode
- [`features/skills.md`](features/skills.md)
- [`features/server-status.md`](features/server-status.md) — both the activity and the ping tool
- [`features/team.md`](features/team.md) — squad sharing
- [`features/tools.md`](features/tools.md) — sensitivity calculator, server ping, price alerts
- [`features/traders.md`](features/traders.md) — trader screens + restock timers
- [`features/weapons.md`](features/weapons.md) — weapon list + detail + builder + mods picker
- [`features/widgets.md`](features/widgets.md) — home-screen single-price widget
- [`features/settings.md`](features/settings.md)
- [`features/search.md`](features/search.md) — cross-app search bar

## Glossary

- **Tarkov.dev** — Community-run GraphQL API at <https://api.tarkov.dev/graphql> that supplies item/quest/barter/craft/trader/map data and near-realtime flea prices. The app's primary backend.
- **EFT** — Escape from Tarkov.
- **Hideout** — In-game player base with upgradeable modules ("stations"); also the name of this app.
- **Flea market** — In-game player-to-player auction house. Prices are the headline feature of the app.
- **Wipe** — Periodic seasonal reset of all player progression in EFT. Many app behaviors (quest reset, hideout reset) hinge on wipe state.
- **Mavericks** — Airbnb's MVI library; one of the state-management patterns in use.
- **Qonversion** — Subscription analytics SDK wrapping Google Play Billing; gates premium features.
