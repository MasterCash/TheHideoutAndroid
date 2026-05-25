# Medical

All medical items in EFT: meds, painkillers, surgical kits, stims (when they have medical effects).

## Entry point

Drawer: "Medical" (`identifier 105`, route `medical`).

## Screen — `MedicalListScreen`

Top bar:
- Title: "Medical"
- Search (toolbar)
- Sort: Name / Price / Use Time / HP Restored / Effects

`LazyColumn` of `MedCard`s.

Each card:
- Icon
- Name
- HP restored (`MaxHpResource`) chip
- Use time chip
- "Cures" badges (Light Bleeding, Heavy Bleeding, Fracture, Pain, Contusion, Tremor — from `effects_damage` JSON)
- Buy price (cheapest vendor)

Tap → `MedDetailActivity`.

## `MedDetailActivity`

Per-item detail:
- Header (image, name, weight, slots)
- Effects table — what it cures/buffs, with icons
- Use time, HP restored, HP cost (for bleed cures)
- Vendor prices
- Related quests / barters / crafts
- Wiki link

## Data sources

- `tarkovRepo.getItemsByType(ItemTypes.MED)` — Room
- `Item.effects_health: JSONObject?` and `Item.effects_damage: JSONObject?` — parsed from BSG raw `items.json`
- `Application.stims: Stims` — bundled `stims.json` for additional stim metadata

## Edge cases

- "Cures" parsing uses JSON keys (`"LightBleeding"`, `"HeavyBleeding"`, `"Fracture"`, `"Pain"`, `"Intoxication"`, `"Contusion"`). Mapping defined in `Item.getBuffs()`.
- Stims have richer effect data via `Item.StimulatorBuffs` (string id) cross-referenced with `stims.json`.
- Some items have both heal AND damage effects (e.g. fresh wound from CMS) — both shown.

## Premium gating

None.

## Acceptance criteria

- [ ] Sortable list of all medical items.
- [ ] Cures badges per item.
- [ ] HP restored / use time shown prominently.
- [ ] Detail screen with full effect breakdown.
- [ ] Search.
