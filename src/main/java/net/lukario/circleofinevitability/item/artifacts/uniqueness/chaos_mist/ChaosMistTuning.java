package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

/**
 * Every number of the Mist Sphere (the Chaos Mist Uniqueness) in one place, so its balance can be tuned without hunting
 * through ten files. docs/CHAOS_MIST_TUNING.md lists them for players and says which part reads each.
 *
 * The fields are plain statics (not final) so a game test or a quick balance experiment can change one and put it
 * back. Read them where they are used (never copy one into a final field), so a change takes effect at once.
 *
 * Who owns what (the parts of the plan, /mnt/project-files/chaos-mist/CONTRACT.md): each part adds its numbers in its
 * own section below; part 10 does the balance pass over all of them. Defaults chosen without asking Luka are marked
 * "(default)".
 */
public final class ChaosMistTuning {
    private ChaosMistTuning() {}

    // =========================
    // Part 1: the sphere, awake or dormant, the Gray bar, the keys
    // =========================

    /** Effects at full strength in either hand, half anywhere else on you. */
    public static double AWAKE_POWER = 1, CARRIED_POWER = .5;
    /** The Gray bar fills at full speed in either hand, a quarter anywhere else on you. */
    public static double AWAKE_RATE = 1, CARRIED_RATE = .25;

    /** The Gray bar's top. */
    public static double GRAY_MAX = 100;
    /** After this many seconds with no Gray gained, the bar starts to drain (default). */
    public static int GRAY_IDLE_AFTER_SECONDS = 30;
    /** Then it loses 1 Gray every this many seconds (default: 1 per 30 s). */
    public static int GRAY_DRAIN_EVERY_SECONDS = 30;
    /** How much one drain step takes. */
    public static double GRAY_DRAIN_AMOUNT = 1;

    /**
     * Gray for what fills it (the parts call GrayBar.add with these; scaled by the rate). An Accusation's Gray is part
     * 4's GRAY_PER_ACCUSATION below.
     */
    public static double GRAY_PER_DEAL = 4, GRAY_PER_DEAL_KEPT = 8, GRAY_PER_BROKERED = 6;

    /** Sneak + R weaves the Vortex if an enemy is within this many blocks, else opens the Ledger. */
    public static double VORTEX_SNEAK_RANGE = 24;
    /** R (Under the Table) reaches the mob you look at this far away (default). */
    public static double UNDER_THE_TABLE_RANGE = 8;
    /** Double-tap R (brokering) reaches the mob you look at this far away (default). */
    public static double BROKER_RANGE = 24;

    /** Two taps of R within this many ticks are a double tap (KeyTaps.WINDOW is 8, 0.4 s). */
    public static int DOUBLE_TAP_TICKS = 8;

    /** ChaosMist.power for a sphere that is held (true) or only carried (false). */
    public static double power(boolean held) { return held ? AWAKE_POWER : CARRIED_POWER; }

    /** ChaosMist.rate for a sphere that is held (true) or only carried (false). */
    public static double rate(boolean held) { return held ? AWAKE_RATE : CARRIED_RATE; }

    // =========================
    // Part 2: contracts, Under the Table, ItemWorth, Breach (downside 1), Swindlers (downside 2)
    // =========================
    // Gray for a deal made and a deal kept are part 1's GRAY_PER_DEAL and GRAY_PER_DEAL_KEPT above (x the rate).

    // ---- ItemWorth: what one item is worth
    /** By rarity (common, uncommon, rare, epic). */
    public static double WORTH_COMMON = .5, WORTH_UNCOMMON = 3, WORTH_RARE = 10, WORTH_EPIC = 25;
    /** Per coin of money (Valuables: an emerald or a gold ingot is 1 coin, a diamond 3): an emerald is worth 6. */
    public static double WORTH_PER_COIN = 6;
    /** A Beyonder characteristic: this x (10 - Sequence)^2 (Sequence 9: 10, Sequence 5: 250, Sequence 0: 1000). */
    public static double WORTH_PER_CHARACTERISTIC_STEP = 10;
    /** A vial of mob blood (a Beyonder ingredient). */
    public static double WORTH_BLOOD_VIAL = 15;
    /** Per enchantment level, on the item or stored in a book (a curse takes this off per level). */
    public static double WORTH_PER_ENCHANT_LEVEL = 4;
    /** Per point of nutrition of food. */
    public static double WORTH_PER_NUTRITION = .5;
    /** Per point of durability a tool or armour piece has left (a fresh diamond sword, 1561: about 15.6). */
    public static double WORTH_PER_DURABILITY = .01;

