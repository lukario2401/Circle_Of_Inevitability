# Conqueror (Red Priest pathway)

The Hunter pathway of Lord of the Mysteries, called Red Priest on the wiki and Conqueror in code
(`SoulCore` pathway name `"Conqueror"`). Every ability here comes from a line of the wiki's
[Red Priest Pathway / Abilities](https://lordofthemysteries.fandom.com/wiki/Red_Priest_Pathway/Abilities) page.

## Keys

All seven keys are wheels in the Pale Emperor pattern (`ConquerorWheels`): sneak + key opens the wheel and a pick only
selects it; the key alone fires the selected entry. No cooldowns: spirituality is the only bound.

| Key | Wheel | Opens at | Entries |
| --- | --- | ---: | --- |
| 1 G | Hunt | 9 | Hunter's Trap, Explosive Charge, **Poisoned Edge**, **Field Dressing** (9); Provocation, Repugnant Aura (8) |
| 2 H | Pyromancy | 7 | Fire Ravens, Dash, Fireball, **Compressed Fireball**, **Fire Infusion**, **Wall of Fire**, **Blazing Spear**, **Giant Fireball**, **Fire Enchant**, **Flame Bomb** (7) |
| 3 J | Conspiracy | 6 | Flame Transformation, Misdirection, **Flame Parry**, **Weakness Investigation** (6); Cull, **Splitting Fireball** (5) |
| 4 K | Iron and Blood | 4 | Galvanization, Iron Charge, Iron Blood, **Remote Bombardment**, **Flame Sword in the Ground** (4) |
| 5 L | War | 3 | Fog of War, War Banner, **Sacrifice to the Essence of War** (3) |
| 6 N | Weather | 2 (3 during a Sacrifice) | Storm of War, Hailstorm, War Cyclone (2) |
| 7 M | Conquest | 1 | Conquest, Banner of Conquest, Subjugation (1); Crimson Dominion, Spear of Judgement, Endless War (0) |

**Bold** = new in the wheel rework. The Sequence 4-0 abilities that used to be lent only by the Red Priest spear
(`ConquerorHigher`) are now in the pathway's own wheels too; the spear still lends them with its own numbers, so their
wheel entries are `notCopyable` (the spear would list them twice otherwise). Every other entry is lent by the spear
through the ability catalog: a Pathway whose keys open wheels lends its wheel entries, not the keys
(`Uniqueness.powers`).

## What each new one is (and the wiki line it comes from)

| Ability | Seq | Wiki | In game |
| --- | ---: | --- | --- |
| Poisoned Edge | 9 | Survival knowledge: poisons to smear their weapons with | `WeaponCoat`: the next hits poison and slow, more hits and stronger poison by Sequence (6 hits, Poison I at 9; 16 hits, Poison IV at 0; Wither from 5) |
| Field Dressing | 9 | Hemostatic medicine when injured | Heal 15% of max health at 9, +5% each Sequence (60% at 0), clears poison, wither, bleeding; Regeneration from 7, puts out fire from 4, dresses allies near you from 3 |
| Compressed Fireball | 7 | Compression: the longer, the more potent | Two presses: compress, then throw. Full at 3 s (white flame), throws itself at 8 s |
| Fire Infusion | 7 | Inject flames through close combat, then detonate | Two presses: 15 s of melee hits store flames (10 per enemy), the second press sets them all off |
| Wall of Fire | 7 | Two flaming serpents erect a scorching barrier around the enemy | A 4.5-block burning ring; crossing its rim either way burns and throws you back |
| Blazing Spear | 7 | A spear of blazing-white fire nails the target and burns it inside-out | 45 damage, rooted 2.5 s, three inner bursts |
| Giant Fireball | 7 | Many fireballs compressed into one, a devastating blast | Slow, 7-block blast, 90 damage |
| Fire Enchant | 7 | Enchant weapons with fire; burns Spirit Bodies | 30 hits / 30 s: +8 and fire, +18 against the undead and spirits |
| Flame Bomb | 7 | Delay Explosions: detonate at a set time | Sticks to an enemy or block, goes off after 2 s |
| Flame Parry | 6 | Parry with flames | A 1.5 s guard catches one blow or shot; an attacker within 5 blocks takes 35 and is thrown back |
| Weakness Investigation | 6 | Conspirers are good at finding weaknesses | Your damage to it +20% at 6 up to +80% at 0, 10 s to 30 s; 3 enemies from 3, all in sight from 2; Cull kills it under 35% to 60% |
| Splitting Fireball | 5 | A fireball that splits | Bursts at 24 blocks or on impact into 8 shards (5) up to 32 (1-0), one per enemy within 16 blocks, 22 each |
| Remote Bombardment | 4 | Bombard a far spot | Reach 128 (4), 192 (3), 320 (2-0); a 3 s warning circle, then a 6-block, 120 damage fireball from the sky |
| Flame Sword in the Ground | 4 | A sword of flame planted in the ground | Pale fire rings at 3, 6, 9, 12 blocks, 40 damage each, every enemy hit once |
| Sacrifice to the Essence of War | 3 | Sacrifice to borrow war's power | 10 XP levels: 60 s of Strength II and Resistance, allies near get Strength and Speed, the Weather wheel opens; once per 5 minutes |

The exact numbers are constants at the top of `ConquerorHunt`, `ConquerorPyromancy`, `ConquerorConspiracy`, `ConquerorIron` and `ConquerorWar`; the /sequence guide reads them
from there (`ConquerorGuide.details`).

## Adding an entry

See the class comment of `ConquerorWheels`: a method in the class of its Sequence, one `.entry(...).description(...)`
line, an icon in `tools/model_gen/conqueror/icons.py`. Tests: `./gradlew runGameTestServer -PconquerorTests`.

## Still to come (approved by luka on 2026-12-02)

Lightning Tree, Meteor Shower, Tidal Hurricane (2); Puppets into
Soldiers, Spear of Destruction (a thrown spear, not the scythe), Heaven-piercing Sword, Self-Sacrifice (1); Conquer the
Sealed (0).
