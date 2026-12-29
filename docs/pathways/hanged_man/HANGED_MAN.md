# Hanged Man

The Hanged Man pathway seen from its angel (Lord of the Mysteries, Sequence 1), from Secrets Suppliant (9) to the
Hanged Man (0). The older Hanged Man pathway with the classic Sequence 9 to 3 abilities is the **Profane Presbyter**
(`profane_presbyter/`). Approved by luka on 2026-12-07 (proposal: "New Hanged Man pathway: ability proposal").

Lore used (fan pathway guides; the Fandom wiki blocks automated reading): the Shadow of the Sun and the Shadow World,
Degeneration (bodies, weapons, powers and servants turn on their owners), Profane Language, the ocean of darkness,
Depraved Dependents (Grazed souls released as servants), Sin-bearing, Sacrifice, monsters of darkness that return.

## Controls

Every key is a wheel (`AbilityWheel.selectThenFire`): sneak + key chooses an entry, the key alone fires the last
pick. No entry has a cooldown; spirituality is the only limit. Every damaging entry grows 15% for each Sequence past the one it unlocks at
(`HangedManPathway.growth`).

## Keys

| Key | Wheel | Entries (Sequence) | Class |
| --- | --- | --- | --- |
| 1 | Profane Language | Word of Binding 9, Word of Rot 8, Word of Silence 6, Word of Forgetting 4, Profane Sermon 2, Speak My Name 2 | `HangedManPathwayLanguage` |
| 2 | Shadow | Shadow Step 8, Shadow Servant 7, Shadow Theft 5, Shadow World 3, Shadow of the Sun 1 | `HangedManPathwayShadow` |
| 3 | Degeneration | Rebellious Flesh 7, Turncoat Servants 5, Traitor Weapon 4, Backlash 3, Mass Degeneration 1 | `HangedManPathwayDegeneration` |
| 4 | Sin and Sacrifice | Bear the Sin 6, Blood Sacrifice 5, Scapegoat 3, Sin Returned 2, Sacrifice for Hope 0 | `HangedManPathwaySin` |
| 5 | Depraved Dependents | Release Dependent 5, Command 5, Devour Dependent 4, Recall 4, Release All 1 | `HangedManPathwayDependents` |
| 6 | Ocean of Darkness | Sea of Darkness 2, Drowning Dark 1, Return the Swallowed 1 | `HangedManPathwayOcean` |
| 7 | Fallen Angel | Dark Angel Form 1, Awaken Depravity 0, Dark Monsters 0, Divine Grazing 0, Grazed Power 0 | `HangedManPathwayFallen` |

Every Profane Presbyter ability is in these wheels too (`HangedManPathwayPresbyter`): its key N (normal and sneak form) is in
wheel N, and each of its combos is in the wheel of the combo's second key. So every wheel opens as a list. Key 6 opens
at Sequence 4 (Cull of Spiritual Flesh) and key 7 at Sequence 3 (Presbyter's Degeneration). Flesh Bomb is thrown
uncharged from the wheel. Grazing (`profane_presbyter/ProfanePresbyterGrazing`, shared with Profane Presbyter): a Beyonder kill grazes its
whole soul (every ability it had and its Pathway's passives, `SequencePassives.of`). You hold 7/9/13/18/22/30 souls at
Sequence 5/4/3/2/1/0 (wiki numbers; Sequence 0 has none, so 30 is ours). Sneak + Grazing opens the soul list with a
Favorites panel beside it (right-click a soul to discard it, after a confirm); a soul opens its powers, where you ready 1 (3 from Sequence 3) and right-click to favorite.
Grazing unleashes every ready ability at once at its own cost. A grazed passive works only while ready.

What each entry does is its wheel hover text (the `.description(...)` in `HangedManPathway.java`); its numbers are the
constants at the top of its class.

## Reusable helpers added

- `status/Betrayal`: who a creature serves (tamer, Marionette master, Legion owner), `turnOnOwner`, and a weapon that
  hurts its own wielder (`weapon(target, hits, ticks)`).
- `status/SinBond`: one creature takes another's hits (as plain magic damage, so it works with PvP off) and the damage
  is counted as borne sin (`bear`, `borne`, `takeBorne`).
- `status/KeptSouls`: a list of creature types kept on a player under a name of your choice (survives death); `keep`,
  `souls`, `takeNewest`, `trim`. Depraved Dependents keeps the souls of what you kill with it.
- `FerryManFx.wings(sl, wearer, ticks, tag, color)`: the Ferry Man wing models in any color (Dark Angel Form uses dark
  violet ones).

The `/sequence` guide for this pathway is `HangedManPathwayGuide` (numbers per entry in `details(key)`).

- `ProfanePresbyter.castFor(player, level, key, sneak)` and `ProfanePresbyterCombos.castFor(player, level, comboKey)`:
  cast those abilities for another pathway. Add a pathway name to `ProfanePresbyter.ALSO_HELD_BY` so its kills feed
  Grazing too.

- `FollowerSummon.lunges(ticks)`: a follower that flies to its enemy, strikes up close and flies back (Shadow Servant).
- `SequencePassives.of(pathway, sequence)`, `byId`, `runFor`: passives can be taken and run for someone else.
  `custom(pathway, sequence, "Name", action)` gives a custom passive the name players see when it is grazed.

- `AbilityList.side(title).sideRow(...).onSidePick(...)`: a panel beside any list; `onAltPick(...)`: right-click a row.

## Adding an ability

1. Write the cast in the key's class (returns `AbilityWheel.Result`; refuse with a message when it has no target).
2. Add `.entry(...)` and `.description(...)` to the wheel in `HangedManPathway.java`.
3. Draw its icon in `tools/model_gen/dark_angel/icons.py` and run
   `python3 tools/model_gen/dark_angel/icons.py src/main/resources/assets/circle_of_inevitability`.
4. Looks and sounds go in `HangedManPathwayFx`.

Tests: `./gradlew runGameTestServer -PhangedManPathwayTests`.

## Interpretation notes

- Costs fit each Sequence's spirituality bar (Sequence 9 holds 300, so Word of Binding costs 75).
- Shadow Theft: the stolen shadow is not a creature you can hit; instead it claws its owner every second.
- Bear the Sin gives Resistance I instead of a flat 30% cut, since the hit itself is moved to you.
