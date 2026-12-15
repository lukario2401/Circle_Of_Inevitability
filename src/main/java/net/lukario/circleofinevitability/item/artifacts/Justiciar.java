package net.lukario.circleofinevitability.item.artifacts;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hand_of_order.HandOfOrder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hand_of_order.HandOfOrderFx;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquePower;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.BrassBookLawsBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.ChargedBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.JurisdictionBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.MostPreciousItemBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.OverruledBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.ScalesTipBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.SentenceCarriedOutBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.ConditionMustNotChangeDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.ContemptOfCourtDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.DocketDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.DueProcessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.FinalVerdictDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.LawBindsItsMakerDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.LoseYourselfDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.NoLoopholesDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.NothingHiddenDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.ScalesMustBalanceDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.WritesItselfDrawback;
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
 *
 * It has two forms (Uniqueness.form; the first row of its ability list changes it, 3 s apart). The Law meter, its
 * levels, the lent abilities and the seven downsides above hold in both:
 *  Sword of Judgment  the longsword above: its three powers and five boons.
 *  Brass Book         after the Trunsoest Brass Book of the novel: no blade (no attack damage), but a book of laws
 *                     (JusticiarLaws). Its powers: Write a Law, Death by Hanging, All the Following Rules Are
 *                     Ineffective. Its boons: laws in mercury, the most precious item. Its own prices: the law binds its
 *                     maker, it writes itself, no loopholes, its condition must not change.
 */
public final class Justiciar {
    public static final String ID = "justiciar_uniqueness";
    public static final int STATUTE = 0, VERDICT = 1, SENTENCE = 2, ABSOLUTE = 3;
    static final String[] LEVELS = {"Statute", "Verdict", "Sentence", "Absolute"};
    public static final int SWORD = 0, BOOK = 1;

    // ---------- the Brass Book (JusticiarLaws), per Law level where there are four values
    public static final int[] LAW_RADIUS = {24, 32, 40, 48};          // blocks round the bearer the laws reach
    public static final int[] LAWS_AT_ONCE = {1, 2, 3, 5};            // laws the book holds at once
    public static final int LAW_TAKES_EFFECT = 40;                    // ticks from writing to binding
    public static final double APPROACH_DISTANCE = 4;                 // None May Approach: this close is too close
    public static final int FLIGHT_SECONDS = 2;                       // None May Take to the Air: seconds aloft
    public static final int BREACH_GAP = 40;                          // ticks: one breach of one law per offender at most this often
    public static final int BREACH_MEMORY = 20 * 60;                  // ticks a law remembers a breaker
    public static final int BREACH_CHARGE = 20 * 30;                  // a breaker stands Charged this long
    public static final float LASH = 4f;                              // breach 1: one lash (nothing softens it)
    public static final int FLOGGING_LASHES = 3;                      // breach 2: this many lashes
    public static final int HANGING_TICKS = 60;                       // breach 3: hanged this long
    public static final float HANGING_DAMAGE = 2f;                    //   strangled this much every half second
    public static final float DEATH_SENTENCE_ON_THE_GREAT = 40f;      // breach 4+: a boss or a player takes this (others die)
    public static final float DEATH_SENTENCE_ON_YOU = 30f;            //   the bearer, judged by their own law, takes this
    public static final int HANGING_POWER_TICKS = 100;                // Death by Hanging: hoisted this long
    public static final float HANGING_POWER_DAMAGE = 3f;              //   strangled this much every half second
    public static final float HANGING_EXECUTES_UNDER = .3f;           //   and dies under this share of its health
    public static final int LOOPHOLE_TICKS = 20 * 60;                 // No Loopholes: struck out sooner than this after writing
    public static final int[] WRITES_ITSELF_SECONDS = {150, 120, 90, 60};
    public static final float CLOSED_WITH_LAWS = 4f;                  // Its Condition Must Not Change: per law still written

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
    public static final BrassBookLawsBoon LAWS = new BrassBookLawsBoon(BOOK, LAW_RADIUS, LAWS_AT_ONCE);
    public static final MostPreciousItemBoon MOST_PRECIOUS = new MostPreciousItemBoon();
    public static final LawBindsItsMakerDrawback BINDS_ITS_MAKER = new LawBindsItsMakerDrawback(DEATH_SENTENCE_ON_YOU);
    public static final WritesItselfDrawback WRITES_ITSELF = new WritesItselfDrawback(WRITES_ITSELF_SECONDS);
    public static final NoLoopholesDrawback NO_LOOPHOLES = new NoLoopholesDrawback(LOOPHOLE_TICKS / 20);
    public static final ConditionMustNotChangeDrawback CONDITION = new ConditionMustNotChangeDrawback(CLOSED_WITH_LAWS);

