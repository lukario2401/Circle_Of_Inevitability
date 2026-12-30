# Darkness

The Night is yours, the Tide is theirs. Every hit, every poem and every fear lets black water rise on your enemies, and it takes something away with every step: the feet, the knees, the hands, the voice, and at last the eyes. Whoever is under dreams, and the dream is yours.

Code: `blasphemy_slate/beyonder_characteristics/darkness_pathway/`. Looks and sounds: [EFFECTS.md](EFFECTS.md), models: [MODELS.md](MODELS.md). It is not the [Servant Of Concealment](../SERVANT_OF_CONCEALMENT.md), which is the old pathway of this name.

Play it: `/beyonder pathway @s "Darkness"`, `/beyonder sequence @s 0`. Sneak + a key opens the list, the key alone repeats the pick. In game `/beyonder` has a page for it (`DarknessGuide`). There are no cooldowns; between two casts of a held key are 8 ticks.

**Built:** keys 1 to 3 with every entry down to Sequence 0, the Night, the Tide, Calm and Horror, the passives of Sequences 9 and 8 and what they grow into, and the creatures for these keys. **To come:** keys 4 to 7 (spirits, concealment, misfortune, horror), the Permissions, potions, rituals and acting, the other passives, the Mythical Form. The three keys that are there do not wait for them.

## Built

| What | Where |
|---|---|
| How deep the Night is for you | `Night` |
| The water on them, step by step | `Tide` |
| Calm and Horror | `Moods` |
| Who sleeps, why, what wakes them and what happens then | `Sleepers` |
| Every step and every number per Sequence | `DarknessGrowth` (on `menu/GrowthList`) |
| The three keys, prices, damage and holds | `DarknessPathway` |
| Key 1, Night (9) | `BlackCrescent`, `Lamps` (on `combat/LightsOut`), `AskTheNight`, `BlackHair`, `WolfsJaws`, `NightDomain`, `DemonicWolf`, `SwordOfDarkness`, `Endings` (Nightfall, Eternal Rest, Reap, the Destination) |
| Key 2, Midnight Poems (8) | `CrimsonCry`, `SingleLine`, `Poems` |
| Key 3, Dreams (7) | `Undertow`, `NightmareLimbs`, `Dreaming`, `DreamShapes`, `DreamWalk` (on `combat/Elsewhere`), `NightmareWorld`, `OnlyADream` |
| By itself | `DarknessPassives` |
| What you chose last, and whom you have met | `Kept` (saved with the player) |
| Beyonder mobs | `DarknessMobs` |
| The page in the guide | `DarknessGuide` |
| Every event it listens to | `DarknessEvents` |

## The Night

From 0 to 10, shown by the moon over your hearts. Each level: 4% more damage, 10% faster spirituality, 2% cheaper abilities, 2% less damage taken.

| Sequence | What fills it |
|---|---|
| 9 to 5 | The hour: 1 at dusk, one more about every 25 seconds, 10 from midnight to the first light. By day only where no daylight reaches, up to 4 and a little more with each Sequence, less beside a lamp. 5 in the Nether and the End |
| 4 to 1 | The darkness where you stand, at any hour: 10 where it is pitch dark, 0 in full light. In the midday sun you are a fifth weaker |
| 0 | Always 10. You are the night |

A place where it is always 10: `Night.deepAt(level, spot, radius, ticks, whose)`.

## The Tide

| Tide | What it takes | How |
|---|---|---|
| 2 | The feet | No jumping and no flying |
| 4 | The knees | A third slower |
| 6 | The hands | A quarter weaker, and no shield. Creatures walk to the nearest light |
| 8 | The mouth | No voice and no ability |
| 10 | The eyes | Under: asleep for 8 seconds, players and bosses 4. A strong blow wakes them |

Light of 14, fire and the sun take 1 a second, light of 8 or a torch in the hand half of one. In the dark a quarter runs off each second, but not in the 10 seconds after you touched them. Bosses and players get half. Machines and what does not sleep sink to the mouth and no deeper. A bucket of milk helps nobody: a lamp does.

