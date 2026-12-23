package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.death;

import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityGuide.Card;
import net.lukario.circleofinevitability.menu.AbilityGuide.Gesture;
import net.lukario.circleofinevitability.menu.AbilityWheel;

import java.util.ArrayList;
import java.util.List;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.death.DeathPathway.*;
import static net.lukario.circleofinevitability.menu.AbilityGuide.Gesture.*;

/**
 * The Death Pathway's field guide (/sequence opens it). Every number comes from the ability classes' constants, so a
 * retune shows here by itself.
 *
 * A wheel entry's summary is its .description(...) hover text; its details come from details(key) below. A new entry
 * with no line in details() still gets a card (its description and cost), so adding one never breaks the guide.
 */
public final class DeathPathwayGuide {

    private static final String WHEEL_RULE = " No cooldowns: you pay only the entry's cost.";
    private static final String RECAST = "Fire your last pick from this wheel without opening it. With no pick yet, the wheel opens.";

    private DeathPathwayGuide() {}

    public static AbilityGuide guide() {
        List<Card> cards = new ArrayList<>();

        // Key 1: Sight
        cards.add(slot("Spirit Vision", DeathPathwayFx.WHEEL_SPIRIT_VISION, 1, PRESS,
                DeathPathwaySight.VISION_SEQUENCE, DeathPathwaySight.VISION_COST,
                "See the spirit world: the living, the undead and spirits show through walls.",
                "For " + s(DeathPathwaySight.VISION_TICKS) + "s everything within " + b(DeathPathwaySight.VISION_RANGE)
                        + " blocks shows as a pale outline. Evil and undead glow sickly green. Reach " + b(DeathPathwaySight.VISION_RANGE_MEDIUM)
                        + " at Spirit Medium (7), where the hidden within " + b(DeathPathwaySight.VISION_PULL) + " are pulled out of hiding, and "
                        + b(DeathPathwaySight.VISION_RANGE_UNDYING) + " at Undying (4)."));
        cards.add(slot("Eye of Death", DeathPathwayFx.WHEEL_EYE_OF_DEATH, 1, SNEAK,
                DeathPathwaySight.EYE_SEQUENCE, DeathPathwaySight.EYE_COST,
                "Read the enemy you look at and find where its life is weakest.",
                "For " + s(DeathPathwaySight.EYE_TICKS) + "s, the enemy you look at within " + b(DeathPathwaySight.EYE_RANGE)
                        + " blocks is read in chat and your ability hits on it deal " + pct(DeathPathwaySight.EYE_BONUS) + " more, "
                        + pct(DeathPathwaySight.EYE_BONUS_DEAD) + " on undead, spirits and rampagers. The read goes deeper and the reach grows to "
                        + b(DeathPathwaySight.EYE_RANGE_MEDIUM) + " at Spirit Medium (7) and " + b(DeathPathwaySight.EYE_RANGE_UNDYING) + " at Undying (4)."));

        // Keys 2-7: a plain press fires the last pick, sneaking opens the wheel
        wheelKey(cards, "Spirit Channeling", DeathPathwayFx.WHEEL_GRASPING_SPIRITS, 2, GRAVEDIGGER, SPIRITS,
                "Call the spirits of the dead to hold, watch, freeze, drown and guard.");
        wheelKey(cards, "The Dead", DeathPathwayFx.WHEEL_RESURRECTION, 3, SPIRIT_GUIDE, DEAD,
                "Raise the dead, take their spirits and wither the living.");
        wheelKey(cards, "Underworld", DeathPathwayFx.WHEEL_DOOR_TO_THE_UNDERWORLD, 4, GATEKEEPER, UNDERWORLD,
                "Open the Door, keep your servants inside you, seal and step through the Spirit World.");
        wheelKey(cards, "Body of the Dead", DeathPathwayFx.WHEEL_ZOMBIE_DISGUISE, 5, SPIRIT_MEDIUM, BODY,
                "Wear the bodies of the dead: disguise, spirit body, a second life, the Feathered Serpent.");
        wheelKey(cards, "Death", DeathPathwayFx.WHEEL_FERRYMANS_GAZE, 6, FERRYMAN, DEATH_WHEEL,
                "The Ferryman's and the Death Consul's powers: Death's gaze, touch, boat, nation and flame.");
        wheelKey(cards, "Pale Emperor", DeathPathwayFx.WHEEL_DEATH_DECREE, 7, PALE_EMPEROR, SOVEREIGN,
                "Death itself: decrees, the Pale World, sleep that does not end and the Cycle of Reincarnation.");

        wheel(cards, "Spirits", 2, SPIRITS);
        wheel(cards, "Dead", 3, DEAD);
        wheel(cards, "Underworld", 4, UNDERWORLD);
        wheel(cards, "Body", 5, BODY);
        wheel(cards, "Death", 6, DEATH_WHEEL);
        wheel(cards, "Emperor", 7, SOVEREIGN);

        // Passives
        cards.add(passive("Gloom & Knowledge", DeathPathwayFx.WHEEL_ZOMBIE_DISGUISE, CORPSE_COLLECTOR,
                "The dead leave you be, and you know how to hurt them.",
                "Wither and freezing cannot hurt you. Undead mobs and spirits do not target you unless you hit them. "
                        + "Undead and spirits take " + pct(UNDEAD_KNOWLEDGE - 1f) + " more from you."));
        cards.add(passive("Aversion to Light", DeathPathwayFx.WHEEL_PALE_WORLD, CORPSE_COLLECTOR,
                "Light that burns the undead burns you too.",
                "You count as undead for every power that burns evil and the undead, and abilities cost "
                        + pct(DAYLIGHT_COST - 1f) + " more under open daylight. It ends at Ferryman (3)."));
        cards.add(passive("Strong Body", DeathPathwayFx.WHEEL_SPIRIT_BODY, GRAVEDIGGER,
                "Strength I and Speed I.", "Kept up while you follow this pathway, from Gravedigger (8)."));
        cards.add(passive("Spirit Affinity & Perception", DeathPathwayFx.WHEEL_SPIRIT_VISION, SPIRIT_MEDIUM,
                "Natural spirits are on your side and no one hides near you.",
                "Spirit mobs count as your allies. Hidden enemies within " + b(PERCEPTION_RANGE) + " blocks cannot stay hidden."));
        cards.add(passive("The Legion", DeathPathwayFx.WHEEL_RESURRECTION, SPIRIT_GUIDE,
                "Everything you raise, take or call serves in one Legion.",
                "Its cap by Sequence: " + LEGION_CAP[6] + " at 6, " + LEGION_CAP[5] + " at 5, " + LEGION_CAP[4] + " at 4, "
                        + LEGION_CAP[3] + " at 3, " + LEGION_CAP[2] + " at 2, " + LEGION_CAP[1] + " at 1 and " + LEGION_CAP[0]
                        + " at 0. Over the cap the servant with the least time left goes. Servants fight what you hit and what hits you. "
                        + "A higher Death Beyonder within " + b(REBEL_RANGE) + " blocks of a servant may turn it on you ("
                        + pct((float) REBEL_CHANCE) + " a second)."));
        cards.add(passive("Gatekeeper's Senses", DeathPathwayFx.WHEEL_DOOR_TO_THE_UNDERWORLD, GATEKEEPER,
                "Feel the hunt coming, and stand firm.",
                "A soft chime when something starts hunting you from out of sight. Resistance I and "
                        + pct((float) GATEKEEPER_KNOCKBACK) + " less knockback."));
        cards.add(passive("Undying", DeathPathwayFx.WHEEL_REINCARNATION, UNDYING,
                "A killing blow leaves you on one heart instead.",
                "Melee, arrows or a fall that would kill you leave you on one heart and cost " + pct(UNDYING_PRICE)
                        + " of your max spirituality, at most once every " + s(UNDYING_REST) + "s. If you cannot pay, you die. "
                        + "The void, magic and Purification are not softened."));
        cards.add(passive("Dead Man Walking", DeathPathwayFx.WHEEL_FERRY_ACROSS_THE_STYX, FERRYMAN,
                "Your body is already dead.",
                pct(DEAD_MAN_WALKING) + " less physical damage. Drowning, poison and suffocation cannot hurt you."));
        cards.add(passive("Enslavement", DeathPathwayFx.WHEEL_KING_OF_THE_DEAD, DEATH_CONSUL,
                "The undead obey and the lesser Death Beyonders bow.",
                "Undead mobs within " + b(UNDEAD_PEACE) + " blocks cannot attack you. Undead and Death Pathway Beyonders below Sequence 2 within "
                        + b(ENSLAVE_RANGE) + " are slowed and take " + pct(ENSLAVE_HURT - 1f) + " more from you. "
                        + "Your Legion cannot be turned by anyone below Sequence 1."));
        cards.add(passive("Sovereign of Spirits", DeathPathwayFx.WHEEL_FEATHER_SEAL, PALE_EMPEROR,
                "Color drains from whoever sees you.",
                "Living things within " + b(SOVEREIGN_RANGE) + " blocks that can see you gather Pallor, a level every "
                        + s(SOVEREIGN_EVERY) + "s up to " + SOVEREIGN_MOST + ". Pallor slows, weakens and makes casting dearer at each level."));
        cards.add(passive("Source of the Undead", DeathPathwayFx.WHEEL_CYCLE_OF_REINCARNATION, DEATH,
                "Every death near you feeds you.",
                "Anything that dies within " + b(SOURCE_RANGE) + " blocks returns " + pct(SOURCE_REFUND) + " of your max spirituality ("
                        + pct(SOURCE_BOSS_REFUND) + " for a boss) and its body can be raised for " + s(SOURCE_KEEP) + "s. Undead never attack you."));
        return new AbilityGuide(PATHWAY, cards);
    }

