package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist;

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
 * Keys 4 to 6 of the Chaos Mist Pathway as a Beyonder mob casts them (MobKit). ChaosMistPathwayMobs calls register() once, after its
 * own keys 1 to 3.
 */
public final class ChaosMistPathwayHigherMobs {

    private static final String P = ChaosMistPathway.PATHWAY;
    private static final int GRAY = 0xA6A6A6, PALE = 0xE4E4E8;

    private ChaosMistPathwayHigherMobs() {}

    /** The mob kit of keys 4, 5 and 6. */
    public static void register() {
        MobAbilities.register(MobKit.ability(P, 4, MobAbility.NORMAL, "Reach for More", 6, 180, 12).entry("reach_for_more").weight(14).sight()
                .cast((mob, target, sl) -> {
                    for (int step = 0; step < 3; step++) {
                        int now = step;
                        Later.run(sl, step * ChaosMistPathwayAmbition.REACH_BEAT, () -> {
                            if (!MobSpells.casterStillHere(mob, sl) || !target.isAlive() || target.level() != sl) return;
                            MobSpells.face(mob, target);
                            Vec3 way = target.position().subtract(mob.position());
                            if (way.length() > 2) mob.setDeltaMovement(way.normalize().scale(Math.min(1.6, 0.3 + way.length() * 0.25)).add(0, 0.15, 0));
                            ChaosMistPathwayFxHigher.reach(sl, mob, now);
                            Later.run(sl, 5, () -> {
                                if (!MobSpells.casterStillHere(mob, sl) || !target.isAlive() || mob.distanceTo(target) > ChaosMistPathwayAmbition.REACH_HITS + 0.5) return;
                                MobSpells.strike(mob, target, MobKit.damage(6) * (now == 2 ? 0.8f : 0.45f));
                                ChaosMistPathwayFxHigher.reachHit(sl, target);
                            });
                        });
                    }
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 4, MobAbility.SNEAK, "Name Your Ambition", 6, 900, 24).entry("name_your_ambition")
                .when((mob, target, sl) -> !mob.hasEffect(MobEffects.STRENGTH))
                .cast((mob, target, sl) -> {
                    int level = Math.clamp((int) (ChaosMistPathwayAmbition.bonus(mob, target) * 10) - 1, 0, 2);
                    MobKit.effect(mob, MobEffects.STRENGTH, 400, level);
                    MobKit.effect(mob, MobEffects.SPEED, 400, 0);
                    MobKit.effect(mob, MobEffects.RESISTANCE, 400, 0);
                    ChaosMistPathwayFxHigher.ambitious(sl, mob);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.NORMAL, "Lower Your Guard", 5, 500, 14).entry("make_an_offer").sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    ChaosMistPathwayFx.words(sl, mob, target);
                    if (Spells.isBoss(target) || SequenceGap.stronger(target, mob)) {     // it does not listen
                        ChaosMistPathwayFxHigher.defied(sl, target);
                        return true;
                    }
                    ChaosMistPathwayTable.lowerGuard(target);
                    MobSpells.strike(mob, target, MobKit.damage(5) * 0.6f);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.NORMAL, "Word of Halt", 4, 400, 20).entry("words_of_order").sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    ChaosMistPathwayFxHigher.word(sl, mob, target, ChaosMistPathwayOverseer.Word.HALT);
                    int ticks = Spells.holdLength(target, 40);
                    Root.apply(target, ticks, RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.ATTACK);
                    Silence.apply(target, ticks);
                    MobSpells.strike(mob, target, MobKit.damage(4) * 0.5f);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.SNEAK, "The Vortex", 3, 900, 20).entry("weave_the_vortex").weight(12).sight()
                .when((mob, target, sl) -> DamageLink.redirectTarget(mob) == null)
                .cast((mob, target, sl) -> {
                    int ticks = 160;
                    DamageLink.redirect(mob, target, 0.4f, ticks);
                    Later.repeat(sl, 5, ticks, tick -> {
                        if (!MobSpells.casterStillHere(mob, sl) || !target.isAlive() || target.level() != sl) return false;
                        if (tick % 20 == 0) {
                            MobSpells.strike(mob, target, MobKit.damage(3) * 0.12f);
                            Healing.apply(mob, mob.getMaxHealth() * ChaosMistPathwayVortex.HEALTH);
                        }
                        ChaosMistPathwayFxHigher.thread(sl, target, mob, ChaosMistPathwayVortex.Flow.HEALTH.color, "truth_mob_drinks" + mob.getId(), 5);
                        ChaosMistPathwayFxHigher.thread(sl, mob, target, ChaosMistPathwayVortex.Flow.WOUNDS.color, "truth_mob_wounds" + mob.getId(), 5);
                        return true;
                    });
                    MobKit.puff(sl, mob.position().add(0, 1, 0), PALE, 30, 0.8);
                    MobKit.puff(sl, target.position().add(0, 1, 0), GRAY, 20, 0.6);
                    return true;
                }));
    }
}
