# The Wheel of Fortune: every number

Every number of the Wheel of Fortune (the die) is in one class,
`item/artifacts/uniqueness/wheel_of_fortune/WheelOfFortuneTuning.java`. Change a number there. This page lists them
all, what each does and which part of the die reads it. The rules themselves are in `docs/SEALED_ARTIFACTS.md` (the
die), `docs/SPELL_KIT.md` ("Fortune bars", "Misfortune disasters", "Fortuitous encounters") and
`docs/WHEEL_OF_FORTUNE_R_WHEEL.md` (R).

Two classes keep their own names for some numbers and copy them from the tuning class when they load:
`WheelOfFortune` (power, rate, roll clock, faces) and `FortuneEncounters` (the encounters). Change those in the tuning
class too; a change made while the game runs only reaches code that reads the tuning class itself.

Run the tests with `-PonlyTests=wheel_of_fortune`. Most tests read the numbers from the tuning class, so they keep
passing after a change; the ones in `WheelOfFortuneDownsideGameTests` check that the parts agree with each other.

## How fast it fills (the balance)

Held in hand and not fighting, one roll every 10 seconds adds on average: Luck +1.67, Hex +1.67 and the creep +1,
Fortune +0.1. So:

| | Held | Carried (a quarter) |
|---|---|---|
| Luck to 100 (small fortunes start) | about 10 minutes | about 40 minutes |
| Hex to 100 (Misfortune starts filling) | about 6 minutes | about 25 minutes |
| Fortune 10 (the old full bar) | about 17 minutes | over an hour |
| Misfortune 10 (the old worst curse) at Hex 150 / 200 | 6.7 / 3.3 minutes | four times as long |

Kills and crits speed Luck up and big hits speed Hex up. Hex wins slowly unless the holder gives it away (R) or drops
Misfortune on a foe: that is downside 1 doing its job. With 150 Luck or more (downside 2) Misfortune fills twice as
fast. The holder's own Fortune and Misfortune never go off on them (luka 2026-12-19): they are only for giving and cashing in.

The balance pass (part 10, 2026-12-19) slowed the faces from part 1's first numbers (Hex 10 / 6, Luck 6 / 10, Fortune
8), which filled every bar in under ten minutes. Luka asked for the die to make you "slowly start accumulating".

## The four bars (part 2, FortuneBars)

| Number | Value | What it does |
|---|---|---|
| `LUCK_MAX`, `HEX_MAX` | 300 | The tops of Luck and Hex (from `FortuneBars.Bar`). |
| `FORTUNE_MAX`, `MISFORTUNE_MAX` | 100 | The tops of Fortune and Misfortune. |
| `CONSTANT_FORTUNES_AT` | 100 | Luck from here on brings small fortunes all the time, and they cost no Luck. |
| `ENCOUNTER_AT` | 10 | One old full Fortune bar: a cash-in of this much is a near-full encounter. Fortune no longer goes off by itself at the top; it brings good events (status/GoodFortune). |
| `DISASTER_AT` | 10 | One old full Misfortune bar: dropping this much is a full (level 10) disaster; more is stronger, up to level 100. |
| `FortuneBars.MISFORTUNE_PER_LEVEL` | 1 | A level of the Misfortune curse is 1 Misfortune: the curse and the bar are one (2026-12-19). |

Luck and Hex are separate: both can be high at once.

## Held or carried (part 1)

| Number | Value | What it does |
|---|---|---|
| `AWAKE_POWER`, `CARRIED_POWER` | 1, 0.5 | Effects in either hand, and anywhere else on you. |
| `AWAKE_RATE`, `CARRIED_RATE` | 1, 0.25 | How fast the bars fill in either hand, and anywhere else on you. |

Not on you at all, both are 0. Every part follows this: rolls, the creep, kills and crits, Misfortune from Hex and
disasters (part 6), Cash in (part 9) and encounters (part 5) all scale by it. Downside 4 does not: you die with the
die on you either way.

## The self-roll (part 1)

| Number | Value | What it does |
|---|---|---|
| `ROLL_EVERY_SECONDS` | 10 | The die rolls itself this often while it is on you. |
| `HEX_ON_1`, `HEX_ON_2` | 6, 4 | Hex from a 1 and a 2. |
| (face 3) | 0 | A 3 gives nothing. |
| `LUCK_ON_4`, `LUCK_ON_5` | 4, 6 | Luck from a 4 and a 5. |
| `FORTUNE_ON_6` | 0.6 | Fortune from a 6. |
| `FRENZY_FORTUNE_ON_6`, `FRENZY_MISFORTUNE_ON_1` | 1, 1 | In Frenzy a 6 adds this Fortune and a 1 this Misfortune directly. |
| `CAST_COOLDOWN_SECONDS` | 30 | Cast (R): force a roll now, then wait this long. |

All amounts are times the rate.

## Filling from play (part 4)