**Calm**: creatures do not attack, players and bosses strike 30% weaker, and the water rises while they rest. A blow ends it. **Horror**: creatures run away, players and bosses strike a fifth slower, and the water rises whenever they strike, cast, jump or run. 3 seconds of standing still end it. A new one takes the place of the old one; only the Sword and Darkness herself give both.

## Key 1: Night

| Ability | From | Price | What it does |
|---|---|---|---|
| **Black Crescent** | 9 | see below | A thin black moon flies out of your hand without a sound and goes through everybody in its way. The deeper the night, the wider it is. Each hit gives 1 Tide. Whoever has not noticed you takes double. |
| **Lights Out** | 9 | 30 | Look at a light within 24 blocks. It goes out, and so does everything that shines within 3 blocks of it. Every enemy within 4 blocks gets 1 Tide. After 60 seconds the light burns again by itself. |
| **Ask the Night** | 9 | 40 | For 8 seconds you see everybody who stands in the dark within 24 blocks, through walls too. Whoever is hunting you glows crimson. |
| **Black Hair** | 4 | 5 000 | Thousands of black hairs grow out of the dark around the enemy you look at, up to 24 blocks away, and hold it for 3 seconds. It is Calm, takes damage every second and gets 1 Tide every half second. Aimed at a block, they pull you there instead. |
| **Wolf's Jaws** | 4 | see below | The dark under an enemy opens, and the jaws of the demonic wolf come up and shut, up to 32 blocks away. Everybody within 2 blocks is bitten too. The one you looked at hangs between the teeth for one second. What dies in them feeds you. |
| **Night Domain** | 4 | 9 000 | Pure darkness fills 12 blocks around that spot for 30 seconds. Calm water guards you and your friends, black water drowns your enemies. While it stands, the key turns it over. In it your Night is 10 and no light burns. |
| **Demonic Wolf** | 4 | 12 000 | You let go of your human shape: a black wolf with eight legs, for 40 seconds. You run half as fast again, climb everything and take 25% less damage. Every bite is a small Wolf's Jaws, once every 2 seconds. It makes you a little mad, and you are weak for 20 seconds afterwards. |
| **Sword of Darkness** | 3 | 22 000 | A bone sword, drawn from the depths of the darkness. It takes 1 second and everybody within 64 blocks hears it. For 60 seconds every swing is a wave of pure darkness that nobody can dodge: 4 Tide, Calm and Horror. Only a ward they put up before, or light of 12 and more, saves them. |
| **Nightfall** | 1 | 36 000 | Night falls on 96 blocks around you, at any hour, for 2 minutes. Your Night is 10 everywhere in it, every lamp goes out, and the monsters of the night come out and leave you alone. |
| **Eternal Rest** | 0 | 60 000 | Look at one enemy for 2 seconds, and it lies down. A creature sleeps until you wake it: use the key on it again. A player sleeps for 6 seconds and a boss for 10, and each second costs them 5% of their health. |
| **Reap** | 0 | 45 000 | You lift the scythe of the night for one second. Then it goes once around you, 48 blocks in a half circle, and everybody in it takes 250 damage. No totem, no return and no second life helps. Creatures left with less than a tenth of their health die as well. |
| **The Destination of All Things** | 0 | 78 000 | The darkness that everything ends in grows from 4 to 24 blocks around you for 6 seconds. It takes 50 health a second from every enemy in it, and lights, shots and wards vanish. Your friends are not hurt, but they sink like everybody else. |

While your Night Domain stands its key turns the water over; from Sequence 3 on it takes you to another spot in it, and its list has turning and taking back.

## Key 2: Midnight Poems

