package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * The words of the laws, sewn into the air with thread (client/fate_spindle/EdictWords*). Server side.
 *
 *   SpindleEdictWords.speak(player, slot, words, radius, ticks, everyone)
 *        // whoever is within the radius sees them sewn large before their eyes, letter by letter; then they hang over the bearer (slot 0..2, one over
 *        // the other) and come undone when their time is over. Whoever is further off only sees them hang. everyone: underlined with a second thread
 *   SpindleEdictWords.struck(player, breaker)          // the words are jerked, red, and a thread out of them lashes round the breaker
 *   SpindleEdictWords.struck(player, slot, breaker)    // the same when it is known which law it was: only that one
 *   SpindleEdictWords.binds(player)                    // it was the writer who broke it
 *   SpindleEdictWords.ends(player, slot)               // it comes undone now
 *
 * At most 160 letters. Latin letters are sewn; words in another script are written by the game's own font in the same place.
 */
final class SpindleEdictWords {

    private SpindleEdictWords() {}

    static void speak(Player player, int slot, String words, double radius, int ticks, boolean everyone) {
        SpindleAround.speaks(player, slot, words, radius, ticks, everyone);
    }

    static void struck(Player player, LivingEntity breaker) { SpindleAround.lawStrikes(player, -1, breaker); }

    static void struck(Player player, int slot, LivingEntity breaker) { SpindleAround.lawStrikes(player, slot, breaker); }

    static void binds(Player player) { SpindleAround.lawStrikes(player, -1, player); }

    static void ends(Player player, int slot) { SpindleAround.lawEnds(player, slot); }
}
