package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.red_priest;

import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.BiPredicate;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.red_priest.RedPriestPathway.*;

/**
 * The Red Priest's seven ability keys, each a wheel in the Death pattern: sneak + key opens the wheel and a pick
 * only selects it; the key alone fires the selected entry. No cooldowns: spirituality is the only bound.
 *
 *   1 Hunt          Hunter 9, Provoker 8              Red Priest (trap, charge, provocation, aura), RedPriestPathwayHunt
 *   2 Pyromancy     Pyromaniac 7                      Red Priest (ravens, dash, fireball), RedPriestPathwayPyromancy
 *   3 Conspiracy    Conspirer 6, Reaper 5             Red Priest (flame transformation, misdirection, cull), RedPriestPathwayConspiracy
 *   4 Iron & Blood  Iron-blooded Knight 4             Red Priest (galvanization, iron charge), RedPriestPathwayHigher (iron blood), RedPriestPathwayIron
 *   5 War           War Bishop 3                      Red Priest (fog of war, war banner), RedPriestPathwayWar
 *   6 Weather       Weather Warlock 2                 RedPriestPathwayHigher (storm of war, hailstorm, war cyclone), RedPriestPathwayWeather
 *   7 Conquest      Conqueror 1, Red Priest 0         RedPriestPathwayHigher (conquest ... endless war), RedPriestPathwayConquest
 *
 * ADDING AN ENTRY: write the ability as a method (ServerPlayer, ServerLevel) -> AbilityWheel.Result in the class of
 * its Sequence (DONE: it went off and the wheel takes the cost; REFUSED: nothing happened, say why), put its numbers
 * at the top of that class, then add one .entry(...).description(...) below and its icon name to
 * tools/model_gen/conqueror/icons.py (or a hand-drawn 32x32 PNG in textures/gui/ability_menus/conqueror/). The
 * /sequence guide picks it up by itself (RedPriestPathwayGuide.details adds the numbers). Nothing else.
 *
 * The abilities the Red Priest spear lends on its own (RedPriestPathwayHigher) are notCopyable here, so the spear does not
 * list them twice; every other entry is lent by the spear through the ability catalog.
 */
public final class RedPriestPathwayWheels {

    static final String ICON = "ability_menus/conqueror/";
    static final String SPEAR_ICON = "red_priest/";
    private static final int RADIUS = 80;

    private RedPriestPathwayWheels() {}

    /** A RedPriestPathwayHigher ability (returns whether it went off) as a wheel entry. */
    private static AbilityWheel.Cast higher(BiPredicate<ServerPlayer, ServerLevel> ability) {
        return (player, sl) -> ability.test(player, sl) ? AbilityWheel.Result.DONE : AbilityWheel.Result.REFUSED;
    }

    // ---- Costs of the higher abilities when a Red Priest Beyonder casts them (the spear lends them for free) ----
    static final int IRON_BLOOD_COST = 4000;
    static final int STORM_OF_WAR_COST = 20000, HAILSTORM_COST = 18000, WAR_CYCLONE_COST = 18000;
    static final int CONQUEST_COST = 30000, BANNER_OF_CONQUEST_COST = 25000, SUBJUGATION_COST = 20000;
    static final int CRIMSON_DOMINION_COST = 60000, SPEAR_OF_JUDGEMENT_COST = 40000, ENDLESS_WAR_COST = 70000;

