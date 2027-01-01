# Beyonder mobs

Some mobs carry a Beyonder Characteristic of one Pathway and Sequence. When one dies, it drops that characteristic (the `beyonder_characteristic` item, see `item/BeyonderCharacteristicItem`). Abilities that steal or copy powers only find something in a Beyonder mob, and only from its Pathway, up to its Sequence.

Code: `blasphemy_slate/beyonder_mobs/` (`BeyonderMobRules`, `BeyonderMobs`, `BeyonderMobCommands`, and for casting `MobCasting`, `MobAbilities`, `MobAbility`, `MobSpirituality`, `MobSpells`), `blasphemy_slate/beyonder/Beyonders`, and one `...Mobs` class per Pathway next to its player abilities (`justiciar/JusticiarPathwayMobs`, `planeswalker/PlaneswalkerMobs`, `condenser/CondenserMobs`).

## Who is one

| Mobs | Chance to be a Beyonder | Sequences | Pathways |
| --- | --- | --- | --- |
| Every hostile mob (anything that is an `Enemy`) | 5% | 9 to 5 | Planeswalker, Justiciar, Condenser |
| Wither, Warden, Ender Dragon | 50% | 4 to 0 | the same |

Within each row, a stronger Sequence is rarer:

| Hostile mobs | 9 | 8 | 7 | 6 | 5 |
| --- | --- | --- | --- | --- | --- |
| weight (out of 100) | 55 | 25 | 12 | 6 | 2 |
| extra health | +25% | +50% | +100% | +150% | +200% |
| extra damage | +15% | +30% | +50% | +75% | +100% |

| Bosses | 4 | 3 | 2 | 1 | 0 |
| --- | --- | --- | --- | --- | --- |
| weight (out of 100) | 55 | 25 | 12 | 6 | 2 |
| extra health | +25% | +50% | +75% | +100% | +150% |
| extra damage | +15% | +30% | +50% | +75% | +100% |

**Pathways attract each other**: near a player with a Pathway (128 blocks), half of the new Beyonder mobs share it. `ATTRACTION_CHANCE`, `ATTRACTION_RADIUS` in `BeyonderMobRules`.

So about 1 hostile mob in 2000 is a Sequence 5 (5% x 2%), and about 1 boss in 100 is a Sequence 0 (50% x 2%).

Mobs called up by an ability (`Marionette.summon`: The Fallen, risen bodies, summoned zombies...) are never Beyonders and drop nothing (`SUMMONS_NEVER`).

## How it looks

