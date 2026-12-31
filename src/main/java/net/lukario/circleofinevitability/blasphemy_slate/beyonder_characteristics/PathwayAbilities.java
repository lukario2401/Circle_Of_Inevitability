package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.ferry_man.Ferry_Man;
import net.lukario.circleofinevitability.combat.AbilityCharge.Rule;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chained.Chained;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chained.ChainedChains;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chained.ChainedCurses;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chained.ChainedWraith;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chained.ChainedZombie;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.demoness.Demoness;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.miracle_invoker.MiracleInvoker;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.moon.Moon;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.red_priest.RedPriestPathway;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.profane_presbyter.ProfanePresbyter;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.frenzied_mage.FrenziedMage;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.twilight_giant.TwilightGiant;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.justiciar.JusticiarPathway;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.planeswalker.Planeswalker;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.planeswalker.PlaneswalkerReplication;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.planeswalker.PlaneswalkerTravel;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.planeswalker.PlaneswalkerTricks;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.justiciar.JusticiarPathwayDecrees;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.justiciar.JusticiarPathwayInterrogation;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.justiciar.JusticiarPathwayOrder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.justiciar.JusticiarPathwayVerdicts;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.twilight_giant.TwilightGiantDawn;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.twilight_giant.TwilightGiantDemonHunting;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.twilight_giant.TwilightGiantTwilight;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.paragon.Paragon;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.paragon.ParagonAlchemy;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.paragon.ParagonAstronomy;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.paragon.ParagonCivilization;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.paragon.ParagonWorkshop;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.servant_of_concealment.*;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hermit.Hermit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hermit.HermitKnowledge;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hermit.HermitRetellings;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hermit.HermitStars;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.duke_of_entropy.DukeOfEntropy;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.duke_of_entropy.DukeOfEntropyBribes;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.duke_of_entropy.DukeOfEntropyFallen;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.duke_of_entropy.DukeOfEntropySovereign;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.wheel_of_fortune.WheelOfFortunePathway;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.wheel_of_fortune.WheelOfFortunePathwayPowers;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.condenser.Condenser;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.wanderer.Wanderer;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.error.ErrorPathway;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.error.ErrorPathwayPowers;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.error.ErrorPathwayAuthority;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * Every ability of every Pathway as a list, for code that has to pick one or cast one it does not know by name
 * (Error steals them). The ability keys themselves do not use this list: they still call the methods
 * directly from network/SKeyPressAbility...Used.
 *
 *   for (PathwayAbilities.Ability ability : PathwayAbilities.of("Wanderer")) { ... }
 *   ability.cast().run(player, level, sl);        // casts it for this player, whatever their Pathway is
 *
 * cast() skips the "is this your Pathway" check and nothing else: the ability still needs its Sequence and
 * its spirituality. To cast it without those, wrap it: Beyonder.castUnbound(player, () -> ability.cast().run(...)).
 * Whether the normal or the sneak form comes out depends on whether the player is sneaking, as always.
 *
 * A new ability gets a line here (and one in docs/SEQUENCES.md). The numbers must be the ones in its method.
 */
public final class PathwayAbilities {

    @FunctionalInterface
    public interface Cast {
        void run(Player player, Level level, ServerLevel sl);
    }

    /**
     * pathway:   the exact Pathway name.
     * key:       1..7 = the ability keys G H J K L N M.
     * name:      what players are told it is called.
     * sequence:  the weakest Sequence that can use it.
     * sneakForm: true if it does something else when cast while sneaking.
     * stealable: false if it only works for its own Pathway (it needs that Pathway's stars, opens its menu, needs its key to end) or does nothing yet.
     */
    public record Ability(String pathway, int key, String name, int sequence, boolean sneakForm, boolean stealable,
                          Cast cast, Rule normalCharge, Rule sneakCharge) {
        public Ability(String pathway, int key, String name, int sequence, boolean sneakForm, boolean stealable,
                       Cast cast, int normalTicks, int sneakTicks) {
            this(pathway, key, name, sequence, sneakForm, stealable, cast, Rule.onRelease(normalTicks), Rule.onRelease(sneakTicks));
        }

        public Ability(String pathway, int key, String name, int sequence, boolean sneakForm, boolean stealable, Cast cast) {
            this(pathway, key, name, sequence, sneakForm, stealable, cast, Rule.INSTANT, Rule.INSTANT);
        }

        public int normalChargeTicks() { return normalCharge.maxTicks(); }
        public int sneakChargeTicks() { return sneakCharge.maxTicks(); }
        public int chargeTicks(boolean sneaking) { return chargeRule(sneaking).maxTicks(); }

        public Rule chargeRule(boolean sneaking) {
            return sneaking && sneakForm ? sneakCharge : normalCharge;
        }
    }

    private static final boolean SNEAK = true, NO_SNEAK = false;
    private static final boolean STEALABLE = true, OWN_PATHWAY_ONLY = false;

