package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.LowSequenceCosts;
import net.lukario.circleofinevitability.combat.BodyPose;
import net.lukario.circleofinevitability.combat.CurrentFoe;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Performance;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.PlayerMap.Clear;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.network.LadderPacket;
import net.lukario.circleofinevitability.network.LadderPacket.Gift;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Midoro's Worship: the Initiator kneels, something of them climbs out of the body, and the ladder of seven gates stands before them
 * (client/everlasting/LadderScreen). Some gates glimmer: those can be opened, for good, as long as there is room (Gates). Whoever has
 * no room left can close one for another. A blow throws them off the ladder.
 *
 * With nothing left to open they rest there: Contemplation. Friends who sneak close by are taken along, and each keeps one insight
 * for a while. The screen only shows and asks; every click is decided here (change).
 */
public final class EverlastingLadder implements EverlastingPart {

    // =========================
    // Costs (spirituality)
    // =========================
    static final int WORSHIP_COST = LowSequenceCosts.SEQ9_NORMAL;

    // =========================
    // Numbers (ticks, blocks)
    // =========================
    static final int KNEEL = 60, FIGHT = 160;
    static final double KNEEL_STILL = 0.6;
    static final int CONTEMPLATION = 3600;
    static final float CONTEMPLATION_REGEN = 0.5f;
    static final double FRIENDS_NEAR = 4;
    static final int FRIENDS_KEEP = 12000;

    static final String WORSHIP = "everlasting_worship";
    private static final String CONTEMPLATES = "everlasting_contemplation";

    /** One ascent: what glimmers in it, who came along, and whether a gate was opened. */
    private static final class Ascent {
        final List<Heaven> offered;
        final List<ServerPlayer> friends;
        boolean opened;

        Ascent(List<Heaven> offered, List<ServerPlayer> friends) {
            this.offered = offered;
            this.friends = friends;
        }
    }

    private static final Map<UUID, Ascent> CLIMBING = PlayerMap.clearedOn(Clear.LOGOUT, Clear.DEATH, Clear.DIMENSION);

    // =========================
    // Kneeling
    // =========================

    static AbilityWheel.Result midorosWorship(ServerPlayer player, ServerLevel sl) {
        if (CurrentFoe.inFight(player, FIGHT)) return Everlasting.refuse(player, "Nobody can worship in the middle of a fight.");
        if (CLIMBING.containsKey(player.getUUID())) return Everlasting.refuse(player, "You are on the ladder already.");
        boolean kneels = Performance.of(player, WORSHIP).finale(KNEEL).still(KNEEL_STILL)
                .onFinale(() -> climb(player, sl))
                .onEnd(end -> {
                    BodyPose.release(player);
                    if (end == Performance.End.FINISHED) return;
                    EverlastingFx.worshipEnds(sl, player);
                    Spells.tell(player, Component.literal("You are back in your body."));
                }).start();
        if (!kneels) return Everlasting.refuse(player, "You cannot kneel down now.");
        BodyPose.hold(player, Pose.CROUCHING);
        EverlastingFx.worship(sl, player, KNEEL);
        return AbilityWheel.Result.DONE;
    }

    /** The ladder stands before them. */
    static void climb(ServerPlayer player, ServerLevel sl) {
        CLIMBING.put(player.getUUID(), new Ascent(Gates.offered(player), companions(player, sl)));
        show(player, "", "");
    }

    static boolean isClimbing(Player player) {
        return CLIMBING.containsKey(player.getUUID());
    }

    /** Friends who kneel beside them. */
    private static List<ServerPlayer> companions(ServerPlayer player, ServerLevel sl) {
        return new ArrayList<>(sl.getPlayers(one -> one != player && one.isAlive() && one.isShiftKeyDown()
                && one.distanceToSqr(player) <= FRIENDS_NEAR * FRIENDS_NEAR && Spells.isFriend(player, one)));
    }

    // =========================
    // What the screen asks for
    // =========================

    /** A gate was clicked: open this one, close that one, or one in the place of the other ("": neither). */
    public static void clicked(ServerPlayer player, String open, String close) {
        Ascent ascent = CLIMBING.get(player.getUUID());
        if (ascent == null || !player.isAlive()) {
            PacketHandler.sendToPlayer(LadderPacket.shut(), player);
            return;
        }
        String why = change(player, open, close);
        show(player, why == null ? open : "", why == null ? "" : why);
    }

