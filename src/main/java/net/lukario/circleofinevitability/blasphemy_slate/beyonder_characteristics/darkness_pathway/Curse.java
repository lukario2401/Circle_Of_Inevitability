package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Misfortune;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Curse of Misfortune and Let It Happen, and the one door through which this whole Pathway gives Misfortune (status/Misfortune):
 *
 *   Curse.gives(you, who, 2, Misfortune.MAX_LEVEL)      // use this, never Misfortune.add: from Sequence 1 on the fate Pathways cannot refuse it
 *   Curse.happens(you, who, 1)                          // its next mishap now, one step worse, and everybody sees it
 *
 * While a black star stands over somebody, their luck does not get better: Misfortune only falls by the mishaps that use it up, Luck and Fortune do not rise.
 */
final class Curse {

    static final double REACH = 32, SEES = 128, WIDE = 55, CATCHING = 3, LOUD = 6, ALL = 64;
    static final int LASTS = 600, CATCHES = 2, HORROR = 40, AGAIN = 12;
    /** From Sequence 1 on they cannot turn it away. One more Pathway of fate: one more name. */
    static final Set<String> FATE = Set.of("Wheel Of Fortune", "Eternal Aeon", "Eternal Edict");

    /** The black star over somebody. */
    private static final class Star {
        final LivingEntity you, who;
        final int sequence;
        final long until;
        final Set<UUID> caught = new HashSet<>();

        Star(LivingEntity you, LivingEntity who, int sequence, long until) {
            this.you = you;
            this.who = who;
            this.sequence = sequence;
            this.until = until;
        }
    }

    private static final Map<UUID, Star> STARS = new HashMap<>();
    private static @Nullable LivingEntity shown;

    static {
        FortuneBars.addRule((who, bar, before, after) -> {
            if (STARS.isEmpty() || !hasStar(who)) return after;
            return switch (bar) {
                case MISFORTUNE -> after < before && !Misfortune.isBeingUsed() ? before : after;
                case LUCK, FORTUNE -> Math.min(before, after);
                case HEX -> after;
            };
        });
        Misfortune.addListener((victim, mishap, source) -> {
            if (!(victim.level() instanceof ServerLevel sl)) return;
            if (shown == victim || DarknessPathway.isDarkness(source, 9)) MisfortuneFx.mishap(Eyes.all(sl), victim);
            MisfortuneIsMe.happened(victim, sl);
        });
    }

    private Curse() {}

    static void init() {}

    // ---------- giving it ----------

    /** So much more Misfortune, 'most' at most. Returns what it has now, 0 for whoever cannot have any. */
    static int gives(LivingEntity you, LivingEntity who, int levels, int most) {
        if (DarknessPathway.isDarkness(you, 1) && FATE.contains(DarknessPathway.pathwayOf(who))) return Misfortune.addCertain(who, you, levels, most);
        return Misfortune.add(who, you, levels, most, 600);
    }

    /** Its next mishap, now. False: it has none, or nothing happens to it. */
    static boolean happens(LivingEntity who, int worse) {
        LivingEntity before = shown;
        shown = who;
        try {
            return Misfortune.happensNow(who, worse) != null;
        } finally {
            shown = before;
        }
    }

    // ---------- Curse of Misfortune ----------

    static boolean hasStar(LivingEntity who) { return STARS.containsKey(who.getUUID()); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (DarknessPathway.sequenceOf(player) == 0) {
            int many = 0;
            for (LivingEntity one : Spells.enemiesInSight(player, sl, SEES, WIDE)) if (!hasStar(one) && curses(player, sl, one)) many++;
            return many > 0 ? AbilityWheel.Result.DONE : DarknessPathway.refuse(player, "You see nobody whose luck you could take.");
        }
        LivingEntity target = Spells.aimEnemy(player, sl, DarknessPathway.grownReach(player, 4, REACH));
        if (target == null) return DarknessPathway.refuse(player, "Look at the enemy whose luck shall run out.");
        if (hasStar(target)) return DarknessPathway.refuse(player, "The black star is already there.");
        return curses(player, sl, target) ? AbilityWheel.Result.DONE : DarknessPathway.refuse(player, "Misfortune does not stay on it.");
    }

    static boolean curses(LivingEntity you, ServerLevel sl, LivingEntity target) {
        int sequence = DarknessPathway.sequenceOf(you);
        if (gives(you, target, DarknessGrowth.CURSE.intAt(sequence), Misfortune.TOP) <= 0) return false;
        int ticks = DarknessPathway.grownTime(you, 4, DarknessPathway.great(target) ? LASTS / 2 : LASTS);
        STARS.put(target.getUUID(), new Star(you, target, sequence, sl.getGameTime() + ticks));
        MisfortuneFx.star(sequence <= 2 && you instanceof ServerPlayer player ? Eyes.only(player) : Eyes.all(sl), target, ticks, tag(target));
        Tide.touched(you, target);
        return true;
    }

