package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.network.CSpokenWordsPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * SpokenWords: what someone says, written in the air over their mouth. It appears letter by letter, hangs there for a moment,
 * drifts up and fades. Everyone near sees it, the speaker too (in third person, and small at the lower edge of their view in
 * first person). For orders, taunts, songs, prayers, a mob that announces its spell. For players and mobs, from any class:
 *
 *   SpokenWords.say(speaker, "Leaving already?", 0xFFF1C9);                 // for as long as it takes to read
 *   SpokenWords.say(speaker, "KNEEL.", 0xB4483C, 30, 1.6f);                  // 1.5 seconds, 1.6 times as large
 *   SpokenWords.whisper(player, speaker, "...who are you?", 0xCDBBFF);       // only this one player sees it
 *   SpokenWords.at(sl, spot, "Nothing.", 0xFFFFFF, 40, 2f);                  // over a place
 *   SpokenWords.at(player, spot, "Nothing.", 0xFFFFFF, 40, 2f);              // over a place, for this one player, from any distance
 *
 * A new line pushes the ones before it up; no more than three hang over one mouth. How large it is, is how loud it is: a line of
 * the usual size is read from READ_RANGE blocks, one twice as large from twice as far, a small one (0.5) only close by. The speaker
 * always reads their own. It hangs in the world, so a wall hides it. Lines longer than MAX_LENGTH are cut.
 *
 * Only a look: nothing is sent to the chat, no entity is made on the server, and it works the same for a speaker that dies or leaves in the
 * middle of a word (the words stay where the mouth was). Who HEARS it is another question: combat/Voice.
 * Drawn by client/ClientSpokenWords.
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
public final class SpokenWords {

    /** From how far a line of the usual size is read, and the least and most a small or a great one is. */
    public static final double READ_RANGE = 24, READ_LEAST = 8, READ_MOST = 96;
    /** Letters in one line of words. */
    public static final int MAX_LENGTH = 160;
    /** The size limits of a line. */
    private static final float SMALLEST = 0.4f, LARGEST = 5f;

    private SpokenWords() {}

    /** For as long as it takes to read. */
    public static void say(Entity speaker, String words, int rgb) { say(speaker, words, rgb, timeToRead(words), 1f); }

    /** For so many ticks, and so many times as large as usual (and read from as much further away). */
    public static void say(Entity speaker, String words, int rgb, int ticks, float size) {
        if (!(speaker.level() instanceof ServerLevel sl) || words.isBlank()) return;
        send(sl, speaker, over(speaker), words, rgb, ticks, size);
    }

    /** Only this player sees it. */
    public static void whisper(ServerPlayer viewer, Entity speaker, String words, int rgb) {
        if (words.isBlank() || viewer.level() != speaker.level()) return;
        PacketHandler.sendToPlayer(new CSpokenWordsPacket(speaker.getId(), over(speaker), cut(words), rgb, timeToRead(words), 1f), viewer);
    }

    /** Over a place, with nobody there to say it. */
    public static void at(ServerLevel sl, Vec3 spot, String words, int rgb, int ticks, float size) {
        if (!words.isBlank()) send(sl, null, spot, words, rgb, ticks, size);
    }

    /** The same for one player only, however far away it is: for what everybody sees at a place of their own. */
    public static void at(ServerPlayer viewer, Vec3 spot, String words, int rgb, int ticks, float size) {
        if (!words.isBlank()) PacketHandler.sendToPlayer(new CSpokenWordsPacket(CSpokenWordsPacket.NOBODY, spot, cut(words), rgb, Math.max(1, ticks), Math.clamp(size, SMALLEST, LARGEST)), viewer);
    }

    /** 1.5 to 5 seconds, by how long it is. */
    public static int timeToRead(String words) { return Math.clamp(24 + words.length() * 2L, 30, 100); }

    private static void send(ServerLevel sl, Entity speaker, Vec3 at, String words, int rgb, int ticks, float size) {
        float large = Math.clamp(size, SMALLEST, LARGEST);
        double range = Math.clamp(READ_RANGE * large, READ_LEAST, READ_MOST);
        var packet = new CSpokenWordsPacket(speaker == null ? CSpokenWordsPacket.NOBODY : speaker.getId(), at, cut(words), rgb, Math.max(1, ticks), large);
        for (ServerPlayer viewer : sl.players())
            if (viewer == speaker || viewer.distanceToSqr(at) <= range * range) PacketHandler.sendToPlayer(packet, viewer);
    }

    private static Vec3 over(Entity speaker) { return speaker.position().add(0, speaker.getBbHeight(), 0); }

    private static String cut(String words) { return words.length() <= MAX_LENGTH ? words : words.substring(0, MAX_LENGTH - 3) + "..."; }
}
