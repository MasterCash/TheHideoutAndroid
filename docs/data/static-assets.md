# Static / Bundled Assets

The app bundles a large amount of static reference data — partly because BSG's official APIs don't expose it, and partly to make first-launch instant. The bundled data falls into three buckets:

1. **`tarkovapi/src/main/assets/`** — prebuilt Room database seeds (binary `.db` files).
2. **`app/src/main/res/raw/`** — JSON data files parsed at first launch or on demand, plus Lottie animations.
3. **`tarkovapi/src/main/res/raw/`** — JSON data files loaded by the bundled-asset singletons.

## Room seed databases

| File | Schema version | Used by |
|---|---|---|
| `tarkovapi/src/main/assets/hideout_database_62.db` | 62 (old) | Historical — not loaded |
| `hideout_database_63.db` | 63 | Historical |
| `hideout_database_64.db` | 64 | Historical |
| `hideout_database_66.db` | 66 (current) | `Room.databaseBuilder(...).createFromAsset("hideout_database_66.db")` in `tarkovapi.di.Module.provideAppDatabase()` |

These are full SQLite files prebuilt with seeded items, weapons, ammo, mods, traders. **Pricing is null** in the seed — it gets populated by `PriceUpdateWorker` on first run.

The old versions are kept around for testing migrations (which the app currently doesn't have — it uses `fallbackToDestructiveMigration`).

In the rewrite: ship one seed DB matching the current schema. Drop the others.

## JSON in `app/src/main/res/raw/`

| File | Content | Loaded by |
|---|---|---|
| `items_011223.json` | BSG `items.json` snapshot, 2023-12-01 | unused (older snapshot) |
| `items_081023.json` | BSG `items.json` snapshot, 2023-10-08 | `AppDatabase.Callback.loadItemsFile()` — parsed once at DB-create time into Item/Ammo/Weapon/Mod tables |
| `bitcoin.json` | Lottie animation | `BitcoinPriceScreen` background |
| `bitcoin_rocket.json` | Lottie animation | "Price moon" celebration on Bitcoin screen |
| `calc_characters.json` | Damage simulator character templates — body parts, HP, blunt resistance, etc. | `CalculatorMainActivity` / `Character.kt` |
| `fireworks.json` | Lottie | Premium thanks screen |
| `lottie_thanks_1.json` | Lottie | Premium thanks screen |
| `lottie_tumbleweed.json` | Lottie | Empty state on lists |
| `xp.json` | EFT player level-XP table | TODO verify use site (probably player level → XP display) |

## JSON in `tarkovapi/src/main/res/raw/` (the "bundled-asset singletons")

These are loaded once at `Application.onCreate` into typed singletons exposed as top-level `val`s. The loader classes are in `tarkovapi/utils/`.

| File | Loader (`utils/`) | Singleton | Used for |
|---|---|---|---|
| `ammo_ballistics.json` | `AmmoBallistics` | `Application.ballistics` / top-level `ballistics: AmmoBallistics` | Drag coefficient + velocity table for the damage simulator's ballistic curve |
| `hideout_modules.json` | `Hideout` (along with `hideout_stations.json`) | `Application.hideout` / `hideoutList` | Full hideout station tree with module IDs, level reqs, durations, build costs — used by `HideoutMainScreen` |
| `hideout_stations.json` | `Hideout` | (same) | Station metadata (icons, names) |
| `ip.json` | (used by `ServerPingScreen`) | – | Static list of EFT server IPs by region/cluster for the ping tool |
| `map_customs.json`, `map_factory.json`, `map_interchange.json`, `map_labs.json`, `map_lighthouse.json`, `map_lighthouse_dark.json`, `map_reserve.json`, `map_shoreline.json`, `map_woods.json` | `Maps` | `Application.maps` / `mapsList` | Per-map interactive marker data — exits, loot, keys, quest items, locations. These are the GeoJSON-ish source for the interactive map screen |
| `maps.json` | `Maps` | (same) | Top-level map list — id, name, raid duration, players, bosses |
| `quests.json` | – | (loaded ad-hoc by some screens) | Extra quest metadata not in Tarkov.dev — `QuestExtraHelper` |
| `rig_images.json` | `Rigs` | `Application.rigs` / `rigsList` | Visual slot layouts for chest rigs (which slots are 1x1, 2x1, 1x2, etc.) — used by `GearDetailActivity` to draw the rig grid |
| `skills.json` | `Skills` | `Application.skills` / `skillsList` | Full skill tree — names, types (Physical/Mental/Combat/Practical/Special), perks, max levels, descriptions |
| `stims.json` | `Stims` | `Application.stims` / `stims` | Stim buff/debuff tables (Energy +25%, Fatigue -50%, etc.) keyed by stim item id |
| `traders.json` | `Traders` | `Application.traders` / `tradersList` | Restock times by trader, loyalty-level definitions |
| `weapon_presets.json` | `WeaponPresets` | `Application.presets` / `presetList` | Default weapon presets per gun (which mods come pre-attached) — used by `WeaponBuilderActivity` |

### Loader pattern

Every loader looks like:
```kotlin
class Maps(context: Context) {
    val maps: List<MapInteractive> = Gson().fromJson(
        context.resources.openRawResource(R.raw.maps).bufferedReader().readText(),
        object : TypeToken<List<MapInteractive>>() {}.type
    )
    fun getMap(id: Int?): MapInteractive? = maps.find { it.int == id }
}
```

Synchronous, loads on construction. Memory footprint is significant — `maps.json` alone is ~MB-class. **The rewrite should:**
- Either lazy-load each loader (don't construct in `Application.onCreate`).
- Or move the data into Room/Realm at first-launch and stream from there.

### Extras

`utils/Extras.kt` (referenced via `extras` global) is a thin wrapper around something — TODO read to confirm. Likely loads device-config / build-time constants.

## Image / drawable assets

`tarkovapi/src/main/res/drawable*/` and `app/src/main/res/drawable*/` contain hundreds of PNG/vector drawables:
- Trader portraits: `prapor_portrait`, `therapist_portrait`, ..., `fence_portrait`
- Item type icons: `icons8_ammo_100`, `icons8_key_100`, `icons8_syringe_100`, `icons8_bulletproof_vest_100`, etc.
- Quest item icons: stim icons, painkiller icons, contusion icons, bleed icons, etc.
- Brand: `hideout_shadow_1`, `ic_launcher_round`, etc.

Naming convention: most utility icons come from icons8.com (`icons8_<name>_<size>.png`). New icons in the rewrite should pick a consistent source (Material Symbols or icons8 — not both).

## Fonts

`app/src/main/res/font/` — `bender*.ttf` (10 weights/styles). See [`architecture/theming.md`](../architecture/theming.md#typography).

## XML resources

- `res/menu/quest_overview.xml` — quest screen action menu
- `res/xml/single_price_widget_info.xml` — widget configuration metadata
- `res/values/` (and `values-night/`, `values-v21/`, `values-v31/`, `values-night-v31/`) — strings, styles, colors

`values-en-rUS/strings.xml` exists alongside `values/strings.xml` (English fallback). Other locales (FR/DE/PL/RU/TR) are listed in `LanguageSetting` enum but have no resource folders yet — translation is "in progress" per README.

## Bundled-asset access pattern (recommended for rewrite)

```kotlin
@Singleton
class BundledMaps @Inject constructor(@ApplicationContext context: Context) {
    val maps: List<MapInteractive> by lazy {
        context.resources.openRawResource(R.raw.maps).bufferedReader().use {
            Json.decodeFromString(it.readText())
        }
    }
}
```

- `@Singleton` + `@Inject` instead of `object`/global `val`.
- `by lazy` so we don't load all of them on `Application.onCreate`.
- kotlinx.serialization, not Gson.
- Same for `Stims`, `Skills`, `Rigs`, `WeaponPresets`, `AmmoBallistics`, `Hideout`, `Traders`.

## Sourcing replacement data

When BSG ships a major patch (new items, new maps, new stations), the data files need refreshing:

- `items_xxxxxx.json` — pulled from BSG's `client.items.json` (datamined). The community keeps current copies in the [SPT-Tarkov repo](https://github.com/sp-tarkov/server/tree/master/project/assets) and similar.
- `hideout_modules.json`, `hideout_stations.json` — same source (BSG `hideoutProduction.json`, `hideoutAreas.json`).
- `quests.json` — community-maintained extras file (`QuestExtraHelper` knows the schema).
- Trader / stim / skill / preset / map data — datamined per wipe.
- `maps_*.json` — interactive map data; usually sourced from [tarkov-data/quest-map](https://github.com/TarkovTracker) style projects, or the original Tarkov Tools dataset.

Maintain a `scripts/sync-static-data.sh` (or equivalent) in the rewrite so refresh is one command.
