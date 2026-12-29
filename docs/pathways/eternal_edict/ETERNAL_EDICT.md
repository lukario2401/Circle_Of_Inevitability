# Eternal Edict

The Eternal Edict pathway of the Goddess of Fate (Lord of the Mysteries), named after its Sequence 0: Dreamless 9,
Musician 8, Fate Pryer 7, Mute 6, Deceased 5, Fatebender 4, Fate's Attendant 3, Web Weaver 2, Blade of Fate 1, Eternal
Edict 0. It fights in three steps: **gather** threads of a creature's fate, **weave** with them, **judge** by cutting them.

She is three women in plain white, side by side. The left one has no eyes and weaves at an illusory loom. The middle one has no
arms and gathers the river of fate. The right one has no head and holds a silver-black knife.

## Controls

Every key is a wheel: sneak + key chooses, the key alone fires the last pick. No cooldowns: spirituality, the threads you
hold and the Vow of Silence are the limits. Damage grows 15% for each Sequence past the one an ability unlocks at
(`EternalEdict.growth`) and 10% for each thread you hold of the target (`EternalEdict.grip`). What an entry does is its
`.description(...)` in `EternalEdict.java`; its numbers are the constants at the top of its class.

| Key | Wheel | From | Class |
| --- | --- | --- | --- |
| 1 | Fate Sensation | 9 | `EternalEdictSensation` |
| 2 | Fate Symphony | 8 | `EternalEdictSymphony` |
| 3 | Fate Prying | 7 | `EternalEdictPrying` |
| 4 | Words of Fate | 6 | `EternalEdictWords` |
| 5 | False Death | 5 | `EternalEdictDeath` |
| 6 | Fatebending | 4 | `EternalEdictBending`, `EternalEdictForm` (Mythical Form), `DestinyThread` (item) |
| 7 | Weave, Judge, Gather (9 entries, so it opens as a list) | 3 | `EternalEdictLoom`, `EternalEdictPast`, `EternalEdictBlade`, `EternalEdictJudgement` |

`/sequence guide` shows all of it in the game (`EternalEdictGuide`).

## How it works

- **Threads** (`status/FateThreads`): most abilities gather one or two threads of whoever they touch. You can hold 3 of one
  creature at Sequence 9 and 8, 5 from 7, 7 from 4 and 9 from 1. One frays 20 seconds after the last was gathered, sooner
  from a creature of a stronger Sequence. The count shows when you look at the creature. Read Ahead uses them one by one;
  the great cuts of key 7 use them all. A restart lets go of everything.
- **Latent fates** (`combat/LatentFates`): the music invents nothing. It makes what already waits in a creature happen: a wound
  opens (below 70% health), fire comes back, ill luck strikes, an angry or strained mind breaks, a grip loosens, sickness spreads,
  fear, a fall, and silence when nothing else waits. So prepare an enemy first, then play.
- **The performance** (`combat/Performance`): movements at 1, 3 and 5 seconds, the crescendo at 7. You walk while you play, 35%
  slower. One blow for a fifth of your health breaks it off. Picked again after a movement it ends on a last chord, half a
  crescendo. A prepared score opens it with a full crescendo.
- **The Vow of Silence** (`EternalEdictWords`): after each Word you keep silent for 30 seconds (20 at Sequence 4, 10 at 3 and 2,
  none from 1). None of your threads fray while the vow holds. Another Word breaks it: the first press only warns, a second
  within 3 seconds speaks, for twice the cost and 15% of your health (never the last heart). At Sequence 0 a Word against an enemy
  is said to every enemy within 32 blocks.
- **The false body** (`combat/FalseBody`): looks like you, armour and all, and nothing on it becomes an item. Whatever hunted
  you hunts it. Your harmful effects, ill luck, marks, curses and bonds of pain fall onto it. A mob that destroys it forgets
  you for 30 seconds; a player who does cannot pick you as a target for as long, unless you strike them.
- **Prepared Death** is asked after every ward against death you wear, so a totem or You Will Live is used first. A Decree
  against cheating death voids it.
- **Declared Dead** (`status/DeclaredDead`): nothing heals it or helps it, its servants stand down, its blows are 30% weaker.
- **Bent fate** (`status/BentFate`): wrong is 30% of its blows missing, shots that curve away, no critical hits, stumbling, and
  3 levels of Misfortune. Right is 25% of the blows at you missing, one in four of yours landing 25% harder, shots that curve
  in, soft falls, and a little Fortune. A cleanse ends the first.
