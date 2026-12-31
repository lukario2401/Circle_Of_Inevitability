package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.lukario.circleofinevitability.status.Fear;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Calm and Horror, the two ways to make somebody sink. Calm: creatures do not attack, players and bosses strike 30% weaker, and the water rises while
 * they rest; a blow ends it. Horror: creatures run away, players and bosses strike a fifth slower, and the water rises whenever they strike, cast, jump
 * or run; 3 seconds of standing still end it. A new one takes the place of the old one.
 *
 *   Moods.calm(you, target, 60)      Moods.horror(you, target, 60)      Moods.both(you, target, 60)       // ticks; half on players and bosses
 *   Moods.isCalm(one)                Moods.isInHorror(one)              Moods.ends(one)
 */
public final class Moods {

    static final int STILL = 60, REST = 40, ONCE_A_SECOND = 20, EVERY = 5;
    static final float WEAKER = .3f;
    static final double RAN = 6;
    private static final net.minecraft.resources.Identifier TREMBLES = net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique.id("darkness_horror");

    private static final class Mind {
        final LivingEntity who;
        LivingEntity by;
        long calm, horror, rested, rose, moved, still;
        Vec3 at, met;

        Mind(LivingEntity who) { this.who = who; }
    }

    private static final Map<UUID, Mind> MINDS = new HashMap<>();

    static { Casts.addAnyCasterListener((caster, sl, cast) -> deed(caster)); }

    private Moods() {}

    static void init() {}

    public static boolean isCalm(Entity who) { return MINDS.get(who.getUUID()) instanceof Mind mind && mind.calm > who.level().getGameTime(); }

    public static boolean isInHorror(Entity who) { return MINDS.get(who.getUUID()) instanceof Mind mind && mind.horror > who.level().getGameTime(); }

    /** Calm, in Horror or asleep: whoever a bell reaches. */
    public static boolean isMoved(Entity who) { return isCalm(who) || isInHorror(who) || Sleepers.isAsleep(who); }

    public static boolean calm(LivingEntity you, LivingEntity who, int ticks) { return gets(you, who, ticks, true, false); }

    public static boolean horror(LivingEntity you, LivingEntity who, int ticks) { return gets(you, who, ticks, false, true); }

    /** From Sequence 3 on some abilities give both at once: then they sink whatever they do. */
    public static boolean both(LivingEntity you, LivingEntity who, int ticks) { return gets(you, who, ticks, true, true); }

