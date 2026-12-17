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
 * Its meter is Bizarreness (Uniqueness.standardMeter: 1/8 a second carried, fades 0.5 a second put away, no return
 * from the last level). Miracles, Resurrections and new marionettes add to it (FoolState.BIZARRENESS_PER_...). Its
 * powers follow the wiki's Sequences, and Fool.gate says which level each Sequence needs:
 *  Composed     0+  Sequence 9-7: Spirit Vision, Danger Intuition, Clown Body, Paper Daggers, Paper Figurine
 *                   Substitute, Underwater Breathing, Air Bullet, Flaming Jump, Illusion, Damage Transfer.
 *  Odd         25+  Sequence 6-3: Faceless, Spirit Body Threads, Marionette Interchange, Historical Projection,
 *                   Historical Borrowing, Gray Fog.
 *  Bizarre     50+  Sequence 2-1: Miracle, Resurrection, Grafting.
 *  Unravelling 75+  Sequence 0 (none yet). Bound for good; at 100 the Bizarreness countdown starts (part 10).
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

    public static final int COMPOSED = 0, ODD = 1, BIZARRE = 2, UNRAVELLING = 3;
    static final String[] LEVELS = {"Composed", "Odd", "Bizarre", "Unravelling"};
    /** The meter's colours: mask white, fog lilac, Sefirah violet, a bruised red. */
    static final int[] COLOURS = {0xD8D8D8, 0xA9A3BF, 0x8C6CC0, 0xB0304E};

    /** Carried but not worn: its powers sleep and its prices are paid at this share. */
    public static final float INVENTORY_SHARE = .5f;

    /** The always-on bookkeeping (how long it has been worn): part 1's own boon. */
    public static final FoolCore CORE = new FoolCore();

    public static final Uniqueness UNIQUENESS = Uniqueness.create(ID, NAME)
            .worn()                                                    // the head slot
            .onlyWhenWorn(INVENTORY_SHARE)
            .passive()                                                 // nothing to cast: R passes it by
            .standardMeter("Bizarreness", LEVELS, COLOURS[0], COLOURS[1], COLOURS[2], COLOURS[3])
            .gate(Fool::gate)                                          // after standardMeter, so this gate wins
            .hudIcon("fool/bizarreness")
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
            // ---- part 10 (downsides): Seer's Frailty, Worms of Spirit, Losing Yourself, Bizarreness countdown
            .drawback(new FoolDownsides.SeersFrailty())
            .drawback(new FoolDownsides.WormsOfSpirit())
            .drawback(new FoolDownsides.LosingYourself())
            .drawback(new FoolDownsides.LosingControl())
            // (end of part 10)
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
     * The Bizarreness level a power of this Sequence needs: Sequence 9-7 the first, 6-3 the second, 2-1 the third,
     * 0 the last. Parts read it through their uniqueness (wielder.uniqueness().requiredLevel(sequence)) or with this.
     */
    public static int gate(int sequence) {
        if (sequence <= 0) return UNRAVELLING;
        if (sequence <= 2) return BIZARRE;
        if (sequence <= 6) return ODD;
        return COMPOSED;
    }

    /** True while the player wears the mask on their head (client and server: the look reads it too). */
    public static boolean wearing(Player player) {
        return UNIQUENESS.wornBy(player);
    }

    /** True while its powers work for them: worn (or bound to them) and the meter is high enough for this Sequence. */
    public static boolean has(ServerPlayer player, int sequence) {
        Wielder wielder = wielder(player);
        return wielder.empowered() && wielder.corruptionLevel() >= UNIQUENESS.requiredLevel(sequence);
    }

    /** The Wielder its boons and downsides see for this player now (an empty stack when they do not carry it). */
    public static Wielder wielder(ServerPlayer player) {
        return UNIQUENESS.wielder(player.level(), player, SealedArtifacts.carried(player, ID));
    }
}