- **Weaves** (`combat/FateWeave`): "when X happens to this one, then Y". A weave waits in its target until its When comes
  true, and then the Then happens by itself, wherever you are. The Loom shows both halves, the sentence they make, the price and
  what you hold already. The small x beside a weave unpicks it.
- **The Goddess of Fate** is a deity of the Ritual Table (`ritual_deity/the_goddess_of_fate.json`): the Weaver of All Fates, the
  Symbol of Ultimate Judgement, the Eternal Goddess of the Future. She likes string and iron swords. From Sequence 3 the pathway
  hears prayers to her from up to 256 blocks. One of
  them can answer each prayer: it costs 1500 spirituality, gives good fortune and a minute of Luck and Regeneration, and takes 5
  levels.

## Abilities

Costs are spirituality. "Damage" is before growth and threads. Holds, stuns and curses are shorter on bosses and players.

### 1 Fate Sensation

| Ability | Seq | Cost | Numbers |
| --- | --- | --- | --- |
| Feel the Flow | 9 | 30 | Every life within 24 blocks (4 more for each Sequence, 40 at most) shows for 10 s, and who hunts you. 1 thread of whoever you look at |
| Pluck a Thread | 9 | 30 | Reach 16 (2 more for each Sequence). 3 damage, interrupts, 1 thread |
| Follow the Thread | 9 | 30 | A line only you see leads to a creature you hold threads of, your hunter, your bed or your last death, for 60 s |
| Feel the Change | 9 | 45 | For 8 s you step out of the next blow (2 from Sequence 7, 3 from 4) and gather a thread of the striker. Not while rooted |

### 2 Fate Symphony

| Ability | Seq | Cost | Numbers |
| --- | --- | --- | --- |
| Fate Symphony | 8 | 150 | 16 blocks. Each movement: 3 damage, 1 latent fate. Crescendo: 8 damage, up to 4 fates, 1 thread each |
| A Phrase for One | 8 | 60 | Reach 20. 6 damage, 2 latent fates, 1 thread |
| Gentle Movement | 8 | 90 | You and friends within 12: heals 5, good effects last twice as long (10 minutes at most, each once), good luck |
| Prepare a Score | 8 | 100 | 3 s standing still. Hold 1, 2 from Sequence 6, 3 from 4. Kept through death |
| Close Your Eyes | 8 | free | You see nothing but the outlines of everything alive within 32 blocks. No blindness; music 30% stronger |

### 3 Fate Prying

| Ability | Seq | Cost | Numbers |
| --- | --- | --- | --- |
| Pry Into Fate | 7 | 200 | 20 s, 32 blocks: red hunts, gold belongs to, white kin, violet a death between them, silver tied by soul. 1 thread of up to 5 enemies in view |
| Read One Thread | 7 | 180 | Reach 32. What it wants, why, where from, what next. 2 threads |
| Read Ahead | 7 | 450 | 10 s: a blow from someone you hold a thread of uses it up and misses. From Sequence 4 it lands on the nearest other enemy within 8 blocks of the striker, or on the striker at half strength |
| Foretell | 7 | 300 | Reach 32. Say strike, run, use a power, or bleed. Right within 10 s: 14 damage, held 2 s, 2 threads |

### 4 Words of Fate

| Ability | Seq | Cost | Numbers |
| --- | --- | --- | --- |
| It Cannot Be Avoided | 6 | 1300 | Reach 24. 10 damage and 15% of all it ever suffered (40 more at most), past armour, shields and dodges. Held 2 s, afraid 6 s |
| You Will Fall Here | 6 | 1200 | Reach 24. 20 s: 25% more damage taken, 3% for each thread, dragged back past 12 blocks. Half the price returns if it falls there |
| You Will Not Reach Me | 6 | 1000 | Reach 32. 10 s: it cannot come within 5 blocks, its blows and shots fall short. Its spells still land |
| You Will Live | 6 | 1500 | Reach 24, or yourself. 20 s: a deadly blow leaves one heart, then 2 s of safety |

### 5 False Death

| Ability | Seq | Cost | Numbers |
| --- | --- | --- | --- |
| False Death | 5 | 3500 | The body lies 60 s or takes 40 damage, and draws hunters from 32 blocks. You are unseen and quick for 10 s or until you strike |
| Prepared Death | 5 | 4000 | 5 minutes: the killing blow kills a false you. You stand up to 10 blocks away with a third of your health, unseen 6 s |
| Rise Again | 5 | 500 | Back into your body from up to 64 blocks. 20 damage and 5 s of fear within 6 blocks; you are cleansed |
| Declared Dead | 5 | 3000 | Reach 24. 15 s, half as long on a boss |

### 6 Fatebending

