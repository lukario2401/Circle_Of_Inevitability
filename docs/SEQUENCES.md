# Sequences, Pathways, digestion

The progression system, Lord of the Mysteries style. Potions, ingredients, rituals and acting have their own page: [ADVANCING.md](ADVANCING.md).

## The model

| Word | Meaning | Where |
| --- | --- | --- |
| Pathway | The class a player follows, by its exact name: Wanderer, Error, Justiciar, Fool, Miracle Invoker, Frenzied Mage, Ferry Man, Red Priest, Demoness, Profane Presbyter, Abyss, Mother, Visionary, Sun, White Tower, Moon, Twilight Giant, Left Hand Of Decay, Servant Of Concealment, Darkness, Tyrant, Chained, Duke Of Entropy, Hermit, Paragon, Condenser, Planeswalker, Door, Wheel Of Fortune, Sublunary Eye, Death, Hanged Man, Eternal Aeon, Chaos Mist, Eternal Edict, Second Law, Everlasting, Tail Devourer, Chaos Primogenitor, Patriarch, Black Emperor (`"none"` until one is set). | `SoulCore.getPathway / setPathway` |
| Sequence | 9 (weakest) down to 0 (strongest), stored directly. Everyone starts at 9. | `SoulCore.getSequence / setSequence` |
| Digestion | 0 to 100 percent of the current Sequence. At 100 the player may drink the potion of the next Sequence. | `SoulCore.getDigestion / setDigestion`, `Digestion` |
| Spirituality | The resource abilities spend (was "soul essence"; same numbers, same costs). | `SoulCore.getSpirituality / setSpirituality`, `Spells.paySpirituality` |
| power level | 1 at Sequence 9 up to 10 at Sequence 0 (see the table below). Used only for scaling (Wanderer star cap), never for gates. | `Beyonder.powerLevel` |
| power scale | The multiplier used to scale abilities; equal to the power level at every Sequence (see the table below). | `Beyonder.powerScale` |

All of it is saved in the player's persistent data under the tag `circle_of_inevitability` (keys `pathway`, `sequence`, `digestion`, `spirituality`), which is copied on death (`SoulCore.onPlayerClone`) and saved with the player, so it survives death, respawn and relog. The client gets Pathway, Sequence and digestion (whole percent) through `CSyncPathwayPacket`, sent by `PathwaySync` whenever one of them changes.

Ability gates read naturally: `if (!Beyonder.hasSequence(player, 6)) return;` means "needs Sequence 6 or stronger".

## The numbers of every Sequence

The [White Tower implementation](pathways/white_tower/WHITE_TOWER.md) provides Reading/Ritual Circle (9),
Deduction/Keen Eye (8), Reconstruction/Deductive Strike (7), stored Replication and Analyze (6),
Mirror Curse/Vile Thoughts/Improvise/Living Tome (5), and Golden Armor Art (4). Replication learns
only fully studied powers at the observer's Sequence or weaker. Fate and Cognizing (key 6, from 4)
and Omniscience (key 7, from 2) include the remaining abilities through White Tower (0).

One table in `Beyonder` (`SEQUENCES`, one row per Sequence) holds them. To rebalance a Sequence, change its row there and here.

| Sequence | Power level | Power scale | Max spirituality | Seconds to refill from empty |
| --- | --- | --- | --- | --- |
| 9 | 1 | 1 | 300 | 120 |
| 8 | 2 | 2 | 800 | 90 |
| 7 | 3 | 3 | 1980 | 60 |
| 6 | 4 | 4 | 6400 | 45 |
| 5 | 5 | 5 | 15500 | 30 |
| 4 | 6 | 6 | 32400 | 25 |
| 3 | 7 | 7 | 59780 | 20 |
| 2 | 8 | 8 | 78400 | 15 |
| 1 | 9 | 9 | 86000 | 10 |
| 0 | 10 | 10 | 100000 | 3 |

Every Sequence has its own numbers. Tyrant has new wheel entries at both Sequence 1 and Sequence 0; other pathways may share earlier unlocks.

Where the numbers come from: the old ascension stage ran 1..8. Sequence 9 has the numbers of old stage 1, Sequence 8 of stage 2, down to Sequence 2 with stage 8 (changed on 2026-10-11; before that Sequence 9 and 8 shared the stage 1 numbers). They have been rebalanced since, so the table no longer matches the old stages exactly. The ability gates did not move with them: a gate `stage >= N` is still `Beyonder.hasSequence(player, 9 - N)`.

What Sequence 9 and 8 abilities cost: `LowSequenceCosts` (beside `Beyonder`) holds the tiers every Pathway uses. Sequence 9 (300): light 30, normal 45, heavy 75, great 150. Sequence 8 (800): normal 120, heavy 200, great 600; Sequence 8 abilities that already cost 200 or less keep their own numbers. Change a tier there and every ability in it follows. A new ability takes its cost from a tier, such as `LowSequenceCosts.SEQ9_NORMAL`.

## Required Sequence of every ability key

Keys: G = ability 1, H = 2, J = 3, K = 4, L = 5, N = 6, M = 7 (default bindings).

