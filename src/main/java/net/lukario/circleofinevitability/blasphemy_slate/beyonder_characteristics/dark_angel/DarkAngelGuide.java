package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.dark_angel;

import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityGuide.Card;
import net.lukario.circleofinevitability.menu.AbilityWheel;

import java.util.ArrayList;
import java.util.List;

import static net.lukario.circleofinevitability.menu.AbilityGuide.Gesture.*;

/**
 * The Dark Angel's field guide (/sequence opens it). A wheel entry's summary is its .description(...) hover text; its
 * details come from details(key), built from the classes' constants. A new entry with no line there still gets a card.
 */
public final class DarkAngelGuide {

    private static final String RECAST = "Fire your last pick from this wheel without opening it. With no pick yet, the wheel opens.";

    private DarkAngelGuide() {}

    public static AbilityGuide guide() {
        List<Card> cards = new ArrayList<>();
        key(cards, "Profane Language", 1, DarkAngel.SECRETS_SUPPLIANT, DarkAngel.LANGUAGE, "Words that bind, rot, silence and make forget.");
        key(cards, "Shadow", 2, DarkAngel.LISTENER, DarkAngel.SHADOW, "Step through shadows, tear them out, walk the Shadow World.");
        key(cards, "Degeneration", 3, DarkAngel.SHADOW_ASCETIC, DarkAngel.DEGENERATION, "Bodies, weapons and servants turn on their owners.");
        key(cards, "Sin and Sacrifice", 4, DarkAngel.ROSE_BISHOP, DarkAngel.SIN, "Bear others' sins, give your blood, return what you suffered.");
        key(cards, "Depraved Dependents", 5, DarkAngel.SHEPHERD, DarkAngel.DEPENDENTS, "The souls of what you killed, called back to serve.");
        key(cards, "Ocean of Darkness", 6, DarkAngel.BLACK_KNIGHT, DarkAngel.OCEAN, "A sea of darkness that swallows attacks and drowns.");
        key(cards, "Fallen Angel", 7, DarkAngel.TRINITY_TEMPLAR, DarkAngel.FALLEN, "Black wings, awakened depravity, monsters and Divine Grazing.");
        wheel(cards, "Language", 1, DarkAngel.LANGUAGE);
        wheel(cards, "Shadow", 2, DarkAngel.SHADOW);
        wheel(cards, "Degeneration", 3, DarkAngel.DEGENERATION);
        wheel(cards, "Sin", 4, DarkAngel.SIN);
        wheel(cards, "Dependents", 5, DarkAngel.DEPENDENTS);
        wheel(cards, "Ocean", 6, DarkAngel.OCEAN);
        wheel(cards, "Fallen", 7, DarkAngel.FALLEN);
        cards.add(new Card("Passives", "Growth", DarkAngelFx.WHEEL + "speak_my_name", "Your powers grow as you advance.",
                "Every damaging ability is " + pct(DarkAngel.GROWTH_PER_SEQUENCE) + " stronger for each Sequence past the one it unlocks at.",
                DarkAngel.SECRETS_SUPPLIANT, 0, 0, PASSIVE, 0, 0));
        cards.add(new Card("Passives", "Soul Harvest", "hanged_man/soul", "Beyonders you kill leave an ability in a Grazing slot.",
                "From Sequence 5 (the Profane Presbyter's Grazing): killing a player or Beyonder mob lets you graze up to 3 of its abilities "
                        + "and passives. You hold 7 at Sequence 5, 9 at 4, 13 at 3, 18 at 2, 22 at 1 and 30 at 0, kept through death; "
                        + "when full, each new one replaces one you pick.",
                DarkAngel.SHEPHERD, 0, 0, PASSIVE, 0, 0));
        return new AbilityGuide("Dark Angel", cards);
    }

