package net.lukario.circleofinevitability.item.artifacts;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.prince_of_abolition.PrinceOfAbolition;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquePower;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniquenesses;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.ArmorLoopholeBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.DistortedContractsBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.ImperialTaxBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.KneelBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.RemembranceBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.HierarchyBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.LoopholeBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.RealBriberyBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.TheirOrderBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.AbolishedDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.AvariceDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.DisorderOfMindDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.DistortedIntentDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.EmperorsMausoleumDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.EntropyDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.FallenCourtDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.LawCatchesUpDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.LawlessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.LoopholesDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.LoseYourselfDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.TributeDrawback;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * The Black Emperor: the Uniqueness of the Prince Of Abolition Pathway, a crown. Every number lives here; the mechanics
 * are the reusable Uniqueness framework (item/artifacts/uniqueness). docs/SEALED_ARTIFACTS.md describes it for players.
 *
 * Worn (or carried), it lends every Prince Of Abolition ability, cast every 0.2 s for no spirituality, with the
 * Uniqueness key (R) or right-click in hand. Its powers beyond that: Disordered Scales (your blows x0.5 to x3, about
 * x2.1 on average; hits on you cut to 5-40%, about 17%), Everyone Has A Price (buy mobs with money), The Loophole
 * (cheat death every 2 minutes), Distorted Contracts (projectiles turn back, pets and vexes defect), Hierarchy
 * (weaker mobs cannot target you), Their Order (mausoleums, Seals and fields last twice as long; orders count double).
 * And powers of its own: Abolish a Rule (Sequence 1) and Write the Law (Sequence 0) in BlackEmperorPowers, and the
 * edicts in BlackEmperorEdicts (Bribe Death, Annulment, The Loyal Court, Usurp, Redefine, Pour Out Disorder).
 * More boons: Imperial Tax (kills drop coins), A Loophole in Their Armor (every 5th blow ignores armor), Kneel
 * (villagers and illagers kneel; illagers leave you be until Anarchy).
 * Its looks: BlackEmperorFx.
 *
 * Its meter is Disorder: 1 point every 8 s worn (and a little per cast):
 *  Order       0+   Sequence 3-9 abilities. Everything has a price, avarice, lawless, the Fallen Court, entropy,
 *                   disorder of the mind, the law catches up, distorted intent.
 *  Loophole   25+   + loopholes in your protection; Lawyers join the Court.
 *  Corruption 50+   Sequence 1-2. Totems fail half the time; plain food feeds half; no trades; the ground decays; Bribers.
 *  Anarchy    75+   Sequence 0. Bound for good. Rebirth fails half the time; casts backfire; illager patrols; you are
 *                   abolished from the world now and then; you lose yourself; Earls. At 100: the Emperor's Mausoleum in 3 minutes.
 * Put away before Anarchy, the disorder fades 0.5 a second.
 */
public final class BlackEmperor {
    public static final String ID = "black_emperor_uniqueness";
    public static final int ORDER = 0, LOOPHOLE = 1, CORRUPTION = 2, ANARCHY = 3;
    static final String[] LEVELS = {"Order", "Loophole", "Corruption", "Anarchy"};

