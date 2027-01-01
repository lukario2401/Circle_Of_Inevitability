package net.lukario.circleofinevitability.item.spirit_forge;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.item.spirit_forge.swing.Hit;
import net.lukario.circleofinevitability.item.spirit_forge.swing.Ink;
import net.lukario.circleofinevitability.item.spirit_forge.swing.Pen;
import net.lukario.circleofinevitability.item.spirit_forge.swing.SwingLook;
import net.lukario.circleofinevitability.item.spirit_forge.swing.SwingLooks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * Plays what a forged weapon's attacks look like, at the right moment: the slash, what goes on around the one who swings, and where the blow lands. Each
 * weapon has a look of its own, a class in the package 'swing' (SwingLooks has the list); this is only when they are played and the colours.
 *
 * Asleep they are faint pale steel; awake they glow in the colour of the ingot's Sequence (VEIN), and a temper adds its own (swing/Ink).
 *
 * Each goes the way the blade goes (client/animation/SpiritForgeSwings). To see them: /spiritmovefx, or without the game tools/swing_stage
 * (docs/ANIMATIONS.md, "Seeing a swing without the game").
 */
public final class ChainTrails {
    private ChainTrails() {}

    /**
     * The glowing vein of each Sequence, 0xRRGGBB, from Sequence 0 to 9: white gold, gold, ember red, rose, violet, indigo,
     * sky blue, green, teal, misty gray blue. The same table as the models' (SpiritForgeLook.VEINS): change both.
     */
    static final int[] VEIN = {0xFFF3D0, 0xFFB020, 0xF0452A, 0xE8388F, 0xA04BF0, 0x5B66F2, 0x3FA2F0, 0x58C95A, 0x5FC9B4, 0x86A8D0};

    /** The colour of an ingot of that Sequence, 9 (weakest) .. 0; a number outside is the nearest. */
    static int veinColour(int sequence) { return VEIN[Mth.clamp(sequence, 0, 9)]; }

    /** A trail is placed this many ticks before the blow: no stroke needs longer from its beginning to the front. */
    private static final int AHEAD = 2;

    /**
     * The look of a step that begins now: its stroke crosses the front 'impactIn' ticks from now, when the blade does. It is put where
     * the player is just before that, so it does not stay behind somebody who runs.
     *
     * @param step from 0
     */
    public static void play(ServerLevel sl, ServerPlayer player, WeaponType type, int step, ForgedWeapon weapon, boolean awake, int impactIn) {
        int ahead = Math.min(AHEAD, Math.max(0, impactIn)), steps = steps(type);
        SwingLook look = SwingLooks.of(type);
        Ink ink = Ink.of(weapon, veinColour(weapon.sequence()), awake);
        Pen.begins(sl, player);
        look.gathers(new Pen(sl, player, ink, step, steps, impactIn), Math.floorMod(step, steps));
        Later.run(sl, impactIn - ahead, () -> {
            if (!player.isAlive() || player.level() != sl) return;
            Pen pen = new Pen(sl, player, ink, step, steps, ahead);
            look.strokes(pen, pen.step);
            look.around(pen, pen.step);
        });
    }

    /** Where the blow lands. */
    public static void impact(ServerLevel sl, ServerPlayer player, LivingEntity target, WeaponType type, int step, ForgedWeapon weapon, boolean awake) {
        Pen pen = Pen.forHit(sl, player, Ink.of(weapon, veinColour(weapon.sequence()), awake), step, steps(type));
        SwingLooks.of(type).lands(pen, pen.step, Hit.of(pen, target));
    }

    private static int steps(WeaponType type) { return AttackChains.CHAINS.get(type).size(); }
}
