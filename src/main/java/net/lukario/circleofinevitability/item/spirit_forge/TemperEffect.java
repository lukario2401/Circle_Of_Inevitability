package net.lukario.circleofinevitability.item.spirit_forge;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.HungerDrain;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.PlayerSet;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.status.Concealment;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

/**
 * What a temper can do, good or bad: the traits and drawbacks that the lines of Tempers.TEMPERS are made of. Each is a
 * small record of its numbers and overrides only the moments it needs. A new one: a record here, then use it in a line
 * there. Traits multiply their numbers by power.trait(), drawbacks by power.drawback().
 */
interface TemperEffect {

    /**
     * How strong it is right now.
     *
     * @param trait     strength of the weapon and its Characteristic (.4 to 1), more with resonance
     * @param drawback  1, less with resonance
     * @param resonance what resonance alone makes of a trait (1 without), for what does not grow with strength
     */
    record Power(float trait, float drawback, float resonance) {
        boolean resonates() { return resonance != 1f; }
    }

    /** A hit landed. The target may be dead by now. */
    default void hit(ServerPlayer player, LivingEntity target, float dealt, Power power) {}
    /** Every tick it is awake in the hand of a living player. */
    default void tick(ServerPlayer player, Power power) {}
    /** Take back what tick gave. */
    default void end(ServerPlayer player) {}
    /** The whole hit is multiplied by this. */
    default float damage(ServerPlayer player, LivingEntity target, Power power) { return 1f; }
    /** More blocks of reach. Server and client. */
    default float reach(Power power) { return 0f; }
    /** The cost of every hit is multiplied by this. */
    default float cost() { return 1f; }

    /** True once every 'ticks' ticks of this player. */
    private static boolean every(ServerPlayer player, int ticks) { return player.tickCount % ticks == 0; }
    private static boolean spared(ServerPlayer player) { return player.isCreative() || player.isSpectator(); }

    // =========================
    // Traits
    // =========================

    /** Hits burn the target for up to 'seconds', never less than 'least'. A longer fire goes on. */
    record SetOnFire(float seconds, float least) implements TemperEffect {
        @Override public void hit(ServerPlayer player, LivingEntity target, float dealt, Power power) {
            if (target.isAlive()) target.igniteForTicks(Math.round(Math.max(least, seconds * power.trait()) * 20f));
        }
    }

    /** Up to 'more' damage (.5 = half again) to those 'whom' accepts. */
    record MoreAgainst(float more, Predicate<LivingEntity> whom) implements TemperEffect {
        @Override public float damage(ServerPlayer player, LivingEntity target, Power power) {
            return whom.test(target) ? 1f + more * power.trait() : 1f;
        }
    }

    /** Up to 'more' damage in pitch black, less the lighter it is where the holder stands. */
    record MoreInTheDark(float more) implements TemperEffect {
        @Override public float damage(ServerPlayer player, LivingEntity target, Power power) {
            return 1f + more * power.trait() * (float) Tempers.darkness.applyAsDouble(player);
        }
    }

    /** Every 'hits'th hit that leaves its target alive calls lightning on it, for up to 'damage'. */
    record Lightning(int hits, float damage) implements TemperEffect {
        private static final PlayerMap<Integer> COUNT = PlayerMap.untilLogout();

        @Override public void hit(ServerPlayer player, LivingEntity target, float dealt, Power power) {
            Integer before = COUNT.get(player);
            int count = (before == null ? 0 : before) + 1;
            if (count < hits || !target.isAlive()) {                            // (a killing blow leaves it for the next one)
                COUNT.put(player, count);
                return;
            }
            COUNT.put(player, 0);
            SpellFx.bolt(player.level(), target.position());
            Spells.strikeStill(player, target, damage * power.trait());        // gets through right after the hit, and does not push again
        }
    }

    /** Up to 'more' damage, and 'reach' blocks more reach at any strength. */
    record Might(float more, float reach) implements TemperEffect {
        @Override public float damage(ServerPlayer player, LivingEntity target, Power power) { return 1f + more * power.trait(); }
        @Override public float reach(Power power) { return reach * power.resonance(); }
    }

    /** Each hit heals up to 'health', never more than it dealt. */
    record Leech(float health) implements TemperEffect {
        @Override public void hit(ServerPlayer player, LivingEntity target, float dealt, Power power) {
            float amount = Math.min(health * power.trait(), dealt);
            if (amount > 0 && player.isAlive()) Healing.apply(player, amount);
        }
    }

