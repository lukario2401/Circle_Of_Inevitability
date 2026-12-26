package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorNatures.Nature;
import net.lukario.circleofinevitability.combat.HudCounter;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Offspring;
import net.lukario.circleofinevitability.combat.Rewind;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.jspecify.annotations.Nullable;

import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Key 6 of the Chaos Primogenitor Pathway, the group Divine Mother. For a while a light in their arms eats most of every ability,
 * shot, flame and bolt that strikes them (a sword and a fist hurt as always). Once it has eaten 80 it is a little god with the nature of
 * what fed it most, and they have that nature for some minutes, or until the First Cry. How long both last grows with
 * the Sequence (waits, carried). What feeds, gives and cries what: PrimogenitorNatures.
 *
 * conceive, cry and nature take any creature, so Beyonder mobs use them too.
 */
final class PrimogenitorConception implements PrimogenitorPart {

    /** How long the light waits to be fed, and how long a little god is carried: by Sequence (0 to 3), and for a mob. */
    private static final int[] WAITS = {3600, 2400, 1800, 1200}, CARRIED = {12000, 8400, 6000, 3600};
    static final int MOB_WAITS = 800, MOB_CARRIED = 2400;
    /** The share of a hit that is eaten, how much it needs, and how much better the second Mythical Form feeds it. */
    static final float EATEN = 0.6f, FULL = 80, FORM_FEEDS = 2;
    static final int MOTHER_FORM = 3;
    /** The share of its Life that comes back when nothing fed it. */
    static final float LIFE_BACK = 0.5f;

    private static final String KEY = "divine_conception", CLOCK = "chaos_primogenitor_conception", COUNTER = "chaos_primogenitor_little_god";
    private static final int LIGHT = 0xD9EE7A;

    /** Where and how somebody was at one moment (Fate). */
    record Sample(long time, LivingEntity who, ServerLevel level, Vec3 at, Rewind.Moment how) {}

    /** What one of them holds in their arms. */
    static final class Little {
        final LivingEntity owner;
        final int life;
        /** How long it waits, and how long it is carried: as it was when it was conceived. */
        final int waits, carried;
        final Map<Nature, Float> fed = new LinkedHashMap<>();
        float eaten;
        /** Null: it is still only a light. */
        @Nullable Nature nature;
        /** Ticks since it was conceived, or since it has its nature. */
        int age;
        /** Fate: the last seconds of everybody on their side. Stars: were they sneaking a tick ago. */
        final Map<UUID, Deque<Sample>> past = new HashMap<>();
        boolean sneaked;
        /** The world its look was put into: a look does not go through a portal with them. */
        @Nullable ServerLevel seenIn;

        Little(LivingEntity owner, int life) {
            this.owner = owner;
            this.life = life;
            waits = waits(owner);
            carried = carried(owner);
        }

        int ticksLeft() { return (nature == null ? waits : carried) - age; }

        /** What fed it most so far. */
        @Nullable Nature leading() {
            Nature most = null;
            for (Map.Entry<Nature, Float> one : fed.entrySet()) if (most == null || one.getValue() > fed.get(most)) most = one.getKey();
            return most;
        }
    }

    private static final Map<UUID, Little> LITTLE = new HashMap<>();

    // =========================
    // How long
    // =========================

    /** Ticks the light in their arms waits to be fed. */
    static int waits(LivingEntity one) { return one instanceof Player ? waitsAt(ChaosPrimogenitor.sequenceOf(one)) : MOB_WAITS; }

    /** Ticks they carry a little god, and have its nature. */
    static int carried(LivingEntity one) { return one instanceof Player ? carriedAt(ChaosPrimogenitor.sequenceOf(one)) : MOB_CARRIED; }

    /** Whoever only borrows the ability has it as at Sequence 3. */
    static int waitsAt(int sequence) { return WAITS[Math.min(sequence, WAITS.length - 1)]; }

    static int carriedAt(int sequence) { return CARRIED[Math.min(sequence, CARRIED.length - 1)]; }

    // =========================
    // Divine Conception
    // =========================

    static AbilityWheel.Result divineConception(ServerPlayer player, ServerLevel sl) {
        if (!conceive(player, sl)) return ChaosPrimogenitor.refuse(player, "The light is in your arms already. Let something feed it.");
        return AbilityWheel.Result.DONE;
    }

