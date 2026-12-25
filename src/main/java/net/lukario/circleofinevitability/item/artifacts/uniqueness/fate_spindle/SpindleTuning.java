package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

/**
 * Every number of The Fate Spindle in one place, one section for each part (docs/FATE_SPINDLE_TUNING.md, part 10, lists
 * them for players). Plain statics, not final, so a game test or a quick balance experiment can change one and put it
 * back. Read them where they are used, times FateSpindle.power(player) where strength matters.
 * Each part owns its section and adds what it needs.
 */
public final class SpindleTuning {
    private SpindleTuning() {}

    // =========================
    // Part 1: core
    // =========================

    /** Effects at full strength in either hand, half anywhere else on you... */
    public static float AWAKE_POWER = 1f, CARRIED_POWER = .5f;
    /** ...and this many times as much for a Beyonder of the Eternal Edict Pathway. */
    public static float OWN_POWER = 1.5f;
    /** Seconds after the last blow before the eye can be closed again. */
    public static int SEAL_CALM_SECONDS = 30;
    // (end of part 1)

    // =========================
    // Part 2: threads and sight
    // =========================

    /** Fate Prying: how far it sees and how long it lasts (times power: 30 s for the Pathway; it never sees further), its own cooldown... */
    public static double PRYING_RANGE = 32;
    public static int PRYING_SECONDS = 20, PRYING_EVERY_SECONDS = 40;
    /** ...and how many of the enemies in view give up a thread as it begins. */
    public static int PRYING_GATHERS = 5;
    /** Fate Sensation and Danger Premonition look this far, every so many ticks (dormant: Danger Premonition half as far). */
    public static double SENSES_RANGE = 24;
    public static int SENSES_EVERY = 4;
    /** Fate Sensation speaks of a hit that would take this share of the health they have left... */
    public static float SENSATION_BIG = .25f;
    /** ...and lands within so many ticks (times power), but not again of the same one for so long, nor of anyone else for so long (ticks). */
    public static int SENSATION_AHEAD = 20, SENSATION_SAME = 60, SENSATION_ANY = 15;
    /** Danger Premonition: a shot shows this long before it lands, and whatever shows glows for so long, again as long as it goes on (ticks). */
    public static int PREMONITION_AHEAD = 40, PREMONITION_SHOWN = 20;
    /** Read Ahead: at most one blow in so many ticks (dormant: twice as long), for so many threads of the striker. */
    public static int READ_AHEAD_EVERY = 60, READ_AHEAD_THREADS = 1;
    /** Fated Meeting: a foe that was this near in the fight counts as fleeing from the second number on, and is brought back from up to the third. */
    public static double MEETING_CLOSE = 12, MEETING_FAR = 16, MEETING_REACH = 64;
    /** Ticks before the same foe, or the same player, can be brought again; and how long it is held where it arrives. */
    public static int MEETING_EVERY = 200, MEETING_EVERY_PLAYER = 600, MEETING_HELD = 20;
    /** How likely a player of your own Sequence is brought (more or less with the gap); a mob always is, unless its Sequence is stronger. */
    public static double MEETING_PLAYER = .5;
    // (end of part 2)

    // =========================
    // Part 3: weaving
    // =========================

    /** Sewn by a blow (SpindleWeaves.lay): so many in one foe at most, this strong, waiting this long (ticks), and the most of a boss's health one blow of it takes. */
    public static int SEWN_MOST = 3, SEWN_TICKS = 400;
    public static float SEWN_STRENGTH = .4f, SEWN_BOSS_SHARE = .04f;
    /** Every weave is stronger by this much for each thread held of its foe. */
    public static float WEAVE_PER_THREAD = .1f;
    /** What the Sequence gap can make of a weave, a web, a tangle: SequenceGap.scale, between these. */
    public static double WEAVE_GAP_LEAST = .4, WEAVE_GAP_MOST = 1.3;

