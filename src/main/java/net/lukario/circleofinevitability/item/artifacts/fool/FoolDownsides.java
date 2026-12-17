package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.combat.FalseName;
import net.lukario.circleofinevitability.combat.Illusions;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Weighted;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.DoomClock;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * The Fool mask's prices (part 10): Seer's Frailty, Worms of Spirit, Losing Yourself, and Losing Control (the countdown
 * when the Bizarreness meter is full). Part 1 declares them on the mask:
 *
 *   .drawback(new FoolDownsides.SeersFrailty())
 *   .drawback(new FoolDownsides.WormsOfSpirit())
 *   .drawback(new FoolDownsides.LosingYourself())
 *   .drawback(new FoolDownsides.LosingControl())
 *
 * Each acts only while it bites (UniquenessItem.active or bites), so creative players, the Conquered and whoever wears
 * the Unshadowed helmet are spared. Numbers indexed [level] follow the four standard meter levels (0, 25, 50, 75).
 * Wielder.strength() already lowers them when the mask is only carried. Saved values live in the mask's per-player
 * state (Wielder.state) under keys that start with "fool_".
 */
public final class FoolDownsides {
    // ---------- Seer's Frailty
    /** Extra share of every hand-to-hand blow taken, by level (worn; less when only carried). */
    public static final float[] FRAILTY = {.10f, .15f, .20f, .25f};

    // ---------- Worms of Spirit
    /** The wait between two hauntings (seconds, drawn between min and max), by level. */
    public static final int[] WORMS_MIN = {90, 60, 35, 20}, WORMS_MAX = {150, 100, 60, 35};
    /** How far lights flicker (blocks), and how many at most, by level. */
    public static final int LIGHT_RADIUS = 12;
    public static final int[] LIGHTS_MAX = {3, 4, 6, 8};
    /** How many steps walk up behind them. */
    public static final int STEPS = 5;
    /** How often each haunting comes: flickering lights, a whisper, footsteps. */
    public static final int[] HAUNTING_WEIGHTS = {4, 3, 3};
    public static final int FLICKER = 0, WHISPER = 1, FOOTSTEPS = 2;
    private static final String[] WHISPERS = {"...which face is yours today?", "Don't turn around.",
            "The fog remembers you better than you do.", "Someone above the fog is listening.",
            "Smile. Clowns always smile.", "Your strings are showing.", "...was that your name, or theirs?",
            "Something is crawling under your thoughts."};

    // ---------- Losing Yourself
    /**
     * Seconds of wearing it without a break until Losing Yourself is at its worst (the worn streak is part 1's
     * FoolState.wornSeconds: a break longer than FoolState.WORN_BREAK_TICKS starts it over).
     */
    public static final int LOSING_FULL_AFTER = 40 * 60;
    /** Under this exposure (0..1) nothing happens yet: the first four minutes worn. */
    public static final float LOSING_FROM = .1f;
    /** The wait between two lapses (seconds) when it has only begun, and at its worst. */
    public static final int LAPSE_SLOWEST_MIN = 240, LAPSE_SLOWEST_MAX = 360, LAPSE_FASTEST_MIN = 30, LAPSE_FASTEST_MAX = 60;
    /** How long another name shows over their head, and how long their view swims (ticks). */
    public static final int NAME_TICKS = 20 * 8, BLUR_TICKS = 20 * 4;
    /** Names they wear when no other player is online. */
    public static final String[] ALIASES = {"Sherlock Moriarty", "Gehrman Sparrow", "Dwayne Dantès", "Merlin Hermes",
            "Klein Moretti", "The Fool"};

    // ---------- Losing Control
    /** Seconds from a full meter until they lose control. */
    public static final int CONTROL_SECONDS = 180;
    /** Seconds a strong kill buys back while the countdown runs, and the Bizarreness it takes off the meter. */
    public static final int STRONG_KILL_BUYS = 20;
    public static final double STRONG_KILL_CALMS = 4;
    /** A kill counts as strong from this much max health (players and bosses always count). */
    public static final float STRONG_HEALTH = 40;
    /** How many worms of spirit burst from the body when control is lost, and how long they live (ticks). */
    public static final int WORMS_BURST = 6, WORMS_LIFETIME = 20 * 30;
    /** The countdown's colour on the HUD. */
    public static final int CONTROL_COLOUR = 0xA58FD0;

    static final String WORMS_KEY = "fool_worms", LAPSE_KEY = "fool_lapse",
            CONTROL_CLOCK = "fool_control_clock", CONTROL_LOST = "fool_control_lost";

    private FoolDownsides() {}

