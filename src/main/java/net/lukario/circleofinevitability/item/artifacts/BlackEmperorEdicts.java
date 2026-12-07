package net.lukario.circleofinevitability.item.artifacts;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.prince_of_abolition.PrinceOfAbolitionMarks;
import net.lukario.circleofinevitability.combat.Rewind;
import net.lukario.circleofinevitability.combat.Seize;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.FallenCourtier;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquePower;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Valuables;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.Disarm;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The crown's edicts: cast powers of its own beyond Abolish a Rule and Write the Law (BlackEmperorPowers), drawn from
 * the Black Emperor Pathway's Sequences (Briber, Earl of the Fallen, Frenzied Mage, Duke of Entropy, Prince of
 * Abolition, Black Emperor). They sit in the crown's picker (sneak + R) with the rest; each says its price and
 * gate there. All numbers are here; their looks are BlackEmperorFx (the "Edicts" part).
 *
 *  Bribe Death (Seq 2, Briber)          pay a mob's life in coins and it dies; a boss costs BOSS_MARKUP times as
 *                                       much; a player's life is not for sale, they lose PLAYER_SHARE of it instead.
 *  Annulment (Seq 1, Prince)            what happened to you in the last ANNUL_SECONDS is undone (combat/Rewind).
 *  The Loyal Court (Seq 4, Earl)        courtiers who fight for you for COURT_TICKS, more and higher ranks the
 *                                       deeper the Disorder, at the Fallen Court's own prices.
 *  Usurp (Seq 3, Frenzied Mage)         take a target's helpful effects and USURP_SHARE of its armor and attack for
 *                                       USURP_TICKS (combat/Seize).
 *  Redefine (Seq 1, Prince)             the target is redefined as nobody: it drops what it holds, cannot pick
 *                                       anything up nor use abilities for REDEFINE_TICKS (status/Disarm, AbilityLock).
 *  Pour Out Disorder (Seq 0, Emperor)   your Disorder bursts out round you: Disorder / POUR_DIVISOR damage, the
 *                                       hit are Disordered, and the meter falls to POUR_KEEP of what it was.
 *
 * A NEW EDICT: write it as a UniquePower.of(...) below, add it to ALL, and draw its icon in
 * tools/model_gen/black_emperor/edicts.py (its id there is the part after "black_emperor/").
 */
public final class BlackEmperorEdicts {
    public static final double AIM_RANGE = 24, USURP_RANGE = 16, REDEFINE_RANGE = 16, POUR_RADIUS = 8;
    public static final float BRIBE_HEALTH_PER_COIN = 4, BOSS_HEALTH = 150, BOSS_MARKUP = 5, PLAYER_SHARE = .5f;
    public static final int ANNUL_SECONDS = 5;
    public static final int COURT_TICKS = 20 * 60;
    /** Courtiers of the Loyal Court by Disorder level (Order, Loophole, Corruption, Anarchy), by rank. */
    public static final int[][] COURT_RANKS = {{FallenCourtier.BARBARIAN, FallenCourtier.BARBARIAN},
            {FallenCourtier.BARBARIAN, FallenCourtier.LAWYER},
            {FallenCourtier.BARBARIAN, FallenCourtier.LAWYER, FallenCourtier.BRIBER},
            {FallenCourtier.BARBARIAN, FallenCourtier.LAWYER, FallenCourtier.BRIBER, FallenCourtier.EARL}};
    public static final double USURP_SHARE = .5, USURP_ARMOR_CAP = 10, USURP_ATTACK_CAP = 8;
    public static final int USURP_TICKS = 20 * 20, REDEFINE_TICKS = 20 * 10, POUR_DISORDERED_TICKS = 20 * 5;
    public static final double POUR_DIVISOR = 4, POUR_KEEP = .5;

    private BlackEmperorEdicts() {}

    private static Uniqueness crown() { return BlackEmperor.UNIQUENESS; }

    // =====================================================================================
    // Bribe Death
    // =====================================================================================

    public static final UniquePower BRIBE_DEATH = UniquePower.of("black_emperor/bribe_death", "Bribe Death",
            "black_emperor/bribe_death", 2, 20 * 30,
            "Pay a mob's life in coins (one per " + (int) BRIBE_HEALTH_PER_COIN + " health it has left) and it dies on the spot. "
                    + "A boss costs " + (int) BOSS_MARKUP + "x as much. A player's life is not for sale: they lose half of it instead.",
            BlackEmperorEdicts::bribeDeath);

    /** What 'target's life costs now, in coins. */
    public static int lifePrice(LivingEntity target) {
        float life = target.getHealth() + target.getAbsorptionAmount();
        int price = Math.max(1, (int) Math.ceil(life / BRIBE_HEALTH_PER_COIN));
        return target.getMaxHealth() > BOSS_HEALTH ? Math.round(price * BOSS_MARKUP) : price;
    }

