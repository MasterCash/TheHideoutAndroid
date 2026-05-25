# Gear

Browse armor, backpacks, rigs, eyewear, face cover, headsets, headwear, and tactical clothing. One drawer entry per category.

## Entry points

Drawer (expandable "Gear" section):
- `gear/Armor` (identifier 201)
- `gear/Backpacks` (identifier 202)
- `gear/Rigs` (identifier 203)
- `gear/Eyewear` (identifier 204)
- `gear/Facecover` (identifier 205)
- `gear/Headsets` (identifier 206)
- `gear/Headwear` (identifier 207)
- `gear/Clothing` (identifier 208) — **disabled** in current build

Also opens from related-items chips elsewhere.

## Screen — `GearListScreen(category, ...)`

Single screen, content varies by `category` argument.

### Top bar
- Title: category name ("Armor", "Backpacks", etc.)
- Search (toolbar)
- Sort (`UserSettingsModel.gearSort`):
  - Name
  - Price Low → High
  - Price High → Low
  - For armor: Class, then Durability
  - For backpacks/rigs: Slots, then Price
  - Weight (asc/desc)

`LazyColumn` of `GearCard`s.

### `GearCard` (by category)

**Armor / Helmet:**
- Image
- Name + short name
- Armor class badge (`armorClass` 0-6, colored from `Armor0`..`Armor6` palette)
- Durability + max durability
- Zones covered (chest/stomach/head zones)
- Material (Aramid / Ceramic / Steel / etc.) — affects repair
- Movement speed penalty
- Turn speed penalty
- Ergonomics penalty
- Buy price

**Backpack:**
- Image
- Name
- Capacity (slots) — derived from `Grids`
- Weight
- Buy price

**Rig:**
- Same as backpack PLUS armor info if armored rig
- Special layout visualization via `rigsList` (bundled `rig_images.json`) — shows the actual slot grid

**Eyewear / Facecover:**
- Image
- Name
- Blindness protection % (eyewear only)
- BlocksFaceCover / BlocksEyewear flags
- Buy price

**Headset:**
- Image
- Name
- Distortion / amplification stats
- Blocks face cover / headwear flags
- Buy price

## `GearDetailActivity`

Per-item detail screen. Sections:
- Header
- Full stats table (varies by category)
- For rigs: visual grid layout via `rig_images.json`
- For armored gear: protected zones diagram
- Vendor prices
- Related quests / barters / crafts
- Wiki link

## Data sources

- `tarkovRepo.getItemsByType(category-specific ItemTypes)`:
  - Armor → `ARMOR`
  - Backpacks → `BACKPACK`
  - Rigs → `RIG`
  - Eyewear → `GLASSES`
  - Facecover → `FACECOVER`
  - Headsets → `HEADSET`
  - Headwear → `HELMET`
- `rigsList: Rigs` — bundled `rig_images.json` for rig grid layouts.
- `UserSettingsModel.gearSort: Int`

## ViewModel — `GearViewModel : SearchViewModel`

Per-category fetched lazily. Sort state.

## Edge cases

- Items with `armorClass = 0` (none) — class chip omitted.
- Helmet + integrated face shield → both armor properties shown.
- Rigs without entry in `rig_images.json` → fallback to capacity-only display.
- Some items belong to multiple categories (armored rig in both Rigs and Armor list).

## Premium gating

None.

## Acceptance criteria

- [ ] One screen handles all 7 categories with category-specific cards.
- [ ] Search and sort per category.
- [ ] Sort persists.
- [ ] Detail screen renders correctly for each gear type.
- [ ] Rig grid layout matches the in-game visual.
- [ ] Armor class colored badges match the `Armor0..6` palette.