| Pathway | G (1) | H (2) | J (3) | K (4) | L (5) | N (6) | M (7) |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Abyss | Criminal’s Kit 9 (sneak: Dirty Trick) | Demonic Attribute 8 (sneak: Sink) | Serial Killer 7 (sneak: Devil Worship) | Devil Arts 6 (Hellfire 4, Flames of the Abyss 1) | Desire and Malice 5 (Illusion 4, Malice 2) | Foul Tongue 6 (advanced words 4, Blather 3) | Blood and Filth 4 (blood 2, filth 1, Abyss 0) |
| Tyrant | Harpoon 9 (sneak: Illusory Scales) | Raging Blow 8 (sneak: Wrath; Source of Wrath at 2 with full Rage) | Tides 7 (entries through 3) | Sky 6 (entries through 0) | Thunder 5 (entries through 0) | Voice 5 (entries through 0) | Storm 4 (entries through 0) |
| Wanderer | Star Burst 9 | Dash 8 | Buff 7 | Seal 7 | Transport 7 | Orbital 5 | Cosmic Plague 3 |
| Door | Door 9 (Keyhole, Door Opening, Open Yourself at 9, Peephole 7, Wooden Door 2, Open or Close Everything 0) | The Magician's tricks 8 (list of twelve, all at 8; two in a row are an Act) | Position 7 (list: Slam the Door, Crystal Ball, Interference at 7, Dimension Sight 2, Star Key, Exchange, Same Place, Lost at 1, Where It Was, Where It Will Be, Where Its Mind Is at 0) | Replication 6 (list: Record, Read a Page at 6, Copy a State 4, Replicate a Power, a Person, a Scene at 2, Yourself, an Authority at 0) | Space 5 (list: Blink, Traveler's Door, Coordinate, Invisible Hand at 5, Exile 4, Space Tearing, Wander at 3, Make Them Wander 2, Nine Planets 1, Collapse, Another World, Everywhere at 0) | Concealment and Conceptualization 4 (list: Conceal a Place, Concealed Room, Keep a Secret, Transfiguration, Star Charm, Mythical Form at 4, Turn into a Toy, Symbolization 2, Strike Out a Name, Conceptualize at 0) | to come |
| Planeswalker | Door Opening 9 (sneak: Slip Free) | Tricks 8 (wheel: Flash, Black Screen, Loud Noise, Frost Ray, Gale, Tumble, Escape Trick, all at 8) | Star Divination 7 (sneak: Interference) | Record 6 (sneak: Replay) | Travel 5 (wheel: Traveler's Door, Blink, Invisible Hand, Star Anchor at 5, Wandering 3) | Secrets and Space 4 (wheel: Space Concealment, Transfiguration, Exile, Pocket Space at 4, Space Tearing 3) | Starlight 2 (wheel: Toy Box, Replication at 2, Space Fragmentation, Starlight Seal, Space-Time Labyrinth at 1, Alternate World, Omnipresence, Close the Door at 0) |
| Error | Marauder Theft 9 (Life/Distance Theft 4) | Power Theft 6 | Parasite 4 | Observation 9 / Decryption 7 | Thought and Deceit 8 | Parasite and Destiny 4 | Time and Error 2 |
| Justiciar | Halt 9 (sneak: Presence) | Jurisdiction 8 (sneak: Recognition) | Interrogation 7 (wheel: Psychic Lashing, Psychic Piercing, Whip of Pain, all at 7) | Verdict 6 (wheel: Imprison, Exile, Death, Maintain Secrecy at 6, Deprivation, Execution at 4) | Decree 6 (wheel: Prohibition: Passage, Prohibition: Concealment at 6, Imperative: Reality, Contract at 4) | Punishment 5 (sneak: Sword of Judgment at 3) | Order 2 (wheel: Balance, Divide the Battlefield, Law: No Return at 2, Order Proxy, Quell Disorder at 1, Court of Judgment at 0) |
| Fool | Destiny and the Spirit World 9 (list: Throw a Card, Spirit Vision, Tarot Spread, The Coin, Dowsing Rod at 9, Dreams 6, Jam Fate 2, Speak the Future 1, Spirit Walk, The Seven Lights) | Fooling 8 (list: Paper Daggers and what is false, up to Fool Fate at 0) | Grafting 7 (list: Air Bullet, Damage Transfer, Flaming Jump at 7, up to The Star at 0) | not built yet | not built yet | not built yet | not built yet |
| Miracle Invoker (the old Fool) | Paper Dagger 9 | Flaming Jump 8 | Damage Transfer 7 | Air Cannon 6 | Countdown (Spirit Body Threads) 5 | Historical Void 4 | Grafting 3 |
| Frenzied Mage | Spear 9 | Flame 8 | Frost 7 | Hammer 6 | Meteor 5 | Entropy 4 | Abolition 3 |
| Ferry Man | Root 9 | Door 8 | Serpent 7 | Spear Skull 7 | Spikes 6 | Wings 5 | Wraiths 4 |
| Death | Sight 9 (Spirit Vision 9; sneak: Eye of Death 8) | Spirit Channeling 8 (wheel: Grasping Spirits 8, Illusory Eye, Frost Shadow, Earth Spirit 7, Goddess of the Lake 6, Pale Girl 5) | The Dead 6 (wheel: Resurrection, Language of the Dead, Spirit Swap 6, Withering Wind 4) | Underworld 5 (wheel: Door to the Underworld, Internal Underworld, Death Envoy 5, Sealing, Spirit Step 4) | Body of the Dead 7 (wheel: Zombie Disguise 7, Spirit Body, Reincarnation, Feathered Serpent 4) | Death 3 (wheel: Ferryman's Gaze, Hands of the Ferryman, Ferry Across the Styx 3, Absolute Death, Nation of the Dead, Pale-White Flame, King of the Dead 2) | Pale Emperor 1 (wheel: Death Decree, Pale World, Soul Control, Feather Seal, Pale Death 1, Eternal Sleep, Endpoint, Cycle of Reincarnation 0) |
| Red Priest | Hunt 9 (wheel: Hunter's Trap, Explosive Charge, Poisoned Edge, Field Dressing 9, Provocation, Repugnant Aura 8) | Pyromancy 7 (wheel: Fire Ravens, Dash, Fireball, Compressed Fireball, Fire Infusion, Wall of Fire, Blazing Spear, Giant Fireball, Fire Enchant, Flame Bomb, all at 7) | Conspiracy 6 (wheel: Flame Transformation, Misdirection, Flame Parry, Weakness Investigation 6, Cull, Splitting Fireball 5) | Iron and Blood 4 (wheel: Galvanization, Iron Charge, Iron Blood, Remote Bombardment, Flame Sword in the Ground 4) | War 3 (wheel: Fog of War, War Banner, Sacrifice to the Essence of War 3) | Weather 2 (wheel: Storm of War, Hailstorm, War Cyclone, Lightning Tree, Meteor Shower, Tidal Hurricane 2) | Conquest 1 (wheel: Conquest, Banner of Conquest, Subjugation, Puppets into Soldiers, Spear of Destruction, Heaven-piercing Sword, Self-Sacrifice 1, Crimson Dominion, Spear of Judgement, Endless War, Conquer the Sealed 0) |
| Demoness | Fatal Step 9 | Black Flame 8 | Mirror World 7 | Silk Weaver 6 (wheel: silks at 6, 5, 4, 3) | Plague 5 | Unaging 4 | Catastrophe 3 (wheel: disasters at 3, 2, 1) |
| Profane Presbyter | Divination 9 | Whispers 8 | Shadow Binding 7 | Flesh Bomb 6 | Grazing 5 (7 slots of stolen abilities) | Cull of Spiritual Flesh 4 | Degeneration 3 |
| Hanged Man | Profane Language 9 (wheel: Word of Binding 9, Word of Rot 8, Word of Silence 6, Word of Forgetting 4, Profane Sermon, Speak My Name 2) | Shadow 8 (wheel: Shadow Step 8, Shadow Servant 7, Shadow Theft 5, Shadow World 3, Shadow of the Sun 1) | Degeneration 7 (wheel: Rebellious Flesh 7, Turncoat Servants 5, Traitor Weapon 4, Backlash 3, Mass Degeneration 1) | Sin and Sacrifice 6 (wheel: Bear the Sin 6, Blood Sacrifice 5, Scapegoat 3, Sin Returned 2, Sacrifice for Hope 0) | Depraved Dependents 5 (wheel: Release Dependent 5, Command 5, Devour Dependent 4, Recall 4, Release All 1) | Ocean of Darkness 4 (wheel: Sea of Darkness 2, Drowning Dark 1, Return the Swallowed 1) | Fallen Angel 3 (wheel: Dark Angel Form 1, Awaken Depravity 0, Dark Monsters 0, Divine Grazing 0, Grazed Power 0); every wheel also holds the Profane Presbyter's same-numbered key and combos, see [HANGED_MAN.md](pathways/hanged_man/HANGED_MAN.md) |
| Eternal Aeon | Dance 9 (wheel: Summoning Dance 9, Enigmatic Dance 9, Spirit Wall 9, Memory Dance 9, Rhythm Step 9) | Ritual Spells 8 (wheel: Read Luck, Prophecy, Misfortune Gift, Animal Hide, Substitution, Exorcism) | Contract Book 7 (list of signed Contracts; sneak opens the book) | Endurance 6 (wheel: Endure, Mental Compression, Strength Compression, Erupt) | River of Fate 5 (wheel: Fate Observation, Fate Appropriation, Fate Exchange, Magnified Fate, Fate Ritual) | The Circle 4 (wheel: Circle of Self, Circle of Another, Circle of Place, Close the Circle 4, Present State 3) | Past, Present, Future 3 (list: Reenactment 3, Return to the Past 2, Sins Come Due 2, False Cause 2, Fixed Fate 1, A New Possibility 1, Through the River 1, It Is Inevitable 0, The Great Cycle 0, Every Suffering 0); key 4 also holds the Mythical Form from 4; see [ETERNAL_AEON.md](pathways/eternal_aeon/ETERNAL_AEON.md) |
| Chaos Mist | Brokering 9 (wheel: Size Up, Introduce, Silver Word, Contacts 9, Call In a Favour 8) | Shadows 8 (wheel: Shadow Form, Fake Shadow, Concealment, Shadow Contract, Night Market 8) | Prosecution 7 (wheel: Discern Crimes, Accuse, Caught in the Act 7, Turn the Charge, Let the Victims Speak 4) | Ambition 6 (wheel: Name Your Ambition, Refuse to Rest, Reach for More 6, Mythical Form 4) | Under the Table 5 (wheel: Make an Offer, The Sealed Table, Third Chair 5, Skim 2) | Overseer and Vortex 4 (wheel: Oversee, All Secrets, Words of Order, Look Through 4, Weave the Vortex, Close the Vortex 3) | Truth and Chaos 2 (list: Deconstruct, Profane the Sacred 2, This Is the Truth, The Flaw in Everyone, Gray Verdict 1, Nothing Is Certain, Chaos Mist, Settle the Mist 0); see [CHAOS_MIST.md](pathways/chaos_mist/CHAOS_MIST.md) |
| Eternal Edict | Fate Sensation 9 (wheel: Feel the Flow, Pluck a Thread, Follow the Thread, Feel the Change 9) | Fate Symphony 8 (wheel: Fate Symphony, A Phrase for One, Gentle Movement, Prepare a Score, Close Your Eyes 8) | Fate Prying 7 (wheel: Pry Into Fate, Read One Thread, Read Ahead, Foretell 7) | Words of Fate 6 (wheel: It Cannot Be Avoided, You Will Fall Here, You Will Not Reach Me, You Will Live 6) | False Death 5 (wheel: False Death, Prepared Death, Rise Again, Declared Dead 5) | Fatebending 4 (wheel: Bend Fate, Tie Fates, Fated Meeting, Mythical Form 4, Destiny Thread 3) | Weave, Judge, Gather 3 (list: The Loom, The Web 3, Woven Past, A New Fate 2, The Blade of Fate, Sever 1, Final Judgement, The River of Fate, The Eternal Edict 0); see [ETERNAL_EDICT.md](pathways/eternal_edict/ETERNAL_EDICT.md) |
| Second Law | Patient 9 (wheel: Open an Ulcer, Spit, Taint, Sickbed, My Strain 9) | Office 8 (wheel: Take Office, Pending Approval, Pass It Down, Loophole, Read the Superior 8) | Corruption 7 (wheel: Corrupt, Counterpart, Live Off the Host, Collapse 7) | Disease 6 (wheel: Release, Let It Sleep, Outbreak, Mutate, Patient Zero, Call It Back 6) | Putrid Body 5 (wheel: Rot Away, Dissolve, Divide, Reservoir 5, Burst, Mythical Form 4) | Decay and Doom 4 (wheel: Decline, Certain Death, Sure Hit 4, The Left Hand, Withering Palm, Grave Dirt 3) | Time and the End 2 (list: The River's Pace, Cut the Moment 2, Old Age, The Years Fall, It Is Obsolete 1, The Arrow, Equilibrium, One Virus, Ragnarök 0); see [SECOND_LAW.md](pathways/second_law/SECOND_LAW.md) |
| Everlasting | Initiation 9 (list: Midoro's Worship, Leaden Word, Sweet Word, Thunderous Word, Quicksilver Word, Cutting Word, Hushed Word, Radiant Word 9, Unspoken Word 3) | Commentary 8 (wheel: Read the Heart, Remark, Praise, Critique, Running Commentary, Review 8) | Oratory 7 (wheel: Address, Let Me Finish, Eyes on Me, Persuade, Mouthpiece, Sow Doubt 7) | Song 6 (list: Dirge, Serenade, Anthem, Capriccio, War Song, Lullaby, Aria of the Rising Sun 6, The Unsung 3) | Secrets 5 (list: The Weight, The Beloved, The Judge, The Thief of Words, The Butcher, The Dreamer, The Second Sun 5, The Door 3, Share Knowledge, Dangerous Knowledge, Open Secret 5) | Philosophy 4 (list: The Question, I Think Therefore I Am There, You Are Only a Thought, Materialism, Zeno's Paradox, Stoicism, Nihilism, Mythical Form 4) | The Voice 3 (list: Sealed Letter, The True Name, Listen to Him 3, Take a Body, Borrowed Thought 2, Voice of the Heart, Think of Me 1, Creed, The Inextinguishable Ravings 0). Words, melodies and Secrets also need their gate open; see [EVERLASTING.md](pathways/everlasting/EVERLASTING.md) |
| Tail Devourer | Tramp 9 (wheel: Dirty Blow, Hungry Look, Adapt, Scrounge, Gnaw 9) | Glutton 8 (wheel: Bite, Crunch, Finish the Plate, Binge, Belch 8) | Gourmet 7 (wheel: Read the Menu, Taste of Memory, Season, Pairing, Send It Back 7) | Chef 6 (wheel: Field Kitchen, Carve, Flambé, Serve, Cocktail, Bait 6) | Depriver 5 (wheel: Swallow, Spit, Deprive, Eat Corruption, Digest, The Stomach 5) | Sea Monster and Hydra 4 (wheel: Maelstrom, Swallow Whole, Breach, Mythical Form 4, Devour the Seal, Nine Strikes 3) | Devouring 2 (list: Eat a Rule, The Vortex 2, Devour the Place, Chaos Gastric Juices, Digest Your Own Mind 1, Convergence, Hunger, Swallow Your Own Tail, The Third Layer 0). Some also cost food, and abilities eaten from others stand on the same keys; see [TAIL_DEVOURER.md](pathways/tail_devourer/TAIL_DEVOURER.md) |
| Chaos Primogenitor | Villain 9 (wheel: Intimidate, Merciless, Human Shield, Shakedown, Exit 9) | Gardener 8 (wheel: Prune, Mow, Garden Bed, Concoct, Hedge 8) | Heretic Spellmaster 7 (list: Magic Circle, Undying Lands, Soul Traversal, Blood Spirit, Blood Armour, Life Burning, Evil Word, Black Flame, New Life Ritual, Command Evil 7) | Sower 6 (list: Sow, Harvest, The Cradle, Bestow Life, Surgery, Merge with Wood, Teem 6) | Banshee 5 (wheel: Death Shriek, Weakening Curse, Wings, Feathers, Evil Summoning, Rebirth 5) | Madame and Divine Mother 4 (list: Paramita, Carriage, Pomelo Sago, Resurrection, Mythical Form 4, Divine Conception, First Cry 3) | Reality, Life, Original Sin 2 (list: Broken Pillar, All Things Have Spirit 2, Proliferate, Revoke Life, True Resurrection, Another Self 1, The Attack Lives, Original Sin, Unborn, The Next Universe 0). Most also cost Life from Sequence 7; see [CHAOS_PRIMOGENITOR.md](pathways/chaos_primogenitor/CHAOS_PRIMOGENITOR.md) |
| Patriarch | Scrooge 9 (wheel: Toss a Coin, Table Scraps, That Is Mine, Pay Up, Tight Fist) | Hedonist 8 (wheel: Captivating Look, Sweet Talk, Head Over Heels, Scents, Read the Pulse, Let Down) | | | | | See [PATRIARCH.md](pathways/patriarch/PATRIARCH.md) |
| Black Emperor | Lawyer 9 (wheel: Cross-Examine, Objection!, Precedent, After You, Reasonable Doubt) | Barbarian 8 (wheel: Head-On, Thrown Out, Break It Down, Contempt, Trial by Combat) | Briber 7 (wheel: Weaken, Charm, Arrogance, Connection, One Hand Washes the Other, Everyone Has a Price) | Distortion 6 (list: Turn It Aside, Distort, Twist Its Words, Open and Shut, Pass It On, Fifty-Fifty 5, Straight Ahead 3) | Disorder and Majesty 5 (list: Out of Order, General Disorder, A Few Steps, Wrong Address, Lesson, Majesty, Bring the House Down 4, Frenzy 3, which opens seven uses) | Exploit and Rank 4 (list: Exploit, Magnify, Bestow, Demarcate, Mythical Form, Have a Seat 3, Stature 3) | Entropy, Definition, Autocracy 2 (list: Let It Fall Apart, Twist the Rule, To the Moon, Define 1, Strike It Out 1, Distort the World 0, One Rule for Everyone 0, Out of All Order 0, Order Hell 0, Raise a Mausoleum 0). See [BLACK_EMPEROR.md](pathways/black_emperor/BLACK_EMPEROR.md) |
| Moon | Medicine Concoction 9 | Taming 8 | Wings of Darkness 7 | Potions 6 (wheel: potions at 6, 6, 5, 4) | Lunar Battlefield 5 | Gaze of Darkness 4 | Moon 3 (wheel: Door of Summoning 3, Creation 2, Beauty 1, Blood Moon 0) |
| Twilight Giant | Warrior's Charge 9 | Gladiator's Flurry 8 | Grandmaster's Edge 7 | Dawn 6 (wheel: Light of Dawn, Dawn Armor, Sword of Dawn, Hurricane of Light, all at 6) | Protection 5 | Demon Hunting 4 (wheel: Eye, Alchemy, Mind Concealment, Giant Form, all at 4) | Silver and Twilight 3 (wheel: Mercury 3, Silver Rapier 3, Light Concealment 3, Twilight Sword 2, Divine Right Hand 1, Passage of Time 0, Decay 0, Divine Kingdom 0) |
| Chained | Blood Chain 9 | Moonstruck 8 | Rending Pounce 7 | Zombie 6 (wheel: Raise the Dead, Grave Chill, Undying Flesh, Death Sentence, all at 6) | Wraith 5 (wheel: Mirror Step, Possession, Ghost Host, all at 5) | Chains 4 (wheel: Animate Objects 4, Grave Shackles 4, Thorned Mausoleum 0, Coffin of Ages 0, Thorn Garden 0) | Curses 3 (wheel: Curse by Connection 3, Cursed Artifact 3, Rite of Silence 3, Bane Mist 2, Ancient Blight 2, Abomination Form 1) |
| Darkness | Night 9 (list: Black Crescent, Lights Out, Ask the Night at 9, Black Hair, Wolf's Jaws, Night Domain, Demonic Wolf at 4, Sword of Darkness 3, Nightfall 1, Eternal Rest, Reap, The Destination of All Things at 0) | Midnight Poems 8 (list: Crimson Cry, A Single Line, Tranquilize, Lullaby, Pacify, The Threat of Horror at 8, Agitate 6, Elegy, Evensong at 0) | Dreams 7 (list: Undertow, Nightmare Limbs, Pull into a Dream, Shape the Dream, Walk in Dreams at 7, Nightmare World 3, It Was Only a Dream 0) | Spirits 6 (list: Requiem, Knell at 6, Seal a Spirit, Tap a Tooth, Wild Hunt at 5, Break a Tooth, Bloodline at 4, Commander of Spirits 1, Call the Spirit Out 0) | Concealment 4 (list: Dark Mist, Cut the Ties at 4, Cross Out, Erase, Erase a Part, Unwritten, Reveal, Concealed World at 2, Symbols of Concealment and Terror, Tenebrous Heaven at 0) | Misfortune 4 (list: Curse of Misfortune, Let It Happen at 4, Ill-Fated Ground 2, Black Charge, Your Misfortune Is Me, A Nation's Misfortune at 1, Catastrophe 0) | Horror 3 (list: Horror Aura, The Look, Your Deepest Fear, Something in the Dark at 3, Dead of Fright 2, The Night Looks Back 0) |
| Servant Of Concealment | Night Sight 9 | Midnight Poem 8 (wheel: Tranquilize, Lullaby, Pacify, Fear at 8, Agitating 6) | Nightmare 7 | Requiem 6 | Spirit Commanding 5 (wheel: Terror Banshee, Earthen Spirit, Gale Spirit at 5, Command Spirits 1) | Nightwatcher 4 (wheel: Night Domain, Hair Entanglement, Curse of Misfortune, Demonic Wolf Form at 4) | Darkness and Concealment 3 (wheel: Sword of Darkness, Nightmare World at 3, Concealed State, Secret Concealment, Concealed World at 2, Mantle of Darkness 1, Eternal Rest, Destination of All Things 0) |
| Hermit | Mystery Prying 9 (sneak: Dowsing) | Weak-Point Strike 8 (sneak: Sidestep) | Hex 7 (sneak: Spellbolts; Knowledge Orbs from 2) | Read Scroll 6 (sneak: Inscribe Scroll) | Stars 5 (wheel: Starlight Cage, Stellar Self, Star Fall, Star Guard, all at 5) | Retellings and Prophecy 4 (wheel: Sleeping Beauty, Avalon, Achilles' Heel at 4, Pandora's Box, Foresight, Prophecy of Ruin at 3) | Knowledge 2 (wheel: Informatization, Erase at 2, Knowledge Overload, Lance of Knowledge, Condense Knowledge at 1, Embodiment of Knowledge, Indoctrination, Divine Kingdom at 0) |
| Paragon | Compound Flask 9 (sneak: Recall) | Survey 8 (sneak: Ritual Circle) | Appraise 7 (sneak: Exploit Flaw) | Workshop 6 (wheel: Clockwork Rifle, Spirit Cannon, Mystic Brooch, all at 6) | Astronomy 5 (wheel: Star of Curses, Blessing of Stars, False Constellations, Meteor Shower, all at 5) | Alchemy and Arcana 4 (wheel: Living Doll, Golem, Mechanical Body at 4, Dissociation, Knowledge Spirit at 3) | Civilization 2 (wheel: Rewrite Principles, Colossus at 2, Scrolls of Civilization, Mathematical Maze, Masterwork at 1, Reality Knowledge, Illusory Book, Mechanical Heaven at 0) |
| Condenser | Star Chart 9 (sneak: Fate Glimpse 8) | Star Sacrifice 7 (wheel: Gravity Abnormality, Electromagnetic Attraction, Cosmic Void, Weakening Ray at 7, Sunlight Ray at 5) | Void Passage 6 (sneak: Piercing Ray) | Tidal Surge 5 (sneak: Scaled Form; the Heavy Body from 4) | Heavybringing 4 (wheel: Heavybringing, Fate Convergence, Heavy Sphere, Series of Rays, Remote Sight, all at 4) | Star Grazing 3 (sneak: Fission Pulse) | Cosmos 2 (wheel: Fusion Cluster, Radiant Angel Form at 2, Gravitational Time Dilation, Planetfall, Star Dragon Form at 1, Neutron Star, Singularity, Quantum Uncertainty at 0) |
| Sublunary Eye | Territory 9 (wheel: Totem Territory, Borrowed Power at 9, Ink Servants, Painting World at 5) | Sight 8 (wheel: True Sight, Many Angles at 8, Read Intent 7) | Canvas 7 (wheel: Riot of Colours, Itching House, Golden Sun at 7, Boat in a Storm, Self Portrait, Giant's Fist at 6) | Fiction 7 (wheel: Painted Mark, Hide in Painting at 7, Painted Face, Manifest Knight, Manifest Archer at 6, Fantasy Double 1) | Dimension 5 (wheel: Phase, Pixie Wings, Painted Lightning at 5, Dimensional Passage, Hostel, Shadow Form at 4) | Strings 3 (wheel: Taut Chord, Resonance, Harmony, Dissonance at 3, Shadow From Above, Fold Space at 2) | Sublunary 1 (wheel: Foregone Loss, Foregone Survival, Higher Revival at 1, Bloom, Fall Silent, Erase at 0) |
| Duke Of Entropy | Verdict 9 (sneak: Brainwash) | Brute Force 8 (sneak: Iron Will) | Bribe 7 (wheel: Weaken, Charm, Arrogance, Connect, Coin Shot, all at 7) | Distort 6 (sneak: Seal; a gate where you look from 4; flips an enemy's shell from 2) | Paces 5 (sneak: Disorder) | The Fallen 8 (wheel: Raise Mausoleum 8, Corrosion 6, Step 6, Majesty 5, Bestowment 4, Exploit 4, Magnify 4, Mausoleum Salvo 4, Mausoleum Blast 4) | Sovereign 6 (wheel: Ruin 6, Frenzy 3, Entropy 2, Abolition 1, Exile 1, Inversion 0, Coronation 0, Decree 0) |

The number is the weakest Sequence that can use it (that Sequence and every stronger one). Moon's two wheels (K, M): sneak recasts the last pick with no cooldown, for twice its cost; see [MOON.md](pathways/MOON.md). Twilight Giant's three wheels (K, N, M) work the same way; its Protection (L) becomes a Cage at Sequence 2 and gains more at Sequence 1; see [TWILIGHT_GIANT.md](pathways/TWILIGHT_GIANT.md). So do Servant Of Concealment's four wheels (H, L, N, M); its Nightmare (J) becomes Dream Invasion while the soul is out of the body; see [SERVANT_OF_CONCEALMENT.md](pathways/SERVANT_OF_CONCEALMENT.md). Chained's four wheels (K, L, N, M) work the same way; a Possession is left with the Wraith key (L) again, and Abomination Form is ended by picking it again (free); see [CHAINED.md](pathways/CHAINED.md). The Duke Of Entropy's three wheels (J, N, M) are the other way round: sneak opens the wheel and a plain press recasts the last pick with no cooldown, for 3 times its cost at Sequences 9 to 7, twice at 6 and once from 5; from Sequence 4 no entry has a cooldown at all; see [DUKE_OF_ENTROPY.md](pathways/DUKE_OF_ENTROPY.md). Hermit's three wheels (L, N, M) work like Twilight Giant's; every cast of them and of its keys can be made free by the Whisper of the Hidden Sage or the Law of Three, costs half in its Divine Kingdom, and an Indoctrination shortens the wheels' cooldowns; see [HERMIT.md](pathways/HERMIT.md). The Justiciar's four wheels (J, K, L, M) work like Twilight Giant's (picking the Court of Judgment again while it sits adjourns it, free); its single keys (G, H, N) have no cooldown and its wheels' sneak recast costs 3 times as much, and every cast costs 20% less while it stands in its own Jurisdiction; see [JUSTICIAR.md](pathways/JUSTICIAR.md). The Paragon's four wheels (K, L, N, M) work like Twilight Giant's too (picking the Mechanical Body, the Colossus or Mechanical Heaven again while it lasts is free: off, the Fusion Beam, or the end of the Kingdom); its single keys (G, H, J) have no cooldown and its wheels' sneak recast costs 3 times as much (the Fusion Beam keeps its own), every cast costs 10% less when the same ability was cast within the last 20 seconds (Quick Study), and Workshop casts from inside its own Ritual Circle cost 20% less and last 50% longer; see [PARAGON.md](pathways/PARAGON.md). The Condenser's three wheels (H, L, M) work like Twilight Giant's too; its single keys (G, J, K, N) have no cooldown and its wheels' sneak recast costs 3 times as much, Scaled Form and the two Mythical Creature Forms are ended by casting them again (free), the Sunlight Ray costs half in daylight under the open sky, and the Condenser's Fusion Cluster costs half; see [CONDENSER.md](pathways/condenser/CONDENSER.md). The Sublunary Eye Pathway's keys are all wheels (sneak + key chooses, the key alone fires the last pick, no cooldowns); True Sight, Hide in Painting, Self Portrait's look, Painting World, Phase, Pixie Wings and Shadow Form are free to end while they are up, Painted Mark's drive costs 600 and a Hostel release 1500, Foregone Loss and Erase need Observation 3 on the target (nothing is spent without it), Higher Revival is paid when its ritual ends, and casts in your own Territory cost 15% less (30% at 0); see [SUBLUNARY_EYE.md](pathways/sublunary_eye/SUBLUNARY_EYE.md).

Abyss implements all 35 designed abilities and passive progression. Sneak + K/L/N/M opens a wheel; a normal press repeats the last choice at full cost with no cooldown. Wheel selections retain their listed cooldowns. See [ABYSS_GAMEPLAY.md](pathways/abyss/ABYSS_GAMEPLAY.md) for controls, costs and gameplay adaptations.

The Red Priest's keys are all wheels, like the Death Pathway's: sneak + key chooses, the key alone fires the last pick, no cooldowns. Compressed Fireball and Fire Infusion are two presses: the first pays, the second (free) throws the fireball or sets the flames off. Cull from the wheel has no charge-up and hits for 1.5 times its base. Sacrifice to the Essence of War opens the Weather wheel (key 6) to a War Bishop for a minute. The design and what is built are in [RED_PRIEST.md](pathways/red_priest/RED_PRIEST.md).

### Red Priest ability combos

Use the normal ability keys. For **+**, press both keys together in either order. For **→**, tap and release the first key, then press the second quickly. The input windows are 3 and 8 server ticks respectively. A completed combo uses both inputs and its own spirituality cost and cooldown.

| Keys | Combo | Sequence | Spirituality | Cooldown | Effect |
| --- | --- | ---: | ---: | ---: | --- |
| G + J | Raven Trap | 7 | 700 | 4s | Fuses Hunter's Trap and Fire Ravens. The trap holds enemies in place and launches three fire ravens when sprung. |
| H + K | Ashen Bastion | 6 | 1600 | 10s | Raises a six-second dome that stops hostile projectiles and wards allies against harmful effects. |
| H → L | Executioner's Challenge | 5 | 2100 | 5s | Fuses Provocation and Cull. Provokes the targeted enemy immediately and reaps it with Cull's scythe. |
| K → N | Iron Quake | 4 | 3200 | 6s | Sends out a ground shockwave that damages, pushes back, and slows enemies. |

The displayed keys are defaults. Rebinding an ability also rebinds its combo slot. Rebind Quick Actions or Advancements if you want separate shortcuts for those menus.

Tyrant implements Sequences 9–0. Its five wheels use **sneak to open and normal to repeat**, paying the full cost on every cast except the explicit kingdom discounts, with no cooldowns. Source of Wrath temporarily improves casting Sequence. See [TYRANT_IMPLEMENTATION.md](pathways/tyrant/TYRANT_IMPLEMENTATION.md).

A stolen ability is the exception: Error's Theft (H) casts what it stole whatever its Sequence, at no cost (`Beyonder.castUnbound`; see "Another Pathway's abilities" in [SPELL_KIT.md](SPELL_KIT.md)). The same table is in code as `PathwayAbilities.ALL`; a new ability gets a line in both.

Error's Parasite (J) is the only key that works while its player is inside a host: J again puts them back out (`status/Parasite`; see "Parasite" in [SPELL_KIT.md](SPELL_KIT.md)). Inside a mob in deep parasitism, the walk keys, jump, sprint, mouse and both clicks steer it instead (`status/ParasiteControl`).

Error's Theft (H) holds `THEFT_MAX_HELD` (5) stolen abilities at once and releases the newest first (sneak + H). From Sequence 6 it steals from players with a Pathway and from Beyonder mobs only: one of their Pathway's abilities, up to their Sequence (up to three distinct powers per attempt from Sequence 3) ([BEYONDER_MOBS.md](BEYONDER_MOBS.md)).

Error's complete key map, wheels, passive progression, costs and gameplay adaptations are in
[ERROR.md](pathways/ERROR.md). Sneak + J enters initial parasitism (hiding and healing);
normal J enters deep parasitism (drain and mob steering). Both leave with J again.

Profane Presbyter's Grazing (L) keeps an ability from every Beyonder its owner kills (a player with a Pathway, or a Beyonder mob: one of its Pathway's abilities, up to its Sequence; [BEYONDER_MOBS.md](BEYONDER_MOBS.md)), in 7 slots that are kept for good (through death too). It casts the selected one whatever its Sequence, for three times that ability's own cost (`Beyonder.castUnbound(player, 3f, ...)`). Sneak + L picks the slot; by a soul that waits on its corpse (all slots full), it picks the slot that soul replaces.

## Renaming a Pathway

A player's Pathway is saved as its name, so a new name has to be the same text in every place that checks it:

| Where | What |
| --- | --- |
| The Pathway's class, `PATHWAY` near the top (e.g. `ProfanePresbyter.java`) | the name its abilities check |
| `SequenceCommands.PATHWAYS` | the names `/beyonder pathway` suggests (tab completion) |
| `PathwayAbilities.ALL` | the first text of each of its seven lines (theft, Grazing) |
| `SequencePassives` | any `effect("...")` / `custom("...")` line of that Pathway |
| `PathwayHudIcon` | its icon, if it has one |
| `ProfanePresbyter.pathwayColor` | the color of its souls for Grazing |
| this file | the tables above |

Add the old and new name to `PathwayNames.RENAMED`: players, mobs, items and commands with the old name then get the new one by themselves.

**Giving a name to a new Pathway.** "Black Emperor" was the Duke Of Entropy until 2026-12-29 (`PathwayNames.HANDED_OVER`). The new Pathway has the name since keys 1 to 3 were built. This is how a name is handed over: add `"Black Emperor"` to `SequenceCommands.PATHWAYS`: from then on the name is the new Pathway's, and only players, mobs, characteristics and stored abilities saved before the handover become Dukes. The crown follows with `BlackEmperor.LENT`. In `/give`, a characteristic of the new Pathway needs `names:1` beside its `pathway` and `sequence`. To hand over another name, add a line to `HANDED_OVER`.

Classes and packages are named after the Pathway: `beyonder_characteristics/twilight_giant/TwilightGiant.java`. Where a sealed artifact already has the name (`Fool`, `Justiciar`, `Door...`), or Java or the spell kit does (`Error`, `Darkness`), the Pathway's classes add `Pathway`: `FoolPathway`, `PlaneswalkerFx`, `ErrorPathway`. The ids of icons, sounds, models, saved data and game tests keep the older names, because worlds and resource packs depend on them.

## Passives

What a Beyonder always has from a Sequence on (that Sequence and every stronger one), with no key press and no spirituality cost. All of them are one list at the top of `blasphemy_slate/beyonder/SequencePassives.java`.

| Passive | Who | From Sequence |
| --- | --- | --- |
| Saturation I (never hungry; vanilla also heals quickly while saturated) | every Pathway | 4 |
| Poison does not take (removed at every check) | Moon | 9 |
| Strength I | Moon | 8 |
| Night Vision, and half a heart back every second while hurt | Moon | 7 |
| Its own potions and medicine last 1.5 times as long (in `Moon`, `POTION_MASTERY`) | Moon | 6 |
| Speed II while it is dark outside (the last one given runs out up to 30 s into the day); afterimages of moonlight while sprinting (in `Moon`) | Moon | 5 |
| Regeneration I | Moon | 4 |
| A mob hunting you loses you now and then (30% each second) | Moon | 1 |
| Strength I | Twilight Giant | 9 |
| Supernatural damage (magic, wither, explosions, lightning, freezing) 25% less; blindness and nausea do not take (`status/SupernaturalResistance`) | Twilight Giant | 8 |
| Weapon Mastery: attacks 10% faster, half a block more reach (in `TwilightGiant`, `beyonder/Physique`) | Twilight Giant | 7 |
| Giant's Physique: 15% taller, two more hearts (in `TwilightGiant`) | Twilight Giant | 6 |
| Resistance I; half knockback (in `TwilightGiant`) | Twilight Giant | 5 |
| Tracking: enemies you hit leave footprints only you see for 20 s; Spiritual Intuition: a chime only you hear when a mob starts hunting you out of sight (in `TwilightGiant`) | Twilight Giant | 4 |
| Dawn Aura: evil and undead within 6 blocks take 1.5 damage each second | Twilight Giant | 3 |
| Twilight Resistance: wither does not take, nothing stops your healing, you cannot rot (`status/Decay`) | Twilight Giant | 2 |
| Divine Touch: bare-handed blows do 6 more and the target cannot heal for 3 s (in `TwilightGiant`) | Twilight Giant | 1 |
| Twilight Aura: enemies within 16 blocks are slowed and weakened and cannot heal | Twilight Giant | 0 |
| Feeling for danger; a spark between two fingers (in `FoolPassives`; see [FOOL.md](pathways/fool_pathway/FOOL.md)) | Fool | 9 |
| Acrobat: two more hearts, a quarter faster, 8 blocks of falling; a face that says nothing | Fool | 8 |
| The air pipe, soft bones, quick hands | Fool | 7 |
| The Night: from 0 to 10, each level 4% more damage, 10% faster spirituality, 2% cheaper, 2% less damage taken; Sleepless; Eyes of the night; Feeling for danger (in `Night`, `DarknessPassives`; see [DARKNESS.md](pathways/darkness_pathway/DARKNESS.md)) | Darkness | 9 |
| Trained by night: blows and shots 15% stronger (5% more at 7, 6, 5), climbs walls | Darkness | 8 |
| You see spirits: those that wander at night are there for you and for nobody else; from 4 they tell you what lies hidden, at 1 they bow (in `WildSpirits`) | Darkness | 6 |
| Night Vision; Nocturnality: in full dark (night, caves) Strength I, Speed I and half a heart back each second (in `ServantOfConcealment`, `nocturnality`) | Servant Of Concealment | 9 |
| A chime only you hear when a mob starts hunting you unseen or in the dark (in `ServantOfConcealment`) | Servant Of Concealment | 9 |
| Steady Hand: falls shorter than 6 blocks do not hurt; bows and crossbows draw 25% faster (in `ServantOfConcealment`) | Servant Of Concealment | 8 |
| Resonance: poems give back a quarter of their price and can be cast while silenced; spirituality comes back 25% faster (in `ServantOfConcealment` and `ServantOfConcealmentPoems`) | Servant Of Concealment | 7 |
| Spirit Sight: spirits, summons, the undead and sleepers within 16 blocks are marked for you alone | Servant Of Concealment | 6 |
| Spirit Teeth: four spirits out at once (eight from Sequence 4) (in `ServantOfConcealmentSpirits`) | Servant Of Concealment | 5 |
| Deep Night: Strength II and Regeneration I in full dark, Weakness I in bright day sun; Veil: still in the dark for 3 s, you are `Unnoticed` | Servant Of Concealment | 4 |
| Horror Aura: weaker enemies within 8 blocks (4 sneaking) tremble: weak mobs flee, weaker players are slowed, sick when they look at you | Servant Of Concealment | 3 |
| Presence of Concealment: no ability can pick you in the dark or while you sneak; enemies within 10 blocks are always slowed and cannot sprint (in `ServantOfConcealment`) | Servant Of Concealment | 2 |
| Archangel Body: six more hearts, Strength I, Speed I; Ill Omen: whoever hurts you has a 25% chance to carry a level of Misfortune; Misfortune does not take on you (in `ServantOfConcealment`) | Servant Of Concealment | 1 |
| Eternal Slumber: sleep, fear and taunts do not take, supernatural damage halved; Horror: every 6 s whoever looks at you within 24 blocks flinches; Ill Omen always, as Catastrophe | Servant Of Concealment | 0 |
| Strength I | Chained | 9 |
| Lunatic Mind: fear and nausea do not take; Full Moon: on a full-moon night under the open sky Strength II and Speed I, Werewolf Form's madness fills twice as fast, Restraint cuts only 35% and Lunar Frenzy's crash lasts twice as long (in `Chained`) | Chained | 8 |
| Keen Senses: Speed I, Night Vision, and a sound only you hear when a mob starts hunting you out of sight (in `Chained`) | Chained | 7 |
| Unliving Body: Regeneration I; poison, hunger and freezing do not take; projectiles do 25% less (in `Chained`) | Chained | 6 |
| Weightless: no fall damage; spirits, ghosts and summons within 16 blocks are marked for you alone (in `Chained`) | Chained | 5 |
| Puppeteer: what you summon or take over lasts 1.5 times as long (in `Chained`, `servantTicks`) | Chained | 4 |
| Whispering Curse: whoever hits you in melee has a 15% chance to be cursed (Misfortune I); a hush does not stop your abilities (in `Chained`) | Chained | 3 |
| Bane Aura: enemies within 10 blocks carry Misfortune I; Misfortune, fear and decay do not take on you (`Chained.baneAura`) | Chained | 2 |
| Collection of Curses: the curses you lay last 1.5 times as long; a melee attacker is cursed 25% of the time (in `Chained`) | Chained | 1 |
| Chained Aura: enemies within 16 blocks are slowed and cannot teleport; a melee attacker takes 4 thorn damage (`Chained.chainedAura`) | Chained | 0 |
| Sequence Might: 5% more attack, defense, range, area and duration for every Sequence reached (5% at 9, 50% at 0), and 5% more attack and defense for every standing mausoleum; Law & Order: 2% less damage taken for every standing order (in `DukeOfEntropy`) | Duke Of Entropy | 9 |
| Silver Tongue: Hero of the Village (better prices) | Duke Of Entropy | 9 |
| Physical Enhancement: Strength I and two more hearts; Mental Resistance: mind effects of this Pathway last half as long on you (hearts in `DukeOfEntropy`, the rest in `DukeOfEntropyMarks`) | Duke Of Entropy | 8 |
| Everyone Has A Price: piglins never turn on you; Sanctuary round your mausoleums (in `DukeOfEntropy`, `DukeOfEntropyMausoleums`) | Duke Of Entropy | 7 |
| Weakness Detection: a gold keyhole over the enemy you look at, for you alone; the first hit on a mob that was not after you is a crit (in `DukeOfEntropy`) | Duke Of Entropy | 6 |
| Presence: weak hostile mobs (30 health or less) within 6 blocks are slowed and half as likely to pick you (`DukeOfEntropy.presence`) | Duke Of Entropy | 5 |
| Favorable Ground: hidden or invisible enemies within 16 blocks cannot stay hidden near you, and the invisible ones glow (in `DukeOfEntropy`) | Duke Of Entropy | 4 |
| Loose Order: projectiles coming at you drift up to 10 degrees off (in `DukeOfEntropy`) | Duke Of Entropy | 2 |
| Beyond the World: damage with no attacker (lightning, explosions, magic, fire) is half lost (in `DukeOfEntropy`) | Duke Of Entropy | 1 |
| Their Order: everything you leave standing lasts 25% longer, mausoleums too (`DukeOfEntropy.duration`); Last Rebirth: with no mausoleum left but 3 orders standing, a killing blow puts you out of the world for 10 seconds and you rise where you fell, once every 10 minutes (`DukeOfEntropyMausoleums`) | Duke Of Entropy | 0 |
| Spiritual Intuition: a chime only you hear when a mob starts hunting you out of sight, and hidden things within 6 blocks show faintly to you; Whisper of the Hidden Sage: every 4 to 6 minutes your next ability costs nothing (`Hermit.mysteryPryerSenses`, the chime in `Hermit`) | Hermit | 9 |
| Fighting Knowledge: attacks 10% faster, half a block more reach, every melee hit adds 5% Study (in `Hermit`, `beyonder/Physique`, `status/Study`) | Hermit | 8 |
| Warlock's Mind: harmful effects put on you last a quarter less (in `Hermit`) | Hermit | 7 |
| Starlight: at night under open sky, spirituality comes back 25% faster (`Hermit.starlight`) | Hermit | 5 |
| Information Skin: damage with no attacker 25% less, knockback 25% less (`Hermit.informationSkin`, `status/SupernaturalResistance`, `beyonder/Physique`) | Hermit | 4 |
| Clairaudience: a concealed enemy within 32 blocks that moves or strikes chimes from where it is, for you alone (`Hermit.clairaudience`) | Hermit | 3 |
| Sage's Mind: nausea, blindness and darkness do not take; nobody can build Study on you (in `Hermit`) | Hermit | 2 |
| Law of Three: the third cast in a row, each within 20 s of the last, is free and your hits do half again as much for 3 s (`Hermit.costFor`, `afterCast`) | Hermit | 1 |
| Embodiment: enemies within 24 blocks gain 2% Study a second; your Study fades half as fast (`Hermit.hermitPresence`) | Hermit | 0 |
| Quick Study: an ability cast again within 20 s of the last time costs 10% less (`Paragon.costFor`) | Paragon | 9 |
| Smith's Hands: every step at the Spirit Forge is easier (by your Sequence and the ingot's), nothing is lost on ingots of your Sequence or weaker, and only you can temper with a Characteristic, of the ingot's Sequence (`item/spirit_forge/Craftsman`, [SPIRIT_FORGE.md](SPIRIT_FORGE.md)) | Paragon | 9 |
| Field Physique: two more hearts; falls, drowning, cacti and walls hurt a quarter less (in `Paragon`) | Paragon | 8 |
| Appraiser's Eye: the name and health of the enemy you look at (24 blocks) by the hotbar, in its weakness's color once Appraised (in `Paragon`, `combat/HudCounter`) | Paragon | 7 |
| Craftsman's Hands: the Workshop wheel's cooldowns 15% shorter, what it makes lasts 25% longer (`ParagonWorkshop`, `Paragon.lasting`) | Paragon | 6 |
| Starlight: at night under open sky, spirituality comes back 20% faster and you see in the dark (`Paragon.starlight`) | Paragon | 5 |
| Constructor's Bond: your constructs within 16 blocks heal 1% a second and are traced for you (`Paragon.constructorsBond`) | Paragon | 4 |
| Absorption: every enemy within 6 blocks loses 1 a second and you heal half of it, 2 a second at most (`Paragon.absorption`) | Paragon | 3 |
| Analysis: the concealed, unnoticed and invisible within 16 blocks are dragged into the open (`status/Exposed`) and marked for you, as are those with a Substitute ready (`Paragon.analysis`) | Paragon | 2 |
| Enlightenment Aura: allies within 16 blocks (you too) spend 10% less on every ability, and nausea and blindness on them last half as long (`Paragon.auraCost`, `enlightenmentAura`, the effect event in `Paragon`) | Paragon | 1 |
| Reality Knowledge: your Appraised marks last twice as long; nobody can Appraise you, lock your abilities or build Study on you (in `Paragon`) | Paragon | 0 |
| Physical Enhancement: Strength I | Condenser | 9 |
| Stargazing: standing still for 3 s under the open sky brings spirituality back 30% faster, twice that at night (`Condenser.stargazing`) | Condenser | 9 |
| Spiritual Intuition: a chime and a ring on the ground, for you alone, when a mob starts hunting you from out of sight (in `Condenser`) | Condenser | 8 |
| Star's Embrace: two more hearts and half fall damage (in `Condenser`) | Condenser | 7 |
| Sense of Passages: the concealed, unnoticed and invisible within 12 blocks are outlined for you and cannot stay unnoticed (`Condenser.senseOfPassages`) | Condenser | 6 |
| Starlight Scales: Resistance I, half knockback, fast swimming in water (`Condenser.starlightScales`, its footing in `Condenser`) | Condenser | 5 |
| Dense Body: nothing pulls, pushes or lifts you (`Spells.addMoveImmunity`), no knockback, no fall damage (in `Condenser`) | Condenser | 4 |
| Fission Touch: a blow you strike arcs on to the nearest other enemy within 4 blocks for a quarter of it (in `Condenser`) | Condenser | 3 |
| Radiance: enemies within 8 blocks are burned 4 a second, twice the undead; only a glow is drawn (`Condenser.radiance`) | Condenser | 2 |
| Gravity Authority: no Heaviness takes on you (`Weight.addImmunity`), and projectiles of the other side within 6 blocks fly at half speed (in `Condenser`) | Condenser | 1 |
| Weight and Density: nothing roots you in place or freezes you (`Root.addImmunity`, `Freeze.addImmunity`), and your steps shake the ground (in `Condenser`) | Condenser | 0 |
| Spirit Sense: night vision wherever it is dark (`SublunaryEye.spiritSense`), and a chime when a mob starts hunting you from out of sight (in `SublunaryEye`) | Sublunary Eye | 9 |
| Reporter's Hands: Speed I, and 20% faster attacks (in `SublunaryEye`) | Sublunary Eye | 8 |
| Painter's Eye: others' hung Paintings and hidden Traps within 16 blocks show for you, and a Painting new to you says who made it and what it does (`SublunaryEye.paintersEye`) | Sublunary Eye | 7 |
| Fiction and Reality: Blindness, Nausea and Darkness on you last 40% shorter (an `EffectDuration` rule in `SublunaryEye`) | Sublunary Eye | 6 |
| Featherfall: no fall damage, and sneaking in the air you drift down slowly (in `SublunaryEye`) | Sublunary Eye | 5 |
| Demigod Body: two more hearts (`Physique.keep`), and Teleport roots on you last half as long (`Root.addDurationScale`, in `SublunaryEye`) | Sublunary Eye | 4 |
| Prayers Heard: an ally within 48 blocks under 30% health prays: a chime, and you see them through walls for 5 seconds (`SublunaryEye.prayersHeard`) | Sublunary Eye | 3 |
| Shadow Body: nothing roots you in place or freezes you (`Root.addImmunity`, `Freeze.addImmunity`, in `SublunaryEye`) | Sublunary Eye | 2 |
| Eyes Everywhere: Observation builds twice as fast (`Observation.addSpeed`), and every living thing in your Territory shows through walls (in `SublunaryEye`) | Sublunary Eye | 1 |
| Sublunary Sight: every living thing within 64 blocks shows, nothing hidden stays hidden within 32, True Sight is always open, and attacks on you do 20% less (in `SublunaryEye`) | Sublunary Eye | 0 |
| Dreamless: no power of sleep or dreams takes you, no phantoms, Luck I; the threads you hold of whoever you look at show (`EternalEdictPassives`) | Eternal Edict | 9 |
| Hears what hides: hidden and invisible creatures within 12 blocks are outlined (`EternalEdictPassives.hearHidden`) | Eternal Edict | 8 |
| Danger Premonition: a thread twitches about a second before a blow, shot or blast lands; Speed I (`EternalEdictPassives.premonition`) | Eternal Edict | 7 |
| Mute: sculk sensors and wardens do not hear your steps, swings and shots (`EternalEdictPassives.isMuted`) | Eternal Edict | 6 |
| Deceased: the undead leave you alone until you strike one, no need for air, poison, wither and hunger do not take, a search from beyond 32 blocks finds a dead man (`EternalEdictPassives.deceased`) | Eternal Edict | 5 |
| Partial Godhood: four more hearts and two for each Sequence past 4, Resistance I, half of any Misfortune; holds, fear and faltering last half as long (`EternalEdictPassives.partialGodhood`) | Eternal Edict | 4 |
| Prayers: you hear prayers to the Goddess of Fate at Ritual Tables within 256 blocks, and can answer; Regeneration I (`EternalEdictPassives.prayed`) | Eternal Edict | 3 |
| Eyeless: nothing blinds you, Night Vision, and everything alive within 48 blocks that your eyes would miss shows through walls (`EternalEdictPassives.eyeless`) | Eternal Edict | 2 |
| Severing Blows: a fifth of a plain blow goes past armour, what is left below 5% of its health ends, a thread once a second; Strength II (in `EternalEdictPassives`) | Eternal Edict | 1 |
| Eternal Life: killed, you come back out of the river of fate if 4 others live within 64 blocks (8, 16, then 32 for each time again within ten minutes); Resistance II (`EternalEdictJudgement.diedNot`) | Eternal Edict | 0 |
| Disease Constitution: poison, hunger and every Strain do not take, two more hearts, rotten food feeds the Colonies; Contagious: whoever hits you by hand may fall ill (`SecondLawPassives`, `SecondLawCore`) | Second Law | 9 |
| Eloquence: cheaper trades; healing you give to others is 10% weaker | Second Law | 8 |
| Corruption Aura: now and then a member of an organisation within 12 blocks is hollowed (`SecondLawCorruption.corruptionAura`) | Second Law | 7 |
| Nose for Sickness: the sick within 48 blocks show through walls, with their stage and Rot (`SecondLawPassives.smell`) | Second Law | 6 |
| Embodiment: a killing blow costs 15 Colonies instead, once every 20 seconds (`SecondLawBodies`) | Second Law | 5 |
| Partial Godhood: four more hearts, Resistance I, arrows and thrown things do a quarter less | Second Law | 4 |
| Prayers to the Monarch of Decay within 256 blocks (`SecondLawPassives.prayed`); Sudden Onset: the Strain may skip Incubation | Second Law | 3 |
| Out of Step: enemies within 12 blocks are slowed, what is put on you runs out in half the time | Second Law | 2 |
| The Most Terrible Pathogen: only an equal purifier lowers the Rot you caused; nothing slows you | Second Law | 1 |
| Virus Incarnation: death costs 20 or more Colonies and you stand up out of the nearest carrier; Entropy: whatever an enemy does within 64 blocks adds 1 Rot to it | Second Law | 0 |
| Insights: a passive for each open gate of the ladder (`EverlastingInsights`, `Heaven`) | Everlasting | 9 |
| Commentator's Ear: the Resonance of whoever you look at shows, a soft sound a second before a blow lands, your listeners within 32 blocks show through walls (`EverlastingGaze`, `EverlastingPassives`) | Everlasting | 8 |
| Carrying Voice: 4 blocks more for everything that is heard; cheaper trades (`EverlastingGaze`, Hero of the Village) | Everlasting | 7 |
| Perfect Pitch: silence and deafness last half as long, Resonance fades half as fast (`EverlastingPassives.perfectPitch`) | Everlasting | 6 |
| Shut Mind: nobody reads your thoughts; your Ravings begin (`EverlastingRavings`) | Everlasting | 5 |
| Partial Godhood: four more hearts and two for each Sequence past 4, Resistance I; no sleep, fear, charm or madness while nobody above you is near (`EverlastingPassives.isCollected`) | Everlasting | 4 |
| Messenger: you hear prayers to the Inextinguishable Ravings at Ritual Tables within 256 blocks, and can answer (`EverlastingPassives.prayed`); true names do not harm you | Everlasting | 3 |
| Pure Mind: no hunger, drowning, falls, poison, wither, nausea or bleeding, plain blows and shots do 35% less, abilities of the Sun 25% more (`EverlastingPassives.needsNothing`) | Everlasting | 2 |
| No Escape: nothing silences you, a quarter of plain blows pass through nothing, Resonance never fades and your voice sounds in the heart | Everlasting | 1 |
| Everlasting: killed, you remain as a voice for 12 seconds and stand up at half health beside whoever remembers you best, as long as somebody does (`EverlastingPassives.GHOST`, `Lingering`) | Everlasting | 0 |
| Iron Stomach: raw, rotten and poisonous food does no harm; One Desire: fear and persuasion half, none while Ravenous; never any Saturation (`TailDevourerPassives`, `TailDevourerHunger`) | Tail Devourer | 9 |
| Strong Teeth: two more hearts; sneak + right-click eats bone, coal, iron, gold and diamonds for a minute of strength each (`TailDevourerPassives.biteHard`) | Tail Devourer | 8 |
| Refined Palate: food fills a quarter more, dishes last half again as long; one kill in 3 leaves a cut (`TailDevourerPassives.savour`, `Cuts`) | Tail Devourer | 7 |
| Knife Skills: a fifth of all armour does not count (`TailDevourerPassives.pastTheArmour`) | Tail Devourer | 6 |
| Sense of Danger: the most dangerous enemy within 32 blocks shows through walls, with its worst ability | Tail Devourer | 5 |
| Partial Godhood: four more hearts, Resistance I, water is home, plain food no longer fills; Nothing Lives in Me: a parasite, a planted Secret and a disease are digested after 3 seconds | Tail Devourer | 4 |
| Prayers to the Primordial Hunger within 256 blocks (`TailDevourerPassives.prayed`); a head falls instead of you once every 15 seconds (`TailDevourerHydra`) | Tail Devourer | 3 |
| Crumbs: shots and energy under 15 damage vanish within 4 blocks and feed you | Tail Devourer | 2 |
| Cleanser: what is foul on you lasts 2 seconds, dishes have no aftertaste; Nothing Is Left: whoever you kill stays dead and leaves no body | Tail Devourer | 1 |
| Everything Comes to You: chance between you and an enemy is rolled twice (`Leaning`); a killing blow starts Swallow Your Own Tail once every 10 minutes (`TailDevourerZero`) | Tail Devourer | 0 |
| Nothing is wasted: one more heart, and up to three from eating beyond full until you sleep (`patriarch/OwnDesire`) | Patriarch | 9 |
| Wide awake: a tenth faster and stronger, one blow in ten misses, Cravings others cause in you are a quarter stronger | Patriarch | 8 |
| Disorder suits you: each point on your own meter makes you harder to hurt and your abilities cheaper; Eloquence: villagers ask a tenth less, and the first strike at you hesitates for a second; No Comment: the first reading of you goes wrong (`black_emperor/BlackEmperorPassives`) | Black Emperor | 9 |
| Strong body: two more hearts, blows 15% stronger, half knockback; Thick skull: fear, sleep and taunts last half as long | Black Emperor | 8 |
| An eye for wishes: look at somebody with a gift in your other hand, or while sneaking, and you see what they would like (`black_emperor/Wishes`) | Black Emperor | 7 |
| Fists like cannonballs: two more hearts, a bare hand does 6 more and throws them; Corrosion: whoever stays within 10 blocks for 5 seconds is greedy; Used to it: your own misfires come half as often | Black Emperor | 6 |
| Commanding Presence: everybody does 5% less to you for each point of weight (`black_emperor/Standing`), and from 3 points on nobody strikes you first; doors open by themselves, a full block up without a jump | Black Emperor | 5 |
| Strata: abilities of the weak are cut down or do not reach you (`black_emperor/Strata`); four more hearts and Resistance I; Not Quite Fatal: once a minute a killing blow leaves you a tenth; Above it all: hold jump and stay in the air for 500 spirituality a second (`black_emperor/Demigod`) | Black Emperor | 4 |
| Prayers: you hear and can answer those within 256 blocks who pray to The Anarchy (`black_emperor/Demigod`) | Black Emperor | 3 |
| Entropy: every enemy who fights you gets 1 Entropy every 2 seconds and 1 Disorder every 6 (5 at Sequence 1, 4 at 0) (`black_emperor/BlackEmperorPassives`) | Black Emperor | 2 |
| Nobody rules me: nothing possesses, commands or copies you, and no contract holds you | Black Emperor | 1 |
| A world of his own rules: you see everyone within 64 blocks through walls, and stopped, turned or looped time goes on for you; Resurrection from your mausoleums (`black_emperor/Resurrection`) | Black Emperor | 0 |
| Loopholes in the world's law, one for each Sequence, each with a switch in the config (`black_emperor/WorldLaw`) | Black Emperor | 9 to 0 |
| Robust: two more hearts, a fifth less knockback, blows a tenth stronger (`PrimogenitorPassives`) | Chaos Primogenitor | 9 |
| Garden tools: shears, hoes, shovels, axes and maces 30% stronger, no harm from cactus, berries and thorns; Plants know you: they are Cowed (`PrimogenitorPassives`, `PrimogenitorVillain.isPlant`) | Chaos Primogenitor | 8 |
| Life, a second pool (`PrimogenitorLife`); Heretic Sight: the cursed, the sick and the bleeding glow within 24 blocks, and you are told who laid what on you | Chaos Primogenitor | 7 |
| Green hands: crops within 8 blocks grow, animals follow | Chaos Primogenitor | 6 |
| Regeneration: 1 health a second, 3 seconds after the last blow; Beauty: villagers ask 10% less | Chaos Primogenitor | 5 |
| Partial Godhood: four more hearts, Resistance I; Nothing escapes new life: what is foul on you is shed after 5 seconds; Carried on: a killing blow takes a child instead, once every 30 seconds (`PrimogenitorDivinity`) | Chaos Primogenitor | 4 |
| Prayers to the Mother Goddess of Depravity within 256 blocks (`PrimogenitorDivinity.prayed`) | Chaos Primogenitor | 3 |
| The world strikes back: whoever strikes you meets a law of the world every 4 seconds (`PrimogenitorWorld`); Hard to be rid of: no blow over a quarter of your health, holds and seals end after 2 seconds | Chaos Primogenitor | 2 |
| Endless: a child kills, and the next enemy carries a seed; The root holds: Paramita is 48 blocks and 90 seconds | Chaos Primogenitor | 1 |
| Original Sin: whoever strikes you carries a seed from then on | Chaos Primogenitor | 0 |

To add one, add a line to that list (and a row here):

```java
effect(4, MobEffects.SATURATION);                           // every Pathway, from Sequence 4, level I
effect(6, MobEffects.NIGHT_VISION, 1);                      // the last number is the level: 0 = I, 1 = II
effect("Death", 5, MobEffects.FIRE_RESISTANCE, 0);   // one Pathway only (the exact Pathway name)
custom(3, player -> player.clearFire());                    // anything that is not a potion effect
custom("Wanderer", 2, player -> { ... });               // the same for one Pathway
```

How they behave:
- Checked once a second (`CHECK_EVERY_TICKS`) on the server for every living player. A `custom` action runs at every check while the player has the Sequence, so write it so that running it again changes nothing.
- An effect is given for `EFFECT_TICKS` (30 seconds) and given again when half is left, with no particles; `SHOW_ICON` decides whether its icon shows. Milk, death or an ability that strips effects only removes it until the next check.
- A stronger or longer effect of the same kind from somewhere else (a potion, an ability) is left alone.
- When the player no longer has the Sequence or the Pathway (only commands can do that), the effect runs out on its own within `EFFECT_TICKS`. A `custom` action just stops, so use it for things that need no undoing.
- A misspelt Pathway name stops the game with a message that lists the valid names, instead of a passive that silently never works.

Tyrant passives:

| Passive | Pathway | From Sequence |
| --- | --- | --- |
| Strength I, Water Breathing, water movement efficiency, half-duration fear | Tyrant | 9 |
| Physical Enhancement: two extra hearts | Tyrant | 8 |
| Sea’s Favor: wet damage/defense and regeneration; Navigation | Tyrant | 7 |
| Night Vision and half fall damage | Tyrant | 6 |
| Aquatic followers and hostile aquatic hesitation | Tyrant | 5 |
| Spiritual Intuition warning and additional 10% damage reduction | Tyrant | 4 |
| Home Turf: wet damage/defense bonuses improve to 25% | Tyrant | 3 |
| Storm-born: damage with no attacker falls to 40% | Tyrant | 2 |
| Authority of Thunder: lightning immunity and Rage near landed bolts | Tyrant | 1 |
| Tyrant: fear immunity and threatening aura | Tyrant | 0 |

## Spirituality potions and totems

`item/spirit/SpiritBoost` holds the tiers. The recovery potions and the totems multiply only the passive recovery (`SoulHandler`); a potion and a totem multiply each other, and of two totems the better one counts. The max potions multiply the size of the bar (`Beyonder.maxSpirituality(player)`; `maxSpirituality(sequence)` stays the Sequence's own).

| Tier | Recovery potion (drink, 3 minutes) | Max potion (drink, 5 minutes) | Totem (placed block, 8 block radius) |
|---|---|---|---|
| 1 | x1.5 | x1.25 | x1.5 |
| 2 | x2 | x1.5 | x2 |
| 3 | x3 | x2 | x3 |
| 4 | x4 | x2.5 | |
| 5 | x5 | x3 | |

The recovery potion gives the Spiritual Surge effect, the max potion Spiritual Vessel, the totem keeps giving Totem Blessing to players in range. There are no crafting recipes: get them from the creative tab or `/give` (`spirit_potion_1`..`5`, `max_spirit_potion_1`..`5`, `spirit_totem_1`..`3`).

A max potion does not fill the bar: the new room fills at the usual speed. When it ends, what no longer fits is lost, and that does not count as spirituality spent. Digestion is measured against the Sequence's own bar, so the potion does not slow it.

**A new tier:** add its multiplier to `POTION_MULTIPLIERS`, `MAX_POTION_MULTIPLIERS` or `TOTEM_MULTIPLIERS`, run `python tools/item_art/spirit_items.py` and build.

## Digestion

Digestion rises from the sources below, all in `blasphemy_slate/beyonder/DigestionRates.java`, and from acting ([ADVANCING.md](ADVANCING.md)):

| Constant | Default | Meaning |
| --- | --- | --- |
| `SPEED` | 1.0 | Multiplies every rate. 2.0 halves the time, 0.5 doubles it. |
| `PERCENT_PER_MINUTE_PLAYED` | 0.9 | Time online, given every `TIME_STEP_TICKS` (20 = each second). |
| `PERCENT_PER_FULL_BAR_SPENT` | 0.9 | Spirituality spent on abilities, proportional to the cost as a share of the maximum. |
| `MAX_PERCENT_PER_SPEND` | 0.5 | Cap for a single spend. |
| `PERCENT_PER_HOSTILE_KILL` | 0.25 | Killing a mob that is an `Enemy` (zombies, skeletons...). |

Target: a full bar in about 45 minutes of normal active play, roughly 40% from time (0.9 x 45), 40% from spending about one full bar of spirituality a minute, 20% from a kill every 30 seconds. To tune, change `SPEED` first; change a single source to shift the balance. Any decrease of spirituality through `SoulCore.setSpirituality` counts as spending; commands and Sequence changes use `setSpiritualityQuietly` and give nothing.

## Advancing

A player advances by drinking the potion of the next Sequence: digestion at 100%, and from Sequence 5 on inside a ritual. `/beyonder advance` only shows what is still missing. All of it is in [ADVANCING.md](ADVANCING.md).

## Beyonder Characteristics (the item)

One item, `circle_of_inevitability:beyonder_characteristic`, is every Pathway and every Sequence: which one it is lives in its data component `circle_of_inevitability:characteristic` (`item/BeyonderCharacteristic`: `pathway`, `sequence`). Right-click consumes it. The creative tab "Beyonder Characteristics" has one of every Pathway, Sequence 9 to 0. In code, `BeyonderCharacteristicItem.of(pathway, sequence)` makes a named stack. By command (the name and description are added within a second once it is in a player's inventory, `item/CharacteristicLooks`):

```
/give @s circle_of_inevitability:beyonder_characteristic[circle_of_inevitability:characteristic={pathway:"Wanderer",sequence:5}]
```

What consuming one does (`blasphemy_slate/beyonder/CharacteristicConsumption`):

| The player | The characteristic | Result |
| --- | --- | --- |
| No Pathway | Sequence 9, any Pathway | Starts on that Pathway at Sequence 9. Safe. |
| Their Pathway, Sequence N | Sequence N - 1 | Refused, the item is kept: it is the main ingredient of the potion ([ADVANCING.md](ADVANCING.md)). |
| Their Pathway, Sequence N | Sequence N or weaker | Refused, the item is kept. |
| Their Pathway (or none), Sequence N | Stronger than N - 1 | A gamble: `JUMP_CHANCE_PER_SKIPPED` (0.12) for every Sequence skipped. 5 -> 3: 12%, 5 -> 2: 1.4%. No Pathway counts as Sequence 10, so a Sequence 8 is a 12% gamble. |
| Another Pathway, Sequence N | Any | A gamble: `PATHWAY_SWITCH_CHANCE` (0.15) when it is Sequence N, times `JUMP_CHANCE_PER_SKIPPED` (0.12) for every Sequence it is apart, up or down. At 5: a 5 is 15%, a 4 or 6 is 1.8%, a 3 or 7 is 0.2%. On success: the new Pathway, at the stronger of the two Sequences. |

Every gamble uses the item up. Won: the new Pathway and Sequence, digestion at 0. Lost: the player dies and keeps their Pathway, Sequence and digestion (they are copied on death). The gambles ignore digestion and rituals. Both chances are constants at the top of `CharacteristicConsumption`.

## Commands

| Command | Who | Does |
| --- | --- | --- |
| `/beyonder info` | everyone | Your Pathway, Sequence, digestion and spirituality (current of maximum). |
| `/beyonder advance` | everyone | Show what your next Sequence still needs: potion, digestion, ritual, and how to act. |
| `/beyonder pathway <player> "<Pathway name>"` | op (level 2) | Set the Pathway. Tab completes every Pathway name (quotes needed). `"none"` clears it. |
| `/beyonder sequence <player> <0-9>` | op | Set the Sequence. |
| `/beyonder digestion <player> <0-100>` | op | Set digestion. |
| `/beyonder spirituality <players> <amount>` | op | Set spirituality: `100` is that much, `50%` is half of each player's maximum (clamped to the maximum). |
| `/soul corruption <player> [0-100]` | op | Show or set corruption. At 66 and above the player's screen takes on a red tint that deepens with corruption. |

The old `/soul get, setAspect, setstage, settier, setshards, addshards, addSoulEssence` are gone.

## Wheel Of Fortune

All seven player keys are implemented; native geometry/duration uses the material
Wheel, which obeys and spends a signed luck reserve.

| Key | Sequence | Normal / sneak |
| --- | --- | --- |
| 1 (G) | 9 | Danger Premonition / Spirit Vision |
| 2 (H) | 8 | Calculation / Machine Mind |
| 3 (J) | 7 | Signed Bestow Luck menu / Spin the Wheel |
| 4 (K) | 6 | Calamity Redirection / Calamity Attraction |
| 5 (L) | 5 | Misfortune wheel / last pick |
| 6 (N) | 3 | Chaos and Prophecy wheel / last pick |
| 7 (M) | 1 | Cycle wheel / last pick |

Misfortune Mage (4) unlocks Chain/Form and removes Spin's cooldown; Soothsayer (2)
adds prophecy entries; Wheel of Fortune (0) adds the capstone and Fate Authority.
Full controls, costs, signed transfers, passives, limitations and checks:
[WHEEL_OF_FORTUNE.md](pathways/WHEEL_OF_FORTUNE.md).

## Sun

[Sun](pathways/sun/SUN.md) implements all 29 abilities on keys 1–7, from Bard (9) through Sun (0). See the linked tables for unlocks, costs, Justice principles, pact consent and passives.

## Mother

The [playable catalog](pathways/mother/MOTHER_GAMEPLAY.md) contains all 39 active entries and
higher-sequence upgrades, with combat passives through Mother. Existing spirituality
and advancement formulas apply. See the [extension guide](pathways/mother/MOTHER_EXTENSION_GUIDE.md)
for reusable spell-kit APIs and registration steps.
