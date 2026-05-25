# Push Notifications

Three notification channels, dispatched through one `MessagingService`. The actual push generation lives on an external backend (not in this repo) — restock timers, server-status changes, and price alerts are computed server-side and pushed via FCM.

## Channels

Created in `Application.onCreate()` (only on API 26+; older devices ignore channels):

| Channel ID | Display name | Importance | Used for |
|---|---|---|---|
| `SERVER_STATUS` | Server Status | `DEFAULT` | EFT server status updates + messages |
| `TRADER_RESTOCK` | Trader Restocks | `DEFAULT` | Per-trader restock alerts |
| `PRICE_ALERTS` | Price Alerts | `DEFAULT` | User-configured flea-market price alerts |

All channels use the default importance and the app's brand icon (`R.drawable.hideout_shadow_1`).

## FCM Service

`firebase/MessagingService.kt`. `@ExperimentalFoundationApi` (yes, on a service — accidental annotation; remove).

Registered in manifest:
```xml
<service android:name=".firebase.MessagingService" android:exported="false">
    <intent-filter><action android:name="com.google.firebase.MESSAGING_EVENT" /></intent-filter>
</service>
```

### Token

`onNewToken(token)` → `pushToken(token)` (in `utils/FirebaseExtensions.kt`):
```kotlin
fun pushToken(token: String) {
    if (Firebase.auth.currentUser != null) {
        userRefTracker("token").setValue(token)
    }
}
```

The token is written to RTDB at `users/{uid}/token`. The external backend reads this when sending targeted pushes.

### Message dispatch

`onMessageReceived(message)` discriminates `message.data` keys:

```kotlin
if (data.containsKey("title") && data.containsKey("content")
    && !data.containsKey("restock") && !data.containsKey("priceAlert")) {
    // Server status (simple form)
    sendServerStatusNotification(title, content)
}
else if (data.containsKey("data") && !data.containsKey("restock") && !data.containsKey("priceAlert")) {
    // Server status (wrapped JSON form)
    val data = JSONObject(message.data["data"])
    if (data.has("status")) {
        // status change — emoji based on direction
        val title = if (oldStatus > newStatus) "📉 Server Status Update"
                    else "📈 Server Status Update"
        if (UserSettingsModel.serverStatusUpdates.value) sendServerStatusNotification(title, message)
    }
    if (data.has("message")) {
        // status message
        if (UserSettingsModel.serverStatusMessages.value)
            sendServerStatusNotification("New Status Update", content)
    }
}
else if (data.containsKey("restock")) {
    // Trader restock
    if (!UserSettingsModel.globalRestockAlert.value) return
    if (UserSettingsModel.globalRestockAlertAppOpen.value && !isAppInForeground()) return
    val trader = Traders.values().find { it.id.equals(data.getString("trader"), true) } ?: PRAPOR
    sendRestockNotification(title, content, trader)
    logNotification("notification_receive", trader.id, "TRADER_RESTOCK")
}
else if (data.containsKey("priceAlert")) {
    // Price alert
    if (!UserSettingsModel.priceAlertsGlobalNotifications.value) return
    val data = JSONObject(message.data["priceAlert"]).getJSONObject("priceAlert")
    val item = data.getJSONObject("item")     // { id, shortName, iconLink, lastLowPrice }
    val alert = data.getJSONObject("alert")   // { condition, price }
    val whenText = when (alert["condition"]) { "below" -> "dropped below"; "above" -> "risen above" else -> "" }
    val notiText = "${item["shortName"]} has $whenText your alert price of ${alert["price"].asCurrency()}.\n\nCurrent Price: ${item["lastLowPrice"].asCurrency()} 🙌"
    sendPriceAlertNotification("", notiText, item)
}
```

### Notification builders

All three follow the same pattern:
- Title + big-text style body.
- Small icon: `R.drawable.hideout_shadow_1` (brand logo).
- Tap intent → activity.
- Auto-cancel on tap.