| Ability | From | Price | What it does |
|---|---|---|---|
| **Crimson Cry** | 8 | see below | "Oh, the threat of horror, the hope of crimson cries!" You begin with the last two words, and every Sequence gives you one more. They fly at the enemies in front of you like thrown knives, and whoever is hit is in Horror for 2 seconds. |
| **A Single Line** | 8 | 45 | One line for one enemy within 16 blocks. Whatever it is doing breaks off, a cast, a charge or a drawn bow, and it stands still for 1 second. |
| **Tranquilize** | 8 | 90 | Friends lose one bad effect and all fear with each line. Creatures forget their anger and are Calm for 2 seconds. Whoever has lost control shows it at the fourth line, and staggers for 2 seconds. |
| **Lullaby** | 8 | 120 | Calm for 3 seconds and 1 Tide with each line, and 2 more Tide at the fourth. Creatures that hear it to the end believe that they only dreamed you. |
| **Pacify** | 8 | 110 | They lose the will to live: 15% weaker and slower for 6 seconds, and the lines add up. After the fourth they lie limp for 3 seconds. |
| **The Threat of Horror** | 8 | 110 | Horror for 3 seconds with each line, and 1 Tide for whoever moves. After the fourth they run away from you for 4 seconds and drop what they are holding. Players keep it. |
| **Agitate** | 6 | 600 | You sing it. With each line they strike whoever is nearest for 3 seconds, friend or not. After the fourth the crack in their soul shows for 10 seconds, and every blow that hits it does a quarter more. |
| **Elegy** | 0 | 56 000 | A poem of Death, for the dead. Each line does 40 damage to every enemy, and whoever has died within 48 blocks since yesterday rises to fight for you until morning. After the fourth they take the place of whoever is about to die on your side, once each. |
| **Evensong** | 0 | 56 000 | A poem of the Twilight Giant, for the evening. Each line is a shield for 30 damage for everybody on your side. After the fourth enemies grow old in that light: their armour and weapons are half as good for a minute. |

A poem has four lines, one a second, and you can walk meanwhile. Each line works at once. Using the key again, another ability or a blow of your own stops it; at Sequence 8 a blow you take does too, and you need your voice. They resist with 20% for each Sequence they stand above you, 40% more if they crouch without striking or have a honeycomb in the ear, and every line they resist wears them down.

## Key 3: Dreams

| Ability | From | Price | What it does |
|---|---|---|---|
| **Undertow** | 7 | see below | Look at a spot. The water drags everybody near it there and closes over it. The deeper they stood, the harder it hits, and armour does not help. Whoever stood at 8 or deeper goes under at once, for everybody else the water falls by 3. Whoever crouches is dragged only half as far, and light keeps it out. |
| **Nightmare Limbs** | 7 | see below | Four black limbs grow out of your back for 20 seconds. One of them strikes every second at an enemy within 5 blocks, and they carry you up any wall. Each has 15 health, and when one is torn off you lose 4 health yourself. |
| **Pull into a Dream** | 7 | 220 | Look at somebody within 16 blocks for 1.5 seconds, and they dream for 6 seconds without knowing it. If nobody has noticed you yet, you can also do it slowly: from 48 blocks away, 5 seconds, and they dream for 15. You cannot move while you pull. |
| **Shape the Dream** | 7 | 200 | Look at somebody who dreams or sleeps within 64 blocks. You choose what happens in the dream. |
| **Walk in Dreams** | 7 | 150 | You lie down and your soul leaves the body, for 45 spirituality a second. It flies through walls up to 96 blocks away, and nobody sees it. From there you can pull and shape. The first blow on your body brings you back, and so does the key. Afterwards you see things that are not there for 5 seconds. |
| **Nightmare World** | 3 | 22 000 | Everybody within 40 blocks falls into one great dream for 30 seconds. You walk around in it freely and awake. Friends in it are safe: whoever would die only wakes up. |
| **It Was Only a Dream** | 0 | 78 000 | Everything of the last 30 seconds was a dream, but only for your side. You and your friends have the health, the effects and the things you had then, and whoever of you died stands there again. Once every 5 minutes. |

Pulling is slow by itself when they are farther away than the fast reach and have not noticed you.