| Number | Value | What it does |
|---|---|---|
| `LUCK_PER_KILL` | 2 | Luck for a kill. |
| `LUCK_PER_BEYONDER_KILL` | 6 | Luck for killing a Beyonder mob. |
| `LUCK_PER_CRIT` | 1 | Luck for a critical hit. |
| `BIG_HIT_SHARE`, `BIG_HIT_HP` | 0.25, 8 | A hit taken of a quarter of your max health, or 8 HP, is a big hit. |
| `HEX_PER_BIG_HIT` | 4 | Hex for a big hit taken. |

Only die holders fill bars from their own deeds, times the rate.

## Luck and Hex in a fight (part 4)

Each chance grows in a straight line from 0 at an empty bar to the number below at a full one, times the die's power
(1 held, 0.5 carried, `NON_HOLDER_POWER` 0.4 for anyone with bars but no die: a foe given Hex, an ally given Luck).

| Number | Value | What it does |
|---|---|---|
| `LUCKY_HIT_CHANCE`, `LUCKY_HIT_MULTIPLIER` | 0.35, 1.5 | Luck: your hit deals 1.5 times as much. |
| `SHRUG_CHANCE`, `SHRUG_SHARE` | 0.30, 0.5 | Luck: you shrug off half of a hit. |
| `ARROW_HOMING_CHANCE`, `ARROW_HOMING_DEGREES`, `ARROW_HOMING_PULL`, `ARROW_HOMING_RANGE` | 0.7, 12, 0.5, 32 | Luck: an arrow bends halfway toward a foe within 12 degrees and 32 blocks. |
| `BONUS_LOOT_CHANCE` | 0.5 | Luck: one more item from a kill's drops. |
| `GLANCE_CHANCE`, `GLANCE_SHARE` | 0.35, 0.5 | Hex: your hit glances and deals half. |
| `HARDER_HIT_CHANCE`, `HARDER_HIT_MULTIPLIER` | 0.30, 1.5 | Hex: a hit on you lands 1.5 times as hard. |
| `ARROW_WIDE_CHANCE`, `ARROW_WIDE_DEGREES` | 0.7, 12 | Hex: an arrow drifts off by up to 12 degrees. |
| `WORSE_LOOT_CHANCE` | 0.5 | Hex: one drop stack of a kill shrinks by one. |
| `XP_SWING` | 0.5 | A kill's experience: up to half more at full Luck, half less at full Hex. |
| `SMALL_FORTUNE_ON_KILL` | 0.25 | Luck 100+: a small fortune on a kill. |
| `HEAL_ON_CRIT` | 2 | Luck 100+: a critical hit heals one heart. |
| `SMALL_FORTUNE_TICK_SECONDS`, `SMALL_FORTUNE_TICK_CHANCE` | 10, 0.3 | Luck 100+: every 10 seconds, a 30% chance of a tiny boon. |

## Fortuitous encounters (part 5)

| Number | Value | What it does |
|---|---|---|
| `ENCOUNTER_MIN_STRENGTH`, `ENCOUNTER_MAX_STRENGTH` | 0.1, 2 | An encounter's strength is held to this range (1 = a full bar). |
| `ENCOUNTER_TREASURE_STACKS`, `ENCOUNTER_TREASURE_EXTRA_STACKS` | 3, 5 | A treasure chest: 3 stacks, up to 5 more with strength. |
| `ENCOUNTER_LIGHTNING_SEARCH`, `ENCOUNTER_LIGHTNING_BRANCH_REACH` | 24, 6 | Heaven's favour: a foe within 24 blocks, branching to others within 6. |
| `ENCOUNTER_LIGHTNING_DAMAGE`, `ENCOUNTER_LIGHTNING_EXTRA_BRANCHES` | 40, 2 | ...40 damage times strength, up to 2 more branches. |
| `ENCOUNTER_BLESSING_*_TICKS` | 200, 1200, 600, 2400 | A blessing: Regeneration, Absorption, Resistance, Luck. |
| `ENCOUNTER_INGREDIENT_HIGHER_CHANCE` | 0.25 | A rare Beyonder ingredient is one Sequence higher. |
| `ENCOUNTER_HELPER_TICKS`, `ENCOUNTER_HELPER_EXTRA_TICKS`, `ENCOUNTER_HELPER_GOLEM_FROM` | 600, 600, 0.75 | A friendly stranger: 30 s plus up to 30 s more; an iron golem from strength 0.75. |
| `ENCOUNTER_XP`, `ENCOUNTER_XP_EXTRA`, `ENCOUNTER_XP_DROPS`, `ENCOUNTER_XP_GAP` | 30, 70, 10, 4 | A shower of experience. |
| `ENCOUNTER_FIND`, `ENCOUNTER_FIND_EXTRA` | 2, 3 | A lucky find: 2 items, up to 3 more. |
| `ENCOUNTER_STREAK_LUCK`, `ENCOUNTER_STREAK_TICKS` | 40, 600 | A lucky streak: 40 Luck for 30 seconds. |

