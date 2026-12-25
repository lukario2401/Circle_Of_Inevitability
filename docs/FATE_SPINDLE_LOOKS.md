# The Fate Spindle: looks and sounds

`item/artifacts/uniqueness/fate_spindle/FateSpindleFx` has one method for every moment of the spindle: the look and its sound together.
The part whose moment it is calls it once, on the server. Nothing in it hurts, moves or changes anyone, and a call with null, with a
creature of another world or on the client does nothing.

## What it looks like

- Moonlit silver, river blue, white linen and dark violin wood, as the Eternal Edict Pathway. What is done to an enemy is nearly black
  with a silver edge; red is only where something is cut. Each of the three women has a muted colour: the Gatherer river blue, the Weaver
  linen, the Judge ash rose.
- **The eye** is the spindle's own sign. It opens when the spindle is unsealed, over whoever aims at the bearer, over the one who hears a
  Word of Fate, in the hole in the sky; it shuts when an end comes.
- Where the Pathway has the moment already (a false death, a weave, three fates) its look is used (`EternalEdictLooks`), with something of the
  spindle's laid over it.
- The three women, the river, the words of an Edict and the Judge's blade in the hand stay as long as they last, so each game draws them
  itself: `SpindleLadies`, `SpindleRiver`, `SpindleEdictWords`, `SpindleBladeLook`. `FateSpindleFx` calls them and adds the sounds.

## Rules it keeps

- Frequent moments are a line and a few drops, at most so often for one creature and so many in one tick (`combat/Showing`). Lists are cut
  at 12. The largest moment is the Grand Symphony: 68 models and about 160 particles in 17 seconds, at most 17 models in one tick.
- Only the bearer sees and hears: another ability picked, a cast that fails, sensation, premonition, the lines of Fate Prying, the anchor's
  beat, the ledger of the Fate Debt, each second of its countdown, a torn heart, the sleepless night, the dark of the Blind Musician.
- The bearer has to see where they are going. What is wound round them they do not see themselves, what happens in their hand is small, and
  what stands over their head they get to see once more, far before them.
- Everything that goes on ends by itself, with `ended(player)`, at logout and when the server stops.

## Beats

What is seen meets its sound. The ticks are listed at the top of `tools/model_gen/fate_spindle/sounds.py`. Those that matter to the game:

| Moment | Ticks |
|---|---|
| `skyFalls` | lands when its warning is up (`ticks`) |
| `edictPunishes`, `bladeOfFate`, `judged` with an end | 8 (`blessingsCut` and `noHealing` called with the great blade wait for it) |
| `forkTaken`, `tangledDeathComes` | 10, 6 |
| `debtCollected` | 10 the hand has them, 40 it shuts |
| Grand Symphony | the movements follow `SpindleTuning.GRAND_MOVEMENTS`; each silences the one before. The crescendo rings out for 100 ticks, also when `grandEnds` is called at once |

## Looking at it

`/spindlefx <name>` (game masters; TAB lists every moment, `all` runs through them in about seven minutes, `clean_up` takes off what a broken
off one has left). Models and the pictures on the screen: `python3 tools/model_gen/fate_spindle/fx.py`. Sounds:
`tools/model_gen/fate_spindle/sounds.py`. Tests: `-PonlyTests=fate_spindle_fx`.

Without the game: `python3 tools/model_gen/fate_spindle/fx.py --sheet out.png` draws every model and some fifty moments in the world, and
`python3 tools/fx_stage/stage.py` plays all of them and says what each sends (see [SPELL_KIT.md](SPELL_KIT.md), "The stage").
