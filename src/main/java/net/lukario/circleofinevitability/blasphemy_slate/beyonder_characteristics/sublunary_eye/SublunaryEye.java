package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.sublunary_eye;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.sublunary_eye.SublunaryEyeFx.Status;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Painting;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Territory;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Freeze;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.EffectDuration;
import net.lukario.circleofinevitability.status.Exposed;
import net.lukario.circleofinevitability.status.FallGuard;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Nocturnality;
import net.lukario.circleofinevitability.status.Observation;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * The Sublunary Eye Pathway of Lord of the Mysteries (docs/pathways/sublunary_eye/SUBLUNARY_EYE.md). Every key is a
 * wheel in the Condenser pattern: sneak + key opens the wheel to choose an entry, the key alone fires the last pick.
 * No entry has a cooldown; spirituality and the limits in the plan are the only bounds.
 *
 *   1 Territory  Totem Territory, Borrowed Power (Shaman 9),                        SublunaryEyeTerritory
 *                Ink Servants, Painting World (Pixie 5)
 *   2 Sight      True Sight, Many Angles (Reporter 8), Read Intent (Painter 7)      SublunaryEyeSight
 *   3 Canvas     Riot of Colours, Itching House, Golden Sun (Painter 7),            SublunaryEyeCanvas
 *                Boat in a Storm, Self Portrait, Giant's Fist (Literature Enthusiast 6)
 *   4 Fiction    Painted Mark, Hide in Painting (Painter 7),                        SublunaryEyeFiction
 *                Painted Face, Manifest Knight, Manifest Archer (Literature Enthusiast 6), Fantasy Double (Observer 1)
 *   5 Dimension  Phase, Pixie Wings, Painted Lightning (Pixie 5),                   SublunaryEyeDimension
 *                Dimensional Passage, Hostel, Shadow Form (Visitor 4)
 *   6 Strings    Taut Chord, Resonance, Harmony, Dissonance (String Player 3),      SublunaryEyeStrings
 *                Shadow From Above, Fold Space (Dimensional Shadow 2)
 *   7 Sublunary  Foregone Loss, Foregone Survival, Higher Revival (Observer 1),     SublunaryEyeSublunary
 *                Bloom, Fall Silent, Erase (Sublunary Eye 0)
 *
 * Two rules carry it. Observation (status/Observation): whoever you keep in your crosshair for 2 seconds gains a level,
 * up to 3, and each level does more (it cannot hide, your hits lead it and do more, it cannot teleport). Paintings
 * (combat/Painting): a canvas that takes hold of the enemy who keeps it in view. Both are reusable on their own. The
 * Territory (combat/Territory) is the Shaman's home ground. Every cast's cost goes through costFor (addCostRule for more).
 * Every look and sound is in SublunaryEyeFx (see /sublunaryfx).
 */
public class SublunaryEye {

    public static final String PATHWAY = "Sublunary Eye";

    // =========================
    // The Sequences
    // =========================
    static final int SHAMAN = 9;
    static final int REPORTER = 8;
    static final int PAINTER = 7;
    static final int LITERATURE_ENTHUSIAST = 6;
    static final int PIXIE = 5;
    static final int VISITOR = 4;
    static final int STRING_PLAYER = 3;
    static final int DIMENSIONAL_SHADOW = 2;
    static final int OBSERVER = 1;
    static final int SUBLUNARY_EYE = 0;

    // =========================
    // Observation (docs/pathways/sublunary_eye/SUBLUNARY_EYE.md, "Observation"); the levels themselves are in status/Observation
    // =========================
    static final double OBSERVATION_RANGE = 32.0;            // the crosshair reaches this far
    static final int OBSERVATION_CHECK = 5;                  // ticks between looks
    static final int OBSERVATION_STARE_CUT = 10;             // each level cuts this many ticks off a Painting's stare
    static final int EYES_TICKS = 6000;                      // the eyes over a watched enemy, at most

    // =========================
    // Passives (docs/pathways/sublunary_eye/SUBLUNARY_EYE.md, "Passives"); the once-a-second ones run from SequencePassives
    // =========================
    static final float SPIRIT_SENSE_DARK = 0.5f;            // Spirit Sense (9): night vision where it is this dark...
    static final int SPIRIT_SENSE_REST = 60;                // ...and the chime of something hunting you, at most this often
    static final double HANDS_ATTACK_SPEED = 0.2;           // Reporter's Hands (8): 20% faster attacks (and Speed I)
    static final double PAINTER_EYE_RADIUS = 16.0;          // Painter's Eye (7): others' Paintings and Traps this close
    static final float FICTION_SHORTER = 0.6f;              // Fiction and Reality (6): these effects last 40% shorter
    static final double FEATHER_FALL = -0.15;               // Featherfall (5): sneaking in the air, you fall no faster
    static final double DEMIGOD_HEALTH = 4.0;               // Demigod Body (4): two more hearts...
    static final float DEMIGOD_TELEPORT_ROOT = 0.5f;        // ...and Teleport roots last half as long
    static final double PRAYER_RANGE = 48.0;                // Prayers Heard (3): an ally this close...
    static final float PRAYER_HEALTH = 0.3f;                // ...under this much health prays...
    static final int PRAYER_REST = 200;                     // ...at most this often each
    static final double EYES_OBSERVATION = 2.0;             // Eyes Everywhere (1): Observation builds twice as fast
    static final double SUBLUNARY_SEE = 64.0;               // Sublunary Sight (0): every living thing this close...
    static final double SUBLUNARY_EXPOSE = 32.0;            // ...nothing hidden this close...
    static final float SUBLUNARY_FORESEEN = 0.8f;           // ...and attacks on you do 20% less

    // Territory bonus for the owner standing in it (combat/Territory)
    static final float TERRITORY_COST = 0.85f;              // casts 15% cheaper...
    static final float TERRITORY_COST_EYE = 0.7f;           // ...30% from Sublunary Eye (0)
    static final float TERRITORY_REGEN = 0.3f;              // spirituality back 30% faster

    // =========================
    // Saved on the player
    // =========================
    static final String SENSE_READY = "observer_sense_ready";
    static final String TOLD_PAINTINGS = "observer_painter_eye_told";
    static final String PRAYED = "observer_prayed_until";

