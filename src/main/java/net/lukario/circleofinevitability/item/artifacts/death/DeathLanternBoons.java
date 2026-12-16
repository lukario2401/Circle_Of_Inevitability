package net.lukario.circleofinevitability.item.artifacts.death;

import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The Death Lantern's boons. Every number is in DeathLantern; each boon reads the lantern's power (1 awake, 0.5
 * sealed) itself, so a sealed lantern weakens them and never switches them off.
 */
public final class DeathLanternBoons {
    static final String SOULS = "lantern_souls", STATE_SEEN = "lantern_state_seen", LAST_LIGHT_READY = "lantern_last_light",
            UNDYING_READY = "lantern_undying", GRUDGE = "coi_death_lantern_grudge";

    private DeathLanternBoons() {}

    static float power(Wielder w) {
        return DeathLantern.power(w.player());
    }

    static boolean awake(Wielder w) {
        return DeathLantern.state(w.player()) == DeathLantern.State.AWAKE;
    }

    /** The seal itself: says what changes between awake and sealed, and marks each change. */
    public static final class Seal implements UniquenessBoon {
        @Override
        public Component describe() {
            return Component.literal("The seal: in your off hand the lantern is awake and everything works at full strength. "
                    + "Anywhere else in your inventory it is sealed: its might, protection, kill healing, boons and most prices act "
                    + "at half, it casts half as fast and its flame deepens half as fast.");
        }

        @Override
        public void second(Wielder w) {
            ServerPlayer player = w.player();
            DeathLantern.State now = DeathLantern.state(player);
            int seen = w.state().getIntOr(STATE_SEEN, -1);
            if (seen != now.ordinal()) {
                w.state().putInt(STATE_SEEN, now.ordinal());
                if (seen >= 0 && now != DeathLantern.State.NONE) {
                    boolean awake = now == DeathLantern.State.AWAKE;
                    player.sendOverlayMessage(Component.literal(awake ? "The lantern wakes. Its pale flame burns whole."
                            : "The lantern is sealed. Its flame shrinks to an ember.").withStyle(awake ? ChatFormatting.GREEN : ChatFormatting.GRAY));
                    Spells.sound(w.level(), player.position(), awake ? SoundEvents.SOUL_ESCAPE.value() : SoundEvents.FIRE_EXTINGUISH, .8f, awake ? .7f : 1.4f);
                }
            }
            if (now != DeathLantern.State.NONE)
                DeathLantern.appearance(w.stack(), now == DeathLantern.State.SEALED, DeathLantern.colour(w.corruption()));
            Vec3 at = DeathLantern.lanternPos(player);
            if (now == DeathLantern.State.AWAKE)
                w.level().sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y, at.z, 2, .04, .06, .04, .005);
            else if (now == DeathLantern.State.SEALED && player.getRandom().nextInt(3) == 0)
                w.level().sendParticles(ParticleTypes.SMOKE, at.x, at.y, at.z, 1, .03, .03, .03, .005);
        }

