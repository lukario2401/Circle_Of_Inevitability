package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Crimes;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Set;

/**
 * Chaos Mist abilities as a Beyonder mob casts them (blasphemy_slate/beyonder_mobs: MobKit). Keys 1 to 3 here, the higher
 * ones in ChaosMistPathwayHigherMobs.
 *
 *   1  Silver Word (9: your blows go soft), Introduce (9, sneak: what stands near turns on you)
 *   2  Out of the Shadow (8: behind you, and a blow), Concealment (8, sneak: unseen when hurt)
 *   3  Accuse (7: one of your real crimes is punished), Caught in the Act (7, sneak: you were striking or casting)
 */
public final class ChaosMistPathwayMobs {

    private static final String P = ChaosMistPathway.PATHWAY;
    private static final double INTRODUCE_RADIUS = 14;

    private ChaosMistPathwayMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        MobAbilities.register(MobKit.ability(P, 1, MobAbility.NORMAL, "Silver Word", 9, 220, 16).entry("silver_word").weight(12).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    ChaosMistPathwayFx.silverWord(sl, mob, target);
                    Enfeebled.apply(target, "truth_silver_word", 0.4f, 100);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 1, MobAbility.SNEAK, "Introduce", 9, 400, 24).entry("introduce").sight()
                .when((mob, target, sl) -> !guests(mob, target).isEmpty())
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    for (Mob guest : guests(mob, target)) {
                        Taunt.apply(guest, target, 300);
                        ChaosMistPathwayFx.introduced(sl, guest, target, false);
                    }
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.NORMAL, "Out of the Shadow", 8, 160, 18).entry("shadow_form").weight(14).sight()
                .when((mob, target, sl) -> !Root.has(mob, RootRestriction.TELEPORT))
                .cast((mob, target, sl) -> {
                    Vec3 from = mob.position(), spot = MobSpells.spotBefore(mob, sl, target);
                    if (spot == null || !MobSpells.stepTo(mob, sl, spot)) return false;
                    ChaosMistPathwayFx.swapped(sl, from, spot);
                    MobSpells.face(mob, target);
                    MobSpells.strike(mob, target, MobKit.damage(8));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.SNEAK, "Concealment", 8, 500, 24).entry("shadow_concealment")
                .when((mob, target, sl) -> MobSpells.hurt(mob, 0.5f))
                .cast((mob, target, sl) -> {
                    ChaosMistPathwayFx.concealed(sl, mob, true);
                    MobKit.effect(mob, MobEffects.INVISIBILITY, 120, 0);
                    MobKit.effect(mob, MobEffects.SPEED, 120, 1);
                    MobKit.effect(mob, MobEffects.REGENERATION, 120, 1);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.NORMAL, "Accuse", 7, 260, 20).entry("accuse").weight(14).sight()
                .when((mob, target, sl) -> !Crimes.open(target, mob).isEmpty())
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    Set<Crimes.Crime> open = Crimes.open(target, mob);
                    if (open.isEmpty()) return false;
                    Crimes.Crime crime = List.copyOf(open).get(mob.getRandom().nextInt(open.size()));
                    Crimes.charge(target, crime, mob);
                    // a mob's word is not enough to kill on the spot: it draws from the other punishments
                    List<ChaosMistPathwayPunishments.Punishment> pool = ChaosMistPathwayPunishments.POOLS.get(crime).stream().filter(p -> !p.id().equals("death")).toList();
                    ChaosMistPathwayProsecution.verdict(mob, target, sl, crime, pool.get(mob.getRandom().nextInt(pool.size())));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.SNEAK, "Caught in the Act", 7, 300, 16).entry("caught_in_the_act").sight()
                .when((mob, target, sl) -> ChaosMistPathwayProsecution.inTheAct(target))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    ChaosMistPathwayProsecution.catchIt(target, sl, Spells.holdLength(target, 40));
                    return true;
                }));
        ChaosMistPathwayHigherMobs.register();
        ChaosMistPathwayChaosMobs.register();
    }

    /** Creatures standing about that have no quarrel yet. */
    private static List<Mob> guests(Mob mob, net.minecraft.world.entity.LivingEntity target) {
        return mob.level().getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(INTRODUCE_RADIUS),
                e -> e != mob && e != target && e.isAlive() && e.getTarget() == null
                        && e instanceof net.minecraft.world.entity.monster.Enemy).stream().limit(3).toList();
    }
}
