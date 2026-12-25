package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.SightLimit;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.status.Blind;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;

/**
 * Blind Musician (part 10, sealed and unsealed): every minute or two (SpindleTuning.BLIND_*) the world goes dark for a few
 * seconds. One low note falls a second before, so whoever listens can step back in time. Dormant it comes half as often.
 *
 * It is a SightLimit and no Blindness effect: milk does not wash it off, and an Eternal Edict Beyonder of Sequence 2, whom nothing blinds,
 * pays it like anyone (what their threads show them they still see). It never falls on top of another darkness, nor right after the spindle
 * was unsealed, sealed or picked up; then it waits a little. Eyes that are closed already (Close Your Eyes) see no difference.
 */
public final class BlindMusician implements UniquenessDrawback {

    public static final BlindMusician PRICE = new BlindMusician();

    /** Seconds left until the next one, in the spindle's saved state on the player. */
    static final String LEFT = "fate_spindle/blind_in";
    /** The SightLimit's name. */
    static final String DARK = "fate_spindle_blind";
    private static final int RGB = 0x000000;
    /** The note falls this many ticks before. */
    static final int WARNS = 20;
    /** Something else made it dark already: tried again so many seconds later. */
    private static final int AGAIN_SECONDS = 5;

    /** Who heard the note, and whose sight goes next. */
    private static final PlayerMap<Boolean> COMING = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);

    private BlindMusician() {}

    /** Once, from SpindlePrices. */
    static void connect() {
        FateSpindle.onEnd((player, why) -> {
            if (why == FateSpindle.End.SEALED) return;                          // it is a price of the sealed half too
            COMING.remove(player);
            SightLimit.lift(player, DARK);
            SpindlePrices.holdOff(player, LEFT, SpindleTuning.BLIND_NOT_WITHIN_SECONDS);
        });
    }

    @Override
    public Component describe() {
        return Component.literal("Blind Musician: every " + SpindleTuning.BLIND_LEAST_SECONDS + " to " + SpindleTuning.BLIND_MOST_SECONDS + " s the world goes dark for "
                + SpindleTuning.BLIND_SECONDS + " s, half as often while you do not hold the spindle. You hear a low note just before. Nothing cures it.");
    }

    @Override
    public void second(Wielder w) {
        second(w, w.player().getRandom());
    }

    /** One second; true when the note fell. */
    static boolean second(Wielder w, RandomSource random) {
        if (!UniquenessItem.active(PRICE, w)
                || !SpindlePrices.waited(w, LEFT, SpindleTuning.BLIND_LEAST_SECONDS, SpindleTuning.BLIND_MOST_SECONDS, random)) return false;
        if (isDark(w.player())) {
            SpindlePrices.holdOff(w.player(), LEFT, AGAIN_SECONDS);
            return false;
        }
        warns(w);
        return true;
    }

    /** Switched open or closed: not right now. */
    @Override
    public void modeSwitched(Wielder w, int to) {
        COMING.remove(w.player());
        SpindlePrices.holdOff(w.player(), LEFT, SpindleTuning.BLIND_NOT_WITHIN_SECONDS);
    }

    /** They see little enough as it is. */
    private static boolean isDark(ServerPlayer player) {
        return player.hasEffect(MobEffects.BLINDNESS) || player.hasEffect(MobEffects.DARKNESS) || Blind.isBlind(player)
                || SightLimit.of(player) <= SpindleTuning.BLIND_SEES * 2;
    }

    private static void warns(Wielder w) {
        ServerPlayer player = w.player();
        ServerLevel level = w.level();
        SpindlePrices.next(player, LEFT);
        COMING.put(player, true);
        w.hear(SoundEvents.NOTE_BLOCK_FLUTE.value(), .6f, .5f);
        SpindlePrices.tell(player, "One low note, and the light goes out of it.");
        Later.run(level, WARNS, () -> {
            if (COMING.remove(player) != null && Spells.casterStillHere(player, level)) falls(player);
        });
    }

    /** It goes dark. False when nothing came of it: spared, put away, or dark already. */
    static boolean falls(ServerPlayer player) {
        Wielder w = SpindlePrices.wielder(player);
        if (w == null || !UniquenessItem.active(PRICE, w) || isDark(player)) return false;
        int ticks = SpindleTuning.BLIND_SECONDS * 20;
        w.reveal(PRICE);
        SightLimit.set(player, DARK, SpindleTuning.BLIND_SEES, RGB, ticks);
        FateSpindleFx.blind(player, ticks);
        return true;
    }
}
