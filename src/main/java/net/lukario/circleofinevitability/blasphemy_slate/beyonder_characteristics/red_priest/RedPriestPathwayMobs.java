package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.red_priest;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * Red Priest abilities as a Beyonder mob casts them (blasphemy_slate/beyonder_mobs: MobAbility, MobCasting).
 *
 * Red Priest's abilities are written for any caster (its caster a LivingEntity, its aim the caster's facing) and pay
 * for themselves inside, so a mob runs the code a player does through MobSpells.paidCore: it turns to its target,
 * the ability pays (out of what the mob's cast covers) and goes off, or refuses and nothing is spent.
 *
 *   1  Hunter's Trap (9: under its target), Explosive Charge (9, sneak)
 *   2  Provocation (8), Repugnant Aura (8, sneak: when two or more mobs fight it)
 *   3  Fire Ravens (7), Dash (7, sneak: at a target a few blocks off)
 *   4  Flame Transformation (6), Misdirection (6, sneak: when hurt)
 *   5  Fireball (5), Cull (5, sneak)
 *   6  Galvanization (4), Iron Charge (4, sneak)
 *   7  Fog of War (3), War Banner (3, sneak)
 *
 * Simplified: Flame Transformation. A player rides the flame lance and steers it (combat/Transit); a mob's lance
 * flies at its target, and the mob comes out of the flame beside it, with the bursts where it left and arrived.
 */
public final class RedPriestPathwayMobs {

    private static final String P = RedPriestPathway.PATHWAY;

    private RedPriestPathwayMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        // ---- key 1: Hunter's Trap / Explosive Charge (under the target)
        MobAbilities.register(MobAbility.of(P, 1, MobAbility.NORMAL)
                .cost(RedPriestPathway.TRAP_COST).cooldown(200).range(RedPriestPathway.TRAP_RANGE).sight()
                .cast((mob, target, sl) -> {
                    Vec3 ground = MobSpells.groundUnder(mob, sl, target);
                    if (!RedPriestPathway.onSolidGround(sl, ground)) return false;
                    MobSpells.face(mob, target);
                    RedPriestPathway.setTrap(mob, sl, ground);
                    return true;
                }));
        MobAbilities.register(MobAbility.of(P, 1, MobAbility.SNEAK).named("Explosive Charge")
                .cost(RedPriestPathway.CHARGE_COST).cooldown(160).weight(12).range(RedPriestPathway.CHARGE_RANGE).sight()
                .when((mob, target, sl) -> mob.distanceTo(target) > RedPriestPathway.CHARGE_RADIUS + 1.0)   // not on itself
                .cast((mob, target, sl) -> {
                    Vec3 ground = MobSpells.groundUnder(mob, sl, target);
                    if (!RedPriestPathway.onSolidGround(sl, ground)) return false;
                    MobSpells.face(mob, target);
                    RedPriestPathway.plantCharge(mob, sl, ground);
                    return true;
                }));

        // ---- key 2: Provocation / Repugnant Aura
        MobAbilities.register(MobAbility.of(P, 2, MobAbility.NORMAL)
                .cost(RedPriestPathway.PROVOKE_COST).cooldown(RedPriestPathway.PROVOKE_TICKS + 100).range(RedPriestPathway.PROVOKE_RANGE).sight()
                .cast(MobSpells.paidCore(RedPriestPathway::provoke)));
        MobAbilities.register(MobAbility.of(P, 2, MobAbility.SNEAK).named("Repugnant Aura")
                .cost(RedPriestPathway.AURA_COST).cooldown(RedPriestPathway.AURA_TICKS + 200).range(RedPriestPathway.AURA_RADIUS)
                .cast(MobSpells.paidCore(RedPriestPathway::repugnantAura)));

        // ---- key 3: Fire Ravens / Dash
        MobAbilities.register(MobAbility.of(P, 3, MobAbility.NORMAL)
                .cost(RedPriestPathway.RAVENS_COST).cooldown(160).weight(14).range(RedPriestPathway.RAVENS_RANGE).sight()
                .cast(MobSpells.paidCore(RedPriestPathway::fireRavens)));
        MobAbilities.register(MobAbility.of(P, 3, MobAbility.SNEAK).named("Dash")
                .cost(RedPriestPathway.DASH_COST).cooldown(120).range(14.0).sight()
                .when((mob, target, sl) -> mob.distanceTo(target) > 5.0 && !Root.has(mob, RootRestriction.MOVE))
                .cast(MobSpells.paidCore(RedPriestPathway::dash)));

        // ---- key 4: Flame Transformation (a mob's own) / Misdirection
        MobAbilities.register(MobAbility.of(P, 4, MobAbility.NORMAL)
                .cost(RedPriestPathway.FLAME_COST).cooldown(300).range(32.0).sight()
                .when((mob, target, sl) -> mob.distanceTo(target) > 6.0 && !Root.has(mob, RootRestriction.TELEPORT))
                .cast(RedPriestPathwayMobs::flameTransformation));
        MobAbilities.register(MobAbility.of(P, 4, MobAbility.SNEAK).named("Misdirection")
                .cost(RedPriestPathway.DECOY_COST).cooldown(600).range(8.0)
                .when((mob, target, sl) -> MobSpells.hurt(mob, 0.5f))
                .cast(MobSpells.paidCore(RedPriestPathway::misdirection)));

        // ---- key 5: Fireball (sneak on the key: as the key has it, Fireball is the sneak form) / Cull
        MobAbilities.register(MobAbility.of(P, 5, MobAbility.SNEAK).named("Fireball")
                .cost(RedPriestPathway.FIREBALL_COST).cooldown(100).weight(14).range(RedPriestPathway.FIREBALL_RANGE).sight()
                .when((mob, target, sl) -> mob.distanceTo(target) > RedPriestPathway.FIREBALL_RADIUS + 1.0)
                .cast(MobSpells.paidCore(RedPriestPathway::fireball)));
        MobAbilities.register(MobAbility.of(P, 5, MobAbility.NORMAL)
                .cost(RedPriestPathway.CULL_COST).cooldown(300).range(RedPriestPathway.CULL_RANGE).sight()
                .cast(MobSpells.paidCore(RedPriestPathway::cull)));

        // ---- key 6: Galvanization / Iron Charge
        MobAbilities.register(MobAbility.of(P, 6, MobAbility.NORMAL)
                .cost(RedPriestPathway.GALV_COST).cooldown(RedPriestPathway.GALV_TICKS + 200).range(16.0)
                .when((mob, target, sl) -> !RedPriestPathway.isGalvanized(mob))            // never to take it off
                .cast(MobSpells.paidCore(RedPriestPathway::galvanization)));
        MobAbilities.register(MobAbility.of(P, 6, MobAbility.SNEAK).named("Iron Charge")
                .cost(RedPriestPathway.IRON_CHARGE_COST).cooldown(200).range(RedPriestPathway.IRON_CHARGE_TICKS * RedPriestPathway.IRON_CHARGE_SPEED).sight()
                .when((mob, target, sl) -> mob.distanceTo(target) > 3.0 && !Root.has(mob, RootRestriction.MOVE))
                .cast(MobSpells.paidCore(RedPriestPathway::ironCharge)));

        // ---- key 7: Fog of War / War Banner
        MobAbilities.register(MobAbility.of(P, 7, MobAbility.NORMAL)
                .cost(RedPriestPathway.FOG_COST).cooldown(RedPriestPathway.FOG_TICKS + 400).range(RedPriestPathway.FOG_RADIUS - 2.0)
                .when((mob, target, sl) -> !Zone.isOpen(mob, RedPriestPathway.FOG_ZONE))     // never to lift it
                .cast(MobSpells.paidCore(RedPriestPathway::fogOfWar)));
        MobAbilities.register(MobAbility.of(P, 7, MobAbility.SNEAK).named("War Banner")
                .cost(RedPriestPathway.BANNER_COST).cooldown(RedPriestPathway.BANNER_TICKS + 200).range(RedPriestPathway.BANNER_RADIUS)
                .when((mob, target, sl) -> !Zone.isOpen(mob, RedPriestPathway.BANNER_ZONE))
                .cast(MobSpells.paidCore(RedPriestPathway::warBanner)));
    }

    /** Flame Transformation for a mob: a burst where it stood, the lance at its target, and it steps out beside it. */
    private static boolean flameTransformation(Mob mob, LivingEntity target, ServerLevel sl) {
        Vec3 spot = MobSpells.spotBefore(mob, sl, target);
        if (spot == null) return false;
        MobSpells.face(mob, target);
        Vec3 left = mob.position();
        RedPriestPathway.fireBlast(mob, sl, left.add(0, 0.6, 0), RedPriestPathway.FLAME_BURST_RADIUS, RedPriestPathway.FLAME_BURST_DAMAGE);
        Vec3 hand = Spells.clearStart(mob, sl, mob.getEyePosition().add(Spells.rightOf(mob).scale(0.35)).add(0, -0.25, 0));
        int flight = RedPriestPathway.FLAME_LANCE.range(mob.distanceTo(target) + 4.0).onHit((hit, at) -> {
            Spells.strike(mob, hit, RedPriestPathway.LANCE_DAMAGE);
            hit.setRemainingFireTicks(RedPriestPathway.BLAST_BURN_TICKS);
        }).fire(mob, sl, hand, MobSpells.toward(mob, target));
        Spells.sound(sl, left, SoundEvents.BLAZE_SHOOT, 1f, 0.8f);
        Later.run(sl, Math.max(1, flight), () -> {
            if (!MobSpells.casterStillHere(mob, sl) || !MobSpells.stepTo(mob, sl, spot)) return;
            RedPriestPathway.fireBlast(mob, sl, spot.add(0, 0.6, 0), RedPriestPathway.FLAME_BURST_RADIUS, RedPriestPathway.FLAME_BURST_DAMAGE);
        });
        return true;
    }
}
