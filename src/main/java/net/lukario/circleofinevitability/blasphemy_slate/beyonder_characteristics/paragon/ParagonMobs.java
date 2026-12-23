package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.paragon;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.status.FallGuard;
import net.lukario.circleofinevitability.combat.History;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Appraisal;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * Paragon abilities as a Beyonder mob casts them (blasphemy_slate/beyonder_mobs: MobAbility, MobCasting).
 *
 * The Paragon's abilities are written for any caster (its caster a LivingEntity, its aim the caster's facing), so
 * a mob casts the code a player does: the wheel entries through MobSpells.aimedEntry, the keys' parts (throwFlask,
 * survey, ritualCircle, appraise, flawGives) once the mob has paid. Its Appraisal marks are its own (status/Appraisal
 * takes any caster), its dolls and golems are status/Construct's for it, and Recall steps back through combat/History,
 * which keeps a record for a Paragon mob (ParagonMobs.Events). A mob pays what the ability costs: Quick
 * Study and the Rite are a player's discounts. Casting anything ends its Masterwork, as for a player.
 *
 *   1  Compound Flask (9; a second flask from 6), Recall (9, sneak: itself, when hurt)
 *   2  Survey (8), Ritual Circle (8, sneak)
 *   3  Appraise (7), Exploit Flaw (7, sneak: on what it Appraised; every marked enemy near from 1)
 *   4  Workshop (6): Clockwork Rifle, Spirit Cannon, Mystic Brooch
 *   5  Astronomy (5): Star of Curses, Blessing of Stars, False Constellations, Meteor Shower
 *   6  Alchemy and Arcana (4): Living Doll, Golem, Mechanical Body (no jetpack), Dissociation (3), Knowledge
 *      Spirit (3); the white steam (2) while it wears the body, when hurt
 *   7  Civilization (2): Rewrite Principles, Colossus and its Fusion Beam, Scrolls of Civilization (1), Mathematical
 *      Maze (1), Masterwork (1), Reality Knowledge (0), Illusory Book (0), Mechanical Heaven (0)
 *
 * Left out: Recall of an ally (1: it sends back a player ally; a mob steps back itself).
 */
public final class ParagonMobs {

    // ---------- mob cooldowns (ticks): a player's keys have none (Paragon.KEY_COOLDOWNS)
    private static final int FLASK_MOB_COOLDOWN = 80;
    private static final int RECALL_MOB_COOLDOWN = 400;
    private static final int SURVEY_MOB_COOLDOWN = 400;
    private static final int RITUAL_MOB_COOLDOWN = 600;
    private static final int APPRAISE_MOB_COOLDOWN = 160;
    private static final int EXPLOIT_MOB_COOLDOWN = 120;
    private static final int STEAM_MOB_COOLDOWN = 400;
    private static final float RECALL_MOB_HURT = 0.5f;          // it steps back below this much of its health...
    private static final float RECALL_MOB_GAIN = 0.15f;         // ...to a moment it had this much more of its health
    private static final float STEAM_MOB_HURT = 0.4f;

    private ParagonMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        String P = Paragon.PATHWAY;

        // ---- key 1: Compound Flask / Recall
        MobAbilities.register(MobAbility.of(P, 1, MobAbility.NORMAL)
                .cost(Paragon.FLASK_COST).cooldown(FLASK_MOB_COOLDOWN).weight(14)
                .range(Paragon.FLASK_RANGE).sight()
                .cast(cast("compound_flask", (mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    Paragon.throwFlask(mob, sl);
                    if (Beyonder.hasSequence(mob, Paragon.TWIN_FLASK_SEQUENCE)) {
                        Later.run(sl, Paragon.TWIN_FLASK_DELAY, () -> {
                            if (!MobSpells.casterStillHere(mob, sl)) return;
                            if (target.isAlive()) MobSpells.face(mob, target);
                            Paragon.throwFlask(mob, sl);
                        });
                    }
                    return true;
                })));
        MobAbilities.register(MobAbility.of(P, 1, MobAbility.SNEAK).named("Recall")
                .cost(Paragon.RECALL_COST).cooldown(RECALL_MOB_COOLDOWN).anyRange()
                .when((mob, target, sl) -> mob.getHealth() < mob.getMaxHealth() * RECALL_MOB_HURT && recallTo(mob) != null)
                .cast(cast("recall", ParagonMobs::recall)));

