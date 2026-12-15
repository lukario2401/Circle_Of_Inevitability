package net.lukario.circleofinevitability.item.artifacts;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hand_of_order.HandOfOrder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hand_of_order.HandOfOrderFx;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquePower;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.ChargedBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.JurisdictionBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.OverruledBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.ScalesTipBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.SentenceCarriedOutBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.ContemptOfCourtDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.DocketDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.DueProcessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.FinalVerdictDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.LoseYourselfDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.NothingHiddenDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.ScalesMustBalanceDrawback;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * The Justiciar: the Uniqueness of the Hand Of Order Pathway, a brass longsword whose crossguard is a pair of scales.
 * Every number lives here; the mechanics are the reusable Uniqueness framework (item/artifacts/uniqueness), the court
 * it keeps (JusticiarCourt) and its own powers (JusticiarPowers). docs/SEALED_ARTIFACTS.md describes it for players.
 *
 * Held or carried, it lends every Hand Of Order ability, cast every 0.2 s for no spirituality. Held in either hand it
 * gives armour 28 and toughness 20. You take 85% less damage, deal x1.75, and each kill heals you by 40% of the
 * victim's maximum health. Its own powers: Summons (Sequence 5), Balance the Scales (Sequence 2), Final Judgment
 * (Sequence 0). Its boons: Charged (whoever hurts you glows and takes x1.5 from you), The Scales Tip (bigger foes take
 * more), Sentence Carried Out (a Charged foe left under 20% is executed), Overruled and Jurisdiction (from Verdict).
 *
 * Its meter is Law: 1 point every 8 s carried (and a little per cast):
 *  Statute   0+   Sequence 3-9 abilities. Due process (no striking the innocent), contempt of court (kill an innocent,
 *                 the gavel falls on you).
 *  Verdict  25+   + you glow and cannot turn invisible; the scales must balance (you pay back some of the harm you deal).
 *  Sentence 50+   Sequence 1-2. The docket names a Convict now and then: kill it in time or the court turns on you.
 *  Absolute 75+   Sequence 0. Bound for good. You lose yourself now and then. At 100: the final verdict in 3 minutes.
 * Put away before Absolute, the law fades 0.5 a second.
 */
public final class Justiciar {
    public static final String ID = "justiciar_uniqueness";
    public static final int STATUTE = 0, VERDICT = 1, SENTENCE = 2, ABSOLUTE = 3;
    static final String[] LEVELS = {"Statute", "Verdict", "Sentence", "Absolute"};

    public static final ChargedBoon CHARGED = new ChargedBoon(20 * 30, 1.5f);
    public static final SentenceCarriedOutBoon SENTENCE_CARRIED_OUT = new SentenceCarriedOutBoon(.2f, 1.5f, 20 * 10);
    public static final OverruledBoon OVERRULED = new OverruledBoon(VERDICT, LEVELS[VERDICT], .2f, 20 * 20, 40);
    public static final JurisdictionBoon JURISDICTION = new JurisdictionBoon(VERDICT, LEVELS[VERDICT], 24);
    public static final DueProcessDrawback DUE_PROCESS = new DueProcessDrawback();
    public static final ContemptOfCourtDrawback CONTEMPT = new ContemptOfCourtDrawback(new float[]{4, 8, 12, 20}, 20 * 60 * 5, 20 * 20);
    public static final NothingHiddenDrawback NOTHING_HIDDEN = new NothingHiddenDrawback(VERDICT, LEVELS[VERDICT]);
    public static final ScalesMustBalanceDrawback SCALES = new ScalesMustBalanceDrawback(VERDICT, LEVELS[VERDICT],
            new int[]{60, 60, 45, 30},                     // seconds between reckonings, by level
            new float[]{0, .04f, .06f, .08f},               // share of the damage you dealt that you pay back
            .4f);                                           // never more than 40% of your health at once
    public static final DocketDrawback DOCKET = new DocketDrawback(SENTENCE, LEVELS[SENTENCE],
            new int[]{120, 120, 120, 90},                  // seconds between Convicts, by level
            60,                                             // seconds to carry out the sentence
            new float[]{10, 10, 10, 14},                    // damage if you fail
            3, 2,                                           // Law added on failure, taken away on success
            24);                                            // blocks around you a Convict is named in
    public static final FinalVerdictDrawback FINAL_VERDICT = new FinalVerdictDrawback(180, 10);

