package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import java.util.List;

/**
 * Every number of The Last Hourglass in one place, one section for each part (docs/LAST_HOURGLASS_TUNING.md, part 10,
 * lists them for players). Plain statics, not final, so a game test or a quick balance experiment can change one and
 * put it back. Read them where they are used, times LastHourglass.power(player) where strength matters.
 * The first values are the ones of the plan; each part owns its section and adds what it needs.
 */
public final class HourglassTuning {
    private HourglassTuning() {}

    // =========================
    // Part 1: core
    // =========================

    /** Effects at full strength in either hand, half anywhere else on you. */
    public static float AWAKE_POWER = 1f, CARRIED_POWER = .5f;
    /** Seconds after the last blow before the glass can be sealed again. */
    public static int SEAL_CALM_SECONDS = 30;
    /** A fight is over this long after its last blow (HourglassFoes.inFight, fightTicks). */
    public static int FIGHT_MEMORY_SECONDS = 10;
    // (end of part 1)

    // =========================
    // Part 2: Living Sand, Changing Sand
    // =========================

    public static int SAND_SYMPTOMS = 4, SAND_SYMPTOMS_UNSEALED = 8;
    /** A Second Law player spreads their own Strain, this much stronger. */
    public static float OWN_STRAIN = 1.5f;
    /**
     * The glass's own disease, for a bearer of any other Pathway or none: these symptoms (second_law/Trait ids), the first
     * SAND_SYMPTOMS of them while it is sealed. Fever is the toll. Sores make every blow hurt more and spread it to whoever
     * stands beside the victim. Cough stops them, for sand in the lungs. Delirium turns a pack's blows on each other, and a
     * sick one's blow infects too.
     * Unsealed it has the first SAND_SYMPTOMS_UNSEALED: Fatigue, Laziness and Obesity slow blows and feet, Necrosis turns half
     * of any healing that One Way did not stop into harm. Then one with each Hour, worse each time: Brittle Blood at Noon
     * (falls and critical hits tear 8% of max health), Degeneracy at Dusk (it forgets whom it hunts and leaves its pack),
     * Failing Mind at Midnight (one ability is gone).
     * Left out on purpose: Senescence (max health gone for good, longer than the glass is there), Short Course (three times the
     * pace would end each illness early), Tumours (they burst after the glass is gone) and everything that needs a sample.
     */
    public static List<String> SAND_ORDER = List.of("fever", "sores", "cough", "delirium",
            "fatigue", "necrosis", "laziness", "obesity", "brittle_blood", "degeneracy", "failing_mind");
    /**
     * What of the above never shows in a boss: the three that the Hours add. (Balance pass: a boss had them too. From Noon each
     * critical hit tore 8% of its max health, 16% in Crisis, every 2 s, so any boss was down to 30% within 20 s; Degeneracy made it forget
     * its enemy half the time; Failing Mind stopped every skull of the Wither.) A Second Law player's own symptoms always show.
     */
    public static List<String> SAND_NOT_IN_BOSSES = List.of("brittle_blood", "degeneracy", "failing_mind");
    /** The bearer can be without the glass this long before its own disease leaves everyone (ticks). */
    public static int SAND_GRACE_TICKS = 40;
    /** Changing Sand: a sick enemy infects within this many blocks, once a second (half as far dormant), up to WIND_RANGE from the bearer. */
    public static double WIND_REACH = 4, WIND_RANGE = 24;
    /** The wind looks along at most so many lines of sight a second. */
    public static int WIND_LOOKS = 64;
    // (end of part 2)

    // =========================
    // Part 3: the Hours, Long Fight, No Outcome, River's Pace, Obsolete
    // =========================

