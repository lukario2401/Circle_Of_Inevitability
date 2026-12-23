package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hermit;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Orbit;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.status.Substitute;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Hermit abilities as a Beyonder mob casts them (blasphemy_slate/beyonder_mobs: MobAbility, MobCasting).
 *
 * The Hermit's abilities are written for any caster (its caster a LivingEntity, its aim the caster's
 * facing), so a mob casts the code a player does: the wheel entries through MobSpells.aimedEntry, the keys' parts
 * (pry, weakPointStrike, sidestep, hex, spellbolts) once the mob has paid. Its Study is its own (status/Study takes any
 * caster), and casting anything ends its Embodiment of Knowledge, as for a player. A mob pays what an ability costs:
 * the Law of Three, the Whisper and Obscurity's discounts on costs are a player's. HermitMobs.Events keeps
 * its casts going as a player's tick does.
 *
 *   1  Mystery Prying (9)
 *   2  Weak-Point Strike (8), Sidestep (8, sneak)
 *   3  Hex (7), Spellbolts (7, sneak; the Knowledge Orbs from 2)
 *   5  Stars (5): Starlight Cage, Stellar Self, Star Fall, Star Guard
 *   6  Retellings and Prophecy (4): Sleeping Beauty, Avalon, Achilles' Heel, Pandora's Box (3), Foresight (3),
 *      Prophecy of Ruin (3)
 *   7  Knowledge (2): Informatization, Erase, Knowledge Overload (1), Lance of Knowledge (1), Condense Knowledge (1),
 *      Embodiment of Knowledge (0), Indoctrination (0), Divine Kingdom (0)
 *
 * Left out: Dowsing (1, sneak: it points a player at what hides), Read Scroll and Inscribe Scroll (4: a player's
 * pouch of scrolls).
 */
public final class HermitMobs {

    private static final int PRY_MOB_COOLDOWN = 600;
    private static final int STRIKE_MOB_COOLDOWN = 100;
    private static final int SIDESTEP_MOB_COOLDOWN = 200;
    private static final int HEX_MOB_COOLDOWN = 400;
    private static final int BOLT_MOB_COOLDOWN = 120;

    private HermitMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        String P = Hermit.PATHWAY;

        // ---- key 1: Mystery Prying (Dowsing shows a player the way: left out)
        MobAbilities.register(MobAbility.of(P, 1, MobAbility.NORMAL)
                .cost(Hermit.PRY_COST).cooldown(Math.max(PRY_MOB_COOLDOWN, Hermit.PRY_TICKS + 200))
                .range(Hermit.PRY_REACH)
                .when((mob, target, sl) -> !Hermit.isActive(mob, Hermit.PRY_UNTIL))
                .cast(cast(MobSpells.aimedCore(Hermit::pry))));