    // ---- the price a mob asks
    /** Every mob asks at least this, and this much per point of its max health (a zombie, 20: 2 + 10). */
    public static double PRICE_BASE = 2, PRICE_PER_HEALTH = .5;
    /** More from a monster, and more again from one that is hunting you right now. */
    public static double PRICE_HOSTILE = 6, PRICE_ANGRY = 4;
    /** A Beyonder mob: this x (10 - Sequence)^2 more (Sequence 9: 3, Sequence 5: 75, Sequence 2: 192). */
    public static double PRICE_PER_SEQUENCE_STEP = 3;
    /** Bosses ask this many times as much (and mostly refuse anyway). */
    public static double PRICE_BOSS_SCALE = 2;
    /** Beyonder mobs of this Sequence or stronger count as bosses (Sequence 1 and 0). */
    public static int BOSS_SEQUENCE = 1;
    /** Each offer a mob refused from you makes it this much dearer (stubbornness), up to this many times. */
    public static double STUBBORN_PRICE_RISE = .15;
    public static int STUBBORN_MAX_STACKS = 3;
    /** It remembers refusals this long after the last one (60 s). */
    public static int STUBBORN_MEMORY_TICKS = 60 * 20;
    /** Each deal you kept with a mob makes its price this share of what it was (trust), up to this many times. */
    public static double TRUST_DISCOUNT = .85;
    public static int TRUST_MAX_STACKS = 3;

    // ---- how an offer goes
    /** Below this share of its price, anything refuses. Between it and the full price, the odds rise to sure. */
    public static double ACCEPT_FLOOR = .6;
    /** Bosses look only at an offer of this many times their price, and take it only this often. */
    public static double BOSS_MIN_RATIO = 3, BOSS_ACCEPT_CHANCE = .15;
    /** It takes no more of the stack than this many times its price: the rest stays in your hand. */
    public static double MAX_USEFUL_RATIO = 4;
    /** Paid this many times its price (and it can fight, and it is no boss, and you have room): it is hired. */
    public static double HIRE_RATIO = 2.5;
    /** Paid this many times its price: a truce. Less: a bribe to leave. */
    public static double TRUCE_RATIO = 1.5;
    /** The term at the threshold of each kind, in seconds (bribe: at exactly its price). */
    public static int BRIBE_SECONDS = 60, TRUCE_SECONDS = 120, HIRE_SECONDS = 90;
    /** Paying past a kind's threshold lengthens its term, up to this many times; a haggled bribe can be this short. */
    public static double TERM_MAX_SCALE = 2.5, TERM_MIN_SCALE = .5;
    /** No deal, however often renewed, runs longer than this from now (10 min). */
    public static int TERM_MAX_TICKS = 10 * 60 * 20;
    /** A bribed mob walks away from you (Fear) this long, then leaves you alone for the rest of its term. */
    public static int BRIBE_WALK_TICKS = 6 * 20;
    /** At most this many hired mobs at once (their own Marionette group). */
    public static int HIRE_CAP = 3;
    /** A hired mob's strings last this much longer than its term, so the term (not the strings) ends it. */
    public static int HIRE_SLACK_TICKS = 10 * 20;
    /** A mob forgets a deal whose party never came back this long after its term (the party was offline). */
    public static int CONTRACT_STALE_TICKS = 5 * 60 * 20;
    /** Closed deals kept for the Gray Ledger. */
    public static int CONTRACT_HISTORY = 16;

    // ---- Swindlers (downside 2)
    /** This share of deals are crooked (20%). */
    public static double SWINDLE_CHANCE = .2;
    /** Of those, this share take your items and give nothing; the rest are made with a hidden cost. */
    public static double SWINDLE_TAKE_SHARE = .5;
    /** The hidden cost: this much Hex (the Wheel of Fortune's bar, FortuneBars.Bar.HEX). */
    public static double SWINDLE_HEX = 20;
    /** A swindler is marked this many stacks guilty toward you (part 4's Guilt). */
    public static int SWINDLE_GUILT = 1;

    // ---- Breach (downside 1)
    /** Hitting a mob you have a deal with: this share of your max health, through armour (30%). */
    public static double BREACH_HEALTH_SHARE = .3;
    /**
     * Then Wither this long, at this amplifier (0 = Wither I). Balance pass (part 10): was Wither II (amplifier 1), which
     * with the 30% took 14 of 20 health and left a full-health holder on 3 hearts; Wither I takes 4 more over 8 s, so a
     * breach costs about half your health.
     */
    public static int BREACH_WITHER_SECONDS = 8, BREACH_WITHER_AMPLIFIER = 0;
    /** And the Gray bar loses this much. */
    public static double BREACH_GRAY_LOSS = 15;
    /** The mob turns on you this long (Taunt). */
    public static int BREACH_ANGER_TICKS = 15 * 20;
    /** And will not deal with you again for this long (10 min). */
    public static int BURNED_TICKS = 10 * 60 * 20;
    // (end of part 2)

