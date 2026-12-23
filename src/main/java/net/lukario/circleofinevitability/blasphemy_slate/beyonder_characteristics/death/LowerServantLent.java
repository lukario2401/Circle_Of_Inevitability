package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.death;

import net.lukario.circleofinevitability.combat.Fallen;
import net.lukario.circleofinevitability.combat.Gate;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.root.Freeze;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Appraisal;
import net.lukario.circleofinevitability.status.Burial;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.ConjuredArmor;
import net.lukario.circleofinevitability.status.Exposed;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Substitute;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The Death Uniqueness's servant (item/artifacts/death/DeathServant) casting the Death Pathway's Sequence 9 to 5
 * abilities on its own, through this public door into the pathway's package-private numbers, helpers and looks.
 * Used only by item/artifacts/death/ServantAbilitiesLower: the player's own wheels are untouched.
 *
 * Every cast takes 'caster' (the servant, who casts and deals the hits), 'owner' (the lantern's bearer, whose side it
 * fights for) and 'power' (DeathLantern.power: 1 awake, 0.5 sealed), which scales damage, reach and time.
 * 'foe' says who is fair game, so nothing here hurts a villager or the owner's pets by the player's wider rule.
 */
public final class LowerServantLent {

    private LowerServantLent() {}

    /** Persistent keys on the servant. */
    static final String CHANTING = "coi_death_servant_chanting_until";
    /** Persistent key on what the servant raised or let out: the owner's UUID (counted per owner). */
    public static final String RISEN = "coi_death_servant_risen";
    public static final String UNLEASHED = "coi_death_servant_unleashed";
    /** Persistent key on the owner and the servant while the Zombie Disguise holds: game time it ends. */
    public static final String GUISE_UNTIL = "coi_death_servant_guise_until";

    static final String FROST_ARMOR = "coi_death_servant_frost_armor";
    static final String FROST_ZONE = "coi_death_servant_frost_shadow";
    static final String EYE_ZONE = "coi_death_servant_illusory_eye";
    static final String EARTH_ZONE = "coi_death_servant_earth_spirit";
    static final String LAKE_ZONE = "coi_death_servant_lake";

    /** Corpse Collector's Knowledge: the undead and spirits take this much more. */
    public static final float UNDEAD_KNOWLEDGE = DeathPathway.UNDEAD_KNOWLEDGE;

    // =========================
    // Shared
    // =========================

    /** The undead and spirits (Gloom, Knowledge, the Disguise). */
    public static boolean isDead(LivingEntity entity) {
        return DeathPathway.isDead(entity);
    }

    /** An ability hit of the servant: the Eye of Death's mark counts. */
    public static void hit(LivingEntity caster, LivingEntity target, float damage) {
        DeathPathway.hit(caster, target, damage);
    }

    private static float scaled(float base, float power) {
        return base * Math.max(0f, power);
    }

    /** 1 awake, 0.75 sealed: reach and size shrink less than damage does. */
    private static double reach(double base, float power) {
        return base * (0.5 + 0.5 * Math.min(1f, Math.max(0f, power)));
    }

    private static int time(int base, float power) {
        return Math.max(20, Math.round(base * (0.5f + 0.5f * Math.min(1f, Math.max(0f, power)))));
    }

    private static ServerPlayer viewer(Player owner) {
        return owner instanceof ServerPlayer sp ? sp : null;
    }

    // =========================
    // Spirit Vision (Corpse Collector 9): for a while the owner sees everything alive round the servant through walls
    // (the undead sickly green); the hidden within VISION_PULL of it are dragged out.
    // =========================

    public static void spiritVision(LivingEntity caster, Player owner, ServerLevel sl, float power, Predicate<LivingEntity> foe) {
        int ticks = time(DeathPathwaySight.VISION_TICKS, power);
        double range = reach(DeathPathwaySight.VISION_RANGE_MEDIUM, power);
        ServerPlayer viewer = viewer(owner);
        if (viewer != null) DeathPathwayFx.status(viewer, DeathPathwayFx.Status.SPIRIT_VISION, ticks);
        ParticleShapes.clearModels(sl, caster, "coi_servant_vision");
        visionBeat(caster, owner, sl, range, foe, 0, ticks);
    }

