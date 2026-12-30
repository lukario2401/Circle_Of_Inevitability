# Structures

Places that spawn while exploring, all under `circle_of_inevitability:`.

| Place | How often | Where |
|---|---|---|
| `ritual_site` | like villages | most land |
| `gathering_house` | like villages | plains, forests, taiga, savanna |
| `pirate_ship`, `pirate_ship_beached` | like shipwrecks | shallow oceans / beaches |
| `catacombs_of_trier` | like trial chambers or rarer | plains, forests, taiga, savanna |

```
/place structure circle_of_inevitability:catacombs_of_trier            the whole thing, on the ground
/place template circle_of_inevitability:pirate_ship/beached            one file, exactly here
/locate structure circle_of_inevitability:ritual_site
```

All paths below are in `src/main/resources/data/circle_of_inevitability/`. Nothing here needs code unless it says so.

## Another version of a place, or another room
1. Make the file: build it in the game and save it with a structure block, or write it in Python (`tools/structure_gen`, run from that
   folder; `python look.py <textures/block folder> out.png name` draws it without the game). It goes to `structure/`.
2. Add its name to a list:
   - a building: `templates` in `worldgen/structure/NAME.json`, with a `weight` and a `sink` (how many layers lie in the ground;
     for `"stands_on": "sea"`, how many are at or under the water's surface)
   - a room of the Catacombs: the list for its shape in `worldgen/structure/catacombs_of_trier.json`. A cell is 11 wide, 8 high, 11 deep;
     which sides are open for each shape is written in `MazeStructure`.

## A new place
- `worldgen/structure/NAME.json`: `"type": "circle_of_inevitability:site"` for one building, `:maze` for a labyrinth. Copy one that is there.
- `worldgen/structure_set/NAMES.json`: `spacing` is the average distance in chunks, `separation` the smallest. A new `salt` for each.
  `exclusion_zone` keeps it away from one other set, so that they are not built into each other.
- `tags/worldgen/biome/has_structure/NAME.json`: its biomes.

## Who and what waits in it
A file holds marker entities that name a role; they turn into it when the structure appears in a world.
- `/structurespot ritual_guard` or `/structurespot ritual_guard 60` (a 60% chance) puts one down where you stand, `/structurespot clear`
  removes those near you. In Python: `b.spot('ritual_guard:60%', x, y, z)`.
- A new role is a line in `structure/Spots.java`: `register("name", (level, spot) -> spot.beyonder(EntityTypes.ZOMBIE, Map.of(9, 60, 8, 40)))`.

## Loot
`loot_table/chests/*.json` and `loot_table/spots/*.json`. A random Characteristic, Sequence and weight:
`{"function": "circle_of_inevitability:random_characteristic", "sequences": {"9": 60, "8": 40}, "pathways": ["Fool"]}` (`pathways` may be left out).
Uniquenesses never go into structure loot.

## The masked traders
- An offer: a file in `villager_trade/gathering/TRADER/`, and its name in `tags/villager_trade/gathering/TRADER.json`.
  `trade_set/gathering/TRADER.json` says how many offers one guest has.
- A new kind of trader: those three, a name in `MaskedBeyonder.TRADES`, and `entity.circle_of_inevitability.masked_beyonder.NAME` in the
  language file. It gets the role `masked_NAME`.
- A mask: a painter in `tools/model_gen/structures/folk.py`, and `MaskedBeyonder.MASKS` one higher.

## Rumors
`circle_of_inevitability/rumor/NAME.json` with a name, a text and the structures it leads to (any structure, not only ours). A paper that
carries it: `/give @s circle_of_inevitability:rumor[circle_of_inevitability:rumor="circle_of_inevitability:NAME"]`; its name in the
tooltip is `rumor.circle_of_inevitability.NAME`. Without the component a paper tells a random one. To sell it, copy a `rumor_...` offer.

## The candle rule
It holds around marker entities tagged `coi_zone.candle`, `coi_size.N` (blocks to each side), `coi_height.N` (up and down), so any structure can
use it. The numbers (seconds until the shade comes, draughts) are at the top of `CandleDark`; the shade's speed and touch in `CatacombShade`.

Tests: `./gradlew runGameTestServer -PonlyTests='structure_*'`
