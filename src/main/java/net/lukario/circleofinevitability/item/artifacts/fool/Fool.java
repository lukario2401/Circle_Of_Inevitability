package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.MeterTooltip;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifacts;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The Fool's Mask: the Uniqueness of the Fool Pathway (AttendantOfMysteries in code), a blank white clown mask worn
 * on the head, gray fog curling round it. It has nothing to cast (Uniqueness.passive, luka 2026-12-17): every power
 * is always on or goes off by itself when something happens. While it is worn, only the mask and a cape show on its
 * wearer, wrapped in gray fog (client/fool, part 2). docs/SEALED_ARTIFACTS.md describes it for players.
 *
 * Worn on the head its powers work; anywhere else in the inventory they sleep, but its prices are still paid at
 * INVENTORY_SHARE (Uniqueness.onlyWhenWorn).
 *
 * It has no meter (luka 2026-12-17: the Bizarreness meter is gone): every power works from the moment it is worn,
 * Sequence 9 to 1 alike. Its price instead is Losing Control (FoolDownsides): a 5 minute countdown that every kill
 * sets back to the start; when it reaches 0 its wearer dies. Its powers still name their Sequence (from the wiki):
 *  Sequence 9-7: Spirit Vision, Danger Intuition, Clown Body, Paper Daggers, Paper Figurine Substitute, Underwater
 *                Breathing, Air Bullet, Flaming Jump, Illusion, Damage Transfer.
 *  Sequence 6-3: Faceless, Spirit Body Threads, Marionette Interchange, Historical Projection, Historical Borrowing,
 *                Gray Fog.
 *  Sequence 2-1: Miracle, Resurrection, Grafting.
 *
 * Each power is a boon or a downside in its own file (parts 3-10, see /mnt/project-files/fool/CONTRACT.md); this
 * class only wires them, in this order (it matters: the first boon that saves you from death wins, so Paper Figurine
 * comes before Marionette Interchange, Miracle and Resurrection). Shared numbers and per-player counters are in
 * FoolState.
 */
public final class Fool {
    public static final String ID = "fool";
    public static final String NAME = "The Fool's Mask";
    /** As the tooltip names it ("the Uniqueness of ..."). */
    public static final String PATHWAY = "the Fool Pathway";

    /** The one level there is (no meter): every power's gate. */
    public static final int COMPOSED = 0;

    /** Carried but not worn: its powers sleep and its prices are paid at this share. */
    public static final float INVENTORY_SHARE = .5f;

    /** The always-on bookkeeping (how long it has been worn): part 1's own boon. */
    public static final FoolCore CORE = new FoolCore();

