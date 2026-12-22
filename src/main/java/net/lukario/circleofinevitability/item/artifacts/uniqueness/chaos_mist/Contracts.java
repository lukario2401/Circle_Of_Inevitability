package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobRules;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.ToIntBiFunction;

/**
 * Under the Table: deals with mobs, paid in items (luka's plan, Dec 21; /mnt/project-files/chaos-mist/CONTRACT.md,
 * system 1 and downsides 1 and 2). Part 2 of the Chaos Mist.
 *
 *   Offer o = Contracts.offer(player, mob, stack);      // R while looking at a mob: the item in your other hand
 *   Contracts.isBound(player, mob)                        // you have an open deal with it
 *   Contracts.with(player, mob)                           // that deal (or null)
 *   Contracts.open(player) / history(player)              // for the Gray Ledger (part 7)
 *   Contracts.cancel(player, id)                          // a fair end from the Ledger: no breach, no Gray
 *   Contracts.breach(player, mob)                         // you hit it: the deal breaks and the shadows hurt you
 *   Contracts.onMade / onKept / onBroken / onEnded / onSwindled (listeners for the Ledger, Favours, Visuals, tests)
 *
 * How an offer goes (decide, pure, so tests can walk every branch):
 *  1. Its worth (ItemWorth) against the mob's price (price: health, hostility, anger, Beyonder Sequence, boss; dearer
 *     for every offer it refused from you lately, cheaper once you kept deals with it).
 *  2. Bosses mostly refuse: only an offer of BOSS_MIN_RATIO x its price may move one, and only BOSS_ACCEPT_CHANCE of
 *     the time. Below ACCEPT_FLOOR x the price anything refuses; between that and the full price it may take it.
 *  3. It takes only as much of the stack as it wants (up to MAX_USEFUL_RATIO x its price): the rest stays in your hand.
 *  4. What it paid for decides the kind: HIRE_RATIO and up (and it can fight, and is no boss) it fights for you;
 *     TRUCE_RATIO and up it stops fighting you; less, it walks away (bribe). More paid, a longer term.
 *  5. Swindlers (downside 2): SWINDLE_CHANCE of deals are crooked. Half of those take your items and give nothing;
 *     the rest are made, with a hidden cost that adds SWINDLE_HEX to your Hex bar (FortuneBars).
 *  6. A deal made pays GRAY_PER_DEAL; a deal kept to term GRAY_PER_DEAL_KEPT (x ChaosMist.rate).
 *
 * Offering to a mob you already have a deal with renews it: the term grows by what you pay, and a truce or bribe paid up
 * to the hire price becomes a hire.
 *
 * Breach (downside 1, ContractEvents): hitting a mob you have a deal with, by any means, breaks it. The shadows of the
 * deal hurt you for BREACH_HEALTH_SHARE of your max health through armour (damage type chaos_mist_breach), Wither on
 * top, the bar loses BREACH_GRAY_LOSS, the mob turns on you and will not deal with you again for a while (burned).
 *
 * The Sequence gap (round 2, luka Dec 21: "higher the sequence difference better the terms i get and, less they can
 * resist, and chance of swindeling is also lower also if they try to swindle you and arent higher sequence they are
 * punished"). gap = SequenceGap.of(player, mob), + when the player is the stronger Sequence (a plain mob or a player with
 * no Pathway counts as 10). dealScale(gap) = 1 + DEAL_GAP_PER_SEQUENCE x gap within DEAL_GAP_MIN..DEAL_GAP_MAX:
 *  - its price is divided by it (cheaper the higher you stand; dearer when it stands above you)
 *  - the haggling floor is divided by it, and its odds to refuse a haggled offer too (it resists less)
 *  - a boss's least ratio is divided by it and its odds to accept are multiplied by it
 *  - every term is multiplied by it (longer truces, bribes and hires)
 *  - a hire at a gap of DEAL_HIRE_STRENGTH_EVERY or more fights with Strength (stronger every that many Sequences),
 *    and with Resistance at DEAL_HIRE_RESISTANCE_GAP or more
 *  - the swindle chance is divided by it (never above DEAL_SWINDLE_MAX)
 *  - a swindle tried by a mob that is NOT a higher Sequence than you fails (Result.CAUGHT): you keep your items, it
 *    takes DEAL_CAUGHT_HEALTH_SHARE of its max health (never killed by it), is marked DEAL_CAUGHT_GUILT guilty, and is
 *    bound into a free deal (a hire if it can fight and you have room, else a truce) at the term its offer would have
 *    bought; it owes you DEAL_CAUGHT_FAVOURS favour(s) on top (LedgerLinks). Only a mob above you can still swindle.
 *  - LedgerLinks adds DEAL_GAP_FAVOUR_MAX favours at most for a big gap (one per DEAL_GAP_FAVOUR_EVERY Sequences), and
 *    the Gray Ledger shows the gap on each deal.
 * decide(...) without a Standing (the round 1 tests) works as before: gap 0 and the mob may swindle.
 *
 * The deal binds the player whether or not the sphere is still on them (a deal is a deal); the Gray it pays only reaches
 * them while they carry the sphere.
 */
