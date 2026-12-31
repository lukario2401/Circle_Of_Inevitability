package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Slumber;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Whoever sleeps because of the Darkness: under the water (Tide), or pulled into a dream (Dreaming). Underneath it is status/Slumber; here is who put them
 * to sleep, what wakes them, what they dream and what happens when they wake.
 */
final class Sleepers {

    /** From Sequence 7 on only a blow of this share of their health wakes whoever is under. */
    static final float WAKES = .2f, FIRST_BLOW = 1.5f;

    static final class Sleep {
        final LivingEntity who;
        final LivingEntity by;
        final boolean under;
        final long began;
        long until, deaf;                                                      // deaf: no blow wakes them before that
        /** Everybody in the same dream. */
        List<LivingEntity> with = List.of();
        /** What they dream: the last one is what shows. */
        final List<DreamsFx.Dream> dreams = new ArrayList<>();
        /** What happens as soon as they wake, however that comes about. */
        final List<Runnable> onWake = new ArrayList<>();
        boolean locked, struck;

        Sleep(LivingEntity who, LivingEntity by, boolean under, long now, int ticks) {
            this.who = who;
            this.by = by;
            this.under = under;
            this.began = now;
            this.until = now + ticks;
        }

        int left() { return (int) Math.max(0, until - who.level().getGameTime()); }
    }

    private static final Map<UUID, Sleep> ASLEEP = new HashMap<>();
    private static final String OWNER = "darkness_pathway";

    private Sleepers() {}

    static @Nullable Sleep of(Entity who) { return ASLEEP.isEmpty() ? null : ASLEEP.get(who.getUUID()); }

    static boolean isUnder(Entity who) { return of(who) instanceof Sleep sleep && sleep.under; }

    /** Because of the Darkness or of anything else. */
    static boolean isAsleep(Entity who) { return of(who) != null || Slumber.isAsleep(who); }

    /** Under the water, or in a dream: from Sequence 7 on whoever is under dreams. */
    static boolean dreams(Entity who) { return of(who) instanceof Sleep sleep && (!sleep.under || DarknessPathway.sequenceOf(sleep.by) <= 7); }

    static List<Sleep> all() { return List.copyOf(ASLEEP.values()); }

    static boolean under(LivingEntity you, LivingEntity who, int ticks) { return put(you, who, ticks, true) != null; }

    static @Nullable Sleep put(LivingEntity you, LivingEntity who, int ticks, boolean under) {
        if (ASLEEP.containsKey(who.getUUID())) ends(who, true, false);
        ticks = (int) Math.min(1 << 30, Math.round(ticks * DarknessPermissions.sleeps(who)));
        if (!Slumber.putOwned(who, ticks + 10, Slumber.Kind.ETERNAL, OWNER)) return null;
        Sleep sleep = new Sleep(who, you, under, who.level().getGameTime(), ticks);
        ASLEEP.put(who.getUUID(), sleep);
        Moods.ends(who);
        return sleep;
    }

    /** Somebody sleeps for another reason (a lullaby of another Pathway): from now on they dream for you. Null: they are awake. */
    static @Nullable Sleep adopt(LivingEntity you, LivingEntity who) {
        Sleep sleep = of(who);
        return sleep != null || !Slumber.isAsleep(who) ? sleep : put(you, who, Math.max(40, (int) (Slumber.ticksLeft(who) / DarknessPermissions.sleeps(who))), false);
    }

    /** They sleep on, for at least so long from now. */
    static void longer(Sleep sleep, int ticks) {
        long until = sleep.who.level().getGameTime() + ticks;
        if (until <= sleep.until) return;
        sleep.until = until;
        Slumber.putOwned(sleep.who, ticks + 10, Slumber.Kind.ETERNAL, OWNER);
    }

    /** Awake, now. */
    static void wake(LivingEntity who) { ends(who, false, false); }

    /** 'time': nobody woke them, it was over by itself. */
    private static void ends(LivingEntity who, boolean replaced, boolean time) {
        Sleep sleep = ASLEEP.remove(who.getUUID());
        if (sleep == null) return;
        if (OWNER.equals(Slumber.owner(who))) Slumber.wake(who);
        if (replaced || !who.isAlive() || !(who.level() instanceof ServerLevel sl)) return;
        if (!sleep.dreams.isEmpty()) DreamsFx.dreamBreaks(Eyes.all(sl), who, sleep.by, Dreaming.tag(who));
        int sequence = DarknessPathway.sequenceOf(sleep.by);
        if (sleep.under) {
            if (time && sequence <= 3) Tide.neverComesUp(sleep.by, who, sl);
            else Tide.comesUp(who);
        } else DreamsFx.wakesUp(Eyes.all(sl), who, Dreaming.tag(who));
        if (!who.isAlive()) return;
        if (sequence <= 2 && !sleep.under) {                                    // they do not find out: for two seconds they still see the dream
            Root.applyOwned(who, "darkness_still_dreams", 40, Set.of(RootRestriction.ATTACK, RootRestriction.ABILITIES));
            if (who instanceof ServerPlayer player) DarknessHud.dreams(player, 40);
        } else if (who instanceof ServerPlayer player) DarknessHud.noVeils(player);
        sleep.onWake.forEach(Runnable::run);
    }

    // ---------- a blow ----------

    /** The first blow on somebody who is under does half as much again. */
    static float strikes(LivingEntity who, float amount) {
        Sleep sleep = of(who);
        if (sleep == null || !sleep.under || sleep.struck) return amount;
        sleep.struck = true;
        return amount * FIRST_BLOW;
    }

    static void struck(LivingEntity who, @Nullable LivingEntity by, float amount) {
        Sleep sleep = of(who);
        if (sleep == null || amount <= 0 || DarknessPathway.quiet || who.level().getGameTime() < sleep.deaf) return;
        if (sleep.locked && by != sleep.by || DarknessPermissions.keepsAsleep(who, by)) return;
        if (sleep.under && DarknessPathway.sequenceOf(sleep.by) <= 7 && amount < who.getMaxHealth() * WAKES) return;
        net.lukario.circleofinevitability.combat.Later.run((ServerLevel) who.level(), 0, () -> wake(who));
    }

    static void tick(MinecraftServer server) {
        if (ASLEEP.isEmpty()) return;
        for (Sleep sleep : List.copyOf(ASLEEP.values())) {
            LivingEntity who = sleep.who;
            if (!who.isAlive() || who.isRemoved()) ASLEEP.remove(who.getUUID());
            else if (sleep.left() <= 0) ends(who, false, true);
            else if (!Slumber.isAsleep(who)) {
                if ((sleep.locked || DarknessPermissions.keepsAsleep(who, null)) && Slumber.putOwned(who, sleep.left() + 10, Slumber.Kind.ETERNAL, OWNER)) continue;      // nobody else can wake them
                ends(who, false, false);
            }
        }
    }

    static void forget(LivingEntity who) { ASLEEP.remove(who.getUUID()); }

    static void stops() { ASLEEP.clear(); }
}
