package net.lukario.circleofinevitability.item.artifacts;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.demands.Demand;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.DestinedEndBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.DestinedFateBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.FateFragmentsBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.FatedStepBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.HourStrikesBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.LedgerOfSufferingsBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.PentUpPowerBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.PhaseEffectsBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.RedeemAnotherBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.RepetitionBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.ReturnToBeginningBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.TollingBellBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.TwelveHoursBoon;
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
 * Ring of Fate around the waist, a clock wheel on the back, gorget, pauldrons and a chain of fate. Like The Unlit Road it lends no abilities and casts nothing, but no hand chooses its mode: it
 * TURNS by itself (Uniqueness.turns) through Beginning, Process and End, and then begins again: one circle.
 * Every number lives here; the mechanics are the reusable boons and downsides of item/artifacts/uniqueness.
 * Its look: tools/model_gen/unbroken_circle/circle.py. docs/SEALED_ARTIFACTS.md describes it for players.
 * In survival it drops from an Angel Of Redemption Beyonder mob of Sequence 1 or 0 killed by a player
 * (BeyonderMobRules.UNIQUENESSES, like its sister uniquenesses); its own damage type is in the damage_type tags
 * bypasses_armor/enchantments/shield and no_knockback, so its price is never softened.
 *
 *   Beginning (90 s)  you endure (Resistance, Regeneration, twelve hours that take blows) and what you endure is pent up; you are marked for the
 *                     Return; the past takes back your gains; a bed takes you only in its first seconds
 *   Process   (90 s)  you dance (Speed, Haste, Jump Boost), blows may miss you, every 3rd blow repeats, kills leave fate
 *                     fragments; your last wound echoes; what you eat may happen twice (deja vu); time stutters back
 *   Always            every 12th blow strikes the hour
 *   End       (60 s)  the ledger is redeemed, the pent-up power bursts out, the fragments are spent; the destined
 *                     end; a bell tolls for your foes; it must not be taken off
 *   Every circle must end a life, or it ends a part of you; every 3rd closes with a destined fate. You may take the
 *   wounds of others into your ledger; take it off with the ledger unredeemed and the sufferings are owed.
 *   The Circle's Dance asks steps of you all along.
 *
 * Its powers work only while worn (and its circle only turns while worn); carried in the inventory, every downside
 * still reaches the bearer at 40%.
 *
 * To add a power or a downside: write (or reuse) a UniquenessBoon / UniquenessDrawback and add it below. A power for
 * one phase reads w.corruptionLevel() (the phase index: BEGINNING, PROCESS, END) or is a PhaseEffectsBoon; a downside
 * for one phase overrides appliesAt(phase). A new phase is one more .mode(...) plus its seconds in .turns(...).
 * A new dance step is one line in DANCE.
 */
public final class UnbrokenCircle {
    public static final String ID = "unbroken_circle_uniqueness";
    public static final int BEGINNING = 0, PROCESS = 1, END = 2;
    static final int BEGINNING_RGB = 0xF2E2A8, PROCESS_RGB = 0xA9CBEF, END_RGB = 0xE0707E;
    /** Seconds each phase lasts, worn: Beginning, Process, End. */
    static final int[] PHASE_SECONDS = {90, 90, 60};

