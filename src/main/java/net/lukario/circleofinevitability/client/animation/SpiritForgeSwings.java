package net.lukario.circleofinevitability.client.animation;

import net.lukario.circleofinevitability.client.animation.SwingAnimation.Easing;
import net.lukario.circleofinevitability.client.animation.SwingAnimation.Pose;

/**
 * The swings of the forged spirit weapons, one for each step of their chains (item/spirit_forge/AttackChains has the same
 * table with the tick each blow lands on). Look at one without the game: tools/swing_stage (docs/ANIMATIONS.md, "Seeing a
 * swing without the game"); in the game: /swinganim spirit_sword_1 5.
 *
 * Times are written in ticks over the whole length (3f / 15). The keyframe with Easing.IN is the impact: there the blade
 * is in the middle of the view at full speed (a cut) or the arm is stretched out (a thrust). Before it is the wind-up,
 * after it the follow-through (Easing.OUT) and a hold; then back to rest, half done when the next click can come, so each
 * step winds up out of what is left of the one before.
 *
 * These cut with the EDGE, unlike the presets of SwingAnimations, which show the flat of the blade. So their numbers read
 * in another way; the same one in both views:
 *
 *   first person   itemRot(pitch, yaw, roll)   PITCH is the cut: -20 blade drawn back, -110 straight ahead, -200 all through
 *   third person   hold(pitch, yaw, roll)      PITCH is the cut: 0 blade at a right angle to the arm, 80 in line with it
 *   both           ROLL is its direction       -90 from right to left, +90 from left to right, 0 straight down, 180 straight up;
 *                                              -60 from right to left and falling, 110 from left to right and rising
 *   first person   YAW leans the plane of the cut towards you so you see the flat of the blade: + for cuts from
 *                  right to left, - for the others, about 35
 *
 * hold turns the weapon around the middle of the fist, in the frame of the fist (roll, then yaw, then pitch): + roll is
 * counter-clockwise for who holds it, + yaw moves the tip to the left, + pitch tips it forward. off puts the other hand on
 * the shaft or hilt; those numbers come from tools/swing_stage (aim off), as do the thrusts' (aim first, aim hold).
 */
public final class SpiritForgeSwings {
    private SpiritForgeSwings() {}

    public static final String SHURIKEN_1 = "spirit_shuriken_1";
    public static final String MOVE_SHURIKEN = "spirit_move_shuriken";

    public static final String DAGGER_1 = "spirit_dagger_1";
    public static final String DAGGER_2 = "spirit_dagger_2";
    public static final String DAGGER_3 = "spirit_dagger_3";
    public static final String DAGGER_4 = "spirit_dagger_4";
    public static final String DAGGER_5 = "spirit_dagger_5";

    public static final String SWORD_1 = "spirit_sword_1";
    public static final String SWORD_2 = "spirit_sword_2";
    public static final String SWORD_3 = "spirit_sword_3";
    public static final String SWORD_4 = "spirit_sword_4";

    public static final String RAPIER_1 = "spirit_rapier_1";
    public static final String RAPIER_2 = "spirit_rapier_2";
    public static final String RAPIER_3 = "spirit_rapier_3";

    public static final String KATANA_1 = "spirit_katana_1";
    public static final String KATANA_2 = "spirit_katana_2";
    public static final String KATANA_3 = "spirit_katana_3";
    public static final String KATANA_4 = "spirit_katana_4";

    public static final String SCYTHE_1 = "spirit_scythe_1";
    public static final String SCYTHE_2 = "spirit_scythe_2";
    public static final String SCYTHE_3 = "spirit_scythe_3";

    public static final String SPEAR_1 = "spirit_spear_1";
    public static final String SPEAR_2 = "spirit_spear_2";
    public static final String SPEAR_3 = "spirit_spear_3";
    public static final String SPEAR_4 = "spirit_spear_4";

    // the signature moves (item/spirit_forge/SignatureMoves)
    public static final String MOVE_DAGGER = "spirit_move_dagger";
    public static final String MOVE_SWORD = "spirit_move_sword";
    public static final String MOVE_RAPIER = "spirit_move_rapier";
    public static final String MOVE_KATANA = "spirit_move_katana";
    public static final String MOVE_SCYTHE = "spirit_move_scythe";
    public static final String MOVE_SPEAR = "spirit_move_spear";
    public static final String MOVE_SPEAR_CATCH = "spirit_move_spear_catch";

    // ----------------------------------------------------------------------------------------------------
    // Dagger: a blow every 7 ticks, so each step is there in two; drawn a little larger, it is small
    // ----------------------------------------------------------------------------------------------------

    /** Quick straight stab at the heart. */
    /** A flick from the shoulder: drawn back beside the head, let go straight ahead. */
    public static final SwingAnimation SHURIKEN_1_SWING = SwingAnimation.of(SHURIKEN_1, 10)
            .key(0, Easing.LINEAR, Pose.REST)
            .key(0.9f / 10, Easing.LINEAR, Pose.REST.item(0.06f, 0.16f, 0.12f).itemRot(-60, 30, -40)
                    .arm(-40, 35, 0).body(22).hold(-30, 10, 30))
            .key(2f / 10, Easing.IN, Pose.REST.item(-0.22f, 0.08f, -0.18f).itemRot(-105, -10, -75)
                    .arm(-88, -18, 0).body(-18).hold(60, -25, -30))
            .key(5f / 10, Easing.OUT, Pose.REST.item(-0.18f, 0.02f, -0.06f).itemRot(-95, -14, -70)
                    .arm(-60, -14, 0).body(-14).hold(45, -20, -25))
            .key(1, Easing.IN_OUT, Pose.REST);

    /** Ring of Stars: wound up across the chest, then swept all the way round, twice. */
    public static final SwingAnimation MOVE_SHURIKEN_SWING = SwingAnimation.of(MOVE_SHURIKEN, 18)
            .key(0, Easing.LINEAR, Pose.REST)
            .key(3f / 18, Easing.IN_OUT, Pose.REST.item(-0.26f, 0.06f, 0.06f).itemRot(-100, -20, -80)
                    .arm(-70, -44, 0).body(-40).hold(40, -20, -30))
            .key(4.5f / 18, Easing.IN, Pose.REST.item(0.26f, 0.08f, -0.14f).itemRot(-100, 40, -50)
                    .arm(-88, 52, 0).body(44).hold(20, 10, 30))
            .key(7f / 18, Easing.IN_OUT, Pose.REST.item(-0.22f, 0.06f, 0.02f).itemRot(-100, -18, -78)
                    .arm(-72, -40, 0).body(-36).hold(40, -20, -30))
            .key(9.5f / 18, Easing.IN, Pose.REST.item(0.28f, 0.1f, -0.16f).itemRot(-102, 42, -48)
                    .arm(-90, 56, 0).body(48).hold(20, 10, 30))
            .key(13f / 18, Easing.OUT, Pose.REST.item(0.24f, 0.08f, -0.1f).itemRot(-98, 36, -50)
                    .arm(-78, 46, 0).body(36).hold(20, 8, 26))
            .key(1, Easing.IN_OUT, Pose.REST);

