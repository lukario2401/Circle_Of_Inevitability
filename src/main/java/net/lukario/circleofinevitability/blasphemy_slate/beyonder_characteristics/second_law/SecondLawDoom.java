package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.combat.CertainDamage;
import net.lukario.circleofinevitability.combat.Companion;
import net.lukario.circleofinevitability.combat.DamageLimit;
import net.lukario.circleofinevitability.combat.FalseBody;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Ray;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.DeathWard;
import net.lukario.circleofinevitability.status.Invulnerable;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Rot;
import net.lukario.circleofinevitability.status.Substitute;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Key 6 of the Second Law Pathway: Certain Death, Sure Hit, Withering Palm, Grave Dirt. A strike is certain to hit or certain to kill,
 * never both: Certain Death shows its line for a second and takes a stand-in as gladly as the real one; Sure Hit finds the body
 * it was meant for wherever that is by then, but wards and lives in reserve save from it as from any blow.
 *
 * What is public here is for whoever deals these blows by other means (The Last Hourglass): touchedByDeath, struckForSure, isDying.
 */
public final class SecondLawDoom implements SecondLawPart {

    static final int CERTAIN_DEATH_COST = 14000, SURE_HIT_COST = 7000, PALM_COST = 9000, DIRT_COST = 6000;

    // Certain Death
    static final double DEATH_RANGE = 64, DEATH_WIDTH = 0.5;
    static final int DEATH_GATHERS = 20;
    /** From this Sequence on nobody dies of a touch. */
    static final int GREAT = 4;
    static final float DEATH_LOSS = 0.40f, DEATH_LOSS_STRONGER = 0.20f, DEATH_LOSS_BOSS = 0.08f, DEATH_ROT_BOSS = 15f;
    /** Dying: this share of max health each second, for so many seconds. */
    static final float DYING_LOSS = 0.015f;
    static final int DYING_SECONDS = 30, DYING_SHORT = 10;

    // Sure Hit
    static final double SURE_RANGE = 48;
    static final float SURE_DAMAGE = 30f;
    /** It finds whoever was looked at this long ago (ticks), round any corner. */
    static final int SEEN_FOR = 100;
    private static final int SEEN_EVERY = 4;
    private static final double SURE_CONE = 10;
    static final int ARM_TICKS = 200, ARM_BLOWS = 3;
    static final double ARM_REACH = 16, ARM_CONE = 35;
    /** Only a swing this full carries it. */
    private static final float ARM_CHARGE = 0.8f;
    private static final int ARM_MOB_EVERY = 20;

    // Withering Palm
    static final int PALM_TICKS = 60;
    static final float PALM_ROT = 10f;
    /** What comes from within so many degrees of straight ahead meets the palm. */
    static final double PALM_ANGLE = 70;
    static final double PALM_SHOTS = 4, PALM_TOUCH = 1.6;
    private static final int PALM_TOUCH_EVERY = 20;

    // Grave Dirt
    static final int DIRT_PIECES = 12;
    static final double DIRT_RANGE = 40, DIRT_SPREAD = 3.5, DIRT_WIDTH = 0.25;
    static final float DIRT_DAMAGE = 8f, DIRT_ROT = 2f;
    private static final int DIRT_DEPTH = 2;

    private static final String DYING_TIMER = "second_law_dying", ARM_TIMER = "second_law_sure_arm", PALM_TIMER = "second_law_palm";
    private static final int DEATH_RGB = 0x3E7A55, SURE_RGB = 0xB8901F, PALM_RGB = 0x6E86B8;

    private static final class Dying {
        final LivingEntity who, by;
        int left;                                               // seconds
        /** Begun from outside this Pathway (touchedByDeath with 'lent'): it leaves a boss its last point of health, and shows no clock. */
        final boolean lent;

        Dying(LivingEntity who, LivingEntity by, boolean lent) {
            this.who = who;
            this.by = by;
            this.lent = lent;
        }
    }

