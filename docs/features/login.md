# Login

Sign-in / account-upgrade flow. The user starts anonymous; this flow upgrades to a real Firebase account.

## Entry points

- Drawer footer item "Sign In / Up" (id 999) — only visible when current user is anonymous.

## Flow

Triggered inline in `NavActivity.onCreate()` `selectedDrawerItem` observer when `identifier == 999`. Launches **FirebaseUI** sign-in via `signInLauncher: ActivityResultLauncher<Intent>`.

Configuration (`NavActivity.kt:444-470`):
- Custom layout: `R.layout.login_picker` (4-button picker — email, phone, Google, GitHub)
- Theme: `R.style.LoginTheme2`
- Logo: `R.drawable.hideout_shadow_1`
- Providers: `EmailBuilder`, `PhoneBuilder`, `GoogleBuilder`, `GitHubBuilder`
- `enableAnonymousUsersAutoUpgrade = true` — KEY: tries to LINK the existing anonymous user instead of creating a new one
- `setIsSmartLockEnabled(false)` — disable SmartLock for password autofill

## Outcomes

| Result | Behavior |
|---|---|
| Success (anonymous auto-upgraded) | UID unchanged; existing progress preserved; `restartNavActivity()` |
| Success (new real account, no anon conflict) | New UID; `restartNavActivity()` |
| Conflict (`ANONYMOUS_UPGRADE_MERGE_CONFLICT`) | Anon user abandoned; sign-in to the existing real account; `restartNavActivity()` — **DATA LOSS** for the anon user's progress |
| Failure / canceled | No-op |

## Legacy — `LoginActivity`

Exists in `features/login/LoginActivity.kt` and is registered in the manifest but **unreachable from the current UI**. Previous implementation; safe to delete.

## Premium gating

None — anyone can sign in.

## Edge cases

- Anonymous user has unsaved progress (only in RTDB) — merge conflict loses it.
- Network failure during sign-in → FirebaseUI shows its own error and returns canceled.
- GitHub provider requires OAuth app registered separately at github.com.

## Acceptance criteria

- [ ] Custom 4-button login picker (email/phone/Google/GitHub).
- [ ] Anonymous upgrade preserves UID on success.
- [ ] Merge conflict handled (currently — abandons anon data; rewrite should merge).
- [ ] Restart on success.
- [ ] Sign-in item hidden when already signed in (non-anon).

## Rewrite notes

- See [`../infrastructure/auth.md`](../infrastructure/auth.md) for detailed recommendations.
- Drop FirebaseUI; build a Compose-native sign-in screen using `OneTap` / `PhoneAuthProvider` SDKs directly.
- Implement data merge on conflict.
- Add explicit Sign Out in Settings.
