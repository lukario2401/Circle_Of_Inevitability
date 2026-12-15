package net.lukario.circleofinevitability.item.artifacts;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemptionFx;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemptionLent;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.demands.Demand;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquePower;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.DeathForetoldBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.DestinedEndBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.DestinedFateBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.FateFragmentsBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.FatedStepBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.ForeseenBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.HourStrikesBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.InModeBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.LedgerOfSufferingsBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.PentUpPowerBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.PhaseEffectsBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.PresentStateBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.RedemptionInstinctBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.RedeemAnotherBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.RepetitionBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.ReturnToBeginningBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.TollingBellBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.TwelveHoursBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.WhatWasUndoneBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.WingsBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.ContractWithTheCircleDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.DejaVuDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.DemandsDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.EchoOfPainDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.EnduranceDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.EveryCircleEndsDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.PastReclaimsDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.RelivedWoundBacklash;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.SufferingsOwedDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.TimeStuttersDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.UnclosedCircleDrawback;
import net.lukario.circleofinevitability.item.tooltip.HiddenTooltip;
import net.lukario.circleofinevitability.status.Sufferings;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;

import static net.lukario.circleofinevitability.item.artifacts.demands.Demand.Kind.ATTACK;
import static net.lukario.circleofinevitability.item.artifacts.demands.Demand.Kind.CROUCH;
import static net.lukario.circleofinevitability.item.artifacts.demands.Demand.Kind.JUMP;
import static net.lukario.circleofinevitability.item.artifacts.demands.Demand.Kind.STILL;
import static net.lukario.circleofinevitability.item.artifacts.demands.Demand.Kind.USE;

/**
 * The Unbroken Circle: the Uniqueness of the Angel Of Redemption Pathway, the Circle of Inevitability made iron: a
 * Ring of Fate around the waist, a clock wheel on the back, gorget, pauldrons and a chain of fate. No hand chooses its
 * mode: it TURNS by itself (Uniqueness.turns) through Beginning, Process and End, and then begins again: one circle.
 * Each phase is one of the three states of the Circle of Inevitability (the Eternal Aeon trinity, keys 7 of the
 * Pathway) and lends that state's abilities, cast with the Uniqueness key while worn (sneak + key: pick one):
 *   the past, the Sinner (Seq 2): Return to the Past, Sins Come Due, False Cause
 *   the present, the Sufferer (Seq 3): Reenactment, and the Present State always on
 *   the future, the Angel of Redemption (Seq 1): Fixed Fate, A New Possibility, Through the River, and the
 *     Redemption Instinct always on
 * The wiki (Circle of Inevitability) puts the Sinner in the past and the Sufferer in the present; to swap them, swap
 * SINNER_PHASE and SUFFERER_PHASE. The abilities themselves are the Pathway's own (AngelOfRedemptionLent).
 * Every number lives here; the mechanics are the reusable boons and downsides of item/artifacts/uniqueness.
 * Its look: tools/model_gen/unbroken_circle/circle.py. docs/SEALED_ARTIFACTS.md describes it for players.
 * In survival it drops from an Angel Of Redemption Beyonder mob of Sequence 1 or 0 killed by a player
 * (BeyonderMobRules.UNIQUENESSES, like its sister uniquenesses); its own damage type is in the damage_type tags
 * bypasses_armor/enchantments/shield and no_knockback, so its price is never softened.
 *
 * Each power belongs to exactly one phase and works only there; every price is paid in all three.
 *   Beginning, the past (90 s)  you endure: Resistance II, Regeneration II, blows land at 60%; twelve hours take blows;
 *                     a wound is undone every 12 s; what you endure bursts out every 10 s; a killing blow returns you
 *                     to where the circle began; every 3rd circle begins with a destined fate
 *   Process, the present (90 s)  you dance: Speed II, Haste II, Jump Boost II, kills heal; blows may miss you; every
 *                     3rd blow repeats; every 8th strikes the hour; the wings beat; you may redeem another's wounds
 *   End, the future (60 s)  you are its hand: Strength II, x1.3 damage; the ledger is redeemed; the destined end; a
 *                     bell tolls; foes are foreseen (glow, +15%); each death leaps on; kills give fate fragments
 *   Price, every phase: the dance, healing at 50%, the echo of pain, the circle must close (never take it off), every
 *   circle must end a life, the past takes back good effects at every turn, the contract (no bed), sufferings owed,
 *   deja vu, time stutters.
 *   The Circle's Dance asks steps of you all along.
 *
 * Its powers work only while worn (and its circle only turns while worn); carried in the inventory, every downside
 * still reaches the bearer at 40%.
 *
 * To add a power or a downside: write (or reuse) a UniquenessBoon / UniquenessDrawback and add it below. Every power
 * belongs to one phase: it reads w.corruptionLevel() (the phase index: BEGINNING, PROCESS, END), is a PhaseEffectsBoon,
 * or is wrapped in an InModeBoon; add it to phaseOf for the tooltip. Downsides apply in every phase. A new phase is one more .mode(...) plus its seconds in .turns(...).
 * A new dance step is one line in DANCE.
 */