    /** Fate Weaving: how far you can look, and how far the foe can be when you have picked its fate. */
    public static double FATE_RANGE = 64, FATE_REACH = 80;
    /** How strong its fates are, the most of a boss's full health one of them takes (the fire in all its seconds), how long one waits at most, and the first and last tick at which it can come. */
    public static float FATE_STRENGTH = 1, FATE_BOSS_SHARE = .08f;
    public static int FATE_TICKS = 200, FATE_SOONEST = 40, FATE_LATEST = 190;
    /** The sky falls: its damage, beside the target, how long the warning is. Beside: this near (blocks), for the lightning too. */
    public static float FATE_SKY = 120, FATE_SKY_BESIDE = 60;
    public static int FATE_SKY_TICKS = 20;
    public static double FATE_BESIDE = 3;
    /** It catches fire: damage a second, seconds. */
    public static float FATE_FIRE = 14;
    public static int FATE_FIRE_SECONDS = 8;
    /** Lightning: its damage, beside the target, how long it is held (ticks; a boss half). */
    public static float FATE_LIGHTNING = 90, FATE_LIGHTNING_BESIDE = 45;
    public static int FATE_LIGHTNING_HOLD = 20;
    /** It costs BACKLASH_WEAVE and DEBT_WEAVE (part 10), so many times as much when it is woven into a whole web. Its own wait (seconds). */
    public static float FATE_PRICE_WEB = 1.5f;
    public static int FATE_COOLDOWN = 5;

    /** Web of Fate: how many, how near the bearer, how long (ticks). */
    public static int WEB_MOST = 6, WEB_TICKS = 400;
    public static double WEB_RANGE = 24;
    /** What each of the others takes of a hit on one, sealed and unsealed, and how much of that a boss takes. */
    public static float WEB_SHARE = .4f, WEB_SHARE_UNSEALED = .55f, WEB_BOSS = .5f;
    /** It costs BACKLASH_WEB and DEBT_WEB (part 10). Its own wait (seconds). */
    public static int WEB_COOLDOWN = 20;

    /** Tangle: how far you can look, how far the foe can be when you have picked, how near it the others are, and how many are listed. */
    public static double TANGLE_RANGE = 48, TANGLE_REACH = 64, TANGLE_NEAR = 24;
    public static int TANGLE_LISTED = 7;
    /** Tied to another: how long (ticks), what the other suffers of each blow, how much of that on a boss, and the most one blow does. */
    public static int TANGLE_TICKS = 400;
    public static float TANGLE_SHARE = 1, TANGLE_BOSS = .5f, TANGLE_MOST = 60;
    /** ...and for each power one of them casts, once in so many ticks. */
    public static float TANGLE_CAST_DAMAGE = 20;
    public static int TANGLE_CAST_EVERY = 20;
    /** Tied to the next death: how long (ticks), how near the bearer it has to be, and how long after it the foe pays. */
    public static int NEXT_DEATH_TICKS = 600, NEXT_DEATH_DELAY = 5;
    public static double NEXT_DEATH_RANGE = 24;
    /** It dies too when the dead one had at least this share of its full health; a boss, or a player or stronger Sequence, loses at most this share. */
    public static float NEXT_DEATH_HALF = .5f, NEXT_DEATH_BOSS = .12f, NEXT_DEATH_GREAT = .3f;
    /** What either knot costs in health and Fate Debt (part 10 counts them as it does a weave), and its own wait (seconds). */
    public static float TANGLE_PRICE = 4, TANGLE_DEBT = 10;
    public static int TANGLE_COOLDOWN = 20;

    /** Scar the Past: how far you can look, how long it lasts (ticks), the share of its health that is gone, and of a boss's. */
    public static double SCAR_RANGE = 48;
    public static int SCAR_TICKS = 1200;
    public static float SCAR_SHARE = .25f, SCAR_BOSS = .12f;
    /** How much more a hit from behind does. */
    public static float SCAR_BEHIND = .5f;
    /** What it costs in health and Fate Debt, and its own wait (seconds). */
    public static float SCAR_PRICE = 4, SCAR_DEBT = 10;
    public static int SCAR_COOLDOWN = 30;
    // (end of part 3)

