# Tail Devourer

The Tramp pathway of the Primordial Hunger (Lord of the Mysteries), named after its Sequence 0: Tramp 9, Glutton 8, Gourmet 7, Chef 6,
Depriver 5, Sea Monster 4, Hydra 3, Angel of Devouring 2, Chaos Gastric Juices 1, Tail Devourer 0. It is the pathway that eats: scraps,
then dishes, then what is thrown at it, then abilities, characteristics, seals, the rules of the world, and in the end itself.

This page has two halves: how it is built (for whoever changes it), then every rule and number. In the game, `/beyonder` shows the same
abilities as a guide, with a cookbook.

## Where things are

Package `blasphemy_slate/beyonder_characteristics/tail_devourer`. Every key is a wheel (sneak + key chooses, the key alone fires the last pick),
nothing has a cooldown. The wheels, their entries, their hover texts and what each costs in food are all in `TailDevourer`.

| Key | Wheel | From | Class |
| --- | --- | --- | --- |
| 1 | Tramp | 9 | `TailDevourerTramp` |
| 2 | Glutton | 8 | `TailDevourerGlutton` |
| 3 | Gourmet | 7 | `TailDevourerGourmet` (with the table of spices), `Pairings`, `Memories` |
| 4 | Chef | 6 | `TailDevourerChef` (casts), `Kitchen` (the stove and its screen), `Dishes`, `Signatures`, `BeyonderDishes`, `DishRules`, `Cookbook` |
| 5 | Depriver | 5 | `TailDevourerDepriver`, `Morsels` (what each kind of morsel does), `Foulness` (what Eat Corruption draws out) |
| 6 | Sea Monster and Hydra | 4 | `TailDevourerSeaMonster`, `TailDevourerHydra` with `Seals`, `Eating` and `Heads`, `TailDevourerForms` (Mythical Form) |
| 7 | Devouring (a list) | 2 | `TailDevourerRules` with `EatenRules` and `EatenConcepts`, `TailDevourerDevouring`, `TailDevourerZero`, `TailDevourerThirdLayer` |

- **Hunger and Appetite:** `TailDevourerHunger`. An ability asks it for `stateOf(one)`, `isRavenous(one)`, `appetite(player)`, and calls `feed(one, points)`,
  `fill(one)` and `pay(one, points)`. What an entry of a wheel costs in food is one line in `TailDevourer.FOOD`, paid when it went off.
- **Strength:** `TailDevourer.might(caster, sequence)` is what every damage in points is multiplied by: 15% for each Sequence past the one the
  ability unlocks at, and 1.4 while Ravenous. `TailDevourer.reach(one, blocks)` is how far bites and grabs reach (2 blocks more while Ravenous).
