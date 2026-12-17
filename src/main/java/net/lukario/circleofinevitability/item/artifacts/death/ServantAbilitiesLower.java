package net.lukario.circleofinevitability.item.artifacts.death;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pale_emperor.LowerServantLent;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.status.NoHeal;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

/**
 * The Death servant's Sequence 9 to 5 abilities: everything the Pale Emperor (the Death Pathway) has from Corpse
 * Collector to Gatekeeper, cast by the servant on its own in a fight, plus three the novel gives those Sequences that
 * the class leaves out (Collector's Hook, Grave Shot, Gatekeeper's Ward). The casts themselves live in the pathway's
 * package (pale_emperor/LowerServantLent), so they keep the class's numbers, helpers and looks.
 *
 * Damage, reach and time scale by DeathServant.power() (1 awake, 0.5 sealed). Only Door to the Underworld and
 * Language of the Dead wait for the lantern to be awake. Costs the servant pays itself: Earth Spirit takes its blood,
 * Spirit Swap and Gatekeeper's Ward take blows meant for the owner.
 *
 *   9  Spirit Vision        SUPPORT   30 s   the owner sees all round the servant through walls; the hidden are pulled out
 *   9  Collector's Hook     MELEE      5 s   drags the target in and strikes, harder on the undead, no healing a moment
 *   8  Eye of Death         CONTROL   20 s   marks the target's weak point for the servant and the owner
 *   8  Grasping Spirits     CONTROL   12 s   hands claw and hold the target, then slow it
 *   8  Grave Shot           RANGED     2 s   a soul bolt from afar, slows
 *   7  Illusory Eye         SUPPORT   45 s   an eye over the fight: the owner sees everyone under it, no one hides
 *   7  Frost Shadow         MELEE     25 s   ice armor on the servant, a freezing ring, a scythe sweep
 *   7  Earth Spirit         CONTROL   20 s   swamp under the target, dragged under; costs the servant 4 health
 *   7  Zombie Disguise      SUPPORT   60 s   the undead lose the servant and owner
 *   6  Goddess of the Lake  CONTROL   30 s   a lake pulls foes in, slows, frightens; calms the owner's side
 *   6  Resurrection         SUPPORT   30 s   fresh dead (or a skeleton) fight for the owner: 3 awake, 1 sealed
 *   6  Language of the Dead CONTROL   35 s   awake only: a weak mob turns, anything else is held, struck and silenced
 *   6  Spirit Swap          GUARD     40 s   the servant takes the next blow meant for a hard-pressed owner
 *   5  Pale Girl            SUPPORT   45 s   on the owner: sleep, fear, silence and blindness slide off
 *   5  Door to the Underworld ULTIMATE 90 s  awake only: the Door swallows a crowd
 *   5  Unleash the Dead     SUPPORT   60 s   vexes pour out of the Door in its brow: 3 awake, 1 sealed
 *   5  Death Envoy          RANGED    15 s   the illusory arm tears at the target's spirit, crushes the weakened
 *   5  Gatekeeper's Ward    GUARD     30 s   stands between the owner and danger, shots shatter on it, hunters turn to it
 */
public final class ServantAbilitiesLower {

    private ServantAbilitiesLower() {}

    @FunctionalInterface
    interface Check {
        boolean test(DeathServant servant, Player owner, LivingEntity target, ServerLevel sl, float power);
    }

    @FunctionalInterface
    interface Cast {
        void run(DeathServant servant, Player owner, LivingEntity target, ServerLevel sl, float power);
    }

    /** One ability: the record's accessors are ServantAbility's id(), sequence(), role(), cooldownTicks(), requiresAwake(). */
    record Lower(String id, int sequence, Role role, int cooldownTicks, boolean requiresAwake, Check check, Cast cast)
            implements ServantAbility {

        @Override
        public boolean canUse(DeathServant servant, Player owner, LivingEntity target) {
            if (owner == null || !servant.isAlive() || !(servant.level() instanceof ServerLevel sl)) return false;
            if (requiresAwake && !servant.awake()) return false;
            float power = servant.power();
            return power > 0f && check.test(servant, owner, target, sl, power);
        }

        @Override
        public void use(DeathServant servant, Player owner, LivingEntity target) {
            if (owner == null || !(servant.level() instanceof ServerLevel sl)) return;
            if (target != null) LowerFoes.focus(servant, target);
            servant.swingVisual();
            cast.run(servant, owner, target, sl, servant.power());
        }
    }

    // ranges the servant casts from
    static final double HOOK_RANGE = 10.0;
    static final double SHOT_RANGE = 24.0;
    static final double CAST_RANGE = 16.0;
    static final double FAR_CAST_RANGE = 24.0;
    static final double WARD_SEES = 16.0;

