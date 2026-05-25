# Tools

Three utility screens collected in the drawer's "Tools" section.

## Entry points (Tools drawer subsection)

- Bitcoin Price (id 401) — see [`bitcoin.md`](bitcoin.md)
- Currency Converter (id 402) — see [`currency.md`](currency.md)
- Sensitivity Calculator (id 403) — covered here
- Trader Restock Timers (id 404) — see [`traders.md`](traders.md#restocktimersscreen-drawer-route-restock)
- Price Alerts (id 405) — covered here
- Server Pings (id 406) — covered here
- Item Scanner (id 407) — see [`ocr.md`](ocr.md)

## Sensitivity Calculator — route `sensitivity`

Screen: `SensitivityCalculatorScreen`.

Layout:
- DPI input (`UserSettingsModel.dpi: Int`, default 400)
- In-game hipfire sensitivity (`UserSettingsModel.hipfireSens: String`, default "0.50")
- In-game aim sensitivity (`UserSettingsModel.aimSens: String`, default "0.50")
- **Armor + helmet picker** — taps open `PickerActivity(type=ARMOR)` / `(type=HELMET)`; the picked items affect mouse sensitivity in-game (EFT applies a penalty)
- Computed output: cm/360° for hipfire and ADS, in cm
- Formula:
  ```
  cm/360 = (16384 * 2.54) / (dpi * sens * weight_factor)
  ```
  weight_factor adjusts for total kit weight (armor + helmet)

ViewModel — `SensitivityViewModel`:
- `dpi: MutableLiveData<Int>`
- `hipfireSens: MutableLiveData<String>`
- `aimSens: MutableLiveData<String>`
- `selectedArmor: MutableLiveData<Item?>`
- `selectedHelmet: MutableLiveData<Item?>`
- Computed `cm360Hipfire`, `cm360ADS` as derived LiveData

Save button persists to `UserSettingsModel`.

## Server Pings — route `server_pings`

Screen: `ServerPingScreen`.

Tests latency to every EFT raid server.

Layout:
- "Ping All" button at top → triggers ping for every IP
- `LazyColumn` of server rows:
  - Region / cluster (US East 1, EU 1, etc.)
  - IP address
  - Ping in ms — color-coded (Ping0 / Ping80 / Ping100 / Ping200 / Ping300 / Ping400 / Ping500 from `tarkovapi/Colors.kt`)
  - "Refresh" individual server button
- Sort by ping ascending (best servers first)

Data source: bundled `tarkovapi/res/raw/ip.json` — static list of `[ { name, region, ip }, ... ]`. Pinging via `com.github.stealthcopter:AndroidNetworkTools` library (TCP or ICMP).

No persistence; results are runtime-only.

## Price Alerts — route `price_alerts`

Screen: `PriceAlertsScreen`.

Manage user-configured flea-market price alerts.

Layout:
- Top section: "Master toggle" → `UserSettingsModel.priceAlertsGlobalNotifications`
- `LazyColumn` of alerts:
  - Item icon + name
  - Condition icon (greater-than / less-than)
  - Threshold price
  - Current item price (for comparison)
  - "Persistent" toggle (Persistent = doesn't auto-disable after firing once)
  - Enable/disable toggle
  - Delete button
- "Add Alert" FAB → opens flea-item picker, then condition+price dialog

Model: `PriceAlert` (in `firebase/PriceAlert.kt`):
```kotlin
data class PriceAlert(
    var uid: String? = null,
    var itemID: String? = null,
    var price: Long? = null,
    var condition: String? = null,         // "above" | "below"
    var enabled: Boolean? = null,
    var persistent: Boolean? = null,
    var token: String? = null,             // FCM token at creation time
    var reference: DatabaseReference? = null,
)
```

Storage: RTDB `priceAlerts/{alertId}` — backend reads this to push notifications when conditions trigger.

## Premium gating

- **Number of alerts** — free users likely limited to N (verify); premium unlimited.
- Sensitivity calculator + server ping: free.

## Acceptance criteria — Sensitivity

- [ ] DPI / hipfire / aim sens inputs.
- [ ] Armor + helmet picker integration.
- [ ] Live-computed cm/360.
- [ ] Persist to UserSettingsModel.

## Acceptance criteria — Server Ping

- [ ] List all bundled servers.
- [ ] Ping individually + ping all.
- [ ] Color-coded results.
- [ ] Sort by ping.

## Acceptance criteria — Price Alerts

- [ ] List user's alerts from RTDB.
- [ ] Add alert with item picker + condition + price.
- [ ] Toggle enable/disable, persistent.
- [ ] Delete alert.
- [ ] Master notifications toggle.

## Rewrite notes

- Sensitivity calc — formula matches EFT's; verify after balancing patches.
- Server ping — `AndroidNetworkTools` library is old/unmaintained; consider replacing with a small custom TCP/UDP ping helper.
- Price alerts model could move to Firestore for simpler queries; current RTDB shape is fine but inconsistent with rest of v2 data.