    public static final FallenCourtDrawback COURT = new FallenCourtDrawback(
            new int[]{90, 75, 60, 45},                       // seconds between waves, by level
            new int[]{1, 1, 2, 2},                           // courtiers per wave
            new int[]{2, 3, 4, 5},                           // never more about at once
            new int[][]{{0}, {0, 1}, {0, 1, 2}, {1, 2, 3}},  // ranks: Barbarian, Lawyer, Briber, Earl
            new int[]{2, 3, 4, 8},                           // tribute by rank, in coins
            30,                                              // seconds to pay
            20 * 120);                                       // each leaves after 2 minutes
    public static final EmperorsMausoleumDrawback MAUSOLEUM = new EmperorsMausoleumDrawback(180, 10, 20 * 60 * 10);
    public static final LawCatchesUpDrawback LAW = new LawCatchesUpDrawback(new int[]{60, 45, 30, 20}, new float[]{3, 5, 8, 12});
    public static final TheirOrderBoon THEIR_ORDER = new TheirOrderBoon(2f, 2);
    public static final RealBriberyBoon BRIBERY = new RealBriberyBoon(8, 20 * 120, 150, 24, 20 * 6);
    public static final LoopholeBoon LOOPHOLE_BOON = new LoopholeBoon(20 * 120, 20 * 10);
    public static final ImperialTaxBoon TAX = new ImperialTaxBoon(10, 27);
    public static final ArmorLoopholeBoon ARMOR_LOOPHOLE = new ArmorLoopholeBoon(5);
    public static final KneelBoon KNEEL = new KneelBoon(8, 20 * 4, 20 * 60, 20 * 10, ANARCHY, "Anarchy",
            KneelBoon.VILLAGERS_AND_RAIDERS);
    public static final RemembranceBoon REMEMBRANCE = new RemembranceBoon(BlackEmperorEdicts.ANNUL_SECONDS + 2,
            "The crown remembers your last " + BlackEmperorEdicts.ANNUL_SECONDS + " seconds, for Annulment to undo.");

