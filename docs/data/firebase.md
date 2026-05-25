# Firebase

Firebase services power user identity, cross-device progress, real-time social state, and push notifications. Three databases are used concurrently:

1. **Firebase Authentication** — anonymous + linkable accounts.
2. **Cloud Firestore** — modern, document-based; per-user state, saved loadouts.
3. **Realtime Database** — legacy, JSON tree; teams, price alerts, the quest-tracker progress data (predates Firestore in this app).

Plus **FCM** for push notifications and **Firebase Dynamic Links** for team invite deep links.

For the rewrite: **migrate everything to Firestore** unless real-time-tree semantics are load-bearing. The dual setup is historical.

## Project info

- Google services file: `app/google-services.json` (checked in — production project)
- Database hosts (RTDB has two!):
  - `https://hideout-tracker.firebaseio.com` — quest/hideout progress, teams, keys-have, cart, price alerts
  - `https://hideout-flea-market.firebaseio.com` — flea-market price history (mostly read by external systems)
- App Check: Play Integrity in release, Debug provider in debug builds (`Application.onCreate`)
- Cloud Functions / backend triggers exist (FCM messages, restock pushes) but are NOT in this repo

## Authentication

See [`infrastructure/auth.md`](../infrastructure/auth.md) for the full sign-in flow.

- **Anonymous user** auto-created on first launch if `Firebase.auth.currentUser == null`
- Upgradeable to: Email, Phone, Google, GitHub (FirebaseUI inline UI)
- On sign-in success, a `users/{uid}` Firestore doc is created if it doesn't exist, seeded with `playerLevel`
- `FirebaseAuth.AuthStateListener` in `Application.setupFirebaseAuth()` mirrors the user into Qonversion (`identify(uid)`, sets `email`, `name` properties)

## Firestore

Used for **per-user authoritative state** that benefits from offline persistence (`isPersistenceEnabled = true`, set in `Application.onCreate`).

### Collection: `users/{uid}`

Document model: **`FSUser`** (`firebase/FSUser.kt`).

```kotlin
data class FSUser(
    val discordUsername: String? = null,
    val displayName: String? = null,
    val playerLevel: Int? = null,
    val progress: Progress? = null,
    val teams: HashMap<String, Boolean>? = null,
    val keys: HashMap<String, Boolean>? = null,
)

data class Progress(
    val quests: HashMap<String, Quest>? = null,
    val questObjectives: HashMap<String, QuestObjective>? = null,
    val hideoutModules: HashMap<String, Hideout>? = null,
    val hideoutObjectives: HashMap<String, HideoutObjective>? = null,
)

data class Quest(val completed: Boolean?, val timestamp: Timestamp?)
data class QuestObjective(val completed: Boolean?, val timestamp: Timestamp?, val progress: Int?)
data class Hideout(val completed: Boolean?, val timestamp: Timestamp?)
data class HideoutObjective(val completed: Boolean?, val timestamp: Timestamp?, val progress: Int?)
```

Read pattern:
```kotlin
// Application.kt — global snapshot listener
Firebase.firestore.collection("users").document(uid)
    .addSnapshotListener { value, _ -> fsUser.postValue(value?.toObject<FSUser>()) }
```

`fsUser` is a top-level `LiveData<FSUser?>` exposed from `Application.kt`; every screen reads `fsUser.observeAsState()` to get current progress.

Writes use `SetOptions.merge()` with HashMap field paths, e.g.:
```kotlin
Firebase.firestore.collection("users").document(uid).set(
    hashMapOf("progress.quests.${questId}.completed" to true), SetOptions.merge()
)
```

### Collection: `loadouts/{loadoutId}`

Saved weapon builds. Document model: **`WeaponBuildFirestore`** (`firebase/WeaponBuildFirestore.kt`).

```kotlin
data class WeaponBuildFirestore(
    val ammo: String? = null,           // ammo item id
    val weapon: _Weapon? = null,         // { id, name, shortName }
    val uid: String? = null,             // owner
    val name: String? = null,            // user-chosen build name
    var id: String? = null,              // doc id (also assigned client-side)
    val stats: _Stats? = null,           // { ergonomics, verticalRecoil, horizontalRecoil, velocity, weight, costRoubles }
    val mods: HashMap<String, String>?,  // slotId -> modId
)
```

Reads: `Firebase.firestore.collection("loadouts").whereEqualTo("uid", uid).get()`.
Writes / deletes: standard document operations.

## Realtime Database (`hideout-tracker`)

Used for **collaborative or fast-changing state** that pre-dates Firestore in this app. The DB tree:

