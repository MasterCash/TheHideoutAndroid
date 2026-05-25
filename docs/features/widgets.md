# Home-screen Widget — Single Price

A single-cell home-screen widget displaying the current flea-market price of one user-selected item.

## Components

| File | Purpose |
|---|---|
| `widgets/SinglePriceWidget.kt` | `AppWidgetProvider` — renders the widget RemoteViews on update |
| `widgets/WidgetPickerActivity.kt` | Launches when user adds the widget; lets them pick the item |
| `res/xml/single_price_widget_info.xml` | Widget metadata (size, configure activity) |

Registered in `AndroidManifest.xml`:
```xml
<receiver android:name=".widgets.SinglePriceWidget" android:exported="true">
    <intent-filter><action android:name="android.appwidget.action.APPWIDGET_UPDATE" /></intent-filter>
    <meta-data android:name="android.appwidget.provider" android:resource="@xml/single_price_widget_info" />
</receiver>
<activity android:name=".widgets.WidgetPickerActivity"
          android:exported="true"
          android:theme="@style/Theme.TheHideout.Launcher.NoActionBar">
    <intent-filter><action android:name="android.appwidget.action.APPWIDGET_CONFIGURE" /></intent-filter>
</activity>
```

## Add-widget flow

1. User drops the widget on home screen.
2. `WidgetPickerActivity` opens (configure activity).
3. User searches for an item via `PickerActivity`-like interface.
4. User selects → `widgetId → itemId` mapping saved to SharedPreferences `"widgets"`.
5. Activity finishes with `RESULT_OK` + `EXTRA_APPWIDGET_ID`.
6. `SinglePriceWidget.onUpdate(...)` runs, builds RemoteViews showing the item.

## Widget RemoteViews layout

- Item icon (left)
- Item short name (top right)
- Current low price (large, right)
- "Updated Xm ago" (small caption)

Background: dark surface (matches app theme).

## Refresh behavior

The widget refreshes:
- Periodically — `SinglePriceWidget.UPDATE_PERIOD` (in `single_price_widget_info.xml` — likely 30 min minimum due to Android limits)
- After every `PriceUpdateWorker` run — the worker broadcasts `AppWidgetManager.ACTION_APPWIDGET_UPDATE` for all `SinglePriceWidget` instances at the end of its work (see `PriceUpdateWorker.kt:35-41`)

## Tap behavior

Tap widget → opens `FleaItemDetail` for that item (or `NavActivity` if data is unavailable).

## Data sources

- SharedPreferences `"widgets"` — `widgetId: Int → itemId: String`
- `tarkovRepo.getItemByID(itemId)` (run synchronously off the main thread inside `onUpdate`)
- `Item.pricing.lastLowPrice` for the displayed value

## Premium gating

Possibly multiple widgets are premium-gated; verify. Single widget is free.

## Edge cases

- Widget added but item later not in DB (item deleted from game) → "?" placeholder + reconfigure prompt.
- Sync hasn't run yet → "—" placeholder.
- App uninstalled but widget remains (impossible — widget removed with app).
- Multiple widget instances → each tracks its own item via `widgetId`.

## Acceptance criteria

- [ ] Widget can be added to home screen.
- [ ] Configure activity lets user pick any item.
- [ ] Widget shows current price.
- [ ] Refreshes after each sync.
- [ ] Tap opens item detail.

## Rewrite notes

- Migrate to Jetpack Glance for Compose-style widget definition.
- Add larger widget sizes (2x1, 2x2) for showing trend chart.
- Reconfigure-on-tap (long-press handler) so users can change the watched item.