| Ability | Seq | Cost | Numbers |
| --- | --- | --- | --- |
| Bend Fate | 4 | 5000 | Reach 32, 20 s. An enemy: all goes wrong. A friend, or you: all goes right |
| Tie Fates | 4 | 6000 | Reach 32, 15 s. It and up to 4 others within 12 blocks share half of what any suffers; or it bears 40% of what is done to you |
| Fated Meeting | 4 | 4000 | Someone you look at or hold a thread of, anywhere in this world: it comes, you go, or it meets another |
| Mythical Form | 4 | 8000 | See below |
| Destiny Thread | 3 | 10000 | Reach 32. An item: whoever holds it knows where the creature is, how it fares and what it does. Use it to follow. It snaps when the creature dies |

### 7 Weave, Judge, Gather

| Ability | Seq | Cost | Numbers |
| --- | --- | --- | --- |
| The Loom | 3 | 20,000 to 45,000 | See below |
| The Web | 3 | 25,000 | Every enemy within 24, 32, 48 or 64 blocks (Sequence 3 to 0), 40 at most, for 30 s. The next weave on one of them is laid on all, for 1.5 times its price, and counts as one |
| Woven Past | 2 | 28,000 | Reach 32. One false memory for each creature, see below |
| A New Fate | 2 | 26,000 | You, or a friend within 32. One of three futures, 3 minutes, see below |
| The Blade of Fate | 1 | 35,000 | 60 s in the hand. Each blow: 25 more damage, half of the blow past armour, one ward or blessing cut, 1 thread. Ends what is left below 10% (bosses 4%) |
| Sever | 1 | 40,000 | Reach 32. Uses every thread, see below |
| Final Judgement | 0 | 70,000 | Up to 24 enemies within 64 blocks you hold threads of: 120 damage and 40 for each thread, all used up. With a full hold, whoever is below a third of its health ends (bosses 10%) |
| The River of Fate | 0 | 60,000 | 48 blocks, 30 s. Friends and you heal 4 a second and are saved from death once in 3 s each. Enemies give up a thread every 2 s and drift where you look |
| The Eternal Edict | 0 | 78,000 | One creature you hold a thread of, anywhere in this world. After 30 s its named end comes. Your death, or picking it again, undoes it |

#### The Loom

| Sequence | Weaves held | Comes true | Waits |
| --- | --- | --- | --- |
| 3 | 3 | once | 2 minutes |
| 2 | 5 | twice | 3 minutes |
| 1 | 7 | 3 times | 4 minutes |
| 0 | 9 | as often as it happens | 5 minutes |

- For the enemy or friend you look at (32 blocks), yourself, one of the web, or anyone you hold threads of. Each thread makes
  it 10% stronger and longer.
- **When**: it strikes me, strikes anyone, uses a power, falls below half health, runs, is healed, leaves the ground, stands still
  for 3 s, something dies near it, it kills, it looks at me, ten seconds pass, night falls, it steps into the sun, it touches water.
  A rare When takes up to 30% off the price.
- **Then, for an enemy**: the sky falls on it (39,000: 120 damage a second later where it stood), the ground takes it (34,000),
  its weapon slips (24,000), its blow turns back (36,000), its power fails (32,000), it sleeps (32,000), its worst fear comes
  (26,000), a wound opens (34,000), its allies turn on it (30,000), it is brought to me (26,000), its heart stops (45,000, from
  Sequence 2).
- **Then, for a friend or yourself**: healed (30,000), does not die (38,000), steps away (22,000), good luck (24,000), a shield
  (30,000), whoever did it stumbles (26,000).
- At Sequence 3 a weave of 35,000 or more is too great: 15% of your health is gone for a minute.

#### Woven Past

Lasts 60 s ("never learnt" and "lost someone": 15 s), 15% longer for each Sequence past 2 and 10% for each thread, shorter on
bosses and players.

| For an enemy | What it does |
| --- | --- |
| It was wounded long ago | A quarter less health, now and at most (bosses 15%) |
| It never learnt its powers | No powers |
| It always feared you | Flees for 10 s; its blows on you are 40% weaker |
| It lost someone dear | Half its blows miss, its mind strains, nothing heals it |
| You were friends | It fights at your side. A boss or player only cannot hurt you, until you strike it |

| For you or a friend | What it does |
| --- | --- |
| Rested well | Half of all health back, cleansed, 20% faster |
| Trained for this | 30% more damage |
| Has survived worse | 30% less damage taken |

#### A New Fate

Three of twelve are drawn; closing the list costs nothing and does not shuffle them.

