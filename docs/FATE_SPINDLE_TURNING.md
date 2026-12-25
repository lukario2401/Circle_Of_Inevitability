# The Fate Spindle: the Turning

Part 4 of The Fate Spindle. Unsealed, the three women of the Eternal Edict Pathway stand behind you and one of them leads. Her gift is
always on while she leads; nothing to press. The numbers are in `SpindleTuning`, section "Part 4"; the code is in
`item/artifacts/uniqueness/fate_spindle/`.

**Who leads changes only when her work is done**, never by a clock. No bar and no number shows how far she is: she stands in front and
is lit, and a line says who steps forward.

## The three women

They lead in this order, and then from the start again.

| Leads | Her gift | Her work |
| --- | --- | --- |
| **The Gatherer** (no arms) | A small River of Fate runs round you and goes where you go: **24 blocks** each way, 12 up and 8 down. A foe in it gives up **a thread every 2 s** and drifts toward where you look (0.16 blocks a tick, a boss 0.05). You and your friends in it heal **1.5 health a second** | **9 threads** gathered |
| **The Weaver** (no eyes) | Your blows and shots sew: each has a **35%** chance (85% at most) to lay a random weave on whom it hits. A foe carries **3**; one more takes the place of the oldest | **5 weaves** come true |
| **The Judge** (no head) | Her blade is in your hand for free: each blow by hand or weapon cuts one blessing, goes half past armour, and ends what is nearly dead (`SpindleBlade`) | **3 judged**: a kill, or each 15% of its health a boss loses to you |

What counts as work:

- Only what is done to a **foe**: a monster, whatever hunts you, a player not on your side. Threads of a cow, or a weave that comes true on you
  or a friend, are none.
- It counts whatever did it: her gift, another power of the spindle, your own Pathway.
- The river can take no more from a foe you already hold every thread of. What runs over counts too, so one lone foe never keeps the
  Gatherer leading forever.
- A foe that dies of something else counts for the Judge if you had hurt it shortly before. Healing gives a boss nothing back, and its count begins
  when she steps forward.
- What is left over when she is done is lost: a hundred threads at once are one step.

Good to know:

- One use sews one foe once: nine arrows of a volley are one stitch, a sweep is one for each it hits. Abilities do not sew, nor does harm that
  is only passed on (`PassedOn`).
- One of a stronger Sequence is harder to sew and drifts less (`SequenceGap`). What cannot be moved does not drift.
- While the great River of Fate of a Goddess runs round the same bearer, the small one lies still. A power that ends the fields of others ends
  it for a second or two.

## Rounds and strength

A round is full when the Judge steps back. Each makes every gift **15% stronger**, up to **5** rounds: threads come sooner (never more often than
once a second), the drift is stronger (1.8 times at most), more is healed, blows sew more often, the blade is stronger.

Carried and not held she leads all the same, at half strength; only the Judge lends her blade to a hand that holds the spindle. For a Beyonder of the Eternal Edict Pathway everything is half again as strong.

## What ends what

| What happens | Who leads | Her work so far | Rounds | The river, the stitches |
| --- | --- | --- | --- | --- |
| Her work is done | the next | from nothing | one more after the Judge | the river runs only for the Gatherer; stitches wait on |
| 30 s without a blow to or from a foe, and without any work | she stays | stays | gone | stay |
| From the hand into the bag, or back | she stays | stays | stay | stay |
| Sealed, put away, dead, logged out, another world | nobody; then the Gatherer again | gone | gone | gone |

A death that something saved you from ends nothing. Nothing is saved with the world.

## For whoever builds on it

```java
Turning.leads(player)                             // the Lady who leads, or null: sealed, not on them, dead, a spectator, the client
Turning.leads(player, Turning.Lady.WEAVER)
Turning.gift(player)                              // how strong her gift is: power, and 15% more for each round. 0: nobody leads
Turning.round(player)                             // 0..5
Turning.onTurn((player, before, now, round) -> ...);      // once, in SpindleWiring. before is null when the eye has just opened
Turning.onGone(player -> ...);                    // nobody leads any more: clean up. They may be dead or gone by now
Turning.worked(player, Turning.Lady.GATHERER, 1); // a piece of her work. Nothing happens unless she leads
JudgesHand.lost(player, boss, health)             // a boss lost health to them without a blow
```

- **A new power counts by itself** when it gathers through `FateThreads` or `SpindleThreads`, weaves through `FateWeave` or `SpindleWeaves`, or
  kills and hurts in the bearer's name. Call `worked` only for something that uses none of these, or it counts twice.
- `onTurn` and `onGone` may come in the middle of a blow, a death or a beat of the river. They are told once each; one that fails is logged and
  the others still hear of it.
- A power that depends on who leads asks `leads` when it acts. It keeps no copy.
- **The look** is `FateSpindleFx`: `ladiesStand`, `ladyLeads`, `ladyWorks`, `roundTurns`, `ladiesLeave`, the `river...` ones, `blowSews`,
  `bladeInHand`, `bladeSwings`, `bladeAway`. However large the herd, only the first 8 threads of a beat are shown.
- **Tests**: `TurningGameTests`, run with `-PonlyTests=fate_spindle_turning_*`. They share one world, so a test that lets the river rise makes it
  small first (`small(...)` there). `Turning.set(player, lady, round)` puts a woman in front, `Turning.rest(player, ticks)` lets the time
  since the last work go by.

| Number (`SpindleTuning`) | Default | |
| --- | --- | --- |
| `GATHERER_WORK`, `WEAVER_WORK`, `JUDGE_WORK` | 9, 5, 3 | The work of each |
| `ROUND_STRONGER`, `ROUNDS_MOST` | 0.15, 5 | How much each round adds, and how many count |
| `ROUNDS_KEPT_SECONDS` | 30 | How long the rounds outlast the last blow and the last work |
| `RIVER_RADIUS`, `RIVER_HIGH`, `RIVER_DEEP` | 24, 12, 8 | How far the river reaches, in blocks |
| `RIVER_GATHER_TICKS`, `RIVER_GATHER_LEAST` | 40, 20 | Ticks between two threads of one foe, divided by the gift, and the least |
| `RIVER_DRIFT`, `RIVER_DRIFT_BOSS`, `RIVER_DRIFT_MOST` | 0.16, 0.05, 1.8 | Blocks a tick, and how far the gift can raise it |
| `RIVER_HEALS` | 1.5 | Health a second |
| `SEW_CHANCE`, `SEW_CHANCE_MOST` | 0.35, 0.85 | For each blow or shot |
| `SEWN_MOST` (section "Part 3") | 3 | Weaves one foe carries |
| `JUDGE_BOSS_SHARE` | 0.15 | Of a boss's full health, for one judged |
