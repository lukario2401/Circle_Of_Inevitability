# Angel Of Redemption Pathway: Design

*Circle Of Inevitability, docs/pathways/angel_of_redemption/ANGEL_OF_REDEMPTION.md. Status: built (2026-12-08), every key on main; see Built so far. The working draft is the Claude Doc "Eternal Aeon Pathway: Design" (https://claude.ai/artifact/PBeSvgKoKmjhX3RTWuY1ij); keep the two in step. When the code is written, add a "What is built" section as in PALE_EMPEROR.md.*

## At a glance

The Angel Of Redemption is a full new pathway (named after its Sequence 1; it was called the Eternal Aeon until 2026-12-09), Dancer (9) to Eternal Aeon (0), on 7 keys, built around one idea: **what is fated comes back around**. You dance spirits into your body, sign the ones you like into Contracts, swallow pain and let it out at the right moment, steal and trade pieces of other creatures' fates, close Circles that loop a target until its Destined Fate arrives, and at the top you walk the Past and the Future like rooms of a house. It is the pathway this mod is named after, so its systems tie into the ones already built (Luck, Misfortune, Grazing, sealed artifacts, the Ritual Table) instead of standing beside them.

Source: the two Fandom wiki pages luka pasted (Eternal Aeon Pathway, and its Abilities page). Everything below is a proposal: cut, rename or change anything.

| Seq | Name | What it brings in play |
| --- | --- | --- |
| 9 | Dancer | Ritual dances: borrow a nearby creature's power for 25 s, appease the Circle, ward yourself with a Wall of Spirituality |
| 8 | Alms Monk | Luck Intuition, and six Ritualistic Spells prayed with tulips and resin (prophecy from the undead, cursed gifts, animal hides, a fate stand-in, exorcism) |
| 7 | Contractee | Contracts: keep a creature's power for good, paid with a price and carried with a burden |
| 6 | Ascetic | Compression: endure, store emotions and strength, erupt as a giant |
| 5 | Fate Appropriator | The River of Fate: read it, take Fate Fragments, exchange them, curse with Magnified Fate and Fate Rituals |
| 4 | Circle Inhabitant | Circles: loop yourself, an enemy or a place, then deliver a Destined Fate. Incomplete Mythical Form |
| 3 | Sufferer (the Present) | A ledger of every great hurt you survived, and Reenactment to give it back |
| 2 | Sinner (the Past) | Return to a past moment or a past self, make old sins come due, plant a false Cause |
| 1 | Angel of Redemption (the Future) | Fix a fate, make a way out where there was none, redeem yourself through the River of Fate |
| 0 | Eternal Aeon | Cycle and Inevitability: name an end that nothing can stop, loop a whole battlefield |

**The sacred three.** Three is holy to this pathway (Past, Present, Future; Beginning, Process, End), so the numbers keep landing on it: 3 Prophecy questions, 3 starting Contracts, 3 stored Fate Fragments, Circles of 3, 6 or 9 loops, 3 targets for a Fixed Fate, a three-headed giant. A pathway-wide passive, Beginning, Process, End, makes every third cast count (see Passives).

**In code:** pathway name `"Angel Of Redemption"`, package `blasphemy_slate/beyonder_characteristics/angel_of_redemption/`; models, icons, data keys and `tools/model_gen/eternal_aeon` keep the old `eternal_aeon_` prefix. Colors: slate ash 0x8C93A8 (pathway color, free in `pathwayColor`), thorn black 0x1A161F, gray amber 0xA8916B, and tulip crimson 0xC2324B for every Destined Fate. The black thorn sigil (the mark on Lumian's chest) is the pathway's recurring picture: it glows on the caster's chest during dances, on a Circle's ring and on a fated target.

## The systems underneath

Six small systems carry the whole pathway. The wheels below are just doors into them. Each is written so a new creature, burden, fate or trigger is one line of code later.

### 1. The Bestiary (keys 1 and 3)

One declaration per creature feeds both the Summoning Dance (a loan of 60 s, up to 4 minutes) and Contracts (kept for good). A creature declares its **status** (the Sequence it counts as), its **power**, the **side effect** of being possessed by it, the **price** of a Contract and the **burden** a Contract leaves. You can call or sign a creature whose status is at most one Sequence stronger than yours. The starting list (14 vanilla creatures plus every Beyonder mob) is under Key 3.

```java
Bestiary.creature(EntityType.ENDERMAN, 7)
        .power("Ender Step", AngelOfRedemptionContracts::enderStep)
        .possession(SideEffect.WATER_BURNS)
        .price(Price.items(Items.ENDER_PEARL, 2).and(Price.blood(6)))
        .burden(ContractBurden.WATER_SHY);
```

### 2. Luck and Misfortune (keys 2 and 5)

No new resource: the pathway reads and moves the luck that already exists. `status/Luck` is a signed reserve from -100 to +100 on any living thing, and `status/Misfortune` is the 0 to 10 mishap meter (both from Snake Of Mercury). Alms Monks see them, curse with them and trade them; Fate Appropriators take them out as Fate Fragments.

### 3. Contracts (key 3)

A Contract keeps one power of one creature for good. It costs a **price** once (blood, items, experience, a max heart, a Beyonder Characteristic) and leaves a **burden** for as long as it holds (a weakness, an urge, a drain). Before signing you may **Negotiate** once: positive luck can cut the price a step, negative luck can raise it, and worshipping the Circle at a Ritual Table (friendship 50+) cuts it a step ("the backing of a great figure").

| Sequence | Contracts held | Notes |
| --- | --- | --- |
| Contractee (7) | 3 | A 4th and 5th are allowed, each with a doubled burden |
| Ascetic (6) | 8 | Mental Compression softens every burden by 30% |
| Fate Appropriator (5) to Eternal Aeon (0) | 12 | From 4 a Contract with a Demigod creature (status 4 or stronger) grows with your Sequence |

A contracted power never hits harder than its creature's status allows. A Sequence 7 Blaze's volley stays a Sequence 7 volley even at Sequence 3, which is the wiki's point: low Contracts fade at the Demigod level unless you sign stronger creatures. Annulling is free, but the burden lingers for one in-game day.

|  | Grazing (Profane Presbyter, Dark Angel) | Contracts (Angel Of Redemption) |
| --- | --- | --- |
| How you get it | Kill a Beyonder | Dance its spirit into you, then sign; nothing dies |
| What you get | The whole soul: every power and passive | One power per Contract |
| What it costs | Nothing beyond casting | A price once, a burden always |
| How strong | As the soul was | Capped at the creature's status |
| How many | 7 to 30 souls | 3, 8, then 12 |

### 4. Compression (key 4)

The Ascetic's **Pent-up** store, 0 to 100, shown as a small counter by the hotbar (`HudCounter`). It fills when Mental Compression swallows a Fear, Charm, Rage or Madness, and from a share of damage you Endure. It empties when you Erupt, and through **venting**: killing an enemy with a melee blow vents 25. If it sits at 100 for 30 s without venting you snap: 3 s of Strength II and you swing at whatever is nearest, friend or not. From Fate Appropriator (5) the same body also holds Fate Fragments.

### 5. Fate Fragments (key 5)

A Fate Fragment is a piece of a creature's fate, taken out and held in your body: 3 at Sequence 5 to 3, 6 at Sequence 2 and 1, 9 at Sequence 0. Held fragments have no timer and are kept through death (copied on respawn, the counter shown again); they leave only when given away. Heavier fates take longer to take, and the target must stay within 15 blocks while you hold the channel (you cannot attack it meanwhile, as in the wiki).

| Fragment | Taken from | Weight | What it carries |
| --- | --- | --- | --- |
| Fortune | Anything with luck above 0 | Light (2 s) | Its positive luck, up to 40 |
| Misfortune | Anything with luck below 0 or Misfortune | Light (2 s) | Its negative luck and Misfortune levels |
| Youth | A baby mob or villager | Medium (4 s) | Being young: a baby that loses it grows up; an adult that gets it becomes a baby |
| Flight | Anything that flies (phantom, bat, ghast, a player with flight) | Medium (4 s) | Its flight: the source falls and cannot fly for 30 s |
| Vigor | Any living thing | Heavy (6 s) | 20% of its max health, for 2 minutes |
| Death | A body that died in the last 30 s (`Fallen`) | Instant | The way it died: given to a living target, that death comes for it 5 s later |

A target stronger than you (a boss, or a better Sequence) doubles the time for each Sequence of difference. From Circle Inhabitant (4) any fragment is taken at once once you have read the target's River of Fate.

### 6. Circles (key 6) and Sufferings (key 7)

**Circles** loop a target back to how it was until its loops run out, then a Destined Fate lands (full rules under Key 6). While your Circle is open a counter by the hotbar tracks it ("Loop 1/3": loops spent out of all of them, red when the next loop is the last); a player inside someone else's Circle sees it too. Any Circle shows one with `circle.hud(icon, label)`; The Great Cycle leaves it off. **Sufferings** are the Sufferer's ledger: from Sequence 3, every hit you survive that took 10% or more of your max health is written down (what it was, how much it hurt, who did it). The 9 deepest are kept. If it was an ability, the ability itself is remembered (`Casts`), so Reenactment can throw the very same spell back. A hit that killed you counts double once a Circle brings you back, so dying inside your own Circle is how a Sufferer arms the worst Reenactments.

## The seven keys

Every key is a wheel, as in the Dark Angel and Pale Emperor: sneak + key chooses an entry, the key alone fires the last pick (`AbilityWheel.selectThenFire().noCooldowns()`). Spirituality is the main limit. The only cooldowns are the ones the lore names (a Circle of the same kind every 3 minutes, Through the River every 3 minutes). Damaging entries grow 15% for each Sequence past the one they unlock at, and anything that lasts can be ended by picking it again, free.

| Key | Wheel | Opens at | Entries | Shows as | Class |
| --- | --- | --- | --- | --- | --- |
| 1 (G) | Dance | Dancer (9) | 5 | Ring | `AngelOfRedemptionDance` |
| 2 (H) | Ritual Spells | Alms Monk (8) | 6 | Ring | `AngelOfRedemptionRituals` |
| 3 (J) | Contract Book | Contractee (7) | 2 + one per Contract (up to 14) | List | `AngelOfRedemptionContracts` |
| 4 (K) | Endurance | Ascetic (6) | 5 | Ring | `AngelOfRedemptionEndurance` |
| 5 (L) | River of Fate | Fate Appropriator (5) | 5 | Ring | `AngelOfRedemptionFate` |
| 6 (N) | The Circle | Circle Inhabitant (4) | 5 | Ring | `AngelOfRedemptionCircle` |
| 7 (M) | Past, Present, Future | Sufferer (3) | 10 | List, in four groups | `AngelOfRedemptionTrinity` |

Costs fit each Sequence's spirituality bar (Sequence 9 holds only 20, so its dances cost 5 to 15 and blood). From Sequence 2 the bar refills every tick, so the top entries are limited by the lore instead: Fragments held, Circle cooldowns, three Fixed Fates at once, Sufferings used up after three Reenactments.

## Key 1: Dance (from Dancer, 9)

The Dancer's whole power is ritual dance: spirituality radiates out, the mind goes quiet, and the unseen answers. Every dance is a short channel (`Channel`) with a dance pose, and while you dance you see living things through walls within 16 blocks, as with Spirit Vision.

| Entry | Seq | Cost | Hover text |
| --- | --- | --- | --- |
| Summoning Dance | 9 | 10 + 2 hearts | Dance for 3 seconds and let a nearby creature's spirit possess you: you gain its power for 60 seconds (20 more per Sequence above 9). Some spirits bring side effects, and some will not leave on their own. Dance again to expel the spirit. |
| Borrowed Power | 9 | the power's own | Cast the power of the spirit in you. |
| Enigmatic Dance | 9 | 15 | A dance that appeases the Circle of Inevitability. The black thorn sigil burns on your chest and weakens hostile creatures around you for 10 seconds. |
| Wall of Spirituality | 9 | 5 | A ring of spirituality 6 blocks across for 60 seconds. Spirits and summoned creatures cannot cross it, and dances inside it draw nothing unwanted. |
| Memory Dance | 9 | All your spirituality | Dance over something that died in the last minute and glimpse one of its memories. You cannot ask it anything. |
| Rhythm Step | 9 | 5 | A dancer's sidestep: slip 4 blocks the way you are moving, untouchable for a moment. |

**How they play**

- **Summoning Dance.** After the 3 s dance, the nearest Bestiary creature within 12 blocks possesses you (a wandering spirit of your reach if none is near). Its power is yours for 60 s at Sequence 9 plus 20 s for every Sequence above (4 minutes at Sequence 0; POSSESSION_SECONDS and POSSESSION_SECONDS_PER_SEQUENCE), and its side effect too. While possessed, picking the Summoning Dance again expels the spirit (free), and the Borrowed Power entry casts its power; passive powers such as Wall Crawl simply apply. A spirit lingers 10 s past its time 15% of the time, side effect included. A Beyonder mob lends one of its spells. Danger: danced outside a Wall of Spirituality, 1 time in 10 an unwanted guest answers too (a hostile vex beside you). Contractee (7): 16 blocks, and higher-status creatures answer; Fate Appropriator (5): 24 blocks.
- **Enigmatic Dance.** A 2 s dance. Hostile mobs within 8 blocks get Weakness I and Slowness I for 10 s and lose track of you for 2 s (`Forgotten`); undead, spirits and summons get Weakness II. At a Ritual Table devoted to the Circle of Inevitability it also counts as a prayer (see Fit with existing systems). 12 blocks from Sequence 5.
- **Wall of Spirituality.** A thin rune ring on the ground (`Zone` + `Wall` push). Vexes, phantoms, allays, other players' summons, marionettes and Legion servants are pushed back at its edge. Your own summons are let through.
- **Memory Dance.** Needs a body from `Fallen` within 6 blocks. One memory at random: who killed it (they glow for 10 s if within 48 blocks, and a ghostly line runs from the body to where they stood), what killed it (the ability's name, from `Casts`), or its last sight (a 2 s glance through its eyes with the detached camera). Players' bodies show their death message. Needs `Fallen` to remember the killer, a small addition.
- **Rhythm Step.** A dash along your movement keys (straight back if none), 0.3 s `Invulnerable`, never any fall damage. From Sequence 5 it covers 6 blocks and your shadow twists so horribly that villagers within 8 blocks flee.

## Key 2: Ritual Spells (from Alms Monk, 8)

The Alms Monk prays instead of casting. Tulips are "a herb that belongs to Inevitability" and they exist in Minecraft, so they are the pathway's ritual herb; resin clumps stand in for gray amber. Every spell here is slow at Sequence 8 and becomes a combat spell later (Ascetic compresses the ritual, Fate Appropriator needs only a symbol).

| Entry | Seq | Cost | Hover text |
| --- | --- | --- | --- |
| Read Luck | 8 | 30 | See the recent fortune of everything around you: good luck, bad luck, a disaster on the way, or love. From Contractee you read it exactly. |
| Prophecy Spell | 8 | 120 + a tulip, a spider eye, a feather | Pour a concoction into an undead's mouth and ask it three questions about the future. Only the future, and one thing per question. |
| Misfortune Gift | 8 | 150 + a resin clump | Pray your bad luck into the item in your off hand. Whoever takes it when it is not theirs to take inherits your misfortune, and your luck mends. |
| Animal Hide | 8 | 300 + a hide | Wrap a creature in an animal hide and pray: it becomes that animal for a while, mute and powerless. Works on yourself; pick again to end it. |
| Substitution | 8 | 250 + every emerald you carry | Make a creature live as you for 10 minutes. Curses, misfortune and creatures hunting you find it instead. |
| Exorcism | 8 | 400 | A slow rite that banishes spirits, wraiths and summoned things around you. Know a creature's true name and hold something of its kind to banish even strong ones. |

**How they play**

- **Read Luck.** For 30 s, a faint halo over everything within 24 blocks: gold for luck above 10, ashen red below -10, a black flicker when a disaster is coming (Misfortune 5+, a doom counting down on it, or under a quarter health with enemies near), pink for animals in love. Contractee (7): the action bar shows the exact luck and Misfortune of what you look at. The wiki's best detail is kept: the moment you decide to fight something (you hit it or mark it), its halo darkens, because your own choice is now part of its future.
- **Prophecy Spell.** Look at a zombie, skeleton, husk, stray, drowned or zombie villager within 4 blocks; they have been dead far longer than 7 days. It stands frozen 20 s and a list offers the questions. It refuses while burning (cremated) or after a purifying hit. It answers in chat, in your own language. The questions are real future facts Minecraft already knows:
  - When will the weather turn? (minutes until rain, thunder or clear sky)
  - When does the next night fall, and will its moon be full?
  - How many nights until the phantoms come for me?
  - When will the wandering trader next try to come?
  - What fate awaits a named player? (vague: fortune, misfortune, or a death drawing near)
- **Misfortune Gift.** Needs your luck below 0 or Misfortune above 0. The off-hand item becomes a Gift; to another Alms Monk its tooltip shows the luck inside. It passes on only to someone taking what is not theirs: a player or mob picking it up off the ground, a piglin taking it as barter, a fox or zombie snatching it. A villager trade does not count (the honest shopkeeper rule). Your luck mends at once; theirs falls 10 to 20 minutes later (half a day to a day). Not passed on within 3 in-game days, the misfortune sinks back into you for good. Ascetic (6): 13 days.
- **Animal Hide.** Hides: leather (cow), rabbit hide (rabbit), wool (sheep), feather (chicken), armadillo scute (armadillo), turtle scute (turtle). Sequence 8 is a 5 s rite with the target within 3 blocks. A mob becomes the animal for 20 s, a player for 10 s (a small animal body, no abilities, no chat); bosses are immune. On yourself it is a disguise for up to 5 minutes that hostile mobs ignore. Ascetic (6): a 1 s chant, the hide thrown at a target within 10 blocks. Fate Appropriator (5): no hide needed, a drawn symbol does it.
- **Substitution.** Target a villager, tame animal or ally within 4 blocks, while within 32 blocks of your bed ("live in your house"). Every emerald you carry goes to it ("spend all your money"). For 10 minutes, Misfortune, luck drains, Magnified Fate, Fate Rituals and curses that reach across distance (`Connection`, `Chosen`) land on it, and mobs that lose sight of you hunt it instead. It ends early if the substitute dies.
- **Exorcism.** A 6 s rite (`Countdown`) within 12 blocks: vexes, phantoms, other players' summons, marionettes and Legion servants are unmade (`Dispel.unmake`), and allies are freed from possession and puppet strings. Undead with 20 max health or less are banished; stronger ones lose 30% of their max health. A named creature (name tag, or a player summoner's name) is banished whatever its strength (bosses excepted) if you hold an item of its kind, its true name and a thing of its own. Ascetic (6): the rite is spoken into that item and thrown, instant on hit.

## Key 3: Contract Book (from Contractee, 7)

Key 3 opens a list, like Grazing's soul list: two fixed rows, then one row per Contract. Pick a Contract to ready its power; the key alone fires it at its own cost. Each Contract row's hover text is written from its Bestiary entry: the power, then its burden.

| Entry | Seq | Cost | Hover text |
| --- | --- | --- | --- |
| Sign a Contract | 7 | 400 + its price | While a spirit possesses you, bind it in the Mystical Language of Fate and keep its power for good. Read the price and the burden before you sign. |
| Annul a Contract | 7 | Free | Tear up one of your Contracts. Its power leaves at once; its burden lingers for a day. |
| (one row per Contract) | its status | the power's cost | "Ender Step: teleport up to 16 blocks where you look. Burden: water and rain hurt you." |

**Signing.** Sign a Contract works only while a Summoning Dance spirit is in you (dance first, then decide). The terms open on a small screen written in the enchanting table's glyphs, which turn into plain words as your mouse passes over them: the Mystical Language of Fate. Three buttons: Sign, Negotiate (once, a luck roll) and Refuse. A Beyonder mob answers the Dance only below half health or when it is not fighting you; once signed it leaves you alone for 5 minutes. Sealed or Exiled, your Contracts do not answer (the wiki's "cut off from the Spirit World").

**The starting Bestiary.** Powers never break blocks or light real fires. Hearts are paid as blood (`Spells.payBloodFraction`), max hearts like the Ritual Table's heart sacrifices.

| Creature | Status | Power | Possession side effect | Contract price | Contract burden |
| --- | --- | --- | --- | --- | --- |
| Bat | 9 | Echo Sense: everything within 16 blocks glows through walls, 10 s | Daylight dazzles you | 2 hearts | Nocturnal: Weakness I in daylight |
| Spider | 9 | Wall Crawl: climb any wall, 15 s | Hunger drains three times as fast | A spider eye, 2 hearts | Skittish: 30% more knockback on you |
| Slime | 9 | Elastic Body: no fall damage, you bounce, 20 s | 10% slower | 3 slimeballs | Sticky: always 5% slower |
| Phantom | 8 | Night Glide: glide where you look, 15 s | Slowness I | 2 phantom membranes, 2 hearts | Insomnia: beds will not let you sleep |
| Creeper | 8 | Self-Detonation: a blast of 8 around you, 1 to you | Mobs notice you from twice as far | 5 gunpowder | Short Fuse: every third heavy hit you take sets off a small blast that hurts you too |
| Enderman | 7 | Ender Step: teleport up to 16 blocks where you look | Water and rain burn | 2 ender pearls, 3 hearts | Water-shy: rain and water hurt 1 every 2 s |
| Blaze | 7 | Blaze Volley: three fireballs | Fire immunity, but water hurts | 3 blaze rods | Ember Hunger: hunger drains 50% faster |
| Ghast | 7 | Weeping Fireball: one large bursting fireball | Slowness whenever you are hit | A ghast tear and your ability to love: animals never breed for you again | Sorrow: a hit has a 20% chance to Slow you 3 s |
| Witch | 7 | Hex Brew: throw a random harmful splash potion | You cackle; mobs turn to look | Thirteen portions of cooked meat | Urge to Show Off: every cast makes you Glow 5 s |
| Breeze | 6 | Gale Leap: launch 8 blocks with a burst that throws enemies back | Invisibility and hiding end | 4 breeze rods | Restless Wind: your arrows and thrown things drift |
| Evoker | 6 | Fang Line: a row of evoker fangs to the target | Two harmless vexes trail you | A totem of undying | Spirituality Drain: 10% less max spirituality |
| Wither Skeleton | 6 | Withering Touch: your melee hits Wither II, 10 s | No natural regeneration | 1 max heart (back if annulled) | Bone-dry: natural regeneration 25% slower |
| Elder Guardian | 5 | Ancient Curse: Mining Fatigue III for 30 s and a guardian beam | Out of water you tire | A heart of the sea | Landbound: 10 minutes dry gives Weakness I until you swim |
| Warden | 4 | Sonic Boom: through walls and armor, 10 damage, grows with your Sequence | Darkness pulses on you | A Beyonder Characteristic of Sequence 5 or stronger | The Deep Listens: sprinting or casting in low light gives Darkness 3 s |
| Any Beyonder mob | its Sequence | One spell from its kit, chosen when you sign | Madness +1 | Blood (Seq 9 to 7), 10 levels (6, 5), a Beyonder Characteristic of its pathway (4 and stronger) | One burden rolled from the list above |

The Ghast's and Witch's prices are taken straight from the book ("the loss of the ability to fall in love", "thirteen portions of prepared meat"). Burdens are one reusable list (`ContractBurden`, like `ArtifactDrawback`), so a new creature can reuse any of them, and every burden is softened by Mental Compression and by `Suppression`.

## Key 4: Endurance (from Ascetic, 6)

The Ascetic is defined by three words in the wiki: endurance, accumulation, eruption. The wheel follows them in order, and its last entry is where the compressed giant grows into the Mythical Creature Form. The Pent-up store (systems, 4) sits between them. The Ascetic also compresses the Sequence 8 rites into combat spells (Animal Hide and Exorcism, key 2).

| Entry | Seq | Cost | Hover text |
| --- | --- | --- | --- |
| Endure | 6 | 800 | Brace for 5 seconds: no flinching, no knockback, 30% less damage, and part of every hit is stored as Pent-up. |
| Mental Compression | 6 | 600 | Press your emotions and desires down. Fear, charm, rage and madness are stored instead of felt, and burdens weigh 30% less. Vent often. |
| Strength Compression | 6 | 2500 | Hold to compress your strength and spirituality, then let go: spirituality floods back and you swell into a giant for 90 seconds. |
| Erupt | 6 | 1000 | Let out everything you held in: a shockwave that grows with your Pent-up, and spirituality back. |
| Mythical Form | 4 | 8000 | (changes with the Sequence; see Mythical Creature Form) |

**How they play**

- **Endure.** 5 s of knockback immunity and 30% less damage. Every point of damage taken adds 2 Pent-up.
- **Mental Compression.** A toggle (picking it again lets go, free). While on, Fear, Charm, Rage, Taunt and Madness do not take; each one blocked adds 10 Pent-up (Madness 5 a point). Contract burdens and sealed artifact downsides are 30% weaker, through `Suppression` (the wiki says it makes Contracts, Mystical Items and Sealed Artifacts more bearable). The catch is the store: 30 s at 100 without venting and you snap.
- **Strength Compression.** Hold up to 3 s (`AbilityCharge`), Slowness IV while you hold. Let go: up to half your spirituality refills at once, and you become a giant for 90 s (`GiantForm` 1.6x, Strength II, Speed I, Resistance I, +2 reach), the wiki's "fight a Dawn Paladin for 1 or 2 minutes". Each 10 Pent-up it uses adds 5 s. Afterwards Weakness and Slowness for 10 s.
- **Shortened rites (2026-12-09, luka).** While the Ascetic is transformed (Strength Compression's giant, or the Mythical Form) every rite's prayer (Animal Hide, Exorcism, Fate Ritual) takes half as long, rounded up and at least 1 s. From Sequence 5 they are always shortened. Constants `RITE_SHORTENED` (0.5) and `SHORT_RITES_SEQUENCE` in AngelOfRedemption; a new rite only needs to wrap its seconds in `AngelOfRedemption.riteSeconds(player, seconds)`.
- **Erupt.** A shockwave of 4 + Pent-up/20 blocks: 4 + 0.3 x Pent-up damage and a strong knockback (at 100: 34 damage over 9 blocks), and 1% of max spirituality back per Pent-up. Empties the store.
- **Mythical Form.** See Mythical Creature Form below: incomplete at 4, two-headed at 2, three-headed at 1, a closed circle at 0.

## Key 5: River of Fate (from Fate Appropriator, 5)

From Sequence 5 every thinking creature trails an illusory River of Fate, shown as a faint ribbon of light flowing from its feet while you read it. You can read the river, take pieces of it (Fate Fragments, systems 5), trade them, and lean on its next few seconds or its next few minutes.

| Entry | Seq | Cost | Hover text |
| --- | --- | --- | --- |
| Fate Observation | 5 | 2000 | Look at a creature and see its River of Fate: its past, its present and what is coming. Reading something greater than you can hurt your mind. |
| Fate Appropriation | 5 | 2500 | Reach into a creature's River of Fate within 15 blocks and pull out a Fate Fragment, or steal all its Luck or Hex into your own bar. You cannot attack it while you take, and heavier fates take longer. |
| Fate Exchange | 5 | 3000 | Put one of your Fate Fragments into a creature and take one of its fates back. The same kind swaps at once; different kinds take a few seconds. |
| Magnified Fate | 5 | 1500 | Lean on a creature's next ten seconds toward the misfortune its surroundings already hold: a fall near a cliff, a fire near lava, lightning in a storm. |
| Fate Ritual | 5 | 4000 + a tulip | A 3-second rite (5 s, always shortened from Sequence 5) on a creature you are connected to, wherever it is: bend its fate for 10 minutes toward the direction you choose. You choose the direction, never the details. |

**How they play**

- **Fate Observation.** For 10 s (the wiki's time limit) a card shows three columns for the creature you look at within 32 blocks. Past: what last hurt it and who, what it last cast (`Casts.last`), what it killed lately. Present: health, effects, luck, Misfortune, Madness, Pathway and Sequence (`Dossier`). Future: every doom waiting on it (countdowns, stored damage, a Death fragment, Circle loops left, a death ward or Substitute armed) and its luck's direction. What a stronger Beyonder did shows blurred, and reading a target two or more Sequences above you costs 2 Madness. Circle Inhabitant (4): you filter out the dangerous parts, so no Madness.
- **Fate Appropriation.** A small list shows the fragments this creature has (systems 5), then the channel starts. You hold them in body slots shown by the hotbar. The list also offers **Steal its Luck** and **Steal its Hex** (luka, 2026-12-19): a 2 s channel (doubled like Fortune's) that moves all of the creature's Luck or Hex straight into your own bar (fate/FortuneBars.transfer: its Luck resistance cuts it, it never overfills) and uses no slot, so it works even with your slots full. A Death fragment taken from a body locks its fate: nothing can raise it again (Pale Emperor's Resurrection, `Fallen.rise`). Circle Inhabitant (4): instant after a Fate Observation of the same target; Angels (Sequence 2 to 0 Beyonders) take 20 s.
- **Fate Exchange.** Pick a stored fragment, then a fate of the target's to take back (or nothing, to simply give). Aim at nothing to use it on yourself. Examples: give an enemy your Misfortune and take its Fortune; give a zombie Youth and it shrinks into a baby; give yourself Flight for 30 s; give a living enemy a Death and, 5 s later, that death comes for it (non-bosses with 60 max health or less die, players lose 40% of max health, bosses 15%). Different kinds take 6 s (the wiki's 5 to 6 minutes, in Minecraft time); Circle Inhabitant (4) makes every exchange instant.
- **Magnified Fate.** The cast reads the surroundings and picks the fitting fate, which happens at a random moment in the next 10 s. Nothing outlandish, so every outcome is small. The rules are a list (`MagnifiedFates`), one line each:
  - a drop of 4+ blocks nearby: it stumbles toward the edge
  - lava, fire or magma nearby: it catches fire for 5 s
  - in water: its air runs out
  - open sky in a thunderstorm: lightning strikes it (no fire lit)
  - another hostile mob nearby: that mob turns on it for 5 s
  - holding a weapon: it drops it (`Disarm`)
  - light level 4 or less: Blindness for 5 s
  - under a quarter health: it trips (Slowness III, 3 s)
  - nothing fits: its next attack misses
- **Fate Ritual.** Needs a mystical connection: you hit or touched it in the last 30 minutes (`Connection`), or you hold a blood vial of its kind. Works at any distance in the same dimension. Five directions: **Misfortune** (luck -40, +1 Misfortune a minute), **Fortune** for an ally (luck +40, 5% more damage), **Weariness** (Mining Fatigue I, hunger twice as fast), **Peril** (hostile mobs within 24 blocks of it pick it first), **Solitude** (its tamed animals and summons drift away, villagers will not trade with it). One ritual on a creature at a time.

## Key 6: The Circle (from Circle Inhabitant, 4)

The Circle Inhabitant is the pathway's heart and the Cordu of the novel: a loop that keeps sending its target back to how it was, until the loops run out and a chosen Destined Fate arrives. You keep one Circle at a time, and a Circle of the same kind can be drawn again 3 minutes after the last one ended.

| Entry | Seq | Cost | Hover text |
| --- | --- | --- | --- |
| Circle of Self | 4 | 10000 | Draw a Circle around yourself. When its trigger is met you return to how you were when you drew it. After the last loop, the Destined Fate you chose arrives. |
| Circle of Another | 4 | 12000 | Draw a Circle around the creature you look at. Each time it meets the trigger it loops back to how it was. Creatures stronger than you shrug much of it off. |
| Circle of Place | 4 | 15000 | Draw a Circle 48 blocks across. Whoever reaches its edge walks back in, and when its trigger is met everyone inside returns to how they were. |
| Close the Circle | 4 | Free | End your Circle now. Its Destined Fate does not arrive. |
| Present State | 3 | 6000 | Fix your mind in the present for 30 seconds: desire, fear, charm, psychic shocks and madness slide off, and none of it sets off your own Circle. |

**Drawing a Circle.** Picking a Circle opens four short lists in a row (the top row of the first is "Same as last time"):

1. **Trigger**: what sends the target back (one; two from Sequence 2; three at 0).
2. **What resets**: any of Body (health, hunger, effects), Spirituality, Place (back where it stood), Fate (luck and Misfortune). The wiki's own example: "reset my Spirituality and body, but not my Fate and actions".
3. **Loops**: 3, 6 or 9. More loops cost more (x1, x2, x3): the Inevitability you invest.
4. **Destined Fate**: a tributary of the target's River of Fate. The worse the fate, the more loops it needs.

![A Circle's life: draw, loop, fate](assets/circle_lifecycle.png)

Every trigger spends one loop and sends the target back; the last loop delivers the Destined Fate, unless you close the Circle first.

| Target | Triggers | Destined Fates (loops needed) |
| --- | --- | --- |
| Self | I would die; I drop under 30% health; one hit takes 20% of me; my spirituality runs out; I press the key | Survive: full health, cleansed (3). Prevail: 50% more damage for 15 s (3). Escape: home to your bed (3). |
| An enemy | It attacks; it casts an ability; it heals; it goes 8 blocks from where it stood | Weakness: Weakness II and Slowness II for 20 s (3). Captivity: Sealed and rooted 10 s (6). Ruin: luck -100 and Misfortune 10 (6). Death: non-bosses with 100 max health or less die, players lose half their max health, bosses a fifth (9). |
| An ally | It would die; it drops under 30% health; it is hit | Survive (3). Strength II for 30 s (3). Rebirth: a 10-minute death ward (6). |
| A place (48 blocks) | Every 20 s; something dies inside; an enemy walks in | Stillness: every enemy inside frozen 6 s (3). Sanctuary: your side healed (3). Calamity: lightning on every enemy inside and Misfortune 10 (9). |

**Rules from the wiki.** A Circle of Self has no limits and restarts even if an Angel kills you; drawn with "I would die" it waits, saved through relogs, for up to 100 in-game days (the wiki's "a year"). A Circle of Another on something stronger than you (a boss, or a better Sequence) takes hold on only half its triggers, and fails outright two Sequences up (nothing spent). A Circle of Place touches bosses and Angels too, which is why its triggers are mild. Your side is left out of a place Circle unless you choose otherwise. You cannot leave your own place Circle to reset it, as in the wiki; use your own trigger.

**Present State.** 30 s immune to Fear, Charm, Slumber, Silence, Madness gain and puppet control, and none of these counts as a trigger for your Circle.

**Built from:** `History` and `Rewind` (place and body), `SoulCore` (spirituality), `Luck` and `Misfortune` (fate), `Enclosure` (the place edge), `DeathWard` (the would-die trigger), `Seal`, `Spells`. The new piece is `status/Circle`, generic so any pathway could loop something.

## Key 7: Past, Present, Future (from Sufferer, 3)

"The past Sinner, the present Sufferer, and the future Angel of Redemption form the trinity." Key 7 is that trinity, and at Sequence 0 the three close into a Cycle. It has 10 entries, so it opens as a list, grouped under four headings: Present, Past, Future, Cycle.

| Group | Entry | Seq | Cost | Hover text |
| --- | --- | --- | --- | --- |
| Present | Reenactment | 3 | 15000 | Give one of your Sufferings back: the hurt you survived is reproduced on the creature you look at, as strong as it was deep. Each Suffering can be given back three times. |
| Past | Return to the Past | 2 | 30000 | Step back into a moment up to 30 seconds ago (where you stood, your body, your spirituality), or wear one of your past selves for 30 seconds. |
| Past | Sins Come Due | 2 | 25000 | Anchor a creature's past sins: it takes a share of every harm it did in the last five minutes, more for every life it took. |
| Past | False Cause | 2 | 20000 | Plant a false cause in a creature's past. It is washed away within a second, but what it caused stays. |
| Future | Fixed Fate | 1 | 40000 | Fix up to three creatures onto one current: they will live, will not escape, will fall, or will miss. Fixing something greater than you lashes back. |
| Future | A New Possibility | 1 | 50000 | Make a way out where there was none: the one thing that made a loss certain breaks, for you or the ally you look at. |
| Future | Through the River | 1 | 60000 | Dive into the River of Fate for 3 seconds, untouchable, then rise in holy light into the future you chose: unharmed, elsewhere, or unburdened. |
| Cycle | It Is Inevitable | 0 | 78400 | Name the end of up to three creatures. In 30 seconds it comes, and nothing they do can stop it. |
| Cycle | The Great Cycle | 0 | 78400 | Loop the whole battlefield: for 27 seconds every enemy within 64 blocks is sent back each time it acts, while you are not. Then one Destined Fate falls on them all. |
| Cycle | Every Suffering | 0 | 78400 | The Calamity of the Aeon: every Suffering in your ledger is reenacted at once on every enemy within 32 blocks, and the ledger empties. |

**How they play**

- **Reenactment.** Opens the ledger (systems 6), deepest first, each row like "Neutron Star, 38 damage, from a Star Dragon". An ability is recast from you at the target (`Casts.recast` under `Echo.weaker`); anything else is reproduced by its kind: an explosion bursts on it, a fall lifts and slams it, fire or lava sets it burning, drowning drains its air, cold freezes it, lightning strikes it, wither or poison take hold, and a plain blow is struck by a ghostly copy of whoever dealt it. Strength: 75% of what you suffered at Sequence 3 ("a simulated reproduction", as Amon's supernova was), 100% at 2, 125% at 1, 150% at 0.
- **Return to the Past.** A list of moments (5, 10, 20, 30 s ago; up to 60 s at Sequence 0) through `History` and `Rewind`, then the past selves: every Pathway and Sequence you have ever held, written down whenever yours changes. A past self lasts 30 s: its keys work at that Sequence (`PathwayAbilities`, `Beyonder.castUnbound`). A past self never brings back a Uniqueness (the wiki needs the current wielder's consent). In any past state you are a Sinner again, Depraved Nature included, even as an Angel of Redemption.
- **Sins Come Due.** Needs a new small ledger of harm done (`status/Ledger`: damage each creature dealt and lives it took, kept 5 minutes). It takes 50% of all the damage it dealt, plus 10 for each animal or villager it killed and 20 for each player. A creature with no sins is refused, and nothing is spent.
- **False Cause.** Four causes, each shown as a one-second sepia flash of a memory that never happened: **An old wound** (30% less max health for 60 s), **A sleepless week** (Slowness II, Weakness I, Mining Fatigue I, 20 s), **A broken oath** (luck -50, Misfortune +6), **A debt** (its abilities cost twice for 20 s; mobs cannot cast for 6 s). One false cause per creature every 30 s.
- **Fixed Fate.** Pick the current, then up to 3 targets within 32 blocks. **Will live**: cannot drop below 1 heart for 2 minutes (Amon held Franca's party for ten). **Will not escape**: no teleports and no going more than 16 blocks from here, 60 s. **Will fall**: no healing and 25% more damage taken, 30 s. **Will miss**: half its attacks miss, 20 s. On a boss or a better Sequence you take 20% of your max health and it lasts half as long.
- **A New Possibility.** Ends one inescapable thing on you or an ally: a Seal, an Enclosure, an Exile, a hostile countdown, stored damage coming due, a Death fragment, an enemy's Circle, a binding Decree, an ability lock; falling into the void or lava, you land on your last safe ground. With nothing to break, every enemy area power within 24 blocks runs at half speed for 10 s (Amon slowing the Demoness's chaos vortex).
- **Through the River.** 3 s untargetable and unseen (`Phase`), then you rise in holy light. Chosen before diving: **Unharmed** (full health, every bad effect gone), **Elsewhere** (rise where you look, up to 64 blocks), **Unburdened** (Madness 0, corruption -20, burdens and artifact downsides silent for 10 minutes, a past state's Depraved Nature shed). 3-minute cooldown, because from Sequence 2 spirituality alone cannot limit it.
- **It Is Inevitable.** Choose **Death** (non-bosses die; players and bosses fall to 1 heart) or **Defeat** (every buff ends, Sealed 15 s, Weakness III). It ignores death wards, Substitutes, invulnerability, swarms, teleports and other dimensions. The only way out is to kill you before it lands. Once per creature every 3 minutes.
- **The Great Cycle.** Counts as your Circle. Each attack or cast of an enemy inside snaps it back to how it was when the Cycle began; your side acts freely. After 27 s (nine loops of three seconds) the Destined Fate you picked from the place or enemy list falls on every enemy still inside.
- **Every Suffering.** Each Suffering is reenacted at 150% on every enemy within 32 blocks, then the ledger is empty and must be suffered full again.

## Passives by Sequence

Every Sequence also grows what came before (the "strengthened abilities" of the wiki, written into each entry above). These are the always-on parts, added as `SequencePassives` lines.

| Seq | Passive | What it does |
| --- | --- | --- |
| 9 to 0 | Beginning, Process, End | Every third Angel Of Redemption cast within 20 s is the End: it lands a third stronger and costs half. Three beads by the hotbar fill and empty. |
| 9 | Rhythm Master | 8% faster, 30% less fall damage, and while you dance you see living things through walls. |
| 8 | Endurance | Powder snow never freezes you, Nausea never takes, hunger drains 20% slower. |
| 8 | Humility | Ritual Spells cost 25% less and last 25% longer while you wear nothing heavier than leather and carry 9 item stacks or fewer (the wiki: act like a beggar). |
| 8 | Luck Intuition | A faint luck halo over whatever you look at (Read Luck shows everything around). |
| 7 | Contractee | 12% faster; Read Luck shows exact numbers; the Summoning Dance reaches higher-status spirits. |
| 6 | Ascetic's Endurance | Cold never slows or freezes you; Fear and Charm last half as long even without Mental Compression. |
| 5 | Hurried Rites | Rites (Animal Hide, Exorcism, Fate Ritual) always take half as long, not only while transformed. |
| 5 | River Sense | Creatures within 16 blocks that carry a fragment worth taking show a faint river ribbon. Rhythm Step grows to 6 blocks and your twisting shadow scares villagers. |
| 4 | Partial Godhood | Immune to Charm (the wiki: resist a Despair's charm); Fate Observation filters danger; Appropriation and Exchange are instant after a reading. |
| 3 | The Present | 20% less direct damage. The Suffering ledger opens. You hear anyone within 256 blocks who prays to the Circle at a Ritual Table, and can answer with luck +10. |
| 2 | Depraved Nature | Sins Come Due and Reenactment hit 20% harder, but White Angel and Hand Of God purification hits you 50% harder, enemies' cleanses hurt you, and Degeneration (Profane Presbyter, Dark Angel) lasts twice as long on you. |
| 1 | Redemption Instinct | Depraved Nature is gone (until you Return to the Past). Once every 5 minutes, an ally within 24 blocks who would die is redeemed instead, back at 30% health, with a bell only you hear. |
| 0 | Inevitability | Circles have no cooldown. Once every 10 minutes, when you die you return to where and how you were 10 s earlier: a Circle that never needs drawing. |

## Mythical Creature Form

One entry on key 4 that grows with you: the Ascetic's compressed giant becomes, Sequence by Sequence, the silvery-black three-headed giant whose heads are the Past, the Present and the Future. Its hover text changes with the Sequence (`.description(player -> ...)`). Picking it again ends it, free.

| Seq | Shape | Size | What it does | Lasts |
| --- | --- | --- | --- | --- |
| 4 | Incomplete: one head, its outline smoking and unfinished | 1.5x | Strength II, Resistance I, longer reach. Disregarding the consequences: afterwards Weakness and Slowness for 10 s and Madness +2 | 40 s |
| 2 | Sinner: two heads, two bodies, four arms | 2x | Every melee hit lands twice (the second arm at 50%). Once per form, a killing blow breaks the second body instead of you. Casting it puts Fear on enemies within 8 blocks for 2 s (the faces of malice and rage) | 60 s |
| 1 | Angel of Redemption: three heads, three bodies, six arms, about 4.5 m | 2.5x | Past head: every 10 s the worst wound of the last 10 s is undone. Present head: Present State always on. Future head: projectiles aimed at you slow as they near and a fifth of attacks miss (`Prediction`). Melee sweeps a 3-block arc | 90 s |
| 0 | Eternal Aeon: the three bodies close into a ring facing outward | 2.5x | Everything above, and you have no back: blows from behind count as from the front. Every third hit you take is undone a moment later, and your Circles cost nothing while you wear it | Until you end it |

**Look.** Silvery-black skin, each head a different creature (one humanoid, two strange), faces ranging from malice and rage to sorrowful numbness, compassionate serenity and a blank, unfinished face. A generated 3D rig (`tools/model_gen/eternal_aeon/giant.py`) with one bone per head and arm, drawn around the scaled player like the Ferry Man's wings; at Sequence 0 the three bodies turn slowly around you.

## Fit with existing systems

The Angel Of Redemption reuses more than it adds: luck, misfortune, history, rewinds, casts and the Ritual Table already exist. These are the places where it touches other parts of the mod.

| Existing system | How the Angel Of Redemption ties in |
| --- | --- |
| Grazing (Profane Presbyter, Dark Angel) | Contracts are its weaker cousin, as the wiki says (comparison in systems, 3). A Shepherd who grazes an Angel Of Redemption gets its wheel entries, except the ones that need its own state: Contract Book, Circles, Reenactment and Mythical Form are `.notCopyable()`. |
| Snake Of Mercury | Shares `Luck` and `Misfortune`, so luck the Snake bestows can be taken as a Fortune fragment, and the Snake's Fate Resistance halves luck exchanges on it. The Snake's Loop and Reboot rewind a small area on a timer; Circles differ by having triggers, one target and a Destined Fate at the end. |
| Sealed artifacts | Mental Compression adds a 30% share to `Suppression` while it is on, and Through the River's Unburdened silences downsides for 10 minutes. The pathway's Uniqueness is **The Unbroken Circle** (`item/artifacts/UnbrokenCircle.java`): a halo that turns by itself through Beginning, Process and End; players and modders see docs/SEALED_ARTIFACTS.md. It does not suppress (no `.suppresses(x)`). |
| Ritual Table | A fourth deity, the Circle of Inevitability, is one JSON file in `data/circle_of_inevitability/circle_of_inevitability/ritual_deity/` (offerings: tulips and resin clumps). The Enigmatic Dance at its altar counts as a prayer, and friendship 50+ is the "backing of a great figure" that cuts Contract prices. |
| Beyonder mobs | Adding "Angel Of Redemption" to `SequenceCommands.PATHWAYS` makes its mobs spawn by themselves. It needs a mob kit (`AngelOfRedemptionMobs`): Rhythm Step, Magnified Fate, a Misfortune exchange, a Circle that snaps a player back to where they stood, and a Reenactment of the last hit it took. |
| Pale Emperor, `Fallen` | A Death fragment taken from a body locks its fate: Resurrection and `Fallen.rise` cannot raise it. `Fallen` also learns who killed each body, for the Memory Dance. |
| `Madness`, `Fear`, Charm, `Slumber` | Mental Compression and Present State block them; reading a stronger Beyonder's River of Fate adds Madness. |
| White Angel, Hand Of God, Degeneration | The Sinner's Depraved Nature makes purification and Degeneration hurt more (Sequence 2, and any past state). |
| `/sequence` field guide | `AngelOfRedemptionGuide`, built like `PaleEmperorGuide`: each wheel card uses its hover text, numbers come from `details(key)`. |

Two ideas that reach beyond this pathway are under Questions for luka: compatible pathways for Characteristic switching, and a set bonus with the Vestments of the Inevitability.

## Models and icons (built 2026-12-08)

Every look the pathway needs is made, before the ability code, as with the Pale Emperor and Observer. Nothing here does anything in play yet: `AngelOfRedemptionFx` only shows things. See them with `/angelofredemptionfx lineup`, `/angelofredemptionfx all` or `/angelofredemptionfx <name>`.

![Box models](assets/models.png)
![Pictures](assets/pictures.png)
![Icons](assets/icons.png)
![In game](assets/in_game.png)

| Key | Box models (`models/model_fx/eternal_aeon/`) | Pictures |
| --- | --- | --- |
| 1 Dance | `dance_spirit` (the possessing spirit) | `thorn_sigil` (on the chest), `dance_ring`, `spirit_wall` + `spirit_wall_floor`, `memory_glimpse` |
| 2 Ritual Spells | `tulip_bundle`, `gray_amber`, `animal_hide` | `luck_halo` (tint gold, ashen red, black, pink) |
| 3 Contract Book | `contract_book` (3 frames: shut to open), `contract_quill` | `fate_glyphs` (the Mystical Language of Fate, animated) |
| 4 Endurance | `compression_core` (3 frames: loose to crushed), the Mythical Form below | `erupt_ring` |
| 5 River of Fate | `fate_fragment_<kind>` x6, `river_of_fate` (3 frames) | `fate_symbol`, `fixed_fate_line` |
| 6 The Circle | `circle_ring`, `trinity_beads` (Beginning, Process, End) | `circle_of_place` + `circle_wall`, `loop_arrow`, `destined_fate` |
| 7 Past, Present, Future | `suffering_ledger` (3 frames), `past_self`, `holy_pillar`, `redemption_bell`, `inevitable_crown` | `false_cause`, `inevitable_seal`, `great_cycle` |
| Mythical Creature Form | `giant_incomplete` (4), `giant_sinner` (2), `giant_redemption` (1), `giant_aeon` (0): worn rigs drawn round the caster, `AngelOfRedemptionFx.giant(..., Form.forSequence(seq), ...)` | |

Icons: one 16x16 icon per wheel entry (40, `AngelOfRedemptionFx.WHEEL_ICONS`, with `contract` for the Contract rows), one per Fate Fragment kind (`Fragment.X.icon()`) and the HUD pathway icon (`PathwayHudIcon` already maps "Angel Of Redemption" to it).

Readings I took: "models" meant every visual asset (box models, pictures, icons) plus the Fx class and gallery that make them render, not the abilities. Sounds and particles came later: see Particles and sounds below. The giant was put in `models.py` (the `giant_*` models) instead of a separate `giant.py`. Contract rows share one icon; a creature-specific icon is one function in `icons.py` if wanted.

**Adding one later** (a new creature, a new fragment kind, a new Form): draw it in `tools/model_gen/eternal_aeon/models.py`, `pictures.py` or `icons.py`, run `generate.py`, then add a constant (or an enum value in `Fragment`/`Form`) in `AngelOfRedemptionFx` and a line in `AngelOfRedemptionFxGallery`.

## Particles and sounds (built 2026-12-11)

Every ability, the beads, the Contract burdens and the mob kit now have their own particles and generated sounds instead of vanilla ones. Check them without casting anything:

| Command | Shows |
| --- | --- |
| `/angelofredemptionfx particles` | every particle at once, in two rows in front of you for 10 s (names in chat) |
| `/angelofredemptionfx looks` | the shared looks (thorn burst, petals, bead ring, loop, River stream, script, spirits, holy column, shards, cracks, memories, ripples, bells) one after another |
| `/angelofredemptionfx sound <name>` | one sound (TAB lists all 72) |
| `/angelofredemptionfx sounds` | every sound one after another, each named in chat (about 4 minutes) |

![Particles](assets/particles.png)

**Particles** (24 textures in `textures/particle/fx/eternal_aeon/`, drawn by `tools/model_gen/eternal_aeon/particles.py`; top row of the sheet on dark, bottom on sky): `thorn`, `thorn_sigil`, `petal_0/1`, `tulip`, `bead`, `loop`, `fate_thread`, `fate_drop`, `shard` (tinted by `Fragment.color()`), `script_0..2` (the contract script), `seal`, `scrap`, `spirit_0/1`, `clover`, `crack`, `memory`, `clock`, `bell`, `ripple`, `mark` (an end named). They are `ParticleFx` constants in `AngelOfRedemptionFx` (`THORN`, `SIGIL`, `PETAL`... plus `MOTE`, `HOLY_MOTE` and `ASH` from the shared `fx/` set), and the shared looks built from them sit under them (`thornBurst`, `petals`, `beadRing`, `loopLook`/`loopBack`, `fateStream`, `scriptRise`, `spiritSwirl`, `holyColumn`, `shards`, `cracks`, `memories`, `ripples`, `bells`).

**Sounds** (72 events `eternal_aeon.<name>`, files in `sounds/eternal_aeon/`, all generated from scratch by `tools/model_gen/eternal_aeon/sounds.py` for keys 1 to 3 and `sounds_fate.py` for keys 4 to 7). One palette runs through them: a bronze bell tuned to D, chimes in D minor pentatonic (holy light turns the chord major), dances as bare-foot stamps, a hand drum and ankle bells, rites as a low monk chant with a small hand bell, fate as flowing water with glassy partials, loops as sounds played backwards, contracts as quill, paper and wax, endurance as stone pressure, heartbeats and booms. Java plays them with `AngelOfRedemptionFx.sound(level, at, "name", volume, pitch)` (everyone near hears it) or `soundFor(player, ...)` (only that player, for readings and visions); the names are `ModSounds.ANGEL_OF_REDEMPTION`.

| Where | Sounds |
| --- | --- |
| Beads | `bead`, `the_end` |
| Key 1 Dance | `summoning_dance`, `dance_beat`, `possession`, `expel`, `borrowed_power`, `unwanted_guest`, `enigmatic_dance`, `altar_prayer`, `spirit_wall`, `spirit_wall_end`, `spirit_repelled`, `memory_dance`, `memory_glimpse`, `rhythm_step` |
| Key 2 Ritual Spells | `read_luck`, `prophecy_spell`, `prophecy_answer`, `misfortune_gift`, `misfortune_taken`, `animal_hide`, `animal_hide_end`, `substitution`, `rite_chant` (every second of a rite, also the Fate Ritual), `exorcism`, `banish` |
| Key 3 Contract Book | `contract_book`, `contract_sign`, `contract_annul`, `contract_call`, `burden` |
| Key 4 Endurance and the Form | `endure`, `absorb`, `mental_compression`, `mental_release`, `strength_compression`, `giant_swell`, `giant_shrink`, `erupt`, `snap`, `mythical_form`, `mythical_form_end`, `second_body` |
| Key 5 River of Fate | `fate_observation`, `fate_pull`, `fate_fragment`, `fate_exchange`, `death_coming`, `magnified_fate`, `fate_bent` |
| Key 6 The Circle | `circle_drawn`, `loop` (every time a Circle sends someone back), `destined_fate`, `circle_closed`, `present_state` |
| Key 7 and passives | `reenactment`, `return_to_the_past`, `past_self`, `sins_come_due`, `false_cause`, `fixed_fate`, `a_new_possibility`, `river_dive`, `river_rise`, `it_is_inevitable`, `inevitable_end`, `great_cycle`, `every_suffering`, `redemption`, `inevitability` |
| Mobs | `mob_bolt`, and the same looks as the players' abilities |

Each ability class keeps its own looks at its bottom, under "Looks and sounds" (`AngelOfRedemptionDance.stepLook`, `AngelOfRedemptionEndurance.eruptLook`, `AngelOfRedemptionFate.magnifyLook`...), so the mob kit calls the same ones. A new reusable hook came with it: `status/Circle.onLoop(look)` replaces the plain portal puff when a Circle sends someone back, for any pathway's Circles (here the loop arrows, a clock running back and the `loop` sound).

Kept vanilla on purpose: the Bestiary's creature powers keep their creatures' own sounds and particles (a bat's screech, a blaze's shot), a reenacted explosion still explodes, the Short Fuse burden still goes off like a creeper and the witch-cackle side effect still cackles.

**Adding one later.** A sound: write an `s_<name>()` function in `sounds.py` (keys 1 to 3) or `sounds_fate.py` (keys 4 to 7) with its subtitle, add the name to `ModSounds.ANGEL_OF_REDEMPTION`, run `python3 tools/model_gen/eternal_aeon/sounds.py src/main/resources/assets/circle_of_inevitability --only <name>` (needs numpy, scipy and ffmpeg) and play it with `AngelOfRedemptionFx.sound(...)`; the gallery finds it by itself. A particle: draw it in `particles.py` (a character grid in `ART` or a function in `DRAWN`), run `generate.py <assets> --only particles`, then add a `ParticleFx` constant in `AngelOfRedemptionFx` and a line in the gallery's `PARTICLES`.

## Built so far

**All three batches are on main: every key, Sequence 9 to 0.** Angel Of Redemption Beyonder mobs spawn and fight with their kit (`AngelOfRedemptionMobs`), and `/sequence` opens its field guide (`AngelOfRedemptionGuide`).

| Piece | Code |
| --- | --- |
| Keys, wheels, hover texts, Beginning Process End, passives 9 to 7 | `angel_of_redemption/AngelOfRedemption` |
| Dance wheel | `angel_of_redemption/AngelOfRedemptionDance` |
| Ritual Spells wheel | `angel_of_redemption/AngelOfRedemptionRituals` (+ `client/AngelOfRedemptionGiftTooltip`) |
| Contract Book (list, sneak opens the book) | `angel_of_redemption/AngelOfRedemptionContracts` |
| Endurance wheel and Pent-up | `angel_of_redemption/AngelOfRedemptionEndurance` |
| River of Fate wheel and Fate Fragments | `angel_of_redemption/AngelOfRedemptionFate` |
| Magnified Fate rules (any pathway can use them) | `combat/MagnifiedFates` |
| Mythical Creature Form (key 4, Sequence 4 up) | `angel_of_redemption/AngelOfRedemptionForm` |
| The Circle wheel, Present State, every Destined Fate and cheated death | `angel_of_redemption/AngelOfRedemptionCircle` |
| Past, Present, Future (a list of 10) and the passives of Sequences 3 to 0 | `angel_of_redemption/AngelOfRedemptionTrinity` |
| A loop for anything (any pathway) | `status/Circle` |
| Hurts survived, harm done, past selves (any pathway) | `status/Sufferings`, `status/Ledger`, `beyonder/PastSelves` |
| Mob kit, field guide | `AngelOfRedemptionMobs`, `AngelOfRedemptionGuide` |
| Bestiary, prices, possession side effects, Contract burdens | `eternal_aeon/bestiary/` (`Bestiary`, `BestiaryPowers`, `Price`, `SideEffect`, `ContractBurden`) |
| A creature in another creature's hide | `status/Transformed` |
| Circle of Inevitability altar deity | `data/.../ritual_deity/circle_of_inevitability.json` |
| Tests | `AngelOfRedemptionGameTests`, `./gradlew runGameTestServer -PangelOfRedemptionTests` |

**Adding a creature** is one `creature(EntityTypes.X, status)` block in `Bestiary` (power, possession side effect, price, burden). A new burden or side effect is one enum constant. Beyonder mobs need no entry: their spells come from their soul, as with Grazing.

**Defaults taken for the open questions** (each is one constant to flip):

- Signing only while a spirit possesses you: `AngelOfRedemptionContracts.SIGN_ONLY_WHILE_POSSESSED = true`.
- Burdens last while the Contract holds and linger a day after annulling: `BURDENS_PERMANENT = true`.
- Beginning, Process, End is kept: `AngelOfRedemption.END_POWER`, `END_COST`, `BEAD_WINDOW`.
- An Enigmatic Dance at a Circle of Inevitability altar is a free prayer (friendship), not digestion. No acting rule was added.

**Batch 2 differs from the design in a few places:**

- Strength Compression is a 2-second compression (Slowness IV) instead of a held key, since wheel entries fire on a press. A quarter of your max spirituality floods back, not half: with half, at a full bar it paid for itself.
- Mental Compression swallows Fear, Taunt and Madness. The mod has no general Charm status, so Charm is not covered.
- A Death fragment given to a creature with more than 60 max health that is not a boss takes 40% of its max health, the same as a player.
- Fate Observation prints its three columns (Past, Present, Future) in chat rather than on a card.
- River Sense shows the ribbon to you alone. The Fate Appropriator's shadow does not scare villagers yet.

**Adding a Magnified Fate rule** is one line: `MagnifiedFates.add(name, (target, level) -> fits, (target, level, caster) -> outcome)` (or `addFirst` to put it ahead of the built-in ones). A new Fate Fragment kind is one value in `AngelOfRedemptionFx.Fragment` and a case in `AngelOfRedemptionFate.offers / take / give / weight`.

**Batch 3 differs from the design in a few places:**

- Circles are kept in memory: a restart, or the owner logging out, closes them (the design had "I would die" waiting through relogs for 100 days).
- Return to the Past keeps your place and spirituality for the last 60 seconds itself (History only keeps 10). A past self swaps your Pathway and Sequence for 30 seconds and always swaps back (on time, on death and on login).
- Present State and Mental Compression have no Charm to block, and Present State does not stop puppet control.
- A New Possibility breaks Seals, Exile, ability locks, Silence, stored damage, a coming Death fragment and an enemy's Circle, and saves you from lava and the void. It does not break Enclosures, Decrees or hostile countdowns. With nothing to break, enemies within 24 blocks are slowed (Slowness II, 10 s) instead of "area powers at half speed".
- The Present: hearing prayers to the Circle at a Ritual Table is not built.
- Depraved Nature makes White Angel and Hand Of God hits 50% stronger on you; the extra Degeneration time is not built.
- The Mythical Form is drawn with the giant models; the Sinner's "every hit lands twice" is one hit at 150%.

**Adding a Circle trigger or fate** is one value in `AngelOfRedemptionCircle.Trigger` (and a `met(entity, Trigger.X)` where it happens) or `AngelOfRedemptionCircle.Fate` (and a case in `befall`). Any pathway can loop something with `status/Circle`.

**Not built in batch 1:** Substitution moves Misfortune and hunting mobs onto the stand-in, but not other luck or fate effects yet (those arrive with Fate Fragments in batch 2). The Ascetic's thrown exorcism waits for key 4. The pathway uses vanilla sounds for now.

## Build plan

It follows the Dark Angel and Pale Emperor layout: one class per wheel in `blasphemy_slate/beyonder_characteristics/eternal_aeon/`, numbers as constants at the top of each class, and every reusable piece written so other pathways can use it. Once approved, this doc becomes `docs/pathways/angel_of_redemption/ANGEL_OF_REDEMPTION.md`.

**Pathway files.** `AngelOfRedemption` (keys, wheels, hover texts, passives, growth), one class per wheel (`AngelOfRedemptionDance`, `AngelOfRedemptionRituals`, `AngelOfRedemptionContracts`, `AngelOfRedemptionEndurance`, `AngelOfRedemptionFate`, `AngelOfRedemptionCircle`, `AngelOfRedemptionTrinity`), `AngelOfRedemptionFx` (looks and sounds), `AngelOfRedemptionGuide`, `AngelOfRedemptionMobs`, `AngelOfRedemptionGameTests` (`-PangelOfRedemptionTests`). Icons from `tools/model_gen/eternal_aeon/icons.py`, the giant from `giant.py`.

**New reusable pieces.**

| Piece | Where | What it is for |
| --- | --- | --- |
| `Bestiary`, `Price`, `SideEffect`, `ContractBurden` | `eternal_aeon/bestiary/` | One declaration per creature for the Dance and Contracts; burdens shared like `ArtifactDrawback` |
| `Circle` | `status/` | Loop any entity or area: triggers, what resets, loop count, an end action |
| `FateFragments` + `FateKind` | `status/` | Body slots of fate pieces; a new kind is one `FateKind` with take and give |
| `MagnifiedFates` | `combat/` | Environment rules (condition, then small outcome), one line each |
| `Sufferings` | `status/` | Survived hits with their `Casts.Cast`, deepest kept, uses counted |
| `Ledger` | `status/` | Harm each creature did and lives it took, last 5 minutes |
| `Transformed` | `status/` | A mob swapped for another creature for a while, then put back |
| `PastSelves` | `beyonder/` | Every Pathway and Sequence a player has held |
| `Inevitable` | `status/` | An outcome that ignores wards, stand-ins and teleports |

**Batches**, each pushed to main for luka to test, as with the Dark Angel:

1. Keys 1 to 3 (Sequences 9 to 7): Dance, Ritual Spells, Contract Book, the Bestiary and Contract screen, passives 9 to 7, Circle of Inevitability deity JSON.
2. Keys 4 and 5 (Sequences 6 and 5): Endurance with Pent-up, River of Fate with Fate Fragments and Magnified Fate, passives 6 and 5.
3. Keys 6 and 7 (Sequences 4 to 0): Circles, Sufferings, Ledger, Past Selves, the Mythical Form model, passives 4 to 0, the mob kit and the `/sequence` guide.

Tests to write first: signing a Contract applies its burden and annulling keeps it a day; a Circle of Self with "I would die" loops and then gives its fate; a Misfortune fragment exchanged for Fortune moves both luck values; Reenactment recasts a recorded ability at the target.

## Questions for luka

1. **Cut, change or add?** Every entry, number and creature above is a first proposal.
2. **Signing.** I made the Summoning Dance the only way in: dance a spirit into you, then sign it. Or should you be able to sign any creature you look at?
3. **Burdens.** Contract burdens are permanent while the Contract holds. I kept clear of the downsides you ruled out for Uniquenesses (random movement, mobs hunting you, corruption, meters). Are permanent burdens fine for a pathway?
4. **The sacred three.** Keep Beginning, Process, End (every third cast a third stronger and half price), or cut it?
5. **Advancing by prayer.** The wiki says this pathway advances by praying to the Circle for a Boon. Should an Enigmatic Dance at a Circle of Inevitability altar add digestion (say 2%, once per in-game day)? It would be the mod's first acting rule.
6. **Build and push.** It is a big pathway. Three batches pushed straight to main, as with the Dark Angel, or would you rather review each one first?

**Ideas that reach beyond this pathway** (I think they fit well; nothing is built until you say so):

- **Compatible pathways.** The wiki lists the pathways the Angel Of Redemption can switch with by Characteristic: Wheel of Fortune (Snake Of Mercury), Error (Worm Of Time), Demoness (Apocalypse), Red Priest (Conqueror), Darkness (Knight Of Misfortune), Death (Pale Emperor), Twilight Giant (Hand Of God). `CharacteristicConsumption` could give neighbors double the switch chance, mod-wide.
- **The Vestments of the Inevitability.** The armor shares the pathway's name. Worn in full by an Angel Of Redemption, it could give every Circle a free loop, or make Destined Fates need one step fewer.
- **A Uniqueness slot.** The black thorn sigil would make a fine Angel Of Redemption Uniqueness one day, following your Uniqueness rules (no lent abilities, two modes, tasks and backlash).
