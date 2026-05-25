# Item Picker

Generic activity-result-based picker reused by several features (weapon builder, sensitivity calculator, damage simulator, custom-map-marker linkage).

## Entry point

Not user-facing. Launched via `Intent` from other features.

## Activity — `PickerActivity`

Theme: `Theme.TheHideout.Launcher.NoActionBar` (so it appears as a dialog-ish full screen on top of the caller).

### Intent extras

| Extra | Type | Required | Meaning |
|---|---|---|---|
| `type` | `String` (`"ammo"`, `"helmet"`, `"armor"`, `"weapon"`, `"item"`, ...) | Yes | Which category to show |
| `caliber` | `String?` | No | If set, filter ammo to this caliber |
| `multi` | `Boolean` | No (default false) | Allow multi-select |
| `parent` | `String?` | No | For mod pickers — parent slot |

### UI

- Top bar with category-aware title and back button.
- Search field (always visible).
- `LazyColumn` of items matching the filter.
- For each item: icon + name + cheapest price + tap to select.
- If `multi`: checkbox per row + bottom "Done" button returning the set.

### Activity result

`setResult(RESULT_OK, Intent().apply { putExtra("item", selectedItem as Serializable) })` — caller deserializes from the result.

For multi-select: extras `items: List<Item>` (also Serializable).

## ViewModel — `PickerViewModel`

- `type: String` from intent
- `items: LiveData<List<Item>>` — selected via `TarkovRepo` based on type
- `searchKey: LiveData<String>`
- `selected: MutableLiveData<Set<String>>` (multi)

## Use sites

| Caller | What it picks |
|---|---|
| `SensitivityCalculatorScreen` | Helmet or armor (separate launches) |
| `CalculatorMainActivity` | Character templates, armor, helmet, ammo |
| `WeaponBuilderActivity` (indirectly via `ModPickerActivity`) | Mods for a slot |
| `WidgetPickerActivity` | Item to pin to home-screen widget |

## Edge cases

- `type` not recognized → empty list + error.
- Search across `Name` + `ShortName`.
- Same icon size and price formatting as flea screens for consistency.

## Premium gating

Inherits from caller; not gated itself.

## Acceptance criteria

- [ ] Single reusable picker per item category.
- [ ] Search.
- [ ] Single + multi-select.
- [ ] Returns selection via activity result.
- [ ] Sub-filters (caliber for ammo, slot for mods).

## Rewrite notes

- In a single-activity Compose Nav app, this becomes a "picker" composable destination returning a value via `SavedStateHandle` or a navigation result.
- Replace `Serializable` extras with parcelable + `@Parcelize`, or use Compose Nav's typed args entirely.
