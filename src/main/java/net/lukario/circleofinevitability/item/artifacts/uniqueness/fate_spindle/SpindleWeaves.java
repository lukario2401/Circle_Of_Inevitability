package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictLoom;
import net.lukario.circleofinevitability.combat.FateWeave;
import net.lukario.circleofinevitability.combat.PassedOn;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.FateThreads;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Every weave the Fate Spindle lays goes through here (part 3): the sentences the Weaver's blows sew, and the fates of
 * Fate Weaving. The weaves themselves are combat/FateWeave; this knows whose they are, how strong, and how many.
 *
 *   SpindleWeaves.lay(player, foe, "strikes_me", "sky")   // sewn: once, within SEWN_TICKS; null when it did not take
 *   SpindleWeaves.random(player, foe)                     // a sentence it does not carry yet; null when full (3 per foe)
 *   SpindleWeaves.sewn(player, foe)                       // how many of theirs still wait in it
 *   SpindleWeaves.onCameTrue((player, foe, weave) -> ...) // each time one of the spindle's comes true
 *   SpindleWeaves.clear(player)                           // all of theirs come out
 *
 * How strong: the base x FateSpindle.power x the Sequence gap (WEAVE_GAP_LEAST..MOST) x 10% more for each thread held of it. A boss
 * loses no more than a share of its full health to each (FATE_BOSS_SHARE, SEWN_BOSS_SHARE).
 *
 * Nothing here runs in circles. What a weave does is harm that is PassedOn: a Web of Fate and a Tangle do not hand it on, and
 * random() sews nothing while such harm is landing, so a weave can never sew the next one.
 */
public final class SpindleWeaves {

    /** One of the spindle's weaves came true in 'foe'. */
    @FunctionalInterface
    public interface TrueListener {
        void cameTrue(ServerPlayer player, LivingEntity foe, FateWeave.Weave weave);
    }

    private static final List<TrueListener> CAME_TRUE = new CopyOnWriteArrayList<>();
    /** What still waits: the spindle's own, not what its bearer wove on the Loom. */
    private static final List<Woven> WOVEN = new ArrayList<>();

    private record Woven(FateWeave.Weave weave, boolean sewn) {}

    /** What a blow can sew: any When with any Then, but for those that would make no sense together (fits). */
    private static final List<String> WHENS = List.of("strikes_me", "strikes", "power", "runs", "healed", "jumps", "still", "half");
    private static final List<String> THENS = List.of("sky", "ground", "disarm", "self", "backfire", "sleep", "fear", "wound", "betray", "brought");

    private SpindleWeaves() {}

    // =========================
    // Laying
    // =========================

    /**
     * Sews one sentence into this foe: it waits SEWN_TICKS and comes true once. Null when it did not take: no spindle, a
     * friend, nothing to weave into, or it carries SEWN_MOST of theirs already. An unknown half throws, as FateWeave does.
     */
    public static FateWeave.@Nullable Weave lay(ServerPlayer player, LivingEntity foe, String when, String then) {
        return lay(player, foe, half(FateWeave.when(when), when), half(FateWeave.then(then), then));
    }

    /** The same with halves of your own that are not on the Loom. */
    public static FateWeave.@Nullable Weave lay(ServerPlayer player, LivingEntity foe, FateWeave.When when, FateWeave.Then then) {
        if (sewn(player, foe) >= SpindleTuning.SEWN_MOST) return null;
        return weave(player, foe, when, then, SpindleTuning.SEWN_STRENGTH, SpindleTuning.SEWN_TICKS, true);
    }

    /** A sentence nobody chose, one this foe does not carry yet. Null when it did not take, or while an echo of harm lands. */
    public static FateWeave.@Nullable Weave random(ServerPlayer player, LivingEntity foe) {
        if (PassedOn.now() || sewn(player, foe) >= SpindleTuning.SEWN_MOST) return null;
        List<FateWeave.Weave> has = FateWeave.of(foe);
        List<String[]> all = new ArrayList<>();
        for (String when : WHENS) for (String then : THENS)
            if (fits(when, then) && has.stream().noneMatch(old -> old.weaverId().equals(player.getUUID()) && old.when().id().equals(when) && old.then().id().equals(then)))
                all.add(new String[]{when, then});
        if (all.isEmpty()) return null;
        String[] one = all.get(player.getRandom().nextInt(all.size()));
        return lay(player, foe, one[0], one[1]);
    }

    static boolean fits(String when, String then) {
        return switch (then) {
            case "self" -> when.equals("strikes") || when.equals("strikes_me");        // its blow has to be there to turn back
            case "backfire" -> when.equals("power") || when.equals("strikes");
            case "brought" -> !when.equals("strikes_me");                              // mostly it is there already
            default -> true;
        };
    }

    /** What both kinds have in common. sewn: it counts among the SEWN_MOST a foe can carry. */
    static FateWeave.@Nullable Weave weave(ServerPlayer player, LivingEntity foe, FateWeave.When when, FateWeave.Then then, float base, int ticks, boolean sewn) {
        float power = FateSpindle.power(player);
        if (power <= 0 || foe == player || !foe.isAlive() || Spells.isFriend(player, foe)) return null;
        FateWeave.Weave weave = FateWeave.on(foe).by(player).when(when).then(then).times(1).lasts(ticks)
                .strength(base * power * gap(player, foe) * grip(player, foe)).bossShare(sewn ? SpindleTuning.SEWN_BOSS_SHARE : SpindleTuning.FATE_BOSS_SHARE)
                .onTrue(SpindleWeaves::cameTrue).lay();
        if (weave == null) return null;
        WOVEN.removeIf(old -> old.weave.isOver());
        WOVEN.add(new Woven(weave, sewn));
        FateSpindleFx.weaveLaid(player, foe, then.good());
        return weave;
    }