    /** Does it, or says why not (nothing has changed then). */
    static @Nullable String change(ServerPlayer player, String open, String close) {
        Ascent ascent = CLIMBING.get(player.getUUID());
        if (ascent == null || !(player.level() instanceof ServerLevel sl)) return "The ladder is gone.";
        if (!Everlasting.isEverlasting(player, Everlasting.INITIATOR)) return "This ladder is not yours.";
        Heaven opening = Heaven.byId(open), closing = Heaven.byId(close);
        if (opening == null && !open.isEmpty() || closing == null && !close.isEmpty() || opening == null && closing == null) return "There is no such gate.";
        String why = opening != null ? cannotOpen(player, ascent, opening, closing) : ascent.offered.isEmpty() ? "There is nothing you could open instead." : null;
        if (why == null && closing != null) why = cannotClose(player, closing);
        if (why != null) return why;

        if (closing != null) {
            Gates.close(player, closing);
            ascent.offered.add(closing);                             // they may think better of it
            EverlastingFx.gateCloses(sl, player, closing);
        }
        if (opening != null && Gates.open(player, opening)) {
            ascent.offered.remove(opening);
            ascent.opened = true;
            EverlastingFx.gateOpens(sl, player, opening);
            Spells.tell(player, Component.literal((opening == Heaven.FORMLESS ? "The Formless Door" : "The " + opening.name) + " is open to you. " + opening.insight()));
        }
        return null;
    }

    private static @Nullable String cannotOpen(ServerPlayer player, Ascent ascent, Heaven opening, @Nullable Heaven closing) {
        if (Gates.isOpen(player, opening)) return "It is open already.";
        if (Everlasting.sequenceOf(player) > opening.sequence()) return "Not before Sequence " + opening.sequence() + ".";
        if (!ascent.offered.contains(opening)) return "It does not answer you this time.";
        if (opening == Heaven.FORMLESS) return closing == null ? null : "That door needs no room.";
        return Gates.roomLeft(player) <= 0 && closing == null ? "There is no room for another gate. Choose one to close for it." : null;
    }

    private static @Nullable String cannotClose(ServerPlayer player, Heaven closing) {
        if (closing == Heaven.FORMLESS) return "Nobody closes that one.";
        if (!Gates.isOpen(player, closing)) return "It is closed already.";
        return Gates.roomLeft(player) > 0 ? "There is still room. Nothing has to be closed." : null;
    }

    /** They climb down: whoever came along keeps an insight, and with nothing left to open they stay in Contemplation. */
    public static void leave(ServerPlayer player) {
        Ascent ascent = CLIMBING.remove(player.getUUID());
        if (ascent == null || !player.isAlive() || !(player.level() instanceof ServerLevel sl)) return;
        Gates.ascended(player);
        EverlastingFx.worshipEnds(sl, player);
        for (ServerPlayer friend : ascent.friends) if (friend.isAlive() && !friend.hasDisconnected()) share(player, friend, sl);
        if (nothingLeft(player)) contemplate(player, sl);
    }

    static boolean nothingLeft(ServerPlayer player) {
        return Gates.roomLeft(player) <= 0 && (Everlasting.sequenceOf(player) > Heaven.FORMLESS.sequence() || Gates.isOpen(player, Heaven.FORMLESS));
    }

    private static void contemplate(ServerPlayer player, ServerLevel sl) {
        Timers.start(player, CONTEMPLATES, CONTEMPLATION);
        HudTimer.show(player, CONTEMPLATES, "Contemplation", CONTEMPLATION, EverlastingFx.LILAC & 0xFFFFFF);
        EverlastingFx.contemplation(sl, player);
    }

    static boolean contemplates(ServerPlayer player) {
        return Timers.active(player, CONTEMPLATES);
    }

    /** One of their insights goes with a friend, one the friend does not have if there is any. Null: there is none to give. */
    static @Nullable Heaven share(ServerPlayer player, ServerPlayer friend, ServerLevel sl) {
        List<Heaven> open = Gates.open(player), news = new ArrayList<>(open);
        news.removeIf(heaven -> Gates.hasInsight(friend, heaven));
        if (news.isEmpty()) news = open;
        if (news.isEmpty()) return null;
        Heaven heaven = news.get(player.getRandom().nextInt(news.size()));
        Gates.lend(friend, heaven, FRIENDS_KEEP);
        EverlastingFx.insightShared(sl, friend, heaven);
        HudTimer.show(friend, "everlasting_lent_" + heaven.id, heaven.name, FRIENDS_KEEP, heaven.rgb);
        Spells.tell(friend, Component.literal(player.getName().getString() + " has shown you " + (heaven == Heaven.FORMLESS ? "" : "the ") + heaven.name + ". For 10 minutes: " + heaven.insight()));
        return heaven;
    }

    // =========================
    // What the screen shows
    // =========================

    private static void show(ServerPlayer player, String vision, String said) {
        PacketHandler.sendToPlayer(shown(player, vision, said), player);
    }

