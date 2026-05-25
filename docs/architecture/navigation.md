# Navigation

The existing app uses a hybrid: one host activity (`NavActivity`) containing a Compose `NavHost`, plus a fleet of dedicated activities launched via `Intent`. Detail screens (item, weapon, quest, barter, craft, ammo, gear, hideout-station, mod, map) are activities so they get their own back stack.

**The rewrite should use a single activity with type-safe Compose Navigation throughout.** There is no good reason for the detail-screen activities; they predate Compose Nav being stable.

## The drawer (left side, swipeable from edge)

The drawer is a `MaterialDrawerSliderView` (MikePenz library) wrapped in `AndroidView` inside Compose Scaffold's `drawerContent`. It's defined in `app/src/main/java/com/austinhodak/thehideout/ui/legacy/Drawer.kt`.

Each drawer entry has:
- `identifier: Long` — a stable numeric id (101, 102, ..., 701, 999 for login)
- `tag: String` — either a Compose route (`"flea"`, `"quests"`) OR a sentinel:
  - `"activity:sim"` → opens `CalculatorMainActivity`
  - `"activity:map"` → opens `MapsActivity`
  - `"map_static"` → opens `StaticMapsActivity`
  - `"map_interactive"` → opens `MapsActivity`
  - `"settings"` → opens `SettingsActivity`
  - `"server_status"` → opens `ServerStatusActivity`
  - `"item_scanner"` → opens `ItemScannerActivity`
  - `"upgrade"` → opens `PremiumPusherActivity`
  - `"url:<https-url>"` → opens in Chrome Custom Tab
  - `tag == "login"` + `identifier == 999` → launches FirebaseUI sign-in flow

The drawer has three layout orderings selectable via `UserSettingsModel.menuDrawerLayout` (`ORIGINAL`, `ALPHABETICAL`, `FLIPPED`); the user picks one in Settings.

### Drawer items (identifiers reserved)

| ID | Route / Tag | Label | Section |
|---|---|---|---|
| 101 | `ammunition/{caliber}` | Ammunition | Items |
| 104 | `keys` | Keys | Items |
| 105 | `medical` | Medical | Items |
| 107 | `flea` | Flea Market | Combat |
| 108 | `hideout` | Hideout | Combat |
| 109 | `quests` | Quests | Combat |
| 110 | `map_selector` (expandable) | Maps | Combat |
| 111 | `activity:sim` | Damage Simulator | Combat |
| 112 | `food` | Provisions | Items |
| 113 | `skills` | Skills | Items |
| 114 | `weaponmods` | Weapon Mods | Items |
| 115 | `weaponloadouts` | Weapon Loadouts | Items |
| 116 | `neededGrid` | Needed Items (Beta) | Combat |
| 117 | `bosses` | Bosses | Combat |
| 201..207 | `gear/{Armor\|Backpacks\|Rigs\|Eyewear\|Facecover\|Headsets\|Headwear}` | Gear sub-items | Items (expandable) |
| 208 | `gear/Clothing` | Tactical Clothing | disabled |
| 301..310 | `weapons/{class}` | Weapon class sub-items | Items (expandable) |
| 401 | `bitcoin` | Bitcoin Price | Tools (expandable) |
| 402 | `currency_converter` | Currency Converter | Tools |
| 403 | `sensitivity` | Sensitivity Calculator | Tools |
| 404 | `restock` | Trader Restock Timers | Tools |
| 405 | `price_alerts` | Price Alerts | Tools |
| 406 | `server_pings` | Server Pings | Tools |
| 407 | `item_scanner` | Item Scanner (Alpha) | Tools |
| 501..507 | `trader/{prapor\|therapist\|skier\|peacekeeper\|mechanic\|ragman\|jaeger}` | Trader screens | Traders (expandable) |
| 601 | `news` | News | Footer |
| 602 | `server_status` | Server Status | Footer |
| 701 | `map_interactive` | Interactive Maps | Maps sub-item |
| 702 | `map_static` | Static Maps | Maps sub-item |
| 703 | `map_info` | Map Information | Maps sub-item |
| 999 | `login` | Sign In / Up | Sticky footer (shown only if anonymous) |
| sticky | `settings` | Settings & Profile | Always-present sticky footer |

### Drawer extras

- **Game-clock header.** Two `Time.realTimeToTarkovTime()` clocks (left/right side) plus a FAB in the middle showing the user's `playerLevel`. Tapping the FAB opens an input dialog to change it.
- **Premium banner.** Visible when `!isPremiumUser && !hidePremiumBanner`; tapping launches `PremiumPusherActivity`.
- **Server status badge.** A coloured badge on the "Server Status" item, fetched once from Apollo `ServerStatusQuery` on drawer compose.

## Compose `NavHost` (inside `NavActivity`)

Routes (defined as `composable("...")` blocks in `NavActivity.kt:306-432`):

