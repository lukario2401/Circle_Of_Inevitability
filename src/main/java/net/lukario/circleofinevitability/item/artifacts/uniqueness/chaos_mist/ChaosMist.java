package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathway;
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
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Mist Sphere: the Uniqueness of the Broker (Chaos Mist) Pathway of the Uncertain Mist, a glass sphere with pale
 * white fog shifting inside (luka, 2026-12-21: "make it way more complex"). docs/SEALED_ARTIFACTS.md describes it for
 * players; the shared plan is /mnt/project-files/chaos-mist/CONTRACT.md.
 *
 * This class is the core (part 1): the item, awake or dormant, and where its keys go.
 *
 *  - Awake: held in either hand. Dormant: anywhere else on you. Dormant, the Gray bar fills at a quarter of the speed
 *    (rate) and its effects work at half strength (power). Not on you at all: both are 0.
 *  - The Gray bar (GrayBar, 0-100) fills with every deal made, kept, Accusation landed and conflict brokered, and drains
 *    slowly when idle. The HUD shows it (client/chaos_mist/GrayBarHud).
 *  - Everything is on R (ChaosMistKeys): a tap offers the item in your other hand to the mob you look at (Under the
 *    Table) or blinks you inside your Vortex; a double tap brokers a fight between two mobs; sneak + R weaves the Vortex
 *    when an enemy is within 24 blocks, else opens the Gray Ledger. With other Uniquenesses on you, sneak + R opens the
 *    chooser first (UniquenessKey); picking the Mist Sphere there opens the Ledger (chooserList), never the Vortex.
 *  - The parts (contracts, protection, guilt, mist form, Vortex, ledger and favours, brokering, looks, downsides) plug
 *    their hooks in ChaosMistWiring.connect(), run from the static block at the end of this class.
 */
public final class ChaosMist {
    public static final String ID = "chaos_mist";
    public static final String NAME = "The Mist Sphere";
    /** As the tooltip names it ("the Uniqueness of ..."). */
    public static final String PATHWAY = "the Chaos Mist Pathway";
    /** Its gui icon (textures/gui/chaos_mist/sphere.png). */
    public static final String ICON = "chaos_mist/sphere";

    /** The sphere itself: the first line of its powers in the tooltip. */
    public static final ChaosMistCore CORE = new ChaosMistCore();

    /** What R does: tap, double tap, all through ChaosMistKeys. */
    public static final UniquePower BROKER = UniquePower.of("chaos_mist/broker", "The Broker's Hand",
            ICON, 9, 0,
            "Tap R looking at a mob with an item in your other hand: offer it under the table (a truce, a hire, a bribe "
                    + "to leave, or a refusal). Inside your Vortex, tap R to blink where you look. Double-tap R on one mob, "
                    + "then on another within 5 seconds: broker a fight between them. Sneak + R: weave the Vortex if an "
                    + "enemy is near, else open the Gray Ledger.",
            (player, level) -> ChaosMistKeys.pressR(player, level));

    public static final Uniqueness UNIQUENESS = Uniqueness.create(ID, NAME)
            .power(BROKER)                                             // R: ChaosMistKeys.pressR (tap / double tap)
            .picker(ChaosMistKeys::sneakR)                             // sneak + R: Vortex, else the Ledger
            .chooserList(ChaosMistKeys::fromChooser)                   // picked in the multi-Uniqueness chooser: the Ledger
            .keyFromInventory()                                        // R reaches it from anywhere on you
            .castsOnlyFromKey()                                        // a plain right-click does nothing
            .corruption(0, sequence -> 0, 0)                          // no meter: the Gray bar is its meter
            .noMeter("Its powers come from its Gray bar, its contracts and its debts.")
            .cooldown(0)                                              // each power keeps its own wait
            .powersExplainRefusals()                                   // ChaosMistKeys says why when nothing happened
            .potency(ChaosMist::power)
            .hudIcon(ICON)
            .boon(CORE)
            // ---- part 2 (contracts): boons go here, if any
            // (end of part 2)
            // ---- part 3 (Overseer's Protection, Pacifying Aura): boons go here
            .boon(ChaosMistProtection.BOON)                           // bounce off ordinary foes, the barrier against Beyonders
            .boon(ChaosMistAura.BOON)                                 // weak mobs stay calm until you strike first
            // (end of part 3)
            // ---- part 4 (Accusation, Shifting Blame): boons go here
            // (end of part 4)
            // ---- part 5 (White Mist form, Uncertainty): boons go here
            .boon(new WhiteMistBoon())                                // system 8: mist below 30%, a killing blow caught
            .boon(new UncertaintyBoon())                              // system 9: the uncertain blow, uncertain arrows
            // (end of part 5)
            // ---- part 6 (Vortex): boons go here, if any
            // (end of part 6)
            // ---- part 7 (Debts and Favours): boons go here, if any
            // (end of part 7)
            // ---- part 8 (brokering): boons go here, if any
            // (end of part 8)
            // ---- round 2 part C (Words of Order): boons go here
            .boon(WordsOfOrderBoon.BOON)                              // Halt!, Silence!, Exile!, Guilty!, the Edict, Release!
            // (end of round 2 part C)
            // ---- round 2 part B (Chaos and Uncertainty, Accusation): passives and triggers, all weighed by the Sequence gap
            .boon(DisorderAura.BOON)                                  // the aura: foes turn on each other, swing wide, stumble
            .boon(ScrambledPowers.BOON)                               // your hits may lock a Beyonder's powers
            .boon(BothOutcomes.BOON)                                  // some hits happen twice
            .boon(Loophole.BOON)                                      // a foe's harmful effect may go back to it
            .boon(ChaoticCollapse.BOON)                               // the disordered and the guilty burst when they die
            .boon(Indictment.BOON)                                    // full guilt: indicted, the crowd turns, cross-examination
            .boon(GuiltyConscience.BOON)                              // the guilty heal less and drag their feet
            .boon(Accomplices.BOON)                                   // guilt passes on when the guilty die
            // (end of round 2 part B)
            // ---- part 10 (downsides): drawbacks go here
            .drawback(new DealsBindDrawback())                        // 1: its line only (the rule: Contracts.breach)
            .drawback(new SwindlersDrawback())                        // 2: its line only (the rule: Contracts.decide)
            .drawback(new HungryMistDrawback())                       // 4: mist form and the Vortex eat your hunger
            .drawback(new CritFizzle())                               // 3 (part 5): 10% of your own crits fizzle
            .drawback(new BrokenWordDrawback())                       // round 2 part C: a breach silences the Words
            // (end of part 10)
            .effects(new Uniqueness.Effects() {
                @Override
                public void cast(ServerLevel level, ServerPlayer player, UniquePower power) {
                    Vec3 at = spherePos(player);
                    level.sendParticles(ParticleTypes.WHITE_SMOKE, at.x, at.y, at.z, 5, .08, .08, .08, .01);
                    Spells.sound(level, at, SoundEvents.AMETHYST_BLOCK_CHIME, .4f, 1.6f);
                }
            });