The encounters' weights (out of about 114) stay in `FortuneEncounters`: treasure 16, lightning 14, blessing 16,
ingredient 6 (scaled by strength), helper 10, experience 14, find 12, mending 8, streak 10, free roll 8.

## Misfortune and disasters (part 6)

| Number | Value | What it does |
|---|---|---|
| `HEX_FILLS_MISFORTUNE_FROM` | 100 | Hex above this slowly fills Misfortune. |
| `MISFORTUNE_PER_SECOND_AT_FULL_HEX` | 0.1 | Misfortune levels a second at Hex 300 (0.05 at 200), in a straight line down to 0 at Hex 100. |
| `EXCHANGE_RATE` | 20 | Cash in Luck / Hex: this much Luck buys 1 Fortune, this much Hex 1 Misfortune (levels). |
| `FRENZY_SPEED` | 5 | Frenzy (R wheel, 4): the die rolls this many times as fast and turns this much faster; Cast has no wait. |
| `SIGHT_RANGE`, `SIGHT_MAX`, `SIGHT_EVERY_TICKS` | 16, 32, 10 | Fate sight: held, the bars of the nearest 32 creatures within 16 blocks, sent every 10 ticks. |
| `ENVY_LUCK`, `ENVY_MULTIPLIER` | 150, 2 | Downside 2: at 150 Luck or more Misfortune fills twice as fast. |
| `DISASTER_MIN_LEVEL` | 4 | The weakest disaster strikes at curse level 4, a full bar at 10. |
| `DISASTER_PLAYER_HIT_SHARE`, `DISASTER_PLAYER_FLOOR` | 0.35, 2 | A disaster hits a player for at most 35% of max health (times strength) and never below 1 heart. |
| `DISASTER_TURN_SHARE` | 0.25 | Turn of the wheel: a quarter of Luck turns into Hex. |
| `DISASTER_SOFT_WITHER_TICKS` | 60 | A player's wither from a disaster is Wither I for 3 seconds at most. |

The disasters' weights stay in `FortuneDisasters.Disaster`: rockfall 4, calamity 4, crushing weight 2, withering 2,
thunderstruck 2, meteor storm 1, chain of mishaps 2, doom 1, turn of the wheel 2.

## The R wheel (part 9)

| Number | Value | What it does |
|---|---|---|
| `GIVE_RANGE`, `AIM_CONE_DEGREES` | 16, 20 | Give away and dropping Misfortune reach a creature 16 blocks away, 20 degrees off the crosshair. |
| `GIVE_STEP`, `GIVE_STEP_LEVELS` | 10, 1 | Give away moves Luck and Hex 10 at a time, Fortune and Misfortune 1 level at a time. |
| `DEBT_SHARE` | 0.10 | Downside 3: you take a tenth of what you give away, as Hex. |
| `CASH_IN_MIN_FORTUNE`, `CASH_IN_STRENGTH`, `CASH_IN_TOP_STRENGTH` | 2.5, 0.4, 0.75 | Cash in Fortune: at least 2.5; the encounter is 0.4 strong at 2.5 Fortune, 0.75 at 10, and keeps growing past it (up to `ENCOUNTER_MAX_STRENGTH`). |
| `DROP_MIN_MISFORTUNE`, `DROP_STRENGTH` | 2.5, 1 | Drop Misfortune on a foe: at least 2.5; its disaster is (dropped / 10) strong, so 10 is the old full disaster (level 10) and 100 a level 100 one. |
| `CAST_COOLDOWN_SECONDS` | 30 | Cast: a forced roll, then 30 seconds' wait. |

Cash in and drop strengths are times the die's power (half carried).

## The downsides (approved by Luka, 2026-12-19)

| Downside | Number | Value | Where |
|---|---|---|---|
| 1. Can't stop rolling | `HEX_CREEP` | 1 | `CantStopRollingDrawback`: 1 Hex every roll (10 s) on top of the face, times the rate. Nothing pauses it. |
| 2. Luck draws envy | `ENVY_LUCK`, `ENVY_MULTIPLIER` | 150, 2 | `FortuneDisasters`: 150 Luck or more, Misfortune fills twice as fast. |
| 3. Gambler's debt | `DEBT_SHARE` | 0.10 | `WheelOfFortuneWheel`: giving anything away gives you a tenth of it as Hex. |
| 4. Death flips it | `DEATH_FLIP_SHARE` | 0.5 | `DeathFlipsItDrawback`: when you die with the die on you, half your Luck turns into Hex (what passes 300 Hex is lost). |

Creative and spectator players are spared downsides 1 and 4, like every downside. Downside 4 runs at the lowest
priority of the death event, so a death that a ward, a totem or a boon stops flips nothing, and the bars follow you
through the respawn (FortuneBars copies them).
