# Sealed artifacts

This is the shared guide for sealed artifacts and dangerous mystical items adapted from *Lord of the
Mysteries* and *Circle of Inevitability*. Simple artifacts belong here; give an artifact its own guide
only when its mechanics are large enough to need one. Exact combat values and containment rules below
are game adaptations rather than claims about the novels' numerical rules.

## Obtaining and using artifacts

Open the **Sealed Artifacts** creative tab or use `/give` with an item's id. Artifacts currently have
no crafting recipes or Curios requirement. The only survival source is for the **Uniquenesses** (The Red Priest, The
Black Emperor, The Unlit Road, The Unbroken Circle, The Justiciar): a Beyonder mob of the matching Pathway (Red Priest, Black
Emperor, Darkness, Eternal Aeon, Justiciar) killed by a player drops it beside its characteristic, always at
Sequence 0 and 25% of the time at Sequence 1. Only bosses reach those Sequences (docs/BEYONDER_MOBS.md); the odds and
the Pathway-to-Uniqueness list are in `blasphemy_slate/beyonder_mobs/BeyonderMobRules.java` (`UNIQUENESSES`). They work with any pathway, including
players without a pathway. Right-click in either hand to activate. Tooltips explain powers and risks.
They stack to one and resist fire as dropped items; they can still be lost to other normal item hazards.

The server decides every activation. Ability locks and roots blocking abilities or item use prevent
activation. Rejected uses do not consume cooldown or apply activation costs. Cooldowns belong to the
bearer and artifact type: extra copies, switching hands or replacing the stack do not bypass them.
Cooldown deadlines and drawback state are saved in Forge's persisted player data, including across
death and reconnects. Each new bearer has their own state. Ordinary pathway cooldown modifiers and
copied spells do not shorten, bypass or reset artifact cooldowns.

## Sun Brooch

**Item id:** `circle_of_inevitability:sun_brooch`

```text
/give @s circle_of_inevitability:sun_brooch
```

A gold Sun-pathway brooch inspired by Klein's mystical item in LOTM: purification powers accompanied
by oppressive heat. It has no Church serial number here; **3-078 is the Mutated Sun Sacred Emblem,
not this brooch**. This implementation selects a compact set of powers rather than reproducing every
spell the novel's brooch can provide.

| Action or condition | Game behavior |
| --- | --- |
| Right-click | A bright purification pulse reaches bodies within 6 blocks, requiring line of sight. |
| Valid targets | Undead and monsters recognized by `Spells.isEvil`, plus future registered evil types. |
| Damage | 16 base damage to undead, 8 to other valid targets, before normal defenses. |
| Reveal | Affected enemies glow for 5 seconds. |
| Self purification | Removes vanilla Poison and Wither; gives 10 seconds of Night Vision. |
| Cooldown | 8 seconds, including when there is nothing nearby to damage. |
| Carrying | Builds 1 heat per second in inventory, either hand or equipment. |
| Activation | Adds 20 heat, capped at 100. |
| Heat at 60 or higher | Weakness I, plus 0.4 food exhaustion per second while still carrying it. |
| Heat at 100 | Also Slowness I while carrying it. |
| Water/rain while carrying | Reduces heat by 5 per second instead of increasing it. |
| No longer carrying | Lingering heat falls by 2 per second. Store it in a chest, ender chest or other external storage. |
| Creative/spectator | Heat is cleared; creative activation has no heat cost. |

The pulse excludes the bearer, teammates, owned companions and other allies recognized by `Spells`.
Neutral animals and ordinary players are not targets. It does not break blocks or start fires.
Its 8/16 damage is a spell strike, so ability-hit rules and ordinary defenses still apply. Cleansing
Poison/Wither does not remove artifact heat, weakness or slowness. Purification remains usable when hot;
manage the accumulated heat rather than expecting the artifact to lock itself.

Heat is shared across copies on one player and ticks only once per second, even when duplicates are
held in both hands. The heat meter appears above the hotbar while held; a chat warning appears when
crossing 60. Putting it away stops renewing the adverse potion effects, which expire within 2 seconds,
while heat itself cools gradually. Retaking it before cooling can immediately renew those effects.
Disconnected/dead players do not receive carrying ticks. Inventory items inside another container
item are not recursively inspected; containment there suppresses carrying heat in this adaptation.

At 0 heat, dry carrying alone reaches 60 in about one minute. Three activations can reach that threshold
sooner. Water cools a fully heated bearer below 60 in nine seconds, provided they do not activate it
again. Normal food/exhaustion rules and peaceful difficulty can affect the hunger consequence.

## Creeping Hunger

**Item ids:** `circle_of_inevitability:creeping_hunger_1` through `creeping_hunger_5` (one item per tier)

```text
/give @s circle_of_inevitability:creeping_hunger_1
```

A living glove inspired by LOTM's Creeping Hunger: it devours the Beyonders its bearer kills and lends
their powers to anyone, with no pathway, Sequence or spirituality needed. The price is its hunger.

| Action | Game behavior |
| --- | --- |
| Kill a Beyonder while carrying it | Tiers I-II devour one of the victim's abilities at random. Tiers III-V open a scrollable list of the victim's abilities to choose from: one at tier III, up to two at tier IV, up to three at tier V (tick them, then **Devour**). Abilities that cannot fit are greyed out; when the glove is full, a list per extra pick asks which stored ability it replaces. Esc takes nothing. |
| Right-click | Casts the selected stored ability for free. Cooldown follows the ability's Sequence and shrinks with tier (Sequence 9 .. Sequence 0): tier I 2 .. 20 s, II 1.55 .. 15.65 s, III 1.15 .. 11.25 s, IV 0.7 .. 6.9 s; tier V 0.25 s for Sequence 5-9, 0.5 s for 3-4, 1.5 s for 1-2 and 2.5 s for Sequence 0. A cast that finds nothing to act on costs nothing. |
| Sneak + right-click | A scrollable list of the stored abilities: click one to select it. Empty slots show which Sequences they still accept. **Discard...** opens a list where you tick any number to free. |

Abilities are saved on the glove itself, so they stay with it when it is dropped, traded or stored. Only
abilities that can be copied (the same ones Door and the Codex can learn) are taken.

| Tier | Slots | Downsides (each tier adds one; all grow stronger) |
| --- | --- | --- |
| I | 5, Sequence 5 or weaker | Daily kill or die; corruption (1 per 60 s carried, up to 40) |
| II | 7: one up to Sequence 4, six up to 5 | + hostile mobs within 8 blocks hunt you; corruption 1 per 45 s, up to 55 |
| III | 9: two up to Sequence 2, one up to 4, six up to 5 | + blood thirst; you choose what it devours; mobs within 12; corruption up to 70 |
| IV | 9: three up to Sequence 1, six up to 5 | + disorientation fits (about every 90 s); neutral mobs hunt you too, within 16; corruption up to 80 |
| V | 11, any Sequence | Everything at full strength: fits about every 45 s and darken the world, mobs within 24, corruption up to 90 |

Each tier's slots accept everything the tier below can hold.

**Daily kill or die.** The glove must be fed: kill any mob at least once per in-game day (24000 ticks)
of carrying it, or it kills you (`death.attack.circle_of_inevitability.creeping_hunger`). Warnings appear
at 50%, 75% and 90% with a timer by the hotbar, and from 75% you starve (Hunger I; Hunger III from tier
III). The clock only runs while it is carried: sealing it in a chest pauses it. Death resets it.

**Corruption.** It adds to the soul's corruption (the red tint; harmful from 66) while carried and with
every cast (1 per tier per cast), but never past the tier's cap. Only its own share is tracked: any
cleanse (cleansing abilities, a milk bucket) removes it, putting the glove away drains 2 a second, and
the soul's natural decay removes it over time too.

**Mob aggro.** From tier II, every two seconds nearby hostile mobs target you; from tier IV neutral
mobs (wolves, golems, bees...) join them. Your own pets, team and friends are spared.

**Blood thirst.** From tier III, casting a stored ability makes you thirst: drink a **Mob Blood Vial**
before that in-game day ends (at least 2 minutes). Collect one by killing a mob with an empty glass
bottle in your off hand, then right-click it; vials are only drunk while you thirst. Past the deadline
you are parched, carried or not: Hunger, Weakness and damage every 3 seconds, and the glove refuses to
cast until you drink.

**Disorientation.** From tier IV, carrying it sometimes brings a fit: veins cover the screen, Nausea and
Slowness, a stumble, and at tier V Darkness.