    private static final class Arm {
        final LivingEntity caster;
        final long until;
        int blows = ARM_BLOWS;
        long swung, struck = -1;

        Arm(LivingEntity caster) {
            this.caster = caster;
            this.until = caster.level().getGameTime() + ARM_TICKS;
        }
    }

    private record Palm(LivingEntity caster, ServerLevel sl, long until) {}

    private record Seen(LivingEntity target, long at) {}

    private static final Map<UUID, Dying> DYING = new HashMap<>();
    private static final Map<UUID, Arm> ARMS = new HashMap<>();
    private static final Map<UUID, Palm> PALMS = new HashMap<>();
    private static final Map<UUID, Seen> SEEN = new HashMap<>();
    /** Who is being struck for sure right now: no stand-in takes it. */
    private static final Set<UUID> SURE = new HashSet<>();
    private static int ticks;

    @Override public void setUp() {
        Substitute.addSuppression(one -> !SURE.isEmpty() && SURE.contains(one.getUUID()));
        Rot.addListener(new Rot.Listener() {
            @Override public void purified(LivingEntity target, @Nullable LivingEntity purifier, float taken) {
                if (taken > 0 || Rot.of(target) <= 0) stopDying(target);        // it has Rot and lost none: something forbids it
            }
        });
    }

    // =========================
    // Certain Death
    // =========================

    static AbilityWheel.Result certainDeath(ServerPlayer player, ServerLevel sl) {
        certainDeath(player, sl, player.getLookAngle());
        return AbilityWheel.Result.DONE;
    }

    /** It gathers for a second along a line that no longer moves, then the beam goes through everyone who still stands on it. */
    static void certainDeath(LivingEntity caster, ServerLevel sl, Vec3 direction) {
        int gathers = SecondLawTime.skipsBeginning(caster) ? 0 : DEATH_GATHERS;
        if (gathers > 0) SecondLawFxHighest.certainDeathGathers(sl, caster, gathers);
        Ray.from(caster.getEyePosition(), direction).range(DEATH_RANGE).width(DEATH_WIDTH).warning(gathers).pierces()
                .onFire((from, to) -> SecondLawFxHighest.certainDeath(sl, caster, from, to))
                .onHit((target, at) -> touchedByDeath(caster, target))
                .fire(caster, sl);
    }

    /** What Certain Death does to whoever it touches, by who they are (Burst uses it too). */
    public static void touchedByDeath(LivingEntity caster, LivingEntity target) {
        touchedByDeath(caster, target, false);
    }

    /**
     * The same by who they are. lent: from something that is not this Pathway's own (The Last Hourglass). Then neither the
     * touch nor the Dying it starts takes a boss below 1 health, the Dying shows its victim no clock, and nothing makes the
     * touch miss: whoever should have died and lost nothing (a blow that went wide, a dodge) dies all the same.
     */
    public static void touchedByDeath(LivingEntity caster, LivingEntity target, boolean lent) {
        if (!(target.level() instanceof ServerLevel sl) || !target.isAlive() || target instanceof Player player && (player.isSpectator() || player.getAbilities().invulnerable)) return;
        if (standInDies(caster, target, sl)) return;
        int its = SequenceGap.sequenceOf(target);
        if (isStandIn(target)) {
            dies(caster, target, sl, lent);
        } else if (Spells.isBoss(target) && !(target instanceof Player)) {
            if (Rot.scaled(target, caster, DEATH_ROT_BOSS) > 0) Rot.addExactly(target, caster, DEATH_ROT_BOSS);        // unless nothing decays it
            loses(caster, target, DEATH_LOSS_BOSS, lent);
            startDying(caster, target, sl, DYING_SHORT, lent);
        } else if (its > GREAT) {
            dies(caster, target, sl, lent);
        } else {
            boolean stronger = SequenceGap.stronger(target, caster);
            loses(caster, target, stronger ? DEATH_LOSS_STRONGER : DEATH_LOSS);
            startDying(caster, target, sl, stronger ? DYING_SHORT : DYING_SECONDS, lent);
        }
    }

