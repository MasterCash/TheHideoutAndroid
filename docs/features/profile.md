# User Profile

User-facing profile / settings-adjacent screen for in-game identity (player level, IGN, Discord username, trader levels). Distinct from Android settings (`SettingsActivity`).

## Entry points

- Settings menu "Profile" entry
- `FleaMarketScreen` overflow → "Set Trader Levels" → opens this
- Sign-in success may also route here (verify)

## Screen — `UserProfileActivity`

Layout:
- Header — avatar (default or from Firebase user photo), display name, Firebase email
- **Player section:**
  - Player level (numeric input)
  - In-game name (text input — persists to `UserSettingsModel.playerIGN`)
  - Discord username (`UserSettingsModel.discordName`)
  - Faction (USEC / BEAR radio — `UserSettingsModel.faction`)
  - Game edition (4-way picker — `UserSettingsModel.userGameEdition`)
- **Trader levels** section — one slider/picker per trader (Prapor, Therapist, Fence, Skier, Peacekeeper, Mechanic, Ragman, Jaeger), 1..4 each
- **Save** button → writes all to `UserSettingsModel` and Firestore (`users/{uid}` document with `playerLevel`, etc.)
- **Linked accounts** (if signed in) — provider list, "Link Google" / "Link GitHub" / "Link Phone" buttons via FirebaseUI

## Data sources

- `UserSettingsModel` — all in-game identity
- Firestore `users/{uid}` — mirrored copy of player level, display name
- `Firebase.auth.currentUser` — email, providers list

## Edge cases

- Anonymous user — no email, "Sign in to back up" prompt at top.
- Game edition change — should pre-build certain hideout modules (see [hideout.md](hideout.md)); current implementation likely doesn't backfill.
- Trader level changes affect what items appear in trader screens, what barters are unlocked, etc.

## Premium gating

None — fully available.

## Acceptance criteria

- [ ] Player level editable.
- [ ] IGN, Discord, faction, game edition editable.
- [ ] All 8 trader levels editable.
- [ ] Persists to `UserSettingsModel` immediately.
- [ ] Mirrors player level + display name to Firestore.
- [ ] Linked-accounts section for signed-in users.
- [ ] "Sign in to back up" prompt for anonymous users.

## Rewrite notes

- Merge with `SettingsActivity` — currently the distinction between "user profile" and "settings" is unclear to users.
- Game-edition change should trigger hideout pre-build automatically.
- Make trader levels a single map setting.