    public static final SwingAnimation DAGGER_1_SWING = SwingAnimation.of(DAGGER_1, 9)
            .key(0, Easing.LINEAR, Pose.REST)
            // hand pulled back beside the hip, point ahead
            .key(0.9f / 9, Easing.LINEAR, Pose.REST.item(0.02f, -0.02f, 0.16f).itemRot(-98, 23, -63).scale(1.2f)
                    .arm(32, 8, 0).body(24).hold(-40, -5, 42))
            // the stab: the arm shoots out, blade along it
            .key(2f / 9, Easing.IN, Pose.REST.item(-0.24f, 0.13f, -0.16f).itemRot(-113, 15, -63).scale(1.2f)
                    .arm(-86, -14, 0).body(-24).hold(66, -28, -21))
            // a short recoil
            .key(2.8f / 9, Easing.OUT, Pose.REST.item(-0.2f, 0.09f, -0.06f).itemRot(-111, 18, -63).scale(1.2f)
                    .arm(-80, -12, 0).body(-20).hold(61, -20, -22))
            .key(5f / 9, Easing.OUT, Pose.REST.item(-0.18f, 0.07f, -0.03f).itemRot(-109, 19, -63).scale(1.2f)
                    .arm(-76, -10, 0).body(-17).hold(57, -15, -22))
            .key(1, Easing.IN_OUT, Pose.REST);

    /** Cross cut from right to left, falling a little. */
    public static final SwingAnimation DAGGER_2_SWING = SwingAnimation.of(DAGGER_2, 9)
            .key(0, Easing.LINEAR, Pose.REST)
            // hand out to the right, blade cocked back over it
            .key(0.9f / 9, Easing.LINEAR, Pose.REST.item(0.1f, 0.12f, 0.06f).itemRot(-40, 30, -62).scale(1.2f)
                    .arm(-94, 36, 0).body(18).hold(34, 0, -75))
            // the blade crosses the middle, edge first
            .key(2f / 9, Easing.IN, Pose.REST.item(-0.16f, 0.06f, -0.12f).itemRot(-112, 34, -62).scale(1.2f)
                    .arm(-80, -8, 0).body(0).hold(75, 0, -72))
            // and runs out to the lower left
            .key(3f / 9, Easing.OUT, Pose.REST.item(-0.38f, -0.05f, -0.06f).itemRot(-186, 24, -60).scale(1.2f)
                    .arm(-64, -44, 0).body(-22).hold(112, 0, -68))
            .key(5f / 9, Easing.OUT, Pose.REST.item(-0.4f, -0.06f, -0.05f).itemRot(-194, 22, -60).scale(1.2f)
                    .arm(-61, -47, 0).body(-24).hold(118, 0, -68))
            .key(1, Easing.IN_OUT, Pose.REST);

    /** Backhand cross cut from left to right, rising a little. */
    public static final SwingAnimation DAGGER_3_SWING = SwingAnimation.of(DAGGER_3, 9)
            .key(0, Easing.LINEAR, Pose.REST)
            // hand across the body, blade cocked back to the left
            .key(0.9f / 9, Easing.LINEAR, Pose.REST.item(-0.38f, -0.02f, 0.04f).itemRot(-45, -30, 112).scale(1.2f)
                    .arm(-60, -44, 0).body(-22).hold(34, 0, 106))
            // the blade crosses the middle on its way up
            .key(2f / 9, Easing.IN, Pose.REST.item(-0.16f, 0.08f, -0.12f).itemRot(-110, -34, 112).scale(1.2f)
                    .arm(-82, 2, 0).body(0).hold(75, 0, 108))
            // and ends high on the right
            .key(3f / 9, Easing.OUT, Pose.REST.item(0.02f, 0.18f, -0.06f).itemRot(-180, -24, 112).scale(1.2f)
                    .arm(-96, 44, 0).body(20).hold(108, 0, 108))
            .key(5f / 9, Easing.OUT, Pose.REST.item(0.03f, 0.19f, -0.05f).itemRot(-187, -22, 112).scale(1.2f)
                    .arm(-98, 47, 0).body(22).hold(113, 0, 108))
            .key(1, Easing.IN_OUT, Pose.REST);

    /** Low stab from underneath, edge up. */
    public static final SwingAnimation DAGGER_4_SWING = SwingAnimation.of(DAGGER_4, 9)
            .key(0, Easing.LINEAR, Pose.REST)
            // hand low beside the hip, the blade turned over, edge up
            .key(0.9f / 9, Easing.LINEAR, Pose.REST.item(-0.02f, -0.24f, 0.14f).itemRot(-123, 10, -129).scale(1.2f)
                    .arm(26, 14, 0).body(26).hold(190, 39, -145))
            // up under the ribs
            .key(2f / 9, Easing.IN, Pose.REST.item(-0.32f, -0.06f, -0.12f).itemRot(-136, 24, -129).scale(1.2f)
                    .arm(-60, -16, 0).body(-24).hold(120, 50, -174))
            // a short recoil
            .key(2.8f / 9, Easing.OUT, Pose.REST.item(-0.3f, -0.06f, -0.04f).itemRot(-137, 27, -129).scale(1.2f)
                    .arm(-58, -15, 0).body(-20).hold(127, 47, -174))
            .key(5f / 9, Easing.OUT, Pose.REST.item(-0.29f, -0.05f, -0.02f).itemRot(-137, 28, -129).scale(1.2f)
                    .arm(-56, -14, 0).body(-18).hold(131, 46, -176))
            .key(1, Easing.IN_OUT, Pose.REST);

    /** The last one: the dagger flips over in the hand and is driven down with the whole arm. */
    public static final SwingAnimation DAGGER_5_SWING = SwingAnimation.of(DAGGER_5, 11)
            .key(0, Easing.LINEAR, Pose.REST)
            // fist over the head, point down and ahead
            .key(1f / 11, Easing.LINEAR, Pose.REST.item(-0.12f, 0.58f, 0.02f).itemRot(-126, 0, -31).scale(1.2f)
                    .arm(-158, 6, 0).body(14).hold(161, 9, -24))
            // it comes down through the middle
            .key(2f / 11, Easing.IN, Pose.REST.item(-0.26f, 0.42f, -0.1f).itemRot(-140, -39, -61).scale(1.2f)
                    .arm(-106, -14, 0).body(-14).hold(148, -25, 2))
            // up to the hilt
            .key(3f / 11, Easing.OUT, Pose.REST.item(-0.27f, 0.2f, -0.14f).itemRot(-144, -52, -61).scale(1.2f)
                    .arm(-68, -18, 0).body(-22).hold(114, -32, -21))
            .key(6f / 11, Easing.OUT, Pose.REST.item(-0.27f, 0.18f, -0.13f).itemRot(-145, -55, -61).scale(1.2f)
                    .arm(-64, -18, 0).body(-23).hold(111, -31, -24))
            .key(1, Easing.IN_OUT, Pose.REST);

    // ----------------------------------------------------------------------------------------------------
    // Sword: every cut begins where the one before it ended; the last one whirls round
    // ----------------------------------------------------------------------------------------------------

    /** Cut from right to left at chest height, falling a little. */
    public static final SwingAnimation SWORD_1_SWING = SwingAnimation.of(SWORD_1, 15)
            .key(0, Easing.LINEAR, Pose.REST)
            // arm drawn out to the right, blade trailing behind it
            .key(1.7f / 15, Easing.LINEAR, Pose.REST.item(0.1f, 0.1f, 0.05f).itemRot(-38, 32, -68)
                    .arm(-92, 48, 0).body(26).hold(8, 0, -75))
            // the blade crosses the middle, edge first
            .key(3f / 15, Easing.IN, Pose.REST.item(-0.12f, 0.03f, -0.12f).itemRot(-112, 34, -70)
                    .arm(-82, -8, 0).body(0).hold(72, 0, -78))
            // and runs out to the left
            .key(4.3f / 15, Easing.OUT, Pose.REST.item(-0.36f, -0.04f, -0.06f).itemRot(-180, 26, -68)
                    .arm(-68, -42, 0).body(-26).hold(108, 0, -80))
            // hold, drifting on a little
            .key(8.5f / 15, Easing.OUT, Pose.REST.item(-0.4f, -0.06f, -0.05f).itemRot(-188, 24, -68)
                    .arm(-65, -46, 0).body(-29).hold(114, 0, -80))
            .key(1, Easing.IN_OUT, Pose.REST);