    private static final Identifier HANDS_ID = Physique.id("observer_reporter_hands");
    private static final Identifier DEMIGOD_ID = Physique.id("observer_demigod_body");

    // =========================
    // Costs: every wheel entry goes through costFor
    // =========================

    /** A rule that changes what a cast costs: (player, cost, ability key) -> new cost. Once, in a static block. */
    @FunctionalInterface
    public interface CostRule {
        int cost(Player player, int cost, String ability);
    }

    private static final List<CostRule> COST_RULES = new ArrayList<>();
    private static final List<BiConsumer<Player, String>> AFTER_CAST = new ArrayList<>();

    public static void addCostRule(CostRule rule) {
        COST_RULES.add(rule);
    }

    /** Runs after every Sublunary Eye Beyonder cast that went off, with the entry's key. Once, in a static block. */
    public static void addAfterCast(BiConsumer<Player, String> action) {
        AFTER_CAST.add(action);
    }

    /** What a cast of 'cost' costs this player now: every addCostRule in turn. */
    public static int costFor(Player player, int cost, String ability) {
        if (cost <= 0 || Beyonder.isCastingUnbound(player) || !SoulCore.getPathway(player).equals(PATHWAY)) return cost;
        int result = cost;
        for (CostRule rule : COST_RULES) result = Math.max(0, rule.cost(player, result, ability));
        return result;
    }

    /** Pays for a cast that is paid later than the wheel pays (a ritual that finishes). False, with the message, if not. */
    static boolean pay(Player player, int cost, String ability) {
        int due = costFor(player, cost, ability);
        if (due > 0 && !Spells.paySpirituality(player, due)) return false;
        afterCast(player, ability);
        return true;
    }

    public static void afterCast(Player player, String ability) {
        if (Beyonder.isCastingUnbound(player) || !SoulCore.getPathway(player).equals(PATHWAY)) return;
        for (BiConsumer<Player, String> action : AFTER_CAST) action.accept(player, ability);
    }

    // =========================
    // The wheels
    // =========================

    static final AbilityWheel TERRITORY = AbilityWheel.create("observer_territory", "Territory")
            .pathway(PATHWAY).radius(72)
            .selectThenFire().noCooldowns()
            .entry("totem_territory", SublunaryEyeFx.WHEEL_TOTEM_TERRITORY, "Totem Territory",
                    SublunaryEyeTerritory.TOTEM_SEQUENCE, SublunaryEyeTerritory.TOTEM_COST, 0, SublunaryEyeTerritory::totemTerritory)
            .description("Stand still for a 3 second ritual and a watching totem rises: your Territory. Inside it spirituality returns faster, abilities cost less, and enemies that enter are announced and glow for you.")
            .notCopyable()
            .costBy((player, cost) -> costFor(player, cost, "totem_territory"))
            .entry("borrowed_power", SublunaryEyeFx.WHEEL_BORROWED_POWER, "Borrowed Power",
                    SublunaryEyeTerritory.BORROW_SEQUENCE, SublunaryEyeTerritory.BORROW_COST, 0, SublunaryEyeTerritory::borrowedPower)
            .description("Ask what is around you for power. What you look at decides the craft: water lashes, plants snare, open sky brings a gale, other blocks raise spikes. 50% stronger inside your Territory.")
            .costBy((player, cost) -> costFor(player, cost, "borrowed_power"))
            .entry("ink_servants", SublunaryEyeFx.WHEEL_INK_SERVANTS, "Ink Servants",
                    SublunaryEyeTerritory.SERVANT_SEQUENCE, SublunaryEyeTerritory.SERVANT_COST, 0, SublunaryEyeTerritory::inkServants)
            .description("Three servants of ink circle you for 60 seconds and strike the nearest enemy. They reach twice as far in your Territory or Painting World.")
            .costBy((player, cost) -> costFor(player, cost, "ink_servants"))
            .entry("painting_world", SublunaryEyeFx.WHEEL_PAINTING_WORLD, "Painting World",
                    SublunaryEyeTerritory.WORLD_SEQUENCE, SublunaryEyeTerritory.WORLD_COST, 0, SublunaryEyeTerritory::paintingWorld)
            .description(player -> "Open a pocket world where you aim: enemies inside cannot walk out or teleport, and your Paintings take them at once. Cast again from inside to end it."
                    + (player != null && grown(player, DIMENSIONAL_SHADOW)
                    ? " Complete now: enemies cannot hide in it, and you and your allies inside recover spirituality 50% faster." : ""))
            .free(player -> SublunaryEyeTerritory.inWorld(player, player))           // ending it from inside
            .costBy((player, cost) -> costFor(player, cost, "painting_world"))
            .onCast((player, sl, entry) -> afterCast(player, entry.key()));

    static final AbilityWheel SIGHT = AbilityWheel.create("observer_sight", "Sight")
            .pathway(PATHWAY).radius(72)
            .selectThenFire().noCooldowns()
            .entry("true_sight", SublunaryEyeFx.WHEEL_TRUE_SIGHT, "True Sight",
                    SublunaryEyeSight.TRUE_SIGHT_SEQUENCE, SublunaryEyeSight.TRUE_SIGHT_COST, 0, SublunaryEyeSight::trueSight)
            .description("See the true nature of things nearby (only you): hidden enemies are outlined, illusions end on you, strings, links, wards and traps show. Press again to end it.")
            .free(SublunaryEyeSight::isTrueSight)                                     // ending it early
            .costBy((player, cost) -> costFor(player, cost, "true_sight"))
            .entry("many_angles", SublunaryEyeFx.WHEEL_MANY_ANGLES, "Many Angles",
                    SublunaryEyeSight.ANGLES_SEQUENCE, SublunaryEyeSight.ANGLES_COST, 0, SublunaryEyeSight::manyAngles)
            .description("Every living thing nearby glows through walls with a line to what it is looking at (red if it is you), and each enemy shown gains a level of Observation.")
            .costBy((player, cost) -> costFor(player, cost, "many_angles"))
            .entry("read_intent", SublunaryEyeFx.WHEEL_READ_INTENT, "Read Intent",
                    SublunaryEyeSight.READ_SEQUENCE, SublunaryEyeSight.READ_COST, 0, SublunaryEyeSight::readIntent)
            .description("Read what the thing you look at was made to do. An enemy: its Dossier in chat and a level of Observation. A Painting, Trap, Zone, Dome or construct: who made it, what it does and how long it has left.")
            .costBy((player, cost) -> costFor(player, cost, "read_intent"))
            .onCast((player, sl, entry) -> afterCast(player, entry.key()));

