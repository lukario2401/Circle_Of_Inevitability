# Darkness

The Night is yours, the Tide is theirs. Every hit, every poem and every fear lets black water rise on your enemies, and it takes something away with every step: the feet, the knees, the hands, the voice, and at last the eyes. Whoever is under dreams, and the dream is yours.

Code: `blasphemy_slate/beyonder_characteristics/darkness_pathway/`. Looks and sounds: [EFFECTS.md](EFFECTS.md), models: [MODELS.md](MODELS.md). It is not the [Servant Of Concealment](../SERVANT_OF_CONCEALMENT.md), which is the old pathway of this name.

Play it: `/beyonder pathway @s "Darkness"`, `/beyonder sequence @s 0`. Sneak + a key opens the list, the key alone repeats the pick. In game `/beyonder` has a page for it (`DarknessGuide`). There are no cooldowns; between two casts of a held key are 8 ticks.

**Built:** all seven keys, the Night, the Tide, Calm and Horror, the spirits that wander at night, the Mythical Forms, the five Permissions, everything that works by itself, the potions, rituals and acting, becoming Darkness, what is special against other Pathways, and the creatures. The design has a list of further ideas; none of them is built.

## Built

| What | Where |
|---|---|
| How deep the Night is for you | `Night` |
| The water on them, step by step | `Tide` |
| Calm and Horror | `Moods` |
| Who sleeps, why, what wakes them and what happens then | `Sleepers` |
| Every step and every number per Sequence | `DarknessGrowth` (on `menu/GrowthList`) |
| The keys, prices, damage and holds | `DarknessPathway` |
| Key 1, Night (9) | `BlackCrescent`, `Lamps` (on `combat/LightsOut`), `AskTheNight`, `BlackHair`, `WolfsJaws`, `NightDomain`, `DemonicWolf`, `SwordOfDarkness`, `Endings` (Nightfall, Eternal Rest, Reap, the Destination) |
| Key 2, Midnight Poems (8) | `CrimsonCry`, `SingleLine`, `Poems` |
| Key 3, Dreams (7) | `Undertow`, `NightmareLimbs`, `Dreaming`, `DreamShapes`, `DreamWalk` (on `combat/Elsewhere`), `NightmareWorld`, `OnlyADream` |
| Key 4, Spirits (6) | `Requiem`, `Knell`, `TapTooth` (sealing, tapping, breaking), `WildHunt`, `Bloodlines`, `Commander` (and Call the Spirit Out) |
| The ten spirits: where they wander, what they do, their marks | `Spirits` |
| Which of them sit in your teeth | `Teeth` (saved with the player) |
| The ones that wander at night | `WildSpirits` (on `status/SeenBySome`) |
| Key 5, Concealment (4) | `DarkMist`, `CutTheTies`, `CrossOut` (on `combat/Stroke`), `Erase`, `ErasePart` (on `combat/HiddenBlocks`, `EatenBlocks`, `status/EffectBan`), `Unwritten` (on `combat/Unspoken`), `Reveal` (on `combat/WhatHappened`), `ConcealedWorld`, `Symbols`, `TenebrousHeaven` |
| Key 6, Misfortune (4) | `Curse` (the star, Let It Happen, and the one door for all Misfortune of this Pathway), `IllFated`, `BlackCharge`, `MisfortuneIsMe` (on `status/Phase`), `Nation` (the five disasters), `AddedUp` (Catastrophe), `Broken` (what they do to blocks) |
| Key 7, Horror (3) | `HorrorAura`, `TheLook`, `DeepestFear` (on `combat/Nemesis`, `Fleeing`, `Gaze`), `InTheDark` and `NightLooksBack` (on `combat/Paces`, `Deeds`), `DeadOfFright` |
| By itself: the first four, hearts and speed | `DarknessPassives` |
| Half a god, Body of a Knight, Peace, Nobody copies you, what you notice | `Presence` |
| Prayers | `Prayers` (on `menu/Asked`) |
| Servant of Darkness: back out of the dark | `OutOfTheDark` |
| The five Permissions | `DarknessPermissions` (on `combat/Permissions`) |
| Every special case against another Pathway | `DarknessMatchups` |
| Rituals and what takes a whole night | `DarknessRituals`, `DarknessDeeds`; the files `darkness_*.json` and `acting/darkness.json` |
| Becoming Darkness | `DarknessAscension` (on `combat/Moonless`) |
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

Light of 14, fire and the sun take 1 a second, light of 8 or a torch in the hand half of one. In the dark a quarter runs off each second, but not in the 10 seconds after you touched them. Bosses and players get half. Machines and what does not sleep sink to the mouth and no deeper. A bucket of milk, and anything else that cleanses, takes away 5 at once.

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

## Key 4: Spirits

| Ability | From | Price | What it does |
|---|---|---|---|
| **Requiem** | 6 | 700 | You hum. The enemy you look at within 24 blocks and everybody within 3 blocks of it are laid to rest for 4 seconds: they stand still, are Calm and sense nothing. Undead and spirits rest for 8 seconds, and afterwards they leave you alone until you strike them. On a friend it ends fear, rage and madness and heals 1 a second for 10 seconds. |
| **Knell** | 6 | see below | A bell nobody can see rings once beside the enemy you look at. It strikes the soul: armour and shields do not matter, and spirits and undead take double. It goes on to everybody within 4 blocks who is Calm, in Horror or asleep. What dies of it rests: it does not rise again, does not split and does not burst. |
| **Seal a Spirit** | 5 | 1 500 | A spirit that has less than a quarter of its health left, or that sleeps, goes into one of your teeth when you look at it. You have room for four, and for five once the potion is digested. A spirit above your own level breaks out again. |
| **Tap a Tooth** | 5 | by spirit | Tap a tooth, and its spirit comes out and does what it does. Two can be out at once. Sneak or choose it here to pick the tooth; each spirit has its own price. |
| **Wild Hunt** | 5 | see below | All your spirits break out together, and two shades of your own with them. They ride down a lane 5 blocks wide and 20 long. Each strikes everybody in it once and leaves its own mark. |
| **Break a Tooth** | 4 | 6 000 | The spirit bursts where you look, up to 24 blocks away: 30 damage to everybody within 8 blocks, and all of them get its mark. The spirit is gone, and the tooth grows back empty. |
| **Bloodline** | 4 | 5 000 | The power that came with the blood you advanced with. It works on spirits, on the undead and on everything without a body. |
| **Commander of Spirits** | 1 | 36 000 | All natural spirits and undead within 64 blocks fall asleep on the spot. After 2 seconds they open their eyes and are yours for 5 minutes. Wandering spirits go into your teeth. Bosses among them only sleep for 6 seconds. |
| **Call the Spirit Out** | 0 | 60 000 | You pull the Spirit Body out of one enemy within 32 blocks. For 6 seconds there are two of them: a body with nobody in it, which takes three times the damage, and a spirit beside it that can do nothing. If the body dies first, the spirit goes into your tooth. Players and bosses are only pulled out for 3 seconds. |

