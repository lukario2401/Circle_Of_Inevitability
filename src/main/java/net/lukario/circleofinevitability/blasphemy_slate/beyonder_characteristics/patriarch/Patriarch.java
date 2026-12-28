package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Patriarch: the Pathway of the Mother Tree of Desire (Lord of the Mysteries), Sequence 9 to 0, named after its Sequence 0.
 * It makes others want things. Keys 1 (Scrooge 9) and 2 (Hedonist 8) are built; keys 3 to 7 are still to come.
 *
 *   Craving, Desire            how badly somebody wants something, and what (a new desire: one entry in Desire)
 *   Bait                       what is thrown out to be wanted
 *   Debts                      "what was once yours": what others carry off, and how you find it again
 *   OwnDesire                  Satisfaction: your own desire, and the passives of Sequence 9 and 8
 *   PatriarchScrooge, PatriarchHedonist, Scent     the two keys
 *
 * To add an ability: write its cast in the key's class (it returns AbilityWheel.Result), add an .entry(...) with a .description(...)
 * below and draw its icon in tools/model_gen/patriarch_icons.py. Design: docs/pathways/patriarch/PATRIARCH.md.
 */
public final class Patriarch {

    public static final String PATHWAY = "Patriarch";
    /** Blossom rose, the Pathway's colour. */
    public static final int ROSE = 0xFFE98BB0;

    static final int SCROOGE = 9, HEDONIST = 8;
    /** Every Sequence past the one an ability unlocks at makes its damage and Craving this much stronger. */
    static final float GROWTH_PER_SEQUENCE = 0.15f;

    static final AbilityWheel SCROOGE_KEY = wheel("patriarch_scrooge", "Scrooge").selectThenFire()
            .entry("toss_a_coin", icon("toss_a_coin"), "Toss a Coin", SCROOGE, 4, 0, PatriarchScrooge::tossACoin)
            .description("Throw a coin where you look. The nearest enemy wants it and goes to pick it up. Hold an ingot, emerald, diamond or netherite in your other hand to throw that instead.")
            .entry("table_scraps", icon("table_scraps"), "Table Scraps", SCROOGE, 4, 0, PatriarchScrooge::tableScraps)
            .description("Throw food from your other hand, or an old crust. The nearest enemy gets hungry and eats it, with whatever that food does.")
            .entry("that_is_mine", icon("that_is_mine"), "That Is Mine", SCROOGE, 3, 0, PatriarchScrooge::thatIsMine)
            .description("See what you lost in the last 10 minutes through walls. Look at whoever carries it and it flies back with interest.")
            .entry("pay_up", icon("pay_up"), "Pay Up", SCROOGE, 4, 0, PatriarchScrooge::payUp)
            .description("A close blow. Twice as hard on whoever carries something of yours, and it drops a piece of its loot.")
            .entry("tight_fist", icon("tight_fist"), "Tight Fist", SCROOGE, 5, 0, PatriarchScrooge::tightFist)
            .description("For 4 seconds you give nothing away: less damage, and nobody can push or disarm you.");

    static final AbilityWheel HEDONIST_KEY = wheel("patriarch_hedonist", "Hedonist").selectThenFire()
            .entry("captivating_look", icon("captivating_look"), "Captivating Look", HEDONIST, 50, 0, PatriarchHedonist::captivatingLook)
            .description("Meet an enemy's eyes. It is taken with you, more for every second you hold its gaze.")
            .entry("sweet_talk", icon("sweet_talk"), "Sweet Talk", HEDONIST, 70, 0, PatriarchHedonist::sweetTalk)
            .description("Kind words to everyone in front of you. Villagers ask less until tomorrow.")
            .entry("head_over_heels", icon("head_over_heels"), "Head Over Heels", HEDONIST, 80, 0, PatriarchHedonist::headOverHeels)
            .description("A hand on the shoulder. If that makes it Lost, it forgets the fight and wanders about smiling.")
            .entry("scents", icon("scents"), "Scents", HEDONIST, PatriarchHedonist.SCENT_COST, 0, PatriarchHedonist::openScents)
            .description("A cloud made from a flower: sleep, waking, truth, perfume or nectar.")
            .entry("read_the_pulse", icon("read_the_pulse"), "Read the Pulse", HEDONIST, 50, 0, PatriarchHedonist::readThePulse)
            .description("Learn health, effects, mood and what somebody wants most. That desire grows faster in them for a minute.")
            .entry("let_down", icon("let_down"), "Let Down", HEDONIST, 70, 0, PatriarchHedonist::letDown)
            .description("It was never there. Every Craving around you turns into pain and is gone.");

    static final AbilityWheel SCENT_KEY = scentWheel();

    private static AbilityWheel wheel(String id, String title) {
        return AbilityWheel.create(id, title).pathway(PATHWAY).radius(72).noCooldowns();
    }

    private static AbilityWheel scentWheel() {
        AbilityWheel wheel = wheel("patriarch_scents", "Scents").asList(true);
        for (Scent scent : Scent.ALL) {
            wheel.entry(scent.id(), icon("scent_" + scent.id()), scent.name(), HEDONIST, PatriarchHedonist.SCENT_COST, 0,
                    (player, sl) -> PatriarchHedonist.scent(player, sl, scent)).description(scent.description());
        }
        return wheel;
    }

    static {
        OwnDesire.passives();
        Spells.addMoveImmunity(PatriarchScrooge::holdsTight);
    }

    private Patriarch() {}

    /** Key 1: the Scrooge wheel. */
    public static void patriarchScrooge(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, SCROOGE)) SCROOGE_KEY.press(player);
    }

    /** Key 2: the Hedonist wheel. */
    public static void patriarchHedonist(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, HEDONIST)) HEDONIST_KEY.press(player);
    }

    private static boolean ready(Player player, boolean bypassClassCheck, int sequence) {
        if (!bypassClassCheck && !SoulCore.getPathway(player).equals(PATHWAY)) return false;
        return Beyonder.hasSequence(player, sequence);
    }

    private static String icon(String name) {
        return "ability_menus/patriarch/" + name;
    }

    /** This Pathway, at this Sequence or stronger. */
    public static boolean isPatriarch(LivingEntity entity, int sequence) {
        String pathway = entity instanceof Player player ? SoulCore.getPathway(player) : Beyonders.pathwayOf(entity);
        return PATHWAY.equals(pathway) && Beyonder.hasSequence(entity, sequence);
    }

    /** 9 to 0 (9 for someone who only borrows these powers). */
    static int sequenceOf(LivingEntity entity) {
        for (int sequence = 0; sequence < SCROOGE; sequence++) if (Beyonder.hasSequence(entity, sequence)) return sequence;
        return SCROOGE;
    }

    /** How much stronger an ability unlocked at 'sequence' is for this caster. */
    static float growth(LivingEntity caster, int sequence) {
        return 1f + GROWTH_PER_SEQUENCE * Math.max(0, sequence - sequenceOf(caster));
    }

    static AbilityWheel.Result refuse(ServerPlayer player, String why) {
        Spells.tell(player, Component.literal(why));
        return AbilityWheel.Result.REFUSED;
    }
}
