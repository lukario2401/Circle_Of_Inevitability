package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import io.netty.buffer.Unpooled;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.DeedBans;
import net.lukario.circleofinevitability.combat.Deeds;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquePower;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.network.EdictActionPacket;
import net.lukario.circleofinevitability.network.EdictDeskPacket;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The page an Edict is written on (part 5, EdictDesk): opened, written on, struck out, refused, shut, and its two packets. What a law then does
 * is tested with the Edicts themselves. The laws written here bind only their writer, so no neighbour hears of them.
 * Run with -PonlyTests=fate_spindle_edict_desk
 */
public final class FateSpindleEdictDeskGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("fate_spindle_edict_desk_opens", () -> FateSpindleEdictDeskGameTests::opens);
        FUNCTIONS.register("fate_spindle_edict_desk_writes", () -> FateSpindleEdictDeskGameTests::writes);
        FUNCTIONS.register("fate_spindle_edict_desk_refuses", () -> FateSpindleEdictDeskGameTests::refuses);
        FUNCTIONS.register("fate_spindle_edict_desk_not_open", () -> FateSpindleEdictDeskGameTests::notOpen);
        FUNCTIONS.register("fate_spindle_edict_desk_sealed", () -> FateSpindleEdictDeskGameTests::sealed);
        FUNCTIONS.register("fate_spindle_edict_desk_put_away", () -> FateSpindleEdictDeskGameTests::putAway);
        FUNCTIONS.register("fate_spindle_edict_desk_banned", () -> FateSpindleEdictDeskGameTests::banned);
        FUNCTIONS.register("fate_spindle_edict_desk_strikes_out", () -> FateSpindleEdictDeskGameTests::strikesOut);
        FUNCTIONS.register("fate_spindle_edict_desk_own_word", () -> FateSpindleEdictDeskGameTests::ownWord);
        FUNCTIONS.register("fate_spindle_edict_desk_words", () -> FateSpindleEdictDeskGameTests::words);
        FUNCTIONS.register("fate_spindle_edict_desk_packets", () -> FateSpindleEdictDeskGameTests::packets);
    }

    private FateSpindleEdictDeskGameTests() {}

    private static final Uniqueness U = FateSpindle.UNIQUENESS;
    private static final String GOOD = "me/blocks/healed", OTHER = "me/draws/good_luck";
    /** Whose laws that bless came true (onKept), while a test asks. */
    private static final List<ServerPlayer> KEPT = new ArrayList<>();
    private static boolean listening;

    // =========================
    // Set-up
    // =========================

    /** The open spindle in hand. */
    private static ServerPlayer bearer(GameTestHelper h) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, Hold.HAND, FateSpindle.UNSEALED, "spindle-desk");
        h.addCleanup(ok -> {
            EdictDesk.shut(p);
            Edicts.close(p);
        });
        return p;
    }

    /** The page opens before them; the number counts the laws spoken from it. */
    private static int[] page(ServerPlayer p) {
        int[] spoken = new int[1];
        EdictDesk.open(p, p.level(), () -> spoken[0]++);
        return spoken;
    }

    private static void write(ServerPlayer p, String key) { EdictDesk.act(p, EdictActionPacket.WRITE, key, 0); }
    private static void strikeOut(ServerPlayer p, int id) { EdictDesk.act(p, EdictActionPacket.STRIKE_OUT, "", id); }
    private static void close(ServerPlayer p) { EdictDesk.act(p, EdictActionPacket.CLOSE, "", 0); }

    private static UniquePower power() { return U.power(SpindlePowers.key(EdictDesk.POWER)); }

    // =========================
    // Tests
    // =========================

    /** R opens it, for nothing; closing it closes it. */
    private static void opens(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        h.assertTrue(power() != null && U.powerMode(power()) == FateSpindle.UNSEALED, "It is an ability of the open eye");
        U.selectIn(p, FateSpindle.UNSEALED, power());
        UniquenessItem.castFromKey(p.level(), p, false);
        h.assertTrue(EdictDesk.isOpen(p), "R opens the page");
        EdictDeskPacket shown = EdictDesk.shows(p);
        h.assertTrue(shown.laws().isEmpty() && shown.said().isEmpty() && shown.cooldown() == 0, "No law, no word, no wait");
        h.assertTrue(shown.most() == SpindleTuning.EDICT_MOST && shown.seconds() == SpindleTuning.EDICT_SECONDS && shown.every() == SpindleTuning.EDICT_EVERY_SECONDS * 20, "It knows how many, how long, how often");
        close(p);
        h.assertTrue(!EdictDesk.isOpen(p) && EdictDesk.shows(p).how() == EdictDeskPacket.SHUT, "Closed");
        UniquenessItem.castFromKey(p.level(), p, false);
        h.assertTrue(EdictDesk.isOpen(p), "To open it starts no wait");
        h.succeed();
    }

    /** What is written there is law, and counts as one cast; the next one has to wait, and the page says so and stays. */
    private static void writes(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        int[] spoken = page(p);
        write(p, GOOD);
        List<Edicts.Standing> laws = Edicts.standing(p);
        h.assertTrue(laws.size() == 1 && laws.getFirst().edict().key().equals(GOOD), "It is law");
        h.assertTrue(spoken[0] == 1, "One cast");
        EdictDeskPacket shown = EdictDesk.shows(p);
        h.assertTrue(shown.how() == EdictDeskPacket.SPOKEN && shown.said().isEmpty(), "The page is told that it was spoken");
        h.assertTrue(shown.laws().size() == 1 && shown.laws().getFirst().id() == laws.getFirst().id() && shown.laws().getFirst().key().equals(GOOD)
                && shown.laws().getFirst().words().equals(Edicts.sentence(Edict.of(GOOD))), "And shows it, word for word");
        h.assertTrue(shown.cooldown() > 0, "The next one has to wait");
        h.runAfterDelay(2, () -> {
            h.assertTrue(EdictDesk.isOpen(p) && EdictDesk.shows(p).how() == EdictDeskPacket.CHANGED, "That was sent once");
            write(p, OTHER);
            EdictDeskPacket no = EdictDesk.shows(p);
            h.assertTrue(no.how() == EdictDeskPacket.CHANGED && !no.said().isEmpty() && no.laws().size() == 1 && spoken[0] == 1, "Too soon: refused, and it costs no cast");
        });
        h.runAfterDelay(4, () -> {
            h.assertTrue(EdictDesk.isOpen(p) && EdictDesk.shows(p).said().isEmpty(), "Said once, and the page is still open");
            h.succeed();
        });
    }

    /** Whatever a client may send: it is refused in words, nothing is spent, and the page stays. */
    private static void refuses(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        int[] spoken = page(p);
        for (String key : List.of("", "/", "//", "x", "enemies", "enemies/jumps", "nobody/jumps/healed", "ME/blocks/healed", "enemies/sings/healed", "enemies/jumps/sings", "me/blocks/healed/more",
                "me//healed", "me/blocks/", "x".repeat(5000), "me/jumps/lightning", "me/blocks/hurt")) {
            write(p, key);
            String said = EdictDesk.shows(p).said(), short_ = key.length() > 40 ? "a very long key" : "'" + key + "'";
            h.assertTrue(!said.isEmpty(), short_ + " is refused in words");
            h.assertTrue(Edicts.standing(p).isEmpty() && Edicts.cooldownLeft(p) == 0 && spoken[0] == 0, short_ + " is no law and costs nothing");
            h.assertTrue(EdictDesk.isOpen(p), "The page is still open after " + short_);
        }
        EdictDesk.act(p, 77, GOOD, 0);
        h.assertTrue(Edicts.standing(p).isEmpty() && !EdictDesk.isOpen(p), "What nobody knows writes nothing: the page is closed");
        h.succeed();
    }

    /** Without the page nothing that comes back from one counts. */
    private static void notOpen(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        write(p, GOOD);
        h.assertTrue(Edicts.standing(p).isEmpty(), "Never opened");
        int[] spoken = page(p);
        close(p);
        write(p, GOOD);
        h.assertTrue(Edicts.standing(p).isEmpty() && spoken[0] == 0, "Closed already");
        page(p);
        write(p, GOOD);
        close(p);
        int id = Edicts.standing(p).getFirst().id();
        strikeOut(p, id);
        h.assertTrue(Edicts.standing(p).size() == 1, "Nor can it take one back");
        h.succeed();
    }

    /** Sealed, it neither opens nor writes, and an open one shuts. */
    private static void sealed(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        int[] spoken = page(p);
        U.setMode(p.getMainHandItem(), FateSpindle.SEALED);
        write(p, GOOD);
        h.assertTrue(Edicts.standing(p).isEmpty() && spoken[0] == 0 && !EdictDesk.isOpen(p), "The eye is closed: no law, and the page is gone");
        page(p);
        h.assertTrue(!EdictDesk.isOpen(p), "Nor does it open");
        h.succeed();
    }

    /** It shuts by itself when the spindle is sealed or put away. */
    private static void putAway(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        UniquenessTestKit.seconds(p, U, 1);
        page(p);
        U.setMode(p.getMainHandItem(), FateSpindle.SEALED);
        UniquenessTestKit.seconds(p, U, 1);
        h.assertTrue(!EdictDesk.isOpen(p), "Sealed: shut");
        U.setMode(p.getMainHandItem(), FateSpindle.UNSEALED);
        UniquenessTestKit.seconds(p, U, 1);
        page(p);
        h.assertTrue(EdictDesk.isOpen(p), "Open again");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        UniquenessTestKit.seconds(p, U, 1);
        h.assertTrue(!EdictDesk.isOpen(p), "Put away: shut");
        h.succeed();
    }

    /** Whoever may use no power writes no law either, even on a page that was open before. */
    private static void banned(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        int[] spoken = page(p);
        h.assertTrue(DeedBans.forbid(p, Deeds.ABILITY, 100), "They can be kept from their powers");
        write(p, GOOD);
        h.assertTrue(Edicts.standing(p).isEmpty() && spoken[0] == 0 && !EdictDesk.shows(p).said().isEmpty(), "No law, and the page says why");
        DeedBans.lift(p, Deeds.ABILITY);
        write(p, GOOD);
        h.assertTrue(Edicts.standing(p).size() == 1, "They may again");
        h.succeed();
    }

    /** The small x: one law less, and the page knows. */
    private static void strikesOut(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        page(p);
        write(p, GOOD);
        int id = Edicts.standing(p).getFirst().id();
        h.runAfterDelay(2, () -> {
            strikeOut(p, id + 1000);
            h.assertTrue(Edicts.standing(p).size() == 1 && !EdictDesk.shows(p).said().isEmpty(), "No such law: the page says so");
        });
        h.runAfterDelay(4, () -> {
            strikeOut(p, id);
            EdictDeskPacket shown = EdictDesk.shows(p);
            h.assertTrue(Edicts.standing(p).isEmpty() && shown.laws().isEmpty() && shown.said().isEmpty() && EdictDesk.isOpen(p), "Taken back, and the page shows none");
            h.succeed();
        });
    }

    /** To speak a law is a power used, but not one that this law already hears. */
    private static void ownWord(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        if (!listening) {
            listening = true;
            Edicts.onKept((writer, edict, blessed) -> KEPT.add(writer));
        }
        U.selectIn(p, FateSpindle.UNSEALED, power());
        UniquenessItem.castFromKey(p.level(), p, false);
        p.setHealth(4);
        write(p, "me/ability/healed");
        h.assertTrue(Edicts.standing(p).size() == 1, "It is law");
        h.runAfterDelay(5, () -> {
            boolean kept = KEPT.contains(p);
            KEPT.remove(p);
            h.assertTrue(!kept, "It did not come true by being spoken");
            h.succeed();
        });
    }

    /** Every law there can be fits through the packets, comes back as it was, and has its three pictures. */
    private static void words(GameTestHelper h) {
        List<String> wrong = new ArrayList<>();
        for (Edict.Who who : Edict.Who.values()) {
            picture(wrong, who.icon());
            for (Edicts.When when : Edicts.whens()) for (Edicts.Then then : Edicts.thens()) {
                Edict edict = new Edict(who, when.id(), then.id());
                if (edict.key().length() > EdictActionPacket.LONGEST || !edict.equals(Edict.of(edict.key()))) wrong.add("key " + edict.key());
                String words = Edicts.sentence(edict);
                if (words.isEmpty() || words.length() > EdictDeskPacket.LONGEST || words.contains("{") || !words.contains(" shall ")) wrong.add("words '" + words + "'");
            }
        }
        for (Edicts.When when : Edicts.whens()) picture(wrong, when.icon());
        for (Edicts.Then then : Edicts.thens()) picture(wrong, then.icon());
        for (String own : List.of(EdictDesk.POWER, "edict_drop", "edict_drop_lit", "edict_corners", "edict_quill")) picture(wrong, FateSpindle.ID + "/" + own);
        h.assertTrue(wrong.isEmpty(), "Wrong: " + String.join(", ", wrong));
        h.succeed();
    }

    private static void picture(List<String> wrong, String icon) {
        if (EdictDesk.class.getResource("/assets/circle_of_inevitability/textures/gui/" + icon + ".png") == null) wrong.add("no picture " + icon);
    }

    /** What is sent is what arrives, and never more than the page can hold. */
    private static void packets(GameTestHelper h) {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        for (EdictActionPacket sent : List.of(EdictActionPacket.write("everyone/jumps/lightning"), EdictActionPacket.strikeOut(-7), EdictActionPacket.close())) {
            sent.encode(buffer);
            h.assertTrue(sent.equals(new EdictActionPacket(buffer)) && buffer.readableBytes() == 0, "The same action arrives: " + sent);
        }
        var law = new EdictDeskPacket.Law(12, 2, "enemies/jumps/lightning", "Whoever of my enemies jumps shall be struck by lightning.", 860, 1200, 3);
        for (EdictDeskPacket sent : List.of(new EdictDeskPacket(EdictDeskPacket.CHANGED, List.of(law, law), 3, 250, 400, 48, 60, "Not yet."),
                new EdictDeskPacket(EdictDeskPacket.OPENS, List.of(), 3, 0, 400, 48, 60, ""), EdictDeskPacket.shut())) {
            sent.encode(buffer);
            h.assertTrue(sent.equals(new EdictDeskPacket(buffer)) && buffer.readableBytes() == 0, "The same page arrives: " + sent);
        }
        EdictActionPacket.write("x".repeat(5000)).encode(buffer);
        h.assertTrue(new EdictActionPacket(buffer).key().length() == EdictActionPacket.LONGEST && buffer.readableBytes() == 0, "A key is cut before it is sent");
        new EdictDeskPacket(EdictDeskPacket.CHANGED, java.util.Collections.nCopies(500, law), 3, 0, 400, 48, 60, "n".repeat(5000)).encode(buffer);
        EdictDeskPacket much = new EdictDeskPacket(buffer);
        h.assertTrue(much.laws().size() == EdictDeskPacket.MOST_LAWS && much.said().length() == EdictDeskPacket.LONGEST && buffer.readableBytes() == 0, "Far too much is cut");
        buffer.release();
        h.succeed();
    }
}