Creative and spectator players are spared every downside. All numbers are in `item/artifacts/CreepingHunger.java`.
In the hand it is a 3D clawed glove with a fanged mouth on the palm; higher tiers grow more eyes and bone
spikes. The models and their textures are generated by `python tools/model_gen/creeping_hunger/generate.py`.
The flat icons (used as the model's particle texture) and the screen overlay come from
`python tools/item_art/creeping_hunger.py`. Tests: `./gradlew runGameTestServer -PcreepingHungerTests`.

## The Monocle

**Item id:** `circle_of_inevitability:monocle`

```text
/give @s circle_of_inevitability:monocle
```

A gold monocle worn in the **helmet slot** (right-click it in hand to put it on, or place it in the head slot).
Through it you see more the longer you wear it, and you are slowly replaced by whatever looks back. Its powers
grow with time worn; so does the price.

| Time worn | Power |
| --- | --- |
| From the start: **Spirit Vision** | Night Vision; living things within 20 blocks glow; whatever you look at (up to 40 blocks, through walls) is read on the action bar: health, whether it is hunting you or is a friend, its Pathway and Sequence, and whether its strings are held. **Gaze** (key, default **B**; with a forged spirit weapon in hand B is that weapon's move) reads a target within 24 blocks in full in chat, including its abilities, and makes it glow for 30 s. 3 s cooldown. |
| 2.5 minutes: **Mystery Prying** | Ores within 7 blocks shimmer purple, for the wearer only. **Foresight**: a hit of a third of your max health or more is seen coming and never lands, once a minute. |
| 5 minutes: **Spirit Body Threads** | Gaze on a mob (not a friend, at most 100 max health) pulls its threads: it becomes your marionette for 60 s (status/Marionette, up to its usual cap). 30 s cooldown. Sneak + Gaze still reads instead. A marionette control bar now hangs above *your* head. |

**Losing yourself.** "Lost" time rises by one second for every second the Monocle is worn and falls by one second
for every second it is not (carried in the inventory or stored, it does nothing). Each Gaze adds 3 s and each pull of
threads 15 s. A "Worn" counter left of the hotbar shows the seconds worn out of 600 (and counts
back down while it is off). From 1 minute your body starts acting on its own: the chance each second grows from 1 in 60 to 1 in 3
at the end. What it does gets worse as you go:

| Lost | Acts that can happen |
| --- | --- |
| 1 min+ | glance somewhere else, twitch an arm, mutter (only you hear it) |
| 2.5 min+ | + a stumbling step, a jump, switching the held hotbar slot |
| 5 min+ | + staring straight up, wandering off, dropping what you hold, laughing (players within 16 blocks see it) |
| 7.5 min+ | + striking whatever is nearest within 3.5 blocks, friend or foe |

Warnings and a "Yourself" timer appear at 50%, 75% and 90%. At **10 minutes** the Monocle kills its wearer
(`death.attack.circle_of_inevitability.monocle`); death resets the clock. Creative and spectator wearers still
progress (to try the powers) but never act on their own or die of it.

All numbers are constants in `item/artifacts/MonocleItem.java`. The worn model is `client/armor/MonocleModel`;
its texture, the 3D item model and the equipment asset come from `python tools/model_gen/monocle/generate.py`.
Tests: `./gradlew runGameTestServer -PmonocleTests`.

## The Red Priest (Uniqueness)

**Item id:** `circle_of_inevitability:red_priest_uniqueness`

```text
/give @s circle_of_inevitability:red_priest_uniqueness
```

The Uniqueness of the Red Priest Pathway, a "tier 6" sealed artifact: a crimson and gold war spear (12 attack
damage, +1.5 reach, held and stabbed like a vanilla spear). Carried, it lends **every Red Priest ability** plus ten of
its own, cast every **0.2 s** for no spirituality. Use casts the selected ability; **sneak + use** opens the picker,
which lists Sequence 0 first, shows your corruption and locks what your level cannot reach yet. While you carry it you take **90% less damage**,
deal **double damage**, and every kill **heals you by the victim's maximum health**. **Held in either hand** it also
gives **+32 armour and +24 armour toughness** (once, however many you hold; gone as soon as it leaves your hands).

Its tooltip follows the newer style: the lore, tier and how to use it always; hold **Shift** for its powers, **Alt**
for its price (each line scrambled until you have paid it, marked with the level it starts at), **Ctrl** for the
meter, the gates and the numbers.

| Own ability | Sequence | Cooldown | Effect |
| --- | --- | --- | --- |
| Crimson Dominion | 0 | 20 s | The sky bleeds; 24 burning spears (30 damage) rain around you, then 4 loyal soldiers (two Centurions, two Warlords) rise and fight for you for 45 s. |
| Spear of Judgement | 0 | 12 s | A giant burning spear thrown through everything in a line (48 blocks, 60 damage, sets ablaze), bursting at the end (30 damage within 5 blocks). |
| Endless War | 0 | 60 s | For 30 s: Strength II and Speed II, and everyone you kill rises again as your loyal shadow soldier for 60 s (rank by its max health, up to 8). |
| Conquest | 1 | 5 s | Everything hostile in sight (20 blocks) or within 5 kneels: a quarter of its max health (8% for bosses), Slowness and Weakness. Mobs left under 30% serve you for 30 s. |
| Banner of Conquest | 1 | 25 s | A war banner where you stand for 20 s: within 12 blocks you and your allies get Strength II, Speed and Resistance; enemies get Weakness II, Slowness and Glowing. |
| Subjugation | 1 | 8 s | The enemy you look at (24 blocks) loses 40% of its max health (12% for bosses) and is pinned; a mob left under half serves you for 60 s (up to 3). |
| Storm of War | 2 | 3 s | A storm where you look (40 blocks): 8 lightning strikes of 16 damage that ignite, then a gale (8 damage and a push). |
| Hailstorm | 2 | 4 s | Ice falls over where you look (40 blocks, radius 8) for 4 s: 3 damage every quarter second, Slowness III and freezing. |
| War Cyclone | 2 | 6 s | A whirlwind where you look (32 blocks) drags enemies within 9 blocks in for 5 s, grinding those at its heart, then flings them (10 damage). |
| Iron Blood | 4 | 8 s | Heal a third of your health and put out fire. Works even when nothing else heals you. |

**Corruption** (0 to 100, shown left of the hotbar) grows by 1 every 8 s carried and a little per cast
(0.05 for Sequence 5-9 abilities up to 0.5 for Sequence 0). Put away, it fades by 0.5 a second, unless it has
reached Extreme: from then the spear is **bound** (it cannot be dropped, stored or thrown; if lost it returns
to you, and stale copies crumble).

| Level | From | Abilities | Downsides (each adds to the ones above) |
| --- | --- | --- | --- |
| Low | 0 | Sequence 3-9 | Shadow soldiers rise and hunt you (Levies; 1 every 60 s, at most 2). Neutral mobs and golems within 12 blocks attack you. You cannot sleep. Each cast costs a little blood (0.25 to 3 HP by Sequence). Your blood sometimes ignites; water burns. |
| Medium | 25 | | You glow, and monsters within 24 blocks hunt you. Whispers of war: drums, clashes, horns, red flashes and phantom soldiers that vanish when struck. Legionaries join the waves. |
| High | 50 | Sequence 1-2 | The storm follows you. Other healing is halved. Villagers will not trade. Centurions. |
| Extreme | 75 | Sequence 0 | Bound for good. Lightning finds you; the ground ignites; your pets turn on you; only kills and abilities heal you. **You lose yourself**: acts on their own and swallowed inputs (10% to 30%). Warlords; up to 8 soldiers. |
| 100 | 100 | | **Final conquest**: a 3 minute clock (each kill buys 10 s). At zero it kills you, takes the spear, and a Usurper bearing your name rises carrying it for 10 minutes. Kill it to get the spear back. |

Death resets the corruption. Creative and spectator players gain corruption but suffer none of the downsides.
Timings: about 10 minutes carried reaches Extreme, and about 13 minutes reaches 100.

All numbers are in `item/artifacts/RedPriest.java`; the four abilities are in
`blasphemy_slate/beyonder_characteristics/red_priest/RedPriestPathwayHigher.java`. The spear model and textures come from
`python tools/model_gen/red_priest/spear.py`, the soldier rig and skins from `shadow_soldier.py`, and the HUD icon,
war flash and ability icons from `gui.py`. Tests: `./gradlew runGameTestServer -PredPriestTests`.

## The Black Emperor (Uniqueness)

**Item id:** `circle_of_inevitability:black_emperor_uniqueness`

```text
/give @s circle_of_inevitability:black_emperor_uniqueness
```

The Uniqueness of the Black Emperor, dropped by the bosses of the Black Emperor Pathway (the Duke Of Entropy's until 2026-12-29): a crown of black iron and gold with uneven spikes
and a pair of tipped scales hanging from its front spire. **Wear it** (it goes in the helmet slot; carried anywhere
on you it works too). It lends **every ability of the new [Black Emperor](pathways/black_emperor/BLACK_EMPEROR.md)** (`BlackEmperor.LENT`), mausoleums and
Mythical Forms too. Those that ask which (Define, Demarcate, Distort the World...) have a second row "(choose)". Abilities are cast every **0.2 s** for no
spirituality. The **Uniqueness key (default R)** casts the selected ability from the worn crown; **sneak + R** opens
the list (Sequence 0 first, locked rows greyed out). Right-click with it in hand works too. **Anywhere on you** (worn,
in a hand or in the inventory) it gives **+16 armour and +12 armour toughness**, once however many you carry. Its
tooltip is in the same newer style as the Red Priest's (Shift powers, Alt price, Ctrl details).

Its powers beyond the abilities:

| Power | Effect |
| --- | --- |
| Disordered Scales | Your blows are multiplied by a roll from x0.5 to x3 (about x2.1 on average). Hits on you are cut to 5-40% (about 17%). |
| Everyone Has A Price | Right-click a mob with emeralds, gold or diamonds in hand to buy it: a coin per 8 max health, and it serves you for 2 minutes (up to 3). A boss (over 150 health) takes 24 coins to leave you alone for 6 s. |
| The Loophole | Once every 2 minutes a killing blow leaves you at 1 health, and Compromises whoever dealt it. |
| Distorted Contracts | A projectile about to hit you turns back on its sender and is yours (once a second). Others' tamed pets and summoned vexes within 12 blocks defect to you (one every 5 s). |
| Hierarchy | Mobs with less max health than you cannot target you unless you struck them in the last 10 s. |
| Their Order | Your borders, laws and definitions last twice as long, your mausoleums grow twice as fast, and you weigh one more. Mausoleums and the resurrection from them work for the wearer even without the Pathway. |
| Kills | Each kill heals half the victim's max health. |
| **Abolish a Rule** (Sequence 1, Corruption) | Opens a list of the rules of the world, each twice: abolished **for you** and yours, or **against them** (your enemies), for 30 s within 12 blocks of you (it follows you). Gravity: no fall damage / they float up helplessly. Knockback: nothing knocks you back / they are thrown 3x as far. Fire: fire cannot hurt you / they burn and nothing puts it out. Healing: your wounds close by themselves / they cannot heal. Projectiles: shots pass through you / their shots end as they are fired. Effects: harmful effects fall away / their helpful ones do. 40 s cooldown. |
| **Write the Law** (Sequence 0, Anarchy) | Opens a list of laws; pick up to 2 and they hold over the ground 16 blocks round you for 45 s, with four black tablets at the edge. No Passage (flying, elytra, teleports), No Ranged Attacks, No Healing, No Running, No Fleeing (dragged back in), No Raised Hand (blows at you or your allies do not land), No Abilities, No Hiding, No Resurrection. Each time an enemy breaks one, the gavel falls on it for 6 damage (3 more each time, up to 18) and it is Compromised for 5 s. You and yours are above the law. 60 s cooldown. |
| Imperial Tax | Hostile mobs you kill drop a coin for every 10 of their max health (up to 27). Cows and villagers pay nothing. |
| A Loophole in Their Armor | Every 5th blow you land with your own hand (not abilities or shots) ignores armor. |
| Kneel | Villagers and illagers within 8 blocks kneel for 4 s (once a minute each). Illagers will not target you unless you struck them in the last 10 s. Stops at Anarchy. |
| **The Loyal Court** (Sequence 4, Order) | Pay the Fallen Court to fight for you for 60 s: 2 Barbarians at Order (4 coins); Barbarian + Lawyer at Loophole (5); + Briber at Corruption (9); + Earl at Anarchy (17). They fight whoever you fight or what hurts you, follow you otherwise, and your abilities pass them by. Casting again sends the last ones away. 90 s cooldown. |
| **Usurp** (Sequence 3, Order) | Take what the enemy you look at has (16 blocks): its helpful effects, and half its armor and attack (up to 10 armor, 8 attack) yours for 20 s while it goes without. 45 s cooldown. |
| **Bribe Death** (Sequence 2, Corruption) | Pay a mob's life in coins (one per 4 health it has left, a boss over 150 max health 5x as much) and it dies. Short of money: nothing happens and nothing is paid. A player's life is not for sale: they lose half their max health instead. 30 s cooldown. |
| **Annulment** (Sequence 1, Corruption) | Your health, absorption, hunger, effects, fire and air go back to how they were 5 s ago (the crown remembers while worn). 90 s cooldown. |
| **Redefine** (Sequence 1, Corruption) | The enemy you look at (16 blocks) drops what it holds, and for 10 s cannot pick anything up or use abilities (on a player: no ability keys). 40 s cooldown. |
| **Pour Out Disorder** (Sequence 0, Anarchy) | Everyone hostile within 8 blocks takes a quarter of your Disorder as damage (rolled by the Disordered Scales) and is Disordered for 5 s; your Disorder falls by half. The crown stays bound. 60 s cooldown. |

Money ("coins"): an emerald, gold ingot or raw gold is 1, a diamond 3, a block 9 (a diamond block 27).

**Disorder** (0 to 100, left of the hotbar) grows by 1 every 8 s worn and a little per cast (0.05 for Sequence 5-9 up to
0.5 for Sequence 0). Taken off, it fades by 0.5 a second, unless it reached Anarchy: then the crown is **bound**.

| Level | From | Abilities | Downsides (each adds to the ones above) |
| --- | --- | --- | --- |
| Order | 0 | Sequence 3-9 | **Everything has a price**: each cast takes money (0.1 coin for Sequence 5-9 to 1 for Sequence 0), or 1.5 health a coin you lack. **Avarice**: you are dragged toward money on the ground and cannot throw money away. **Lawless**: iron golems attack you, villagers flee. **The Fallen Court**: a Fallen Barbarian rises every 90 s and demands 2 coins within 30 s; pay it (right-click it with money) and it bows and leaves, refuse or strike it and it turns on you. **Entropy**: good effects last 75% as long; your mausoleums grow slower. **Disorder of the mind**: your hotbar slot jumps, voices offer deals. **The law catches up**: every 60 s a gavel falls on you for 3 damage nothing softens. **Distorted intent**: 5% of casts come out as a different ability. |
| Loophole | 25 | | **Loopholes**: 15% of hits ignore the crown's protection. Inventory stacks swap places. Lawyers join the Court (3 coins; their blows Compromise and weaken you). The gavel every 45 s for 5. 10% distorted. |
| Corruption | 50 | Sequence 1-2 | 25% of hits pierce; **totems fail half the time**. Plain food feeds half (golden food and cake still fill you). No villager trades. Crops wither and stone crumbles within 6 blocks (only with mobGriefing, never in spawn protection). Bribers join (4 coins; each blow steals a stack, killing them gives it back). The gavel every 30 s for 8. 15% distorted. |
| Anarchy | 75 | Sequence 0 | Bound for good. 35% pierce; **rising from a mausoleum fails half the time**. Half of the distorted casts (25%) **turn on you** (4 to 10 damage). An illager patrol hunts you every 3 minutes. Now and then you are **abolished**: out of the world for 3 s, back somewhere near. **You lose yourself** (acts on their own and swallowed inputs). Earls join (8 coins; they slow you and make everyone near kneel). The gavel every 20 s for 12. |
| 100 | 100 | | **The Emperor's Mausoleum**: a 3 minute clock (each kill buys 10 s). At zero a black mausoleum rises over you and you die. Your corpse climbs out as **the Fallen Emperor** (320 health), carrying the crown for 10 minutes. Kill it to get the crown back. |

Death resets the disorder. Creative and spectator players gain disorder but suffer none of the downsides.

All numbers are in `item/artifacts/BlackEmperor.java` (Abolish a Rule and Write the Law in `BlackEmperorPowers.java`,
the other cast powers, its edicts, in `BlackEmperorEdicts.java`, every look and sound in `BlackEmperorFx.java`). The
edict icons come from `python tools/model_gen/black_emperor/edicts.py`; a new edict is a `UniquePower` added to
`BlackEmperorEdicts` and `.power(...)` in `BlackEmperor`, plus its icon there. The rule, law and tablet pictures and their list icons come from
`python tools/model_gen/black_emperor/laws.py`. The crown (item and worn model, atlas, HUD sigil) comes from
`python tools/model_gen/black_emperor/crown.py`, the Fallen Court rig and skins from `fallen_court.py`.
Tests: `./gradlew runGameTestServer -PblackEmperorTests`.

## The Unlit Road (Uniqueness)

**Item id:** `circle_of_inevitability:unlit_road_uniqueness`

```text
/give @s circle_of_inevitability:unlit_road_uniqueness
```

The Uniqueness of the Darkness Pathway: a pair of night-black boots with violet cuffs frayed into shadow, a silver
crescent on the outer side and a closed silver eye on each shin. **It lends no abilities and casts nothing**: worn, it
simply is the night. Its armour alone is insane: **20 armour, 20 toughness, 60% knockback resistance**, and always
25% less damage taken, x1.25 damage dealt and a tenth of each kill's maximum health back.

- **Its powers work only while it is worn** (boots slot). Carried anywhere else, every downside still reaches you at
  **40%** (rarer, weaker; some, like losing your pets, need it worn).
- **Two modes. Hold it in hand and right-click** to switch (3 s apart; sneak + right-click goes the other way). It
  starts **Slumbering**; **Active** adds powers and prices and makes the others stronger. Active, it shimmers.
- Whatever grows in the dark is weakest in full light and whole at light 3 or less. **Active, it brings its own night**:
  everything that grows in the dark is whole wherever you stand.
- **The tooltip hides most of itself**: the lore and mode always show; hold **Shift** for its powers, **Alt** for its
  price, **Ctrl** for the details. Each price stays **scrambled** until you have paid it once (kept on the item).
  Only the mode it is in is spelled out; the other is named.

| Power | Slumbering | Active |
| --- | --- | --- |
| Evernight Walks With You | A sphere of night (8 blocks) follows you even at noon. Mobs in it see you only from close by; their shots drift off 40% of the time. | 16 blocks, shots drift 75%, enemies in it are blinded (Darkness) and weakened. |
| All Things Rest | Stand still 2 s in the dark: ordinary mobs within 6 blocks fall asleep where they stand (30 s or until hurt). Bosses and players only grow slow and heavy. | 10 blocks. |
| Eternal Slumber | Each blow adds Drowse; at 5 an ordinary mob falls into a sleep it never wakes from (dies). A boss or a player loses 25% of its health (at most 60) instead. | At 3. |
| Walker of the Night | Sprinting in the dark you become a silent shadow, 50% faster. Night Vision while worn. | 80% faster. |
| Night Strength | In the dark: up to 70% less damage taken and up to x2 damage. | 85% and x3, and always whole. |
| Concealed | An enemy that cannot see you for 5 s forgets you, and cannot think of you again for 10 s unless you hurt it. | |
| It Was Only a Dream | Once every 3 minutes a killing blow was a dream: you wake where you stood 5 s ago, at half health, harmful effects gone. | Every 90 s. |
| The Night Lands With You | No fall damage. A fall of 4+ blocks blinds and slows enemies around you. | ...and hurts them 1.5 a block fallen. |
| Surging Dark | Hold sprint and you go faster and faster (4 s to the top). From a third of the way your feet leave the ground and you fly where you look, 11 to 15 blocks/s, through open air too. You dissolve into darkness as you go, legs first, then arms and body, but the head always stays. What you pass through takes 5 to 10 hearts (each at most every 0.5 s). Let go of sprint and it ebbs back the way it came; let go of forward or hit a wall and it is all gone at once. Walls still stop you. The landing never hurts. | Up to 23 blocks/s and all the way: at the top nothing of you is left to see, only darkness. |
| Night's Tendrils | In light 6 or less, 2 shadow tentacles grow from your back, the Inevitability armor's own tentacles in the same place, and strike the nearest hostile mob within 5 blocks the way the armor's do (a windup, then the blow), once a second for 1.5 hearts. They sink back in brighter light, while you are hidden, while you turn into darkness (surge) and while you fly (creative or elytra). In first person you see each strike as whips of shadow reaching to the mob. A tentacle armor's strikes come first, sharing one cooldown. | 4 tentacles, 2 lashes a second, 7 blocks, 2 hearts. |
| Grasping Dark | Every second, tentacles rise out of dark ground (light 6 or less) under up to 2 hostile mobs within 6 blocks and hold them in place for 2 s. The same mob again after 8 s. | 10 blocks, any ground, and they drag what they seize under the earth and crush it (10 hearts in all, your kill). Again after 12 s. |
| Crawling Dark | In the dark, walk into a wall to climb it (sneak to hold still on it) and sneak under a ceiling to cling to it. No fall damage while the tentacles hold on. | Anywhere (it brings its own night). |
| Veil | Sneak and stand still 2 s in the dark and you vanish: unseen, untouchable and untargetable for 4 s. Your first blow out of it, or any blow in the 3 s after it ends, does x2. 30 s before it hides you again. | For as long as you like: let go of sneak, then sneak still 2 s again to come back. |
| Shroud Another | Sneak + right-click a player, villager or tamed animal with an empty hand: the dark hides it for 18 s. Once every 30 s. | |
| Wrapped in Night | When something hurts you, tentacles wrap round you and take the blow: up to 24 damage (12 hearts) every 10 s, counted from the first blow they take. A timer by the hotbar shows when they are spent. The void and /kill go through. | |
| Shadow Slip | | 30% of melee blows (scaled by the dark) meet only shadow: you stand behind whoever swung. |
| Footprints of Nightmare | | Your path stays black for 10 s; enemies on it are blinded, slowed and wither. |
| The World Sleeps | | Ordinary mobs never notice you on their own; only those you hurt in the last 10 s can hunt you. |
| Dream Harvest | | What dies asleep or of Eternal Slumber gives you 25% of your health and 4 golden hearts. |
| Forgotten Wounds | | 8 s unhurt: every 5 s your harmful effects are forgotten and you heal 2 hearts. |
| Out of the Dark | | Blows at mobs that are not hunting you strike x2. |
| Turned Flesh | | A hostile mob within 16 blocks that you have put to sleep, or drowsed twice, grows tentacles of its own for 6 s and lashes the nearest other hostile mob within 6 blocks every second for 3 hearts. Not bosses. The same mob again 10 s after. |

| Price | Slumbering | Active |
| --- | --- | --- |
| **The Night's Demands** (tasks and backlash) | Every 45-90 s a voice gives an order or a ban with a timer on the action bar: jump 3 times, kneel twice, strike something, use your hand, stand still 4 s; or do not jump / kneel / strike / touch anything / stop moving. Break it: **sleep paralysis**, frozen and blind for 3 s (+1 s per broken one in a row, up to 8), 2 hearts (x the streak, up to 8). | Every 30-60 s, and harder ones join: jump 6 times, strike 5 times, be still 8 s, no jumping for 40 s, keep walking 30 s. |
| Sleepless | No bed takes you. About every 2.5 minutes (twice as often at night) a microsleep blacks out the screen for 1-3 s. | Every 90 s. |
| Light Aversion | Light 13+ drains hunger; after 30 s in it, 1 damage every 6 s, never below 3 hearts. A torch or other light in your hand burns you and slips from it. | Light 10+; after 10 s, 2 damage every 3 s, and it can kill. The sun sets you alight. |
| Evernight Spreads | Every 6 s a light within 8 blocks goes out: torches, lanterns and end rods fall, candles, campfires, furnaces and lamps go dark. Glowstone and the like are left alone. | Every 3 s within 12. |
| Concealed From the World | Traders do not know you (no trades). Worn, every minute a tamed pet nearby may forget you (15%). | 30%, and every nightfall the world forgets your bed (spawn point). |
| Dream Bleed | Now and then you are hit by nothing (the flinch and sound, no wound), and now and then a real wound of up to 1.5 hearts opens silently (never kills). | More often, up to 2.5 hearts. |
| Willful Tentacles | Every 30-60 s a tentacle lashes the nearest living thing within 8 blocks that you can see, friend or foe, villager or pet, for 2 hearts of the boots' own damage. If you were hidden, it gives you away. | Players too. |
| Fed Tentacles | Every lash of your tentacles (yours or willful) feeds on your hunger. Once you are starving, each lash costs you a heart instead. | |
| Hidden From You | Now and then (1 in 40 a second) a hostile mob within 16 blocks, one hunting you first, vanishes from your eyes alone for 3 s. It is still there and can still hit you; everyone else sees it. | 1 in 25 a second. |
| Hidden From Yourself | Every 100-140 s your whole HUD (health, hunger, hotbar and the rest) is gone for 5 s. | 10 s. |
| Found Always | A blow aimed at you while you are hidden (an arrow, a blast, another player) finds you: you are revealed and it lands, you glow for 10 s, the Veil cannot hide you for 10 s, and every hostile mob within 24 blocks turns on you. | |
| The Night Will Not Let Go | | Once awake, it cannot be lulled back to sleep at night. |
| The Debt of Night | | Every kill costs a heart of maximum health for 3 minutes (at most 6). |
| The Hungry Night | | Your hunger never stops draining. |

Creative and spectator players get the powers but none of the prices. Its own damage (paralysis, burns) is never
softened and is not undone by It Was Only a Dream. `/uniqueness mode 0|1` sets the mode of the one you carry.

All numbers are in `item/artifacts/UnlitRoad.java`. The tentacles (growing them on anyone, lashing, rising from the
ground, wrapping round a body) are `item/artifacts/uniqueness/boons/Tentacles.java`, usable by anything. Night's
Tendrils strikes through `TentacleCombat.addRig` (any item can lend the armor's strike loop that way) and draws the
armor's tentacle model from `client/armor/ArmorTentacles.java` on the boots (`client/uniqueness/UnlitRoadBootsModel.java`);
the first-person whips are `client/uniqueness/UnlitRoadTendrilsClient.java`. While the tentacles are out, Willful
Tentacles' lash is drawn by them too. The boots (item and worn model, atlas, the microsleep and
paralysis screens) come from `python tools/model_gen/unlit_road/boots.py`. Tests: `./gradlew runGameTestServer -PunlitRoadTests`.

## The Unbroken Circle (Uniqueness)

**Item id:** `circle_of_inevitability:unbroken_circle_uniqueness`

```text
/give @s circle_of_inevitability:unbroken_circle_uniqueness
```

The Uniqueness of the Eternal Aeon Pathway: the Circle of Inevitability made iron. A dark iron Ring of Fate
hangs level around the waist with twelve crimson hours and three slate stones (Beginning, Process and End); a small
clock wheel with three hands (past, present, future) sits on the upper back; an iron gorget, iron pauldrons and a chain
of fate across the chest. It glides like an elytra, though it has no wings. It turns, and whoever wears it turns
with it: **each phase is one state of the Circle of Inevitability and lends that state's abilities** (see below). Its armour: **20 armour, 16 toughness, 40% knockback resistance**, in every phase. **It glides like an elytra** that
never wears out, in every phase too: both are the item itself, not powers.

- **Wear it** (chest slot). **Its powers work only while it is worn.** Carried anywhere else, every price still reaches
  you at **40%** (rarer, weaker).
- **Three phases that turn by themselves**: **Beginning (90 s)**, then **Process (90 s)**, then **End (60 s)**, then
  Beginning again. One whole turn (4 minutes) is a **circle**. No hand can hurry it: right-click only puts it on. **It turns only while worn**: carried and not worn, the circle stands still in the phase it was in (and its
  prices still reach you at 40%). A counter by the hotbar shows the phase and the seconds left ("(still)" when it
  is not turning). Each new phase rings out, draws a ring of light and the great cycle round you, shows its name and what
  it gives across the screen, and names itself in chat.
- **The tooltip hides most of itself**: the lore and the current phase always show; hold **Shift** for its powers (each
  marked with its phase), **Alt** for its price, **Ctrl** for the details. **Every price line stays scrambled until you
  have paid that price once** (kept on the item).
- **The Beginning is the past, the Process the present, the End the future.** **Every power belongs to exactly one
  phase and works only in it**; no power works in two. **Every price is paid in all three phases.**

### The three states: abilities

The Eternal Aeon's trinity, as the Pathway has it (key 7): the **past is the Sinner**, the **present the Sufferer**, the
**future the Angel of Redemption** (the Circle of Inevitability page of the LotM wiki puts them in that order). Worn,
the **Uniqueness key (default R)** casts the ability picked for the phase the Circle is in; **sneak + R** opens the
list to pick one (the other phases' abilities are greyed out). Each phase keeps its own pick; unpicked, the first one
answers. An ability of another phase never answers, and each has its own cooldown. They are the Pathway's own abilities
at full strength.

| Ability | State (phase) | Cooldown | Effect |
| --- | --- | --- | --- |
| Return to the Past | Sinner (Beginning) | 30 s | Pick a moment 5, 10, 20 or 30 s ago: you are back where you stood then, with the health and spirituality you had. The Circle keeps that minute only while worn. |
| Sins Come Due | Sinner (Beginning) | 20 s | The creature you look at (32 blocks) takes, as true damage, everything it has dealt to others; its sins are then forgotten. Refused (and free) if it has none. |
| False Cause | Sinner (Beginning) | 8 s | Pick a false cause and plant it in the creature you look at: an old wound (30% less max health for 60 s), a sleepless week (Slowness II, Weakness, Mining Fatigue for 20 s), a broken oath (Luck -50, more Misfortune) or a debt (its abilities cost double; a creature cannot cast for 6 s). The River washes the cause away at once. A creature can carry a new one every 30 s. |
| Present State | Sufferer (Process) | always on | You stand only in the present: desire, fear, madness, sleep and silence slide off you. |
| Reenactment | Sufferer (Process) | 10 s | Pick one of the great hurts you lived through (each took at least a tenth of your health; worn, the Circle writes them down): the creature you look at suffers it in full. Each hurt can be given back 3 times. |
| Fixed Fate | Angel of Redemption (End) | 45 s | Pick a current (will live: cannot drop below 1 heart for 2 min; will not escape: no teleports or going 16 blocks away for 60 s; will fall: no healing and +25% damage taken for 30 s; will miss: half its attacks miss for 20 s), then up to three creatures around you, yourself included. Fixing the fate of an angel (Sequence 1 or 0) or a boss lashes back at you. |
| A New Possibility | Angel of Redemption (End) | 40 s | A new tributary of fate for the ally you look at (or you): seals, exile, ability locks, silence, stored damage and a foretold death are broken. If nothing bound them, every foe within 24 blocks is slowed instead. |
| Through the River | Angel of Redemption (End) | 3 min | Dive into the River of Fate and come out in holy light: unharmed (full health, every bad effect gone) or elsewhere (where you look, up to 64 blocks). |
| Redemption Instinct | Angel of Redemption (End) | always on, 5 min | An ally within 24 blocks who would die is redeemed instead, once every 5 minutes. |

Not lent: past selves (Return to the Past), Unburdened (Through the River, which would silence the Circle's own price)
and It Is Inevitable. To give the Sinner the present and the Sufferer the past instead, swap `SINNER_PHASE` and
`SUFFERER_PHASE` in `UnbrokenCircle.java`.

### Powers and price by phase

| Power | When | Effect |
| --- | --- | --- |
| What Was Endures | Beginning (past) | Resistance II and Regeneration II, and every blow that reaches you lands at 60% (the Circle's own damage excepted). |
| The Twelve Hours | Beginning (past) | Twelve golden hours turn round your waist, a clock face anyone can see. Each blow a creature lands on you spends one: it hits at 50% with a chime and the attacker is thrown back. One hour comes back every 4 s; they are all back when the Beginning starts. |
| What Was Undone | Beginning (past) | Every 12 s your health goes back to what it was 4 s before, if it was higher then: the loop's look and sound, and the wounds simply never happened. |
| Pent-up Power | Beginning (past) | What you endure (after the armour and protection) is held inside you, up to 20 hearts. Every 10 s, or at once when it is full, it bursts out: an 8 block shockwave dealing 200% of it (as your blow, so your damage counts) and throwing everything back. It strikes monsters, mobs hunting you and players not allied to you; pets, villagers and peaceful animals are spared. |
| Return to the Beginning | Beginning (past) | When the Beginning starts, the Circle marks where you stand and your health. Once in every circle a killing blow in the Beginning does not kill: you are back at that mark (if you are in the same dimension) with the health you had then (at least 50%), fire and harmful effects gone. It does not save you from the Circle's own damage. |
| Destined Fate | Beginning (past), every 3rd circle | As every 3rd circle begins again, your fate is fixed: full health, fire and every harmful effect gone, 8 hearts of Absorption for 90 s, and for 5 s nothing can hurt you (the Circle's own price still can). |
| The Dance Goes On | Process (present) | Speed II, Haste II and Jump Boost II, and each kill gives back a tenth of its maximum health. |
| Fated Step | Process (present) | 35% of the blows a creature aims at you were seen coming: they miss entirely and a pale afterimage of you stays where they would have landed (at most once every 2 s). |
| Repetition | Process (present) | Every 3rd blow you strike happens again half a second later, at 80% of its strength, with a pale echo of you and the loop's arrows round the one struck (the echo is not counted and never repeats). |
| The Hour Strikes | Process (present) | Every 8th blow you strike by hand strikes the hour: a crimson clock face opens under the one struck and every foe within 4 blocks of it (the one struck too) takes that blow again and is thrown back. The blow before it ticks, so you can time it. |
| Wings of Redemption | Process (present) | No fall can hurt you, and while gliding the wings beat by themselves every 3 s and push you on. |
| Redeem Another | Process (present) | Sneak + right-click a hurt player, villager or tamed animal with an empty main hand: it is healed of up to 10 hearts, and those wounds are written into your ledger (so the End redeems them for you too). You feel 50% of them at once (never below half a heart). Once every 30 s. |
| The Ending Comes | End (future) | Strength II, and every blow you strike lands 30% harder. |
| The Ledger of Sufferings | End (future) | Every wound you take is written down, with who dealt it. When the End begins the ledger is redeemed: you heal 80% of everything written, and everyone who wrote in it (alive, within 48 blocks) takes 150% of what they dealt to you. Then the ledger is clean. The Circle's own damage is never written. |
| The Destined End | End (future) | A blow that leaves a creature at 30% of its maximum health or less ends it. Players and bosses (the Wither, the Ender Dragon) take double damage from that blow instead. |
| The Tolling Bell | End (future) | A crimson bell hangs over you and tolls every 4 s (the first a second into the End): a ring spreads 7 blocks and every foe in it (monsters, mobs hunting you, players not allied to you) takes 3 hearts, Slowness II and Glowing for 3 s. |
| Foreseen | End (future) | Every foe within 16 blocks glows through walls with a crimson mark over it, and your blows land 15% harder on them. |
| Death Foretold | End (future) | Each creature you kill passes its end on: a crimson line of fate leaps to the nearest foe within 8 blocks, which takes 35% of its maximum health (players and bosses at most 6 hearts). If that kills it, the line leaps on, up to 3 times. |
| Fate Fragments | End (future) | Every creature with at least 10 maximum health you kill leaves a fragment of its fate (at most 9): each gives +2 luck and +10% to every blow until the End is over. Leaving the End forgets them. |

The phase effects are refreshed every second and run out a couple of seconds after their phase ends (or after you take
the Circle off).

| Price | When | Effect |
| --- | --- | --- |
| **The Circle's Dance** (tasks and backlash) | Always | The Circle hums a tune and asks a step of you, with a timer on the action bar: every 60-120 s in the Beginning, 45-90 s in the Process, 30-60 s in the End (rarer from the inventory). Steps: leap 4 times (8 s), bow 3 times (6 s), hold still 3 s (10 s), raise your hand twice (8 s); or no leaping for 20 s, keep moving for 15 s, strike nothing for 15 s. From the Process: strike 3 times (10 s), do not bow for 20 s. In the End: leap 7 times (8 s), stand still 6 s (12 s), touch nothing for 30 s. Miss a step and **you relive your last wound** (the last one in the ledger, at least 1 heart), 50% more for each step missed in a row, at most 8 hearts. |
| Made to Endure | Always | Every healing that is not a spell reaches you at 50% only (carried and not worn, the loss is smaller). Grey ash and a line on the action bar tell you so, at most every 20 s. |
| The Echo of Pain | Always | Every 40 s your last wound happens again at 50% (at least half a heart, at most 4 hearts). |
| Time Stutters | Always | Every 30-50 s the Circle turns back too far: you are pulled back to where you stood 3 s ago (only on your feet, in the same world, 1.5 to 12 blocks away; never while gliding, riding or swimming). It hurts nothing. Rarer from the inventory. |
| Déjà Vu | Always | What you finish eating or drinking has a 25% chance to happen twice: a second one is taken from your inventory for nothing, or, if you have none, the first gives you no food at all. |
| The Circle Must Close | Always | Take it off in any phase (or put it away, or drop it) and the circle breaks: 4 hearts of damage nothing softens, the ledger is lost, and the circle starts again from the Beginning. Dying does not count. |
| Every Circle Ends Something | Always | End a life in every circle. If you kill nothing before the End turns back into the Beginning, the circle ends a part of you: 2 hearts, 2 more for each empty circle in a row, at most 8. Nothing softens it. |
| The Past Reclaims | Always | Each time the Circle turns, your good effects that run out are taken back; when the circle begins again, 1 experience level with them. |
| The Contract with the Circle | Always | No bed takes you, except in the first 15 s of a new circle (the Beginning's first 15 s; wider from the inventory). Refused, you are told how many seconds until the circle closes. |
| Sufferings Owed | Always | Take it off with sufferings still unredeemed in the ledger and the ledger closes on you: 20 s later 50% of them comes back as damage nothing softens (at most 10 hearts; it leaves you at least half a heart). Putting it back on does not cancel the debt; only death does. If it is still in your inventory when the debt falls due you pay 40% of it, put away entirely you pay it whole. |

Creative and spectator players get the powers but none of the prices. The Circle's own damage (a relived wound, the
echo, a broken or empty circle, sufferings owed) is never softened and never written in the ledger. Death clears the
Dance's streak and any debt owed.

`/uniqueness mode 0|1|2` sets the phase of the one you carry (0 Beginning, 1 Process, 2 End). It counts as a real turn:
the ledger is redeemed, the Beginning is marked, the fragments are forgotten, and going from 2 to 0
closes a circle. It also changes which state's abilities answer the key.

All numbers are in `item/artifacts/UnbrokenCircle.java`; the powers are in `item/artifacts/uniqueness/boons/` and the
prices in `item/artifacts/uniqueness/drawbacks/`. The look (item and worn model, atlas) comes from
`python tools/model_gen/unbroken_circle/circle.py`. Tests: `./gradlew runGameTestServer -PunbrokenCircleTests`.

## The Justiciar (Uniqueness)

**Item id:** `circle_of_inevitability:justiciar_uniqueness`

```text
/give @s circle_of_inevitability:justiciar_uniqueness
```

The Uniqueness of the Justiciar Pathway: a brass and white-gold longsword whose crossguard is a pair of scales
(15 attack damage, +1 reach). Carried, it lends **every Justiciar ability** plus three of its own, cast every
**0.2 s** for no spirituality (use casts, sneak + use opens the picker). While you carry it you take **85% less
damage**, deal **x1.75 damage**, and every kill heals you by **40% of the victim's maximum health**. **Held in either
hand** it also gives **+28 armour and +20 armour toughness**. Tooltip: **Shift** for its powers, **Alt** for its price,
**Ctrl** for the meter, the gates and the numbers.

Its court keeps one idea: some things are **Charged**. Whoever hurts you, whatever you Summon and every Convict the
Docket names stands Charged for a while (it glows). Everything that is not a monster, not Charged and not hunting you
is **innocent**.

| Own ability | Sequence | Cooldown | Effect |
| --- | --- | --- | --- |
| Final Judgment | 0 | 45 s | Every guilty thing within 32 blocks (monsters, the Charged, whatever hunts you; nearest 12) is struck by the fist of the law for 40 damage that nothing softens. Non-bosses under 30% are executed. |
| Balance the Scales | 2 | 60 s | If the one you look at (24 blocks) has a larger share of its health left than you, you trade shares. A boss or player loses at most 30% of its health this way. |
| Summons | 5 | 8 s | The one you look at (24 blocks) is pulled before you (bosses stay where they are), held still for 1.5 s and Charged for 30 s. |

| Boon | From | Effect |
| --- | --- | --- |
| Charged | Statute | Whoever hurts you glows for 30 s and takes x1.5 damage from you. |
| The Scales Tip | Statute | The more maximum health a foe has than you, the harder you hit it: x(1 + extra / yours x 0.25), up to x2.5. |
| Sentence Carried Out | Statute | A blow that leaves a Charged foe under 20% executes it. Bosses and players take x1.5 instead, once every 10 s. |
| Overruled | Verdict | Once every 20 s, a blow from someone that would take more than 20% of your health does nothing, and they are Halted for 2 s. |
| Jurisdiction | Verdict | No one else can teleport within 24 blocks of you, in or out (pearls, chorus fruit, endermen, shulkers). Commands still work. |

**Law** (0 to 100, shown left of the hotbar) grows by 1 every 8 s carried and a little per cast (0.05 for Sequence
5-9 abilities up to 0.5 for Sequence 0). Put away, it fades by 0.5 a second, unless it has reached Absolute: from then
the sword is **bound**.

| Level | From | Abilities | Downsides (each adds to the ones above) |
| --- | --- | --- | --- |
| Statute | 0 | Sequence 3-9 | **Due process**: you cannot strike the innocent (animals, villagers, players and neutral mobs that did nothing to you) until they are Charged. **Contempt of court**: kill an innocent by any means and a gavel falls on you (4, 8, 12, then 20 damage that nothing softens, with Slowness and Weakness; the count resets after 5 quiet minutes). |
| Verdict | 25 | | **Nothing hidden from the law**: you glow, and invisibility will not take. **The scales must balance**: every 60 s (45 s at Sentence, 30 s at Absolute) you take 4% (6%, 8%) of the damage you dealt since, never more than 40% of your health at once. |
| Sentence | 50 | Sequence 1-2 | **The docket**: every 120 s (90 s at Absolute) a Convict is named within 24 blocks (a monster if there is one). Kill it within 60 s and the Law falls by 2; fail and you take 10 (14) damage, Weakness II for 30 s and +3 Law. |
| Absolute | 75 | Sequence 0 | Bound for good. **You lose yourself**: acts on their own and swallowed inputs (10% to 30%). |
| 100 | 100 | | **The final verdict**: a 3 minute clock (each guilty kill buys 10 s). At zero the fist of the law falls on you. |

Death resets the Law. Creative and spectator players, and whoever wears the Unshadowed Halo Helm, gain Law but suffer
none of the downsides.

### Its two forms: the Sword of Judgment and the Brass Book

The Justiciar has two forms. **Sneak + use** opens its ability list; the **first row** changes it into the other form
(at most once every 3 s). The tooltip shows the form it is in. The Law meter, its levels, the lent Justiciar
abilities, the damage it shields you from, the x1.75 damage, the kill heal and the armour while held are the same in
both forms, and so are the seven downsides above.

- **Sword of Judgment** (the first form): the longsword described above, with Summons, Balance the Scales, Final
  Judgment and the five boons.
- **Brass Book** (the second form, after the **Trunsoest Brass Book**, Sealed Artifact 0-02 of the novel, the book of
  brass pages that the Justiciar Uniqueness turned into): a closed book bound in brass sheets. It has **no blade** (no
  attack damage), but while you carry it open it writes **laws** over the ground round you. The sword's powers and
  boons do not work in this form, and the book's do not work as a sword.

**How the laws work.** You write a law with **Write a Law**. It is announced in chat to every player in reach and
binds **2 s** later. The book reaches **24 / 32 / 40 / 48 blocks** round you and holds **1 / 2 / 3 / 5 laws** at once
(Statute, Verdict, Sentence, Absolute); writing one more strikes out the oldest. A law kept secret is no law: while
you are invisible, nothing is enforced. Laws bind every player who is not your own (not creative or spectator) and
everything guilty (monsters, the Charged, whatever hunts you). Allies and the innocent are not bound. Every breaker
stands **Charged** for 30 s.

| Law | Broken by |
| --- | --- |
| None May Approach the Book | coming within 4 blocks of you |
| None May Take to the Air | staying off the ground for 2 s (flying, gliding, levitating, flying mobs) |
| No Missile May Be Loosed | shooting or throwing anything |
| None May Step Through Space | teleporting from or into reach (pearls, chorus fruit, endermen, abilities; not commands) |
| No Blood Shall Be Spilled | hurting any living thing |
| No Harm Shall Come to the Book | hurting you (always in force while the book is open, from The Most Precious Item) |

Each breach of one law by one offender climbs a ladder, at most once every 2 s; a law forgets an offender after 60 s
of good behaviour. The punishment comes from an invisible enforcer and nothing softens it:

1. **The lash**: 4 damage and a moment's Slowness.
2. **The flogging**: three lashes.
3. **Death by hanging**: hoisted by an invisible rope and held still for 3 s, strangled for 2 every half second.
4. **The death sentence**: an ordinary creature dies. A boss or a player takes 40 damage instead and its ladder starts
   over.

| Brass Book ability | Sequence | Cooldown | Effect |
| --- | --- | --- | --- |
| Write a Law | 7 | 2 s | Opens the list of laws: pick one to write it, or pick a written one to strike it out. |
| Death by Hanging | 2 | 30 s | The one you look at (32 blocks), if it has broken a law, is hanged for 5 s, strangled for 3 every half second; a non-boss under 30% at the end dies. |
| All the Following Rules Are Ineffective | 0 | 60 s | Within 32 blocks every rule but yours is void: enemies lose every effect and are held still for 6 s, their shots fall and their fields end. The book's own laws are wiped too. |

| Brass Book boon | Effect |
| --- | --- |
| Laws in mercury | The laws above, written over the ground round you. |
| The most precious item | One law is always written: No Harm Shall Come to the Book. |

| Brass Book downside | Effect |
| --- | --- |
| The law binds its maker | Your own laws judge you too (fly under None May Take to the Air and you are lashed). Your death sentence is 30 damage. |
| It writes itself | Every 150 s (120, 90, then 60 s by level) the open book writes a law of its own choosing, pushing out your oldest if it is full. |
| No loopholes | Strike out a law within 60 s of writing it and you have broken it yourself. |
| Its condition must not change | Close the book (draw the sword) while laws are written in it and you are lashed 4 for each law. |

The Unshadowed Halo Helm, creative and spectator players hold back the book's downsides like the sword's.

All numbers are in `item/artifacts/Justiciar.java`; the court (Charged, innocence, the Scales' ledger and the
Jurisdiction check) is `item/artifacts/JusticiarCourt.java`, the Brass Book's laws `item/artifacts/JusticiarLaws.java`,
the six abilities `item/artifacts/JusticiarPowers.java`,
and the boons and downsides are in `item/artifacts/uniqueness/boons/` and `drawbacks/`. The look reuses the
Justiciar effects (`JusticiarPathwayFx`); the 3-D sword and book models come from
`tools/model_gen/justiciar/models.py`. Tests: `./gradlew runGameTestServer -PjusticiarTests`.

## The Death Lantern (Uniqueness)

**Item id:** `circle_of_inevitability:death_lantern`

```text
/give @s circle_of_inevitability:death_lantern
```

The Uniqueness of the Death Pathway: a soul lantern of blackened iron with a bone skull in its foot,
bone spikes and white feathers on its roof, burning with Death's pale-white flame. It is a real 3-D model in the hand,
in the inventory and on the ground. It lends **no Pathway abilities**: its Death servant casts them for you. Its one
ability, **Spirit's Favourites** (use), lets you star the ones the servant should prefer (see the servant below). Tooltip: **Shift** for its powers, **Alt** for its price,
**Ctrl** for the meter, the gates and the numbers.

### Awake and sealed

Where you keep it decides how strongly it works (`DeathLantern.state(player)` and `DeathLantern.power(player)`):

| Where | State | Power |
| --- | --- | --- |
| Off hand | **Awake**: the flame burns whole, the model glows | 1.0 |
| Anywhere else on you (main hand, hotbar, inventory, the cursor) | **Sealed**: the model is wrapped in chains with a padlock and a paper seal, the flame shrinks to an ember | 0.5 |
| Not on you | None | 0 |

Sealed **never switches anything off**, it only weakens it. Through `Uniqueness.potency` every number scales by the
power: awake you take **80% less damage**, deal **x1.75 damage** and every kill heals **30% of the victim's maximum
health**; sealed that is 40% less, x1.375 and 15%. Sealed it casts every 0.4 s, its flame deepens half as fast, and
every boon and downside below works at half (the numbers in brackets). Death's servant (built by the servant's own
code) reads the same state and power.

| Boon | From | Effect |
| --- | --- | --- |
| The Seal | Flicker | The awake/sealed switch above, with a message, a sound and soul-fire at the lantern. |
| Death's Servant | Flicker | A servant of Death attends you while you carry the lantern and fights for you (`DeathServant`, `DeathServants`). |
| Pale Light | Flicker | The undead never pick you as a target unless you strike them (they then hold a grudge for 10 s). Sealed, those within 8 blocks still do. |
| Soul Harvest | Flicker | Every kill puts a soul in the lantern (a player or a boss, 5). It holds 24 awake, 12 sealed. |
| Last Light | Flicker | A blow that would kill you is paid with 6 souls (12 sealed): you stand up with 40% of your health (20%) and Resistance V for 2 s. Once every 2 minutes. |
| Spirit Sight | Flicker | Monsters and the undead within 32 blocks (16) glow through walls, the invisible too. |
| Withering Touch | Pale Flame | Your blows give the living Wither II (I) for 3 s and hit the undead 60% (30%) harder. |
| Undying | Ferryman's Light | Under 30% health you get Regeneration II (I) for 6 s and a small heal. Once every 40 s. |

Its meter is the **Flame** (0 to 100), and **its bearer never sees it as a number**. Left of the hotbar there is only
the word "Flame" and the lantern picture, both in the flame's colour; the lantern's own flame and glass take the same
colour, in the hand and in the inventory; reaching a new level only says that the flame shifts colour; the tooltip
and the ability list name no number and no current level. You judge how deep it has gone by the colour, which blends
in 20 steps (one every 5 points):

| Flame | Colour | Level |
| --- | --- | --- |
| 0 | bone white (`#E8F0FF`) | Flicker |
| 25 | pale teal (`#8FE3C8`) | Pale Flame |
| 50 | grave green (`#4FC86A`) | Ferryman's Light |
| 75 | underworld violet (`#8A4CD0`) | Eternal Sleep |
| 100 | near-black violet (`#3A1466`) | (eternal sleep starts) |

It grows by 1 every 8 s carried (awake; half that sealed) and a little per cast (0.05 for Sequence 5-9 abilities up to
0.5 for Sequence 0). Put away, it pales by 0.5 a second, unless it has reached Eternal Sleep: from then the lantern is
**bound**. Operators can still set it with `/uniqueness meter <0-100>`.

| Level | From | Abilities | Downsides (each adds to the ones above) |
| --- | --- | --- | --- |
| Flicker | 0 | Sequence 3-9 | **Cold of the grave**: 3 fewer hearts (1.5 sealed). **The living recoil**: villagers will not trade with you (sealed, half the time). **The flame gutters**: while sealed, every 30 s the flame eats a soul, or 1.5 hearts of you when it holds none. Awake it never starves, so keeping it sealed has its own cost. |
| Pale Flame | 25 | | **Death calls**: all healing on you is 40% weaker (20%). **No waking**: you cannot sleep. |
| Ferryman's Light | 50 | Sequence 1-2 | **The underworld reaches**: every 40 s (25 s at Eternal Sleep) pale hands drag at you: Slowness III for 3 s and 2 hearts (sealed, half as often and 1 heart). |
| Eternal Sleep | 75 | Sequence 0 | Bound for good. **You lose yourself**: acts on their own and swallowed inputs (10% to 30%). |
| 100 | 100 | | **Eternal sleep**: once the flame burns as deep as it can, a 3 minute clock (each kill buys 10 s). At zero you fall asleep beside the lantern and do not wake. |

Death resets the flame. Creative and spectator players, and whoever wears the Unshadowed Halo Helm,
feed the flame but suffer none of the downsides.

Model: `tools/model_gen/death_lantern/models.py` writes `models/item/death_lantern.json` (awake) and
`models/item/death_lantern_sealed.json`; `items/death_lantern.json` picks the sealed one while custom_model_data flag 0
is on and tints the flame and glass (tintindex 0) with custom_model_data colour 0. `DeathLantern.appearance` sets both
from the Seal boon every second, only when they change. Game tests: `./gradlew runGameTestServer -PdeathLanternTests`.

How the servant casts: every 0.25 s it may cast, at least 1 s apart (sealed 1.75 s), and every ability waits 70% of its
listed cooldown. Besides the Death Pathway's abilities it knows the **Ferry Man's** (the old Death Pathway's mob kit:
Underworld Chain, Door of the Dead, Bone Serpent, Spear Skull, Bone Spikes, Wings of Death, Wraiths;
`ServantAbilitiesFerryMan`). **Spirit's Favourites** (the lantern's only ability: right-click it) opens a list of all
its abilities, with the Death wheel's icons: click one to star or unstar it. Each cast it listens 45% of the time
(30% sealed), **up to 45% more the deeper the Flame** (90% / 75% at 100), and casts one of your starred abilities that
is ready; otherwise it picks for itself. Among your favourites **deeper Sequences come less often**: weight
1 / (1 + 0.25 x (9 - Sequence)), so a Sequence 9 favourite comes about 3 times as often as a Sequence 0 one. The list
shows each starred ability's share of casts. Favourites skip its own "does this fit the moment" check but not the
ability's own. **Corruption strengthens it**: at 100 Flame +75% damage, health and armour, and 40% shorter gaps and
cooldowns (growing evenly from 0). Each cast costs you 0.5 exhaustion (an ultimate 4 and a tenth of your life). Every
number is at the top of `DeathServant` and `ServantFavourites`.

The servant's look: a floating, hooded skull in Death's colours (bone, a pale-white flame with a green rim, the Death
Pathway's green). Its robe is open over a ribcage with the flame burning inside; it has a high collar, bone spikes and
white feathers on its shoulders (the lantern's roof), a short tattered cape, a chain belt with a skull buckle, a little
copy of the lantern at its hip, bone arms in bell sleeves, a scythe with a curved, glowing-edged blade in one hand and
an open claw for the other, and a skirt torn into seven strips over a wisp of flame. Awake, three souls circle it.
Sealed, it is greyed and wrapped like the sealed lantern: two chains, a padlock on its chest and a paper seal over its
face. The rig and textures come from `tools/model_gen/death_servant/servant.py`; `tools/model_gen/death_servant/preview.py`
draws it with its real textures (`--pose idle|cast|reap|guard`, `--sealed`) without starting the game.
`DeathServantModel` animates it (the jaw, the trailing cloth, the circling souls, the seal shown only while sealed).
Game tests: `./gradlew runGameTestServer -PdeathServantTests`.

## The Key With No Door (Uniqueness)

**Item id:** `circle_of_inevitability:door_uniqueness`

```text
/give @s circle_of_inevitability:door_uniqueness
```

The Uniqueness of the Door Pathway (`DoorPathway.PATHWAY`; the old Door is Planeswalker now): a key of black iron, silver and
starlight. Its bow is an octagonal silver ring round an eight-pointed iron star, with a raised keyhole plate full of
night sky in the middle and starlight gems on the ring; a faceted collar with a burning band, an octagonal shaft with a
starlit silver band and a star finial; its bit is a tiny gold door under a pointed pediment, standing ajar with
starlight in the gap, and three stepped wards under it. It is a real 3-D model in the hand, in the inventory (filling
the slot corner to corner) and on the ground, held upright like the Justiciar's sword. Beyonder mobs of the Door Pathway can drop it (`BeyonderMobRules`).

It works from **anywhere on you** (a hand, the hotbar, the inventory, even the cursor): **R** (the Uniqueness key, as
for the Unbroken Circle) casts what is picked, **sneak + R** opens its list to pick; right-click in the hand works too.
Tooltip: **Shift** for its powers, **Alt** for its price, **Ctrl** for the details.

| In its list | Sequence | Cooldown | What it does |
| --- | --- | --- | --- |
| Open a Door | 5 | 1 to 10 s, by distance | A door of starlight onto wherever you want to go (`DoorTeleport`); see below. |
| Spirit World | 4 | 1 s | You step into the spirit world (`DoorHidden`); see below. Cast it again and you come out where you walked to. In it you can still Open a Door, and nobody sees the Doors; seen abilities wait until you step out. |
| Every ability you have seen | its own | none (below) | One row for each ability you have seen cast (`DoorSeen`), strongest Sequence first, cast whole, free, at the Sequence you saw it cast at. |

**Open a Door** (`DoorTeleport`) goes by where you look. Aim at a spot (up to 640 blocks, in loaded world; at open sky,
the ground under the far point) and you step out of a Door there. Aim at a creature within 96 blocks and you come out
behind it. Aim within 5 degrees of a place you marked, at any distance, and you go there (a gold star shows while you
aim at one). Look straight up for the Door list: Back (where you last left through a Door), your marked places in
every dimension, your bed, world spawn, where you last died and every other player, plus Mark this place, Mark where
you look and Go to coordinates (`x y z`, `x z` for the ground there, `~` for your own, a dimension name, or a place's
or person's name). Every landing is checked (room to stand, no lava, fire, magma, cactus, powder snow or void below),
allies touching you come along, there is no fall damage for 3 s, and a Teleport root stops it. Each Door goes through
Lost Coordinates. The Door then rests 1 s plus a tick per 16 blocks travelled, at most 10 s (10 s into another
dimension); that rest is its only wait.

**Seeing** (`DoorSeen`): any ability that goes off near you, a player's or a Beyonder mob's, of any Pathway, is
learned if you carry the key and witness it (within 32 blocks, in line of sight, facing the caster, the White
Tower's rule), unless you are blinded or the caster is invisible to you. You learn in the spirit world too. What you
have seen is kept with you, not the key: it survives relogging and death, and a new bearer starts with their own.
Abilities that only work for their own Pathway, or wheel entries marked not copyable, are remembered as sealed: you
are told once, and they never show in the list. Nothing is cast from it while you are in the spirit world, while your
abilities are locked, or while a Root holds you.

**The spirit world** (`DoorHidden`): nobody sees you (body, armour, held items, name tag, shadow, particles,
footsteps), mobs forget you and cannot pick you again, and other walkers see each other faintly. Nothing touches you
(no damage except the void and `/kill`, no knockback, no harmful effects; arrows, spells and blasts pass through) and
you touch nothing (no blows, no picking up, no blocks, no trading, riding or plates; eating and drinking still work).
You walk, sprint, jump and fly as usual and come out where you walked to, pushed out of a wall if you ended in one. A
Decree against Concealment pulls you out. Logging out, dying or losing the key brings you out too.

A seen ability cast from R has **no recovery** (luka, 2026-12-16): the key's 0.2 s between any two casts is the only
wait. The old per-Sequence recovery is kept switched off in `DoorSeen.RECOVERY_ON`; set it true to bring back this table
(`DoorSeen.recovery`, started by `DoorSeen.cast`, one recovery for that ability alone; wild casts never wait for it):

| Sequence | 0 | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Seconds | 30 | 20 | 15 | 10 | 7 | 5 | 3.5 | 2.5 | 1.5 | 1 |

It has **no meter**: no corruption, no levels, nothing to bind you, and it never takes root (no "held too long"
corruption). It changes no damage either way. Its price is four downsides, each built in its own class:

| Downside | Class | Effect |
| --- | --- | --- |
| You can't stand still | `DoorStillness` | Stay within 3 blocks of one spot for 20 s and the floor "feels thin"; at 30 s a timer appears on screen; 10 s later the floor opens and you drop 3 blocks below the bottom of the world. There the Door holds you up (you hover and can move), and one exit Door glows 18 to 26 blocks away: reach it within 60 s to come back to where you dropped from (10 s of grace after), or leave any other way (your own Open a Door, a pearl). If the time runs out you fall slowly for 30 s, then into the void, which kills. Turning, jumping and shuffling don't count as moving; menus, sleep and being stuck do. Taking you down pulls you out of the spirit world first. |
| Lost coordinates | `DoorLostCoordinates` | Your Doors miss 12% of the time and more (long trips, the spirit world, being watched), landing a few blocks off, now and then far astray or dizzy; never anywhere unsafe. See below. |
| Someone is watching | `DoorWatcher` | Doors, the spirit world and casts draw something among the stars: whispers, then a starry veil with eyes, Worms of Star, and at last its Watcher, a door with an eye in it that hurts, pulls and drags you out of the spirit world. See below. |
| Wild casting | `DoorWildCasting` | Every 35 to 75 s (longer when the key is only in the inventory) a seen ability comes through by itself at 35% (Sequence 0) to 60% (Sequence 9) strength, at the nearest enemy, the nearest living thing, a random way or you. A Sequence 9 ability is 200 times as likely as a Sequence 0; Sequence 0-2 come at most once every 15 minutes, 3-4 once every 5, and a strong one is followed by a rest of up to 5 minutes. It warns first: a creaking Door and a countdown of 1 s (Sequence 9) to 8 s (Sequence 0), naming weak abilities and only "something vast" for strong ones. Never in the spirit world (a wind-up holds until 2 s after you step out). For 5 s after, your own blows, falls and blasts cannot take you below one heart. |

Creative and spectator players and whoever wears the Unshadowed Halo Helm (`Suppression.complete`) keep every power
and pay none of the price (`DoorUniqueness.exempt`).

**Lost coordinates** (`DoorLostCoordinates`): every Door that Open a Door or the shared `DoorTeleport.to` opens asks
`DoorLostCoordinates.skew` where you really step out (the stillness drop does not). A Door misses 12% of the time,
plus 0.4% per block of the trip (at most 20% more), 15% more from the spirit world, more the harder you are watched
(0.2% per point of attention, 15% more while its Watcher is out), at most 75%. A miss lands 2 blocks plus 0.08 per
block of the trip off target (at most 10, half as far again from the spirit world), and 8% of misses go far astray,
about 24 blocks. A miss never lands inside blocks, in or beside lava, in fire, magma, cactus, powder snow, berry bushes,
cobwebs or portals, outside the world border or past the world's top or bottom, and on solid ground when you aimed at
the ground; with no such spot near, the Door opens where you aimed. One miss in five leaves you dizzy (nausea, slowness
and stars wheeling round the edge of your sight). Suppression can hold a miss off.

**Someone is watching** (`DoorWatcher`): something among the stars notices the Door. Its attention (0 to 100, kept
with you) grows with every Door (6, plus 1 per 16 blocks, at most 4 more), every second in the spirit world (1.5) and
every cast from the key (2); half again under the open night sky, half as much under a roof. After 30 quiet seconds it
eases by 0.5 a second (1.5 under a roof), and 3 a second while the key is put away. At 20 you are **Noticed**
(whispers only you hear), at 45 **Watched** (a starry veil at the edge of your screen, glints of light around you), at
70 **Seen** (eyes open in the veil) and at 95 **Beheld** (more eyes, nearer). From Noticed on a Door may let Worms of Star out where
it opens (4% to 20% by stage: 2 to 4 glowing endermites that come for you and crumble after 30 s, never in Peaceful).
From Seen on its **Watcher** may come (3% a second, at once when Beheld, or following you out of a Door): a door of
starlight hanging in the air 10 to 16 blocks away (6 when Beheld), with a great eye in it that follows you. Every 8 to
14 s (5 to 9 when Beheld) it acts: its gaze (darkness, slowness and 6 to 10 damage no armour stops, never below one
heart), a reach that pulls you 5 blocks toward it, Worms of Star, scrambling your stars (your next 2 Doors miss), or
starlight that makes you glow for 20 s; in the spirit world it reaches in and drags you out. It ends when it has seen
enough (40 s, 60 when Beheld), when you hide from the sky out of its sight for 10 s, when you hold its eye for 3 s
(nausea, darkness and 12 damage, but it looks away and stays gone twice as long), or when you strike it for 30 damage
(it is driven back through its door, your attention drops to 25 and it stays away 3 minutes). It is never hurt by
falls, walls, fire or water and never despawns on its own; it goes with the key, your death, logging out or a change
of world. Model: `tools/model_gen/door_watcher/watcher.py` (with `preview.py`) writes `door/door_watcher.rig.json` and
`textures/entity/door/watcher(_emissive).png`; `screens.py` writes the veils `textures/gui/door/watched_1..3.png` and
`lost_stars.png`.

Model: `tools/model_gen/door/models.py` writes `models/item/door_uniqueness.json`, its texture
`textures/item/door_uniqueness_model.png` (one 128 px sheet of 16 px zones, which also holds the unsealed key's
cracked zones), the flat `textures/item/door_uniqueness.png` (particles) and the pictures of its list in
`textures/gui/door/` (`key` for the HUD and the list, `open_a_door`, `spirit_world`, `seen`).
`python tools/model_gen/door/preview.py out.png` draws the sealed key, the unsealed key and the leggings (worn and as an
item) with their real textures without starting the game. Game
tests: `./gradlew runGameTestServer -PdoorTests` runs every Door test (`door_*`, registered in `DoorGameTests` and
the parts' own test classes); `-PdoorSeenTests` and `-PdoorHiddenTests` run one part's.

### The Door unsealed

The key above is the Door **sealed**: the seal is your own restraint, and you can break it. The first rows of its
list (sneak + R) are its forms (`DoorUnsealed`):

| Row | When | What it does |
| --- | --- | --- |
| Unseal it: the Key | sealed | The key in your hand, built for damage. |
| Unseal it: the Leggings | sealed | The key opens round you into the **Leggings of the Threshold**, worn in the leggings slot, built for defence. |
| Change into the Key / the Leggings | unsealed | Its other form. |
| Seal it again | unsealed | Back to the sealed key. Every mob it sealed away comes out. |
| Put the leggings back on | leggings taken off | Puts them back in the leggings slot. |

Every change takes **1.5 s**: the key turns in a lock that is not there (a ring of starlight closes round you and a
door outline draws itself in front of you). Meanwhile you cannot attack, raise a shield or use an item (held as a Root
holds them, `Root.addHold`), and nothing in the list casts. There is half a second after a change before the next can
start. Breaking the seal draws the stars' eye: **+15 attention** (`DoorWatcher`). While unsealed, the four downsides
bite **1.5 times as hard** (`DoorUnsealed.downsideScale`): the watching grows faster, Doors miss more often and further,
seen abilities go off sooner and the floor opens sooner under you (part 10, `DoorUnsealedDownsideTests`). Whoever the
price spares (creative, the Unshadowed Halo Helm) changes form at once, draws no eye and pays no price.

The form is kept on the key's own stack, so it goes wherever the key goes. The leggings are the same item made
wearable and moved into the leggings slot (your old leggings take the key's place); they count only while worn.
Taken off they sleep: the Door counts as sealed until you wear them again or change them back. Each form keeps its own
pick in the list; a row of another form shows greyed with the form it answers in. The item is named for its form
("The Key With No Door (Unsealed)", "Leggings of the Threshold (Unsealed Door)") and its tooltip shows the form.

**The key** (held in the main hand):

| What | Class | Effect |
| --- | --- | --- |
| Its weight | `DoorKeyStats` | +20 attack damage, +3 attack speed, 25% chance of a 1.5x critical on a charged swing, and half of every key blow ignores armour. |
| Door Thrust | `DoorThrust` | Every third swing that lands, a door opens behind the target and the same blow lands again from behind (at most once every 0.75 s). |
| Sharpened Memory | `DoorSharpenedMemory` | Seen abilities cast from the key's list hit 40% harder (strength x1.4). |
| Ambush Door (R) | `DoorAmbush` | Aim at a creature up to 32 blocks away: you come out of a door at its back and your next blow within 5 s does double damage. 8 s rest. |
| Swap Places (R) | `DoorSwap` | You and the creature you aim at (up to 40 blocks) trade places through two doors; a mob comes out muddled. 6 s rest. |
| Revolving Door (R) | `DoorRevolving` | A ring of eight doors revolves round you and strikes everything within 4 blocks (8 damage plus half your attack damage, at most 40), spinning it out. 8 s rest. |

**The leggings** (worn in the leggings slot):

| What | Class | Effect |
| --- | --- | --- |
| Their weight | `DoorPantsStats` | 16 armour, 10 toughness, 80% knockback resistance, +8 hearts. |
| Slipped Through | `DoorSlipped` | A quarter of the melee blows aimed at you pass through a small door and miss. |
| Returned to Sender | `DoorReturnToSender` | Shots that would hit you go into a door and come out of another in front of the shooter, flying back at them (at most 10 a second; more are swallowed). |
| Steady Spirit | `DoorSteadySpirit` | In the Spirit World you heal half a heart every 2 s; stepping out after at least 1 s in gives 5 s of Resistance II (at most once every 20 s). |
| Threshold Wall (R) | `DoorFracture` | A wall of fractured space (looks: space cracked like struck glass, see-through facets between white-hot cracks, some pieces fallen out onto the night behind) that shields you like a barrier. Looking ahead: three panes 2.2 blocks in front for 8 s, strength 90. Looking down: a ring of 8 panes 2.8 blocks round you for 6 s, strength 70. It stops shots, hits that cross a pane and bodies that are not yours or a friend's; too much strain shatters it. As it closes, 25% of the strain it held (at most 12) springs back at whoever stands within 5 blocks beyond it. Cast again to close it at once; it also closes if you leave the leggings form or go more than 24 blocks away. 16 s to crack again. |
| Last Exit | `DoorLastExit` | A hit that would kill you opens a door under you instead: you come out about 20 blocks back with two hearts. Once every 5 minutes. |

**Both forms:**

| What | Class | Effect |
| --- | --- | --- |
| Seal Away (R) | `DoorSeal` | A door opens behind the mob you look at (up to 24 blocks) and takes it out of the world, up to 3 at once, 12 s to seal again. In the key form the door is a cell (2 damage plus 5% of its health a second, at most 24; if it dies its body falls out to you, with your kill credit) for 20 s; in the leggings a shelter for 45 s, and you have Resistance I (II with two or more sealed). Bosses stay out much less; players, the dragon, the Watcher and your friends cannot be sealed. It comes back when its time is up, when you seal the Door again, die, log out or lose the key. |
| Random debuffs | `DoorDebuffs` | Key: 22% of your blows give the target a debuff. Leggings: 30% of blows (18% of shots) give the attacker one. Slowness, Weakness, Blindness, Wither, Mining Fatigue, Levitation, Glowing, or **Lost Footing** (a small door drops them 3 to 6 blocks away, never anywhere unsafe). A short wait between debuffs; bosses get half the chance and are never lifted or thrown. |

Model: `tools/model_gen/door_unsealed/leggings.py` writes the unsealed key (`models/item/door_uniqueness_unsealed.json`:
the sealed key woken, `key(unsealed=True)` in `door/models.py`: starlight cracks, the keyhole burning open, the door
flung wide with sparks, an edge of night up the shaft), the worn 3-D leggings (belt and star buckle, three stepped
lames and a door plate on each thigh, knee poleyns with a starlit boss and a fan, a silver hem, coat tails and the
little key at the hip; every cube has its own patch of the texture, painted face by face at twice the declared
resolution) (`door_unsealed/leggings.worn.json`, read by `WornJsonModel`), their atlas
(`textures/item/door_leggings.png`, `textures/entity/equipment/humanoid_leggings/door_leggings.png`), the equipment
asset `equipment/door_leggings.json`, the leggings item model, the item model that picks the look from the stack's
custom model data (flag 0 the unsealed key, flag 1 the leggings) and the list's pictures (`unsealed_key`, `leggings`,
`ambush_door`, `swap_places`, `seal_away`). Game tests: `./gradlew runGameTestServer -PdoorUnsealedTests` runs every
`door_unsealed_*` test (registered in `DoorUnsealedGameTests`, one block per part).

Threshold Wall's look: `tools/model_gen/door/fracture.py` (`--preview out.png` for a picture) paints
`door/fracture_0..5` (the front layer: faint see-through facets of glass, some catching the light, between radial and
ring cracks that blaze white with a starlight glow and a faint split of colour, growing in six steps from a star-point)
and `door/fracture_void_0..5` (the night behind it, only where pieces fell out, each hole rimmed in white), plus
`fracture_impact` and `fracture_shard`. `DoorFractureFx` plays both layers of every pane, the void a hair further from
the bearer, and shows each pane one of four ways (turned over and/or mirrored) so neighbouring panes differ.

## The Fool's Mask (Uniqueness)

**Item id:** `circle_of_inevitability:fool`

```text
/give @s circle_of_inevitability:fool
```

The Uniqueness of the Fool Pathway: a blank white porcelain clown mask on a black ribbon,
gray fog curling round it. It drops only from Fool Pathway Beyonder bosses killed by a player. Wear it on your head
(right-click it in your hand puts it on, swapping your helmet into the hand). While it is worn, **only the mask and a
gray cape show on you**, wrapped in gray fog; your body, armour and held items are hidden, to others and in your own
third-person view.

It has **nothing to cast**: R passes it by and every power is always on or goes off by itself when something happens
(being hit, falling low, killing, fleeing). Its powers work only while it is **worn**; anywhere else in your inventory
they sleep, but its prices are still paid at half. Tooltip: **Shift** for its powers, **Alt** for its price, **Ctrl**
for the numbers.

### No meter: the five minute countdown

It has **no meter**: every power works from the moment you put it on. Its powers follow the Fool Pathway's Sequences
only in name:

| Sequences | Powers |
| --- | --- |
| 9-7 | Spirit Vision, Danger Intuition, Clown Body, Paper Daggers, Paper Figurine Substitute, Underwater Breathing, Air Bullet, Flaming Jump, Illusion, Damage Transfer |
| 6-3 | Faceless, Spirit Body Threads, Marionette Interchange, Historical Projection, Historical Borrowing, Gray Fog |
| 2-1 | Miracle, Resurrection, Grafting |

Its price is **Losing Control**: while it is on you a **5 minute** countdown runs on the HUD. **Every kill** (yours or
one of your marionettes') sets it back to 5 minutes. Put the mask away (out of your inventory) and the countdown holds
its place. When it reaches 0 you lose control: you die, and worms of spirit burst from your body.

**Spirit Body Threads spread:** your marionettes' hits tighten a mob's threads just like yours (the same stacks); at
4 stacks the mob becomes your marionette at once, while you hold fewer than 3. With no room left, the hits only
tighten its threads.

When a blow would kill you, the saves are tried in this order: Paper Figurine Substitute, then Marionette Interchange,
then Miracle, then Resurrection. Its other prices are Seer's Frailty, Worms of Spirit and Losing Yourself (it grows
the longer you keep it on). Paper Figurines and Paper Daggers no longer need paper (`FoolState.NEEDS_PAPER`).

### Unsealed

**Sneak + right-click** the mask in your hand to unseal it (the same again seals it, but only after **30 s** without
giving or taking a blow). Unsealed, the mask cracks and lilac light leaks from its eye slits, the fog round you is
thicker, threads hang onto you from above and the cloak reaches the ground. Everything sealed still works, and:

| Power | What it does |
| --- | --- |
| Host of marionettes | up to **8** marionettes; your marionettes' hits take a mob at **2** stacks; new ones get **+50%** max health |
| Creeping threads | every mob within 12 blocks that is hunting you gains a thread stack each second |
| Gray Fog Domain | within 16 blocks mobs lose track of anything more than 4 blocks away; you see all of them outlined |
| Grafted blows | 25% of every hand-to-hand blow you take also lands on whoever struck |
| Death burst | a marionette that dies throws 10 paper daggers out in every direction |
| Echo | every ability you use (your pathway's, a sealed artifact's, the mask's Air Bullet and Paper Daggers) goes off again half a second later at **50%**; an echo never echoes |
| Decoy puppets | a mob that picks you as its target picks one of your marionettes instead, 40% of the time |
| Puppet swap | a blow worth more than 30% of your max health: you trade places with your nearest marionette and it takes the hit (every 20 s) |
| Air Bullet chains | each air bullet that hits jumps on to one more foe within 8 blocks |
| Grafted wounds | 30% of what your marionettes take lands on the nearest enemy instead |
| Grafted together | now and then two foes near you are grafted together for 12 s: whatever hurts one hurts the other |

Its prices, unsealed: Losing Control is **2.5 minutes** (the time already gone keeps its share when you switch), **60 s
without a kill** and one of your marionettes cuts its thread and turns on you, and **3 hearts** less max health.
Sealing it again lets go of marionettes past 3. Numbers: `FoolUnsealed`. Tests: `fool_unsealed_*` (-PfoolTests).

## The Hanged Man (Uniqueness)

**Item id:** `circle_of_inevitability:hanged_man`

```text
/give @s circle_of_inevitability:hanged_man
```

The Uniqueness of the Hanged Man Pathway: a glove of pale leather with a hangman's rope round the wrist,
bone plates on the knuckles and an eye of soul light on its back. It drops only from Hanged Man Pathway Beyonder bosses
killed by a player. Held in **either hand** it is drawn on the hand itself, in first and third person; the eye and the
veins under the leather glow brighter and bluer with every soul it holds (dim ash teal empty, soul cyan at 33).

It has **no meter** and **no price**. Held (main or off hand) it works at full strength; anywhere else on you its slot
powers and protection work at half, and it takes no souls. While it is on you: **50% less damage taken**, **x1.5
damage dealt**, and every kill heals **15%** of the victim's max health (half of each when it is not in a hand).

### Souls

- Kill a **Beyonder mob** (docs/BEYONDER_MOBS.md) with the glove in hand, or let one of your servants kill it while the
  glove is anywhere on you, and its soul goes into the glove: a pale wisp flies from the body into the glove, then a
  chime and "The Hanged Man takes ...'s soul (n/33)". **Normal mobs have no soul to give**, nor do players, summons,
  projections or anyone's servants. A soul taken this way leaves **no Beyonder characteristic** behind.
- It holds **33 souls**. Full, it takes no more and says so (every 10 s at most); the characteristic drops as usual.
- A released soul (a servant) that is killed is lost, and **drops its characteristic then**.
- Built on `BeyonderMobs.addDeathRule` (TAKEN: no drop, DROPS: drops even from a summon/projection), which any other
  part can use to take or force a Beyonder mob's characteristic.
- Each soul remembers its mob, its Beyonder **Pathway and Sequence**, its max health and its body. That decides what it
  gives you (docs/HANGED_MAN_SOULS.md has the full list per Pathway).

### Three slots

Up to **3 souls** sit in the glove's slots; only slotted souls give powers:

- A slotted soul lends its **whole soul, as Grazing takes it**: every ability form and wheel entry of its Pathway at its
  Sequence or weaker (`AbilityCatalog.soulPowers`). **Sneak + R** lists them all (for
  every slotted soul); tick **up to 3** (from one soul or several) and confirm. **R fires all of them at once**, free
  (the soul pays), each with its own wait (5 s at Sequence 9, 2 s more per Sequence above).
- A soul may sit in more than one slot; it is listed and counted once.
- While slotted, the soul gives its **Pathway's passives** up to its Sequence.
- Two souls of the same mob kind in slots count once. A slotted soul that is out as a servant still gives its power.

### Servants

Any soul can be **let out** as a servant: a see-through spectral copy of the Beyonder it was, of the same Pathway and
Sequence, casting its own abilities and on your side. **Attack** mode hunts what you fight and what fights you;
**Guard** mode stays within 4 blocks and fights only what threatens you. Send it **back in** and its soul is kept.

**If a servant dies, its soul is lost for good**: it leaves its slot and the glove, and can't be used or let out again.
Servants go back in (not lost) when you log out, change worlds, die, or the glove leaves your inventory.

### Controls

| Key | Does |
| --- | --- |
| **Sneak + right-click** (glove in hand) | open the soul screen: the 33 souls, put them in the 3 slots, let out / send back, Attack / Guard, Discard (click twice: the soul is gone and you get its Beyonder characteristic) |
| **Sneak + R** | a list of every ability of the slotted souls: tick up to 3, confirm |
| **R** | fire every picked ability at once (works from anywhere on you); passives need no key |

While the glove is on you, the three slots show in the bottom-left corner of the screen; slots whose soul has a picked
ability are marked R. In the soul screen, pick a soul and click a slot to put it there; right-click a slot to empty it.
Any Uniqueness can split sneak + right-click from sneak + R the same way with `.useScreen((player, stack) -> ...)`.

Numbers: `HangedMan` (stats), `HangedManSouls` (33, 3 slots), `HangedManCapture` (wisp), `HangedManPowers` (waits),
`HangedManServants` (guard radius). Tests: `-PonlyTests=hanged_man` (every part's `hanged_man_*` tests).

## The Wheel of Fortune (Uniqueness)

**Item id:** `circle_of_inevitability:wheel_of_fortune`

```text
/give @s circle_of_inevitability:wheel_of_fortune
```

The Uniqueness of the Wheel Of Fortune (Wheel of Fortune) Pathway: a bone white die with black edges and glowing blood
red pips (luka, 2026-12-19). It drops only from Wheel Of Fortune Beyonder bosses killed by a player. Held in **either
hand** it is drawn in the fingers, in first and third person; it turns slowly with its last face on top, is tossed and
lands when it rolls, and its ivory shifts toward gold with Luck and toward a dark violet with Hex.

It has **no meter** and **no price**: its four bars are its meter. Held (main or off hand) it acts in full; anywhere
else on you it is **dormant**: its bars fill at **a quarter** of the speed and its effects work at **half** strength.

### The four bars

| Bar | Range | What it does |
| --- | --- | --- |
| **Luck** | 0 to 300 | The higher, the more often your hits land 1.5x harder, you shrug off half a hit, your arrows bend toward a foe and a kill drops more loot and XP. At 100 or more, small fortunes come all the time (a little loot on a kill, a heal on a crit, a tiny boon every so often) and they cost no Luck. |
| **Hex** | 0 to 300 | The mirror of Luck (the "unluck" bar, renamed): your hits glance for half, hits on you land 1.5x harder, arrows drift wide, loot shrinks. Above 100 it slowly fills Misfortune. |
| **Fortune** | 0 to 100 | The mirror of Misfortune: a level of good fortune. Good events come by themselves, more often and bigger the higher it is (a glimmer, mending, a keen edge, steadiness, a **fortuitous encounter**; past 10 a golden streak, a guardian, a miracle, a bounty), and each one uses up a little of it (status/GoodFortune). An encounter is one of: a treasure chest, Heaven's favour (lightning on the nearest foes), a blessing, a rare Beyonder ingredient, a friendly stranger, a shower of experience, a lucky find, Fortune mends your gear, a lucky streak, a loaded roll. |
| **Misfortune** | 0 to 100 | **The** Misfortune curse (since 2026-12-19 the curse and this bar are one). Its level is the bar; **10 is the old worst** curse, past it is worse still: mishaps come more often and harder, and new ones join (hexfire 15, ruin 25, starfall 40, abyss 60, cataclysm 80, annihilation 100). No timer: each mishap uses up a little of it (1 for a stumble up to 25 for annihilation), not all of it. Disasters from the die (dropped on a target) use the same mishaps. A disaster never takes more than 35% of a player's max health. |

Luck and Hex are separate: both can be high at once (they do not cancel). The bars are not the die's alone: **every
creature has them** (fate/FortuneBars), and every older power that gave or took luck or laid the Misfortune curse now
fills them (Wheel Of Fortune, Eternal Aeon, Darkness, Magnified Fate, the Circle, cleanses). Each
level of the Misfortune curse is 1 Misfortune. Those powers' rolls read Luck minus Hex.

**The holder is spared** their own Fortune and Misfortune: while the die is on you, neither ever goes off on you. They
are yours to give away and cash in.

### How the bars fill

- **The die rolls itself every 10 seconds** while it is on you: a **4 or 5** adds Luck (4, 6), a **6** adds Fortune
  (0.6), a **1 or 2** adds Hex (6, 4), a **3** nothing. Dormant, a quarter of that. In **Frenzy** a 6 adds 1 Fortune
  and a 1 adds 1 Misfortune straight away (instead of Hex).
- **Kills and crits** add Luck (2 a kill, 6 a Beyonder kill, 1 a crit); a **big hit taken** (a quarter of your health,
  or 8 HP) adds 4 Hex.
- **Hex over 100** slowly fills Misfortune (0.05 a second at 200 Hex, up to 0.1 at 300).

Held, Luck reaches 100 in about 10 minutes and Fortune reaches 10 (the old full bar) in about 17.

### R: the die's wheel

**R** (from anywhere on you) or **sneak + R** opens the wheel, aimed at the creature you look at:

1. **Give away:** pass any bar, any amount, to a creature up to 16 blocks away. Hex and Misfortune for enemies, Luck and
   Fortune for allies.
2. **Cash in:** spend 2.5 Fortune or more for an encounter now, or drop 2.5 Misfortune or more onto the creature
   you aimed at as a disaster (10 = the old full one; more is stronger, up to a level 100 disaster). Its **Luck / Hex**
   page turns Luck into Fortune and Hex into Misfortune, 20 for 1 (`EXCHANGE_RATE`).
3. **Cast:** roll the die now, then wait 30 seconds (no wait in Frenzy).
4. **Frenzy:** switch the die's Frenzy on or off. In Frenzy it rolls itself **5x as fast** (every 2 s instead of 10),
   turns 5x faster in the hand and Cast has **no wait**. Can't Stop Rolling's Hex creeps in with every roll, so 5x as
   fast too. Kept on the die's stack (`WheelOfFortuneFrenzy`), speed in `WheelOfFortuneTuning.FRENZY_SPEED`.

### Fate sight

Held in either hand, the die shows you the **Luck, Hex, Fortune and Misfortune** of every creature within 16 blocks
(players too, nearest 32), as two coloured lines above their heads (above their name if they have one), not through
walls. `WheelOfFortuneSight` sends them every half second (`SIGHT_RANGE`, `SIGHT_MAX`, `SIGHT_EVERY_TICKS` in the
tuning); `client/wheel_of_fortune/ClientFortuneSight` draws them.

docs/WHEEL_OF_FORTUNE_R_WHEEL.md has the whole screen and its keys.

### Downsides

1. **Can't stop rolling:** while it is on you the die never stops, and 1 Hex creeps in with every roll on top of the face.
2. **Luck draws envy:** at 150 Luck or more, Misfortune fills twice as fast.
3. **Gambler's debt:** giving anything away gives you Hex equal to 10% of what you gave.
4. **Death flips it:** when you die, half your Luck turns into Hex.

Creative and spectator players are spared the downsides, as with every Uniqueness.

Numbers: every one lives in `WheelOfFortuneTuning` and docs/WHEEL_OF_FORTUNE_TUNING.md lists them with the balance. Code:
`WheelOfFortune` (the item, awake / dormant, `roll`, `onRoll`), `WheelOfFortuneCore` (the 10 s clock),
`WheelOfFortuneWiring` (where the parts join), fate/`FortuneBars` (the bars), `WheelOfFortuneLuck` (Luck and Hex in a
fight), `FortuneEncounters`, `FortuneDisasters`, `WheelOfFortuneWheel` (R), client/wheel_of_fortune (the die, the HUD,
the screen). docs/SPELL_KIT.md ("FortuneBars: Luck, Hex, Fortune and Misfortune") is how any power reads or fills the bars. Tests:
`-PonlyTests=wheel_of_fortune` (every part's `wheel_of_fortune_*` tests).

## The Mist Sphere (Uniqueness)

**Item id:** `circle_of_inevitability:chaos_mist`

```text
/give @s circle_of_inevitability:chaos_mist
```

The Uniqueness of the Broker (Chaos Mist) Pathway of the Uncertain Mist: a clear glass sphere with pale white fog
shifting inside (luka, 2026-12-21). It drops from the Sequence 0 and 1 bosses of the **Chaos Mist** Pathway, its own (`UNIQUENESSES`, full
chance), and on a Beyonder of that Pathway it is awake wherever they carry it. It also drops from the bosses of two
other Son of Chaos Pathways, **Black Emperor** (and **Duke Of Entropy**) and **Justiciar**, killed by a player: beside (not instead of)
their own Uniqueness, on its own roll (50% at Sequence 0, 12.5% at Sequence 1; `BeyonderMobRules.BORROWED_UNIQUENESSES`).

Held in **either hand** it floats in the fingers, in first and third person; its fog thickens and grays as the Gray bar
fills, races in the Vortex and churns in white mist. It has **no meter**: its **Gray bar** is its meter. Held it acts
in full; anywhere else on you it is **dormant**: the Gray bar fills at **a quarter** of the speed and its effects work
at **half** strength.

### The Gray bar

0 to 100, shown bottom right (above the die's bars when the Wheel of Fortune is on you too; it glows and says
"Vortex ready" when full). It fills with every deal made (4) and kept to its term (8), every Accusation that lands (2 a
stack), every guilty Beyonder's power turned on itself (4), every hit shifted onto the guilty (3), every Beyonder blow
the Overseer's barrier stops (3), every fight brokered (6 kept, 10 with a death), every favour repaid (2) and debt paid
(3). Idle 30 seconds, it drains 1 every 30 seconds. It survives death and relog. The Vortex takes all of it.

### Keys: everything on R

| Key | What it does |
| --- | --- |
| **R** (tap) | Looking at a mob within 8 blocks with something in your other hand: offer it **Under the Table**. Inside your own Vortex: **blink** |
| **Double-tap R** | On mob A, then on mob B within 5 s: **broker** a fight between them. On nothing: withdraw the offer |
| **Sneak + R** | An enemy within 24 blocks: **Weave the Vortex**. None: open the **Gray Ledger** |

R reaches it from anywhere on you. With other Uniquenesses on you, sneak + R opens the "which one does R use?" chooser
first; clicking the Mist Sphere there opens the Gray Ledger, never the Vortex. A tap waits 0.4 s for a second tap, so a
double tap never also makes an offer.

### Under the Table (contracts)

What you offer is weighed (`ItemWorth`: rarity, money, enchantments, Beyonder ingredients most of all) against the
mob's price (health, hostility, Sequence; bosses ask double and mostly refuse, and are never hired). Under 0.6 of its
price it scoffs; 1 to 1.5 is a **bribe to leave** (it walks away, then leaves you alone for 60 s and up); 1.5 to 2.5 a
**truce** (it cannot target or hurt you, 120 s and up); 2.5 and up a **hire** (it fights for you, 90 s and up, at most 3
at once). It takes only what it wants (at most 4 x its price). Paying a mob again renews the deal; refusals make it
dearer for a minute, kept deals cheaper. A mob you have a deal with is no enemy: the Vortex leaves it out. docs/CHAOS_MIST_CONTRACTS.md has the whole table.

**The Sequence gap (round 2).** The more Sequences you stand above the mob (`SequenceGap`; a plain mob is Sequence 10),
the better the deal: x(1 + 0.15 per Sequence), between 0.4 and 2.5. Its price is divided by that, every term multiplied
by it, its haggling floor and its odds to refuse fall, a hire from 3 above fights with Strength (II at 6, III at 9) and
from 5 above with Resistance, a deal paid in full leaves a favour more per 3 Sequences (2 at most), and swindles get
rarer. A mob above you asks more, takes less haggling and swindles more often. The gap shows on each deal and in the
Ledger.

### Debts, favours and the Gray Ledger

Pay a mob over 125% of its price and it **owes you favours** (1 to 3). When a blow takes you **below 40% health**, every
mob that owes you within 32 blocks (16 carried) comes to help, up to 5, each spending one favour; favours fade after
20 minutes. Pay less than it asks and the deal may still hold, but then **you owe it**: pay the debt in items or Gray
before it comes due, or it costs you Hex and Gray. The **Gray Ledger** (sneak + R, no enemy near) lists open contracts
(with **End fairly**: no breach, no Gray), favours owed, debts (with **Pay N Gray**), guilty marks within 64 blocks and
brokered conflicts, with times left. docs/CHAOS_MIST_LEDGER.md.

### Brokering conflicts

Double-tap R on mob A, then on mob B within 5 s (both within 24 blocks, at most 32 apart): they fight only each other
for 20 s (10 carried, half with a boss). It costs 15 Gray (double with a boss), **free when both are guilty** toward
you. Kept to the end it pays 6 Gray back, a kill 10 (the winner turns guilty), drifting apart 3. Hitting either
yourself, putting the sphere away or walking 48 blocks off voids it. At most 3 at once. docs/CHAOS_MIST_BROKERING.md.

### Passives and triggers

- **Overseer's Protection:** ordinary foes' blows bounce half their damage back at them (5% more per guilty stack, 60%
  at most), and you take the other half. **Beyonders** meet a barrier that stops 2 blows or shots whole, back a minute
  after the last (two carried); each stop gives the attacker Weakness II, a guilty mark and a push. Carried, only a
  quarter bounces. The HUD shows "Barrier 2/2" left of the hotbar.
- **Pacifying Aura:** mobs under 20 max health that are no Beyonders cannot target you within 12 blocks (6 carried)
  until you strike one first; then it and its kind within 8 blocks may fight you for a minute.
- **Accusation:** whatever hits you is guilty toward you (3 stacks at most, one wears off every 20 s). Your hits on the
  guilty do 25% more per stack. A guilty Beyonder's ability may **turn on itself** (15% a stack, 45% at most).
- **Shifting Blame:** with 2 or more guilty foes within 12 blocks, a hit on you may move onto the most guilty (25%, at
  most once every 4 s).
- **White Mist:** a blow that leaves you below 30% health (or would kill you) turns you into white mist for 3 s:
  untouchable, you drift through mobs, then reform within 12 blocks (where you look if safe, else the safest spot).
  Once every 90 s (180 s carried).
- **Uncertainty:** once a minute a blow that would take half your health is uncertain: half the time it never happened.
  Arrows at you take a new path 30% of the time, sometimes into another foe.
- **Weave the Vortex** (sneak + R, full bar, an enemy near): every enemy within 24 blocks (16 at most) is tied into one
  web for 20 s (10 carried). A hit on one is split over all of them, 20% more in all. Their blows pass through you while
  you stand inside, and R blinks you behind the one you look at. It ends early if you leave it, all are dead, or the
  sphere leaves you. docs/CHAOS_MIST_VORTEX.md.

### Words of Order (round 2)

The Broker's words bind (luka, 2026-12-21: "abilities that hold aspects of ... Words of Order"), as the
Justiciar's do. Nothing new on a key: every Word is spoken by itself when its moment comes, its word rises over you, and
the one it is spoken at **obeys** (it lands in full), **strains** against it (half as strong, half as long) or
**defies** it (nothing), by the **Sequence gap**: a mob of a lower Sequence than you obeys almost always (25% defy or
strain at an even gap, none two Sequences below you), a higher one defies more and more (up to 90%); bosses defy a
quarter more often. What an obeyed Word does grows with the gap too. Carried, not held: half as strong, twice the wait.
Each Word that lands gives 1 Gray. A mob you have a deal with is never spoken at.

- **Halt!** 3 or more mobs hunting you within 5 blocks: those who heed it are held still (no moving, attacking or
  casting) for 3 s. Every 30 s.
- **Silence!** A Beyonder about to cast one of its powers at you from within 16 blocks: if it heeds, the cast is
  refused and its special attacks are locked for 5 s. Every 20 s, whatever the answer.
- **Exile!** The same foe lands 3 blows on you within 6 s: an invisible force throws it about 15 blocks away and slows
  it for 3 s. Every 25 s.
- **Guilty!** (the Verdict) A foe reaches full guilt toward you (3 stacks) within 24 blocks: it takes 8 damage plus 15%
  of its max health, is held 1.5 s, and its guilt is paid off for 2 Gray a stack. A defiant one keeps its guilt (your
  hits still do more). Every 15 s.
- **Edict of Peace** A blow takes you below half health with an enemy near and 25 Gray in the bar: the Gray is spent
  and a Decree 8 blocks round you stands for 6 s: **No Raised Hand** (no blow against you lands) and **No Passage** (no
  teleporting or flying) for every enemy that heeds it (a straining one for the first 3 s). Breaking it pushes the
  breaker away and marks it guilty. Every 90 s.
- **Release!** You are held (a root, a silence) and an enemy is within 16 blocks: judged against the strongest of
  them, you speak yourself free at once (strained: after a second). Every 40 s. With no enemy near it never speaks, so
  a hold of your own is left alone.

Code: `WordsOfOrder` (the odds, the gap, cooldowns), `WordsOfOrderBoon` (tooltip, Halt / Exile / Release triggers),
`WordHalt`, `WordSilence` (a `MobCasting` blocker), `WordExile`, `WordGuilty` (a `Guilt.onChange` listener),
`WordEdict` (a `status/Decree` through `HealthDrop`), `WordRelease`, `BrokenWordDrawback`; the shared
`combat/Command`. Looks and words: `JusticiarPathwayFx`. Tests: `-PonlyTests=chaos_mist_words`.

### Chaos and Uncertainty, Accusation (round 2)

Eight more passives and triggers, all with no key. Each one is weighed by the **Sequence gap** between you and its
target: the higher your Sequence above theirs, the likelier, longer and stronger it is; a target of a higher Sequence
resists more (with today's `SequenceGap` numbers: 15% weaker for each Sequence it stands above you, never below 40%;
15% stronger for each Sequence you stand above it, twice as strong at most). Ordinary mobs count as Sequence 10. Carried, every
chance is halved (the sphere's power) and the Disorder aura reaches half as far.

**Chaos and Uncertainty**

- **Disorder:** every 3 s, enemies within 12 blocks may fall into disorder for 4 s (20% each, at most 3 a pulse, the
  nearest first). Disordered, a mob either **turns** on the nearest other enemy of yours, **swings wide** (half its
  blows miss), or **stumbles** (Slowness II and a lurch). A mob is left alone for 6 s after its disorder ends. A disordered mind also counts toward Disorder for the
  Justiciar's Sword of Judgment. 1 Gray each.
- **Scrambled Powers:** each hit you land on a Beyonder (a Beyonder mob, or a player with a Pathway) may scramble its
  powers (15%, twice as likely in Disorder): its abilities lock for 3 s (it still fights with its hands) and a mob loses
  20% of its spirituality. Once per target every 8 s. 2 Gray.
- **Both Outcomes:** 12% of your hits also happened a second time, 0.3 s later, for half the damage, as your magic (the
  guilty still take their Accusation bonus). Once per target a second; an echo never echoes. The other side of downside 3.
- **Loophole:** a harmful effect a foe's blow or shot puts on you (Wither, Poison, a tipped arrow, a Beyonder's hex) may
  find a loophole (35%, once every 5 s): you are spared it, and the foe gets it instead, as strong and as long. Effects
  with no foe behind them (a downside's Wither, a potion you drank) never do. 2 Gray.
- **Chaotic Collapse:** a foe that dies in your Disorder, or guilty toward you, within 16 blocks bursts into chaos mist:
  each enemy within 5 blocks of it may fall into disorder for 3 s (50%, at most 4). It chains. 2 Gray a burst.

**Accusation**

- **Indictment:** a foe that reaches full guilt (3 stacks) is indicted for 10 s: it **glows** to everyone, takes **20%
  more damage** from everything, and up to 2 mobs within 10 blocks of it may **turn on it** (50% each; never your
  friends or a mob you have a deal with). **Cross-examination:** your hits on it may hold it in place to answer (20%,
  1 s: no moving, attacking or casting). Not again on the same foe until 30 s after it ends. 5 Gray.
- **Guilty Conscience:** the guilty heal 25% less per stack toward you (75% at most), and at full guilt they drag their
  feet within 16 blocks of you (Slowness I, II when you are far above them).
- **Accomplices:** when a guilty foe dies within 24 blocks of you, its guilt passes to up to 2 enemies within 8 blocks of
  it (60% each, the ones fighting you first): they take its stacks less one. One brought to full guilt is indicted at once.
  1 Gray each.

Code: `MistOdds` (the gap, the dice and the holder for all of them), `DisorderAura`, `ScrambledPowers`, `BothOutcomes`,
`Loophole`, `ChaoticCollapse`, `Indictment`, `GuiltyConscience`, `Accomplices`, looks in `ChaosAspectFx`; the shared
mark is `status/Disordered` (docs/SPELL_KIT.md). Numbers: the "Round 2 part B" section of `ChaosMistTuning`. Tests:
`-PonlyTests=chaos_mist_chaos`.

### Downsides

1. **Deals bind you too:** hitting a mob you have a deal with breaks it: the shadows take 30% of your max health through
   armour, then Wither I for 8 s; the bar loses 15 Gray, the mob turns on you and won't deal with you for 10 minutes.
2. **Swindlers:** one deal in five with a mob of your own Sequence is crooked (fewer the higher you stand, up to half
   from far below). Only a mob of a higher Sequence than you gets away with it: half take your item and give nothing,
   half hide a cost of 20 Hex (the Wheel of Fortune's ill-luck bar), and the swindler is marked guilty. Any other is
   caught: you keep your item, it takes a quarter of its max health, is marked 2 stacks guilty, is bound to you for
   free (a hire if it can fight, else a truce) and owes you a favour.
3. **Uncertainty cuts both ways:** 10% of your own critical hits fizzle to normal damage.
4. **The Hungry Mist:** white mist and the Vortex eat your hunger (a 3 s mist about 5 food points, a full Vortex about
   10, a blink half a point); starving, each point it could not take costs half a heart (never below one heart).

- **Broken Word** (Words of Order): break a deal (a Breach) and every Word of Order falls silent for 60 s; another
  breach in that time starts the minute over.

Creative and spectator players are spared the downsides, as with every Uniqueness.

Numbers: every one lives in `ChaosMistTuning`; docs/CHAOS_MIST_TUNING.md lists them with the balance. Code
(`item/artifacts/uniqueness/chaos_mist/`): `ChaosMist` (the item, awake / dormant), `GrayBar` (+ `ChaosMistGrayPacket`,
client `ClientGrayBar`, `GrayBarHud`), `ChaosMistKeys` (R routing and its hooks), `ChaosMistWiring` (where the parts
join); `Contracts`, `UnderTheTable`, `ItemWorth`, `ContractBreach` (deals, downsides 1 and 2, and the Sequence gap
through the shared `combat/SequenceGap`); `ChaosMistProtection`,
`ChaosMistAura`; `Guilt`, `Accusation`, `GuiltBackfire`, `ShiftingBlame`; `MistForm`, `WhiteMist`, `Uncertainty`,
`CritFizzle` (downside 3); `ChaosMistVortex`, `VortexWeb`; `GrayLedger`, `Favours`, `LedgerLinks`;
`BrokeredConflicts`; `ChaosMistHunger` (downside 4); the Words of Order (`WordsOfOrder`, `Word*`, `BrokenWordDrawback`);
round 2 part B (`MistOdds`, `DisorderAura`, `ScrambledPowers`, `BothOutcomes`, `Loophole`, `ChaoticCollapse`, `Indictment`,
`GuiltyConscience`, `Accomplices`). Shared helpers it uses or gave the kit (docs/SPELL_KIT.md): `SequenceGap`, `Command`,
`Disordered`, `HealthDrop`, `HelpingHand`, `Feud`, `DamageWeb`, `Crits`, `ShotTurn`, `HungerDrain`, `KeyTaps`, `HandGear`; client/chaos_mist (the sphere, its effects, the Ledger screen).
docs/CHAOS_MIST_LOOKS.md describes the looks and sounds. Tests: `-PonlyTests=chaos_mist` (every part's `chaos_mist_*`
tests; round 2: `chaos_mist_deal_gap`, `chaos_mist_chaos`, `chaos_mist_words`).

## The Last Hourglass (Uniqueness)

**Item id:** `circle_of_inevitability:last_hourglass`

```text
/give @s circle_of_inevitability:last_hourglass
```

The Uniqueness of the **Second Law** Pathway ([SECOND_LAW.md](pathways/second_law/SECOND_LAW.md)): an hourglass of cracked glass
with grey, living sand that only falls and can't be turned over (luka, 2026-12-25). It drops from Second Law Beyonder
bosses of Sequence 0 and 1 killed by a player.

It has **nothing to cast**, no meter, no bar and no countdown: R passes it by, and everything it does is always on or goes
off by itself. Held in **either hand** it acts in full; anywhere else on you it is **dormant**, at **half** strength. It works
for any Pathway or none; a Second Law player spreads their own Strain through it, 1.5x stronger.

It has two states. **Sneak + right-click** it in your hand: the glass breaks at once. The same again seals it, but only
**30 s** after the last blow given or taken. Tooltip: **Shift** for its powers, **Alt** for its price.

### Sealed

| Power | What it does |
| --- | --- |
| Entropy | every blow or ability an enemy uses within 24 blocks gives it 2 Rot |
| One Way | enemies within 16 blocks can't heal, cleanse or come back from death |
| Living Sand | your hits spread a disease with 4 symptoms |
| Long Fight | a foe you have fought for 20 s slows, at 40 s its gear rusts, at 60 s Old Age starts |
| No Outcome | an enemy ability aimed at you has a 15% chance to do nothing |
| Outbreak | with 4 sick enemies near, all of them jump to Crisis (every 30 s) |
| Collapse | kill the leader of a sick pack and the rest turn on each other |
| Pending Approval | a big hit lands 3 s late, and never if you have moved 10 blocks |
| Equilibrium | below 40% health, your health evens out with the enemies around you (every 60 s) |
| One Virus | a killing blow makes you stand up out of the nearest sick creature at half health (every 5 min) |
| Small Ragnarök | below 25% health with 5 enemies near, everyone rots faster for 15 s, then all at 75 Rot die; bosses only lose health (every 10 min) |

### Unsealed: the Hours

Everything sealed still works, and a fight passes through four **Hours** that never go back. Out of a fight for 30 s, the
count begins anew. The sand, the sky and one line of text say which Hour it is.

| Hour | From | What it adds |
| --- | --- | --- |
| Morning | 0 s | nothing yet |
| Noon | 20 s | Ash Desert, Sand Husks |
| Dusk | 60 s | River's Pace, Obsolete |
| Midnight | 120 s | Certain Death, and the Great Ragnarök may come |

| Power | What it does |
| --- | --- |
| Ash Desert | the ground within 24 blocks turns to ash as you walk (it comes back); enemies on it rot, fire goes out, conjured walls and summons crumble |
| Changing Sand | 8 symptoms and one more each Hour, so nobody is immune; it rides the wind, 4 blocks from one enemy to the next |
| Sand Husks | an enemy that dies sick gets up as a husk of ash that fights for you and infects (6 at most, 60 s each) |
| Hollow Leader | now and then the leader of an enemy pack is hollowed out and fights for you for 15 s (never a boss or a player) |
| River's Pace | time jumps near you: enemies stumble, their casts come late, shots at you sink to a third of their speed |
| Obsolete | what an enemy has used on you three times stops working on you for 60 s |
| Passed Down | half of every filed hit lands on the sickest enemy near instead of you |
| Great Equilibrium | good effects even out too: yours are never fewer than theirs |
| Sand Selves | every 10 new infections shape a second you out of sand (3 at most); a killing blow takes one of them before One Virus is spent |
| Certain Death | after 10 s without landing a blow, your next one can't miss, and a swing at the air finds a foe up to 6 blocks before you. The weak die, the strong are Dying, a boss loses 8% (the same one once in 60 s) and never dies of it |
| Great Ragnarök | at Midnight, Small Ragnarök's trigger brings the great one: 30 s, 48 blocks, a horn at its beginning, middle and end. Die in it and it ends for nothing |

### Living Sand and Changing Sand

**Living Sand** is a disease of the Second Law Pathway (Incubation 8 s, Symptoms 16 s, Crisis 10 s, then immune for 60 s). A blow, a
shot or an ability of yours that really hurts someone gives it to them. It shows in the undead, golems and spirits too.

- **Any other Pathway, or none:** you give the glass's own disease. Nothing of it is yours: it feeds no Colonies, is not saved, and
  leaves everyone 2 s after the glass has left you, and at once when you die, log out or change worlds.
- **A Second Law player** gives their own Strain, 1.5x as strong (1.25x while the glass is only carried).
- **Dormant** the glass's own disease is half as strong.

| Symptom | From | What it does |
| --- | --- | --- |
| Fever | sealed | damage every second |
| Sores | sealed | blows hurt it 10% more and infect whoever is within 2 blocks of it |
| Cough | sealed | it stops for half a second every 4 s |
| Delirium | sealed | mobs swing at the wrong target, a player sees enemies that are not there |
| Fatigue | unsealed | its blows are 25% slower, no sprinting |
| Necrosis | unsealed | half of any healing it gets becomes damage |
| Laziness | unsealed | every 6 s it stands still for 1.5 s, until it is hit |
| Obesity | unsealed | 25% slower, bigger, no full jumps, falls hurt it three times as much |
| Brittle Blood | Noon | critical hits and falls tear 8% of its max health |
| Degeneracy | Dusk | it forgets whom it was hunting and leaves its pack or master |
| Failing Mind | Midnight | it loses one of its abilities |

These are the numbers of the weakest Sequence; all of it is twice as bad in Crisis, and worse the stronger your Sequence is.

**Changing Sand**, once the glass is broken:

- The disease has 8 symptoms and one more each Hour. A Second Law player's own symptoms are never cut: they come first, the list
  above fills them up to 8, and each Hour adds one while the list has any left.
- **In a boss** the last three of the list (Brittle Blood, Degeneracy, Failing Mind) never show, unless they are a Second Law player's own:
  they tore a share of its health with every critical hit, made it forget you, and stopped every shot of the Wither.
- When the glass breaks and at each Hour, everyone already ill has the new form at once, and nobody is immune any more.
- **The wind** carries it once a second from every sick enemy within 24 blocks of you to whoever stands within 4 blocks of it in
  its sight (2 blocks while dormant). It goes through no wall.
- **It spares nobody:** animals and villagers catch it from the sick too. Your side, everyone's pets and befriended mobs do not, unless
  they hunt you. A pet that is not yours can still catch it from your own hit.
- Put in the bag still unsealed it keeps what the Hours have grown. When the fight's count begins anew it is back to 8, and sealed,
  put away, after a death or in another world it is what it was before.
- At most 80 creatures are ill with your disease at once.

Code: `LivingSand`, `ChangingSand`, numbers in `HourglassTuning` part 2, on `Strain.Rule`
([SPELL_KIT.md](SPELL_KIT.md#strainrule-a-disease-from-outside-the-pathway)).

### Time: Long Fight, No Outcome, River's Pace, Obsolete

**Long Fight** counts every foe by itself, from the first blow between you. The count is lost 15 s after the last contact.

| Fought for | What happens to it |
| --- | --- |
| 20 s | it is 30% slower (a boss 15%) |
| 40 s | its gear rusts: over the next 20 s it loses up to 40% of its armour and 25% of its damage (a boss half of that), gear or not |
| 60 s | Old Age starts, as the Second Law Pathway's own: 20 s of losing health, speed and strength, and Rot. Once in a fight, and not again on the same foe within 3 min. A boss loses half as much and never drops dead of it |

- Dormant, each step takes twice as long. It also takes longer the further a foe's Sequence is above yours (2.5 times as long at most).
- When the fight with it is over, or the glass leaves you, all of it comes back: speed, armour, strength, years, and the rust on a mob's
  gear. The Rot stays. A player's gear really wears: a tenth of each piece at most, and never through.

**No Outcome** rolls once for each cast, 15% (7.5% dormant, down to 6% against much higher Sequences). What the roll says goes for all
of that cast: every shot of the volley, every second in its field. Fireballs, beams, booms and thrown potions count as
abilities; blows and arrows never do. Others in the way are still hit.

**River's Pace** (Dusk) reaches 20 blocks. Each second every enemy's speed is drawn anew, from a third to double, and three times in ten it stumbles:
a drawn bow, a raised shield or a wind-up breaks off. Its casts come up to a second late. A boss and a higher Sequence are
jerked and stumble half as much, and nothing slows a God of Decay. Arrows and other shots flying at you, and every bolt of a Beyonder it has hold of, go at a third of their speed, so many fall short.

**Obsolete** (Dusk) counts, for each enemy alone, what it uses on you: an ability, or the weapon in its hand (bare hands and arrows
too). The count starts at Dusk. The third use still works; then that thing does nothing to you for 60 s, and the count begins anew. A line of text says so.
30% of a boss's obsolete attack still gets through, and 15% for each Sequence a foe stands above you, 75% at most. Everything is
new again when the fight is over or the glass is sealed.

Code: `LongFight`, `NoOutcome`, `RiversPace`, `Obsolete`, numbers in `HourglassTuning` part 3, on
[`WhatHit`](SPELL_KIT.md#whathit-what-a-blow-really-was) and [`UseWard`](SPELL_KIT.md#useward-it-does-nothing-to-this-one).

### Downsides

Dormant, each of these is half as strong (or half as often).

1. **One Way for you too:** no natural healing (food, peaceful) while an enemy is within 16 blocks. Potions and spells still work.
2. **Slow start:** 30% less damage in the first 10 s of a fight, the opening blow included.
3. **Aging:** 1 Rot for each minute of fighting, counted over fights, up to 70 Rot. Only a full night's sleep clears it: no rest,
   purifying, golden apple, death or putting the glass away does. A full night means that the world skips to the morning while
   you lie in bed.
4. **Everything decays:** every 60 s one piece of plain food on you turns to rotten flesh (never a golden apple, this mod's
   own food, or food with a name), and what a fight wears off your gear it wears off twice. That extra never breaks an item.

Unsealed as well:

1. **Lost for good:** every time you are saved from death you lose a heart of max health until you sleep a full night
   (never under 5 hearts). Neither death nor sealing the glass gives it back.
2. **No healing at all:** One Way holds you all the time, foes or not: food, potions and anyone's spells. A golden apple's
   Regeneration heals half. It replaces the first downside above.
3. **It spares nobody:** animals and villagers catch the disease from the sick around them (Changing Sand). Your side, pets and
   befriended mobs do not. Their sickness shapes no Sand Self.
4. **Every Hour ages you:** 5 Rot at each new Hour, held like that of Aging.

Rot from the downsides stops at 70, so it never kills by itself. Creative and spectator players are spared the downsides.

### The model

An hourglass turned on a lathe, about eleven pixels tall, held by its middle in either hand and drawn through `HandGear`
(`client/last_hourglass/LastHourglassGear`, `steady()`), in third person for everyone and in your own view. In third
person it stands 10 px tall just in front of the fist, its back post running through it, and is turned back 18 degrees so
that it is upright on the raised arm. In first person it is about 40% of the screen's height, below the crosshair. A left
hand's is the mirror of a right hand's. It is never turned over: the sand falls down the glass's own axis however the hand
moves.

| Part | What it is |
| --- | --- |
| Frame | Two stepped discs of blackened bronze with verdigris in the hollows and worn edges, a clock face on their outer sides (hours 4 to 8 worn away, one hand left), a piece broken out of each rim; three twisted posts, the left one eaten through with a crumb turning in the gap; a thin ring round the neck on two struts |
| Glass | Two bulbs cut into 16 curved shards each. Whole, the seams are its cracks, glowing brightest round the one chip that is missing from the upper bulb |
| Sand | Ash grey. A sinking body with a funnel above, a falling thread, a heap below with the slope of loose sand. Its skin creeps and shivers, sick green glints wake in it, and now and then a face or a hand pushes up just under it and sinks back |

| State | What changes |
| --- | --- |
| Sealed | The glass is whole though cracked; the level only breathes (94% of full height, 1.8% up and down) |
| Unsealed | The glass bursts along its own cracks: the shards swing out a little too far and back, then hang rocking in the air; the teeth in the discs' collars stay. Three ribbons of sand wind round the frame, thin threads hold the shards, the sand stands free |
| The Hours | The sand above stands at 100% of its height in the Morning, 70% at Noon, 42% at Dusk, 0 at Midnight; what is gone lies in the heap (by volume). At Midnight the heap burns in its cracks |
| Sealed again | The shards drift inward for 1.5 s and snap home (only a look: it is sealed at once) |
| Ragnarok | The sand falls 4.5 times as fast, embers open in the heap, ash and sparks rise off it (sealed or not) |

- **The stack says what it looks like** (`HourglassLook`, server and client), so every player sees the same hourglass:
  `custom_model_data` float 0 = the Hour (0 to 3), flag 0 = unsealed, 1 = Ragnarok running, 2 = being sealed, 3 = the heap
  burns (Midnight or Ragnarok). The server repaints every hourglass a player carries twice a second; call
  `HourglassLook.mark(player)` where a state changes to show it at once. The states come from `HourglassLook.Hooks`
  (`HOUR`, `UNSEALED`, `RUNNING`, `SEALING`), set in `HourglassWiring`. On the ground it shows only whether it is broken.
- **The shapes** are plain Java, no game classes: `HourglassShape` (frame, look, where it sits in the hand),
  `HourglassGlass`, `HourglassSand`, and `HourglassMotion`, which eases one holder's hourglass from look to look, the same
  at any frame rate. 3170 faces sealed and 3474 at the most; one takes about half a millisecond a frame to build.
- **Everywhere else:** `items/last_hourglass.json` shows an animated icon in the inventory (24 frames) and a 3D model when
  it is dropped, in an item frame or held by a mob, each in three versions: sealed, unsealed, burning. Menus use
  `textures/gui/last_hourglass/hourglass.png` (32 x 32).

Tricks worth copying for glass:

- **A bright rim from every side, without knowing the camera:** thin fins stand on edge between the glass's two skins,
  one along each upright line of corners. Straight on they can't be seen; where the bulb curves away they face you and pile
  up.
- **Clear means clear:** the game skips texture spots fainter than a tenth. Leave most of a pane under that and only its
  streaks and edges are drawn, so it never hides what comes after it.
- **Translucent faces are sorted by their middles:** keep what is inside the glass further from it than about half a
  face, or the glass is drawn first and hides it. `preview.py ... check` measures how much is lost (under 0.4% here).
- **Glow behind glass may be hidden** (HandGear draws the glow after the rest), so embers and glints are painted into both.

Assets: `tools/model_gen/last_hourglass/hourglass.py` (the 256 x 256 in-hand texture, the 128 x 128 item texture, the
icons, the item models). `preview.py` with `HourglassDump.java` draws `sealed`, `unsealed`, `in-hand` and `icon` sheets by
the game's own rules. Plain-Java check: `tools/tests/LastHourglassShapeTest.java` (javac line in its header).

### Looks and sounds

Every moment of the hourglass has one method in `last_hourglass/HourglassFx` (server side; null, a creature of another world or a call on the client does nothing). The part whose moment it is calls it once; the look only shows what happened and never changes anything.

```java
HourglassFx.hourTurns(player, hour);            // 0 Morning, 1 Noon, 2 Dusk, 3 Midnight: the clock on the ground, the tolls, the sky
HourglassFx.outbreak(player, sick);             // lists are cut at 16
HourglassFx.equilibrium(player, foes, great);   // BEFORE the health changes: the pillars start as high as everyone's health is
HourglassFx.huskRises(player, husk);            // once it is in the world; huskCrumbles(husk) just before it is removed
```

It is a relative of the Second Law Pathway's looks, made of its own things: grey sand with a faint living glint, old glass, black bronze, clock hands. Ember is kept for Midnight, Ragnarok and Certain Death, warm light for a night's rest.

| Moment | What is seen |
| --- | --- |
| Unsealing, sealing | the bulbs crack and fly apart, sand runs free / the pieces hang round you and drift home, and click shut |
| A new Hour | a clock of sand 12 blocks wide rises out of the ground; the toll throws its worn hand a quarter further; one, two or three waves of sand, one for each toll |
| Outbreak, Collapse | sand climbs all of them and bursts in the same moment / a pillar falls in where the leader fell, and red-brown streaks run between the pack |
| Hollow Leader | a black hole right through its breast, sand running out of it |
| Long Fight | a small clock over the foe: it ticks slower and slower, is stuck in rust, falls to pieces while sand climbs the foe's legs |
| No Outcome, Obsolete | seals of sand: an arrow that arrives nowhere, a broken sword struck through |
| A filed hit | a sheet pressed out of sand goes up under a small running hourglass; it bursts over you, or the sheet blows away |
| Equilibrium | a pillar of sand beside everyone runs to the same height |
| One Virus | you fall in where you fell, run over the ground as sand, and arms of sand open round the host |
| Certain Death | a black clock hand comes down through the target onto a dial with ember in its cracks |
| Ragnarok | horn in the sky (Great: three calls, the last one breaks it), falling ash, burning pieces, wind; at the end everything is drawn in and goes out over the land |
| Lost heart, a night's rest | a heart of sand cracks and falls / gathers again in warm light |

Only the holder sees and hears `certainDeathReady`, `slowStart`, `slowStartOver`, `ages`, `noHealing` and `spoils`.

**Bounds.** Frequent moments are 2 to 12 grains, once in 6 to 30 ticks for one creature and 4 to 16 in one tick for all of them. No call sends more than 300 particles and 40 models. A Great Ragnarok is about 2 particles a tick for each viewer.

**The sky** (`HourglassSky`): Noon a white, dry haze, Dusk rust, Midnight dark as ash with the last light behind dunes and broken towers round the whole horizon, Ragnarok darker with falling ash and wind. The holder sees it and whoever is within 48 blocks. It is `FogVeil` and one model, renewed once a second, so it lifts within two seconds whatever happens: the end of the fight, sealing, death, logout, another world, walking away. No bar and no countdown.

**Bodies of sand**: Sand Selves and Sand Husks wear `combat/SandBody` (docs/SPELL_KIT.md). `selfRises` and `huskRises` put it on (on the likeness, if the mob wears one, whose copied armour is taken off), the crumbling methods take it off.

Joined in `HourglassWiring`, part 9.

To look at it: `/hourglassfx <name>` (game masters; TAB lists every moment, `all` runs through them). Models and the sand textures: `python3 tools/model_gen/last_hourglass/fx.py [--sheet out.png]`. Tests: `last_hourglass_fx_*` (`-PonlyTests=last_hourglass`).

### Sounds

54 events `last_hourglass.<name>` (64 files, mono 44.1 kHz, about 1.5 MB), all made from scratch by `tools/model_gen/last_hourglass/sounds.py`
(`--only a,b` makes some of them again): dry sand, old glass, a cracked bell. In code: `ModSounds.lastHourglass("sand_catch")`; a new one
needs its name in the script and in `ModSounds.LAST_HOURGLASS`. They fade like any other sound: 16 blocks at volume 1, 64 at volume 4.

| Moment | Names (seconds) |
| --- | --- |
| The glass | `glass_cracks` (3.4, bursts at 0.42), `glass_mends` (2.6, rings at 0.62), `mending` (3.5, soft), `mending_breaks` (1.3) |
| The Hours | `hour_noon` (4.3, one toll), `hour_dusk` (5.8, tolls at 0 and 1.7), `hour_midnight` (9.2, tolls at 0, 2.3 and 4.9), `hours_end` (2.6) |
| The disease | `sand_catch` x3 (0.4), `sand_wind` x3 (0.9 to 1.2), `sand_changes` (1.6), `outbreak` (2.4, breaks out at 0.52), `collapse` (2.7, they turn at 0.78), `hollowed` (2.3) |
| Husks | `husk_rises` (2.1, on its feet at 0.8), `husk_crumbles` (1.2) |
| Long fights and time | `long_slow` (1.9), `long_rust` (1.6), `long_age` (3.8), `no_outcome` (1.1, cut dead at 0.62), `river_jump` (1.6, jumps at 0.64), `shot_sinks` x3 (0.7), `obsolete` (1.4) |
| One Way and the ash | `one_way` x3 (0.4), `ash_step` x3 (0.15, very quiet), `ash_fire_out` (0.9), `ash_crumble` (1.5) |
| Filed hits and balance | `filed` (1.1, stamped at 0.34), `filed_lands` (1.1, lands at 0.13), `filed_dropped` (1.5), `passed_down` (1.0, lands at 0.46), `equilibrium` (3.1, level at 1.5), `great_equilibrium` (5.2, level at 2.6) |
| Saves | `one_virus` (2.3, gives at 0.45), `self_rises` (1.6, stands at 0.85), `self_blow` (1.0), `self_crumbles` (1.5), `heart_lost` (1.7) |
| The end | `ragnarok_small` (5.9), `horn_begin` (5.2), `horn_middle` (5.1), `horn_end` (5.8, breaks at 3.06), `ragnarok_wind` (6.0, loops without a seam), `ragnarok_ends` (5.7, falls at 0.9), `ragnarok_takes` (1.5), `ragnarok_stops` (3.0) |
| Certain Death | `certain_ready` (3.5, the last beat at 1.8), `certain_death` (2.6, strikes at once) |
| Prices | `slow_start` (0.9), `slow_over` (1.3), `ages` (1.7), `no_healing` (0.5), `spoils` (1.1), `rested` (4.3, the only warm one) |

Every number, how they add up and what the balance pass changed: [LAST_HOURGLASS_TUNING.md](LAST_HOURGLASS_TUNING.md) (`HourglassTuning`). Code: `item/artifacts/uniqueness/last_hourglass/`; the parts
join in `HourglassWiring`. Tests: `-PonlyTests=last_hourglass`.
Outbreak, Collapse, Hollow Leader and Sand Husks in full: [LAST_HOURGLASS_HUSKS.md](LAST_HOURGLASS_HUSKS.md).

## The Fate Spindle (Uniqueness)

**Item id:** `circle_of_inevitability:fate_spindle`

```text
/give @s circle_of_inevitability:fate_spindle
```

The Uniqueness of the **Eternal Edict** Pathway ([ETERNAL_EDICT.md](pathways/eternal_edict/ETERNAL_EDICT.md)): a spindle wound
with faintly shining threads, a closed eye carved into its head (luka, 2026-12-25). It drops from Eternal Edict Beyonder bosses of
Sequence 0 and 1 killed by a player.

Held in **either hand** it is awake. Anywhere else on you it is **dormant**: half strength, and R does not reach it. It works for
any Pathway or none; for an Eternal Edict player everything it does is 1.5x as strong.

| Do | What happens |
| --- | --- |
| **R** | casts the ability you picked |
| **Sneak + R** | opens the list of its abilities (those that need the open eye are grey while it is sealed) |
| **Sneak + right-click** in hand | opens the eye at once; the same again closes it, but only **30 s** after the last blow given or taken |

It has no meter. Tooltip: **Shift** for its powers, **Alt** for its price.

### On R: sealed and unsealed

| Power | Wait | What it does |
| --- | --- | --- |
| **Fate Symphony** | 15 s | Hold R for 3 s at a creature within 24 blocks: two phrases, then its fate is played back at it. The wounded take 15 and half of the health they miss (a boss 8% at most, a player 35%), harmful effects get a level worse and last longer, anyone else has ill luck or loses their mind. A thread of it. Let go early: a last chord |
| **Fate Prying** | 40 s | For 20 s a thread runs from every mob within 32 blocks to what it goes after, red when that is you. Only you see them. A thread of up to 5 enemies in view |
| **Words of Fate** | your silence | Within 24 blocks it freezes in fear for 5 s (a boss half as long). Then you are silent for 20 s, whatever you do |
| **False Death** | 60 s | You drop dead. A body of yours is hunted in your place and takes all that is harmful on you; you walk away unseen and quick for 15 s, or until you strike |
| **Fatebender** | 45 s | You and a creature within 24 blocks change places in health share and in effects. A boss or a player moves 15% at most, and nobody dies of it. Costs health and debt |
| **Fate Weaving** | 5 s | Look up to 64 blocks away and choose its fate: the sky falls on it, it catches fire, lightning finds it. Unsealed also: the ground takes it, its power fails, its heart stops. It comes true within 10 s. A boss loses 8% at most to each. Costs health and debt |
| **Web of Fate** | 20 s | Up to 6 enemies within 24 blocks are tied for 20 s: when one is hurt, the others take 40% of it too (unsealed 55%, a boss half of that). Unsealed, a fate woven into one is woven into all. Costs health and debt |
| **Blade of Fate** | 25 s | 24 blocks: 80 damage past armour, 10% more for each thread you hold of it, every buff and ward gone, no healing for 10 s. The blade is raised first and lands 0.4 s later. A boss loses 12% at most |
| **Set the Anchor** | none | Free. One anchor, in any world, on firm and safe ground: Eternal Life brings you back to it |

### On R: only while the eye is open

| Power | Wait | What it does |
| --- | --- | --- |
| **Write an Edict** | 20 s | Who + when + then is law within 48 blocks for 60 s, three at once. It binds whoever is within 16 blocks, sees you or is hunting. One for everyone is a third stronger and binds you too. Broken three times by the same foe, the Judge's blade falls on it (on one boss once in 20 s). Costs debt |
| **The Last Edict** | 10 min | Uses 5 threads of one creature and names its end. After 30 s it dies (a boss loses 30%), sleeps for 60 s, leaves the world for 60 s, serves you for 3 min, or is forgiven. Undone by your death, by your word, by closing the eye, by putting the spindle away or by leaving the world |
| **The Fork** | 60 s | Marks the moment; within 10 s press again and you are back: place, health and effects. What you did to your enemies stays. A killing blow meanwhile takes the fork by itself, once every 5 min |
| **Scar the Past** | 30 s | For 60 s it has a quarter less health (a boss 12%), and hits from behind do half as much again. Costs health and debt |
| **Tangle** | 20 s | Tied to another enemy for 20 s, what one does the other suffers (60 a blow at most). Or tied to the next death within 24 blocks of you: it dies too, if what died was at least half as great; a boss loses 12% at most. Costs health and debt |
| **Grand Symphony** | 60 s | Four movements in 12 s for everyone within 24 blocks while you walk: 5, 8, 12 and 30 damage, and the fates that wait in them wake. The woman who leads gives it her colour: threads and healing, weaves, or judgement. Costs debt |
| **New Fate** | 4 min | One of three futures, lived for 2 min with its gift and its price, or until the eye closes |

### By itself

| Power | What it does |
| --- | --- |
| **Fate Sensation** | a sound and a shiver about 1 s before a hit that would take a quarter of the health you have left |
| **Danger Premonition** | what is aimed at you within 24 blocks glows, for you alone |
| **Eternal Life** | killed, you are out of the world for 10 s and come back at your anchor (without one, where you died) with half your health and everything you had. Every 20 min |
| **Read Ahead** (unsealed) | a blow from someone you hold a thread of uses one up and misses, at most every 3 s |
| **Fated Meeting** (unsealed, in the hand) | a foe that flees with your threads on it is brought back before you for one thread, from up to 64 blocks. Never a boss |
| **Prepared Death** (unsealed) | a killing blow kills a false you: you stand elsewhere with a third of your health, unseen for 6 s. Every 5 min |

A killing blow is answered by The Fork, then Prepared Death, then Eternal Life; one blow spends one of them. Threads: you hold 5 of each
creature sealed and 9 unsealed, 3 and 5 while the spindle is only carried.

### Unsealed: the three women

Three women stand behind you and one leads. Who leads changes only when her work is done.

| Leads | Her gift | Her work |
| --- | --- | --- |
| **The Gatherer** (no arms) | a small River of Fate goes with you, 24 blocks: a foe in it gives up a thread every 2 s and drifts where you look, you and your friends heal 1.5 a second | 9 threads gathered |
| **The Weaver** (no eyes) | each of your blows has a 35% chance to sew a random weave into the foe, 3 in one | 5 weaves come true |
| **The Judge** (no head) | her blade is in your hand: each blow goes half past armour, cuts one blessing or ward, and ends what is left below 10% (a boss 4%) | 3 judged: killed, or a boss brought down 15% |

Each full round makes every gift 15% stronger, five rounds at most, until the fight ends.

In full: [threads and sight](FATE_SPINDLE_SIGHT.md), [the Turning](FATE_SPINDLE_TURNING.md), [the Edicts](FATE_SPINDLE_EDICTS.md),
[escaping death](FATE_SPINDLE_SAVES.md), [music and bending](FATE_SPINDLE_MUSIC.md), [looks and sounds](FATE_SPINDLE_LOOKS.md).

### Downsides

Dormant, each of these is half as strong (or comes half as often); only Dreamless is whole. For an Eternal Edict player they are no
heavier than for anyone else. Creative and spectator players are spared them.

1. **Fate Debt** (0 to 100): a fate adds 6 (9 when it is woven into a whole Web), a Web, a Tangle and a Scar 10, Fatebender 12, the Grand Symphony 8. A counter
   shows what you owe. At 100 Fate collects within 60 s: **60% of your health**, every thread you hold, and 30 s in which nothing
   goes right. It never kills, half of the debt is left after it, and whatever you still ask of a full debt brings it nearer. The time runs only
   while the spindle is in your hand.
   **Kills pay it back:** a boss 60, a Beyonder of about your Sequence or stronger 30 and more, a weaker one 8, plain enemies 1 to 15 each but
   no more than 20 a minute together. Animals and your own servants pay nothing. A full night's sleep with the spindle put away pays 50, a
   death leaves half.
2. **Fate's Backlash:** the same powers cost **health** when you cast them: a fate 3, Fatebender, a Web, a Tangle and a Scar 4. A fate and Fatebender cost
   twice as much on a boss, and up to half as much again far off. Then you wither for 4 s. Neither can kill you, and with too little health left the power does
   not go off (Fatebender does, and you owe 6 more).
3. **Dreamless:** you can't sleep while the spindle is on you.
4. **Blind Musician:** every 60 to 150 s the world goes dark for 4 s, and you see 3 blocks.

Unsealed as well:

1. **All of the debt twice as fast**, and each Edict you speak adds 8 to it (16, then).
2. **The law binds its writer:** an Edict for everyone holds for you too. Breaking your own brings its answer and costs 15% of your health; the third time it comes
   undone.
3. **Torn threads:** every time the Backlash is paid for a power, half a heart of max health goes with it. Only a full night's sleep with the spindle put away
   gives it back, not death and not the seal. Five hearts are always left.
4. **Eyeless:** while the Weaver leads you see 16 blocks far, and whoever lives beyond is an outline (up to 48).
5. **Fate notices:** from 50 debt on a **Fated Hunter** comes every 3 to 6 minutes, a Beyonder of the spindle's own Pathway as strong as you are.
   It leaves after 3 minutes, or when you owe less than 25. Its death pays 35.
6. **The eye closes only 30 s after a fight.**

Free, whatever you owe: Fate Symphony, the Blade of Fate, Fate Prying, Words of Fate (you pay them with 20 s of silence), False Death, the anchor, The Fork, New
Fate, The Last Edict (five threads), being saved from death, and everything the three women give.

Code: `FateDebt`, `Backlash`, `Dreamless`, `BlindMusician`, `Eyeless`, `FatedHunter`, `Edicts.BindsWriter`; a power pays through the first two (`SpindlePrices`).

Every number, how they add up and what the balance pass changed: [FATE_SPINDLE_TUNING.md](FATE_SPINDLE_TUNING.md) (`SpindleTuning`). Code: `item/artifacts/uniqueness/fate_spindle/`; the parts
join in `SpindleWiring`, the abilities in `SpindlePowers`. Tests: `-PonlyTests=fate_spindle_*`, and because shared code was touched `blade_of_fate`, `deeds_*` and `last_hourglass`.

### The spindle in the hand

A drop spindle twenty pixels tall, held by the grip under its eye in either hand and drawn through `HandGear`
(`client/fate_spindle/FateSpindleGear`, `steady()`), in third person for everyone and in your own view. In third person it is 17 px tall
just before the fist, a little tipped; in your own view it stands low at the side, all of it but its point on the screen. A left hand's
is the mirror of a right hand's.

| Part | What it is |
| --- | --- |
| The eye | An almond of dark violin wood in a frame of silver (a cord along its crest, leaves on its slope), on two scrolls, a spindle's little hook on top. A line of silver runs along the upper lid's edge. A second eye is carved in its back; that one never opens |
| The shaft | Whittled, a little crooked, between silver collars; one thread climbs it and goes on into the stitches of the eye |
| The cop | Pale thread wound crosswise, every strand its own face; a glint runs along one now and then |
| The whorl | A turned disc with the fourteen letters of fate in a ring, a silver cord round the rim and eight pins |
| The point | Four-edged near-black iron |

| State | What changes |
| --- | --- |
| Sealed | The lids are sewn shut with the spindle's own thread; everything is wound tight. Whatever lies under the lids moves now and then |
| Unsealed | The stitches hold, tear at tick 9 (with the sound) and hang from the lids as lashes; the eye opens a little too wide and settles, looks about and blinks; the threads come off end first and float, most of them to the outer side. The whorl turns |
| The Gatherer leads | A river-blue iris; drops run down the threads and fall from the point |
| The Weaver leads | A blind eye; a small cloth with an eye in it grows off the cop, over and under |
| The Judge leads | A pupil like a spindle in a thin red ring; one thread turns black and hangs plumb, the iron is drawn out into a blade with red edges |
| A fate is played | Every loose thread is a string from the collar to a pin of the whorl, and trembles |
| Being sealed | The whorl spins the other way, fast, and winds the thread back on while the eye sinks shut (56 ticks, only a look) |

The eye notices who stands before it within 14 blocks, and in your own hand it glances where you turn. When another woman takes the
lead it blinks, and opens as hers.

- **The stack says what it looks like** (`FateSpindleLook`, server and client): `custom_model_data` float 0 = who leads (0 nobody, 1 to 3), flags
  0 unsealed, 1 being sealed, 2 played, 3 to 5 the Gatherer, the Weaver, the Judge leads. Repainted twice a second; `FateSpindleLook.mark(player)`
  shows a change at once. The states come from `FateSpindleLook.Hooks` (`UNSEALED`, `SEALING`, `LEADS`, `PLAYING`), set in `SpindleWiring`.
- **The shapes** are plain Java: `SpindleShape` (body, where it sits in the hand), `SpindleEye`, `SpindleThread`, `SpindlePen` (how a thread is
  drawn along a line of points) and `SpindleMotion` (how one holder's spindle gets from look to look, the same at any frame rate). 4100
  faces sealed, 4950 at the most, 3000 at the most from 20 blocks on. Thread that lies still is built once and kept: a sealed one takes about 0.45 ms
  a frame, an unsealed one 1 ms (the hourglass 0.8 on the same machine).
- **Everywhere else:** `items/fate_spindle.json` shows an animated icon in the inventory (32 x 32, 24 frames; one sealed, one unsealed, one for each
  woman) and a 3D model when it is dropped, in an item frame or held by a mob (sealed, unsealed). The sixteen abilities have pictures of their own,
  `textures/gui/fate_spindle/<id>.png`: wood under a shut eye for the sealed ones, water under an open one for the others.

Two things worth copying: **a thread is carried along its line without turning round it** (`SpindlePen.cord`), so it never flips over or pinches
whichever way it bends; and **nothing the world lights is half see-through**, so the game has nothing to sort wrong (`preview.py ... check`: 0.2% at
the worst, while it is played).

Assets: `tools/model_gen/fate_spindle/spindle.py` (textures, icons, item models) and `icons.py` (what R casts), both with the Pathway's own kit;
`preview.py` with `SpindleDump.java` draws `sealed`, `unsealed`, `in-hand` and `icon` sheets by the game's own rules. Plain-Java check:
`tools/tests/FateSpindleShapeTest.java` (javac line in its header): no thread begins in the air or runs through the arm, the iris changes only
behind closed lids, and more.

## Suppressing downsides

Beyonders of the **Darkness** (Darkness) and **Death** (Death) Pathways hold back what sealed
artifacts do to them, and so does **The Unlit Road**. The stronger the Beyonder, the more:

| Source | Suppressed |
| --- | --- |
| Darkness or Death, Sequence 9 .. 0 | 10% at Sequence 9, 5% more for each Sequence above, 55% at Sequence 0 |
| The Unlit Road | 30% worn, 12% carried in the inventory; never its own downsides |

Sources stack (1 - (1-a)(1-b)), up to **85%**: some of the price is always paid.

**The Unshadowed Halo Helm** is the one exception: while you wear it, **no sealed artifact's downside touches you at
all** (every uniqueness, the storing artifacts, the Monocle and the Sun Brooch), just as in creative. Their powers
still work. A uniqueness's corruption still grows while you wear it, so its stronger powers still wake, but it cannot
take root in you; the Night's debt gives back its lost hearts while the helm is on, and taking the Unbroken Circle off
does not break the circle. It is `Suppression.complete(player)`, which `Wielder.exempt` and `Bearer.exempt` ask. Suppressed, an artifact's
downsides run fewer of their seconds (clocks, meters and lingering effects slow down by that share), corruption,
heat and the Monocle's lost time grow by the share left, the Unlit Road's demands come more rarely, and a refusal or
price (a swallowed input, a closed menu, no sleep, a blocked or twisted cast, a cost per cast) fails with the
suppressed share as its chance.

Everything is in `item/artifacts/Suppression.java`. A new Pathway is one line there (`PATHWAYS.put(...)`), a new
uniqueness that suppresses adds `.suppresses(share)` to its declaration, and any other source calls
`Suppression.source(...)`. A new artifact's downsides read it through `Suppression.dilate / scale / chance / resists`
(the uniqueness and storing frameworks already do). Tests: `./gradlew runGameTestServer -PartifactTests`.

## Adding another artifact

The reusable implementation is in `item/artifacts/`:

| File | Responsibility |
| --- | --- |
| `SealedArtifactItem` | Shared right-click checks, fixed server cooldown, item properties/lore and saved state. |
| `SealedArtifacts` | Once-per-second inventory/equipment discovery; deduplicates by item type. |
| `SunBroochItem` | This artifact's power, visuals and heat rules. |
| `SealedArtifactGameTests` | Real-server tests for powers, gating, cooldowns, inventory effects and allies. |

1. Subclass `SealedArtifactItem`. Pass registered item properties, a unique artifact id, a cooldown
   in ticks and translated tooltip keys to its constructor. All artifacts automatically stack to one,
   resist fire as item entities and receive static tooltip lore.
2. Implement `activate(ServerLevel, ServerPlayer, ItemStack)`. Return `true` only after activation
   succeeds. The base starts the fixed cooldown and client cooldown overlay afterward. Return `false`
   on a refused cast; do target/payment checks before mutating state. Use `player.isShiftKeyDown()`
   inside the override if an artifact needs an alternate action.
3. For a carrying drawback, override `carriedTick(ServerLevel, ServerPlayer, boolean carried)`.
   It runs once per second per player for every registered artifact type. It also runs with
   `carried == false` so lingering drawbacks can recover. Handle creative/spectator exceptions in
   that override. It may run before the player has ever owned the artifact, so absent/default state
   must do nothing harmful.
4. Use `state(player)` for an artifact-specific mutable `CompoundTag`. This data is already namespaced
   by artifact id and lives in `ServerPlayer.PERSISTED_NBT_TAG`; no new global player map or clone
   event handler is needed. **Reserve `ready_at` for the base cooldown.** Store your own fields under
   other names. Do not store player references in static fields.
5. Register the item in `ModItems` using `properties(name)`, then add `items/<name>.json`,
   `models/item/<name>.json`, `textures/item/<name>.png` and translated names/tooltips in `lang/en_us.json`.
   `SealedArtifacts` discovers the subclass automatically; the Sealed Artifacts creative tab includes
   every registered subclass automatically as well. No extra ticking/tab registration is needed.
6. Reuse `Spells` targeting/ally/damage helpers instead of inventing another relationship system.
   Add an entry to this file describing acquisition, targeting, costs, drawbacks and containment.
   Add focused real-server tests for the new gameplay.

### Ability-storing, tiered artifacts (like Creeping Hunger)

`item/artifacts/storing/` is a framework for artifacts that store abilities taken from kills, with tiers
and downsides. A new one is a single declaration, with no new item class or event code:

```java
public static final StoringArtifact MY_RELIC = StoringArtifact.create("my_relic", "My Relic")
        .tier(AbilitySlots.of(3, 7))                         // tier 1: three slots, Sequence 7 or weaker
        .tier(AbilitySlots.of(1, 5).and(3, 7))               // tier 2: one up to Sequence 5, three up to 7
        .tier(AbilitySlots.any(6))                           // tier 3: six of any Sequence
        .chooseOnKillFrom(2)                                 // tier 2+: the bearer picks what to take
        .picksPerKill(1, 1, 2)                               // optional: how many per kill, by tier
        .cooldown(sequence -> 20 * (10 - sequence))          // optional, ticks per cast by Sequence
        .topTierCooldown(30)                                 // optional: last tier's cooldown (ticks, or by Sequence); tiers between slide to it
        .drawback(new FeedOrDieDrawback(1, 24000, 3))        // each downside from some tier,
        .drawback(new AggroDrawback(2, new int[]{0, 6, 10}, 3))   // values indexed by tier
        .effects(new StoringArtifact.Effects() { ... });    // optional particles/sounds
```

Register it in `ModItems` with `MY_RELIC.register(ITEMS, name -> properties(name).rarity(Rarity.EPIC))`;
that creates `my_relic_1`, `my_relic_2`, ... Then add for each tier `items/` and `models/item/` JSON and a
texture, the lang keys `item.circle_of_inevitability.my_relic_<tier>`,
`tooltip.circle_of_inevitability.my_relic.power` and `.containment`, and a damage type
`data/circle_of_inevitability/damage_type/my_relic.json` with its `death.attack` message (drawbacks that
hurt the bearer use it). The tooltip lists the slots and that tier's downsides by itself.

| Piece | Responsibility |
| --- | --- |
| `StoringArtifact` | The declaration: tiers, slots, choose-from tier, picks per kill, cooldowns, drawbacks, effects, lore, registration. |
| `StoringArtifactItem` | Shared item: casting the selected ability, the select/discard/devour/replace lists, feeding on kills. |
| `AbilitySlots` | Slot caps per tier and the fit check (the strongest ability takes the tightest slot that accepts it). |
| `StoredAbilities` | The abilities saved on the stack (catalog ids), selection, add/replace/remove. |
| `ArtifactDrawback` | The downside interface: `second`, `killed`, `cast`, `blocksCast`, `cleansed`, `bearerDied`. |
| `FeedOrDieDrawback`, `CorruptionDrawback`, `AggroDrawback`, `BloodThirstDrawback`, `DisorientationDrawback` | Ready-made downsides with per-tier strengths. |
| `StoringArtifacts` | Events: kills, the bearer's death, cleansing. |

Tiers of one artifact share one family id: saved state and cooldown are per player and family, and
only the highest carried tier receives the once-per-second carrying tick (`SealedArtifactItem.rank()`).
The pickers use `menu/AbilityList`, a generic scrollable list that any feature can open (it never overlaps,
however many rows): `AbilityList.create(id).title(...).maxPicks(n).row(icon, name, detail)...onPick((player,
picks) -> ...).open(player)`. With `maxPicks(1)` a click picks; above that rows are ticked and confirmed.
The server re-checks every answer (count, duplicates, locked rows), so `onPick` only sees valid picks.

A new downside implements `ArtifactDrawback`, keeps its values in `Bearer.state()` under its own key
names, and reads its per-tier strength with `bearer.at(values)`.

### Uniquenesses (like the Red Priest)

`item/artifacts/uniqueness/` is a framework for tier 6 artifacts that lend a whole Pathway and corrupt their
bearer. A new one is a declaration in one file:

```java
public static final Uniqueness MY_UNIQUENESS = Uniqueness.create("my_uniqueness", "The Name")
        .pathway("Red Priest")                                    // lends every catalog ability of this Pathway
        .power(UniquePower.of("my/power", "Name", "my/icon", 2, 20 * 3, "Description", MyAbilities::cast))
        .level("Low", 0, 0xD8B060).level("High", 50, 0xE8452A)  // corruption levels: name, from, colour
        .gate(sequence -> sequence <= 2 ? 1 : 0)                 // level needed by Sequence
        .noReturnFrom(1)                                         // bound from this level (optional)
        .corruption(1 / 8.0, sequence -> .1, .5)                 // per second carried, per cast, faded per second away
        .cooldown(4).damageTaken(.1f).damageDealt(2f).killHeal(1f)   // all optional
        .weapon(12, -2.6f, 1.5f)                                 // optional: damage, speed, extra reach
        .spear()                                                 // optional: held and stabbed like a vanilla spear
        .hudIcon("my/corruption")
        .drawback(new HuntedDrawback(1, new int[]{0, 24}))       // values indexed by level
        .effects(new Uniqueness.Effects() { ... });              // optional particles/sounds
```

The four with a Pathway and a meter (the Red Priest, the Justiciar, the Black Emperor, the Death Lantern) share
one meter, declared in one call (`uniqueness/StandardMeter`): four levels from 0, 25, 50 and 75, Sequence 0 needs
the last and Sequence 1-2 the third, bound from the last, 1/8 a second carried, .5 / .25 / .1 / .05 per cast,
.5 faded a second away, a cast every 0.2 s. It replaces `.meter/.level/.gate/.noReturnFrom/.corruption/.cooldown`:

```java
        .standardMeter("Law", new String[]{"Statute", "Verdict", "Sentence", "Absolute"},
                0xC9A24B, 0xF0D68C, 0xE07050, 0xFFF3D0)
```

`u.is(stack)` asks whether a stack is this uniqueness, `u.wornBy(player)` / `u.wornStack(player)` whether it is
worn in its slot.

A downside that ends things at a full meter (final conquest, the final verdict, the Emperor's Mausoleum, eternal
sleep) runs on `uniqueness/DoomClock`: it counts on the HUD, warns at 60/30/10 s, lets kills buy time and calls its
end; `Wielder.killOutright()`, `DoomClock.takeAway(w)` and `DoomClock.tellNearby(w, news)` cover the usual end.

```java
    private final DoomClock clock = DoomClock.of(CLOCK, "my_end", "My end", 0xFF3020, 180)
            .starts(w -> w.player().sendSystemMessage(Component.literal("Three minutes.")))
            .warns(left -> Component.literal(left + " seconds left."))
            .ends(w -> w.killOutright());           // .endsOnce() if the end takes a while; .pausedWhile(...) to hold it
    public void second(Wielder w) { clock.second(this, w); }
    public void killed(Wielder w, LivingEntity victim) { clock.buy(w, 10); }
    public void died(Wielder w) { clock.stop(w); }
```

More options, used by the Black Emperor:

```java
        .pathway("Duke Of Entropy", 3, 6, 7)               // keys 3, 6, 7 open wheels: lend their entries; other keys as themselves
        .lendsToo("mythical_form", "raise_a_mausoleum")          // entries that are .notCopyable() for everybody else
        .worn()                                                  // a helmet-slot item (a crown); the Uniqueness key (R) casts it
        .meter("Disorder")                                       // what the corruption is called on the HUD and in messages
        .damageDealt(.5f, 3f, .6f).damageTaken(.05f, .4f, 2f)    // rolled per hit instead of flat (min, max, skew)
        .boon(new LoopholeBoon(20 * 120, 20 * 10))               // a power beyond the lent abilities
        .power(UniquePower.choosing("my/pick", "Name", "my/icon", 1, 20 * 40, "Description",
                (player, level, done) -> openMyList(player, done)))  // asks first: counts as cast only when done.run()
```

`Uniqueness.Effects` also gives every shared boon and downside its look: `paid`, `couldNotPay` (the tribute),
`decayed` (entropy), `cheatedDeath` (the loophole), `refusedTarget` (hierarchy). Each has a plain default; override the
ones you want (the Black Emperor sends them all to `BlackEmperorFx`).

A worn one needs its model in `client/uniqueness/UniquenessClient.WORN_MODELS` (one line) and an
`equipment/<id>.json`. Boons live in `uniqueness/boons/` (real bribery, the loophole, distorted contracts, hierarchy,
their order); a new one implements `UniquenessBoon` (`second`, `interact`, `savesFromDeath`, `refusesTarget`,
`deflects`, `struck`, all optional) and works while the uniqueness is carried or bound. Prices are paid in
`uniqueness/Valuables` coins. The Fallen Court (`FallenCourtier.rise`) can be raised by anything, demanding or hostile.

Register it with `MY_UNIQUENESS.register(ITEMS, properties("my_uniqueness").rarity(Rarity.EPIC))`, then add the
item and model JSON, the lang keys (`item...`, `tooltip...<id>.power`, `.containment`) and a damage type named
after the id. Ready-made downsides live in `uniqueness/drawbacks/` (shadow soldiers, provoker's aura, war never
rests, blood price, burning blood, hunted, whispers, the storm, lose yourself, final conquest, and the Black
Emperor's tribute, loopholes, distorted intent, avarice, lawless, the Fallen Court, entropy, disorder of the mind,
abolished, the law catches up, the Emperor's Mausoleum); a new one implements `UniquenessDrawback`, whose hooks
(`second`, `cast`, `blocksCast`, `distort`, `piercesProtection`, `lethalHit`, `failsTotem`, `refusesToss`, `ate`,
`killed`, `healed`, `refusesSleep`, `refusesMenu`, `swallows`, `died`, `attacked`, `taken`) are all optional. `Wielder` gives each hook the corruption,
level, saved state and `at(values)` for per-level numbers. Shadow soldiers (`ShadowSoldier.rise`) can be raised
by anything: hunters, loyal allies, illusions, or a Usurper.

### Uniquenesses without a meter (like The Unlit Road), and the helpers it added

A uniqueness may lend nothing and grow no corruption: give it modes instead. Its boons and downsides read the mode
the way the others read the corruption level (`minLevel()`, `Wielder.at(perMode)`):

```java
public static final Uniqueness MY_BOOTS = Uniqueness.create("my_boots", "The Name")
        .worn(EquipmentSlot.FEET)                                // any slot; the model goes in UniquenessClient.WORN_MODELS
        .armor(20, 20, .6f)                                      // armour, toughness, knockback resistance while worn
        .onlyWhenWorn(.4f)                                       // powers only worn; downsides at 40% from the inventory
        .mode("Slumbering", 0x8C8CC8).mode("Active", 0xB048FF)   // right-click in hand switches; no meter
        .boon(new NightStrengthBoon(new float[]{.7f, .85f}, new float[]{1, 2}))   // values by mode
        .drawback(new DemandsDrawback(...))
        .tooltip(HiddenTooltip.create()...);                     // parts of the tooltip behind Shift / Alt / Ctrl
```

- **Tasks and backlash** (`item/artifacts/demands/`): `Demands.give(player, Demand.order(Kind.JUMP, 3, 8, "Jump three
  times."), (p, kept) -> ...)` runs one order or ban (JUMP, CROUCH, ATTACK, USE, STILL) with its progress on the action
  bar, and tells you whether it was kept. Usable by anything. For a uniqueness, `DemandsDrawback` gives them on a timer
  from a pool (one line per demand, `.from(mode, ...)` for harder ones) and calls a `Backlash` on failure
  (`ParalysisBacklash` is ready-made: frozen, blind, a dark veil, damage growing with the streak).
- **Hidden tooltips** (`item/tooltip/HiddenTooltip`): always-shown lines, sections behind a key, per-stack lines, and
  secret lines scrambled until `HiddenTooltip.reveal(stack, id)` (a downside calls `wielder.reveal(this)`). Any item can use it.
- **Inventory-reduced downsides**: `Wielder.worn()`, `strength()` (1 worn, the inventory share carried), `scaled(x)` and
  `roll(chance)` scale any downside without extra code.
- **Darkness** (`combat/Darkness`): `of(entity)` 0..1, `scale(entity, max)`, `lightAt`, `inSunlight`, and
  `addOverride(...)` to make someone count as always in the dark.
- **Surges** (`combat/surge/`): `Surge.addSource(player -> profile or null)` gives anyone a sprint-built surge (speed
  up to a cap, flying where they look, hurting what they pass through, dissolving). Every number is one
  `Surge.profile().ramp(..).limit(..).walk(..).flight(..).hits(..)` line; a worn uniqueness uses
  `.boon(new SurgeBoon("Name", profileByMode...))` plus `Surge.addSource(boon.whenWorn(UNIQUENESS))`. Its parts work alone:
  `SpeedRamp` (a 0..1 level that climbs and ebbs), `PassThrough` (damage along a path, per-victim cooldown),
  client `LookFlight.steer(player, speed)` and `PlayerDissolve.set(id, amount, ticks, Style)` (a player coming apart into
  particles part by part; a new look is one more `Style`).
- `WornJsonModel.factory("my/thing.worn.json")` draws any worn piece from a generator's JSON (one cube list per body part).
- New boon hooks: `dealt`, `taken`, `visibility`, `landed`, `killed`, `idle`; new downside hooks: `refusesModeSwitch`, `modeSwitched`,
  `attacked` (a blow aimed at the wielder, heard before status/Concealment can turn it away).
- **Tentacles** (`uniqueness/boons/Tentacles`): `grow`/`retract` on any body, `lash` (as the wielder's blow or the
  uniqueness's own damage; `onLash` listeners hear every lash), `fromGround` and `wrap`.
- **HUD blackout**: `PacketHandler.sendToPlayer(new CHudBlackoutPacket(ticks), player)` hides a player's HUD for a while
  (`client/ClientHudBlackout`, the F1 switch; a player who pressed F1 themselves keeps it hidden).

### Uniquenesses that turn by themselves (like The Unbroken Circle)

Modes need not be switched by hand. `.turns(seconds...)` makes them turn by themselves: mode 0 lasts the first number
of seconds, then mode 1, and after the last one mode 0 again (one **circle**). With `.onlyWhenWorn(...)` it turns only
while worn. Right-click no longer switches it, and the HUD counts down the seconds left in the mode:

```java
public static final Uniqueness MY_HALO = Uniqueness.create("my_halo", "The Name")
        .worn(EquipmentSlot.CHEST)
        .armor(20, 16, .4f)
        .glides()                                                // chest slot: glides like an elytra that never wears out
        .onlyWhenWorn(.4f)
        .mode("Beginning", 0xF2E2A8).mode("Process", 0xA9CBEF).mode("End", 0xE0707E)
        .turns(90, 90, 60)                                       // seconds per mode, in order; then it begins again
        .boon(new PhaseEffectsBoon("What Was Endures", 0, "in the Beginning you endure: Resistance II.")
                .effect(MobEffects.RESISTANCE, 1))               // effects held only in mode 0 (-1: every mode)
        .boon(new RepetitionBoon(1, 3, .6f, 10))                 // a power for one mode reads w.corruptionLevel()
        .drawback(new EchoOfPainDrawback(1, 30, .5f, 4));        // a downside for one mode overrides appliesAt(mode)
```

- **`Uniqueness.turns(int... secondsPerMode)`** declares it; `turnsByItself()` and `turnSeconds(mode)` read it back.
- **`Uniqueness.turnTo(level, player, stack, to)`** turns it now, exactly as its own clock does: the message and
  `Effects.levelReached` look, then every downside's `modeSwitched` and every boon's `turned`. Turning from the last mode
  into mode 0 closes a circle, counted in the state as `Uniqueness.CIRCLES`; the seconds left are in `Uniqueness.TURN_LEFT`.
  The `/uniqueness mode` command, downsides that reset the circle, and tests all go through it.
- **`UniquenessBoon.turned(wielder, from, to)`**: a boon's hook for each turn (redeem something, mark a place, release
  what was stored). `UniquenessDrawback.modeSwitched(wielder, to)`: the same for a downside (it also runs for hand-switched
  modes).
- **`Uniqueness.power(power, mode)`** lends an ability that works only in one mode: worn, the Uniqueness key casts the
  one picked for the mode it is in (`selectedIn` / `selectIn`, one pick per mode), and sneak + key opens a list with
  the other modes' abilities greyed out (`powerMode`, `powersIn`). Body-worn uniquenesses (chest, legs, feet) answer
  the key only if they turn by themselves and lend abilities.
- **`PhaseEffectsBoon(name, mode, text).effect(effect, amplifier)...`**: potion effects held for as long as it is in one
  mode, with no code.
- **`Uniqueness.glides()`**: worn in the chest slot, it is an elytra that never wears out (pair it with `WingsBoon` for
  no fall damage and a beat every few seconds while gliding).

Ready-made pieces it added (any turning uniqueness can reuse them; each either takes the modes it acts in or is bound
to one with `.onlyInMode(MODE)`): boons
`LedgerOfSufferingsBoon` (others read it with `lastWound`, `total`, `clear`), `ReturnToBeginningBoon`, `DestinedFateBoon`
(every nth circle), `PhaseEffectsBoon`, `RepetitionBoon`, `DestinedEndBoon`, `WingsBoon`, `RedeemAnotherBoon`,
`FateFragmentsBoon`, `PentUpPowerBoon`, `WhatWasUndoneBoon`, `ForeseenBoon`, `DeathForetoldBoon`, `InModeBoon` / `InModeDrawback` (what
`.onlyInMode(MODE)` makes: any boon or downside bound to one phase); downsides `EnduranceDrawback`, `EchoOfPainDrawback`, `UnclosedCircleDrawback`,
`EveryCircleEndsDrawback`, `PastReclaimsDrawback`, `ContractWithTheCircleDrawback`, `SufferingsOwedDrawback`,
`DejaVuDrawback`, and `RelivedWoundBacklash` for a `DemandsDrawback`.

**Adding to The Unbroken Circle** is one line in `UnbrokenCircle.java`:

- a new phase: one more `.mode("Name", rgb)` and its seconds in `PHASE_SECONDS` (used by `.turns(...)`);
- a new power or price: one more `.boon(...)` or `.drawback(...)` (write a new `UniquenessBoon` / `UniquenessDrawback`
  only if none of the ready-made ones fits); every power belongs to one phase: a phase-only set of effects is one
  `PhaseEffectsBoon` line (it also takes `.taken`, `.dealt` and `.killHeal`), any other ready-made power is bound with
  `.onlyInMode(PHASE)` unless it takes a phase itself (then it asks `OnlyInMode.in(w, phase)` and implements
  `OnlyInMode.Bound`); the tooltip names each power's phase from that (`OnlyInMode.of`). Prices apply in every phase;
- a new ability of a state: one `UniquePower` constant and one `.power(IT, PHASE)` line (the Pathway's abilities are
  reached through `EternalAeonLent`); a state passive is a boon with `.onlyInMode(PHASE)`, like
  `PresentStateBoon` and `RedemptionInstinctBoon`;
- a new step of the Dance: one `.demand(...)` line in `DANCE` (or inside `.from(PHASE, ...)` for a later phase).

The tooltip lists every boon and downside by itself (prices scrambled until paid). Its look comes from
`python tools/model_gen/unbroken_circle/circle.py` (Pillow required), which writes the worn model
(`unbroken_circle/circle.worn.json`, drawn by `WornJsonModel` through `UniquenessClient.WORN_MODELS`), the 3-D item model
and the shared texture atlas.

The Sun Brooch's original 32px icon can be regenerated with `python tools/item_art/sun_brooch.py`
(Pillow required). This affects only that icon; it does not generate other artifacts' resources.

### Potency: weakening a whole uniqueness at once (the Death Lantern's seal)

`.potency(player -> 0..1)` scales a uniqueness by where or how it is held without switching anything off: the damage
it shields (`1 + (taken - 1) x potency`), its might (`1 + (dealt - 1) x potency`), its kill heal, its meter growth, its
cast cooldown (divided by the potency, at most x4) and `Wielder.strength()`, which every boon and downside already
reads. Unset, it is 1 and nothing changes. The Death Lantern sets it to `DeathLantern::power` (1 in the off hand, 0.5
anywhere else).

### A meter read by colour alone (the Death Lantern's flame)

`.hiddenMeter(value -> 0xRRGGBB)` hides a meter's number and current level from its bearer: the HUD counter shows
only the meter's name and picture in that colour (`HudCounter.COLOUR_ONLY`), a new level only sends "its <meter>
shifts colour" in the new colour, the ability list drops the number and level from its title, and the tooltip shows
the levels as a coloured legend with no numbers. The level gates and level-marked powers and prices still work as
usual. `Uniqueness.meterColour(value)` gives the colour for anything else that wants to show it.

### A list of its own for every player, and a key that answers from the inventory (The Key With No Door)

Six builder calls, all unset by default:

- `.playerPowers(player -> List<UniquePower>)` adds rows to the ability list that differ per player (the key's seen
  abilities). `Uniqueness.powers(player)` is the fixed list plus these, and the picker, R and the selected power all
  read it; `power(player, id)` looks one up. Rows may be built anew each time, so the picker compares them by id.
- `.redirect((player, power) -> power)` turns a cast into another just before it goes off, ahead of its cooldown or
  any downside. Unset, nothing is turned; the key does not use it now.
- `.noMeter(hint)` for a uniqueness with no meter at all: no HUD counter, no level messages, and the list shows the
  hint in place of the meter. Pair it with `.corruption(0, s -> 0, 0)`.
- `.keyFromInventory()` lets the Uniqueness key (R) find it anywhere in the inventory when nothing in a hand or worn
  slot answers.
- `.picker((player, stack) -> ...)` replaces the sneak + R list with one of its own (the Door's form rows come first).
- `.guard((player, power) -> Component)` is asked before every cast, after `redirect`: a non-null answer refuses the
  cast and is shown on the action bar (the Door refuses everything while the key turns, and rows of another form).
- `.whenLocked(player -> Component)` says why nothing answers them while a root or a silence locks the item (null: the
  usual line in the chat). It is shown on the action bar (the Fate Spindle: how long its silence still lasts).

### A uniqueness with nothing to cast (The Fool's Mask)

`.passive()` declares a uniqueness whose powers are all boons that are always on or go off by themselves, with no
ability to cast (declare no `.pathway` or `.power` with it):

```java
Uniqueness.create("my_mask", "My Mask")
        .worn().onlyWhenWorn(.5f)                              // worn on the head; powers only while worn
        .passive()                                             // nothing to cast
        .standardMeter("Oddness", new String[]{"A", "B", "C", "D"}, 0xD0D0D0, 0xB0A0D0, 0x9070C0, 0xC04060)
        .boon(new MyAlwaysOnBoon())                            // minLevel() gates it like a Sequence would
        .drawback(new MyDownside());
```

- The Uniqueness key (R) passes it by: R and sneak + R go to the next Uniqueness worn or held, and when it is the only
  one, R says that it works by itself (`UniquenessKey.candidates` leaves it out).
- Right-click in hand puts on a worn one (swapping what was worn there, like armour); sneak + right-click does the same,
  since there is no list to open. Worn, right-click only says that there is nothing to cast.
- `MeterTooltip` says "Nothing to cast" in place of the key line, talks of powers instead of abilities, and leaves out
  the protection/might line when the uniqueness has none.
- The meter still grows while it is carried (`standardMeter`), gates the boons by `minLevel()`, and can be fed by the
  boons themselves with `addCorruption` (the Fool's Miracles and marionettes).
- **Sealed/unsealed modes on a passive one** (the Fool's Mask): add `.mode("Sealed", rgb).mode("Unsealed", rgb)`; sneak +
  right-click in hand then switches the mode (plain right-click still puts it on). `.noModeGlint()` keeps the later
  modes from shimmering, and `.onModeSet((stack, mode) -> ...)` changes the stack with its mode, for example its worn
  look: `stack.set(DataComponents.EQUIPPABLE, Equippable.builder(HEAD).setAsset(otherAsset).build())`. A downside's
  `refusesModeSwitch` can hold it in a mode (FoolUnsealed.SealHold), and a `DoomClock` can run another length per mode
  with `.secondsFor(w -> ...)` (`setLeft` moves it).
- **Echoing everything a player casts**: `Casts.addListener` hears pathway key and wheel casts, `Casts.addLentListener`
  hears abilities lent by sealed artifacts and uniquenesses; `Echo.repeat(player, cast, spots, strength, fx)` plays one
  again weaker, and a copy is never heard again, so an echo never echoes (FoolUnsealed.echoCast).

### Saves from a killing blow (the Fool's Paper Figurine and Marionette Interchange)

`item/artifacts/fool/FoolFigurine` (Sequence 7) and `FoolInterchange` (Sequence 4) are boons whose `savesFromDeath` uses
`combat/DeathSaves` (the shared rules, the blow undone, a grace) and `combat/StandBack` (placing, mobs forget). The
figurine spends one paper and one of 3 charges (`Charges`, one back every 45 s); with none ready, Interchange trades places
with the nearest marionette (`FoolInterchange.marionettesOf`, by default `status/Marionette.of`), which takes the blow.
Boons are tried in the order they were added, so the figurine is added before Interchange, both before Miracle and
Resurrection. Each reads its Sequence through `SequenceGate`. Tests: `FoolFigurineGameTests`.

### Madness, frailty and false names (helpers the Fool's downsides added)

Five small helpers, usable by any uniqueness:

- **`UniquenessDrawback.taken(w, source, amount)`**: a downside changes the damage its wielder takes, after the
  uniqueness's protection and boons. Return the new amount (more for a frailty, less for a numbness). Never asked for
  the uniqueness's own damage (`Wielder.hurt`) or its own creatures' blows.
- **`Spells.isMelee(source, victim)`**: a hand-to-hand blow: a living attacker struck directly (a mob's or player's
  attack, or a sting) from within `Spells.MELEE_REACH` (6 blocks). Arrows, explosions and spells from afar are not.
- **`Wielder.buildUp(key, growing, fullAfterSeconds, goneAfterSeconds)`**: a 0..1 exposure for `second()` hooks that
  grows while something holds and fades otherwise; `builtUp(key)` reads it. For prices that worsen the longer
  something lasts:

```java
    float worn = w.buildUp(WORN, w.worn(), 30 * 60, 10 * 60);   // full after half an hour worn, gone after ten minutes off
```

- **`combat/Illusions`**: what one player alone sees and hears. `flickerLights(player, radius, max)` makes lights near
  them blink off and on for them only (a fake block update: lit blocks shown unlit, torches and lanterns shown gone,
  then the real block again; glowstone and the like stay), `footsteps(player, steps)` walks steps up behind them, each
  sounding like the block it lands on, and `whisper(player, words)` puts faint grey words in their chat with a breath
  at their ear. Nothing in the world changes. Sounds go through the existing `SpellFx.soundFor`.
- **`combat/FalseName`**: another name over a player's head for everyone who sees them, for a while:
  `FalseName.show(player, name, ticks)`, `FalseName.clear(player)`, and `FalseName.someoneElse(player, aliases)` picks
  another online player's name or one of the aliases. Only the drawn name tag changes (chat, the tab list and
  `getName()` keep the real one). Sent as `network/CFalseNamePacket`, drawn by `client/ClientFalseName` (it swaps
  `state.nameTag` in `RenderAvatarEvent.Pre`).

### A look of its own while worn (The Fool's Mask)

`client/uniqueness/WornLook` (client only) changes how a worn Uniqueness's wearer looks to everyone who sees them,
their own third-person view included. Register it once at client setup:

```java
public static final WornLook LOOK = WornLook.of(MyMask.UNIQUENESS)   // on while worn in its slot; that slot stays drawn
        .hideEverything()                                         // or pick: hideBody(), hideArmor(), hideHeldItems(),
                                                                  //          hideCape(), hideFirstPersonArm()
        .texture("textures/entity/my_mask/cloak.png")              // 64 x 64 unless .size(w, h)
        .piece(new MyCloak())                                     // a WornLook.Piece: faces drawn on the head and body
        .aura(WornMist.tinted(0xA03A0A50).density(.8f));           // a WornLook.Aura: particles every client tick

@SubscribeEvent   // on the MOD bus, Dist.CLIENT
public static void onSetup(FMLClientSetupEvent event) { LOOK.register(); }
```

- **What it hides:** `hideBody()` the skin (head, body, arms, legs, with their hat, jacket, sleeve and trouser layers);
  `hideArmor()` the armour in every other slot, the elytra and a head item (a pumpkin, a skull); `hideHeldItems()`
  what they hold, seen from outside (your own first-person items stay, you need to see them); `hideCape()` the vanilla
  cape and shoulder parrots; `hideFirstPersonArm()` your own bare arm in first person. The Uniqueness's own worn model
  (from `UniquenessClient.WORN_MODELS`, drawn by the armour layer) stays: `keepSlot(slot)` names it for a look made
  with `WornLook.of(predicate)`. `.hideBody().keepHead()` leaves the head: a body that is a model of its own, with the player's
  face on it (`client/black_emperor/EarlLook`).
- **Pieces** (`WornLook.Piece`): `build(wearer, state, partialTick, faces)` adds this frame's faces to
  `faces.head()` and `faces.body()`, `QuadMesh`es in the pixels of the head and body parts (head cube x -4..4,
  y -8..0, z -4..4; body x -4..4, y 0..12, z -2..2; front is -z), so they turn with the head, lean with a sneak and
  swing with the body. The look draws them with its texture, lit like the wearer, both sides only where you add both.
  `tick(wearer)` runs once a client tick for each wearer within `WornLook.RANGE` (48 blocks), `forget(id)` when one
  goes.
- **`QuadMesh`** (plain Java): `quad(a, b, c, d, rect, fx, fy, fz)` one face, turned to face (fx, fy, fz) whatever
  order its corners came in (triangles: give the last corner twice); `box(x0, y0, z0, x1, y1, z1, outside, inside,
  open)` a box with `OPEN_FRONT | OPEN_BOTTOM ...` faces left out and, with an `inside` rect, its inner faces too (a
  hood, a collar); `rect(u, v, w, h)` in texture pixels.
- **`Cloth`** (plain Java): a hanging strip for capes, sashes and tails. `new Cloth(segments)`, then each tick
  `update(forward, side, vertical, turn)` with the wearer's motion in their body's frame (blocks a tick, degrees a
  tick), and when drawing `angle(i, partialTick)` (radians from hanging straight down toward the back; lower
  segments lean and ripple more) and `sway(partialTick)` (sideways). Still it hangs, running or falling it flies out
  behind and up, and it settles again; `stiffness(f)` for heavier cloth.
- **Auras** (`WornLook.Aura`): `tick(wearer, ownView)` each client tick for every wearer in range who is not
  invisible; `ownView` is your own wearer in first person (spawn less, keep it below the eyes). `WornMist` is a ready
  one: a slow ring of mist turning round their feet, wisps rising off the body and a short trail when they move.
  `WornMist.gray()` is the Fool's gray fog; `tinted(argb)` any colour; `density(f)` more or less.
- Hooks: `RenderLivingEvent.Pre` (the render state; it also adds WornLook's layer to each player renderer the first
  time it sees one), `client/mixin/WornLookModelMixin` (skin parts, hidden after the pose and shown again before the
  next, since one model draws every player), `WornLookArmorMixin` (armour slots), `WornLookLayerAccess` (the
  renderer's layer list), `RenderHandEvent` and `ClientTickEvent`.
- The Fool's mask uses it: `client/fool/FoolLook` (everything hidden, gray fog), `FoolCloak` (hood, mantle and a Cloth
  cape) and `FoolCloakShape` (the shape, plain Java; texture painted by `tools/item_art/fool_cloak.py`).
- Tests (no game needed): `tools/tests/WornLookTest.java` checks Cloth, QuadMesh and the Fool's cloak shape; the
  javac line is at its top.

### A uniqueness built from parts joined by hooks (The Hanged Man)

The Hanged Man was written as four parts at once, so its pieces meet through plain static hooks instead of calling each
other: `HangedManSouls.Hooks` (`summon`, `dismiss`, `guard` to `HangedManServants`; `isActive`, `castActive` to
`HangedManPowers`; `pressR`, `openScreen` to `HangedManControls`). The soul list owns death and cleanup; a servant gone
without dying calls `HangedManSouls.back`. Every hook is set in one
place, `HangedManWiring.connect()`, called from `HangedMan`'s static block, so it is in place once the item registers.
Its one power, Soul's Gift, only calls `Hooks.pressR`, and `.picker(...)` only calls `Hooks.openScreen`: the
uniqueness framework's R and sneak + R reach code that knows nothing about it. Souls are named by UUID, never by list
index (indexes shift when a soul is lost). `HangedManSouls` saves into `Uniqueness.state(player)` and sends
`HangedManSoulsPacket` after every change; the client reads `client/hanged_man/HangedManClientSouls`.

### Gear worn on the hand (The Hanged Man's glove)

`client/uniqueness/HandGear` draws an item as something worn on the arm instead of held. In third person the gear is fitted on the arm model and the vanilla held item is hidden; in first person the vanilla hand render is cancelled and the gear is drawn at the vanilla bare-arm position, so the player sees the glove on their own hand. Inventory, ground and item frames still use the normal item model.

```java
HandGear.of(stack -> stack.is(MY_ITEM))      // which stacks are worn
        .texture("textures/item/my_gear_model.png")
        .size(64, 64)                        // texture size in pixels
        .shape(myShape)                      // HandGear.Shape: builds QuadMesh faces
        .aura(myAura)                        // optional HandGear.Aura: particles each client tick
        .register();                         // call once from FMLClientSetupEvent
```

- `Shape.build(stack, rightArm, slim, firstPerson, ageInTicks, lit, glow)` fills two `QuadMesh`es in arm model pixels (arm pivot at the origin, y down the arm). `lit` uses world light; `glow` is drawn full bright over it and tinted by `Shape.glow(stack, age)` (ARGB, default none).
- `Aura.tick(holder, stack, rightArm, ownView)` runs for players within 48 blocks; `ownView` is true for your own first-person view, so a glove can skip particles in your face.
- Helpers: `HandGear.gearOf(stack)`, `inArm(player, rightArm)`, `handPos(player, rightArm, partialTick)`, `slim(player)`.
- For a look of its own that goes along with that hand in first person: `HandGear.bareArm(pose, right, slim, equip, swing)` moves a pose to the arm, `HandGear.steadyEquip(right, age, equip)` is the dip `.steady()` gear is drawn with, and `FirstPersonSwing.toMainHandItem(...)` moves it to the item in the main hand (the Judge's blade: `client/fate_spindle/BladeLook`).
- Gear works in either hand. Slim arms are detected from the skin model (falls back to wide). If the first-person path throws, it switches itself off and vanilla rendering returns.
- Told who holds it: `Shape.build(holder, stack, ...)` and `Shape.glow(holder, stack, age)` are overloads that by default call the stack-only ones, for gear that moves on its own (the die's roll is per holder). `Shape.tint(holder, stack, age)` (ARGB, default white) multiplies the lit faces, so one texture can shift colour.
- Something held rather than worn (a staff, a lantern) says where it stands with `HandPlace` (SPELL_KIT.md) and need not undo the arm's turns itself.
- `.steady()`: in first person, the gear ignores the re-equip dip once it has risen into the hand. Use it when the stack is repainted often (the die's colour), or every repaint bobs it down and up. It still rises when first taken out.

The Hanged Man is the first user: `client/hanged_man/GloveShape` (plain Java, no Minecraft imports) builds the glove, flared cuff, rope wrap, bone plates, eye and a swaying noose cord; `HangedManGlove` registers it with a soul-coloured glow and soul particles. The glow comes from the stack itself: `HangedManGlow.paint(stack, souls)` writes the soul count and colour into `CustomModelData` (only when it changes), so other players and the item model see the same glow. The item model's eye and veins use tint index 0 from that colour.

Assets are generated by `tools/model_gen/hanged_man_glove/glove.py` (worn texture, flat icon, item model JSON); `preview.py` with `GloveDump.java` draws a preview sheet. Plain-Java check: `tools/tests/GloveShapeTest.java` (javac line in its header). Game test: `hanged_man_glow`.

### A held object that moves by itself (The Wheel of Fortune's die)

The die is held, not worn, but it is drawn through the same `HandGear` helper: `client/wheel_of_fortune/WheelOfFortuneDie` places it under the hand in the arm's pixels (`inHand`: under the middle of the hand, 1.6 px forward, 20% of its side sunk into the fingers; 4 px wide in third person, 4.5 px in first person) and draws `DieShape` there. Nothing about the die is a baked model in the hand, so it can turn every frame.

- `DieShape` (plain Java): an ivory die with chamfered gold edges and corners; each pip is a dark gold socket with a glowing octagonal pip over it. Faces in the die's own space: -y 1, +y 6, -z 2, +z 5, -x 3, +x 4 (opposites add to 7). `rest(n)` turns n to the top; `axisAngle`, `mul`, `apply` are small 3 x 3 helpers.
- `DieMotion` (plain Java): idle, the last face stays on top while the die turns 1.6 degrees a tick about the vertical, wobbles 11 degrees and bobs 0.3 px. A roll lasts 24 ticks: the die is tossed 3.6 px forward and 1.4 px up (clear of the forearm), spins 1000 degrees about a tilted axis that changes every roll, slows and lands on the rolled face; then the pips flash for 14 ticks.
- Rolls reach every client through `WheelRollPacket` (part 8): `client/wheel_of_fortune/ClientDieRolls.listen()` hears them from `ClientWheelRolls` and keeps each creature's last face and when (its own `tickCount`, the clock the renderer passes as age).
- Colour: `WheelOfFortuneLook` (server and client) paints the stack's `custom_model_data` with the Luck and Hex shown (floats 0 and 1, rounded to steps of 10) and two colours: 0 the body tint (ivory, toward gold `0xFFC94A` by 70% at 200 Luck, toward violet `0x7B4BB8` by 72% and 35% darker at 200 Hex), 1 the pip colour (warm white `0xFFF1D6`, gold `0xFFC02E` with Luck, violet `0xB565FF` with Hex). The server repaints every die a player carries once a second and after every roll (`WheelOfFortuneWiring`, part 7); it only touches the stack when what it shows changes. `items/wheel_of_fortune.json` tints the item model with the same two colours (tint index 0 the body, 1 the pips), so the inventory icon, dropped dice and item frames change colour too.
- Pips glow at 60% plus up to 35% more at full Luck or Hex, and a landing flash turns them 55% toward white. At 100 Luck gold glints rise off the hand, at 100 Hex violet witch motes; a landing throws 7 particles (gold for 4 to 6, violet for 1 or 2, smoke for 3).

Assets come from `tools/model_gen/wheel_of_fortune/die.py` (the 64 x 64 texture whose first row is `DieShape`'s zones, the flat 16 x 16 icon, the item model with emissive pips, `items/wheel_of_fortune.json`); `preview.py` with `DieDump.java` draws a preview sheet. Plain-Java check: `tools/tests/WheelOfFortuneDieTest.java` (javac line in its header). Game tests: `wheel_of_fortune_look_paint`, `wheel_of_fortune_look_colours`, `wheel_of_fortune_look_follows_bars`.

### A held glass with something moving inside (The Mist Sphere)

The Chaos Mist's sphere is held like the die, through `HandGear`, but it is translucent: HandGear's render type is
translucent and sorts its faces, so glass works as long as the texture has alpha. `client/chaos_mist/SphereShape`
(plain Java) shows the tricks, ready to copy:

- **Round glass:** the shell drawn twice, outward faces and its far wall's inward faces, both faint
  (`shell(mesh, rect, cx, cy, cz, rx, ry, rz, lon, lat, turn, outward)`: any ellipsoid, turned by a 3 x 3, its texture
  rect wrapping once round it).
- **Soft fog, not balls:** each lump of fog is three nested faint shells (`FOG_LAYERS`), so the mist piles up toward its
  middle and thins at its edge; lumps drift on three sines of unrelated speeds and are kept far enough in that they never
  poke through the glass (`fogCentre`, checked by `tools/tests/ChaosMistSphereTest`).
- **Moving fog against the glass:** a patchy shell a little smaller than the glass, turning about a tilted axis.
- **A glowing heart and highlights:** nested shells and small curved patches in the glow mesh.
- **What the holder's state looks like for everyone:** painted onto the stack (`ChaosMistLook`, as the die's colours
  are), read by the shape every frame.

Inventory icons can move too: `textures/item/chaos_mist.png` is a vertical strip of 24 frames with a `.png.mcmeta`
(`frametime` 3, `interpolate`), and `items/chaos_mist.json` uses `minecraft:select` on `minecraft:display_context` to
show that icon in the GUI and a 3D orb everywhere else. docs/CHAOS_MIST_LOOKS.md has the whole look of the Uniqueness.

### A Uniqueness of a Pathway the mod lacks, and a chooser list of its own (The Mist Sphere)

The Mist Sphere belongs to the Chaos Mist Pathway (since 2026-12-22): its bosses drop it, and it is awake anywhere on a
Chaos Mist Beyonder. Before that Pathway existed it was only a **borrowed** Uniqueness, and that drop stays: `BeyonderMobRules.BORROWED_UNIQUENESSES`
maps a Pathway to Uniquenesses its Sequence 0 and 1 bosses may drop **beside** their own, each on its own roll at
`BORROWED_DROP_CHANCE` (half the own drop's chance). `BeyonderMobRules.UNIQUENESSES` is a `Map.ofEntries` now, so it
has no 10-entry limit.

`Uniqueness.chooserList(...)` sets what the multi-Uniqueness chooser (`UniquenessKey`) opens when the player clicks that
one. Unset, the chooser opens its sneak + R list (`picker`). The Mist Sphere's sneak + R does something on its own (it
weaves the Vortex when an enemy is near), so its chooser list is the Gray Ledger: picking it in a list never sets off a
power. Its R power (`ChaosMist.BROKER`) only hands the key to `ChaosMistKeys`, which uses `KeyTaps` for tap and double
tap and always reports false to the framework (no cooldown, no cast effects there); each action that goes off calls
`ChaosMistKeys.done(player)` for the shared puff and chime.

### Hearing when a held Uniqueness stops working (The Last Hourglass)

A Uniqueness built from many parts needs one place that says "it is over, clean up". `LastHourglass.onEnd((player, why) -> ...)`
is told once each time: `SEALED` (only the unsealed half ends), `PUT_AWAY`, `DEATH` (a saved one is not told), `LOGOUT`,
`DIMENSION`. Its core boon watches once a second (`second` while carried, `idle` when not) and three events tell the rest.
`HourglassFoes` is the matching one place for who is a foe, whether there is a fight and how long it has lasted.
`MeterTooltip` shows the state of any passive Uniqueness with modes ("Now: Sealed") and says "It has no meter" for one without.

### Modes and abilities at once (The Fate Spindle)

A Uniqueness with `.mode(...)` used to switch its mode with R. `.castsInModes()` gives R back to its abilities:

```java
Uniqueness.create("my_one", "My Uniqueness").castsInModes().castsOnlyFromKey()
        .mode("Sealed", 0xC8CCD8).mode("Unsealed", 0x7FA8E8)
        .power(UniquePower.of("my_one/cut", ...))                  // answers in every mode
        .power(UniquePower.of("my_one/great_cut", ...), 1);        // only in mode 1, grey in the list until then
```

R casts the pick, sneak + R opens the list, sneak + right-click in hand switches the mode (every downside may still refuse it:
`refusesModeSwitch`). Each mode keeps its own pick; picking an ability that answers in every mode picks it for all of them. The
tooltip names the state, and the abilities of a later mode on a line of their own.

## Validation

Build with `./gradlew build`. Run the artifact game tests with:

```text
./gradlew runGameTestServer -PartifactTests
./gradlew runGameTestServer -PcreepingHungerTests
./gradlew runGameTestServer -PmonocleTests
./gradlew runGameTestServer -PredPriestTests
./gradlew runGameTestServer -PblackEmperorTests
./gradlew runGameTestServer -PunlitRoadTests
./gradlew runGameTestServer -PunbrokenCircleTests
./gradlew runGameTestServer -PdoorTests
./gradlew runGameTestServer -PdoorSeenTests
./gradlew runGameTestServer -PdoorHiddenTests
```

The Unbroken Circle tests check that it turns by itself only while worn, that right-click does not switch it, the
ledger, Return to the Beginning, Repetition, the Destined End, a broken circle (in any phase), an empty circle, Made to
Endure (in every phase), the Twelve Hours, the Tolling Bell, What Was Undone (only in the past), Death Foretold, and
the three states (which abilities each phase lends, one pick per phase, the Present State only in the present).

They check no-pathway activation, undead damage/reveal, neutral-animal safety, self cleansing,
shared duplicate/offhand cooldowns, refused-use costs, persisted state placement, cooldown expiry,
once-per-second duplicate heat, offhand carrying, heat penalties/caps, removal cooling, real-water cooling, creative
exemption, ability-root blocking, walls and allied undead safety.
The Creeping Hunger tests check every tier's slot limits (and that upgrading keeps what is stored),
random and chosen devouring, replacing in a full glove, casting without a pathway, Sequence-based
cooldowns, blood thirst and drinking Mob Blood, the daily kill or die clock (pausing when stored),
corruption with cleansing and draining, mob aggro by tier, disorientation fits, and that two carried
tiers tick once at the stronger tier's strength.

For manual play, obtain the brooch in survival, use both hands, inspect the golden pulse and item
texture, and wait for the heat thresholds. Enter water or stand in exposed rain to cool it, then
put it in a chest and pick it back up. Reconnect and die/respawn with keepInventory enabled to check
saved heat/cooldown behavior. Confirm a teammate's undead companion remains unaffected.
