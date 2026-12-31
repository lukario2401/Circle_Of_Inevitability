package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobRules;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.DirectedCaster;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.illager.SpellcasterIllager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * HitForecast: what is about to hit someone, how soon, and about how much of them it would take. Threats knows that something comes,
 * Intentions what one creature is up to; this puts the two together and a number on it. For a warning that speaks only of big hits,
 * a ward that raises itself in time, a mob that saves its dodge for the blow that matters:
 *
 *   for (HitForecast.Blow blow : HitForecast.coming(player, sl, 24, 20)) {     // within 24 blocks and 20 ticks, the soonest first
 *       blow.kind()     // SHOT in flight, AIMED (a bow drawn at them), BURST (a creeper), CAST (a power being prepared), STRIKE (hands)
 *       blow.source()   // the shot, or whoever is about to do it        blow.by()   // who is behind it, or null
 *       blow.from()     blow.ticks()                                     // from where, how soon (a guess for all but shots)
 *       blow.damage()   // health it would take, armour and Resistance counted
 *       blow.share(player)                                               // ...as a share of what they have left: 1 kills
 *   }
 *   HitForecast.Blow worst = HitForecast.worst(player, sl, 24, 20);         // the hardest of them, or null
 *
 * HOW HARD, a guess made from what can be seen:
 *   SHOT     an arrow: its speed now x 2, a quarter more when fully drawn. Anything else: SHOTS, by the name of its kind
 *   AIMED    an arrow as a mob (1.6 blocks a tick) or a player (3, fully drawn) shoots it
 *   BURST    the game's own sum for a blast of power 3 at this distance, a quarter of it out of its sight
 *   CAST     what a mob's ability of that Sequence does (MobKit.damage), times what players take of it; an evoker's fangs; a guardian's blow
 *   STRIKE   its attack damage, weapon included
 * Then the difficulty (for a player), armour and Resistance. Enchantments, wards and boons are left out: it is a warning, not a receipt.
 * Something of yours that it cannot know is one line, once, in a static block (before armour; less than 0: not mine to say):
 *
 *   HitForecast.add((kind, source, victim, sl) -> source instanceof MyMeteor ? 40 : -1);
 *
 * STRIKE is a mob that hunts them and is close enough to reach them in that time, in sight or not. A player's swing is never foretold.
 * Somebody who gets no warning at all any more (a mind that does not know what is dangerous):
 *   HitForecast.addUnwarned(one -> isFooled(one));
 *
 * Friends never count, nor whoever cannot attack now (a root on ATTACK). It only looks. Server side.
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
public final class HitForecast {

    /** What an arrow does for each block a tick of its speed, and how much more when it was fully drawn. */
    private static final float ARROW = 2, FULL_DRAW = 1.25f;
    /** Blocks a tick at which a mob and a player shoot. */
    private static final float MOB_SHOOTS = 1.6f, PLAYER_SHOOTS = 3;
    private static final float TRIDENT = 8, FIREBALL = 12, FANGS = 6, UNKNOWN_SHOT = 5;
    /** The power of a creeper's blast (a charged one's is twice that), and what is left of it out of its sight. */
    private static final double CREEPER = 3, UNSEEN = .25;
    /** Threats gives everything but a shot a fixed time; it has to look at least this far to name them all. Their own time is asked here. */
    private static final int THREATS_LOOK = 20;

    /** What a shot of the game does, by the name of its kind; 0 for what does no harm. */
    private static final Map<String, Float> SHOTS = Map.ofEntries(
            Map.entry("trident", TRIDENT), Map.entry("fireball", FIREBALL), Map.entry("small_fireball", 5f), Map.entry("dragon_fireball", 6f),
            Map.entry("wither_skull", 8f), Map.entry("shulker_bullet", 4f), Map.entry("firework_rocket", 7f), Map.entry("llama_spit", 1f),
            Map.entry("splash_potion", 6f), Map.entry("lingering_potion", 3f), Map.entry("wind_charge", 1f), Map.entry("breeze_wind_charge", 1f),
            Map.entry("snowball", 0f), Map.entry("egg", 0f), Map.entry("ender_pearl", 0f), Map.entry("experience_bottle", 0f), Map.entry("fishing_bobber", 0f));
    /** Armour does nothing against these. */
    private static final Set<String> PAST_ARMOUR = Set.of("splash_potion", "lingering_potion");

    public enum Kind { SHOT, AIMED, BURST, CAST, STRIKE }

