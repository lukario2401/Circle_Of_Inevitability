# The effects of the new Darkness pathway

Everything the new Darkness pathway (`DARKNESS_DESIGN.md`) shows and plays, made before its abilities: for each thing it does there is one ready call with its models, its dust and its sounds. This page says **what to call and at which tick to act**. Nothing here moves, hurts, holds or hides anybody: that is the ability's part.

- **See them in game** (cheats on): `/darknesspathwayfx undertow` for one, `/darknesspathwayfx key5` for a key, `/darknesspathwayfx all`, `/darknesspathwayfx stop`. TAB lists the names; the groups are `tide`, `screen`, `key1` to `key7`, `spirits`, `forms`, `authorities`. Stand in the open with a creature before you.
- **Copy a call from the preview**: every display is one line in `DarknessFxPreview`, and that line shows how it is meant to be called, in which order, and at which tick what follows.
- **Code**: `blasphemy_slate/beyonder_characteristics/darkness_pathway/`. **Single models**: [MODELS.md](MODELS.md). **Tests**: `./gradlew runGameTestServer -PonlyTests=darkness_pathway_*`.
- The older Darkness pathway is now [Servant Of Concealment](../SERVANT_OF_CONCEALMENT.md) and keeps its own effects (`ServantOfConcealmentFx`).

## How to use them

```java
Eyes everybody = Eyes.all(sl), you = Eyes.only(player);

NightFx.crescent(everybody, from, look, 12, night);                    // over by itself
Later.run(sl, NightFx.crescentTicks(far), () -> hit(target));          // the constant or the method says when it is there

String tag = FxPlaces.tag("darkness_hair");                            // what stays needs a tag of its own ...
NightFx.hair(everybody, target, 80, tag);
Later.run(sl, NightFx.HAIR_HOLDS, () -> hold(target));
NightFx.hairLetsGo(everybody, target, tag);                            // broken early: this takes it away and shows how
```

