# Search

Cross-app search behavior. Not a feature in itself but a pattern shared by most list screens.

## Pattern

Several list screens implement an in-toolbar search overlay. They share a base `SearchViewModel` (in `app/.../SearchViewModel.kt`):

```kotlin
abstract class SearchViewModel : ViewModel() {
    private val _isSearchOpen = MutableLiveData(false)
    val isSearchOpen: LiveData<Boolean> = _isSearchOpen

    private val _searchKey = MutableLiveData("")
    val searchKey: LiveData<String> = _searchKey

    fun setSearchOpen(open: Boolean) { _isSearchOpen.value = open }
    fun setSearchKey(key: String) { _searchKey.value = key }
    fun clearSearch() { _searchKey.value = "" }
}
```

Subclasses: `NavViewModel`, `FleaViewModel`, `QuestMainViewModel`, `HideoutMainViewModel`, `KeysViewModel`, `GearViewModel`, `WeaponLoadoutViewModel`. Each exposes its own search state.

## UI pattern

In each screen's `Scaffold` topBar:

```kotlin
if (isSearchOpen) {
    SearchToolbar(
        onClosePressed = { vm.setSearchOpen(false); vm.clearSearch() },
        onValue = { vm.setSearchKey(it) }
    )
} else {
    MainToolbar(...) {
        IconButton(onClick = { vm.setSearchOpen(true) }) {
            Icon(Icons.Filled.Search, "Search")
        }
        ... // other actions
    }
}
```

`SearchToolbar` and `MainToolbar` live in `ui/common/Toolbars.kt`.

## Back press handling

`NavActivity.onBackPressed()` walks every feature ViewModel that has `isSearchOpen` and closes the open one before falling through. This central dispatch is brittle — the rewrite should use per-screen `BackHandler`.

## Filter functions

Each screen does its own client-side filter in the composable. Typical pattern:

```kotlin
items.filter {
    if (searchKey.isBlank()) return@filter false  // some screens; others show all when blank
    it.Name?.contains(searchKey, ignoreCase = true) == true
        || it.ShortName?.contains(searchKey, ignoreCase = true) == true
        || it.itemType?.name?.contains(searchKey, ignoreCase = true) == true
}.sortedBy { ... }
```

Inconsistencies:
- Some screens hide all results when query is blank (Ammo search), others show full list (Flea).
- Field set varies: some only search `Name`, others `Name + ShortName + itemType + description`.

The rewrite should standardize:
- Empty query → show full list (so opening search isn't surprising)
- Search across `name + shortName + description` consistently
- Optional category-aware filtering ("ammo:" prefix etc.)

## Global / cross-feature search

The app does NOT have a global search across all features (no single search box that searches items + quests + barters + hideout). Adding one would be a meaningful upgrade.

## Acceptance criteria for parity

- [ ] Each list screen has search affordance in toolbar.
- [ ] Search opens an inline text field replacing the toolbar.
- [ ] Back closes search.
- [ ] Per-screen filter logic.

## Rewrite recommendations

- Single `SearchState` API instead of per-VM base class.
- Use Compose `BackHandler` blocks per screen.
- Consider global search (`/global-search` route) with sections for items, quests, barters, crafts, hideout.
- FTS index in Room/Realm for fast cross-cutting search.