    static final AbilityWheel CANVAS = AbilityWheel.create("observer_canvas", "Canvas")
            .pathway(PATHWAY).radius(72)
            .selectThenFire().noCooldowns()
            .entry("riot_of_colours", SublunaryEyeFx.WHEEL_RIOT_OF_COLOURS, "Riot of Colours",
                    SublunaryEyeCanvas.RIOT_SEQUENCE, SublunaryEyeCanvas.RIOT_COST, 0, SublunaryEyeCanvas::riotOfColours)
            .description(player -> "Hang a Painting: whoever looks at it gets Nausea, falters and gains Madness, more every second they keep looking, until they collapse into sleep."
                    + SublunaryEyeGallery.line(player, SublunaryEyeCanvas.RIOT_KIND))
            .free(player -> SublunaryEyeGallery.freeCast(player, SublunaryEyeCanvas.RIOT_KIND))      // folding or unfolding
            .costBy((player, cost) -> costFor(player, cost, "riot_of_colours"))
            .entry("itching_house", SublunaryEyeFx.WHEEL_ITCHING_HOUSE, "Itching House",
                    SublunaryEyeCanvas.ITCHING_SEQUENCE, SublunaryEyeCanvas.ITCHING_COST, 0, SublunaryEyeCanvas::itchingHouse)
            .description(player -> "Hang a Painting: whoever looks at it is struck by irresistible itching, weakened, faltering, slowed and unable to sprint."
                    + SublunaryEyeGallery.line(player, SublunaryEyeCanvas.ITCHING_KIND))
            .free(player -> SublunaryEyeGallery.freeCast(player, SublunaryEyeCanvas.ITCHING_KIND))      // folding or unfolding
            .costBy((player, cost) -> costFor(player, cost, "itching_house"))
            .entry("golden_sun", SublunaryEyeFx.WHEEL_GOLDEN_SUN, "Golden Sun",
                    SublunaryEyeCanvas.SUN_SEQUENCE, SublunaryEyeCanvas.SUN_COST, 0, SublunaryEyeCanvas::goldenSun)
            .description(player -> "A field Painting of a golden sun: allies inside are warmed and cleansed, evil and undead burn and cannot heal, and enemy summons are unmade."
                    + SublunaryEyeGallery.line(player, SublunaryEyeCanvas.SUN_KIND))
            .free(player -> SublunaryEyeGallery.freeCast(player, SublunaryEyeCanvas.SUN_KIND))      // folding or unfolding
            .costBy((player, cost) -> costFor(player, cost, "golden_sun"))
            .entry("boat_in_a_storm", SublunaryEyeFx.WHEEL_BOAT_IN_A_STORM, "Boat in a Storm",
                    SublunaryEyeCanvas.STORM_SEQUENCE, SublunaryEyeCanvas.STORM_COST, 0, SublunaryEyeCanvas::boatInAStorm)
            .description(player -> "A field Painting of a stormy sea: fires go out and allies are fire resistant, while enemies are slowed and shoved back by a wave every second."
                    + SublunaryEyeGallery.line(player, SublunaryEyeCanvas.STORM_KIND))
            .free(player -> SublunaryEyeGallery.freeCast(player, SublunaryEyeCanvas.STORM_KIND))      // folding or unfolding
            .costBy((player, cost) -> costFor(player, cost, "boat_in_a_storm"))
            .entry("self_portrait", SublunaryEyeFx.WHEEL_SELF_PORTRAIT, "Self Portrait",
                    SublunaryEyeCanvas.PORTRAIT_SEQUENCE, SublunaryEyeCanvas.PORTRAIT_COST, 0, SublunaryEyeCanvas::selfPortrait)
            .description(player -> "Hang a portrait of yourself: every ability you cast is repeated from it at half power. Cast again while it hangs to look through it."
                    + SublunaryEyeGallery.line(player, SublunaryEyeCanvas.PORTRAIT_KIND))
            .free(player -> SublunaryEyeCanvas.hasPortrait(player)                    // looking through the one that hangs,
                    || SublunaryEyeGallery.freeCast(player, SublunaryEyeCanvas.PORTRAIT_KIND))  // folding or unfolding
            .notCopyable()
            .costBy((player, cost) -> costFor(player, cost, "self_portrait"))
            .entry("giants_fist", SublunaryEyeFx.WHEEL_GIANTS_FIST, "Giant's Fist",
                    SublunaryEyeCanvas.FIST_SEQUENCE, SublunaryEyeCanvas.FIST_COST, 0, SublunaryEyeCanvas::giantsFist)
            .description(player -> "Hang a Painting of a giant: whoever looks at it is smashed by a huge fist, heavily damaged, made Heavy and rooted."
                    + SublunaryEyeGallery.line(player, SublunaryEyeCanvas.FIST_KIND))
            .free(player -> SublunaryEyeGallery.freeCast(player, SublunaryEyeCanvas.FIST_KIND))      // folding or unfolding
            .costBy((player, cost) -> costFor(player, cost, "giants_fist"))
            .onCast((player, sl, entry) -> afterCast(player, entry.key()));