    static boolean bribeDeath(ServerPlayer player, ServerLevel level) {
        LivingEntity target = Spells.aimEnemy(player, level, AIM_RANGE);
        if (target == null) return false;
        return bribeDeath(player, level, target);
    }

    /** Pays for 'target's death and it dies (a player loses PLAYER_SHARE of their health). False: not paid. */
    public static boolean bribeDeath(ServerPlayer player, ServerLevel level, LivingEntity target) {
        int price = lifePrice(target), carried = Valuables.carried(player);
        if (carried < price) {
            player.sendOverlayMessage(Component.literal(target.getName().getString() + "'s death costs " + price + " coins. You have "
                    + carried + ".").withStyle(ChatFormatting.GOLD));
            return false;
        }
        Valuables.take(player, price);
        BlackEmperorFx.bribeDeath(level, player, target, price);
        if (target instanceof Player) {
            Spells.strikeThrough(player, target, target.getMaxHealth() * PLAYER_SHARE);
        } else {
            Spells.strikeThrough(player, target, target.getHealth() + target.getAbsorptionAmount() + 1000);
            if (target.isAlive()) target.kill(level);
        }
        player.sendOverlayMessage(Component.literal("Death accepts your " + price + " coins.").withStyle(ChatFormatting.GOLD));
        return true;
    }

    // =====================================================================================
    // Annulment
    // =====================================================================================

    public static final UniquePower ANNULMENT = UniquePower.of("black_emperor/annulment", "Annulment",
            "black_emperor/annulment", 1, 20 * 90,
            "Abolish what just happened: your health, hunger, effects, fire and air go back to how they were "
                    + ANNUL_SECONDS + " seconds ago.",
            BlackEmperorEdicts::annul);

    static boolean annul(ServerPlayer player, ServerLevel level) {
        if (Rewind.moment(player, ANNUL_SECONDS) == null) return false;
        float before = player.getHealth();
        if (!Rewind.restore(player, ANNUL_SECONDS)) return false;
        BlackEmperorFx.annulment(level, player, player.getHealth() >= before);
        player.sendOverlayMessage(Component.literal("Annulled: the last " + ANNUL_SECONDS + " seconds never happened to you.")
                .withStyle(ChatFormatting.GOLD));
        return true;
    }

    // =====================================================================================
    // The Loyal Court
    // =====================================================================================

    public static final UniquePower LOYAL_COURT = UniquePower.of("black_emperor/loyal_court", "The Loyal Court",
            "black_emperor/loyal_court", 4, 20 * 90,
            "Pay the Fallen Court and it fights for you for " + COURT_TICKS / 20 + " s: two Barbarians at Order; a Lawyer, a "
                    + "Briber and an Earl join as the Disorder deepens. Casting again sends the last ones away.",
            BlackEmperorEdicts::loyalCourt);

    /** The ranks the Loyal Court sends at this Disorder level. */
    public static int[] courtRanks(int disorderLevel) {
        return COURT_RANKS[Math.clamp(disorderLevel, 0, COURT_RANKS.length - 1)];
    }

    /** What those ranks cost, at the Fallen Court's prices. */
    public static int courtPrice(int[] ranks) {
        int price = 0;
        for (int rank : ranks) price += BlackEmperor.COURT.price(rank);
        return price;
    }

    static boolean loyalCourt(ServerPlayer player, ServerLevel level) {
        int[] ranks = courtRanks(crown().levelAt(crown().corruption(player)));
        int price = courtPrice(ranks), carried = Valuables.carried(player);
        if (carried < price) {
            player.sendOverlayMessage(Component.literal("The Court wants " + price + " coins to serve. You have " + carried + ".")
                    .withStyle(ChatFormatting.GOLD));
            return false;
        }
        Valuables.take(player, price);
        dismissCourt(player, level);
        float yaw = player.getYRot();
        for (int i = 0; i < ranks.length; i++) {
            float around = yaw + 180f + (i - (ranks.length - 1) / 2f) * 50f;         // a half circle behind them
            Vec3 at = Spells.groundNear(player, level, Spells.spotAround(player.position(), around, 2.5), 3);
            if (at == null) at = player.position();
            FallenCourtier.riseLoyal(level, at, ranks[i], player, COURT_TICKS);
        }
        BlackEmperorFx.loyalCourt(level, player);
        player.sendOverlayMessage(Component.literal("The Court kneels: " + ranks.length + " courtiers serve you for "
                + COURT_TICKS / 20 + " s (" + price + " coins).").withStyle(ChatFormatting.GOLD));
        return true;
    }

    /** The player's loyal courtiers still about. */
    public static List<FallenCourtier> loyalCourtiers(ServerPlayer player, ServerLevel level) {
        return level.getEntitiesOfClass(FallenCourtier.class, player.getBoundingBox().inflate(96),
                c -> c.isAlive() && c.loyal() && player.getUUID().equals(c.owner()));
    }

