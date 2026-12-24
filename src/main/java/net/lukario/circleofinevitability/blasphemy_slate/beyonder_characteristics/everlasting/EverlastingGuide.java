package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.combat.Creed;
import net.lukario.circleofinevitability.combat.Remarks;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Voice;
import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityGuide.Card;
import net.lukario.circleofinevitability.menu.AbilityGuide.Notes;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Resonance;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntFunction;
import java.util.stream.Collectors;

import static net.lukario.circleofinevitability.menu.AbilityGuide.Gesture.*;

/**
 * The Everlasting Pathway's field guide (/sequence opens it). A wheel entry's summary is its .description(...) hover text; its
 * details come from details(key), built from the classes' constants. What belongs to one entry (the remarks, the favours, the
 * forms, the creeds) stands as more cards in the section of its key.
 *
 * A new gate, a new Great Old One, a new favour, a new creed and a new kind of Critique show by themselves. A new key is one line in KEYS,
 * a new passive one line in passives(), a new remark one line in remarkDoes(...), a new entry of a wheel one line in details(...).
 */
public final class EverlastingGuide {

    /** One key: its sections' name, what it is about and its wheel. */
    private record Key(String name, int slot, int sequence, AbilityWheel wheel, String summary) {}

    private static final List<Key> KEYS = List.of(
            new Key("Initiation", 1, Everlasting.INITIATOR, Everlasting.INITIATION, "Climb the ladder, open the gates, and speak the Word each gate taught you."),
            new Key("Commentary", 2, Everlasting.COMMENTATOR, Everlasting.COMMENTARY, "See what they are about to do, and say something about it."),
            new Key("Oratory", 3, Everlasting.ORATOR, Everlasting.ORATORY, "Speak to a crowd: friends grow stronger, enemies start to listen."),
            new Key("Song", 4, Everlasting.SINGER, Everlasting.SONG, "One melody for each gate. It swells for as long as nobody makes you stop."),
            new Key("Secrets", 5, Everlasting.SECRET_TRANSMITTER, Everlasting.SECRETS, "Plant living Secrets in their hearts, then wake them with the Song or Word of the same gate."),
            new Key("Philosophy", 6, Everlasting.PHILOSOPHER, Everlasting.PHILOSOPHY, "Draw them into a question they cannot answer, or live by a doctrine for a while."),
            new Key("The Voice", 7, Everlasting.MESSENGER, Everlasting.THE_VOICE, "Carry the letters of the Great Old Ones, and in the end be the one who speaks."));

    static final String RULES = "How it works", GATES = "The gates", OLD_ONES = "Great Old Ones", PASSIVES = "Passives";
    /** So many questions stand on one card. */
    private static final int ON_A_CARD = 7;
    private static final String RECAST = "Fire your last pick from this wheel without opening it. With no pick yet, the wheel opens.";

    private EverlastingGuide() {}

    public static AbilityGuide guide() {
        List<Card> cards = new ArrayList<>();
        for (Key key : KEYS) key(cards, key);
        rules(cards);
        for (Heaven heaven : Heaven.all()) cards.add(gate(heaven));
        for (Key key : KEYS) for (var entry : key.wheel.entries()) {
            cards.add(Card.wheel(key.name, key.slot, SNEAK_WHEEL, entry, entry.description(null), details(entry.key())));
        }
        remarks(cards);
        favours(cards);
        fates(cards);
        questions(cards);
        forms(cards);
        for (EverlastingCreeds.Faith faith : EverlastingCreeds.all()) cards.add(creed(faith));
        for (GreatOldOne one : GreatOldOnes.all()) cards.add(oldOne(one));
        passives(cards);
        return new AbilityGuide(Everlasting.PATHWAY, cards);
    }

    // =========================
    // What is true for one player: the gates
    // =========================

    /** Which gates are open, how much room is left, and which Words, melodies and Secrets wait behind a closed one. */
    static Notes notes(ServerPlayer player) {
        Notes notes = new Notes();
        int sequence = Everlasting.sequenceOf(player), room = Gates.room(sequence), left = Gates.roomLeft(player);
        List<Heaven> open = Gates.open(player);
        for (Heaven heaven : Heaven.all()) {
            if (open.contains(heaven)) {
                notes.card(nameOf(heaven), "Open");
                continue;
            }
            boolean full = heaven != Heaven.FORMLESS && left <= 0 && sequence <= heaven.sequence();
            notes.missing(nameOf(heaven), full ? "Closed, no room left" : "Closed");
            behind(notes, sequence, heaven.word(), heaven.sequenceOr(Everlasting.INITIATOR));
            behind(notes, sequence, heaven.melody(), heaven.sequenceOr(Everlasting.SINGER));
            behind(notes, sequence, heaven.secret(), heaven.sequenceOr(Everlasting.SECRET_TRANSMITTER));
        }
        boolean formless = open.contains(Heaven.FORMLESS);
        return notes.headline(GATES, open.size() - (formless ? 1 : 0) + " of " + room + " gates open"
                + (formless ? ", and the Formless Door" : "") + (left > 0 ? ". Midoro's Worship opens more." : "."));
    }

    /** It could be cast already, if only its gate stood open. */
    private static void behind(Notes notes, int sequence, String name, int from) {
        if (sequence <= from) notes.missing(name, "Closed");
    }

    private static Card gate(Heaven heaven) {
        boolean door = heaven == Heaven.FORMLESS;
        String opens = door ? "It stands behind the seven, opens in Midoro's Worship from Sequence " + heaven.sequence() + ", and needs no room."
                : "Heaven of " + (heaven.planet.equals("Moon") || heaven.planet.equals("Sun") ? "the " : "") + heaven.planet + ". You open it in Midoro's Worship when it is offered and you have room.";
        return new Card(GATES, nameOf(heaven), heaven.openPicture(), heaven.insight(),
                opens + "\nWord: " + heaven.word() + from(heaven, Everlasting.INITIATOR)
                        + "\nMelody: " + heaven.melody() + from(heaven, Everlasting.SINGER)
                        + "\nSecret: " + heaven.secret() + from(heaven, Everlasting.SECRET_TRANSMITTER) + ". " + wokenBy(heaven),
                heaven.sequence(), 0, 0, PASSIVE, 0, 0);
    }

    private static String nameOf(Heaven heaven) { return heaven.name; }

    private static String from(Heaven heaven, int key) { return " (Sequence " + heaven.sequenceOr(key) + ")"; }

    /** "Woken by the climax of Dirge, and by the Leaden Word at half strength." */
    private static String wokenBy(Heaven heaven) {
        return "Woken by the climax of " + heaven.melody() + ", and by the " + heaven.word() + " at " + word(EverlastingWords.WAKES) + " strength"
                + (heaven == Heaven.FORMLESS ? "." : ". The climax of The Unsung wakes it too.");
    }

    // =========================
    // How it works
    // =========================