    // Collector's Hook
    static final float HOOK_DAMAGE = 6f;            // + HOOK_DAMAGE * power
    static final int HOOK_ROT = 40;

    // Grave Shot
    static final float SHOT_DAMAGE = 5f;            // + SHOT_DAMAGE * power
    static final int SHOT_FLIGHT = 3;

    // Gatekeeper's Ward
    static final int WARD_TICKS = 80;               // + WARD_TICKS * power
    static final double WARD_REACH = 3.5;           // shots this close to the owner shatter
    static final float WARD_TOLL = 2f;              // what each shattered shot costs the servant

    public static void registerAll() {
        // ---------- Corpse Collector (9) ----------
        ServantAbilities.register(new Lower("spirit_vision", 9, ServantAbility.Role.SUPPORT, 600, false,
                (s, o, t, sl, p) -> !LowerFoes.around(s, o, s.position(), 24).isEmpty(),
                (s, o, t, sl, p) -> LowerServantLent.spiritVision(s, o, sl, p, LowerFoes.of(s, o))));
        ServantAbilities.register(new Lower("collectors_hook", 9, ServantAbility.Role.MELEE, 100, false,
                (s, o, t, sl, p) -> LowerFoes.aimable(s, o, t, Spells.cannotBeMoved(t) ? 4.0 : HOOK_RANGE),
                ServantAbilitiesLower::collectorsHook));

        // ---------- Gravedigger (8) ----------
        ServantAbilities.register(new Lower("eye_of_death", 8, ServantAbility.Role.CONTROL, 400, false,
                (s, o, t, sl, p) -> LowerFoes.aimable(s, o, t, FAR_CAST_RANGE * 1.5) && !LowerServantLent.isMarkedBy(s, t),
                (s, o, t, sl, p) -> LowerServantLent.eyeOfDeath(s, o, t, sl, p)));
        ServantAbilities.register(new Lower("grasping_spirits", 8, ServantAbility.Role.CONTROL, 240, false,
                (s, o, t, sl, p) -> LowerFoes.aimable(s, o, t, CAST_RANGE),
                (s, o, t, sl, p) -> LowerServantLent.graspingSpirits(s, t, sl, p)));
        ServantAbilities.register(new Lower("grave_shot", 8, ServantAbility.Role.RANGED, 40, false,
                (s, o, t, sl, p) -> LowerFoes.aimable(s, o, t, SHOT_RANGE),
                ServantAbilitiesLower::graveShot));

        // ---------- Spirit Medium (7) ----------
        ServantAbilities.register(new Lower("illusory_eye", 7, ServantAbility.Role.SUPPORT, 900, false,
                (s, o, t, sl, p) -> LowerFoes.aimable(s, o, t, FAR_CAST_RANGE * 2)
                        && LowerFoes.around(s, o, t.position(), 12).size() >= 2,
                (s, o, t, sl, p) -> LowerServantLent.illusoryEye(s, o, t, sl, p, LowerFoes.of(s, o))));
        ServantAbilities.register(new Lower("frost_shadow", 7, ServantAbility.Role.MELEE, 500, false,
                (s, o, t, sl, p) -> !LowerServantLent.hasFrost(s) && !LowerFoes.around(s, o, s.position(), 5).isEmpty(),
                (s, o, t, sl, p) -> LowerServantLent.frostShadow(s, sl, p, LowerFoes.of(s, o))));
        ServantAbilities.register(new Lower("earth_spirit", 7, ServantAbility.Role.CONTROL, 400, false,
                (s, o, t, sl, p) -> LowerFoes.aimable(s, o, t, FAR_CAST_RANGE) && LowerServantLent.canBleed(s),
                (s, o, t, sl, p) -> LowerServantLent.earthSpirit(s, t, sl, p, LowerFoes.of(s, o))));
        ServantAbilities.register(new Lower("zombie_disguise", 7, ServantAbility.Role.SUPPORT, 1200, false,
                (s, o, t, sl, p) -> !LowerServantLent.isGuised(o) && undeadHunting(s, o, sl),
                (s, o, t, sl, p) -> LowerServantLent.zombieDisguise(s, o, sl, p)));

        // ---------- Spirit Guide (6) ----------
        ServantAbilities.register(new Lower("goddess_of_the_lake", 6, ServantAbility.Role.CONTROL, 600, false,
                (s, o, t, sl, p) -> LowerFoes.aimable(s, o, t, FAR_CAST_RANGE),
                (s, o, t, sl, p) -> LowerServantLent.goddessOfTheLake(s, o, t, sl, p, LowerFoes.of(s, o))));
        ServantAbilities.register(new Lower("resurrection", 6, ServantAbility.Role.SUPPORT, 600, false,
                (s, o, t, sl, p) -> LowerServantLent.risenFor(o, LowerServantLent.RISEN) < mostRisen(p)
                        && (LowerServantLent.freshDeadNear(s, sl) || LowerFoes.aimable(s, o, t, CAST_RANGE)),
                (s, o, t, sl, p) -> LowerServantLent.resurrection(s, o, t, sl, p, mostRisen(p))));
        ServantAbilities.register(new Lower("language_of_the_dead", 6, ServantAbility.Role.CONTROL, 700, true,
                (s, o, t, sl, p) -> !LowerServantLent.isChanting(s) && LowerFoes.aimable(s, o, t, FAR_CAST_RANGE),
                (s, o, t, sl, p) -> LowerServantLent.languageOfTheDead(s, o, t, sl, p)));
        ServantAbilities.register(new Lower("spirit_swap", 6, ServantAbility.Role.GUARD, 800, false,
                (s, o, t, sl, p) -> !LowerServantLent.isSwapped(o) && s.distanceTo(o) <= 32
                        && o.getHealth() < o.getMaxHealth() * 0.4f && o.getLastHurtByMob() != null
                        && o.tickCount - o.getLastHurtByMobTimestamp() < 60,
                (s, o, t, sl, p) -> LowerServantLent.spiritSwap(s, o, sl, p)));

        // ---------- Gatekeeper (5) ----------
        ServantAbilities.register(new Lower("pale_girl", 5, ServantAbility.Role.SUPPORT, 900, false,
                (s, o, t, sl, p) -> !LowerServantLent.hasGirl(o)
                        && (LowerServantLent.troubled(o) || !LowerFoes.around(s, o, o.position(), 6).isEmpty()),
                (s, o, t, sl, p) -> LowerServantLent.paleGirl(o, sl, p)));
        ServantAbilities.register(new Lower("door_to_the_underworld", 5, ServantAbility.Role.ULTIMATE, 1800, true,
                (s, o, t, sl, p) -> LowerFoes.aimable(s, o, t, FAR_CAST_RANGE)
                        && (LowerFoes.around(s, o, t.position(), LowerServantLent.doorRadius(p)).size() >= 3
                        || t.getMaxHealth() >= 100f),
                (s, o, t, sl, p) -> LowerServantLent.doorToTheUnderworld(s, t, sl, p)));
        ServantAbilities.register(new Lower("unleash_the_dead", 5, ServantAbility.Role.SUPPORT, 1200, false,
                (s, o, t, sl, p) -> LowerFoes.aimable(s, o, t, CAST_RANGE)
                        && LowerServantLent.risenFor(o, LowerServantLent.UNLEASHED) == 0,
                (s, o, t, sl, p) -> LowerServantLent.unleashTheDead(s, o, t, sl, p, 1 + Math.round(2 * Math.min(1f, p)))));
        ServantAbilities.register(new Lower("death_envoy", 5, ServantAbility.Role.RANGED, 300, false,
                (s, o, t, sl, p) -> LowerFoes.aimable(s, o, t, LowerServantLent.envoyRange()),
                (s, o, t, sl, p) -> LowerServantLent.deathEnvoy(s, t, sl, p)));
        ServantAbilities.register(new Lower("gatekeepers_ward", 5, ServantAbility.Role.GUARD, 600, false,
                (s, o, t, sl, p) -> s.distanceTo(o) <= 32 && wardThreat(s, o, sl) != null,
                ServantAbilitiesLower::gatekeepersWard));
    }