- **Name**: "Zombie (Justiciar, Sequence 7)" above its head, in its Pathway's color. A mob that already had a name (a name tag) keeps it. `SHOW_NAME`, `NAME_ALWAYS_VISIBLE`.
- **Aura**: a few motes of its Pathway's color around its body every half second. None while it is invisible. `AURA_EVERY_TICKS`, `AURA_MOTES`.
- **Stronger**: the extra health and damage in the tables above, as permanent attribute modifiers (saved with the mob). It spawns at full health.
- The abilities that read someone (Justiciar's Recognition and Beyonder Sense, Hermit's Mystery Prying, Planeswalker's crystal ball, Servant Of Concealment's dream secrets, Twilight Giant's Demon Hunting) show its Pathway and Sequence as they do a player's. Justiciar's Rules count a Beyonder mob of a stronger Sequence as stronger.

## Its characteristic

When it dies, the characteristic of its Pathway and Sequence drops where it fell. If it fell over the void (no ground within 64 blocks below, like the Ender Dragon over the End), it drops at the killer's feet instead. One body drops one characteristic. A death undone by a death ward drops nothing.

Killed by a player, a Beyonder mob of a Pathway that has a **Uniqueness** (a tier VI sealed artifact: Red Priest's Red Priest, Black Emperor's Black Emperor, Darkness's Unlit Road, Eternal Aeon's Unbroken Circle) also drops it, where the characteristic fell: always at Sequence 0, 25% of the time at Sequence 1, never weaker. Only bosses reach those Sequences. `UNIQUENESSES`, `UNIQUENESS_DROP_CHANCE` in `BeyonderMobRules`.

Something more can fall with it: `BeyonderMobs.addDrop((sl, pathway, sequence, at, killer, body) -> ...)`, once, from the part's setup. Spirit shards
use it ([SPIRIT_FORGE.md](SPIRIT_FORGE.md)).

## What can be taken from it

| Ability | From a player with a Pathway | From a Beyonder mob | From any other mob |
| --- | --- | --- | --- |
| Error: Theft (H) | one of their abilities, up to their Sequence | one of its Pathway's, up to its Sequence (then empty for 30 s, as before) | nothing |
| Profane Presbyter: Grazing (L) | the same, when you kill them | the same, when you kill it | nothing |
| Planeswalker: Replication (M) | study powers you see them cast, then select one at 100% | study powers you see it cast under the same rules | nothing |
| Planeswalker: Record (K) | the first thing they cast while you watch | looking at it when you press Record: one of its abilities, rolled for at once; or, while you watch, the first thing it really casts (Quick Study glints at its casts too) | nothing |

Only abilities marked `STEALABLE` in `PathwayAbilities` can be taken, as before.

## Mobs casting

In a fight, a Beyonder mob casts its Pathway's abilities. It can cast one only if:

- it is of that ability's **Pathway**,
- its **Sequence** is the ability's or stronger (the same Sequence a player needs),
- it has the **spirituality** the ability costs (the player's cost),
- the ability's cooldown for this mob is over, and it did not just cast something,
- it is not bound by Order (a root on abilities, which a hold on everything is too),
- its target is in the ability's range (and in sight, if it needs that), and the ability is worth casting now.

Its spirituality is half a player's of the same Sequence, and comes back at half a player's speed:

| Sequence | 9 | 8 | 7 | 6 | 5 | 4 | 3 | 2 to 0 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| a mob's bar | 10 | 200 | 990 | 3200 | 7750 | 16200 | 29890 | 39200, full again at once |

So a Sequence 9 or 8 mob cannot pay for any of the abilities below yet (a player of that Sequence has twice as much). A new Beyonder mob starts full.

"A fight": it has a target (or something hurt it in the last 5 seconds) within 32 blocks. Once a second it may cast (35%), picking by weight among what it can cast right now. After any cast it waits 3 seconds.

The abilities mobs have so far:

| Pathway | Ability | Sequence | Cost | Mob cooldown | When a mob casts it |
| --- | --- | --- | --- | --- | --- |
| Justiciar | Halt | 9 | 250 | 8 s | its target is within 16 blocks, in sight and not held already: held 2 s (a player 1 s; from Judge 6: 3 s / 1.5 s) |
| Justiciar | Presence | 9 | 400 | 14 s | its target is within the wave (8 blocks, Judge 12): enemies slowed; non-players weakened, and cowed if weak; Intimidation from 4 |
| Door | Keyhole | 9 | like the player's | 3 s | its target is within 24 blocks and in sight: a ray that opens the Door lock |
| Door | Door Opening | 9 | like the player's | 7 s | its target is more than 8 blocks away, or behind a wall: it comes out of a Door behind it |
| Door | Flash, Freezing, Electric Shock, Tumble | 8 | like the player's | 10, 6, 8, 13 s | its target is within 8, 10, 4 and 10 blocks and in sight |
| Door | Storm in a Jar | 8 | like the player's | 15 s | its target is within 14 blocks and in sight: fog, a bang on one side, then a shock from the other. It bows for 1.5 seconds, and can be struck |
| Door | Slam the Door | 7 | like the player's | 10 s | three of its target's locks are open, or it is nearly dead: a Door slams on it (two blocks aside and it misses) |
| Door | Read a Page | 6 | like the player's | 12 s | its target has used a power in the last 10 seconds, in sight: it uses the same one |
| Door | Blink | 5 | like the player's | 5 s | its target is within 24 blocks: it is behind it, and its Door stays |
| Door | Exile | 4 | like the player's | 20 s | three of its target's locks are open: 4 seconds out of the world |
| Door | Spatial Cage | 3 | like the player's | 20 s | its target is in sight: a cage with one side open, toward it |
| Door | Mythical Form | 3 | like the player's | 2 min | it has less than 60% health: 30 seconds of its true form |
| Door | A Warden steps out | 2 | like the player's | 30 s | its target is within 24 blocks: a Warden shouts once. A pearl thrown near it lands in front of it |
| Door | Starlight Seal | 2 | like the player's | 18 s | its target is within 20 blocks and in sight: its feet or its eyes are sealed |
| Door | Seal Away | 1 | like the player's | 35 s | its target has used an ability in the last 10 seconds: that one is gone for a while |
| Door | Nine Planets | 1 | like the player's | 45 s | its target is within 20 blocks: nine of it for 10 seconds, 8 a second within 12 blocks. The real one's planet has the ring |
| Door | Every Door is shut | 0 | 40 a blow | 35 s | its target is within 32 blocks: nine tenths of every blow stay outside. Five times it steps into a Door beside its target and strikes half a second later; there it takes half as much again |
| Fool | Throw a Card | 9 | like the player's | 3.5 s | its target is within 16 blocks and in sight. It shows the card for 1.5 seconds first: read it |
| Fool | Smile | 8 | like the player's | 20 s | it has less than 80% health: nothing hurts it for four seconds, then comes the bill |
| Fool | Paper Figurine | 7 | like the player's | 25 s | it is not burning: the next blow hits paper, and fingers snap behind you. Set it on fire first |
| Fool | Reveal | 7 | like the player's | 10 s | two of its target's eyes are closed. Stand still and think |
| Fool | False Thought | 4 | like the player's | 25 s | one of its target's eyes is closed |
| Fool | Wipe the Face | 6 | like the player's | 13 s | its target is within 16 blocks and in sight. Before a fight it looks like a villager who waves |
| Fool | Take the Threads | 5 | like the player's | 20 s | its target is within reach: a blow that takes a tenth of the target's health tears them |
| Fool | Pull a Thread | 5 | like the player's | 8 s | its target is within 24 blocks and in sight |
| Fool | Change Places | 4 | like the player's | 15 s | it has less than 60% health and its target is within 8 blocks |
| Fool | Old Threads | 1 | like the player's | 45 s | wood, leather, bones or a field are near its target |
| Fool | Jam Fate | 2 | like the player's | 35 s | its target is within 32 blocks and in sight: its hits are jammed |
| Fool | No Way Out | 1 | like the player's | 70 s | its target is within 14 blocks. Stop running |
| Fool | Mythical Form | 4 | like the player's | 2 min | it has less than 60% health. Step out of the 12 blocks around it |
| Fool | Getting up | 2 |  |  | it dies: five seconds later it stands up within 12 blocks of its body with half of its health. Four times |
| Fool | A Hall of People | 0 | like the player's | 1 min | its target is within 20 blocks: eight of it attack for 12 seconds, and the one that does nothing is the real one. Strike it, and the hall is over |
| Fool | The Star | 0 | like the player's | 2 min | it has less than half of its health. One blow of a quarter of its health puts it out |
| Darkness | Lights Out | 9 | like the player's | 10 s | a lamp burns within 5 blocks of its target |
| Darkness | Black Crescent | 9 | like the player's | 2.5 s | its target is within 16 blocks and in sight. It flies straight |
| Darkness | Crimson Cry | 8 | like the player's | 5 s | its target is within 16 blocks and in sight |
| Darkness | Lullaby, The Threat of Horror | 8 | like the player's | 17, 20 s | its target is within 14 blocks and in sight. At Sequence 8 a blow ends the poem |
| Darkness | Undertow | 7 | like the player's | 8 s | its target has 4 Tide or more. Light keeps it out |
| Darkness | Nightmare Limbs | 7 | like the player's | 35 s | its target is within 12 blocks: four limbs for 20 seconds, each can be torn off |
| Darkness | Pacify | 6 | like the player's | 21 s | its target is within 14 blocks and in sight |
| Darkness | Requiem | 6 | 4 s of standing still, then a Knell | 16 s | its target is within 16 blocks and in sight |
| Darkness | Knell | 6 | like the player's | 7 s | its target is within 24 blocks and in sight. It goes on to whoever is Calm |
| Darkness | Tap a Tooth | 5 | 6 and the mark of the spirit | 6 s | its target is within 20 blocks and in sight, five times in all. The spirit strikes where you stood: step away |
| Darkness | Wild Hunt | 5 | half of the player's | 30 s | two spirits or more are left in its teeth |
| Darkness | Dark Mist | 4 | like the player's | 35 s | it has less than 70% health |
| Darkness | Erase a Part | 2 | your legs, 4 s | 25 s | its target is within 20 blocks and in sight |
| Darkness | Cross Out | 2 | like the player's | 8 s | its target is within 22 blocks and in sight. It stands still while it draws |
| Darkness | Unwritten | 2 | like the player's | 20 s | its target is a player within 32 blocks and in sight |
| Darkness | Reveal | 2 | like the player's | 20 s | its target is hidden |
| Darkness | Curse of Misfortune | 4 | like the player's | 35 s | its target is within 28 blocks, in sight and has no black star yet |
| Darkness | Let It Happen | 4 | like the player's | 10 s | its target is within 28 blocks, in sight and has Misfortune |
| Darkness | Ill-Fated Ground | 2 | like the player's | 45 s | its target is within 32 blocks. Leave the ground |
| Darkness | Black Charge | 1 | like the player's | 12 s | its target is within 28 blocks and in sight. The ground trembles for half a second, then it rides straight ahead |
| Darkness | Wolf's Jaws | 4 | like the player's | 6 s | its target is within 28 blocks and in sight. Keep moving |
| Darkness | Night Domain | 4 | like the player's | 50 s | its target is within 12 blocks: black water inside. Shoot from outside |
| Darkness | Demonic Wolf | 4 | like the player's | 2 min | it has less than 60% health |
| Darkness | Sword of Darkness | 3 | like the player's | 35 s | its target is within 20 blocks and in sight: a second to draw it, then four waves. A ward or light of 12 and more saves you |
| Darkness | Reap | 0 | 250 | 25 s | its target is within 40 blocks and in sight: half a circle after one second. Get behind it |
| Darkness | The Look | 3 | like the player's | 15 s | its target is within 24 blocks and in sight |
| Darkness | Your Deepest Fear | 3 | like the player's | 25 s | its target is within 24 blocks and in sight, and nothing haunts it yet |
| Darkness | Something in the Dark | 3 | like the player's | 45 s | its target is within 24 blocks. It only touches who moves in light below 7 |
| Darkness | Dead of Fright | 2 | like the player's | 12 s | its target is within 16 blocks and in Horror |
| Darkness | The Night Looks Back | 0 | like the player's | 45 s | its target is within 40 blocks. Do not move while the eye is open |
| Darkness | Nightfall | 0 | night on 96 blocks for 2 min, and the lamps go out | 130 s | its target is within 64 blocks. In the dark it cannot die: bring light |
| Darkness | Servant of Darkness | 1 | by itself: killed where the light is below 8 it comes back after 3 s with half its health, three times at most | | Kill it where it is bright |
| Planeswalker | Door Opening | 9 | 250 | 5 s | its target is 6 to 16 blocks away, or behind a wall: it steps out of a Door beside it |
| Planeswalker | Slip Free | 9 | 400 | 20 s | it is rooted, burning or under a harmful effect: all of it ends (Teleport roots too from 4) |
| Condenser | Piercing Ray | 6 | 2450 | 8 s | its target is within 28 blocks and in sight: 40 damage to each enemy on the line, and Dimmed |

What a mob's ability deals to a player is halved (`DAMAGE_TO_PLAYERS`): the player numbers were made against mobs. A mob's cast is remembered like a player's: the crystal ball shows it as its last power, Replication can copy it, and a watching Record writes it down.

`/beyondermob info <mob>` shows its spirituality and each ability it knows, with "ready" or why not.

### Every ability

A Beyonder mob knows **every** ability its Pathway and Sequence give a player: each key in both its normal and its sneak
form, each entry of each wheel, and each two-key combo. `MobAutoKit` (in `beyonder_mobs`) fills in, the first time
`MobAbilities` is asked, every one a Pathway's `...Mobs` class has no hand-made version of:

- **Wheel entries**: every entry of every wheel of the Pathway, with the entry's own name, Sequence and icon (its menu
  hover text is the wheel's), at most the player's cost, and at least the player's cooldown. The wheel's key is the
  key a hand-made entry of it is on, else the key named like the wheel. A wheel that serves several keys
  (`..._basic`) gives each entry the key of its Sequence.
- **Keys without a wheel**: the normal form, and the sneak form (named by the Pathway's guide where it has one, else
  "Name (sneak)"), unless the `...Mobs` class already has a version of it.
- **Combos** (`AbilityCombos`): one each, on the combo's first key.

It never replaces a hand-made version: one with the same id, wheel entry or name is skipped, and a hand-made one
registered later replaces the filler of the same id. A filled ability is a short `MobKit` version in its Pathway's
color, of the kind its name (else its wheel description) says it is:

| Kind | Words (some) | What the mob does | Mob cooldown at least |
| --- | --- | --- | --- |
| Bolt | anything else: spear, blade, fire, lightning... | a line to its target and a hit (fire words set it alight) | 4 s |
| Area | storm, wave, burst, field, meteor, around... | close: a burst round itself; further: a zone under its target that strikes 3 times | 10 s |
| Control | bind, chain, seal, halt, decree, dream, charm... | its target held (as a root) and slowed, and a light hit | 10 s |
| Curse | curse, decay, plague, blood, theft, doom... | poison (wither from Sequence 5) and weakness, and a light hit | 10 s |
| Light | light, sun, holy, radiance, justice... | a hit, glowing and a moment's blindness | 6 s |
| Insight | read, sight, divination, record, mark... | its target glows and is weakened (marked) | 8 s |
| Support | heal, bless, ward, shield, luck... | heals and strengthens an ally (`support()`: its friend's player, else itself) | 15 s |
| Self | form, rage, armor, body, conceal... | strength, resistance and speed on itself (invisible for concealment words) | 25 s |
| Mobility | teleport, dash, door, travel, wings... | far: steps up to its target and strikes; close and hurt: steps away | 6 s |
| Summon | summon, raise, servant, army, wraith... | two servants (three from Sequence 4) for 30 s, within `MAX_SUMMONS` | 30 s |

A key's sneak form takes another kind than its normal form where it can (a bolt's sneak form is an area...). Damage
and cost go by Sequence (`MobKit.damage`, `MobKit.cost`). `MobAutoKit.ENABLED = false` keeps only the hand-made ones, and `MobAutoKit.handMadeOnly(PATHWAY)` in a `...Mobs.register()` does so for one Pathway (the Black Emperor's: each of its mobs says a rule out loud, and the rule has a gap).
To give a filled one its real behaviour, register a hand-made version in the Pathway's `...Mobs` class with the same
Pathway, key and entry: it takes its place.

### Tuning casting

At the top of `BeyonderMobRules.java`, "Casting":

| Setting | Default | What it does |
| --- | --- | --- |
| `MOBS_CAST` | true | false: no mob casts |
| `SPIRITUALITY_SHARE` | 0.5 | its bar, as a share of a player's of the same Sequence |
| `REGEN_SHARE` | 0.5 | how fast it comes back, as a share of a player's |
| `THINK_EVERY` | 20 | ticks between its chances to cast |
| `CAST_CHANCE` | 0.35 | the chance it casts at each of those, when it can |
| `CAST_PAUSE` | 60 | ticks after any cast before the next |
| `COOLDOWN_SCALE` | 1.0 | every mob cooldown times this |
| `FIGHT_RANGE` | 32 | how far its target can be |
| `DAMAGE_TO_PLAYERS` | 0.5 | what its abilities deal to players, times this |

An ability's own cooldown and weight are in its Pathway's `...Mobs` class.

### A kit for a new Pathway (when its player abilities are written only for players)

Write `NewPathwayMobs` in its package (copy `TyrantMobs`) and add `NewPathwayMobs.register();` to the static block of `MobAbilities`. `MobKit` has the pieces: `MobKit.ability(P, key, sneak, name, sequence, cooldown, range)` (cost by Sequence), `MobKit.damage(sequence)`, `bolt`, `burst`, `zone`, `volley`, `summon`/`canSummon`, `effect`. Mobs already spawn as the new Pathway without it (every Pathway in `SequenceCommands.PATHWAYS` does); they just only melee until it exists.

### Giving mobs another ability (one that is already made for players)

1. Open the Pathway's `...Mobs` class (for a Pathway without one, copy `JusticiarPathwayMobs` into its package, and add `NewPathwayMobs.register();` to the static block of `MobAbilities`).
2. Make the constants the ability needs package-private (remove `private`), so the mob version uses the same numbers.
3. Register it in `register()`:

```java
MobAbilities.register(MobAbility.of(PATHWAY, 4, MobAbility.NORMAL)   // key 4 of PathwayAbilities, not sneaking
        .cost(VERDICT_COST)                 // the player's cost
        .cooldown(200)                      // ticks, a mob's
        .range(16).sight()                  // or .anyRange() for a cast on itself
        .when((mob, target, sl) -> ...)     // optional: only when it is worth it
        .weight(10)                         // optional: how often it is picked (default 10)
        .cast(MyPathwayMobs::verdict));
```

   Its name and Sequence come from `PathwayAbilities` (key 4). A sneak form gets `.named("...")`, and `.sequence(n)` if it needs a stronger Sequence than the key.
4. Write the cast: `private static boolean verdict(Mob mob, LivingEntity target, ServerLevel sl)`. Copy the player version's body and swap the player parts:

| Player version | Mob version |
| --- | --- |
| `Spells.aimEnemy(player, sl, range)` | `target` (already checked for range and sight) |
| `Spells.enemiesAround(player, ...)`, `enemiesOnLine` | `MobSpells.enemiesAround(mob, ...)`, `MobSpells.enemiesOnLine` |
| `Spells.strike(player, target, dmg)` | `MobSpells.strike(mob, target, dmg)` |
| `player.getLookAngle()` | `MobSpells.face(mob, target)`, then `MobSpells.toward(mob, target)` |
| `Beyonder.hasSequence(player, n)` | `MobSpells.hasSequence(mob, n)` |
| `Spells.casterStillHere(player, sl)` | `MobSpells.casterStillHere(mob, sl)` |
| `Cooldowns`, `pay(...)`, messages to the player | nothing: `MobCasting` does the paying and the cooldown |

   Return true when it went off, false when it refused (nothing is spent then).
5. The ability's looks (`...Fx`) usually take a `Player`. If the method only uses where the caster is and where it faces, change its parameter to `LivingEntity` (the player calls still compile). That is how `JusticiarPathwayFx.halt`, `PlaneswalkerFx.doorOpening` and `CondenserFx.piercingRay` were done.

Some abilities are not worth porting as they are: ones that open a wheel, need the player's screen or items, or are a toggle the same key ends. Give mobs a simple version of those instead.

For code:

```java
MobCasting.whyNot(mob, ability)            // NONE, or why it cannot cast it now
MobCasting.tryCast(mob, ability, target, sl)  // cast now, with every check
MobCasting.addBlocker((mob, ability) -> ...)  // one more thing that keeps mobs from casting
MobCasting.addWatcher(new MobCasting.CastWatcher() { ... })   // before(mob, ability, target, sl) right before cast() runs,
                                           // after(..., wentOff) once it returned: every tryCast, orderedCast and forceCast
MobCasting.addFizzle((mob, ability, target, sl) -> ...)   // true: this cast comes to nothing. Paid for, cooling down, but it does not run
MobAbilities.knownBy(mob)                  // what its Pathway and Sequence give it
MobSpirituality.get(mob) / spend(mob, n) / add(mob, n)
Casts.mobCast(mob, sl, cast)               // remember a mob's cast and tell the AnyCasterListeners (MobCasting does this)
Casts.addAnyCasterListener((caster, sl, cast) -> ...)   // hear players' and mobs' casts alike
```

## Changing the numbers

Everything is at the top of `BeyonderMobRules.java`:

```java
public static final Rule HOSTILE = Rule.chance(0.05)                           // 5% of hostile mobs
        .pathways(MOB_PATHWAYS)
        //        Sequence  weight  extra health  extra damage   (0.5 = +50%)
        .sequence(9,        55,     0.25,         0.15)
        .sequence(8,        25,     0.50,         0.30)
        ...
```

- **How many are Beyonders**: the number in `Rule.chance(...)` (0.05 = 5%).
- **How rare a Sequence is**: its weight. Weights are compared with each other in the same Rule, so 55 / 25 / 12 / 6 / 2 means 55%, 25%, 12%, 6%, 2%. Make a weight smaller to make it rarer, 0 to switch it off.
- **Which Sequences**: add or remove `.sequence(...)` lines.
- **Which Pathways**: every Pathway in `SequenceCommands.PATHWAYS`, so a new Pathway spawns as mobs by itself. To keep one out, add its name to `NO_MOB_PATHWAYS`. What a Pathway's mobs cast is its `...Mobs` class (registered in `MobAbilities`); without one they still spawn, drop their characteristic and can be grazed, but only fight in melee.
- **Bosses**: `BOSS` the same way.

## A custom mob later

- A hostile one (its class implements `Enemy`) is already a `HOSTILE` Beyonder at 5%; nothing to do.
- A boss, or a mob with odds of its own, gets one line in the static block of `BeyonderMobRules`:

```java
register(ModEntities.MY_BOSS.get(), BOSS);
register(ModEntities.MY_GHOUL.get(), Rule.chance(0.20).pathways(JusticiarPathway.PATHWAY)
        .sequence(8, 70, 0.5, 0.3)
        .sequence(7, 30, 1.0, 0.5));
register(EntityTypes.SILVERFISH, Rule.NEVER);          // a hostile mob that is never one
```

`register` can also be called from common setup or from the mob's own registration, any time before it spawns.

## For code

```java
Beyonders.isBeyonder(target)               // a player with a Pathway, or a Beyonder mob
Beyonders.pathwayOf(target)                // "none" when not
Beyonders.sequenceOf(target)               // 10 (Beyonders.NO_SEQUENCE) when not
Beyonders.abilitiesOf(target)              // what its Sequence gives it
Beyonders.takeableFrom(target)             // the stealable ones of those
Beyonders.randomTakeable(target, random, null)
Beyonders.describe(target)                 // "Justiciar, Sequence 7"

BeyonderMobs.make(mob, "Justiciar", 7) // whatever its Rule says (and a full spirituality bar)
BeyonderMobs.summon(sl, EntityTypes.ZOMBIE, pos, "Condenser", 3)  // a new mob that already is one (rituals, structures, boss fights)
BeyonderMobs.clear(mob)
BeyonderMobs.roll(mob)                     // by its Rule
BeyonderMobs.castOf(mob, sl, random)       // a cast of one of its abilities, for Record
```

How strongly a player's own Pathway gathers round them can be changed, once in a static block: `BeyonderMobs.addConvergence(player -> hides(player) ? 0 : 1)` (1: as ever, 2: twice as many, 0: none of it is born near them). `BeyonderMobs.convergenceOf(player)` asks. The Door Pathway's Seal Away uses it.

Use `Beyonders` (not `SoulCore`) in any new ability that reads, steals or judges someone else's powers, so it works on mobs too.

Each mob is rolled for once, on the first tick it is seen (by then a summon is already marked as one). What it is, and that it was rolled, is saved in the mob's persistent data (`circle_of_inevitability_beyonder_mob`, `circle_of_inevitability_beyonder_rolled`). Mobs that were in the world before this existed are rolled the first time they are loaded.

## Commands

Op level 2:

| Command | What it does |
| --- | --- |
| `/beyondermob summon <entity> "<Pathway>" <sequence> [pos] [count]` | Summons new mobs that already are Beyonders of that Pathway and Sequence (any living mob, Sequence 9 to 0, up to 64 at once) |
| `/beyondermob set <targets> "<Pathway>" <sequence>` | Makes them Beyonders of that Pathway and Sequence |
| `/beyondermob clear <targets>` | Plain mobs again |
| `/beyondermob reroll <targets>` | Clears them and rolls again by their Rule |
| `/beyondermob info <target>` | Its Pathway, Sequence, what can be taken from it, its spirituality, and each ability it can cast (ready, or why not) |
| `/beyondermob summon ... [pos] [count] friend` | Summons them as your friends |
| `/beyondermob summon ... [pos] [count] dummy` | Summons them as training dummies (every lock on, facing you) |
| `/beyondermob friend <targets> [player]` | They add you (or that player) as a friend |
| `/beyondermob unfriend <targets>` | They are no one's friend again |
| `/beyondermob lock <targets> movement\|attacks\|facing\|free_casts\|unkillable\|auto_refill\|all [true\|false]` | Turns a setting on (or off); `all` = every dummy setting |
| `/beyondermob unlock <targets>` | Every setting off, no repeat cast |
| `/beyondermob repeat <mob> "<ability>" [target] [seconds]` | It casts that ability at the target (else you) every few seconds; `repeat <mob> stop` ends it |
| `/beyondermob friends` | Your friends list (also the key U, "Beyonder mob friends list", for anyone) |
| `/beyondermob friendlimit [n]` | Shows or sets how many friends a player can have around (saved as `beyonderMobFriendLimit` in the common config) |
| `/beyondermob stats <targets> [true\|false]` | Shows (or hides) the live stats readout over them |
| `/beyondermob menu <mob>` | Opens its command menu |

Examples:

```
/beyondermob summon zombie "Justiciar" 7                 a Sequence 7 Justiciar zombie where you stand
/beyondermob summon skeleton "Planeswalker" 5 ~ ~ ~5 3       three Sequence 5 Planeswalker skeletons, 5 blocks away
/beyondermob summon wither "Condenser" 0                   a Sequence 0 Condenser Wither
/beyondermob summon villager "Justiciar" 9               any living mob works, not only hostile ones
```

A summoned one spawns the way `/summon` spawns it (a skeleton has its bow), with the health, damage, name and aura of its Sequence, and drops its characteristic when it dies like any other. A mob from another mod is named by its full id (`mymod:ghoul`). The Sequence is not limited by the mob's Rule: a zombie can be Sequence 0.

## Friends and the command menu

`MobFriends` and `MobCommand` (in `beyonder_mobs`).

- **Friend** (command only: `/beyondermob friend`, or `summon ... friend`): it never targets or hurts you or your side, fights what you hit and what hits you (else the nearest monster; never a mob with its attacks locked, so it leaves training dummies alone unless told to Attack), follows you (teleports past 32 blocks) or stays where told, never despawns, and is on your `/friend` list so your spells spare it. Up to `MobFriends.MAX_FRIENDS` (5) around at once.
- **Command menu**: sneak + right-click the mob with an empty hand (its friend, or anyone with cheats for any Beyonder mob), or `/beyondermob menu`, or click it in the friends list. A list of every ability its Pathway and Sequence give it; click one to make it cast it at what you look at (else what it fights, else you if it is not your friend). Right-click one to turn it off (or on) for what it casts on its own (`MobCommand.castsOnItsOwn`); orders and its repeat cast still use it. Side panel (`MobCommand.SIDE`, one line per button, each with hover text): Follow, Guard, Stay (friends), Target, Repeat cast, Pathway & Sequence, Settings, Show stats, Refill, Send away. The side panel scrolls when it is long.
  - **Target**: pick who it fights: what you look at, you, or any creature within `TARGET_LIST_SIZE`/`TARGET_LIST_RANGE` (40, 32 blocks), nearest first; Clear lets go. It keeps that target (no other) until it dies or is `TARGET_RANGE` (64) away; abilities you pick and its repeat cast go at it too. While it has a set target it skips the `CAST_CHANCE` roll: every time it thinks (1 s) it casts whatever is ready at it, so it attacks nonstop. With attacks locked it only aims its casts there. A friend cannot target its friend's side. `/beyondermob target <mobs> <target>|clear`; `MobCommand.setTarget(mob, targetOrNull)`. The friends list's Attack sets it too.
  - **Repeat cast**: pick an ability; it casts it every 1/2/3/5/10 s (the side button cycles `MobCommand.REPEAT_INTERVALS`) at what you looked at, else you. Its cooldowns and spirituality apply unless Free casts is on.
  - **Pathway & Sequence**: pick a Pathway (it becomes one at its current Sequence); Stronger / Weaker change the Sequence.
  - **Settings**: one row per `MobCommand.Lock` (click to flip), plus Make it a dummy, All off.
- **Orders** (`MobFriends.Order`): Follow (fights what you fight), Guard (follows, fights only what attacks you or it), Stay (holds the spot). Attack (friends list): they go after what you looked at as you opened the list (under the crosshair, else within `MobCommand.AIM_SLACK_DEGREES`, 6°) (`MobFriends.attack`), up to `FOCUS_RANGE` (64) away, until it dies.
- **Friends list** (`MobCommand.openFriends`; key U or `/beyondermob friends`): every friend with its Pathway, health, distance and order; click one for its menu from afar. Side: Attack, All follow, All guard, All stay, Call to me (same dimension).
- **Stats** (`MobStats`; menu, `/beyondermob stats <targets> [true|false]`, on for dummy summons): a live panel on the right of the HUD, for the mob you look at (or the nearest within 12 blocks): health, absorption, armor, spirituality and its regen, damage taken since the last Refill and per second, the last `LOG_SIZE` (5) hits with what dealt each (`MobStats.sourceOf`: the dealer's last ability within 10 s, melee, or the damage type), damage per source, its target, friend, settings, repeat cast, cooldowns and effects.
- **Helping abilities** (`MobAbility.support()`, a blessing, a heal, a ward): picked in the menu or as a repeat cast they go on what you look at, else on you (`MobCommand.allyFor`); on its own a friend casts them on its player, any other mob on itself (`MobCasting.supportTarget`). Their `when()` gets that ally. `.describe("...")` sets a mob ability's own hover text (else the wheel entry's or the guide's). Example: a Wheel Of Fortune friend's Bestow Luck and Words of Fortune raise your luck by themselves.
- **Settings** (`MobCommand.Lock`, saved with the mob; another is one line in the enum): movement (no walking or flying; knockback still moves it), attacks (no target, no melee, no casting on its own; ordered casts still go), facing (keeps one direction; from the menu it turns to face you first), free casts (ordered and repeat casts cost nothing and skip cooldowns), unkillable (health never below 1; `/kill` and the void still kill it), auto-refill (`AUTO_REFILL_DELAY`, 3 s, after the last hit: health, spirituality, cooldowns; the damage count is kept). A dummy summon and `lock all` turn on the ones marked `dummy` (all but free casts).

## Not done yet

- Every ability of every Pathway, wheels included, is castable by its mobs now (`MobAutoKit`, "Every ability"
  above). The ones still filled in rather than hand-made only have the short `MobKit` version of their kind.
- Every Pathway has a mob kit now (the game test `-PbeyonderMobTests` fails if a Pathway has none). Some kits are the player abilities themselves (Frenzied Mage, Demoness...); the ones made 2026-12-08 (Tyrant, Sun, Left Hand Of Decay, Ferry Man, Death, Hanged Man, Abyss, Wheel Of Fortune, White Tower, Visionary, Sublunary Eye), Chaos Mist (2026-12-22, `ChaosMistPathwayMobs` and `ChaosMistPathwayHigherMobs`) Eternal Edict (2026-12-22, `EternalEdictMobs` and `EternalEdictHigherMobs`), Second Law (2026-12-23, `SecondLawMobs` and `SecondLawHigherMobs`; from Sequence 6 it comes back once out of a sick mob nearby), Everlasting (2026-12-24, `EverlastingMobs` and `EverlastingHigherMobs`; it says or shows everything before it does it, and hangs back while it speaks or sings), Tail Devourer (2026-12-24, `TailDevourerMobs` and `TailDevourerHigherMobs`; up to Sequence 5 any food on the ground is worth more to it than you are, and from 3 a killing blow costs it a head first) and Chaos Primogenitor (2026-12-25, `PrimogenitorMobs` and `PrimogenitorHigherMobs`; strike a child of its, and it breaks off what it was doing and wants only you) are short mob versions built from `MobKit`, with each Pathway's own looks.
- Mobs from spawners can be Beyonders too, so a spawner farm yields characteristics. If that is too generous, the roll can skip `EntitySpawnReason.SPAWNER` mobs.
