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
your max health through armour, then Wither II for 8 s; the Gray bar loses 15; the mob turns on you for 15 s and will
not deal with you again for 10 minutes. Favours it owed you are gone (part 7).

## Downside 2: swindlers

One deal in five is crooked. Half of those take what you offered and give nothing; the other half make the deal with a
hidden cost: 20 Hex (the Wheel of Fortune's ill-luck bar). Either way the swindler is marked guilty toward you (part 4).

## For code

`Contracts` (offer, decide, price, isBound, with, spares, open, history, cancel, breach, listeners), `Contract` (the
record), `ContractStore` (both sides of the deal, saved), `ContractEvents` (terms, truces, breaches, deaths),
`ContractBreach` (the punishment), `UnderTheTable` (the R hook, messages and looks), `ItemWorth`. See
[SPELL_KIT.md](SPELL_KIT.md#contracts). Tests: `-PonlyTests=chaos_mist_contract`.
