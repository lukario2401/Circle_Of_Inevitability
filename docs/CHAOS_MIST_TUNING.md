# The Mist Sphere (Chaos Mist): every number

Every number of the Mist Sphere is in one class,
`item/artifacts/uniqueness/chaos_mist/ChaosMistTuning.java`. Change a number there: every part reads the fields live
(none copies one into a final field), so a change takes effect at once, also while the game runs. This page lists them
all, what each does and which part of the sphere reads it. The rules themselves are in `docs/SEALED_ARTIFACTS.md` (the
sphere) and the part pages: `docs/CHAOS_MIST_CONTRACTS.md` (deals, Breach, Swindlers), `docs/CHAOS_MIST_MIST.md`
(White Mist, Uncertainty, crit fizzle), `docs/CHAOS_MIST_VORTEX.md` (the Vortex) and `docs/CHAOS_MIST_LEDGER.md`
(the Gray Ledger, favours and debts).

Numbers marked "(default)" in the class were chosen without asking Luka; he can change any of them.

Run the tests with `-PonlyTests=chaos_mist*`. Most tests read the numbers from the tuning class, so they keep passing
after a change. `ChaosMistAcrossGameTests.chaos_mist_across_tuning_sane` checks that the numbers still fit each other
(the Vortex fits in the bar, keeping a deal pays more than making it, one Vortex never empties a full stomach, ...):
if it fails after a change, the change broke the balance below, not the code.

## How fast it fills (the balance)

The Gray bar (0 to 100) is the sphere's meter, and the Vortex takes all of it. What fills it, held (a quarter carried):

| Source | Gray | |
|---|---|---|
| A deal made (Under the Table) | 4 | `GRAY_PER_DEAL` |
| The same deal kept to its term | 8 more | `GRAY_PER_DEAL_KEPT` |
| An Accusation that lands (a guilt stack gained) | 2 a stack, up to 3 stacks a foe | `GRAY_PER_ACCUSATION` |
| A guilty Beyonder's power turned on itself | 4 | `GRAY_PER_BACKFIRE` |
| A hit shifted onto the most guilty | 3 | `GRAY_PER_SHIFT` |
| A conflict brokered | 6 | `GRAY_PER_BROKERED` |
| A favour repaid / a debt paid in items | 2 / 3 | `GRAY_PER_FAVOUR_REPAID`, `GRAY_PER_DEBT_PAID` |

So, held:

| | Held | Carried (a quarter) |
|---|---|---|
| Kept deals to a full bar (the Vortex) | 9 (4 + 8 each) | 34 |
| A fight with five foes that each hit you three times | about 30 Gray | about 8 |
| Idle, a full bar drains to empty in | about 50 minutes (1 every 30 s after 30 s idle) | the same (the drain ignores where the sphere is) |

A busy holder (two or three deals running and a fight or two) weaves the Vortex every five to ten minutes; a holder who
only fights needs three or four fights. Carried, the bar fills four times slower and the powers work at half strength,
so the Vortex is a held sphere's power. Breaking a deal costs 15 Gray, more than keeping it would have paid, and paid
brokering (15 Gray) costs more than it gives back (6): brokering pays only between two guilty mobs, where it is free.

## Held or carried (the dormant rules)

Held in either hand the sphere acts in full (`AWAKE_POWER` 1, `AWAKE_RATE` 1); anywhere else on you it is dormant:
effects at `CARRIED_POWER` (0.5) and the Gray bar at `CARRIED_RATE` (0.25). Not on you at all, both are 0. Every part
follows this, and `ChaosMistDormantGameTests` checks it through each part's own code:

- Gray gains (deals, kept deals, Accusations, backfires, shifts, brokering, favours, debts): times the rate.
- Guilt's damage bonus, backfire and Shifting Blame chances, Uncertainty's coin and arrows: times the power.
- The Vortex: half as long and half its bonus carried. White Mist: a wait `WHITE_MIST_DORMANT_COOLDOWN_SCALE` (2) times
  longer carried. Favours: called from half as far (`FAVOUR_CALL_RADIUS_DORMANT`).
