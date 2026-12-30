# Door

Every living thing is shut with seven locks. You open them one after the other, and then you slam the Door. Code: `blasphemy_slate/beyonder_characteristics/door_pathway/`. Looks and sounds: [EFFECTS.md](EFFECTS.md), models: [MODELS.md](MODELS.md). It is not the [Planeswalker](../PLANESWALKER.md), which is the old pathway of this name.

Play it: `/beyonder pathway @s "Door"`, `/beyonder sequence @s 0`. Sneak + a key opens the list, the key alone repeats the pick. In game `/beyonder` has a page for it (`DoorGuide`). There are no cooldowns; between two casts of a held key are 8 ticks.

**Built so far: keys 1 to 3 (G, H, J)**, the locks, the standing Doors and what works by itself at those Sequences. Keys 4 to 7, the forms, the potions, the ritual and the Uniqueness follow.

## Built

| What | Where |
|---|---|
| The seven locks | `DoorLocks` (on `status/Locks`) |
| Standing Doors | `StandingDoors` (on `combat/Passages`) |
| Growing: every step and every number per Sequence | `DoorGrowth` (on `menu/GrowthList`) |
| Where a cast begins: your eyes, a peephole, a veil, your mind | `Eye` |
| Key 1, Door (9): Keyhole, Door Opening, Open Yourself, Peephole (7), Wooden Door (2), Open or Close Everything (0) | `Keyhole`, `DoorOpening`, `Openables`, `Portals`, `OpenYourself`, `Peephole`, `WoodenDoors`, `Everything` |
| Key 2, the Magician's tricks (8): twelve tricks and nine Acts | `Tricks`, `Acts` |
| Key 3, Position (7): Slam the Door, Crystal Ball, Interference, Dimension Sight (2), Star Key, Exchange, Same Place, Lost (1), Where It Was, Where It Will Be, Where Its Mind Is (0) | `Slam`, `CrystalBall`, `Trails`, `Interference`, `Veils`, `StarKey`, `Places`, `Times` |
| Coordinates: places with a name, from Sequence 5 on: 4, 8, 16, 32 and any number from 1 on | `Coordinates` |
| By itself: Hard to keep, Audience, Premonition | `DoorPassives` |
| Beyonder mobs | `DoorMobs` |
| The page in the guide | `DoorGuide` |

## The locks

Each opener has locks of their own in a victim. A lock stays open 15 seconds, 10 in players and bosses, and 15% longer for each Sequence. **Each open lock makes everything you do to them 6% stronger** (the Slam counts its locks itself). Milk shuts them all.

| Lock | While it is open | Opened by |
|---|---|---|
| Door | Armour and shields count a third less against you | Keyhole, Wind, Electric Shock, Ignition |
| Position | They show through walls, the Slam follows them, the Keyhole bends to them | Flash, Loud Noise, Crystal Ball |
| Space | They cannot teleport | A walk through your Door, Gas Transfer, Object Manipulation, Escape Trick |
| Concealment | Nobody can heal or strengthen them | Black Screen, Fog |
| Seals | They move and strike a fifth slower | Freezing, Tumble |
| Replication | Waits for key 4, which reads it | Every Keyhole at Sequence 0 opens the next lock; Open Everything opens all |
| Conceptualization | A fifth of their blows go through you | The same, until key 6 |

Three are control. Seven, wide open: they are helpless and the Slam does half as much again.

## Prices and damage

The tricks cost what the table says at Sequence 8; an ability never costs less than 1/50 of your whole bar, 1/20 once it has taken one of its steps. The Keyhole and the Slam have a price for every Sequence. The second trick of an Act costs half, and everybody who watches you takes 5% off your tricks (40% at most). One blow never takes more than half of a player's health, three quarters from Sequence 2 on.

