# Fool

What you say becomes true as soon as somebody believes it. A Fool does not win because they are stronger. They win because their enemies are wrong.

Code: `blasphemy_slate/beyonder_characteristics/fool_pathway/`. Looks and sounds: [EFFECTS.md](EFFECTS.md), models: [MODELS.md](MODELS.md). It is not the Miracle Invoker, which is the old Pathway of this name (`beyonder_characteristics/miracle_invoker/`, renamed on 2026-12-31; worlds hand themselves over, see `PathwayNames`).

Play it: `/beyonder pathway @s "Fool"`, `/beyonder sequence @s 0`. Sneak + a key opens the list, the key alone repeats the pick. In game `/beyonder` has a page for it (`FoolGuide`). There are no cooldowns; between two casts of a held key are 8 ticks.

**Built:** everything in its design: the five eyes, Lies, all seven keys, the Mythical Forms, the nine Permissions, what works by itself, potions, rituals and acting, the other Pathways, and the creatures. The design's "Ideas that would fit well" are not to be built unless they are asked for.

## Built

| What | Where |
|---|---|
| What a mind that is fooled cannot answer any more | `FiveEyes` |
| Something false that comes true for whoever believes it | `Lies`; a body of yours that is one: `Images` |
| Every step and every number per Sequence | `FoolGrowth` (on `menu/GrowthList`) |
| The keys, prices, damage and holds | `FoolPathway` |
| Key 1, Destiny and the Spirit World (9) | `Deck`, `SpiritVision`, `Coin`, `Dowsing`, `Dreams`, `JamFate`, `SpiritWalk` (on `combat/Seclusion`), `SevenLights`, `Sentences` |
| Key 2, Fooling (8) | `PaperDaggers`, `Smile`, `Somersault`, `Figurines`, `Painting` (Illusion), `HideAThing` (on `combat/HiddenBlocks`), `Reveal`, `FalseThought`, `FoolTheWorld` (Blind Stupidity, Fool Time, History, Fate) |
| Key 3, Grafting (7) | `AirBullet`, `DamageTransfer`, `Flames` and `FlamingJump`, `ControlFlames`, `SleightOfHand`, `TwoPlaces` (on `combat/Passages`), `NoWayOut` (on `combat/Enclosure`), `SkipTheMiddle`, `AnotherTarget`, `LendAConcept`, `NoDistance`, `TheStar` |
| Key 4, Shapeshifting (6) | `TakeAFace`, `GiveAFace` (on `combat/Guise`), `NoFace`, `WipeTheFace`, `Bookmark`, `BodyAndSpirit`, `ChangeThePlace` (on `combat/BorrowedBlocks`) |
| Key 5, Puppetry (5) | `Puppets`, `Orders`, `PuppetPowers` (on `status/Marionette`), `TakeThreads`, `PullAThread`, `GiveAnOrder`, `ThroughItsEyes` (on `status/Parasite`), `WormOfSpirit`, `ChangePlaces`, `OldThreads`, `ThreadsOfAConcept` (on `combat/Works`) |
| Key 6, Miracles and Mysteries (4) | `SomethingIsWrong`, `LetThemOut`, `GoUnseen`, `GrantAWish` and `Wishes`, `MakeAWish` (with `City`, on `combat/Unbroken`, `Rewind`, `Silence`), `StruckByAMiracle`, `TheCurtain` and `Kingdom` (on `combat/Dome`, `Seclusion`, `BorrowedBlocks`) |
| Key 7, History (3) | `Yesterday`, `Acquaintances` (whom and what you know) and `CallItUp`, `HideInTheFog` (on `combat/Seclusion`), `FogAndFrost`, `OldWounds` (on `combat/Wounds`), `Scenes` (on `combat/BorrowedBlocks`, `KeptPlaces`) |
| The five Mythical Forms (key 6, Sequence 4) | `FoolForms` (on `status/GiantForm`) |
| The nine Permissions | `FoolPermissions` (on `combat/Permissions`), one for each `Authority` |
| By itself | `FoolPassives`; `GoodMemory`, `Seeing` (behind a door, under a face), `Prayers`, `Returns` (from the dead), `CarefulWhatYouSay` |
| Becoming stronger | `FoolRituals`, `FoolDeeds` (acting), `FoolAscension` (the moment somebody becomes the Fool), and the files under [ADVANCING.md](../../ADVANCING.md) |
| The other Pathways | `FoolMatchups` |
| What you chose last, and what you keep | `Kept` (saved with the player) |
| Creatures, guide, events | `FoolMobs`, `FoolGuide`, `FoolEvents` |

## Five eyes

Everybody has five. Each time somebody falls for you one closes.

| Closed | What it does |
|---|---|
| 1 | A quarter of their blows and shots at you and your friends goes past |
| 2 | They lose what they were doing |
| 3 | Your direct attacks do a quarter more. Players are told that something is wrong |
| 4 | Every fourth thing they begin comes to nothing |
| 5 | They stand and stare for 3 seconds (6 at Sequence 0, half on players and bosses), and every Lie near them is true |

At Sequences 9 and 8 you close three eyes at most, all five from 7 on. Three seconds of standing still and thinking open one again, and so does a friend who strikes them. Beasts have three (tag `fool_instinct`), machines one (tag `fool_machines`), and somebody above you loses fewer. The same trick works once in a while on the same mind. In code: `FiveEyes.of`, `shut`, `fallsFor(you, who, "my trick")`, `stares`.

A **Lie** is anything false you put into the world: `Lies.of(you, level, spot, "my_lie").whenTrue(...).every(...).put()`. Whoever strikes it, runs from it or steps aside believes it. Blasts tear it, whoever believes it.

## Key 1: Destiny and the Spirit World

| Ability | From | Price | What it does |
|---|---|---|---|
| **Throw a Card** | 9 | see below | You carry an invisible tarot deck, and the next card lies face up in the corner of your screen. It flies straight and silent, cuts like a knife, and then it comes true. Thrown at the ground it goes under the deck and does nothing. |
| **Spirit Vision** | 9 | 40 | For a minute you see ghosts and spirits, how healthy everybody is by the colour around them, and their mood: red is angry, yellow is afraid, blue is calm. In the dark you can make out the step under your feet. |
| **Flip a Coin** | 9 | 30 | Ask a question that has a yes or a no. Heads is yes, and the coin does not lie. |
| **Dowsing Rod** | 9 | 60 | Say the name of a thing, and the stick in your hand pulls toward the nearest one: a block, an item in a chest, a creature, a village, a biome. 64 blocks far, twice as far with every Sequence. |
| **Dream Divination** | 9 | 90 | Close your eyes for five seconds and dream about one thing: a place, the other side of a wall, a thing, somebody, or yourself. |
| **Jam Fate** | 2 | 14 000 | For 20 seconds something becomes far more or far less likely for somebody within 32 blocks. |
| **Walk in the Spirit World** | 2 | 12 000 | Your spirit leaves your body and walks where all colours are too bright and no direction is certain. It is eight times as fast, walls mean nothing, and only those who see spirits can see you. Stay at a place for five seconds and your body comes after you. Until then it can be hurt. |
| **The Seven Lights** | 0 | 50 000 | Call one of the seven pure Lights of the Spirit World. It stays for 30 seconds, and only one comes at a time. |
| **Speak the Future** | 0 | 60 000 | Say a sentence in the chat, where everybody can read it. It comes true, and something else comes true with it. Each sentence works once in ten minutes. You can also type it yourself. |

**The deck.** All 22 come once, then it is shuffled. From Sequence 7 on a tap throws the first card and holding the key (6 ticks) throws the second.

| Card | What comes true |
|---|---|
| The Magician | Your next card costs half. |
| The Moon | It closes an eye. |
| The Sun | It burns for 4 seconds. |
| The Star | The enemy glows for 8 seconds, through walls too. |
| Strength | It flies 4 blocks back. |
| The Chariot | You run 40% faster for 4 seconds. |
| The Hermit | All others lose sight of you for 3 seconds. |
| Temperance | You heal by half of the damage. |
| The Lovers | Whoever stands nearest to it takes the same. |
| The High Priestess | You see its next attack before it comes, and your next hit does a fifth more. |
| The Hanged Man | It hangs head down in the air for 1.5 seconds. |
| Wheel of Fortune | Anything from no damage to three times as much. |
| The Tower | A second later lightning strikes it for the same damage. |
| The Devil | For 4 seconds it strikes whoever stands nearest. |
| Justice | It takes half of what it last did to you. |
| The Empress | Flowers hold its feet for 2 seconds. |
| Death | A creature with less than a fifth of its health dies, players and bosses lose a tenth. |
| The Emperor | For 6 seconds its armour counts for nothing and its servants do not obey. |
| The Hierophant | Its strongest good effect moves to you. |
| Judgement | 40% of what your cards did in the last 10 seconds, once more. |
| The World | The card hits every enemy you can see. |
| The Fool | Your last three cards come true again, and it closes an eye. |

**The coin.** From Sequence 6 on the other side can be turned up, once a day for each question.

| Question | From |
|---|---|
| Does somebody near me want to hurt me? | 9 |
| Is this block, this door or this chest safe? | 9 |
| Is there a cave under me? | 9 |
| Will the weather change today? | 9 |
| Is this thing magical? | 7 |
| Is this somebody a Beyonder? | 7 |
| Can I win against this one? | 5 |
| Has anybody been here today? | 3 |
| Did somebody die here? | 3 |

**Jam Fate**

| What is jammed | What it does |
|---|---|
| Hits | Look at an enemy: three of four of its blows and shots miss. At a friend or nobody: every blow is critical. |
| Works | Every second ability this enemy begins fails. |
| Holds | Its armour and weapon wear out ten times as fast. A player's never break. |
| Ends well | The next blow that would kill this friend, or you, just misses. |
| Worth it | Whatever dies near you leaves the rarest thing it can leave. |
| Struck | Lightning finds this enemy every four seconds. |

**The Seven Lights**

| Light | What it does |
|---|---|
| Red | Will and creatures. Every beast in your reach fights for you, and nobody on your side can be frightened or controlled. |
| Orange | Knowledge and alchemy. The weapons and armour of all enemies turn to lead: heavy, slow and half as good. |
| Yellow | Reason and the stars. Seven stars fall on the enemies you look at, 60 damage each. |
| Green | Harmony and the arts. Your side is healed completely, and for 5 seconds nobody can bring themselves to fight. |
| Blue | Love and wisdom. The spirituality of your friends is full, and stays full. |
| Indigo | Dedication and prayers. It takes every blow that is meant for your friends. |
| Violet | Ritual magic. Everything your friends cast works twice. |

