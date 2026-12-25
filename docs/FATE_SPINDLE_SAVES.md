# Escaping death: False Death, The Fork, Prepared Death, Eternal Life and the anchor (The Fate Spindle, part 6)

## Playing it

| | |
|---|---|
| False Death (R, sealed too) | You drop dead. A body of yours lies there for a minute or until it has taken 40 damage: whatever hunts you within 32 blocks goes for it, and your harmful effects, ill luck, marks, curses and bonds of pain fall onto it. You are unseen and quick for 15 s, or until you strike. It is the Pathway's own, and needs no Pathway. Every 60 s |
| Set the Anchor (R, sealed too) | Your fate is anchored to the ground you stand on, in any dimension. One for each player, whichever spindle set it; setting it again moves it. It never runs out and outlasts death and logging out. It takes firm ground with nothing harmful at, under or beside it: not the air, water you float in, or a spot next to lava. Free. Within 32 blocks you see it |
| The Fork (R, unsealed) | The first press marks this moment, a second within 10 s goes back to it: place, look, health, absorption, effects, fire and air. What you did to anyone else stays. Once a minute, counted from the mark. A killing blow while the mark lasts takes the fork by itself, once every 5 minutes |
| Prepared Death (unsealed) | A killing blow kills a false you. You stand up to 10 blocks away from it and from your enemies, with a third of your health, unseen for 6 s. Once every 5 minutes. From the bag: a sixth of your health, unseen for 3 s |
| Eternal Life (sealed too) | A killing blow only takes you out of the world. 10 s later you come back at your anchor with half your health (a quarter if the spindle was only carried). Once every 20 minutes. The wait isn't shown, and dying, relogging or another spindle doesn't shorten it |
| For the Eternal Edict Pathway | Health and times are half again as much: 15 s for The Fork, 22.5 s unseen, three quarters of your health at the anchor. The waits stay the same |
| Nothing saves you from | `/kill`, a blow made to pierce wards, the spindle's own prices (Fate collects), and anybody's One Way. A Decree against Resurrection stops all three, one against Stand-ins stops Prepared Death. The void stops only Prepared Death |

**Nothing is doubled and nothing is lost.** None of them is a death to the game: items, armour and experience never leave you. The
Fork never touches items, experience or blocks, so bread eaten is eaten, what was thrown lies where it fell, and what you learnt
stays. Hunger goes back to what it was, but only down: going back feeds nobody. Endless effects stay as they are now.

**The mark** ends unused with its 10 s, in another dimension, on logout and death, when the spindle is sealed and when it is no longer on
you. Something stands on the marked place now, or it isn't safe any more: the nearest safe spot within 8 blocks. None: time forks where
you stand. A root or a Decree against passage refuses the second press (the mark stays); a killing blow then forks you where you
stand, if that is safe.

## On the way back