    // =========================
    // Round 2 part A: the Sequence gap in deals (Contracts, LedgerLinks). All (default) unless marked.
    // =========================
    // gap = SequenceGap.of(player, mob): + when you are the stronger Sequence; a plain mob or a player with no Pathway
    // counts as Sequence 10. dealScale = 1 + DEAL_GAP_PER_SEQUENCE x gap, kept within DEAL_GAP_MIN..DEAL_GAP_MAX.
    /** Each Sequence you stand above the mob is worth this much more to a deal (Seq 5 player vs a zombie, +5: x1.75). */
    public static double DEAL_GAP_PER_SEQUENCE = .15;
    /** A mob far above you: its deals never scale below this (prices at most 2.5x, terms at least 0.4x). */
    public static double DEAL_GAP_MIN = .4;
    /** You far above it: never above this (prices at least 40%, terms at most 2.5x, plus TERM_MAX_TICKS still). */
    public static double DEAL_GAP_MAX = 2.5;
    /** ACCEPT_FLOOR / dealScale, kept within these (a mob far below you takes 34% of its price at +5). */
    public static double DEAL_FLOOR_MIN = .25, DEAL_FLOOR_MAX = .95;
    /** SWINDLE_CHANCE / dealScale, never above this (a mob 6 above you: 20% / 0.4 = 50%). */
    public static double DEAL_SWINDLE_MAX = .5;
    /** A hire bought from this many Sequences above it fights with Strength I, Strength II at twice this, and so on. */
    public static int DEAL_HIRE_STRENGTH_EVERY = 3;
    /** ...up to this amplifier (2 = Strength III, at a gap of 9 or more). */
    public static int DEAL_HIRE_STRENGTH_MAX_AMPLIFIER = 2;
    /** A hire bought from this many Sequences above it also has Resistance I. */
    public static int DEAL_HIRE_RESISTANCE_GAP = 5;
    /** A deal paid in full adds one favour per this many Sequences you stand above the mob... */
    public static int DEAL_GAP_FAVOUR_EVERY = 3;
    /** ...but no more than this many. */
    public static int DEAL_GAP_FAVOUR_MAX = 2;

    // ---- a caught swindler (a swindle tried by a mob that is not a higher Sequence than you)
    /** It takes this share of its max health (through armour, never killed by it). */
    public static double DEAL_CAUGHT_HEALTH_SHARE = .25;
    /** It is marked this many stacks guilty toward you (part 4's Guilt, 3 at most). */
    public static int DEAL_CAUGHT_GUILT = 2;
    /** And owes you this many favours on top of the free deal. */
    public static int DEAL_CAUGHT_FAVOURS = 1;
    /** And the Gray bar gets this much on top of GRAY_PER_DEAL (x the rate). */
    public static double DEAL_CAUGHT_GRAY = 4;
    // (end of round 2 part A)

    // =========================
    // Part 3: Overseer's Protection, Pacifying Aura (ChaosMistProtection, ChaosMistAura)
    // =========================

    /** Share of an ordinary foe's blow that bounces back onto it (x ChaosMist.power: a quarter when merely carried). */
    public static float PROTECTION_BOUNCE_SHARE = .5f;
    /**
     * Each guilty stack the attacker carries (laid by this holder) bounces this much more. Balance pass (part 10): was
     * 0.1 with a top of 0.8. Every foe that hits you turns guilty (Accusation), so after its third blow a zombie bounced
     * 80% and you took a fifth of it, on top of the +75% your hits do to it: ordinary mobs could no longer hurt you. Now
     * 5% a stack and 60% at most, so you always take at least 40% of an ordinary blow.
     */
    public static float PROTECTION_BOUNCE_PER_GUILT = .05f;
    /** The bounce never takes more than this share of a blow (balance pass: was 0.8). */
    public static float PROTECTION_BOUNCE_MAX = .6f;
    /** Beyonder blows or shots the barrier stops before it is down. */
    public static int PROTECTION_BARRIER_HITS = 2;
    /** All its charges come back together this long after the last was spent (divided by ChaosMist.power: 120 s carried). */
    public static int PROTECTION_BARRIER_RECHARGE = 20 * 60;
    /** A Beyonder hit smaller than this passes through and spends no charge. */
    public static float PROTECTION_BARRIER_MIN_HIT = 1f;
    /** A stopped Beyonder gets Weakness at this level (1 = Weakness II) for this long. */
    public static int PROTECTION_WEAKNESS_LEVEL = 1, PROTECTION_WEAKNESS_TICKS = 20 * 10;
    /** And is pushed away this hard when it struck from within this many blocks. */
    public static double PROTECTION_PUSH = .9, PROTECTION_PUSH_WITHIN = 6;
    /** Gray for each Beyonder hit the barrier stops (GrayBar.add scales it by ChaosMist.rate). */
    public static double PROTECTION_GRAY_PER_STOP = 3;

    /** Pacifying Aura: mobs under this max health (and no Beyonders) are weak enough to be calmed. */
    public static float AURA_MAX_HEALTH = 20;
    /** Reach of the aura held (x ChaosMist.power: 6 blocks when merely carried). */
    public static double AURA_RADIUS = 12;
    /** A mob struck by the holder (or that struck them) stays provoked this long. */
    public static int AURA_PROVOKED_TICKS = 20 * 60;
    /** Its own kind within this many blocks saw the strike and are provoked too. */
    public static double AURA_PACK_RADIUS = 8;
    // (end of part 3)