    /** Seconds of fight at which each Hour begins, and how long out of a fight before the count begins anew. */
    public static int NOON_AT = 20, DUSK_AT = 60, MIDNIGHT_AT = 120, HOURS_FORGET_SECONDS = 30;
    /** One foe's own count (Long Fight) is lost after this long without a blow between you and without it hunting you. */
    public static int FOE_FORGET_SECONDS = 15;
    /** A blow counts for the Hours up to this far away; a mob that hunts you up to this far in sight, this near in any case. */
    public static double HOURS_REACH = 48, HOURS_HUNT_RANGE = 24, HOURS_HUNT_CLOSE = 5;
    /** Long Fight: seconds fought before a foe slows, its gear rusts, Old Age starts. */
    public static int LONG_SLOWS_AT = 20, LONG_RUSTS_AT = 40, LONG_OLD_AGE_AT = 60;
    /** The slowed foe keeps this share of its speed (a boss loses half as much). */
    public static double LONG_SLOW = .7;
    /** Rust takes this share of a foe's armour and of the damage it deals, all of it after so many seconds of rust (a boss half as much). */
    public static float RUST_ARMOR = .4f, RUST_BLOWS = .25f;
    public static int RUST_FULL_SECONDS = 20;
    /** Each second a piece of a mob's gear loses this share of its whole durability (it never breaks, and comes back)... */
    public static float RUST_GEAR = .02f;
    /** ...and one of a player's this share, up to so much of it in one fight (it never breaks, and does not come back). */
    public static float RUST_PLAYER_GEAR = .005f, RUST_PLAYER_MOST = .1f;
    /** Seconds before Long Fight can bring Old Age on the same foe again. */
    public static int LONG_OLD_AGE_AGAIN = 180;
    /** One roll for each cast; half of it asleep, less against a higher Sequence (SequenceGap). */
    public static float NO_OUTCOME_CHANCE = .15f;
    /** River's Pace: how far it reaches, and the chance each second that an enemy stumbles (a boss and a higher Sequence half). */
    public static double RIVER_RADIUS = 20;
    public static float RIVER_STUMBLES = .3f;
    /** River's Pace: shots at you keep this share of their speed. */
    public static float RIVER_SHOT_SPEED = 1 / 3f;
    /** ...if they fly at you at least this straight (1: at your middle; .8: 37 degrees off). */
    public static double RIVER_SHOT_AIM = .8;
    /** Obsolete: used this many times, it stops working on you for this long. */
    public static int OBSOLETE_AFTER = 3, OBSOLETE_SECONDS = 60;
    /** ...but this much of it still gets through from a boss, or this much for each Sequence it stands above you, up to the last. */
    public static float OBSOLETE_BOSS = .3f, OBSOLETE_GAP = .15f, OBSOLETE_GAP_MOST = .75f;
    // (end of part 3)

    // =========================
    // Part 4: Entropy, One Way, HourglassRot, Ash Desert
    // =========================

    /** Entropy: Rot for each act of an enemy this near. From the inventory the reach is the same and the Rot half. */
    public static double ENTROPY_RANGE = 24;
    public static float ENTROPY_ROT = 2;
    /** A cast and its blow, or many hits at once, are one act: at most one in so many ticks for each enemy. */
    public static int ENTROPY_ONCE_IN = 10;
    /** One Way: enemies this near are held (half as far from the inventory). */
    public static double ONE_WAY_RANGE = 16;
    /** Only a power of a stronger Sequence than this, and than the holder's own, turns an enemy back in spite of it. */
    public static int ONE_WAY_RANK = 1;
    /** Ash Desert: how far the ground turns, and the Rot each second for an enemy that stands on it. */
    public static double ASH_RADIUS = 24;
    public static float ASH_ROT = 1;
    /** How long ground stays ash after it was last held there (ticks; it is held anew at least every 7 s): 20 to 28 s after they are gone. */
    public static int ASH_BACK = 560;
    /** Places looked at and blocks turned in one tick, the nearest first. */
    public static int ASH_LOOKS = 60, ASH_BLOCKS = 12;
    /** It is looked for this far above and below the holder's feet. */
    public static int ASH_UP = 6, ASH_DOWN = 8;
    /** Conjured things and summons wear this many times as fast as in the Second Law Pathway's Decline (5% a second). */
    public static float ASH_WEAR = 1;
    // (end of part 4)

    // =========================
    // Part 5: Pending Approval, Passed Down, Equilibrium, Great Equilibrium
    // =========================

