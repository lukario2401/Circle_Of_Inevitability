# The Fate Spindle: every number

Every number of The Fate Spindle is in one class,
`item/artifacts/uniqueness/fate_spindle/SpindleTuning.java`. Change a number there: every part reads the fields live, so a change takes
effect at once, also while the game runs. A few are the exception, because they are handed over once at the start: the waits of the
abilities on R (every `..._EVERY_SECONDS` and `..._COOLDOWN` of parts 2, 3, 7 and 8, but not the ones of The Fork and The Last Edict), the three distances of
Fated Meeting, and `COLLECTS_WARNS_AT`. A change of those needs a restart. The two thread caps (5 and 9) are in `SpindleThreads`.

This page lists them all and what each does. The rules themselves are in [SEALED_ARTIFACTS.md](SEALED_ARTIFACTS.md#the-fate-spindle-uniqueness) and the
part pages: [threads and sight](FATE_SPINDLE_SIGHT.md), [the Turning](FATE_SPINDLE_TURNING.md), [escaping death](FATE_SPINDLE_SAVES.md),
[music and bending](FATE_SPINDLE_MUSIC.md), [the Edicts](FATE_SPINDLE_EDICTS.md), [looks and sounds](FATE_SPINDLE_LOOKS.md).

What the futures of New Fate do, the fates that wait in a creature, what a sewn weave does before its strength and how a thread frays are the
Eternal Edict Pathway's own numbers (`EternalEdictPast`, `LatentFates`, `FateWeave`, `FateThreads`): a change there changes the Pathway too.

Numbers marked **(plan)** are those of the sealed proposal and of the unsealed design. All others were chosen by the parts.

Run the tests with `-PonlyTests=fate_spindle_*`. Most read the numbers from the tuning class, so they keep passing after a change.
`fate_spindle_across_tuning_sane` and `fate_spindle_across_bosses_sane` check that the numbers still fit each other: if one fails after a change, the change broke the balance below, not the
code.

## How it adds up

Worked out from the code, not measured in the game. Three bearers: one without a Pathway, an Eternal Edict player of Sequence 5 (everything 1.5x) and one of
Sequence 1 (1.5x, Strength II of their own). They strike with a good sword, 11 damage a second, 20 at Sequence 1. "Chained" means the best order there
is, a new press every 1.25 s and never a mistake: nobody plays like that, so it is the least time a foe can take, not the usual one. At one press every 3 s it takes
about a quarter longer.

### Against ordinary foes

A fate of Fate Weaving (90 to 120) and the Blade of Fate (80) each kill anything of 80 health or less, so a zombie falls to one press and to three blows of the
sword alike. What the open eye is made for is the pack: a Web, and one fate woven into all six, ends six zombies for 8.5 health and 38 debt. Sealed a fate
is woven into one alone, and a Web only makes each blow count for more. A Husk of Sequence 5 (80 health) resists a bearer without a Pathway: 40% gets
through, and it takes about 5 s.

### Against a boss, everything chained

| Boss | Bearer | The sword alone | Sealed | Unsealed | What the unsealed chain costs |
|---|---|---|---|---|---|
| Wither (300) | no Pathway | 27 s | 16 s | 13 s | 32 health, 84 debt, 4 torn |
| | Sequence 5 | 27 s | 16 s | 11 s | 32, 84, 4 |
| | Sequence 1 | 15 s | 12 s | 10 s | 22, 60, 3 |
| Warden (500) | no Pathway | 45 s | 20 s | 17 s | 40, 96, 5 |
| | Sequence 5 | 45 s | 20 s | 15 s | 40, 96, 5 |
| | Sequence 1 | 25 s | 16 s | 12 s | 32, 84, 4 |
| Boss of Sequence 1 (800) | no Pathway | 73 s | 29 s | 25 s | 62, 140, 8 |
| | Sequence 5 | 73 s | 27 s | 25 s | 56, 120, 7 |
| | Sequence 1 | 40 s | 20 s | 15 s | 40, 96, 5 |
| Boss of Sequence 0 (1350) | no Pathway | 123 s | 49 s | 36 s | 70, 152, 9 |
| | Sequence 5 | 123 s | 37 s | 31 s | 64, 132, 8 |
| | Sequence 1 | 68 s | 27 s | 21 s | 48, 108, 6 |

The health is what the powers cost with the Wither they leave; the Gatherer's river gives back 20 to 27 of it on the way. So someone with ten hearts can't
pay for the longer chains without golden apples, and what the boss does to them comes on top. "Torn" are half hearts of max health. The debt is
full at 100: the longer chains end with Fate on its way, and only the boss's death (60) turns it back.

**Where it comes from.** A Sequence 1 player against a boss of Sequence 1, 15 s: sword 37%, Grand Symphony 15%, Fatebender 13%, Fate Weaving 13%, the scar 12%, the
Blade 11%. The first round of everything together is worth about two thirds of any boss; after that it goes about half as fast, because every power that takes a
share has a wait:

| Power | Of a boss's health, at most | How often | In a minute |
|---|---|---|---|
| Scar the Past | 12% (plan) | 60 s | 12% |
| Blade of Fate | 12% (plan) | 25 s | 29% |
| The Judge's stroke (an edict broken three times) | 12%, then 2% each for 20 s | 20 s | 36% |
| Fatebender | 15% (plan), if you are worse off than it is | 45 s | 20% |
| Fate Symphony | 8% (and two phrases) | 15 s, and 3 s to play | 27% |
| Fate Weaving | 8% a fate | 5 s, for 6 health and 12 debt each | what you can pay for: about 25% |
| A stitch of the Weaver | 4% a weave | five of them, then the Judge leads | |
| Tied to the next death | 12%, and no more than the dead one had | 20 s, and somebody has to die | |
| Grand Symphony | no share: 55 damage in all, 157 at the very most | 72 s | 7 to 30% |
| An Edict it breaks | no share: 10 damage at most (15 with the Pathway), by "be wounded" | 4 s for each law, if it does what the law is about | for 800 health 19 to 28% each |
| The Last Edict | 30% (plan) | 10 min, and 30 s after you name it | |

The table above is without Edicts: three laws that hurt whoever strikes, spoken before the fight or between two powers, take one to four seconds off each of its times for 48
debt. A law is worth more for what it keeps a foe from.

None of these kills a boss outright. What a fate, a chord, a stitch or your sword does when it is nearly dead may, and so does the Judge's hand below 4%.

### Beside the other Uniquenesses

| | A boss, share of its health | Your own blows | What keeps you alive |
|---|---|---|---|
| The Red Priest | 8% every 5 s and 12% every 8 s, both doubled by its 2x: about 6% a second | 2x | 90% less damage, each kill heals |
| The Death Lantern | what its servant casts | 1.75x | 80% less damage, a save every 2 min |
| The Hanged Man | the powers of its souls | 1.5x | 50% less damage, each kill heals, souls stand guard |
| The Last Hourglass | about 1% a second once it is full of Rot, 23% a minute from Certain Death | none | big hits wait 3 s, Sand Selves |
| **The Fate Spindle** | 4% a second in the first 15 s, then about 2% | none | Read Ahead, the river, two or three saves |

So with every press right the spindle brings a boss down in about twice the time the Red Priest needs, and well before the hourglass. It
makes nobody tougher and no blow of the sword harder. It is the most work of all of them, and the only one that is paid for power by power.

### How a bearer stays alive

| | |
|---|---|
| Killing blows answered | The first time up to three in a row (The Fork if a moment is marked, Prepared Death, Eternal Life), then in each 5 minutes the first two again and in each 20 the third. Sealed only Eternal Life. One blow spends one |
| Read Ahead | One blow in 3 s from whoever you hold a thread of. Against one foe that strikes once a second a third of its blows, against an archer half, against a pack little |
| The river | 1.5 health a second (Sequence 5 and 1: 2.25, up to 3.9 in the fifth round), only while the Gatherer leads: 18 s against one foe, 4 s against five. About 25 health in a boss fight |
| Fatebender | From nearly dead to nearly whole every 45 s, if a healthy ordinary mob is near. From a boss only 15% |
| False Death | 15 s in which nobody hunts you, once a minute |
| "When I strike, I shall be healed" | 6 health every 2 s, 9 with the Pathway: 3 to 4.5 a second while you fight, for 16 debt a minute. More laws that heal do not add up |
| "Whoever of my enemies strikes shall not strike again" | One blow in 10 s from each ordinary foe, 7 s for a player. A boss is kept from it for 5 s (7.5 with the Pathway) of every 12, about half of its blows |

There is no armour in it and no healing by kills. The Edicts are what keeps an open spindle alive against a pack: each of the two above needs one of the three places and a new
minute every minute. What a bearer has to fear is the small and the many: arrows, fire, a pack you hold no threads of.

### What it costs

| | Sealed | Unsealed |
|---|---|---|
| A fate woven into a zombie | 3 health, 2 by the Wither, 6 debt | the same, 12 debt, half a heart of max health |
| ...into a boss | 6 and 2, 6 debt | the same, 12 debt, half a heart |
| An Edict | not to be had | 16 debt, no health. Breaking your own: its answer, and 15% of your health |
| Debt in a minute of hard fighting (a price every 6 to 8 s) | 50 to 75 | 130 to 180 |
| What kills pay back | up to 20 a minute from plain enemies, 30 to 60 for a Beyonder of your own Sequence or stronger, 60 for a boss | |
| Full after | about 1.5 to 2 minutes | 35 to 50 s |
| Then Fate collects | after 60 s, or 40 s if you go on asking | after 60 s, or 25 to 30 s if you go on |
| So it takes 60% of your health, for whoever never stops and kills nothing strong | every 1.5 to 2 minutes | every 45 to 60 s |
| A Fated Hunter | never | every 3 to 6 minutes while you owe 50 or more, on average one in 4.5. Its death pays 35 |

One boss fight fills the debt about once and the boss's death empties most of it: that is the rhythm it is made for. Whoever weaves at everything unsealed
pays 12 of 20 health a minute, half a heart of max health with every price, down to 5 hearts, and has to put the spindle away and sleep.

**The Fated Hunter** has 40 health for a bearer without a Pathway (Sequence 9, an iron sword), 100 at Sequence 5 and 145 for Sequence 2 and stronger. One fate or
two blades end it; it comes alone, never in the first minute of a boss, and leaves nothing to farm.

**Is there a way round the debt?** Each of these was tried on paper:

| | |
|---|---|
| Sealing it first | Only 30 s after a fight, and a sealed spindle still pays |
| Casting with a full debt, which can't grow any more | Each point beyond full brings Fate half a second nearer: ten fates unsealed use up the whole minute |
| Taking the spindle in hand only for the press, so that the clock stands still | The same: the clock starts and shortens with the press |
| Stashing it, logging out, picking up another | The debt is yours, not the spindle's. It never fades, and the clock keeps its place |
| Killing one zombie whenever the clock runs | It only stands still until the debt is full again. It is gone when you owe less than 75 |
| A mob farm | Plain enemies pay 20 a minute, all together. The one in twenty that is a Beyonder pays its own |
| Dying | Half of it is left, and everything else a death costs |
| Sleeping | 50 a night, without the spindle: that is meant |
| The Fork | Gives back the health a power cost within the same 10 s, once a minute. Not the debt, not the torn hearts |

**Is it worth opening the eye?** Against one weak foe no: everything costs twice as much. Against a pack, and against any boss from half its health on, yes.

## Held or carried

Held in either hand it acts in full (`AWAKE_POWER` 1); anywhere else on you it sleeps (`CARRIED_POWER` 0.5), and R does not reach it. For an Eternal Edict player
both are 1.5 times as much (`OWN_POWER`), but the prices are not. `FateSpindle.power(player)` says which.

| Carried | |
|---|---|
| Half as strong | what a Web hands on, what a Tangle does, the bonus on a scarred back, the river's healing and drift, new stitches, Prepared Death and Eternal Life (the health you come back with) |
| Half as many | threads (3 and 5) |
| Half as far, or as long before | Danger Premonition, Fate Sensation |
| Half as often | a thread from the river, a stitch, Read Ahead |
| As ever | who leads and what her work is, the waits, what was woven or named already |
| Not at all | R, the Judge's blade, Fated Meeting, both Symphonies (they end) |
| The prices | half: health, torn hearts, debt. Darkness and hunter come half as often, the clock stands still, Eyeless begins at 32 blocks. You still can't sleep |

## The balance pass (part 10, 2026-12-25)

| Number | Was | Now | Why |
|---|---|---|---|
| `FATE_BOSS_SHARE` | (none) | 0.08 | A fate is up to 3.7 times as strong with the Pathway, a plain foe and nine threads: 444 damage every 5 s for 6 health. Two of them killed a Warden, five a boss of Sequence 0, while the Blade of Fate may take 12% every 25 s. Now 8% each, as the Symphony, the fire in all its seconds |
| `SEWN_BOSS_SHARE` | (none) | 0.04 | The same for the Weaver's stitches, which cost nothing: one falling sky was 36% of a Warden |
| `COLLECTS_HURRIED` | (none: what was added to a full debt was lost) | 0.5 | With a full debt every power was free, for as long as the clock stood still: see above |
| `COLLECTS_FORGOTTEN` | (none: any payment at all stopped the clock, and the next one was whole) | 0.75 | One zombie a minute (3 debt) held Fate off for ever. Now a little blood stops the clock where it stands, and only a debt under 75 ends it: one strong kill, or more than a minute of plain ones |
| `KILL_PAYS_PLAIN_MINUTE` | (none) | 20 | A spawner paid 75 a minute, more than most can owe sealed |
| `EDICT_HEAL_EVERY` | (none: each law had a pause of its own) | 40 (2 s) | Three laws, "when I strike", "when I jump" and "when I run I shall be healed", gave 9 health a second, 13.5 with the Pathway: nothing but one huge blow ends such a bearer, and what Fate collects was back in two seconds. Now laws heal one creature every 2 s together |
| `EDICT_HOLDS_BOSS_EVERY` | (none) | 240 (12 s) | A ban holds a boss for 5 to 7.5 s and it broke the law again with its next blow: one blow in 5 s, for ever, and silence beside it. Now 12 s pass between two holds. Everyone else is held as the plan has it |

And without a number: a Web and a scar work at half while the spindle is only carried, and while Eternal Life has you out of the world the river stands
still, your laws answer nothing (their minute goes on) and none can be spoken, no hunter comes, your darkness and Fate's clock wait, and the hunter that saw you die is gone.

Everything else was checked and left as the parts chose it.

## Every number, by part

### Part 1: awake or asleep, the seal

| Number | Value | What it does |
|---|---|---|
| `AWAKE_POWER`, `CARRIED_POWER` | 1, 0.5 (plan) | Strength in either hand, and anywhere else on you. |
| `OWN_POWER` | 1.5 (plan) | So many times as much for an Eternal Edict player. |
| `SEAL_CALM_SECONDS` | 30 (plan) | Seconds after the last blow before the eye can be closed again. |

### Part 2: threads and sight

| Number | Value | What it does |
|---|---|---|
| `SpindleThreads.CAP_SEALED`, `CAP_UNSEALED` | 5, 9 (plan) | How many threads of one creature you hold. |
| `PRYING_RANGE`, `PRYING_SECONDS`, `PRYING_EVERY_SECONDS` | 32 (plan), 20, 40 | Fate Prying: how far it sees, how long it lasts, its wait. |
| `PRYING_GATHERS` | 5 | How many enemies in view give up a thread as it begins. |
| `SENSES_RANGE`, `SENSES_EVERY` | 24, 4 | How far Fate Sensation and Danger Premonition look, and every how many ticks. |
| `SENSATION_BIG` | 0.25 | Fate Sensation speaks of a hit that would take this share of the health you have left. |
| `SENSATION_AHEAD`, `SENSATION_SAME`, `SENSATION_ANY` | 20, 60, 15 | So many ticks before it lands; not again of the same one for so long, nor of anyone for so long. |
| `PREMONITION_AHEAD`, `PREMONITION_SHOWN` | 40, 20 | A shot shows this many ticks before it lands, and whatever shows glows for so long. |
| `READ_AHEAD_EVERY`, `READ_AHEAD_THREADS` | 60 (plan), 1 (plan) | Ticks between two blows it reads, and the threads each uses. |
| `MEETING_CLOSE`, `MEETING_FAR`, `MEETING_REACH` | 12, 16, 64 | Whoever was this near and is now this far flees; it is brought back from up to the third. |
| `MEETING_EVERY`, `MEETING_EVERY_PLAYER`, `MEETING_HELD` | 200, 600, 20 | Ticks before the same foe or player is brought again, and how long it is held on arrival. |
| `MEETING_PLAYER` | 0.5 | How likely a player of your own Sequence is brought. |

### Part 3: weaving

| Number | Value | What it does |
|---|---|---|
| `SEWN_MOST`, `SEWN_TICKS`, `SEWN_STRENGTH` | 3 (plan), 400, 0.4 | Sewn weaves: so many in one foe, waiting so long, at this strength (1: as woven on the Loom). |
| `SEWN_BOSS_SHARE` | 0.04 | The most of a boss's health one blow of such a weave takes, and all of its bleeding. |
| `WEAVE_PER_THREAD` | 0.1 | Every weave is this much stronger for each thread held. |
| `WEAVE_GAP_LEAST`, `WEAVE_GAP_MOST` | 0.4, 1.3 | What the Sequence gap can make of a weave, a web and a tangle. |
| `FATE_RANGE`, `FATE_REACH` | 64, 80 | How far you can look, and how far it may be when you have picked. |
| `FATE_STRENGTH`, `FATE_BOSS_SHARE` | 1, 0.08 | How strong a woven fate is, and the most of a boss's health one takes. |
| `FATE_TICKS`, `FATE_SOONEST`, `FATE_LATEST` | 200 (plan), 40, 190 | How long it waits, and the first and last tick at which it comes. |
| `FATE_SKY`, `FATE_SKY_BESIDE`, `FATE_SKY_TICKS` | 120, 60, 20 | The sky: its damage, beside the foe, and the warning in ticks. |
| `FATE_BESIDE` | 3 | How near is beside, in blocks. |
| `FATE_FIRE`, `FATE_FIRE_SECONDS` | 14, 8 | The fire: damage a second, and how long. |
| `FATE_LIGHTNING`, `FATE_LIGHTNING_BESIDE`, `FATE_LIGHTNING_HOLD` | 90, 45, 20 | The lightning: its damage, beside the foe, and the ticks it is held. |
| `FATE_PRICE_WEB` | 1.5 | The price of a fate for a whole web, times that of one. |
| `FATE_COOLDOWN` | 5 | Its wait in seconds. |
| `WEB_MOST`, `WEB_TICKS`, `WEB_RANGE`, `WEB_COOLDOWN` | 6 (plan), 400, 24, 20 | How many hang in a Web, how long, how near you they must be, its wait. |
| `WEB_SHARE`, `WEB_SHARE_UNSEALED`, `WEB_BOSS` | 0.4, 0.55, 0.5 | What each of the others takes of a hit, sealed and unsealed; a boss this much of that. |
| `TANGLE_RANGE`, `TANGLE_REACH`, `TANGLE_NEAR`, `TANGLE_LISTED` | 48, 64, 24, 7 | How far you can look, how far it may be when you have picked, how near it the others are, how many are listed. |
| `TANGLE_TICKS`, `TANGLE_SHARE`, `TANGLE_BOSS`, `TANGLE_MOST` | 400, 1, 0.5, 60 | How long two are tied, what the other suffers of each blow, a boss this much of that, and the most of one. |
| `TANGLE_CAST_DAMAGE`, `TANGLE_CAST_EVERY` | 20, 20 | For each power one of them casts, once in so many ticks. |
| `NEXT_DEATH_TICKS`, `NEXT_DEATH_DELAY`, `NEXT_DEATH_RANGE` | 600, 5, 24 | Tied to the next death: how long, how soon after it the foe pays, how near you it must be. |
| `NEXT_DEATH_HALF` | 0.5 | It dies too if the dead one had this share of its full health. |
| `NEXT_DEATH_BOSS`, `NEXT_DEATH_GREAT` | 0.12, 0.3 | A boss loses this share at most, a player or a stronger Sequence this. |
| `TANGLE_PRICE`, `TANGLE_DEBT`, `TANGLE_COOLDOWN` | 4, 10, 20 | What a knot costs in health and debt, and its wait. |
| `SCAR_RANGE`, `SCAR_TICKS` | 48, 1200 (plan) | How far you can look, and how long the scar lasts. |
| `SCAR_SHARE`, `SCAR_BOSS`, `SCAR_BEHIND` | 0.25, 0.12, 0.5 (plan) | The health that is gone, a boss's, and how much more a hit from behind does. |
| `SCAR_PRICE`, `SCAR_DEBT`, `SCAR_COOLDOWN` | 4, 10, 30 | What it costs in health and debt, and its wait. |

### Part 4: the Turning

| Number | Value | What it does |
|---|---|---|
| `GATHERER_WORK`, `WEAVER_WORK`, `JUDGE_WORK` | 9, 5, 3 (plan) | Threads gathered, weaves come true, judged, until the next one leads. |
| `ROUND_STRONGER`, `ROUNDS_MOST`, `ROUNDS_KEPT_SECONDS` | 0.15, 5 (plan), 30 | What each full round adds to every gift, how many count, and how long they outlast the last blow. |
| `RIVER_RADIUS`, `RIVER_HIGH`, `RIVER_DEEP` | 24 (plan), 12, 8 | How far the river reaches, how far up and down. |
| `RIVER_GATHER_TICKS`, `RIVER_GATHER_LEAST` | 40 (plan), 20 | Ticks between two threads of one foe, divided by the gift, and the least. |
| `RIVER_DRIFT`, `RIVER_DRIFT_BOSS`, `RIVER_DRIFT_MOST` | 0.16, 0.05, 1.8 | Blocks a tick it carries a foe or a boss, and how many times that at most. |
| `RIVER_HEALS` | 1.5 | Health a second for you and each friend. |
| `SEW_CHANCE`, `SEW_CHANCE_MOST` | 0.35 (plan), 0.85 | How likely a blow sews, and the most the gift can make of it. |
| `JUDGE_BOSS_SHARE` | 0.15 (plan) | So much of a boss's health is one judged. |

### Part 5: the Edicts

| Number | Value | What it does |
|---|---|---|
| `EDICT_RANGE`, `EDICT_HEARD` | 48 (plan), 16 | How far round you a law reaches, and how near everybody hears it, whether they see you or not (blocks). |
| `EDICT_LASTS`, `EDICT_MOST`, `EDICT_WAIT` | 1200, 3 (plan), 400 | How long it stands, how many at once (the words of three can hang in the air, no more), and how long between two (ticks). |
| `EDICT_PAUSE`, `EDICT_PAUSE_BOSS` | 40, 80 | One creature breaks one law, or is blessed by it, once in so long; a boss (ticks). |
| `EDICT_REELS` | 10 | For so long after an answer nothing it does is a deed (ticks). |
| `EDICT_BREACHES`, `EDICT_THIRD` | 3 (plan), 2 | The breach that brings the Judge (for one boss once in `STROKE_BOSS_EVERY_SECONDS`), and how much harder the law strikes that time whom she does not come for. |
| `EDICT_OWN_PRICE`, `EDICT_OWN_SHARE` | 0.15 (plan), 0.5 | Your own breach, of max health; and how much of a law's harm lands on your side. |
| `EDICT_EVERYONE`, `EDICT_BOSS` | 1.33 (plan), 0.5 | A law for everyone is so much stronger; harm to a boss. |
| `EDICT_GAP_LEAST`, `EDICT_GAP_MOST` | 0.5, 1.3 | What the Sequence gap can make of it. |
| `EDICT_HURT`, `EDICT_HURT_SHARE`, `EDICT_HURT_MOST` | 6, 0.06, 14 | "Be wounded": damage, a share of its max health on top, and the most of that. |
| `EDICT_THROW`, `EDICT_THROW_UP`, `EDICT_THROW_INSTEAD` | 1.4, 0.45, 8 | "Be thrown back": blocks a tick away and up (a boss half), and the damage to what can't be moved. |
| `EDICT_SILENCE_TICKS`, `EDICT_SLOW_TICKS`, `EDICT_SLOW`, `EDICT_BAN_TICKS` | 120, 160, 2, 200 (plan) | "Fall silent", "be slowed" (2: Slowness III), "not do it again": how long (ticks). A boss half of it, a player 70%. |
| `EDICT_HOLDS_BOSS_EVERY` | 240 | A boss that was silenced or kept from something by a law is held by none again for so long (ticks). |
| `EDICT_HEAL`, `EDICT_HEAL_EVERY` | 6, 40 | "Be healed": health, and laws heal one creature no more than once in so long, all together (ticks). |
| `EDICT_THREADS` | 1 | "Give up a thread": so many. |
| `EDICT_MISFORTUNE`, `EDICT_MISFORTUNE_TICKS`, `EDICT_MISFORTUNE_MOST`, `EDICT_HEX`, `EDICT_HEX_MOST` | 2, 600, 6, 12, 100 | "Meet with ill luck": levels, how long, Hex, and the most of each that laws can bring somebody to. |
| `EDICT_FORTUNE`, `EDICT_FORTUNE_MOST`, `EDICT_LUCK`, `EDICT_LUCK_MOST` | 1, 6, 8, 100 | "Meet with good luck": the same for Fortune and Luck. |
| `EDICT_BOLT`, `EDICT_BOLT_TICKS`, `EDICT_BOLT_BURNS` | 14, 10, 3 | "Be struck by lightning": damage, ticks until it strikes, seconds of fire. |
| `EDICT_BEAT`, `EDICT_LOOKS`, `EDICT_ANSWERS`, `EDICT_WAITING` | 10, 12, 16, 160 | What a writer's laws may cost the server: ticks between two looks round, lines of sight each time, answers in one tick, and how many can wait. |

The tooltips on the writing page say lengths and hearts in words (`EdictThens`): change them with the numbers. What a law costs is `DEBT_LAW` in part 10.

### Part 6: escaping death

| Number | Value | What it does |
|---|---|---|
| `FALSE_DEATH_SECONDS`, `FALSE_DEATH_EVERY_SECONDS` | 15 (plan), 60 | Unseen for so long; its wait. |
| `PREPARED_DEATH_EVERY_SECONDS` | 300 (plan) | Its wait. |
| `PREPARED_DEATH_HEALTH`, `PREPARED_DEATH_UNSEEN_SECONDS` | 1/3, 6 | With this share of your health, unseen for so long. |
| `FORK_SECONDS`, `FORK_EVERY_SECONDS`, `FORK_DEATH_EVERY_SECONDS` | 10, 60, 300 (plan) | How long a mark lasts, the wait between two, and between two killing blows it takes by itself. |
| `FORK_LEAST_TICKS` | 10 | A second press sooner than this is a held key. |
| `ETERNAL_LIFE_EVERY_SECONDS`, `ETERNAL_LIFE_AWAY_SECONDS` | 1200, 10 (plan) | Its wait, and how long you are out of the world. |
| `ETERNAL_LIFE_HEALTH` | 0.5 | You come back with this share of your health. |
| `ANCHOR_SEEN_RANGE` | 32 | How near you see your anchor. |

### Part 7: music and bending

| Number | Value | What it does |
|---|---|---|
| `MUSIC_PER_THREAD` | 0.1 | The music is this much stronger for each thread held. |
| `SYMPHONY_TICKS`, `SYMPHONY_PHRASES` | 60 (plan), 20 and 40 | How long R is held, and when the two phrases come. |
| `SYMPHONY_RANGE`, `SYMPHONY_LOSES` | 24, 32 | How far off the creature can be, and where the music loses it. |
| `SYMPHONY_SLOW`, `SYMPHONY_BROKEN_BY` | 0.35, 0.2 | How much slower you walk, and the blow (share of your health) that breaks it off. |
| `PHRASE_DAMAGE`, `PHRASE_STRENGTH`, `LAST_CHORD` | 3, 0.5, 0.5 | A phrase, the fate it wakes, and what is left if you let go early. |
| `SYMPHONY_FATES`, `SYMPHONY_GATHERS` | 2, 1 | Fates that wake at the end, and threads it gives up. |
| `SYMPHONY_WOUNDED`, `SYMPHONY_DAMAGE`, `SYMPHONY_MISSING` | 0.7, 15, 0.5 | Below this share it is wounded: so much damage, and this share of what it misses. |
| `SYMPHONY_BOSS_SHARE`, `SYMPHONY_PLAYER_SHARE` | 0.08, 0.35 | The most of a boss's health, and of a player's. |
| `SYMPHONY_LEVEL_MOST`, `SYMPHONY_LONGEST`, `SYMPHONY_LONGER` | 5, 1200, 0.5 | Harmful effects: up to this level, this many ticks, and longer by this share. |
| `SYMPHONY_BAD_LUCK`, `SYMPHONY_BAD_LUCK_MOST` | 3, 10 | Misfortune for the others, and the most of it. |
| `SYMPHONY_EVERY_SECONDS` | 15 | Its wait. |
| `WORDS_RANGE`, `WORDS_HOLD`, `WORDS_SILENCE` | 24, 100 (plan), 400 (plan) | Words of Fate: how far, how many ticks it is frozen, and how many you are silent. |
| `BENDER_RANGE`, `BENDER_GREAT_SHARE` | 24, 0.15 (plan) | Fatebender: how far, and the most a boss or a player can win or lose. |
| `BENDER_KEEPS`, `BENDER_OWED`, `BENDER_EVERY_SECONDS` | 4, 6, 45 | What health you always keep, the debt on top if you can't pay, its wait. |
| `GRAND_MOVEMENTS`, `GRAND_RADIUS`, `GRAND_FOES_MOST` | 40, 100, 160, 240; 24 (plan); 32 | Grand Symphony: when its movements come, how far it reaches, whom it plays for at most. |
| `GRAND_SLOW`, `GRAND_BROKEN_BY` | 0.15, 0.25 | As for the Symphony. |
| `GRAND_DAMAGE`, `GRAND_FATES` | 5, 8, 12, 30; 1, 1, 2, 4 | For each movement: damage, and fates that wake. |
| `GRAND_THREADS`, `GRAND_HEALS` | 1, 1, 1, 2; 3, 3, 3, 8 | The Gatherer leads: threads of each foe, and health for your side. |
| `GRAND_WEAVES` | 2, 2, 3, 5 | The Weaver leads: how many foes get a random weave. |
| `GRAND_PAST_ARMOUR`, `GRAND_JUDGE_BOSS_SHARE` | 0.5, 0.03 | The Judge leads: this share goes past armour, and takes at most this of a boss. |
| `GRAND_EVERY_SECONDS` | 60 | Its wait, from its end. |
| `NEW_FATE_TICKS`, `NEW_FATE_EVERY_SECONDS` | 2400 (plan), 240 | How long the chosen future is lived; its wait. |

### Part 8: judgement

| Number | Value | What it does |
|---|---|---|
| `ENDS_BELOW`, `ENDS_BOSS_BELOW` | 0.1, 0.04 (plan) | The Judge ends whoever has less than this share of their health. |
| `HAND_PAST_ARMOUR` | 0.5 (plan) | So much of each blow goes past armour while she leads. |
| `STROKE_DAMAGE`, `STROKE_BOSS_SHARE` | 60, 0.12 | A stroke of its own, and the most of a boss. |
| `STROKE_BOSS_AGAIN`, `STROKE_BOSS_EVERY_SECONDS` | 0.02, 20 | What the same boss still loses until so long has passed. |
| `BLADE_DAMAGE`, `BLADE_PER_THREAD`, `BLADE_BOSS_SHARE` | 80, 0.1, 0.12 (plan) | Blade of Fate: its damage, more for each thread, and the most of a boss. |
| `BLADE_RANGE`, `BLADE_NO_HEAL_SECONDS`, `BLADE_EVERY_SECONDS` | 24, 10 (plan), 25 | How far, how long nothing heals it, its wait. |
| `LAST_EDICT_THREADS`, `LAST_EDICT_EVERY_SECONDS`, `LAST_EDICT_BOSS_SHARE` | 5, 600, 0.3 (plan) | The threads it uses up, its wait, and what a boss loses instead of dying. |

### Part 9: looks and sounds

No balance numbers.

### Part 10: downsides and prices

| Number | Value | What it does |
|---|---|---|
| `DEBT_WEAVE`, `DEBT_SWAP`, `DEBT_WEB`, `DEBT_LAW`, `DEBT_SYMPHONY` | 6, 12, 10, 8, 8 | Fate Debt for a woven fate, a swap, a Web, an Edict, a Grand Symphony. A Tangle and a scar have theirs in part 3. |
| `DEBT_UNSEALED` | 2 (plan) | All of it grows so many times as fast unsealed. |
| `COLLECTS_AFTER_SECONDS`, `COLLECTS_WARNS_AT` | 60, 30 and 10 | Full: so long until Fate collects, and when it warns. |
| `COLLECTS_HURRIED` | 0.5 | So many seconds sooner for each point added to a full debt. |
| `COLLECTS_FORGOTTEN` | 0.75 | Under full the clock stands still; under this share of a full debt it is gone. |
| `COLLECTED_SHARE`, `COLLECTED_LEAVES` | 0.6, 2 | It takes this share of your max health, but never the last so many points. |
| `COLLECTED_WITHER_SECONDS`, `COLLECTED_WRONG_SECONDS`, `COLLECTED_DEBT_LEFT` | 10, 30, 0.5 | Then Wither, fate that runs wrong, and this share of the debt is left. |
| `KILL_PAYS`, `KILL_PAYS_LEAST`, `KILL_PAYS_MOST` | 3, 1, 15 | A plain enemy pays so much for each 20 max health, at least and at most this. |
| `KILL_PAYS_PLAIN_MINUTE` | 20 | All plain enemies of one minute together pay no more. |
| `KILL_PAYS_WEAKER`, `KILL_PAYS_EQUAL`, `KILL_PAYS_ABOVE`, `KILL_NEAR_SEQUENCES` | 8, 30, 6, 1 | A Beyonder more than one Sequence weaker than you; near you or stronger; and more for each Sequence above you. |
| `KILL_PAYS_BOSS` | 60 | A boss, and the most any kill pays. |
| `NIGHT_PAYS`, `DEATH_LEAVES_DEBT` | 50, 0.5 | A night without the spindle, and what a death leaves. |
| `BACKLASH_WEAVE`, `BACKLASH_SWAP`, `BACKLASH_WEB` | 3, 4, 4 | Health for a woven fate, a swap, a Web. |
| `BACKLASH_BOSS`, `BACKLASH_FAR_MORE` | 2, 0.5 | A boss costs so many times as much, and one far off so much more. |
| `BACKLASH_NEAR`, `BACKLASH_FAR` | 12, 32 | Nothing more within the first distance, all of it from the second on. |
| `BACKLASH_LEAVES`, `BACKLASH_WITHER_SECONDS` | 1, 4 | It never takes the last so much health, and leaves Wither I for so long. |
| `TORN_PER_PRICE`, `TORN_LEAVES` | 1, 10 (plan) | Max health lost with each price unsealed, and the least that is left. |
| `BLIND_LEAST_SECONDS`, `BLIND_MOST_SECONDS`, `BLIND_SECONDS` | 60, 150, 4 | Blind Musician: every so many seconds, and for how long. |
| `BLIND_SEES`, `BLIND_NOT_WITHIN_SECONDS` | 3, 10 | How far you see in it, and never so soon after a switch or picking it up. |
| `EYELESS_SEES`, `EYELESS_OUTLINES` | 16 (plan), 48 | While the Weaver leads: past this only outlines, up to that. |
| `HUNTER_FROM` | 0.5 (plan) | The Fated Hunter comes from this share of a full debt on... |
| `HUNTER_LEAST_SECONDS`, `HUNTER_MOST_SECONDS` | 180, 360 | ...every so many seconds. |
| `HUNTER_NOT_WITHIN_SECONDS`, `HUNTER_BOSS_SECONDS`, `HUNTER_BOSS_REACH` | 30, 60, 48 | Never so soon after a switch, nor after a boss joined within so many blocks. |
| `HUNTER_NEAR`, `HUNTER_FAR` | 16, 24 | It steps out so far from you. |
| `HUNTER_STAYS_SECONDS`, `HUNTER_LOSES_SECONDS`, `HUNTER_LEAVES_UNDER` | 180, 10, 0.25 | It leaves after so long, so long without the spindle, or under this share of the debt. |
| `HUNTER_STRONGEST`, `HUNTER_PLAIN_STRONGEST` | 2, 7 | Its Sequence is yours, but never stronger than this; for no Pathway never stronger than that. |
| `HUNTER_HEALTH`, `HUNTER_HEALTH_MORE`, `HUNTER_PAYS` | 40, 15, 35 | Its health at Sequence 9, more for each Sequence, and what its death pays back. |
