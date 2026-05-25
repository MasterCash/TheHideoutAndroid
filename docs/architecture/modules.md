# Modules

The project is two Gradle modules. The dependency is one-way: `:app` depends on `:tarkovapi`; nothing depends on `:app`.

## `:tarkovapi`

Android library. Owns everything that knows about Tarkov data — the Apollo client, GraphQL operations and generated models, the Room database for cached/synced game data, all DAOs, the user settings DataStore, and helper "loader" classes that parse bundled JSON assets into typed Kotlin models.

**Namespace:** `com.austinhodak.tarkovapi`
**Compile SDK:** 33, **min SDK:** 23

### What lives here

| Subpackage | Purpose |
|---|---|
| `room/` | Room DB (`AppDatabase`, `Converters`), entities under `room/models/`, DAOs under `room/dao/`, `Updaters` (the network→DB sync logic) |
| `room/enums/` | `ItemTypes`, `Traders` enum (canonical trader id/name/icon mapping) |
| `repository/` | `TarkovRepo` (canonical Flow-based read API over the DAOs), `ModsRepo` |
| `models/` | Plain Kotlin data classes for content shipped as bundled JSON (Hideout, Map, MapInteractive, Rig, Skill, Stim, ServerStatus, TraderInfo, TraderReset, WeaponPreset, etc.) |
| `utils/` | `Maps`, `Traders`, `Hideout`, `Skills`, `Stims`, `Rigs`, `WeaponPresets`, `AmmoBallistics` — each loads a bundled JSON resource into typed models. `RoomExtensions`, `Extensions`, `QuestExtraHelper` |
| `di/` | One Hilt module providing the Room DB and DAOs |
| `UserSettingsModel.kt` | DataStore-backed singleton — every user setting (see [`../data/user-settings.md`](../data/user-settings.md)) |
| `Colors.kt` | Tarkov color palette as `androidx.compose.ui.graphics.Color` |

### What does NOT live here

- GraphQL `.graphql` files. They live in `:app/src/main/graphql/` (counter-intuitively — the Apollo plugin runs against the app module).
- Realm (the v2 cache). Realm is configured and used entirely in `:app`.
- Anything Firebase. `:tarkovapi` has no Firebase dependency.
- Any UI. Pure data layer + JSON-loaded models.

### Build oddities

- Uses Groovy DSL (`build.gradle`), unlike `:app` which is `.kts`. Don't bother converting.
- Generates a `schemas/` directory for Room schema export (`room.schemaLocation`). Useful for migration testing if the new app sticks with Room.
- Re-exports many dependencies via `api(...)` — Apollo, Room, Kotlinx datetime, MaterialPreferences, WorkManager, AndroidNetworkTools. The `:app` module gets them transitively.

## `:app`

Android application. Owns UI (Compose + a handful of legacy Views/Fragments), navigation, ViewModels, Firebase integration, the Realm cache, work-manager jobs, Apollo client config, FCM service, and the home-screen widget.

**Namespace:** `com.austinhodak.thehideout` · **Application ID:** same
**Compile SDK:** 33, **min SDK:** 24, **target SDK:** 33

### Top-level structure

| Path | What's there |
|---|---|
| `Application.kt` | `@HiltAndroidApp` application class; loads all bundled-asset singletons; sets up Firebase, Qonversion, App Check, Mavericks, anonymous auth, periodic price-update worker |
| `NavActivity.kt` | The host activity; Compose `NavHost` + drawer |
| `NavViewModel.kt` | Drawer state, game clock, all-items flow |
| `GodActivity.kt` | Base class for all activities — locale wrap and shared helpers |
| `SearchViewModel.kt` | Base class for view-models that drive a search overlay (FleaViewModel, KeysViewModel, etc.) |
| `Favorites.kt` | RTDB-backed favorites helpers (item & quest favorites) |
| `apollo/` | `ApolloDataSource` interface, `TarkovApiRepository` (v2 — wraps Apollo for Realm sync) |
| `data/` | `enums/` (app-level enums for ItemType, Map, WeaponClasses), `sync/` (the v2 SyncWorker pipeline) |
| `di/` | `AppModule`, `ApolloModule`, `NetworkModule`, `RealmModule`, `SyncModule`, `MavericksModule` |
| `features/<name>/` | One package per feature — see [feature catalog](../features/index.md) |
| `firebase/` | Firebase model classes (FSUser, User, Team, PriceAlert, WeaponBuildFirestore) and `MessagingService` |
| `realm/` | Realm config, models (mirror of Apollo types), converters (Apollo → Realm) |
| `settings/` | `SettingsActivity` |
| `ui/common/` | Reusable Compose components (Toolbars, Background, EmptyItems, LoadingItem, FleaItem card) |
| `ui/legacy/` | Drawer, PriceChartMarkerView, EditorProgress |
| `ui/theme/`, `ui/theme3/` | Material 2 and Material 3 theme definitions (both ship; v2 code uses theme3) |
| `utils/` | Coil/Firebase/Image/Map/Price/Quest extensions, Extras helper, Time helper |
| `widgets/` | Home-screen single-price widget + its picker |
| `workmanager/` | `PriceUpdateWorker` (the v1 periodic sync) + its assisted factory |

### Cross-module data ownership

| Concern | Owner |
|---|---|
| All Tarkov item/quest/barter/craft/trader/ammo/mod/weapon data (read API) | `:tarkovapi` — `TarkovRepo` |
| User settings (theme prefs, trader levels, alert toggles, etc.) | `:tarkovapi` — `UserSettingsModel` |
| GraphQL operations & generated models | `:app` (Apollo plugin runs here, packages into `com.austinhodak.thehideout`) |
| Realm cache + Realm models | `:app` |
| User progress (quests done, hideout built, key inventory) | `:app` (Firestore/RTDB) |
| Notifications, FCM, premium gating | `:app` |

## Module recommendations for the rewrite

You don't need two modules unless you intend to split the data layer for testing or sharing with another app. The current split predates KMP and isn't load-bearing.

If you keep the split:
- Put GraphQL operations in the data module (the current arrangement is backwards).
- Don't re-export dependencies via `api(...)` — it makes refactoring across modules harder.
- Move `UserSettingsModel` to the app module unless the data module genuinely needs to read settings (it currently doesn't).