public final class Contracts {

    /** The Marionette group hired mobs fight in (their own cap, apart from other marionettes). */
    public static final String HIRE_GROUP = "chaos_mist_hire";

    private Contracts() {}

    /** Test seam: the Sequence gap between player and mob (SequenceGap.of). Game tests swap it and put it back. */
    public static final class Hooks {
        private Hooks() {}
        public static ToIntBiFunction<Player, LivingEntity> gap = SequenceGap::of;
    }

    /** The Sequence gap: + when the player is the stronger (lower-numbered) Sequence. 0 without a player. */
    public static int gap(@Nullable Player player, LivingEntity mob) {
        return player == null || mob == null ? 0 : Hooks.gap.applyAsInt(player, mob);
    }

    /** What a Sequence gap is worth to a deal: 1 level, more the higher you stand, less when it stands above you. */
    public static double dealScale(int gap) {
        return SequenceGap.scale(gap, ChaosMistTuning.DEAL_GAP_PER_SEQUENCE, ChaosMistTuning.DEAL_GAP_MIN,
                ChaosMistTuning.DEAL_GAP_MAX);
    }

    /**
     * Where the player stands against the mob: the gap, and whether the mob is a higher Sequence (only then can it
     * swindle). UNKNOWN (the round 1 decide) is a level gap at which the mob may still swindle, as before round 2.
     */
    public record Standing(int gap, boolean mobHigher) {
        public static final Standing UNKNOWN = new Standing(0, true);

        public static Standing of(int gap) {
            return new Standing(gap, gap < 0);
        }

        public double scale() {
            return dealScale(gap);
        }
    }

    // =========================
    // Listeners
    // =========================

    @FunctionalInterface
    public interface Listener {
        void changed(ServerPlayer player, Contract contract);
    }

    @FunctionalInterface
    public interface SwindleListener {
        void swindled(ServerPlayer player, Mob mob, boolean tookEverything);
    }

    @FunctionalInterface
    public interface CaughtListener {
        /** A mob not above the player tried to swindle them and was caught: punished and bound into 'contract'. */
        void caught(ServerPlayer player, Mob mob, Contract contract);
    }

    private static final List<Listener> MADE = new ArrayList<>(), KEPT = new ArrayList<>(),
            BROKEN = new ArrayList<>(), ENDED = new ArrayList<>();
    private static final List<SwindleListener> SWINDLED = new ArrayList<>();
    private static final List<CaughtListener> CAUGHT = new ArrayList<>();

    /** A deal was made (or renewed: the same id comes again). */
    public static void onMade(Listener listener) { MADE.add(listener); }

    /** A deal was kept to term (or a hired mob died in your service). */
    public static void onKept(Listener listener) { KEPT.add(listener); }

    /** A deal was broken by a breach. */
    public static void onBroken(Listener listener) { BROKEN.add(listener); }

    /** Any deal ended, however (kept, broken, cancelled, void): the closed contract. */
    public static void onEnded(Listener listener) { ENDED.add(listener); }

    /** A swindler cheated the player ('tookEverything': nothing was given; else a hidden cost came with the deal). */
    public static void onSwindled(SwindleListener listener) { SWINDLED.add(listener); }

    /** A swindler that is not a higher Sequence than the player was caught and punished (round 2). */
    public static void onCaught(CaughtListener listener) { CAUGHT.add(listener); }

    private static void fire(List<Listener> listeners, ServerPlayer player, Contract contract) {
        for (Listener listener : listeners) listener.changed(player, contract);
    }

