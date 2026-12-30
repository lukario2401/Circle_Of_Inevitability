# Door

Every living thing is shut with seven locks. You open them one after the other, and then you slam the Door. Code: `blasphemy_slate/beyonder_characteristics/door_pathway/`. Looks and sounds: [EFFECTS.md](EFFECTS.md), models: [MODELS.md](MODELS.md). It is not the [Planeswalker](../PLANESWALKER.md), which is the old pathway of this name.

Play it: `/beyonder pathway @s "Door"`, `/beyonder sequence @s 0`. Sneak + a key opens the list, the key alone repeats the pick. In game `/beyonder` has a page for it (`DoorGuide`). There are no cooldowns; between two casts of a held key are 8 ticks.

**Built:** all seven keys, the Mythical Forms, the locks, the standing Doors, the Permissions, what works by itself, the potions, rituals and acting, and the creatures. The design has a list of further ideas; none of them is built.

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
| Key 4, Replication (6): Record, Read a Page (6), Copy a State (4), Replicate a Power, a Person, a Scene (2), Yourself, an Authority (0) | `Recording`, `Book`, `Reading`, `Deeds`, `States`, `Replicas`, `Scenes`, `Kept` |
| Key 5, Space (5): Blink, Traveler's Door, Coordinate, Invisible Hand (5), Exile (4), Space Tearing, Wander (3), Make Them Wander (2), Nine Planets (1), Collapse, Another World, Everywhere (0) | `Space`, `Blink`, `Travels`, `Hands`, `ExileDoors`, `Rifts`, `Wander`, `Crowds`, `Planets`, `AnotherWorld`, `Everywhere` |
| Key 6, Concealment and Conceptualization (4): Conceal a Place, Concealed Room, Keep a Secret, Transfiguration, Star Charm, Mythical Form (4), Turn into a Toy, Symbolization (2), Strike Out a Name, Conceptualize (0) | `Secrets`, `Concealing`, `Rooms`, `KeptSecrets`, `Nameless`, `Changes`, `Charms`, `MythicalForms`, `Toys`, `Globes` |
| Key 7, Seals (3): Spatial Cage (3), Starlight Seal (2), Space-Time Labyrinth, Starry Sky, Seal Away (1), Dark Sphere (0) | `Seals`, `Cages`, `BodySeals`, `Labyrinth`, `StarrySky`, `SealAway`, `Laws`, `DarkSphere` |
| The seven Permissions, from Sequence 2 on | `DoorPermissions` (on `combat/Permissions`) |
| Potions, rituals and acting | [below](#becoming-stronger), the files named `door_*.json` and `acting/door.json`, `Ascension` |
| Coordinates: places with a name, from Sequence 5 on: 4, 8, 16, 32 and any number from 1 on | `Coordinates` |
| By itself: Hard to keep, Ritualistic Magic, Audience, Premonition, Reader's eye, Never lost, Starry eyes, Worms of Star, At home anywhere, Prayers | `DoorPassives`, `Readers`, `Travels`, `Worms`, `Home` |
| Beyonder mobs | `DoorMobs` |
| The page in the guide | `DoorGuide` |

## The locks

Each opener has locks of their own in a victim. A lock stays open 15 seconds, 10 in players and bosses, and 15% longer for each Sequence. **Each open lock makes everything you do to them 6% stronger** (the Slam counts its locks itself). Milk shuts them all.

| Lock | While it is open | Opened by |
|---|---|---|
| Door | Armour and shields count a third less against you | Keyhole, Wind, Electric Shock, Ignition |
| Position | They show through walls, the Slam follows them, the Keyhole bends to them | Flash, Loud Noise, Crystal Ball |
| Space | They cannot teleport | A walk through your Door, Gas Transfer, Object Manipulation, Escape Trick, an image of you that is struck, nearly all of key 5 |
| Concealment | Nobody can heal or strengthen them | Black Screen, Fog, Dreams, Conceal a Place |
| Seals | They move and strike a fifth slower | Freezing, Tumble, Spatial Cage |
| Replication | The next power they use writes itself into your book, and that one alone | Record, a page or a power used on them, a Person, a Scene. Every Keyhole at Sequence 0 opens the next lock; Open Everything opens all |
| Conceptualization | A fifth of their blows go through you | Whoever breaks a Door of your Transfiguration or strikes your Mythical Form by hand, Turn into a Toy, Conceptualize |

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

## Key 4: Replication

`Recording` watches, `Book` holds the pages, `Reading` reads them. Everything any Pathway casts arrives by itself (`combat/Casts`), unless it is marked `notCopyable`. What only a creature can do counts too: those with an entry in `Deeds.ALL`, and everything in the Bestiary (`combat/MobTricks`).

| Ability | From | Price | What it does |
|---|---|---|---|
| Record | 6 | 700 | You watch for 6 seconds, 24 blocks. The first power somebody uses in your sight is written down, if the ink holds. It opens the Replication lock, so the next one is yours as well |
| Read a Page | 6 | A third of the owner's | Choose a page, and it happens. The key alone reads the next copy. Right-click tears a page out |
| Copy a State | 4 | 9000 | 3 seconds within 8 blocks of what it is, and a brown page |
| Replicate a Power | 2 | One and a half times the owner's | No page: anything you have seen five times, read three times or felt twice |
| Replicate a Person | 2 | 26000 | Somebody you have met does one single thing |
| Replicate a Scene | 2 | 28000 | You go to a Coordinate with everybody around you, or 16 blocks of it are here for 30 seconds |
| Replicate Yourself | 0 | 64000 | Three more of you for 40 seconds, each repeats your casts at 40%. Killed, you wake up as one of them |
| Replicate an Authority | 0 | 78000 | The Sequence 0 abilities of another Pathway are on this key for 30 seconds, at 75% |

**The pages** are saved with the player and survive death. How many of each colour at the Sequences 6 to 0:

| Page | Holds | How strong | 6 | 5 | 4 | 3 | 2 | 1 | 0 |
|---|---|---|---|---|---|---|---|---|---|
| White | What ordinary creatures do, powers of 9 to 7 | 90% | 20 | 24 | 30 | 36 | 44 | 52 | 60 |
| Yellow | Powers of 6 and 5 | 65% | 8 | 10 | 14 | 18 | 24 | 30 | 36 |
| Brown | Powers of 4 and 3, states, the Warden, the Wither, the Dragon | 50%, from 5 on 90% | 1 | 4 | 8 | 12 | 16 | 20 | 24 |
| Black | Powers of 2 to 0 | 35% at 4, then 45, 60, 70, 90% | 0 | 0 | 2 | 4 | 6 | 9 | 12 |

With the potion of a Scribe fully digested there is a second brown page.

**The ink.** How often it holds, and 5 points more for that power each time it does not. From Sequence 2 on it always holds.

| You are | 9 to 6 | 5 | 4 | 3 | 2 | 1 | 0 |
|---|---|---|---|---|---|---|---|
| 6 | 100% | 70% | 10% | 4% | 1% | 1% | never |
| 5 | 100% | 100% | 50% | 25% | 5% | 2% | 1% |
| 4 | 100% | 100% | 100% | 70% | 40% | 25% | 10% |
| 3 | 100% | 100% | 100% | 100% | 60% | 40% | 20% |

**The states**

| Copied from | For 60 seconds |
|---|---|
| Blaze | You do not burn, and your blows set things alight. Water hurts you. |
| Enderman | You are not there when a shot arrives. Rain hurts you. |
| Iron Golem | You take half the damage, nothing pushes you, and your fist throws things 6 blocks up. You are slow. |
| Shulker | You take 80% less damage while you do not move. |
| Warden | You see nothing, but you feel everything that moves within 24 blocks, and you can shout once for 30 damage: strike at the air. |
| Spider | You climb every wall, and no web holds you. |
| Phantom | You glide while you hold the jump key. |
| Guardian | You breathe water and swim three times as fast, and whoever strikes you takes 4 damage. |
| Mythical | One arm of theirs: your blows do 60% more, and enemies within 8 blocks go mad and attack whoever is nearest, sometimes you. |

**Replicate an Authority** offers the Pathways whose Sequence 0 abilities work in other hands. An ability marked `notCopyable` cannot be lent, recorded or repeated.

## Key 5: Space

| Ability | From | Price | What it does |
|---|---|---|---|
| Blink | 5 | 900 | 12, 20, 32, 48, 96 blocks, then as far as you see. Behind an enemy you look at. It leaves a Door and an image. A ban only shortens it to 6 |
| Traveler's Door | 5 | 3500 | A Door to a Coordinate for 10 seconds, 1 second on the way for every 1,000 blocks, 8 at most. If a ban holds you, you are invisible for 6 seconds |
| Coordinate | 5 | 500 | Name the place you stand on. Paid when it has a name. Right-click in the list of the Traveler's Door forgets one |
| Invisible Hand | 5 | 1500 | Fetches a thing, or lifts a creature and throws it where you look: 12 damage where it lands |
| Exile | 4 | 11000 | Needs control. 20 seconds behind one of six Doors, players and bosses 6. 40 damage |
| Space Tearing | 3 | 21000 | By touch: 70 past all armour, and a rift for 4 seconds, 8 a second within 4 blocks. The blocks are back after 30 seconds |
| Wander | 3 | 22000 | Nine other worlds, see below |
| Make Them Wander | 2 | 26000 | Every enemy within 24 blocks of the spot walks where you point: 12 seconds, players 4 |
| Nine Planets | 1 | 45000 | 10 seconds: 25 a second within 20 blocks, half speed, shots bend away, and eight of nine blows hit somebody else |
| Collapse | 0 | 70000 | 250 within 16 blocks, up to 96 away. Below 30% it is the end, not for bosses. The blocks are back after 60 seconds |
| Another World | 0 | 78400 | 48 blocks, 60 seconds, three rules. The Door out stands where you look |
| Everywhere | 0 | 72000 | 12 seconds: every ability also strikes each enemy within 96 blocks at half strength, and you take a tenth |

**The Doors of Exile.** At 4 one opens by chance, at 3 you pick one of two, from 2 on you choose.

| Door | How it comes back |
|---|---|
| The storm | A storm without ground. It comes back with 40 more damage. |
| The frozen sea | A frozen sea. It comes back frozen for 4 seconds, players and bosses 2. |
| The war | A war of another age. Its weapon and armour lie at your feet. A player has them back after 10 seconds. |
| The darkness | Nothing, for a very long time. It comes back with all seven locks open. |
| The meadow | A quiet meadow. It is healed by a fifth, but it has forgotten why it fought. |
| The treasury | A treasury. When it dies it drops twice as much and something rare. |

**Where a Door can lead (Wander)**

| Door to | What happens |
|---|---|
| The Nether, The End, The Overworld | You arrive at one of your Coordinates there, or at a safe spot. From Sequence 0 on: look at an enemy, and it goes alone. |
| The Astral World | For 20 seconds you fly above the world among the stars, nothing touches you, and you come down wherever you like within 1,000 blocks. |
| The Mirror World | Stand near glass, water or ice. For 20 seconds you walk behind every pane, unseen. Press again, looking at a pane within 64 blocks, and you come out of it. |
| The Underworld | The dead go home: the undead within 16 blocks sink away, bosses among them take 80 damage. What you dropped at your last death lies there for you. |
| Dreams | Whoever you look at sleeps for 8 seconds, players 3, with the Position and Concealment locks open. With nobody in sight you and your friends sleep through the night. |
| The Cosmos | Two Doors: the enemy goes in at one and comes out of the other 40 blocks up, burning. 60 damage where it lands, to every enemy within 4 blocks. |
| A higher dimension | For 10 seconds you see everything within 48 blocks and strike through every wall. Whoever flees finds one Door after another in the way. |

The Historical Void is not yours to enter. Record that power from somebody who can (the Fool), and the row in the list opens: choosing it reads the page.

**Rules for Another World**

| Rule | Inside |
|---|---|
| No way out | Whoever crosses the edge comes in on the other side. |
| No distance | Your blows and rays reach everybody, wherever they stand. |
| No names | Enemies cannot tell each other from you and strike whoever is nearest. |
| No ground | Every 10 seconds everybody but your side falls upward and comes down again. |
| No healing | Nobody heals, except your side. |
| No second time | Nobody but you can use the same ability twice. |
| No light | Enemies see 4 blocks far. |
| No weapon | What enemies hold in their hands is not there. |
| No hurry | Enemies move and cast at half speed. |
| No end | What you do happens twice. |

## Key 6: Concealment and Conceptualization

| Ability | From | Price | What it does |
|---|---|---|---|
| Conceal a Place | 4 | 9000 | Around you: 6 blocks for 30 seconds, and nobody outside sees, hears or reaches you. Around an enemy within 24 blocks: it is alone in the hidden half for 10 seconds, players 6, bosses 4, and you strike it all the same. The key ends yours, free |
| Concealed Room | 4 | 7000 | A Door on the wall you look at leads into your own room. Not within 10 seconds of being struck. Inside, the key or the Door in the corner leads back out |
| Keep a Secret | 4 | 8000 | You, or whoever you look at, for 10 minutes: no crystal ball, sense or reader's eye finds them. Chat within 16 blocks of you stays there, everybody else reads small stars. At 0 also a chest you look at |
| Strike Out a Name | 0 | 58000 | 30 seconds, players and bosses 15: no healing, no help, no servants, no name tag, no summons |
| Transfiguration | 4 | 11000 | 8 seconds. Each hit breaks a Door instead of reaching you: 8, 12, 20, 40, then no end. You walk, but neither strike nor cast |
| Star Charm | 4 | 10000 and 4 health | A page of the book becomes a charm for anybody, once, or an arrow. Sneak chooses the page and which of the two |
| Mythical Form | 4 | 13000, then two thirds of what you regain | Until you end it (the key, free) or the bar is empty |
| Turn into a Toy | 2 | 27000 | Needs control. A creature for 20 seconds, players and bosses 8. Or a place 24 blocks wide goes into a snow globe |
| Symbolization | 2 | 24000 | 10 seconds: you fly fast and through walls, nothing by hand or shot reaches you, and every enemy you fly through has one more lock open |
| Conceptualize | 0 | 66000 | Yourself: 20 seconds, only another god's abilities hurt. Them: every enemy within 24 blocks for 8 seconds, players and bosses 4, and what strikes one strikes all |

**The Concealed Room** is always the same place. What stands in it is saved with the world, and so is whose guest room is whose. Its own walls cannot be broken, and nothing in it is lost when it grows.

| Sequence | The room |
|---|---|
| 4 | 16 by 16 |
| 3 | 24 by 24, with windows: use the glass, and it shows one of your Coordinates |
| 2 | A Hostel: a hall and eight rooms for friends. Sealed artifacts are quiet in it |
| 1 | 48 by 48 under the stars. Crops grow |
| 0 | 128 by 128. In the list of Another World you can have it come out around you |

**The Mythical Forms.** Each keeps what the ones before it could do.

| Sequence | Tall | What it adds |
|---|---|---|
| 4 | 3 | You fly slowly and take 30% less. Whoever strikes you by hand has a lock opened, Conceptualization first |
| 3 | 5 | Every 4 seconds a Keyhole at the nearest enemy. You hear whatever moves within 64 blocks |
| 2 | 8 | Three Keyholes at a time. Creatures that look at you flee or fight each other |
| 1 | 12 | Nothing jumps or flies within 16 blocks, and shots curve away |
| 0 | 20 | Every 5 seconds one more lock in every enemy within 48 blocks. Only every third blow reaches you |

**Toys.** An ordinary creature that is your toy goes into your empty hand with a right-click. Set down within one Minecraft day it is itself again; after that it is a toy for good, and anybody can pick it up. From Sequence 1 on, any toy you set down fights for you for a minute and then is in your hands again.

**Snow globes.** Look at a place and stand outside of it. Its blocks, chests and creatures go into a pocket (players too, bosses not), and there is a hole. Choose the globe in the list and look where it should stand: that is free, and the ground it takes the place of closes the hole. Whoever is in it lives in it, and steps off its edge to get out. One globe, from Sequence 0 on three, 64 blocks wide.

**Worms of Star.** A blow that would kill you scatters you, and you gather at your nearest standing Door in this world: 30, 30, 50, 50 and 100% of your health, then 10, 8, 6, 4 and 2 minutes of rest. Without a Door you die. **Starry eyes** end blindness, darkness and nausea after a second, at Sequence 2 at once.

## Key 7: Seals

| Ability | From | Price | What it does |
|---|---|---|---|
| Spatial Cage | 3 | 20000 | An enemy within 24 blocks, 10 seconds, players 5, bosses 4: walls on every side but one. No teleport, and what comes in through the open side cannot be dodged and does 30% more. Whoever walks out of the open side is free. From 2 on you choose the side when you pick it |
| Starlight Seal | 2 | 25000 | Shuts one thing in a body within 24 blocks: 12 seconds, players and bosses 6. A friend you look at is protected by it for 60 seconds |
| Space-Time Labyrinth | 1 | 43000 | 24 blocks around the spot you look at become a maze for 20 seconds, players 10, bosses 8. The walls hold only your enemies, a dead end leads back to where they began, time runs at half, and the door out stands in the farthest cell |
| Starry Sky | 1 | 44000 | A dome of 32 blocks for 30 seconds. No enemy gets in, shots fall as stars (8 damage), and you and your friends take 40% less. It holds 400 damage and mends 20 a second |
| Seal Away | 1 | 45000 | An ability, a possibility, a connection, a law, or your own convergence: see below |
| Dark Sphere | 0 | 70000 | Needs control. An enemy, and every other within 4 blocks of it, are a ball in your hand for 3 seconds. The key again throws it, free. It bursts: 300 damage to whoever is inside, 100 to every enemy within 8 blocks |

**What a Starlight Seal shuts**

| What | In an enemy | In a friend |
|---|---|---|
| Sight | It sees nothing and loses its target | No blindness, darkness or illusion |
| Hearing | It hears no ally and no order, and nobody can support it | Voices, ravings and the Warden's boom pass by |
| Voice | It cannot cast | Nobody can silence them |
| Hands | It cannot shoot, block or use an item | Nobody can disarm them |
| Feet | It cannot leave the spot | Nothing pushes, pulls or roots them |
| Wounds | It cannot heal | They stop bleeding, burning and being poisoned |
| Soul | When it dies it stays dead: no totem, no splitting, no return | The next blow that would kill them leaves them 2 hearts |

**What Seal Away takes**

| What | How it works |
|---|---|
| An ability | Needs control. The last one the enemy used is gone for 60 seconds, players and bosses 20. A creature without a Pathway loses its one trick: a Creeper cannot burst |
| A possibility | The next deadly blow to you or a friend within 10 minutes does not happen, wherever they are. One at a time, and after it saved somebody it rests for 5 minutes |
| A connection | On a friend: for 2 minutes nothing of theirs can be stolen, grafted, swapped, shared or possessed. On an enemy: 2 minutes, players and bosses 1, without master, servants and pack |
| Your own convergence | Beyonder creatures of your Pathway stop gathering near you for one Minecraft day. Turned round: twice as many come |
| Fire, a law | Nothing burns, and lava only glows |
| Falling, a law | Whoever steps off an edge hangs there |
| Healing, a law | Nobody gets health back |
| Explosions, a law | Every blast only puffs |
| Flight, a law | Arrows, wings and everything else in the air comes down |
| Daylight, a law | It is night |

A law is gone within 48 blocks for 30 seconds, and for everybody, you included. Only players in creative and spectator mode are spared. Corruption cannot be sealed.

## The Permissions

They work by themselves and cost nothing: 32 blocks at Sequence 2, 64 at 1, 128 at 0. They bind enemies: hostile creatures, whatever hunts you, other Beyonders and players who are no friends. Never your friends, and nobody of a stronger Sequence. Two who hold the same authority at the same Sequence do not bind each other. Creatures from Sequence 2 on hold Space too: your pearl lands in front of them.

| Permission | From | Nobody near you ... unless you let them |
|---|---|---|
| Space | 2 | **teleports**: they come out in front of you with their Space lock open. Nobody teleports you. Your hand and your weapon reach 16 blocks, 24 at Sequence 1 and 48 at 0. At 0 shots from more than 8 blocks away hang in the air and drop |
| Replication | 2 | **uses a power** without a free page of your book writing it down. Nobody copies, steals or sends back what you do |
| Position | 1 | **finds you**: 3 seconds after your last touch they lose you, and no sense, map or homing shot helps. Nothing pushes, pulls or swaps you, and you see every enemy in reach through walls. At 0 slowing, rewinding, bad luck, charm, fear and sleep pass you by |
| Seals | 1 | **holds you**: every hold on you and your friends ends after 1 second, and yours and anybody's on enemies lasts half as long again. The artifacts you carry have no downsides. At 0 nothing holds you at all, and nobody breaks a seal of yours |
| Door | 0 | **goes through a door**: doors, chests and portals stay shut for them and open by themselves for your side. Spawners are silent, no enemy can summon, and no wall or ban stops you or your friends |
| Concealment | 0 | **writes your name**: in chat, on signs, in the player list and in messages it turns into small stars, and you see whoever tried for 30 seconds. Nothing in reach is hidden from you |
| Conceptualization | 0 | **says what you are**: poison, curses, marks and transformations have nothing to take hold of. Blows, shots, fire and falls do 60% less |

`/beyonder permission` lists yours; a click switches one off or on, and so does `/beyonder permission space off`. A server switches one off for everybody with `doorPermissionSpace` and so on in the config. `doorHidesNames` off: names stay readable.

## Becoming stronger

How potions, rituals and acting work: [ADVANCING.md](../../ADVANCING.md). `/beyonder advance` shows what you need.

| To | Ritual (from 5 on, with the potion in hand at a Ritual Table) |
|---|---|
| 5 | Altar rank 2. Four lodestones that you set down yourself and that still stand, 500 blocks from each other |
| 4 | Altar rank 3. A Warden or a Wither within 16 blocks |
| 3 | Altar rank 3. Since the last potion you have stood in an End city, an ancient city and trial chambers |
| 2 | Altar rank 3. Nine books that you signed, on lecterns in the Nether or the End, 200 blocks from each other |
| 1 | Altar rank 3. In the End, 1500 blocks from the middle, with a lit beacon within 8 blocks |
| 0 | Altar rank 3. At night in a thunderstorm, in a closed room of obsidian |

Whoever becomes the Door is noticed: for one minute every door, hatch and gate near every player in every world swings open, and all holds are half as long.

| Sequence | Acting |
|---|---|
| 9 | Open a kind of door, lid or gate for the first time. Enchant something |
| 8 | An Act that a villager or a player sees. An enemy strikes your image |
| 7 | Walk to what the Crystal Ball showed you. Step out of the way of a blow you felt coming |
| 6 | Write a page you never had. See a kind of village for the first time |
| 5 | Enter a biome for the first time |
| 4 | Somebody looks for you and finds nothing. Hide an enemy from its friends |
| 3 | Enter a kind of structure for the first time |
| 2 | Somebody reads a book you signed. Bring a scene somewhere else |
| 1 | Pick up what another player threw away, or open a chest that nobody has opened |

## Creatures of this Pathway

Each can be beaten by noticing one thing.

| Sequence | What it does | What helps |
|---|---|---|
| 9 | Walks through the wall you hide behind and sends a ray every 3 seconds | A wall is no cover |
| 8 | Fog, a bang on one side, a shock from the other. After an Act it bows for 1.5 seconds | The bang is never where it is. Strike while it bows |
| 7 | A Door slams where you stand | Keep moving |
| 6 | Reads back to you what you did last | Do not open with your best |
| 5 | Blinks behind you, and its Doors stay | Break them, or wait beside one |
| 4 | Exiles you once three of your locks are open | Watch your seven stars, carry milk |
| 3 | Puts you in a cage with one open side. When it is hurt it shows its Mythical Form for 30 seconds | Walk out of the open side. Do not look at the form |
| 2 | Your pearl lands in front of it. It seals your feet or your eyes for a while | Walk, do not teleport |
| 1 | Nine of it with nine planets, and your last ability is gone | The real one's planet has a ring. Cast something you do not need just before |
| 0 | Shuts every door: next to nothing reaches it. Then it opens one for each of five blows | Strike into the open one, while it stands there: half as much again |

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

**Record.** *5:* Two powers in one watch. *4:* The powers of angels too, and what was used on you while you were not watching. *3:* It looks back: what somebody used in the last 10 seconds counts. *2:* It always works, and everything used near you writes itself down.

**Read a Page.** *5:* A demigod's page is nearly as strong as the original. *4:* You can read while you Blink, run or fall, and twice as fast. *3:* Look at one of your standing Doors, and the power comes out of it. *2:* A page can be read three times. *1:* Two different pages at once. *0:* Pages never burn.

**Copy a State.** *3:* Look at a friend beside you, and they get the state. *2:* Two states at once. *1:* Read it at an enemy, who gets only its bad side. *0:* Three at once, without any bad side.

**Replicate a Power.** *1:* 90% as strong as the original, and seeing it three times is enough. *0:* As strong as the original, and seeing it once is enough.

**Replicate a Person.** *1:* They stay for three deeds. *0:* Five people at once.

**Replicate a Scene.** *1:* 24 blocks for 45 seconds, anywhere you look within 64 blocks. *0:* 48 blocks, and you may leave it there for good.

**Reader's eye.** *4:* At once, and through every disguise. *2:* Everybody within reach at the same time.

**Blink.** *4:* 20 blocks. What you cast within 2 seconds costs a quarter less, and charms and attacks on the mind slip off. *3:* 32 blocks, and space tears where you arrive: 10 damage within 3 blocks. *2:* 48 blocks. You are in both places: the image fights on for 6 seconds and repeats your last attack at 30%. Three images at most. *1:* 96 blocks, and six images. *0:* As far as you see. Twenty-two Doors open and shut at once, and nobody knows which one you took.

**Traveler's Door.** *4:* Twice as fast, and mounts, boats and animals on a lead come along. *3:* Into other worlds. *2:* At once, and also to anybody you found with the Crystal Ball. *1:* Look at an enemy: it opens under them. They go, and you stay. *0:* To any place you can name, whether you have been there or not.

**Coordinate.** *4:* Eight. Look at a friend or an enemy to pin it on them for a minute: it walks with them. *3:* Sixteen. *2:* Thirty-two. *1:* As many as you like. *0:* It remembers you as you were: go back, and you have the health and effects of that moment.

**Invisible Hand.** *4:* Two hands. *3:* They catch shots in the air and throw them back. *2:* They take the weapon and the shield out of somebody's hands. A player has them back after 5 seconds. *1:* They reach through walls and hold on: 10 damage a second for 3 seconds. *0:* A hand as big as a house, for everybody within 6 blocks.

**Exile.** *3:* You see two Doors and take the one you like. *2:* 40 seconds, players and bosses 12, and you choose freely among all six. *1:* Three enemies at once, and they come back where you look. *0:* Ordinary creatures do not come back.

**Space Tearing.** *2:* Around any target within 32 blocks, 5 blocks wide. *1:* The rift stays for 10 seconds and goes where you look. *0:* A cut of 64 blocks through everything.

**Wander.** *2:* Four new Doors: the Mirror World, the Underworld, Dreams and the Cosmos. *1:* One more: a higher dimension. *0:* Look at an enemy to send it to another world without going yourself.

**Make Them Wander.** *1:* 48 blocks, and they lay down what they carry at your feet. *0:* Name a kind of creature, and all of it within 128 blocks sets out.

**Nine Planets.** *0:* When it ends, one of the planets falls where you look: 200 damage within 12 blocks.

**Never lost.** *3:* Your friends see the stars too. *1:* No maze and no darkness confuses you.

**Worms of Star.** *3:* They rest for 8 minutes. *2:* 6 minutes, and half of your health comes back. *1:* 4 minutes. *0:* 2 minutes, and all of your health.

**Starry eyes.** *2:* At once, and you see in every dark.

**Conceal a Place.** *3:* 12 blocks, and your hidden half walks along with you. *2:* You can hide a building: 24 blocks for 10 minutes. *1:* Time runs twice as fast for your side inside it: wounds, bars and effects mend twice as fast. *0:* 64 blocks for as long as you like: maps are blank there.

**Concealed Room.** *3:* 24 by 24, with windows that look out at your Coordinates. *2:* A Hostel: a hall and eight rooms for friends. Sealed artifacts are quiet there. *1:* 48 by 48 under an open sky of stars. Crops grow there. You also find the Doors of other rooms. *0:* 128 by 128, a small world of its own. Another World can bring it out around you.

**Keep a Secret.** *3:* Up to five people or things at once. *2:* A dome of dark glass closes around you for 15 seconds as well: no sound, no aura and no curse comes in. *1:* Whoever tries to find out goes blind for 5 seconds, and you know who it was. *0:* What happened can be a secret: nobody finds the chest, or whoever did it.

**Transfiguration.** *3:* 12 Doors, and when one breaks while you sneak you slip 6 blocks away. *2:* 20 Doors, and you cast Keyhole and tricks out of them. *1:* 40 Doors, and a broken one slams on whoever broke it: 15 damage. *0:* Doors without end, and you can do everything meanwhile.

**Star Charm.** *3:* Brown pages too. *2:* Two pages in one charm. *1:* Black pages. *0:* It costs no health.

**Mythical Form.** *3:* 5 blocks tall, in a mantle of Doors. Every 4 seconds one of them sends a Keyhole at the nearest enemy, and you hear everything that moves within 64 blocks. *2:* 8 blocks tall. Three Keyholes at a time, and creatures that look at you flee or fight each other. *1:* 12 blocks tall, with nine planets. Nothing can jump or fly within 16 blocks of you, and shots curve away. *0:* 20 blocks tall. Every 5 seconds one more lock opens in every enemy within 48 blocks, and only every third blow finds a Door that is open.

**Turn into a Toy.** *1:* A toy you set down again fights for you for a minute. *0:* 64 blocks fit into a globe, and you can have three.

**Symbolization.** *1:* Friends you touch come along. *0:* You can cast meanwhile.

**Spatial Cage.** *2:* Three cages at once, and you choose the open side. *1:* The walls close in: 15 damage a second. *0:* Out of thin air around every enemy within 32 blocks, and the way out jumps from wall to wall every second.

**Starlight Seal.** *1:* Two seals at once, and they mend themselves: whatever would lift one has to do it twice. *0:* On every enemy within 24 blocks.

**Space-Time Labyrinth.** *0:* 48 blocks, and whoever gets out has walked for days: half of its health is gone, a quarter for players and bosses.

**Starry Sky.** *0:* 64 blocks, and it goes where you go.

**Seal Away.** *0:* A whole key of a Beyonder instead of one ability, and two laws at once.

**Ritualistic Magic.** *4:* You can hold a ritual under the open sky, without a table.

**At home anywhere.** *2:* Lava too. *1:* Friends within 8 blocks as well.

**Prayers.** *2:* Anywhere in this world. *0:* In every world.

## Two presses

Exchange, Same Place and Where It Will Be take two presses: the first marks (free), the second acts and is paid. At Sequence 0 Same Place marks up to six: press at nobody, or at a wall, to bring them together. The Star Key is paid when the stars have found the thing, and the next press opens the Door there. Gas Transfer takes a cloud with the first press and puts it down with the second. Pressing Peephole, Dimension Sight or your own mind again always ends them, and that is free.

## A server that wants chests left alone

`doorOpensOthers` in the config, off: Door Opening does not touch the locks of other players and only keeps creatures out.

`doorScenesMoveBlocks` in the config, off: Replicate a Scene can take you to a place, but not bring one here, no place goes into a snow globe, and Another World does not bring out your room.

## Add your own

**One more thing a Permission does:** in `DoorPermissions` ask `SPACE.over(them)` (whose permission does this one need? null: nobody's), `SPACE.underOf(friend)` (who shelters them?) or `SPACE.holds(player)`, and show `refused(them, Authority.SPACE)` when you stop something. A Permission for another Pathway is five lines: [SPELL_KIT.md](../../SPELL_KIT.md#permissions-not-unless-you-let-them).

**One more passive:** its words in `DoorGuide.guide()`, its steps in `DoorGrowth`, what it does in `Home` or `DoorPassives`.

**Another potion, ritual or way to act:** only the JSON files. A new deed: `Acting.did(player, "my_deed")` where it happens, and a rule that names it.

**One more power for a creature:** one `MobAbilities.register(...)` in `DoorMobs`, with an `.entry("id")` of its own.

**One more step for an ability** ("from Sequence 6 on it also ..."): one `.at(6, "...")` in its line of `DoorGrowth`. The hover text, the guide and the message on advancing have it at once. What it does goes into the ability: `if (sequence <= 6) ...`.

**One more trick:** a line in `Tricks.TRICKS` with its id, name, price, text and method. The method gets the caster, the world and the `Eye` (where the cast begins and where it looks), and returns where it happened and to whom, or null for "nothing happened, not paid". The icon is `textures/gui/ability_menus/door_pathway/<id>.png`. A `GROWTH.grow("<id>", ...)` line for how it grows.

**One more Act:** a line in `Acts.PAIRS`: the first trick, the second, its picture (`TricksFx.Act`), the words, a method.

**One more question for the Crystal Ball:** a line in `CrystalBall.ASKS`. The icon is `ask_<id>.png`.

**One more creature whose power can be written down:** a line in `Deeds.ALL`: its type, a name, whether it takes a brown page, and what it does. Its spawn egg is the icon.

**One more state:** a line in `States.ALL` (and in `ReplicationFx.State`): what it is copied from, the words, a good side and a bad one (`status/Traits`).

**One more Door of Exile, way of Wander or rule of Another World:** a constant in `SpaceFx.ExileDoor`, `Way` or `Rule`, its words in `says(...)`, and one case in `ExileDoors.comes`, `Wander.goes` or `AnotherWorld.beat`. The list and the guide have it at once. Icons: `exile_<id>.png`, `wander_<id>.png`, `rule_<id>.png`.

**More rare things out of the treasury:** `ExileDoors.RARE`.

**One more ability on a key:** `add(key, id, name, sequence, price, method, text)` in `DoorPathway` (key 5: `Space`, key 6: `Secrets`, key 7: `Seals`). For creatures: a line in `DoorMobs.register`.

**One more thing a Mythical Form does:** a line in `MythicalForms.second` (each second) or `struck` (a blow at it).

**One more law to seal away:** a constant in `SealsFx.Away` whose id begins with `law_`, and one `put(...)` in `Laws`, written as an [`Absence.Law`](../../SPELL_KIT.md#absence-a-rule-is-missing). It is in the list and the guide at once; its words go into `Laws.says`. Icon: `law_<id>.png`.

**One more thing a Starlight Seal shuts:** a constant in `SealsFx.BodySeal`, its two lines in `BodySeals.says`, and what it does in `works` (all the time), `ends` (what to give back) or `init` (what it keeps away from a friend). Icon: `seal_<id>.png`.

**A cage, a seal or a maze from somewhere else** (a creature, an artifact): `Cages.set(you, sl, them)`, `BodySeals.shut(you, them, BodySeal.VOICE, friend, ticks)`, `Labyrinth.set(...)`.

**Another colour of page for charms:** `Charms.fits`.

**Larger or other rooms:** `Rooms.plan` says which block belongs where; `WIDE` how large they are.

**Strike with it:** `DoorPathway.strike(you, target, damage, through)` or `strikeTrue`, never `Spells.strike`, so that the cap on a player's health holds. **Hold with it:** `DoorPathway.hold(...)` gives the ticks (0: they fell for it a moment ago), half on players and bosses. **Open a lock:** `DoorLocks.open(you, target, Authority.SPACE)`, after the damage.

**Cast from somewhere else** (a mirror, a familiar): `Eye.addFrom(player -> ...)` once, and every ability that aims begins there.

**Something when a Slam kills:** `Slam.addKilled((you, victim) -> ...)`. The page that key 4 collects hangs there.

**Remember a choice, a list or a count for a player:** `Kept.choose`, `Kept.chooseAll`, `Kept.count`: saved, and kept through death.

**Put somebody somewhere** although their Space lock is open: `DoorLocks.takes(who, world, there, fallGuard)`.

## Tests

`./gradlew runGameTestServer -PonlyTests=door_pathway_*`. `DoorKeysGameTests` casts every ability at every Sequence and checks the numbers, `DoorReplicationGameTests`, `DoorSpaceGameTests`, `DoorSecretsGameTests` and `DoorSealsGameTests` play keys 4 to 7, `DoorPermissionGameTests` the Permissions, the last passives, acting and the creatures, `DoorModelGameTests` the models. A new trick, step or ability is cast by `door_pathway_keys_everything_at_*` without a line of yours.
