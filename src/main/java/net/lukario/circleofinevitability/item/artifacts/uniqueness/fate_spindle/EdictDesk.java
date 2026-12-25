package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.DeedBans;
import net.lukario.circleofinevitability.combat.Deeds;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.network.EdictActionPacket;
import net.lukario.circleofinevitability.network.EdictDeskPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The page an Edict is written on (part 5, "Write an Edict" on R): the server's half of client/fate_spindle/EdictScreen. It knows who has the
 * page open, checks whatever comes back from it, and shows it anew when their laws change. What can be written, and what a law does, is Edicts'.
 *
 *   EdictDesk.open(player, level, done)    // R: the page opens. That is free; done runs each time a law is spoken from it
 *   EdictDesk.act(player, what, key, id)   // EdictActionPacket: write, strike out, close
 *   EdictDesk.shut(player)                 // the server closes it
 *
 * The screen is never trusted: nothing happens for a page that is not open, for the dead, or without the open spindle on them, and Edicts has
 * the last word on every law. A refusal goes back to the page, where whatever they had picked still stands.
 *
 * All that changes in one tick is sent once, at its end, so a flood of clicks costs one packet a tick; when only the count of breaches changed,
 * once in STIR ticks. The time that runs down is the client's to count.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class EdictDesk {
    /** The id of the ability (SpindlePowers). */
    static final String POWER = "write_an_edict";
    private static final int STIR = 10, NEVER = Integer.MAX_VALUE;

    private static final class Page {
        /** Tells the spindle that a law was spoken: it counts as a power cast (UniquePower.choosing). */
        final Runnable done;
        /** What its next packet says: why something was refused, or that a law was spoken. */
        String said = "";
        boolean spoken;
        /** Server ticks: when it is to be sent anew, and when it was last sent. */
        int due = NEVER, sent;

        Page(Runnable done) { this.done = done; }
    }

    /** Who has the page open. */
    private static final PlayerMap<Page> OPEN = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH, PlayerMap.Clear.DIMENSION);

    private EdictDesk() {}

    /** Once, from SpindleWiring. */
    static void connect() {
        FateSpindle.onEnd((player, why) -> {
            if (why == FateSpindle.End.LOGOUT) OPEN.remove(player);
            else shut(player);                                      // sealed, put away, death, another world
        });
        Edicts.onWritten((writer, law) -> changed(writer, 0));
        Edicts.onEnded((writer, law, why) -> changed(writer, 0));
        Edicts.onBroken((writer, edict, breaker, times) -> changed(writer, STIR));
    }

    // =========================
    // Open and shut
    // =========================

    /** R: the page. It costs nothing and starts no wait: the one between two laws is Edicts' own (cooldownLeft). */
    static void open(ServerPlayer player, ServerLevel level, Runnable done) {
        String why = unfit(player);
        if (why != null) {
            SpindlePowers.say(player, why);
            FateSpindleFx.fails(player);
            return;
        }
        Page page = new Page(done);
        page.sent = now(player);
        boolean fresh = OPEN.put(player, page) == null;
        send(player, packet(player, EdictDeskPacket.OPENS, ""));
        if (fresh) FateSpindleFx.edictOpens(player);
    }

    /** They have the page open. */
    public static boolean isOpen(ServerPlayer player) { return OPEN.has(player); }

    /** Closes it, on their screen too. */
    static void shut(ServerPlayer player) {
        if (OPEN.remove(player) != null) send(player, EdictDeskPacket.shut());
    }

    // =========================
    // From the page
    // =========================

    /** Something was clicked there (EdictActionPacket). */
    public static void act(ServerPlayer player, int what, String key, int id) {
        Page page = OPEN.get(player);
        if (page == null) return;                                   // never opened, or gone by now
        if (what != EdictActionPacket.WRITE && what != EdictActionPacket.STRIKE_OUT) {
            OPEN.remove(player);
            return;
        }
        if (!isTheirs(player)) {
            shut(player);
            return;
        }
        if (what == EdictActionPacket.WRITE) write(player, page, key);
        else if (!Edicts.strikeOut(player, id)) page.said = "That law stands no longer.";
        changed(player, 0);
    }

    private static void write(ServerPlayer player, Page page, String key) {
        Edict edict = key.length() > EdictActionPacket.LONGEST ? null : Edict.of(key);
        String why = Edicts.whyNot(edict);
        if (why == null) why = unfit(player);
        if (why == null) why = Edicts.refusal(player, edict);
        if (why == null) {
            page.done.run();                                        // before it is law: to speak it is a power used, and it must not break itself by that
            why = Edicts.write(player, edict);
        }
        if (why == null) {
            page.spoken = true;
            page.said = "";
        } else if (!page.spoken) page.said = why;                   // (twice in one tick: the first one stands)
    }

    /** Alive, with the open spindle on them. */
    private static boolean isTheirs(ServerPlayer player) {
        return player.isAlive() && !player.isRemoved() && FateSpindle.carries(player) && FateSpindle.unsealed(player);
    }

    /** Why they can speak no law at all now, whatever it says; null when they can. */
    private static @Nullable String unfit(ServerPlayer player) {
        if (!isTheirs(player)) return "Only the open eye can write a law.";
        if (DeedBans.forbids(player, Deeds.ABILITY)) return "You can use no power now.";
        Component guarded = FateSpindle.UNIQUENESS.refusal(player, FateSpindle.UNIQUENESS.power(SpindlePowers.key(POWER)));      // silenced since they opened it
        return guarded == null ? null : guarded.getString();
    }

    // =========================
    // To the page
    // =========================

    /** An open page is sent anew: at the end of this tick, or, for what can happen many times a second, no sooner than so long after the last time. */
    private static void changed(ServerPlayer player, int apart) {
        Page page = OPEN.get(player);
        if (page != null) page.due = Math.min(page.due, page.sent + apart);
    }

    /** What their page shows now, and what it says to the last click. Also for the tests. */
    static EdictDeskPacket shows(ServerPlayer player) {
        Page page = OPEN.get(player);
        return page == null ? EdictDeskPacket.shut() : packet(player, page.spoken ? EdictDeskPacket.SPOKEN : EdictDeskPacket.CHANGED, page.said);
    }

    private static EdictDeskPacket packet(ServerPlayer player, int how, String said) {
        List<EdictDeskPacket.Law> laws = new ArrayList<>();
        for (Edicts.Standing law : Edicts.standing(player))
            laws.add(new EdictDeskPacket.Law(law.id(), law.slot(), law.edict().key(), law.words(), law.ticksLeft(), law.ticks(), law.breaches()));
        return new EdictDeskPacket(how, laws, SpindleTuning.EDICT_MOST, Edicts.cooldownLeft(player), SpindleTuning.EDICT_EVERY_SECONDS * 20,
                (int) Math.round(SpindleTuning.EDICT_RADIUS), SpindleTuning.EDICT_SECONDS, said);
    }

    @SubscribeEvent
    public static void onEdictDeskTick(TickEvent.ServerTickEvent.Post event) {
        if (OPEN.isEmpty()) return;
        int now = event.server().getTickCount();
        for (UUID id : List.copyOf(OPEN.keySet())) {
            Page page = OPEN.get(id);
            ServerPlayer player = page == null || page.due > now ? null : event.server().getPlayerList().getPlayer(id);
            if (player == null) continue;
            EdictDeskPacket packet = shows(player);
            page.said = "";
            page.spoken = false;
            page.due = NEVER;
            page.sent = now;
            send(player, packet);
        }
    }

    private static int now(ServerPlayer player) { return player.level().getServer().getTickCount(); }

    private static void send(ServerPlayer player, EdictDeskPacket packet) {
        if (player.connection != null) PacketHandler.sendToPlayer(packet, player);
    }
}