        // ---- key 2: Weak-Point Strike / Sidestep
        MobAbilities.register(MobAbility.of(P, 2, MobAbility.NORMAL)
                .cost(Hermit.STRIKE_COST).cooldown(STRIKE_MOB_COOLDOWN).weight(14)
                .range(Hermit.STRIKE_STEP + Hermit.STRIKE_REACH).sight()
                .cast(cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    Vec3 stand = Hermit.strikeSpot(mob, sl, target);
                    if (stand == null) return false;
                    Hermit.weakPointStrike(mob, sl, target, stand);
                    return true;
                })));
        MobAbilities.register(MobAbility.of(P, 2, MobAbility.SNEAK).named("Sidestep")
                .cost(Hermit.SIDESTEP_COST).cooldown(SIDESTEP_MOB_COOLDOWN)
                .range(5.0)
                .when((mob, target, sl) -> !Substitute.isArmed(mob) && !Hermit.isActive(mob, Hermit.SIDESTEP_UNTIL))
                .cast(cast(MobSpells.aimedCore(Hermit::sidestep))));

        // ---- key 3: Hex / Spellbolts
        MobAbilities.register(MobAbility.of(P, 3, MobAbility.NORMAL)
                .cost(Hermit.HEX_COST).cooldown(Math.max(HEX_MOB_COOLDOWN, Hermit.HEX_TICKS))
                .range(Hermit.HEX_RANGE).sight()
                .cast(cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    Hermit.hex(mob, sl, target, Hermit.HEX_TICKS);
                    return true;
                })));
        MobAbilities.register(MobAbility.of(P, 3, MobAbility.SNEAK).named("Spellbolts")
                .cost(Hermit.BOLT_COST).cooldown(BOLT_MOB_COOLDOWN).weight(14)
                .range(Hermit.BOLT_RANGE).sight()
                .cast(cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    return Hermit.spellbolts(mob, sl, 1f);
                })));

        // ---- key 5: the Stars wheel
        entry(5, "starlight_cage", "Starlight Cage", HermitStars.CAGE_SEQUENCE, HermitStars.CAGE_COST,
                HermitStars.CAGE_COOLDOWN, HermitStars.CAGE_RANGE, true, HermitStars::starlightCage, null);
        entry(5, "stellar_self", "Stellar Self", HermitStars.STELLAR_SEQUENCE, HermitStars.STELLAR_COST,
                HermitStars.STELLAR_COOLDOWN, HermitStars.STELLAR_RANGE + 4.0, true, HermitStars::stellarSelf,
                (mob, target, sl) -> mob.distanceTo(target) > 6.0);                       // to get at a target off
        entry(5, "star_fall", "Star Fall", HermitStars.FALL_SEQUENCE, HermitStars.FALL_COST,
                HermitStars.FALL_COOLDOWN, HermitStars.FALL_RANGE, true, HermitStars::starFall, null);
        entry(5, "star_guard", "Star Guard", HermitStars.GUARD_SEQUENCE, HermitStars.GUARD_COST,
                Math.max(HermitStars.GUARD_COOLDOWN, HermitStars.GUARD_TICKS), 16.0, false, HermitStars::starGuard,
                (mob, target, sl) -> !Orbit.isOpen(mob, HermitStars.GUARD));

        // ---- key 6: the Retellings and Prophecy wheel
        entry(6, "sleeping_beauty", "Sleeping Beauty", HermitRetellings.BEAUTY_SEQUENCE, HermitRetellings.BEAUTY_COST,
                HermitRetellings.BEAUTY_COOLDOWN, HermitRetellings.BEAUTY_RADIUS, false,
                HermitRetellings::sleepingBeauty, null);
        entry(6, "avalon", "Avalon", HermitRetellings.AVALON_SEQUENCE, HermitRetellings.AVALON_COST,
                Math.max(HermitRetellings.AVALON_COOLDOWN, HermitRetellings.AVALON_TICKS), HermitRetellings.AVALON_RADIUS,
                false, HermitRetellings::avalon, null);
        entry(6, "achilles_heel", "Achilles' Heel", HermitRetellings.HEEL_SEQUENCE, HermitRetellings.HEEL_COST,
                HermitRetellings.HEEL_COOLDOWN, HermitRetellings.HEEL_RANGE, true, HermitRetellings::achillesHeel, null);
        entry(6, "pandoras_box", "Pandora's Box", HermitRetellings.BOX_SEQUENCE, HermitRetellings.BOX_COST,
                HermitRetellings.BOX_COOLDOWN, HermitRetellings.BOX_RADIUS, false, HermitRetellings::pandorasBox, null);
        entry(6, "foresight", "Foresight", HermitRetellings.FORESIGHT_SEQUENCE, HermitRetellings.FORESIGHT_COST,
                Math.max(HermitRetellings.FORESIGHT_COOLDOWN, HermitRetellings.FORESIGHT_TICKS), 12.0, false,
                HermitRetellings::foresight, null);
        entry(6, "prophecy_of_ruin", "Prophecy of Ruin", HermitRetellings.PROPHECY_SEQUENCE, HermitRetellings.PROPHECY_COST,
                HermitRetellings.PROPHECY_COOLDOWN, HermitRetellings.PROPHECY_RANGE, true,
                HermitRetellings::prophecyOfRuin, null);

        // ---- key 7: the Knowledge wheel
        entry(7, "informatization", "Informatization", HermitKnowledge.INFO_SEQUENCE, HermitKnowledge.INFO_COST,
                HermitKnowledge.INFO_COOLDOWN, 12.0, false, HermitKnowledge::informatization,
                (mob, target, sl) -> !HermitKnowledge.isInformatized(mob)
                        && mob.getHealth() < mob.getMaxHealth() * 0.6f);                   // when the fight goes badly
        entry(7, "erase", "Erase", HermitKnowledge.ERASE_SEQUENCE, HermitKnowledge.ERASE_COST,
                HermitKnowledge.ERASE_COOLDOWN, HermitKnowledge.ERASE_RANGE, true, HermitKnowledge::erase, null);
        entry(7, "knowledge_overload", "Knowledge Overload", HermitKnowledge.OVERLOAD_SEQUENCE, HermitKnowledge.OVERLOAD_COST,
                HermitKnowledge.OVERLOAD_COOLDOWN, HermitKnowledge.OVERLOAD_RANGE, true,
                HermitKnowledge::knowledgeOverload, null);
        entry(7, "lance_of_knowledge", "Lance of Knowledge", HermitKnowledge.LANCE_SEQUENCE, HermitKnowledge.LANCE_COST,
                HermitKnowledge.LANCE_COOLDOWN, HermitKnowledge.LANCE_RANGE, true,
                HermitKnowledge::lanceOfKnowledge, null);
        entry(7, "condense_knowledge", "Condense Knowledge", HermitKnowledge.CONDENSE_SEQUENCE, HermitKnowledge.CONDENSE_COST,
                HermitKnowledge.CONDENSE_COOLDOWN, 12.0, false, HermitKnowledge::condenseKnowledge, null);
        entry(7, "embodiment_of_knowledge", "Embodiment of Knowledge", HermitKnowledge.EMBODIMENT_SEQUENCE,
                HermitKnowledge.EMBODIMENT_COST, HermitKnowledge.EMBODIMENT_COOLDOWN, 16.0, false,
                HermitKnowledge::embodiment,
                (mob, target, sl) -> !HermitKnowledge.isEmbodied(mob) && mob.getHealth() < mob.getMaxHealth() * 0.5f);
        entry(7, "indoctrination", "Indoctrination", HermitKnowledge.INDOCTRINATION_SEQUENCE,
                HermitKnowledge.INDOCTRINATION_COST, HermitKnowledge.INDOCTRINATION_COOLDOWN,
                HermitKnowledge.INDOCTRINATION_RADIUS, false, HermitKnowledge::indoctrination, null);
        entry(7, "divine_kingdom", "Divine Kingdom", HermitKnowledge.KINGDOM_SEQUENCE, HermitKnowledge.KINGDOM_COST,
                Math.max(HermitKnowledge.KINGDOM_COOLDOWN, HermitKnowledge.KINGDOM_TICKS + 600), 32.0, false,
                HermitKnowledge::divineKingdom,
                (mob, target, sl) -> !Zone.isOpen(mob, HermitKnowledge.KINGDOM));    // never to end it
    }

    /** One wheel entry as an ability of its own (aimed at its target; a refusal spends nothing). */
    private static void entry(int key, String entry, String name, int sequence, int cost, int cooldown, double range,
                              boolean sight, MobSpells.Entry cast, MobAbility.When when) {
        MobAbility ability = MobAbility.of(Hermit.PATHWAY, key, MobAbility.NORMAL).entry(entry).named(name)
                .sequence(sequence).cost(cost).cooldown(Math.max(100, cooldown))
                .range(range).cast(cast(MobSpells.aimedEntry(cast)));
        if (sight) ability.sight();
        if (when != null) ability.when(when);
        MobAbilities.register(ability);
    }

    /** A cast that went off ends the mob's Embodiment of Knowledge (cast before this tick), as a player's casts do. */
    private static MobAbility.Cast cast(MobAbility.Cast cast) {
        return (mob, target, sl) -> {
            if (!cast.run(mob, target, sl)) return false;
            HermitKnowledge.castSomething(mob);
            return true;
        };
    }

    // =========================
    // Events
    // =========================

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class Events {

        /** A Hermit mob: what a player's tick does for its casts (the prying eyes, Foresight, Informatization). */
        @SubscribeEvent
        public static void onHermitMobTick(LivingEvent.LivingTickEvent event) {
            if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel sl)) return;
            if (!Hermit.PATHWAY.equals(Beyonders.pathwayOf(mob))) return;
            if (Hermit.isActive(mob, Hermit.PRY_UNTIL)) Hermit.pryTick(mob, sl);
            HermitRetellings.tick(mob, sl);
            HermitKnowledge.tick(mob, sl);
        }
    }
}
