# Barters

Trader barter recipes — exchange one set of items for another. Reached via item links and trader screens; no dedicated drawer entry.

## Entry points

- From `TraderScreen` (trader's barters tab)
- From `FleaItemDetail` "required by barters" section
- From `QuestDetailActivity` (taskUnlock chains)

## Screen — `BarterDetailActivity`

Per-barter detail.

Sections:
- Header — trader portrait, "Barter at LL{level}" subtitle, task-unlock chip if any
- **Required items** grid — icons + counts + total value
- "→" separator
- **Reward items** grid — icons + counts + total value
- **Savings calculation** — `(reward total flea value) − (required items cost)` = net profit (or loss)
- Per-required-item: tap → flea detail, long-press → add to Needed Items, "have/need" badge
- Favorite toggle — adds barter id to `Favorites.barters: IntSet`
- "Active" / "Locked" status — based on user's trader level + quest completion

## Data sources

- `tarkovRepo.getBartersWithItemID(id)` — find barters containing an item
- `tarkovRepo.getAllBarters()` — full list
- `Favorites.barters: StorageSetting<IntSet>` — favorite barter ids (note: barter id is stringly-int from Tarkov.dev; favorites coerce to Int)
- `fsUser` for needed-items state and trader level (via `UserSettingsModel.{trader}Level`)

## Edge cases

- Barters where one required item is a quest item — visualization differs (quest-only items don't have flea prices).
- Some barters require `dogTags` of specific levels — represented as item with attributes.
- Bundle items (case-in-case) — recursive value calc.
- Repeatable vs. one-time barter — currently not distinguished in UI.

## Premium gating

None.

## Acceptance criteria

- [ ] Detail layout: required → reward grid with totals.
- [ ] Savings / profit calculation visible.
- [ ] Add required items to Needed Items.
- [ ] Favorite toggle persists.
- [ ] Lock/active state from user trader level.
- [ ] Tap items navigates to flea detail.