- **`Eyes`** says who sees and hears it: [MODEL_FX.md](../../MODEL_FX.md#eyes-who-sees-it). `FxPlaces` has the chests, hands and spots beside somebody that displays hang on.
- **Constants in capitals** are the tick, counted from the call, at which the picture reaches the point where the ability should strike. Use the constant and not the number, then the two stay together when somebody changes one.
- **`yaw`** is where the front looks, like an entity's. What is to face the player gets `player.getYRot() + 180`.
- **`ticks`** is how long it stays. **`tag`**: give every cast its own. Whatever has a tag has a way to end it early, or `eyes.clear(spot or body, tag)`.
- **`night`** is the hour's number from 0 to 10 as in the design; it makes a crescent wider and fills the moon on the screen.

## The Tide, Calm and Horror (`TideFx`)

| What | Call | When |
|---|---|---|
| The water stands on somebody | `stands(eyes, who, Level.of(tide), ticks, tag)`; `Level` is feet, knees, hands, mouth, eyes. The next level replaces the last one of the same tag | |
| It rises, falls, dries | `rises(eyes, who, tide)`, `falls`, `dries` | |
| How high it stands on the enemy you look at | `gauge(you, enemy, tide)` | again every `GAUGE` 10 |
| It closes over them, they come up | `goesUnder(eyes, who, ticks, tag)`, `comesUp` | `CLOSED` 10 |
| Somebody dies under water and melts; the water runs to the next | `melts(eyes, at, yaw, size)`, `runsOver(eyes, from, to)` | body gone at `MELT_HIDES` 4, over at `MELTS` 22; there after `RUNS_OVER` 12 |
| Wet steps and drops | `footprint`, `drip`, `ripple`, `splash` | |
| Calm, Horror, both | `mood(eyes, who, Mood.HORROR, ticks, tag)`, `moodLook` (no sound), `moodEnds` | |

## Your own screen (`DarknessHud`)

| What | Call |
|---|---|
| The emblem: a moon that fills with crimson and the five points | `emblem(player, night, sequence)`, or with a function that says for each authority how its point shines: `DARK`, `PALE` (held against weaker ones), `HALF`, `FULL`, `HELD` (somebody holds it over you). `hideEmblem` |
| Lines of a poem, full teeth | `verses(player, said, of)`, `teeth(player, full, of)`, and `hideVerses`, `hideTeeth` |
| The water on the screen of whoever sinks | `water(player, tide, fullScreen)`, `under(player, ticks, blackScreen)`, `surfaces`. The two booleans are the server's switches: without them a small sign shows the same |
| Asleep, in a dream, dread, unseeing, the world drained of colour | `eyesFallShut`, `dreams`, `dread`, `unseeing`, `grey`; `noVeils` ends all of them |
| What holds you | `sign(player, Sign, ticks)` |
| Feeling for Danger | `danger(player, hunter, ticks)`: an eye at the edge of the screen it comes from |

## Key 1: Night (`NightFx`)

| Entry | Call | When |
|---|---|---|
| Black Crescent | `crescent`, `crescentHits`; `crescentBack` (Sequence 8), `crescentLed` (5), `crescentRises` (4), `hiddenWound` and `woundsOpen` (2), `crescentsEverywhere` (0) | `crescentTicks(blocks)`, `CRESCENT_RISES` 7 |
| Lights Out | `lightOut`, `lightsOut`, `darkPatch`, `lightWatch`, `lightWatchLooks`, `lightReturns` | `lightDelay(middle, lamp)` + `LIGHT_GONE` 7 |
| Ask the Night | `asksTheNight`, `shows`, `intent` | |
| Black Hair | `hair`, `hairTightens`, `hairPulls`, `hairLetsGo` | `HAIR_HOLDS` 12 |
| Wolf's Jaws | `jaws(eyes, target, jawsSize(target), holds, tag)`, `jawsFeed`, `howl` | `JAWS_SHUT` 13 |
| Night Domain | `domainOpens`, `domainStands`, `domainTurns` (from black to calm water and back), `domainEnds`; in it `surge`, `sinks`, `surfaces`, `swallows` | `DOMAIN_FULL` 20, `SUNK` 12 |
| Sword of Darkness | `swordDrawn`, `swordHeld`, `swordWave`, `swordRing`, `swordMeans(eyes, target, Meaning)` | `SWORD_DRAWN` 20, `WAVE_STARTS` 4, `waveTicks(blocks)` |
| Nightfall | `nightfall`, `nightMoon`, `lampSpark`, `nightEnds` | `NIGHT_FALLS` 34 |
| Eternal Rest | `restComes(eyes, target, part)` while it gathers, `eternalRest`, `restEnds` | `RESTS` 16 |
| Reap | `reapWindup`, `reap`, `reaped`; `scytheHeld` | `REAP_SWINGS` 20 + `REAPS` 5 |
| The Destination of All Things | `destination`, `destinationEats`, `destinationEnds` | `destinationRadius(from, to, ticks, now)` |

## Key 2: Midnight Poems (`PoemsFx`)

| Entry | Call | When |
|---|---|---|
| Any poem | `begins(eyes, who, Poem, everyLine, tag)`, `line(eyes, who, poem, line, radius)` for lines 0 to 3, `stops`; `sings` and `singer` from Sequence 6 | the line reaches somebody after `waveTicks(radius, far)` |
| They resist | `resists` | |
| Tranquilize | `sunSinks`, `trueShape` (last line) | |
| Lullaby | `cradle` | |
| Pacify | `withers(eyes, target, line)`, `limp` | |
| The Threat of Horror | `bloomDies` | |
| Agitate | `agitated`, `soulCrack`, `soulCrackHit` | |
| Elegy | `deadRises`, `deadShade`, `wreath`, `deadTakesTheirPlace` | `DEAD_RISE` 24 |
| Evensong | `evening`, `duskShield(eyes, friend, plates, ticks, tag)`, `growsOld` | |
| Crimson Cry | `cry(eyes, heard, who, targets, wordsAt(sequence))`. `heard` is who hears it: only the targets, for a cry nobody else hears. `cryForAll` (Sequence 0) | word n strikes at `wordHits(n, far)`; `CRY_FOR_ALL` 14 |
| A Single Line | `singleLine`, `breaksOff` | `LINE_SHUTS` 7 |

## Key 3: Dreams (`DreamsFx`)

| Entry | Call | When |
|---|---|---|
| Undertow | `undertow(eyes, spot, radius, dragged)`, `spitsOut` | `SHUTS` 14, `SPITS` 6 |
| Nightmare Limbs | `limbs(eyes, who, Limbs.at(sequence), ticks, tag)`, `limbStrikes(..., limb, target, tag)` for limbs 0 to 3, `limbHolds`, `limbsCarry`, `limbTorn`, `limbsEnd` | `LIMB_HITS` 5 |
| Pull into a Dream | `pulls`, `fallsAsleep`, `wakesUp` | `PULLS` 30 |
| Shape the Dream | `dreamLight` (only for those who see dreams), `shaped`, `dreamPlays`, `dreamBreaks`; `followsOut`, `followerStrikes` (Sequence 4). `Dream` is the list | `FOLLOWER_HITS` 5 |
| Walk in Dreams | `soulLeaves`, `soul`, `soulCord`, `soulReturns`; `notThere` is the price | `SOUL_OUT` 14 |
| Nightmare World | `nightmareWorld`, `worldUnfolds`, with `DarknessHud.grey` | `WORLD_FOLDED` 24 |
| It Was Only a Dream | `onlyADream(eyes, yours)` | `UNDONE` 30 |

## Key 4: Spirits (`SpiritsFx`)

| Entry | Call | When |
|---|---|---|
| The ten spirits | `Spirit` is the list. `spirit(seers, body, Spirit, ticks, tag)` on an entity, `spiritAt` on a spot, `spiritSounds`, `spiritFades` | |
| What each does | `handsHold`, `handsBring`; `mudCarries`, `mudCloses`; `wings`; `shapeshifts`, `shapeshifterFades`; `bansheeDrinks`; `shadowLies`; `wraithIn`; `lampCollected`, `lampsThrown`; `mirrorOpens` | `lampsFly(far)`, `MIRROR_TAKES` 14 |
| Requiem | `requiem`, `atRest`, `requiemBall` (Sequence 4) | `POINT_OUT` 10 |
| Knell | `knell`, `soulStruck`, `knellAnswers`, `soulLightOut` | `KNELL_STRIKES` 8, `KNELL_GOES_ON` 4 |
| Tap, Seal, Break a Tooth | `taps`; `showsTeeth`, `drawsIn`, `sealed`; `breaksTooth` | `TOOTH_ANSWERS` 8, `TOOTH_BURSTS` 9 |
| Wild Hunt | `hunt(eyes, from, yaw, length, wide, riders)`: a `null` among the riders is a nameless one; `riderStrikes` | rider n is `far` blocks on at `huntAt(n, far)` |
| Bloodline | `blood(eyes, who, Blood)` and what that blood does: `bloodOfEvernight`, `bloodCollar`, `bloodBeam`, `bloodBolts`, `bloodName`, `bloodNail`, `bloodRoots`, `bloodHand` | `BOLT_JUMPS` 2, `NAILED` 8 |
| Commander of Spirits | `commander`, `commanded` | `COMMANDED` 40 |
| Call the Spirit Out | `spiritOut`, `spiritSpot`, `spiritReturns` | `SPIRIT_IS_OUT` 20 |

## Key 5: Concealment (`ConcealmentFx`)

| Entry | Call | When |
|---|---|---|
| Dark Mist | `mist`, `mistStands`, `mistLifts`, `mistStrikes` | |
| Cut the Ties | `cutsTies`, and `tie` for each thread that led to you | `TIES_CUT` 9 |
| Cross Out | `draws(eyes, last, now, tag)` while the eyes draw, `crossedOut` for a body or a thing, `crossedTwice` | |
| Erase | `erase`, `erasedRest` (only you still see an outline), `erasedBack` | `ERASED` 20, first stroke `DRAWN` 2 |
| Erase a Part | `Part.at(height, aside)` says what is aimed at, `erasePart`; `eraseShot`, `eraseGround`, `groundBack` | |
| Hide a Block | `hiddenBlocks(friends, blocks, ticks, tag)` | |
| Unwritten | `unwrittenWaits` (only you), `unwritten` | `CROSSED` 9 |
| Reveal | `reveal`, `isRevealed`; `scene` for what happened here, `characteristic` | `revealed(radius, far)`, `CHARACTERISTIC_OUT` 30 |
| Concealed World | `worldOpens`, `monastery`, `intoTheWell`, `worldEnds`; `builds(eyes, Building, ...)` for one house | `WORLD_TAKES` 26 |
| Symbols of Concealment and Terror | `symbols`, `symbolsStand`, `symbolsGather` | `ARE_SIGNS` 14 |
| Tenebrous Heaven | `heavenTakes`, `heavenPalace`, `heavenThrone`, `heavenGate`, `heavenSeal` | `GATE_OPEN` 14 |

## Key 6: Misfortune (`MisfortuneFx`)

| Entry | Call | When |
|---|---|---|
| Curse of Misfortune | `star`, `starCatches` | |
| Let It Happen | `happens`; `closesHand` and `starFalls` alone, `mishap` | `STAR_STRIKES` 11 |
| Ill-Fated Ground | `illGround`, `illGroundStands`, `goesWrong(eyes, what, way, Wrong)` | |
| Black Charge | `trembles`, `charge`, `riddenDown` | `CHARGES` 10 + `chargeTicks(blocks)` |
| Your Misfortune Is Me | `becomesMisfortune`, `stepsOut` | `ARE_GONE` 12, `STEPS_OUT_HITS` 10 |
| A Nation's Misfortune | `nation`, `withered`, `nationEnds`; the disasters `flood`, `quake`, `drought`, `winterWind` and `freezes`, `stormCloud` and `bolt`. `Disaster` is the list | flood: `FLOOD_SPEED` blocks a tick; `QUAKE_OPEN` 9 |
| Catastrophe | `addsUp`, then `Catastrophe.of(misfortune)`: `quake`, `maw`, `blackFlood`, `fallingMoon(eyes, at, seenFrom, radius)` | `ADDED_UP` 40, `MAW_SHUTS` 14, `floodAt(ticks)`, `MOON_STRIKES` 70 |

## Key 7: Horror (`HorrorFx`)

| Entry | Call | When |
|---|---|---|
| Horror Aura | `auraOpens`, `aura`, `auraTouches` | |
| The Look | `look`; `lookOpens` and `lookAt` for many | `LOOKS` 6 |
| Your Deepest Fear | `Fear` is the list. `fearComes`, `fearStrikes(eyes, fearSpot(target, fear), target, fear, tag)` (the one that stands there strikes), `seenThrough`, `fearGoes` | `FEAR_STANDS` 14, `FEAR_STRIKES` 6 |
| Something in the Dark | `unseenStep`, `unseenEyes`, `unseenTouch`, `carriesOff` | `CARRIED` 13 |
| Dead of Fright | `heartStops`, `diesOfFright` | `HEART_STOPS` 20 |
| The Night Looks Back | `skyLooks`, `gaze`, `keepsStill`, `atTheEdge` | `EYE_OPEN` 22 |

## Forms, authorities, passives (`FormsFx`)

| What | Call | When |
|---|---|---|
| Mythical Form | `form(eyes, who, sequence, ticks, tag)`, `formEnds`; `formLook` for images and mobs, `formHowls`, `giantSwings`, `eyesOpen`, `greyGround`. A wolf runs when its wearer runs, a giant strides (`Gait`). The body's size and `hidesBody()` are `status/GiantForm` | `CHANGES` 11, `height(sequence)`, `GIANT_SWINGS` 7 |
| The way up to Sequence 0; coming back from death | `ascension`; `returns` | `ASCENDED` 110, `RETURNED` 34 |
| An authority: its sign, its Permission, somebody is refused | `sign`, `permission`, `refused` | |
| The emblem in the world, the night grows deeper | `emblem`, `nightRises` | |
| Feeling for Danger from Sequence 6, a prayer | `danger`, `prayer` | |

`Authority` has the five authorities: `id`, `title`, `rgb`, the key they belong to, when they open and from which Sequence they are held (`heldAt`, `heldInFullAt`), the name of their config entry (`configName`) and `sound(...)`.

## Icons

`textures/gui/ability_menus/darkness_pathway/<name>.png`, 32 x 32. An entry's icon is its name in small letters with `_` (`wolfs_jaws`, `a_nations_misfortune`). Whatever comes from a list has the id of the list, some behind a prefix:

| For | Icon |
|---|---|
| Poems, dreams, spirits, disasters, catastrophes | `<id>` (`lullaby`, `the_fall`, `mud_spirit`, `drought`, `the_falling_moon`) |
| Bloods, fears, parts to erase, the two waters of a Domain | `blood_<id>`, `fear_<id>`, `erase_the_<id>`, `domain_<id>` |
| Passives, Permissions | `passive_<name>`, `permission_<authority>` |

`textures/gui/darkness_pathway/` has what stands on the screen: `moon_0` to `moon_10`, `tide_0` to `tide_10`, `point_<authority>_<dark, pale, half, full, held>`, `water_1` to `water_10`, the veils and the small signs. The Pathway's own icon is `pathway_icons/darkness_pathway.png`.

## Adding one more

| New | What to do |
|---|---|
| An icon | A function named after it in `tools/model_gen/darkness_pathway/icons.py`, then run `python3 tools/model_gen/darkness_pathway/icons.py` |
| A sound | A function and its line in `SOUNDS` in `sounds.py`, its name in `ModSounds.DARKNESS_PATHWAY`, then run the line below. Play it with `DarknessSounds.play(eyes, at, "name", 1f, 1f)`, and write the name there as it is: the test reads it |
| A spirit | A model `spirit_<id>` in `spirits.py`, an icon `<id>`, one line in `SpiritsFx.Spirit`, a method for what it does and its case in `DarknessFxPreview` |
| A fear | A model `fear_<id>` in `horror.py`, an icon `fear_<id>`, one line in `HorrorFx.Fear` |
| A dream | A model `dream_<id>` in `dreams.py`, an icon `<id>`, one line in `DreamsFx.Dream` with its sound |
| A poem | A model `poem_<id>` in `poems.py`, an icon `<id>`, one line in `PoemsFx.Poem`, and what its lines do in `DarknessFxPreview` |
| A blood, a disaster, a building | Its model, an icon, one line in `SpiritsFx.Blood`, `MisfortuneFx.Disaster` or `ConcealmentFx.Building` |
| A display | A method in the class of its key and one line in `DarknessFxPreview` |

The game tests notice a line without its icon, its model or its sound.

```
python3 tools/model_gen/darkness_pathway/generate.py src/main/resources/assets/circle_of_inevitability --list docs/pathways/darkness_pathway/MODELS.md
python3 tools/model_gen/darkness_pathway/sounds.py src/main/resources/assets/circle_of_inevitability --only my_sound --list docs/pathways/darkness_pathway/EFFECTS.md
```

## Sounds

`sounds/darkness_pathway/`, 170 of them in 195 files, all synthesised by `sounds.py` with the instruments of `tools/model_gen/sound_kit.py` (any Pathway can use them). Each authority has a voice of its own, and what comes from under the water sounds as if heard through it.

<!-- sounds -->
| Sound | Its subtitle | Blocks it carries |
|---|---|---|
| `a_darkness` | The world gets duller | 16 |
| `a_spirit` | Somebody hums | 16 |
| `a_concealment` | Rubber on paper | 16 |
| `a_misfortune` | A thread snaps | 16 |
| `a_horror` | Breathing behind you | 16 |
| `tide_rises` | Black water rises | 16 |
| `goes_under` | Somebody goes under | 24 |
| `melts` | Somebody becomes water | 16 |
| `wakes` | Somebody comes up for air | 16 |
| `calm` | It gets calm | 16 |
| `horror` | Somebody is in horror | 16 |
| `crescent` | Air closes | 16 |
| `crescent_hit` | A black crescent cuts | 16 |
| `crescent_back` | Something comes back | 16 |
| `wound_opens` | A hidden wound opens | 16 |
| `lights_out` | A light goes out | 24 |
| `light_returns` | A light burns again | 16 |
| `ask_the_night` | The night answers | 16 |
| `hair_grows` | Hair grows out of the dark | 24 |
| `hair_holds` | Hair tightens | 16 |
| `jaws_open` | Something growls below | 16 |
| `jaws_shut` | Jaws shut | 32 |
| `jaws_eat` | Something eats | 16 |
| `wolf_howl` | A wolf howls | 96 |
| `domain_opens` | Darkness surges out | 64 |
| `domain_turns` | The water turns over | 16 |
| `domain_ends` | The darkness flows off | 32 |
| `sword_drawn` | A sword is drawn out of the dark | 64 |
| `sword_wave` | A wave of darkness | 64 |
| `sword_ring` | Darkness runs in every direction | 96 |
| `despair` | Everything good ends | 16 |
| `nightfall` | Night falls | 16 |
| `night_ends` | Day again | 16 |
| `eternal_rest` | Somebody lies down to rest | 32 |
| `reap_windup` | The stars go out | 64 |
| `reap` | The night reaps | 128 |
| `destination` | Everything ends here | 96 |
| `destination_ends` | Your own heart | 32 |
| `word` | A crimson word | 32 |
| `word_hit` | A word cuts | 16 |
| `cry_for_all` | The last word | 96 |
| `verse` | Somebody recites | 32 |
| `last_line` | The last line of a poem | 32 |
| `single_line` | One line | 24 |
| `breaks_off` | Something breaks off | 16 |
| `resists` | Somebody resists | 16 |
| `true_shape` | A true shape shines through | 16 |
| `goes_limp` | Somebody gives up | 16 |
| `soul_cracks` | A crack in a soul | 16 |
| `quarrel` | They turn on each other | 16 |
| `elegy` | An elegy | 64 |
| `dead_rise` | The dead rise | 16 |
| `evensong` | An evensong | 64 |
| `dusk_shield` | Dusk shields somebody | 16 |
| `grows_old` | Iron grows old | 16 |
| `undertow` | The water pulls | 32 |
| `undertow_shuts` | The water closes | 48 |
| `limbs_grow` | Limbs grow out of a back | 16 |
| `limb_strikes` | A limb strikes | 16 |
| `limb_tears` | A limb is torn off | 16 |
| `falls_asleep` | Somebody falls asleep | 16 |
| `dream_begins` | A dream begins | 16 |
| `dream_shaped` | A dream changes | 16 |
| `chased` | Something runs after somebody | 16 |
| `falling` | Somebody falls | 16 |
| `confesses` | Somebody talks in their sleep | 16 |
| `home` | A music box | 16 |
| `old_friend` | Somebody dreams of a friend | 16 |
| `sleepwalks` | Somebody walks in their sleep | 16 |
| `own_death` | Somebody dreams that they die | 16 |
| `no_morning` | No morning comes | 16 |
| `soul_leaves` | A soul leaves its body | 16 |
| `soul_returns` | A soul returns | 16 |
| `nightmare_world` | The world is a dream | 16 |
| `world_unfolds` | Everybody wakes up | 16 |
| `only_a_dream` | It was only a dream | 48 |
| `requiem` | Somebody hums a requiem | 24 |
| `point_goes_out` | A point of light goes out | 32 |
| `knell` | A bell tolls | 48 |
| `knell_answers` | The bell goes on | 16 |
| `spirit_sealed` | A spirit goes into a tooth | 16 |
| `tooth_taps` | A finger taps a tooth | 16 |
| `tooth_breaks` | A tooth breaks | 32 |
| `spirit_fades` | A spirit fades | 16 |
| `hunt` | The Wild Hunt rides | 64 |
| `rider` | A rider strikes | 16 |
| `severed_hands` | Two hands take hold | 16 |
| `mud_spirit` | Mud swallows somebody | 16 |
| `feather_spirit` | Feathers | 16 |
| `shapeshifting_spirit` | Something takes a shape | 16 |
| `terror_banshee` | A banshee cries | 32 |
| `shadow` | A shadow lies down | 16 |
| `wraith` | A wraith goes into somebody | 16 |
| `lamplighter` | A lamplighter hums | 16 |
| `lamps_thrown` | Lights burst | 24 |
| `evil_spirit` | An evil spirit laughs | 16 |
| `intangible_spirit` | Glass opens | 16 |
| `blood` | Blood remembers | 16 |
| `blood_beam` | Clean light | 32 |
| `blood_bolt` | Lightning | 32 |
| `blood_roots` | Roots grow | 16 |
| `commander` | Spirits open their eyes | 64 |
| `spirit_out` | A spirit is called out | 24 |
| `mist` | Mist closes | 16 |
| `mist_strikes` | A blow out of the mist | 16 |
| `ties_cut` | Ties are cut | 16 |
| `pencil_line` | A pencil draws | 16 |
| `crossed_out` | Something is crossed out | 24 |
| `erased` | Somebody is rubbed out | 16 |
| `erased_back` | Somebody is drawn again | 16 |
| `part_erased` | Rubbed out | 16 |
| `ground_gone` | The ground is gone | 16 |
| `unwritten` | It never happened | 24 |
| `reveal` | Something hidden comes out | 32 |
| `characteristic` | A characteristic is drawn out | 16 |
| `scene` | What happened here | 16 |
| `world_opens` | A gate in another world | 32 |
| `world_ends` | A world is rubbed out | 16 |
| `well` | Somebody jumps into the moon | 16 |
| `symbols` | Hundreds of signs whisper | 48 |
| `heaven` | A place leaves the world | 16 |
| `curse` | A black star appears | 16 |
| `hand_closes` | A hand closes | 16 |
| `star_falls` | A black star falls | 24 |
| `goes_wrong` | Something goes wrong | 16 |
| `ill_ground` | A place turns bad | 32 |
| `charge_rumble` | The ground trembles | 48 |
| `charge` | A black horse charges | 64 |
| `ridden_down` | Somebody is ridden down | 16 |
| `becomes_misfortune` | Somebody becomes bad luck | 32 |
| `steps_out` | Something steps out of the dark | 24 |
| `nation` | A land declines | 16 |
| `flood` | Water comes | 64 |
| `quake` | The ground breaks open | 64 |
| `drought` | The land dries out | 32 |
| `winter` | A long winter | 32 |
| `storm` | Thunder | 96 |
| `bolt` | Lightning strikes | 96 |
| `catastrophe` | A catastrophe begins | 16 |
| `maw` | The ground swallows somebody | 64 |
| `black_flood` | A black flood | 128 |
| `moon_falls` | The moon falls | 16 |
| `moon_strikes` | The moon strikes | 16 |
| `aura` | Breathing | 16 |
| `look` | Somebody looks | 24 |
| `fear_comes` | A fear steps out of the dark | 24 |
| `fear_strikes` | A fear strikes | 24 |
| `seen_through` | It was nothing | 16 |
| `unseen_step` | A step | 16 |
| `unseen_touch` | Something touches somebody | 16 |
| `carried_off` | Something carries somebody off | 24 |
| `heart_stops` | A heart stops | 16 |
| `sky_opens` | The sky opens an eye | 16 |
| `gaze` | It has seen somebody | 32 |
| `sky_shuts` | The eye shuts | 16 |
| `change` | Black water closes over somebody | 32 |
| `form_4` | Somebody shows what they are | 32 |
| `form_3` | Somebody shows what they are | 48 |
| `form_2` | Somebody shows what they are | 64 |
| `form_1` | Somebody shows what they are | 96 |
| `form_0` | Somebody shows what they are | 128 |
| `form_ends` | Somebody takes their own shape again | 32 |
| `paws` | Paws | 16 |
| `heavy_step` | Heavy steps | 32 |
| `ascension` | The moon goes under | 16 |
| `returns` | Somebody comes back out of the dark | 16 |
| `danger` | Danger | 16 |
| `prayer` | Somebody prays | 16 |
| `permission` | An authority is held | 32 |
| `refused` | The night refuses | 16 |
<!-- end of sounds -->
