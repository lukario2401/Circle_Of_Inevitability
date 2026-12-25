package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.CertainDamage;
import net.lukario.circleofinevitability.combat.DamageLimit;
import net.lukario.circleofinevitability.combat.Likeness;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.status.DeathWard;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.Rot;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/**
 * Ragnarok, the last entry of the Second Law Pathway (key 7, Sequence 0). A minute in which every enemy in the field rots faster
 * and faster, then the end of whoever is mostly gone, and of everything the caster kept in reserve. Its enemies
 * may run, or stop it: kill the caster's last body, or drive them over the edge. The caster cannot leave by themself.
 *
 * What is public here is for whoever brings a Ragnarok of another kind (The Last Hourglass): begin, stop, isRunning,
 * addRival, bossLoses, ashFalls.
 */
public final class SecondLawRagnarok {

    static final double RADIUS = 96;
    static final int SECONDS = 60;
    /** Rot in the first and in the last second. It comes to 60 in all. */
    static final float ROT_FIRST = 0.5f, ROT_LAST = 1.5f;
    /** At the last horn: this much Rot is the end. Below it each point costs 1% of max health, half of that for a boss. */
    static final float ENDS_AT = 75f, BOSS_SHARE = 0.5f;
    /** Over the edge so soon after an enemy's blow (ticks), or this far in one tick (blocks) with no cast of their own just before: driven out. */
    static final int DRIVEN_TICKS = 60;
    private static final double DRIVEN_JUMP = 8;
    private static final int OWN_CAST = 40;

    static final String TITLE = "Ragnar\u00f6k";
    private static final String TIMER = "second_law_ragnarok";
    private static final int RGB = 0x6B5A8A;

    private static final class Twilight {
        final LivingEntity caster;
        final ServerLevel sl;
        final Vec3 center;
        final double radius;
        final long began;
        final Set<UUID> told = new HashSet<>();
        Vec3 last;
        int seconds;

        Twilight(LivingEntity caster, ServerLevel sl, double radius) {
            this.caster = caster;
            this.sl = sl;
            this.center = this.last = caster.position();
            this.radius = radius;
            this.began = sl.getGameTime();
        }

        boolean covers(Vec3 at) {
            return at.distanceToSqr(center) <= radius * radius;
        }
    }

    private static final Map<UUID, Twilight> RUNNING = new HashMap<>();
    private static final List<Predicate<LivingEntity>> RIVALS = new CopyOnWriteArrayList<>();

    private SecondLawRagnarok() {}

    // =========================
    // Beginning and stopping
    // =========================

    /** False if theirs has begun already. */
    static boolean begin(LivingEntity caster, ServerLevel sl) {
        return begin(caster, sl, RADIUS);
    }

    /** The same, this wide. False if theirs has begun already, or another kind of it has (addRival). */
    public static boolean begin(LivingEntity caster, ServerLevel sl, double radius) {
        if (isRunning(caster) || !caster.isAlive() || RIVALS.stream().anyMatch(rival -> rival.test(caster))) return false;
        Twilight twilight = new Twilight(caster, sl, radius);
        RUNNING.put(caster.getUUID(), twilight);
        SecondLawFxHighest.ragnarok(sl, caster, twilight.center, radius, SECONDS * 20);
        tellInside(twilight);
        return true;
    }

    /** One of this Pathway's own is running round them. */
    public static boolean isRunning(LivingEntity caster) {
        return RUNNING.containsKey(caster.getUUID());
    }

    /** Another kind of Ragnarok: while it says it runs for someone, theirs of this kind cannot begin. Once, as the mod starts. */
    public static void addRival(Predicate<LivingEntity> running) {
        RIVALS.add(running);
    }

    /** Whether stepping out of this carrier would take the caster out of their own Ragnarok. */
    static boolean keepsIn(LivingEntity caster, LivingEntity carrier) {
        Twilight twilight = RUNNING.get(caster.getUUID());
        return twilight != null && (carrier.level() != twilight.sl || !twilight.covers(carrier.position()));
    }

    /** It stops before its end: nothing ends, and nothing is lost but the price. */
    public static void stop(LivingEntity caster) {
        Twilight twilight = RUNNING.remove(caster.getUUID());
        if (twilight == null) return;
        SecondLawEnd.hideTimer(twilight.sl, twilight.told, TIMER);
        SecondLawFxHighest.ragnarokStopped(twilight.sl, twilight.center, twilight.radius);
        for (UUID id : twilight.told) {
            if (twilight.sl.getServer().getPlayerList().getPlayer(id) instanceof LivingEntity one) Spells.tell(one, Component.literal(TITLE + " has been stopped."));
        }
    }

    static void clear() {
        RUNNING.clear();
    }

    private static void tellInside(Twilight twilight) {
        int left = (SECONDS - twilight.seconds) * 20;
        SecondLawEnd.showInside(twilight.sl, twilight.center, twilight.radius, twilight.told, TIMER, TITLE, left, RGB,
                TITLE + ". At the last horn whatever has " + Math.round(ENDS_AT) + " Rot or more ends. Leave the field, kill "
                        + twilight.caster.getDisplayName().getString() + " or drive them out of it.");
    }

