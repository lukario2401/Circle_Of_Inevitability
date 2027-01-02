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

### Shurikens

Thrown, not swung (`Shurikens`, its numbers at the top). Left click throws three, 0.2 s apart; right click throws three at once, one ahead and one 12 degrees to either
side; sneak + right click still wakes them. A set holds nine (a bar under the item shows what is left) and reloads by itself in 3 s once empty. Every shuriken that lands
is a strike: .55 of the metal's damage, with spirit damage, temper and cost. Their signature move is the Ring of Stars (below).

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

Every model, texture and icon is made by a Python script in `tools/model_gen/spirit_forge/`. Change the script and run it again; don't edit the files it writes.

| Run `python3 tools/model_gen/spirit_forge/...` | Makes |
|---|---|
| `blades.py` | dagger, sword, rapier, katana |
| `polearms.py` | scythe, spear |
| `fire_stations.py` | crucible, anvil |
| `spirit_stations.py` | basin, altar |
| `icons.py` | shards, ingots, blueprints, books |
| `weapon_icons.py` | the weapons' pictures in a slot |

`forge_kit.py` is what they are all built with: shapes, materials, colours, and pictures of the result. Its first lines explain it.

### Layers

A weapon is a few models on top of each other: `body` (blade, guard, pommel), one hilt (`leather`, `bone` or `blaze`) and the vein (`asleep` or `awake`).
`items/spirit_<type>.json` puts them together by what the stack's `custom_model_data` says: flag 0 = awake, string 0 = hilt, colours 0, 1, 2 = vein, its
bright heart, metal. `SpiritForgeLook.paint(stack)` writes that from the component `forged_weapon`. Call it whenever the component was set or changed; it
does nothing when the stack looks right already.

Every layer is written twice: as an item model (hand, slot, ground) and as `gear/spirit_forge/<id>_<layer>.mesh.json` for what is drawn without an item.

### Tints

The gray parts of a model are painted by the game, so six models do for every Sequence. Mark a material with `.but(tint=METAL)` (or `VEIN`, `CORE`) and
paint it in grays; the colour is multiplied onto it. In a mesh file the numbers stand in `lit_tint` and `glow_tint`, one for each face, -1 for none.

| Sequence | Vein | Heart | Metal |
|---|---|---|---|
| 9 | `86A8D0` misty gray blue | `E4EEF6` | iron `FFFFFF` |
| 8 | `5FC9B4` teal | `C6FFF0` | iron |
| 7 | `58C95A` green | `D2FFB8` | iron |
| 6 | `3FA2F0` sky blue | `C4ECFF` | diamond `A8EFE8` |
| 5 | `5B66F2` indigo | `CBD2FF` | diamond |
| 4 | `A04BF0` violet | `EBCBFF` | diamond |
| 3 | `E8388F` rose | `FFC4E2` | netherite `77696F` |
| 2 | `F0452A` ember red | `FFD09A` | netherite |
| 1 | `FFB020` gold | `FFF2B0` | netherite |
| 0 | `FFF3D0` white gold | `FFFFFF` | netherite |

The table is in `SpiritForgeLook.java` and in `forge_kit.py`: change both.

Hot metal has one scale for everything, `Heat`: below .25 dark, below .5 red, below .8 orange, then white. `Heat.colour(heat)` is its colour,
`Heat.of(heat)` its name, `Heat.light(heat)` how much light it gives.

### Drawing a weapon that is no item

A thrown spear, for example, in a look given to `LiveLooks.add` (see `docs/MODEL_FX.md` and `LiveLooks`):

```java
SpiritForgeLooks.drawWeapon(frame, at, yaw, pitch, roll, 1, stack, light);              // its fist at 'at', its tip toward yaw and pitch
SpiritForgeLooks.drawWeapon(frame, place, type, sequence, hilt, awake, light);          // anywhere: place from ForgeMesh.place(...), then turn it
```

`ForgeMesh` does the same for any mesh file.

### Particles

A weapon that is awake in the main hand gives off small particles along its blade (`client/spirit_forge/TemperAuras`, client only, nothing is sent): faint motes in the
colours of its Sequence, those of its temper, and now and then a glint on a masterwork. Waking runs a light from the grip to the tip, falling asleep lets ash sink. Asleep: nothing.

| Temper | Looks like |
|---|---|
| Red Priest | embers and short flames that rise from the edge |
| Sun | warm gold motes and tiny suns that drift outward |
| Darkness | black and violet wisps that sink |
| Tyrant | a short blue-white arc from one place on the blade to another, about once a second, and sea spray |
| Twilight Giant | dusk-orange dust that falls, and glints |
| Moon | pale crimson and silver crescents and drops that float |