    /** Seer's Frailty: a Seer's body is weak. Hand-to-hand blows hit them harder. */
    public static final class SeersFrailty implements UniquenessDrawback {
        @Override
        public Component describe() {
            return Component.literal("Seer's Frailty: hand-to-hand blows hurt you " + Math.round(FRAILTY[0] * 100) + "% more, up to "
                    + Math.round(FRAILTY[FRAILTY.length - 1] * 100) + "% as Bizarreness grows (less if only carried).");
        }

        @Override
        public float taken(Wielder w, DamageSource source, float amount) {
            if (amount <= 0 || !Spells.isMelee(source, w.player())) return amount;
            float extra = w.at(FRAILTY) * w.strength();
            if (extra <= 0) return amount;
            w.reveal(this);
            return amount * (1 + extra);
        }
    }

    /** Worms of Spirit: lights near you flicker, and you hear whispers and steps that are not there. */
    public static final class WormsOfSpirit implements UniquenessDrawback {
        @Override
        public Component describe() {
            return Component.literal("Worms of Spirit: now and then the lights near you flicker, and you hear whispers and "
                    + "footsteps that are not there. More often as Bizarreness grows.");
        }

        @Override
        public void second(Wielder w) {
            if (!UniquenessItem.active(this, w)) {
                w.resetRandomly(WORMS_KEY);
                return;
            }
            if (!w.randomly(WORMS_KEY, w.at(WORMS_MIN), w.at(WORMS_MAX), true)) return;
            if (!UniquenessItem.bites(this, w)) return;
            int kind = Weighted.index(HAUNTING_WEIGHTS, w.player().getRandom()::nextInt);
            haunt(w, kind);
        }

        /** One haunting of this kind, now (FLICKER falls back to a whisper where no light can flicker). */
        public void haunt(Wielder w, int kind) {
            ServerPlayer player = w.player();
            w.reveal(this);
            if (kind == FLICKER && Illusions.flickerLights(player, LIGHT_RADIUS, w.at(LIGHTS_MAX)) > 0) return;
            if (kind == FOOTSTEPS) {
                Illusions.footsteps(player, STEPS);
                return;
            }
            Illusions.whisper(player, Component.literal(WHISPERS[player.getRandom().nextInt(WHISPERS.length)]));
        }
    }

    /**
     * Losing Yourself: the longer the mask is worn without a break, the more often the name over your head shows as someone else's and
     * your view swims for a moment. A long enough break (FoolState.WORN_BREAK_TICKS) starts it over.
     */
    public static final class LosingYourself implements UniquenessDrawback {
        @Override
        public Component describe() {
            return Component.literal("Losing Yourself: the longer you wear the mask, the more often others see another "
                    + "name over your head and your view swims for a moment. It starts over once the mask has been off for "
                    + FoolState.WORN_BREAK_TICKS / 20 + " seconds.");
        }

        /** How far gone they are (0..1): the worn streak over LOSING_FULL_AFTER (0 while not worn). */
        public static float exposure(Wielder w) {
            if (!w.worn()) return 0f;
            return Math.min(1f, FoolState.wornSeconds(w.player()) / (float) LOSING_FULL_AFTER);
        }

        @Override
        public void second(Wielder w) {
            float exposure = exposure(w);
            if (!UniquenessItem.active(this, w) || exposure < LOSING_FROM) {
                w.resetRandomly(LAPSE_KEY);
                return;
            }
            float depth = (exposure - LOSING_FROM) / (1 - LOSING_FROM);
            int min = Math.round(LAPSE_SLOWEST_MIN + (LAPSE_FASTEST_MIN - LAPSE_SLOWEST_MIN) * depth);
            int max = Math.round(LAPSE_SLOWEST_MAX + (LAPSE_FASTEST_MAX - LAPSE_SLOWEST_MAX) * depth);
            if (!w.randomly(LAPSE_KEY, min, max)) return;
            if (UniquenessItem.bites(this, w)) lapse(w);
        }

        /** One lapse, now: another name over their head, and their view swims. */
        public void lapse(Wielder w) {
            ServerPlayer player = w.player();
            w.reveal(this);
            FalseName.show(player, FalseName.someoneElse(player, ALIASES), NAME_TICKS);
            player.addEffect(new MobEffectInstance(MobEffects.NAUSEA, BLUR_TICKS, 0, true, false));
            player.sendOverlayMessage(Component.literal("For a moment you cannot tell which face is yours.")
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }

        @Override
        public void died(Wielder w) {
            FalseName.clear(w.player());
        }
    }

