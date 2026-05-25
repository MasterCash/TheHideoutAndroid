# Theming

The app is **dark-mode only** (`AppCompatDelegate.setDefaultNightMode(MODE_NIGHT_YES)` in `Application.onCreate`). Two Compose themes ship — Material 2 (`HideoutTheme` in `ui/theme/`) used by most screens, and Material 3 (`ui/theme3/`) used by newer v2 screens. The rewrite should pick Material 3 and drop M2.

## Color palette

### Brand & accent (Material 2)

| Token | Hex | Used for |
|---|---|---|
| `Red400` | `#EF5350` | Premium banner, M2 `primaryVariant` / `secondary` |
| `Red500` | `#F44336` | M2 light theme primary |
| `Red700` | `#D32F2F` | M2 light primaryVariant |
| `Green500` | `#4CAF50` | Snackbars, "OK" / completed states |
| `Pink500` | `#E91E63` | Various accents |
| `Amber500` | `#FFC107` | Warnings |
| `Blue400` | `#42A5F5` | Highlights |
| `ToolBlue` | `#3498DB` | Tools section accent |

### Dark surface palette

| Token | Hex | Used for |
|---|---|---|
| `DarkGrey` / `DarkPrimary` | `#1F1F1F` | M2 `primary` (so the toolbar is dark grey, not red) |
| `DarkerGrey` | `#101010` | Card backgrounds for very-dark sections |
| Scaffold drawer scrim | `#FF121212` | Dim behind drawer |
| Status bar | `MaterialTheme.colors.primary` (= `DarkGrey`) | Set via `accompanist-systemuicontroller` |

### Item background colors (Tarkov item rarity)

EFT items have a `backgroundColor` field from the BSG API; each maps to a dim background tile. These are exposed as both Compose `Color`s in `ui/theme/Color.kt` AND as user-overridable `intPref`s in `UserSettingsModel` (`itemColorBlue`, `itemColorGrey`, etc.) so the user can recolor each rarity in Settings.

| BSG value | Color | Hex (default) |
|---|---|---|
| `blue` | `itemBlue` | `#222A2F` |
| `grey` | `itemGrey` | `#1B1C1C` |
| `red` | `itemRed` | `#311B18` |
| `orange` | `itemOrange` | `#201813` |
| `default` | `itemDefault` | `#383A3A` |
| `violet` | `itemViolet` | `#261F29` |
| `yellow` | `itemYellow` | `#313122` |
| `green` | `itemGreen` | `#181F11` |
| `black` | `itemBlack` | `#181919` |

The lookup is in `Extensions.kt` (`String.color()` extension). In the rewrite, expose these as a `Map<ItemBackgroundColor, Color>` in the theme.

### Armor class colors (HUD-style 0–6 gradient)

| Token | Hex | Class |
|---|---|---|
| `Armor0` | `#CE0B04` | 0 (none) |
| `Armor1` | `#DC3B07` | 1 |
| `Armor2` | `#EA6C0A` | 2 |
| `Armor3` | `#F99D0E` | 3 |
| `Armor4` | `#C0B825` | 4 |
| `Armor5` | `#86D43D` | 5 |
| `Armor6` | `#4BF056` | 6 |

Used in `GearListScreen`, `CalculatorMainActivity`, `SensitivityCalculatorScreen` to color armor stat chips.

### Server-status colors

| Token | Hex | Status code |
|---|---|---|
| `StatusBlue` | `#90C1EB` | `0` (OK) |
| `StatusRed` | `#D42929` | `3` (Down) |
| `StatusOrange` | `#CA8A00` | `2` (Degraded) |
| `StatusGreen` | `#70B035` | `1` (Updating) |

`ServerStatus.currentStatusColor()` returns the right `Color` for the current status.

### Ping color ramp (server-ping tool)

In `tarkovapi/Colors.kt`:

