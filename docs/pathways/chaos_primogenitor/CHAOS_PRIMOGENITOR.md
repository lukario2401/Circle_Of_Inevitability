# Chaos Primogenitor

The Villain pathway of the Mother Goddess of Depravity (Lord of the Mysteries), named after its Sequence 0: Villain 9, Gardener 8, Heretic
Spellmaster 7, Sower 6, Banshee 5, Madame 4, Divine Mother 3, the Supreme 2, Valley God 1, Chaos Primogenitor 0. It is the pathway that
gives life and then owns whatever lives because of it: plants, blood, children, the dead, stone, and at last the attacks thrown at it.

This page has two halves: how it is built (for whoever changes it), then every rule and number. In the game, `/beyonder` shows the same
abilities as a guide.

## Where things are

Package `blasphemy_slate/beyonder_characteristics/chaos_primogenitor`. Every key is a wheel (sneak + key chooses, the key alone fires the last pick),
nothing has a cooldown. The wheels, their entries, their hover texts and what each costs in spirituality and in Life are all in `ChaosPrimogenitor`.

| Key | Wheel | From | Class |
| --- | --- | --- | --- |
| 1 | Villain | 9 | `PrimogenitorVillain` |
| 2 | Gardener | 8 | `PrimogenitorGardener`, `Herbs` (herbs and bottles) |
| 3 | Heretic Spellmaster (a list) | 7 | `PrimogenitorLands` (circles, your ground), `PrimogenitorBlood`, `PrimogenitorCurses` (words, flame, ritual, command) |
| 4 | Sower (a list) | 6 | `PrimogenitorSower` (casts), `PrimogenitorSeeds`, `PrimogenitorChildren`, `PrimogenitorCradle` (its page), `PrimogenitorBestow` |
| 5 | Banshee | 5 | `PrimogenitorBanshee`, `PrimogenitorSummons` |
| 6 | Madame and Divine Mother (a list) | 4 | `PrimogenitorParamita`, `PrimogenitorCarriage`, `PrimogenitorMadame` with `PrimogenitorDead`, `PrimogenitorForms` (Mythical Form), `PrimogenitorConception` and `PrimogenitorNatures` |
| 7 | Reality, Life, Original Sin (a list) | 2 | `PrimogenitorReality` with `PrimogenitorArms`, `PrimogenitorValley` with `PrimogenitorTwins` and `PrimogenitorRisen`, `PrimogenitorSin`, `PrimogenitorUnborn`, `PrimogenitorUniverse` |

- **Life:** `PrimogenitorLife`. An ability asks it for `amount(one)`, `cap(one)` and `inFight(one)`, and calls `give(one, life)`. What an entry costs in Life is
  a number in its `entry(...)` line in `ChaosPrimogenitor`; the wheel refuses it and pays it. Never pay it in a cast.
- **Strength:** `ChaosPrimogenitor.might(caster, sequence)` is what damage is multiplied by: 15% for each Sequence past the one the ability unlocks at, and 1.4
  while they burn their own life. `spell(caster, sequence)` is for key 3: the ground counts too. `growth(caster, sequence)` is the 15% alone.
- **Blows:** `ChaosPrimogenitor.strike(caster, target, damage)`. A third of it comes back as Life when the target is alive.
- **Your ground:** `PrimogenitorLands.onGround(caster)` and `isGround(caster, at)`. Something else that should count as ground: `PrimogenitorLands.addGround(...)`.
- **Seeds and children:** `PrimogenitorSeeds.plant(owner, host)`, `PrimogenitorChildren.born(...)`, `adopt(...)`, `isChildOf(...)`.
- **Passives:** `PrimogenitorPassives` (9 to 5 and Partial Godhood), `PrimogenitorDivinity` (4 to 0), `PrimogenitorWorld` (the world strikes back).
- **Events** arrive in `PrimogenitorPart`: a class that implements it and stands in `ChaosPrimogenitor.PARTS` hears every moment it asks for. The order of that
  list decides who answers a killing blow first.
