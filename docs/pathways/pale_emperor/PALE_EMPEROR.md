# Pale Emperor: ability design

*Circle Of Inevitability, docs/pathways/pale\_emperor/PALE\_EMPEROR.md. All seven keys (Sequences 9 to 0) are built: see "What is built" below. Every look, sound and picture is built: see "Looks, sounds and pictures" at the end.*

The Pale Emperor Pathway is the Death Pathway of Lord of the Mysteries (the Death tarot card, also called the Corpse Collector Pathway): Corpse Collector (9), Gravedigger (8), Spirit Medium (7), Spirit Guide (6), Gatekeeper (5), Undying (4), Ferryman (3), Death Consul (2), Pale Emperor (1), Death (0, the Eternal Sleeper). Source: the Death Pathway and Death Pathway/Abilities pages of the Lord of the Mysteries wiki.

This file is the plan: what every ability does, the numbers to start from, which existing parts of the spell kit build it, and which new reusable parts are worth writing first. When the code is written, move Planned to What is built (see BEAUTY\_GODDESS.md).

Pathway name in code: `Pale Emperor`. Prefix for keys, marks, tags and HUD ids: `pale_emperor_`.

The old Pathway that used to share this name is now `"Ferry Man"` in code (`Ferry_Man`, keys `ferry_man_`), so the two no longer share keys or passives. The new looks use the tags `pe_fx_`, the screen and status ids `pe_screen_` and `pe_status_`, and the HUD counters `pale_emperor_legion` and `pale_emperor_internal`.

## What is built

Code: `blasphemy_slate/beyonder_characteristics/pale_emperor/`. `PaleEmperor` holds the keys, the six wheels, the passives, the Legion rules and every event. Each wheel has its own class: `PaleEmperorSight` (key 1), `PaleEmperorSpirits` (key 2), `PaleEmperorDead` (key 3), `PaleEmperorUnderworld` (key 4), `PaleEmperorBody` (key 5), `PaleEmperorDeath` (key 6) and `PaleEmperorSovereign` (key 7). The numbers are constants at the top of each class. The game tests are in `PaleEmperorGameTests` (`./gradlew runGameTestServer -PpaleEmperorTests`).

New reusable parts: `status/Legion` (a roster of servants with a cap, stow and unleash, rebellion, and the servants that just fell: `Legion.fallen`, `Legion.raiseAgain`), `status/Pallor` (levels 1 to 5 of drained color), `combat/Gate` (a door that pulls, takes behind it and spits back with a toll) and `Marionette.turnOn` (a servant turns on its master for a while).

Every ability in the tables below works as written, with these readings:

