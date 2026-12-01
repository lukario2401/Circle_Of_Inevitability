package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pale_emperor;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pale_emperor.PaleEmperorFx.Status;
import net.lukario.circleofinevitability.combat.Fallen;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Appraisal;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Exposed;
import net.lukario.circleofinevitability.status.Legion;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.Pallor;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.Result;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Pale Emperor: the Death Pathway of Lord of the Mysteries (docs/pathways/pale_emperor/PALE_EMPEROR.md). Key 1 is one
 * ability with a normal and a sneak cast; keys 2 to 7 are wheels in the Star Dragon pattern: sneak + key opens the
 * wheel to choose an entry, the key alone fires the last pick. No ability has a cooldown; spirituality, the Legion
 * cap, upkeep, a blood price and the Light are the bounds.
 *
 *   1 Sight         Spirit Vision (Corpse Collector 9), sneak: Eye of Death (Gravedigger 8)     PaleEmperorSight
 *   2 Spirits       Grasping Spirits (8), Illusory Eye, Frost Shadow, Earth Spirit (Spirit       PaleEmperorSpirits
 *                   Medium 7), Goddess of the Lake (Spirit Guide 6), Pale Girl (Gatekeeper 5)
 *   3 The Dead      Resurrection, Language of the Dead, Spirit Swap (6), Withering Wind (Undying 4) PaleEmperorDead
 *   4 Underworld    Door to the Underworld, Internal Underworld + Unleash the Dead, Death Envoy (5), Sealing, PaleEmperorUnderworld
 *                   Spirit Step (4)
 *   5 Body          Zombie Disguise (7), Spirit Body, Reincarnation, Feathered Serpent (4)       PaleEmperorBody
 *   6 Death         Ferryman's Gaze, Hands of the Ferryman, Ferry Across the Styx (Ferryman 3),     PaleEmperorDeath
 *                   Absolute Death, Nation of the Dead, Pale-White Flame, King of the Dead (Consul 2)
 *   7 Pale Emperor  Death Decree, Pale World, Soul Control, Feather Seal, Pale Death (1),           PaleEmperorSovereign
 *                   Eternal Sleep, Endpoint, Cycle of Reincarnation (Death 0)
 *
 * Everything raised or taken joins the Legion (status/Legion): one roster per player, its cap by Sequence (LEGION_CAP).
 * Pallor is status/Pallor. The Door is a combat/Gate. Every look and sound is in PaleEmperorFx (see /paleemperorfx).
 */
public class PaleEmperor {

    public static final String PATHWAY = "Pale Emperor";

    // =========================
    // The Sequences
    // =========================
    static final int CORPSE_COLLECTOR = 9;
    static final int GRAVEDIGGER = 8;
    static final int SPIRIT_MEDIUM = 7;
    static final int SPIRIT_GUIDE = 6;
    static final int GATEKEEPER = 5;
    static final int UNDYING = 4;
    static final int FERRYMAN = 3;
    static final int DEATH_CONSUL = 2;
    static final int PALE_EMPEROR = 1;
    static final int DEATH = 0;

    // =========================
    // The Legion (docs: "The Legion"): its cap by Sequence, 9 to 0; servants' time
    // =========================
    static final int[] LEGION_CAP = {30, 20, 12, 8, 6, 4, 3, 0, 0, 0};
    static final int SERVANT_TICKS = 2400;                  // Resurrection's dead serve 120 s...
    static final int SERVANT_TICKS_UNDYING = 6000;          // ...300 s from Undying (4)
    static final double REBEL_RANGE = 24.0;                 // a higher Death Beyonder this close to a servant...
    static final double REBEL_CHANCE = 0.2;                 // ...turns it on you this often a second, for Legion.REBEL_TICKS

    // =========================
    // Passives (docs: "Passives"); the once-a-second ones also run from SequencePassives
    // =========================
    static final float UNDEAD_KNOWLEDGE = 1.2f;             // Knowledge (9): the undead and spirits take 20% more from you
    static final float DAYLIGHT_COST = 1.25f;               // Aversion to Light (9): casts 25% dearer under open daylight
    static final double PERCEPTION_RANGE = 12.0;            // Spirit Perception (7): no one hides this close
    static final double GATEKEEPER_KNOCKBACK = 0.5;         // Gatekeeper's Senses (5): half knockback (and Resistance I)
    static final int SENSES_REST = 60;                      // the chime at most this often
    static final float UNDYING_PRICE = 0.25f;               // Undying (4): a killing blow costs this share of max spirituality
    static final int UNDYING_REST = 60;                     // at most once every 3 s
    static final float ONE_HEART = 2f;
    static final float DEAD_MAN_WALKING = 0.4f;              // Ferryman (3): this much less physical damage
    static final double ENSLAVE_RANGE = 16.0;               // Death Consul (2): the undead and lesser Death Beyonders this
    static final float ENSLAVE_HURT = 1.25f;                // ...close are slowed and take 25% more from you
    static final double UNDEAD_PEACE = 24.0;                // Death Consul (2): the undead this close cannot attack you
    static final double SOVEREIGN_RANGE = 12.0;             // Pale Emperor (1): who sees you within this gathers Pallor
    static final int SOVEREIGN_EVERY = 80;                  // ...a level this often
    static final int SOVEREIGN_MOST = 3;                    // ...up to this
    static final double SOURCE_RANGE = 24.0;                // Death (0): whatever dies this close feeds you
    static final float SOURCE_REFUND = 0.02f;               // ...this share of max spirituality (a boss SOURCE_BOSS_REFUND)
    static final float SOURCE_BOSS_REFUND = 0.05f;
    static final int SOURCE_KEEP = 1200;                    // ...and its body can be raised this long

