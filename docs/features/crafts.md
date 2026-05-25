# Crafts

Hideout crafting recipes — turn input items into output items over a duration at a hideout station. Like barters but with a time cost.

## Entry points

- From `HideoutMainScreen` "Crafts" tab
- From `FleaItemDetail` "required by crafts" section
- From `QuestDetailActivity` `craftUnlock` rewards
- From `HideoutStationDetailActivity` per-level crafts list

## Screen — `CraftDetailActivity`

Per-craft detail.

Sections:
- Header — station icon + name + level required, duration chip (`hh:mm:ss`)
- Required items grid (with have/need badges, tappable to flea detail, long-press → Needed Items)
- "→" separator
- Reward items grid
- **Profit calculation:**
  - Cost = sum of input flea values
  - Reward value = sum of output flea values
  - Profit per craft = reward − cost
  - Profit per hour = profit / duration
- Task-unlock chip if any (tap → quest)
- Favorite toggle — `Favorites.crafts: StringSet`
- Required quest items (`requiredQuestItems`) — separate section for items you must have but aren't consumed
- Status — Available (station built at required level) / Locked (station not yet built)

## Data sources

- `tarkovRepo.getCraftsWithItemID(id)`
- `tarkovRepo.getAllCrafts()`
- `Favorites.crafts: StorageSetting<StringSet>` — favorite craft ids
- `fsUser.progress.hideoutModules` for availability

## Sort options (when listed in `HideoutMainScreen.crafts`)

`UserSettingsModel.craftSort: Int`:
- 0: Profit per hour (default)
- 1: Profit per craft
- 2: Duration (asc)
- 3: Duration (desc)
- 4: Name

## Edge cases

- Crafts with `requiredQuestItems` — these don't get consumed; user just needs to have them.
- Crafts that produce multiple of an item — output quantity shown explicitly.
- Bitcoin Farm craft — special-cased? (verify; the Bitcoin tab has its own profit calc).
- Crafts in stations that have multiple levels — appear at all unlocked levels with same id but different `level` constraint.

## Premium gating

None.

## Acceptance criteria

- [ ] Detail layout matches barter pattern (required → reward grid).
- [ ] Profit per hour calculation.
- [ ] Favorite toggle persists.
- [ ] Station-level lock state.
- [ ] Add required items to Needed Items.
- [ ] Sort options when listed in hideout crafts tab.
