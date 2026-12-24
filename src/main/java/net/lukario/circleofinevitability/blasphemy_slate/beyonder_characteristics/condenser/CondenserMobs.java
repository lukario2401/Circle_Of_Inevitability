package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.condenser;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.condenser.CondenserMarks.Mark;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobForm;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Substitute;
import net.lukario.circleofinevitability.status.WeaponCoat;
import net.lukario.circleofinevitability.status.Weight;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * Condenser abilities as a Beyonder mob casts them (blasphemy_slate/beyonder_mobs: MobAbility, MobCasting).
 *
 * Most Condenser abilities are written for any caster (their caster is a LivingEntity, their aim the caster's
 * facing), so a mob casts the very same code a player does: MobSpells.aimedEntry turns it to its target and runs the
 * wheel entry, MobSpells.aimedCore runs a key's ability once it is paid for (Condenser.starChart, CondenserVoid.
 * passThroughVoid, CondenserRays.firePiercingRay, CondenserTides.surge, CondenserSky.grazeStar and loosenNuclei).
 * Only the forms are a mob's own (beyonder_mobs/MobForm: status/Form is a player's), and Fate Glimpse (the dodges
 * through status/Substitute). The cooldowns, and when a mob thinks a cast worth it, are the mob's.
 *
 *   1  Star Chart (9), Fate Glimpse (8, sneak)
 *   2  Star Sacrifice (7): Gravity Abnormality, Electromagnetic Attraction, Cosmic Void, Weakening Ray, Sunlight Ray (5)
 *   3  Void Passage (6: to its target from afar), Piercing Ray (6, sneak)
 *   4  Tidal Surge (5), Scaled Form (5, sneak; the Heavy Body from 4)
 *   5  Heavybringer (4): Heavybringing, Fate Convergence, Heavy Sphere, Series of Rays
 *   6  Star Grazing (3), Fission Pulse (3, sneak)
 *   7  Cosmos (2): Fusion Cluster, Radiant Angel Form, Gravitational Time Dilation (1), Planetfall (1), Star Dragon Form
 *      (1: no asteroid circles it), Neutron Star (0), Singularity (0), Quantum Uncertainty (0)
 *
 * Remote Sight is a sensing buff for mobs; the boss uses it to find targets through walls.
 */
public final class CondenserMobs {

    // ---------- mob cooldowns (ticks)
    private static final int CHART_MOB_COOLDOWN = 400;
    private static final int GLIMPSE_MOB_COOLDOWN = 500;
    private static final int PASSAGE_MOB_COOLDOWN = 240;
    private static final int PIERCING_MOB_COOLDOWN = 160;
    private static final int SURGE_MOB_COOLDOWN = 240;
    private static final int SCALES_MOB_COOLDOWN = 1200;
    private static final int SKY_MOB_COOLDOWN = 400;
    private static final double PASSAGE_MOB_FAR = 8.0;          // it takes the void to a target further than this
    private static final String SCALES_COAT = "star_dragon_mob_scales";

    private static final String SIGHT_UNTIL = "star_dragon_mob_sight_until";
    private CondenserMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        String P = Condenser.PATHWAY;