    /** Ability hits counted by Appraisal (Eye of Death): a kind nothing is weak to, so only the mark's bonus counts. */
    static final String HIT_KIND = "pale_emperor";

    // =========================
    // Saved on the player
    // =========================
    static final String SENSES_READY = "pale_emperor_senses_ready";
    static final String UNDYING_READY = "pale_emperor_undying_ready";

    private static final Identifier KNOCKBACK_ID = Physique.id("pale_emperor_gatekeeper");

    // =========================
    // The wheels
    // =========================

    static final AbilityWheel SPIRITS = AbilityWheel.create("pale_emperor_spirits", "Spirit Channeling")
            .pathway(PATHWAY).radius(72)
            .selectThenFire().noCooldowns()
            .entry("grasping_spirits", PaleEmperorFx.WHEEL_GRASPING_SPIRITS, "Grasping Spirits",
                    PaleEmperorSpirits.GRASP_SEQUENCE, PaleEmperorSpirits.GRASP_COST, 0, PaleEmperorSpirits::graspingSpirits)
            .description("Nearby spirits seize the enemy you look at: held in place 2 seconds, then slowed. Pale hands rise round it.")
            .entry("illusory_eye", PaleEmperorFx.WHEEL_ILLUSORY_EYE, "Illusory Eye",
                    PaleEmperorSpirits.EYE_SEQUENCE, PaleEmperorSpirits.EYE_COST, 0, PaleEmperorSpirits::illusoryEye)
            .description("A pale eye floats to where you aim and hangs there: everything alive near it glows for you, hidden ones too, and a chime tells you when something new comes.")
            .entry("frost_shadow", PaleEmperorFx.WHEEL_FROST_SHADOW, "Frost Shadow",
                    PaleEmperorSpirits.FROST_SEQUENCE, PaleEmperorSpirits.FROST_COST, 0, PaleEmperorSpirits::frostShadow)
            .description("A frost spirit rises round you: enemies near you are slowed and freeze, ice armor covers you and your hits are a great scythe that sweeps and freezes.")
            .entry("earth_spirit", PaleEmperorFx.WHEEL_EARTH_SPIRIT, "Earth Spirit",
                    PaleEmperorSpirits.EARTH_SEQUENCE, PaleEmperorSpirits.EARTH_COST, 0, PaleEmperorSpirits::earthSpirit)
            .description("Pay with your blood (4 health, never your last): the ground where you aim turns to swamp that slows and stops jumping, and the enemy there is dragged under.")
            .entry("goddess_of_the_lake", PaleEmperorFx.WHEEL_GODDESS_OF_THE_LAKE, "Goddess of the Lake",
                    PaleEmperorSpirits.LAKE_SEQUENCE, PaleEmperorSpirits.LAKE_COST, 0, PaleEmperorSpirits::goddessOfTheLake)
            .description("A foggy lake spreads where you aim: enemies on it are drawn to its middle and slowed, and grow afraid; allies on it lose fear and sleep.")
            .entry("pale_girl", PaleEmperorFx.WHEEL_PALE_GIRL, "Pale Girl",
                    PaleEmperorSpirits.GIRL_SEQUENCE, PaleEmperorSpirits.GIRL_COST, 0, PaleEmperorSpirits::paleGirl)
            .description("A pale girl clings to you, or to the ally you look at: no sleep, fear, silence or blindness takes on them, and whoever strikes them is chilled and slowed.");

    static final AbilityWheel DEAD = AbilityWheel.create("pale_emperor_dead", "The Dead")
            .pathway(PATHWAY).radius(72)
            .selectThenFire().noCooldowns()
            .entry("resurrection", PaleEmperorFx.WHEEL_RESURRECTION, "Resurrection",
                    PaleEmperorDead.RESURRECTION_SEQUENCE, PaleEmperorDead.RESURRECTION_COST, 0, PaleEmperorDead::resurrection)
            .description("The freshest dead near you climb back up and fight for you (700 each, as many as your Legion has room for). With no dead near, one skeleton claws out where you aim, for double.")
            .costBy(PaleEmperorDead::resurrectionCost)
            .entry("language_of_the_dead", PaleEmperorFx.WHEEL_LANGUAGE_OF_THE_DEAD, "Language of the Dead",
                    PaleEmperorDead.LANGUAGE_SEQUENCE, PaleEmperorDead.LANGUAGE_COST, 0, PaleEmperorDead::languageOfTheDead)
            .description("Chant at the one you look at while it stays in sight: a weaker mob's spirit becomes yours and joins the Legion; anything stronger has its spirit half torn out, is held, hurt and silenced.")
            .notCopyable()
            .entry("spirit_swap", PaleEmperorFx.WHEEL_SPIRIT_SWAP, "Spirit Swap",
                    PaleEmperorDead.SWAP_SEQUENCE, PaleEmperorDead.SWAP_COST, 0, PaleEmperorDead::spiritSwap)
            .description("Trade places and spirits with your nearest servant: for a while the next hit meant for you lands on it, and sleep, fear and silence pass to it.")
            .notCopyable()
            .entry("withering_wind", PaleEmperorFx.WHEEL_WITHERING_WIND, "Withering Wind",
                    PaleEmperorDead.WIND_SEQUENCE, PaleEmperorDead.WIND_COST, 0, PaleEmperorDead::witheringWind)
            .description("A cold, silent gust in front of you: everything in it withers and cannot heal; weak mobs and summons crumble like snow.");

