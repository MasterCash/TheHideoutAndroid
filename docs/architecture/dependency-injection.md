# Dependency Injection

Hilt throughout (`@HiltAndroidApp`, `@AndroidEntryPoint`, `@HiltViewModel`, `@HiltWorker`). Two modules in the data layer (`tarkovapi`) and six in the app, plus assisted-factory wiring for WorkManager workers and one Mavericks view-model. Recommend keeping Hilt in the rewrite — it's the path of least friction with Compose, WorkManager, and Firebase.

## Module map

### `:tarkovapi` modules

#### `com.austinhodak.tarkovapi.di.Module` — `SingletonComponent`

Provides Room and DAOs.

| Provides | Notes |
|---|---|
| `AppDatabase` (singleton) | `Room.databaseBuilder(..., "hideout-database").createFromAsset("hideout_database_66.db").fallbackToDestructiveMigration().addCallback(callback)` |
| `AmmoDao`, `ItemDao`, `WeaponDao`, `QuestDao`, `BarterDao`, `CraftDao`, `ModDao`, `PriceDao` | All `database.XyzDao()` |
| `CoroutineScope` (`@ApplicationScope`, singleton) | `CoroutineScope(SupervisorJob())` — used by `AppDatabase.Callback` for the seed-load coroutine |

Note: `TraderDao` is in the codebase but not provided here (oversight or unused; verify before keeping).

### `:app` modules

#### `di.AppModule` — `SingletonComponent`

Cross-cutting providers.

| Provides | Qualifier | Notes |
|---|---|---|
| `CoroutineDispatcher` | `@Dispatcher(NiaDispatchers.IO)` | `Dispatchers.IO` |
| `File` | `@Named("cache")` | `context.cacheDir` |
| `FirebaseCrashlytics` | — | `Firebase.crashlytics` |
| `FirebaseAnalytics` | — | `FirebaseAnalytics.getInstance(context)` |

The `NiaDispatchers` enum + `@Dispatcher` qualifier are copied from Google's Now-in-Android sample. Only `IO` is defined; expand to `Default` / `Main` if needed.

#### `di.NetworkModule` — `SingletonComponent`

| Provides | Notes |
|---|---|
| `OkHttpClient` (singleton) | 30s connect / read / write timeouts. **No interceptors** (not even logging in debug). Add a `HttpLoggingInterceptor` in the rewrite. |

#### `di.ApolloModule` — `SingletonComponent`

| Provides | Notes |
|---|---|
| `ApolloClient` (singleton) | Endpoint: `https://api.tarkov.dev/graphql`. **The normalized cache and `OkHttpClient` are commented out** — the existing client has neither. Restore both in the rewrite. |
| `NormalizedCacheFactory` (singleton) | Chained memory (50 MB) + SQLite (`apollo.db`). Currently provided but not wired into the ApolloClient. |

#### `di.RealmModule` — `SingletonComponent`

| Provides | Notes |
|---|---|
| `Realm` (singleton) | `Realm.open(config)` with the full v2 schema (~60 classes — see `RealmModule.kt`). `deleteRealmIfMigrationNeeded()` is set, so schema bumps wipe the cache. `LogLevel.ALL`. |

#### `di.SyncModule` — `SingletonComponent`

| Binds | Notes |
|---|---|
| `SyncStatusMonitor` | Self-binds to itself (unusual — should be an interface). The class is currently unimplemented in features beyond `SyncWorker`. |

#### `di.MavericksModule` — `MavericksViewModelComponent`

| Binds | Notes |
|---|---|
| `AssistedViewModelFactory<*, *>` for `PremiumViewModel` | One-screen Mavericks wiring. Drop with Mavericks in the rewrite. |

## Hilt-injected things outside DI modules

### `@HiltViewModel`

Every view-model except `PremiumViewModel`. Constructor parameters always include `TarkovRepo`, sometimes `ApolloClient`, sometimes `SavedStateHandle`.

### `@HiltWorker`

- `SyncWorker` (v2) — uses `HiltWorkerFactory` automatically.
- `PriceUpdateWorker` (v1) — uses **assisted injection** instead, with `PriceUpdateFactory : WorkerFactory` registered in `Application.getWorkManagerConfiguration()`. This factory is `@Inject`-constructed and contains a `Map<Class<? extends ListenableWorker>, Provider<...Factory>>` style dispatch.

The dual setup exists because `PriceUpdateWorker` predates `@HiltWorker`. In the rewrite, use `@HiltWorker` for everything and a single `HiltWorkerFactory`.

### `@AndroidEntryPoint`

Every Activity in the app: `NavActivity`, `GodActivity` (and its subclasses), the detail activities, `SettingsActivity`, etc.

Also `MessagingService` (FCM).

## Component graph

```
SingletonComponent (Application)
├── AppModule (dispatchers, cache dir, Crashlytics, Analytics)
├── NetworkModule (OkHttp)
├── ApolloModule (ApolloClient, NormalizedCache)
├── RealmModule (Realm)
├── SyncModule (SyncStatusMonitor)
└── tarkovapi.di.Module (AppDatabase, DAOs, app scope)
    │
    └── ActivityRetainedComponent / ViewModelComponent
        └── (all @HiltViewModel)

MavericksViewModelComponent (Airbnb)
└── MavericksModule (PremiumViewModel.Factory)
```

## What's NOT in DI but should be (rewrite TODO)

- **`UserSettingsModel`** — a Kotlin `object`, accessed directly. Should be a `@Singleton` class injected via Hilt.
- **`apolloClient` global** — there's a top-level `val apolloClient` extension (in `utils/`) that resolves Hilt's singleton via an entry-point hack. Drop this; inject `ApolloClient` directly.
- **Application companion singletons** — `Application.maps`, `Application.traders`, etc. should each be a `@Provides @Singleton` from a `BundledAssetsModule`.
- **Firebase instances** — `Firebase.auth`, `Firebase.firestore`, `Firebase.database("...")` are accessed directly everywhere via the KTX extensions. Wrap in a repository (`UserRepository`, `TeamRepository`, etc.) and inject those.
- **`Qonversion.shared`** — accessed as a singleton. Wrap in `PremiumRepository`.

## Test wiring

There are no test fakes or `@TestInstallIn` modules. The rewrite should ship at least:
- A fake `TarkovRepo` for unit tests.
- An in-memory `AppDatabase` for instrumented tests.
- A `FakeApolloClient` (or `MockServer` from Apollo) for repository tests.
