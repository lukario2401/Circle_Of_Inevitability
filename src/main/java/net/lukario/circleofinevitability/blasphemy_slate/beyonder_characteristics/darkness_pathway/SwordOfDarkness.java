package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Dome;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LightsOut;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Wall;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Dispel;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Sword of Darkness: the key draws it, and then every press is a swing. Whoever the wave means is decided when the swing begins: jumping, flying and
 * teleporting away are all too late. Only a ward they put up before, or light of 12 and more, saves somebody.
 */
final class SwordOfDarkness {

    static final int HELD = 1200, MOOD = 60, REST = 40, TIDE = 4, LIT = 12;
    static final double WIDE = 12, FAR = 24, LONGER = 4, RING = 48;

    private static final class Held {
        long from, until;
        int swings;
        boolean hidden;
    }

    private static final Map<UUID, Held> HELD_BY = new HashMap<>();

    private SwordOfDarkness() {}

    static boolean holds(LivingEntity you) { return HELD_BY.get(you.getUUID()) instanceof Held held && held.until > you.level().getGameTime(); }

    /** To draw it, or a wave. The giant of Sequence 1 has it in its hand. */
    static int price(ServerPlayer player, int cost) {
        int sequence = DarknessPathway.sequenceOf(player);
        boolean giant = DemonicWolf.is(player) && sequence <= 1;
        if (!holds(player)) return giant ? 0 : (int) (DarknessGrowth.SWORD_DRAW.at(sequence) * DarknessPathway.cheaper(player));
        return (int) (DarknessGrowth.SWORD_WAVE.at(sequence) * DarknessPathway.cheaper(player) / (giant ? 2 : 1));
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (!holds(player)) {
            draws(player, sl);
            return AbilityWheel.Result.DONE;
        }
        if (HELD_BY.get(player.getUUID()).from > sl.getGameTime()) return AbilityWheel.Result.REFUSED;
        swings(player, sl);
        return AbilityWheel.Result.DONE;
    }

    static void draws(LivingEntity you, ServerLevel sl) {
        Held held = new Held();
        held.from = sl.getGameTime() + NightFx.SWORD_DRAWN;
        held.until = held.from + DarknessPathway.grownTime(you, 3, HELD);
        held.hidden = Concealment.isHidden(you) || Unnoticed.isUnnoticed(you) || NightDomain.of(you) instanceof NightDomain.Domain domain && domain.sequence <= 2;
        HELD_BY.put(you.getUUID(), held);
        NightFx.swordDrawn(Eyes.all(sl), you, DarknessPathway.sequenceOf(you) <= 2);
        Later.run(sl, NightFx.SWORD_DRAWN, () -> { if (you.isAlive() && holds(you)) NightFx.swordHeld(Eyes.all(sl), you, (int) (held.until - held.from), DarknessPathway.tag("sword", you)); });
    }

    /** While you hold it your Night is 10. */
    static void second(LivingEntity you) { if (holds(you)) Night.deepFor(you, 25); }