    // =========================
    // Reading
    // =========================

    /** The player's open deals. */
    public static List<Contract> open(Player player) {
        return ContractStore.open(player);
    }

    /** The player's last closed deals, newest last. */
    public static List<Contract> history(Player player) {
        return ContractStore.history(player);
    }

    /** The open deal the player has with this mob, or null. */
    public static @Nullable Contract with(Player player, LivingEntity mob) {
        return ContractStore.with(player, mob.getUUID());
    }

    /** True when the player has an open deal with this mob (read from the mob: works for any player, online or not). */
    public static boolean isBound(Player player, LivingEntity mob) {
        ContractStore.Bound bound = ContractStore.bound(mob);
        return bound != null && bound.party().equals(player.getUUID());
    }

    /** The player a mob is bound to by a deal (any kind), or null. */
    public static @Nullable UUID partyOf(LivingEntity mob) {
        ContractStore.Bound bound = ContractStore.bound(mob);
        return bound == null ? null : bound.party();
    }

    /** The kind of deal a mob is bound by, or null. */
    public static Contract.@Nullable Kind kindOf(LivingEntity mob) {
        ContractStore.Bound bound = ContractStore.bound(mob);
        return bound == null ? null : bound.kind();
    }

    /** True when this mob may not target or hurt 'who': it holds a truce or took a bribe from them. */
    public static boolean spares(LivingEntity mob, LivingEntity who) {
        ContractStore.Bound bound = ContractStore.bound(mob);
        return bound != null && bound.kind() != Contract.Kind.HIRE && bound.party().equals(who.getUUID())
                && mob.level().getGameTime() < bound.until();
    }

    // =========================
    // Prices
    // =========================

    /** True for a mob that mostly refuses (a boss by health or type, or a Beyonder of Sequence 1 or 0). */
    public static boolean isBoss(LivingEntity mob) {
        if (Spells.isBoss(mob) || BeyonderMobRules.isBossType(mob)) return true;
        int sequence = BeyonderMobs.sequence(mob);
        return sequence >= 0 && sequence <= ChaosMistTuning.BOSS_SEQUENCE;
    }

    /** True when it can be hired to fight (it has an attack: villagers and animals without one can only make truces). */
    public static boolean canFight(LivingEntity mob) {
        return mob.getAttribute(Attributes.ATTACK_DAMAGE) != null && !isBoss(mob);
    }

    /** What this mob asks of this player now: price(...) divided by dealScale of their Sequence gap. */
    public static double price(LivingEntity mob, @Nullable Player player) {
        return Math.max(1, basePrice(mob, player) / dealScale(gap(player, mob)));
    }

    /** Changes what a mob asks of a player (their Pathway, a friendship): given the price so far, returns the new one. */
    @FunctionalInterface
    public interface PriceRule {
        double price(LivingEntity mob, @Nullable Player player, double price);
    }

    /** Changes what one item of a stack is worth to a mob (it wants just that): given its worth, returns the new one. */
    @FunctionalInterface
    public interface WorthRule {
        double worth(ServerPlayer player, LivingEntity mob, ItemStack stack, double worth);
    }

    private static final List<PriceRule> PRICES = new ArrayList<>();
    private static final List<WorthRule> WORTHS = new ArrayList<>();

    public static void addPriceRule(PriceRule rule) { PRICES.add(rule); }

    public static void addWorthRule(WorthRule rule) { WORTHS.add(rule); }

    /** What one item of the stack is worth to this mob, offered by this player (ItemWorth, then every WorthRule). */
    public static double worthTo(ServerPlayer player, LivingEntity mob, ItemStack stack) {
        double worth = ItemWorth.perItem(stack);
        for (WorthRule rule : WORTHS) worth = rule.worth(player, mob, stack, worth);
        return worth;
    }

    /** What this mob asks of this player before the Sequence gap. */
    public static double basePrice(LivingEntity mob, @Nullable Player player) {
        boolean hostile = mob instanceof Enemy;
        boolean angry = player != null && mob instanceof Mob m && m.getTarget() == player;
        int sequence = BeyonderMobs.sequence(mob);
        int refusals = player == null ? 0 : ContractStore.refusals(mob, player.getUUID());
        int kept = player == null ? 0 : ContractStore.keptWith(mob, player.getUUID());
        double price = price(mob.getMaxHealth(), hostile, angry, sequence, isBoss(mob), refusals, kept);
        for (PriceRule rule : PRICES) price = rule.price(mob, player, price);
        return Math.max(1, price);
    }