    public static final Uniqueness UNIQUENESS = Uniqueness.create(ID, "The Justiciar")
            .pathway(HandOfOrder.PATHWAY, 3, 4, 5, 7)                                       // keys 3, 4, 5, 7 are wheels
            .power(JusticiarPowers.SUMMONS)                                                  // its own three, beyond the pathway
            .power(JusticiarPowers.BALANCE)
            .power(JusticiarPowers.FINAL_JUDGMENT)
            .meter("Law")
            .level(LEVELS[STATUTE], 0, 0xC9A24B)
            .level(LEVELS[VERDICT], 25, 0xF0D68C)
            .level(LEVELS[SENTENCE], 50, 0xE07050)
            .level(LEVELS[ABSOLUTE], 75, 0xFFF3D0)
            .gate(sequence -> sequence == 0 ? ABSOLUTE : sequence <= 2 ? SENTENCE : STATUTE)
            .noReturnFrom(ABSOLUTE)
            .corruption(1 / 8.0,                                                              // per second carried
                    sequence -> sequence == 0 ? .5 : sequence <= 2 ? .25 : sequence <= 4 ? .1 : .05,  // per cast
                    .5)                                                                       // faded per second put away
            .cooldown(4)                                                                      // 0.2 s
            .damageTaken(.15f)                                                                // 85% less
            .damageDealt(1.75f)
            .killHeal(.4f)                                                                    // 40% of the victim's max health
            .weapon(15, -2.6f, 1f)                                                            // a longsword: reach +1
            .armorWhile(Uniqueness.Carry.HANDS, 28, 20)                                       // held in either hand: armour, toughness
            .hudIcon("justiciar/law")
            .boon(CHARGED)
            .boon(new ScalesTipBoon(.25f, 2.5f))
            .boon(OVERRULED)
            .boon(JURISDICTION)
            .boon(SENTENCE_CARRIED_OUT)                                                        // last: it sees the blow whole
            .drawback(DUE_PROCESS)
            .drawback(CONTEMPT)
            .drawback(NOTHING_HIDDEN)
            .drawback(SCALES)
            .drawback(DOCKET)
            .drawback(new LoseYourselfDrawback(ABSOLUTE, 20, 6, .1f, .3f).levelName(LEVELS[ABSOLUTE])
                    .cry(" pronounces a sentence on someone who is not there."))
            .drawback(FINAL_VERDICT)
            .effects(new Uniqueness.Effects() {
                @Override
                public void cast(ServerLevel level, ServerPlayer player, UniquePower power) {
                    Vec3 tip = player.getEyePosition().add(player.getLookAngle().scale(1.6)).add(0, .2, 0);
                    level.sendParticles(new DustParticleOptions(0xF0D68C, 1f), tip.x, tip.y, tip.z, 6, .12, .12, .12, 0);
                    level.sendParticles(ParticleTypes.ENCHANTED_HIT, tip.x, tip.y, tip.z, 3, .08, .08, .08, .05);
                }

                @Override
                public void levelReached(ServerLevel level, ServerPlayer player, Uniqueness.Level reached) {
                    HandOfOrderFx.brassPillar(level, player, 40, "justiciar_level");
                    HandOfOrderFx.speak(level, player, HandOfOrderFx.Word.ORDER);
                }
            });

    static {
        UNIQUENESS.tooltip(MeterTooltip.of(UNIQUENESS, "the Hand Of Order Pathway"));
    }

    private Justiciar() {}
}
