package net.lukario.circleofinevitability.combat;

import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Leaning: where chance decides between two, it can lean to one side. Whoever a rule here names has every such roll made twice
 * and gets the better one; when it is their enemy's roll, the enemy gets the worse one. Between two of them it is an even roll again.
 *
 *   Leaning.addRule(one -> isMine(one));                                 // once, in a static block or a setUp
 *   if (Leaning.comes(victim.getRandom(), 0.2, victim, attacker)) ...    // a miss: good for the victim, bad for the attacker
 *   double roll = Leaning.roll(random, speaker, hearer);                 // 0 to 1, high is good for the first of the two
 *   Leaning.odds(0.2, victim, attacker)                                  // what the chance really is: 0.36, 0.04 or 0.2
 *
 * Without anyone it leans to, it is one plain roll. It bends no chance that is only about one creature (loot, a mishap that finds
 * somebody by itself) and changes nothing that is sure: 0 stays 0 and 1 stays 1. 'bad' may be null when nobody loses by it.
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
public final class Leaning {

    private static final List<Predicate<LivingEntity>> RULES = new ArrayList<>();

    private Leaning() {}

    /** Chance leans to whoever this names. */
    public static void addRule(Predicate<LivingEntity> rule) {
        RULES.add(rule);
    }

    public static boolean leansTo(@Nullable Entity one) {
        if (!(one instanceof LivingEntity living)) return false;
        for (Predicate<LivingEntity> rule : RULES) if (rule.test(living)) return true;
        return false;
    }

    /** True with this chance: something that is good for one of them and bad for the other. */
    public static boolean comes(RandomSource random, double chance, @Nullable Entity good, @Nullable Entity bad) {
        return chance > 0 && (chance >= 1 || roll(random, good, bad) >= 1 - chance);
    }

    /** 0 to 1; the higher, the better for 'good'. */
    public static double roll(RandomSource random, @Nullable Entity good, @Nullable Entity bad) {
        double roll = random.nextDouble();
        int side = side(good, bad);
        return side == 0 ? roll : side > 0 ? Math.max(roll, random.nextDouble()) : Math.min(roll, random.nextDouble());
    }

    /** What this chance comes to between these two. */
    public static double odds(double chance, @Nullable Entity good, @Nullable Entity bad) {
        double sure = Math.clamp(chance, 0, 1);
        int side = side(good, bad);
        return side == 0 ? sure : side > 0 ? 1 - (1 - sure) * (1 - sure) : sure * sure;
    }

    private static int side(@Nullable Entity good, @Nullable Entity bad) {
        return RULES.isEmpty() || good == bad ? 0 : Boolean.compare(leansTo(good), leansTo(bad));
    }
}