    /** price with every fact given (pure). 'sequence' -1 for a mob that is no Beyonder. */
    public static double price(float maxHealth, boolean hostile, boolean angry, int sequence, boolean boss,
                               int refusals, int keptBefore) {
        double price = ChaosMistTuning.PRICE_BASE + maxHealth * ChaosMistTuning.PRICE_PER_HEALTH;
        if (hostile) price += ChaosMistTuning.PRICE_HOSTILE;
        if (angry) price += ChaosMistTuning.PRICE_ANGRY;
        if (sequence >= 0) {
            int step = 10 - Math.clamp(sequence, 0, 9);
            price += ChaosMistTuning.PRICE_PER_SEQUENCE_STEP * step * step;
        }
        if (boss) price *= ChaosMistTuning.PRICE_BOSS_SCALE;
        price *= 1 + ChaosMistTuning.STUBBORN_PRICE_RISE * Math.clamp(refusals, 0, ChaosMistTuning.STUBBORN_MAX_STACKS);
        if (keptBefore > 0) price *= Math.pow(ChaosMistTuning.TRUST_DISCOUNT, Math.min(keptBefore, ChaosMistTuning.TRUST_MAX_STACKS));
        return Math.max(1, price);
    }

    // =========================
    // Deciding an offer (pure)
    // =========================

    /** CAUGHT: a swindle by a mob that is not above the player failed; it is punished and bound free (round 2). */
    public enum Result { DEAL, REFUSED, SWINDLED, CAUGHT }

    /** Why an offer was refused (null for a deal). */
    public enum Refusal {
        WORTHLESS("It has no use for that."),
        TOO_LITTLE("It scoffs at the offer."),
        HAGGLED("It thinks it over, and refuses."),
        BOSS("It will not be bought."),
        BURNED("It remembers the deal you broke."),
        TAKEN("It is bound to someone else."),
        NOT_FOR_SALE("The mist will not broker that.");

        public final String message;

        Refusal(String message) {
            this.message = message;
        }
    }

    /**
     * The terms an offer comes to. 'taken': items of the stack it takes (0 when refused). 'paid': their worth.
     * 'kind' and 'ticks': the deal (when result is DEAL). 'hiddenCost': a swindler's hidden cost came with it.
     */
    public record Terms(Result result, @Nullable Refusal refusal, Contract.@Nullable Kind kind, int ticks, int taken,
                        double paid, double price, boolean hiddenCost) {
        public static Terms refused(Refusal why, double price) {
            return new Terms(Result.REFUSED, why, null, 0, 0, 0, price, false);
        }

        /** A deal is made: a fair one, a crooked one with a hidden cost, or a caught swindler bound free. */
        public boolean deal() {
            return result == Result.DEAL || result == Result.CAUGHT;
        }
    }

    /** The random numbers an offer uses (each 0..1), so a test can choose them. */
    public record Rolls(double accept, double swindle, double swindleKind) {
        public static Rolls of(RandomSource random) {
            return new Rolls(random.nextDouble(), random.nextDouble(), random.nextDouble());
        }

        /** No luck either way: always accepted when it may be, never swindled. */
        public static final Rolls FAIR = new Rolls(0, 1, 1);
    }

    /**
     * Decides an offer of 'have' items worth 'perItem' each to a mob asking 'price'. 'boss' mostly refuses, 'canFight'
     * may be hired, 'hireRoom' false when the player already has HIRE_CAP hired mobs.
     */
    public static Terms decide(double perItem, int have, double price, boolean boss, boolean canFight, boolean hireRoom,
                               Rolls rolls) {
        return decide(perItem, have, price, boss, canFight, hireRoom, rolls, Standing.UNKNOWN);
    }