    static void dismissCourt(ServerPlayer player, ServerLevel level) {
        for (FallenCourtier courtier : loyalCourtiers(player, level)) courtier.unmake();
    }

    // =====================================================================================
    // Usurp
    // =====================================================================================

    public static final UniquePower USURP = UniquePower.of("black_emperor/usurp", "Usurp",
            "black_emperor/usurp", 3, 20 * 45,
            "Take what the one you look at has: its helpful effects, and half its armor and attack, yours for "
                    + USURP_TICKS / 20 + " s while it goes without.",
            BlackEmperorEdicts::usurp);

    static boolean usurp(ServerPlayer player, ServerLevel level) {
        LivingEntity target = Spells.aimEnemy(player, level, USURP_RANGE);
        if (target == null) return false;
        int effects = Seize.effects(target, player, USURP_TICKS);
        double armor = Seize.attribute(target, player, Attributes.ARMOR, USURP_SHARE, USURP_ARMOR_CAP, USURP_TICKS, "usurp_armor");
        double attack = Seize.attribute(target, player, Attributes.ATTACK_DAMAGE, USURP_SHARE, USURP_ATTACK_CAP, USURP_TICKS, "usurp_attack");
        BlackEmperorFx.usurp(level, player, target, USURP_TICKS);
        player.sendOverlayMessage(Component.literal("Usurped from " + target.getName().getString() + ": " + effects
                + (effects == 1 ? " effect, " : " effects, ") + fmt(armor) + " armor, " + fmt(attack) + " attack.")
                .withStyle(ChatFormatting.GOLD));
        return true;
    }

    private static String fmt(double value) {
        return value == Math.rint(value) ? String.valueOf((int) value) : String.format(java.util.Locale.ROOT, "%.1f", value);
    }

    // =====================================================================================
    // Redefine
    // =====================================================================================

    public static final UniquePower REDEFINE = UniquePower.of("black_emperor/redefine", "Redefine",
            "black_emperor/redefine", 1, 20 * 40,
            "Redefine the one you look at as nobody: it drops what it holds and for " + REDEFINE_TICKS / 20 + " s cannot pick "
                    + "anything up or use abilities. On a player, their Sequence is abolished for that long.",
            BlackEmperorEdicts::redefine);

    static boolean redefine(ServerPlayer player, ServerLevel level) {
        LivingEntity target = Spells.aimEnemy(player, level, REDEFINE_RANGE);
        if (target == null) return false;
        BlackEmperorFx.redefine(level, player, target, REDEFINE_TICKS);
        Disarm.apply(target, REDEFINE_TICKS);
        AbilityLock.apply(target, REDEFINE_TICKS);
        if (target instanceof ServerPlayer victim)
            victim.sendOverlayMessage(Component.literal("You have been redefined as nobody: no Sequence, nothing in your hands.")
                    .withStyle(ChatFormatting.DARK_PURPLE));
        player.sendOverlayMessage(Component.literal(target.getName().getString() + " is nobody now.").withStyle(ChatFormatting.GOLD));
        return true;
    }

    // =====================================================================================
    // Pour Out Disorder
    // =====================================================================================

    public static final UniquePower POUR_OUT_DISORDER = UniquePower.of("black_emperor/pour_out_disorder", "Pour Out Disorder",
            "black_emperor/pour_out_disorder", 0, 20 * 60,
            "Let your Disorder burst out: everyone hostile within " + (int) POUR_RADIUS + " blocks takes a quarter of your "
                    + "Disorder as damage and is Disordered, and the meter falls by half. Still bound to you.",
            BlackEmperorEdicts::pourOut);

    static boolean pourOut(ServerPlayer player, ServerLevel level) {
        double disorder = crown().corruption(player);
        float damage = (float) (disorder / POUR_DIVISOR);
        BlackEmperorFx.pourOut(level, player, POUR_RADIUS);
        for (LivingEntity enemy : Spells.enemiesAround(player, level, player.position(), POUR_RADIUS)) {
            Spells.strikeThrough(player, enemy, damage);
            if (enemy.isAlive()) PrinceOfAbolitionMarks.put(player, enemy, PrinceOfAbolitionMarks.Kind.DISORDERED, POUR_DISORDERED_TICKS);
        }
        crown().setCorruption(player, disorder * POUR_KEEP);
        player.sendOverlayMessage(Component.literal("Your Disorder pours out: " + (int) disorder + " falls to "
                + (int) (disorder * POUR_KEEP) + ".").withStyle(ChatFormatting.GOLD));
        return true;
    }

    /** Every edict, in the order the crown lists them (it sorts by Sequence). */
    public static final List<UniquePower> ALL = List.of(POUR_OUT_DISORDER, ANNULMENT, REDEFINE, BRIBE_DEATH, USURP, LOYAL_COURT);
}