    private static String tag(LivingEntity who) { return DarknessPathway.tag("star", who); }

    static void ends(LivingEntity who) {
        if (STARS.remove(who.getUUID()) != null && who.level() instanceof ServerLevel sl) Eyes.all(sl).clear(who, tag(who));
    }

    static void tick(long tick) {
        if (STARS.isEmpty() || tick % 5 != 0) return;
        for (Star star : List.copyOf(STARS.values())) {
            if (!star.who.isAlive() || star.who.isRemoved() || !(star.who.level() instanceof ServerLevel sl) || sl.getGameTime() >= star.until) {
                ends(star.who);
                continue;
            }
            if (star.sequence > 3 || star.you.level() != sl) continue;
            // it is catching: once for everybody who comes near
            for (LivingEntity one : Spells.enemiesAround(star.you, sl, star.who.position(), CATCHING + star.who.getBbWidth() / 2)) {
                if (one == star.who || !star.caught.add(one.getUUID()) || gives(star.you, one, CATCHES, Misfortune.MAX_LEVEL) <= 0) continue;
                MisfortuneFx.starCatches(star.sequence <= 2 && star.you instanceof ServerPlayer player ? Eyes.only(player) : Eyes.all(sl), star.who, one);
            }
        }
    }

    // ---------- Let It Happen ----------

    static AbilityWheel.Result letItHappen(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> targets = new ArrayList<>();
        if (DarknessPathway.sequenceOf(player) == 0) {
            for (LivingEntity one : Spells.enemiesAround(player, sl, player.position(), ALL)) if (Misfortune.level(one) > 0) targets.add(one);
        } else {
            LivingEntity target = Spells.aimEnemy(player, sl, DarknessPathway.grownReach(player, 4, REACH));
            if (target != null && Misfortune.level(target) > 0) targets.add(target);
        }
        if (targets.isEmpty()) return DarknessPathway.refuse(player, "Nobody there has Misfortune.");
        letsHappen(player, sl, targets);
        return AbilityWheel.Result.DONE;
    }

    static void letsHappen(LivingEntity you, ServerLevel sl, List<LivingEntity> targets) {
        int sequence = DarknessPathway.sequenceOf(you);
        boolean secret = sequence <= 2 && you instanceof ServerPlayer;
        MisfortuneFx.closesHand(secret ? Eyes.only((ServerPlayer) you) : Eyes.all(sl), you);
        for (LivingEntity one : targets) {
            MisfortuneFx.starFalls(Eyes.all(sl), one, tag(one));
            Later.run(sl, MisfortuneFx.STAR_STRIKES, () -> {
                if (!you.isAlive() || !one.isAlive() || one.level() != sl) return;
                ends(one);
                Runnable falls = () -> {
                    happens(one, 1);
                    DarknessPathway.strike(you, one, DarknessGrowth.HAPPENS.floatAt(sequence), DarknessPathway.How.PLAIN);
                };
                if (secret) nobodyKnows(you, one, falls);
                else falls.run();
                if (sequence <= 3) for (LivingEntity near : Spells.enemiesAround(you, sl, one.position(), LOUD)) Moods.horror(you, near, HORROR);
                if (sequence <= 1) for (int i = 1; i <= 2; i++) Later.run(sl, AGAIN * i, () -> { if (one.isAlive() && one.level() == sl) nobodyKnows(you, one, () -> happens(one, 1)); });
            });
        }
    }

    /** Whatever 'deed' does to it: a creature that had not noticed you before does not learn that it was you. */
    static void nobodyKnows(LivingEntity you, LivingEntity who, Runnable deed) {
        if (!(who instanceof Mob mob) || BlackCrescent.hasNoticed(who, you)) {
            deed.run();
            return;
        }
        LivingEntity hunted = mob.getTarget(), by = mob.getLastHurtByMob();
        deed.run();
        if (!mob.isAlive()) return;
        Provoked.forgive(mob, you);
        mob.setLastHurtByMob(by);
        mob.setLastHurtByPlayer((net.minecraft.world.entity.player.Player) null, 0);
        mob.setTarget(hunted);
    }

    static void forget(LivingEntity who) {
        STARS.remove(who.getUUID());
        STARS.values().removeIf(star -> star.you == who);
    }

    static void stops() { STARS.clear(); }
}
