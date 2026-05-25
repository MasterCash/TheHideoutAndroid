# Build & Flavors

Standard Android Gradle build with two product flavors. JDK 11 required. ktlint enforced project-wide.

## Toolchain

- **Gradle:** `gradle/wrapper` — use `./gradlew` / `gradlew.bat`
- **AGP / Kotlin:** versions in `gradle/libs.versions.toml`
- **JDK:** 11 (`jvmToolchain(11)` in every module; CI sets `temurin` / Java 11)
- **Kotlin:** `jvmTarget = 11`, `sourceCompatibility = 11`, `targetCompatibility = 11`
- **Compose compiler extension:** `1.3.2`
- **Apollo plugin:** `3.7.4`
- **Realm Kotlin plugin:** see versions toml
- **ktlint Gradle plugin:** `org.jlleitschuh.gradle.ktlint:11.1.0` applied to ALL subprojects with `debug.set(true)`

## SDK versions

| Module | min | target | compile |
|---|---|---|---|
| `:app` | 24 | 33 | 33 |
| `:tarkovapi` | 23 | 33 | 33 |

Min SDK 24 because of an unspecified API. Bump to 24+ in the rewrite is fine; raising to 26 unlocks `NotificationChannel` natively and removes some legacy code paths.

## Flavors

```kotlin
// app/build.gradle.kts
flavorDimensions.add("version")
productFlavors {
    create("beta") {
        dimension = "version"
        versionNameSuffix = " Beta"
    }
    create("full") {
        dimension = "version"
    }
}
```

Combined with build types this yields:

| Variant | Use |
|---|---|
| `betaDebug` | Local dev — installs as `com.austinhodak.thehideout` (no `.debug` suffix, see comment) |
| `betaRelease` | CI: pushed to Firebase App Distribution + Play Internal testing track |
| `fullDebug` | Rarely used |
| `fullRelease` | CI: pushed to Play production (10% rollout via fastlane) |

The `beta` flavor only differs in display version (`"1.6.7 Beta"`). Application id is the same as full — they coexist in the Play console as different tracks of the same listing.

## Versioning

- **`versionName`** = `$VERSION` env or `"1.6.7"` fallback
- **`versionCode`** = `$VERSION_CODE` env or `17020` fallback

In CI the version code is computed as `INITIAL_VERSION_CODE (17000) + github.run_number`, and the version name comes from `git describe --tags --abbrev=0`.

The hardcoded `17020` is current at the time of writing — bump when the asset DB (`hideout_database_66.db`) gets replaced.

## Build types

- **`debug`** — default. `applicationIdSuffix = ".debug"` is commented out (was previously used; removed so debug installs collide with release — be careful).
- **`release`** — `isDebuggable = false`, `isMinifyEnabled = true` (R8 with `proguard-rules.pro`), signed with the keystore at `$KEYSTORE_PATH` or `../TheHideoutKeystore.jks`.

R8 rules (`app/proguard-rules.pro`) are needed because Apollo, Realm, Firebase models, Mavericks, and Qonversion all use reflection — keep the rules file when refactoring.

## Build features

```kotlin
buildFeatures {
    viewBinding = true   // legacy fragments
    dataBinding = true   // legacy fragments
    compose = true       // primary
}
```

Drop view/data binding in the rewrite — everything goes Compose.

## Project-wide Kotlin opt-ins

`build.gradle.kts` root:
```kotlin
allprojects {
    tasks.withType<KotlinCompile>().configureEach {
        kotlinOptions {
            freeCompilerArgs = freeCompilerArgs + listOf(
                "-opt-in=androidx.compose.animation.ExperimentalAnimationApi",
                "-opt-in=androidx.compose.material.ExperimentalMaterialApi",
                "-opt-in=androidx.compose.runtime.ExperimentalComposeApi",
                "-opt-in=androidx.compose.ui.ExperimentalComposeUiApi",
                "-opt-in=com.google.accompanist.pager.ExperimentalPagerApi",
                "-opt-in=kotlin.ExperimentalUnsignedTypes",
                "-opt-in=kotlinx.coroutines.ExperimentalCoroutinesApi",
                "-opt-in=kotlinx.coroutines.InternalCoroutinesApi",
                "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api",
            )
        }
    }
}
```

