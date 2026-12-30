# Second Law

The Second Law pathway of the Monarch of Decay (Lord of the Mysteries), named after its Sequence 0: Patient 9, Secretary 8,
Vermin 7, Disease Envoy 6, Child of Decay 5, Doomed One 4, Left Hand of Decay 3, Time Giant 2, God of Decay 1, Second Law 0.
It is a pathway of its own; the first version lives on as [Left Hand Of Decay](../left_hand_of_decay/LEFT_HAND_OF_DECAY.md).

This page has two halves: how it is built (for whoever changes it), then the design with every rule and number.

## Where things are

Package `blasphemy_slate/beyonder_characteristics/second_law`. Every key is a wheel (sneak + key chooses, the key alone fires the
last pick), nothing has a cooldown, damage grows 15% for each Sequence past the one an ability unlocks at (`SecondLaw.growth`).

| Key | Wheel | From | Class |
| --- | --- | --- | --- |
| 1 | Patient | 9 | `SecondLawPatient`, `SecondLawStrainMenu` (My Strain; the screen is `client/second_law/StrainScreen`) |
| 2 | Office | 8 | `SecondLawOffice` |
| 3 | Corruption | 7 | `SecondLawCorruption`, `Hollow` |
| 4 | Disease | 6 | `SecondLawDisease` |
| 5 | Putrid Body | 5 | `SecondLawRotting`, `SecondLawBodies`, `SecondLawAvatars`, `SecondLawForms` (Mythical Form) |
| 6 | Decay and Doom | 4 | `SecondLawDecline`, `SecondLawDoom`, `SecondLawHand` |
| 7 | Time and the End (9 entries, a list) | 2 | `SecondLawTime`, `SecondLawAges`, `SecondLawEnd`, `SecondLawRagnarok` |