| Notification | Tap target | Extras |
|---|---|---|
| Server status | `ServerStatusActivity` | `fromNoti = true` |
| Trader restock | `NavActivity` | `fromNoti = true`, `trader = <id>` (drives `NavActivity` to navigate to that trader's screen via the `delay(100)` post-onCreate handler) |
| Price alert | `FleaItemDetail` | `fromNoti = true`, `id = <itemId>` |

For price alerts, the large icon is loaded async via Coil from `item.iconLink`. The notification id is `System.currentTimeMillis().toInt()` so each alert produces a new notification (no replacement).

For trader restocks, the notification id is the trader's int id (`trader.int`, 0..7) so a second restock for the same trader replaces the first.

### `isAppInForeground()`

```kotlin
fun isAppInForeground(): Boolean {
    val appProcessInfo = ActivityManager.RunningAppProcessInfo()
    ActivityManager.getMyMemoryState(appProcessInfo)
    return appProcessInfo.importance == IMPORTANCE_FOREGROUND
        || appProcessInfo.importance == IMPORTANCE_VISIBLE
}
```

Used to suppress restock pushes when the app is closed (controlled by `globalRestockAlertAppOpen`). The semantics are inverted from what you'd expect: `globalRestockAlertAppOpen = true` means "only notify when app is open". Verify and rename in the rewrite.

## Settings gates

All notifications respect user preferences. Master + per-type:

| Setting | Effect |
|---|---|
| `globalRestockAlert` | If false, drops ALL restock pushes |
| `globalRestockAlertAppOpen` | If true, restock pushes only fire when app is foregrounded (counter-intuitive — see above) |
| `praporRestockAlert`..`jaegerRestockAlert` | Per-trader opt-in (the backend reads these from RTDB when deciding whether to push) |
| `serverStatusNotifications` | Master switch — if false, `sendServerStatusNotification` no-ops |
| `serverStatusUpdates` | If false, status-CHANGE pushes are dropped |
| `serverStatusMessages` | If false, status-MESSAGE pushes are dropped |
| `priceAlertsGlobalNotifications` | Master switch for price alerts |

The per-trader settings are NOT consulted in `MessagingService` — the backend uses them to decide whom to push (server-side filtering). All client-side filtering is by the four master/sub-master flags above.

## Permission (Android 13+)

In `NavActivity.onCreate`:
```kotlin
if (Build.VERSION.SDK_INT >= 33) {
    if (POST_NOTIFICATIONS denied) {
        if (shouldShowRequestPermissionRationale) showRationaleSheet()
        else requestPermissionLauncher.launch(POST_NOTIFICATIONS)
    }
}
```

Rationale sheet uses MaxKeppeler `InfoDialog` with body "The Hideout needs to be able to send you notifications to alert you of restocks and more." Yes/no buttons.

In the rewrite: defer this prompt until the user enables a specific alert (restock toggle or first price-alert creation) so it's contextual.

## Backend (not in this repo)

The external backend that originates pushes:
- Subscribes to Tarkov.dev's data stream (or polls it) for price changes and server-status events.
- Reads per-user RTDB state: `users/{uid}/token`, `users/{uid}/...restockAlert` flags, `priceAlerts/*`.
- Sends FCM messages via the Admin SDK with the appropriate `data` shape.

This backend is **not in this repo**. The rewrite needs an equivalent — recommend a Cloud Function (Node.js) listening on Firestore + the GraphQL endpoint, with the schemas documented above. Decisions:
- **Topics vs targeted**: current setup is targeted (per-token). Topics (`/topics/restock_prapor`) would simplify backend code but lose the per-user setting precision.
- **Throttling**: price alerts should debounce (one notification per item per N minutes), otherwise an item bouncing across the threshold spams.

## Recommendations

1. **Document the FCM data schemas** as a versioned contract between the backend and the app — the current parsing is fragile (string keys, `JSONObject.getString`).
2. **Use FCM message types** properly — current uses are all `data` messages, which are fine, but make the schema explicit.
3. **Move notification building to a NotificationFactory** so the activity-level intent extras are testable.
4. **Notification grouping** — multiple restock alerts within a few minutes should group into a single summary.
5. **Per-channel sound** — let users pick distinctive sounds per channel.
6. **Rename `globalRestockAlertAppOpen`** to `restockAlertOnlyWhenAppOpen` so it reads correctly.