    static final AbilityWheel HUNT = AbilityWheel.create("conqueror_hunt", "Hunt")
            .pathway(PATHWAY).radius(RADIUS)
            .selectThenFire().noCooldowns()
            .entry("hunters_trap", ICON + "hunters_trap", "Hunter's Trap", TRAP_SEQUENCE, TRAP_COST, 0,
                    viaWheel((player, sl) -> huntersTrap(player, sl, false)))
            .description("Set a hidden trap where you aim. The first enemy to step on it springs it: everyone on it is hurt and held in place.")
            .entry("explosive_charge", ICON + "explosive_charge", "Explosive Charge", TRAP_SEQUENCE, CHARGE_COST, 0,
                    viaWheel((player, sl) -> huntersTrap(player, sl, true)))
            .description("Plant a powder keg where you aim. Its fuse burns for 2 seconds, then it blows up and sets everything near it alight.")
            .entry("poisoned_edge", ICON + "poisoned_edge", "Poisoned Edge", RedPriestPathwayHunt.POISON_SEQUENCE, RedPriestPathwayHunt.POISON_COST, 0,
                    RedPriestPathwayHunt::poisonedEdge)
            .description("Smear a hunter's poison on your weapon: your next melee hits poison and slow. More hits and a stronger poison as you climb the pathway.")
            .entry("field_dressing", ICON + "field_dressing", "Field Dressing", RedPriestPathwayHunt.DRESSING_SEQUENCE, RedPriestPathwayHunt.DRESSING_COST, 0,
                    RedPriestPathwayHunt::fieldDressing)
            .description(RedPriestPathwayHunt::dressingDescription)
            .entry("provocation", ICON + "provocation", "Provocation", PROVOKE_SEQUENCE, PROVOKE_COST, 0,
                    viaWheel(RedPriestPathway::provoke))
            .description("Provoke the enemy you look at: a mob drops everything to come for you, and anything provoked takes 25% more damage for 10 seconds.")
            .entry("repugnant_aura", ICON + "repugnant_aura", "Repugnant Aura", PROVOKE_SEQUENCE, AURA_COST, 0,
                    viaWheel(RedPriestPathway::repugnantAura))
            .description("Give off an aura that breeds conflict: the mobs around you turn on each other for 10 seconds.");

    static final AbilityWheel PYROMANCY = AbilityWheel.create("conqueror_pyromancy", "Pyromancy")
            .pathway(PATHWAY).radius(RADIUS)
            .selectThenFire().noCooldowns()
            .entry("fire_ravens", ICON + "fire_ravens", "Fire Ravens", RAVENS_SEQUENCE, RAVENS_COST, 0,
                    viaWheel(RedPriestPathway::fireRavens))
            .description("A flock of fire ravens bursts from you and hunts the enemies you can see, turning after them and setting them alight.")
            .entry("dash", ICON + "dash", "Dash", RAVENS_SEQUENCE, DASH_COST, 0, viaWheel(RedPriestPathway::dash))
            .description("Fling yourself the way you look in a streak of fire. No fall damage when you land.")
            .entry("fireball", ICON + "fireball", "Fireball", RAVENS_SEQUENCE, FIREBALL_COST, 0, viaWheel(RedPriestPathway::fireball))
            .description("A fireball flies where you look and bursts on the first enemy or block, throwing back and burning everything near.")
            .entry("compressed_fireball", ICON + "compressed_fireball", "Compressed Fireball", RedPriestPathwayPyromancy.PYROMANIAC,
                    RedPriestPathwayPyromancy.COMPRESS_COST, 0, RedPriestPathwayPyromancy::compressedFireball)
            .description("Press to start compressing flame in your hand, press again to throw it. The longer you compress, the bigger the blast; fully compressed it burns white.")
            .free(RedPriestPathwayPyromancy::isCompressing)
            .entry("fire_infusion", ICON + "fire_infusion", "Fire Infusion", RedPriestPathwayPyromancy.PYROMANIAC,
                    RedPriestPathwayPyromancy.INFUSION_COST, 0, RedPriestPathwayPyromancy::fireInfusion)
            .description("For a while every melee hit leaves a flame inside the enemy. Press again to set them all off at once; the more flames, the bigger the blast.")
            .free(RedPriestPathwayPyromancy::isInfusing)
            .entry("wall_of_fire", ICON + "wall_of_fire", "Wall of Fire", RedPriestPathwayPyromancy.PYROMANIAC,
                    RedPriestPathwayPyromancy.WALL_COST, 0, RedPriestPathwayPyromancy::wallOfFire)
            .description("Two serpents of fire slither to where you aim and close a burning ring around it. Crossing the ring either way burns and throws back.")
            .entry("blazing_spear", ICON + "blazing_spear", "Blazing Spear", RedPriestPathwayPyromancy.PYROMANIAC,
                    RedPriestPathwayPyromancy.SPEAR_COST, 0, RedPriestPathwayPyromancy::blazingSpear)
            .description("Throw a spear of white fire. A hit nails the enemy to the ground and burns it from the inside.")
            .entry("giant_fireball", ICON + "giant_fireball", "Giant Fireball", RedPriestPathwayPyromancy.PYROMANIAC,
                    RedPriestPathwayPyromancy.GIANT_COST, 0, RedPriestPathwayPyromancy::giantFireball)
            .description("Many fireballs pressed into one huge one. It flies slowly and blows up over a wide area.")
            .entry("fire_enchant", ICON + "fire_enchant", "Fire Enchant", RedPriestPathwayPyromancy.PYROMANIAC,
                    RedPriestPathwayPyromancy.ENCHANT_COST, 0, RedPriestPathwayPyromancy::fireEnchant)
            .description("Set your weapon alight: your melee hits burn and deal extra fire damage, far more to the undead and spirits.")
            .entry("flame_bomb", ICON + "flame_bomb", "Flame Bomb", RedPriestPathwayPyromancy.PYROMANIAC,
                    RedPriestPathwayPyromancy.BOMB_COST, 0, RedPriestPathwayPyromancy::flameBomb)
            .description("Throw a bomb of fire that sticks to the enemy or block it hits and goes off after a short fuse.");

