package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.combat.AimCreature;
import net.lukario.circleofinevitability.combat.HudCounter;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Voice;
import net.lukario.circleofinevitability.status.Resonance;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.UUID;

/**
 * The voice itself, and how deep it sits: what this Pathway adds to the shared rules of combat/Voice and status/Resonance, and what a
 * Commentator sees of it.
 *
 *   8  Commentator's Ear   looking at a creature shows how deep their voice sits in it: "Moved 63" and rings round its head
 *   7  Carrying Voice      everything they say or sing carries CARRIES blocks further
 *   6  Perfect Pitch       they fade from a head half as fast
 *   1  Voice of the Heart  their voice sounds in the heart (no wall, water, deafness or sleep keeps it out), and never fades
 */
final class EverlastingGaze implements EverlastingPart {

    static final double CARRIES = 4;
    static final double PERFECT_PITCH_FADE = 0.5;

    static final double RANGE = 48, ANGLE = 6;
    private static final int EVERY = 10;
    private static final String HUD = "everlasting_resonance";

    /** What the counter of each player says now. */
    private static final Map<UUID, String> SHOWN = PlayerMap.untilLogout();

    @Override public void setUp() {
        Voice.addInner(speaker -> Everlasting.isEverlasting(speaker, Everlasting.VOICE));
        Voice.addReach(speaker -> Everlasting.isEverlasting(speaker, Everlasting.ORATOR) ? CARRIES : 0);
        Resonance.addFade((speaker, listener) -> {
            if (!(listener.level() instanceof ServerLevel sl)) return 1;
            LivingEntity one = Resonance.find(sl, speaker);
            if (one == null || !Everlasting.isEverlasting(one, Everlasting.SINGER)) return 1;
            return Everlasting.isEverlasting(one, Everlasting.VOICE) ? 0 : PERFECT_PITCH_FADE;
        });
        Resonance.addListener((speaker, listener, before, now) -> {
            if (now.ordinal() > before.ordinal() && listener.level() instanceof ServerLevel sl && Everlasting.isEverlasting(speaker, Everlasting.INITIATOR))
                EverlastingFx.resonanceStage(sl, speaker, listener, now);
        });
    }

    @Override public void tick(ServerPlayer player, ServerLevel sl) {
        if (player.tickCount % EVERY != 0 || !Everlasting.isEverlasting(player, Everlasting.COMMENTATOR)) return;
        LivingEntity target = AimCreature.pick(player, sl, RANGE, ANGLE);
        int depth = target == null ? 0 : (int) Resonance.of(player, target);
        if (depth == 0) {
            say(player, "", 0);
            return;
        }
        Resonance.Stage stage = Resonance.stage(player, target);
        say(player, switch (stage) {                                      // short: there is little room beside the hotbar
            case SILENT -> "Resonance " + depth;
            case ENTHRALLED -> stage.title;
            default -> stage.title + " " + depth;
        }, rgb(stage));
        EverlastingFx.resonance(player, target, stage);
    }

    /** From the lilac of a first word to the gold-white of a voice that is all they hear. */
    private static int rgb(Resonance.Stage stage) {
        return switch (stage) {
            case SILENT -> 0x9A93B8;
            case LISTENING -> 0xCDBBFF;
            case MOVED -> 0xD9C2F4;
            case CONVINCED -> 0xF0DCDD;
            case ENTHRALLED -> 0xFFF1C9;
        };
    }

    private static void say(ServerPlayer player, String words, int rgb) {
        if (words.equals(SHOWN.getOrDefault(player.getUUID(), ""))) return;
        SHOWN.put(player.getUUID(), words);
        if (words.isEmpty()) HudCounter.hide(player, HUD);
        else HudCounter.show(player, HUD, EverlastingFx.SMALL + "resonance", words, 0, HudCounter.COLOUR_ONLY, rgb);
    }

    @Override public void clearState(Player player) {
        SHOWN.remove(player.getUUID());
        HudCounter.hide(player, HUD);
    }

    @Override public void stops() {
        SHOWN.clear();
    }
}