    static final AbilityWheel FICTION = AbilityWheel.create("observer_fiction", "Fiction")
            .pathway(PATHWAY).radius(72)
            .selectThenFire().noCooldowns()
            .entry("painted_mark", SublunaryEyeFx.WHEEL_PAINTED_MARK, "Painted Mark",
                    SublunaryEyeFiction.MARK_SEQUENCE, SublunaryEyeFiction.MARK_COST, 0, SublunaryEyeFiction::paintedMark)
            .description("Paint a mark on the creature you look at. Cast again while it is marked to drive it: a mob walks where you aim or attacks who you aim at; a player is drawn toward where you aim.")
            .notCopyable()
            .costBy((player, cost) -> costFor(player, SublunaryEyeFiction.markCost(player, cost), "painted_mark"))
            .entry("hide_in_painting", SublunaryEyeFx.WHEEL_HIDE_IN_PAINTING, "Hide in Painting",
                    SublunaryEyeFiction.HIDE_SEQUENCE, SublunaryEyeFiction.HIDE_COST, 0, SublunaryEyeFiction::hideInPainting)
            .description("Step into a canvas on a nearby wall or the ground: hidden and untouchable but held in place, with upkeep. Press again to step out.")
            .free(SublunaryEyeFiction::isHidden)                                      // stepping out
            .notCopyable()
            .costBy((player, cost) -> costFor(player, cost, "hide_in_painting"))
            .entry("painted_face", SublunaryEyeFx.WHEEL_PAINTED_FACE, "Painted Face",
                    SublunaryEyeFiction.FACE_SEQUENCE, SublunaryEyeFiction.FACE_COST, 0, SublunaryEyeFiction::paintedFace)
            .description("Cosmetics from the Painting: you (or the ally you aim at) become Unnoticed (mobs forget you, abilities pass you over), until the disguised one hits something.")
            .costBy((player, cost) -> costFor(player, cost, "painted_face"))
            .entry("manifest_knight", SublunaryEyeFx.WHEEL_MANIFEST_KNIGHT, "Manifest Knight",
                    SublunaryEyeFiction.KNIGHT_SEQUENCE, SublunaryEyeFiction.KNIGHT_COST, 0, SublunaryEyeFiction::manifestKnight)
            .description("Bring an imagined knight of ink and paper into reality: it holds the line in front of you for a while. One at a time.")
            .costBy((player, cost) -> costFor(player, cost, "manifest_knight"))
            .entry("manifest_archer", SublunaryEyeFx.WHEEL_MANIFEST_ARCHER, "Manifest Archer",
                    SublunaryEyeFiction.ARCHER_SEQUENCE, SublunaryEyeFiction.ARCHER_COST, 0, SublunaryEyeFiction::manifestArcher)
            .description("Bring an imagined archer into reality: it shoots your enemies from behind the Knight. Two at a time.")
            .costBy((player, cost) -> costFor(player, cost, "manifest_archer"))
            .entry("fantasy_double", SublunaryEyeFx.WHEEL_FANTASY_DOUBLE, "Fantasy Double",
                    SublunaryEyeFiction.DOUBLE_SEQUENCE, SublunaryEyeFiction.DOUBLE_COST, 0, SublunaryEyeFiction::fantasyDouble)
            .description("A double of you takes your place and every enemy hunts it while you vanish. A fifth of what it takes reaches you.")
            .costBy((player, cost) -> costFor(player, cost, "fantasy_double"))
            .onCast((player, sl, entry) -> afterCast(player, entry.key()));

    static final AbilityWheel DIMENSION = AbilityWheel.create("observer_dimension", "Dimension")
            .pathway(PATHWAY).radius(72)
            .selectThenFire().noCooldowns()
            .entry("phase", SublunaryEyeFx.WHEEL_PHASE, "Phase",
                    SublunaryEyeDimension.PHASE_SEQUENCE, SublunaryEyeDimension.PHASE_COST, 0, SublunaryEyeDimension::phase)
            .description(player -> "Slip between the Spirit World and reality: invisible, untouchable and flying. Any attack, item or cast brings you back. Costs spirituality every second."
                    + (player != null && grown(player, DIMENSIONAL_SHADOW)
                    ? " Phased in your complete Shadow Form (take the form first), you fly through walls." : ""))
            .free(SublunaryEyeDimension::isPhased)                                    // coming back
            .notCopyable()
            .costBy((player, cost) -> SublunaryEyeDimension.phaseCost(player, costFor(player, cost, "phase")))
            .entry("pixie_wings", SublunaryEyeFx.WHEEL_PIXIE_WINGS, "Pixie Wings",
                    SublunaryEyeDimension.WINGS_SEQUENCE, SublunaryEyeDimension.WINGS_COST, 0, SublunaryEyeDimension::pixieWings)
            .description("Dragonfly wings: fly for 60 seconds with no fall damage after. Press again to fold them.")
            .free(SublunaryEyeDimension::hasWings)                                    // folding them
            .costBy((player, cost) -> costFor(player, cost, "pixie_wings"))
            .entry("painted_lightning", SublunaryEyeFx.WHEEL_PAINTED_LIGHTNING, "Painted Lightning",
                    SublunaryEyeDimension.BOLT_SEQUENCE, SublunaryEyeDimension.BOLT_COST, 0, SublunaryEyeDimension::paintedLightning)
            .description("Three bolts painted on your sleeve fly at once: instant, undodgeable, each jumping to a second enemy and holding the ones it hits.")
            .costBy((player, cost) -> costFor(player, cost, "painted_lightning"))
            .entry("dimensional_passage", SublunaryEyeFx.WHEEL_DIMENSIONAL_PASSAGE, "Dimensional Passage",
                    SublunaryEyeDimension.PASSAGE_SEQUENCE, SublunaryEyeDimension.PASSAGE_COST, 0, SublunaryEyeDimension::dimensionalPassage)
            .description("Step through the higher Dimension: through the wall in front of you, or a blink toward where you look.")
            .costBy((player, cost) -> costFor(player, cost, "dimensional_passage"))
            .entry("hostel", SublunaryEyeFx.WHEEL_HOSTEL, "Hostel",
                    SublunaryEyeDimension.HOSTEL_SEQUENCE, SublunaryEyeDimension.HOSTEL_COST, 0, SublunaryEyeDimension::hostel)
            .description("Take a weakened creature (below half health) into the Dimension in your body. With nothing in sight, let the oldest guest out to fight for you.")
            .notCopyable()
            .costBy((player, cost) -> costFor(player, SublunaryEyeDimension.hostelCost(player, cost), "hostel"))
            .entry("shadow_form", SublunaryEyeFx.WHEEL_SHADOW_FORM, "Shadow Form",
                    SublunaryEyeDimension.SHADOW_SEQUENCE, SublunaryEyeDimension.SHADOW_COST, 0, SublunaryEyeDimension::shadowForm)
            .description("Become the Dimensional Shadow: faster and tougher, rising in Ascension (more damage, longer strings). Incomplete forms drive you mad. Press again to end it.")
            .free(SublunaryEyeDimension::inShadowForm)                                // ending it
            .notCopyable()
            .costBy((player, cost) -> costFor(player, SublunaryEyeDimension.shadowCost(player, cost), "shadow_form"))
            .onCast((player, sl, entry) -> afterCast(player, entry.key()));