| Dream | From | What happens |
|---|---|---|
| **The Chase** | 7 | Something runs after them. They wake up in Horror with 3 more Tide, and for 6 seconds they are a third slower. |
| **The Fall** | 7 | They fall and never reach the ground. Just before they do, they wake up: 14 damage that no armour helps against. |
| **Confession** | 7 | They tell you what they hide: a creature what it carries, what hurts it and where it lives, a villager its best trade for one emerald, a player who they are. |
| **Home** | 7 | They dream that everything is good. No noise wakes them. A friend is healed by 2 a second in it. |
| **An Old Friend** | 7 | You are somebody they trust. After waking, a creature fights for you for 20 seconds, and a player cannot strike you for 4. |
| **Sleepwalk** | 7 | They get up with closed eyes and walk where you look, for 8 seconds. |
| **Never Woke Up** | 4 | They wake up, but only into the next dream. The first ability they use afterwards happened in their head: it is paid for and does nothing. |
| **Their Own Death** | 3 | They dream that they die. A creature with less than a third of its health does. Everybody else takes 50 damage, players and bosses never more than a quarter of their health. |
| **No Morning** | 0 | The dream has no end. When you or anybody else strikes them, the blow hits and the dream goes on, for 20 seconds. |

## Numbers

| Sequence | 9 | 8 | 7 | 6 | 5 | 4 | 3 | 2 | 1 | 0 |
|---|---|---|---|---|---|---|---|---|---|---|
| Black Crescent: damage | 3.5 | 5 | 7 | 10 | 13 | 16 | 21 | 27 | 34 | 42 |
| Black Crescent: price | 30 | 45 | 120 | 320 | 800 | 1500 | 2700 | 4000 | 5500 | 7500 |
| Lights Out: blocks around the light | 3 | 5 | 5 | 5 | 5 | 16 | 16 | 16 | 16 | 128 |
| Black Hair: damage a second | | | | | | 10 | 13 | 17 | 22 | 29 |
| Wolf's Jaws: damage | | | | | | 34 | 46 | 62 | 84 | 113 |
| Wolf's Jaws: price | | | | | | 4200 | 7500 | 11000 | 15000 | 20000 |
| Night Domain: blocks | | | | | | 12 | 16 | 24 | 40 | 64 |
| Sword of Darkness: damage of a wave | | | | | | | 50 | 68 | 92 | 124 |
| Sword: price of drawing | | | | | | | 22000 | 28000 | 34000 | 40000 |
| Sword: price of a swing | | | | | | | 6000 | 8500 | 11000 | 14000 |
| Crimson Cry: damage of a word | | 5 | 5 | 6 | 7 | 8 | 10 | 12 | 14 | 16 |
| Crimson Cry: price | | 110 | 260 | 750 | 1900 | 3800 | 7000 | 10500 | 14000 | 18500 |
| Poems: blocks | | 12 | 14 | 16 | 20 | 28 | 64 | 80 | 100 | 128 |
| Lullaby: Tide in all | | 6 | 6 | 7 | 7 | 8 | 8 | 9 | 10 | 10 |
| Undertow: damage | | | 6 | 8 | 11 | 15 | 21 | 29 | 38 | 50 |
| Undertow: for each point of Tide | | | 1.5 | 2 | 2.5 | 4 | 5.5 | 7.5 | 10 | 14 |
| Undertow: reach | | | 10 | 11 | 12 | 13 | 14 | 16 | 18 | 48 |
| Undertow: price | | | 260 | 800 | 2200 | 5000 | 9000 | 14000 | 19000 | 26000 |
| Nightmare Limbs: damage of a strike | | | 3 | 4 | 5 | 7 | 9 | 12 | 16 | 21 |
| Nightmare Limbs: price | | | 240 | 500 | 900 | 2400 | 3400 | 5000 | 6500 | 8000 |
| Pull into a Dream: reach | | | 16 | 24 | 32 | 40 | 48 | 56 | 64 | everywhere |
| Pull slowly: reach | | | 48 | 72 | 96 | 160 | 192 | 224 | 256 | everywhere |
| Walk in Dreams: how far | | | 96 | 128 | 160 | 512 | 640 | 768 | 1000 | 1000 |
| Nightmare World: blocks | | | | | | | 40 | 64 | 96 | 128 |

Everything else grows by a share for each Sequence (`DarknessPathway.grown`, `grownReach`, `grownTime`). The Night is multiplied on top, except on what opens at Sequence 0. No ability costs less than 1/50 of your whole bar, 1/20 once it has taken one of its steps. One blow never takes more than half of a player's health, three quarters from Sequence 2 on.

