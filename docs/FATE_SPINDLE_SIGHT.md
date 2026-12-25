# The Fate Spindle: threads and sight

Part 2 of The Fate Spindle: the threads every other part spends, and the powers that see. The numbers are in `SpindleTuning`, section "Part 2"
(the thread caps are in `SpindleThreads`); the code is in `item/artifacts/uniqueness/fate_spindle/`.

## Threads

A bearer of any Pathway, or of none, holds threads of a creature's fate: **5** of each creature sealed, **9** unsealed, and half of that (3 and 5)
while the spindle is only carried. An Eternal Edict player uses their own cap where it is higher. They are the same threads the Pathway uses
(`status/FateThreads`): one frays 20 s after the last was gathered, faster from a stronger Sequence.

- **Sealing it** lets go of whatever is past the smaller cap.
- **When it leaves you** (put away, death, logout, another world), everything is let go. An Eternal Edict player keeps what their own cap allows.

```java
SpindleThreads.gather(player, foe, 1);              // how many are held after it
SpindleThreads.spend(player, foe, 2);               // up to 2; how many it took
SpindleThreads.spendAll(player, foe, 5);            // all 5 or none
SpindleThreads.count(player, foe);   SpindleThreads.held(player);   SpindleThreads.cap(player);
SpindleThreads.onGathered((player, foe, gained) -> ...);    // every real gain, also by the Pathway's own abilities
```

## The powers

| Power | When | What |
| --- | --- | --- |
| **Fate Prying** | R, sealed too | For **20 s** a thread runs from every mob within **32 blocks** to what it goes after, red when that is you. Only you see them. Your hunters are outlined and counted. 1 thread of up to 5 enemies in view. Every 40 s. For the Pathway it lasts 30 s; it never sees further |
| **Fate Sensation** | by itself, sealed too | A sound and a shiver about **1 s** (the Pathway: 1.5 s) before a hit that would take **25%** of the health you have left. Not of the same one again for 3 s, and 0.75 s between two. Carried only: half as early |
| **Danger Premonition** | by itself, sealed too | What is aimed at you glows for you alone, within **24 blocks**: drawn bows, burning creepers, shots on their way, mobs that prepare a power. Carried only: 12 blocks |
| **Read Ahead** | by itself, unsealed | A blow or shot from someone you hold a thread of uses **1 thread** up and misses, at most every **3 s** (6 s carried only) |
| **Fated Meeting** | by itself, unsealed, in the hand | A foe with your threads on it that was within 12 blocks in the fight and now flees is brought back before you for **1 thread**, from up to **64 blocks**, and held for 1 s. The same one at most every 10 s, a player every 30 s |

**Read Ahead** can't read the void, /kill, Certain Death or what pierces everything, and spends nothing on a blow that something else stopped first, a
raised shield included. A blow that is filed to land later is read when it is struck, not when it lands.

**Fated Meeting** counts as fleeing: walking off past 16 blocks, being driven off by fear from 8 blocks on, or vanishing (an enderman, a pearl). A mob
that still hunts you, one that fights from afar by nature and one that your blow or a law threw are not fleeing. Nobody is brought
while you are hidden or on the way back to life, nor a mob that was made to forget you. Bosses, friends, pets, servants and whatever is
held in place never come. A mob of a stronger Sequence may tear loose, and a player comes half of the time, more or less with the Sequence gap.

## For an Eternal Edict player

Nothing happens twice:

- **One danger, one warning.** From Sequence 7 they have a Danger Premonition of their own. Theirs speaks first; the spindle adds only the glow.
  Fate Sensation speaks only of a big hit theirs has not announced, and theirs then keeps quiet about that one.
- **One blow, one thread.** While their own Read Ahead runs, it answers alone.
- **One set of lines.** While Pry Into Fate runs, it draws the threads, and Fate Prying only outlines the hunters.

## Tests

`-PonlyTests=fate_spindle_*` runs all of the spindle. Part 2 is `SpindleSightGameTests` (21 tests: threads, prying, sensation, premonition, one warning,
Read Ahead, Fated Meeting, and the helpers `HitForecast` and `Escapes`, which are described in [SPELL_KIT.md](SPELL_KIT.md)).
