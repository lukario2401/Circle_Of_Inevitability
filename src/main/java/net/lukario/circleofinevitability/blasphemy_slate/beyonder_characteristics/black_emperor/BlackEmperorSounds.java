package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** The names of this Pathway's own sounds (sounds/ModSounds.BLACK_EMPEROR_PATHWAY), and the one way they are played. */
final class BlackEmperorSounds {

    static final String PAGE = "page", THROAT = "throat", COIN = "coin", DOOR = "door", OUT_OF_TUNE = "out_of_tune", KNEEL = "kneel", STONE = "stone", VOICE = "voice";

    private BlackEmperorSounds() {}

    static void play(ServerLevel sl, Vec3 at, String name, float volume, float pitch) { Spells.sound(sl, at, ModSounds.blackEmperorPathway(name), volume, pitch); }
}