    // =========================
    // Part 4: Accusation, guilt, backfire, Shifting Blame (Guilt, Accusation, GuiltBackfire, ShiftingBlame)
    // =========================

    /** Guilt stacks one accuser can lay on one target. */
    public static int GUILT_MAX_STACKS = 3;
    /** Without a new accusation one stack wears off this often (3 stacks gone a minute after the last). */
    public static int GUILT_DROP_SECONDS = 20;
    /** Stacks laid by one hit on the holder (a Beyonder's hit lays this many more on top). */
    public static int GUILT_PER_HIT = 1;
    /** Extra stacks when the attacker is a Beyonder mob (0: a Beyonder is accused like anyone). */
    public static int GUILT_EXTRA_FOR_BEYONDERS = 0;
    /** One attacker is accused at most once in this many ticks (a mob's quick double hits count once). */
    public static int ACCUSE_GAP_TICKS = 10;
    /** Gray for each Accusation that lands (a stack gained, not one refreshed at the top), times ChaosMist.rate. */
    public static double GRAY_PER_ACCUSATION = 2;
    /** The holder's hits on a guilty target do this much more per stack (x ChaosMist.power when merely carried). */
    public static double GUILT_DAMAGE_PER_STACK = .25;
    /** Above this many stacks the bonus stops growing (3 stacks = +75%). */
    public static int GUILT_DAMAGE_MAX_STACKS = 3;

    /** A guilty Beyonder mob's ability backfires with this chance per stack (x the accuser's ChaosMist.power). */
    public static double BACKFIRE_CHANCE_PER_STACK = .15;
    /** Never more likely than this, whatever the stacks. */
    public static double BACKFIRE_CHANCE_MAX = .45;
    /** After a backfiring cast goes off, its hits on others still turn back on it for this long (shots in flight). */
    public static int BACKFIRE_WINDOW_TICKS = 40;
    /** A turned hit lands on the caster at this share of what it would have done. */
    public static double BACKFIRE_DAMAGE_SCALE = 1.0;
    /** One backfire never takes more than this share of the caster's max health (bosses' area spells). */
    public static double BACKFIRE_MAX_HEALTH_SHARE = .35;
    /** A backfire that turned no hit (a buff, a summon, a blink) still costs the caster this share of max health. */
    public static double BACKFIRE_FIZZLE_HEALTH_SHARE = .08;
    /** And this much spirituality (MobSpirituality). */
    public static float BACKFIRE_FIZZLE_SPIRITUALITY = 20;
    /** A backfire pays off this many of the caster's stacks. */
    public static int BACKFIRE_SPENDS_STACKS = 1;
    /** Gray when a guilty Beyonder's power turns on it, times ChaosMist.rate. */
    public static double GRAY_PER_BACKFIRE = 4;

    /** Shifting Blame: guilty foes needed within SHIFT_RADIUS for a hit to move. */
    public static int SHIFT_MIN_GUILTY = 2;
    public static double SHIFT_RADIUS = 12;
    /** Chance a hit on the holder moves onto the most guilty one (x ChaosMist.power). */
    public static double SHIFT_CHANCE = .25;
    /** The shifted hit lands at this share of what the holder would have taken. */
    public static double SHIFT_DAMAGE_SCALE = 1.0;
    /** A hit moves at most once in this many seconds. */
    public static int SHIFT_COOLDOWN_SECONDS = 4;
    /** The one blamed pays off this many stacks. */
    public static int SHIFT_SPENDS_STACKS = 1;
    /** Gray for a shifted hit, times ChaosMist.rate. */
    public static double GRAY_PER_SHIFT = 3;
    // (end of part 4)

    // =========================
    // Part 5: White Mist form, Uncertainty, crit fizzle (downside 3)
    // =========================

    /** White Mist: a blow that leaves you below this share of your max health turns you to mist (the plan: 30%). */
    public static double WHITE_MIST_BELOW = .30;
    /** How long the mist lasts (the plan: 3 s). */
    public static double WHITE_MIST_SECONDS = 3;
    /** You reform within this many blocks of where the mist began: where you look, else the safest spot (the plan: 12). */
    public static double WHITE_MIST_REFORM_RADIUS = 12;
    /** Once every this many seconds with the sphere in hand (the plan: 90). */
    public static double WHITE_MIST_COOLDOWN_SECONDS = 90;
    /** Carried rather than held, the wait is this many times longer (default: 2, so 180 s; dormant = half strength). */
    public static double WHITE_MIST_DORMANT_COOLDOWN_SCALE = 2;
    /** A killing blow also turns you to mist (undone through the shared death save rules) when the mist is ready (default). */
    public static boolean WHITE_MIST_CATCHES_LETHAL = true;