    public static final Uniqueness UNIQUENESS = Uniqueness.create(ID, "The Justiciar")
            .pathway(HandOfOrder.PATHWAY, 3, 4, 5, 7)                                       // keys 3, 4, 5, 7 are wheels (both forms)
            .form("Sword of Judgment", 0xF0D68C, true,
                    "Draw the sword again: Summons, Balance the Scales, Final Judgment, and the blade's might.")
            .form("Brass Book", 0xC9A24B, false,
                    "Open it into a book of brass pages: write laws round you and punish whoever breaks them. No blade.")
            .power(SWORD, JusticiarPowers.SUMMONS)                                           // the sword's own three
            .power(SWORD, JusticiarPowers.BALANCE)
            .power(SWORD, JusticiarPowers.FINAL_JUDGMENT)
            .power(BOOK, JusticiarPowers.WRITE_A_LAW)                                        // the book's own three
            .power(BOOK, JusticiarPowers.DEATH_BY_HANGING)
            .power(BOOK, JusticiarPowers.RULES_INEFFECTIVE)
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
            .boon(SWORD, CHARGED)
            .boon(SWORD, new ScalesTipBoon(.25f, 2.5f))
            .boon(SWORD, OVERRULED)
            .boon(SWORD, JURISDICTION)
            .boon(SWORD, SENTENCE_CARRIED_OUT)                                                 // last: it sees the blow whole
            .boon(BOOK, LAWS)
            .boon(BOOK, MOST_PRECIOUS)
            .drawback(DUE_PROCESS)
            .drawback(CONTEMPT)
            .drawback(NOTHING_HIDDEN)
            .drawback(SCALES)
            .drawback(DOCKET)
            .drawback(new LoseYourselfDrawback(ABSOLUTE, 20, 6, .1f, .3f).levelName(LEVELS[ABSOLUTE])
                    .cry(" pronounces a sentence on someone who is not there."))
            .drawback(FINAL_VERDICT)
            .drawback(BOOK, BINDS_ITS_MAKER)
            .drawback(BOOK, WRITES_ITSELF)
            .drawback(BOOK, NO_LOOPHOLES)
            .drawback(BOOK, CONDITION)
            .effects(new Uniqueness.Effects() {
                @Override
                public void cast(ServerLevel level, ServerPlayer player, UniquePower power) {
                    Vec3 tip = player.getEyePosition().add(player.getLookAngle().scale(1.6)).add(0, .2, 0);
                    level.sendParticles(new DustParticleOptions(0xF0D68C, 1f), tip.x, tip.y, tip.z, 6, .12, .12, .12, 0);
                    level.sendParticles(ParticleTypes.ENCHANTED_HIT, tip.x, tip.y, tip.z, 3, .08, .08, .08, .05);
                }

                @Override
                public void formChanged(ServerLevel level, ServerPlayer player, Uniqueness.Form form) {
                    HandOfOrderFx.brassPillar(level, player, 30, "justiciar_form");
                    HandOfOrderFx.speak(level, player, form.weapon() ? HandOfOrderFx.Word.JUDGMENT : HandOfOrderFx.Word.ORDER);
                    net.lukario.circleofinevitability.combat.Spells.sound(level, player.position(),
                            net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN, 1.2f, form.weapon() ? 1.2f : .8f);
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
