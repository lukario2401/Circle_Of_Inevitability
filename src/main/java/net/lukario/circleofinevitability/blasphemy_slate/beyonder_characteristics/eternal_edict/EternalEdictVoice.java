package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictJudgement.End;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityMenu;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Whose word names an end (the Eternal Edict, EternalEdictJudgement): the Pathway's own, or something that lends the power, as
 * The Fate Spindle does for its Last Edict. A voice says what it asks for and how strong its word is. The list of whom, the choice of
 * an end, the 30 seconds, the waiting for someone who can't be found, the timers and the looks are the same for all of them.
 *
 *   static final EternalEdictVoice MINE = new EternalEdictVoice("my_edict") { ...what is different... };   // once, in a static field
 *   MINE.open(player, level);                  // the list: whose end? Or, while one is on its way, their word taken back
 *   MINE.speak(player, target, End.SLEEP);     // named at once, without the lists and the price. False: it is already named
 *   MINE.takeBack(player, "why");              // undone (null: without a word). False: there was none
 *   MINE.hasten(player)                        // it comes now
 *   MINE.isSpoken(player)   MINE.spokenFor(player)
 *
 * A player can have one end on its way for each voice. What is named stands in one record for all of them: nobody is held by the words
 * of two voices, nor by two players' words of a lent one. The second is refused, and told why.
 *
 * Undone by their death, their logout, their future being cut (Sever), and their word; anything else is for the voice to see to.
 * The Pathway itself changes nothing here: every method below is what its own edict does.
 */
public class EternalEdictVoice {

    /** Every voice there is. They live in static fields, so this never shrinks. */
    static final List<EternalEdictVoice> ALL = new CopyOnWriteArrayList<>();

    /** Its lists, menu and timers are named after this. */
    final String id;
    /** What each player has named, and whose end they are choosing. */
    final PlayerMap<EternalEdictJudgement.Edict> spoken = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    final PlayerMap<EternalEdictBending.Chosen> chosen = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH, PlayerMap.Clear.DIMENSION);
    final AbilityMenu menu;

    public EternalEdictVoice(String id) {
        this.id = id;
        this.menu = AbilityMenu.create(id + "_end").title("What becomes of it?").iconSize(40).ring(70);
        for (End end : End.values()) {
            menu.option(EternalEdictFx.SMALL + "end_" + end.icon, end.label, 0, 0, (player, level) -> EternalEdictJudgement.name(this, player, end))
                    .description(player -> describe(player, end));
            if (end != End.FORGIVEN) menu.lockedWhen(player -> EternalEdictJudgement.choseFriend(this, player));
        }
        ALL.add(this);
    }

    // =========================
    // Using it
    // =========================

    /** Opens the list. False, and they are told why, when there is nobody whose end they could name. Paid when an end is named. */
    public final boolean open(ServerPlayer player, ServerLevel sl) {
        return EternalEdictJudgement.open(this, player, sl);
    }

    /** Names this end now, for nothing. False, and they are told why, when it is named already. */
    public final boolean speak(ServerPlayer player, LivingEntity target, End end) {
        return EternalEdictJudgement.speak(this, player, target, end);
    }

    /** The end they named is undone. False: there was none. */
    public final boolean takeBack(ServerPlayer player, @Nullable String words) {
        return EternalEdictJudgement.takeBack(this, player, words);
    }

    /** What they named comes now, without the rest of the wait. False: there is none, or whoever it is for can't be found. */
    public final boolean hasten(ServerPlayer player) {
        return EternalEdictJudgement.hasten(this, player);
    }

    /** One of theirs is on its way. */
    public final boolean isSpoken(ServerPlayer player) {
        return spoken.has(player);
    }

    /** Whose end they have named, or null. */
    public final @Nullable UUID spokenFor(ServerPlayer player) {
        EternalEdictJudgement.Edict edict = spoken.get(player);
        return edict == null ? null : edict.target;
    }

    /** The timer it shows a player whose end is named. */
    final String onYou() {
        return id + "_on_you";
    }

    // =========================
    // What it asks for
    // =========================

    /** So many threads must be held of whose end is named. */
    protected int threads() {
        return 1;
    }

    /** Why they can name nothing now (null: they can). An end on its way can be taken back all the same. */
    protected @Nullable String refuses(ServerPlayer player) {
        return null;
    }

    /** Takes the price, once, when an end is named. False: it is not named (say why). */
    protected boolean pays(ServerPlayer player, LivingEntity target, End end) {
        return Spells.paySpirituality(player, EternalEdictJudgement.EDICT_COST);
    }

    // =========================
    // How strong its word is
    // =========================

    /** What the menu says of an end, to this player. */
    protected String describe(ServerPlayer player, End end) {
        return switch (end) {
            case DEATH -> "A death nothing softens. A boss loses 35% of its health. A player may still be saved by what saves from death.";
            case SLEEP -> "It sleeps for a minute, whatever is done to it (a boss 10 seconds). A player wakes at the third blow.";
            case EXILE -> "It is out of the world for a minute (bosses and players shorter), and comes back where it stood.";
            case SERVICE -> "It fights at your side for 3 minutes (a boss half as long). A player cannot harm you for a minute.";
            case FORGIVEN -> "Healed and cleansed. There is peace between you for a day, until one of you strikes the other.";
        };
    }

    /** It dies. False: the end finds no hold on it. */
    protected boolean kills(ServerPlayer player, LivingEntity target) {
        return EternalEdictJudgement.dies(player, target);
    }

    /** How long an end that passes lasts on this one, of so many ticks. */
    protected int lasts(ServerPlayer player, LivingEntity target, int ticks) {
        return ticks;
    }

    /** What a player whose end is named can hope for. */
    protected String undoes() {
        return "Only their death or their word undoes it.";
    }

    // =========================
    // Moments (for looks of its own, beside the Pathway's)
    // =========================

    /** It has been named, and comes in so many ticks. */
    protected void named(ServerPlayer player, LivingEntity target, End end, int ticks) {}

    /** It comes now. */
    protected void comes(ServerPlayer player, LivingEntity target, End end) {}

    /** It will not come. The target is null when it can't be found. */
    protected void undone(ServerPlayer player, @Nullable LivingEntity target) {}
}
