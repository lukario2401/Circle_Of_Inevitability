# The Mist Sphere: the Gray Ledger, favours and debts (part 7)

Every deal the Mist Sphere makes leaves something behind. Pay a mob more than it asks and it owes you; pay it less and
it still may take the deal, but then you owe it. The Gray Ledger is where all of it is written down.

## The Gray Ledger

**Sneak + R with no enemy within 24 blocks** opens it (with an enemy near, sneak + R weaves the Vortex instead). Picking
the Mist Sphere in the sneak + R chooser of several Uniquenesses also opens it. Five sections, each line with the time
it has left and a thin bar of it:

| Section | What is listed | What you can do |
|---|---|---|
| Open contracts | every truce, hire and bribe you have going (part 2), with what you paid and its term | **End fairly**: click twice to end it now. No breach and no Gray: the deal simply ends |
| Favours owed to you | every mob that owes you, how many favours, how far away it is, when they fade | nothing: they come by themselves when you fall low |
| Debts you owe | every mob you owe, what share of its price, when it comes due | **Pay N Gray**: clear it with Gray from the bar |
| Guilty marks | everything within 64 blocks that is guilty toward you (part 4), its stacks and your bonus on it | nothing |
| Brokered conflicts | the fights you set up between two mobs (part 8) | nothing |

Tabs at the top show one section at a time (Tab and Shift + Tab step through them); the header shows the Gray bar and
when your favours answer again. Times count down on the screen and the ledger refreshes every 2 seconds.

## Favours owed to you

A deal paid over the mob's price leaves it owing you favours:

| Paid (share of its price) | Favours |
|---|---|
| under 125% | none |
| 125% | 1 |
| 175% | 2 |
| 225% and up | 3 (the most from one deal) |

A mob owes you 3 at most. Paying it again (a renewal) counts what you paid in all and adds only the favours you were not
already given. A favour fades 20 minutes after the mob last came to owe you, and is gone if the mob dies or you break a
deal with it (a cheat is owed nothing).

**When a blow takes you below 40% of your health**, every mob that owes you within 32 blocks (16 if the sphere is only
carried, not held) comes to help, nearest first, up to 5. Each helper spends one favour: a mob owing two comes once and
keeps one for next time. A helper fights at your side for 20 seconds, first whatever struck the blow, then whatever
attacks you next, and then it goes back to itself and leaves you alone for 15 seconds. Each favour repaid is a deal kept:
2 Gray. After a call no new call comes for 15 seconds. The thing that struck you never comes to help, even if it owes you.

## Debts you owe

A mob may take a deal worth only 60% to 100% of its price (part 2 decides, by chance). Then you owe it the rest, and
the debt comes due in 10 minutes. Ways to pay:

- **In items**: offer that mob something again (Under the Table). What you pay goes into the debt first; whatever is
  left renews the deal. A debt paid off in items is a deal kept: 3 Gray.
- **With Gray**, from the ledger: 40 Gray per whole price owed, 5 at least and 40 at most (a debt of a fifth of its
  price costs 8). No Gray back for it.

A debt left to come due costs you: 20 Hex on the Wheel of Fortune's bar, 10 Gray gone, and the mob (if it is within 48
blocks) comes after you for 15 seconds. Debts come due whether or not you still carry the sphere. A debt to a mob that
died is gone.

## For other parts and powers

```java
GrayLedger.open(player);                                   // ChaosMistKeys.Hooks.openLedger
GrayLedger.addSource(player -> lines);                     // add a section's lines (part 8's conflicts)
GrayLedger.onEndContract((player, key) -> ...);            // what "End fairly" does (LedgerLinks: Contracts.cancel)
GrayLedger.changed(player);                                // something listed changed: an open ledger is sent again
Favours.fromOverpay(player, mob, worth, price)  Favours.owe(player, mob, n)  Favours.callForHelp(player, attacker)
Favours.credit(player, mob, worth, price)  Favours.settle(player, mob, worth)  Favours.payWithGray(player, mob)
Favours.onDefault((player, debt) -> ...)
```

A part's ledger line is `GrayLedger.Line.of(section, key, title, detail, ticksLeft, totalTicks)` (`.endable()` for a
contract, `.payable(gray)` for a debt); `ticksLeft` -1 means no end. The key goes back to the part as it was given.

Every number is in `ChaosMistTuning`, part 7's section. Files: `Favours`, `GrayLedger`, `GrayLedgerPacket`,
`GrayLedgerActionPacket`, `LedgerLinks` (`item/artifacts/uniqueness/chaos_mist/`), `client/chaos_mist/GrayLedgerScreen`,
and the shared helpers `combat/HealthDrop` and `combat/HelpingHand` (docs/SPELL_KIT.md). Tests: `-PonlyTests=chaos_mist_ledger`.