- **Mobs:** `PrimogenitorMobs` (keys 1 to 4), `PrimogenitorHigherMobs` (keys 5 to 7).
- **Looks:** `PrimogenitorFx` (keys 1 to 4), `PrimogenitorFxHigher` (keys 5 and 6), `PrimogenitorFxForms` (the forms), `PrimogenitorFxHighest` (key 7).
  The ability classes only call those, they spawn and play nothing themselves. See [Look and sound](#look-and-sound).
- **Items:** `primogenitor_herb`, `primogenitor_bottle`, `primogenitor_nest`, `primogenitor_egg` (`PrimogenitorEggItem`, what Unborn leaves).
- **Helpers made for it**, for any pathway ([SPELL_KIT.md](../../SPELL_KIT.md)): [`Reserve`](../../SPELL_KIT.md#reserve-a-second-pool),
  [`Offspring`](../../SPELL_KIT.md#offspring-it-takes-after-another-and-grows-up), [`HeldShield`](../../SPELL_KIT.md#heldshield-a-body-held-before-you),
  [`Captives`](../../SPELL_KIT.md#captives-in-but-not-out), [`StandsOn`](../../SPELL_KIT.md#standson-dead-but-still-on-their-feet),
  [`HidesIn`](../../SPELL_KIT.md#hidesin-inside-a-block-of-a-kind), [`Hatchery`](../../SPELL_KIT.md#hatchery-an-egg-to-come-back-from),
  [`Scenery`](../../SPELL_KIT.md#scenery-a-place-that-looks-different), [`Seclusion`](../../SPELL_KIT.md#seclusion-a-world-of-its-own),
  [`Coach`](../../SPELL_KIT.md#coach-a-vehicle-with-seats), [`BornAttack`](../../SPELL_KIT.md#bornattack-an-attack-comes-to-life),
  [`Unborn`](../../SPELL_KIT.md#unborn-younger-step-by-step).
- **The guide** `/beyonder` shows: `PrimogenitorGuide`. Texts, numbers and icons come from the wheels, the lists and the constants, so most of it changes by itself.
- **Tests:** `./gradlew runGameTestServer -PchaosPrimogenitorTests` runs all of them, `-PonlyTests=chaos_primogenitor_guide*` only those whose name fits. They are
  in `Primogenitor*GameTests`.

## Adding to it

Nearly everything here is a list, and a new thing is one more entry in it. Pictures are drawn in `tools/model_gen/chaos_primogenitor_pictures`: small ones in
`pictures.py`, wheel icons in `icons.py`, items in `items.py`.

| New | Where |
| --- | --- |
| [A herb or a bottle](#a-new-herb-or-bottle) | One line in `Herbs.HERBS` or `Herbs.BOTTLES`, a picture, an item texture |
| [A word](#a-new-word) | One line in `PrimogenitorCurses.WORDS` |
| [Something else to sow in](#a-new-soil) | One line in `PrimogenitorSeeds.SOILS` |
| [A summon](#a-new-summon) | One entry in `PrimogenitorSummons.KINDS` and its look |
| [A kind of Paramita](#a-new-kind-of-paramita) | One block in `PrimogenitorParamita`, a biome file, its look |
| [A nature of the little god](#a-new-nature) | One class in `PrimogenitorNatures`, one word in `ALL`, its look |
| [A law of the world](#a-new-law-of-the-world) | One line in `PrimogenitorWorld.LAWS` |
| [A sin](#a-new-sin) | One line in `PrimogenitorSin.SINS` |
| [Something that gets up](#a-new-thing-that-gets-up) | One line in `PrimogenitorReality.THINGS`, or in `MATTERS` for a giant |
| [A wheel entry](#a-new-wheel-entry) | Its cast, an `entry(...)` in `ChaosPrimogenitor`, an icon, its numbers in `PrimogenitorGuide` |

Smaller lists that work the same way: what Prune cuts off a friend (`PrimogenitorGardener.FOUL`), which crops Mow can reap (`CROPS`), what New Life Ritual takes off
(`PrimogenitorCurses.addShed`), what makes somebody cursed for Heretic Sight (`PrimogenitorPassives.CURSED`), what Bestow Life does to whom
(`PrimogenitorBestow.GIFTS`), whom Paramita pulls in (`PrimogenitorParamita.addPull`), lines on the Cradle's page (`PrimogenitorCradle.addPage`), the fruit of the oak
(`PrimogenitorForms.FRUIT`), how a creature is doubled (`PrimogenitorTwins.addWay`), the holds a Supreme slips out of (`PrimogenitorDivinity.HOLDS`).

### A new herb or bottle

```java
new Herb("nightcap", "Nightcap"),                                                     // HERBS: Garden Bed offers it from then on

new Bottle("sleeping_draught", "Sleeping Draught", "nightcap", 2, ChaosPrimogenitor.GARDENER,      // BOTTLES: its herb, how many, from which Sequence
        "You see everything in the dark for a minute. Thrown, it puts enemies to sleep for 2 seconds.",
        (one, sl) -> one.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1200)),          // whoever drinks it
        (thrower, one) -> Slumber.put(one, Spells.holdLength(one, 40), Slumber.Kind.SLEEP)),       // an enemy where it breaks; null: a good bottle, friends there have what it does when it is drunk
```

Concoct, the item, throwing, the creative tab and the bottle's card in the guide know it from then on. Draw `herb_nightcap` and `bottle_sleeping_draught` (`pictures.py`), the items
`primogenitor_herb_nightcap` and `primogenitor_bottle_sleeping_draught` (`items.py`) with a model each, and add a case to `items/primogenitor_herb.json` and
`items/primogenitor_bottle.json`. How the herb stands in its bed is a line in `PrimogenitorFx.HERBS`, how the bottle breaks one in `BREWS`.

### A new word

One line in `PrimogenitorCurses.WORDS`. Two of the list are laid on each enemy, by chance.

```java
new Word("cold_hands", "Your hands are cold.", 100, 20, null, (word, sl) -> Spells.keepEffect(word.target, MobEffects.MINING_FATIGUE, 1, 40)),
//        id, what they read, ticks, how often the last one runs, once when it takes hold, every beat
```

Draw `word_cold_hands`, add its sign to `PrimogenitorFx.WORDS`, and a line `word(...)` in `PrimogenitorGuide.spells`. The test `chaos_primogenitor_guide_entries` finds the ones without a card.

### A new soil

`PrimogenitorSeeds.SOILS`. The first that fits counts, so put the narrow ones first. `lacks` says why it cannot grow there now ("" when it can): then nothing is paid.

```java
new Soil("composter", sown -> sown.host() == null && sown.state().is(Blocks.COMPOSTER), sown -> "",
        sown -> dropNest(sown.sl(), sown.at())),                     // sown: owner, sl, host (null for a block), block, at, state()
```

### A new summon

One entry in `PrimogenitorSummons.KINDS`: the menu, the numbers, the growth with the Sequence, how many at once and the card in the guide are done by that.

```java
new Kind("hound", "Hound of the Abyss", ChaosPrimogenitor.MADAME, 3, 40, Gait.WALKS,       // from which Sequence, how many come, health, how it gets about
        (one, target, lord, sl) -> one.blow(target, lord, sl, 6),                         // every second beside its target
        null, "Three of them, 40 health each. They strike for 6."),                      // null, or something it does every tick
```

`Gait.WALKS` goes on its feet, `DRIFTS` goes through walls after whom it fights, `OWN` moves only as its beats say. Its look: a model in `PrimogenitorFxHigher` (beside the wraith's) and `summon_hound` in `pictures.py`.

### A new kind of Paramita

One block in `PrimogenitorParamita`, and its name in `KINDS` before the Wilderness: the kinds are asked from first to last, and the Wilderness takes what is left.

```java
static final Kind DUNES = new Kind("dunes", "The Dunes", "The sand buries whoever is slow.", (sl, at) -> sl.getBiome(at).is(Biomes.DESERT),
        Scenery.look().ground(Blocks.SAND, Blocks.SANDSTONE).biome("circle_of_inevitability:paramita_dunes").fog(0xE8D8A8, 18, 60),       // what everybody sees
        20, (land, foes) -> foes.forEach(one -> Spells.keepEffect(one, MobEffects.SLOWNESS, 1, 30)),                                   // every so many ticks
        false, false);                                                                 // whoever dies gets up on your side; enemies cannot heal
```

Then a biome file `data/circle_of_inevitability/worldgen/biome/paramita_dunes.json` (copy one, change the colours of the sky, the water and the leaves), its look when it unfolds in `PrimogenitorFxHigher.paramita`, the picture
`paramita_dunes`, and its numbers in `PrimogenitorGuide.land`. Blocks are never changed: see [Scenery](../../SPELL_KIT.md#scenery-a-place-that-looks-different).

### A new nature

A small class in `PrimogenitorNatures`, and `new Spring()` in `ALL`. The names at the end are the Pathways that feed it: they are asked before the kind of damage. What nothing claims feeds the Stars.

```java
private static final class Spring extends Nature {
    Spring() {
        super("spring", "Spring", 0xA9E07A, CRY, "you heal a heart a second.", source -> false, "Mother");      // id, name, colour, how far it cries, what it gives, what damage feeds it, Pathways
    }

    @Override void second(Little little, ServerLevel sl) { Healing.apply(little.owner, 2); }

    @Override void cries(Little little, ServerLevel sl) {
        for (LivingEntity one : criedAt(little, sl)) Root.apply(one, Spells.holdLength(one, 80), RootRestriction.MOVE);
    }
}
```

Other moments: `tick`, `wards` (a blow is about to land; true: it does not), `struck`, `dealt`, `ends`, and `strength` for the damage of its bearer and their children. Take its Pathway out of the nature that
had it. Then the picture `nature_spring`, its body in `PrimogenitorFxHigher.GODS`, its cry there, what a mob's enemies are told in `PrimogenitorHigherMobs.READY`, and its card in `PrimogenitorGuide.nature`.

### A new law of the world

One line in `PrimogenitorWorld.LAWS` and what it does. It returns false when it means nothing to that attacker, and another law comes instead.

```java
new Law("light", PrimogenitorWorld::light)

private static boolean light(LivingEntity victim, LivingEntity attacker, ServerLevel sl) {
    if (Blind.isBlind(attacker)) return false;
    Blind.apply(attacker, Spells.holdLength(attacker, 40));
    return true;
}
```

Picture `world_light`, its look in `PrimogenitorFxHighest`, a line `law(...)` in `PrimogenitorGuide.origin`.

### A new sin

`PrimogenitorSin.SINS`: the first in the list is what the first harm does, and after the last one it begins again at none. `new Sin("Your shadow", (field, sinner, sl) -> ...)`. `MIND_FROM` and `SPIRIT_FROM` say from which sin on
blows go astray and casting is dear, and stay until the last one: move them when you put something before them.

### A new thing that gets up

Something that is looked at is a line in `PrimogenitorReality.THINGS`: when it is this one, how it gets up (false: it cannot), and what the caster reads then. The first that fits counts.

What a giant is made of is a line in `MATTERS`:

```java
new Matter("bone", state -> state.is(Blocks.BONE_BLOCK), 100, 20, 0, one -> Enfeebled.apply(one, "bone_giant", 0.2f, 60)),
//          its look, which blocks, health, damage, reach (0: as far as its arms), what its blow leaves behind
```

Whatever fits none of them is stone. Its look goes into `PrimogenitorFxHighest.giant`.

### A new wheel entry

1. The cast, in the class of its key. It returns `DONE` when it went off, `FREE` when it costs nothing this time, `REFUSED` when nothing happened (nothing is paid then).

   ```java
   static AbilityWheel.Result thorn(ServerPlayer player, ServerLevel sl) {
       LivingEntity target = Spells.aimEnemy(player, sl, 16);
       if (target == null) return ChaosPrimogenitor.refuse(player, "Nobody there.");
       ChaosPrimogenitor.strike(player, target, 6 * ChaosPrimogenitor.might(player, ChaosPrimogenitor.GARDENER));
       return AbilityWheel.Result.DONE;
   }
   ```
2. In `ChaosPrimogenitor`: `entry(GARDENER_KEY, "thorn", "Thorn", GARDENER, 60, 0, PrimogenitorGardener::thorn, "...")`. The two numbers are spirituality and Life. The hover text gets " Costs N Life." by itself.
3. The icon `thorn` in `icons.py`.
4. Its numbers in `PrimogenitorGuide.details(...)`. The test `chaos_primogenitor_guide_entries` fails without them.

A mob can use it too if the work is done in a method that takes a `LivingEntity`, and the cast above only aims and calls that.

A whole new part (its own class with its own moments) implements `PrimogenitorPart` and stands in `ChaosPrimogenitor.PARTS`.

## Where the build differs from the wiki and the plan

**From the wiki:**

- Almost all of key 1 is invented. The wiki gives a Villain fear and good fighting, nothing else. The Gardener's tools and four concoctions are the wiki's, what is done with them is not.
- A seed is thrown like a stone and grows like a plant. Nobody is touched and nobody carries anything but a leaf.
- The wiki shows one nature, the Eternal Blazing Sun, and no list of Paramitas. The other eight natures and the five kinds are invented.
- You keep your own skin. At Sequence 5 you get the wings and the voice. The Mythical Forms are wood, stone, a tree and a shell of stars.

**From the plan:**

- Command Evil takes only what has 60 health or less before Sequence 4, and never a Beyonder of a stronger Sequence.
- A second heart takes a place among the seeds that are out. Trees and nests are counted by themselves, as many of each as there may be seeds.
- A fruit that opens when there is no room for a child leaves its nest and 20 Life.
- Three giants, four of the risen, two of one's own blood doubles and twelve creatures born of attacks are the most one can have at a time. One more, and the oldest goes.
- Black Flame takes 60% of the strength at most, and the strength comes back within 3 seconds after it went out.
- Evil Word has to be heard: the deaf get none of it.
- The Orchard also unfolds in a taiga. A Beyonder mob always unfolds the Wilderness.
- Conception gives back up to half of its Life when it was not filled: the less it was fed, the more.
- War's cry takes the weapon out of a mob's hand for 6 seconds. A player keeps theirs, and the hand does nothing for as long, so that nothing can be lost.
- The body of the Supreme that can be struck is 12 blocks high and that of the oak 9, though they look like 16 and 40.
- A law of the world that would mean nothing to that attacker is passed over for another.
- The passives that keep a body alive (Carried on, a quarter of the health at most, shedding, slipping out of holds) are for players. A mob has only the seeds of Sequence 1 and 0, so that it can be killed.
- The Next Universe: one death feeds it with that creature's health, 200 at most. A child that is sent counts twice, and one from the Cradle is never sent. Sneaking for a second sends them, one a second, and 20 Life with each.
- More than 150 max health counts as a boss, here as everywhere in the mod.

## The idea

- **You go into a fight alone and come out with a family.** The longer it lasts and the more that is alive takes part in it, the stronger you are.
- **Two hands.** Most entries do one thing to an enemy and the opposite for a friend. Alone it is a fighter, in a group a healer, with the same keys.
- **You are weak** in the first ten seconds, away from your ground, against what is not alive, and against anyone who goes for the children first.

## Life

From Sequence 7, by the hotbar.

| Sequence | 7 | 6 | 5 | 4 | 3 | 2 | 1 | 0 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Holds | 60 | 90 | 120 | 160 | 200 | 260 | 340 | 440 |

| What fills it | How much |
| --- | --- |
| Damage of this Pathway to something alive | A third of it |
| Something alive dies within 16 blocks | 5, for a Beyonder 15 |
| A captive, while the Undying Lands are awake | 3 a second, for 20 seconds |
| Harvest | 10 for a seed, 20 for a sprout |
| A nest, a Nest Tonic | 20, 40 |
| Surgery on an enemy | 30 |
| A child of yours falls | 10 |
| A prayer you answer | 15 |

- **Nothing** comes from golems, the undead, spirits, summons and your own children.
- **Empty:** your blood pays, 1 health for every 3 Life, never the last two hearts. Then the entry is refused.
- **It leaks at Sequence 7 to 5:** out of a fight a full pool falls to half within a minute. A fight lasts 8 seconds from the last blow.
- **It grows from Sequence 4 on:** it never leaks, and Life comes by itself, in a fight and out of one (`PrimogenitorLife.GROWS`):

| Sequence | 4 | 3 | 2 | 1 | 0 |
| --- | --- | --- | --- | --- | --- |
| Life a second | 0.5 | 1 | 1.5 | 2.5 | 4 |

- On your own ground key 3 costs no Life at all.
- A Beyonder mob has no pool: what would fill it heals it.

## Seeds

| Stage | When | In an enemy |
| --- | --- | --- |
| Seed | At once | Nothing |
| Sprout | After 6 seconds | 10% slower, does 10% less |
| Ripe | 12 seconds later | 20% slower, does 20% less, cannot sprint |
| Born | 5 seconds later | 8 damage. A child of yours stands beside it, and a nest lies there |

- **The fight feeds it:** every 10 damage its host deals or takes is a second. On your ground it grows twice as fast.
- **If the host dies,** a sprout is born at once. A seed that is no sprout yet leaps to the nearest enemy within 8 blocks, as old as it was.
- **Ends it:** milk, a cleanse, and 6 or more fire damage while it is not ripe.
- **Takes root in** the living, in the undead from Sequence 4, in golems, spirits and summons from 2. One in each body.

| Sequence | 6 | 5 | 4 | 3 | 2 | 1 | 0 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Out at once, second hearts too | 3 | 4 | 6 | 8 | 10 | 16 | 24 |

| Sown in | What grows |
| --- | --- |
| A friend, or yourself (look at nothing) | A second heart: 1 health every 2 seconds, ripe after 18 seconds, then it takes one killing blow. Gone after 3 minutes |
| A tree | Ears for 10 minutes: you are told who comes within 16 blocks, and Merge with Wood reaches it from anywhere |
| The ground | A nest, after 30 seconds |

## Children

| The host was | The child is |
| --- | --- |
| An ordinary creature | The same one |
| A Beyonder mob | The same one with the same Pathway, two Sequences weaker, and it casts |
| A player | A figure of bark and leaves with their face, a Beyonder two Sequences below them |
| A boss | Three Thornlings, 20 health and 5 damage. The three count as one child |

- **It grows:** born at 40% of its size, health and strength, grown after 60 seconds or by Bestow Life. Grown, it has 75% of its parent's health and damage.
- **It eats,** only while you fight: 1 Life every 10 seconds, a small one every 5. From an empty pool 1 health every 5 seconds for each three of them, never your last two hearts.
- **When one falls** you get 10 Life, and whoever did it glows for you for 10 seconds.

| Sequence | 6 | 5 | 4 | 3 | 2 | 1 | 0 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| At once | 2 | 3 | 4 | 6 | 8 | 12 | 16 |
| In the Cradle, for good | 1 | 1 | 2 | 3 | 4 | 6 | 8 |
| Most health of one | 40 | 60 | 100 | 140 | 200 | 300 | 400 |

Those in the Cradle outlive your death and your logging out. The others go with you, and so do circles, beds, trees and nests in the ground.

## Your ground

| | The Undying Lands (7) | Paramita (4) |
| --- | --- | --- |
| Size and time | 20 blocks, 20 seconds and 10 more for each captive. Without a circle: 10 blocks, 15 seconds, for 8 health | 32 blocks, 40 seconds. From Sequence 1: 48 blocks, 90 seconds |
| Key 3 | Half again as strong, no Life | The same |
| Death Shriek | Half again as strong, to every side | The same |
| Seeds | Twice as fast | The same |
| Soul Traversal | Works | Works |

Away from it key 3 does 30% less until Sequence 4. A captive is empty after 20 seconds and falls. For villagers in a circle the village within 48 blocks holds a grudge, and its golems come.

## The seven keys

Costs are spirituality + Life. Damage in points grows by 15% for every Sequence past the one an entry unlocks at.

## Key 1: Villain

**Cowed:** it does 25% less damage to you for 8 seconds, a boss for 4.

| Entry | Cost | What it does |
| --- | --- | --- |
| Intimidate | 45 | 10 blocks, 60 degrees to each side: Cowed, and a step back. A mob with less than half of your health runs for 3 seconds |
| Merciless | 30 | Lunge 4 blocks, 4 damage. On someone Cowed 8, and it is down for a second. A kill Cows everyone within 12 blocks who saw it |
| Human Shield | 45 | Grab within 3 blocks, held for 4 seconds, a player for 2. The throw is free: 8 blocks, 5 damage to it and to whom it lands on. No boss |
| Shakedown | 30 | Someone Cowed within 5 blocks: a piece of loot, 2 to 5 emeralds, or what a player holds. Once a day for each creature, once a minute for a player. No boss |
| Exit | 30 | 8 blocks back, unseen for 2 seconds. The next Merciless within 5 seconds strikes as if they were Cowed. Needs room, never over a drop of more than 3 |

## Key 2: Gardener

| Entry | Cost | What it does |
| --- | --- | --- |
| Prune | 50 | 5 blocks. An enemy: 7 damage and its strongest good effect. A friend: their worst harm is gone, and no damage |
| Mow | 60 | A half circle of 5 blocks: 7 damage, an open wound for 4 seconds. Ripe crops are reaped and sown again |
| Garden Bed | 80 | 4 herbs of one kind within 8 blocks, ripe every 40 seconds for 10 minutes. Walk over it to pick, friends too. 1 bed, 2 from Sequence 6, 3 from 4 |
| Concoct | 70 | A second. From Sequence 7 a herb that is missing costs 10 Life |
| Hedge | 70 | Up to 16 blocks away, 9 wide, 3 high, 12 seconds, 2 a second to whoever touches it. One at a time |

| Bottle | From | Made of | Drunk (a friend where it breaks has the same) |
| --- | --- | --- | --- |
| Scorpion Poison | 8 | 2 Scorpionwort | On your weapon for 5 blows, up to 5 minutes. Each poisons for 4 seconds, the fifth does 10 and holds the breath for 2 seconds. Thrown: Poison II for 8 seconds on enemies |
| Healing Agent | 8 | 2 Motherwort | 12 health over 3 seconds. Poison, wither, bleeding and slowness are gone |
| Bark Agent | 8 | 2 Ironbark | A minute: 30% less from blows and shots, 25% more from fire |
| Berserk Agent | 8 | 2 Red Poppy | 30 seconds: blows 30% more, 20% faster. Then Weakness for 8 seconds |
| Nest Tonic | 6 | A nest | 20 health, 40 Life, villagers ask 20% less for 5 minutes |

A bottle breaks 3 blocks wide (sneak + use throws it). A nest as it is gives 20 Life from Sequence 7.

## Key 3: Heretic Spellmaster

| Entry | Cost | What it does |
| --- | --- | --- |
| Magic Circle | 250 | Within 16 blocks, 4 wide, 6 captives, 30 minutes, 3 circles. No player and no boss. Drawing over one of yours wipes it out for free |
| Undying Lands | 300 | See [Your ground](#your-ground). Circles within 48 blocks wake |
| Soul Traversal | 150 + 10 | 40 blocks, both on your ground. Gone for half a second, then you have changed places. Whatever held you holds nothing |
| Blood Spirit | 200 + 12 | Within 24 blocks. From a wound: 3 a second for 15 seconds, 10% more with each hit, up to twice. A body that died less than 30 seconds ago within 3 blocks: fights for you for 40 seconds. Else your own blood, 4 health: a double of 20 health, 6 damage, 20 seconds, two at most. Fire hurts all of them three times as much |
| Blood Armour | 200 + 10 | 20 seconds: 25% less damage while its 10 extra health hold. Bursts for 8 within 3 blocks |
| Life Burning | 250 + 15 | An open wound within 24 blocks: 5 a second for 4 seconds. With none: 10 seconds in which you do 40% more and are 25% faster, for 1 health a second |
| Evil Word | 200 + 8 | Up to 6 enemies within 14 blocks, two words each |
| Black Flame | 200 + 8 | 20 blocks, 6 seconds, 1 damage a second. Every second 6% less damage and speed, up to 60%, and a player loses a point of food. From Sequence 5 a death gives 10 Life and it leaps to 2 within 8 blocks |
| New Life Ritual | 300 + 20 | You, or a friend within 12 blocks. 2 seconds out of reach, then nothing that others laid on them is left |
| Command Evil | 200 + 10 | An undead or evil creature within 16 blocks, for a minute. 2 at once, 4 from Sequence 5. Up to 60 health and no demons, from Sequence 4 both |

| Word | What it does |
| --- | --- |
| Racing heart | 6 seconds, 2 damage for every second they moved in |
| Headache | Their next 2 casts or drawn bows within 20 seconds come to nothing |
| Blurred eyes | Blind for 3 seconds |
| Nosebleed | An open wound for 6 seconds |
| Spinning head | 5 seconds: they reel, and 35% of their blows go wide |

## Key 4: Sower

| Entry | Cost | What it does |
| --- | --- | --- |
| Sow | 500 + 10 | 24 blocks. See [Seeds](#seeds) |
| Harvest | 600 | Within 48 blocks: ripe ones are born, a sprout is torn out for 14 damage and 20 Life, a seed for 6 and 10 |
| The Cradle | Free | Everything of yours on one page. Orders (fight, guard, stay), names, into the Cradle and out of it |
| Bestow Life | 800 + 20 | 24 blocks. A friend 16 health, a child is grown, up to 4 animals within 8 blocks have young, the undead take 16 and burn for 4 seconds. Nobody: yourself, and everything blooms within 6 blocks |
| Surgery | 1000 + 15 | 3 blocks, 2 seconds. A friend is whole, and within a minute stands for 5 seconds more when they should die. An enemy has 20% less max health for a minute (a boss 5%), and you get 30 Life |
| Merge with Wood | 500 | 6 blocks. Unseen, 2 health a second. On to other wood within 32 blocks, or any distance to a tree with a seed, for free. Out by a jump: 40% less damage for 8 seconds. Whoever breaks the block has you |
| Teem | 900 + 20 | 24 blocks, 12 seconds, 4 a second within 2.5 blocks, 1 block more for each death up to 7.5. Nobody heals in it |

## Key 5: Banshee

| Entry | Cost | What it does |
| --- | --- | --- |
| Death Shriek | 3500 + 20 | 20 blocks, 35 degrees to each side: 16 past all armour, a second dazed, half again as much for each Weakening Curse. With three of them and under 30% health it is death (players 15%, bosses never). Walls stop it. Glass breaks and is back after 30 seconds, wards and domes lose half of their time |
| Weakening Curse | 2500 + 10 | 32 blocks, and 4 around: 12% less damage and armour for 20 seconds, up to three times |
| Wings | 2500 | In a fight free for 20 seconds, then 1 Life a second. Unfolding throws back whoever is within 3 blocks |
| Feathers | 1200 + 4 | Seven of 5 damage, 32 blocks. The cursed cannot step aside |
| Evil Summoning | 4500 + 40 | 45 seconds. One at a time, two from Sequence 4, three from 2 |
| Rebirth | 5000 + 60 | An egg where you stand, for you or a friend within 24 blocks. 40 health, 10 minutes. It hatches 5 seconds after the death, with half the health |

| Summon | From | Health | What it does |
| --- | --- | --- | --- |
| Devil | 5 | 80 | 10 damage, and they burn for 4 seconds. Fire heals it |
| Evil Spirit | 5 | 20 | Slips into an enemy for 8 seconds, which fights for you. In a player, a boss or a stronger one every third blow goes aside |
| Wraith | 5 | 40 | Through walls, 7 past armour, half of it heals you |
| Star Spawn | 5 | 60 | Every 3 seconds it lifts one within 12 blocks and lets it fall for 10 |
| Pair of Demons | 4 | 2 x 100 | 14 damage |

## Key 6: Madame and Divine Mother

| Entry | Seq | Cost | What it does |
| --- | --- | --- | --- |
| Paramita | 4 | 12000 + 60 | Enemies within 48 blocks (64 from Sequence 1) with a seed or a curse of yours are pulled in. Who is outside neither sees nor reaches who is inside, but anybody can walk over the edge. Folding it is free, and whoever is still inside then stands where they stood before |
| Carriage | 4 | 9000 + 30 | You drive, three friends get in with a right-click. 14 damage to whoever it runs over, 100 health. Empty for 20 seconds, it drives off |
| Pomelo Sago | 4 | 10000 + 40 | 10 blocks, 8 seconds, where you stood: 4 health a second, what is foul goes, 30% of the spirituality in all |
| Resurrection | 4 | 15000 + 80 | Within 24 blocks. A friend dead for up to a minute stands there with half their health. Else a body of up to 5 minutes serves for seven days, at least 40 health and 8 damage. Four of them at most |
| Mythical Form | 4 | 12000 + 60 | See [Mythical Form](#mythical-form) |
| Divine Conception | 3 | 20000 + 60 | 60% of abilities, shots, fire and bolts is eaten. 80 damage and it has a nature. How long, see below |
| First Cry | 3 | 24000 + 60 | What it does depends on the nature. Then the little god is gone |

| Divine Conception, at Sequence | 3 | 2 | 1 | 0 | A mob |
| --- | --- | --- | --- | --- | --- |
| The light waits to be fed | 1 min | 1.5 min | 2 min | 3 min | 40 s |
| The little god is carried | 3 min | 5 min | 7 min | 10 min | 2 min |

The numbers are `WAITS` and `CARRIED` in `PrimogenitorConception`, in ticks, from Sequence 0 to 3.

| Paramita | Unfolds | What it does |
| --- | --- | --- |
| The Underworld | Under ground, in the Nether | Whoever dies gets up on your side, 12 at most. Enemies cannot heal |
| The Black Lake | At water | 40% slower. Whoever stands still for 2 seconds takes 12 and is held under, then it is let be for 4 seconds |
| The Eyrie | Mountains, snow, the End | You and your friends fly, 3 feathers of 4 damage every second |
| The Orchard | Woods, swamps | A beast every 4 seconds (16 health, 4 damage), 8 at most. Friends heal 1 a second |
| The Wilderness | Everywhere else | Two of the dead every 5 seconds (24 health, 5 damage), 8 at most. With the third pair a knight (100 health, 12 damage) |

| Nature | Fed by | While you carry it | First Cry |
| --- | --- | --- | --- |
| Sun | Fire, light, Sun | You do not burn, enemies within 6 blocks do, 4 a second | 15 seconds of noon within 48 blocks: 20 a second to the undead and evil, friends heal 4, nothing stays hidden |
| Storm | Lightning, wind, water, Tyrant | Shots are blown aside | 50 to the 12 nearest |
| Winter | Frost | Whoever strikes you is frozen for a second | 40, frozen for 4 seconds |
| Night | Darkness, Servant Of Concealment, Moon, Demoness, Hanged Man | Nobody sees you from more than 8 blocks away | They sleep for 5 seconds |
| Grave | Wither, Death, Second Law, Chained | A tenth of your damage heals you | Under 30% health they die (players 15%), the others lose 20% (a boss 5%) |
| War | Arrows and blasts, Red Priest, Twilight Giant, Paragon | You and your children do 25% more | 45, and the weapon is gone for 6 seconds |
| Fate | Wheel Of Fortune, Eternal Edict, Eternal Aeon, Error | One blow in five misses | You and your friends within 48 blocks are where and how you were 6 seconds ago, also the dead of that time |
| Mind | Sonic booms, Visionary, Everlasting, Fool, Abyss | Nothing holds, silences or frightens you | They weep for 6 seconds and do nothing |
| Stars | Door, Condenser, Sublunary Eye, all the rest | Sneak twice to step 12 blocks | They fall out of the sky for 40 |

A cry reaches 32 blocks where nothing else is said. The Pathway of whoever struck you counts first, then the kind of damage. Swords, spears, maces, fists, thorns and falls feed nothing.

## Key 7: Reality, Life, Original Sin

| Entry | Seq | Cost | What it does |
| --- | --- | --- | --- |
| Broken Pillar | 2 | 26000 + 60 | 64 blocks: 90 damage within 6, then it stands for 20 seconds. Within 24 blocks nobody teleports, hides or phases, enemy abilities do 40% less, and nobody seals or moves you and your friends |
| All Things Have Spirit | 2 | 24000 + 70 | 32 blocks, see below |
| Proliferate | 1 | 44000 + 80 | Everything of yours within 48 blocks twice for 30 seconds (the second ones need no place and no food), and every seed leaps to one more enemy. On an enemy: 3% of its health a second for 10 seconds (a boss 0.5%), 6% slower each second, and a child in the end |
| Revoke Life | 1 | 48000 + 120 | 48 blocks. Ordinary creatures, Beyonders of a weaker Sequence and players of 9 to 5 die, past every ward. Others lose 40% of their health, a boss 10% |
| True Resurrection | 1 | 50000 + 150 | A friend, a pet or a villager who died within 10 minutes, whole. The Life must be in the pool |
| Another Self | 1 | 36000 + 60 | Ordinary creatures up to 200 health for good (they take a place). Others for 20 seconds, players for 5 |
| The Attack Lives | 0 | 56000 + 100 | 15 seconds. Shots hunt their sender, elements become creatures for 10 seconds (12 at most), a sword bites the hand |
| Original Sin | 0 | 60000 + 100 | 30 seconds within 64 blocks, see below |
| Unborn | 0 | 58000 + 120 | 32 blocks. Five steps of 2 seconds, each a sixth smaller, 15% weaker and a Sequence fewer. Ordinary creatures end as an egg you can keep. A player is an egg for 3 seconds and loses 25% of their health, a boss stops halfway, loses 10% and does 40% less for 15 seconds. 40 damage to you or 48 blocks between you break it off |
| The Next Universe | 0 | 78400 + 200 | See below |

| All Things Have Spirit, looking at | What gets up |
| --- | --- |
| A block | A giant for a minute, three at most: wood 140 health and 18 damage (5 blocks of reach), ice 80 and 20 (freezes), metal 160 and 24, earth 90 and 16 (blinds), stone 120 and 22 |
| An armed enemy | Its weapon, out of its hand for 12 seconds, once a second with its own damage (at least 4) |
| An enemy in armour with empty hands | The armour closes: 3 a second for each piece, 6 seconds |
| A friend, or nothing | Their weapon or yours strikes by itself within 6 blocks for a minute |

| The world strikes back | What it does to whoever strikes you |
| --- | --- |
| Weight | 40% slower blows for 4 seconds |
| Ground | Cannot move for 1.5 seconds |
| Distance | 12 blocks away |
| Air | 3 a second for 3 seconds, and no running |
| Edges | Half the damage for 4 seconds |
| Stone | A spike for 20 |

One of them for each attacker every 4 seconds, two at Sequence 0. Always on from Sequence 2.

| Original Sin | What it means |
| --- | --- |
| Sins 1 and 2: the body | 4% of max health each (a boss 0.5%), and 5% more damage taken for each sin |
| From sin 3: the mind | One blow in three goes to somebody of its own side within 8 blocks |
| From sin 5: the spirit | Casting costs twice as much. A mob casts only half of the time |
| Sin 7: all of it | An ordinary creature is your child. Anybody else fights their own side for 6 seconds and begins again at none. A boss loses 5% |

**The Next Universe** grows for 40 seconds over your head, 64 blocks wide, and has 300 health.

- Whatever dies in reach feeds it with its health, 200 at most. Hold sneak: the nearest child goes into it (counts twice) and 20 Life, every second.
- Born when the time is up or when you cast it again: 100 damage and 1 more for every 4 it was fed, up to 350, a boss half. You and your friends are whole, and for 10 seconds nothing of yours can die.
- Put out, it costs you half of the health you have.

## Passives

| Sequence | Passive |
| --- | --- |
| 9 | **Robust:** 2 more hearts, 20% less knockback, blows 10% stronger |
| 8 | **Garden tools:** shears, hoes, shovels, axes and maces 30% stronger; cactus, berries and thorns do nothing. **Plants know you:** creatures that are plants are Cowed within 24 blocks, a Creaking stands still |
| 7 | **Heretic Sight:** the cursed, the sick and the bleeding glow within 24 blocks, and you are told what is on you and from whom |
| 6 | **Green hands:** crops within 8 blocks grow, animals follow (not while you sneak) |
| 5 | **Regeneration:** 1 health a second, 3 seconds after the last blow. **Beauty:** villagers ask 10% less |
| 4 | **Partial Godhood:** 4 more hearts, Resistance I. **Nothing escapes new life:** what is foul on you is shed after 5 seconds. **Carried on:** killed, you stand where a child within 48 blocks stood, with half your health, once every 30 seconds |
| 3 | **Prayers** to the Mother Goddess of Depravity within 256 blocks: for 1500 spirituality they are healed, cleansed and have a second heart, and you get 5 levels and 15 Life |
| 2 | **The world strikes back. Hard to be rid of:** no blow takes more than 25% of your health, seals, exile and holds end after 2 seconds |
| 1 | **Endless:** a child kills something alive, and the next enemy within 24 blocks carries a seed. **The root holds:** Paramita is 48 blocks and 90 seconds |
| 0 | **Original Sin:** whoever strikes you carries a seed from then on, if there is room |

## Mythical Form

| Seq | Form | What it does | Lasts |
| --- | --- | --- | --- |
| 4 | The Unfinished Mother, 8 blocks | You fly, 40% less damage, a seed on the nearest enemy within 24 blocks every 4 seconds | 30 s |
| 3 | The Divine Mother, 8 blocks | The same, and what hits you feeds the little god twice as well | 45 s |
| 2 | The Supreme, 16 blocks | Friends within 24 blocks take 40% less, no blow takes more than 10% of your health, steps break the ground for 20 within 5 blocks | 60 s |
| 1 | The Valley God, an oak of 40 blocks | Stands still. Three roots every 2 seconds within 48 blocks for 30, shade of 16 blocks heals 2 a second, a fruit every 5 seconds is a child (wolf, spider, polar bear, panda) | Until ended |
| 0 | The Chaos Primogenitor, a shell of stars | Floats. What strikes it is born. Every 10 seconds enemies within 32 blocks lose 5% (a boss 2%) and forget it for 3 seconds | Until ended |

A mob wears any of them for 20 seconds. The oak needs ground no more than 4 blocks below it.

## Look and sound

- **Colours:** chestnut (#A5673F) for wings, wood and nests, eggshell (#F1E6CF), spring light (#D9EE7A) for whatever is being born, ink black with a green edge (#12180F) for flame and curses, old red (#8E1B2B) for blood.
- **One sign for all of it:** an egg held by roots, with a crack and a small star inside.
- **From the garden to the sky:** soil and shears, candles and red thread, seeds and fruit, feathers, a dead white wilderness, a light in the arms, stone, a tree, stars.
- **Unsettling, never gory.** Blood is thread and glass, seeds are plants, a child comes out of a fruit.

| Command (game masters) | What it shows, without casting anything |
| --- | --- |
| `/chaosprimogenitorfx NAME` | Keys 1 to 4 (`PrimogenitorFxPreview`) |
| `/chaosprimogenitorfxhigher NAME` | Keys 5 and 6 (`PrimogenitorFxHigherPreview`) |
| `/chaosprimogenitorfxhighest NAME` | Key 7 (`PrimogenitorFxHighestPreview`) |
| `/chaosprimogenitorfxforms NAME` | The five forms (`PrimogenitorFxFormsPreview`) |

`NAME` is `all`, a group or one display (TAB lists them). A new effect gets a line in `SHOWS`.

Everything is drawn and played by scripts under `tools/model_gen` (Python with Pillow and numpy; the sounds also need ffmpeg). Run them from the root of the project.

```
A=src/main/resources/assets/circle_of_inevitability
python3 tools/model_gen/chaos_primogenitor/generate.py $A              models, their textures and particles
python3 tools/model_gen/chaos_primogenitor_pictures/generate.py $A     icons, small pictures, items
python3 tools/model_gen/chaos_primogenitor_sounds/sounds.py $A         the sounds
```

`look.py` in the first folder draws a model from its sides, `scenes.py` some ticks of an effect without the game. An effect plays a sound with `play(sl, at, "name", volume, pitch)`; a name without a file is silent.

## Balance and counterplay

- **Kill the children first.** They are what it fights with, what it comes back in, and what it feeds its Next Universe.
- **Burn it out.** Fire kills seeds before they are ripe. Milk works always.
- **Bring what is not alive.** Golems, the undead and summons give no Life and take no seed until late.
- **Do not fight on its ground.** Walk out of the Undying Lands, or to the edge of Paramita.
- **Starve it.** With an empty pool every spell and every child costs it blood.
- **Look for the egg.** 40 health, somewhere near.
- **Three curses, then a deep breath:** get behind a wall, or 20 blocks away.
- **At the top, do nothing.** Original Sin touches only those who do harm.

A killing blow is answered by one thing: a ripe second heart, else a child (Carried on), else the egg. While the newborn world lasts, nothing of theirs dies at all.

### Against other pathways

| Pathway | What happens when they meet |
| --- | --- |
| Paragon, Death | The worst match: machines and the dead have no life to take |
| Red Priest, Sun | Fire kills seeds and dries blood, until Divine Conception, which likes nothing better |
| Tyrant, Condenser | Food for the little god from Sequence 3 |
| Twilight Giant | Steel feeds nothing. Hedge, Human Shield and children have to keep it away |
| Mother | The other gardener. She heals more, you take more |
| Second Law | Its disease runs through the whole family. New Life Ritual and Pomelo Sago are the cure |
| Everlasting | A voice reaches you, and the deaf do not hear your word either |
| Fool, Error | A marionette's threads and a parasite are shed by New Life Ritual |
| Justiciar, Duke Of Entropy | Prohibitions bind you, not your children. From Sequence 2 no seal holds for more than 2 seconds |
| Another Chaos Primogenitor | One seed for each body: whoever sows first wins the first minute |

## Beyonder mobs of this pathway

They **protect their children:** strike one, and whatever the parent was winding up comes to nothing, and for 15 seconds it wants only you. They show what they are about to do, and say it.

| Seq | How the mob fights | What the player learns |
| --- | --- | --- |
| 9, 8 | Glares, strikes the frightened, puts up hedges, heals its friends with bottles | A bottle takes 1.5 seconds to uncork, and breaks when you hit it in that time |
| 7 | Stands in a circle with up to three captive animals and casts from there | Free the captives, or drag it out |
| 6 | Sows into you and your pets from up to 24 blocks away, then keeps 12 blocks away and waits | Milk, fire, or kill it before twenty seconds are over |
| 5 | Flies, curses you three times, breathes in for 1.5 seconds and shrieks. Then its wings are folded for 8 seconds. An egg for itself, once, under 70% health | The breath is the warning: behind something, or 20 blocks away. Then use a sword, and look for the egg |
| 4 | Unfolds the Wilderness and lets the dead do the work. A carriage from afar. A form under half health | Walk to the edge, step aside |
| 3 | Holds out its arms for 10 seconds and lets you hit it. 3 seconds of warning, then it cries with what you gave it | Use steel, or something you can live with |
| 2 | The world strikes back, a giant gets up, a pillar falls on a ring that is marked for more than a second | Strike rarely and hard, step out of the ring |
| 1 | Your flesh grows. A red thread to your heart for 3 seconds, then it pulls | Break its sight, or strike a child of its |
| 0 | Attacks that live, sins that count, never both at once. The Next Universe once, under half health, and it stands still under it | Do nothing for a while. Then put it out: 300 health, over its head |

Only one thing that kills is under way at a time. Each drops a nest besides its characteristic.
