# Hanged Man: what a soul gives

The Hanged Man glove keeps the souls of the Beyonder mobs you kill (docs/BEYONDER_MOBS.md). A plain mob leaves no
soul. Each soul remembers its mob's Pathway and Sequence, and that decides everything it gives you. Three souls can sit
in the three slots at once.

## The rules

- **R** casts the selected slot's soul power: one of its Pathway's abilities, the same one a Beyonder of that Pathway
  casts. It costs no spirituality and ignores your own Sequence, because the soul pays for it.
- **Which ability:** only the ones that can be lent out (the same ones Marauder Theft can steal), at the soul's Sequence
  or weaker. By default R casts the strongest of those (the lowest Sequence; of two, the later key). The soul screen can
  pick another one (`Soul.choosing(i)`, an index into `HangedManPowers.abilitiesOf(soul)`).
- **The wait:** each slot has its own wait after a cast: 5 s for a Sequence 9 soul, 2 s more for each Sequence above
  that (Sequence 0: 23 s). Nothing waits when the cast did not go off.
- **While slotted:** the soul gives you its Pathway's own passives up to its Sequence, the same rows as the passive table
  in docs/SEQUENCES.md (a Sequence 9 Twilight Giant soul gives Strength I, a Sequence 5 one also Resistance I, and so on).
  They are checked once a second, like a Beyonder's own.
- A slotted soul that is out as a servant still gives its power. A soul that died is gone and gives nothing.

Tuning lives at the top of `HangedManPowers`: `COOLDOWN_BASE`, `COOLDOWN_PER_SEQUENCE`, `COST_MULTIPLIER`,
`PASSIVE_EVERY`.

## For the other parts

- The powers read the glove's core (`HangedManSouls.slotted`) by themselves and fill its `Hooks.isActive` and
  `Hooks.castActive`, so R on the selected slot (`HangedManSouls.useSelected`) casts the soul's ability.
  `HangedManPowers.toSoul(coreSoul, slot)` turns the core's soul into a `SoulPower.Soul`; a test can swap the source
  with `setSlotted`.
- Part 3 (R and the soul screen) calls `HangedManPowers.cast(player, soul)` for R, `HangedManPowers.of(soul)` for the
  name, description and passives to show, and `abilitiesOf(soul)` with `soul.choosing(i)` for the ability picker.
- `HangedManPowerEvents` ticks the passives of the slotted souls; nothing else has to call it.

## Which ability each Pathway's soul can cast

The number after each ability is the weakest Sequence that lends it: a Sequence 7 soul casts every ability marked 9, 8
or 7. Abilities a Pathway keeps to itself (marked own Pathway only in PathwayAbilities) never show here.

