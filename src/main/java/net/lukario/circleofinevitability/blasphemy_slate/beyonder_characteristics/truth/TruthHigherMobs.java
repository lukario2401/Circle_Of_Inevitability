package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.truth;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.DamageLink;
import net.lukario.circleofinevitability.status.Silence;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

/**
 * Keys 4 to 6 of the Truth Pathway as a Beyonder mob casts them (MobKit). TruthMobs calls register() once, after its
 * own keys 1 to 3.
 */
public final class TruthHigherMobs {

    private static final String P = Truth.PATHWAY;
    private static final int GRAY = 0xA6A6A6, PALE = 0xE4E4E8;

    private TruthHigherMobs() {}

    /** The mob kit of keys 4, 5 and 6. */
    public static void register() {
        MobAbilities.register(MobKit.ability(P, 4, MobAbility.NORMAL, "Reach for More", 6, 180, 12).weight(14).sight()
                .cast((mob, target, sl) -> {
                    for (int step = 0; step < 3; step++) {
                        int now = step;
                        Later.run(sl, step * TruthAmbition.REACH_BEAT, () -> {
                            if (!MobSpells.casterStillHere(mob, sl) || !target.isAlive() || target.level() != sl) return;
                            MobSpells.face(mob, target);
                            Vec3 way = target.position().subtract(mob.position());
                            if (way.length() > 2) mob.setDeltaMovement(way.normalize().scale(Math.min(1.6, 0.3 + way.length() * 0.25)).add(0, 0.15, 0));
                            TruthFxHigher.reach(sl, mob, now);
                            Later.run(sl, 5, () -> {
                                if (!MobSpells.casterStillHere(mob, sl) || !target.isAlive() || mob.distanceTo(target) > TruthAmbition.REACH_HITS + 0.5) return;
                                MobSpells.strike(mob, target, MobKit.damage(6) * (now == 2 ? 0.8f : 0.45f));
                                TruthFxHigher.reachHit(sl, target);
                            });
                        });
                    }
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 4, MobAbility.SNEAK, "Name Your Ambition", 6, 900, 24)
                .when((mob, target, sl) -> !mob.hasEffect(MobEffects.STRENGTH))
                .cast((mob, target, sl) -> {
                    int level = Math.clamp((int) (TruthAmbition.bonus(mob, target) * 10) - 1, 0, 2);
                    MobKit.effect(mob, MobEffects.STRENGTH, 400, level);
                    MobKit.effect(mob, MobEffects.SPEED, 400, 0);
                    MobKit.effect(mob, MobEffects.RESISTANCE, 400, 0);
                    TruthFx.play(sl, mob.position(), net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_GOLD, 1f, 0.6f);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.NORMAL, "Lower Your Guard", 5, 500, 14).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    TruthFx.words(sl, mob, target);
                    if (Spells.isBoss(target) || SequenceGap.stronger(target, mob)) return true;     // it does not listen
                    TruthTable.lowerGuard(target);
                    MobSpells.strike(mob, target, MobKit.damage(5) * 0.6f);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.NORMAL, "Word of Halt", 4, 400, 20).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    TruthFx.words(sl, mob, target);
                    int ticks = Spells.holdLength(target, 40);
                    Root.apply(target, ticks, RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.ATTACK);
                    Silence.apply(target, ticks);
                    MobSpells.strike(mob, target, MobKit.damage(4) * 0.5f);
                    TruthFx.play(sl, target.position(), net.minecraft.sounds.SoundEvents.BELL_BLOCK, 1f, 0.5f);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.SNEAK, "The Vortex", 3, 900, 20).weight(12).sight()
                .when((mob, target, sl) -> DamageLink.redirectTarget(mob) == null)
                .cast((mob, target, sl) -> {
                    int ticks = 160;
                    DamageLink.redirect(mob, target, 0.4f, ticks);
                    Later.repeat(sl, 20, ticks, tick -> {
                        if (!MobSpells.casterStillHere(mob, sl) || !target.isAlive() || target.level() != sl) return false;
                        MobSpells.strike(mob, target, MobKit.damage(3) * 0.12f);
                        Healing.apply(mob, mob.getMaxHealth() * TruthVortex.HEALTH);
                        TruthFxHigher.thread(sl, target, mob, TruthVortex.Flow.HEALTH.color);
                        TruthFxHigher.thread(sl, mob, target, TruthVortex.Flow.WOUNDS.color);
                        return true;
                    });
                    MobKit.puff(sl, mob.position().add(0, 1, 0), PALE, 30, 0.8);
                    MobKit.puff(sl, target.position().add(0, 1, 0), GRAY, 20, 0.6);
                    return true;
                }));
    }
}
