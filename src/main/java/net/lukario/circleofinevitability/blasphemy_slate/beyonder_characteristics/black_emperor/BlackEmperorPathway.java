package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.LowSequenceCosts;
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
 * The Black Emperor Pathway: everybody keeps to the rules, and you are the only one who has read them. Not the Duke Of Entropy, which is the
 * old pathway of that name, and not the crown (item/artifacts/BlackEmperor). Built so far: keys 1 (Lawyer 9), 2 (Barbarian 8) and 3 (Briber 7).
 *
 *   DisorderMeter, EntropyMeter    the two meters anybody can have (a new stage of Entropy: EntropyMeter.stage)
 *   Misfires                       what goes wrong at which Disorder (a new misfire: Misfires.add)
 *   Loopholes, OnGuard             what a misfire leaves behind, and why the same trick does not work twice in a row
 *   Lawyer, Turns, Timing          key 1; whose turn it is; when somebody is about to strike
 *   Barbarian, Trial               key 2; the ring of Trial by Combat
 *   Briber, Bribes, Wishes         key 3; what a bribe does (a new bribe: Bribes.KINDS); who likes what (a new wish: Wishes.add)
 *   BlackEmperorPassives           what one has without doing anything
 *   BlackEmperorEvents             everything that listens to the world
 *   BlackEmperorModels             all the pictures
 *
 * To add an ability: write its cast (it returns AbilityWheel.Result), add an .entry(...) with a .description(...) below and draw its icon in
 * tools/model_gen/black_emperor_icons.py. More than six entries turn a wheel into a list by itself. Guide: docs/pathways/black_emperor/BLACK_EMPEROR.md.
 */
public final class BlackEmperorPathway {

    public static final String PATHWAY = "Black Emperor";
    /** Tarnished gold, the Pathway's colour. */
    public static final int GOLD = 0xFF9C7A2E;

    static final int LAWYER = 9, BARBARIAN = 8, BRIBER = 7;
    /** Every Sequence past the one an ability unlocks at makes its damage this much stronger. */
    static final float GROWTH_PER_SEQUENCE = 0.15f;

    static final AbilityWheel LAWYER_KEY = wheel("black_emperor_lawyer", "Lawyer")
            .entry("cross_examine", icon("cross_examine"), "Cross-Examine", LAWYER, LowSequenceCosts.SEQ9_LIGHT, 0, Lawyer::crossExamine)
            .description("Keep looking at an enemy for a second. You see their Disorder, Entropy and loopholes for a minute, and plant a seed of Disorder.")
            .entry("objection", icon("objection"), "Objection!", LAWYER, LowSequenceCosts.SEQ9_NORMAL, 0, Lawyer::objection)
            .description("Say it in the half second before an enemy near you strikes, shoots or casts: their move is lost and a loophole opens. Said at any other time, you are the one who is speechless.")
            .entry("precedent", icon("precedent"), "Precedent", LAWYER, LowSequenceCosts.SEQ9_NORMAL, 0, Lawyer::precedent)
            .description(player -> "Your next blow within 8 seconds is as hard as the hardest you took in the last 10. Now: "
                    + Math.round(Lawyer.hardest(player)) + " of at most " + Math.round(Lawyer.cap(player)) + ".")
            .entry("after_you", icon("after_you"), "After You", LAWYER, LowSequenceCosts.SEQ9_HEAVY, 0, Lawyer::afterYou)
            .description("For 12 seconds you and one enemy take turns, and they go first. Nobody can strike, shoot or cast out of turn. Objection! always may.")
            .costBy((player, cost) -> Lawyer.callsAll(player) ? Lawyer.QUEUE_COST : cost)
            .entry("reasonable_doubt", icon("reasonable_doubt"), "Reasonable Doubt", LAWYER, LowSequenceCosts.SEQ9_LIGHT, 0, Lawyer::reasonableDoubt)
            .description("Were you even there? A creature forgets you and goes for whoever else struck it, or stands and thinks. A player cannot pick you for 4 seconds.");

