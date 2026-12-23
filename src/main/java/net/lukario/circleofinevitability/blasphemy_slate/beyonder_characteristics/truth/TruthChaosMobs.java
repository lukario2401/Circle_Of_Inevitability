package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.truth;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Later;

/** Key 7 of the Chaos Mist Pathway as a Beyonder mob casts it (MobKit). TruthMobs calls register() last. */
final class TruthChaosMobs {

    private static final String P = Truth.PATHWAY;

    private TruthChaosMobs() {}

    static void register() {
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "Profane the Sacred", 2, 500, 32).entry("profane_the_sacred").weight(14).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    TruthOpposites.profane(mob, sl, target);
                    Later.run(sl, 13, () -> {
                        if (MobSpells.casterStillHere(mob, sl) && target.isAlive() && target.level() == sl) MobSpells.strike(mob, target, MobKit.damage(2) * 0.8f);
                    });
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.SNEAK, "The Flaw in You", 1, 900, 32).entry("the_flaw_in_everyone").sight()
                .when((mob, target, sl) -> TruthFlaws.ruling(target) == null)
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    TruthFlaws.strike(mob, sl, target, TruthFlaws.of(target));
                    TruthFx.play(sl, mob.position(), "flaw", 1.2f, 1f);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.SNEAK, "Nothing Is Certain", 0, 1200, 48).entry("nothing_is_certain")
                .when((mob, target, sl) -> mob.getHealth() < mob.getMaxHealth() * 0.5f)
                .cast((mob, target, sl) -> {                                          // its last wounds never were
                    Healing.apply(mob, mob.getMaxHealth() * 0.3f);
                    TruthFxHighest.asked(sl, mob, true);
                    TruthFxHighest.neverWas(sl, mob);
                    return true;
                }));
    }
}
