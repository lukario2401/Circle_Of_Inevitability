package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.menu.AbilityWheel;

/** Key 6: Concealment and Conceptualization. Who may know, and what something is. */
final class Secrets {

    static final AbilityWheel KEY = key();

    private Secrets() {}

    static void init() {
        KeptSecrets.init();
        Rooms.init();
        Changes.init();
        Worms.init();
    }

    private static AbilityWheel key() {
        AbilityWheel key = AbilityWheel.create("door_secrets", "Concealment and Conceptualization").pathway(DoorPathway.PATHWAY).radius(72).noCooldowns().selectThenFire();
        // Concealment
        DoorPathway.add(key, "conceal_a_place", "Conceal a Place", 4, 9000, Concealing::cast,
                "You split a place in two and keep one half. Around you: 6 blocks for 30 seconds, and nobody outside sees, hears or reaches you. Around an enemy: it is alone in the hidden half for 10 seconds, players 6, bosses 4, and only you reach it. Its Concealment lock opens.")
                .opens(Concealing::choose).free(player -> Concealing.stands(player) && !Concealing.atEnemy(player)).notCopyable();
        DoorPathway.add(key, "concealed_room", "Concealed Room", 4, 7000, Rooms::cast,
                "A room of your own, behind a Door you open on any wall. What you build and store there stays. Not within 10 seconds of being struck.").free(player -> Rooms.owner(player.level(), player.position()) != null).notCopyable();
        DoorPathway.add(key, "keep_a_secret", "Keep a Secret", 4, 8000, KeptSecrets::cast,
                "You, or whoever you look at, become a secret for 10 minutes: no crystal ball, sight or tracking finds you, and your name and Pathway cannot be read. What is written in chat within 16 blocks of you stays there.").notCopyable();
        DoorPathway.add(key, "strike_out_a_name", "Strike Out a Name", 0, 58000, Nameless::cast,
                "You take an enemy's name out of the world for 30 seconds, players and bosses 15. Nobody can turn to it, heal it or help it. Its servants forget it, and it cannot summon. Whoever sees you kill it will not know who did it.").notCopyable();
        // Conceptualization
        DoorPathway.add(key, "transfiguration", "Transfiguration", 4, 11000, Changes::transfigures,
                "You turn into a Door, and behind it is another one. For 8 seconds every hit breaks one Door instead of reaching you, and there are 8. You can walk but not strike. Whoever breaks one has its Conceptualization lock opened.").notCopyable();
        DoorPathway.add(key, "star_charm", "Star Charm", 4, 10000, Charms::cast,
                "It costs 4 health as well. You put a page of your book into what is left of two Worms of Star: a charm that anybody can use once, or an arrow that lets the power loose where it lands. White and yellow pages only.").opens(Charms::choose).notCopyable();
        DoorPathway.add(key, "mythical_form", "Mythical Form", 4, 13000, MythicalForms::cast,
                "You show what you are, until you end it or your bar is empty. It costs about two thirds of what you regain. Three blocks tall, made of Worms of Star: you fly slowly and take 30% less damage, and whoever strikes you by hand has a lock opened.")
                .free(player -> MythicalForms.is(player, 4)).notCopyable();
        DoorPathway.add(key, "turn_into_a_toy", "Turn into a Toy", 2, 27000, Toys::cast,
                "Needs control. A creature becomes a wind-up toy for 20 seconds, players and bosses 8; bosses only shrink to a third. Pick an ordinary one up with an empty hand: after one day it is a toy for good. Or a place goes into a snow globe, with everybody in it.")
                .opens(Toys::choose).free(Toys::setsDown).notCopyable();
        DoorPathway.add(key, "symbolization", "Symbolization", 2, 24000, Changes::symbolizes,
                "For 10 seconds you are not a body but four symbols. You fly three times as fast as you run, through walls too, and nothing that needs a body touches you. Every enemy you fly through has one more lock opened.").notCopyable();
        DoorPathway.add(key, "conceptualize", "Conceptualize", 0, 66000, Changes::conceptualizes,
                "Yourself: for 20 seconds you are a Door of stars, and only the authority of another god can hurt you. Them: every enemy within 24 blocks is only what it stands for, for 8 seconds, players and bosses 4. They can do nothing, and what strikes one strikes all.")
                .opens(Changes::choose).notCopyable();
        return key;
    }
}