    /** A light in their arms waits to be fed, for anyone. A little god they still carry goes. False: one is waiting already. */
    static boolean conceive(LivingEntity one, ServerLevel sl) {
        Little before = LITTLE.get(one.getUUID());
        if (before != null && before.nature == null) return false;
        if (before != null) end(before);
        int life = one instanceof Player player ? PrimogenitorLife.price(player, KEY) : ChaosPrimogenitor.LIFE.getOrDefault(KEY, 0);
        Little little = new Little(one, life);
        LITTLE.put(one.getUUID(), little);
        little.seenIn = sl;
        PrimogenitorFxHigher.conceives(one, sl, little.waits);
        if (one instanceof ServerPlayer player) {
            HudTimer.show(player, CLOCK, "Conception", little.waits, LIGHT);
            HudCounter.show(player, COUNTER, "", "Fed", 0, (int) FULL, LIGHT);
        }
        return true;
    }

    /** The light eats what it can of this blow, and the rest lands. */
    private static void eat(Little little, LivingHurtEvent event, ServerLevel sl) {
        DamageSource source = event.getSource();
        if (Spells.isPiercing(little.owner)) return;                                     // what no shield stops is not caught either
        Nature food = PrimogenitorNatures.foodOf(source, little.owner);
        if (food == null || event.getAmount() <= 0) return;
        float eaten = event.getAmount() * EATEN;
        event.setAmount(event.getAmount() - eaten);
        Vec3 from = source.getSourcePosition();
        feed(little, food, eaten, from == null ? little.owner.getBoundingBox().getCenter() : from, sl);
    }

    private static void feed(Little little, Nature food, float eaten, Vec3 from, ServerLevel sl) {
        if (PrimogenitorForms.current(little.owner) == MOTHER_FORM) eaten *= FORM_FEEDS;
        little.fed.merge(food, eaten, Float::sum);
        little.eaten += eaten;
        PrimogenitorFxHigher.eats(little.owner, sl, from, Math.min(1, little.eaten / FULL), food.rgb);
        if (little.eaten >= FULL) awakes(little, sl);
        else if (little.owner instanceof ServerPlayer player) {
            Nature leading = little.leading();
            HudCounter.show(player, COUNTER, PrimogenitorFx.SMALL + "nature_" + leading.id, leading.name, (int) little.eaten, (int) FULL, leading.rgb);
        }
    }

    /** It has a nature, and so have they. */
    private static void awakes(Little little, ServerLevel sl) {
        little.nature = little.leading();
        little.age = 0;
        PrimogenitorFxHigher.littleGod(little.owner, sl, little.nature.id, little.carried);
        if (little.owner instanceof ServerPlayer player) HudTimer.hide(player, CLOCK);
        shows(little);
        Spells.tell(little.owner, Component.literal(little.nature.name + ": " + little.nature.gives));
    }

    private static void shows(Little little) {
        if (little.owner instanceof ServerPlayer player && little.nature != null)
            HudCounter.show(player, COUNTER, PrimogenitorFx.SMALL + "nature_" + little.nature.id, little.nature.name, little.ticksLeft() / 20, 0, little.nature.rgb);
    }

    /** Its time is over. What nobody fed gives half of its Life back, and what was fed too little the share of that it still lacked. */
    private static void timeIsUp(Little little, ServerLevel sl) {
        end(little);
        PrimogenitorFxHigher.goesOut(little.owner, sl);
        if (little.nature != null) return;
        PrimogenitorLife.give(little.owner, Math.round(little.life * LIFE_BACK * (1 - little.eaten / FULL)));
        Spells.tell(little.owner, Component.literal(little.eaten <= 0 ? "Nothing fed the light. It goes out." : "The light was not fed enough. It goes out."));
    }

    private static void end(Little little) {
        LITTLE.remove(little.owner.getUUID(), little);
        if (little.nature != null) little.nature.ends(little);
        if (!(little.owner instanceof ServerPlayer player)) return;
        HudTimer.hide(player, CLOCK);
        HudCounter.hide(player, COUNTER);
    }

    // =========================
    // First Cry
    // =========================

    static AbilityWheel.Result firstCry(ServerPlayer player, ServerLevel sl) {
        if (!cry(player, sl)) return ChaosPrimogenitor.refuse(player, "There is no little god in your arms. Conceive one, and let it be fed.");
        return AbilityWheel.Result.DONE;
    }

    /** The little god cries and is gone, for anyone. False: there is none, or it has no nature yet. */
    static boolean cry(LivingEntity one, ServerLevel sl) {
        Little little = LITTLE.get(one.getUUID());
        if (little == null || little.nature == null) return false;
        end(little);
        PrimogenitorFxHigher.firstCry(one, sl, little.nature.id, little.nature.reach);
        little.nature.cries(little, sl);
        return true;
    }

    // =========================
    // Asking
    // =========================

    /** The nature they have now (sun storm winter night grave war stars fate mind), or "". */
    static String nature(LivingEntity one) {
        Little little = carriedBy(one);
        return little == null ? "" : little.nature.id;
    }

