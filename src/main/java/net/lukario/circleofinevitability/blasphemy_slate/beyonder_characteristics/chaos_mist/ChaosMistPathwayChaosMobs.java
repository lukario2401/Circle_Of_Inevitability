package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Later;

/** Key 7 of the Chaos Mist Pathway as a Beyonder mob casts it (MobKit). ChaosMistPathwayMobs calls register() last. */
final class ChaosMistPathwayChaosMobs {

    private static final String P = ChaosMistPathway.PATHWAY;

    private ChaosMistPathwayChaosMobs() {}

    static void register() {
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "Profane the Sacred", 2, 500, 32).entry("profane_the_sacred").weight(14).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    ChaosMistPathwayOpposites.profane(mob, sl, target);
                    Later.run(sl, 13, () -> {
                        if (MobSpells.casterStillHere(mob, sl) && target.isAlive() && target.level() == sl) MobSpells.strike(mob, target, MobKit.damage(2) * 0.8f);
                    });
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.SNEAK, "The Flaw in You", 1, 900, 32).entry("the_flaw_in_everyone").sight()
                .when((mob, target, sl) -> ChaosMistPathwayFlaws.ruling(target) == null)
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    ChaosMistPathwayFlaws.strike(mob, sl, target, ChaosMistPathwayFlaws.of(target));
                    ChaosMistPathwayFx.play(sl, mob.position(), "flaw", 1.2f, 1f);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.SNEAK, "Nothing Is Certain", 0, 1200, 48).entry("nothing_is_certain")
                .when((mob, target, sl) -> mob.getHealth() < mob.getMaxHealth() * 0.5f)
                .cast((mob, target, sl) -> {                                          // its last wounds never were
                    Healing.apply(mob, mob.getMaxHealth() * 0.3f);
                    ChaosMistPathwayFxHighest.asked(sl, mob, true);
                    ChaosMistPathwayFxHighest.neverWas(sl, mob);
                    return true;
                }));
    }
}