    // =========================
    // Part 4: the Turning
    // =========================

    /** The work of each woman: threads gathered, weaves come true, judged. */
    public static int GATHERER_WORK = 9, WEAVER_WORK = 5, JUDGE_WORK = 3;
    /** Each full round makes every gift this much stronger, so many times at most... */
    public static float ROUND_STRONGER = .15f;
    public static int ROUNDS_MOST = 5;
    /** ...until so many seconds went by without a blow to or from a foe and without any of the women's work. */
    public static int ROUNDS_KEPT_SECONDS = 30;
    /** The Gatherer's river: how far round the bearer it runs, and how far above and below their feet. */
    public static double RIVER_RADIUS = 24, RIVER_HIGH = 12, RIVER_DEEP = 8;
    /** Ticks between two threads it takes of one foe, divided by the gift, but never less than the second number. */
    public static int RIVER_GATHER_TICKS = 40, RIVER_GATHER_LEAST = 20;
    /** Blocks a tick it carries a foe or a boss, given again every 5 ticks (the pathway's great river: 0.3 and 0.08), times the gift up to the third. */
    public static double RIVER_DRIFT = .16, RIVER_DRIFT_BOSS = .05, RIVER_DRIFT_MOST = 1.8;
    /** Health a second for the bearer and each friend in it, times the gift. */
    public static float RIVER_HEALS = 1.5f;
    /** The Weaver: how likely one blow or shot sews, times the gift, and never likelier than the second. How many one foe carries: SEWN_MOST. */
    public static float SEW_CHANCE = .35f, SEW_CHANCE_MOST = .85f;
    /** The Judge: a boss that lost this share of its full health counts as one judged. */
    public static float JUDGE_BOSS_SHARE = .15f;
    // (end of part 4)

    // =========================
    // Part 5: the Edicts
    // =========================

    /** How far round the bearer their laws reach, and how near everybody hears them whether they see the bearer or not (blocks). */
    public static double EDICT_RANGE = 48, EDICT_HEARD = 16;
    /** How long a law stands (ticks), how many of one bearer's at once, and how long between two writings. Each costs DEBT_LAW (part 10). */
    public static int EDICT_LASTS = 1200, EDICT_MOST = 3, EDICT_WAIT = 400;
    /** One creature breaks one law (or is blessed by it) at most once in so long, a boss in so long. */
    public static int EDICT_PAUSE = 40, EDICT_PAUSE_BOSS = 80;
    /** What a law did to somebody still makes them reel for so long after it: nothing they do in it is a deed, for no law of anybody's. */
    public static int EDICT_REELS = 10;
    /** Broken so often by the same one, the Judge comes (for the same boss once in STROKE_BOSS_EVERY_SECONDS, whatever it breaks)... */
    public static int EDICT_BREACHES = 3;
    /** ...but never for a friend or a creature that is nobody's enemy: for them that breach is answered so many times as hard. */
    public static float EDICT_THIRD = 2;
    /** Breaking your own costs this share of max health besides (Backlash.take: never the last half heart). */
    public static float EDICT_OWN_PRICE = .15f;

    /** How strong a law for everyone is, and what of its harm lands on the writer, their friends and servants (it kills none of them), and on a boss. */
    public static float EDICT_EVERYONE = 4 / 3f, EDICT_OWN_SHARE = .5f, EDICT_BOSS = .5f;
    /** What the Sequence gap can make of it: SequenceGap.scale, between these. */
    public static double EDICT_GAP_LEAST = .5, EDICT_GAP_MOST = 1.3;

    // What each Then does (EdictThens; its tooltips say the lengths and hearts in words).