    /** Backhand from the lower left to the upper right. */
    public static final SwingAnimation SWORD_2_SWING = SwingAnimation.of(SWORD_2, 15)
            .key(0, Easing.LINEAR, Pose.REST)
            // arm across the body, blade down to the left
            .key(1.7f / 15, Easing.LINEAR, Pose.REST.item(-0.36f, -0.02f, 0.04f).itemRot(-42, -30, 112)
                    .arm(-56, -46, 0).body(-26).hold(8, 0, 108))
            // the blade crosses the middle on its way up
            .key(3f / 15, Easing.IN, Pose.REST.item(-0.14f, 0.08f, -0.12f).itemRot(-112, -34, 112)
                    .arm(-82, 2, 0).body(0).hold(72, 0, 110))
            // and ends high on the right
            .key(4.3f / 15, Easing.OUT, Pose.REST.item(0.02f, 0.2f, -0.06f).itemRot(-176, -26, 112)
                    .arm(-104, 46, 0).body(24).hold(104, 0, 110))
            // hold, drifting on a little
            .key(8.5f / 15, Easing.OUT, Pose.REST.item(0.04f, 0.22f, -0.05f).itemRot(-183, -24, 112)
                    .arm(-107, 50, 0).body(27).hold(110, 0, 110))
            .key(1, Easing.IN_OUT, Pose.REST);

    /** Steep cut from over the right shoulder down to the left hip. */
    public static final SwingAnimation SWORD_3_SWING = SwingAnimation.of(SWORD_3, 15)
            .key(0, Easing.LINEAR, Pose.REST)
            // hilt over the shoulder, blade back behind the head
            .key(1.7f / 15, Easing.LINEAR, Pose.REST.item(0.06f, 0.26f, 0.05f).itemRot(-30, 28, -30)
                    .arm(-158, 18, 0).body(20).hold(-5, 0, -25))
            // it falls through the middle
            .key(3f / 15, Easing.IN, Pose.REST.item(-0.12f, 0.12f, -0.14f).itemRot(-108, 32, -32)
                    .arm(-92, -8, 0).body(0).hold(62, 0, -30))
            // down to the left
            .key(4.3f / 15, Easing.OUT, Pose.REST.item(-0.28f, -0.1f, -0.1f).itemRot(-168, 30, -34)
                    .arm(-38, -30, 0).body(-24).hold(92, 0, -32))
            // hold, drifting on a little
            .key(8.5f / 15, Easing.OUT, Pose.REST.item(-0.3f, -0.12f, -0.09f).itemRot(-175, 28, -34)
                    .arm(-34, -32, 0).body(-27).hold(96, 0, -32))
            .key(1, Easing.IN_OUT, Pose.REST);

    /** The whole body whirls round once, the blade with it, from the left over the front and round the back. */
    public static final SwingAnimation SWORD_4_SWING = SwingAnimation.of(SWORD_4, 18)
            .key(0, Easing.LINEAR, Pose.REST)
            // coiled up to the left, blade behind the left shoulder
            .key(2.2f / 18, Easing.LINEAR, Pose.REST.item(-0.4f, 0.02f, 0.06f).itemRot(-35, -34, 92)
                    .arm(-78, -50, 0).body(-34).hold(10, 0, 85))
            // it crosses the front
            .key(4f / 18, Easing.IN, Pose.REST.item(-0.17f, 0.06f, -0.14f).itemRot(-106, -36, 94)
                    .arm(-86, 4, 0).body(14).hold(78, 0, 88))
            // out of sight on the right while the body turns on
            .key(5.5f / 18, Easing.LINEAR, Pose.REST.item(1.15f, 0.12f, 0.1f).itemRot(-186, -26, 94)
                    .arm(-86, 40, 0).body(118).hold(95, 0, 90))
            .key(6.7f / 18, Easing.LINEAR, Pose.REST.item(1.15f, 0.12f, 0.1f).itemRot(-186, -26, 94)
                    .arm(-85, 41, 0).body(194).hold(95, 0, 90))
            // round the back: it comes in again from the left
            .key(6.702f / 18, Easing.LINEAR, Pose.REST.item(-2, -0.02f, 0.05f).itemRot(-60, -30, 90)
                    .arm(-85, 41, 0).body(194).hold(95, 0, 90))
            // past the front a second time, slower
            .key(8.5f / 18, Easing.LINEAR, Pose.REST.item(-0.16f, 0.03f, -0.1f).itemRot(-120, -32, 92)
                    .arm(-84, 42, 0).body(312).hold(95, 0, 90))
            // and out to the right
            .key(10.2f / 18, Easing.OUT, Pose.REST.item(0.06f, 0.02f, -0.04f).itemRot(-172, -26, 94)
                    .arm(-76, 44, 0).body(368).hold(98, 0, 90))
            // (a whole turn less is the same pose: so the way back to rest is short)
            .key(10.202f / 18, Easing.LINEAR, Pose.REST.item(0.06f, 0.02f, -0.04f).itemRot(-172, -26, 94)
                    .arm(-76, 44, 0).body(8).hold(98, 0, 90))
            .key(1, Easing.IN_OUT, Pose.REST);

    // ----------------------------------------------------------------------------------------------------
    // Rapier: nothing but the point. Arm and blade one line, the other arm thrown back for balance
    // ----------------------------------------------------------------------------------------------------

    /** High thrust at the throat, from the shoulder. */
    public static final SwingAnimation RAPIER_1_SWING = SwingAnimation.of(RAPIER_1, 11)
            .key(0, Easing.LINEAR, Pose.REST)
            // hand drawn back beside the face, point on the throat; the other arm balances behind
            .key(0.9f / 11, Easing.LINEAR, Pose.REST.item(0.22f, 0.36f, 0.36f).itemRot(-100, 3, -73)
                    .arm(-62, 28, 0).body(26).hold(132, 46, -74).off(38, -28, 0))
            // the thrust: arm and blade one line
            .key(2f / 11, Easing.IN, Pose.REST.item(0.1f, 0.42f, 0.08f).itemRot(-133, 2, -73)
                    .arm(-102, -12, 0).body(-30).hold(50, -26, -72).off(54, -52, 0))
            // a short recoil
            .key(2.9f / 11, Easing.OUT, Pose.REST.item(0.12f, 0.41f, 0.16f).itemRot(-131, 2, -73)
                    .arm(-97, -10, 0).body(-25).hold(55, -19, -71).off(50, -48, 0))
            .key(6f / 11, Easing.OUT, Pose.REST.item(0.13f, 0.4f, 0.19f).itemRot(-130, 3, -73)
                    .arm(-94, -8, 0).body(-22).hold(59, -14, -70).off(48, -45, 0))
            .key(1, Easing.IN_OUT, Pose.REST);

