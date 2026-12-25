# The Fate Spindle: Fate Symphony, Words of Fate, Fatebender, Grand Symphony, New Fate

Part 7 of [The Fate Spindle](SEALED_ARTIFACTS.md#the-fate-spindle-uniqueness). All five are picked with sneak + R and cast with R, the
spindle in hand; asleep in the bag it answers no R. The first three answer sealed and unsealed, the last two only unsealed. The
numbers are in `SpindleTuning`, section "Part 7"; the code is in `item/artifacts/uniqueness/fate_spindle/`.

For a bearer of the Eternal Edict Pathway everything here is half again as strong (`FateSpindle.power`). A creature of a stronger Sequence
takes 15% less for each Sequence it stands above you, down to 40% (`SequenceGap`). The two pieces of music are 10% stronger for each thread
you hold of the one who hears them. A boss is anything above 150 max health.

A refused press says why and costs nothing. A wait begins only when the power really went off.

## Sealed

### Fate Symphony (hold R for 3 s; every 15 s)

Look at a creature within **24 blocks** and hold R. It stays the target wherever you look. You walk 35% slower.

| When | What it hears |
| --- | --- |
| 1 s, 2 s | a phrase: 3 damage, and one of the fates that wait in it (`LatentFates`) wakes at half strength |
| 3 s | the end: its fate is played back at it, and it gives up a thread |

| What it carries | The end |
| --- | --- |
| wounds (below 70% health) | 15 damage and half of all the health it misses. A boss loses 8% of its full health at most, a player 35% |
| harmful effects | each is a level stronger (up to V) and lasts half as long again (up to 1 minute). Its blessings are never made stronger |
| either of the two | two of the fates that wait in it wake as well |
| neither | ill luck finds it (3 Misfortune and a mishap at once), or its mind slips and it turns on its nearest neighbour |

- Let go before the first phrase: nothing, and no wait. After it: a **last chord**, half of the end, and it counts as played.
- A blow for a fifth of your health breaks it off. So does a silence.
- It ends without a sound when the creature is dead, 32 blocks away or in another world, and when the spindle leaves your hand.

### Words of Fate (no wait, but a silence)

The creature you look at, within **24 blocks**, freezes in fear for **5 s**: no step, no jump, no blow, no teleport. A boss half as long, a
player 70%.

Then you are silent for **20 s**: no ability of any Pathway, no artifact, not the spindle. Putting the spindle away or logging out does not
help, and if something lifts the silence, the spindle still does not answer until the time is over. R says how long is left. Only
death ends it. What works by itself goes on.

### Fatebender (every 45 s)

You and the creature you look at, within **24 blocks**, change places: the **share** of health each has left, and **every potion effect** on
each, good and bad, with its level and the time left.

- Nobody dies of it: the other keeps 1 health point, you keep two hearts.
- A boss or a player wins or loses **15%** of its health at most, and so do you. Effects go over whole.
- A stronger Sequence lets only a part through: of the health, and of the effects (which ones is chance).
- Effects without an end and those an aura gives stay where they are. What cannot land on the other side (poison on the undead) stays
  too. Golden hearts go over as many as are left.
- It can be a bad bargain, and that is yours to make. Afterwards you read what each of you has now.

The price comes after the swap: 4 health (twice that for a boss, up to half more from far off), a short Wither, unsealed half a heart
of max health, and 12 Fate Debt. It never kills. With too little health to pay, 6 more debt is owed.

## Unsealed

### Grand Symphony (12 s; every 60 s)

One press, and it plays by itself on every enemy within **24 blocks** (32 of them at most) while you walk, 15% slower.

| Movement | At | Damage | Fates that wake in each |
| --- | --- | --- | --- |
| First | 2 s | 5 | 1 |
| Second | 5 s | 8 | 1 |
| Third | 8 s | 12 | 2 |
| Crescendo | 12 s | 30 | 4 |

The woman who leads when a movement begins gives it her colour, so a piece can change in the middle. Her gift makes it stronger
round by round.

| Who leads | Movements 1 to 3 | Crescendo |
| --- | --- | --- |
| the Gatherer | a thread of each enemy; you and your friends heal 3 | 2 threads, 8 health |
| the Weaver | a random weave on 2, 2 and 3 of them | on 5 |
| the Judge | one blessing or ward of each is cut; half of the damage goes past armour (a boss: 3% of its health at most, and never its last) | the same |

- Press again to end it on a last chord, half of a crescendo. Before the first movement that is silent, and free.
- A blow for a quarter of your health breaks it off, and so does a silence. It ends when the eye closes, the spindle leaves your hand, you
  die or change worlds.
- The wait begins when it is over, if a movement was heard. The first movement adds 8 Fate Debt (unsealed debt counts double).

### New Fate (every 4 minutes)

Three of the twelve futures of the Pathway's [A New Fate](pathways/eternal_edict/ETERNAL_EDICT.md#a-new-fate), each with its gift and its
price. The one you choose is yours for **2 minutes**, or until the eye closes or the spindle is gone. Closing the list costs nothing and
shuffles nothing: the same three lie there. A new fate that the Pathway gave you is not the spindle's to end; of two, the later one counts.

## For code

| To add | Where |
| --- | --- |
| a colour of the Grand Symphony | `GrandSymphony.hears` for what each foe feels, `perform` for what happens once in a movement; its numbers beside `GRAND_THREADS` |
| a phrase, or another time for one | `SpindleTuning.SYMPHONY_PHRASES`: each entry is a phrase. What a phrase does: `FateSymphony.phrase` |
| a movement | one more entry in every `GRAND_...` array; the last is always the crescendo |
| something the end does | `FateSymphony.playBack`: put its words into `what`, and the bearer reads them |
| a fate that waits in creatures | `LatentFates.add`, one line ([SPELL_KIT.md](SPELL_KIT.md#latentfates-what-already-waits-in-a-creature)): both pieces and the Pathway play it |
| a future | one more `fate(...)` in `EternalEdictPast`: the Pathway and the spindle both draw it |

- `SpindleMusic` joins them to the spindle: the end of everything (`FateSpindle.onEnd`), the refusal while silent (`guard`,
  `whenLocked`), and the rule that a held R is **one press** for the whole spindle (`redirect`). The keyboard repeats a held key, so
  a second press that ends something would come by itself.
- `SpindleWords.silenced(player)` and `silenceLeft(player)` for anything else that should be quiet meanwhile.
- `EternalEdictBorrowed` (in the Pathway's package) is the way to its futures and two of its looks. One more way in is one more method there.
- Made for this and free for others: [`KeyHold`](SPELL_KIT.md#keyhold-the-uniqueness-key-held-down),
  [`EffectSwap`](SPELL_KIT.md#effectswap-two-creatures-change-effects), `LatentFates.happen`, `EffectDuration.add`, `Uniqueness.whenLocked`.

Tests: `-PonlyTests=fate_spindle_music_*`, and `fate_spindle_key_hold_*` for the key.