**Speak the Future**

| Sentence | What it does |
|---|---|
| You will fall | The ground opens under the enemy you look at, or its wings fail: 40 blocks deep, wherever it is. The hole is there for everybody. |
| Nobody leaves | For a minute nobody gets farther than 64 blocks away from here, not by teleport and not by portal. Neither do you. |
| Nobody dies | Until sunset nobody in your reach dies. At half a heart everything stops. Your enemies don't die either. |
| Help comes | Somebody arrives: a pack of wolves, a travelling army of golems, or a hero from the history you know. They stay until they have been thanked with food. |
| Ends badly | One accident after the other takes half of the strongest enemy's health. Something you carry breaks too. |
| My friend | The enemy you look at fights for you for five minutes. Afterwards it remembers everything. |
| Will be back | If you die in the next five minutes, you get up here. So does whoever killed you. |

## Key 2: Fooling

| Ability | From | Price | What it does |
|---|---|---|---|
| **Paper Daggers** | 8 | see below | Sheets of paper as hard as steel. You pull them out of your sleeve and they fly one after the other. They stick in stone and stay for 10 seconds, as steps for you to climb. |
| **Smile** | 8 | 100 | You smile, and for 4 seconds nothing hurts you. Whoever strikes you meanwhile closes an eye. Then the show is over and you get the bill: 80% of the damage at once, 10% less with every Sequence, and it can kill you. Your face needs ten seconds of rest afterwards. |
| **Somersault** | 8 | 60 | You turn over in the air, up to 6 blocks in any direction or over somebody's head, and nothing hits you while you turn. Where you stood an image of you stays for 2 seconds and laughs. It is a Lie. |
| **Paper Figurine** | 7 | 400 | Sneak while you use it, or look away from the ground, and you fold a small figure: 2 seconds. In your sleeve it takes the next blow that would cost you a third of your health, and you stand 8 blocks away. Look at the ground, and one gets up there and looks like you. Once somebody believes it, it fights half as hard as you do. |
| **Illusion** | 7 | 200 | Paint something into the world, up to 24 blocks away and 5 blocks wide, with colours, sounds and smells. |
| **Hide a Thing** | 7 | 150 | For a minute nobody can see a block, a chest, a door, something on the ground, or, when you look at nothing, the clothes you wear. |
| **Reveal** | 7 | see below | You bow and snap your fingers, and an enemy within 24 blocks sees through everything at once. That is what hurts: the more of its eyes were closed, the harder. Then all of them are open again. Whoever else watches within 16 blocks closes one. No armour and no shield helps, and nothing hits you while you bow. |
| **False Thought** | 4 | 6 000 | Lay a thought into somebody's head within 24 blocks, and they take it for their own. It works on whoever has an eye closed already. Whoever does what it says closes another. |
| **Blind Stupidity** | 0 | 60 000 | All five eyes of every enemy in sight close at once. Rank does not count here, not even for gods. |
| **Fool Time** | 0 | 55 000 | For 6 seconds time is not sure what comes first. Whatever your enemies do lands where you stood two seconds ago, what you begin is finished at once, and where time stands still you walk on. |
| **Fool History** | 0 | 55 000 | You and the you of ten seconds ago change places. The wounds, the curse, the cage: all of that happened to the other one. An image of you stays in your place and goes on taking it. |
| **Fool Fate** | 0 | 55 000 | Choose an enemy within 48 blocks. For 30 seconds fate takes it for you, and whatever would happen to you happens to it. |

**Illusion**

| Picture | What it does |
|---|---|
| Fire | They walk around it. Once they believe it, it burns them: 3 damage a second. |
| Pit | They stop at the edge. Once they believe it, they fall in: 8 damage, and 2 seconds to climb out. |
| Wall | They look for a way around. Once they believe it, they can't get through, and neither can their shots. |
| Beast | They run from it or strike at it. Once they believe it, it strikes back as hard as a Ravager. |
| Thunder | They look where it came from. Once they believe it, they are deaf and dazed for a second. |
| Treasure | They come closer to look. Then the lid shuts over their hand and holds them for 2 seconds. |
| Crowd | Ten strangers stand between you and them. Once somebody believes it, each of the ten strikes once. |
| End of the world | The sky comes down, and everybody looks up. Whoever believes it kneels for 3 seconds and loses a tenth of their health. |

**False Thought**

| Thought | A creature | A player |
|---|---|---|
| Already dead | It lets go of you for 10 seconds and looks for somebody else | You are gone from their screen for 5 seconds, and the chat says how you died |
| Traitor | It strikes whoever of its own kind stands nearest | For 5 seconds their friends look like you |
| Behind me | It turns around for 2 seconds | Steps and breathing right behind them |
| Empty hands | It puts its weapon away | For 2 seconds they can neither see nor use what they are holding |
| Save myself | It runs, 24 blocks at least | Their health bar shows half a heart for 5 seconds |
| Have won | It stops fighting and celebrates | They see your body and your things on the ground, and pick up paper |

## Key 3: Grafting

| Ability | From | Price | What it does |
|---|---|---|---|
| **Air Bullet** | 7 | see below | You snap your fingers, and the air does the rest. It flies 40 blocks, and nobody can see air. |
| **Damage Transfer** | 7 | 180 | Put your hand on the wound you have just got and move it to an arm or a leg. Half of the health it cost you comes back. Each wound can be moved once, and you can move one every 2 seconds. It works for a friend you look at as well. |
| **Flaming Jump** | 7 | 120 | Step into a fire and out of another one that you look at within 30 blocks: a campfire, a torch, somebody who is burning. No flame burns you while you do it. |
| **Control Flames** | 7 | 130 | Light, put out, whip or hold back every flame within 30 blocks. As a whip it does 4 damage and sets on fire. A fireball or a blast that is about to go off waits for 2 seconds. |
| **Sleight of Hand** | 7 | 120 | Something within 6 blocks, on the ground, on a wall or in an open chest, is in your pocket now, and nobody noticed. |
| **Two Places** | 1 | 28 000 | Tie the place you look at to a place you have been to. For 2 minutes there is an opening three blocks wide, and whoever walks through it is there. |
| **No Way Out** | 1 | 30 000 | Tie the end of every way to its beginning. For 30 seconds whichever enemy leaves a circle of 16 blocks comes back in on the other side, and so does every shot. |
| **Skip the Middle** | 1 | 26 000 | Tie the beginning of something to its end. A furnace, a potion, a field, a young animal: it is done. A long cast, a drawn bow, a fuse: it is over before it did anything. A curse or a sickness on you or a friend has passed. Your own meal, or your own sleep in bed: you have had it. |
| **Another Target** | 1 | 28 000 | For 20 seconds everything this enemy aims at you is aimed at something else. Look at the enemy, then at what it shall be: another enemy, a stone, or itself. |
| **Lend a Concept** | 1 | 24 000 | Tie an idea to somebody within 32 blocks for 30 seconds, or to yourself when you look at nobody. It comes from the thing in your hand: a feather is light, an anvil is heavy, a clock is slow. |
| **No Distance** | 1 | see below | You strike into the empty air, and the blow has already arrived, within 64 blocks. No way, no wall, no shield, no armour and no moment in which one could step aside. The damage of the weapon in your hand comes on top. |
| **The Star** | 0 | 70 000 | For 3 seconds you are a star. Everybody within 32 blocks is drawn to you and takes 20 damage every second. Then it goes out: 250 to all of them, and the ground glows for 10 seconds. One blow that takes a quarter of your health meanwhile puts it out in your own hands, and you lose half of your health. |

**Sleight of Hand**

| Trick | From | What it does |
|---|---|---|
| Take | 7 | Something within 6 blocks, on the ground, on a wall or in a chest you have opened, is in your pocket. From Sequence 5 on out of closed chests too, and nobody hears it. |
| Change hands | 6 | What you hold and what the enemy you look at holds change places for 10 seconds. At Sequence 0 for good. |
| Change theirs | 4 | Two enemies change what they are holding: the one you look at and the one nearest to it. |
| Once held | 3 | Something you once held is in your hand again for five minutes, even if it broke long ago. |
| Out of the sleeve | 2 | Any ordinary thing for five minutes: a ladder, a bucket of water, a rabbit. |
| What they can do | 1 | Not the things change places but what they can do: for a minute what is in your right hand has the enchantments of what is in your left. |

What can be pulled out of a sleeve is the item tag `fool_sleeve_holds`, what fate can put somewhere (Dowsing Rod) is `fool_fate_can_put`.

**Ideas**

| Idea | What it does |
|---|---|
| Light | It floats up, can't come down, and every blow throws it three times as far. |
| Heavy | It can't jump, it sinks, and it falls twice as hard. |
| Slippery | It finds no footing anywhere. |
| Burning | It burns, and no water helps. |
| Brittle | The next blow does twice as much. |
| Dry | Potions run off it, and what lives in water can't breathe there. |
| Loud | Everybody hears each step it takes, whether it is invisible or not. |
| Soft | Its blows do a third of the damage. |
| Prickly | Whoever touches it gets hurt, its friends too. |
| Sticky | It sticks to the ground, and whatever touches it sticks to it. |
| Slow | It does everything half as fast. |
| Target | Every shot nearby finds it. |
| Delicious | Every beast around wants to eat it. |
| Young | A grown creature is a small one again, and strikes like one. |
| Open | Its name, its Sequence and its next attack can be read. |

## Key 4: Shapeshifting