    /** Low thrust under the guard. */
    public static final SwingAnimation RAPIER_2_SWING = SwingAnimation.of(RAPIER_2, 11)
            .key(0, Easing.LINEAR, Pose.REST)
            // hand dropped to the hip, point forward
            .key(0.9f / 11, Easing.LINEAR, Pose.REST.item(-0.1f, -0.26f, 0.4f).itemRot(-106, 3, -63)
                    .arm(24, 14, 0).body(26).hold(-31, 18, 59).off(38, -28, 0))
            // the thrust, up from below
            .key(2f / 11, Easing.IN, Pose.REST.item(-0.26f, -0.2f, 0.12f).itemRot(-107, 22, -63)
                    .arm(-62, -14, 0).body(-30).hold(32, -6, -50).off(54, -52, 0))
            // a short recoil
            .key(2.9f / 11, Easing.OUT, Pose.REST.item(-0.25f, -0.2f, 0.19f).itemRot(-106, 22, -63)
                    .arm(-58, -12, 0).body(-25).hold(33, 1, -46).off(50, -48, 0))
            .key(6f / 11, Easing.OUT, Pose.REST.item(-0.24f, -0.2f, 0.22f).itemRot(-104, 24, -63)
                    .arm(-55, -10, 0).body(-22).hold(33, 6, -44).off(48, -45, 0))
            .key(1, Easing.IN_OUT, Pose.REST);

    /** The lunge: drawn all the way back, then everything behind the point. */
    public static final SwingAnimation RAPIER_3_SWING = SwingAnimation.of(RAPIER_3, 13)
            .key(0, Easing.LINEAR, Pose.REST)
            // elbow far behind, chest turned away, the other arm reaching ahead
            .key(1f / 13, Easing.LINEAR, Pose.REST.item(0.24f, -0.08f, 0.56f).itemRot(-99, 11, -63)
                    .arm(40, 12, 0).body(42).hold(-30, 2, 69).off(-72, -8, 0))
            // the lunge: the shoulder goes with it, the other arm is thrown back
            .key(2f / 13, Easing.IN, Pose.REST.item(-0.08f, 0, -0.1f).itemRot(-116, 18, -63)
                    .arm(-86, -14, 0).body(-46).hold(34, -37, -57).off(66, -62, 0))
            // held out a moment longer than the others
            .key(3.2f / 13, Easing.OUT, Pose.REST.item(-0.06f, -0.01f, -0.03f).itemRot(-117, 19, -63)
                    .arm(-84, -13, 0).body(-42).hold(37, -33, -54).off(62, -58, 0))
            .key(7.5f / 13, Easing.OUT, Pose.REST.item(-0.05f, -0.02f, 0).itemRot(-116, 20, -63)
                    .arm(-82, -12, 0).body(-39).hold(39, -28, -52).off(60, -56, 0))
            .key(1, Easing.IN_OUT, Pose.REST);

    // ----------------------------------------------------------------------------------------------------
    // Katana: the draw, then three long cuts with both hands
    // ----------------------------------------------------------------------------------------------------

    /** The draw: out of the sheath at the left hip and across, in one movement. */
    public static final SwingAnimation KATANA_1_SWING = SwingAnimation.of(KATANA_1, 16)
            .key(0, Easing.LINEAR, Pose.REST)
            // both hands at the left hip, blade behind it as in its sheath, edge up
            .key(0.9f / 16, Easing.LINEAR, Pose.REST.item(-0.66f, -0.18f, 0.1f).itemRot(-26, -24, 100)
                    .arm(-34, -62, 0).body(-36).hold(54, -56, 130))
            // it flashes across the middle, one-handed; the other hand stays on the sheath
            .key(2f / 16, Easing.IN, Pose.REST.item(-0.18f, 0.04f, -0.14f).itemRot(-108, -36, 102)
                    .arm(-80, 0, 0).body(0).hold(74, 0, 100).off(10, 6, 0))
            // and ends out on the right
            .key(3.2f / 16, Easing.OUT, Pose.REST.item(0.04f, 0.14f, -0.06f).itemRot(-176, -26, 104)
                    .arm(-94, 48, 0).body(26).hold(104, 0, 104).off(30, 14, 0))
            // a long still hold
            .key(9f / 16, Easing.OUT, Pose.REST.item(0.06f, 0.16f, -0.05f).itemRot(-183, -24, 104)
                    .arm(-97, 52, 0).body(29).hold(110, 0, 104).off(32, 15, 0))
            .key(1, Easing.IN_OUT, Pose.REST);

    /** Long two-handed cut from over the right shoulder to the left hip. */
    public static final SwingAnimation KATANA_2_SWING = SwingAnimation.of(KATANA_2, 16)
            .key(0, Easing.LINEAR, Pose.REST)
            // both hands over the right shoulder, blade up behind it
            .key(1.7f / 16, Easing.LINEAR, Pose.REST.item(0.06f, 0.28f, 0.04f).itemRot(-28, 26, -36)
                    .arm(-138, -2, 0).body(30).hold(0, 0, -34).off(-103, -50, 0))
            // the cut falls through the middle
            .key(3f / 16, Easing.IN, Pose.REST.item(-0.14f, 0.08f, -0.14f).itemRot(-108, 34, -38)
                    .arm(-84, -26, 0).body(4).hold(66, 0, -38).off(-82, -78, 0))
            // all the way down to the left
            .key(4.5f / 16, Easing.OUT, Pose.REST.item(-0.32f, -0.12f, -0.08f).itemRot(-170, 28, -40)
                    .arm(-44, -40, 0).body(-20).hold(92, 0, -42).off(-70, -72, 0))
            // hold, drifting on a little
            .key(9f / 16, Easing.OUT, Pose.REST.item(-0.34f, -0.14f, -0.07f).itemRot(-176, 26, -40)
                    .arm(-40, -42, 0).body(-22).hold(96, 0, -42).off(-70, -72, 0))
            .key(1, Easing.IN_OUT, Pose.REST);

    /** Rising cut, from the left hip up over the right shoulder, edge up. */
    public static final SwingAnimation KATANA_3_SWING = SwingAnimation.of(KATANA_3, 16)
            .key(0, Easing.LINEAR, Pose.REST)
            // both hands low on the left, the edge turned up
            .key(1.7f / 16, Easing.LINEAR, Pose.REST.item(-0.34f, -0.14f, 0.04f).itemRot(-36, -28, 138)
                    .arm(-36, -42, 0).body(-24).hold(6, 0, 138).off(-66, -57, 0))
            // up through the middle
            .key(3f / 16, Easing.IN, Pose.REST.item(-0.17f, 0.06f, -0.14f).itemRot(-106, -36, 136)
                    .arm(-76, -24, 0).body(2).hold(66, 0, 134).off(-86, -67, 0))
            // until the arms are high
            .key(4.5f / 16, Easing.OUT, Pose.REST.item(0, 0.26f, -0.04f).itemRot(-172, -26, 134)
                    .arm(-124, -4, 0).body(26).hold(92, 0, 132).off(-96, -80, 0))
            // hold, drifting on a little
            .key(9f / 16, Easing.OUT, Pose.REST.item(0.02f, 0.28f, -0.03f).itemRot(-178, -24, 134)
                    .arm(-128, -2, 0).body(28).hold(96, 0, 132).off(-96, -78, 0))
            .key(1, Easing.IN_OUT, Pose.REST);

