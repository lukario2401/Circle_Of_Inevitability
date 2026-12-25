# The Last Hourglass: Outbreak, Collapse, Hollow Leader, Sand Husks

Part 7 of [The Last Hourglass](SEALED_ARTIFACTS.md#the-last-hourglass-uniqueness). All four go off by themselves: nothing to press,
no bar, no countdown. The numbers are in `HourglassTuning`, section "Part 7"; the code is in
`item/artifacts/uniqueness/last_hourglass/`.

"Enemy" is `HourglassFoes.isFoe` for all of them: a monster, whatever hunts you, a player not on your side. Teammates, friends,
pets, marionettes and servants are never touched, and an animal or villager that caught the disease does not count. An enemy of a
stronger Sequence than yours may resist: 15% for each Sequence, 60% at most (`SequenceGap`).

## Sealed and unsealed

### Outbreak

With **4 sick enemies within 16 blocks**, every sick enemy there jumps to Crisis. At most every **30 s** (dormant: 60 s). It looks once a
second, and while all of them are in Crisis already it waits instead of being spent.

### Collapse

**Kill the leader of a sick pack** and those left turn on each other for **15 s** (dormant: 7.5 s).

- Who belongs together and who leads is `combat/Organisations`: three or more monsters of one kind within 24 blocks of each other (the one
  with the most health leads), or a raid (the one with the banner).
- The pack is sick when at least **half of those left** carry your disease, and there must be two left at least.
- It must be your kill. Your blows, shots, abilities and your disease count; a servant's kill does not.
- Bosses keep their heads. A leader that was hollow when it died led nobody any more.

## Unsealed

### Hollow Leader

In a fight, every **25 to 45 s**, the leader of the nearest enemy pack within 24 blocks is hollowed out and fights for you for **15 s**
(dormant: 7.5 s), whatever you fight, then the nearest monster. Then it is itself again, alive and unharmed. If there is no leader to take, it looks again after 5 s.

- One at a time. Never a boss, never a player, nobody another power already holds (a marionette, a taunt, a feud).
- It is let go at once when the glass is sealed or put away, when you die, log out or change worlds, and when it is loaded out of a saved
  chunk.

### Sand Husks (from Noon)

An enemy that **dies sick** gets up 1.5 s later as a **husk of ash**. It fights for you and infects what it hits. **6 at most** (dormant: 3),
each for **60 s** (dormant: 30 s), with 60% of the health it had. It does not burn, no disease takes it, and killed or not it leaves
nothing: no body, no drops, no experience. A dormant glass keeps no Hours, so no new one gets up from it; those that stand stay.

| Never a husk | Why |
| --- | --- |
| a player, a boss (more than 150 max health) | too great |
| an animal or villager that caught it | no enemy |
| a summon, a projection, a Sand Self | there is no body |
| a slime or magma cube, a creeper | the first two split, the last would blow up the land |
| a husk, and whatever a husk killed or infected | husks never breed husks |
| one whose soul went into The Hanged Man or The Death Lantern | it is taken (`Fallen.isClaimed`) |
| one that something else raised or turned to dust first | the husk comes last: after Death servants, Legions, Grave Call |

They fall to ash when the glass is sealed or put away and when you die, log out or change worlds. A husk in a saved chunk never comes back
into the world. A zombie of ash that goes under water falls apart (it would turn into a wild drowned).

## For whoever builds on it

```java
Outbreak.tryNow(player)            // goes off if it can
Collapse.of(player, dead)          // from a death handler: how many turned on each other
HollowLeader.of(player)            // the one that serves them now, or null
HollowLeader.hollow(player, mob)   HollowLeader.release(mob)   HollowLeader.isHollow(entity)
SandHusks.isHusk(entity)   SandHusks.of(player)   SandHusks.count(player)   SandHusks.ownerOf(husk)
SandHusks.raise(player, dead)      // gets it up now, whatever the Hour. False: it can't
SandHusks.crumble(husk)
SandHusks.Hooks.standing = (husk, ticksLeft) -> ...;   // server, as it gets up and once a second: for a look that is reminded
```

- **The look** is `HourglassFx` (`outbreak`, `collapse`, `hollowed`, `hollowEnds`, `huskRises`, `huskCrumbles`); until a husk has one of its own,
  ash falls off it. The mark that makes it a husk is server side: a client look has to be sent, and `Hooks.standing` says when.
- **Tests** stand in for the disease and the Hours of their own player: `HourglassPlague.standIn(player, plague)`. Run them with
  `-PonlyTests=last_hourglass` (`HourglassHusksGameTests`).
- The shared helpers that came out of it ([SPELL_KIT.md](SPELL_KIT.md)): `Fallen.addBodiless` and `Fallen.claim`, `Marionette.diedSummoned`,
  `MarionetteGroup.withoutStrings`, `Organisations.leftBy`.
