# Traders

Per-trader screen showing the trader's barters and cash offers at the user's current loyalty level. Plus a restock-timers tool.

## Entry points

Drawer expandable "Traders" section — 7 traders (identifiers 501-507):
- Prapor → `trader/prapor`
- Therapist → `trader/therapist`
- Skier → `trader/skier`
- Peacekeeper → `trader/peacekeeper`
- Mechanic → `trader/mechanic`
- Ragman → `trader/ragman`
- Jaeger → `trader/jaeger`

Also from FCM restock push (`NavActivity` reads `trader` extra and navigates).

Plus drawer "Trader Restock Timers" (id 404, route `restock`) → `RestockTimersScreen`.

## Screens

### `TraderScreen(trader)`

Tabbed by **loyalty level** (LL1-LL4):
- Bar at top with the user's current level for this trader (settable) and 4 tabs.
- Each tab body shows offers + barters at that level.

Sections per level:
- **Cash offers** — items you can buy with currency (RUB/USD/EUR)
- **Barters** — items you can trade for
- **Tasks unlocked** — quests that unlock additional offers at this level

Cash offer card:
- Item icon + short name
- Price + currency
- "Buy {N} per restock" if limited
- Task-unlock indicator if quest-gated
- Tap → flea item detail

Sort options:
- Price asc/desc
- Name
- Profit (offer price − current flea value, useful for spotting reseller items)

The user's `praporLevel` / `therapistLevel` / etc. setting drives the default tab (one level above unlocked, so they see what's next).

#### Data source for offers

`apolloClient.query(TradersQuery())` — fetched on screen load (not cached locally per-trader). Returns `levels: [{ id, level, cashOffers: [...], barters: [{ id }] }]`.

Barter ids are joined with `tarkovRepo.getAllBarters()` to get the full barter detail.

### `RestockTimersScreen` (drawer route `restock`)

Live ticker of all 7 traders' next-restock times.

Each row:
- Trader portrait
- "Restocks in HH:MM:SS"
- Last-restock timestamp
- Toggle for restock notification (mirrors `{trader}RestockAlert` settings)

Time calculation uses `Application.traders` (bundled `traders.json`) + `traderResetTime` from Apollo `TradersQuery` (`Trader.resetTime`). Tick on a 1-second timer.

The actual push notification is sent server-side based on these timers + the user's per-trader `*RestockAlert` flags being true.

## Data sources

- `apolloClient.query(TradersQuery())`
- `tarkovRepo.getAllBarters()` — for barter detail join
- `tarkovRepo.getItemByID(ids)` — item resolution
- `UserSettingsModel.{trader}Level` enum 1..4
- `Application.traders: Traders` — bundled metadata (icons, restock interval base)
- RTDB `users/{uid}/{trader}RestockAlert` — read by backend for push targeting

## State

`TraderScreen` is mostly stateless — uses `LaunchedEffect` to load via Apollo. No dedicated ViewModel currently.

`RestockTimersScreen` uses a `LaunchedEffect` with `while (true) { delay(1000); recompose }` pattern.

## Edge cases

- Trader screen mid-fetch: shows loading spinner.
- Apollo fetch failure: shows error + retry.
- Offline: cached Apollo data shown if normalized cache wired (currently it's not — see [`../data/graphql-tarkov-dev.md`](../data/graphql-tarkov-dev.md)).
- User trader level higher than the API returns levels for → tab disabled.
- Fence has no levels in this UI (he's always LL1).

## Premium gating

None observed.

## Acceptance criteria

- [ ] Per-trader screen with 4 LL tabs.
- [ ] Default tab = user's current level (or +1).
- [ ] Cash offers + barters per level.
- [ ] Currency conversion (USD/EUR shown alongside RUB).
- [ ] Restock timers screen counts down every second for all 7 traders.
- [ ] Per-trader notification toggle.
- [ ] FCM restock push opens the right trader screen.

## Rewrite notes

- Cache `TradersQuery` results in Realm or Room — current screen re-fetches on every entry.
- Restock-timer UI redraws every second; throttle to 1 Hz with `currentRecomposeScope.invalidate()` to avoid full rebuild.
- The trader-level setting is in `UserSettingsModel` as 4 separate enums — consider a single map.
