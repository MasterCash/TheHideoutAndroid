# Feature Catalog

Every user-facing feature in the app, with a one-line summary and a link to the implementation-grade spec. Roughly grouped by intent. Routes shown are the existing Compose `NavHost` routes; activities are noted where the feature lives outside the host.

## Items / reference

- [Ammunition](ammunition.md) — `ammunition/{caliber}` — Browse, sort, search every ammo by caliber. Shows damage, penetration, armor-effectiveness grid.
- [Gear](gear.md) — `gear/{category}` — Armor / Backpacks / Rigs / Eyewear / Facecover / Headsets / Headwear lists with stats.
- [Keys](keys.md) — `keys` — Every key in the game, with location and usage info; tracks "have" state per user.
- [Medical](medical.md) — `medical` — All medical items (meds, painkillers, surgical kits) with effects + use-time.
- [Provisions](provisions.md) — `food` — Food & drink items with energy/hydration values.
- [Skills](skills.md) — `skills` — Browse character skills, view perks at each level. `SkillDetailActivity` per skill.
- [Weapons](weapons.md) — `weapons/{classID}` — Browse by class (AR, SMG, etc.); detail screen with mod tree; builder for custom loadouts; mod picker; weapon mods catalog.

## Game economy

- [Flea Market](flea-market.md) — `flea` — The headline feature: searchable item list with live prices, sort/filter, detail with 7-day price chart, watchlist & shopping list, OCR scanner integration.
- [Bitcoin](bitcoin.md) — `bitcoin` — Live bitcoin price in EFT, profit calc for bitcoin farm hideout module.
- [Currency Converter](currency.md) — `currency_converter` — RUB ⇄ USD ⇄ EUR using in-game trader rates.
- [Traders](traders.md) — `trader/{trader}` — Per-trader screen showing barters + cash offers at the user's loyalty level. Restock timers tool (`restock`).
- [Barters](barters.md) — `BarterDetailActivity` — Trader barter detail; not directly nav'd but reachable from items/quests/crafts.
- [Crafts](crafts.md) — `CraftDetailActivity` — Hideout craft detail; reachable from items/quests/hideout.

## Progression

- [Quests](quests.md) — `quests` — Tracker for all quests by trader, with objective progress, FIR requirements, prerequisites. In-raid focused mode.
- [Hideout](hideout.md) — `hideout` — Build tracker for hideout stations; per-station detail with required items, prerequisites, level XP.
- [Needed Items grid](flea-market.md#needed-items-tab-fleamarketneededscreen) — `neededGrid` — Cross-section view: items the user still needs for quests + hideout combined.

## Maps & combat

- [Maps](map.md) — drawer `map_interactive`/`map_static`/`map_info` — Static images and an interactive Google-Maps-based map with custom markers for loot, exits, quest items.
- [Bosses](bosses.md) — `bosses` — Browse map bosses with HP per body part, equipment, spawn chance/location.
- [Damage Simulator](calculator.md) — `activity:sim` — Compute shot-by-shot damage against a chosen character + armor + helmet, with body-part HP and stim selection.

## Tools

- [Sensitivity Calculator](tools.md#sensitivity-calculator--route-sensitivity) — `sensitivity` — Convert DPI + game sensitivity into mouse-cm/360.
- [Server Ping](tools.md#server-pings--route-server_pings) — `server_pings` — Ping every EFT server, color-coded latency.
- [Price Alerts](tools.md#price-alerts--route-price_alerts) — `price_alerts` — Manage flea-market price alerts (above/below threshold) with push notifications.
- [Item Scanner](ocr.md) — `ItemScannerActivity` — ML Kit OCR of the in-game flea screen; reads item names and shows prices.

## Social

- [Login](login.md) — Inline FirebaseUI flow from the drawer.
- [Team Management](team.md) — `TeamManagementActivity` — Create/join teams via dynamic-link invites; per-member color.
- [Profile](profile.md) — `UserProfileActivity` — User profile view (display name, Discord username, player level).

## System

- [News](news.md) — `news` — Developer Tracker feed: BSG dev/community manager posts.
- [Server Status](server-status.md) — `ServerStatusActivity` + drawer badge — Current EFT server status with notification opt-in.
- [Premium](premium.md) — `PremiumPusherActivity` — Paywall for premium features.
- [Settings](settings.md) — `SettingsActivity` — Trader levels, opening screen, notification toggles, item color overrides, language, etc.
- [Pickers](pickers.md) — `PickerActivity` — Generic item picker reused by the weapon builder, sensitivity calc, etc.
- [Widgets](widgets.md) — `SinglePriceWidget` — Home-screen widget showing one item's current flea price.
- [Search](search.md) — Cross-app search behavior (toolbar pattern, FleaViewModel-driven flea search).

## Drawer-only

These aren't features per se but live in the drawer:

- **Game-clock header** — Two real-time-derived in-game clocks (left/right). FAB in the middle opens player-level input.
- **Server-status badge** — Colored badge on the "Server Status" drawer item from Apollo `ServerStatusQuery`.
- **Premium banner** — Visible when `!isPremiumUser && !hidePremiumBanner`.
