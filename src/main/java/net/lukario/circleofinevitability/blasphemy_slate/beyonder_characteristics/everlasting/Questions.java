package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.combat.Riddle;
import net.minecraft.util.RandomSource;

import java.util.List;

/**
 * What The Question asks (EverlastingQuestion). A question of your own is one line in ALL: the question (under 65 letters: it is one line
 * on the screen), then three answers (under 25), each with the fate it carries. Every question carries all three fates once, in any order.
 * Under the mouse an answer shows the hint of its fate, so whoever has been asked before can choose what they can bear.
 */
final class Questions {

    /** Where an answer leads. */
    enum Fate {
        /** It stands still for good, or for as long as that thought holds. */
        STONE("It would be quiet there. Nothing would move."),
        /** It cannot tell any more who is who. */
        MADNESS("It is almost funny, if you think about it."),
        /** What it was held together by gives way. */
        LOSS("Something in you lets go as you read it.");

        final String hint;

        Fate(String hint) {
            this.hint = hint;
        }
    }

    /** One way out: what is said, where it leads. */
    record Answer(String text, Fate fate) {}

    /** A question and its three answers, in the order they stand on the screen. */
    record Question(String text, List<Answer> answers) {
        /** As a player reads it. */
        List<Riddle.Answer> onScreen() {
            return answers.stream().map(answer -> new Riddle.Answer(PICTURES[answers.indexOf(answer)], answer.text, answer.fate.hint)).toList();
        }
    }

    /** The pictures over the three answers. They say nothing about the fate. */
    private static final String[] PICTURES = {EverlastingFx.SMALL + "sigil_silver", EverlastingFx.SMALL + "sigil_formless", EverlastingFx.SMALL + "sigil_lead"};

    static final List<Question> ALL = List.of(
            ask("If you stopped thinking now, who would notice first?", stone("Nobody"), mad("The one behind me"), loss("I would")),
            ask("Which of your memories did you make up?", loss("The first one"), stone("None of them"), mad("This one")),
            ask("You left a room once and never came out. Where are you?", stone("Still in it"), loss("I was the room"), mad("Right behind you")),
            ask("How many times have you been asked this?", mad("Every night"), loss("I stopped counting"), stone("Never before")),
            ask("What was there before you opened your eyes?", loss("Somebody else"), mad("My other eyes"), stone("The same dark")),
            ask("If your shadow moved first, would you follow it?", mad("I always have"), stone("I would stand still"), loss("It is not mine")),
            ask("Who is it that listens when you talk to yourself?", stone("A wall"), mad("All of us"), loss("Nobody, any more")),
            ask("A door is painted on a wall. What is behind it?", mad("Whoever painted it"), stone("The wall"), loss("What I came from")),
            ask("How much can be taken from you before you are not you?", loss("It is gone already"), stone("Nothing can"), mad("Try it")),
            ask("You wake up in your bed. How do you know it was the last time?", stone("I never got up"), loss("I do not"), mad("The bed told me")),
            ask("If all you know came from one voice, whose is this thought?", mad("Say it again"), loss("The voice's"), stone("I have none")),
            ask("What does the thing in the mirror do when you walk away?", stone("It waits"), mad("It laughs"), loss("It lives my life")),
            ask("You may keep one name in the world. Whose?", loss("Not mine"), mad("There are too many"), stone("The one on the stone")),
            ask("When did you decide to read this question?", stone("I am still deciding"), loss("I did not decide"), mad("Before you wrote it")));

    private Questions() {}

    static Question any(RandomSource random) {
        return ALL.get(random.nextInt(ALL.size()));
    }

    private static Question ask(String text, Answer... answers) { return new Question(text, List.of(answers)); }
    private static Answer stone(String text) { return new Answer(text, Fate.STONE); }
    private static Answer mad(String text) { return new Answer(text, Fate.MADNESS); }
    private static Answer loss(String text) { return new Answer(text, Fate.LOSS); }
}