public final class UnbrokenCircle {
    public static final String ID = "unbroken_circle_uniqueness";
    public static final int BEGINNING = 0, PROCESS = 1, END = 2;
    static final int BEGINNING_RGB = 0xF2E2A8, PROCESS_RGB = 0xA9CBEF, END_RGB = 0xE0707E;
    /** Seconds each phase lasts, worn: Beginning, Process, End. */
    static final int[] PHASE_SECONDS = {90, 90, 60};
    /** Which phase lends which state's abilities: the past, the present, the future (see the javadoc). */
    public static final int SINNER_PHASE = BEGINNING, SUFFERER_PHASE = PROCESS, ANGEL_PHASE = END;
    /** Reenactment gives back this share of the suffering picked (the Pathway's Sufferer: 1). */
    static final float REENACT_STRENGTH = 1f;

    // ---- the abilities each state lends (UniquePower: id, name, icon, Sequence, own cooldown ticks, words, what it does)
    public static final UniquePower RETURN_TO_THE_PAST = UniquePower.choosing("unbroken_circle/return_to_the_past", "Return to the Past",
            AngelOfRedemptionFx.icon("return_to_the_past"), 2, 20 * 30,
            "Sinner: pick a moment 5, 10, 20 or 30 s ago; you stand where you stood then, with the body you had.",
            (player, level, done) -> AngelOfRedemptionLent.returnToThePast(player, level, done));
    public static final UniquePower SINS_COME_DUE = UniquePower.of("unbroken_circle/sins_come_due", "Sins Come Due",
            AngelOfRedemptionFx.icon("sins_come_due"), 2, 20 * 20,
            "Sinner: the one you look at pays at once for the harm it has done (its past sins become its present).",
            AngelOfRedemptionLent::sinsComeDue);
    public static final UniquePower FALSE_CAUSE = UniquePower.choosing("unbroken_circle/false_cause", "False Cause",
            AngelOfRedemptionFx.icon("false_cause"), 2, 20 * 8,
            "Sinner: plant a false cause in the one you look at; its outcome happens, then the River washes the cause away.",
            (player, level, done) -> AngelOfRedemptionLent.falseCause(player, level, done));
    public static final UniquePower REENACTMENT = UniquePower.choosing("unbroken_circle/reenactment", "Reenactment",
            AngelOfRedemptionFx.icon("reenactment"), 3, 20 * 10,
            "Sufferer: pick a great hurt you lived through (worn, the Circle writes them down); the one you look at suffers it in full.",
            (player, level, done) -> AngelOfRedemptionLent.reenactment(player, level, REENACT_STRENGTH, done));
    public static final UniquePower FIXED_FATE = UniquePower.choosing("unbroken_circle/fixed_fate", "Fixed Fate",
            AngelOfRedemptionFx.icon("fixed_fate"), 1, 20 * 45,
            "Angel of Redemption: pick a current of fate and up to three around you; it is fixed for them. An angel or a boss lashes back.",
            (player, level, done) -> AngelOfRedemptionLent.fixedFate(player, level, done));
    public static final UniquePower A_NEW_POSSIBILITY = UniquePower.of("unbroken_circle/a_new_possibility", "A New Possibility",
            AngelOfRedemptionFx.icon("a_new_possibility"), 1, 20 * 40,
            "Angel of Redemption: a new tributary of fate: the catastrophe nearest you is slowed and turned aside.",
            AngelOfRedemptionLent::aNewPossibility);
    public static final UniquePower THROUGH_THE_RIVER = UniquePower.choosing("unbroken_circle/through_the_river", "Through the River",
            AngelOfRedemptionFx.icon("through_the_river"), 1, 0,
            "Angel of Redemption: dive into the River of Fate and come out in holy light, the past shed: unharmed, or elsewhere.",
            (player, level, done) -> AngelOfRedemptionLent.throughTheRiver(player, level, done));