    static final AbilityWheel STRINGS = AbilityWheel.create("observer_strings", "Strings")
            .pathway(PATHWAY).radius(72)
            .selectThenFire().noCooldowns()
            .entry("taut_chord", SublunaryEyeFx.WHEEL_TAUT_CHORD, "Taut Chord",
                    SublunaryEyeStrings.CHORD_SEQUENCE, SublunaryEyeStrings.CHORD_COST, 0, SublunaryEyeStrings::tautChord)
            .description("Strings to every enemy in sight: pulled together, held, then played for heavy damage.")
            .costBy((player, cost) -> costFor(player, cost, "taut_chord"))
            .entry("resonance", SublunaryEyeFx.WHEEL_RESONANCE, "Resonance",
                    SublunaryEyeStrings.RESONANCE_SEQUENCE, SublunaryEyeStrings.RESONANCE_COST, 0, SublunaryEyeStrings::resonance)
            .description("Pluck one enemy's string: each of your ability hits on it adds a Resonance, and it bursts in a circle with silence at five or when time runs out.")
            .costBy((player, cost) -> costFor(player, cost, "resonance"))
            .entry("harmony", SublunaryEyeFx.WHEEL_HARMONY, "Harmony",
                    SublunaryEyeStrings.HARMONY_SEQUENCE, SublunaryEyeStrings.HARMONY_COST, 0, SublunaryEyeStrings::harmony)
            .description("A chord for your allies: healing and a cleanse, and the next ability each of them casts is free and stronger.")
            .costBy((player, cost) -> costFor(player, cost, "harmony"))
            .entry("dissonance", SublunaryEyeFx.WHEEL_DISSONANCE, "Dissonance",
                    SublunaryEyeStrings.DISSONANCE_SEQUENCE, SublunaryEyeStrings.DISSONANCE_COST, 0, SublunaryEyeStrings::dissonance)
            .description("A broken chord round you: players are silenced, mobs miss and slow down, and the enemy's marionettes and constructs are shaken loose.")
            .costBy((player, cost) -> costFor(player, cost, "dissonance"))
            .entry("shadow_from_above", SublunaryEyeFx.WHEEL_SHADOW_FROM_ABOVE, "Shadow From Above",
                    SublunaryEyeStrings.SHADOW_SEQUENCE, SublunaryEyeStrings.SHADOW_COST, 0, SublunaryEyeStrings::shadowFromAbove)
            .description("A blade of a higher shadow appears inside the enemy you look at, through walls: damage no shield or ward stops. At the ground, blades rise in a circle.")
            .costBy((player, cost) -> costFor(player, cost, "shadow_from_above"))
            .entry("fold_space", SublunaryEyeFx.WHEEL_FOLD_SPACE, "Fold Space",
                    SublunaryEyeStrings.FOLD_SEQUENCE, SublunaryEyeStrings.FOLD_COST, 0, SublunaryEyeStrings::foldSpace)
            .description("Fold the plane: stand beside the enemy or spot you aim at, striking and holding everything along the way.")
            .costBy((player, cost) -> costFor(player, cost, "fold_space"))
            .onCast((player, sl, entry) -> afterCast(player, entry.key()));

    static final AbilityWheel SUBLUNARY = AbilityWheel.create("observer_sublunary", "Sublunary")
            .pathway(PATHWAY).radius(72)
            .selectThenFire().noCooldowns()
            .entry("foregone_loss", SublunaryEyeFx.WHEEL_FOREGONE_LOSS, "Foregone Loss",
                    SublunaryEyeSublunary.LOSS_SEQUENCE, SublunaryEyeSublunary.LOSS_COST, 0, SublunaryEyeSublunary::foregoneLoss)
            .description("Write the ending of an enemy you have Seen Through: it cannot heal and takes more damage, and when the time ends it falls if it is weak enough.")
            .costBy((player, cost) -> costFor(player, cost, "foregone_loss"))
            .entry("foregone_survival", SublunaryEyeFx.WHEEL_FOREGONE_SURVIVAL, "Foregone Survival",
                    SublunaryEyeSublunary.SURVIVAL_SEQUENCE, SublunaryEyeSublunary.SURVIVAL_COST, 0, SublunaryEyeSublunary::foregoneSurvival)
            .description("Write an ally's ending the other way (or your own): cleansed, and the next death does not happen.")
            .costBy((player, cost) -> costFor(player, cost, "foregone_survival"))
            .entry("higher_revival", SublunaryEyeFx.WHEEL_HIGHER_REVIVAL, "Higher Revival",
                    SublunaryEyeSublunary.REVIVAL_SEQUENCE, SublunaryEyeSublunary.REVIVAL_COST, 0, SublunaryEyeSublunary::higherRevival)
            .description("An 8 second ritual hidden in Phase: a ward no dispel can touch. When you would die you return hidden, at your Totem if you have one.")
            .notCopyable()
            .costBy((player, cost) -> costFor(player, cost, "higher_revival"))
            .entry("bloom", SublunaryEyeFx.WHEEL_BLOOM, "Bloom",
                    SublunaryEyeSublunary.BLOOM_SEQUENCE, SublunaryEyeSublunary.BLOOM_COST, 0, SublunaryEyeSublunary::bloom)
            .description("When you see, the flowers bloom: every ally you can see is healed, cleansed, shielded and cannot be silenced, as long as you see them.")
            .costBy((player, cost) -> costFor(player, cost, "bloom"))
            .entry("fall_silent", SublunaryEyeFx.WHEEL_FALL_SILENT, "Fall Silent",
                    SublunaryEyeSublunary.SILENT_SEQUENCE, SublunaryEyeSublunary.SILENT_COST, 0, SublunaryEyeSublunary::fallSilent)
            .description("When you do not see, they fall silent: every enemy out of your sight cannot act or attack. Silent the whole time: erased for a while.")
            .costBy((player, cost) -> costFor(player, cost, "fall_silent"))
            .entry("erase", SublunaryEyeFx.WHEEL_ERASE, "Erase",
                    SublunaryEyeSublunary.ERASE_SEQUENCE, SublunaryEyeSublunary.ERASE_COST, 0, SublunaryEyeSublunary::erase)
            .description("Rub an enemy you have Seen Through out of the world for a while. At nothing: unmake everything the enemy conjured where you aim.")
            .costBy((player, cost) -> costFor(player, cost, "erase"))
            .onCast((player, sl, entry) -> afterCast(player, entry.key()));