    // =========================
    // General shapes: most tempers are one of these with a few numbers
    // =========================

    /** What a hit does to its target, beside the damage. */
    @FunctionalInterface
    interface Blow { void on(ServerPlayer player, LivingEntity target, float dealt, Power power); }

    /** Every 'hits'th hit of this player does it. 'needsTarget': only to a target that is still alive (a killing blow leaves it for the next one). */
    final class Every implements TemperEffect {
        private final int hits;
        private final boolean needsTarget;
        private final Blow what;
        private final PlayerMap<Integer> count = PlayerMap.untilLogout();

        Every(int hits, boolean needsTarget, Blow what) { this.hits = hits; this.needsTarget = needsTarget; this.what = what; }

        @Override public void hit(ServerPlayer player, LivingEntity target, float dealt, Power power) {
            Integer before = count.get(player);
            int now = (before == null ? 0 : before) + 1;
            if (now < hits || needsTarget && !target.isAlive()) {
                count.put(player, now);
                return;
            }
            count.put(player, 0);
            what.on(player, target, dealt, power);
        }
    }

    /** Something done to a living target with every hit. */
    static TemperEffect onHit(Blow what) { return new Every(1, true, what); }

    /** Something done to whoever the hit killed. */
    static TemperEffect onKill(Blow what) {
        return new TemperEffect() {
            @Override public void hit(ServerPlayer player, LivingEntity target, float dealt, Power power) {
                if (!target.isAlive()) what.on(player, target, dealt, power);
            }
        };
    }

    /** What the whole hit is multiplied by. */
    @FunctionalInterface
    interface Factor { float of(ServerPlayer player, LivingEntity target, Power power); }

    static TemperEffect damage(Factor factor) {
        return new TemperEffect() {
            @Override public float damage(ServerPlayer player, LivingEntity target, Power power) { return factor.of(player, target, power); }
        };
    }

    /** Up to 'more' damage while it holds. */
    static TemperEffect moreWhen(float more, BiPredicate<ServerPlayer, LivingEntity> when) {
        return damage((player, target, power) -> when.test(player, target) ? 1f + more * power.trait() : 1f);
    }

    /** 'less' weaker while it holds. */
    static TemperEffect weakerWhen(float less, BiPredicate<ServerPlayer, LivingEntity> when) {
        return damage((player, target, power) -> when.test(player, target) ? 1f - less * power.drawback() : 1f);
    }

    /** A 'chance' that a hit is multiplied by 'by'; resonance makes a good chance better, a bad one rarer. */
    static TemperEffect chance(float chance, float by) {
        return damage((player, target, power) -> {
            float odds = chance * (by > 1 ? power.trait() : power.drawback());
            return Tempers.roll.test(player.getRandom(), odds) ? by : 1f;
        });
    }

    /** Something that happens to the holder every 'ticks' ticks it is awake in their hand. Never in creative. */
    static TemperEffect now(int ticks, BiConsumer<ServerPlayer, Power> what) {
        return new TemperEffect() {
            @Override public void tick(ServerPlayer player, Power power) {
                if (every(player, ticks) && !spared(player)) what.accept(player, power);
            }
        };
    }

    /** An attribute of the holder changed by 'amount' while it is awake in their hand (and while 'when' holds). Good or bad by its sign. */
    static TemperEffect stat(Holder<Attribute> attribute, String name, double amount, AttributeModifier.Operation how, boolean bad, Predicate<ServerPlayer> when) {
        Identifier id = Physique.id("spirit_forge_temper_" + name);
        return new TemperEffect() {
            @Override public void tick(ServerPlayer player, Power power) {
                if (!when.test(player)) { Physique.remove(player, attribute, id); return; }
                Physique.keep(player, attribute, id, amount * (bad ? power.drawback() : power.trait()), how, true);
            }
            @Override public void end(ServerPlayer player) { Physique.remove(player, attribute, id); }
        };
    }

    /** The cost of every hit is multiplied by 'factor'. */
    static TemperEffect cost(float factor) {
        return new TemperEffect() {
            @Override public float cost() { return factor; }
        };
    }

    /** Takes health from the holder, never the last of it. */
    static void bleedSelf(ServerPlayer player, float health) {
        if (!spared(player)) Spells.payBlood(player, health, 0f);
    }

    /** Takes 'share' of a full bar of their spirituality. */
    static void drainSpirit(ServerPlayer player, float share) {
        if (spared(player)) return;
        SoulCore.setSpirituality(player, Math.max(0, SoulCore.getSpirituality(player) - Beyonder.maxSpirituality(player) * share));
    }