    // =========================
    // Wheel entries: the numbers behind each description
    // =========================

    private static String details(String key) {
        return switch (key) {
            // Spirit Channeling (2)
            case "grasping_spirits" -> "Reach " + b(DeathPathwaySpirits.GRASP_RANGE) + " blocks. Held " + s(DeathPathwaySpirits.GRASP_HOLD)
                    + "s, then slowed " + s(DeathPathwaySpirits.GRASP_SLOW) + "s." + LONGER;
            case "illusory_eye" -> "Aim up to " + b(DeathPathwaySpirits.EYE_RANGE) + " blocks. The eye sees " + b(DeathPathwaySpirits.EYE_SEES)
                    + " blocks round it for " + s(DeathPathwaySpirits.EYE_TICKS) + "s." + LONGER;
            case "frost_shadow" -> "For " + s(DeathPathwaySpirits.FROST_TICKS) + "s: enemies within " + b(DeathPathwaySpirits.FROST_RADIUS)
                    + " blocks are slowed and freeze, you take " + pct(DeathPathwaySpirits.FROST_CUT) + " less and gain "
                    + b(DeathPathwaySpirits.FROST_ABSORPTION) + " absorption, and your hits sweep a " + b(DeathPathwaySpirits.FROST_ARC)
                    + "-block arc for " + b(DeathPathwaySpirits.FROST_DAMAGE) + "." + LONGER;
            case "earth_spirit" -> "Costs " + b(DeathPathwaySpirits.EARTH_BLOOD) + " health as well. Aim up to " + b(DeathPathwaySpirits.EARTH_RANGE)
                    + " blocks; a " + b(DeathPathwaySpirits.EARTH_RADIUS) + "-block swamp for " + s(DeathPathwaySpirits.EARTH_TICKS) + "s." + LONGER;
            case "goddess_of_the_lake" -> "Aim up to " + b(DeathPathwaySpirits.LAKE_RANGE) + " blocks; a " + b(DeathPathwaySpirits.LAKE_RADIUS)
                    + "-block lake for " + s(DeathPathwaySpirits.LAKE_TICKS) + "s. Enemies on it for " + s(DeathPathwaySpirits.LAKE_FEAR_AFTER)
                    + "s grow afraid for " + s(DeathPathwaySpirits.LAKE_FEAR) + "s." + LONGER;
            case "pale_girl" -> "On you or an ally within " + b(DeathPathwaySpirits.GIRL_RANGE) + " blocks for " + s(DeathPathwaySpirits.GIRL_TICKS)
                    + "s. Attackers are chilled " + s(DeathPathwaySpirits.GIRL_CHILL) + "s." + LONGER;
            // The Dead (3)
            case "resurrection" -> "Raises the dead of the last " + s(DeathPathwayDead.RAISE_FRESH) + "s within " + b(DeathPathwayDead.RAISE_RANGE)
                    + " blocks. They serve " + s(SERVANT_TICKS) + "s, " + s(SERVANT_TICKS_UNDYING) + "s from Undying (4).";
            case "language_of_the_dead" -> "Reach " + b(DeathPathwayDead.LANGUAGE_RANGE) + " blocks, a " + s(DeathPathwayDead.CHANT) + "s chant. Takes mobs up to "
                    + b(DeathPathwayDead.TAKES) + " max health for " + s(DeathPathwayDead.TAKEN_TICKS) + "s. Anything stronger takes "
                    + b(DeathPathwayDead.LANGUAGE_DAMAGE) + ", is held " + s(DeathPathwayDead.LANGUAGE_HOLD) + "s and silenced "
                    + s(DeathPathwayDead.LANGUAGE_SILENCE) + "s. At Undying (4) the chant is " + s(DeathPathwayDead.CHANT_UNDYING) + "s and it takes up to "
                    + b(DeathPathwayDead.TAKES_UNDYING) + "; at Death Consul (2) lesser Death Beyonders are held twice as long.";
            case "spirit_swap" -> "Your servant within " + b(DeathPathwayDead.SWAP_RANGE) + " blocks; the swap holds " + s(DeathPathwayDead.SWAP_TICKS) + "s.";
            case "withering_wind" -> "A " + b(DeathPathwayDead.WIND_LENGTH) + "-block, " + b(DeathPathwayDead.WIND_ANGLE) + "° cone. Withered for "
                    + s(DeathPathwayDead.WIND_TICKS) + "s; things up to " + b(DeathPathwayDead.WIND_KILLS) + " max health crumble.";
            // Underworld (4)
            case "door_to_the_underworld" -> "Aim up to " + b(DeathPathwayUnderworld.DOOR_RANGE) + " blocks; pulls within " + b(DeathPathwayUnderworld.DOOR_RADIUS)
                    + " for " + s(DeathPathwayUnderworld.DOOR_TICKS) + "s. Mobs up to " + b(DeathPathwayUnderworld.DOOR_KEEPS) + " max health stay inside; the rest lose "
                    + pct(DeathPathwayUnderworld.DOOR_TOLL) + " (a boss " + pct(DeathPathwayUnderworld.DOOR_BOSS_TOLL) + "). At Undying (4): "
                    + b(DeathPathwayUnderworld.BATTLE_RADIUS) + " blocks for " + s(DeathPathwayUnderworld.BATTLE_TICKS) + "s, enemies may grow afraid, and a Death Knight ("
                    + b(DeathPathwayUnderworld.KNIGHT_HEALTH) + " health, " + b(DeathPathwayUnderworld.KNIGHT_DAMAGE) + " damage) joins you. At Ferryman (3) a Styx Servant ("
                    + b(DeathPathwayUnderworld.STYX_HEALTH) + " health, " + b(DeathPathwayUnderworld.STYX_DAMAGE) + " damage) answers instead.";
            case "internal_underworld" -> "Takes servants within " + b(DeathPathwayUnderworld.INTERNAL_RANGE) + " blocks; holds "
                    + DeathPathwayUnderworld.INTERNAL_TIMES + "× your Legion cap, " + DeathPathwayUnderworld.INTERNAL_TIMES_UNDYING + "× at Undying (4) and "
                    + DeathPathwayUnderworld.INTERNAL_TIMES_CONSUL + "× at Death Consul (2).";
            case "unleash_the_dead" -> "Free. They step out up to " + b(DeathPathwayUnderworld.UNLEASH_RANGE)
                    + " blocks away, as many as your Legion has room for; the rest stay inside.";
            case "death_envoy" -> "Reach " + b(DeathPathwayUnderworld.ENVOY_RANGE) + " blocks. " + b(DeathPathwayUnderworld.ENVOY_DAMAGE) + " damage, "
                    + b(DeathPathwayUnderworld.ENVOY_SQUASH) + " under half health; numbed " + s(DeathPathwayUnderworld.ENVOY_NUMB) + "s, held "
                    + s(DeathPathwayUnderworld.ENVOY_HOLD) + "s.";
            case "sealing" -> "Reach " + b(DeathPathwayUnderworld.SEAL_RANGE) + " blocks, " + s(DeathPathwayUnderworld.SEAL_TICKS) + "s. At Death Consul (2) it seals everything within "
                    + b(DeathPathwayUnderworld.SEAL_AREA_CONSUL) + " blocks of the target for " + s(DeathPathwayUnderworld.SEAL_TICKS_CONSUL) + "s.";
            case "spirit_step" -> "Through up to " + b(DeathPathwayUnderworld.STEP_WALL) + " blocks of wall, or a blink up to " + b(DeathPathwayUnderworld.STEP_RANGE)
                    + "; hidden " + s(DeathPathwayUnderworld.STEP_HIDDEN) + "s.";
            // Body of the Dead (5)
            case "zombie_disguise" -> "Lasts " + s(DeathPathwayBody.ZOMBIE_TICKS) + "s. Taking it off is free.";
            case "spirit_body" -> pct(DeathPathwayBody.SPIRIT_CUT) + " less physical damage; mobs lose you beyond " + b(DeathPathwayBody.SPIRIT_UNREADABLE)
                    + " blocks. " + b(DeathPathwayBody.SPIRIT_UPKEEP) + " a second for up to " + s(DeathPathwayBody.SPIRIT_TICKS) + "s; at Ferryman (3) "
                    + b(DeathPathwayBody.SPIRIT_UPKEEP_FERRYMAN) + " a second for up to " + s(DeathPathwayBody.SPIRIT_TICKS_FERRYMAN) + "s.";
            case "reincarnation" -> "Waits " + s(DeathPathwayBody.REBIRTH_TICKS) + "s; you rise at " + pct(DeathPathwayBody.REBIRTH_HEALTH) + " health. Fails after "
                    + DeathPathwayBody.REBIRTH_IMPRINTS + " imprints, " + DeathPathwayBody.REBIRTH_IMPRINTS_FERRYMAN + " at Ferryman (3) and "
                    + DeathPathwayBody.REBIRTH_IMPRINTS_CONSUL + " at Death Consul (2), who rises hidden for " + s(DeathPathwayBody.REBIRTH_HIDDEN) + "s.";
            case "feathered_serpent" -> "Lasts " + s(DeathPathwayBody.SERPENT_TICKS) + "s at " + DeathPathwayBody.SERPENT_SIZE + "× size; whoever looks at you within "
                    + b(DeathPathwayBody.SERPENT_GAZE) + " blocks rots. Weak for " + s(DeathPathwayBody.SERPENT_AFTER) + "s after. At Ferryman (3) about 5 blocks tall for "
                    + s(DeathPathwayBody.SERPENT_TICKS_FERRYMAN) + "s; at Death Consul (2) complete: about 8 blocks tall, flying, no weakness after, "
                    + "and the Pale-White Flame doubles.";
            // Death (6)
            case "ferrymans_gaze" -> "Reach " + b(DeathPathwayDeath.GAZE_RANGE) + " blocks (" + b(DeathPathwayDeath.GAZE_RANGE_CONSUL) + " at Death Consul (2)). "
                    + "Mobs up to " + b(DeathPathwayDeath.MET_KILLS) + " max health that meet your eyes die; a boss loses " + pct(DeathPathwayDeath.MET_BOSS)
                    + " a second (" + pct(DeathPathwayDeath.MET_BOSS_CONSUL) + " at Death Consul (2)).";
            case "hands_of_the_ferryman" -> "Reach " + b(DeathPathwayDeath.HANDS_REACH) + " blocks; " + b(DeathPathwayDeath.HANDS_REACH_CONSUL)
                    + " at Death Consul (2), where one touch counts as two. The rot lasts " + s(DeathPathwayDeath.HANDS_TICKS) + "s. Touch number "
                    + DeathPathwayDeath.HANDS_CLAIM + " kills a mob; a player or a boss loses " + pct(DeathPathwayDeath.HANDS_TOLL) + " instead.";
            case "ferry_across_the_styx" -> "Up to " + b(DeathPathwayDeath.FERRY_RANGE) + " blocks, taking allies within " + b(DeathPathwayDeath.FERRY_GATHER)
                    + ". Hidden " + s(DeathPathwayDeath.FERRY_HIDDEN) + "s; the pools are " + b(DeathPathwayDeath.POOL_RADIUS) + " blocks and last "
                    + s(DeathPathwayDeath.POOL_TICKS) + "s.";
            case "absolute_death" -> "Aim up to " + b(DeathPathwayDeath.ABSOLUTE_RANGE) + " blocks; a " + b(DeathPathwayDeath.ABSOLUTE_RADIUS) + "-block sphere for "
                    + s(DeathPathwayDeath.ABSOLUTE_TICKS) + "s. Enemies lose " + pct(DeathPathwayDeath.ABSOLUTE_TOLL) + " a second (a boss "
                    + pct(DeathPathwayDeath.ABSOLUTE_BOSS_TOLL) + ").";
            case "nation_of_the_dead" -> b(DeathPathwayDeath.NATION_RADIUS) + " blocks round you. Mobs up to " + b(DeathPathwayDeath.NATION_KILLS)
                    + " max health die; the rest gain a level of Pallor every " + s(DeathPathwayDeath.NATION_PALLOR_EVERY) + "s, up to "
                    + DeathPathwayDeath.NATION_PALLOR_MOST + ". Servants heal " + pct(DeathPathwayDeath.NATION_HEAL) + " a second. Ending it is free.";
            case "pale_white_flame" -> "A " + b(DeathPathwayDeath.FLAME_LENGTH) + "-block, " + b(DeathPathwayDeath.FLAME_ANGLE) + "° cone for "
                    + b(DeathPathwayDeath.FLAME_DAMAGE) + " damage and Pallor " + DeathPathwayDeath.FLAME_PALLOR + ". As the complete Feathered Serpent: "
                    + b(DeathPathwayDeath.SERPENT_LENGTH) + " blocks, " + b(DeathPathwayDeath.SERPENT_ANGLE) + "°, " + b(DeathPathwayDeath.SERPENT_DAMAGE)
                    + " damage. The fire left behind is " + b(DeathPathwayDeath.FIRE_RADIUS) + " blocks, " + s(DeathPathwayDeath.FIRE_TICKS) + "s, "
                    + b(DeathPathwayDeath.FIRE_DAMAGE) + " a second.";
            case "king_of_the_dead" -> "Raises bodies within " + b(DeathPathwayDeath.KING_RANGE) + " blocks that died in the last " + s(DeathPathwayDeath.KING_FRESH)
                    + "s. For " + s(DeathPathwayDeath.KING_TICKS) + "s the Legion deals " + DeathPathwayDeath.KING_HITS + "× damage and heals "
                    + pct(DeathPathwayDeath.KING_HEAL) + " a second.";
            // Death (7)
            case "death_decree" -> "A " + b(DeathPathwaySovereign.DECREE_RANGE) + "-block line. Things up to " + b(DeathPathwaySovereign.DECREE_KILLS)
                    + " max health die; the strong lose " + pct(DeathPathwaySovereign.DECREE_TOLL) + ", a boss " + pct(DeathPathwaySovereign.DECREE_BOSS_TOLL) + ".";
            case "pale_world" -> b(DeathPathwaySovereign.WORLD_RADIUS) + " blocks round you for " + s(DeathPathwaySovereign.WORLD_TICKS)
                    + "s. Falls do " + pct(DeathPathwaySovereign.WORLD_FALL) + " of their damage. Ending it is free.";
            case "soul_control" -> "Reach " + b(DeathPathwaySovereign.SOUL_RANGE) + " blocks. Takes mobs up to " + b(DeathPathwaySovereign.SOUL_TAKES)
                    + " max health for " + s(DeathPathwaySovereign.SOUL_TICKS) + "s. Anything stronger is held " + s(DeathPathwaySovereign.SOUL_HOLD)
                    + "s and loses " + pct(DeathPathwaySovereign.SOUL_TOLL) + ". Chaos lasts " + s(DeathPathwaySovereign.SOUL_CHAOS) + "s.";
            case "feather_seal" -> "Up to " + DeathPathwaySovereign.SEAL_TARGETS + " enemies within " + b(DeathPathwaySovereign.SEAL_RANGE) + " blocks for "
                    + s(DeathPathwaySovereign.SEAL_TICKS) + "s; it breaks if you go " + b(DeathPathwaySovereign.SEAL_LEASH) + " blocks away. The strong lose "
                    + pct(DeathPathwaySovereign.SEAL_TOLL) + " at dead color.";
            case "pale_death" -> "Reach " + b(DeathPathwaySovereign.PALE_DEATH_RANGE) + " blocks; kills what it made or controls within "
                    + b(DeathPathwaySovereign.PALE_DEATH_REACH) + ". Gear loses " + pct(DeathPathwaySovereign.PALE_DEATH_WEAR) + " of its durability.";
            case "eternal_sleep" -> "Reach " + b(DeathPathwaySovereign.SLEEP_RANGE) + " blocks. A player sleeps " + s(DeathPathwaySovereign.SLEEP_TICKS)
                    + "s, a boss " + s(DeathPathwaySovereign.SLEEP_BOSS_TICKS) + "s.";
            case "endpoint" -> b(DeathPathwaySovereign.ENDPOINT_RADIUS) + " blocks round you for " + s(DeathPathwaySovereign.ENDPOINT_TICKS) + "s. Each death returns "
                    + pct(DeathPathwaySovereign.ENDPOINT_REFUND) + " of your max spirituality (a boss " + pct(DeathPathwaySovereign.ENDPOINT_BOSS_REFUND)
                    + "). Your Legion cap doubles. Ending it is free.";
            case "cycle_of_reincarnation" -> "Allies within " + b(DeathPathwaySovereign.CYCLE_RANGE) + " blocks, for " + s(DeathPathwaySovereign.CYCLE_TICKS)
                    + "s. They rise at " + pct(DeathPathwaySovereign.CYCLE_HEALTH) + " health.";
            default -> "";
        };
    }