    /**
     * Losing Control: at 100 Bizarreness a countdown starts. Killing strong things (CONTROL: STRONG_HEALTH or more, a
     * player or a boss) buys time and calms the meter; once it falls under 100 the countdown stops. When it runs out
     * they lose control: they die, and worms of spirit burst from the body for a while.
     */
    public static final class LosingControl implements UniquenessDrawback {
        private final DoomClock clock = DoomClock.of(CONTROL_CLOCK, "fool_losing_control", "Losing control", CONTROL_COLOUR, CONTROL_SECONDS)
                .starts(w -> {
                    w.reveal(this);
                    w.player().sendSystemMessage(Component.literal("The Bizarreness is full. Your spirit body is coming apart: "
                            + CONTROL_SECONDS / 60 + " minutes before you lose control. Kill something strong to steady it.")
                            .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
                })
                .warns(left -> Component.literal(left + " seconds before you lose control.").withStyle(ChatFormatting.LIGHT_PURPLE))
                .endsOnce()
                .ends(this::lose);

        @Override
        public Component describe() {
            return Component.literal("Losing Control: at 100 Bizarreness you have " + CONTROL_SECONDS / 60 + " minutes. Each strong kill buys "
                    + STRONG_KILL_BUYS + " s and calms the meter; under 100 the countdown stops. If it runs out, you lose control.");
        }

        /** The countdown (for the HUD and tests). */
        public DoomClock clock() {
            return clock;
        }

        @Override
        public void second(Wielder w) {
            clock.second(this, w);
        }

        /** Strong enough to steady them: a player, a boss, or anything with STRONG_HEALTH max health or more. */
        public static boolean strong(LivingEntity victim) {
            return Spells.isGreat(victim) || victim.getMaxHealth() >= STRONG_HEALTH;
        }

        @Override
        public void killed(Wielder w, LivingEntity victim) {
            if (!clock.running(w) || !strong(victim)) return;
            clock.buy(w, STRONG_KILL_BUYS);
            FoolState.bizarre(w, -STRONG_KILL_CALMS);
            w.player().sendOverlayMessage(Component.literal("Its death steadies you. Bizarreness -" + Math.round(STRONG_KILL_CALMS) + ".")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }

        /**
         * True from the moment they lose control until their death is handled: the death saves (Paper Figurine,
         * Marionette Interchange, Miracle, Resurrection) should let this death through.
         */
        public static boolean losing(Wielder w) {
            return w.state().getBooleanOr(CONTROL_LOST, false);
        }

        /** They lose control now. */
        public void lose(Wielder w) {
            w.state().putBoolean(CONTROL_LOST, true);
            w.killOutright();
        }

        @Override
        public void died(Wielder w) {
            ServerPlayer player = w.player();
            clock.stop(w);
            if (!w.state().getBooleanOr(CONTROL_LOST, false)) return;
            w.state().putBoolean(CONTROL_LOST, false);
            FoolState.resetWorn(player);
            ServerLevel level = w.level();
            Vec3 at = player.position();
            level.sendParticles(ParticleTypes.SQUID_INK, at.x, at.y + 1, at.z, 50, .5, .8, .5, .05);
            level.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y + 1, at.z, 30, .6, .8, .6, .03);
            Spells.sound(level, at, SoundEvents.SILVERFISH_AMBIENT, 1.5f, .5f);
            for (int i = 0; i < WORMS_BURST; i++) burstWorm(level, at, player);
            DoomClock.tellNearby(w, Component.literal(player.getName().getString() + " lost control. Their spirit body "
                    + "came apart into writhing worms.").withStyle(ChatFormatting.LIGHT_PURPLE));
        }

        /** One worm of spirit (a silverfish) near 'at', hostile, gone after WORMS_LIFETIME. */
        private static void burstWorm(ServerLevel level, Vec3 at, ServerPlayer from) {
            Vec3 spot = SafeSpots.randomStandSpot(level, at, 1, 3, from.getRandom());
            if (spot == null) spot = at;
            Mob worm = EntityTypes.SILVERFISH.create(level, EntitySpawnReason.MOB_SUMMONED);
            if (worm == null) return;
            worm.snapTo(spot.x, spot.y, spot.z, from.getRandom().nextFloat() * 360f, 0f);
            worm.setCustomName(Component.literal("Worm of Spirit").withStyle(ChatFormatting.LIGHT_PURPLE));
            if (!level.addFreshEntity(worm)) return;
            Later.run(level, WORMS_LIFETIME, () -> {
                if (worm.isAlive()) worm.discard();
            });
        }
    }
}