    public static final LedgerOfSufferingsBoon LEDGER = new LedgerOfSufferingsBoon(END, .8f, 1.5f, 48);

    public static final DemandsDrawback DANCE = new DemandsDrawback("The Circle's Dance",
            new int[]{60, 45, 30}, new int[]{120, 90, 60},                                  // seconds between steps, by phase
            new RelivedWoundBacklash(1, .5f, 8))                                            // relive the last wound, 1 heart at least
            .voice("The Circle hums a tune, and your body knows the step:")
            .demand(Demand.order(JUMP, 4, 8, "Leap. Four times, in time."))
            .demand(Demand.order(CROUCH, 3, 6, "Bow three times."))
            .demand(Demand.order(STILL, 3, 10, "Hold the pose. Three seconds."))
            .demand(Demand.order(USE, 2, 8, "Raise your hand twice."))
            .demand(Demand.ban(JUMP, 20, "A slow step now. No leaps."))
            .demand(Demand.ban(STILL, 15, "The dance never stops. Keep moving."))
            .demand(Demand.ban(ATTACK, 15, "This step is mercy. Strike nothing."))
            .from(PROCESS,
                    Demand.order(ATTACK, 3, 10, "Strike three times, to the beat."),
                    Demand.ban(CROUCH, 20, "Stand tall. Do not bow."))
            .from(END,
                    Demand.order(JUMP, 7, 8, "The last movement: seven leaps."),
                    Demand.order(STILL, 6, 12, "The music stops. So do you. Six seconds."),
                    Demand.ban(USE, 30, "Your hands are still. Touch nothing."));