    /** Hurt: so much, and this share of its max health besides, that at most. */
    public static float EDICT_HURT = 6, EDICT_HURT_SHARE = .06f, EDICT_HURT_MOST = 14;
    /** Thrown back: blocks a tick away and up (a boss half), and the damage to what can't be moved. */
    public static double EDICT_THROW = 1.4, EDICT_THROW_UP = .45;
    public static float EDICT_THROW_INSTEAD = 8;
    /** Silenced, slowed (and how much: III), kept from doing it again: ticks. A boss half of it, a player 70%. */
    public static int EDICT_SILENCE_TICKS = 120, EDICT_SLOW_TICKS = 160, EDICT_SLOW = 2, EDICT_BAN_TICKS = 200;
    /** ...and a boss that a law, anybody's, silenced or kept from something is held by none again for so long, or it would hardly ever land a second blow. */
    public static int EDICT_HOLDS_BOSS_EVERY = 240;
    /** Healed: health, and no creature by laws more than once in so long (ticks), however many of them say so. */
    public static float EDICT_HEAL = 6;
    public static int EDICT_HEAL_EVERY = 40;
    /** Threads given up. */
    public static int EDICT_THREADS = 1;
    /** Ill luck: levels of Misfortune and how long they last (ticks), Hex, and the most of each that laws can bring somebody to. */
    public static int EDICT_MISFORTUNE = 2, EDICT_MISFORTUNE_TICKS = 600, EDICT_MISFORTUNE_MOST = 6;
    public static double EDICT_HEX = 12, EDICT_HEX_MOST = 100;
    /** Good luck: Fortune and Luck, and the most of each that laws can bring somebody to. */
    public static double EDICT_FORTUNE = 1, EDICT_FORTUNE_MOST = 6, EDICT_LUCK = 8, EDICT_LUCK_MOST = 100;
    /** Lightning: how long after the breach (ticks), its damage, and how long it burns (seconds; the bearer's own side not at all). */
    public static int EDICT_BOLT_TICKS = 10, EDICT_BOLT_BURNS = 3;
    public static float EDICT_BOLT = 14;

    /** How often a bearer's laws look round for who is there (ticks), how many they look for along a line of sight each time... */
    public static int EDICT_BEAT = 10, EDICT_LOOKS = 12;
    /** ...how many breaches they answer in one tick (the rest wait for the next), and how many can wait; past that they go unanswered. */
    public static int EDICT_ANSWERS = 16, EDICT_WAITING = 160;
    // (end of part 5)

    // =========================
    // Part 6: escaping death
    // =========================

    /** False Death: unseen and quick for so long, or until you strike (times power: half again as long for the Pathway)... */
    public static int FALSE_DEATH_SECONDS = 15;
    /** ...and its own wait. The body lies for a minute, so the next one comes when the last is gone. */
    public static int FALSE_DEATH_EVERY_SECONDS = 60;
    /** Prepared Death: its wait, and the share of your max health you stand up with (times power: a sixth from the bag). */
    public static int PREPARED_DEATH_EVERY_SECONDS = 300;
    public static float PREPARED_DEATH_HEALTH = 1f / 3;
    /** Unseen after it for so long, or until you strike (times power). As the Pathway's own. */
    public static int PREPARED_DEATH_UNSEEN_SECONDS = 6;
    /** The Fork: a marked moment can be gone back to for so long (times power). */
    public static int FORK_SECONDS = 10;
    /** The next moment can be marked so long after the last was... */
    public static int FORK_EVERY_SECONDS = 60;
    /** ...and a killing blow takes the fork by itself once in so long. */
    public static int FORK_DEATH_EVERY_SECONDS = 300;
    /** A second press sooner than this after the first is the same press: a held key repeats itself (ticks). */
    public static int FORK_LEAST_TICKS = 10;
    /** Eternal Life: its wait, how long you are out of the world, and the share of your max health you come back with (times power). */
    public static int ETERNAL_LIFE_EVERY_SECONDS = 1200, ETERNAL_LIFE_AWAY_SECONDS = 10;
    public static float ETERNAL_LIFE_HEALTH = .5f;
    /** The anchor of your fate shows itself to you this near. */
    public static double ANCHOR_SEEN_RANGE = 32;
    // (end of part 6)

