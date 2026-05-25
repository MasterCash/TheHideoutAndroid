# Quests

The full EFT quest tracker. Browse, filter, and mark complete every trader quest with per-objective progress. Includes an "in-raid focused" mode that shows just the objectives reachable on a chosen map.

## Entry points

- Drawer: "Quests" (`identifier 109`, route `quests`).
- Long-press on quest items in `FleaItemDetail` → quest detail.
- Tap on quest references in `BarterDetailActivity` (`taskUnlock`) / `CraftDetailActivity`.

## Screens

### `QuestMainScreen` (Compose, in `NavHost`)

Tabbed by **trader** (Prapor, Therapist, Skier, Peacekeeper, Mechanic, Ragman, Jaeger). Inner navigation:
- Top tab row (HorizontalPager) — one tab per trader.
- Body — `LazyColumn` of `QuestItem` cards filtered by trader + current `QuestFilter` set.

#### `QuestFilter` enum

```kotlin
enum class QuestFilter { ALL, AVAILABLE, LOCKED, COMPLETED }
```

User toggles filters in a bottom sheet (`BottomSheetScaffold.sheetContent`). Multi-select except `ALL` (mutually exclusive). Default: `[AVAILABLE]`. Persists to `UserSettingsModel.mapQuestSelection: StringSet`.

A quest is:
- **AVAILABLE** — all prerequisite quests completed AND `playerLevel >= quest.requirement.level` AND not yet completed
- **LOCKED** — prerequisite not yet completed OR `playerLevel < level`
- **COMPLETED** — `fsUser.progress.quests[questId].completed == true`

#### Top bar

- Title: "Quests"
- Search → filters quest name + objectives
- Sort menu — by trader / by player level / alphabetical
- "In Raid" action → opens `QuestInRaidActivity`
- Overflow: Filter (opens bottom sheet), Mark all completed (with confirmation), Help

#### Bottom sheet (filter)

Toggle chips for each `QuestFilter`. Bottom shows quest stats:
- Total / Completed / Locked / Available counts.
- Aggregated per-objective progress (PMC kills, Scav kills, items to find/handover, places to mark, etc.) — both totals across the wipe AND user progress.
- Total quest XP available + earned.

#### `QuestItem` card

Per quest:
- Trader portrait
- Quest name + minPlayerLevel chip
- Map chip(s) (from objective locations)
- Objectives list (collapsible) — each with type icon, description, **per-objective checkbox** (writes RTDB `users/{uid}/questObjectives/{objId}/completed`).
- Big "Complete Quest" / "Mark Available" button at bottom.
- Long-press objective: increment / decrement progress (for kill/find/collect objectives with a `number`).

### `QuestDetailActivity`

Per-quest full-screen detail (launched on tap). Shows:
- Header: trader portrait, name, level requirement, map, XP reward, wiki link.
- Objectives — each with description (`getObjectiveText`), progress (`/{number}`), per-objective complete checkbox.
- Required items — list of items the quest needs you to hand over or find. Each can be added to Needed Items (long-press) or opened to flea detail.
- Prerequisite quests — chain back to other quest details.
- Rewards — items, trader standing, XP, unlocks (offer-unlocks, trader-unlocks, craft-unlocks).
- Required keys — from `neededKeys` array; tap → key detail.
- "Skip to here" button — marks all prerequisites complete recursively (`skipToQuest` in `QuestMainViewModel`).
- "Add to Team" — pushes to RTDB for cross-team visibility.

### `QuestInRaidActivity`

In-raid focused mode. Picks a map (default `UserSettingsModel.defaultMap`), then shows ONLY the objectives reachable on that map across all your active quests. Use case: you're about to load into Customs, what should you remember to do?

Layout:
- Map picker at top.
- Grouped list: by trader, each row is a quest with the relevant objectives only.
- Tap objective: open quest detail.
- Long-press: increment progress (since the user has presumably just done it).

## Data sources

- `tarkovRepo.getAllQuests(): Flow<List<Quest>>` — Room
- `tarkovRepo.getItemByID(ids): Flow<List<Item>>` — for objective item resolution
- `QuestExtraHelper.getQuests(context)` — loads `res/raw/quests.json` for extra metadata (descriptions, dialogue, etc.)
- `fsUser: LiveData<FSUser?>` — quest + objective completion state (Firestore)
- RTDB writes:
  - `users/{uid}/quests/{questId}/{completed: true, timestamp}` (legacy)
  - `users/{uid}/questObjectives/{objId}/{completed, progress}` (legacy)
