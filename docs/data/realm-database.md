# Realm Database (v2 cache)

The "v2" local cache being introduced alongside (and eventually replacing) Room. Only a handful of v2 screens use it; most features still read from Room via `TarkovRepo`.

For the rewrite: **either fully commit to Realm or fully commit to Room (modern, with kotlinx-serialization)**. Carrying both is the root cause of most code duplication in the existing app.

## Why Realm?

The Tarkov.dev GraphQL schema is deeply nested (items contain prices contain vendors contain trader-offers contain quest-unlocks contain items...). Realm's link-based object graph maps onto this naturally without join SQL or LIKE-on-JSON hacks. Realm also gives reactive `Flow` over object graphs and survives process restart with zero serialization.

## Configuration

```kotlin
// di/RealmModule.kt
Realm.open(
  RealmConfiguration.Builder(setOf(
    Ammo::class, Barter::class, Craft::class, HideoutStation::class,
    Item::class, ItemCategory::class, Map::class, MobInfo::class,
    QuestItem::class, Task::class, Trader::class,
    // …~60 nested classes
  ))
  .deleteRealmIfMigrationNeeded()
  .log(LogLevel.ALL)
  .build()
)
```

`deleteRealmIfMigrationNeeded()` means any schema change wipes the local cache. Migrations need to be written before this can be relaxed.

## Realm models (`app/.../realm/models/`)

These are 1:1 with the corresponding Apollo response types. Each class is `@OptIn(ExperimentalRealmApi::class)` and uses `@PrimaryKey`, `realmListOf`, etc.

| Class | Mirrors GraphQL type | Notable nested classes |
|---|---|---|
| `Ammo` | `Ammo` (root) | – |
| `Barter` | `Barter` | – |
| `Craft` | `Craft` | – |
| `HideoutStation` | `HideoutStation` | `HideoutStationLevel` |
| `Item` | `Item` (+ all ItemPropertiesXxx unions) | `ContainedItem`, `ContainedItem.ItemAttribute`, `ItemPrice`, `ItemPrice.Vendor`, `ItemPrice.Vendor.FleaMarket`, `ItemPrice.Vendor.TraderOffer`, `ItemFilters`, `ItemProperties` (+ ~20 `ItemPropertiesXxx` subtypes), `ItemSlot`, `ItemStorageGrid`, `ArmorMaterial` |
| `ItemCategory` | `ItemCategory` | – |
| `Map` | `Map` | `BossSpawn`, `BossSpawn.BossEscort`, `BossSpawn.BossEscort.BossEscortAmount`, `BossSpawn.BossSpawnLocation` |
| `MobInfo` | `Boss` | `HealthPart` |
| `QuestItem` | `QuestItem` | – |
| `Task` (= quest) | `Task` | `TaskObjective` (+ 11 subtypes: `TaskObjectiveBuildItem, TaskObjectiveExperience, TaskObjectiveExtract, TaskObjectiveItem, TaskObjectiveMark, TaskObjectivePlayerLevel, TaskObjectiveQuestItem, TaskObjectiveShoot, TaskObjectiveShoot.TaskObjectiveShootList, TaskObjectiveSkill, TaskObjectiveTaskStatus, TaskObjectiveTraderLevel`), `TaskRewards`, `TaskStatusRequirement`, `TaskKey`, `OfferUnlock`, `TraderStanding`, `RequirementHideoutStationLevel`, `RequirementItem`, `RequirementSkill`, `RequirementTrader`, `SkillLevel`, `HealthEffect`, `NumberCompare`, `AttributeThreshold` |
| `Trader` | `Trader` | `TraderLevel`, `TraderCashOffer` |
| `StimEffect` | `StimEffect` | – |

## Converters (Apollo → Realm)

`app/.../realm/converters/`:
- `ItemFragmentToItem.kt` — `ItemFragment.toRealmItem(MutableRealm, ApolloClient)`. Handles the typed-properties union, links to related items (so a magazine's `allowedAmmo` becomes Realm-linked `Item` references), and lazily creates referenced items if they don't exist.
- `AmmoFragmentToItem.kt` — converts `AmmoQuery.Data.Ammo` to `Realm.Ammo`.
- `TraderExtensions.kt` — `asRealmTrader(MutableRealm, ApolloClient)`.
- `ItemPriceExtensions.kt` — converts `ItemPrice` union (FleaMarket / TraderOffer) into Realm subtypes.
- `ItemWrapper.kt` — thin wrapper used by `ApolloDataSource` to expose both Apollo-only and Realm-backed item lists from one API.

`getApolloData<T>(apolloClient)` is a generic helper that runs the right query for a type parameter (used in `Sync.kt`).

## Sync (write side)

`data/sync/Sync.kt` has one method per type:
- `syncItems()` — `ItemsByTypeQuery(any)` → for each, find-or-create the Realm Item.
- `syncTraders()` / `syncTasks()` / `syncAmmo()` / `syncBarters()` / `syncHideout()` / `syncCrafts()` / `syncMaps()` / `syncMobInfo()` (bosses) / `syncQuestItems()` — each fetches the corresponding Apollo query, then `realm.writeBlocking { copyToRealm(x.toRealm(this), UpdatePolicy.ALL) }`.
- `syncOther()` — empty placeholder.

All inserts use `UpdatePolicy.ALL` (upsert).

Driven by `SyncWorker` (see [`workmanager-sync.md`](workmanager-sync.md)). The user never triggers a sync manually; it's only called from a one-shot `SyncWorker.sync(SyncType.ITEMS, SyncType.TASKS, ...)` request, which the existing app does NOT currently schedule from any UI. **The v2 sync is effectively dormant** — there's no UI button or periodic schedule wired up. Verify on rewrite: either remove the v2 path or hook it into the periodic sync.

## RealmRepository (read API)

`RealmRepository` is the v2 analog of `TarkovRepo` but currently only has a handful of methods:
```kotlin
fun findItemByID(id: String): Item?
fun findAllItems(): Flow<...>            // limit(1000)
fun findItemsByType(type: Any): Flow<...>
fun getAllAmmo(): Flow<...>
fun getAllTasks(): Flow<...>             // currently filtered to name CONTAINS 'pharmacist' — a debug filter that was never removed
fun getTaskByID(id: String): Task?
```

Several screens (one of the bosses queries, maps list, item detail in the new neededGrid feature) read from Realm directly via `realm.query<X>(...)` instead of going through `RealmRepository`. The rewrite should funnel everything through a repository.

## Atlas / MongoDB cloud

`Application.onCreate` initializes a Mongo Realm `App`:
```kotlin
val atlas = App.Companion.create(AppConfiguration.Builder("android-quwic").log(LogLevel.ALL).build())
```

The variable `atlas` is created and discarded — **no sync user is registered, no synced realm is opened**. This appears to be groundwork for a future cloud-sync feature that was never wired up. In the rewrite, either remove or finish it.

## Recommendation

For the rewrite, **commit to a single cache layer**:

- **Option A (Realm):** Replace Room entirely. Use the v2 Realm models as the canonical schema. Rewrite `TarkovRepo` over Realm. Drop the `_db.db` seed asset and seed via `SyncWorker` on first launch with a progress indicator.
- **Option B (Room, modernized):** Drop the Realm code. Rewrite the Room schema to use proper relations (no LIKE-JSON queries) and kotlinx-serialization. Keep the asset-seed pattern.

Either is fine; mixing them isn't.

If you go with Realm, also consider whether you want MongoDB Atlas-synced realms for user data (quests/hideout progress). That would replace Firestore. The atlas app id (`android-quwic`) is already provisioned.
