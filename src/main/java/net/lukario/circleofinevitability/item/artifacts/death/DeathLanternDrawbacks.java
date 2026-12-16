package net.lukario.circleofinevitability.item.artifacts.death;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.phys.Vec3;

/**
 * The Death Lantern's prices. Every number is in DeathLantern. Each one acts only while it bites (UniquenessItem.active
 * or bites), so creative players, the Conquered and whoever wears the Unshadowed helmet (Suppression.complete, through
 * Wielder.exempt) are spared. Wielder.strength() already carries the seal (Uniqueness.potency): a sealed lantern's
 * prices act at half, except the Flame Gutters, which is the price of the seal itself.
 */
public final class DeathLanternDrawbacks {
    static final String TAKEN = "lantern_eternal_taken", CLOCK = "lantern_eternal_clock", GUTTER = "lantern_gutter",
            HANDS = "lantern_hands";
    private static final Identifier COLD_ID = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "death_lantern_cold");

    private DeathLanternDrawbacks() {}

    /** Cold of the grave: the pallor takes your warmth, and some of your hearts with it. */
    public static final class ColdOfTheGrave implements UniquenessDrawback {
        @Override
        public Component describe() {
            return Component.literal("Cold of the grave: you have " + Math.round(DeathLantern.COLD_HEARTS) + " hearts fewer while you carry it ("
                    + DeathLantern.COLD_HEARTS * DeathLantern.SEALED_POWER + " sealed).");
        }

        @Override
        public void second(Wielder w) {
            var health = w.player().getAttribute(Attributes.MAX_HEALTH);
            if (health == null) return;
            float lost = UniquenessItem.active(this, w) ? 2 * DeathLantern.COLD_HEARTS * w.strength() : 0;
            if (lost <= 0) health.removeModifier(COLD_ID);
            else {
                health.addOrUpdateTransientModifier(new AttributeModifier(COLD_ID, -lost, AttributeModifier.Operation.ADD_VALUE));
                w.reveal(this);
            }
            if (w.player().getHealth() > w.player().getMaxHealth()) w.player().setHealth(w.player().getMaxHealth());
        }

        @Override
        public void died(Wielder w) {
            var health = w.player().getAttribute(Attributes.MAX_HEALTH);
            if (health != null) health.removeModifier(COLD_ID);
        }
    }

    /** The living recoil: villagers will not deal with someone who carries Death's light. */
    public static final class LivingRecoil implements UniquenessDrawback {
        @Override
        public Component describe() {
            return Component.literal("The living recoil: villagers will not trade with you (sealed, half the time).");
        }

        @Override
        public boolean refusesMenu(Wielder w, AbstractContainerMenu menu) {
            if (!(menu instanceof MerchantMenu) || !w.roll(1f)) return false;
            w.reveal(this);
            w.player().sendOverlayMessage(Component.literal("The villager sees the pale flame and will not look at you.")
                    .withStyle(ChatFormatting.GRAY));
            return true;
        }
    }

    /** The flame gutters: kept sealed, the flame feeds on a soul now and then, and on you when there are none. */
    public static final class FlameGutters implements UniquenessDrawback {
        @Override
        public Component describe() {
            return Component.literal("The flame gutters: while it is sealed, every " + DeathLantern.GUTTER_SECONDS + " s the flame eats a soul "
                    + "from the lantern, or " + DeathLantern.GUTTER_DAMAGE / 2 + " hearts of you when it holds none. Awake, it never starves.");
        }

        @Override
        public void second(Wielder w) {
            if (!UniquenessItem.active(this, w) || DeathLantern.state(w.player()) != DeathLantern.State.SEALED) {
                w.state().putInt(GUTTER, 0);
                return;
            }
            int count = w.state().getIntOr(GUTTER, 0) + 1;
            if (count < DeathLantern.GUTTER_SECONDS) {
                w.state().putInt(GUTTER, count);
                return;
            }
            w.state().putInt(GUTTER, 0);
            if (!UniquenessItem.bites(this, w)) return;
            ServerPlayer player = w.player();
            w.reveal(this);
            Vec3 at = DeathLantern.lanternPos(player);
            if (DeathLantern.takeSouls(player, 1) > 0) {
                w.level().sendParticles(ParticleTypes.SOUL, at.x, at.y, at.z, 4, .1, .1, .1, .02);
                player.sendOverlayMessage(Component.literal("The sealed flame eats a soul. Souls left: " + DeathLantern.souls(player))
                        .withStyle(ChatFormatting.GRAY));
            } else {
                player.invulnerableTime = 0;
                player.hurtServer(w.level(), w.uniqueness().damage(w.level()), DeathLantern.GUTTER_DAMAGE);
                w.level().sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y, at.z, 6, .1, .1, .1, .02);
                player.sendOverlayMessage(Component.literal("The starving flame feeds on you. Hold it in your off hand, or feed it souls.")
                        .withStyle(ChatFormatting.DARK_RED));
            }
        }
    }

    /** Death calls (from Pale Flame): the body heals as if it were already halfway gone. */
    public static final class DeathCalls implements UniquenessDrawback {
        private final int minLevel;

        public DeathCalls(int minLevel) { this.minLevel = minLevel; }

        @Override public int minLevel() { return minLevel; }

        @Override
        public Component describe() {
            return Component.literal("Death calls: all healing on you is " + Math.round(DeathLantern.DEATH_CALLS_HEALING * 100) + "% weaker ("
                    + Math.round(DeathLantern.DEATH_CALLS_HEALING * DeathLantern.SEALED_POWER * 100) + "% sealed).");
        }

        @Override
        public float healed(Wielder w, float amount) {
            w.reveal(this);
            return amount * (1 - DeathLantern.DEATH_CALLS_HEALING * w.strength());
        }
    }

    /** No waking (from Pale Flame): whoever sleeps beside the lantern might not wake. */
    public static final class NoWaking implements UniquenessDrawback {
        private final int minLevel;

        public NoWaking(int minLevel) { this.minLevel = minLevel; }

        @Override public int minLevel() { return minLevel; }

        @Override
        public Component describe() {
            return Component.literal("No waking: you cannot sleep while you carry it.");
        }

        @Override
        public Component refusesSleep(Wielder w) {
            w.reveal(this);
            return Component.literal("The lantern burns beside the bed. If you close your eyes now, you will not open them again.");
        }
    }

    /** The underworld reaches (from Ferryman's Light): pale hands rise from below and drag at you. */
    public static final class UnderworldReaches implements UniquenessDrawback {
        private final int minLevel;

        public UnderworldReaches(int minLevel) { this.minLevel = minLevel; }

        @Override public int minLevel() { return minLevel; }

        @Override
        public Component describe() {
            return Component.literal("The underworld reaches: every " + DeathLantern.HANDS_SECONDS[DeathLantern.FERRYMANS_LIGHT] + " s ("
                    + DeathLantern.HANDS_SECONDS[DeathLantern.ETERNAL_SLEEP] + " s at Eternal Sleep) pale hands rise and drag at you: Slowness III for "
                    + DeathLantern.HANDS_SLOW_TICKS / 20 + " s and " + DeathLantern.HANDS_DAMAGE / 2 + " hearts (sealed, half as often and half as hard).");
        }

        @Override
        public void second(Wielder w) {
            int every = w.at(DeathLantern.HANDS_SECONDS);
            if (!UniquenessItem.active(this, w) || every <= 0) {
                w.state().putInt(HANDS, 0);
                return;
            }
            int count = w.state().getIntOr(HANDS, 0) + 1;
            if (count < every) {
                w.state().putInt(HANDS, count);
                return;
            }
            w.state().putInt(HANDS, 0);
            if (!UniquenessItem.bites(this, w) || !w.roll(1f)) return;
            ServerPlayer player = w.player();
            w.reveal(this);
            player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, DeathLantern.HANDS_SLOW_TICKS, 2, true, true));
            player.invulnerableTime = 0;
            player.hurtServer(w.level(), w.uniqueness().damage(w.level()), DeathLantern.HANDS_DAMAGE * Math.max(.5f, w.strength()));
            Vec3 at = player.position();
            w.level().sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y + .1, at.z, 14, .5, .1, .5, .02);
            Spells.sound(w.level(), at, SoundEvents.SCULK_SHRIEKER_SHRIEK, .6f, .5f);
            player.sendOverlayMessage(Component.literal("Pale hands rise from the ground and pull you down.").withStyle(ChatFormatting.DARK_AQUA));
        }
    }

    /**
     * Eternal sleep: at a full flame (100) a clock starts. When it runs out the lantern takes its bearer: they die in their
     * sleep. Each kill made meanwhile pushes the end back by a few seconds (never past the start).
     */
    public static final class EternalSleep implements UniquenessDrawback {
        private static final int[] WARN_AT = {60, 30, 10};

        @Override
        public Component describe() {
            return Component.literal("Eternal sleep: once the flame has burnt as deep as it can, you have " + DeathLantern.ETERNAL_SLEEP_SECONDS / 60 + " minutes (each kill buys "
                    + DeathLantern.ETERNAL_SLEEP_KILL_BUYS + " s). Then you fall asleep and do not wake.");
        }

        @Override
        public void second(Wielder w) {
            ServerPlayer player = w.player();
            String timer = w.key("eternal_sleep");
            if (!UniquenessItem.active(this, w) || w.corruption() < Uniqueness.MAX) {
                if (w.state().getIntOr(CLOCK, 0) > 0) HudTimer.hide(player, timer);
                w.state().putInt(CLOCK, 0);
                return;
            }
            int clock = w.state().getIntOr(CLOCK, 0) + 1;
            w.state().putInt(CLOCK, clock);
            int left = DeathLantern.ETERNAL_SLEEP_SECONDS - clock;
            if (clock == 1) {
                w.reveal(this);
                player.sendSystemMessage(Component.literal("The pale flame fills you. You grow so tired: "
                        + DeathLantern.ETERNAL_SLEEP_SECONDS / 60 + " minutes until you sleep for good. Send others before you.")
                        .withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.BOLD));
            }
            HudTimer.show(player, timer, "Eternal sleep", Math.max(0, left) * 20, 0x8CE05A);
            for (int warn : WARN_AT)
                if (left == warn) player.sendSystemMessage(Component.literal(warn + " seconds until you sleep.").withStyle(ChatFormatting.AQUA));
            if (left <= 0) take(w);
        }

        /** The lantern takes them now. */
        public void take(Wielder w) {
            ServerPlayer player = w.player();
            w.state().putBoolean(TAKEN, true);
            player.invulnerableTime = 0;
            player.hurtServer(w.level(), w.uniqueness().damage(w.level()), Float.MAX_VALUE);
            if (player.isAlive()) player.kill(w.level());
        }

        @Override
        public void killed(Wielder w, LivingEntity victim) {
            int clock = w.state().getIntOr(CLOCK, 0);
            if (clock > 0) w.state().putInt(CLOCK, Math.max(1, clock - DeathLantern.ETERNAL_SLEEP_KILL_BUYS));
        }

        @Override
        public void died(Wielder w) {
            ServerPlayer player = w.player();
            HudTimer.hide(player, w.key("eternal_sleep"));
            w.state().putInt(CLOCK, 0);
            if (!w.state().getBooleanOr(TAKEN, false)) return;
            w.state().putBoolean(TAKEN, false);
            Vec3 at = player.position();
            w.level().sendParticles(ParticleTypes.SOUL, at.x, at.y + 1, at.z, 60, .6, 1, .6, .04);
            Spells.sound(w.level(), at, SoundEvents.SOUL_ESCAPE.value(), 2f, .4f);
            Component news = Component.literal(player.getName().getString() + " fell asleep beside " + w.uniqueness().name()
                    + " and did not wake.").withStyle(ChatFormatting.DARK_AQUA);
            for (ServerPlayer near : w.level().players()) if (near.distanceToSqr(player) < 128 * 128) near.sendSystemMessage(news);
        }
    }
}
