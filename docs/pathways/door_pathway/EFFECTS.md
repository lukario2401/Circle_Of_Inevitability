# The effects of the new Door pathway

Everything the new Door pathway ("Door pathway design.zip") shows and plays, made before its abilities: for each thing it does there is one ready call with its models, its dust and its sounds. This page says **what to call and at which tick to act**. Nothing here moves, hurts, holds or hides anybody: that is the ability's part.

- **See them in game** (cheats on): `/doorpathwayfx slam` for one, `/doorpathwayfx key5` for a key, `/doorpathwayfx all`, `/doorpathwayfx stop`. TAB lists the names; the groups are `doors`, `key1` to `key7`, `slam`, `locks`, `permissions`, `acts`, `rules`, `forms`, `passives`. Stand in the open with a creature before you.
- **Copy a call from the preview**: every display is one line in `DoorFxPreview`, and that line shows how it is meant to be called, in which order, and at which tick what follows.
- **Code**: `blasphemy_slate/beyonder_characteristics/door_pathway/`. **Single models**: [MODELS.md](MODELS.md). **Tests**: `./gradlew runGameTestServer -PonlyTests=door_pathway_*`.

## How to use them

```java
Eyes everybody = Eyes.all(sl), you = Eyes.only(player);

SpaceFx.blink(everybody, from, to);                                   // over by itself
ConcealmentFx.hiddenDoor(you, at, yaw, 600, tag);                     // only you see it

String tag = "door_cage_" + UUID.randomUUID();                        // what stays needs a tag of its own ...
SealsFx.cage(everybody, centre, open, 4, 200, tag);
Later.run(sl, SealsFx.CAGE_STANDS, () -> hold(target));               // ... and the constant says when it holds
SealsFx.cageEnds(everybody, centre, open, 4, tag);                    // broken early: this takes it away and shows how
```