    // =========================
    // Part 7: music and bending
    // =========================

    /** What part 7 does to a foe is this much stronger for each thread held of it (its music; not swaps or words). */
    public static float MUSIC_PER_THREAD = .1f;

    /** Fate Symphony: how long R is held, and when the two phrases before the end come (ticks). */
    public static int SYMPHONY_TICKS = 60;
    public static int[] SYMPHONY_PHRASES = {20, 40};
    /** How far off the creature can be when it begins, and how far it can get before the music loses it. */
    public static double SYMPHONY_RANGE = 24, SYMPHONY_LOSES = 32;
    /** How much slower they walk while they play, and one blow for this share of their health that breaks it off. */
    public static float SYMPHONY_SLOW = .35f, SYMPHONY_BROKEN_BY = .2f;
    /** A phrase: its damage, and how strong the one fate it wakes is. Let go after one: this much of the whole. */
    public static float PHRASE_DAMAGE = 3, PHRASE_STRENGTH = .5f, LAST_CHORD = .5f;
    /** Fates that wait in it and wake at the end, and the threads it gives up. */
    public static int SYMPHONY_FATES = 2, SYMPHONY_GATHERS = 1;
    /** The wounded (below this share of their health): so much damage, and this share of all the health they miss... */
    public static float SYMPHONY_WOUNDED = .7f, SYMPHONY_DAMAGE = 15, SYMPHONY_MISSING = .5f;
    /** ...but never more than this share of a boss's full health, or of a player's, for one play. */
    public static float SYMPHONY_BOSS_SHARE = .08f, SYMPHONY_PLAYER_SHARE = .35f;
    /** Harmful effects: one level more up to this one (5: V), and this share of their time on top, up to so many ticks in all. */
    public static int SYMPHONY_LEVEL_MOST = 5, SYMPHONY_LONGEST = 1200;
    public static float SYMPHONY_LONGER = .5f;
    /** The others: this much Misfortune, up to so much in all, or their mind slips. */
    public static int SYMPHONY_BAD_LUCK = 3, SYMPHONY_BAD_LUCK_MOST = 10;
    public static int SYMPHONY_EVERY_SECONDS = 15;

    /** Words of Fate: how far they carry, how long the creature stands frozen (ticks), and how long the bearer is silent after them. */
    public static double WORDS_RANGE = 24;
    public static int WORDS_HOLD = 100, WORDS_SILENCE = 400;

    /** Fatebender: its reach, the share of health a boss or a player can win or lose by it, and what the bearer always keeps (health points). */
    public static double BENDER_RANGE = 24;
    public static float BENDER_GREAT_SHARE = .15f, BENDER_KEEPS = 4;
    /** Its price is BACKLASH_SWAP and DEBT_SWAP (part 10), taken after the swap. When there is less health than that, so much is owed on top. */
    public static float BENDER_OWED = 6;
    public static int BENDER_EVERY_SECONDS = 45;

    /** Grand Symphony: when its movements come (the last one is the crescendo, and then it is over), how far it reaches, and whom it plays for at most. */
    public static int[] GRAND_MOVEMENTS = {40, 100, 160, 240};
    public static double GRAND_RADIUS = 24;
    public static int GRAND_FOES_MOST = 32;
    public static float GRAND_SLOW = .15f, GRAND_BROKEN_BY = .25f;
    /** For each movement: damage to every foe, and how many of the fates that wait in it wake. */
    public static float[] GRAND_DAMAGE = {5, 8, 12, 30};
    public static int[] GRAND_FATES = {1, 1, 2, 4};
    /** The Gatherer leads: threads from each foe, and what friends and the bearer are healed by. */
    public static int[] GRAND_THREADS = {1, 1, 1, 2};
    public static float[] GRAND_HEALS = {3, 3, 3, 8};
    /** The Weaver leads: on how many foes a random weave is laid. */
    public static int[] GRAND_WEAVES = {2, 2, 3, 5};
    /** The Judge leads: this share of the movement's damage goes past armour (one blessing of each foe is cut too), and takes at most this share of a boss's health. */
    public static float GRAND_PAST_ARMOUR = .5f, GRAND_JUDGE_BOSS_SHARE = .03f;
    public static int GRAND_EVERY_SECONDS = 60;