    static boolean has(LivingEntity one, String nature) {
        return !LITTLE.isEmpty() && nature(one).equals(nature);
    }

    /** It waits to be fed. */
    static boolean isWaiting(LivingEntity one) {
        Little little = LITTLE.get(one.getUUID());
        return little != null && little.nature == null;
    }

    /** What it has eaten so far. */
    static float eaten(LivingEntity one) {
        Little little = LITTLE.get(one.getUUID());
        return little == null ? 0 : little.eaten;
    }

    /** It is so many ticks older (tests). */
    static void age(LivingEntity one, int ticks) {
        Little little = LITTLE.get(one.getUUID());
        if (little != null) little.age += ticks;
    }

    /** They carry this little god from now on, as if it had been fed (tests, and whoever wants to give one). */
    static void carry(LivingEntity one, String nature, ServerLevel sl) {
        Nature its = PrimogenitorNatures.byId(nature);
        if (its == null) return;
        if (!isWaiting(one)) conceive(one, sl);
        Little little = LITTLE.get(one.getUUID());
        little.fed.clear();
        feed(little, its, FULL, one.getBoundingBox().getCenter(), sl);
    }

    /** The little god with a nature that this one carries, or null. */
    private static @Nullable Little carriedBy(@Nullable Entity one) {
        Little little = one == null || LITTLE.isEmpty() ? null : LITTLE.get(one.getUUID());
        return little == null || little.nature == null ? null : little;
    }

    // =========================
    // Events
    // =========================

    @Override public void setUp() {
        PrimogenitorNatures.setUp();
    }

    @Override public void serverTick(long time) {
        PrimogenitorNatures.tick();
        if (LITTLE.isEmpty()) return;
        for (Little little : List.copyOf(LITTLE.values())) {
            LivingEntity owner = little.owner;
            if (LITTLE.get(owner.getUUID()) != little) continue;
            if (!owner.isAlive() || owner.isRemoved() || !(owner.level() instanceof ServerLevel sl)) {
                if (!owner.isAlive() || !(owner instanceof Player)) end(little);                // a player may be between two worlds
                continue;
            }
            little.age++;
            if (little.ticksLeft() <= 0) {
                timeIsUp(little, sl);
                continue;
            }
            if (little.seenIn != sl) {
                little.seenIn = sl;
                if (little.nature == null) PrimogenitorFxHigher.conceives(owner, sl, little.ticksLeft());
                else PrimogenitorFxHigher.littleGod(owner, sl, little.nature.id, little.ticksLeft());
            }
            if (little.nature == null) continue;
            little.nature.tick(little, sl);
            if (little.age % 20 != 0) continue;
            little.nature.second(little, sl);
            shows(little);
        }
    }

    @Override public boolean attacked(LivingAttackEvent event) {
        Little little = carriedBy(event.getEntity());
        return little != null && !event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)
                && little.owner.level() instanceof ServerLevel sl && little.nature.wards(little, event.getSource(), sl);
    }

    @Override public void hurt(LivingHurtEvent event) {
        if (LITTLE.isEmpty() || !(event.getEntity().level() instanceof ServerLevel sl)) return;
        Entity by = event.getSource().getEntity();
        Offspring.Child child = Offspring.get(by);
        Little striker = carriedBy(child == null ? by : child.parent());
        if (striker != null) event.setAmount(event.getAmount() * striker.nature.strength);
        Little little = LITTLE.get(event.getEntity().getUUID());
        if (little == null) return;
        if (little.nature == null) eat(little, event, sl);
        else if (by instanceof LivingEntity living && living != little.owner && !Spells.isFriend(little.owner, living)) little.nature.struck(little, living, sl);
    }

    @Override public void damaged(LivingDamageEvent event) {
        Little striker = carriedBy(event.getSource().getEntity());
        if (striker != null && striker.owner != event.getEntity() && event.getEntity().level() instanceof ServerLevel sl)
            striker.nature.dealt(striker, event.getEntity(), Math.min(event.getAmount(), event.getEntity().getHealth()), sl);
    }

    @Override public void died(LivingDeathEvent event) {
        PrimogenitorNatures.died(event.getEntity());
        Little little = LITTLE.get(event.getEntity().getUUID());
        if (little != null) end(little);
    }

    @Override public void clearState(Player player) { drop(player); }

    @Override public void leaves(ServerPlayer player) { drop(player); }

    private static void drop(Player player) {
        Little little = LITTLE.get(player.getUUID());
        if (little != null) end(little);
    }

    @Override public void stops() {
        LITTLE.clear();
        PrimogenitorNatures.stops();
    }
}
