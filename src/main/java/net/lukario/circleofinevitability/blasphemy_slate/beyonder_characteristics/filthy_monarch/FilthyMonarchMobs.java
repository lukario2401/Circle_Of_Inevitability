package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.filthy_monarch;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Bleeding;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Falter;
import net.lukario.circleofinevitability.status.Madness;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * Filthy Monarch abilities as a Beyonder mob casts them (blasphemy_slate/beyonder_mobs: MobKit), with the looks of
 * the player's (FilthyMonarchFx.cast).
 *
 *   1  Lawless Lunge (9), Dirty Trick (9, sneak: in melee, blinds)   2  Sulfur Flame (8)
 *   3  Killing Spree (7: when its target is hurt)                    4  Sulfur Fireball (6)
 *   6  Word: Slow (6), Word: Die (4, sneak)                          5  Mental Shock (5)
 *   7  Blood Burst (4)
 */
public final class FilthyMonarchMobs {

    private static final String P = "Filthy Monarch";
    private static final int SULFUR = 0xE0A030, FILTH = 0x7FD8FF, BLOOD = 0xA01818;

    private FilthyMonarchMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        MobAbilities.register(MobKit.ability(P, 1, MobAbility.NORMAL, "Lawless Lunge", 9, 80, 10).weight(14).sight()
                .when((mob, target, sl) -> mob.distanceTo(target) > 3 && !Root.has(mob, RootRestriction.MOVE))
                .cast((mob, target, sl) -> {
                    Vec3 spot = MobSpells.spotBefore(mob, sl, target);
                    if (spot == null || !MobSpells.stepTo(mob, sl, spot)) return false;
                    look(mob, target, FilthyMonarchFx.Ability.LAWLESS_LUNGE, 10);
                    MobSpells.strike(mob, target, MobKit.damage(9) + 2f);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 1, MobAbility.SNEAK, "Dirty Trick", 9, 160, 3.5)
                .when((mob, target, sl) -> MobSpells.inMelee(mob, target))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    look(mob, target, FilthyMonarchFx.Ability.DIRTY_TRICK, 10);
                    Blind.apply(target, Spells.holdLength(target, 40));
                    MobSpells.strike(mob, target, MobKit.damage(9));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.NORMAL, "Sulfur Flame", 8, 80, 12).weight(14).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    look(mob, target, FilthyMonarchFx.Ability.SULFUR_FLAME, 15);
                    MobSpells.strike(mob, target, MobKit.damage(8));
                    target.igniteForSeconds(3);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.NORMAL, "Killing Spree", 7, 400, 16)
                .when((mob, target, sl) -> MobSpells.hurt(target, 0.5f))
                .cast((mob, target, sl) -> {
                    look(mob, mob, FilthyMonarchFx.Ability.KILLING_SPREE, 200);
                    MobKit.effect(mob, MobEffects.STRENGTH, 200, 1);
                    MobKit.effect(mob, MobEffects.SPEED, 200, 1);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 4, MobAbility.NORMAL, "Sulfur Fireball", 6, 120, 20).weight(12).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    look(mob, target, FilthyMonarchFx.Ability.SULFUR_FIREBALL, 20);
                    MobKit.burst(mob, sl, target.position(), 2.5, MobKit.damage(6), SULFUR, enemy -> enemy.igniteForSeconds(4));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.NORMAL, "Word: Slow", 6, 200, 16).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    look(mob, target, FilthyMonarchFx.Ability.SLOW, 30);
                    MobKit.effect(target, MobEffects.SLOWNESS, Spells.holdLength(target, 100), 2);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.SNEAK, "Word: Die", 4, 400, 16).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    look(mob, target, FilthyMonarchFx.Ability.DIE, 20);
                    Spells.strikeTrue(mob, target, MobKit.damage(4));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.NORMAL, "Mental Shock", 5, 240, 12).sight()
                .cast((mob, target, sl) -> {
                    look(mob, mob, FilthyMonarchFx.Ability.MENTAL_SHOCK, 20);
                    MobKit.burst(mob, sl, mob.position(), 7, MobKit.damage(5) * 0.5f, FILTH, enemy -> {
                        Madness.add(mob, enemy, 3);
                        Falter.apply(enemy, "filthy_monarch_shock", 0.3f, 100);
                    });
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "Blood Burst", 4, 200, 16).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    look(mob, target, FilthyMonarchFx.Ability.BLOOD_BURST, 15);
                    MobKit.puff(sl, MobSpells.chestOf(target), BLOOD, 20, 0.4);
                    MobSpells.strike(mob, target, MobKit.damage(4));
                    Bleeding.apply(target, mob, 100, 2f);
                    return true;
                }));
    }

    /** The player's look of that ability, on 'at'. */
    private static void look(Mob mob, LivingEntity at, FilthyMonarchFx.Ability ability, int ticks) {
        if (!(mob.level() instanceof net.minecraft.server.level.ServerLevel sl)) return;
        FilthyMonarchFx.cast(sl, mob, MobSpells.chestOf(at), ability, ticks,
                "mob_" + mob.getId() + "_" + ability.name().toLowerCase() + "_" + sl.getGameTime());
    }
}