| Ability | From | Price | What it does |
|---|---|---|---|
| **Take a Face** | 6 | 500 | Look at somebody for three seconds, and you remember them for good. Choose a face from your list and you have it, with the body, the voice, the clothes and the smell. A head taller or shorter than you are, no more. It is a Lie. |
| **No Face** | 6 | 600 | Your face is smooth: no eyes, no nose, no mouth. For 30 seconds nobody can name, describe or remember you. Stares do not find you, no blow is critical, and creatures that lose sight of you do not look for you. |
| **Wipe the Face** | 6 | see below | You pass your hand over somebody's face within 16 blocks, and it is gone for three seconds, with everything that belongs to it. First of all its eyes: it sees nothing but what stands right in front of it. |
| **Give a Face** | 4 | 5 000 | A friend or a puppet gets a face from your list for two minutes. |
| **Small as a Bookmark** | 3 | 8 000 | You shrink into a piece of flesh no larger than a bookmark, for two minutes at most. You slip through keyholes, lie in a picture frame or travel in the pocket of whoever picks you up, and you see and hear everything. |
| **Body and Spirit** | 1 | 18 000 | There is no border any more between your body and your spirit. One press, and you are all spirit: walls, blades and chains go through you, but you can neither strike nor cast. One more, and you stand there again. 2000 a second. |
| **Change the Place** | 0 | 65 000 | Tie an idea to the land. For a minute everything within 48 blocks is what you say it is. Afterwards every block is back. |

**Whom you can look like.** `/beyonder` and the list say why a face is shut: at 6 who walks on two legs and is about your size, at 4 any beast of your size, at 3 any creature, at 1 a block. "Somebody who does not exist" is always in the list. Players can be turned off with the switch `foolFacesFoolPlayers`; the chat keeps real names. In code: `TakeAFace.pick(player, title, everything, (you, look) -> ...)`, and the look itself is `combat/Guise`.

| You look like | What you get from it |
|---|---|
| A monster | Monsters walk past you, until you strike one. Beasts, machines and pets notice the difference until Sequence 5 |
| A villager | Golems protect you, and the neighbours ask for a neighbour's price |
| An illager | Raids and mansions walk around you |
| A Piglin | Nobody asks you for gold |
| A player | Their name is above your head, and their friends and pets take you for them until you strike |
| Somebody who does not exist | Whoever hunts you has lost you |

| What a creature can do | From |
|---|---|
| You smell every creature within 16 blocks, through walls. | 4 |
| You fall like a cat. | 4 |
| You run like a horse. | 4 |
| You jump twice as high. | 4 |
| You see in the dark. | 4 |
| You breathe water and swim like a fish. | 3 |
| You fly. | 3 |
| No fire burns you. | 3 |
| You climb walls. | 3 |
| You take a fifth less damage and strike harder. | 3 |

| Wipe the Face takes | From |
|---|---|
| The eyes: it sees 3 blocks far | 6 |
| The mouth: silence, and it loses what it was doing | 5 |
| The name: its own kind turns on it | 4 |
| The shape: disguises, and the Mythical Form of whoever is not stronger | 3 |
| The hands: half as hard, no drawing, blocking or eating | 2 |
| The face of the one beside it | 1 |
| Itself: its strongest ability is shut for 10 seconds | 0 |

| Change the Place | What becomes of it |
|---|---|
| The sea | The ground is deep water, and whoever wears iron sinks first. You and your friends breathe it. |
| The sky | There is no ground. Your enemies fall until the minute is over, and only you and your friends stand. |
| A desert at noon | No shade, no water and no rest. 8 damage a second, and nothing heals. |
| A stage | Only you and the enemy you look at can fight. All others have to watch, and every blow they see closes an eye. |
| A library | It has to be quiet. An enemy that strikes, casts or speaks gets a falling bookshelf, 50 damage. |
| A city | Five thousand people stand at the windows and look at your enemies. Nobody hides there, nobody strikes as hard as usual, and an eye closes every three seconds. |

## Key 5: Puppetry

| Ability | From | Price | What it does |
|---|---|---|---|
| **Take the Threads** | 5 | 900 | Look at somebody and pull their threads into your hand, one after the other. First they get a third slower and weaker, then they belong to you. Every closed eye makes it faster. Pain tears threads: after a blow that takes a tenth of its health you have to begin again. A player is led for 3 seconds, a boss stands still. |
| **Pull a Thread** | 5 | see below | You take hold of one of the black threads that rise from everything alive, up to 24 blocks away, and pull. Its own arm strikes it as hard as it can. Armour does not help, because the blow comes from inside. It never tears the threads you are taking. |
| **Give an Order** | 5 | 300 | Tell the puppet you look at what to do, or all of them. |
| **Through Its Eyes** | 5 | 500 | Slip into one of your puppets within 64 blocks. You see, hear and feel what it does, and you steer it. Your own body stands there with closed eyes meanwhile. The same key brings you back. |
| **Worm of Spirit** | 4 | 2 500 | Put one of your worms into a puppet. Now it can use your own abilities from Sequence 9 to 5, half as strong and for your spirituality. You have 4 worms to give. When it dies you lose a twentieth of your health, and when more than six die within a minute you lose your mind as well. |
| **Change Places** | 4 | 2 000 | You and a puppet within 256 blocks change places in the blink of an eye, with or without what you wear. |
| **Old Threads** | 1 | 24 000 | Whatever was alive once gets its threads back, gets up and obeys: bones, wood, leather, a field, bread. Everything within 8 blocks of where you look. |
| **Threads of a Concept** | 0 | 60 000 | Even a storm has threads now. Whatever an enemy's power has made within your reach is yours and turns on its maker: a storm, a field of ice, a barrier, a curse, a falling star, or somebody who has turned into an idea. |

| | 5 | 4 | 3 | 2 | 1 | 0 |
|---|---|---|---|---|---|---|
| Reach | 8 | 24 | 32 | 48 | 64 | 96 |
| In your hand after | 5 s | 3 s | 2 s | 1.5 s | 1 s | at once |
| Yours after | 30 s | 15 s | 10 s | 5 s | 3.5 s | at a glance |
| At the same time | 1 | 3 | 3 | 8 | 8 | 8 |
| Puppets | 1, digested 3 | 8 | 12 | 20 | 30 | 40 |
| How far away | 100 | 256 | 1000 | this world | other worlds | anywhere |
| Worms | | 4 | 8 | 20 | 20 | 20 |

Every closed eye takes a fifth off the time, five eyes are enough at once, and beasts of instinct take half as long. Machines have no threads until Sequence 0. A **player** never becomes a puppet: for 3 seconds they walk, look and strike as you do, lose a quarter of their health, and are safe for 30 seconds. A **boss** stands still for 3 seconds and loses a tenth. The most puppets on a server is the config number `foolMostPuppets`.

A puppet (`Puppets`) is saved with the player and with itself. It does not drown, nothing that works on the mind works on it, and it is on your side. Too far away for ten minutes it falls over dead.

| Order | From | What they do |
|---|---|---|
| Fight | 5 | They attack whoever you strike, and whoever strikes you. |
| Guard | 5 | They stay within 8 blocks of the place you look at and let no enemy near. |
| Live | 5 | They go on as if nothing had happened: a villager trades, a cow grazes. Your enemies take them for alive. |
| Carry | 5 | They pick up what lies around and bring it to you, or to the chest you look at. |
| Speak | 4 | They say what you write. |
| Take | 4 | They take threads for you, one enemy each, half as fast as you. |
| Dress up | 4 | They wear a face from your list, in shapes no living body could have. |
| Work | 2 | Each gets a trade, a bed and a day like everybody else's. A town of them does not look like one. |
| Be me | 1 | They fight with your abilities, without a worm. |

One word (Sequence 0, a creature that is not yours, 5 seconds): **Stop**: it stands still and does nothing. **Come**: it walks to you and does nothing else. **Go**: it walks away from you. **Fight**: it attacks whoever is next to it.

**With a worm** a puppet uses by itself: reveal, false thought, struck by a miracle, let them out, no distance, pull a thread, wipe the face, air bullet, paper daggers, throw a card. It stops when a fifth of your spirituality is left.

**Old Threads**
- Bones on the ground: a Skeleton gets up and serves you for a minute.
- A tree, a fence, a wooden door: it takes hold of whoever stands next to it.
- Leather armour, a bow, a wooden shield: it holds its owner for 3 seconds.
- A field of wheat, a meadow: nobody but your friends gets through for half a minute.
- Meat, bread, anything one can eat: whoever eats it becomes a puppet. Players are led for 3 seconds.

## Key 6: Miracles and Mysteries