    private static void rules(List<Card> cards) {
        rule(cards, "The ladder", EverlastingFx.WHEEL + "midoros_worship", Everlasting.INITIATOR, "Gates you open in Midoro's Worship give you nearly everything you can do.",
                "Room for gates at Sequence 9 to 0: " + row(Gates::room) + ". A gate stays open for good, through death too. Each worship offers " + Gates.OFFERED
                        + " closed gates, other ones each time, and from Sequence " + Everlasting.PHILOSOPHER + " all of them. With no room left you may close one for another. The Formless Door comes from Sequence "
                        + Heaven.FORMLESS.sequence() + " and needs no room.");
        rule(cards, "Same gate, same key", EverlastingFx.WHEEL + "secret_iron", Everlasting.SECRET_TRANSMITTER, "Each gate has a Word, a melody and a Secret. The first two wake the third.",
                "A melody's climax wakes the Secret of its gate in everyone who hears it. The gate's Word does so at " + word(EverlastingWords.WAKES) + " strength, but at once. The Unsung and Open Secret wake Secrets of any gate. "
                        + "So plant what you can sing: " + Heaven.LEAD.secret() + " with " + Heaven.LEAD.melody() + ", " + Heaven.MIXED.secret() + " with " + Heaven.MIXED.melody() + ".");
        rule(cards, "Resonance", EverlastingFx.SMALL + "resonance", Everlasting.INITIATOR, "How deep your voice sits in someone, from 0 to 100. Everything you say or sing adds to it.",
                "From Sequence " + Everlasting.COMMENTATOR + " you see it when you look at a creature. It adds up to " + pct(Everlasting.SWAY) + " to your damage on it. "
                        + s(Resonance.QUIET) + "s after it last heard you it fades by " + n(Resonance.FADE) + " a second, by " + n(Resonance.FADE * EverlastingGaze.PERFECT_PITCH_FADE) + " from Sequence "
                        + Everlasting.SINGER + ", and never from Sequence " + Everlasting.VOICE + ". Its death ends it.");
        rule(cards, "Stages of Resonance", EverlastingFx.WHEEL + "voice_of_the_heart", Everlasting.INITIATOR, Arrays.stream(Resonance.Stage.values()).filter(stage -> stage.from > 0).map(stage -> stage.title + " " + stage.from).collect(Collectors.joining(", ")) + ".",
                "Listening: you sense it through walls, and Secrets take root.\nMoved: it does " + pct(Resonance.MOVED_LESS) + " less damage to you, can be Persuaded, and its Secrets ripen " + times(EverlastingSecrets.MOVED_PACE) + " as fast.\n"
                        + "Convinced: it can be your Mouthpiece, stand with you, and finds no way out of The Question.\nEnthralled: nothing you hold it with is shortened, and it can refuse you nothing.");
        rule(cards, "Who listens", EverlastingFx.WHEEL + "read_the_heart", Everlasting.INITIATOR, "Some give you less Resonance than others, and what has no mind gives none.",
                "Bosses gain " + pct(Resonance.SCALE_BOSS) + " of it, players " + pct(Resonance.SCALE_PLAYER) + ", the undead " + pct(Resonance.SCALE_UNDEAD) + ", golems and other made things nothing. "
                        + pct(1 - Resonance.SCALE_SEQUENCE) + " less for each Sequence it stands above you, but never under " + pct(Resonance.SCALE_LEAST) + ".\nA crowd carries a voice: every other listener of a speech or a song adds "
                        + pct(Resonance.CROWD) + ", up to " + pct(Resonance.CROWD_MOST) + ".");
        rule(cards, "Your voice", EverlastingFx.WHEEL + "let_me_finish", Everlasting.INITIATOR, "Whoever cannot hear you is safe from most of what you say.",
                "Each solid block between you takes " + n(Voice.WALL) + " blocks off your reach, " + Voice.WALLS_COUNTED + " blocks at most count. A low wall does not matter. Under water you are heard " + word((float) Voice.UNDER_WATER)
                        + " as far. The deaf and the deeply asleep hear nothing. Secrets are planted in the heart, past walls and deafness, and from Sequence " + Everlasting.VOICE + " your whole voice sounds there.");
        rule(cards, "Mouthpieces", EverlastingFx.WHEEL + "mouthpiece", Everlasting.ORATOR, "Everything you say and sing sounds from their mouths too.",
                "Each listener hears the nearest mouth, so a Mouthpiece carries your Words, Songs and Secrets round corners and far past your own reach. You see up to " + n(EverlastingWords.LOOK)
                        + " blocks for a Word said by one. Bodies of thought are mouths as well, and take nobody's place.");
        rule(cards, "A song", EverlastingFx.WHEEL + "song_bronze", Everlasting.SINGER, EverlastingSongs.ROUND + " bars of " + s(EverlastingMelodies.BAR) + "s make a round. The last bar is the climax.",
                "Every round swells it by " + pct(EverlastingSongs.SWELL_EACH) + ", " + EverlastingSongs.SWELL + " times at most. Changing the melody keeps the swell and is free, but The Unsung costs the difference. Picking it again ends it. You walk "
                        + pct(EverlastingSongs.SLOW) + " slower. A silence, a stun or one blow for " + pct(EverlastingSongs.HEAVY_BLOW) + " of your health breaks it off. From Sequence " + Everlasting.PHILOSOPHER
                        + " your Mouthpieces go on with the melody before at half strength: two songs at once.");
        rule(cards, "A living Secret", EverlastingFx.WHEEL + "open_secret", Everlasting.SECRET_TRANSMITTER, "It lies still, then it lives, then it is ripe, and woken it does its worst.",
                "Living after " + s(LivingSecrets.SEED) + "s, ripe " + s(LivingSecrets.RIPENS) + "s later, " + times(EverlastingSecrets.MOVED_PACE) + " as fast in whoever is Moved. It lasts " + s(LivingSecrets.LASTS) + "s and rests while its host sleeps. One heart holds "
                        + row(sequence -> EverlastingSecrets.ROOM[sequence], Everlasting.SECRET_TRANSMITTER) + " of yours at Sequence 5 to 0, one of each kind. When the host dies it leaps to an enemy within " + n(LivingSecrets.LEAPS)
                        + " blocks, but a woken one is gone. Milk or a cleanse takes out the youngest.");
        rule(cards, "Holds", EverlastingFx.WHEEL + "the_question", Everlasting.INITIATOR, "Stuns, sleep, silence and the like are shorter on the great.",
                "Bosses " + pct(Spells.BOSS_HOLD) + " as long, players " + pct(Spells.PLAYER_HOLD) + ". Not if they are Enthralled, and not if He has just spoken through you at Sequence " + Everlasting.ATTENDANT + " or " + Everlasting.VOICE + ".");
        rule(cards, "Ravings", EverlastingFx.SMALL + "ravings", Everlasting.SECRET_TRANSMITTER, "How loud He is in you, from 0 to 100. The price of the higher keys, and a part of their strength.",
                "Every point adds " + share(Everlasting.RAVING / EverlastingRavings.MOST) + " to your damage, up to " + pct(Everlasting.RAVING) + ". You see the number by your hotbar. From " + EverlastingRavings.LOUD + " you hear Him whisper, from " + EverlastingRavings.RED
                        + " red script creeps in from the edge of the screen. A relog does not end it, a death does.");
        rule(cards, "Louder and quieter", EverlastingFx.WHEEL + "dangerous_knowledge", Everlasting.SECRET_TRANSMITTER, "What raises your Ravings, and what lowers them.",
                "Up: a Secret " + EverlastingSecrets.PLANT_RAVINGS + ", The Question " + EverlastingQuestion.QUESTION_RAVINGS + ", Nihilism " + EverlastingPhilosophy.NIHILISM_RAVINGS + ", Dangerous Knowledge " + EverlastingSecrets.READ_RAVINGS
                        + ", The True Name " + EverlastingVoice.NAME_RAVINGS + ", the Sequence 4 form " + EverlastingForms.RAVINGS_A_SECOND + " a second, and all you cast while you Listen to Him.\nDown: 1 every " + s(EverlastingRavings.FALL)
                        + "s once you have cast nothing for " + s(EverlastingRavings.CALM) + "s, Materialism " + -EverlastingPhilosophy.MATERIALISM_RAVINGS + ", Stoicism " + -EverlastingPhilosophy.STOICISM_RAVINGS + ". A night in a bed ends them.");
        rule(cards, "At 100 He speaks", EverlastingFx.WHEEL + "the_inextinguishable_ravings", Everlasting.SECRET_TRANSMITTER, "Let your Ravings reach 100 and He uses your mouth. A disaster at first, later a gift.",
                "Sequence 5 and 4: all within " + n(EverlastingRavings.BURST_RANGE) + " blocks who hear, friends too, take " + n(EverlastingRavings.BURST_DAMAGE) + " damage. You cannot act for " + s(EverlastingRavings.BURST_STUN) + "s, lose "
                        + pct(EverlastingRavings.BURST_HEALTH) + " of your health, never the last heart, and gain " + EverlastingRavings.BURST_CORRUPTION + " corruption. Back to " + EverlastingRavings.AFTER_BURST
                        + ".\nSequence 3: only enemies are hurt, you lose nothing. Back to " + EverlastingRavings.AFTER_BURST + ".\nSequence 2 and 1: your next ability cannot be resisted and does " + pct(EverlastingRavings.IRRESISTIBLE - 1)
                        + " more. Back to 0.\nSequence 0: always 100, and nothing happens.");
        rule(cards, "Growth", EverlastingFx.WHEEL + "review", Everlasting.INITIATOR, "Your powers grow as you advance, and nothing here has a cooldown.",
                "Damage in points is " + pct(Everlasting.GROWTH_PER_SEQUENCE) + " higher for each Sequence past the one the ability unlocks at, and Resonance and Ravings multiply on top. Shares of health do not grow. "
                        + "Spirituality, Resonance and Ravings are your only limits.");
    }