    /** Uncertainty: one blow can be uncertain once every this many seconds (the plan: a minute). */
    public static double UNCERTAIN_EVERY_SECONDS = 60;
    /** A blow is big enough to be uncertain when it would take this share of your health (health + absorption; the plan: half). */
    public static double UNCERTAIN_HIT_SHARE = .5;
    /** ... and at least this much damage, so a scratch at low health does not use the minute up (default: 1 heart). */
    public static double UNCERTAIN_MIN_DAMAGE = 2;
    /** The coin: an uncertain blow never happened this share of the time, x ChaosMist.power (the plan: half; carried 25%). */
    public static double UNCERTAIN_NEVER_CHANCE = .5;
    /** An arrow at you takes a new, uncertain path this share of the time, x ChaosMist.power (default: 30%; carried 15%). */
    public static double UNCERTAIN_ARROW_CHANCE = .30;
    /** A turned arrow flies at another foe of yours this share of the time, else off in a random direction (default). */
    public static double UNCERTAIN_ARROW_TO_FOE = .5;
    /** ... a foe within this many blocks of you, never its own shooter (default). */
    public static double UNCERTAIN_ARROW_FOE_RANGE = 16;

    /** Downside 3: this share of your own critical hits fizzle to normal damage (the plan: 10%; carried or held alike). */
    public static double CRIT_FIZZLE_CHANCE = .10;
    /** The game's crit multiplier, taken off a crit that fizzles (vanilla: 1.5). */
    public static double CRIT_MULTIPLIER = 1.5;
    // (end of part 5)

    // =========================
    // Part 6: Weave the Vortex
    // =========================

    /** Weave the Vortex needs this much Gray and takes the whole bar (the plan: the full bar, 100). */
    public static double VORTEX_COST = 100;
    /** How long the web holds with the sphere in hand; carried, x ChaosMist.power (10 s). */
    public static int VORTEX_SECONDS = 20;
    /** The shares of a split hit add up to this much more than the hit: +20% (carried, x ChaosMist.power). */
    public static double VORTEX_BONUS = .20;
    /** At most this many enemies tied in, nearest first (default). Who counts: ChaosMistKeys.Hooks.isEnemy, within VORTEX_SNEAK_RANGE. */
    public static int VORTEX_MAX_MEMBERS = 16;
    /** The web reaches this many blocks past VORTEX_SNEAK_RANGE from where it was woven; blinks land inside it (default). */
    public static double VORTEX_EDGE = 4;
    /** Going this many blocks past the web's edge leaves it, and it unravels (default). */
    public static double VORTEX_LEAVE_GRACE = 6;
    /** R inside the web blinks you at most this far (default). */
    public static double VORTEX_BLINK_RANGE = 32;
    /** Ticks between two blinks (default: 0.5 s, so a quick double tap still counts as two R taps). */
    public static int VORTEX_BLINK_COOLDOWN = 10;
    /** Chance a blow or shot from something tied into the web passes through you while you stand inside it (1 = always). */
    public static double VORTEX_MIST_DODGE = 1;
    /** The client hears who is in the web this often, in ticks. */
    public static int VORTEX_SYNC_TICKS = 10;
    // (end of part 6)

    // =========================
    // Part 7: the Gray Ledger, favours owed to you, debts you owe (GrayLedger, Favours)
    // =========================

    /** A deal worth this share of the mob's price or more leaves it owing you a favour (Favours.fromOverpay). */
    public static double FAVOUR_OVERPAY_AT = 1.25;
    /** Each further share of its price on top of that is one more favour from the same deal... */
    public static double FAVOUR_EXTRA_EVERY = .5;
    /** ...up to this many from one deal. */
    public static int FAVOURS_PER_DEAL = 3;
    /** The most favours one mob can owe you at once. */
    public static int FAVOURS_PER_MOB = 3;
    /** A favour fades this long after it was last owed (a new one from the same mob starts the clock again). */
    public static int FAVOUR_FADE_SECONDS = 20 * 60;
    /** A blow that takes you below this share of your health calls in favours (Favours.callForHelp). */
    public static double FAVOUR_CALL_BELOW = .40;
    /** Mobs that owe you within this many blocks come (half as far when the sphere is merely carried). */
    public static double FAVOUR_CALL_RADIUS = 32;
    public static double FAVOUR_CALL_RADIUS_DORMANT = 16;
    /** The most helpers one call brings (one favour each; MobFriends allows 5 friends around). */
    public static int FAVOUR_HELPERS_PER_CALL = 5;
    /** A helper stays at your side this long, then leaves you alone for FAVOUR_CALM_SECONDS. */
    public static int FAVOUR_HELP_SECONDS = 20;
    public static int FAVOUR_CALM_SECONDS = 15;
    /** After a call, no new call for this long (one cry for help per bad moment). */
    public static int FAVOUR_CALL_COOLDOWN_SECONDS = 15;
    /** Gray for each favour repaid (a deal kept), times ChaosMist.rate. */
    public static double GRAY_PER_FAVOUR_REPAID = 2;

