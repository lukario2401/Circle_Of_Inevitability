package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.ferry_man;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pathway_fx.FerryManFx;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.phys.Vec3;

/**
 * Ferry Man (the old Death pathway) abilities as a Beyonder mob casts them (blasphemy_slate/beyonder_mobs: MobKit).
 *
 *   1  Underworld Chain (9: chained in place)     2  Door of the Dead (8: steps out beside its target)
 *   3  Bone Serpent (7)                           4  Spear Skull (7: a thrown bone spear)
 *   5  Bone Spikes (6: from the ground)           6  Wings of Death (5: faster, falls slowly)
 *   7  Wraiths (4: two wraiths fight for it)
 */
public final class FerryManMobs {

    private static final String P = "Ferry Man";
    private static final int BONE = 0xE8E4D0, SOUL = 0x7FD8E8;

    private FerryManMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        MobAbilities.register(MobKit.ability(P, 1, MobAbility.NORMAL, "Underworld Chain", 9, 120, 12).weight(14).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    FerryManFx.chain(sl, MobSpells.chestOf(mob), MobSpells.chestOf(target));
                    Root.apply(target, Spells.holdLength(target, 30), RootRestriction.MOVE, RootRestriction.JUMP);
                    MobSpells.strike(mob, target, MobKit.damage(9));
                    Spells.sound(sl, target.position(), SoundEvents.CHAIN_PLACE, 1f, 0.7f);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.NORMAL, "Door of the Dead", 8, 200, 24).sight()
                .when((mob, target, sl) -> mob.distanceTo(target) > 6 && !Root.has(mob, RootRestriction.TELEPORT))
                .cast((mob, target, sl) -> {
                    Vec3 spot = MobSpells.spotBefore(mob, sl, target);
                    if (spot == null) return false;
                    FerryManFx.coffin(sl, mob.position(), mob.getYRot());
                    if (!MobSpells.stepTo(mob, sl, spot)) return false;
                    FerryManFx.tombstone(sl, spot, mob.getYRot());
                    Spells.sound(sl, spot, SoundEvents.WOODEN_DOOR_OPEN, 1f, 0.5f);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.NORMAL, "Bone Serpent", 7, 120, 16).weight(14).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    FerryManFx.serpent(sl, MobSpells.groundUnder(mob, sl, target), mob.getYRot());
                    MobSpells.strike(mob, target, MobKit.damage(7));
                    MobKit.effect(target, MobEffects.POISON, 60, 0);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 4, MobAbility.NORMAL, "Spear Skull", 7, 80, 20).weight(12).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    FerryManFx.boneSpearThrow(sl, mob.getEyePosition(), MobSpells.toward(mob, target));
                    MobSpells.strike(mob, target, MobKit.damage(7) + 2f);
                    Spells.sound(sl, mob.position(), SoundEvents.SKELETON_SHOOT, 1f, 0.6f);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.NORMAL, "Bone Spikes", 6, 140, 16).sight()
                .cast((mob, target, sl) -> {
                    Vec3 ground = MobSpells.groundUnder(mob, sl, target);
                    FerryManFx.boneSpikes(sl, ground, mob.getYRot());
                    MobKit.burst(mob, sl, ground, 2.5, MobKit.damage(6), BONE,
                            enemy -> MobKit.effect(enemy, MobEffects.SLOWNESS, 60, 1));
                    Spells.sound(sl, ground, SoundEvents.SKELETON_HURT, 1f, 0.5f);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.NORMAL, "Wings of Death", 5, 600, 20).weight(5)
                .cast((mob, target, sl) -> {
                    FerryManFx.wings(sl, mob, 200, "mob_" + mob.getId() + "_wings");
                    MobKit.effect(mob, MobEffects.SPEED, 200, 1);
                    MobKit.effect(mob, MobEffects.SLOW_FALLING, 200, 0);
                    FerryManFx.featherFall(sl, mob.position(), 2, 12);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "Wraiths", 4, 600, 20)
                .when((mob, target, sl) -> MobKit.canSummon(mob))
                .cast((mob, target, sl) -> {
                    FerryManFx.wraith(sl, mob.position(), mob.getYRot());
                    return MobKit.summon(mob, sl, EntityTypes.VEX, 2, 400, SOUL, null) > 0;
                }));
    }
}
