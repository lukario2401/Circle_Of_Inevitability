package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.left_hand_of_decay;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Corrosion;
import net.lukario.circleofinevitability.status.Decay;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.lukario.circleofinevitability.status.NoHeal;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * Left Hand Of Decay abilities as a Beyonder mob casts them (blasphemy_slate/beyonder_mobs: MobAbility, MobKit).
 *
 *   1  Ulcerous Burst (9: round it, poisons)      2  Red Tape (8: bound in place)
 *   3  Corruption (7: its flesh corrodes)         4  Disease (6: sick, weak and hungry)
 *   5  Pathogen Pool (5: a pool that rots)        6  Sure Hit (4: a beam, no healing after)
 *   7  Senescence (2: everything round the target ages)
 */
public final class LeftHandOfDecayMobs {

    private static final String P = "Left Hand Of Decay";
    private static final int PUS = 0xB8C25A, ROT = 0x6B7A2A, ASH = 0x8A8478;

    private LeftHandOfDecayMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        MobAbilities.register(MobKit.ability(P, 1, MobAbility.NORMAL, "Ulcerous Burst", 9, 100, 3.5).weight(14)
                .cast((mob, target, sl) -> {
                    LeftHandOfDecayFx.ulcerousBurst(sl, mob);
                    MobKit.burst(mob, sl, mob.position(), 3.5, MobKit.damage(9), PUS,
                            enemy -> MobKit.effect(enemy, MobEffects.POISON, 80, 0));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.NORMAL, "Red Tape", 8, 200, 16).sight()
                .cast((mob, target, sl) -> {
                    int ticks = Spells.holdLength(target, 50);
                    Root.apply(target, ticks, RootRestriction.MOVE, RootRestriction.JUMP);
                    LeftHandOfDecayFx.redTape(sl, target, ticks, tag(mob, "red_tape"));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.NORMAL, "Corruption", 7, 160, 16).weight(14).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    Corrosion.apply(target, mob, MobKit.damage(7) / 5f, 0.3f, 100);
                    LeftHandOfDecayFx.hollowOut(sl, target, 60, tag(mob, "corruption"));
                    MobKit.line(sl, MobSpells.chestOf(mob), MobSpells.chestOf(target), ROT, 1f);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 4, MobAbility.NORMAL, "Disease", 6, 240, 16).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    MobKit.effect(target, MobEffects.POISON, 160, 1);
                    MobKit.effect(target, MobEffects.HUNGER, 200, 1);
                    Enfeebled.apply(target, "god_of_decay_disease", 0.25f, 200);
                    LeftHandOfDecayFx.infectedHit(sl, target);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.NORMAL, "Pathogen Pool", 5, 300, 18).sight()
                .cast((mob, target, sl) -> {
                    Vec3 ground = MobSpells.groundUnder(mob, sl, target);
                    LeftHandOfDecayFx.pathogenPool(sl, ground, 100, tag(mob, "pool"));
                    MobKit.zone(mob, sl, ground, 3.5, 100, 20, MobKit.damage(5) / 4f, PUS,
                            enemy -> MobKit.effect(enemy, MobEffects.POISON, 60, 1));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.NORMAL, "Sure Hit", 4, 200, 28).weight(14).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    LeftHandOfDecayFx.beam(sl, mob, MobSpells.chestOf(target), false);
                    LeftHandOfDecayFx.beamImpact(sl, target, false);
                    MobSpells.strike(mob, target, MobKit.damage(4));
                    NoHeal.apply(target, 100);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "Senescence", 2, 600, 24).sight()
                .cast((mob, target, sl) -> {
                    Vec3 center = target.position();
                    LeftHandOfDecayFx.senescence(sl, center, 7, 100, tag(mob, "senescence"));
                    MobKit.zone(mob, sl, center, 7, 100, 20, MobKit.damage(2) / 5f, ASH, enemy -> {
                        Decay.apply(enemy, 100, 0.3f);
                        Enfeebled.apply(enemy, "god_of_decay_senescence", 0.3f, 100);
                    });
                    Spells.sound(sl, center, SoundEvents.WITHER_AMBIENT, 1f, 0.5f);
                    return true;
                }));
    }

    private static String tag(Mob mob, String what) {
        return "mob_" + mob.getId() + "_" + what;
    }
}
