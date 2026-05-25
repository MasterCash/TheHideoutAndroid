# Bosses

Browse all map bosses (Killa, Reshala, Tagilla, etc.) with HP per body part, equipment, spawn chance, spawn location.

## Entry point

Drawer: "Bosses" (id 117, route `bosses`).

## Screen — `BossesListScreen`

`LazyColumn` of boss cards.

Each card:
- Boss name + portrait
- Total HP
- Per-body-part HP bars (head, thorax, etc.)
- Map(s) where they spawn — chips
- Spawn chance % per map
- Equipment items — grid of icons (helmet, armor, primary, secondary)
- Loot they typically carry

Search filter by name.

Sort by name or by spawn chance.

## Data sources

- `apolloClient.query(BossesQuery())` — loaded on screen open (no local cache wired in v1 path)
- For map context: cross-referenced with `MapsQuery()` results to get spawn chance/location

## Premium gating

None.

## Edge cases

- Bosses on multiple maps — show all locations.
- Boss escorts (e.g. Reshala's guards) — shown as nested mini-cards.
- Event-only bosses (Cultists during certain times) — included in API; UI doesn't differentiate.
- New bosses post-data-snapshot — picked up from Apollo automatically.

## Acceptance criteria

- [ ] List of all bosses with HP breakdown.
- [ ] Map and spawn chance per boss.
- [ ] Equipment grid.
- [ ] Tap → boss detail (TODO: verify whether detail screen exists separately).
- [ ] Search and sort.

## Rewrite notes

- The current screen calls Apollo on every screen open — add Realm caching.
- Boss "items" field is a flat list of item ids; resolve to names via local Room/Realm.