    /** One hit on its way. 'damage': the health it would take, as far as one can tell. */
    public record Blow(Kind kind, Entity source, Vec3 from, int ticks, float damage) {
        /** Who is behind it: whoever is about to do it, or who shot it. Null: nobody alive. */
        public @Nullable LivingEntity by() {
            return source instanceof Projectile shot ? shot.getOwner() instanceof LivingEntity owner ? owner : null : (LivingEntity) source;
        }

        /** How much of the health this one has left it would take: 1 or more kills. */
        public float share(LivingEntity victim) {
            return damage / Math.max(1f, victim.getHealth() + victim.getAbsorptionAmount());
        }
    }

    /** What this would do before armour; less than 0: not mine to say. */
    @FunctionalInterface
    public interface Rule {
        float damage(Kind kind, Entity source, LivingEntity victim, ServerLevel sl);
    }

    private static final List<Rule> RULES = new CopyOnWriteArrayList<>();

    private HitForecast() {}

    /** Once, in a static block: while it says true, nothing warns this one. */
    public static void addUnwarned(java.util.function.Predicate<LivingEntity> rule) { UNWARNED.add(rule); }

    private static final List<java.util.function.Predicate<LivingEntity>> UNWARNED = new ArrayList<>();

    /** Once, in a static block: asked before the built-in guesses, the newest rule first. */
    public static void add(Rule rule) {
        RULES.addFirst(rule);
    }

    // =========================
    // Looking
    // =========================

    /** Everything about to hit 'who' within 'range' blocks and so many ticks, the soonest first. */
    public static List<Blow> coming(LivingEntity who, ServerLevel sl, double range, int ticks) {
        List<Blow> found = new ArrayList<>();
        for (var rule : UNWARNED) if (rule.test(who)) return found;
        Set<Entity> seen = new HashSet<>();
        for (Threats.Threat threat : Threats.incoming(who, sl, range, Math.max(ticks, THREATS_LOOK))) {
            if (threat.source() instanceof Projectile shot) found.add(blow(Kind.SHOT, shot, shot.position(), threat.ticks(), who, sl));
            else if (threat.source() instanceof LivingEntity one && seen.add(one)) read(found, one, threat, who, sl);
        }
        for (Mob mob : LoseTrack.chasing(who, range)) if (seen.add(mob) && !Spells.isFriend(who, mob)) read(found, mob, null, who, sl);
        found.removeIf(blow -> blow.ticks > ticks);
        found.sort(Comparator.comparingInt(Blow::ticks));
        return found;
    }

    /** The one of them that would take the most, or null when nothing comes. */
    public static @Nullable Blow worst(LivingEntity who, ServerLevel sl, double range, int ticks) {
        Blow worst = null;
        for (Blow blow : coming(who, sl, range, ticks)) if (worst == null || blow.damage > worst.damage) worst = blow;
        return worst;
    }

    /** What this creature is about to do to them, if anything. 'threat': what Threats said of it (null: it only hunts them). */
    private static void read(List<Blow> found, LivingEntity one, Threats.@Nullable Threat threat, LivingEntity who, ServerLevel sl) {
        Intentions.Intent begun = Intentions.begunBy(one, sl);
        if (begun != null && begun.kind() == Intentions.Kind.BURST) {
            found.add(blow(Kind.BURST, one, one.position(), begun.soon(), who, sl));
            return;
        }
        if (Root.has(one, RootRestriction.ATTACK)) return;
        if (threat != null && threat.kind() == Threats.Kind.AIMED) {
            found.add(blow(Kind.AIMED, one, threat.from(), begun != null && begun.kind() == Intentions.Kind.SHOOT ? begun.soon() : threat.ticks(), who, sl));
        } else if (begun != null) {
            if (!begun.means(who) || helps(one)) return;                            // it drinks, or it is somebody else's trouble
            if (begun.kind() == Intentions.Kind.SHOOT) found.add(blow(Kind.AIMED, one, one.getEyePosition(), begun.soon(), who, sl));
            else if (begun.kind() == Intentions.Kind.CAST) found.add(blow(Kind.CAST, one, one.getEyePosition(), begun.soon(), who, sl));
        } else if (one instanceof Mob mob && !(mob instanceof Creeper) && !(mob.getMainHandItem().getItem() instanceof ProjectileWeaponItem)) {
            int ticks = Intentions.untilItStrikes(mob, who);
            if (ticks >= 0) found.add(blow(Kind.STRIKE, mob, mob.getEyePosition(), ticks, who, sl));
        }
    }

