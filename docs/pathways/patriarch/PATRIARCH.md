# Patriarch (Mother Tree of Desire)

Design: https://claude.ai/artifact/RBxMKENqoAWoNYXhSW4SyV. Code: `blasphemy_slate/beyonder_characteristics/patriarch/`.

Play it: `/sequence pathway @s Patriarch`, `/sequence set @s 8`. Sneak + G or H opens the wheel, the key alone repeats the pick.

## Built

| What | Where |
|---|---|
| Key 1, Scrooge (9): Toss a Coin, Table Scraps, That Is Mine, Pay Up, Tight Fist | `PatriarchScrooge` |
| Key 2, Hedonist (8): Captivating Look, Sweet Talk, Head Over Heels, Scents (list), Read the Pulse, Let Down | `PatriarchHedonist`, `Scent` |
| Craving (25 Wanting, 50 the pull, 100 Lost), giving in | `Craving`, `Desire` (Greed, Gluttony, Infatuation), `Bait` |
| "What was once yours" | `Debts` |
| Satisfaction (your own desire) and the passives of 9 and 8 | `OwnDesire`. Config `patriarchOwnDesire = false` turns Satisfaction off |

Not built yet: keys 3 to 7, the other desires, Beyonder mobs, the `/sequence` guide, its own sounds (vanilla sounds for now).

## Adding things

- **A desire:** a class in `Desire` and one line in `Desire.ALL`; its picture is the model `desire_<id>`.
- **A scent:** one line in `Scent.ALL`, an icon `scent_<id>` and a model `scent_<id>`. It appears in the list by itself.
- **A wheel ability:** its cast in the key's class, `.entry(...)` and `.description(...)` in `Patriarch`, an icon in `tools/model_gen/patriarch_icons.py`.

## Where the game differs from the design

- A mob gives in to Infatuation only once it is Lost and reaches you; a player by sneaking right beside you.
- Pay Up makes only mobs drop loot; a player takes the damage.
- Head Over Heels makes a mob wander only if the touch makes it Lost.
- A Lost player is silenced and cannot hit, and is pulled gently.

Tests: `./gradlew runGameTestServer '-PonlyTests=patriarch_*'`.
