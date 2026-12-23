package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hanged_man;

import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityGuide.Card;
import net.lukario.circleofinevitability.menu.AbilityWheel;

import java.util.ArrayList;
import java.util.List;

import static net.lukario.circleofinevitability.menu.AbilityGuide.Gesture.*;

/**
 * The Hanged Man's field guide (/sequence opens it). A wheel entry's summary is its .description(...) hover text; its
 * details come from details(key), built from the classes' constants. A new entry with no line there still gets a card.
 */
public final class HangedManPathwayGuide {

    private static final String RECAST = "Fire your last pick from this wheel without opening it. With no pick yet, the wheel opens.";

    private HangedManPathwayGuide() {}

    public static AbilityGuide guide() {
        List<Card> cards = new ArrayList<>();
        key(cards, "Profane Language", 1, HangedManPathway.SECRETS_SUPPLIANT, HangedManPathway.LANGUAGE, "Words that bind, rot, silence and make forget.");
        key(cards, "Shadow", 2, HangedManPathway.LISTENER, HangedManPathway.SHADOW, "Step through shadows, tear them out, walk the Shadow World.");
        key(cards, "Degeneration", 3, HangedManPathway.SHADOW_ASCETIC, HangedManPathway.DEGENERATION, "Bodies, weapons and servants turn on their owners.");
        key(cards, "Sin and Sacrifice", 4, HangedManPathway.ROSE_BISHOP, HangedManPathway.SIN, "Bear others' sins, give your blood, return what you suffered.");
        key(cards, "Depraved Dependents", 5, HangedManPathway.SHEPHERD, HangedManPathway.DEPENDENTS, "The souls of what you killed, called back to serve.");
        key(cards, "Ocean of Darkness", 6, HangedManPathway.BLACK_KNIGHT, HangedManPathway.OCEAN, "A sea of darkness that swallows attacks and drowns.");
        key(cards, "Fallen Angel", 7, HangedManPathway.TRINITY_TEMPLAR, HangedManPathway.FALLEN, "Black wings, awakened depravity, monsters and Divine Grazing.");
        wheel(cards, "Language", 1, HangedManPathway.LANGUAGE);
        wheel(cards, "Shadow", 2, HangedManPathway.SHADOW);
        wheel(cards, "Degeneration", 3, HangedManPathway.DEGENERATION);
        wheel(cards, "Sin", 4, HangedManPathway.SIN);
        wheel(cards, "Dependents", 5, HangedManPathway.DEPENDENTS);
        wheel(cards, "Ocean", 6, HangedManPathway.OCEAN);
        wheel(cards, "Fallen", 7, HangedManPathway.FALLEN);
        cards.add(new Card("Passives", "Growth", HangedManPathwayFx.WHEEL + "speak_my_name", "Your powers grow as you advance.",
                "Every damaging ability is " + pct(HangedManPathway.GROWTH_PER_SEQUENCE) + " stronger for each Sequence past the one it unlocks at.",
                HangedManPathway.SECRETS_SUPPLIANT, 0, 0, PASSIVE, 0, 0));
        cards.add(new Card("Passives", "Soul Harvest", "hanged_man/soul", "Beyonders you kill leave their whole soul.",
                "From Sequence 5 (the Profane Presbyter's Grazing): killing a player or Beyonder mob grazes its soul, with every ability "
                        + "it had and its passives. You hold 7 souls at Sequence 5, 9 at 4, 13 at 3, 18 at 2, 22 at 1 and 30 at 0, kept "
                        + "through death; when full, a new soul replaces one you pick.",
                HangedManPathway.SHEPHERD, 0, 0, PASSIVE, 0, 0));
        return new AbilityGuide("Hanged Man", cards);
    }

