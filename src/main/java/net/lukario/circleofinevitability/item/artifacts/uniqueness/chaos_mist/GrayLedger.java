package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import static net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistTuning.*;

/**
 * The Gray Ledger (part 7, system 2): every deal and debt of a Chaos Mist holder on one screen, opened by sneak + R
 * with no enemy within 24 blocks (ChaosMistKeys, part 1, calls open). Five sections, each line with the time it has
 * left: open contracts (part 2), favours owed to you and debts you owe (Favours), guilty marks (Guilt, part 4) and
 * brokered conflicts (part 8). From the screen a contract can be ended early as a fair end (no breach, no Gray), and a
 * debt paid off with Gray.
 *
 *   GrayLedger.open(player);                                  // sends the lines and opens client/chaos_mist/GrayLedgerScreen
 *   GrayLedger.changed(player);                               // something listed changed: an open ledger is sent again
 *   GrayLedger.addSource(player -> List.of(GrayLedger.Line.of(Section.CONTRACTS, key, title, detail, left, total).canEnd()));
 *   GrayLedger.onEndContract((player, key) -> Contracts.endFairly(player, key));   // the screen's "End fairly"
 *   List<GrayLedger.Line> lines = GrayLedger.lines(player);   // what the screen would show (tests)
 *
 * The parts that own a section plug in through addSource / onEndContract (ChaosMistWiring); Favours and Guilt are
 * read here directly. A line's key is the part's own name for it (a contract's id): the screen sends it back as is.
 * The server never trusts the screen: every action is checked again here (act).
 *
 * The client counts each line's time down on its own and asks for fresh lines every LEDGER_REFRESH_TICKS while the
 * screen is open (Action.REFRESH); a change on the server (changed) is sent at the end of that tick, once.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class GrayLedger {

    private GrayLedger() {}

    /** The ledger's sections, in screen order. */
    public enum Section {
        CONTRACTS("Open contracts", 0xFFE8E2D0),
        FAVOURS("Favours owed to you", 0xFFA8D8B0),
        DEBTS("Debts you owe", 0xFFE0A070),
        GUILT("Guilty marks", 0xFFD06060),
        CONFLICTS("Brokered conflicts", 0xFFB090E0);

        public final String title;
        public final int color;

        Section(String title, int color) {
            this.title = title;
            this.color = color;
        }

        static @Nullable Section of(int ordinal) {
            Section[] all = values();
            return ordinal >= 0 && ordinal < all.length ? all[ordinal] : null;
        }
    }

    /** What the screen asks for. */
    public enum Action {
        /** Send the lines again (the screen does this every LEDGER_REFRESH_TICKS). */
        REFRESH,
        /** End this contract now as a fair end: no breach and no Gray. */
        END_CONTRACT,
        /** Pay this debt off with Gray (Favours.grayToPay). */
        PAY_DEBT,
        /** The screen was closed: stop sending. */
        CLOSE;

        static @Nullable Action of(int ordinal) {
            Action[] all = values();
            return ordinal >= 0 && ordinal < all.length ? all[ordinal] : null;
        }
    }

    /**
     * One line of the ledger. 'key' names it to the part that made it (sent back by the screen). 'ticksLeft' and
     * 'totalTicks' draw its time bar (-1 left: no end). 'endable': a contract the screen may end early (canEnd()). 'grayCost': a debt
     * the screen may pay with that much Gray (-1: not payable).
     */
    public record Line(Section section, String key, String title, String detail, int ticksLeft, int totalTicks,
                       boolean endable, int grayCost) {

        /** A line with nothing to press. */
        public static Line of(Section section, String key, String title, String detail, int ticksLeft, int totalTicks) {
            return new Line(section, key, title, detail, ticksLeft, totalTicks, false, -1);
        }

        /** This line with an "End fairly" button (open contracts). */
        public Line canEnd() {
            return new Line(section, key, title, detail, ticksLeft, totalTicks, true, grayCost);
        }

        /** This line with a "Pay N Gray" button. */
        public Line payable(int gray) {
            return new Line(section, key, title, detail, ticksLeft, totalTicks, endable, Math.max(0, gray));
        }
    }

    /** Lines one part adds to a player's ledger. */
    @FunctionalInterface
    public interface Source {
        List<Line> lines(ServerPlayer player);
    }

    /** Ends a contract early, fairly, by the key its line carried. True if it ended. */
    @FunctionalInterface
    public interface ContractEnder {
        boolean end(ServerPlayer player, String key);
    }

    private static final List<Source> SOURCES = new CopyOnWriteArrayList<>();
    private static final List<ContractEnder> ENDERS = new CopyOnWriteArrayList<>();
    /** Players whose ledger is open (the screen said so), and those to send again at the end of this tick. */
    private static final Map<UUID, Boolean> OPEN = PlayerMap.concurrent(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH, PlayerMap.Clear.DIMENSION);
    private static final Set<UUID> DIRTY = ConcurrentHashMap.newKeySet();
    /** The most lines sent at once (a busy broker's ledger is long; the screen scrolls). */
    public static final int MAX_LINES = 200;

    /** Adds lines from a part (contracts, conflicts...). Once each, from ChaosMistWiring.connect(). */
    public static void addSource(Source source) {
        if (source != null) SOURCES.add(source);
    }

    /** The screen's "End fairly" for a contract goes here. Once, from ChaosMistWiring.connect() (part 2's Contracts). */
    public static void onEndContract(ContractEnder ender) {
        if (ender != null) ENDERS.add(ender);
    }

    // =========================
    // Opening and sending
    // =========================

    /** Opens the ledger on this player's screen. */
    public static void open(ServerPlayer player) {
        OPEN.put(player.getUUID(), Boolean.TRUE);
        send(player, false);
    }

    /** True while this player's ledger is open. */
    public static boolean isOpen(ServerPlayer player) {
        return OPEN.containsKey(player.getUUID());
    }

    /** Something on this player's ledger changed: if it is open, it is sent again at the end of this tick. */
    public static void changed(ServerPlayer player) {
        if (player != null && OPEN.containsKey(player.getUUID())) DIRTY.add(player.getUUID());
    }

    private static void send(ServerPlayer player, boolean refresh) {
        if (player.connection == null) return;                                // a test player without a client
        try {
            PacketHandler.sendToPlayer(GrayLedgerPacket.of(player, lines(player), refresh), player);
        } catch (RuntimeException e) {
            CircleOfInevitability.LOGGER.warn("Chaos Mist: could not send the Gray Ledger to {}", player.getName().getString(), e);
        }
    }

    // =========================
    // The lines
    // =========================

    /** Every line of this player's ledger, section by section (each part's lines in the order it gave them). */
    public static List<Line> lines(ServerPlayer player) {
        List<Line> all = new ArrayList<>();
        for (Source source : SOURCES) {
            try {
                List<Line> some = source.lines(player);
                if (some != null) for (Line line : some) if (line != null) all.add(line);
            } catch (RuntimeException e) {
                CircleOfInevitability.LOGGER.warn("Chaos Mist: a Gray Ledger source failed", e);
            }
        }
        all.addAll(favourLines(player));
        all.addAll(debtLines(player));
        all.addAll(guiltLines(player));
        all.sort((a, b) -> Integer.compare(a.section().ordinal(), b.section().ordinal()));   // stable: keeps each part's order
        return all.size() > MAX_LINES ? new ArrayList<>(all.subList(0, MAX_LINES)) : all;
    }

    /** How many lines of one section this player's ledger holds. */
    public static int count(ServerPlayer player, Section section) {
        int n = 0;
        for (Line line : lines(player)) if (line.section() == section) n++;
        return n;
    }

    static List<Line> favourLines(ServerPlayer player) {
        long now = player.level().getGameTime();
        int total = FAVOUR_FADE_SECONDS * 20;
        List<Line> out = new ArrayList<>();
        for (Favours.Favour favour : Favours.favours(player)) {
            String what = favour.count() == 1 ? "Owes you a favour" : "Owes you " + favour.count() + " favours";
            String where = whereIs(player, favour.mob());
            out.add(Line.of(Section.FAVOURS, favour.mob().toString(), favour.name(), what + where,
                    (int) Math.max(0, favour.until() - now), total));
        }
        return out;
    }

    static List<Line> debtLines(ServerPlayer player) {
        long now = player.level().getGameTime();
        int total = DEBT_DUE_SECONDS * 20;
        List<Line> out = new ArrayList<>();
        for (Favours.Debt debt : Favours.debts(player)) {
            int pct = (int) Math.round(debt.share() * 100);
            String detail = "You owe " + pct + "% of its price. Pay in items (Under the Table) or with Gray" + whereIs(player, debt.mob());
            out.add(Line.of(Section.DEBTS, debt.mob().toString(), debt.name(), detail,
                    (int) Math.max(0, debt.due() - now), total).payable(Favours.grayToPay(debt)));
        }
        return out;
    }

    static List<Line> guiltLines(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel sl)) return List.of();
        List<Line> out = new ArrayList<>();
        int total = Guilt.maxStacks() * Guilt.dropTicks();
        for (LivingEntity guilty : Guilt.guiltyAround(player, sl, player.position(), LEDGER_GUILT_RADIUS)) {
            int stacks = Guilt.stacks(guilty, player);
            long bonus = Math.round(Math.min(stacks, GUILT_DAMAGE_MAX_STACKS) * GUILT_DAMAGE_PER_STACK * 100);
            String detail = "Guilty x" + stacks + ": your hits do +" + bonus + "%, " + Math.round(guilty.distanceTo(player)) + " blocks away";
            out.add(Line.of(Section.GUILT, guilty.getUUID().toString(), Favours.nameOf(guilty), detail,
                    Guilt.ticksLeft(guilty, player), total));
        }
        return out;
    }

    /** ", 12 blocks away" for a mob loaded in the player's world, ", far away" otherwise. */
    private static String whereIs(ServerPlayer player, UUID mob) {
        if (player.level() instanceof ServerLevel sl && sl.getEntity(mob) instanceof LivingEntity living && living.isAlive())
            return ", " + Math.round(living.distanceTo(player)) + " blocks away";
        return ", far away";
    }

    // =========================
    // The screen's buttons
    // =========================

    /** A button on the ledger (GrayLedgerActionPacket). Checked again here: the screen is never trusted. */
    public static void act(ServerPlayer player, Action action, String key) {
        switch (action) {
            case CLOSE -> {
                OPEN.remove(player.getUUID());
                DIRTY.remove(player.getUUID());
            }
            case REFRESH -> {
                if (isOpen(player)) send(player, true);
            }
            case END_CONTRACT -> {
                if (!isListed(player, Section.CONTRACTS, key, true)) return;
                boolean ended = false;
                for (ContractEnder ender : ENDERS) {
                    try {
                        ended |= ender.end(player, key);
                    } catch (RuntimeException e) {
                        CircleOfInevitability.LOGGER.warn("Chaos Mist: ending a contract from the ledger failed", e);
                    }
                    if (ended) break;
                }
                if (ended) player.sendOverlayMessage(Component.literal("The contract is ended, fairly").withStyle(ChatFormatting.GRAY));
                changed(player);
            }
            case PAY_DEBT -> {
                UUID mob = uuid(key);
                if (mob == null) return;
                Favours.Debt debt = Favours.debt(player, mob);
                if (debt == null) return;
                if (!Favours.payWithGray(player, mob))
                    player.sendOverlayMessage(Component.literal("Not enough Gray: it costs " + Favours.grayToPay(debt))
                            .withStyle(ChatFormatting.DARK_GRAY));
                changed(player);
            }
        }
    }

    /** True if this player's ledger lists 'key' in 'section' (and, if asked, as endable). */
    static boolean isListed(ServerPlayer player, Section section, String key, boolean mustBeEndable) {
        for (Line line : lines(player))
            if (line.section() == section && line.key().equals(key) && (!mustBeEndable || line.endable())) return true;
        return false;
    }

    static @Nullable UUID uuid(String key) {
        try {
            return UUID.fromString(key);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    // Changes are sent once, at the end of the tick they happened in.
    @SubscribeEvent
    public static void onGrayLedgerServerTick(TickEvent.ServerTickEvent.Post event) {
        if (DIRTY.isEmpty()) return;
        MinecraftServer server = event.server();
        for (UUID id : List.copyOf(DIRTY)) {
            DIRTY.remove(id);
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player != null && isOpen(player)) send(player, true);
        }
    }
}