- **A new temper** gets motes in its colour from `TemperColours` without anything here. For particles of its own, one line in `TemperAuras.TEMPERS`, by the same name as in `Tempers`: its `ParticleFx`, how many a second, how far from the middle of the blade, and which way they go.
- **Limits**: 3 a tick for each player you see, half as many beyond 16 blocks, none beyond 32. In your own view 1 a tick, small, beside the cutting edge and never near the crosshair. Nothing while a
  swing plays (`ChainTrails` draws that), an item is used or the player is not drawn. The game's particle setting holds, except for the Tyrant's arc (a `SlashFx`, like every slash).
- **Where the blade is**: `BladePlace.bladePoint(type, share, rightArm, bodyYaw, crouching)`, blocks from the feet, share 0 at the root and 1 at the tip. Its table holds how large each weapon is in the hand,
  where the fist is in your own view, and the middle of the blade. After a change of a weapon run `auras_preview.py --check`: it measures the models and says which number is off.
- **Without the game**: `python3 tools/model_gen/spirit_forge/auras_preview.py out.png` runs the real class and draws all six tempers; `--wakes` waking, falling asleep and the masterwork.

### Stations

What stands still is the block model (`models/block/spirit_forge/spirit_<station>.json`; `facing` in the blockstate is where its front looks). What moves or shines is in
`gear/spirit_forge/spirit_<station>.mesh.json` and drawn by `client/spirit_forge/station/ForgeStationParts`: one class for each station, its numbers at its top, registered with
`StationParts.set` in `ForgeStationParts.register()` (client setup). A missing mesh or part is only not drawn; if one of these classes fails, its parts are switched off and the minigame goes on.

| Station | Part | What moves it (`StationView`) |
|---|---|---|
| `spirit_crucible` | `bellows_top`, `handle`, `bellows_bag` | `pump`: the upper board closes by 24 degrees, the handle turns back by half, the bag gets flat with them |
| | `coals` | `heat` in `ForgePen`'s colours, the same as the metal's. Cold they are ash; while it burns they never go dark |
| | `flames`, `flames_top` | `burning`: a little hotter than the coals, flickering; the second goes round the pot |
| | `melt` | not drawn: the minigame has its own |
| `spirit_anvil` | `hammer` | `hammer`, `hammerX`, `hammerZ`, `hammerUp`: from its fork in an arc onto the struck cell and back |
| `spirit_basin` | `cradle` (the tongs) | `held`, `gripX/Y/Z`, `leanX/Y` (from `BasinShape.hold`): hold the blade's upper end from the quench until it is taken out |
| | `chain`, `winch` | hang between pulley and tongs, and turn with the length of the chain |
| | `sigils` | `charged`, `temper`: shine in the temper's colour while a Characteristic is in the water (a new temper: a line in `Basin.TEMPERS`, else the vein's colour) |
| | `water` | not drawn: the minigame has its own |
| `spirit_altar` | `rune_0` .. `rune_7` | `done`: lit from the smith's left, the newest flares with `flare`; all eight over the finished weapon |
| | `crystal_left`, `crystal_right` | bob and turn; violet while nothing lies there, else `vein`, brighter with `awake` and `flare` |
| | `ring` | `finished`: fades in over the weapon and turns |
| | `cradle` | stands still |

`ForgeStationParts` also adds the few embers and threads of smoke (crucible while it burns, candles of the altar). What a part is told and where it draws is in part 4, "Hooks for models". A picture of
all of it: `spirit-forge/previews/stations_moving.png` in the project's files.

### Adding more

- **A weapon**: a `Weapon('spirit_<id>')` in `blades.py` or `polearms.py` (give it a body, three hilts, `asleep` and `awake`), its name in `WEAPONS` in
  `forge_kit.py`, a drawing in `weapon_icons.py`. In Java its line in `WeaponType` is enough.
- **A hilt**: a line in `Hilt`, its id in `HILTS` in `forge_kit.py`, a grip for every weapon and its icon. Run all weapon scripts again.
- **A tier**: a line in `IngotTier`, its vein and heart in both colour tables, then `icons.py`.
- **A station**: a `Station('spirit_<id>')` (a part named `base` stands still, the others move) and a `StationPart` for what moves, in `ForgeStationParts`.

### Looking at it without the game

Give a script `--look <folder>` and it only draws pictures, such as a weapon from all sides, in the hand and in your own view. In code: `weapon.look(folder)`.
In the game, `-PonlyTests=spirit_forge_look_*` checks the colours and that no file is missing.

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
   hit. Needs a charge over 40%. An arc hits also when nobody was aimed at: the nearest in it then takes the attack of step 3, at `others`.
   When something refuses that attack (a root, a form without hands), nobody in the arc is hit.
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
id in `client/animation/SpiritForgeSwings` with its cut arriving `impact` ticks in, and draw it in the weapon's class in `swing/` (below, "Swing effects"). The client
makes its swing rule from the same table.

### Signature moves

One for each weapon, on its own key: **B**, rebindable (Controls > Key Binds, "Spirit weapon: signature move"). Code: `item/spirit_forge/SignatureMoves`.