| Pathway | R can cast: ability (weakest Sequence that lends it) |
|---|---|
| Abyss | Criminal's Kit (9), Demonic Attribute (8), Serial Killer (7) |
| Mother | none (passives only) |
| Visionary | none (passives only) |
| Sun | none (passives only) |
| White Tower | Reading (9), Deduction (8), Reconstruction (7) |
| Wanderer | Dash (8), Buff (7), Seal (7), Transport (7), Cosmic Plague (3) |
| Error | Marauder Theft (9), Observation and Decryption (9), Thought and Deceit (8) |
| Justiciar | Halt (9), Jurisdiction (8), Interrogation (7), Verdict (6), Decree (6), Punishment (5) |
| Miracle Invoker (the old Fool) | Paper Dagger (9), Flaming Jump (8), Damage Transfer (7), Air Cannon (6), Spirit Body Threads (5), Historical Void (4), Grafting (3) |
| Frenzied Mage | Spear (9), Flame (8), Frost (7), Hammer (6), Meteor (5), Entropy (4), Abolition (3) |
| Ferry Man | Root (9), Door (8), Serpent (7), Spear Skull (7), Spikes (6), Wings (5), Wraiths (4) |
| Red Priest | Hunt (9), Pyromancy (7), Conspiracy (6), Iron and Blood (4), War (3), Weather (2), Conquest (1) |
| Demoness | Fatal Step (9), Black Flame (8), Silk Weaver (6), Plague (5), Unaging (4), Catastrophe (3) |
| Profane Presbyter | Divination (9), Whispers (8), Flesh Bomb (6), Cull of Spiritual Flesh (4), Degeneration (3) |
| Moon | Medicine Concoction (9), Taming (8), Wings of Darkness (7), Potions (6), Lunar Battlefield (5), Gaze of Darkness (4), Moon (3) |
| Twilight Giant | Warrior's Charge (9), Gladiator's Flurry (8), Grandmaster's Edge (7), Dawn (6), Demon Hunting (4), Silver and Twilight (3) |
| Left Hand Of Decay | Ulcerous Burst (9), Red Tape (8), Corruption (7), Disease (6), Doom (4), Time and Entropy (2) |
| Servant Of Concealment | Night Sight (9), Midnight Poem (8), Requiem (6), Nightwatcher (4), Darkness and Concealment (3) |
| Tyrant | Sailor's Kit (9) |
| Chained | Blood Chain (9), Moonstruck (8), Rending Pounce (7), Zombie (6), Chains (4), Curses (3) |
| Duke Of Entropy | Verdict (9), Brute Force (8), Bribe (7), Distort (6), Disorder (5), Sovereign (6) |
| Hermit | Mystery Prying (9), Weak-Point Strike (8), Hex (7), Stars (5), Retellings and Prophecy (4), Knowledge (2) |
| Paragon | Compound Flask (9), Survey (8), Appraise (7), Workshop (6), Astronomy (5), Alchemy and Arcana (4), Civilization (2) |
| Condenser | Star Chart (9), Star Sacrifice (7), Void Passage (6), Tidal Surge (5), Heavybringing (4), Star Grazing (3), Cosmos (2) |
| Door | Door Opening (9), Tricks (8), Star Divination (7), Secrets and Space (4) |
| Wheel Of Fortune | Premonition (9), Calculation (8), Calamity (6) |
| Sublunary Eye | Territory (9), Sight (8), Canvas (7), Fiction (7), Dimension (5), Strings (3), Sublunary (1) |
| Death | Sight (9), Spirit Channeling (8), The Dead (6), Underworld (5), Body of the Dead (7), Death (3), Pale Emperor (1) |
| Hanged Man | Profane Language (9), Shadow (8), Degeneration (7), Sin and Sacrifice (6), Depraved Dependents (5), Ocean of Darkness (4), Fallen Angel (3) |
| Eternal Aeon | Dance (9), Ritual Spells (8), Endurance (6), River of Fate (5) |
| Chaos Mist | Brokering (9), Shadows (8), Prosecution (7), Ambition (6), Under the Table (5), Overseer and Vortex (4), Truth and Chaos (2) |
| Second Law | Patient (9), Office (8), Corruption (7), Disease (6), Putrid Body (5), Decay and Doom (4), Time and the End (2) |
| Everlasting | Initiation (9), Commentary (8), Oratory (7), Song (6), Secrets (5), Philosophy (4), The Voice (3) |
| Tail Devourer | Tramp (9), Glutton (8), Gourmet (7), Chef (6), Depriver (5), Sea Monster and Hydra (4), Devouring (2) |
| Chaos Primogenitor | Villain (9), Gardener (8), Heretic Spellmaster (7), Sower (6), Banshee (5), Madame and Divine Mother (4), Reality, Life, Original Sin (2) |
| Eternal Edict | Fate Sensation (9), Fate Symphony (8), Fate Prying (7), Words of Fate (6), False Death (5), Fatebending (4), Weave, Judge, Gather (3) |

## Game tests

`-PonlyTests=hanged_man_powers` runs them: `hanged_man_powers_abilities`, `_no_pathway`, `_cooldown`, `_passives`,
`_from_mob`, `_core_hooks`.