    /** The beam does not care whom it kills: a stand-in that is ready, or an Avatar, dies and the real one lives. */
    private static boolean standInDies(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        DamageSource source = caster instanceof Player player ? caster.damageSources().playerAttack(player) : caster.damageSources().mobAttack(caster);
        if (Substitute.takeSnapshot(target, Substitute.snapshot(target), source, Spells.lethal(target))) return true;
        LivingEntity avatar = Spells.nearest(SecondLawBodies.avatars(target).stream().filter(one -> one != target && one.isAlive()).toList(), target);
        if (avatar == null) return false;
        dies(caster, avatar, avatar.level() instanceof ServerLevel its ? its : sl);
        return true;
    }

    /** Somebody's clone, summon, decoy or false body. */
    private static boolean isStandIn(LivingEntity one) {
        return Marionette.isSummoned(one) || Construct.isBuilt(one) || FalseBody.isFalse(one) || Companion.ownerOf(one) != null;
    }

    /** Dead, unless a stand-in dies for it. It pierces: no ward or second life of its own answers. Asked once: never twice for one beam. */
    private static void dies(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        SecondLawFxHighest.certainlyDies(sl, target);
        Spells.strikeThrough(caster, target, Spells.lethal(target));
    }

    /** The same. lent: if it was made to miss and lost nothing by it, it dies of what no miss avoids. */
    private static void dies(LivingEntity caster, LivingEntity target, ServerLevel sl, boolean lent) {
        float before = target.getHealth() + target.getAbsorptionAmount();
        dies(caster, target, sl);
        if (!lent || !target.isAlive() || target.isInvulnerable() || Invulnerable.isGranted(target)) return;
        if (target.getHealth() + target.getAbsorptionAmount() >= before) CertainDamage.strike(caster, target, Spells.lethal(target), null);
    }

    /** This share of its max health, whatever it wears. A ward it already had may still save it. */
    private static void loses(LivingEntity caster, LivingEntity target, float share) {
        float loss = target.getMaxHealth() * share;
        if (caster.level() == target.level()) CertainDamage.strike(caster, target, loss, DeathWard.snapshot(target));
        else target.hurt(target.damageSources().magic(), loss);
    }

    /** The same. lent: a boss keeps its last point of health. */
    private static void loses(LivingEntity caster, LivingEntity target, float share, boolean lent) {
        if (lent && SecondLawEnd.isBoss(target)) DamageLimit.run(target, Math.max(0, target.getHealth() - 1), () -> loses(caster, target, share));
        else loses(caster, target, share);
    }

    // =========================
    // Dying
    // =========================

    private static void startDying(LivingEntity caster, LivingEntity target, ServerLevel sl, int seconds, boolean lent) {
        if (!target.isAlive()) return;
        Dying old = DYING.get(target.getUUID());
        Dying dying = new Dying(target, caster, lent && (old == null || old.lent));          // a lent one never softens this Pathway's own
        dying.left = Math.max(seconds, old == null ? 0 : old.left);
        DYING.put(target.getUUID(), dying);
        SecondLawFxHighest.dying(sl, target, dying.left * 20);
        if (target instanceof Player player && !dying.lent) HudTimer.show(player, DYING_TIMER, "Dying", dying.left * 20, DEATH_RGB);
    }

    /** Certain Death touched it and it lives: it loses a little of its health each second. */
    public static boolean isDying(LivingEntity entity) {
        return DYING.containsKey(entity.getUUID());
    }

    /** All that Dying still had to take, now. False if it is not Dying. */
    static boolean finishDying(LivingEntity target) {
        Dying dying = DYING.get(target.getUUID());
        if (dying == null) return false;
        stopDying(target);
        loses(dying.by, target, DYING_LOSS * dying.left, dying.lent);
        return true;
    }

    /** Purity takes it off, and nothing else does. */
    private static void stopDying(LivingEntity target) {
        if (DYING.remove(target.getUUID()) == null) return;
        if (target instanceof Player player) HudTimer.hide(player, DYING_TIMER);
        if (target.level() instanceof ServerLevel sl) SecondLawFxHighest.dying(sl, target, 0);
    }