    // =========================
    // Shared checks
    // =========================

    private static int mostRisen(float power) {
        return power >= 1f ? 3 : 1;                         // awake (sealed stays below 1 even at full corruption)
    }

    private static boolean undeadHunting(DeathServant servant, Player owner, ServerLevel sl) {
        for (LivingEntity one : Spells.livingAround(servant, sl, servant.position(), 16)) {
            if (one instanceof Mob mob && LowerServantLent.isDead(mob) && (mob.getTarget() == owner || mob.getTarget() == servant)
                    && mob.getLastHurtByMob() != owner && mob.getLastHurtByMob() != servant) return true;
        }
        return false;
    }

    // =========================
    // Collector's Hook (9): what the Corpse Collector does with the dead, on the living: hooked, dragged in, struck.
    // The undead take the Collector's Knowledge (20% more), and the struck cannot heal a moment.
    // =========================

    private static void collectorsHook(DeathServant servant, Player owner, LivingEntity target, ServerLevel sl, float power) {
        if (!Spells.cannotBeMoved(target)) Spells.pull(target, servant.position(), 0.9, 0.15);
        LowerServantLent.withering(sl, target);
        float damage = HOOK_DAMAGE + HOOK_DAMAGE * power;
        if (LowerServantLent.isDead(target)) damage *= LowerServantLent.UNDEAD_KNOWLEDGE;
        float blow = damage;
        Later.run(sl, 4, () -> {
            if (!target.isAlive() || !servant.isAlive() || servant.distanceTo(target) > 4.5) return;
            servant.swingVisual();
            LowerServantLent.hit(servant, target, blow);
            NoHeal.apply(target, HOOK_ROT);
        });
    }

