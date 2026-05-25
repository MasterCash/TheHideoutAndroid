# User Settings

All preferences live in `UserSettingsModel` (`tarkovapi/.../UserSettingsModel.kt`), a Kotlin `object` backed by Jetpack DataStore via the **MaterialPreferences** library (MFlisar/MaterialPreferences). Every preference is exposed as a delegated property with type-safe `value`, `update(...)`, and `observe(scope)` methods.

For the rewrite: keep DataStore but wrap it in a `@Singleton` Hilt class instead of an `object` so it's injectable and testable.

## DataStore name

`"user"` — single DataStore Preferences file. Defined by `DataStoreStorage(name = "user")`.

There's a second DataStore `"favorites"` used by `Favorites.kt` for item/barter/craft favorites (see [`features/flea-market.md`](../features/flea-market.md#favorites-tab-fleamarketfavoriteslist)).

## All settings

Default values shown. Type is the property declaration type.

### Identity & player

| Key | Type | Default | Notes |
|---|---|---|---|
| `playerLevel` | `Int` | `71` | Drives quest/hideout filtering, set via drawer FAB or settings |
| `userGameEdition` | `GameEdition` | `STANDARD` | One of STANDARD, LEFT_BEHIND, PREPARE_FOR_ESCAPE, EDGE_OF_DARKNESS — affects hideout starting stations |
| `faction` | `Faction` | `USEC` | USEC or BEAR |
| `playerIGN` | `String` | (unset) | In-game name |
| `discordName` | `String` | (unset) | For team display |
| `pcHardwareID` | `String` | (unset) | Used by an external integration (purpose unclear in code) |

### Trader levels

| Key | Type | Default | |
|---|---|---|---|
| `praporLevel`, `therapistLevel`, `skierLevel`, `peacekeeperLevel`, `mechanicLevel`, `ragmanLevel`, `jaegerLevel` | `Levels` enum (`1`/`2`/`3`/`4`) | `Levels.4` | Used to filter barters/crafts/items the user has unlocked |
| `fenceLevel` | `Levels` | `Levels.1` | Fence is always 1 unless user changes |

`getLevels()` helper returns `List<Pair<String, Int>>` for batch lookup. Includes `playerLevel` as last entry.

### Sync & opening

| Key | Type | Default | |
|---|---|---|---|
| `openingScreen` | `OpeningScreen` | `FLEA` | One of AMMO, FLEA, KEYS, HIDEOUT, QUESTS, WEAPONS, LOADOUTS, MODS, NEEDED_ITEMS, MEDS — maps to the drawer route shown on launch |
| `defaultMap` | `MapEnums` | `CUSTOMS` | Used by interactive maps screen |
| `dataSyncFrequency` | `DataSyncFrequency` | `120` (min) | One of 15, 30, 60, 120, 360, 720, 1440 minutes |
| `dataSyncFrequencyPrevious` | `DataSyncFrequency` | `120` | Internal — used to detect frequency change for rescheduling worker |
| `languageSetting` | `LanguageSetting` | (system locale or ENGLISH) | One of ENGLISH, FRENCH, GERMAN, POLISH, RUSSIAN, TURKISH |
| `menuDrawerLayout` | `MenuDrawerLayout` | `ORIGINAL` | One of ORIGINAL, ALPHABETICAL, FLIPPED |
| `keepScreenOn` | `Boolean` | `false` | Activities can read this to set `FLAG_KEEP_SCREEN_ON` |

### Premium / monetization

| Key | Type | Default | |
|---|---|---|---|
| `isPremiumUser` | `Boolean` | `false` | Set by Qonversion entitlement check on app start |
| `hidePremiumBanner` | `Boolean` | `false` | Hides the drawer-top "Go Premium" banner |

### Flea market

| Key | Type | Default | |
|---|---|---|---|
| `fleaHideTime` | `FleaHideTime` | `NONE` | Hide items older than N (NONE, HOUR24, DAY7, DAY14, DAY30) |
| `fleaIconDisplay` | `IconSelection` | `ORIGINAL` | ORIGINAL, TRANSPARENT, GAME — which icon variant to render |
| `fleaHideNonFlea` | `Boolean` | `false` | Hide items not sellable on flea (banned, found-in-raid-only) |
| `fleaVisiblePrice` | `FleaVisiblePrice` | `DEFAULT` | Which price to show prominently: DEFAULT, LAST, LOW, AVG, HIGH |
| `fleaVisibleTraderPrice` | `FleaVisibleTraderPrice` | `BEST_SELL` | BEST_SELL or BEST_BUY |
| `fleaVisibleName` | `FleaVisibleName` | `NAME` | NAME or SHORT_NAME |
| `fleaSort` | `Int` | `2` | Sort key (0..N, screen-specific encoding) |
| `showPriceGraph` | `Boolean` | `true` | Show 7-day price chart on item detail |
| `showAddToCardButton` | `Boolean` | `true` | Show "Add to shopping list" button on item detail |
| `priceAlertsGlobalNotifications` | `Boolean` | `true` | Master switch for price-alert push notifications |

### List sort settings (per-screen)

| Key | Type | Default | Screen |
|---|---|---|---|
| `ammoSort` | `Int` | `0` | Ammunition list |
| `gearSort` | `Int` | `0` | Gear list |
| `keySort` | `Int` | `0` | Keys list |
| `craftSort` | `Int` | `0` | Crafts list (sub-screen of hideout) |

