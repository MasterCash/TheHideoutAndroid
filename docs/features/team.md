# Team Management

Create or join "teams" (squads) for shared progress visibility. Members can see each other's quest progress, hideout state, and item collections.

## Entry points

- Drawer (when signed in) — probably under user profile or settings (verify)
- After accepting a Dynamic Link team invite (`NavActivity.setupDynamicLinks()` → `openActivity(TeamManagementActivity)`)

## Screen — `TeamManagementActivity`

Tabs:
- **My Teams** — list of teams the user is in
- **Create Team** — form to create a new team
- **Join Team** — paste invite code

### My Teams list

Per team:
- Team name
- Member list (avatar + name + member color)
- Per-member color picker (writes RTDB `teams/{teamId}/members/{uid}/color`)
- "Leave" button — calls `Team.leave()` which:
  - Removes self from `teams/{teamId}/members/{uid}` (RTDB)
  - Removes `users/{uid}/teams/{teamId}` (RTDB)
  - Removes `teams.{teamId}` from Firestore user doc (FieldValue.delete)
  - If user was the LAST member, removes the whole `teams/{teamId}` node
- "Invite" button → generates a Firebase Dynamic Link (`https://thehideout.io/invite/{teamId}`) and shares via system share sheet

### Create Team

- Team name input
- Submit → writes RTDB `teams/{newId}/{name, members: {uid: {owner: true, color: '#fff'}}}` and Firestore user doc `teams: {newId: true}`
- Returns to My Teams

### Join Team

- Invite code input (also reachable via deep link)
- "Join" button → writes self into `teams/{teamId}/members/{uid}` (with random color)

## Data sources

- RTDB `teams/{teamId}` — team data (name, members map)
- RTDB `users/{uid}/teams/{teamId}: true` — user's team memberships
- Firestore `users/{uid}.teams: { teamId: true }` — same, mirrored
- Firebase Dynamic Links (deprecated; will need replacement)

## ViewModel — `TeamManagementViewModel`

- `teams: LiveData<List<Team>>` — listens to `users/{uid}/teams` then fetches each `teams/{teamId}`
- Mutations exposed as suspend functions

## Cross-feature integration

Teams enable a "Team view" in:
- Quest screen — see teammates' quest progress
- Hideout screen — see teammates' hideout state
- Needed Items grid — coordinate item-finding across team

These integrations are partially implemented; verify each before relying on them.

## Premium gating

- Team size limit — free users limited to N (verify; possibly 3); premium unlimited.
- Number of teams a user can be in — possibly limited.

## Edge cases

- User accepts invite to a team they're already in → no-op.
- Owner leaves a team → ownership transfers (TODO: verify; current code just removes them).
- Dynamic Links deprecation — invites will break post Aug 2025; need to migrate to App Links.

## Acceptance criteria

- [ ] Create team flow.
- [ ] Join via invite link (Dynamic Links → eventually App Links).
- [ ] My teams list with members.
- [ ] Per-member color customization.
- [ ] Leave team.
- [ ] Send invite via system share sheet.

## Rewrite notes

- **Replace Firebase Dynamic Links** with App Links (`https://thehideout.io/invite/{token}` + assetlinks.json).
- Move team data to Firestore — current RTDB tree is harder to query.
- Add member roles (owner / admin / member) with permission checks.
- Implement the cross-feature "team view" properly for at least quests and hideout.
