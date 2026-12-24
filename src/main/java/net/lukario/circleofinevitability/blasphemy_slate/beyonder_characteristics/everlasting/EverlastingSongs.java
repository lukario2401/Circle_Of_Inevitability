package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.combat.HudCounter;
import net.lukario.circleofinevitability.combat.Performance;
import net.lukario.circleofinevitability.combat.Song;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.SpokenWords;
import net.lukario.circleofinevitability.combat.Voice;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Implanted;
import net.lukario.circleofinevitability.status.Resonance;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import java.util.List;

/**
 * Key 4, Song (Singer, Sequence 6; The Unsung 3): one melody for each gate, sung for as long as the spirituality lasts (combat/Song).
 * Four bars and a climax make a round, and every round swells. The climax wakes the singer's living Secret of the same gate in
 * whoever hears it. Another melody can take over at any time; from Sequence 4 the Mouthpieces go on with the one before.
 *
 * What each melody does is a table: EverlastingMelodies. Any creature can sing (sing(singer, ...)), Beyonder mobs do.
 */
final class EverlastingSongs implements EverlastingPart {

    // =========================
    // Costs (spirituality)
    // =========================
    static final int SONG_COST = 800, UNSUNG_COST = 15000;
    /** Every second. */
    static final int SONG_UPKEEP = 150, UNSUNG_UPKEEP = 2500;

    /** Bars in a round; the last is the climax. */
    static final int ROUND = 5, CLIMAX = ROUND - 1;
    static final double RANGE = 20, RANGE_PER_SEQUENCE = 2, RANGE_MOST = 32;
    static final int SWELL = 3;
    static final float SWELL_EACH = 0.15f, SLOW = 0.15f, HEAVY_BLOW = 0.25f;

    /** Kinds of living Secrets are called this and the gate's id (EverlastingSecrets). */
    static final String SECRET = "everlasting_secret_";
    private static final String SONG = "everlasting_song_", HUD = "everlasting_song";

    @Override
    public void setUp() {
        EverlastingMelodies.setUp();
    }

    static int cost(Heaven heaven) { return heaven == Heaven.FORMLESS ? UNSUNG_COST : SONG_COST; }
    static int upkeep(Heaven heaven) { return heaven == Heaven.FORMLESS ? UNSUNG_UPKEEP : SONG_UPKEEP; }

    static String description(Heaven heaven) {
        return EverlastingMelodies.of(heaven).description + " " + upkeep(heaven) + " spirituality a second.";
    }

    static String nameOf(Heaven heaven) { return SONG + heaven.id; }

    /** How far this one's songs carry: 20 blocks, 2 more for each Sequence past 6, 32 at most. */
    static double range(LivingEntity singer) {
        return Math.min(RANGE_MOST, RANGE + RANGE_PER_SEQUENCE * Math.max(0, Everlasting.SINGER - Everlasting.sequenceOf(singer)));
    }

    // =========================
    // Singing
    // =========================

    /** One of these melodies is sung by this one now. */
    static boolean isSinging(Entity who) {
        Song now = who == null ? null : Song.of(who);
        return now != null && now.name().startsWith(SONG);
    }

    /** Begins it, changes to it, or ends it if it is the one being sung. */
    static AbilityWheel.Result sing(ServerPlayer player, ServerLevel sl, Heaven heaven) {
        if (Song.isSinging(player, nameOf(heaven))) {
            stop(player);
            return AbilityWheel.Result.FREE;
        }
        if (Performance.of(player) != null) return Everlasting.refuse(player, "One thing at a time: you have only one mouth.");
        // a change of melody is free (the wheel asks isSinging), but not from a common one to The Unsung
        int extra = isSinging(player) && !Song.isSinging(player, nameOf(Heaven.FORMLESS)) ? cost(heaven) - SONG_COST : 0;
        if (extra > 0 && Spells.spiritualityOf(player) < Spells.costFor(player, extra)) {
            Spells.paySpirituality(player, extra);              // takes nothing, only says so
            return AbilityWheel.Result.REFUSED;
        }
        if (!sing(player, sl, heaven, 0)) return Everlasting.refuse(player, "You cannot sing now.");
        if (extra > 0) Spells.paySpirituality(player, extra);
        return AbilityWheel.Result.DONE;
    }

    /** Any creature begins this melody, or changes to it. It stops by itself after so many rounds (0: when it is told to). False: it cannot sing now. */
    static boolean sing(LivingEntity singer, ServerLevel sl, Heaven heaven, int rounds) {
        EverlastingMelodies.Melody melody = EverlastingMelodies.of(heaven);
        boolean goesOn = isSinging(singer) && Beyonder.hasSequence(singer, Everlasting.PHILOSOPHER) && !Voice.mouthpieces(singer).isEmpty();
        boolean begun = Song.of(singer, nameOf(heaven)).bars(EverlastingMelodies.BAR, ROUND).swell(SWELL, SWELL_EACH).slow(SLOW).heavyBlow(HEAVY_BLOW)
                .pay(20, () -> Spells.paySpirituality(singer, upkeep(heaven)))
                .second(goesOn)
                .onBar((song, bar) -> bar(song, melody, bar))
                .onClimax(song -> {
                    bar(song, melody, CLIMAX);
                    if (rounds > 0 && round(song) + 1 >= rounds) song.stop();
                })
                .onEnd((song, end) -> ended(song, melody, end))
                .start();
        if (!begun) return false;
        EverlastingFx.songStarts(sl, singer, heaven);
        if (melody.silent) Unnoticed.hide(singer, EverlastingMelodies.LASTS);
        show(singer, heaven, Song.of(singer));
        return true;
    }

