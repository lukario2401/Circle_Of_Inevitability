# Patriarch (Mother Tree of Desire)

Design: https://claude.ai/artifact/RBxMKENqoAWoNYXhSW4SyV. Code: `blasphemy_slate/beyonder_characteristics/patriarch/`.

Play it: `/sequence pathway @s Patriarch`, `/sequence set @s 8`. Sneak + G or H opens the wheel, the key alone repeats the pick.

## Built

| What | Where |
|---|---|
| Key 1, Scrooge (9): Toss a Coin, Table Scraps, That Is Mine, Pay Up, Tight Fist | `PatriarchScrooge` |
| Key 2, Hedonist (8): Captivating Look, Sweet Talk, Head Over Heels, Scents (list), Read the Pulse, Let Down | `PatriarchHedonist`, `Scent` |
| Key 3, Actor (7): Take a Role (list of 12), In Character, Spotlight, Imitate, Another's Shadow, Final Bow | `PatriarchActor`, `Role` |
| Key 4, Recipient (6): Adrenaline Rush, Never Enough, Well Done, Acclaim, Receive | `PatriarchRecipient` |
| Applause and Fulfilment desires; Satisfaction "Applause" and "Recognition" | `Desire`, `OwnDesire` |
| Craving (25 Wanting, 50 the pull, 100 Lost), giving in | `Craving`, `Desire` (Greed, Gluttony, Infatuation), `Bait` |
| "What was once yours" | `Debts` |
| Satisfaction (your own desire) and the passives of 9 and 8 | `OwnDesire`. Config `patriarchOwnDesire = false` turns Satisfaction off |

Not built yet: keys 5 to 7, the other desires, Beyonder mobs, the `/sequence` guide, its own sounds (vanilla sounds for now).

## Adding things

- **A desire:** a class in `Desire` and one line in `Desire.ALL`; its picture is the model `desire_<id>`.
- **A role:** one line in `Role.ALL`, its act in `PatriarchActor`, an icon `role_<id>` and optionally models `role_<id>_head` / `_body`.
- **A scent:** one line in `Scent.ALL`, an icon `scent_<id>` and a model `scent_<id>`. It appears in the list by itself.
- **A wheel ability:** its cast in the key's class, `.entry(...)` and `.description(...)` in `Patriarch`, an icon in `tools/model_gen/patriarch_icons.py`.

## Where the game differs from the design

- A mob gives in to Infatuation only once it is Lost and reaches you; a player by sneaking right beside you.
- Pay Up makes only mobs drop loot; a player takes the damage.
- Head Over Heels makes a mob wander only if the touch makes it Lost.
- A Lost player is silenced and cannot hit, and is pulled gently.
- Imitate performs the last ability you watched (it keeps study of 8; there is no list to choose from).
- Doctor is learned by healing 4 hurt creatures with thrown potions (or with abilities that teach it), not by counting 20 hearts.
- Soldier gives +20% damage but no steadier bow. Merchant does not change piglin barter. Someone Else copies the name, not the skin.
- Watching a creature teaches its role in 4 seconds (silverfish or endermite: 10).

Tests: `./gradlew runGameTestServer '-PonlyTests=patriarch_*'`.