| Ability | From | Price | What it does |
|---|---|---|---|
| **Something Is Wrong** | 4 | 7 000 | It is nothing you could point at. For 20 seconds the lamps within 16 blocks go dim and bright, a door that was shut is open, and steps come a little too late. Every enemy in there closes an eye every 4 seconds, and one blow in four is meant for the wrong person. |
| **Let Them Out** | 4 | see below | You open your sleeve, and there they are: small transparent worms that nobody should look at for long. They pour over everybody in front of you, 8 blocks far, bite, and crawl back into you. A third of the damage heals you, and everybody they touch closes an eye. |
| **Go Unseen** | 4 | 5 000 | For 30 seconds nobody pays attention to you. Creatures look past you, and nobody can tell your Sequence. Your first blow ends it. |
| **Grant a Wish** | 2 | 4 000 | A small star floats over everybody who wishes for something. Read it, fulfil it in any way you like, and you have earned Wishes. Or let it come true on the spot, for 1 Wish of your own. Another player you ask. The same one has the same wish once in three days. |
| **Make a Wish** | 2 | 12 000 | Spend what you have earned on a miracle for yourself. The bigger the wish, the more it twists: of those worth 3 and more, one in three comes out a little differently. With a limit it is half as strong and never twists. |
| **Struck by a Miracle** | 2 | see below | The least likely thing that can happen to somebody happens to the enemy you look at, within 32 blocks, and to everybody within 4 blocks of it. No shield and no dodge. You don't know what it will be, and neither does any prophet, because there is no reason for it. |
| **Mythical Form** | 4 | 13 000 | You fall apart into small transparent worms that nobody should look at. See [Mythical Forms](#mythical-forms). The same key ends it. |
| **The Curtain** | 1 | 36 000 | A thin shadow falls around you like a curtain, 24 blocks wide, for 40 seconds. Nobody gets in or out, and nobody outside sees, hears or divines anything. Inside you do a fifth more damage, and every enemy closes an eye every 6 seconds. The same key opens it. |

**Wishes.** You hold 9 of them at Sequence 2, 18 at 1 and 36 at 0; the stars over your hearts show how many. They are saved with you. In code: `Wishes.of`, `earns`, `pays`.

| What somebody wishes for | Worth | How it is fulfilled |
|---|---|---|
| Villager: bread, an emerald | 1 | Read it, then give it to them by hand |
| Villager: a bed, a lamp before the door | 1 | Put it there |
| Villager: that the raid would stop | 2 | Win the raid |
| Villager: that somebody who is a zombie comes back | 2 | Cure them |
| Wandering trader: to sell the last piece | 1 | Buy something |
| Animal: something to eat, young, no wolf near | 1 | Feed it, breed it, chase the wolf off |
| Somebody badly hurt: that it were over | 1 | End it, or grant it |
| Somebody who has died: revenge | 1 | Kill whoever did it: the star is over the killer |
| Somebody who has died, and nobody did it: their things for whoever is left | 1 | Give that one something of theirs |
| Player: well, something to eat, at home | 1, 1, 2 | They pick it when you ask them, and you grant it |
| Player: anything they write down | 3 | However you like. Ask again, and they say whether it has come true |

You have to read a wish before it counts. Granting one on the spot costs a Wish and earns what it is worth.

**Make a Wish** (`I wish that ...`)

| Wish | Wishes | What comes true | When it twists |
|---|---|---|---|
| I were there. | 1 | You are at the place you have chosen, with everybody who holds your hand. |  |
| I were well. | 1 | Full health, and everything bad that sticks to you is gone. |  |
| It had not been said. | 2 | The last ability, curse or prophecy of the enemy you look at never happened, if it was in the last 10 seconds. |  |
| It had never been broken. | 2 | Everything within 32 blocks that others broke, blew up or burned down in the last Minecraft day stands again. |  |
| We were not alone. | 3 | Every friend who says yes is here. | A stranger comes along. |
| This place were smaller. | 3 | For a minute everything big within 24 blocks is a quarter as big, and so are its blows. | Now there are two of it. |
| There were no gods here. | 4 | For 30 seconds nothing above Sequence 5 works within 32 blocks, and that goes for you too. | It lasts twice as long. |
| I were more than I am. | 5 | For 20 seconds you have the strength of the next Sequence. | Afterwards you are weaker than you were. |
| There were a city here. | 9 | Streets, houses, lamps, a well and a clock tower rise around you. They stay. | The city belongs to somebody. |

Only wishes worth 3 and more twist, one time in three, and never with a limit. A wished city stays for good, or for ten minutes when the switch `foolCityStays` is off.

**Struck by a Miracle**

| What happens | And then |
|---|---|
| A train | It drives on for 24 blocks and takes everybody in its way along. |
| A ship's anchor | It pins the target down for 2 seconds. |
| A wave of the sea | It washes everybody 12 blocks away from you and puts out every fire. |
| A whale | It is twice as wide as the others, and nobody gets up for a second. |
| Lightning | It jumps to three more enemies. |
| The bell of a church | Under it, it is dark and deaf for 2 seconds. |
| A grand piano | Everybody who sees it closes an eye. |
| Their own weapon | It can't be used for 10 seconds. A player's weapon stays whole. |

**Your kingdom** (Sequence 0): nine rooms, you sit in the middle one. In each of the others are three doors, one of them the right one: it throws no shadow. They change every time. Whoever breaks a door gets everything behind it at once: 80 damage and two closed eyes. Who has not found you after two minutes stands outside again with one eye open.

| Door | Behind it |
|---|---|
| The wet door | The middle of the sea, out there in the world. |
| The low door | The same room, again. |
| The warm door | A room full of fire, 40 damage. |
| The door of glass | Themselves. A likeness steps out and strikes first. |
| The door that is ajar | The moment they came in, and everything they have done since is undone. |
| The silent door | A room in which their abilities don't work for 20 seconds. |
| The painted door | A wall. It closes an eye. |
| The right one | You. |

## Key 7: History

Everything that ever happened is still there, as points of light in a gray fog. You borrow from it, call people out of it and hide in it.

| Ability | From | Price | What it does |
|---|---|---|---|
| **Borrow from Yesterday** | 3 | 12 000 | The you of yesterday stands behind you. For 30 seconds you have their full health on top of yours, do 30% more damage, and nothing bad sticks to you. Ten times in a Minecraft day. |
| **Call It Up** | 3 | 14 000 | Pull somebody or something you know out of the fog. They are gray, as strong as they were then, and they do what you say. Three at the same time. |
| **Hide in the Fog** | 3 | 9 000, then by the second | You step into a gap in history. Nobody reaches you there. One more press, and you stand where you went in. |
| **Fog and Frost** | 3 | 12 000 | Gray fog, 24 blocks wide, for 30 seconds. Nobody but you sees farther than 3 blocks in it. Every enemy gets a third slower and loses 3 health a second, no eye opens, and every Lie is believed on sight. |
| **Old Wounds** | 3 | see below | Whatever the enemy you look at has suffered in the last 20 seconds opens again: a blow, and 30% of all of it on top, at most as much again as the blow. |
| **A Scene from the Past** | 2 | 28 000 | A whole piece of the past stands around you, 32 blocks wide, for 40 seconds. |

**Whom and what you can call up.** It counts as a Lie and can become your puppet. Every one of its kind you have met makes it stay a little longer, up to twice the time.

| Who or what | Stays | What to know |
|---|---|---|
| A thing you once held | 5 minutes | With all its enchantments. Sealed artifacts too, but nothing that belongs to a uniqueness. The last 24 |
| A creature you have killed | 2 minutes | It fights without thinking much. A pet you have lost is in here too |
| A friend | 2 minutes | As strong as when you last saw them. If they are dead or far away, they can slip into it and steer it |
| Yourself, an hour ago | 1 minute | It has the abilities you had |
| Somebody stronger than you, or a boss | 30 seconds | A third of their strength. One at a time, three from Sequence 2 on |

**How deep you can hide.** No spirituality comes back in there, and when it runs out you fall out with half of your health. You can call somebody up from in there.

| Where | A second | Who can follow you |
|---|---|---|
| Last week | 1 000 | Every other Scholar of Yore (Sequence 3 and above) |
| When the oldest house here was new | 2 000 | Only one who has hidden in this place before (the same 64 blocks) |
| Before there were people | 4 000 | Nobody |

**The scenes.** An enemy who takes a step in one believes it, and closes an eye.

| Scene | What it does |
|---|---|
| The Hall of Consuls of the Tudor-Trunsoest Empire | Every second ability of an enemy goes wrong and hits one of its own side, 30 damage |
| A battlefield of the Fourth Epoch | The dead strike everybody who is not your friend, 10 damage a second |
| Before the land rose | The sea is back, 6 blocks deep. You and your friends breathe it, and iron sinks |
| The City of Silver | Every light goes out, and whoever stands in the dark for 3 seconds is found, 40 damage. A new lamp helps |
| The harbour when the weather changed | Whoever is under the open sky is struck, 25 damage every 2 seconds. A roof helps |
| Your own | A place you have recorded, with what stood in it. Recording is free, and a new one replaces the old |

## Mythical Forms

Price 13 000, key 6. Each form keeps what the one before it could do (`FoolForms`).

| Sequence | How long | What it does |
|---|---|---|
| 4 | 40 s | Fifty worms held together by black threads. Blows go through you and do 40% less, it is as if Something Is Wrong within 12 blocks, and every 2 seconds the worms bite whoever is nearest. It costs you a little of your mind, and you are weak for 20 seconds afterwards |
| 3 | 60 s | You are in three heaps at once. Sneak, and you go to the one you look at. As long as one is left, you do not die |
| 2 | 90 s | Complete, three blocks tall, and no madness any more. Tentacles drag every enemy within 10 blocks closer and take threads while you do something else |
| 1 | 2 min | Behind a curtain: nobody farther than 12 blocks away can aim at you, and every enemy behind it closes an eye every 6 seconds |
| 0 | As long as you like | Every 3 seconds a hem of the cloak does a trick by itself: a card, an Air Bullet, a thread. All your Lies are you, and whoever looks at you from within 24 blocks loses an eye every 2 seconds |

Other Pathways can lend it (`status/LentForm`).

## Permissions

What nobody within your reach does without your leave. They bind enemies only; friends are left alone, and somebody of a stronger Sequence is never bound. `/beyonder permission` shows and switches yours, and the server has a switch for each in the config. The emblem on the screen shows a point for each that you hold: half in part, whole in full.

| Permission | From | What it says | Server switch |
|---|---|---|---|
| **Destiny** | 0 | Luck, misfortune, curses and prophecies do not reach you or your friends, and no enemy is ever luckier than anybody else. | `foolPermissionDestiny` |
| **The Spirit World** | 0 | Spirits, Vexes and Allays serve you. An enemy's spirituality comes back at half speed, and its intuition is silent. | `foolPermissionSpiritWorld` |
| **Fooling** | 0 | Every enemy has at least one eye closed, and no thinking opens the last one. True sight, divination and every sense for danger show it what you like. Nobody else's lies work on you or your friends. | `foolPermissionFooling` |
| **Grafting** | 1 | What enemies have tied together comes apart: reflected damage, shared damage, blows that are passed on. At Sequence 0 homing shots of enemies lose their target, their beacons and auras help nobody but themselves, and every fifth blow meant for you lands on somebody else. | `foolPermissionGrafting` |
| **Shapeshifting** | 0 | Nobody changes shape unless you let them. Disguises fall off, and the Mythical Form of a weaker Sequence ends after 3 seconds. | `foolPermissionShapeshifting` |
| **Puppetry** | 0 | Nothing obeys an enemy. Its servants, tamed beasts and puppets stand still, and after 10 seconds they follow you until you leave. | `foolPermissionPuppetry` |
| **The Realm of Mysteries** | 1 | Nothing about you gets out: no enemy sees your name, your health or your Sequence, and no map, compass or divination finds you. At Sequence 0 nobody outside sees or divines what happens within your reach, and no enemy inside can call for help. | `foolPermissionMysteries` |
| **Miracles** | 2 | Whoever escapes death by a totem, a ward or a second life gets up with half a heart and nothing else. At Sequence 0 it does not happen at all, and a friend who dies near you gets up again, once in every Minecraft day. | `foolPermissionMiracles` |
| **History** | 0 | What happened stays happened. No enemy rewinds, undoes or calls back anything. | `foolPermissionHistory` |

## By itself

| Passive | From | What it does |
|---|---|---|
| Feeling for danger | 9 | Half a second before something hits you, the edge of your screen turns yellow on that side |
| A spark between two fingers | 9 | An empty hand lights a candle or a campfire, and paper burns where you put it |
| Acrobat | 8 | Two more hearts, a quarter faster, 8 blocks of falling without a scratch |
| A face that says nothing | 8 | `combat/Information` is blocked for whoever reads you, except friends and Sequence 0 |
| The air pipe | 7 | You breathe under water, 5 blocks deep |
| Soft bones | 7 | Holds (`root/Root`) last half as long, and a web tears after a second |
| Quick hands | 7 | You strike, draw, load and eat a quarter faster, and your steps make no sound when you sneak |

| A good memory | 9 | What lies in which chest, every sign you have read and every place you have been to, written in the guide. Faces from 6, creatures from 3 |
| Who is behind the door | 8 | You see who is behind a wall or a door, 4 blocks deep. 16 blocks from 5, and who was there last from 3 |
| You know everybody | 6 | Look at somebody who wears another face, and you read who it is. Puppets and parasites from 5, every false thing from 2 |
| Half a god | 4 | Four more hearts (7 more than a human at Sequence 4, then 9, 11, 13 and 13), and a fifth of all damage does not get through |
| Fifty heads | 4 | Fear, sleep, charm and madness last a fifth as long, a tenth from 3, and from 2 on nothing takes hold at all |
| Prayers | 3 | Somebody who writes the three lines in the chat is heard by you, in every world from 2 on. You see where they are, and send them the thing in your hand, a card, or yourself for 8 000. Friends only write your name. At 0 you can answer all at once |
| Getting up from the dead | 2 | You die, and 5 seconds later you stand up within 32 blocks of your body with half of your health. Four times, six at Sequence 0; one comes back every Minecraft day, and all on the day you become Sequence 1. Config: `foolReturnsFromTheDead`, 0 switches it off |
| Everything grows back | 2 | 2% of your health every second, 3% at 1, 4% at 0 |
| A weak body | 0 | What hits everything at once (blasts, lightning, storms) does a quarter more to you. This is the one weakness of a Fool |
| Careful what you say | 0 | Rain, sunshine, thunder, flowers, luck, "get well" or "hungry" in the chat simply happens, to you or to whoever you name. Your switch: `/beyonder permission`. The server's: `foolWordsHappen` |

The three lines: "The Fool that doesn't belong to this era", "The mysterious ruler above the gray fog", "The King of Yellow and Black who wields good luck".

At Sequence 0 every enemy within 24 blocks always has one eye closed.

## Becoming stronger

Recipes, rituals and acting are data packs ([ADVANCING.md](../../ADVANCING.md)); every potion also needs the characteristic of its Sequence.

| Potion for | Ingredients |
|---|---|
| 8 | 1 Goat Horn, 1 Rose Bush, 1 Sunflower, 3 Poisonous Potato |
| 7 | 1 Hanging Roots, 1 Ink Sac, 3 Prismarine Crystals, 4 Fern, 1 Firework Star |
| 6 | 1 Mob Head of any kind, 1 Phantom Membrane, 8 Slime Ball, 3 Kelp |
| 5 | 1 Amethyst Shard, 2 Spider Eye, 3 Bone Meal, 1 Ghast Tear, 7 String |
| 4 | 1 Ender Eye, 1 Soul Lantern, 1 Ritual Blood Vial, 1 Birch Log, 1 Glow Berries, 1 Carved Pumpkin |
| 3 | 2 Echo Shard, 1 Heart Of The Sea, 4 Blue Ice, 1 Ritual Blood Vial, 4 different Pottery Sherds |
| 2 | 1 Nether Star, 1 Clock, 1 Ender Pearl, 3 Ritual Blood Vial |
| 1 | 2 Nether Star, 9 Chorus Fruit, 6 Ritual Blood Vial |
| 0 | 3 Nether Star, 1 Dragon Egg |

| Ritual for | Altar rank | What it takes |
|---|---|---|
| 5 | 2 | By the sea, three dolphins within 16 blocks, or somebody of the Tyrant Pathway who sings |
| 4 | 3 | In the last ten minutes one of your puppets or Lies has killed a boss or a Beyonder of Sequence 4 or stronger, and at least 8 villagers or players were watching |
| 3 | 3 | A book that you signed yourself and that has lain somewhere for ten Minecraft days without anybody touching it. It is taken |
| 2 | 3 | Beside you stands a Sniffer that you dug up as an egg and hatched yourself |
| 1 | 3 | A village where nobody lives but your puppets: at least twelve that live and work there, each with a name and a bed |
| 0 | 3 | Since your last potion you have fooled time (Skip the Middle of something that takes a whole day), history (somebody kills the you of an hour ago and believes it was you) or fate (a deadly blow goes to somebody else) |

**What you fooled last stays with you.** As the Fool, Fool Time, Fool History or Fool Fate costs you half, and what it does lasts half as long again.

| Acting at | What counts | Digested |
|---|---|---|
| 9 | Ask the coin, the rod or a dream for somebody who stands beside you | 2% |
| 9 | Feel a danger in time, so that it misses you | 1% |
| 8 | Smile while you have less than a third of your health | 2% |
| 8 | An enemy strikes an image of you | 1% |
| 7 | A Reveal that at least three others are watching | 2% |
| 7 | The same with a figurine in your sleeve | 2% |
| 6 | Be taken for somebody else in a trade, a talk or a night in their house, each face once a day | 2% |
| 5 | Your puppet defeats an enemy while you are more than 32 blocks away | 2% |
| 4 | Somebody runs and doesn't know from what | 2% |
| 3 | Dig up a pottery sherd | 3% |
| 3 | Stand in an old building you have never been in | 3% |
| 2 | Fulfil a wish for somebody else, once for each Wish it was worth | 1% |
| 1 | A whole Minecraft day in which a town of your puppets goes about its life and nobody notices | 3% |
| 1 | A divination about you that fails | 1% |

**The moment somebody becomes the Fool** (`FoolAscension`): for a second everybody within 64 blocks forgets what they were doing, their hands are empty, and every player reads a telegram.

## Against other Pathways

All in `FoolMatchups`; the same holds for creatures.

| Pathway | What is special |
|---|---|
| Visionary | It knows its own thoughts: a False Thought does nothing but close an eye, and your false thought and its suggestion cancel each other |
| White Tower | At your own Sequence three of its eyes close at most |
| Justiciar | A contract finds you under any face |
| Wheel of Fortune, Eternal Edict | You cannot jam the fate of a stronger one, nor of an Eternal Edict of your own Sequence. The Wheel never takes a puppet for alive |
| Death | No figurine saves you from it, and one blow takes a puppet that has no worm in it; it turns on you |
| Red Priest | Its fire and blasts burn paper, so no figurine helps. Any flame of it is one you can jump to |
| Demoness | A figurine catches the curse of a weaker one. Against a strong one you need the fog as well |
| Everlasting | Strikes at an image or a puppet find the real you, whole |
| Chained, Abyss, Patriarch | The same, with half of the blow |
| Second Law | When it strikes an image of you, you rot along for 5 seconds |
| Mother | What she heals opens an eye, and a puppet she heals is alive again and nobody's |
| Tail Devourer | It eats a puppet with a worm in it, and one of your abilities is gone for a minute |
| Door | One of your own Sequence or stronger walks out of No Way Out |
| Error | One of your own Sequence or stronger pockets a third of your cards and paper daggers, and a theft also takes somebody you have called up |
| Sun | Within 16 blocks of it your Lies last half as long |
| Darkness | A stronger one slips into a follower of its own Pathway that you have called up |

## Creatures

Each can be beaten by noticing one thing.

| From | What it does | What you learn |
|---|---|---|
| 9 | It draws a card and shows it to you for 1.5 seconds before it throws | Read the card. When it shows the Sun, stand in water |
| 8 | Hurt, it stands there and laughs, and nothing hurts it | Do not strike the one who laughs. The bill comes in four seconds |
| 7 | You hit it, and it was paper. A second later fingers snap behind you | Paper burns: set it on fire first |
| 6 | A villager waves at you. It wipes faces as soon as it fights | Your wolf growls at it, and it has nothing to sell |
| 5 | You get slower and do not know why: it takes your threads, or pulls one | Look for the one who holds their hand as if there were strings in it. Until you find them, let something hurt you |
| 4 | Hurt, it changes places with somebody of its own side | Strike the one who stands there now |
| 4 | The lamps flicker, and your friend strikes you | Leave the light |
| 4 | It opens its sleeve | Do not stand in front of it |
| 2 | A shadow falls on you: a whale, a train, a piano | Step aside, and look up |
| 3 | What you have suffered lately opens again | Heal, or stay out of its sight for a while |
| 3 | The last three bosses you have killed step out of the fog, all gray | Last two minutes. They have a third of their strength |
| 3 | Fog in which you see 3 blocks | Walk out of it, always in one direction |
| 3 | Below half of its health it has a second life | 30 seconds, then it is over |
| 2 | A piece of the past stands around it | A roof helps in the harbour, a lamp in the City of Silver, and outside nothing happens at all |
| 1 | A curtain falls around you | Strike whoever has drawn it. It falls with them |
| 1 | What was alive once grabs you: wood, leather, bones | Fight it on stone |
| 7, 4 | It reveals and lays thoughts into heads whose eyes are closed | Stand still and think |
| 2 | It jams whether you hit | Wait it out |
| 1 | No Way Out | Stop running |
| 0 | Below half of its health it becomes a star | One blow of a quarter of its health puts it out |
| 4 | Hurt, it falls apart into worms | Keep 12 blocks away until it is over. It is weak afterwards |
| 2 | It dies and gets up near its body, with half of its health | Four times. The fifth time it stays down |
| 0 | You stand in a hall full of people, and all of them attack you | All except one. Strike the one who only watches |

## Numbers

| | 9 | 8 | 7 | 6 | 5 | 4 | 3 | 2 | 1 | 0 |
|---|---|---|---|---|---|---|---|---|---|---|
| Lies at once |  | 1 | 2 | 3 | 4 | 6 | 8 | 10 | 12 | 16 |
| Throw a Card: damage | 4 | 5.5 | 8 | 11 | 15 | 19 | 25 | 32 | 40 | 50 |
| Price | 30 | 45 | 120 | 320 | 800 | 1500 | 2700 | 4000 | 5500 | 7500 |
| Paper Daggers: how many |  | 2 | 3 | 3 | 4 | 5 | 6 | 8 | 9 | 10 |
| Damage of each |  | 5 | 5 | 8 | 9 | 10 | 12 | 12 | 14 | 16 |
| Price |  | 100 | 250 | 700 | 1800 | 3600 | 6800 | 10000 | 14000 | 18500 |
| Air Bullet: damage |  |  | 9 | 14 | 19 | 30 | 46 | 62 | 80 | 104 |
| Reach |  |  | 40 | 64 | 64 | 64 | 128 | 128 | 128 | 128 |
| Price |  |  | 150 | 400 | 900 | 2600 | 5200 | 8000 | 11000 | 15000 |
| Reveal: damage |  |  | 6 | 8 | 11 | 15 | 21 | 29 | 38 | 50 |
| and for each closed eye |  |  | 4 | 5 | 7 | 10 | 14 | 19 | 25 | 35 |
| Price |  |  | 260 | 800 | 2200 | 5000 | 9000 | 14000 | 19000 | 26000 |
| Wipe the Face: damage | | | | 15 | 20 | 27 | 37 | 50 | 66 | 88 |
| Price | | | | 650 | 1500 | 3200 | 5800 | 8500 | 11500 | 15000 |
| Pull a Thread: damage | | | | | 22 | 30 | 41 | 56 | 76 | 102 |
| Price | | | | | 1600 | 3400 | 6200 | 9500 | 13000 | 17000 |
| Let Them Out: damage | | | | | | 36 | 50 | 68 | 92 | 124 |
| Price | | | | | | 4500 | 8000 | 12000 | 16000 | 21000 |
| Old Wounds: damage | | | | | | | 45 | 61 | 83 | 112 |
| of what they have suffered | | | | | | | .3 | .35 | .4 | .5 |
| Price | | | | | | | 9000 | 13000 | 18000 | 24000 |
| Borrow from Yesterday: times a day | | | | | | | 10 | 12 | 15 | 20 |
| Struck by a Miracle: damage | | | | | | | | 90 | 120 | 160 |
| Price | | | | | | | | 16000 | 22000 | 30000 |
| No Distance: damage |  |  |  |  |  |  |  |  | 85 | 115 |
| Price |  |  |  |  |  |  |  |  | 17000 | 23000 |
| Figurines in the sleeve |  |  | 2 | 3 | 4 | 6 | 8 | 10 | 12 | 16 |
| Flaming Jump: blocks |  |  | 30 | 40 | 50 | 256 | 1000 | 1000 | 100000 | 100000 |
| What is left of the bill of a Smile |  | .8 | .7 | .6 | .5 | .4 | .3 | .2 | .1 | 0 |

Everything else: 15% more damage, 10% more reach and 10% more time for each Sequence above the one it opened at. Prices never fall below a fiftieth of the bar (a twentieth once an ability has changed its form); the direct attacks have their own. One blow takes at most half of a player's full health, three quarters from Sequence 2 on. Players and bosses are held half as long, and nobody falls for the same hold twice within 6 seconds.

## How everything grows


**Lies and eyes**
- 8: Your first Lie. Your Smile closes eyes too.
- 7: All five eyes can close. Your Lies have colours, sounds and smells.
- 6: Three Lies at once.
- 5: Four Lies at once.
- 4: What one of them believes is true for every enemy who can see it. Six Lies at once.
- 3: Eight Lies at once.
- 2: The world believes along: a painted wall stops arrows, and your friends can stand on it. Ten at once.
- 1: Walking away from your Lies opens no eye any more. Twelve at once.
- 0: One eye of every enemy near you is always closed, and a Lie needs no believer if you pay three times the price. Sixteen at once.

**Throw a Card**
- 8: It bends up to 30 degrees toward whoever you look at, around a shield too.
- 7: You see the next two cards: a tap throws the first, holding the key throws the second.
- 6: Whoever it hits believes that somebody else threw it.
- 5: It hangs on a thread and comes back into your hand, through everybody in the way, for half of the damage.
- 4: Every third card pulls a second one along, for free.
- 3: The card you threw before comes true once more, half as strong.
- 2: Once in every deck you say which card comes next: pick it in the list.
- 1: It leaves your hand and is in its target. No flight, no line of sight, 64 blocks.
- 0: It comes true for every enemy within 8 blocks of the target.

**Spirit Vision**
- 7: It also shows what is magical, such as enchanted things and sealed artifacts, through the lid of a chest.
- 5: You see the threads of everybody, so nobody is invisible to you.
- 4: It never runs out: one press switches it on or off.
- 2: A pale image of everybody shows you where they will be a second from now.

**Flip a Coin**
- 8: It takes no time any more, so you can do it in the middle of a fight.
- 7: It knows two more questions: is this magical, and is this somebody a Beyonder?
- 5: It tells you whether you can win. When it stays on its edge, it will be close.
- 4: It says more than yes or no: who, what or where.
- 3: Has anybody been here today, and did somebody die here?
- 2: You can turn it over: use it again right after it has fallen, and the other answer is the right one. Each question once a day.
- 0: It always falls the way you say: it turns itself over whenever that is good for you.

**Dowsing Rod**
- 8: It pulls while you run, and harder the closer you get.
- 7: Say "lost", and it finds what you have lost.
- 6: It finds people.
- 5: A black thread leads you there.
- 3: Say "was" and a name, and it finds the place where one was that no longer exists.
- 2: It reaches through the whole world.
- 1: What lies in the open where it points comes to you.
- 0: What you name exists. If there is none, fate has put one where the stick points, as long as it is something that grows or lies around in the world.

**Dream Divination**
- 6: When you dream about somebody, you see through their eyes.
- 4: It takes no longer than a coin that falls.
- 3: It goes back a whole Minecraft day.
- 2: You dream with open eyes, about three things at once: the last three you picked.

**Jam Fate**
- 1: Two things at once, the last two you picked, and nothing cleanses it.
- 0: It takes everybody within 16 blocks of the target.

**Walk in the Spirit World**
- 1: You walk with your body, and step out wherever you like.
- 0: You take everybody within 4 blocks along whether they like it or not, and in there everything you do is half as strong again.

**Paper Daggers**
- 7: Any weapon: within 3 blocks they are a cane that knocks the enemy 4 blocks back, and thrown from above they are bricks that daze it for half a second.
- 6: Nobody raises a shield against a sheet of paper.
- 5: They fly back into your sleeve and cut whoever is in the way for half.
- 4: They turn into paper birds, and each looks for an enemy of its own.
- 3: 3 seconds later every cut opens again, for a third.
- 2: One of them always gets through, whatever is in the way.
- 1: They leave your sleeve and arrive, from every side at once.
- 0: Every Lie of yours within 48 blocks throws one more, five at most.

**Smile**
- 7: If your Reveal hits somebody before the show is over, they pay half of the bill.
- 5: A puppet pays the bill, if one is near you.
- 3: You can pay the bill 30 seconds later: sneak while the show ends.
- 2: Friends beside you smile along.
- 1: Whoever struck you last pays the bill.
- 0: There is no bill any more.

**Somersault**
- 7: When somebody strikes the image, it bursts into confetti and blinds them for a second.
- 6: The image wears the face of a creature you know: the last one you looked at.
- 5: It leaves two images.
- 4: 12 blocks, and a second one in the air.
- 3: For 4 seconds you can go back to where you began: sneak in the air or use it again while you look at the ground.
- 2: You land wherever you look within 24 blocks.
- 1: Its end is tied to its beginning: look at an enemy, and you are there, strike, and never left.
- 0: It leaves an image for every enemy who saw it.

**Paper Figurine**
- 6: It talks and behaves like you. Three fit into your sleeve.
- 5: It hangs on a thread: it goes where you look.
- 4: It can look like anybody: like the friend you look at.
- 3: It also takes what holds and curses you, and one sits in your chest in place of your heart: what kills others outright hits paper.
- 2: Your friends can carry one too: look at them.
- 1: Its death counts as yours: your enemies lose you for 30 seconds.
- 0: When you die, you get up as one that stands nearby, once a minute.

**Illusion**
- 6: The picture goes along with whoever it is meant for.
- 5: A Crowd: ten strangers stand between you and them, and each strikes once.
- 4: As large as a house and louder than thunder.
- 2: The End of the World: the sky comes down.
- 1: It can be tied to a creature: paint it on somebody, and it stays with them.
- 0: Somebody you made up. True at once for three times the price, and for five times it stays for good.

**Hide a Thing**
- 6: It hides a friend who stands still.
- 5: It hides your puppets.
- 4: A whole house.
- 3: No divination finds it.
- 2: It lasts until somebody touches it, or until you take it back.
- 1: What cannot be seen cannot be touched either.
- 0: Everybody forgets that it was ever there: creatures leave what you hide alone for good.

**Reveal**
- 6: The one who bows is a Lie, and you step out of another one of yours.
- 5: A creature that dies of it gets up once more and fights for you for 10 seconds.
- 4: Every enemy within 6 blocks of it that has a closed eye takes half.
- 3: Nobody remembers that it was you, and creatures do not turn on you for it.
- 2: No totem and no ward saves anybody from it.
- 1: No line of sight, anywhere within 64 blocks.
- 0: Only one eye opens again.

**False Thought**
- 3: Everybody within 8 blocks of the target thinks the same.
- 2: It stays in a creature for a Minecraft day.
- 1: It can be laid on a thing: look at a block, and whoever touches it thinks it.
- 0: Everybody who can see you thinks it.

**Air Bullet**
- 6: A rifle: 64 blocks, and through the first enemy into the next.
- 5: A steam rifle: it breaks shields and throws whoever it hits 3 blocks back.
- 4: A cannon: it bursts and hits everybody within 3 blocks.
- 3: Coastal artillery: 128 blocks far, 5 blocks wide, and you choose how strong it is.
- 2: It bounces off walls twice, and each time it finds another enemy.
- 1: It starts one step away from its target, on the side it is not looking at.
- 0: One snap, and every enemy in sight gets a shot of its own.

**Damage Transfer**
- 6: It brings back 60%.
- 5: The whole wound goes to a puppet, if you have one.
- 4: Or onto a paper figurine, and now sicknesses and poison go as well.
- 3: Curses go too, and a third of every blow before it lands.
- 2: It works on friends from 16 blocks away.
- 1: Half of the wound goes to an enemy.
- 0: All of it goes back to whoever did it, but a wound that took more than half of your health is too big for your hand.

**Flaming Jump**
- 6: You can stay in the fire for 5 seconds before you come out.
- 5: You take a friend by the hand.
- 4: 256 blocks, and any fire you lit yourself will do, seen or not.
- 3: 1000 blocks, and it brings you things as well.
- 2: You strike out of the flame: your next blow does half as much again.
- 1: Any flame in this world that you have ever seen.
- 0: It is enough that a fire once burned there.

**Control Flames**
- 6: You pull the fire out of somebody who burns and throw it on, 8 damage.
- 5: A ring of fire goes with you.
- 4: You need nothing that burns: flames come out of the air.
- 3: Where it has burned before, it burns again.
- 2: It burns only those you want to burn.
- 1: Fire and frost change places: your flames freeze, and water burns.
- 0: Every flame obeys you, whoever lit it.

**Sleight of Hand**
- 6: What you hold and what an enemy holds change places for 10 seconds.
- 5: It reaches into closed chests, and nobody hears it.
- 4: Two enemies change what they are holding.
- 3: Whatever you once held is in your hand again for five minutes, even if it broke long ago.
- 2: You pull any ordinary thing out of your sleeve for five minutes.
- 1: Not the things change places but what they can do, for a minute.
- 0: What you exchange stays exchanged.

**Two Places**
- 0: Five at once, into other worlds, until you untie them.

**No Way Out**
- 0: Look at an enemy, and it is tied to them: all their ways lead to you.

**Skip the Middle**
- 0: The life of an ordinary creature: it was born, and it is dead.

**Another Target**
- 0: All enemies you can see at once.

**Lend a Concept**
- 0: To a whole place too, when you look at the ground, and a stone in your hand takes somebody's Permission away.

**No Distance**
- 0: A second later it strikes once more for half, and then for a quarter.

**Take a Face**
- 5: You move and behave like them, so pets, golems and guards do not notice a thing.
- 4: Any beast that is about your size, and you can do what it does: you smell like a wolf, fall like a cat and run like a horse.
- 3: Any creature at all, and about half of what it has works: the wings of a Phantom, the gills of a fish.
- 2: For 3 Wishes even the Mythical Form of another Pathway, for 30 seconds.
- 1: Also something that never lived, such as a statue or a door: look at a block while you open the list.
- 0: The world believes it too, and the pets and beds of the other one are yours.

**No Face**
- 5: You grow false eyes where there were none. Nobody gets behind you, and whoever aims at your eyes hits nothing.
- 4: Your bones go as well, and you fit through a gap half a block wide.
- 3: Divination finds nobody either.
- 2: You give yourself new limbs, and every second a tenth of your health comes back.
- 1: You have no weight, no smell and no shadow, and nobody hears you.
- 0: Nobody remembers that they ever fought you.

**Wipe the Face**
- 5: Its mouth goes too: it says and casts nothing.
- 4: Its name: its own friends do not know it any more.
- 3: Its shape: disguises fall off, and so does the Mythical Form of anybody who is not stronger than you.
- 2: Its hands: it strikes half as hard, and neither draws, blocks nor eats.
- 1: The one beside it as well.
- 0: Itself: it forgets who it is, and its strongest ability is gone for 10 seconds.

**Give a Face**
- 3: It works on enemies too, and their friends strike at them.
- 2: A whole group at once.
- 1: To things as well: a chest looks like a stone, and a stone like a guard.
- 0: It stays, and a creature that wears it for a minute becomes what it looks like.

**Small as a Bookmark**
- 2: You leap out of a pocket, and your next blow does twice as much.
- 1: As flat as a shadow on the wall, for as long as you like.
- 0: You can do it to an enemy, who spends 5 seconds between the pages of your book.

**Body and Spirit**
- 0: Your hand is a body while the rest of you is a spirit, so you can strike.

**Your puppets**
- 5: One, and three once the potion is digested. Up to 100 blocks away: after ten minutes farther than that they fall over dead.
- 4: 8, up to 256 blocks away. They get 15% stronger with every Sequence.
- 3: 12, up to 1000 blocks away.
- 2: 20, anywhere in this world.
- 1: 30, in other worlds too.
- 0: 40, anywhere.

**Take the Threads**
- 5: 8 blocks. In your hand after 5 seconds, yours after 30.
- 4: 24 blocks, 3 and 15 seconds, from three enemies at the same time.
- 3: 32 blocks, 2 and 10 seconds, through walls.
- 2: 48 blocks, 1.5 and 5 seconds, from eight at once.
- 1: 64 blocks, 1 and 3.5 seconds, and pain does not tear them any more.
- 0: 96 blocks. It is enough that you look at them.

**Pull a Thread**
- 4: You tie a knot: the next enemy within 6 blocks takes the same, and for 4 seconds the two cannot get more than 4 blocks apart.
- 3: It flies where you look, up to 16 blocks.
- 2: Eight enemies at once.
- 1: Leather, wood, bone and string were alive once: its own boots, bow and shield turn on it, for a third on top.
- 0: You cut: an ordinary creature falls over dead, players and bosses cannot lift their arms for 2 seconds.

**Give an Order**
- 4: Three new ones: Speak, Take, Dress up.
- 2: Work: each gets a trade, a bed and a day like everybody else's.
- 1: Be me: they use your abilities without a worm.
- 0: You can say one word to a creature that is not yours, and it obeys for 5 seconds.

**Through Its Eyes**
- 4: It tells you what it knows, such as where its camp is and who sent it.
- 3: From any distance.
- 2: All of them at once, as lights in the dark.
- 1: What happens to the puppet no longer hurts you.
- 0: You are all of them at once, and cast from every one.

**Worm of Spirit**
- 3: 8 worms, and they bring your abilities of Sequence 4 too.
- 2: 20 worms, and a puppet that has one gets up again once.
- 1: No puppet needs one now, so a worm makes it twice as strong instead.
- 0: A puppet that has one uses your abilities as well as you do.

**Change Places**
- 3: It happens by itself when a blow would kill you, for three times the price.
- 2: With any of your Lies as well.
- 1: It takes wounds and curses along, and leaves them there.
- 0: With whoever you look at, or two enemies change with each other.

**Old Threads**
- 0: On a battlefield everybody gets up who ever died there.

**Something Is Wrong**
- 3: Whoever runs away from it takes it along.
- 2: Every fourth ability in there goes wrong as well.
- 1: It stays at a place for a whole Minecraft day, and then the house is haunted. Three places at once.
- 0: It takes a whole village, and it looks back.

**Let Them Out**
- 3: Six hundred of them come out on all sides at once, 12 blocks far.
- 2: They have arms. Tentacles that nobody sees drag everybody to you and hold them for a second.
- 1: They lay threads. A creature that dies of them gets up as your puppet, if you have room for one.
- 0: You are in every one of them: use it once more within 3 seconds, look at the ground up to 32 blocks away, and you stand up there.

**Go Unseen**
- 3: It lasts until your third blow.
- 2: It covers friends beside you.
- 1: Nobody but your friends hears what you say either, not even gods whose name you speak.
- 0: Look at the ground, and you hide the place instead: 5 minutes, 16 blocks around, and nobody finds the way there.

**Grant a Wish**
- 1: You can hold 18 Wishes. Your puppets see wishes too, and fulfil them for you.
- 0: You can hold 36. You hear the wishes of everybody who prays to you, however far away.

**Make a Wish**
- 1: Everything costs 1 Wish less, but at least 1.
- 0: Two at once, and when one twists, it twists against your enemies.

**Struck by a Miracle**
- 1: You are shown two and take one: a tap takes the first, holding the key the second.
- 0: Somebody who saw it will tell the story, and that is worth a Wish to you.

**The Curtain**
- 0: It opens into your kingdom: a palace in the gray fog with nothing in it but rooms and doors, for two minutes. Everybody within 32 blocks is inside, and they have to find you.

**Borrow from Yesterday**
- 2: 12 times a day, and a friend you look at can borrow from their own.
- 1: 15 times a day, and the next ability you have already used today is free.
- 0: 20 times a day, and from tomorrow as well. That is twice as much, but tomorrow you will have a tenth less.

**Call It Up**
- 2: 9 at once, 3 of them bosses or angels.
- 1: They come with a mind of their own, fight cleverly and answer one question: touch them.
- 0: For 60000 one of them stays for good, as if it had never died: look at it and use this once more. A dog that you lost comes home.

**Hide in the Fog**
- 2: Curses lose you in there.
- 1: You come out wherever you look, within 64 blocks.
- 0: You can leave an enemy in there for 10 seconds.

**Fog and Frost**
- 2: People walk through it whom you have fought, and whoever sees one closes an eye.
- 1: Whoever teleports out of the fog comes out in it.
- 0: It covers a village, and whoever dies in it can be called up at once.

**Old Wounds**
- 2: They remember how. The fire burns again, the poison poisons again, the broken leg is broken again.
- 1: They can be given away: the wounds of whoever has suffered most open on the one you look at.
- 0: All the way back. It counts everything since the fight began, and what has healed opens too.

**A Scene from the Past**
- 1: The people of that time are there too, and they are on your side.
- 0: Two at the same time.

**Feeling for danger**
- 8: A whole second, and deep falls too.
- 5: You also feel who is about to do it.
- 2: You see it as a pale line in the air before it happens.
- 0: Nothing that means you harm comes as a surprise: from 32 blocks away, two seconds before.

**A spark between two fingers**
- 7: Control Flames takes over.

**Acrobat**
- 7: 12 blocks.
- 6: One more heart, and blows and shots 10% stronger.
- 5: 20 blocks.
- 4: No fall hurts you, and Half a god takes over.

**A face that says nothing**
- 1: Not even a god knows what you think.

**The air pipe**
- 6: 20 blocks.
- 5: 60 blocks.
- 4: As deep as you like.

**Soft bones**
- 5: A quarter as long.
- 3: Not at all.

**Quick hands**
- 4: Nobody hears your steps when you walk either.
- 1: Half as fast again.

**A good memory**
- 6: Every face.
- 3: Every creature you have ever met. That is why you can call them up.

**Who is behind the door**
- 5: 16 blocks deep.
- 3: Also who was there last.

**You know everybody**
- 5: Puppets and parasites too.
- 2: And whatever is not what it looks like.

**Half a god**
- 3: Two more hearts.
- 2: Two more hearts.
- 1: Two more hearts.
- 0: No more: the body of a Fool is the weakest among the gods.

**Fifty heads**
- 3: Six hundred: a tenth as long.
- 2: Five thousand, and nothing takes hold of all of them.

**Prayers**
- 2: In every world, and you hear what they wish for.
- 0: You can answer all of them at once.

**Getting up from the dead**
- 1: All of them are back on the day you advance.
- 0: Two more.

**Everything grows back**
- 1: 3% a second.
- 0: 4% a second.

**Mythical Form**
- 3: For 60 seconds. You are in three heaps at once: sneak, and you go to the one you look at. As long as one of them is left, you do not die.
- 2: For 90 seconds, complete and three blocks tall. No madness any more. Its tentacles drag every enemy within 10 blocks closer and take threads while you do something else.
- 1: For 2 minutes, behind a curtain: nobody farther than 12 blocks away can aim at you, and every enemy behind it closes an eye every 6 seconds.
- 0: As long as you like. Every 3 seconds a hem of the cloak does a trick by itself: a card, an Air Bullet, a thread. All your Lies are you, and whoever looks at you loses an eye every 2 seconds.

## Where it differs from the design

- A trick closes an eye of the same mind at most once every few seconds, so many small hits do not close all five at once.
- Sleight of Hand: at 7 and 6 a chest counts as open for 30 seconds after you have opened it. Sealed artifacts and what clings to a hand are never swapped, and only vanilla things that can wear out are remembered as "once held".
- Turning over "Can I win against this one?" makes one of the two take a quarter more damage for a while.
- Lies and false thoughts work on players, each with a switch in the config: `foolLiesFoolPlayers`, `foolThoughtsFoolPlayers`.
- A figurine that you put down wears the face of a friend if you have just looked at one, otherwise yours.
- From Sequence 3 on a third of a blow is moved before it lands, once every 2 seconds.
- The paper heart in your chest grows back in 10 minutes.
- At Sequence 0 Two Places stays until you untie it (look at it and use the key), or until the server stops.
- Another Target: until you choose something else, their blows go back to themselves.
- Lend a Concept on a player with a Permission needs a stone in the hand; an idea on the ground at Sequence 0 covers 8 blocks and works again every second.
- A web is slipped by tearing it.
- "Your puppets" in keys 1 to 3 means anything `status/Marionette` holds for you, so summoned helpers count as well.
- Take a Face at Sequence 2: the Mythical Forms of eleven Pathways can be had (`status/LentForm`), at your own Sequence. Those of the others have no form that can be put on from outside yet; one more is one line.
- Grant a Wish: at most six stars at once, and fulfilling something in the world earns only after you have read it.
- "It had never been broken" leaves out what you or your friends have broken yourselves, or everything you dig would be there twice. Chests come back empty. The world remembers 20 000 blocks, and only since the server started.
- "This place were smaller": what is big gets a quarter as big. The land stays as it is.
- "I were more than I am" at Sequence 0 is a quarter more damage. When a wish twists at Sequence 0, every enemy within 32 blocks closes two eyes and is weaker for 20 seconds.
- Something Is Wrong stays for a day from Sequence 1 on, at three places at most, and is over when the server stops.
- Go Unseen at Sequence 0 hides the place when you look at the ground, otherwise you.
- The kingdom stands high over the place you are at, and it is over early when nobody hostile is left in it, when you die, or when you use the key once more. Creatures try a door every five seconds.
- When you hold as many puppets as you can, nothing is taken; no older one falls over for it. Let one go first (Give an Order).
- Let go, a puppet falls over dead. The wiki calls it dead for all intents and purposes.
- Through Its Eyes: whoever destroys the body you left behind throws you back into it and halves your health. Beyond Sequence 1 other worlds are open too.
- With a worm the keys 1 to 5 come out of the puppet you steer, if it is something a puppet can do (`PuppetPowers`); everything else is cast by you.
- Change Places: "without what you wear" means that you and the puppet exchange armour.
- Old Threads at Sequence 0 remembers the last 600 deaths since the server started, and 20 get up at once. No boss.
- Call It Up: things are tools, weapons, armour and sealed artifacts. They come back as they were made, with their enchantments, name and trim, but with nothing inside and nothing learnt. The ender dragon stays where it is (tag `fool_never_called_up`), and those called up do not count toward your Lies.
- A Scholar of Yore among the creatures falls back on what you have killed lately when it does not know three bosses of yours.
- Hide in the Fog: "whoever knows that piece of history" is a Scholar of Yore who has hidden in the same 64 blocks before.
- Fog and Frost: your friends see no farther than anybody else, but it does not hurt them.
- Old Wounds opens only what has not healed until Sequence 0. From Sequence 1 on it takes the wounds of whoever has suffered most within 32 blocks by itself.
- Before the land rose: the water fills the ground, 6 blocks deep, it does not stand on it.
- Your own scene leaves out chests, signs and bosses, and the creatures in it are only looks.
- What hurts by the second in a place does not push anybody (`FoolPathway.How.STILL`), or it would carry them out of it.
- A place you change lets nothing in it change for good: every block is back after the minute, or when the server stops.
- Destiny: only good luck is forbidden to enemies. Whoever wants to be unlucky may be.
- Spirits, Vexes and Allays serve you by choosing your enemies, not by following you.
- Mysteries: a name, health and Sequence are hidden through `combat/Information`.
- The book for the ritual to Sequence 3 has to have been seen in an inventory once after it was signed: the ten days count from the last time somebody carried it, in a chest, a frame or a lectern.
- For the ritual to Sequence 2 you have to be online when the egg hatches.
- Fate is fooled when Another Target, Something Is Wrong or a Smile turns a deadly blow aside. Crops that were just sown count as a whole day for Skip the Middle.
- The beds of the puppet town are counted in the village, one for each puppet; nobody checks who sleeps in which.
- Chosen History: Fool History goes back 15 seconds instead of 10 for your health.
- Error pockets a third of what you throw, not all of it.
- Careful What You Say listens for whole words in English. One more word is one line.

## Tests

`./gradlew runGameTestServer -PonlyTests=fool_pathway_*` (68 for keys 1 to 3 in `FoolKeysGameTests`, 17 for key 4 in `FoolShapesGameTests`, 27 for key 5 in `FoolPuppetsGameTests`, 33 for key 6 and the lent forms in `FoolMysteriesGameTests`, 38 for key 7 in `FoolHistoryGameTests`, 36 for what ties it together in `FoolTogetherGameTests`, 6 for models and pictures in `FoolModelGameTests`). `everything_at_<n>` casts all that is known at a Sequence, one after the other. Each test needs its file in `data/circle_of_inevitability/test_instance/`. At Sequence 0 enemies near the player always have one eye closed, so a quarter of their blows goes past: do not count on one that hits.

## One more of something

| One more | What to write |
|---|---|
| Ability | Its cast (it returns `AbilityWheel.Result`), a line in a key in `FoolPathway`, one in `FoolGrowth`, an icon `ability_menus/fool_pathway/<id>` |
| Step at a Sequence | One `.at(...)` in `FoolGrowth`, and what it does in the ability |
| What a card does | One `card(...)` in `Deck` |
| Question for the coin | One `ask(...)` in `Coin` |
| Dream, jam, light, sentence | One line in the enum in `FateFx`, one in `SAYS`, and its block in the class |
| Picture, thought | One line in `FoolingFx.Picture` or `Thought`, and one `paint(...)` in `Painting` or `think(...)` in `FalseThought` |
| Sleight of hand | One `trick(...)` in `SleightOfHand` |
| Something that can be skipped | One `skip(...)` in `SkipTheMiddle` |
| Idea | One value in `GraftFx.Idea`, one line in `SAYS` and one case in `LendAConcept` |
| What a face gives | One `gift(...)` in `TakeAFace` |
| Place | One value in `FacesFx.Place` and one `place(...)` in `ChangeThePlace` |
| Order for puppets | One value in `ThreadsFx.Order` and one `order(...)` in `Orders` |
| Something others wish for | One `want(...)` in `GrantAWish`; given by hand: one line in `GIFTS`; picked by players: one in `OWN` |
| Wish of yours | One value in `MysteriesFx.Wish` and one `wish(...)` in `MakeAWish` |
| Miracle | One value in `MysteriesFx.Miracle` and one `miracle(...)` in `StruckByAMiracle` |
| Door of the kingdom | One value in `KingdomFx.Door` and one `behind(...)` in `Kingdom` |
| Building of the city | One method and one line in `City` |
| Mythical Form that can be lent | One line in `status/LentForm` |
| Piece of the past | One value in `HistoryFx.Scene` and one `scene(...)` in `Scenes` |
| Depth of the fog | One value in `HistoryFx.Depth` and one line in `HideInTheFog.DEPTHS` |
| Question for whoever you call up | One line in `CallItUp.QUESTIONS` |
| What a wound remembers | One value and one line in `combat/Wounds`, one line in `OldWounds.AGAIN` |
| Trade for puppets that work | One line in `Orders.TRADES` |
| Word for a strange creature | One line in `GiveAnOrder.WORDS` |
| Ability a puppet can use | One `power(...)` in `PuppetPowers` |
| Permission, or what one forbids | One line each in `Authority` and `FoolPermissions`, and a question `binds(you, who)` where it matters |
| Something a Mythical Form does | One line in `FoolForms.second`, a trick for the cloak in `HEMS` |
| Word that simply happens | One `say(...)` in `CarefulWhatYouSay` |
| Answer to a prayer | One line in `Prayers.ANSWERS` |
| Something to remember | One value in `GoodMemory.Kind` |
| Ritual, potion, way of acting | A file ([ADVANCING.md](../../ADVANCING.md)); a deed is `Acting.did(...)` in `FoolDeeds` |
| Special against a Pathway | One method in `FoolMatchups` and one call; blows that find you: one entry in `FINDS_YOU` |
| Passive | One line in `FoolPassives.tick`, one in `FoolGuide` |
| Creature | One `register(...)` in `FoolMobs` |
| What a sleeve holds, what fate puts, who has instinct, what is a machine, who is never called up | One line in a data pack tag: `fool_sleeve_holds`, `fool_fate_can_put` (items), `fool_instinct`, `fool_machines`, `fool_never_called_up` (creatures) |

The guide shows gifts of a face, places, orders, words, wishes, miracles, doors, cards, questions, dreams, lights, pictures, thoughts, tricks and ideas by itself.