        // ---- key 2: Survey / Ritual Circle
        MobAbilities.register(MobAbility.of(P, 2, MobAbility.NORMAL)
                .cost(Paragon.SURVEY_COST).cooldown(SURVEY_MOB_COOLDOWN).weight(5)
                .range(Paragon.SURVEY_REACH)
                .when((mob, target, sl) -> !target.hasEffect(MobEffects.GLOWING))
                .cast(cast("survey", MobSpells.aimedCore(Paragon::survey))));
        MobAbilities.register(MobAbility.of(P, 2, MobAbility.SNEAK).named("Ritual Circle")
                .cost(Paragon.RITUAL_COST).cooldown(Math.max(RITUAL_MOB_COOLDOWN, Paragon.RITUAL_TICKS + 100))
                .range(12.0)
                .when((mob, target, sl) -> !Zone.isOpen(mob, Paragon.RITUAL))
                .cast(cast("ritual_circle", MobSpells.aimedCore(Paragon::ritualCircle))));

        // ---- key 3: Appraise / Exploit Flaw
        MobAbilities.register(MobAbility.of(P, 3, MobAbility.NORMAL)
                .cost(Paragon.APPRAISE_COST).cooldown(APPRAISE_MOB_COOLDOWN).weight(14)
                .range(Paragon.APPRAISE_RANGE).sight()
                .when((mob, target, sl) -> !Appraisal.isMarked(mob, target))
                .cast(cast("appraise", (mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    Paragon.appraise(mob, sl, target);
                    return true;
                })));
        MobAbilities.register(MobAbility.of(P, 3, MobAbility.SNEAK).named("Exploit Flaw")
                .cost(Paragon.EXPLOIT_COST).cooldown(EXPLOIT_MOB_COOLDOWN).weight(16)
                .range(Paragon.EXPLOIT_RANGE).sight()
                .when((mob, target, sl) -> Appraisal.isMarked(mob, target))
                .cast(cast("exploit_flaw", ParagonMobs::exploitFlaw)));

        // ---- key 4: the Workshop wheel
        entry(4, "clockwork_rifle", "Clockwork Rifle", ParagonWorkshop.RIFLE_SEQUENCE, ParagonWorkshop.RIFLE_COST,
                ParagonWorkshop.RIFLE_COOLDOWN, ParagonWorkshop.RIFLE_RANGE, true, ParagonWorkshop::clockworkRifle, null);
        entry(4, "spirit_cannon", "Spirit Cannon", ParagonWorkshop.CANNON_SEQUENCE, ParagonWorkshop.CANNON_COST,
                Math.max(ParagonWorkshop.CANNON_COOLDOWN, ParagonWorkshop.CANNON_TICKS), ParagonWorkshop.CANNON_REACH,
                false, ParagonWorkshop::spiritCannon, null);
        entry(4, "mystic_brooch", "Mystic Brooch", ParagonWorkshop.BROOCH_SEQUENCE, ParagonWorkshop.BROOCH_COST,
                ParagonWorkshop.BROOCH_COOLDOWN, 16.0, false, ParagonWorkshop::mysticBrooch, null);