    private static void dyingSecond(Dying dying) {
        if (!dying.who.isAlive() || dying.who.isRemoved()) {
            DYING.remove(dying.who.getUUID());
            return;
        }
        loses(dying.by, dying.who, DYING_LOSS, dying.lent);
        if (--dying.left <= 0) stopDying(dying.who);
    }

    // =========================
    // Sure Hit
    // =========================

    static AbilityWheel.Result sureHit(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = sureTarget(player, sl);
        if (target == null) return SecondLaw.refuse(player, "Look at an enemy: it has to be seen once.");
        sureHit(player, target, sl);
        return AbilityWheel.Result.DONE;
    }

    /** The enemy looked at, the one nearest to the crosshair, or the one looked at a moment ago, wherever it has gone since. */
    static @Nullable LivingEntity sureTarget(LivingEntity caster, ServerLevel sl) {
        LivingEntity aimed = Spells.aimEnemy(caster, sl, SURE_RANGE);
        if (aimed == null) aimed = nearestToAim(caster, sl, SURE_RANGE, SURE_CONE);
        if (aimed != null) return aimed;
        Seen seen = SEEN.get(caster.getUUID());
        return seen != null && seen.at + SEEN_FOR >= sl.getGameTime() && Spells.casterStillHere(seen.target, sl) && Spells.isEnemy(caster, seen.target)
                && Spells.distanceToBody(seen.target, caster.getEyePosition()) <= SURE_RANGE ? seen.target : null;
    }

    private static @Nullable LivingEntity nearestToAim(LivingEntity caster, ServerLevel sl, double range, double cone) {
        Vec3 eye = caster.getEyePosition(), look = caster.getLookAngle();
        return Spells.enemiesInSight(caster, sl, range, cone).stream()
                .max(Comparator.comparingDouble(one -> one.getBoundingBox().getCenter().subtract(eye).normalize().dot(look))).orElse(null);
    }

    /** The beam at once, and an arm that carries it for a while. */
    static void sureHit(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        SecondLawFxHighest.sureHit(sl, caster, wayTo(caster, target, sl), target);
        struckForSure(caster, target, SURE_DAMAGE * SecondLaw.growth(caster, SecondLaw.DOOMED_ONE));
        ARMS.put(caster.getUUID(), new Arm(caster));
        SecondLawFxHighest.sureHitArm(sl, caster, ARM_TICKS);
        showArm(ARMS.get(caster.getUUID()));
    }

    /** One Sure Hit strike on this body, wherever it is by now (Burst uses it too). */
    public static void struckForSure(LivingEntity caster, LivingEntity target, float damage) {
        if (!target.isAlive()) return;
        Cases.infect(target, caster, true);
        boolean first = SURE.add(target.getUUID());
        try {
            Spells.strike(caster, target, damage);
        } finally {
            if (first) SURE.remove(target.getUUID());
        }
    }

    /** From the caster to the target round whatever stands between them: at most two corners, through a crack if there is no way. */
    static List<Vec3> wayTo(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        Vec3 from = caster.getEyePosition().add(0, -0.3, 0), to = target.getBoundingBox().getCenter();
        if (Spells.clearLine(caster, sl, from, to)) return List.of(from, to);
        List<Vec3> best = null;
        double shortest = Double.MAX_VALUE;
        for (double away : new double[]{2, 4, 8}) {
            for (int side = 0; side < 8; side++) {
                for (int up = 0; up <= 2; up++) {
                    Vec3 corner = to.add(Vec3.directionFromRotation(-40f * up, side * 45f).scale(away));
                    if (!Spells.clearLine(caster, sl, corner, to)) continue;
                    Vec3 before = Spells.clearLine(caster, sl, from, corner) ? null : from.add(0, corner.y - from.y + 2, 0);
                    if (before != null && (!Spells.clearLine(caster, sl, from, before) || !Spells.clearLine(caster, sl, before, corner))) continue;
                    List<Vec3> way = before == null ? List.of(from, corner, to) : List.of(from, before, corner, to);
                    double length = 0;
                    for (int i = 1; i < way.size(); i++) length += way.get(i).distanceTo(way.get(i - 1));
                    if (length >= shortest) continue;
                    shortest = length;
                    best = way;
                }
            }
            if (best != null) return best;
        }
        return List.of(from, to);
    }

