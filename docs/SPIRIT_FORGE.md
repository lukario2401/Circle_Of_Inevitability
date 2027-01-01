# The Spirit Forge

Smith a weapon by hand, awaken it, and let it drain your spirituality to hit much harder. Code: `item/spirit_forge/`, `client/spirit_forge/`.

## The weapons and their spirituality (part 1)

To come.

## Models and looks (part 2)

To come.

## Attack chains and signature moves (part 3)

To come.

## The stations and their minigames (part 4)

To come.

## Materials, blueprints, books, tempers, resonance, the craftsman (part 5)

### Shards and ingots
`SpiritMaterials.ROWS` has one line per Sequence. A Beyonder mob killed by a player drops a shard of its own Sequence beside its
characteristic (`SpiritShardDrops`, through `BeyonderMobs.addDrop`); summons, projections and released souls never do.

| Sequence | One kill in | Shards for an ingot | Metal (one, from `IngotTier`) |
| --- | --- | --- | --- |
| 9, 8, 7 | 5, 7, 9 | 4 | iron ingot |
| 6, 5, 4 | 11, 14, 18 | 3 | diamond |
| 3, 2 | 23, 30 | 2 | netherite ingot |
| 1, 0 | 39, 50 | 1 | netherite ingot |

The recipe is `recipe/spirit_ingot_N.json`, shapeless. Change a shard count in ROWS and in its recipe; `spirit_forge_material_recipes` fails when they
differ.

### Blueprints
`Blueprints`: one item per `WeaponType` by itself (`spirit_blueprint_<id>`). Right click learns the weapon for good; death does not take it.
Ask `Blueprints.knows(player, type)` on the server only, the client is never told. A new weapon's blueprint needs its name in lang, its icon and a
chest: two pools at the end of `loot_table/chests/*.json` hold the blueprints and the books.

| Chest | One of its two blueprints | Its book |
| --- | --- | --- |
| ritual_site, gathering_house_parlour (dagger, sword; The Anvil) | 30% | 25% |
| gathering_house (the same) | 15% | 10% |
| pirate_captain (rapier, katana; The Basin) | 40% | 25% |
| pirate_treasure (the same) | 25% | 25% |
| pirate_ship (the same) | 10% | 10% |
| catacombs_tomb (scythe, spear; The Waking) | 50% | 25% |
| catacombs_lower / catacombs_upper (the same) | 10% / 5% | 10% / 5% |

Opening every chest of a place finds a blueprint in about one to two visits of three. The masked informant sells three rumors that lead there
(`rumor/forge_sites`, `forge_ships`, `forge_catacombs`).

### Forging books
`ForgingBooks`: each book is one plain text file, `data/circle_of_inevitability/forging_book/NAME.txt`. A line with only `---` starts a page,
`# Words` on a page's first line is its heading, a page holds up to 210 characters. `/reload` brings a change into the game. A new book: a line in
`TITLES` and its file. The Fire is crafted from a book, an iron ingot and coal.

### Tempers
`Tempers.TEMPERS` has one line per temper: Pathway, trait, drawback. What they are made of is in `TemperEffect`. A new temper is a line there and
two texts (`temper.circle_of_inevitability.<pathway>.trait` and `.drawback`).

| Temper | Trait at full strength | Drawback |
| --- | --- | --- |
| Red Priest | burns the target for 8 s (at least 2) | under 25% spirituality the grip takes 1 health every 2 s, never the last one |
| Sun | +50% damage to undead, summons and marionettes | you glow and cannot hide |
| Darkness | up to +40%, the darker where you stand | 20% weaker in sunlight |
| Tyrant | every 5th hit: lightning for 12 | in rain, 3% each second: lightning for 4 on you |
| Twilight Giant | +25% damage; half a block more reach at any strength | 10% slower |
| Moon | 2 health per hit, never more than it dealt | 0.3 food per hit, 0.2 every 4 s awake |

- **Strength:** the weaker of ingot and Characteristic decides: 40% at Sequence 9, even steps up to 100% at Sequence 0. Drawbacks do not grow.
- **Resonance** (the temper is your own Pathway): hits cost 25% less, the trait is 25% stronger, the drawback is halved.
- `Tempers.of(stack)` gives the temper of a Characteristic, or null when its Pathway has none (then do not use it up). `Tempers.describe(weapon, holder)`
  gives its tooltip lines. `Tempers.isAnswering()` is true while the Tyrant's lightning lands: that damage is no hit of the weapon.

### The craftsman
`Craftsman`: a Paragon of Sequence 6 or stronger. Metal cools at 70% of the speed, one more mistake in each minigame, Crude becomes Sound. Server only.

Tests: `-PonlyTests=spirit_forge_material_*`
