# State Management

The existing app has three concurrent patterns. **For the rewrite, pick one.** Recommendation: AndroidX `ViewModel` + `StateFlow` (or Compose `mutableStateOf` inside the VM), with Compose collecting via `collectAsStateWithLifecycle()`. This is what most existing screens already use; the others were experiments.

## Pattern 1 (dominant) — AndroidX `ViewModel` + `LiveData` / `MutableStateFlow`

Used by ~90% of features. Hilt-injected (`@HiltViewModel`), constructor parameters are `TarkovRepo` plus whatever else. Most expose `LiveData` collected via `observeAsState()`; newer code uses `StateFlow`.

Example (`KeysViewModel`, `GearViewModel`, `HideoutMainViewModel`, `QuestMainViewModel`, `FleaViewModel`, `WeaponBuilderViewModel`, etc.):

```kotlin
@HiltViewModel
class KeysViewModel @Inject constructor(
    private val tarkovRepo: TarkovRepo
) : SearchViewModel() {
    private val _sortBy = MutableLiveData(UserSettingsModel.keySort.value)
    val sortBy: LiveData<Int> = _sortBy
    ...
}
```

### The `SearchViewModel` base class

Several feature view-models extend `SearchViewModel` (see `app/src/main/java/com/austinhodak/thehideout/SearchViewModel.kt`) which adds:
- `isSearchOpen: MutableLiveData<Boolean>`
- `searchKey: MutableLiveData<String>`
- `clearSearch()` / `setSearchOpen()`

`NavActivity.onBackPressed()` walks every feature view-model that has this state and closes any open search before falling through to default back behavior. **In the rewrite this should be hoisted into a single search-state object** that the active screen registers with the host activity, or replaced with proper Compose `BackHandler` blocks per screen.

## Pattern 2 — Mavericks (`MavericksViewModel`)

Used by exactly one screen: the premium paywall (`PremiumPusherActivity` + `PremiumViewModel`). Mavericks is initialized in `Application.onCreate()` and wired up via `MavericksModule` (Hilt multibinding into `MavericksViewModelComponent`).

```kotlin
data class PremiumState(...) : MavericksState
class PremiumViewModel @AssistedInject constructor(
    @Assisted initialState: PremiumState, ...
) : MavericksViewModel<PremiumState>(initialState) { ... }
```

**Drop this in the rewrite** — it's one screen and not worth a separate library.

## Pattern 3 — Direct Firebase listeners inside composables

Several screens read Firestore / RTDB via `LaunchedEffect` + `addSnapshotListener` / `addValueEventListener` directly inside the composable, without a ViewModel. Examples:
- `MainDrawer` in `ui/legacy/Drawer.kt` issues `apolloClient.query(ServerStatusQuery())` in a `LaunchedEffect`
- Many quest/hideout completion handlers write directly to RTDB from `onClick` callbacks (`userRefTracker(...).child(...).setValue(true)`)
- The `fsUser` global `LiveData` is set up in `Application.onCreate()` and read by composables via `fsUser.observeAsState()`

**In the rewrite, push all Firestore/RTDB access through a repository and a ViewModel.** The current approach makes screens un-testable and bakes in app-global singletons.

## App-global state

The following are mutable global state. The rewrite should eliminate or scope them.

| Where | What | Recommendation |
|---|---|---|
| `Application` companion | `fsUser: MutableLiveData<FSUser?>`, `extras`, `maps`, `traders`, `rigs`, `skills`, `presets`, `hideout`, `ballistics`, `stims` | Bundled assets → Hilt-injected lazy singletons. `fsUser` → repository-owned StateFlow. |
| Top-level `val` in `Application.kt` | `extras`, `mapsList`, `tradersList`, `rigsList`, `skillsList`, `presetList`, `ballistics`, `stims`, `hideoutList` | Same — inject instead. |
| `UserSettingsModel` (object) | All user preferences | Keep the DataStore but expose via DI rather than a Kotlin `object`. |

## Coroutines

- `kotlinx.coroutines` is used everywhere; `Dispatchers.Main` for UI updates, `Dispatchers.IO` for DB/network.
- `AppCoroutineDispatchers` exists in `app/src/main/java/com/austinhodak/thehideout/base/util/` (alongside `Dispatcher` qualifier annotation) but is barely used. The newer `data/sync/` code uses qualifier-injected dispatchers; everything else uses bare `Dispatchers.IO` / `MainScope()`.
- `MainScope()` is used liberally outside of view-models (in `Application`, in observers). This leaks unless cancelled. **Replace with `viewModelScope` or `lifecycleScope` in the rewrite.**

## Result type

`com.austinhodak.thehideout.base.Result` exists but is barely used. Most code returns nullable types or throws. The rewrite should either commit to a `Result` wrapper at boundaries or use the standard `kotlin.Result` with `runCatching`. The `Sync.kt` file uses a local `suspendRunCatching` helper that returns `kotlin.Result` — adopt that pattern.

## Recommendation summary

For the rewrite:

1. **Single pattern:** `@HiltViewModel` + `StateFlow<UiState>` per screen.
2. **No global mutable state.** Bundled assets as injected singletons; user data as repository StateFlows.
3. **No Mavericks.** It's one screen.
4. **No direct Firebase access from composables.** All reads/writes go through repositories.
5. **Per-screen `BackHandler`** instead of the central back-press dispatch in `NavActivity`.
6. **Use `collectAsStateWithLifecycle()`** (lifecycle-aware), not `collectAsState()` or `observeAsState()`.