    // =========================
    // More cards for some entries
    // =========================

    /** Every remark, the weightiest first: when it is made, what it does, how it sounds. */
    private static void remarks(List<Card> cards) {
        List<Remarks.Remark> all = Remarks.TAUNTS.all();
        for (int i = 0; i < all.size(); i++) {
            Does does = remarkDoes(all.get(i).id());
            String words = all.get(i).words().stream().map(line -> "\"" + line + "\"").collect(Collectors.joining(" "));
            cards.add(new Card("Commentary", does.when, EverlastingFx.WHEEL + does.icon, does.what, "Place " + (i + 1) + " of " + all.size() + ": the first that fits is said."
                    + "\n" + words,
                    Everlasting.COMMENTATOR, EverlastingCommentary.REMARK_COST, 0, SNEAK_WHEEL, 2, 0));
        }
    }

    /** When a remark is made (the card's name), its picture and what it does. */
    record Does(String when, String icon, String what) {}

    /** The numbers stand in combat/Remarks. Null words for one that is not known here would be a hole: it says so instead. */
    static Does remarkDoes(String id) {
        return switch (id) {
            case "casts" -> new Does("Remark: it casts", "let_me_finish", "The power it prepares is broken off, and it has none for 2s.");
            case "runs" -> new Does("Remark: it runs away", "persuade_away", "It stands where it is for 1.5s.");
            case "burns" -> new Does("Remark: it burns", "secret_gold", "It burns 5s longer, and 1 damage a second hotter.");
            case "wounded" -> new Does("Remark: it is wounded", "word_mixed", "Under 40% health: 2 more damage, and it bleeds 1 a second for 5s.");
            case "airborne" -> new Does("Remark: it is in the air", "word_lead", "It comes down hard: 3 damage, and too heavy to fly for 1.5s.");
            case "wades" -> new Does("Remark: it stands in water", "secret_lead", "It is heavy and slow for 5s.");
            case "missed" -> new Does("Remark: it has just missed", "sow_doubt", "40% of its blows miss for 5s. A blow you blocked counts as a miss.");
            case "armed" -> new Does("Remark: it holds a weapon", "persuade_drop", "It lets go of it for 2s.");
            case "great" -> new Does("Remark: it is a boss", "review", "It does 15% less damage for 6s.");
            case "alone" -> new Does("Remark: it is alone", "secret_formless", "No friend within 12 blocks: it is afraid of you for 4s.");
            case "crowd" -> new Does("Remark: it is in a crowd", "song_mixed", "Three of its own within 8 blocks: the nearest one turns on it for 5s.");
            case "hunts" -> new Does("Remark: it hunts you", "word_tin", "It loses sight of you for 3s.");
            case "still" -> new Does("Remark: it stands still", "persuade_lie_down", "It takes 15% more damage for 6s.");
            case "dull" -> new Does("Remark: nothing fits", "remark", "It is weak for 4s.");
            default -> new Does("Remark: " + id, "remark", "It hits home.");
        };
    }

    private static void favours(List<Card> cards) {
        for (EverlastingOratory.Plea plea : EverlastingOratory.Plea.values()) {
            cards.add(new Card("Oratory", "Persuade: " + plea.title.toLowerCase(java.util.Locale.ROOT), EverlastingFx.WHEEL + "persuade_" + plea.key, plea.what, favour(plea),
                    Everlasting.ORATOR, EverlastingOratory.PERSUADE_COST, 0, SNEAK_WHEEL, 3, 0));
        }
    }

    private static String favour(EverlastingOratory.Plea plea) {
        return switch (plea) {
            case AWAY -> "It walks for " + s(EverlastingOratory.AWAY_WALK) + "s. A blow from you reminds it.";
            case DROP -> "Its hands must hold something. Best against archers and heavy weapons.";
            case LIE_DOWN -> "Your blows do not get it up. Good before a slow, heavy ability.";
            case WITH_ME -> s(EverlastingOratory.STAND_TICKS) + "s, " + s(EverlastingOratory.STAND_MORE) + "s more for each Sequence past " + Everlasting.ORATOR + ". It goes for whoever you fight.";
            case TELL_ME -> "You read it in the chat. Whoever hides its thoughts tells nothing.";
        };
    }

    private static void fates(List<Card> cards) {
        cards.add(new Card("Philosophy", "The three fates", EverlastingFx.SMALL + "sigil_silver", "Where The Question leads whoever is Convinced (75 Resonance), and in small whoever answers it.",
                "Stone: " + s(EverlastingQuestion.STONE_TICKS) + "s a statue, taking " + pct(EverlastingQuestion.STONE_CUT) + " less damage.\nMadness: for " + s(EverlastingQuestion.MAD_TICKS)
                        + "s it attacks whoever is near; a player sees enemies that are not there.\nLoss of control: " + pct(EverlastingQuestion.LOSS) + " of its health, a boss " + pct(EverlastingQuestion.LOSS_BOSS) + ". Under " + pct(EverlastingQuestion.LOSS_KILLS)
                        + " health it dies, but no boss does.\nA player may choose one of three answers to be free at once: stone for " + s(EverlastingQuestion.SMALL_STONE) + "s, madness for " + s(EverlastingQuestion.SMALL_MAD) + "s or "
                        + pct(EverlastingQuestion.SMALL_LOSS) + " of their health. There are " + Questions.ALL.size() + " questions, and each answer hints at its fate. A Convinced player who lets the time pass meets the whole of it.",
                Everlasting.PHILOSOPHER, EverlastingQuestion.QUESTION_COST, 0, SNEAK_WHEEL, 6, 0));
    }

