# Patriarch (Mother Tree of Desire)

Design: https://claude.ai/artifact/RBxMKENqoAWoNYXhSW4SyV. Code: `blasphemy_slate/beyonder_characteristics/patriarch/`.

Play it: `/beyonder pathway @s Patriarch`, `/beyonder sequence @s 8`. Sneak + G or H opens the wheel, the key alone repeats the pick.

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
| Key 7, Love (2): Arrow of the True Heart and the shelf of hearts, Make a Match (13 matches), Love Me | `PatriarchCupid`, `Match` |
| Key 7, Envy and Reason (1): Envy, What You Have, Envious Things (7), Heartless, Dominate | `PatriarchLeviathan`, `EnviousThing` |
| Key 7, Blathering (0): Father of All, The Blather, Illusory Pursuit, Let It Spread; Another Patriarch | `PatriarchFather` |
| The last three Mythical Forms | `PatriarchForms` |
| Passives of 3 to 0 (Prayers, the warning before a killing blow and the rest) | `PatriarchHighestEvents` |
| Beyonder mobs, one signature move for each Sequence; Host Tree sapling from Sequence 5 | `PatriarchMobs` |
| `/beyonder` guide | `PatriarchGuide` |
| Own sounds | `ModSounds.PATRIARCH`, `tools/model_gen/patriarch_sounds` |

Everything in the design is built except its ideas-only items. None of it has been play-tested.

## Adding things

- **A desire:** a class in `Desire` and one line in `Desire.ALL`; its picture is the model `desire_<id>`.
- **A role:** one line in `Role.ALL`, its act in `PatriarchActor`, an icon `role_<id>` and optionally models `role_<id>_head` / `_body`.
- **A tree:** one entry in `PrayerTree.ALL`, models `answer_<id>` and `treant_<id>` (`tools/model_gen/patriarch/treants.py`).
- **A Cue trigger or result:** one line in `Cue.WHEN` (and call `Cue.happened` where it happens) or `Cue.THEN`.
- **A scent:** one line in `Scent.ALL`, an icon `scent_<id>` and a model `scent_<id>`. It appears in the list by itself.
- **A match:** one entry in `Match.ALL`, an icon `match_<id>`. It appears in the list and the guide by itself.
- **An envious thing:** one entry in `EnviousThing.ALL`, an icon `envy_<id>`.
- **A sound:** a function in `tools/model_gen/patriarch_sounds/sounds.py` and its name in `ModSounds.PATRIARCH`.
- **A wheel ability:** its cast in the key's class, `.entry(...)` and `.description(...)` in `Patriarch`, an icon in `tools/model_gen/patriarch_icons.py`.

## Where the game differs from the design

- A mob gives in to Infatuation only once it is Lost and reaches you; a player by sneaking right beside you.
- Pay Up makes only mobs drop loot; a player takes the damage.
- Head Over Heels makes a mob wander only if the touch makes it Lost.
- A Lost player is silenced and cannot hit, and is pulled gently.
- Someone Else copies the name, not the skin. "The Book" is its own entry, so key 3 is a list.
- Watching a creature teaches its role in 4 seconds (silverfish or endermite: 10).
- A player without a heart gets nausea and darkness, not blurred names and faces.
- "Night envies day" does not change the sky. The two death matches are one.
- Luck is a 25% chance to miss or to strike half again.
- "Nobody can take over your mind" means nobody can make a Leviathan want anything.
- A restless Domination means those who serve you hear every other order.
- Mobs that act (Sequence 7) look like a villager or a cow; their other abilities are the short filled-in mob versions.
- Another pathway's answers to this one (such as Eternal Aeon swallowing Cravings) are not built.
- Your chosen one (Possession): sneak and use them with an empty hand.

Tests: `./gradlew runGameTestServer '-PonlyTests=patriarch_*'`.
