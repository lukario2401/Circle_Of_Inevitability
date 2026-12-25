package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.status.MaxHealthDrain;
import net.lukario.circleofinevitability.status.SparingWither;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/**
 * Fate's Backlash (part 10): what weaving at fate costs the body. Fate Weaving, Fatebender and the Web of Fate cost
 * health and leave Wither; unsealed each also tears half a heart of max health (Torn threads) until a full night's sleep
 * with the spindle put away.
 *
 *   float cost = Backlash.costFor(player, foe, SpindleTuning.BACKLASH_WEAVE);     // more for a boss, more from far off
 *   if (!Backlash.pay(player, cost)) return false;                                // too little life left: nothing taken, and it said so
 *   Backlash.canPay(player, cost)                                                 // only asks
 *   Backlash.take(player, player.getMaxHealth() * .15f, Backlash.Kind.HEALTH);    // a punishment: whatever there is, health alone
 *
 * Pay last, when nothing else can stop the power any more: one call is one price. What costs nothing (the Weaver's sewing
 * blows) does not call it. Hand in the plain cost: the half of a dormant spindle is counted here.
 *
 * The health is simply gone (SpindlePrices.takeHealth): no armour, ward or save answers it, and no listener takes it for a
 * blow. Neither it nor its Wither (status/SparingWither) ever kills: half a heart is always left.
 */
public final class Backlash implements UniquenessDrawback {

    /** What a price is made of. */
    public enum Kind {
        /** Health, Wither, and unsealed half a heart of max health: a weave, a swap, a web. */
        WEAVE(true, true),
        /** Health alone (breaking an Edict of your own). */
        HEALTH(false, false);

        final boolean withers, tears;

        Kind(boolean withers, boolean tears) {
            this.withers = withers;
            this.tears = tears;
        }
    }

    public static final Backlash PRICE = new Backlash();
    public static final TornThreads TORN = new TornThreads();

    /** The torn hearts (MaxHealthDrain.lasting(player, TORN_HEARTS)). */
    public static final Identifier TORN_HEARTS = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "fate_spindle_torn");

    private Backlash() {}

    @Override
    public Component describe() {
        return Component.literal("Fate's Backlash: a weave, a swap of fates, a Web, a Tangle and a Scar cost you health, more for a boss or from far off, and leave Wither for "
                + SpindleTuning.BACKLASH_WITHER_SECONDS + " s. It never kills you, but with too little health left they fail (only the swap goes off all the same, and you owe more).");
    }

    /** Unsealed price 2, Torn threads: its line in the tooltip and when it acts. Backlash.pay tears them. */
    public static final class TornThreads implements UniquenessDrawback {
        private TornThreads() {}

        @Override public int minLevel() { return FateSpindle.UNSEALED; }

        @Override
        public Component describe() {
            return Component.literal("Torn threads: each time the Backlash is paid for a power, half a heart of max health goes with it, until you put the spindle away and sleep a full night. "
                    + Math.round(SpindleTuning.TORN_LEAVES / 2) + " hearts are always left.");
        }
    }

    // =========================
    // Paying
    // =========================

    /**
     * Pays 'health' (in health points, two to a heart) for a weave, a swap or a web. False when they have too little left:
     * then nothing is taken, the bearer is told, and the power must not go off. Who is spared the prices pays nothing: true.
     */
    public static boolean pay(ServerPlayer player, float health) {
        if (!canPay(player, health)) {
            SpindlePowers.say(player, "There is too little life left in you to pay Fate for that.");
            return false;
        }
        take(player, health, Kind.WEAVE);
        return true;
    }

    /** True if they could pay this now and still stand. */
    public static boolean canPay(ServerPlayer player, float health) {
        Wielder w = health > 0 ? SpindlePrices.wielder(player) : null;
        return w == null || !UniquenessItem.active(PRICE, w)
                || player.getHealth() - due(player, health) >= SpindleTuning.BACKLASH_LEAVES - 1e-4f;
    }

    /** Takes it without asking, down to the last half heart. Returns the health it took (0 too when they are spared). */
    public static float take(ServerPlayer player, float health, Kind kind) {
        Wielder w = health > 0 ? SpindlePrices.bitten(player, PRICE) : null;
        if (w == null) return 0;
        float took = SpindlePrices.takeHealth(player, due(player, health), SpindleTuning.BACKLASH_LEAVES);
        if (kind.withers) SparingWither.apply(player, Math.round(20 * SpindleTuning.BACKLASH_WITHER_SECONDS * SpindlePrices.share(player)), 0);
        w.reveal(PRICE);
        if (took > 0) FateSpindleFx.backlash(player, took);
        if (kind.tears) tear(player);
        return took;
    }

    /** What a price of 'base' comes to for this foe: more for a boss, and more the further off it is. */
    public static float costFor(ServerPlayer player, @Nullable LivingEntity foe, float base) {
        if (foe == null) return base;
        double far = Math.clamp((player.distanceTo(foe) - SpindleTuning.BACKLASH_NEAR)
                / Math.max(1, SpindleTuning.BACKLASH_FAR - SpindleTuning.BACKLASH_NEAR), 0, 1);
        return (float) (base * (SpindleFoes.isBoss(foe) ? SpindleTuning.BACKLASH_BOSS : 1) * (1 + SpindleTuning.BACKLASH_FAR_MORE * far));
    }

    /** What they really owe of 'health': half of it with the spindle asleep on them. */
    private static float due(ServerPlayer player, float health) {
        return health * SpindlePrices.share(player);
    }

    // =========================
    // Torn threads
    // =========================

    private static void tear(ServerPlayer player) {
        Wielder w = SpindlePrices.bitten(player, TORN);
        if (w == null) return;
        boolean first = MaxHealthDrain.lasting(player, TORN_HEARTS) <= 0;
        double lost = MaxHealthDrain.last(player, TORN_HEARTS, SpindleTuning.TORN_PER_PRICE * SpindlePrices.share(player), SpindleTuning.TORN_LEAVES);
        if (lost <= 0) return;                                                              // at the least already
        w.reveal(TORN);
        FateSpindleFx.heartTorn(player);
        if (first) SpindlePrices.tell(player, "A thread of your own life tore. Only a night's sleep far from the spindle mends it.");
    }

    /** All the torn hearts are back. Returns how much max health that was. */
    static double mend(ServerPlayer player) {
        double torn = MaxHealthDrain.lasting(player, TORN_HEARTS);
        if (torn <= 0) return 0;
        MaxHealthDrain.clear(player, TORN_HEARTS);
        FateSpindleFx.heartsMended(player);
        return torn;
    }
}