| Token | Hex | Ping band |
|---|---|---|
| `Ping0` | `#43A047` | 0 ms |
| `Ping80` | `#66BB6A` | <80 ms |
| `Ping100` | `#8BC34A` | <100 ms |
| `Ping200` | `#FFC107` | <200 ms |
| `Ping300` | `#FF9800` | <300 ms |
| `Ping400` | `#FF5722` | <400 ms |
| `Ping500` | `#F44336` | >=500 ms |

### Misc

- `BorderColor` `#4A5154` — borders on cards and item slots
- `DividerDark` `#1F000000` / `DividerDarkLighter` `#19000000` — list dividers

## Typography

Custom font family **Bender** (already-licensed, in `res/font/bender*`) — the official EFT typeface. Defined in `ui/theme/Type.kt`:

| Weight | File |
|---|---|
| Light + italic | `bender_light.ttf`, `bender_light_it.ttf` |
| Normal + italic | `bender.ttf`, `bender_it.ttf` |
| Medium / Bold + italic | `bender_bold.ttf`, `bender_bold_it.ttf` |
| Black + italic | `bender_black.ttf`, `bender_black_it.ttf` |

The Compose `Typography` overrides body1, body2, h3..h6, subtitle1, subtitle2, caption, button (sizes mostly stock Material; font is always Bender). Use the same family in the rewrite.

The `bender_bold` font is **manually applied** to every drawer item in `Drawer.kt` (`typeface = benderFont`). MaterialDrawer doesn't read the Compose theme.

## Shapes

`ui/theme/Shape.kt` (not shown but minimal) — mostly defaults. Cards use slight rounding (4 dp).

## Material 3 theme (`ui/theme3/`)

Defined for v2 screens (paywall, some dialogs). Color palette is similar but uses M3 token names. Status bar is set via `Activity.window.statusBarColor` directly in some places.

The `PremiumPusherActivity` uses `Theme.Material3.Dark.NoActionBar` as its base XML theme (see `AndroidManifest.xml`).

## XML themes

Several `style` resources defined in `res/values/styles.xml` (not shown here):

| Style | Used by |
|---|---|
| `Theme.TheHideout.Launcher` | Application default (splash compat) |
| `Theme.TheHideout.Launcher.NoActionBar` | Most activities |
| `Theme.TheHideout.Settings` | `SettingsActivity` |
| `Theme.TheHideoutOS` | OSS licenses screens |
| `LoginTheme2` | FirebaseUI inline sign-in |
| `Theme.Material3.Dark.NoActionBar` | Premium paywall |

The launcher theme uses the splash-screen compat library (`androidx.core.core-splashscreen`).

## System bars

Set via Accompanist `systemUiController`:
- Status bar = `MaterialTheme.colors.primary` (`DarkGrey`) in most places.
- Some screens (Maps, Premium) set transparent or custom colors.

The rewrite should use Compose's new system-bars APIs (or `androidx.core.view.WindowInsetsControllerCompat`) since Accompanist is deprecated.

## Localization

Strings in `res/values/strings.xml` (English) and `res/values-en-rUS/strings.xml`. The `UserSettingsModel.languageSetting` enum lists English, French, German, Polish, Russian, Turkish — but the resource folders for FR/DE/PL/RU/TR don't exist yet (README says "in progress of localizing"). Locale is applied via `GodActivity.attachBaseContext()` (TODO verify by reading `GodActivity`).

In the rewrite, plan for these locales; keep string ids stable so existing in-progress translations can be carried over.

## Recommendations

1. **Material 3 only.** Drop the M2 theme entirely.
2. **Dynamic-color opt-out.** EFT brand is red — do not use Material You wallpaper colors. Force the static palette.
3. **Single source of truth for item background colors.** Right now the same hex values live in `ui/theme/Color.kt` AND `UserSettingsModel`. Move to a single `Theme` data class read from settings.
4. **Bender font, same weights.** Keep it.
5. **Drop the `compose.theme` legacy package** — `ui/theme/Color.kt` is in package `com.austinhodak.thehideout.compose.theme` while the file path says `ui/theme/`. Pick one.