    /** decide(...) where the player stands so against the mob (round 2: the Sequence gap). 'price' is already scaled. */
    public static Terms decide(double perItem, int have, double price, boolean boss, boolean canFight, boolean hireRoom,
                               Rolls rolls, Standing standing) {
        if (perItem <= 0 || have <= 0) return Terms.refused(Refusal.WORTHLESS, price);
        double scale = standing.scale();
        double ratio = perItem * have / price;
        if (boss) {
            double least = ChaosMistTuning.BOSS_MIN_RATIO / scale;
            double accept = Math.min(1, ChaosMistTuning.BOSS_ACCEPT_CHANCE * scale);
            if (ratio < least || rolls.accept() >= accept) return Terms.refused(Refusal.BOSS, price);
        } else {
            double floor = acceptFloor(standing.gap());
            if (ratio < floor) return Terms.refused(Refusal.TOO_LITTLE, price);
            if (ratio < 1 && rolls.accept() >= acceptChance(ratio, standing.gap()))
                return Terms.refused(Refusal.HAGGLED, price);
        }

        // it takes what it wants, no more
        double wanted = Math.min(ratio, ChaosMistTuning.MAX_USEFUL_RATIO) * price;
        int taken = ItemWorth.countFor(perItem, have, wanted);
        double paid = taken * perItem;
        double paidRatio = paid / price;

        Contract.Kind kind;
        if (paidRatio >= ChaosMistTuning.HIRE_RATIO && canFight && !boss && hireRoom) kind = Contract.Kind.HIRE;
        else if (paidRatio >= ChaosMistTuning.TRUCE_RATIO) kind = Contract.Kind.TRUCE;
        else kind = Contract.Kind.BRIBE;
        int ticks = scaledTerm(term(kind, paidRatio), scale);

        if (rolls.swindle() < swindleChance(standing.gap())) {
            if (!standing.mobHigher()) {
                // caught: not above you, it cannot cheat you. You keep everything; it is bound free (round 2).
                Contract.Kind bound = canFight && !boss && hireRoom ? Contract.Kind.HIRE : Contract.Kind.TRUCE;
                int boundTicks = Math.max(ticks, scaledTerm(term(bound, threshold(bound)), scale));
                return new Terms(Result.CAUGHT, null, bound, boundTicks, 0, Math.max(paid, price), price, false);
            }
            if (rolls.swindleKind() < ChaosMistTuning.SWINDLE_TAKE_SHARE)
                return new Terms(Result.SWINDLED, null, null, 0, taken, paid, price, false);
            return new Terms(Result.DEAL, null, kind, ticks, taken, paid, price, true);
        }
        return new Terms(Result.DEAL, null, kind, ticks, taken, paid, price, false);
    }

    /** Below this share of its (scaled) price it refuses outright: ACCEPT_FLOOR / dealScale, within the tuning's bounds. */
    public static double acceptFloor(int gap) {
        return Math.clamp(ChaosMistTuning.ACCEPT_FLOOR / dealScale(gap), ChaosMistTuning.DEAL_FLOOR_MIN,
                ChaosMistTuning.DEAL_FLOOR_MAX);
    }

    /** The odds it takes a haggled offer (ratio below 1): its odds to refuse are divided by dealScale. */
    public static double acceptChance(double ratio, int gap) {
        if (ratio >= 1) return 1;
        double floor = acceptFloor(gap);
        if (ratio < floor) return 0;
        double fair = (ratio - floor) / (1 - floor);
        return Math.clamp(1 - (1 - fair) / dealScale(gap), 0, 1);
    }

    /** The share of deals that are crooked: SWINDLE_CHANCE / dealScale, never above DEAL_SWINDLE_MAX. */
    public static double swindleChance(int gap) {
        return Math.clamp(ChaosMistTuning.SWINDLE_CHANCE / dealScale(gap), 0, ChaosMistTuning.DEAL_SWINDLE_MAX);
    }

    /** A term scaled by the gap, at least a second. */
    static int scaledTerm(int ticks, double scale) {
        return Math.max(20, (int) Math.round(ticks * scale));
    }

    /** Paid/price at which a deal of this kind starts. */
    static double threshold(Contract.Kind kind) {
        return switch (kind) {
            case HIRE -> ChaosMistTuning.HIRE_RATIO;
            case TRUCE -> ChaosMistTuning.TRUCE_RATIO;
            case BRIBE -> 1.0;
        };
    }