    static {
        // the Shaman's Territory: cheaper casts and faster spirituality for its owner standing in it
        Territory.addCostScale(player -> !isSublunaryEye(player, SHAMAN) ? 1.0
                : isSublunaryEye(player, SUBLUNARY_EYE) ? TERRITORY_COST_EYE : TERRITORY_COST);
        Territory.addRegen(player -> isSublunaryEye(player, SHAMAN) ? TERRITORY_REGEN : 0.0);
        // Observation shortens the stare at a Sublunary Eye Beyonder's Painting
        Painting.addStareRule((viewer, hung, ticks) -> hung.kind().startsWith("observer_")
                ? Math.max(0, ticks - OBSERVATION_STARE_CUT * Observation.level(hung.owner(), viewer)) : ticks);
        // Fiction and Reality (6): illusions on you are short
        EffectDuration.addRule((entity, effect) -> entity instanceof Player player && isSublunaryEye(player, LITERATURE_ENTHUSIAST)
                && (effect.is(MobEffects.BLINDNESS) || effect.is(MobEffects.NAUSEA) || effect.is(MobEffects.DARKNESS))
                ? FICTION_SHORTER : 1.0);
        // the eyes over what you watch, and the picture on a watched player's screen
        Observation.addListener(SublunaryEye::observationChanged);
        // what the Self Portrait repeats, and casting ends Hide in Painting
        Casts.addListener((caster, sl, cast) -> {
            SublunaryEyeFiction.castWhileHidden(caster, cast);
            SublunaryEyeCanvas.portraitEcho(caster, sl, cast);
        });
        // Riot of Colours: madness at its height ends in slumber
        Madness.onBreak(SublunaryEyeCanvas::riotBreaks);
        // inside the Painter's own Painting World a Painting is taken at once
        Painting.addStareRule((viewer, hung, ticks) -> hung.kind().startsWith("observer_")
                && SublunaryEyeTerritory.inWorld(hung.owner(), viewer) ? 0 : ticks);
        // Demigod Body (4): Teleport roots last half as long
        Root.addDurationScale((target, restriction) -> restriction == RootRestriction.TELEPORT && target instanceof Player player
                && isSublunaryEye(player, VISITOR) ? DEMIGOD_TELEPORT_ROOT : 1f);
        // Shadow Body (2): nothing holds you in place or freezes you
        Root.addImmunity((entity, restriction) -> (restriction == RootRestriction.MOVE || restriction == RootRestriction.JUMP)
                && entity instanceof Player player && isSublunaryEye(player, DIMENSIONAL_SHADOW));
        Freeze.addImmunity(entity -> entity instanceof Player player && isSublunaryEye(player, DIMENSIONAL_SHADOW));
        // Eyes Everywhere (1): Observation builds twice as fast
        Observation.addSpeed(viewer -> viewer instanceof Player player && isSublunaryEye(player, OBSERVER) ? EYES_OBSERVATION : 1.0);
    }

    // =========================
    // The keys
    // =========================

