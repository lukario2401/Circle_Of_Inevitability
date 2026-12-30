package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * The one way this Pathway's own sounds are played, by name (sounds/ModSounds.DARKNESS_PATHWAY; what each one is:
 * docs/pathways/darkness_pathway/EFFECTS.md). The pitch is never quite the same twice.
 */
public final class DarknessSounds {

    private DarknessSounds() {}

    /** For everybody who is to see the display. */
    public static void play(Eyes eyes, Vec3 at, String name, float volume, float pitch) {
        eyes.sound(at, ModSounds.darknessPathway(name), volume, SpellFx.wobble(pitch, .04f));
    }

    /** For everybody near. */
    public static void play(ServerLevel sl, Vec3 at, String name, float volume, float pitch) {
        play(Eyes.all(sl), at, name, volume, pitch);
    }

    /** Beside the ears of everybody who is to see it, wherever in this world they are. */
    public static void playFor(Eyes eyes, String name, float volume, float pitch) {
        eyes.soundInTheirEars(ModSounds.darknessPathway(name), volume, pitch);
    }
}