    /** What can be asked, a few on each card. */
    private static void questions(List<Card> cards) {
        for (int from = 0, page = 1; from < Questions.ALL.size(); from += ON_A_CARD, page++) {
            cards.add(new Card("Philosophy", "What is asked, page " + page, EverlastingFx.SMALL + "sigil_formless", "Some of the questions. Each has one answer that leads to stone, one to madness and one to a loss of control.",
                    Questions.ALL.stream().skip(from).limit(ON_A_CARD).map(Questions.Question::text).collect(Collectors.joining("\n")),
                    Everlasting.PHILOSOPHER, EverlastingQuestion.QUESTION_COST, 0, SNEAK_WHEEL, 6, 0));
        }
    }

    private static void forms(List<Card> cards) {
        for (int sequence = Everlasting.PHILOSOPHER; sequence >= Everlasting.EVERLASTING; sequence--) {
            EverlastingForms.Shape form = EverlastingForms.SHAPES[sequence];
            String name = Character.toUpperCase(form.name().charAt(0)) + form.name().substring(1);
            cards.add(new Card("Philosophy", "Form: " + name, EverlastingFx.WHEEL + "mythical_form", shape(sequence), "Your Mythical Form at Sequence " + sequence + ". It lasts " + (form.ticks() > 0 ? s(form.ticks()) + "s" : "until you end it")
                    + " and takes " + pct(form.cut()) + " off all damage. Enemies who hear you within " + n(form.range()) + " blocks gain " + n(form.resonance()) + " Resonance a second." + shapeAlso(sequence),
                    sequence, EverlastingForms.FORM_COST, 0, SNEAK_WHEEL, 6, 0));
        }
    }

    private static String shape(int sequence) {
        return switch (sequence) {
            case Everlasting.EVERLASTING -> "A towering empty robe with the Formless Door for a face. It flies.";
            case Everlasting.VOICE -> "No form at all. You fly, and nobody sees you.";
            case Everlasting.ATTENDANT -> "Black robes with only tentacles beneath. You fly.";
            case Everlasting.MESSENGER -> "Robes of sealed letters and wings of pages.";
            default -> "A cracked marble thinker whose voice leaks out as light.";
        };
    }

    private static String shapeAlso(int sequence) {
        return switch (sequence) {
            case Everlasting.EVERLASTING -> " You are " + n(EverlastingForms.SHAPES[sequence].size()) + " times as large and reach further.";
            case Everlasting.VOICE -> " Mobs notice you only within " + n(EverlastingForms.NOTICED) + " blocks, or for " + s(EverlastingForms.NOTICED_TICKS) + "s after you struck them.";
            case Everlasting.ATTENDANT -> " Every " + s(EverlastingForms.TENTACLE_EVERY) + "s a tentacle takes the nearest enemy within " + n(EverlastingForms.TENTACLE_RANGE) + " blocks: " + n(EverlastingForms.TENTACLE_DAMAGE)
                    + " damage, held " + s(EverlastingForms.TENTACLE_HOLD) + "s. It leaves peaceful creatures alone.";
            case Everlasting.MESSENGER -> " You fly slowly. Sprint in the air to glide fast where you look.";
            default -> " It costs " + EverlastingForms.RAVINGS_A_SECOND + " Raving a second and leaves " + EverlastingForms.CORRUPTION + " corruption.";
        };
    }

    private static Card creed(EverlastingCreeds.Faith faith) {
        return new Card("The Voice", "Creed: " + faith.name(), faith.icon(), faith.text(), believed(faith.id()), Everlasting.EVERLASTING, EverlastingCreeds.CREED_COST, 0, SNEAK_WHEEL, 7, 0);
    }

    /** What the text of a creed does not say. */
    private static String believed(String id) {
        return switch (id) {
            case "peace" -> "The whole blow comes back, and only the armour of whoever struck softens it. Falls, fire and hunger are nobody's blow. Your own abilities hurt nobody either, but your voice still sinks in. Best against an army or one who hits very hard.";
            case "each" -> "It holds for whatever has a mind. Players are not made to fight each other, but no healing or strength passes between them. Best against a crowd or a raid with healers.";
            case "devotion" -> "It works however far away they stand, as long as they are inside, and their armour counts, not yours. With nobody else there the blow hits you. Blows from your friends are not passed on. Best in a crowd you have already sung to.";
            case "asceticism" -> "Potions, absorption and wards are taken for good, and new ones last a second at most. Their armour works again as soon as they are outside. What their enchanted weapons add is gone too. Best against players and well armed mobs.";
            case "despair" -> "They have Slowness II, and while they stop they cannot strike or cast. What has no mind does not care. Best when you must hold out.";
            case "martyrdom" -> "Whoever rises is safe for " + s(Creed.SAVED_GRACE) + "s. It saves you as well, and the creed goes on. Whoever rose cannot rise again for " + s(EverlastingCreeds.RISES_AGAIN) + "s, also when you proclaim it anew. Best before a boss, with many friends around.";
            default -> "It holds for " + s(EverlastingCreeds.TICKS) + "s.";
        };
    }

    private static Card oldOne(GreatOldOne one) {
        return new Card(OLD_ONES, one.name(), one.icon(), "Letter: " + one.letterBrief() + ". Thought: " + one.thoughtBrief() + ".",
                "Its letter: " + one.letter() + "\nIts thought: " + one.thought() + "\nLetter from Sequence " + Everlasting.MESSENGER + ", thought from Sequence " + Everlasting.ATTENDANT + ".",
                Everlasting.MESSENGER, Card.VARIABLE_COST, 0, SNEAK_WHEEL, 7, 0);
    }

    // =========================
    // Passives
    // =========================