    /** Pending Approval: a big hit lands this much later (times power: dormant, half as long to get away). */
    public static int FILED_TICKS = 60;
    /**
     * A filed hit never lands if you have moved this far. (Was 6: 1.1 s of sprinting out of the 3 s, so hardly any landed. 10
     * is 1.8 s; dormant, with 1.5 s, it takes sprinting in jumps or a dash.)
     */
    public static double FILED_DODGE_BLOCKS = 10;
    /** Big: at least this much and at least this share of your max health, as it was struck (before armour). */
    public static float FILED_FLOOR = 8, FILED_SHARE = .3f;
    /** Passed Down: this share of a filed hit (times power) lands on the sickest enemy within this many blocks. */
    public static float PASSED_DOWN_SHARE = .5f;
    public static double PASSED_DOWN_RANGE = 24;
    /** ... a boss loses at most this share of its max health to one of them, and never its last health point. */
    public static float PASSED_DOWN_BOSS = .08f;

    public static float EQUILIBRIUM_BELOW = .4f;
    public static int EQUILIBRIUM_EVERY_SECONDS = 60;
    public static double EQUILIBRIUM_RADIUS = 16;
    /** It takes this long, in ten steps. */
    public static int EQUILIBRIUM_TICKS = 20;
    /** It waits rather than be spent on less than this share of your max health (times power). */
    public static float EQUILIBRIUM_LEAST = .05f;
    /** Great Equilibrium: what you get of an effect you lacked, at most: its level (1: II) and for how long (times power). */
    public static int GREAT_EFFECT_AMPLIFIER = 1, GREAT_EFFECT_SECONDS = 30;
    // (end of part 5)

    // =========================
    // Part 6: One Virus, Sand Selves
    // =========================

    /** One Virus: once in so long, out of someone sick this near, with this share of your max health (times power). */
    public static int ONE_VIRUS_EVERY_SECONDS = 300;
    public static double ONE_VIRUS_RANGE = 64;
    public static float ONE_VIRUS_HEALTH = .5f;
    /** Sand Selves: one for every so many new infections, at most so many. */
    public static int SELF_EVERY_INFECTIONS = 10, SELVES_MOST = 3;
    /** The same creature counts as a new infection again only after this long. */
    public static int SELF_SAME_AGAIN_SECONDS = 60;
    /** What a Self has of your max health and of your attack damage. Your armour it has in full. */
    public static float SELF_HEALTH = .4f, SELF_DAMAGE = .5f;
    /** Further from you than this it steps up beside you. */
    public static double SELF_STRAYS = 40;
    /** The hourglass out of your hands for this long (but still on you): they crumble. */
    public static int SELVES_AWAY_SECONDS = 5;
    // (end of part 6)

    // =========================
    // Part 7: Outbreak, Collapse, Hollow Leader, Sand Husks
    // =========================

    /** Outbreak: this many sick enemies within reach, this often (dormant: half as often). */
    public static int OUTBREAK_SICK = 4, OUTBREAK_EVERY_SECONDS = 30;
    public static double OUTBREAK_REACH = 16;
    /** Collapse: a pack is sick when this share of those left is; they turn on each other for so long (dormant: half). */
    public static float COLLAPSE_SICK_SHARE = .5f;
    public static int COLLAPSE_SECONDS = 15;
    /** Hollow Leader: how long it fights for you (dormant: half), and how near it must be. */
    public static int HOLLOW_LEADER_SECONDS = 15;
    public static double HOLLOW_REACH = 24;
    /** "Now and then": a random wait between these in a fight, and how soon it looks again when it found nobody. */
    public static int HOLLOW_EVERY_LEAST = 25, HOLLOW_EVERY_MOST = 45, HOLLOW_RETRY_SECONDS = 5;
    /** Sand Husks: at most so many, each for so long (dormant: half as many get up, for half as long). */
    public static int HUSKS_MOST = 6, HUSK_SECONDS = 60;
    /** Ticks after the death it gets up: after everyone else who raises the dead has had their turn. */
    public static int HUSK_RISES_AFTER = 30;
    /** Its health: this share of what it had alive, never less than so much. */
    public static float HUSK_HEALTH = .6f, HUSK_HEALTH_LEAST = 6;
    /** The chance that a blow of its infects (times the power). */
    public static float HUSK_INFECTS = 1;
    // (end of part 7)