        // ---- key 1: Astronomy
        MobAbilities.register(MobAbility.of(P, 1, MobAbility.NORMAL)                // Star Chart
                .cost(Condenser.CHART_COST).cooldown(CHART_MOB_COOLDOWN).weight(6)
                .range(Condenser.CHART_RANGE).sight()
                .when((mob, target, sl) -> !CondenserMarks.fromCaster(target, Mark.CHARTED, mob))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    Condenser.starChart(mob, sl, target);
                    return true;
                }));
        MobAbilities.register(MobAbility.of(P, 1, MobAbility.SNEAK).named("Fate Glimpse")
                .sequence(Condenser.GLIMPSE_SEQUENCE)
                .cost(Condenser.GLIMPSE_COST).cooldown(GLIMPSE_MOB_COOLDOWN)
                .range(6.0)
                .when((mob, target, sl) -> !Substitute.isArmed(mob))
                .cast(CondenserMobs::fateGlimpse));

        // ---- key 2: the Star Sacrifice wheel
        entry(2, "gravity_abnormality", "Gravity Abnormality", CondenserGravity.ABNORMALITY_SEQUENCE,
                CondenserGravity.ABNORMALITY_COST, CondenserGravity.ABNORMALITY_COOLDOWN, CondenserGravity.ABNORMALITY_RANGE,
                CondenserGravity::gravityAbnormality);
        entry(2, "electromagnetic_attraction", "Electromagnetic Attraction", CondenserGravity.MAGNET_SEQUENCE,
                CondenserGravity.MAGNET_COST, CondenserGravity.MAGNET_COOLDOWN, CondenserGravity.MAGNET_RANGE,
                CondenserGravity::electromagneticAttraction);
        entry(2, "cosmic_void", "Cosmic Void", CondenserVoid.VOID_SEQUENCE,
                CondenserVoid.VOID_COST, CondenserVoid.VOID_COOLDOWN, CondenserVoid.VOID_RANGE,
                CondenserVoid::cosmicVoid);
        entry(2, "weakening_ray", "Weakening Ray", CondenserRays.WEAKENING_SEQUENCE,
                CondenserRays.WEAKENING_COST, CondenserRays.WEAKENING_COOLDOWN, CondenserRays.WEAKENING_RANGE,
                CondenserRays::weakeningRay);
        entry(2, "sunlight_ray", "Sunlight Ray", CondenserRays.SUNLIGHT_SEQUENCE,
                CondenserRays.SUNLIGHT_COST, CondenserRays.SUNLIGHT_COOLDOWN, CondenserRays.SUNLIGHT_RANGE,
                CondenserRays::sunlightRay);

        // ---- key 3: Navigator
        MobAbilities.register(MobAbility.of(P, 3, MobAbility.NORMAL)                // Void Passage
                .cost(CondenserVoid.PASSAGE_COST).cooldown(PASSAGE_MOB_COOLDOWN)
                .range(CondenserVoid.PASSAGE_RANGE)
                .when((mob, target, sl) -> mob.distanceTo(target) > PASSAGE_MOB_FAR
                        && !Root.has(mob, RootRestriction.TELEPORT) && !Root.has(mob, RootRestriction.MOVE))
                .cast(CondenserMobs::voidPassage));
        MobAbilities.register(MobAbility.of(P, 3, MobAbility.SNEAK).named("Piercing Ray")
                .cost(CondenserRays.PIERCING_COST).cooldown(PIERCING_MOB_COOLDOWN)
                .range(CondenserRays.PIERCING_RANGE).sight()
                .cast(MobSpells.aimedCore(CondenserRays::firePiercingRay)));

        // ---- key 4: Tidal Scholar
        MobAbilities.register(MobAbility.of(P, 4, MobAbility.NORMAL)                // Tidal Surge
                .cost(CondenserTides.SURGE_COST).cooldown(SURGE_MOB_COOLDOWN)
                .range(8.0)
                .cast(MobSpells.aimedCore(CondenserTides::surge)));
        MobAbilities.register(MobAbility.of(P, 4, MobAbility.SNEAK).named("Scaled Form")
                .cost(CondenserTides.SCALES_COST).cooldown(SCALES_MOB_COOLDOWN)
                .range(8.0)
                .when((mob, target, sl) -> MobForm.current(mob) == null)
                .cast(CondenserMobs::scaledForm));

        // ---- key 5: the Heavybringer wheel
        entry(5, "heavybringing", "Heavybringing", CondenserGravity.HEAVYBRINGING_SEQUENCE,
                CondenserGravity.HEAVYBRINGING_COST, CondenserGravity.HEAVYBRINGING_COOLDOWN, CondenserGravity.HEAVYBRINGING_RADIUS,
                CondenserGravity::heavybringing);
        entry(5, "fate_convergence", "Fate Convergence", CondenserVoid.FATE_SEQUENCE,
                CondenserVoid.FATE_COST, CondenserVoid.FATE_COOLDOWN, CondenserVoid.FATE_RADIUS,
                CondenserVoid::fateConvergence);
        entry(5, "heavy_sphere", "Heavy Sphere", CondenserGravity.SPHERE_SEQUENCE,
                CondenserGravity.SPHERE_COST, CondenserGravity.SPHERE_COOLDOWN, CondenserGravity.SPHERE_RANGE,
                CondenserGravity::heavySphere);
        entry(5, "series_of_rays", "Series of Rays", CondenserRays.SERIES_SEQUENCE,
                CondenserRays.SERIES_COST, CondenserRays.SERIES_COOLDOWN, CondenserRays.SERIES_RANGE,
                CondenserRays::seriesOfRays);

        MobAbilities.register(MobAbility.of(P, 5, MobAbility.NORMAL).entry("remote_sight").named("Remote Sight")
                .sequence(CondenserVoid.SIGHT_SEQUENCE).cost(CondenserVoid.SIGHT_COST)
                .cooldown(CondenserVoid.SIGHT_COOLDOWN).range(CondenserVoid.SIGHT_RANGE)
                .when((mob, target, sl) -> !Condenser.isActive(mob, SIGHT_UNTIL))
                .cast((mob, target, sl) -> {
                    mob.getPersistentData().putLong(SIGHT_UNTIL, sl.getGameTime() + CondenserVoid.SIGHT_TICKS);
                    String tag = "sd_mob_sight_" + mob.getId();
                    CondenserFx.remoteSight(sl, mob, CondenserVoid.SIGHT_TICKS, tag);
                    Later.run(sl, CondenserVoid.SIGHT_TICKS, () -> CondenserFx.remoteSightEnd(sl, mob, tag));
                    return true;
                }));

        // ---- key 6: Star Shepherd
        MobAbilities.register(MobAbility.of(P, 6, MobAbility.NORMAL)                // Star Grazing
                .cost(CondenserSky.GRAZE_COST).cooldown(Math.max(SKY_MOB_COOLDOWN, CondenserSky.GRAZE_COOLDOWN))
                .range(CondenserSky.GRAZE_RANGE).sight()
                .cast(MobSpells.aimedCore(CondenserSky::grazeStar)));
        MobAbilities.register(MobAbility.of(P, 6, MobAbility.SNEAK).named("Fission Pulse")
                .cost(CondenserSky.FISSION_COST).cooldown(Math.max(SKY_MOB_COOLDOWN, CondenserSky.FISSION_COOLDOWN))
                .range(CondenserSky.FISSION_RANGE).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    CondenserSky.loosenNuclei(mob, sl, target);
                    return true;
                }));

        // ---- key 7: the Cosmos wheel
        entry(7, "fusion_cluster", "Fusion Cluster", CondenserSky.FUSION_SEQUENCE,
                CondenserSky.FUSION_COST, CondenserSky.FUSION_COOLDOWN, CondenserSky.FUSION_RANGE,
                CondenserSky::fusionCluster);
        MobAbilities.register(MobAbility.of(P, 7, MobAbility.NORMAL).entry("radiant_angel_form").named("Radiant Angel Form")
                .sequence(CondenserForms.ANGEL_SEQUENCE)
                .cost(CondenserForms.ANGEL_COST).cooldown(CondenserForms.ANGEL_COOLDOWN)
                .range(CondenserForms.ANGEL_GLOW * 1.5)
                .when((mob, target, sl) -> MobForm.current(mob) == null)
                .cast(CondenserMobs::radiantAngelForm));
        entry(7, "time_dilation", "Gravitational Time Dilation", CondenserGravity.DILATION_SEQUENCE,
                CondenserGravity.DILATION_COST, CondenserGravity.DILATION_COOLDOWN, CondenserGravity.DILATION_RANGE,
                CondenserGravity::timeDilation);
        entry(7, "planetfall", "Planetfall", CondenserSky.PLANET_SEQUENCE,
                CondenserSky.PLANET_COST, CondenserSky.PLANET_COOLDOWN, CondenserSky.PLANET_RANGE,
                CondenserSky::planetfall);
        MobAbilities.register(MobAbility.of(P, 7, MobAbility.NORMAL).entry("star_dragon_form").named("Star Dragon Form")
                .sequence(CondenserForms.DRAGON_SEQUENCE)
                .cost(CondenserForms.DRAGON_COST).cooldown(CondenserForms.DRAGON_COOLDOWN)
                .range(24.0)
                .when((mob, target, sl) -> !CondenserForms.isDragon(mob))
                .cast(CondenserMobs::starDragonForm));
        entry(7, "neutron_star", "Neutron Star", CondenserGravity.NEUTRON_SEQUENCE,
                CondenserGravity.NEUTRON_COST, CondenserGravity.NEUTRON_COOLDOWN, CondenserGravity.NEUTRON_RADIUS * 2,
                CondenserGravity::neutronStar);
        MobAbilities.register(MobAbility.of(P, 7, MobAbility.NORMAL).entry("singularity").named("Singularity")
                .sequence(CondenserGravity.SINGULARITY_SEQUENCE)
                .cost(CondenserGravity.SINGULARITY_COST).cooldown(CondenserGravity.SINGULARITY_COOLDOWN).weight(4)
                .range(CondenserGravity.SINGULARITY_RANGE).sight()
                .when((mob, target, sl) -> MobSpells.hurt(mob, 0.35f))                 // the price is everything: a last resort
                .cast(MobSpells.aimedEntry(CondenserGravity::singularity)));
        entry(7, "quantum_uncertainty", "Quantum Uncertainty", CondenserVoid.QUANTUM_SEQUENCE,
                CondenserVoid.QUANTUM_COST, CondenserVoid.QUANTUM_COOLDOWN, CondenserVoid.QUANTUM_RADIUS,
                CondenserVoid::quantumUncertainty);
    }

    /** Passives inherited by the Sequence 2 and 0 encounters. Shared numbers stay beside the characteristic. */
    public static void bossPassiveTick(Mob mob, ServerLevel sl) {
        if (!Condenser.isCondenser(mob, 2)) return;
        if (Condenser.isCondenser(mob, 1) && mob.tickCount % 2 == 0) Condenser.gravityAuthority(mob, sl);
        if (Condenser.isCondenser(mob, 0) && mob.tickCount % 4 == 0) Condenser.condenserSteps(mob, sl);
        if (mob.tickCount % 20 != 0) return;
        Condenser.bodyTick(mob);
        Condenser.starlightScales(mob);
        Condenser.radiance(mob);
        Vec3 at = mob.position();
        String here = Math.round(at.x * 4) + "," + Math.round(at.y * 4) + "," + Math.round(at.z * 4);
        if (!here.equals(mob.getPersistentData().getStringOr(Condenser.STILL_AT, ""))) {
            mob.getPersistentData().putString(Condenser.STILL_AT, here);
            mob.getPersistentData().putLong(Condenser.STILL_SINCE, sl.getGameTime());
        } else if (sl.getGameTime() - mob.getPersistentData().getLongOr(Condenser.STILL_SINCE, sl.getGameTime()) >= Condenser.STARGAZING_STILL
                && sl.canSeeSky(mob.blockPosition().above())) {
            float share = Condenser.STARGAZING_REGEN * (net.lukario.circleofinevitability.status.Nocturnality.isNight(mob) ? Condenser.STARGAZING_NIGHT : 1f);
            net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpirituality.add(mob,
                    net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpirituality.regenPerTick(mob) * 20 * share);
            CondenserFx.stargazing(sl, mob);
        }
        // Sense of Passages: perceive nearby hidden enemies. Remote Sight extends perception through walls.
        double radius = Condenser.isActive(mob, SIGHT_UNTIL) ? CondenserVoid.SIGHT_RANGE : Condenser.PASSAGES_RADIUS;
        LivingEntity nearest = null;
        double best = radius * radius;
        for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(radius))) {
            if (one == mob || !one.isAlive() || one.isSpectator() || Spells.isFriend(mob, one)
                    || (one instanceof net.minecraft.world.entity.player.Player p && p.isCreative())) continue;
            net.lukario.circleofinevitability.status.Unnoticed.end(one);
            double d = one.distanceToSqr(mob);
            if (d < best) { nearest = one; best = d; }
        }
        if (mob.getTarget() == null && nearest != null) mob.setTarget(nearest);
    }

    /** Shared black-hole field with an encounter-specific, finite price. MobCasting charges the configured mana cost. */
    public static boolean bossSingularity(Mob mob, LivingEntity target, ServerLevel sl, double healthCost, int spentTicks, float damageCap) {
        MobSpells.face(mob, target);
        CondenserGravity.encounterSingularity(mob, sl, target.position(), healthCost, spentTicks, damageCap);
        return true;
    }

    /** Fission Touch comes from actual melee, never from a spell hit (which would recurse). */
    public static void bossMelee(Mob mob, LivingEntity struck, ServerLevel sl) {
        LivingEntity next = null; double best = Double.MAX_VALUE;
        for (LivingEntity enemy : Spells.enemiesAround(mob, sl, struck.position(), Condenser.TOUCH_REACH)) {
            if (enemy == struck) continue;
            double d = enemy.distanceToSqr(struck);
            if (d < best) { best = d; next = enemy; }
        }
        if (next != null) {
            CondenserFx.fissionTouch(sl, struck.getBoundingBox().getCenter(), next.getBoundingBox().getCenter());
            Condenser.hit(mob, next, (float)mob.getAttributeValue(Attributes.ATTACK_DAMAGE) * Condenser.TOUCH_SHARE);
        }
    }

    /** One wheel entry written for any caster: the mob faces its target and casts it as a player does. */
    private static void entry(int key, String entry, String name, int sequence, int cost, int cooldown, double range,
                              MobSpells.Entry cast) {
        MobAbilities.register(MobAbility.of(Condenser.PATHWAY, key, MobAbility.NORMAL).entry(entry).named(name)
                .sequence(sequence).cost(cost).cooldown(Math.max(100, cooldown)).range(range).sight()
                .cast(MobSpells.aimedEntry(cast)));
    }

    // =========================
    // Fate Glimpse: the first GLIMPSE_DODGES attacks aimed at it within GLIMPSE_TICKS go wide, and it slips aside
    // =========================

    private static boolean fateGlimpse(Mob mob, LivingEntity target, ServerLevel sl) {
        String tag = "sd_mob_glimpse_" + mob.getId();
        CondenserFx.fateGlimpse(sl, mob, Condenser.GLIMPSE_TICKS, tag);
        Substitute.arm(mob, Condenser.GLIMPSE_TICKS, Condenser.GLIMPSE_DODGES, (saved, source, amount, level) -> {
            Vec3 from = mob.position();
            Vec3 side = Spells.rightOf(mob).scale(level.getRandom().nextBoolean() ? Condenser.GLIMPSE_STEP : -Condenser.GLIMPSE_STEP);
            Vec3 to = from.add(side);
            if (!Spells.fits(mob, level, to)) to = from.subtract(side);
            if (Spells.fits(mob, level, to) && !Root.has(mob, RootRestriction.MOVE)) mob.teleportTo(to.x, to.y, to.z);
            else to = from;
            CondenserFx.glimpseDodge(level, mob, from, to);
            if (Substitute.charges(mob) <= 0) CondenserFx.fateGlimpseEnd(level, mob, tag);
        });
        Later.run(sl, Condenser.GLIMPSE_TICKS, () -> CondenserFx.fateGlimpseEnd(sl, mob, tag));
        return true;
    }

    // =========================
    // Void Passage: through the void to its target
    // =========================

    private static boolean voidPassage(Mob mob, LivingEntity target, ServerLevel sl) {
        Vec3 to = Teleport.standNear(mob, sl, target.position(), 2.5);
        if (to == null || to.distanceToSqr(mob.position()) < 4.0) return false;
        MobSpells.face(mob, target);
        CondenserVoid.passThroughVoid(mob, sl, to);
        return true;
    }

    // =========================
    // The forms (beyonder_mobs/MobForm)
    // =========================

    /** Scaled Form: Strength II, Resistance II (III), more reach, and its blows make what they hit Heavy. The Heavy Body from 4. */
    private static boolean scaledForm(Mob mob, LivingEntity target, ServerLevel sl) {
        boolean heavy = MobSpells.hasSequence(mob, CondenserTides.HEAVY_BODY_SEQUENCE);
        int ticks = heavy ? CondenserTides.HEAVY_BODY_TICKS : CondenserTides.SCALES_TICKS;
        String tag = "sd_mob_scales_" + mob.getId();
        MobForm form = MobForm.of(heavy ? CondenserTides.HEAVY_BODY : CondenserTides.SCALED)
                .lasts(ticks)
                .effect(MobEffects.STRENGTH, 1)
                .effect(MobEffects.RESISTANCE, heavy ? 2 : 1)
                .attribute(Attributes.ENTITY_INTERACTION_RANGE, heavy ? CondenserTides.HEAVY_BODY_REACH : CondenserTides.SCALES_REACH,
                        AttributeModifier.Operation.ADD_VALUE)
                .onEnd(one -> {
                    WeaponCoat.disarm(one, SCALES_COAT);
                    CondenserFx.scaledFormEnd(sl, one, tag);
                });
        if (heavy) {
            form = form.attribute(Attributes.SCALE, CondenserTides.HEAVY_BODY_SIZE, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)
                    .every(20, CondenserTides::heavyBodyTick);
        }
        form.take(mob);
        WeaponCoat.armAny(mob, SCALES_COAT, 10000, ticks, (attacker, struck, amount, level) -> {
            Weight.put(struck, 1, CondenserTides.SCALED_HEAVY);
            return amount;
        });
        CondenserFx.scaledForm(sl, mob, ticks, heavy, tag);
        return true;
    }

    /** Radiant Angel Form: Strength II, Resistance II, and its glow burns every enemy near it. */
    private static boolean radiantAngelForm(Mob mob, LivingEntity target, ServerLevel sl) {
        int ticks = CondenserForms.ANGEL_TICKS;
        String tag = "sd_mob_radiant_angel_" + mob.getId();
        MobForm.of(CondenserForms.ANGEL)
                .lasts(ticks)
                .effect(MobEffects.STRENGTH, 1)
                .effect(MobEffects.RESISTANCE, 1)
                .aftermath(CondenserForms.ANGEL_AFTERMATH)
                .every(10, one -> CondenserForms.glow(one, 1f))
                .onEnd(one -> CondenserFx.radiantAngelEnd(sl, one, tag))
                .take(mob);
        CondenserFx.radiantAngel(sl, mob, ticks, tag);
        return true;
    }

    /** Star Dragon Form: bigger, DRAGON_TOUGH less damage taken, thicker rays, the glow at half strength. */
    private static boolean starDragonForm(Mob mob, LivingEntity target, ServerLevel sl) {
        int ticks = CondenserForms.DRAGON_TICKS;
        String tag = "sd_mob_star_dragon_" + mob.getId();
        MobForm.of(CondenserForms.DRAGON)
                .lasts(ticks)
                .attribute(Attributes.SCALE, CondenserForms.DRAGON_SIZE, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)
                .cutsDamage(CondenserForms.DRAGON_TOUGH)
                .aftermath(CondenserForms.DRAGON_AFTERMATH)
                .every(10, one -> {
                    CondenserForms.glow(one, CondenserForms.DRAGON_GLOW);
                    if (one.tickCount % CondenserForms.DRAGON_BEAT_EVERY < 10 && !one.onGround()) {
                        CondenserFx.dragonBeat(sl, one, CondenserForms.DRAGON_BEAT_EVERY, tag);
                    }
                })
                .onEnd(one -> CondenserFx.starDragonFormEnd(sl, one, tag))
                .take(mob);
        CondenserFx.starDragonForm(sl, mob, ticks, tag);
        return true;
    }
}