    static final AbilityWheel CONSPIRACY = AbilityWheel.create("conqueror_conspiracy", "Conspiracy")
            .pathway(PATHWAY).radius(RADIUS)
            .selectThenFire().noCooldowns()
            .entry("flame_transformation", ICON + "flame_transformation", "Flame Transformation", FLAME_SEQUENCE, FLAME_COST, 0,
                    viaWheel(RedPriestPathway::flameTransformation))
            .description("Become a flame lance and ride it, steering with your look. Sneak to step out. It reaches further as you digest and advance.")
            .entry("misdirection", ICON + "misdirection", "Misdirection", FLAME_SEQUENCE, DECOY_COST, 0,
                    viaWheel(RedPriestPathway::misdirection))
            .description("Vanish, quick and unseen, and leave a figure of flame in your shape that blows up behind you.")
            .entry("cull", ICON + "cull", "Cull", CULL_SEQUENCE, CULL_COST, 0,
                    viaWheel((player, sl) -> cull(player, sl, CULL_WHEEL_MULTIPLIER)))
            .description("A giant scythe reaps the enemy you aim at. Each Cull leaves a mark that makes the next one deadlier, and prey that is badly hurt dies outright.")
            .entry("flame_parry", ICON + "flame_parry", "Flame Parry", RedPriestPathwayConspiracy.CONSPIRER, RedPriestPathwayConspiracy.PARRY_COST, 0,
                    RedPriestPathwayConspiracy::flameParry)
            .description("Raise a guard of fire for a moment: the next blow or shot is caught, and an attacker close by is burned and thrown back.")
            .entry("weakness_investigation", ICON + "weakness_investigation", "Weakness Investigation", RedPriestPathwayConspiracy.CONSPIRER,
                    RedPriestPathwayConspiracy.WEAK_COST, 0, RedPriestPathwayConspiracy::weaknessInvestigation)
            .description(RedPriestPathwayConspiracy::weaknessDescription)
            .entry("splitting_fireball", ICON + "splitting_fireball", "Splitting Fireball", RedPriestPathwayConspiracy.REAPER,
                    RedPriestPathwayConspiracy.SPLIT_COST, 0, RedPriestPathwayConspiracy::splittingFireball)
            .description(player -> "A fireball that bursts into shards when it lands, one for each enemy near"
                    + (player == null ? "; more shards at every Sequence." : ": " + RedPriestPathwayConspiracy.shards(player) + " shards now."));

    static final AbilityWheel IRON = AbilityWheel.create("conqueror_iron", "Iron and Blood")
            .pathway(PATHWAY).radius(RADIUS)
            .selectThenFire().noCooldowns()
            .entry("galvanization", ICON + "galvanization", "Galvanization", GALV_SEQUENCE, GALV_COST, 0,
                    viaWheel(RedPriestPathway::galvanization))
            .description("Iron closes over your body: half damage, close blows rebound on who struck them, and Strength. Press again to take it off.")
            .entry("iron_charge", ICON + "iron_charge", "Iron Charge", GALV_SEQUENCE, IRON_CHARGE_COST, 0,
                    viaWheel(RedPriestPathway::ironCharge))
            .description("Charge the way you face; every enemy you run into is hit hard once and thrown aside.")
            .entry("iron_blood", SPEAR_ICON + "iron_blood", "Iron Blood", GALV_SEQUENCE, IRON_BLOOD_COST, 0,
                    higher(RedPriestPathwayHigher::ironBlood))
            .description("Heal a third of your health and put out the fire in you.")
            .notCopyable()
            .entry("remote_bombardment", ICON + "remote_bombardment", "Remote Bombardment", RedPriestPathwayIron.KNIGHT,
                    RedPriestPathwayIron.BOMBARD_COST, 0, RedPriestPathwayIron::remoteBombardment)
            .description(player -> "Call fire down on a spot far away: a circle glows there for 3 seconds, then a huge fireball falls from the sky. "
                    + (player == null ? "It reaches further at every Sequence." : "Reach now: " + RedPriestPathwayIron.range(player) + " blocks."))
            .entry("flame_sword", ICON + "flame_sword", "Flame Sword in the Ground", RedPriestPathwayIron.KNIGHT, RedPriestPathwayIron.SWORD_COST, 0,
                    RedPriestPathwayIron::flameSword)
            .description("Drive a sword of pale fire into the ground at your feet: rings of flame roll out from it, burning and throwing back everyone they reach.");