### Server status & restocks

| Key | Type | Default | |
|---|---|---|---|
| `showStatusOnHomeScreen` | `Boolean` | `true` | Status badge on drawer item |
| `serverStatusNotifications` | `Boolean` | `false` | Master switch for status pushes |
| `serverStatusUpdates` | `Boolean` | `true` | Whether status-change pushes fire (gated by master) |
| `serverStatusMessages` | `Boolean` | `true` | Whether status messages fire (gated by master) |
| `globalRestockAlert` | `Boolean` | `false` | Master switch for restock pushes |
| `globalRestockAlertAppOpen` | `Boolean` | `true` | Only fire restock notifs when app is in foreground |
| `praporRestockAlert`, `therapistRestockAlert`, `skierRestockAlert`, `peacekeeperRestockAlert`, `mechanicRestockAlert`, `ragmanRestockAlert`, `jaegerRestockAlert` | `Boolean` | `false` | Per-trader restock opt-in |
| `traderRestockTime` | `TraderRestockTime` (1/2/5/10/15/30 min) | `1` | "Notify me X minutes before restock" |
| `raidAlertGlobalNotifications` | `Boolean` | `true` | Master switch for raid alerts (used by external companion?) |
| `raidAlertMatched` | `Boolean` | `false` | |
| `raidAlertCountdown` | `Boolean` | `true` | |
| `raidAlertStarted` | `Boolean` | `false` | |

### Sensitivity calculator

| Key | Type | Default | |
|---|---|---|---|
| `dpi` | `Int` | `400` | Mouse DPI |
| `hipfireSens` | `String` | `"0.50"` | In-game hipfire sensitivity (stored as string for decimal display) |
| `aimSens` | `String` | `"0.50"` | In-game aim sensitivity |

### Item color overrides (theming)

| Key | Type | Default | |
|---|---|---|---|
| `itemColorBlue` | `Int` | `#222A2F` | Blue background tile |
| `itemColorGrey` | `Int` | `#1B1C1C` | Grey background |
| `itemColorRed` | `Int` | `#311B18` | Red background |
| `itemColorOrange` | `Int` | `#201813` | Orange background |
| `itemColorDefault` | `Int` | `#383A3A` | Default background |
| `itemColorViolet` | `Int` | `#261F29` | Violet background |
| `itemColorYellow` | `Int` | `#313122` | Yellow background |
| `itemColorGreen` | `Int` | `#181F11` | Green background |
| `itemColorBlack` | `Int` | `#181919` | Black background |

User can recolor each rarity in Settings; defaults match the original screenshot palette.

### Maps screen

| Key | Type | Default | |
|---|---|---|---|
| `mapMarkerCategories` | `IntSet` | empty | Which categories of markers to show on interactive map |
| `mapQuestSelection` | `StringSet` | `{"Active", "Locked", "Completed"}` | Which quest filters are on |

### Mod picker

| Key | Type | Default | |
|---|---|---|---|
| `modPickerShowAvailable` | `Boolean` | `false` | Filter mod picker to only show mods user can actually buy/find |

### Tarkov-Tracker integration

The app can sync quest/hideout progress with [tarkovtracker.io](https://tarkovtracker.io) (external service). Token + toggles below; sync logic lives in… (search for `ttApiKey` usage).

| Key | Type | Default | |
|---|---|---|---|
| `ttAPIKey` | `String` | `""` | API key from tarkovtracker.io |
| `ttSync` | `Boolean` | `false` | Enable sync at all |
| `ttSyncQuest` | `Boolean` | `false` | Sync quest progress |
| `ttSyncHideout` | `Boolean` | `false` | Sync hideout progress |

### Dev

| Key | Type | Default | |
|---|---|---|---|
| `test` | `Boolean` | `true` | Dev-only flag — unused in production code paths |

## Reading patterns

```kotlin
// Synchronous read (latest cached value)
val level = UserSettingsModel.playerLevel.value

// Async update
scope.launch {
    UserSettingsModel.playerLevel.update(50)
}

// Observe in a coroutine scope
UserSettingsModel.dataSyncFrequency.observe(MainScope()) { frequency ->
    // re-schedule worker
}

// In Compose
val playerLevel by remember { mutableStateOf(UserSettingsModel.playerLevel.value) }
UserSettingsModel.playerLevel.observe(scope) { playerLevel = it }

// Or via the custom observeAsState in Favorites.kt
val items by Favorites.items.observeAsState()
```

## Rewrite recommendations

1. **Inject, don't object.** Wrap in `@Singleton class UserSettingsRepository` that exposes `Flow<UserSettings>` (a single data class). Avoids the 50-individual-keys API surface and makes settings observable as a coherent value.
2. **`StateFlow<T>` API.** Replace MaterialPreferences' `observe(scope)` callback API with kotlinx Flow.
3. **Migration from existing DataStore.** Read the existing `user` and `favorites` files at first launch and copy values into the new schema. The MFlisar lib uses Preferences DataStore (key-value) — same underlying file format.
4. **Type the keys.** Replace `String`-typed enum-as-string keys with sealed classes where useful (e.g. `MapId` instead of `MapEnums`).
5. **Defaults from Remote Config.** Wipe-date-dependent defaults (`fleaHideTime`, etc.) could pull from Remote Config so they update post-launch.
