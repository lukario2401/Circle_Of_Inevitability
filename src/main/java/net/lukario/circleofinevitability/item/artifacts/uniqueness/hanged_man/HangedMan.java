package net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.MeterTooltip;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifacts;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquePower;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Hanged Man: the Uniqueness of the Dark Angel (Hanged Man) Pathway, a pale leather glove that takes the souls of the
 * Beyonders its bearer kills (luka, 2026-12-18). docs/SEALED_ARTIFACTS.md describes it for players.
 *
 *  - Kill a Beyonder mob while the glove is awake and its soul goes into the glove (HangedManCapture), 33 at most.
 *  - Three slots: a soul in a slot lends the powers of its Pathway and Sequence (part 4, HangedManPowers via
 *    HangedManSouls.Hooks.isActive / castActive and its own boons).
 *  - A soul can be let out as a servant, a spectral copy of the Beyonder it was, that attacks or guards, and sent back
 *    in (part 3). If the servant dies, the soul is lost (HangedManSouls handles that).
 *
 * Controls (luka, 2026-12-18): sneak + right-click opens the soul screen (put souls in the slots), sneak + R lists every
 * ability of the slotted souls (pick up to 3), R fires all the picked ones at once; passives need no key. R reaches it from anywhere on you
 * (keyFromInventory). R goes through HangedManSouls.Hooks.pressR, sneak + right-click through Hooks.openScreen (both set
 * in HangedManWiring), sneak + R to HangedManControls.openAbilityList.
 *
 * Awake: in either hand (awake). Elsewhere on you its boons and slot powers still work at half strength (potency),
 * but it takes no souls. It has no meter: nothing grows and nothing gates (noMeter).
 */
public final class HangedMan {
    public static final String ID = "hanged_man";
    public static final String NAME = "The Hanged Man";
    /** As the tooltip names it ("the Uniqueness of ..."). */
    public static final String PATHWAY = "the Dark Angel (Hanged Man) Pathway";

    public static final float AWAKE_POWER = 1f, ASLEEP_POWER = .5f;

    /** The glove itself: the first line of its powers in the tooltip, and the soul count. */
    public static final HangedManCore CORE = new HangedManCore();

    /**
     * What R casts. The selected slot's picked ability goes off through HangedManSouls.Hooks.pressR. False when nothing went off, so no cooldown is spent.
     */
    public static final UniquePower SOULS_GIFT = UniquePower.of("hanged_man/souls_gift", "Soul's Gift",
            "hanged_man/glove", 9, 0,
            "Fire every ability you picked (up to 3) from your slotted souls at once. Sneak + R picks them; "
                    + "sneak + right-click the glove to put souls in its slots.",
            (player, level) -> HangedManSouls.Hooks.pressR.test(player, level));

    public static final Uniqueness UNIQUENESS = Uniqueness.create(ID, NAME)
            .power(SOULS_GIFT)                                         // R: the selected slot (Hooks.pressR)
            .keyFromInventory()                                        // R reaches it from anywhere on you
            .castsOnlyFromKey()                                        // a plain right-click does nothing (luka, 2026-12-18)
            .picker(HangedManControls::openAbilityList)                // sneak + R: pick the ability R casts
            .useScreen((player, stack) -> HangedManSouls.Hooks.openScreen.accept(player))   // sneak + right-click: the soul screen
            .corruption(0, sequence -> 0, 0)                          // no meter: nothing grows
            .noMeter("Its powers come from the souls in its three slots.")
            .cooldown(0)                                              // each slot waits by itself (HangedManPowers)
            .potency(HangedMan::power)
            .damageTaken(.5f)                                         // half damage while it is on you
            .damageDealt(1.5f)
            .killHeal(.15f)
            .hudIcon("hanged_man/glove")
            .boon(CORE)
            // ---- part 4 (powers): the slot souls' passives as boons go here
            // (end of part 4)
            // ---- part 3 (servants / screen): servant boons go here, if any
            // (end of part 3)
            .effects(new Uniqueness.Effects() {
                @Override
                public void cast(ServerLevel level, ServerPlayer player, UniquePower power) {
                    Vec3 at = glovePos(player);
                    level.sendParticles(ParticleTypes.SOUL, at.x, at.y, at.z, 4, .1, .1, .1, .02);
                    Spells.sound(level, at, SoundEvents.SOUL_ESCAPE.value(), .6f, 1.4f);
                }
            });

    static {
        UNIQUENESS.tooltip(MeterTooltip.of(UNIQUENESS, PATHWAY));
        HangedManWiring.connect();                                  // the parts' hooks (servants, screen, powers)
    }

    private HangedMan() {}

    /** True if this stack is the glove. */
    public static boolean isGlove(ItemStack stack) {
        return UNIQUENESS.is(stack);
    }

    /** True while the glove is in either hand: it takes souls and works at full strength. Client and server. */
    public static boolean awake(Player player) {
        return player != null && (isGlove(player.getMainHandItem()) || isGlove(player.getOffhandItem()));
    }

    /** True while the glove is anywhere on the player. */
    public static boolean carries(ServerPlayer player) {
        return !SealedArtifacts.carried(player, ID).isEmpty();
    }

    /** 1 awake, 0.5 elsewhere on you (boons, slot powers and the stats above all scale with it). */
    public static float power(Player player) {
        return awake(player) ? AWAKE_POWER : ASLEEP_POWER;
    }

    /** Roughly where the glove is: the hand that holds it, or the main hand. For particles and the soul wisps. */
    public static Vec3 glovePos(Player player) {
        boolean offhand = isGlove(player.getOffhandItem()) && !isGlove(player.getMainHandItem());
        HumanoidArm arm = offhand ? player.getMainArm().getOpposite() : player.getMainArm();
        double side = arm == HumanoidArm.RIGHT ? 1 : -1;
        double yaw = Math.toRadians(player.yBodyRot);
        return player.position().add(-Math.cos(yaw) * .35 * side, player.getBbHeight() * .55, -Math.sin(yaw) * .35 * side);
    }

    /** The hand the glove is in, or null when it is not held. */
    public static @Nullable InteractionHand hand(Player player) {
        if (isGlove(player.getMainHandItem())) return InteractionHand.MAIN_HAND;
        if (isGlove(player.getOffhandItem())) return InteractionHand.OFF_HAND;
        return null;
    }
}