    private static void passives(List<Card> cards) {
        passive(cards, "Insights", EverlastingFx.SMALL + "gate_gold_open", Everlasting.INITIATOR, "Every open gate gives you its insight, always.",
                "What each does stands under The gates. A friend can have them for a while: one for " + minutes(EverlastingLadder.FRIENDS_KEEP) + " minutes from kneeling beside you, all of them for " + minutes(EverlastingSecrets.SHARE_TICKS) + " from Share Knowledge.");
        passive(cards, "Commentator's Ear", EverlastingFx.SMALL + "resonance", Everlasting.COMMENTATOR, "You hear a blow coming, and see how deep your voice sits.",
                "A soft sound " + s(EverlastingPassives.EAR_AHEAD) + "s before something from within " + n(EverlastingPassives.EAR_RANGE) + " blocks hits you. Look at a creature within " + n(EverlastingGaze.RANGE)
                        + " blocks to read its Resonance. Whoever is Listening shows through walls within " + n(EverlastingPassives.SENSES) + ".");
        passive(cards, "Carrying Voice", EverlastingFx.WHEEL + "address", Everlasting.ORATOR, "Your voice carries " + n(EverlastingGaze.CARRIES) + " blocks further, and villagers trade cheaper.",
                "It counts for everything that is heard: Words, Remarks, speeches, Songs and Secrets.");
        passive(cards, "Perfect Pitch", EverlastingFx.WHEEL + "song_silver", Everlasting.SINGER, "Silence and deafness last half as long on you.", "Your Resonance fades half as fast. A stun is no silence and lasts as long as ever.");
        passive(cards, "Shut Mind", EverlastingFx.WHEEL + "only_a_thought", Everlasting.SECRET_TRANSMITTER, "Nobody can read your thoughts.", "Powers that read minds or foresee what you do get no answer. From here on you have Ravings.");
        passive(cards, "Partial Godhood", EverlastingFx.WHEEL + "mythical_form", Everlasting.PHILOSOPHER, "More hearts, Resistance I, and a mind nobody weaker gets into.",
                "Hearts at Sequence 4 to 0: " + row(sequence -> EverlastingPassives.godhoodHealth(sequence) / 2, Everlasting.PHILOSOPHER) + ". Sleep, fear, charm and madness do not take you, and nobody lives in your body, unless an enemy above your Sequence is within "
                        + n(EverlastingPassives.OUTRANKED) + " blocks.");
        passive(cards, "Messenger", EverlastingFx.WHEEL + "sealed_letter", Everlasting.MESSENGER, "You hear who prays to the Inextinguishable Ravings, and true names do not harm you.",
                "At a Ritual Table within " + n(EverlastingPassives.PRAYER_HEARING) + " blocks. Answering costs " + EverlastingPassives.PRAYER_COST + " spirituality, frees them of fear, sleep and madness, and lends them an insight for " + minutes(EverlastingPassives.PRAYER_INSIGHT)
                        + " minutes. You get " + EverlastingPassives.PRAYER_LEVELS + " of their levels and " + n(EverlastingPassives.PRAYER_RESONANCE) + " Resonance.");
        passive(cards, "Pure Mind", EverlastingFx.WHEEL + "stoicism", Everlasting.ATTENDANT, "There is no body left to hurt.",
                "No hunger, drowning, falls, poison, wither or bleeding. Plain blows and shots do " + pct(1 - EverlastingPassives.PLAIN_LEFT) + " less. The powers of the Sun Pathway do " + pct(EverlastingPassives.LIGHT_MORE - 1) + " more.");
        passive(cards, "No Escape", EverlastingFx.WHEEL + "voice_of_the_heart", Everlasting.VOICE, "You sound in every heart, and nothing silences you.",
                "No wall, water or deafness keeps your voice out. Resonance never fades. Nothing takes your abilities from you but sleep and exile. " + pct(EverlastingPassives.PASSES_THROUGH) + " of plain blows and shots pass through nothing.");
        passive(cards, "Everlasting", EverlastingFx.WHEEL + "think_of_me", Everlasting.EVERLASTING, "Killed, you remain as a voice, for as long as someone remembers you.",
                "For " + s(EverlastingPassives.REMAINS_TICKS) + "s you are unseen and untouched, fly through walls, and can use Commentary and Oratory. Then you stand up at " + pct(EverlastingPassives.RETURNS_WITH)
                        + " health beside whoever has the most Resonance. Each time within " + minutes(EverlastingPassives.REMAINS_WITHIN) + " minutes takes twice as long, " + s(EverlastingPassives.REMAINS_MOST)
                        + "s at most. If nobody in this dimension has Resonance of yours, you die. A body of thought dies first.");
    }

    // =========================
    // The entries
    // =========================