    static final AbilityWheel UNDERWORLD = AbilityWheel.create("pale_emperor_underworld", "Underworld")
            .pathway(PATHWAY).radius(72)
            .selectThenFire().noCooldowns()
            .entry("door_to_the_underworld", PaleEmperorFx.WHEEL_DOOR_TO_THE_UNDERWORLD, "Door to the Underworld",
                    PaleEmperorUnderworld.DOOR_SEQUENCE, PaleEmperorUnderworld.DOOR_COST, 0, PaleEmperorUnderworld::doorToTheUnderworld)
            .description("Slam the Door down where you aim: it pulls enemies in. Weak mobs never come back; everything else is spat out with a third of its life gone. From Undying it is a battlefield and a Death Knight climbs out for you.")
            .entry("internal_underworld", PaleEmperorFx.WHEEL_INTERNAL_UNDERWORLD, "Internal Underworld",
                    PaleEmperorUnderworld.INTERNAL_SEQUENCE, PaleEmperorUnderworld.INTERNAL_COST, 0, PaleEmperorUnderworld::internalUnderworld)
            .description("Seal your servants near you inside you, behind the Door in your brow: safe, their time paused. Unleash the Dead lets them out.")
            .notCopyable()
            .entry("unleash_the_dead", PaleEmperorFx.WHEEL_UNLEASH_THE_DEAD, "Unleash the Dead",
                    PaleEmperorUnderworld.INTERNAL_SEQUENCE, 0, 0, PaleEmperorUnderworld::unleashTheDead)
            .description("Throw open the Door in your brow: the servants sealed inside you step out where you aim, as many as your Legion has room for.")
            .notCopyable()
            .entry("death_envoy", PaleEmperorFx.WHEEL_DEATH_ENVOY, "Death Envoy",
                    PaleEmperorUnderworld.ENVOY_SEQUENCE, PaleEmperorUnderworld.ENVOY_COST, 0, PaleEmperorUnderworld::deathEnvoy)
            .description("Your arm turns illusory and reaches the enemy you look at: numbed and weakened while its spirit is torn at and held. One under half health is crushed for far more.")
            .entry("sealing", PaleEmperorFx.WHEEL_SEALING, "Sealing",
                    PaleEmperorUnderworld.SEAL_SEQUENCE, PaleEmperorUnderworld.SEAL_COST, 0, PaleEmperorUnderworld::sealing)
            .description("The Underworld seals the enemy you look at: no abilities and no teleports for 8 seconds, and nothing that cleanses opens it.")
            .entry("spirit_step", PaleEmperorFx.WHEEL_SPIRIT_STEP, "Spirit Step",
                    PaleEmperorUnderworld.STEP_SEQUENCE, PaleEmperorUnderworld.STEP_COST, 0, PaleEmperorUnderworld::spiritStep)
            .description("Cross the Spirit World: through the wall in front of you, or a blink to where you aim, and hidden a moment on the far side.");

    static final AbilityWheel BODY = AbilityWheel.create("pale_emperor_body", "Body of the Dead")
            .pathway(PATHWAY).radius(72)
            .selectThenFire().noCooldowns()
            .entry("zombie_disguise", PaleEmperorFx.WHEEL_ZOMBIE_DISGUISE, "Zombie Disguise",
                    PaleEmperorBody.ZOMBIE_SEQUENCE, PaleEmperorBody.ZOMBIE_COST, 0, PaleEmperorBody::zombieDisguise)
            .description("Wear a zombie's guise: the undead and spirits ignore you, and the cold, rot and withering of the dead do not hurt you. Press again to take it off.")
            .free(player -> PaleEmperorBody.inForm(player, PaleEmperorBody.ZOMBIE_FORM))
            .notCopyable()
            .entry("spirit_body", PaleEmperorFx.WHEEL_SPIRIT_BODY, "Spirit Body",
                    PaleEmperorBody.SPIRIT_SEQUENCE, PaleEmperorBody.SPIRIT_COST, 0, PaleEmperorBody::spiritBody)
            .description("A body between flesh and spirit: far less physical damage, no fall damage, faster, and mobs lose you from a few blocks away. Costs spirituality every second; press again to leave it.")
            .free(player -> PaleEmperorBody.inForm(player, PaleEmperorBody.SPIRIT_FORM))
            .notCopyable()
            .entry("reincarnation", PaleEmperorFx.WHEEL_REINCARNATION, "Reincarnation",
                    PaleEmperorBody.REBIRTH_SEQUENCE, PaleEmperorBody.REBIRTH_COST, 0, PaleEmperorBody::reincarnation)
            .description("A second life waits for 10 minutes: when you would die you rise on the spot, cleansed, with your Legion inside you. Each rising leaves an imprint; too many and it fails.")
            .notCopyable()
            .entry("feathered_serpent", PaleEmperorFx.WHEEL_FEATHERED_SERPENT, "Feathered Serpent",
                    PaleEmperorBody.SERPENT_SEQUENCE, PaleEmperorBody.SERPENT_COST, 0, PaleEmperorBody::featheredSerpent)
            .description("A half-formed Feathered Serpent coils round you: bigger, stronger, tougher, longer reach, and whoever looks at you nearby rots. You are left weak after. Press again to end it.")
            .free(player -> PaleEmperorBody.inForm(player, PaleEmperorBody.SERPENT_FORM))
            .notCopyable();

