# Provisions

Food and drink items. Used for character energy / hydration management; some are also quest items.

## Entry point

Drawer: "Provisions" (`identifier 112`, route `food`).

## Screen — `ProvisionListScreen`

Top bar:
- Title: "Provisions"
- Search
- Sort: Name / Energy / Hydration / Price

`LazyColumn` of cards.

Each card:
- Icon
- Name
- Energy gain chip (green positive, red negative)
- Hydration gain chip
- "Units" remaining (e.g. crackers in a pack)
- Buy price

Tap → flea detail. (No dedicated provision detail activity; uses generic `FleaItemDetail`.)

## Data sources

- `tarkovRepo.getItemsByType(ItemTypes.FOOD)` OR `ItemTypes.PROVISION` (verify which)
- Food/drink properties come from BSG `_props.foodUseTime`, `_props.foodEffectType`, `_props.MaxResource` (units), `effects_health` (energy/hydration values)

## Edge cases

- Items that give negative energy (e.g. some alcohols) — chip is red.
- Multi-use items (vodka, slickers) show units remaining.
- Some "provisions" are actually only quest-item food (mayonnaise) — still listed.

## Premium gating

None.

## Acceptance criteria

- [ ] List of all food/drink items.
- [ ] Energy and hydration chips per item.
- [ ] Multi-use unit count shown.
- [ ] Search and sort.
- [ ] Tap goes to flea detail.
