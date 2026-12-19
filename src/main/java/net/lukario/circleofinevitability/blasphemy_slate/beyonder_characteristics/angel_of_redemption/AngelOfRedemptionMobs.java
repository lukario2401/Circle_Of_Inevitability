package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.MagnifiedFates;
import net.lukario.circleofinevitability.status.Luck;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.phys.Vec3;

/**
 * Angel Of Redemption abilities as a Beyonder mob casts them (blasphemy_slate/beyonder_mobs: MobKit).
 *
 *   1  Rhythm Step (9)        2  Misfortune Gift (8)      3  Contracted Spirit (7: a bat spirit fights for it)
 *   4  Erupt (6)              5  Magnified Fate (5)       6  Circle (4: you are snapped back to where you stood)
 *   7  Reenactment (3: the last great hit it took, given back)
 */
public final class AngelOfRedemptionMobs {

    private static final String P = AngelOfRedemption.PATHWAY;
    private static final int SLATE = 0x8C93A8, CRIMSON = 0xC2324B;
    private static final String LAST_HIT = "eternal_aeon_mob_last_hit";

    private AngelOfRedemptionMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        MobAbilities.register(MobKit.ability(P, 1, MobAbility.NORMAL, "Rhythm Step", 9, 120, 16).sight()
                .when((mob, target, sl) -> mob.distanceTo(target) > 4)
                .cast((mob, target, sl) -> {
                    Vec3 spot = MobSpells.spotBefore(mob, sl, target);
                    Vec3 from = mob.position();
                    if (spot == null || !MobSpells.stepTo(mob, sl, spot)) return false;
                    MobKit.puff(sl, spot, SLATE, 12, 0.4);
                    AngelOfRedemptionDance.stepLook(sl, from, spot);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.NORMAL, "Misfortune Gift", 8, 300, 14).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    MobKit.line(sl, MobSpells.chestOf(mob), MobSpells.chestOf(target), CRIMSON, 0.8f);
                    AngelOfRedemptionRituals.takenLook(sl, target);
                    net.lukario.circleofinevitability.fate.LuckUse.curse(target, 15);
                    Misfortune.add(target, mob, 2, 6, 1200);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.NORMAL, "Contracted Spirit", 7, 600, 20)
                .when((mob, target, sl) -> MobKit.canSummon(mob))
                .cast((mob, target, sl) -> {
                    if (MobKit.summon(mob, sl, EntityTypes.VEX, 1, 400, SLATE, null) <= 0) return false;
                    AngelOfRedemptionFx.spiritSwirl(sl, MobSpells.chestOf(mob), 5, 1.6, false);
                    AngelOfRedemptionFx.sound(sl, mob.position(), "contract_call", 1f, 0.9f);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 4, MobAbility.NORMAL, "Erupt", 6, 300, 6)
                .cast((mob, target, sl) -> {
                    AngelOfRedemptionEndurance.eruptLook(sl, mob, 5, 40);
                    return MobKit.burst(mob, sl, mob.position(), 5, MobKit.damage(6), SLATE,
                            enemy -> enemy.push(enemy.getX() - mob.getX(), 0.4, enemy.getZ() - mob.getZ())) >= 0;
                }));
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.NORMAL, "Magnified Fate", 5, 300, 24).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    MobKit.puff(sl, target.getEyePosition().add(0, 0.6, 0), CRIMSON, 10, 0.3);
                    AngelOfRedemptionFate.magnifyLook(sl, target);
                    Later.run(sl, 20 + mob.getRandom().nextInt(60), () -> {
                        if (target.isAlive()) MagnifiedFates.befall(mob, target, sl);
                    });
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.NORMAL, "Circle", 4, 500, 24).sight()
                .cast((mob, target, sl) -> {
                    Vec3 stood = target.position();
                    MobKit.puff(sl, stood, SLATE, 20, 0.6);
                    AngelOfRedemptionFx.sound(sl, stood, "circle_drawn", 0.8f, 1.1f);
                    Later.run(sl, 100, () -> {
                        if (!target.isAlive() || target.level() != sl || target.position().distanceTo(stood) > 48) return;
                        target.teleportTo(stood.x, stood.y, stood.z);
                        target.fallDistance = 0;
                        MobKit.puff(sl, stood, SLATE, 20, 0.6);
                        AngelOfRedemptionFx.loopBack(target);
                    });
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "Reenactment", 3, 400, 20).sight()
                .when((mob, target, sl) -> mob.getPersistentData().getFloatOr(LAST_HIT, 0f) > 0)
                .cast((mob, target, sl) -> {
                    float hit = mob.getPersistentData().getFloatOr(LAST_HIT, 0f);
                    mob.getPersistentData().putFloat(LAST_HIT, 0f);
                    MobKit.bolt(mob, target, sl, Math.max(MobKit.damage(3), hit * 0.75f), CRIMSON, ModSounds.angelOfRedemption("mob_bolt"));
                    AngelOfRedemptionTrinity.reenactLook(sl, target);
                    MobKit.effect(target, MobEffects.SLOWNESS, 40, 1);
                    return true;
                }));
    }

    /** Remembers the deepest hit an Angel Of Redemption mob took (for its Reenactment). */
    static void hurt(net.minecraft.world.entity.LivingEntity mob, float amount) {
        if (mob instanceof net.minecraft.world.entity.Mob && AngelOfRedemption.PATHWAY.equals(net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders.pathwayOf(mob)))
            mob.getPersistentData().putFloat(LAST_HIT, Math.max(mob.getPersistentData().getFloatOr(LAST_HIT, 0f), amount));
    }
}
