package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pale_emperor;

import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityGuide.Card;
import net.lukario.circleofinevitability.menu.AbilityGuide.Gesture;
import net.lukario.circleofinevitability.menu.AbilityWheel;

import java.util.ArrayList;
import java.util.List;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pale_emperor.PaleEmperor.*;
import static net.lukario.circleofinevitability.menu.AbilityGuide.Gesture.*;

/**
 * The Pale Emperor's field guide (/sequence opens it). Every number comes from the ability classes' constants, so a
 * retune shows here by itself.
 *
 * A wheel entry's summary is its .description(...) hover text; its details come from details(key) below. A new entry
 * with no line in details() still gets a card (its description and cost), so adding one never breaks the guide.
 */
public final class PaleEmperorGuide {

    private static final String WHEEL_RULE = " No cooldowns: you pay only the entry's cost.";
    private static final String RECAST = "Fire your last pick from this wheel without opening it. With no pick yet, the wheel opens.";

    private PaleEmperorGuide() {}

    public static AbilityGuide guide() {
        List<Card> cards = new ArrayList<>();

        // Key 1: Sight
        cards.add(slot("Spirit Vision", PaleEmperorFx.WHEEL_SPIRIT_VISION, 1, PRESS,
                PaleEmperorSight.VISION_SEQUENCE, PaleEmperorSight.VISION_COST,
                "See the spirit world: the living, the undead and spirits show through walls.",
                "For " + s(PaleEmperorSight.VISION_TICKS) + "s everything within " + b(PaleEmperorSight.VISION_RANGE)
                        + " blocks shows as a pale outline. Evil and undead glow sickly green. Reach " + b(PaleEmperorSight.VISION_RANGE_MEDIUM)
                        + " at Spirit Medium (7), where the hidden within " + b(PaleEmperorSight.VISION_PULL) + " are pulled out of hiding, and "
                        + b(PaleEmperorSight.VISION_RANGE_UNDYING) + " at Undying (4)."));
        cards.add(slot("Eye of Death", PaleEmperorFx.WHEEL_EYE_OF_DEATH, 1, SNEAK,
                PaleEmperorSight.EYE_SEQUENCE, PaleEmperorSight.EYE_COST,
                "Read the enemy you look at and find where its life is weakest.",
                "For " + s(PaleEmperorSight.EYE_TICKS) + "s, the enemy you look at within " + b(PaleEmperorSight.EYE_RANGE)
                        + " blocks is read in chat and your ability hits on it deal " + pct(PaleEmperorSight.EYE_BONUS) + " more, "
                        + pct(PaleEmperorSight.EYE_BONUS_DEAD) + " on undead, spirits and rampagers. The read goes deeper and the reach grows to "
                        + b(PaleEmperorSight.EYE_RANGE_MEDIUM) + " at Spirit Medium (7) and " + b(PaleEmperorSight.EYE_RANGE_UNDYING) + " at Undying (4)."));

        // Keys 2-7: a plain press fires the last pick, sneaking opens the wheel
        wheelKey(cards, "Spirit Channeling", PaleEmperorFx.WHEEL_GRASPING_SPIRITS, 2, GRAVEDIGGER, SPIRITS,
                "Call the spirits of the dead to hold, watch, freeze, drown and guard.");
        wheelKey(cards, "The Dead", PaleEmperorFx.WHEEL_RESURRECTION, 3, SPIRIT_GUIDE, DEAD,
                "Raise the dead, take their spirits and wither the living.");
        wheelKey(cards, "Underworld", PaleEmperorFx.WHEEL_DOOR_TO_THE_UNDERWORLD, 4, GATEKEEPER, UNDERWORLD,
                "Open the Door, keep your servants inside you, seal and step through the Spirit World.");
        wheelKey(cards, "Body of the Dead", PaleEmperorFx.WHEEL_ZOMBIE_DISGUISE, 5, SPIRIT_MEDIUM, BODY,
                "Wear the bodies of the dead: disguise, spirit body, a second life, the Feathered Serpent.");
        wheelKey(cards, "Death", PaleEmperorFx.WHEEL_FERRYMANS_GAZE, 6, FERRYMAN, DEATH_WHEEL,
                "The Ferryman's and the Death Consul's powers: Death's gaze, touch, boat, nation and flame.");
        wheelKey(cards, "Pale Emperor", PaleEmperorFx.WHEEL_DEATH_DECREE, 7, PALE_EMPEROR, SOVEREIGN,
                "Death itself: decrees, the Pale World, sleep that does not end and the Cycle of Reincarnation.");

        wheel(cards, "Spirits", 2, SPIRITS);
        wheel(cards, "Dead", 3, DEAD);
        wheel(cards, "Underworld", 4, UNDERWORLD);
        wheel(cards, "Body", 5, BODY);
        wheel(cards, "Death", 6, DEATH_WHEEL);
        wheel(cards, "Emperor", 7, SOVEREIGN);

        // Passives
        cards.add(passive("Gloom & Knowledge", PaleEmperorFx.WHEEL_ZOMBIE_DISGUISE, CORPSE_COLLECTOR,
                "The dead leave you be, and you know how to hurt them.",
                "Wither and freezing cannot hurt you. Undead mobs and spirits do not target you unless you hit them. "
                        + "Undead and spirits take " + pct(UNDEAD_KNOWLEDGE - 1f) + " more from you."));
        cards.add(passive("Aversion to Light", PaleEmperorFx.WHEEL_PALE_WORLD, CORPSE_COLLECTOR,
                "Light that burns the undead burns you too.",
                "You count as undead for every power that burns evil and the undead, and abilities cost "
                        + pct(DAYLIGHT_COST - 1f) + " more under open daylight. It ends at Ferryman (3)."));
        cards.add(passive("Strong Body", PaleEmperorFx.WHEEL_SPIRIT_BODY, GRAVEDIGGER,
                "Strength I and Speed I.", "Kept up while you follow this pathway, from Gravedigger (8)."));
        cards.add(passive("Spirit Affinity & Perception", PaleEmperorFx.WHEEL_SPIRIT_VISION, SPIRIT_MEDIUM,
                "Natural spirits are on your side and no one hides near you.",
                "Spirit mobs count as your allies. Hidden enemies within " + b(PERCEPTION_RANGE) + " blocks cannot stay hidden."));
        cards.add(passive("The Legion", PaleEmperorFx.WHEEL_RESURRECTION, SPIRIT_GUIDE,
                "Everything you raise, take or call serves in one Legion.",
                "Its cap by Sequence: " + LEGION_CAP[6] + " at 6, " + LEGION_CAP[5] + " at 5, " + LEGION_CAP[4] + " at 4, "
                        + LEGION_CAP[3] + " at 3, " + LEGION_CAP[2] + " at 2, " + LEGION_CAP[1] + " at 1 and " + LEGION_CAP[0]
                        + " at 0. Over the cap the servant with the least time left goes. Servants fight what you hit and what hits you. "
                        + "A higher Death Beyonder within " + b(REBEL_RANGE) + " blocks of a servant may turn it on you ("
                        + pct((float) REBEL_CHANCE) + " a second)."));
        cards.add(passive("Gatekeeper's Senses", PaleEmperorFx.WHEEL_DOOR_TO_THE_UNDERWORLD, GATEKEEPER,
                "Feel the hunt coming, and stand firm.",
                "A soft chime when something starts hunting you from out of sight. Resistance I and "
                        + pct((float) GATEKEEPER_KNOCKBACK) + " less knockback."));
        cards.add(passive("Undying", PaleEmperorFx.WHEEL_REINCARNATION, UNDYING,
                "A killing blow leaves you on one heart instead.",
                "Melee, arrows or a fall that would kill you leave you on one heart and cost " + pct(UNDYING_PRICE)
                        + " of your max spirituality, at most once every " + s(UNDYING_REST) + "s. If you cannot pay, you die. "
                        + "The void, magic and Purification are not softened."));
        cards.add(passive("Dead Man Walking", PaleEmperorFx.WHEEL_FERRY_ACROSS_THE_STYX, FERRYMAN,
                "Your body is already dead.",
                pct(DEAD_MAN_WALKING) + " less physical damage. Drowning, poison and suffocation cannot hurt you."));
        cards.add(passive("Enslavement", PaleEmperorFx.WHEEL_KING_OF_THE_DEAD, DEATH_CONSUL,
                "The undead obey and the lesser Death Beyonders bow.",
                "Undead mobs within " + b(UNDEAD_PEACE) + " blocks cannot attack you. Undead and Death Pathway Beyonders below Sequence 2 within "
                        + b(ENSLAVE_RANGE) + " are slowed and take " + pct(ENSLAVE_HURT - 1f) + " more from you. "
                        + "Your Legion cannot be turned by anyone below Sequence 1."));
        cards.add(passive("Sovereign of Spirits", PaleEmperorFx.WHEEL_FEATHER_SEAL, PALE_EMPEROR,
                "Color drains from whoever sees you.",
                "Living things within " + b(SOVEREIGN_RANGE) + " blocks that can see you gather Pallor, a level every "
                        + s(SOVEREIGN_EVERY) + "s up to " + SOVEREIGN_MOST + ". Pallor slows, weakens and makes casting dearer at each level."));
        cards.add(passive("Source of the Undead", PaleEmperorFx.WHEEL_CYCLE_OF_REINCARNATION, DEATH,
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
            case "grasping_spirits" -> "Reach " + b(PaleEmperorSpirits.GRASP_RANGE) + " blocks. Held " + s(PaleEmperorSpirits.GRASP_HOLD)
                    + "s, then slowed " + s(PaleEmperorSpirits.GRASP_SLOW) + "s." + LONGER;
            case "illusory_eye" -> "Aim up to " + b(PaleEmperorSpirits.EYE_RANGE) + " blocks. The eye sees " + b(PaleEmperorSpirits.EYE_SEES)
                    + " blocks round it for " + s(PaleEmperorSpirits.EYE_TICKS) + "s." + LONGER;
            case "frost_shadow" -> "For " + s(PaleEmperorSpirits.FROST_TICKS) + "s: enemies within " + b(PaleEmperorSpirits.FROST_RADIUS)
                    + " blocks are slowed and freeze, you take " + pct(PaleEmperorSpirits.FROST_CUT) + " less and gain "
                    + b(PaleEmperorSpirits.FROST_ABSORPTION) + " absorption, and your hits sweep a " + b(PaleEmperorSpirits.FROST_ARC)
                    + "-block arc for " + b(PaleEmperorSpirits.FROST_DAMAGE) + "." + LONGER;
            case "earth_spirit" -> "Costs " + b(PaleEmperorSpirits.EARTH_BLOOD) + " health as well. Aim up to " + b(PaleEmperorSpirits.EARTH_RANGE)
                    + " blocks; a " + b(PaleEmperorSpirits.EARTH_RADIUS) + "-block swamp for " + s(PaleEmperorSpirits.EARTH_TICKS) + "s." + LONGER;
            case "goddess_of_the_lake" -> "Aim up to " + b(PaleEmperorSpirits.LAKE_RANGE) + " blocks; a " + b(PaleEmperorSpirits.LAKE_RADIUS)
                    + "-block lake for " + s(PaleEmperorSpirits.LAKE_TICKS) + "s. Enemies on it for " + s(PaleEmperorSpirits.LAKE_FEAR_AFTER)
                    + "s grow afraid for " + s(PaleEmperorSpirits.LAKE_FEAR) + "s." + LONGER;
            case "pale_girl" -> "On you or an ally within " + b(PaleEmperorSpirits.GIRL_RANGE) + " blocks for " + s(PaleEmperorSpirits.GIRL_TICKS)
                    + "s. Attackers are chilled " + s(PaleEmperorSpirits.GIRL_CHILL) + "s." + LONGER;
            // The Dead (3)
            case "resurrection" -> "Raises the dead of the last " + s(PaleEmperorDead.RAISE_FRESH) + "s within " + b(PaleEmperorDead.RAISE_RANGE)
                    + " blocks. They serve " + s(SERVANT_TICKS) + "s, " + s(SERVANT_TICKS_UNDYING) + "s from Undying (4).";
            case "language_of_the_dead" -> "Reach " + b(PaleEmperorDead.LANGUAGE_RANGE) + " blocks, a " + s(PaleEmperorDead.CHANT) + "s chant. Takes mobs up to "
                    + b(PaleEmperorDead.TAKES) + " max health for " + s(PaleEmperorDead.TAKEN_TICKS) + "s. Anything stronger takes "
                    + b(PaleEmperorDead.LANGUAGE_DAMAGE) + ", is held " + s(PaleEmperorDead.LANGUAGE_HOLD) + "s and silenced "
                    + s(PaleEmperorDead.LANGUAGE_SILENCE) + "s. At Undying (4) the chant is " + s(PaleEmperorDead.CHANT_UNDYING) + "s and it takes up to "
                    + b(PaleEmperorDead.TAKES_UNDYING) + "; at Death Consul (2) lesser Death Beyonders are held twice as long.";
            case "spirit_swap" -> "Your servant within " + b(PaleEmperorDead.SWAP_RANGE) + " blocks; the swap holds " + s(PaleEmperorDead.SWAP_TICKS) + "s.";
            case "withering_wind" -> "A " + b(PaleEmperorDead.WIND_LENGTH) + "-block, " + b(PaleEmperorDead.WIND_ANGLE) + "° cone. Withered for "
                    + s(PaleEmperorDead.WIND_TICKS) + "s; things up to " + b(PaleEmperorDead.WIND_KILLS) + " max health crumble.";
            // Underworld (4)
            case "door_to_the_underworld" -> "Aim up to " + b(PaleEmperorUnderworld.DOOR_RANGE) + " blocks; pulls within " + b(PaleEmperorUnderworld.DOOR_RADIUS)
                    + " for " + s(PaleEmperorUnderworld.DOOR_TICKS) + "s. Mobs up to " + b(PaleEmperorUnderworld.DOOR_KEEPS) + " max health stay inside; the rest lose "
                    + pct(PaleEmperorUnderworld.DOOR_TOLL) + " (a boss " + pct(PaleEmperorUnderworld.DOOR_BOSS_TOLL) + "). At Undying (4): "
                    + b(PaleEmperorUnderworld.BATTLE_RADIUS) + " blocks for " + s(PaleEmperorUnderworld.BATTLE_TICKS) + "s, enemies may grow afraid, and a Death Knight ("
                    + b(PaleEmperorUnderworld.KNIGHT_HEALTH) + " health, " + b(PaleEmperorUnderworld.KNIGHT_DAMAGE) + " damage) joins you. At Ferryman (3) a Styx Servant ("
                    + b(PaleEmperorUnderworld.STYX_HEALTH) + " health, " + b(PaleEmperorUnderworld.STYX_DAMAGE) + " damage) answers instead.";
            case "internal_underworld" -> "Takes servants within " + b(PaleEmperorUnderworld.INTERNAL_RANGE) + " blocks; holds "
                    + PaleEmperorUnderworld.INTERNAL_TIMES + "× your Legion cap, " + PaleEmperorUnderworld.INTERNAL_TIMES_UNDYING + "× at Undying (4) and "
                    + PaleEmperorUnderworld.INTERNAL_TIMES_CONSUL + "× at Death Consul (2).";
            case "unleash_the_dead" -> "Free. They step out up to " + b(PaleEmperorUnderworld.UNLEASH_RANGE)
                    + " blocks away, as many as your Legion has room for; the rest stay inside.";
            case "death_envoy" -> "Reach " + b(PaleEmperorUnderworld.ENVOY_RANGE) + " blocks. " + b(PaleEmperorUnderworld.ENVOY_DAMAGE) + " damage, "
                    + b(PaleEmperorUnderworld.ENVOY_SQUASH) + " under half health; numbed " + s(PaleEmperorUnderworld.ENVOY_NUMB) + "s, held "
                    + s(PaleEmperorUnderworld.ENVOY_HOLD) + "s.";
            case "sealing" -> "Reach " + b(PaleEmperorUnderworld.SEAL_RANGE) + " blocks, " + s(PaleEmperorUnderworld.SEAL_TICKS) + "s. At Death Consul (2) it seals everything within "
                    + b(PaleEmperorUnderworld.SEAL_AREA_CONSUL) + " blocks of the target for " + s(PaleEmperorUnderworld.SEAL_TICKS_CONSUL) + "s.";
            case "spirit_step" -> "Through up to " + b(PaleEmperorUnderworld.STEP_WALL) + " blocks of wall, or a blink up to " + b(PaleEmperorUnderworld.STEP_RANGE)
                    + "; hidden " + s(PaleEmperorUnderworld.STEP_HIDDEN) + "s.";
            // Body of the Dead (5)
            case "zombie_disguise" -> "Lasts " + s(PaleEmperorBody.ZOMBIE_TICKS) + "s. Taking it off is free.";
            case "spirit_body" -> pct(PaleEmperorBody.SPIRIT_CUT) + " less physical damage; mobs lose you beyond " + b(PaleEmperorBody.SPIRIT_UNREADABLE)
                    + " blocks. " + b(PaleEmperorBody.SPIRIT_UPKEEP) + " a second for up to " + s(PaleEmperorBody.SPIRIT_TICKS) + "s; at Ferryman (3) "
                    + b(PaleEmperorBody.SPIRIT_UPKEEP_FERRYMAN) + " a second for up to " + s(PaleEmperorBody.SPIRIT_TICKS_FERRYMAN) + "s.";
            case "reincarnation" -> "Waits " + s(PaleEmperorBody.REBIRTH_TICKS) + "s; you rise at " + pct(PaleEmperorBody.REBIRTH_HEALTH) + " health. Fails after "
                    + PaleEmperorBody.REBIRTH_IMPRINTS + " imprints, " + PaleEmperorBody.REBIRTH_IMPRINTS_FERRYMAN + " at Ferryman (3) and "
                    + PaleEmperorBody.REBIRTH_IMPRINTS_CONSUL + " at Death Consul (2), who rises hidden for " + s(PaleEmperorBody.REBIRTH_HIDDEN) + "s.";
            case "feathered_serpent" -> "Lasts " + s(PaleEmperorBody.SERPENT_TICKS) + "s at " + PaleEmperorBody.SERPENT_SIZE + "× size; whoever looks at you within "
                    + b(PaleEmperorBody.SERPENT_GAZE) + " blocks rots. Weak for " + s(PaleEmperorBody.SERPENT_AFTER) + "s after. At Ferryman (3) about 5 blocks tall for "
                    + s(PaleEmperorBody.SERPENT_TICKS_FERRYMAN) + "s; at Death Consul (2) complete: about 8 blocks tall, flying, no weakness after, "
                    + "and the Pale-White Flame doubles.";
            // Death (6)
            case "ferrymans_gaze" -> "Reach " + b(PaleEmperorDeath.GAZE_RANGE) + " blocks (" + b(PaleEmperorDeath.GAZE_RANGE_CONSUL) + " at Death Consul (2)). "
                    + "Mobs up to " + b(PaleEmperorDeath.MET_KILLS) + " max health that meet your eyes die; a boss loses " + pct(PaleEmperorDeath.MET_BOSS)
                    + " a second (" + pct(PaleEmperorDeath.MET_BOSS_CONSUL) + " at Death Consul (2)).";
            case "hands_of_the_ferryman" -> "Reach " + b(PaleEmperorDeath.HANDS_REACH) + " blocks; " + b(PaleEmperorDeath.HANDS_REACH_CONSUL)
                    + " at Death Consul (2), where one touch counts as two. The rot lasts " + s(PaleEmperorDeath.HANDS_TICKS) + "s. Touch number "
                    + PaleEmperorDeath.HANDS_CLAIM + " kills a mob; a player or a boss loses " + pct(PaleEmperorDeath.HANDS_TOLL) + " instead.";
            case "ferry_across_the_styx" -> "Up to " + b(PaleEmperorDeath.FERRY_RANGE) + " blocks, taking allies within " + b(PaleEmperorDeath.FERRY_GATHER)
                    + ". Hidden " + s(PaleEmperorDeath.FERRY_HIDDEN) + "s; the pools are " + b(PaleEmperorDeath.POOL_RADIUS) + " blocks and last "
                    + s(PaleEmperorDeath.POOL_TICKS) + "s.";
            case "absolute_death" -> "Aim up to " + b(PaleEmperorDeath.ABSOLUTE_RANGE) + " blocks; a " + b(PaleEmperorDeath.ABSOLUTE_RADIUS) + "-block sphere for "
                    + s(PaleEmperorDeath.ABSOLUTE_TICKS) + "s. Enemies lose " + pct(PaleEmperorDeath.ABSOLUTE_TOLL) + " a second (a boss "
                    + pct(PaleEmperorDeath.ABSOLUTE_BOSS_TOLL) + ").";
            case "nation_of_the_dead" -> b(PaleEmperorDeath.NATION_RADIUS) + " blocks round you. Mobs up to " + b(PaleEmperorDeath.NATION_KILLS)
                    + " max health die; the rest gain a level of Pallor every " + s(PaleEmperorDeath.NATION_PALLOR_EVERY) + "s, up to "
                    + PaleEmperorDeath.NATION_PALLOR_MOST + ". Servants heal " + pct(PaleEmperorDeath.NATION_HEAL) + " a second. Ending it is free.";
            case "pale_white_flame" -> "A " + b(PaleEmperorDeath.FLAME_LENGTH) + "-block, " + b(PaleEmperorDeath.FLAME_ANGLE) + "° cone for "
                    + b(PaleEmperorDeath.FLAME_DAMAGE) + " damage and Pallor " + PaleEmperorDeath.FLAME_PALLOR + ". As the complete Feathered Serpent: "
                    + b(PaleEmperorDeath.SERPENT_LENGTH) + " blocks, " + b(PaleEmperorDeath.SERPENT_ANGLE) + "°, " + b(PaleEmperorDeath.SERPENT_DAMAGE)
                    + " damage. The fire left behind is " + b(PaleEmperorDeath.FIRE_RADIUS) + " blocks, " + s(PaleEmperorDeath.FIRE_TICKS) + "s, "
                    + b(PaleEmperorDeath.FIRE_DAMAGE) + " a second.";
            case "king_of_the_dead" -> "Raises bodies within " + b(PaleEmperorDeath.KING_RANGE) + " blocks that died in the last " + s(PaleEmperorDeath.KING_FRESH)
                    + "s. For " + s(PaleEmperorDeath.KING_TICKS) + "s the Legion deals " + PaleEmperorDeath.KING_HITS + "× damage and heals "
                    + pct(PaleEmperorDeath.KING_HEAL) + " a second.";
            // Pale Emperor (7)
            case "death_decree" -> "A " + b(PaleEmperorSovereign.DECREE_RANGE) + "-block line. Things up to " + b(PaleEmperorSovereign.DECREE_KILLS)
                    + " max health die; the strong lose " + pct(PaleEmperorSovereign.DECREE_TOLL) + ", a boss " + pct(PaleEmperorSovereign.DECREE_BOSS_TOLL) + ".";
            case "pale_world" -> b(PaleEmperorSovereign.WORLD_RADIUS) + " blocks round you for " + s(PaleEmperorSovereign.WORLD_TICKS)
                    + "s. Falls do " + pct(PaleEmperorSovereign.WORLD_FALL) + " of their damage. Ending it is free.";
            case "soul_control" -> "Reach " + b(PaleEmperorSovereign.SOUL_RANGE) + " blocks. Takes mobs up to " + b(PaleEmperorSovereign.SOUL_TAKES)
                    + " max health for " + s(PaleEmperorSovereign.SOUL_TICKS) + "s. Anything stronger is held " + s(PaleEmperorSovereign.SOUL_HOLD)
                    + "s and loses " + pct(PaleEmperorSovereign.SOUL_TOLL) + ". Chaos lasts " + s(PaleEmperorSovereign.SOUL_CHAOS) + "s.";
            case "feather_seal" -> "Up to " + PaleEmperorSovereign.SEAL_TARGETS + " enemies within " + b(PaleEmperorSovereign.SEAL_RANGE) + " blocks for "
                    + s(PaleEmperorSovereign.SEAL_TICKS) + "s; it breaks if you go " + b(PaleEmperorSovereign.SEAL_LEASH) + " blocks away. The strong lose "
                    + pct(PaleEmperorSovereign.SEAL_TOLL) + " at dead color.";
            case "pale_death" -> "Reach " + b(PaleEmperorSovereign.PALE_DEATH_RANGE) + " blocks; kills what it made or controls within "
                    + b(PaleEmperorSovereign.PALE_DEATH_REACH) + ". Gear loses " + pct(PaleEmperorSovereign.PALE_DEATH_WEAR) + " of its durability.";
            case "eternal_sleep" -> "Reach " + b(PaleEmperorSovereign.SLEEP_RANGE) + " blocks. A player sleeps " + s(PaleEmperorSovereign.SLEEP_TICKS)
                    + "s, a boss " + s(PaleEmperorSovereign.SLEEP_BOSS_TICKS) + "s.";
            case "endpoint" -> b(PaleEmperorSovereign.ENDPOINT_RADIUS) + " blocks round you for " + s(PaleEmperorSovereign.ENDPOINT_TICKS) + "s. Each death returns "
                    + pct(PaleEmperorSovereign.ENDPOINT_REFUND) + " of your max spirituality (a boss " + pct(PaleEmperorSovereign.ENDPOINT_BOSS_REFUND)
                    + "). Your Legion cap doubles. Ending it is free.";
            case "cycle_of_reincarnation" -> "Allies within " + b(PaleEmperorSovereign.CYCLE_RANGE) + " blocks, for " + s(PaleEmperorSovereign.CYCLE_TICKS)
                    + "s. They rise at " + pct(PaleEmperorSovereign.CYCLE_HEALTH) + " health.";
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
