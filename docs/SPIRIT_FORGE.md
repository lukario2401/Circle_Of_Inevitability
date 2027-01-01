# The Spirit Forge

Smith a weapon by hand, awaken it, and let it drain your spirituality to hit much harder. Code: `item/spirit_forge/`, `client/spirit_forge/`.

## The weapons and their spirituality (part 1)

### For players

A spirit weapon sleeps until you wake it: **sneak + right click**, and the same again puts it to sleep.

- **Asleep** it hits like a plain weapon of its metal and costs nothing.
- **Awake** every hit adds spirit damage. It drains your spirituality all the time, wherever in your inventory it is, and each hit that lands costs more.
  Misses are free. Your spirituality comes back half as fast meanwhile. A weak, half charged swing adds less and costs less.
- With nothing left to drain it falls asleep by itself. So it does when you throw it away, put it in a chest or die.
- With a weapon of your own Sequence a full bar lasts about 100 seconds awake, or about 40 seconds of constant hitting. A stronger one eats it faster.
- It never breaks.

| Weapon | Good at | Bad at |
|---|---|---|
| Dagger | Walks 10% faster, 1.5x damage from behind | Short, weak in each hit |
| Sword | A full swing hits those within a block of the target for half. Right click: for 0.75 s the next hit on you does half (then 2 s wait) | Nothing stands out |
| Rapier | The target counts as having 30% less armor | One target only |
| Katana | Draw cut: 1.75x after 2 s without attacking | Something in the off hand: 70% damage, no draw cut |
| Scythe | Hits every enemy in the half circle before you in full, for the cost of one hit | Slow, walks 5% slower |
| Spear | The longest reach. Hold right click: the vanilla spear's charge, with the full spirit damage | Nothing closer than 2 blocks can be hit |

Operators: `/spiritforge give <type> <sequence> [quality] ["temper Pathway"]` and `/spiritforge numbers` (how long your bar lasts).

### Numbers