    private static final String LONGER = " From Spirit Guide (6) every spirit you call lasts 50% longer.";

    // =========================
    // Helpers
    // =========================

    private static Card slot(String name, String icon, int key, Gesture gesture, int sequence, int cost, String summary, String details) {
        return new Card(gesture == SNEAK ? "Sneak" : "Abilities", name, icon, summary, details, sequence, cost, 0, gesture, key, 0);
    }

    private static void wheelKey(List<Card> cards, String name, String icon, int key, int sequence, AbilityWheel wheel, String summary) {
        cards.add(slot(name, icon, key, PRESS, sequence, Card.VARIABLE_COST, "Fire your last " + name + " pick.", RECAST));
        cards.add(slot(name + " Wheel", icon, key, SNEAK, sequence, 0, summary,
                wheel.entries().size() + " entries. Opening is free; pay the picked entry's cost." + WHEEL_RULE));
    }

    private static void wheel(List<Card> cards, String section, int key, AbilityWheel wheel) {
        for (var entry : wheel.entries()) {
            String summary = entry.description(null);
            cards.add(Card.wheel(section, key, SNEAK_WHEEL, entry, summary, details(entry.key())));
        }
    }

    private static Card passive(String name, String icon, int sequence, String summary, String details) {
        return new Card("Passives", name, icon, summary, details, sequence, 0, 0, PASSIVE, 0, 0);
    }

    /** Ticks as seconds ("2", "1.5"). */
    private static String s(int ticks) {
        return AbilityGuide.seconds(ticks);
    }

    /** A block count or an amount without a needless ".0". */
    private static String b(double value) {
        return value == Math.rint(value) ? Long.toString(Math.round(value)) : Double.toString(value);
    }

    private static String pct(float share) {
        return Math.round(share * 100f) + "%";
    }
}
