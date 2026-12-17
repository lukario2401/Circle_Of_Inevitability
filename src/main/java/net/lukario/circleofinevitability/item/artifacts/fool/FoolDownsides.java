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
 * The Fool mask's prices (part 10): Seer's Frailty, Worms of Spirit, Losing Yourself, and Losing Control (a 5 minute
 * countdown that every kill sets back to the start). Part 1 declares them on the mask:
 *
 *   .drawback(new FoolDownsides.SeersFrailty())
 *   .drawback(new FoolDownsides.WormsOfSpirit())
 *   .drawback(new FoolDownsides.LosingYourself())
 *   .drawback(new FoolDownsides.LosingControl())
 *
 * Each acts only while it bites (UniquenessItem.active or bites), so creative players, the Conquered and whoever wears
 * the Unshadowed helmet are spared. The mask has no meter, so each number is one value (no levels).
 * Wielder.strength() already lowers them when the mask is only carried. Saved values live in the mask's per-player
 * state (Wielder.state) under keys that start with "fool_".
 */
public final class FoolDownsides {
    // ---------- Seer's Frailty
    /** Extra share of every hand-to-hand blow taken (worn; less when only carried). */
    public static final float FRAILTY = .15f;

    // ---------- Worms of Spirit
    /** The wait between two hauntings (seconds, drawn between min and max). */
    public static final int WORMS_MIN = 60, WORMS_MAX = 100;
    /** How far lights flicker (blocks), and how many at most. */
    public static final int LIGHT_RADIUS = 12;
    public static final int LIGHTS_MAX = 4;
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
    /** Seconds the mask gives you between two kills (5 minutes): every kill sets the countdown back to this. */
    public static final int CONTROL_SECONDS = 5 * 60;
    /** The countdown while the mask is unsealed (FoolUnsealed): half as long. */
    public static final int CONTROL_SECONDS_UNSEALED = 150;
    /** Kills by your own marionettes count too (FoolMarionettes): they are your hands. */
    public static final boolean MARIONETTE_KILLS_COUNT = true;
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
            return Component.literal("Seer's Frailty: hand-to-hand blows hurt you " + Math.round(FRAILTY * 100) + "% more (less if only carried).");
        }

        @Override
        public float taken(Wielder w, DamageSource source, float amount) {
            if (amount <= 0 || !Spells.isMelee(source, w.player())) return amount;
            float extra = FRAILTY * w.strength();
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
                    + "footsteps that are not there.");
        }

        @Override
        public void second(Wielder w) {
            if (!UniquenessItem.active(this, w)) {
                w.resetRandomly(WORMS_KEY);
                return;
            }
            if (!w.randomly(WORMS_KEY, WORMS_MIN, WORMS_MAX, true)) return;
            if (!UniquenessItem.bites(this, w)) return;
            int kind = Weighted.index(HAUNTING_WEIGHTS, w.player().getRandom()::nextInt);
            haunt(w, kind);
        }

        /** One haunting of this kind, now (FLICKER falls back to a whisper where no light can flicker). */
        public void haunt(Wielder w, int kind) {
            ServerPlayer player = w.player();
            w.reveal(this);
            if (kind == FLICKER && Illusions.flickerLights(player, LIGHT_RADIUS, LIGHTS_MAX) > 0) return;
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
     * Losing Control (luka 2026-12-17, in place of the Bizarreness meter): while the mask is on you a CONTROL_SECONDS
     * countdown runs on the HUD. Every kill (yours or your marionettes') sets it back to the start. Put the mask away
     * and it holds its place; it starts over only on a kill or a death. When it reaches 0 they lose control: they die,
     * and worms of spirit burst from the body for a while.
     */
    public static final class LosingControl implements UniquenessDrawback {
        private final DoomClock clock = DoomClock.of(CONTROL_CLOCK, "fool_losing_control", "Losing control", CONTROL_COLOUR, CONTROL_SECONDS)
                .secondsFor(LosingControl::length)
                .alwaysRuns()
                .starts(w -> {
                    w.reveal(this);
                    w.player().sendSystemMessage(Component.literal("The mask is hungry. " + minutes(length(w))
                            + " minutes before you lose control: every kill steadies you again.")
                            .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
                })
                .warns(left -> Component.literal(left + " seconds before you lose control. Kill something.").withStyle(ChatFormatting.LIGHT_PURPLE))
                .endsOnce()
                .ends(this::lose);

        @Override
        public Component describe() {
            return Component.literal("Losing Control: while you carry it you have " + CONTROL_SECONDS / 60 + " minutes. Every kill"
                    + (MARIONETTE_KILLS_COUNT ? " (yours or your marionettes')" : "") + " sets it back to " + CONTROL_SECONDS / 60
                    + " minutes (" + minutes(CONTROL_SECONDS_UNSEALED) + " unsealed). If it runs out, you lose control and die.");
        }

        /** Its length for this wielder: shorter unsealed (read from the mode, worn or not). */
        static int length(Wielder w) {
            return w.corruptionLevel() == FoolUnsealed.UNSEALED ? CONTROL_SECONDS_UNSEALED : CONTROL_SECONDS;
        }

        static String minutes(int seconds) {
            return seconds % 60 == 0 ? String.valueOf(seconds / 60) : String.valueOf(seconds / 60.0);
        }

        /** Sealed or unsealed: the time already gone keeps its share of the new length (unsealing never kills at once). */
        @Override
        public void modeSwitched(Wielder w, int to) {
            if (!clock.running(w)) return;
            int now = length(w), before = to == FoolUnsealed.UNSEALED ? CONTROL_SECONDS : CONTROL_SECONDS_UNSEALED;
            int gone = clock.seconds(w) - clock.left(w);
            int goneNow = Math.round(gone * (float) now / before);
            clock.setLeft(w, now - goneNow);
        }

        /** The countdown (for the HUD and tests). */
        public DoomClock clock() {
            return clock;
        }

        @Override
        public void second(Wielder w) {
            clock.second(this, w);
        }

        @Override
        public void killed(Wielder w, LivingEntity victim) {
            steady(w);
        }

        /** A kill by one of the player's marionettes: as their own kill (MARIONETTE_KILLS_COUNT). */
        public static void marionetteKilled(ServerPlayer player) {
            if (!MARIONETTE_KILLS_COUNT) return;
            Wielder w = Fool.wielder(player);
            if (!w.carried()) return;
            for (UniquenessDrawback drawback : Fool.UNIQUENESS.drawbacks())
                if (drawback instanceof LosingControl control) control.steady(w);
        }

        /** A kill: the countdown starts over. */
        public void steady(Wielder w) {
            if (!clock.running(w)) return;
            clock.restart(w);
            w.player().sendOverlayMessage(Component.literal("Its death steadies you.").withStyle(ChatFormatting.LIGHT_PURPLE));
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