It needs a forged weapon in the main hand, awake, from an ingot of Sequence 5 or stronger. It costs 10% of a full bar of the *ingot's* Sequence, once, whatever it
hits (free in creative), and then rests for 8 seconds, shown by the hotbar. Asleep, too weak, too little spirituality, resting, nobody to aim at, no room, held or
silenced: it says so and costs nothing. The chain starts over after a move, and a blow that was on its way is dropped. Put the weapon away and the move is over at once.

| Weapon | Move | What happens | Swing, ticks | Hands busy |
|---|---|---|---|---|
| Dagger | Shadow Step | An enemy on the crosshair within 8 blocks: at tick 2 you stand behind its back, facing it. Your next hit within 3 s counts as from behind (1.5x) | 12 | 3 |
| Sword | Crescent | At tick 5 a slash 2.6 wide and 1.2 high flies 10 blocks, one a tick, through everybody: 150% each. A wall stops it | 20 | 12 |
| Rapier | Thousand Points | An enemy on the crosshair within reach + 0.5: thrusts at ticks 3, 5, 7, 9 (45%) and 12 (90%) while it stays within reach + 1.5 and before you. It is slowed | 18 | 14 |
| Katana | Severing Line | Ticks 4 to 7: 8 blocks ahead, over steps of a block, to a wall, lava or the edge of a drop deeper than 6. At tick 11 everybody within 1.3 blocks of the way takes 150% | 22 | 14 |
| Scythe | Reaping | Everybody in sight within 6 blocks is drawn in from tick 2 to 11 (not what nothing moves), and at tick 14 all within reach + 0.5 take 125% | 30 | 18 |
| Spear | Returning Lance | Thrown at tick 5: 2 blocks a tick, 20 blocks or to a wall, through everybody (120%), then back to you through anything (80%). Until then the hand is empty and cannot attack | 14, the catch 10 | 14, or until it is back |
| Shuriken | Ring of Stars | Twelve stars all around at tick 4 and twelve more between them at tick 9; each ring hits everybody once (90%). The nine of the set are not used | 18 | 12 |

Shares are of a full hit: metal, spirit damage, temper and enchantments (`SpiritWeapons.strikeFree`, a hit that is paid for already). They are constants at the top of
`SignatureMoves`; the swings (`client/animation/SpiritForgeSwings`) and looks (`SpiritMoveFx`) are made to the ticks above.

**The key.** The Monocle's gaze has B too. While both are on one key, a press with a forged weapon in the main hand is the move's alone, also when it is refused; without one
the gaze works as ever (`client/spirit_forge/SignatureMoveKeyClient`).

**Add a move.** A line in `SignatureMoves.MOVES` (name, swing id, its length, how long the hands are busy, the method) and the method, an `Act`:

```java
private static boolean myMove(Cast c, int tick) {
    if (tick == 0) return (c.target = Spells.aimEnemy(c.player, c.level, 6)) != null || refuse(c.player, "no_target");   // before it is paid for
    if (tick < 5) return true;                                                                                            // once a tick: more to come
    c.strike(c.target, 2f);                                                                                               // two full hits, free
    return false;                                                                                                         // that was all
}
```

Then its swing, its look and its name in `en_us.json` (`spirit_move.circle_of_inevitability.<weapon>`).

`SForgedMovePacket` carries the key press; `CForgedMovePacket` tells everyone in sight that a move began, that the lance is back or that it was broken off
(`SwingPlayer.move` plays the swing, drops clicks while the hands are busy and hides the thrown spear). Tests: `-PonlyTests=spirit_forge_move_*`.

### For other code

- `SignatureMoves.busy(player)`: in a move, or the lance is away (server). `lanceAway(player)`, `cost(sequence)`.
- `AttackChains.landing(player)`: this attack or hurt is the blow itself. `pending(player)`: clicked, not landed yet.
- `charge(player)`, `step(player)` (from 0), `ticksSinceSwing(player)` (the swing before this one; `NEVER` when none).
- `onSwing` is called by `AttackChains` as a step begins: put a hook for that in there.
- Tests: `-PonlyTests=spirit_forge_chain_*`. In a test, `player.attack(mob)` only starts the swing; look at the mob after `impact` ticks.

### Looks and sounds of chains and moves

| What | Where |
|---|---|
| Swings of the chains and moves | `client/animation/SpiritForgeSwings` |
| When the chains' effects play, the ten vein colours (`VEIN`) | `item/spirit_forge/ChainTrails` |
| The effects of each weapon's chain | `item/spirit_forge/swing/<Weapon>Look` |
| Looks of the six moves | `item/spirit_forge/SpiritMoveFx` |
| Which sound when | `item/spirit_forge/SpiritForgeSounds`, names `spirit_forge.*` in `sounds.json` |
| Flying crescent, lance, shadow, hooks (models) | `tools/model_gen/spirit_forge_moves/models.py` |
| The sounds themselves | `tools/model_gen/spirit_forge_moves/sounds.py` |