    // =========================
    // Grave Shot (8): the Gravedigger's skill at arms, a bolt of grave-cold soul fire from afar; slows
    // =========================

    private static void graveShot(DeathServant servant, Player owner, LivingEntity target, ServerLevel sl, float power) {
        Vec3 from = servant.getEyePosition();
        Vec3 to = target.getBoundingBox().getCenter();
        Vec3 step = to.subtract(from);
        int points = Math.max(4, (int) (step.length() * 2));
        for (int i = 0; i <= points; i++) {
            Vec3 at = from.add(step.scale(i / (double) points));
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
        float damage = SHOT_DAMAGE + SHOT_DAMAGE * power;
        if (LowerServantLent.isDead(target)) damage *= LowerServantLent.UNDEAD_KNOWLEDGE;
        float shot = damage;
        Later.run(sl, SHOT_FLIGHT, () -> {
            if (!target.isAlive() || !servant.isAlive() || !servant.hasLineOfSight(target)) return;
            LowerServantLent.hit(servant, target, shot);
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 0));
            Vec3 hit = target.getBoundingBox().getCenter();
            sl.sendParticles(ParticleTypes.SOUL, hit.x, hit.y, hit.z, 6, 0.2, 0.2, 0.2, 0.02);
        });
    }

    // =========================
    // Gatekeeper's Ward (5): the Gatekeeper holds the door. The servant puts itself between its owner and what hunts
    // them: for a while shots that come near the owner shatter on the ward (each costs the servant WARD_TOLL health),
    // and monsters hunting the owner turn on the servant instead.
    // =========================

    /** The nearest monster hunting the owner, or a hostile shot near them; null when nothing threatens them. */
    private static LivingEntity wardThreat(DeathServant servant, Player owner, ServerLevel sl) {
        LivingEntity nearest = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity one : LowerFoes.around(servant, owner, owner.position(), WARD_SEES)) {
            if (!LowerFoes.huntsOwner(one, owner)) continue;
            double distance = one.distanceToSqr(owner);
            if (distance < best) {
                best = distance;
                nearest = one;
            }
        }
        if (nearest == null && !Spells.hostileShotsAround(owner, sl, owner.position(), WARD_REACH * 2).isEmpty()) return owner;
        return nearest;
    }

    private static void gatekeepersWard(DeathServant servant, Player owner, LivingEntity target, ServerLevel sl, float power) {
        LivingEntity threat = wardThreat(servant, owner, sl);
        if (threat != null && threat != owner) {
            Vec3 toward = threat.position().subtract(owner.position());
            Vec3 way = toward.horizontalDistanceSqr() < 0.01 ? Spells.flatLook(owner) : new Vec3(toward.x, 0, toward.z).normalize();
            Vec3 spot = Teleport.standNear(servant, sl, owner.position().add(way.scale(2.0)).add(0, 0.5, 0), 2);
            if (spot != null) Teleport.of(servant).go(sl, spot);
        }
        LowerServantLent.doorMark(sl, servant);
        int ticks = Math.round(WARD_TICKS + WARD_TICKS * power);
        Later.repeat(sl, 2, ticks, tick -> wardBeat(servant, owner, sl, tick));
    }

    /** One beat of the ward, every 2 ticks; false once the ward drops. */
    private static boolean wardBeat(DeathServant servant, Player owner, ServerLevel sl, int tick) {
        if (!servant.isAlive() || !owner.isAlive() || owner.level() != sl || servant.level() != sl) return false;
        for (Projectile shot : Spells.hostileShotsAround(owner, sl, owner.position(), WARD_REACH)) {
            Vec3 at = shot.position();
            shot.discard();
            sl.sendParticles(ParticleTypes.SOUL, at.x, at.y, at.z, 5, 0.1, 0.1, 0.1, 0.02);
            servant.hurt(sl.damageSources().magic(), WARD_TOLL);                // the door holds, at a price
            if (!servant.isAlive()) return false;
        }
        if (tick % 10 == 0) {
            for (LivingEntity one : LowerFoes.around(servant, owner, owner.position(), WARD_SEES)) {
                if (one instanceof Mob mob && mob.getTarget() == owner) mob.setTarget(servant);
            }
        }
        return true;
    }
}