    /** How many blows the arm still carries. */
    static int armBlows(LivingEntity caster) {
        Arm arm = ARMS.get(caster.getUUID());
        return arm == null ? 0 : arm.blows;
    }

    private static void showArm(Arm arm) {
        if (!(arm.caster instanceof Player player)) return;
        int left = (int) (arm.until - player.level().getGameTime());
        if (arm.blows > 0 && left > 0) HudTimer.show(player, ARM_TIMER, "Sure Hit x" + arm.blows, left, SURE_RGB);
        else HudTimer.hide(player, ARM_TIMER);
    }

    private static void used(Arm arm) {
        arm.blows--;
        if (arm.blows <= 0) ARMS.remove(arm.caster.getUUID());
        showArm(arm);
    }

    /** The arm lashes out at whoever is nearest to where the caster looks. False if nobody is in its reach. */
    static boolean whip(LivingEntity caster, ServerLevel sl) {
        Arm arm = ARMS.get(caster.getUUID());
        if (arm == null) return false;
        LivingEntity target = caster instanceof Mob mob ? mob.getTarget() : nearestToAim(caster, sl, ARM_REACH, ARM_CONE);
        if (target == null || !target.isAlive() || target.level() != sl || Spells.distanceToBody(target, caster.getEyePosition()) > ARM_REACH) return false;
        SecondLawFxHighest.sureHitWhip(sl, caster, target);
        var blow = caster.getAttribute(Attributes.ATTACK_DAMAGE);
        used(arm);
        struckForSure(caster, target, blow == null ? 1f : (float) blow.getValue());
        return true;
    }

    /** Every tick for a player whose arm carries it: a swing at the air is a whip; one that hit somebody has done its work already. */
    private static void armTick(Arm arm, ServerPlayer player, ServerLevel sl) {
        if (!player.swinging || player.swingTime != 0) return;
        // a forged weapon's blow lands later than its click: that blow is the use, the click is not one more
        if (net.lukario.circleofinevitability.item.spirit_forge.AttackChains.pending(player)) return;
        long now = sl.getGameTime();
        boolean full = now - arm.swung >= player.getCurrentItemAttackStrengthDelay() * ARM_CHARGE;
        arm.swung = now;
        if (full && now - arm.struck > 2) whip(player, sl);
    }

