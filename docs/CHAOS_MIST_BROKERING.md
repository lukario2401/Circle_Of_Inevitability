# Brokering conflicts (the Mist Sphere, part 8)

The Broker's trade: strike a "deal" between two creatures that have nothing to do with each other, and they fight it
out, each going after the other and nobody else. You pay for the deal up front in Gray, unless both of them are
already guilty toward you, and the deal pays Gray back when it is kept.

## Playing it

| | |
|---|---|
| Key | Double-tap R looking at mob A (it glows and listens), then double-tap R on mob B within 5 s. Double-tap R on nothing while A listens withdraws the offer |
| Who can be picked | Any mob within 24 blocks under the crosshair. Never a player, never your own side (pets, marionettes, summons, team mates), never a marionette, never a mob already in a deal or feud. The two must be within 32 blocks of each other |
| Cost | 15 Gray, paid when the deal is struck. Free when both are guilty toward you (Accusation, part 4). With a boss in it (the dragon, the wither, the warden, an elder guardian, or more than 150 max health) it costs twice as much |
| How long | 20 s with the sphere in either hand; 10 s when it is only carried. With a boss in it, half that |
| The fight | Each is set on the other (Taunt) and refuses every other target while it lasts. A mob that cannot fight by itself (a cow, a villager) walks over and hits (2 damage a second) |
| At most | 3 deals at once |
| Gray back | Kept to the end: +6. One kills the other: +10, and the winner is marked guilty toward you (1 stack), so your next deal with it can be free. They drift more than 32 blocks apart: +3. All times the sphere's fill rate (a quarter when carried) |
| Void, unpaid | You hit either of them yourself (meddling); either is removed or taken over by something else; you put the sphere away, die, log out, change dimension, or walk more than 48 blocks from both. Gray already paid is never given back |
| The Ledger | Sneak + R with no enemy near shows "Brokered conflicts": the mob listening for a partner, then each deal (A vs B), what it cost, what it pays and its time left |

## Numbers (ChaosMistTuning, part 8 section)

| Field | Default | What |
|---|---|---|
| `BROKER_RANGE` | 24 | How far double-tap R reaches (part 1's section) |
| `BROKER_PICK_SECONDS` | 5 | Time to pick B after A |
| `BROKER_SECONDS` | 20 | How long the fight lasts in hand (carried: x `CARRIED_POWER`, 0.5) |
| `BROKER_COST` | 15 | Gray per deal unless both are guilty |
| `BROKER_BOSS_COST_TIMES` | 2 | Cost multiplier with a boss in the deal |
| `BROKER_BOSS_TIME_SHARE` | 0.5 | Time share with a boss in the deal |
| `BROKER_MAX_ACTIVE` | 3 | Deals one holder can run at once |
| `BROKER_APART` | 32 | Furthest the two may be to be brokered; further apart, the deal lapses |
| `BROKER_LEASH` | 48 | A holder further than this from both parties lets the deal fall apart |
| `GRAY_PER_BROKERED` | 6 | Gray for a deal kept to its end (part 1's section; x rate) |
| `BROKER_GRAY_KILL` | 4 | Extra Gray when it ends in a death (x rate) |
| `BROKER_GRAY_APART` | 3 | Gray when the two drift apart (x rate) |
| `BROKER_KILLER_GUILT` | 1 | Guilt stacks laid on the winner, toward you (0: none) |
| `Feud.STRIKE_DAMAGE` / `STRIKE_EVERY` | 2 / 20 ticks | How hard and how often a mob that cannot fight hits (shared helper) |

## Code map

| | |
|---|---|
| `chaos_mist/BrokeredConflicts` | Picks, the price, striking the deal, ends and payouts, meddling and leash, the Ledger lines, listeners `onPick` / `onStart` / `onEnd` / `onFail`, `active(player)`, `of(entity)`, `pending(player)`, `cancel(player, id)` |
| `chaos_mist/BrokerFx` | Plain particles and sounds for a pick, a deal, its end and a refusal (part 9 draws the lasting looks) |
| `chaos_mist/BrokeredConflictsPacket`, `client/chaos_mist/ClientBrokeredConflicts` | What the holder's client knows: the mob listening, each deal's two entity ids and time (for part 9's lines) |
| `status/Feud` | The shared helper: two mobs set on each other for a while, told how it ended (docs/SPELL_KIT.md, "Feud") |
| `chaos_mist/BrokeredConflictsGameTests` | `chaos_mist_broker_*` game tests: `-PonlyTests=chaos_mist_broker` |

Wiring (ChaosMistWiring, part 8): `ChaosMistKeys.Hooks.broker = BrokeredConflicts::onDoubleTap`,
`Hooks.brokerNothing = BrokeredConflicts::withdraw`, `GrayLedger.addSource(BrokeredConflicts::ledgerLines)`.

Deals live in memory: a server restart ends them without pay (the two taunts run out on their own).