    // =========================
    // What the other powers of part 3 share
    // =========================

    /** What the Sequence gap makes of anything part 3 does to a foe. */
    static float gap(ServerPlayer player, LivingEntity foe) {
        return (float) Math.clamp(SequenceGap.scale(SequenceGap.of(player, foe)), SpindleTuning.WEAVE_GAP_LEAST, SpindleTuning.WEAVE_GAP_MOST);
    }

    /** Pays for a weave, in health and in Fate Debt (part 10). False when there is too little life left in them: nothing is taken, and Backlash has told them. */
    static boolean pays(ServerPlayer player, float health, float debt) {
        if (!Backlash.pay(player, health)) {
            FateSpindleFx.fails(player);
            return false;
        }
        FateDebt.add(player, debt);
        return true;
    }

    /** Says why it did not go off. Always false. */
    static boolean refuse(ServerPlayer player, String why) {
        SpindlePowers.say(player, why);
        FateSpindleFx.fails(player);
        return false;
    }

    /**
     * Whoever was meant when a list opened, now that something was picked. Null, and the bearer is told why, when they are gone
     * or out of reach, or the spindle left the hand (unsealed: or its eye closed) meanwhile.
     */
    static @Nullable LivingEntity stillThere(ServerPlayer player, UUID id, double reach, boolean unsealed) {
        if (!player.isAlive() || !(player.level() instanceof ServerLevel sl)) return null;
        String wrong = !FateSpindle.awake(player) ? "The spindle is not in your hand any more."
                : unsealed && !FateSpindle.unsealed(player) ? "The eye of the spindle is closed." : null;
        if (wrong == null) {
            if (sl.getEntity(id) instanceof LivingEntity one && Spells.isEnemy(player, one) && Spells.canBeChosen(player, one)
                    && Spells.distanceToBody(one, player.position()) <= reach) return one;
            wrong = "It is gone, or out of your reach.";
        }
        refuse(player, wrong);
        return null;
    }

    /** Harm that only echoes something else. It does not give the short safety after a blow, or it would swallow the bearer's own. */
    static void echo(ServerPlayer player, LivingEntity one, float amount) {
        int safe = one.invulnerableTime;
        PassedOn.run(() -> Spells.strike(player, one, amount));
        one.invulnerableTime = safe;
    }

    /** "the Husk", at the start of a sentence. */
    static String capital(String text) {
        return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    private static float grip(ServerPlayer player, LivingEntity foe) {
        return 1 + SpindleTuning.WEAVE_PER_THREAD * FateThreads.count(player, foe);
    }

    private static <T> T half(@Nullable T half, String id) {
        if (half == null) throw new IllegalArgumentException("No such half of a weave: " + id);
        return half;
    }

    // =========================
    // Coming true
    // =========================

    /** Told each time one of the spindle's weaves comes true. Once, in SpindleWiring. */
    public static void onCameTrue(TrueListener listener) {
        CAME_TRUE.add(listener);
    }

    private static void cameTrue(FateWeave.Happening h) {
        if (!(h.weaver instanceof ServerPlayer player)) return;
        FateSpindleFx.weaveCameTrue(player, h.target, h.weave.then().good());
        player.sendOverlayMessage(Component.literal("It comes true: " + FateWeave.named(h.weave.then().words(), EternalEdictLoom.nameOf(h.target)) + ".")
                .withStyle(ChatFormatting.WHITE));
        for (TrueListener listener : CAME_TRUE) {
            try {
                listener.cameTrue(player, h.target, h.weave);
            } catch (RuntimeException e) {
                CircleOfInevitability.LOGGER.error("The Fate Spindle: a listener failed as a weave came true", e);
            }
        }
    }

    // =========================
    // Asking, and taking out
    // =========================

    /** How many sentences sewn by this bearer's blows still wait in this foe. */
    public static int sewn(ServerPlayer player, LivingEntity foe) {
        UUID by = player.getUUID(), in = foe.getUUID();
        return (int) WOVEN.stream().filter(one -> one.sewn && !one.weave.isOver() && one.weave.weaverId().equals(by) && one.weave.targetId().equals(in)).count();
    }

    /** Everything of the spindle's that this bearer has woven and that still waits, oldest first. */
    public static List<FateWeave.Weave> of(ServerPlayer player) {
        List<FateWeave.Weave> all = new ArrayList<>();
        for (Woven one : WOVEN) if (!one.weave.isOver() && one.weave.weaverId().equals(player.getUUID())) all.add(one.weave);
        return Collections.unmodifiableList(all);
    }

    /** All of theirs come out again. What they wove on the Loom stays. */
    public static void clear(ServerPlayer player) {
        of(player).forEach(FateWeave::unpick);
        WOVEN.removeIf(old -> old.weave.isOver());
    }
}
