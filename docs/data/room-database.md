# Room Database (v1 cache)

The primary local cache that ~90% of features read from. Named `hideout-database`, defined in `tarkovapi/.../room/AppDatabase.kt`. Built from a checked-in seed asset (`hideout_database_66.db`) so a fresh install has a populated DB immediately.

In the rewrite: pick **either** Room or Realm — currently both ship and only Realm has the newer schema. If you stick with Room, this layout is workable but needs schema rationalization.

## Configuration

```kotlin
Room.databaseBuilder(appContext, AppDatabase::class.java, "hideout-database")
    .createFromAsset("hideout_database_66.db")     // seed DB from assets
    .fallbackToDestructiveMigration()              // schema bump wipes data
    .addCallback(callback)                         // see below
    .build()
```

- **Version:** 66 (Apr 2024-era schema). The asset filename includes the schema version (`hideout_database_62.db`, `_63`, `_64`, `_66` are all checked in — only `_66` is loaded; the others are historical seeds for migration testing).
- **Migrations:** none. Bumping `version` destroys the local DB and re-seeds from the asset. This is acceptable because Tarkov data wipes seasonally anyway.
- **Schema export:** `tarkovapi/schemas/` (kapt arg `room.schemaLocation`).

### The `Callback`

`AppDatabase.Callback` (in `AppDatabase.kt`) runs on `onCreate` and `onDestructiveMigration`. It loads `res/raw/items_081023.json` (a snapshot of BSG's `items.json` from Oct 2023) and walks it, populating the **items, ammo, weapons, mods** tables via `itemDao.insertAll(...)` etc. **Pricing is NOT seeded** — fresh installs show items with `pricing = null` until `PriceUpdateWorker` runs.

`onDestructiveMigration` also wipes `SharedPreferences.tarkov / lastPriceUpdate` so the next sync runs immediately.

The bundled JSON file (`items_081023.json` — older `items_011223.json` also exists) is BSG's raw item dictionary; the JSON-to-Entity converters live in `tarkovapi/utils/Extensions.kt` (`toItem()`, `toAmmoItem()`, `toWeapon()`, `toMod()`).

## Entities

| Entity | Table | Source |
|---|---|---|
| `Item` | `items` | Seeded from `items_081023.json`; not refreshed from network |
| `Ammo` | `ammo` | Seeded; refreshed separately by sync |
| `Weapon` | `weapons` | Seeded; not refreshed |
| `Mod` | `mods` | Seeded; not refreshed |
| `Quest` | `quests` | Synced from `QuestsQuery` (Tarkov.dev) |
| `Barter` | `barters` | Synced from `BartersQuery` |
| `Craft` | `crafts` | Synced from `CraftsQuery` |
| `Trader` | `traders` | Bundled, mostly static (level definitions) |
| `Price` | `pricing_table` | Synced from `ItemsByTypeQuery(any)` every `dataSyncFrequency` |

**The price split.** Prices are NOT stored on `Item`. They live in `pricing_table` (Price.kt: `id PK + pricing: Pricing JSON + updated: String`). Item DAOs JOIN to pricing_table at query time:
```sql
SELECT *, (SELECT pricing FROM pricing_table WHERE pricing_table.id = items.id) AS pricing FROM items
```
This way the price refresh only writes `pricing_table` and items don't have to be re-inserted. Reasonable pattern; keep it in the rewrite if staying on Room.

### Item entity (`Item.kt`)

Heavy table with one column per BSG `_props` field. Highlights:

- PK: `id` (BSG item ID — 24-char hex)
- `itemType: ItemTypes?` — one of `NULL, NONE, AMMO, ARMOR, BACKPACK, FACECOVER, GLASSES, GRENADE, GUN, HEADSET, HELMET, KEY, MED, MELEE, MOD, PROVISION, RIG, STIM, WEARABLE, WEAPON, FOOD, NOFLEA`
- `parent: String?` — BSG parent category ID (for filtering whole categories)
- `Name`, `ShortName`, `Description` — display strings (capitalized to mirror BSG casing — Room column names)
- Physical: `Weight, Width, Height, StackMaxSize, BackgroundColor, Rarity, SpawnChance, RepairCost, Durability, MaxDurability, DiscardLimit`
- Armor fields: `Slots, BlocksEarpiece..BlocksArmorVest, armorClass, speedPenaltyPercent, mousePenalty, weaponErgonomicPenalty, armorZone, Indestructibility, headSegments, FaceShieldComponent, FaceShieldMask, HasHinge, DeafStrength, BluntThroughput, ArmorMaterial, BlindnessProtection, Grids, RigLayoutName`
- Mod fields: `Accuracy, Recoil, Loudness, EffectiveDistance, Ergonomics, Velocity, RaidModdable, ToolModdable, SightingRange, muzzleModType`
- Medical fields: `medUseTime, medEffectType, MaxHpResource, hpResourceRate, StimulatorBuffs, effects_health, effects_damage` (the last two are `JSONObject` via type converter)
- `pricing: Pricing?` — joined from `pricing_table` at query time, NOT stored on the row

Implements `Serializable` (used for activity-to-activity passing — TODO replace with Parcelable + nav args).

### Pricing model (`Price.kt` / `Pricing.kt`)

`Pricing` data class fields:
- `id, name, shortName, basePrice, avg24hPrice, low24hPrice, high24hPrice, lastLowPrice, changeLast48h, changeLast48hPercent, lastOfferCount, updated`
- `iconLink, gridImageLink, baseImageLink, inspectImageLink, image512pxLink, image8xLink`
- `width, height, types, wikiLink, sellFor: List<BuySellPrice>?, buyFor: List<BuySellPrice>?, properties: Map<String, Any?>?`
- `BuySellPrice` has `source, price, priceRUB, currency, requirements: List<Requirement>?` (the requirements field holds flea level / trader level / quest unlock)

The `Pricing.kt` file is the **richest item view** in the app. Most features use `Item.pricing.*` rather than Item fields directly because Pricing is the live, network-derived view.

### Quest entity (`Quest.kt`)

Defined above. Note `id: String` (BSG 24-char id, NOT the integer Tarkov.dev tarkovDataId). `objective: List<QuestObjective>` stored as JSON via type converter.

`QuestObjective` types include kill, collect, pickup, key, place, mark, locate, find, reputation, warning, skill, survive — corresponding to BSG's quest condition types (NOT the Tarkov.dev typed objective union which is richer).

### Trader entity (`Trader.kt`)

Per-trader level definitions (level requirements, restock time). The actual trader cash-offers are NOT in Room v1 — they're queried live via Apollo on the `TraderScreen`.

## DAOs (read API)

| DAO | Notable queries |
|---|---|
| `AmmoDao` | `getAllAmmo()`, `getAmmo(id)`, `getAmmoByCaliber(caliber)` |
| `BarterDao` | `getAllBarters()`, `getBartersWithItemID(id)` (LIKE-search on the JSON columns), `nukeTable()` (used at sync time — barters are fully replaced) |
| `CraftDao` | `getAllCrafts()`, `getCraftsWithItemID(id)` |
| `ItemDao` | `getByID(id)`, `getByID(List<id>)`, `getByType(ItemTypes)`, `getByTypes(List<ItemTypes>)`, `getByTypesArmor`, `getWhereContainsItem`, `getAllItems()` (lean projection — only Name/ShortName/icons/pricing), `getAllItemsOnce()`, `getAllItemsSlots(id)` |
| `ModDao` | `getAllMods()`, `getModsForSlot(id)` (LIKE on `Slots` JSON column), `getByID(id/ids)`, `getByParent(id/ids)` |
| `PriceDao` | `insert(price)`, `insertAll(prices)`, `count()` — minimal; rest is JOINed |
| `QuestDao` | `getAlLQuests`, `getQuestsWithItemID(id)`, `getQuestWithObjectiveID(id)`, `getQuestByID(id)`, `isQuestRequiredForKappa(id)` (hardcoded to quest id `'195'` — the Kappa container quest), `numOfQuests()` |
| `TraderDao` | `getTrader(name)`, `updateTrader(level, name)` (overrides level locally) |
| `WeaponDao` | `getWeaponsByClass(classID)`, `getGrenades()` (parent `543be6564bdc2df4348b4568`), `getMelee()` (parent `5447e1d04bdc2dff2f8b4567`), `getWeapon(id)`, `getAllWeapons()` |

All read methods return `Flow<...>` and re-emit on table change.

**The `LIKE :id` pattern** for barters/crafts/quests/mods is searching JSON columns for an item ID substring. This is fragile (will false-positive on a 24-char hex collision but in practice doesn't). The rewrite should either:
- Properly model the relations (join tables `barter_items`, `quest_objective_items`, etc.) and use FTS, or
- Move to Realm where it's a proper relation.

## TarkovRepo (the canonical entry point)

`TarkovRepo` wraps every DAO with named methods that features inject. The view-models never inject DAOs directly. Examples:

```kotlin
fun getAllItems(): Flow<List<Item>>
fun getItemsByType(type: ItemTypes): Flow<List<Item>>
fun getItemByID(id: String): Flow<Item>
fun getQuestsWithItemID(id: String): Flow<List<Quest>>
fun getBartersWithItemID(id: String): Flow<List<Barter>>
fun getCraftsWithItemID(id: String): Flow<List<Craft>>
fun isPriceDaoEmpty(): Boolean
// ...
```

Keep this pattern. It's the only abstraction the features rely on, so swapping Room→Realm only requires reimplementing `TarkovRepo`.

## Type converters

`tarkovapi/.../room/Converters.kt` uses Gson to serialize:
- `Pricing` ↔ JSON
- `List<Weapon.Slot>`, `List<Grid>`, `List<String>`, `List<Int>` ↔ JSON arrays
- `QuestRequirement`, `List<QuestObjective>` ↔ JSON
- `TraderFragment`, `Map<String, ...>` ↔ JSON
- `JSONObject` ↔ String (for `effects_health` / `effects_damage`)
- `ItemTypes` enum ↔ Int ordinal

Gson is the only serializer used app-wide for Room. For the rewrite consider kotlinx.serialization for consistency with Realm/Apollo.

## Operations to keep / drop

**Keep:**
- The seed-from-asset pattern (huge UX win — app is usable instantly on first install).
- The pricing split (`pricing_table` separate from `items`).
- `TarkovRepo` as the read-API boundary.

**Drop:**
- `fallbackToDestructiveMigration()` everywhere — write real migrations once the schema settles.
- Per-row `JSONObject` columns (`effects_health`, `effects_damage`) — type them properly.
- The capitalised BSG-style column names (`Name`, `ShortName`, etc.). Use kotlin camelCase + `@ColumnInfo(name = "Name")` if needed for back-compat.
- Gson — prefer Moshi or kotlinx.serialization.
- The hardcoded "Kappa quest id == '195'" in `QuestDao.isQuestRequiredForKappa` — make this configurable / data-driven.
