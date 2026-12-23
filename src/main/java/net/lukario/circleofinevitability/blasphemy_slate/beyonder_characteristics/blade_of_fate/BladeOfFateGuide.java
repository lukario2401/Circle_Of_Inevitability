package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.blade_of_fate;

import net.lukario.circleofinevitability.combat.FateWeave;
import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityGuide.Card;
import net.lukario.circleofinevitability.menu.AbilityWheel;

import java.util.ArrayList;
import java.util.List;

import static net.lukario.circleofinevitability.menu.AbilityGuide.Gesture.*;

/**
 * The Eternal Edict Pathway's field guide (/sequence opens it). A wheel entry's summary is its .description(...) hover
 * text; its details come from details(key), built from the classes' constants. A new entry with no line there still gets a
 * card.
 */
public final class BladeOfFateGuide {

    private static final String RECAST = "Fire your last pick from this wheel without opening it. With no pick yet, the wheel opens.";

    private BladeOfFateGuide() {}

    public static AbilityGuide guide() {
        List<Card> cards = new ArrayList<>();
        key(cards, "Fate Sensation", 1, BladeOfFate.DREAMLESS, BladeOfFate.SENSATION, "Feel who is near and who hunts you, gather threads, step out of a blow.");
        key(cards, "Fate Symphony", 2, BladeOfFate.MUSICIAN, BladeOfFate.SYMPHONY, "Play the violin, and what already waits in a creature happens.");
        key(cards, "Fate Prying", 3, BladeOfFate.FATE_PRYER, BladeOfFate.PRYING, "See the threads between creatures and what they will do next.");
        key(cards, "Words of Fate", 4, BladeOfFate.MUTE, BladeOfFate.WORDS, "One sentence settles what happens. Then you keep silent.");
        key(cards, "False Death", 5, BladeOfFate.DECEASED, BladeOfFate.FALSE_DEATH, "Die without dying, and let the world believe that others are dead.");
        key(cards, "Fatebending", 6, BladeOfFate.FATEBENDER, BladeOfFate.FATEBENDING, "Bend, tie and cross fates, and become the women in white.");
        key(cards, "Weave, Judge, Gather", 7, BladeOfFate.FATES_ATTENDANT, BladeOfFate.EDICT, "Weave what will happen, judge by cutting, gather the river of fate.");
        wheel(cards, "Sensation", 1, BladeOfFate.SENSATION);
        wheel(cards, "Symphony", 2, BladeOfFate.SYMPHONY);
        wheel(cards, "Prying", 3, BladeOfFate.PRYING);
        wheel(cards, "Words", 4, BladeOfFate.WORDS);
        wheel(cards, "False Death", 5, BladeOfFate.FALSE_DEATH);
        wheel(cards, "Fatebending", 6, BladeOfFate.FATEBENDING);
        wheel(cards, "Edict", 7, BladeOfFate.EDICT);

        passive(cards, "Growth", "mythical_form", BladeOfFate.DREAMLESS, "Your powers grow as you advance.",
                "Every damaging ability is " + pct(BladeOfFate.GROWTH_PER_SEQUENCE) + " stronger for each Sequence past the one it unlocks at.");
        passive(cards, "Threads of Fate", "pluck_a_thread", BladeOfFate.DREAMLESS, "Many abilities gather threads of a creature's fate.",
                "Each thread you hold of it makes what you do to it " + pct(BladeOfFate.GRIP_PER_THREAD) + " stronger. You hold 3 of one creature at most, 5 from Sequence 7, "
                        + "7 from 4 and 9 from 1. One frays every 20s. The count shows when you look at it.");
        passive(cards, "Dreamless", "feel_the_flow", BladeOfFate.DREAMLESS, "No power of sleep or dreams takes you, and phantoms leave you alone.", "You also have a little Luck.");
        passive(cards, "Hears What Hides", "close_your_eyes", BladeOfFate.MUSICIAN, "Hidden and invisible creatures near you show.",
                "Within " + b(BladeOfFatePassives.HEARING) + " blocks. You are told which side the nearest one is on.");
        passive(cards, "Danger Premonition", "read_ahead", BladeOfFate.FATE_PRYER, "A thread twitches about a second before a blow, a shot or a blast lands.",
                "Within " + b(BladeOfFatePassives.DANGER_RANGE) + " blocks. You also have Speed I.");
        passive(cards, "Mute", "it_cannot_be_avoided", BladeOfFate.MUTE, "Sculk sensors and wardens do not hear you.", "Breaking blocks and opening doors is still heard.");
        passive(cards, "Deceased", "false_death", BladeOfFate.DECEASED, "The undead leave you alone until you strike one. You need no air.",
                "Poison, wither and hunger do not take hold. A search from further than " + b(BladeOfFatePassives.SEARCHED_FROM) + " blocks finds a dead man.");
        passive(cards, "Partial Godhood", "bend_fate", BladeOfFate.FATEBENDER, "More health, Resistance I, and half of any Misfortune.",
                BladeOfFatePassives.GODHOOD_HEALTH / 2 + " more hearts, and " + BladeOfFatePassives.GODHOOD_HEALTH_MORE / 2
                        + " for each Sequence past 4. What holds, frightens or confuses you lasts half as long.");
        passive(cards, "Prayers to the Weaver", "the_loom", BladeOfFate.FATES_ATTENDANT, "You hear prayers to the Goddess of Fate.", "From a Ritual Table within " + b(BladeOfFatePassives.PRAYER_HEARING) + " blocks. Answering costs " + BladeOfFatePassives.PRAYER_COST + " spirituality and brings you "
                        + BladeOfFatePassives.PRAYER_LEVELS + " of their levels. You also have Regeneration I.");
        passive(cards, "Eyeless", "eyeless", BladeOfFate.WEB_WEAVER, "You do not need eyes: you see by threads.",
                "Everything alive within " + b(BladeOfFatePassives.EYELESS_SIGHT) + " blocks that your eyes would miss shows through walls. Nothing can blind you, and you see in the dark.");
        passive(cards, "Severing Blows", "severing_blows", BladeOfFate.BLADE, "Your plain blows cut into fate.", pct(BladeOfFatePassives.SEVERING_PAST_ARMOUR) + " of each blow goes past armour. What is left below "
                + pct(BladeOfFatePassives.SEVERING_ENDS) + " of its health ends (bosses " + pct(BladeOfFatePassives.SEVERING_ENDS_BOSS) + "). Once a second a blow gathers a thread. You also have Strength II.");
        passive(cards, "Eternal Life", "eternal_life", BladeOfFate.ETERNAL_EDICT, "Killed, you come back out of the river of fate.", "It needs " + BladeOfFateJudgement.LIVES[0] + " other lives within " + b(BladeOfFateJudgement.LIVES_RADIUS) + " blocks, and keeps you " + s(BladeOfFateJudgement.RETURN_TICKS[0])
                        + "s. Again within ten minutes: " + BladeOfFateJudgement.LIVES[1] + ", then " + BladeOfFateJudgement.LIVES[2] + ", then " + BladeOfFateJudgement.LIVES[3] + " lives. You also have Resistance II.");
        return new AbilityGuide("Eternal Edict", cards);
    }

