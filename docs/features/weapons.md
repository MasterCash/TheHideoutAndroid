# Weapons

The largest feature in the app. Browse weapons by class, see detailed stats with their mod tree, build custom loadouts with the mod picker, and browse weapon mods directly.

## Sub-features

1. **Weapons list** (`WeaponListScreen`) — per-class
2. **Weapon detail** (`WeaponDetailActivity`) — single weapon stats + default mods
3. **Weapon mods catalog** (`ModsListScreen`) — every mod, with sorting
4. **Mod detail** (`ModDetailActivity`) — single mod stats
5. **Weapon builder** (`WeaponBuilderActivity`) — interactive mod builder
6. **Mod picker** (`ModPickerActivity`) — slot-aware mod chooser
7. **Weapon loadouts** (`WeaponLoadoutScreen`) — saved builds list

## Entry points

Drawer expandable "Weapons" section — 10 weapon-class sub-items (identifiers 301-310):
- Assault Rifles → `weapons/assaultRifle`
- Assault Carbines → `weapons/assaultCarbine`
- Grenades → `weapons/grenade`
- LMGs → `weapons/machinegun`
- Marksman Rifles → `weapons/marksmanRifle`
- Melee → `weapons/melee`
- Pistols → `weapons/pistol`
- Sniper Rifles → `weapons/sniperRifle`
- Shotguns → `weapons/shotgun`
- SMGs → `weapons/smg`

Plus:
- "Weapon Mods" (id 114, `weaponmods`) → `ModsListScreen`
- "Weapon Loadouts" (id 115, `weaponloadouts`) → `WeaponLoadoutScreen`

## Weapons list — `WeaponListScreen(classID)`

Top bar: title = class name, search, sort.

Sort options:
- Name
- Caliber
- Ergonomics
- Recoil (V/H separate or combined)
- Effective Distance
- Price

`LazyColumn` of weapon cards.

Each card:
- Image (default preset image if available)
- Name + short name
- Caliber chip (tap → opens `ammunition/{caliber}` route)
- Ergonomics
- Vertical recoil + horizontal recoil
- Fire rate (RPM)
- Effective distance
- Price

Tap → `WeaponDetailActivity` (uses an `ActivityResultLauncher` so it can return a caliber to navigate back to ammo).

## Weapon detail — `WeaponDetailActivity`

Per-weapon screen with **mod tree** rendering.

Sections:
- Header — image, name, caliber, full stat block
- Default preset — comes from `presetList.kt` (bundled JSON `weapon_presets.json`); shows what mods come pre-attached
- Mod slots — tree of all slots (Muzzle, Barrel, Mount, etc.), each showing the default mod and what other mods can fit
- Mod picker — tap a slot to open `ModPickerActivity` filtered to mods that fit
- Compatible ammunition — list with damage/pen chips, tap → ammo detail
- Recoil/ergonomics simulation — adjusts as mods are swapped
- "Build" button → opens `WeaponBuilderActivity` pre-loaded with default preset
- Vendor prices
- Related quests / barters / crafts
- "Find" caliber → returns to caller with caliber extra

## Weapon mods — `ModsListScreen`

Searchable list of every mod. Sortable by:
- Name
- Type (parent slot class)
- Ergonomics modifier
- Recoil modifier
- Accuracy modifier
- Price

Filter chips per parent type (Muzzle, Stock, Pistol Grip, Sight, etc.).

`UserSettingsModel.modPickerShowAvailable` toggle — when on, hides mods the user can't currently buy (trader level / quest gate).

Tap → `ModDetailActivity`.

## Mod detail — `ModDetailActivity`

Single mod stats: name, type, ergonomics modifier, recoil modifier, accuracy modifier, blocks-slot list, child slots (what attaches further), parent (what it attaches to).

Vendor prices, related quests.

## Weapon builder — `WeaponBuilderActivity`

The most complex screen.

