package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Key 5: Space. How far things are, and whether there is a way at all. */
final class Space {

    static final AbilityWheel KEY = key();

    private Space() {}

    static void init() {
        Blink.init();
        AnotherWorld.init();
        Everywhere.init();
        Wander.init();
    }

    private static AbilityWheel key() {
        AbilityWheel key = AbilityWheel.create("door_space", "Space").pathway(DoorPathway.PATHWAY).radius(72).noCooldowns().selectThenFire();
        DoorPathway.add(key, "blink", "Blink", 5, 900, Blink::cast,
                "You are somewhere else, where you look, or behind the enemy you look at. A Door stays where you were, and an image of you: whoever strikes it has its Space lock opened. A ban on teleporting only shortens it to 6 blocks.");
        DoorPathway.add(key, "travelers_door", "Traveler's Door", 5, 3500, Travels::cast,
                "A Door to one of your Coordinates, for 10 seconds and for your friends too. The way takes 1 second for every 1,000 blocks, 8 at most. If a ban keeps you here, you are invisible for 6 seconds instead.").opens(Travels::choose).notCopyable();
        DoorPathway.add(key, "coordinate", "Coordinate", 5, 500, Travels::writes, "Write down where you stand and give it a name. You can have four.").notCopyable();
        DoorPathway.add(key, "invisible_hand", "Invisible Hand", 5, 1500, Hands::cast,
                "It grabs what you look at within 24 blocks. A thing comes to you. A creature is lifted and thrown where you look next: 12 damage when it lands, and its Space lock opens.");
        DoorPathway.add(key, "exile", "Exile", 4, 11000, ExileDoors::cast,
                "Needs control of a Beyonder, a player or a boss: three open locks. It falls through one of six Doors for 20 seconds, players and bosses 6, and takes 40 damage. The rest depends on the Door.").opens(ExileDoors::choose).notCopyable();
        DoorPathway.add(key, "space_tearing", "Space Tearing", 3, 21000, Rifts::tears,
                "By touch. 70 damage that no armour softens, and the place itself is swallowed: for 4 seconds a rift drags in whatever is within 4 blocks, 8 damage a second. The blocks come back after 30 seconds.").notCopyable();
        DoorPathway.add(key, "wander", "Wander", 3, 22000, Wander::cast, "You and your friends within 4 blocks step into another world. Choose which when you pick it.").opens(Wander::choose).free(Wander::isInMirror).notCopyable();
        DoorPathway.add(key, "make_them_wander", "Make Them Wander", 2, 26000, Crowds::cast,
                "Starlight falls on 24 blocks around the spot you look at. For 12 seconds, players 4, every enemy in it walks to wherever you point. They can still look, strike and cast.").opens(Crowds::choose).notCopyable();
        DoorPathway.add(key, "nine_planets", "Nine Planets", 1, 45000, Planets::cast,
                "You split into nine, a planet behind each. For 10 seconds everything within 20 blocks is torn at: 25 damage a second, half as fast, and shots bend away. A blow destroys one of the nine, never the real you while another stands.").notCopyable();
        DoorPathway.add(key, "collapse", "Collapse", 0, 70000, Rifts::collapse,
                "Two seconds after the gesture a ball of 16 blocks, up to 96 away, falls in on itself: 250 damage, and whatever has less than 30% of its health left is gone, bosses not. The blocks come back after 60 seconds.").notCopyable();
        DoorPathway.add(key, "another_world", "Another World", 0, 78400, AnotherWorld::cast,
                "For 60 seconds 48 blocks around you are your Divine Kingdom, with three rules you choose. It has one Door out, and it stands where you look.").opens(AnotherWorld::choose).notCopyable();
        DoorPathway.add(key, "everywhere", "Everywhere", 0, 72000, Everywhere::cast,
                "For 12 seconds you are everywhere within 96 blocks. Each ability you use is used beside every enemy there at half strength, and what hits you does a tenth of its damage.").notCopyable();
        return key;
    }

    static float grown(LivingEntity you, int opened, float damage) { return DoorPathway.grown(you, opened, damage); }

    static String tag(String what, Entity who) { return "door_" + what + "_" + who.getId(); }
}