- **The disease:** `Strain` (what a player's disease is made of, saved with them), `Trait` (one symptom or way to travel),
  `Case` (one creature ill with it), `Cases` (the course it runs: infect, toCrisis, sleep, cure, addPace, addListener).
- **Colonies** (`Colonies`) and **passives** (`SecondLawPassives`, `SecondLawCore`; the ways not to die are in `SecondLawBodies`).
- **Events** arrive in `SecondLawPart`: a class that implements it and stands in `SecondLaw.PARTS` hears every moment it asks for.
- **Mobs:** `SecondLawMobs` (keys 1 to 4 and coming back once), `SecondLawHigherMobs` (keys 5 to 7).
- **Looks:** `SecondLawFx` (keys 1 to 3), `SecondLawFxSymptoms`, `SecondLawFxHigher` (4, 5, forms), `SecondLawFxHighest` (6, 7).
  `/secondlawfx`, `/secondlawfxhigher` and `/secondlawfxhighest` show them one by one (TAB lists the names, `all` runs through them).
  Models, icons and sounds are drawn by `tools/model_gen/second_law`.
- **Helpers made for it**, for any pathway ([SPELL_KIT.md](../../SPELL_KIT.md)): `Rot`, `BodyKind`, `Deafened`, `Tempo`, `InVain`,
  `SpellSeal`, `Organisations`, `FiledDamage`, `BodyPose`, `Likeness`, `BlockAging`, `Weathering.wear`, `NaturalDeath`, `OneWay`, `Strain.Rule`.
- **Tests:** `./gradlew runGameTestServer -PsecondLawTests`.

### Adding to it

| New | Where |
| --- | --- |
| A symptom | One `Trait` chain in `Symptoms` and a picture in `traits.py`. It shows up in My Strain and the guide by itself |
| A sample | One line in `Samples` (who gives it, where that one is found) and its rare symptom in `RareSymptoms` |
| A way to travel | One chain in `Carriers` |
| An ability | Its cast in the key's class, an `.entry(...)` with a `.description(...)` in `SecondLaw`, an icon, its numbers in `SecondLawGuide.details` |
| Something an Avatar can cast | One line in `SecondLawAvatars.MOVES` |
| A block that ages | `BlockAging.becomes(...)` |
| Something outside the Pathway that borrows Old Age or the broken pace of time (The Last Hourglass) | `SecondLawGlass`: `oldAge`, `endOldAge`, `brokenSpeed`, `slips`, `castLate` |
| Something outside the Pathway that lends, strengthens or widens a disease (The Last Hourglass) | A `Strain.Rule` (`Strain.addRule`, [SPELL_KIT.md](../../SPELL_KIT.md#strainrule-a-disease-from-outside-the-pathway)): a lent Strain, symptoms over the slots, strength, showing in the undead, sparing nobody or someone. Read with `Strain.of`, change with `Strain.own`, tell the sick with `Cases.reshape` |

### Where the build differs from the design below

- Rot shows as grey and rust-coloured patches on a body, not as a full grey tint.
- A Strain spares harmless animals and villagers when it spreads by itself, and Decline and Ragnarök follow it. My Strain has the switch.
- Villages that are only farms are safe from the Corruption Aura.
- The Office, Avatars, and tainted chests and water are not kept over a restart or relog. The Colonies in Avatars come back.
- Certain Death pierces: no ward, Embodiment or Reservoir answers it. A stand-in or an Avatar dies in place of the real one.
- Whatever has more than 150 max health counts as a boss.
- Rare symptoms, slots, strength and the regrowth of Colonies were raised after the design (luka, 2026-12-23). Colonies no longer starve.
- Everything can catch the Strain (luka, 2026-12-24) except its owner, their friends and players of this Pathway. `Cases.TAKES_ALL` is the Sequence
  from which symptoms show in the undead, golems and spirits.
- Equilibrium moves a boss by 8% of its health at most.
- Sure Hit needs an enemy you look at or saw in the last 5 seconds. Its three whip blows do your weapon's damage.
- Old Age gives 80 Rot in all, so it kills whoever had about 20 before.
- The Arrow does not stop someone from casting a fresh shield, and fire still goes out.
- The Hanged Man can still keep a soul from what died in The Years Fall.
- At Sequence 0 the form menu offers the swollen body always with the hand grown.

## The idea

Second Law is the pathway that wins by lasting. You raise one disease of your own, and everything it touches loses something it never gets back. A creature can be cured of the disease. It cannot be cured of what the disease already took.

Everything here is a proposal and nothing is built. It was designed from the wiki text alone, without looking at the Second Law pathway that is in the mod now.

| Seq | Name | What it adds in play |
| --- | --- | --- |
| 9 | Patient | Carry your own Strain and open your wounds to spread it |
| 8 | Secretary | Speak for a village, a team or a pack. Strong with your staff around, weak alone |
| 7 | Vermin | Hollow out a group from inside, feed on it, then make it collapse |
| 6 | Disease Envoy | Spread in silence, set off every case at once, mutate the Strain in the middle of a fight |
| 5 | Child of Decay | Rot flesh, split your body, grow back out of someone you infected |
| 4 | Doomed One | A field where everything declines, a beam that always kills, a beam that always hits, real Avatars |
| 3 | Left Hand of Decay | One hand that nobody may look at |
| 2 | Time Giant | Hurry, slow or break the pace of time, and cut an event into beginning, process and outcome |
| 1 | God of Decay | Old age, the death that wards and stand-ins cannot stop |
| 0 | Second Law | Nothing can be undone any more. Then Ragnarök |

**How it feels to play.** Your first ten seconds in any fight are weak, and every ten seconds after that are better. You are strongest against groups, bosses with a lot of health, and anyone who wants a long fight. You struggle against burst damage, fire, purifiers, and a single enemy who knows to run away and wait.

## The systems underneath

Three things carry the whole pathway: your **Strain** (the disease you built), your **Colonies** (the pathogens living in you), and **Rot** (what your victims have lost for good).

*Diagram: The disease can be cured, the Rot it leaves cannot (How the parts of the pathway feed each other)*

every case and every death feeds your Colonies\
a cure never gives this back\
Your Colonies · The pathogens living in you · Spent to spread and survive\
Your Strain · The one disease you built · Symptoms and ways to travel\
A victim falls ill · Incubation, symptoms, crisis · Milk, cleansing or fire cure it\
Decay and time · From Sequence 4 · Add Rot without the disease\
Rot, 0 to 100 · What the victim has lost · Time never lowers it\
The end · At 100 it cannot heal and dies · Old Age and Ragnarök use Rot

### Your Strain

You have one disease and it is yours. You name it, choose what it does and how it travels, and it grows with you from Sequence 9 to 0. Death messages use its name: “Steve died of Grey Cough”. You, your friends and your servants never catch it.

| Sequence | Symptoms it can carry | Ways it can travel, besides contact | Rare ones among them | Strength | A Colony grows back every |
| --- | --- | --- | --- | --- | --- |
| 9 | 1 | none | 1 | 1 | 20 s |
| 8 | 2 | 1 | 1 | 1 | 15 s |
| 7 | 2 | 2 | 1 | 1 | 12 s |
| 6 | 3 | 3 | 2 | 1.1 | 10 s |
| 5 | 4 | 3 | 2 | 1.2 | 8 s |
| 4 | 5 | 4 | 3 | 1.6 | 5 s |
| 3 | 6 | 4 | 3 | 1.8 | 4 s |
| 2 | 7 | 5 | 4 | 2.3 | 3 s |
| 1 | 8 | 5 | 5 | 2.7 | 2 s |
| 0 | 10 | 5 | 7 | 3.5 | 1 s |

- **Rare ones** take normal symptom slots. A Beyonder mob's own disease holds 5 symptoms and 3 ways to travel at most.
- **Strength** multiplies the damage and the Rot of the disease. Slowness, chances and holds grow with its root, and a hold that comes
  back takes at most 60% of the time. The numbers in the tables below are those of Sequence 9.
- A victim above its owner feels less of it, a boss a third of what is added, and a player nothing of what is added to a mob's disease.
- **Before Sequence 4** the symptoms alone cannot kill a boss or anyone as strong as their owner or stronger: they keep 30% of their
  health. The Rot, burning and everybody's blows still can.
- All of these are single lines: `Strain` (slots, strength), `Colonies.GROWS_EVERY`, `Cases.KILLS_ANYONE` and `SPARED`.
- `/secondlaw symptoms unlock [player]` opens every symptom and way to travel, `lock` takes that and the samples back.

Every case runs the same course:

| Stage | Lasts | What happens |
| --- | --- | --- |
| Incubation | 8 s | The victim notices nothing, but can already pass it on |
| Symptoms | 16 s | Your chosen symptoms work. 1 Rot every 2 seconds |
| Crisis | 10 s | Symptoms are twice as strong, everything within 4 blocks catches it. 1 Rot every second |

**Immunity.** A victim who gets through the course, or is cured, is immune to that Strain for 60 seconds. Changing one symptom makes it a new Strain, and nobody is immune to that. From Sequence 5 it changes by itself and immunity no longer exists.

**Cures.** Milk and any cleanse end the disease at any stage. Burning for 3 seconds ends it during Incubation. None of them gives back Rot.

| Symptom | From | What it does |
| --- | --- | --- |
| Fever | 9 | 1 damage a second, or 1% of max health if that is more (5 at most) |
| Sores | 9 | Every blow it takes does 10% more and infects whatever stands within 2 blocks |
| Cough | 9 | Every 4 seconds it stops for half a second, which breaks a drawn bow or a cast |
| Fatigue | 8 | Attacks 25% slower and cannot sprint |
| Delirium | 7 | Mobs swing at the wrong target. A player’s view sways and shows enemies that are not there |
| Laziness | 6 | Every 6 seconds it stands still for 1.5 seconds and cannot be bothered to use abilities. Hitting it wakes it |
| Obesity | 6 | It swells: 25% slower, cannot jump a full block, falls hurt three times as much, and it is easier to hit |
| Degeneracy | 6 | It forgets its cause, leaves its pack or master, and grabs for items. A player’s heals and buffs stop reaching friends |
| Necrosis | 5 | Half of any healing it receives becomes damage |
| Tumours | 5 | Each second 1% of its max health goes into a growth. When the case ends, the growth bursts for what it ate (40 at most) within 4 blocks |
| Brittle Blood | 4 | Critical hits and falls tear a vessel for 8% of max health, once every 2 seconds at most |
| Failing Mind | 4 | It forgets one of its abilities until the case ends |
| Short Course | 2 | The disease runs three times as fast and takes the same toll |
| Senescence | 1 | It ages: 1% of max health gone each second, and that part does not come back with a cure |

| Way to travel | From | How it spreads |
| --- | --- | --- |
| Contact | 9 | Always there: touching bodies and landing blows |
| Air | 8 | Anyone who stays within 3 blocks for 2 seconds |
| Water | 8 | Anyone wet within 16 blocks, so rain and rivers are yours |
| Blood | 7 | Whoever the victim strikes, and whoever strikes the victim |
| Tainted goods | 7 | The first to pick up, eat or open something the victim touched |
| Vermin | 6 | A dead victim releases two sick silverfish that hunt for you |

Each symptom and each way to travel is one entry in a list, so adding another later takes a few lines.

### Samples

Fifteen rare symptoms cannot be learned by advancing. You take them as samples from 6 mobs and from Beyonders of 9 pathways.

- **How to take one.** Infect the creature with your Strain and stay within 32 blocks until its case reaches Crisis or it dies sick. The undead and golems also give theirs if you kill it at 50 Rot or more.
- **Beyonders** can be mobs or players, of any Sequence. A player loses nothing by it.
- **You keep it for good,** through death too. Each sample is found once.
- **Using it.** A rare symptom takes one of your normal symptom slots. How many fit is in the table under Your Strain.

| Mob | Where it lives | Rare symptom | What it does |
| --- | --- | --- | --- |
| Warden | Ancient cities in the deep dark | Deafness | Mobs notice nothing further than 5 blocks away. A player hears no sound at all. Blows from behind do 40% more. |
| Phantom | The night sky, after three nights without sleep | Sleeplessness | No natural healing, and it hits 4% weaker each second, down to 15%. |
| Shulker | End cities | Weightlessness | Every 5 seconds it drifts 3 blocks up and drops, and falls hurt it twice as much. |
| Enderman | The End, warped forests, the Overworld at night | Displacement | Every second blow tears it away to a random spot within 8 blocks, for 3 damage. |
| Cave spider | Mineshafts | Black Blood | A poison that does not stop at half a heart: 2 damage a second, or 1.5% of its max health if that is more (5 at most). |
| Guardian | Ocean monuments | Lead Limbs | It walks 30% slower, sinks in water, cannot jump and is dragged down out of flight. |

| Pathway | Rare symptom | What it does |
| --- | --- | --- |
| Sun | Photophobia | Bright light burns it for 3 damage a second, or 2% of its max health if that is more (6 at most). |
| Servant Of Concealment | Sleeping Sickness | It falls asleep for 3 seconds every 8. A blow wakes it. |
| Red Priest | Burning Blood | Each blow it takes sets it alight for 3 seconds and does 3 more damage, and fire no longer cures your Strain. |
| Demoness | Relapse | Once cured, it falls ill again after 5 seconds, straight into Crisis, up to three times. |
| Death | Grave Call | If it dies sick, it rises and fights for you for 90 seconds. Not players or bosses. |
| Error | Stolen Vigour | Its good effects pass to you, one every 2 seconds. With none left it loses 4 health instead. |
| Fool | Puppet Limbs | Every 5 seconds its body strikes its nearest ally, half again as hard as it would. |
| Wheel Of Fortune | Ill Luck | It gains 1 Misfortune every second. |
| Tyrant | Storm in the Lungs | Every 3 seconds a spark jumps to three others within 6 blocks for 5 damage and infects them. |

**The sample book.** Type /beyonder and open the **Samples** tab of your pathway guide. It has a page entry for each of the 15: a picture, where to find it, how to take it, what the symptom does, and whether you have it. All places are shown from the start, and the top of the tab counts what you have found, such as 4 of 15. For the pathways it explains that any hostile mob has a small chance to be a Beyonder, that bosses are the best chance, and that the name above its head shows its pathway.

A new sample is one entry in the list, and the book shows it by itself.

### Colonies

Colonies are your ammunition early on and your spare lives later. A small counter next to the hotbar shows them.

- **You gain** 1 when the Strain infects a new creature, 2 when a sick creature dies, 1 for each heart you lose, and 3 for eating rotten flesh or spoiled food.
- **You spend** them on spreading, splitting and not dying.
- **They grow back** by themselves, from one every 20 seconds at Sequence 9 to one a second at Sequence 0.
- **They burn.** Every point of fire damage you take kills one.

| Sequence | 9 | 8 | 7 | 6 | 5 | 4 | 3 | 2 | 1 and 0 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Most you can carry | 10 | 15 | 20 | 30 | 40 | 60 | 70 | 80 | 100 |

### Rot

Every creature has Rot from 0 to 100, and time never lowers it. That one rule is the pathway.

| Rot | Name | What it means for the creature |
| --- | --- | --- |
| 25 | Spoiled | Heals 25% less, and good effects run out 50% faster |
| 50 | Declining | Deals 20% less damage, moves 10% slower, armour and weapon wear out by themselves |
| 75 | Failing | One in four of its blows and abilities fails. Heals 75% less |
| 100 | Ended | Cannot heal, and loses 3% of max health a second until it dies. Bosses and players lose 1%. From Sequence 4, ordinary creatures die at once |

- **The strong rot slower.** Each Sequence a target stands above you takes 15% off the Rot it gains, down to a quarter. Bosses gain half.
- **Only purity lowers it.** A purifying ability of the Sun or Twilight Giant pathway, or an enchanted golden apple, takes away 25.
- **Death resets it.** So does an ability that starts a life over, such as Reincarnation.
- **Players get a way out.** A player who has gained no Rot for 3 minutes loses 1 a second.

### What is not alive

| Kind of body | Disease | Rot |
| --- | --- | --- |
| Living things | Yes | Normal |
| The undead | They carry it and pass it on. Symptoms from Sequence 4 | Twice as fast |
| Golems, machines, constructs | The same as the undead | Normal. They rust |
| Spirits and elementals | The same as the undead | Half |

This way no fight leaves you empty-handed. The Strain is the fast weapon against the living, and Rot works on everything.

### Organisations

Sequences 8 and 7 work on groups, so the game needs to know who belongs together. Everyone belongs to at most one.

| Organisation | Members |
| --- | --- |
| Village | Its villagers, golems and cats |
| Pack | Three or more hostile mobs of one kind within 24 blocks, a patrol, a raid, a bastion |
| Court | A master and everything that serves it: servants, marionettes, summons, pets |
| Team | A player, their friends, and the Beyonder mobs who follow them |

## The seven keys

Every key is a wheel: sneak + key opens it, the key alone repeats your last pick. There are no cooldowns. Spirituality and Colonies are the limits. Damage grows 15% for each Sequence past the one an ability unlocks at.

| Key | Wheel | Opens at | Entries | Shows as |
| --- | --- | --- | --- | --- |
| 1 (G) | Patient | 9 | 5 | Ring |
| 2 (H) | Office | 8 | 5 | Ring |
| 3 (J) | Corruption | 7 | 4 | Ring |
| 4 (K) | Disease | 6 | 6 | Ring |
| 5 (L) | Putrid Body | 5 | 6 | Ring |
| 6 (N) | Decay and Doom | 4 | 6 | Ring |
| 7 (M) | Time and the End | 2 | 9 | List |

## Key 1: Patient (Sequence 9)

A Patient fights by being sick near people. You hurt yourself a little to hurt everyone else more.

| Entry | Seq | Cost | What it does |
| --- | --- | --- | --- |
| Open an Ulcer | 9 | 30 + 1 heart | A sore on your body bursts. Everything within 4 blocks is infected, and for 6 seconds so is anyone who comes within 2. Half a block wider each Sequence. |
| Spit | 9 | 30 + 1 Colony | A glob that flies 16 blocks, does 3 damage and infects. In the face it blinds for 1 second. |
| Taint | 9 | 30 | Coat your hand or weapon: your next 5 hits infect and do 2 more damage. Aimed at food, a chest or water, it taints that for 5 minutes instead. |
| Sickbed | 9 | 45 | Lie down where you are for up to 5 seconds. You heal a heart and grow a Colony each second, and mobs you have not just hit lose interest in the dying. Moving ends it. |
| My Strain | 9 | Free | Open your Strain: name it, pick its symptoms and how it travels. Changes only outside a fight. |

**The first choice you make.** With one symptom, Fever kills slowly, Sores helps in a brawl, and Cough stops archers. That choice already feels like your own pathway at Sequence 9.

## Key 2: Office (Sequence 8)

A Secretary is powerful while speaking for an organisation and nearly powerless without one. **Staff** means members of your organisation within 32 blocks. Each one gives you 4% more damage and 3% less damage taken, for up to 10. With no staff nearby, everything on this key lasts half as long.

| Entry | Seq | Cost | What it does |
| --- | --- | --- | --- |
| Take Office | 8 | 60 | Choose who you speak for: your team, or the village you stand in. From Vermin (7) also a hostile pack, which then takes you for one of its own until you strike it. |
| Pending Approval | 8 | 80 | For 8 seconds, all damage one enemy does to you and your staff is filed and arrives 3 seconds late. |
| Pass It Down | 8 | 90 | For 10 seconds, half of every blow on you lands on the healthiest member of your staff instead. It never takes them below 1 heart. |
| Loophole | 8 | 100 | The next rule, hold, silence, contract or domain that would bind you in the next 20 seconds does not apply to you for 10 seconds. |
| Read the Superior | 8 | 40 | For 15 seconds you know the mind of the strongest creature within 48 blocks: whom it commands, whom it strikes next and what it is about to cast. |

**Pending Approval is the trick to learn.** A filed blow is denied, and never lands, if one of these is true when it comes due:

- the victim has moved 6 blocks from where they were hit
- the attacker is dead, held or silenced

So it rewards moving and stunning, and it gives a dying friend three seconds to be saved.

## Key 3: Corruption (Sequence 7)

A Vermin is little threat to one person and a disaster for a village. Members of an organisation can be **hollowed**. A hollow one looks the same as before, but it never harms you, it counts as your staff, and it gains 1 Rot every 2 seconds.

| Entry | Seq | Cost | What it does |
| --- | --- | --- | --- |
| Corrupt | 7 | 300 | A creature within 24 blocks gives up its principles for 15 seconds. It fights only for itself, ignores its master and grabs what it can. If it belongs to an organisation, it is hollowed. |
| Parasitic Counterpart | 7 | 500 | Replace one creature, no boss and no stronger than you, with something that wears its face. Every 8 seconds it hollows another member within 16 blocks. One at a time, 2 from Sequence 5, 3 from Sequence 3. |
| Live Off the Host | 7 | 200, then 20 a second | Every 2 seconds each hollow member within 48 blocks feeds you a quarter of a heart and 0.5% of your spirituality, and gains 1 Rot. Ten members count at most. |
| Collapse | 7 | 800 | Only when at least half of the organisation is hollow. Push, and it falls. |

**When an organisation collapses:**

- Hollow ordinary creatures drop dead. Hollow bosses and Beyonders lose 30% of their max health and gain 25 Rot.
- Everyone who was still honest panics, and turns on whoever is nearest for 10 seconds.
- Each death gives you 2 Colonies and 3% of your spirituality.
- A raid that collapses counts as beaten. In a village, the hollow villagers die and nothing else about the village changes.

**Players are never taken over.** Corrupt makes a player’s heals, shields and buffs work only on themselves for 8 seconds. A Counterpart cannot replace a player, only hide among their servants and pets.

## Key 4: Disease (Sequence 6)

A Disease Envoy decides when the plague begins. Up to now the Strain ran by itself, and from here on you conduct it.

| Entry | Seq | Cost | What it does |
| --- | --- | --- | --- |
| Release | 6 | 1200 + 3 Colonies | A breath of pathogens infects everything within 12 blocks of you, or of the spot you aim at. 18 blocks at Sequence 5, and as wide as Decline from Sequence 4. |
| Let It Sleep | 6 | 800 | For up to 5 minutes every case stays in Incubation. It spreads, nobody notices, nothing shows. |
| Outbreak | 6 | 1500 | Every case within 48 blocks jumps straight to Crisis, awake or asleep. |
| Mutate | 6 | 600 + 2 Colonies | Swap one symptom in the middle of a fight. All current victims get the new one, and nobody is immune any more. |
| Patient Zero | 6 | 1800 + 3 Colonies | One enemy stays in Crisis for 60 seconds and only purification can cure it. When it dies, it bursts and infects 8 blocks. |
| Call It Back | 6 | 500 | Draw every disease, poison and wither out of a friend or yourself. Each one becomes 2 Colonies. |

**The big play:** Let It Sleep, walk through a crowd or let a Counterpart carry it, then Outbreak. A whole camp falls ill in the same second and never saw you.

## Key 5: Putrid Body (Sequence 5)

A Child of Decay is no longer a person who carries pathogens. It is pathogens in the shape of a person, and shapes can be changed.

| Entry | Seq | Cost | What it does |
| --- | --- | --- | --- |
| Rot Away | 5 | 3500 | One enemy within 24 blocks rots alive for 10 seconds: 4 damage a second, 1 more each second, and 20 Rot. Halfway through, what it holds falls from its hand. If it dies, the body bursts and infects 5 blocks. |
| Dissolve | 5 | 3000 | For 6 seconds you are a drifting cloud. You fly, slip through any gap, leave every hold behind, and infect whom you pass through. Blows do nothing, but fire does double. |
| Divide | 5 | 4500 + 10 Colonies | Tear off a limb and let it grow into a second you. See below. |
| Reservoir | 5 | 5000 + 5 Colonies | Hide a part of yourself in a sick creature. If you are killed, you grow out of it at half health and it dies. A boss or player loses 20% health instead. |
| Burst | 4 | 9000 + 15 Colonies | Come apart as lances of light, then gather again up to 24 blocks away or at an Avatar. Choose what the light is: Certain Death or Sure Hit. |
| Mythical Form | 4 | 12000 | See Mythical Forms. |

**Divide grows into Avatars.** The Colonies that make up a body are locked in it until it dies or returns to you.

| Sequence | What Divide makes |
| --- | --- |
| 5 | One copy with 40% of your health that fights by hand and infects. It lasts a minute, and you miss a fifth of your health until it returns. |
| 4 | One Avatar: your full health, your level, no time limit. It uses keys 1, 4 and 6 by itself, but there is only one Left Hand and it is yours. |
| 3 | Two Avatars |
| 2 | Three |
| 1 | Four |
| 0 | Six |

- Aim at an Avatar and pick Divide again to trade places with it.
- When your body dies, your mind wakes up in the nearest Avatar.
- A killing blow on one does nothing to the others. A curse or a shared-damage link on one reaches them all, and that is the way to beat them.

**Burst, either way.** Certain Death strikes everything within 8 blocks, friends included. Sure Hit finds up to 12 enemies within 24 blocks and no one else. It can never be both.

## Key 6: Decay and Doom (Sequence 4)

From here on the pathway deals in certainty. One rule holds for all of it, straight from the book: **a strike is certain to hit or certain to kill, never both.**

| Entry | Seq | Cost | What it does |
| --- | --- | --- | --- |
| Decline | 4 | 10000, then 500 a second | A field around you in which everything declines: enemies, their powers, and the world. |
| Certain Death | 4 | 14000 | A greenish-black beam, 64 blocks, straight ahead. It gathers for a second and can be dodged. Whoever it touches dies. |
| Sure Hit | 4 | 7000 | A dark yellow beam, 48 blocks, no warning. It turns corners and cannot miss. 30 damage and your Strain. |
| The Left Hand | 3 | 25000 | Raise your left hand for up to 6 seconds. Nobody may look at it. |
| Withering Palm | 3 | 9000 | Hold the palm before you for 3 seconds. Arrows, blows and abilities from the front wither to nothing, and whoever touches it gains 10 Rot. |
| Grave Dirt | 3 | 6000 | Rip up a fistful of ground and throw it with the force of rifle bullets: 12 pieces, 40 blocks, 8 damage and 2 Rot each. |

### Decline

The radius is 48 blocks at Sequence 4, 64 at 3, 96 at 2 and 128 from 1. The book says 3 kilometres, which is more than Minecraft keeps loaded.

- **Enemies** gain 1 Rot every 2 seconds, and 1 a second within 16 blocks of you.
- **Powers rot too.** Shields, domes, walls, fields, summons and conjured weapons lose 5% of their strength or time each second. Shots lose force the further they fly. Flames go out after 3 seconds, black ones too.
- **The world ages.** Wood sags, iron rusts, stone turns to cobble and gravel, crops wither. It grows back after 5 minutes.
- Purifying light inside the field holds it off and halves its effect there.

### Certain Death

| Who is hit | What happens |
| --- | --- |
| Ordinary creatures and Sequences 9 to 5 | Dies |
| Sequence 4 and stronger, up to your own | Loses 40% of max health and is Dying: 1.5% more each second for 30 seconds, until purified |
| Stronger than you | Loses 20%, Dying for 10 seconds |
| Bosses | Loses 8%, 15 Rot, Dying for 10 seconds |

Stand-ins, decoys and Avatars die in place of the real one. That is the whole defence, along with stepping aside.

### Sure Hit

It strikes the body you saw when you fired. Swapping with a stand-in afterwards does not help. Only an illusion that hides which body is real can fool it. For the next 10 seconds your arm carries it too: three blows of yours lash out like a whip, reach 16 blocks and cannot miss.

### The Left Hand

While it is raised, any enemy within 48 blocks who has you in view sees nothing but the hand. It fills the whole screen, swollen, blue and translucent.

- They cannot move, look away or use abilities, and gain 20 Rot a second. Ordinary creatures are gone in 5 seconds.
- Angels (Sequence 2 and stronger) can tear their eyes away after 1 second. Bosses gain Rot at half speed.
- Looking through a clone, summon or projection counts. The harm goes back to its owner.
- You walk slowly and can do nothing else. A single blow for 15% of your max health, from someone who is not looking, lowers the hand.
- **The defence is to turn your back.** A deep heartbeat sounds one second before the hand opens, so a player who knows it has time.

**The price of the hand.** All your growth went into it. While you are exactly Sequence 3, every other ability keeps its Sequence 4 strength and you have 2 hearts fewer. From Sequence 2 both come back.

## Key 7: Time and the End (Sequence 2)

This key has 9 entries, so it opens as a list in three groups. The rule for time: **you can hurry it, slow it and break it. You can never stop it or turn it back.** That keeps you apart from the Error and Eternal Aeon pathways.

| Group | Entry | Seq | Cost | What it does |
| --- | --- | --- | --- | --- |
| Time | The River’s Pace | 2 | 22000 | Choose the pace of time in 24 blocks for 15 seconds: Faster, Slower or Broken. |
| Time | Cut the Moment | 2 | 30000 | Every event has a beginning, a process and an outcome. Take one of them away. |
| Senescence | Old Age | 1 | 45000 | One enemy within 32 blocks grows old in 20 seconds. |
| Senescence | The Years Fall | 1 | 50000 | For 20 seconds a year passes every second within 48 blocks. |
| Senescence | It Is Obsolete | 1 | 35000 | Pick one thing in sight. It is too old to work any more. |
| Second Law | The Arrow | 0 | 60000 | For 40 seconds, within 64 blocks, nothing can be undone. |
| Second Law | Equilibrium | 0 | 55000 | All warmth evens out. Everyone’s health moves to the same share. |
| Second Law | One Virus | 0 | 20000 | Pick any creature that carries your Strain, in any dimension. You step out of it. |
| Second Law | Ragnarök | 0 | 78400 | The Twilight of the Gods. One minute, and then the end. |

### Time (Sequence 2)

| The River’s Pace | What changes |
| --- | --- |
| Faster | Sickness, Rot, burning, shields, buffs and summons all run three times as fast. Bodies do not |
| Slower | Enemies, shots and falling things move at a third of their speed. Your side does not notice |
| Broken | Each enemy’s speed jumps between a third and double every second, and nothing it times comes out right |

| Cut the Moment | What happens |
| --- | --- |
| No beginning | Your next 3 abilities need no wind-up and cannot be interrupted. Certain Death fires without its warning second |
| No process | Whatever is under way on one creature is over now. The whole course of the disease, Rot Away, burning or Dying lands in one moment |
| No outcome | The next 3 things one enemy does begin, happen, and lead to nothing. It still pays for them |

### Senescence (Sequence 1)

**Old Age.** Each second the target loses 3% of its max health, speed and damage, and gains 4 Rot. So 20 Rot from earlier in the fight is enough to finish it: at 100 it dies of old age. Death wards, stand-ins and saves do nothing, because nobody killed it. Only an ability that starts life over can bring it back: the Resurrection of the Fool’s Mask, and the Reincarnation of the Death and Wheel Of Fortune pathways.

**The Years Fall.** Enemies gain 3 Rot a second. Calves become cows, wheat ripens and then rots, iron rusts, the undead crumble. What dies here is dust, so nobody can raise it again.

**It Is Obsolete.** The list shows what is around you:

- a field, dome or domain: it ends
- a conjured weapon, armour or summon: it crumbles
- a sealed artifact: it falls asleep for 2 minutes
- the last ability an enemy used: it cannot use that one for a minute
- a buff or ward on someone: it has run out

## Sequence 0: Second Law

**The Arrow.** Nobody inside heals, is cleansed, rewinds, renews a shield or comes back from death. That includes you and your friends. All Rot rises by 1 a second. You are the one who planned for this.

**Equilibrium.** Over 5 seconds the health of everyone within 48 blocks, as a share of their maximum, flows from the full to the empty until it is equal. You count too. At the edge of death among healthy enemies it is the best heal in the mod. When you are winning it is a gift to them.

**Ragnarök.** The sky over 96 blocks turns the colour of an old bruise and a horn sounds.

1. For 60 seconds every enemy inside gains Rot, half a point a second at first and 1.5 at the end. A fresh enemy your own Sequence reaches 60.
2. You cannot leave the field. If your last body dies or someone drives you out, it stops.
3. At the last horn, everything at 75 Rot or more ends. Everything below that loses its Rot as a percentage of its max health. Bosses lose half as much and do not end outright.
4. Then your Avatars, Reservoirs and all your Colonies die too. The Second Law makes no exceptions.

Enemies can run or can try to stop you. Both are meant to be real choices, so everyone inside sees the minute count down.

## Passives and Mythical Forms

Passives are always on, cost no spirituality, and each stays as you advance.

| Seq | Passive | What it does |
| --- | --- | --- |
| 9 | Disease Constitution | Poison, hunger and every disease do not take. Rotten food is safe and feeds your Colonies. Two more hearts. |
| 9 | Contagious | Whoever hits you by hand has a 25% chance to catch your Strain. |
| 8 | Eloquence | Villagers trade 20% cheaper. The price is your empathy: healing you give to others is 10% weaker. |
| 7 | Corruption Aura | Now and then a member of an organisation within 12 blocks is hollowed without a word from you, about one every 20 seconds. |
| 6 | Nose for Sickness | You see every sick creature within 48 blocks through walls, with its stage and its Rot. |
| 5 | Embodiment | A killing blow costs 15 Colonies instead of your life, once every 20 seconds. |
| 4 | Partial Godhood | Four more hearts and Resistance I. Arrows and thrown things within 6 blocks of you lose a quarter of their force. |
| 3 | Prayers | You hear those within 256 blocks who pray to the Monarch of Decay at a Ritual Table, and can answer. |
| 3 | Sudden Onset | Your Strain can skip Incubation, so symptoms start the moment someone catches it. You switch this on or off in My Strain. |
| 2 | Out of Step | Enemies within 12 blocks are 20% slower, and what is put on you runs out in half the time. |
| 1 | The Most Terrible Pathogen | Only a purifier of your Sequence or stronger can lower Rot you caused. Nothing slows you. |
| 0 | Virus Incarnation | You have no single body. While any creature carries your Strain and you hold at least 20 Colonies, death costs you all of them and you stand up out of the nearest carrier at half health. |
| 0 | Entropy | Everything an enemy does within 64 blocks adds to its Rot: each blow and each ability, 1. |

**Mythical Form.** The body changes with every step, and three of the shapes come straight from the wiki.

| Seq | Shape | What it does | Lasts |
| --- | --- | --- | --- |
| 4 | A swollen, blackish-blue body twice your size, made of pathogens | Blows do half. Each one that lands bursts a sore and infects 5 blocks. Afterwards you are weak and slow for 10 seconds. | 30 s |
| 3 | The same body, with the Left Hand grown as large as a door | Raising the hand costs half and lasts 9 seconds. | 45 s |
| 2 | Time Giant: a giant of water-coloured time, 8 blocks tall | Everything slows as it comes near you, to a third of its speed when it touches you. Shots hang in the air. | 60 s |
| 1 | God of Decay: a hunched, ancient figure 12 blocks tall that looks harmless | Every blow against you ages the one who struck: 5 Rot. You take 40% less damage. | Until ended |
| 0 | You choose any of the three, and may change between them | Everything above, without the weakness. | Until ended |

### Look and sound

- **Colours:** yellow-green (#B7C23A), swollen blue-black (#2A3144), dark yellow for Sure Hit (#B8901F), greenish black for Certain Death (#16301F), pale water for time (#BFD8DC). Everything loses colour as its Rot rises.
- **Each part has its own look:** drifting motes and flies for disease, stamped paper and red ink for the Secretary, flaking and rust for decay, slow falling water for time.
- **Sounds:** a wet cough, a rubber stamp, flies, a creaking beam, dripping water that keeps time, the horn of Ragnarök.
- **Sickly, not bloody.** Swelling, sores and dust, no gore.

## Balance and counterplay

Every way this pathway has of not dying is paid in Colonies: Avatars, Reservoirs, Embodiment and Virus Incarnation. Take the Colonies away and it dies like anyone else.

When a blow would kill you, they are used in this order: Embodiment (5), an Avatar (4), a Reservoir (5), Virus Incarnation (0). Only one of them answers each blow.

- **Fire** burns Colonies and stops young infections. It is the cheap answer at every Sequence.
- **Distance** starves it. No sick creatures means Colonies only grow back slowly, and a player who leaves for 3 minutes starts to recover.
- **Burst** beats it early. Rot needs time, and the Strain shows nothing for its first 8 seconds.
- **Purifiers** are the natural enemy, since they are the only ones who can lower Rot.
- **One curse for all.** Shared damage and curses reach every Avatar through any one of them.
- **Turning your back** beats the Left Hand, and stepping aside beats Certain Death.
- **The Secretary stands alone badly.** Kill the staff first.

### Against other pathways

| Pathway | What happens when they meet |
| --- | --- |
| Sun, and the Dawn of Twilight Giant | Purifying cures the disease and takes 25 Rot. Decline works at half strength in their light |
| Twilight Giant from Glory (2) | It cannot be decayed by anyone weaker. A God of Decay and a Twilight Giant are an even match: Rot at half speed |
| Demoness | Black flame burns Colonies and disease. Inside Decline it goes out after 3 seconds, unless the Demoness is the stronger Sequence |
| Fool, Error and anyone with a stand-in | The stand-in dies to Certain Death in their place. It does not help against Old Age |
| Duke Of Entropy and Justiciar | Loophole slips one Decree or Prohibition. The Duke Of Entropy’s Fallen are a Court, so they can be hollowed |
| Hanged Man, Death, Red Priest | Their servants are a Court too. A Vermin inside a Legion is a real danger to its owner |
| Moon, Beauty Goddess (1) | It ages in numbers but never in looks, as in the book |
| Chaos Mist | “Nothing Is Certain” can undo a Certain Death. Inside The Arrow it cannot |
| Eternal Aeon | A Circle would repeat what happened, and The Arrow forbids it. When both are at Sequence 0, an even coin toss both players see |

## Beyonder mobs of this pathway

Each one teaches the player how to fight the pathway.

| Seq | How the mob fights | What the player learns |
| --- | --- | --- |
| 9 to 7 | Infects by touch and spit. A Secretary leads its pack and passes its wounds to the others. A Vermin hollows villagers | Kill the staff first, carry milk |
| 6 and 5 | Spreads in silence, then an Outbreak. Comes back once out of a sick mob nearby | Cure or kill the sick ones, use fire |
| 4 | Decline, and Certain Death with a clear one-second warning | Step aside |
| 3 | The heartbeat, then the hand | Turn your back |
| 2 to 0 | Changes the pace of time, ages you, and at 0 begins Ragnarök once, below half health | Finish it fast |

Its Strain is rolled at random with a random name, so no two of these mobs are the same.
