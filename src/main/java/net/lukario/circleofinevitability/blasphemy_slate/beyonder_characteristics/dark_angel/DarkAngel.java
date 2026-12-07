package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.dark_angel;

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
 * Dark Angel: the Hanged Man Pathway seen from its angel (Lord of the Mysteries, Sequence 1), Sequence 9 to 0.
 * The older Hanged Man pathway is the Profane Presbyter (profane_presbyter/). Every key is a wheel: sneak + key
 * chooses an entry, the key alone fires the last pick. No entry has a cooldown (luka asked): spirituality is the only limit.
 *
 *   1 Profane Language   Word of Binding 9, Word of Rot 8, Word of Silence 6, Word of Forgetting 4,   DarkAngelLanguage
 *                        Profane Sermon 2, Speak My Name 2
 *   2 Shadow             Shadow Step 8, Shadow Servant 7, Shadow Theft 5, Enter the Shadow World 3,  DarkAngelShadow
 *                        Shadow of the Sun 1
 *   3 Degeneration       Rebellious Flesh 7, Turncoat Servants 5, Traitor Weapon 4, Backlash 3,     DarkAngelDegeneration
 *                        Mass Degeneration 1
 *   4 Sin and Sacrifice  Bear the Sin 6, Blood Sacrifice 5, Scapegoat 3, Sin Returned 2,             DarkAngelSin
 *                        Sacrifice for Hope 0
 *   5 Depraved Dependents Release Dependent 5, Command 5, Devour Dependent 4, Recall 4,             DarkAngelDependents
 *                        Release All 1 (souls of the killed, status/KeptSouls)
 *   6 Ocean of Darkness  Sea of Darkness 2, Drowning Dark 1, Return the Swallowed 1                   DarkAngelOcean
 *   7 Fallen Angel       Dark Angel Form 1, Awaken Depravity 0, Monsters of Darkness 0,               DarkAngelFallen
 *                        Divine Grazing 0, Grazed Power 0
 *
 * To add an ability: write its cast in the key's class (it returns AbilityWheel.Result), add an .entry(...) with a
 * .description(...) to the wheel below, and draw its icon in tools/model_gen/dark_angel/icons.py. Reusable parts
 * live outside: status/Betrayal (a servant or weapon turns on its owner), status/SinBond (bearing another's hits),
 * status/KeptSouls (souls kept by kind, called back as servants), status/Madness, status/Phase. Looks and sounds: DarkAngelFx. Numbers: the top of each key's class.
 * Design: docs/pathways/dark_angel/DARK_ANGEL.md.
 */
public class DarkAngel {

    public static final String PATHWAY = "Dark Angel";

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
            .entry("word_of_binding", DarkAngelFx.WHEEL + "word_of_binding", "Word of Binding",
                    DarkAngelLanguage.BINDING_SEQUENCE, DarkAngelLanguage.BINDING_COST, DarkAngelLanguage.BINDING_COOLDOWN, DarkAngelLanguage::wordOfBinding)
            .description("Speak a profane word at the enemy you look at: it cannot move or jump for 2 seconds and is hurt a little.")
            .entry("word_of_rot", DarkAngelFx.WHEEL + "word_of_rot", "Word of Rot",
                    DarkAngelLanguage.ROT_SEQUENCE, DarkAngelLanguage.ROT_COST, DarkAngelLanguage.ROT_COOLDOWN, DarkAngelLanguage::wordOfRot)
            .description("Its armor rots: every piece loses durability, and it takes 20% more damage for 8 seconds.")
            .entry("word_of_silence", DarkAngelFx.WHEEL + "word_of_silence", "Word of Silence",
                    DarkAngelLanguage.SILENCE_SEQUENCE, DarkAngelLanguage.SILENCE_COST, DarkAngelLanguage.SILENCE_COOLDOWN, DarkAngelLanguage::wordOfSilence)
            .description("Take its voice: for 4 seconds it cannot cast abilities, and a mob cannot use its own.")
            .entry("word_of_forgetting", DarkAngelFx.WHEEL + "word_of_forgetting", "Word of Forgetting",
                    DarkAngelLanguage.FORGET_SEQUENCE, DarkAngelLanguage.FORGET_COST, DarkAngelLanguage.FORGET_COOLDOWN, DarkAngelLanguage::wordOfForgetting)
            .description("A mob forgets you for 10 seconds and wanders off. A player is blinded and sick for 5 seconds.")
            .entry("profane_sermon", DarkAngelFx.WHEEL + "profane_sermon", "Profane Sermon",
                    DarkAngelLanguage.SERMON_SEQUENCE, DarkAngelLanguage.SERMON_COST, DarkAngelLanguage.SERMON_COOLDOWN, DarkAngelLanguage::profaneSermon)
            .description("Preach in front of you: everyone in the cone is hurt, plunged into darkness and pushed toward madness, and half the damage heals you.")
            .entry("speak_my_name", DarkAngelFx.WHEEL + "speak_my_name", "Speak My Name",
                    DarkAngelLanguage.NAME_SEQUENCE, DarkAngelLanguage.NAME_COST, DarkAngelLanguage.NAME_COOLDOWN, DarkAngelLanguage::speakMyName)
            .description("For 20 seconds every Dark Angel power you use makes all your damage 5% stronger, up to 50%.");

    static final AbilityWheel SHADOW = wheel("dark_angel_shadow", "Shadow")
            .entry("shadow_step", DarkAngelFx.WHEEL + "shadow_step", "Shadow Step",
                    DarkAngelShadow.STEP_SEQUENCE, DarkAngelShadow.STEP_COST, DarkAngelShadow.STEP_COOLDOWN, DarkAngelShadow::shadowStep)
            .description("Sink into the shadow of the enemy you look at and rise behind it, unseen for a moment.")
            .entry("shadow_servant", DarkAngelFx.WHEEL + "shadow_servant", "Shadow Servant",
                    DarkAngelShadow.SERVANT_SEQUENCE, DarkAngelShadow.SERVANT_COST, DarkAngelShadow.SERVANT_COOLDOWN, DarkAngelShadow::shadowServant)
            .description("Your shadow peels away and fights beside you for 20 seconds: it flies to the nearest enemy within 10 blocks, claws it and flies back.")
            .entry("shadow_theft", DarkAngelFx.WHEEL + "shadow_theft", "Shadow Theft",
                    DarkAngelShadow.THEFT_SEQUENCE, DarkAngelShadow.THEFT_COST, DarkAngelShadow.THEFT_COOLDOWN, DarkAngelShadow::shadowTheft)
            .description("Tear out the shadow of the enemy you look at for 10 seconds: it is weakened, glows, takes 25% more damage, and its torn shadow claws it every second.")
            .entry("enter_the_shadow_world", DarkAngelFx.WHEEL + "enter_the_shadow_world", "Shadow World",
                    DarkAngelShadow.WORLD_SEQUENCE, DarkAngelShadow.WORLD_COST, DarkAngelShadow.WORLD_COOLDOWN, DarkAngelShadow::enterTheShadowWorld)
            .description("Step into the Shadow World for 10 seconds: unseen, untouchable and fast, and every enemy near you glows. Striking or picking it again brings you out, and your next hit does double damage.")
            .free(DarkAngelShadow::inShadowWorld)
            .notCopyable()
            .entry("shadow_of_the_sun", DarkAngelFx.WHEEL + "shadow_of_the_sun", "Shadow of the Sun",
                    DarkAngelShadow.SUN_SEQUENCE, DarkAngelShadow.SUN_COST, DarkAngelShadow.SUN_COOLDOWN, DarkAngelShadow::shadowOfTheSun)
            .description("Become the Shadow of the Sun for 15 seconds: every bad effect on you is cleansed and no new one takes, enemies near you are swallowed by darkness, and you heal out of the sunlight.");

    static final AbilityWheel DEGENERATION = wheel("dark_angel_degeneration", "Degeneration")
            .entry("rebellious_flesh", DarkAngelFx.WHEEL + "rebellious_flesh", "Rebellious Flesh",
                    DarkAngelDegeneration.FLESH_SEQUENCE, DarkAngelDegeneration.FLESH_COST, DarkAngelDegeneration.FLESH_COOLDOWN, DarkAngelDegeneration::rebelliousFlesh)
            .description("The body of the enemy you look at turns on itself: for 8 seconds it is hurt every second by its own strength.")
            .entry("turncoat_servants", DarkAngelFx.WHEEL + "turncoat_servants", "Turncoat Servants",
                    DarkAngelDegeneration.TURNCOAT_SEQUENCE, DarkAngelDegeneration.TURNCOAT_COST, DarkAngelDegeneration.TURNCOAT_COOLDOWN, DarkAngelDegeneration::turncoatServants)
            .description("Tamed and summoned creatures around where you look turn on their own masters for 15 seconds. Yours and your friends' are left alone.")
            .entry("traitor_weapon", DarkAngelFx.WHEEL + "traitor_weapon", "Traitor Weapon",
                    DarkAngelDegeneration.WEAPON_SEQUENCE, DarkAngelDegeneration.WEAPON_COST, DarkAngelDegeneration.WEAPON_COOLDOWN, DarkAngelDegeneration::traitorWeapon)
            .description("The weapon of the enemy you look at betrays it: its next 3 blows within 10 seconds hurt itself instead.")
            .entry("backlash", DarkAngelFx.WHEEL + "backlash", "Backlash",
                    DarkAngelDegeneration.BACKLASH_SEQUENCE, DarkAngelDegeneration.BACKLASH_COST, DarkAngelDegeneration.BACKLASH_COOLDOWN, DarkAngelDegeneration::backlash)
            .description("For 15 seconds a ward waits on you: the next attack or ability that hits you degenerates and lands on whoever used it, half again as strong.")
            .entry("mass_degeneration", DarkAngelFx.WHEEL + "mass_degeneration", "Mass Degeneration",
                    DarkAngelDegeneration.MASS_SEQUENCE, DarkAngelDegeneration.MASS_COST, DarkAngelDegeneration.MASS_COOLDOWN, DarkAngelDegeneration::massDegeneration)
            .description("Every enemy within 20 blocks degenerates for 10 seconds: mobs fight each other, servants turn on their masters, and players go mad and sick.");

    static final AbilityWheel SIN = wheel("dark_angel_sin", "Sin and Sacrifice")
            .entry("bear_the_sin", DarkAngelFx.WHEEL + "bear_the_sin", "Bear the Sin",
                    DarkAngelSin.BEAR_SEQUENCE, DarkAngelSin.BEAR_COST, DarkAngelSin.BEAR_COOLDOWN, DarkAngelSin::bearTheSin)
            .description("Bind yourself to the ally you look at for 20 seconds: every hit meant for them lands on you instead, and you have Resistance I. What you suffer is kept as sin.")
            .entry("blood_sacrifice", DarkAngelFx.WHEEL + "blood_sacrifice", "Blood Sacrifice",
                    DarkAngelSin.BLOOD_SEQUENCE, 0, DarkAngelSin.BLOOD_COOLDOWN, DarkAngelSin::bloodSacrifice)
            .description("Give up 30% of your health (never your last hearts): Strength II for 15 seconds and a fifth of your spirituality back.")
            .entry("scapegoat", DarkAngelFx.WHEEL + "scapegoat", "Scapegoat",
                    DarkAngelSin.GOAT_SEQUENCE, DarkAngelSin.GOAT_COST, DarkAngelSin.GOAT_COOLDOWN, DarkAngelSin::scapegoat)
            .description("Mark the enemy you look at for 30 seconds: the next hit that would kill you lands on it instead, past every defense.")
            .entry("sin_returned", DarkAngelFx.WHEEL + "sin_returned", "Sin Returned",
                    DarkAngelSin.RETURN_SEQUENCE, DarkAngelSin.RETURN_COST, DarkAngelSin.RETURN_COOLDOWN, DarkAngelSin::sinReturned)
            .description("Release every sin you have borne as one blast around you: the more you suffered while bearing sins, the harder it hits.")
            .entry("sacrifice_for_hope", DarkAngelFx.WHEEL + "sacrifice_for_hope", "Sacrifice for Hope",
                    DarkAngelSin.HOPE_SEQUENCE, DarkAngelSin.HOPE_COST, DarkAngelSin.HOPE_COOLDOWN, DarkAngelSin::sacrificeForHope)
            .description("Fall to one heart: every ally within 16 blocks is fully healed and cleansed, and every enemy there loses the health you gave up, past every defense.")
            .notCopyable();

    static final AbilityWheel DEPENDENTS = wheel("dark_angel_dependents", "Depraved Dependents")
            .entry("release_dependent", DarkAngelFx.WHEEL + "release_dependent", "Release Dependent",
                    DarkAngelDependents.RELEASE_SEQUENCE, DarkAngelDependents.RELEASE_COST, DarkAngelDependents.RELEASE_COOLDOWN, DarkAngelDependents::releaseDependent)
            .description(player -> "Call the newest soul you keep out where you aim, as a Depraved Dependent: a dark copy of the creature that died, with its powers, obeying you for 60 seconds. "
                    + (player == null ? "Every creature you kill leaves a soul."
                    : "You keep " + KeptSouls.count(player, DarkAngelDependents.STORE) + " of " + DarkAngelDependents.cap(player) + " souls; every creature you kill leaves one."))
            .entry("command", DarkAngelFx.WHEEL + "command", "Command",
                    DarkAngelDependents.COMMAND_SEQUENCE, DarkAngelDependents.COMMAND_COST, DarkAngelDependents.COMMAND_COOLDOWN, DarkAngelDependents::command)
            .description("Every Dependent of yours goes after the enemy you look at.")
            .entry("devour_dependent", DarkAngelFx.WHEEL + "devour_dependent", "Devour Dependent",
                    DarkAngelDependents.DEVOUR_SEQUENCE, 0, DarkAngelDependents.DEVOUR_COOLDOWN, DarkAngelDependents::devourDependent)
            .description("Eat your nearest Dependent: you heal by the health it had and get a tenth of your spirituality back. Its soul is gone.")
            .notCopyable()
            .entry("recall", DarkAngelFx.WHEEL + "recall", "Recall",
                    DarkAngelDependents.RECALL_SEQUENCE, 0, DarkAngelDependents.RECALL_COOLDOWN, DarkAngelDependents::recall)
            .description("Take every Dependent back into you: their souls are kept again for later.")
            .notCopyable()
            .entry("release_all", DarkAngelFx.WHEEL + "release_all", "Release All",
                    DarkAngelDependents.ALL_SEQUENCE, DarkAngelDependents.ALL_COST, DarkAngelDependents.ALL_COOLDOWN, DarkAngelDependents::releaseAll)
            .description("Every soul you keep comes out at once around you as a Depraved Dependent.")
            .notCopyable();

    static final AbilityWheel OCEAN = wheel("dark_angel_ocean", "Ocean of Darkness")
            .entry("sea_of_darkness", DarkAngelFx.WHEEL + "sea_of_darkness", "Sea of Darkness",
                    DarkAngelOcean.SEA_SEQUENCE, DarkAngelOcean.SEA_COST, DarkAngelOcean.SEA_COOLDOWN, DarkAngelOcean::seaOfDarkness)
            .description("Flood the ground where you aim with deep darkness for 15 seconds: arrows and shots fired into it are swallowed, and enemies inside are blinded, slowed, weakened and lose their targets.")
            .entry("drowning_dark", DarkAngelFx.WHEEL + "drowning_dark", "Drowning Dark",
                    DarkAngelOcean.DROWN_SEQUENCE, DarkAngelOcean.DROWN_COST, DarkAngelOcean.DROWN_COOLDOWN, DarkAngelOcean::drowningDark)
            .description("Enemies in your Sea of Darkness sink and choke for 5 seconds: dragged down, unable to jump, hurt every second.")
            .entry("return_the_swallowed", DarkAngelFx.WHEEL + "return_the_swallowed", "Return the Swallowed",
                    DarkAngelOcean.RETURN_SEQUENCE, DarkAngelOcean.RETURN_COST, DarkAngelOcean.RETURN_COOLDOWN, DarkAngelOcean::returnTheSwallowed)
            .description(player -> "Everything the sea swallowed is fired back at the nearest enemies, one dark bolt each"
                    + (player == null ? "." : " (it holds " + DarkAngelOcean.swallowed(player) + " now)."));

    static final AbilityWheel FALLEN = wheel("dark_angel_fallen", "Fallen Angel")
            .entry("dark_angel_form", DarkAngelFx.WHEEL + "dark_angel_form", "Dark Angel Form",
                    DarkAngelFallen.FORM_SEQUENCE, DarkAngelFallen.FORM_COST, DarkAngelFallen.FORM_COOLDOWN, DarkAngelFallen::darkAngelForm)
            .description("Spread black wings for 60 seconds: you fly, shadow armor takes 30% off every hit, and enemies within 8 blocks lose their good effects every second. Pick it again to end it, free.")
            .free(DarkAngelFallen::inForm)
            .notCopyable()
            .entry("awaken_depravity", DarkAngelFx.WHEEL + "awaken_depravity", "Awaken Depravity",
                    DarkAngelFallen.DEPRAVITY_SEQUENCE, DarkAngelFallen.DEPRAVITY_COST, DarkAngelFallen.DEPRAVITY_COOLDOWN, DarkAngelFallen::awakenDepravity)
            .description("Wake the depravity in everything within 48 blocks: mobs turn on each other, players are struck by three random curses, and all go toward madness.")
            .entry("monsters_of_darkness", DarkAngelFx.WHEEL + "monsters_of_darkness", "Dark Monsters",
                    DarkAngelFallen.MONSTERS_SEQUENCE, DarkAngelFallen.MONSTERS_COST, DarkAngelFallen.MONSTERS_COOLDOWN, DarkAngelFallen::monstersOfDarkness)
            .description("Four monsters climb out of the darkness and fight for you for 60 seconds. One that falls rises again beside you 10 seconds later.")
            .entry("divine_grazing", DarkAngelFx.WHEEL + "divine_grazing", "Divine Grazing",
                    DarkAngelFallen.GRAZING_SEQUENCE, DarkAngelFallen.GRAZING_COST, DarkAngelFallen.GRAZING_COOLDOWN, DarkAngelFallen::divineGrazing)
            .description("Tear one ability out of the living Beyonder you look at, wounding it. You keep it until you graze another (or die); Grazed Power casts it.")
            .notCopyable()
            .entry("grazed_power", DarkAngelFx.WHEEL + "grazed_power", "Grazed Power",
                    DarkAngelFallen.GRAZING_SEQUENCE, 0, DarkAngelFallen.GRAZED_COOLDOWN, DarkAngelFallen::grazedPower)
            .description(player -> {
                var grazed = player == null ? null : DarkAngelFallen.grazed(player);
                return "Cast the ability you took with Divine Grazing at its full power, for twice its own cost"
                        + (player == null ? "." : grazed == null ? " (you hold none yet)." : " (now: " + grazed.name() + ", " + grazed.pathway() + ").");
            })
            .notCopyable();

    // every Profane Presbyter ability too: its key N in wheel N (see DarkAngelPresbyter)
    static {
        AbilityWheel[] wheels = {LANGUAGE, SHADOW, DEGENERATION, SIN, DEPENDENTS, OCEAN, FALLEN};
        for (int key = 1; key <= 7; key++) DarkAngelPresbyter.add(wheels[key - 1], key);
    }

    private static AbilityWheel wheel(String id, String title) {
        return AbilityWheel.create(id, title).pathway(PATHWAY).radius(72).selectThenFire().noCooldowns()
                .onCast(DarkAngelLanguage::named);
    }

    // =========================
    // The keys
    // =========================

    /** Key 1: the Profane Language wheel. */
    public static void darkAngelLanguage(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, SECRETS_SUPPLIANT)) LANGUAGE.press(player);
    }

    /** Key 2: the Shadow wheel. */
    public static void darkAngelShadow(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, LISTENER)) SHADOW.press(player);
    }

    /** Key 3: the Degeneration wheel. */
    public static void darkAngelDegeneration(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, SHADOW_ASCETIC)) DEGENERATION.press(player);
    }

    /** Key 4: the Sin and Sacrifice wheel. */
    public static void darkAngelSin(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, ROSE_BISHOP)) SIN.press(player);
    }

    /** Key 5: the Depraved Dependents wheel. */
    public static void darkAngelDependents(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, SHEPHERD)) DEPENDENTS.press(player);
    }

    /** Key 6: the Ocean of Darkness wheel. */
    public static void darkAngelOcean(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, BLACK_KNIGHT)) OCEAN.press(player);       // Cull of Spiritual Flesh is Sequence 4
    }

    /** Key 7: the Fallen Angel wheel. */
    public static void darkAngelFallen(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, TRINITY_TEMPLAR)) FALLEN.press(player);   // Presbyter's Degeneration is Sequence 3
    }

    // =========================
    // Events
    // =========================

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class DarkAngelEvents {

        @SubscribeEvent
        public static void onDarkAngelTick(TickEvent.PlayerTickEvent.Post event) {
            if (!(event.player() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return;
            if (player.tickCount % 20 != 0 || !SoulCore.getPathway(player).equals(PATHWAY)) return;
            DarkAngelShadow.secondTick(player, sl);
            DarkAngelSin.secondTick(player, sl);
            DarkAngelDependents.secondTick(player, sl);
            DarkAngelFallen.secondTick(player, sl);
        }

        @SubscribeEvent
        public static void onDarkAngelDeath(LivingDeathEvent event) {
            if (event.getEntity().level().isClientSide()) return;
            DarkAngelDependents.died(event);
            DarkAngelFallen.died(event);
        }

        @SubscribeEvent
        public static void onDarkAngelHurt(LivingHurtEvent event) {
            if (event.getEntity().level().isClientSide()) return;
            DarkAngelLanguage.hurt(event);
            DarkAngelDegeneration.hurt(event);
        }

        @SubscribeEvent(priority = Priority.LOW)
        public static void onDarkAngelDamage(LivingDamageEvent event) {
            if (event.getEntity().level().isClientSide()) return;
            DarkAngelSin.damage(event);
        }

        @SubscribeEvent
        public static void onDarkAngelEffect(MobEffectEvent.Applicable event) {
            if (event.getEntity().level().isClientSide()) return;
            DarkAngelShadow.blocks(event);
        }

        @SubscribeEvent
        public static void onDarkAngelLogin(PlayerEvent.PlayerLoggedInEvent event) {
            clearState(event.getEntity());
        }

        @SubscribeEvent
        public static void onDarkAngelRespawn(PlayerEvent.PlayerRespawnEvent event) {
            clearState(event.getEntity());
        }
    }

    // =========================
    // Shared helpers
    // =========================

    public static boolean isDarkAngel(Player player, int sequence) {
        return SoulCore.getPathway(player).equals(PATHWAY) && Beyonder.hasSequence(player, sequence);
    }

    /** The same for anyone: a player as above, a Beyonder mob of this Pathway by its own Sequence. */
    public static boolean isDarkAngel(LivingEntity entity, int sequence) {
        if (entity instanceof Player player) return isDarkAngel(player, sequence);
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

    /** An ability hit of the Dark Angel. */
    static void hit(LivingEntity caster, LivingEntity target, float damage) {
        Spells.strike(caster, target, damage);
    }

    /** After a relog or a death: nothing of the timed casts is left over. */
    private static void clearState(Player player) {
        DarkAngelLanguage.clearState(player);
        DarkAngelShadow.clearState(player);
        DarkAngelDegeneration.clearState(player);
        DarkAngelSin.clearState(player);
        DarkAngelOcean.clearState(player);
        DarkAngelFallen.clearState(player);
    }
}