    /** The great overhead cut, straight down. */
    public static final SwingAnimation KATANA_4_SWING = SwingAnimation.of(KATANA_4, 18)
            .key(0, Easing.LINEAR, Pose.REST)
            // both hands over the head, blade down the back
            .key(1.8f / 18, Easing.LINEAR, Pose.REST.item(-0.14f, 0.3f, 0.05f).itemRot(-20, 12, -8)
                    .arm(-168, -14, 0).body(6).hold(-25, 0, -8).off(-129, -70, 0))
            // it splits the middle from top to bottom
            .key(3f / 18, Easing.IN, Pose.REST.item(-0.22f, 0.12f, -0.04f).itemRot(-94, 15, -8)
                    .arm(-90, -26, 0).body(-2).hold(68, 0, -12).off(-85, -72, 0))
            // down to the knees
            .key(4.5f / 18, Easing.OUT, Pose.REST.item(-0.22f, 0.06f, -0.03f).itemRot(-150, 14, -9)
                    .arm(-44, -30, 0).body(-8).hold(74, 0, -14).off(-74, -84, 0))
            // the longest hold of the chain
            .key(11f / 18, Easing.OUT, Pose.REST.item(-0.22f, 0.04f, -0.02f).itemRot(-155, 14, -9)
                    .arm(-40, -31, 0).body(-9).hold(77, 0, -14).off(-74, -84, 0))
            .key(1, Easing.IN_OUT, Pose.REST);

    // ----------------------------------------------------------------------------------------------------
    // Scythe: both hands, slow and heavy; the blade hangs on the edge side, so it reaches the middle before the shaft does
    // ----------------------------------------------------------------------------------------------------

    /** The first reap: one huge arc from right to left. */
    public static final SwingAnimation SCYTHE_1_SWING = SwingAnimation.of(SCYTHE_1, 24)
            .key(0, Easing.LINEAR, Pose.REST)
            // swung far back to the right
            .key(3.9f / 24, Easing.IN_OUT, Pose.REST.item(0.1f, -0.27f, -0.05f).itemRot(-52, 56, -76).scale(1.15f)
                    .arm(-66, 34, 0).body(42).hold(22, 0, -82).off(-74, -49, 0))
            // the blade sweeps across the front, point first
            .key(6f / 24, Easing.IN, Pose.REST.item(-0.08f, -0.39f, -0.12f).itemRot(-97, 58, -78).scale(1.15f)
                    .arm(-62, -16, 0).body(4).hold(60, 0, -84).off(-82, -86, 0))
            // and carries everything to the left
            .key(8.6f / 24, Easing.OUT, Pose.REST.item(-0.3f, -0.17f, -0.14f).itemRot(-152, 52, -76).scale(1.15f)
                    .arm(-56, -48, 0).body(-34).hold(102, 0, -82).off(-82, -74, 0))
            // its weight runs out slowly
            .key(15f / 24, Easing.OUT, Pose.REST.item(-0.33f, -0.18f, -0.13f).itemRot(-157, 51, -76).scale(1.15f)
                    .arm(-54, -51, 0).body(-37).hold(107, 0, -82).off(-82, -72, 0))
            .key(1, Easing.IN_OUT, Pose.REST);

    /** The return: the same arc from left to right. */
    public static final SwingAnimation SCYTHE_2_SWING = SwingAnimation.of(SCYTHE_2, 24)
            .key(0, Easing.LINEAR, Pose.REST)
            // the blade turned over, far back on the left
            .key(3.9f / 24, Easing.IN_OUT, Pose.REST.item(-0.44f, -0.27f, -0.02f).itemRot(-54, -54, 102).scale(1.15f)
                    .arm(-56, -48, 0).body(-38).hold(18, 0, 98).off(-79, -59, 0))
            // back across the front
            .key(6f / 24, Easing.IN, Pose.REST.item(-0.26f, -0.37f, -0.12f).itemRot(-99, -58, 102).scale(1.15f)
                    .arm(-68, -7, 0).body(2).hold(62, 0, 98).off(-86, -83, 0))
            // out to the right
            .key(8.6f / 24, Easing.OUT, Pose.REST.item(-0.04f, -0.19f, -0.14f).itemRot(-150, -52, 102).scale(1.15f)
                    .arm(-84, 32, 0).body(36).hold(100, 0, 98).off(-87, -88, 0))
            // its weight runs out slowly
            .key(15f / 24, Easing.OUT, Pose.REST.item(-0.01f, -0.18f, -0.13f).itemRot(-155, -51, 102).scale(1.15f)
                    .arm(-86, 35, 0).body(39).hold(105, 0, 98).off(-86, -82, 0))
            .key(1, Easing.IN_OUT, Pose.REST);

    /** The harvest: lifted over the head and brought down in the widest arc of all. */
    public static final SwingAnimation SCYTHE_3_SWING = SwingAnimation.of(SCYTHE_3, 28)
            .key(0, Easing.LINEAR, Pose.REST)
            // lifted high over the right shoulder
            .key(3.9f / 28, Easing.IN_OUT, Pose.REST.item(0.02f, -0.03f, -0.04f).itemRot(-44, 44, -36).scale(1.15f)
                    .arm(-150, -4, 0).body(30).hold(-4, 0, -34).off(-108, -42, 0))
            // down through the middle
            .key(6f / 28, Easing.IN, Pose.REST.item(-0.08f, -0.21f, -0.16f).itemRot(-94, 50, -44).scale(1.15f)
                    .arm(-80, -20, 0).body(6).hold(58, 0, -46).off(-76, -92, 0))
            // and low along the ground to the left
            .key(9f / 28, Easing.OUT, Pose.REST.item(-0.26f, -0.07f, -0.16f).itemRot(-148, 46, -54).scale(1.15f)
                    .arm(-42, -46, 0).body(-34).hold(98, 0, -56).off(-82, -76, 0))
            // its weight runs out slowly
            .key(17f / 28, Easing.OUT, Pose.REST.item(-0.29f, -0.08f, -0.15f).itemRot(-153, 45, -55).scale(1.15f)
                    .arm(-40, -49, 0).body(-37).hold(103, 0, -57).off(-82, -74, 0))
            .key(1, Easing.IN_OUT, Pose.REST);

    // ----------------------------------------------------------------------------------------------------
    // Spear: both hands on the shaft, left shoulder ahead; the rear hand drives it
    // ----------------------------------------------------------------------------------------------------

    /** Jab at the middle, both hands on the shaft. */
    public static final SwingAnimation SPEAR_1_SWING = SwingAnimation.of(SPEAR_1, 19)
            .key(0, Easing.LINEAR, Pose.REST)
            // the shaft pulled back along the hip, left shoulder ahead
            .key(2.4f / 19, Easing.IN_OUT, Pose.REST.item(0.08f, -0.16f, 0.86f).itemRot(-100, 0, -59)
                    .arm(18, -12, 0).body(46).hold(-29, 13, 49).off(-34, -44, 0))
            // the jab: the rear hand drives it forward
            .key(4f / 19, Easing.IN, Pose.REST.item(0, -0.06f, 0.34f).itemRot(-116, 18, -59)
                    .arm(-58, -26, 0).body(2).hold(40, -1, -32).off(-70, -46, 0))
            // the shaft slides back a little
            .key(5.4f / 19, Easing.OUT, Pose.REST.item(0.013f, -0.076f, 0.423f).itemRot(-113, 16, -59)
                    .arm(-50.4f, -24.6f, 0).body(7).hold(36, 8, -28).off(-66, -48, 0))
            .key(11f / 19, Easing.OUT, Pose.REST.item(0.018f, -0.082f, 0.454f).itemRot(-112, 15, -59)
                    .arm(-47.36f, -24.04f, 0).body(9).hold(34, 11, -26).off(-64, -50, 0))
            .key(1, Easing.IN_OUT, Pose.REST);