    // =========================
    // Part 8: Small and Great Ragnarok, Certain Death
    // =========================

    /** Ragnarok comes below this share of your health, with so many enemies this near, once in so long. */
    public static float RAGNAROK_BELOW = .25f;
    public static int RAGNAROK_FOES = 5, RAGNAROK_EVERY_SECONDS = 600;
    public static double RAGNAROK_CALL_RANGE = 16;
    public static int SMALL_SECONDS = 15, GREAT_SECONDS = 30;
    public static double SMALL_RADIUS = 24, GREAT_RADIUS = 48;
    /** Rot in its first and in its last second, rising evenly: about 30 in all in the small one, about 60 in the great one. */
    public static float RAGNAROK_ROT_FIRST = 1, RAGNAROK_ROT_LAST = 3;
    /** At the end everyone at this much Rot dies. */
    public static float RAGNAROK_ROT = 75;
    /** A boss loses this share of its Rot, in percent of its max health, instead. Never below 1 health. */
    public static float RAGNAROK_BOSS_SHARE = .5f;
    /** Falling ash round everyone inside, in its first second and in its last (flakes a second). */
    public static int RAGNAROK_ASH_FIRST = 2, RAGNAROK_ASH_LAST = 14;
    /** Certain Death: ready after so long without landing a blow. */
    public static int CERTAIN_DEATH_AFTER_SECONDS = 10;
    /** A swing at the air finds the nearest foe this near and no further than so many degrees from where you look. */
    public static double CERTAIN_DEATH_REACH = 6, CERTAIN_DEATH_ANGLE = 30;
    /** What an ability of yours does counts as a blow landed for so long after the cast (ticks); what wears on by itself never does. */
    public static int CERTAIN_DEATH_CAST_TICKS = 40;
    /**
     * Certain Death touches the same boss once in so long; until then a blow at it is a plain one. (Balance pass: every 10 s, as
     * for anyone. 8% and Dying's 15% of its max health each time left a boss of any size its last point after 45 s of standing back.)
     */
    public static int CERTAIN_DEATH_BOSS_EVERY_SECONDS = 60;
    // (end of part 8)

    // =========================
    // Part 9: looks and sounds
    // =========================

    // (end of part 9)

    // =========================
    // Part 10: downsides and unsealed prices
    // =========================

    /** One Way holds you too: no natural healing while an enemy is this near. */
    public static double NO_HEALING_RANGE = 16;
    /** Slow start: this much less damage in the first seconds of a fight. */
    public static float SLOW_START_LESS = .3f;
    public static int SLOW_START_SECONDS = 10;
    /** Aging: Rot for each minute of fighting, and at each new Hour while unsealed. */
    public static float AGING_PER_MINUTE = 1, AGING_PER_HOUR = 5;
    /** Rot from the downsides never goes past this, so it never kills by itself. */
    public static float AGING_STOPS_AT = 70;
    /** Everything decays: seconds between one food item rotting and the next (twice that when dormant). */
    public static int FOOD_ROTS_SECONDS = 60;
    /** Gear used in a fight wears this much again on top (1: twice as fast). Never breaks by it. */
    public static float GEAR_WEARS_MORE = 1;
    /** Lost for good: health points lost per save, and the least max health left. */
    public static float LOST_PER_SAVE = 2, LOST_LEAVES = 10;
    /** Unsealed, golden apples still heal this share. */
    public static float GOLDEN_APPLE_SHARE = .5f;
    /** How long the healing of a golden apple and of an enchanted one lasts (their own Regeneration, in seconds). */
    public static int GOLDEN_APPLE_SECONDS = 5, ENCHANTED_APPLE_SECONDS = 20;
    // (end of part 10)
}
