# Server Status

Show current EFT server status (Up / Updating / Degraded / Down) plus per-region statuses and ongoing incident messages.

## Entry points

- Drawer: "Server Status" (id 602, sentinel `server_status`) → `ServerStatusActivity`
- Drawer badge — colored badge on the Server Status item showing the current global status
- FCM push (server status update) → opens this activity

## Drawer badge

Computed in `MainDrawer` (`ui/legacy/Drawer.kt`):
```kotlin
LaunchedEffect("drawer") {
    status = apolloClient.query(ServerStatusQuery()).execute().data?.status?.toObj()
}
```

The badge text comes from `status.getBadgeText()`:
- `"OK"` (green) for status `0`
- `"UPD"` (?) for `1`
- `"DEG"` (orange) for `2`
- `"DWN"` (red) for `3`

Color: `status.currentStatusColor()` → `StatusBlue`/`StatusGreen`/`StatusOrange`/`StatusRed`.

Visibility: gated by `UserSettingsModel.showStatusOnHomeScreen`.

## Screen — `ServerStatusActivity`

Sections:
- **Global status** — large status indicator + label
- **Per-region statuses** — list (EU, NA, RU, Asia, etc.) each with own color + label
- **Active messages** — list of incident messages with timestamps, content, type (info/warning/incident), expected solve time
- **Notification settings:**
  - Toggle: receive status notifications (`UserSettingsModel.serverStatusNotifications`)
  - Toggle: update notifications (`UserSettingsModel.serverStatusUpdates`)
  - Toggle: message notifications (`UserSettingsModel.serverStatusMessages`)

Live-refresh on screen open (Apollo query); pull-to-refresh.

## Data sources

- `apolloClient.query(ServerStatusQuery())` — runs on screen open and on the drawer
- FCM pushes (see [`../infrastructure/notifications.md`](../infrastructure/notifications.md)) — pre-formatted text from external backend

## Models

- `ServerStatus` (in `tarkovapi/models/ServerStatus.kt`) — wraps the Apollo response with helper methods.

## Premium gating

None.

## Edge cases

- Apollo failure → drawer badge hidden (no fallback shown).
- No active messages → empty state.
- Status code outside 0..3 → default color.
- Old messages — should be filtered by `solveTime`? Currently shows all.

## Acceptance criteria

- [ ] Drawer badge with colored status code (configurable on/off).
- [ ] Activity with full breakdown (global + regions + messages).
- [ ] Notification toggles save to UserSettingsModel.
- [ ] Pull-to-refresh.
- [ ] FCM push opens this activity.

## Rewrite notes

- The Apollo `ServerStatusQuery` is one of the only screens that benefits from the normalized cache (since it's called from two places).
- Cache status in Realm for offline display.
- Pull-to-refresh should also re-query.
