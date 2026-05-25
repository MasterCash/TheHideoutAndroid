# Ammunition

Browse, search, sort, and compare every ammunition type in EFT, grouped by caliber.

## Entry points

- Drawer: "Ammunition" (`identifier 101`, default tag `ammunition/Caliber762x35`)
- Result from `WeaponDetailActivity` — that activity returns a `caliber` extra, and `NavActivity` navigates back to `ammunition/{caliber}` to show ammo for the weapon's caliber.
- Direct deep link via `ammunition/{caliber}` route.

## Screens

### `AmmunitionListScreen` (Compose, in `NavHost`)

Pager-based screen, one page per caliber tab.

#### Top bar (`MainToolbar` from `ui/common/Toolbars.kt`):
- **Title:** "Ammunition"
- **Search action** (icon: `Icons.Filled.Search`) — toggles `navViewModel.isSearchOpen`
- **Sort action** (icon: `ic_baseline_sort_24`) — opens MaterialDialog with single-choice list:
  1. Name (default)
  2. Price Low to High
  3. Price High to Low
  4. Damage
  5. Penetration
  6. Armor Effectiveness
  Selection persists to `UserSettingsModel.ammoSort: Int`.

#### Caliber tabs (`ScrollableTabRow`):
- One tab per caliber from `AmmoCalibers()` list (in `utils/Extensions.kt`).
- Tab label uses `getCaliberName(caliberKey)` to show human form (e.g. `Caliber762x35` → ".300 BLK").
- Indicator color: `Red400`. Selected: red; unselected: white.

#### Pager body (`HorizontalPager`):
- Each page is a `LazyColumn` of `AmmoCard`s, filtered by current caliber, sorted by `UserSettingsModel.ammoSort`.
- Items keyed by `ammo.id`, with `animateItemPlacement()`.

#### Empty state:
- While `data.isEmpty()` → `LoadingItem` (centered spinner from `ui/common/`).

#### Floating action button (when not searching):
- Icon: `icons8_ammo_100`.
- Tap → `showJumpDialog` (MaterialDialog list of all calibers); selection animates the pager to that page.

#### Search mode:
- Replaces toolbar with `SearchToolbar` (text field + close).
- Body becomes `AmmoSearchBody`: filters all ammo by `shortName` / `name` contains `searchKey`, sorted by `shortName`.
- Empty result → `EmptyText(stringResource(R.string.search_ammunition))`.

### `AmmoCard` (component)

Card height **72 dp**, full width, 1 dp border, 0 elevation.

Layout (`Row`, vertically centered):
1. **3 dp armor-effectiveness gradient column** — 6 horizontal bars (classes 1..6), filled with color from `ammo.getColor(classN)` (mapped to `Armor1`..`Armor6` palette; brighter = more effective).
2. **38×38 dp item icon** (`ammo.pricing?.getIcon()`).
3. **Name + price column** — `shortName` (subtitle1) + `SmallBuyPrice` component (cheapest buy).
4. **Damage column** — `ballistics?.damage` (h6) + "DAMAGE" caption.
5. **Penetration column** — `ballistics?.penetrationPower` rounded (h6) + "PEN" caption.

Tap → `AmmoDetailActivity` with extra `ammoID: String`.

### `AmmoDetailActivity` (legacy Activity, not Compose-native)

Per-ammo detail. Shows:
- Full ballistic stats (damage, penetration, fragmentation chance, ricochet chance, accuracy modifier, recoil modifier, initial speed, light/heavy bleed modifiers).
- Armor effectiveness table (one row per armor class, color-coded).
- Vendor list — best buy prices across traders + flea.
- Wiki link button.
- Related quests / barters / crafts that use this ammo.

## Data sources

- `tarkovRepo.getAllAmmo: Flow<List<Ammo>>` — Room DAO `AmmoDao.getAllAmmo` joined with pricing_table.
- `Application.ballistics: AmmoBallistics` — bundled JSON (`ammo_ballistics.json`) supplies ballistic curve data (drag, velocity falloff). Each `Ammo.ballistics` is looked up by ammo id.
- `UserSettingsModel.ammoSort: Int` — persisted sort selection.
- `searchKey` from `NavViewModel.searchKey` (shared with the host activity's search bar).

## State / ViewModel

- `AmmoViewModel` exists (`features/ammunition/viewmodels/AmmoViewModel.kt`) but the screen doesn't actually use it — current screen reads directly from `tarkovRepo`. This is one of the half-finished v2 starts; in the rewrite, move all reads into the VM.

## Edge cases

- Ammo with missing pricing (`pricing == null`) → icon falls back to ammo's `iconLink` from the bundled JSON; price line is blank.
- Ammo with no ballistics in `ammo_ballistics.json` → damage and penetration columns show null. (Rare — covers obscure modded calibers.)
- Caliber not in `AmmoCalibers()` list → tab isn't shown at all (items are filtered out).

## Premium gating

None. Fully available to free users.

## Acceptance criteria for parity

- [ ] One tab per caliber, scrollable, ordered as in `AmmoCalibers()`.
- [ ] Sort options match the six existing options; default is Name.
- [ ] Sort selection persists across launches.
- [ ] Search across ammo `name` and `shortName`, case-insensitive.
- [ ] FAB jumps to caliber via list dialog.
- [ ] AmmoCard shows the 6-class armor-effectiveness gradient on the left.
- [ ] Tapping a card opens detail; ammo id passed as nav arg.
- [ ] Detail screen shows ballistic stats, vendor prices, related quests/barters/crafts.
- [ ] Caliber deep-link works (`ammunition/Caliber762x35`).
- [ ] When opened from weapon detail with a caliber, scroll to that caliber's tab on launch.
