# CI / CD

Five GitHub Actions workflows under `.github/workflows/`. Two run on schedule/manual, two are reusable, one is the production deployment.

## Workflow catalog

| File | Trigger | Purpose |
|---|---|---|
| `beta.yml` | `workflow_dispatch` | Build the beta flavor, post to GitHub pre-release, Sentry release, Firebase App Distribution, Play internal track |
| `release.yml` | `release: released` event + manual | Build the full flavor, Sentry release, Play production (10% rollout) |
| `decode_secrets.yml` | `workflow_call` (reusable) | Decode base64 secrets (keystore, GPlay service account, Google app credentials) into files, upload keystore as artifact |
| `gradle_package.yml` | `workflow_call` (reusable) | Assemble APK + AAB for a given environment (development/production), upload as artifact |
| `gradle-rc-test.yml` | cron daily + manual | `gradle build --dry-run` against Gradle release-candidate and nightly — early warning for breakage |
| `test_flow.yml` | manual | End-to-end: decode → package → run Maestro on emulator (API 24, 30, 33) — currently the only test in CI |

## beta.yml — beta deploy

```
[trigger: workflow_dispatch]
    │
    ├── job: call-gradle-package (uses gradle_package.yml with env=development)
    │
    └── job: app_build
            ├── checkout
            ├── ruby + bundler (for fastlane)
            ├── Create Github Pre-Release (marvinpinto/action-automatic-releases)
            │     tag = "latest", title = "Beta Build", prerelease = true
            │     artifacts: app/build/outputs/apk/beta/release/app-beta-release.apk
            ├── Create Sentry release (environment = beta)
            │
            └── job: play_publish (needs app_build, concurrency-group: playstore_deploy)
                    ├── Decode service account, keystore, google app credentials
                    ├── VERSION_CODE = 17000 + run_number
                    ├── ./gradlew bundleBetaRelease
                    └── bundle exec fastlane android internal
                            ├── firebase_app_distribution (AAB upload)
                            └── upload_to_play_store (track: internal)
```

Push triggers are commented out. Currently beta is **manual only**.

## release.yml — production deploy

```
[trigger: GitHub release published OR manual]
    │
    ├── job: app_build
    │     ├── ./gradlew assembleFullRelease
    │     └── Sentry release (environment = production)
    │
    └── job: play_publish (needs app_build, concurrency-group: playstore_deploy)
          ├── ./gradlew bundleFullRelease
          └── bundle exec fastlane android release  →  Play track: production, rollout: 0.1
```

`VERSION_NAME = $(git describe --tags --abbrev=0)` — so production builds carry the git tag name as the human version.

## Fastlane

`fastlane/Fastfile` (Ruby) — three lanes:

| Lane | What it does |
|---|---|
| `internal` | Firebase App Distribution + Play `internal` track. Used by beta.yml. |
| `beta` | Firebase App Distribution + Play `beta` track (10% rollout). |
| `deploy` | Play `production` track (10% rollout). |
| `release` | (referenced in release.yml but NOT defined in Fastfile — possibly an alias or undocumented) |

Plugin: `fastlane-plugin-firebase_app_distribution`.

App Distribution Firebase app id: `1:217323738064:android:69b0e7b3ca4a8e2f6d1fd5`.

## Required GitHub secrets

| Secret | Used by | Encoding |
|---|---|---|
| `KEYSTORE_FILE` | release/beta/test_flow | base64-encoded JKS / keystore |
| `KEYSTORE_PASSWORD` | release/beta | plain text |
| `KEY_ALIAS` | release/beta | plain text |
| `KEY_PASSWORD` | release/beta | plain text |
| `GPLAY_SERVICE_ACCOUNT_KEY_JSON` | release/beta | base64-encoded GCP service-account JSON with Play Developer API access |
| `GOOGLE_APP_CREDENTIALS` | release/beta | base64-encoded service-account JSON for Firebase App Distribution |
| `SENTRY_AUTH_TOKEN` | release/beta | from sentry.io |
| `SENTRY_ORG` | release/beta | "the-hideout" or similar |
| `SENTRY_PROJECT` | release/beta | "thehideout" |

`GITHUB_TOKEN` is provided automatically for the pre-release step.

## Required GitHub environments

- `development` — gates the beta and test_flow workflows. Same secrets as above plus the keystore-artifact upload step.
- `production` — gates the production deploy steps.

## Reusable workflows

### `decode_secrets.yml`

Takes the three base64 secrets, decodes them to files via `timheuer/base64-to-file`, uploads the keystore as an artifact named `keystore`. Outputs file paths for the calling workflow.

### `gradle_package.yml`

Inputs: `keystore` (file path), `environment` (`development` or `production`).
- If `environment == production`: runs `assembleRelease` then `bundleRelease`, uploads `production-artifacts`.
- If `environment == development`: downloads the `keystore` artifact, runs `assembleBetaRelease` + `bundleBetaRelease`, uploads `development-artifacts`.

The two branches are guarded by `if: ${{ inputs.environment == '...' }}` so only one runs per call.

## Test workflow (`test_flow.yml`)

Sequence:
1. `decode-secrets` (uses decode_secrets.yml).
2. `package-app` (uses gradle_package.yml with `environment=development`).
3. `emulator` matrix over API levels 24, 30, 33 on `macos-latest`:
   - Downloads `development-artifacts`.
   - Caches `~/.android/avd/*`.
   - Creates AVD (`reactivecircus/android-emulator-runner@v2`).
   - Installs APK, runs `maestro test ./.maestro/main.yml` (typo — file is actually `main.yaml`).

This is the **only** automated test in CI. The Maestro flow itself (in `.maestro/main.yaml`) covers: search → item detail → bookmark → barters tab → assertions → crafts tab → favorites navigation. About a minute end-to-end.

## Recommendations for the rewrite

1. **Run ktlint + unit tests on every PR.** Both currently exist but are not gated in CI.
2. **Add `assembleBetaDebug` smoke build to a PR workflow** so build-breakage is caught at PR time.
3. **Cache Gradle build output between workflow runs** (`gradle/gradle-build-action@v3` with `cache-read-only: false`).
4. **Move secrets decoding to actions/cache** or use `actions/google-github-actions/auth` to avoid base64 round-tripping.
5. **Use trusted publishing for Play** (workload identity federation) instead of a long-lived service account JSON.
6. **Drop `gradle-rc-test.yml`** unless you're actively betatesting Gradle releases; not worth the daily noise.
7. **Maestro expansion.** Add flows for: quest completion, hideout build, weapon builder save, sign-in flow, premium purchase (skipped via debug entitlement).