    static final AbilityWheel BARBARIAN_KEY = wheel("black_emperor_barbarian", "Barbarian")
            .entry("head_on", icon("head_on"), "Head-On", BARBARIAN, 50, 0, Barbarian::headOn)
            .description("Run 10 blocks straight ahead: 8 damage and a push to everyone in the way. Blows from the front do half meanwhile. From Sequence 6 also through glass, leaves, fences and wooden doors.")
            .entry("thrown_out", icon("thrown_out"), "Thrown Out", BARBARIAN, 60, 0, Barbarian::thrownOut)
            .description("Take hold of somebody within 3 blocks and throw them 10 blocks to where you look. 8 damage to them, and to whoever they hit.")
            .entry("break_it_down", icon("break_it_down"), "Break It Down", BARBARIAN, 60, 0, Barbarian::breakItDown)
            .description("One blow for 12. Shields are gone for 5 seconds, conjured walls take three times as much, a locked door flies open, and whoever stands behind it takes 10.")
            .entry("contempt", icon("contempt"), "Contempt", BARBARIAN, 70, 0, Barbarian::contempt)
            .description("For 6 seconds nothing slows, holds, pushes, frightens or charms you, and every blow you take makes your next one a quarter stronger, up to double. You do not block and do not heal.")
            .entry("trial_by_combat", icon("trial_by_combat"), "Trial by Combat", BARBARIAN, 90, 0, Trial::call)
            .description("A ring around you and one enemy for 15 seconds. Whoever did less damage takes the difference once more, up to 20, and the winner heals as much. Whoever leaves has lost.");

    static final AbilityWheel BRIBER_KEY = briberWheel();

    private static AbilityWheel briberWheel() {
        AbilityWheel wheel = wheel("black_emperor_briber", "Briber");
        for (Bribes.Kind kind : Bribes.KINDS)
            wheel.entry(kind.id(), icon(kind.id()), kind.name(), BRIBER, kind.cost(), 0, (player, sl) -> Briber.give(player, sl, kind)).description(kind.description());
        return wheel
                .entry("one_hand_washes_the_other", icon("one_hand_washes_the_other"), "One Hand Washes the Other", BRIBER, 250, 0, Briber::oneHandWashesTheOther)
                .description("For 10 seconds every blow meant for you lands on somebody you have bought within 16 blocks. Each takes one, and another only after a new gift.")
                .entry("everyone_has_a_price", icon("everyone_has_a_price"), "Everyone Has a Price", BRIBER, 300, 0, Briber::everyoneHasAPrice)
                .description(player -> "One gift goes from hand to hand to everyone within 6 blocks. It carries " + Briber.last(player).name() + ", the bribe you used last, for half the time.");
    }

    static {
        for (AbilityWheel key : java.util.List.of(LAWYER_KEY, BARBARIAN_KEY, BRIBER_KEY))
            key.onCast((player, sl, entry) -> { if (isBlackEmperor(player, LAWYER)) DisorderMeter.add(null, player, 1); });     // each of yours feeds your own meter
        Misfires.init();
        BlackEmperorPassives.init();
        Lawyer.init();
        Turns.init();
        Barbarian.init();
        Bribes.init();
        net.lukario.circleofinevitability.status.Cleansing.addListener(one -> {
            DisorderMeter.take(one, 5);
            EntropyMeter.take(one, 20);
        });
    }

    private BlackEmperorPathway() {}

    /** Key 1: the Lawyer wheel. */
    public static void blackEmperorLawyer(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, LAWYER)) LAWYER_KEY.press(player);
    }

    /** Key 2: the Barbarian wheel. */
    public static void blackEmperorBarbarian(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, BARBARIAN)) BARBARIAN_KEY.press(player);
    }

    /** Key 3: the Briber wheel. */
    public static void blackEmperorBriber(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, BRIBER)) BRIBER_KEY.press(player);
    }

    private static boolean ready(Player player, boolean bypassClassCheck, int sequence) {
        return (bypassClassCheck || SoulCore.getPathway(player).equals(PATHWAY)) && Beyonder.hasSequence(player, sequence);
    }

    private static AbilityWheel wheel(String id, String title) {
        return AbilityWheel.create(id, title).pathway(PATHWAY).radius(72).noCooldowns().selectThenFire();
    }

    private static String icon(String name) {
        return "ability_menus/black_emperor/" + name;
    }

    /** This Pathway, at this Sequence or stronger. */
    public static boolean isBlackEmperor(LivingEntity entity, int sequence) {
        String pathway = entity instanceof Player player ? SoulCore.getPathway(player) : Beyonders.pathwayOf(entity);
        return PATHWAY.equals(pathway) && Beyonder.hasSequence(entity, sequence);
    }

    /** 9 to 0 (9 for someone who only borrows these powers). */
    static int sequenceOf(LivingEntity entity) {
        for (int sequence = 0; sequence < LAWYER; sequence++) if (Beyonder.hasSequence(entity, sequence)) return sequence;
        return LAWYER;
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