        // ---- key 5: the Astronomy wheel
        entry(5, "star_of_curses", "Star of Curses", ParagonAstronomy.CURSE_SEQUENCE, ParagonAstronomy.CURSE_COST,
                ParagonAstronomy.CURSE_COOLDOWN, ParagonAstronomy.CURSE_RANGE, true, ParagonAstronomy::starOfCurses, null);
        entry(5, "blessing_of_stars", "Blessing of Stars", ParagonAstronomy.BLESSING_SEQUENCE, ParagonAstronomy.BLESSING_COST,
                ParagonAstronomy.BLESSING_COOLDOWN, ParagonAstronomy.BLESSING_RANGE, true, ParagonAstronomy::blessingOfStars, null);
        entry(5, "false_constellations", "False Constellations", ParagonAstronomy.SKY_SEQUENCE, ParagonAstronomy.SKY_COST,
                Math.max(ParagonAstronomy.SKY_COOLDOWN, ParagonAstronomy.SKY_TICKS), ParagonAstronomy.SKY_RANGE, false,
                ParagonAstronomy::falseConstellations, null);
        entry(5, "meteor_shower", "Meteor Shower", ParagonAstronomy.METEOR_SEQUENCE, ParagonAstronomy.METEOR_COST,
                ParagonAstronomy.METEOR_COOLDOWN, ParagonAstronomy.METEOR_RANGE, true, ParagonAstronomy::meteorShower, null);

        // ---- key 6: the Alchemy and Arcana wheel
        entry(6, "living_doll", "Living Doll", ParagonAlchemy.DOLL_SEQUENCE, ParagonAlchemy.DOLL_COST,
                Math.max(ParagonAlchemy.DOLL_COOLDOWN, ParagonAlchemy.DOLL_TICKS), 16.0, false, ParagonAlchemy::livingDoll, null);
        entry(6, "golem", "Golem", ParagonAlchemy.GOLEM_SEQUENCE, ParagonAlchemy.GOLEM_COST,
                ParagonAlchemy.GOLEM_COOLDOWN, 16.0, false, ParagonAlchemy::golem, null);
        entry(6, "mechanical_body", "Mechanical Body", ParagonAlchemy.MECH_SEQUENCE, ParagonAlchemy.MECH_COST,
                ParagonAlchemy.MECH_COOLDOWN, 16.0, false, ParagonAlchemy::mechanicalBody,
                (mob, target, sl) -> !Paragon.wearsMechanicalBody(mob));                // never to take it off
        MobAbilities.register(MobAbility.of(P, 6, MobAbility.NORMAL).entry("steam_form").named("White Steam")
                .sequence(ParagonAlchemy.STEAM_SEQUENCE).cooldown(STEAM_MOB_COOLDOWN)       // free, as a player's
                .range(ParagonAlchemy.STEAM_RANGE)
                .when((mob, target, sl) -> Paragon.wearsMechanicalBody(mob) && !Paragon.isActive(mob, ParagonAlchemy.STEAM_UNTIL)
                        && mob.getHealth() < mob.getMaxHealth() * STEAM_MOB_HURT)
                .cast(cast("mechanical_body", MobSpells.aimedCore(ParagonAlchemy::steamForm))));
        entry(6, "dissociation", "Dissociation", ParagonAlchemy.DISSOCIATION_SEQUENCE, ParagonAlchemy.DISSOCIATION_COST,
                ParagonAlchemy.DISSOCIATION_COOLDOWN, ParagonAlchemy.DISSOCIATION_RANGE, true, ParagonAlchemy::dissociation, null);
        entry(6, "knowledge_spirit", "Knowledge Spirit", ParagonAlchemy.SPIRIT_SEQUENCE, ParagonAlchemy.SPIRIT_COST,
                ParagonAlchemy.SPIRIT_COOLDOWN, ParagonAlchemy.SPIRIT_RANGE, true, ParagonAlchemy::knowledgeSpirit, null);

