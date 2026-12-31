# The effects of the new Fool pathway

Everything the new Fool pathway (the design is "Fool pathway design.pdf") shows and plays, made before its abilities (those are in [FOOL.md](FOOL.md)): for each thing it does there is one ready call with its models, its dust and its sounds. This page says **what to call and at which tick to act**. Nothing here moves, hurts, holds or hides anybody: that is the ability's part.

- **See them in game** (cheats on): `/foolpathwayfx smile` for one, `/foolpathwayfx key5` for a key, `/foolpathwayfx all`, `/foolpathwayfx stop`. TAB lists the names; the groups are `eyes`, `screen`, `key1` to `key7`, `forms`, `authorities`. Stand in the open with a creature before you.
- **Copy a call from the preview**: every display is one line in `FoolFxPreview`, and that line shows how it is meant to be called, in which order, and at which tick what follows.
- **Code**: `blasphemy_slate/beyonder_characteristics/fool_pathway/`. **Single models**: [MODELS.md](MODELS.md). **Tests**: `./gradlew runGameTestServer -PonlyTests=fool_pathway_*`.
- **Names**: everything new is called `fool_pathway`. The folder `fool` belongs to the Fool's Mask, a sealed artifact, and the older Fool pathway, now Miracle Invoker, keeps its models in `attendant_of_mysteries`.

## How to use them

```java
Eyes everybody = Eyes.all(sl), you = Eyes.only(player);

CardsFx.flies(everybody, card, from, way, far);                         // over by itself
Later.run(sl, CardsFx.ticks(far), () -> {                               // the constant or the method says when it is there
    CardsFx.hits(everybody, card, target, from);
    CardsFx.comesTrue(everybody, card, player, target, null, 0);
    Later.run(sl, CardsFx.COMES_TRUE, () -> act(card, target));
});

String tag = FxPlaces.tag("fool_wall");                                 // what stays needs a tag of its own ...
FoolingFx.paints(everybody, Picture.WALL, at, yaw, 1, 400, tag);
FiveEyesFx.line(player, at, Lie.THING, 5, 400, tag);                    // ... and only you see that it is a Lie
FoolingFx.runsAway(everybody, at, yaw, 1, tag);                         // broken early: this takes it away and shows how
```

