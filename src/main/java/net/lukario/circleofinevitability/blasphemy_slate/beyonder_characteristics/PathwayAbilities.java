package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.ferry_man.Ferry_Man;
import net.lukario.circleofinevitability.combat.AbilityCharge.Rule;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.abomination.Abomination;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.abomination.AbominationChains;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.abomination.AbominationCurses;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.abomination.AbominationWraith;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.abomination.AbominationZombie;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.apocalypse.Apocalypse;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.attendant_of_mysteries.AttendantOfMysteries;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.beauty_goddess.BeautyGoddess;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.conqueror.Conqueror;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.profane_presbyter.ProfanePresbyter;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.frenzied_mage.FrenziedMage;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hand_of_god.HandOfGod;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hand_of_order.HandOfOrder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.key_of_stars.KeyOfStars;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.key_of_stars.KeyOfStarsReplication;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.key_of_stars.KeyOfStarsTravel;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.key_of_stars.KeyOfStarsTricks;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hand_of_order.HandOfOrderDecrees;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hand_of_order.HandOfOrderInterrogation;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hand_of_order.HandOfOrderOrder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hand_of_order.HandOfOrderVerdicts;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hand_of_god.HandOfGodDawn;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hand_of_god.HandOfGodDemonHunting;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hand_of_god.HandOfGodTwilight;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.illuminator.Illuminator;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.illuminator.IlluminatorAlchemy;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.illuminator.IlluminatorAstronomy;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.illuminator.IlluminatorCivilization;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.illuminator.IlluminatorWorkshop;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.knight_of_misfortune.*;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.knowledge_emperor.KnowledgeEmperor;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.knowledge_emperor.KnowledgeEmperorKnowledge;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.knowledge_emperor.KnowledgeEmperorRetellings;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.knowledge_emperor.KnowledgeEmperorStars;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.prince_of_abolition.PrinceOfAbolition;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.prince_of_abolition.PrinceOfAbolitionBribes;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.prince_of_abolition.PrinceOfAbolitionFallen;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.prince_of_abolition.PrinceOfAbolitionSovereign;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.snake_of_mercury.SnakeOfMercury;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.snake_of_mercury.SnakeOfMercuryPowers;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.star_dragon.StarDragon;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.wanderer.Wanderer;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.worm_of_time.WormOfTime;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.worm_of_time.WormOfTimePowers;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.worm_of_time.WormOfTimeAuthority;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * Every ability of every Pathway as a list, for code that has to pick one or cast one it does not know by name
 * (Worm Of Time steals them). The ability keys themselves do not use this list: they still call the methods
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
            new Ability("Filthy Monarch", 1, "Criminal's Kit", 9, SNEAK, STEALABLE, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.filthy_monarch.FilthyMonarch.key(p,level,sl,1,true)),
            new Ability("Filthy Monarch", 2, "Demonic Attribute", 8, SNEAK, STEALABLE, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.filthy_monarch.FilthyMonarch.key(p,level,sl,2,true)),
            new Ability("Filthy Monarch", 3, "Serial Killer", 7, SNEAK, STEALABLE, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.filthy_monarch.FilthyMonarch.key(p,level,sl,3,true)),
            new Ability("Filthy Monarch", 4, "Devil Arts", 6, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.filthy_monarch.FilthyMonarch.key(p,level,sl,4,false)),
            new Ability("Filthy Monarch", 5, "Desire and Malice", 5, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.filthy_monarch.FilthyMonarch.key(p,level,sl,5,false)),
            new Ability("Filthy Monarch", 6, "Foul Tongue", 6, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.filthy_monarch.FilthyMonarch.key(p,level,sl,6,false)),
            new Ability("Filthy Monarch", 7, "Blood and Filth", 4, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.filthy_monarch.FilthyMonarch.key(p,level,sl,7,false)),
            new Ability("Nature Walker", 1, "Sow", 9, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.nature_walker.NatureWalker.key(p,level,sl,1,false)),
            new Ability("Nature Walker", 2, "Treatment", 8, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.nature_walker.NatureWalker.key(p,level,sl,2,false)),
            new Ability("Nature Walker", 3, "Harvest", 7, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.nature_walker.NatureWalker.key(p,level,sl,3,false)),
            new Ability("Nature Walker", 4, "Biology", 6, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.nature_walker.NatureWalker.key(p,level,sl,4,false)),
            new Ability("Nature Walker", 5, "Earth", 5, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.nature_walker.NatureWalker.key(p,level,sl,5,false)),
            new Ability("Nature Walker", 6, "Alchemy", 4, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.nature_walker.NatureWalker.key(p,level,sl,6,false)),
            new Ability("Nature Walker", 7, "Return", 3, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.nature_walker.NatureWalker.key(p,level,sl,7,false)),
            new Ability("Author", 1, "Observation", 9, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.author.Author.key(p,level,sl,1,false)),
            new Ability("Author", 2, "Emotions", 8, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.author.Author.key(p,level,sl,2,false)),
            new Ability("Author", 3, "Therapy", 7, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.author.Author.key(p,level,sl,3,false)),
            new Ability("Author", 4, "Hypnosis", 6, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.author.Author.key(p,level,sl,4,false)),
            new Ability("Author", 5, "Dreams", 5, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.author.Author.key(p,level,sl,5,false)),
            new Ability("Author", 6, "Mind", 4, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.author.Author.key(p,level,sl,6,false)),
            new Ability("Author", 7, "Authorship", 1, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.author.Author.key(p,level,sl,7,false)),
            new Ability("White Angel", 1, "Hymn", 9, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.white_angel.WhiteAngel.key(p,level,sl,1,true)),
            new Ability("White Angel", 2, "Light", 8, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.white_angel.WhiteAngel.key(p,level,sl,2,true)),
            new Ability("White Angel", 3, "Theurgy", 7, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.white_angel.WhiteAngel.key(p,level,sl,3,true)),
            new Ability("White Angel", 4, "Notarization", 6, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.white_angel.WhiteAngel.key(p,level,sl,4,true)),
            new Ability("White Angel", 5, "Radiance", 4, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.white_angel.WhiteAngel.key(p,level,sl,5,true)),
            new Ability("White Angel", 6, "Justice", 3, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.white_angel.WhiteAngel.key(p,level,sl,6,true)),
            new Ability("White Angel", 7, "Sun", 2, SNEAK, OWN_PATHWAY_ONLY, (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.white_angel.WhiteAngel.key(p,level,sl,7,true)),

            new Ability("Thunder God", 7, "Storm", 4, SNEAK, OWN_PATHWAY_ONLY,
                    (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.thunder_god.ThunderGod.key(p,level,sl,7,true)),
            new Ability("Thunder God", 1, "Sailor's Kit", 9, SNEAK, STEALABLE,
                    (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.thunder_god.ThunderGod.key(p,level,sl,1,true)),
            new Ability("Thunder God", 2, "Rage", 8, SNEAK, OWN_PATHWAY_ONLY,
                    (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.thunder_god.ThunderGod.key(p,level,sl,2,true)),
            new Ability("Thunder God", 3, "Tides", 7, SNEAK, OWN_PATHWAY_ONLY,
                    (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.thunder_god.ThunderGod.key(p,level,sl,3,true)),
            new Ability("Thunder God", 4, "Sky", 6, SNEAK, OWN_PATHWAY_ONLY,
                    (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.thunder_god.ThunderGod.key(p,level,sl,4,true)),
            new Ability("Thunder God", 5, "Thunder", 5, SNEAK, OWN_PATHWAY_ONLY,
                    (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.thunder_god.ThunderGod.key(p,level,sl,5,true)),
            new Ability("Thunder God", 6, "Voice", 5, SNEAK, OWN_PATHWAY_ONLY,
                    (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.thunder_god.ThunderGod.key(p,level,sl,6,true)),
            new Ability("Omniscient Eye", 6, "Fate and Cognizing", 4, SNEAK, OWN_PATHWAY_ONLY,
                    (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.omniscient_eye.OmniscientEye.key(p,level,sl,6,true)),
            new Ability("Omniscient Eye", 7, "Omniscience", 2, SNEAK, OWN_PATHWAY_ONLY,
                    (p,level,sl)->net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.omniscient_eye.OmniscientEye.key(p,level,sl,7,true)),
            new Ability("Omniscient Eye", 1, "Reading", 9, SNEAK, STEALABLE,
                    (p, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.omniscient_eye.OmniscientEye.key(p, level, sl, 1, true)),
            new Ability("Omniscient Eye", 2, "Deduction", 8, SNEAK, STEALABLE,
                    (p, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.omniscient_eye.OmniscientEye.key(p, level, sl, 2, true)),
            new Ability("Omniscient Eye", 3, "Reconstruction", 7, SNEAK, STEALABLE,
                    (p, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.omniscient_eye.OmniscientEye.key(p, level, sl, 3, true)),
            new Ability("Omniscient Eye", 4, "Replication", 6, SNEAK, OWN_PATHWAY_ONLY,
                    (p, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.omniscient_eye.OmniscientEye.key(p, level, sl, 4, true)),
            new Ability("Omniscient Eye", 5, "Mystic Arts", 6, SNEAK, OWN_PATHWAY_ONLY,
                    (p, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.omniscient_eye.OmniscientEye.key(p, level, sl, 5, true)),
            new Ability("Snake Of Mercury", 1, "Premonition", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> SnakeOfMercury.premonition(player, level, sl, true)),
            new Ability("Snake Of Mercury", 2, "Calculation", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> SnakeOfMercuryPowers.calculation(player, level, sl, true)),
            new Ability("Snake Of Mercury", 3, "Luck", 7, SNEAK, OWN_PATHWAY_ONLY,
                    (player, level, sl) -> SnakeOfMercuryPowers.luck(player, level, sl, true)),
            new Ability("Snake Of Mercury", 4, "Calamity", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> SnakeOfMercuryPowers.calamity(player, level, sl, true)),
            new Ability("Snake Of Mercury", 5, "Misfortune", 5, SNEAK, OWN_PATHWAY_ONLY,
                    (player, level, sl) -> SnakeOfMercuryPowers.misfortuneWheel(player, level, sl, true)),
            new Ability("Snake Of Mercury", 6, "Chaos and Prophecy", 3, SNEAK, OWN_PATHWAY_ONLY,
                    (player, level, sl) -> SnakeOfMercuryPowers.chaosWheel(player, level, sl, true)),
            new Ability("Snake Of Mercury", 7, "Cycle", 1, SNEAK, OWN_PATHWAY_ONLY,
                    (player, level, sl) -> SnakeOfMercuryPowers.cycleWheel(player, level, sl, true)),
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

            // ---- Attendant Of Mysteries ----
            new Ability("Attendant Of Mysteries", 1, "Paper Dagger", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> AttendantOfMysteries.attendantOfMysteriesPaperDagger(player, level, sl, true)),
            new Ability("Attendant Of Mysteries", 2, "Flaming Jump", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> AttendantOfMysteries.attendantOfMysteriesFlamingJump(player, level, sl, true)),
            new Ability("Attendant Of Mysteries", 3, "Damage Transfer", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> AttendantOfMysteries.attendantOfMysteriesDamageTransfer(player, level, sl, true)),
            new Ability("Attendant Of Mysteries", 4, "Air Cannon", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> AttendantOfMysteries.attendantOfMysteriesAirCannon(player, level, sl, true)),
            new Ability("Attendant Of Mysteries", 5, "Spirit Body Threads", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> AttendantOfMysteries.attendantOfMysteriesCountdown(player, level, sl, true)),
            new Ability("Attendant Of Mysteries", 6, "Historical Void", 4, SNEAK, STEALABLE,
                    (player, level, sl) -> AttendantOfMysteries.attendantOfMysteriesHistoricalVoid(player, level, sl, true)),
            new Ability("Attendant Of Mysteries", 7, "Grafting", 3, SNEAK, STEALABLE,
                    (player, level, sl) -> AttendantOfMysteries.attendantOfMysteriesGrafting(player, level, sl, true)),

            // ---- Key Of Stars (docs/pathways/KEY_OF_STARS.md) ----
            new Ability("Key Of Stars", 1, "Door Opening", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> KeyOfStars.keyOfStarsDoorOpening(player, level, sl, true)),
            new Ability("Key Of Stars", 2, "Tricks", 8, SNEAK, STEALABLE,                       // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> KeyOfStarsTricks.keyOfStarsTricks(player, level, sl, true)),
            new Ability("Key Of Stars", 3, "Star Divination", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> KeyOfStars.keyOfStarsAstrology(player, level, sl, true)),
            new Ability("Key Of Stars", 4, "Record", 6, SNEAK, OWN_PATHWAY_ONLY,                 // the pages are the Scribe's own
                    (player, level, sl) -> KeyOfStars.keyOfStarsRecord(player, level, sl, true)),
            new Ability("Key Of Stars", 5, "Travel", 5, SNEAK, OWN_PATHWAY_ONLY,                // Wandering needs its own Pathway's tick and key
                    (player, level, sl) -> KeyOfStarsTravel.keyOfStarsTravel(player, level, sl, true)),
            new Ability("Key Of Stars", 6, "Secrets and Space", 4, SNEAK, STEALABLE,             // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> KeyOfStars.keyOfStarsSecrets(player, level, sl, true)),
            new Ability("Key Of Stars", 7, "Replication", 2, SNEAK, OWN_PATHWAY_ONLY,
                    (player, level, sl) -> KeyOfStarsReplication.use(player)),

            // ---- Hand Of Order (docs/pathways/HAND_OF_ORDER.md) ----
            new Ability("Hand Of Order", 1, "Halt", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> HandOfOrder.handOfOrderAuthority(player, level, sl, true)),
            new Ability("Hand Of Order", 2, "Jurisdiction", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> HandOfOrder.handOfOrderJurisdiction(player, level, sl, true)),
            new Ability("Hand Of Order", 3, "Interrogation", 7, SNEAK, STEALABLE,               // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> HandOfOrderInterrogation.handOfOrderInterrogation(player, level, sl, true)),
            new Ability("Hand Of Order", 4, "Verdict", 6, SNEAK, STEALABLE,                     // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> HandOfOrderVerdicts.handOfOrderVerdict(player, level, sl, true)),
            new Ability("Hand Of Order", 5, "Decree", 6, SNEAK, STEALABLE,                      // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> HandOfOrderDecrees.handOfOrderDecree(player, level, sl, true)),
            new Ability("Hand Of Order", 6, "Punishment", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> HandOfOrder.handOfOrderJudgment(player, level, sl, true)),
            new Ability("Hand Of Order", 7, "Order", 2, SNEAK, OWN_PATHWAY_ONLY,                // a power too great to steal
                    (player, level, sl) -> HandOfOrderOrder.handOfOrderOrder(player, level, sl, true)),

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

            // ---- Ferry Man (the old Death pathway, moved from the Pale Emperor) ----
            new Ability("Ferry Man", 1, "Root", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> Ferry_Man.paleEmperorRoot(player, sl, true)),
            new Ability("Ferry Man", 2, "Door", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> Ferry_Man.paleEmperorDoor(player, sl, true)),
            new Ability("Ferry Man", 3, "Serpent", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> Ferry_Man.paleEmperorSerpent(player, level, sl, true)),
            new Ability("Ferry Man", 4, "Spear Skull", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> Ferry_Man.paleEmperorSpearSkull(player, level, sl, true)),
            new Ability("Ferry Man", 5, "Spikes", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> Ferry_Man.paleEmperorSpikes(player, level, sl, true)),
            new Ability("Ferry Man", 6, "Wings", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> Ferry_Man.paleEmperorWings(player, level, sl, true)),
            new Ability("Ferry Man", 7, "Wraiths", 4, SNEAK, STEALABLE,
                    (player, level, sl) -> Ferry_Man.paleEmperorWraiths(player, level, sl, true)),

            // ---- Worm Of Time ----
            new Ability("Worm Of Time", 1, "Marauder Theft", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> WormOfTime.wormOfTimeAbility1(player, level, sl, true)),
            new Ability("Worm Of Time", 2, "Power Theft", 6, SNEAK, OWN_PATHWAY_ONLY,           // the theft itself is not stolen
                    (player, level, sl) -> WormOfTime.wormOfTimeAbility2(player, level, sl, true)),
            new Ability("Worm Of Time", 3, "Parasite", 4, SNEAK, OWN_PATHWAY_ONLY,     // the same key is the way back out, and only this Pathway has it
                    (player, level, sl) -> WormOfTime.wormOfTimeAbility3(player, level, sl, true)),
            new Ability("Worm Of Time", 4, "Observation and Decryption", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> WormOfTimePowers.insight(player, level, sl, true)),
            new Ability("Worm Of Time", 5, "Thought and Deceit", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> WormOfTimePowers.deceit(player, level, sl, true)),
            new Ability("Worm Of Time", 6, "Parasite and Destiny", 4, SNEAK, OWN_PATHWAY_ONLY,
                    (player, level, sl) -> WormOfTimePowers.destiny(player, level, sl, true)),
            new Ability("Worm Of Time", 7, "Time and Error", 2, SNEAK, OWN_PATHWAY_ONLY,
                    (player, level, sl) -> WormOfTimeAuthority.authority(player, level, sl, true)),

            // ---- Conqueror: all seven keys are wheels (ConquerorWheels); stolen, a wheel casts its last (or a random) entry ----
            new Ability("Conqueror", 1, "Hunt", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> Conqueror.conquerorHuntersTrap(player, level, sl, true)),
            new Ability("Conqueror", 2, "Pyromancy", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> Conqueror.conquerorProvocation(player, level, sl, true)),
            new Ability("Conqueror", 3, "Conspiracy", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> Conqueror.conquerorFireRavens(player, level, sl, true)),
            new Ability("Conqueror", 4, "Iron and Blood", 4, SNEAK, STEALABLE,
                    (player, level, sl) -> Conqueror.conquerorFlameTransformation(player, level, sl, true)),
            new Ability("Conqueror", 5, "War", 3, SNEAK, STEALABLE,
                    (player, level, sl) -> Conqueror.conquerorCull(player, level, sl, true)),
            new Ability("Conqueror", 6, "Weather", 2, SNEAK, STEALABLE,
                    (player, level, sl) -> Conqueror.conquerorGalvanization(player, level, sl, true)),
            new Ability("Conqueror", 7, "Conquest", 1, SNEAK, STEALABLE,
                    (player, level, sl) -> Conqueror.conquerorFogOfWar(player, level, sl, true)),

            // ---- Apocalypse ----
            new Ability("Apocalypse", 1, "Fatal Step", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> Apocalypse.apocalypseFatalStep(player, level, sl, true)),
            new Ability("Apocalypse", 2, "Black Flame", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> Apocalypse.apocalypseBlackFlame(player, level, sl, true)),
            new Ability("Apocalypse", 3, "Mirror World", 7, SNEAK, OWN_PATHWAY_ONLY,      // the same key is the way back out
                    (player, level, sl) -> Apocalypse.apocalypseMirrorWorld(player, level, sl, true)),
            new Ability("Apocalypse", 4, "Silk Weaver", 6, SNEAK, STEALABLE,            // stolen: no wheel, its last (or a random) silk
                    (player, level, sl) -> Apocalypse.apocalypseSilkWeaver(player, level, sl, true)),
            new Ability("Apocalypse", 5, "Plague", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> Apocalypse.apocalypsePlague(player, level, sl, true)),
            new Ability("Apocalypse", 6, "Unaging", 4, SNEAK, STEALABLE,
                    (player, level, sl) -> Apocalypse.apocalypseUnaging(player, level, sl, true)),
            new Ability("Apocalypse", 7, "Catastrophe", 3, SNEAK, STEALABLE,            // stolen: no wheel, its last (or a random) disaster
                    (player, level, sl) -> Apocalypse.apocalypseCatastrophe(player, level, sl, true)),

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

            // ---- Beauty Goddess ----
            new Ability("Beauty Goddess", 1, "Medicine Concoction", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> BeautyGoddess.beautyGoddessMedicine(player, level, sl, true)),
            new Ability("Beauty Goddess", 2, "Taming", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> BeautyGoddess.beautyGoddessTaming(player, level, sl, true)),
            new Ability("Beauty Goddess", 3, "Wings of Darkness", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> BeautyGoddess.beautyGoddessWings(player, level, sl, true)),
            new Ability("Beauty Goddess", 4, "Potions", 6, SNEAK, STEALABLE,                 // stolen: no wheel, its last (or a random) potion
                    (player, level, sl) -> BeautyGoddess.beautyGoddessPotions(player, level, sl, true)),
            new Ability("Beauty Goddess", 5, "Lunar Battlefield", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> BeautyGoddess.beautyGoddessLunarBattlefield(player, level, sl, true)),
            new Ability("Beauty Goddess", 6, "Gaze of Darkness", 4, SNEAK, STEALABLE,
                    (player, level, sl) -> BeautyGoddess.beautyGoddessGaze(player, level, sl, true)),
            new Ability("Beauty Goddess", 7, "Moon", 3, SNEAK, STEALABLE,                   // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> BeautyGoddess.beautyGoddessMoonWheel(player, level, sl, true)),

            // ---- Knight Of Misfortune (docs/pathways/KNIGHT_OF_MISFORTUNE.md) ----
            new Ability("Knight Of Misfortune", 1, "Night Sight", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> KnightOfMisfortune.knightOfMisfortuneNightSight(player, level, sl, true)),
            new Ability("Knight Of Misfortune", 2, "Midnight Poem", 8, SNEAK, STEALABLE,       // stolen: no wheel, its last (or a random) poem
                    (player, level, sl) -> KnightOfMisfortunePoems.knightOfMisfortuneMidnightPoem(player, level, sl, true)),
            new Ability("Knight Of Misfortune", 3, "Nightmare", 7, SNEAK, OWN_PATHWAY_ONLY,     // the Nightmare's own flesh and soul
                    (player, level, sl) -> KnightOfMisfortune.knightOfMisfortuneNightmare(player, level, sl, true)),
            new Ability("Knight Of Misfortune", 4, "Requiem", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> KnightOfMisfortune.knightOfMisfortuneRequiem(player, level, sl, true)),
            new Ability("Knight Of Misfortune", 5, "Spirit Commanding", 5, SNEAK, OWN_PATHWAY_ONLY,   // the spirits live in its teeth
                    (player, level, sl) -> KnightOfMisfortuneSpirits.knightOfMisfortuneSpiritCommanding(player, level, sl, true)),
            new Ability("Knight Of Misfortune", 6, "Nightwatcher", 4, SNEAK, STEALABLE,         // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> KnightOfMisfortuneNightwatcher.knightOfMisfortuneNightwatcher(player, level, sl, true)),
            new Ability("Knight Of Misfortune", 7, "Darkness and Concealment", 3, SNEAK, STEALABLE,   // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> KnightOfMisfortuneDarkness.knightOfMisfortuneDarkness(player, level, sl, true)),

            // ---- God Of Decay ----
            new Ability("God Of Decay", 1, "Ulcerous Burst", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.god_of_decay.GodOfDecay.key(player, level, sl, 1, true)),
            new Ability("God Of Decay", 2, "Red Tape", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.god_of_decay.GodOfDecay.key(player, level, sl, 2, true)),
            new Ability("God Of Decay", 3, "Corruption", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.god_of_decay.GodOfDecay.key(player, level, sl, 3, true)),
            new Ability("God Of Decay", 4, "Disease", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.god_of_decay.GodOfDecay.key(player, level, sl, 4, true)),
            new Ability("God Of Decay", 5, "Division", 5, SNEAK, OWN_PATHWAY_ONLY,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.god_of_decay.GodOfDecay.key(player, level, sl, 5, true)),
            new Ability("God Of Decay", 6, "Doom", 4, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.god_of_decay.GodOfDecay.key(player, level, sl, 6, true)),
            new Ability("God Of Decay", 7, "Time and Entropy", 2, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.god_of_decay.GodOfDecay.key(player, level, sl, 7, true)),

            // ---- Hand Of God (docs/pathways/HAND_OF_GOD.md) ----
            new Ability("Hand Of God", 1, "Warrior's Charge", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> HandOfGod.handOfGodWarriorsCharge(player, level, sl, true)),
            new Ability("Hand Of God", 2, "Gladiator's Flurry", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> HandOfGod.handOfGodGladiatorsFlurry(player, level, sl, true)),
            new Ability("Hand Of God", 3, "Grandmaster's Edge", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> HandOfGod.handOfGodGrandmastersEdge(player, level, sl, true)),
            new Ability("Hand Of God", 4, "Dawn", 6, SNEAK, STEALABLE,                       // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> HandOfGodDawn.handOfGodDawn(player, level, sl, true)),
            new Ability("Hand Of God", 5, "Protection", 5, SNEAK, OWN_PATHWAY_ONLY,          // the Guardian's own sword and body
                    (player, level, sl) -> HandOfGod.handOfGodProtection(player, level, sl, true)),
            new Ability("Hand Of God", 6, "Demon Hunting", 4, SNEAK, STEALABLE,              // stolen: no wheel; Giant Form refuses a thief
                    (player, level, sl) -> HandOfGodDemonHunting.handOfGodDemonHunting(player, level, sl, true)),
            new Ability("Hand Of God", 7, "Silver and Twilight", 3, SNEAK, STEALABLE,        // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> HandOfGodTwilight.handOfGodTwilight(player, level, sl, true)),

            // ---- Abomination (docs/pathways/ABOMINATION.md) ----
            new Ability("Abomination", 1, "Blood Chain", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> Abomination.abominationBloodChain(player, level, sl, true)),
            new Ability("Abomination", 2, "Moonstruck", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> Abomination.abominationMoonstruck(player, level, sl, true)),
            new Ability("Abomination", 3, "Rending Pounce", 7, SNEAK, STEALABLE,              // Werewolf Form refuses a thief
                    (player, level, sl) -> Abomination.abominationRendingPounce(player, level, sl, true)),
            new Ability("Abomination", 4, "Zombie", 6, SNEAK, STEALABLE,                      // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> AbominationZombie.abominationZombie(player, level, sl, true)),
            new Ability("Abomination", 5, "Wraith", 5, SNEAK, OWN_PATHWAY_ONLY,               // Possession needs this key to step out
                    (player, level, sl) -> AbominationWraith.abominationWraith(player, level, sl, true)),
            new Ability("Abomination", 6, "Chains", 4, SNEAK, STEALABLE,                      // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> AbominationChains.abominationChains(player, level, sl, true)),
            new Ability("Abomination", 7, "Curses", 3, SNEAK, STEALABLE,                      // stolen: no wheel; Abomination Form refuses a thief
                    (player, level, sl) -> AbominationCurses.abominationCurses(player, level, sl, true)),

            // ---- Prince Of Abolition (docs/pathways/PRINCE_OF_ABOLITION.md). Its wheels open on sneak; a plain press recasts.
            new Ability("Prince Of Abolition", 1, "Verdict", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> PrinceOfAbolition.princeOfAbolitionVerdict(player, level, sl, true)),
            new Ability("Prince Of Abolition", 2, "Brute Force", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> PrinceOfAbolition.princeOfAbolitionBruteForce(player, level, sl, true)),
            new Ability("Prince Of Abolition", 3, "Bribe", 7, SNEAK, STEALABLE,                // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> PrinceOfAbolitionBribes.princeOfAbolitionBribe(player, level, sl, true)),
            new Ability("Prince Of Abolition", 4, "Distort", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> PrinceOfAbolition.princeOfAbolitionDistort(player, level, sl, true)),
            new Ability("Prince Of Abolition", 5, "Disorder", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> PrinceOfAbolition.princeOfAbolitionDisorder(player, level, sl, true)),
            new Ability("Prince Of Abolition", 6, "The Fallen", 8, SNEAK, OWN_PATHWAY_ONLY,    // the mausoleums are the Black Emperor's own
                    (player, level, sl) -> PrinceOfAbolitionFallen.princeOfAbolitionFallen(player, level, sl, true)),
            new Ability("Prince Of Abolition", 7, "Sovereign", 6, SNEAK, STEALABLE,            // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> PrinceOfAbolitionSovereign.princeOfAbolitionSovereign(player, level, sl, true)),

            // ---- Knowledge Emperor (docs/pathways/KNOWLEDGE_EMPEROR.md) ----
            new Ability("Knowledge Emperor", 1, "Mystery Prying", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> KnowledgeEmperor.knowledgeEmperorMysteryPrying(player, level, sl, true)),
            new Ability("Knowledge Emperor", 2, "Weak-Point Strike", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> KnowledgeEmperor.knowledgeEmperorWeakPointStrike(player, level, sl, true)),
            new Ability("Knowledge Emperor", 3, "Hex", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> KnowledgeEmperor.knowledgeEmperorSpells(player, level, sl, true)),
            new Ability("Knowledge Emperor", 4, "Read Scroll", 6, SNEAK, OWN_PATHWAY_ONLY,     // reads the Professor's own pouch
                    (player, level, sl) -> KnowledgeEmperor.knowledgeEmperorScrolls(player, level, sl, true)),
            new Ability("Knowledge Emperor", 5, "Stars", 5, SNEAK, STEALABLE,                  // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> KnowledgeEmperorStars.knowledgeEmperorStars(player, level, sl, true)),
            new Ability("Knowledge Emperor", 6, "Retellings and Prophecy", 4, SNEAK, STEALABLE,  // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> KnowledgeEmperorRetellings.knowledgeEmperorRetellings(player, level, sl, true)),
            new Ability("Knowledge Emperor", 7, "Knowledge", 2, SNEAK, STEALABLE,                // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> KnowledgeEmperorKnowledge.knowledgeEmperorKnowledge(player, level, sl, true)),

            // ---- Illuminator (docs/pathways/ILLUMINATOR.md) ----
            new Ability("Illuminator", 1, "Compound Flask", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> Illuminator.illuminatorCompoundFlask(player, level, sl, true)),
            new Ability("Illuminator", 2, "Survey", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> Illuminator.illuminatorSurvey(player, level, sl, true)),
            new Ability("Illuminator", 3, "Appraise", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> Illuminator.illuminatorAppraise(player, level, sl, true)),
            new Ability("Illuminator", 4, "Workshop", 6, SNEAK, STEALABLE,                     // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> IlluminatorWorkshop.illuminatorWorkshop(player, level, sl, true)),
            new Ability("Illuminator", 5, "Astronomy", 5, SNEAK, STEALABLE,                    // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> IlluminatorAstronomy.illuminatorAstronomy(player, level, sl, true)),
            new Ability("Illuminator", 6, "Alchemy and Arcana", 4, SNEAK, STEALABLE,           // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> IlluminatorAlchemy.illuminatorAlchemy(player, level, sl, true)),
            new Ability("Illuminator", 7, "Civilization", 2, SNEAK, STEALABLE,                 // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> IlluminatorCivilization.illuminatorCivilization(player, level, sl, true)),
            // ---- Star Dragon (docs/pathways/star_dragon/STAR_DRAGON.md) ----
            new Ability("Star Dragon", 1, "Star Chart", 9, SNEAK, STEALABLE,                       // sneak: Fate Glimpse (8)
                    (player, level, sl) -> StarDragon.starDragonAstronomy(player, level, sl, true)),
            new Ability("Star Dragon", 2, "Star Sacrifice", 7, SNEAK, STEALABLE,                   // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> StarDragon.starDragonStarSacrifice(player, level, sl, true)),
            new Ability("Star Dragon", 3, "Void Passage", 6, SNEAK, STEALABLE,                     // sneak: Piercing Ray
                    (player, level, sl) -> StarDragon.starDragonNavigator(player, level, sl, true)),
            new Ability("Star Dragon", 4, "Tidal Surge", 5, SNEAK, STEALABLE,                      // sneak: Scaled Form
                    (player, level, sl) -> StarDragon.starDragonTidalScholar(player, level, sl, true)),
            new Ability("Star Dragon", 5, "Heavybringing", 4, SNEAK, STEALABLE,                    // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> StarDragon.starDragonHeavybringer(player, level, sl, true)),
            new Ability("Star Dragon", 6, "Star Grazing", 3, SNEAK, STEALABLE,                     // sneak: Fission Pulse
                    (player, level, sl) -> StarDragon.starDragonStarShepherd(player, level, sl, true)),
            new Ability("Star Dragon", 7, "Cosmos", 2, SNEAK, STEALABLE,                           // stolen: no wheel, its last (or a random) entry
                    (player, level, sl) -> StarDragon.starDragonCosmos(player, level, sl, true)),
            // ---- Observer (docs/pathways/observer/OBSERVER.md): stolen, a wheel casts its last (or a random) entry ----
            new Ability("Observer", 1, "Territory", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.observer.Observer.observerTerritory(player, level, sl, true)),
            new Ability("Observer", 2, "Sight", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.observer.Observer.observerSight(player, level, sl, true)),
            new Ability("Observer", 3, "Canvas", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.observer.Observer.observerCanvas(player, level, sl, true)),
            new Ability("Observer", 4, "Fiction", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.observer.Observer.observerFiction(player, level, sl, true)),
            new Ability("Observer", 5, "Dimension", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.observer.Observer.observerDimension(player, level, sl, true)),
            new Ability("Observer", 6, "Strings", 3, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.observer.Observer.observerStrings(player, level, sl, true)),
            new Ability("Observer", 7, "Sublunary", 1, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.observer.Observer.observerSublunary(player, level, sl, true)),
            // ---- Pale Emperor (docs/pathways/pale_emperor/PALE_EMPEROR.md): all seven keys; stolen, a wheel casts its last (or a random) entry ----
            new Ability("Pale Emperor", 1, "Sight", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pale_emperor.PaleEmperor.paleEmperorSight(player, level, sl, true)),
            new Ability("Pale Emperor", 2, "Spirit Channeling", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pale_emperor.PaleEmperor.paleEmperorSpirits(player, level, sl, true)),
            new Ability("Pale Emperor", 3, "The Dead", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pale_emperor.PaleEmperor.paleEmperorDead(player, level, sl, true)),
            new Ability("Pale Emperor", 4, "Underworld", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pale_emperor.PaleEmperor.paleEmperorUnderworld(player, level, sl, true)),
            new Ability("Pale Emperor", 5, "Body of the Dead", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pale_emperor.PaleEmperor.paleEmperorBody(player, level, sl, true)),
            new Ability("Pale Emperor", 6, "Death", 3, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pale_emperor.PaleEmperor.paleEmperorDeath(player, level, sl, true)),
            new Ability("Pale Emperor", 7, "Pale Emperor", 1, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pale_emperor.PaleEmperor.paleEmperorSovereign(player, level, sl, true)),
            // ---- Dark Angel (docs/pathways/dark_angel/DARK_ANGEL.md): every key a wheel; stolen, a wheel casts its last (or a random) entry ----
            new Ability("Dark Angel", 1, "Profane Language", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.dark_angel.DarkAngel.darkAngelLanguage(player, level, sl, true)),
            new Ability("Dark Angel", 2, "Shadow", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.dark_angel.DarkAngel.darkAngelShadow(player, level, sl, true)),
            new Ability("Dark Angel", 3, "Degeneration", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.dark_angel.DarkAngel.darkAngelDegeneration(player, level, sl, true)),
            new Ability("Dark Angel", 4, "Sin and Sacrifice", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.dark_angel.DarkAngel.darkAngelSin(player, level, sl, true)),
            new Ability("Dark Angel", 5, "Depraved Dependents", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.dark_angel.DarkAngel.darkAngelDependents(player, level, sl, true)),
            new Ability("Dark Angel", 6, "Ocean of Darkness", 4, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.dark_angel.DarkAngel.darkAngelOcean(player, level, sl, true)),
            new Ability("Dark Angel", 7, "Fallen Angel", 3, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.dark_angel.DarkAngel.darkAngelFallen(player, level, sl, true)),
            // ---- Truth (docs/pathways/truth/TRUTH.md): every key a wheel; stolen, a wheel casts its last (or a random) entry ----
            new Ability("Truth", 1, "Brokering", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.truth.Truth.truthBrokering(player, level, sl, true)),
            new Ability("Truth", 2, "Shadows", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.truth.Truth.truthShadows(player, level, sl, true)),
            new Ability("Truth", 3, "Prosecution", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.truth.Truth.truthProsecution(player, level, sl, true)),
            new Ability("Truth", 4, "Ambition", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.truth.Truth.truthAmbition(player, level, sl, true)),
            new Ability("Truth", 5, "Under the Table", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.truth.Truth.truthUnderTheTable(player, level, sl, true)),
            new Ability("Truth", 6, "Overseer and Vortex", 4, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.truth.Truth.truthOversight(player, level, sl, true)),
            new Ability("Truth", 7, "Truth and Chaos", 2, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.truth.Truth.truthChaos(player, level, sl, true)),

            // Blade Of Fate (docs/pathways/blade_of_fate/BLADE_OF_FATE.md)
            new Ability("Blade Of Fate", 1, "Fate Sensation", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.blade_of_fate.BladeOfFate.fateSensation(player, level, sl, true)),
            new Ability("Blade Of Fate", 2, "Fate Symphony", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.blade_of_fate.BladeOfFate.fateSymphony(player, level, sl, true)),
            new Ability("Blade Of Fate", 3, "Fate Prying", 7, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.blade_of_fate.BladeOfFate.fatePrying(player, level, sl, true)),
            new Ability("Blade Of Fate", 4, "Words of Fate", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.blade_of_fate.BladeOfFate.wordsOfFate(player, level, sl, true)),
            new Ability("Blade Of Fate", 5, "False Death", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.blade_of_fate.BladeOfFate.falseDeath(player, level, sl, true)),
            new Ability("Blade Of Fate", 6, "Fatebending", 4, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.blade_of_fate.BladeOfFate.fatebending(player, level, sl, true)),
            new Ability("Blade Of Fate", 7, "Weave, Judge, Gather", 3, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.blade_of_fate.BladeOfFate.weaveJudgeGather(player, level, sl, true)),
            // ---- Angel Of Redemption (docs/pathways/angel_of_redemption/ANGEL_OF_REDEMPTION.md): all 7 keys built ----
            new Ability("Angel Of Redemption", 1, "Dance", 9, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemption.angelOfRedemptionDance(player, level, sl, true)),
            new Ability("Angel Of Redemption", 2, "Ritual Spells", 8, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemption.angelOfRedemptionRituals(player, level, sl, true)),
            new Ability("Angel Of Redemption", 3, "Contract Book", 7, SNEAK, OWN_PATHWAY_ONLY,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemption.angelOfRedemptionContracts(player, level, sl, true)),
            new Ability("Angel Of Redemption", 4, "Endurance", 6, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemption.angelOfRedemptionEndurance(player, level, sl, true)),
            new Ability("Angel Of Redemption", 5, "River of Fate", 5, SNEAK, STEALABLE,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemption.angelOfRedemptionFate(player, level, sl, true)),
            new Ability("Angel Of Redemption", 6, "The Circle", 4, SNEAK, OWN_PATHWAY_ONLY,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemption.angelOfRedemptionCircle(player, level, sl, true)),
            new Ability("Angel Of Redemption", 7, "Past, Present, Future", 3, SNEAK, OWN_PATHWAY_ONLY,
                    (player, level, sl) -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemption.angelOfRedemptionTrinity(player, level, sl, true)));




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
