# Premium Gating (Qonversion)

The app has one paid tier — **"Premium"** — gated through [Qonversion](https://qonversion.io), a Play Billing wrapper providing cross-platform receipt validation, A/B testing, and analytics.

For the rewrite: keep Premium as a single entitlement, but evaluate whether you need Qonversion. Plain Play Billing is enough if you don't need A/B testing or revenue analytics dashboards.

## Project key

```kotlin
QonversionConfig.Builder(
    this,
    "QGPONvV6rgfVxSM74fv5aID13TuunIu3",     // hardcoded — rotate on fork
    QLaunchMode.SubscriptionManagement,
)
```

Sandbox mode auto-enabled in debug builds (`setEnvironment(QEnvironment.Sandbox)`).

## Initialization flow

`Application.setupQonversion()`:
1. Initialize Qonversion with the project key.
2. Push the Firebase Analytics app instance id as `QUserProperty.FirebaseAppInstanceId`.
3. Check entitlement: `Qonversion.shared.checkEntitlement { entitlements, _ -> ... }`. If `entitlements["Premium"]?.isActive == true`, set `UserSettingsModel.isPremiumUser = true`.

`Application.setupFirebaseAuth()` (auth state listener):
- On sign-in: `Qonversion.shared.identify(uid)`, set `CustomUserId`, `Email`, `Name`.
- On sign-out: `Qonversion.shared.logout()`.

## `UserSettingsModel.isPremiumUser`

The single source of truth for "is this user premium." Set by the entitlement check on app start. Features that gate on premium read this Boolean — they do NOT re-query Qonversion at access time. This means if entitlement changes mid-session (purchase, expiry), the gate stays at its app-start value until next launch.

The post-purchase flow does update it via the `PremiumThanksActivity` "restart" extra (which restarts `NavActivity` so `Application.onCreate` runs again — see `PremiumViewModel.launchThanks`).

Recommendation for the rewrite: expose `Flow<Boolean>` from a `PremiumRepository` so changes propagate immediately without restart.

## Paywall

`PremiumPusherActivity` (Material 3 dark theme, no action bar). Launched from:
- Drawer banner ("Go Premium" — visible when `!isPremiumUser && !hidePremiumBanner`)
- Per-feature CTAs (anywhere `launchPremiumPusher()` is called)
- FCM messages with `premium` extra (via `NavActivity.onCreate` data handling)

Uses `PremiumViewModel` (Mavericks — only Mavericks ViewModel in the app):

```kotlin
data class PremiumPusherState(
    val snackbarText: String? = null,
    val mainOffering: QOffering? = null,
    val entitlement: QEntitlement? = null,
    val isProcessingPurchase: Boolean = false,
) : MavericksState

class PremiumViewModel @AssistedInject constructor(@Assisted initialState: PremiumPusherState)
    : MavericksViewModel<PremiumPusherState>(initialState) {
    init { findOfferings() }                                            // Qonversion.shared.offers
    fun purchase(activity: Activity, product: QProduct)                 // Qonversion.shared.doPurchase
    fun restorePurchases()                                              // Qonversion.shared.restorePurchases
    fun launchThanks(activity: Activity)                                // -> PremiumThanksActivity with restart=true
}
```

On purchase success → `PremiumThanksActivity` (Lottie animation `lottie_thanks_1.json`, fireworks `fireworks.json`).

## "Main" offering

The paywall shows whichever offering Qonversion's "main" alias points to in the dashboard. Currently a single product — typically a monthly + annual sub or one lifetime IAP. The dashboard owner can swap or A/B test offerings without code changes.

## Features gated on Premium

Search the codebase for `isPremiumUser.value` to find every gate. Based on the patterns observed:

| Feature | Gate behavior |
|---|---|
| **Price Alerts** (creation) | Free users can create N alerts; premium users unlimited (TODO verify exact threshold) |
| **Team Management** | Free users limited team size; premium users unlimited |
| **Custom Map Markers** | Premium-only? (CustomMapMarkerAddActivity exists) |
| **Weapon Loadouts** (save count) | Free users limited saved builds; premium users unlimited |
| **Premium banner** in drawer | Hidden for premium users |
| **No ads** | N/A — the app never has ads, premium or not |

A clean implementation in the rewrite: define a `PremiumFeature` enum and a `requiresPremium(feature): Boolean` check that consults a Remote Config + the Qonversion entitlement, so the team can rebalance gating without app updates.

## User properties pushed to Qonversion

| Property | Source |
|---|---|
| `FirebaseAppInstanceId` | Firebase Analytics — used to join Qonversion data to Analytics events |
| `CustomUserId` | Firebase Auth UID |
| `Email` | Firebase Auth `displayEmail` (if real account) |
| `Name` | Firebase Auth `displayName` |

## Cross-device entitlement

Because Qonversion is identified with Firebase UID, a premium purchase on Device A is recognized on Device B when the user signs in with the same Firebase account.

But the app's anonymous-first model means:
- Anonymous user purchases premium → entitlement is tied to that anonymous UID → uninstall loses it.
- Anonymous user signs into a real account FIRST, then purchases → entitlement tied to real UID → survives uninstall and works on other devices.

**The current code does NOT prompt for sign-in before purchase.** Add that prompt in the rewrite.

## Restore purchases

`PremiumViewModel.restorePurchases()` calls `Qonversion.shared.restorePurchases { ... }`. Wired to a "Restore" button in `PremiumPusherActivity`. Standard Play Billing restore — works as long as the user's Google account is the same.

## Sandbox testing

Debug builds auto-use `QEnvironment.Sandbox`. To test purchase flow:
1. Add your test Google account as a license tester in Play Console.
2. Build debug, open paywall, purchase.
3. Qonversion sandbox returns a fake entitlement; `UserSettingsModel.isPremiumUser` flips true.

## Recommendations

1. **Wrap in `PremiumRepository`** that exposes `Flow<PremiumState>` reactively (not the static `Boolean` snapshot pattern).
2. **Prompt for sign-in** before showing the purchase screen.
3. **Make gating data-driven** via Remote Config so you can adjust thresholds without app updates.
4. **Show free-tier limits explicitly** in the UI before the user hits them, not after.
5. **Drop Mavericks** for the paywall; rewrite as a normal `@HiltViewModel` with `StateFlow`.
6. **Evaluate dropping Qonversion** — Play Billing + Crashlytics + Analytics covers most of what it does. Qonversion's value is the dashboard + A/B testing.