    private static void visionBeat(LivingEntity caster, Player owner, ServerLevel sl, double range, Predicate<LivingEntity> foe,
                                   int tick, int ticks) {
        if (tick >= ticks || !Spells.casterStillHere(caster, sl) || owner == null || !owner.isAlive()) return;
        ServerPlayer viewer = viewer(owner);
        for (LivingEntity one : Spells.livingAround(caster, sl, caster.position(), range)) {
            if (one == owner) continue;
            if (viewer != null) DeathPathwayFx.spiritVisionSees(viewer, one, isDead(one) || Spells.isEvil(one));
            boolean hostile = Concealment.isHidden(one) ? !Spells.isFriend(owner, one) : foe.test(one);
            if (hostile && one.distanceTo(caster) <= DeathPathwaySight.VISION_PULL) Exposed.apply(one, 20);
        }
        Later.run(sl, 10, () -> visionBeat(caster, owner, sl, range, foe, tick + 10, ticks));
    }

    // =========================
    // Eye of Death (Gravedigger 8): the target's node is found for the servant and its owner alike
    // =========================

    public static void eyeOfDeath(LivingEntity caster, Player owner, LivingEntity target, ServerLevel sl, float power) {
        int ticks = time(DeathPathwaySight.EYE_TICKS, power);
        String soul = DeathPathwaySight.SOULS.of(target);
        float bonus = (soul.equals("dead") ? DeathPathwaySight.EYE_BONUS_DEAD : DeathPathwaySight.EYE_BONUS) * Math.min(1f, power);
        Appraisal.mark(caster, target, soul, ticks, bonus);
        if (owner != null) Appraisal.mark(owner, target, soul, ticks, bonus);
        ServerPlayer viewer = viewer(owner);
        if (viewer != null) DeathPathwayFx.deathRead(viewer, target, ticks);
        DeathPathwayFx.status(target, DeathPathwayFx.Status.SEEN_BY_DEATH, ticks);
    }

    public static boolean isMarkedBy(LivingEntity caster, LivingEntity target) {
        return Appraisal.isMarked(caster, target);
    }

    // =========================
    // Grasping Spirits (Gravedigger 8): hands rise round the target, claw it and hold it, then it is slowed
    // =========================