    private static String details(String key) {
        return switch (key) {
            case "word_of_binding" -> "Reach " + b(HangedManPathwayLanguage.WORD_RANGE) + " blocks. Held " + s(HangedManPathwayLanguage.BINDING_HOLD) + "s, "
                    + b(HangedManPathwayLanguage.BINDING_DAMAGE) + " damage.";
            case "word_of_rot" -> "Each armor piece loses " + HangedManPathwayLanguage.ROT_WEAR + " durability; " + pct(HangedManPathwayLanguage.ROT_EXTRA)
                    + " more damage taken for " + s(HangedManPathwayLanguage.ROT_TICKS) + "s.";
            case "word_of_silence" -> "Silenced " + s(HangedManPathwayLanguage.SILENCE_TICKS) + "s (shorter on bosses).";
            case "word_of_forgetting" -> "A mob forgets you " + s(HangedManPathwayLanguage.FORGET_TICKS) + "s; a player is blinded and sick "
                    + s(HangedManPathwayLanguage.FORGET_PLAYER_TICKS) + "s.";
            case "profane_sermon" -> b(HangedManPathwayLanguage.SERMON_RANGE) + "-block cone, " + b(HangedManPathwayLanguage.SERMON_DAMAGE) + " damage, "
                    + HangedManPathwayLanguage.SERMON_MADNESS + " Madness each; heals you " + pct(HangedManPathwayLanguage.SERMON_DRAIN) + " of the damage.";
            case "speak_my_name" -> s(HangedManPathwayLanguage.NAME_TICKS) + "s; +" + pct(HangedManPathwayLanguage.NAME_PER_STACK) + " a cast, up to "
                    + HangedManPathwayLanguage.NAME_MOST + " stacks.";
            case "shadow_step" -> "Reach " + b(HangedManPathwayShadow.STEP_RANGE) + " blocks; unseen " + s(HangedManPathwayShadow.STEP_HIDDEN) + "s.";
            case "shadow_servant" -> s(HangedManPathwayShadow.SERVANT_TICKS) + "s; " + b(HangedManPathwayShadow.SERVANT_DAMAGE) + " damage a blow, at most one every "
                    + s(HangedManPathwayShadow.SERVANT_EVERY) + "s; flies up to " + b(HangedManPathwayShadow.SERVANT_RANGE) + " blocks to strike and back in "
                    + s(HangedManPathwayShadow.SERVANT_FLIGHT) + "s.";
            case "shadow_theft" -> s(HangedManPathwayShadow.THEFT_TICKS) + "s; " + pct(HangedManPathwayShadow.THEFT_EXTRA) + " more damage taken, "
                    + b(HangedManPathwayShadow.THEFT_CLAW) + " damage a second.";
            case "enter_the_shadow_world" -> "Up to " + s(HangedManPathwayShadow.WORLD_TICKS) + "s; enemies within " + b(HangedManPathwayShadow.WORLD_SIGHT)
                    + " blocks glow. The ambush: x" + b(HangedManPathwayShadow.AMBUSH_MULTIPLIER) + " within " + s(HangedManPathwayShadow.AMBUSH_WINDOW) + "s.";
            case "shadow_of_the_sun" -> s(HangedManPathwayShadow.SUN_TICKS) + "s; darkness within " + b(HangedManPathwayShadow.SUN_RADIUS) + " blocks; heals "
                    + b(HangedManPathwayShadow.SUN_HEAL) + " a second out of sunlight.";
            case "rebellious_flesh" -> HangedManPathwayDegeneration.FLESH_SECONDS + "s; " + pct(HangedManPathwayDegeneration.FLESH_SHARE)
                    + " of its attack damage a second (at least " + b(HangedManPathwayDegeneration.FLESH_LEAST) + ").";
            case "turncoat_servants" -> "Servants within " + b(HangedManPathwayDegeneration.TURNCOAT_RADIUS) + " blocks, for "
                    + s(HangedManPathwayDegeneration.TURNCOAT_TICKS) + "s.";
            case "traitor_weapon" -> HangedManPathwayDegeneration.WEAPON_HITS + " blows within " + s(HangedManPathwayDegeneration.WEAPON_TICKS) + "s.";
            case "backlash" -> "Waits " + s(HangedManPathwayDegeneration.BACKLASH_TICKS) + "s; returns x" + b(HangedManPathwayDegeneration.BACKLASH_RETURN) + ".";
            case "mass_degeneration" -> b(HangedManPathwayDegeneration.MASS_RADIUS) + " blocks, " + s(HangedManPathwayDegeneration.MASS_TICKS) + "s.";
            case "bear_the_sin" -> "Reach " + b(HangedManPathwaySin.BEAR_RANGE) + " blocks, " + s(HangedManPathwaySin.BEAR_TICKS) + "s.";
            case "blood_sacrifice" -> pct(HangedManPathwaySin.BLOOD_PRICE) + " of your health; Strength II " + s(HangedManPathwaySin.BLOOD_TICKS) + "s; "
                    + pct(HangedManPathwaySin.BLOOD_REFUND) + " of your spirituality back.";
            case "scapegoat" -> "Marked " + s(HangedManPathwaySin.GOAT_TICKS) + "s; once.";
            case "sin_returned" -> b(HangedManPathwaySin.RETURN_RADIUS) + " blocks; " + b(HangedManPathwaySin.RETURN_BASE) + " + "
                    + b(HangedManPathwaySin.RETURN_MULTIPLIER) + "x the sin borne.";
            case "sacrifice_for_hope" -> b(HangedManPathwaySin.HOPE_RADIUS) + " blocks.";
            case "release_dependent" -> "Serves " + s(HangedManPathwayDependents.DEPENDENT_TICKS) + "s. Souls kept: 3 at Shepherd (5), 6 at Black Knight (4), "
                    + "12 at Profane Presbyter (2), 22 at Dark Angel (1).";
            case "command" -> "Reach " + b(HangedManPathwayDependents.COMMAND_RANGE) + " blocks.";
            case "devour_dependent" -> "Free. " + pct(HangedManPathwayDependents.DEVOUR_SPIRITUALITY) + " of your spirituality back.";
            case "recall", "release_all" -> "Dependents within " + b(HangedManPathwayDependents.FIND_RANGE) + " blocks.";
            case "sea_of_darkness" -> b(HangedManPathwayOcean.SEA_RADIUS) + " blocks wide, " + s(HangedManPathwayOcean.SEA_TICKS) + "s; holds up to "
                    + HangedManPathwayOcean.SWALLOWED_MOST + " shots.";
            case "drowning_dark" -> HangedManPathwayOcean.DROWN_SECONDS + "s; " + b(HangedManPathwayOcean.DROWN_DAMAGE) + " damage a second.";
            case "return_the_swallowed" -> b(HangedManPathwayOcean.RETURN_DAMAGE) + " damage a bolt.";
            case "dark_angel_form" -> s(HangedManPathwayFallen.FORM_TICKS) + "s; aura " + b(HangedManPathwayFallen.FORM_AURA) + " blocks.";
            case "awaken_depravity" -> b(HangedManPathwayFallen.DEPRAVITY_RADIUS) + " blocks, " + s(HangedManPathwayFallen.DEPRAVITY_TICKS) + "s.";
            case "monsters_of_darkness" -> HangedManPathwayFallen.MONSTERS_COUNT + " monsters for " + s(HangedManPathwayFallen.MONSTERS_TICKS) + "s.";
            case "divine_grazing" -> "Reach " + b(HangedManPathwayFallen.GRAZING_RANGE) + " blocks; wounds it by " + pct(HangedManPathwayFallen.GRAZING_WOUND)
                    + " of its max health.";
            case "grazed_power" -> "Costs " + b(HangedManPathwayFallen.GRAZED_COST_MULTIPLIER) + "x the ability's own price.";
            default -> "";
        };
    }

    private static void key(List<Card> cards, String name, int key, int sequence, AbilityWheel wheel, String summary) {
        String icon = wheel.entries().get(0).icon();
        cards.add(new Card("Abilities", name, icon, "Fire your last " + name + " pick.", RECAST, sequence, Card.VARIABLE_COST, 0, PRESS, key, 0));
        cards.add(new Card("Sneak", name + " Wheel", icon, summary,
                wheel.entries().size() + " entries. Opening is free; pay the picked entry's cost.", sequence, 0, 0, SNEAK, key, 0));
    }

    private static void wheel(List<Card> cards, String section, int key, AbilityWheel wheel) {
        for (var entry : wheel.entries()) cards.add(Card.wheel(section, key, SNEAK_WHEEL, entry, entry.description(null), details(entry.key())));
    }

    private static String s(int ticks) {
        return AbilityGuide.seconds(ticks);
    }

    private static String b(double value) {
        return value == Math.rint(value) ? Long.toString(Math.round(value)) : Double.toString(value);
    }

    private static String pct(float share) {
        return Math.round(share * 100f) + "%";
    }
}
