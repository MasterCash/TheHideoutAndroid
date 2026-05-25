# Signing & Secrets

## Signing config

Defined in `app/build.gradle.kts`:

```kotlin
signingConfigs {
    create("release") {
        storeFile        = file(System.getenv("KEYSTORE_PATH")     ?: "../TheHideoutKeystore.jks")
        storePassword    = System.getenv("KEYSTORE_PASSWORD")
        keyAlias         = System.getenv("KEYSTORE_ALIAS")
        keyPassword      = System.getenv("KEYSTORE_ALIAS_PASSWORD")
        enableV1Signing  = true
        enableV2Signing  = true
    }
}

buildTypes {
    named("release") {
        isDebuggable = false
        isMinifyEnabled = true
        signingConfig = signingConfigs.getByName("release")
    }
}
```

- **Local fallback:** `../TheHideoutKeystore.jks` (one level above the project root). This file is NOT in the repo; the owner keeps it locally.
- **CI:** Sets `KEYSTORE_PATH` to the decoded keystore artifact path; reads other vars from env (`KEYSTORE_PASSWORD`, `KEYSTORE_ALIAS`, `KEYSTORE_ALIAS_PASSWORD`).
- **V1 + V2 signing** both enabled (could simplify to V2/V3 only on min SDK 24+).

Debug builds use the standard Android debug keystore (`~/.android/debug.keystore`).

For the rewrite: enable V3 + V4 signing as well (`enableV3Signing = true`, `enableV4Signing = true`). They're additive.

## Secrets in the repo (need rotation in the rewrite)

The following secrets are **checked into source** and should be rotated when forking / rewriting:

| Where | Secret | What it controls |
|---|---|---|
| `app/google-services.json` | Firebase project config | Auth, Firestore, RTDB, FCM, App Check |
| `AndroidManifest.xml` (line 90) | `AIzaSyAoGF3VmwlS_KJtYUq0fCuwuf2w1HCgElU` | Google Maps API key |
| `AndroidManifest.xml` (line 200) | `https://40cb2a7b02fb47cdb3cb1350e3c54909@o4504563082133504.ingest.sentry.io/4504563084099584` | Sentry DSN |
| `Application.kt` (`setupQonversion`) | `QGPONvV6rgfVxSM74fv5aID13TuunIu3` | Qonversion project key |
| `RealmModule.kt` (`atlas` setup) | `android-quwic` | MongoDB Atlas Realm app id |
| `Application.kt` | `https://hideout-tracker.firebaseio.com`, `https://hideout-flea-market.firebaseio.com` | RTDB instance URLs |

Maps API key restrictions, Firebase App Check, and Play Integrity bind these to the signed APK so they're not as exposed as raw API keys would be — but the rewrite should still rotate them and add lock-down configs from day one.

## Secrets in CI (GitHub Actions)

| GitHub secret | Format | Used by |
|---|---|---|
| `KEYSTORE_FILE` | base64-encoded keystore (JKS or PKCS12) | All release builds |
| `KEYSTORE_PASSWORD` | plain text | All release builds |
| `KEY_ALIAS` | plain text | All release builds |
| `KEY_PASSWORD` | plain text | All release builds |
| `GPLAY_SERVICE_ACCOUNT_KEY_JSON` | base64-encoded GCP service-account JSON | Play uploads (must have "Service Account User" role + Play Developer API access on the Play account) |
| `GOOGLE_APP_CREDENTIALS` | base64-encoded service-account JSON | Firebase App Distribution |
| `SENTRY_AUTH_TOKEN` | sentry.io auth token | Sentry release tagging + source-map upload |
| `SENTRY_ORG` | plain text | Sentry release |
| `SENTRY_PROJECT` | plain text | Sentry release |

Decoded via `timheuer/base64-to-file@v1` in `decode_secrets.yml`. The decoded keystore is uploaded as a `keystore` artifact so subsequent jobs can use it without redecoding (and without leaking via env var in process listings).

In the rewrite: switch to **Workload Identity Federation** for Google Cloud / Play access so you don't have to manage long-lived JSON keys.

## App Check

`Application.onCreate`:

```kotlin
val firebaseAppCheck = FirebaseAppCheck.getInstance()
firebaseAppCheck.installAppCheckProviderFactory(
    if (isDebug()) DebugAppCheckProviderFactory.getInstance()
    else PlayIntegrityAppCheckProviderFactory.getInstance()
)
```

- **Debug builds**: use Debug provider — the debug token must be added to App Check console allowlist (auto-printed in logcat).
- **Release builds**: Play Integrity. Requires the SHA-256 of the signing key to be registered in App Check console.

Enforced on:
- Firestore reads/writes
- RTDB reads/writes
- FCM topic subscribes

Not enforced on:
- Auth (FirebaseUI)
- Remote Config

In the rewrite: keep this; it cuts spam abuse considerably.

## Local development setup

To build locally on a fresh checkout:

1. **Touch `local.properties`** (Android SDK path is auto-filled by Android Studio; CI uses an empty file).
2. **Place keystore** at `../TheHideoutKeystore.jks` OR set `KEYSTORE_PATH` env var. Only needed for release builds — debug builds work without it.
3. **Firebase setup:** `app/google-services.json` is already checked in. For your own fork, replace this with your own Firebase project's file.
4. **Maps API key:** Replace the hardcoded key in `AndroidManifest.xml` with your own (or use a debug-restricted key).
5. **Optional:** rotate Sentry DSN and Qonversion key if you don't want telemetry / billing routed to the original project.

## Secret-hygiene checklist for the rewrite

- [ ] Move all secrets to `local.properties` + `BuildConfig` fields (use the Secrets Gradle plugin, which is already applied but unused).
- [ ] Add `local.properties` to `.gitignore` (already done; verify).
- [ ] Add an `local.properties.example` documenting required keys.
- [ ] Provide a "dev Firebase project" pattern — `app/src/debug/google-services.json` can override the prod file for debug builds.
- [ ] Rotate the Maps API key and add an SHA-1 restriction to the production signing key.
- [ ] Consider per-build-type Sentry DSNs (separate prod and debug projects).
- [ ] Use the `BuildConfig.QONVERSION_KEY` pattern rather than hardcoding.