    /** The term of a deal of this kind bought at paid/price = 'ratio': longer the more over its threshold. */
    public static int term(Contract.Kind kind, double ratio) {
        double threshold = threshold(kind);
        int base = switch (kind) {
            case HIRE -> ChaosMistTuning.HIRE_SECONDS;
            case TRUCE -> ChaosMistTuning.TRUCE_SECONDS;
            case BRIBE -> ChaosMistTuning.BRIBE_SECONDS;
        };
        double scale = Math.clamp(ratio / threshold, ChaosMistTuning.TERM_MIN_SCALE, ChaosMistTuning.TERM_MAX_SCALE);
        return Math.max(20, (int) Math.round(base * 20 * scale));
    }

    // =========================
    // Making an offer
    // =========================

    /** What an offer came to, for the caller's messages and effects. 'contract' is the deal made or renewed (or null). */
    public record Offer(Terms terms, @Nullable Contract contract, boolean renewed) {
        public boolean deal() {
            return terms.deal() && contract != null;
        }
    }

    /** Offers the stack (the item in the player's other hand) to the mob, with the player's own luck. */
    public static Offer offer(ServerPlayer player, Mob mob, ItemStack stack) {
        return offer(player, mob, stack, Rolls.of(player.getRandom()));
    }

    /**
     * Offers the stack to the mob with these rolls: decides, takes what it takes from the stack, makes (or renews) the
     * deal, binds the mob, pays Gray, and runs the swindle. Tells the player nothing (UnderTheTable says it).
     */
    public static Offer offer(ServerPlayer player, Mob mob, ItemStack stack, Rolls rolls) {
        return offer(player, mob, stack, rolls, null);
    }

    /**
     * offer(...) at this standing (null: the real Sequence gap). A test gives Standing.of(-1) for a mob above the
     * player (it may swindle) or Standing.of(5) for one far below. The price is scaled by the standing's gap too.
     */
    public static Offer offer(ServerPlayer player, Mob mob, ItemStack stack, Rolls rolls, @Nullable Standing standing) {
        ServerLevel sl = (ServerLevel) player.level();
        if (standing == null) standing = Standing.of(gap(player, mob));
        int gap = standing.gap();
        double price = Math.max(1, basePrice(mob, player) / standing.scale());
        if (!ItemWorth.tradeable(stack)) return new Offer(Terms.refused(stack.isEmpty() ? Refusal.WORTHLESS : Refusal.NOT_FOR_SALE, price), null, false);
        if (!mob.isAlive()) return new Offer(Terms.refused(Refusal.WORTHLESS, price), null, false);
        UUID party = partyOf(mob);
        UUID holder = Marionette.masterId(mob);
        if ((party != null && !party.equals(player.getUUID())) || (holder != null && !holder.equals(player.getUUID())))
            return new Offer(Terms.refused(Refusal.TAKEN, price), null, false);
        if (ContractStore.burned(mob, player.getUUID())) return new Offer(Terms.refused(Refusal.BURNED, price), null, false);

        Contract existing = with(player, mob);
        boolean hireRoom = (existing != null && existing.kind() == Contract.Kind.HIRE) || hired(player) < ChaosMistTuning.HIRE_CAP;
        Terms terms = decide(worthTo(player, mob, stack), stack.getCount(), price, isBoss(mob), canFight(mob), hireRoom, rolls,
                standing);

        if (terms.result() == Result.REFUSED) {
            ContractStore.noteRefusal(mob, player.getUUID());
            return new Offer(terms, null, false);
        }
        boolean caught = terms.result() == Result.CAUGHT;
        if (caught) punishSwindler(player, mob);                    // before the deal binds it, so the hurt is no breach
        stack.shrink(terms.taken());
        player.getInventory().setChanged();

        if (terms.result() == Result.SWINDLED) {
            swindled(player, mob, true);
            return new Offer(terms, null, false);
        }
        if (terms.hiddenCost()) swindled(player, mob, false);
        ContractStore.forgetRefusals(mob, player.getUUID());

        long now = sl.getGameTime();
        Contract contract;
        boolean renewed = existing != null;
        if (renewed) {
            long until = Math.max(existing.until(), now) + terms.ticks();
            Contract.Kind kind = existing.kind() == Contract.Kind.HIRE || terms.kind() != Contract.Kind.HIRE ? existing.kind() : Contract.Kind.HIRE;
            contract = existing.renewed(until, terms.paid(), terms.price());
            if (kind != existing.kind()) contract = contract.as(kind);
            if (contract.until() - now > ChaosMistTuning.TERM_MAX_TICKS) contract = contract.renewed(now + ChaosMistTuning.TERM_MAX_TICKS, 0, terms.price());
            ContractStore.put(player, contract);
        } else {
            contract = Contract.open(player.getUUID(), mob.getUUID(), mob.getDisplayName().getString(), terms.kind(),
                    terms.paid(), terms.price(), now, terms.ticks(), terms.hiddenCost());
            ContractStore.put(player, contract);
        }
        if (!bindMob(player, mob, contract, existing, gap)) {
            // a hire the strings would not take (a Decree, a cap): it stays a truce instead
            contract = ContractStore.update(player, contract.id(), c -> c.as(Contract.Kind.TRUCE));
            if (contract == null) return new Offer(terms, null, false);
            bindMob(player, mob, contract, null, gap);
        }
        if (caught) Guilt.mark(mob, player, ChaosMistTuning.DEAL_CAUGHT_GUILT);
        gray(player, ChaosMistTuning.GRAY_PER_DEAL + (caught ? ChaosMistTuning.DEAL_CAUGHT_GRAY : 0));
        fire(MADE, player, contract);
        if (caught) for (CaughtListener listener : CAUGHT) listener.caught(player, mob, contract);
        return new Offer(terms, contract, renewed);
    }