    /** How an entry works and its numbers: what its hover text does not say. */
    static String details(String key) {
        Heaven heaven = Heaven.byId(key.substring(key.indexOf('_') + 1));
        if (heaven != null && key.startsWith("word_")) return aboutWord(heaven);
        if (heaven != null && key.startsWith("song_")) return aboutSong(heaven);
        if (heaven != null && key.startsWith("secret_")) return aboutSecret(heaven);
        return switch (key) {
            case "midoros_worship" -> "Not within " + s(EverlastingLadder.FIGHT) + "s of a fight. Moving stops it, a blow throws you off the ladder, and what you opened stays open. Friends who sneak within " + n(EverlastingLadder.FRIENDS_NEAR)
                    + " blocks come along, and each keeps one of your insights for " + minutes(EverlastingLadder.FRIENDS_KEEP) + " minutes. With nothing left to open you rest in Contemplation: spirituality returns " + pct(EverlastingLadder.CONTEMPLATION_REGEN)
                    + " faster for " + minutes(EverlastingLadder.CONTEMPLATION) + " minutes.";
            // Commentary
            case "read_the_heart" -> "Reach " + n(EverlastingCommentary.READ_RADIUS) + " blocks, " + n(EverlastingCommentary.READ_PER_SEQUENCE) + " more for each Sequence past " + Everlasting.COMMENTATOR + ", the nearest " + EverlastingCommentary.READ_MOST
                    + " creatures. The signs: strike, shoot, cast, burst, run, heal, hide, guard, wander. Whoever is hidden or shuts its mind cannot be read. Cast it before Remark or Let Me Finish.";
            case "remark" -> "Reach " + n(EverlastingCommentary.REMARK_RANGE) + " blocks, " + n(EverlastingCommentary.REMARK_DAMAGE) + " damage, " + n(EverlastingCommentary.REMARK_RESONANCE) + " Resonance, and what the remark does. All "
                    + Remarks.TAUNTS.all().size() + " have a card below. Neither of the last two is said again to the same creature.";
            case "praise" -> "Reach " + n(EverlastingCommentary.PRAISE_RANGE) + " blocks. Shooting: shots do 20% more. Under 60% health: Regeneration. Striking: Strength. Digging: Haste. Running: Speed. Nothing of this: Luck. The second level of each from Sequence "
                    + Everlasting.SECRET_TRANSMITTER + ". Do the thing first, then ask for praise.";
            case "critique" -> "Kinds: " + Arrays.stream(EverlastingCommentary.Blow.values()).map(blow -> blow.title.toLowerCase(java.util.Locale.ROOT)).collect(Collectors.joining(", ")) + ". A blow from the last " + s(EverlastingCommentary.CRITIQUE_REMEMBERS)
                    + "s, on you or a friend within " + n(EverlastingCommentary.CRITIQUE_RANGE) + " blocks. It helps friends who hear you within " + n(EverlastingCommentary.CRITIQUE_HEARD) + ". One kind at a time, 2 from Sequence " + Everlasting.SINGER + ", 3 from "
                    + Everlasting.PHILOSOPHER + ": the oldest makes room. Powers that pierce are not softened.";
            case "running_commentary" -> EverlastingCommentary.RUNNING_UPKEEP + " spirituality and " + n(EverlastingCommentary.RUNNING_RESONANCE) + " Resonance a second, to enemies within " + n(EverlastingCommentary.RUNNING_RANGE)
                    + " blocks. You are told " + s(EverlastingCommentary.RUNNING_AHEAD) + "s ahead what comes and from which side. A silence ends it. Leave it on: it feeds Persuade, Review and every Secret.";
            case "review" -> "Reach " + n(EverlastingCommentary.REVIEW_RANGE) + " blocks. " + n(EverlastingCommentary.REVIEW_DAMAGE) + " damage and 1 more for every " + n(1 / EverlastingCommentary.REVIEW_PER_RESONANCE) + " Resonance, so "
                    + n(EverlastingCommentary.REVIEW_DAMAGE + Resonance.MAX * EverlastingCommentary.REVIEW_PER_RESONANCE) + " at 100, and Resonance strengthens the blow once more. If it dies, every enemy within " + n(EverlastingCommentary.REVIEW_RANGE)
                    + " who hears gains " + n(EverlastingCommentary.REVIEW_IMPRESSES) + ". One star is the worst review, and hurts the most.";
            // Oratory
            case "address" -> "Reach " + n(EverlastingOratory.ADDRESS_RANGE) + " blocks. After " + s(EverlastingOratory.SENTENCES[0]) + ", " + s(EverlastingOratory.SENTENCES[1]) + " and " + s(EverlastingOratory.SENTENCES[2]) + "s: Strength, Resistance, Speed, each for "
                    + s(EverlastingOratory.ADDRESS_BOON) + "s, and no fear. " + n(EverlastingOratory.ADDRESS_RESONANCE) + " Resonance each time. The Moved cannot fight for " + s(EverlastingOratory.ADDRESS_LIMP) + "s, the others pause for " + s(EverlastingOratory.ADDRESS_PAUSE)
                    + "s. You walk " + pct(EverlastingOratory.ADDRESS_SLOW) + " slower. A silence, a stun or a blow for " + pct(EverlastingOratory.HEAVY_BLOW) + " of your health breaks it off. Not while you sing.";
            case "let_me_finish" -> "Reach " + n(EverlastingOratory.FINISH_RANGE) + " blocks, " + s(EverlastingOratory.FINISH_LONGER) + "s from Sequence " + Everlasting.PHILOSOPHER + ". What it began is lost, and it stands for " + s(EverlastingOratory.CUT_HOLD)
                    + "s. A boss is cut off only once. It breaks speeches, songs and drawn bows too. A silence ends it.";
            case "eyes_on_me" -> "Reach " + n(EverlastingOratory.EYES_RANGE) + " blocks. They stand for " + s(EverlastingOratory.EYES_HOLD) + "s, but not again while they still look. Their blows on anyone else do " + pct(EverlastingOratory.ELSEWHERE_CUT)
                    + " less meanwhile. With a Mouthpiece in the right place the whole crowd turns its back on you.";
            case "persuade" -> "Reach " + n(EverlastingOratory.PERSUADE_RANGE) + " blocks. The five favours have cards below; you pay when you ask. Players and bosses may refuse: " + pct((float) EverlastingOratory.DEFIANCE.defy(0)) + " of the time at your own Sequence, "
                    + pct((float) EverlastingOratory.DEFIANCE.perSequence()) + " less for each Sequence you are ahead, more if you are behind. A refusal uses up only " + n(EverlastingOratory.PERSUADE_RESONANCE / 2) + " Resonance. The Enthralled never refuse.";
            case "mouthpiece" -> "Reach " + n(EverlastingOratory.MOUTHPIECE_RANGE) + " blocks. It gains " + n(EverlastingOratory.MOUTHPIECE_RESONANCE) + " Resonance a second. One more than you may have silences the oldest. It ends when it dies or either of you changes dimension. "
                    + "A villager by the gate is as good as a second you: see Mouthpieces under How it works.";
            case "sow_doubt" -> "Reach " + n(EverlastingOratory.DOUBT_RANGE) + " blocks. " + pct(EverlastingOratory.DOUBT_CHANCE) + " of their blows and casts, up to " + pct(EverlastingOratory.DOUBT_CHANCE + EverlastingOratory.DOUBT_DEEPER)
                    + " at 100 Resonance. Those who doubt cannot heal or strengthen each other. What it is already in the middle of goes on.";
            // Secrets
            case "share_knowledge" -> "Reach " + n(EverlastingSecrets.SHARE_LOOK) + " blocks for the friend you look at. They see up to " + EverlastingSecrets.SHARE_SHOWN + " enemies with 25 Resonance within " + n(EverlastingSecrets.SHARE_SIGHT)
                    + " blocks. It ends if you leave.";
            case "dangerous_knowledge" -> "Free of spirituality, as long as you can bear it: above " + (EverlastingRavings.MOST - EverlastingSecrets.READ_RAVINGS - 1) + " Ravings it takes you to 100. The ripe Secret waits until you plant one or die. At Sequence 0 it has no price at all.";
            case "open_secret" -> "They wake in full strength, through walls and whatever their gate. Seeds stay asleep: wait " + s(LivingSecrets.SEED) + "s after planting. Fill several hearts first, then say it once.";
            // Philosophy
            case "the_question" -> "Reach " + n(EverlastingQuestion.RANGE) + " blocks, and up to " + EverlastingQuestion.OTHERS + " more within " + n(EverlastingQuestion.BESIDE) + " of it who have 25 Resonance. " + s(EverlastingQuestion.TICKS) + "s, up to "
                    + s(EverlastingQuestion.TICKS + EverlastingQuestion.TICKS_DEEPER) + "s at 100. Each blow takes " + s(EverlastingQuestion.SHAKEN) + "s off, but not for the Convinced. Nobody can be asked again for " + s(EverlastingQuestion.RESTED)
                    + "s. Your death frees them all. See The three fates.";
            case "i_think" -> n(EverlastingPhilosophy.THERE_HEALTH) + " health. Enemies within " + n(EverlastingPhilosophy.THERE_DRAWS) + " blocks go for it. One at a time, 2 from Sequence " + Everlasting.ATTENDANT + ", 3 at " + Everlasting.EVERLASTING
                    + ". It is gone when you are more than " + n(EverlastingPhilosophy.THERE_LEASH) + " blocks away. When it dies for you, you stand where it stood with at least " + pct(EverlastingPhilosophy.KEPT_HEALTH) + " health and can think of no new one for "
                    + s(EverlastingPhilosophy.AFTER_DEATH) + "s.";
            case "only_a_thought" -> "Reach " + n(EverlastingPhilosophy.THOUGHT_RANGE) + " blocks. It loses " + share(EverlastingPhilosophy.THOUGHT_DRAIN) + " of its health a second, a boss " + share(EverlastingPhilosophy.THOUGHT_DRAIN_BOSS) + ", past armour. Under "
                    + pct(EverlastingPhilosophy.NEVER_UNDER) + " health it is gone, a boss under " + pct(EverlastingPhilosophy.NEVER_UNDER_BOSS) + ". Allies count within " + n(EverlastingPhilosophy.BELIEVERS) + " blocks, so take the lonely ones, or clear its side first. Milk and any cleanse end it.";
            case "materialism" -> "Up to " + n(EverlastingPhilosophy.MATTER_HEIGHT) + " blocks high. Healing by abilities is as weak there, shots and falls count as plain blows, and domes, walls and summoned creatures lose " + pct(EverlastingPhilosophy.MATTER_WITHERS)
                    + " of their time a second. Your best answer to a stronger caster, and to your own Ravings.";
            case "zenos_paradox" -> n(EverlastingPhilosophy.ZENO_RADIUS) + " blocks round you, and it walks with you. Blows by hand never land, arrows hang in the air and fall down at the end. It guards only you, and does not stop abilities, blasts or fire. "
                    + "Strike one at a time and you choose whom you fight.";
            case "stoicism" -> "Reach " + n(EverlastingPhilosophy.STOIC_RANGE) + " blocks for a friend. Nothing stuns you meanwhile, but your feet can be held. Only what gets past the armour is counted. Not again until the last pain is felt. What strips blessings ends it early.";
            case "nihilism" -> "Reach " + n(EverlastingPhilosophy.NIHIL_RANGE) + " blocks. For the same time a player's abilities cost " + times(EverlastingPhilosophy.NIHIL_PRICE) + " as much, and a creature can use none half of the time. Creatures lose their prey for "
                    + s(EverlastingPhilosophy.NIHIL_FORGETS) + "s, unless you stand right beside them. What has no mind does not care.";
            case "mythical_form" -> "Another form for every Sequence, each with a card below. Its damage cut works on top of your armour. A death, a relog or another dimension ends it, and so does Take a Body. Ending it is free.";
            // The Voice
            case "sealed_letter" -> n(EverlastingLetters.LETTER) + " damage and " + n(EverlastingLetters.LETTER_RESONANCE) + " Resonance, then the letter is read and you stand behind it. Reach " + n(EverlastingLetters.LETTER_RANGE)
                    + " blocks if you look at it; with nobody in sight you choose from a list. You fly through walls, " + n(EverlastingLetters.SPEED * 20) + " blocks a second, and nothing touches you. You pay when you have chosen. The senders stand under " + OLD_ONES + ".";
            case "the_true_name" -> "Reach " + n(EverlastingVoice.NAME_RANGE) + " blocks, if it hears you. " + s(EverlastingVoice.NAME_TICKS) + "s to say; a silence stops it. Players, and Beyonder mobs of Sequence 4 and 3, lose " + pct(EverlastingVoice.NAME_MOST) + " of their health, whoever is Sequence 2 or stronger "
                    + pct(EverlastingVoice.NAME_ANGEL) + ", bosses " + pct(EverlastingVoice.NAME_BOSS) + ", past armour. A player is stunned " + s(EverlastingVoice.NAME_STUNS) + "s, a mob raves " + s(EverlastingVoice.NAME_RAVES) + "s. Echo: "
                    + pct(EverlastingVoice.ECHO) + " of what it lost, " + n(EverlastingVoice.ECHO_MOST) + " at most, within " + n(EverlastingVoice.ECHO_RANGE) + " blocks of it.";
            case "listen_to_him" -> "1 Raving for every " + EverlastingVoice.RAVING_FOR + " spirituality, " + EverlastingVoice.RAVINGS_LEAST + " at least. What a song takes each second is free. At 100 He speaks through you and it is over. Start it with quiet Ravings, for your dearest abilities. "
                    + "At Sequence 0 it has no price at all.";
            case "take_a_body" -> "Reach " + n(EverlastingBodies.RANGE) + " blocks. No bosses, and nobody stronger than you. It hits " + times(EverlastingBodies.HITS) + " as hard, and is Enthralled when you leave. A held player strikes their nearest friend within "
                    + n(EverlastingBodies.FRIEND_REACH) + " blocks, and is safe from it for " + s(EverlastingBodies.PLAYER_BREATH) + "s afterwards. In a block you are unseen and safe for " + s(EverlastingBodies.BLOCK_TICKS) + "s, but cannot strike. Keys 2, 3 and 7 work from inside. Moving on is free, but it all ends after " + s(EverlastingBodies.JOURNEY) + "s.";
            case "borrowed_thought" -> "You pay when you have chosen. A new thought takes the place of the old one, and your death ends it. What the " + GreatOldOnes.all().size() + " think stands under " + OLD_ONES + ".";
            case "voice_of_the_heart" -> n(EverlastingVoice.HEART_RESONANCE) + " Resonance and " + share(EverlastingVoice.HEART_SHARE) + " of its health a second, a player " + share(EverlastingVoice.HEART_PLAYER) + ", a boss " + share(EverlastingVoice.HEART_BOSS)
                    + ", past armour. " + pct(EverlastingVoice.HEART_FAILS) + " of their casts fail. Whoever sleeps or has no mind hears nothing. Peaceful creatures are spared unless your voice sits in them.";
            case "think_of_me" -> "You pay when you have chosen the way. Step out: you stand behind it, or where it was last if nobody is near it. Speak: it becomes a Mouthpiece from afar, but somebody must be near it. The Resonance stays.";
            case "creed" -> "It stays where you proclaimed it, and holds for whoever comes in. Your death or another dimension ends it. Choose the same creed again to end it for free. You pay when you have chosen. Peaceful creatures do not count as enemies unless your voice sits in them. The "
                    + EverlastingCreeds.all().size() + " creeds have cards below.";
            case "the_inextinguishable_ravings" -> "The door opens in " + s(EverlastingRaving.OPENS) + "s, then a sentence every " + s(EverlastingRaving.EVERY) + "s: " + n(EverlastingRaving.SENTENCE) + " damage and " + n(EverlastingRaving.SENTENCE_RESONANCE)
                    + " Resonance, through walls and deafness. At the end the Enthralled under " + pct(EverlastingRaving.ENDS_UNDER) + " health die, a boss like that loses " + pct(EverlastingRaving.BOSS_LOSES) + ", all others take " + n(EverlastingRaving.REST)
                    + ". The door stays where you called it, and you may walk and fight. Only your death or another dimension shuts it. Bosses and players gain less Resonance, so speak to them first.";
            default -> "";
        };
    }