In the game: `/spiritmovefx all` (or one name, TAB lists them) plays the looks, `/spiritmovefx chain_sword` a whole chain, `sword_3` its third attack, `asleep_sword` the chain asleep, `/swinganim spirit_move_sword` the swing. Put two or three zombies in front of you.

Without the game:

```
python3 tools/swing_stage/swing_stage.py all out/                                  every chain, first and third person, with its trails
python3 tools/model_gen/spirit_forge_moves/scenes.py out.png crescent reaping      swing and look of a move together, tick by tick
python3 tools/fx_stage/stage.py --play spirit_moves                                what every look sends, what throws, what is never taken away
```

Run one of these at a time: they share a folder in /tmp.

### Swing effects

Every weapon has effects of its own, on the stroke, round the one who swings and where the blow lands, so that it can be told by them alone. They build up to the last step of the chain.

| Weapon | Theme | On the stroke | Around you | The last step |
|---|---|---|---|---|
| Dagger | Claws in the dark | Ragged rips, black inside; barbed fangs for the stabs | A skid and a shadow under the left, then the right foot | A huge X of claws, a pool of shadow snaps open |
| Sword | A knight's light | A wing of feathers with a bright edge | Each cut writes a third of a ring of heraldic signs | Three wings whirl round, the ring closes, rays rise |
| Rapier | The stars | A needle with star beads, an open compass rose at its point | A star chart on the ground, an astrolabe behind the shoulder | Four stars are joined round the target, the chart is whole |
| Katana | Ink and water | One brush stroke, a hairline stays | Ripples as on still water, petals | Straight down: the ripples part, petals rain |
| Scythe | The grave | A torn shroud on a bright edge, souls dragged out of it | Mist drawn in while it is raised, blown out by the blow | The ground tears open, the dead stand up round you |
| Spear | The gale | A lance of wind with a screw round it | Dust from the rear foot, a wedge of arrows on the ground | A wall of wind with breaking waves, a gust |

Colours: the vein of the Sequence, and the temper's colour in places (`Ink.accent`); a tempered blade also sheds its temper's particles along the stroke (`Ink.TEMPERS`, one line each).
Asleep a stroke is faint pale steel, with a few particles and nothing around you.

**Add one.** A class in `item/spirit_forge/swing` that implements `SwingLook` (`strokes`, `around`, `lands`, and `gathers` if something comes before the blow) and a line in `SwingLooks`. Draw with the `Pen`:

```java
@Override public void strokes(Pen pen, int step) {
    SlashFx cut = CUT.arc(step == 0 ? -160 : 160).rotation(0, 0, 20);   // minus: from right to left; the last number tilts it
    pen.cut(pen.ink.body(cut, 0xE0), 1.15, .5f);                        // 1.15 blocks up, half of its way done when the blow lands
    pen.shed(pen.ink.lit(SPARK, 0xFF), 8, cut, 1.15, .5f, .05, .1, 0);  // particles off it as the blade passes
}
```

The Pen takes care of left-handed players, of when things appear, and of how much is drawn: at most `MOST` (44) particles a step, fewer when more than four weapons swing within 24 blocks in a
second (`Crowd`), none that would fly before your own crosshair. `ground`, `body`, `lineExtra` and the other "extras" are left out asleep, in a big crowd and for viewers with particles on Minimal. The server sends
all of it, so everybody near sees the same. Pictures: `textures/particle/slash/forge` and `fx/forge`, drawn by `tools/model_gen/spirit_forge/swing_fx/<weapon>.py`.

Looking at it without the game (`--bare` hides the weapon, `down` looks at your feet, `high` from above behind; `count` says how much every step sends):

```
python3 tools/swing_stage/swing_stage.py sheet out.png spirit_sword_4 --views first,down,side,high --ticks 3,4,5,7,10 --temper "Red Priest" --bare
python3 tools/swing_stage/swing_stage.py count
```

Test: `-PonlyTests=spirit_forge_look_swings`.

## The stations and their minigames (part 4)

Four blocks, used in this order. Everything is played in the world: no screens, short hints over the hotbar. Code: `item/spirit_forge/station/` and
`client/spirit_forge/station/`.

| Block | Recipe (rows of the crafting table) |
| --- | --- |
| Spirit Crucible (`spirit_crucible`) | bricks, cauldron, bricks / bricks, blast furnace, bricks / bricks, bricks, bricks |
| Spirit Anvil (`spirit_anvil`) | 3 amethyst shards / an anvil in the middle / iron block, empty, iron block |
| Quenching Basin (`spirit_basin`) | copper, empty, copper / copper, amethyst shard, copper / copper, cauldron, copper |
| Awakening Altar (`spirit_altar`) | gold, amethyst block, gold / chiseled deepslate, book, chiseled deepslate / 3 chiseled deepslate |

Between the steps the piece is one item, the **billet** (`spirit_billet`). All it has been through is in its component (`Billet`), so it can be carried, stored and finished
elsewhere. It loses half its heat every 30 s in a hand or a chest, every 22 s on the anvil. Glow: white from 80%, orange from 55%, red from 30%, dark below.