```
ammunition/{caliber}      → AmmunitionListScreen
gear/{category}           → GearListScreen
keys                      → KeyListScreen
medical                   → MedicalListScreen
food                      → ProvisionListScreen
flea                      → FleaMarketScreen
weaponmods                → ModsListScreen
weapons/{classID}         → WeaponListScreen
quests                    → QuestMainScreen
hideout                   → HideoutMainScreen
weaponloadouts            → WeaponLoadoutScreen
bitcoin                   → BitcoinPriceScreen
currency_converter        → CurrenyConverterScreen
sensitivity               → SensitivityCalculatorScreen
trader/{trader}           → TraderScreen
news                      → NewsScreen
skills                    → CharacterSkillsScreen
restock                   → RestockTimersScreen
price_alerts              → PriceAlertsScreen
server_pings              → ServerPingScreen
neededGrid                → ItemQuestHideoutGridScreen
bosses                    → BossesListScreen
map_info                  → MapsListScreen
```

**Start destination** = `UserSettingsModel.openingScreen` mapped to one of these routes via `extras.openingPageTag` (`utils/Extras.kt`).

## Dedicated activities (launched by Intent)

Listed in `AndroidManifest.xml` and launched from various places:

| Activity | Launched from | Extras |
|---|---|---|
| `LoginActivity` | (no longer used; replaced by inline FirebaseUI in NavActivity) | — |
| `NavActivity` | LAUNCHER | `fromNoti`, `trader`, `url`, `premium` |
| `SettingsActivity` | Drawer footer | — |
| `UserProfileActivity` | Drawer (when logged in?) — TODO verify | — |
| `MapsActivity` | Drawer (interactive map) | — |
| `StaticMapsActivity` | Drawer (static maps) | — |
| `MapDetailActivity` | `MapsListScreen` item click | mapId |
| `CustomMapMarkerActivity` | `MapsActivity` | mapId |
| `CustomMapMarkerAddActivity` | from `CustomMapMarkerActivity` | mapId, position |
| `CalculatorMainActivity` | Drawer (damage sim) | — |
| `ItemScannerActivity` | Drawer (item scanner) | — |
| `PickerActivity` | Multiple places needing item picker | `type`, `multi`, etc. (see [`features/pickers.md`](../features/pickers.md)) |
| `WidgetPickerActivity` | Home-screen widget add | appWidgetId |
| `PremiumPusherActivity` | Drawer banner, `launchPremiumPusher()` | — |
| `PremiumThanksActivity` | After successful premium purchase | — |
| `WeaponBuilderActivity` | `WeaponLoadoutScreen` → "Build new" | `weaponID`, `loadoutID?` |
| `WeaponDetailActivity` | `WeaponListScreen` item click (via `weaponDetailLauncher`) | `weaponID`. Returns `caliber` for ammunition jump-to. |
| `ModDetailActivity` | `ModsListScreen` item click | `modID` |
| `ModPickerActivity` | `WeaponBuilderActivity` slot click | `parentID`, `slotID` |
| `AmmoDetailActivity` | `AmmunitionListScreen` item click | `id` |
| `BarterDetailActivity` | Multiple places (barter ref) | `barterID` |
| `CraftDetailActivity` | Multiple places (craft ref) | `craftID` |
| `GearDetailActivity` | `GearListScreen` item click | `id` |
| `HideoutStationDetailActivity` | `HideoutMainScreen` station click | `stationID` |
| `FleaItemDetail` | `FleaMarketScreen` item click, FCM price alert | `id`, `fromNoti?` |
| `QuestDetailActivity` | Multiple places (quest ref) | `questID` |
| `QuestInRaidActivity` | "In Raid" mode on Quest screen | mapID |
| `MedDetailActivity` | `MedicalListScreen` item click | `id` |
| `SkillDetailActivity` | `CharacterSkillsScreen` item click | `skillName` |
| `ServerStatusActivity` | Drawer, FCM server-status notification | `fromNoti?` |
| `TeamManagementActivity` | After accepting team invite via dynamic link | — |
| `GodActivity` | Base class only — never launched directly | — |

## Deep links

- **`https://thehideout.io/invite/*`** — handled by `NavActivity` intent filter. Goes through Firebase Dynamic Links (`Firebase.dynamicLinks.getDynamicLink(intent)`). If a dynamic link is found, shows a "Join Team?" dialog; accept calls `deepLink.acceptTeamInvite { ... }` and opens `TeamManagementActivity`.
- **FCM data messages** with `fromNoti=true` extras drive into:
  - `ServerStatusActivity` (server status notifications)
  - `NavActivity` with `trader=<id>` extra (trader restock — selects the appropriate drawer item)
  - `FleaItemDetail` with `id=<itemId>` (price alert)

## Back behavior

`NavActivity.onBackPressed()` does a cascade:
1. If drawer is open → close it.
2. If any of the many `*ViewModel.isSearchOpen` flags is true → close that search.
3. Otherwise: first press toasts "Press back again to exit", second press within 2s exits.

The rewrite should:
- Use Compose `BackHandler` blocks per screen for the search-close behavior.
- Use the Activity result API for the drawer-close behavior.
- Drop the double-back-to-exit pattern — Android already has its own behavior and it surprises users.

## Recommended navigation graph for the rewrite

Single activity, Compose Navigation with type-safe routes (kotlinx-serialization), one `NavHost` containing every screen including detail screens. Drawer remains a `ModalNavigationDrawer` (Material 3). Each route is a `@Serializable` data class. No more `Intent` extras.