    /** What all Words share, and what this one does besides its hover text. */
    private static String aboutWord(Heaven heaven) {
        if (heaven == Heaven.FORMLESS) return "Nothing is heard for " + s(EverlastingWords.UNSPOKEN_SILENCE) + "s, then all who are still there hear it. The deaf do not, until Sequence " + Everlasting.VOICE + ". " + wakes(heaven);
        String reach = "Reach " + n(EverlastingWords.REACH) + " blocks, " + n(EverlastingWords.REACH_PER_SEQUENCE) + " more for each Sequence past " + Everlasting.INITIATOR + ", " + n(EverlastingWords.REACH_MOST) + " at most, from your nearest mouth. ";
        return switch (heaven.id) {
            case "tin" -> reach + "An enemy player forgets nothing: their blows on you and yours are " + pct(EverlastingWords.SWEET_SOFTENS) + " weaker for " + s(EverlastingWords.SWEET_PLAYER) + "s instead. ";
            case "bronze" -> "It comes from your nearest mouth, " + n(EverlastingWords.THUNDER_ANGLE) + " degrees to each side, and stuns for " + s(EverlastingWords.THUNDER_HUSH) + "s. It breaks casts, drawn bows, speeches and songs. ";
            case "iron" -> "A wall stops you, but not a gap. No fall hurts you for " + s(EverlastingWords.QUICKSILVER_FALL) + "s after it. The stronger blow is one by hand. Not while something holds you. ";
            case "mixed" -> reach + "The wound costs it " + n(EverlastingWords.CUTTING_BLEEDS) + " a second, past armour. ";
            case "silver" -> reach + "The silence is " + s(EverlastingWords.HUSHED_PER_SEQUENCE) + "s longer for each Sequence past " + Everlasting.INITIATOR + ". A player or a boss then has " + s(EverlastingWords.HUSHED_BREATH)
                    + "s of breath before it works on them again. ";
            case "gold" -> reach + "You need no enemy for it: it opens on the spot you look at. The deaf are burned as well. ";
            default -> reach + "It is good against whatever flies or runs. ";
        } + n(EverlastingWords.RESONANCE) + " Resonance. " + wakes(heaven);
    }