Layout:
- Top: live preview of weapon stats (Ergonomics, Recoil V/H, Velocity, MOA, Weight, Cost) as you swap mods
- Mod tree as an indented list of slots
- Tap a slot → `ModPickerActivity(parentID, slotID)`
- "Save Build" → opens dialog for name → Firestore `loadouts/{newId}` (model `WeaponBuildFirestore`)
- "Reset to default" — reload default preset

ViewModel — `WeaponBuilderViewModel`:
- `weapon: Weapon` (loaded from `tarkovRepo.getWeaponByID(weaponID)`)
- `mods: MutableMap<String, Item?>` — slotId → installed mod
- `stats: LiveData<WeaponBuildFirestore._Stats>` — computed every mod change
- `save(name): String` — writes to Firestore, returns new loadout id

`WeaponBuild.kt` has stat-aggregation helpers.

## Mod picker — `ModPickerActivity(parentID, slotID)`

Reusable: opens whenever a mod-replaceable slot is tapped (from `WeaponDetailActivity` or `WeaponBuilderActivity`).

- Filtered to mods whose `Slots` JSON includes the requested `slotID`
- Same sort + availability filter as `ModsListScreen`
- Tap → returns selected mod id as activity result
- "Remove mod" option (returns null/empty)

ViewModel — `ModPickerViewModel`:
- `mods` flow from `tarkovRepo.getAllItemsSlots(slotID)`
- `availabilityFilter` flag

## Loadouts — `WeaponLoadoutScreen`

Lists saved builds (Firestore `loadouts` where `uid == currentUid`). Per build:
- Weapon image
- Name (user-given)
- Stats summary (ergo, recoil, velocity, cost)
- Tap → open in `WeaponBuilderActivity` for edit
- Long-press → rename / delete

"Build new" button → opens weapon picker → opens `WeaponBuilderActivity` with default preset.

ViewModel — `WeaponLoadoutViewModel : SearchViewModel`:
- `loadouts: LiveData<List<WeaponBuildFirestore>>` — Firestore snapshot listener
- Search across name / weapon name

## Data sources

- `tarkovRepo.getWeaponsByClass(classID)` — Room
- `tarkovRepo.getWeaponByID(id)` — Room
- `tarkovRepo.getAllItemsSlots(slotID)` — Room (mods matching a slot)
- `Item.Slots: List<Weapon.Slot>` — slot tree on each item
- `Application.presets: WeaponPresets` — bundled `weapon_presets.json`
- Firestore `loadouts` collection — saved builds

## Premium gating

- **Number of saved loadouts** — possibly limited to N for free users (verify).
- Otherwise fully free.

## Edge cases

- Weapons without a default preset (uncommon datamined entries) — show with no mods attached.
- Recoil / ergonomics calculations sum mod modifiers; some interactions are clamped (negative ergonomics floored at 0).
- A mod can have child slots — mod picker handles recursion.
- "Conflicting items" — some mods conflict; not yet enforced in builder (TODO).
- Default preset's MOA/velocity differs from weapon's base values — preset is authoritative.

## Acceptance criteria

- [ ] List view per weapon class (10 classes).
- [ ] Detail view with mod tree and stats.
- [ ] Mod catalog with search/sort/filter.
- [ ] Builder with live stat update.
- [ ] Save builds to Firestore.
- [ ] Loadouts list with rename/delete.
- [ ] Mod picker reusable from multiple screens.
- [ ] Mod-availability filter.
- [ ] Caliber chip on weapon detail navigates back to ammunition screen.
- [ ] Default preset loaded correctly per weapon.

## Rewrite notes

- The mod tree code is the most complex part of the app; consider modeling slots as a proper tree in Realm rather than the current `Slots: List<Slot>` JSON.
- `WeaponBuilderActivity` is a separate activity launched by intent — convert to Compose Nav destination.
- Stat calculations should be pure functions, easily unit-testable.
- `WeaponBuildFirestore` model is decent; keep it.
