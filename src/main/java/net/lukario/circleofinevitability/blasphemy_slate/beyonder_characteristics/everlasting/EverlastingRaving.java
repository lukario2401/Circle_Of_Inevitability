package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.SpokenWords;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Resonance;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Key 7: The Inextinguishable Ravings (Everlasting, Sequence 0). The Formless Door stands open in the sky over the spot where they were
 * called, and what is behind it speaks: five sentences, one every 4 seconds. Each is heard by every enemy within 64 blocks, behind any
 * wall and with no ears at all: 40 damage, 25 Resonance and one of the caster's Secrets, of a kind the heart has room for. After the
 * last one whoever is Enthralled and under 40% of its health ends (a boss loses 10% of it); all the others take 150.
 *
 * The caster walks about and fights meanwhile. Nothing breaks it off but their death (or that they leave the world it stands in).
 * Any creature can call them: speak(caster, sl, sentences, radius, yields). With 'yields' above 0 each blow counts: every such share of
 * the caster's health it loses strikes out one sentence, and with none left the last word is never said. That is the answer to a mob's.
 */
final class EverlastingRaving implements EverlastingPart {

    // =========================
    // Costs (spirituality)
    // =========================
    /** All they have: a full bar is 78400. */
    static final int RAVINGS_COST = 78000;

    static final double RADIUS = 64;
    static final int SENTENCES = 5;
    /** The door needs this long to open, a sentence comes this often, and this long after the last one it is over (ticks). */
    static final int OPENS = 40, EVERY = 80, FADES = 40;
    static final float SENTENCE = 40, SENTENCE_RESONANCE = 25;
    /** The end: under this share of health the Enthralled end, a boss loses this share, and the others take this much. */
    static final float ENDS_UNDER = 0.40f, BOSS_LOSES = 0.10f, REST = 150;

    /** How far from whoever reads it what it says is written (blocks, under the mouth in their door), and how large: larger with each sentence. */
    private static final double SKY = 24;
    private static final float SIZE = 2.6f, LOUDER = 0.3f;
    private static final int READ = 76;

    private static final String HUD = "everlasting_the_ravings";
    private static final int VOICE = EverlastingFx.VOICE & 0xFFFFFF, LILAC = EverlastingFx.LILAC & 0xFFFFFF;

    /** What it says: one of each line, in this order. Nobody should think about them for long. */
    private static final String[][] SAID = {
            {"You have been here before. You asked not to be told.", "Somebody is thinking this with your voice.", "You were not listening. You were being read."},
            {"Count your thoughts. One of them is mine.", "The word you forgot this morning was a name.", "There is one more of you than there was."},
            {"The door is not up there. You are down there.", "Nobody taught you to be afraid of this sentence.", "Look behind you. Not there. Behind you."},
            {"This is the second time you hear this. There was no first.", "Your shadow has heard enough. It is leaving.", "Try to remember who told you your name."},
            {"When it is quiet, do not notice.", "You will repeat this. They will ask who is speaking.", "I have never said anything. You have."}};

    /** The door, while it is open. */
    private static final class Speech {
        final LivingEntity caster;
        final ServerLevel sl;
        final Vec3 centre;
        final double radius;
        final float yields;
        final long began;
        int sentences, said;
        float harm;

        Speech(LivingEntity caster, ServerLevel sl, int sentences, double radius, float yields) {
            this.caster = caster;
            this.sl = sl;
            this.centre = caster.position();
            this.radius = radius;
            this.yields = yields;
            this.began = sl.getGameTime();
            this.sentences = sentences;
        }

        /** When the next sentence is due, or the end (ticks from the beginning). */
        int due() { return said < sentences ? OPENS + said * EVERY : OPENS + (said - 1) * EVERY + FADES; }
    }

    private static final Map<UUID, Speech> SPEAKING = new HashMap<>();

    // =========================
    // Calling it
    // =========================

    static AbilityWheel.Result theInextinguishableRavings(ServerPlayer player, ServerLevel sl) {
        if (!speak(player, sl, SENTENCES, RADIUS, 0)) return Everlasting.refuse(player, "The door is open already.");
        HudTimer.show(player, HUD, "The door is open", ticks(SENTENCES), LILAC);
        return AbilityWheel.Result.DONE;
    }

    /** How long so many sentences take, from the opening to the end. */
    static int ticks(int sentences) { return OPENS + (sentences - 1) * EVERY + FADES; }

    static boolean isSpeaking(LivingEntity caster) { return SPEAKING.containsKey(caster.getUUID()); }

    /** How many sentences are still to come. */
    static int sentencesLeft(LivingEntity caster) {
        Speech speech = SPEAKING.get(caster.getUUID());
        return speech == null ? 0 : speech.sentences - speech.said;
    }

    /** The door opens over any creature. False: one stands open for it already. */
    static boolean speak(LivingEntity caster, ServerLevel sl, int sentences, double radius, float yields) {
        if (!caster.isAlive() || sentences <= 0 || isSpeaking(caster)) return false;
        SPEAKING.put(caster.getUUID(), new Speech(caster, sl, sentences, radius, yields));
        EverlastingFxHighest.doorInTheSky(sl, caster, caster.position(), ticks(sentences));
        return true;
    }