## By itself

| From | |
|---|---|
| 9 | **Sleepless**: no phantoms, and 3 seconds in a bed are a whole night. **Eyes of the night**: you see in the dark. **Feeling for danger**: the edge of the screen turns crimson on the side of whoever hunts you in the dark |
| 8 | **Trained by night**: your own blows and shots are 15% stronger, 5% more at 7, 6 and 5, and you climb walls. In the deep night one blow breaks a door |
| 4 | Blindness and Darkness do not take, the Night mends you |

## Creatures of this Pathway

Each can be beaten by noticing one thing.

| Sequence | What it does | What helps |
|---|---|---|
| 9 | Puts out the torch beside you, then throws a Black Crescent | More than one light. Step aside: the crescent flies straight |
| 8 | Stands still and recites: silver letters fly around it. A Crimson Cry between poems | Hit it, and the poem is over |
| 7 | Black limbs, and once you stand in water to the knees the Undertow | Get into the light as soon as your feet are wet |
| 6 | Pacify | The same as at 8, but only silence and death stop it now: go out of reach |
| 4 | Black jaws under you, darkness that runs out of it like water, and a wolf with eight legs when it is hurt | Do not stand still. Stay outside the darkness and shoot |
| 3 | Draws a bone sword, and everybody hears it. Four waves | You have one second: a ward, or light of 12 and more |
| 0 | Lifts a scythe for a second, then half a circle of 48 blocks | Get behind it |

## Add your own

**A poem** is one block in `Poems` and one value in `PoemsFx.Poem` (its look, name and icon). Its key entry, its hover text, resisting and stopping follow from that:

```java
poem(PoemsFx.Poem.PACIFY, 8, 110, "They lose the will to live...").says("It faints", "and withers", "and is", "gone.")
        .enemies((recital, one, line) -> ...)        // each line, on each enemy that hears it
        .friends((recital, one, line) -> ...)
        .last((recital, one, line) -> ...);          // the fourth, on top
```

**A dream** is one value in `DreamsFx.Dream` (picture, name, Sequence, sound) and one `shape(...)` in `DreamShapes`. `sleep.onWake.add(...)` happens as soon as they wake.

**An ability** is one line in `nightKey()`, `poemsKey()` or `dreamsKey()` in `DarknessPathway`: id, name, Sequence, price, what it does, its text. The icon is `textures/gui/ability_menus/darkness_pathway/<id>.png`. What it gets at stronger Sequences is a line in `DarknessGrowth`, and hover text and guide show it by themselves.

```java
DarknessPathway.strike(you, target, damage, How.PLAIN);    // with the Night in it; strikeFlat without
DarknessPathway.hold(you, target, "my_hold", 7, 60);       // ticks it lasts on them now, 0 if they fell for it a moment ago
Tide.raise(you, target, 2);     Moods.horror(you, target, 60);     Sleepers.of(target)
```

**Another power for its creatures** is one `MobAbilities.register(...)` in `DarknessMobs`, with an `.entry` of its own. **Another Pathway or a sealed artifact** can use `Tide`, `Moods` and `Night`: all three are public, with examples at the top of the class. `Tide.addFlow` makes the water rise or fall for a reason of yours, `Tide.addFloor` says who never goes under.

**A key** (for keys 4 to 7): a wheel like `nightKey()`, its place in `DarknessPathway.keys()`, its method beside `darknessKeyOne`, one line in `PathwayAbilities`, `SKeyPressAbility…Used` and `AbilityCatalogBootstrap`, its cards in `DarknessGuide`.

## Settings of a server

`darknessPutsOutLights`: false, and lamps stay as they are. `darknessWaterOnScreen`: false, and players see the water on them only as a small gauge. `darknessBlackScreen`: false, and the screen only gets darker when somebody goes under. Lamps are blocks that come back by themselves, also after a restart, and nothing is touched where mobGriefing or the spawn protection forbid it.

## Where it differs from the design