    /**
     * A deal worth at least this share of the price, but short of it, can go through on credit: you owe the rest. The
     * same as part 2's ACCEPT_FLOOR, so every short deal a mob takes leaves a debt (LedgerLinks).
     */
    public static double DEBT_CREDIT_FLOOR = .6;
    /** A debt comes due this long after it was made. */
    public static int DEBT_DUE_SECONDS = 10 * 60;
    /** Paying a debt off with Gray from the ledger costs this much Gray per whole price owed, within the limits. */
    public static double DEBT_GRAY_PER_PRICE = 40;
    public static int DEBT_GRAY_MIN = 5, DEBT_GRAY_MAX = 40;
    /** Gray for a debt paid off in items (a deal kept), times ChaosMist.rate. Paying with Gray gives none. */
    public static double GRAY_PER_DEBT_PAID = 3;
    /** A debt left to come due: Hex (Wheel of Fortune's bar) filled, Gray lost, and the mob comes after you. */
    public static double DEBT_DEFAULT_HEX = 20;
    public static double DEBT_DEFAULT_GRAY_LOST = 10;
    public static int DEBT_DEFAULT_GRUDGE_SECONDS = 15;

    /** The open ledger asks the server for fresh lines this often. */
    public static int LEDGER_REFRESH_TICKS = 40;
    /** Guilty marks listed: those within this many blocks of you. */
    public static double LEDGER_GUILT_RADIUS = 64;
    // (end of part 7)

    // =========================
    // Part 8: brokering conflicts
    // =========================
    // Double-tap R reaches BROKER_RANGE (above); the kept deal's Gray is GRAY_PER_BROKERED (above).

    /** After double-tapping mob A, double-tap mob B within this many seconds, or the offer lapses. */
    public static int BROKER_PICK_SECONDS = 5;
    /** A brokered fight lasts this long held (x ChaosMist.power: half as long carried). */
    public static double BROKER_SECONDS = 20;
    /** What a deal costs unless both parties are guilty toward you (then it is free). Paid when it is struck. */
    public static double BROKER_COST = 15;
    /** With a boss (Spells.isBoss) in the deal it costs this many times as much... */
    public static double BROKER_BOSS_COST_TIMES = 2;
    /** ...and lasts this share of the time. */
    public static double BROKER_BOSS_TIME_SHARE = .5;
    /** Deals one holder can have running at once. */
    public static int BROKER_MAX_ACTIVE = 3;
    /** The two must be within this many blocks to be brokered; further apart than this the deal lapses. */
    public static double BROKER_APART = 32;
    /** A holder further than this from both parties is no longer brokering it: the deal falls apart, unpaid. */
    public static double BROKER_LEASH = 48;
    /** Extra Gray (on top of GRAY_PER_BROKERED, x rate) when the deal ends with one killing the other. */
    public static double BROKER_GRAY_KILL = 4;
    /** Gray (x rate) when the two ran apart before the end: half a deal. */
    public static double BROKER_GRAY_APART = 3;
    /** Guilt stacks laid on the one left standing (toward the holder): the next deal with it can be free. 0: none. */
    public static int BROKER_KILLER_GUILT = 1;
    // (end of part 8)

    // =========================
    // Part 9: looks and sounds
    // =========================
    // (end of part 9)

    // =========================
    // Part 10: hunger drain (downside 4), dormant rules, balance
    // =========================
    // ---- Downside 4, the Hungry Mist (ChaosMistHunger, HungryMistDrawback). Food points: a drumstick = 2, a full bar 20.
    /** The moment you turn to White Mist (default). */
    public static double MIST_ENTRY_FOOD = 2;
    /** Every second you stay mist (default): a 3 s mist form costs about 5 points, two and a half drumsticks. */
    public static double MIST_FOOD_PER_SECOND = 1;
    /** The moment the Vortex is woven (default). */
    public static double VORTEX_ENTRY_FOOD = 3;
    /** Every second you are inside your Vortex (default): a full 20 s web costs about 10 points with its entry, half the bar. */
    public static double VORTEX_FOOD_PER_SECOND = .35;
    /** Each blink (tap R) inside the Vortex (default; balance pass: half a point, as blinks come every 0.5 s). */
    public static double VORTEX_BLINK_FOOD = .5;
    /** Starving, each food point the mist could not take costs this much health (default: half a heart). */
    public static double STARVED_HEALTH_PER_POINT = 1;
    /** It never takes you below this much health by itself (default: one heart; it never kills). */
    public static double STARVED_HEALTH_FLOOR = 2;
    // (end of part 10)

    // =========================
    // Round 2 part C: the Words of Order (WordsOfOrder, Word*, BrokenWordDrawback). All (default).
    // =========================
    // ---- How a Word lands (combat/Command, judged by the Sequence gap: > 0 = you are the stronger Sequence)
    /** Chance to defy a Word at an even gap... */
    public static double WORDS_DEFY_BASE = .25;
    /** ...this much less for each Sequence you stand above the target, this much more for each below... */
    public static double WORDS_DEFY_PER_SEQUENCE = .15;
    /** ...never under this... */
    public static double WORDS_DEFY_MIN = 0;
    /** ...nor over this (even a far stronger Beyonder obeys now and then). */
    public static double WORDS_DEFY_MAX = .9;
    /** Bosses (Contracts.isBoss) defy this much more on top. */
    public static double WORDS_BOSS_DEFY_ADD = .25;
    /** Gray (x rate) for each target that heeds a Word. */
    public static double WORDS_GRAY_PER_HEEDED = 1;