    private static String details(String key) {
        return switch (key) {
            case "word_of_binding" -> "Reach " + b(DarkAngelLanguage.WORD_RANGE) + " blocks. Held " + s(DarkAngelLanguage.BINDING_HOLD) + "s, "
                    + b(DarkAngelLanguage.BINDING_DAMAGE) + " damage.";
            case "word_of_rot" -> "Each armor piece loses " + DarkAngelLanguage.ROT_WEAR + " durability; " + pct(DarkAngelLanguage.ROT_EXTRA)
                    + " more damage taken for " + s(DarkAngelLanguage.ROT_TICKS) + "s.";
            case "word_of_silence" -> "Silenced " + s(DarkAngelLanguage.SILENCE_TICKS) + "s (shorter on bosses).";
            case "word_of_forgetting" -> "A mob forgets you " + s(DarkAngelLanguage.FORGET_TICKS) + "s; a player is blinded and sick "
                    + s(DarkAngelLanguage.FORGET_PLAYER_TICKS) + "s.";
            case "profane_sermon" -> b(DarkAngelLanguage.SERMON_RANGE) + "-block cone, " + b(DarkAngelLanguage.SERMON_DAMAGE) + " damage, "
                    + DarkAngelLanguage.SERMON_MADNESS + " Madness each; heals you " + pct(DarkAngelLanguage.SERMON_DRAIN) + " of the damage.";
            case "speak_my_name" -> s(DarkAngelLanguage.NAME_TICKS) + "s; +" + pct(DarkAngelLanguage.NAME_PER_STACK) + " a cast, up to "
                    + DarkAngelLanguage.NAME_MOST + " stacks.";
            case "shadow_step" -> "Reach " + b(DarkAngelShadow.STEP_RANGE) + " blocks; unseen " + s(DarkAngelShadow.STEP_HIDDEN) + "s.";
            case "shadow_servant" -> s(DarkAngelShadow.SERVANT_TICKS) + "s; " + b(DarkAngelShadow.SERVANT_DAMAGE) + " damage a blow, at most one every "
                    + s(DarkAngelShadow.SERVANT_EVERY) + "s; flies up to " + b(DarkAngelShadow.SERVANT_RANGE) + " blocks to strike and back in "
                    + s(DarkAngelShadow.SERVANT_FLIGHT) + "s.";
            case "shadow_theft" -> s(DarkAngelShadow.THEFT_TICKS) + "s; " + pct(DarkAngelShadow.THEFT_EXTRA) + " more damage taken, "
                    + b(DarkAngelShadow.THEFT_CLAW) + " damage a second.";
            case "enter_the_shadow_world" -> "Up to " + s(DarkAngelShadow.WORLD_TICKS) + "s; enemies within " + b(DarkAngelShadow.WORLD_SIGHT)
                    + " blocks glow. The ambush: x" + b(DarkAngelShadow.AMBUSH_MULTIPLIER) + " within " + s(DarkAngelShadow.AMBUSH_WINDOW) + "s.";
            case "shadow_of_the_sun" -> s(DarkAngelShadow.SUN_TICKS) + "s; darkness within " + b(DarkAngelShadow.SUN_RADIUS) + " blocks; heals "
                    + b(DarkAngelShadow.SUN_HEAL) + " a second out of sunlight.";
            case "rebellious_flesh" -> DarkAngelDegeneration.FLESH_SECONDS + "s; " + pct(DarkAngelDegeneration.FLESH_SHARE)
                    + " of its attack damage a second (at least " + b(DarkAngelDegeneration.FLESH_LEAST) + ").";
            case "turncoat_servants" -> "Servants within " + b(DarkAngelDegeneration.TURNCOAT_RADIUS) + " blocks, for "
                    + s(DarkAngelDegeneration.TURNCOAT_TICKS) + "s.";
            case "traitor_weapon" -> DarkAngelDegeneration.WEAPON_HITS + " blows within " + s(DarkAngelDegeneration.WEAPON_TICKS) + "s.";
            case "backlash" -> "Waits " + s(DarkAngelDegeneration.BACKLASH_TICKS) + "s; returns x" + b(DarkAngelDegeneration.BACKLASH_RETURN) + ".";
            case "mass_degeneration" -> b(DarkAngelDegeneration.MASS_RADIUS) + " blocks, " + s(DarkAngelDegeneration.MASS_TICKS) + "s.";
            case "bear_the_sin" -> "Reach " + b(DarkAngelSin.BEAR_RANGE) + " blocks, " + s(DarkAngelSin.BEAR_TICKS) + "s.";
            case "blood_sacrifice" -> pct(DarkAngelSin.BLOOD_PRICE) + " of your health; Strength II " + s(DarkAngelSin.BLOOD_TICKS) + "s; "
                    + pct(DarkAngelSin.BLOOD_REFUND) + " of your spirituality back.";
            case "scapegoat" -> "Marked " + s(DarkAngelSin.GOAT_TICKS) + "s; once.";
            case "sin_returned" -> b(DarkAngelSin.RETURN_RADIUS) + " blocks; " + b(DarkAngelSin.RETURN_BASE) + " + "
                    + b(DarkAngelSin.RETURN_MULTIPLIER) + "x the sin borne.";
            case "sacrifice_for_hope" -> b(DarkAngelSin.HOPE_RADIUS) + " blocks.";
            case "release_dependent" -> "Serves " + s(DarkAngelDependents.DEPENDENT_TICKS) + "s. Souls kept: 3 at Shepherd (5), 6 at Black Knight (4), "
                    + "12 at Profane Presbyter (2), 22 at Dark Angel (1).";
            case "command" -> "Reach " + b(DarkAngelDependents.COMMAND_RANGE) + " blocks.";
            case "devour_dependent" -> "Free. " + pct(DarkAngelDependents.DEVOUR_SPIRITUALITY) + " of your spirituality back.";
            case "recall", "release_all" -> "Dependents within " + b(DarkAngelDependents.FIND_RANGE) + " blocks.";
            case "sea_of_darkness" -> b(DarkAngelOcean.SEA_RADIUS) + " blocks wide, " + s(DarkAngelOcean.SEA_TICKS) + "s; holds up to "
                    + DarkAngelOcean.SWALLOWED_MOST + " shots.";
            case "drowning_dark" -> DarkAngelOcean.DROWN_SECONDS + "s; " + b(DarkAngelOcean.DROWN_DAMAGE) + " damage a second.";
            case "return_the_swallowed" -> b(DarkAngelOcean.RETURN_DAMAGE) + " damage a bolt.";
            case "dark_angel_form" -> s(DarkAngelFallen.FORM_TICKS) + "s; aura " + b(DarkAngelFallen.FORM_AURA) + " blocks.";
            case "awaken_depravity" -> b(DarkAngelFallen.DEPRAVITY_RADIUS) + " blocks, " + s(DarkAngelFallen.DEPRAVITY_TICKS) + "s.";
            case "monsters_of_darkness" -> DarkAngelFallen.MONSTERS_COUNT + " monsters for " + s(DarkAngelFallen.MONSTERS_TICKS) + "s.";
            case "divine_grazing" -> "Reach " + b(DarkAngelFallen.GRAZING_RANGE) + " blocks; wounds it by " + pct(DarkAngelFallen.GRAZING_WOUND)
                    + " of its max health.";
            case "grazed_power" -> "Costs " + b(DarkAngelFallen.GRAZED_COST_MULTIPLIER) + "x the ability's own price.";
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