- Steps that need spirits (Ask the Night shows the dead, the Lamplighter) do what they can without them until key 4 is there.
- Nightfall always brings the same moon; there is no choice of one.
- Nightmare Limbs carry somebody, not a chest.
- Eyes of the night does not take away fog, nor outline the concealed. Ask the Night shows them at Sequence 2.
- It Was Only a Dream gives back what was used up, broken or dropped in death. What you gave away stays given away, so nothing doubles. Only players rise again, not pets.

## Tests

`./gradlew runGameTestServer -PonlyTests=darkness_pathway_*`: 63, in `DarknessKeysGameTests` (every entry at every Sequence, and one for each ability) and `DarknessModelGameTests`. The helpers at the top of the class make a player, a closed dark room and a target; a mob with 1000 health counts as a boss.

## How each ability grows

**The Tide**
- 8: Calm and Horror raise it by themselves.
- 7: Whoever is under dreams, and only a blow that takes a fifth of their health wakes them.
- 6: Spirits and everything else without a body sink as well, and the undead sink twice as fast.
- 4: It rises without your touch, because your Night Domain is made of it.
- 3: Whoever goes under does not come up again: a creature melts, and everybody within 5 blocks gets 3 more. Players lose a quarter of their health, bosses a tenth.
- 2: Nobody misses whoever went under.
- 1: No totem, no ward and no second life brings anybody back out of it.
- 0: It has no shore: within 48 blocks of you light does not make it fall any more, unless it is the Sun's.

**Black Crescent**
- 8: At the end of its way it turns around and comes back through everybody for half.
- 7: Whoever sleeps takes double and sleeps on.
- 6: Half of its damage ignores armour, and it hits what has no body.
- 5: It is steered: it bends up to 45 degrees toward the next enemy.
- 4: It rises from any dark spot within 6 blocks of the enemy you look at, behind its shield if you like.
- 3: Whoever it hits is in Horror for 2 seconds.
- 2: The hit does not show and nobody knows they were struck. All hidden wounds open together at your next other attack, or after 8 seconds, and do a quarter more.
- 1: No shield, no dodge and no lucky escape helps against it, and it leaves 1 Misfortune.
- 0: Every enemy you can see is struck by one out of its own shadow.

**Lights Out**
- 8: Everything within 5 blocks of the light goes out.
- 7: Torches in hands go out too, and burning creatures and Blazes take 10 damage.
- 6: Where the light was, a patch of pitch darkness stays for 10 seconds, and in it your Night is 10 even at noon.
- 5: Something keeps watch: whatever is lit within 24 blocks in the next 30 seconds goes out again.
- 4: A whole house: 16 blocks, and through walls.
- 3: Whoever stood in that light is in Horror for 3 seconds.
- 2: Nobody notices that it got dark.
- 1: Each light that goes out leaves 1 Misfortune with whoever stood next to it, 3 at most.
- 0: A whole town: 128 blocks, and the light of other Pathways goes out as well.

**Ask the Night**
- 8: You see how much health they have left.
- 7: You see who is asleep, and what they dream about.
- 6: It shows spirits, and whoever is close to losing control.
- 5: It stays with the one you look at for 2 minutes, wherever they go.
- 4: A thin line runs from each enemy to the one it wants to strike next.
- 3: They feel that something looks at them, and are in Horror for 2 seconds.
- 2: Nothing stays hidden: not the invisible, not the concealed.
- 1: You see how much Misfortune each of them has.
- 0: No cast any more: it is always there, 128 blocks. The key switches it off and on.

**Black Hair**
- 3: It takes three enemies at once, and they are in Horror as well as Calm.
- 2: Nobody can see the hair, not even the one it holds.
- 1: It holds what cannot be held: mist, shadows, giants, and whoever tries to teleport away.
- 0: Eight enemies, and creatures hang until you let go.

**Wolf's Jaws**
- 3: They howl: everybody within 8 blocks is in Horror for 2 seconds.
- 2: A second head comes up under another enemy.
- 1: They leave a bad wound: for 10 seconds nothing heals it.
- 0: One pair of jaws for every enemy within 48 blocks who is in Horror or has 6 Tide.

