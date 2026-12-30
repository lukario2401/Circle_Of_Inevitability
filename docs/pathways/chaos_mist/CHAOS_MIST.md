# Chaos Mist

The Chaos Mist pathway (Lord of the Mysteries), named after its Sequence 0: Broker 9, Shadow Merchant 8, Prosecutor 7,
Ambitionist 6, Under the Table 5, Overseer 4, Vortex Weaver 3, Blasphemer 2, Truth 1, Chaos Mist 0. It wins by dealing:
find out what a creature wants and what it has done, then buy it, charge it, or decide what is true. Designed with luka
and approved on 2026-12-22, built in thirds.

| Built | What |
| --- | --- |
| Third 1 | Shade, Crimes, keys 1 to 3, goods, mob kit |
| Third 2 | keys 4 to 6, the Vortex screen, the first two shapes of the Mythical Form |
| Third 3 | key 7 (Truth and Chaos), the full Mythical Form, sounds, the last passives, trading mobs, the `/beyonder` guide |

## Controls

Every key is a wheel: sneak + key chooses, the key alone fires the last pick. No cooldowns; spirituality is the limit.
Damage grows 15% for each Sequence past the one an ability unlocks at (`ChaosMistPathway.growth`). What an entry does is its
`.description(...)` in `ChaosMistPathway.java`; its numbers are the constants at the top of its class.

| Key | Wheel | Class |
| --- | --- | --- |
| 1 | Brokering | `ChaosMistPathwayBrokering`, `ChaosMistPathwayContacts` |
| 2 | Shadows | `ChaosMistPathwayShadows`, `ChaosMistPathwayNightMarket` |
| 3 | Prosecution | `ChaosMistPathwayProsecution`, `ChaosMistPathwayPunishments` |
| 4 | Ambition | `ChaosMistPathwayAmbition`, `ChaosMistPathwayForm` (Mythical Form) |
| 5 | Under the Table | `ChaosMistPathwayTable`, `ChaosMistPathwaySealedTable` |
| 6 | Overseer and Vortex | `ChaosMistPathwayOverseer`, `ChaosMistPathwayVortex`, screen `client/chaos_mist/ChaosMistPathwayVortexScreen` |
| 7 | Truth and Chaos (8 entries, so it opens as a list) | `ChaosMistPathwayOpposites`, `ChaosMistPathwaySentences`, `ChaosMistPathwayFlaws`, `ChaosMistPathwayUncertain` |

When someone offers a player a deal, a small prompt opens at the side: **Y** accepts, **X** refuses (rebindable), and
8 seconds of silence is a no.

## How it works

- **Shade** (`status/Shade`): 0 to 100, how gray a creature is. Gray creatures are cheaper and easier to deal with;
  every deal makes its maker a little grayer.
- **Crimes** (`status/Crimes`): assault, theft, fraud, arson, desecration, murder, blasphemy. Real deeds only; each is
  punished once. A false accusation hurts the accuser and makes them a fraud.