    private static boolean gets(LivingEntity you, LivingEntity who, int ticks, boolean calm, boolean horror) {
        if (!Spells.isEnemy(you, who) || !(who.level() instanceof ServerLevel sl) || who instanceof Player p && (p.isCreative() || p.isSpectator()) || horror && !calm && Fear.isImmune(who)) return false;
        boolean great = DarknessPathway.great(who);
        long now = sl.getGameTime(), until = now + (great ? Math.max(1, ticks / 2) : ticks);
        Mind mind = MINDS.computeIfAbsent(who.getUUID(), id -> new Mind(who));
        boolean same = calm == mind.calm > now && horror == mind.horror > now;
        if (!same) {
            Fear.end(who);
            mind.rested = now;
        }
        mind.by = you;
        mind.calm = calm ? Math.max(same ? mind.calm : 0, until) : 0;
        mind.horror = horror ? Math.max(same ? mind.horror : 0, until) : 0;
        mind.moved = now;
        mind.at = who.position();
        if (!same || mind.met == null) {
            mind.met = who.position();
            mind.still = now;
        }
        int left = (int) (Math.max(mind.calm, mind.horror) - now);
        TideFx.mood(Eyes.all(sl), who, calm ? horror ? TideFx.Mood.BOTH : TideFx.Mood.CALM : TideFx.Mood.HORROR, left, tag(who));
        if (calm) {
            if (who instanceof Mob mob && !great) {
                mob.setTarget(null);
                mob.getNavigation().stop();
            } else Enfeebled.apply(who, "darkness_calm", WEAKER, left);
        }
        if (horror) {
            if (!great && !calm) Fear.apply(who, you, left);
            else if (who.getAttribute(Attributes.ATTACK_SPEED) != null) who.getAttribute(Attributes.ATTACK_SPEED).addOrUpdateTransientModifier(new AttributeModifier(TREMBLES, -.2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            if (who instanceof ServerPlayer player) DarknessHud.dread(player, left);
        }
        Tide.touched(you, who);
        return true;
    }

    private static String tag(Entity who) { return "mood_" + who.getId(); }

    public static void ends(LivingEntity who) {
        Mind mind = MINDS.remove(who.getUUID());
        if (mind == null) return;
        Enfeebled.remove(who, "darkness_calm");
        if (mind.horror > 0) Fear.end(who);
        if (who.getAttribute(Attributes.ATTACK_SPEED) != null) who.getAttribute(Attributes.ATTACK_SPEED).removeModifier(TREMBLES);
        if (who.level() instanceof ServerLevel sl) TideFx.moodEnds(Eyes.all(sl), who, tag(who));
    }

    /** A blow ends Calm (Horror goes on). */
    static void struck(LivingEntity who) {
        Mind mind = MINDS.get(who.getUUID());
        if (mind == null || DarknessPathway.quiet) return;
        mind.rested = who.level().getGameTime();
        if (!isCalm(who)) return;
        if (isInHorror(who)) {
            mind.calm = 0;
            return;
        }
        ends(who);
    }

    /** They strike, cast, jump or run: in Horror the water rises, at most once a second. */
    static void deed(Entity who) {
        Mind mind = MINDS.isEmpty() ? null : MINDS.get(who.getUUID());
        if (mind == null || !isInHorror(who)) return;
        long now = who.level().getGameTime();
        mind.moved = now;
        if (now - mind.rose < ONCE_A_SECOND || !raisesItself(mind)) return;
        mind.rose = now;
        Tide.raise(mind.by, mind.who, 1);
    }

    private static boolean raisesItself(Mind mind) { return DarknessPathway.isDarkness(mind.by, 8); }

    static void tick(MinecraftServer server) {
        if (server.getTickCount() % EVERY != 0 || MINDS.isEmpty()) return;
        for (Mind mind : List.copyOf(MINDS.values())) {
            LivingEntity who = mind.who;
            long now = who.level().getGameTime();
            if (!who.isAlive() || who.isRemoved()) {
                MINDS.remove(who.getUUID());
                continue;
            }
            if (mind.calm <= now && mind.horror <= now) {
                ends(who);
                continue;
            }
            Vec3 before = mind.at;
            mind.at = who.position();
            double pace = before.subtract(mind.at).horizontalDistance() / EVERY;
            if (mind.horror > now) {
                boolean runs = who instanceof Player ? who.isSprinting() : pace > .1;
                if (runs) deed(who);
                if (pace > .02) mind.moved = mind.still = now;
                if (mind.met != null && mind.by instanceof ServerPlayer you) {
                    if (who.position().distanceTo(mind.met) > RAN && who.distanceTo(you) > mind.met.distanceTo(you.position())) {
                        mind.met = null;
                        net.lukario.circleofinevitability.advancing.Acting.did(you, "ran_away");
                    } else if (now - mind.still >= STILL && !Sleepers.isAsleep(who)) {
                        mind.met = null;
                        net.lukario.circleofinevitability.advancing.Acting.did(you, "stood_still");
                    }
                }
                // standing still helps players and bosses: a creature is not wise enough to
                if (now - mind.moved >= STILL && DarknessPathway.great(who)) {
                    mind.horror = 0;
                    if (mind.calm <= now) {
                        ends(who);
                        continue;
                    }
                }
            }
            if (mind.calm > now && now - mind.rested >= REST && raisesItself(mind)) {
                mind.rested = now;
                Tide.raise(mind.by, who, 1);
            }
        }
    }

    static void forget(LivingEntity who) { MINDS.remove(who.getUUID()); }

    static void stops() { MINDS.clear(); }

}