    /** A blow by hand while the arm carries it is one of the three. */
    @Override public void hurt(LivingHurtEvent event) {
        if (ARMS.isEmpty() || !(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
        Arm arm = ARMS.get(attacker.getUUID());
        LivingEntity victim = event.getEntity();
        if (arm == null || attacker == victim || Spells.isSpellHit(victim) || !Spells.isMelee(event.getSource(), victim)) return;
        long now = victim.level().getGameTime();
        if (arm.struck == now) return;                          // a sweep is one blow
        arm.struck = now;
        used(arm);
        Cases.infect(victim, attacker, true);
        if (victim.level() instanceof ServerLevel sl) SecondLawFxHighest.sureHitWhip(sl, attacker, victim);
    }

    // =========================
    // Withering Palm
    // =========================

    static AbilityWheel.Result witheringPalm(ServerPlayer player, ServerLevel sl) {
        if (isPalmOut(player)) return SecondLaw.refuse(player, "Your palm is held out already.");
        holdPalm(player, sl);
        return AbilityWheel.Result.DONE;
    }

    static boolean isPalmOut(LivingEntity caster) {
        return PALMS.containsKey(caster.getUUID());
    }

    static void holdPalm(LivingEntity caster, ServerLevel sl) {
        PALMS.put(caster.getUUID(), new Palm(caster, sl, sl.getGameTime() + PALM_TICKS));
        SecondLawFxHighest.witheringPalm(sl, caster, PALM_TICKS);
        if (caster instanceof Player player) HudTimer.show(player, PALM_TIMER, "Withering Palm", PALM_TICKS, PALM_RGB);
    }

    private static void lowerPalm(LivingEntity caster) {
        Palm palm = PALMS.remove(caster.getUUID());
        if (palm == null) return;
        SecondLawFxHighest.palmEnd(palm.sl, palm.caster);
        if (caster instanceof Player player) HudTimer.hide(player, PALM_TIMER);
    }

    /** Whether something at this point comes from where the palm is held. */
    static boolean isBeforePalm(LivingEntity caster, Vec3 point) {
        Vec3 to = point.subtract(caster.getBoundingBox().getCenter());
        return to.lengthSqr() < 1e-4 || to.normalize().dot(caster.getLookAngle()) >= Math.cos(Math.toRadians(PALM_ANGLE));
    }

    private static void palmTick(Palm palm, long now) {
        LivingEntity caster = palm.caster;
        ServerLevel sl = palm.sl;
        if (!Spells.casterStillHere(caster, sl) || now >= palm.until) {
            lowerPalm(caster);
            return;
        }
        for (Projectile shot : Spells.hostileShotsAround(caster, sl, caster.getBoundingBox().getCenter(), PALM_SHOTS))
            if (isBeforePalm(caster, shot.position())) wither(caster, sl, shot);
        if ((palm.until - now) % PALM_TOUCH_EVERY != 0) return;
        for (LivingEntity one : Spells.enemiesAround(caster, sl, caster.getBoundingBox().getCenter(), PALM_TOUCH))
            if (isBeforePalm(caster, one.getBoundingBox().getCenter())) touchesPalm(caster, one, sl);
    }

    /** It is gone; a trident only loses all its force, for it is somebody's. */
    private static void wither(LivingEntity caster, ServerLevel sl, Projectile shot) {
        SecondLawFxHighest.palmWithers(sl, caster, shot.position());
        if (shot instanceof ThrownTrident) shot.setDeltaMovement(0, -0.1, 0);
        else shot.discard();
    }

    private static void touchesPalm(LivingEntity caster, LivingEntity one, ServerLevel sl) {
        Rot.add(one, caster, PALM_ROT);
        SecondLawFxHighest.palmWithers(sl, caster, one.getBoundingBox().getCenter());
    }

    /** From the front nothing arrives, except what no shield stops (Spells.strikeThrough). */
    @Override public boolean attacked(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (PALMS.isEmpty() || !isPalmOut(victim) || Spells.isPiercing(victim) || !(victim.level() instanceof ServerLevel sl)) return false;
        DamageSource source = event.getSource();
        LivingEntity attacker = source.getEntity() instanceof LivingEntity living && living != victim ? living : null;
        Vec3 from = source.getDirectEntity() != null && source.getDirectEntity() != victim ? source.getDirectEntity().getBoundingBox().getCenter() : source.getSourcePosition();
        if (from == null || attacker == null && source.getEntity() == victim || !isBeforePalm(victim, from)) return false;
        if (source.getDirectEntity() instanceof Projectile shot) wither(victim, sl, shot);
        else if (attacker != null && Spells.isMelee(source, victim) && !Spells.isSpellHit(victim)) touchesPalm(victim, attacker, sl);
        else SecondLawFxHighest.palmWithers(sl, victim, victim.getEyePosition().add(victim.getLookAngle()));
        return true;
    }

    // =========================
    // Grave Dirt
    // =========================

    static AbilityWheel.Result graveDirt(ServerPlayer player, ServerLevel sl) {
        if (!hasGround(player, sl)) return SecondLaw.refuse(player, "There is no ground under you to rip up.");
        graveDirt(player, sl, player.getLookAngle());
        return AbilityWheel.Result.DONE;
    }

    static boolean hasGround(LivingEntity caster, ServerLevel sl) {
        BlockPos feet = BlockPos.containing(caster.position().add(0, 0.1, 0));
        for (int down = 0; down <= DIRT_DEPTH; down++) if (!sl.getBlockState(feet.below(down)).getCollisionShape(sl, feet.below(down)).isEmpty()) return true;
        return false;
    }

    /** Twelve pieces at once, spread a little; each strikes the first enemy on its way. */
    static void graveDirt(LivingEntity caster, ServerLevel sl, Vec3 direction) {
        SecondLawFxHighest.graveDirt(sl, caster);
        RandomSource random = caster.getRandom();
        Vec3 from = caster.getEyePosition().add(0, -0.3, 0), side = direction.cross(Spells.UP);
        side = side.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 up = side.cross(direction).normalize();
        float damage = DIRT_DAMAGE * SecondLaw.growth(caster, SecondLaw.LEFT_HAND);
        double wide = Math.tan(Math.toRadians(DIRT_SPREAD));
        for (int i = 0; i < DIRT_PIECES; i++) {
            // the first one flies true
            double turn = random.nextDouble() * Math.PI * 2, off = i == 0 ? 0 : wide * Math.sqrt(random.nextDouble());
            Vec3 way = direction.add(side.scale(Math.cos(turn) * off)).add(up.scale(Math.sin(turn) * off));
            boolean[] hit = {false};
            Ray.from(from, way).range(DIRT_RANGE).width(DIRT_WIDTH)
                    .onHit((target, at) -> {
                        hit[0] = true;
                        Rot.add(target, caster, DIRT_ROT);
                        if (target.isAlive()) Spells.strike(caster, target, damage);
                    })
                    .onEnd(end -> SecondLawFxHighest.graveDirtPiece(sl, from, end, hit[0]))
                    .fire(caster, sl);
        }
    }

    // =========================
    // Moments
    // =========================

    @Override public void tick(ServerPlayer player, ServerLevel sl) {
        if (player.tickCount % SEEN_EVERY == 0 && SecondLaw.isSecondLaw(player, SecondLaw.DOOMED_ONE)) {
            LivingEntity aimed = Spells.aimEnemy(player, sl, SURE_RANGE);
            if (aimed != null) SEEN.put(player.getUUID(), new Seen(aimed, sl.getGameTime()));
        }
        Arm arm = ARMS.get(player.getUUID());
        if (arm != null) armTick(arm, player, sl);
    }

    @Override public void serverTick(long time) {
        ticks++;
        for (Palm palm : List.copyOf(PALMS.values())) palmTick(palm, palm.sl.getGameTime());
        for (Arm arm : List.copyOf(ARMS.values())) {
            if (!arm.caster.isAlive() || arm.caster.isRemoved() || arm.until <= arm.caster.level().getGameTime()) ARMS.remove(arm.caster.getUUID());
            else if (ticks % ARM_MOB_EVERY == 0 && arm.caster instanceof Mob mob && mob.level() instanceof ServerLevel sl) whip(mob, sl);
        }
        if (ticks % 20 == 0) for (Dying dying : List.copyOf(DYING.values())) dyingSecond(dying);
    }

    @Override public void died(LivingDeathEvent event) {
        stopDying(event.getEntity());
    }

    @Override public void clearState(Player player) {
        stopDying(player);
        lowerPalm(player);
        SEEN.remove(player.getUUID());
        if (ARMS.remove(player.getUUID()) != null) HudTimer.hide(player, ARM_TIMER);
    }

    @Override public void leaves(ServerPlayer player) {
        lowerPalm(player);
        ARMS.remove(player.getUUID());
        SEEN.remove(player.getUUID());
        SEEN.values().removeIf(seen -> seen.target == player);
        DYING.remove(player.getUUID());
    }

    @Override public void stops() {
        DYING.clear();
        ARMS.clear();
        PALMS.clear();
        SEEN.clear();
        SURE.clear();
    }
}
