# Tarkov.dev GraphQL

The primary backend. All mutable game data ultimately comes from here, then is cached locally in Room (v1) or Realm (v2).

- **Endpoint:** `https://api.tarkov.dev/graphql` (production), no auth
- **Schema:** community-maintained ([github.com/the-hideout/tarkov-api](https://github.com/the-hideout/tarkov-api))
- **Client:** Apollo Kotlin 3.7.4 — generated models in package `com.austinhodak.thehideout`
- **Generator config:** `app/build.gradle.kts` — `codegenModels.set("responseBased")`. The `:tarkovapi` module's config (in `tarkovapi/build.gradle`) uses the default (operation-based). **They disagree.** The `:app` module re-runs the codegen against the same `.graphql` files, producing duplicate generated classes.

In the rewrite: pick one generator mode (recommend `responseBased`) and run codegen in **one** module.

## Apollo client config

Currently provided in `di/ApolloModule.kt`:

```kotlin
ApolloClient.Builder()
    .serverUrl("https://api.tarkov.dev/graphql")
    // .normalizedCache(normalizedCacheFactory)   // COMMENTED OUT
    // .okHttpClient(okHttpClient)                // COMMENTED OUT
    .build()
```

The normalized cache (50 MB memory chain → SQLite `apollo.db`) and the shared `OkHttpClient` (30s timeouts) are wired in DI but not actually attached to the client. **Restore both in the rewrite.** Also add:
- `HttpLoggingInterceptor` (debug only)
- A small retry interceptor — the API rate-limits and occasionally 502s

## Type policies (extra.graphqls)

```graphql
extend type Item @typePolicy(keyFields: "id")
extend type Craft @typePolicy(keyFields: "id")
extend type Status @typePolicy(keyFields: "name")
extend type Trader @typePolicy(keyFields: "id")
extend type Query @fieldPolicy(forField: "item", keyArgs: "id")
extend type Query @fieldPolicy(forField: "item", keyArgs: "type")
extend type Query @fieldPolicy(forField: "task", keyArgs: "id")
extend type Query @fieldPolicy(forField: "historicalItemPrices", keyArgs: "id")
extend type Ammo @typePolicy(keyFields: "caliber damage armorDamage")
```

These make the normalized cache able to dedupe shared types. Keep them.

## Operations

All `.graphql` files live in `app/src/main/graphql/com/austinhodak/thehideout/`. Schema introspection is checked in at `schema.json`.

### Items.graphql — `query Items`

Variables: `ids`, `name`, `names`, `type`, `types`, `categoryNames`, `handbookCategoryNames`, `bsgCategoryId`, `bsgCategoryIds`, `bsgCategory`, `lang`, `limit`, `offset`.

Returns: `[Item]` using the **`ItemFragment`** (big — see Item.graphql below).

Use sites: `Updaters.updatePricing()` (with `type = ItemType.any`), `MainDrawer` server-status query, generic item lookups.

### Item.graphql — `query Item` + `fragment ItemFragment`

The mega-fragment. Pulls every scalar + every typed property union for `Item`. Includes:
- Basic fields: `id, name, normalizedName, shortName, description, iconLink, gridImageLink, baseImageLink, image512pxLink, image8xLink, inspectImageLink`
- Pricing: `avg24hPrice, basePrice, lastLowPrice, low24hPrice, high24hPrice, changeLast48h, changeLast48hPercent, lastOfferCount, updated, sellFor, buyFor`
- Physical: `width, height, weight, backgroundColor`
- Container behavior: `containsItems { quantity, item { id }, attributes { type, name, value } }`, `hasGrid`, `conflictingItems { id }`, `conflictingSlotIds`
- Typed `properties` union: `ItemPropertiesAmmo, ItemPropertiesArmor, ItemPropertiesArmorAttachment, ItemPropertiesBackpack, ItemPropertiesBarrel, ItemPropertiesChestRig, ItemPropertiesContainer, ItemPropertiesFoodDrink, ItemPropertiesGlasses, ItemPropertiesGrenade, ItemPropertiesHelmet, ItemPropertiesKey, ItemPropertiesMagazine, ItemPropertiesMedicalItem, ItemPropertiesMedKit, ItemPropertiesMelee, ItemPropertiesNightVision, ItemPropertiesPainkiller, ItemPropertiesPreset, ItemPropertiesScope, ItemPropertiesStim, ItemPropertiesSurgicalKit, ItemPropertiesWeapon, ItemPropertiesWeaponMod`

`#slots` lines are commented out — the field exists in the schema but is omitted to keep response size sane.

`fragment ItemPrice on ItemPrice` covers `currency`, `priceRUB`, `price`, and a vendor union of `FleaMarket | TraderOffer`. `TraderOffer` includes `trader { id }`, `minTraderLevel`, `taskUnlock { id }`.

### Ammo.graphql — `query Ammo`

Returns the dedicated `Ammo` type: caliber, tracer info, damage, armorDamage, penetration, accuracy/recoil modifier, initial speed, bleed modifiers, etc. Used by `SyncWorker.syncAmmo()`.

### Barters.graphql — `query Barters`

Variables: `lang, limit, offset`. Returns `[Barter]` with `requiredItems` / `rewardItems` as `[TaskItem]` (the shared `ContainedItem` fragment from Crafts.graphql), `id, trader { id }, level, taskUnlock { id }`.

### Crafts.graphql — `query Crafts` (no variables)

Returns `[Craft]`: `id, station { id }, level, taskUnlock { id }, duration, requiredItems, rewardItems, requiredQuestItems { id }`.

Defines the shared **`fragment TaskItem on ContainedItem`**:
```graphql
{ item { id }, count, attributes { type, name, value } }
```

### Hideout.graphql — `query Hideout` (no variables)

Returns `[HideoutStation]` with nested `levels` array, each level having `id, level, constructionTime, description, itemRequirements, stationLevelRequirements, skillRequirements, traderRequirements, crafts { id }`.

### ItemCategories.graphql — `query ItemCategories` + `query HandbookCategories`

Both return `[ItemCategory]` via `fragment ItemCategory { id, name, normalizedName, parent { id }, children { id } }`.

### ItemProperties.graphql — `fragment ArmorMaterial`

Shared fragment for armor material physics (destructibility, repair degradation).

### Maps.graphql — `query Maps`

Returns `[Map]` with id, name, normalizedName, wiki, description, enemies, raidDuration, players, nameId, **bosses** (each: `boss { name, normalizedName, health { id, max, bodyPart }, equipment, items }`, `spawnChance, spawnLocations, escorts, spawnTime, spawnTimeRandom, spawnTrigger`).

### QuestItem.graphql — `query QuestItems`

Variables: `language`. Returns `[QuestItem]`: id, name, shortName, description, normalizedName, width, height, image links. These are the special "find in raid" quest objective items.

### ServerStatus.graphql — `query ServerStatus` (no variables)

Returns `Status`: `generalStatus { name, message, status }, currentStatuses [..], messages [{ content, time, type, solveTime }]`.

Used by the drawer header to set the server-status badge.

### Task.graphql / Tasks.graphql — `query Task($id)` + `query Tasks`

Both use the heavy **`fragment TaskFragment`** covering everything about a quest:
- `id, tarkovDataId, name, normalizedName, trader { id }, map { id }, experience, wikiLink, minPlayerLevel`
- `taskRequirements { status, task { id } }`, `traderLevelRequirements { trader { id }, level }`
- `objectives { ... }` — typed union of 11 objective types: `TaskObjectiveBuildItem, TaskObjectiveExperience, TaskObjectiveExtract, TaskObjectiveItem, TaskObjectiveMark, TaskObjectivePlayerLevel, TaskObjectiveQuestItem, TaskObjectiveShoot, TaskObjectiveSkill, TaskObjectiveTaskStatus, TaskObjectiveTraderLevel`
- `startRewards` / `finishRewards` — each with `traderStanding, items, offerUnlock, skillLevelReward, traderUnlock { id }, craftUnlock { id }`
- `factionName, neededKeys, descriptionMessageId, failMessageId, startMessageId, successMessageId`

### Trader.graphql — `query Traders`

Returns `[Trader]` with `levels [{ id, level, requiredPlayerLevel, requiredReputation, requiredCommerce, payRate, insuranceRate, repairCostMultiplier, barters { id }, cashOffers [...] }]`.

### Bosses.graphql — `query Bosses`

Variables: `lang, limit, offset, name`. Returns `[Boss]`: name, normalizedName, health (with body part HP), equipment, items.

## Languages

`LanguageCode` enum accepted by most queries: en, ru, de, fr, pl, es, cs, hu, tr, ko, ja, zh. The app passes the user's `UserSettingsModel.languageSetting` mapped to this enum.

## Rate limits & caching

Tarkov.dev rate-limits per-IP. The app respects this by:
1. **Periodic sync** rather than per-screen queries — `PriceUpdateWorker` runs at `dataSyncFrequency` (15min..24h, default 120 min). Default fetch policy for that worker's queries is `NetworkOnly` for prices, `NetworkFirst` for quests/crafts/barters.
2. **Screen-level reads come from the local DB** (Room/Realm), not from Apollo. Apollo is only used inside sync workers and a handful of niche screens (server status, bosses list, restock timers, trader screen, maps list).

Recommendation for the rewrite: continue the "sync to local DB, read from local DB" pattern. Do NOT call Apollo from feature ViewModels except for ephemeral things (server status, news feed equivalents).

## Generated code locations

After `./gradlew generateApolloSources`:
- `app/build/generated/source/apollo/service/com/austinhodak/thehideout/*.kt` — `XyzQuery`, fragments, type definitions
- The `type/` subpackage contains enums like `ItemType` (used in `ItemsByTypeQuery(ItemType.any)`)

`tarkovapi` module ALSO generates Apollo classes (into package `com.austinhodak.tarkovapi`) but these are mostly unused — see `tarkovapi/build.gradle` line 10. Drop this in the rewrite.
