# The Last Hourglass: every number

Every number of The Last Hourglass is in one class,
`item/artifacts/uniqueness/last_hourglass/HourglassTuning.java`. Change a number there: every part reads the fields live, so a
change takes effect at once, also while the game runs. Two are the exception: `EQUILIBRIUM_BELOW` and `RAGNAROK_BELOW` are also handed
to `HealthDrop` once at the start, so a change of those needs a restart. This page lists them all and what each does. The rules
themselves are in [SEALED_ARTIFACTS.md](SEALED_ARTIFACTS.md#the-last-hourglass-uniqueness) and the part pages:
[Entropy, One Way, Ash Desert](LAST_HOURGLASS_ENTROPY.md), [Outbreak, Collapse, Hollow Leader, Husks](LAST_HOURGLASS_HUSKS.md),
[Sand Selves and One Virus](LAST_HOURGLASS_SAVES.md).

What the disease does (Fever's damage, how long each stage lasts) and what Old Age and Dying take are the Second Law Pathway's own numbers
(`Symptoms`, `Cases`, `SecondLawAges`, `SecondLawDoom`): a change there changes the Pathway too.

Numbers marked **(plan)** are the ones of the sealed state and the downsides that Luka approved. All others were chosen by the parts.

Run the tests with `-PonlyTests=last_hourglass`. Most read the numbers from the tuning class, so they keep passing after a change.
`last_hourglass_across_tuning_sane` checks that the numbers still fit each other: if it fails after a change, the change broke
the balance below, not the code.

## How it adds up

Worked out from the code, not measured in the game. The foe is ill from the first second, strikes or casts once every two seconds and stands on the
ground from Noon on. The Wither flies and so is never on ash; the zombie is one of a pack and lands a blow every three seconds.

### Rot: seconds until a foe has 25 / 50 / 75 / 100

Sealed: Entropy, the disease, and Old Age at 60 s.

| Foe | Bearer without a Pathway | Sequence 5 | Sequence 1 |
|---|---|---|---|
| Zombie in a pack (20 health, undead) | 15 / 25 / 33 / 49 | 14 / 24 / 31 / 44 | 12 / 18 / 25 / 28 |
| Enderman (40, living) | 20 / 33 / 57 / 64 | 19 / 32 / 50 / 61 | 16 / 26 / 32 / 48 |
| Husk of Sequence 5 (80, undead) | 33 / 82 / 121 / 152 | 11 / 19 / 26 / 32 | 10 / 16 / 21 / 26 |
| Wither (300, undead boss) | 20 / 33 / 57 / 64 | 19 / 32 / 50 / 61 | 16 / 26 / 32 / 48 |
| Warden (500, living boss) | 33 / 64 / 74 / 102 | 32 / 61 / 69 / 79 | 26 / 48 / 63 / 69 |
| Boss of Sequence 1 (800, living) | 122 / 201 / 321 / - | 64 / 128 / 163 / 211 | 23 / 37 / 59 / 66 |

Unsealed the ash adds 1 a second from Noon (2 for the undead, half for bosses): the Enderman has 100 after 51 / 48 / 36 s, the Warden after 73 / 70 /
63 s. Dormant everything takes about twice as long.

What that means: at 50 a foe does 20% less damage, at 75 a quarter of its blows fail. At 100 an ordinary one dies at once if you are of Sequence 4 or
stronger or it has reached Old Age, else it loses 3% of its health a second. A boss loses 1% a second and is never ended at once. Most ordinary foes
are dead long before: this is about bosses and about long fights.

### The disease

One illness is 8 s of nothing, 16 s of symptoms and 10 s of Crisis: 36 times Fever. Fever is 1 damage, or 1% of max health up to 5. It
grows with your Sequence (1.2x at 5, 2.7x at 1; a boss feels a third of what is added). Then a foe is immune for 60 s, or for 3 s if you are of Sequence 5 or
stronger.

| Foe, sealed or unsealed | Without a Pathway, after 60 s | Sequence 5 | Sequence 1 |
|---|---|---|---|
| 20 to 40 health | 70%, then it stops: it never kills one as strong as you | dead after 25 to 33 s | dead after 16 to 23 s |
| Wither, Warden | 36% | 55%, and it stops at 70% | 81%, dead after about 66 s |
| Boss of Sequence 1 (800) | 9% | 14% | 51% |
| Boss of Sequence 0 (Wither, 1350) | 5% | 8% | 26% |

With a bearer weaker than Sequence 4 it always leaves a boss 30%. **Outbreak** skips the 8 and the 16 seconds: four sick ones of 20 health with a bearer of any Pathway are dead 10 s
later. Unsealed the wind, not the numbers, makes the difference: a pack is ill within a few seconds.

### How a bearer stays alive, and how they die

Someone with ten hearts, unsealed, nobody healing them:

| | |
|---|---|
| Pending Approval | Every hit of 8 or more (and 30% of max health) waits 3 s. Ten blocks is 1.8 s of sprinting, so whoever starts running at once in the open gets away, and whoever is cornered, slowed or late does not. Dormant the wait is 1.5 s: only sprinting in jumps (1.4 s) or a dash is quick enough. What kills besides is the small and the many: blows of under 8, arrows, fire, falls |
| Equilibrium | From 35% to about 67% with one healthy foe near, to 89% with five: 6 to 11 health, once a minute |
| One Virus | 10 health, once in 5 minutes |
| A Sand Self | One blow and one second of safety. They get back the health from before that blow, which is little by then |
| No Outcome, Obsolete | 15% of abilities; from Dusk on whatever has hit three times does nothing for a minute (30% from a boss) |

So in a fight of two minutes it takes about 45 to 50 points of small damage after armour, a little over two bars of health, and one blow more for each Self.
Sealed there are potions, and no Selves.

**Sand Selves in a mob farm.** Three stand and one more is stored: 40 different creatures. After that ten new ones each, and the same creature counts again after a
minute, so a pen of 20 gives two a minute. Each save costs a heart, which is felt for five saves; then the floor of 5 hearts is reached and further
saves cost nothing until the next night. A Self gives no health, though, so a farm without healing still wears its owner down.

**Ragnarök.** The small one brings 30 Rot (undead 60), so it ends whoever had 45 (15). The great one brings 60 and the ash 30 more: every ordinary foe that is
within 24 blocks for all of its 30 s ends, whatever it had before. Someone under a quarter of their health has to stay alive that long. A boss loses half its Rot in percent of its
health: 50% at the very most, once in 10 minutes and with five foes near. It never judges its own bearer, however old they are.

### What it costs

| | |
|---|---|
| Aging, sealed | 1 Rot a minute of fighting: about 7 for a day of the game with a third of it spent fighting. Hardly felt by whoever sleeps every night; 25 (a quarter less healing) after 25 minutes of fighting without sleep, 50 (20% less damage, 10% slower) after 50 |
| Unsealed to Midnight | 17 Rot a fight: the third without a night's sleep passes 50, the fifth reaches the limit of 70 |
| Slow start | A foe of 20 health and a blow of 8: four blows, not three. Every fight that begins after 30 s of peace starts slowly (a lull does not bring it back), so short fights are always weaker with the glass |
| No healing at all | The real price of breaking it. It holds out of a fight too, and the glass closes only after 30 s of peace |

**Is it worth breaking?** For a fight of under 20 s no: you give up all healing for a disease with four more symptoms. From Noon, and against packs, yes. Against a
single boss it pays from Dusk on, when Obsolete lets 30% of its attacks through; before that potions are worth more.

### Beside the other Uniquenesses

The Red Priest takes 90% off all damage and doubles yours, the Death Lantern 80% and 1.75x, The Hanged Man 50% and 1.5x, and all three heal with each
kill. The hourglass does none of that: no protection, no more damage, no healing. It wins by time: the weakest of the four in the first
half minute, and among the strongest against a pack or in a fight that lasts.

What takes a share of a boss's health always has a wait: Equilibrium 8% a minute, Certain Death 23% a minute, Passed Down 8% for each filed hit at most, One
Virus 20% in 5 minutes, Ragnarök 50% at most in 10 minutes. Old Age caps it at 70% of its health for 20 s, once in 3 minutes. (The Red Priest's Conquest and Subjugation take 8% every 5 s and 12% every 8 s.)

## Held or carried

Held in either hand it acts in full (`AWAKE_POWER` 1); anywhere else on you it is dormant (`CARRIED_POWER` 0.5). `LastHourglass.power(player)` says which.

| Dormant | |
|---|---|
| Half as strong | all Rot, the glass's own disease (a Second Law player's Strain 1.25x, not 1.5x), Passed Down (a quarter), Equilibrium (half the way), One Virus (a quarter of your health), what Ragnarök takes from a boss, No Outcome (7.5%) |
| Half as far | One Way (8 blocks), the wind (2 blocks) |
| Half as long | the wait of a filed hit, Collapse, Hollow Leader, a husk |
| Half as often | Outbreak (60 s), a husk's blow infects |
| Twice as slow | Long Fight |
| As far as ever | Entropy's reach, Ragnarök's |
| Not at all | the Hours and all they bring (Ash Desert, new husks, River's Pace, Obsolete, Certain Death, the Great Ragnarök); Sand Selves crumble after 5 s |
| The prices | half: healing comes through by half, half a heart lost, Aging and rotting food at half speed, 15% less damage at the start |

## The balance pass (part 10, 2026-12-25)

| Number | Was | Now | Why |
|---|---|---|---|
| `SAND_NOT_IN_BOSSES` | (none: a boss had every symptom) | Brittle Blood, Degeneracy, Failing Mind | Each critical hit tore 8% of a boss's max health, 16% in Crisis, every 2 s: nine or five of them, 18 or 10 s from Noon, took any boss to 30%, whatever its size, and a bearer of Sequence 4 or stronger killed it so. Degeneracy made it forget its enemy for 2 of every 4 s and all through Crisis. Failing Mind stopped every skull of the Wither. In ordinary foes and in players all three are as before, and a Second Law player's own symptoms are never left out |
| `CERTAIN_DEATH_BOSS_EVERY_SECONDS` | (none: every 10 s) | 60 | 8% and then Dying's 15%, every 10 s: 23% of any boss's health for standing back, its last point after 45 s. Now 23% a minute at most. Foes that are no bosses: as before |

Passed Down's half is no longer lessened by the slow start (it is the foe's own blow, not yours). Everything else was checked and left as the parts chose it.

## Every number, by part

### Part 1: awake or dormant, the seal

| Number | Value | What it does |
|---|---|---|
| `AWAKE_POWER`, `CARRIED_POWER` | 1, 0.5 | Strength in either hand, and anywhere else on you. |
| `SEAL_CALM_SECONDS` | 30 | Seconds after the last blow before it can be sealed again. |
| `FIGHT_MEMORY_SECONDS` | 10 | A fight is over this long after its last blow (Aging). A disease, wasting at 100 Rot and Dying are no blows. |

### Part 2: Living Sand, Changing Sand

| Number | Value | What it does |
|---|---|---|
| `SAND_SYMPTOMS`, `SAND_SYMPTOMS_UNSEALED` | 4 (plan), 8 | How many symptoms the glass's disease has, sealed and unsealed. |
| `OWN_STRAIN` | 1.5 | How much harder a Second Law player's own Strain bites (plan). |
| `SAND_ORDER` | fever, sores, cough, delirium, fatigue, necrosis, laziness, obesity, brittle_blood, degeneracy, failing_mind | The symptoms in the order they come: four sealed, eight unsealed, one more each Hour. |
| `SAND_NOT_IN_BOSSES` | brittle_blood, degeneracy, failing_mind | What of these never shows in a boss. |
| `SAND_GRACE_TICKS` | 40 | The disease leaves everyone this long after the glass has left you. |
| `WIND_REACH`, `WIND_RANGE` | 4, 24 | The wind carries it this far from one to the next (half dormant), from sick foes this near to you. |
| `WIND_LOOKS` | 64 | Lines of sight it may look along in a second (for the server's sake). |

### Part 3: the Hours, Long Fight, No Outcome, River's Pace, Obsolete

| Number | Value | What it does |
|---|---|---|
| `NOON_AT`, `DUSK_AT`, `MIDNIGHT_AT` | 20, 60, 120 | Seconds of fight at which each Hour begins. |
| `HOURS_FORGET_SECONDS` | 30 | Out of a fight for this long the count begins anew, and with it the slow start. |
| `FOE_FORGET_SECONDS` | 15 | One foe's own count (Long Fight) is lost after this long without contact. |
| `HOURS_REACH` | 48 | A blow counts for the Hours up to this far away. |
| `HOURS_HUNT_RANGE`, `HOURS_HUNT_CLOSE` | 24, 5 | A mob that hunts you keeps the fight going this far away in sight, this near in any case. |
| `LONG_SLOWS_AT`, `LONG_RUSTS_AT`, `LONG_OLD_AGE_AT` | 20, 40, 60 | Seconds fought before a foe slows, its gear rusts, Old Age starts (plan). |
| `LONG_SLOW` | 0.7 | The share of its speed the slowed foe keeps (a boss loses half as much). |
| `RUST_ARMOR`, `RUST_BLOWS`, `RUST_FULL_SECONDS` | 0.4, 0.25, 20 | What rust takes of its armour and of its damage, after so many seconds (a boss half). |
| `RUST_GEAR` | 0.02 | The share of its durability a mob's gear loses each second; it comes back. |
| `RUST_PLAYER_GEAR`, `RUST_PLAYER_MOST` | 0.005, 0.1 | The same for a player's gear, and the most of it in one fight; it does not come back. |
| `LONG_OLD_AGE_AGAIN` | 180 | Seconds before Old Age can come on the same foe again. |
| `NO_OUTCOME_CHANCE` | 0.15 | The chance that an ability does nothing to you (plan). |
| `RIVER_RADIUS`, `RIVER_STUMBLES` | 20, 0.3 | How far River's Pace reaches, and the chance each second that an enemy stumbles (a boss half). |
| `RIVER_SHOT_SPEED`, `RIVER_SHOT_AIM` | 1/3, 0.8 | The share of their speed that shots at you keep, and how straight at you they must fly. |
| `OBSOLETE_AFTER`, `OBSOLETE_SECONDS` | 3, 60 | Used so often, a thing stops working on you for so long. |
| `OBSOLETE_BOSS` | 0.3 | This much of a boss's obsolete attack still lands. |
| `OBSOLETE_GAP`, `OBSOLETE_GAP_MOST` | 0.15, 0.75 | And this much for each Sequence a foe stands above you, at most the second. |

### Part 4: Entropy, One Way, Ash Desert

| Number | Value | What it does |
|---|---|---|
| `ENTROPY_RANGE`, `ENTROPY_ROT` | 24, 2 | How near an act costs its doer Rot, and how much (plan). |
| `ENTROPY_ONCE_IN` | 10 | At most one act in so many ticks for each enemy. |
| `ONE_WAY_RANGE` | 16 | Enemies this near can't heal, cleanse or come back (plan; 8 dormant). |
| `ONE_WAY_RANK` | 1 | Only a power of a stronger Sequence than this turns an enemy back in spite of it. |
| `ASH_RADIUS`, `ASH_ROT` | 24, 1 | How far the ground turns to ash, and the Rot each second for an enemy on it. |
| `ASH_BACK` | 560 | Ticks the ground stays ash after it was last held. |
| `ASH_LOOKS`, `ASH_BLOCKS` | 60, 12 | Places looked at and blocks turned in a tick. |
| `ASH_UP`, `ASH_DOWN` | 6, 8 | How far above and below your feet ground is looked for. |
| `ASH_WEAR` | 1 | What enemies conjured wears this many times as fast as in Decline (5% a second). |

### Part 5: Pending Approval, Passed Down, Equilibrium

| Number | Value | What it does |
|---|---|---|
| `FILED_TICKS`, `FILED_DODGE_BLOCKS` | 60, 10 | A big hit lands this much later, and never if you have moved this far (plan; the distance was 6, Luka raised it). |
| `FILED_FLOOR`, `FILED_SHARE` | 8, 0.3 | Big: at least this much, and this share of your max health, before armour. |
| `PASSED_DOWN_SHARE`, `PASSED_DOWN_RANGE` | 0.5, 24 | How much of a filed hit goes to the sickest enemy, and how near it must be. |
| `PASSED_DOWN_BOSS` | 0.08 | The most a boss loses to one of them, of its max health. |
| `EQUILIBRIUM_BELOW`, `EQUILIBRIUM_EVERY_SECONDS` | 0.4, 60 | Below this share of health it comes, once in so long (plan). |
| `EQUILIBRIUM_RADIUS`, `EQUILIBRIUM_TICKS` | 16, 20 | With enemies this near, over this many ticks. |
| `EQUILIBRIUM_LEAST` | 0.05 | It waits rather than be spent on less than this share of your health. |
| `GREAT_EFFECT_AMPLIFIER`, `GREAT_EFFECT_SECONDS` | 1, 30 | What you get of an effect you lacked, at most: level II, this long. |

### Part 6: One Virus, Sand Selves

| Number | Value | What it does |
|---|---|---|
| `ONE_VIRUS_EVERY_SECONDS`, `ONE_VIRUS_HEALTH` | 300, 0.5 | Once in so long, with this share of your health (plan). |
| `ONE_VIRUS_RANGE` | 64 | How near the sick creature must be. |
| `SELF_EVERY_INFECTIONS`, `SELVES_MOST` | 10, 3 | One Self for so many new infections, at most so many. |
| `SELF_SAME_AGAIN_SECONDS` | 60 | The same creature counts as new again after this long. |
| `SELF_HEALTH`, `SELF_DAMAGE` | 0.4, 0.5 | What a Self has of your max health and attack damage. |
| `SELF_STRAYS` | 40 | Further from you than this it steps up beside you. |
| `SELVES_AWAY_SECONDS` | 5 | The glass out of your hands for this long: they crumble. |

### Part 7: Outbreak, Collapse, Hollow Leader, Sand Husks

| Number | Value | What it does |
|---|---|---|
| `OUTBREAK_SICK`, `OUTBREAK_EVERY_SECONDS` | 4, 30 | So many sick enemies, so often (plan). |
| `OUTBREAK_REACH` | 16 | How near they must be. |
| `COLLAPSE_SICK_SHARE`, `COLLAPSE_SECONDS` | 0.5, 15 | How much of a pack must be sick, and how long it turns on itself. |
| `HOLLOW_LEADER_SECONDS`, `HOLLOW_REACH` | 15, 24 | How long a hollow leader serves, and how near it must be. |
| `HOLLOW_EVERY_LEAST`, `HOLLOW_EVERY_MOST`, `HOLLOW_RETRY_SECONDS` | 25, 45, 5 | Seconds between two of them, and until it looks again when there was nobody. |
| `HUSKS_MOST`, `HUSK_SECONDS` | 6, 60 | At most so many husks, each for so long. |
| `HUSK_RISES_AFTER` | 30 | Ticks after the death it gets up. |
| `HUSK_HEALTH`, `HUSK_HEALTH_LEAST` | 0.6, 6 | Its share of the health it had, and the least. |
| `HUSK_INFECTS` | 1 | The chance that its blow infects. |

### Part 8: Ragnarök, Certain Death

| Number | Value | What it does |
|---|---|---|
| `RAGNAROK_BELOW`, `RAGNAROK_FOES`, `RAGNAROK_EVERY_SECONDS` | 0.25, 5, 600 | Below this share of health, with so many enemies near, once in so long (plan). |
| `RAGNAROK_CALL_RANGE` | 16 | How near those enemies must be. |
| `SMALL_SECONDS`, `SMALL_RADIUS` | 15 (plan), 24 | How long the small one lasts and how far it reaches. |
| `GREAT_SECONDS`, `GREAT_RADIUS` | 30, 48 | The same for the great one. |
| `RAGNAROK_ROT_FIRST`, `RAGNAROK_ROT_LAST` | 1, 3 | Rot in its first and in its last second, rising evenly: 30 in all, or 60. |
| `RAGNAROK_ROT` | 75 | At the end everyone with this much dies (plan). |
| `RAGNAROK_BOSS_SHARE` | 0.5 | A boss loses this share of its Rot, in percent of its max health. |
| `RAGNAROK_ASH_FIRST`, `RAGNAROK_ASH_LAST` | 2, 14 | Flakes of ash a second round everyone inside, at first and at last (looks). |
| `CERTAIN_DEATH_AFTER_SECONDS` | 10 | Seconds without landing a blow until it is ready. |
| `CERTAIN_DEATH_REACH`, `CERTAIN_DEATH_ANGLE` | 6, 30 | A swing at the air finds a foe this near, so many degrees from where you look. |
| `CERTAIN_DEATH_CAST_TICKS` | 40 | What an ability does counts as a blow for so long after the cast. |
| `CERTAIN_DEATH_BOSS_EVERY_SECONDS` | 60 | The same boss is touched once in so long. |

### Part 9: looks and sounds

No balance numbers.

### Part 10: downsides and unsealed prices

| Number | Value | What it does |
|---|---|---|
| `NO_HEALING_RANGE` | 16 | No natural healing while an enemy is this near. |
| `SLOW_START_LESS`, `SLOW_START_SECONDS` | 0.3, 10 | So much less damage in the first seconds of a fight (plan). |
| `AGING_PER_MINUTE` | 1 | Rot for each minute of fighting (plan). |
| `AGING_PER_HOUR` | 5 | Rot at each new Hour, unsealed. |
| `AGING_STOPS_AT` | 70 | Rot from the downsides goes no further. |
| `FOOD_ROTS_SECONDS` | 60 | Seconds between one piece of food rotting and the next. |
| `GEAR_WEARS_MORE` | 1 | What a fight wears off your gear it wears off this many times more. |
| `LOST_PER_SAVE`, `LOST_LEAVES` | 2, 10 | Max health lost for each save, and the least that is left. |
| `GOLDEN_APPLE_SHARE` | 0.5 | What a golden apple still heals, unsealed. |
| `GOLDEN_APPLE_SECONDS`, `ENCHANTED_APPLE_SECONDS` | 5, 20 | How long the healing of each lasts. |