For the ten seconds you are in an Exile: unseen, untouched, unable to move, cast, use, drop or pick up anything, and no ability can
choose you. The void can't hurt you either. Fallen out of the world, or dead where nobody can stand, you wait on the nearest safe
ground; when there is none (the End's void), where you will come out.

The return is written into your own data before anything else happens: when it is due, how healthy, the anchor as it was, where you died.
Logging out, a restart or a crash finds you still on the way: the rest of it goes on when you are back, and if it is long over you are out
a second later. It happens once: the note is taken away before you are moved. `/kill` on the way is a real death and ends it.

You come out at the first of these that is safe, and are told when it isn't the anchor, and why:

| | Where | When |
|---|---|---|
| 1 | The anchor | You fit there, and it still is firm ground with nothing harmful near |
| 2 | The closest safe spot within 8 blocks of it | Something was built or poured there |
| 3 | Where you died, or within 8 blocks of it | No anchor, its dimension is gone, or nothing near it is safe |
| 4 | Your respawn point | You died in the void or in a lake of lava as well |
| 5 | The world's spawn, on top of whatever is there | There is nothing else |

A Decree against passage, or whatever stops every teleport, where you wait: you stand up right there. If it is the void they hold you in,
Eternal Life isn't spent and you die.

## Which save is spent

One killing blow spends one save: a cancelled death reaches nobody further down. A Totem of Undying is asked by the game before all
of these. The Pathway's own saves are in it because an Eternal Edict player with the spindle has both.

| Priority | Who |
|---|---|
| HIGHEST | Death Wards (the Pathway's You Will Live and "does not die"), Fate's revival, Error's avatar, **the Pathway's River of Fate** |
| HIGH | the other Uniquenesses, the Door's Last Exit, a Creed, **the Pathway's Prepared Death** (if it was arranged), Sun's White Angel, Left Hand Of Decay's double |
| HIGH - 32 | The Last Hourglass: a Sand Self, else One Virus |
| **HIGH - 48** | **The Fate Spindle: 1. The Fork (a mark lasts), 2. Prepared Death (unsealed), 3. Eternal Life** (`SpindleSaves`) |
| NORMAL | **the Pathway's Eternal Life** (Sequence 0, enough others near), Eternal Aeon's Circles. From here on a death is taken for real |
| LOW | the other Pathways' own, the miracle of a deity |
| LOW - 32 | `FateSpindle.onEnd(..., DEATH)`: now they are really dead |

When the bearer is the Pathway's own Sequence 0 and their own Eternal Life would catch the blow (it may, and enough others live within 64
blocks: `EternalEdictJudgement.wouldNotDie`), the spindle's steps aside and keeps its 20 minutes. The void, or too few lives near, and
the spindle's answers.

## Numbers (SpindleTuning, part 6 section)

| Field | Default | What |
|---|---|---|
| `FALSE_DEATH_SECONDS`, `FALSE_DEATH_EVERY_SECONDS` | 15, 60 | Unseen for so long (x power); its wait |
| `PREPARED_DEATH_EVERY_SECONDS` | 300 | The wait |
| `PREPARED_DEATH_HEALTH`, `PREPARED_DEATH_UNSEEN_SECONDS` | 1/3, 6 | Of max health; unseen for so long (both x power) |
| `FORK_SECONDS` | 10 | The mark lasts (x power) |
| `FORK_EVERY_SECONDS`, `FORK_DEATH_EVERY_SECONDS` | 60, 300 | Between two marks; between two killing blows it takes by itself |
| `FORK_LEAST_TICKS` | 10 | A second press sooner than this is a held key, and does nothing |
| `ETERNAL_LIFE_EVERY_SECONDS`, `ETERNAL_LIFE_AWAY_SECONDS` | 1200, 10 | The wait; out of the world |
| `ETERNAL_LIFE_HEALTH` | 0.5 | Of max health (x power) |
| `ANCHOR_SEEN_RANGE` | 32 | How near you see the anchor |

The body, its minute and its 40 health, and the 10 blocks of Prepared Death are the Pathway's own (`EternalEdictDeath`).

## For other parts (code)

```java
SpindleSaves.onSaved((player, how, from) -> ...)   // how: THE_FORK, PREPARED_DEATH, ETERNAL_LIFE; once for each save, last
EternalLife.isAway(entity)                         // out of the world on the way back: leave them alone
EternalLife.ready(player)   FalseDeaths.ready(player)   TheFork.isMarked(player)
FateAnchor.of(player)                              // their anchor (status/Anchors), or null
EternalEdictDeath.feignDeath(player, sl, ticks, look)                       // the Pathway's False Death for anyone; returns the body
EternalEdictDeath.dieInstead(player, sl, killer, share, unseenTicks, look)  // its Prepared Death for anyone; ask DeathSaves first
```

- **Saved by Eternal Life** is told when they die and not when they return: the death is cancelled there and then.
- **What a weave cost.** The Fork gives back the health it took in the same ten seconds, and its Wither goes. Fate Debt and torn hearts are not
  part of a moment, and stay.
- **Do not hold the bearer** with a `OneWay` rule: it refuses all three saves.
- A false body or a walk unseen that the Pathway's own keys began does not end with the spindle; the spindle's own does.

Tests: `SpindleSavesGameTests`, `-PonlyTests=fate_spindle`.