    static final AbilityWheel DEATH_WHEEL = AbilityWheel.create("pale_emperor_death", "Death")
            .pathway(PATHWAY).radius(80)
            .selectThenFire().noCooldowns()
            .entry("ferrymans_gaze", PaleEmperorFx.WHEEL_FERRYMANS_GAZE, "Ferryman's Gaze",
                    PaleEmperorDeath.GAZE_SEQUENCE, PaleEmperorDeath.GAZE_COST, 0, PaleEmperorDeath::ferrymansGaze)
            .description("Your eyes turn bottomless for 6 seconds: whoever you look at withers, and whoever looks back meets Death's eyes. Weak mobs die; players lose 30% of their health each second.")
            .entry("hands_of_the_ferryman", PaleEmperorFx.WHEEL_HANDS_OF_THE_FERRYMAN, "Hands of the Ferryman",
                    PaleEmperorDeath.HANDS_SEQUENCE, PaleEmperorDeath.HANDS_COST, 0, PaleEmperorDeath::handsOfTheFerryman)
            .description("Touch an enemy and Death comes closer: it rots and cannot heal, and the third touch claims it. Touch an ally or yourself and Death is reversed: healed, cleansed, and your servants that just fell stand up.")
            .entry("ferry_across_the_styx", PaleEmperorFx.WHEEL_FERRY_ACROSS_THE_STYX, "Ferry Across the Styx",
                    PaleEmperorDeath.FERRY_SEQUENCE, PaleEmperorDeath.FERRY_COST, 0, PaleEmperorDeath::ferryAcrossTheStyx)
            .description("A pale boat carries you and up to 6 allies near you to where you aim, hidden on the way. Both shores keep a pool of the Styx that slows enemies and stops their healing.")
            .entry("absolute_death", PaleEmperorFx.WHEEL_ABSOLUTE_DEATH, "Absolute Death",
                    PaleEmperorDeath.ABSOLUTE_SEQUENCE, PaleEmperorDeath.ABSOLUTE_COST, 0, PaleEmperorDeath::absoluteDeath)
            .description("All vitality leaves a sphere where you aim: enemies in it cannot heal, be revived or leave a stand-in, and lose a share of their life each second. The undead and your Legion are spared.")
            .entry("nation_of_the_dead", PaleEmperorFx.WHEEL_NATION_OF_THE_DEAD, "Nation of the Dead",
                    PaleEmperorDeath.NATION_SEQUENCE, PaleEmperorDeath.NATION_COST, 0, PaleEmperorDeath::nationOfTheDead)
            .description("A city of the dead rises round you for 40 seconds: weak mobs in it die and join your Legion (its cap doubled), the rest wither and grow pale, and your servants heal. Press again to end it.")
            .free(PaleEmperorDeath::hasNation)
            .notCopyable()
            .entry("pale_white_flame", PaleEmperorFx.WHEEL_PALE_WHITE_FLAME, "Pale-White Flame",
                    PaleEmperorDeath.FLAME_SEQUENCE, PaleEmperorDeath.FLAME_COST, 0, PaleEmperorDeath::paleWhiteFlame)
            .description("Breathe pale-white flame in a wide cone: heavy damage past wards, rot and Pallor, and a pale fire left burning at its end. Twice as far and wider from the Feathered Serpent's jaws.")
            .entry("king_of_the_dead", PaleEmperorFx.WHEEL_KING_OF_THE_DEAD, "King of the Dead",
                    PaleEmperorDeath.KING_SEQUENCE, PaleEmperorDeath.KING_COST, 0, PaleEmperorDeath::kingOfTheDead)
            .description("Every fresh body near you rises and two Death Knights climb out. For 30 seconds your Legion's cap is doubled, it hits harder, heals, cannot rebel, and the Internal Underworld holds any number.")
            .notCopyable();

    static final AbilityWheel SOVEREIGN = AbilityWheel.create("pale_emperor_sovereign", "Pale Emperor")
            .pathway(PATHWAY).radius(80)
            .selectThenFire().noCooldowns()
            .entry("death_decree", PaleEmperorFx.WHEEL_DEATH_DECREE, "Death Decree",
                    PaleEmperorSovereign.DECREE_SEQUENCE, PaleEmperorSovereign.DECREE_COST, 0, PaleEmperorSovereign::deathDecree)
            .description("Whatever you point at dies: a pale line along your look that nothing on it can dodge. Lesser things die outright; the strong lose most of their life, a boss a fifth.")
            .entry("pale_world", PaleEmperorFx.WHEEL_PALE_WORLD, "Pale World",
                    PaleEmperorSovereign.WORLD_SEQUENCE, PaleEmperorSovereign.WORLD_COST, 0, PaleEmperorSovereign::paleWorld)
            .description("A world without color round you for 20 seconds: enemy zones and domes in it end, enemies grow paler every second until they go dead color, and falls barely hurt. Press again to end it.")
            .free(PaleEmperorSovereign::hasPaleWorld)
            .notCopyable()
            .entry("soul_control", PaleEmperorFx.WHEEL_SOUL_CONTROL, "Soul Control",
                    PaleEmperorSovereign.SOUL_SEQUENCE, PaleEmperorSovereign.SOUL_COST, 0, PaleEmperorSovereign::soulControl)
            .description("Draw out the spirit of the one you look at: a mob becomes yours for 2 minutes; anyone stronger collapses, held and silenced, and loses 40% of its health. Either way it is left in chaos.")
            .entry("feather_seal", PaleEmperorFx.WHEEL_FEATHER_SEAL, "Feather Seal",
                    PaleEmperorSovereign.FEATHER_SEQUENCE, PaleEmperorSovereign.FEATHER_COST, 0, PaleEmperorSovereign::featherSeal)
            .description("A feathered symbol seals up to 3 enemies you can see: held, sealed and in the dark while you stay near, growing paler each second. At dead color the weak die and the strong lose a quarter of their life.")
            .entry("pale_death", PaleEmperorFx.WHEEL_PALE_DEATH, "Pale Death",
                    PaleEmperorSovereign.PALE_DEATH_SEQUENCE, PaleEmperorSovereign.PALE_DEATH_COST, 0, PaleEmperorSovereign::paleDeath)
            .description("Everything borrowed ends: the enemy you look at loses its boons, wards and forms, everything it summoned or controls dies, and its gear wears down.")
            .entry("eternal_sleep", PaleEmperorFx.WHEEL_ETERNAL_SLEEP, "Eternal Sleep",
                    PaleEmperorSovereign.SLEEP_SEQUENCE, PaleEmperorSovereign.SLEEP_COST, 0, PaleEmperorSovereign::eternalSleep)
            .description("Death as a concept: the one you look at loses its wards and everything it made. A mob dies; a player or a boss falls into eternal sleep and is sealed.")
            .entry("endpoint", PaleEmperorFx.WHEEL_ENDPOINT, "Endpoint",
                    PaleEmperorSovereign.ENDPOINT_SEQUENCE, PaleEmperorSovereign.ENDPOINT_COST, 0, PaleEmperorSovereign::endpoint)
            .description("You are where all things end: for 30 seconds enemies round you cannot heal or be revived, and every mob that dies there rises as your servant and gives you spirituality. Press again to end it.")
            .free(PaleEmperorSovereign::hasEndpoint)
            .notCopyable()
            .entry("cycle_of_reincarnation", PaleEmperorFx.WHEEL_CYCLE_OF_REINCARNATION, "Cycle of Reincarnation",
                    PaleEmperorSovereign.CYCLE_SEQUENCE, PaleEmperorSovereign.CYCLE_COST, 0, PaleEmperorSovereign::cycleOfReincarnation)
            .description("For 5 minutes up to 8 allies near you, players and servants, are in your Cycle: one who would die is carried back through the Door at your feet and rises again at half health.")
            .notCopyable();