**Teeth.** Each holds one spirit: 4 at Sequence 5 (5 once the potion is digested), 32 at 4, no limit from 3 on. A tapped spirit goes back into its tooth. It hits 30% harder whoever stands in the Tide, and 30% harder in your Night Domain.

| Spirit | Where | From | Price | Tapped | Its mark in the Hunt |
|---|---|---|---|---|---|
| **Severed Hands** | plains | 5 | 500 | Two pale hands hold something fast for 4 seconds, up to 24 blocks away: an enemy, a door, a portal. Things that lie there or fall, and friends, they bring to you. | They take the weapon out of a hand for 2 seconds. |
| **Mud Spirit** | swamps | 5 | 600 | It wraps itself around you, you sink into the ground and move through it three times as fast as you run, for 10 seconds. Tap it again to come up. | 2 Tide. |
| **Feather Spirit** | windswept hills | 5 | 700 | You fly for 20 seconds, and no fall hurts you. | It throws them 5 blocks up. |
| **Shapeshifting Spirit** | dark forests | 5 | 800 | It takes your shape and your place. The next enemy who strikes you strikes the spirit, and you stand 4 blocks behind them. | They strike each other next. |
| **Terror Banshee** | high peaks | 5 | 900 | A beautiful face, a rotten body and the wings of an eagle. She drinks an enemy's mind for 6 seconds: 3 damage and a twentieth of its spirituality every second, and Horror. | Horror for 4 seconds. |
| **Shadow** | deep caves | 5 | 600 | It lies down over your own shadow. As long as you stand in the dark, nobody sees you, for 12 seconds. | It puts out what they carry. |
| **Wraith** | mansions and other ruins | 5 | 1000 | It goes into an enemy. For 3 seconds, players and bosses 1, you decide where that body walks and whom it strikes: look there. | The blow ignores armour. |
| **Lamplighter** | villages | 5 | 700 | It collects every light within 16 blocks. Then it throws them all at one enemy: 1 damage for each light, 12 at most. | It blinds for 2 seconds. |
| **Evil Spirit** | soul sand valleys | 4 | 3000 | It fights for you for 60 seconds, with 60 health and 12 damage. If your Night falls below 3 it turns on you. | Its blow does double. |
| **Intangible Spirit** | ice spikes | 3 | 6000 | It wraps itself around you and carries you into the Mirror World for 8 seconds. Nobody reaches you there. Tap it again, or wait, and you come out of the glass, ice or still water nearest to where you look, up to 64 blocks away. | It strikes a second time from behind. |

They wander at night, one or two at a time, near whoever can see them (Sequence 6 and stronger), and leave alone whoever leaves them alone. What dies of your Knell leaves its spirit too. Whatever else you seal becomes one of the ten: an Allay a Feather Spirit, the undead Wraiths, most others a Shadow (`WildSpirits.LIKE`).

**Bloodline.** It works on spirits, the undead and what has no body. The ritual to Sequence 4 decides which blood is yours: that of the god whose characteristic you offered, a fifth stronger for each further one of the same (five at most). Whoever came to Sequence 4 by a command, without the ritual, chooses in the list.

| Blood | What it does |
|---|---|
| **Evernight** | Everyone who sees you lies down and sleeps for 3 seconds. |
| **Death** | One of them serves you for 30 seconds. |
| **Eternal Blazing Sun** | One beam of clean light, 60 damage. For 5 seconds your own Night is 0. |
| **Lord of Storms** | Lightning that only strikes what has no body, and jumps between five of them for 25. |
| **God of Knowledge** | You read its name. For 20 seconds everybody on your side does half as much damage again to it. |
| **God of Steam** | You nail one into the thing in your hand: for 10 minutes it digs faster, and every 3 seconds a blow with it leaves the mark of that spirit. |
| **Earth Mother** | Roots hold everything without a body within 8 blocks for 5 seconds. |
| **God of Combat** | For 30 seconds your hand and your weapon strike spirits as if they were flesh, and a quarter harder. |

## Key 5: Concealment

| Ability | From | Price | What it does |
|---|---|---|---|
| **Dark Mist** | 4 | 5 000 | A dreamy dark mist hides who you are and what you look like, for 12 seconds. No name, no outline, and creatures lose you. The first blow you strike out of the mist does double, gives 2 Tide and ends it. Look at a friend to put it around them. |
| **Cut the Ties** | 4 | 6 000 | You wrap yourself or the friend you look at in darkness, and every mystical tie to them breaks: curses that work from afar, marks, threads, control, trackers. For 2 minutes nobody can find or divine them, and no homing shot follows them. |
| **Cross Out** | 2 | see below | For one second a pencil follows your eyes. Everything the line crosses within 24 blocks is crossed out: armour does not help, and the pieces it crossed do not protect for 5 seconds. Blocks on the line are gone for 5 seconds. |
| **Erase** | 2 | 20 000 | You rub an enemy within 24 blocks out of the world for 8 seconds, players and bosses for 4. It cannot touch anything, and nothing touches it. Without anybody in front of you, you erase yourself: it costs 900 a second, and the first thing you do ends it. |
| **Erase a Part** | 2 | 14 000 | You only rub out what you are aiming at, for 8 seconds, on players and bosses 4. The head: it sees and hears nothing. The arms: it cannot strike or use anything. The legs: it cannot move. The body: armour protects nothing. A shot never existed; if you look at nothing, that is the next one at you. The ground: a hole of 8 by 8 blocks, 12 deep. A chest, a door or a wall: hidden from everybody but you and your friends until you take it back. |
| **Unwritten** | 2 | 18 000 | You put your finger on whatever an enemy within 32 blocks is about to do. The next ability it uses within 10 seconds is rubbed out before it takes effect, and the price is gone. Laws and edicts count too. |
| **Reveal** | 2 | 12 000 | Within 48 blocks everything hidden comes out. Look down at the ground, and you see what happened here in the last 10 minutes. Look at a Beyonder creature with less than a fifth of its health, and its characteristic comes out of it, clean. |
| **Concealed World** | 2 | 28 000 | You pull all enemies within 8 blocks of the spot you look at into a monastery under a crimson moon, and go along if you like. Your Night is 10 there and the Tide does not fall. The key brings you back, and they stay sealed for 5 minutes, players and bosses for 60 seconds. There is a way out: the moon is reflected in the well. |
| **Symbols of Concealment and Terror** | 0 | 60 000 | For 10 seconds you are hundreds of crimson signs in the dark, 48 blocks around. Nothing can hit a sign. Whoever is among them is silent and in Horror and sees neither the exit nor their friends. You drift among the signs, and where you are at the end you stand. |
| **Tenebrous Heaven** | 0 | 78 000 | Your Divine Kingdom. 128 blocks around you are not in the world any more: nobody finds them, no map shows them, and whoever walks in by chance comes out on the other side. Friends come in through any dark doorway. Whoever you throw in stays. |