    static final AbilityWheel WAR = AbilityWheel.create("conqueror_war", "War")
            .pathway(PATHWAY).radius(RADIUS)
            .selectThenFire().noCooldowns()
            .entry("fog_of_war", ICON + "fog_of_war", "Fog of War", FOG_SEQUENCE, FOG_COST, 0, viaWheel(RedPriestPathway::fogOfWar))
            .description("A dome of fog rolls out from you: enemies in it are blinded, slowed, weakened and hurt more; you are quicker in it. Press again to lift it.")
            .entry("war_banner", ICON + "war_banner", "War Banner", FOG_SEQUENCE, BANNER_COST, 0, viaWheel(RedPriestPathway::warBanner))
            .description("Raise a war banner where you stand: you and your allies near it gain Strength, Resistance and Regeneration, and enemies near it are weakened.")
            .entry("sacrifice_of_war", ICON + "sacrifice_of_war", "Sacrifice to the Essence of War", RedPriestPathwayWar.BISHOP,
                    RedPriestPathwayWar.SACRIFICE_COST, 0, RedPriestPathwayWar::sacrifice)
            .description(RedPriestPathwayWar::sacrificeDescription);

    static final AbilityWheel WEATHER = AbilityWheel.create("conqueror_weather", "Weather")
            .pathway(PATHWAY).radius(RADIUS)
            .sequenceBy(RedPriestPathwayWar::weatherSequence)              // a War Bishop's Sacrifice opens it early
            .selectThenFire().noCooldowns()
            .entry("storm_of_war", SPEAR_ICON + "storm_of_war", "Storm of War", 2, STORM_OF_WAR_COST, 0,
                    higher(RedPriestPathwayHigher::stormOfWar))
            .description("A storm over where you look: lightning strikes everyone in it, then a gale throws them about.")
            .notCopyable()
            .entry("hailstorm", SPEAR_ICON + "hailstorm", "Hailstorm", 2, HAILSTORM_COST, 0, higher(RedPriestPathwayHigher::hailstorm))
            .description("Ice falls over where you look for 4 seconds, battering, slowing and freezing everyone under it.")
            .notCopyable()
            .entry("war_cyclone", SPEAR_ICON + "war_cyclone", "War Cyclone", 2, WAR_CYCLONE_COST, 0, higher(RedPriestPathwayHigher::warCyclone))
            .description("A whirlwind where you look drags enemies in and grinds them for 5 seconds, then flings them away.")
            .notCopyable()
            .entry("lightning_tree", ICON + "lightning_tree", "Lightning Tree", RedPriestPathwayWeather.WARLOCK, RedPriestPathwayWeather.TREE_COST, 0,
                    RedPriestPathwayWeather::lightningTree)
            .description("A colossal bolt joins sky and earth where you aim, a silver-white tree of lightning: its trunk strikes there and a branch strikes every enemy around it.")
            .entry("meteor_shower", ICON + "meteor_shower", "Meteor Shower", RedPriestPathwayWeather.WARLOCK, RedPriestPathwayWeather.METEOR_COST, 0,
                    RedPriestPathwayWeather::meteorShower)
            .description("Stir the weather until the sky burns: meteors rain on a wide area where you aim for a few seconds, falling on the enemies there.")
            .entry("tidal_hurricane", ICON + "tidal_hurricane", "Tidal Hurricane", RedPriestPathwayWeather.WARLOCK, RedPriestPathwayWeather.TIDE_COST, 0,
                    RedPriestPathwayWeather::tidalHurricane)
            .description("A hurricane raises a towering wave that rolls out the way you face, battering, soaking and carrying off everyone in front of it.");