- Downside 4 (the Hungry Mist): at the power, half carried.
- Not scaled: a Breach (downside 1) and a swindle (downside 2) cost the same however the sphere is carried (they come
  from what you did, not from the sphere's strength), and crit fizzle (downside 3) is 10% held or carried.

## The balance pass (part 10, 2026-12-21)

What the balance pass changed from the parts' first numbers, and why:

| Number | Was | Now | Why |
|---|---|---|---|
| `BREACH_WITHER_AMPLIFIER` | 1 (Wither II) | 0 (Wither I) | With the 30% hit, Wither II took 14 of 20 health and left a full-health holder on 3 hearts. Now a breach costs about half your health (6 at once, 4 over 8 s): it still hurts badly, as the plan asks, without being near death. |
| `VORTEX_BLINK_FOOD` | 1 | 0.5 | Blinks can come every 0.5 s, so a point each emptied the food bar in ten seconds of blinking on top of the web's own price. Half a point keeps blinking costly without making the Vortex a trap. |
| `PROTECTION_BOUNCE_PER_GUILT` | 0.1 | 0.05 | Every foe that hits you turns guilty (Accusation), so after its third blow a zombie bounced 80% and you took only a fifth, while your hits on it did 75% more: ordinary mobs could hardly hurt you. |
| `PROTECTION_BOUNCE_MAX` | 0.8 | 0.6 | With the change above, a guilty ordinary foe bounces at most 60% (the plan's half plus a little), so you always take at least 40% of its blow. |

Everything else was checked against the plan (/mnt/project-files/chaos-mist/CONTRACT.md) and left as the parts chose it.

## Every number, by part

### Part 1: the sphere, awake or dormant, the Gray bar, the keys

| Number | Value | What it does |
|---|---|---|
| `AWAKE_POWER`, `CARRIED_POWER` | 1, 0.5 | Effects at full strength in either hand, half anywhere else on you. |
| `AWAKE_RATE`, `CARRIED_RATE` | 1, 0.25 | The Gray bar fills at full speed in either hand, a quarter anywhere else on you. |
| `GRAY_MAX` | 100 | The Gray bar's top. |
| `GRAY_IDLE_AFTER_SECONDS` | 30 | After this many seconds with no Gray gained, the bar starts to drain (default). |
| `GRAY_DRAIN_EVERY_SECONDS` | 30 | Then it loses 1 Gray every this many seconds (default: 1 per 30 s). |
| `GRAY_DRAIN_AMOUNT` | 1 | How much one drain step takes. |
| `GRAY_PER_DEAL`, `GRAY_PER_DEAL_KEPT`, `GRAY_PER_BROKERED` | 4, 8, 6 | Gray for what fills it (the parts call GrayBar.add with these; scaled by the rate). An Accusation's Gray is part 4's GRAY_PER_ACCUSATION below. |
| `VORTEX_SNEAK_RANGE` | 24 | Sneak + R weaves the Vortex if an enemy is within this many blocks, else opens the Ledger. |
| `UNDER_THE_TABLE_RANGE` | 8 | R (Under the Table) reaches the mob you look at this far away (default). |
| `BROKER_RANGE` | 24 | Double-tap R (brokering) reaches the mob you look at this far away (default). |
| `DOUBLE_TAP_TICKS` | 8 | Two taps of R within this many ticks are a double tap (KeyTaps.WINDOW is 8, 0.4 s). |

### Part 2: contracts, Under the Table, ItemWorth, Breach (downside 1), Swindlers (downside 2)


**ItemWorth: what one item is worth**

| Number | Value | What it does |
|---|---|---|
| `WORTH_COMMON`, `WORTH_UNCOMMON`, `WORTH_RARE`, `WORTH_EPIC` | 0.5, 3, 10, 25 | By rarity (common, uncommon, rare, epic). |
| `WORTH_PER_COIN` | 6 | Per coin of money (Valuables: an emerald or a gold ingot is 1 coin, a diamond 3): an emerald is worth 6. |
| `WORTH_PER_CHARACTERISTIC_STEP` | 10 | A Beyonder characteristic: this x (10 - Sequence)^2 (Sequence 9: 10, Sequence 5: 250, Sequence 0: 1000). |
| `WORTH_BLOOD_VIAL` | 15 | A vial of mob blood (a Beyonder ingredient). |
| `WORTH_PER_ENCHANT_LEVEL` | 4 | Per enchantment level, on the item or stored in a book (a curse takes this off per level). |
| `WORTH_PER_NUTRITION` | 0.5 | Per point of nutrition of food. |
| `WORTH_PER_DURABILITY` | 0.01 | Per point of durability a tool or armour piece has left (a fresh diamond sword, 1561: about 15.6). |

**the price a mob asks**

| Number | Value | What it does |
|---|---|---|
| `PRICE_BASE`, `PRICE_PER_HEALTH` | 2, 0.5 | Every mob asks at least this, and this much per point of its max health (a zombie, 20: 2 + 10). |
| `PRICE_HOSTILE`, `PRICE_ANGRY` | 6, 4 | More from a monster, and more again from one that is hunting you right now. |
| `PRICE_PER_SEQUENCE_STEP` | 3 | A Beyonder mob: this x (10 - Sequence)^2 more (Sequence 9: 3, Sequence 5: 75, Sequence 2: 192). |
| `PRICE_BOSS_SCALE` | 2 | Bosses ask this many times as much (and mostly refuse anyway). |
| `BOSS_SEQUENCE` | 1 | Beyonder mobs of this Sequence or stronger count as bosses (Sequence 1 and 0). |
| `STUBBORN_PRICE_RISE` | 0.15 | Each offer a mob refused from you makes it this much dearer (stubbornness), up to this many times. |
| `STUBBORN_MAX_STACKS` | 3 | Goes with the line above. |
| `STUBBORN_MEMORY_TICKS` | 60 * 20 | It remembers refusals this long after the last one (60 s). |
| `TRUST_DISCOUNT` | 0.85 | Each deal you kept with a mob makes its price this share of what it was (trust), up to this many times. |
| `TRUST_MAX_STACKS` | 3 | Goes with the line above. |

**how an offer goes**

| Number | Value | What it does |
|---|---|---|
| `ACCEPT_FLOOR` | 0.6 | Below this share of its price, anything refuses. Between it and the full price, the odds rise to sure. |
| `BOSS_MIN_RATIO`, `BOSS_ACCEPT_CHANCE` | 3, 0.15 | Bosses look only at an offer of this many times their price, and take it only this often. |
| `MAX_USEFUL_RATIO` | 4 | It takes no more of the stack than this many times its price: the rest stays in your hand. |
| `HIRE_RATIO` | 2.5 | Paid this many times its price (and it can fight, and it is no boss, and you have room): it is hired. |
| `TRUCE_RATIO` | 1.5 | Paid this many times its price: a truce. Less: a bribe to leave. |
| `BRIBE_SECONDS`, `TRUCE_SECONDS`, `HIRE_SECONDS` | 60, 120, 90 | The term at the threshold of each kind, in seconds (bribe: at exactly its price). |
| `TERM_MAX_SCALE`, `TERM_MIN_SCALE` | 2.5, 0.5 | Paying past a kind's threshold lengthens its term, up to this many times; a haggled bribe can be this short. |
| `TERM_MAX_TICKS` | 10 * 60 * 20 | No deal, however often renewed, runs longer than this from now (10 min). |
| `BRIBE_WALK_TICKS` | 6 * 20 | A bribed mob walks away from you (Fear) this long, then leaves you alone for the rest of its term. |
| `HIRE_CAP` | 3 | At most this many hired mobs at once (their own Marionette group). |
| `HIRE_SLACK_TICKS` | 10 * 20 | A hired mob's strings last this much longer than its term, so the term (not the strings) ends it. |
| `CONTRACT_STALE_TICKS` | 5 * 60 * 20 | A mob forgets a deal whose party never came back this long after its term (the party was offline). |
| `CONTRACT_HISTORY` | 16 | Closed deals kept for the Gray Ledger. |

**Swindlers (downside 2)**

| Number | Value | What it does |
|---|---|---|
| `SWINDLE_CHANCE` | 0.2 | This share of deals are crooked (20%) at a level Sequence gap; divided by dealScale (round 2 part A). Only a mob above you gets away with it. |
| `SWINDLE_TAKE_SHARE` | 0.5 | Of those, this share take your items and give nothing; the rest are made with a hidden cost. |
| `SWINDLE_HEX` | 20 | The hidden cost: this much Hex (the Wheel of Fortune's bar, FortuneBars.Bar.HEX). |
| `SWINDLE_GUILT` | 1 | A swindler is marked this many stacks guilty toward you (part 4's Guilt). |

**Breach (downside 1)**

| Number | Value | What it does |
|---|---|---|
| `BREACH_HEALTH_SHARE` | 0.3 | Hitting a mob you have a deal with: this share of your max health, through armour (30%). |
| `BREACH_WITHER_SECONDS`, `BREACH_WITHER_AMPLIFIER` | 8, 0 | Then Wither this long, at this amplifier (0 = Wither I). Balance pass (part 10): was Wither II (amplifier 1), which with the 30% took 14 of 20 health and left a full-health holder on 3 hearts; Wither I takes 4 more over 8 s, so a breach costs about half your health. |
| `BREACH_GRAY_LOSS` | 15 | And the Gray bar loses this much. |
| `BREACH_ANGER_TICKS` | 15 * 20 | The mob turns on you this long (Taunt). |
| `BURNED_TICKS` | 10 * 60 * 20 | And will not deal with you again for this long (10 min). |

### Part 3: Overseer's Protection, Pacifying Aura (ChaosMistProtection, ChaosMistAura)

| Number | Value | What it does |
|---|---|---|
| `PROTECTION_BOUNCE_SHARE` | 0.5 | Share of an ordinary foe's blow that bounces back onto it (x ChaosMist.power: a quarter when merely carried). |
| `PROTECTION_BOUNCE_PER_GUILT` | 0.05 | Each guilty stack the attacker carries (laid by this holder) bounces this much more. Balance pass (part 10): was 0.1 with a top of 0.8. Every foe that hits you turns guilty (Accusation), so after its third blow a zombie bounced 80% and you took a fifth of it, on top of the +75% your hits do to it: ordinary mobs could no longer hurt you. Now 5% a stack and 60% at most, so you always take at least 40% of an ordinary blow. |
| `PROTECTION_BOUNCE_MAX` | 0.6 | The bounce never takes more than this share of a blow (balance pass: was 0.8). |
| `PROTECTION_BARRIER_HITS` | 2 | Beyonder blows or shots the barrier stops before it is down. |
| `PROTECTION_BARRIER_RECHARGE` | 20 * 60 | All its charges come back together this long after the last was spent (divided by ChaosMist.power: 120 s carried). |
| `PROTECTION_BARRIER_MIN_HIT` | 1 | A Beyonder hit smaller than this passes through and spends no charge. |
| `PROTECTION_WEAKNESS_LEVEL`, `PROTECTION_WEAKNESS_TICKS` | 1, 20 * 10 | A stopped Beyonder gets Weakness at this level (1 = Weakness II) for this long. |
| `PROTECTION_PUSH`, `PROTECTION_PUSH_WITHIN` | 0.9, 6 | And is pushed away this hard when it struck from within this many blocks. |
| `PROTECTION_GRAY_PER_STOP` | 3 | Gray for each Beyonder hit the barrier stops (GrayBar.add scales it by ChaosMist.rate). |
| `AURA_MAX_HEALTH` | 20 | Pacifying Aura: mobs under this max health (and no Beyonders) are weak enough to be calmed. |
| `AURA_RADIUS` | 12 | Reach of the aura held (x ChaosMist.power: 6 blocks when merely carried). |
| `AURA_PROVOKED_TICKS` | 20 * 60 | A mob struck by the holder (or that struck them) stays provoked this long. |
| `AURA_PACK_RADIUS` | 8 | Its own kind within this many blocks saw the strike and are provoked too. |

### Part 4: Accusation, guilt, backfire, Shifting Blame (Guilt, Accusation, GuiltBackfire, ShiftingBlame)

| Number | Value | What it does |
|---|---|---|
| `GUILT_MAX_STACKS` | 3 | Guilt stacks one accuser can lay on one target. |
| `GUILT_DROP_SECONDS` | 20 | Without a new accusation one stack wears off this often (3 stacks gone a minute after the last). |
| `GUILT_PER_HIT` | 1 | Stacks laid by one hit on the holder (a Beyonder's hit lays this many more on top). |
| `GUILT_EXTRA_FOR_BEYONDERS` | 0 | Extra stacks when the attacker is a Beyonder mob (0: a Beyonder is accused like anyone). |
| `ACCUSE_GAP_TICKS` | 10 | One attacker is accused at most once in this many ticks (a mob's quick double hits count once). |
| `GRAY_PER_ACCUSATION` | 2 | Gray for each Accusation that lands (a stack gained, not one refreshed at the top), times ChaosMist.rate. |
| `GUILT_DAMAGE_PER_STACK` | 0.25 | The holder's hits on a guilty target do this much more per stack (x ChaosMist.power when merely carried). |
| `GUILT_DAMAGE_MAX_STACKS` | 3 | Above this many stacks the bonus stops growing (3 stacks = +75%). |
| `BACKFIRE_CHANCE_PER_STACK` | 0.15 | A guilty Beyonder mob's ability backfires with this chance per stack (x the accuser's ChaosMist.power). |
| `BACKFIRE_CHANCE_MAX` | 0.45 | Never more likely than this, whatever the stacks. |
| `BACKFIRE_WINDOW_TICKS` | 40 | After a backfiring cast goes off, its hits on others still turn back on it for this long (shots in flight). |
| `BACKFIRE_DAMAGE_SCALE` | 1.0 | A turned hit lands on the caster at this share of what it would have done. |
| `BACKFIRE_MAX_HEALTH_SHARE` | 0.35 | One backfire never takes more than this share of the caster's max health (bosses' area spells). |
| `BACKFIRE_FIZZLE_HEALTH_SHARE` | 0.08 | A backfire that turned no hit (a buff, a summon, a blink) still costs the caster this share of max health. |
| `BACKFIRE_FIZZLE_SPIRITUALITY` | 20 | And this much spirituality (MobSpirituality). |
| `BACKFIRE_SPENDS_STACKS` | 1 | A backfire pays off this many of the caster's stacks. |
| `GRAY_PER_BACKFIRE` | 4 | Gray when a guilty Beyonder's power turns on it, times ChaosMist.rate. |
| `SHIFT_MIN_GUILTY` | 2 | Shifting Blame: guilty foes needed within SHIFT_RADIUS for a hit to move. |
| `SHIFT_RADIUS` | 12 | Goes with the line above. |
| `SHIFT_CHANCE` | 0.25 | Chance a hit on the holder moves onto the most guilty one (x ChaosMist.power). |
| `SHIFT_DAMAGE_SCALE` | 1.0 | The shifted hit lands at this share of what the holder would have taken. |
| `SHIFT_COOLDOWN_SECONDS` | 4 | A hit moves at most once in this many seconds. |
| `SHIFT_SPENDS_STACKS` | 1 | The one blamed pays off this many stacks. |
| `GRAY_PER_SHIFT` | 3 | Gray for a shifted hit, times ChaosMist.rate. |

### Part 5: White Mist form, Uncertainty, crit fizzle (downside 3)

| Number | Value | What it does |
|---|---|---|
| `WHITE_MIST_BELOW` | 0.30 | White Mist: a blow that leaves you below this share of your max health turns you to mist (the plan: 30%). |
| `WHITE_MIST_SECONDS` | 3 | How long the mist lasts (the plan: 3 s). |
| `WHITE_MIST_REFORM_RADIUS` | 12 | You reform within this many blocks of where the mist began: where you look, else the safest spot (the plan: 12). |
| `WHITE_MIST_COOLDOWN_SECONDS` | 90 | Once every this many seconds with the sphere in hand (the plan: 90). |
| `WHITE_MIST_DORMANT_COOLDOWN_SCALE` | 2 | Carried rather than held, the wait is this many times longer (default: 2, so 180 s; dormant = half strength). |
| `WHITE_MIST_CATCHES_LETHAL` | true | A killing blow also turns you to mist (undone through the shared death save rules) when the mist is ready (default). |
| `UNCERTAIN_EVERY_SECONDS` | 60 | Uncertainty: one blow can be uncertain once every this many seconds (the plan: a minute). |
| `UNCERTAIN_HIT_SHARE` | 0.5 | A blow is big enough to be uncertain when it would take this share of your health (health + absorption; the plan: half). |
| `UNCERTAIN_MIN_DAMAGE` | 2 | ... and at least this much damage, so a scratch at low health does not use the minute up (default: 1 heart). |
| `UNCERTAIN_NEVER_CHANCE` | 0.5 | The coin: an uncertain blow never happened this share of the time, x ChaosMist.power (the plan: half; carried 25%). |
| `UNCERTAIN_ARROW_CHANCE` | 0.30 | An arrow at you takes a new, uncertain path this share of the time, x ChaosMist.power (default: 30%; carried 15%). |
| `UNCERTAIN_ARROW_TO_FOE` | 0.5 | A turned arrow flies at another foe of yours this share of the time, else off in a random direction (default). |
| `UNCERTAIN_ARROW_FOE_RANGE` | 16 | ... a foe within this many blocks of you, never its own shooter (default). |
| `CRIT_FIZZLE_CHANCE` | 0.10 | Downside 3: this share of your own critical hits fizzle to normal damage (the plan: 10%; carried or held alike). |
| `CRIT_MULTIPLIER` | 1.5 | The game's crit multiplier, taken off a crit that fizzles (vanilla: 1.5). |

### Part 6: Weave the Vortex

| Number | Value | What it does |
|---|---|---|
| `VORTEX_COST` | 100 | Weave the Vortex needs this much Gray and takes the whole bar (the plan: the full bar, 100). |
| `VORTEX_SECONDS` | 20 | How long the web holds with the sphere in hand; carried, x ChaosMist.power (10 s). |
| `VORTEX_BONUS` | 0.20 | The shares of a split hit add up to this much more than the hit: +20% (carried, x ChaosMist.power). |
| `VORTEX_MAX_MEMBERS` | 16 | At most this many enemies tied in, nearest first (default). Who counts: ChaosMistKeys.Hooks.isEnemy, within VORTEX_SNEAK_RANGE. |
| `VORTEX_EDGE` | 4 | The web reaches this many blocks past VORTEX_SNEAK_RANGE from where it was woven; blinks land inside it (default). |
| `VORTEX_LEAVE_GRACE` | 6 | Going this many blocks past the web's edge leaves it, and it unravels (default). |
| `VORTEX_BLINK_RANGE` | 32 | R inside the web blinks you at most this far (default). |
| `VORTEX_BLINK_COOLDOWN` | 10 | Ticks between two blinks (default: 0.5 s, so a quick double tap still counts as two R taps). |
| `VORTEX_MIST_DODGE` | 1 | Chance a blow or shot from something tied into the web passes through you while you stand inside it (1 = always). |
| `VORTEX_SYNC_TICKS` | 10 | The client hears who is in the web this often, in ticks. |

### Part 7: the Gray Ledger, favours owed to you, debts you owe (GrayLedger, Favours)

| Number | Value | What it does |
|---|---|---|
| `FAVOUR_OVERPAY_AT` | 1.25 | A deal worth this share of the mob's price or more leaves it owing you a favour (Favours.fromOverpay). |
| `FAVOUR_EXTRA_EVERY` | 0.5 | Each further share of its price on top of that is one more favour from the same deal... |
| `FAVOURS_PER_DEAL` | 3 | ...up to this many from one deal. |
| `FAVOURS_PER_MOB` | 3 | The most favours one mob can owe you at once. |
| `FAVOUR_FADE_SECONDS` | 20 * 60 | A favour fades this long after it was last owed (a new one from the same mob starts the clock again). |
| `FAVOUR_CALL_BELOW` | 0.40 | A blow that takes you below this share of your health calls in favours (Favours.callForHelp). |
| `FAVOUR_CALL_RADIUS` | 32 | Mobs that owe you within this many blocks come (half as far when the sphere is merely carried). |
| `FAVOUR_CALL_RADIUS_DORMANT` | 16 | Goes with the line above. |
| `FAVOUR_HELPERS_PER_CALL` | 5 | The most helpers one call brings (one favour each; MobFriends allows 5 friends around). |
| `FAVOUR_HELP_SECONDS` | 20 | A helper stays at your side this long, then leaves you alone for FAVOUR_CALM_SECONDS. |
| `FAVOUR_CALM_SECONDS` | 15 | Goes with the line above. |
| `FAVOUR_CALL_COOLDOWN_SECONDS` | 15 | After a call, no new call for this long (one cry for help per bad moment). |
| `GRAY_PER_FAVOUR_REPAID` | 2 | Gray for each favour repaid (a deal kept), times ChaosMist.rate. |
| `DEBT_CREDIT_FLOOR` | 0.6 | A deal worth at least this share of the price, but short of it, can go through on credit: you owe the rest. The same as part 2's ACCEPT_FLOOR, so every short deal a mob takes leaves a debt (LedgerLinks). |
| `DEBT_DUE_SECONDS` | 10 * 60 | A debt comes due this long after it was made. |
| `DEBT_GRAY_PER_PRICE` | 40 | Paying a debt off with Gray from the ledger costs this much Gray per whole price owed, within the limits. |
| `DEBT_GRAY_MIN`, `DEBT_GRAY_MAX` | 5, 40 | Goes with the line above. |
| `GRAY_PER_DEBT_PAID` | 3 | Gray for a debt paid off in items (a deal kept), times ChaosMist.rate. Paying with Gray gives none. |
| `DEBT_DEFAULT_HEX` | 20 | A debt left to come due: Hex (Wheel of Fortune's bar) filled, Gray lost, and the mob comes after you. |
| `DEBT_DEFAULT_GRAY_LOST` | 10 | Goes with the line above. |
| `DEBT_DEFAULT_GRUDGE_SECONDS` | 15 | Goes with the line above. |
| `LEDGER_REFRESH_TICKS` | 40 | The open ledger asks the server for fresh lines this often. |
| `LEDGER_GUILT_RADIUS` | 64 | Guilty marks listed: those within this many blocks of you. |

### Part 8: brokering conflicts

| Number | Value | What it does |
|---|---|---|
| `BROKER_PICK_SECONDS` | 5 | After double-tapping mob A, double-tap mob B within this many seconds, or the offer lapses. |
| `BROKER_SECONDS` | 20 | A brokered fight lasts this long held (x ChaosMist.power: half as long carried). |
| `BROKER_COST` | 15 | What a deal costs unless both parties are guilty toward you (then it is free). Paid when it is struck. |
| `BROKER_BOSS_COST_TIMES` | 2 | With a boss (Spells.isBoss) in the deal it costs this many times as much... |
| `BROKER_BOSS_TIME_SHARE` | 0.5 | ...and lasts this share of the time. |
| `BROKER_MAX_ACTIVE` | 3 | Deals one holder can have running at once. |
| `BROKER_APART` | 32 | The two must be within this many blocks to be brokered; further apart than this the deal lapses. |
| `BROKER_LEASH` | 48 | A holder further than this from both parties is no longer brokering it: the deal falls apart, unpaid. |
| `BROKER_GRAY_KILL` | 4 | Extra Gray (on top of GRAY_PER_BROKERED, x rate) when the deal ends with one killing the other. |
| `BROKER_GRAY_APART` | 3 | Gray (x rate) when the two ran apart before the end: half a deal. |
| `BROKER_KILLER_GUILT` | 1 | Guilt stacks laid on the one left standing (toward the holder): the next deal with it can be free. 0: none. |

### Part 9: looks and sounds


### Part 10: hunger drain (downside 4), dormant rules, balance


**Downside 4, the Hungry Mist (ChaosMistHunger, HungryMistDrawback). Food points: a drumstick = 2, a full bar 20**

| Number | Value | What it does |
|---|---|---|
| `MIST_ENTRY_FOOD` | 2 | The moment you turn to White Mist (default). |
| `MIST_FOOD_PER_SECOND` | 1 | Every second you stay mist (default): a 3 s mist form costs about 5 points, two and a half drumsticks. |
| `VORTEX_ENTRY_FOOD` | 3 | The moment the Vortex is woven (default). |
| `VORTEX_FOOD_PER_SECOND` | 0.35 | Every second you are inside your Vortex (default): a full 20 s web costs about 10 points with its entry, half the bar. |
| `VORTEX_BLINK_FOOD` | 0.5 | Each blink (tap R) inside the Vortex (default; balance pass: half a point, as blinks come every 0.5 s). |
| `STARVED_HEALTH_PER_POINT` | 1 | Starving, each food point the mist could not take costs this much health (default: half a heart). |
| `STARVED_HEALTH_FLOOR` | 2 | It never takes you below this much health by itself (default: one heart; it never kills). |

### Round 2 part A: the Sequence gap in deals (Contracts, LedgerLinks)

gap = `SequenceGap.of(player, mob)` (+ when you are the stronger Sequence; a plain mob or a holder with no Pathway is
Sequence 10). dealScale = 1 + `DEAL_GAP_PER_SEQUENCE` x gap, kept within `DEAL_GAP_MIN`..`DEAL_GAP_MAX`. All (default).

| Number | Value | What it does |
|---|---|---|
| `DEAL_GAP_PER_SEQUENCE` | 0.15 | Each Sequence you stand above the mob is worth this much more (Seq 5 vs a zombie, +5: x1.75). Price divided by it, terms multiplied. |
| `DEAL_GAP_MIN` | 0.4 | A mob far above you: never below this (price at most 2.5x, terms at least 0.4x). |
| `DEAL_GAP_MAX` | 2.5 | You far above it: never above this (price at least 40%, terms at most 2.5x, and `TERM_MAX_TICKS` still caps). |
| `DEAL_FLOOR_MIN`, `DEAL_FLOOR_MAX` | 0.25, 0.95 | `ACCEPT_FLOOR` / dealScale is kept within these. |
| `DEAL_SWINDLE_MAX` | 0.5 | `SWINDLE_CHANCE` / dealScale never goes above this. |
| `DEAL_HIRE_STRENGTH_EVERY` | 3 | A hire from this many Sequences above: Strength I; II at twice this, and so on. |
| `DEAL_HIRE_STRENGTH_MAX_AMPLIFIER` | 2 | Up to Strength III (at +9). |
| `DEAL_HIRE_RESISTANCE_GAP` | 5 | A hire from this many Sequences above also has Resistance I. |
| `DEAL_GAP_FAVOUR_EVERY` | 3 | A deal paid in full adds one favour per this many Sequences above... |
| `DEAL_GAP_FAVOUR_MAX` | 2 | ...this many at most. |
| `DEAL_CAUGHT_HEALTH_SHARE` | 0.25 | A caught swindler (not above you) takes this share of its max health (never killed by it). |
| `DEAL_CAUGHT_GUILT` | 2 | ...is marked this many stacks guilty toward you. |
| `DEAL_CAUGHT_FAVOURS` | 1 | ...owes you this many favours on top of the free deal. |
| `DEAL_CAUGHT_GRAY` | 4 | ...and the bar gets this much on top of `GRAY_PER_DEAL` (x the rate). |

The shared helper's own curve (`SequenceGap.PER_SEQUENCE` 0.15, `MIN_SCALE` 0.4, `MAX_SCALE` 2) is what parts B and C
use; the deals use their own `DEAL_GAP_*` numbers so each can be tuned apart.

### Round 2 part C: the Words of Order (WordsOfOrder, Word*, BrokenWordDrawback)

All (default). Every wait is divided by ChaosMist.power (twice as long carried); every obeyed Word is scaled by SequenceGap.scale(gap) x power, and halved when strained.

| Number | Value | What it does |
|---|---|---|
| `WORDS_DEFY_BASE` | .25 | Chance to defy a Word at an even Sequence gap... |
| `WORDS_DEFY_PER_SEQUENCE` | .15 | ...this much less for each Sequence you stand above the target, this much more for each below... |
| `WORDS_DEFY_MIN` | 0 | ...never under this... |
| `WORDS_DEFY_MAX` | .9 | ...nor over this. Straining (half as strong and long) is as likely as defying, never more than what is left. |
| `WORDS_BOSS_DEFY_ADD` | .25 | Bosses defy this much more on top. |
| `WORDS_GRAY_PER_HEEDED` | 1 | Gray (x rate) for each target that heeds a Word. |
| `HALT_MIN_HUNTERS` | 3 | Halt!: this many mobs hunting you... |
| `HALT_RADIUS` | 5 | ...within this many blocks. |
| `HALT_TICKS` | 60 | Held still this long at full strength (3 s). |
| `HALT_COOLDOWN_SECONDS` | 30 | Halt!'s wait (longer carried). |
| `SILENCE_RANGE` | 16 | Silence!: a Beyonder casting at you from within this many blocks. |
| `SILENCE_TICKS` | 100 | Its special attacks are locked this long at full strength (5 s). |
| `SILENCE_COOLDOWN_SECONDS` | 20 | Silence!'s wait, whatever the answer. |
| `EXILE_HITS` | 3 | Exile!: the same foe lands this many blows... |
| `EXILE_WINDOW_SECONDS` | 6 | ...within this many seconds. |
| `EXILE_PUSH` | 2.4 | Thrown away at this many blocks a tick at full strength (about 15 blocks)... |
| `EXILE_LIFT` | .55 | ...this much up... |
| `EXILE_SHOWN_PER_PUSH` | 6 | ...(the streak is drawn this many blocks per unit of push)... |
| `EXILE_SLOW_TICKS` | 60 | ...and slowed (Slowness II) this long. |
| `EXILE_COOLDOWN_SECONDS` | 25 | Exile!'s wait. |
| `GUILTY_RANGE` | 24 | Guilty!: the foe at full guilt must be within this many blocks. |
| `GUILTY_DAMAGE` | 8 | The Verdict's damage at full strength: this... |
| `GUILTY_HEALTH_SHARE` | .15 | ...plus this share of its max health. |
| `GUILTY_STAGGER_TICKS` | 30 | Held after the Verdict (1.5 s). |
| `GUILTY_GRAY_PER_STACK` | 2 | Gray (x rate) for each stack of guilt the Verdict pays off. |
| `GUILTY_DELAY_TICKS` | 4 | The Verdict falls this long after the last stack. |
| `GUILTY_COOLDOWN_SECONDS` | 15 | Guilty!'s wait. |
| `EDICT_HEALTH_SHARE` | .5 | Edict of Peace: a blow takes you below this share of your max health... |
| `EDICT_GRAY` | 25 | ...and you have this much Gray (spent)... |
| `EDICT_RADIUS` | 8 | ...with an enemy within the Decree's reach: this many blocks round you... |
| `EDICT_TICKS` | 120 | ...for this long (6 s; x ChaosMist.power). |
| `EDICT_PUSH` | .8 | A Violation pushes the breaker away this hard (x the count, at most 3)... |
| `EDICT_GUILT_MAX` | 2 | ...and marks it guilty this many stacks (the count, at most this). |
| `EDICT_COOLDOWN_SECONDS` | 90 | The Edict's wait. |
| `RELEASE_ENEMY_RANGE` | 16 | Release!: speaks only with an enemy within this many blocks (judged against the strongest). |
| `RELEASE_STRAIN_DELAY_TICKS` | 20 | Strained: free after this long. |
| `RELEASE_COOLDOWN_SECONDS` | 40 | Release!'s wait. |
| `BROKEN_WORD_SECONDS` | 60 | The Broken Word (downside): after a Breach every Word is silent this long. |

### Round 2 part B: Chaos and Uncertainty, Accusation

Every chance is x the Sequence gap's scale (SequenceGap.scale) x the sphere's power; every time x the scale, held between the two ODDS_*_TIME_SCALE. All (default).

| Number | Value | What it does |
|---|---|---|
| `ODDS_CHANCE_CAP` | .9 | No round 2 part B chance goes above this, however big the gap. |
| `ODDS_MIN_TIME_SCALE` | .25 | A time is never cut below this share by a higher Sequence... |
| `ODDS_MAX_TIME_SCALE` | 2 | ...nor stretched past this many times by a lower one; damage shares stop growing here too. |
| `DISORDER_EVERY_SECONDS` | 3 | The Disorder aura pulses this often. |
| `DISORDER_RADIUS` | 12 | Its reach held (x power carried). |
| `DISORDER_CHANCE` | .2 | Each enemy's chance a pulse. |
| `DISORDER_SECONDS` | 4 | How long a disorder lasts (x scale). |
| `DISORDER_MAX_PER_PULSE` | 3 | At most this many a pulse, the nearest first. |
| `DISORDER_REST_SECONDS` | 6 | After its disorder, the aura leaves a mob alone this long. |
| `DISORDER_WEIGHT_TURNED / FALTER / STUMBLE` | 4 / 3 / 3 | How likely each kind is. |
| `DISORDER_TURN_RANGE` | 10 | Turned: it goes after another enemy of yours this close to it. |
| `DISORDER_FALTER_CHANCE` | .5 | Falter: this share of its blows miss. |
| `DISORDER_STUMBLE_AMPLIFIER` | 1 | Stumble: Slowness II... |
| `DISORDER_STUMBLE_PUSH` | .35 | ...and a lurch this hard. |
| `GRAY_PER_DISORDER` | 1 | Gray per disorder sown (x rate). |
| `SCRAMBLE_CHANCE` | .15 | A hit on a Beyonder scrambles its powers. |
| `SCRAMBLE_DISORDERED_MULT` | 2 | Times this on one in Disorder. |
| `SCRAMBLE_SECONDS` | 3 | Its abilities lock this long (x scale). |
| `SCRAMBLE_SPIRITUALITY_SHARE` | .2 | A Beyonder mob loses this share of its spirituality. |
| `SCRAMBLE_TARGET_COOLDOWN_SECONDS` | 8 | Once per target this often. |
| `GRAY_PER_SCRAMBLE` | 2 | Gray per scramble. |
| `ECHO_CHANCE` | .12 | A hit of yours happens twice. |
| `ECHO_SHARE` | .5 | The second deals this share of the first. |
| `ECHO_DELAY_TICKS` | 6 | It lands this long after. |
| `ECHO_TARGET_COOLDOWN_TICKS` | 20 | Once per target this often. |
| `GRAY_PER_ECHO` | .5 | Gray per echo. |
| `LOOPHOLE_CHANCE` | .35 | A foe's harmful effect goes back to it. |
| `LOOPHOLE_WINDOW_TICKS` | 10 | That foe's blow or shot was your last damage, at most this long before. |
| `LOOPHOLE_COOLDOWN_SECONDS` | 5 | At most once this often. |
| `GRAY_PER_LOOPHOLE` | 2 | Gray per loophole. |
| `COLLAPSE_RANGE` | 16 | You must be this close to the one that died. |
| `COLLAPSE_RADIUS` | 5 | Enemies this close to it may fall into disorder... |
| `COLLAPSE_CHANCE` | .5 | ...each this likely... |
| `COLLAPSE_SECONDS` | 3 | ...for this long (x scale)... |
| `COLLAPSE_MAX` | 4 | ...at most this many. |
| `GRAY_PER_COLLAPSE` | 2 | Gray per burst that disordered anyone. |
| `INDICT_SECONDS` | 10 | An indictment lasts this long (x scale). |
| `INDICT_VULNERABLE / INDICT_VULNERABLE_MAX` | .2 / .4 | More damage taken while indicted, and the most it can stack to. |
| `INDICT_CROWD` | 2 | At most this many mobs near it turn on it... |
| `INDICT_CROWD_RANGE` | 10 | ...within this many blocks of it... |
| `INDICT_CROWD_CHANCE` | .5 | ...each this likely (x the gap to that mob). |
| `INDICT_REST_SECONDS` | 30 | The same foe cannot be indicted again until this long after it ends. |
| `CROSS_EXAM_CHANCE` | .2 | Your hits on one you indicted hold it in place... |
| `CROSS_EXAM_TICKS` | 20 | ...this long. |
| `GRAY_PER_INDICTMENT` | 5 | Gray per indictment. |
| `CONSCIENCE_HEAL_CUT_PER_STACK / MAX` | .25 / .75 | The guilty heal this much less per stack, at most. |
| `CONSCIENCE_SLOW_AT` | 3 | From this many stacks they drag their feet... |
| `CONSCIENCE_RANGE` | 16 | ...within this many blocks of you. |
| `CONSCIENCE_SLOW_II_SCALE` | 1.5 | Slowness II instead of I from this gap scale x power. |
| `ACCOMPLICE_HOLDER_RANGE` | 24 | You must be this close to the guilty one that died. |
| `ACCOMPLICE_RADIUS` | 8 | Accomplices are named this close to it... |
| `ACCOMPLICE_COUNT` | 2 | ...at most this many... |
| `ACCOMPLICE_CHANCE` | .6 | ...each this likely. |
| `ACCOMPLICE_STACK_LOSS` | 1 | Each takes its stacks less this (at least 1). |
| `GRAY_PER_ACCOMPLICE` | 1 | Gray per accomplice. |

<!-- 250 numbers -->
