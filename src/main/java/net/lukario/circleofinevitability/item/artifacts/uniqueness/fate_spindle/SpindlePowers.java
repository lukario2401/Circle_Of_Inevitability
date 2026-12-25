package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquePower;

/**
 * What R casts: the abilities of The Fate Spindle (part 1). connect() runs once, from FateSpindle's static block. Each part
 * registers its own in its own section only (small edits, pull first):
 *
 *   sealed("fatebender", "Fatebender", 4, 20, "Swap fates with ...", Fatebender::cast);          // works sealed and unsealed
 *   unsealed("the_fork", "The Fork", 5, 60, "Mark this moment ...", TheFork::press);             // only while the eye is open
 *   unsealedChoice("write_an_edict", "Write an Edict", 0, 0, "...", EdictDesk::open);           // asks first (UniquePower.choosing)
 *
 * id: short; it is saved as "fate_spindle/<id>" and its icon is textures/gui/fate_spindle/<id>.png (part 9 draws one for
 * every id below). sequence: the Sequence of the Pathway ability it stands for; the list shows the strongest first.
 * seconds: its own cooldown (0: none), started only when the caster returns true. A caster that returns false says why
 * itself (say(player, "...")): the framework adds nothing.
 *
 * R reaches the spindle only while it is held, so a caster never runs dormant; it still multiplies by
 * FateSpindle.power(player) (1, or 1.5 for the Pathway).
 *
 * The ids, so that every part and every icon agree (add one here when you need another):
 *   sealed     fate_symphony 8, fate_prying 7, words_of_fate 6, false_death 5, fatebender 4, fate_weaving 3,
 *              web_of_fate 2, blade_of_fate 1, set_the_anchor 9
 *   unsealed   write_an_edict 0, the_last_edict 0, the_fork 5, scar_the_past 2, new_fate 2, grand_symphony 8, tangle 4
 */
public final class SpindlePowers {
    private static boolean connected;

    private SpindlePowers() {}

    /** Declares every ability. Safe to call more than once. */
    static synchronized void connect() {
        if (connected) return;
        connected = true;

        // ---- part 2: Fate Prying
        sealed("fate_prying", "Fate Prying", 7, SpindleTuning.PRYING_EVERY_SECONDS, "For " + SpindleTuning.PRYING_SECONDS + " seconds a thread runs from every mob within "
                + Math.round(SpindleTuning.PRYING_RANGE) + " blocks to what it is going after, red when that is you. Only you see them, and those that hunt you are outlined. You gather a thread of up to "
                + SpindleTuning.PRYING_GATHERS + " enemies in view.", SpindlePrying::cast);
        // (end of part 2)

        // ---- part 3: Fate Weaving, Web of Fate, Scar the Past, Tangle
        sealedChoice("fate_weaving", "Fate Weaving", 3, SpindleTuning.FATE_COOLDOWN, FateWeaving.description(), FateWeaving::open);
        sealed("web_of_fate", "Web of Fate", 2, SpindleTuning.WEB_COOLDOWN, WebOfFate.description(), WebOfFate::cast);
        unsealed("scar_the_past", "Scar the Past", 2, SpindleTuning.SCAR_COOLDOWN, ScarThePast.description(), ScarThePast::cast);
        unsealedChoice("tangle", "Tangle", 4, SpindleTuning.TANGLE_COOLDOWN, Tangle.description(), Tangle::open);
        // (end of part 3)

        // ---- part 5: Write an Edict
        unsealedChoice(EdictDesk.POWER, "Write an Edict", 0, 0, "Speak a law of your own: whom it binds, when, and what follows. Within " + Math.round(SpindleTuning.EDICT_RANGE) + " blocks of you it holds for "
                + SpindleTuning.EDICT_LASTS / 20 + " s, " + SpindleTuning.EDICT_MOST + " at most at once, a new one every " + SpindleTuning.EDICT_WAIT / 20 + " s, and each adds to your Fate Debt. One for everyone binds you too, and is a third stronger. "
                + "A foe that breaks the same law " + SpindleTuning.EDICT_BREACHES + " times meets the Judge's blade.", EdictDesk::open);          // (free to open; the wait between two laws is Edicts.cooldownLeft's)
        // (end of part 5)

        // ---- part 6: False Death, Set the Anchor, The Fork
        sealed("false_death", "False Death", 5, SpindleTuning.FALSE_DEATH_EVERY_SECONDS, "You drop dead in front of everyone. A body of yours stays"
                + " behind for a minute: whatever hunts you goes for it, and all that is harmful on you falls onto it. You walk away unseen and quick for "
                + SpindleTuning.FALSE_DEATH_SECONDS + " s, or until you strike.", FalseDeaths::cast);
        sealed("set_the_anchor", "Set the Anchor", 9, 0, "Anchor your fate to the ground you stand on, in any world. Eternal Life brings you back"
                + " here. You have one anchor, and setting it again moves it. It takes firm ground with nothing harmful near.", FateAnchor::set);
        unsealed("the_fork", "The Fork", 5, 0, "Mark this moment. Cast it again within " + SpindleTuning.FORK_SECONDS + " s and time forks back: your"
                + " place, health and effects are what they were, and what you did to your enemies stays. Items are never touched. Once every "
                + SpindleTuning.FORK_EVERY_SECONDS + " s. A killing blow while the mark lasts takes the fork by itself, once every "
                + SpindleTuning.FORK_DEATH_EVERY_SECONDS / 60 + " min.", TheFork::press);
        // (end of part 6)

        // ---- part 7: Fate Symphony, Words of Fate, Fatebender, Grand Symphony, New Fate
        SpindleMusic.powers();
        // (end of part 7)

        // ---- part 8: Blade of Fate, The Last Edict
        sealed("blade_of_fate", "Blade of Fate", 1, SpindleTuning.BLADE_EVERY_SECONDS, "Cut the fate of the enemy you look at (" + Math.round(SpindleTuning.BLADE_RANGE) + " blocks): "
                + Math.round(SpindleTuning.BLADE_DAMAGE) + " damage that no armour softens, " + SpindleBlade.percent(SpindleTuning.BLADE_PER_THREAD) + " more for each thread you hold of it. Every buff and ward is gone, and nothing heals it for "
                + SpindleTuning.BLADE_NO_HEAL_SECONDS + " s. A boss loses " + SpindleBlade.percent(SpindleTuning.BLADE_BOSS_SHARE) + " of its health at most.", SpindleBlade::bladeOfFate);
        unsealedChoice("the_last_edict", "The Last Edict", 0, 0, "Name the end of one creature you hold " + SpindleTuning.LAST_EDICT_THREADS + " threads of; they are used up. After 30 s it comes: it dies (a boss loses "
                + SpindleBlade.percent(SpindleTuning.LAST_EDICT_BOSS_SHARE) + " of its health), sleeps, leaves the world for a minute, serves you for 3 minutes, or is forgiven. Your death undoes it. Cast it again to take your word back. Once every "
                + SpindleTuning.LAST_EDICT_EVERY_SECONDS / 60 + " minutes.", SpindleLastEdict::open);          // (it keeps its own wait, or the word could not be taken back)
        // (end of part 8)
    }

