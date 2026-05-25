# Skills

Browse all character skills (Strength, Endurance, Vitality, Health, etc.) with per-level perk descriptions.

## Entry point

Drawer: "Skills" (id 113, route `skills`).

## Screen — `CharacterSkillsScreen`

`LazyColumn` grouped by skill type:
- Physical (Strength, Endurance, Health, Vitality, etc.)
- Mental
- Combat (per weapon class — Assault, Carbines, etc.)
- Practical (Surgery, Search, Lockpicking)
- Special

Each row: skill icon + name + tap target.

Tap → `SkillDetailActivity`.

## `SkillDetailActivity`

Per-skill detail showing:
- Skill name + type + description
- Max level (51 for most, varies)
- Elite threshold (typically level 51)
- Per-level perks table — "Level 5: +0.5% Aim speed", etc.
- Notes (some skills have caveats like "Elite training")

## Data sources

- `skillsList: Skills` — bundled `skills.json` parsed at startup; contains everything

No mutable user state — the app doesn't track current skill levels.

## Premium gating

None.

## Edge cases

- Some skills no longer exist post-wipe-changes — `skills.json` may include legacy entries; verify before listing.
- Combat skills tied to weapon classes — cross-link to weapons list.

## Acceptance criteria

- [ ] All skills listed grouped by type.
- [ ] Detail per skill with per-level perks.
- [ ] Description and notes.

## Rewrite notes

- Bundled JSON is the only source — consider adding skill progress tracking (write to Firestore) as a v2 enhancement.
- Cross-link from quest objectives that require skill levels.