    static LadderPacket shown(ServerPlayer player, String vision, String said) {
        Ascent ascent = CLIMBING.get(player.getUUID());
        int sequence = Everlasting.sequenceOf(player);
        List<LadderPacket.Gate> gates = new ArrayList<>();
        for (Heaven heaven : Heaven.all()) {
            int state = Gates.isOpen(player, heaven) ? LadderPacket.OPEN : ascent != null && ascent.offered.contains(heaven) ? LadderPacket.OFFERED : LadderPacket.CLOSED;
            String why = state != LadderPacket.CLOSED ? "" : sequence > heaven.sequence() ? "From Sequence " + heaven.sequence() + "." : "It does not answer you this time. Another ascent may show it.";
            gates.add(new LadderPacket.Gate(heaven.id, heaven.name, heaven.planet, heaven.rgb, state, heaven != Heaven.FORMLESS, why, heaven.insight(),
                    new Gift(EverlastingFx.WHEEL + "word_" + heaven.id, heaven.word(), kind("Word", heaven, Everlasting.INITIATOR, sequence), EverlastingWords.description(heaven)),
                    new Gift(EverlastingFx.WHEEL + "song_" + heaven.id, heaven.melody(), kind("Melody", heaven, Everlasting.SINGER, sequence), EverlastingSongs.description(heaven)),
                    new Gift(EverlastingFx.WHEEL + "secret_" + heaven.id, heaven.secret(), kind("Secret", heaven, Everlasting.SECRET_TRANSMITTER, sequence), EverlastingSecrets.description(heaven)),
                    heaven.closedPicture(), heaven.openPicture(), heaven.visionPicture(), heaven.vision()));
        }
        return new LadderPacket(sequence, Gates.room(sequence), Math.max(0, Gates.roomLeft(player)), vision, said, gates);
    }

    /** "Melody", or "Melody, from Sequence 6" while it is still to come. */
    private static String kind(String word, Heaven heaven, int key, int sequence) {
        int from = heaven.sequenceOr(key);
        return sequence <= from ? word : word + ", from Sequence " + from;
    }

    /** The hover text of the wheel: which gates stand open, and how much room there is. */
    static String description(@Nullable ServerPlayer player) {
        String what = "Kneel for 3 seconds, out of a fight, and climb a ladder into the heavens. Open the gates that answer you: each gives an insight, a Word, and later a melody and a Secret. ";
        if (player == null || !Everlasting.PATHWAY.equals(net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore.getPathway(player))) return what.strip();
        List<Heaven> open = Gates.open(player);
        if (nothingLeft(player)) return what + "All you can hold are open: change one for another, or stay and let your spirituality return half again as fast for 3 minutes.";
        int left = Gates.roomLeft(player);
        String stand = open.isEmpty() ? "None is open yet. " : "Open: " + String.join(", ", open.stream().map(heaven -> heaven.name).toList()) + ". ";
        return what + stand + (left <= 0 ? "One more door is waiting." : left == 1 ? "There is room for one more." : "There is room for " + left + " more.");
    }

    // =========================
    // Events
    // =========================

    @Override
    public void second(ServerPlayer player, ServerLevel sl) {
        if (contemplates(player)) EverlastingInsights.returns(player, CONTEMPLATION_REGEN);
    }

    /** A blow: off the ladder, or up from the knees. */
    @Override
    public void damaged(LivingDamageEvent event) {
        if (event.getAmount() <= 0 || !(event.getEntity() instanceof ServerPlayer player)) return;
        if (Performance.isPlaying(player, WORSHIP)) {
            Performance.of(player).breakOff();
            return;
        }
        Ascent ascent = CLIMBING.remove(player.getUUID());
        if (ascent == null || !(player.level() instanceof ServerLevel sl)) return;
        if (ascent.opened) Gates.ascended(player);
        EverlastingFx.worshipEnds(sl, player);
        PacketHandler.sendToPlayer(LadderPacket.shut(), player);
        Spells.tell(player, Component.literal("The blow throws you off the ladder."));
    }

    @Override
    public void clearState(Player player) {
        CLIMBING.remove(player.getUUID());
        if (Performance.isPlaying(player, WORSHIP)) Performance.of(player).stop();
        if (!Timers.active(player, CONTEMPLATES)) return;
        Timers.clear(player, CONTEMPLATES);
        HudTimer.hide(player, CONTEMPLATES);
    }

    @Override
    public void leaves(ServerPlayer player) {
        clearState(player);
        BodyPose.release(player);
        Gates.forgetLent(player);
    }

    @Override
    public void stops() {
        CLIMBING.clear();
    }
}