**Night Domain**
- 3: 16 blocks. It comes with you, and the key takes you to any other spot in it for 2000.
- 2: 24 blocks. From outside nobody sees or hears who is in it.
- 1: 40 blocks, and both waters at once.
- 0: 64 blocks, and it stays until you take it back.

**Demonic Wolf**
- 3: Three blocks tall, for 60 seconds. It howls when you begin: Horror for 4 seconds within 24 blocks. Whoever looks at it trembles for as long as they look.
- 2: Complete: a giant wolf on two legs with six hands, for 90 seconds. No madness any more, and four hands throw a Black Crescent each, every 4 seconds.
- 1: In black armour, for 2 minutes. Drawing the sword is free, every swing costs half, and killed in this form you only lose the form.
- 0: Darkness herself, for as long as you like. The scythe reaps every 10 seconds for a third of its damage, and whoever sees your eyes is Calm and in Horror at once.

**Sword of Darkness**
- 2: You draw it without a sound, and from Concealment the first wave does half as much again.
- 1: Three swings, three meanings: asleep for 2 seconds, every good effect ends, half as much again and wards break.
- 0: The wave is a ring that runs 48 blocks in every direction.

**Nightfall**
- 0: The whole world, for 10 minutes.

**Every poem**
- 7: 14 blocks. You need no throat: no silence, no water and no blow stops you.
- 6: 16 blocks. You sing: it goes on for 4 seconds after you stopped, and spirits and undead hear it too.
- 5: 20 blocks. You do something else meanwhile, and a second poem is recited for you at half strength.
- 4: 28 blocks, and all of your Night Domain. Stuffed ears do not help any more.
- 3: 64 blocks, a whole village. The light gets dim.
- 2: 80 blocks. Whoever comes within 8 blocks of you and has not struck you yet is Calm.
- 1: 100 blocks. Whoever resists a line gets 1 Misfortune for it.
- 0: 128 blocks. Two poems at once, and nobody resists the fourth line.

**Crimson Cry**
- 7: A third word. It needs no throat: no silence and no blow stops you.
- 6: A fourth word. They go through shields, and hit spirits and undead half as hard again.
- 5: A fifth word. The words fly by themselves while you already do something else.
- 4: A sixth word. In your Night Domain they come from every side.
- 3: A seventh word. Whoever was in Horror before you opened your mouth takes half as much again.
- 2: An eighth word. Only the one who is hit can hear you.
- 1: A ninth word. Every word leaves 1 Misfortune.
- 0: The whole line. The last word strikes everybody within 48 blocks at once.

**A Single Line**
- 7: 24 blocks.
- 6: It also wakes a friend from charm, sleep or fear.
- 5: It is said for you when somebody aims at you, once every 20 seconds.
- 4: Three enemies.
- 3: They are in Horror for 2 seconds.
- 2: What it breaks off is spent: they can begin no power for 6 seconds.
- 1: What it breaks off goes wrong and hits the one who began it.
- 0: Everybody within 48 blocks.

**Tranquilize**
- 6: Friends are healed by 2 with every line, and by 1 more with every Sequence.
- 4: It lowers madness by a step.
- 3: For 20 seconds nothing can put your friends to sleep or frighten them.
- 1: It washes off Misfortune.
- 0: It brings somebody back who has already lost control.

**Lullaby**
- 7: Whoever goes under dreams what you want, without a cast of Shape the Dream.
- 6: All four lines give 7 Tide.
- 4: All four lines give 8 Tide.
- 3: A village falls asleep, and nobody wakes from noise.
- 2: All four lines give 9 Tide.
- 1: All four lines give 10 Tide.
- 0: They sleep until you say otherwise, players for 6 seconds.

**Pacify**
- 6: Spirits and undead sit down.
- 5: 20% weaker and slower with each line.
- 4: A creature with less than a fifth of its health lies down and dies.
- 3: They stop healing.
- 2: 25% weaker and slower with each line.
- 1: Bosses do not call for help any more.
- 0: Whoever lies limp has given up: your next blow does double.