        @Override
        public void idle(Wielder w) {
            w.state().putInt(STATE_SEEN, DeathLantern.State.NONE.ordinal());
        }
    }

    /** The Death servant: described here, built and run by the servant (DeathServant reads DeathLantern.state and power). */
    public static final class Servant implements UniquenessBoon {
        @Override
        public Component describe() {
            return Component.literal("Death's servant: a servant of Death attends you while you carry the lantern. It flies to your foes, "
                    + "strikes them from afar, stands in front of you to take blows and casts the Death Pathway's abilities and more "
                    + "of its own, your starred favourites most of all (Spirit's Favourites). The deeper the flame, the stronger it grows. "
                    + "Sealed, it is weaker.");
        }
    }

    /** Pale light: the undead do not take its bearer for prey, unless struck. Sealed, those close by still notice. */
    public static final class PaleLight implements UniquenessBoon {
        @Override
        public Component describe() {
            return Component.literal("Pale light: the undead do not see you as prey. They never pick you as a target unless you strike "
                    + "them (they then hold a grudge for " + DeathLantern.PALE_LIGHT_GRUDGE / 20 + " s); sealed, those within "
                    + (int) DeathLantern.PALE_LIGHT_SEALED_REACH + " blocks still do.");
        }

        @Override
        public boolean refusesTarget(Wielder w, Mob mob) {
            if (!mob.is(EntityTypeTags.UNDEAD)) return false;
            if (mob.getPersistentData().getLongOr(GRUDGE, Long.MIN_VALUE) > w.level().getGameTime()) return false;
            double reach = DeathLantern.PALE_LIGHT_SEALED_REACH;
            return awake(w) || mob.distanceToSqr(w.player()) > reach * reach;
        }

        @Override
        public void struck(Wielder w, LivingEntity victim) {
            if (victim.is(EntityTypeTags.UNDEAD))
                victim.getPersistentData().putLong(GRUDGE, w.level().getGameTime() + DeathLantern.PALE_LIGHT_GRUDGE);
        }
    }

    /** Soul harvest: kills leave their souls in the lantern (Last Light spends them; sealed, a guttering flame eats them). */
    public static final class SoulHarvest implements UniquenessBoon {
        @Override
        public Component describe() {
            return Component.literal("Soul harvest: each kill leaves its soul in the lantern (a player or a boss " + DeathLantern.SOULS_PER_GREAT_KILL
                    + "). It holds " + DeathLantern.SOULS_MAX_AWAKE + " awake, " + DeathLantern.SOULS_MAX_SEALED + " sealed.");
        }

        @Override
        public void killed(Wielder w, LivingEntity victim) {
            int max = awake(w) ? DeathLantern.SOULS_MAX_AWAKE : DeathLantern.SOULS_MAX_SEALED;
            int have = w.state().getIntOr(SOULS, 0);
            if (have >= max) return;
            boolean great = victim instanceof Player || victim.getMaxHealth() >= 150;
            int now = Math.min(max, have + (great ? DeathLantern.SOULS_PER_GREAT_KILL : DeathLantern.SOULS_PER_KILL));
            w.state().putInt(SOULS, now);
            Vec3 from = victim.position().add(0, victim.getBbHeight() / 2, 0);
            w.level().sendParticles(ParticleTypes.SOUL, from.x, from.y, from.z, great ? 12 : 4, .2, .3, .2, .03);
            w.player().sendOverlayMessage(Component.literal("Souls in the lantern: " + now + "/" + max).withStyle(ChatFormatting.AQUA));
        }
    }

    /** Last light: a killing blow is paid with souls instead. */
    public static final class LastLight implements UniquenessBoon {
        @Override
        public Component describe() {
            return Component.literal("Last light: a blow that would kill you is paid with " + DeathLantern.LAST_LIGHT_SOULS_AWAKE + " souls ("
                    + DeathLantern.LAST_LIGHT_SOULS_SEALED + " sealed) instead; you stand up with " + Math.round(DeathLantern.LAST_LIGHT_HEALTH * 100)
                    + "% of your health (sealed " + Math.round(DeathLantern.LAST_LIGHT_HEALTH * DeathLantern.SEALED_POWER * 100)
                    + "%). Once every " + DeathLantern.LAST_LIGHT_COOLDOWN / 20 / 60 + " minutes.");
        }

        @Override
        public boolean savesFromDeath(Wielder w, DamageSource source) {
            if (w.state().getBooleanOr(DeathLanternDrawbacks.TAKEN, false) || source.is(w.uniqueness().damageType())) return false;
            long now = w.level().getGameTime();
            if (w.state().getLongOr(LAST_LIGHT_READY, 0L) > now) return false;
            int need = awake(w) ? DeathLantern.LAST_LIGHT_SOULS_AWAKE : DeathLantern.LAST_LIGHT_SOULS_SEALED;
            if (w.state().getIntOr(SOULS, 0) < need) return false;
            w.state().putInt(SOULS, w.state().getIntOr(SOULS, 0) - need);
            w.state().putLong(LAST_LIGHT_READY, now + DeathLantern.LAST_LIGHT_COOLDOWN);
            ServerPlayer player = w.player();
            player.setHealth(Math.max(1f, player.getMaxHealth() * DeathLantern.LAST_LIGHT_HEALTH * power(w)));
            player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 40, 4, true, false));
            ServerLevel level = w.level();
            Vec3 at = player.position();
            level.sendParticles(ParticleTypes.SOUL, at.x, at.y + 1, at.z, 40, .5, .8, .5, .05);
            Spells.sound(level, at, SoundEvents.SOUL_ESCAPE.value(), 1.5f, .5f);
            player.sendSystemMessage(Component.literal("The lantern pays Death in souls. Not yet.").withStyle(ChatFormatting.AQUA));
            w.reveal(this);
            return true;
        }
    }

    /** Spirit sight: foes nearby glow through walls, the invisible too. */
    public static final class SpiritSight implements UniquenessBoon {
        @Override
        public Component describe() {
            return Component.literal("Spirit sight: monsters and the undead within " + (int) DeathLantern.SPIRIT_SIGHT_RADIUS + " blocks ("
                    + (int) (DeathLantern.SPIRIT_SIGHT_RADIUS * DeathLantern.SEALED_POWER) + " sealed) glow through walls, the invisible too.");
        }

        @Override
        public void second(Wielder w) {
            ServerPlayer player = w.player();
            double radius = DeathLantern.SPIRIT_SIGHT_RADIUS * power(w);
            if (radius <= 0) return;
            for (LivingEntity e : w.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius),
                    e -> e != player && e.isAlive() && e.distanceToSqr(player) <= radius * radius && Spells.isEvil(e)
                            && !Spells.isFriend(player, e)))
                e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, true, false), player);
        }
    }

    /** Withering touch (from Pale Flame): your blows wither the living and cut deeper into the dead. */
    public static final class WitheringTouch implements UniquenessBoon {
        private final int minLevel;

        public WitheringTouch(int minLevel) { this.minLevel = minLevel; }

        @Override public int minLevel() { return minLevel; }

        @Override
        public Component describe() {
            return Component.literal("Withering touch: your blows wither the living (Wither II for " + DeathLantern.WITHERING_TICKS / 20
                    + " s, I sealed) and hit the undead " + Math.round(DeathLantern.WITHERING_UNDEAD_BONUS * 100) + "% harder ("
                    + Math.round(DeathLantern.WITHERING_UNDEAD_BONUS * DeathLantern.SEALED_POWER * 100) + "% sealed).");
        }

        @Override
        public float dealt(Wielder w, LivingEntity victim, DamageSource source, float amount) {
            if (!victim.is(EntityTypeTags.UNDEAD)) return amount;
            return amount * (1 + DeathLantern.WITHERING_UNDEAD_BONUS * power(w));
        }

        @Override
        public void struck(Wielder w, LivingEntity victim) {
            if (victim.is(EntityTypeTags.UNDEAD) || !victim.isAlive()) return;
            victim.addEffect(new MobEffectInstance(MobEffects.WITHER, DeathLantern.WITHERING_TICKS, awake(w) ? 1 : 0), w.player());
        }
    }

    /** Undying (from Ferryman's Light): close to death, the body refuses to stop. */
    public static final class Undying implements UniquenessBoon {
        private final int minLevel;

        public Undying(int minLevel) { this.minLevel = minLevel; }

        @Override public int minLevel() { return minLevel; }

        @Override
        public Component describe() {
            return Component.literal("Undying: under " + Math.round(DeathLantern.UNDYING_BELOW * 100) + "% health you gain Regeneration II ("
                    + "I sealed) for " + DeathLantern.UNDYING_TICKS / 20 + " s. Once every " + DeathLantern.UNDYING_COOLDOWN / 20 + " s.");
        }

        @Override
        public void second(Wielder w) {
            ServerPlayer player = w.player();
            if (player.getHealth() >= player.getMaxHealth() * DeathLantern.UNDYING_BELOW) return;
            long now = w.level().getGameTime();
            if (w.state().getLongOr(UNDYING_READY, 0L) > now) return;
            w.state().putLong(UNDYING_READY, now + DeathLantern.UNDYING_COOLDOWN);
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, DeathLantern.UNDYING_TICKS, awake(w) ? 1 : 0, true, true));
            Healing.apply(player, 2f * power(w));
            Vec3 at = player.position();
            w.level().sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y + 1, at.z, 16, .4, .6, .4, .01);
            Spells.sound(w.level(), at, SoundEvents.SOUL_ESCAPE.value(), 1f, 1.3f);
            w.reveal(this);
        }
    }
}
