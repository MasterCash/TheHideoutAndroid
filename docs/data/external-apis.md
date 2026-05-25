# External APIs (non-Firebase, non-Tarkov.dev)

A few features hit third-party APIs directly rather than going through Tarkov.dev or Firebase.

## Developer Tracker — News feed

Used by `features/news/`.

- **Base URL:** `https://api.developertracker.com/escape-from-tarkov/`
- **Endpoint used:** `GET /posts`
- **Client:** Retrofit (`NewsAPIService.kt`)
- **Response:** `NewsItem` (see `features/news/models/NewsItem.kt`) — a list of dev posts (Reddit + Twitter combined) about EFT.
- **Auth:** none.

Caching: none (every screen open re-fetches). Add caching in the rewrite.

The service is community-run; if it goes away, the news screen breaks. Consider proxying through your own backend in the rewrite.

## Google Maps Platform

API key embedded in `AndroidManifest.xml`:
```xml
<meta-data android:name="com.google.android.geo.API_KEY"
           android:value="AIzaSyAoGF3VmwlS_KJtYUq0fCuwuf2w1HCgElU" />
```

Used by `features/map/` (interactive map) — Google Maps SDK for displaying the EFT map tiles via custom tile providers + custom markers.

In the rewrite: rotate this key (it's checked into source) and consider whether MapLibre / Mapbox would be cheaper/better. The map is just custom tiles + markers; you don't need the full Google Maps stack.

## Tarkov Tools (server ping)

`features/tools/ServerPingScreen.kt` pings raid servers directly using TCP/ICMP via the `com.github.stealthcopter:AndroidNetworkTools:0.4.5.3` library. The list of servers is bundled — `tarkovapi/src/main/res/raw/ip.json` — populated from `tarkov-tools.com`'s static server roster. No external API, just direct sockets to the listed IPs.

## Sentry

Crash reporting + tracing. DSN in `AndroidManifest.xml`:
```xml
<meta-data android:name="io.sentry.dsn"
           android:value="https://40cb2a7b02fb47cdb3cb1350e3c54909@o4504563082133504.ingest.sentry.io/4504563084099584" />
```

Auto-instruments everything except `DATABASE` (configured in `app/build.gradle.kts` sentry block — `features.set(EnumSet.allOf(InstrumentationFeature::class.java) - InstrumentationFeature.DATABASE)`).

In the rewrite: keep Sentry OR drop in favor of Firebase Crashlytics alone. The dual setup is redundant. See [`infrastructure/telemetry.md`](../infrastructure/telemetry.md).

## Qonversion (subscription billing)

API key hardcoded in `Application.setupQonversion()`:
```kotlin
QonversionConfig.Builder(this, "QGPONvV6rgfVxSM74fv5aID13TuunIu3", QLaunchMode.SubscriptionManagement)
```

Sits on top of Google Play Billing; provides cross-platform receipt validation, A/B testing, analytics. Sandbox mode is auto-enabled in debug builds.

User properties pushed:
- `FirebaseAppInstanceId` — for cross-system attribution
- `CustomUserId` — Firebase UID
- `Email` — from Firebase Auth
- `Name` — display name

Entitlement checked on app start; result mirrored to `UserSettingsModel.isPremiumUser`.

In the rewrite: evaluate dropping Qonversion if you don't need the analytics layer; Google Play Billing alone is enough.

## tarkovtracker.io (TODO — not yet wired)

User settings include:
- `ttAPIKey: String`
- `ttSync: Boolean`
- `ttSyncQuest: Boolean`
- `ttSyncHideout: Boolean`

These suggest sync with [tarkovtracker.io](https://tarkovtracker.io) is planned. There's no actual code reading these settings to make HTTP calls. README lists "TarkovTracker.io Sync" under **Planned**. Implement in rewrite if desired.

## What's NOT external

The flea-market prices come from **Tarkov.dev's GraphQL endpoint**, not a direct scrape of the BSG game servers. The app has no scraping or client-impersonation code. See [`graphql-tarkov-dev.md`](graphql-tarkov-dev.md).
