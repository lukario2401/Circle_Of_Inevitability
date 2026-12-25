package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobFriends;
import net.lukario.circleofinevitability.combat.Companion;
import net.lukario.circleofinevitability.combat.Fallen;
import net.lukario.circleofinevitability.combat.HudCounter;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Projection;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.Suppression;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.DoomClock;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.StandardMeter;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.status.BentFate;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.FateThreads;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.SparingWither;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

/**
 * Fate Debt (part 10): what the bearer owes Fate, 0 to FULL (100). Each weave and swap adds to it, twice as much unsealed,
 * and it stands by the hotbar in the colour of its quarter.
 *
 *   FateDebt.add(player, SpindleTuning.DEBT_WEAVE);      // the plain amount: unsealed, dormant and suppressed are counted here
 *   FateDebt.pay(player, 30);                            // pays some back
 *   FateDebt.fraction(player)                            // 0..1, spindle on them or not (the Fated Hunter asks it)
 *   FateDebt.debt(player)                                // 0..100
 *
 * Full, a clock starts (DoomClock, COLLECTS_AFTER_SECONDS); whatever is still added brings its end nearer (COLLECTS_HURRIED).
 * When it runs out Fate collects: COLLECTED_SHARE of their max health is gone (never the last heart, and it is no blow that
 * anything could save them from), they wither, their fate runs wrong for a while (BentFate), every thread they hold is cut,
 * and COLLECTED_DEBT_LEFT of the debt is left.
 *
 * Paying it back: enemies they kill with the spindle on them, a strong one the most (worth). Under full the clock stands
 * still, and under COLLECTS_FORGOTTEN of it it is gone: the next one is whole. No animal, servant or summon counts; the Fated Hunter that came for them does. Plain
 * enemies pay KILL_PAYS_PLAIN_MINUTE a minute at most, so that no mob farm washes it off. A full night's sleep with the
 * spindle put away forgives NIGHT_PAYS of it (SpindlePrices.rested). It never fades by itself.
 *
 * The debt is the player's (the spindle's saved state on them): dropping it, logging out and picking up another change
 * nothing. The clock counts only with the spindle in hand; asleep or put away it hides and keeps its place. A death
 * stops it and leaves DEATH_LEAVES_DEBT of the debt.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FateDebt implements UniquenessDrawback {
    public static final double FULL = Uniqueness.MAX;
    /** In the spindle's saved state on the player. */
    static final String DEBT = "fate_spindle/debt", CLOCK = "fate_spindle/fate_collects";
    /** There too: since when plain enemies have paid (game time), and how much in that minute. */
    private static final String PLAIN_SINCE = "fate_spindle/plain_since", PLAIN_PAID = "fate_spindle/plain_paid";

    /** The debt's colour in each quarter: moonlit silver to blood. */
    private static final int[] QUARTERS = {0xC8CCD8, 0xD8B4C8, 0xE07890, 0xD82C44};
    private static final int CLOCK_RGB = 0xD82C44;

    public static final FateDebt PRICE = new FateDebt();

    /** Whose counter is on their screen now. */
    private static final PlayerMap<Boolean> SHOWN = PlayerMap.untilLogout();

    private final DoomClock clock = DoomClock.of(CLOCK, "fate_collects", "Fate collects", CLOCK_RGB, SpindleTuning.COLLECTS_AFTER_SECONDS)
            .alwaysRuns()                                           // second() says when: put away, it keeps its place
            .secondsFor(w -> SpindleTuning.COLLECTS_AFTER_SECONDS)
            .pausedWhile(w -> EternalLife.isAway(w.player()))       // the river has them
            .warnAt(SpindleTuning.COLLECTS_WARNS_AT)
            .starts(FateDebt::called)
            .warns(left -> Component.literal("Fate collects in " + left + " seconds. Only strong blood will turn it away.").withStyle(ChatFormatting.RED))
            .ends(FateDebt::collect);

    private FateDebt() {}

    @Override
    public Component describe() {
        return Component.literal("Fate Debt: each weave, swap and law adds to what you owe, twice as much unsealed, until Fate collects "
                + Math.round(100 * SpindleTuning.COLLECTED_SHARE) + "% of your health, every thread you hold and your luck, unless you pay it back with kills. Full, it leaves you "
                + SpindleTuning.COLLECTS_AFTER_SECONDS + " s, and less the more you still ask of it. A strong enemy pays the most, plain ones "
                + Math.round(SpindleTuning.KILL_PAYS_PLAIN_MINUTE) + " a minute at most; a night's sleep with the spindle put away helps too.");
    }

    // =========================
    // For the other parts
    // =========================

    /** Adds to the debt (0 to 100 in all); full already, it brings Fate nearer. Call it with the plain amount: unsealed it doubles here, not at the caller. */
    public static void add(ServerPlayer player, float amount) {
        Wielder w = amount > 0 ? SpindlePrices.wielder(player) : null;
        if (w == null || !UniquenessItem.active(PRICE, w)) return;
        double more = Suppression.scale(player, FateSpindle.ID,
                (double) amount * SpindlePrices.share(player) * (FateSpindle.unsealed(player) ? SpindleTuning.DEBT_UNSEALED : 1));
        double before = owed(w.state()), now = Math.min(FULL, before + more);
        if (before >= FULL) hurries(w, more);
        if (now <= before) return;                                                          // full already
        w.state().putDouble(DEBT, now);
        w.reveal(PRICE);
        show(w, now);
        FateSpindleFx.debtGrows(player, (float) (now / FULL));
        if (before < FULL / 2 && now >= FULL / 2 && now < FULL) SpindlePrices.tell(player, "Fate has begun to count what you owe.");
    }

    /**
     * They owe all they have, and ask for more: Fate comes so much sooner, one second from now at the earliest. It starts to count with
     * that if it has not yet, so that whoever takes the spindle in hand only to cast is no better off.
     */
    private static void hurries(Wielder w, double more) {
        int seconds = (int) Math.ceil(more * SpindleTuning.COLLECTS_HURRIED);
        if (seconds <= 0) return;
        DoomClock clock = PRICE.clock;
        if (!clock.running(w)) {
            w.state().putInt(CLOCK, 1);
            called(w);
        }
        clock.setLeft(w, clock.left(w) - seconds);
        HudTimer.show(w.player(), clock.timer(w), "Fate collects", clock.left(w) * 20, CLOCK_RGB);
    }

    /** Pays back this much. */
    public static void pay(ServerPlayer player, float amount) {
        if (player == null || !(amount > 0)) return;
        double before = debt(player);
        if (before <= 0) return;
        boolean called = collectsIn(player) >= 0;
        set(player, before - amount);
        FateSpindleFx.debtPaid(player, fraction(player));
        if (called && debt(player) < FULL) SpindlePrices.tell(player, PRICE.clock.running(SpindlePrices.any(player))
                ? "Fate stops counting, and waits. You still owe it nearly all you have." : "Fate turns away. You owe it less than all you have.");
    }

    /** How full it is, 0 to 1. Known on the server only. */
    public static float fraction(Player player) {
        return player instanceof ServerPlayer sp ? (float) (debt(sp) / FULL) : 0f;
    }

    /** What they owe, 0 to FULL, whether the spindle is on them or not. */
    public static double debt(@Nullable ServerPlayer player) {
        return player == null ? 0 : owed(FateSpindle.UNIQUENESS.state(player));
    }

    /** Seconds until Fate collects, or -1 while it is not coming (nothing owed in full: it is gone, or waits). */
    public static int collectsIn(ServerPlayer player) {
        Wielder w = SpindlePrices.any(player);
        return owed(w.state()) >= FULL && PRICE.clock.running(w) ? PRICE.clock.left(w) : -1;
    }

    /** Sets it, and the clock with it (waits). For tests. */
    static void set(ServerPlayer player, double value) {
        Wielder w = SpindlePrices.any(player);
        double now = Math.clamp(value, 0, FULL);
        w.state().putDouble(DEBT, now);
        waits(w, now);
        show(w, now);
    }

    /** Under full the clock does not count: it is hidden and keeps its place, or is gone when enough was paid. */
    private static void waits(Wielder w, double owed) {
        DoomClock clock = PRICE.clock;
        if (owed >= FULL || !clock.running(w)) return;
        if (owed < FULL * SpindleTuning.COLLECTS_FORGOTTEN) clock.stop(w);
        else HudTimer.hide(w.player(), clock.timer(w));
    }

    private static double owed(CompoundTag state) {
        return Math.clamp(state.getDoubleOr(DEBT, 0), 0, FULL);
    }

    // =========================
    // Once a second
    // =========================

    @Override
    public void second(Wielder w) {
        ServerPlayer player = w.player();
        double owed = owed(w.state());
        show(w, owed);
        if (owed < FULL) {
            waits(w, owed);
            return;
        }
        if (w.carried() && !FateSpindle.awake(player)) {                                    // asleep on them: it waits
            if (clock.running(w)) HudTimer.hide(player, clock.timer(w));
            return;
        }
        clock.second(this, w);                                                              // (put away or spared: it hides and waits too)
        if (clock.running(w) && UniquenessItem.active(this, w)) FateSpindleFx.debtTick(player, clock.left(w));
    }

    /** The counter by the hotbar, in the colour of its quarter; none while they owe nothing or are spared. */
    private static void show(Wielder w, double owed) {
        ServerPlayer player = w.player();
        if (owed <= 0 || !w.suffering()) {
            if (SHOWN.remove(player) != null) HudCounter.hide(player, w.key("debt"));
            return;
        }
        SHOWN.put(player, true);
        HudCounter.show(player, w.key("debt"), w.uniqueness().hudIcon(), "Fate Debt", (int) Math.floor(owed + 1e-6), (int) FULL, colour(owed));
    }

    private static int colour(double owed) {
        int quarter = StandardMeter.FIRST;
        while (quarter < StandardMeter.LAST && owed >= StandardMeter.from(quarter + 1)) quarter++;
        return QUARTERS[quarter];
    }

    // =========================
    // Fate collects
    // =========================

    /** The first second of the clock. */
    private static void called(Wielder w) {
        w.reveal(PRICE);
        FateSpindleFx.debtCalls(w.player(), SpindleTuning.COLLECTS_AFTER_SECONDS * 20);
        w.player().sendSystemMessage(Component.literal("You owe Fate all that you have. It comes to collect. Pay it in strong blood, or it will take its share.")
                .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
    }

    /** The last one: heavy, and always survived. */
    static void collect(Wielder w) {
        ServerPlayer player = w.player();
        set(player, FULL * SpindleTuning.COLLECTED_DEBT_LEFT);                               // (stops the clock)
        SpindlePrices.takeHealth(player, player.getMaxHealth() * SpindleTuning.COLLECTED_SHARE, SpindleTuning.COLLECTED_LEAVES);
        SparingWither.apply(player, SpindleTuning.COLLECTED_WITHER_SECONDS * 20, 0);
        BentFate.wrong(player, null, SpindleTuning.COLLECTED_WRONG_SECONDS * 20);
        FateThreads.drop(player);
        w.reveal(PRICE);
        FateSpindleFx.debtCollected(player);
        player.sendSystemMessage(Component.literal("Fate has taken its share. What is left of you is yours, for now.").withStyle(ChatFormatting.DARK_RED));
    }

    /** They died with the spindle on them (not a death that something undid). */
    static void bearerDied(ServerPlayer player) {
        PRICE.clock.stop(SpindlePrices.any(player));
        if (debt(player) > 0) set(player, debt(player) * SpindleTuning.DEATH_LEAVES_DEBT);
    }

    // =========================
    // Paying it in blood
    // =========================

    /** What the death of this one by their hand pays back; 0 for whatever was no enemy of theirs. */
    static float worth(ServerPlayer killer, LivingEntity dead) {
        if (FatedHunter.isHunter(dead))                                                     // called up, but by Fate itself, for this debt
            return FatedHunter.comesFor(dead, killer) && !Spells.isFriend(killer, dead) ? SpindleTuning.HUNTER_PAYS : 0;
        if (!isRealEnemy(killer, dead)) return 0;
        if (SpindleFoes.isBoss(dead)) return SpindleTuning.KILL_PAYS_BOSS;
        if (SequenceGap.sequenceOf(dead) < SequenceGap.NO_PATHWAY) {
            int above = SequenceGap.of(dead, killer);                                       // > 0: it stood above them
            if (above < -SpindleTuning.KILL_NEAR_SEQUENCES) return SpindleTuning.KILL_PAYS_WEAKER;
            return Math.min(SpindleTuning.KILL_PAYS_BOSS, SpindleTuning.KILL_PAYS_EQUAL + SpindleTuning.KILL_PAYS_ABOVE * Math.max(0, above));
        }
        return Math.clamp(SpindleTuning.KILL_PAYS * dead.getMaxHealth() / 20, SpindleTuning.KILL_PAYS_LEAST, SpindleTuning.KILL_PAYS_MOST);
    }

    /** SpindleFoes.isFoe for one that is dead by now, and not something called up or made: that has no fate to pay with. */
    private static boolean isRealEnemy(ServerPlayer killer, LivingEntity dead) {
        return dead != killer && Spells.isFoe(killer, dead) && !Spells.isFriend(killer, dead)
                && !(dead instanceof Animal && !(dead instanceof Enemy)) && !MobFriends.isFriendMob(dead)
                && !Marionette.isSummoned(dead) && !Marionette.diedSummoned(dead) && Construct.ownerOf(dead) == null
                && Companion.ownerOf(dead) == null && !Projection.is(dead) && !Fallen.leavesNoBody(dead);
    }

    /** No boss, no Beyonder, and not the hunter: one of many. */
    private static boolean isPlain(LivingEntity dead) {
        return !FatedHunter.isHunter(dead) && !SpindleFoes.isBoss(dead) && SequenceGap.sequenceOf(dead) >= SequenceGap.NO_PATHWAY;
    }

    /** What of this a plain enemy still pays in this minute. It counts as paid. */
    static float ofThisMinute(ServerPlayer killer, float worth) {
        CompoundTag state = FateSpindle.UNIQUENESS.state(killer);
        long now = killer.level().getGameTime(), since = state.getLongOr(PLAIN_SINCE, 0);
        boolean anew = now - since >= 1200 || now < since || !state.contains(PLAIN_SINCE);
        float paid = anew ? 0 : state.getFloatOr(PLAIN_PAID, 0), pays = Math.clamp(SpindleTuning.KILL_PAYS_PLAIN_MINUTE - paid, 0, worth);
        if (anew) state.putLong(PLAIN_SINCE, now);
        state.putFloat(PLAIN_PAID, paid + pays);
        return pays;
    }

    /** A kill weighed as it fell: by whom, what it is worth, and whether it was one of many. */
    private record Weighed(UUID killer, float worth, boolean plain) {}

    private static final PlayerMap<Weighed> WEIGHED = PlayerMap.clearedOn(PlayerMap.Clear.DEATH);

    /** First of all: later its strings and its Sequence are gone. */
    @SubscribeEvent(priority = Priority.HIGHEST)
    public static void onFateDebtWeighs(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide() || !(event.getSource().getEntity() instanceof ServerPlayer killer) || debt(killer) <= 0) return;
        float worth = worth(killer, dead);
        if (worth > 0) WEIGHED.put(dead, new Weighed(killer.getUUID(), worth, isPlain(dead)));
        else WEIGHED.remove(dead);
    }

    /** Below LOW: after every save from a killing blow (a cancelled death never gets here). */
    @SubscribeEvent(priority = Priority.LOW - 32)
    public static void onFateDebtPaidInBlood(LivingDeathEvent event) {
        Weighed weighed = event.getEntity().level().isClientSide() ? null : WEIGHED.remove(event.getEntity());
        if (weighed == null || !(event.getSource().getEntity() instanceof ServerPlayer killer) || !killer.getUUID().equals(weighed.killer)
                || !killer.isAlive() || !FateSpindle.carries(killer)) return;
        pay(killer, weighed.plain ? ofThisMinute(killer, weighed.worth) : weighed.worth);
        if (weighed.worth >= SpindleTuning.KILL_PAYS_EQUAL && debt(killer) > 0) SpindlePrices.tell(killer, "Strong blood. Fate takes it for yours.");
    }
}