| Sequence | 9 | 8 | 7 | 6 | 5 | 4 | 3 | 2 | 1 | 0 |
|---|---|---|---|---|---|---|---|---|---|---|
| Keyhole: damage | 4 | 6 | 8 | 11 | 15 | 19 | 25 | 32 | 40 | 50 |
| Keyhole: price | 30 | 45 | 120 | 320 | 800 | 1500 | 2700 | 4000 | 5500 | 7500 |
| Slam: damage |  |  | 8 | 10 | 14 | 18 | 26 | 36 | 48 | 64 |
| Slam: for each open lock |  |  | 3 | 4 | 5 | 7 | 9 | 12 | 15 | 20 |
| Slam: price |  |  | 260 | 800 | 2200 | 5000 | 9000 | 14000 | 19000 | 26000 |
| Door Opening: blocks deep | 4 | 6 | 8 | 12 | 16 | 24 | 32 | 48 | 64 | 160 |
| Open Yourself: wounds you for | 5 | 4 | 3 | 2 | 0 | 0 | 0 | 0 | 0 | 0 |
| Open Yourself: ticks | 20 | 20 | 20 | 20 | 30 | 30 | 30 | 30 | 50 | 50 |

Other damage and times of tricks and Acts grow by 15% a Sequence (`DoorPathway.grown`).

## Standing Doors

They stand for 20 seconds: 2, 2, 3, 3, 5, 7, 9, 12, 16 and 22 of them at Sequences 9 to 0. You and your friends come out of the one you look at, shots too. An enemy who walks in comes out of the one farthest from you, with the Space lock open. They can be broken (20 health at first, not at all at Sequence 0). From Sequence 5 on an enemy's shot comes out facing whoever shot it. Door Opening, the Slam (from 5) and the Star Key leave them behind.

## The tricks (key 2)

| Trick | Price | What it does |
|---|---|---|
| Flash | 60 | Whoever looks your way within 8 blocks is blind for 3 seconds and loses you. Opens the Position lock. |
| Loud Noise | 60 | A bang where you look, up to 24 blocks away: creatures turn to it, and whoever stands close is deaf and stops what it was doing. Opens the Position lock. |
| Black Screen | 80 | A dark curtain for 8 seconds. No shot and no look gets through, but you and your friends do, unseen for 2 seconds. Opens the Concealment lock. |
| Fog | 90 | Fog for 15 blocks around you, 12 seconds long. Enemies see 3 blocks far in it. Opens the Concealment lock. |
| Gas Transfer | 60 | Look at a cloud of poison, dragon's breath or potion to take it, then where it should go. It takes the poison out of your own lungs too. With nothing to take it is bad air: poison for 4 seconds. Opens the Space lock. |
| Object Manipulation | 50 | Moves a thing within 5 blocks: a lever, a lid, an item into your hand, a shield aside. Or it bounces off somebody's head for 4. Opens the Space lock. |
| Escape Trick | 100 | Within 3 seconds after another trick you are suddenly 6 blocks away, and an image of you stays for 3 seconds. Opens the Space lock in whoever strikes it. |
| Freezing | 80 | A ray of 10 blocks: 6 damage, and half as fast for 3 seconds. Water freezes. Opens the lock of Seals. |
| Tumble | 70 | Somebody within 12 blocks slips and lies for 1.5 seconds. Aimed at the ground it greases 5 blocks around for 8 seconds. Opens the lock of Seals. |
| Wind | 70 | A gale 10 blocks long: it throws everything back 8 blocks, turns arrows around and blows out fire. Opens the Door lock. |
| Electric Shock | 70 | By touch, or along whatever conducts: water, copper, iron, armour. 8 damage and half a second stunned. Opens the Door lock. |
| Ignition | 60 | You snap your fingers, and what you look at within 3 blocks burns: 4 damage and 5 seconds of fire. Candles, campfires, TNT and Creepers too. Opens the Door lock. |

Two of them within 4 seconds are an **Act**, and the wheel marks the one that would finish it:

| Act | First | Then | |
|---|---|---|---|
| Shatter | Freezing | Loud Noise | The ice bursts: 12 damage, and 5 to everything within 3 blocks. |
| Burning mist | Fog | Ignition | The fog burns up at once: 10 damage to everybody in it. |
| Storm in a jar | Fog | Electric Shock | The shock jumps through all of the fog: 8 damage and 1 second stunned. |
| Firedamp | Gas Transfer | Ignition | The gas goes off where you put it: 12 damage within 3 blocks. No blocks break. |
| Fire breath | Wind | Ignition | A flame 8 blocks long: 8 damage and 5 seconds of fire. |
| Grease fire | Tumble | Ignition | The slick burns for 6 seconds, 3 damage a second. |
| Grapeshot | Object Manipulation | Wind | Gravel, sand and whatever lies about fly: 10 damage in a line of 12 blocks. |
| Curtain call | Flash | Black Screen | Creatures within 16 blocks stare at the curtain for 4 seconds, and your blows from behind do half as much again. |
| Vanishing act | Black Screen | Escape Trick | Nobody sees you for 6 seconds and creatures forget you. Your first blow ends it. |

