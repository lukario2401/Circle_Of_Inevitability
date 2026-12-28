package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * A role an Actor can put on. A new one: one line in ALL, its act in PatriarchActor, the icon "role_<id>" (tools/model_gen/patriarch_icons.py)
 * and, if it is to be seen, the models "role_<id>_head" / "role_<id>_body" (tools/model_gen/patriarch). It shows in the list by itself.
 * What it always does is checked with PatriarchActor.playing(one, "<id>"). How it is learned: PatriarchActor.learn(player, "<id>", percent)
 * from wherever it is earned, or add it to the watched ones in PatriarchActor.watch; known = from the start.
 */
record Role(String id, String name, String learn, String description, boolean known, Act act) {

    /** True: it was done. False: there was nothing to do it to, and nothing is paid. */
    interface Act { boolean perform(ServerPlayer player, net.minecraft.server.level.ServerLevel sl); }

    static final List<Role> ALL = new ArrayList<>(List.of(
            new Role("nobody", "A Nobody", "", "Monsters leave you alone until you strike. Act: your next blow is a sure hit and does double.", true, PatriarchActor::nobody),
            new Role("dead", "The Dead", "", "The undead do not see you. Act: you drop down dead and whoever hunted you goes away.", true, PatriarchActor::dead),
            new Role("serpent", "Serpent", "Watch a silverfish or an endermite for 10 seconds.", "You fit through gaps one block high. Act: a slick of slime that slows enemies.", false, PatriarchActor::serpent),
            new Role("wolf", "Wolf", "Watch a wolf.", "You smell who is within 32 blocks. Act: a leap and a bite for 14.", false, PatriarchActor::wolf),
            new Role("cat", "Cat", "Watch a cat.", "No falls, silent steps, creepers and phantoms keep away. Act: the next blow at you misses.", false, PatriarchActor::cat),
            new Role("goat", "Goat", "Watch a goat.", "You cannot be pushed. Act: a charge, 10 damage, and they fly.", false, PatriarchActor::goat),
            new Role("spider", "Spider", "Watch a spider.", "You climb walls. Act: a thread that holds an enemy for 3 seconds.", false, PatriarchActor::spider),
            new Role("dolphin", "Dolphin", "Watch a dolphin.", "You swim like one and need no air. Act: a jump out of water, or a wave.", false, PatriarchActor::dolphin),
            new Role("soldier", "Soldier", "Kill 20 monsters with a weapon.", "20% more with every weapon. Act: three aimed bolts, 7 each.", false, PatriarchActor::soldier),
            new Role("doctor", "Doctor", "Heal four hurt creatures with thrown healing or regeneration potions.", "Your healing of others is half again as strong. Act: a bandage, 5 hearts, no bleeding or poison.", false, PatriarchActor::doctor),
            new Role("merchant", "Merchant", "Trade with villagers 20 times.", "Traders ask a fifth less. Act: offer a monster what you hold, and it may leave.", false, PatriarchActor::merchant),
            new Role("someone", "Someone Else", "Look at a player or villager for 10 seconds.", "Their name is over your head. Act: their pets take you for them for 10 seconds.", false, PatriarchActor::someone)));

    static Role of(String id) {
        for (Role role : ALL) if (role.id.equals(id)) return role;
        return ALL.getFirst();
    }
}
