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
| Key 5, Fallen Tree Spirit (5, list): Host Tree, Vines, Drink Deep, Branch Arrow, Mirage, Dream Visit, Cue, Cue: When, Cue: Will Want, Will to Live | `HostTree`, `PatriarchSpirit`, `Cue` |
| Key 6, Tree Supplicant and Desire Priest (4 and 3, list): Pray to a Tree, The Mother Tree, Call Treants, Command Treants, Wooden Castle, Page of Light, Mythical Form, Pronounce the End, Strip Reason | `PatriarchPriest`, `PrayerTree`, `Treants`, `WoodenCastle` |
| Possession, Survival and Knowledge desires; how all eight end; the first two Mythical Forms | `Desire`, `PatriarchPriest` |
| Passives and own desires of 5 and 4 | `TreePassives`, `OwnDesire` |
| Applause and Fulfilment desires; Satisfaction "Applause" and "Recognition" | `Desire`, `OwnDesire` |
| Craving (25 Wanting, 50 the pull, 100 Lost), giving in | `Craving`, `Desire` (Greed, Gluttony, Infatuation), `Bait` |
| "What was once yours" | `Debts` |
| Satisfaction (your own desire) and the passives of 9 and 8 | `OwnDesire`. Config `patriarchOwnDesire = false` turns Satisfaction off |

Not built yet: key 7, Beyonder mobs, the `/sequence` guide, its own sounds (vanilla sounds for now).

## Adding things

- **A desire:** a class in `Desire` and one line in `Desire.ALL`; its picture is the model `desire_<id>`.
- **A role:** one line in `Role.ALL`, its act in `PatriarchActor`, an icon `role_<id>` and optionally models `role_<id>_head` / `_body`.
- **A tree:** one entry in `PrayerTree.ALL`, models `answer_<id>` and `treant_<id>` (`tools/model_gen/patriarch/treants.py`).
- **A Cue trigger or result:** one line in `Cue.WHEN` (and call `Cue.happened` where it happens) or `Cue.THEN`.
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

Keys 5 and 6:

- Host Tree: the face is cut in 5 seconds; leaves are shown falling, no blocks change. Fire beside the face for 10 seconds fells it.
- Dream Visit is paid when a dream is chosen. Cues are picked with two entries of their own and remembered.
- Mirage is shown to the enemy you look at, and to others near it who want the same.
- Pray to a Tree finds the tree itself; the Mother Tree has her own entry. She does not make you want anything yourself.
- Jungle treants do not reach further. Treant rocks hit at once. "Throw me" throws you from the nearest treant.
- The Wooden Castle's walls are only looks; its gate is what can be attacked, and it does not hold anybody in.
- Knowledge's end burns spirituality but does not turn the victim's own last ability on it.
- Among the passives, "Prayers" (hearing those who pray at a Ritual Table) is not built, nor is the warning a second before a killing blow.
- Your chosen one (Possession): sneak and use them with an empty hand.

Tests: `./gradlew runGameTestServer '-PonlyTests=patriarch_*'`.
