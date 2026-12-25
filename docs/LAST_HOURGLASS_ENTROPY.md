# The Last Hourglass: Rot, Entropy, One Way and the Ash Desert

Four of the powers of [The Last Hourglass](SEALED_ARTIFACTS.md#the-last-hourglass-uniqueness). They all happen by themselves.
Numbers are in the part 4 section of `HourglassTuning`.

## Rot

Whatever Rot the hourglass gives an enemy goes through `HourglassRot.give(player, foe, amount)`:

| Who gets it | How much |
| --- | --- |
| Hourglass in either hand | all of it |
| Hourglass in the inventory | half |
| Bosses | half |
| Undead / spirits | twice as much / half |
| Stronger than you | 15% less for each Sequence they stand above you, never under a quarter |
| Cows, villagers, friends, pets, servants | none |

At 100 Rot an ordinary creature dies at once if you are of Sequence 4 or stronger. If not, it can't heal and wastes away. A boss
never dies outright. The hourglass does not raise your Sequence here: without a Pathway you count as the weakest there is, so strong
Beyonders rot slowly for you.

## Entropy (always)

Every blow an enemy lands and every ability it uses within **24 blocks** of you gives it **2 Rot**, whoever it was aimed at.

- One act counts once: a cast and the blow it lands, or five hits at the same moment, are 2 Rot and not 4 or 10 (at most one act
  every half second).
- From the inventory it reaches as far and gives 1.
- With two hourglasses near, the nearer one counts.
- Diseases, thorns and a blow stopped by a shield give nothing. A shot counts when it hits, not when it is fired.

**With the Second Law Pathway.** At Sequence 0 the Pathway has an Entropy of its own: 1 Rot for each act within 64 blocks. The two add
up. An enemy gains **3 within 24 blocks** and 1 further off.

## One Way (always)

Enemies within **16 blocks** (8 from the inventory) can't heal, can't be purified or cleansed, get no new absorption hearts and don't
come back from death: no totem, no ward, no second life.

- It holds enemies only. You, your friends, pets and servants heal as always. (What it costs you is one of the downsides.)
- The hourglass counts as Sequence 1, or as your own Sequence if you are of Sequence 0. Only somebody stronger than that can cleanse
  an enemy next to you, so in practice a Sequence 0. Nobody can if you are of Sequence 0 yourself.
- Plain healing is refused whoever it comes from.

## Ash Desert (unsealed, from Noon on)

The ground within **24 blocks** turns to ash, from your feet outward, and follows you as you walk. It needs the hourglass in your hand:
in the inventory there are no Hours.

- **It always comes back**, plants too, 20 to 28 s after you have left it, sealed the glass, died, logged out, or the fight is over.
- **Only open natural ground turns:** earth, grass, sand, gravel, snow and plain rock, with nothing on it or only a small plant. Ores,
  planks, bricks, farmland, paths, chests, what you placed in the last minute, and ground under a tree, a tall flower or a torch stay as
  they are. A floor of plain stone or earth older than that turns like the ground does, and comes back.
- **Enemies standing on it** gain **1 Rot a second**.
- **Fire goes out:** whoever burns stops after 3 s, and so do burning blocks within 16 blocks (not on netherrack).
- **What enemies conjured crumbles:** fields, domes, walls, conjured gear and summons lose 5% of their whole time each second,
  constructs 5% of their health. With the Second Law's Decline open at the same time it wears once, not twice.
- **Where blocks may not change** (the mobGriefing rule is off, or adventure mode) nothing turns, and every enemy standing on the
  ground within 24 blocks counts as standing on ash.

| Number | Value | In `HourglassTuning` |
| --- | --- | --- |
| Entropy: reach, Rot, one act every | 24 blocks, 2, 10 ticks | `ENTROPY_RANGE`, `ENTROPY_ROT`, `ENTROPY_ONCE_IN` |
| One Way: reach, counts as Sequence | 16 blocks, 1 | `ONE_WAY_RANGE`, `ONE_WAY_RANK` |
| Ash: reach, Rot a second | 24 blocks, 1 | `ASH_RADIUS`, `ASH_ROT` |
| Ash: comes back after | 560 ticks after it was last held | `ASH_BACK` |
| Ash: places looked at and blocks turned in a tick | 60, 12 | `ASH_LOOKS`, `ASH_BLOCKS` |
| Ash: looked for above and below your feet | 6, 8 blocks | `ASH_UP`, `ASH_DOWN` |
| Ash: wear, times Decline's 5% a second | 1 | `ASH_WEAR` |

Code: `HourglassRot`, `HourglassEntropy`, `HourglassOneWay`, `AshDesert`, `HourglassHolders` in
`item/artifacts/uniqueness/last_hourglass/`. Shared helpers: `BlockAging.turn` and `Declining` ([SPELL_KIT.md](SPELL_KIT.md)).

For tests: a game test's player never ticks, so it is nobody's holder until the test calls `HourglassHolders.look(player)`, and its Ash
Desert never opens by itself. Run `-PonlyTests=last_hourglass_rot`, `_entropy`, `_one_way` or `_ash`.