## How each ability grows

**Keyhole.** *8:* A trick from the last 4 seconds rides along: frost slows, fire burns, a shock jumps to one more. *7:* It bends up to 45 degrees toward whoever's Position lock is open, around a corner too. *6:* Every third ray comes twice. *5:* It also comes out of up to four of your standing Doors near the target, for a third of the damage each. *4:* Nobody sees it coming, no shield goes up, and creatures do not know who it was. *3:* It pins for half a second, once every 3 seconds, and goes through barriers and one wall. *2:* Three at once, each on another enemy. *1:* No aim and no line of sight, anywhere within 64 blocks. *0:* Every ray opens one more of the seven locks.

**Door Opening.** *7:* Friends can follow you for 3 seconds. *5:* You come out of any standing Door you look at, and it reaches 16 blocks. *4:* It opens a ban on teleporting: 2 seconds of work. Aimed at nothing, it opens your Ender Chest in the air. *3:* It opens nearly any cage, dome, wall or ward of somebody else: 1 second. *2:* It stays as an open passage for as long as you like. Use it on the passage to close it. *1:* It leads into places that somebody has hidden from the world. *0:* No cast any more: walls open where you walk. Sneak to stay out.

**Open Yourself.** *8:* It wounds you for 4. *7:* It wounds you for 3. *6:* It wounds you for 2. *5:* It does not wound you any more, and lasts 1.5 seconds. *4:* What flies through you comes out of your nearest Door, at whoever sent it. *3:* Poison, curses and fire fall out of you as well. *2:* You can open a friend: look at them. *1:* 2.5 seconds, and you can strike meanwhile. *0:* One blow in four goes through you without any cast.

**Peephole.** *5:* With no wall before you it looks out at one of your Coordinates. *4:* You hear what is there, and nobody notices the hole. *3:* Your hand fits through: use, take and place things there. *2:* Use somebody through the hole, and you pull them out. *0:* Use the key again, and you step to where you look from.

**Wooden Door.** *1:* Six of them, and they can lead into other worlds or to a friend. *0:* Twelve, nobody can break them, and you decide where they lead your enemies.

**Flash.** *7:* The blinded lose each other as well and strike whoever is nearest. *1:* Starlight: for 6 more seconds they see you where you are not.

**Loud Noise.** *7:* It is any sound you choose from the list: creatures run after it, or from it. *1:* Nobody can tell where a sound comes from, and powers that need a voice fail for 6 seconds.

**Black Screen.** *4:* It swallows what flies into it and spits all of it out when it falls. *0:* It falls over 32 blocks: a night that only your side sees through.

**Fog.** *4:* Nobody in it can be aimed at. *0:* Enemies in it forget what they came for and wander off.

**Gas Transfer.** *5:* Aimed at somebody it takes the air out of their lungs: 3 damage a second for 5 seconds. *2:* It moves whole fields: somebody else's zone goes where you want it, and is yours there.

**Object Manipulation.** *5:* Blocks too, from 16 blocks away: pull one out from under somebody. *2:* Ten things at once, 6 damage each.

**Escape Trick.** *7:* 12 blocks. *5:* No other trick is needed first. *2:* Three images run off in three directions.

**Freezing.** *3:* Frozen solid for 1.5 seconds. *1:* Frozen until you let go, 10 seconds at most, players and bosses 3.

**Tumble.** *3:* Whoever falls cannot get up for 3 seconds. *1:* The ground itself gives way under everybody within 12 blocks.

**Wind.** *4:* It tears doors open, and shields and weapons out of hands. *0:* It comes from every side at once, 24 blocks around, and you are its eye.

**Electric Shock.** *4:* It needs no conductor and jumps to four more. *0:* It runs through open locks: 10 more damage for each.

**Ignition.** *4:* Anything you can see burns, and water does not help. *0:* One snap, and every enemy in sight burns.

**Acts.** *6:* An Encore: the Act comes again a second later at half strength. *2:* Acts play out of your standing Doors as well.

