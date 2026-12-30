package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.menu.AbilityWheel;

/** Key 7: Seals. The authority over what is held: a place, a body, a chance, a law of the world. */
final class Seals {

    static final AbilityWheel KEY = key();

    private Seals() {}

    static void init() {
        Cages.init();
        BodySeals.init();
        Labyrinth.init();
        SealAway.init();
    }

    private static AbilityWheel key() {
        AbilityWheel key = AbilityWheel.create("door_seals", "Seals").pathway(DoorPathway.PATHWAY).radius(72).noCooldowns().selectThenFire();
        DoorPathway.add(key, "spatial_cage", "Spatial Cage", 3, 20000, Cages::cast,
                "Walls of shadow stand around an enemy for 10 seconds, players 5, bosses 4. One side is open, and it faces you. It cannot teleport, and what comes through the open side cannot be dodged and does 30% more. Its Seals lock opens.")
                .opens(Cages::choose);
        DoorPathway.add(key, "starlight_seal", "Starlight Seal", 2, 25000, BodySeals::cast,
                "You shut one thing in a body for 12 seconds, players and bosses 6: sight, hearing, voice, hands, feet, wounds or the soul. On a friend the same seal protects, for 60 seconds. Choose which when you pick it.").opens(BodySeals::choose);
        DoorPathway.add(key, "labyrinth", "Space-Time Labyrinth", 1, 43000, Labyrinth::cast,
                "A circle of 24 blocks becomes a maze for 20 seconds, players 10, bosses 8. Corners lead back to where they began, and time runs at half. The way out stands at the farthest point there is. You and your friends walk straight through.").notCopyable();
        DoorPathway.add(key, "starry_sky", "Starry Sky", 1, 44000, StarrySky::cast,
                "A sky of stars comes down over 32 blocks for 30 seconds. Nothing hostile gets in, shots turn into falling stars, and you and your friends take 40% less damage under it. It takes 400 damage before it tears, and mends itself by 20 a second.").notCopyable();
        DoorPathway.add(key, "seal_away", "Seal Away", 1, 45000, SealAway::cast,
                "You take something out of the world for a while: an ability, a possibility, a connection, a law, or your own convergence. Choose which when you pick it.").opens(SealAway::choose).notCopyable();
        DoorPathway.add(key, "dark_sphere", "Dark Sphere", 0, 70000, DarkSphere::cast,
                "Needs control. For 3 seconds an enemy, and every other within 4 blocks of it, are a black ball in your hand. Press again to throw it. When it bursts: 300 damage to whoever is inside, 100 to every enemy within 8 blocks.")
                .free(DarkSphere::holds).notCopyable();
        return key;
    }
}
