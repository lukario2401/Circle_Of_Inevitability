# Advancing between Sequences

1. **Digest** the current Sequence to 100%. Acting like your Pathway makes it faster.
2. **Brew** the potion of the next Sequence: throw its Beyonder Characteristic and the recipe's ingredients into a water cauldron over a lit campfire, then use a glass bottle on the cauldron. If something is missing, nothing is taken.
3. **Drink** it. From Sequence 5 on, do that within 8 blocks of a [Ritual Table](RITUAL_TABLE.md) while the ritual's conditions are met.

A refused potion is kept and chat lists what is missing. `/beyonder advance` shows the same list, the recipe and the acting rules at any time. A Sequence 9 characteristic is still eaten raw to start a Pathway, and so are the gambles ([SEQUENCES.md](SEQUENCES.md)).

## Adding your own

Everything below is a JSON file under `src/main/resources/data/circle_of_inevitability/circle_of_inevitability/` (in a data pack: `data/<namespace>/circle_of_inevitability/`). The file name is up to you. A world reads them when it opens. A mistake in one stops the world from loading, and the log names the file.

`pathway` is the exact Pathway name. Leave it out of a potion or a ritual to make it the shared one for every Pathway. A file that names a Pathway replaces the shared one for that Sequence. `sequence` is the Sequence the player becomes.

### A potion: `sequence_potion/`

```json
{
  "pathway": "Fool",
  "sequence": 8,
  "ingredients": [
    { "item": "minecraft:paper", "count": 8 },
    { "item": "minecraft:amethyst_shard", "count": 2 }
  ]
}
```

The characteristic is always needed and is not listed. Any item id works as an ingredient.

An ingredient can also be anything out of an item tag: `{ "tag": "minecraft:skulls", "count": 1, "name": "Mob Head of any kind" }`. With `"different": true` every piece has to be another item (four different pottery sherds). `name` is what the player reads; it may be left out.

### A ritual: `advancement_ritual/`

```json
{
  "pathway": "Fool",
  "sequence": 4,
  "conditions": [
    { "type": "altar_rank", "rank": 3 },
    { "type": "time", "is": "night" },
    { "type": "weather", "is": "thunder" },
    { "type": "present", "entities": ["minecraft:villager"], "count": 5, "radius": 16 },
    { "type": "offering", "item": "minecraft:gold_ingot", "count": 8 }
  ]
}
```

| Type | Settings |
| --- | --- |
| `altar_rank` | `rank` 1 to 3 |
| `time` | `is`: `night` or `day` |
| `weather` | `is`: `clear`, `rain` or `thunder` |
| `present` | `entities`, `count` (1), `radius` in blocks around the table (16) |
| `offering` | `item`, `count` (1); taken when the player advances |
| `coordinates` | `count` (4), `apart` in blocks (500), `block` (`minecraft:lodestone`): blocks the player set down and that still stand. Another block than a lodestone also goes into `Milestones.TRACKED` |
| `visited` | `structures`: the player has stood in each of them since the last potion |
| `legends` | `count` (9), `apart` (200), `dimensions` (any): books the player signed, on lecterns there |
| `place` | `dimension`, `from_middle` in blocks (0), `lit_beacon` within so many blocks (0: none needed) |
| `sealed_in` | `blocks`, `most` (6000): a closed room of these, no larger than so many blocks |
| `moon` | nothing: a night with a full moon (`Moonless` can take it away) |
| `last_death` | `radius` (8), `or_biome` (`minecraft:soul_sand_valley`): where they last died; whoever never died stands in that biome |
| `characteristic` | `pathways`, `most` (1): a Beyonder characteristic of one of these, of any Sequence. Up to `most` of the same are taken. Code hears which: `RitualCondition.Characteristic.addListener` |
| `done` | `deed`, `text`: the code has said `Milestones.done(player, "my_deed")` since the last potion |
| `now` | `what`: something only code can tell, registered once with `RitualCondition.Now.register("my_name", (player, table) -> ..., () -> text)`. A fourth argument `player -> ...` takes what it costs once the whole ritual is met. There are `deepest_fear`, `solitude`, `god_asleep`, and for the [Fool](pathways/fool_pathway/FOOL.md#becoming-stronger) `singer`, `performance`, `signed_long_ago`, `brought_back`, `puppet_town` and `fooled_once` |

An empty `conditions` list frees that Pathway from the shared ritual.

### Acting: `acting/`

```json
{
  "pathway": "Red Priest",
  "rules": [
    { "description": "hunt 4 mobs", "statistic": "minecraft.custom:minecraft.mob_kills", "count": 4, "percent": 1, "cooldown_seconds": 60 }
  ]
}
```

A rule counts a Minecraft statistic (the names `/scoreboard objectives add` suggests, such as `minecraft.killed:minecraft.zombie` or `minecraft.crafted:minecraft.book`). Every `count` of it gives `percent` digestion, then the rule rests for `cooldown_seconds` (60). An optional `while` takes conditions like a ritual's, for example only at night. Distances count in centimetres, time in ticks, damage in tenths.

Some things no statistic counts. A rule can name a `deed` instead of a `statistic`, and a `sequence` when it is only for that one:

```json
{ "description": "enter a biome you have never been to", "sequence": 5, "deed": "new_biome", "percent": 2, "cooldown_seconds": 0 }
```

| Deed | Counted when |
| --- | --- |
| `new_biome`, `new_structure`, `new_village` | for the first time ever they stand in one of that kind |
| `book_read` | somebody else reads a book they signed |
| `lost_found` | they pick up what another player threw away, or open a loot chest nobody has opened |
| `new_door`, `act_seen`, `image_struck`, `ball_found`, `blow_avoided`, `new_page`, `not_found`, `enemy_hidden`, `scene_brought` | said by the abilities of the [Door](pathways/door_pathway/DOOR.md#becoming-stronger) |
| `sunrise_seen`, `poem_heard`, `dream_told`, `laid_to_rest`, `friend_soothed`, `new_spirit`, `new_strong_spirit`, `village_watched`, `ran_away`, `stood_still`, `nobody_saw_you`, `searched_in_vain`, `beyonder_mishap` | said by [Darkness](pathways/darkness_pathway/DARKNESS.md#becoming-stronger) |
| `asked_for_another`, `danger_in_time`, `smiled_hurt`, `reveal_watched`, `reveal_prepared`, `taken_for_another`, `puppet_far_kill`, `ran_unknowing`, `sherd_dug_up`, `new_structure`, `wish_fulfilled`, `puppet_town_day`, `divination_failed` | said by the [Fool](pathways/fool_pathway/FOOL.md#becoming-stronger) |

Rules exist for Fool, Miracle Invoker, Door, Error, Red Priest, Tyrant, Sun, Darkness, Servant Of Concealment, Twilight Giant, Moon, Mother, Hermit and Paragon. The other Pathways digest at the usual speed until they get a file.

### In code

- A new kind of condition: a record in `advancing/RitualCondition`, one line in its `TYPES`, its text in `en_us.json`.
- A new kind of requirement: one entry in `AdvancementRequirement.ALL`.
- A new deed: `Acting.did(player, "my_deed")` from the code that sees it happen, whoever the player is; `Acting.first(player, "my_deed", what)` when it counts once for each `what`. Then any acting file can name it.
- Where players have been, what they set down and which books they signed, and anything else since the last potion (`done`, `has`): `advancing/Milestones`.
- Something that happens when somebody advances: `Digestion.addListener((player, sequence) -> ...)`.
- Acting without a rule: `Digestion.add(player, percent)`.

Tests: `./gradlew runGameTestServer -PadvancingTests`.
