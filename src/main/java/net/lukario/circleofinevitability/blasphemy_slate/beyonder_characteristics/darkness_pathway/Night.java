package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.LightsOut;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Nocturnality;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Night is yours: from 0 to 10 how deep it is for a Darkness Beyonder where they stand. Each level: 4% more damage, 10% faster spirituality, 2%
 * cheaper abilities, 2% less damage taken. From 9 to 5 the hour fills it, from 4 on the darkness where you stand, at 0 you are the night yourself.
 *
 *   Night.of(who)                                  // 0 to 10
 *   Night.deepAt(sl, spot, 3, 200, who)            // for them and their friends it is 10 in there for 10 seconds, whatever the hour
 *   Night.deepFor(who, 25)                         // 10 wherever they go
 */
public final class Night {

    static final int MOST = 10, NETHER = 5, UNDER_A_ROOF = 4;
    /** When it gets dark, and how long each level takes (ticks). */
    private static final int DUSK = 13000, EACH = 500, FIRST_LIGHT = 23000;
    static final float DAMAGE = .04f, PRICE = .02f, REFILL = .1f, TAKEN = .02f, IN_THE_SUN = .8f;

    private record Deep(ServerLevel level, Vec3 at, double radius, long until, LivingEntity whose) {}

    private static final List<Deep> DEEP = new ArrayList<>();
    private static final Map<UUID, Long> FOR = new HashMap<>(), LIGHT = new HashMap<>();

    private Night() {}

    public static int of(LivingEntity who) {
        int night = whole(who);
        return night == 0 ? 0 : Math.max(0, night - DarknessMatchups.missing(who));
    }

    /** Before anybody stole from it. */
    private static int whole(LivingEntity who) {
        if (!DarknessPathway.isDarkness(who, 9) || LIGHT.getOrDefault(who.getUUID(), 0L) > who.level().getGameTime()) return 0;
        int sequence = DarknessPathway.sequenceOf(who);
        if (sequence == 0 || isDeep(who)) return MOST;
        Level level = who.level();
        Nocturnality.Sky sky = Nocturnality.skyAt(level, who.position(), who);
        if (sky != null) return sky == Nocturnality.Sky.DARK ? MOST : 0;
        if (Nocturnality.isForcedNight(who)) return MOST;
        if (level instanceof ServerLevel sl && Nocturnality.isForcedDay(sl, who.position())) return 0;
        if (sequence <= 4) return Math.round(MOST * (1 - LightsOut.light(who) / 15f));
        if (!level.dimensionType().hasSkyLight() || level.dimension() == Level.END) return NETHER;
        int hour = hour(level);
        if (hour > 0) return hour;
        // by day it is only where no daylight reaches, and a lamp takes from it
        if (level.getBrightness(net.minecraft.world.level.LightLayer.SKY, who.blockPosition()) > 0) return 0;
        return Math.round((UNDER_A_ROOF + 9 - sequence) * (1 - LightsOut.light(who) / 15f));
    }

    /** 1 when it gets dark, one more about every 25 seconds, 10 from midnight until the first light, 0 by day. */
    static int hour(Level level) {
        long now = time(level);
        return now < DUSK || now >= FIRST_LIGHT ? 0 : (int) Math.min(MOST, 1 + (now - DUSK) / EACH);
    }

    static long time(Level level) {
        return level instanceof ServerLevel sl ? level.dimensionType().defaultClock().map(clock -> Math.floorMod(sl.clockManager().getTotalTicks(clock), 24000L)).orElse(0L) : 0;
    }

    /** What the damage of a cast is multiplied with. */
    static float times(LivingEntity who) { return (1 + DAMAGE * of(who)) * (inTheSun(who) ? IN_THE_SUN : 1); }

    /** From 4 on the full midday sun makes everything a fifth weaker. At 0 it is night wherever you are. */
    static boolean inTheSun(LivingEntity who) {
        if (!DarknessPathway.isDarkness(who, 4) || DarknessPathway.isDarkness(who, 0) || isDeep(who)) return false;
        return Nocturnality.inDaySun(who);
    }

    // ---------- where and for whom it is always night ----------

    public static void deepAt(ServerLevel sl, Vec3 at, double radius, int ticks, LivingEntity whose) { DEEP.add(new Deep(sl, at, radius, sl.getGameTime() + ticks, whose)); }

    public static void deepFor(LivingEntity who, int ticks) { FOR.merge(who.getUUID(), who.level().getGameTime() + ticks, Math::max); }

    /** 0 wherever they go: they have clean light in their own blood. */
    static void lightFor(LivingEntity who, int ticks) { LIGHT.merge(who.getUUID(), who.level().getGameTime() + ticks, Math::max); }

    static boolean isDeep(LivingEntity who) {
        long now = who.level().getGameTime();
        if (FOR.getOrDefault(who.getUUID(), 0L) > now) return true;
        for (Deep one : DEEP)
            if (one.until > now && one.level == who.level() && one.at.distanceToSqr(who.position()) <= one.radius * one.radius && (one.whose == who || Spells.isFriend(one.whose, who))) return true;
        return NightDomain.covers(who);
    }

    static void sweep() {
        DEEP.removeIf(one -> one.until <= one.level.getGameTime());
        if (LIGHT.size() > 64) LIGHT.clear();
        if (FOR.size() > 64) FOR.clear();                                      // whoever still holds it says so again within a second
    }

    static void stops() {
        DEEP.clear();
        FOR.clear();
        LIGHT.clear();
    }
}