    // ---- Halt! (WordHalt)
    /** This many mobs hunting you... */
    public static int HALT_MIN_HUNTERS = 3;
    /** ...within this many blocks. */
    public static double HALT_RADIUS = 5;
    /** Held still this long at full strength (3 s). */
    public static int HALT_TICKS = 60;
    public static double HALT_COOLDOWN_SECONDS = 30;

    // ---- Silence! (WordSilence)
    /** A Beyonder casting at you from within this many blocks. */
    public static double SILENCE_RANGE = 16;
    /** Its special attacks are locked this long at full strength (5 s). */
    public static int SILENCE_TICKS = 100;
    public static double SILENCE_COOLDOWN_SECONDS = 20;

    // ---- Exile! (WordExile)
    /** The same foe lands this many blows... */
    public static int EXILE_HITS = 3;
    /** ...within this many seconds. */
    public static int EXILE_WINDOW_SECONDS = 6;
    /** Thrown away at this many blocks a tick at full strength (about 15 blocks)... */
    public static double EXILE_PUSH = 2.4;
    /** ...this much up... */
    public static double EXILE_LIFT = .55;
    /** ...(the streak drawn this many blocks per unit of push)... */
    public static double EXILE_SHOWN_PER_PUSH = 6;
    /** ...and slowed (Slowness II) this long. */
    public static int EXILE_SLOW_TICKS = 60;
    public static double EXILE_COOLDOWN_SECONDS = 25;

    // ---- Guilty! (WordGuilty): the Verdict at full guilt
    /** The foe must be within this many blocks. */
    public static double GUILTY_RANGE = 24;
    /** Damage at full strength: this... */
    public static double GUILTY_DAMAGE = 8;
    /** ...plus this share of its max health. */
    public static double GUILTY_HEALTH_SHARE = .15;
    /** Held after the Verdict (1.5 s). */
    public static int GUILTY_STAGGER_TICKS = 30;
    /** Gray (x rate) for each stack of guilt the Verdict pays off. */
    public static double GUILTY_GRAY_PER_STACK = 2;
    /** The Verdict falls this long after the last stack. */
    public static int GUILTY_DELAY_TICKS = 4;
    public static double GUILTY_COOLDOWN_SECONDS = 15;

    // ---- The Edict of Peace (WordEdict)
    /** A blow takes you below this share of your max health... */
    public static double EDICT_HEALTH_SHARE = .5;
    /** ...and you have this much Gray (spent)... */
    public static double EDICT_GRAY = 25;
    /** ...with an enemy within the Decree's reach: this many blocks round you... */
    public static double EDICT_RADIUS = 8;
    /** ...for this long (6 s; x ChaosMist.power). */
    public static int EDICT_TICKS = 120;
    /** A Violation pushes the one who broke it away this hard (x the count, at most 3)... */
    public static double EDICT_PUSH = .8;
    /** ...and marks it guilty this many stacks (the count, at most this). */
    public static int EDICT_GUILT_MAX = 2;
    public static double EDICT_COOLDOWN_SECONDS = 90;

    // ---- Release! (WordRelease)
    /** Speaks only with an enemy within this many blocks (judged against the strongest of them). */
    public static double RELEASE_ENEMY_RANGE = 16;
    /** Strained: free after this long. */
    public static int RELEASE_STRAIN_DELAY_TICKS = 20;
    public static double RELEASE_COOLDOWN_SECONDS = 40;

    // ---- The Broken Word (BrokenWordDrawback, downside)
    /** After a Breach every Word is silent this long. */
    public static int BROKEN_WORD_SECONDS = 60;
    // (end of round 2 part C)

    // =========================
    // Round 2 part B: Chaos and Uncertainty, Accusation (MistOdds, DisorderAura, ScrambledPowers, BothOutcomes, Loophole,
    // ChaoticCollapse, Indictment, GuiltyConscience, Accomplices). Every chance is x the Sequence gap's scale
    // (SequenceGap.scale) x the sphere's power; every time is x the scale, held between the two ODDS_*_TIME_SCALE. All (default).
    // =========================
    // ---- MistOdds: how the gap weighs in
    /** No part B chance goes above this, however big the gap. */
    public static double ODDS_CHANCE_CAP = .9;
    /** A time (a disorder, a lock, an indictment) is never cut below this share by a higher Sequence... */
    public static double ODDS_MIN_TIME_SCALE = .25;
    /** ...nor stretched past this many times by a lower one. Damage shares stop growing here too. */
    public static double ODDS_MAX_TIME_SCALE = 2;

