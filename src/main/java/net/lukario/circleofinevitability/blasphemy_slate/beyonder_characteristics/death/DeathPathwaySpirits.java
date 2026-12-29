package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.death;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.LowSequenceCosts;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Freeze;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Burial;
import net.lukario.circleofinevitability.status.ConjuredArmor;
import net.lukario.circleofinevitability.status.ConjuredWeapon;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Slumber;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Key 2, the Spirit Channeling wheel (docs/pathways/death/DEATH.md, "Key 2 wheel"): Grasping Spirits
 * (Gravedigger 8), Illusory Eye, Frost Shadow, Earth Spirit (Spirit Medium 7), Goddess of the Lake (Spirit Guide 6) and
 * Pale Girl (Gatekeeper 5). From Spirit Guide (6) every spirit called lasts 50% longer (DeathPathway.spiritTicks).
 */
final class DeathPathwaySpirits {

    private DeathPathwaySpirits() {}

    // =========================
    // Grasping Spirits (Gravedigger 8): the enemy you look at (GRASP_RANGE) is held GRASP_HOLD, then slowed GRASP_SLOW
    // =========================
    static final int GRASP_SEQUENCE = DeathPathway.GRAVEDIGGER;
    static final int GRASP_COST = LowSequenceCosts.SEQ8_NORMAL;
    static final double GRASP_RANGE = 16.0;
    static final int GRASP_HANDS = 4;
    static final int GRASP_HOLD = 40;
    static final int GRASP_SLOW = 60;

    // =========================
    // Illusory Eye (Spirit Medium 7): an eye hangs over where you aim (EYE_RANGE) for EYE_TICKS; everything alive
    // within EYE_SEES of it glows for you, and a chime tells you when something new comes in. One at a time.
    // =========================
    static final int EYE_SEQUENCE = DeathPathway.SPIRIT_MEDIUM;
    static final int EYE_COST = 900;
    static final double EYE_RANGE = 48.0;
    static final int EYE_TICKS = 400;
    static final double EYE_SEES = 20.0;
    static final double EYE_HEIGHT = 4.0;                   // it hangs this far over the ground it watches
    static final String EYE_ZONE = "pale_emperor_illusory_eye";

    // =========================
    // Frost Shadow (Spirit Medium 7): for FROST_TICKS a domain FROST_RADIUS round you (enemies slowed and freezing),
    // ice armor (FROST_CUT, FROST_ABSORPTION) and the scythe (+FROST_DAMAGE, sweeping FROST_ARC, freezing FROST_FREEZE)
    // =========================
    static final int FROST_SEQUENCE = DeathPathway.SPIRIT_MEDIUM;
    static final int FROST_COST = 1250;
    static final int FROST_TICKS = 200;
    static final double FROST_RADIUS = 6.0;
    static final float FROST_CUT = 0.25f;
    static final float FROST_ABSORPTION = 6f;
    static final float FROST_DAMAGE = 10f;
    static final double FROST_ARC = 4.0;
    static final int FROST_FREEZE = 20;
    static final String FROST_ZONE = "pale_emperor_frost_shadow";
    static final String FROST_ARMOR = "pale_emperor_frost_armor";
    static final String FROST_SCYTHE = "pale_emperor_frost_scythe";

    // =========================
    // Earth Spirit (Spirit Medium 7): EARTH_BLOOD health (never the last), then swamp EARTH_RADIUS round where you aim
    // for EARTH_TICKS (Slowness III, no jumping), and the enemy there dragged under (Burial)
    // =========================
    static final int EARTH_SEQUENCE = DeathPathway.SPIRIT_MEDIUM;
    static final int EARTH_COST = 1250;
    static final float EARTH_BLOOD = 4f;
    static final double EARTH_RANGE = 24.0;
    static final double EARTH_RADIUS = 6.0;
    static final int EARTH_TICKS = 160;
    static final int EARTH_SINK = 20;
    static final int EARTH_UNDER = 40;
    static final String EARTH_ZONE = "pale_emperor_earth_spirit";

    // =========================
    // Goddess of the Lake (Spirit Guide 6): a lake LAKE_RADIUS round where you aim for LAKE_TICKS; enemies drawn to its
    // middle and slowed, Afraid (LAKE_FEAR) after LAKE_FEAR_AFTER inside; allies lose Fear and Slumber
    // =========================
    static final int LAKE_SEQUENCE = DeathPathway.SPIRIT_GUIDE;
    static final int LAKE_COST = 2450;
    static final double LAKE_RANGE = 24.0;
    static final double LAKE_RADIUS = 4.0;
    static final int LAKE_TICKS = 200;
    static final double LAKE_PULL = 0.15;
    static final int LAKE_FEAR_AFTER = 60;
    static final int LAKE_FEAR = 80;
    static final String LAKE_ZONE = "pale_emperor_lake";