    static void stop(LivingEntity singer) {
        if (isSinging(singer)) Song.of(singer).stop();
    }

    private static void ended(Song song, EverlastingMelodies.Melody melody, Song.End end) {
        LivingEntity singer = song.singer();
        if (melody.silent && !song.isSecond()) Unnoticed.end(singer);
        EverlastingFx.songEnds(song.level(), singer, melody.heaven, end == Song.End.BROKEN);
        if (!(singer instanceof ServerPlayer player) || song.isSecond() || end == Song.End.CHANGED) return;
        HudCounter.hide(player, HUD);
        if (end == Song.End.BROKEN) EverlastingOratory.over(player, "Your song is broken off.");
        if (end == Song.End.FADED) EverlastingOratory.over(player, "You are out of breath.");
    }

    private static void show(LivingEntity singer, Heaven heaven, Song song) {
        if (singer instanceof ServerPlayer player)
            HudCounter.show(player, HUD, EverlastingFx.SMALL + "sigil_" + heaven.id, heaven.melody(), song == null ? 0 : song.swell(), SWELL, EverlastingFx.glowOf(heaven));
    }

    // =========================
    // One bar
    // =========================

    private static void bar(Song song, EverlastingMelodies.Melody melody, int bar) {
        LivingEntity singer = song.singer();
        ServerLevel sl = song.level();
        List<LivingEntity> mouths = mouths(song, singer, sl);
        if (mouths.isEmpty()) {                                  // the second voice has nobody left to sing it
            song.stop();
            return;
        }
        Heaven heaven = melody.heaven;
        double range = range(singer);
        double reach = Voice.reach(singer, range);
        Sung sung = new Sung(singer, sl, heaven, song, bar, range);
        for (LivingEntity mouth : mouths) {
            if (sung.isClimax()) EverlastingFx.songClimax(sl, mouth, heaven, song.swell(), reach, song.isSecond());
            else EverlastingFx.songBar(sl, mouth, heaven, bar, song.swell(), reach, song.isSecond());
        }
        words(sung, melody, song, mouths);

        Resonance.addAll(singer, sung.enemies, melody.resonance * Math.min(1, sung.strength()));
        if (sung.isClimax()) wakeSecrets(sung);
        (sung.isClimax() ? melody.climax : melody.bar).accept(sung);

        sung.enemies(one -> EverlastingFx.songStrikes(sl, one, heaven, sung.isClimax()));
        if (!melody.silent) sung.friends(friend -> EverlastingFx.songHelps(sl, friend, heaven, sung.isClimax()));
        else if (!song.isSecond()) Unnoticed.hide(singer, EverlastingMelodies.LASTS);          // what it did to them gave it away: forgotten again
        if (!song.isSecond()) show(singer, heaven, song);
    }

    /** From whose mouths it sounds: the second voice is only the Mouthpieces', and leaves the first to the singer. */
    private static List<LivingEntity> mouths(Song song, LivingEntity singer, ServerLevel sl) {
        if (!song.isSecond()) return Song.secondOf(singer) != null ? List.of(singer) : Voice.mouths(singer, sl);
        return Voice.mouths(singer, sl).stream().filter(mouth -> mouth != singer).toList();
    }

    /** Which round it is in: 0 for the first. */
    private static int round(Song song) {
        return Math.max(0, song.ticksSung() - 1) / (ROUND * EverlastingMelodies.BAR);
    }

    private static void words(Sung sung, EverlastingMelodies.Melody melody, Song song, List<LivingEntity> mouths) {
        String line = melody.line(round(song), sung.bar);
        if (line.isEmpty()) return;
        if (!melody.silent) {
            SpokenWords.say(mouths.getFirst(), line, EverlastingFx.glowOf(sung.heaven));
            return;
        }
        // nobody hears a song: one of those who do says something instead
        if (!sung.enemies.isEmpty()) SpokenWords.say(sung.enemies.get(sung.singer.getRandom().nextInt(sung.enemies.size())), line, EverlastingOratory.ANSWERED);
    }

    /** The living Secrets of the same gate in whoever hears it do their worst; for The Unsung every one of the singer's. */
    static void wakeSecrets(Sung sung) {
        for (Implanted secret : List.copyOf(Implanted.of(sung.singer))) {
            String kind = secret.kind().id;
            if (!secret.isLiving() || !kind.startsWith(SECRET) || sung.heaven != Heaven.FORMLESS && !kind.equals(SECRET + sung.heaven.id)) continue;
            if (sung.enemies.contains(secret.host()) && secret.host().isAlive()) secret.wake(Math.min(1, sung.strength()));
        }
    }

    // =========================
    // Events
    // =========================

    @Override
    public void serverTick(long time) {
        if (time % 20 == 0) EverlastingMelodies.sweep(time);
    }

    /** A War Song in the blood. */
    @Override
    public void hurt(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity one) || one == event.getEntity()) return;
        float more = EverlastingMelodies.roused(one);
        if (more > 0) event.setAmount(event.getAmount() * (1 + more));
    }

    @Override
    public void clearState(Player player) {
        stop(player);
        EverlastingMelodies.forget(player);
    }

    @Override
    public void leaves(ServerPlayer player) {
        clearState(player);
    }

    @Override
    public void stops() {
        EverlastingMelodies.stops();
    }
}