- **`Eyes`** says who sees and hears it: [MODEL_FX.md](../../MODEL_FX.md#eyes-who-sees-it).
- **Constants in capitals** are the tick, counted from the call, at which the picture reaches the point where the ability should strike. Use the constant and not the number, then the two stay together when somebody changes one.
- **`yaw`** is where the front looks, like an entity's. A Door that is to face the player gets `player.getYRot() + 180`.
- **`ticks`** is how long it stays. "Again every 20 ticks" in the comment of a method means that it is short on purpose and has to be shown again for as long as it holds.
- **`tag`**: give every cast its own. Whatever has a tag has a way to end it early, mostly a method with `Ends` in its name, or `eyes.clear(spot or body, tag)`.
- `Likeness` and `Echo` (`combat/`) show the images of bodies. The displays leave the place for them.

## Doors, locks and authorities

| What | Call | When |
|---|---|---|
| The look of a standing Door | `DoorsFx.standing(sequence, seed)`: keep the name, it is this one Door | |
| It appears, somebody goes through, time is up, it is broken | `DoorsFx.stands`, `swings`, `ends`, `breaks`, `comesOut` | `STANDS` 8, `OPEN` 5, `SHUT_AGAIN` 24 |
| Which Door you would come out of; whose Door it is (Sequence 0) | `DoorsFx.glows`, `emblem` | |
| The seven stars over an enemy | `LocksFx.row(viewer, who, open)`, `control` from three on, `onceBitten` | again every `ROW_EVERY` 10 |
| A lock opens, the seventh opens, they bang shut | `LocksFx.opens`, `allOpen`, `bangShut` | |
| Permissions: somebody is refused, one begins, how far it reaches | `LocksFx.permission`, `permissionBegins`, `reach` | |
| The seven stars over your hotbar; your own locks | `DoorHud.stars(player, sequence, begun)`, `locks`, `hideStars` | |

`Authority` has the seven authorities: `id`, `title`, `rgb`, the key they belong to, `heldAt(sequence)` and `sound(...)`. Locks, Permissions, stars and lists all take their colour and their voice from it.

## Key 1: Door, and the Slam of key 3

| Entry | Call | When |
|---|---|---|
| Keyhole | `DoorsFx.keyhole(eyes, from, to, rides)` and `keyholeHits` for whoever is struck; `keyholeMark`. `Rides` is what the last trick adds: frost, fire, shock | at once |
| Door Opening | `opening`; `passage` (Sequence 2: it stays), `wallOpens` (Sequence 0) | `PASSES` 8 |
| Real things: chests, hatches, locks | `thingOpens`, `thingShut`, `refused` | |
| Bans and wards | `banOpens` (the rusty door), `greatKey` | `BAN_OPEN` 40, `KEY_TURNED` 20 |
| Open Yourself | `openYourself`, `goesThrough`, `fallsOut` | |
| Peephole, Wooden Door | `peephole`, `peepholeHand`; `woodenDoorMade`, `woodenDoor`, `woodenDoorOpens` | hand grips at 6 |
| Open Everything, Close Everything | `openEverything`, `closeEverything` | `EVERYTHING_OPEN` 24, `EVERYTHING_SHUT` 21 |
| Slam the Door | `slam(eyes, at, yaw, slamSize(target))`, `slamOn` (goes with its target), `slamStays`, `slamAgain` | `SLAM_SHUTS` 16 |

## Key 2: tricks and Acts

| Entry | Call | When |
|---|---|---|
| Flash, Loud Noise | `TricksFx.flash`, `blinded`; `loudNoise`, `deafened` | |
| Black Screen | `blackScreen`, `curtainSwallows`, `blackScreenEnd`; `nightFalls` (Sequence 0) | `CURTAIN_DOWN` 8 |
| Fog, Gas Transfer | `fog`; `gas`, `lungsEmpty` | `GAS_ARRIVES` 12 |
| Object Manipulation, Escape Trick | `strings`; `escape`, `imageStruck` | |
| Freezing | `freezing`, `frozenFeet`, `frozenSolid`, `thaws` | |
| Tumble | `slips`, `grease`, `groundGives` | |
| Wind, Electric Shock, Ignition | `wind`, `galeEye`; `shock`, `shocked`; `snap`, `ignites` | `SNAPS` 4 |
| Acts | `bill(eyes, at, yaw, act)` and the Act itself: `shatter`, `burningMist`, `stormInAJar`, `firedamp`, `fireBreath`, `greaseFire`, `grapeshot`, `curtainCall`, `vanishingAct`, `encore` | |

## Key 3: Position

| Entry | Call | When |
|---|---|---|
| Crystal Ball | `PositionFx.crystalBall`, `ballAnswers`, `ballSilent`, `skyAnswers` (Sequence 2). The answers: `trail`, `trailEnd`, `pin`, `silhouettes`, `blowAhead`, `shotAhead`, `happenedHere`, `tomorrow` | |
| Interference | `interference`, `interferenceEnds`, `misled`, `signpost`, `foundOut` | |
| Dimension Sight, Star Key | `veil`, `throughVeil`; `starKey` | `VEIL_OPEN` 12, `KEY_POINTS` 18 |
| Exchange, Same Place, Lost | `exchange`, `samePlace`, `lost` | `EXCHANGED` 6, `ONE_PLACE` 8 |
| Where It Was, Where It Will Be, Where Its Mind Is | `whereItWas`; `whereItWillBe`, `arrives`; `whereItsMindIs`, `mindReturns` | `TURNED_BACK` 14, `ARRIVES_AFTER` 6 **seconds**, `MIND_THERE` 14 |

## Key 4: Replication

| Entry | Call | When |
|---|---|---|
| Record, Read a Page | `ReplicationFx.records`, `recorded`, `recordFails`, `bookShuts`; `bookFloats`, `readPage`, `pageBurns`, `loosePage`. `Page` is the colour | `PAGE_ARRIVES` 12, `PAGE_READ` 7 |
| Copy a State | `copiesState`, `state`, `stateEnds`, `shulkerShell`. `State` is the list | |
| Replicate a Person, a Scene | `person`, `personGone`, `copyRing`; `sceneGo`, `sceneBring`, `sceneEnds` | `PERSON_STANDS` 20, `SCENE_ENTERED` 14, `SCENE_LIES` 24 |
| Replicate Yourself, an Authority | `yourself`; `authority`, `authorityEnds` | `TWINS_STAND` 12 |

## Key 5: Space

| Entry | Call | When |
|---|---|---|
| Blink | `SpaceFx.blink`, `blinkTears` (Sequence 3), `blinkOfMany` (Sequence 0) | at once |
| Traveler's Door, Coordinate | `travelersDoor`; `coordinate`, `coordinateFar` | `WAY_OPEN` 8 |
| Invisible Hand | `hand`, `handArm`, `handThrows`, `handFetches` | `HAND_GRIPS` 6 |
| Exile | `exile(eyes, target, yaw, door)`, `exileClock`, `exileBack`. `ExileDoor` is the list. The Door it falls into stands `EXILE_BEHIND` blocks behind it | `EXILED` 26 |
| Space Tearing | `tears`, `riftDrags`; `cut` (Sequence 1 and 0) | `TEARS` 10 |
| Wander | `wander`, `wanderEnds`; `Way` is the list. In them: `astralSelf`, `mirrorPane`, `underworld`, `sinksAway`, `dream`, `cosmosLands` | `GATE_OPEN` 10 |
| Make Them Wander | `starlightFalls`, `crowdGate` | gate stands at 24 |
| Nine Planets, Collapse | `ninePlanets`, `planetBehind`, `planetLost`, `planetFalls`; `collapse` | `PLANET_STRIKES` 30, `COLLAPSES` 40 |
| Another World | `anotherWorld(eyes, centre, radius, rules, wayOut, ticks, tag)`, `worldDoorOpens`, `worldEnds`. `Rule` is the list | `WORLD_STANDS` 30 |
| Everywhere | `everywhere`, `everywhereAt` | |

## Key 6: Concealment and Conceptualization

| Entry | Call | When |
|---|---|---|
| Conceal a Place | `ConcealmentFx.concealPlace` for everybody; `placeEdge`, `hiddenDoor`, `hiddenDoorOpens` only for those who know; `revealed` | `CONCEALED` 16 |
| Concealed Room | `hiddenDoor`, `window` | |
| Keep a Secret, Strike Out a Name | `secret`, `secretMark`, `secretDome`; `strikeName`; `unspeakable` for the Permission | `NAME_GONE` 14 |
| Transfiguration | `transfiguration`, `doorsWithinDoors`, `layerBreaks`, `shell` | `CHANGED` 9 |
| Star Charm, Worms of Star | `charmMade`, `charmBurns`; `worms`, `wormsGather`, `worm` | charm: 6, `GATHERED` 24 |
| Turn into a Toy | `toy`, `toyLook`, `toyWinds`; `placeIntoGlobe`, `globe` | `TOY` 14, `INTO_GLOBE` 20 |
| Symbolization, Conceptualize | `symbolization`, `flownThrough`; `conceptSelf`, `conceptThem` | `CONCEPTS` 12 |

## Key 7: Seals

| Entry | Call | When |
|---|---|---|
| Spatial Cage | `SealsFx.cage`, `cageTurns`, `cageCreeps`, `cageExit`, `cageEnds` | `CAGE_STANDS` 8 |
| Starlight Seal | `starlightSeal`, `sealSinks` (nothing flies), `sealLook`, `sealEnds`. `BodySeal` is the list | `starlightFlies(from, to)` + `SEALED` 10 |
| Space-Time Labyrinth | `labyrinth`, `mazeWall` (2 blocks wide, or as wide as you say), `mazePost`, `mazeDoor`, `loops`, `mazeLeft` | `MAZE_STANDS` 20 |
| Starry Sky | `starrySky`, `skyStruck`, `shotFalls`, `skyTears` | `SKY_STANDS` 16 |
| Seal Away | `sealAway`, `lawGone`, `lawBack`, `neverHappens`. `Away` is the list, `law()` tells the laws of the world | `LOCKED` 18 |
| Dark Sphere | `darkSphere`, `sphereHeld`, `sphereThrown`, `sphereBursts` | `IN_THE_BALL` 24, `sphereFlies(from, to)` |

## Forms and passives

| What | Call | When |
|---|---|---|
| Mythical Form | `FormsFx.form(eyes, who, sequence, ticks, tag)`, `formEnds`; `formLook` for images and mobs (`real` false: no planet wears the ring). The body's size, flight and `hidesBody()` are `status/GiantForm` | `FORM_STANDS` 14, `height(sequence)` |
| The mantle of Sequence 3 | `mantleOpens`, and the Keyhole flies from `mantleDoor(who)` | `MANTLE_OPEN` 8 |
| Becoming the Door, the Night of a Thousand Doors | `ascension`, `worldIsDoor` | `ASCENDED` 70 |
| Hard to keep, Reader's eye, Starry eyes, Prayers | `slipsFree`, `readersEye`, `glimmers`, `prayer`; `sign` shows whose authority something is | |
| Audience, Premonition, Never lost | `TricksFx.audience`; `DoorHud.premonition(player, from, ticks)`, `PositionFx.shotAhead` (Sequence 2); `SpaceFx.coordinateFar` | |

## Icons

`textures/gui/ability_menus/door_pathway/<name>.png`, 32 x 32. An entry's icon is its name in small letters with `_` (`slam_the_door`, `travelers_door`, `where_it_was`). Whatever comes from a list has the id of the list behind a prefix:

| For | Icon |
|---|---|
| Acts, States, Doors of Exile, places to wander to | `act_<id>`, `state_<id>`, `exile_<id>`, `wander_<id>` |
| Rules of Another World, the four symbols | `rule_<id>`, `symbol_<id>` |
| What a Starlight Seal shuts, what can be sealed away | `seal_<id>`, `Away.icon` |
| Questions for the Crystal Ball | `ask_<question>` |
| Authorities and their Permissions | `authority_<id>`, `permission_<id>` |

`textures/gui/door_pathway/` has what stands on the screen: `star_<authority>_dark`, `_pale` and `_bright`, `premonition`, the pages of the book (`book`, `page_white` ... `page_black`, `page_corner`), and small marks (`coordinate_star`, `standing_door`, `worm`, `hidden`, `seal`, `audience`). The Pathway icon is `textures/gui/pathway_icons/door_pathway.png`.

## Adding one more

| New | What to do |
|---|---|
| An icon | A function named after it in `tools/model_gen/door_pathway/icons.py`, then run `python3 tools/model_gen/door_pathway/icons.py` |
| A sound | A function and its line in `SOUNDS` in `sounds.py`, its name in `ModSounds.DOOR_PATHWAY`, then run the line below. Play it with `DoorSounds.play(eyes, at, "name", 1f, 1f)`, and write the name there as it is: the test reads it |
| A Door of Exile | Its look in `EXILES` in `space.py` and what is behind it in `ways.py`; an icon `exile_<id>`; one line in `SpaceFx.ExileDoor` |
| A place to wander to | A picture in `ways.py`, its line in `space.py`; an icon `wander_<id>`; one line in `SpaceFx.Way` |
| A rule for Another World | Its name in `RULES` and its sign in `rule_sign`, both in `space.py`; an icon `rule_<id>`; one line in `SpaceFx.Rule` |
| A State | A model `state_<id>` in `replication.py`; an icon `state_<id>`; one line in `ReplicationFx.State` |
| An Act | Its bill in `pages.py`; an icon `act_<id>`; one line in `TricksFx.Act`, a method for what happens, and its case in `DoorFxPreview` |
| Something to seal away, a body seal | A model `away_<id>` or `seal_<id>` in `seals.py`; an icon; one line in `SealsFx.Away` or `SealsFx.BodySeal` |
| A display | A method in the class of its key and one line in `DoorFxPreview` |

The game tests notice a line without its icon, its model or its sound.

```
python3 tools/model_gen/door_pathway/generate.py src/main/resources/assets/circle_of_inevitability --list docs/pathways/door_pathway/MODELS.md
python3 tools/model_gen/door_pathway/sounds.py src/main/resources/assets/circle_of_inevitability --only my_sound --list docs/pathways/door_pathway/EFFECTS.md
```

## Sounds

`sounds/door_pathway/`, 133 of them, all synthesised by `sounds.py` (the first Door pathway's instruments, improved, and new ones). Each authority has a voice of its own: a key that turns, a note on glass, a page, a snap out of silence, a breath held back, a chord that falls apart, a lock that falls shut. The Slam is the loudest: a hinge, a fifth of a second of nothing, the bang.

<!-- sounds -->
| Sound | Its subtitle | Blocks it carries |
|---|---|---|
| `door` | A key turns | 16 |
| `position` | A clear note on glass | 16 |
| `replication` | A page turns | 16 |
| `space` | Space snaps | 16 |
| `concealment` | A breath is held back | 16 |
| `conceptualization` | A chord falls apart | 16 |
| `seals` | A lock falls shut | 16 |
| `door_opens` | A Door opens | 16 |
| `door_shuts` | A Door shuts | 16 |
| `door_breaks` | A Door breaks | 16 |
| `step_through` | Somebody steps through a Door | 16 |
| `keyhole` | A Keyhole opens | 16 |
| `keyhole_hit` | Starlight strikes | 16 |
| `all_open` | All seven locks are open | 40 |
| `locks_shut` | Locks shut | 16 |
| `peephole` | A peephole opens | 16 |
| `wooden_door` | A wooden door stands there | 16 |
| `ban` | The way is barred | 32 |
| `great_key` | A great key strikes | 32 |
| `slam_hinge` | A hinge creaks | 32 |
| `slam` | A Door slams shut | 64 |
| `slam_stays` | Wood settles | 16 |
| `thousand_hinges` | Everything opens | 96 |
| `one_lock` | Everything is shut | 96 |
| `flash` | A blinding flash | 16 |
| `loud_noise` | A deafening noise | 40 |
| `curtain` | A dark curtain falls | 16 |
| `fog` | Fog pours out | 16 |
| `gas` | Bad air gathers | 16 |
| `lungs_empty` | Somebody gasps for air | 16 |
| `strings` | Threads are pulled | 16 |
| `escape` | Somebody is gone | 16 |
| `freezing` | Frost bites | 16 |
| `frozen_solid` | Somebody freezes solid | 16 |
| `shatter` | Ice shatters | 32 |
| `slips` | Somebody slips | 16 |
| `ground_gives` | The ground gives way | 32 |
| `wind` | A gale blows | 16 |
| `shock` | Lightning cracks | 16 |
| `snap` | Somebody snaps their fingers | 16 |
| `ignites` | Something catches fire | 16 |
| `bill` | An Act begins | 16 |
| `encore` | Applause | 16 |
| `curtain_call` | The curtain falls | 32 |
| `vanishes` | A cloth falls on nothing | 16 |
| `firedamp` | Gas goes off | 48 |
| `fire_breath` | Fire is blown | 32 |
| `grapeshot` | Gravel flies | 32 |
| `ball` | A crystal ball glows | 16 |
| `ball_answers` | The stars answer | 16 |
| `ball_silent` | The stars are silent | 16 |
| `interference` | The stars disagree | 16 |
| `found_out` | Somebody is found out | 16 |
| `veil` | A veil opens | 16 |
| `star_key` | Stars form a key | 16 |
| `star_key_strikes` | A key of stars strikes | 16 |
| `exchange` | Two change places | 16 |
| `same_place` | Two are in one place | 32 |
| `lost` | A compass spins | 16 |
| `where_was` | Time runs back | 16 |
| `where_will_be` | Time runs ahead | 16 |
| `arrival_ticks` | A star goes out | 16 |
| `mind` | A mind is sent away | 16 |
| `premonition` | A star glints | 16 |
| `book_opens` | A book opens | 16 |
| `pen` | A pen scratches | 16 |
| `recorded` | A power is recorded | 16 |
| `record_fails` | A page tears | 16 |
| `page_burns` | A page burns | 16 |
| `state` | A state is copied | 16 |
| `person` | A likeness stands up | 16 |
| `scene` | A scene is laid over the ground | 48 |
| `twin` | There are more of somebody | 16 |
| `crown` | An authority is borrowed | 32 |
| `blink` | Somebody blinks away | 16 |
| `travelers_door` | A Traveler's Door opens | 16 |
| `coordinate` | A Coordinate is set | 16 |
| `hand` | An unseen hand grabs | 16 |
| `hand_throws` | An unseen hand throws | 16 |
| `exile` | Somebody is exiled | 40 |
| `exile_back` | Somebody is thrown back out | 16 |
| `rift_strains` | Space strains | 16 |
| `rift` | Space is torn | 48 |
| `wander` | A way to another world opens | 16 |
| `wander_back` | Somebody comes back | 16 |
| `crowd_gate` | A gate for a whole crowd opens | 64 |
| `planets` | Nine planets gather | 48 |
| `planet_falls` | A planet falls | 64 |
| `planet_strikes` | A planet strikes | 96 |
| `collapse` | Space collapses | 48 |
| `another_world` | Another world opens | 96 |
| `world_ends` | A world ends | 64 |
| `rule` | A rule holds here | 48 |
| `everywhere` | Somebody is everywhere | 48 |
| `conceal` | Something is hidden | 16 |
| `revealed` | A hiding place breaks | 16 |
| `secret` | A secret is kept | 16 |
| `name_struck` | A name is struck out | 16 |
| `transfigure` | Somebody takes another shape | 16 |
| `layer_breaks` | A Door breaks for somebody | 16 |
| `worms` | Worms of Star crawl | 16 |
| `worms_gather` | Worms of Star gather | 32 |
| `charm` | A charm is spent | 16 |
| `toy` | Somebody becomes a toy | 16 |
| `toy_winds` | Clockwork winds | 16 |
| `snow_globe` | A snow globe is shaken | 16 |
| `symbol` | Somebody becomes a symbol | 16 |
| `concept` | Somebody becomes a concept | 16 |
| `cage` | A cage rises | 32 |
| `cage_creeps` | Walls come nearer | 16 |
| `seal_drop` | Starlight falls | 16 |
| `small_door` | A small door shuts in somebody | 16 |
| `labyrinth` | A labyrinth rises | 48 |
| `labyrinth_loops` | A way leads back | 16 |
| `sky` | A starry sky unfolds | 48 |
| `sky_cracks` | A sky cracks | 16 |
| `sky_tears` | A sky tears | 64 |
| `seal_away` | Something is sealed away | 32 |
| `law_gone` | A law of the world is gone | 64 |
| `law_back` | A law of the world is back | 48 |
| `sphere` | Darkness gathers in a hand | 32 |
| `sphere_flies` | Something heavy flies | 32 |
| `sphere_bursts` | The Dark Sphere bursts | 96 |
| `form_4` | Somebody shows what they are | 32 |
| `form_3` | Somebody shows what they are | 48 |
| `form_2` | Somebody shows what they are | 64 |
| `form_1` | Somebody shows what they are | 80 |
| `form_0` | Somebody shows what they are | 128 |
| `form_ends` | Somebody takes their own shape again | 32 |
| `ascension` | Every door in the world opens | 16 |
| `prayer` | A friend calls | 16 |
| `permission` | An authority is held | 32 |
| `refused` | A door is locked | 16 |
<!-- end of sounds -->