- **The Stomach** is the helper `combat/Stomach`, what flies into it is recognised by `combat/Maw`, what each kind of morsel does stands in `Morsels`.
- **Tastes:** `Tastes` (which creature tastes of what), `TasteTraits` (what each one does), `Cuts` (the item and when it drops).
- **Eaten abilities** are the helper `combat/Devoured`. They stand on the wheel of the same key as guests.
- **Passives:** `TailDevourerPassives`.
- **Events** arrive in `TailDevourerPart`: a class that implements it and stands in `TailDevourer.PARTS` hears every moment it asks for.
- **Mobs:** `TailDevourerMobs` (keys 1 to 4), `TailDevourerHigherMobs` (keys 5 to 7).
- **Looks:** `TailDevourerFx` (hunger and keys 1 to 4), `TailDevourerFxHigher` (keys 5 and 6; the work is also in `TailDevourerFxHeads` and `TailDevourerFxForms`),
  `TailDevourerFxHighest` (key 7 and Sequence 0). See [Look and sound](#look-and-sound).
- **Helpers made for it**, for any pathway ([SPELL_KIT.md](../../SPELL_KIT.md)): [`Stomach`](../../SPELL_KIT.md#stomach-swallow-spit-digest),
  [`Maw`](../../SPELL_KIT.md#maw-an-open-mouth), [`Devoured`](../../SPELL_KIT.md#devoured-abilities-eaten-from-others),
  [`Traits`](../../SPELL_KIT.md#traits-small-changes-to-a-body), [`Leaning`](../../SPELL_KIT.md#leaning-chance-is-on-their-side),
  [`StructureFinder`](../../SPELL_KIT.md#structurefinder-the-way-to-a-structure), [`PathwaySounds`](../../SPELL_KIT.md#pathwaysounds-what-was-forgotten),
  [`EatenBlocks`](../../SPELL_KIT.md#eatenblocks-blocks-that-are-gone-for-a-while), [`Absence`](../../SPELL_KIT.md#absence-a-rule-is-missing),
  and guests on a wheel ([AbilityWheel](../../SPELL_KIT.md#guests-entries-for-one-player)).
- **The guide** `/beyonder` shows: `TailDevourerGuide`, with `Cookbook` for the dishes. Texts, numbers and icons come from the wheels, the lists and the
  constants, so most of it changes by itself.
- **Tests:** `./gradlew runGameTestServer -PtailDevourerTests` runs all of them, `-PonlyTests=tail_devourer_guide*` only those whose name fits. They are in
  `TailDevourer*GameTests`.

## Adding to it

Nearly everything here is a list, and a new thing is one more line in it. Each example below can be copied as it is.

| New | Where |
| --- | --- |
| [A taste](#a-new-taste) | One line in `Tastes`, two traits in `TasteTraits` |
| [A seasoning for the kitchen](#a-new-seasoning) | One line in `Dishes.SPICES`, and what it does |
| [A spice for Season](#a-new-spice-for-season) | One line in the table `SPICES` of `TailDevourerGourmet` |
| [A pairing](#a-new-pairing) | One line in `Pairings` |
| [A signature dish](#a-new-signature-dish) | One block in `Signatures` and a picture |
| [A Beyonder dish](#a-new-beyonder-dish) | One line in `BeyonderDishes` |
| [A morsel kind](#a-new-morsel-kind) | One block in `Morsels` and a picture |
| [A place a creature remembers](#a-new-place-to-remember) | One line in `Memories` |
| [A seal that can be eaten](#a-new-seal-to-eat) | One block in `Seals` |
| [A rule or concept](#a-new-rule-or-concept) | One block in `EatenRules` or `EatenConcepts` and a picture |
| [A wheel entry](#a-new-wheel-entry) | Its cast, an `.entry(...)` in `TailDevourer`, its food, an icon, its numbers in `TailDevourerGuide` |

### A new taste

Two traits in `TasteTraits` (what the creature gives, and the aftertaste of its dish), then one line in `Tastes`:

```java
// TasteTraits
static final Trait LEAPS = Traits.trait("taste_leaps", "You jump a block higher.").good().attribute(Attributes.JUMP_STRENGTH, 0.2, Operation.ADD_VALUE);
static final Trait SKITTISH = Traits.trait("taste_skittish", "Every blow makes you stumble.").damaged((one, event, strength) -> Spells.keepEffect(one, MobEffects.SLOWNESS, 1, 20));

// Tastes
taste("rabbit", "Rabbit", 0xC9A27A, TasteTraits.LEAPS, TasteTraits.SKITTISH, EntityTypes.RABBIT);
```

The bite, the cut that drops, the field dish, the card on Read the Menu, the tab in the guide and the creative tab know it from then on. Draw `taste_rabbit`
(`pictures.py`) and the item `tail_devourer_cut_rabbit` (`items.py`). A trait may change an attribute or listen to a moment: `.tick`, `.second`,
`.strikes`, `.hurt`, `.damaged`, `.heals`, `.lands` and more, see [Traits](../../SPELL_KIT.md#traits-small-changes-to-a-body).
Its text is shown to the player as it is.

### A new seasoning

One line in `Dishes.SPICES`. The kitchen offers it and the cookbook shows it.

```java
new Spice("glow_berries", "Glow Berries", Items.GLOW_BERRIES, "minecraft:textures/item/glow_berries.png", "You shine for whoever eats with you."),
```

What it does goes where the others are read: the length and the portions in `Dishes.field(...)`, an extra trait beside `BURNING` and `LEAPING`, two that do not
go together in `Dishes.clash(...)`. With `null` instead of an item it comes out of the Stomach: `Dishes.seasoningOf(morsel)` says which morsel is which seasoning.

### A new spice for Season

`TailDevourerGourmet.SPICES` is a [WeaknessTable](../../SPELL_KIT.md): the first line that fits the target wins, so put the narrow ones first. `PEPPER` is
what is left when nothing fits. What the spice does each tick is in the same class, beside the sneeze and the chili.

### A new pairing

One line in the static block of `Pairings`. The first pair that fits is taken, and both harms are used up.

```java
pair("steam", Pairings::shatter, Harm.COLD, Harm.VULNERABLE);

private static void shatter(LivingEntity caster, LivingEntity target, ServerLevel sl) {
    Spells.strike(caster, target, 20 * TailDevourer.might(caster, TailDevourer.GOURMET));
}
```

The first word is the look (`steam`, `fumes`, `bleed`, `sleep`, `turn`, `plain`). A harm that is not known yet is one line in the enum `Harm`: how to see it on
somebody, and how to take it off. Give it a card in `TailDevourerGuide.gourmet(...)`.

### A new signature dish

One block in `Signatures`:

```java
dish("sailors_soup", "Sailor's Soup", 0x4A8AA0)
        .of(item("Kelp", 3, Items.KELP), cut("guardian", "Guardian Cut", 1), characteristic("Tyrant"))
        .gives(trait("sea_legs", "Water never slows you.").attribute(Attributes.WATER_MOVEMENT_EFFICIENCY, 1, Operation.ADD_VALUE))
        .leaves(trait("land_sick", "You are slow on dry land.").second((one, strength) -> { if (!one.isInWater()) Spells.keepEffect(one, MobEffects.SLOWNESS, 0, 30); }));
```

Then `dish_sailors_soup` (`pictures.py`) and the item `tail_devourer_dish_sailors_soup` (`items.py`). It stands in the kitchen, in the cookbook and in the creative
tab by itself. A cut of a creature that has no taste is one line in `Cuts.FOR_DISHES`.

### A new Beyonder dish

One line in `BeyonderDishes`, the Pathway's name as it is everywhere else. A trait at about half the strength its own Beyonders have it, and one of the shared
aftertastes: `slower`, `slowHands`, `oneHeartFewer`, `louder`, `healsLess`, `dearer`, `hungrier`.

```java
course("Clockmaker", good("clockmaker", "You are never late: 3% faster.").attribute(Attributes.MOVEMENT_SPEED, 0.03, Operation.ADD_MULTIPLIED_TOTAL), slowHands("clockmaker"));
```

A Pathway without a line cannot be cooked. The test `tail_devourer_recipes` finds the ones that are missing.

### A new morsel kind

One block in `Morsels`. The Stomach keeps it, shows it and digests it; you say what happens when it comes out.

```java
static final Stomach.Kind ECHO = Stomach.kind("echo", "An echo", 0xFFCDBBFF)
        .spit((owner, sl, morsel, target, at, strength) -> {
            if (target == null) return false;                       // false: it stays in the Stomach and nothing is paid
            Silence.apply(target, 60);
            return true;
        })
        .digest((owner, sl, morsel) -> eats(owner, 2, 0, 0));       // food, health, share of the spirituality

Stomach.swallow(owner, Stomach.morsel(ECHO).named("A last word"));
```

`.stubborn()` keeps it out of Digest, `.lasts(0)` keeps it from digesting by itself, `.inside(...)` is what it does when it goes off in a full Stomach (without it,
`spit` runs against the owner at half strength), `.released(...)` runs when it leaves without either. Its picture is `morsel_echo`. All of it:
[Stomach](../../SPELL_KIT.md#stomach-swallow-spit-digest).

### A new place to remember

One line in `Memories`. The id of the structure, then who knows it. The first place that can be found is told.

```java
knows(List.of("ruined_portal", "fortress"), EntityTypes.PIGLIN_BRUTE);
```

If the id does not read well ("desert_pyramid" does), add how it is called to `NAMES`.

### A new seal to eat

Something that stands in the world is one more block in `Seals.fields(...)`: what it is called, its shape (`WALL`, `DOME`, `FIELD`, `WARD`, `HOLD`), where, how large,
its colour, and how to end it.

```java
for (MyCage cage : MyCage.near(sl, eye, 32)) if (hostile.test(cage.owner()))
    all.add(new Found("The cage of " + nameOf(cage.owner()), Shape.DOME, cage.center(), cage.radius(), rgbOf(cage.owner()), cage::open));
```

A new kind of hold on a body is one line in `isHeld(...)` and one in `freed(...)`. The shape decides how it stands again when it is spat out.

### A new rule or concept

One block in `EatenRules` (from Sequence 2) or `EatenConcepts` (from 1, with `concept(...)`), and its name in the list `RULES` or `CONCEPTS` below. The menu, the guide, the morsel and the clock know
it from then on.

```java
static final EatenRule SOUND = EatenRule.rule("sound", "What is said is heard", 0xFFCDBBFF)
        .texts("Nobody hears their voice: they cannot cast.",                  // the menu: while it is eaten
                "One shout: 20 damage to everything hostile within 48 blocks.", // the menu: served back
                "Your own voice makes no sound.")                              // what a player reads who has lost it
        .while_(law -> law.onBeat((gone, one) -> { if (gone.isFoe(one)) Silence.apply(one, 30); }))
        .served((owner, sl, gone, target, at, might) -> {
            for (LivingEntity one : foes(owner, sl, at, AREA)) Spells.strike(owner, one, 20 * might);
            return true;                                                        // false: it stays in the Stomach
        });
```

`while_` gets the lines of an [`Absence`](../../SPELL_KIT.md#absence-a-rule-is-missing) law: what no longer lands, heals, flies or takes hold, and what happens every second. `every` and `returns` run once a second and at its end.
Two pictures: `rule_sound` (or `concept_sound`) in `icons.py` and in `pictures.py`, and the sound `rule_sound`.
Its sign in the sky, which the jaws bite: a function `sound(c)` in `things.py` with its lines in `SAYS` and `FLESH` (`--models highest/sound` makes it whole and bitten). What it does when
it is served and what drifts about while it is gone: one `case` each in `acts` and `motes` of `TailDevourerFxRules`. Look at it with a line in `RULES` of `TailDevourerFxHighestPreview`.

### A new wheel entry

1. The cast, in the class of its key. It returns `DONE` when it went off, `FREE` when it costs nothing this time, `REFUSED` when nothing happened (nothing is paid then).

   ```java
   static AbilityWheel.Result lick(ServerPlayer player, ServerLevel sl) {
       LivingEntity target = Spells.aimEnemy(player, sl, TailDevourer.reach(player, 4));
       if (target == null) return TailDevourer.refuse(player, "Nobody there.");
       Spells.strike(player, target, 2 * TailDevourer.might(player, TailDevourer.GLUTTON));
       TailDevourerHunger.feed(player, 1);
       return AbilityWheel.Result.DONE;
   }
   ```
2. In `TailDevourer`: `.entry("lick", icon("lick"), "Lick", GLUTTON, TailDevourerGlutton.LICK_COST, 0, TailDevourerGlutton::lick).description("...")`. Does it cost food?
   Then `Map.entry("lick", 2)` in `FOOD`.
3. The icon `lick` in `tools/model_gen/tail_devourer_pictures/icons.py`.
4. Its numbers in `TailDevourerGuide.details(...)`. The test `tail_devourer_guide_entries` fails without them.

A whole new part (its own class with its own moments) implements `TailDevourerPart` and stands in `TailDevourer.PARTS`.

## Where the build differs from the wiki and the plan

- Hungry Look, Belch, Season, Pairing and most of keys 1 to 3 are invented to fit the names: the wiki gives those Sequences almost no abilities.
- Crunch takes a weapon away for 4 seconds, and softens the armour for 8.
- Serve and Cocktail take the first dish that wears off. One that would stay for good is only eaten by hand.
- The aftertaste a Cocktail puts on an enemy is three times as strong and lasts a tenth of the time.
- Carve splits shots that are things in the world (arrows, fireballs, tridents), not every beam and bolt of a Pathway.
- One Desire halves fear and persuasion. Mobs' taunts never worked on players, so there is nothing to halve.
- The knife, the fire and the stove of key 4 do not grow stronger while Ravenous.
- When there are fewer enemies than heads, every further head in Nine Strikes on the same enemy does half. Two heads from one stump strike at 60% each.
- In the Hydra form a head strikes at half of what it does in Nine Strikes.
- The ring of Sequence 0 takes 2% from a boss and 5% from everybody else.
- A player who is killed drops one head as well, and loses its ability and its point of Appetite.
- The Stomach is empty after a relog or a restart. Eaten abilities, dishes, heads, Appetite and Adapt are saved.
- A rule can be served back only while it is in the Stomach: for 60 seconds, 30 while Sated.
- Convergence makes one body of 60 enemies at most, so that a farm of mobs does not stop the server.
- Convergence, Hunger and Digest Your Own Mind leave peaceful creatures and everyone on your side alone. The Vortex takes a peaceful creature only if you look at it as your mouth opens.
- While things do not fall, a player who hangs in the air has no weight at all, so that a server does not kick them for flying.
- Eating Spirit makes hostile ghosts fall apart, not somebody's allay. Digest Your Own Mind heals for a quarter of its bites, with 3 food a second at most.
- The fifth course ends Contracts, soul pacts and the deals of hired mobs of the enemy, and the seals and marks that enemies have put on you and your friends. The cage of a domain opens as well.

## The idea

- **The food bar is the second resource.** Full is safe, empty is strong. Everybody else is weak when hungry, a Tail Devourer is at its best.
- **The Stomach is the third.** What is thrown at it is ammunition, food or an ingredient.
- **It is made of what it ate.** Bites lend, dishes and characteristics change it for good. Two of them are never the same.
- **Its answer to steel is poor.** A mouth cannot take a sword, so whoever comes close with one has the better hand, until Sequence 1.

## Hunger

| Food | State | What it does |
| --- | --- | --- |
| 14 to 20 | Sated | You heal by yourself as anyone does, and the Stomach digests twice as fast |
| 7 to 13 | Hungry | Nothing |
| 1 to 6 | Ravenous | 40% more damage on everything of this Pathway, bites and grabs reach 2 blocks further, sprinting works, no fear and no persuasion takes hold |
| 0 | Starving | Like Ravenous, and whatever costs food takes health |

- A blow between you and an enemy makes it a fight for 8 seconds. In a fight 1 food is lost every 5 seconds.
- Outside a fight the bar never falls under 6 by itself.
- Missing food is paid in health: half a heart a point, a whole heart from Sequence 4, never the last half heart.
- Plain food does nothing for the bar from Sequence 4 on (its effects, and the hearts of Binge, stay). On Peaceful it does. From then on it lives on bites, morsels and dishes.
- What the Pathway eats also gives 0.6 saturation a point.
- The state and the Appetite stand by the hotbar.

### Appetite

- Everything eaten for good adds 1: an ability from a mob or a characteristic, an artifact, a signature or Beyonder dish, a field dish with Corruption in it.
- Every 5 points make hunger in a fight 10% faster, up to 3 times as fast.
- **Losing yourself:** with 10 Appetite, 5 seconds at zero food make you bite whatever is nearest within 5 blocks for 4 seconds, friends too: 6 damage a second, half of it
  heals you, 3 food. You cannot use abilities or items meanwhile. It never happens from Sequence 1 on.
- Letting an eaten ability go in The Stomach gives its point back.

### The Stomach

Room at Sequence 5 to 0: 3, 5, 7, 9, 12, 15. The morsels stand by the hotbar, the newest last.

| Morsel | From | Spat | Digested |
| --- | --- | --- | --- |
| A shot | An arrow, bullet, fireball, wind charge | The same, 1.5 times as strong | 1 food |
| Energy | Flames, lightning, sonic booms, blasts, beams | A bolt of the same element, 1.5 times what it would have done, 3 blocks wide | 3 food, 3% spirituality |
| An ability | One that was cast at you | You cast it once, for free | 3 food, 5% spirituality |
| Corruption | Eat Corruption | Its target gets all of it | 2 food, 2 hearts. Rot stays with you before Sequence 1 |
| A creature | Swallow Whole | It flies 24 blocks. It and whoever it hits take the health it had left, up to 60 | 6 food, 4 hearts, its taste |
| A seal | Devour the Seal | It stands again as yours for 15 seconds | 6 food, 10% spirituality |
| A rule | Eat a Rule | Served back, once | The world waits twice as long for it. Not by Digest, only by itself |
| A place | Devour the Place | 120 damage within 8 blocks | The food bar and all health |

- Each digests by itself after 60 seconds, 30 while Sated. A creature dissolves at its own pace.
- **Overeating:** one too many, and the oldest goes off inside at half strength.
- Spit is 1.4 times as strong while Ravenous. What is spat does not grow with your Sequence.
- Fire, lightning and Corruption are seasonings.
- A seal that stands again: a ward (3 blocks) or a dome keeps enemies out, stops shots and takes 40% off damage. A wall is 10 by 5. A field (8 blocks) does 8 a second to enemies
  and lets them neither heal nor teleport. A hold holds one enemy for 5 seconds. None is larger than 16 blocks.

### Tastes

A bite lends the gift for 30 seconds. The field dish gives it for 5 minutes and leaves the aftertaste.

| Taste | Creatures | Gift | Aftertaste of the dish |
| --- | --- | --- | --- |
| Spider | Spider, Cave Spider | You climb any wall. | Daylight slows you by 10%. |
| Skeleton | Skeleton, Stray, Bogged, Parched | Your shots do 30% more. | You have 2 hearts fewer. |
| Zombie | Zombie, Husk, Drowned, Zombie Villager, Zombified Piglin | Nothing knocks you back, and you have 2 more hearts. | The sun burns you without a helmet. |
| Creeper | Creeper | A heavy blow bursts out of you: 10 damage within 3 blocks. | Fire hurts you half again as much. |
| Slime | Slime, Magma Cube, Sulfur Cube | Falls do not hurt, you bounce. | You are knocked back twice as far. |
| Enderman | Enderman | One blow in five misses, because you are 4 blocks away. | Water burns you. |
| Blaze | Blaze | Fire and lava do not burn you, and your blows set enemies alight. | You get hungry twice as fast. |
| Witch | Witch | Harmful effects on you last half as long. | Helpful effects on you last a quarter less. |
| Guardian | Guardian, Elder Guardian | You breathe water, and whoever strikes you takes 3 damage. | On dry land you attack 10% slower. |
| Shulker | Shulker | Your blows lift an enemy for 2 seconds. | You sink in water. |
| Phantom | Phantom | Hold the jump key while you fall, and you glide. | Mobs notice you from twice as far. |
| Breeze | Breeze | You can jump again in the air. | Your blows do 10% less. |
| Wither Skeleton | Wither Skeleton | Your blows wither for 4 seconds. | You do not heal by yourself. |
| Warden | Warden | You see everything that moves within 32 blocks, through walls. | Everything within 32 blocks hears you. |
| Livestock | Cow, Pig, Sheep, Chicken | 4 hearts at once. | none |

Livestock is every animal without a line of its own. Its hearts come at once.

## The seven keys

| Key | Wheel | Entries |
| --- | --- | --- |
| 1 | Tramp | Dirty Blow, Hungry Look, Adapt, Scrounge, Gnaw |
| 2 | Glutton | Bite, Crunch, Finish the Plate, Binge, Belch |
| 3 | Gourmet | Read the Menu, Taste of Memory, Season, Pairing, Send It Back |
| 4 | Chef | Field Kitchen, Carve, Flambé, Serve, Cocktail, Bait |
| 5 | Depriver | Swallow, Spit, Deprive, Eat Corruption, Digest, The Stomach |
| 6 | Sea Monster and Hydra | Maelstrom, Swallow Whole, Breach, Mythical Form, Devour the Seal, Nine Strikes |
| 7 | Devouring | Eat a Rule, The Vortex, Devour the Place, Chaos Gastric Juices, Digest Your Own Mind, Convergence, Hunger, Swallow Your Own Tail, The Third Layer |

Abilities eaten from others stand on the wheel of the key they had. A key opens before its Sequence for whoever has one on it. Damage in points grows 15% for each Sequence
past the one the entry unlocks at, and 40% while Ravenous. Bosses are held half as long, players 70%.

## Key 1: Tramp

| Entry | Seq | Cost | What it does |
| --- | --- | --- | --- |
| Dirty Blow | 9 | 30 | Leaps 4 blocks and strikes for 3, 2 more with empty hands. In a row (5 seconds): a kick to the knee, slow for 3 seconds; sand, blind for 2; a headbutt, 5 damage and stunned for 1 |
| Hungry Look | 9 | 45 | Within 12 blocks. It freezes for 1 second, and you do 15% more to it for 10. One of 10 health or less, or no taller than a block, runs for 5 seconds |
| Adapt | 9 | 45 | 3 seconds, within 3 blocks. One place, two from Sequence 5, all from 3. The oldest is lost for a new one |
| Scrounge | 9 | 30 | Within 5 blocks. Barrels, chests, composters, cauldrons, bushes, leaves, crops, sand, clay, gravel, dirt, snow. One in 6 also finds an ingredient. A spot of 2 blocks gives once a day |
| Gnaw | 9 | 0 | 4 health for 6 food. Not with a full bar, and it cannot kill you |

| Adapt | Learned | What it does |
| --- | --- | --- |
| Water | In water | Three times the breath, 40% faster swimming |
| Heat | In a hot biome, on magma, burning | Fire burns half as long, magma and campfires do nothing |
| Cold | In a snowy biome, in snow, freezing | No freezing, powder snow does not hold you |
| Heights | Beside a drop of 10 blocks, or 70 above the sea | 4 blocks more of safe fall |
| Dark | In light 4 or less | You see in the dark |

## Key 2: Glutton

| Entry | Seq | Cost | What it does |
| --- | --- | --- | --- |
| Bite | 8 | 40 | Leaps 3 blocks, 6 damage, half of it heals you, 3 food, its taste for 30 seconds. Keeps an ability of whoever you Deprived. A bite into the sick infects you, until Sequence 4 |
| Crunch | 8 | 60 | It lets go of what it holds for 4 seconds, and its armour counts a third less for 8. Aimed at a block it bites the block out, up to a hardness of 50 (obsidian). Not on somebody with neither |
| Finish the Plate | 8 | 90 | Under 25% of its health (players 15%, bosses 4%) and not stronger than you: dead, no body, and your bar is full. It leaves a cut from Sequence 7 |
| Binge | 8 | 70 | Up to 8 things from the bag, one every 0.35 seconds. What the bar cannot hold becomes extra hearts, up to 6, for a minute. It spares golden food, chorus, honey, stews, dishes and cuts |
| Belch | 8 | 60 | A cone of 6 blocks, 40 degrees to each side: 4 damage, thrown back, sick for 5 seconds. Each foul thing eaten in the last minute (5 at most) adds 2 damage and its own effect |

Foul things: rotten flesh (weakness), spider eye, fermented spider eye, poisonous potato and pufferfish (poison), raw chicken (hunger).

## Key 3: Gourmet

| Entry | Seq | Cost | What it does |
| --- | --- | --- | --- |
| Read the Menu | 7 | 150 | 20 seconds, 32 blocks: a card over whoever you look at. You do 15% more to it until 30 seconds after your last look |
| Taste of Memory | 7 | 200 | Within 15 seconds of a bite or a kill: a Beyonder's Pathway, Sequence, abilities and whom it serves, or the way to a place, to about 10 blocks |
| Season | 7 | 250 | Within 16 blocks, 12 seconds: the right spice by itself. A new one replaces the old |
| Pairing | 7 | 300 | Within 20 blocks: two harms on an enemy become something worse, two good effects on a friend something better |
| Send It Back | 7 | 200 | Within 20 blocks: effects, fire, frost, bleeding, corrosion, blindness, fear, vulnerability, bad luck, seasoning, for as long as they had left |

| Spice | For | What it does |
| --- | --- | --- |
| Salt | The undead, spirits | No healing |
| Pepper | Everyone nothing else fits | A sneeze after 1 second and then every 3: it breaks off a cast |
| Ice | Who burns: on fire, blazes, ghasts, Red Priests | 20% slower, and its fire does nothing |
| Chili | Who is cold or wet: soaked, frozen, sea and snow creatures | 2 damage a second, water does not put it out. Counts as fire for Pairing |
| Vinegar | Constructs, and armour of 12 or more | Armour counts half |

| Pair | What it becomes |
| --- | --- |
| Fire and wet, fire and cold | Steam: 14 damage within 3 blocks, blind for 3 seconds |
| Fire and poison | Fumes: everyone within 5 blocks is poisoned for at least 5 seconds |
| Poison and bleeding | 15% of its health over 5 seconds, a boss 3% |
| Slowness and Weakness | It sleeps for 3 seconds |
| Blind and afraid | It attacks its own side within 16 blocks for 5 seconds. A player, or one who is alone, misses half of its blows |
| Any other two | 5 damage for each harmful effect it has |
| A friend | The two good effects that last longest go up a level for 20 seconds |

| Who | What it remembers |
| --- | --- |
| Pillager, ravager | An outpost |
| Vindicator, evoker, vex, illusioner | A mansion |
| Drowned, cod, salmon, squid | A shipwreck |
| Dolphin, turtle | Buried treasure |
| Tropical fish, pufferfish, nautilus | Ocean ruins |
| Guardians | An ocean monument |
| Blaze, wither skeleton, wither, ghast, magma cube | A Nether fortress |
| Piglins, hoglins, strider | A bastion |
| Enderman, silverfish, endermite | The stronghold, in the End a city |
| Shulker | An End city |
| Warden | An ancient city |
| Breeze, bogged | Trial chambers |
| Witch, frog, slime | A witch's hut |
| Husk, camel, parched | A desert pyramid |
| Ocelot, parrot, panda | A jungle pyramid |
| Stray, polar bear | An igloo |
| Spiders, skeleton, bat, creeper | A mineshaft |
| Sniffer, armadillo | Old ruins |
| All others | A village, in the Nether a fortress or bastion, in the End a city |

## Key 4: Chef

| Entry | Seq | Cost | What it does |
| --- | --- | --- | --- |
| Field Kitchen | 6 | 1200 | A stove within 6 blocks, for 10 minutes. You and your friends may cook on it, from 8 blocks away. One at a time |
| Carve | 6 | 900 | Five cuts within 5 blocks, one every 0.3 seconds, 5 damage each, armour counts half. A death under the knife leaves 2 cuts. From Sequence 5 shots within 4 blocks fall in halves |
| Flambé | 6 | 1100 | A cone of 8 blocks, 35 degrees to each side: 12 damage, 24 to the Seasoned, burning for 5 seconds |
| Serve | 6 | 500 | The first dish in the bag that wears off, for the friend you look at (24 blocks) or yourself |
| Cocktail | 6 | 1000 | The same dish thrown up to 24 blocks, 5 wide. Friends get all of the good part, enemies the aftertaste three times as strong for a tenth of the time |
| Bait | 6 | 1000 | A plate within 16 blocks, for 10 seconds. Mobs within 16 (no bosses) want only it. The first to eat has Poison II for 10 seconds, or Wither if it is undead |

**Cuts.** One kill of yours in 3 leaves a cut from Sequence 7 on, if the creature has a taste. Carve gives 2, Finish the Plate 1. Silverfish and evokers leave cuts for
dishes only. Summoned and built bodies leave nothing, nor does anything when `mobDrops` is off.

### Field dishes

One cut and up to 2 seasonings. 8 food, the taste for 5 minutes (7.5 for a Tail Devourer from Sequence 7), then the aftertaste. At once: 1 dish, 2 from Sequence 5, 3 from 3; a new one
ends the oldest.

| Seasoning | What it does |
| --- | --- |
| Sugar | It lasts three times as long. |
| Blaze Powder | The good part is half again as strong. |
| Honey | No aftertaste. |
| Golden Carrot | Four portions instead of one. |
| Fermented Spider Eye | Only the aftertaste is left. Made for Cocktail. |
| A morsel of fire | Your blows also burn. |
| A morsel of lightning | Your blows also jump to a second enemy. |
| A morsel of corruption | The dish never wears off. Neither does its aftertaste. |

Not together: honey and a fermented spider eye, Corruption with honey, sugar or a spider eye. Livestock neither lasts for good nor has an aftertaste to leave.

### Signature dishes

They change you for good. A Tail Devourer keeps as many as it likes, each for 1 Appetite. Others keep 3 (signature and Beyonder dishes together). Dark Bolt does 12 damage within 24 blocks and costs 900.

| Dish | Made of | What it gives | Aftertaste |
| --- | --- | --- | --- |
| Ice Lemon Fish | Salmon, Ice, Glow Berries, a Red Priest characteristic | Wild creatures take you for a child of the Great Mother: neutral mobs never turn on you. | Bosses notice you too, and always pick you first. |
| Vampire's Consommé | Ghast Tear, Beetroot Soup, a Moon characteristic | Under half your health your wounds close, half a heart a second. | You do 5% less in bright daylight. |
| Moonlit Steak | Rotten Flesh, Fermented Spider Eye, a Chained characteristic | At night your blows do 10% more and you heal slowly, and key 4 gains a dark bolt. | Nightmares. No bed lets you skip the night. |
| Black Insect Cordial | 4 Silverfish Cuts, Slime Ball, Glass Bottle | One bare-handed blow in five paralyses anything shaped like a person for 2 seconds. | Your own hands shake: you attack 5% slower. |
| Clear Broth | Amethyst Shard, Mushroom Stew, a Visionary characteristic | Spirituality comes back 15% faster. | You daydream. The first blow of each fight hurts you 25% more. |
| The Judge's Roast | Cooked Beef, Wither Rose, a Chaos Mist characteristic | You see who deserves to die, and do 10% more to them. | You do 10% less to the innocent. |
| Twins' Stew | Rabbit Stew, Egg, Golden Carrot | Whatever you breed has twins. | Baby animals follow you everywhere. |
| Heart of the Deep | Warden Cut, Echo Shard, Golden Apple | 4 more hearts. | Mobs hear that heart from twice as far. |
| Dragon Ragout | Dragon's Breath, Blaze Cut, Chorus Fruit | Fire and blasts hurt you half as much. | You smoke, so sneaking and hiding work half as well. |
| Teacher's Pot Roast | Evoker Cut, Enchanted Book, 3 Potatoes | Enchanting costs a third less experience. | You lecture. Villagers charge you 10% more. |

### Beyonder dishes

A characteristic of any Sequence. The trait is about half of what its own Beyonders have.

| Pathway | What it gives | Aftertaste |
| --- | --- | --- |
| Abyss | Poison lasts half as long on you. | Healing does 5% less for you. |
| Sun | Fire hurts you half as much. | You glow a little. Mobs notice you from a quarter further. |
| Tyrant | Your breath lasts twice as long, and you swim faster. | You are 3% slower. |
| Moon | Your wounds close by themselves, half a heart every 4 seconds. | Your blows do 3% less in daylight. |
| Left Hand Of Decay | Under half your health you mend, half a heart every 2 seconds. | You smell of the grave. Villagers charge you 5% more. |
| Twilight Giant | Everything hurts you 10% less. | You are 3% slower. |
| Darkness | You see in the dark. | In daylight everything hurts you 3% more. |
| Chained | Your blows do 1.5 more damage. | Under a full moon everything hurts you 10% more. |
| Duke Of Entropy | Villagers sell to you 15% cheaper. | Experience comes 5% slower. |
| Justiciar | You attack 8% faster. | You cannot sneak around the law. Mobs notice you from a quarter further. |
| Hermit | Spirituality comes back 10% faster. | Something whispers. Every few minutes your head swims for a moment. |
| Paragon | You dig 10% faster. | You attack 3% slower. |
| Condenser | Falls hurt you half as much. | You are heavier: you jump 5% lower. |
| Sublunary Eye | You are 10% faster. | You have one heart fewer. |
| Death | The undead notice you from half as far. | Healing does 5% less for you. |
| Chaos Mist | You need no sleep. Phantoms never come for you. | Everything has its price: villagers charge you 5% more. |
| Eternal Edict | Fate is a little kinder to you in small things. | What is meant for you finds you: everything hurts you 3% more. |
| Second Law | Hunger, nausea and weakness last half as long on you. | You get hungry a little faster. |
| Everlasting | You have one more heart. | You talk to yourself. Mobs notice you from a quarter further. |
| Eternal Aeon | You walk up a whole block without jumping. | You attack 3% slower. |
| Wanderer | Space is a little shorter for you: you reach half a block further. | You are 3% slower. |
| Error | One kill in five drops one thing more. | Nobody trusts your hands. Villagers charge you 5% more. |
| Fool | One shot in eight goes right past you. | You have one heart fewer. |
| Frenzied Mage | Under half your health your blows do 10% more. | Healing does 5% less for you. |
| Ferry Man | Whatever you kill carries you on: Speed for 5 seconds. | You are 3% slower. |
| Red Priest | You do 10% more to whatever burns. | Wet, your blows do 5% less. |
| Demoness | You sneak twice as fast. | You have one heart fewer. |
| Profane Presbyter | Each kill gives you back a heart. | In daylight healing does 10% less for you. |
| Mother | Plants near you grow by themselves now and then. | You get hungry a little faster. |
| Visionary | You see how much life is left in whatever you strike. | You attack 3% slower. |
| White Tower | 10% more experience. | You are 3% slower. |
| Door | A blow for a quarter of your health puts you 4 blocks away, once every 20 seconds. | Doors creak where you walk. Mobs notice you from a quarter further. |
| Wheel Of Fortune | One blow in ten does half again as much. | One blow in twenty does half. |
| Hanged Man | A twentieth of what your blows do comes back as health. | You have one heart fewer. |

## Key 5: Depriver

| Entry | Seq | Cost | What it does |
| --- | --- | --- | --- |
| Swallow | 5 | 2500 | 2.5 seconds. What comes from the front goes into the Stomach, from every side from Sequence 3. Not melee, a fall, or what never crosses the space between |
| Spit | 5 | 1200 | The newest morsel, 32 blocks |
| Deprive | 5 | 4000 + 3 food | Within 16 blocks, 45 seconds: its most dangerous ability, 2 from Sequence 4, 3 from 3. Nobody stronger than you, from Sequence 4 also one Sequence above |
| Eat Corruption | 5 | 3000 | Within 16 blocks, or yourself: everything foul becomes one morsel, and it is cured of it |
| Digest | 5 | 0 | Everything but creatures and rules, at once |
| The Stomach | 5 | 0 | Morsels, eaten abilities, dishes, heads. Click a morsel to spit it (1200), right-click an ability to let it go |

- **Most dangerous** goes by the ability's Sequence first, then its price, whether it was just used, and whether it hurts or hinders.
- **Bite** whoever you Deprived and one ability is yours. With more than one you choose, the others go back.
- From a mob it is yours for good, and the mob never has it again. An ordinary creature loses its trick (14 of them have one, those of the Eternal Aeon's Bestiary), and the trick stands on key 5.
- From a player it is yours for 10 minutes and gone from them as long. Their killing you, your death or logout, or their advancing gives it back at once. No Appetite for a borrowed one.
- Never: abilities of Sequence 0, a Uniqueness, abilities that only work inside their own Pathway, and what is itself borrowed.
- An eaten ability costs what it cost its owner.

## Key 6: Sea Monster and Hydra

| Entry | Seq | Cost | What it does |
| --- | --- | --- | --- |
| Maelstrom | 4 | 11000 + 4 food | 8 seconds, 8 blocks round you, 12 in water. Enemies are dragged in: 6 a second, 20 within 2.5 blocks. Ordinary ones under half health are digested: 2 food and a heart each |
| Swallow Whole | 4 | 9000 | Within 8 blocks, no boss, nobody stronger. It loses 8 and 2% of its health a second. A player is out after 5 seconds or 30 damage to you |
| Breach | 4 | 8000 + 3 food | Up to 40 blocks through the ground, 30 blocks a second, nothing reaches you. 24 damage within 5 blocks, thrown 4 high |
| Mythical Form | 4 | 12000 + 4 food | See [Mythical Form](#mythical-form) |
| Devour the Seal | 3 | 18000 | Within 32 blocks: a wall, dome, field, domain, ward or abolished rule of an enemy, or what holds a friend. Aimed at an enemy: its wards, stand-ins and second lives |
| Nine Strikes | 3 | 24000 + 5 food | Within 32 blocks. Your own head bites for 40, the others cast the ability you kept at 60%, or breathe for 24 |

### Eating characteristics

- Sneak + right-click, from Sequence 4. It digests for 3 minutes, one at a time. Then you choose one ability of its Pathway, up to the Sequence of the characteristic. 1 Appetite, and a head.
- **Sun Brooch:** Purification for 1500. Evil and undead within 6 blocks take 8 to 16 damage, and you lose poison and wither. **Monocle:** its gaze for 3000. **Creeping Hunger** and others that
  store abilities: all that are in it. You are asked before an artifact is eaten.
- A Uniqueness only makes you cough.

### Heads

- 8, and your own. They show from Sequence 3. A new one too many asks which gives way; you keep that one's ability.
- Hanged Man, Demoness, Red Priest and Chaos Mist are delicacies: 25% stronger.
- **Where one falls, two grow:** once every 15 seconds a killing blow takes the youngest head instead, and you keep at least 20% health. For 30 seconds it strikes twice at 60%. After 5 minutes it is whole
  again. A new characteristic heals them all.
- Whoever is killed drops one head as a characteristic, and all of them if another Tail Devourer did it.

## Key 7: Devouring

| Entry | Seq | Cost | What it does |
| --- | --- | --- | --- |
| Eat a Rule | 2 | 26000 + 4 food | See [Rules](#rules-and-concepts). Concepts from Sequence 1 |
| The Vortex | 2 | 24000 + 4 food | Up to 6 seconds: a cone of 40 blocks, 25 degrees to each side, follows your eyes. A peaceful creature is spared unless you look at it as your mouth opens. You walk 60% slower. Whoever is within 2.5 blocks of your mouth is held: ordinary creatures are gone, others lose 12% of their health a second, players 8%, bosses 2%. 2 food for each second of eating, 1 for each shot. Again to end it |
| Devour the Place | 1 | 48000 + 6 food | A sphere of 12 blocks, up to 64 away, after 2 seconds in which the teeth are seen. 120 damage. Under 40% health it is digested, but no boss and nobody stronger than you. The blocks are back after 5 minutes. Chests stay, and so does what a painting, an item frame or a leash hangs on. The place is a morsel |
| Chaos Gastric Juices | 1 | 42000 + 6 food | 20 blocks for 15 seconds, where you poured it. 3% of the health a second, a boss 0.5%, and each second one good effect, then extra hearts and wards, then 10% of the armour, 90% at most. What is foul on friends dissolves too. What dies in it leaves nothing |
| Digest Your Own Mind | 1 | 20000 | 15 seconds. No keys. No fear, sleep, madness, voice, hold or harmful effect. Each second 45 damage to every enemy in sight within 8 blocks, a quarter of it heals you, up to 3 food |

### Rules and concepts

- **Look at the ground** (32 blocks) and the rule is gone within 48 blocks for everyone but you and your friends. **Look at an enemy** and only they lose it, for twice as long.
- It comes back after 1 minute at Sequence 2, 2 at 1, 3 at 0. A clock shows when. Your death or a relog gives everything back.
- It lies in your Stomach. Spit serves it back once, and the world has it again. After 60 seconds there (30 while Sated) it is digested: the world waits twice as long, and it cannot be served any more.
- Several at once are possible, one morsel each. Opening the menu is free.
- Served back, what does damage grows with your Sequence and while Ravenous, and reaches 48 blocks round where you look unless it says something else.

| Rule | While it is eaten | Served back, once |
| --- | --- | --- |
| Light shines | It is pitch dark for them. Sun, torches and holy light do nothing, even ones made afterwards. | It is noon for 10 seconds: enemies are blind for 4, the undead and the evil burn for 60. |
| Fire burns | No flame hurts or spreads, and their fire abilities do nothing. | Everything hostile within 16 blocks burns for 10 a second, 6 seconds long, and nothing puts it out. |
| Things fall | Enemies float off the ground and hang there. | Everything hostile is slammed down: 50 damage, and held for 2 seconds. |
| Wounds close | Nothing heals them. | You and your friends are whole again. |
| Edges cut | Their weapons, claws and teeth do a quarter of their damage. | Your next 5 blows go through armour, wards and stand-ins. |
| Armour holds | Their armour, shields and wards count for nothing. | For 8 seconds nothing gets through to you or your friends. |
| What is thrown arrives | Their shots and beams drop to the ground. | For 10 seconds nothing you send can miss. |
| Here leads to there | No teleport, door or portal works for them. | Five steps to any spot you can see: press sneak twice, quickly, for each. |

| Concept | While it is eaten | Served back, once |
| --- | --- | --- |
| Emotions | They feel nothing: no courage, no rage, no blessing holds, and mobs stop fighting until they are struck. | All of it comes back at once: they flee in tears for 6 seconds. |
| Memories | They forget whom they are fighting, and the last 3 abilities they used. | You remember for them, and cast those three. |
| Spirit | Their spirituality is gone. Ghosts, summons and marionettes fall apart. | You and your friends are full of spirituality again. |
| Consciousness | They stand empty for 4 seconds, and every hold on them lasts twice as long. | For 10 seconds nobody on your side can be stopped, silenced or put to sleep. |
| Day and Night | There is neither. What feeds on the sun, the moon or the dark gets nothing. | You choose which of the two it is now. |
| Good and Evil | Every good effect on them is gone, and every bad one on your side. | All the evil you ate lands on one enemy. |
| Order | No rule, Decree, contract or domain of theirs holds, and servants forget their masters. | One word that everyone hostile obeys: they kneel for 3 seconds. |
| Disaster | No storm, plague, explosion or misfortune of theirs happens here. | All of them happen to one enemy: 150 damage in 5 seconds. |

## Sequence 0

| Entry | Cost | What it does |
| --- | --- | --- |
| Convergence | 62000 + 6 food | 20 seconds, 96 blocks around a spot up to 64 away. Enemies drift there through walls and out of roots. 60% of what is done to one is done to the others, 60 of them at most, the nearest to the middle first. Items and experience come to you |
| Hunger | 58000 + 6 food | 30 seconds, 96 blocks. Mobs that are not stronger than you hunt each other. A player's bar is empty after 5 seconds. Whoever starves loses 2 a second and gives you 1 food and half a heart. Eating or biting gives 5 seconds of peace |
| Swallow Your Own Tail | 30000 | 6 seconds as a ring: nothing reaches you, and you can do nothing. Your health runs out, then each morsel, harmful effect, head and blow that struck the ring (10 at most) bursts out for 20 damage within 24 blocks. Then full health, all heads, no harm, an empty Stomach. The first time each day 1 heart for good, up to 10 |
| The Third Layer | 78400 + 10 food | 64 blocks round where you stood, six courses, 5 seconds apart. Everyone inside reads which one is next. Only your death stops it |

Swallow Your Own Tail starts by itself at a killing blow when no head can fall, once every 10 minutes. A Decree against stand-ins forbids it.

| Course | What it does to enemies |
| --- | --- |
| 1. Emotions and memories | All blessings gone. Mobs forget whom they fought for 5 seconds |
| 2. Spirit and consciousness | Their spirituality is gone, a player's and a Beyonder mob's. All are held for 2 seconds |
| 3. Flesh and blood | 25% of their health, bosses 5%. You are healed for all of it |
| 4. Night and day | Night for 10 seconds, and they see nothing. You do |
| 5. Good and evil, order and disaster | Every domain, rule, dome, wall, field, ward, Contract and soul pact ends, what was conjured is gone and other servants forget their masters. Seals and marks of the enemy on you and your friends end too |
| 6. The rules of the world | The ground within 24 blocks is gone for 5 minutes. Under 40% health they are digested, others take 150, bosses lose 10% |

Each course takes 10% of your health as well, and it can kill you, or cost you a head. While you are a ring it takes nothing: swallow your own tail during the sixth.

## Passives

| Seq | Passive | What it does |
| --- | --- | --- |
| 9 | Iron Stomach | Raw, rotten and poisonous food does no harm |
| 9 | One Desire | Fear lasts half as long, and the Resonance of an Everlasting sinks in half as deep. Neither while Ravenous |
| 8 | Strong Teeth | 2 more hearts. Sneak + right-click eats, each for a minute: bone (1 more heart), coal or charcoal (blows burn 4 seconds), iron (2 armour), gold (2 extra hearts), diamond (4 armour) |
| 7 | Refined Palate | Food fills 25% more, dishes last half again as long |
| 7 | Leftovers | One kill in 3 leaves a cut |
| 6 | Knife Skills | 20% of all armour does not count against you |
| 5 | Sense of Danger | The most dangerous enemy within 32 blocks glows, with the name of its worst ability |
| 4 | Partial Godhood | 4 more hearts, Resistance I, endless breath, 80% faster swimming |
| 4 | Nothing Lives in Me | A parasite, a planted Secret or a disease is digested after 3 seconds, 3 food each |
| 3 | Prayers | Prayers to the Primordial Hunger from 256 blocks. Answering costs 1500 and gives you 5 levels and 6 food; the worshipper is fed, cleansed, and has a taste for 10 minutes |
| 2 | Crumbs | Shots and energy under 15 damage vanish within 4 blocks, 1 food each |
| 1 | Cleanser | What is foul on you lasts 2 seconds. Dishes have no aftertaste any more. You cannot lose yourself |
| 1 | Nothing Is Left | What you kill leaves no body, no ghost, and nothing brings it back |
| 0 | Everything Comes to You | Where chance decides between you and an enemy it is rolled twice, and you get the better one |

## Mythical Form

One for every Sequence. 12000 + 4 food, ending it is free. Death, relog or another dimension ends it. The damage cut comes on top of armour.

| Seq | Form | Lasts | Damage taken | What it does |
| --- | --- | --- | --- | --- |
| 4 | The Sea Monster | 30 s | 50% less | You swim through solid ground (sneak to dive). Whoever you pass within 2.5 blocks takes 12 once a second and gives 1 food. From inside the ground you feel enemies within 24 blocks. The bar is empty afterwards |
| 3 | The Hydra | 45 s | 35% less | Twice as large, 3 blocks more reach. Every second one head strikes within 24 blocks at half of its strength in Nine Strikes |
| 2 | The Angel of Devouring | 60 s | 35% less | You fly, 1.5 times as large, 2 blocks more reach. Enemies and items within 12 blocks are drawn in, shots end 4 blocks away |
| 1 | Chaos Gastric Juices | Until ended | 25% less | Blows by hand and shots sink in: no damage, 1 food at most once a second. Abilities still hurt |
| 0 | The Tail Devourer | Until ended | 40% less | 1.6 times as large, 2 blocks more reach. Every 10 seconds the ring eats 5% of your health, gives back 20%, and takes 5% from every enemy within 32 blocks, 2% from a boss |

## Look and sound

- **Colours:** wine red (#A8324A), bone white (#F2EAD8) for teeth, copper (#C77B43) for the kitchen, near-black (#140B12) for the dark behind the teeth. What is in the Stomach has every colour at
  once, like oil on water.
- **What turns up everywhere:** teeth, the taotie (the old bronze mask with two eyes and no lower jaw), a table that is laid.
- **Unsettling, never gory.** Things vanish into the dark.

| Command (game masters) | What it shows, without casting anything |
| --- | --- |
| `/taildevourerfx NAME` | The hunger and keys 1 to 4 (`TailDevourerFxPreview`) |
| `/taildevourerfxhigher NAME` | Keys 5 and 6, heads and forms (`TailDevourerFxHigherPreview`) |
| `/taildevourerfxhighest NAME` | Key 7 and Sequence 0 (`TailDevourerFxHighestPreview`): `eat_RULE`, `serve_RULE` and `take_RULE` for all sixteen, `the_third_layer` or `course_1` to `course_6` |

`NAME` is `all`, a group (`chef`, `forms`) or one display (TAB lists them). A new effect gets a line in `SHOWS`.

### Making them again

Everything is drawn and played by scripts in three folders under `tools/model_gen` (Python with Pillow and numpy; the sounds also need ffmpeg). Run them from the root of the project.

```
A=src/main/resources/assets/circle_of_inevitability
python3 tools/model_gen/tail_devourer/generate.py $A                                models, their textures and particles
python3 tools/model_gen/tail_devourer/generate.py $A --only models --models "higher/head_ jaws"
python3 tools/model_gen/tail_devourer_pictures/generate.py $A                       icons, small pictures, items
python3 tools/model_gen/tail_devourer_sounds/sounds.py $A                           every sound, sounds.json and the subtitles
python3 tools/model_gen/tail_devourer_sounds/sound_check.py $A /tmp/sounds          measures them and draws a sheet
python3 tools/model_gen/tail_devourer/look.py --big /tmp/a.png jaws                 a model from its sides
python3 tools/model_gen/tail_devourer/scenes.py /tmp/a.png bite:2,5 bite:5@you      ticks of an effect, without the game (@you: first person)
```

| Script | What it makes |
| --- | --- |
| `tail_devourer/kit.py`, `textures.py`, `skins.py` | What models are built from (fang, teeth, flap, tube, frames) and painted with |
| `tail_devourer/maw.py`, `kitchen.py`, `street.py` | Mouths, the stove and its dishes, the Tramp's things |
| `tail_devourer/beasts.py`, `forms.py`, `deep.py` | Heads and necks, the forms, the sea and the whirl |
| `tail_devourer/things.py`, `carve.py`, `feast.py` | Every rule and concept, whole and bitten; the mouth in the sky, the box, the great teeth, the ball of yarn |
| `tail_devourer/particles.py` | Wisps, crumbs, drops, sparks, feathers |
| `tail_devourer_pictures/icons.py`, `pictures.py`, `items.py` | The icons of the wheels, small pictures (`textures/gui/tail_devourer`), cuts and dishes |
| `tail_devourer_sounds/sounds.py`, `sounds_higher.py`, `sounds_highest.py`, `belly.py` | Keys 1 to 4, keys 5 and 6, key 7; the workbench of teeth, belly and cutlery |

A new sound is a function in one of those files with its line in the list, and its name in `ModSounds.TAIL_DEVOURER`. An effect plays it with `play(sl, at, "name", volume, pitch)`. A name without a
file is silent, and the test `tail_devourer_sounds` finds it.

## Balance and counterplay

- **Use steel.** A mouth cannot take a sword, a fist or a fall. Plain weapons work on it until Sequence 1.
- **Overfeed it.** A few cheap shots fill the Stomach, and the next one goes off inside.
- **Do not let it bite you.** Deprive alone gives your ability back after 45 seconds. A bite makes it 10 minutes.
- **Starve it.** In a fight it loses food every 5 seconds, faster the more it has eaten. With nothing to bite it eats itself, then its friends.
- **Kill it,** and you have back at once what it took from you, and one of its heads as well.
- A killing blow is answered by a head first (Sequence 3), then by Swallow Your Own Tail (0). Only one of them answers each blow.

### Against other pathways

| Pathway | What happens when they meet |
| --- | --- |
| Twilight Giant, Red Priest up close | The hardest fight: steel cannot be swallowed. Crunch, and later the rule that edges cut |
| Sun, Tyrant, Paragon | The best meal: light, lightning, rays and shells all go down |
| Second Law | Eat Corruption takes its disease out whole. Biting a sick body infects until Sequence 4, and Rot cannot be digested before 1 |
| Everlasting | A voice cannot be swallowed. Persuasion works half as well and not at all on the Ravenous, and from Sequence 4 its Secrets are digested |
| Error | From Sequence 4 its parasite is digested |
| Duke Of Entropy, Justiciar, Chaos Mist | Decrees, abolished rules, domains and mists are food for Devour the Seal |
| Wheel Of Fortune | Fate cannot be eaten. At Sequence 0 it leans your way |
| Another Tail Devourer | Whoever wins gets all the other's heads as characteristics |

## Beyonder mobs of this pathway

They are **hungry**: food on the ground within 14 blocks draws those of Sequence 9 to 5 before you do, and they spend 2 seconds eating it.

| Seq | How the mob fights | What the player learns |
| --- | --- | --- |
| 9, 8 | Dirty tricks, then bites that heal it | Keep your distance, throw it a steak |
| 7, 6 | Seasons you for its pack, throws cocktails, feeds its friends (10 health within 24 blocks) | Kill the cook first |
| 5 | Its mouth stands open for 3 seconds, and the first shot or spell comes back 1.5 seconds later. Deprives you and chases you for 8 seconds to bite | Watch for the mouth, use a sword, stay away from the teeth |
| 4 | A fin circles you for 2.5 seconds, the ground bubbles for 1.6, then it comes up within 5 blocks. A Mythical Form for 20 seconds under half health | Step out of the ring |
| 3 | 3 to 8 heads, up to 4 strike one after another at half strength. Nine Strikes under 80% health, after 1.5 seconds of warning | Each killing blow costs it a head. Get out of sight |
| 2, 1 | Eats the light or healing within 48 blocks for 20 seconds, then the Vortex for 6 seconds: a cone of 40 blocks after 1.5 seconds of warning, 12% a second at its mouth, a player 8% | Finish the fight or leave, step out of the cone |
| 0 | The Third Layer once, under half health: six courses, 5 seconds apart, within 64 blocks | Get out before the sixth |

From Sequence 3 one of its heads drops as a characteristic, besides its own.