    static {
        // Aversion to Light (9): you count as undead for every burns-evil-and-undead power, and abilities cost more in
        // open daylight. It eases at Ferryman (3).
        Spells.addEvilCheck(entity -> entity instanceof Player player && isPaleEmperor(player, CORPSE_COLLECTOR)
                && !Beyonder.hasSequence(player, FERRYMAN));
        Spells.addCostScale(player -> isPaleEmperor(player, CORPSE_COLLECTOR) && !Beyonder.hasSequence(player, FERRYMAN)
                && player.level() instanceof ServerLevel sl && Spells.inDaylight(sl, player.blockPosition()) ? DAYLIGHT_COST : 1f);
        // Spirit Affinity (7): natural spirits are on your side
        Spells.addAllyCheck((caster, other) -> other instanceof Vex && isPaleEmperor(caster, SPIRIT_MEDIUM));
        // Spirit Guide (6): the Legion's cap by Sequence
        Legion.addCapRule((owner, cap) -> owner instanceof Player player && SoulCore.getPathway(player).equals(PATHWAY)
                ? Math.max(cap, LEGION_CAP[Math.max(0, Math.min(9, SoulCore.getSequence(player)))]) : cap);
        Legion.addListener(new Legion.Listener() {
            @Override
            public void changed(LivingEntity owner, int count, int cap) {
                if (!(owner instanceof Player player) || !SoulCore.getPathway(player).equals(PATHWAY)) return;
                if (cap <= 0 || count <= 0) PaleEmperorFx.legionCounterHide(player);
                else PaleEmperorFx.legionCounter(player, count, cap);
            }

            @Override
            public void joined(LivingEntity owner, Mob servant) {
                if (servant.level() instanceof ServerLevel sl && isPaleEmperor(owner, SPIRIT_GUIDE)) {
                    PaleEmperorFx.legionJoin(sl, servant);
                    PaleEmperorFx.legionMark(sl, servant, Math.max(40, net.lukario.circleofinevitability.status.Marionette.ticksLeft(servant)),
                            "pe_fx_legion_" + servant.getUUID());
                }
            }

            @Override
            public void rebelled(LivingEntity owner, Mob servant, int ticks) {
                if (servant.level() instanceof ServerLevel sl && isPaleEmperor(owner, SPIRIT_GUIDE)) PaleEmperorFx.legionRebel(sl, servant);
            }
        });
        // Nation of the Dead, King of the Dead and Endpoint double the cap while they hold
        Legion.addCapRule((owner, cap) -> owner instanceof ServerPlayer player && SoulCore.getPathway(player).equals(PATHWAY)
                && (PaleEmperorDeath.hasNation(player) || PaleEmperorDeath.isKing(player) || PaleEmperorSovereign.hasEndpoint(player))
                ? cap * 2 : cap);
        // Rebellion: a Death Beyonder of a higher Sequence near a servant may turn it on you
        Legion.addRebellion((owner, servant) -> rebels(owner, servant) ? REBEL_CHANCE : 0);
        // Pallor's look
        Pallor.addListener(new Pallor.Listener() {
            @Override
            public void changed(LivingEntity entity, int level, int ticks) {
                if (entity.level() instanceof ServerLevel sl) PaleEmperorFx.pallor(sl, entity, level, ticks);
            }

            @Override
            public void dead(LivingEntity entity, int ticks) {
                if (entity.level() instanceof ServerLevel sl) PaleEmperorFx.pallorDead(sl, entity, ticks);
            }

            @Override
            public void ended(LivingEntity entity) {
                PaleEmperorFx.pallorEnd(entity);
            }
        });
        // Source of the Undead (0), King of the Dead: bodies stay raisable for a minute
        Fallen.KEEP_TICKS = Math.max(Fallen.KEEP_TICKS, SOURCE_KEEP);
        PaleEmperorSpirits.rules();
        PaleEmperorDead.rules();
        PaleEmperorUnderworld.rules();
        PaleEmperorBody.rules();
        PaleEmperorSovereign.rules();
    }