    /** Puts the deal on the mob: the bound tag, and what each kind does. False when a hire could not be taken. */
    private static boolean bindMob(ServerPlayer player, Mob mob, Contract contract, @Nullable Contract before, int gap) {
        int ticks = contract.ticksLeft(player.level().getGameTime());
        if (contract.kind() == Contract.Kind.HIRE) {
            if (!Marionette.controlInGroup(mob, player, ticks + ChaosMistTuning.HIRE_SLACK_TICKS, HIRE_GROUP, ChaosMistTuning.HIRE_CAP))
                return false;
            strengthenHire(mob, ticks, gap);
        } else {
            if (mob.getTarget() == player) mob.setTarget(null);
            Forgotten.apply(mob, player, ticks);
            if (contract.kind() == Contract.Kind.BRIBE && (before == null || before.kind() != Contract.Kind.BRIBE))
                Fear.apply(mob, player, ChaosMistTuning.BRIBE_WALK_TICKS);
        }
        ContractStore.bind(mob, contract);
        return true;
    }

    /** Strength amplifier a hire gets at this gap (-1 = none): one more every DEAL_HIRE_STRENGTH_EVERY Sequences above. */
    public static int hireStrength(int gap) {
        if (ChaosMistTuning.DEAL_HIRE_STRENGTH_EVERY <= 0 || gap < ChaosMistTuning.DEAL_HIRE_STRENGTH_EVERY) return -1;
        return Math.min(ChaosMistTuning.DEAL_HIRE_STRENGTH_MAX_AMPLIFIER, gap / ChaosMistTuning.DEAL_HIRE_STRENGTH_EVERY - 1);
    }

    /** True when a hire at this gap also gets Resistance I. */
    public static boolean hireResists(int gap) {
        return gap >= ChaosMistTuning.DEAL_HIRE_RESISTANCE_GAP;
    }