- "Rampagers" (Eye of Death, the "dead" bonus) are anyone with Madness above 0.
- Servants let out of the Internal Underworld come back as summons, with fresh time.
- One Illusory Eye, one lake, one swamp and one frost domain per player at a time.
- Spirit Swap moves the hit and the Silence to the servant; taking out a spirit (another Pathway's spirit extraction) is not redirected yet.
- `SpiritCall` was not written: `PaleEmperorFx` already holds each spirit's timing, so the spirit code only waits for its ticks.
- Field guide: `/sequence` opens PaleEmperorGuide (key 1, the six wheels with every entry's numbers taken from the constants, and the passives). A new wheel entry gets a card from its description by itself; add its numbers in `PaleEmperorGuide.details`.
- Sequence 0 to 2 have 78400 spirituality at most (`Beyonder`), so the Death costs are lowered to fit: Eternal Sleep 60000, Endpoint 70000, Cycle of Reincarnation 75000.
- Nation of the Dead, Pale World and Endpoint lie where you stood when you cast them; they do not follow you.
- Aversion to Light ends completely at Ferryman (3), Sun and Tyrant powers included.
- Enslavement (2) makes lesser Death Beyonders' Language of the Dead hold twice as long; cleanses still free them.
- Pale World softens every fall inside it, enemies' too.
- The Cycle of Reincarnation wards allies and servants, not the caster (Reincarnation is for that).

To add a servant kind (like the Death Knight): build the mob, `Legion.join(owner, mob, slots, "kind")`, and `Legion.addRestorer` so it can come back out of the Internal Underworld. To raise the cap later: `Legion.addCapRule`.


## Theme

A pathway of death, spirits and the dead who obey. The low Sequences see the spirit world, speak to it and call natural spirits. The middle Sequences raise an Undead Legion and open the Underworld in front of you and inside you. The high Sequences wield the authority of Death itself: a gaze that kills, Absolute Death, whole nations of the dead, then Pallor (a world drained of color), the Death Decree and Eternal Sleep.

Colors: bone ivory (0xE8E4D0), dark green scales (0x2F5D3A), pale yellow oil (0xD9CF7A), black, and the pale-white flame (0xF2F6EE with a green rim). Pathway color: 0xC9D8C5.

From Sequence 4 the Beyonder can show a Feathered Serpent form, complete at Sequence 2: dark green scales, white feathers stained with pale oil, bare bone, pale flames in the eye sockets.

Nothing here breaks blocks or lights real fire. The pale flame, Pallor, the Door and the Styx only show and hurt; the ground is never changed.

## How it is laid out

It follows the Star Dragon pattern: seven keys (G H J K L N M). Key 1 is one ability with a normal and a sneak cast. Keys 2 to 7 are wheels.

- **Sneak + key opens the wheel** to choose an entry (`AbilityWheel.create(...).selectThenFire().noCooldowns()`). **The plain key fires the last pick** at its normal cost. No pick yet: the plain key opens the wheel. Every entry has its own Sequence and cost; entries above the player's Sequence are greyed.
- **No cooldowns.** `KEY_COOLDOWNS = false` with `Cooldowns.addFree(Cooldowns.keysStartingWith(pale_emperor_))`, and every wheel `.noCooldowns()`. Spirituality is the main limit. The others: the Legion cap, upkeep on forms, one blood price, and the Light aversion (see Passives).
- An entry that ends something is `.free(...)` while it is up: casting it again ends it at no cost (forms, Nation of the Dead, Pale World, Endpoint).
- No order key is needed for servants: they fight like marionettes (see The Legion).

Abilities do not map one to one to Sequences. Sequences 7 to 4 hold most, because the wiki gives the Spirit Medium, Spirit Guide, Gatekeeper and Undying the most hands-on powers. Sequences 3 to 0 have fewer, heavier ones, and each also strengthens what is already there (see Grows with the Sequence). No Sequence is left without something.

| Sequence | Abilities |
| --- | --- |
| Corpse Collector (9) | Spirit Vision |
| Gravedigger (8) | Eye of Death, Grasping Spirits |
| Spirit Medium (7) | Illusory Eye, Frost Shadow, Earth Spirit, Zombie Disguise |
| Spirit Guide (6) | Resurrection, Language of the Dead, Spirit Swap, Goddess of the Lake |
| Gatekeeper (5) | Door to the Underworld, Internal Underworld, Unleash the Dead, Death Envoy, Pale Girl |
| Undying (4) | Withering Wind, Sealing, Spirit Step, Spirit Body, Reincarnation, Feathered Serpent |
| Ferryman (3) | Ferryman's Gaze, Hands of the Ferryman, Ferry Across the Styx |
| Death Consul (2) | Absolute Death, Nation of the Dead, Pale-White Flame, King of the Dead |
| Pale Emperor (1) | Death Decree, Pale World, Soul Control, Feather Seal, Pale Death |
| Death (0) | Eternal Sleep, Endpoint, Cycle of Reincarnation |

Costs are spirituality. Sequence 9 and 8 follow the Star Dragon numbers, Sequence 7 to 3 follow the Attendant Of Mysteries ladder, Sequence 2 to 0 are an extrapolation. Check all of them against SEQUENCES.md before coding.

## Keys

| Key | Ability | Sequence | Normal cast | Sneak cast |
| --- | --- | --- | --- | --- |
| 1 | Sight | Corpse Collector (9), Gravedigger (8) | **Spirit Vision** (9, 250): for 20 seconds you see the spirit world. Living things, undead and spirits within 32 blocks show as pale outlines through walls, evil and undead glow sickly green, and wraiths and evil spirits show even in full light. | **Eye of Death** (8, 350): you press down on your eyes and they turn grey, then colorless, for 12 seconds. The enemy you look at (40 blocks) is read in chat (`Dossier`, depth 1) and its node is found: your ability hits on it do 15% more, 30% more on undead and spirits (`Appraisal` with a `WeaknessTable`). Rampagers count as dead souls. |
| 2 | Spirit Channeling | Gravedigger (8) to Gatekeeper (5) | The last pick, no wheel (none yet: opens the wheel) | Opens the Spirit Channeling wheel |
| 3 | The Dead | Spirit Guide (6) to Undying (4) | The last pick, no wheel | Opens the Dead wheel |
| 4 | Underworld | Gatekeeper (5) to Undying (4) | The last pick, no wheel | Opens the Underworld wheel |
| 5 | Body of the Dead | Spirit Medium (7) to Undying (4) | The last pick, no wheel | Opens the Body wheel |
| 6 | Death | Ferryman (3) to Death Consul (2) | The last pick, no wheel | Opens the Death wheel |
| 7 | Pale Emperor | Pale Emperor (1) to Death (0) | The last pick, no wheel | Opens the Pale Emperor wheel |

## Key 2 wheel: Spirit Channeling (`pale_emperor_spirits`)

The Spirit Medium's core: natural spirits and the dead answer you. No materials are needed except where noted.

| Entry | Sequence | Cost | What it does |
| --- | --- | --- | --- |
| Grasping Spirits | Gravedigger (8) | 350 | Nearby spirits answer you and seize the enemy you look at (16 blocks): held in place 2 s, then Slowness II for 3 s. Up to four pale hands rise around it. |
| Illusory Eye | Spirit Medium (7) | 900 | A nearly transparent eye with ghastly-pale whites floats to where you aim (48 blocks) and hangs there 20 s, looking down without blinking. Every living thing within 20 blocks of it glows for you, hidden ones too, and a soft chime sounds when something new enters. A Spirit Medium's telescope. |
| Frost Shadow | Spirit Medium (7) | 1250 | A frost spirit rises around you for 10 s: a frozen domain 12 blocks across (enemies slowed and freezing), armor-like ice on you (`ConjuredArmor`: 25% less damage, 6 absorption) and a colossal frost scythe in your hands (`ConjuredWeapon`: sweeping arc 4 blocks, +10 damage, freezes the struck for 1 s). The strongest spirit you can channel without materials. |
| Earth Spirit | Spirit Medium (7) | 1250 + 4 health | Needs your blood: 4 health, never enough to kill you. Weathered stone hands soften the ground within 6 blocks of where you aim into swamp for 8 s (Slowness III, no jumping) and drag the enemy there underground (`Burial.bury`: 1 s down, 2 s under). |
| Goddess of the Lake | Spirit Guide (6) | 2450 | A foggy lake shimmering with light spreads over the spot you aim at (8 blocks across, 10 s). Concentric ripples run out and beautiful, illusory figures float up. Enemies inside are drawn slowly toward its middle (`Spells.pull`) and slowed; after 3 s inside they are Afraid (`Fear`, 4 s). Allies inside lose Fear and Slumber. |
| Pale Girl | Gatekeeper (5) | 3000 | A nearly illusory girl with pale skin and jet-black lips clings to you, or to the ally you look at, for 20 s. Her chill ends Slumber, Fear, Silence and Blindness on the bearer and none of them takes while she is there (nightmares slide off). Enemies that strike the bearer in melee are slowed 2 s. |

## Key 3 wheel: The Dead (`pale_emperor_dead`)

The Spirit Guide's powers: the Language of the Dead, Resurrection, and the swap of spirits. Everything raised or taken here joins the Legion.

| Entry | Sequence | Cost | What it does |
| --- | --- | --- | --- |
| Resurrection | Spirit Guide (6) | 700 per body | The freshest dead mobs within 12 blocks (fallen in the last 30 s) climb back up as skeletons and zombies of what they were (`Fallen.near`, `Fallen.take`, `Fallen.rise`) and fight for you for 120 s. They have no will and no regeneration. Bosses and players are never raised. It raises as many as there are free Legion slots. With no fresh dead, one skeleton claws out of the ground you aim at, for double cost. |
| Language of the Dead | Spirit Guide (6) | 2000 | You speak the mystical language: a 1.5 s chant (`Countdown`, silent) that holds while the target stays in sight within 24 blocks. The target's Spirit is urged out of its body, past flesh and armor. A mob with up to 150 max health becomes yours for 30 s (`Marionette.control`, joins the Legion). A player or anything bigger: the spirit is half pulled out, held 2 s (`Spells.holdLength`), 30 damage (`Spells.strikeThrough`) and Silence 3 s. |
| Spirit Swap | Spirit Guide (6) | 1250 | You swap your own spirit with the nearest Legion servant within 16 blocks for 8 s (`Substitute`, the servant stands where you stood). The next hit that would land on you lands on it. For the 8 s, Silence, Slumber, Fear and spirit-extraction attacks go to it too. With no servant near: nothing spent. |
| Withering Wind | Undying (4) | 5000 | The Language of the Dead becomes a spell system; this is its first spell. A cold, silent gust fills a cone 10 blocks long (35 degrees each side): everything in it Withers (`Decay` 15% for 10 s, `NoHeal`). Non-boss mobs with up to 60 max health, and summons, crumble like snow and die. |

## Key 4 wheel: Underworld (`pale_emperor_underworld`)

The Gatekeeper's Door and Internal Underworld, and the Undying's authority over the Underworld.

| Entry | Sequence | Cost | What it does |
| --- | --- | --- | --- |
| Door to the Underworld | Gatekeeper (5) | 3500 | You imprint the Door's mark on your palm and slam it down where you aim (20 blocks). The Door stands open for 4 s with a terrifying suction (`Spells.pull`, 0.9 blocks a tick) on the target and everything within 10 blocks, and the spare force tugs at the area. Bloody skinless arms, toothy tentacles and vines with baby faces reach out (`PaleEmperorFx.UNDERWORLD_ARM`, `DragUnder`). Whoever is pulled in is behind the gate (`Exile` 3 s): non-boss mobs with up to 60 max health die there; everything else comes back spat out with 35% of its max health gone (a boss 10%). It also drinks airborne poison: potion clouds within 10 blocks are cleared. |
| Internal Underworld | Gatekeeper (5) | 2500 | You use your body as a cage. Legion servants within 16 blocks are drawn into the center of your brow: stowed, safe, no upkeep, their time paused. Capacity is twice the Legion cap. |
| Unleash the Dead | Gatekeeper (5) | free | Its own wheel entry beside Internal Underworld: the servants sealed inside you step out where you aim (16 blocks), as many as the Legion has room for. |
| Death Envoy | Gatekeeper (5) | 3000 | Your arm turns illusory and reaches 16 blocks to the enemy you look at (`Ray`, 6 tick warning shown as the pale palm approaching). The target is numbed as if possessed by a wraith (Slowness IV 3 s, Weakness) while its Spirit Body is extracted: 40 damage and held 2 s. A target under half health is squashed for 70 instead. |
| Sealing | Undying (4) | 4000 | The Underworld seals what you point at. The enemy you look at is Sealed for 8 s (`Seal`: no abilities, no teleports, and nothing that cleanses or frees opens it). |
| Spirit Step | Undying (4) | 5000 | You use the Underworld as an anchor to cross the Spirit World. You slip through the wall in front of you and come out up to 24 blocks along where you aim (walls up to 8 thick, `Teleport.throughWall`), hidden for 1.5 s on the far side. With no wall in front it is a blink to the spot. Obeys Teleport roots. No blocks change. |

## Key 5 wheel: Body of the Dead (`pale_emperor_body`)

How the Beyonder wears death: a disguise, a half-spirit body, a second life and the Feathered Serpent. Each body is a `Form`, so one at a time: casting another replaces the first.

| Entry | Sequence | Cost | What it does |
| --- | --- | --- | --- |
| Zombie Disguise | Spirit Medium (7) | 900 | You wear a zombie's guise for 90 s: undead mobs and spirits ignore you, and the cold, decay, withering and corrosion of cadaveric auras do not hurt you. You look pale and tattered. Cast again to take it off (free). |
| Spirit Body | Undying (4) | 5000 + 100 a second | A body between flesh and spirit for 30 s, ending when the upkeep cannot be paid. You show as an outline: 60% less physical damage (`Form.cutsDamage`), no fall damage, Speed I, and mobs forget you beyond 8 blocks (`Unreadable`). Cast again to leave it (free). |
| Reincarnation | Undying (4) | 6000 | The Undying's second life. For 10 minutes a `DeathWard` waits (`HudTimer`): when you would die, you die and rise on the same spot at 60% health, with everything that ailed you and your madness gone, and your Legion stowed inside you. Each rising leaves a death imprint (`Tellings`): the 4th within 10 minutes and the ward does not save you. |
| Feathered Serpent | Undying (4) | 6000 | Your Mythical Creature Form, still incomplete: for 40 s a half-formed Feathered Serpent coils around you (`GiantForm` at 1.5 times your size, Strength II, Resistance I, longer reach). Enemies that look at you within 8 blocks start to rot (`Decay`, stacking 5% a second). Disregarding all consequences: when it ends you are left Weak and Slow for 10 s. Cast again to end it (free). |

## Key 6 wheel: Death (`pale_emperor_death`)

The Ferryman's and the Death Consul's authority over Death.

| Entry | Sequence | Cost | What it does |
| --- | --- | --- | --- |
| Ferryman's Gaze | Ferryman (3) | 10000 | Your eyes turn bottomless for 6 s. Every enemy you look at within 24 blocks withers (`Decay` deepening 8% a second). An enemy that looks back at you within 20 blocks (its look within 25 degrees of you) meets your eyes and dies: a non-boss with up to 80 max health at once, a player loses 30% of max health a second, a boss 5% (`Spells.strikeThrough`). |
| Hands of the Ferryman | Ferryman (3) | 8000 | Touch within 6 blocks. On an enemy it is the left hand: Death comes closer (`Decay` +20% of max health, stacking to the cap, no healing for 15 s), and the 3rd touch while it holds claims the target: a non-boss dies, anything else loses 30% of its max health. On an ally, on yourself, or on nothing, it is the right hand: it reverses Death (heals half of the missing health, ends Decay, Corrosion, Pallor and Wither), and a Legion servant that fell in the last 10 s rises again at full health. |
| Ferry Across the Styx | Ferryman (3) | 12000 | A pale boat slides out of the River Styx at your feet. You and up to 6 allies within 8 blocks cross to where you aim (48 blocks away) in 1.5 s, hidden on the way, and come out Concealed for 2 s. Both ends leave a pool of Styx water for 6 s: enemies in it get Slowness III and cannot heal. Obeys Teleport roots. |
| Absolute Death | Death Consul (2) | 22000 | You strip all vitality from an area: a sphere 14 blocks across at the spot you aim at (24 blocks), for 6 s. Enemies inside cannot heal, be revived or leave a stand-in (`Decree` with HEALING, RESURRECTION and STAND\_INS) and lose 3% of max health a second (a boss 1%). Undead and your Legion inside are untouched. |
| Nation of the Dead | Death Consul (2) | 26000 | A city-sized domain of Death and Pallor around you, 40 blocks wide for 40 s (`Zone.around`). Non-boss mobs with up to 40 max health inside die at once and rise as your Legion (the cap is doubled while it stands). Stronger ones Wither (`Decay` 10% a second and growing with the time inside) and gather Pallor; players too. Allies are spared and your servants heal 2% a second. Cast again to end it (free). |
| Pale-White Flame | Death Consul (2) | 20000 | You spit pale-white flame in a cone 20 blocks long (40 degrees each side): 120 damage (`Spells.strikeThrough`), `Decay` 8 s, Pallor level 2. It leaves a pale fire on the ground at the end of the cone for 6 s (`Zone`: 15 damage a second and Pallor). In the Feathered Serpent form it is 40 blocks long, 60 degrees each side and 200 damage: enough to cover a whole mausoleum. No real fire. |
| King of the Dead | Death Consul (2) | 18000 | Every fresh dead mob within 30 blocks (fallen in the last 60 s) rises at once, and two Death Knights climb out of the Underworld. For 30 s the Legion cap is doubled, your Legion hits 1.5 times as hard, regenerates 5% a second and cannot be turned or rebel, and the Internal Underworld takes any number. |

## Key 7 wheel: Pale Emperor (`pale_emperor_sovereign`)

Pallor, the Death Decree, Enslavement, and the Eternal Sleeper's authority.

| Entry | Sequence | Cost | What it does |
| --- | --- | --- | --- |
| Death Decree | Pale Emperor (1) | 45000 | Any target seen or pointed at by you dies. A `Ray` along your look (48 blocks, pierces everything on the line, stopped by walls) with a 4 tick warning of a pale line. Once it fires it cannot be dodged. Everything on the line: a non-boss with up to 300 max health dies, anything else loses 60% of max health (`Spells.strikeTrue`), a boss 20%. |
| Pale World | Pale Emperor (1) | 50000 | You create a world devoid of all color: a grey zone 30 blocks wide for 20 s at the spot you stand. Colors Die and powers Wither. Enemies inside gain Pallor, a level every second up to 5. Enemy zones, domes and decrees inside are ended once at cast (`Zone.closeNear`, `Dome.weaken`). Falls are almost harmless inside: 40 to 50 blocks hurts like 5 or 6 (fall damage cut to 12%). Allies are not affected. Cast again to end it (free). |
| Soul Control | Pale Emperor (1) | 30000 | You extract the target's Spirit Body (24 blocks, no chant). A non-boss mob with up to 400 max health becomes yours for 120 s (joins the Legion). A player or a boss: the body collapses, held 6 s (`Spells.holdLength`), Silence 6 s and 40% of max health lost. Even when it fails, a target is left in severe mental chaos (Weakness II and Slowness II for 4 s). |
| Feather Seal | Pale Emperor (1) | 35000 | You draw a symbol like a long-feathered bird or a coiled Feathered Serpent. Up to 3 enemies you can see within 30 blocks are sealed: the symbol absorbs the light around them (`Nocturnality.forceNight` on each), flies at them and fuses. Each is held (`Root` EVERYTHING, `Seal`) while you stay within 40 blocks, for 20 s at most, and gains a level of Pallor every second. At Pallor 5 a non-boss dies, anything else loses 25% of max health. |
| Pale Death | Pale Emperor (1) | 30000 | Everything borrowed and kept alive ends. On the enemy you look at (30 blocks): its boons and wards are stripped (`Dispel`), its Forms and Giant Forms end, and every summon, marionette and clone of it within 24 blocks dies (`Dispel.unmake`). Its gear loses 30% durability. |
| Eternal Sleep | Death (0) | 60000 | Death becomes conceptual: life dies, memories die, the connections between things die. The enemy you look at (40 blocks) loses its stand-ins and wards first, then: a non-boss dies; a player or a boss falls into Eternal Slumber (`Slumber.ETERNAL`, 20 s, a boss 10 s) and is Sealed. Its clones, marionettes and substitutes die with the main body. |
| Endpoint | Death (0) | 70000 | You are the final destination of all things. A field 30 blocks wide around you for 30 s (`Zone.around`): enemies in it cannot heal, be revived or leave a stand-in (`Decree`). Every mob that dies inside rises at once as your servant (the cap is doubled) and gives back 2% of your max spirituality (a boss 5%). Cast again to end it (free). |
| Cycle of Reincarnation | Death (0) | 75000 | You open your own Cycle: for 5 minutes up to 8 allies within 48 blocks, players and Legion servants, each get a `DeathWard`. One who would die is carried back through the Underworld to the Door that opened at your feet, and rises 5 s later at 50% health. Each ally is saved once. |

## Grows with the Sequence

These do not get their own key or entry. The same ability is stronger from the Sequence on.

| Ability | From | What changes |
| --- | --- | --- |
| Spirit Vision | Spirit Medium (7), Undying (4) | Reach 48, then 64 blocks. At 7 it also pulls the hidden within 12 blocks out of hiding. |
| Eye of Death | Spirit Medium (7), Undying (4) | The read goes deeper: depth 2 (defenses), then depth 3 (Beyonder identity and powers). Reach 60, then 80. |
| Spirit Channeling entries | Spirit Guide (6) | Every spirit you call lasts 50% longer. |
| Resurrection | Undying (4) | Servants last 300 s instead of 120 s. How many it raises follows the Legion cap. |
| Language of the Dead | Undying (4), Death Consul (2) | At 4 the language is a spell system: the chant is 0.8 s and it takes anything up to 300 max health. At 2 it is Enslavement: Death Pathway Beyonders below Sequence 2 are held twice as long and cleanses do not free them. |
| Door to the Underworld | Undying (4), Ferryman (3) | At 4 it is a battlefield: 16 blocks, 12 s, pulling and raving (each second every enemy inside may be Afraid for 1 s), and a Death Knight climbs out and joins the Legion. At 3 a Styx Servant answers instead. |
| Internal Underworld | Undying (4), Death Consul (2) | Capacity 3 times the Legion cap at 4, 4 times at 2. |
| Spirit Body | Ferryman (3) | Upkeep 50 a second, lasts 60 s. |
| Reincarnation | Ferryman (3), Death Consul (2) | The imprint limit rises from 3 to 4, then 5. At 2 you rise hidden for 3 s: dead Consuls are still Consuls. |
| Feathered Serpent | Ferryman (3), Death Consul (2), Pale Emperor (1) | At 3: 5 blocks tall, 60 s. At 2 it is complete: 8 blocks tall, it flies (`Form.flies`), has no aftermath, and the Pale-White Flame doubles. At 1 it coils and grows wings and a crown. |
| Sealing | Death Consul (2) | Seals everything within 4 blocks of the target for 15 s. |
| Hands of the Ferryman | Death Consul (2) | Reach 12 blocks; one touch counts as two. |
| Ferryman's Gaze | Death Consul (2) | Reach 40 blocks; a boss takes 10% a second. |

## Passives

| Passive | From Sequence |
| --- | --- |
| Gloom: Wither and freezing cannot hurt you, and undead mobs and spirits do not target you unless you hit them (`LivingChangeTargetEvent` rule). Knowledge (Undead): undead and spirits take 20% more from you. | Corpse Collector (9) |
| Aversion to Light: you count as undead for `Spells.isEvil`, so Dawn Aura, Light of Dawn, Sunlight Ray and every burns-evil-and-undead power hurts you too, and abilities cost 25% more under open daylight (`Spells.addCostScale`). It eases at Ferryman: only true Purification (Sun and Tyrant powers) still counts. | Corpse Collector (9), Ferryman (3) |
| Strong Body: Strength I and Speed I | Gravedigger (8) |
| Spirit Affinity: natural spirits and the dead treat you as one of them (`Spells.addAllyCheck` for spirit mobs). Spirit Perception: hidden enemies within 12 blocks cannot stay hidden (as the Star Dragon's Sense of Passages) | Spirit Medium (7) |
| Spirit Guide: you can hold a Legion (see The Legion) | Spirit Guide (6) |
| Gatekeeper's Senses: a soft chime when something starts hunting you from out of sight; Resistance I and half knockback (`bodyTick`) | Gatekeeper (5) |
| Undying: a blow from melee, arrows or a fall that would kill you leaves you on one heart instead and costs 25% of your max spirituality (once every 3 s). If you cannot pay, you die. The void, magic, Purification and `/kill` are not softened. | Undying (4) |
| Dead Man Walking: 40% less physical damage; drowning, poison and suffocation cannot hurt you | Ferryman (3) |
| Enslavement: undead mobs within 24 blocks cannot attack you; undead and Death Pathway Beyonders below Sequence 2 within 16 blocks are slowed 30% and take 25% more from you; your Legion cannot rebel against anyone below Sequence 1 | Death Consul (2) |
| Sovereign of Spirits: living things within 12 blocks that can see you gather Pallor slowly (a level every 4 s, up to 3), with no effort of yours | Pale Emperor (1) |
| Source of the Undead: anything that dies within 24 blocks leaves its body free to raise for 60 s and returns 2% of your max spirituality (a boss 5%); undead never attack you at all | Death (0) |

## The Legion

The Legion is every servant you raised, took or called: Resurrection, Language of the Dead, Soul Control, Door to the Underworld, Nation of the Dead, King of the Dead, Endpoint. One roster per player, its own cap (`Marionette.MAX_PER_MASTER` is not used for it).

|  | Spirit Guide (6) | Gatekeeper (5) | Undying (4) | Ferryman (3) | Death Consul (2) | Pale Emperor (1) | Death (0) |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Cap | 3 | 4 | 6 | 8 | 12 | 20 | 30 |

- Over the cap, the servant with the least time left is let go (as Marionette does).
- A counter beside the hotbar: `HudCounter` with Legion 4/6 and a picture of its own.
- Servants fight like marionettes: they go after what you last hit, what hit you, or monsters within 16 blocks, and walk back to you when idle. No order key.
- Kinds: a skeleton or zombie (what the corpse was, 1 slot); a Death Knight (`Construct` with a wither skeleton body shown, 80 health, 12 damage, 2 slots); a Styx Servant (`Construct`, 150 health, 20 damage, 3 slots, its gaze Withers what it looks at).
- Rebellion: when a Death Pathway enemy of a higher Sequence than yours (a lower number) stands within 24 blocks of a servant, each second it has a 20% chance to turn on you for 6 s. The Death Consul passive ends this against anyone below Sequence 1, and King of the Dead ends it for 30 s.

## Reusable parts worth writing first

The plan leans on what is in the spell kit. These new parts are worth writing once, because several abilities share them.

1. **`Legion`** (`status/`, built): the roster above. One roster per owner over `Fallen.rise`, `Marionette.control` and `Construct`. It holds the cap by Sequence (`Legion.addCapRule` for later bonuses), the `HudCounter`, stow and unleash (Internal Underworld), the rebel check, and a count for what others ask. Used by keys 3, 4, 6 and 7.
2. **`Pallor`** (`status/`, built): levels 1 to 5 on an entity, like `Weight`. Each level slows 10%, makes it deal 8% less (through `Enfeebled`) and makes its casts cost 10% more (`Spells.addCostScale`). Level 5 is dead color: held 1.5 s, then it falls back to level 2. `Pallor.apply(target, level, ticks)`, `level`, `end`, `addImmunity`, and the grey screen of the victim as its look. Used by the Pale-White Flame, Nation of the Dead, Pale World, Feather Seal and Sovereign of Spirits.
3. **`Gate`** (`combat/`, built): a door that pulls, takes someone behind it (`Exile`) and spits them back with a toll. `Gate.at(ground, radius).pulls(speed).behind(ticks).toll(fraction).keeps(maxHealth)`. Used by the Door to the Underworld, the Ferry Across the Styx (the boat's arrival) and the Cycle of Reincarnation (the Door that carries allies back).
4. **`SpiritCall`** (`combat/`): a spirit that appears, acts on a beat and dissolves: one `ModelFx` whose keys come from named tick constants, a `Zone` for what it does, one tag for cleanup, and an optional blood price. Used by Grasping Spirits, Illusory Eye, Frost Shadow, Earth Spirit, Goddess of the Lake and Pale Girl. Writing it once keeps six spirits from repeating the same model, timing and tag code.
5. **`PaleEmperorFx`**: keep what is there (the underworld arm, the wraith, wings, crown) and add the new looks below.

Parts that already exist and need no new code: the Light aversion (`Spells.addEvilCheck` and `Spells.addCostScale`), Absolute Death and Endpoint (`Decree`), Pale Death (`Dispel`), Eternal Sleep (`Slumber.ETERNAL` and `Seal`), Reincarnation and the Cycle (`DeathWard`), every body (`Form`).

## Plugging it into the mod

- Add every ability to the table in SEQUENCES.md with the Sequence its method checks.
- One line per key in `PathwayAbilities.ALL` with the same name and Sequence. Wheel entries are individually copyable. Mark `OWN_PATHWAY_ONLY` and `.notCopyable()` for what needs the Pathway's own state: Unleash the Dead, every form, Reincarnation, the Cycle.
- Give each wheel `.pathway(Pale Emperor)` so the `AbilityCatalog` lists its entries, and add `Pale Emperor` to `SequenceCommands.PATHWAYS`.
- Add the Pathway to `AbilityGuide.PATHWAYS` with a card for each key and wheel entry.
- The seven key handlers (`SKeyPressAbilityOneUsed` through `SevenUsed`) each get one call next to the other Pathways.
- Passives run from `SequencePassives`; the once-a-second body changes go in one `bodyTick`.
- Split the code like the Star Dragon: `PaleEmperor` (keys, wheels, passives), `PaleEmperorSpirits`, `PaleEmperorDead`, `PaleEmperorUnderworld`, `PaleEmperorBody`, `PaleEmperorDeath`, `PaleEmperorSovereign`, and `PaleEmperorFx` for every look and sound.

## New looks and models needed

Illusory Eye, frost shadow and scythe, earth spirit hands, the lake and its figures, pale girl, the Door to the Underworld, Death Knight, Styx Servant, spirit body outline, Feathered Serpent (half, complete, coiled), Styx boat and pool, pale-white flame and fire, Death Decree line, Feather Seal symbol (bird and serpent), the grey Pallor screen, and the Pale World's colorless dome.

## Looks, sounds and pictures

Everything the abilities need to look and sound right is built already, in `PaleEmperorFx.java` (`blasphemy_slate/beyonder_characteristics/pale_emperor/`). It only shows things. The ability code does the damage, holding, pulling, raising and healing, at the ticks the constants name (`GRASP_CLOSES`, `EYE_OPENS`, `FROST_RISEN`, `SCYTHE_HITS`, `EARTH_GRASPS`, `LAKE_SPREAD`, `RESURRECTION_RISES`, `CHANT_TICKS`, `PULL_TICKS`, `DOOR_MARK_SLAMS`, `DOOR_OPEN`, `ENVOY_REACHES`, `SERPENT_FORMED`, `FERRY_LEAVES`, `FERRY_ARRIVES`, `FLAME_REACHES`, `KNIGHT_RISES`, `DECREE_WARN`, `SOUL_TAKEN`, `FEATHER_SEAL_FUSES`, `CYCLE_RISES`), waiting for them with `Later.run`.

![In game](assets/in_game.png)

Pictures of the rest: [the box models](assets/models.png), [the picture models](assets/pictures.png), [the wheel, status, Legion and Pathway icons and the full-screen pictures](assets/icons.png).

**See them in game** (cheats on): `/paleemperorfx all` plays every display one after another (`/paleemperorfx all 2` twice over), and `/paleemperorfx <name>` plays one (TAB lists the names). Displays that need a target use the nearest mob within 12 blocks, so spawn a zombie or a villager in front of you first. `/paleemperorfx wheel_icons` lays all 36 wheel pictures on your screen, `/paleemperorfx statuses` every status picture. The command is in `PaleEmperorFxGallery.java`: each display is a `Case` there, and each `Case` is also a worked example of the calls one ability makes.

Every timed look takes a `tag` (one per cast: `PaleEmperorFx.tagFor("name")`) and has an `...End` that takes it away early. Looks that only one player should see take a `ServerPlayer viewer`.

| Ability | Calls |
| --- | --- |
| Shared: Pallor | `pallor(sl, victim, level, ticks)` (levels 1 to 5: grey ash off it, and a player's screen drains of colour, `screen_pallor_1` to `5`, with "Pallor 3" beside the hotbar; call again when the level changes), `pallorDead(sl, victim, ticks)` for level 5, `pallorEnd(victim)` |
| Shared: the Legion | `legionJoin(sl, servant)` (raised, taken or called), `legionMark(sl, servant, ticks, tag)` (the small soul flame over its head), `legionRebel(sl, servant)`, `legionCounter(owner, count, cap)` / `legionCounterHide(owner)` |
| Shared | `withering(sl, target)` (one tick of grey ash), `spiritFade(sl, at)` (a spirit or summon dissolves) |
| 1 Sight | Spirit Vision: `spiritVision(sl, player, ticks, tag)`, `spiritVisionSees(viewer, seen, undeadOrEvil)` every 10 ticks (pale or sickly green outline, through walls, for the viewer alone), `spiritVisionEnd`. Eye of Death: `eyeOfDeath(sl, player, ticks, tag)`, `deathRead(viewer, target, ticks)` (the death eye over the read enemy), `eyeOfDeathEnd` |
| 2 Spirit Channeling | `graspingSpirits(sl, target, hands)` (closes at `GRASP_CLOSES`, sinks at `GRASP_TICKS`); `illusoryEye(sl, spot, radius, ticks, tag)` (open at `EYE_OPENS`), `illusoryEyeSees(viewer, seen)`, `eyeChime(viewer, at)`, `illusoryEyeEnd`; `frostShadow(sl, caller, radius, ticks, tag)` (risen at `FROST_RISEN`), `frostScytheSwing(sl, caller, ticksLeft, tag)` (hits at `SCYTHE_HITS`), `frozen(sl, target)`, `frostShadowEnd`; `earthSpirit(sl, caller, spot, target, radius, ticks, tag)` (the stone hand closes at `EARTH_GRASPS`), `swampDrag(sl, target)`, `earthSpiritEnd`; `goddessOfTheLake(sl, spot, radius, ticks, tag)` (spread at `LAKE_SPREAD`), `lakeRipple`, `lakeDraws(sl, target, middle)`, `lakeEnd`; `paleGirl(sl, bearer, ticks, tag)`, `paleGirlChill(sl, touched)`, `paleGirlEnd` |
| 3 The Dead | `resurrection(sl, corpse)` then `rise(sl, servant)` at `RESURRECTION_RISES`; `languageOfTheDead(sl, speaker, target, ticks, tag)` (the chant, `CHANT_TICKS`), `spiritPulled(sl, speaker, target, whole)` (out over `PULL_TICKS`; whole = taken, otherwise it snaps back); `spiritSwap(sl, caster, servant, ticks, tag)`, `spiritSwapTakes`, `spiritSwapEnd`; `witheringWind(sl, caster, length, halfAngle)`, `crumble(sl, body)` |
| 4 Underworld | `doorMark(sl, caster)` then `doorToTheUnderworld(sl, ground, yaw, ticks, battlefield, tag)` at `DOOR_MARK_SLAMS` (open at `DOOR_OPEN`; battlefield = Undying's bigger Door), `doorPull(sl, ground, radius)` every 10 ticks, `pulledIn(sl, victim, door, ticks)`, `spatOut(sl, victim)`, `doorEnd` to shut it early; `internalStow(sl, caster, servant)`, `internalUnleash(sl, caster, spot)`, `internalUnderworld(caster, held, capacity)` (status and counter, 0 hides them); `deathEnvoy(sl, caster, target)` then `envoyExtract(sl, caster, target, squashed)` at `ENVOY_REACHES`; `sealing(sl, target, ticks, tag)` / `sealingEnd`; `spiritStep(sl, walker, from, to)` |
| 5 Body of the Dead | `zombieDisguise` / `zombieDisguiseEnd`; `spiritBody` / `spiritBodyEnd`; `reincarnation(sl, undying, ticks)`, `dieAndRise(sl, undying, imprints)`; `featheredSerpent(sl, beyonder, SerpentStage.X, ticks, tag)` (`HALF` from 4, `GROWN` from 3, `COMPLETE` at 2, `CROWNED` from 1 with wings and crown; formed at `SERPENT_FORMED`), `serpentHiss`, `serpentGaze(sl, looker)`, `featheredSerpentEnd(sl, beyonder, aftermath, weakTicks, tag)` |
| 6 Death | `ferrymansGaze(sl, ferryman, ticks, tag)`, `gazeWithers(sl, ferryman, target)` each second, `gazeMet(sl, ferryman, victim)`, `ferrymansGazeEnd`; `handLeft(sl, ferryman, target, touches, ticks)`, `claimed(sl, target)` on the third touch, `handRight(sl, healed)`, `servantRestored(sl, servant)`; `ferryAcrossTheStyx(sl, from, to, passengers, poolTicks, tag)` (leaves at `FERRY_LEAVES`, arrives at `FERRY_ARRIVES`), `styxPool` / `styxPoolEnd`; `absoluteDeath(sl, center, ground, radius, ticks, tag)`, `absoluteDeathPulse`, `absoluteDeathEnd`; `nationOfTheDead(sl, center, radius, ticks, tag)`, `nationRise`, `nationEnd`; `paleWhiteFlame(sl, consul, length, halfAngle, serpent)` (reaches the end at `FLAME_REACHES`), `flameStruck`, `paleFire(sl, ground, radius, ticks, tag)` / `paleFireEnd`; `kingOfTheDead(sl, king, ticks, tag)`, `kingMark(sl, servant, ticks, tag)`, `deathKnightRises(sl, ground, yaw)` (stands at `KNIGHT_RISES`), `deathKnight(sl, construct, ticks, tag)`, `deathKnightStrike`, `styxServantRises`, `styxServant`, `styxServantGaze` |
| 7 Pale Emperor | `decreeWarn(sl, from, to)` then `decree(sl, from, to)` at `DECREE_WARN`, `decreeStruck(sl, target)`; `paleWorld(sl, center, radius, ticks, tag)` / `paleWorldEnd`; `soulControl(sl, emperor, target, taken)` (in the hand at `SOUL_TAKEN`); `featherSeal(sl, emperor, targets, bird)` (fuses at `FEATHER_SEAL_FUSES`), `featherSealed(sl, target, bird, ticks, tag)`, `featherSealEnd`; `paleDeath(sl, target)`, `unmade(sl, thing)`; `eternalSleep(sl, sleeper, ticks, tag)` / `eternalSleepEnd`; `endpoint(sl, center, radius, ticks, tag)`, `endpointPulse` every 20 ticks, `endpointRise`, `endpointEnd`; `cycleOfReincarnation(sl, death, allies, ticks, tag)`, `cycleMark`, `cycleReturn(sl, ally, door, yaw)`, `cycleRise` at `CYCLE_RISES` |
| Passives | `huntedChime(gatekeeper, hunterAt)` (Gatekeeper's Senses), `undying(sl, e)`, `freshDead(sl, at)` (Source of the Undead) |

Statuses above the hotbar: `PaleEmperorFx.status(player, Status.X, ticks)`, `statusForever` for toggles, `statusEnd` to take one away. There are 34: 18 for what the Pale Emperor holds (`SPIRIT_VISION`, `EYE_OF_DEATH`, `ILLUSORY_EYE`, `FROST_SHADOW`, `PALE_GIRL`, `SPIRIT_SWAP`, `INTERNAL_UNDERWORLD`, `ZOMBIE_DISGUISE`, `SPIRIT_BODY`, `REINCARNATION`, `FEATHERED_SERPENT`, `SERPENT_AFTERMATH`, `FERRYMANS_GAZE`, `NATION_OF_THE_DEAD`, `KING_OF_THE_DEAD`, `PALE_WORLD`, `ENDPOINT`, `CYCLE`) and 16 for what is done to others when they are players (`PALLOR`, `GRASPED`, `MIRED`, `DRAWN`, `SEEN_BY_DEATH`, `SPIRIT_DRAWN`, `BEHIND_THE_DOOR`, `SEALED`, `WITHERING`, `DEATH_NEAR`, `STYX_WATER`, `ABSOLUTE_DEATH`, `FEATHER_SEALED`, `ETERNAL_SLEEP`, `MET_THE_GAZE`, `PALE_FIRE`). The 36 wheel pictures are `PaleEmperorFx.WHEEL_SPIRIT_VISION` ... `WHEEL_CYCLE_OF_REINCARNATION`, for `.entry(...)`. The Pathway's icon beside the hotbar is in `PathwayHudIcon` under `"Pale Emperor"`.

The sounds are in `ModSounds.PALE_EMPEROR`, by name: `ModSounds.paleEmperor("door_slam")`, or `PaleEmperorFx.sound(sl, at, "door_slam", volume, pitch)`. The wings, crown and underworld arms come from the old Pathway's `FerryManFx` (`wings`, `crown`, `underworldArm`) and are used as they are.

What is in the repository, all of it made by the scripts in `tools/model_gen/pale_emperor/`. Run `python3 tools/model_gen/pale_emperor/generate.py src/main/resources/assets/circle_of_inevitability` from the repository root to remake everything (`--only models,icons` for some parts, `--preview <folder>` for an icon contact sheet), then F3+T in game:

| What | Where | Made by |
| --- | --- | --- |
| 34 box-model files (a model with steps is one file per step): spirit hands and earth hands (3 steps each, open to closed), the Ferryman's two hands, the Illusory Eye, the frost spirit, its ice shell and scythe, the lake figure, the Pale Girl, the Door to the Underworld (3 steps, shut to open), the toothy tentacle (3 steps), the vine of faces, the Death Knight and the Styx Servant (2 steps each), the spirit body, the zombie guise, the Feathered Serpent (half in 2 steps, complete in 3, and its coil), the Styx boat | `models/model_fx/pale_emperor/`, `textures/model_fx/pale_emperor/` | `models.py` (+ `textures.py`) |
| 29 picture models: the death eye, the bottomless eye, the Door's mark, the death imprint, the Feather Seal bird and serpent, the sleep sigil, the soul figure, the spirit rift, the envoy's arm, the decree line, the pale flame, and the ground pictures (frost domain, swamp, lake surface, ripple ring, grave-script, seal sigil, death circle, Nation circle, king's sigil, grave crack, Endpoint circle, Cycle wheel, Pale Death ring, Styx pool, pale floor), the necropolis ring and the Pale World dome. Many are animated | the same folders | `pictures.py` |
| 36 wheel pictures (32 px), 34 status pictures (16 px), the Legion counter's picture, the Pathway icon, and 10 full-screen pictures (Pallor 1 to 5, Spirit Vision, the death sight, behind the Door, the Styx crossing, Eternal Sleep) | `textures/gui/ability_menus/pale_emperor/`, `textures/gui/pale_emperor/`, `textures/gui/pathway_icons/pale_emperor.png` | `icons.py` |
| 13 particle pictures, white so any colour tints them: a ghost hand, a frost star, an ice shard, three grave glyphs, a bone, two flame frames, the Door's mark, a feather, a tally | `textures/particle/fx/pale_emperor/` | `particles.py` |
| 81 sounds, one or more for every ability and passive, with subtitles | `sounds/pale_emperor/`, `sounds.json` (`pale_emperor.*`), `lang/en_us.json`, registered in `ModSounds.PALE_EMPEROR` | `sounds.py` (it borrows the building blocks of `../star_dragon/sounds.py`) |

`tools/model_gen/hanged_man/render.py` draws any of the models without the game.

Things to know when the abilities are written:
- The worn looks (the frost spirit and shell, the Pale Girl, the spirit body, the zombie guise, the Feathered Serpent, the Death Knight, the Styx Servant) are worn with `modelOnTurning`; the wearer's own body is not hidden under them.
- The Door, the lake, the swamp, the Styx pools, the pale fire, Absolute Death, the Nation, the Pale World and the Endpoint are not stuck to anyone: end them at the spot they were shown, with the same tag.
- The Feathered Serpent is 3 blocks tall at scale 1; `featheredSerpent` sizes it by the wearer's height (a player is 1.8), so it grows with `GiantForm`.
- The ground pictures lie 1 block wide at scale 1; the looks scale them to the radius they are given.
- Nothing is put right in front of the caster's own eyes: the Door's mark on the brow (Internal Underworld) is worn on the head with `modelOnHead`, so the caster does not see it in first person, and Soul Control's great hand reaches down over the target, not over the Emperor.
- Checked in game (flat creative world, a husk with NoAI as the target) for every display in `/paleemperorfx`. Summon test mobs on the surface: `/summon husk ^ ^ ^5` while looking down puts it inside the ground, and everything shown on it sinks with it.