    static void swings(LivingEntity you, ServerLevel sl) {
        Held held = HELD_BY.get(you.getUUID());
        if (held == null) return;
        int sequence = DarknessPathway.sequenceOf(you);
        NightFx.Meaning meaning = sequence <= 1 ? NightFx.Meaning.values()[held.swings % 3] : null;
        boolean first = held.swings++ == 0 && held.hidden && sequence <= 2;
        float damage = DarknessGrowth.SWORD.floatAt(sequence) * (first ? 1.5f : 1) * (meaning == NightFx.Meaning.DESTRUCTION ? 1.5f : 1);
        Vec3 way = Spells.flatLook(you), from = you.position();
        boolean ring = sequence == 0;
        if (ring) NightFx.swordRing(Eyes.all(sl), you, RING);
        else NightFx.swordWave(Eyes.all(sl), you, way, WIDE, FAR);
        if (DemonicWolf.is(you) && sequence == 1) FormsFx.giantSwings(you, DemonicWolf.tag(you));
        List<LivingEntity> meant = new ArrayList<>(), beyond = new ArrayList<>();
        for (LivingEntity one : Spells.enemiesAround(you, sl, from, ring ? RING : FAR + 4 * LONGER)) {
            if (ring) meant.add(one);
            else {
                Vec3 to = one.position().subtract(from);
                double far = to.dot(way), aside = to.subtract(way.scale(far)).horizontalDistance();
                if (far < -.5 || aside > WIDE / 2 + one.getBbWidth() / 2) continue;
                (far <= FAR ? meant : beyond).add(one);
            }
        }
        boolean breaks = meaning == NightFx.Meaning.DESTRUCTION;
        meant.removeIf(one -> isSaved(you, sl, one, breaks));
        double[] far = {FAR};
        for (LivingEntity one : meant) arrives(you, sl, one, from, damage, meaning, sequence, far);
        // whoever dies in it melts and makes it longer
        beyond.sort(java.util.Comparator.comparingDouble(one -> one.distanceToSqr(from)));
        for (LivingEntity one : beyond) {
            double at = one.position().distanceTo(from);
            Later.run(sl, NightFx.WAVE_STARTS + NightFx.waveTicks(at), () -> { if (at <= far[0] && one.isAlive() && !isSaved(you, sl, one, breaks)) strikes(you, sl, one, damage, meaning, sequence, far); });
        }
    }

    private static void arrives(LivingEntity you, ServerLevel sl, LivingEntity one, Vec3 from, float damage, NightFx.Meaning meaning, int sequence, double[] far) {
        Later.run(sl, NightFx.WAVE_STARTS + NightFx.waveTicks(one.position().distanceTo(from)), () -> { if (one.isAlive()) strikes(you, sl, one, damage, meaning, sequence, far); });
    }

    private static void strikes(LivingEntity you, ServerLevel sl, LivingEntity one, float damage, NightFx.Meaning meaning, int sequence, double[] far) {
        if (meaning != null) NightFx.swordMeans(Eyes.all(sl), one, meaning);
        if (meaning == NightFx.Meaning.DESPAIR) Dispel.boons(one);
        if (meaning == NightFx.Meaning.DESTRUCTION) Dispel.statuses(one);
        DarknessPathway.strike(you, one, damage, DarknessPathway.How.THROUGH);
        if (!one.isAlive()) {
            far[0] += LONGER;
            return;
        }
        Tide.raise(you, one, TIDE);
        Moods.both(you, one, MOOD);
        if (meaning == NightFx.Meaning.ETERNAL_REST && !Sleepers.isAsleep(one)) {
            int ticks = DarknessPathway.holdFor(one, "sword_rest", DarknessPathway.great(one) ? REST / 2 : REST);
            if (ticks > 0) Sleepers.put(you, one, ticks, false);
        }
    }

    /** A ward they put up before you swung, or a light of 12 and more. */
    private static boolean isSaved(LivingEntity you, ServerLevel sl, LivingEntity one, boolean breaks) {
        if (LightsOut.light(one) >= LIT && !NightDomain.holds(you, one)) return true;
        Vec3 body = one.getBoundingBox().getCenter();
        boolean saved = false;
        for (Dome.Raised dome : Dome.raisedAt(sl, body)) {
            if (dome.owner() == you || Spells.isEnemy(one, dome.owner())) continue;
            if (breaks) Dome.close(dome.owner(), dome.name());
            else saved = true;
        }
        for (Wall.Raised wall : Wall.crossedBy(sl, you.getBoundingBox().getCenter(), body)) {
            if (wall.owner() == you || Spells.isEnemy(one, wall.owner())) continue;
            if (breaks) Wall.close(wall.owner(), wall.name());
            else saved = true;
        }
        return saved;
    }

    static void ends(LivingEntity you) {
        if (HELD_BY.remove(you.getUUID()) != null && you.level() instanceof ServerLevel sl) Eyes.all(sl).clear(you, DarknessPathway.tag("sword", you));
    }

    static void stops() { HELD_BY.clear(); }
}