**Concealed World**: its list says whether you go along or stay outside. **Erase** at Sequence 0: its list says whether creatures come back. **Erase a Part** at Sequence 0: its list has the effects you can cross out by name. **Tenebrous Heaven**: its list is Take this place, Go there or back, Throw somebody in (39 000), Let them all go, Give the place back.

## Key 6: Misfortune

| Ability | From | Price | What it does |
|---|---|---|---|
| **Curse of Misfortune** | 4 | 7 000 | A small black star appears over the head of the enemy you look at within 32 blocks, and it has 5 Misfortune more. As long as the star is there, for 30 seconds, its luck does not get better. |
| **Let It Happen** | 4 | 4 000 | You close your hand. The next mishap of the enemy you look at happens now, one level worse than it would have been, and the black star falls on its head: 22 damage. It needs to have Misfortune. |
| **Ill-Fated Ground** | 2 | 22 000 | For 30 seconds everything goes wrong within 16 blocks of the spot you look at. Enemies on it get 1 Misfortune every 2 seconds, up to 15. Their arrows miss, their potions are half as good, ladders give way under them, pearls land somewhere else, and nothing they eat fills them. |
| **Black Charge** | 1 | 18 000, at 0 24 000 | The ground trembles for half a second. Then you ride 32 blocks straight ahead, over people, through walls and across open air, and nothing holds or hurts you. Everybody in your way is struck and thrown aside, and their next mishap happens at once. |
| **Your Misfortune Is Me** | 1 | 40 000 | For 30 seconds you are gone, and you are their bad luck in person. Whenever an enemy within 64 blocks has a mishap, you step out of the dark beside it and strike for 60, once a second at most. Nobody can touch you in between. The key brings you back. |
| **A Nation's Misfortune** | 1 | 45 000 | Everything within 128 blocks declines for 3 minutes. The sky turns grey, fields wither, golems rust to half their health, traders leave, and every enemy has at least 10 Misfortune. Then the place has its disaster: a flood by the water, a quake in the mountains and underground, a drought where it is hot, a long winter where it is cold, and a storm everywhere else. |
| **Catastrophe** | 0 | 70 000 | All the Misfortune of all enemies within 128 blocks is taken from them, added up, and comes back as one thing. Any at all: the Storm. 75: the Quake. 150: the Flood. 250: the Falling Moon, where you look. |

It has no meter of its own: it is the Misfortune every Pathway uses (`status/Misfortune`, 0 to 100), with the same mishaps, and each mishap uses some of it up. 10 is already very bad. **The black star** lets it fall only that way: no cleansing, no milk and no blessing helps while it is there, and neither Luck nor Fortune rises. On players and bosses the star stays half as long, and bosses carry half of any Misfortune.

| A Nation's Misfortune, by the place | What happens |
|---|---|
| By the sea or a river | **The Flood.** The water stands two blocks high and gives 1 Tide every second. Whoever is higher up is safe |
| In the mountains, or underground | **The Quake.** Every 5 seconds the ground breaks open under up to twelve of them: 20 damage and a fall |
| Where it is hot | **The Drought.** Nothing can be drunk, nothing heals, and fire goes from one to the next and does not go out |
| Where it is cold | **The long winter.** Whoever stands still for 3 seconds freezes for 3 seconds |
| Everywhere else | **The Storm.** Every 3 seconds lightning strikes whoever has the most Misfortune: 30 damage |

It begins to decline at once, and the disaster comes after 5 seconds. The overlay tells you which one.

| Catastrophe, when it adds up to | What comes |
|---|---|
| 1 | **The Storm.** Each of those it was taken from is struck every 2 seconds for 10 seconds, 25 each time |
| 75 | **The Quake.** 80 damage, and buried up to the neck for 4 seconds, players and bosses for 2 |
| 150 | **The Flood.** Black water rolls over 96 blocks, from 24 behind you: 120 damage and 6 Tide |
| 250 | **The Falling Moon.** Where you look: 250 damage within 24 blocks, 120 within 48 |

## Key 7: Horror

| Ability | From | Price | What it does |
|---|---|---|---|
| **Horror Aura** | 3 | nothing | It is simply there. Whoever looks at you within 8 blocks, and whoever you strike, is in Horror for 2 seconds. Creatures with less than 20 health die of it when it lasts longer than 5 seconds, and Beyonders five Sequences below you lose control. Villagers and animals run away too. You can only hold it back once half of your potion is digested. It costs nothing. |
| **The Look** | 3 | 12 000 | You look one enemy within 24 blocks in the eyes. Whatever it is doing breaks off, it is in Horror for 6 seconds, and it gets 3 Tide. |
| **Your Deepest Fear** | 3 | 16 000 | What an enemy within 24 blocks fears most steps out of the dark in front of it and strikes once: 50 damage. It stays for 8 seconds, players and bosses 4, and whoever runs from it gets 1 Tide a second. Whoever stands still and looks at it for 2 seconds sees through it and is rid of it. Creatures only run. |
| **Something in the Dark** | 3 | 18 000 | For 20 seconds something is there, within 24 blocks of you, and nobody can see it, not even you. Whenever an enemy moves where the light is below 7, it touches them: 25 damage and 1 Tide, once every 2 seconds for each at most. In the light nothing happens. |
| **Dead of Fright** | 2 | 24 000 | Every enemy within 16 blocks who is in Horror feels their heart stop. Creatures with less than a quarter of their health die. Everybody else takes 45 damage that no armour helps against. |
| **The Night Looks Back** | 0 | 70 000 | The sky opens one eye. For 5 seconds, within 96 blocks: whoever does anything is struck for 60, and every step, blow and cast counts, twice a second at most. Whoever keeps still gets 2 Tide a second. Whoever crouches closes their eyes: it does not see their steps, but they see nothing either. |

**Horror Aura** is a switch, saved with you: the key lets it out and holds it back. From Sequence 2 on its list says who feels it: everybody, whoever is against you, everybody but villagers and animals, only players, only creatures, nobody. Nobody feels it while you cannot be seen.

| Who | What they fear most |
|---|---|
| A player | What has killed them most often in this world (`Nemesis`). A Beyonder whom nothing has killed yet: what they would become if they lost control. Everybody else a Warden |
| Beyonder creatures | What they would become if they lost control |
| Creeper, Phantom | A cat |
| Skeletons | A wolf |
| Spiders | An armadillo |
| Enderman, Blaze, Strider | Water |
| Piglins | A piglin that carries its own face |
| Villagers, Pillagers and their like | A Ravager |
| Ravager | A witch |
| Zombie, Drowned, Husk | The sun |
| Warden | Silence: it hears nothing and stands still, 4 seconds |
| Wither, Ender Dragon | You, as you will look one day |
| Everybody else | Their own body |

