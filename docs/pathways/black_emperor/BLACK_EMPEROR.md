# Black Emperor

Everybody keeps to the rules, and you are the only one who has read them. Code: `blasphemy_slate/beyonder_characteristics/black_emperor/`. Models: [MODELS.md](MODELS.md). It is not the [Duke Of Entropy](../DUKE_OF_ENTROPY.md), which is the old pathway of this name.

Play it: `/beyonder pathway @s "Black Emperor"`, `/beyonder sequence @s 3` (Sequence 3 has every ability built so far). Sneak + a key opens the wheel, the key alone repeats the pick. Keys 4, 5 and 6 have more than six abilities, so they are lists. There are no cooldowns.

## Built

| What | Where |
|---|---|
| Disorder, 0 to 20, on anybody | `DisorderMeter` |
| Entropy, 0 to 100 | `EntropyMeter` |
| Misfires (17) and the loopholes they leave | `Misfires`, `Loopholes` |
| On guard: the same trick works on the same one again 10 seconds after it ended (players 15) | `OnGuard` |
| Key 1, Lawyer (9): Cross-Examine 30, Objection! 45, Precedent 45, After You 75, Reasonable Doubt 30 | `Lawyer`, `Timing`, `Turns` |
| Key 2, Barbarian (8): Head-On 50, Thrown Out 60, Break It Down 60, Contempt 70, Trial by Combat 90 | `Barbarian`, `Trial` |
| Key 3, Briber (7): Weaken 150, Charm 200, Arrogance 200, Connection 150, One Hand Washes the Other 250, Everyone Has a Price 300 | `Briber`, `Bribes`, `Wishes` |
| Key 4, Distortion (6): Turn It Aside 700, Distort 800, Twist Its Words 800, Open and Shut 900, Pass It On 700, Fifty-Fifty 3500 (from 5), Straight Ahead 20000 (from 3) | `Baron`, `Distortions`, `TwistedWords`, `Doors` |
| Key 5, Disorder and Majesty (5): Out of Order 2500, General Disorder 4500, A Few Steps 2000, Wrong Address 3000, Lesson 3000, Majesty 3500, Bring the House Down 10000 (from 4), Frenzy (from 3) | `Mentor`, `Burdens`, `Standing` |
| Frenzy opens its own list, 24000 each: Frenzy, Riot, Frenzied Blood, Frenzied Things, Frenzied Sky, Burn Out, Spill | `Frenzy` |
| Key 6, Exploit and Rank (4): Exploit 8000, Magnify 7000, Bestow 9000, Demarcate 13000, Mythical Form 12000, Have a Seat 20000 (from 3), Stature 22000 (from 3) | `Exploits`, `Magnify`, `Moods`, `OldLaws`, `Forms`, `Rank` |
| Passives of 9 to 3 | `BlackEmperorPassives`, `Strata`, `Demigod` |
| The ten loopholes in the world's law, of 9 to 0 | `WorldLaw`, `WorldLoopholes` |

Not built yet: key 7, the passives of 2 to 0, the Mythical Forms from 2 on (until then they keep the one of Sequence 3), sounds of its own, hand-made mobs (Beyonder mobs get simple versions of its abilities by themselves), the `/beyonder` guide. The crown (the Black Emperor Uniqueness) lends the Duke Of Entropy until the rest exists: `item/artifacts/BlackEmperor.LENT`.

## The numbers

**Disorder.** A seed gives 1 every 3 seconds for 15 seconds, and a new seed only starts the time again. Whoever stands above you gets 15% less for each Sequence. It falls by 1 every 5 seconds after 10 seconds alone, a cleanse takes 5. At 20 a creature is destroyed, a player loses half of their health and a boss a quarter, and the meter stands at 10 again.

| Disorder | A misfire every | What can go wrong |
|---|---|---|
| 1 to 4 | 10 s | A blow, a shot or a cast comes to nothing or too late; a creature loses you or walks off; a player's walking keys turn, or their hotbar jumps |
| 5 to 9 | 6 s | It strikes itself or its neighbour, a shot goes wide, a weapon slips, a player casts another ability of the same wheel |
| 10 to 14 | 4 s | A creature's ability strikes its own side, healing goes to you or hurts, a teleport ends somewhere else |
| 15 to 19 | 2 s | All of it, and two can wait at once |

On top of that every single thing somebody does fails with a chance of 4% a point. Half of the timed misfires happen at once, the others wait for the next blow, shot or cast.

**Your own meter** gets 1 for every ability you use. Each point: 2% less damage taken and 2% lower costs (40% at most), 4% faster recovery (80%), and yours and theirs together add 1% damage each (40%). From 10 on sealed artifacts lose their bad side effects. You misfire as well, half as often from Sequence 6, a quarter from 4, never from 2.

**Loopholes** stay 15 seconds, 3 at most. Your next blow or ability uses one: 40% more damage, and armour counts half (from Sequence 6 not at all, and no shield helps). While sneaking it uses all of them.

