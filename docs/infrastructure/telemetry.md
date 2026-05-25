# Telemetry

Three telemetry stacks ship concurrently. For the rewrite, **drop one of Crashlytics / Sentry** — they overlap.

| Stack | Plugin | Auto-init | What it captures |
|---|---|---|---|
| Firebase Crashlytics | `com.google.firebase.crashlytics` | yes (with `google-services.json`) | crashes + non-fatal exceptions |
| Firebase Performance | `com.google.firebase.firebase-perf` | yes | network call traces, screen render time |
| Firebase Analytics | (KTX dependency, no plugin) | yes | events + screens |
| Sentry | `io.sentry.android.gradle:3.4.1` | yes (DSN in manifest) | crashes, breadcrumbs, transactions, screenshots |

## Firebase Crashlytics

- DI: `AppModule.provideFirebaseCrashlytics()` → `Firebase.crashlytics`.
- Manual non-fatal: `Firebase.crashlytics.recordException(e)` — called in:
  - `Application.setupRemoteConfig()` (Firestore settings init catch)
- Auto-collects all uncaught exceptions.
- User-id: not explicitly set today (TODO — call `setUserId(uid)` on auth state change).

## Sentry

- DSN: `https://40cb2a7b02fb47cdb3cb1350e3c54909@o4504563082133504.ingest.sentry.io/4504563084099584`
- Plugin config:
  ```kotlin
  sentry {
      tracingInstrumentation {
          enabled.set(true)
          features.set(EnumSet.allOf(InstrumentationFeature::class.java) - InstrumentationFeature.DATABASE)
      }
  }
  ```
  Auto-instruments: `COMPOSE`, `OKHTTP`, `FILE_IO`, `THREAD`, `APP_START`, etc. — excludes `DATABASE` (Room/Realm) to keep noise down.
- Manifest meta-data:
  - `io.sentry.dsn` → DSN
  - `io.sentry.breadcrumbs.user-interaction = true` — adds taps/scrolls as breadcrumbs
  - `io.sentry.attach-screenshot = true` — captures screenshot on crash (PII risk — disable if data-sensitive)
- Release tagging: CI runs `getsentry/action-release@v1` on every release build, environment = `beta` or `production`.

In the rewrite: pick one of Crashlytics vs Sentry. They produce duplicate crash reports today. Sentry's auto-screenshot + breadcrumbs are the differentiator; Crashlytics' Firebase integration (Analytics correlation, Velocity Alerts) is the other side. If you have no strong preference, **Crashlytics** is the simpler choice for an Android-only app.

## Firebase Performance

Default config; no custom traces. Captures:
- HTTP traces (all OkHttp calls) — but the Apollo client doesn't share the OkHttp instance, so GraphQL calls don't get traced unless you wire `apolloClient.builder().okHttpClient(okHttpClient)`.
- Screen render time per Activity.

Recommendation: add custom traces for the expensive operations (`PriceUpdateWorker.doWork`, sync workers, first-launch DB seed parse).

## Firebase Analytics

`utils/FirebaseExtensions.kt` helpers:

```kotlin
fun log(event: String, itemID: String, itemName: String, contentType: String)
fun logNotification(event: String, itemName: String, contentType: String)
fun logScreen(name: String)
```

### Events logged (sample)

- `notification_receive` — when an FCM push arrives. Parameters: `ITEM_NAME` = trader id, `CONTENT_TYPE` = "TRADER_RESTOCK".
- `SCREEN_VIEW` — manually emitted by some screens via `logScreen(name)`. Not all screens log this.
- Various item-interaction events emitted at favorite/cart-add time (`log(event, itemId, itemName, contentType)`).

Auto-screen-tracking is **disabled** by default in Analytics SDK when the app does its own logging; the in-app `logScreen()` is partial coverage, so screen funnel reports are incomplete.

User properties pushed (in `Application.setupQonversion` and `setupFirebaseAuth`):
- via Qonversion: `FirebaseAppInstanceId`, `CustomUserId`, `Email`, `Name`
- Direct Analytics user properties: none set in code.

### Analytics opt-out

Auto-disabled when the device is on Firebase Test Lab or a Play pre-launch device:
```kotlin
if ("true" == Settings.System.getString(contentResolver, "firebase.test.lab")) {
    Firebase.analytics.setAnalyticsCollectionEnabled(false)
}
```

In the rewrite: add a user-facing toggle in Settings for telemetry opt-out (GDPR / general best practice). Tie it to all three stacks.

## Timber logging

`timber.log.Timber` used everywhere. In `Application.onCreate`:
```kotlin
if (BuildConfig.DEBUG) {
    Timber.plant(DebugTree())
}
```

Release builds plant no tree → no logging in release. Crashlytics has its own log-line buffer (`FirebaseCrashlytics.log`) which is NOT wired to Timber. If you want pre-crash breadcrumbs in release, plant a `CrashlyticsTree` that forwards `WARN`/`ERROR` to `Firebase.crashlytics.log(msg)`.

## Recommendations

1. **One crash reporter.** Drop one of Sentry/Crashlytics.
2. **Plant a release-mode Timber tree** that forwards to Crashlytics/Sentry breadcrumbs.
3. **Set `Crashlytics.setUserId(uid)`** on auth state change.
4. **Custom traces** for sync workers + first-launch.
5. **Telemetry opt-out toggle** in Settings.
6. **Disable screenshot attach in Sentry** if any PII appears on screen (item names, prices are fine; player IGN is borderline).
7. **Tag releases consistently** — current CI tags Sentry releases but not Crashlytics. Use `firebase appdistribution:distribute --release-notes` plus Crashlytics version reporting.
8. **Performance traces around** screen first-paint and worker durations — drive perf optimization decisions.