    /** What it winds up is a help and no harm. */
    private static boolean helps(LivingEntity one) {
        return one instanceof DirectedCaster directed && directed.preparing() != null && directed.preparing().isSupport();
    }

    private static Blow blow(Kind kind, Entity source, Vec3 from, int ticks, LivingEntity victim, ServerLevel sl) {
        return new Blow(kind, source, from, ticks, damage(kind, source, victim, sl));
    }

    // =========================
    // How hard
    // =========================

    /** About what this would take of the victim's health: the shot itself, or whoever is about to strike, shoot, cast or burst. */
    public static float damage(Kind kind, Entity source, LivingEntity victim, ServerLevel sl) {
        float raw = -1;
        for (Rule rule : RULES) if (raw < 0) raw = rule.damage(kind, source, victim, sl);
        if (raw < 0) raw = guess(kind, source, victim);
        boolean byPlayer = source instanceof Player || source instanceof Projectile shot && shot.getOwner() instanceof Player;
        if (victim instanceof Player && !byPlayer) raw = switch (sl.getDifficulty()) {          // (on Peaceful there is nobody to warn of)
            case EASY -> Math.min(raw / 2 + 1, raw);
            case HARD -> raw * 1.5f;
            default -> raw;
        };
        return softened(victim, raw, kind == Kind.SHOT && PAST_ARMOUR.contains(kindOf(source)));
    }

    private static float guess(Kind kind, Entity source, LivingEntity victim) {
        if (kind == Kind.SHOT) return shot(source);
        if (!(source instanceof LivingEntity one)) return 0;
        return switch (kind) {
            case AIMED -> aimed(one);
            case BURST -> blast(CREEPER, victim.distanceTo(one), one.hasLineOfSight(victim));
            case CAST -> cast(one, victim);
            default -> hands(one);
        };
    }

    private static String kindOf(Entity entity) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath();
    }

    private static float shot(Entity shot) {
        Float known = SHOTS.get(kindOf(shot));
        if (known != null) return known;
        if (shot instanceof AbstractArrow arrow) return (float) arrow.getDeltaMovement().length() * ARROW * (arrow.isCritArrow() ? FULL_DRAW : 1);
        return UNKNOWN_SHOT;
    }

    private static float aimed(LivingEntity one) {
        if (one.level() instanceof ServerLevel sl) {
            Intentions.Intent begun = Intentions.begunBy(one, sl);
            if (begun != null && begun.what().equals("trident")) return TRIDENT;
            if (begun != null && begun.what().equals("fireball")) return FIREBALL;
        }
        return ARROW * (one instanceof Player ? PLAYER_SHOOTS * FULL_DRAW : MOB_SHOOTS);
    }

    /** What a blast of this power does so many blocks from its middle, as the game works it out. */
    public static float blast(double power, double distance, boolean seen) {
        double reach = power * 2, left = (1 - distance / reach) * (seen ? 1 : UNSEEN);
        return left <= 0 ? 0 : (float) ((left * left + left) / 2 * 7 * reach + 1);
    }

    private static float cast(LivingEntity one, LivingEntity victim) {
        int sequence = one instanceof DirectedCaster directed && directed.preparing() != null ? directed.preparing().sequence() : SequenceGap.sequenceOf(one);
        if (sequence >= SequenceGap.NO_PATHWAY) return one instanceof SpellcasterIllager ? FANGS : hands(one);      // (a guardian's beam ends in its blow)
        float all = MobKit.damage(sequence) * (one instanceof DirectedCaster directed ? directed.abilityDamageMultiplier() : 1);
        return victim instanceof Player && !(one instanceof Player) ? all * BeyonderMobRules.DAMAGE_TO_PLAYERS : all;
    }

    private static float hands(LivingEntity one) {
        return one.getAttribute(Attributes.ATTACK_DAMAGE) == null ? 1 : (float) one.getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    /** What armour and Resistance leave of it. */
    private static float softened(LivingEntity victim, float damage, boolean pastArmour) {
        if (damage <= 0) return 0;
        float left = damage;
        if (!pastArmour) {
            float toughness = victim.getAttribute(Attributes.ARMOR_TOUGHNESS) == null ? 0 : (float) victim.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
            left = CombatRules.getDamageAfterAbsorb(victim, left, victim.damageSources().generic(), victim.getArmorValue(), toughness);
        }
        MobEffectInstance resistance = victim.getEffect(MobEffects.RESISTANCE);
        return resistance == null ? left : left * Math.max(0, 1 - .2f * (resistance.getAmplifier() + 1));
    }
}