        // ---- key 7: the Civilization wheel
        entry(7, "rewrite_principles", "Rewrite Principles", ParagonCivilization.PRINCIPLES_SEQUENCE, ParagonCivilization.PRINCIPLES_COST,
                ParagonCivilization.PRINCIPLES_COOLDOWN, ParagonCivilization.PRINCIPLES_RANGE, true,
                ParagonCivilization::rewritePrinciples, null);
        entry(7, "colossus", "Colossus", ParagonCivilization.COLOSSUS_SEQUENCE, ParagonCivilization.COLOSSUS_COST,
                ParagonCivilization.COLOSSUS_COOLDOWN, 16.0, false, ParagonCivilization::colossus,
                (mob, target, sl) -> !ParagonCivilization.colossusStands(mob));
        MobAbilities.register(MobAbility.of(P, 7, MobAbility.NORMAL).entry("fusion_beam").named("Fusion Beam")
                .sequence(ParagonCivilization.COLOSSUS_SEQUENCE).cooldown(ParagonCivilization.FUSION_COOLDOWN)   // free
                .range(ParagonCivilization.FUSION_RANGE).sight().weight(20)
                .when((mob, target, sl) -> ParagonCivilization.colossusStands(mob))
                .cast(cast("colossus", MobSpells.aimedCore(ParagonCivilization::fireFusionBeam))));
        entry(7, "scrolls_of_civilization", "Scrolls of Civilization", ParagonCivilization.SCROLLS_SEQUENCE,
                ParagonCivilization.SCROLLS_COST, Math.max(ParagonCivilization.SCROLLS_COOLDOWN, ParagonCivilization.SCROLLS_TICKS),
                ParagonCivilization.SCROLLS_RADIUS + 10.0, false, ParagonCivilization::scrollsOfCivilization, null);
        entry(7, "mathematical_maze", "Mathematical Maze", ParagonCivilization.MAZE_SEQUENCE, ParagonCivilization.MAZE_COST,
                ParagonCivilization.MAZE_COOLDOWN, ParagonCivilization.MAZE_RANGE, true, ParagonCivilization::mathematicalMaze, null);
        entry(7, "masterwork", "Masterwork", ParagonCivilization.MASTERWORK_SEQUENCE, ParagonCivilization.MASTERWORK_COST,
                ParagonCivilization.MASTERWORK_COOLDOWN, ParagonCivilization.MASTERWORK_RADIUS, false, ParagonCivilization::masterwork,
                (mob, target, sl) -> !Zone.isOpen(mob, ParagonCivilization.MASTERWORK));
        entry(7, "reality_knowledge", "Reality Knowledge", ParagonCivilization.REALITY_SEQUENCE, ParagonCivilization.REALITY_COST,
                ParagonCivilization.REALITY_COOLDOWN, ParagonCivilization.REALITY_RANGE, true, ParagonCivilization::realityKnowledge, null);
        entry(7, "illusory_book", "Illusory Book", ParagonCivilization.BOOK_SEQUENCE, ParagonCivilization.BOOK_COST,
                ParagonCivilization.BOOK_COOLDOWN, ParagonCivilization.BOOK_RANGE, true, ParagonCivilization::illusoryBook, null);
        entry(7, "mechanical_heaven", "Mechanical Heaven", ParagonCivilization.HEAVEN_SEQUENCE, ParagonCivilization.HEAVEN_COST,
                Math.max(ParagonCivilization.HEAVEN_COOLDOWN, ParagonCivilization.HEAVEN_TICKS + 600), 32.0, false,
                ParagonCivilization::mechanicalHeaven,
                (mob, target, sl) -> !Zone.isOpen(mob, ParagonCivilization.HEAVEN));       // never to end it
    }

    /** One wheel entry as an ability of its own (aimed at its target; a refusal spends nothing). */
    private static void entry(int key, String entry, String name, int sequence, int cost, int cooldown, double range,
                              boolean sight, MobSpells.Entry cast, MobAbility.When when) {
        MobAbility ability = MobAbility.of(Paragon.PATHWAY, key, MobAbility.NORMAL).entry(entry).named(name)
                .sequence(sequence).cost(cost).cooldown(Math.max(100, cooldown))
                .range(range).cast(cast(entry, MobSpells.aimedEntry(cast)));
        if (sight) ability.sight();
        if (when != null) ability.when(when);
        MobAbilities.register(ability);
    }

    /** A cast that went off ends the mob's Masterwork, as anything else a player casts ends theirs. */
    private static MobAbility.Cast cast(String name, MobAbility.Cast cast) {
        return (mob, target, sl) -> {
            if (!cast.run(mob, target, sl)) return false;
            ParagonCivilization.castSomething(mob, name);
            return true;
        };
    }

    // =========================
    // A mob's own versions
    // =========================

    /** How far back its Recall goes (as a player's: further from Astronomer). */
    private static int recallTicks(LivingEntity mob) {
        return Beyonder.hasSequence(mob, Paragon.RECALL_FAR_SEQUENCE) ? Paragon.RECALL_FAR_TICKS : Paragon.RECALL_TICKS;
    }

    /** The moment it would step back to: one where it stood elsewhere, was healthier, and the spot is free. Or null. */
    private static History.Moment recallTo(LivingEntity mob) {
        if (Root.has(mob, RootRestriction.MOVE) || Root.has(mob, RootRestriction.TELEPORT)) return null;
        if (!(mob.level() instanceof ServerLevel sl)) return null;
        History.Moment then = History.asFarAs(mob, recallTicks(mob));
        if (then == null || then.position().distanceToSqr(mob.position()) < 0.25) return null;
        if (then.health() < mob.getHealth() + mob.getMaxHealth() * RECALL_MOB_GAIN) return null;
        return Spells.fits(mob, sl, then.position()) ? then : null;
    }

    /** Recall: it steps back to where it stood, with back half the health it lost since. */
    private static boolean recall(Mob mob, LivingEntity target, ServerLevel sl) {
        History.Moment then = recallTo(mob);
        if (then == null) return false;
        Vec3 from = mob.position();
        float lost = Math.max(0f, then.health() - mob.getHealth());
        mob.teleportTo(then.position().x, then.position().y, then.position().z);
        mob.fallDistance = 0;
        FallGuard.protect(mob, Paragon.RECALL_LANDING);
        if (lost > 0f) mob.heal(lost * Paragon.RECALL_HEAL);
        ParagonFx.recall(sl, mob, from, then.position());
        History.forget(mob);                                                     // a step back cannot be stepped back again
        return true;
    }

    /** Exploit Flaw on what it Appraised (from Sequence 1 every enemy near that it marked too). */
    private static boolean exploitFlaw(Mob mob, LivingEntity aimed, ServerLevel sl) {
        List<LivingEntity> targets = new ArrayList<>();
        if (Appraisal.isMarked(mob, aimed)) targets.add(aimed);
        if (Beyonder.hasSequence(mob, Paragon.EXPLOIT_ALL_SEQUENCE)) {
            for (LivingEntity marked : Appraisal.markedBy(mob)) {
                if (marked != aimed && marked.distanceTo(mob) <= Paragon.EXPLOIT_ALL_RANGE && Spells.isEnemy(mob, marked)) targets.add(marked);
            }
        }
        if (targets.isEmpty()) return false;
        MobSpells.face(mob, aimed);
        if (targets.size() > 1) ParagonFx.exploitAll(sl, mob, targets);
        else ParagonFx.exploitFlaw(sl, mob, targets.get(0));
        for (LivingEntity target : targets) {
            float share = target == aimed ? 1f : Paragon.EXPLOIT_ALL_SHARE;
            Later.run(sl, ParagonFx.FLAW_LANDS, () -> {
                if (!MobSpells.casterStillHere(mob, sl) || !target.isAlive() || target.level() != sl) return;
                Paragon.flawGives(mob, sl, target, share);
            });
        }
        return true;
    }

    // =========================
    // Events
    // =========================

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class Events {

        /** A Paragon mob: its record for Recall, and what a player's tick does for its casts (body, colossus...). */
        @SubscribeEvent
        public static void onParagonMobTick(LivingEvent.LivingTickEvent event) {
            if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel sl)) return;
            if (!Paragon.PATHWAY.equals(Beyonders.pathwayOf(mob))) return;
            History.write(mob);
            ParagonAlchemy.tick(mob, sl);
            ParagonCivilization.tick(mob, sl);
        }
    }
}