    // =========================
    // What it says
    // =========================

    /** Every enemy it reaches: no wall, no water, no deaf ear keeps it out, and what has no mind is only shaken by it. */
    private static List<LivingEntity> reached(Speech speech) {
        List<LivingEntity> all = new ArrayList<>(Spells.enemiesAround(speech.caster, speech.sl, speech.centre, speech.radius));
        all.removeIf(one -> !EverlastingCreeds.isAgainst(speech.caster, one));
        return all;
    }

    private static void sentence(Speech speech) {
        int number = speech.said++, line = Math.min(number, SAID.length - 1);
        String words = EverlastingOratory.pick(speech.caster, SAID[line]);
        for (ServerPlayer player : speech.sl.players()) {
            Vec3 under = EverlastingFxSky.underTheMouth(speech.centre, player, SKY);     // everybody has a door of their own
            if (under != null) SpokenWords.at(player, under, words, VOICE, READ, SIZE + LOUDER * line);
            if (player.position().distanceToSqr(speech.centre) <= speech.radius * speech.radius) SpokenWords.whisper(player, player, words, LILAC);     // under a roof as well: it speaks in their heads
        }
        EverlastingFxHighest.ravingSentence(speech.sl, speech.centre, line, speech.radius);
        List<LivingEntity> hearing = reached(speech);
        for (LivingEntity one : hearing) Spells.strike(speech.caster, one, SENTENCE * Everlasting.might(speech.caster, one, Everlasting.EVERLASTING));
        hearing.removeIf(one -> !one.isAlive());
        Resonance.addAll(speech.caster, hearing, SENTENCE_RESONANCE);
        for (LivingEntity one : hearing) plant(speech.caster, one);
    }

    /** One Secret, of a kind that is not in there yet. The Door is not given away. */
    private static void plant(LivingEntity caster, LivingEntity host) {
        List<Heaven> gates = new ArrayList<>(Heaven.all());
        gates.remove(Heaven.FORMLESS);
        Util.shuffle(gates, caster.getRandom());
        for (Heaven heaven : gates) if (EverlastingSecrets.implant(caster, host, heaven) != null) return;
    }

    /** The last word, and the door shuts. */
    private static void lastWord(Speech speech) {
        for (LivingEntity one : reached(speech)) {
            boolean taken = Resonance.atLeast(speech.caster, one, Resonance.Stage.ENTHRALLED) && one.getHealth() < one.getMaxHealth() * ENDS_UNDER;
            boolean ends = taken && !Spells.isBoss(one);
            EverlastingFxHighest.ravingTakes(speech.sl, one, ends);
            if (ends) Spells.execute(speech.caster, one);
            else if (taken) Spells.strikeTrue(speech.caster, one, one.getMaxHealth() * BOSS_LOSES);
            else Spells.strike(speech.caster, one, REST * Everlasting.might(speech.caster, one, Everlasting.EVERLASTING));
        }
        shut(speech);
    }

    private static void shut(Speech speech) {
        if (SPEAKING.remove(speech.caster.getUUID()) == null) return;
        EverlastingFxHighest.ravingEnds(speech.sl, speech.centre, speech.radius);
        if (speech.caster instanceof ServerPlayer player) HudTimer.hide(player, HUD);
    }

    // =========================
    // Moments
    // =========================

    @Override public void serverTick(long time) {
        if (SPEAKING.isEmpty()) return;
        for (Speech speech : List.copyOf(SPEAKING.values())) {
            if (!Spells.casterStillHere(speech.caster, speech.sl)) shut(speech);
            else if (speech.sl.getGameTime() - speech.began >= speech.due()) {
                if (speech.said < speech.sentences) sentence(speech);
                else lastWord(speech);
            }
        }
    }

    /** A blow makes a mob lose the thread. */
    @Override public void damaged(LivingDamageEvent event) {
        if (SPEAKING.isEmpty() || event.getAmount() <= 0) return;
        Speech speech = SPEAKING.get(event.getEntity().getUUID());
        if (speech == null || speech.yields <= 0) return;
        float each = speech.caster.getMaxHealth() * speech.yields;
        speech.harm += event.getAmount();
        for (; speech.harm >= each; speech.harm -= each) {
            if (speech.said >= speech.sentences) {                                     // nothing is left to be said, so neither is the last word
                shut(speech);
                return;
            }
            SpokenWords.say(speech.caster, "...", LILAC);
            if (--speech.sentences > speech.said) continue;
            shut(speech);
            return;
        }
    }

    /** The door shuts at once, without a last word. */
    static void clear(LivingEntity caster) {
        Speech speech = SPEAKING.get(caster.getUUID());
        if (speech != null) shut(speech);
    }

    @Override public void clearState(Player player) { clear(player); }

    @Override public void leaves(ServerPlayer player) { clearState(player); }

    @Override public void stops() { SPEAKING.clear(); }
}
