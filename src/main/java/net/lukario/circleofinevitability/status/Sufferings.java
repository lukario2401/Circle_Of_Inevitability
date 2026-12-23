package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Casts;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Sufferings: a ledger of the great hurts a player survived (what it was, how deep, who did it, and the ability itself
 * when it was one), so that it can be given back. Only players something asks for are written down:
 *
 *   Sufferings.recordFor(player -> ...);      // whose hurts are kept (the Eternal Aeon Pathway's Sufferer: Sequence 3 and up)
 *   Sufferings.of(player)                     // deepest first
 *   Sufferings.use(player, suffering)         // one of its uses spent; gone after USES
 *   Sufferings.clear(player)
 *
 * A hit counts when it takes at least SHARE of the player's max health and they live through it. The DEEPEST deepest
 * are kept. Kept in memory: a restart forgets them (a death does not).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Sufferings {

    public static float SHARE = 0.10f;
    public static int DEEPEST = 9;
    public static int USES = 3;

    /** What kind of hurt it was: Reenactment reproduces it by its kind when it was no ability. */
    public enum Kind { EXPLOSION, FALL, FIRE, DROWNING, FREEZING, LIGHTNING, WITHER, MAGIC, PROJECTILE, BLOW }

    public static final class Suffering {
        public final Kind kind;
        public final float amount;
        public final String from;
        public final EntityType<?> fromType;
        public final Casts.Cast cast;
        public final long time;
        int used;

        Suffering(Kind kind, float amount, String from, EntityType<?> fromType, Casts.Cast cast, long time) {
            this.kind = kind;
            this.amount = amount;
            this.from = from;
            this.fromType = fromType;
            this.cast = cast;
            this.time = time;
        }

        public int usesLeft() { return USES - used; }

        /** The same hurt, reproduced by its kind only (not recast as an ability). */
        public Suffering byKind() {
            return new Suffering(kind, amount, from, fromType, null, time);
        }

        public String describe() {
            String what = cast != null ? cast.name() : switch (kind) {
                case EXPLOSION -> "An explosion";
                case FALL -> "A fall";
                case FIRE -> "Fire";
                case DROWNING -> "Drowning";
                case FREEZING -> "Freezing";
                case LIGHTNING -> "Lightning";
                case WITHER -> "Withering";
                case MAGIC -> "A curse";
                case PROJECTILE -> "A shot";
                case BLOW -> "A blow";
            };
            return what + ", " + Math.round(amount) + " damage" + (from.isEmpty() ? "" : ", from " + from);
        }
    }

    private static final Map<UUID, List<Suffering>> LEDGER = new HashMap<>();
    private static final List<Predicate<Player>> RECORDERS = new ArrayList<>();

    private Sufferings() {}

    public static void recordFor(Predicate<Player> who) {
        RECORDERS.add(who);
    }

    public static List<Suffering> of(Player player) {
        return List.copyOf(LEDGER.getOrDefault(player.getUUID(), List.of()));
    }

    public static boolean use(Player player, Suffering suffering) {
        List<Suffering> all = LEDGER.get(player.getUUID());
        if (all == null || !all.contains(suffering)) return false;
        suffering.used++;
        if (suffering.used >= USES) all.remove(suffering);
        return true;
    }

    public static void clear(Player player) {
        LEDGER.remove(player.getUUID());
    }

    /** Writes one down by hand (a test, an ability that counts something as suffered). */
    public static void write(Player player, Kind kind, float amount, String from, EntityType<?> fromType, Casts.Cast cast) {
        List<Suffering> all = LEDGER.computeIfAbsent(player.getUUID(), id -> new ArrayList<>());
        all.add(new Suffering(kind, amount, from, fromType, cast, player.level().getGameTime()));
        all.sort(Comparator.comparingDouble((Suffering s) -> s.amount).reversed());
        while (all.size() > DEEPEST) all.removeLast();
    }

    public static Kind kindOf(DamageSource source) {
        if (source.is(DamageTypeTags.IS_EXPLOSION)) return Kind.EXPLOSION;
        if (source.is(DamageTypeTags.IS_FALL)) return Kind.FALL;
        if (source.is(DamageTypeTags.IS_FIRE)) return Kind.FIRE;
        if (source.is(DamageTypeTags.IS_DROWNING)) return Kind.DROWNING;
        if (source.is(DamageTypeTags.IS_FREEZING)) return Kind.FREEZING;
        if (source.is(DamageTypeTags.IS_LIGHTNING)) return Kind.LIGHTNING;
        if (source.is(DamageTypes.WITHER) || source.is(DamageTypes.WITHER_SKULL)) return Kind.WITHER;
        if (source.is(DamageTypeTags.IS_PROJECTILE)) return Kind.PROJECTILE;
        if (source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC)) return Kind.MAGIC;
        return Kind.BLOW;
    }

    @SubscribeEvent
    public static void onSufferingDamage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) return;
        float amount = event.getAmount();
        if (amount < player.getMaxHealth() * SHARE || player.getHealth() - amount <= 0) return;
        boolean wanted = false;
        for (Predicate<Player> who : RECORDERS) if (who.test(player)) { wanted = true; break; }
        if (!wanted) return;
        DamageSource source = event.getSource();
        LivingEntity attacker = source.getEntity() instanceof LivingEntity living ? living : null;
        Casts.Cast cast = null;
        if (attacker != null && source.getDirectEntity() != attacker) {
            Casts.Cast last = Casts.last(attacker);
            if (last != null && player.level().getGameTime() - last.time() <= 60) cast = last;
        }
        write(player, kindOf(source), amount, attacker == null ? "" : attacker.getName().getString(),
                attacker == null ? null : attacker.getType(), cast);
    }

    @SubscribeEvent
    public static void onSufferingLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LEDGER.remove(event.getEntity().getUUID());
    }
}