    static final AbilityWheel CONQUEST = AbilityWheel.create("conqueror_conquest", "Conquest")
            .pathway(PATHWAY).radius(112)
            .selectThenFire().noCooldowns()
            .entry("conquest", SPEAR_ICON + "conquest", "Conquest", 1, CONQUEST_COST, 0, higher(RedPriestPathwayHigher::conquest))
            .description("Everyone hostile in sight kneels and loses a quarter of their health; the broken ones serve you for 30 seconds.")
            .notCopyable()
            .entry("banner_of_conquest", SPEAR_ICON + "banner_of_conquest", "Banner of Conquest", 1, BANNER_OF_CONQUEST_COST, 0,
                    higher(RedPriestPathwayHigher::bannerOfConquest))
            .description("Raise a war banner for 20 seconds: you and your allies near it grow stronger and faster, and enemies near it are weakened, slowed and revealed.")
            .notCopyable()
            .entry("subjugation", SPEAR_ICON + "subjugation", "Subjugation", 1, SUBJUGATION_COST, 0, higher(RedPriestPathwayHigher::subjugation))
            .description("Break the one you look at for 40% of its health. A mob left under half serves you for a minute.")
            .notCopyable()
            .entry("crimson_dominion", SPEAR_ICON + "crimson_dominion", "Crimson Dominion", 0, CRIMSON_DOMINION_COST, 0,
                    higher(RedPriestPathwayHigher::crimsonDominion))
            .description("The sky bleeds: burning spears rain on your enemies, and a legion of shadow soldiers rises to fight for you.")
            .notCopyable()
            .entry("spear_of_judgement", SPEAR_ICON + "spear_of_judgement", "Spear of Judgement", 0, SPEAR_OF_JUDGEMENT_COST, 0,
                    higher(RedPriestPathwayHigher::spearOfJudgement))
            .description("Hurl a giant burning spear through everything in a line; it bursts in fire where it lands.")
            .notCopyable()
            .entry("endless_war", SPEAR_ICON + "endless_war", "Endless War", 0, ENDLESS_WAR_COST, 0, higher(RedPriestPathwayHigher::endlessWar))
            .description("For 30 seconds you are stronger and faster, and everyone you kill rises again as your shadow soldier.")
            .notCopyable()
            .entry("puppets_into_soldiers", ICON + "puppets_into_soldiers", "Puppets into Soldiers", RedPriestPathwayConquest.CONQUEROR,
                    RedPriestPathwayConquest.PUPPETS_COST, 0, RedPriestPathwayConquest::puppetsIntoSoldiers)
            .description("Conquer the objects lying around you: each one rises as a soldier that fights for you for a minute, metal ones stronger. With too few, puppets of earth crawl out.")
            .entry("spear_of_destruction", ICON + "spear_of_destruction", "Spear of Destruction", RedPriestPathwayConquest.CONQUEROR,
                    RedPriestPathwayConquest.DESTRUCTION_COST, 0, RedPriestPathwayConquest::spearOfDestruction)
            .description("Cull made whole: hurl a violet spear that wrecks what it hits and the ground around it. Thrown into a weak point you found, it kills.")
            .entry("heaven_piercing_sword", ICON + "heaven_piercing_sword", "Heaven-piercing Sword", RedPriestPathwayConquest.CONQUEROR,
                    RedPriestPathwayConquest.HEAVEN_COST, 0, RedPriestPathwayConquest::heavenPiercingSword)
            .description("The flames in the sky gather into a vortex over where you aim, then fall as a colossal sword of violet fire.")
            .entry("self_sacrifice", ICON + "self_sacrifice", "Self-Sacrifice", RedPriestPathwayConquest.CONQUEROR, RedPriestPathwayConquest.SELF_COST, 0,
                    RedPriestPathwayConquest::selfSacrifice)
            .description("Sacrifice half your blood to war: for 30 seconds you hit far harder and are stronger, tougher and faster. Then you are burned out for a while, and war takes this only every ten minutes.")
            .entry("conquer_the_sealed", ICON + "conquer_the_sealed", "Conquer the Sealed", RedPriestPathwayConquest.RED_PRIEST,
                    RedPriestPathwayConquest.SEALED_COST, 0, RedPriestPathwayConquest::conquerTheSealed)
            .description("Conquer the sealed artifacts you and your allies near carry: for two minutes their downsides stop, while their powers still work.");

    /** Every wheel, key 1 to 7. */
    static final AbilityWheel[] KEYS = {HUNT, PYROMANCY, CONSPIRACY, IRON, WAR, WEATHER, CONQUEST};
}