    /** A potion effect on a living body for so many seconds. */
    static void effect(LivingEntity one, Holder<MobEffect> effect, float seconds, int level) {
        one.addEffect(new MobEffectInstance(effect, Math.max(1, Math.round(seconds * 20)), level, false, true, true));
    }

    // =========================
    // Drawbacks
    // =========================

    /** With less than 'below' of a full bar of spirituality the grip takes 'health' every 'ticks'. It never kills. */
    record HotGrip(float below, float health, int ticks) implements TemperEffect {
        @Override public void tick(ServerPlayer player, Power power) {
            if (!every(player, ticks) || spared(player)
                    || SoulCore.getSpirituality(player) >= Beyonder.maxSpirituality(player) * below) return;
            if (!Spells.payBlood(player, health * power.drawback(), 0f)) return;
            ServerLevel sl = player.level();
            Vec3 hand = SpellFx.handOf(player, sl);
            if (hand == null) return;
            ParticleShapes.burst(sl, SpellFx.FIRE_EMBER, hand, 6, .02, .06);
            Spells.sound(sl, hand, SoundEvents.FIRE_EXTINGUISH, .3f, SpellFx.wobble(1.6f));
        }
    }

    /** The holder glows and nothing hides them. With resonance only every other 'pulse' ticks. */
    record Glow(int pulse) implements TemperEffect {
        private static final int LASTS = 40;
        /** Whose glow is ours to take back. */
        private static final PlayerSet OURS = PlayerSet.untilLogout();

        @Override public void tick(ServerPlayer player, Power power) {
            if (power.resonates() && player.tickCount % (pulse * 2) >= pulse) {
                end(player);
                return;
            }
            if (Concealment.isHidden(player)) Concealment.reveal(player);
            if (player.hasEffect(MobEffects.INVISIBILITY) && !Concealment.isHidden(player)) player.removeEffect(MobEffects.INVISIBILITY);
            MobEffectInstance has = player.getEffect(MobEffects.GLOWING);
            if (has != null && (has.isInfiniteDuration() || has.getDuration() > LASTS / 2)) return;
            player.addEffect(new MobEffectInstance(MobEffects.GLOWING, LASTS, 0, false, false, false));
            OURS.add(player.getUUID());
        }

        @Override public void end(ServerPlayer player) {
            if (!OURS.remove(player.getUUID())) return;
            MobEffectInstance has = player.getEffect(MobEffects.GLOWING);
            // a longer or a visible one came from something else since
            if (has != null && !has.isInfiniteDuration() && has.getDuration() <= LASTS && !has.isVisible()) player.removeEffect(MobEffects.GLOWING);
        }
    }

    /** The whole hit is 'less' weaker while the sun shines on the holder. */
    record WeakInSunlight(float less) implements TemperEffect {
        @Override public float damage(ServerPlayer player, LivingEntity target, Power power) {
            return Tempers.sunlight.test(player) ? 1f - less * power.drawback() : 1f;
        }
    }

    /** In the rain, each second, a 'chance' that lightning strikes the holder for 'damage'. */
    record RainStrike(float chance, float damage) implements TemperEffect {
        @Override public void tick(ServerPlayer player, Power power) {
            if (!every(player, 20) || spared(player) || !Tempers.rain.test(player)
                    || !Tempers.roll.test(player.getRandom(), chance * power.drawback())) return;
            ServerLevel sl = player.level();
            SpellFx.bolt(sl, player.position());
            player.hurtServer(sl, player.damageSources().lightningBolt(), damage);
        }
    }

    /** The holder walks 'less' slower. */
    record Slow(float less) implements TemperEffect {
        static final Identifier ID = Physique.id("spirit_forge_temper_slow");

        @Override public void tick(ServerPlayer player, Power power) {
            Physique.keep(player, Attributes.MOVEMENT_SPEED, ID, -less * power.drawback(), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, true);
        }
        @Override public void end(ServerPlayer player) { Physique.remove(player, Attributes.MOVEMENT_SPEED, ID); }
    }

    /** Takes 'perHit' food points with each hit and 'awake' more every 'ticks'. */
    record Hunger(float perHit, float awake, int ticks) implements TemperEffect {
        @Override public void hit(ServerPlayer player, LivingEntity target, float dealt, Power power) {
            HungerDrain.take(player, perHit * power.drawback());
        }
        @Override public void tick(ServerPlayer player, Power power) {
            if (every(player, ticks)) HungerDrain.take(player, awake * power.drawback());
        }
    }
}
