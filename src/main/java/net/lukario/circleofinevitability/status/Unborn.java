package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.PathwayAbilities;
import net.lukario.circleofinevitability.combat.AbilityCatalog;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Unborn: a creature grows younger, step by step, until it has not been born yet. Every step it is smaller and does less damage, and a
 * Beyonder loses the abilities of its highest Sequence, then of the next. For a curse of youth, a river that runs backwards, a toy maker.
 * For players and mobs, from any class:
 *
 *   boolean began = Unborn.steps(5, 40)               // five steps, one every 2 seconds
 *           .smaller(1 / 6f)                          // each step takes this share of its size (default a sixth)
 *           .weaker(0.15f)                            // and this share of its damage (default 0.15)
 *           .keepsAbilities()                         // a Beyonder keeps its abilities (default: it loses a Sequence each step)
 *           .bossesToo()                              // a boss goes all the way (default: it stops halfway, see onHalfway)
 *           .asLong(one -> caster.isAlive())          // asked every tick: when it says false, the years come back at once
 *           .comesBack(60, 20)                        // whoever is still there at the end: after 3 seconds a step back every second
 *           .onStep((one, step) -> ...)               // it has just become younger, 1 to 5
 *           .onUnborn(one -> ...)                     // the last step is done: make an egg of it, hide it, let it be
 *           .onHalfway(one -> ...)                    // a boss: half of the time is over, and it is itself again
 *           .onBroken(one -> ...)                     // broken off, and it is itself again
 *           .begin(target);                           // false: it is growing younger already, or it is dead
 *   Unborn.isGoing(one)    Unborn.step(one)    Unborn.end(one)      // end: it is itself again now, and none of the actions run
 *
 * What it takes comes back exactly. The size is an attribute that is never saved, the weakness (Enfeebled) and the sealed abilities (SpellSeal
 * and KeySeal) are only ever laid for HOLD ticks and laid again while it lasts, so nothing is left behind by a death, a logout, an unloaded
 * chunk or a crash. A seal that somebody else laid, and that lasts longer, is left alone.
 * What it does not do: it has no look, does no damage, and does not take the creature out of the world. That is for onUnborn. Passives of the
 * lost Sequences stay. The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Unborn {

    /** What it lays on somebody lasts this long and is laid again before. */
    private static final int HOLD = 40, AGAIN = 10;
    /** Nobody gets smaller than this share of its size, or does less than this share of its damage. */
    private static final double SMALLEST = 0.08;
    private static final float WEAKEST = 0.95f;
    private static final String WEAK = "unborn";
    private static final Identifier SIZE = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "unborn");

    @FunctionalInterface
    public interface Step {
        void taken(LivingEntity one, int step);
    }

    // =========================
    // What it is like
    // =========================

    private final int steps, every;
    private float smaller = 1 / 6f, weaker = 0.15f;
    private boolean loses = true, bossesToo;
    private int rests, backEvery;
    private Predicate<LivingEntity> asLong = one -> true;
    private Step onStep = (one, step) -> {};
    private Consumer<LivingEntity> onUnborn = one -> {}, onHalfway = one -> {}, onBroken = one -> {};

    private Unborn(int steps, int every) {
        this.steps = Math.max(1, steps);
        this.every = Math.max(1, every);
    }

    public static Unborn steps(int steps, int every) { return new Unborn(steps, every); }
    public Unborn smaller(float share) { smaller = Math.max(0, share); return this; }
    public Unborn weaker(float share) { weaker = Math.max(0, share); return this; }
    public Unborn keepsAbilities() { loses = false; return this; }
    public Unborn bossesToo() { bossesToo = true; return this; }
    public Unborn asLong(Predicate<LivingEntity> rule) { asLong = rule; return this; }
    /** Default: whoever is still there after onUnborn is itself again at once. */
    public Unborn comesBack(int rests, int every) {
        this.rests = Math.max(0, rests);
        backEvery = Math.max(1, every);
        return this;
    }
    public Unborn onStep(Step action) { onStep = action; return this; }
    public Unborn onUnborn(Consumer<LivingEntity> action) { onUnborn = action; return this; }
    public Unborn onHalfway(Consumer<LivingEntity> action) { onHalfway = action; return this; }
    public Unborn onBroken(Consumer<LivingEntity> action) { onBroken = action; return this; }

    /** The first step comes after 'every' ticks. */
    public boolean begin(LivingEntity one) {
        if (!(one.level() instanceof ServerLevel sl) || !one.isAlive() || isGoing(one)) return false;
        GOING.put(one.getUUID(), new Years(this, one, sl));
        return true;
    }

    // =========================
    // Asking
    // =========================

    public static boolean isGoing(@Nullable Entity one) { return one != null && GOING.containsKey(one.getUUID()); }

    /** How many steps younger it is now, 0 for everybody else. */
    public static int step(@Nullable Entity one) {
        Years years = one == null ? null : GOING.get(one.getUUID());
        return years == null ? 0 : years.step;
    }

    /** It is itself again, now. */
    public static void end(LivingEntity one) {
        Years years = GOING.remove(one.getUUID());
        if (years != null) years.become(0);
    }

    // =========================
    // One of them
    // =========================

    private static final Map<UUID, Years> GOING = new HashMap<>();

    /** An ability it has, and from which Sequence on. */
    private record Known(Casts.Cast cast, int sequence) {}

    private static final class Years {
        final Unborn how;
        final LivingEntity one;
        final ServerLevel level;
        final int sequence;
        final List<Known> known;
        /** Those that are sealed because of this, and not because of somebody else. */
        final Set<Known> laid = new HashSet<>();
        int step, age, next;
        boolean back;

        Years(Unborn how, LivingEntity one, ServerLevel level) {
            this.how = how;
            this.one = one;
            this.level = level;
            sequence = Beyonders.sequenceOf(one);
            known = how.loses && Beyonders.isBeyonder(one) ? knownBy(one, sequence + how.steps) : List.of();
            next = how.every;
        }

        /** So many steps younger than it is. */
        void become(int steps) {
            step = steps;
            AttributeInstance size = one.getAttribute(Attributes.SCALE);
            if (size != null) {
                size.removeModifier(SIZE);
                double left = Math.max(SMALLEST, 1 - step * how.smaller);
                if (step > 0) size.addTransientModifier(new AttributeModifier(SIZE, left - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
            Enfeebled.remove(one, WEAK);
            laid.removeIf(ability -> {
                if (isLost(ability)) return false;
                if (SpellSeal.ticksLeft(one, ability.cast) <= HOLD) SpellSeal.unseal(one, ability.cast);
                return true;
            });
            hold();
        }

        boolean isLost(Known ability) { return ability.sequence < sequence + step; }

        void hold() {
            if (step == 0) return;
            Enfeebled.apply(one, WEAK, Math.min(WEAKEST, step * how.weaker), HOLD);
            for (Known ability : known) {
                if (!isLost(ability) || SpellSeal.ticksLeft(one, ability.cast) >= HOLD) continue;
                SpellSeal.seal(one, ability.cast, HOLD);
                laid.add(ability);
            }
        }

        /** False: it is over. */
        boolean tick() {
            age++;
            if (age % AGAIN == 0) hold();
            if (back) return age < next || comesBack();
            if (!how.asLong.test(one)) return over(how.onBroken);
            if (!how.bossesToo && Spells.isBoss(one) && age >= how.steps * how.every / 2) return over(how.onHalfway);
            if (age < next) return true;
            next = age + how.every;
            become(step + 1);
            how.onStep.taken(one, step);
            return step < how.steps || unborn();
        }

        /** It is itself again, and then hears why. */
        private boolean over(Consumer<LivingEntity> why) {
            become(0);
            GOING.remove(one.getUUID(), this);
            why.accept(one);
            return false;
        }

        private boolean unborn() {
            how.onUnborn.accept(one);
            if (GOING.get(one.getUUID()) != this) return false;
            if (how.backEvery == 0) return over(who -> {});
            back = true;
            next = age + how.rests;
            return true;
        }

        private boolean comesBack() {
            next = age + how.backEvery;
            become(step - 1);
            return step > 0;
        }
    }

    /** Everything it can cast that needs one of the Sequences below 'until': key forms and wheel entries alike. */
    private static List<Known> knownBy(LivingEntity one, int until) {
        String pathway = Beyonders.pathwayOf(one);
        int sequence = Beyonders.sequenceOf(one);
        List<Known> found = new ArrayList<>();
        AbilityCatalog.wheelFor(pathway, "");                                      // every wheel is known from here on
        for (PathwayAbilities.Ability ability : PathwayAbilities.of(pathway)) {
            if (ability.sequence() < sequence || ability.sequence() >= until) continue;
            found.add(new Known(cast(one, pathway, ability.key(), false, null, null, ability), ability.sequence()));
            if (ability.sneakForm()) found.add(new Known(cast(one, pathway, ability.key(), true, null, null, ability), ability.sequence()));
        }
        for (AbilityWheel wheel : AbilityWheel.registered()) {
            if (!pathway.equals(wheel.pathway())) continue;
            for (AbilityWheel.Entry entry : wheel.entries())
                if (entry.sequence() >= sequence && entry.sequence() < until) found.add(new Known(cast(one, pathway, 0, false, wheel, entry, null), entry.sequence()));
        }
        found.removeIf(ability -> !SpellSeal.canSeal(ability.cast));
        return found;
    }

    private static Casts.Cast cast(LivingEntity one, String pathway, int key, boolean sneak, @Nullable AbilityWheel wheel, AbilityWheel.@Nullable Entry entry, PathwayAbilities.@Nullable Ability ability) {
        return new Casts.Cast(one.getUUID(), "", pathway, key, sneak, wheel, entry, ability, "", Vec3.ZERO, 0);
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onUnbornServerTick(TickEvent.ServerTickEvent.Post event) {
        if (GOING.isEmpty()) return;
        for (Years years : List.copyOf(GOING.values())) {
            UUID id = years.one.getUUID();
            if (GOING.get(id) != years) continue;
            try {
                if (years.one.isRemoved() || !years.one.isAlive() || years.one.level() != years.level) end(years.one);
                else if (!years.tick()) GOING.remove(id, years);
            } catch (RuntimeException e) {
                CircleOfInevitability.LOGGER.error("Unborn failed on {}", years.one, e);
                GOING.remove(id, years);
                years.become(0);
            }
        }
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onUnbornDeath(LivingDeathEvent event) {
        if (!GOING.isEmpty()) end(event.getEntity());
    }

    @SubscribeEvent
    public static void onUnbornLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        end(event.getEntity());
    }

    @SubscribeEvent
    public static void onUnbornServerStopped(ServerStoppedEvent event) {
        GOING.clear();
    }

}
