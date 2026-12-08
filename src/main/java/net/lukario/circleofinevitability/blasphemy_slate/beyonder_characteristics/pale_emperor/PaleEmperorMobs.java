package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pale_emperor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pathway_fx.FerryManFx;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Pallor;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Pale Emperor (Death) abilities as a Beyonder mob casts them (blasphemy_slate/beyonder_mobs: MobKit). Its blows
 * leave Pallor (status/Pallor), as the player's do.
 *
 *   1  Eye of Death (9: pallor)                   2  Grasping Spirits (8: hands hold it)
 *   5  Body of the Dead (7: when hurt, tougher)   3  Raise the Dead (6: two husks fight for it)
 *   4  Underworld Arms (5: dragged down)          6  Withering Wind (3: a cone of ash)
 *   7  Death's Decree (1)
 */
public final class PaleEmperorMobs {

    private static final String P = "Pale Emperor";
    private static final int PALE = 0xC9D8C5;

    private PaleEmperorMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        MobAbilities.register(MobKit.ability(P, 1, MobAbility.NORMAL, "Eye of Death", 9, 100, 16).weight(14).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    Pallor.apply(target, 1, 160);
                    PaleEmperorFx.withering(sl, target);
                    MobSpells.strike(mob, target, MobKit.damage(9));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.NORMAL, "Grasping Spirits", 8, 160, 14).weight(12).sight()
                .cast((mob, target, sl) -> {
                    PaleEmperorFx.graspingSpirits(sl, target, 4);
                    Root.apply(target, Spells.holdLength(target, 40), RootRestriction.MOVE, RootRestriction.JUMP);
                    MobSpells.strike(mob, target, MobKit.damage(8));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.NORMAL, "Body of the Dead", 7, 500, 16)
                .when((mob, target, sl) -> MobSpells.hurt(mob, 0.6f))
                .cast((mob, target, sl) -> {
                    MobKit.effect(mob, MobEffects.RESISTANCE, 300, 1);
                    MobKit.effect(mob, MobEffects.REGENERATION, 200, 0);
                    PaleEmperorFx.frozen(sl, mob);
                    FerryManFx.ribsAround(sl, mob);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.NORMAL, "Raise the Dead", 6, 600, 20)
                .when((mob, target, sl) -> MobKit.canSummon(mob))
                .cast((mob, target, sl) -> MobKit.summon(mob, sl, EntityTypes.HUSK, 2, 600, PALE,
                        servant -> PaleEmperorFx.rise(sl, servant)) > 0));
        MobAbilities.register(MobKit.ability(P, 4, MobAbility.NORMAL, "Underworld Arms", 5, 200, 18).sight()
                .cast((mob, target, sl) -> {
                    Vec3 ground = MobSpells.groundUnder(mob, sl, target);
                    FerryManFx.underworldArms(sl, ground, mob.getYRot(), 4);
                    PaleEmperorFx.swampDrag(sl, target);
                    Root.apply(target, Spells.holdLength(target, 50), RootRestriction.MOVE, RootRestriction.JUMP);
                    MobKit.effect(target, MobEffects.SLOWNESS, 100, 2);
                    MobSpells.strike(mob, target, MobKit.damage(5));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.NORMAL, "Withering Wind", 3, 240, 12).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    PaleEmperorFx.witheringWind(sl, mob, 12, 30);
                    for (LivingEntity enemy : Spells.enemiesInSight(mob, sl, 12, 30)) {
                        MobSpells.strike(mob, enemy, MobKit.damage(3));
                        Pallor.apply(enemy, 3, 200);
                        PaleEmperorFx.withering(sl, enemy);
                    }
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "Death's Decree", 1, 500, 24).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    FerryManFx.emperorHand(sl, target.position(), mob.getYRot());
                    Pallor.apply(target, 5, 300);
                    Spells.strikeTrue(mob, target, MobKit.damage(1) * (MobSpells.hurt(target, 0.3f) ? 2f : 1f));
                    Spells.sound(sl, target.position(), SoundEvents.WITHER_SPAWN, 0.8f, 0.6f);
                    return true;
                }));
    }
}