    public static final Uniqueness UNIQUENESS = Uniqueness.create(ID, NAME)
            .worn()                                                    // the head slot
            .onlyWhenWorn(INVENTORY_SHARE)
            .passive()                                                 // nothing to cast: R passes it by
            .corruption(0, sequence -> 0, 0)                          // no meter: nothing grows
            .noMeter("Nothing to cast: its powers work by themselves while you wear it.")
            .gate(Fool::gate)
            .hudIcon("fool/mask")
            // ---- unsealed (luka 2026-12-17): sneak + right-click in hand switches; see FoolUnsealed
            .mode("Sealed", FoolUnsealed.SEALED_RGB)
            .mode("Unsealed", FoolUnsealed.UNSEALED_RGB)
            .noModeGlint()
            .onModeSet(FoolUnsealed::look)
            .boon(CORE)
            // ---- part 3: Spirit Vision, Clown Body, Underwater Breathing, Faceless
            .boon(FoolPassives.SPIRIT_VISION)
            .boon(FoolPassives.CLOWN_BODY)
            .boon(FoolPassives.UNDERWATER_BREATHING)
            .boon(FoolPassives.FACELESS)
            // (end of part 3)
            // ---- part 4: Danger Intuition, Damage Transfer
            .boon(FoolDangerIntuition.BOON)
            .boon(FoolDamageTransfer.BOON)
            // (end of part 4)
            // ---- part 5: Paper Figurine Substitute, Marionette Interchange (first two death saves, in this order)
            .boon(FoolFigurine.BOON)
            .boon(FoolInterchange.BOON)
            // (end of part 5)
            // ---- part 6: Paper Daggers, Air Bullet, Flaming Jump, Illusion
            .boon(FoolPaperDaggers.BOON)
            .boon(FoolAirBullet.BOON)
            .boon(FoolFlamingJump.BOON)
            .boon(FoolIllusion.BOON)
            // (end of part 6)
            // ---- part 7: Spirit Body Threads
            .boon(FoolMarionettes.THREADS)
            // (end of part 7)
            // ---- part 8: Historical Projection, Historical Borrowing, Gray Fog
            .boon(FoolHistoricalProjection.BOON)
            .boon(FoolHistoricalBorrowing.BOON)
            .boon(FoolGrayFog.BOON)
            // (end of part 8)
            // ---- part 9: Miracle, Resurrection (the last two death saves, in this order), Grafting
            .boon(FoolMiracle.BOON)
            .boon(FoolResurrection.BOON)
            .boon(FoolGrafting.BOON)
            // (end of part 9)
            // ---- part 10 (downsides): Seer's Frailty, Worms of Spirit, Losing Yourself, Losing Control (5 min, kills reset)
            .drawback(new FoolDownsides.SeersFrailty())
            .drawback(new FoolDownsides.WormsOfSpirit())
            .drawback(new FoolDownsides.LosingYourself())
            .drawback(new FoolDownsides.LosingControl())
            // (end of part 10)
            // ---- unsealed: its powers and prices (each minLevel UNSEALED), and the hold on sealing it again
            .boon(new FoolUnsealed.Powers())
            .drawback(new FoolUnsealed.SealHold())
            .drawback(new FoolUnsealed.Traitor())
            .drawback(new FoolUnsealed.ThinBlood())
            .effects(new Uniqueness.Effects() {
                @Override
                public void levelReached(ServerLevel level, ServerPlayer player, Uniqueness.Level reached) {
                    Vec3 at = player.position();
                    level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 1, at.z, 24, .5, .8, .5, .01);
                    level.sendParticles(ParticleTypes.WHITE_ASH, at.x, at.y + 1.2, at.z, 40, .6, .9, .6, .02);
                    Spells.sound(level, at, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1f, .6f);
                }
            });

    static {
        UNIQUENESS.tooltip(MeterTooltip.of(UNIQUENESS, PATHWAY));
        FoolInterchange.marionettesOf = FoolMarionettes::of;          // part 7: Interchange swaps with thread marionettes
    }

    private Fool() {}

    /**
     * The level a power of this Sequence needs: always the first, since the mask has no meter (every power works while
     * it is worn). Kept so that a future gate (by Sequence, by time worn...) is one change here. Parts read it through
     * their uniqueness (wielder.uniqueness().requiredLevel(sequence)) or with this.
     */
    public static int gate(int sequence) {
        return COMPOSED;
    }

    /** True while the player wears the mask on their head (client and server: the look reads it too). */
    public static boolean wearing(Player player) {
        return UNIQUENESS.wornBy(player);
    }

    /** True while its powers work for them: worn (or bound to them), at the level this Sequence needs (Fool.gate). */
    public static boolean has(ServerPlayer player, int sequence) {
        Wielder wielder = wielder(player);
        return wielder.empowered() && wielder.corruptionLevel() >= UNIQUENESS.requiredLevel(sequence);
    }

    /** The Wielder its boons and downsides see for this player now (an empty stack when they do not carry it). */
    public static Wielder wielder(ServerPlayer player) {
        return UNIQUENESS.wielder(player.level(), player, SealedArtifacts.carried(player, ID));
    }
}
