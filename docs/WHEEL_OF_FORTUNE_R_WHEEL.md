# The Wheel of Fortune: the R wheel

The die's controls (part 9 of the Wheel of Fortune, luka 2026-12-19). The die itself, its bars and its rolls are in
docs/SEALED_ARTIFACTS.md and docs/SPELL_KIT.md ("Fortune bars"). Every number below lives in
`WheelOfFortuneTuning`, section "The R wheel", and can be changed there.

## Keys

| Key | What it does |
|---|---|
| R | Opens the wheel, aimed at the creature you look at as you press it. R reaches the die from anywhere on you. |
| Sneak + R | The same wheel. With more than one Uniqueness on you, sneak + R first asks which one R uses; picking the die opens its wheel. |

Opening the wheel spends nothing and starts no wait. A plain right-click with the die does nothing.

## The three choices

Click a choice or press 1, 2 or 3. Esc on a page goes back to the wheel; Esc on the wheel closes it.

1. **Give away.** Pick a bar (1 to 4: Luck, Hex, Fortune, Misfortune) and how much (- and + move Luck and Hex by `GIVE_STEP`,
   10, and Fortune and Misfortune by `GIVE_STEP_LEVELS`, 1 level; Half; All; or the mouse wheel), then Give (or Enter). It goes to the creature you aimed at, up to
   `GIVE_RANGE` (16) blocks away, or the creature nearest the crosshair within `AIM_CONE_DEGREES` (20 degrees).
   Enemies are meant to get your Hex and Misfortune, allies your Luck and Fortune; any bar can go to anyone, and the
   screen warns you when a bar helps an enemy or hurts an ally. The target's Luck resistance can cut what arrives;
   you lose only what arrived. **Gambler's debt (downside 3):** you take Hex equal to `DEBT_SHARE` (10%) of whatever
   you gave, Hex included. The wheel stays open so you can give more.
2. **Cash in.**
   - **Fortune:** spend at least `CASH_IN_MIN_FORTUNE` (2.5) for a fortuitous encounter now. Its strength
     rises from `CASH_IN_STRENGTH` (0.4) at 2.5 Fortune to `CASH_IN_TOP_STRENGTH` (0.75) at 10 (one old full bar) and
     keeps growing past it. If no encounter fits where you stand, you keep your Fortune.
   - **Misfortune:** drop at least `DROP_MIN_MISFORTUNE` (2.5) onto the creature you aimed at, as one of the
     disasters (`FortuneDisasters.trigger`), at strength dropped / 10 x `DROP_STRENGTH` (1): 10 is the old full
     disaster (level 10), 100 a level 100 one with the new mishaps. If it slides off (the target is immune, or a
     player in creative), you keep your Misfortune.
   - Your own Fortune and Misfortune never go off on you while you carry the die; these and Give away are how you use them.
   - Both are at half strength while the die is dormant (carried, not held).
   - **Luck / Hex** (button at the bottom): turn Luck into Fortune and Hex into Misfortune, `EXCHANGE_RATE` (20) for 1,
     never past the room left in the bar (`WheelOfFortuneWheel.exchange`).
3. **Cast.** Rolls the die now (the same roll as its own every 10 s, at your rate), then waits
   `CAST_COOLDOWN_SECONDS` (30). The tile shows how long is left. No wait while the die is in Frenzy.
4. **Frenzy.** Switches the die's Frenzy on or off (key 4; the wheel stays open). In Frenzy the die rolls itself 5x as
   fast and Cast has no wait; Hex creeps in 5x as fast too.

## Code

| Piece | Where |
|---|---|
| Server: aiming, every choice and its checks, the numbers | `item/artifacts/uniqueness/wheel_of_fortune/WheelOfFortuneWheel` |
| Looks and sounds (a thread of motes to whoever gets a bar, a chime on cashing in) | `WheelOfFortuneWheelFx` |
| Server -> client: open or refresh the wheel (aimed creature, Cast wait, the numbers) | `WheelOfFortuneOpenPacket` |
| Client -> server: a choice | `WheelOfFortuneActionPacket` |
| The screen (bars live from `ClientFortuneBars`) | `client/wheel_of_fortune/WheelOfFortuneScreen` |
| R | `WheelOfFortune.Hooks.pressR`, set in `WheelOfFortuneWiring` (part 9 section) |
| Sneak + R | `.picker(WheelOfFortuneWheel::openFromPicker)` in `WheelOfFortune.UNIQUENESS` |
| Tests | `WheelOfFortuneWheelGameTests`, `wheel_of_fortune_wheel_*` (`-PonlyTests=wheel_of_fortune`) |

The screen only shows and asks. `WheelOfFortuneWheel.act` checks every choice again on the server (the die on you,
the target alive, in reach and pickable, the amounts), so a screen can never do more than the server allows.