### How each step is played

**1. Crucible.** Right click it with the metal of the ingot's Sequence (3 iron ingots for 9 to 7, 2 diamonds for 6 to 4, 1 netherite ingot for 3 to 0), one spirit ingot and fuel, in any order. Coal
and charcoal burn 30 s, a blaze rod 60 s, a block of coal 270 s; 300 s fit in. An empty hand pumps the bellows; the first pump starts the smelt. Keep the heat inside the drifting band
for the needed time. Score: time inside, divided by all the time since it was first inside. An empty hand takes the finished billet.
Before the smelt begins, sneaking with an empty hand takes ingot and metal back. To **reheat** a billet put it in again and pump: it cannot burn. An empty hand takes it out at 95% heat (or when
the fuel is gone), a sneaking one at any time. A quenched blade is refused.

**2. Anvil.** Lay a smelted billet on it. A right click with a blueprint chooses the weapon, and another blueprint changes it, until the first strike. The blueprint is not used up. Each press of the left button strikes the cell you look at once, 7 ticks apart at least.
White and orange metal moves up to 2 units a strike, red 1. Each unit goes to the neighbour that lacks metal most; where none lacks any it runs on toward the nearest cell that does, up to
3 cells (red: 1). Metal is never lost. It ends when the outline is matched, when no strikes are left, or with sneak + left click. Score: how much of the error of the first bar is gone, less
15% for the third strike on dark metal and for each one after it (only a Paragon's billet outlives those).
Sneak with an empty hand to take it off for the fire: shape, strikes and cold strikes stay in the billet.

**3. Basin.** A water bucket fills it for 3 quenches. **Only a Paragon** may put a Characteristic in first, by right click or tossed in (one of the stack is taken);
one whose Pathway has no temper is refused. Its **Sequence must be the ingot's**: a blade of another one is not taken while it lies there, and nobody else can quench with it. Sneak with an empty hand to get
it back. Without one anybody may quench.
Then right click with the hammered blade, orange or hotter. Turn your head against the pull: one degree is 0.03 of lean, and 1 is the end. From Sequence 6 on it also
pulls forward and back. Score: 1 less 1.4 times the average lean. Should the smith be no Paragon any more when the
quench is done, the blade comes out without a temper and the Characteristic stays in the basin.

**4. Altar.** Lay the quenched blade on it, then the hilt: leather, a bone or a blaze rod. The runes play a row, and you click them in the same order (left or right). It begins with 3 runes and grows by
one each round, up to the longest row of the ingot (table below). **A smith above the ingot is shown fewer**, of any Pathway: each weighted step above it takes one rune off
the longest row, never below one, and for Sequence 0 above a weaker ingot there is only ever one (`RuneGame.lastLength`). The first round is never longer than the longest. Only a Beyonder can do it. All runes together, however few, take a quarter of a bar: your own, or that of the ingot's Sequence if that is smaller. Each rune is paid once, however often the row is played
again. Without enough spirituality the rune waits, and it is no mistake. Ingots of Sequence 4 and stronger need a Ritual Table within 4 blocks. Each wrong rune takes 0.3 off the score, which
never falls below 0.1.

A Paragon is helped in all four, see [The craftsman](#the-craftsman) in part 5. They are told how much as each step begins.

Quality is the average of the four scores: below 50% Crude, from 50% Sound, from 75% Fine, from 92% Masterwork.

### Numbers by Sequence

| Sequence | Heat band | Its drift | Time inside | Strikes, times par | Quench | Pull a tick | Pulls both ways | Longest row (runes in all) | Ticks a rune | Ritual Table |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 9 | ±12.0 | 6.0 | 15.0 s | 1.60 | 8.0 s | 0.020 | no | 5 (12) | 10 | no |
| 8 | ±11.3 | 6.9 | 16.4 s | 1.56 | 8.7 s | 0.021 | no | 5 (12) | 10 | no |
| 7 | ±10.7 | 7.8 | 17.9 s | 1.51 | 9.3 s | 0.023 | no | 6 (18) | 9 | no |
| 6 | ±10.0 | 8.7 | 19.3 s | 1.47 | 10.0 s | 0.024 | yes | 6 (18) | 9 | no |
| 5 | ±9.3 | 9.6 | 20.8 s | 1.42 | 10.7 s | 0.025 | yes | 7 (25) | 8 | no |
| 4 | ±8.7 | 10.4 | 22.2 s | 1.38 | 11.3 s | 0.027 | yes | 7 (25) | 8 | yes |
| 3 | ±8.0 | 11.3 | 23.7 s | 1.33 | 12.0 s | 0.028 | yes | 8 (33) | 7 | yes |
| 2 | ±7.3 | 12.2 | 25.1 s | 1.29 | 12.7 s | 0.029 | yes | 8 (33) | 7 | yes |
| 1 | ±6.7 | 13.1 | 26.6 s | 1.24 | 13.3 s | 0.031 | yes | 9 (42) | 6 | yes |
| 0 | ±6.0 | 14.0 | 28.0 s | 1.20 | 14.0 s | 0.032 | yes | 9 (42) | 6 | yes |

Heat in the crucible runs from 0 to 100; the middle of the band is 62. Par is what a computed good smith needs at white heat (`HammerGame.par`): 14 (dagger) to 37 (scythe) in the rough outlines of
Sequence 9 to 7, 23 to 72 in those of 6 to 4, 33 to 98 in those of 3 to 0.

### What ruins it

| Step | Goes wrong by | Gone | A Paragon as strong as the ingot or stronger loses nothing |
| --- | --- | --- | --- |
| Crucible | More than 4 over the band for 3 s in all (cooling takes it back twice as fast) | Metal and ingot | Progress gone. The ingot keeps its faults (`spirit_smelt_spoiled`) and gets a quarter of the needed time more |
| Anvil | 3 strikes on dark metal, over the whole life of the billet | The billet | The billet is never lost. The third cold strike and each after it: 15% off the hammer score |
| Basin | A lean of 1 | Blade and Characteristic | The blade comes out dark with a flaw (25% off for good), the Characteristic stays |
| Altar | 3 wrong runes, over the whole life of the blade | Blade and hilt; 6 damage, but never the last heart | The damage all the same. Blade and hilt stay, with their wrong runes: each further one strikes back again, and the score is the least (0.1) |

The one who counts is the smith at the station in that moment, with the Sequence they have then. A Paragon weaker than the ingot loses everything like anybody else. One thing more goes wrong: the smith
breaks the block by hand while a smelt, a quench or an awakening runs. Nothing else destroys anything. In the code every such end goes through `StationBlockEntity.goesWrong`: `ruin` for most, `fails` for
the protected.

### Leaving, logging out, breaking the block

- Whoever works at a station is its smith. Nobody else can change, take or add anything until the smith has been more than 8 blocks away, dead or offline for 10 s. Then the next one may go on with what lies in it.
- Leaving, logging out, a server restart and the block being blown up all count as giving up. Crucible: the fire burns down and the score stands still. Anvil: nothing changes. Basin: the blade comes out dark with a
  flaw that takes 25% off its quench score for good; the Characteristic is kept. Altar: the wrong runes stay on the blade, and a new row begins next time.
- **Breaking the block while work runs** (`atWork`: a smelt, a quench, an awakening; the anvil never, its strikes are in the billet):
  - The smith, by hand: everything in it is ruined and only the block drops. A Paragon as strong as the ingot or stronger gets all of it back, with the faults of a failed try. The first left click warns. In creative that one click already breaks it. The altar cannot be broken by hand at all while its runes are lit.
  - Another player, while the station has a smith: refused, in creative too. Once it is free (see above) they can, and it counts as below.
  - Anything else (explosion, command, an ability): nothing is destroyed and no fault forgotten. Basin and altar as above. Crucible: metal and ingot drop and the progress is lost, but the ingot keeps
    the ticks it was outside the band (`spirit_smelt_spoiled`, with a line in its tooltip), and its next smelt starts with them. Without any such tick it stays clean.
- At any other time a broken station drops what was in it. Water and fuel are always lost.
- Things go only into an empty hand. With a full one they stay where they are.

### A new weapon's outline

One file, `data/<namespace>/circle_of_inevitability/forge_outline/<name>.json`, sent to the players' games:

```json
{
  "weapon": "spirit_dagger",
  "levels": [
    { "from_sequence": 9, "rows": ["...1......", "..222221..", "1223333321", "..222221..", "...1......"] },
    { "from_sequence": 6, "rows": ["..."] }
  ]
}
```

- `weapon` is the item id without the mod's name. A digit is the thickness wanted there, a dot is none. Rows are equally long, at most 16 columns and 10 rows; the tip is on the right.
- A billet gets the level with the smallest `from_sequence` that is not below its own Sequence: 9, 6 and 3 give a rough, a middle and a fine drawing.
- The bar at the start, par and the number of strikes follow from the drawing. The finest one is also the blade that basin and altar show.
- The test `spirit_forge_station_outlines` checks that every `WeaponType` has all three levels and can be matched within its par. It needs a restart of the world, not only `/reload`.

### Where things are

- Every number: `ForgeTuning`; what a Paragon's help makes of them: `SmithHelp`. Two values with `_WEAK` and `_STRONG` are for Sequence 9 and 0, with a straight line between them.
- The games without Minecraft in them: `SmeltGame`, `HammerGame`, `QuenchGame`, `RuneGame` (each takes the smith's `help`, 0 for none). The block entities around them: `CrucibleBlockEntity` and so on, with hands, smith, saving and breaking in
  `StationBlockEntity`. What they ask of the rest of the mod: `ForgeHooks`. Strikes: `AnvilClicks` and `SAnvilStrikePacket`; clicks on the floating runes: `RuneClicks` and
  `SRunePacket`. Both take the click before the game does; `StationEvents` only keeps a working station from being broken.
- The server decides everything. The client says only where a press of the button met the metal or which rune it was, and is believed when its player looks there, or nearly (`AIM_NEAR`). The turn of the
  head comes from the server's own player.

### Hooks for models

The renderers draw the game itself: gauge, metal, outline, blade, water, runes. Moving parts (bellows, hammer, tongs, crystals; ours are in `ForgeStationParts`) are added with one line in client setup:

```java
StationParts.set("spirit_anvil", (view, pose, collector) -> { ... });
```

`StationPart.submit` gets a `StationView` (heat, pump, melt, hammer and its cell, water, lean and where the blade is held, Characteristic, light of the runes, finished, colour of the vein; all of it glides from frame to frame) and a pose in the station's own space: 0 to 1, front to the
north. Return true from `drawsMelt()` or `drawsWater()` to take those over.

### Tests

`./gradlew runGameTestServer -PonlyTests='spirit_forge_station_*'`. They click the block entities directly and turn their clocks on with `StationBlockEntity.ahead`, so each is over within one tick.
Breaking while work runs: `smith_breaks_smelt`, `smith_breaks_quench` (in creative), `other_breaks`, `removed_mid_smelt`, `removed_clean`, `broken_before_work`, and `broken` for all four stations.
The Paragon: `paragon_*`, `stronger_ingot_lost`, `temper_rules`, `help_follows`.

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
`Blueprints`: one item per `WeaponType` by itself (`spirit_blueprint_<id>`). Right click a billet on the Spirit Anvil with it and
the billet becomes that weapon (`AnvilBlockEntity.chooses`). It is never used up and nothing is learned. A new weapon's blueprint needs its name in lang, its icon and a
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
| Wanderer | Every fourth hit drops a falling star on the target. | Weaker while you stand still. |
| Error | Each hit steals back a little spirituality. | Now and then it steals from you instead. |
| Justiciar | Hits harder those with more health than you. | Weaker against the badly wounded. |
| Fool | Every fifth hit ties the target up with threads. | Now and then a hit falls short by half. |
| Miracle Invoker | Now and then a hit heals you three hearts. | It draws a little of your spirituality as it waits. |
| Frenzied Mage | Hits much harder while you are below half health. | Now and then it cuts your own hand. |
| Ferry Man | Finishes off the dying: harder below a third of their health. | It drags you down in water. |
| Demoness | Hits freeze and slow the target. | Monsters around you notice you. |
| Profane Presbyter | Wounds it makes cannot be healed for a while. | Weaker while you are unhurt. |
| Abyss | Hits leave a corroding filth. | Now and then your sight goes dark. |
| Mother | Hits poison the target. | Roots hold you: you jump lower. |
| Visionary | Every sixth hit fills the target with dread. | Now and then your head swims. |
| White Tower | Each hit on the same target in a row is harder. | Lost in thought, you break blocks slowly. |
| Left Hand Of Decay | Hits make the target decay. | The decay reaches back and sickens you at times. |
| Servant Of Concealment | Every fourth hit blinds the target. | Slower in sunlight. |
| Chained | Every fourth hit binds the target in place. | The shackles slow your swings. |
| Duke Of Entropy | Hits bring a random affliction. | Some hits come out weak. |
| Hermit | Every third hit strikes again with starlight. | Weaker in company. |
| Paragon | Finely made: a hit costs much less spirituality. | Heavy: your swings are slower. |
| Condenser | Hits make the target heavy. | Dense: falls hurt you more. |
| Planeswalker | Every fourth hit repeats on another enemy nearby. | Weaker while your feet are off the ground. |
| Door | Reaches a whole block further. | Leaves you open: less armor. |
| Wheel Of Fortune | Lucky hits strike much harder. | Unlucky hits barely strike. |
| Sublunary Eye | Hits mark the target: it glows and cannot hide. | At night you glow as well. |
| Death | Hits wither the target. | You have two hearts fewer. |
| Hanged Man | Hits leave a bleeding wound. | Now and then it takes your blood too. |
| Eternal Aeon | Each hit heals you and your friends nearby. | Weak against beasts that meant no harm. |
| Chaos Mist | Hits harder those who wear armor. | A hit costs more spirituality. |
| Eternal Edict | The target's attacks may fail. | Weaker while you sprint. |
| Second Law | Hits sap the target's strength. | It slowly drains your spirituality. |
| Everlasting | Every hit in a row makes the next one harder. | Its ravings draw monsters to you. |
| Tail Devourer | A kill feeds and heals you. | It hungers, and bites you when you are starving. |
| Chaos Primogenitor | Hits bring fire, frost or lightning by chance. | Now and then your arms grow weak. |
| Patriarch | Hits sow seeds of desire, each making the next harder. | Weaker when nobody is near you. |
| Black Emperor | Hits harder those with less health to their name than you. | Weaker against giants. |

The numbers of each are on its line in `Tempers.TEMPERS`. A new Pathway needs that line, its two texts and a colour in `TemperColours`.

- **Who and with what:** only a Paragon can quench with a Characteristic, and only an ingot of the same Sequence (part 4, the basin).
- **Strength:** goes by that Sequence: 40% at Sequence 9, even steps up to 100% at Sequence 0. Drawbacks do not grow. (Weapons from before that rule may have two
  different ones: then the weaker decides.)
- **Resonance** (the temper is your own Pathway): hits cost 25% less, the trait is 25% stronger, the drawback is halved.
- `Tempers.of(stack)` gives the temper of a Characteristic, or null when its Pathway has none (then do not use it up). `Tempers.describe(weapon, holder)`
  gives its tooltip lines. `Tempers.isAnswering()` is true while the Tyrant's lightning lands: that damage is no hit of the weapon.

### The craftsman
A Paragon, of any Sequence. `Craftsman` has the rules, `SmithHelp` the numbers, `SequenceGap.weighted` counts the steps. Server only; the station sends its `help` to the clients.

- **Help in all four steps**, by their Sequence and the ingot's: the same Sequence is moderate, a weaker ingot a lot, a stronger one a little. The steps from 5 to 4 and from 1 to 0 weigh as much as three others.
- **Nothing is ever lost** on an ingot of their own Sequence or a weaker one. What goes wrong costs score and is tried again (the table "What ruins it" in part 4).
- **Only they can use a Characteristic** at the quench, and its Sequence must be the ingot's. How strong they are themselves does not matter for that.
- Crude becomes Sound, unless the ingot is more than one weighted step stronger.
- The help is asked anew each tick: a smith who advances in the middle of it feels it at once.

Help in percent, by the smith's Sequence (rows) and the ingot's (columns). It is called "a lot" from 65%, "moderately" from 40%, "a little" from 17% and "barely" below:

| Smith \ ingot | 9 | 8 | 7 | 6 | 5 | 4 | 3 | 2 | 1 | 0 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| **9** | 50% | 33% | 21% | 14% | 9% | 5% | 5% | 5% | 5% | 5% |
| **8** | 100% | 50% | 33% | 21% | 14% | 5% | 5% | 5% | 5% | 5% |
| **7** | 150% | 100% | 50% | 33% | 21% | 6% | 5% | 5% | 5% | 5% |
| **6** | 200% | 150% | 100% | 50% | 33% | 9% | 6% | 5% | 5% | 5% |
| **5** | 250% | 200% | 150% | 100% | 50% | 14% | 9% | 6% | 5% | 5% |
| **4** | 400% | 350% | 300% | 250% | 200% | 50% | 33% | 21% | 14% | 5% |
| **3** | 400% | 400% | 350% | 300% | 250% | 100% | 50% | 33% | 21% | 6% |
| **2** | 400% | 400% | 400% | 350% | 300% | 150% | 100% | 50% | 33% | 9% |
| **1** | 400% | 400% | 400% | 400% | 350% | 200% | 150% | 100% | 50% | 14% |
| **0** | 400% | 400% | 400% | 400% | 400% | 350% | 300% | 250% | 200% | 50% |

The formula, with `lead` the weighted steps the smith is ahead: `0.5 + 0.5 x lead` when ahead, at most 400%, and `0.5 x 0.65^-lead` otherwise, at least 5%.

| Step | What it changes | At 400% | At 200% | At 100% (one step ahead) | At 50% (the same) | At 21% (two behind) |
| --- | --- | --- | --- | --- | --- | --- |
| Crucible | Width of the band | x3.80 | x2.40 | x1.70 | x1.35 | x1.15 |
| | How far it drifts | x0.23 | x0.37 | x0.54 | x0.70 | x0.85 |
| | Time inside it needs | x0.41 | x0.59 | x0.74 | x0.85 | x0.93 |
| Anvil | Speed of cooling, in the hand too | x0.23 | x0.37 | x0.54 | x0.70 | x0.85 |
| | Strikes | x3.00 | x2.00 | x1.50 | x1.25 | x1.11 |
| Basin | Pull | x0.33 | x0.50 | x0.67 | x0.80 | x0.90 |
| | How much faster it tips the further it leans | x0.70 | x0.83 | x0.90 | x0.95 | x0.98 |
| Altar | Ticks a rune | x3.40 | x2.20 | x1.60 | x1.30 | x1.13 |
| | What a wrong rune costs | x0.27 | x0.43 | x0.60 | x0.75 | x0.88 |
| | Spirituality | x0.33 | x0.50 | x0.67 | x0.80 | x0.90 |
| All | Mistakes forgiven (3 x help, rounded down) | 12 | 6 | 3 | 1 | 0 |

At the highest help the heat band covers nearly the whole gauge, and the metal can hardly burn.

Tests: `-PonlyTests=spirit_forge_material_*`
