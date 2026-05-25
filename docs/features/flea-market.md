# Flea Market

The headline feature. A searchable, sortable, filterable view of every flea-market-tradeable item with live-ish prices from Tarkov.dev, plus per-item detail with price history, watchlist (favorites), shopping cart, and the cross-cutting "Needed Items" view.

## Entry points

- Drawer: "Flea Market" (`identifier 107`, route `flea`). **Default opening screen** for the app (per `UserSettingsModel.openingScreen = FLEA`).
- Drawer: "Needed Items" (`identifier 116`, route `neededGrid`).
- Result from a FCM "Price Alert" push → `FleaItemDetail` with `id` extra.
- "Add to Cart" buttons throughout the app (quest detail, hideout detail) → write to RTDB `users/{uid}/cart/{itemId}`; cart tab reflects it.

## Screens

The `FleaMarketScreen` is a **nested NavHost** with its own bottom navigation bar. Four tabs:

| Tab | Route | Composable |
|---|---|---|
| Items | `FleaMarketScreens.Items` | `FleaMarketListScreen` |
| Favorites | `FleaMarketScreens.Favorites` | `FleaMarketFavoritesList` |
| Needed | `FleaMarketScreens.Needed` | `FleaMarketNeededScreen` |
| Shopping Cart | `FleaMarketScreens.ShoppingCart` | `ShoppingCartScreen` |

### Top bar

- **Title:** "Flea Market"
- **Search** (icon) → opens `SearchToolbar`.
- **Sort** (icon) → opens MaxKeppeler `ListDialog` (Material 3 themed). Options:
  - Name
  - Price: Low → High
  - Price: High → Low
  - Price Per Slot
  - Change Last 48H: Low → High
  - Change Last 48H: High → Low
  - Insta Profit: Low → High (sell-to-trader price minus item price)
  - Insta Profit: High → Low
  - Time Updated
  Persists to `UserSettingsModel.fleaSort: Int`.
- **Overflow menu** (varies per tab):
  - Items / Favorites / Cart: "Refresh Prices" (enqueues `OneTimeWorkRequest<PriceUpdateWorker>`), "Set Trader Levels" (opens `UserProfileActivity`).
  - Needed: "Help" (shows usage dialog explaining tap/double-tap/long-tap behaviors).

### Items tab (`FleaMarketListScreen`)

`LazyColumn` of `FleaItem` cards, one per item that has pricing data.

Filtering applied (top to bottom):
1. `searchKey` (toolbar) — case-insensitive substring on `Name`, `ShortName`, `itemType.name`.
2. `UserSettingsModel.fleaHideTime` — drops items whose `pricing.updated` is older than (24h / 7d / 14d / 30d). `NONE` keeps all.
3. `UserSettingsModel.fleaHideNonFlea` — drops items where `itemType == NOFLEA` (banned + FIR-only).
4. Sort per `UserSettingsModel.fleaSort`.

Each card:
- Icon — variant from `UserSettingsModel.fleaIconDisplay` (`ORIGINAL` / `TRANSPARENT` / `GAME`).
- Name — either `Name` or `ShortName` depending on `UserSettingsModel.fleaVisibleName`.
- Price — chosen from `UserSettingsModel.fleaVisiblePrice` (DEFAULT / LAST / LOW / AVG / HIGH).
- Trader price (smaller) — BEST_SELL or BEST_BUY per `UserSettingsModel.fleaVisibleTraderPrice`.
- 48h change badge — color-coded green/red.
- Per-slot price if width × height > 1.

Tap → `FleaItemDetail` with `id` extra.
Long-press → context dialog (Add to Cart, Add to Needed Items, Favorite, Set Price Alert).

### Favorites tab (`FleaMarketFavoritesList`)

