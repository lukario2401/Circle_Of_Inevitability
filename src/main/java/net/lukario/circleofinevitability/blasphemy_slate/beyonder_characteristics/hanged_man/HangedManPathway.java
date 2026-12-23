package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hanged_man;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.lukario.circleofinevitability.status.KeptSouls;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The Hanged Man Pathway seen from its angel (Lord of the Mysteries, Sequence 1), Sequence 9 to 0.
 * The older Hanged Man pathway is the Profane Presbyter (profane_presbyter/). Every key is a wheel: sneak + key
 * chooses an entry, the key alone fires the last pick. No entry has a cooldown (luka asked): spirituality is the only limit.
 *
 *   1 Profane Language   Word of Binding 9, Word of Rot 8, Word of Silence 6, Word of Forgetting 4,   HangedManPathwayLanguage
 *                        Profane Sermon 2, Speak My Name 2
 *   2 Shadow             Shadow Step 8, Shadow Servant 7, Shadow Theft 5, Enter the Shadow World 3,  HangedManPathwayShadow
 *                        Shadow of the Sun 1
 *   3 Degeneration       Rebellious Flesh 7, Turncoat Servants 5, Traitor Weapon 4, Backlash 3,     HangedManPathwayDegeneration
 *                        Mass Degeneration 1
 *   4 Sin and Sacrifice  Bear the Sin 6, Blood Sacrifice 5, Scapegoat 3, Sin Returned 2,             HangedManPathwaySin
 *                        Sacrifice for Hope 0
 *   5 Depraved Dependents Release Dependent 5, Command 5, Devour Dependent 4, Recall 4,             HangedManPathwayDependents
 *                        Release All 1 (souls of the killed, status/KeptSouls)
 *   6 Ocean of Darkness  Sea of Darkness 2, Drowning Dark 1, Return the Swallowed 1                   HangedManPathwayOcean
 *   7 Fallen Angel       Dark Angel Form 1, Awaken Depravity 0, Monsters of Darkness 0,               HangedManPathwayFallen
 *                        Divine Grazing 0, Grazed Power 0
 *
 * To add an ability: write its cast in the key's class (it returns AbilityWheel.Result), add an .entry(...) with a
 * .description(...) to the wheel below, and draw its icon in tools/model_gen/dark_angel/icons.py. Reusable parts
 * live outside: status/Betrayal (a servant or weapon turns on its owner), status/SinBond (bearing another's hits),
 * status/KeptSouls (souls kept by kind, called back as servants), status/Madness, status/Phase. Looks and sounds: HangedManPathwayFx. Numbers: the top of each key's class.
 * Design: docs/pathways/hanged_man/HANGED_MAN.md.
 */
public class HangedManPathway {

    public static final String PATHWAY = "Hanged Man";

    // =========================
    // The Sequences (the Hanged Man pathway's names)
    // =========================
    static final int SECRETS_SUPPLIANT = 9;
    static final int LISTENER = 8;
    static final int SHADOW_ASCETIC = 7;
    static final int ROSE_BISHOP = 6;
    static final int SHEPHERD = 5;
    static final int BLACK_KNIGHT = 4;
    static final int TRINITY_TEMPLAR = 3;
    static final int PROFANE_PRESBYTER = 2;
    static final int DARK_ANGEL = 1;
    static final int HANGED_MAN = 0;

    /** Every Sequence past the one an ability unlocks at makes its damage this much stronger. */
    static final float GROWTH_PER_SEQUENCE = 0.15f;

    // =========================
    // The wheels
    // =========================

    static final AbilityWheel LANGUAGE = wheel("dark_angel_language", "Profane Language")
            .entry("word_of_binding", HangedManPathwayFx.WHEEL + "word_of_binding", "Word of Binding",
                    HangedManPathwayLanguage.BINDING_SEQUENCE, HangedManPathwayLanguage.BINDING_COST, HangedManPathwayLanguage.BINDING_COOLDOWN, HangedManPathwayLanguage::wordOfBinding)
            .description("Speak a profane word at the enemy you look at: it cannot move or jump for 2 seconds and is hurt a little.")
            .entry("word_of_rot", HangedManPathwayFx.WHEEL + "word_of_rot", "Word of Rot",
                    HangedManPathwayLanguage.ROT_SEQUENCE, HangedManPathwayLanguage.ROT_COST, HangedManPathwayLanguage.ROT_COOLDOWN, HangedManPathwayLanguage::wordOfRot)
            .description("Its armor rots: every piece loses durability, and it takes 20% more damage for 8 seconds.")
            .entry("word_of_silence", HangedManPathwayFx.WHEEL + "word_of_silence", "Word of Silence",
                    HangedManPathwayLanguage.SILENCE_SEQUENCE, HangedManPathwayLanguage.SILENCE_COST, HangedManPathwayLanguage.SILENCE_COOLDOWN, HangedManPathwayLanguage::wordOfSilence)
            .description("Take its voice: for 4 seconds it cannot cast abilities, and a mob cannot use its own.")
            .entry("word_of_forgetting", HangedManPathwayFx.WHEEL + "word_of_forgetting", "Word of Forgetting",
                    HangedManPathwayLanguage.FORGET_SEQUENCE, HangedManPathwayLanguage.FORGET_COST, HangedManPathwayLanguage.FORGET_COOLDOWN, HangedManPathwayLanguage::wordOfForgetting)
            .description("A mob forgets you for 10 seconds and wanders off. A player is blinded and sick for 5 seconds.")
            .entry("profane_sermon", HangedManPathwayFx.WHEEL + "profane_sermon", "Profane Sermon",
                    HangedManPathwayLanguage.SERMON_SEQUENCE, HangedManPathwayLanguage.SERMON_COST, HangedManPathwayLanguage.SERMON_COOLDOWN, HangedManPathwayLanguage::profaneSermon)
            .description("Preach in front of you: everyone in the cone is hurt, plunged into darkness and pushed toward madness, and half the damage heals you.")
            .entry("speak_my_name", HangedManPathwayFx.WHEEL + "speak_my_name", "Speak My Name",
                    HangedManPathwayLanguage.NAME_SEQUENCE, HangedManPathwayLanguage.NAME_COST, HangedManPathwayLanguage.NAME_COOLDOWN, HangedManPathwayLanguage::speakMyName)
            .description("For 20 seconds every Hanged Man power you use makes all your damage 5% stronger, up to 50%.");

    static final AbilityWheel SHADOW = wheel("dark_angel_shadow", "Shadow")
            .entry("shadow_step", HangedManPathwayFx.WHEEL + "shadow_step", "Shadow Step",
                    HangedManPathwayShadow.STEP_SEQUENCE, HangedManPathwayShadow.STEP_COST, HangedManPathwayShadow.STEP_COOLDOWN, HangedManPathwayShadow::shadowStep)
            .description("Sink into the shadow of the enemy you look at and rise behind it, unseen for a moment.")
            .entry("shadow_servant", HangedManPathwayFx.WHEEL + "shadow_servant", "Shadow Servant",
                    HangedManPathwayShadow.SERVANT_SEQUENCE, HangedManPathwayShadow.SERVANT_COST, HangedManPathwayShadow.SERVANT_COOLDOWN, HangedManPathwayShadow::shadowServant)
            .description("Your shadow peels away and fights beside you for 20 seconds: it flies to the nearest enemy within 10 blocks, claws it and flies back.")
            .entry("shadow_theft", HangedManPathwayFx.WHEEL + "shadow_theft", "Shadow Theft",
                    HangedManPathwayShadow.THEFT_SEQUENCE, HangedManPathwayShadow.THEFT_COST, HangedManPathwayShadow.THEFT_COOLDOWN, HangedManPathwayShadow::shadowTheft)
            .description("Tear out the shadow of the enemy you look at for 10 seconds: it is weakened, glows, takes 25% more damage, and its torn shadow claws it every second.")
            .entry("enter_the_shadow_world", HangedManPathwayFx.WHEEL + "enter_the_shadow_world", "Shadow World",
                    HangedManPathwayShadow.WORLD_SEQUENCE, HangedManPathwayShadow.WORLD_COST, HangedManPathwayShadow.WORLD_COOLDOWN, HangedManPathwayShadow::enterTheShadowWorld)
            .description("Step into the Shadow World for 10 seconds: unseen, untouchable and fast, and every enemy near you glows. Striking or picking it again brings you out, and your next hit does double damage.")
            .free(HangedManPathwayShadow::inShadowWorld)
            .notCopyable()
            .entry("shadow_of_the_sun", HangedManPathwayFx.WHEEL + "shadow_of_the_sun", "Shadow of the Sun",
                    HangedManPathwayShadow.SUN_SEQUENCE, HangedManPathwayShadow.SUN_COST, HangedManPathwayShadow.SUN_COOLDOWN, HangedManPathwayShadow::shadowOfTheSun)
            .description("Become the Shadow of the Sun for 15 seconds: every bad effect on you is cleansed and no new one takes, enemies near you are swallowed by darkness, and you heal out of the sunlight.");

    static final AbilityWheel DEGENERATION = wheel("dark_angel_degeneration", "Degeneration")
            .entry("rebellious_flesh", HangedManPathwayFx.WHEEL + "rebellious_flesh", "Rebellious Flesh",
                    HangedManPathwayDegeneration.FLESH_SEQUENCE, HangedManPathwayDegeneration.FLESH_COST, HangedManPathwayDegeneration.FLESH_COOLDOWN, HangedManPathwayDegeneration::rebelliousFlesh)
            .description("The body of the enemy you look at turns on itself: for 8 seconds it is hurt every second by its own strength.")
            .entry("turncoat_servants", HangedManPathwayFx.WHEEL + "turncoat_servants", "Turncoat Servants",
                    HangedManPathwayDegeneration.TURNCOAT_SEQUENCE, HangedManPathwayDegeneration.TURNCOAT_COST, HangedManPathwayDegeneration.TURNCOAT_COOLDOWN, HangedManPathwayDegeneration::turncoatServants)
            .description("Tamed and summoned creatures around where you look turn on their own masters for 15 seconds. Yours and your friends' are left alone.")
            .entry("traitor_weapon", HangedManPathwayFx.WHEEL + "traitor_weapon", "Traitor Weapon",
                    HangedManPathwayDegeneration.WEAPON_SEQUENCE, HangedManPathwayDegeneration.WEAPON_COST, HangedManPathwayDegeneration.WEAPON_COOLDOWN, HangedManPathwayDegeneration::traitorWeapon)
            .description("The weapon of the enemy you look at betrays it: its next 3 blows within 10 seconds hurt itself instead.")
            .entry("backlash", HangedManPathwayFx.WHEEL + "backlash", "Backlash",
                    HangedManPathwayDegeneration.BACKLASH_SEQUENCE, HangedManPathwayDegeneration.BACKLASH_COST, HangedManPathwayDegeneration.BACKLASH_COOLDOWN, HangedManPathwayDegeneration::backlash)
            .description("For 15 seconds a ward waits on you: the next attack or ability that hits you degenerates and lands on whoever used it, half again as strong.")
            .entry("mass_degeneration", HangedManPathwayFx.WHEEL + "mass_degeneration", "Mass Degeneration",
                    HangedManPathwayDegeneration.MASS_SEQUENCE, HangedManPathwayDegeneration.MASS_COST, HangedManPathwayDegeneration.MASS_COOLDOWN, HangedManPathwayDegeneration::massDegeneration)
            .description("Every enemy within 20 blocks degenerates for 10 seconds: mobs fight each other, servants turn on their masters, and players go mad and sick.");

    static final AbilityWheel SIN = wheel("dark_angel_sin", "Sin and Sacrifice")
            .entry("bear_the_sin", HangedManPathwayFx.WHEEL + "bear_the_sin", "Bear the Sin",
                    HangedManPathwaySin.BEAR_SEQUENCE, HangedManPathwaySin.BEAR_COST, HangedManPathwaySin.BEAR_COOLDOWN, HangedManPathwaySin::bearTheSin)
            .description("Bind yourself to the ally you look at for 20 seconds: every hit meant for them lands on you instead, and you have Resistance I. What you suffer is kept as sin.")
            .entry("blood_sacrifice", HangedManPathwayFx.WHEEL + "blood_sacrifice", "Blood Sacrifice",
                    HangedManPathwaySin.BLOOD_SEQUENCE, 0, HangedManPathwaySin.BLOOD_COOLDOWN, HangedManPathwaySin::bloodSacrifice)
            .description("Give up 30% of your health (never your last hearts): Strength II for 15 seconds and a fifth of your spirituality back.")
            .entry("scapegoat", HangedManPathwayFx.WHEEL + "scapegoat", "Scapegoat",
                    HangedManPathwaySin.GOAT_SEQUENCE, HangedManPathwaySin.GOAT_COST, HangedManPathwaySin.GOAT_COOLDOWN, HangedManPathwaySin::scapegoat)
            .description("Mark the enemy you look at for 30 seconds: the next hit that would kill you lands on it instead, past every defense.")
            .entry("sin_returned", HangedManPathwayFx.WHEEL + "sin_returned", "Sin Returned",
                    HangedManPathwaySin.RETURN_SEQUENCE, HangedManPathwaySin.RETURN_COST, HangedManPathwaySin.RETURN_COOLDOWN, HangedManPathwaySin::sinReturned)
            .description("Release every sin you have borne as one blast around you: the more you suffered while bearing sins, the harder it hits.")
            .entry("sacrifice_for_hope", HangedManPathwayFx.WHEEL + "sacrifice_for_hope", "Sacrifice for Hope",
                    HangedManPathwaySin.HOPE_SEQUENCE, HangedManPathwaySin.HOPE_COST, HangedManPathwaySin.HOPE_COOLDOWN, HangedManPathwaySin::sacrificeForHope)
            .description("Fall to one heart: every ally within 16 blocks is fully healed and cleansed, and every enemy there loses the health you gave up, past every defense.")
            .notCopyable();

    static final AbilityWheel DEPENDENTS = wheel("dark_angel_dependents", "Depraved Dependents")
            .entry("release_dependent", HangedManPathwayFx.WHEEL + "release_dependent", "Release Dependent",
                    HangedManPathwayDependents.RELEASE_SEQUENCE, HangedManPathwayDependents.RELEASE_COST, HangedManPathwayDependents.RELEASE_COOLDOWN, HangedManPathwayDependents::releaseDependent)
            .description(player -> "Call the newest soul you keep out where you aim, as a Depraved Dependent: a dark copy of the creature that died, with its powers, obeying you for 60 seconds. "
                    + (player == null ? "Every creature you kill leaves a soul."
                    : "You keep " + KeptSouls.count(player, HangedManPathwayDependents.STORE) + " of " + HangedManPathwayDependents.cap(player) + " souls; every creature you kill leaves one."))
            .entry("command", HangedManPathwayFx.WHEEL + "command", "Command",
                    HangedManPathwayDependents.COMMAND_SEQUENCE, HangedManPathwayDependents.COMMAND_COST, HangedManPathwayDependents.COMMAND_COOLDOWN, HangedManPathwayDependents::command)
            .description("Every Dependent of yours goes after the enemy you look at.")
            .entry("devour_dependent", HangedManPathwayFx.WHEEL + "devour_dependent", "Devour Dependent",
                    HangedManPathwayDependents.DEVOUR_SEQUENCE, 0, HangedManPathwayDependents.DEVOUR_COOLDOWN, HangedManPathwayDependents::devourDependent)
            .description("Eat your nearest Dependent: you heal by the health it had and get a tenth of your spirituality back. Its soul is gone.")
            .notCopyable()
            .entry("recall", HangedManPathwayFx.WHEEL + "recall", "Recall",
                    HangedManPathwayDependents.RECALL_SEQUENCE, 0, HangedManPathwayDependents.RECALL_COOLDOWN, HangedManPathwayDependents::recall)
            .description("Take every Dependent back into you: their souls are kept again for later.")
            .notCopyable()
            .entry("release_all", HangedManPathwayFx.WHEEL + "release_all", "Release All",
                    HangedManPathwayDependents.ALL_SEQUENCE, HangedManPathwayDependents.ALL_COST, HangedManPathwayDependents.ALL_COOLDOWN, HangedManPathwayDependents::releaseAll)
            .description("Every soul you keep comes out at once around you as a Depraved Dependent.")
            .notCopyable();

    static final AbilityWheel OCEAN = wheel("dark_angel_ocean", "Ocean of Darkness")
            .entry("sea_of_darkness", HangedManPathwayFx.WHEEL + "sea_of_darkness", "Sea of Darkness",
                    HangedManPathwayOcean.SEA_SEQUENCE, HangedManPathwayOcean.SEA_COST, HangedManPathwayOcean.SEA_COOLDOWN, HangedManPathwayOcean::seaOfDarkness)
            .description("Flood the ground where you aim with deep darkness for 15 seconds: arrows and shots fired into it are swallowed, and enemies inside are blinded, slowed, weakened and lose their targets.")
            .entry("drowning_dark", HangedManPathwayFx.WHEEL + "drowning_dark", "Drowning Dark",
                    HangedManPathwayOcean.DROWN_SEQUENCE, HangedManPathwayOcean.DROWN_COST, HangedManPathwayOcean.DROWN_COOLDOWN, HangedManPathwayOcean::drowningDark)
            .description("Enemies in your Sea of Darkness sink and choke for 5 seconds: dragged down, unable to jump, hurt every second.")
            .entry("return_the_swallowed", HangedManPathwayFx.WHEEL + "return_the_swallowed", "Return the Swallowed",
                    HangedManPathwayOcean.RETURN_SEQUENCE, HangedManPathwayOcean.RETURN_COST, HangedManPathwayOcean.RETURN_COOLDOWN, HangedManPathwayOcean::returnTheSwallowed)
            .description(player -> "Everything the sea swallowed is fired back at the nearest enemies, one dark bolt each"
                    + (player == null ? "." : " (it holds " + HangedManPathwayOcean.swallowed(player) + " now)."));

    static final AbilityWheel FALLEN = wheel("dark_angel_fallen", "Fallen Angel")
            .entry("dark_angel_form", HangedManPathwayFx.WHEEL + "dark_angel_form", "Dark Angel Form",
                    HangedManPathwayFallen.FORM_SEQUENCE, HangedManPathwayFallen.FORM_COST, HangedManPathwayFallen.FORM_COOLDOWN, HangedManPathwayFallen::darkAngelForm)
            .description("Spread black wings for 60 seconds: you fly, shadow armor takes 30% off every hit, and enemies within 8 blocks lose their good effects every second. Pick it again to end it, free.")
            .free(HangedManPathwayFallen::inForm)
            .notCopyable()
            .entry("awaken_depravity", HangedManPathwayFx.WHEEL + "awaken_depravity", "Awaken Depravity",
                    HangedManPathwayFallen.DEPRAVITY_SEQUENCE, HangedManPathwayFallen.DEPRAVITY_COST, HangedManPathwayFallen.DEPRAVITY_COOLDOWN, HangedManPathwayFallen::awakenDepravity)
            .description("Wake the depravity in everything within 48 blocks: mobs turn on each other, players are struck by three random curses, and all go toward madness.")
            .entry("monsters_of_darkness", HangedManPathwayFx.WHEEL + "monsters_of_darkness", "Dark Monsters",
                    HangedManPathwayFallen.MONSTERS_SEQUENCE, HangedManPathwayFallen.MONSTERS_COST, HangedManPathwayFallen.MONSTERS_COOLDOWN, HangedManPathwayFallen::monstersOfDarkness)
            .description("Four monsters climb out of the darkness and fight for you for 60 seconds. One that falls rises again beside you 10 seconds later.")
            .entry("divine_grazing", HangedManPathwayFx.WHEEL + "divine_grazing", "Divine Grazing",
                    HangedManPathwayFallen.GRAZING_SEQUENCE, HangedManPathwayFallen.GRAZING_COST, HangedManPathwayFallen.GRAZING_COOLDOWN, HangedManPathwayFallen::divineGrazing)
            .description("Tear one ability out of the living Beyonder you look at, wounding it. You keep it until you graze another (or die); Grazed Power casts it.")
            .notCopyable()
            .entry("grazed_power", HangedManPathwayFx.WHEEL + "grazed_power", "Grazed Power",
                    HangedManPathwayFallen.GRAZING_SEQUENCE, 0, HangedManPathwayFallen.GRAZED_COOLDOWN, HangedManPathwayFallen::grazedPower)
            .description(player -> {
                var grazed = player == null ? null : HangedManPathwayFallen.grazed(player);
                return "Cast the ability you took with Divine Grazing at its full power, for its own cost"
                        + (player == null ? "." : grazed == null ? " (you hold none yet)." : " (now: " + grazed.name() + ", " + grazed.pathway() + ").");
            })
            .notCopyable();

    // every Profane Presbyter ability too: its key N in wheel N (see HangedManPathwayPresbyter)
    static {
        AbilityWheel[] wheels = {LANGUAGE, SHADOW, DEGENERATION, SIN, DEPENDENTS, OCEAN, FALLEN};
        for (int key = 1; key <= 7; key++) HangedManPathwayPresbyter.add(wheels[key - 1], key);
    }

    private static AbilityWheel wheel(String id, String title) {
        return AbilityWheel.create(id, title).pathway(PATHWAY).radius(72).selectThenFire().noCooldowns()
                .onCast(HangedManPathwayLanguage::named);
    }

    // =========================
    // The keys
    // =========================

    /** Key 1: the Profane Language wheel. */
    public static void hangedManPathwayLanguage(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, SECRETS_SUPPLIANT)) LANGUAGE.press(player);
    }

    /** Key 2: the Shadow wheel. */
    public static void hangedManPathwayShadow(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, LISTENER)) SHADOW.press(player);
    }

    /** Key 3: the Degeneration wheel. */
    public static void hangedManPathwayDegeneration(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, SHADOW_ASCETIC)) DEGENERATION.press(player);
    }

    /** Key 4: the Sin and Sacrifice wheel. */
    public static void hangedManPathwaySin(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, ROSE_BISHOP)) SIN.press(player);
    }

    /** Key 5: the Depraved Dependents wheel. */
    public static void hangedManPathwayDependents(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, SHEPHERD)) DEPENDENTS.press(player);
    }

    /** Key 6: the Ocean of Darkness wheel. */
    public static void hangedManPathwayOcean(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, BLACK_KNIGHT)) OCEAN.press(player);       // Cull of Spiritual Flesh is Sequence 4
    }

    /** Key 7: the Fallen Angel wheel. */
    public static void hangedManPathwayFallen(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, TRINITY_TEMPLAR)) FALLEN.press(player);   // Presbyter's Degeneration is Sequence 3
    }

    // =========================
    // Events
    // =========================

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class HangedManPathwayEvents {

        @SubscribeEvent
        public static void onHangedManPathwayTick(TickEvent.PlayerTickEvent.Post event) {
            if (!(event.player() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return;
            if (player.tickCount % 20 != 0 || !SoulCore.getPathway(player).equals(PATHWAY)) return;
            HangedManPathwayShadow.secondTick(player, sl);
            HangedManPathwaySin.secondTick(player, sl);
            HangedManPathwayDependents.secondTick(player, sl);
            HangedManPathwayFallen.secondTick(player, sl);
        }

        @SubscribeEvent
        public static void onHangedManPathwayDeath(LivingDeathEvent event) {
            if (event.getEntity().level().isClientSide()) return;
            HangedManPathwayDependents.died(event);
            HangedManPathwayFallen.died(event);
        }

        @SubscribeEvent
        public static void onHangedManPathwayHurt(LivingHurtEvent event) {
            if (event.getEntity().level().isClientSide()) return;
            HangedManPathwayLanguage.hurt(event);
            HangedManPathwayDegeneration.hurt(event);
        }

        @SubscribeEvent(priority = Priority.LOW)
        public static void onHangedManPathwayDamage(LivingDamageEvent event) {
            if (event.getEntity().level().isClientSide()) return;
            HangedManPathwaySin.damage(event);
        }

        @SubscribeEvent
        public static void onHangedManPathwayEffect(MobEffectEvent.Applicable event) {
            if (event.getEntity().level().isClientSide()) return;
            HangedManPathwayShadow.blocks(event);
        }

        @SubscribeEvent
        public static void onHangedManPathwayLogin(PlayerEvent.PlayerLoggedInEvent event) {
            clearState(event.getEntity());
        }

        @SubscribeEvent
        public static void onHangedManPathwayRespawn(PlayerEvent.PlayerRespawnEvent event) {
            clearState(event.getEntity());
        }
    }

    // =========================
    // Shared helpers
    // =========================

    public static boolean isHangedManPathway(Player player, int sequence) {
        return SoulCore.getPathway(player).equals(PATHWAY) && Beyonder.hasSequence(player, sequence);
    }

    /** The same for anyone: a player as above, a Beyonder mob of this Pathway by its own Sequence. */
    public static boolean isHangedManPathway(LivingEntity entity, int sequence) {
        if (entity instanceof Player player) return isHangedManPathway(player, sequence);
        return PATHWAY.equals(Beyonders.pathwayOf(entity)) && Beyonder.hasSequence(entity, sequence);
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

    /** How much stronger an ability unlocked at 'sequence' is for this caster (1 at that Sequence). */
    static float growth(LivingEntity caster, int sequence) {
        int past = 0;
        for (int s = sequence - 1; s >= 0; s--) {
            if (Beyonder.hasSequence(caster, s)) past++;
        }
        return 1f + GROWTH_PER_SEQUENCE * past;
    }

    /** An ability hit of the Hanged Man. */
    static void hit(LivingEntity caster, LivingEntity target, float damage) {
        Spells.strike(caster, target, damage);
    }

    /** After a relog or a death: nothing of the timed casts is left over. */
    private static void clearState(Player player) {
        HangedManPathwayLanguage.clearState(player);
        HangedManPathwayShadow.clearState(player);
        HangedManPathwayDegeneration.clearState(player);
        HangedManPathwaySin.clearState(player);
        HangedManPathwayOcean.clearState(player);
        HangedManPathwayFallen.clearState(player);
    }
}
