# Fool

What you say becomes true as soon as somebody believes it. A Fool does not win because they are stronger. They win because their enemies are wrong.

Code: `blasphemy_slate/beyonder_characteristics/fool_pathway/`. Looks and sounds: [EFFECTS.md](EFFECTS.md), models: [MODELS.md](MODELS.md). It is not the Miracle Invoker, which is the old Pathway of this name (`beyonder_characteristics/miracle_invoker/`, renamed on 2026-12-31; worlds hand themselves over, see `PathwayNames`).

Play it: `/beyonder pathway @s "Fool"`, `/beyonder sequence @s 0`. Sneak + a key opens the list, the key alone repeats the pick. In game `/beyonder` has a page for it (`FoolGuide`). There are no cooldowns; between two casts of a held key are 8 ticks.

**Built:** the five eyes, Lies, keys 1 to 3 at every Sequence from 9 to 0, what works by itself from Sequence 9 to 7 on, and the creatures for these keys. **Not yet:** keys 4 to 7, the Permissions, the other passives, the Mythical Forms, potions, rituals and acting, what is special against other Pathways. The design's "Ideas that would fit well" are not to be built unless they are asked for.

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
| By itself, Sequence 9 to 7 | `FoolPassives` |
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

At Sequence 0 every enemy within 24 blocks always has one eye closed.

## Creatures

Each can be beaten by noticing one thing.

| From | What it does | What you learn |
|---|---|---|
| 9 | It draws a card and shows it to you for 1.5 seconds before it throws | Read the card. When it shows the Sun, stand in water |
| 8 | Hurt, it stands there and laughs, and nothing hurts it | Do not strike the one who laughs. The bill comes in four seconds |
| 7 | You hit it, and it was paper. A second later fingers snap behind you | Paper burns: set it on fire first |
| 7, 4 | It reveals and lays thoughts into heads whose eyes are closed | Stand still and think |
| 2 | It jams whether you hit | Wait it out |
| 1 | No Way Out | Stop running |
| 0 | Below half of its health it becomes a star | One blow of a quarter of its health puts it out |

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
- 4: No fall hurts you.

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
- "Your puppets" in these keys means anything `combat/Marionette` knows until key 4 is built.

## Tests

`./gradlew runGameTestServer -PonlyTests=fool_pathway_*` (68 for the keys in `FoolKeysGameTests`, 6 for models and pictures in `FoolModelGameTests`). `everything_at_<n>` casts all that is known at a Sequence, one after the other. Each test needs its file in `data/circle_of_inevitability/test_instance/`. At Sequence 0 enemies near the player always have one eye closed, so a quarter of their blows goes past: do not count on one that hits.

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
| Passive | One line in `FoolPassives.tick`, one in `FoolGuide` |
| Creature | One `register(...)` in `FoolMobs` |
| What a sleeve holds, what fate puts, who has instinct, what is a machine | One line in a data pack tag: `fool_sleeve_holds`, `fool_fate_can_put` (items), `fool_instinct`, `fool_machines` (creatures) |

The guide shows cards, questions, dreams, lights, pictures, thoughts, tricks and ideas by itself.