| Fate | Gift | Price |
| --- | --- | --- |
| The Duelist | 40% more damage against a single enemy | 25% less against three or more |
| The Hermit | Alone: 3 health a second, 25% less damage taken | With a friend near: 30% less damage |
| The Martyr | Friends within 16 blocks take 40% less | Half of that hurts you |
| The Gambler | Half your blows do double | The rest do half; every fourth on you does double |
| The Giant | Half again as big, 40% more health, 25% more damage | 25% slower |
| The Ghost | 40% of blows pass through you | 30% less health |
| The Hunter | 30% faster, sees enemies through walls, 25% more damage to the hurt | 20% more damage taken |
| The King | Friends near do 25% more, and you take 25% less with one near | Every enemy comes for you |
| The Beggar | Blows heal you and take a blessing | 25% less damage |
| The Storm | Lightning for 50 every 4 s | 4 health for each bolt |
| The Mountain | Half damage taken, nothing pushes you | 40% slower, no jumping |
| The Moon | At night 40% more damage and 3 health a second | In the sun 20% less damage, 25% more taken |

The Fate Spindle's New Fate draws from the same twelve, for 2 minutes (`EternalEdictBorrowed`). Of two new fates the later one counts.

#### Sever

| Cut | What it does |
| --- | --- |
| Its Future | It forgets whom it hunted, what it prepared is gone, no powers for 1 s and 0.5 s for each thread |
| Its Power | 30 s: one Sequence lower for each 3 threads, blows 5% weaker for each thread |
| Its Fortune | Every blessing, ward and all luck gone; a level of Misfortune for each thread |
| Its Bonds | Links and pacts cut, summons gone; for 20 s its servants leave it and nobody can help it |
| Its Life | 60 damage and 25 for each thread that nothing softens. Ends what is left below 10% and 2% for each thread (bosses 4%) |

#### The ends of the Eternal Edict

It dies (a boss loses 35% of its health; a player can still be saved by what saves from death), it sleeps for a minute, it leaves
the world for a minute, it serves you for 3 minutes (a player cannot harm you for one), or it is forgiven: healed, cleansed, and
at peace with you for a day.

The Fate Spindle's Last Edict is the same edict spoken by the spindle (`EternalEdictVoice`: its own price, times and boss share). A
creature whose end it has named can't be named by The Eternal Edict, and the other way round.

## The Mythical Form (key 6)

Your own body is hidden and the women in white stand in its place. Every other ability still works.

| Sequence | Who | Lasts | Damage cut | Also |
| --- | --- | --- | --- | --- |
| 4 | the weaver, blurred | 30 s | 25% | Every 2 s a thread of each enemy within 16 blocks; enemies who stare at you gain Madness. Long steps, soft falls. Leaves 8 corruption |
| 3 | and the gatherer | 45 s | 30% | A tenth of all harm done within 16 blocks heals you. No corruption |
| 2 | and the judge | 60 s | 35% | Your blows do 35% more and end what is left below 8% of its health (bosses 3%). Slow flight |
| 1 | all three, clear | until you end it | 40% | |
| 0 | the Goddess, towering | until you end it | 40% | 1.6 times as large, 1.5 blocks more reach |

## Passives

| Sequence | Passive | What it does |
| --- | --- | --- |
| 9 | Dreamless | No power of sleep or dreams takes you, phantoms leave you alone, a little Luck. The threads you hold show |
| 8 | Hears what hides | Hidden and invisible creatures within 12 blocks are outlined |
| 7 | Danger Premonition | A thread twitches about a second before a blow, shot or blast lands. Speed I |
| 6 | Mute | Sculk and wardens do not hear your steps, swings and shots. Breaking blocks is still heard |
| 5 | Deceased | The undead leave you alone until you strike one. No need for air; poison, wither and hunger do not take. A search from beyond 32 blocks finds a dead man |
| 4 | Partial Godhood | 4 more hearts and 2 for each Sequence past 4, Resistance I, half of any Misfortune; holds, fear and faltering last half as long |
| 3 | Prayers | You hear prayers to the Goddess of Fate from 256 blocks and can answer them. Regeneration I |
| 2 | Eyeless | Nothing blinds you, Night Vision, and everything alive within 48 blocks that your eyes would miss shows through walls |
| 1 | Severing Blows | A fifth of a plain blow goes past armour, what is left below 5% ends (bosses 2%), a thread once a second. Strength II |
| 0 | Eternal Life | Killed, you step out of the river after 5 s with half your health, if 4 others live within 64 blocks. Again within ten minutes: 10 s and 8 lives, 20 s and 16, 40 s and 32. Resistance II |