`WeaponType`, one line per weapon (damage is a share of the sword's, asleep and awake; the cost of a hit goes by 1.6 / hits per second):

| Weapon | Damage | Hits/s | Reach | Cost of a hit |
|---|---|---|---|---|
| Dagger | 60% | 2.8 | 2 | 57% |
| Sword | 100% | 1.6 | 3 | 100% |
| Rapier | 75% | 2.2 | 3.5 | 73% |
| Katana | 110% | 1.4 | 3 | 114% |
| Scythe | 125% | 0.9 | 3.5 | 178% |
| Spear | 85% | 1.1 | 2 to 4.5 | 145% |

`IngotTier`, one line per Sequence, for a sword of quality Sound. The last two columns come from `SpiritWeapons.secondsIdle` and `secondsFighting`: a full
bar of the same Sequence, recovery halved.

| Sequence | Metal | Asleep | Spirit | Drain/s | A hit | Awake, s | Fighting, s |
|---|---|---|---|---|---|---|---|
| 9 | iron | 6 | +4 | 4 | 3 | 109 | 39.7 |
| 8 | iron | 6 | +6 | 12 | 8 | 106 | 39.3 |
| 7 | iron | 6 | +9 | 36 | 20 | 102 | 38.4 |
| 6 | diamond | 7 | +13 | 135 | 64 | 100 | 38.5 |
| 5 | diamond | 7 | +18 | 415 | 155 | 99 | 38.3 |
| 4 | diamond | 7 | +25 | 970 | 325 | 101 | 38.5 |
| 3 | netherite | 8 | +33 | 2,100 | 600 | 99 | 38.2 |
| 2 | netherite | 8 | +43 | 3,400 | 785 | 100 | 38.4 |
| 1 | netherite | 8 | +55 | 5,200 | 860 | 96 | 37.8 |
| 0 | netherite | 8 | +70 | 17,700 | 1,000 | 97 | 38.0 |

Quality multiplies the spirit damage only: Crude 0.75, Sound 1, Fine 1.15, Masterwork 1.3. Parry, sweep, draw cut and the like are constants at the top of
`SpiritWeaponHits`. After a change run `-PonlyTests=spirit_forge_weapon_*`: `numbers` fails when a Sequence leaves 90 to 115 or 35 to 43 seconds.

### Add a weapon or a tier

- **A weapon**: a line in `WeaponType`; its name and the two tooltip lines in `en_us.json` (`item...spirit_<id>`, `tooltip...spirit_weapon.<id>.good` and `.bad`);
  its id in `data/minecraft/tags/item/enchantable/`. An advantage that changes its damage is a case in `SpiritWeaponHits.advantage`. Then the other parts: outline,
  chain, move, model, blueprint.
- **A tier**: a line in `IngotTier`.

Damage, speed and reach are written on the stack when it is made: weapons that exist already keep the old ones. Spirit damage, drain and cost change at once.

### For other code

```java
ItemStack sword = SpiritWeapons.make(WeaponType.SWORD, 5, Quality.FINE, new ForgedWeapon.Temper("Red Priest", 5), Hilt.BONE, "Klein");
ForgedWeapon weapon = SpiritWeapons.of(stack);              // null: no forged weapon. Server and client
ItemStack held = SpiritWeapons.held(player);                // the one in the main hand, or an empty stack
SpiritWeapons.set(stack, weapon.withName("Dawn"));          // every change of the component goes through set
SpiritWeapons.wake(player, stack);                          // with sound and message; false: no spirituality. sleep(player, stack, ranOut)
SpiritWeapons.setAwake(stack, true);                        // just that, no questions
SpiritWeapons.strike(player, target, stack, 1.5f);          // a hit of a move: 1.5 full hits, with spirit damage, temper and cost
SpiritWeapons.nextFromBehind(player, 40);                   // the next dagger hit within 2 s counts as from behind
```

**What counts as a hit.** The attack of the main hand, the spear's charge and `strike`. Not `Spells.strike`, not harm that is passed on (`combat/PassedOn`), not any other
harm done in the player's name. It is paid for when it got through, and then the hooks run, inside the damage event (the target's health drops right after).
Everything one swing hits costs one hit: several strikes in the same tick are paid for once, in later ticks each pays. A strike made from inside a strike (by
a temper's `onHit`) does nothing.

| Hook | When |
|---|---|
| `AttackChains.onSwing` | Once for each swing of the main hand, misses included, before the hit |
| `AttackChains.damageFactor`, `onHit` | The aimed target of a swing; `onHit` from 80% charge. Asleep and awake. Not for strikes or the spear's charge |
| `Tempers.damageFactor`, `onHit` | Every target of every hit made awake, the swept ones too |
| `Tempers.onTick`, `onEnd` | Each tick an awake weapon is in the main hand; once when that stops (asleep, put away, thrown, dead, logged out) |
| `Tempers.reachBonus`, `costFactor` | Blocks on top of the reach while awake in the main hand; what a hit costs |

`SpiritWeapons.chainsLeadSwings`: when `AttackChains` starts the swings, lets the blows land later and picks who else is hit by itself, it sets this to true once. Then this
part neither calls `onSwing` nor sweeps, and the katana's draw cut goes by the swing before the one that is landing.

Weapons faster than 2 hits a second would lose hits to the half second of invulnerability after a hit; a full swing of theirs (and every strike) clears it.

Files: `SpiritWeapons` (the way in), `SpiritWeaponHits` (hits), `SpiritWeaponEvents` (drain, temper, leaving the holder), `SpiritHooks` (every call to the chains and
tempers; tests listen there), `SpiritWeaponItem`, `SpiritForgeCommand`.

## Models and looks (part 2)

To come.

## Attack chains and signature moves (part 3)

### How a swing works

Code: `item/spirit_forge/AttackChains`. A forged weapon always swings its own chain, asleep or awake, for every Pathway.

1. A click at somebody, at the air or at a block (only when charged: digging clicks at every block) begins the next step. The
   click's own attack is cancelled (`AttackEntityEvent`, HIGHEST). The step's trail (`ChainTrails.play`) and sound play and
   `CForgedSwingPacket` tells everyone who sees the player which step it is.
2. `impact` ticks later the blow lands, where things are then. It hits the one who was clicked if they are within reach + 1.5
   blocks and not behind, else the first enemy on the crosshair. Nobody there, or another item in hand: nothing.
3. That hit goes through `player.attack` with the charge of the click put back, so `AttackEntityEvent`, hurt events, crits,
   `MeleeCombo`s, tempers and enchantments all happen at the landing, on top of the weapon's own damage.
4. Everybody else in the arc (in reach, in sight, no friends) is hit through `SpiritWeapons.strike` with `others` of a full
   hit. Needs a charge over 40%. An arc hits also when nobody was aimed at.
5. The spear does nothing to anyone nearer than 2 blocks.

A click while a blow is on its way is dropped, unless it is less than 2 ticks from landing: then it lands at once and the next
step begins. 2 seconds (`RESET`) after the last swing, or with another weapon, a chain starts over.

Charge is counted from swing to swing, because vanilla's attack ticker starts again at the landing. Blows of at least 60% also
land within the half second in which the same player's last hit protects its target (the dagger and rapier are faster than that).

### The chains

| Weapon | Steps | Lands after (ticks) | Who else |
|---|---|---|---|
| Dagger | 5 | 2 | nobody |
| Sword | 4 | 3, the last 4 | 110 degrees at 50%; the last all around at 75% |
| Rapier | 3 | 2 | nobody |
| Katana | 4 | 2, then 3 | nobody |
| Scythe | 3 | 6 | the half circle in front, in full |
| Spear | 4 | 4, the last 5 | nobody; the last 150 degrees at 50% |

### Change or add a chain

One line for each step in `AttackChains.CHAINS`: `new Step(swing id, ticks, impact, arc, share, others)`. Write the swing of that
id in `client/animation/SpiritForgeSwings` with its cut arriving `impact` ticks in, and its trail in `ChainTrails`. The client
makes its swing rule from the same table.

### For other code

- `AttackChains.landing(player)`: this attack or hurt is the blow itself. `pending(player)`: clicked, not landed yet.
- `charge(player)`, `step(player)` (from 0), `ticksSinceSwing(player)` (the swing before this one; `NEVER` when none).
- `onSwing` is called by `AttackChains` as a step begins: put a hook for that in there.
- Tests: `-PonlyTests=spirit_forge_chain_*`. In a test, `player.attack(mob)` only starts the swing; look at the mob after `impact` ticks.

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