Most of these can be dropped once you're on stable Material 3 / Compose 1.5+.

## Version catalogs

Two TOML version catalogs:
- `gradle/libs.versions.toml` — general dependencies
- `gradle/androidx.versions.toml` — AndroidX-specific (Compose, lifecycle, etc.)

The split is unusual; collapse into one in the rewrite (`libs.versions.toml`).

## Repositories

`settings.gradle.kts`:
```kotlin
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}
```

**JitPack** is needed for MikePenz/MaterialDrawer, MFlisar/MaterialPreferences, MaxKeppeler/sheets, and a handful of others. If you drop the drawer library + sheets in the rewrite, you can drop JitPack too.

## Apollo

```kotlin
apollo {
    service("service") {
        packageName.set("com.austinhodak.thehideout")
        codegenModels.set("responseBased")
    }
}
```

App module uses `responseBased`. Tarkov library module uses default (operation-based) — see [`../data/graphql-tarkov-dev.md`](../data/graphql-tarkov-dev.md). Unify in the rewrite.

## Secrets plugin

`com.google.android.libraries.mapsplatform.secrets-gradle-plugin` is applied to `:app`. Reads from `local.properties` and exposes them at build time. Currently not used to source any secret — Maps API key is hardcoded in the manifest, keystore secrets come from env. Can remove from the rewrite unless you want to move secrets out of source.

## Sentry plugin

```kotlin
sentry {
    tracingInstrumentation {
        enabled.set(true)
        features.set(EnumSet.allOf(InstrumentationFeature::class.java) - InstrumentationFeature.DATABASE)
    }
}
```

Auto-instruments compose, network, file IO, threading. DATABASE is excluded (probably to avoid noise from Room). Sentry plugin uploads source maps and creates a release on every release build (requires `SENTRY_AUTH_TOKEN` env).

## Build commands

```bash
# Daily dev
./gradlew assembleBetaDebug          # build + sign with debug keystore
./gradlew installBetaDebug

# Lint / format
./gradlew ktlintCheck
./gradlew ktlintFormat

# Tests
./gradlew test
./gradlew :app:testBetaDebugUnitTest --tests com.austinhodak.thehideout.SomeTest

# Apollo codegen (one-time / after editing .graphql)
./gradlew generateApolloSources

# Release (requires keystore env)
./gradlew assembleFullRelease        # APK
./gradlew bundleFullRelease          # AAB for Play
```

## Tests

There are unit-test and instrumented-test source sets configured but **almost nothing is actually written**. The codebase ships with only the default `ExampleUnitTest` / `ExampleInstrumentedTest`. CI does not run tests today.

The rewrite MUST ship tests; baseline:
- Unit tests for every ViewModel (using `kotlinx-coroutines-test` and Turbine).
- Repository tests against in-memory Room/Realm with a `MockServer` for Apollo.
- A small UI test suite (Compose) for at least the flea-market search and quest-completion flows.
- The existing Maestro flow at `.maestro/main.yaml` is good as a smoke test — port to the new app.

## Random oddities to know

- `build.gradle.kts` (root) reflects into SLF4J to add no-op loggers for two Android Gradle Plugin classes (`MutableListBackedUpWithListProperty`, `MutableMapBackedUpWithMapProperty`). Workaround for a noisy AGP warning. Can probably be dropped on newer AGP.
- `app/build.gradle.kts` has `kapt { correctErrorTypes = true }` for Hilt — keep when switching to KSP.
- All `compose.bom`, `kotlin.bom`, and `firebase.bom` are used — keep BOMs in the rewrite to stay version-aligned.
- `largeHeap = true` in the manifest because of the items-DB seed parsing — should not be needed once that moves to a stream parser.