```
users/
  {uid}/
    token              — FCM token (string, set by MessagingService.onNewToken)
    keysHave/
      {itemId}: true
    items/
      {itemId}/
        has: Int
        user/
          {uid}/
            quantity: Int
            reason: String
        hideoutObjective/{objId}: Int
        questObjective/{objId}: Int
    cart/
      {itemId}: Int
    quests/{questId}/{completed: Bool, ...}      — legacy quest state (also in FSUser.progress.quests)
    questObjectives/{objId}/{completed, progress}
    hideoutModules/{moduleId}/{complete: Bool}
    hideoutObjectives/{objId}/{completed, progress}
    teams/{teamId}: true
    discordUsername, displayName, playerLevel, ttApiKey

teams/
  {teamId}/
    name: String
    members/
      {uid}/
        color: String (#RRGGBB)
        owner: Boolean

priceAlerts/
  {alertId}/
    uid: String
    itemID: String
    price: Long
    condition: "above" | "below"
    enabled: Boolean
    persistent: Boolean
    token: String     — FCM token to push to
```

Convenience refs (`utils/FirebaseExtensions.kt`):
```kotlin
val questsFirebase = Firebase.database("https://hideout-tracker.firebaseio.com").reference
val fleaFirebase = Firebase.database("https://hideout-flea-market.firebaseio.com").reference

fun userRefTracker(ref: String? = null): DatabaseReference =
    questsFirebase.child("users/${Firebase.auth.uid}/$ref/")
```

Used everywhere that needs RTDB. Will be the first thing to remove during the Firestore migration.

### Realtime DB write patterns

Every action that mutates user state writes directly to RTDB inline (no repository layer). Examples:
```kotlin
userRefTracker("keysHave/${item.id}").setValue(true)
userRefTracker("cart/${item.id}").setValue(currentQty + 1)
userRefTracker("items/${item.id}/has").setValue(newQty)
questsFirebase.child("teams/$teamId/members/$uid/color").setValue("#FF0000")
```

In the rewrite, route everything through a repository. See [`architecture/state-management.md`](../architecture/state-management.md).

## FCM (Firebase Cloud Messaging)

`MessagingService` (`firebase/MessagingService.kt`) handles all incoming pushes. Token is pushed to RTDB at `users/{uid}/token` whenever it changes (`onNewToken → pushToken(token)`).

Three notification channels (registered in `Application.onCreate`):
- `SERVER_STATUS` — server status updates
- `TRADER_RESTOCK` — trader restock alerts
- `PRICE_ALERTS` — flea market price alerts

Incoming `RemoteMessage.data` discriminated by keys:
- `restock` present → restock notification (gated by `globalRestockAlert` + optional `globalRestockAlertAppOpen`)
- `priceAlert` present → price alert notification (gated by `priceAlertsGlobalNotifications`)
- `title` + `content` (no other keys) → server status notification (gated by `serverStatusNotifications`)
- `data` present with `status` sub-object → server status from a JSON wrapper
- `data` present with `message` sub-object → server status message

See [`infrastructure/notifications.md`](../infrastructure/notifications.md) for full schemas.

## Firebase Dynamic Links

`https://thehideout.io/invite/*` triggers `Firebase.dynamicLinks.getDynamicLink(intent)` in `NavActivity.setupDynamicLinks()`. Used only for team-join invites — the dialog calls `deepLink.acceptTeamInvite { ... }` (an extension in `utils/Extensions.kt` that writes to `teams/{teamId}/members/{uid}` in RTDB).

Note: Firebase Dynamic Links is **deprecated by Google** (sunset Aug 2025). The rewrite must replace this with App Links or a custom invite scheme.

## Firebase Remote Config

`Application.setupRemoteConfig()` initializes Remote Config with a single default:
```kotlin
"game_info" -> {"version":"0.12.12.30.19047","version_date":"07-15-2022","wipe_date":"06-30-2022"}
```

This drives the "current wipe" date displayed somewhere in the app (TODO: verify). In debug builds, fetch interval is 30 seconds.

## Firebase Analytics

`utils/FirebaseExtensions.kt`:
- `log(event, itemId, itemName, contentType)` — generic item event
- `logNotification(event, itemName, contentType)` — notification interactions
- `logScreen(name)` — screen view

The app does NOT use Firebase Analytics' auto screen tracking; screens log themselves. Events logged include `notification_receive` (with trader id in contentType `TRADER_RESTOCK`).

Disabled on Firebase Test Lab / Pre-launch devices (`Application.onCreate` checks `firebase.test.lab` system setting).

## Firebase Crashlytics + Performance

Both auto-installed via plugins. Crashlytics is injected via Hilt (`AppModule.provideFirebaseCrashlytics`). `Firebase.crashlytics.recordException(e)` is called from several catch blocks (FirestoreSettings init failure, etc.).

See [`infrastructure/telemetry.md`](../infrastructure/telemetry.md).

## Recommendations for the rewrite

1. **Single database.** Migrate everything to Firestore. RTDB only makes sense for sub-100ms multi-user updates, which this app doesn't actually need.
2. **Replace Dynamic Links** with App Links (`https://thehideout.io/invite/{token}` with `assetlinks.json`).
3. **Repository layer.** No `addSnapshotListener` / `setValue` calls outside a `*Repository` class.
4. **Security rules.** The current security model isn't visible in this repo; verify the rules permit only `users/{uid}` writes by `{uid}` and similar.
5. **Field path strategy.** Decide on either nested HashMap merges (current) or top-level collections-of-progress-docs. The former is harder to query.
