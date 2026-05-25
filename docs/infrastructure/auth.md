# Authentication

Firebase Authentication. The default user is **anonymous, auto-created on first launch**; the user can later upgrade to a real account (email / phone / Google / GitHub) via FirebaseUI without losing their progress.

## Anonymous-first

`Application.onCreate`:
```kotlin
if (Firebase.auth.currentUser == null) {
    Firebase.auth.signInAnonymously().addOnSuccessListener {
        // create users/{uid} Firestore doc if missing
        // attach the global FSUser snapshot listener
    }
} else {
    // already signed in (anon or real) — attach snapshot listener
}
```

This means:
- The app works fully offline-of-account from first install — no sign-in prompt.
- All progress (quests, hideout, keys, cart) is associated to the anonymous UID immediately and persisted to Firestore + RTDB.
- The user can sign in later to **back up** that anonymous account to a permanent one.

## Sign-in flow (FirebaseUI)

Triggered from the drawer (`identifier == 999`, label "Sign In / Up"). Inline in `NavActivity.onCreate` `selectedDrawerItem` observer:

```kotlin
val customLayout = AuthMethodPickerLayout.Builder(R.layout.login_picker)
    .setEmailButtonId(R.id.login_email)
    .setPhoneButtonId(R.id.login_phone)
    .setGoogleButtonId(R.id.login_google)
    .setGithubButtonId(R.id.login_github)
    .build()

val providers = arrayListOf(
    AuthUI.IdpConfig.EmailBuilder().build(),
    AuthUI.IdpConfig.PhoneBuilder().build(),
    AuthUI.IdpConfig.GoogleBuilder().build(),
    AuthUI.IdpConfig.GitHubBuilder().build(),
)
val signInIntent = AuthUI.getInstance()
    .createSignInIntentBuilder()
    .setAvailableProviders(providers)
    .enableAnonymousUsersAutoUpgrade()      // KEY — migrates anon UID
    .setAuthMethodPickerLayout(customLayout)
    .setTheme(R.style.LoginTheme2)
    .setLogo(R.drawable.hideout_shadow_1)
    .setIsSmartLockEnabled(false)
    .build()
signInLauncher.launch(signInIntent)
```

Layout: `res/layout/login_picker.xml` (custom 4-button login picker).
Theme: `LoginTheme2` (dark, branded).

## Anonymous upgrade & merge conflict

`enableAnonymousUsersAutoUpgrade()` tries to **link** the existing anonymous user to the new provider. If the chosen email / phone / Google / GitHub identity is ALREADY linked to a different Firebase user, FirebaseUI returns `ErrorCodes.ANONYMOUS_UPGRADE_MERGE_CONFLICT` and provides a `credentialForLinking`. The app's handler:

```kotlin
if (response?.error?.errorCode == ErrorCodes.ANONYMOUS_UPGRADE_MERGE_CONFLICT) {
    val nonAnonymousCredential = response.credentialForLinking
    FirebaseAuth.getInstance().signInWithCredential(nonAnonymousCredential).addOnSuccessListener {
        restartNavActivity()
    }
}
```

**Important behavior:** on merge conflict, the app abandons the anonymous user and signs into the existing real account, losing the anonymous user's local progress. There is NO data merge — the anonymous user's Firestore/RTDB data is orphaned.

In the rewrite: implement proper data merge on conflict (copy quest/hideout progress from anon UID to the existing real UID) or warn the user explicitly before destroying anon data.

## Sign-out

Not actually exposed in the UI as far as the code shows. `Firebase.auth.signOut()` is not called anywhere. The user can technically use a Google account switcher or uninstall to reset.

In the rewrite: add a Sign Out button to Settings.

## Auth state listener

`Application.setupFirebaseAuth()`:
```kotlin
Firebase.auth.addAuthStateListener { auth ->
    auth.currentUser?.let { currentUser ->
        Qonversion.shared.identify(currentUser.uid)
        Qonversion.shared.setProperty(QUserProperty.CustomUserId, currentUser.uid)
        currentUser.email?.let { Qonversion.shared.setProperty(QUserProperty.Email, it) }
        currentUser.displayName?.let { Qonversion.shared.setProperty(QUserProperty.Name, it) }
    } ?: run {
        Qonversion.shared.logout()
    }
}
```

Only side-effect is Qonversion identity mirroring. **Should also call `Crashlytics.setUserId(uid)`** in the rewrite.

A second `addAuthStateListener` lives inside the drawer (`MainDrawer` in `ui/legacy/Drawer.kt`) and swaps the "Sign In / Up" sticky-footer item visibility based on whether the user is anonymous.

## Provider configuration (Firebase console)

The providers used must be enabled in Firebase Console → Authentication → Sign-in method:
- Email/Password
- Phone
- Google (requires the SHA-1 of the signing key in Console settings)
- GitHub (requires OAuth app set up at github.com/settings/developers with the Firebase callback URL)

The GitHub provider is the rarest of the four; if you want to keep it in the rewrite, you'll need to register a new OAuth app under whoever owns the Firebase project.

## What's NOT auth-gated

Everything is functional with the anonymous user. The only flows that **require a real account** are:
- Teams — invites work but cross-device sync only makes sense with a real account.
- Premium purchases — Qonversion ties entitlements to a customer id (the Firebase UID); anonymous works but loses entitlements on uninstall.

The premium banner / paywall does NOT prompt for sign-in. Users can buy premium anonymously and lose it if they uninstall. Add a sign-in prompt before purchase in the rewrite.

## LoginActivity (legacy)

`features/login/LoginActivity.kt` exists and is registered in the manifest but the current sign-in flow happens inline in `NavActivity`. The activity appears to be the previous implementation and is unreachable from the current UI.

For the rewrite: drop `LoginActivity` entirely; use a Compose sign-in screen integrated into the nav graph.

## Recommendations

1. **Implement data merge** on anonymous upgrade conflict.
2. **Add Sign Out** in Settings.
3. **Set Crashlytics user id** on auth state change.
4. **Sign-in prompt before premium purchase** so entitlements survive uninstall.
5. **Drop GitHub provider** unless analytics show meaningful usage — it's rarely used in mobile and adds OAuth-app maintenance cost.
6. **Drop FirebaseUI**, write the sign-in screen in Compose with the underlying `GoogleSignInClient` / `OneTapClient` + `PhoneAuthProvider` APIs directly. FirebaseUI is in maintenance mode and clashes with Compose styling.