- Firestore writes via `FSUser.Progress.quests`/`questObjectives` (newer)

The dual write (RTDB + Firestore) is a migration in progress. Some screens read from one, some the other. Consolidate in rewrite — see [`../data/firebase.md`](../data/firebase.md).

## State / ViewModel

`QuestMainViewModel : SearchViewModel`:

| Field | Type | Source |
|---|---|---|
| `questsList` | `LiveData<List<Quest>>` | `tarkovRepo.getAllQuests().collect` |
| `itemsList` | `LiveData<List<Item>>` | items referenced by objectives |
| `questsExtra` | `LiveData<List<QuestExtra.QuestExtraItem>>` | from `quests.json` |
| `view` | `LiveData<QuestFilter>` | single-filter back-compat |
| `views` | `LiveData<List<QuestFilter>>` | multi-filter |
| `userData` | `MediatorLiveData<FSUser?>` | mirrors global `fsUser` |
| `pmcElimsTotal`, `scavElimsTotal`, `questItemsTotal`, `questFIRItemsTotal`, `handoverItemsTotal`, `placedTotal`, `pickupTotal` | `LiveData<Int>` | computed totals across all quests |
| Same `*User` fields | per-user progress totals |
| `expTotal` | `LiveData<Long>` | sum of `quest.exp` for completed quests |

Helper: `getObjectiveText(QuestObjective): String` — renders human-readable description for each objective type (kill / pickup / collect / place / mark / locate / find / reputation / warning / skill / survive / build / key).

## Quest completion logic

Quest is "auto-complete" when all its objectives' `completed` is true. The "Complete Quest" button:
1. Writes `users/{uid}/quests/{questId}/completed = true` to RTDB.
2. Writes `progress.quests.${questId}.completed = true` to Firestore via merge.
3. Marks all objectives complete.
4. Logs analytics event.
5. Marks dependent quests as "available" (recomputed by the filter, no explicit write).

`skipToQuest(quest)` recursively marks all required-quests complete (used for users who lost cloud data or are starting mid-wipe).

## Edge cases

- Quests with `requirement.level = null` → treated as level 1.
- Objectives with `number > 500` are treated as XP thresholds (heuristic in the VM), not item counts.
- Quest items missing from current Tarkov.dev data → resolved as raw target string fallback.
- Anonymous user has no FSUser → all quests show as "available", no completion possible until sign-in (actually they CAN complete; it persists to RTDB under the anonymous UID).
- `requiredQuestsList()` returns nested `List<Int?>?` — flattened internally; nulls are valid (free-start quests).
- Quest id is BSG's 24-char hex; `tarkovDataId` (integer) is the Tarkov-Tracker / wiki id used by external integrations.

## Premium gating

None observed. Free users can use full quest tracker.

## Interactions with other features

- **Needed Items grid** — quest objective items show up there with proper counts.
- **Maps** — map markers can filter to "show quest items for active quests" using `UserSettingsModel.mapQuestSelection`.
- **In-raid mode** — uses map context.

## Acceptance criteria for parity

- [ ] Tab per trader (7 traders).
- [ ] Filter chips for Available / Locked / Completed (and "All" mutex).
- [ ] Default filter = AVAILABLE.
- [ ] Sheet shows aggregate stats (totals + user progress).
- [ ] Per-quest card with objectives, per-objective checkbox, increment for kill-style objectives.
- [ ] Complete quest button writes both RTDB and Firestore.
- [ ] "Skip to here" recursively completes prerequisites.
- [ ] Detail screen with rewards, prerequisites, keys.
- [ ] In-raid mode filtered to a single map.
- [ ] Search across quest name + objective descriptions.
- [ ] Anonymous-user progress persists to that anonymous UID.

## Rewrite notes

- Consolidate to Firestore only — drop the RTDB writes.
- The dual `view` + `views` LiveData is a migration artifact; the multi-select `views` is what the UI uses.
- The XP-vs-item-count heuristic (`number < 500`) is brittle — Tarkov.dev's typed objective union has explicit `TaskObjectiveExperience` so the rewrite should use the v2 Realm models.
- Per-objective progress writes are fire-and-forget — add Firestore batched writes and optimistic UI.