**The Threat of Horror**
- 6: It goes through helmets and walls.
- 5: Horror for 1 more second.
- 4: What they run into in the dark hurts them for 10.
- 3: Those five Sequences below you, and creatures with less than 20 health, can die of it.
- 2: Each of them believes they are the only one who hears it.
- 1: Each line in Horror leaves 1 Misfortune, 3 at most.
- 0: They cannot look away from you.

**Agitate**
- 5: 4 seconds for each line.
- 4: A blow that hits the crack does a third more.
- 3: They also strike themselves for a fifth of their damage.
- 2: They do not know that somebody sang.
- 1: A mishap for each of them at the end.
- 0: A blow that hits the crack does half as much again.

**Undertow**
- 6: Ghosts and people who turned into mist come along.
- 5: It keeps them down at that spot for one second more.
- 4: It takes everybody in your Night Domain, however far away.
- 3: Whoever dies in it becomes water, and everybody near gets 3 Tide.
- 2: Nobody sees or hears it, and it spits them out wherever you look within 32 blocks, high up in the air too.
- 1: No totem and no ward saves anybody in it, and it leaves 2 Misfortune.
- 0: Bottomless: whoever has less than half of their health left after it never comes up again. For players it is a quarter, for bosses a tenth.

**Nightmare Limbs**
- 6: They strike spirits too, and every third strike gives 1 Tide.
- 5: One of them can carry something: use somebody with an empty hand while you sneak.
- 4: The legs of a wolf: they reach eight blocks, have twice the health, and you run a third faster on them.
- 3: Whoever is struck by them is in Horror. A torn limb no longer hurts you.
- 2: Four arms in short black fur. Each holds a copy of the weapon in your hand and strikes with 40% of its damage on top.
- 1: They catch one arrow, bolt or thrown thing every second and throw it back.
- 0: They stay as long as you like, and one of them holds the scythe.

**Pull into a Dream**
- 6: 24 blocks, 72 slowly. Three at once, if they stand together.
- 5: 32 blocks, 96 slowly. You can move while you pull.
- 4: 40 blocks, 160 slowly. Up to eight, all in the same dream.
- 3: That you stand in their dream at all is enough for Horror, and 40 damage for those two Sequences below you or more.
- 2: When they wake up they do not find out: for 2 seconds they still see the dream.
- 1: Each dream leaves 3 Misfortune.
- 0: With nobody before you, anybody you have ever met, at any distance.

**Shape the Dream**
- 6: A friend who dreams of Home gets 3 a second.
- 5: A second shape, one after the other, in the same dream.
- 4: One shape for everybody who shares a dream.
- 3: What they dreamed of follows them out and stands beside them for 10 seconds, one blow for 20.
- 2: The dream is locked: nobody else can wake them.
- 1: No ward helps against a dream.
- 0: Two shapes at once: the last two you chose.

**Walk in Dreams**
- 6: 128 blocks. You can sing out there.
- 5: 160 blocks. Two shades guard your body, and you see nothing false afterwards.
- 4: 512 blocks. Sneak while you go back, and you wake up where your soul is.
- 3: 640 blocks. Sleepers you come past are in Horror.
- 2: 768 blocks. Nobody finds your body meanwhile.
- 1: 1000 blocks. If your body dies, you wake up out of the dark beside it, once.
- 0: You do not have to lie down: your body goes on fighting while you walk.

**Nightmare World**
- 2: 64 blocks. What you chose in Shape the Dream happens to everybody in it: The Chase, The Fall or Home.
- 1: 96 blocks. What goes wrong in it goes wrong outside too: everybody leaves it with 2 Misfortune.
- 0: 128 blocks, and it stays until you end it.

**Sleepless**
- 6: A nap fills half of your bar, once a night.
- 3: Friends within 16 blocks do not have to sleep either.

**Eyes of the night**
- 4: Blindness and darkness do nothing to you.

**Feeling for danger**
- 8: 24 blocks.
- 4: You smell danger: 1.5 seconds before a blast, a shot or an ability hits you.
- 0: 128 blocks, in the light too.

**Trained by night**
- 7: One more heart, and 5% stronger.
- 6: One more heart, and 5% stronger.
- 5: One more heart, and 5% stronger.