    public static void graspingSpirits(LivingEntity caster, LivingEntity target, ServerLevel sl, float power) {
        int hands = 2 + Math.round(2 * Math.min(1f, power));
        int hold = Spells.holdLength(target, Math.round(DeathPathwaySpirits.GRASP_HOLD * (0.5f + power)));
        int slow = DeathPathwaySpirits.GRASP_SLOW;
        float claw = scaled(4f, power);
        DeathPathwayFx.graspingSpirits(sl, target, hands);
        Later.run(sl, DeathPathwayFx.GRASP_CLOSES, () -> {
            if (!target.isAlive() || !Spells.casterStillHere(caster, sl)) return;
            hit(caster, target, claw);
            Root.apply(target, hold, RootRestriction.MOVE, RootRestriction.JUMP);
            Later.run(sl, hold, () -> {
                if (target.isAlive()) target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, slow, 1));
            });
        });
    }

    // =========================
    // Illusory Eye (Spirit Medium 7): an eye over the fight; the owner sees all within it, a chime for each newcomer,
    // and no enemy under it can hide
    // =========================

    public static void illusoryEye(LivingEntity caster, Player owner, LivingEntity target, ServerLevel sl, float power,
                                   Predicate<LivingEntity> foe) {
        Vec3 ground = Spells.groundUnder(caster, sl, target);
        Vec3 eye = ground.add(0, DeathPathwaySpirits.EYE_HEIGHT, 0);
        double sees = reach(DeathPathwaySpirits.EYE_SEES, power);
        int ticks = time(DeathPathwaySpirits.EYE_TICKS, power);
        String tag = DeathPathwayFx.tagFor("servant_illusory_eye");
        ServerPlayer viewer = viewer(owner);
        DeathPathwayFx.illusoryEye(sl, eye, sees, ticks, tag);
        if (viewer != null) DeathPathwayFx.status(viewer, DeathPathwayFx.Status.ILLUSORY_EYE, ticks);
        Set<UUID> seen = new HashSet<>();
        Zone.at(ground, sees)
                .height(sees)
                .lasts(ticks)
                .every(10)
                .affects(one -> one != caster && one != owner && one.isAlive())
                .onEnter(one -> {
                    if (viewer != null && seen.add(one.getUUID())) DeathPathwayFx.eyeChime(viewer, one.position());
                })
                .onInside((one, inside) -> {
                    if (viewer != null) DeathPathwayFx.illusoryEyeSees(viewer, one);
                    if (Concealment.isHidden(one) ? owner != null && !Spells.isFriend(owner, one) : foe.test(one)) Exposed.apply(one, 20);
                })
                .onEnd(() -> {
                    DeathPathwayFx.illusoryEyeEnd(sl, eye, tag);
                    if (viewer != null) DeathPathwayFx.statusEnd(viewer, DeathPathwayFx.Status.ILLUSORY_EYE);
                })
                .open(caster, sl, EYE_ZONE);
    }

    // =========================
    // Frost Shadow (Spirit Medium 7): the frost spirit wraps the servant: ice armor on it, a freezing ring round it,
    // and a first great scythe sweep in front of it
    // =========================

    public static boolean hasFrost(LivingEntity caster) {
        return ConjuredArmor.isWorn(caster, FROST_ARMOR);
    }

    public static void frostShadow(LivingEntity caster, ServerLevel sl, float power, Predicate<LivingEntity> foe) {
        int ticks = time(DeathPathwaySpirits.FROST_TICKS, power);
        double radius = reach(DeathPathwaySpirits.FROST_RADIUS, power);
        String tag = DeathPathwayFx.tagFor("servant_frost_shadow");
        DeathPathwayFx.frostShadow(sl, caster, radius, ticks, tag);
        ConjuredArmor.of(FROST_ARMOR).lasts(ticks)
                .cut(DeathPathwaySpirits.FROST_CUT * Math.min(1f, power))
                .absorption(scaled(DeathPathwaySpirits.FROST_ABSORPTION, power))
                .wear(caster);
        // the first swing of the scythe
        DeathPathwayFx.frostScytheSwing(sl, caster, ticks, tag);
        Vec3 look = Spells.flatLook(caster);
        float damage = scaled(DeathPathwaySpirits.FROST_DAMAGE, power);
        for (LivingEntity enemy : Spells.livingAround(caster, sl, caster.position(), DeathPathwaySpirits.FROST_ARC)) {
            if (!foe.test(enemy)) continue;
            Vec3 to = enemy.position().subtract(caster.position());
            if (to.horizontalDistanceSqr() > 0.01 && look.dot(new Vec3(to.x, 0, to.z).normalize()) < 0.0) continue;
            hit(caster, enemy, damage);
            Freeze.apply(enemy, Spells.holdLength(enemy, DeathPathwaySpirits.FROST_FREEZE));
            DeathPathwayFx.frozen(sl, enemy);
        }
        float bite = scaled(2f, power);
        Zone.around(caster, radius)
                .lasts(ticks)
                .every(10)
                .affects(foe)
                .onInside((enemy, inside) -> {
                    Spells.keepEffect(enemy, MobEffects.SLOWNESS, 1, 30);
                    enemy.setTicksFrozen(Math.min(enemy.getTicksRequiredToFreeze() + 40, enemy.getTicksFrozen() + 20));
                    if (inside % 20 == 0 && enemy.distanceTo(caster) <= 2.5) hit(caster, enemy, bite);   // close enough to be cut
                })
                .onEnd(() -> {
                    DeathPathwayFx.frostShadowEnd(sl, caster, tag);
                    ConjuredArmor.takeOff(caster, FROST_ARMOR);
                })
                .open(caster, sl, FROST_ZONE);
    }

    // =========================
    // Earth Spirit (Spirit Medium 7): the servant pays with its own blood (EARTH_BLOOD, never its last), the ground
    // under the target turns to swamp, and the target is dragged under
    // =========================

    public static boolean canBleed(LivingEntity caster) {
        return caster.getHealth() > DeathPathwaySpirits.EARTH_BLOOD + 1f;
    }

    public static void earthSpirit(LivingEntity caster, LivingEntity target, ServerLevel sl, float power, Predicate<LivingEntity> foe) {
        Vec3 spot = Spells.groundUnder(caster, sl, target);
        caster.setHealth(Math.max(1f, caster.getHealth() - DeathPathwaySpirits.EARTH_BLOOD));          // the blood price
        double radius = reach(DeathPathwaySpirits.EARTH_RADIUS, power);
        int ticks = time(DeathPathwaySpirits.EARTH_TICKS, power);
        String tag = DeathPathwayFx.tagFor("servant_earth_spirit");
        DeathPathwayFx.earthSpirit(sl, caster, spot, target, radius, ticks, tag);
        Zone.at(spot, radius)
                .height(3)
                .lasts(ticks)
                .every(10)
                .affects(foe)
                .onInside((enemy, inside) -> {
                    Spells.keepEffect(enemy, MobEffects.SLOWNESS, 2, 30);
                    Root.apply(enemy, 12, RootRestriction.JUMP);
                })
                .onEnd(() -> DeathPathwayFx.earthSpiritEnd(sl, spot, tag))
                .open(caster, sl, EARTH_ZONE);
        int under = Math.round(DeathPathwaySpirits.EARTH_UNDER * Math.min(1f, power));
        Later.run(sl, DeathPathwayFx.EARTH_GRASPS, () -> {
            if (!target.isAlive() || !Spells.casterStillHere(caster, sl) || !Burial.canBury(target)) return;
            DeathPathwayFx.swampDrag(sl, target);
            Burial.bury(target, DeathPathwaySpirits.EARTH_SINK, Spells.holdLength(target, Math.max(10, under)));
        });
    }

    // =========================
    // Zombie Disguise (Spirit Medium 7): the servant wears the guise and spreads it over its owner: the undead lose
    // them both (unless struck by them first), and Decay comes off. The rule is in ServantLowerEvents (death package).
    // =========================

    public static boolean isGuised(LivingEntity entity) {
        return DeathPathway.isActive(entity, GUISE_UNTIL);
    }

    public static void zombieDisguise(LivingEntity caster, Player owner, ServerLevel sl, float power) {
        int ticks = time(DeathPathwayBody.ZOMBIE_TICKS / 3, power);           // 30 s awake, 22 s sealed
        for (LivingEntity wearer : owner != null ? List.of(caster, owner) : List.of(caster)) {
            String tag = DeathPathwayFx.tagFor("servant_zombie_disguise");
            wearer.getPersistentData().putLong(GUISE_UNTIL, sl.getGameTime() + ticks);
            DeathPathwayFx.zombieDisguise(sl, wearer, ticks, tag);
            if (net.lukario.circleofinevitability.status.Decay.isDecaying(wearer)) net.lukario.circleofinevitability.status.Decay.cure(wearer);
            Later.run(sl, ticks, () -> DeathPathwayFx.zombieDisguiseEnd(sl, wearer, tag));
        }
        // the dead already hunting them turn away now
        for (LivingEntity one : Spells.livingAround(caster, sl, caster.position(), 16)) {
            if (one instanceof Mob mob && isDead(mob) && (mob.getTarget() == caster || mob.getTarget() == owner)
                    && mob.getLastHurtByMob() != caster && mob.getLastHurtByMob() != owner) {
                mob.setTarget(null);
                mob.getNavigation().stop();
            }
        }
    }

    // =========================
    // Goddess of the Lake (Spirit Guide 6): a foggy lake under the target: foes drawn in, slowed, then afraid of the
    // owner; the owner and their allies on it lose fear and sleep
    // =========================

    public static void goddessOfTheLake(LivingEntity caster, Player owner, LivingEntity target, ServerLevel sl, float power,
                                        Predicate<LivingEntity> foe) {
        Vec3 spot = Spells.groundUnder(caster, sl, target);
        double radius = DeathPathwaySpirits.LAKE_RADIUS * (0.75 + 0.25 * Math.min(1f, power));
        int ticks = time(DeathPathwaySpirits.LAKE_TICKS, power);
        String tag = DeathPathwayFx.tagFor("servant_lake");
        DeathPathwayFx.goddessOfTheLake(sl, spot, radius, ticks, tag);
        LivingEntity scary = owner != null ? owner : caster;
        Set<UUID> afraid = new HashSet<>();
        Zone.at(spot, radius)
                .height(3)
                .lasts(ticks)
                .every(10)
                .affects(one -> one != caster && one.isAlive())
                .onInside((one, inside) -> {
                    if (one == owner || owner != null && Spells.isFriend(owner, one)) {
                        calm(one);
                        return;
                    }
                    if (!foe.test(one)) return;
                    Spells.pull(one, spot, DeathPathwaySpirits.LAKE_PULL, 0);
                    Spells.keepEffect(one, MobEffects.SLOWNESS, 0, 30);
                    DeathPathwayFx.lakeDraws(sl, one, spot);
                    if (inside >= DeathPathwaySpirits.LAKE_FEAR_AFTER && afraid.add(one.getUUID()))
                        Fear.apply(one, scary, time(DeathPathwaySpirits.LAKE_FEAR, power));
                })
                .onEnd(() -> DeathPathwayFx.lakeEnd(sl, spot, tag))
                .open(caster, sl, LAKE_ZONE);
    }

    private static void calm(LivingEntity ally) {
        if (Fear.isAfraid(ally)) Fear.end(ally);
        if (Slumber.isAsleep(ally) || Slumber.isLimp(ally)) Slumber.wake(ally);
    }

    // =========================
    // Resurrection (Spirit Guide 6): the freshest dead near the servant stand up and fight for the owner (summons of
    // the owner, not the Legion, so any lantern bearer can have them), up to 'most' at a time. No dead: one skeleton
    // claws out under the target.
    // =========================

    /** How many the servant has raised for this owner that still stand. */
    public static int risenFor(Player owner, String key) {
        int count = 0;
        for (Mob mob : Marionette.of(owner)) {
            if (owner.getUUID().toString().equals(mob.getPersistentData().getStringOr(key, ""))) count++;
        }
        return count;
    }

    public static boolean freshDeadNear(LivingEntity caster, ServerLevel sl) {
        return !Fallen.near(sl, caster.position(), DeathPathwayDead.RAISE_RANGE, DeathPathwayDead.RAISE_FRESH).isEmpty();
    }

    public static void resurrection(LivingEntity caster, Player owner, LivingEntity target, ServerLevel sl, float power, int most) {
        int room = most - risenFor(owner, RISEN);
        if (room <= 0) return;
        int ticks = time(DeathPathway.SERVANT_TICKS, power);
        int raised = 0;
        for (Fallen.Body body : Fallen.near(sl, caster.position(), DeathPathwayDead.RAISE_RANGE, DeathPathwayDead.RAISE_FRESH)) {
            if (raised >= room) break;
            if (!Fallen.take(body)) continue;
            raised++;
            DeathPathwayFx.resurrection(sl, body.where());
            Later.run(sl, DeathPathwayFx.RESURRECTION_RISES, () -> {
                if (!Spells.casterStillHere(caster, sl) || !owner.isAlive()) return;
                Mob risen = Fallen.rise(body, owner, sl, ticks);
                if (risen != null) raised(owner, sl, risen, ticks, target);
            });
        }
        if (raised > 0 || target == null) return;
        Vec3 ground = Spells.groundUnder(caster, sl, target).add(Spells.flatLook(caster).scale(-1.5));
        DeathPathwayFx.resurrection(sl, ground);
        Later.run(sl, DeathPathwayFx.RESURRECTION_RISES, () -> {
            if (!Spells.casterStillHere(caster, sl) || !owner.isAlive()) return;
            Mob risen = Marionette.spawnSummon(EntityTypes.SKELETON, owner, sl, ground, caster.getYRot(), ticks);
            if (risen != null) raised(owner, sl, risen, ticks, target);
        });
    }

    private static void raised(Player owner, ServerLevel sl, Mob risen, int ticks, LivingEntity target) {
        risen.getPersistentData().putString(RISEN, owner.getUUID().toString());
        NoHeal.apply(risen, ticks);
        DeathPathwayFx.rise(sl, risen);
        if (target != null && target.isAlive()) risen.setTarget(target);
    }

    // =========================
    // Language of the Dead (Spirit Guide 6): the servant chants at the target while it stays in its sight. A weak mob's
    // spirit is pulled loose and it fights for the owner a while; anything stronger is held, struck past its wards and
    // silenced.
    // =========================

    public static boolean isChanting(LivingEntity caster) {
        return DeathPathway.isActive(caster, CHANTING);
    }

    public static void languageOfTheDead(LivingEntity caster, Player owner, LivingEntity target, ServerLevel sl, float power) {
        int chant = DeathPathwayDead.CHANT;
        String tag = DeathPathwayFx.tagFor("servant_language");
        caster.getPersistentData().putLong(CHANTING, sl.getGameTime() + chant);
        DeathPathwayFx.languageOfTheDead(sl, caster, target, chant, tag);
        chantBeat(caster, owner, sl, target, chant, 0, tag, power);
    }

    private static boolean heard(LivingEntity caster, LivingEntity target) {
        return target.isAlive() && caster.isAlive() && caster.level() == target.level()
                && caster.distanceTo(target) <= DeathPathwayDead.LANGUAGE_RANGE && caster.hasLineOfSight(target);
    }

    private static void chantBeat(LivingEntity caster, Player owner, ServerLevel sl, LivingEntity target, int chant, int tick,
                                  String tag, float power) {
        if (!Spells.casterStillHere(caster, sl) || !heard(caster, target)) {
            caster.getPersistentData().remove(CHANTING);
            ParticleShapes.clearModels(sl, caster.position().add(0, 0.05, 0), tag);
            return;
        }
        if (tick < chant) {
            Later.run(sl, 2, () -> chantBeat(caster, owner, sl, target, chant, tick + 2, tag, power));
            return;
        }
        caster.getPersistentData().remove(CHANTING);
        float takes = DeathPathwayDead.TAKES * Math.min(1f, power);
        int taken = time(DeathPathwayDead.TAKEN_TICKS, power);
        if (owner != null && target instanceof Mob mob && !Spells.isNaturalBoss(mob) && mob.getMaxHealth() <= takes
                && Marionette.controlInGroup(mob, owner, taken, "coi_death_servant_taken", 2)) {
            DeathPathwayFx.spiritPulled(sl, caster, mob, true);
            return;
        }
        DeathPathwayFx.spiritPulled(sl, caster, target, false);
        float damage = scaled(DeathPathwayDead.LANGUAGE_DAMAGE, power);
        Later.run(sl, DeathPathwayFx.PULL_TICKS / 2, () -> {
            if (!target.isAlive()) return;
            Root.apply(target, Spells.holdLength(target, DeathPathwayDead.LANGUAGE_HOLD), RootRestriction.MOVE, RootRestriction.JUMP);
            DeathPathway.hitThrough(caster, target, damage);
            Silence.apply(target, DeathPathwayDead.LANGUAGE_SILENCE);
        });
    }

    // =========================
    // Spirit Swap (Spirit Guide 6): the servant flies to its owner's side and binds their spirits: for a while the next
    // blow meant for the owner lands on the servant, and a silence laid on the owner passes to it (DeathPathwayDead.swapTick
    // runs for every player and ends it). The places are not traded: the servant may be in the air.
    // =========================

    public static boolean isSwapped(LivingEntity owner) {
        return DeathPathwayDead.isSwapped(owner);
    }

    public static void spiritSwap(Mob caster, Player owner, ServerLevel sl, float power) {
        Vec3 beside = Teleport.standNear(caster, sl, owner.position().add(Spells.flatLook(owner).scale(-1.2)).add(0, 0.5, 0), 3);
        if (beside != null && caster.distanceTo(owner) > 3) Teleport.of(caster).go(sl, beside);
        int ticks = time(DeathPathwayDead.SWAP_TICKS, power);
        String tag = DeathPathwayFx.tagFor("servant_spirit_swap");
        owner.getPersistentData().putLong(DeathPathwayDead.SWAP_UNTIL, sl.getGameTime() + ticks);
        owner.getPersistentData().putString(DeathPathwayDead.SWAP_WITH, caster.getUUID().toString());
        owner.getPersistentData().putString(DeathPathwayDead.SWAP_TAG, tag);
        DeathPathwayFx.spiritSwap(sl, owner, caster, ticks, tag);
        Substitute.arm(owner, ticks, 1, (saved, source, amount, level) -> {
            if (!caster.isAlive()) return;
            caster.hurt(source, amount);
            DeathPathwayFx.spiritSwapTakes(level, caster);
        });
        if (Fear.isAfraid(owner)) Fear.end(owner);                              // sleep and fear go to the servant
        if (Slumber.isAsleep(owner) || Slumber.isLimp(owner)) Slumber.wake(owner);
    }

    // =========================
    // Pale Girl (Gatekeeper 5): she clings to the owner: sleep, fear, silence and blindness end and do not take, and
    // whoever strikes them in melee is chilled (DeathPathwaySpirits.bearerTick / hurt / blocks run for anyone)
    // =========================

    public static boolean hasGirl(LivingEntity bearer) {
        return DeathPathwaySpirits.hasGirl(bearer);
    }

    public static void paleGirl(Player owner, ServerLevel sl, float power) {
        int ticks = time(DeathPathwaySpirits.GIRL_TICKS, power);
        String old = owner.getPersistentData().getStringOr(DeathPathwaySpirits.GIRL_TAG, "");
        if (!old.isEmpty()) DeathPathwayFx.paleGirlEnd(sl, owner, old);
        String tag = DeathPathwayFx.tagFor("servant_pale_girl");
        owner.getPersistentData().putLong(DeathPathwaySpirits.GIRL_UNTIL, sl.getGameTime() + ticks);
        owner.getPersistentData().putString(DeathPathwaySpirits.GIRL_TAG, tag);
        DeathPathwayFx.paleGirl(sl, owner, ticks, tag);
        boolean any = false;
        if (Slumber.isAsleep(owner) || Slumber.isLimp(owner)) { Slumber.wake(owner); any = true; }
        if (Fear.isAfraid(owner)) { Fear.end(owner); any = true; }
        if (Silence.isSilenced(owner)) { Silence.lift(owner); any = true; }
        if (owner.hasEffect(MobEffects.BLINDNESS)) { owner.removeEffect(MobEffects.BLINDNESS); any = true; }
        if (any) DeathPathwayFx.paleGirlChill(sl, owner);
    }

    public static boolean troubled(LivingEntity bearer) {
        return Slumber.isAsleep(bearer) || Slumber.isLimp(bearer) || Fear.isAfraid(bearer) || Silence.isSilenced(bearer)
                || bearer.hasEffect(MobEffects.BLINDNESS);
    }

    // =========================
    // Door to the Underworld (Gatekeeper 5): slammed down under the target, it pulls the servant's enemies in; weak
    // mobs never come back, the rest are spat out with a share of their life gone
    // =========================

    public static double doorRadius(float power) {
        return reach(DeathPathwayUnderworld.DOOR_RADIUS, power);
    }

    public static void doorToTheUnderworld(LivingEntity caster, LivingEntity target, ServerLevel sl, float power) {
        Vec3 ground = Spells.groundUnder(caster, sl, target);
        double radius = doorRadius(power);
        int ticks = DeathPathwayUnderworld.DOOR_TICKS;
        float yaw = caster.getYRot();
        String tag = DeathPathwayFx.tagFor("servant_door");
        DeathPathwayFx.doorMark(sl, caster);
        Later.run(sl, DeathPathwayFx.DOOR_MARK_SLAMS, () -> {
            if (!Spells.casterStillHere(caster, sl)) return;
            DeathPathwayFx.doorToTheUnderworld(sl, ground, yaw, ticks + DeathPathwayFx.DOOR_OPEN, false, tag);
            Gate.at(ground, radius)
                    .opensAfter(DeathPathwayFx.DOOR_OPEN).lasts(ticks)
                    .pulls(DeathPathwayUnderworld.DOOR_PULL).behind(DeathPathwayUnderworld.DOOR_BEHIND)
                    .toll(DeathPathwayUnderworld.DOOR_TOLL * Math.min(1f, power))
                    .bossToll(DeathPathwayUnderworld.DOOR_BOSS_TOLL * Math.min(1f, power))
                    .keeps(DeathPathwayUnderworld.DOOR_KEEPS * Math.min(1f, power))
                    .drinksClouds()
                    .onPulse(left -> DeathPathwayFx.doorPull(sl, ground, radius))
                    .onTaken(victim -> DeathPathwayFx.pulledIn(sl, victim, ground, DeathPathwayUnderworld.DOOR_BEHIND))
                    .onBack(victim -> DeathPathwayFx.spatOut(sl, victim))
                    .onKept(victim -> {
                        DeathPathwayFx.spatOut(sl, victim);
                        DeathPathwayFx.crumble(sl, victim);
                    })
                    .onEnd(() -> DeathPathwayFx.doorEnd(sl, ground, yaw, false, tag))
                    .open(caster, sl);
        });
    }

    // =========================
    // Internal Underworld (Gatekeeper 5), the servant's way: it throws open the Door in its own brow and the spirits
    // kept behind it pour out at the target, vexes that serve the owner a short while
    // =========================

    public static void unleashTheDead(LivingEntity caster, Player owner, LivingEntity target, ServerLevel sl, float power, int count) {
        Vec3 spot = Spells.groundUnder(caster, sl, target);
        DeathPathwayFx.internalUnleash(sl, caster, spot);
        int ticks = time(400, power);
        for (int i = 0; i < count; i++) {
            Vec3 at = Spells.spotAround(spot, caster.getYRot() + i * (360f / Math.max(1, count)), 1.5).add(0, 1.0, 0);
            Mob spirit = Marionette.spawnSummon(EntityTypes.VEX, owner, sl, at, caster.getYRot(), ticks);
            if (spirit == null) continue;
            spirit.getPersistentData().putString(UNLEASHED, owner.getUUID().toString());
            DeathPathwayFx.rise(sl, spirit);
            spirit.setTarget(target);
        }
    }

    // =========================
    // Death Envoy (Gatekeeper 5): the servant's arm turns illusory and reaches the target: numbed and weakened, its
    // spirit torn at, held; one under half health is crushed for far more
    // =========================

    public static void deathEnvoy(LivingEntity caster, LivingEntity target, ServerLevel sl, float power) {
        DeathPathwayFx.deathEnvoy(sl, caster, target);
        Later.run(sl, DeathPathwayFx.ENVOY_REACHES, () -> {
            if (!target.isAlive() || !Spells.casterStillHere(caster, sl)) return;
            if (caster.distanceTo(target) > DeathPathwayUnderworld.ENVOY_RANGE + 2 || !caster.hasLineOfSight(target)) return;
            boolean squashed = target.getHealth() < target.getMaxHealth() / 2f;
            int numb = time(DeathPathwayUnderworld.ENVOY_NUMB, power);
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, numb, 3));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, numb, 0));
            DeathPathwayFx.envoyExtract(sl, caster, target, squashed);
            hit(caster, target, scaled(squashed ? DeathPathwayUnderworld.ENVOY_SQUASH : DeathPathwayUnderworld.ENVOY_DAMAGE, power));
            if (target.isAlive()) Root.apply(target, Spells.holdLength(target, DeathPathwayUnderworld.ENVOY_HOLD),
                    RootRestriction.MOVE, RootRestriction.JUMP);
        });
    }

    public static double envoyRange() {
        return DeathPathwayUnderworld.ENVOY_RANGE;
    }

    // =========================
    // Looks the death package borrows
    // =========================

    public static void withering(ServerLevel sl, LivingEntity target) {
        DeathPathwayFx.withering(sl, target);
    }

    public static void doorMark(ServerLevel sl, LivingEntity caster) {
        DeathPathwayFx.doorMark(sl, caster);
    }

    public static void spiritFade(ServerLevel sl, Vec3 at) {
        DeathPathwayFx.spiritFade(sl, at);
    }
}