    // =========================
    // The keys
    // =========================

    /** Key 1: Spirit Vision; sneaking, Eye of Death. */
    public static void paleEmperorSight(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (!(player instanceof ServerPlayer caster)) return;
        if (player.isShiftKeyDown()) {
            if (ready(player, bypassClassCheck, GRAVEDIGGER)) PaleEmperorSight.eyeOfDeath(caster, sl);
            return;
        }
        if (ready(player, bypassClassCheck, CORPSE_COLLECTOR)) PaleEmperorSight.spiritVision(caster, sl);
    }

    /** Key 2: the Spirit Channeling wheel. */
    public static void paleEmperorSpirits(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, GRAVEDIGGER)) SPIRITS.press(player);
    }

    /** Key 3: the Dead wheel. */
    public static void paleEmperorDead(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, SPIRIT_GUIDE)) DEAD.press(player);
    }

    /** Key 4: the Underworld wheel. */
    public static void paleEmperorUnderworld(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, GATEKEEPER)) UNDERWORLD.press(player);
    }

    /** Key 5: the Body wheel. */
    public static void paleEmperorBody(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, SPIRIT_MEDIUM)) BODY.press(player);
    }

    /** Key 6: the Death wheel. */
    public static void paleEmperorDeath(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, FERRYMAN)) DEATH_WHEEL.press(player);
    }

    /** Key 7: the Pale Emperor wheel. */
    public static void paleEmperorSovereign(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, PALE_EMPEROR)) SOVEREIGN.press(player);
    }

    // =========================
    // Events
    // =========================

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class PaleEmperorEvents {

        @SubscribeEvent
        public static void onPaleEmperorTick(TickEvent.PlayerTickEvent.Post event) {
            Player player = event.player();
            if (!(player.level() instanceof ServerLevel sl)) return;
            if (player.tickCount % 20 == 0) {
                bodyTick(player);
                PaleEmperorSpirits.bearerTick(player, sl);                  // the Pale Girl rides allies too
                PaleEmperorDead.swapTick(player, sl);
                PaleEmperorDeath.kingTick(player);
                if (isPaleEmperor(player, DEATH_CONSUL)) enslavement(player, sl);
                if (isPaleEmperor(player, PALE_EMPEROR) && player.tickCount % SOVEREIGN_EVERY == 0) sovereignOfSpirits(player, sl);
            }
            if (!(player instanceof ServerPlayer viewer) || !SoulCore.getPathway(player).equals(PATHWAY)) return;
            if (player.tickCount % 10 == 0) PaleEmperorSight.tick(viewer, sl);
        }

        @SubscribeEvent
        public static void onPaleEmperorHurt(LivingHurtEvent event) {
            LivingEntity hurt = event.getEntity();
            if (hurt.level().isClientSide()) return;
            knowledge(event);
            gloom(event);
            PaleEmperorSpirits.hurt(event);
            PaleEmperorBody.hurt(event);
            PaleEmperorSovereign.hurt(event);
            deadManWalking(event);
            enslaved(event);
            kingsLegion(event);
        }

        @SubscribeEvent
        public static void onPaleEmperorDeath(LivingDeathEvent event) {
            if (event.getEntity().level().isClientSide()) return;
            PaleEmperorSovereign.died(event);
            sourceOfTheUndead(event);
        }

        /** Undying (4): a killing blow from melee, arrows or a fall leaves one heart, at a price. */
        @SubscribeEvent(priority = Priority.LOW)
        public static void onPaleEmperorDamage(LivingDamageEvent event) {
            undying(event);
        }

        @SubscribeEvent
        public static void onPaleEmperorEffect(MobEffectEvent.Applicable event) {
            LivingEntity entity = event.getEntity();
            if (entity.level().isClientSide()) return;
            // Gloom (9): wither cannot take
            if (entity instanceof Player player && (isPaleEmperor(player, CORPSE_COLLECTOR) && event.getEffectInstance().is(MobEffects.WITHER)
                    || isPaleEmperor(player, FERRYMAN) && event.getEffectInstance().is(MobEffects.POISON))) {
                event.setResult(Result.DENY);
                return;
            }
            if (PaleEmperorSpirits.blocks(entity, event.getEffectInstance())) event.setResult(Result.DENY);
        }

        /** Gloom (9), Zombie Disguise, Gatekeeper's Senses (5). */
        @SubscribeEvent
        public static boolean onPaleEmperorTarget(LivingChangeTargetEvent event) {
            if (!(event.getNewTarget() instanceof Player hunted) || event.getEntity().level().isClientSide()) return false;
            LivingEntity mob = event.getEntity();
            if (isPaleEmperor(hunted, CORPSE_COLLECTOR) && isDead(mob)
                    && (mob.getLastHurtByMob() != hunted || PaleEmperorBody.inForm(hunted, PaleEmperorBody.ZOMBIE_FORM)
                    || isPaleEmperor(hunted, DEATH)                                           // Source of the Undead (0)
                    || isPaleEmperor(hunted, DEATH_CONSUL) && mob.distanceTo(hunted) <= UNDEAD_PEACE)) {   // Enslavement (2)
                return true;                                                    // the dead leave their own alone
            }
            if (hunted instanceof ServerPlayer gatekeeper && isPaleEmperor(hunted, GATEKEEPER)) senses(gatekeeper, mob);
            return false;
        }

        @SubscribeEvent
        public static void onPaleEmperorLogin(PlayerEvent.PlayerLoggedInEvent event) {
            clearState(event.getEntity());
        }

        @SubscribeEvent
        public static void onPaleEmperorRespawn(PlayerEvent.PlayerRespawnEvent event) {
            clearState(event.getEntity());
        }

        @SubscribeEvent
        public static void onPaleEmperorLogout(PlayerEvent.PlayerLoggedOutEvent event) {
            PaleEmperorSight.clearState(event.getEntity());
            PaleEmperorDead.clearState(event.getEntity());
            PaleEmperorDeath.clearState(event.getEntity());
        }
    }

    // =========================
    // Passives
    // =========================

    /** Knowledge (Undead) (9): the undead and spirits take 20% more from a Pale Emperor. */
    private static void knowledge(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof Player player) || !isPaleEmperor(player, CORPSE_COLLECTOR)) return;
        if (isDead(event.getEntity())) event.setAmount(event.getAmount() * UNDEAD_KNOWLEDGE);
    }

    /** Gloom (9): freezing and wither cannot hurt you. */
    private static void gloom(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof Player player) || !isPaleEmperor(player, CORPSE_COLLECTOR)) return;
        DamageSource source = event.getSource();
        if (source.is(DamageTypeTags.IS_FREEZING) || source.is(DamageTypes.WITHER)) event.setAmount(0f);
    }

    /** Spirit Medium (7), once a second: Spirit Perception. No enemy hides within PERCEPTION_RANGE. */
    public static void spiritPerception(Player player) {
        if (!(player.level() instanceof ServerLevel sl)) return;
        for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(PERCEPTION_RANGE),
                e -> e != player && e.isAlive() && e.distanceTo(player) <= PERCEPTION_RANGE)) {
            boolean hiding = Concealment.isHidden(one) || Unnoticed.isUnnoticed(one) || one.hasEffect(MobEffects.INVISIBILITY);
            if (hiding && !Spells.isFriend(player, one)) Exposed.apply(one, 30);
        }
    }

    /** Once a second, for every player: the Gatekeeper's half knockback. */
    static void bodyTick(Player player) {
        Physique.keep(player, Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK_ID, GATEKEEPER_KNOCKBACK,
                AttributeModifier.Operation.ADD_VALUE, isPaleEmperor(player, GATEKEEPER));
    }

    /** Gatekeeper's Senses (5): a mob starts hunting you from where you cannot see it. */
    private static void senses(ServerPlayer hunted, LivingEntity mob) {
        long now = hunted.level().getGameTime();
        if (hunted.getPersistentData().getLongOr(SENSES_READY, 0L) > now) return;
        Vec3 toMob = mob.position().subtract(hunted.position());
        boolean behind = toMob.horizontalDistanceSqr() > 0.01
                && Spells.flatLook(hunted).dot(new Vec3(toMob.x, 0, toMob.z).normalize()) < 0.2;
        if (!behind && hunted.hasLineOfSight(mob)) return;
        hunted.getPersistentData().putLong(SENSES_READY, now + SENSES_REST);
        PaleEmperorFx.huntedChime(hunted, mob.position());
    }

    /**
     * Undying (4): a blow from melee, arrows or a fall that would kill leaves one heart and costs UNDYING_PRICE of max
     * spirituality, at most once every 3 s. Too little spirituality: you die. The void, magic, Purification and /kill
     * are not softened.
     */
    private static void undying(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !isPaleEmperor(player, UNDYING)) return;
        if (event.getAmount() < player.getHealth() + player.getAbsorptionAmount()) return;
        DamageSource source = event.getSource();
        boolean blow = source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_PROJECTILE)
                || source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK) || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO);
        if (!blow || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || Spells.isSpellHit(player)) return;
        long now = player.level().getGameTime();
        if (player.getPersistentData().getLongOr(UNDYING_READY, 0L) > now) return;
        float price = Beyonder.maxSpirituality(player) * UNDYING_PRICE;
        if (SoulCore.getSpirituality(player) < price) return;
        SoulCore.setSpirituality(player, SoulCore.getSpirituality(player) - price);
        player.getPersistentData().putLong(UNDYING_READY, now + UNDYING_REST);
        event.setAmount(Math.max(0f, player.getHealth() + player.getAbsorptionAmount() - ONE_HEART));
        PaleEmperorFx.undying((ServerLevel) player.level(), player);
    }

    /** Dead Man Walking (3): less physical damage; drowning and suffocation cannot hurt (poison does not take). */
    private static void deadManWalking(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof Player player) || !isPaleEmperor(player, FERRYMAN)) return;
        DamageSource source = event.getSource();
        if (source.is(DamageTypes.DROWN) || source.is(DamageTypes.IN_WALL)) {
            event.setAmount(0f);
            return;
        }
        if (PaleEmperorBody.isPhysical(source)) event.setAmount(event.getAmount() * (1f - DEAD_MAN_WALKING));
    }

    /** Enslavement (2): the undead and lesser Death Beyonders take 25% more from a Death Consul. */
    private static void enslaved(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof Player consul) || !isPaleEmperor(consul, DEATH_CONSUL)) return;
        if (isEnslaved(consul, event.getEntity())) event.setAmount(event.getAmount() * ENSLAVE_HURT);
    }

    /** The undead, and Death Pathway Beyonders below Death Consul. */
    private static boolean isEnslaved(Player consul, LivingEntity one) {
        if (one == consul || !Spells.isEnemy(consul, one)) return false;
        if (isDead(one)) return true;
        if (one instanceof Player other) return SoulCore.getPathway(other).equals(PATHWAY) && !Beyonder.hasSequence(other, DEATH_CONSUL);
        return PATHWAY.equals(Beyonders.pathwayOf(one)) && !Beyonder.hasSequence(one, DEATH_CONSUL);
    }

    /** Once a second for a Death Consul: the enslaved near them are slowed. */
    private static void enslavement(Player consul, ServerLevel sl) {
        for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, consul.getBoundingBox().inflate(ENSLAVE_RANGE),
                e -> e.isAlive() && e.distanceTo(consul) <= ENSLAVE_RANGE)) {
            if (isEnslaved(consul, one)) one.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 1, false, false));
        }
    }

    /** King of the Dead: the Legion hits half again as hard. */
    private static void kingsLegion(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof Mob servant) || !Legion.isServant(servant)) return;
        if (!(servant.level() instanceof ServerLevel sl) || Marionette.masterId(servant) == null) return;
        if (sl.getEntity(Marionette.masterId(servant)) instanceof Player owner && PaleEmperorDeath.isKing(owner)) {
            event.setAmount(event.getAmount() * PaleEmperorDeath.KING_HITS);
        }
    }

    /** Sovereign of Spirits (1): whoever sees you nearby slowly drains of color. */
    private static void sovereignOfSpirits(Player emperor, ServerLevel sl) {
        for (LivingEntity one : Spells.enemiesAround(emperor, sl, emperor.position(), SOVEREIGN_RANGE)) {
            if (one.hasLineOfSight(emperor)) Pallor.gather(one, 1, SOVEREIGN_MOST, SOVEREIGN_EVERY + 40);
        }
    }

    /** Source of the Undead (0): whatever dies near you gives back spirituality. */
    private static void sourceOfTheUndead(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel sl)) return;
        for (ServerPlayer death : sl.players()) {
            if (death == dead || !isPaleEmperor(death, DEATH) || death.distanceTo(dead) > SOURCE_RANGE) continue;
            float max = Beyonder.maxSpirituality(death);
            float share = Spells.isBoss(dead) ? SOURCE_BOSS_REFUND : SOURCE_REFUND;
            SoulCore.setSpirituality(death, Math.min(max, SoulCore.getSpirituality(death) + max * share));
        }
    }

    /** Rebellion: a Death Beyonder of a higher Sequence (a lower number) than the owner stands near the servant. */
    private static boolean rebels(LivingEntity owner, Mob servant) {
        if (!(owner instanceof Player master) || !SoulCore.getPathway(master).equals(PATHWAY)) return false;
        if (PaleEmperorDeath.isKing(master)) return false;                             // King of the Dead holds them
        int own = SoulCore.getSequence(master);
        for (Player other : servant.level().players()) {
            if (other == master || other.distanceTo(servant) > REBEL_RANGE || !SoulCore.getPathway(other).equals(PATHWAY)) continue;
            if (SoulCore.getSequence(other) < own && Spells.isEnemy(master, other)) return true;
        }
        return false;
    }

    // =========================
    // Helpers shared by the abilities
    // =========================

    /** True for this Pathway at this Sequence or stronger. */
    public static boolean isPaleEmperor(Player player, int sequence) {
        return SoulCore.getPathway(player).equals(PATHWAY) && Beyonder.hasSequence(player, sequence);
    }

    /** The same for anyone: a player as above, a Beyonder mob of this Pathway by its own Sequence. */
    public static boolean isPaleEmperor(LivingEntity entity, int sequence) {
        if (entity instanceof Player player) return isPaleEmperor(player, sequence);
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

    /** The undead and spirits: what Gloom, Knowledge and the Zombie Disguise know. */
    static boolean isDead(LivingEntity entity) {
        return entity.is(EntityTypeTags.UNDEAD) || entity instanceof Vex;
    }

    /** Spirit Guide (6): every spirit called lasts 50% longer. */
    static int spiritTicks(LivingEntity caster, int ticks) {
        return grown(caster, SPIRIT_GUIDE) ? ticks * 3 / 2 : ticks;
    }

    /** How long a servant raised or called serves. */
    static int servantTicks(LivingEntity caster) {
        return grown(caster, UNDYING) ? SERVANT_TICKS_UNDYING : SERVANT_TICKS;
    }

    /** An ability hit of the Pale Emperor (Eye of Death's mark counts). */
    static void hit(LivingEntity caster, LivingEntity target, float damage) {
        Appraisal.strike(caster, target, damage, HIT_KIND);
    }

    /** The same, past shields and wards (Spells.strikeThrough). */
    static void hitThrough(LivingEntity caster, LivingEntity target, float damage) {
        Appraisal.as(HIT_KIND, () -> Spells.strikeThrough(caster, target, damage));
    }

    /** A raised body stands up: no will, no healing, and it is in the Legion. */
    static void serve(LivingEntity owner, ServerLevel sl, Mob risen, int ticks) {
        NoHeal.apply(risen, ticks);
        PaleEmperorFx.rise(sl, risen);
        Legion.join(owner, risen, 1);
    }

    /** Pays for a cast made outside a wheel. False, with the message, if there is too little. */
    static boolean pay(Player player, int cost) {
        return cost <= 0 || Spells.paySpirituality(player, cost);
    }

    /** After a relog or a death: nothing of the timed casts is left over. */
    private static void clearState(Player player) {
        player.getPersistentData().remove(SENSES_READY);
        player.getPersistentData().remove(UNDYING_READY);
        PaleEmperorSight.clearState(player);
        PaleEmperorDead.clearState(player);
        PaleEmperorDeath.clearState(player);
        if (!SoulCore.getPathway(player).equals(PATHWAY)) return;
        for (Status status : Status.values()) PaleEmperorFx.statusEnd(player, status);   // a clock left running before death
        PaleEmperorFx.legionCounterHide(player);
        PaleEmperorFx.internalUnderworld(player, Legion.stowedSlots(player), 1);
    }
}
