# Hideout

Tracker for the in-game player base ("Hideout"). Each station (Workbench, Generator, Bitcoin Farm, etc.) has multiple level upgrades; each level requires items, trader loyalty, skills, other stations, time. The user marks levels complete and the app shows current progress + what's needed for the next level.

## Entry points

- Drawer: "Hideout" (`identifier 108`, route `hideout`).
- From `HideoutStationDetailActivity` (when navigating between stations).
- From quest detail when a quest unlocks a station upgrade.
- Long-press on item from various screens → "Add to Needed Items" → counts toward hideout module requirements.

## Screens

### `HideoutMainScreen` (Compose, in `NavHost`)

`BottomSheetScaffold` with bottom navigation tabs:

| Tab | Route | Purpose |
|---|---|---|
| Modules | `HideoutScreens.Modules` | Per-station current state + next-level requirements |
| Crafts | `HideoutScreens.Crafts` | All hideout crafts (production) — what's craftable, profit calc |
| Items Needed | `HideoutScreens.Items` | Aggregated list of all items needed across remaining hideout modules |

#### Modules tab

`LazyColumn` of station rows. Each station card:
- Station icon + name + current level
- Progress bar to next level (% items obtained / total)
- Construction time + cost (estimated value from item prices)
- Required items chips — each tappable: tap = open item, long-press = add to needed-items
- Prerequisite badges: required other stations at level X, required trader level, required skill, required quest completion
- "Build" / "Mark Level Complete" button (gated until requirements met).

User can filter by status:
- Built
- Available to build (requirements met, items not collected)
- Locked (prerequisites not met)
- Not built

#### Crafts tab

All available hideout crafts (recipes). Filtered to crafts available at the user's current station levels by default; toggle to show all.

Each craft card:
- Recipe items in → output item
- Duration (hh:mm)
- Profit per hour (output price − input cost) / duration
- Station level required + status (have/need)

Sort options:
- Profit per hour (default)
- Profit per craft
- Duration
- Name

Tap → `CraftDetailActivity`.

#### Items Needed tab

Aggregated view of every item still needed across un-built hideout modules. Each row shows item icon, name, quantity needed vs have. Tap → flea detail. Long-press → +1 to "have" (writes RTDB `users/{uid}/items/{itemId}/has`).

### `HideoutStationDetailActivity`

Per-station full-screen detail. Shows all levels (1-4 usually, some go higher). For each level:
- Status — Built / Available / Locked / Not built
- Required items grid
- Required other stations
- Required traders
- Required skills
- Required quests
- Construction time + cost
- "Build" button when met

Subcomponents:
- `HideoutDetailModules.kt` — level rows
- `HideoutDetailCrafts.kt` — crafts unlocked at this station's various levels

## Data sources

- `hideoutList: Hideout` — bundled JSON (`hideout_modules.json` + `hideout_stations.json`) parsed at startup. Authoritative for module structure.
- `tarkovRepo.getAllCrafts(): Flow<List<Craft>>` — crafts indexed by station id.
- `tarkovRepo.getItemByID(ids)` — for required-items resolution.
- `fsUser: LiveData<FSUser?>` — completion state:
  - `progress.hideoutModules[moduleId].completed`
  - `progress.hideoutObjectives[objId].{completed, progress}` — per-required-item per-module progress
- RTDB `users/{uid}/items/{itemId}/has` — per-item have-count (shared with quests and Needed Items grid).
- RTDB `users/{uid}/hideoutModules/{id}/complete` — legacy completion (mirrors FSUser.progress.hideoutModules)
- RTDB `users/{uid}/hideoutObjectives/{id}/{completed, progress}` — legacy objective state

## State / ViewModel

`HideoutMainViewModel : SearchViewModel`:
- `stationsList` — the parsed hideout modules
- `craftsList` — all crafts
- `userData: LiveData<FSUser?>` — completion state
- `viewFilter: LiveData<HideoutFilter>` (BUILT / AVAILABLE / LOCKED / NOT_BUILT / ALL)
- `craftSort: LiveData<Int>` (mirrors `UserSettingsModel.craftSort`)
- Helpers to compute per-station status

## Build action flow

1. User taps "Build" on a station's available level.
2. App verifies requirements are met (items, station prereqs, trader levels, quest completion).
3. Writes to RTDB `users/{uid}/hideoutModules/{moduleId}/complete = true`.
4. Writes to Firestore `progress.hideoutModules.${moduleId}.completed = true` (with timestamp).
5. Subtracts the built items from the user's needed-items counts (since they no longer need them).
6. Logs analytics event.

## Game-edition seed

When a new user first appears, certain hideout modules are pre-built based on their `UserSettingsModel.userGameEdition`:
- **STANDARD**: nothing pre-built.
- **LEFT_BEHIND**: Stash level 2.
- **PREPARE_FOR_ESCAPE**: Stash level 3.
- **EDGE_OF_DARKNESS**: Stash level 4 + a few other modules.

(Verify exact list in `Hideout.kt` model and game-edition logic — TODO: appears to be handled inline in `HideoutStationDetailActivity`.)

## Edge cases

- Modules with no items required (e.g. some Stash levels) — instant-build.
- Modules requiring crafted items the user hasn't crafted yet — surfaced as "items needed" even if technically the user could craft them.
- Bitcoin Farm: requires GPUs which are notoriously expensive — separate Bitcoin Price calculator helps decide if it's worth building.
- Christmas Tree / event modules — only available in specific events; the JSON includes them but with `enabled` flags.
- Wipe reset — at new wipe, hideout state should reset. The app does NOT auto-reset on wipe; user must clear manually (TODO add wipe-reset action).

## Premium gating

None observed.

## Acceptance criteria for parity

- [ ] Three tabs: Modules, Crafts, Items Needed.
- [ ] Per-station card with progress bar, requirements, build button.
- [ ] Filter chips: Built / Available / Locked / Not Built.
- [ ] Crafts tab with profit-per-hour calc and sort options.
- [ ] Items Needed aggregates across all unbuilt modules.
- [ ] Long-press item adds to Have count.
- [ ] Build action writes Firestore + RTDB.
- [ ] Detail screen with full level breakdown.
- [ ] Pre-built modules per game edition.

## Rewrite notes

- Use the v2 Realm `HideoutStation` models — they have richer requirement modeling than the bundled JSON.
- The dual write (RTDB + Firestore) is unnecessary; pick Firestore.
- The "Items Needed" tab overlaps with the cross-cutting [Needed Items grid](flea-market.md#needed-items-tab-fleamarketneededscreen) — consolidate the two if possible.
- The cost-to-build calculation should use cached prices from the local DB, not Apollo.