    /** New Fate: how long the chosen future is lived (ticks). */
    public static int NEW_FATE_TICKS = 2400, NEW_FATE_EVERY_SECONDS = 240;
    // (end of part 7)

    // =========================
    // Part 8: judgement
    // =========================

    /** The Judge ends what is below this share of its health, and a boss that was already worn down below that. */
    public static float ENDS_BELOW = .1f, ENDS_BOSS_BELOW = .04f;
    /** Her free blade: so much of each blow goes past armour. This and ENDS_BELOW grow with each round of the Turning. */
    public static float HAND_PAST_ARMOUR = .5f;
    /** A stroke of its own (an edict broken three times): past armour; a boss loses at most this share of its full health... */
    public static float STROKE_DAMAGE = 60, STROKE_BOSS_SHARE = .12f;
    /** ...and that only once in so long, whoever strikes: until then this share (or a law it keeps breaking would end any boss). */
    public static float STROKE_BOSS_AGAIN = .02f;
    public static int STROKE_BOSS_EVERY_SECONDS = 20;
    /** Blade of Fate: past armour, so much more for each thread you hold of it, and what a boss loses at most. */
    public static float BLADE_DAMAGE = 80, BLADE_PER_THREAD = .1f, BLADE_BOSS_SHARE = .12f;
    public static double BLADE_RANGE = 24;
    public static int BLADE_NO_HEAL_SECONDS = 10, BLADE_EVERY_SECONDS = 25;
    /** The Last Edict: so many threads must be held of whose end is named (and are used up), how often, and what a boss loses instead of dying. */
    public static int LAST_EDICT_THREADS = 5, LAST_EDICT_EVERY_SECONDS = 600;
    public static float LAST_EDICT_BOSS_SHARE = .3f;
    // (end of part 8)

    // =========================
    // Part 10: downsides and prices
    // =========================

    /** Fate Debt (0 to 100), what each adds: a weave, a swap of fates, a web, a law spoken, a Symphony. Dormant: half. */
    public static float DEBT_WEAVE = 6, DEBT_SWAP = 12, DEBT_WEB = 10, DEBT_LAW = 8, DEBT_SYMPHONY = 8;
    /** Unsealed, all of it grows so many times as fast. */
    public static float DEBT_UNSEALED = 2;
    /** Full: so long until Fate collects, and the seconds left at which it warns. It counts only while the spindle is in hand. */
    public static int COLLECTS_AFTER_SECONDS = 60;
    public static final int[] COLLECTS_WARNS_AT = {30, 10};
    /** What is still added to a full debt brings Fate this many seconds nearer for each point of it, or a full debt would make everything free. */
    public static float COLLECTS_HURRIED = .5f;
    /** Paid back under this share of a full debt, Fate goes away. Above it, it only waits, or one zombie a minute would hold it off for ever. */
    public static float COLLECTS_FORGOTTEN = .75f;
    /** Fate collects: this share of max health, but never the last so many health points... */
    public static float COLLECTED_SHARE = .6f, COLLECTED_LEAVES = 2;
    /** ...Wither (I) and a fate that runs wrong for so long, and this share of the debt is left. */
    public static int COLLECTED_WITHER_SECONDS = 10, COLLECTED_WRONG_SECONDS = 30;
    public static float COLLECTED_DEBT_LEFT = .5f;
    /** What a kill pays back: so much for each 20 max health of a plain enemy, at least and at most this. */
    public static float KILL_PAYS = 3, KILL_PAYS_LEAST = 1, KILL_PAYS_MOST = 15;
    /** Plain enemies pay no more than this in a minute, all together, or a mob farm would pay any debt. */
    public static float KILL_PAYS_PLAIN_MINUTE = 20;
    /** A Beyonder: weaker than you, near your own Sequence or stronger, and so much more for each Sequence it stood above you. A boss, and the most. */
    public static float KILL_PAYS_WEAKER = 8, KILL_PAYS_EQUAL = 30, KILL_PAYS_ABOVE = 6, KILL_PAYS_BOSS = 60;
    /** "Near": no more than so many Sequences weaker. */
    public static int KILL_NEAR_SEQUENCES = 1;
    /** A full night's sleep with the spindle put away pays this; a death leaves this share. */
    public static float NIGHT_PAYS = 50, DEATH_LEAVES_DEBT = .5f;