    private static String wakes(Heaven heaven) {
        return "Wakes " + heaven.secret() + " at " + word(EverlastingWords.WAKES) + " strength.";
    }

    /** What all melodies share stands on a card of its own (rules: "A song"). */
    private static String aboutSong(Heaven heaven) {
        String numbers = switch (heaven.id) {
            case "lead" -> n(EverlastingMelodies.DIRGE) + " damage a bar, " + n(EverlastingMelodies.DIRGE_CLIMAX) + " at the climax.";
            case "tin" -> n(EverlastingMelodies.SERENADE) + " health a bar, " + n(EverlastingMelodies.SERENADE_CLIMAX) + " at the climax.";
            case "bronze" -> n(EverlastingMelodies.ANTHEM_CLIMAX) + " damage at the climax. The absorption stays for " + s(EverlastingMelodies.ANTHEM_SHIELD_TICKS) + "s.";
            case "iron" -> "Speed II and Haste. The dizzy miss " + pct(EverlastingMelodies.CAPRICCIO_DIZZY) + " of their blows and are slow for " + s(EverlastingMelodies.CAPRICCIO_DIZZY_TICKS) + "s. You get " + pct(EverlastingMelodies.CAPRICCIO_BACK)
                    + " of your spirituality back.";
            case "mixed" -> pct(EverlastingMelodies.WAR_TURN) + " a bar, up to " + pct(EverlastingMelodies.WAR_TURN + EverlastingMelodies.WAR_TURN_DEEPER) + " at 100 Resonance, to strike a neighbour within " + n(EverlastingMelodies.WAR_NEIGHBOUR)
                    + " blocks with its own strength. It needs a crowd.";
            case "silver" -> pct((float) EverlastingMelodies.LULLABY_SLOW) + " slower with every bar. The first blow wakes a sleeper, the deeply asleep sleep on through two.";
            case "gold" -> n(EverlastingMelodies.ARIA) + " damage a bar, " + n(EverlastingMelodies.ARIA_CLIMAX) + " at the climax. They strike " + pct((float) EverlastingMelodies.ARIA_SLOW) + " slower and cast " + s(EverlastingMelodies.ARIA_THOUGHT) + "s later with every bar.";
            case "formless" -> n(EverlastingMelodies.UNSUNG) + " damage a bar, and " + n(EverlastingMelodies.UNSUNG_RESONANCE) + " Resonance. What you do yourself may still give you away for a moment.";
            default -> "";
        };
        String common = "Reach " + n(EverlastingSongs.RANGE) + " blocks, " + n(EverlastingSongs.RANGE_PER_SEQUENCE) + " more for each Sequence past " + Everlasting.SINGER + ", " + n(EverlastingSongs.RANGE_MOST) + " at most. ";
        return numbers + " " + common + (heaven == Heaven.FORMLESS ? "" : n(EverlastingMelodies.RESONANCE) + " Resonance a bar. The climax wakes " + heaven.secret() + ". ") + "See A song under " + RULES + ".";
    }

    /** What all Secrets share stands on a card of its own (rules: "A living Secret"). */
    private static String aboutSecret(Heaven heaven) {
        String more = switch (heaven.id) {
            case "lead" -> "Being carried or thrown far does not count as walking. Best in whoever has to run after you.";
            case "tin" -> "Ripe, it comes from up to " + n(LivingSecrets.BELOVED_COMES) + " blocks away. It shields you while it stands within " + n(LivingSecrets.BELOVED_FAR) + ".";
            case "bronze" -> "The harder it hits, the more it pays, so give it to the strongest. Its worst waits for a long fight.";
            case "iron" -> "Some abilities cannot be copied: then it drops its weapon as well. Best in a caster or an archer.";
            case "mixed" -> "Woken, it bleeds " + n(LivingSecrets.BUTCHER_BLEEDS) + " a second. Best in whoever heals.";
            case "silver" -> "It turns on enemies within " + n(LivingSecrets.DREAMER_REACH) + " blocks, a boss only every " + LivingSecrets.DREAMER_BOSS + "s. Best in the middle of a crowd.";
            case "gold" -> "Whoever stands beside it burns for as much as it does. Those who do not burn in fire burn in this.";
            case "formless" -> "At most twice a second. A boss loses no less than the others would. At half strength it takes only those under a quarter of their health.";
            default -> "";
        };
        return more + " " + n(EverlastingSecrets.PLANT_RESONANCE) + " Resonance, " + EverlastingSecrets.PLANT_RAVINGS + " Ravings. " + wokenBy(heaven);
    }

    // =========================
    // Words and numbers
    // =========================

    private static void rule(List<Card> cards, String name, String icon, int sequence, String summary, String details) {
        card(cards, RULES, name, icon, sequence, summary, details);
    }

    private static void passive(List<Card> cards, String name, String icon, int sequence, String summary, String details) {
        card(cards, PASSIVES, name, icon, sequence, summary, details);
    }

    private static void card(List<Card> cards, String section, String name, String icon, int sequence, String summary, String details) {
        cards.add(new Card(section, name, icon, summary, details, sequence, 0, 0, PASSIVE, 0, 0));
    }

    private static void key(List<Card> cards, Key key) {
        String icon = key.wheel.entries().getFirst().icon();
        cards.add(new Card("Abilities", key.name, icon, "Fire your last " + key.name + " pick.", RECAST, key.sequence, Card.VARIABLE_COST, 0, PRESS, key.slot, 0));
        cards.add(new Card("Sneak", key.name + (key.wheel.showsAsList() ? " List" : " Wheel"), icon, key.summary,
                key.wheel.entries().size() + " entries. Opening is free; pay the picked entry's cost.", key.sequence, 0, 0, SNEAK, key.slot, 0));
    }

    /** What a rule gives at Sequence 9 to 0: "2, 3, ...". */
    private static String row(IntFunction<Object> rule) { return row(rule, Everlasting.INITIATOR); }

    private static String row(IntFunction<Object> rule, int from) {
        List<String> all = new ArrayList<>();
        for (int sequence = from; sequence >= Everlasting.EVERLASTING; sequence--) all.add(String.valueOf(rule.apply(sequence)));
        return String.join(", ", all);
    }

    private static String s(int ticks) { return AbilityGuide.seconds(ticks); }

    private static String minutes(int ticks) { return n(ticks / 1200.0); }

    /** 3 or 0.8, without the noise of a float. */
    static String n(double value) {
        double round = Math.round(value * 100) / 100.0;
        return round == Math.rint(round) ? Long.toString(Math.round(round)) : Double.toString(round);
    }

    /** "twice" reads better than 2 times. */
    private static String times(double value) { return value == 2 ? "twice" : n(value) + " times"; }

    private static String pct(float share) { return Math.round(share * 100f) + "%"; }

    /** The same for the small ones: 0.7%. */
    private static String share(float share) { return n(share * 100) + "%"; }

    /** "half" reads better than 50%. */
    private static String word(float share) { return share == 0.5f ? "half" : pct(share); }
}