    /** Key 1: the Territory wheel. */
    public static void sublunaryEyeTerritory(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, SHAMAN)) TERRITORY.press(player);
    }

    /** Key 2: the Sight wheel. */
    public static void sublunaryEyeSight(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, REPORTER)) SIGHT.press(player);
    }

    /** Key 3: the Canvas wheel. */
    public static void sublunaryEyeCanvas(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, PAINTER)) CANVAS.press(player);
    }

    /** Key 4: the Fiction wheel. */
    public static void sublunaryEyeFiction(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, PAINTER)) FICTION.press(player);
    }

    /** Key 5: the Dimension wheel. */
    public static void sublunaryEyeDimension(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, PIXIE)) DIMENSION.press(player);
    }

    /** Key 6: the Strings wheel. */
    public static void sublunaryEyeStrings(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, STRING_PLAYER)) STRINGS.press(player);
    }

    /** Key 7: the Sublunary wheel. */
    public static void sublunaryEyeSublunary(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, OBSERVER)) SUBLUNARY.press(player);
    }

    // =========================
    // Events
    // =========================

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class SublunaryEyeEvents {

        @SubscribeEvent
        public static void onSublunaryEyeTick(TickEvent.PlayerTickEvent.Post event) {
            Player player = event.player();
            if (!(player.level() instanceof ServerLevel sl)) return;
            SublunaryEyeCanvas.itchTick(player);                                     // anyone itching cannot sprint
            if (player.tickCount % 20 == 0) bodyTick(player);
            if (!(player instanceof ServerPlayer viewer) || !SoulCore.getPathway(player).equals(PATHWAY)) return;
            if (player.tickCount % OBSERVATION_CHECK == 0 && grown(player, SHAMAN)) watch(viewer, sl);
            if (isSublunaryEye(player, PIXIE)) featherfall(viewer, sl);
            if (player.tickCount % 10 == 0) SublunaryEyeSight.tick(viewer, sl);
            if (player.tickCount % 20 == 0) SublunaryEyeFiction.tick(viewer, sl);
            if (player.tickCount % 10 == 0) SublunaryEyeFiction.archers(viewer, sl);
            if (player.tickCount % 10 == 0) SublunaryEyeDimension.tick(viewer, sl);
            if (player.tickCount % 10 == 0) sights(viewer, sl);
            if (player.tickCount % 20 == 0) {
                SublunaryEyeStrings.tick(sl);
                SublunaryEyeTerritory.servantsTick(viewer, sl);
                SublunaryEyeTerritory.worldRegen(viewer, sl);
            }
        }

        @SubscribeEvent
        public static void onSublunaryEyeHurt(LivingHurtEvent event) {
            LivingEntity hurt = event.getEntity();
            if (hurt.level().isClientSide()) return;
            SublunaryEyeTerritory.hurt(event);
            SublunaryEyeFiction.hurt(event);
            SublunaryEyeDimension.hurt(event);
            SublunaryEyeStrings.hurt(event);
            foreseen(event);
        }

        @SubscribeEvent
        public static void onSublunaryEyeSwing(AttackEntityEvent event) {
            if (!event.getEntity().level().isClientSide()) SublunaryEyeFiction.swing(event.getEntity());
        }

        /** True Sight: no illusion takes on you. */
        @SubscribeEvent
        public static void onSublunaryEyeEffect(MobEffectEvent.Applicable event) {
            SublunaryEyeSight.effect(event);
        }

        /** Spirit Sense (9): a mob starts hunting you from where you cannot see it. */
        @SubscribeEvent
        public static void onSublunaryEyeTarget(LivingChangeTargetEvent event) {
            if (!(event.getNewTarget() instanceof ServerPlayer hunted) || event.getEntity().level().isClientSide()) return;
            if (!isSublunaryEye(hunted, SHAMAN)) return;
            LivingEntity mob = event.getEntity();
            long now = hunted.level().getGameTime();
            if (hunted.getPersistentData().getLongOr(SENSE_READY, 0L) > now) return;
            Vec3 toMob = mob.position().subtract(hunted.position());
            boolean behind = toMob.horizontalDistanceSqr() > 0.01
                    && Spells.flatLook(hunted).dot(new Vec3(toMob.x, 0, toMob.z).normalize()) < 0.2;
            if (!behind && hunted.hasLineOfSight(mob)) return;
            hunted.getPersistentData().putLong(SENSE_READY, now + SPIRIT_SENSE_REST);
            SublunaryEyeFx.spiritChime(hunted, mob.position());
        }

        @SubscribeEvent
        public static void onSublunaryEyeLogin(PlayerEvent.PlayerLoggedInEvent event) {
            clearState(event.getEntity());
        }

        @SubscribeEvent
        public static void onSublunaryEyeRespawn(PlayerEvent.PlayerRespawnEvent event) {
            clearState(event.getEntity());
        }

        @SubscribeEvent
        public static void onSublunaryEyeLogout(PlayerEvent.PlayerLoggedOutEvent event) {
            Observation.forget(event.getEntity());
            SublunaryEyeFiction.clearState(event.getEntity());
            SublunaryEyeStrings.forget(event.getEntity());
            SublunaryEyeSublunary.clearState(event.getEntity());
            SublunaryEyeTerritory.closeWorld(event.getEntity());
        }
    }

    // =========================
    // Observation
    // =========================

    /** Every OBSERVATION_CHECK ticks: whoever is in the crosshair is being watched. */
    private static void watch(ServerPlayer viewer, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(viewer, sl, OBSERVATION_RANGE);
        if (target == null) {
            Observation.lookAway(viewer);
            return;
        }
        int level = Observation.watch(viewer, target, OBSERVATION_CHECK);
        if (level < Observation.MAX && viewer.tickCount % 10 == 0) SublunaryEyeFx.staring(viewer, target);
    }

    /** A level changed: the eyes over it (for the watcher), the picture on a watched player's screen. */
    private static void observationChanged(LivingEntity viewer, LivingEntity target, int level) {
        if (viewer instanceof ServerPlayer watcher && SoulCore.getPathway(watcher).equals(PATHWAY)) {
            // the eyes stay until the level changes again (a drop is told within a second): no clock of their own
            SublunaryEyeFx.observed(watcher, target, level, EYES_TICKS);
            Integer was = LAST_SHOWN.put(watcher.getUUID() + "|" + target.getUUID(), level);
            if (level > 0 && (was == null || level > was)) SublunaryEyeFx.observationRises(watcher, target, level);
            if (level <= 0) LAST_SHOWN.remove(watcher.getUUID() + "|" + target.getUUID());
        }
        if (target instanceof Player) {
            SublunaryEyeFx.statusEnd(target, Status.WATCHED);
            SublunaryEyeFx.statusEnd(target, Status.STUDIED);
            SublunaryEyeFx.statusEnd(target, Status.SEEN_THROUGH);
            Status status = switch (level) {
                case 1 -> Status.WATCHED;
                case 2 -> Status.STUDIED;
                case 3 -> Status.SEEN_THROUGH;
                default -> null;
            };
            if (status != null) SublunaryEyeFx.status(target, status, Observation.DROP_TICKS);
        }
    }

    private static final java.util.Map<String, Integer> LAST_SHOWN = new java.util.HashMap<>();

    // =========================
    // Passives
    // =========================

    /** Shaman (9), once a second: Spirit Sense. Night vision wherever it is dark. */
    public static void spiritSense(Player player) {
        if (Nocturnality.darkness(player) >= SPIRIT_SENSE_DARK || player.level().getMaxLocalRawBrightness(player.blockPosition()) <= 6) {
            Spells.keepEffect(player, MobEffects.NIGHT_VISION, 0, 400);
        }
    }

    /**
     * Painter (7), once a second: Painter's Eye. Hung Paintings and hidden Traps of others within PAINTER_EYE_RADIUS show
     * for you, and a Painting new to you says who made it and what it does.
     */
    public static void paintersEye(Player player) {
        if (!(player instanceof ServerPlayer viewer) || !(player.level() instanceof ServerLevel sl)) return;
        for (Vec3 trap : net.lukario.circleofinevitability.combat.Trap.hiddenNear(sl, player.position(), PAINTER_EYE_RADIUS)) {
            SublunaryEyeFx.painterEye(viewer, trap);
        }
        String told = player.getPersistentData().getStringOr(TOLD_PAINTINGS, "");
        StringBuilder now = new StringBuilder();
        for (Painting.Hung hung : Painting.near(sl, player.position(), PAINTER_EYE_RADIUS)) {
            if (hung.owner().getUUID().equals(player.getUUID())) continue;
            SublunaryEyeFx.painterEye(viewer, hung.spot());
            now.append(hung.id(), 0, 8).append(',');
            if (!told.contains(hung.id().substring(0, 8))) {
                viewer.sendOverlayMessage(net.minecraft.network.chat.Component.literal(SublunaryEyeCanvas.describe(hung)));
            }
        }
        player.getPersistentData().putString(TOLD_PAINTINGS, now.toString());
    }

    /** Once a second, for every player: Reporter's Hands' faster attacks, Demigod Body's hearts. */
    static void bodyTick(Player player) {
        Physique.keep(player, Attributes.ATTACK_SPEED, HANDS_ID, HANDS_ATTACK_SPEED, AttributeModifier.Operation.ADD_MULTIPLIED_BASE,
                isSublunaryEye(player, REPORTER));
        Physique.keep(player, Attributes.MAX_HEALTH, DEMIGOD_ID, DEMIGOD_HEALTH, AttributeModifier.Operation.ADD_VALUE,
                isSublunaryEye(player, VISITOR));
    }

    /** Pixie (5), every tick: Featherfall. No fall damage, and sneaking in the air you drift down slowly. */
    private static void featherfall(ServerPlayer player, ServerLevel sl) {
        if (player.tickCount % 20 == 0) FallGuard.protect(player, 30);
        if (!player.isShiftKeyDown() || player.onGround() || player.getAbilities().flying || player.isInWater()) return;
        Vec3 motion = player.getDeltaMovement();
        if (motion.y >= FEATHER_FALL) return;
        player.setDeltaMovement(motion.x, FEATHER_FALL, motion.z);
        player.hurtMarked = true;
        player.fallDistance = 0f;
        if (player.tickCount % 2 == 0) SublunaryEyeFx.featherfall(sl, player);
    }

    /** String Player (3), once a second: Prayers Heard. An ally near in need prays, and you see them through walls. */
    public static void prayersHeard(Player player) {
        if (!(player instanceof ServerPlayer viewer) || !(player.level() instanceof ServerLevel sl)) return;
        long now = sl.getGameTime();
        for (LivingEntity ally : Spells.alliesAround(player, sl, player.position(), PRAYER_RANGE)) {
            if (ally == player || !(ally instanceof Player) && !net.lukario.circleofinevitability.status.Marionette.isMarionetteOf(ally, player)) continue;
            if (ally.getHealth() >= ally.getMaxHealth() * PRAYER_HEALTH) continue;
            if (ally.getPersistentData().getLongOr(PRAYED + player.getUUID(), 0L) > now) continue;
            ally.getPersistentData().putLong(PRAYED + player.getUUID(), now + PRAYER_REST);
            SublunaryEyeFx.prayer(viewer, ally);
        }
    }

    /** Every 10 ticks: Eyes Everywhere (1) in the Territory, Sublunary Sight (0) round you. */
    private static void sights(ServerPlayer viewer, ServerLevel sl) {
        if (isSublunaryEye(viewer, SUBLUNARY_EYE)) {
            for (LivingEntity one : Spells.livingAround(viewer, sl, viewer.position(), SUBLUNARY_SEE)) {
                SublunaryEyeFx.sublunarySight(viewer, one);
                if (one.distanceTo(viewer) <= SUBLUNARY_EXPOSE && Spells.isEnemy(viewer, one)) Exposed.apply(one, 25);
            }
            return;
        }
        if (isSublunaryEye(viewer, OBSERVER) && Territory.isOpen(viewer) && Territory.center(viewer) != null) {
            for (LivingEntity one : Spells.livingAround(viewer, sl, Territory.center(viewer), Territory.radius(viewer))) {
                if (Territory.inside(viewer, one)) SublunaryEyeFx.eyesEverywhere(viewer, one);
            }
        }
    }

    /** Sublunary Sight (0): what is aimed at you was foreseen and does less. */
    private static void foreseen(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof Player player) || !isSublunaryEye(player, SUBLUNARY_EYE)) return;
        Entity from = event.getSource().getEntity();
        if (from == null || from == player || !(player.level() instanceof ServerLevel sl)) return;
        event.setAmount(event.getAmount() * SUBLUNARY_FORESEEN);
        SublunaryEyeFx.foreseen(sl, player, from.getBoundingBox().getCenter());
    }

    // =========================
    // Helpers shared by the abilities
    // =========================

    /** True for this Pathway at this Sequence or stronger. */
    public static boolean isSublunaryEye(Player player, int sequence) {
        return SoulCore.getPathway(player).equals(PATHWAY) && Beyonder.hasSequence(player, sequence);
    }

    /** The same for anyone: a player as above, a Beyonder mob of this Pathway by its own Sequence. */
    public static boolean isSublunaryEye(LivingEntity entity, int sequence) {
        if (entity instanceof Player player) return isSublunaryEye(player, sequence);
        return PATHWAY.equals(Beyonders.pathwayOf(entity)) && Beyonder.hasSequence(entity, sequence);
    }

    /** True while casting at that Sequence: their own Pathway, or a stolen cast (no Pathway check). */
    static boolean grown(LivingEntity player, int sequence) {
        return Beyonder.hasSequence(player, sequence);
    }

    /** Has this Pathway (or the check is skipped) and has reached the Sequence the key needs. */
    static boolean ready(Player player, boolean bypassClassCheck, int sequence) {
        if (!bypassClassCheck && !SoulCore.getPathway(player).equals(PATHWAY)) return false;
        return Beyonder.hasSequence(player, sequence);
    }

    /** True while the game time saved under 'key' is still ahead. */
    static boolean isActive(Entity entity, String key) {
        return entity.getPersistentData().getLongOr(key, 0L) > entity.level().getGameTime();
    }

    /** After a relog or a death: nothing of the timed casts is left over. */
    private static void clearState(Player player) {
        player.getPersistentData().remove(SENSE_READY);
        player.getPersistentData().remove(TOLD_PAINTINGS);
        SublunaryEyeTerritory.clearState(player);
        SublunaryEyeSight.clearState(player);
        SublunaryEyeFiction.clearState(player);
        SublunaryEyeDimension.clearState(player);
        SublunaryEyeStrings.forget(player);
        SublunaryEyeSublunary.clearState(player);
        if (!SoulCore.getPathway(player).equals(PATHWAY)) return;
        for (Status status : Status.values()) SublunaryEyeFx.statusEnd(player, status);   // a clock left running before death
    }
}