**Slam the Door.** *6:* Whoever it kills leaves a page: the strongest power it had. *5:* It stays as one of your standing Doors. *4:* Only the one who stands in it sees or hears it. *3:* The frame holds its target, players and bosses for half the time. *2:* It slams a second time at 40%. *1:* Anywhere within 64 blocks, through any wall. *0:* It shuts on every enemy within 48 blocks that has a lock open.

**Crystal Ball.** *5:* It finds people. *4:* 1 second, 10,000 blocks, and it knows what happened at a place. *2:* No ball needed: the stars answer at once, for other worlds too. *1:* It is never wrong, not even about secrets. *0:* It answers for tomorrow: for 10 seconds you see everybody where they will stand 3 seconds from now.

**Interference.** *5:* Friends within 8 blocks are covered too. *4:* 5 minutes, and whoever looks for you is led to where you looked when you cast it. *2:* An image of you waits at the end of the false trail. *1:* Whoever looks for you is found: you see them, and their Position lock opens however far away they are.

**Dimension Sight.** *1:* It reaches into other worlds, and you can pull somebody out of the picture: strike them through it. *0:* Three veils at once, and what flies into one comes out of another.

**Star Key.** *0:* Turned the other way round, it brings the thing to you.

**Exchange.** *0:* Whole groups: everybody within 6 blocks of one for everybody within 6 blocks of the other.

**Same Place.** *0:* Up to six things in one place, and each takes 90 for every other one.

**Lost.** *0:* Everybody within 24 blocks at once.

**Hard to keep.** *7:* Holds on you end a third sooner. *5:* They last half as long. *3:* None lasts longer than 2 seconds.

**Audience.** *5:* Each one who watches makes your tricks 3% stronger too. *2:* Your own images count as watchers.

**Premonition.** *4:* 1.5 seconds early. *2:* A line shows how the blow will go. *1:* Once every 30 seconds you are simply not there.

## Two presses

Exchange, Same Place and Where It Will Be take two presses: the first marks (free), the second acts and is paid. At Sequence 0 Same Place marks up to six: press at nobody, or at a wall, to bring them together. The Star Key is paid when the stars have found the thing, and the next press opens the Door there. Gas Transfer takes a cloud with the first press and puts it down with the second. Pressing Peephole, Dimension Sight or your own mind again always ends them, and that is free.

## A server that wants chests left alone

`doorOpensOthers` in the config, off: Door Opening does not touch the locks of other players and only keeps creatures out.

## Add your own

**One more step for an ability** ("from Sequence 6 on it also ..."): one `.at(6, "...")` in its line of `DoorGrowth`. The hover text, the guide and the message on advancing have it at once. What it does goes into the ability: `if (sequence <= 6) ...`.

**One more trick:** a line in `Tricks.TRICKS` with its id, name, price, text and method. The method gets the caster, the world and the `Eye` (where the cast begins and where it looks), and returns where it happened and to whom, or null for "nothing happened, not paid". The icon is `textures/gui/ability_menus/door_pathway/<id>.png`. A `GROWTH.grow("<id>", ...)` line for how it grows.

**One more Act:** a line in `Acts.PAIRS`: the first trick, the second, its picture (`TricksFx.Act`), the words, a method.

**One more question for the Crystal Ball:** a line in `CrystalBall.ASKS`. The icon is `ask_<id>.png`.

**One more ability on a key:** `add(key, id, name, sequence, price, method, text)` in `DoorPathway`. For creatures: a line in `DoorMobs.register`.

**Strike with it:** `DoorPathway.strike(you, target, damage, through)` or `strikeTrue`, never `Spells.strike`, so that the cap on a player's health holds. **Hold with it:** `DoorPathway.hold(...)` gives the ticks (0: they fell for it a moment ago), half on players and bosses. **Open a lock:** `DoorLocks.open(you, target, Authority.SPACE)`, after the damage.

**Cast from somewhere else** (a mirror, a familiar): `Eye.addFrom(player -> ...)` once, and every ability of the three keys begins there.

**Something when a Slam kills:** `Slam.addKilled((you, victim) -> ...)`. The page that key 4 collects hangs there.

## Tests

`./gradlew runGameTestServer -PonlyTests=door_pathway_*`. `DoorKeysGameTests` casts every ability at every Sequence and checks the numbers, `DoorModelGameTests` the models. A new trick, step or ability is cast by `door_pathway_keys_everything_at_*` without a line of yours.
