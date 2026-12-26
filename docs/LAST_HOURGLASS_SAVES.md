# Saved by the glass: Sand Selves and One Virus (The Last Hourglass, part 6)

## Playing it

| | |
|---|---|
| One Virus (sealed too) | A killing blow makes you stand up out of the nearest creature within 64 blocks that is sick with your sand, in its place, at half health, with every harmful effect off and 2 s of Resistance V, and no attack lands on you for 1 s. The creature dies of it; a boss or a player loses 20% of its health instead, and that never kills a boss. Carried and not held: a quarter of your health. Once every 5 minutes. The wait isn't shown, and dying, relogging or another hourglass doesn't shorten it |
| Sand Selves (unsealed, in hand) | Every 10 new infections shape a second you out of sand, 3 at most. Each has 40% of your max health, half of your attack damage and your armour, fights what you fight, and whoever it hits catches your sand. Those infections count too, but the same creature counts again only after a minute. While 3 stand, only one more is stored |
| A Self dies for you | A killing blow takes the nearest Self instead of you: you keep the health you had before the blow and stay where you are, and no attack lands on you for 1 s. Out of the void you come up where it is safe. Always tried before One Virus |
| They crumble | When you seal the glass, die, log out or change dimension; when it has been out of your hands for 5 s; at once when it is no longer on you |
| Nothing saves you from | `/kill`, a blow made to pierce wards, the hourglass's own prices, and anybody's One Way (The Arrow too). A Decree against Stand-ins stops the Selves, one against Resurrection stops One Virus. One Virus refuses, and costs nothing, when nobody is sick or there is nowhere safe to stand |

## Which save is spent

One killing blow spends one save: a cancelled death reaches nobody further down. A Totem of Undying is asked by the game
before all of these.

| Priority | Who |
|---|---|
| HIGHEST | Death Wards, Fate's revival, Error's avatar, Eternal Edict's river |
| HIGH | the other Uniquenesses (in the order they are registered, each one's boons in their own order), the Door's Last Exit, a Creed, Eternal Edict's prepared death, Sun's White Angel, Left Hand Of Decay's double |
| **HIGH - 32** | **The Last Hourglass: a Sand Self, else One Virus** (`SavedByTheGlass`) |
| HIGH - 48 | The Fate Spindle: The Fork, else Prepared Death, else Eternal Life (`SpindleSaves`, [FATE_SPINDLE_SAVES.md](FATE_SPINDLE_SAVES.md)) |
| NORMAL | Eternal Edict's Eternal Life, Eternal Aeon's Circles |
| LOW | the Pathways: **Second Law's Embodiment, Avatar, Reservoir, Virus Incarnation, in that order**, Tail Devourer, Chaos Primogenitor (a second heart, a child, the egg, in that order), Everlasting, Chaos Mist; the miracle of a deity |
| LOW - 32 | `LastHourglass.onEnd(..., DEATH)`: now they are really dead |

Listeners of the same priority have no order among themselves, which is why the glass has one of its own and doesn't save
through a `UniquenessBoon`.

## Numbers (HourglassTuning, part 6 section)

| Field | Default | What |
|---|---|---|
| `ONE_VIRUS_EVERY_SECONDS` | 300 | The wait |
| `ONE_VIRUS_RANGE` | 64 | How near the sick creature must be |
| `ONE_VIRUS_HEALTH` | 0.5 | Share of max health, x `LastHourglass.power` |
| `SELF_EVERY_INFECTIONS`, `SELVES_MOST` | 10, 3 | One for so many, at most so many |
| `SELF_SAME_AGAIN_SECONDS` | 60 (default) | Before the same creature counts again |
| `SELF_HEALTH`, `SELF_DAMAGE` | 0.4, 0.5 (default) | Of yours |
| `SELF_STRAYS` | 40 (default) | Further away than this it steps up beside you |
| `SELVES_AWAY_SECONDS` | 5 (default) | Out of your hands for so long: they crumble |

The 20% of a boss is the Pathway's own (`SecondLawBodies.GREAT_LOSES`).

## For other parts (code)

```java
SavedByTheGlass.onSaved((player, by) -> ...)       // by: SAND_SELF or ONE_VIRUS; once for each save, when they stand again
SandSelves.count(player)   SandSelves.of(player)   SandSelves.isSelf(entity)
SandSelves.takeBlow(player, source)                // true: one died in their place (the listeners are told)
SandSelves.look((self, holder) -> ...)             // what a Self looks like; unset: combat/Likeness.wear. False: it does not come
OneVirus.ready(player)
SecondLaw.standUpOutOf(player, carrier, at)        // the Pathway's stepping out, for anyone; at null: they stay where they are
```

- **Looks.** A Self's own body is an invisible piglin brute that everyone sees as its holder (`Likeness.faceOf(self)`).
  `HourglassFx.selfRises` comes right after `look`; `selfTakesBlow` or `selfCrumbles` right before it is gone; `oneVirus`
  once the holder is alive again, before they are moved.
- **Prices.** Neither save heals through the heal event, so a price that refuses healing leaves them alone. Do not hold the
  holder with a `OneWay` rule for it: One Way also refuses and undoes every return from death, these two included.
- **Selves are friends** to `Spells.isFriend`, `HourglassFoes` and `LivingSand` as their holder's marionettes. Their death
  fires no `LivingDeathEvent`: no drops, no experience, nobody's kill.

Tests: `HourglassSavesGameTests`, `-PonlyTests=last_hourglass`.