    // ---- Disorder (the aura)
    public static int DISORDER_EVERY_SECONDS = 3;
    /** Reach (held; times power carried). */
    public static double DISORDER_RADIUS = 12;
    public static double DISORDER_CHANCE = .2;
    public static double DISORDER_SECONDS = 4;
    /** At most this many fall into disorder in one pulse, the nearest first. */
    public static int DISORDER_MAX_PER_PULSE = 3;
    /** After its disorder ends, a mob is left alone by the aura this long. */
    public static int DISORDER_REST_SECONDS = 6;
    /** How likely each kind is (weights). */
    public static int DISORDER_WEIGHT_TURNED = 4, DISORDER_WEIGHT_FALTER = 3, DISORDER_WEIGHT_STUMBLE = 3;
    /** Turned: it goes after another of your enemies within this many blocks of it. */
    public static double DISORDER_TURN_RANGE = 10;
    /** Falter: this share of its blows go wide. */
    public static double DISORDER_FALTER_CHANCE = .5;
    /** Stumble: Slowness at this amplifier (1 = Slowness II), and a lurch this hard. */
    public static int DISORDER_STUMBLE_AMPLIFIER = 1;
    public static double DISORDER_STUMBLE_PUSH = .35;
    public static double GRAY_PER_DISORDER = 1;

    // ---- Scrambled Powers
    public static double SCRAMBLE_CHANCE = .15;
    /** Times this on a target already in Disorder. */
    public static double SCRAMBLE_DISORDERED_MULT = 2;
    public static double SCRAMBLE_SECONDS = 3;
    /** A Beyonder mob loses this share of its spirituality. */
    public static double SCRAMBLE_SPIRITUALITY_SHARE = .2;
    public static int SCRAMBLE_TARGET_COOLDOWN_SECONDS = 8;
    public static double GRAY_PER_SCRAMBLE = 2;

    // ---- Both Outcomes
    public static double ECHO_CHANCE = .12;
    /** The hit that also happened deals this share of the first. */
    public static double ECHO_SHARE = .5;
    public static int ECHO_DELAY_TICKS = 6;
    public static int ECHO_TARGET_COOLDOWN_TICKS = 20;
    public static double GRAY_PER_ECHO = .5;

    // ---- Loophole
    public static double LOOPHOLE_CHANCE = .35;
    /** The foe's blow or shot must have been your last damage, at most this many ticks before the effect. */
    public static int LOOPHOLE_WINDOW_TICKS = 10;
    public static int LOOPHOLE_COOLDOWN_SECONDS = 5;
    public static double GRAY_PER_LOOPHOLE = 2;

    // ---- Chaotic Collapse
    /** The holder must be this close to the one that died. */
    public static double COLLAPSE_RANGE = 16;
    public static double COLLAPSE_RADIUS = 5;
    public static double COLLAPSE_CHANCE = .5;
    public static double COLLAPSE_SECONDS = 3;
    public static int COLLAPSE_MAX = 4;
    public static double GRAY_PER_COLLAPSE = 2;

    // ---- Indictment (and cross-examination)
    public static double INDICT_SECONDS = 10;
    /** More damage taken while indicted (Vulnerable), and the most Vulnerable it can stack to. */
    public static double INDICT_VULNERABLE = .2, INDICT_VULNERABLE_MAX = .4;
    /** At most this many mobs near it turn on it, each rolling INDICT_CROWD_CHANCE x scale. */
    public static int INDICT_CROWD = 2;
    public static double INDICT_CROWD_RANGE = 10;
    public static double INDICT_CROWD_CHANCE = .5;
    /** The same foe cannot be indicted again until this long after an indictment ends. */
    public static int INDICT_REST_SECONDS = 30;
    /** Your hits on one you indicted hold it in place this often, this long. */
    public static double CROSS_EXAM_CHANCE = .2;
    public static int CROSS_EXAM_TICKS = 20;
    public static double GRAY_PER_INDICTMENT = 5;

    // ---- Guilty Conscience
    public static double CONSCIENCE_HEAL_CUT_PER_STACK = .25, CONSCIENCE_HEAL_CUT_MAX = .75;
    /** From this many stacks the guilty drag their feet within CONSCIENCE_RANGE of you. */
    public static int CONSCIENCE_SLOW_AT = 3;
    public static double CONSCIENCE_RANGE = 16;
    /** Slowness II instead of I when the gap's scale x power is at least this. */
    public static double CONSCIENCE_SLOW_II_SCALE = 1.5;

    // ---- Accomplices
    /** The holder must be this close to the guilty one that died. */
    public static double ACCOMPLICE_HOLDER_RANGE = 24;
    public static double ACCOMPLICE_RADIUS = 8;
    public static int ACCOMPLICE_COUNT = 2;
    public static double ACCOMPLICE_CHANCE = .6;
    /** Each accomplice takes the dead one's stacks less this (at least 1). */
    public static int ACCOMPLICE_STACK_LOSS = 1;
    public static double GRAY_PER_ACCOMPLICE = 1;
    // (end of round 2 part B)
}
