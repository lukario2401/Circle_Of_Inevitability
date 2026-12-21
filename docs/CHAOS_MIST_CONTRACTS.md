# The Mist Sphere: Under the Table (contracts)

Part 2 of the Chaos Mist (the Mist Sphere). Every number below is in `ChaosMistTuning` (part 2 block) and can change in
the balance pass.

## Making a deal

Hold the sphere in one hand and what you offer in the other, look at a mob within 8 blocks and tap **R**. With the
sphere only in your inventory, the main hand is offered (half strength, a quarter of the Gray).

- **What it is worth** (`ItemWorth`): rarity, money (an emerald 6, a diamond 18), Beyonder ingredients most of all (a
  characteristic 10 x (10 - Sequence)^2: Sequence 9 is 10, Sequence 5 is 250, Sequence 0 is 1000), enchantments
  (4 per level, curses take 4 off), food, durability left, and prized things (a nether star 120, an elytra 100, a totem
  60). Sealed artifacts are never sold.
- **What it asks** (`Contracts.price`): 2, plus half its max health, plus 6 for a monster and 4 more if it is hunting
  you, plus 3 x (10 - Sequence)^2 for a Beyonder. Bosses (over 150 health, the vanilla bosses, Sequence 1 and 0) ask
  double. A zombie asks 18.
- **It takes only what it wants**: at most 4 x its price. The rest of your stack stays in your hand.

| Paid (x its price) | What happens | Term |
|---|---|---|
| under 0.6 | refused ("it scoffs") | |
| 0.6 to 1 | a chance it takes it as a short bribe (sure at 1) | shorter |
| 1 to 1.5 | **Bribe to leave**: it walks away from you for 6 s, then leaves you alone | 60 s, up to 150 s |
| 1.5 to 2.5 | **Truce**: it cannot target or hurt you | 120 s, up to 300 s |
| 2.5 and up | **Hire**: it fights for you (at most 3 hired at once; mobs without an attack and bosses make truces instead) | 90 s, up to 225 s |

- **Bosses mostly refuse**: only an offer of 3 x their price is looked at, and taken 15% of the time. A boss is never hired.
- **Renewals**: paying a mob you already have a deal with adds to its term (never past 10 minutes from now); paid up
  to the hire price, a truce or bribe becomes a hire.
- **Stubbornness**: each offer a mob refused from you in the last minute makes it 15% dearer (3 times at most).
- **Trust**: each deal you kept with a mob makes it 15% cheaper next time (3 times at most).
- **Gray**: 4 for a deal made, 8 for a deal kept to term (a hired mob that dies fighting for you counts as kept).
- Mobs you have a deal with are no enemies for sneak + R: the Vortex leaves them out, and the Ledger lists them.
  Ending one there ("End fairly") is a fair end: no breach and no Gray.

## Downside 1: deals bind you too

Hitting a mob you have a deal with (a swing, a shot, an ability) breaks the deal. The shadows of the deal take 30% of
your max health through armour, then Wither I for 8 s; the Gray bar loses 15; the mob turns on you for 15 s and will
not deal with you again for 10 minutes. Favours it owed you are gone (part 7).

## Downside 2: swindlers

One deal in five with a mob of your own Sequence is crooked (fewer the higher you stand, see the Sequence gap below;
only a mob above you gets away with it, any other is caught). Half of those take what you offered and give nothing; the other half make the deal with a
hidden cost: 20 Hex (the Wheel of Fortune's ill-luck bar). Either way the swindler is marked guilty toward you (part 4).

## The Sequence gap (round 2)

Luka, Dec 21: "higher the sequence difference better the terms i get and, less they can resist, and chance of
swindeling is also lower also if they try to swindle you and arent higher sequence they are punished".

The gap is how many Sequences you stand above the mob (`SequenceGap.of(player, mob)`): a Sequence 5 holder against a
plain zombie is +5, against a Sequence 3 Beyonder -2. A plain mob, or a holder with no Pathway, counts as Sequence 10.
The gap is worth `dealScale = 1 + 0.15 x gap`, kept between 0.4 and 2.5 (+5: x1.75; -4 or lower: x0.4).

| What | How the gap changes it | +5 (x1.75) | -3 (x0.55) |
|---|---|---|---|
| Its price | divided by dealScale | 57% | 182% |
| Haggling floor (refuses outright below it) | 60% / dealScale, kept within 25%..95% | 34% | 95% |
| Its odds to refuse a haggled offer | divided by dealScale | x0.57 | x1.8 |
| A boss | its least ratio divided, its odds to accept multiplied | | |
| Every term (truce, bribe, hire) | multiplied by dealScale (still at most 10 min) | x1.75 | x0.55 |
| A hire | Strength I at +3, II at +6, III at +9; Resistance I at +5 | Strength I, Resistance | nothing |
| Favours (a deal paid in full) | +1 per 3 Sequences above, 2 at most | +1 | none |
| Swindle chance | 20% / dealScale, 50% at most | 11% | 36% |

**A swindler that is not above you is caught.** When a deal rolls crooked and the mob is not a higher Sequence than you
(level or below), the swindle fails: you keep every item, it takes 25% of its max health (never killed by it, and it
is no breach), it is marked 2 stacks guilty, and it is bound to you for free: hired if it can fight and you have room,
else a truce, for the term its offer would have bought (at least the base term). It owes you a favour on top, and the
bar gets 4 Gray more than a plain deal. Only a mob of a higher Sequence than you can still swindle as before (take
everything, or a hidden Hex cost).

The deal's chat line and its Gray Ledger line say where you stand ("You stand 3 Sequences above it"). Numbers:
`DEAL_*` in ChaosMistTuning (round 2 part A). Tests: `-PonlyTests=chaos_mist_deal_gap`.

## For code

`Contracts` (offer, decide, price, isBound, with, spares, open, history, cancel, breach, listeners), `Contract` (the
record), `ContractStore` (both sides of the deal, saved), `ContractEvents` (terms, truces, breaches, deaths),
`ContractBreach` (the punishment), `UnderTheTable` (the R hook, messages and looks), `ItemWorth`, `LedgerLinks`
(favours, debts and ledger lines), the shared `SequenceGap` (`combat/`). `Contracts.Hooks.gap` and
`Contracts.offer(..., Standing)` let a test fix the gap; `Contracts.onCaught` hears a caught swindler. See
[SPELL_KIT.md](SPELL_KIT.md#contracts). Tests: `-PonlyTests=chaos_mist_contract`.