    // =========================
    // The minute
    // =========================

    static void tick() {
        for (Twilight twilight : List.copyOf(RUNNING.values())) {
            if (!isHeld(twilight)) {
                stop(twilight.caster);
                continue;
            }
            long age = twilight.sl.getGameTime() - twilight.began;
            if (age > 0 && age % 20 == 0) second(twilight);
        }
    }

    /** Whether the caster is still there. One who walks, flies or blinks over the edge stands where they were before; one who was driven over it is out. */
    private static boolean isHeld(Twilight twilight) {
        LivingEntity caster = twilight.caster;
        if (!Spells.casterStillHere(caster, twilight.sl) || Exile.isExiled(caster)) return false;
        Vec3 at = caster.position();
        if (twilight.covers(at)) {
            twilight.last = at;
            return true;
        }
        if (isDriven(twilight, at)) return false;
        caster.stopRiding();
        caster.setDeltaMovement(Vec3.ZERO);
        caster.hurtMarked = true;
        if (!Teleport.of(caster).ignoringTeleportRoots().fallGuard(40).go(twilight.sl, twilight.last)) return false;
        Spells.tell(caster, Component.literal("You cannot leave the field before the last horn."));
        return true;
    }

    private static boolean isDriven(Twilight twilight, Vec3 at) {
        LivingEntity caster = twilight.caster, by = caster.getLastHurtByMob();
        if (by != null && by != caster && caster.tickCount - caster.getLastHurtByMobTimestamp() <= DRIVEN_TICKS) return true;
        Casts.Cast cast = Casts.last(caster);
        return at.distanceTo(twilight.last) > DRIVEN_JUMP && (cast == null || cast.age(twilight.sl) > OWN_CAST);
    }

    static float rotIn(int second) {
        return ROT_FIRST + (ROT_LAST - ROT_FIRST) * second / (SECONDS - 1);
    }

    private static void second(Twilight twilight) {
        tellInside(twilight);
        for (LivingEntity one : enemies(twilight)) Rot.add(one, twilight.caster, rotIn(twilight.seconds));
        twilight.seconds++;
        SecondLawFxHighest.ragnarokCounts(twilight.sl, twilight.center, twilight.radius, SECONDS - twilight.seconds);
        if (twilight.seconds >= SECONDS) lastHorn(twilight);
    }

    /** For the tests: so many seconds of it now. */
    static void pass(LivingEntity caster, int seconds) {
        for (int i = 0; i < seconds; i++) {
            Twilight twilight = RUNNING.get(caster.getUUID());
            if (twilight != null) second(twilight);
        }
    }

    /** Every enemy in it, except animals and villagers whom the caster's Strain spares. */
    private static List<LivingEntity> enemies(Twilight twilight) {
        LivingEntity caster = twilight.caster;
        boolean spares = Strain.own(caster).sparesHarmless;
        List<LivingEntity> all = Spells.enemiesAround(caster, twilight.sl, twilight.center, twilight.radius);
        all.removeIf(one -> Likeness.bodyOf(one) != null || spares && Cases.isHarmless(one, caster) && !SecondLawDecline.isPower(one));
        return all;
    }

    // =========================
    // The end
    // =========================

    private static void lastHorn(Twilight twilight) {
        LivingEntity caster = twilight.caster;
        RUNNING.remove(caster.getUUID());
        SecondLawEnd.hideTimer(twilight.sl, twilight.told, TIMER);
        SecondLawFxHighest.ragnarokEnds(twilight.sl, twilight.center, twilight.radius);
        for (LivingEntity one : enemies(twilight)) if (one.isAlive()) judge(caster, one);
        // no exceptions
        SecondLawBodies.endAll(caster);
        Colonies.spendAll(caster);
        Spells.tell(caster, Component.literal("It is over. Nothing you kept in reserve is left."));
    }

    static void judge(LivingEntity caster, LivingEntity one) {
        float rot = Rot.of(one);
        if (rot <= 0) return;
        float loss = one.getMaxHealth() * rot / 100;
        if (SecondLawEnd.isBoss(one)) bossLoses(caster, one, BOSS_SHARE);
        else if (rot >= ENDS_AT) Spells.execute(caster, one);
        else loses(caster, one, loss);
    }

    /** What the end takes from a boss: 'share' of its Rot, in percent of its max health, and never its last point of health. */
    public static void bossLoses(LivingEntity caster, LivingEntity boss, float share) {
        float loss = boss.getMaxHealth() * Rot.of(boss) / 100 * share;
        DamageLimit.run(boss, Math.max(0, boss.getHealth() - 1), () -> loses(caster, boss, loss));
    }

    /** Ash in the air round everyone within 'radius' of 'at': 'each' flakes for each of them, seen by them alone. Looks only. */
    public static void ashFalls(ServerLevel sl, Vec3 at, double radius, int each) {
        SecondLawFxHighest.ashFalls(sl, at, radius, each);
    }

    /** Whatever it wears. A ward it had before may still save it. */
    private static void loses(LivingEntity caster, LivingEntity one, float loss) {
        CertainDamage.strike(caster, one, loss, DeathWard.snapshot(one));
    }
}