How to get rid of it: run, 16 blocks away it is gone, but running from it gives Tide. Or, up to your Sequence 2, stand still and look at it for 2 seconds. It strikes shortly after it has come, and only within 8 blocks.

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
| Knell: damage | | | | 14 | 19 | 26 | 35 | 47 | 62 | 82 |
| Knell: price | | | | 650 | 1500 | 3200 | 5800 | 8500 | 11500 | 15000 |
| Wild Hunt: riders at most | | | | | 5 | 8 | 10 | 12 | 14 | 16 |
| Wild Hunt: damage of each | | | | | 6 | 6 | 7 | 8 | 9 | 11 |
| Wild Hunt: price | | | | | 2200 | 5000 | 9000 | 14000 | 19000 | 26000 |
| Break a Tooth: damage | | | | | | 30 | 40 | 54 | 73 | 98 |
| Cross Out: damage | | | | | | | | 48 | 65 | 88 |
| Cross Out: price | | | | | | | | 13000 | 18000 | 24000 |
| Curse of Misfortune: how much | | | | | | 5 | 8 | 12 | 25 | 40 |
| Let It Happen: damage | | | | | | 22 | 30 | 40 | 54 | 73 |
| Black Charge: damage | | | | | | | | | 75 | 100 |
| Black Charge: price | | | | | | | | | 18000 | 24000 |
| Your Misfortune Is Me: damage | | | | | | | | | 60 | 80 |
| Horror Aura: blocks | | | | | | | 8 | 12 | 24 | 48 |
| Your Deepest Fear: damage | | | | | | | 50 | 68 | 92 | 124 |
| Something in the Dark: damage of a touch | | | | | | | 25 | 34 | 46 | 62 |
| Dead of Fright: damage | | | | | | | | 45 | 60 | 80 |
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
| 6 | **You see spirits**: those that wander at night are there for you and for nobody else, everybody else only feels cold. From 4 on they tell you what lies hidden within 64 blocks, at 1 they bow. Feeling for danger warns you of them too |
| 5 | **Two things at once**: a poem, a pull, a blade in the hand do not stop you from casting something else. Three at 4, four at 1, any number at 0 |
| 4 | **Half a god**: four more hearts and two more with every Sequence, and a fifth of all damage does not get through. Blindness and Darkness do not take, the Night mends you. You feel it when somebody touches your luck |
| 3 | **Prayers**: whoever writes the three lines below in the chat is heard, friends only need your name. You see where they are, and `/beyonder answer` (or a click on the line) sends them Calm, a dream, or yourself for 8 000. From 2 on out of every world, at 0 you can answer all of them at once |
| 2 | **Peace**: creatures do not begin a fight, bosses do. At 1 Beyonder creatures below Sequence 4 do not either, at 0 no monster appears by itself within 96 blocks of your bed if it is in a village. **Nobody copies you**: whoever makes an image of you, you decide what it does. At 0 it fights for you. Whoever hides within 32 blocks is a faint outline |
| 1 | **Body of a Knight**: six more hearts, half as fast again, no knockback, and half the damage from Darkness and the Servant Of Concealment, none at 0. **Servant of Darkness**: killed where the light is below 8, you come back 3 seconds later within 24 blocks with half your health. Each time costs a tenth of your full health until you see the sun, and the tenth death is a real one. At 0 you cannot die in the dark at all |
| 0 | You do not sleep: whoever tries to put you to sleep sleeps for 3 seconds |

The honorific name, in one message or one line after the other within 30 seconds (`Prayers.LINES`):

> The Darkness that was there before the first light
> The quiet hand that closes every eye
> The Mother of concealment and the last night of the world

## The Permissions

They work by themselves and cost nothing: 16 blocks at Sequence 3, 32 at 2, 64 at 1, 128 at 0. They bind enemies: hostile creatures, whatever hunts you, other Beyonders and players who are no friends. Nobody of a stronger Sequence, and two who hold the same authority at the same Sequence do not bind each other.

| Permission | From | Near you, unless you let them | In full, at 0 |
|---|---|---|---|
| Horror | 3 | whoever looks at you trembles and strikes a fifth slower. Look at an enemy, and what takes it longer than a second breaks off: eating, a bow, a fuse, a long cast | every boost of an enemy ends after 2 seconds. Nobody frightens, charms or maddens you and your friends |
| Concealment | 2 | nothing finds you or your friends: no marker, no outline, no divination, no map. Creatures outside your reach do not notice you | enemies see 8 blocks far, nothing is hidden from you, and in the chat, on signs and in books your name and the numbers that lead to you turn into pencil scribble |
| Misfortune | 1 | no enemy has luck: no critical hits, no lucky chances, no rising Luck or Fortune, and at least 2 Misfortune | at least 5, a mishap also happens to every other enemy within 6 blocks, and you and your friends have none |
| Darkness | 1 | a light an enemy sets down goes out after 2 seconds. Whoever sleeps sleeps twice as long, and only you wake them | it is night around you, and whoever dies there stays dead: no totem, no second life |
| Spirit | 0 | the spirituality of enemies does not come back, everything costs them double, and half of what they spend is yours. No spirit, no undead and no summoned creature attacks you. The dead leave a spirit behind | |

`/beyonder permission` lists yours; a click switches one off or on, and so does `/beyonder permission horror off`. The five points beside the moon over your hearts show how far you are: dark, pale once the key is open, half bright, bright, and dim while somebody stronger near you holds that authority. A server switches one off for everybody with `darknessPermissionHorror` and so on; `darknessHidesNames` off: names stay readable.

## Becoming stronger

How potions, rituals and acting work: [ADVANCING.md](../../ADVANCING.md). `/beyonder advance` shows what you need, the recipe of the potion too.

| To | Ritual (from 5 on, with the potion in hand at a Ritual Table) |
|---|---|
| 5 | Altar rank 2, at night, within 8 blocks of the place where you last died. If you never died: in a soul sand valley |
| 4 | Altar rank 3, at night. Offer a characteristic of Darkness, Death, Sun, Tyrant, White Tower, Paragon, Mother or Twilight Giant, of any Sequence. It decides your Bloodline; up to five of the same make it stronger |
| 3 | Altar rank 3. The creature that has killed you most often is within 16 blocks, you have 3 hearts or less, and you do not run |
| 2 | Altar rank 3. Since the last potion you have been alone in the dark for an hour: nobody within 128 blocks, light of 3 or less. Company and a word in the chat begin it again, light and a bed only do not count (config `darknessSolitudeMinutes`) |
| 1 | Altar rank 3. Since the last potion a boss or a Beyonder of Sequence 2 or above has died of a mishap you brought, or 30 creatures of one village or illager camp have had one in a single night |
| 0 | Altar rank 3, at full moon. Within 32 blocks a boss or a Beyonder of Sequence 0 is asleep because of you |

