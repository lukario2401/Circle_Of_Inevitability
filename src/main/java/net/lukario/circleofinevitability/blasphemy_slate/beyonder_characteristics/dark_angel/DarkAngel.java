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
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Dark Angel: the Hanged Man Pathway seen from its angel (Lord of the Mysteries, Sequence 1), Sequence 9 to 0.
 * The older Hanged Man pathway is the Profane Presbyter (profane_presbyter/). Every key is a wheel: sneak + key
 * chooses an entry, the key alone fires the last pick. Entries have their own cooldowns.
 *
 *   1 Profane Language   Word of Binding 9, Word of Rot 8, Word of Silence 6, Word of Forgetting 4,   DarkAngelLanguage
 *                        Profane Sermon 2, Speak My Name 2
 *   2 Shadow             Shadow Step 8, Shadow Servant 7, Shadow Theft 5, Enter the Shadow World 3,  DarkAngelShadow
 *                        Shadow of the Sun 1
 *   3 Degeneration       Rebellious Flesh 7, Turncoat Servants 5, Traitor Weapon 4, Backlash 3,     DarkAngelDegeneration
 *                        Mass Degeneration 1
 *   4 Sin and Sacrifice  Bear the Sin 6, Blood Sacrifice 5, Scapegoat 3, Sin Returned 2,             DarkAngelSin
 *                        Sacrifice for Hope 0
 *
 * To add an ability: write its cast in the key's class (it returns AbilityWheel.Result), add an .entry(...) with a
 * .description(...) to the wheel below, and draw its icon in tools/model_gen/dark_angel/icons.py. Reusable parts
 * live outside: status/Betrayal (a servant or weapon turns on its owner), status/SinBond (bearing another's hits),
 * status/Madness, status/Phase. Looks and sounds: DarkAngelFx. Numbers: the top of each key's class.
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
            .description("Your shadow peels away and fights beside you for 20 seconds, striking the nearest enemy every second.")
            .entry("shadow_theft", DarkAngelFx.WHEEL + "shadow_theft", "Shadow Theft",
                    DarkAngelShadow.THEFT_SEQUENCE, DarkAngelShadow.THEFT_COST, DarkAngelShadow.THEFT_COOLDOWN, DarkAngelShadow::shadowTheft)
            .description("Tear out the shadow of the enemy you look at for 10 seconds: it is weakened, glows, takes 25% more damage, and its torn shadow claws it every second.")
            .entry("enter_the_shadow_world", DarkAngelFx.WHEEL + "enter_the_shadow_world", "Enter the Shadow World",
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

    private static AbilityWheel wheel(String id, String title) {
        return AbilityWheel.create(id, title).pathway(PATHWAY).radius(72).selectThenFire()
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
    }
}