They are in `EternalEdictPassives`, given out by `SequencePassives`; Eternal Life is in `EternalEdictJudgement`.
Dreamless, Mute, Severing Blows and most of Deceased hold for Beyonder mobs
of the pathway too.

## Beyonder mobs

`EternalEdictMobs` (keys 1 to 4) and `EternalEdictHigherMobs` (5 to 7). A mob gathers threads of its target as a player does. Each
ability says or shows what is coming, and each has an answer.

| Key | Normal | Sneak |
| --- | --- | --- |
| 1 | Pluck a Thread 9 | Feel the Change 9: steps out of the next blow |
| 2 | A Phrase for One 8 | Fate Symphony 8: one heavy blow breaks it off |
| 3 | Foretell 7: "You will strike." Do not, for 5 s | Read Ahead 7: your blows use up its threads |
| 4 | It Cannot Be Avoided 6: counts missing health only | You Will Not Reach Me 6: use spells, or wait |
| 5 | Declared Dead 5: 8 s without healing | False Death 5: lies dead for 3 s, then rises behind you. Hit the body and it is caught out |
| 6 | Bend Fate 4, Fated Meeting 4: from afar it is suddenly before you | Tie Fates 4: you bear a third of what you do to it, until a blow that nothing stops (an execution, Final Judgement) cuts the tie. Mythical Form 4: 20 s |
| 7 | Sever 1: with 3 threads or more, cuts fortune, power or life. Final Judgement 0: 2 s of dark, then the blade | When You Strike Me 3: the sky falls where you stood, so step aside. You Always Feared Me 2 |

What has no hand-made version gets a short one from `MobAutoKit`. Bosses of Sequence 0 and 1 drop the
pathway's Uniqueness, [The Fate Spindle](../../SEALED_ARTIFACTS.md#the-fate-spindle-uniqueness).

## Looks and sounds

Moonlit silver, river blue, near-black, white linen and violin wood; muted red only for a cut. Ability classes never spawn
particles themselves: they call `EternalEdictFx` (keys 1 to 4), `EternalEdictFxHigher` (5 and 6) and `EternalEdictFxHighest` (7).
Models, pictures, icons and sounds are made by scripts in `tools/model_gen/blade_of_fate/` (Pillow, numpy, and ffmpeg for the sounds):

```
python3 tools/model_gen/blade_of_fate/generate.py src/main/resources/assets/circle_of_inevitability
python3 tools/model_gen/blade_of_fate/generate.py <assets> --only icons,sounds      just those parts
python3 tools/model_gen/blade_of_fate/generate.py <assets> --preview /tmp/bof       also icon contact sheets
```

## Adding things later

| To add | Where |
| --- | --- |
| An ability | its cast in the key's class, one `.entry(...)` and `.description(...)` in `EternalEdict`, its icon, one line in `EternalEdictGuide.details` |
| Somewhere a thread can lead | `EternalEdictSensation.addLead(...)` |
| Something that can wait in a creature | `LatentFates.add(...)` |
| A kind of thread Pry Into Fate shows | `EternalEdictPrying.addRelation(...)` |
| A guess of Foretell | `EternalEdictPrying.addGuess(...)` |
| How many threads someone can hold, who has none | `FateThreads.addCapRule`, `FateThreads.addImmunity` |
| A sense, sight or meeting of something else (The Fate Spindle) that must not double the pathway's own | `EternalEdictPassives.hasPremonition`, `hasFelt`, `toldOf`; `EternalEdictPrying.isPrying`, `isReadingAhead`; `EternalEdictSensation.avoidable`; `EternalEdictBending.canBeBrought`, `bring` |
| A When or a Then on the Loom | one line in `FateWeave` (`addWhen`, `addThen`), and its picture |
| A false past, a new fate | one `past(...)` or `fate(...)` in `EternalEdictPast`, and its picture |
| A wound in someone's past from outside the pathway | `EternalEdictPast.scar(weaver, target, share, ticks, onEnd)`, `canScar`, `isScarred`, `unscar` (The Fate Spindle's Scar the Past). It is a false memory like the others, so one at a time, but on no list |
| A mob ability | `EternalEdictMobs` or `EternalEdictHigherMobs` |
| A sound | one line in `sounds.py` and its name in `ModSounds.BLADE_OF_FATE`, then `EternalEdictFx.play(sl, at, "name", volume, pitch)` |

The helpers made for this pathway are described in [SPELL_KIT.md](../../SPELL_KIT.md), "Threads of fate and music".

Tests: `./gradlew runGameTestServer -PeternalEdictTests`.