    private ChaosMist() {}

    // =========================
    // Where it is
    // =========================

    /** True if this stack is the sphere. */
    public static boolean isSphere(ItemStack stack) {
        return UNIQUENESS.is(stack);
    }

    /**
     * True while the sphere is in either hand, or anywhere on a Beyonder of its own Pathway (Chaos Mist: it never sleeps on
     * them, luka 2026-12-22): it acts at full strength. Client and server.
     */
    public static boolean awake(@Nullable Player player) {
        return player != null && (hand(player) != null || ChaosMistPathway.PATHWAY.equals(SoulCore.getPathway(player)) && inInventory(player));
    }

    /** True while the sphere is anywhere on the player (hands, inventory, armour slots). Server. */
    public static boolean carries(@Nullable ServerPlayer player) {
        return player != null && (awake(player) || !SealedArtifacts.carried(player, ID).isEmpty());
    }

    /** True while the sphere is anywhere on the player. Client and server (looks through the inventory itself). */
    public static boolean onPlayer(@Nullable Player player) {
        return player != null && (hand(player) != null || inInventory(player));
    }

    private static boolean inInventory(Player player) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++)
            if (isSphere(inventory.getItem(i))) return true;
        return false;
    }

    /** How strong its effects are: 1 held, 0.5 elsewhere on you, 0 not on you. */
    public static float power(@Nullable Player player) {
        if (awake(player)) return (float) ChaosMistTuning.AWAKE_POWER;
        return onPlayer(player) ? (float) ChaosMistTuning.CARRIED_POWER : 0f;
    }

    /** How fast its Gray bar fills: 1 held, 0.25 elsewhere on you, 0 not on you. */
    public static float rate(@Nullable Player player) {
        if (awake(player)) return (float) ChaosMistTuning.AWAKE_RATE;
        return onPlayer(player) ? (float) ChaosMistTuning.CARRIED_RATE : 0f;
    }

    /** The hand the sphere is in, or null when it is not held. */
    public static @Nullable InteractionHand hand(Player player) {
        if (isSphere(player.getMainHandItem())) return InteractionHand.MAIN_HAND;
        if (isSphere(player.getOffhandItem())) return InteractionHand.OFF_HAND;
        return null;
    }

    /**
     * The hand Under the Table offers from: the hand that does not hold the sphere. Sphere in the main hand: the off
     * hand. Sphere in the off hand, or not held at all (dormant): the main hand.
     */
    public static InteractionHand otherHand(Player player) {
        return hand(player) == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }

    /** What Under the Table would offer now: the stack in the other hand (EMPTY if none). */
    public static ItemStack offered(Player player) {
        ItemStack stack = player.getItemInHand(otherHand(player));
        return isSphere(stack) ? ItemStack.EMPTY : stack;
    }

    /** Roughly where the sphere is: the hand that holds it, or the main hand. For particles. */
    public static Vec3 spherePos(Player player) {
        boolean offhand = isSphere(player.getOffhandItem()) && !isSphere(player.getMainHandItem());
        HumanoidArm arm = offhand ? player.getMainArm().getOpposite() : player.getMainArm();
        double side = arm == HumanoidArm.RIGHT ? 1 : -1;
        double yaw = Math.toRadians(player.yBodyRot);
        return player.position().add(-Math.cos(yaw) * .35 * side, player.getBbHeight() * .55, -Math.sin(yaw) * .35 * side);
    }

    // Last in the class on purpose: connect() registers listeners and hooks that read the fields above, so every static
    // field must already be assigned when this runs (the Wheel of Fortune crashed at startup when it sat higher up).
    static {
        UNIQUENESS.tooltip(MeterTooltip.of(UNIQUENESS, PATHWAY));
        ChaosMistWiring.connect();                                  // the parts' hooks
    }
}