    /** Jab at the face, from the shoulder. */
    public static final SwingAnimation SPEAR_2_SWING = SwingAnimation.of(SPEAR_2, 19)
            .key(0, Easing.LINEAR, Pose.REST)
            // the shaft lifted to the shoulder
            .key(2.4f / 19, Easing.IN_OUT, Pose.REST.item(0.14f, 0.14f, 0.84f).itemRot(-95, 5, -59)
                    .arm(-50, 10, 0).body(46).hold(43, 64, 24).off(-65, -44, 0))
            // the jab, level with the eyes
            .key(4f / 19, Easing.IN, Pose.REST.item(0.06f, 0.2f, 0.32f).itemRot(-121, 14, -59)
                    .arm(-88, -26, 0).body(2).hold(69, -18, -29).off(-88, -40, 0))
            // the shaft slides back a little
            .key(5.4f / 19, Easing.OUT, Pose.REST.item(0.073f, 0.19f, 0.403f).itemRot(-117, 12, -59)
                    .arm(-84.2f, -22.4f, 0).body(7).hold(70, -8, -28).off(-86, -41, 0))
            .key(11f / 19, Easing.OUT, Pose.REST.item(0.078f, 0.187f, 0.434f).itemRot(-116, 12, -59)
                    .arm(-82.68f, -20.96f, 0).body(9).hold(70, -4, -27).off(-86, -42, 0))
            .key(1, Easing.IN_OUT, Pose.REST);

    /** Jab at the legs and up, the longest of the three. */
    public static final SwingAnimation SPEAR_3_SWING = SwingAnimation.of(SPEAR_3, 19)
            .key(0, Easing.LINEAR, Pose.REST)
            // the shaft low and far back
            .key(2.4f / 19, Easing.IN_OUT, Pose.REST.item(-0.06f, -0.24f, 0.9f).itemRot(-108, -6, -59)
                    .arm(30, -14, 0).body(46).hold(-34, 6, 46).off(-33, -78, 0))
            // the jab, up from below
            .key(4f / 19, Easing.IN, Pose.REST.item(-0.2f, -0.18f, 0.24f).itemRot(-109, 14, -59)
                    .arm(-52, -28, 0).body(2).hold(30, 2, -32).off(-67, -48, 0))
            // the shaft slides back a little
            .key(5.4f / 19, Easing.OUT, Pose.REST.item(-0.178f, -0.19f, 0.346f).itemRot(-109, 11, -59)
                    .arm(-43.8f, -26.6f, 0).body(7).hold(26, 10, -28).off(-62, -52, 0))
            .key(11f / 19, Easing.OUT, Pose.REST.item(-0.169f, -0.193f, 0.385f).itemRot(-109, 10, -59)
                    .arm(-40.52f, -26.04f, 0).body(9).hold(24, 13, -25).off(-61, -53, 0))
            .key(1, Easing.IN_OUT, Pose.REST);

    /** The sweep: the whole length of the spear from right to left. */
    public static final SwingAnimation SPEAR_4_SWING = SwingAnimation.of(SPEAR_4, 23)
            .key(0, Easing.LINEAR, Pose.REST)
            // swung out to the right
            .key(2.9f / 23, Easing.IN_OUT, Pose.REST.item(0.14f, 0.04f, 0.02f).itemRot(-62, 32, -78)
                    .arm(-68, 24, 0).body(46).hold(26, 0, -84).off(-76, -58, 0))
            // the point crosses the middle
            .key(5f / 23, Easing.IN, Pose.REST.item(-0.1f, 0, -0.16f).itemRot(-111, 36, -80)
                    .arm(-80, -22, 0).body(4).hold(70, 0, -86).off(-88, -86, 0))
            // and clears everything to the left
            .key(7.2f / 23, Easing.OUT, Pose.REST.item(-0.34f, -0.04f, -0.1f).itemRot(-160, 30, -78)
                    .arm(-74, -44, 0).body(-32).hold(98, 0, -84).off(-74, -42, 0))
            // hold, drifting on a little
            .key(13f / 23, Easing.OUT, Pose.REST.item(-0.37f, -0.05f, -0.09f).itemRot(-165, 28, -78)
                    .arm(-72, -47, 0).body(-35).hold(102, 0, -84).off(-74, -50, 0))
            .key(1, Easing.IN_OUT, Pose.REST);

    // ----------------------------------------------------------------------------------------------------
    // The signature moves. Nobody clicks these: SignatureMoves plays them, and its blows and looks (SpiritMoveFx) come at the ticks named here
    // ----------------------------------------------------------------------------------------------------

    /** Shadow Step: folded up small with the dagger turned back along the arm, gone, and there again behind them with the point raised. */
    public static final SwingAnimation MOVE_DAGGER_SWING = SwingAnimation.of(MOVE_DAGGER, 12)
            .key(0, Easing.LINEAR, Pose.REST)
            // pulled in: fist at the chest, blade turned back
            .key(1f / 12, Easing.LINEAR, Pose.REST.item(-0.36f, -0.06f, 0.16f).itemRot(-158, -60, -53).scale(1.1f)
                    .arm(-58, -52, 0).body(-36).hold(150, 20, -60).off(-50, -40, 0))
            // tick 2, the blink is over: the fist beside the head, the point on them
            .key(2f / 12, Easing.IN, Pose.REST.item(0, 0.44f, 0.04f).itemRot(-113, 10, -10).scale(1.2f)
                    .arm(-132, 22, 0).body(24).hold(158, 36, -51).off(-62, -22, 0))
            // waiting for the moment
            .key(8f / 12, Easing.OUT, Pose.REST.item(0.02f, 0.46f, 0.08f).itemRot(-111, 11, -10).scale(1.2f)
                    .arm(-136, 24, 0).body(27).hold(160, 36, -51).off(-60, -20, 0))
            .key(1, Easing.IN_OUT, Pose.REST);

    /** Crescent: both hands drive the blade from far behind the right shoulder down to the left hip; the slash leaves it at tick 5. */
    public static final SwingAnimation MOVE_SWORD_SWING = SwingAnimation.of(MOVE_SWORD, 20)
            .key(0, Easing.LINEAR, Pose.REST)
            // the blade all the way down the back, chest turned away
            .key(3.4f / 20, Easing.IN_OUT, Pose.REST.item(0.12f, 0.32f, 0.08f).itemRot(-18, 28, -44).scale(1.08f)
                    .arm(-146, 0, 0).body(44).hold(-18, 0, -40).off(-108, -46, 0))
            // tick 5: it crosses the middle, and the slash flies off it
            .key(5f / 20, Easing.IN, Pose.REST.item(-0.14f, 0.08f, -0.2f).itemRot(-108, 34, -46).scale(1.12f)
                    .arm(-86, -26, 0).body(2).hold(66, 0, -46).off(-83, -80, 0))
            // the whole body goes after it
            .key(6.8f / 20, Easing.OUT, Pose.REST.item(-0.38f, -0.14f, -0.08f).itemRot(-180, 28, -48).scale(1.08f)
                    .arm(-42, -46, 0).body(-36).hold(100, 0, -50).off(-72, -70, 0))
            // a long hold, drifting on
            .key(13f / 20, Easing.OUT, Pose.REST.item(-0.42f, -0.17f, -0.07f).itemRot(-190, 26, -48).scale(1.08f)
                    .arm(-36, -50, 0).body(-42).hold(107, 0, -50).off(-72, -68, 0))
            .key(1, Easing.IN_OUT, Pose.REST);

