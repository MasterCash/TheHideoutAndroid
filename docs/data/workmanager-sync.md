# WorkManager Sync

The app has **two parallel sync pipelines** — the v1 `PriceUpdateWorker` (production, scheduled, drives Room) and the v2 `SyncWorker` (dormant in production, drives Realm). For the rewrite, **collapse to one**.

## v1: PriceUpdateWorker (drives Room)

### Worker

`app/.../workmanager/PriceUpdateWorker.kt` — uses **assisted injection** (not `@HiltWorker`), wired through `PriceUpdateFactory` which is registered in `Application.getWorkManagerConfiguration()`.

```kotlin
class PriceUpdateWorker @AssistedInject constructor(
    val tarkovRepo: TarkovRepo,
    val apolloClient: ApolloClient,
    @Assisted private val appContext: Context,
    @Assisted private val workerParameters: WorkerParameters,
) : CoroutineWorker(...) {
    override suspend fun doWork(): Result {
        val updateAll = Updaters(tarkovRepo, apolloClient).updateAll()
        // updates SharedPreferences "tarkov" -> "lastPriceUpdate" -> now
        // broadcasts widget update intent for SinglePriceWidget
        return if (updateAll.all { it == Result.success() }) Result.success() else Result.failure()
    }
}
```

### What it syncs

`Updaters.updateAll()` runs four coroutines concurrently:

| Method | Apollo query | Fetch policy | DAO write |
|---|---|---|---|
| `updatePricing()` | `ItemsByTypeQuery(ItemType.any)` | `NetworkOnly` | `priceDao.insertAll(prices)` — upsert. **Items are NOT updated**, only the pricing_table. |
| `populateQuests()` | `QuestsQuery()` | `NetworkFirst` | `questDao.insertAll(quests)` — upsert. |
| `populateCrafts()` | `CraftsQuery()` | `NetworkFirst` | `craftDao.insertAll(crafts)` — upsert. |
| `populateBarters()` | `BartersQuery()` | `NetworkFirst` | `barterDao.nukeTable()` then `insertAll` — full replace. |

If ANY fails (caught exception), the overall worker returns `Result.failure()` (no retry — WorkManager will retry on the next periodic tick).

### Scheduling

In `Application.onCreate` an observer on `UserSettingsModel.dataSyncFrequency`:

```kotlin
UserSettingsModel.dataSyncFrequency.observe(MainScope()) { frequency ->
    if (newFrequency != previousFrequency || !isScheduled || isRunning) {
        val request = PeriodicWorkRequestBuilder<PriceUpdateWorker>(
            frequency.toLong(), TimeUnit.MINUTES
        ).setConstraints(
            Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresDeviceIdle(false)
                .build()
        ).build()

        workManager.enqueueUniquePeriodicWork(
            "price_update", ExistingPeriodicWorkPolicy.REPLACE, request
        )
    }

    // One-shot kickoff if the DB is empty
    if (tarkovRepo.isPriceDaoEmpty()) {
        workManager.enqueue(OneTimeWorkRequest.Builder(PriceUpdateWorker::class.java).build())
    }
}
```

`UserSettingsModel.dataSyncFrequency` is one of: 15, 30, 60, 120 (default), 360, 720, 1440 minutes (enum `DataSyncFrequency` — the value name IS the number).

Worker has unique name `price_update`; bumping the frequency replaces the existing schedule.

### Widget side-effect

After a successful sync, the worker broadcasts `AppWidgetManager.ACTION_APPWIDGET_UPDATE` to every `SinglePriceWidget` instance so they refresh their displayed price. See [`features/widgets.md`](../features/widgets.md).

### Last-update tracking

`SharedPreferences("tarkov")` stores `lastPriceUpdate: Long` (epoch ms). Used by some UI to show "Updated X minutes ago" labels.

## v2: SyncWorker (drives Realm)

`app/.../data/sync/SyncWorker.kt`. `@HiltWorker` constructor injection.

### Trigger

Static factory:
```kotlin
companion object {
    fun sync(vararg syncType: SyncType) = OneTimeWorkRequestBuilder<SyncWorker>()
        .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
        .setConstraints(SyncConstraints)
        .setInputData(workDataOf("SYNC_TYPE" to SyncType.toArray(*syncType)))
        .build()
}
```

**Not called from anywhere in the current production code**. The v2 sync is wired up but dormant. Either invoke this from a UI button / app start in the rewrite, or remove the whole `data/sync/` package along with the Realm cache.

### SyncType (input)

```kotlin
enum class SyncType { ITEMS, TASKS, OTHER, TRADERS, AMMO, CRAFTS, BARTERS, BOSSES, HIDEOUT, MAPS, QUESTITEMS, NONE }
```

The worker reads `SYNC_TYPE` from input data, iterates, and runs each requested `Sync.syncXxx()` concurrently. Progress is reported as `setProgress(workDataOf("PROGRESS" to progress))` (0..100).

If all succeed → `Result.success()`. If any fails → `Result.retry()` (WorkManager will retry with exponential backoff).

Uses `androidx.tracing.traceAsync("SyncWorker", 0) { ... }` for systrace visibility.

### Sync class

`Sync.kt` has one method per type. Each fetches the matching Apollo query (default fetch policy), then `realm.writeBlocking { copyToRealm(x.toRealm(this), UpdatePolicy.ALL) }`.

`syncItems()` deduplicates against existing Realm `Item`s via `realm.query<Item>("id == '${id}'").first().find()` — TODO: this is N+1 queries, should be a single bulk upsert.

## SyncStatusMonitor

`app/.../data/sync/SyncStatusMonitor.kt` — a class that exposes sync progress to the UI. Currently bound in `SyncModule` (self-binding, which is unusual) but **no UI consumes it**. The v2 plan was to show a progress indicator during initial seed; never finished.

## Recommendations for the rewrite

1. **One worker.** Pick Room or Realm and have one `@HiltWorker SyncWorker` that does it.
2. **Periodic schedule honors user preference.** Keep the `UserSettingsModel.dataSyncFrequency` observer pattern.
3. **One-shot on app start IF cache is older than N minutes.** Use `WorkManager.enqueueUniqueWork(... ExistingWorkPolicy.KEEP)` to avoid duplicate runs.
4. **Expose progress.** Surface a `Flow<SyncState>` from a `SyncStatusMonitor` injected into a status bar / pull-to-refresh affordance.
5. **Backoff on rate limit.** Tarkov.dev 429s should not be a `Result.failure()` — return `Result.retry()` so WorkManager backs off.
6. **Granular sync types.** Keep the `SyncType` enum pattern so a button like "Force refresh prices" can be a `sync(PRICES)` request without re-fetching quests.
7. **Drop the SharedPreferences("tarkov") "lastPriceUpdate"** — store this in DataStore alongside `UserSettingsModel` for consistency.