**Entropy** rises by 1 a second from 10 Disorder on, by 2 from 15. From 25 gear wears five times as fast, from 50 healing does half and what they built falls apart, from 75 a quarter of their health is gone and their side catches Disorder, at 100 they are destroyed. A cleanse takes 20. Your own meter never becomes Entropy.

**Gifts** come from your other hand. Worth nothing 8 seconds, worth something (a loaf, an ingot, an emerald) 15, precious (a diamond) or exactly what they would like 30. Players a third, bosses half. Worth is `ItemWorth.perItem`: from 3 something, from 15 precious.

**Distort** lasts 4 seconds (players 2, bosses 1.5), and their Disorder when it begins decides how:

| Disorder | What becomes of all they do |
|---|---|
| 0 to 4 | It fails. A creature that walks goes where you look |
| 5 to 9 | It strikes the neighbour, or themselves. A shot comes down on whoever let it fly, a creeper bursts inwards |
| 10 to 14 | Something else comes out: an ability at their own side, a blow half as strong again. Their healing is yours |
| 15 to 19 | They turn on themselves, also with a teleport or by running away |

Key 4 costs a third less on somebody you have bought.

**Open and Shut.** A closed door opens for 5 seconds, and so do an enemy's wall, dome or cage. An open door shuts, and the room behind it (16 blocks at most each way) is sealed for a minute for everyone but you: no way in or out, no teleport, no block of it breaks, nothing strikes through, and nobody outside hears it. From Sequence 4 a wall 7 wide and 4 high in thin air when no door is in sight, at Sequence 1 while sneaking 32 blocks around are cut off.

**Weight** (`Standing.weight`) is 1 for each Sequence you are above them and 1 for each 5 of your own Disorder, 4 at most. Majesty holds 0.75 seconds a point (players half, bosses a quarter), and everybody does 5% less to you for each point. From 3 points on nobody strikes you first; whoever you struck within the last minute may.

**Frenzy** lasts 20 seconds and reaches 32 blocks. Every enemy's meter misfires at once, one misfire for each 4 points, and again every 5 seconds. Every ability in reach rolls the die:

| Chance | Yours | Theirs |
|---|---|---|
| 20% | Twice the damage | Flowers |
| 15% | A second enemy is struck too | Doves |
| 15% | It costs nothing | It comes 3 seconds late |
| 15% | It gives 2 Disorder | It strikes its own side |
| 10% | Half of the damage heals you | It heals whom it hits |
| 10% | It happens again a second later | Fireworks |
| 10% | Lightning strikes as well | Twice the damage |
| 5% | Doves: it does nothing, and every enemy looks up for a second | A bucket of cold water |

**Passives.** 6: two more hearts, a bare hand does 6 more and throws them, Corrosion (whoever stays within 10 blocks for 5 seconds is greedy: bribes hold twice as long, and creatures fight over what lies on the ground). 5: doors open by themselves, a full block up without a jump, fields are not trampled.

**Exploit** works within 24 blocks on whoever you look at (an enemy before a friend), or on yourself if there is nobody. The key alone takes what helps most, a pick in the wheel opens the list of everything there is. The same thing on the same one works again after 20 seconds. What is stretched lasts three times as long (enemy players a third of that extra), and what is yours to give an enemy lasts a third on players and half on bosses. Every state, with the order the key takes them in, is one `add(...)` in `Exploits`.

**Magnify** waits 8 seconds for one deed of yours, never the same one twice in a row, one every 5 seconds: a blow (three times, through a loophole an execution below 25% health, players 15%, bosses 5%), a grab at the air with an empty hand (48 blocks), a jump (32 blocks, 40 damage), a swing at nothing with something in the hand (a hurricane), a gift (a quake of 40 that buys everybody in it), a word of key 1 (twice as far and long, and for all who hear it), a shot (40, through three), a raised shield (everybody within 6 blocks behind you, 5 seconds), a meal or potion (five times), a sealed artifact (twice the power, twice the cooldown).

**Bestow**: 10 seconds, players 4, bosses 3. Pick it in the wheel to choose Money, Impatience, Despair or Sloth, and the key grants it.

**Demarcate**: 24 blocks for a minute. 2 laws at Sequence 4, 3 at 3, 4 at 2, 6 at 1, 9 at 0. Picked in the wheel it asks which, and the key alone draws the border again with the last choice.

**Mythical Form**: at 4 it is 3 blocks tall for 30 seconds and keeps the player's own head, at 3 it is 5 blocks tall for 45 seconds. 40% less damage taken, every plain blow lands again 3 ticks later. The larger one holds up to two of those it strikes for 4 seconds (players 1.5, no bosses). Using it again ends it.

**Strata** is about abilities, not plain blows. Whoever is of Sequence 5 or weaker, or three below you, does not reach you. From two below a quarter gets through, from one below 60%, and each point of your own Disorder takes off 2% of that. Yours are untouched by an equal's.