    /** Thousand Points: five thrusts, each at another spot (ticks 3, 5, 7, 9), and the last with everything behind it (12). */
    public static final SwingAnimation MOVE_RAPIER_SWING = SwingAnimation.of(MOVE_RAPIER, 18)
            .key(0, Easing.LINEAR, Pose.REST)
            .key(1.9f / 18, Easing.LINEAR, Pose.REST.item(0.2f, 0.28f, 0.42f).itemRot(-118, 12, -63)
                    .arm(-56, 22, 0).body(20).hold(73, 49, -60).off(40, -30, 0))
            // high and to the right
            .key(3f / 18, Easing.IN, Pose.REST.item(0.12f, 0.34f, 0.06f).itemRot(-127.7f, 10.7f, -63)
                    .arm(-104, -10, 0).body(-28).hold(50, -25, -64).off(54, -50, 0))
            .key(4.1f / 18, Easing.OUT, Pose.REST.item(-0.08f, 0.02f, 0.36f).itemRot(-112, 20, -63)
                    .arm(-60, -2, 0).body(-4).hold(50, 20, -62).off(48, -42, 0))
            // low and to the left
            .key(5f / 18, Easing.IN, Pose.REST.item(-0.26f, -0.14f, 0.06f).itemRot(-111, 18.2f, -63)
                    .arm(-66, -22, 0).body(-30).hold(24, 3, -73).off(54, -52, 0))
            .key(6.1f / 18, Easing.OUT, Pose.REST.item(0.1f, 0.02f, 0.36f).itemRot(-119, 22, -63)
                    .arm(-62, -14, 0).body(-4).hold(40, 14, -68).off(48, -42, 0))
            // from the right (the arm: high and across)
            .key(7f / 18, Easing.IN, Pose.REST.item(0.32f, 0.1f, 0.06f).itemRot(-131.2f, 23.7f, -63)
                    .arm(-98, -34, 0).body(-26).hold(25, -29, -72).off(54, -50, 0))
            .key(8.1f / 18, Easing.OUT, Pose.REST.item(0.2f, -0.06f, 0.36f).itemRot(-122, 23, -63)
                    .arm(-58, -4, 0).body(-4).hold(44, 20, -66).off(48, -42, 0))
            // low and to the right
            .key(9f / 18, Easing.IN, Pose.REST.item(0.06f, -0.16f, 0.06f).itemRot(-115.9f, 22.8f, -63)
                    .arm(-72, 4, 0).body(-30).hold(49, 5, -66).off(56, -52, 0))
            // drawn back as far as it goes
            .key(10.7f / 18, Easing.OUT, Pose.REST.item(0.2f, -0.02f, 0.6f).itemRot(-118, 26, -63)
                    .arm(36, 14, 0).body(46).hold(-36, 21, 78).off(-76, -6, 0))
            // tick 12: the lunge
            .key(12f / 18, Easing.IN, Pose.REST.item(-0.1f, 0.04f, -0.18f).itemRot(-116.4f, 15.6f, -63)
                    .arm(-88, -16, 0).body(-52).hold(16, -22, -79).off(68, -64, 0))
            .key(13.2f / 18, Easing.OUT, Pose.REST.item(-0.09f, 0.03f, -0.1f).itemRot(-116, 16, -63)
                    .arm(-86, -15, 0).body(-48).hold(19, -18, -77).off(65, -60, 0))
            .key(15f / 18, Easing.OUT, Pose.REST.item(-0.08f, 0.02f, -0.08f).itemRot(-116, 17, -63)
                    .arm(-85, -14, 0).body(-46).hold(21, -16, -76).off(63, -58, 0))
            .key(1, Easing.IN_OUT, Pose.REST);

    /** Severing Line: low with the blade in its sheath, then past everybody in one flat line; still; the blood is flicked off; back into the sheath. */
    public static final SwingAnimation MOVE_KATANA_SWING = SwingAnimation.of(MOVE_KATANA, 22)
            .key(0, Easing.LINEAR, Pose.REST)
            // both hands at the left hip, the shoulder ahead
            .key(1.8f / 22, Easing.LINEAR, Pose.REST.item(-0.64f, -0.22f, 0.1f).itemRot(-26, -24, 96)
                    .arm(-32, -62, 0).body(-38).hold(54, -56, 126))
            // drawn tight until tick 4
            .key(4f / 22, Easing.IN_OUT, Pose.REST.item(-0.7f, -0.26f, 0.14f).itemRot(-20, -22, 96)
                    .arm(-27, -66, 0).body(-48).hold(54, -56, 126))
            // the draw, flat across, while the body is already on its way
            .key(5.5f / 22, Easing.IN, Pose.REST.item(-0.18f, 0.02f, -0.18f).itemRot(-108, -36, 94).scale(1.1f)
                    .arm(-80, 0, 0).body(0).hold(74, 0, 92).off(10, 6, 0))
            // tick 7: past them, the arm all the way out
            .key(7f / 22, Easing.OUT, Pose.REST.item(0.06f, 0.1f, -0.08f).itemRot(-178, -25, 96).scale(1.05f)
                    .arm(-90, 56, 0).body(34).hold(106, 0, 96).off(36, 18, 0))
            // nothing moves
            .key(13f / 22, Easing.OUT, Pose.REST.item(0.07f, 0.11f, -0.07f).itemRot(-181, -24, 96).scale(1.05f)
                    .arm(-91, 58, 0).body(36).hold(108, 0, 96).off(37, 19, 0))
            // one flick, down and out
            .key(14.4f / 22, Easing.IN, Pose.REST.item(0.06f, 0, -0.2f).itemRot(-152, -38, 34)
                    .arm(-46, 38, 0).body(24).hold(70, 12, 40).off(24, 12, 0))
            .key(15.4f / 22, Easing.OUT, Pose.REST.item(0.07f, -0.02f, -0.19f).itemRot(-157, -36, 36)
                    .arm(-43, 40, 0).body(25).hold(74, 12, 38).off(24, 12, 0))
            // round to the left hip, as if into the sheath
            .key(19f / 22, Easing.IN_OUT, Pose.REST.item(-0.6f, -0.2f, 0.06f).itemRot(-34, -24, 92)
                    .arm(-34, -58, 0).body(-28).hold(54, -50, 120))
            .key(1, Easing.IN_OUT, Pose.REST);