- **`Eyes`** says who sees and hears it: [MODEL_FX.md](../../MODEL_FX.md#eyes-who-sees-it). `FxPlaces` has the chests, hands and spots beside somebody that displays hang on. A method that takes a `ServerPlayer you` first is for that player alone.
- **Constants in capitals** are the tick, counted from the call, at which the picture reaches the point where the ability should act. Use the constant and not the number, then the two stay together when somebody changes one.
- **`yaw`** is where the front looks, like an entity's. What is to face the player gets `player.getYRot() + 180`.
- **`ticks`** is how long it stays. **`tag`**: give every cast its own. Whatever has a tag has a way to end it early, or `eyes.clear(spot or body, tag)`.
- **`size`** 1 is a grown person; `FxPlaces.bodySize(one)` for anybody else.

## Lies and the five eyes (`FiveEyesFx`)

| What | Call | When |
|---|---|---|
| The row of five over an enemy, only for you | `shows(you, one, shut, ticks, tag)`; clear the tag and call it again when the number changes | |
| One shuts, one opens | `shuts(eyes, one, shut)`, `opens` | |
| All five are shut | `stares(eyes, one, ticks, tag)`, `staresEnds` | |
| Somebody stands still and thinks | `thinks(eyes, one, ticks, tag)`, then `opens`; `thinksNoMore` if they moved | full after `ticks` |
| The thin yellow line round a Lie, only for you | `line(you, at, Lie, size, ticks, tag)`, or round an entity `line(you, one, ticks, tag)`. `Lie` is `PERSON`, `THING` or `PLACE` | |
| Somebody believes it; fire tears it | `believed(eyes, at, Lie, size)` or `believed(eyes, one)`; `torn` | |
| How far something reaches | `reach(you, at, radius, ticks, tag)` | |
| A Permission opens, somebody is refused, an authority comes to light | `permission(eyes, holder, Authority)`, `refused(eyes, one)`, `comesToLight(eyes, who, authority)`, `sign` | |
| Feeling for danger, in the world | `danger(you, from, ticks)` from Sequence 5, `danger(you, from, to, ticks)` from 2 | |

## Your own screen (`FoolHud`)

| What | Call |
|---|---|
| The emblem: an eye without a pupil with its nine points | `emblem(player, sequence)`, or with a function that says for each authority how its point shines: `DARK`, `PALE` (its key is open), `HALF`, `FULL`, `HELD` (somebody holds it over you). `hideEmblem` |
| The next two cards, or an empty deck | `nextCards(player, first, second)`, `deckEmpty`, `hideCards` |
| Rows of small signs: figurines, Wishes, worms, lives | `sleeve(player, full, holds)`, `wishes(player, earned, holds)`, `worms(player, free, all)`, `lives(player, left, all)`, each with a `hide...` |
| The bill behind the Smile | `bill(player, part)` from 0 to 1, `hideBill` |
| A player who is fooled sees their own eyes, and that they should think | `ownEyes(fooled, shut)`, `hideOwnEyes`, `think(fooled, ticks)` |
| Something over the whole screen | `veil(player, Veil, ticks)`, `noVeil`, `noVeils`. `Veil`: `EYELIDS`, `WRONG`, `VELVET`, `FLASH`, `STAR`, `STRINGS`, `PAST`, `BLANK`, `FOG`, `FOG_THICK` |
| What holds for a while | `sign(player, Sign, ticks)`, `noSign` |
| Feeling for danger | `danger(player, from, ticks)`: the edge of the screen it comes from; `danger(player, ticks)` for a trap or a fall |

## Key 1: the tarot deck (`CardsFx`)

`Card` is the deck: `id`, `title`, the Sequence it comes in (`from`), how long its picture takes (`ticks`), `icon()`, and `Card.deck(sequence)`.

| What | Call | When |
|---|---|---|
| Choose one of two | `choice(you, first, second, ticks, tag)` | |
| It flies; it bends; it is sure of its target; it comes back on a thread; it is simply there | `flies(eyes, card, from, way, blocks)`, `bends(eyes, card, path)`, `homes(eyes, card, from, target, ticks)`, `back`, `arrives` | `ticks(blocks)`, at `SPEED` 1.8 blocks a tick |
| It hits and comes true | `hits`, then `comesTrue(eyes, card, you, target, other, turn)`. `other` is the second one of The Lovers, `turn` 0 to 11 where the Wheel of Fortune stops | `COMES_TRUE` 6, The Tower at `TOWER_STRIKES` 20 |
| It remembers the one before (3); somebody else has thrown it (6); for everybody near (0) | `remembers`, `somebodyElseDidIt`, `forEverybody` | |
| Under the deck, the deck is empty, a card or the deck to look at | `under`, `shuffles`, `shows`, `fan`, `deck` | `SHUFFLED` 24 |

## Key 1: Destiny and the Spirit World (`FateFx`)

| Entry | Call | When |
|---|---|---|
| Spirit Vision | `spiritVision`; for you alone `aura(you, one, Aura.of(health), ticks, tag)`, `mood`, `momentAhead` (Sequence 2) | |
| Flip a Coin | `coin(eyes, who, Side)`, `coinAtOnce` (8), `coinTurned` (2), `coinSpins` | `COIN_FALLS` 24, `COIN_TURNED` 14 |
| Dowsing Rod | `rod`, `rodPulls(eyes, who, yaw, near, ticks, tag)`, `rodWay`, `rodFound` | |
| Dream Divination | `dreams`, `dreamEnds`; what happened somewhere: `shape(you, at, yaw, Shape, ticks)`; whoever looks out of a wall: `looksOut` | the picture stands `DREAM_PICTURE` blocks over the head |
| Jam Fate | `jams(eyes, target, Jam, ticks, tag)`, `jammed` each time it works; `river` | |
| Walk in the Spirit World | `leaves`, `spirit`, `spiritStep`, `spiritGround`, `comesAfter` | `SPIRIT_LEAVES` 14 |
| The Seven Lights | `light(eyes, Light, at, yaw, ticks, tag)`, `lightGives`, `lightStar` (Venithan), `lightGoes` | `LIGHT_THERE` 12, `STAR_STRIKES` 11 |
| Speak the Future | `spoken` for each `Sentence`, then `falls`; `nobodyLeaves` and `nobodyLeavesStops`; `nobodyDies`; `helpComes(eyes, Help, at, yaw)`; `endsBadly` and `accident`; `myFriend`; `willBeBack` and `isBack`; `ends` takes away what a sentence left standing | `GROUND_GONE` 14, `HELP_THERE` 16 |

## Key 2: paper (`PaperFx`)

| Entry | Call | When |
|---|---|---|
| Paper Daggers | `outOfTheSleeve`, `dagger(eyes, from, way, blocks, n)` for number n of a throw, `cuts(eyes, target, from)` | n * `APART` 2 + `ticks(blocks)`, at `SPEED` 2.2 |
| ... stick as steps (8), cane and bricks (7) | `sticks(eyes, you, wall, way, ticks, tag)`; `cane`, `caneHeld`; `brick(eyes, target, blocks, ticks)` | `CANE_STRIKES` 4; a brick after its `ticks` |
| ... a sheet of paper (6), back on threads (5), birds (4) | `sheet`, `back`, `birds(eyes, who, targets, ticks)` | as they say |
| ... cuts that open again (3), from all sides (1) | `opensAgain`, `circle` | `CIRCLE_CLOSES` 9 |
| Paper Figurine | `folds`, `takesTheBlow(eyes, was, yaw, size, now)`, `getsUp`, `guise`, `figurine`, `burns`, `heart` (3), `scraps` | `FOLDED` 40, `GETS_UP` 16 |

## Key 2: Fooling (`FoolingFx`)

| Entry | Call | When |
|---|---|---|
| Smile | `smiles`, `smileTakes(eyes, who, from)` for each blow, `billGrows(you, part, ticks, tag)`, `bill(eyes, pays, smiled)`, `smileEnds` | `BILL_LANDS` 8 |
| Somersault | `somersault`; the image: `laughs` every `LAUGHS` 26, `image` for whoever has no skin to show, `imageBursts`, `confettiFalls` | |
| Illusion | `paints(eyes, Picture, at, yaw, size, ticks, tag)` with the brush, `painted` without it, `brushHeld`, `runsAway` | `PAINTED` 12 |
| ... when it is believed | `fireBurns`, `pitSwallows`, `wallStops`, `beastStrikes` (`beastWalks`), `thunderDeafens`, `treasureShuts` | `BEAST_STRIKES` 7, `LID_SHUTS` 5 |
| ... a crowd (5), the end of the world (2), somebody made up (0) | `stranger(eyes, at, yaw, n, ticks, tag)` and `strangerStrikes`; `skyFalls`; `madeUp` | `SKY_LANDS` 48, `MADE_UP` 44 |
| Hide a Thing | `hides`, `hiddenLine` (only you), `foundAgain` | `HIDDEN` 14 |
| Reveal | `bows`, then `reveal(eyes, target, you, shut)`, `applause` (4) | `BOW` 10, then `SEES` 5 |
| False Thought | `thought(eyes, target, Thought, ticks, tag)` | `THOUGHT_IN` 14 |
| Blind Stupidity | `blindStupidity(eyes, who, targets)` | `BLIND` 26 |
| Fool Time, History, Fate | `foolTime` and `tooLate`; `foolHistory`; `foolFate` and `fateStrikes` | `HISTORY_CHANGES` 10 |

## Key 3: Grafting (`GraftFx`)

| Entry | Call | When |
|---|---|---|
| Air Bullet | `snap`, `shoots(eyes, from, way, blocks, Shot.of(sequence))`, `hits`, `bounces` (2) | `shot.ticks(blocks)` |
| Damage Transfer | `woundMoves(eyes, one, leg)`, `woundGiven(eyes, from, to)` | `WOUND_MOVED` 9 |
| Flaming Jump | `flameWay` (only you), `intoTheFlame`, `outOfTheFlame` | `FLAME_GONE` 7 |
| Control Flames | `flameRises`, `flameDies`, `whip`, `flameBall`, `flamePulled` (6), `flameRing` (5), `flameWaits`, `coldFlames` (1) | `WHIP_SNAPS` 6, `FIRE_PULLED` 10 |
| Sleight of Hand | `takes(eyes, who, at, quiet)`, `handsChange` (6), `outOfTheHat` (2) | `GLOVE_CLOSES` 6, `HANDS_CHANGED` 6, `OUT_OF_THE_HAT` 16 |
| Two Places | `twoPlaces` at both ends (its middle is empty for a `Passage`), `goesThrough`, `seamCloses`, `seamBreaks` | `SEAM_OPEN` 22 |
| No Way Out | `noWayOut`, `wayTurns` at both places | |
| Skip the Middle, Another Target | `skips`; `otherTarget(eyes, aims, one or stone, ticks, tag)` | `SKIPPED` 11 |
| Lend a Concept | `Idea.of(stack)` says what a thing can lend; `lends`, `has`, `ideaGoes`, `lendsToAPlace` and `authorityTied` (0) | `IDEA_THERE` 10, `AUTHORITY_TIED` 14 |
| No Distance | `noDistance(eyes, who, target, n)`, n from 0 to 2 at Sequence 0 | n * 5 + `NO_DISTANCE` 3 |
| Seams and knots for anything else | `tied`, `seam`, `ties`, `unties` | |

## Key 3: The Star (`StarFx`)

| What | Call | When |
|---|---|---|
| You take the idea of a star | `begins` | `STAR` 26 |
| You are one | `burns(eyes, who, radius, ticks, tag)`, `burnsThem` for whoever is near, `middle(who)` | for `BURNS` 60 |
| It goes out, the ground glows | `goesOut`, `groundGlows` | `GOES_OUT` 9, for `GROUND_GLOWS` 200 |
| A blow puts it out in your hands | `breaks` | |

## Key 4: Shapeshifting (`FacesFx`)

| Entry | Call | When |
|---|---|---|
| Take a Face | `learns(eyes, target, you, tag)`, `changes`, `faceFalls`, `mask` | `LEARNT` 60, `FACE_CHANGED` 12 |
| No Face | `noFace(eyes, who, falseEyes, ticks, tag)`, `limbGrows` (2) | `FACELESS` 10 |
| Wipe the Face | `wipes(eyes, target, you, Wiped.of(sequence), ticks, tag)` | `WIPED` 5 |
| Give a Face | `gives`, `givesToAThing` (1) | `FACE_ON` 12 |
| Small as a Bookmark | `shrinks`, `bookmark`, `shadow` (1), `growsBack`; an enemy in the book (0): `bookShuts`, `bookOpens` | `SMALL` 14, `BOOK_SHUT` 14 |
| Body and Spirit | `allSpirit`, `allBody`, `spiritStrikes` (0) | `SPIRIT` 10 |
| Change the Place | `placeChanges(eyes, at, yaw, Place, radius, ticks, tag)`, `place` for late comers, `placeEnds`; in it `shelfFalls` and `cityLooks` | `PLACE_CHANGED` 30, `SHELF_LANDS` 11 |

## Key 5: Puppetry (`ThreadsFx`)

| Entry | Call | When |
|---|---|---|
| Take the Threads | `threads` (only you), `reaches`, `held(eyes, target, you, n, ticks, tag)` with n of `ALL` 10, `torn` | |
| It is a puppet | `rises`, `puppet(you, puppet, ticks, tag)` for whoever can see it, `falls`, `letsGo` | `YOURS` 14 |
| Pull a Thread | `Pull.of(sequence)`; `pulls`, `knots`, `throwsThem`, `cuts` | `PULLED` 6, `THROWN` 9 |
| Give an Order | `order`, `guards`; one word to a stranger (0): `oneWord`. `Order` is the list | `UNDERSTOOD` 8 |
| Through Its Eyes | `intoItsEyes`, `intoItsEyesEnds` | `EYES_OPEN` 14 |
| Worm of Spirit | `wormInHand`, `wormGoesIn`, `wormShines` (only you), `wormDies`, `worm` | `WORM_IN` 13 |
| Change Places | `swaps`, `woundsStay` (1) | `CHANGED` 5 |
| Old Threads | `Old` is the list. `oldThreads`, then `bonesRise`, `woodGrabs`, `leatherHolds`, `fieldCloses` with `fieldRustles`, `breadThread` | `OLD_THREADS` 14, `BONES_STAND` 20, `WOOD_HOLDS` 8 |
| Threads of a Concept | `conceptThreads`, `conceptTaken(eyes, at, radius, maker, tag)` | `CONCEPT_TURNS` 13 |
| A thread between any two things | `thread(eyes, from, to, tight, ticks, tag)` | |

## Key 6: Mysteries and Miracles (`MysteriesFx`)

| Entry | Call | When |
|---|---|---|
| Something Is Wrong | `wrong(eyes, at, radius, tag)` again every `WRONG` 100; `steps`, `lampWrong`, `doorOpen`, `pictureLooks`, `wallLooks` (1) for things of the place itself | |
| Let Them Out | `outOfTheSleeve`, `allSides` (3), `bites`, `tentacleGrabs` and `tentacle` (2), `youStandUp` (0) | `WORMS_THERE` 12, `TENTACLE_HOLDS` 9, `YOU_STAND_UP` 12 |
| Go Unseen | `goesUnseen(eyes, who, watching, ticks, tag)`, `seenAgain` | |
| Grant a Wish | `wishSeen` (only you), `wishGranted`, `wishesHeld(eyes, who, earned, holds, ticks, tag)` | |
| Make a Wish | `wishes`, then what `Wish` says: `isThere`, `well`, `unsaid`, `mended` with `mendedSound`, `friendComes`, `smaller`, `noGodsHere` with `noGods`, `more`, `houseRises`; `twists` | `SAID` 16, `FRIENDS_THERE` 8, `SMALLER` 14, `CITY_STANDS` 50 |
| Struck by a Miracle | `struck(eyes, target, Miracle.any(random), yaw)`, `jumps` for the lightning | `miracle.strikes` |

## Key 6: the Curtain and your kingdom (`KingdomFx`)

| What | Call | When |
|---|---|---|
| The Curtain | `curtain(eyes, at, wide, ticks, tag)`, `inside(player, ticks)`, `stops`, `opens`, `eyeBehind`, `curtainRises`; `wall` for a straight length | `CURTAIN_DOWN` 16, `PARTED` 14, `EYE_BEHIND_SHUTS` 24 |
| The palace | `kingdomComes`, `room(eyes, at, yaw, cells, ticks, tag)`, `throne`, `kingdomEnds`, `notFound` | `KINGDOM` 40, `OUTSIDE` 34 |
| The doors | `Door` is the list. `door`, `doorOpens`, `doorsChange`, `doorBreaks`; behind the door of glass `likeness` | `DOOR_OPEN` 12, `DOORS_CHANGED` 10, `LIKENESS_STRIKES` 11 |

## Key 7: History (`HistoryFx`)

| Entry | Call | When |
|---|---|---|
| Borrow from Yesterday, from tomorrow | `yesterday`, `tomorrow`, `givenBack` | `BORROWED` 16 |
| Call It Up | `looksFor` (only you), `calledUp(eyes, at, yaw, size, strong)`, `thingCalled`, `grayMark`, `goesBack` | `CALLED` 20, `GONE` 4 |
| Hide in the Fog | `intoTheFog(eyes, who, Depth, ticks, tag)`, `hiddenHere`, `outOfTheFog`, `leftInTheFog` (0) | `INTO_THE_FOG` 12, `OUT_OF_THE_FOG` 6, `LEFT_IN_THERE` 16 |
| Fog and Frost | `fogAndFrost(eyes, at, radius, ticks, tag)`, `cold` on everybody in it, `thinFog` for yourself, `grayPerson` (2), `comesOutInIt` (1), `bank` | `FOG_THERE` 26 |
| Old Wounds | `woundsSeen`, `oldWounds` | `WOUNDS_OPEN` 14 |
| A Scene from the Past | `scene(eyes, at, yaw, Scene, radius, ticks, tag)`, `stands` for late comers, `distorted`, `darkFinds`, `weather`, `sceneKept`, `sceneEnds` | `SCENE` 34, `DARK_FINDS` 12, `WEATHER_STRIKES` 9, `KEPT` 40 |
| The voice of History as a thing | `musicBox` | |

## Forms, death, becoming the Fool (`FormsFx`)

| What | Call | When |
|---|---|---|
| Mythical Form | `form(eyes, who, sequence, ticks, tag)`, `formEnds`; `formLook` for images and mobs. The body's size and `hidesBody()` are `status/GiantForm` | `changes(sequence)`: `CHANGES` 9, at Sequence 0 `CLOAK_STANDS` 24; `height(sequence)` |
| ... three heaps (3), arms nobody sees (2), the hem's tricks (0) | `heap`, `toTheNext`; `arms`; `hem(eyes, who, target)` | `NEXT_HEAP` 7, `HEM` 7 |
| Death, and getting up from it | `dies`, `returns(eyes, at, yaw, size)`, `lives(you, left, ticks, tag)`; `fallsApart` | `RETURNED` 33 |
| A step up; the emblem | `advance`, `emblem` | `ADVANCED` 45 |
| Somebody becomes the Fool | `worldForgets(eyes, all)`, then `telegram`; `mask` | `FORGOTTEN` 24 |
| A prayer | `prays(eyes, one, god)` | |

`Authority` has the nine authorities: `id`, `title`, `rgb`, the key they belong to, when they open and from which Sequence they are held (`openAt`, `heldAt`, `heldInFullAt`, `ofKey(key)`) and the voice of each (`sound(...)`).

## Icons

`textures/gui/ability_menus/fool_pathway/<name>.png`, 32 x 32. An entry's icon is its name in small letters with `_` (`throw_a_card`, `air_bullet`, `struck_by_a_miracle`), a passive's as well (`feeling_for_danger`). Whatever comes from a list has the id of the list behind a prefix:

| Prefix | For |
|---|---|
| `card_` | The 22 cards (`Card.icon()`), and `deck_empty` |
| `light_`, `jam_`, `say_`, `dream_` | The Seven Lights, what one can jam, the sentences, what one can dream of (`a_place`, `the_other_side`, `a_thing`, `somebody`, `yourself`) |
| `paint_`, `thought_` | Illusions, False Thoughts |
| `flames_`, `sleight_`, `skip_`, `target_`, `idea_` | Control Flames, Sleight of Hand, Skip the Middle, Another Target, Lend a Concept |
| `wipe_`, `place_` | What Wipe the Face takes at each Sequence, what a place can become |
| `pull_`, `order_`, `old_` | What Pull a Thread does at each Sequence, orders, Old Threads |
| `asks_`, `wish_`, `miracle_`, `door_` | What others wish for, your own Wishes (`wish_limit` adds a limit), Miracles, the doors of the kingdom |
| `call_`, `fog_`, `scene_` | What to call up, how deep to hide, the scenes (`scene_record` records your own) |
| `permission_` | The nine Permissions |

`textures/gui/fool_pathway/` has what stands on the screen: `emblem`, `point_<authority>_<dark, pale, half, full, held>`, `eye_open`, `eye_shut`, `bill_0` to `bill_10`, the rows, the veils and the small signs. The Pathway's own icon is `pathway_icons/fool_pathway.png`.

## Adding one more

| New | What to do |
|---|---|
| An icon | A function named after it in `tools/model_gen/fool_pathway/icons.py`, then run `python3 tools/model_gen/fool_pathway/icons.py` |
| A sound | A function and its line in `SOUNDS` in `sounds.py`, then run the line below. Nothing to do in Java: `ModSounds.allOf("fool_pathway")` registers whatever is in `sounds.json`. Play it with `FoolSounds.play(eyes, at, "name", 1f, 1f)`, and write the name there as it is: the test reads it |
| An illusion | A model `paint_<id>` in `lies.py`, an icon `paint_<id>`, one line in `FoolingFx.Picture`, a method for what happens when it is believed |
| A thought | A picture in `lies.py` for `thought_<id>`, an icon, one line in `FoolingFx.Thought` |
| An idea to lend | A model `idea_<id>` in `graft.py`, an icon, one line in `GraftFx.Idea` with the things that have it |
| A miracle | Its model in `miracles.py`, an icon `miracle_<id>`, a sound, one line in `MysteriesFx.Miracle` with the tick at which it strikes, its case in `struck` |
| A scene from the past | Its models in `history.py`, an icon `scene_<id>`, one line in `HistoryFx.Scene` with its sound, its case in `stands` |
| A place, a door, a sentence, an order | Its model where it needs one, an icon, one line in `FacesFx.Place`, `KingdomFx.Door`, `FateFx.Sentence` or `ThreadsFx.Order` |
| A display | A method in the class of its key and one line in `FoolFxPreview` |

The game tests notice a line without its icon, its model or its sound.

```
python3 tools/model_gen/fool_pathway/generate.py src/main/resources/assets/circle_of_inevitability --list docs/pathways/fool_pathway/MODELS.md
python3 tools/model_gen/fool_pathway/sounds.py src/main/resources/assets/circle_of_inevitability --only my_sound --list docs/pathways/fool_pathway/EFFECTS.md
```

## Sounds

`sounds/fool_pathway/`, 278 of them in 322 files, all synthesised by `sounds.py` with the instruments of `tools/model_gen/sound_kit.py` (any Pathway can use them). Each of the nine authorities has a voice of its own: a coin that doesn't fall, many that breathe in, a circus behind three walls, thread pulled through cloth, something kneaded, wood on wood, velvet, a music box backwards, one clear note.

<!-- sounds -->
| Sound | Its subtitle | Blocks it carries |
|---|---|---|
| `a_destiny` | A coin spins | 16 |
| `a_spirit_world` | Many voices breathe in | 16 |
| `a_fooling` | A circus behind the walls | 16 |
| `a_grafting` | Thread runs through cloth | 16 |
| `a_shapeshifting` | Something soft is kneaded | 16 |
| `a_puppetry` | Wood knocks, a string tightens | 16 |
| `a_mysteries` | Heavy cloth falls | 16 |
| `a_history` | A music box plays backwards | 16 |
| `a_miracles` | One clear note | 16 |
| `eye_opens` | An eye opens | 16 |
| `eye_shuts` | An eye shuts | 16 |
| `all_eyes_shut` | Five eyes shut | 24 |
| `thinks` | Somebody stands still and thinks | 16 |
| `believed` | A lie comes true | 24 |
| `lie_torn` | A lie tears | 16 |
| `permission` | An authority is held | 32 |
| `refused` | Something laughs at you | 16 |
| `danger` | Danger | 16 |
| `prayer` | Somebody prays | 16 |
| `advance` | Somebody knows more than before | 32 |
| `card` | A card flies | 16 |
| `card_hits` | A card cuts | 16 |
| `card_true` | A card comes true | 24 |
| `deck_shuffled` | Cards are shuffled | 16 |
| `deck_empty` | The last card is gone | 16 |
| `next_card` | A card turns over | 16 |
| `card_under` | A card goes under the deck | 16 |
| `card_the_magician` | The Magician comes true | 24 |
| `card_the_moon` | The Moon comes true | 24 |
| `card_the_sun` | The Sun comes true | 24 |
| `card_the_star` | The Star comes true | 24 |
| `card_strength` | Strength comes true | 24 |
| `card_the_chariot` | The Chariot comes true | 24 |
| `card_the_hermit` | The Hermit comes true | 24 |
| `card_temperance` | Temperance comes true | 24 |
| `card_the_lovers` | The Lovers come true | 24 |
| `card_the_high_priestess` | The High Priestess comes true | 24 |
| `card_the_hanged_man` | The Hanged Man comes true | 24 |
| `card_wheel_of_fortune` | The Wheel of Fortune turns | 24 |
| `card_the_tower` | The Tower falls | 24 |
| `card_the_devil` | The Devil laughs | 24 |
| `card_justice` | Justice comes true | 24 |
| `card_the_empress` | The Empress comes true | 24 |
| `card_death` | Death comes true | 24 |
| `card_the_emperor` | The Emperor comes true | 24 |
| `card_the_hierophant` | The Hierophant comes true | 24 |
| `card_judgement` | Judgement comes true | 24 |
| `card_the_world` | The World comes true | 24 |
| `card_the_fool` | The Fool comes true | 24 |
| `spirit_vision` | Somebody sees spirits | 16 |
| `coin_flicked` | A coin is flipped | 16 |
| `coin_lands` | A coin lands | 16 |
| `coin_edge` | A coin stays on its edge | 16 |
| `coin_turned` | A coin is turned over | 24 |
| `rod_pulls` | A stick pulls | 16 |
| `rod_found` | A stick has found something | 16 |
| `dream` | Somebody dreams | 16 |
| `dream_ends` | Somebody wakes | 16 |
| `fate_jams` | Fate jams | 32 |
| `fate_flows` | A river that nobody sees | 16 |
| `spirit_leaves` | A spirit leaves its body | 16 |
| `spirit_step` | A step in another world | 16 |
| `spirit_comes_back` | A body comes after its spirit | 16 |
| `light_red` | The Red Light turns to somebody | 64 |
| `light_orange` | The Orange Light turns to somebody | 64 |
| `light_yellow` | The Yellow Light turns to somebody | 64 |
| `light_green` | The Green Light turns to somebody | 64 |
| `light_blue` | The Blue Light turns to somebody | 64 |
| `light_indigo` | The Indigo Light turns to somebody | 64 |
| `light_violet` | The Violet Light turns to somebody | 64 |
| `light_strikes` | A star falls | 48 |
| `light_goes` | A Light turns away | 32 |
| `future_spoken` | Something is said that is already true | 96 |
| `ground_opens` | The ground opens | 64 |
| `nobody_leaves` | Nobody leaves | 96 |
| `nobody_dies` | Nobody dies today | 64 |
| `help_comes` | Help is coming | 96 |
| `accident` | An accident | 16 |
| `my_friend` | An enemy becomes a friend | 24 |
| `i_am_back` | Somebody is back, as they said | 48 |
| `dagger` | Paper flies | 16 |
| `dagger_sticks` | Paper sticks in stone | 16 |
| `dagger_cuts` | Paper cuts | 16 |
| `cane` | A cane strikes | 16 |
| `brick` | A brick lands on a head | 16 |
| `paper_birds` | Paper birds fly up | 16 |
| `cuts_open` | Old cuts open | 16 |
| `daggers_back` | Paper slides into a sleeve | 16 |
| `figurine_folded` | Paper is folded | 16 |
| `figurine_takes_it` | A blow hits paper | 24 |
| `figurine_grows` | Paper unfolds into somebody | 16 |
| `figurine_burns` | Paper burns | 16 |
| `smile` | Somebody smiles | 16 |
| `smile_blow` | A blow is written down | 16 |
| `bill` | The bill comes | 24 |
| `bill_passed_on` | Somebody else pays | 16 |
| `somersault` | Somebody turns over in the air | 16 |
| `laugh` | An image laughs | 24 |
| `image_bursts` | An image bursts | 16 |
| `confetti` | Confetti | 16 |
| `paints` | Something is painted into the air | 16 |
| `paint_runs` | Paint runs | 16 |
| `painted_fire` | Fire crackles | 16 |
| `pit_falls` | Somebody falls | 16 |
| `wall_stops` | A wall that was painted holds | 16 |
| `beast_roars` | A beast roars | 48 |
| `beast_strikes` | A beast strikes | 24 |
| `painted_thunder` | Thunder | 96 |
| `treasure_shuts` | A lid shuts over a hand | 16 |
| `crowd` | A crowd murmurs | 24 |
| `sky_falls` | The sky falls | 128 |
| `made_up` | Somebody breathes for the first time | 16 |
| `hides` | Something is hidden | 16 |
| `found_again` | Something is there again | 16 |
| `bow` | Somebody bows | 24 |
| `reveal` | Somebody sees all of it at once | 48 |
| `applauded` | Applause | 32 |
| `thought` | A thought | 16 |
| `blind` | The show begins | 96 |
| `time_fooled` | A clock is not sure | 48 |
| `history_fooled` | Two of the same go past each other | 32 |
| `fate_fooled` | Fate looks at the wrong one | 48 |
| `snap` | Fingers snap | 16 |
| `air_bullet` | Bang | 32 |
| `air_steam` | A steam rifle that is not there | 48 |
| `air_cannon` | A cannon that is not there | 64 |
| `air_artillery` | Coastal artillery | 128 |
| `air_hits` | Air strikes | 16 |
| `air_bounces` | Air jumps off a wall | 16 |
| `wound_moves` | A wound wanders | 16 |
| `wound_given` | A wound changes its owner | 16 |
| `into_the_flame` | Somebody steps into a fire | 16 |
| `out_of_the_flame` | Somebody steps out of a fire | 24 |
| `flames_rise` | Flames rise | 16 |
| `flames_sink` | Flames go out | 16 |
| `fire_whip` | A whip of fire cracks | 24 |
| `flame_waits` | A flame waits | 16 |
| `cold_flame` | A cold flame | 16 |
| `in_the_sleeve` | A sleeve rustles | 16 |
| `hands_change` | Two hands hold the wrong things | 16 |
| `out_of_the_hat` | Something comes out of a sleeve | 16 |
| `seam` | Two places are sewn together | 32 |
| `goes_through` | Somebody walks through a seam | 16 |
| `seam_opens_again` | A seam comes undone | 16 |
| `no_way_out` | Every way leads back | 48 |
| `way_turns` | Somebody comes in where they went out | 16 |
| `skipped` | The middle does not happen | 16 |
| `other_target` | An aim is tied to something else | 24 |
| `idea_lent` | An idea is tied to somebody | 24 |
| `idea_goes` | An idea lets go | 16 |
| `authority_tied` | An authority belongs to a stone | 32 |
| `no_distance` | A blow has already arrived | 32 |
| `star_taken` | Somebody takes the idea of a star | 96 |
| `star_burns` | A star burns | 96 |
| `star_goes_out` | A star goes out | 160 |
| `star_breaks` | A star breaks | 96 |
| `face_learnt` | Somebody remembers a face | 16 |
| `face_changes` | A face runs like wax | 16 |
| `face_falls` | A mask falls | 16 |
| `no_face` | Skin grows over a mouth | 16 |
| `limb_grows` | An arm grows | 16 |
| `wiped` | A face is wiped away | 16 |
| `wiped_away` | Somebody forgets who they are | 24 |
| `face_given` | Somebody gets a face | 16 |
| `mask_put_on` | A mask is put on | 16 |
| `shrinks` | Somebody shrinks | 16 |
| `grows_back` | Somebody grows again | 16 |
| `book_shuts` | A book shuts | 16 |
| `all_spirit` | Somebody is all spirit | 16 |
| `all_body` | Somebody is there again | 16 |
| `place_kneaded` | The land changes its shape | 96 |
| `place_sea` | The sea | 64 |
| `place_sky` | There is no ground | 64 |
| `place_heat` | Noon | 64 |
| `place_stage` | A curtain goes up | 64 |
| `place_library` | Ssh | 64 |
| `shelf_falls` | A bookshelf falls | 24 |
| `place_city` | Five thousand people look | 64 |
| `threads_reached` | Threads tighten | 16 |
| `thread_caught` | A thread is caught | 16 |
| `threads_torn` | Threads tear | 16 |
| `puppet_rises` | A puppet gets up | 24 |
| `puppet_falls` | A puppet falls | 16 |
| `thread_pulled` | Somebody strikes themselves | 16 |
| `knot` | A knot is tied | 16 |
| `thrown` | Somebody is thrown on a thread | 16 |
| `cut_off` | All threads are cut | 16 |
| `order` | Puppets listen | 16 |
| `into_its_eyes` | Somebody looks out of a puppet | 16 |
| `out_of_its_eyes` | Somebody opens their own eyes | 16 |
| `worm_goes_in` | A worm crawls into a puppet | 16 |
| `worm_dies` | A worm dies | 16 |
| `places_change` | Two change places | 16 |
| `bones_rise` | Bones get up | 24 |
| `wood_grabs` | Wood takes hold of somebody | 16 |
| `field_closes` | A meadow closes | 16 |
| `concept_taken` | A storm hangs on threads | 64 |
| `one_word` | One word | 24 |
| `something_wrong` | Something is wrong | 32 |
| `lamp_flickers` | A lamp flickers | 16 |
| `wrong_step` | A step, a little too late | 16 |
| `door_by_itself` | A door that was shut | 16 |
| `worms` | Hundreds of worms | 24 |
| `worm_bites` | A worm bites | 16 |
| `tentacles` | Something that nobody sees takes hold | 24 |
| `you_stand_up` | Somebody stands up out of worms | 16 |
| `unseen` | Somebody is no longer worth a look | 16 |
| `seen_again` | Everybody looks up | 16 |
| `wish_seen` | Somebody wishes for something | 16 |
| `wish_granted` | A wish comes true | 24 |
| `wish_made` | I wish ... | 48 |
| `wish_twists` | A wish twists | 32 |
| `well_again` | Somebody is well again | 16 |
| `unsaid` | It has never been said | 24 |
| `mended` | Broken things come back together | 32 |
| `friends_come` | Friends arrive | 32 |
| `smaller` | Something big gets small | 32 |
| `no_gods` | There are no gods here | 64 |
| `more` | Somebody is more than they are | 32 |
| `city_rises` | A city is built | 128 |
| `miracle` | A miracle | 64 |
| `train` | A steam train | 96 |
| `anchor` | An anchor falls from the sky | 64 |
| `wave` | A great wave | 64 |
| `whale` | A whale falls from the sky | 128 |
| `clear_lightning` | Lightning from a clear sky | 128 |
| `church_bell` | A church bell comes down | 96 |
| `piano` | A grand piano | 64 |
| `weapon_bursts` | A weapon bursts | 32 |
| `curtain` | A curtain falls | 48 |
| `curtain_stops` | Heavy cloth | 16 |
| `curtain_opens` | A curtain opens | 48 |
| `kingdom` | A palace of doors | 64 |
| `kingdom_ends` | The doors shut | 48 |
| `doors_change` | The doors change their places | 32 |
| `door_opens` | A door opens | 16 |
| `door_wet` | The sea is behind the door | 16 |
| `door_low` | The same room again | 16 |
| `door_warm` | Fire is behind the door | 16 |
| `door_glass` | A likeness steps out of the glass | 16 |
| `door_ajar` | It was a moment ago | 16 |
| `door_silent` | Silence | 16 |
| `door_painted` | The door is painted | 16 |
| `door_right` | The right door | 16 |
| `door_breaks` | A door breaks, and everything comes | 32 |
| `yesterday` | Yesterday stands behind somebody | 24 |
| `tomorrow` | Tomorrow stands behind somebody | 24 |
| `called_up` | Somebody comes out of the fog | 24 |
| `called_strong` | Somebody great comes out of the fog | 48 |
| `back_into_the_fog` | Somebody goes back into the fog | 16 |
| `fog` | Gray fog | 48 |
| `cold` | It gets cold | 16 |
| `into_the_fog` | Somebody steps out of history | 16 |
| `out_of_the_fog` | Somebody steps back into history | 16 |
| `left_in_the_fog` | Somebody is left in the fog | 24 |
| `wounds` | Old wounds open | 16 |
| `scene` | The past comes back | 96 |
| `scene_ends` | The past goes | 64 |
| `hall` | Old men agree | 48 |
| `battlefield` | A war that is long over | 64 |
| `silver_city` | Lightning without a sky | 96 |
| `dark_finds` | The dark has found somebody | 16 |
| `weather` | The weather changes | 64 |
| `scene_kept` | A place is remembered | 16 |
| `change` | Somebody stops looking like somebody | 32 |
| `form_4` | Somebody shows what they are | 32 |
| `form_3` | Somebody shows what they are | 48 |
| `form_2` | Somebody shows what they are | 64 |
| `form_1` | Somebody shows what they are | 96 |
| `form_0` | Somebody shows what they are | 128 |
| `form_ends` | Somebody takes their own shape again | 32 |
| `heaps` | Somebody falls into two heaps | 24 |
| `crawls` | Something crawls | 16 |
| `hem` | A hem passes over somebody | 24 |
| `comes_back` | Somebody is not dead after all | 32 |
| `dies` | The coin falls | 48 |
| `world_forgets` | The world forgets something | 16 |
| `telegram` | A telegram | 16 |
<!-- end of sounds -->