    public static final Uniqueness UNIQUENESS = Uniqueness.create(ID, "The Unbroken Circle")
            .worn(EquipmentSlot.CHEST)
            .armor(20, 16, .4f)                                                             // insane, like every worn uniqueness
            .glides()                                                                       // the wings: an elytra that never wears
            .onlyWhenWorn(.4f)                                                              // the inventory: 40% of every downside
            .mode("Beginning", BEGINNING_RGB)
            .mode("Process", PROCESS_RGB)
            .mode("End", END_RGB)
            .turns(PHASE_SECONDS)
            .cooldown(0)
            // ---- the abilities: each answers the Uniqueness key only in its state's phase
            .power(RETURN_TO_THE_PAST, SINNER_PHASE)
            .power(SINS_COME_DUE, SINNER_PHASE)
            .power(FALSE_CAUSE, SINNER_PHASE)
            .power(REENACTMENT, SUFFERER_PHASE)
            .power(FIXED_FATE, ANGEL_PHASE)
            .power(A_NEW_POSSIBILITY, ANGEL_PHASE)
            .power(THROUGH_THE_RIVER, ANGEL_PHASE)
            .boon(new InModeBoon(SUFFERER_PHASE, new PresentStateBoon()))
            .boon(new InModeBoon(ANGEL_PHASE, new RedemptionInstinctBoon()))
            // Each power belongs to one phase and works only there (past = Beginning, present = Process, future = End);
            // every price is paid in all three. Order matters for the hits: Destined Fate first (a hit it stops is never
            // written in the ledger nor pent up), then what turns a blow aside, then the ledger, which writes what landed.
            // ---- the past: the Beginning. You endure, and what was done to you is undone.
            .boon(new InModeBoon(BEGINNING, new DestinedFateBoon(3, 8, 90, 5)))               // every nth circle, absorption hearts, its s, untouchable s
            .boon(new TwelveHoursBoon(BEGINNING, 12, 4, .5f, 1.1))                            // hours, s to regain one, share that lands, knockback
            .boon(new FatedStepBoon(PROCESS, .35f, 40))                                       // (the present) chance a blow misses, cooldown ticks
            .boon(new PhaseEffectsBoon("What Was Endures", BEGINNING,
                    "in the Beginning you endure: Resistance II, Regeneration II, and every blow lands at 60%.")
                    .effect(MobEffects.RESISTANCE, 1).effect(MobEffects.REGENERATION, 1).taken(.6f))
            .boon(LEDGER)
            .boon(new InModeBoon(BEGINNING, new ReturnToBeginningBoon(BEGINNING, .5f)))
            .boon(new WhatWasUndoneBoon(BEGINNING, 12, 4))                                    // every s, back s
            .boon(new PentUpPowerBoon(BEGINNING, 10, 2f, 40, 8))                              // store in, burst every s, x released, max stored hp, radius
            // ---- the present: the Process. You dance: blows miss you, yours repeat, every 8th strikes the hour.
            .boon(new PhaseEffectsBoon("The Dance Goes On", PROCESS,
                    "in the Process you dance: Speed II, Haste II, Jump Boost II, and each kill gives back a tenth of its health.")
                    .effect(MobEffects.SPEED, 1).effect(MobEffects.HASTE, 1).effect(MobEffects.JUMP_BOOST, 1).killHeal(.1f))
            .boon(new RepetitionBoon(PROCESS, 3, .8f, 10))
            .boon(new HourStrikesBoon(PROCESS, 8, 1f, 4))                                     // every nth blow by hand, share again, radius
            .boon(new InModeBoon(PROCESS, new WingsBoon("Wings of Redemption", 3, .9)))
            .boon(new InModeBoon(PROCESS, new RedeemAnotherBoon(LEDGER, 30, 10, .5f)))        // cooldown s, max hearts taken, share felt
            // ---- the future: the End. You are its hand: the ledger is redeemed, the bell tolls, deaths are foretold.
            .boon(new PhaseEffectsBoon("The Ending Comes", END, "in the End you are its hand: Strength II, and your blows land 30% harder.")
                    .effect(MobEffects.STRENGTH, 1).dealt(1.3f))
            .boon(new DestinedEndBoon(END, .3f))
            .boon(new TollingBellBoon(END, 4, 6f, 7, 60))                                     // every s, damage, radius, slow+glow ticks
            .boon(new ForeseenBoon(END, 16, .15f))                                            // radius, extra damage on the marked
            .boon(new DeathForetoldBoon(END, 8, .35f, 12f, 3))                                // radius, share of max hp, cap for players and bosses, hops
            .boon(new FateFragmentsBoon(END, END, 9, 10, .1f, 2))                             // gather, spend, max, min victim hp, +dmg each, luck each
            // ---- the price, in every phase
            .drawback(DANCE)
            .drawback(new EnduranceDrawback(.5f))                                             // every healing at 50%
            .drawback(new EchoOfPainDrawback(-1, 40, .5f, 4))                                 // every s, share, max hearts
            .drawback(new UnclosedCircleDrawback(-1, 4))                                      // taken off at any time: hearts of damage
            .drawback(new EveryCircleEndsDrawback(2, 8))
            .drawback(new PastReclaimsDrawback(-1, 1))                                        // good effects at every turn, 1 level per circle
            .drawback(new ContractWithTheCircleDrawback(BEGINNING, 15))                       // a bed only in the first 15 s of a circle
            .drawback(new SufferingsOwedDrawback(20, .5f, 10))                                // due after s, share of the ledger, max hearts
            .drawback(new DejaVuDrawback(-1, .25f))                                           // chance each meal or drink happens twice
            .drawback(new TimeStuttersDrawback(-1, 30, 50, 3, 12))                            // every 30-50 s, back 3 s, at most 12 blocks
            .effects(new Uniqueness.Effects() {
                @Override
                public void levelReached(ServerLevel level, ServerPlayer player, Uniqueness.Level reached) {
                    int phase = (int) reached.from();
                    SoundEvent sound = switch (phase) {
                        case BEGINNING -> SoundEvents.BEACON_ACTIVATE;
                        case PROCESS -> SoundEvents.AMETHYST_BLOCK_RESONATE;
                        default -> SoundEvents.BELL_BLOCK;
                    };
                    Spells.sound(level, player.position(), sound, .7f, phase == END ? .5f : 1.2f);
                    for (int i = 0; i < 36; i++) {                                         // a ring of light around them
                        double a = Math.PI * 2 * i / 36;
                        level.sendParticles(phase == END ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.END_ROD,
                                player.getX() + Math.cos(a) * 1.6, player.getY() + .2, player.getZ() + Math.sin(a) * 1.6, 1, 0, .02, 0, 0);
                    }
                    // The phase is announced on screen, with what it gives.
                    player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(6, 40, 14));
                    player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(
                            Component.literal(reached.name()).withStyle(s -> s.withColor(reached.rgb()))));
                    player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(
                            Component.literal(switch (phase) {
                                case BEGINNING -> "The past" + state(BEGINNING) + ": endure. Twelve hours guard you, and wounds are undone.";
                                case PROCESS -> "The present" + state(PROCESS) + ": dance. Blows miss you, and yours repeat.";
                                default -> "The future" + state(END) + ": the bell tolls, and their deaths are foretold.";
                            }).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)));
                    net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemptionFx.floor(level,
                            net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemptionFx.GREAT_CYCLE,
                            player.position(), 3.5, 0xFF000000 | reached.rgb(), 40, 3f, null);
                    player.sendSystemMessage(Component.literal(switch (phase) {
                        case BEGINNING -> "The Circle begins again. Endure.";
                        case PROCESS -> "The Circle turns. The dance goes on.";
                        default -> "The Circle comes to its End. Your sufferings are counted.";
                    }).withStyle(s -> s.withColor(reached.rgb()).withItalic(true)));
                }
            });

    static {
        UNIQUENESS.tooltip(tooltip());
        // Worn, the Circle keeps what Reenactment and Return to the Past need: the great hurts and the last minute.
        Sufferings.recordFor(UnbrokenCircle::wears);
        AngelOfRedemptionLent.rememberFor(UnbrokenCircle::wears);
    }

    /** True while this player wears the Circle. */
    static boolean wears(net.minecraft.world.entity.player.Player player) {
        return player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem item
                && item.uniqueness() == UNIQUENESS;
    }

    /** ", the Sinner" for the phase that lends the Sinner's abilities, and so on. */
    private static String state(int phase) {
        if (phase == SINNER_PHASE) return ", the Sinner";
        if (phase == SUFFERER_PHASE) return ", the Sufferer";
        if (phase == ANGEL_PHASE) return ", the Angel of Redemption";
        return "";
    }

    private UnbrokenCircle() {}

    private static String phaseName(int phase) {
        return UNIQUENESS.level(phase).name();
    }

    /** The tooltip: lore and phase always, the powers behind Shift, the price behind Alt (scrambled until met), details behind Ctrl. */
    private static HiddenTooltip tooltip() {
        return HiddenTooltip.create()
                .line(Component.translatable("tooltip.circle_of_inevitability." + ID + ".power").withStyle(ChatFormatting.GRAY))
                .line(Component.literal("Tier VI · Uniqueness · the Angel Of Redemption Pathway").withStyle(ChatFormatting.GOLD))
                .line(stack -> Component.literal("Phase: ").withStyle(ChatFormatting.GRAY)
                        .append(UNIQUENESS.level(UNIQUENESS.mode(stack)).label())
                        .append(Component.literal(" (it turns by itself, worn: " + PHASE_SECONDS[0] + " s, " + PHASE_SECONDS[1] + " s, "
                                + PHASE_SECONDS[2] + " s)").withStyle(ChatFormatting.DARK_GRAY)))
                .section(HiddenTooltip.Key.SHIFT, "its powers", s -> {
                    for (UniquePower power : UNIQUENESS.powers()) {
                        int phase = UNIQUENESS.powerMode(power);
                        s.line(Component.literal("» [" + phaseName(phase) + "] " + power.name() + ": " + power.description()
                                + (power.ownCooldown() > 0 ? " (" + power.ownCooldown() / 20 + " s)" : ""))
                                .withStyle(ChatFormatting.AQUA));
                    }
                    for (UniquenessBoon boon : UNIQUENESS.boons()) {
                        int phase = phaseOf(boon);
                        Component line = Component.literal((phase < 0 ? "+ " : "+ [" + phaseName(phase) + "] ") + UnlitRoad.brief(boon.describe()))
                                .withStyle(phase < 0 ? ChatFormatting.GOLD : ChatFormatting.YELLOW);
                        s.line(line);
                    }
                })
                .section(HiddenTooltip.Key.ALT, "its price", s -> {
                    s.line(Component.literal("Unknown lines show themselves once you have paid them.").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
                    for (UniquenessDrawback drawback : UNIQUENESS.drawbacks())
                        s.secret(drawback.getClass().getSimpleName(),
                                Component.literal("• " + UnlitRoad.brief(drawback.describe())).withStyle(ChatFormatting.DARK_RED));
                })
                .section(HiddenTooltip.Key.CTRL, "the details", s -> s
                        .line(Component.literal("Its powers sleep unless it is worn, and so does its circle. In your inventory it still takes its price, at 40%.").withStyle(ChatFormatting.GRAY))
                        .line(Component.literal("Beginning " + PHASE_SECONDS[0] + " s, Process " + PHASE_SECONDS[1] + " s, End " + PHASE_SECONDS[2]
                                + " s; then it begins again. The counter by the hotbar shows the phase and the seconds left.").withStyle(ChatFormatting.GRAY))
                        .line(Component.literal("Beginning is the past, Process the present, End the future. Each power works only in its own phase; every price is paid in all three. It glides like an elytra in every phase.").withStyle(ChatFormatting.GRAY))
                        .line(Component.literal("Worn, the Uniqueness key casts the ability picked for the phase it is in; sneak + key picks one. Each phase keeps its own pick, and an ability of another phase never answers.").withStyle(ChatFormatting.GRAY))
                        .line(Component.literal(phaseName(SINNER_PHASE) + " lends the Sinner (Sequence 2), " + phaseName(SUFFERER_PHASE)
                                + " the Sufferer (Sequence 3), " + phaseName(ANGEL_PHASE) + " the Angel of Redemption (Sequence 1).").withStyle(ChatFormatting.GRAY))
                        .line(Component.literal("Commands: /uniqueness mode 0|1|2 (the phase).").withStyle(ChatFormatting.DARK_GRAY))
                        .line(Component.literal("The tooltip shows each power and price in short; docs/SEALED_ARTIFACTS.md has them whole.").withStyle(ChatFormatting.DARK_GRAY)))
                .line(Component.translatable("tooltip.circle_of_inevitability." + ID + ".containment").withStyle(ChatFormatting.DARK_GRAY));
    }

    /** The phase a boon belongs to (-1: every phase, which no power of the Circle is), for the tooltip. */
    private static int phaseOf(UniquenessBoon boon) {
        if (boon instanceof InModeBoon wrapped) return wrapped.mode();
        if (boon instanceof PhaseEffectsBoon effects) return effects.mode();
        if (boon instanceof RepetitionBoon) return PROCESS;
        if (boon instanceof DestinedEndBoon) return END;
        if (boon instanceof LedgerOfSufferingsBoon ledger) return ledger.redeemMode();
        if (boon instanceof FateFragmentsBoon fragments) return fragments.gatherMode();
        if (boon instanceof PentUpPowerBoon pentUp) return pentUp.storeMode();
        if (boon instanceof TwelveHoursBoon hours) return hours.mode();
        if (boon instanceof FatedStepBoon step) return step.mode();
        if (boon instanceof TollingBellBoon bell) return bell.mode();
        if (boon instanceof HourStrikesBoon hour) return hour.mode();
        if (boon instanceof WhatWasUndoneBoon undone) return undone.mode();
        if (boon instanceof ForeseenBoon foreseen) return foreseen.mode();
        if (boon instanceof DeathForetoldBoon foretold) return foretold.mode();
        return -1;
    }
}