**Not Quite Fatal** comes once in 60 seconds, before a Totem is spent. The order for one killing blow: Not Quite Fatal, a Totem in the hand, a Totem in any pocket (from 3).

**Above it all**: hold jump, and at the top of the jump you stay in the air for 25 spirituality a tick. Not in an enemy's border where what goes up must come down.

**Prayers** (3): whoever prays to The Anarchy within 256 blocks can be answered for 5000. They are cleansed and healed, and their next death is not quite fatal. You get up to 5 of their levels.

**Loopholes in the world's law**, each with its own switch `blackEmperorLoophole...` in the config:

| Seq | Loophole | Switch |
|---|---|---|
| 9 | An anvil never refuses, 30 levels at most | `TooExpensive` |
| 8 | A fist mines like iron, from 5 like diamond | `RightTool` |
| 7 | A sold-out trade is open once more, an emerald dearer each time | `SoldOut` |
| 6 | Enchantments on your anvil do not exclude each other | `Exclusive` |
| 5 | Sleep at any time, next to monsters, and in the Nether and the End | `Bedtime` |
| 4 | No damage from falls | `Falling` |
| 3 | A Totem works from any pocket | `TotemInHand` |
| 2 | You keep your things and half of your levels | `DeathTakes` |
| 1 | Out at the bottom, in at the top. No fire, drowning, cold or hunger | `Elements` |
| 0 | No enemy's zone or enclosure holds for you. Between two of Sequence 0 a coin decides | `ForEveryone` |

The anvil, the bed and keeping one's things are mixins (`client/mixin/BlackEmperor*Mixin`), because the game asks nobody there. The switches count on a server for everybody. For the anvil and the fist a client should have the same setting, or it shows a price or a crack that the server does not agree with.

`blackEmperorTwistedChat = false` leaves players' chat alone (Twist Its Words turns a few words into their opposite for 30 seconds). `blackEmperorScreenTricks = false` in the config turns off the turned keys, the jumping hotbar and the false health bar: on a server for everybody, on a client for yourself.

## Add your own

| To add | Do this |
|---|---|
| An ability | A method that returns `AbilityWheel.Result`, an `.entry(...)` with a `.description(...)` in `BlackEmperorPathway`, a drawing function in `tools/model_gen/black_emperor_icons.py` |
| A misfire | `Misfires.add("sneezes", "You sneeze.").from(5).on(On.BLOW).does(m -> ...)` |
| A stage of Entropy | `EntropyMeter.stage(60, (who, by, sl) -> ...)` |
| A bribe | One `new Kind(...)` in `Bribes.KINDS` and an icon with its id. It is in the wheel and in Everyone Has a Price by itself |
| A way to distort | `Distortions.add("sleepwalk", 12).now(d -> ...).on(Misfires.On.BLOW, (d, m) -> true)`: the way with the highest number they reach counts |
| A pair of twisted words | `TwistedWords.add("north", "south")` |
| Something Wrong Address can send on | `Burdens.add("my curse", MyCurse::isOn, (from, to, you) -> ...)` |
| A use of Frenzy | One `new Use(...)` in `Frenzy.USES` and an icon with its id |
| A side of the die | `Frenzy.side("sneeze", 10, 0, yours -> yours.times = 3, theirs -> theirs.lost = true)`: its weight, the frame of the die that comes up, and what it does |
| Something to exploit | `Exploits.add("wet", "Wet").when((one, sl) -> one.isInWater()).onFriend(30, "Dry at once", x -> ...).onEnemy(40, "It cannot get out", x -> ...)`: the number is how early the key alone takes it |
| A state of mind | `Moods.add("joy", "Joy", "It dances.").begins(m -> ...).every(m -> ...).ends(m -> ...)`, an icon `bestow_joy`, and a model `mask_joy` if you like |
| An old law | `OldLaws.add("sleep", "Who sleeps does not sin", "Your enemies fall asleep.").every((border, sl) -> ...)`, an icon and a model `law_sleep`. For a law about blows ask `OldLaws.yours(you, LAW)` or `OldLaws.over(enemy, LAW)` in `BlackEmperorEvents` |
| A deed Magnify knows | `if (Magnify.take(player, "a song")) ...` where the deed happens |
| A Mythical Form | One `new Shape(...)` in `Forms.shapeFor`: model, size, reach, time, whose head, how many it holds |
| A loophole in the world's law | One constant in `WorldLaw` (its switch in the config comes by itself), then `WorldLoopholes.finds(player, WorldLaw.X)` where the game asks |
| A wish | `Wishes.add("a goat horn", stack -> stack.is(Items.GOAT_HORN), "othermod:troll")` |
| Something that gives Disorder | `DisorderMeter.seed(player, target)` or `DisorderMeter.add(player, target, 2)` |
| A trick that must not work twice in a row | `OnGuard.against(target, "my_trick")` before, `OnGuard.fooled(target, "my_trick", ticks)` after |

Tests: `./gradlew runGameTestServer -PonlyTests=black_emperor_pathway_*`.