    /** A hire bought by one far above it fights harder: Strength (and Resistance) for its term. */
    private static void strengthenHire(Mob mob, int ticks, int gap) {
        int strength = hireStrength(gap);
        if (strength >= 0) mob.addEffect(new MobEffectInstance(MobEffects.STRENGTH, ticks, strength, false, true));
        if (hireResists(gap)) mob.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, ticks, 0, false, true));
    }

    /**
     * A swindler that is not above the player is caught: hurt (never killed by it). It is marked guilty once it is bound
     * (in offer), so the Words of Order and Indictment, which leave your deal partners alone, see it bound.
     */
    private static void punishSwindler(ServerPlayer player, Mob mob) {
        ServerLevel sl = (ServerLevel) player.level();
        float hurt = Math.min(mob.getHealth() - 1, mob.getMaxHealth() * (float) ChaosMistTuning.DEAL_CAUGHT_HEALTH_SHARE);
        if (hurt > 0) {
            mob.invulnerableTime = 0;
            mob.hurtServer(sl, ContractBreach.source(sl), hurt);    // no attacker: it is the deal's shadows, not a hit of yours
        }
    }

    /** How many mobs the player has hired now (open HIRE deals). */
    public static int hired(Player player) {
        int count = 0;
        for (Contract contract : open(player)) if (contract.kind() == Contract.Kind.HIRE) count++;
        return count;
    }

    private static void swindled(ServerPlayer player, Mob mob, boolean tookEverything) {
        if (!tookEverything) FortuneBars.add(player, FortuneBars.Bar.HEX, ChaosMistTuning.SWINDLE_HEX);
        Guilt.mark(mob, player, ChaosMistTuning.SWINDLE_GUILT);       // a cheat is guilty in the mist's eyes (part 4)
        for (SwindleListener listener : SWINDLED) listener.swindled(player, mob, tookEverything);
    }

    // =========================
    // Ending deals
    // =========================

    /** Closes the deal: unbinds the mob (if it is here), saves it to the history and tells the listeners. */
    private static Contract end(ServerPlayer player, Contract contract, Contract.State state) {
        ServerLevel sl = (ServerLevel) player.level();
        Contract closed = contract.closed(state, sl.getGameTime());
        ContractStore.close(player, closed);
        if (sl.getEntity(contract.mob()) instanceof Mob mob) {
            ContractStore.Bound bound = ContractStore.bound(mob);
            if (bound != null && bound.id().equals(contract.id())) ContractStore.unbind(mob);
            if (contract.kind() == Contract.Kind.HIRE && Marionette.isMarionetteOf(mob, player)
                    && HIRE_GROUP.equals(Marionette.groupOf(mob))) Marionette.release(mob);
            if (state == Contract.State.KEPT) ContractStore.noteKept(mob, player.getUUID());
        }
        fire(ENDED, player, closed);
        return closed;
    }

    /** The deal ran its term: kept. Pays GRAY_PER_KEPT. Returns the closed contract. */
    public static Contract keep(ServerPlayer player, Contract contract) {
        Contract closed = end(player, contract, Contract.State.KEPT);
        gray(player, ChaosMistTuning.GRAY_PER_DEAL_KEPT);
        fire(KEPT, player, closed);
        return closed;
    }

    /** Ends a deal early from the Gray Ledger: a fair end, no breach and no Gray. False when there is no such open deal. */
    public static boolean cancel(ServerPlayer player, UUID id) {
        Contract contract = ContractStore.find(player, id);
        if (contract == null) return false;
        end(player, contract, Contract.State.CANCELLED);
        return true;
    }

    /** The other party is gone (died to someone else, or lost) before its term: void, no Gray. */
    public static void voidDeal(ServerPlayer player, Contract contract) {
        end(player, contract, Contract.State.VOID);
    }

    /**
     * The player hit a mob they had a deal with: the deal breaks and the shadows of the deal punish them (downside 1).
     * Returns the broken contract, or null when they had no deal with it. Creative and spectator players lose the deal
     * but are spared the punishment.
     */
    public static @Nullable Contract breach(ServerPlayer player, Mob mob) {
        Contract contract = with(player, mob);
        if (contract == null) {
            // the mob still thinks it is bound to them (the player's side was lost): free it all the same
            if (isBound(player, mob)) ContractStore.unbind(mob);
            return null;
        }
        Contract closed = end(player, contract, Contract.State.BROKEN);
        ContractStore.burn(mob, player.getUUID(), ChaosMistTuning.BURNED_TICKS);
        Taunt.apply(mob, player, ChaosMistTuning.BREACH_ANGER_TICKS);
        if (!player.isCreative() && !player.isSpectator()) ContractBreach.punish(player, mob);
        gray(player, -ChaosMistTuning.BREACH_GRAY_LOSS);
        fire(BROKEN, player, closed);
        return closed;
    }

    /** Once a second: open deals whose term is over are kept. Called from ContractEvents. */
    static void checkTerms(ServerPlayer player) {
        long now = player.level().getGameTime();
        for (Contract contract : open(player)) {
            if (contract.due(now)) keep(player, contract);
        }
    }

    // =========================
    // Gray
    // =========================

    /** Adds Gray for a deal (GrayBar.add scales it by the sphere's rate: nothing without it); negative spends. */
    static void gray(ServerPlayer player, double amount) {
        if (amount > 0) GrayBar.add(player, amount);
        else if (amount < 0) GrayBar.spend(player, -amount);
    }
}