    /** The numbers of an entry; "" when its hover text already says all. */
    static String details(String key) {
        return switch (key) {
            case "feel_the_flow" -> b(BladeOfFateSensation.FLOW_RADIUS) + " blocks, " + b(BladeOfFateSensation.FLOW_RADIUS_PER_SEQUENCE) + " more for each Sequence past 9, "
                    + b(BladeOfFateSensation.FLOW_RADIUS_MOST) + " at most. " + s(BladeOfFateSensation.FLOW_TICKS) + "s.";
            case "pluck_a_thread" -> "Reach " + b(BladeOfFateSensation.PLUCK_RANGE) + " blocks, " + b(BladeOfFateSensation.PLUCK_RANGE_PER_SEQUENCE) + " more for each Sequence past 9. "
                    + b(BladeOfFateSensation.PLUCK_DAMAGE) + " damage, 1 thread.";
            case "follow_the_thread" -> s(BladeOfFateSensation.FOLLOW_TICKS) + "s, or until you are within " + b(BladeOfFateSensation.FOLLOW_ENDS) + " blocks.";
            case "feel_the_change" -> s(BladeOfFateSensation.CHANGE_TICKS) + "s: 1 blow, 2 from Sequence 7, 3 from 4.";
            case "fate_symphony" -> b(BladeOfFateSymphony.RADIUS) + " blocks. " + b(BladeOfFateSymphony.MOVEMENT_DAMAGE) + " damage a movement; the crescendo after "
                    + s(BladeOfFateSymphony.CRESCENDO) + "s does " + b(BladeOfFateSymphony.CRESCENDO_DAMAGE) + " and calls up to " + BladeOfFateSymphony.CRESCENDO_FATES + " fates. "
                    + "A blow for " + pct(BladeOfFateSymphony.BROKEN_BY) + " of your health breaks it off.";
            case "phrase_for_one" -> "Reach " + b(BladeOfFateSymphony.PHRASE_RANGE) + " blocks. " + b(BladeOfFateSymphony.PHRASE_DAMAGE) + " damage, 1 thread.";
            case "gentle_movement" -> "Heals " + b(BladeOfFateSymphony.GENTLE_HEAL) + ". Lengthened effects last " + BladeOfFateSymphony.GENTLE_LONGEST / 1200 + " minutes at most.";
            case "prepare_a_score" -> "Kept through death and restarts.";
            case "close_your_eyes" -> b(BladeOfFateSymphony.HEARING) + " blocks.";
            case "pry_into_fate" -> s(BladeOfFatePrying.PRY_TICKS) + "s, up to " + BladeOfFatePrying.PRY_THREADS + " threads.";
            case "read_one_thread" -> "Reach " + b(BladeOfFatePrying.READ_RANGE) + " blocks. What hides itself from divination cannot be read.";
            case "read_ahead" -> s(BladeOfFatePrying.AHEAD_TICKS) + "s. A turned blow reaches " + b(BladeOfFatePrying.AHEAD_REACH) + " blocks, and lands on its own striker with half its strength.";
            case "foretell" -> "Reach " + b(BladeOfFatePrying.FORETELL_RANGE) + " blocks. " + b(BladeOfFatePrying.FORETELL_DAMAGE) + " damage when you are right.";
            case "it_cannot_be_avoided" -> "Reach " + b(BladeOfFateWords.AVOIDED_RANGE) + " blocks. " + b(BladeOfFateWords.AVOIDED_DAMAGE) + " damage and " + pct(BladeOfFateWords.SUFFERED_SHARE)
                    + " of all it has suffered (" + b(BladeOfFateWords.SUFFERED_MOST) + " more at most). No dodge, armour or shield stops it.";
            case "you_will_fall_here" -> "Reach " + b(BladeOfFateWords.FALL_RANGE) + " blocks. " + pct(BladeOfFateWords.FALL_PER_THREAD) + " more damage for each thread.";
            case "you_will_not_reach_me" -> "Reach " + b(BladeOfFateWords.REACH_RANGE) + " blocks. Its spells still reach you.";
            case "you_will_live" -> "Reach " + b(BladeOfFateWords.LIVE_RANGE) + " blocks.";
            case "false_death" -> "The body lies " + s(BladeOfFateDeath.BODY_TICKS) + "s or until it has taken " + b(BladeOfFateDeath.BODY_HEALTH) + " damage, and draws hunters from "
                    + b(BladeOfFateDeath.BODY_DRAWS) + " blocks.";
            case "prepared_death" -> "Wards against death that you wear are used up first.";
            case "rise_again" -> b(BladeOfFateDeath.RISE_DAMAGE) + " damage, and " + s(BladeOfFateDeath.RISE_FEAR) + "s of fear.";
            case "declared_dead" -> "Reach " + b(BladeOfFateDeath.DECLARED_RANGE) + " blocks.";
            case "bend_fate" -> "Reach " + b(BladeOfFateBending.BEND_RANGE) + " blocks, " + s(BladeOfFateBending.BEND_TICKS) + "s; shorter on bosses and players.";
            case "tie_fates" -> "Reach " + b(BladeOfFateBending.TIE_RANGE) + " blocks. Paid when you have chosen.";
            case "fated_meeting" -> "Paid when you have chosen. It must be in this world.";
            case "mythical_form" -> "The weaver at Sequence 4, the gatherer beside her at 3, all three at 2. It has no end from Sequence 1, and at 0 you tower.";
            case "destiny_thread" -> "The thread is an item: give it away, or keep it safe.";
            case "the_loom" -> FateWeave.whens().size() + " Whens and " + FateWeave.thens().size() + " Thens. Weaves held: 3, 5, 7, 9 at Sequence 3, 2, 1, 0.";
            case "the_web" -> "Up to " + BladeOfFateLoom.WEB_MOST + " enemies for " + s(BladeOfFateLoom.WEB_TICKS) + "s; your next weave holds for all of them, at " + b(BladeOfFateLoom.WEB_PRICE) + " times its price.";
            case "woven_past" -> "Reach " + b(BladeOfFatePast.RANGE) + " blocks, " + s(BladeOfFatePast.SHORT) + " to " + s(BladeOfFatePast.LONG) + "s; shorter on bosses and players. One false memory at a time.";
            case "a_new_fate" -> "Drawn from " + BladeOfFatePast.allFates().size() + " fates, " + s(BladeOfFatePast.FATE_TICKS) + "s. A new one takes the place of the old.";
            case "the_blade" -> b(BladeOfFateBlade.BLADE_DAMAGE) + " damage a full swing, " + s(BladeOfFateBlade.BLADE_TICKS) + "s. A boss ends below " + pct(BladeOfFateBlade.ENDS_BOSS_BELOW) + ".";
            case "sever" -> "Reach " + b(BladeOfFateBlade.SEVER_RANGE) + " blocks; uses every thread you hold of it. Its Life: " + b(BladeOfFateBlade.LIFE_DAMAGE) + " damage and " + b(BladeOfFateBlade.LIFE_PER_THREAD) + " for each thread.";
            case "final_judgement" -> b(BladeOfFateJudgement.JUDGEMENT_DAMAGE) + " damage and " + b(BladeOfFateJudgement.JUDGEMENT_PER_THREAD) + " for each thread. Up to " + BladeOfFateJudgement.JUDGEMENT_MOST
                    + " are judged, and the threads are used up. A boss ends below " + pct(BladeOfFateJudgement.JUDGEMENT_ENDS_BOSS) + ".";
            case "river_of_fate" -> "Heals " + b(BladeOfFateJudgement.RIVER_HEALS) + " a second; saves each of you from death once every " + s(BladeOfFateJudgement.RIVER_SAVES_EVERY) + "s. Pick it again to let it run dry.";
            case "eternal_edict" -> "One edict at a time. A boss loses " + pct(BladeOfFateJudgement.EDICT_DEATH_BOSS) + " of its health instead of dying.";
            default -> "";
        };
    }

    private static void passive(List<Card> cards, String name, String icon, int sequence, String summary, String details) {
        cards.add(new Card("Passives", name, BladeOfFateFx.WHEEL + icon, summary, details, sequence, 0, 0, PASSIVE, 0, 0));
    }

    private static void key(List<Card> cards, String name, int key, int sequence, AbilityWheel wheel, String summary) {
        String icon = wheel.entries().getFirst().icon();
        cards.add(new Card("Abilities", name, icon, "Fire your last " + name + " pick.", RECAST, sequence, Card.VARIABLE_COST, 0, PRESS, key, 0));
        cards.add(new Card("Sneak", name + (wheel.showsAsList() ? " List" : " Wheel"), icon, summary,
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