- **Favours** (the Mist Sphere's `Favours`): earned by ending a fight, arranging one that is won, handing a creature what
  it wants (sneak + right-click), or overpaying a deal.
- **Bullets** (`ChaosMistPathwayBullets`, sold from Sequence 8, 3 at a time): the six kinds Jebus Lata carried in chapter 716 and the one that drinks life
  from 715. Anyone can throw one by hand or fire it from a revolver.

  | Bullet | Coins | Does |
  | --- | --- | --- |
  | Life-Drinking | 15 | 20% of the target's health (100 at most) is yours |
  | Implosion | 15 | Drags enemies within 7 blocks together, then 24 damage |
  | Poison | 12 | Poison III for 10 seconds |
  | Weakening | 12 | 12 seconds: 40% less damage done, 20% more taken |
  | Putrid | 15 | Worn armour loses 8% of its durability at once. 10 seconds of Decay: no healing, wither, 20% less maximum health |
  | Deprivation | 25 | One random power is gone for 15 minutes (a Beyonder's ability, or a creature's trick) |
  | Impregnating | 25 | 8 seconds: every second weaker, slower, 3% of its spirituality gone. Then 10% of its health (50 at most), and a creature's young serves the shooter for a minute (3 at once). An animal just has young. Not the undead, golems or spirits. Milk and cleansing end it |

- **Orders** (`ChaosMistPathwayContacts`): paid at once, and kept until the parcel is opened; logging out or dying loses nothing.
- **The shadow** (`ChaosMistPathwayShadows`): bodiless, so arrows and falls miss it, and it climbs whatever wall it is walked into.
  A spell or shot out of Concealment hits 1.5 times as hard and shows the caster.
- **Sentences** (`ChaosMistPathwayPunishments`): fall with the gavel, follow a player through a relog, and end with a server restart,
  the death of the mob that accused, or a cleansing by a higher Sequence than the judge's. The best item is lost at
  most once in 5 minutes.
- **Protection** (Overseer): inside the area nothing without Godhood can hurt you. The Mist Sphere's own protection is
  weaker and does not add up with it.
- **The Sealed Table** takes only as much of the stack as the answer costs; "Bring me something" and a bundle go
  whole. Food and everyday blocks count for little there (`ChaosMistPathwaySealedTable.laid`). Whoever leaves the room, dies or logs
  out before the answer comes gets the item back.
- **An offer** that comes to nothing stills the same creature once in 30 seconds. An ability that cannot be copied cannot be
  lent.
- **The Vortex**: one giver loses at most 4% of its health a second, however many lines drink from it.
- **The Uncertain Mist** is a deity of the Ritual Table (`ritual_deity/the_uncertain_mist.json`), so that from
  Sequence 3 the pathway can hear and answer prayers. One weaver answers each prayer, for 5 levels of whoever prayed.

## Truth and Chaos (key 7)

| Group | Abilities | Sequence |
| --- | --- | --- |
| Blasphemy | Deconstruct (one of 5 pairs of opposites stops being different, for everyone), Profane the Sacred | 2 |
| Truth | This Is the Truth ("A counts as B"), The Flaw in Everyone, Gray Verdict | 1 |
| Chaos | Nothing Is Certain, Chaos Mist, Settle the Mist | 0 |

Deconstruct, This Is the Truth and the Chaos Mist change the rules of a place, so they hold for the caster too.

- **Nothing Is Certain** asks about each thing once, whatever the coin says, and a question that comes too late costs nothing.
  A body that stands up again takes back what it dropped; if some of that is gone, it stands up without any of it. Your own
  death can be asked about for 10 seconds after you respawn, from anywhere.
- **The fog** of the Chaos Mist is mostly `combat/FogVeil` (the view closes in, more for enemies than for you), with a few
  soft banks (`fx/fog_bank`) and eddies on the ground.
- **A sentence** is told to whoever walks into it later, too. Its timer shows only while you stand where it is true.

## The full Mythical Form (key 4)

- **Sequence 2, the great fog:** 8 blocks wide for 60 seconds, slow flight, disorder around it, and corruption for whoever
  stares at it.
- **Sequence 0, the Chaos Mist itself:** 16 blocks wide, until you end it, with no price afterwards. Sneak twice to be up to
  16 blocks away.

The third person camera moves back so that it stays outside the fog.

## Passives of the highest Sequences

- **A Cut of Everything (2):** a tenth of every healing, blessing and trade within 24 blocks (`ChaosMistPathwayTable`).
- **The Gray Is the Truth (1):** neither good nor evil, so no bonus against evil counts (`Spells.addNeitherCheck`).
- **Uncertain Existence (0):** one hit in five never happened, and a death may not have happened (`ChaosMistPathwayUncertain`).

## Trading with Chaos Mist mobs

Right-click a calm Chaos Mist Beyonder mob: it offers three trades of the Night Market (`ChaosMistPathwayTrader`). They change every day, and
each is sold out for 10 minutes after it is bought.

## Adding things later

| To add | Where |
| --- | --- |
| Goods from Contacts | one line in `ChaosMistPathwayContacts.GOODS` |
| A Night Market trade | one line in `ChaosMistPathwayNightMarket.TRADES` |
| A punishment | one more `Punishment` in `ChaosMistPathwayPunishments.POOLS` |
| A demand or a request at a table | `ChaosMistPathwayTable.Demand`, `ChaosMistPathwaySealedTable` |
| A sentence of This Is the Truth | a `Subject` or a `Predicate` in `ChaosMistPathwaySentences`, and what it does there |
| A pair of opposites, a flaw | `ChaosMistPathwayOpposites.Pair`, `ChaosMistPathwayFlaws.Flaw` |
| A certain thing for Settle the Mist | one line in `ChaosMistPathwayUncertain.OUTCOMES` |
| A sound | one line in `ModSounds` and `sounds.json`, then `ChaosMistPathwayFx.play(sl, at, "name", volume, pitch)` |
| What a creature wants, how gray or guilty it is | `Wants.add`, `Shade.addRule`, `Crimes.addInnate` |

Models, pictures and icons come from `tools/model_gen/truth/generate.py`, sounds from `tools/model_gen/truth/sounds.py`.

Tests: `./gradlew runGameTestServer -PchaosMistPathwayTests`.
