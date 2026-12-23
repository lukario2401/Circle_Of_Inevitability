package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hanged_man;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pathway_fx.FerryManFx;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Bleeding;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Decay;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.lukario.circleofinevitability.status.Silence;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.phys.Vec3;

/**
 * Hanged Man abilities as a Beyonder mob casts them (blasphemy_slate/beyonder_mobs: MobKit).
 *
 *   1  Binding Word (9), Silencing Word (9, sneak)    2  Shadow Step (8), Shadow Claws (8, sneak: in melee)
 *   3  Degeneration (7)                               4  Sin and Sacrifice (6: its own blood for a true blow)
 *   5  Depraved Dependents (5: two fight for it)      6  Ocean of Darkness (4: blind and drowning dark round it)
 *   7  Fallen Angel (3: black wings, stronger)
 */
public final class HangedManPathwayMobs {

    private static final String P = HangedManPathway.PATHWAY;
    private static final int SHADOW = 0x5A2A7A;

    private HangedManPathwayMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        MobAbilities.register(MobKit.ability(P, 1, MobAbility.NORMAL, "Binding Word", 9, 140, 14).weight(14).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    int ticks = Spells.holdLength(target, 30);
                    HangedManPathwayFx.binding(sl, mob, target, ticks);
                    Root.apply(target, ticks, RootRestriction.MOVE, RootRestriction.JUMP);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 1, MobAbility.SNEAK, "Silencing Word", 9, 240, 14).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    HangedManPathwayFx.silence(sl, mob, target);
                    Silence.apply(target, Spells.holdLength(target, 60));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.NORMAL, "Shadow Step", 8, 160, 20).sight()
                .when((mob, target, sl) -> mob.distanceTo(target) > 5 && !Root.has(mob, RootRestriction.TELEPORT))
                .cast((mob, target, sl) -> {
                    Vec3 from = mob.position();
                    Vec3 spot = MobSpells.spotBefore(mob, sl, target);
                    if (spot == null || !MobSpells.stepTo(mob, sl, spot)) return false;
                    HangedManPathwayFx.shadowStep(sl, from, spot);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.SNEAK, "Shadow Claws", 8, 60, 3.5).weight(14)
                .when((mob, target, sl) -> MobSpells.inMelee(mob, target))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    HangedManPathwayFx.shadowClaws(sl, target);
                    MobSpells.strike(mob, target, MobKit.damage(8));
                    Bleeding.apply(target, mob, 80, 1f);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.NORMAL, "Degeneration", 7, 200, 14).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    HangedManPathwayFx.degenerate(sl, mob, target);
                    Decay.apply(target, 120, 0.25f);
                    Enfeebled.apply(target, "dark_angel_degeneration", 0.2f, 160);
                    MobSpells.strike(mob, target, MobKit.damage(7));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 4, MobAbility.NORMAL, "Sin and Sacrifice", 6, 200, 16).sight()
                .when((mob, target, sl) -> !MobSpells.hurt(mob, 0.4f))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    mob.setHealth(Math.max(1f, mob.getHealth() - mob.getMaxHealth() * 0.1f));
                    HangedManPathwayFx.drained(sl, mob, target);
                    Spells.strikeTrue(mob, target, MobKit.damage(6) * 1.5f);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.NORMAL, "Depraved Dependents", 5, 600, 20)
                .when((mob, target, sl) -> MobKit.canSummon(mob))
                .cast((mob, target, sl) -> MobKit.summon(mob, sl, EntityTypes.VINDICATOR, 2, 500, SHADOW,
                        servant -> HangedManPathwayFx.shadowPuff(sl, servant.position(), 1.0)) > 0));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.NORMAL, "Ocean of Darkness", 4, 400, 9)
                .cast((mob, target, sl) -> {
                    HangedManPathwayFx.massDegeneration(sl, mob, 9);
                    MobKit.zone(mob, sl, mob.position(), 9, 100, 20, MobKit.damage(4) / 5f, SHADOW,
                            enemy -> Blind.apply(enemy, Spells.holdLength(enemy, 40)));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "Fallen Angel", 3, 800, 20)
                .cast((mob, target, sl) -> {
                    FerryManFx.wings(sl, mob, 300, "mob_" + mob.getId() + "_fallen", 0xFF000000 | SHADOW);
                    MobKit.effect(mob, MobEffects.STRENGTH, 300, 2);
                    MobKit.effect(mob, MobEffects.RESISTANCE, 300, 1);
                    MobKit.effect(mob, MobEffects.SPEED, 300, 1);
                    MobKit.burst(mob, sl, mob.position(), 6, MobKit.damage(3) * 0.5f, SHADOW, null);
                    return true;
                }));
    }
}