    // =========================
    // Pale Girl (Gatekeeper 5): on you or the ally you look at (GIRL_RANGE) for GIRL_TICKS: Slumber, Fear, Silence and
    // Blindness end and do not take; melee attackers are slowed GIRL_CHILL
    // =========================
    static final int GIRL_SEQUENCE = DeathPathway.GATEKEEPER;
    static final int GIRL_COST = 3000;
    static final double GIRL_RANGE = 16.0;
    static final int GIRL_TICKS = 400;
    static final int GIRL_CHILL = 40;
    static final String GIRL_UNTIL = "pale_emperor_pale_girl_until";
    static final String GIRL_TAG = "pale_emperor_pale_girl_tag";

    static void rules() {
        // the Pale Girl: nightmares slide off
        Slumber.addImmunity(DeathPathwaySpirits::hasGirl);
        Fear.addImmunity(DeathPathwaySpirits::hasGirl);
    }

    // =========================
    // Grasping Spirits
    // =========================

    static AbilityWheel.Result graspingSpirits(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, GRASP_RANGE);
        if (target == null) {
            Spells.tell(player, Component.literal("No one stands where the spirits could seize them."));
            return AbilityWheel.Result.REFUSED;
        }
        int hold = Spells.holdLength(target, DeathPathway.spiritTicks(player, GRASP_HOLD));
        int slow = DeathPathway.spiritTicks(player, GRASP_SLOW);
        DeathPathwayFx.graspingSpirits(sl, target, GRASP_HANDS);
        Later.run(sl, DeathPathwayFx.GRASP_CLOSES, () -> {
            if (!target.isAlive() || !Spells.casterStillHere(player, sl)) return;
            Root.apply(target, hold, RootRestriction.MOVE, RootRestriction.JUMP);
            Later.run(sl, hold, () -> {
                if (target.isAlive()) target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, slow, 1));
            });
        });
        return AbilityWheel.Result.DONE;
    }

    // =========================
    // Illusory Eye
    // =========================

    static AbilityWheel.Result illusoryEye(ServerPlayer player, ServerLevel sl) {
        Vec3 ground = Spells.aimGround(player, sl, EYE_RANGE);
        Vec3 eye = ground.add(0, EYE_HEIGHT, 0);
        int ticks = DeathPathway.spiritTicks(player, EYE_TICKS);
        String tag = DeathPathwayFx.tagFor("illusory_eye");
        DeathPathwayFx.illusoryEye(sl, eye, EYE_SEES, ticks, tag);
        DeathPathwayFx.status(player, DeathPathwayFx.Status.ILLUSORY_EYE, ticks);
        Set<UUID> seen = new HashSet<>();
        Zone.at(ground, EYE_SEES)
                .height(EYE_SEES)
                .lasts(ticks)
                .every(10)
                .affects(one -> one != player && one.isAlive())
                .onEnter(one -> {
                    if (seen.add(one.getUUID())) DeathPathwayFx.eyeChime(player, one.position());
                })
                .onInside((one, inside) -> DeathPathwayFx.illusoryEyeSees(player, one))
                .onEnd(() -> {
                    DeathPathwayFx.illusoryEyeEnd(sl, eye, tag);
                    DeathPathwayFx.statusEnd(player, DeathPathwayFx.Status.ILLUSORY_EYE);
                })
                .open(player, sl, EYE_ZONE);
        return AbilityWheel.Result.DONE;
    }

    // =========================
    // Frost Shadow
    // =========================

    static AbilityWheel.Result frostShadow(ServerPlayer player, ServerLevel sl) {
        int ticks = DeathPathway.spiritTicks(player, FROST_TICKS);
        String tag = DeathPathwayFx.tagFor("frost_shadow");
        DeathPathwayFx.frostShadow(sl, player, FROST_RADIUS, ticks, tag);
        DeathPathwayFx.status(player, DeathPathwayFx.Status.FROST_SHADOW, ticks);
        ConjuredArmor.of(FROST_ARMOR).lasts(ticks).cut(FROST_CUT).absorption(FROST_ABSORPTION).wear(player);
        ConjuredWeapon.of(FROST_SCYTHE).lasts(ticks).damage(FROST_DAMAGE).reach(1.0)
                .onHit((attacker, target, amount, charge, level) -> {
                    DeathPathwayFx.frostScytheSwing(level, attacker, ConjuredWeapon.ticksLeft(attacker, FROST_SCYTHE), tag);
                    Freeze.apply(target, Spells.holdLength(target, FROST_FREEZE));
                    DeathPathwayFx.frozen(level, target);
                    if (charge >= 0.8f) {
                        float swept = amount * 0.5f;
                        Later.run(level, 1, () -> sweep(attacker, level, target, swept));
                    }
                    return amount;
                })
                .draw(player);
        Zone.around(player, FROST_RADIUS)
                .lasts(ticks)
                .every(10)
                .onInside((enemy, inside) -> {
                    Spells.keepEffect(enemy, MobEffects.SLOWNESS, 1, 30);
                    enemy.setTicksFrozen(Math.min(enemy.getTicksRequiredToFreeze() + 40, enemy.getTicksFrozen() + 20));
                })
                .onEnd(() -> {
                    DeathPathwayFx.frostShadowEnd(sl, player, tag);
                    DeathPathwayFx.statusEnd(player, DeathPathwayFx.Status.FROST_SHADOW);
                    ConjuredArmor.takeOff(player, FROST_ARMOR);
                    ConjuredWeapon.putAway(player, FROST_SCYTHE);
                })
                .open(player, sl, FROST_ZONE);
        return AbilityWheel.Result.DONE;
    }

    /** A full swing of the scythe sweeps the arc in front of its wielder: the others there are struck and frozen too. */
    private static void sweep(LivingEntity wielder, ServerLevel sl, LivingEntity struck, float damage) {
        Vec3 look = Spells.flatLook(wielder);
        for (LivingEntity enemy : Spells.enemiesAround(wielder, sl, wielder.position(), FROST_ARC)) {
            if (enemy == struck) continue;
            Vec3 to = enemy.position().subtract(wielder.position());
            if (to.horizontalDistanceSqr() > 0.01 && look.dot(new Vec3(to.x, 0, to.z).normalize()) < 0.2) continue;
            DeathPathway.hit(wielder, enemy, damage);
            Freeze.apply(enemy, Spells.holdLength(enemy, FROST_FREEZE));
            DeathPathwayFx.frozen(sl, enemy);
        }
    }

    // =========================
    // Earth Spirit
    // =========================

    static AbilityWheel.Result earthSpirit(ServerPlayer player, ServerLevel sl) {
        if (player.getHealth() <= 1f && !player.isCreative()) {
            Spells.tell(player, Component.literal("You have no blood left to give the earth."));
            return AbilityWheel.Result.REFUSED;
        }
        LivingEntity aimed = Spells.aimEnemy(player, sl, EARTH_RANGE);
        Vec3 spot = aimed != null ? Spells.groundUnder(player, sl, aimed) : Spells.aimGround(player, sl, EARTH_RANGE);
        if (!player.isCreative()) player.setHealth(Math.max(1f, player.getHealth() - EARTH_BLOOD));   // the blood price
        int ticks = DeathPathway.spiritTicks(player, EARTH_TICKS);
        String tag = DeathPathwayFx.tagFor("earth_spirit");
        DeathPathwayFx.earthSpirit(sl, player, spot, aimed, EARTH_RADIUS, ticks, tag);
        Zone.at(spot, EARTH_RADIUS)
                .height(3)
                .lasts(ticks)
                .every(10)
                .onInside((enemy, inside) -> {
                    Spells.keepEffect(enemy, MobEffects.SLOWNESS, 2, 30);
                    Root.apply(enemy, 12, RootRestriction.JUMP);
                })
                .onEnd(() -> DeathPathwayFx.earthSpiritEnd(sl, spot, tag))
                .open(player, sl, EARTH_ZONE);
        if (aimed != null) {
            Later.run(sl, DeathPathwayFx.EARTH_GRASPS, () -> {
                if (!aimed.isAlive() || !Spells.casterStillHere(player, sl)) return;
                if (!Burial.canBury(aimed)) return;
                DeathPathwayFx.swampDrag(sl, aimed);
                Burial.bury(aimed, EARTH_SINK, Spells.holdLength(aimed, EARTH_UNDER));
            });
        }
        return AbilityWheel.Result.DONE;
    }

    // =========================
    // Goddess of the Lake
    // =========================

    static AbilityWheel.Result goddessOfTheLake(ServerPlayer player, ServerLevel sl) {
        Vec3 spot = Spells.aimGround(player, sl, LAKE_RANGE);
        int ticks = DeathPathway.spiritTicks(player, LAKE_TICKS);
        String tag = DeathPathwayFx.tagFor("lake");
        DeathPathwayFx.goddessOfTheLake(sl, spot, LAKE_RADIUS, ticks, tag);
        Set<UUID> afraid = new HashSet<>();
        Zone.at(spot, LAKE_RADIUS)
                .height(3)
                .lasts(ticks)
                .every(10)
                .affects(one -> one != player && one.isAlive())
                .onInside((one, inside) -> {
                    if (!Spells.isEnemy(player, one)) {
                        calm(one);
                        return;
                    }
                    Spells.pull(one, spot, LAKE_PULL, 0);
                    Spells.keepEffect(one, MobEffects.SLOWNESS, 0, 30);
                    DeathPathwayFx.lakeDraws(sl, one, spot);
                    if (inside >= LAKE_FEAR_AFTER && afraid.add(one.getUUID())) Fear.apply(one, player, LAKE_FEAR);
                })
                .onPulse(left -> {
                    if (player.position().distanceToSqr(spot) <= LAKE_RADIUS * LAKE_RADIUS) calm(player);
                })
                .onEnd(() -> DeathPathwayFx.lakeEnd(sl, spot, tag))
                .open(player, sl, LAKE_ZONE);
        return AbilityWheel.Result.DONE;
    }

    /** An ally on the lake: no fear, no sleep. */
    private static void calm(LivingEntity ally) {
        if (Fear.isAfraid(ally)) Fear.end(ally);
        if (Slumber.isAsleep(ally) || Slumber.isLimp(ally)) Slumber.wake(ally);
    }

    // =========================
    // Pale Girl
    // =========================

    static boolean hasGirl(LivingEntity bearer) {
        return DeathPathway.isActive(bearer, GIRL_UNTIL);
    }

    static AbilityWheel.Result paleGirl(ServerPlayer player, ServerLevel sl) {
        LivingEntity ally = Spells.aimAlly(player, sl, GIRL_RANGE);
        LivingEntity bearer = ally != null ? ally : player;
        int ticks = DeathPathway.spiritTicks(player, GIRL_TICKS);
        String old = bearer.getPersistentData().getStringOr(GIRL_TAG, "");
        if (!old.isEmpty()) DeathPathwayFx.paleGirlEnd(sl, bearer, old);
        String tag = DeathPathwayFx.tagFor("pale_girl");
        bearer.getPersistentData().putLong(GIRL_UNTIL, sl.getGameTime() + ticks);
        bearer.getPersistentData().putString(GIRL_TAG, tag);
        DeathPathwayFx.paleGirl(sl, bearer, ticks, tag);
        shrugOff(sl, bearer);
        return AbilityWheel.Result.DONE;
    }

    /** The Pale Girl's chill ends what nightmares hold the bearer. */
    private static void shrugOff(ServerLevel sl, LivingEntity bearer) {
        boolean any = false;
        if (Slumber.isAsleep(bearer) || Slumber.isLimp(bearer)) { Slumber.wake(bearer); any = true; }
        if (Fear.isAfraid(bearer)) { Fear.end(bearer); any = true; }
        if (Silence.isSilenced(bearer)) { Silence.lift(bearer); any = true; }
        if (bearer.hasEffect(MobEffects.BLINDNESS)) { bearer.removeEffect(MobEffects.BLINDNESS); any = true; }
        if (any) DeathPathwayFx.paleGirlChill(sl, bearer);
    }

    /** Once a second for every player who may carry her: she keeps the nightmares off, and leaves when her time is up. */
    static void bearerTick(Player bearer, ServerLevel sl) {
        if (!bearer.getPersistentData().contains(GIRL_TAG)) return;
        if (hasGirl(bearer)) {
            shrugOff(sl, bearer);
            return;
        }
        DeathPathwayFx.paleGirlEnd(sl, bearer, bearer.getPersistentData().getStringOr(GIRL_TAG, ""));
        bearer.getPersistentData().remove(GIRL_TAG);
        bearer.getPersistentData().remove(GIRL_UNTIL);
    }

    /** Blindness does not take on her bearer. */
    static boolean blocks(LivingEntity entity, MobEffectInstance effect) {
        return hasGirl(entity) && effect.is(MobEffects.BLINDNESS);
    }

    /** Whoever strikes her bearer in melee is chilled and slowed. */
    static void hurt(LivingHurtEvent event) {
        LivingEntity bearer = event.getEntity();
        if (!hasGirl(bearer) || !(bearer.level() instanceof ServerLevel sl)) return;
        if (!(event.getSource().getDirectEntity() instanceof LivingEntity attacker) || attacker == bearer) return;
        if (event.getSource().getEntity() != attacker) return;                      // a shot, not a blow
        attacker.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, GIRL_CHILL, 1));
        DeathPathwayFx.paleGirlChill(sl, attacker);
    }
}
