# Settings

In-app settings screen accessed from the drawer's sticky footer.

## Entry point

Drawer footer: "Settings & Profile" → `SettingsActivity` (sentinel `settings`).

## Screen — `SettingsActivity`

Uses `MaterialPreferences` library (`MFlisar/MaterialPreferences`) — preference screens defined declaratively, bound to `UserSettingsModel`.

Theme: `Theme.TheHideout.Settings`.

### Sections (approximate; verify in source)

#### General
- **Opening Screen** — `UserSettingsModel.openingScreen` enum picker
- **Menu Drawer Layout** — `menuDrawerLayout` (Original / Alphabetical / Flipped)
- **Default Map** — `defaultMap` for in-raid quest mode
- **Language** — `languageSetting` (English / French / German / Polish / Russian / Turkish — only English implemented currently)
- **Keep Screen On** — `keepScreenOn`

#### Player
- Player Level
- IGN
- Discord Name
- Faction (USEC / BEAR)
- Game Edition

#### Trader Levels
- Slider/picker for each of 8 traders (Fence + the 7 main)

#### Flea Market
- Visible Price (Default / Last / Low / Avg / High)
- Visible Trader Price (Best Sell / Best Buy)
- Visible Name (Name / Short Name)
- Icon Display (Original / Transparent / Game)
- Hide Items Older Than (None / 24h / 7d / 14d / 30d)
- Hide Non-Flea Items
- Show Price Graph
- Show Add To Cart Button

#### Sync
- Data Sync Frequency (15 / 30 / 60 / 120 / 360 / 720 / 1440 min)

#### Notifications
- Server Status (master + updates + messages)
- Trader Restocks (master + per-trader + "only when app open")
- Trader Restock Time (1 / 2 / 5 / 10 / 15 / 30 min before)
- Price Alerts (master)
- Raid Alerts (master + matched + countdown + started)

#### Item Colors (advanced)
- Per-rarity color overrides (Blue / Grey / Red / Orange / Default / Violet / Yellow / Green / Black)

#### Sensitivity
- DPI
- Hipfire Sens
- Aim Sens

#### Account
- Sign In / Out (TODO — sign out not currently exposed)
- Linked providers
- Premium status display
- "Restore Purchases" button → Qonversion restore

#### Tarkov Tracker (not yet implemented)
- API Key input
- Sync Quest toggle
- Sync Hideout toggle

#### About / Developer
- Version code + name (from BuildConfig)
- OSS Licenses → `OssLicensesMenuActivity`
- "Buy me a coffee" link → Custom Tab
- Discord invite link
- Patreon link
- "Test" mode toggle (dev only, unused in production paths)

## Data binding

All settings read/write `UserSettingsModel.*` via MaterialPreferences' two-way binding. Changes propagate immediately to observers across the app.

A handful of settings also mirror to Firestore via `users/{uid}` doc updates (player level, IGN, Discord name).

## Premium gating

None — Settings are free; the screen surfaces premium status but doesn't gate access to the page.

## Acceptance criteria

- [ ] Every UserSettingsModel key exposed in the appropriate section.
- [ ] Changes apply immediately.
- [ ] Sub-pages for grouping (per-trader notifications, etc.).
- [ ] Reset-to-default option per setting.
- [ ] Sign-out button (TODO add).

## Rewrite notes

- Replace MaterialPreferences with a Compose-native Settings screen (e.g. [Compose-Settings library](https://github.com/Mihai-Cristian-Condrea/Compose-Settings) or custom).
- Add Sign Out.
- Add Telemetry opt-out (Crashlytics, Analytics).
- Group preferences semantically (right now Tarkov-Tracker and Test mode are in the same section as production toggles).
- Add a search field — settings page is long.