When somebody becomes Darkness it is night in every world for one minute, and for the next eight nights nothing that needs a full moon works.

| Sequence | Acting |
|---|---|
| 9 | See the sun rise after a night you were awake in and did something: mined, fought, built or travelled |
| 8 | A poem to the end for at least three listeners |
| 7 | A dream in which somebody is afraid (The Chase, The Fall) or tells you something (Confession) |
| 6 | Lay something undead to rest. Soothe a friend who is hurt, afraid or mad |
| 5 | Seal a kind of spirit for the first time, twice as much for the two strongest |
| 4 | Watch over a village for a whole night in which nobody there dies |
| 3 | Somebody runs from you. Somebody stands still for 3 seconds although they are afraid |
| 2 | 20 minutes in which nobody sees you. Somebody looks in vain for what you hid |
| 1 | A mishap hits a Beyonder |

## Against other Pathways

| Pathway | |
|---|---|
| Sun | Its light cannot be put out before Sequence 0, and it dries your water |
| Tyrant, Red Priest | Lightning and fire are light: they stay dry in the open, and your Domain swallows them |
| Eternal Edict | A Dreamless never goes under |
| Wheel Of Fortune | It turns bad luck away until you are a Knight of Misfortune |
| Visionary | Confession, Home and An Old Friend fail; every dream that hurts does half as much again |
| Death | Its servants cannot be sealed or commanded before Sequence 1. Requiem calms them |
| White Tower, Hermit | At the same Sequence your Permission of Concealment does not hide you from them |
| Door | At the same Sequence the two Concealments cancel each other out. In your Domain its Doors carry nobody for the first second |
| Demoness | Black Hair does not hold it |
| Moon | It sees as far as ever in your dark |
| Fool | An armed paper substitute goes under in its place. An image it makes of you is yours to decide |
| Error | Each ability it steals takes one level of your Night for 30 seconds, and you feel it |

## Creatures of this Pathway

Each can be beaten by noticing one thing.

| Sequence | What it does | What helps |
|---|---|---|
| 9 | Puts out the torch beside you, then throws a Black Crescent | More than one light. Step aside: the crescent flies straight |
| 8 | Stands still and recites: silver letters fly around it. A Crimson Cry between poems | Hit it, and the poem is over |
| 7 | Black limbs, and once you stand in water to the knees the Undertow | Get into the light as soon as your feet are wet |
| 6 | It hums, and you and your wolves stand still. Then a bell rings beside you. Pacify too | Do not stay calm: strike something. Out of its reach no poem works |
| 5 | It clicks its teeth, and each time another spirit comes out. Once all of them ride at you | Step away from the spirit before it strikes, and count: after the fifth it has nothing left |
| 4 | Black jaws under you, darkness that runs out of it like water, and a wolf with eight legs when it is hurt | Do not stand still. Stay outside the darkness and shoot |
| 3 | Draws a bone sword, and everybody hears it. Four waves | You have one second: a ward, or light of 12 and more |
| 2 | It is not there, and then your legs are not there either. A pencil line crosses you out, and the next thing you do comes to nothing | Look for the pencil: it stands still for a second while it draws |
| 4 | A black star over your head, and then it closes its hand | Let the mishaps come while you stand somewhere safe. From Sequence 3 on keep away from your friends as long as the star is there |
| 2 | The ground under you is ill-fated: no potion, no pearl, no ladder is any good on it | Leave it. From Sequence 1 on it follows whoever has the most Misfortune |
| 1 | You stumble, a stone falls, and it rides over you | The ground trembles for half a second, and it rides straight ahead: step to the side |
| 3 | It looks at you, and then what you fear most stands before you | Stand still for 3 seconds: that ends Horror. Look what you fear in the face for 2 seconds |
| 3 | Something touches you in the dark, and nobody is there | Stand in the light, and keep it burning. It only finds whoever moves |
| 2 | Your heart stops, 45 damage | It only reaches whoever is in Horror |
| 0 | The sky opens one eye | Do not move while it looks. Crouch to close your eyes, and it sees no step |
| 1 | Killed in the dark, it steps out of the dark again within 24 blocks, three times at most | Kill it where it is bright, light of 8 or more |
| 0 | The sun goes out for 2 minutes, and lamps with it. In the dark it cannot die | Bring more light than it can put out |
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

**A spirit** is one constant in `SpiritsFx.Spirit` (look, name, icon, voice, Sequence) and one block in `Spirits`. The list of teeth, wandering, sealing, bursting, the hunt and the guide follow from it:

```java
spirit(Spirit.MUD_SPIRIT, 600, "It wraps itself around you...", "2 Tide.")
        .wanders("swamps", (sl, at) -> biome(sl, at, Biomes.SWAMP))
        .tapped(out -> { ...; return out.stays(200); })      // false: there was nothing for it to do, and nothing is paid
        .needed(you -> ...)                                   // from Sequence 1 on it comes by itself then
        .mark((you, target, sl) -> Tide.raise(you, target, 2));
```

**A blood** is one constant in `SpiritsFx.Blood` and one `blood(...)` in `Bloodlines`. The ritual gives it with `Bloodlines.gives(player, blood, extra)`. **A part of a body** is one constant in `ConcealmentFx.Part` and one line in `ErasePart.gone`; **an effect to cross out** one line in `ErasePart.EFFECTS`. **What sits in the teeth of a creature**: `DarknessMobs.TEETH`.

**A disaster of A Nation's Misfortune** is one value in `MisfortuneFx.Disaster` (name, icon) and one line in `Nation`: where it belongs, how often it beats, what a beat does. The first whose place it is comes, at Sequence 0 the first two.

```java
disaster(Disaster.DROUGHT, (sl, at) -> sl.getBiome(at).value().getBaseTemperature() >= 1, 20, Nation::drought);
```

**A Catastrophe** is one value in `MisfortuneFx.Catastrophe` (name, icon, from how much Misfortune on) and one line in `AddedUp.ALL`. Both have a card in `DarknessGuide`. What they do to blocks goes through `Broken`, so that the setting of the server counts. **Misfortune from anything in this Pathway**: `Curse.gives(you, who, 2, Misfortune.MAX_LEVEL)`, never `Misfortune.add`, or the rule for the fate Pathways at Sequence 1 is lost (one more such Pathway: its name in `Curse.FATE`).

**Another power for its creatures** is one `MobAbilities.register(...)` in `DarknessMobs`, with an `.entry` of its own. **Another Pathway or a sealed artifact** can use `Tide`, `Moods` and `Night`: all three are public, with examples at the top of the class. `Tide.addFlow` makes the water rise or fall for a reason of yours, `Tide.addFloor` says who never goes under.