    /** An ability that works sealed and unsealed. */
    static void sealed(String id, String name, int sequence, int seconds, String description, UniquePower.Caster caster) {
        FateSpindle.UNIQUENESS.power(UniquePower.of(key(id), name, icon(id), sequence, seconds * 20, description, caster));
    }

    /** An ability that needs the open eye. */
    static void unsealed(String id, String name, int sequence, int seconds, String description, UniquePower.Caster caster) {
        FateSpindle.UNIQUENESS.power(UniquePower.of(key(id), name, icon(id), sequence, seconds * 20, description, caster), FateSpindle.UNSEALED);
    }

    /** As sealed, for one that asks first: its cooldown starts when the chooser runs 'done'. */
    static void sealedChoice(String id, String name, int sequence, int seconds, String description, UniquePower.Chooser chooser) {
        FateSpindle.UNIQUENESS.power(UniquePower.choosing(key(id), name, icon(id), sequence, seconds * 20, description, chooser));
    }

    /** As unsealed, for one that asks first: its cooldown starts when the chooser runs 'done'. */
    static void unsealedChoice(String id, String name, int sequence, int seconds, String description, UniquePower.Chooser chooser) {
        FateSpindle.UNIQUENESS.power(UniquePower.choosing(key(id), name, icon(id), sequence, seconds * 20, description, chooser), FateSpindle.UNSEALED);
    }

    /** The full id of one of its abilities: "fate_spindle/the_fork". */
    public static String key(String id) {
        return FateSpindle.ID + "/" + id;
    }

    /** The icon of one of its abilities (under textures/gui/). */
    public static String icon(String id) {
        return FateSpindle.ID + "/" + id;
    }

    /** A line over the hotbar, for a power that says why it did not go off (and for short news). */
    public static void say(net.minecraft.server.level.ServerPlayer player, String text) {
        player.sendOverlayMessage(net.minecraft.network.chat.Component.literal(text));
    }

    /** Casts one of its abilities as R would, without the cooldown or the list. For tests and for one part calling another's. */
    public static boolean castNow(net.minecraft.server.level.ServerPlayer player, String id) {
        UniquePower power = FateSpindle.UNIQUENESS.power(key(id));
        return power != null && power.chooser() == null && player.level() instanceof net.minecraft.server.level.ServerLevel level && power.cast(player, level);
    }
}
