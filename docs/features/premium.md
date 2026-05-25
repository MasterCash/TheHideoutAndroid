# Premium

The "Premium" paywall + thanks screen. The paid tier is single-SKU; see [`../infrastructure/premium-qonversion.md`](../infrastructure/premium-qonversion.md) for the entitlement model.

## Entry points

- Drawer top banner "Go Premium" (visible when `!isPremiumUser && !hidePremiumBanner`)
- Per-feature CTAs throughout the app (anywhere a premium-gated feature shows the paywall instead)
- FCM message with `premium` extra (handled in `NavActivity.onCreate`)
- Utility: `Context.launchPremiumPusher()` from `utils/`

## Screens

### `PremiumPusherActivity` (Activity, Material 3 dark theme)

Layout:
- Hero header (app logo + "Premium" title)
- List of premium-gated features with descriptions (custom map markers, unlimited price alerts, etc.)
- "Subscribe" button — runs `viewModel.purchase(activity, mainOffering.products.first)` via Qonversion
- "Restore Purchases" button — `viewModel.restorePurchases()`
- Price + period from `Qonversion.shared.offerings()` (main offering, first product)
- Snackbar for errors / canceled
- Loading spinner while offerings load

ViewModel: `PremiumViewModel : MavericksViewModel<PremiumPusherState>` (the only Mavericks VM in the app).

State:
```kotlin
data class PremiumPusherState(
    val snackbarText: String? = null,
    val mainOffering: QOffering? = null,
    val entitlement: QEntitlement? = null,
    val isProcessingPurchase: Boolean = false,
) : MavericksState {
    val isLoading = snackbarText == null && mainOffering == null && !isProcessingPurchase
}
```

Init: calls `findOfferings()` → `Qonversion.shared.offerings()` → updates `mainOffering` or `snackbarText`.

On purchase success: launches `PremiumThanksActivity` with `restart = true` extra.

### `PremiumThanksActivity` (Activity)

Celebration screen.

- Lottie `lottie_thanks_1.json` central animation
- Lottie `fireworks.json` overlay
- "Thank you!" message
- "Get Started" button → finishes (and `NavActivity` restarts because `Application.onCreate` re-runs entitlement check)

If launched with `restart = true`: also restarts `NavActivity` to re-check entitlement and update UI accordingly.

## Data sources

- Qonversion SDK — offerings, purchase, restore
- `UserSettingsModel.isPremiumUser: Boolean` — local cache of entitlement

## Edge cases

- User cancels Play Billing flow → `QonversionErrorCode.CanceledPurchase` → snackbar suppressed (commented out)
- Network failure loading offerings → snackbar with error message
- Already-premium user opens screen → entitlement check shows "Already premium" state (TODO verify)
- Anonymous user purchases → entitlement tied to anon UID → uninstall loses it (no warning shown — this is a UX issue)

## Acceptance criteria

- [ ] Paywall with feature list, price, subscribe button.
- [ ] Restore Purchases button.
- [ ] Purchase flow via Qonversion / Google Play Billing.
- [ ] Thanks screen on success.
- [ ] Restart-then-recheck flow updates `isPremiumUser`.
- [ ] Hide drawer banner once premium.

## Rewrite notes

- Drop Mavericks for a normal `@HiltViewModel`.
- Prompt sign-in before purchase to ensure cross-device entitlement.
- Make feature-gating data-driven (Remote Config).
- Consider lifetime IAP vs subscription — current is unclear from code.