    public static final Uniqueness UNIQUENESS = Uniqueness.create(ID, "The Black Emperor")
            .pathway(PrinceOfAbolition.PATHWAY, 3, 6, 7)                                    // keys 3, 6, 7 are wheels
            .power(BlackEmperorPowers.ABOLISH_A_RULE)                                        // its own two, beyond the pathway
            .power(BlackEmperorPowers.WRITE_THE_LAW)
            .power(BlackEmperorEdicts.POUR_OUT_DISORDER)                                     // and its edicts
            .power(BlackEmperorEdicts.ANNULMENT)
            .power(BlackEmperorEdicts.REDEFINE)
            .power(BlackEmperorEdicts.BRIBE_DEATH)
            .power(BlackEmperorEdicts.USURP)
            .power(BlackEmperorEdicts.LOYAL_COURT)
            .worn()
            .meter("Disorder")
            .level(LEVELS[ORDER], 0, 0xD8B860)
            .level(LEVELS[LOOPHOLE], 25, 0xB890E8)
            .level(LEVELS[CORRUPTION], 50, 0x9040D0)
            .level(LEVELS[ANARCHY], 75, 0xC02870)
            .gate(sequence -> sequence == 0 ? ANARCHY : sequence <= 2 ? CORRUPTION : ORDER)
            .noReturnFrom(ANARCHY)
            .corruption(1 / 8.0,                                                              // per second carried
                    sequence -> sequence == 0 ? .5 : sequence <= 2 ? .25 : sequence <= 4 ? .1 : .05,  // per cast
                    .5)                                                                       // faded per second put away
            .cooldown(4)                                                                      // 0.2 s
            .damageDealt(.5f, 3f, .6f)                                                        // Disordered Scales: avg x2.06
            .damageTaken(.05f, .4f, 2f)                                                       // ...and in your favour: avg 17%
            .killHeal(.5f)                                                                    // half the victim's max health
            .hudIcon("black_emperor/disorder")
            .armorWhile(Uniqueness.Carry.INVENTORY, 16, 12)                                   // anywhere on you: armour, toughness
            .boon(BRIBERY)
            .boon(LOOPHOLE_BOON)
            .boon(new DistortedContractsBoon(12, 20, 20 * 5))
            .boon(new HierarchyBoon(20 * 10))
            .boon(THEIR_ORDER)
            .boon(TAX)
            .boon(ARMOR_LOOPHOLE)
            .boon(KNEEL)
            .boon(REMEMBRANCE)
            .drawback(new TributeDrawback(sequence -> sequence == 0 ? 1 : sequence <= 2 ? .5 : sequence <= 4 ? .25 : .1, 1.5f))
            .drawback(new LoopholesDrawback(LOOPHOLE, new float[]{0, .15f, .25f, .35f}, CORRUPTION, ANARCHY, LEVELS))
            .drawback(new DistortedIntentDrawback(new float[]{.05f, .1f, .15f, .25f}, ANARCHY, LEVELS[ANARCHY],
                    sequence -> sequence == 0 ? 10 : sequence <= 2 ? 7 : 4))
            .drawback(new AvariceDrawback(8, .35, CORRUPTION, LEVELS[CORRUPTION]))
            .drawback(new LawlessDrawback(24, CORRUPTION, LEVELS[CORRUPTION], ANARCHY, LEVELS[ANARCHY], 180))
            .drawback(COURT)
            .drawback(new EntropyDrawback(new float[]{.75f, .6f, .5f, .33f}, new float[]{1, 2, 3, 4}, CORRUPTION,
                    LEVELS[CORRUPTION], new int[]{0, 0, 2, 4}, 6))
            .drawback(new DisorderOfMindDrawback(new int[]{90, 60, 40, 25}, LOOPHOLE, new int[]{0, 90, 60, 40},
                    new int[]{60, 45, 30, 20}))
            .drawback(new LoseYourselfDrawback(ANARCHY, 20, 6, .1f, .3f).levelName(LEVELS[ANARCHY])
                    .cry(" laughs, and decrees a law no one alive could keep."))
            .drawback(new AbolishedDrawback(ANARCHY, LEVELS[ANARCHY], 40, 60, 8))
            .drawback(LAW)
            .drawback(MAUSOLEUM)
            .effects(new Uniqueness.Effects() {
                @Override
                public void cast(ServerLevel level, ServerPlayer player, UniquePower power) {
                    BlackEmperorFx.cast(level, player);
                }

                @Override
                public void levelReached(ServerLevel level, ServerPlayer player, Uniqueness.Level reached) {
                    BlackEmperorFx.levelReached(level, player, reached.rgb());
                }

                @Override
                public void paid(ServerLevel level, ServerPlayer player, int coins) { BlackEmperorFx.tribute(level, player, coins); }

                @Override
                public void couldNotPay(ServerLevel level, ServerPlayer player) { BlackEmperorFx.tributeShort(level, player); }

                @Override
                public void decayed(ServerLevel level, net.minecraft.core.BlockPos pos) { BlackEmperorFx.decay(level, pos); }

                @Override
                public void cheatedDeath(ServerLevel level, ServerPlayer player, net.minecraft.world.entity.LivingEntity attacker) {
                    BlackEmperorFx.loophole(level, player, attacker);
                }

                @Override
                public void refusedTarget(ServerLevel level, ServerPlayer player, net.minecraft.world.entity.Mob mob) {
                    BlackEmperorFx.hierarchy(level, mob);
                }

                @Override
                public void taxed(ServerLevel level, ServerPlayer player, net.minecraft.world.entity.LivingEntity victim, int coins) {
                    BlackEmperorFx.taxed(level, victim, coins);
                }

                @Override
                public void armorLoophole(ServerLevel level, ServerPlayer player, net.minecraft.world.entity.LivingEntity victim) {
                    BlackEmperorFx.armorLoophole(level, victim);
                }
            });

    static {
        UNIQUENESS.tooltip(MeterTooltip.of(UNIQUENESS, "the Prince Of Abolition Pathway"));
    }

    private BlackEmperor() {}

    /** How much longer what this player leaves standing lasts (Their Order): 1 without the crown. */
    public static float theirOrder(Player player) {
        return Uniquenesses.bears(player, UNIQUENESS) ? THEIR_ORDER.lasting() : 1f;
    }

    /** How many times each standing order of this player counts (Their Order): 1 without the crown. */
    public static int orderWeight(Player player) {
        return Uniquenesses.bears(player, UNIQUENESS) ? THEIR_ORDER.weight() : 1;
    }
}