    public static final List<Ability> ALL = List.of(
            new Ability("Abyss", 1, "Criminal's Kit", 9, SNEAK, STEALABLE, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.abyss.Abyss.key(p,level,sl,1,true)),
            new Ability("Abyss", 2, "Demonic Attribute", 8, SNEAK, STEALABLE, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.abyss.Abyss.key(p,level,sl,2,true)),
            new Ability("Abyss", 3, "Serial Killer", 7, SNEAK, STEALABLE, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.abyss.Abyss.key(p,level,sl,3,true)),
            new Ability("Abyss", 4, "Devil Arts", 6, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.abyss.Abyss.key(p,level,sl,4,false)),
            new Ability("Abyss", 5, "Desire and Malice", 5, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.abyss.Abyss.key(p,level,sl,5,false)),
            new Ability("Abyss", 6, "Foul Tongue", 6, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.abyss.Abyss.key(p,level,sl,6,false)),
            new Ability("Abyss", 7, "Blood and Filth", 4, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.abyss.Abyss.key(p,level,sl,7,false)),
            new Ability("Mother", 1, "Sow", 9, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.mother.Mother.key(p,level,sl,1,false)),
            new Ability("Mother", 2, "Treatment", 8, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.mother.Mother.key(p,level,sl,2,false)),
            new Ability("Mother", 3, "Harvest", 7, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.mother.Mother.key(p,level,sl,3,false)),
            new Ability("Mother", 4, "Biology", 6, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.mother.Mother.key(p,level,sl,4,false)),
            new Ability("Mother", 5, "Earth", 5, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.mother.Mother.key(p,level,sl,5,false)),
            new Ability("Mother", 6, "Alchemy", 4, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.mother.Mother.key(p,level,sl,6,false)),
            new Ability("Mother", 7, "Return", 3, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.mother.Mother.key(p,level,sl,7,false)),
            new Ability("Visionary", 1, "Observation", 9, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.visionary.Visionary.key(p,level,sl,1,false)),
            new Ability("Visionary", 2, "Emotions", 8, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.visionary.Visionary.key(p,level,sl,2,false)),
            new Ability("Visionary", 3, "Therapy", 7, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.visionary.Visionary.key(p,level,sl,3,false)),
            new Ability("Visionary", 4, "Hypnosis", 6, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.visionary.Visionary.key(p,level,sl,4,false)),
            new Ability("Visionary", 5, "Dreams", 5, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.visionary.Visionary.key(p,level,sl,5,false)),
            new Ability("Visionary", 6, "Mind", 4, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.visionary.Visionary.key(p,level,sl,6,false)),
            new Ability("Visionary", 7, "Authorship", 1, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.visionary.Visionary.key(p,level,sl,7,false)),
            new Ability("Sun", 1, "Hymn", 9, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.sun.Sun.key(p,level,sl,1,true)),
            new Ability("Sun", 2, "Light", 8, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.sun.Sun.key(p,level,sl,2,true)),
            new Ability("Sun", 3, "Theurgy", 7, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.sun.Sun.key(p,level,sl,3,true)),
            new Ability("Sun", 4, "Notarization", 6, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.sun.Sun.key(p,level,sl,4,true)),
            new Ability("Sun", 5, "Radiance", 4, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.sun.Sun.key(p,level,sl,5,true)),
            new Ability("Sun", 6, "Justice", 3, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.sun.Sun.key(p,level,sl,6,true)),
            new Ability("Sun", 7, "Sun", 2, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.sun.Sun.key(p,level,sl,7,true)),

            new Ability("Tyrant", 7, "Storm", 4, SNEAK, OWN_PATHWAY_ONLY,
                    (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tyrant.Tyrant.key(p,level,sl,7,true)),
            new Ability("Tyrant", 1, "Sailor's Kit", 9, SNEAK, STEALABLE,
                    (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tyrant.Tyrant.key(p,level,sl,1,true)),
            new Ability("Tyrant", 2, "Rage", 8, SNEAK, OWN_PATHWAY_ONLY,
                    (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tyrant.Tyrant.key(p,level,sl,2,true)),
            new Ability("Tyrant", 3, "Tides", 7, SNEAK, OWN_PATHWAY_ONLY,
                    (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tyrant.Tyrant.key(p,level,sl,3,true)),
            new Ability("Tyrant", 4, "Sky", 6, SNEAK, OWN_PATHWAY_ONLY,
                    (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tyrant.Tyrant.key(p,level,sl,4,true)),
            new Ability("Tyrant", 5, "Thunder", 5, SNEAK, OWN_PATHWAY_ONLY,
                    (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tyrant.Tyrant.key(p,level,sl,5,true)),
            new Ability("Tyrant", 6, "Voice", 5, SNEAK, OWN_PATHWAY_ONLY,
                    (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tyrant.Tyrant.key(p,level,sl,6,true)),
            new Ability("White Tower", 6, "Fate and Cognizing", 4, SNEAK, OWN_PATHWAY_ONLY,
                    (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.white_tower.WhiteTower.key(p,level,sl,6,true)),
            new Ability("White Tower", 7, "Omniscience", 2, SNEAK, OWN_PATHWAY_ONLY,
                    (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.white_tower.WhiteTower.key(p,level,sl,7,true)),
            new Ability("White Tower", 1, "Reading", 9, SNEAK, STEALABLE,
                    (p, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.white_tower.WhiteTower.key(p, level, sl, 1, true)),
            new Ability("White Tower", 2, "Deduction", 8, SNEAK, STEALABLE,
                    (p, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.white_tower.WhiteTower.key(p, level, sl, 2, true)),
            new Ability("White Tower", 3, "Reconstruction", 7, SNEAK, STEALABLE,
                    (p, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.white_tower.WhiteTower.key(p, level, sl, 3, true)),
            new Ability("White Tower", 4, "Replication", 6, SNEAK, OWN_PATHWAY_ONLY,
                    (p, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.white_tower.WhiteTower.key(p, level, sl, 4, true)),
            new Ability("White Tower", 5, "Mystic Arts", 6, SNEAK, OWN_PATHWAY_ONLY,
                    (p, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.white_tower.WhiteTower.key(p, level, sl, 5, true)),
            new Ability("Wheel Of Fortune", 1, "Premonition", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> WheelOfFortunePathway.premonition(player, level, sl, true)),
            new Ability("Wheel Of Fortune", 2, "Calculation", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> WheelOfFortunePathwayPowers.calculation(player, level, sl, true)),
            new Ability("Wheel Of Fortune", 3, "Luck", 7, SNEAK, OWN_PATHWAY_ONLY,
                    (player, level, sl) -> WheelOfFortunePathwayPowers.luck(player, level, sl, true)),
            new Ability("Wheel Of Fortune", 4, "Calamity", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> WheelOfFortunePathwayPowers.calamity(player, level, sl, true)),
            new Ability("Wheel Of Fortune", 5, "Misfortune", 5, SNEAK, OWN_PATHWAY_ONLY,
                    (player, level, sl) -> WheelOfFortunePathwayPowers.misfortuneWheel(player, level, sl, true)),
            new Ability("Wheel Of Fortune", 6, "Chaos and Prophecy", 3, SNEAK, OWN_PATHWAY_ONLY,
                    (player, level, sl) -> WheelOfFortunePathwayPowers.chaosWheel(player, level, sl, true)),
            new Ability("Wheel Of Fortune", 7, "Cycle", 1, SNEAK, OWN_PATHWAY_ONLY,
                    (player, level, sl) -> WheelOfFortunePathwayPowers.cycleWheel(player, level, sl, true)),
            // ---- Wanderer ----
            new Ability("Wanderer", 1, "Star Burst", 9, SNEAK, OWN_PATHWAY_ONLY,      // spends the Pathway's stars
                    (player, level, sl) -> Wanderer.wandererStarBurst(player, level, sl, true)),
            new Ability("Wanderer", 2, "Dash", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> Wanderer.wandererDash(player, level, sl, true)),
            new Ability("Wanderer", 3, "Buff", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> Wanderer.wandererBuff(player, level, sl, true)),
            new Ability("Wanderer", 4, "Seal", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> Wanderer.wandererSeal(player, level, sl, true)),
            new Ability("Wanderer", 5, "Transport", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> Wanderer.wandererTransport(player, level, sl, true)),
            new Ability("Wanderer", 6, "Orbital", 5, SNEAK, OWN_PATHWAY_ONLY,         // throws the Pathway's stars
                    (player, level, sl) -> Wanderer.wandererOrbital(player, level, sl, true)),
            new Ability("Wanderer", 7, "Cosmic Plague", 3, SNEAK, STEALABLE,
                    (player, level, sl) -> Wanderer.wandererCosmicPlague(player, level, sl, true)),

            // ---- Fool ----
            new Ability("Miracle Invoker", 1, "Paper Dagger", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> MiracleInvoker.miracleInvokerPaperDagger(player, level, sl, true)),
            new Ability("Miracle Invoker", 2, "Flaming Jump", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> MiracleInvoker.miracleInvokerFlamingJump(player, level, sl, true)),
            new Ability("Miracle Invoker", 3, "Damage Transfer", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> MiracleInvoker.miracleInvokerDamageTransfer(player, level, sl, true)),
            new Ability("Miracle Invoker", 4, "Air Cannon", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> MiracleInvoker.miracleInvokerAirCannon(player, level, sl, true)),
            new Ability("Miracle Invoker", 5, "Spirit Body Threads", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> MiracleInvoker.miracleInvokerCountdown(player, level, sl, true)),
            new Ability("Miracle Invoker", 6, "Historical Void", 4, SNEAK, STEALABLE,
                    (player, level, sl) -> MiracleInvoker.miracleInvokerHistoricalVoid(player, level, sl, true)),
            new Ability("Miracle Invoker", 7, "Grafting", 3, SNEAK, STEALABLE,
                    (player, level, sl) -> MiracleInvoker.miracleInvokerGrafting(player, level, sl, true)),

            // ---- Planeswalker, the first Door Pathway (docs/pathways/PLANESWALKER.md) ----
            new Ability("Planeswalker", 1, "Door Opening", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> Planeswalker.planeswalkerDoorOpening(player, level, sl, true)),
            new Ability("Planeswalker", 2, "Tricks", 8, SNEAK, STEALABLE,                       // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> PlaneswalkerTricks.planeswalkerTricks(player, level, sl, true)),
            new Ability("Planeswalker", 3, "Star Divination", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> Planeswalker.planeswalkerAstrology(player, level, sl, true)),
            new Ability("Planeswalker", 4, "Record", 6, SNEAK, OWN_PATHWAY_ONLY,                 // the pages are the Scribe's own
                    (player, level, sl) -> Planeswalker.planeswalkerRecord(player, level, sl, true)),
            new Ability("Planeswalker", 5, "Travel", 5, SNEAK, OWN_PATHWAY_ONLY,                // Wandering needs its own Pathway's tick and key
                    (player, level, sl) -> PlaneswalkerTravel.planeswalkerTravel(player, level, sl, true)),
            new Ability("Planeswalker", 6, "Secrets and Space", 4, SNEAK, STEALABLE,             // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> Planeswalker.planeswalkerSecrets(player, level, sl, true)),
            new Ability("Planeswalker", 7, "Replication", 2, SNEAK, OWN_PATHWAY_ONLY,
                    (player, level, sl) -> PlaneswalkerReplication.use(player)),

            // ---- Justiciar (docs/pathways/JUSTICIAR.md) ----
            new Ability("Justiciar", 1, "Halt", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> JusticiarPathway.justiciarPathwayAuthority(player, level, sl, true)),
            new Ability("Justiciar", 2, "Jurisdiction", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> JusticiarPathway.justiciarPathwayJurisdiction(player, level, sl, true)),
            new Ability("Justiciar", 3, "Interrogation", 7, SNEAK, STEALABLE,               // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> JusticiarPathwayInterrogation.justiciarPathwayInterrogation(player, level, sl, true)),
            new Ability("Justiciar", 4, "Verdict", 6, SNEAK, STEALABLE,                     // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> JusticiarPathwayVerdicts.justiciarPathwayVerdict(player, level, sl, true)),
            new Ability("Justiciar", 5, "Decree", 6, SNEAK, STEALABLE,                      // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> JusticiarPathwayDecrees.justiciarPathwayDecree(player, level, sl, true)),
            new Ability("Justiciar", 6, "Punishment", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> JusticiarPathway.justiciarPathwayJudgment(player, level, sl, true)),
            new Ability("Justiciar", 7, "Order", 2, SNEAK, OWN_PATHWAY_ONLY,                // a power too great to steal
                    (player, level, sl) -> JusticiarPathwayOrder.justiciarPathwayOrder(player, level, sl, true)),

            // ---- Frenzied Mage ----
            new Ability("Frenzied Mage", 1, "Spear", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> FrenziedMage.frenziedMageSpear(player, level, sl, true)),
            new Ability("Frenzied Mage", 2, "Flame", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> FrenziedMage.frenziedMageFlame(player, level, sl, true)),
            new Ability("Frenzied Mage", 3, "Frost", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> FrenziedMage.frenziedMageFrost(player, level, sl, true)),
            new Ability("Frenzied Mage", 4, "Hammer", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> FrenziedMage.frenziedMageHammer(player, level, sl, true)),
            new Ability("Frenzied Mage", 5, "Meteor", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> FrenziedMage.frenziedMageMeteor(player, level, sl, true)),
            new Ability("Frenzied Mage", 6, "Entropy", 4, SNEAK, STEALABLE,
                    (player, level, sl) -> FrenziedMage.frenziedMageEntropy(player, level, sl, true)),
            new Ability("Frenzied Mage", 7, "Abolition", 3, SNEAK, STEALABLE,
                    (player, level, sl) -> FrenziedMage.frenziedMageAbolition(player, level, sl, true)),

            // ---- Ferry Man (the old Death pathway, moved from the Death Pathway) ----
            new Ability("Ferry Man", 1, "Root", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> Ferry_Man.deathPathwayRoot(player, sl, true)),
            new Ability("Ferry Man", 2, "Door", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> Ferry_Man.deathPathwayDoor(player, sl, true)),
            new Ability("Ferry Man", 3, "Serpent", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> Ferry_Man.deathPathwaySerpent(player, level, sl, true)),
            new Ability("Ferry Man", 4, "Spear Skull", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> Ferry_Man.deathPathwaySpearSkull(player, level, sl, true)),
            new Ability("Ferry Man", 5, "Spikes", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> Ferry_Man.deathPathwaySpikes(player, level, sl, true)),
            new Ability("Ferry Man", 6, "Wings", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> Ferry_Man.deathPathwayWings(player, level, sl, true)),
            new Ability("Ferry Man", 7, "Wraiths", 4, SNEAK, STEALABLE,
                    (player, level, sl) -> Ferry_Man.deathPathwayWraiths(player, level, sl, true)),

            // ---- Error ----
            new Ability("Error", 1, "Marauder Theft", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> ErrorPathway.errorPathwayAbility1(player, level, sl, true)),
            new Ability("Error", 2, "Power Theft", 6, SNEAK, OWN_PATHWAY_ONLY,           // the theft itself is not stolen
                    (player, level, sl) -> ErrorPathway.errorPathwayAbility2(player, level, sl, true)),
            new Ability("Error", 3, "Parasite", 4, SNEAK, OWN_PATHWAY_ONLY,     // the same key is the way back out, and only this Pathway has it
                    (player, level, sl) -> ErrorPathway.errorPathwayAbility3(player, level, sl, true)),
            new Ability("Error", 4, "Observation and Decryption", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> ErrorPathwayPowers.insight(player, level, sl, true)),
            new Ability("Error", 5, "Thought and Deceit", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> ErrorPathwayPowers.deceit(player, level, sl, true)),
            new Ability("Error", 6, "Parasite and Destiny", 4, SNEAK, OWN_PATHWAY_ONLY,
                    (player, level, sl) -> ErrorPathwayPowers.destiny(player, level, sl, true)),
            new Ability("Error", 7, "Time and Error", 2, SNEAK, OWN_PATHWAY_ONLY,
                    (player, level, sl) -> ErrorPathwayAuthority.authority(player, level, sl, true)),

            // ---- Red Priest: all seven keys are wheels (RedPriestPathwayWheels); stolen, a wheel casts its last (or a random) entry ----
            new Ability("Red Priest", 1, "Hunt", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> RedPriestPathway.redPriestPathwayHuntersTrap(player, level, sl, true)),
            new Ability("Red Priest", 2, "Pyromancy", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> RedPriestPathway.redPriestPathwayProvocation(player, level, sl, true)),
            new Ability("Red Priest", 3, "Conspiracy", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> RedPriestPathway.redPriestPathwayFireRavens(player, level, sl, true)),
            new Ability("Red Priest", 4, "Iron and Blood", 4, SNEAK, STEALABLE,
                    (player, level, sl) -> RedPriestPathway.redPriestPathwayFlameTransformation(player, level, sl, true)),
            new Ability("Red Priest", 5, "War", 3, SNEAK, STEALABLE,
                    (player, level, sl) -> RedPriestPathway.redPriestPathwayCull(player, level, sl, true)),
            new Ability("Red Priest", 6, "Weather", 2, SNEAK, STEALABLE,
                    (player, level, sl) -> RedPriestPathway.redPriestPathwayGalvanization(player, level, sl, true)),
            new Ability("Red Priest", 7, "Conquest", 1, SNEAK, STEALABLE,
                    (player, level, sl) -> RedPriestPathway.redPriestPathwayFogOfWar(player, level, sl, true)),

            // ---- Demoness ----
            new Ability("Demoness", 1, "Fatal Step", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> Demoness.demonessFatalStep(player, level, sl, true)),
            new Ability("Demoness", 2, "Black Flame", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> Demoness.demonessBlackFlame(player, level, sl, true)),
            new Ability("Demoness", 3, "Mirror World", 7, SNEAK, OWN_PATHWAY_ONLY,      // the same key is the way back out
                    (player, level, sl) -> Demoness.demonessMirrorWorld(player, level, sl, true)),
            new Ability("Demoness", 4, "Silk Weaver", 6, SNEAK, STEALABLE,            // stolen: no wheel, its last (or a random) silk
                    (player, level, sl) -> Demoness.demonessSilkWeaver(player, level, sl, true)),
            new Ability("Demoness", 5, "Plague", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> Demoness.demonessPlague(player, level, sl, true)),
            new Ability("Demoness", 6, "Unaging", 4, SNEAK, STEALABLE,
                    (player, level, sl) -> Demoness.demonessUnaging(player, level, sl, true)),
            new Ability("Demoness", 7, "Catastrophe", 3, SNEAK, STEALABLE,            // stolen: no wheel, its last (or a random) disaster
                    (player, level, sl) -> Demoness.demonessCatastrophe(player, level, sl, true)),

            // ---- Profane Presbyter ----
            new Ability("Profane Presbyter", 1, "Divination", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> ProfanePresbyter.hangedManDivination(player, level, sl, true)),
            new Ability("Profane Presbyter", 2, "Whispers", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> ProfanePresbyter.hangedManWhispers(player, level, sl, true)),
            new Ability("Profane Presbyter", 3, "Shadow Binding", 7, SNEAK, OWN_PATHWAY_ONLY,  // the same key is the way back out of the shadow
                    (player, level, sl) -> ProfanePresbyter.hangedManShadowBinding(player, level, sl, true)),
            new Ability("Profane Presbyter", 4, "Flesh Bomb", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> ProfanePresbyter.hangedManFleshBomb(player, level, sl, true), ProfanePresbyter.BOMB_CHARGE, Rule.INSTANT),
            new Ability("Profane Presbyter", 5, "Grazing", 5, SNEAK, OWN_PATHWAY_ONLY,         // its slots and wheel are the Hanged Man's own
                    (player, level, sl) -> ProfanePresbyter.hangedManGrazing(player, level, sl, true)),
            new Ability("Profane Presbyter", 6, "Cull of Spiritual Flesh", 4, SNEAK, STEALABLE,
                    (player, level, sl) -> ProfanePresbyter.hangedManCull(player, level, sl, true)),
            new Ability("Profane Presbyter", 7, "Degeneration", 3, SNEAK, STEALABLE,
                    (player, level, sl) -> ProfanePresbyter.hangedManDegeneration(player, level, sl, true)),

            // ---- Moon ----
            new Ability("Moon", 1, "Medicine Concoction", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> Moon.moonMedicine(player, level, sl, true)),
            new Ability("Moon", 2, "Taming", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> Moon.moonTaming(player, level, sl, true)),
            new Ability("Moon", 3, "Wings of Darkness", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> Moon.moonWings(player, level, sl, true)),
            new Ability("Moon", 4, "Potions", 6, SNEAK, STEALABLE,                 // stolen: no wheel, its last (or a random) potion
                    (player, level, sl) -> Moon.moonPotions(player, level, sl, true)),
            new Ability("Moon", 5, "Lunar Battlefield", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> Moon.moonLunarBattlefield(player, level, sl, true)),
            new Ability("Moon", 6, "Gaze of Darkness", 4, SNEAK, STEALABLE,
                    (player, level, sl) -> Moon.moonGaze(player, level, sl, true)),
            new Ability("Moon", 7, "Moon", 3, SNEAK, STEALABLE,                   // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> Moon.moonMoonWheel(player, level, sl, true)),

            // ---- Servant Of Concealment, the first Darkness Pathway (docs/pathways/SERVANT_OF_CONCEALMENT.md) ----
            new Ability("Servant Of Concealment", 1, "Night Sight", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> ServantOfConcealment.servantOfConcealmentNightSight(player, level, sl, true)),
            new Ability("Servant Of Concealment", 2, "Midnight Poem", 8, SNEAK, STEALABLE,       // stolen: no wheel, its last (or a random) poem
                    (player, level, sl) -> ServantOfConcealmentPoems.servantOfConcealmentMidnightPoem(player, level, sl, true)),
            new Ability("Servant Of Concealment", 3, "Nightmare", 7, SNEAK, OWN_PATHWAY_ONLY,     // the Nightmare's own flesh and soul
                    (player, level, sl) -> ServantOfConcealment.servantOfConcealmentNightmare(player, level, sl, true)),
            new Ability("Servant Of Concealment", 4, "Requiem", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> ServantOfConcealment.servantOfConcealmentRequiem(player, level, sl, true)),
            new Ability("Servant Of Concealment", 5, "Spirit Commanding", 5, SNEAK, OWN_PATHWAY_ONLY,   // the spirits live in its teeth
                    (player, level, sl) -> ServantOfConcealmentSpirits.servantOfConcealmentSpiritCommanding(player, level, sl, true)),
            new Ability("Servant Of Concealment", 6, "Nightwatcher", 4, SNEAK, STEALABLE,         // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> ServantOfConcealmentNightwatcher.servantOfConcealmentNightwatcher(player, level, sl, true)),
            new Ability("Servant Of Concealment", 7, "Darkness and Concealment", 3, SNEAK, STEALABLE,   // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> ServantOfConcealmentDarkness.servantOfConcealmentDarkness(player, level, sl, true)),

            // ---- Left Hand Of Decay ----
            new Ability("Left Hand Of Decay", 1, "Ulcerous Burst", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.left_hand_of_decay.LeftHandOfDecay.key(player, level, sl, 1, true)),
            new Ability("Left Hand Of Decay", 2, "Red Tape", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.left_hand_of_decay.LeftHandOfDecay.key(player, level, sl, 2, true)),
            new Ability("Left Hand Of Decay", 3, "Corruption", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.left_hand_of_decay.LeftHandOfDecay.key(player, level, sl, 3, true)),
            new Ability("Left Hand Of Decay", 4, "Disease", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.left_hand_of_decay.LeftHandOfDecay.key(player, level, sl, 4, true)),
            new Ability("Left Hand Of Decay", 5, "Division", 5, SNEAK, OWN_PATHWAY_ONLY,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.left_hand_of_decay.LeftHandOfDecay.key(player, level, sl, 5, true)),
            new Ability("Left Hand Of Decay", 6, "Doom", 4, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.left_hand_of_decay.LeftHandOfDecay.key(player, level, sl, 6, true)),
            new Ability("Left Hand Of Decay", 7, "Time and Entropy", 2, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.left_hand_of_decay.LeftHandOfDecay.key(player, level, sl, 7, true)),

            // ---- Twilight Giant (docs/pathways/TWILIGHT_GIANT.md) ----
            new Ability("Twilight Giant", 1, "Warrior's Charge", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> TwilightGiant.twilightGiantWarriorsCharge(player, level, sl, true)),
            new Ability("Twilight Giant", 2, "Gladiator's Flurry", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> TwilightGiant.twilightGiantGladiatorsFlurry(player, level, sl, true)),
            new Ability("Twilight Giant", 3, "Grandmaster's Edge", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> TwilightGiant.twilightGiantGrandmastersEdge(player, level, sl, true)),
            new Ability("Twilight Giant", 4, "Dawn", 6, SNEAK, STEALABLE,                       // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> TwilightGiantDawn.twilightGiantDawn(player, level, sl, true)),
            new Ability("Twilight Giant", 5, "Protection", 5, SNEAK, OWN_PATHWAY_ONLY,          // the Guardian's own sword and body
                    (player, level, sl) -> TwilightGiant.twilightGiantProtection(player, level, sl, true)),
            new Ability("Twilight Giant", 6, "Demon Hunting", 4, SNEAK, STEALABLE,              // stolen: no wheel; Giant Form refuses a thief
                    (player, level, sl) -> TwilightGiantDemonHunting.twilightGiantDemonHunting(player, level, sl, true)),
            new Ability("Twilight Giant", 7, "Silver and Twilight", 3, SNEAK, STEALABLE,        // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> TwilightGiantTwilight.twilightGiantTwilight(player, level, sl, true)),

            // ---- Chained (docs/pathways/CHAINED.md) ----
            new Ability("Chained", 1, "Blood Chain", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> Chained.chainedBloodChain(player, level, sl, true)),
            new Ability("Chained", 2, "Moonstruck", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> Chained.chainedMoonstruck(player, level, sl, true)),
            new Ability("Chained", 3, "Rending Pounce", 7, SNEAK, STEALABLE,              // Werewolf Form refuses a thief
                    (player, level, sl) -> Chained.chainedRendingPounce(player, level, sl, true)),
            new Ability("Chained", 4, "Zombie", 6, SNEAK, STEALABLE,                      // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> ChainedZombie.chainedZombie(player, level, sl, true)),
            new Ability("Chained", 5, "Wraith", 5, SNEAK, OWN_PATHWAY_ONLY,               // Possession needs this key to step out
                    (player, level, sl) -> ChainedWraith.chainedWraith(player, level, sl, true)),
            new Ability("Chained", 6, "Chains", 4, SNEAK, STEALABLE,                      // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> ChainedChains.chainedChains(player, level, sl, true)),
            new Ability("Chained", 7, "Curses", 3, SNEAK, STEALABLE,                      // stolen: no wheel; Abomination Form refuses a thief
                    (player, level, sl) -> ChainedCurses.chainedCurses(player, level, sl, true)),

            // ---- Duke Of Entropy (docs/pathways/DUKE_OF_ENTROPY.md). Its wheels open on sneak; a plain press recasts.
            new Ability("Duke Of Entropy", 1, "Verdict", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> DukeOfEntropy.dukeOfEntropyVerdict(player, level, sl, true)),
            new Ability("Duke Of Entropy", 2, "Brute Force", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> DukeOfEntropy.dukeOfEntropyBruteForce(player, level, sl, true)),
            new Ability("Duke Of Entropy", 3, "Bribe", 7, SNEAK, STEALABLE,                // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> DukeOfEntropyBribes.dukeOfEntropyBribe(player, level, sl, true)),
            new Ability("Duke Of Entropy", 4, "Distort", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> DukeOfEntropy.dukeOfEntropyDistort(player, level, sl, true)),
            new Ability("Duke Of Entropy", 5, "Disorder", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> DukeOfEntropy.dukeOfEntropyDisorder(player, level, sl, true)),
            new Ability("Duke Of Entropy", 6, "The Fallen", 8, SNEAK, OWN_PATHWAY_ONLY,    // the mausoleums are the Duke Of Entropy's own
                    (player, level, sl) -> DukeOfEntropyFallen.dukeOfEntropyFallen(player, level, sl, true)),
            new Ability("Duke Of Entropy", 7, "Sovereign", 6, SNEAK, STEALABLE,            // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> DukeOfEntropySovereign.dukeOfEntropySovereign(player, level, sl, true)),

            // ---- Hermit (docs/pathways/HERMIT.md) ----
            new Ability("Hermit", 1, "Mystery Prying", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> Hermit.hermitMysteryPrying(player, level, sl, true)),
            new Ability("Hermit", 2, "Weak-Point Strike", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> Hermit.hermitWeakPointStrike(player, level, sl, true)),
            new Ability("Hermit", 3, "Hex", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> Hermit.hermitSpells(player, level, sl, true)),
            new Ability("Hermit", 4, "Read Scroll", 6, SNEAK, OWN_PATHWAY_ONLY,     // reads the Professor's own pouch
                    (player, level, sl) -> Hermit.hermitScrolls(player, level, sl, true)),
            new Ability("Hermit", 5, "Stars", 5, SNEAK, STEALABLE,                  // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> HermitStars.hermitStars(player, level, sl, true)),
            new Ability("Hermit", 6, "Retellings and Prophecy", 4, SNEAK, STEALABLE,  // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> HermitRetellings.hermitRetellings(player, level, sl, true)),
            new Ability("Hermit", 7, "Knowledge", 2, SNEAK, STEALABLE,                // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> HermitKnowledge.hermitKnowledge(player, level, sl, true)),

            // ---- Paragon (docs/pathways/PARAGON.md) ----
            new Ability("Paragon", 1, "Compound Flask", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> Paragon.paragonCompoundFlask(player, level, sl, true)),
            new Ability("Paragon", 2, "Survey", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> Paragon.paragonSurvey(player, level, sl, true)),
            new Ability("Paragon", 3, "Appraise", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> Paragon.paragonAppraise(player, level, sl, true)),
            new Ability("Paragon", 4, "Workshop", 6, SNEAK, STEALABLE,                     // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> ParagonWorkshop.paragonWorkshop(player, level, sl, true)),
            new Ability("Paragon", 5, "Astronomy", 5, SNEAK, STEALABLE,                    // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> ParagonAstronomy.paragonAstronomy(player, level, sl, true)),
            new Ability("Paragon", 6, "Alchemy and Arcana", 4, SNEAK, STEALABLE,           // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> ParagonAlchemy.paragonAlchemy(player, level, sl, true)),
            new Ability("Paragon", 7, "Civilization", 2, SNEAK, STEALABLE,                 // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> ParagonCivilization.paragonCivilization(player, level, sl, true)),
            // ---- Condenser (docs/pathways/condenser/CONDENSER.md) ----
            new Ability("Condenser", 1, "Star Chart", 9, SNEAK, STEALABLE,                       // sneak: Fate Glimpse (8)
                    (player, level, sl) -> Condenser.condenserAstronomy(player, level, sl, true)),
            new Ability("Condenser", 2, "Star Sacrifice", 7, SNEAK, STEALABLE,                   // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> Condenser.condenserStarSacrifice(player, level, sl, true)),
            new Ability("Condenser", 3, "Void Passage", 6, SNEAK, STEALABLE,                     // sneak: Piercing Ray
                    (player, level, sl) -> Condenser.condenserNavigator(player, level, sl, true)),
            new Ability("Condenser", 4, "Tidal Surge", 5, SNEAK, STEALABLE,                      // sneak: Scaled Form
                    (player, level, sl) -> Condenser.condenserTidalScholar(player, level, sl, true)),
            new Ability("Condenser", 5, "Heavybringing", 4, SNEAK, STEALABLE,                    // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> Condenser.condenserHeavybringer(player, level, sl, true)),
            new Ability("Condenser", 6, "Star Grazing", 3, SNEAK, STEALABLE,                     // sneak: Fission Pulse
                    (player, level, sl) -> Condenser.condenserStarShepherd(player, level, sl, true)),
            new Ability("Condenser", 7, "Cosmos", 2, SNEAK, STEALABLE,                           // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> Condenser.condenserCosmos(player, level, sl, true)),
            // ---- Sublunary Eye (docs/pathways/sublunary_eye/SUBLUNARY_EYE.md): stolen, a wheel casts its last (or a random) entry ----
            new Ability("Sublunary Eye", 1, "Territory", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.sublunary_eye.SublunaryEye.sublunaryEyeTerritory(player, level, sl, true)),
            new Ability("Sublunary Eye", 2, "Sight", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.sublunary_eye.SublunaryEye.sublunaryEyeSight(player, level, sl, true)),
            new Ability("Sublunary Eye", 3, "Canvas", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.sublunary_eye.SublunaryEye.sublunaryEyeCanvas(player, level, sl, true)),
            new Ability("Sublunary Eye", 4, "Fiction", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.sublunary_eye.SublunaryEye.sublunaryEyeFiction(player, level, sl, true)),
            new Ability("Sublunary Eye", 5, "Dimension", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.sublunary_eye.SublunaryEye.sublunaryEyeDimension(player, level, sl, true)),
            new Ability("Sublunary Eye", 6, "Strings", 3, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.sublunary_eye.SublunaryEye.sublunaryEyeStrings(player, level, sl, true)),
            new Ability("Sublunary Eye", 7, "Sublunary", 1, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.sublunary_eye.SublunaryEye.sublunaryEyeSublunary(player, level, sl, true)),
            // ---- Death (docs/pathways/death/DEATH.md): all seven keys; stolen, a wheel casts its last (or a random) entry ----
            new Ability("Death", 1, "Sight", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.death.DeathPathway.deathPathwaySight(player, level, sl, true)),
            new Ability("Death", 2, "Spirit Channeling", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.death.DeathPathway.deathPathwaySpirits(player, level, sl, true)),
            new Ability("Death", 3, "The Dead", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.death.DeathPathway.deathPathwayDead(player, level, sl, true)),
            new Ability("Death", 4, "Underworld", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.death.DeathPathway.deathPathwayUnderworld(player, level, sl, true)),
            new Ability("Death", 5, "Body of the Dead", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.death.DeathPathway.deathPathwayBody(player, level, sl, true)),
            new Ability("Death", 6, "Death", 3, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.death.DeathPathway.deathPathwayDeath(player, level, sl, true)),
            new Ability("Death", 7, "Pale Emperor", 1, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.death.DeathPathway.deathPathwaySovereign(player, level, sl, true)),
            // ---- Hanged Man (docs/pathways/hanged_man/HANGED_MAN.md): every key a wheel; stolen, a wheel casts its last (or a random) entry ----
            new Ability("Hanged Man", 1, "Profane Language", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hanged_man.HangedManPathway.hangedManPathwayLanguage(player, level, sl, true)),
            new Ability("Hanged Man", 2, "Shadow", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hanged_man.HangedManPathway.hangedManPathwayShadow(player, level, sl, true)),
            new Ability("Hanged Man", 3, "Degeneration", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hanged_man.HangedManPathway.hangedManPathwayDegeneration(player, level, sl, true)),
            new Ability("Hanged Man", 4, "Sin and Sacrifice", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hanged_man.HangedManPathway.hangedManPathwaySin(player, level, sl, true)),
            new Ability("Hanged Man", 5, "Depraved Dependents", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hanged_man.HangedManPathway.hangedManPathwayDependents(player, level, sl, true)),
            new Ability("Hanged Man", 6, "Ocean of Darkness", 4, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hanged_man.HangedManPathway.hangedManPathwayOcean(player, level, sl, true)),
            new Ability("Hanged Man", 7, "Fallen Angel", 3, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hanged_man.HangedManPathway.hangedManPathwayFallen(player, level, sl, true)),
            // ---- Chaos Mist (docs/pathways/chaos_mist/CHAOS_MIST.md): every key a wheel; stolen, a wheel casts its last (or a random) entry ----
            new Ability("Chaos Mist", 1, "Brokering", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathway.chaosMistPathwayBrokering(player, level, sl, true)),
            new Ability("Chaos Mist", 2, "Shadows", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathway.chaosMistPathwayShadows(player, level, sl, true)),
            new Ability("Chaos Mist", 3, "Prosecution", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathway.chaosMistPathwayProsecution(player, level, sl, true)),
            new Ability("Chaos Mist", 4, "Ambition", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathway.chaosMistPathwayAmbition(player, level, sl, true)),
            new Ability("Chaos Mist", 5, "Under the Table", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathway.chaosMistPathwayUnderTheTable(player, level, sl, true)),
            new Ability("Chaos Mist", 6, "Overseer and Vortex", 4, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathway.chaosMistPathwayOversight(player, level, sl, true)),
            new Ability("Chaos Mist", 7, "Truth and Chaos", 2, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathway.chaosMistPathwayChaos(player, level, sl, true)),

            // Eternal Edict (docs/pathways/eternal_edict/ETERNAL_EDICT.md)
            new Ability("Eternal Edict", 1, "Fate Sensation", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdict.fateSensation(player, level, sl, true)),
            new Ability("Eternal Edict", 2, "Fate Symphony", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdict.fateSymphony(player, level, sl, true)),
            new Ability("Eternal Edict", 3, "Fate Prying", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdict.fatePrying(player, level, sl, true)),
            new Ability("Eternal Edict", 4, "Words of Fate", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdict.wordsOfFate(player, level, sl, true)),
            new Ability("Eternal Edict", 5, "False Death", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdict.falseDeath(player, level, sl, true)),
            new Ability("Eternal Edict", 6, "Fatebending", 4, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdict.fatebending(player, level, sl, true)),
            new Ability("Eternal Edict", 7, "Weave, Judge, Gather", 3, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdict.weaveJudgeGather(player, level, sl, true)),

            // Second Law (docs/pathways/second_law/SECOND_LAW.md)
            new Ability("Second Law", 1, "Patient", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLaw.secondLawPatient(player, level, sl, true)),
            new Ability("Second Law", 2, "Office", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLaw.secondLawOffice(player, level, sl, true)),
            new Ability("Second Law", 3, "Corruption", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLaw.secondLawCorruption(player, level, sl, true)),
            new Ability("Second Law", 4, "Disease", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLaw.secondLawDisease(player, level, sl, true)),
            new Ability("Second Law", 5, "Putrid Body", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLaw.secondLawPutridBody(player, level, sl, true)),
            new Ability("Second Law", 6, "Decay and Doom", 4, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLaw.secondLawDoom(player, level, sl, true)),
            new Ability("Second Law", 7, "Time and the End", 2, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLaw.secondLawTimeAndTheEnd(player, level, sl, true)),
            // end of Second Law

            // Everlasting (docs/pathways/everlasting/EVERLASTING.md)
            new Ability("Everlasting", 1, "Initiation", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.Everlasting.everlastingInitiation(player, level, sl, true)),
            new Ability("Everlasting", 2, "Commentary", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.Everlasting.everlastingCommentary(player, level, sl, true)),
            new Ability("Everlasting", 3, "Oratory", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.Everlasting.everlastingOratory(player, level, sl, true)),
            new Ability("Everlasting", 4, "Song", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.Everlasting.everlastingSong(player, level, sl, true)),
            new Ability("Everlasting", 5, "Secrets", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.Everlasting.everlastingSecrets(player, level, sl, true)),
            new Ability("Everlasting", 6, "Philosophy", 4, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.Everlasting.everlastingPhilosophy(player, level, sl, true)),
            new Ability("Everlasting", 7, "The Voice", 3, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.Everlasting.everlastingTheVoice(player, level, sl, true)),

            // Black Emperor (docs/pathways/black_emperor/BLACK_EMPEROR.md)
            new Ability("Black Emperor", 1, "Lawyer", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor.BlackEmperorPathway.blackEmperorLawyer(player, level, sl, true)),
            new Ability("Black Emperor", 2, "Barbarian", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor.BlackEmperorPathway.blackEmperorBarbarian(player, level, sl, true)),
            new Ability("Black Emperor", 3, "Briber", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor.BlackEmperorPathway.blackEmperorBriber(player, level, sl, true)),
            new Ability("Black Emperor", 4, "Distortion", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor.BlackEmperorPathway.blackEmperorDistortion(player, level, sl, true)),
            new Ability("Black Emperor", 5, "Disorder and Majesty", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor.BlackEmperorPathway.blackEmperorMajesty(player, level, sl, true)),
            new Ability("Black Emperor", 6, "Exploit and Rank", 4, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor.BlackEmperorPathway.blackEmperorExploit(player, level, sl, true)),
            new Ability("Black Emperor", 7, "Entropy, Definition, Autocracy", 2, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor.BlackEmperorPathway.blackEmperorAutocracy(player, level, sl, true)),
            // Door (docs/pathways/door_pathway/DOOR.md)
            new Ability("Door", 1, "Door", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorPathway.doorKeyOne(player, level, sl, true)),
            new Ability("Door", 2, "The Magician's tricks", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorPathway.doorKeyTwo(player, level, sl, true)),
            new Ability("Door", 3, "Position", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorPathway.doorKeyThree(player, level, sl, true)),
            new Ability("Door", 4, "Replication", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorPathway.doorKeyFour(player, level, sl, true)),
            new Ability("Door", 5, "Space", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorPathway.doorKeyFive(player, level, sl, true)),
            new Ability("Door", 6, "Concealment and Conceptualization", 4, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorPathway.doorKeySix(player, level, sl, true)),
            new Ability("Door", 7, "Seals", 3, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorPathway.doorKeySeven(player, level, sl, true)),
            // Fool (docs/pathways/fool_pathway/FOOL.md)
            new Ability("Fool", 1, "Destiny and the Spirit World", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolPathway.foolKeyOne(player, level, sl, true), net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolPathway.HOLD, 0),
            new Ability("Fool", 2, "Fooling", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolPathway.foolKeyTwo(player, level, sl, true)),
            new Ability("Fool", 3, "Grafting", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolPathway.foolKeyThree(player, level, sl, true)),
            new Ability("Fool", 4, "Shapeshifting", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolPathway.foolKeyFour(player, level, sl, true)),
            new Ability("Fool", 5, "Puppetry", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolPathway.foolKeyFive(player, level, sl, true)),
            new Ability("Fool", 6, "Miracles and Mysteries", 4, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolPathway.foolKeySix(player, level, sl, true), net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolPathway.HOLD, 0),
            new Ability("Fool", 7, "History", 3, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolPathway.foolKeySeven(player, level, sl, true)),
            // Darkness (docs/pathways/darkness_pathway/DARKNESS.md)
            new Ability("Darkness", 1, "Night", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessPathway.darknessKeyOne(player, level, sl, true)),
            new Ability("Darkness", 2, "Midnight Poems", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessPathway.darknessKeyTwo(player, level, sl, true)),
            new Ability("Darkness", 3, "Dreams", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessPathway.darknessKeyThree(player, level, sl, true)),
            new Ability("Darkness", 4, "Spirits", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessPathway.darknessKeyFour(player, level, sl, true)),
            new Ability("Darkness", 5, "Concealment", 4, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessPathway.darknessKeyFive(player, level, sl, true)),
            new Ability("Darkness", 6, "Misfortune", 4, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessPathway.darknessKeySix(player, level, sl, true)),
            new Ability("Darkness", 7, "Horror", 3, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessPathway.darknessKeySeven(player, level, sl, true)),
            // Patriarch (docs/pathways/patriarch/PATRIARCH.md)
            new Ability("Patriarch", 1, "Scrooge", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch.Patriarch.patriarchScrooge(player, level, sl, true)),
            new Ability("Patriarch", 2, "Hedonist", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch.Patriarch.patriarchHedonist(player, level, sl, true)),
            new Ability("Patriarch", 3, "Actor", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch.Patriarch.patriarchActor(player, level, sl, true)),
            new Ability("Patriarch", 4, "Recipient", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch.Patriarch.patriarchRecipient(player, level, sl, true)),
            new Ability("Patriarch", 5, "Fallen Tree Spirit", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch.Patriarch.patriarchFallenTree(player, level, sl, true)),
            new Ability("Patriarch", 6, "Desire Priest", 4, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch.Patriarch.patriarchPriest(player, level, sl, true)),
            new Ability("Patriarch", 7, "Love, Envy and Blathering", 2, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch.Patriarch.patriarchPatriarch(player, level, sl, true)),
            // Tail Devourer (docs/pathways/tail_devourer/TAIL_DEVOURER.md)
            new Ability("Tail Devourer", 1, "Tramp", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourer.tailDevourerTramp(player, level, sl, true)),
            new Ability("Tail Devourer", 2, "Glutton", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourer.tailDevourerGlutton(player, level, sl, true)),
            new Ability("Tail Devourer", 3, "Gourmet", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourer.tailDevourerGourmet(player, level, sl, true)),
            new Ability("Tail Devourer", 4, "Chef", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourer.tailDevourerChef(player, level, sl, true)),
            new Ability("Tail Devourer", 5, "Depriver", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourer.tailDevourerDepriver(player, level, sl, true)),
            new Ability("Tail Devourer", 6, "Sea Monster and Hydra", 4, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourer.tailDevourerHydra(player, level, sl, true)),
            new Ability("Tail Devourer", 7, "Devouring", 2, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourer.tailDevourerDevouring(player, level, sl, true)),

            // Chaos Primogenitor (docs/pathways/chaos_primogenitor/CHAOS_PRIMOGENITOR.md)
            new Ability("Chaos Primogenitor", 1, "Villain", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.ChaosPrimogenitor.chaosPrimogenitorVillain(player, level, sl, true)),
            new Ability("Chaos Primogenitor", 2, "Gardener", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.ChaosPrimogenitor.chaosPrimogenitorGardener(player, level, sl, true)),
            new Ability("Chaos Primogenitor", 3, "Heretic Spellmaster", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.ChaosPrimogenitor.chaosPrimogenitorSpellmaster(player, level, sl, true)),
            new Ability("Chaos Primogenitor", 4, "Sower", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.ChaosPrimogenitor.chaosPrimogenitorSower(player, level, sl, true)),
            new Ability("Chaos Primogenitor", 5, "Banshee", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.ChaosPrimogenitor.chaosPrimogenitorBanshee(player, level, sl, true)),
            new Ability("Chaos Primogenitor", 6, "Madame and Divine Mother", 4, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.ChaosPrimogenitor.chaosPrimogenitorMadame(player, level, sl, true)),
            new Ability("Chaos Primogenitor", 7, "Reality, Life, Original Sin", 2, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.ChaosPrimogenitor.chaosPrimogenitorOrigin(player, level, sl, true)),
            // end of Chaos Primogenitor
            // end of Everlasting
            // ---- Eternal Aeon (docs/pathways/eternal_aeon/ETERNAL_AEON.md): all 7 keys built ----
            new Ability("Eternal Aeon", 1, "Dance", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_aeon.EternalAeon.eternalAeonDance(player, level, sl, true)),
            new Ability("Eternal Aeon", 2, "Ritual Spells", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_aeon.EternalAeon.eternalAeonRituals(player, level, sl, true)),
            new Ability("Eternal Aeon", 3, "Contract Book", 7, SNEAK, OWN_PATHWAY_ONLY,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_aeon.EternalAeon.eternalAeonContracts(player, level, sl, true)),
            new Ability("Eternal Aeon", 4, "Endurance", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_aeon.EternalAeon.eternalAeonEndurance(player, level, sl, true)),
            new Ability("Eternal Aeon", 5, "River of Fate", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_aeon.EternalAeon.eternalAeonFate(player, level, sl, true)),
            new Ability("Eternal Aeon", 6, "The Circle", 4, SNEAK, OWN_PATHWAY_ONLY,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_aeon.EternalAeon.eternalAeonCircle(player, level, sl, true)),
            new Ability("Eternal Aeon", 7, "Past, Present, Future", 3, SNEAK, OWN_PATHWAY_ONLY,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_aeon.EternalAeon.eternalAeonTrinity(player, level, sl, true)));




    private PathwayAbilities() {}

    /** The abilities of one Pathway, in key order. Empty for "none" or a name that is not a Pathway. */
    public static List<Ability> of(String pathway) {
        List<Ability> found = new ArrayList<>();
        for (Ability ability : ALL) {
            if (ability.pathway().equals(pathway)) found.add(ability);
        }
        return found;
    }

    /** The ability of that Pathway on that key (1..7), or null. */
    public static Ability of(String pathway, int key) {
        for (Ability ability : ALL) {
            if (ability.key() == key && ability.pathway().equals(pathway)) return ability;
        }
        return null;
    }
}
