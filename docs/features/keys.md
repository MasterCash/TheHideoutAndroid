# Keys

Browse every key in EFT with map, location, and quest-usage info. Track which keys the user already has.

## Entry point

Drawer: "Keys" (`identifier 104`, route `keys`).

## Screen — `KeyListScreen`

Top bar:
- Title: "Keys"
- Search (toolbar) — filters on `Name`/`ShortName`/`Description`/map
- Sort (`UserSettingsModel.keySort`):
  - Name
  - Map
  - Price Low → High
  - Price High → Low

`LazyColumn` of `KeyCard`s, optionally grouped by map.

Each card:
- Icon
- Name + short name
- Map chip
- Cheapest buy price
- "Have" toggle (heart / check icon) — writes RTDB `users/{uid}/keysHave/{itemId} = true`
- Uses-remaining badge (`pricing.uses` from `ItemPropertiesKey`)

Tap → flea item detail. Long-press → "Add to Needed Items".

## Data sources

- `tarkovRepo.getItemsByType(ItemTypes.KEY): Flow<List<Item>>`
- `fsUser.value.keys: HashMap<String, Boolean>?` — current "have" set (Firestore), mirrored to RTDB `users/{uid}/keysHave`
- `UserSettingsModel.keySort: Int`

## ViewModel — `KeysViewModel : SearchViewModel`

- `items` flow from repo
- `sortBy` LiveData
- `keysHave` derived from `fsUser`

## Filters

Toggle "Show only keys I don't have" — hides items where `keysHave[id] == true`.

## Edge cases

- Keys without `Description` (rare datamined entries) — map chip blank.
- Keys with multiple uses (e.g. machinery key) — uses-remaining shown.
- "Keys" itemType also covers keycards and some markers.

## Premium gating

None.

## Acceptance criteria

- [ ] Sortable, searchable list of all keys.
- [ ] "Have" toggle persists to Firestore + RTDB.
- [ ] Map chip per key.
- [ ] Uses-remaining for keys with limited uses.
- [ ] Filter to hide owned keys.
- [ ] Sort persists across launches.