Same card list, filtered to `Favorites.items` set (DataStore). Sort options behave the same way (note: sort-by-price uses `priceDisplay` so the displayed price is what's actually sorted).

Empty state: "No favorites yet." Tip text.

### Needed Items tab (`FleaMarketNeededScreen`)

`LazyVerticalGrid` (52 dp tiles) of items the user has marked as needed (via long-press on quest items, hideout requirements, or quest objective items elsewhere in the app). User data comes from RTDB `users/{uid}/items/{itemId}` (model `User.UNeededItem` with `has`, `hideoutObjective`, `questObjective`, `user`).

Each tile:
- Icon (`pricing.getCleanIcon()`).
- Count badge `${has}/${totalNeeded}` — green when fully obtained, gray otherwise.
- **Tap**: increments `has` (`ServerValue.increment(1)`) if not yet complete; if already complete, opens item detail.
- **Double-tap**: decrements `has` if > 0.
- **Long-press**: opens item detail.

Sort options match other tabs.

Total-needed = sum of all hideout-module quantities + quest-objective quantities + manual user additions, computed by `UNeededItem.getTotalNeeded()`.

First-time visit shows a help dialog via `onlyOnce("fleaNeededItemsHelper")` (Skydoves Only — fires once).

### Shopping Cart tab (`ShoppingCartScreen`)

Items the user has explicitly added to their cart. RTDB `users/{uid}/cart/{itemId}: Int`.

Per item: icon, name, quantity, current price, total. Quantity controls (+/-). Remove (set to 0).

Total at top — sum of `quantity × price` across all cart items.

### `FleaItemDetail` (Activity)

Full item detail page. Sections:
- **Header** — large image, name, short name, base price, weight, slot size.
- **Pricing** — current best buy + best sell across all vendors (flea + traders). Updated timestamp.
- **Price chart** — 7-day low-price chart from Apollo `HistoricalItemPricesQuery(id)`. Toggle via `UserSettingsModel.showPriceGraph`.
- **Vendors** — list of all `Pricing.sellFor` and `buyFor` with requirements (trader level, flea level, quest unlock).
- **Required by quests** — `tarkovRepo.getQuestsWithItemID(id)` list. Tap → quest detail.
- **Required by barters** — `tarkovRepo.getBartersWithItemID(id)`. Tap → barter detail.
- **Required by crafts** — `tarkovRepo.getCraftsWithItemID(id)`. Tap → craft detail.
- **Required by hideout** — derived from `hideoutList`.
- **Used in containers / contains items** — for cases/rigs/backpacks.
- **Wiki link** button.
- **Favorite toggle** — adds/removes from `Favorites.items`.
- **Add to Cart** button (gated by `UserSettingsModel.showAddToCardButton`).
- **Set Price Alert** button — opens dialog to configure above/below threshold; writes to RTDB `priceAlerts/{newId}`.

## Data sources

- `navViewModel.allItems: LiveData<List<Item>>` — populated from `tarkovRepo.getAllItems()` (the lean projection) — used by the list/grid views.
- `tarkovRepo.getItemByID(id)` — full row for detail.
- `tarkovRepo.getQuestsWithItemID(id)`, `getBartersWithItemID(id)`, `getCraftsWithItemID(id)` — for detail's related sections.
- `apolloClient.query(HistoricalItemPricesQuery(id))` — 7-day chart data.
- `Favorites.items: StorageSetting<Set<String>>` (DataStore "favorites") — favorite item IDs.
- RTDB `users/{uid}/items/{itemId}` — needed counts.
- RTDB `users/{uid}/cart/{itemId}` — cart quantities.
- RTDB `priceAlerts/{alertId}` — user-configured alerts (also see [`tools.md#price-alerts`](tools.md)).

## State / ViewModels

- `FleaViewModel : SearchViewModel` (in `features/flea_market/viewmodels/`):
  - `sortBy: LiveData<Int>` (mirrors `UserSettingsModel.fleaSort`)
  - `item: LiveData<Item>` — selected detail item
  - `userData: LiveData<User?>` — full RTDB `users/{uid}` snapshot (for cart, needed-items counts)
  - `refreshList()` — enqueues PriceUpdateWorker
- The detail screen has its own activity-scoped state.

## Settings that affect this feature

See [`../data/user-settings.md#flea-market`](../data/user-settings.md) for full list:
- `fleaSort`, `fleaHideTime`, `fleaIconDisplay`, `fleaHideNonFlea`
- `fleaVisiblePrice`, `fleaVisibleTraderPrice`, `fleaVisibleName`
- `showPriceGraph`, `showAddToCardButton`
- `priceAlertsGlobalNotifications` (master switch for the alert notifications)

## Edge cases

- Items with no pricing → excluded from lists (the `getAllItems` query JOINs on `pricing_table` with `NOT NULL`).
- Items with stale pricing (>24h) but `fleaHideTime == NONE` → still shown.
- User offline → list works from local Room cache; price chart and historical query fail silently.
- New install before first sync → list is empty; loading spinner shown. User can pull "Refresh Prices" or wait for the scheduled worker.
- `userData == null` (not signed in or RTDB listener not attached yet) → Needed tab and Cart tab show empty states.

## Premium gating

Per code observation, the flea screen itself is fully free. Premium considerations:
- Price alert creation may be gated to N-per-free-user (verify in `PriceAlertsScreen`).
- The 7-day chart may be hidden behind premium (verify; `showPriceGraph` setting is universal, but the chart data load may check `isPremiumUser`).

## Acceptance criteria for parity

- [ ] Bottom nav with 4 tabs in this order: Items, Favorites, Needed, Cart.
- [ ] Items tab shows every priced item, default sort `Price: Low to High` (sortIndex 1 — verify against `fleaSort` default of `2` which is "Price: Low to High" per UI labels).
- [ ] Search filters on name + shortName + itemType.
- [ ] Sort options match the 9 listed; selection persists.
- [ ] Settings-driven price/icon/name display.
- [ ] `fleaHideTime` actually drops stale items.
- [ ] Favorites tab reads from DataStore.
- [ ] Needed grid honors the tap/double-tap/long-press contract.
- [ ] Cart tab reads RTDB and supports +/-/remove.
- [ ] Detail screen: header, vendor list, related quests/barters/crafts/hideout, wiki link, favorite, cart, price alert.
- [ ] 7-day chart via Apollo.
- [ ] "Refresh Prices" enqueues a one-shot sync.
- [ ] First-launch Needed tab shows help dialog (once).
- [ ] Push from price-alert opens `FleaItemDetail` for the right item.

## Notes for the rewrite

- The nested `NavHost` inside `FleaMarketScreen` works but means deep links into Favorites/Needed/Cart go through the parent route `flea` first. Consider flattening to top-level routes.
- The Needed tab's interaction model (tap = +1, double-tap = -1, long-press = open) is unconventional and explained only via a one-time help dialog. The rewrite should use explicit +/-/open buttons.
- Sort options use integer indices stored as `Int` in DataStore — switching the sort option order is a breaking change. Use string keys instead.