    public static final LedgerOfSufferingsBoon LEDGER = new LedgerOfSufferingsBoon(END, .6f, 1f, 48);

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
            .damageTaken(.8f)
            .damageDealt(1.2f)
            .killHeal(.05f)
            // ---- every phase (Destined Fate first: a hit it stops is never written in the ledger nor pent up)
            .boon(new DestinedFateBoon(3, 8, 120, 5))                                         // every nth circle, absorption hearts, its s, untouchable s
            // (these two also come before the ledger: a blow they turn aside is written as it landed)
            .boon(new TwelveHoursBoon(BEGINNING, 12, 4, .5f, 1.1))                            // hours, s to regain one, share that lands, knockback
            .boon(new FatedStepBoon(PROCESS, .25f, 40))                                       // chance a blow misses, cooldown ticks
            .boon(LEDGER)
            .boon(new ReturnToBeginningBoon(BEGINNING, .5f))
            .boon(new WingsBoon("Wings of Redemption", 3, .9))
            // ---- one phase each
            .boon(new PhaseEffectsBoon("What Was Endures", BEGINNING, "in the Beginning you endure: Resistance II and Regeneration I.")
                    .effect(MobEffects.RESISTANCE, 1).effect(MobEffects.REGENERATION, 0))
            .boon(new PhaseEffectsBoon("The Dance Goes On", PROCESS, "in the Process you dance: Speed II, Haste II and Jump Boost I.")
                    .effect(MobEffects.SPEED, 1).effect(MobEffects.HASTE, 1).effect(MobEffects.JUMP_BOOST, 0))
            .boon(new RepetitionBoon(PROCESS, 3, .6f, 10))
            .boon(new PhaseEffectsBoon("The Ending Comes", END, "in the End you are its hand: Strength II.")
                    .effect(MobEffects.STRENGTH, 1))
            .boon(new DestinedEndBoon(END, .2f))
            .boon(new TollingBellBoon(END, 4, 6f, 7, 60))                                     // every s, damage, radius, slow+glow ticks
            .boon(new HourStrikesBoon(12, 1f, 4))                                             // every nth blow by hand, share again, radius
            // ---- the second wave
            .boon(new RedeemAnotherBoon(LEDGER, 30, 10, .5f))                                // cooldown s, max hearts taken, share felt
            .boon(new FateFragmentsBoon(PROCESS, END, 9, 10, .1f, 4))                         // gather, spend, max, min victim hp, +dmg each, luck each
            .boon(new PentUpPowerBoon(BEGINNING, END, 1.5f, 40, 8))                           // store, release, x released, max stored hp, radius
            // ---- the price
            .drawback(DANCE)
            .drawback(new EnduranceDrawback(.5f, BEGINNING, PROCESS))
            .drawback(new EchoOfPainDrawback(PROCESS, 30, .5f, 4))
            .drawback(new UnclosedCircleDrawback(END, 6))
            .drawback(new EveryCircleEndsDrawback(2, 8))
            .drawback(new PastReclaimsDrawback(BEGINNING, 1))
            .drawback(new ContractWithTheCircleDrawback(BEGINNING, 15))                       // a bed only in the first 15 s of a circle
            .drawback(new SufferingsOwedDrawback(20, .5f, 10))                                // due after s, share of the ledger, max hearts
            .drawback(new DejaVuDrawback(PROCESS, .35f))                                      // chance each meal or drink happens twice
            .drawback(new TimeStuttersDrawback(PROCESS, 25, 45, 3, 12))                       // every 25-45 s, back 3 s, at most 12 blocks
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
                                case BEGINNING -> "Endure. Twelve hours guard you.";
                                case PROCESS -> "Dance. Blows miss you, and yours repeat.";
                                default -> "The bell tolls for your foes.";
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
                        .line(Component.literal("Always: 20% less damage taken, x1.2 damage dealt, a twentieth of each kill's health back. It glides like an elytra.").withStyle(ChatFormatting.GRAY))
                        .line(Component.literal("Commands: /uniqueness mode 0|1|2 (the phase).").withStyle(ChatFormatting.DARK_GRAY))
                        .line(Component.literal("The tooltip shows each power and price in short; docs/SEALED_ARTIFACTS.md has them whole.").withStyle(ChatFormatting.DARK_GRAY)))
                .line(Component.translatable("tooltip.circle_of_inevitability." + ID + ".containment").withStyle(ChatFormatting.DARK_GRAY));
    }

    /** The phase a boon belongs to (-1: every phase), for the tooltip. */
    private static int phaseOf(UniquenessBoon boon) {
        if (boon instanceof PhaseEffectsBoon effects) return effects.mode();
        if (boon instanceof RepetitionBoon) return PROCESS;
        if (boon instanceof DestinedEndBoon) return END;
        if (boon instanceof FateFragmentsBoon fragments) return fragments.gatherMode();
        if (boon instanceof PentUpPowerBoon pentUp) return pentUp.storeMode();
        if (boon instanceof TwelveHoursBoon hours) return hours.mode();
        if (boon instanceof FatedStepBoon step) return step.mode();
        if (boon instanceof TollingBellBoon bell) return bell.mode();
        return -1;
    }
}
