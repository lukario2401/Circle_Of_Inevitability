# Truth

The Chaos Mist pathway (Lord of the Mysteries), named after its Sequence 1: Broker 9, Shadow Merchant 8, Prosecutor 7,
Ambitionist 6, Under the Table 5, Overseer 4, Vortex Weaver 3, Blasphemer 2, Truth 1, Chaos Mist 0. It wins by dealing:
find out what a creature wants and what it has done, then buy it, charge it, or decide what is true. Designed with luka
and approved on 2026-12-22, built in thirds.

| Built | What |
| --- | --- |
| Third 1 | Shade, Crimes, keys 1 to 3, goods, mob kit |
| Third 2 | keys 4 to 6, the Vortex screen, the first two shapes of the Mythical Form |
| Third 3 (next) | key 7 (Truth and Chaos), the full Mythical Form, sounds, the `/sequence` guide |

## Controls

Every key is a wheel: sneak + key chooses, the key alone fires the last pick. No cooldowns; spirituality is the limit.
Damage grows 15% for each Sequence past the one an ability unlocks at (`Truth.growth`). What an entry does is its
`.description(...)` in `Truth.java`; its numbers are the constants at the top of its class.

| Key | Wheel | Class |
| --- | --- | --- |
| 1 | Brokering | `TruthBrokering`, `TruthContacts` |
| 2 | Shadows | `TruthShadows`, `TruthNightMarket` |
| 3 | Prosecution | `TruthProsecution`, `TruthPunishments` |
| 4 | Ambition | `TruthAmbition`, `TruthForm` (Mythical Form) |
| 5 | Under the Table | `TruthTable`, `TruthSealedTable` |
| 6 | Overseer and Vortex | `TruthOverseer`, `TruthVortex`, screen `client/truth/TruthVortexScreen` |

When someone offers a player a deal, a small prompt opens at the side: **Y** accepts, **X** refuses (rebindable), and
8 seconds of silence is a no.

## How it works

- **Shade** (`status/Shade`): 0 to 100, how gray a creature is. Gray creatures are cheaper and easier to deal with;
  every deal makes its maker a little grayer.
- **Crimes** (`status/Crimes`): assault, theft, fraud, arson, desecration, murder, blasphemy. Real deeds only; each is
  punished once. A false accusation hurts the accuser and makes them a fraud.
- **Favours** (the Mist Sphere's `Favours`): earned by ending a fight, arranging one that is won, handing a creature what
  it wants (sneak + right-click), or overpaying a deal.
- **Protection** (Overseer): inside the area nothing without Godhood can hurt you. The Mist Sphere's own protection is
  weaker and does not add up with it.
- **The Uncertain Mist** is a deity of the Ritual Table (`ritual_deity/the_uncertain_mist.json`), so that from
  Sequence 3 the pathway can hear and answer prayers.

## Adding things later

| To add | Where |
| --- | --- |
| Goods from Contacts | one line in `TruthContacts.GOODS` |
| A Night Market trade | one line in `TruthNightMarket.TRADES` |
| A punishment | one more `Punishment` in `TruthPunishments.POOLS` |
| A demand or a request at a table | `TruthTable.Demand`, `TruthSealedTable` |
| What a creature wants, how gray or guilty it is | `Wants.add`, `Shade.addRule`, `Crimes.addInnate` |

Models, pictures and icons come from `tools/model_gen/truth/generate.py`.

Tests: `./gradlew runGameTestServer -PtruthTests`.
