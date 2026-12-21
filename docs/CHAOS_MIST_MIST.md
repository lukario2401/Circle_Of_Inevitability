# White Mist, Uncertainty and the crit fizzle (the Mist Sphere, part 5)

Three of the Mist Sphere's passives, none on a key: when a fight goes badly you come apart into white mist; once a
minute a terrible blow may turn out never to have happened; arrows at you sometimes go somewhere else. The price: your
own crits are uncertain too.

## Playing it

| | |
|---|---|
| White Mist | A blow that leaves you below 30% of your max health turns you into white mist for 3 s. Nothing hurts you (only the void and /kill), no knockback moves you, shots pass through you, no mob can target you and no ability can choose you; mobs that hunted you lose you. You drift through mobs and players (Speed II, no fall damage). Your swings do nothing while you are mist |
| Reforming | After the 3 s you reform within 12 blocks of where the mist began: where you are looking, if that spot is safe to land on; else the safe spot in that circle furthest from your foes; else where you are |
| A killing blow | If the mist is ready, a blow that would kill you finds only mist: the blow is undone and you turn to mist (the shared death save rules: never /kill, the void, a strike made to pierce wards or the sphere's own price) |
| How often | Once every 90 s with the sphere in either hand; carried, the sphere needs 180 s to gather the mist again |
| What does not set it off | Starving (the mist eats your hunger, downside 4) and the sphere's own damage (a broken contract is meant to hurt) |
| Uncertain blow | Once a minute, a blow that would take at least half your health (and at least 1 heart) becomes uncertain: half the time it never happened (no damage, no knockback). Otherwise it lands. The minute is spent either way. Carried: it never happened a quarter of the time |
| Uncertain arrows | An arrow (or trident) about to hit you takes a new path 30% of the time (15% carried): it passes through you and flies on at the same speed, half the time at another of your foes within 16 blocks (never back at its shooter), else off in a random direction away from you. A turned arrow never hits you afterwards |
| Inside the Vortex | The Vortex gives you the look of mist but not its shelter (its web decides what passes through). White Mist still works there: it shelters you for 3 s and the Vortex's mist carries on after |
| Downside 3: Uncertainty cuts both ways | 10% of your own critical hits fizzle to normal damage (held or carried alike) |

## Numbers (ChaosMistTuning, part 5 section)

| Field | Default | What |
|---|---|---|
| `WHITE_MIST_BELOW` | 0.30 | Below this share of max health a blow turns you to mist |
| `WHITE_MIST_SECONDS` | 3 | How long the mist lasts |
| `WHITE_MIST_REFORM_RADIUS` | 12 | Reform within this many blocks of where the mist began |
| `WHITE_MIST_COOLDOWN_SECONDS` | 90 | Held: once every this many seconds |
| `WHITE_MIST_DORMANT_COOLDOWN_SCALE` | 2 (default) | Carried: the wait is this many times longer (180 s) |
| `WHITE_MIST_CATCHES_LETHAL` | true (default) | A killing blow turns you to mist too when the mist is ready |
| `UNCERTAIN_EVERY_SECONDS` | 60 | One uncertain blow a minute |
| `UNCERTAIN_HIT_SHARE` | 0.5 | Big enough: half your health (with absorption) |
| `UNCERTAIN_MIN_DAMAGE` | 2 (default) | And at least 1 heart |
| `UNCERTAIN_NEVER_CHANCE` | 0.5 | It never happened, x `ChaosMist.power` (carried 0.25) |
| `UNCERTAIN_ARROW_CHANCE` | 0.30 (default) | An arrow takes a new path, x `ChaosMist.power` |
| `UNCERTAIN_ARROW_TO_FOE` | 0.5 (default) | The new path leads at another foe this often |
| `UNCERTAIN_ARROW_FOE_RANGE` | 16 (default) | ... a foe within this many blocks |
| `CRIT_FIZZLE_CHANCE` | 0.10 | Your crits that fizzle |
| `CRIT_MULTIPLIER` | 1.5 | Taken off a crit that fizzles (vanilla's crit) |

## For other parts (code)

| Class | What |
|---|---|
| `MistForm` | The mist itself, any power may use it: `enter`, `isMist` (both sides), `untouchable`, `has`, `source`, `blink`, `leave`, `end`, listeners. See SPELL_KIT.md, MistForm |
| `MistFormPacket` | Tells the clients who is mist (passing through bodies, part 9's look); sent by MistForm only |
| `WhiteMist` | The 30% trigger: `ready`, `turn`, `cooldownLeft`, `cooldownTicks`, `onTurn(listener)`, `SOURCE` |
| `WhiteMistBoon` | Its tooltip line, and the catch of a killing blow (`savesFromDeath`) |
| `Uncertainty` | The uncertain blow (`decide`, `ready`, `cooldownLeft`, `big`, `neverChance`) and arrows (`turnArrow`, `arrowChance`); `Hooks.shift` (a blow the coin let happen may still go elsewhere; unset, since Shifting Blame rolls on every hit by itself); `onOutcome(listener)` |
| `UncertaintyBoon` | Its tooltip line |
| `CritFizzle` | Downside 3 (a drawback for its tooltip line, its own events): `wouldCrit`, `suffers`, `fizzled`, `onFizzle(listener)` |

Wiring (ChaosMistWiring, part 5's section): the Vortex's `mistOn` / `mistOff` give the look-only mist
(`MistForm.VORTEX`), and the Hungry Mist's `inMist` reads White Mist only (the Vortex eats hunger on its own).
Part 9 can draw the mist from `MistForm.isMist` / `clientMist()` on the client and switch `MistForm.SERVER_PARTICLES` off.

Tests: `-PonlyTests=chaos_mist_mist` (ChaosMistMistGameTests, 26 tests).