    /** Reaping: the blade goes out over their heads and drags them all in (ticks 2 to 11), then it comes round the whole circle (14). */
    public static final SwingAnimation MOVE_SCYTHE_SWING = SwingAnimation.of(MOVE_SCYTHE, 30)
            .key(0, Easing.LINEAR, Pose.REST)
            // out and up, the blade hanging behind them
            .key(2.3f / 30, Easing.IN_OUT, Pose.REST.item(-0.1f, 0.1f, -0.34f).itemRot(-95, 19, -42).scale(1.15f)
                    .arm(-108, -14, 0).body(-14).hold(68, -24, 3).off(-98, -60, 0))
            // drags: slowly, it is heavy
            .key(7f / 30, Easing.IN_OUT, Pose.REST.item(0, -0.04f, -0.08f).itemRot(-80, 30, -46).scale(1.15f)
                    .arm(-72, -4, 0).body(14).hold(6, 14, -4).off(-82, -60, 0))
            .key(10.8f / 30, Easing.IN_OUT, Pose.REST.item(0.1f, -0.2f, 0.08f).itemRot(-58, 42, -56).scale(1.15f)
                    .arm(-66, 16, 0).body(34).hold(14, 20, -40).off(-76, -56, 0))
            // swung back to the right
            .key(12.2f / 30, Easing.LINEAR, Pose.REST.item(0.14f, -0.27f, -0.02f).itemRot(-46, 54, -82).scale(1.15f)
                    .arm(-64, 38, 0).body(48).hold(14, 0, -86).off(-74, -46, 0))
            // tick 14: across the front
            .key(14f / 30, Easing.IN, Pose.REST.item(-0.08f, -0.36f, -0.14f).itemRot(-98, 58, -84).scale(1.15f)
                    .arm(-66, -16, 0).body(2).hold(62, 0, -90).off(-82, -86, 0))
            // out of sight on the left while the body turns on
            .key(15.6f / 30, Easing.LINEAR, Pose.REST.item(-1.7f, -0.2f, 0).itemRot(-160, 50, -84).scale(1.15f)
                    .arm(-66, -40, 0).body(-102).hold(96, 0, -90).off(-82, -76, 0))
            .key(17.2f / 30, Easing.LINEAR, Pose.REST.item(-1.7f, -0.2f, 0).itemRot(-160, 50, -84).scale(1.15f)
                    .arm(-66, -42, 0).body(-194).hold(98, 0, -90).off(-82, -76, 0))
            // round the back: it comes in again from the right
            .key(17.202f / 30, Easing.LINEAR, Pose.REST.item(1.9f, -0.3f, 0).itemRot(-60, 54, -84).scale(1.15f)
                    .arm(-66, -42, 0).body(-194).hold(98, 0, -90).off(-82, -76, 0))
            // past the front a second time, slower
            .key(19.6f / 30, Easing.LINEAR, Pose.REST.item(-0.06f, -0.38f, -0.1f).itemRot(-100, 56, -82).scale(1.15f)
                    .arm(-62, -44, 0).body(-318).hold(99, 0, -88).off(-82, -74, 0))
            // and its weight runs out on the left
            .key(22.4f / 30, Easing.OUT, Pose.REST.item(-0.32f, -0.2f, -0.12f).itemRot(-154, 51, -80).scale(1.15f)
                    .arm(-55, -50, 0).body(-396).hold(106, 0, -86).off(-82, -72, 0))
            // (a whole turn less is the same pose: so the way back to rest is short)
            .key(22.402f / 30, Easing.LINEAR, Pose.REST.item(-0.32f, -0.2f, -0.12f).itemRot(-154, 51, -80).scale(1.15f)
                    .arm(-55, -50, 0).body(-36).hold(106, 0, -86).off(-82, -72, 0))
            .key(1, Easing.IN_OUT, Pose.REST);

    /** Returning Lance, the throw: over the shoulder like a javelin; at tick 5 the spear is gone and the hand still reaches after it. */
    public static final SwingAnimation MOVE_SPEAR_SWING = SwingAnimation.of(MOVE_SPEAR, 14)
            .key(0, Easing.LINEAR, Pose.REST)
            // the shaft beside the ear, the other arm points the way
            .key(3.3f / 14, Easing.IN_OUT, Pose.REST.item(0.34f, 0.66f, 0.72f).itemRot(-128, 2, -63)
                    .arm(-162, 16, 0).body(48).hold(145, -57, -84).off(-84, -12, 0))
            // tick 5: it leaves the hand
            .key(5f / 14, Easing.IN, Pose.REST.item(0, 0.5f, -0.24f).itemRot(-125.4f, 1, -63)
                    .arm(-112, -8, 0).body(-18).hold(64, -29, -73).off(30, -30, 0))
            // the empty arm swings through
            .key(6.6f / 14, Easing.OUT, Pose.REST.item(-0.06f, 0.42f, -0.3f).itemRot(-122, 4, -63)
                    .arm(-72, -22, 0).body(-40).hold(40, -20, -70).off(44, -40, 0))
            // and stays reaching out
            .key(10.5f / 14, Easing.OUT, Pose.REST.item(-0.06f, 0.4f, -0.3f).itemRot(-121, 4, -63)
                    .arm(-92, -14, 0).body(-28).hold(40, -20, -70).off(36, -34, 0))
            .key(1, Easing.IN_OUT, Pose.REST);

    /** Returning Lance, the catch: the hand is already up, at tick 2 the spear is in it, and its swing is taken down into the guard. */
    public static final SwingAnimation MOVE_SPEAR_CATCH_SWING = SwingAnimation.of(MOVE_SPEAR_CATCH, 10)
            .key(0, Easing.LINEAR, Pose.REST)
            // tick 2: caught, high and to the right
            .key(2f / 10, Easing.LINEAR, Pose.REST.item(0.06f, 0.26f, -0.16f).itemRot(-30, 6, -18)
                    .arm(-124, 26, 0).body(-14).hold(20, 20, -30).off(20, -16, 0))
            // it still pulls the arm back
            .key(3.2f / 10, Easing.OUT, Pose.REST.item(0.12f, 0.32f, -0.02f).itemRot(-10, 10, -30)
                    .arm(-136, 40, 0).body(20).hold(4, 20, -30).off(10, -10, 0))
            // and comes round and down
            .key(6.4f / 10, Easing.IN_OUT, Pose.REST.item(-0.04f, -0.04f, 0.16f).itemRot(-62, 10, -20)
                    .arm(-50, -14, 0).body(14).hold(40, 0, -10).off(-52, -46, 0))
            .key(1, Easing.IN_OUT, Pose.REST);

    static void registerAll() {
        SwingAnimations.register(SHURIKEN_1_SWING);
        SwingAnimations.register(MOVE_SHURIKEN_SWING);
        SwingAnimations.register(DAGGER_1_SWING);
        SwingAnimations.register(DAGGER_2_SWING);
        SwingAnimations.register(DAGGER_3_SWING);
        SwingAnimations.register(DAGGER_4_SWING);
        SwingAnimations.register(DAGGER_5_SWING);
        SwingAnimations.register(SWORD_1_SWING);
        SwingAnimations.register(SWORD_2_SWING);
        SwingAnimations.register(SWORD_3_SWING);
        SwingAnimations.register(SWORD_4_SWING);
        SwingAnimations.register(RAPIER_1_SWING);
        SwingAnimations.register(RAPIER_2_SWING);
        SwingAnimations.register(RAPIER_3_SWING);
        SwingAnimations.register(KATANA_1_SWING);
        SwingAnimations.register(KATANA_2_SWING);
        SwingAnimations.register(KATANA_3_SWING);
        SwingAnimations.register(KATANA_4_SWING);
        SwingAnimations.register(SCYTHE_1_SWING);
        SwingAnimations.register(SCYTHE_2_SWING);
        SwingAnimations.register(SCYTHE_3_SWING);
        SwingAnimations.register(SPEAR_1_SWING);
        SwingAnimations.register(SPEAR_2_SWING);
        SwingAnimations.register(SPEAR_3_SWING);
        SwingAnimations.register(SPEAR_4_SWING);
        SwingAnimations.register(MOVE_DAGGER_SWING);
        SwingAnimations.register(MOVE_SWORD_SWING);
        SwingAnimations.register(MOVE_RAPIER_SWING);
        SwingAnimations.register(MOVE_KATANA_SWING);
        SwingAnimations.register(MOVE_SCYTHE_SWING);
        SwingAnimations.register(MOVE_SPEAR_SWING);
        SwingAnimations.register(MOVE_SPEAR_CATCH_SWING);
    }
}
