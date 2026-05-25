# Damage Simulator (Calculator)

Shot-by-shot damage simulator: pick a target character, give them armor + helmet, choose your ammo, simulate hits to specific body parts.

## Entry point

Drawer: "Damage Simulator" (id 111, sentinel `activity:sim`) → launches `CalculatorMainActivity` (not in `NavHost`).

## Screen — `CalculatorMainActivity`

Top section — **Character setup:**
- Character template picker — `calc_characters.json` lists ~10 templates (PMC at various levels, Scav, Boss variants). Each has HP per body part, blunt resistance.
- Or build custom: input HP per body part directly.
- Armor picker — opens `PickerActivity(type=ARMOR)`
- Helmet picker — opens `PickerActivity(type=HELMET)`
- Faceshield checkbox (if helmet has integrated faceshield)

Middle section — **Ammo selection:**
- Ammo picker — opens `PickerActivity(type=AMMO)`
- Shows ammo's damage, penetration, fragmentation chance

Bottom — **Target body diagram:**
- `HealthBar.kt` renders a body with per-part HP gauges (Head, Thorax, Stomach, Arms, Legs).
- Tap a body part to "shoot" it once with current ammo.
- Result: HP reduction, blood-bleed indicator, "kill" overlay if HP drops to 0.

Math (in `CalculatorHelper.kt`):
- Pen check vs armor class
- If pen succeeds: full damage + armor damage proportional to armor durability
- If no pen: blunt damage scaled by `BluntThroughput * (1 - blunt_resist)`, armor takes damage
- Fragmentation: roll, multiplies damage if successful (head shots only)
- Ricochet: roll, no damage applied

State:
- `currentHP: Map<BodyPart, Int>` — recalculated on each shot
- Armor durability and helmet durability degrade per hit
- Reset button restores full HP and durability

## Data sources

- `res/raw/calc_characters.json` — character templates
- `tarkovRepo.getItemsByType(ItemTypes.AMMO)`, `(ARMOR)`, `(HELMET)` — picker source
- `Application.ballistics: AmmoBallistics` — penetration falloff curves (currently unused; the calc uses static values)

## ViewModel — `SimViewModel`

State:
- selected character
- selected armor + durability
- selected helmet + durability
- selected ammo
- per-body-part HP
- shot history

## Models

- `Character.kt` — character template
- `Body.kt` — body part definitions (Head, Thorax, etc.)
- `CAmmo.kt` — runtime ammo wrapper
- `CArmor.kt` — runtime armor wrapper

## Edge cases

- Faceshield integrated helmets — head shot can hit shield first.
- Armor at 0 durability — falls through to blunt-throughput (~no protection).
- Ammo with > 100% pen chance against armor class — always pens (capped).
- "Limb breaking" — when arm/leg HP hits 0 the limb is "broken" → +35 damage to thorax per future hit on that limb.

## Premium gating

Marked "❓" in README (accuracy unproven). Currently free; could be gated as premium.

## Acceptance criteria

- [ ] Character template picker.
- [ ] Armor + helmet picker via shared PickerActivity.
- [ ] Ammo picker.
- [ ] Per-body-part HP bars.
- [ ] Tap body part to shoot.
- [ ] Pen / no-pen logic with durability degradation.
- [ ] Fragmentation + ricochet rolls.
- [ ] Reset.
- [ ] Damage formula matches BSG within reasonable approximation.

## Rewrite notes

- The current damage formula approximates BSG's. Wiki has a more detailed formula incorporating armor angle, durability curves, etc. — consider porting in the rewrite.
- The screen is procedural-imperative; a stateless Compose layout with explicit ViewModel state and pure damage functions would be much easier to test.