**Who fears what** is one line in `DeepestFear`, the first that fits counts; the guide shows it by itself. A new thing to be afraid of is one value in `HorrorFx.Fear` (model `fear_<id>`, icon `fear_<id>`). Which killer of a player has a figure of its own: `DeepestFear.KILLERS`.

```java
fears("Creepers and Phantoms", Fear.CAT, EntityTypes.CREEPER, EntityTypes.PHANTOM);
```

**One more choice of who feels the Horror Aura** is one value in `HorrorAura.Feels`: name, text, and who it is true for.

**What a Permission does** more: ask `DarknessPermissions.HORROR.over(them)` (whose permission do they need? null: nobody's), `.underOf(friend)` or `.holds(player)`, and show `DarknessPermissions.refused(them, Authority.HORROR)`. **A special case against a Pathway** is one method in `DarknessMatchups` and one call where it matters. **Whose power counts as darkness** for the body of a Knight: `Presence.MADE_OF_DARKNESS`.

**Another potion, ritual or way to act**: only the JSON files (`darkness_<n>.json`, `acting/darkness.json`). A new deed is `Acting.did(player, "my_deed")` where it happens; what takes a whole night belongs in `DarknessDeeds`. A condition only code can tell is one `RitualCondition.Now.register(...)` in `DarknessRituals`. **Other lines for the honorific name**: `Prayers.LINES`. **Another answer to a prayer**: one `.option(...)` in `Prayers.heard`.

## Settings of a server

`darknessPermissionHorror`, `...Concealment`, `...Misfortune`, `...Darkness`, `...Spirit`: false, and nobody has that Permission. `darknessHidesNames`: false, and names stay readable. `darknessSolitudeMinutes`: how long the ritual to Sequence 2 wants you alone (60). `darknessPutsOutLights`: false, and lamps stay as they are. `darknessWaterOnScreen`: false, and players see the water on them only as a small gauge. `darknessSpiritsWander`: false, and no spirits come by themselves. `darknessErasesBlocks`: false, and Cross Out and Erase a Part leave the ground and all buildings alone. `darknessDisasters`: what key 6 does to blocks. `COME_BACK` (first set): cracks, craters, ladders and withered fields are as they were a little later. `STAY_BROKEN`: it is real, and fire of a Drought really burns. `NOTHING`: no block changes. `darknessBlackScreen`: false, and the screen only gets darker when somebody goes under. Lamps are blocks that come back by themselves, also after a restart, and nothing is touched where mobGriefing or the spawn protection forbid it.

## Where it differs from the design

- Two things at once: no ability of this Pathway ever blocked the next one from Sequence 5 on, so the passive only names what is so.
- Servant of Darkness: the return takes your Phase and your body for 3 seconds. Every return takes a tenth, so after nine there is a tenth left, and the tenth death is real. Creatures get three returns.
- Against somebody with the Permission of Darkness in full only lamps count as light, because it is always night around them.
- Prayers of friends: Calm is a Requiem, and the dream a rest in which they do not fall asleep (healing, and a night slept). Whoever is against you is really Calm, or really asleep.
- Nobody copies you hears of every image that wears your face (`combat/Likeness`). Recording an ability of yours is not an image.
- No luck: every chance roll of the mod asks `combat/Leaning`, and ordinary critical hits are off. A chance that is certain stays certain.
- What is written on signs and in books changes for whoever reads it, not in the world. You can always tell where you are yourself.
- The moon in the sky is still drawn during the eight nights without one; only what asks for a full moon gets none.
- The altar at Sequence 3 asks for three hearts; whoever no creature has ever killed has to die of one first.
- As Darkness in her own form you do not fly: sneak while you look at a dark place within 64 blocks, and you are there.
- The small things spirits do for keys 1 to 3 (steer a crescent, keep watch, say a line) also work with empty teeth: a shadow does them. Only the second more of the Threat of Horror needs the Banshee in your teeth.
- Severed Hands also bring loose things and friends. A Mud Spirit lets go as soon as you come out of the ground. A Wraith walks where you look. Wandering spirits have a body with health that can be struck.
- Pulling a servant out of its master takes one servant at a time. Of the Banshee and the Evil Spirit an enemy can strike the body, the others have none while they work.
- God of Steam nails neither bosses, players nor the living.
- Commander of Spirits lets its servants go after 5 minutes, it does not kill them.
- Dark Mist from Sequence 2 on: the lure is a figure of mist with its own health.
- Cross Out and Erase at Sequence 0 follow your eyes for one second after the press; no key has to be held. The next shot that never existed is waited for 10 seconds.
- Erase a Part at Sequence 1 takes the part beside the one you aimed at. It cannot erase a river. A hidden wall still stops whoever walks into it.
- Unwritten at Sequence 0: what they have used within the last minute fails for 30 seconds.
- Reveal shows what happened as a list, not as figures that move. It remembers only since the server started.
- Concealed World: 10 minutes at most with you inside. Everybody is back when you leave the game or the server stops.
- Tenebrous Heaven is a real place in your world. Friends can enter, and it is hidden, only while you are in the game; the place itself is remembered. New monsters in it vanish.
- Curse of Misfortune: one star at a time on each enemy. At Sequence 0 it is for everybody in front of you, up to 128 blocks.
- The black star does not stop their own mishaps from using the Misfortune up, or it would never end.
- "The fate Pathways cannot turn it away" counts from Sequence 1 on for every Misfortune this Pathway gives, not only for the star. Whoever is immune for another reason stays immune.
- Ill-Fated Ground: every shot goes wide, not only arrows. A potion works half as long and heals half as much. Golden apples keep their effects.
- Black Charge at Sequence 0: the second and the third charge are free for 8 seconds after the one before.
- A Nation's Misfortune: cattle, fish, bats and villagers get no Misfortune and no disaster as long as they have nothing against you, or none would be left within a minute. Traders who wander disappear, villagers trade with nobody but you and your friends. It is over when you die or leave the game.
- Its Flood and the black Flood are a look, no real water. Its Quake opens a crack 10 blocks long and 5 deep. Fire spreads from creature to creature; blocks burn only with `STAY_BROKEN`.
- At Sequence 0, where only one disaster belongs to a place, the Quake is the second: there is ground everywhere.
- Horror Aura: villagers and animals only run, they do not die of it, and it leaves whoever is Calm or asleep alone at Sequence 3, because one mood would take away the other. A creature dies of it when Horror has not left it for 5 seconds, whatever keeps it up.
- "Lose control" is 2 more Madness a second for Beyonders five Sequences below you.
- The first thing that breaks off at Sequence 0 is what they are casting or drawing when they see you, or else their next blow or ability. It counts again when they have not trembled before you for 30 seconds.
- Your Deepest Fear stays half as long on players and bosses, and can be stepped away from before it strikes. At Sequence 0 it walks after them, slower than they run, and strikes again every 8 seconds. Creatures never see through it, they only run.
- A player fears a figure of what killed them if there is one (wolf, Ravager, witch, piglin), else a Warden.
- Something in the Dark stays around you, not at one spot. Bosses are not carried off.
- The Night Looks Back leaves cattle and villagers alone. With closed eyes only steps and jumps are not seen: blows and abilities still are.
- Nightfall always brings the same moon; there is no choice of one.
- Nightmare Limbs carry somebody, not a chest.
- Eyes of the night does not take away fog, nor outline the concealed. Ask the Night shows them at Sequence 2.
- It Was Only a Dream gives back what was used up, broken or dropped in death. What you gave away stays given away, so nothing doubles. Only players rise again, not pets.

## Tests

`./gradlew runGameTestServer -PonlyTests=darkness_pathway_*`: 189, in `DarknessKeysGameTests` (every entry at every Sequence, and one for each ability of keys 1 to 3), `DarknessSpiritsGameTests` (key 4 and what spirits do for the other keys), `DarknessConcealmentGameTests` (key 5), `DarknessMisfortuneGameTests` (key 6), `DarknessHorrorGameTests` (key 7), `DarknessTogetherGameTests` (Permissions, passives, rituals, acting, other Pathways) and `DarknessModelGameTests`. The helpers at the top of the class make a player, a closed dark room and a target; a mob with 1000 health counts as a boss. The player holds the Horror Aura back.

## How each ability grows

**The Tide**
- 8: Calm and Horror raise it by themselves.
- 7: Whoever is under dreams, and only a blow that takes a fifth of their health wakes them.
- 6: Spirits and everything else without a body sink as well, and the undead sink twice as fast.
- 5: Your spirits hit whoever stands in it 30% harder.
- 4: It rises without your touch, because your Night Domain is made of it.
- 3: Whoever goes under does not come up again: a creature melts, and everybody within 5 blocks gets 3 more. Players lose a quarter of their health, bosses a tenth.
- 2: Nobody misses whoever went under.
- 1: No totem, no ward and no second life brings anybody back out of it.
- 0: It has no shore: within 48 blocks of you light does not make it fall any more, unless it is the Sun's.

**Black Crescent**
- 8: At the end of its way it turns around and comes back through everybody for half.
- 7: Whoever sleeps takes double and sleeps on.
- 6: Half of its damage ignores armour, and it hits what has no body.
- 5: One of your spirits steers it: it bends up to 45 degrees toward the next enemy.
- 4: It rises from any dark spot within 6 blocks of the enemy you look at, behind its shield if you like.
- 3: Whoever it hits is in Horror for 2 seconds.
- 2: The hit does not show and nobody knows they were struck. All hidden wounds open together at your next other attack, or after 8 seconds, and do a quarter more.
- 1: No shield, no dodge and no lucky escape helps against it, and it leaves 1 Misfortune.
- 0: Every enemy you can see is struck by one out of its own shadow.

**Lights Out**
- 8: Everything within 5 blocks of the light goes out.
- 7: Torches in hands go out too, and burning creatures and Blazes take 10 damage.
- 6: Where the light was, a patch of pitch darkness stays for 10 seconds, and in it your Night is 10 even at noon.
- 5: A spirit keeps watch: whatever is lit within 24 blocks in the next 30 seconds goes out again.
- 4: A whole house: 16 blocks, and through walls.
- 3: Whoever stood in that light is in Horror for 3 seconds.
- 2: Nobody notices that it got dark.
- 1: Each light that goes out leaves 1 Misfortune with whoever stood next to it, 3 at most.
- 0: A whole town: 128 blocks, and the light of other Pathways goes out as well.

**Ask the Night**
- 8: You see how much health they have left.
- 7: You see who is asleep, and what they dream about.
- 6: It shows spirits, those that wander at night too, and whoever is close to losing control.
- 5: A spirit stays with the one you look at for 2 minutes, wherever they go.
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
- 5: 20 blocks. You do something else meanwhile, and a spirit recites a second poem for you at half strength.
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
- 5: A spirit says it for you when somebody aims at you, once every 20 seconds.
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
- 5: The Banshee in your teeth sings along: Horror for 1 more second.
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
- 5: Your spirits keep them down at that spot for one second more.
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
- 6: 128 blocks. You can sing out there: Requiem and Knell work from your soul.
- 5: 160 blocks. Two of your spirits guard your body and strike whoever comes within 6 blocks of it, and you see nothing false afterwards.
- 4: 512 blocks. Sneak while you go back, and you wake up where your soul is.
- 3: 640 blocks. Sleepers you come past are in Horror.
- 2: 768 blocks. Nobody finds your body meanwhile.
- 1: 1000 blocks. If your body dies, you wake up out of the dark beside it, once.
- 0: You do not have to lie down: your body goes on fighting while you walk.

**Nightmare World**
- 2: 64 blocks. What you chose in Shape the Dream happens to everybody in it: The Chase, The Fall or Home.
- 1: 96 blocks. What goes wrong in it goes wrong outside too: everybody leaves it with 2 Misfortune.
- 0: 128 blocks, and it stays until you end it.

**Requiem**
- 5: Your spirits hum along: 1 more second for each that is out.
- 4: You put out a point of light, and for 8 seconds a ball of the deepest darkness stands there, 8 blocks around, in which voices recite. Whoever is in it gets 1 Tide a second. Spirits are at peace for good.
- 3: 16 blocks.
- 2: Your presence is enough: whoever comes within 8 blocks and has not struck you is laid to rest.
- 1: Their bad luck stays awake: 1 Misfortune for every second they rest, 4 at most.
- 0: 48 blocks around you, at a glance.

**Knell**
- 5: Whoever dies of it leaves its spirit standing there for 10 seconds, and you can seal it.
- 4: It puts out the light of the soul: the strongest good effect on them ends.
- 3: Whoever survives it is in Horror for 3 seconds.
- 2: It hits what nobody can hit: the invisible, people of mist, and those in other worlds next to this one.
- 1: It rings 10% harder for each spirit and undead that serves you, up to 50%.
- 0: It rings for everybody within 48 blocks who is Calm, in Horror or asleep.

**Seal a Spirit**
- 4: One spirit for every tooth you have, and that is 32.
- 3: No limit any more, and half of its health left is enough.
- 2: You pull spirits out of others: look at a friend who is controlled and they are free, look at a master of servants and it loses one.
- 1: The undead count as spirits.
- 0: Any spirit that is not above you comes when you call it, from 48 blocks.

**Tap a Tooth**
- 4: Three can be out at once, and each stays half as long again.
- 3: Four at once. A second tap while it is out makes it do it again, for half the price.
- 2: Six at once, and nobody sees them but you.
- 1: Eight at once. They come by themselves when you need them.
- 0: All at once. What is in your teeth works without a tap: with a Feather Spirit you fly, with a Mud Spirit you sink into the ground when you sneak and look down, and with a Shapeshifting Spirit no creature strikes you first.

**Wild Hunt**
- 4: 24 blocks and 8 riders. You ride along if you like: you cross the whole lane, and nothing can hit you until you arrive.
- 3: 28 blocks and 10 riders. They ride through walls, and whoever runs away from them is struck twice.
- 2: 32 blocks and 12 riders. Nobody sees it coming, it is only a cold wind.
- 1: 36 blocks and 14 riders. Spirits that wander near by join in, and at the end it turns around and comes back for half.
- 0: 40 blocks and 16 riders. It hunts by itself for 20 seconds: every 5 seconds it rides to the next enemy within 48 blocks.

**Break a Tooth**
- 3: They are in Horror for 3 seconds as well.
- 2: The spirit is not lost: at the next dusk it is back.
- 1: Two teeth at once.
- 0: Four teeth at once.

**Bloodline**
- 3: Half as strong and half as long again.
- 2: It also works on people who have turned into mist, shadow or light.
- 1: It works on everybody who has a spirit, at half strength.
- 0: It works on everybody.

**Commander of Spirits**
- 0: 128 blocks, bosses sleep for 60 seconds, and what serves you stays with you.

**Dark Mist**
- 3: Whoever walks into it is in Horror.
- 2: You are not in the mist any more: it stays behind as a lure, you are erased, and the blow out of it does three times as much.
- 1: Whoever strikes at the mist gets 2 Misfortune.
- 0: For you and all friends within 32 blocks.

**Cut the Ties**
- 3: Whoever held the other end is in Horror for 4 seconds.
- 2: You follow the tie back and see who held it, and where.
- 1: Whoever tries to find you gets 2 Misfortune each time.
- 0: Nothing can be tied to you any more.

**Cross Out**
- 1: Wards, barriers and domes on the line are gone, and cannot be put up again for 30 seconds.
- 0: Draw a second line within 3 seconds: whoever both have crossed takes three times as much.

**Erase**
- 1: They come back where you look at that moment, up to 32 blocks away, and bring 3 Misfortune with them.
- 0: Everybody your eyes meet for one second. Creatures do not come back at all if you do not want them to.

**Erase a Part**
- 1: Two parts at once, and 128 blocks of a wall.
- 0: A whole house, 32 blocks of ground, or one effect: cross out Regeneration, and nobody near you regenerates for a minute.

**Unwritten**
- 1: The next two abilities, and whoever tried pays double.
- 0: For 30 seconds more, nothing it has already used in this fight works a second time.

**Reveal**
- 1: What happened here goes back a whole day, and everybody near you sees it.
- 0: 128 blocks, and what you revealed cannot be hidden again for 5 minutes.

**Concealed World**
- 1: They are sealed twice as long, and the well moves once.
- 0: All enemies you see within 48 blocks.

**Curse of Misfortune**
- 3: 8 Misfortune, and it is catching: whoever comes within 3 blocks of the star gets 2, once.
- 2: 12 Misfortune, and nobody sees the star but you, not even the one who has it.
- 1: 25 Misfortune, and the fate Pathways cannot turn away any Misfortune of yours: Wheel Of Fortune, Eternal Aeon and Eternal Edict.
- 0: 40 Misfortune, for everybody you can see.

**Let It Happen**
- 3: 30 damage, and it is loud: everybody within 6 blocks of the star is in Horror for 2 seconds.
- 2: 40 damage, and nobody knows that it was you.
- 1: 54 damage, and the next three mishaps come one after the other.
- 0: 73 damage, for every enemy with Misfortune within 64 blocks.

**Ill-Fated Ground**
- 1: 24 blocks, and it follows whoever has the most Misfortune.
- 0: 48 blocks, and it stays until dawn.

**Black Charge**
- 0: 100 damage, and three charges for one price, each where you look.

**Your Misfortune Is Me**
- 0: 80 damage, twice a second, within 128 blocks.

**A Nation's Misfortune**
- 0: As far as anybody can see, at least 20 Misfortune, and two disasters at once.

**Horror Aura**
- 2: 12 blocks, and you choose who feels it. Whoever looks into your eyes is Calm and in Horror at once, so they sink whatever they do.
- 1: 24 blocks, and every time somebody trembles they get 1 Misfortune, 5 at most.
- 0: 48 blocks, and the first thing anybody does when they see you breaks off.

**The Look**
- 2: Calm and Horror together, and through walls.
- 1: Everybody you see in front of you, for half the time.
- 0: Everybody who sees you, whether you look or not.

**Your Deepest Fear**
- 2: 68 damage, and nobody else can see it, so nobody can help.
- 1: 92 damage, and it cannot be seen through any more, only outrun.
- 0: 124 damage, and it stays until one of you is dead: it goes after them and strikes again every 8 seconds.

**Something in the Dark**
- 2: 34 damage, and it puts out one light every 2 seconds, so the light does not stay safe.
- 1: 46 damage, and it carries off whoever it touches three times, about 16 blocks away, alone.
- 0: 62 damage, and there are as many as there are enemies.

**Dead of Fright**
- 1: 60 damage, and creatures with less than a third of their health die.
- 0: 80 damage, creatures with less than half of their health die, and it reaches 48 blocks.

**Sleepless**
- 6: A nap fills half of your bar, once a night.
- 3: Friends within 16 blocks do not have to sleep either.
- 0: You do not sleep, others do: whoever tries to put you to sleep falls asleep for 3 seconds.

**Eyes of the night**
- 7: No fog and no smoke hides anything from you.
- 4: Blindness and darkness do nothing to you.
- 2: Whoever hides within 32 blocks is a faint outline for you.

**Feeling for danger**
- 8: 24 blocks.
- 6: Spirits too.
- 4: You smell danger: 1.5 seconds before a blast, a shot or an ability hits you. And you notice when somebody touches your luck.
- 2: Anybody of Sequence 2 or above who hides within 128 blocks.
- 0: 128 blocks, in the light too, and whoever means you harm does not stay hidden.

**You see spirits**
- 4: They tell you when something lies hidden near by.
- 1: They bow before you.

**Trained by night**
- 7: One more heart, and 5% stronger.
- 6: One more heart, and 5% stronger.
- 5: One more heart, and 5% stronger.

**Two things at once**
- 4: Three.
- 1: Four.
- 0: As many as you like.

**Half a god**
- 3, 2, 1, 0: Two more hearts each.

**Prayers**
- 2: From every world.
- 0: You can answer all of them at once.

**Peace**
- 1: Beyonder creatures below Sequence 4 do not begin either.
- 0: In the village where you have your bed no monster appears by itself.

**Nobody copies you**
- 0: The image fights for you at once.

**Body of a Knight**
- 0: Nothing made of darkness hurts you at all.

**Servant of Darkness**
- 0: You cannot die in the dark at all. Whoever wants to kill you has to bring light.