    /** Fate's Backlash: the health a weave, a swap and a web cost (before Backlash.costFor). Dormant: half. */
    public static float BACKLASH_WEAVE = 3, BACKLASH_SWAP = 4, BACKLASH_WEB = 4;
    /** So many times as much for a boss, and up to so much more again the further off (none within NEAR blocks, all of it from FAR). */
    public static float BACKLASH_BOSS = 2, BACKLASH_FAR_MORE = .5f;
    public static double BACKLASH_NEAR = 12, BACKLASH_FAR = 32;
    /** It never takes the last so much health, and leaves Wither I for so long, which can't kill either. */
    public static float BACKLASH_LEAVES = 1;
    public static int BACKLASH_WITHER_SECONDS = 4;
    /** Torn threads, unsealed: max health lost with each price paid, and the least max health left. */
    public static float TORN_PER_PRICE = 1, TORN_LEAVES = 10;

    /** Blind Musician: the world goes dark every so many seconds (at least, at most), for so long. Dormant they count at half speed. */
    public static int BLIND_LEAST_SECONDS = 60, BLIND_MOST_SECONDS = 150, BLIND_SECONDS = 4;
    /** How far they still see in it, and never so soon after the spindle was unsealed, sealed or picked up. */
    public static double BLIND_SEES = 3;
    public static int BLIND_NOT_WITHIN_SECONDS = 10;

    /** Eyeless, unsealed, while the Weaver leads: past so many blocks (dormant: twice as many) only outlines, and those up to here. */
    public static double EYELESS_SEES = 16, EYELESS_OUTLINES = 48;

    /** Fate notices, unsealed: from this share of a full debt on a Fated Hunter comes every so many seconds (dormant: at half speed)... */
    public static float HUNTER_FROM = .5f;
    public static int HUNTER_LEAST_SECONDS = 180, HUNTER_MOST_SECONDS = 360;
    /** ...never so soon after the spindle was unsealed or picked up, nor after a boss joined the fight within so many blocks. */
    public static int HUNTER_NOT_WITHIN_SECONDS = 30, HUNTER_BOSS_SECONDS = 60;
    public static double HUNTER_BOSS_REACH = 48;
    /** It steps out so far from them. */
    public static double HUNTER_NEAR = 16, HUNTER_FAR = 24;
    /** It leaves after so long, after so long without the spindle, or when the debt is under this share. */
    public static int HUNTER_STAYS_SECONDS = 180, HUNTER_LOSES_SECONDS = 10;
    public static float HUNTER_LEAVES_UNDER = .25f;
    /** Its Sequence is the bearer's, but never stronger than the first; for a bearer without a Pathway 9 to the second, by their health. */
    public static int HUNTER_STRONGEST = 2, HUNTER_PLAIN_STRONGEST = 7;
    /** Its health at Sequence 9, and so much more for each Sequence above (never a boss's). What its death pays back of the debt. */
    public static float HUNTER_HEALTH = 40, HUNTER_HEALTH_MORE = 15, HUNTER_PAYS = 35;
    // (end of part 10)
}
